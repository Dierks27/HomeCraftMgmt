package com.dierks.homecraft.games.trial;

import java.util.ArrayList;
import java.util.List;

/**
 * Where NPC racers wait on a course whose real racers all stand on the start itself ({@link RaceGrid.Mode#SHARED}: runners
 * and flyers), pure and tested on a fake {@link RaceGrid.Surface}: beside the start and a little behind it, never on it and
 * never ahead, so that nobody looks out from inside an NPC's head while the race counts down.
 *
 * <p><b>No head start.</b> The path and every time on it are still those from the start ({@link GhostPath}); only the body is
 * shown beside it, and comes over to it within the first few blocks ({@link #aside}).
 */
final class BesideStart {

    /**
     * {to the side, behind} in blocks, best first: half a block behind is out of the corner of the widest eye, one and a half
     * to the side leaves room for wings.
     */
    private static final double[][] PLACES = {{1.5, 0.5}, {-1.5, 0.5}, {1.5, 2}, {-1.5, 2}, {0, 2}, {2.75, 0.5}, {-2.75, 0.5},
            {1.2, 0.5}, {-1.2, 0.5}, {1.2, 1.7}, {-1.2, 1.7}, {0, 1.3}, {0, 3.3}};
    /** Two NPCs are at least this far apart. */
    private static final double APART = 1.2;
    /** Half as wide as somebody is, and how tall. */
    private static final double HALF = 0.3;
    private static final double TALL = 1.8;
    /** The body is on the path this far from the start. */
    private static final double JOINS = 5;

    private BesideStart() {
    }

    /**
     * {@code n} places beside {@code start}, facing as it does: on ground as high as the start's while there is any, else
     * in the free air beside it (a start may be one block in the sky); the start itself only where it is walled in.
     */
    static List<Course.Spot> places(Course.Spot start, RaceGrid.Surface surface, int n) {
        List<Course.Spot> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            for (double[] p : PLACES) {
                Course.Spot s = at(start, p[0], p[1]);
                if (out.size() < n && apart(s, out) && (pass == 1 || ground(s, surface)) && free(start, s, surface)) {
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

    private static boolean apart(Course.Spot s, List<Course.Spot> others) {
        for (Course.Spot o : others) {
            if (Math.hypot(s.x() - o.x(), s.z() - o.z()) < APART) {
                return false;
            }
        }
        return true;
    }

    /** Something to stand on, right under the feet. */
    private static boolean ground(Course.Spot s, RaceGrid.Surface surface) {
        return surface.at(floor(s.x()), floor(s.y() - 0.1), floor(s.z())) == RaceGrid.Cell.SOLID;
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
