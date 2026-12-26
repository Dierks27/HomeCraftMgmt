package com.dierks.homecraft.courier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where whoever waits for a parcel stands: before the front door, on the outside, a step beside the way in. Pure, and tested
 * on little houses of letters; {@link BuildingService} reads the world for it.
 *
 * <p><b>Which side of a door is the outside</b> is found by walking: from the outer side there is a way to the edge of the
 * place, from the inner one there is not (every door counts as shut). Neither the way a door faces nor how far each side is
 * from the waypoint can say it: the village houses hang theirs either way round, and a turned house does not lie around the
 * waypoint at all. That, and that the step before a door is often <em>two</em> blocks above the ground with nothing to stand on
 * next to it, is why customers used to wait indoors.
 */
final class Doorstep {

    /** What a block is to somebody who wants to stand there. */
    enum Cell {
        /** Nothing in the way: air, a little snow. */
        FREE,
        /** Grass and the like: one can stand in it, but not as nicely. */
        GRASS,
        /** A flower, a crop, a torch: something nobody should stand in. */
        PLANT,
        /** Something to stand on, all of it. */
        FLOOR,
        /** A field: something to stand on that one keeps off. */
        BED,
        /** Half a block or a stair: the way goes over it, nobody waits on it. */
        STEP,
        /** Something in the way that nobody gets onto: a fence, a pane, leaves. */
        WALL,
        /** Water or lava. */
        LIQUID,
        /** Either half of a door, open or shut. */
        DOOR;

        private boolean open() {
            return this == FREE || this == GRASS || this == PLANT;
        }

        private boolean ground() {
            return this == FLOOR || this == BED;
        }
    }

    /** The blocks. */
    @FunctionalInterface
    interface Blocks {
        Cell at(int x, int y, int z);
    }

    /** A box of blocks, its last ones included. */
    record Area(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        boolean edge(int x, int z) {
            return x <= minX || x >= maxX || z <= minZ || z >= maxZ;
        }

        boolean has(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    /** The lower half of a door, and one of the two ways through it ({@code dx}, {@code dz}: a step). */
    record Door(int x, int y, int z, int dx, int dz) {
    }

    /** Where to stand: the block the feet are in, and which way is away from the house. */
    record Spot(int x, int y, int z, int dx, int dz) {
        /** The yaw that looks away from the house. */
        float yaw() {
            return (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
    }

    /** {steps ahead of the door, steps beside it, how much we would rather stand elsewhere}. */
    private static final int[][] PLACES = {{2, 1, 0}, {1, 1, 2}, {3, 1, 3}, {2, 2, 3}, {3, 2, 4}, {1, 2, 5}, {4, 1, 6}, {5, 1, 7},
            {3, 0, 9}, {4, 0, 9}, {2, 0, 10}, {1, 0, 14}};
    /** How far under the door's foot and over it the ground outside may be. */
    private static final int BELOW = 4;
    private static final int ABOVE = 2;
    /** Nobody waits further from the door than this many steps. */
    private static final int NEAR = 9;
    /** How far round one may have to go to a place beside the door: not behind a wall. */
    private static final int ROUND = 2;

    private Doorstep() {
    }

    /**
     * The best place before any of these doors, or {@code null} when none leads out or nobody can stand there.
     *
     * @param doors every door's lower half, with either of the two ways through it
     */
    static Spot find(Blocks blocks, Area area, List<Door> doors) {
        Spot best = find(blocks, area, doors, 1);
        return best != null ? best : find(blocks, area, doors, BELOW - 1); // a house on a mound: down is a jump
    }

    private static Spot find(Blocks blocks, Area area, List<Door> doors, int drop) {
        List<Door> out = new ArrayList<>();
        for (Door d : doors) {
            Door back = new Door(d.x, d.y, d.z, -d.dx, -d.dz);
            int a = stepsOut(blocks, area, d, drop);
            int b = stepsOut(blocks, area, back, drop);
            if (a >= 0 || b >= 0) {
                out.add(b < 0 || a >= 0 && a <= b ? d : back);
            }
        }
        Spot best = null;
        int least = Integer.MAX_VALUE;
        for (Door d : out) {
            Map<Long, Integer> reach = reach(blocks, area, d, drop);
            for (int[] p : PLACES) {
                for (int side = p[1] == 0 ? 1 : -1; side <= 1; side += 2) {
                    int x = d.x + d.dx * p[0] - d.dz * p[1] * side;
                    int z = d.z + d.dz * p[0] + d.dx * p[1] * side;
                    for (int y = d.y + 1; y >= d.y - BELOW + 1; y--) {
                        int cost = cost(blocks, x, y, z);
                        if (cost < 0 || reach.getOrDefault(key(x, y, z), 99) > p[0] + p[1] + ROUND) {
                            continue;
                        }
                        cost += p[2] * 4 + Math.abs(y - d.y);
                        for (Door other : out) {
                            cost += other != d && before(other, x, z) ? 32 : 0;
                        }
                        cost += 16 * Math.max(0, d.y - lowest(out)); // a balcony's door is not the front door
                        if (cost < least) {
                            least = cost;
                            best = new Spot(x, y, z, d.dx, d.dz);
                        }
                        break;
                    }
                }
            }
        }
        return best;
    }

    private static int lowest(List<Door> doors) {
        int y = Integer.MAX_VALUE;
        for (Door d : doors) {
            y = Math.min(y, d.y);
        }
        return y;
    }

    /** Whether (x, z) is straight before a door, up to three steps from it. */
    private static boolean before(Door d, int x, int z) {
        int ahead = (x - d.x) * d.dx + (z - d.z) * d.dz;
        int beside = (x - d.x) * d.dz - (z - d.z) * d.dx;
        return beside == 0 && ahead >= 1 && ahead <= 3;
    }

    /** How little one would like to stand with one's feet in this block: 0 and up, or -1 where nobody can. */
    private static int cost(Blocks blocks, int x, int y, int z) {
        Cell under = blocks.at(x, y - 1, z);
        Cell feet = blocks.at(x, y, z);
        Cell head = blocks.at(x, y + 1, z);
        if (!under.ground() || !feet.open() || !head.open()) {
            return -1;
        }
        int cost = 0;
        for (Cell c : new Cell[]{feet, head}) {
            cost += c == Cell.PLANT ? 60 : c == Cell.GRASS ? 6 : 0;
        }
        cost += under == Cell.BED ? 60 : 0;
        cost += blocks.at(x, y + 2, z).open() ? 0 : 3; // room for a hat
        return cost;
    }

    /** Somebody on the way: the block their feet are in, and how many steps from the door. */
    private record Step(int x, int y, int z, int steps) {
    }

    /** How many steps from the {@code d} side of the door to the edge of the area, or -1: that side is indoors, or shut in. */
    private static int stepsOut(Blocks blocks, Area area, Door d, int drop) {
        return walk(blocks, area, d, drop, new HashMap<>(), Integer.MAX_VALUE);
    }

    /** Everywhere one gets to from the {@code d} side of the door within a few steps. */
    private static Map<Long, Integer> reach(Blocks blocks, Area area, Door d, int drop) {
        Map<Long, Integer> out = new HashMap<>();
        walk(blocks, area, d, drop, out, NEAR);
        return out;
    }

    /**
     * Walk as a player does: a block up or {@code drop} down at a time, over no fence; the first step out of the door may be a
     * deep one.
     *
     * @param seen where one gets to, and in how many steps
     * @param most no further than this; then the edge is not looked for
     * @return the steps to the edge, or -1
     */
    private static int walk(Blocks blocks, Area area, Door d, int drop, Map<Long, Integer> seen, int most) {
        ArrayDeque<Step> next = new ArrayDeque<>();
        step(blocks, area, d, new Step(d.x, d.y, d.z, 0), d.dx, d.dz, BELOW - 1, seen, next);
        while (!next.isEmpty()) {
            Step at = next.poll();
            if (most == Integer.MAX_VALUE && area.edge(at.x, at.z)) {
                return at.steps;
            }
            if (at.steps >= most) {
                continue;
            }
            step(blocks, area, d, at, 1, 0, drop, seen, next);
            step(blocks, area, d, at, -1, 0, drop, seen, next);
            step(blocks, area, d, at, 0, 1, drop, seen, next);
            step(blocks, area, d, at, 0, -1, drop, seen, next);
        }
        return -1;
    }

    private static void step(Blocks blocks, Area area, Door d, Step from, int dx, int dz, int drop, Map<Long, Integer> seen,
                             ArrayDeque<Step> next) {
        int x = from.x + dx;
        int z = from.z + dz;
        if (!area.has(x, z) || !blocks.at(x, from.y + 1, z).open()) {
            return;
        }
        for (int y = from.y + 1; y >= from.y - drop; y--) {
            Cell feet = blocks.at(x, y, z);
            Cell under = blocks.at(x, y - 1, z);
            if (!feet.open() || !blocks.at(x, y + 1, z).open() || !under.ground() && under != Cell.STEP) {
                if (y <= from.y && !feet.open()) {
                    return; // it goes no deeper here
                }
                continue;
            }
            if (y >= d.y - BELOW && y <= d.y + ABOVE && seen.putIfAbsent(key(x, y, z), from.steps + 1) == null) {
                next.add(new Step(x, y, z, from.steps + 1));
            }
            return;
        }
    }

    private static long key(int x, int y, int z) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }
}
