package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.show.Drill.Move;

import java.util.Random;

/**
 * A punt while it is in the air: the kicking team's two outside men want to be at the returner first, and each is fought all the
 * way down the field by one man of the other team or two. How long they are held up follows from how far the ball comes back:
 * they are there with it when it doesn't, one of them is there too soon and misses on a middling return, and on a long one
 * nobody gets free. The others turn and run back before those they blocked, and set up in front of the returner.
 */
final class Gunners {

    /** Men of the line-up: the two outside, those lined up on them, the two deeper ones. */
    private static final int[] GUNNERS = {7, 8};

    /** A free man at full speed, and two who fight on their way. */
    private static final double FREE = 8.7;
    private static final double FIGHT = 2.1;

    private final Drill d;
    private final Random rng;
    private final double landU;
    private final double landR;
    private final double snap;
    /** When it comes down. */
    private final double down;
    /** On which side of the returner his men open the way, 1 on the kickers' right. */
    final double lane;
    /** The one who is at the returner too soon, or -1. */
    final int early;
    /** Whoever should have him in the end. */
    final int[] first;

    /** When this gunner fights with his man: from, until. */
    private final double[][][] fights = new double[2][][];
    private final Path[] ways = new Path[2];
    private final boolean[] beaten = new boolean[2];

    /** @param back how far the ball comes back; less than nothing when nobody runs with it. {@code near}: the gunner who is free first */
    Gunners(Drill d, Random rng, double landU, double landR, double snap, double down, double back, double lane) {
        this.d = d;
        this.rng = rng;
        this.landU = landU;
        this.landR = landR;
        this.snap = snap;
        this.down = down;
        this.lane = lane;
        int free = rng.nextInt(2);
        for (int g = 0; g < 2; g++) {
            double side = g == 0 ? -1 : 1;
            double u;
            double r;
            if (back < 0.5) {
                // Nobody runs with it: both are there, the second a step later.
                u = landU - (g == free ? 1.8 : 4.5);
                r = landR + side * (g == free ? 2.9 : 3.4);
                beaten[g] = true;
            } else if (back < 4 && g == free) {
                u = landU - 2.3;
                r = landR + side * 1.4;
                beaten[g] = true;
            } else if (back < 11 && g == free) {
                // He comes down where the returner will be stopped.
                u = landU - back - 2;
                r = landR + side * 3 + lane * 2;
                beaten[g] = true;
            } else if (back < 26 && g == free) {
                // There a moment too soon, at full speed.
                u = landU - 5.5;
                r = landR + side * 3;
                beaten[g] = true;
            } else {
                u = landU - Math.max(9.5, Math.min(12.5, back * 0.6 + 4));
                r = clamp(landR + side * (9 + rng.nextDouble() * 3), -23, 23);
            }
            way(g, u, r, back >= 0.5);
        }
        first = back < 11 ? new int[]{GUNNERS[free], GUNNERS[1 - free]} : new int[]{GUNNERS[1 - free]};
        early = back >= 11 && back < 26 ? GUNNERS[free] : -1;
        doubles = back >= 18;
    }

    /** On a long return a second man helps against each of them. */
    private final boolean doubles;

    private static double clamp(double v, double least, double most) {
        return Math.max(least, Math.min(most, v));
    }

    /** From the line to where he is when the ball comes down, and {@code on} from there, with as many fights on the way as he has seconds to spare. */
    private void way(int g, double toU, double toR, boolean on) {
        int man = GUNNERS[g];
        double u = d.u[man];
        double r = d.r[man];
        double side = Math.signum(r - landR) == 0 ? 1 : g == 0 ? -1 : 1;
        double begins = snap + 0.12;
        double time = down - 0.1 - begins;
        double far = Math.hypot(toU - u, toR - r);
        // First the two come together over the ball's line, each halfway.
        double gap = Math.max(0, d.u[man + 10] - u - 1.5) / 2;
        double spare = Math.max(on || !beaten[g] ? 0.4 : 0.2, (time - 0.45 - gap / 9 - far / FREE) / (1 - FIGHT / FREE));
        double[] part = spare < 0.9 ? new double[]{spare} : spare < 2.2 ? new double[]{spare * 0.55, spare * 0.45}
                : new double[]{spare * 0.4, spare * 0.32, spare * 0.28};
        int n = 0;
        double[] ts = new double[4 + part.length * 2];
        double[] us = new double[ts.length];
        double[] rs = new double[ts.length];
        double[][] fight = new double[part.length][];
        double t = begins;
        double all = Math.max(4, toU - u);
        ts[n] = t;
        us[n] = u;
        rs[n++] = r;
        if (gap > 0.1) {
            t += gap / 6.5 + 0.06;
            u += gap;
            ts[n] = t;
            us[n] = u;
            rs[n++] = r;
        }
        for (int k = 0; k < part.length; k++) {
            if (k > 0) {
                // Free of him, and down the field along the side line until he has him again.
                double nu = u + (all - part.length * 2) * 0.9 / part.length;
                double nr = clamp(r + side * 1.2, -24, 24);
                if (k == part.length - 1) {
                    nr += (toR - nr) * 0.3;
                }
                t += Math.hypot(nu - u, nr - r) / FREE + 0.2;
                u = nu;
                r = nr;
                ts[n] = t;
                us[n] = u;
                rs[n++] = r;
            }
            fight[k] = new double[]{t, t + part[k]};
            t += part[k];
            u += part[k] * FIGHT;
            r = clamp(r + side * part[k] * 0.5, -24.3, 24.3);
            ts[n] = t;
            us[n] = u;
            rs[n++] = r;
        }
        ts[n] = Math.max(t + Math.hypot(toU - u, toR - r) / 9.3, down - 0.1);
        us[n] = toU;
        rs[n++] = toR;
        if (on) {
            // He doesn't stop there: straight on at the returner.
            double next = Math.max(0.5, Math.hypot(landU - toU, landR - toR));
            ts[n] = ts[n - 1] + 0.7;
            us[n] = toU + (landU - toU) / next * 6;
            rs[n++] = toR + (landR - toR) / next * 6;
        }
        ways[g] = new Path(ts, us, rs, n, 0, 0);
        fights[g] = fight;
    }

    /** From the snap on. */
    void go() {
        for (int k = 0; k < 2; k++) {
            int g = k;
            Move run = Moves.follow(ways[g], null, 0);
            d.move[GUNNERS[g]] = (dr, i, t) -> {
                run.steer(dr, i, t);
                int j = GUNNERS[g] + 10;
                if (fights(g, t) && dr.apart(i, j) < 2.6) {
                    dr.look(i, dr.u[j], dr.r[j]);
                    dr.facing(i, Drill.PUSH + 0.6);
                    if (dr.speed(i) < 3.4) {
                        dr.body[i] = Body.BLOCKING;
                    }
                } else if (t > down - 2) {
                    dr.glance(i, landU, landR);
                }
            };
            d.move[GUNNERS[g] + 10] = jam(g, 1);
        }
    }

    /** From the kick on: the deeper two help outside, or go before the returner. */
    void kicked() {
        for (int g = 0; g < 2; g++) {
            int deep = g == 0 ? 19 : 20;
            if (doubles) {
                d.move[deep] = jam(g, -1);
            } else {
                double side = g == 0 ? -1 : 1;
                d.move[deep] = setUp(-1, landU - 8 - g * 2.5, landR + lane * 5 + side * 2.6);
            }
        }
    }

    private boolean fights(int g, double t) {
        for (double[] f : fights[g]) {
            if (t > f[0] - 0.12 && t < f[1]) {
                return true;
            }
        }
        return false;
    }

    /**
     * On him the whole way: between him and the returner when they fight, else at his inside shoulder (or, the second man, at the
     * other one). Whoever is beaten in the end runs behind.
     */
    private Move jam(int g, int inside) {
        int man = GUNNERS[g];
        double in = (g == 0 ? 1 : -1) * inside;
        double[] end = fights[g][fights[g].length - 1];
        return (dr, i, t) -> {
            boolean on = fights(g, t) || t < fights[g][0][0];
            double gu;
            double gr;
            if (on) {
                gu = dr.u[man] + 1.35;
                gr = dr.r[man] + in * 1.05;
            } else if (beaten[g] && t > end[1]) {
                double lost = Math.min(3.2, 0.8 + (t - end[1]) * 1.6);
                gu = dr.u[man] - lost;
                gr = dr.r[man] + in * 1.3;
            } else {
                gu = dr.u[man] + 0.9;
                gr = dr.r[man] + in * 1.55;
            }
            double far = Math.hypot(gu - dr.u[i], gr - dr.r[i]);
            double v = dr.speed(man);
            dr.stop(i);
            // Along with him, and as much faster as he is away from his place.
            dr.lean(i, dr.vu[man] + (gu - dr.u[i]) * 3.5, dr.vr[man] + (gr - dr.r[i]) * 3.5);
            if (far > 3) {
                dr.run(i, gu + dr.vu[man] * 0.5, gr + dr.vr[man] * 0.5, 9.3);
            }
            dr.pushOff(i, 24);
            dr.give(i, 0.6);
            if (on && dr.apart(i, man) < 2.6) {
                dr.look(i, dr.u[man], dr.r[man]);
                dr.facing(i, Drill.PUSH + 0.6);
                if (v < 3.4 && dr.speed(i) < 3.4) {
                    dr.body[i] = Body.BLOCKING;
                }
            } else if (v > 3) {
                dr.glance(i, dr.u[man], dr.r[man]);
            }
        };
    }

    /**
     * Turns and runs back before the man he blocked, faster than that one, and turns round in time: between him and the way the
     * returner takes. {@code man} less than nothing: to that place, and there he waits for whoever comes.
     */
    Move setUp(int man, double u, double r) {
        double own = rng.nextDouble();
        return (dr, i, t) -> {
            double left = down - t;
            double gu = u;
            double gr = r;
            if (man >= 0) {
                double toU = landU - 5 - dr.u[man];
                double toR = landR + lane * 5 - dr.r[man];
                double far = Math.max(0.1, Math.hypot(toU, toR));
                double lead = Math.min(far * 0.6, left > 0.8 ? 3 + own * 5.5 : 2.5 + own * 2.5);
                gu = dr.u[man] + toU / far * lead;
                gr = dr.r[man] + toR / far * lead;
            }
            double off = Math.hypot(gu - dr.u[i], gr - dr.r[i]);
            if (left > 0.5 || off > 3) {
                dr.run(i, gu + (man >= 0 ? dr.vu[man] * 0.4 : 0), gr, (dr.big[i] ? 7.9 : 8.4) + own * 0.7);
                dr.glance(i, landU, landR);
            } else {
                dr.run(i, gu, gr, 3);
            }
            if (off < 1.5 && dr.speed(i) < 3.4) {
                // Round to those who come.
                dr.look(i, man >= 0 ? dr.u[man] : dr.u[i] - 9, man >= 0 ? dr.r[man] : dr.r[i]);
                dr.facing(i, 3);
            }
        };
    }
}
