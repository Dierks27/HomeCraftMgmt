package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

/**
 * Where everybody stands between two plays: the end of one {@link Show}, the beginning of the next. Players 0 to 10 are the
 * home team, 11 to 21 the away team.
 */
public final class Stance {

    /** The officials stand after the men. */
    final double[] x = new double[Drill.ALL];
    final double[] z = new double[Drill.ALL];
    final double[] heading = new double[Drill.ALL];
    final Body[] body = new Body[Drill.ALL];
    final Role[] role = new Role[Show.MEN];
    final int[] place = new int[Show.MEN];
    final String[] named = new String[Show.MEN];
    /** Who still has the ball in his hands, or -1, and the name over him. */
    int holder = -1;
    String name = "";
    double ballX;
    double ballZ;
    double ballY;
    Side offense = Side.NONE;
    /** Does the clock of the game go on? Then in the last minutes nobody has time for a huddle. */
    boolean clockRuns;

    Stance() {
    }

    public double x(int man) {
        return x[man];
    }

    public double z(int man) {
        return z[man];
    }

    public Role role(int man) {
        return role[man];
    }

    public double ballX() {
        return ballX;
    }

    public double ballZ() {
        return ballZ;
    }
}
