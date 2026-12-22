package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.arena.FallingFloorsSettings;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseSettings;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.KeepArea;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.games.lava.FloorIsLava;
import com.dierks.homecraft.games.lava.LavaRegions;
import com.dierks.homecraft.games.lava.LavaSettings;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the castle may stand: {@value Regions#APART} blocks from every other place the plugin builds, and inside the
 * world ({@link #problems}).
 *
 * <p><b>The castle is the newest neighbour, so it is the one that gives way.</b> Every other place refuses to open
 * within {@value Regions#APART} blocks of a box it is told of; a castle configured (or shipped) on top of an arena or a
 * playroom an owner moved long ago must not close it. So the castle's box is handed to the others only while the castle's
 * own check against them passes ({@link #extras}), the way the Clubhouse hands on its grown wing.
 *
 * <p>Pure: everything comes in as values.
 */
public final class CastleRegions {

    /** What an admin reads the box as. */
    public static final String NAME = "castle";

    private CastleRegions() {
    }

    /** What the castle keeps clear of besides Fresh Courses: the arena, the Clubhouse as far as it may reach, the playroom. */
    public static List<Regions.Extra> others(DailySettings fresh, FallingFloorsSettings ff, ClubhouseSettings club,
                                             LavaSettings lava) {
        List<Regions.Extra> out = new ArrayList<>(DailyCourses.arenaExtras(ff));
        out.addAll(DailyCourses.clubhouseExtras(fresh, ff, club, lava));
        out.addAll(LavaRegions.extras(lava));
        return List.copyOf(out);
    }

    /**
     * The castle's box for the others' checks (on or off, since its blocks may stand), but only where the castle itself
     * fits among them; none otherwise, or when its settings can't be read.
     */
    public static List<Regions.Extra> extras(CastleSettings s, DailySettings fresh, List<Regions.Extra> others) {
        try {
            return s != null && problems(s.box(), fresh, others, null, null).isEmpty()
                    ? List.of(new Regions.Extra(NAME, s.box())) : List.of();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /** {@link #extras(CastleSettings, DailySettings, List)} among the others as they are configured. */
    public static List<Regions.Extra> extras(CastleSettings s, DailySettings fresh, FallingFloorsSettings ff,
                                             ClubhouseSettings club, LavaSettings lava) {
        try {
            return s == null ? List.of() : extras(s, fresh, others(fresh, ff, club, lava));
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /** The castle's box for a running neighbour's own check, from the live settings. */
    public static List<Regions.Extra> live(GamesService g) {
        return extras(read(g, Castle.SPEC), read(g, DailyCourses.SPEC), read(g, FallingFloors.SPEC),
                read(g, Clubhouse.SPEC), read(g, FloorIsLava.SPEC));
    }

    /** The live {@link #others}, for the castle's own host. */
    static List<Regions.Extra> liveOthers(GamesService g) {
        return others(read(g, DailyCourses.SPEC), read(g, FallingFloors.SPEC), read(g, Clubhouse.SPEC),
                read(g, FloorIsLava.SPEC));
    }

    /** A game's live settings, or {@code null} when they can't be read (nothing to keep apart from then). */
    private static <S> S read(GamesService g, GameSpec<S> spec) {
        try {
            return g.settings(spec);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Why the box can't be used, in admin words; empty when it can.
     *
     * @param settings  Fresh Courses' settings (its slots, Classics slots and keep area), or {@code null}
     * @param others    the other boxes it keeps apart from ({@link #others})
     * @param handBuilt the hand-built courses' footprints, or {@code null} when they can't be read now
     * @param world     the world's facts; {@code null} skips them
     */
    public static List<String> problems(Box box, DailySettings settings, List<Regions.Extra> others,
                                        List<Regions.Area> handBuilt, Regions.WorldFacts world) {
        List<String> out = new ArrayList<>();
        if (box == null) {
            out.add("there is no box");
            return out;
        }
        Regions.Extra extra = new Regions.Extra(NAME, box);
        List<DailySettings.SlotConfig> slots = new ArrayList<>();
        KeepArea keep = null;
        if (settings != null) {
            for (DailySettings.SlotConfig c : settings.slots()) {
                slots.add(c.withEnabled(true));
            }
            for (DailySettings.SlotConfig c : settings.archive().classics()) {
                slots.add(c.withEnabled(true));
            }
            keep = settings.archive().keepProblem() == null ? settings.archive().keep() : null;
        }
        String near = Regions.extraProblem(extra, slots, keep);
        if (near == null) {
            near = Regions.extraApartProblem(extra, others);
        }
        if (near != null) {
            out.add(near);
        }
        if (handBuilt != null && world != null) {
            String built = Regions.extraHandBuiltProblem(extra, world.name(), handBuilt);
            if (built != null) {
                out.add(built);
            }
        }
        if (world != null) {
            out.addAll(worldProblems(box, world));
        }
        return out;
    }

    /** The world's side: listed, heights, border, spawn and safe spot. */
    static List<String> worldProblems(Box box, Regions.WorldFacts w) {
        List<String> out = new ArrayList<>();
        if (!w.listed()) {
            out.add("the world " + w.name() + " isn't in games.worlds");
        }
        if (w.minHeight() + Regions.HEADROOM > box.minY() || box.maxY() + 1 > w.maxHeight() - Regions.HEADROOM) {
            out.add(NAME + " needs y " + box.minY() + ".." + box.maxY() + ", but " + w.name() + " has room for "
                    + (w.minHeight() + Regions.HEADROOM) + ".." + (w.maxHeight() - Regions.HEADROOM - 1));
        }
        Box b = w.border();
        if (b != null && (box.minX() < b.minX() || box.maxX() > b.maxX() || box.minZ() < b.minZ()
                || box.maxZ() > b.maxZ())) {
            out.add(NAME + " reaches past the world border (" + box.describe() + ")");
        }
        if (w.spawn() != null) {
            String near = near(box, w.spawn()[0], w.spawn()[1], w.spawn()[2]);
            if (near != null) {
                out.add("the world's spawn is " + near);
            }
        }
        if (w.safeSpot() != null) {
            double[] s = w.safeSpot();
            String near = near(box, (int) Math.floor(s[0]), (int) Math.floor(s[1]), (int) Math.floor(s[2]));
            if (near != null) {
                out.add("games.fresh.safe_spot is " + near);
            }
        }
        return out;
    }

    private static String near(Box box, int x, int y, int z) {
        int gap = new Box(x, y, z, x, y, z).gap(box);
        if (gap >= Regions.CLEARANCE) {
            return null;
        }
        return gap < 0 ? "inside " + NAME : "only " + gap + " blocks from " + NAME + " (it must be "
                + Regions.CLEARANCE + " away)";
    }
}
