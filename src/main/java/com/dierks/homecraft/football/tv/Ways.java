package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.FootballArt;

/**
 * Which of the painted ways round each man is drawn in, step by step: angles on the field (0 to the right of the screen, growing
 * toward the camera) become one of {@link FootballArt#DIRS}. He keeps the one he has until he has clearly turned, or he would
 * twitch between two neighbours. Pure.
 */
final class Ways {

    /** Straight ahead, to his right, to his left. */
    static final int AHEAD = 0;
    static final int RIGHT = 1;
    static final int LEFT = 2;

    private static final double ONE = 2 * Math.PI / FootballArt.DIRS;
    /** So much farther than half the way to the next one he must have turned. */
    private static final double MORE = 0.12;
    /** Radians his head is off his body before it is drawn turned, and before it is drawn straight again. */
    private static final double TURNED = 0.5;
    private static final double STRAIGHT = 0.32;

    private final byte[][] dir;
    private final byte[][] head;

    Ways(int men, int steps) {
        dir = new byte[men][steps];
        head = new byte[men][steps];
    }

    /** The steps of a man one after the other: his body's angle and his head's. */
    void put(int man, int step, double body, double eyes) {
        int now = (int) Math.floorMod(Math.round(body / ONE), (long) FootballArt.DIRS);
        double off = Math.IEEEremainder(eyes - body, 2 * Math.PI);
        int side = 0;
        if (step > 0) {
            int was = dir[man][step - 1];
            if (Math.abs(Math.IEEEremainder(body - was * ONE, 2 * Math.PI)) < ONE * (0.5 + MORE)) {
                now = was;
            }
            side = head[man][step - 1];
        }
        dir[man][step] = (byte) now;
        boolean still = side == RIGHT && off > STRAIGHT || side == LEFT && off < -STRAIGHT;
        head[man][step] = (byte) (still ? side : off > TURNED ? RIGHT : off < -TURNED ? LEFT : AHEAD);
    }

    int dir(int man, int step) {
        return dir[man][step];
    }

    int head(int man, int step) {
        return head[man][step];
    }
}
