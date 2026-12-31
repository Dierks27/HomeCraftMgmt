package com.dierks.homecraft.pack;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble's gown, for a client with CraftBridge Client: a violet overskirt that opens before her in a soft curve over a rose
 * one, both edged with cream lace; a round lace collar, short puffed sleeves over long ones, a golden belt. Shells round her
 * body ({@link Sculpt#shell}), each painted in one piece and in full light, so its white is white.
 */
final class ThimbleGown {

    static final int VIOLET = 0x9A66D2;
    static final int ROSE = 0xF28DB4;
    static final int CREAM = 0xFFF9EF;
    private static final int LACE = 0xE3BFDA;
    static final int GOLD = 0xF2BE3C;

    private ThimbleGown() {
    }

    /** Cloth in soft folds: {@code v} 0 in the depth of one, 1 on its ridge. A few even tones. */
    private static int silk(int rgb, double v) {
        double[] tone = {0.74, 0.83, 0.92, 1, 1.07};
        int i = (int) Math.max(0, Math.min(4, v * 5));
        return i == 4 ? mix(shade(rgb, 1.03), 0xFFFFFF, 0.14) : shade(rgb, tone[i]);
    }

    /** How far round it is, in degrees: 0 before her, 180 behind. */
    private static double round(double x, double z) {
        return Math.toDegrees(Math.atan2(x, -z));
    }

    /** The overskirt opens before her: half of that in pixels, {@code t} of the way from her waist to its hem. */
    private static double open(double t) {
        double sweep = Math.max(0, (t - 0.55) / 0.45);
        return 0.25 + 4.0 * Math.pow(t, 1.25) + 4.2 * sweep * sweep;
    }

    private static final double[][] BELL = {{1.3, 0, 0, 4.65, 2.65, 0.4}, {-2.2, 0, 0, 5.2, 3.4, 1.4}, {-3.4, 0, 0, 6.0, 4.4, 3.4}, {-5.8, 0, 0, 7.5, 6.2, 4.8},
            {-8.6, 0, 0, 8.9, 7.8, 6.2}, {-11.2, 0, 0, 9.9, 9.0, 7.4}};
    private static final double HEM = -11.2;

    private static double[][] bell(double out, double low) {
        double[][] all = new double[BELL.length][];
        for (int i = 0; i < all.length; i++) {
            double[] b = BELL[i];
            all[i] = new double[]{i == all.length - 1 ? low : b[0], 0, 0, b[3] + out, b[4] + out, b[5]};
        }
        return all;
    }

    /** Lace along an edge {@code d} pixels away, {@code s} pixels along it: small round scallops with a hole in each; -1 past them. */
    private static int lace(double d, double s) {
        double in = s / 1.5 - Math.floor(s / 1.5) - 0.5; // -0.5 to 0.5 across one
        double edge = 0.5 * (1 - Math.sqrt(Math.max(0, 1 - 4 * in * in)));
        if (d < edge) {
            return -1;
        }
        if (Math.hypot(in * 1.5, d - 0.7) < 0.2) {
            return LACE;
        }
        return CREAM;
    }

    static Sculpt skirt() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST).hollow(true);
        s.drum(-0.6, 1.0, 4.2, -2.4, 2.4, s.plain(VIOLET)); // the cloth under her belt
        // the petticoat's lace, the rose skirt, the violet one
        s.shell((x, y, z) -> {
            double d = y + 12.75;
            int l = lace(d, Math.toRadians(round(x, z)) * 9.4);
            return l;
        }, -5, 6, new double[]{-10.6, 0, 0, 8.6, 7.7, 6.4}, new double[]{-12.75, 0, 0, 9.05, 8.2, 6.8});
        s.shell((x, y, z) -> {
            double to = round(x, z);
            double t = (1.3 - y) / 13.4;
            double fold = 0.5 + 0.45 * Math.cos(Math.toRadians(to) * 15) * Math.min(1, 0.45 + t);
            double d = y + 12.1;
            double hem = 0.35 - 0.35 * Math.sqrt(Math.abs(Math.sin(Math.toRadians(to) * 14)));
            if (d < hem) {
                return -1;
            }
            double past = open(Math.min(1, t * 1.05)) - Math.abs(x);
            return silk(ROSE, fold - (past < 0.7 && z < 0 ? 0.2 : 0) + (d > 1.2 && d < 1.45 ? -0.25 : 0.06));
        }, -5, 6, bell(-0.55, -12.1));
        s.shell((x, y, z) -> {
            double to = round(x, z);
            double t = (1.3 - y) / (1.3 - HEM);
            double a = Math.toRadians(to);
            double past = z < 0 ? Math.abs(x) - open(t) : 9;
            double along = z < 0 && Math.abs(x) < 6 ? 0 : a * 9.6;
            double curve = y * 1.12 + (Math.abs(x) - open(t)) * 0.4;
            if (past < 1.4) { // the curved edge, or where it is open
                int l = lace(past, curve);
                if (past < 0 || l < 0 || y - HEM > 1.4) {
                    return past < 0 ? -1 : l;
                }
                int low = lace(y - HEM, a * 9.6);
                return low < 0 ? -1 : l;
            }
            if (y - HEM < 1.4) {
                return lace(y - HEM, a * 9.6);
            }
            double fold = 0.5 + 0.42 * Math.cos(a * 13) * Math.min(1, 0.3 + 1.1 * t) + 0.12 * Math.cos(a * 31 + 1) * (1 - t);
            fold -= past < 1.8 || y - HEM < 1.8 ? 0.22 : 0; // the lace lies on it
            return silk(VIOLET, fold + 0.03 + along * 0);
        }, -5, 6, bell(0, HEM));
        return s;
    }

    /** What sits firmly on her body: the bodice, the belt, the collar, her puffed sleeves. */
    static void body(Sculpt s) {
        s.shell((x, y, z) -> {
            double m = Math.abs(x);
            double seam = Math.abs(m - (1.6 + 0.12 * Math.max(0, y - 1)));
            double v = 0.72 - 0.028 * m * m + (seam < 0.13 && z < 0 ? -0.2 : 0) - (y < 2.6 ? 0.08 : 0);
            return silk(VIOLET, v);
        }, -5, 6, new double[]{10.02, 0, 0, 4.4, 2.42, 0.35}, new double[]{0.6, 0, 0, 4.5, 2.5, 0.4});
        // the belt, closed with a small golden button: she sews
        s.shell((x, y, z) -> y > 1.72 ? 0xFFDF7E : y < 1.12 ? 0xD09A28 : GOLD, -5, 6, new double[]{1.98, 0, 0, 4.75, 2.76, 0.5}, new double[]{0.92, 0, 0, 4.85, 2.88, 0.6});
        s.card((x, y) -> {
            double r = Math.hypot(x, y);
            boolean hole = Math.abs(Math.abs(x) - 0.27) < 0.13 && Math.abs(Math.abs(y) - 0.27) < 0.13;
            return r > 1.02 ? -1 : hole ? 0x9A6B1C : r > 0.8 ? 0xD8A22E : x - y > 0.45 ? 0xFFDF7E : 0xFFEDB0;
        }, 0, 0, 0, 1.45, -3.0, 2.2, 2.2);
        // the collar: two round halves of lace that lie on her shoulders
        s.shell((x, y, z) -> {
            double low = z < 0 ? 8.35 + Math.max(0, 0.9 - Math.abs(x)) * 0.9 : 8.35;
            if (y < low || z < 0 && Math.abs(x) < 0.12 && y < 9.6) {
                return -1;
            }
            return lace((y - low) * 1.25, Math.toRadians(round(x, z)) * 4.55);
        }, -5, 6, new double[]{10.0, 0, 0, 2.6, 2.3, 1.7}, new double[]{9.45, 0, 0, 3.5, 2.85, 1.9}, new double[]{8.35, 0, -0.05, 4.15, 3.2, 2.1});
        s.hollow(true);
        for (int side = -1; side <= 1; side += 2) {
            double x0 = side * 5.55;
            Sculpt.Solid petals = (x, y, z) -> {
                double a = Math.atan2(x - x0, -z);
                double fold = 0.6 + 0.34 * Math.cos(a * 9) + (y > 8.7 ? 0.1 : -0.08);
                // two petals that open over a rose puff, as her skirt does, before her and a little to the side
                double past = Math.abs(Math.IEEEremainder(a - Math.signum(x0) * 0.62, 2 * Math.PI)) * 2.9 - 0.2 - 0.62 * Math.max(0, 10.2 - y);
                if (past < 0) {
                    return silk(ROSE, fold);
                }
                return past < 0.75 ? lace(past * 1.3, y * 1.1) < 0 ? silk(ROSE, 0.4) : CREAM : silk(VIOLET, fold - (past < 1.1 ? 0.2 : 0));
            };
            s.hollow(false).shell(petals, -5, 6, new double[]{11.05, x0, 0, 0.1, 0.4, 0.1}, new double[]{10.85, x0, 0, 1.5, 1.9, 0.9},
                    new double[]{10.3, x0, 0, 2.3, 2.65, 1.2}, new double[]{9.3, x0, 0, 2.6, 2.95, 1.7});
            s.hollow(true).shell(petals, -5, 6, new double[]{9.3, x0, 0, 2.6, 2.95, 1.7}, new double[]{8.3, x0, 0, 2.72, 3.05, 1.9}, new double[]{7.3, x0, 0, 2.74, 3.07, 1.9});
            s.shell((x, y, z) -> lace((y - 6.4) * 1.2, Math.atan2(x - x0, -z) * 2.87), -5, 6, new double[]{7.5, x0, 0, 2.1, 2.45, 1.4},
                    new double[]{6.4, x0, 0, 2.4, 2.72, 1.6});
        }
        s.hollow(false);
    }
}
