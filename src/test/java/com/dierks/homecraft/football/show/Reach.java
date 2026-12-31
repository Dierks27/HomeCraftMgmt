package com.dierks.homecraft.football.show;

import java.util.ArrayList;
import java.util.List;

/**
 * Watches everybody around a man who runs with the ball. The owner's rule: whoever has him within reach tries to get him, and
 * nobody just runs along beside or before him.
 */
final class Reach {

    static final double STEP = 0.05;
    /** An arm's length and a step, yards; longer than half a second nobody is so near without a try. */
    static final double REACH = 1.8;
    static final double REACH_TIME = 0.5;
    /** Beside or before him so near for more than a second: an escort. */
    static final double ALONG = 4;
    static final double ALONG_TIME = 1;

    /** One man who did nothing for so long. */
    record Idle(boolean inReach, int man, Role role, double from, double time) {
    }

    /** One who went for him and missed: when, and how. */
    record Miss(int man, Role role, double t, Body how) {
    }

    final List<Idle> idle = new ArrayList<>();
    final List<Miss> misses = new ArrayList<>();
    /** So long somebody ran with the ball. */
    double ran;

    /** Down, on his way there, with his hands on him, or with a blocker on him: he can't do more. */
    private static boolean tries(Body b) {
        return switch (b) {
            case DIVING, FALLING, DOWN, RISING, WRAPPING, BLOCKING -> true;
            default -> false;
        };
    }

    Reach watch(Show s) {
        Frame f = new Frame();
        Frame next = new Frame();
        double[] near = new double[Show.MEN];
        double[] along = new double[Show.MEN];
        Body[] was = new Body[Show.MEN];
        int had = -1;
        double end = s.length() - 0.1;
        for (double t = s.snapAt(); t < end; t += STEP) {
            s.at(t, f);
            s.at(t + 0.1, next);
            int c = f.holder;
            double du = c < 0 ? 0 : (next.x[c] - f.x[c]) / 0.1;
            double dr = c < 0 ? 0 : (next.z[c] - f.z[c]) / 0.1;
            double v = Math.hypot(du, dr);
            boolean over = t > s.overAt() && (s.extraAt() < 0 || t < s.extraAt());
            // A passer who goes back is no runner yet.
            boolean runs = !over && c >= 0 && next.holder == c && v < 15 && v > (f.role[c] == Role.QUARTERBACK ? 5 : 3);
            if (runs) {
                ran += STEP;
            }
            for (int e = 0; e < Show.MEN; e++) {
                if (!runs || c != had || e / 11 == c / 11 || tries(f.body[e])) {
                    if (runs && e / 11 != c / 11 && was[e] != f.body[e] && (f.body[e] == Body.DIVING || f.body[e] == Body.WRAPPING || f.body[e] == Body.FALLING)
                            && was[e] != Body.DIVING && was[e] != Body.WRAPPING && was[e] != Body.FALLING && Math.hypot(f.x[e] - f.x[c], f.z[e] - f.z[c]) < 4) {
                        misses.add(new Miss(e, f.role[e], t, f.body[e]));
                    }
                    ends(near, along, e, f, t);
                } else {
                    double eu = f.x[e] - f.x[c];
                    double er = f.z[e] - f.z[c];
                    double far = Math.hypot(eu, er);
                    boolean behind = (eu * du + er * dr) / v < -0.5;
                    near[e] = far < REACH ? near[e] + STEP : done(true, near[e], e, f, t);
                    along[e] = far < ALONG && !behind ? along[e] + STEP : done(false, along[e], e, f, t);
                }
                was[e] = f.body[e];
            }
            had = c;
        }
        return this;
    }

    private void ends(double[] near, double[] along, int e, Frame f, double t) {
        near[e] = done(true, near[e], e, f, t);
        along[e] = done(false, along[e], e, f, t);
    }

    private double done(boolean inReach, double time, int e, Frame f, double t) {
        if (time > (inReach ? REACH_TIME : ALONG_TIME) + 1e-6) {
            idle.add(new Idle(inReach, e, f.role[e], t - time, time));
        }
        return 0;
    }
}
