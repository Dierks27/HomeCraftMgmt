package com.dierks.homecraft.unicorn;

/**
 * Where a unicorn slips through the leaves of a wood, pure: low branches over a step leave it no room to climb, and it stood
 * there while its rider held on. So one that is held up by nothing but leaves hops to the first free place behind them.
 * Only a tree's own leaves: a hedge somebody has planted stays a hedge, and nothing is ever broken.
 */
final class LeafHop {

    /** What is in a block, as a unicorn meets it. */
    enum Is {
        FREE,
        /** A tree's own leaves. */
        LEAVES,
        /** Anything else that stops it, or that it had better not stand in. */
        STOPS
    }

    interface Wood {
        Is at(int x, int y, int z);
    }

    /** Straight on first, then more and more to a side (degrees): a trunk stands in the middle of its leaves. */
    private static final int[] ASIDE = {0, 25, -25, 50, -50, 70, -70};

    record Place(double x, double y, double z) {
    }

    /** No further than this (blocks), looked for in steps of so much. */
    static final double FAR = 6;
    private static final double STEP = 0.25;
    /**
     * Half its width (a hair less, for the wall it leans on), and how much room it needs on its way and, with its rider's head,
     * where it comes out (blocks).
     */
    private static final double HALF = 0.69;
    private static final int LOW = 2;
    private static final int HIGH = 3;

    private LeafHop() {
    }

    /**
     * The first free place behind the leaves before a unicorn that stands at {@code x}, {@code y}, {@code z} and wants to go
     * along {@code dx}, {@code dz} (of length 1), up to {@code climb} blocks higher than here; or null. Best one with room for
     * its rider's head too, or else one where they duck.
     */
    static Place behind(Wood wood, double x, double y, double z, double dx, double dz, int climb) {
        for (int high : new int[]{HIGH, LOW}) {
            for (int aside : ASIDE) {
                double a = Math.toRadians(aside);
                double cos = Math.cos(a);
                double sin = Math.sin(a);
                Place p = straight(wood, x, y, z, dx * cos - dz * sin, dx * sin + dz * cos, climb, high);
                if (p != null) {
                    return p;
                }
            }
        }
        return null;
    }

    private static Place straight(Wood wood, double x, double y, double z, double dx, double dz, int climb, int high) {
        int feet = (int) Math.floor(y + 0.05);
        Place best = null;
        double least = FAR + 1;
        for (int up = 0; up <= climb; up++) {
            int at = feet + up;
            int leaves = 0;
            for (int k = feet; k <= at && leaves >= 0; k++) {
                leaves = add(leaves, room(wood, x, k, z, LOW)); // straight up first
            }
            for (double far = STEP; far <= FAR && far < least && leaves >= 0; far += STEP) {
                double px = x + dx * far;
                double pz = z + dz * far;
                leaves = add(leaves, room(wood, px, at, pz, LOW));
                if (leaves > 0 && room(wood, px, at, pz, high) == 0 && wood.at(floor(px), at - 1, floor(pz)) != Is.FREE) {
                    least = far;
                    best = new Place(px, at, pz);
                }
            }
        }
        return best;
    }

    private static int add(int leaves, int more) {
        return leaves < 0 || more < 0 ? -1 : leaves + more;
    }

    /** How many leaves are where it would be, {@code high} blocks high; -1 when anything else is. */
    private static int room(Wood wood, double x, int y, double z, int high) {
        int leaves = 0;
        for (int bx = floor(x - HALF); bx <= floor(x + HALF); bx++) {
            for (int bz = floor(z - HALF); bz <= floor(z + HALF); bz++) {
                for (int by = y; by < y + high; by++) {
                    switch (wood.at(bx, by, bz)) {
                        case STOPS -> {
                            return -1;
                        }
                        case LEAVES -> leaves++;
                        default -> {
                            // room
                        }
                    }
                }
            }
        }
        return leaves;
    }

    private static int floor(double d) {
        return (int) Math.floor(d);
    }
}
