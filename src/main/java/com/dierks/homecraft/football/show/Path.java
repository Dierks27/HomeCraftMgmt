package com.dierks.homecraft.football.show;

import java.util.Arrays;

/**
 * A way through timed points: a smooth glide that never swings past a point (a monotone cubic between each two). Before the
 * first point it stands there, after the last one too.
 */
final class Path {

    private final double[] t;
    private final double[] u;
    private final double[] r;
    private final double[] du;
    private final double[] dr;

    /** Through the first {@code n} points, leaving the first one at the speed ({@code vu}, {@code vr}). */
    Path(double[] t, double[] u, double[] r, int n, double vu, double vr) {
        this.t = Arrays.copyOf(t, n);
        this.u = Arrays.copyOf(u, n);
        this.r = Arrays.copyOf(r, n);
        for (int i = 1; i < n; i++) {
            this.t[i] = Math.max(this.t[i], this.t[i - 1] + 0.05);
        }
        this.du = slopes(this.t, this.u, vu);
        this.dr = slopes(this.t, this.r, vr);
    }

    /** The same way in more time. */
    Path slower(double times) {
        double[] later = t.clone();
        for (int i = 1; i < later.length; i++) {
            later[i] = t[0] + (t[i] - t[0]) * times;
        }
        return new Path(later, u, r, t.length, du[0] / times, dr[0] / times);
    }

    /**
     * The same way with a step aside: {@code by} yards to the right of where he runs (left when less than nothing) at the moment
     * {@code at}, begun and over again within about two and a half times {@code wide} seconds. Never before {@code from} or at
     * the very end.
     */
    Path aside(double at, double by, double wide, double from, double end) {
        double du0 = u(at + 0.1) - u(at - 0.1);
        double dr0 = r(at + 0.1) - r(at - 0.1);
        double len = Math.hypot(du0, dr0);
        if (len < 0.2 || at - wide * 1.3 < from || at + wide * 1.3 > end) {
            return this;
        }
        Path next = new Path(t, u, r, t.length, 0, 0);
        System.arraycopy(du, 0, next.du, 0, du.length);
        System.arraycopy(dr, 0, next.dr, 0, dr.length);
        int n = steps.length;
        next.steps = Arrays.copyOf(steps, n + 1);
        next.steps[n] = new double[]{at, -dr0 / len * by, du0 / len * by, wide};
        return next;
    }

    /** Between which two points it was asked about last: mostly it is the same again. */
    private int near;

    /** Steps aside on the way: when, how far along and across the field, how long. */
    private double[][] steps = {};

    private double aside(int which, double at) {
        double all = 0;
        for (double[] s : steps) {
            double x = Math.abs(at - s[0]) / (s[3] * 1.3);
            if (x < 1) {
                double part = 1 - x * x;
                all += s[which] * part * part;
            }
        }
        return all;
    }

    private static double[] slopes(double[] t, double[] p, double first) {
        int n = t.length;
        double[] d = new double[n];
        if (n < 2) {
            return d;
        }
        double before = (p[1] - p[0]) / (t[1] - t[0]);
        d[0] = first * before <= 0 ? 0 : Math.signum(before) * Math.min(Math.abs(first), 3 * Math.abs(before));
        for (int i = 1; i < n - 1; i++) {
            double after = (p[i + 1] - p[i]) / (t[i + 1] - t[i]);
            if (before * after > 0) {
                double h0 = t[i] - t[i - 1];
                double h1 = t[i + 1] - t[i];
                double a = 2 * h1 + h0;
                double b = h1 + 2 * h0;
                d[i] = (a + b) / (a / before + b / after);
            }
            before = after;
        }
        return d;
    }

    double end() {
        return t[t.length - 1];
    }

    double u(double at) {
        return value(u, du, at) + (steps.length == 0 ? 0 : aside(1, at));
    }

    double r(double at) {
        return value(r, dr, at) + (steps.length == 0 ? 0 : aside(2, at));
    }

    private double value(double[] p, double[] d, double at) {
        int n = t.length;
        if (at <= t[0]) {
            return p[0];
        }
        if (at >= t[n - 1]) {
            return p[n - 1];
        }
        int i = near;
        while (at > t[i + 1]) {
            i++;
        }
        while (at <= t[i]) {
            i--;
        }
        near = i;
        double h = t[i + 1] - t[i];
        double s = (at - t[i]) / h;
        double s2 = s * s;
        double s3 = s2 * s;
        return (2 * s3 - 3 * s2 + 1) * p[i] + (s3 - 2 * s2 + s) * h * d[i] + (3 * s2 - 2 * s3) * p[i + 1] + (s3 - s2) * h * d[i + 1];
    }
}
