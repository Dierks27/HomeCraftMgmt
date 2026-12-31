package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballArt.Pose;

/** How far a painted footballer reaches to both sides of the spot he stands on, for the tests of the picture. */
public final class FootballEdges {

    private FootballEdges() {
    }

    /** The left and the right edge of all that is painted of him but his shadow, letter points from his middle. */
    public static double[] of(Pose pose, int dir) {
        FootballMan.Man m = FootballMan.man(FootballMan.same(pose), dir);
        double[] out = {99, -99};
        look(out, m.layers(), FootballMan.CELL, 0);
        if (!FootballMan.low(pose)) {
            look(out, FootballMan.helmet(dir), FootballMan.HEAD, m.headX() - FootballMan.HEAD / 2);
        }
        return out;
    }

    private static void look(double[] out, int[][] layers, int size, int left) {
        for (int[] l : layers) {
            for (int i = 0; i < l.length; i++) {
                if (l[i] != 0) {
                    double x = left + i % size - FootballMan.CELL / 2.0;
                    out[0] = Math.min(out[0], x / FootballArt.FINE);
                    out[1] = Math.max(out[1], (x + 1) / FootballArt.FINE);
                }
            }
        }
    }
}
