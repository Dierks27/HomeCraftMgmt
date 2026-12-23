package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.List;

/**
 * One hiding place of the great house (plan 20): somewhere a child of normal size gets into by walking (a crouch at
 * most), made to look like part of its room. Every number is an offset from the box's corner.
 *
 * <p><b>Covers.</b> A curtain, a cupboard's door, a wall of leaves or a painted hill is no block: it is a picture round
 * the place's own air ({@link Cover}), so a child walks straight through it and nobody is ever shut in, shut out or
 * squeezed. The game draws only the outside of such a picture, so whoever stands in it looks out through it, and whoever
 * stands before it sees the curtain. The same boxes tell Hide and Seek's rules what a looker sees ({@link HideCovers}).
 *
 * @param key    its short name in keys and tests ("clock")
 * @param name   what it is, for a grown-up's status line
 * @param room   the part of the house it is in
 * @param level  how hard it is to find: Easy ones show a shoe or a hat, or stand in the open behind something; nobody
 *               sees into a Hard one from anywhere
 * @param cells  the blocks somebody hides in, the best one first (each {x, y, z}, the feet's block)
 * @param out    the block outside it that somebody steps out to, {x, y, z}
 * @param covers what is closed in front of it (none: an open place)
 * @param play   what a tap on it does for fun while no round is on
 * @param low    whether it is one block high, a hole for somebody small (a potion, or Mouse Town, makes a child so)
 */
record HidePlace(String key, String name, HideRoom room, SkillLevel level, List<int[]> cells, int[] out,
                 List<Cover> covers, Fun play, boolean low) {

    /** Every picture's, tap's and part's key starts with this. */
    static final String PREFIX = "hide.";

    /** The way a cover opens: it gathers at that side. */
    enum Side {
        NORTH(0, -1, 180f), SOUTH(0, 1, 0f), WEST(-1, 0, 90f), EAST(1, 0, -90f), UP(0, 0, 0f);

        final int dx;
        final int dz;
        /** The way a picture on this side of a thing faces (yaw). */
        final float yaw;

        Side(int dx, int dz, float yaw) {
            this.dx = dx;
            this.dz = dz;
            this.yaw = yaw;
        }
    }

    /** What a tap does for fun: a sound and a puff. */
    enum Fun {
        NONE, SWISH, LEAVES, KNOCK, CLOCK, FLASH, ROCKET, TUNE, PLATES, BOO, HONK, BUBBLES, SQUEAK, CAKE, PUPPETS, COINS
    }

    /**
     * What is closed before a place: the boxes its picture fills (each {x0, y0, z0, x1, y1, z1}). Somebody whose eyes
     * are in one of them sees out; a line that comes from outside ends at it.
     *
     * @param opens the side it gathers at when it is opened
     */
    record Cover(List<double[]> boxes, Side opens) {
        Cover {
            boxes = List.copyOf(boxes);
        }

        boolean holds(double x, double y, double z) {
            for (double[] b : boxes) {
                if (x > b[0] && x < b[3] && y > b[1] && y < b[4] && z > b[2] && z < b[5]) {
                    return true;
                }
            }
            return false;
        }

        /** Whether the line from {@code a} to {@code b} (offsets) goes into it from outside. */
        boolean stops(double ax, double ay, double az, double bx, double by, double bz) {
            if (holds(ax, ay, az)) {
                return false;
            }
            for (double[] b : boxes) {
                if (meets(b, ax, ay, az, bx, by, bz)) {
                    return true;
                }
            }
            return false;
        }

        private static boolean meets(double[] b, double ax, double ay, double az, double bx, double by, double bz) {
            double[] a = {ax, ay, az};
            double[] d = {bx - ax, by - ay, bz - az};
            double from = 0;
            double to = 1;
            for (int n = 0; n < 3; n++) {
                if (Math.abs(d[n]) < 1e-9) {
                    if (a[n] <= b[n] || a[n] >= b[n + 3]) {
                        return false;
                    }
                    continue;
                }
                double t0 = (b[n] - a[n]) / d[n];
                double t1 = (b[n + 3] - a[n]) / d[n];
                from = Math.max(from, Math.min(t0, t1));
                to = Math.min(to, Math.max(t0, t1));
            }
            return to - from > 1e-9;
        }
    }

    HidePlace {
        cells = List.copyOf(cells);
        covers = List.copyOf(covers);
    }

    /** Whether something is closed before it. */
    boolean closed() {
        return !covers.isEmpty();
    }

    /** The middle of cell {@code n} in {@code box}, at the floor's top there or a carpet's (near enough). */
    WalkGrid.Point at(Box box, int n) {
        return point(box, cells.get(n));
    }

    WalkGrid.Point outside(Box box) {
        return point(box, out);
    }

    static WalkGrid.Point point(Box box, int[] c) {
        return new WalkGrid.Point(box.minX() + c[0] + 0.5, box.minY() + c[1], box.minZ() + c[2] + 0.5);
    }

    /** Whether feet at (x, y, z) in {@code box} are in one of its blocks. */
    boolean holds(Box box, double x, double y, double z) {
        for (int[] c : cells) {
            if ((int) Math.floor(x) - box.minX() == c[0] && (int) Math.floor(z) - box.minZ() == c[2]
                    && Math.abs(y - box.minY() - c[1]) < 1.6) {
                return true;
            }
        }
        return false;
    }

    /** The key all its pictures' keys start with. */
    String prefix() {
        return PREFIX + key + ".";
    }

    /** The key of the pictures that move when cover {@code n} opens. */
    String prefix(int n) {
        return prefix() + "c" + n + ".";
    }
}
