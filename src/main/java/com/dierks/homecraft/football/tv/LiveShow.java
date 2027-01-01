package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Follow;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Show;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Follows one game by itself, from before its kickoff to the final whistle; nobody ever has to press anything. What comes
 * next, when it begins and what is said meanwhile is decided here; {@link #ready}, {@link #at},
 * {@link #card} and {@link #badge} are what is on the screen. A finished game is played through from its kickoff the same way.
 *
 * <p>The rules: every play is shown whole, one after the other, with all that belongs between two of them: the ball is brought,
 * they come together, break the huddle, walk to the line and wait there. When it falls behind the real game nothing is hurried
 * and nothing left out: there are breaks enough in a real game to catch up in. When there is no newer play everybody comes
 * together where it will go on, and that play begins out of their huddle. Nothing is told before the picture has shown it.
 *
 * <p>Knows neither a room nor Minecraft: whoever has a screen calls {@link #tick} and draws. Scenes are made in the background.
 */
public final class LiveShow {

    /** Where the game comes from. Asked on the thread that ticks, but for the rosters. */
    public interface News {
        /** What is known now; asking has it read again when that is due. */
        FootballFeed.Answer<Tape> game();

        /** When it was last read well, by {@link #now}. */
        long read();

        /** In the background; null while it is on its way. */
        Roster roster(Team team);

        /** This week's games, null while they are on their way. */
        List<Game> games();

        /** Milliseconds; with a recorded game the time it was then. */
        long now();
    }

    /** So many plays back one comes in, as in the owner's own program. */
    static final int BACK = 2;
    /** Without anybody in the room it goes on for so long, then nothing is read any more. */
    static final long LINGERS = 30_000;
    /** How long the first play may wait for the rosters, and one who comes back for a new answer. */
    private static final long PATIENCE = 6_000;
    /** The break between the halves, and how long the final score stays alone. */
    static final long HALFTIME = 13 * 60_000;
    static final long SETTLED = 10 * 60_000;
    /** After a play they stand there for a moment, and what happened can be read. */
    private static final double QUIET = 2;
    /** The wave goes round for a while when nothing happens for longer. */
    private static final double WAVE_EVERY = 40;
    private static final double WAVE_FOR = 9;

    /** So long the men are still there when it is halftime or over. */
    private static final long LEAVES = 12_000;

    /** So long a play waits for somebody who is still talking, seconds. */
    static final double HOLDS = 2.2;
    /** The stadium fills so long before the kickoff, and is empty so long after the whistle. */
    private static final long COME = 60 * 60_000;
    private static final long HOME = 150_000;
    /** A play worth seeing once more while there is nothing new: so many yards, and so long everybody has waited by then. */
    private static final double FAR = 30;
    private static final double AGAIN_AFTER = 5;
    private static final double SLOW = 0.5;
    /** In the long break the best of the first half is shown, one play after the other; so long the card stays between two. */
    private static final double CARD = 45;

    /** After so long there is something to read, each line for so long. */
    private static final double READS = 14;
    private static final double LINE = 7;
    /** Nothing to read is taken away sooner than this, milliseconds. */
    private static final long SHORTEST = 1000;

    private enum What { PLAY, POINT, WAIT, AGAIN }

    /**
     * A scene to be made. {@code told}: only for a WAIT, the words and the place. {@code notice}: these words first.
     * {@code same}: they stand together there already (WAIT), it was on just now (AGAIN), the card comes back (PLAY).
     */
    private record Step(What what, Tape tape, int index, Play play, Play told, String notice, Reel.Left before, boolean same) {
    }

    private record Made(Step step, Reel.Scene scene, boolean failed) {
    }

    private final News news;
    private final Executor background;
    private final ZoneId zone;
    private final Consumer<String> log;
    /** It was on before the server went down: then it is no replay, even when it is over by now. */
    private final boolean again;

    private final Follow follow = new Follow();
    private Tape tape;
    private boolean replay;
    private boolean old;
    private String oldWords = "";
    private long since;
    private long seen;
    private boolean asleep;
    private long woke;

    private boolean working;
    private volatile Made made;
    private Step on;
    private Reel.Left left;
    private Picture.Ready ready;
    private double at;
    private double length;
    private double began;
    /** Has any play been on? */
    private boolean acted;
    private boolean cut;
    /** A touchdown already shown whose extra point has come only now. */
    private String owed;
    private String correct;
    private long half;
    private long over;
    private List<Game> games;
    private long gamesAsked;
    private double pace = 1;
    private String place = "";
    /** How long they stood together in the scenes before this one, seconds; what is to be read meanwhile, and since when. */
    private double stood;
    private String saying = "";
    private long turned;
    /** Where they stand together already, in a word, since the last play. */
    private String gathered = "";
    private boolean paused;
    /** Plays shown a second time already; with "half " before it: between the halves. */
    private final Set<String> twice = new HashSet<>();

    /**
     * @param again it goes on after a restart: a game that is over by now is only told, not played through
     * @param log   what is decided, for whoever wants to know
     */
    public LiveShow(News news, Executor background, ZoneId zone, boolean again, Consumer<String> log) {
        this.news = news;
        this.background = background;
        this.zone = zone;
        this.again = again;
        this.log = log;
        this.since = news.now();
        this.seen = since;
    }

    // ---- what is on the screen ---------------------------------------------------------------------------------------

    /** Null as long as nothing is known of the game. */
    public Picture.Ready ready() {
        return ready;
    }

    /** The second of its show. */
    public double at() {
        return at;
    }

    /** Is everything somewhere else since it was last asked? Then nothing glides there. */
    public boolean cut() {
        boolean was = cut;
        cut = false;
        return was;
    }

    public Tape tape() {
        return tape;
    }

    /** The place on the tape of the play that is on or was on last, -1 before the first. */
    public int index() {
        Play p = follow.current();
        return p == null ? -1 : place(tape, p.id());
    }

    // ---- for the loudspeaker ----

    /** Is nothing new on now, and nobody knows for how long? What is shown once more was heard already. */
    public boolean waits() {
        return on == null || on.what == What.WAIT || again() || empty();
    }

    /** Is the final score on the screen, and not only a game that was not played? */
    public boolean ended() {
        return over > 0 && tape.state() == Tape.State.OVER;
    }

    /** The second of its show the scene that is on came on at. */
    public double began() {
        return began;
    }

    /** The scene that has just come on begins so much later: somebody may finish his sentence, but not for long. */
    public void hold(double seconds) {
        at -= Math.max(0, Math.min(HOLDS, seconds));
    }

    /** How much of the stadium's murmur there is, 0 to 1: they come in an hour before it, and go home after it. */
    public double murmur() {
        long now = news.now();
        if (tape == null || tape.state() == Tape.State.OFF) {
            return 0;
        }
        if (over > 0) {
            return acted ? Math.max(0, 1 - (now - over) / (double) HOME) : 0;
        }
        if (follow.current() == null) {
            return now < tape.kickoff() - COME ? 0 : 0.5;
        }
        return empty() || halftime() ? 0.6 : 1;
    }

    public double pace() {
        return pace;
    }

    /** Is a play on, and not only a break or the time between two? */
    public boolean playing() {
        return on != null && (on.what == What.PLAY || on.what == What.POINT) && on.play.kind().acted();
    }

    /** Is something shown for the second time: an instant replay, or the best of the first half? */
    public boolean again() {
        return on != null && on.what == What.AGAIN;
    }

    /** For whoever counts: has another play begun since that show was on, one with players in it and not an extra point? */
    boolean begun(Object since) {
        return on != null && on.what == What.PLAY && on.play.kind().acted() && ready.show() != since;
    }

    public boolean replay() {
        return replay;
    }

    /**
     * How many timeouts the home team and the visitors have left at the play that is on; the sentences number them, so one that
     * is missing does no harm. Three in each half, two in an overtime.
     */
    public int[] timeouts() {
        if (tape == null || over > 0 || again()) {
            return null;
        }
        int at = index();
        int half = 0;
        int[] left = {3, 3};
        for (int i = 0; i <= at; i++) {
            Play p = tape.plays().get(i);
            int now = p.quarter() <= 4 ? (p.quarter() + 1) / 2 : 3;
            if (now != half) {
                half = now;
                left = now < 3 ? new int[]{3, 3} : new int[]{2, 2};
            }
            Matcher m = p.kind() == Kind.TIMEOUT ? TIMEOUT.matcher(p.text()) : null;
            if (m != null && m.find()) {
                int side = m.group(1).equals(tape.home().name()) ? 0 : 1;
                left[side] = Math.max(0, Math.min(left[side] - 1, (now < 3 ? 3 : 2) - Integer.parseInt(m.group(2))));
            }
        }
        return left;
    }

    private static final Pattern TIMEOUT = Pattern.compile("^Timeout, (.+?) \\(number (\\d)\\)");

    /** The game is over, and so it has been told for a while: nobody needs to take it up again. */
    public boolean over() {
        return over > 0 && news.now() - over > SETTLED;
    }

    public Picture.Badge badge() {
        if (tape == null) {
            return null;
        }
        if (paused) {
            return new Picture.Badge("PAUSED", 0x3A4250);
        }
        if (over > 0) {
            return new Picture.Badge("FINAL", 0x3A4250);
        }
        if (replay || again()) {
            return new Picture.Badge(replay ? "REPLAY" : halftime() ? "FIRST HALF" : "INSTANT REPLAY", 0x3A4250);
        }
        return tape.state() == Tape.State.BEFORE ? new Picture.Badge("COMING UP", 0x24508A)
                : tape.state() == Tape.State.OFF ? null : new Picture.Badge("LIVE", 0xC8102E); // a whistle not shown yet is not told
    }

    /** For a finished game: it goes on after the play with that id. Before the first tick. */
    public void place(String id) {
        place = id;
    }

    /** The id of the play that is on or was on last; empty before the first. */
    public String place() {
        return follow.current() == null ? "" : follow.current().id();
    }

    // ---- replays only ------------------------------------------------------------------------------------------------

    public void pause(boolean on) {
        paused = on && replay;
    }

    public boolean paused() {
        return paused;
    }

    /** 1, 2 or 4 times as fast; only a replay can be hurried. */
    public double pace(boolean faster) {
        pace = !replay ? 1 : Math.max(1, Math.min(4, faster ? pace * 2 : pace / 2));
        return pace;
    }

    /** On to the next play at once; only in a replay. */
    public boolean skip() {
        if (replay && on != null) {
            at = Math.max(at, length + 60);
            paused = false;
            return true;
        }
        return false;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    /**
     * @param dt      seconds since the last time
     * @param watched is somebody there who sees it?
     */
    public void tick(double dt, boolean watched) {
        long now = news.now();
        if (watched) {
            if (asleep) {
                asleep = false;
                woke = now;
                log.accept("somebody is back");
            }
            seen = now;
        } else if (tape != null && replay) {
            return; // a replay waits for him
        } else if (now - seen > LINGERS) {
            asleep = true;
        }
        if (asleep) {
            return;
        }
        news(now);
        if (tape == null || woke > 0 && !back(now)) {
            return;
        }
        move(dt);
        Made m = made;
        if (m != null) {
            made = null;
            working = false;
            take(m, now);
        }
        if (!working && free()) {
            Step next = choose(now);
            if (next != null) {
                make(next, now);
            }
        }
        words(now);
    }

    /** He was away: as soon as there is a new answer he comes in as anybody would, unless he has hardly missed anything. */
    private boolean back(long now) {
        if (news.read() < woke && now - woke < PATIENCE) {
            return false;
        }
        woke = 0;
        if (waiting() > BACK) {
            follow.join(BACK);
            left = null;
            owed = null;
            correct = null;
            on = null;
            log.accept("comes in again, " + BACK + " plays back");
        }
        return true;
    }

    private void news(long now) {
        FootballFeed.Answer<Tape> a = news.game();
        old = a.mood() == FootballFeed.Mood.OLD;
        oldWords = a.words();
        Tape t = a.value();
        if (t == null || t == tape) {
            return;
        }
        if (tape == null) {
            tape = t;
            replay = t.state() == Tape.State.OVER && (!again || !place.isEmpty());
            follow.take(t);
            if (!replay) {
                follow.join(BACK);
            }
            for (int i = 0, at = replay ? place(t, place) : -1; i <= at; i++) {
                follow.at(t.plays().get(i));
            }
            log.accept((replay ? "a finished game, from the kickoff" : "comes in, " + t.state()) + ", " + t.plays().size() + " plays");
            return;
        }
        Play was = follow.current();
        Follow.Change c = follow.take(t);
        tape = follow.tape();
        for (Play p : c.added()) {
            if (p.kind() == Kind.PERIOD && p.quarter() == 2) {
                half = now;
            }
        }
        Play is = follow.current();
        if (was == null) {
            return;
        }
        if (c.tries().stream().anyMatch(p -> is != null && p.id().equals(is.id()))) {
            owed = is.id();
        } else if (is == null || !is.id().equals(was.id()) || is.homeScore() != was.homeScore() || is.awayScore() != was.awayScore()
                || is.td() != was.td() || is.turnover() != was.turnover()) {
            correct = is == null ? "The officials took that play back." : "Changed by the officials: " + is.text();
            log.accept("CORRECTED " + was.id() + ": " + correct);
        }
    }

    /** Plays with players in them that have not been on yet; none in a replay, where nothing is late. */
    private int waiting() {
        if (replay || tape == null) {
            return 0;
        }
        int n = 0;
        for (Play p : follow.rest()) {
            n += p.kind().acted() ? 1 : 0;
        }
        return n;
    }

    private void move(double dt) {
        if (on != null && !paused) {
            at += dt * (again() && !halftime() ? SLOW : pace);
        }
    }

    /** When they have come together in a scene that waits. */
    private double together() {
        double breaks = ready.show().breaksAt();
        return breaks > 0 ? breaks : length;
    }

    /** How it leaves the screen just now: a scene that waits may end at any moment. */
    private Reel.Left leaves() {
        return left == null || on == null || on.what != What.WAIT || at >= length ? left
                : new Reel.Left(ready.show().stance(at), left.men(), left.end());
    }

    /** May something else come on now? */
    private boolean free() {
        if (on == null) {
            return true;
        }
        if (on.what == What.WAIT) {
            return news.now() - turned >= SHORTEST && at >= Math.max(on.told.offense() == Side.NONE ? 0 : together(), on.notice.isEmpty() ? 0 : 5);
        }
        if (on.what == What.AGAIN) {
            return at >= length;
        }
        if (on.what == What.PLAY && !on.play.kind().acted()) {
            return at >= (on.play.kind() == Kind.PERIOD ? on.play.quarter() == 2 ? 10 : 7 : 5);
        }
        return at >= length + QUIET;
    }

    // ---- what comes next ---------------------------------------------------------------------------------------------

    private Step choose(long now) {
        Play is = follow.current();
        if (owed != null) {
            String id = owed;
            owed = null;
            if (is != null && is.id().equals(id)) {
                return step(What.POINT, is, null, "");
            }
        }
        for (Play p; (p = follow.next()) != null; follow.at(p)) {
            if (p.kind() != Kind.END && !(p.kind() == Kind.NOTE && p.text().length() < 4)) {
                return step(What.PLAY, p, null, "");
            }
            log.accept("left out " + p.kind() + " " + p.text());
        }
        is = follow.current();
        if (tape.state() == Tape.State.OVER || tape.state() == Tape.State.OFF) {
            if (over > 0) {
                return null;
            }
            over = now;
            log.accept("OVER " + score(tape.homeScore(), tape.awayScore()));
            return step(What.WAIT, is, still("over", 0, "Final", tape.homeScore(), tape.awayScore()), "");
        }
        if (is == null) {
            return on != null && on.told != null && on.told.id().equals("before") ? null
                    : new Step(What.WAIT, tape, -1, null, new Play("before", 0, "Soon", Side.HOME, Kind.NOTE, 50, Double.NaN, 50, 0, 0, 0, false, Side.NONE,
                    false, false, Side.NONE, Play.Extra.NONE, List.of(), "", 0, 0), "", null, false);
        }
        if (correct != null) {
            String what = correct;
            correct = null;
            return step(What.WAIT, is, waits(is), what);
        }
        boolean was = again();
        if (halftime()) {
            if (was || on != null && on.what == What.WAIT && at > 6) {
                return new Step(What.PLAY, tape, place(tape, is.id()), is, null, "", null, true); // the card
            }
            Play best = at < CARD ? null : best();
            return best == null ? null : again(best, false);
        }
        Play told = waits(is);
        boolean together = told.offense() != Side.NONE && where(told).equals(gathered);
        if (on != null && on.what == What.WAIT) {
            if (at > together() + AGAIN_AFTER && worth(last())) {
                return again(last(), true);
            }
            if (at < length || !together) {
                return null; // it is as it is
            }
        }
        if (on != null && on.what != What.WAIT && !was && !on.play.kind().acted() && told.offense() == Side.NONE) {
            return null;
        }
        return together ? new Step(What.WAIT, tape, place(tape, is.id()), is, told, "", leaves(), true) : step(What.WAIT, is, told, "");
    }

    /** Is it the break between the halves? */
    private boolean halftime() {
        Play is = follow.current();
        return !replay && over == 0 && is != null && is.kind() == Kind.PERIOD && is.quarter() == 2;
    }

    private Step again(Play p, boolean now) {
        twice.add(p.id());
        return new Step(What.AGAIN, tape, place(tape, p.id()), p, null, "", null, now);
    }

    /** The last play with players in it that was shown. */
    private Play last() {
        for (int i = index(); i >= 0; i--) {
            if (tape.plays().get(i).kind().acted()) {
                return tape.plays().get(i);
            }
        }
        return null;
    }

    /** Would they show it once more on TV? A touchdown, the ball lost, or a long way. */
    private boolean worth(Play p) {
        return p != null && !replay && !twice.contains(p.id()) && big(p);
    }

    static boolean big(Play p) {
        return p.kind().acted() && (p.td() != Side.NONE || p.safety() || p.turnover() || p.kind() == Kind.INTERCEPTION
                || (p.kind() == Kind.RUN || p.kind() == Kind.PASS) && Math.abs(p.x1() - p.x0()) >= FAR);
    }

    /** The next of the first half's best that was not on again in this break: what brought points, and what was worth it then. */
    private Play best() {
        for (int i = 0; i < index(); i++) {
            Play p = tape.plays().get(i);
            if (!twice.contains("half " + p.id()) && (big(p) || p.kind() == Kind.FIELD_GOAL && p.good())) {
                twice.add("half " + p.id());
                return p;
            }
        }
        return null;
    }

    private Step step(What what, Play p, Play told, String notice) {
        correct = what == What.WAIT ? correct : null;
        return new Step(what, tape, p == null ? -1 : place(tape, p.id()), p, told, notice, what == What.POINT || empty() || halftime() ? null : leaves(), false);
    }

    /** After a score there is a kickoff. */
    private static boolean kicks(Play told, Play is) {
        return is != null && told.offense() != Side.NONE && told.x0() == (told.offense() == Side.HOME ? 35 : 65)
                && (is.td() != Side.NONE || is.kind() == Kind.FIELD_GOAL && is.good());
    }

    /** Is nobody on the field: before the game, in the break between the halves, and when it is over? */
    public boolean empty() {
        if (tape == null || on == null) {
            return true;
        }
        if (over > 0) {
            return news.now() - over > LEAVES;
        }
        return follow.current() == null || on.what == What.PLAY && on.play.kind() == Kind.PERIOD && on.play.quarter() == 2 && at > LEAVES / 1000.0;
    }

    private static String where(Play told) {
        return told.offense() + " " + Math.round(told.x0());
    }

    /** A break or a flag changes nothing about where they come together: that is after the last play with players in it. */
    private Play waits(Play p) {
        Play from = p;
        for (int i = place(tape, p.id()); i > 0 && (from.kind() == Kind.TIMEOUT || from.kind() == Kind.NOTE || from.kind() == Kind.END
                || from.kind() == Kind.PERIOD && from.quarter() % 2 == 1 && from.quarter() < 5); ) {
            from = tape.plays().get(--i);
        }
        return waits(from, p);
    }

    /**
     * Where it will most likely go on after that play, and who has the ball then: only for where they come together.
     *
     * @param is what is told of meanwhile: that play, or a break after it
     */
    static Play waits(Play p, Play is) {
        Side has = p.offense();
        double x = p.x1();
        if (p.td() != Side.NONE && p.xp() == Play.Extra.NONE || p.kind() == Kind.TIMEOUT || p.kind() == Kind.PERIOD || p.kind() == Kind.NOTE
                || p.kind() == Kind.END) {
            has = Side.NONE; // the extra point is still to come, or nobody knows more: they stay
        } else if (p.td() != Side.NONE || p.kind() == Kind.FIELD_GOAL && p.good()) {
            has = p.td() != Side.NONE ? p.td() : has;
            x = has == Side.HOME ? 35 : 65;
        } else if (p.safety()) {
            x = has == Side.HOME ? 20 : 80;
        } else if (p.kind() == Kind.FIELD_GOAL) {
            has = has.other();
            x = p.x0();
        } else if (p.kind() == Kind.KICKOFF || p.kind() == Kind.PUNT || p.kind() == Kind.INTERCEPTION || p.kind() == Kind.FUMBLE) {
            has = p.recovered() != Side.NONE ? p.recovered() : p.kind() == Kind.FUMBLE && !p.turnover() ? has : has.other();
            if (x < 0 || x > 100) {
                double out = p.kind() == Kind.KICKOFF ? 35 : 20;
                x = x < 0 ? out : 100 - out;
            }
        } else if (p.down() == 4 && p.kind() != Kind.PENALTY && (x - p.x0()) * has.way() < p.togo()) {
            has = has.other();
        }
        if (Double.isNaN(x)) {
            has = Side.NONE;
        }
        return new Play("wait " + is.id(), is.quarter(), is.clock(), has, Kind.NOTE, has == Side.NONE ? x : Math.max(3, Math.min(97, x)), Double.NaN, x, 0, 0, 0,
                false, Side.NONE, false, false, Side.NONE, Play.Extra.NONE, List.of(), is.text(), is.homeScore(), is.awayScore());
    }

    private static Play still(String id, int quarter, String clock, int home, int away) {
        return new Play(id, quarter, clock, Side.NONE, Kind.NOTE, Double.NaN, Double.NaN, Double.NaN, 0, 0, 0, false, Side.NONE, false, false, Side.NONE,
                Play.Extra.NONE, List.of(), "", home, away);
    }

    // ---- scenes ------------------------------------------------------------------------------------------------------

    private void make(Step s, long now) {
        working = true;
        boolean late = now - since > PATIENCE;
        try {
            background.execute(() -> {
                Made out;
                try {
                    Roster home = news.roster(s.tape.home());
                    Roster away = news.roster(s.tape.away());
                    if ((home == null || away == null) && !late) {
                        out = new Made(s, null, false);
                    } else {
                        com.dierks.homecraft.pack.FootballArt.prepare();
                        out = new Made(s, s.what == What.AGAIN ? Reel.again(s.tape, s.index, s.same, home == null ? Roster.NOBODY : home,
                                away == null ? Roster.NOBODY : away) : s.what == What.WAIT && s.same
                                ? Reel.strolling(s.told, s.before, s.told.id() + now)
                                : s.what == What.WAIT ? Reel.waiting(s.told, kicks(s.told, s.play), s.before) : Reel.scene(s.tape, s.index,
                                home == null ? Roster.NOBODY : home, away == null ? Roster.NOBODY : away, s.before), false);
                    }
                } catch (Throwable e) { // one strange play must not stop the evening
                    log.accept("TROUBLE " + (s.play == null ? "" : s.play.id()) + " " + e);
                    out = new Made(s, null, true);
                }
                made = out;
            });
        } catch (RuntimeException e) { // the server is going down
            working = false;
        }
    }

    private void take(Made m, long now) {
        Step s = m.step;
        if (m.scene == null) {
            if (m.failed && s.what == What.PLAY) {
                follow.at(s.play);
            }
            return;
        }
        if (s.what != What.WAIT) {
            int i = place(tape, s.play.id());
            if (i < 0 || !tape.plays().get(i).equals(s.play)) {
                return; // it has changed meanwhile: look again
            }
        }
        if (s.what == What.PLAY) {
            follow.at(s.play);
        }
        boolean was = again();
        if (s.what == What.WAIT) {
            gathered = where(s.told);
        } else if (s.what != What.AGAIN && s.play.kind().acted()) {
            gathered = "";
        }
        Show show = m.scene.ready().show();
        stood = s.what == What.WAIT && s.same && on != null && on.what == What.WAIT ? stood + at - (on.same ? 0 : together()) : 0;
        left = s.what == What.AGAIN ? leaves() : m.scene.left();
        on = s;
        ready = m.scene.ready();
        length = show.length();
        at = s.what == What.PLAY && s.same ? LEAVES / 1000.0 + 1 : 0; // nobody comes back onto the field for it
        cut = was || s.before == null || !ready.walks();
        if (s.what == What.AGAIN) {
            at = Math.max(0, show.snapAt() - 1.5);
            length = Math.min(show.overAt() + 3, show.extraAt() > 0 ? show.extraAt() : show.length() + 1);
        }
        if (s.what == What.POINT) {
            at = Math.max(0, show.extraAt());
            cut = true;
        }
        began = at;
        acted |= s.what == What.PLAY && s.play.kind().acted();
        log.accept(s.what + " " + (s.play == null || s.what == What.WAIT ? s.told.id() + " " + s.told.offense() + " " + Math.round(s.told.x0())
                : s.play.id() + " " + s.play.kind() + " Q" + s.play.quarter() + " " + s.play.clock() + " | " + s.play.text())
                + String.format(Locale.ROOT, " | from %.1f of %.1f s%s, %d more waiting", at, length, cut ? ", cut" : "", waiting()));
    }

    private static int place(Tape t, String id) {
        for (int i = 0; i < t.plays().size(); i++) {
            if (t.plays().get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    // ---- words -------------------------------------------------------------------------------------------------------

    /** While nothing happens the words change, and the wave goes round now and then. */
    private void words(long now) {
        if (on == null || on.what == What.POINT || on.what == What.AGAIN || on.what == What.PLAY && (on.play.kind().acted() || on.play.kind() == Kind.PENALTY)) {
            return;
        }
        if (working) {
            return; // something else comes at once
        }
        Play p = ready.play();
        boolean walks = on.what == What.WAIT && on.told.offense() != Side.NONE;
        // a new scene of the same long break goes on with the words; else they come together first, or somebody reads what there is
        double waited = on.same && walks ? Math.max(0, stood + at) : at - (walks ? together() : on.what == What.WAIT ? 4 : 6);
        String say;
        Play is = follow.current();
        if (is == null) {
            say = "";
        } else if (over > 0 || is.kind() == Kind.PERIOD && on.what == What.PLAY) {
            say = tape.state() == Tape.State.OFF || replay && over == 0 ? "" : reading(at, "");
        } else if (!on.notice.isEmpty() && (at < 4 || waited < 0)) {
            say = on.notice;
        } else if (waited < 0 || replay) {
            say = is.text();
        } else {
            String until = old && news.now() - news.read() > 30_000 ? oldWords : delayed() ? "The game is delayed. It goes on by itself here."
                    : is.td() != Side.NONE && is.xp() == Play.Extra.NONE ? "Waiting for the extra point..." : "Waiting for the next play...";
            until = is.kind() == Kind.TIMEOUT || is.kind() == Kind.PERIOD ? is.text() + " " + until : until;
            say = until.endsWith("next play...") ? reading(waited, until) : until;
        }
        if (!say.equals(saying)) {
            saying = say;
            turned = now;
        }
        Kind kind = on.what == What.PLAY ? on.play.kind() : waited > WAVE_EVERY / 2 && waited % WAVE_EVERY < WAVE_FOR ? Kind.TIMEOUT : Kind.NOTE;
        if (!say.equals(p.text()) || kind != p.kind()) {
            ready = ready.telling(new Play(p.id(), p.quarter(), p.clock(), p.offense(), kind, p.x0(), p.xc(), p.x1(), 0, 0, 0, false, Side.NONE, false, false,
                    Side.NONE, Play.Extra.NONE, List.of(), say, p.homeScore(), p.awayScore()));
        }
    }

    /** In a long break there is something to read now and then, one line after the other. */
    private String reading(double waited, String until) {
        if (waited < READS) {
            return until;
        }
        String key = place() + " " + tape.plays().size();
        if (!key.equals(readKey)) {
            readKey = key;
            reads = new ArrayList<>(SoFar.lines(tape, index(), over == 0));
            reads.add("");
        }
        String line = reads.get((int) ((waited - READS) / LINE) % reads.size());
        return line.isEmpty() ? until : line;
    }

    private String readKey = "";
    private List<String> reads = List.of();

    private boolean delayed() {
        String d = tape.detail().toLowerCase(Locale.ROOT);
        return d.contains("delay") || d.contains("suspend");
    }

    /** Big words, when nobody plays; null for none. */
    public Picture.Card card() {
        if (tape == null || on == null) {
            return null;
        }
        long now = news.now();
        String title = tape.away().name() + " at " + tape.home().name();
        if (over > 0) {
            if (tape.state() == Tape.State.OFF) {
                return new Picture.Card(title, List.of(tape.detail().isEmpty() ? "Not played today" : tape.detail()));
            }
            List<String> rows = new ArrayList<>();
            rows.add(score(tape.homeScore(), tape.awayScore()));
            if (now - over > 60_000) {
                String next = next(now);
                if (!next.isEmpty()) {
                    rows.add(next);
                }
            }
            return new Picture.Card("Final", rows);
        }
        Play is = follow.current();
        if (is == null) {
            return new Picture.Card(title, List.of(starts(now)));
        }
        if (on.what == What.PLAY && on.play.kind() == Kind.PERIOD) {
            int q = on.play.quarter();
            List<String> rows = new ArrayList<>();
            rows.add(score(on.play.homeScore(), on.play.awayScore()));
            if (q == 2 && !replay) {
                long left = half > 0 ? half + HALFTIME - now : 0;
                rows.add(left > 90_000 ? "The second half starts in about " + Math.round(left / 60_000.0) + " minutes"
                        : half > 0 ? "The second half starts any moment now" : "The second half starts by itself");
            } else if (q == 4 && on.play.homeScore() == on.play.awayScore()) {
                rows.add("Overtime!");
            }
            return new Picture.Card(q == 2 ? "Halftime" : q == 4 ? "End of regulation" : q > 4 ? "End of the overtime period" : "End of the " + Picture.quarter(q)
                    + " quarter", rows);
        }
        return null;
    }

    private String score(int home, int away) {
        return tape.away().name() + " " + away + "   " + tape.home().name() + " " + home;
    }

    /** "Kickoff at 7:15 PM, in 43 minutes" */
    private String starts(long now) {
        if (delayed()) {
            return "The start is delayed. It begins by itself here.";
        }
        long left = tape.kickoff() - now;
        if (tape.kickoff() <= 0 || left <= 0) {
            return "It starts any moment now";
        }
        String at = "Kickoff " + (left > 18 * 3_600_000L ? "on " : "at ") + clock(tape.kickoff(), left > 18 * 3_600_000L);
        long minutes = (left + 59_999) / 60_000;
        return left > 18 * 3_600_000L ? at : at + ", in " + (minutes >= 120 ? hours(minutes) : minutes > 1 ? minutes + " minutes" : "a minute");
    }

    /** "2 hours", "2 and a half hours" */
    private static String hours(long minutes) {
        long halves = Math.round(minutes / 30.0);
        return halves / 2 + (halves % 2 == 1 ? " and a half" : "") + " hours";
    }

    private String clock(long when, boolean day) {
        return DateTimeFormatter.ofPattern(day ? "EEEE h:mm a" : "h:mm a", Locale.US).format(Instant.ofEpochMilli(when).atZone(zone));
    }

    /** The next game on the list, looked for once and then every half an hour. */
    private String next(long now) {
        if (games == null || now - gamesAsked > 30 * 60_000) {
            List<Game> g = news.games();
            if (g != null) {
                games = g;
                gamesAsked = now;
            }
        }
        Game soon = null;
        for (Game g : games == null ? List.<Game>of() : games) {
            if (g.state() == Tape.State.BEFORE && g.kickoff() > now && (soon == null || g.kickoff() < soon.kickoff())) {
                soon = g;
            }
        }
        return soon == null ? "" : "Next: " + soon.title() + ", " + clock(soon.kickoff(), true);
    }
}
