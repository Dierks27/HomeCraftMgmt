package com.dierks.homecraft.pack;

import java.util.ArrayList;
import java.util.List;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble's hair: honey gold, loose down to the small of her back, two long braids before. It is a few big soft locks,
 * painted: each is one brush stroke along a bending line ({@link Lock}), round across, with its strands going along it, and
 * lies over the ones before it. The strokes are painted on thin shells round her head and down her back
 * ({@link Sculpt#shell}), one a little outside the other, so a lock runs on round her head with no seam and no step.
 *
 * <p>What is on her head ends at her neck and turns with it; the long hair and the braids are her waistband's
 * ({@link ThimbleArt}), so they lie on her when she looks round or curtseys.
 */
final class ThimbleHair {

    /** From the gaps between the locks to where the light falls. */
    private static final int[] GOLD = {0x9C6722, 0xBD842F, 0xD59C3C, 0xE7B24A, 0xF1C35F, 0xF9D47B, 0xFFE39C};
    /** The same as paint for what the game draws in the shade, warmer: a light yellow is khaki there. */
    private static final int[] PAINT = {0xC98A2E, 0xE0A03C, 0xF6B04A, 0xFFBF55, 0xFFCA64, 0xFFD67E, 0xFFE39C};
    private static final int PARTING = 0xC58D38;
    /** Her ribbons, a bow at the end of each braid and one at her collar: the blue-green of her eyes. */
    static final int RIBBON = 0x34B3AC;

    private ThimbleHair() {
    }

    static int gold(double v) {
        double at = Math.max(0, Math.min(0.999, v)) * GOLD.length;
        return GOLD[(int) at];
    }

    /** One lock: places along it (across the hair, up, how wide), how much lighter than the others it is. */
    record Lock(double[][] way, double light, int salt) {

        static Lock of(double light, int salt, double... at) {
            int n = at.length / 3;
            List<double[]> way = new ArrayList<>();
            for (int i = 0; i + 1 < n; i++) { // a soft bend through all of them
                for (int k = 0; k < 8; k++) {
                    way.add(between(at, n, i, k / 8.0));
                }
            }
            way.add(new double[]{at[3 * n - 3], at[3 * n - 2], at[3 * n - 1]});
            return new Lock(way.toArray(new double[0][]), light, salt);
        }

        private static double[] between(double[] at, int n, int i, double t) {
            double[] p = new double[3];
            for (int k = 0; k < 3; k++) {
                double a = at[3 * Math.max(0, i - 1) + k];
                double b = at[3 * i + k];
                double c = at[3 * i + 3 + k];
                double d = at[3 * Math.min(n - 1, i + 2) + k];
                p[k] = 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
            }
            return p;
        }

        /** How light it is at (x, y), 0 to 1, or -1 beside it. */
        double at(double x, double y) {
            double best = 1;
            double across = 0;
            double along = 0;
            double len = 0;
            for (int i = 0; i + 1 < way.length; i++) {
                double[] a = way[i];
                double[] b = way[i + 1];
                double dx = b[0] - a[0];
                double dy = b[1] - a[1];
                double l = Math.hypot(dx, dy);
                double t = l < 1e-9 ? 0 : Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (l * l)));
                double px = x - a[0] - dx * t;
                double py = y - a[1] - dy * t;
                double half = (a[2] + (b[2] - a[2]) * t) / 2;
                double d = Math.hypot(px, py) / Math.max(0.01, half);
                if (d < best) {
                    best = d;
                    across = Math.signum(px * dy - py * dx) * d;
                    along = len + l * t;
                }
                len += l;
            }
            if (best >= 1) {
                return -1;
            }
            double v = 0.46 + 0.27 * (1 - across * across) - 0.06 * across; // round, the light a little from one side
            v += 0.035 * Math.sin(across * 5 + salt * 1.7); // its strands
            v += 0.06 * Math.sin(along * 0.62 + 1 + salt % 3 * 0.5); // the light on its bends
            v -= best > 0.86 ? 0.2 : 0; // it lies over the next
            return v + light;
        }
    }

    /** The uppermost lock at (x, y); -1 where there is none. */
    static int paint(List<Lock> locks, double x, double y, double more) {
        return paint(locks, x, y, more, 0);
    }

    /** @param flat how much less one lock stands out from the next, 0 to 1 */
    private static int paint(List<Lock> locks, double x, double y, double more, double flat) {
        for (int i = locks.size() - 1; i >= 0; i--) {
            double v = locks.get(i).at(x, y);
            if (v >= 0) {
                return gold(v + (0.66 - v) * flat + more);
            }
        }
        return -1;
    }

    // ---- on her head -----------------------------------------------------------------------------------------------------

    /** How deep the front hair is: from its own front to the middle of her head. */
    private static final double FRONT = 4.75;

    /** To one side, from the parting to the braid: across is how far round her head from the middle of her brow. */
    private static List<Lock> before(boolean right) {
        double v = right ? 0.03 : 0;
        int s = right ? 1 : 5;
        return List.of(
                Lock.of(-0.02, s + 3, 9.4, 9.4, 1.6, 10.6, 8.2, 2.3, 10.9, 6, 2.4, 10.3, 3.6, 2.3, 8.7, 1.5, 2, 6.4, 0.1, 1.5),
                Lock.of(0.05 + v, s + 2, 6.2, 9.6, 1.6, 8.4, 8.2, 2.4, 9.2, 6.2, 2.5, 8.8, 4, 2.4, 7.7, 1.9, 2, 6.1, 0.1, 1.6),
                Lock.of(-0.10, s, 0.1, 8.1, 1.1, 1.6, 7.6, 1.3, 2.9, 6.8, 1.3, 3.85, 5.4, 1.2, 4.2, 3.7, 1.1, 4.35, 2, 1.0, 4.9, 0.3, 0.9),
                Lock.of(0.0 - v, s + 4, 1.6, 9.7, 1.6, 4.2, 8.9, 2.1, 6.2, 7.6, 2.3, 7.2, 5.7, 2.3, 7.2, 3.7, 2.1, 6.5, 1.7, 1.8, 5.7, 0, 1.5),
                Lock.of(0.08, s + 1, 0.0, 9.0, 1.3, 1.7, 8.5, 1.8, 3.4, 7.5, 2.0, 4.7, 5.9, 1.9, 5.2, 4.0, 1.8, 5.3, 2.0, 1.7, 5.5, 0.1, 1.4));
    }

    private static final List<Lock> RIGHT = before(true);
    private static final List<Lock> LEFT = before(false);

    /** Behind, from the crown down: across is how far round from the middle of her back, to her right above 0. */
    private static List<Lock> behind(boolean over) {
        List<Lock> out = new ArrayList<>();
        double[] end = {-0.5, -1.1, -1.5, -2.6, -2.9, -2.4, -1.6, -1.2, -0.4}; // longest in the middle: no line across her back
        for (int i = -2; i < 11; i++) { // the outermost two are seen from above only
            double x = (i - 4) * 2.35;
            double b = 0.42 + 0.12 * Math.sin(i * 2.4);
            if (over == (Math.floorMod(i, 2) == 1)) {
                out.add(Lock.of(over ? 0.07 : i == 4 ? 0.02 : -0.05, i + 11, x, 21, 2.6, x, 12, 2.7, x, 9.5, over ? 2.7 : 3.0, x + b, 6.5,
                        over ? 2.7 : 3.1, x - b, 3, over ? 2.6 : 3.1, x + b * 0.7, 0.6, over ? 2.5 : 2.9, x + b * 0.4, end[Math.floorMod(i, 9)], 0.7));
            }
        }
        return out;
    }

    private static final List<Lock> UNDER = behind(false);
    private static final List<Lock> OVER = behind(true);

    /** The hair combed back from the parting: down from the crown on her sides and her back. */
    private static int crown(List<Lock> locks, double x, double y, double z) {
        double cz = Math.max(-4.8, Math.min(0.9, z)); // the parting's nearest place: from there it falls
        double dx = x;
        double dz = z - cz;
        double k = Math.min(Math.abs(dx) < 1e-6 ? 99 : 5 / Math.abs(dx), dz < 1e-6 ? 99 : (5 - cz) / dz);
        double in = Math.max(0, Math.hypot(dx, dz) * (k - 1)); // how far in from her head's side, over the crown
        double px = dx * k;
        double pz = cz + dz * k;
        double round = pz > 4.8 ? px : Math.signum(x) * (5 + 5 - pz);
        if (Math.abs(x) < 0.16 && z < 1.4 && y > 8.6) {
            return PARTING;
        }
        double sheen = 0.12 * Math.exp(-Math.pow((y + in * 0.5 - 8.2) / 1.1, 2)); // the light on her crown
        double flat = Math.max(0, Math.min(1, (in - 0.6) / 1.6)); // combed smooth over the crown: she bows, and shows it
        double strands = flat * 0.035 * (Math.sin(round * 5.3) + Math.sin(round * 2.1 + 1));
        return paint(locks, round, y + in, sheen + strands, flat * 0.8);
    }

    /** All of it, with nothing to be seen between two locks; its ends are cut in. */
    private static int all(double x, double y, double z) {
        int rgb = crown(UNDER, x, y, z);
        rgb = rgb < 0 && y > -0.5 ? crown(OVER, x, y, z) : rgb;
        return rgb < 0 && y > -0.5 ? gold(0.3) : rgb;
    }

    static void head(Sculpt s) {
        double[][] cap = {{9.6, 0, 0.1, 0.1, 1.5, 0.1}, {9.25, 0, 0.1, 2.9, 3.3, 2}, {8.5, 0, 0.1, 4.35, 4.45, 2.5},
                {7.2, 0, 0.1, 4.8, 4.75, 2.5}, {3, 0, 0.1, 4.9, 4.85, 2.6}, {-3.0, 0, 0.1, 4.92, 4.87, 2.6}};
        // what is deepest, close to her face and round her neck
        s.shell((x, y, z) -> {
            double m = Math.abs(x);
            if (z > -3.3 || y > 7.3 - 0.075 * m * m) { // nothing at the corners of her face: they stand out of it, and it would be a line there
                return gold(0.2 + 0.05 * Math.sin((z + x) * 2.5));
            }
            return -1;
        }, -2, 2, new double[]{8.1, 0, 0, 4.2, 4.25, 1.5}, new double[]{0, 0, 0, 4.25, 4.3, 1.5});
        s.shell((x, y, z) -> all(x, y, z), 2, 10, cap);
        s.shell((x, y, z) -> y < 8 ? -1 : Math.abs(x) < 0.16 ? PARTING : all(x, y, z),
                -1, 1, cap[0], cap[1], cap[2], cap[3]);
        // behind again, a few locks that lie over it
        s.shell((x, y, z) -> z < 0.8 ? -1 : crown(OVER, x, y, z), 3, 9, new double[]{9.4, 0, 0.15, 3.0, 3.4, 2}, new double[]{8.6, 0, 0.15, 4.45, 4.6, 2.5},
                new double[]{7.2, 0, 0.15, 4.92, 4.88, 2.5}, new double[]{2.5, 0, 0.15, 5.02, 4.96, 2.6}, new double[]{-3.4, 0, 0.15, 5.05, 4.98, 2.6});
        // before: from the parting to both sides, past her temples, to where her braids begin
        s.shell((x, y, z) -> {
            double round = Math.abs(x) + z + FRONT;
            double sheen = 0.10 * Math.exp(-Math.pow((y - 7.9 + round * 0.12) / 0.9, 2));
            int rgb = Math.abs(x) < 0.12 && y > 7.4 ? PARTING : paint(x > 0 ? RIGHT : LEFT, round, y, sheen);
            return rgb < 0 && round > 5.6 && round < 9.5 && y > 1 ? gold(0.3) : rgb; // no sky between two locks at her temples
        }, -4, 4, new double[]{9.45, 0, 0, 3.0, 3.5, 2.2}, new double[]{8.7, 0, 0, 4.6, 4.5, 2.5}, new double[]{7.4, 0, 0, 5.1, 4.68, 2.5},
                new double[]{4, 0, 0, 5.2, 4.72, 2.6}, new double[]{-0.7, 0, 0, 5.22, FRONT, 2.6});
    }

    // ---- on her body -----------------------------------------------------------------------------------------------------

    /** Down her back: across from its middle, up from her waist. */
    private static List<Lock> back(boolean over) {
        List<Lock> out = new ArrayList<>();
        double[] end = {-0.6, -1.7, -1.2, -2.3, -1.6, -2.1, -1.0, -1.8, -0.4};
        for (int i = 0; i < 9; i++) { // each goes on where one on her head ends
            double x = (i - 4) * 2.35;
            double b = 0.42 + 0.12 * Math.sin(i * 2.4);
            if (over == (i % 2 == 1)) {
                out.add(Lock.of(over ? 0.07 : i == 4 ? 0.02 : -0.05, i + 11, x + b * 0.7, 11.5, over ? 2.5 : 2.9, x + b * 0.4, 8.6, over ? 2.5 : 2.9,
                        x * 0.88 - b, 5.4, over ? 2.4 : 2.8, x * 0.78 + b, 2.2, over ? 2.3 : 2.7, x * 0.72 - b * 0.4, end[i] + 1.3, 1.8, x * 0.7 + b * 0.5, end[i], 0.5));
            }
        }
        return out;
    }

    private static final List<Lock> BACK = back(false);
    private static final List<Lock> BACK_OVER = back(true);

    private static int down(List<Lock> locks, double x, double y, double z, double back) {
        return paint(locks, Math.signum(x) * (Math.abs(x) + Math.max(0, back - z)), y, 0);
    }

    static void body(Sculpt s) {
        s.shell((x, y, z) -> z < 2.1 ? -1 : down(BACK, x, y, z, 4.9) < 0 ? y > 0.6 ? gold(0.2) : -1 : down(BACK, x, y, z, 4.9), 3, 9,
                new double[]{11, 0, 2, 4.6, 2.68, 1.8}, new double[]{6, 0, 2, 4.66, 2.82, 1.9}, new double[]{-2.6, 0, 2, 4.7, 2.98, 1.9});
        s.shell((x, y, z) -> z < 2.4 ? -1 : down(BACK_OVER, x, y, z, 5.3), 3, 9,
                new double[]{11, 0, 2, 4.72, 2.8, 1.8}, new double[]{6, 0, 2, 4.8, 2.98, 1.9}, new double[]{-2.6, 0, 2, 4.88, 3.18, 1.9});
        for (int side = -1; side <= 1; side += 2) {
            braid(s, side);
        }
    }

    private static final int LINKS = 6; // to her belt
    private static final double LINK = 1.55;

    /** A braid's dot: {@code u} across it (-1 to 1, as one looks at its front), {@code y} down from its top. */
    static int plait(double u, double y) {
        if (y < 0.9 + 0.5 * (1 - Math.abs(u))) { // it is gathered out of her loose hair, not hung on
            return gold(0.8 - 0.2 * u * u - (Math.abs(Math.sin(u * 4.4 + 0.5)) < 0.22 ? 0.14 : 0) - (y > 0.7 + 0.5 * (1 - Math.abs(u)) ? 0.16 : 0));
        }
        double k = (y - 0.95 * (1 - Math.abs(u))) / LINK + (u > 0 ? 0.5 : 0); // both strands come down to the middle
        double in = k - Math.floor(k);
        double v = 0.22 + 0.6 * Math.pow(Math.sin(Math.PI * (0.1 + 0.88 * in)), 0.9) - 0.12 * u * u;
        v -= in < 0.09 || Math.abs(u) < 0.07 ? 0.2 : 0;
        return gold(v + (Math.floorMod((int) Math.floor(k), 2) == 0 ? 0.05 : 0));
    }

    private static void braid(Sculpt s, int side) {
        double top = 10.7;
        for (int i = 0; i < LINKS; i++) { // each link opens downwards over the next one
            double o = i / (double) LINKS;
            double r = (i == 0 ? 1.1 : i == 1 ? 1.24 : 1.36) - 0.34 * o; // out of her side hair, no thicker than that
            double x = side * (3.95 - 0.95 * o);
            double z = -3.8 + 0.4 * Math.sin(Math.min(1, o * 1.3) * Math.PI);
            double y = top - i * LINK;
            double in = i == 0 ? 0.6 : 0.8;
            s.shell((a, b, c) -> {
                double to = Math.toDegrees(Math.atan2(a - x, z - c)) / 90;
                return plait(Math.abs(to) > 1 ? to - Math.signum(to) * 2 : to, top - b);
            }, -5, 6, new double[]{y + 0.15, x, z, r * in, r * in, r * in * 0.9}, new double[]{y - LINK * 0.5, x, z, r, r, r * 0.9},
                    new double[]{y - LINK * 1.08, x, z, r * 1.02, r * 1.02, r * 0.92});
        }
        double x = side * 3.0;
        double z = -3.9;
        double y = top - LINKS * LINK;
        s.shell((a, b, c) -> b < y - 0.55 ? shade(RIBBON, 0.8) : RIBBON, -5, 6, new double[]{y + 0.1, x, z, 0.75, 0.75, 0.65}, new double[]{y - 0.1, x, z, 0.95, 0.95, 0.85},
                new double[]{y - 0.75, x, z, 0.97, 0.97, 0.87});
        s.shell((a, b, c) -> { // and what is left of it, a soft brush
            double to = Math.atan2(a - x, z - c);
            double low = y - 2.35 + 0.5 * Math.abs(Math.sin(to * 1.5 + side));
            return b < low ? -1 : gold(0.42 + 0.26 * Math.abs(Math.cos(to * 1.5 + side)) + 0.12 * (b - low) / 2 + 0.03 * Math.sin(to * 9));
        }, -5, 6, new double[]{y - 0.6, x, z, 0.7, 0.7, 0.6}, new double[]{y - 1.5, x, z, 1.05, 1.05, 0.95}, new double[]{y - 2.5, x, z, 1.1, 1.1, 1.0});
        s.card(ThimbleHair::bow, 0, 0, x, y - 0.35, z - 0.98, 3.25, 2.25);
    }

    /** One of her ribbon bows, 3 pixels wide: two loops, a knot, two short ends. */
    static int bow(double x, double y) {
        double m = Math.abs(x);
        if (m < 0.32 && Math.abs(y) < 0.4) {
            return shade(RIBBON, 1.22);
        }
        double half = 0.2 + 0.42 * Math.min(1, m / 1.1);
        if (m < 1.5 && Math.abs(y - 0.12 * m) < half * (m > 1.25 ? 0.7 : 1)) {
            return shade(RIBBON, m > 0.6 && m < 1.15 && Math.abs(y - 0.12 * m) < 0.2 ? 0.78 : y > 0.3 ? 1.16 : 1);
        }
        return y < 0 && y > -1.05 + 0.25 * m && Math.abs(m - 0.3 + 0.55 * y) < 0.26 ? shade(RIBBON, 0.9) : -1;
    }

    // ---- as it is painted, for who is drawn no more than that ------------------------------------------------------------

    /** Down her back, {@code x} from its middle to her right, {@code y} down from her shoulders; -1 beside it. */
    static int painted(double x, double y) {
        int rgb = paint(BACK_OVER, x * 1.35, 10 - y, 0);
        rgb = rgb < 0 ? paint(BACK, x * 1.35, 10 - y, 0) : rgb;
        return rgb < 0 ? -1 : shaded(rgb);
    }

    /** One of its tones as it is painted for the shade. */
    static int shaded(int rgb) {
        for (int i = 0; i < GOLD.length; i++) {
            if (GOLD[i] == rgb) {
                return PAINT[i];
            }
        }
        return rgb;
    }
}
