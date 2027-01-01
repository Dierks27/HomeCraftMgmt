package com.dierks.homecraft.football.feed;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * The real games, one shared copy for the whole server however many watch. Asking never waits: it hands back what is known
 * now and, when that is due, has it read again in the background. So nobody asking means nothing read.
 *
 * <p>One address is read every {@link #ON} ms at the most while a game is on, once a minute otherwise, and a finished game no
 * more after a while; a team's roster once and then the next day. When a read fails the last good answer stays and it is tried
 * again by itself, a little later each time.
 */
public final class FootballFeed implements AutoCloseable {

    public static final long ON = 8_000;
    public static final long QUIET = 60_000;
    /** A list of games read longer ago tells nothing of what is on now. */
    static final long FRESH = 2 * QUIET;
    /** How long a finished game is still looked at: a last correction may come. */
    static final long SETTLES = 10 * 60_000;
    /** With nothing to show yet, the second try comes sooner. */
    static final long FIRST_AGAIN = 10_000;
    /** A game past its kickoff that the feed still calls "not started" counts as on for this long. */
    static final long LATE = 60 * 60_000;
    static final int GAMES_KEPT = 8;
    /** A roster changes from week to week; half a day old is new enough, and one that can't be read again waits an hour. */
    static final long ROSTER = 12 * 60 * 60_000;
    static final long ROSTER_AGAIN = 60 * 60_000;
    private static final int ROSTERS_KEPT = 32;
    /** An answer that lost most of a game's plays is only believed when it comes so many times in a row. */
    static final int BELIEVED = 3;

    /** One GET under the address: the text, or an exception saying why not. */
    public interface Fetcher extends AutoCloseable {
        String get(String path) throws IOException, InterruptedException;

        @Override
        default void close() {
        }
    }

    public enum Mood {
        /** Never read so far; the first answer is on its way. */
        WAITING,
        /** The newest there is. */
        GOOD,
        /** The last good answer; reading it again has failed since. */
        OLD,
        /** Could not be read at all so far. */
        NONE
    }

    /**
     * What is known now.
     *
     * @param value null while WAITING or NONE. As long as nothing changed it is the very same object
     * @param words  something friendly to show, empty when GOOD
     * @param readAt since when it is the way it is, milliseconds
     */
    public record Answer<T>(T value, Mood mood, String words, long readAt) {
    }

    private static final class Address<T> {
        final String path;
        final Function<String, T> reader;
        final AtomicBoolean busy = new AtomicBoolean();
        volatile Answer<T> answer = new Answer<>(null, Mood.WAITING, "Looking for the game...", 0);
        /** When it was last asked for on the internet, and last wanted by somebody here. */
        volatile long asked = Long.MIN_VALUE;
        volatile long wanted;
        volatile int failures;
        /** How many answers in a row were not believed. */
        volatile int doubts;
        volatile String error = "";
        /** When it was last read well. */
        volatile long good;

        Address(String path, Function<String, T> reader) {
            this.path = path;
            this.reader = reader;
        }
    }

    private final Fetcher fetcher;
    private final Executor background;
    private final LongSupplier clock;
    private final Map<String, Address<Tape>> tapes = new ConcurrentHashMap<>();
    private final Map<String, Address<List<Game>>> days = new ConcurrentHashMap<>();
    private final Map<String, Address<Roster>> rosters = new ConcurrentHashMap<>();
    private volatile boolean closed;

    /** @param background runs the reads; anything but the main thread */
    public FootballFeed(Executor background) {
        this(new Espn(), background, System::currentTimeMillis);
    }

    public FootballFeed(Fetcher fetcher, Executor background, LongSupplier clock) {
        this.fetcher = fetcher;
        this.background = background;
        this.clock = clock;
    }

    /** This week's games. Where a game was read on its own page, that page is right: the two disagree now and then. */
    public Answer<List<Game>> games() {
        return games("");
    }

    /** The games of one day, "20261227", or of this week, "". */
    public Answer<List<Game>> games(String day) {
        if (!day.matches("|\\d{8}")) {
            throw new IllegalArgumentException("not a day: " + day);
        }
        return list(day, day.isEmpty() ? "scoreboard" : "scoreboard?dates=" + day);
    }

    /** The games of the week before this one. Known only once {@link #games()} were read. */
    public Answer<List<Game>> lastWeek() {
        Answer<List<Game>> now = days.containsKey("") ? days.get("").answer : games("");
        String asked = before;
        return asked.isEmpty() ? new Answer<>(now.value() == null ? null : List.of(), now.mood(), now.words(), now.readAt()) : list(asked, "scoreboard?" + asked);
    }

    /** The week before this one, as it is asked for; empty: not known, or there was none. */
    private volatile String before = "";

    private Answer<List<Game>> list(String day, String path) {
        Address<List<Game>> a = days.computeIfAbsent(day, d -> new Address<>(path, json -> {
            List<Game> games = GameReader.games(json);
            if (d.isEmpty()) {
                before = GameReader.weekBefore(json);
            }
            return games;
        }));
        trim(days, a, GAMES_KEPT);
        long now = clock.getAsLong();
        Answer<List<Game>> known = want(a, now, due(a, now, g -> g.stream().anyMatch(x -> on(x.state(), x.kickoff())), g -> !day.isEmpty()
                && !g.isEmpty() && g.stream().allMatch(x -> x.state() == Tape.State.OVER || x.state() == Tape.State.OFF)));
        if (known.value() == null || tapes.isEmpty()) {
            return known;
        }
        return new Answer<>(known.value().stream().map(this::settle).toList(), known.mood(), known.words(), known.readAt());
    }

    /** Is that list as new as it can be? One nobody has asked for since yesterday still says what was on then. */
    public boolean fresh(String day) {
        Address<List<Game>> a = days.get(day);
        List<Game> known = a == null ? null : a.answer.value();
        return known != null && (clock.getAsLong() - a.good < FRESH
                || !day.isEmpty() && !known.isEmpty() && known.stream().allMatch(g -> g.state() == Tape.State.OVER || g.state() == Tape.State.OFF));
    }

    /** One game with all its plays. */
    public Answer<Tape> game(String id) {
        if (!id.matches("\\d{1,15}")) {
            throw new IllegalArgumentException("not a game: " + id);
        }
        Address<Tape> a = tapes.computeIfAbsent(id, i -> new Address<>("summary?event=" + i, GameReader::game));
        trim(tapes, a, GAMES_KEPT);
        long now = clock.getAsLong();
        return want(a, now, due(a, now, t -> on(t.state(), t.kickoff()), t -> t.state() == Tape.State.OVER || t.state() == Tape.State.OFF));
    }

    /** When that game was last read well, changed or not; 0 when never. */
    public long read(String id) {
        Address<Tape> a = tapes.get(id);
        return a == null ? 0 : a.good;
    }

    /**
     * Who plays for a team, by the {@link Team#id} the game tells. Like everything here it may still be on its way: until then,
     * and when it can't be read, a play is shown without numbers ({@link Roster#NOBODY}) and nobody needs to be told.
     */
    public Answer<Roster> roster(Team team) {
        if (!team.id().matches("\\d{1,6}")) {
            return new Answer<>(null, Mood.NONE, "", 0);
        }
        Address<Roster> a = rosters.computeIfAbsent(team.id(), i -> new Address<>("teams/" + i + "/roster", GameReader::roster));
        trim(rosters, a, ROSTERS_KEPT);
        long now = clock.getAsLong();
        boolean there = a.answer.value() != null;
        return want(a, now, there ? now - a.asked >= (a.failures == 0 ? ROSTER : ROSTER_AGAIN) || now < a.asked : due(a, now, r -> false, r -> false));
    }

    /** Why the last read of a game failed, for the log and the grown-ups' command; empty when it did not. */
    public String trouble() {
        for (Address<?> a : tapes.values()) {
            if (!a.error.isEmpty()) {
                return a.error;
            }
        }
        return days.values().stream().map(a -> a.error).filter(e -> !e.isEmpty()).findFirst().orElse("");
    }

    private Game settle(Game g) {
        Address<Tape> a = tapes.get(g.id());
        Tape t = a == null ? null : a.answer.value();
        if (t == null || t.state().ordinal() < g.state().ordinal() && a.answer.mood() != Mood.GOOD) {
            return g;
        }
        return new Game(g.id(), g.kickoff(), t.state(), t.detail(), g.home(), g.away(), t.quarter(), t.clock(), t.homeScore(), t.awayScore());
    }

    private boolean on(Tape.State state, long kickoff) {
        long now = clock.getAsLong();
        return state == Tape.State.ON || state == Tape.State.BEFORE && kickoff > 0 && now >= kickoff && now < kickoff + LATE;
    }

    private static <T> void trim(Map<String, Address<T>> all, Address<T> keep, int kept) {
        while (all.size() > kept) {
            Map.Entry<String, Address<T>> oldest = null;
            for (Map.Entry<String, Address<T>> e : all.entrySet()) {
                if (e.getValue() != keep && (oldest == null || e.getValue().wanted < oldest.getValue().wanted)) {
                    oldest = e;
                }
            }
            if (oldest == null) {
                return;
            }
            all.remove(oldest.getKey());
        }
    }

    private <T> Answer<T> want(Address<T> a, long now, boolean due) {
        a.wanted = now;
        if (!closed && due && a.busy.compareAndSet(false, true)) {
            a.asked = now;
            try {
                background.execute(() -> read(a));
            } catch (RejectedExecutionException | IllegalStateException e) {
                a.busy.set(false); // the server is going down
            }
        }
        return a.answer;
    }

    private static <T> boolean due(Address<T> a, long now, Function<T, Boolean> on, Function<T, Boolean> done) {
        if (a.asked == Long.MIN_VALUE) {
            return true;
        }
        T v = a.answer.value();
        long wait = v == null ? FIRST_AGAIN : on.apply(v) ? ON : QUIET;
        if (v != null && done.apply(v) && a.asked - a.answer.readAt() >= SETTLES) {
            return false; // over, and the same for long enough
        }
        for (int i = v == null ? 1 : 0; i < a.failures && wait < QUIET; i++) {
            wait *= 2;
        }
        return now - a.asked >= Math.min(wait, QUIET) || now < a.asked; // or somebody set the clock back
    }

    /** Officials take back a play or two. A game that has suddenly lost all its plays, or most of them, is a slip of the feed. */
    static boolean lost(Tape was, Tape now) {
        int before = was.plays().size();
        return before > 0 && now.plays().isEmpty() || before - now.plays().size() > Math.max(5, before / 2);
    }

    /** Is a play not there any more? */
    static boolean lacks(Tape was, Tape now) {
        Set<String> there = new HashSet<>();
        now.plays().forEach(p -> there.add(p.id()));
        return was.plays().stream().anyMatch(p -> !there.contains(p.id()));
    }

    private <T> void read(Address<T> a) {
        try {
            T fresh = a.reader.apply(fetcher.get(a.path));
            Answer<T> old = a.answer;
            if (old.value() instanceof Tape was && fresh instanceof Tape now && lost(was, now)) {
                a.doubts++;
                if (now.plays().isEmpty()) {
                    if (a.doubts >= BELIEVED) {
                        throw new IOException("a game that had plays came back without them");
                    }
                    return; // it has blinked: what we have stays, and the next answer is as near as ever
                }
                if (a.doubts < BELIEVED) {
                    return;
                }
            } else if (a.doubts == 0 && old.value() instanceof Tape was && fresh instanceof Tape now && lacks(was, now)) {
                a.doubts++; // an older answer out of some store on the way; when the officials took a play back the next one says so too
                return;
            }
            a.doubts = 0;
            boolean same = fresh.equals(old.value());
            // readAt tells since when it is this way
            a.answer = same && old.mood() == Mood.GOOD ? old : new Answer<>(same ? old.value() : fresh, Mood.GOOD, "", same ? old.readAt() : clock.getAsLong());
            a.failures = 0;
            a.good = clock.getAsLong();
            a.error = "";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) { // whatever it was, it must be told of and tried again
            if (!closed) {
                a.failures++;
                a.error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                Answer<T> old = a.answer;
                a.answer = old.value() == null
                        ? new Answer<>(null, Mood.NONE, (a.path.startsWith("scoreboard") ? "The games" : "The game") + " can't be reached just now. It is tried again by itself.", 0)
                        : new Answer<>(old.value(), Mood.OLD, "No news from the stadium just now. It is tried again by itself.", old.readAt());
            }
        } finally {
            a.busy.set(false);
        }
    }

    @Override
    public void close() {
        closed = true;
        fetcher.close();
        tapes.clear();
        days.clear();
        rosters.clear();
    }
}
