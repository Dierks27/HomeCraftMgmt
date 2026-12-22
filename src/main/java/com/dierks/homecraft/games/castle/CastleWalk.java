package com.dierks.homecraft.games.castle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Where a body can stand and walk among the castle's blocks, on paper: a floor is the top of something with two blocks
 * of room over it (1.8, as a player is tall); a walk goes from floor to floor beside it, up at most a step
 * ({@value #STEP}, what the game climbs without a jump) and down at most a block; a hop goes up as high as a jump
 * and down as far as anyone likes. A stair is walked onto from its low side or its flanks at half its height, and from
 * its high side only at its top. All in offsets from the box's corner.
 *
 * <p>{@link #reach} is every floor walked to from the first arrival spot; {@link #hopped} everything a player who also
 * jumps can get to. Nothing in either may be outside the island's hedge, and from every floor walked to there is a walk
 * back: the tests hold the plan to that.
 */
final class CastleWalk {

    /** The highest step climbed without a jump. */
    static final double STEP = 0.6;
    /** How high a jump goes. */
    static final double JUMP = 1.25;
    static final double TALL = 1.8;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** A floor: its column and how high the feet are on it. */
    record Stand(int x, int z, double y) {
    }

    private final CastleBuilder b;
    private final double[][][] floors;
    private final Set<Stand> reach;
    private final List<List<Double>> hopped;

    CastleWalk(CastleBuilder b, int x, int z, double y) {
        this.b = b;
        this.floors = new double[b.sx][b.sz][];
        for (int i = 0; i < b.sx; i++) {
            for (int k = 0; k < b.sz; k++) {
                floors[i][k] = column(i, k);
            }
        }
        Stand from = new Stand(x, z, y);
        this.reach = Collections.unmodifiableSet(flood(from, STEP, 1.0, true));
        List<List<Double>> hops = new ArrayList<>();
        for (int i = 0; i < b.sx * b.sz; i++) {
            hops.add(new ArrayList<>(0));
        }
        for (Stand s : flood(from, JUMP, 64, false)) {
            hops.get(s.x() * b.sz + s.z()).add(s.y());
        }
        this.hopped = hops;
    }

    Set<Stand> reach() {
        return reach;
    }

    /** The heights a jumping visitor can stand at in a column. */
    List<Double> hopped(int x, int z) {
        return x < 0 || z < 0 || x >= b.sx || z >= b.sz ? List.of() : hopped.get(x * b.sz + z);
    }

    /** Every floor there is in a column, wherever it is. */
    double[] floors(int x, int z) {
        return x < 0 || z < 0 || x >= b.sx || z >= b.sz ? new double[0] : floors[x][z];
    }

    /** Every floor from which {@code to} can be walked back to, among those walked to. */
    Set<Stand> back(Stand to) {
        Set<Stand> all = flood(to, 1.0, STEP, true);
        all.retainAll(reach);
        return all;
    }

    private double[] column(int x, int z) {
        List<Double> out = new ArrayList<>();
        for (int y = 0; y < b.sy - 2; y++) {
            String s = b.get(x, y, z);
            if (s == null) {
                continue;
            }
            if (CastleBlocks.step(s)) {
                if (clear(x, z, y + 1, y + 0.5 + TALL)) {
                    out.add(y + 0.5);
                }
                if (clear(x, z, y + 1, y + 1 + TALL)) {
                    out.add(y + 1.0);
                }
                continue;
            }
            for (double[] part : CastleBlocks.solid(s)) {
                double f = y + part[1];
                if (part[1] <= 1 && clear(x, z, f, f + TALL)) {
                    out.add(f);
                }
            }
        }
        double[] a = new double[out.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = out.get(i);
        }
        return a;
    }

    /** Whether nothing solid is in a column between two heights. */
    boolean clear(int x, int z, double from, double to) {
        for (int y = Math.max(0, (int) Math.floor(from) - 1); y < to && y < b.sy; y++) {
            for (double[] part : CastleBlocks.solid(b.get(x, y, z))) {
                if (y + part[1] > from + 1e-6 && y + part[0] < to - 1e-6) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Everything got to from {@code from}: up at most {@code up}, down at most {@code down}, floor to floor beside it.
     *
     * @param feet on foot, so a stair's high side is a wall to whoever is at half its height
     */
    private Set<Stand> flood(Stand from, double up, double down, boolean feet) {
        Set<Stand> seen = new LinkedHashSet<>();
        boolean there = false;
        for (double f : floors(from.x(), from.z())) {
            there |= Math.abs(f - from.y()) < 1e-6;
        }
        if (!there) {
            return seen;
        }
        ArrayDeque<Stand> q = new ArrayDeque<>();
        seen.add(from);
        q.add(from);
        while (!q.isEmpty()) {
            Stand s = q.poll();
            for (double f : floors[s.x()][s.z()]) { // a stair's two heights are one step apart
                if (Math.abs(f - s.y()) <= 0.5 + 1e-6 && CastleBlocks.step(b.get(s.x(), (int) Math.floor(Math.min(f,
                        s.y())), s.z()))) {
                    Stand t = new Stand(s.x(), s.z(), f);
                    if (seen.add(t)) {
                        q.add(t);
                    }
                }
            }
            for (int[] d : SIDES) {
                int x = s.x() + d[0];
                int z = s.z() + d[1];
                for (double f : floors(x, z)) {
                    double rise = f - s.y();
                    if (rise > up + 1e-6 || -rise > down + 1e-6
                            || feet && (behind(s.x(), s.z(), s.y(), d[0], d[1]) || behind(x, z, f, -d[0], -d[1]))) {
                        continue;
                    }
                    // the lower side needs room for the body at the higher one's height
                    int lx = rise > 0 ? s.x() : x;
                    int lz = rise > 0 ? s.z() : z;
                    double top = Math.max(f, s.y());
                    double low = Math.min(f, s.y());
                    if (rise != 0 && !clear(lx, lz, low, top + TALL) && !stairOver(lx, lz, low, top)) {
                        continue;
                    }
                    Stand t = new Stand(x, z, f);
                    if (seen.add(t)) {
                        q.add(t);
                    }
                }
            }
        }
        return seen;
    }

    /** Whether feet at half a stair's height are asked to pass through its high side, which is the way (dx, dz). */
    private boolean behind(int x, int z, double y, int dx, int dz) {
        String s = y == Math.floor(y) ? null : b.get(x, (int) Math.floor(y), z);
        if (!CastleBlocks.step(s)) {
            return false;
        }
        String facing = CastleBuilder.prop(s, "facing");
        return switch (facing) {
            case "north" -> dz < 0;
            case "south" -> dz > 0;
            case "east" -> dx > 0;
            default -> dx < 0;
        };
    }

    /** A stair stood on at half its height has its own upper half in the way of no one. */
    private boolean stairOver(int x, int z, double low, double top) {
        return CastleBlocks.step(b.get(x, (int) Math.floor(low), z)) && clear(x, z, Math.floor(low) + 1, top + TALL);
    }

    /** Whether a body's width along a straight line, feet at {@code y}, is all on floors that can be walked to. */
    boolean level(double x0, double z0, double x1, double z1, double y, double half) {
        Set<Stand> all = new HashSet<>(reach);
        int n = (int) (Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) * 8) + 1;
        for (int i = 0; i <= n; i++) {
            double x = x0 + (x1 - x0) * i / n;
            double z = z0 + (z1 - z0) * i / n;
            for (int k = 0; k < 4; k++) {
                int cx = (int) Math.floor(x + (k % 2 == 0 ? -half : half));
                int cz = (int) Math.floor(z + (k / 2 == 0 ? -half : half));
                boolean on = false;
                for (double f : floors(cx, cz)) {
                    on |= Math.abs(f - y) <= 0.1 && all.contains(new Stand(cx, cz, f));
                }
                if (!on) {
                    return false;
                }
            }
        }
        return true;
    }
}
