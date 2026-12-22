package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * The ball's models: the glowing tiles of the dance floor, the dancing shoes that show the way, the eye that says "look
 * now", the chandelier and its twelve lamps, and what the three frogs sit on, play and wear.
 *
 * <p>A tile is three blocks wide at its own size and lies on the floor. Its picture (a heart, a star, a crown) stands
 * upright for whoever its front is turned to.
 */
public final class CastleBallArt {

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int PINK = 0xFF8FBE;
    private static final int ROSE = 0xF2558F;
    private static final int LEAF = 0x5DB548;
    private static final int LEAF_DARK = 0x3F8F3B;

    /** The chandelier is drawn so many times its size. */
    public static final double CHANDELIER_SCALE = 3;
    /** Its lamps, as they are lit: eight round the lower ring, the front ones first from left to right, then four above. */
    public static final int LAMPS = 12;
    /** A lamp in a model's units over a lamp in the chandelier's: a lit one hides the dark one it stands on. */
    public static final double LAMP_SCALE = 1.05;
    private static final double LOWER = 10;
    private static final double LOWER_Y = 4.6;
    private static final double UPPER = 5;
    private static final double UPPER_Y = 11.6;

    private CastleBallArt() {
    }

    static List<Art> all() {
        return List.of(tile("pink", PINK, 0xFFC4DC, ROSE, WHITE, heart(), Material.PINK_STAINED_GLASS),
                tile("blue", 0x6DB9FF, 0xBFE2FF, 0x2F7DE0, WHITE, star(5, 15, 6.6), Material.LIGHT_BLUE_STAINED_GLASS),
                tile("gold", GOLD, 0xFFEFA6, GOLD_DARK, WHITE, crownShape(), Material.GOLD_BLOCK),
                tile("white", 0xF3E9FF, WHITE, 0xD6BEF5, 0xFFB9DB, star(8, 13, 8.5), Material.WHITE_STAINED_GLASS),
                tile("grey", 0xA79DB8, 0xBDB4CC, 0x8B81A0, 0xD9D2E4, wave(), Material.GRAY_STAINED_GLASS),
                shoes("pink"), shoes("blue"), eye(), chandelier(), chain(), lamp(), lily(), panPipes(), harp(), xylophone(),
                topHat(), bow());
    }

    /**
     * Where lamp {@code n} (0 to 11) stands, in blocks from the foot of a chandelier that faces south: east, up, south.
     */
    public static double[] lamp(int n) {
        double[] m = lampAt(n);
        double k = CHANDELIER_SCALE / 16;
        return new double[]{-m[0] * k, m[1] * k, -m[2] * k};
    }

    private static double[] lampAt(int n) {
        boolean low = n < 8;
        double a = low ? Math.PI * 2 * (n + 0.5) / 8 : Math.PI * 2 * (n - 8 + 0.5) / 4 + 0.3;
        double r = low ? LOWER : UPPER;
        return new double[]{Math.cos(a) * r, low ? LOWER_Y : UPPER_Y, -Math.sin(a) * r};
    }

    // ---- shapes ---------------------------------------------------------------------------------------------------------------

    /** Fills the outline {@code poly} (x, y pairs; y is up, or away from the viewer on something that lies) in strips. */
    private static void fill(Model m, double[][] poly, int strips, double cx, double cy, boolean lying, double from, double to,
                             int swatch) {
        double lo = Double.MAX_VALUE;
        double hi = -Double.MAX_VALUE;
        for (double[] p : poly) {
            lo = Math.min(lo, p[1]);
            hi = Math.max(hi, p[1]);
        }
        for (int i = 0; i < strips; i++) {
            double a = lo + (hi - lo) * i / strips;
            double b = lo + (hi - lo) * (i + 1) / strips;
            double at = (a + b) / 2;
            List<Double> cuts = new ArrayList<>();
            for (int k = 0; k < poly.length; k++) {
                double[] p = poly[k];
                double[] q = poly[(k + 1) % poly.length];
                if (p[1] <= at != q[1] <= at) {
                    cuts.add(p[0] + (q[0] - p[0]) * (at - p[1]) / (q[1] - p[1]));
                }
            }
            cuts.sort(null);
            for (int k = 0; k + 1 < cuts.size(); k += 2) {
                double x0 = cx + cuts.get(k);
                double x1 = cx + cuts.get(k + 1);
                if (x1 - x0 < 0.12) {
                    continue;
                }
                if (lying) {
                    m.box(x0, from, cy + a, x1, to, cy + b, swatch);
                } else {
                    m.box(x0, cy + a, from, x1, cy + b, to, swatch);
                }
            }
        }
    }

    private static double[][] scaled(double[][] poly, double by) {
        double[][] out = new double[poly.length][];
        for (int i = 0; i < poly.length; i++) {
            out[i] = new double[]{poly[i][0] * by, poly[i][1] * by};
        }
        return out;
    }

    private static double[][] heart() {
        double[][] out = new double[40][];
        for (int i = 0; i < out.length; i++) {
            double t = Math.PI * 2 * i / out.length;
            out[i] = new double[]{14 * Math.pow(Math.sin(t), 3),
                    11.5 * Math.cos(t) - 4.5 * Math.cos(2 * t) - 1.8 * Math.cos(3 * t) - 0.8 * Math.cos(4 * t) + 1};
        }
        return out;
    }

    private static double[][] star(int points, double r, double in) {
        double[][] out = new double[points * 2][];
        for (int i = 0; i < out.length; i++) {
            double a = Math.PI * i / points;
            double far = i % 2 == 0 ? r : in;
            out[i] = new double[]{Math.sin(a) * far, Math.cos(a) * far};
        }
        return out;
    }

    private static double[][] crownShape() {
        return new double[][]{{-12, -10}, {12, -10}, {14.5, 9}, {7.2, 0.5}, {0, 13}, {-7.2, 0.5}, {-14.5, 9}};
    }

    /** A little wave, for a tile that is somebody else's. */
    private static double[][] wave() {
        double[][] out = new double[34][];
        for (int i = 0; i < 17; i++) {
            double x = -13 + 26.0 * i / 16;
            double y = 3.4 * Math.sin(x / 13 * Math.PI * 1.5);
            out[i] = new double[]{x, y - 2};
            out[33 - i] = new double[]{x, y + 2};
        }
        return out;
    }

    // ---- the floor --------------------------------------------------------------------------------------------------------------

    /**
     * One glowing tile: a frame, a lighter field, and its picture. The white one lies under everybody's feet, so it is flatter:
     * a coloured one laid over it hides it whole.
     */
    private static Art tile(String name, int main, int light, int dark, int picture, double[][] shape, Material plain) {
        Model m = new Model("castle_tile_" + name, main, light, dark, picture);
        m.glow(!name.equals("grey"));
        double k = name.equals("white") ? 0.2 : 1; // how far the picture stands up
        double e = 23.2;
        double f = 20.4;
        m.box(-e, 0, -e, e, 0.45, -f, 2).box(-e, 0, f, e, 0.45, e, 2).box(-e, 0, -f, -f, 0.45, f, 2)
                .box(f, 0, -f, e, 0.45, f, 2);
        m.box(-f, 0, -f, f, 0.3, f, 0);
        fill(m, star(8, 20, 16.5), 18, 0, 0, true, 0.3, 0.3 + 0.12 * k, 1); // a softer glow in the middle
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                m.block(x * 18.2, 0.3, z * 18.2, 2.2, 0.3 * k, 2.2, 3);
            }
        }
        fill(m, scaled(shape, 1.14), 17, 0, 0, true, 0.3 + 0.12 * k, 0.3 + 0.32 * k, 2);
        fill(m, shape, 17, 0, 0, true, 0.3 + 0.32 * k, 0.3 + 0.56 * k, 3);
        return m.plain(plain, 0, 0, 0, 2.9, 0.055, 2.9).done();
    }

    /** A pair of dancing shoes with their toes to the front: pink slippers with ribbons, or blue shoes with gold buckles. */
    private static Art shoes(String colour) {
        boolean pink = colour.equals("pink");
        Model m = pink ? new Model("castle_shoes_pink", PINK, 0xFFB9D6, ROSE, WHITE, 0xFFE3EF)
                : new Model("castle_shoes_blue", 0x3F8EEA, 0x7DB8FF, 0x1F5FB4, GOLD, 0xE4F1FF);
        for (int s = -1; s <= 1; s += 2) {
            double x = s * 3.2;
            m.disc(x, -4.2, 2.2, 0, 0.7, 2).block(x, 0, 0, 3.6, 0.7, 8, 2).disc(x, 3.6, 2.1, 0, 0.7, 2);
            m.disc(x, -4.4, 2.3, 0.7, 1.9, 0).disc(x, -4.1, 1.9, 1.9, 2.7, 1).block(x, 0.7, -1.4, 4.2, 2, 4.4, 0)
                    .block(x, 2.7, -2.4, 3.4, 0.5, 2.2, 1);
            m.ring(x, 2.9, 2.5, 1.6, 0.7, 3.2, 0).disc(x, 2.9, 1.7, 0.7, 1.1, 4); // the opening
            if (pink) { // a ribbon round the ankle, and a bow
                m.block(x, 3.2, 5, 2, 1.6, 0.7, 0).ring(x, 2.9, 2.6, 1.9, 4.8, 5.8, 3)
                        .block(x - 1.2, 4.5, 0.2, 1.7, 1.6, 0.7, 3).block(x + 1.2, 4.5, 0.2, 1.7, 1.6, 0.7, 3)
                        .block(x, 4.7, 0.05, 0.9, 1.2, 0.9, 2);
                m.block(x - 0.9, 3.2, -2.2, 1.3, 1, 0.8, 3).block(x + 0.9, 3.2, -2.2, 1.3, 1, 0.8, 3)
                        .block(x, 3.2, -2.3, 0.7, 0.8, 1, 2);
            } else {
                m.block(x, 3.2, -2.2, 2.8, 0.45, 1.8, 3).block(x, 3.3, -2.2, 1.4, 0.5, 0.8, 2).block(x, 3.2, 5, 2.4, 1.2, 0.8, 1);
            }
        }
        return m.plain(pink ? Material.GOLDEN_BOOTS : Material.DIAMOND_BOOTS, 0.8).done();
    }

    /** A wide open eye with lashes: look now. */
    private static Art eye() {
        Model m = new Model("castle_eye", WHITE, 0x4FA3F7, 0x1C2C55, PINK, 0x8A5BE8, 0xBFE2FF);
        double[][] almond = new double[28][];
        for (int i = 0; i < 14; i++) {
            double x = -9 + 18.0 * i / 13;
            double y = 5.4 * (1 - Math.pow(Math.abs(x) / 9, 1.8));
            almond[i] = new double[]{x, -y};
            almond[27 - i] = new double[]{x, y};
        }
        fill(m, scaled(almond, 1.16), 13, 0, 7.4, false, -0.2, 0.8, 4);
        fill(m, almond, 13, 0, 7.4, false, -0.8, -0.2, 0);
        m.wheel(0, 7.4, 3.9, -1.3, -0.8, 1).wheel(0, 7.4, 2.1, -1.7, -1.3, 2).block(-1.2, 8.3, -1.9, 1.4, 1.4, 0.4, 0)
                .block(1.3, 5.6, -1.9, 0.8, 0.8, 0.4, 5);
        for (double[] l : new double[][]{{-7.4, 9.6}, {-3.9, 12.6}, {0, 13.6}, {3.9, 12.6}, {7.4, 9.6}}) {
            m.block(l[0], l[1], 0.2, 0.9, 2.4, 0.7, 4).block(l[0] + Math.signum(l[0]) * 0.7, l[1] + 1.7, 0.2, 0.9, 1.2, 0.7, 4);
        }
        return m.plain(Material.ENDER_EYE, 0.8).done();
    }

    // ---- the chandelier ------------------------------------------------------------------------------------------------------------

    /** A gilded crown of two rings with twelve sleeping lamps and strings of glass drops, a third of its size. */
    private static Art chandelier() {
        Model m = new Model("castle_chandelier", GOLD, GOLD_DARK, GOLD_LIGHT, PINK, 0xCDEBFF, 0x978BA6, 0xB3A8C0, ROSE);
        m.ring(0, 0, LOWER + 0.5, LOWER - 0.6, 3, 4, 0).ring(0, 0, UPPER + 0.5, UPPER - 0.5, 10, 11, 0);
        m.block(0, 1.6, 0, 1.6, 14.4, 1.6, 1).ball(0, 0.4, 0, 1.9, 3.4, 4, 2).ball(0, 12.4, 0, 1.6, 2.8, 3, 2)
                .disc(0, 0, 2.6, 7, 7.8, 0).block(0, 0, 0, 0.8, 0.6, 0.8, 7);
        m.box(-LOWER, 3.1, -0.4, LOWER, 3.8, 0.4, 1).box(-0.4, 3.1, -LOWER, 0.4, 3.8, LOWER, 1)
                .box(-UPPER, 10.1, -0.35, UPPER, 10.8, 0.35, 1).box(-0.35, 10.1, -UPPER, 0.35, 10.8, UPPER, 1);
        for (int n = 0; n < LAMPS; n++) {
            double[] l = lampAt(n);
            m.block(l[0], l[1] - 0.8, l[2], 1.9, 0.8, 1.9, 2);
            m.block(l[0], l[1], l[2], 1.3, 1.3, 1.3, 5).block(l[0], l[1] + 1.3, l[2], 0.8, 0.9, 0.8, 6);
        }
        for (int i = 0; i < 8; i++) { // strings of drops from ring to ring, and a drop under each lamp
            double a = Math.PI * 2 * i / 8;
            for (int k = 1; k <= 4; k++) {
                double t = k / 5.0;
                double r = UPPER + (LOWER - UPPER) * t;
                double y = 10 - 6.4 * Math.sin(t * Math.PI / 2);
                m.block(Math.cos(a) * r, y, Math.sin(a) * r, 0.6, 0.8, 0.6, k % 2 == 0 ? 3 : 4);
            }
            double b = Math.PI * 2 * (i + 0.5) / 8;
            m.block(Math.cos(b) * LOWER, 1.5, Math.sin(b) * LOWER, 0.7, 1.4, 0.7, i % 2 == 0 ? 4 : 3);
        }
        double q = 1 / CHANDELIER_SCALE;
        double w = LOWER * 2 / 16;
        m.plain(Material.GOLD_BLOCK, 0, 0.19, 0, w, 0.2 * q, 0.3 * q).plain(Material.GOLD_BLOCK, 0, 0.19, 0, 0.3 * q, 0.2 * q, w)
                .plain(Material.GOLD_BLOCK, 0, 0.1, 0, 0.3 * q, 0.95, 0.3 * q);
        return m.done();
    }

    /** What it hangs from: gold links, two blocks of them. */
    private static Art chain() {
        Model m = new Model("castle_chain", GOLD, GOLD_DARK);
        for (int i = 0; i < 8; i++) {
            double y = i * 4;
            boolean side = i % 2 == 0;
            double w = side ? 1.1 : 0.35;
            double d = side ? 0.35 : 1.1;
            if (side) {
                m.box(-w, y, -d, -w + 0.7, y + 4.6 - (i == 7 ? 0.6 : 0), d, 0).box(w - 0.7, y, -d, w, y + 4.6
                        - (i == 7 ? 0.6 : 0), d, 0).box(-w + 0.7, y, -d, w - 0.7, y + 0.6, d, 1);
            } else {
                m.box(-w, y, -d, w, y + 4, -d + 0.7, 0).box(-w, y, d - 0.7, w, y + 4, d, 0)
                        .box(-w, y, -d + 0.7, w, y + 0.6, d - 0.7, 1);
            }
        }
        return m.plain(Material.GOLD_BLOCK, 0, 0, 0, 0.1, 2, 0.1).done();
    }

    /** A lit lamp: a warm flame in a rose of glass. */
    private static Art lamp() {
        Model m = new Model("castle_lamp", GOLD, 0xFFF4C4, 0xFFD65C, 0xFF9A3C, 0xFFB3D4, 0xFF8FBE);
        m.disc(0, 0, 3.4, 0, 0.9, 0);
        m.glow(true);
        for (int i = 0; i < 6; i++) { // petals round the flame
            double a = Math.PI * 2 / 6 * i;
            m.block(Math.cos(a) * 3.4, 0.9, Math.sin(a) * 3.4, 2.2, 1.9, 2.2, i % 2 == 0 ? 4 : 5)
                    .block(Math.cos(a) * 4, 2.8, Math.sin(a) * 4, 1.6, 0.9, 1.6, i % 2 == 0 ? 5 : 4);
        }
        m.ball(0, 0.9, 0, 3, 6.6, 5, 2).ball(0, 4.6, 0, 2.3, 5, 4, 1).block(0, 9.4, 0, 1.3, 2.2, 1.3, 1)
                .block(0, 11.6, 0, 0.7, 1, 0.7, 2).block(0, 1.2, 0, 4.6, 1.6, 4.6, 3);
        return m.plain(Material.OCHRE_FROGLIGHT, 0.55).done();
    }

    // ---- the frogs' things ------------------------------------------------------------------------------------------------------------

    /** A big water lily's leaf with its blossom, for a frog to sit on. */
    private static Art lily() {
        Model m = new Model("castle_lily", LEAF, LEAF_DARK, 0x86D26B, PINK, 0xFFC4DC, GOLD);
        double[][] leaf = new double[30][];
        for (int i = 0; i < 29; i++) { // round, with its notch at the back
            double a = Math.PI / 2 + 0.24 + (Math.PI * 2 - 0.48) * i / 28;
            leaf[i] = new double[]{Math.cos(a) * 14, Math.sin(a) * 14};
        }
        leaf[29] = new double[]{0, 3};
        fill(m, scaled(leaf, 1.07), 15, 0, 0, true, 0, 1, 1);
        fill(m, leaf, 15, 0, 0, true, 1, 1.5, 0);
        for (int i = 0; i < 7; i++) {
            double a = Math.PI / 2 + Math.PI * 2 * (i + 1) / 8;
            for (int k = 1; k <= 4; k++) {
                m.block(Math.cos(a) * k * 2.7, 1.5, Math.sin(a) * k * 2.7, 1, 0.15, 1, 2);
            }
        }
        for (int i = 0; i < 6; i++) { // the blossom beside its seat
            double a = Math.PI * 2 * i / 6;
            m.block(-10.4 + Math.cos(a) * 2, 1.5, -8 + Math.sin(a) * 2, 1.9, 1.8, 1.9, i % 2 == 0 ? 3 : 4);
        }
        m.block(-10.4, 1.5, -8, 1.8, 2.4, 1.8, 5);
        return m.plain(Material.LIME_CARPET, 0, 0, 0, 1.6, 1.2, 1.6).done();
    }

    /** Pan pipes on a stand, for the minuet. */
    private static Art panPipes() {
        Model m = new Model("castle_pipes", 0xE3B269, 0xC08A45, 0x7A4F27, ROSE, PINK, GOLD);
        m.disc(0, 0, 4, 0, 1, 2).block(0, 1, 0, 1.2, 9.6, 1.2, 2);
        for (int i = 0; i < 7; i++) {
            double x = -6.6 + i * 2.2;
            double h = 13.5 - i * 1.35;
            m.box(x - 0.95, 20 - h, -0.95, x + 0.95, 20, 0.95, i % 2 == 0 ? 0 : 1).box(x - 0.6, 20, -0.6, x + 0.6, 20.1, 0.6, 2);
        }
        m.box(-7.8, 16.4, -1.3, 7.8, 17.8, 1.3, 3).box(-7.8, 12.6, -1.25, 5.6, 13.6, 1.25, 5);
        m.block(-1.7, 15.6, -1.8, 2.6, 3, 0.6, 4).block(1.7, 15.6, -1.8, 2.6, 3, 0.6, 4).block(0, 16.2, -2, 1.3, 1.8, 0.6, 3);
        return m.plain(Material.GOAT_HORN, 1).done();
    }

    /** A gold harp, for the Danube. */
    private static Art harp() {
        Model m = new Model("castle_harp", GOLD, GOLD_DARK, GOLD_LIGHT, WHITE, ROSE, 0xBFE2FF);
        m.box(-6, 0, -2.4, 6, 1.4, 2.4, 1).box(-5, 1.4, -1.9, 5, 2.4, 1.9, 0);
        m.box(-6, 2.4, -1, -4.4, 23, 1, 0).ball(-5.2, 22.6, 0, 1.5, 2.8, 3, 2).disc(-5.2, 0, 1.7, 2.4, 3.6, 2);
        double[][] neck = {{-5, 20.4}, {-1.5, 18.6}, {2.5, 18.8}, {6, 21.4}, {8.4, 21}, {8.4, 18.8}, {4, 16.6}, {-1, 16.4},
                {-5, 18}};
        fill(m, neck, 10, 0, 0, false, -1, 1, 0);
        double[][] body = {{3, 2.2}, {5.6, 2.2}, {9, 19.4}, {6.8, 19.4}};
        fill(m, body, 13, 0, 0, false, -1.5, 1.5, 0);
        for (int i = 0; i < 7; i++) { // the strings, each to where the body is under it
            double x = -3.4 + i * 1.35;
            double low = x < 3 ? 2.4 : 2.2 + (x - 3) / 3.8 * 17.2;
            m.box(x - 0.14, low, -0.14, x + 0.14, 17.4, 0.14, i % 3 == 0 ? 4 : i % 3 == 1 ? 3 : 5);
        }
        m.wheel(-5.2, 13, 1.3, -1.5, -1, 4);
        return m.plain(Material.BOW, 1.2).done();
    }

    /** A xylophone of many colours with its two sticks, for the street song. */
    private static Art xylophone() {
        int[] bars = {0xF25C5C, 0xFF9A3C, 0xFFD84A, 0x7ED36B, 0x5BC8E8, 0x5A8BF0, 0xA678F0, 0xFF8FC8};
        Model m = new Model("castle_xylophone", bars[0], bars[1], bars[2], bars[3], bars[4], bars[5], bars[6], bars[7],
                0xB9793F, 0x8A5528, WHITE, ROSE);
        m.box(-9.6, 5, -4.6, 9.6, 6, -3.4, 8).box(-9.6, 5, 2.4, 9.6, 6, 3.6, 8);
        for (double[] l : new double[][]{{-8.4, -4}, {8.4, -4}, {-8.4, 3}, {8.4, 3}}) {
            m.block(l[0], 0, l[1], 1.2, 5, 1.2, 9);
        }
        for (int i = 0; i < 8; i++) {
            double x = -8.05 + i * 2.3;
            double d = 6.2 - i * 0.35;
            m.box(x - 1, 6, -0.5 - d, x + 1, 6.9, -0.5 + d, i).block(x, 6.9, -3.6, 0.6, 0.3, 0.6, 10);
        }
        m.box(-5.6, 7.3, -6.4, -5, 7.9, 3.4, 8).block(-5.3, 6.95, -6.9, 1.7, 1.5, 1.7, 11);
        m.box(3.4, 7.3, -5.6, 4, 7.9, 4.2, 8).block(3.7, 6.95, -6.1, 1.7, 1.5, 1.7, 11);
        Material[] plain = {Material.RED_CONCRETE, Material.YELLOW_CONCRETE, Material.LIME_CONCRETE,
                Material.LIGHT_BLUE_CONCRETE, Material.PINK_CONCRETE};
        for (int i = 0; i < plain.length; i++) {
            m.plain(plain[i], -0.46 + i * 0.23, 0.3, 0, 0.2, 0.08, 0.7 - i * 0.06);
        }
        return m.done();
    }

    private static Art topHat() {
        Model m = new Model("castle_top_hat", 0x3B2F63, 0x53438A, ROSE, GOLD);
        m.disc(0, 0, 5.2, 0, 0.9, 0).disc(0, 0, 3.4, 0.9, 7.6, 0).disc(0, 0, 3.6, 1, 2.6, 2).disc(0, 0, 3.6, 7.2, 8, 1)
                .block(0, 1.2, -3.8, 1.4, 1.2, 0.5, 3);
        return m.plain(Material.BLACK_CONCRETE, 0, 0, 0, 0.42, 0.5, 0.42).done();
    }

    private static Art bow() {
        Model m = new Model("castle_bow", PINK, ROSE, 0xFFC4DC, WHITE);
        for (int s = -1; s <= 1; s += 2) {
            m.box(s * 1.2, 1.2, -0.9, s * 3.4, 4.8, 0.9, 0).box(s * 3.4, 0.4, -1, s * 5.6, 5.6, 1, 0)
                    .box(s * 2, 2.2, -1.1, s * 4.4, 3.8, -0.9, 2).block(s * 4.5, 4.2, -1.1, 0.7, 0.7, 0.3, 3)
                    .block(s * 4.5, 1.2, -1.1, 0.7, 0.7, 0.3, 3);
        }
        m.block(0, 1.4, 0, 2.4, 3.2, 2.4, 1);
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.55, 0.28, 0.2).done();
    }
}
