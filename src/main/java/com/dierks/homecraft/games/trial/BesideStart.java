package com.dierks.homecraft.games.trial;

import java.util.ArrayList;
import java.util.List;

/**
 * Where runners and flyers wait for Go ({@link RaceGrid.Mode#SHARED}), pure and tested on a fake {@link RaceGrid.Surface}:
 * beside each other, so that nobody looks out from inside somebody's head while the race counts down.
 *
 * <p><b>Real racers</b> ({@link #line}) stand in a line with the start, on its ground, none of them nearer the first target than
 * the start is; where there is no ground beside it they share the start, as they always did.
 *
 * <p><b>NPC racers</b> ({@link #places}) stand beside the start and a little behind it, out of a real racer's view. They get no
 * head start: their path and every time on it are still those from the start ({@link GhostPath}); only the body is shown beside
 * it, and comes over to it within the first few blocks ({@link #aside}).
 */
final class BesideStart {

    /**
     * {to the side, behind} in blocks, best first: half a block behind is out of the corner of the widest eye, one and a half
     * to the side leaves room for wings.
     */
    private static final double[][] PLACES = {{1.5, 0.5}, {-1.5, 0.5}, {1.5, 2}, {-1.5, 2}, {0, 2}, {2.75, 0.5}, {-2.75, 0.5},
            {1.2, 0.5}, {-1.2, 0.5}, {1.2, 1.7}, {-1.2, 1.7}, {0, 1.3}, {0, 3.3},
            {1.5, 3.5}, {-1.5, 3.5}};
    /** Real racers after the first stand this far to the side of the start: close, for a runway is often three blocks wide. */
    private static final double[] SIDES = {0, 1, -1, 2, -2, 3, -3};
    /** How far behind the start their rows are: the line with it first, for nobody likes to look at a back. */
    private static final double[] ROWS = {0, 2, 4};
    /** The ground ahead of the start is looked at this far. */
    private static final double AHEAD = 5;
    /** How far back a place in the line goes, at most, not to be nearer the first target than the start. */
    private static final double BACK = 1.5;
    /** Two real racers are at least this far apart, and an NPC from anybody. */
    private static final double SIDE_BY_SIDE = 0.95;
    private static final double APART = 1.2;
    /** Half as wide as somebody is, and how tall. */
    private static final double HALF = 0.3;
    private static final double TALL = 1.8;
    /** The body is on the path this far from the start. */
    private static final double JOINS = 5;

    private BesideStart() {
    }

    /**
     * The places of {@code n} real racers: the start, then beside it and behind that, each on firm ground and no nearer to
     * {@code first} (the first target) than the start; the start again for whoever has no such place.
     */
    static List<Course.Spot> line(Course.Spot start, Course.Mark first, RaceGrid.Surface surface, int n) {
        List<Course.Spot> out = new ArrayList<>();
        if (n > 0) {
            out.add(start);
        }
        for (double row : ROWS) {
            for (int pass = 0; pass < 2; pass++) { // first where the way goes on straight ahead, then where it does not
                for (double side : SIDES) {
                    if (out.size() >= n) {
                        return out;
                    }
                    double behind = row;
                    while (behind < row + BACK && nearer(at(start, side, behind), start, first)) {
                        behind += 0.25;
                    }
                    Course.Spot s = at(start, side, behind);
                    if (!nearer(s, start, first) && apart(s, out, SIDE_BY_SIDE) && ground(s, surface)
                            && (pass == 1 || goesOn(start, s, surface)) && free(start, s, surface)) {
                        out.add(s);
                    }
                }
            }
        }
        while (out.size() < n) {
            out.add(start);
        }
        return out;
    }

    /** Whether there is ground ahead of {@code s} wherever there is some ahead of the start. */
    private static boolean goesOn(Course.Spot start, Course.Spot s, RaceGrid.Surface surface) {
        for (double d = 0.5; d <= AHEAD; d += 0.5) {
            Course.Spot from = at(start, 0, -d);
            Course.Spot to = at(s, 0, -d);
            if (under(from.x(), start.y(), from.z(), surface) && !under(to.x(), s.y(), to.z(), surface)) {
                return false;
            }
        }
        return true;
    }

    private static boolean nearer(Course.Spot s, Course.Spot start, Course.Mark first) {
        return first != null && s.point().distance(first.center()) < start.point().distance(first.center()) - 1e-9;
    }

    /**
     * {@code n} places for NPCs beside {@code start}, facing as it does, none on {@code taken}: on ground as high as the
     * start's while there is any, else in the free air beside it (a start may be one block in the sky); the start itself only
     * where it is walled in. Behind everybody on {@code taken}, if that can be had.
     */
    static List<Course.Spot> places(Course.Spot start, List<Course.Spot> taken, RaceGrid.Surface surface, int n) {
        List<Course.Spot> out = new ArrayList<>();
        for (int pass = 0; pass < 4; pass++) { // out of everybody's view: on ground, in the air; then in it, if it must be
            for (double[] p : PLACES) {
                Course.Spot s = at(start, p[0], p[1]);
                if (out.size() < n && apart(s, out, APART) && apart(s, taken, APART) && (pass % 2 == 1 || ground(s, surface))
                        && (pass > 1 || unseen(s, taken)) && free(start, s, surface)) {
                    out.add(s);
                }
            }
        }
        while (out.size() < n) {
            out.add(start);
        }
        return out;
    }

    private static Course.Spot at(Course.Spot start, double side, double behind) {
        double yaw = Math.toRadians(start.yaw());
        double ax = -Math.sin(yaw); // ahead
        double az = Math.cos(yaw);
        return new Course.Spot(start.x() - az * side - ax * behind, start.y(), start.z() + ax * side - az * behind,
                start.yaw(), 0f);
    }

    private static boolean apart(Course.Spot s, List<Course.Spot> others, double least) {
        for (Course.Spot o : others) {
            if (Math.hypot(s.x() - o.x(), s.z() - o.z()) < least) {
                return false;
            }
        }
        return true;
    }

    /** Whether everybody at {@code others}, all looking the same way, has {@code s} behind them. */
    private static boolean unseen(Course.Spot s, List<Course.Spot> others) {
        double yaw = Math.toRadians(s.yaw());
        for (Course.Spot o : others) {
            if (-(s.x() - o.x()) * Math.sin(yaw) + (s.z() - o.z()) * Math.cos(yaw) > -0.25) {
                return false;
            }
        }
        return true;
    }

    /** Something to stand on, right under both feet. */
    private static boolean ground(Course.Spot s, RaceGrid.Surface surface) {
        for (double dx = -HALF; dx <= HALF; dx += 2 * HALF) {
            for (double dz = -HALF; dz <= HALF; dz += 2 * HALF) {
                if (!under(s.x() + dx, s.y(), s.z() + dz, surface)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean under(double x, double y, double z, RaceGrid.Surface surface) {
        return surface.at(floor(x), floor(y - 0.1), floor(z)) == RaceGrid.Cell.SOLID;
    }

    /** Room for the whole of somebody there, and nothing between them and the start. */
    private static boolean free(Course.Spot start, Course.Spot s, RaceGrid.Surface surface) {
        double way = Math.hypot(s.x() - start.x(), s.z() - start.z());
        int steps = (int) Math.ceil(way / 0.25);
        for (int i = 1; i <= steps; i++) {
            double x = start.x() + (s.x() - start.x()) * i / steps;
            double z = start.z() + (s.z() - start.z()) * i / steps;
            for (double dx = -HALF; dx <= HALF; dx += 2 * HALF) {
                for (double dz = -HALF; dz <= HALF; dz += 2 * HALF) {
                    // half a block over the feet: a start on a slab, a kerb beside it
                    for (int y = floor(s.y() + 0.5); y <= floor(s.y() + TALL); y++) {
                        if (surface.at(floor(x + dx), y, floor(z + dz)) != RaceGrid.Cell.AIR) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /**
     * How much of its way to the side a body still has at ({@code x}, {@code z}) of its path: all of it (1) on the start, none
     * (0) once it is a few blocks away or has reached {@code first}, the first target.
     */
    static double aside(Course.Spot start, Course.Mark first, double x, double z) {
        double joins = JOINS;
        if (first != null) {
            joins = Math.max(1, Math.min(joins, Math.hypot(first.x() - start.x(), first.z() - start.z()) - first.radius()));
        }
        double f = Math.max(0, 1 - Math.hypot(x - start.x(), z - start.z()) / joins);
        return f * f * (3 - 2 * f);
    }

    private static int floor(double v) {
        return (int) Math.floor(v + 1e-9);
    }
}
