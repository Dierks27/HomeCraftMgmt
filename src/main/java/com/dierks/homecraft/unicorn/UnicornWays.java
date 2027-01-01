package com.dierks.homecraft.unicorn;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a called unicorn meets its rider and where it comes running from, as plain searches over blocks with no server.
 *
 * <p><b>The meeting place</b> ({@link #meet}) is the nearest place under the open sky that the rider can walk to (through
 * doors, up ladders, out of the water) and where a horse has room: three blocks square, flat, on solid ground, no drop at
 * its feet and not in the way of a door. For a rider outdoors that is right beside them; for one in a house or a cave it
 * is outside, and the way there is known, so it can be shown.
 *
 * <p><b>The start</b> ({@link #starts}) is a place some way off from which a horse can really run there: up and down single
 * blocks, never through a wall, a fence, a closed gate, water or lava, nor over an edge.
 */
final class UnicornWays {

    /** What a block is to somebody walking. */
    enum Is {
        /** Nothing in the way (air, grass, a carpet, a sign). */
        AIR,
        /** A whole step to stand on. */
        FLOOR,
        /** In the way, and nothing to stand on (a fence, lava, fire, a chest). */
        WALL,
        /** A door or a gate a hand opens: a player goes through, a horse doesn't. */
        DOOR,
        /** A ladder or a vine. */
        CLIMB,
        WATER
    }

    /** The world, as the searches ask about it. */
    interface Ground {

        Is at(int x, int y, int z);

        /** Whether nothing but leaves is over (x, y, z), so that it is outdoors. */
        boolean open(int x, int y, int z);
    }

    /** Where somebody's feet are. */
    record Cell(int x, int y, int z) {

        Cell to(int dx, int dy, int dz) {
            return new Cell(x + dx, y + dy, z + dz);
        }

        /** How far (cx, cz) this place's middle is, on the flat. */
        double from(double cx, double cz) {
            return Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
        }
    }

    /** A meeting place, and the way there from the rider's feet (the place itself last). */
    record Meeting(Cell place, List<Cell> way) {

        /** Whether it is far enough to need showing: out of the house, up out of the cave. */
        boolean away() {
            return way.size() - 1 > SHOWN_FROM;
        }
    }

    /** An open place is looked for this far around a rider (blocks), and no further than this many steps. */
    static final int REACH = 24;
    static final int STEPS = 48;
    /** A way of more steps than this is shown. */
    static final int SHOWN_FROM = 6;
    /** A unicorn comes running from this far off (blocks) ... */
    static final double NEAREST = 12;
    static final double FURTHEST = 20;
    /** ... or in a small garden from as far as there is, down to this. */
    static final double SMALL = 6;
    /** It stands at least this far from its rider (blocks), so that it is beside them and not on them. */
    static final double BESIDE = 2.0;
    /** Among places nearly as near as the nearest (steps), the one the rider looks at is taken. */
    private static final int AS_NEAR = 3;
    /** A search gives up after this many places. */
    private static final int MOST = 9000;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** What a horse steps: level, a block up, a block down. */
    private static final int[] LEVELS = {0, 1, -1};

    private final Ground ground;

    UnicornWays(Ground ground) {
        this.ground = ground;
    }

    // ---- the meeting place -------------------------------------------------------------------------------------------

    /**
     * The place a unicorn meets a rider at (x, y, z) who looks along (lookX, lookZ), or null when there is none near.
     *
     * @param steps how far they may have to walk
     */
    Meeting meet(double x, double y, double z, double lookX, double lookZ, int steps) {
        Cell from = feet(x, y, z);
        if (from == null) {
            return null;
        }
        Map<Cell, Cell> cameFrom = new HashMap<>();
        Map<Cell, Integer> far = new HashMap<>();
        ArrayDeque<Cell> next = new ArrayDeque<>();
        cameFrom.put(from, null);
        far.put(from, 0);
        next.add(from);
        Cell best = null;
        double bestScore = 0;
        int nearest = Integer.MAX_VALUE;
        while (!next.isEmpty() && cameFrom.size() < MOST) {
            Cell c = next.poll();
            int d = far.get(c);
            if (d > steps || nearest != Integer.MAX_VALUE && d > nearest + AS_NEAR) {
                break; // it goes outwards step by step: everything after this is further still
            }
            if (c.from(x, z) >= BESIDE && stands(c)) {
                nearest = Math.min(nearest, d);
                double score = 2 * facing(c, x, z, lookX, lookZ) - 0.4 * d;
                if (best == null || score > bestScore) {
                    best = c;
                    bestScore = score;
                }
            }
            for (Cell to : walks(c)) {
                if (Math.abs(to.x() - from.x()) <= REACH && Math.abs(to.z() - from.z()) <= REACH
                        && !cameFrom.containsKey(to)) {
                    cameFrom.put(to, c);
                    far.put(to, d + 1);
                    next.add(to);
                }
            }
        }
        if (best == null) {
            return null;
        }
        List<Cell> way = new ArrayList<>();
        for (Cell c = best; c != null; c = cameFrom.get(c)) {
            way.add(c);
        }
        Collections.reverse(way);
        return new Meeting(best, way);
    }

    /** How much (cos) a place lies where somebody at (x, z) looks: 1 straight ahead, -1 behind. */
    private static double facing(Cell c, double x, double z, double lookX, double lookZ) {
        double dx = c.x() + 0.5 - x;
        double dz = c.z() + 0.5 - z;
        double len = Math.hypot(dx, dz) * Math.hypot(lookX, lookZ);
        return len < 1.0e-6 ? 0 : (dx * lookX + dz * lookZ) / len;
    }

    /** Where the feet of somebody at (x, y, z) are: there, on the block they lean over the edge of, or under them in the air. */
    private Cell feet(double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int by = (int) Math.floor(y + 0.01);
        int bz = (int) Math.floor(z);
        for (int up = 0; up <= 1; up++) { // on a slab or a path the feet are inside the block they stand on
            if (walkable(bx, by + up, bz)) {
                return new Cell(bx, by + up, bz);
            }
        }
        for (int[] s : SIDES) {
            int sx = (int) Math.floor(x + 0.35 * s[0]);
            int sz = (int) Math.floor(z + 0.35 * s[1]);
            if (walkable(sx, by, sz)) {
                return new Cell(sx, by, sz);
            }
        }
        for (int dy = 1; dy <= REACH; dy++) {
            if (walkable(bx, by - dy, bz)) {
                return new Cell(bx, by - dy, bz);
            }
        }
        return null;
    }

    // ---- a player's way ----------------------------------------------------------------------------------------------

    private boolean clear(int x, int y, int z) {
        Is is = ground.at(x, y, z);
        return is != Is.FLOOR && is != Is.WALL;
    }

    private boolean hangs(int x, int y, int z) {
        Is is = ground.at(x, y, z);
        return is == Is.CLIMB || is == Is.WATER;
    }

    /** Whether a player can be there: two blocks free, and something under them (or a ladder, or water to swim in). */
    private boolean walkable(int x, int y, int z) {
        return clear(x, y, z) && clear(x, y + 1, z)
                && (ground.at(x, y - 1, z) == Is.FLOOR || hangs(x, y, z) || hangs(x, y - 1, z));
    }

    /** Where a player can go from {@code c}: a step to each side (one block up, up to three down), and up and down a ladder. */
    private List<Cell> walks(Cell c) {
        List<Cell> out = new ArrayList<>(6);
        for (int[] s : SIDES) {
            int x = c.x() + s[0];
            int z = c.z() + s[1];
            if (walkable(x, c.y(), z)) {
                out.add(new Cell(x, c.y(), z));
            } else if (walkable(x, c.y() + 1, z)) {
                if (clear(c.x(), c.y() + 2, c.z())) {
                    out.add(new Cell(x, c.y() + 1, z));
                }
            } else {
                for (int dy = 0; dy <= 3 && clear(x, c.y() - dy, z) && clear(x, c.y() + 1, z); dy++) {
                    if (walkable(x, c.y() - dy, z)) {
                        out.add(new Cell(x, c.y() - dy, z));
                        break;
                    }
                }
            }
        }
        if (hangs(c.x(), c.y(), c.z()) && walkable(c.x(), c.y() + 1, c.z())) {
            out.add(c.to(0, 1, 0));
        }
        if (hangs(c.x(), c.y() - 1, c.z()) && walkable(c.x(), c.y() - 1, c.z())) {
            out.add(c.to(0, -1, 0));
        }
        return out;
    }

    // ---- a horse's way -----------------------------------------------------------------------------------------------

    /**
     * Whether a unicorn may stand and wait there: outdoors, three blocks square free and with ground under all of it, and
     * no door within two blocks.
     */
    boolean stands(Cell c) {
        if (ground.at(c.x(), c.y() - 1, c.z()) != Is.FLOOR || !ground.open(c.x(), c.y(), c.z())
                || ground.at(c.x(), c.y() + 2, c.z()) != Is.AIR) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = c.x() + dx;
                int z = c.z() + dz;
                if (ground.at(x, c.y(), z) != Is.AIR || ground.at(x, c.y() + 1, z) != Is.AIR
                        || ground.at(x, c.y() - 1, z) != Is.FLOOR && ground.at(x, c.y() - 2, z) != Is.FLOOR) {
                    return false;
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (ground.at(c.x() + dx, c.y() + dy, c.z() + dz) == Is.DOOR) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Whether a horse gets through there: ground under its middle, and room for it to one side or the other. */
    private boolean runs(int x, int y, int z) {
        if (ground.at(x, y - 1, z) != Is.FLOOR || ground.at(x, y, z) != Is.AIR || ground.at(x, y + 1, z) != Is.AIR) {
            return false;
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (room(x + sx, y, z) && room(x, y, z + sz) && room(x + sx, y, z + sz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether a horse's side fits over that block: free, or a single step up. */
    private boolean room(int x, int y, int z) {
        Is low = ground.at(x, y, z);
        return ground.at(x, y + 1, z) == Is.AIR
                && (low == Is.AIR || low == Is.FLOOR && ground.at(x, y + 2, z) == Is.AIR);
    }

    /** Everywhere a horse can come to {@code place} from within {@code far} blocks of (x, z), with how many steps it is. */
    Map<Cell, Integer> comesFrom(Cell place, double x, double z, double far) {
        Map<Cell, Integer> steps = new LinkedHashMap<>();
        ArrayDeque<Cell> next = new ArrayDeque<>();
        steps.put(place, 0);
        next.add(place);
        while (!next.isEmpty() && steps.size() < MOST) {
            Cell c = next.poll();
            for (int[] s : SIDES) {
                for (int dy : LEVELS) {
                    Cell to = c.to(s[0], dy, s[1]);
                    if (!runs(to.x(), to.y(), to.z())
                            || dy == 1 && ground.at(c.x(), c.y() + 2, c.z()) != Is.AIR
                            || dy == -1 && ground.at(to.x(), to.y() + 2, to.z()) != Is.AIR) {
                        continue;
                    }
                    if (to.from(x, z) <= far && !steps.containsKey(to)) {
                        steps.put(to, steps.get(c) + 1);
                        next.add(to);
                    }
                    break;
                }
            }
        }
        return steps;
    }

    /**
     * Where a unicorn may come running to {@code place} from, the best first: some way off, where the rider at (x, z)
     * looks along (lookX, lookZ), with no long way round. Empty in a place too small to run in.
     */
    List<Cell> starts(Cell place, double x, double z, double lookX, double lookZ) {
        List<Map.Entry<Cell, Integer>> some = new ArrayList<>();
        double furthest = 0;
        for (Map.Entry<Cell, Integer> e : comesFrom(place, x, z, FURTHEST).entrySet()) {
            double d = e.getKey().from(x, z);
            if (d >= SMALL && e.getValue() <= 2.2 * d && stands(e.getKey())) {
                some.add(e);
                furthest = Math.max(furthest, d);
            }
        }
        double atLeast = furthest >= NEAREST ? NEAREST : Math.max(SMALL, furthest - 2);
        List<Cell> out = new ArrayList<>();
        some.stream().filter(e -> e.getKey().from(x, z) >= atLeast)
                .sorted(Comparator.comparingDouble((Map.Entry<Cell, Integer> e) -> -start(e.getKey(), e.getValue(), x, z,
                        lookX, lookZ))).forEach(e -> out.add(e.getKey()));
        return out;
    }

    /** How far it trots when it says goodbye (blocks). */
    static final double GOES = 8;

    /**
     * Where a unicorn at {@code place} trots off to, away from its rider at (x, z): some steps with no long way round, or as
     * many as there is room for; null where there is none.
     */
    Cell off(Cell place, double x, double z) {
        double px = place.x() + 0.5;
        double pz = place.z() + 0.5;
        Cell best = null;
        double most = 0;
        for (Map.Entry<Cell, Integer> e : comesFrom(place, px, pz, GOES + 1).entrySet()) {
            Cell c = e.getKey();
            double d = c.from(px, pz);
            double good = Math.min(d, GOES) * (1 + 0.6 * facing(c, px, pz, px - x, pz - z));
            if (d >= 3 && e.getValue() <= 1.6 * d && good > most) {
                best = c;
                most = good;
            }
        }
        return best;
    }

    /** How good a start is: ahead of the rider first (from a third of the way round to straight on all count as much). */
    private static double start(Cell c, int steps, double x, double z, double lookX, double lookZ) {
        double d = c.from(x, z);
        return 10 * Math.min(0.85, facing(c, x, z, lookX, lookZ)) - 0.3 * Math.abs(d - 16) - 3 * steps / d;
    }
}
