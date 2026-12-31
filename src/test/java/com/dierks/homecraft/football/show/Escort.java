package com.dierks.homecraft.football.show;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks at a runner as one sees him on the big TV, where a yard along the field is wide and a yard across it is flat: whoever is
 * eight yards to his side stands right beside him there. Nobody who is free and on his feet goes along with him like that, at his
 * heels or away before him, without trying to get him.
 */
final class Escort {

    /** How the TV draws a yard along the field and a yard across it, blocks; and how near is beside him there. */
    private static final double WIDE = 0.28;
    private static final double HIGH = 0.085;
    private static final double BESIDE = 0.95;
    private static final double STEP = 0.05;
    /** A man of the runner's side so near has his hands on him, yards. */
    private static final double HELD = 2.4;
    private static final double[] LONGEST = {1.2, 1.5, 1.5};
    private static final String[] WHAT = {"beside him", "at his heels", "away before him"};

    final List<String> found = new ArrayList<>();

    private static boolean tries(Body b) {
        return switch (b) {
            case DIVING, FALLING, DOWN, RISING, WRAPPING -> true;
            default -> false;
        };
    }

    Escort watch(Show s) {
        Frame f = new Frame();
        Frame next = new Frame();
        double[][] time = new double[WHAT.length][Show.MEN];
        int had = -1;
        double end = s.overAt() - 0.3;
        for (double t = s.snapAt(); t < end; t += STEP) {
            s.at(t, f);
            s.at(t + 0.1, next);
            int c = f.holder;
            double du = c < 0 ? 0 : (next.x[c] - f.x[c]) / 0.1;
            double dr = c < 0 ? 0 : (next.z[c] - f.z[c]) / 0.1;
            double v = Math.hypot(du, dr);
            boolean runs = c >= 0 && c == had && next.holder == c && v > 4.5 && v < 15;
            for (int e = 0; e < Show.MEN; e++) {
                boolean free = runs && e / 11 != c / 11 && !tries(f.body[e]) && !held(f, e, c);
                double eu = free ? f.x[e] - f.x[c] : 0;
                double er = free ? f.z[e] - f.z[c] : 0;
                double goesU = (next.x[e] - f.x[e]) / 0.1;
                double goesR = (next.z[e] - f.z[e]) / 0.1;
                double along = free ? (eu * du + er * dr) / v : 0;
                double far = Math.hypot(eu, er);
                double before = eu * Math.signum(du);
                double with = free ? (goesU * du + goesR * dr) / v : 0;
                count(time, 0, e, free && before > -2.2 && Math.hypot(before * WIDE, er * HIGH) < BESIDE && goesU * Math.signum(du) > 3, s, t);
                count(time, 1, e, free && far < 4 && along <= -1.5 && Math.hypot(goesU, goesR) > 3, s, t);
                // The same way as he, not across to him.
                count(time, 2, e, free && far < 14 && along > 2 && with > 3 && with > 0.8 * Math.hypot(goesU, goesR), s, t);
            }
            had = c;
        }
        return this;
    }

    private static boolean held(Frame f, int e, int runner) {
        for (int k = 0; k < Show.MEN; k++) {
            if (k != runner && k / 11 == runner / 11 && !tries(f.body[k]) && Math.hypot(f.x[k] - f.x[e], f.z[k] - f.z[e]) < HELD) {
                return true;
            }
        }
        return false;
    }

    private void count(double[][] time, int what, int e, boolean now, Show s, double t) {
        if (now) {
            time[what][e] += STEP;
            return;
        }
        if (time[what][e] > LONGEST[what] + 1e-6 && !triesSoon(s, e, t)) {
            found.add(String.format("man %d %s from %.1f for %.2f", e, WHAT[what], t - time[what][e], time[what][e]));
        }
        time[what][e] = 0;
    }

    private static boolean triesSoon(Show s, int e, double t) {
        Frame f = new Frame();
        for (double at = t - 0.1; at < t + 1 && at < s.length(); at += 0.1) {
            s.at(at, f);
            if (tries(f.body[e]) || f.body[e] == Body.BLOCKING) {
                return true;
            }
        }
        return false;
    }
}
