package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * What was begun in the castle, how far it came, and whether anybody finished it. A child runs off to the next thing as she
 * likes; so two are told:
 * <ul>
 *   <li><b>the castle, now</b>: which games were left in the middle and wait to be gone on with ({@link #waiting}), for the
 *   bud among the roses and for Lady Thimble, who offers each of them once ({@link #offer});</li>
 *   <li><b>a grown-up, afterwards</b>: the last visits in plain lines ({@code /hcm games castle story}).</li>
 * </ul>
 * An activity says {@link #begins} when a new one begins, {@link #goes} once a second while there is one, and {@link #gone}
 * when it was put away unfinished; that one is finished {@link CastleEvening#finished} says. Nothing here is ever shown to
 * a player, and nothing in a game depends on it.
 *
 * <p>Kept is one line for each of the last {@value #KEPT} visits, written when somebody goes home.
 */
final class CastleStory implements CastleRoom {

    /** So many visits are kept, and so many are told at once. */
    static final int KEPT = 40;
    static final int TOLD = 6;

    /** One game of one visit. */
    record Played(CastleActivity what, SkillLevel level, boolean finished, int seconds, String where) {
    }

    /** One visit of one player. */
    record Visit(long came, int seconds, String name, List<Played> games) {
    }

    /** A game that is on, or was in this visit. */
    private static final class Play {
        final CastleActivity what;
        final Set<UUID> who = new LinkedHashSet<>();
        final Set<UUID> finished = new LinkedHashSet<>();
        SkillLevel level;
        int seconds;
        String where = "at the very beginning";
        /** Nobody is at it now. */
        boolean left;
        /** It was left in the middle when one of them finished another: now is the time to offer it, once. */
        boolean due;
        boolean offered;
        boolean over;

        Play(CastleActivity what, SkillLevel level) {
            this.what = what;
            this.level = level;
        }
    }

    private CastleEvening.Store store;
    private LongSupplier clock = System::currentTimeMillis;
    private Supplier<Logger> log = () -> Logger.getLogger("HomeCraftMgmt");
    private List<Visit> kept;
    private final Map<UUID, Long> came = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    /** Everything played since the castle was last empty, and what is on of each kind. */
    private final List<Play> plays = new ArrayList<>();
    private final Map<CastleActivity, Play> on = new EnumMap<>(CastleActivity.class);

    /** Where it is kept, and what time it is (ms). */
    void keep(CastleEvening.Store store, LongSupplier clock, Supplier<Logger> log) {
        this.store = store;
        this.clock = clock;
        this.log = log;
        this.kept = null;
    }

    // ---- told by the activities ----------------------------------------------------------------------------------------

    /** A new one: the first cup on the table, a frog tapped, the tiara stolen. */
    void begins(CastleActivity what, SkillLevel level, Collection<UUID> who) {
        gone(what);
        Play p = new Play(what, level);
        p.who.addAll(who);
        plays.add(p);
        on.put(what, p);
    }

    /**
     * Once a second, while there is one.
     *
     * @param who   whoever takes part
     * @param where how far it is, after the word "stopped" ({@code at step 4 of 12}); no comma, no semicolon
     * @param there whether anybody is at it
     */
    void goes(CastleActivity what, SkillLevel level, Collection<UUID> who, String where, boolean there) {
        Play p = on.get(what);
        if (p == null || p.over) {
            return;
        }
        p.level = level;
        p.who.addAll(who);
        p.where = where;
        p.left = !there;
        p.due &= p.left;
        p.seconds += there ? 1 : 0;
    }

    /** It is put away, finished or not. */
    void gone(CastleActivity what) {
        Play p = on.remove(what);
        if (p != null) {
            p.over = true;
        }
    }

    /** These finished it ({@link CastleEvening} says so). */
    void finished(CastleActivity what, SkillLevel level, Collection<UUID> who) {
        Play p = on.get(what);
        if (p == null || p.over) {
            p = new Play(what, level == null ? SkillLevel.EASY : level); // nobody had said that it began
            plays.add(p);
        }
        p.level = level == null ? p.level : level;
        p.who.addAll(who);
        p.finished.addAll(who);
        p.over = true;
        on.values().stream().filter(o -> !o.over && o.left && !Collections.disjoint(o.who, who)).forEach(o -> o.due = true);
    }

    // ---- what waits to be gone on with -----------------------------------------------------------------------------------

    /** The games nobody is at now, begun by somebody who is still in the castle. */
    List<CastleActivity> waiting() {
        return on.values().stream().filter(p -> !p.over && p.left && !p.who.isEmpty()).map(p -> p.what).toList();
    }

    /** The games somebody is at now. */
    List<CastleActivity> playing() {
        return on.values().stream().filter(p -> !p.over && !p.left).map(p -> p.what).toList();
    }

    /** Whether one is begun and not finished, whoever is at it. */
    boolean open(CastleActivity what) {
        return on.containsKey(what) && !on.get(what).over;
    }

    /** Whether there is something to offer now that another game is finished ({@link #offer}), and nobody is at one. */
    boolean offers() {
        return playing().isEmpty() && on.values().stream().anyMatch(CastleStory::offered);
    }

    private static boolean offered(Play p) {
        return p.due && !p.over && !p.offered && !p.who.isEmpty();
    }

    /** What to offer: each only once, whatever comes of it. @return {@code null}: nothing */
    CastleActivity offer() {
        for (Play p : on.values()) {
            if (offered(p)) {
                p.offered = true;
                return p.what;
            }
        }
        return null;
    }

    // ---- coming and going ---------------------------------------------------------------------------------------------------

    @Override
    public void came(Player player) {
        came.put(player.getUniqueId(), clock.getAsLong());
        names.put(player.getUniqueId(), player.getName());
    }

    @Override
    public void left(UUID player) {
        Visit v = visit(player);
        if (v != null) {
            all().add(v);
            save();
        }
        came.remove(player);
        names.remove(player);
        plays.forEach(p -> p.who.remove(player));
    }

    @Override
    public void stop() {
        for (UUID id : List.copyOf(came.keySet())) { // the server stops with them in it
            left(id);
        }
        plays.clear();
        on.clear();
    }

    /** Their visit as it is up to now, or {@code null} when they aren't here. */
    private Visit visit(UUID player) {
        Long since = came.get(player);
        if (since == null) {
            return null;
        }
        List<Played> games = new ArrayList<>();
        for (Play p : plays) {
            if (p.who.contains(player)) {
                games.add(new Played(p.what, p.level, p.finished.contains(player), p.seconds, p.where));
            }
        }
        return new Visit(since, (int) Math.max(0, (clock.getAsLong() - since) / 1000), names.get(player), games);
    }

    // ---- what is kept -----------------------------------------------------------------------------------------------------------

    private List<Visit> all() {
        if (kept == null) {
            try {
                kept = read(store == null ? null : store.load());
            } catch (Exception e) {
                log.get().log(Level.WARNING, "Rosebell Castle: the last visits couldn't be read", e);
                return new ArrayList<>(); // it is only a story: this one is lost, and nothing is written over the others
            }
        }
        return kept;
    }

    private void save() {
        if (kept == null || store == null) {
            return;
        }
        while (kept.size() > KEPT) {
            kept.remove(0);
        }
        try {
            store.save(write(kept));
        } catch (Exception e) {
            log.get().log(Level.WARNING, "Rosebell Castle: the last visit couldn't be saved; it is with the next one", e);
        }
    }

    /** A line a visit: when, how long, who, and its games, each with its five words. */
    static String write(List<Visit> visits) {
        StringBuilder out = new StringBuilder();
        for (Visit v : visits) {
            out.append(v.came()).append('|').append(v.seconds()).append('|').append(v.name()).append('|');
            for (int i = 0; i < v.games().size(); i++) {
                Played g = v.games().get(i);
                out.append(i == 0 ? "" : ";").append(String.join(",", g.what().id(), g.level().id(), g.finished() ? "1" : "0",
                        String.valueOf(g.seconds()), g.where()));
            }
            out.append('\n');
        }
        return out.toString();
    }

    /** What {@link #write} wrote; a line that is no such line is left out. */
    static List<Visit> read(String text) {
        List<Visit> out = new ArrayList<>();
        for (String line : text == null ? new String[0] : text.split("\n")) {
            String[] part = line.split("\\|", -1);
            try {
                List<Played> games = new ArrayList<>();
                for (String game : part[3].isEmpty() ? new String[0] : part[3].split(";")) {
                    String[] g = game.split(",", 5);
                    CastleActivity what = CastleActivity.of(g[0]);
                    SkillLevel level = SkillLevel.of(g[1]);
                    if (what != null && level != null) {
                        games.add(new Played(what, level, g[2].equals("1"), Integer.parseInt(g[3]), g[4]));
                    }
                }
                out.add(new Visit(Long.parseLong(part[0]), Integer.parseInt(part[1]), part[2], games));
            } catch (RuntimeException e) {
                // a line of another version
            }
        }
        return out;
    }

    // ---- told to a grown-up ------------------------------------------------------------------------------------------------------

    /** Every visit that is known, the last one last; whoever is in now comes at the end. */
    private List<Visit> visits(String name) {
        List<Visit> out = new ArrayList<>(all());
        came.keySet().stream().map(this::visit).sorted(Comparator.comparingLong(Visit::came)).forEach(out::add);
        out.removeIf(v -> name != null && !v.name().equalsIgnoreCase(name));
        return out;
    }

    /**
     * The last visits, the newest first, and then for each game how often it was begun and finished, and where most stop.
     *
     * @param name only this player's; {@code null}: everybody's
     */
    List<String> lines(String name, ZoneId zone) {
        List<Visit> all = visits(name);
        List<String> out = new ArrayList<>();
        if (all.isEmpty()) {
            out.add(name == null ? "Nobody has been in the castle yet." : "No visit of " + name + "'s is known.");
            return out;
        }
        for (int i = all.size() - 1; i >= Math.max(0, all.size() - TOLD); i--) {
            out.add(line(all.get(i), zone));
        }
        out.add("In the last " + all.size() + " visit" + (all.size() == 1 ? "" : "s") + ":");
        for (CastleActivity a : CastleActivity.values()) {
            out.add(sum(a, all));
        }
        return out;
    }

    /** The last visit, for the status; {@code null}: there was none. */
    String last(ZoneId zone) {
        List<Visit> all = visits(null);
        return all.isEmpty() ? null : "last visit: " + line(all.get(all.size() - 1), zone);
    }

    private static String line(Visit v, ZoneId zone) {
        String when = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.US).withZone(zone == null ? ZoneOffset.UTC : zone)
                .format(Instant.ofEpochMilli(v.came()));
        List<String> games = v.games().stream().map(CastleStory::words).toList();
        return v.name() + ", " + when + ", " + Math.max(1, Math.round(v.seconds() / 60.0)) + " min: "
                + (games.isEmpty() ? "no game begun" : String.join("; ", games));
    }

    private static String words(Played g) {
        String how = " after " + g.seconds() / 60 + ":" + String.format("%02d", g.seconds() % 60) + " (" + CastleText.animal(g.level()) + ")";
        return CastleText.game(g.what()) + (g.finished() ? " finished" : " stopped " + g.where()) + how;
    }

    private static String sum(CastleActivity a, List<Visit> all) {
        List<Played> of = all.stream().flatMap(v -> v.games().stream()).filter(g -> g.what() == a).toList();
        if (of.isEmpty()) {
            return CastleText.game(a) + ": never begun";
        }
        Map<String, Integer> stops = new HashMap<>();
        of.stream().filter(g -> !g.finished()).forEach(g -> stops.merge(g.where(), 1, Integer::sum));
        String most = stops.entrySet().stream().max(Map.Entry.<String, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey())).map(e -> ", most often stopped " + e.getKey() + " (" + e.getValue() + "x)").orElse("");
        return CastleText.game(a) + ": begun " + of.size() + "x, finished " + of.stream().filter(Played::finished).count() + "x" + most;
    }
}
