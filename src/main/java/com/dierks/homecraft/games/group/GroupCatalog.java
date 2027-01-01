package com.dierks.homecraft.games.group;

import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.golf.GolfLook;
import com.dierks.homecraft.games.trial.DropperLook;
import com.dierks.homecraft.games.trial.Tier;
import com.dierks.homecraft.games.trial.TrialKind;
import com.dierks.homecraft.pack.PlayArt;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Every game a group can play, as the Play together screen lists them (0.68.0). Pure: {@link #build} turns what is
 * open right now ({@link Source}) into {@link Entry entries}, one picture each, in the order they are shown: the
 * race courses, the Droppers, golf, then the games with a room of their own. A game that is switched off has no
 * entry; one that is on but can't be played this minute keeps its entry, greyed ({@link #plain}), with the reason in
 * its name.
 */
public final class GroupCatalog {

    /** What sort of game an entry is: it decides how a group is taken to it. */
    public enum Kind {
        /** A time-trial course raced together (parkour, Sky Rings, ice boat): one 3-2-1 for everyone. */
        RACE,
        /** A Dropper, dropped together: everyone in the shaft at once, level by level. */
        DROPPER,
        /** Mini golf together: everyone plays the same hole. */
        GOLF,
        /** Hide and Seek, in the Clubhouse's Party Room. */
        HIDE_SEEK,
        /** Hide and Seek outside, wherever the leader stands at home. */
        HIDE_OUT,
        /** The Snowball Fight, in the Hub (in season). */
        SNOWBALL,
        /** The Floor Is Lava, in its playroom. */
        LAVA,
        /** Falling Floors, in its arena. */
        FLOORS,
        /** Rosebell Castle: a visit together. */
        CASTLE
    }

    /**
     * One course the trials or golf have open.
     *
     * @param dropper whether it is a Dropper (its group mode is its own)
     * @param icon    the material's name its tile wears
     * @param stars   how hard it is, 1 to 4, shown as the number on its tile (1: no number)
     */
    public record Course(String id, String name, boolean dropper, String icon, int stars) {

        public Course(String id, String name, boolean dropper, String icon) {
            this(id, name, dropper, icon, 1);
        }
    }

    /**
     * The picture a course's tile wears. There are three or four parkours and Droppers side by side, and a child who
     * can't read tells them apart by this alone, so each has its own: a parkour is a block to jump on, green, yellow,
     * red or black by how hard it is; a Dropper has the picture it has everywhere ({@link DropperLook}), by its id. Sky
     * Rings and the boats keep theirs too (there is one of each).
     */
    public static String courseIcon(String id, TrialKind kind, Tier tier) {
        int n = tier == null ? 0 : tier.ordinal();
        return switch (kind) {
            case PARKOUR -> List.of("LIME_WOOL", "YELLOW_WOOL", "RED_WOOL", "BLACK_WOOL").get(n);
            case DROPPER -> DropperLook.plain(id, Material.WATER_BUCKET).name();
            case ELYTRA -> "ELYTRA";
            case BOAT -> "OAK_BOAT";
        };
    }

    /**
     * The number on a course's tile: a parkour's 1 easy, 2 medium, 3 hard, 4 beyond that; a Dropper's place on its
     * ladder ({@link DropperLook#number}; the Endless one's is the viewer's own, put on by the screen); 1 where there is
     * only one.
     */
    public static int stars(String id, TrialKind kind, Tier tier) {
        if (kind == TrialKind.DROPPER) {
            return DropperLook.number(id, 0);
        }
        return tier == null || kind != TrialKind.PARKOUR ? 1 : tier.ordinal() + 1;
    }

    /**
     * The plain picture of golf course {@code id}, the {@code n}th on the screen: golf is a flag, each course's its own
     * colour (red the week's, green Tiny Golf's, {@link GolfLook}), and none is the Snowball Fight's snowball.
     */
    public static String golfIcon(String id, int n) {
        List<String> flags = List.of("ORANGE_BANNER", "LIGHT_BLUE_BANNER", "PURPLE_BANNER", "YELLOW_BANNER",
                "WHITE_BANNER");
        return GolfLook.plain(id, Material.valueOf(flags.get(Math.floorMod(n, flags.size())))).name();
    }

    /**
     * 0.68.1: the pack's own picture for {@code e}'s tile ({@code hcm:<name>}), or {@code null} where the plain one says
     * it already: the two golf courses' ({@link GolfLook}), and a Snowball Fight that can't be played now, which is
     * still a snowball, only dimmed.
     */
    public static String picture(Entry e) {
        if (e == null) {
            return null;
        }
        if (e.kind() == Kind.GOLF) {
            return GolfLook.picture(e.ref());
        }
        return e.kind() == Kind.SNOWBALL && !e.ready() ? PlayArt.modelId(PlayArt.SNOWBALL_CLOSED) : null;
    }

    /** The plain item for {@code e}'s tile: its own; a grey one while it can't be played, but a snowball stays one. */
    public static Material plain(Entry e) {
        if (!e.ready() && e.kind() != Kind.SNOWBALL) {
            return Material.GRAY_DYE;
        }
        Material m = Material.matchMaterial(e.icon());
        return m == null ? Material.PAPER : m;
    }

    /**
     * A game with a room of its own.
     *
     * @param on  whether its switch is on (off: no entry at all)
     * @param why why it can't be played this minute, or {@code null} (on and ready)
     * @param fits how many it takes, for a room with a number of its own (a bigger group reads it on the picture)
     */
    public record Room(boolean on, String why, int fits) {

        public static final Room OFF = new Room(false, null);
        public static final Room READY = new Room(true, null);

        /** A room that takes any group. */
        public Room(boolean on, String why) {
            this(on, why, Integer.MAX_VALUE);
        }
    }

    /** What is open right now. */
    public interface Source {

        /** The open time-trial courses, in the Games screen's order (empty: the trials are off). */
        List<Course> courses();

        /** The playable golf courses (empty: golf is off). */
        List<Course> golf();

        Room hideSeek();

        Room hideOutside();

        Room snowball();

        Room lava();

        Room floors();

        Room castle();
    }

    /**
     * One tile.
     *
     * @param icon the material's name
     * @param min  the fewest who can play it (1: also alone)
     * @param max  the most who can play it at once
     * @param why  why it can't be played this minute, or {@code null}
     * @param stars the number on its tile ({@link Course#stars})
     */
    public record Entry(Kind kind, String gameId, String ref, String name, String icon, int min, int max, String why,
                        int stars) {

        public Entry(Kind kind, String gameId, String ref, String name, String icon, int min, int max, String why) {
            this(kind, gameId, ref, name, icon, min, max, why, 1);
        }

        public Groups.Pick pick() {
            return new Groups.Pick(kind.name(), gameId, ref, name);
        }

        public boolean ready() {
            return why == null;
        }
    }

    public static final String TRIALS = "trials";
    public static final String GOLF = "golf";
    public static final String HIDE_SEEK = "hide_seek";
    public static final String HIDE_OUT = "hide_outside";
    public static final String SNOWBALL = "snowball";
    public static final String LAVA = "floor_is_lava";
    public static final String FLOORS = "falling_floors";
    public static final String CASTLE = "castle";

    /** The games with an entry each (the tests hold the list to the games' own ids). */
    public static final List<String> ROOM_GAMES = List.of(HIDE_SEEK, HIDE_OUT, SNOWBALL, LAVA, FLOORS, CASTLE);

    private GroupCatalog() {
    }

    /**
     * The catalog now.
     *
     * @param raceMax the most racers on one course
     * @param golfMax the most golfers in one group
     * @param groupMax the most players in a group
     */
    public static List<Entry> build(Source s, int raceMax, int golfMax, int groupMax) {
        List<Entry> out = new ArrayList<>();
        for (Course c : s.courses()) {
            if (!c.dropper()) {
                out.add(new Entry(Kind.RACE, TRIALS, c.id(), c.name(), c.icon(), 1, raceMax, null, c.stars()));
            }
        }
        for (Course c : s.courses()) {
            if (c.dropper()) {
                out.add(new Entry(Kind.DROPPER, TRIALS, c.id(), c.name(), c.icon(), 1, raceMax, null, c.stars()));
            }
        }
        for (Course c : s.golf()) {
            out.add(new Entry(Kind.GOLF, GOLF, c.id(), c.name(), c.icon(), 1, golfMax, null));
        }
        room(out, s.hideSeek(), Kind.HIDE_SEEK, HIDE_SEEK, "Hide and Seek", "ENDER_EYE", groupMax);
        room(out, s.hideOutside(), Kind.HIDE_OUT, HIDE_OUT, com.dierks.homecraft.games.hideout.OutText.NAME, "SPYGLASS",
                groupMax);
        room(out, s.snowball(), Kind.SNOWBALL, SNOWBALL, "Snowball Fight", "SNOWBALL", groupMax);
        room(out, s.lava(), Kind.LAVA, LAVA, "The Floor Is Lava", "LAVA_BUCKET", groupMax);
        room(out, s.floors(), Kind.FLOORS, FLOORS, "Falling Floors", "TNT", groupMax);
        room(out, s.castle(), Kind.CASTLE, CASTLE, com.dierks.homecraft.games.castle.CastleText.NAME, "GOLDEN_HELMET",
                groupMax);
        return out;
    }

    private static void room(List<Entry> out, Room r, Kind kind, String gameId, String name, String icon, int max) {
        if (r != null && r.on()) {
            out.add(new Entry(kind, gameId, "", name, icon, 1, Math.min(max, r.fits()), r.why()));
        }
    }

    /** The entry for {@code pick} in {@code entries}, or {@code null} (it closed meanwhile). */
    public static Entry find(List<Entry> entries, Groups.Pick pick) {
        if (pick == null) {
            return null;
        }
        String ref = Slots.now(pick.ref()); // a course retired since they picked it: its successor
        for (Entry e : entries) {
            if (e.gameId().equals(pick.gameId()) && e.ref().equalsIgnoreCase(ref)) {
                return e;
            }
        }
        for (Entry e : entries) {
            // a game with a room of its own has one entry; its pick may carry what was chosen there (a lava mode)
            if (e.ref().isEmpty() && e.gameId().equals(pick.gameId()) && ROOM_GAMES.contains(e.gameId())) {
                return e;
            }
        }
        return null;
    }

    /**
     * Why {@code coming} players can't play {@code e} now, in a few words, or {@code null}: it isn't ready, or
     * there are more of them than fit.
     */
    public static String problem(Entry e, int coming) {
        if (e == null) {
            return "That one is closed right now.";
        }
        if (e.why() != null) {
            return e.why();
        }
        if (coming > e.max()) {
            return e.name() + " fits " + e.max() + " players - you are " + coming + ".";
        }
        return null;
    }
}
