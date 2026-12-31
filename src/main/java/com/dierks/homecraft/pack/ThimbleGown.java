package com.dierks.homecraft.pack;

import java.util.ArrayList;
import java.util.List;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble's gown, for a client with CraftBridge Client: a royal violet overgown, daisies stitched on it and a golden braid along
 * its lace, that opens before her in a soft curve over a rose one; short puffed sleeves over long ones; an open lace
 * collar tied with a blue-green ribbon, a golden belt. Shells round her body ({@link Sculpt#shell}), each painted in one piece and in full light, so its
 * white is white. Her arms ({@link #arm}) everybody with the pack sees.
 */
final class ThimbleGown {

    static final int VIOLET = 0x7A4CC4;
    static final int ROSE = 0xF0809F;
    static final int CREAM = 0xFFF9EF;
    private static final int LACE = 0xE3BFDA;
    static final int GOLD = 0xF2BE3C;
    /** Her long sleeves, a tone lighter than the gown. */
    private static final int SLEEVE = 0x8B62D2;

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

    /** A small daisy with two leaves, stitch by stitch. */
    private static final String[] DAISY = {
            "..ww.ww..",
            ".wwwwwww.",
            ".wwwywww.",
            "..wyyyw..",
            ".wwwywww.",
            ".wwwwwww.",
            "l.ww.ww.l",
            ".ll...ll."};

    /** The dot (x, y) from a stitched daisy's middle, or -1. */
    private static int daisy(double x, double y) {
        int row = (int) Math.floor(4 - y * Sculpt.FINE);
        int col = (int) Math.floor(4.5 - x * Sculpt.FINE);
        return row < 0 || row >= DAISY.length || col < 0 || col > 8 ? -1 : switch (DAISY[row].charAt(col)) {
            case 'w' -> 0xFFFFFF;
            case 'y' -> 0xFFCE42;
            case 'l' -> 0x86C46A;
            default -> -1;
        };
    }

    /** The little posy down the middle of her bodice. */
    private static final double[][] POSY = {{-0.4, 5.6}, {0.4, 3.6}};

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
        }, -5, 6, bell(-0.3, -12.1));
        s.hollow(false); // it lies close on the rose one: looked at from the side, a dark inside would be a slit down its edge
        s.shell((x, y, z) -> {
            double to = round(x, z);
            double t = (1.3 - y) / (1.3 - HEM);
            double a = Math.toRadians(to);
            double past = z < 0 ? Math.abs(x) - open(t) : 9;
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
            if (past < 1.72 || y - HEM < 1.7) {
                return GOLD; // a braid along the lace
            }
            double at = Math.IEEEremainder(to - 15, 30); // daisies over the hem, one on every side
            double from = to - at;
            if (Math.abs(from) > 40) {
                int flower = daisy(Math.toRadians(at) * 9.2, y - HEM - 3.4);
                if (flower >= 0) {
                    return flower;
                }
            }
            double fold = 0.5 + 0.42 * Math.cos(a * 13) * Math.min(1, 0.3 + 1.1 * t) + 0.12 * Math.cos(a * 31 + 1) * (1 - t);
            fold -= past < 2 || y - HEM < 2 ? 0.22 : 0; // the lace lies on it
            return silk(VIOLET, fold + 0.03);
        }, -5, 6, bell(0, HEM));
        return s;
    }

    /** What sits firmly on her body: the bodice, the belt, the collar. */
    static void body(Sculpt s) {
        s.shell((x, y, z) -> {
            double m = Math.abs(x);
            if (z < 0 && y > 8.05 + 0.5 * m * m) {
                return y > 9.3 + 0.2 * m ? 0xF3BF9C : ThimbleArt.SKIN; // her neck; a soft shade under her chin
            }
            if (z < 0) {
                for (double[] p : POSY) {
                    int flower = daisy(x - p[0], y - p[1]);
                    if (flower >= 0) {
                        return flower;
                    }
                }
            }
            double seam = Math.abs(m - (1.9 + 0.14 * Math.max(0, y - 1)));
            double v = 0.74 - 0.03 * m * m + (seam < 0.13 && z < 0 ? -0.24 : 0) - (y < 2.6 ? 0.1 : 0)
                    + (y < 4.2 ? 0.08 * Math.cos(x * 4.2) : 0); // gathered into the belt
            return silk(VIOLET, v);
        }, -5, 6, new double[]{10.02, 0, 0, 4.4, 2.42, 0.35}, new double[]{0.6, 0, 0, 4.5, 2.5, 0.4});
        // the belt, closed with a small golden button: she sews
        s.shell((x, y, z) -> y > 1.72 ? 0xFFDF7E : y < 1.12 ? 0xD09A28 : GOLD, -5, 6, new double[]{1.98, 0, 0, 4.75, 2.76, 0.5}, new double[]{0.92, 0, 0, 4.85, 2.88, 0.6});
        s.card((x, y) -> {
            double r = Math.hypot(x, y);
            boolean hole = Math.abs(Math.abs(x) - 0.27) < 0.13 && Math.abs(Math.abs(y) - 0.27) < 0.13;
            return r > 1.02 ? -1 : hole ? 0x9A6B1C : r > 0.8 ? 0xD8A22E : x - y > 0.45 ? 0xFFDF7E : 0xFFEDB0;
        }, 0, 0, 0, 1.45, -3.0, 2.25, 2.25);
        // the collar: two round halves of lace that lie on her shoulders, open before her neck
        s.shell((x, y, z) -> {
            double m = Math.abs(x);
            double open = 0.35 + 0.62 * Math.max(0, y - 8.1);
            if (y < 8.35 || z < 0 && m < open) {
                return -1;
            }
            int l = lace((y - 8.35) * 1.25, Math.toRadians(round(x, z)) * 4.55);
            return z < 0 && m < open + 0.22 && l == CREAM ? 0xF0DCE4 : l;
        }, -5, 6, new double[]{10.0, 0, 0, 2.6, 2.3, 1.7}, new double[]{9.45, 0, 0, 3.5, 2.85, 1.9}, new double[]{8.35, 0, -0.05, 4.15, 3.2, 2.1});
        s.card(ThimbleHair::bow, 0, 0, 0, 8.05, -3.45, 3.25, 2.25); // and tied with a ribbon
    }

    /** Her puffed sleeves, round where her arms begin. */
    static void puffs(Sculpt s) {
        for (int side = -1; side <= 1; side += 2) {
            puff(s, side, false);
        }
    }

    private static void puff(Sculpt s, int side, boolean end) {
        double x0 = side * 5.55;
        Sculpt.Solid puff = (x, y, z) -> { // gathered at her shoulder and into the lace
            double a = Math.atan2(x - x0, -z);
            double fold = 0.62 + 0.3 * Math.cos(a * 9) * (y > 9.6 || y < 8.4 ? 1 : 0.55) + (y > 9 ? 0.1 : y < 7.9 ? -0.16 : 0);
            return y < 7.62 ? GOLD : silk(VIOLET, fold);
        };
        s.hollow(false).shell(puff, -5, 6, new double[]{11.05, x0, 0, 0.1, 0.4, 0.1}, new double[]{10.85, x0, 0, 1.5, 1.9, 0.9},
                new double[]{10.3, x0, 0, 2.3, 2.65, 1.2}, new double[]{9.3, x0, 0, 2.6, 2.95, 1.7});
        s.hollow(true).shell(puff, -5, 6, new double[]{9.3, x0, 0, 2.6, 2.95, 1.7}, new double[]{8.3, x0, 0, 2.72, 3.05, 1.9}, new double[]{7.3, x0, 0, 2.74, 3.07, 1.9});
        s.shell((x, y, z) -> lace((y - 6.4) * 1.2, Math.atan2(x - x0, -z) * 2.87), -5, 6, new double[]{7.5, x0, 0, 2.1, 2.45, 1.4},
                new double[]{6.4, x0, 0, end ? 2.22 : 2.4, end ? 2.57 : 2.72, 1.6});
        s.hollow(false);
    }

    /**
     * One of them alone, for an emote's figure: it goes with the arm. The joint is eight over her waist.
     *
     * @param end for {@link EmoteArt.Toward#END}: its lace is not so wide, or it would be in the shade ({@link Sculpt#RAISED})
     */
    static Sculpt puff(boolean right, boolean end) {
        int side = right ? 1 : -1;
        Sculpt s = new Sculpt(Sculpt.On.LIMB).joint(side * 5, 8);
        puff(s, side, end);
        lid(s, side * 5.55, 6.75, 2.6, 2.95, s.plain(shade(VIOLET, 0.92)));
        return s;
    }

    /**
     * One of her arms from the puff down: a long sleeve, a cuff of lace, her hand. Round the arm itself ({@link Sculpt.On#ARM}),
     * for the game draws a figure's own arms in the shade whatever is painted on them: beside her face they would be somebody
     * else's.
     */
    static Sculpt arm() {
        Sculpt s = new Sculpt(Sculpt.On.ARM);
        hand(s);
        sleeve(s, 0, 9.1, 3.7);
        shoulder(s);
        cuff(s, false);
        // what one sees when she lifts her hand is not its end, which would be the game's darkest brown, but its far side from within
        for (int i = 0; i < 4; i++) {
            boolean broad = i % 2 == 1;
            double far = broad ? 1.6 : 2.08;
            double a = Math.toRadians(90 * i);
            s.card((x, y) -> 0xF0BD9B, 90 * i, 0, -Math.sin(a) * far, 1.8, Math.cos(a) * far, broad ? 4.1 : 3.2, 3.5);
        }
        return s;
    }

    /** How high over the end of the hand the elbow is, on an emote's figure ({@code emote.Pose}). */
    private static final double ELBOW = 6;

    /** The same arm for an emote's figure, which has elbows: from the shoulder to there. The arm's middle is half a pixel out from its joint. */
    static Sculpt upper(boolean right) {
        Sculpt s = new Sculpt(Sculpt.On.LIMB).joint(right ? -0.5 : 0.5, 10);
        sleeve(s, 0.05, 9.1, ELBOW - 0.6); // a hair wider than the other half, which begins within it
        shoulder(s);
        lid(s, 0, 8.75, 2.05, 2.45, s.plain(shade(VIOLET, 0.92)));
        return s;
    }

    /** What is seen past a hand that is held out to somebody: a sleeve is closed there, and no empty ring. */
    private static void lid(Sculpt s, double x, double y, double hx, double hz, int stuff) {
        s.seamless(true);
        for (double[] k : new double[][]{{1, 0.55}, {0.8, 0.82}, {0.55, 1}}) { // round
            s.box(x - hx * k[0], y, -hz * k[1], x + hx * k[0], y + 0.02 * k[0], hz * k[1], stuff);
        }
        s.seamless(false);
    }

    /** And from the elbow to the hand; round at the elbow, which is seen when it is bent, and closed at the hand's end. */
    static Sculpt fore(boolean end) {
        Sculpt s = new Sculpt(Sculpt.On.LIMB).joint(0, ELBOW);
        int skin = s.plain(0xFFDCC0); // no more than its end is seen, mostly in the shade
        s.box(-1.55, 0.04, -2.05, 1.55, 3.4, 2.05, skin);
        hand(s);
        s.shell((x, y, z) -> silk(SLEEVE, 0.62), -5, 6, new double[]{ELBOW + 2.5, 0, 0, 0.3, 0.6, 0.2}, new double[]{ELBOW + 2.2, 0, 0, 1.3, 1.7, 0.6},
                new double[]{ELBOW + 1.5, 0, 0, 1.88, 2.34, 0.8});
        sleeve(s, 0, ELBOW + 1.5, 3.7);
        cuff(s, end);
        lid(s, 0, 3.6, 1.93, 2.38, s.plain(shade(SLEEVE, 0.92)));
        return s;
    }

    private static void hand(Sculpt s) {
        s.shell((x, y, z) -> {
            double a = Math.atan2(x, -z);
            boolean finger = y < 1.25 && Math.abs(z) < 1.5 && Math.abs(Math.abs(z) - 0.62) < 0.13 || y < 1.25 && Math.abs(z) < 1.5 && Math.abs(z) < 0.07;
            return finger ? 0xEDB492 : y < 0.3 || Math.abs(Math.cos(a)) > 0.985 && y < 1 ? 0xF7C6A5 : ThimbleArt.SKIN;
        }, -5, 6, new double[]{3.6, 0, 0, 1.66, 2.14, 0.5}, new double[]{0, 0, 0, 1.68, 2.16, 0.5});
    }

    private static final double[][] SLEEVES = {{9.1, 1.86, 2.32}, {6, 1.92, 2.38}, {3.7, 1.94, 2.4}};

    /** Her long sleeve from one height to another, {@code out} further out. */
    private static void sleeve(Sculpt s, double out, double top, double low) {
        List<double[]> rings = new ArrayList<>();
        for (double y : new double[]{top, 6, low}) {
            if (y <= top && y >= low && (rings.isEmpty() || y < rings.getLast()[0])) {
                double[] a = y > 6 ? SLEEVES[0] : SLEEVES[1];
                double[] b = y > 6 ? SLEEVES[1] : SLEEVES[2];
                double k = (a[0] - y) / (a[0] - b[0]);
                rings.add(new double[]{y, 0, 0, a[1] + (b[1] - a[1]) * k + out, a[2] + (b[2] - a[2]) * k + out, 0.8});
            }
        }
        s.shell((x, y, z) -> {
            double a = Math.atan2(x, -z);
            double fold = 0.62 + 0.2 * Math.cos(a * 5 + 0.5 * Math.sin(y * 1.1)) - (y > 7.8 ? 0.25 : y < 4.4 ? 0.12 : 0);
            return silk(SLEEVE, fold);
        }, -5, 6, rings.toArray(new double[0][]));
    }

    /** The puff, for who is drawn no gown: that one's own is round it. */
    private static void shoulder(Sculpt s) {
        s.shell((x, y, z) -> silk(VIOLET, 0.6 + 0.24 * Math.cos(Math.atan2(x, -z) * 7) + (y > 11 ? 0.12 : 0)), -5, 6, new double[]{12.35, 0, 0, 0.3, 0.6, 0.2},
                new double[]{12.1, 0, 0, 1.3, 1.7, 0.7}, new double[]{11.4, 0, 0, 1.95, 2.35, 0.9}, new double[]{9.3, 0, 0, 2.1, 2.5, 1});
        s.shell((x, y, z) -> y > 9.15 ? GOLD : lace((y - 8.4) * 1.3, Math.atan2(x, -z) * 2.387), -5, 6, new double[]{9.4, 0, 0, 2.11, 2.51, 1}, new double[]{8.4, 0, 0, 2.16, 2.56, 1});
    }

    private static void cuff(Sculpt s, boolean end) {
        s.hollow(true).shell((x, y, z) -> y > 3.55 ? GOLD : lace((y - 2.35) * 1.15, Math.atan2(x, -z) * 2.387), -5, 6,
                new double[]{3.95, 0, 0, 2.0, 2.46, 0.8}, new double[]{3.5, 0, 0, 2.04, 2.5, 0.8}, new double[]{2.35, 0, 0, end ? 2.17 : 2.35, end ? 2.63 : 2.8, 0.9});
        s.hollow(false);
    }
}
