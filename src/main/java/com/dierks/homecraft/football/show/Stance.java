package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

/**
 * Where everybody stands between two plays: the end of one {@link Show}, the beginning of the next. Players 0 to 10 are the
 * home team, 11 to 21 the away team.
 */
public final class Stance {

    final double[] x = new double[Show.MEN];
    final double[] z = new double[Show.MEN];
    final double[] heading = new double[Show.MEN];
    final Role[] role = new Role[Show.MEN];
    double ballX;
    double ballZ;
    double ballY;
    Side offense = Side.NONE;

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
