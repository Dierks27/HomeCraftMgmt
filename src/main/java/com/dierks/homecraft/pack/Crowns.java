package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Box;
import com.dierks.homecraft.pack.DressArt.Shape3;

import java.util.HashMap;
import java.util.Map;

/**
 * The Wardrobe's crowns and hats on a head of hair: somebody's head has room for one item, so what they wear on it is built
 * into their hair. The Wardrobe's own boxes ({@link DressArt#shape}), in its own colours; what is square there from above
 * is round here, and what looks forward is in full light.
 */
final class Crowns {

    /** The Wardrobe's units to one of the player's pixels. */
    private static final double UNIT = 1.6;

    /** The star tiara's band: the Wardrobe's blue, as deep as it takes to be seen against the sky. */
    private static final int STAR_BAND = 0x3F86E4;

    private Crowns() {
    }

    /**
     * Put a head piece on.
     *
     * @param up   how much higher than on a bare head (pixels)
     * @param back how much further back
     * @param grow how much wider than on a bare head, to go round the hair
     */
    static void on(Sculpt s, String piece, double up, double back, double grow) {
        Shape3 shape = DressArt.shape(piece);
        boolean felt = piece.startsWith("hat_");
        Map<Integer, Integer> stuffs = new HashMap<>();
        boolean tiara = piece.startsWith("tiara_") && !piece.equals("tiara_rose");
        if (tiara) { // its band goes round the hair in a bow, not in three straight bars that stand off it
            boolean star = piece.equals("tiara_star");
            int band = star ? s.plain(STAR_BAND) : s.metal(DressArt.SILVER);
            int edge = s.plain(star ? Paint.shade(STAR_BAND, 0.7) : DressArt.SILVER_DARK);
            stuffs.put(shape.swatches()[0], band);
            stuffs.put(shape.swatches()[1], edge);
            double z = -5.4 / UNIT * grow + back;
            double y = 6.6 / UNIT + 4 + up;
            for (double[] e : new double[][]{{y, y + 0.85, 0.7, band}, {y - 0.25, y + 0.15, 0.8, edge}}) {
                if (star) { // all the way round: hair is combed over the ends of the silver one, not over this
                    double behind = Math.max(z + 10.4, 5.6);
                    s.belt(e[0], e[1], e[2], 0, (int) e[3], new double[]{4.2, z + 7}, new double[]{3.0, behind - 0.9}, new double[]{1.4, behind},
                            new double[]{-1.4, behind}, new double[]{-3.0, behind - 0.9}, new double[]{-4.2, z + 7});
                }
                s.lit(true).belt(e[0], e[1], e[2], 0, (int) e[3], new double[]{-4.1, z + 1.1}, new double[]{-2.4, z + 0.35},
                        new double[]{2.4, z + 0.35}, new double[]{4.1, z + 1.1}).lit(false);
                for (int side = -1; side <= 1; side += 2) {
                    s.belt(e[0], e[1], e[2], 0, (int) e[3], new double[]{side * 4.1, z + 1.1}, new double[]{side * 4.6, z + 2.8},
                            new double[]{side * 4.6, z + 5}, new double[]{side * 4.2, z + 7});
                }
            }
        }
        for (Box b : shape.boxes()) {
            if (tiara && b.y1() < 16) {
                continue;
            }
            int rgb = shape.swatches()[b.swatch()];
            int stuff = stuffs.computeIfAbsent(rgb, c -> c == DressArt.GOLD || c == DressArt.SILVER ? s.metal(c)
                    : felt ? s.cloth(c, 60 + stuffs.size()) : s.plain(c));
            double x0 = (b.x0() - 8) / UNIT * grow;
            double x1 = (b.x1() - 8) / UNIT * grow;
            double y0 = (b.y0() - 8) / UNIT + 4 + up;
            double y1 = (b.y1() - 8) / UNIT + 4 + up;
            double z0 = (b.z0() - 8) / UNIT * grow + back;
            double z1 = (b.z1() - 8) / UNIT * grow + back;
            if (x1 - x0 > 5 && Math.abs((x1 - x0) - (z1 - z0)) < 1) {
                if (felt) {
                    s.disc(y0, y1, (x1 - x0) / 2, stuff);
                } else {
                    s.drum(y0, y1, (x1 - x0) / 2, z0, z1, stuff);
                }
                continue;
            }
            boolean before = z1 < -1.5 + back && z1 - z0 < 2;
            s.lit(before).box(x0, y0, z0, x1, y1, z1, stuff).lit(false);
        }
    }

    /**
     * A band round the head, {@code n} pieces edge to edge on an oval about (0, z): half as wide as {@code hx}, {@code hz}
     * deep; the ones before the face in full light.
     */
    static void round(Sculpt s, double y0, double y1, double z, double hx, double hz, int n, double d, int stuff) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double w = 2 * Math.tan(Math.PI / n) * Math.max(hx, hz) * 1.04;
            at(s, a, z, hx, hz);
            double x = Math.sin(a) * hx;
            double back = z - Math.cos(a) * hz;
            s.box(x - w / 2, y0, back, x + w / 2, y1, back + d, stuff);
            s.straight().lit(false);
        }
    }

    /** Turn what comes next to look outwards at {@code a} round that oval (0: before the face, then to the right). */
    static double[] at(Sculpt s, double a, double z, double hx, double hz) {
        double to = Math.atan2(Math.sin(a) / hx, Math.cos(a) / hz);
        double x = Math.sin(a) * hx;
        double back = z - Math.cos(a) * hz;
        s.lit(Math.abs(to) < Math.toRadians(31)).turned(0, -Math.toDegrees(to), 0, x, 0, back);
        return new double[]{x, back};
    }

    /**
     * The Wardrobe's top hat on a head of hair: a round brim that covers all of the square
     * head under it; the red band, the crown that is wider at its top, a light on the silk.
     *
     * @param y the brim's lower edge
     */
    static void topHat(Sculpt s, double y) {
        int silk = s.cloth(0x232531, 60);
        int trim = s.cloth(0x3A3E50, 61);
        int red = s.cloth(0xB0203A, 62);
        s.disc(y, y + 0.9, 6.5, trim); // wide enough for the corners of the head in it
        s.disc(y + 0.8, y + 2.4, 5.0, red);
        s.disc(y + 2.3, y + 4.5, 4.7, silk).disc(y + 4.4, y + 6.5, 4.85, silk);
        s.disc(y + 6.4, y + 7.3, 5.25, trim).disc(y + 7.2, y + 7.5, 4.6, silk);
        s.lit(true).block(0.5, y + 4.4, -4.85, 0.7, 3.2, 0.12, s.plain(0x5A607C)).lit(false);
    }

    /** The Wardrobe's gold crown, worn in hair: a round band, eight points with a ball on each, its red stone and blue ones. */
    static void gold(Sculpt s, double y, double z, double r) {
        int gold = s.metal(DressArt.GOLD);
        int dark = s.plain(DressArt.GOLD_DARK);
        int light = s.plain(DressArt.GOLD_LIGHT);
        int red = s.plain(0xE5233A);
        int blue = s.plain(0x3F8BE5);
        round(s, y, y + 1.7, z, r, r, 12, 0.6, gold);
        round(s, y - 0.25, y + 0.35, z, r + 0.15, r + 0.15, 12, 0.7, dark);
        for (int i = 0; i < 8; i++) {
            double[] p = at(s, Math.PI / 4 * i, z, r, r);
            double high = i % 2 == 0 ? 2.0 : 1.3;
            // a point: broad where it grows out of the band, its ball sitting on the tip
            s.box(p[0] - 1.4, y + 1.6, p[1], p[0] + 1.4, y + 1.6 + high * 0.34, p[1] + 0.6, gold);
            s.box(p[0] - 0.95, y + 1.6, p[1] + 0.02, p[0] + 0.95, y + 1.6 + high * 0.67, p[1] + 0.58, gold);
            s.box(p[0] - 0.5, y + 1.6, p[1] + 0.04, p[0] + 0.5, y + 1.7 + high, p[1] + 0.56, gold);
            s.block(p[0], y + 1.85 + high, p[1] + 0.3, 0.8, 0.8, 0.8, light);
            s.block(p[0], y + 0.85, p[1] - 0.05, i == 0 ? 1.2 : 0.8, i == 0 ? 1.2 : 0.8, 0.5, i == 0 ? red : blue);
            if (i == 0) {
                s.block(p[0] + 0.25, y + 1.15, p[1] - 0.12, 0.35, 0.35, 0.5, light);
            }
            s.straight().lit(false);
        }
    }

    /** The Wardrobe's tall princess hat: a pink cone that leans back a little, a gold band, the veil from its tip. */
    static void cone(Sculpt s, double y, double r) {
        int pink = s.cloth(0xFF8FC8, 67);
        int fold = s.cloth(0xE57DB2, 68);
        int gold = s.metal(DressArt.GOLD);
        int veil = s.cloth(0xFFEAF6, 69);
        int n = 10;
        for (int i = 0; i < n; i++) {
            double o = i / (double) n;
            double half = r * (1 - o) + 0.5 * o;
            s.drum(y + 10 * o, y + 10 * o + 10.0 / n + 0.05, half, 0.3 + 1.6 * o - half, 0.3 + 1.6 * o + half, i % 2 == 0 ? pink : fold);
        }
        round(s, y - 0.5, y + 0.7, 0.2, r + 0.35, r + 0.35, 12, 0.6, gold);
        s.lit(true).block(0, y + 0.1, -r - 0.3, 1.2, 1.2, 0.5, s.plain(0xE5233A)).lit(false);
        s.ball(0, y + 10.3, 1.9, 0.7, gold);
        for (int i = -1; i <= 1; i++) {
            s.ribbon(i * 1.5, 1.7, 0.3, veil, y + 10.2, 2.0, y + 6, 4.6 + i * i * 0.2, y + 1.5, 6.4 + i * i * 0.2, y - 4, 7.2 + i * i * 0.2);
        }
    }

    /** The Wardrobe's flower crown: a wreath of leaves with a bloom in every colour, round a head of hair. */
    static void flowers(Sculpt s, double y, double z, double hx, double hz) {
        int leaf = s.plain(0x58A42E);
        int deep = s.plain(0x3E7D22);
        int[] petals = {s.plain(0xFF8FB8), s.plain(0xFFFFFF), s.plain(0xFFD84A), s.plain(0xC08BFF)};
        int heart = s.plain(0xFF9A3C);
        round(s, y, y + 1.0, z, hx, hz, 12, 0.8, leaf);
        for (int i = 0; i < 12; i++) {
            double[] p = at(s, Math.PI / 6 * i, z, hx, hz);
            double c = y + 0.5 + (i % 2 == 0 ? 0.25 : -0.05);
            double f = p[1] - 0.1;
            int petal = petals[i * 3 % 4];
            double r = i % 2 == 0 ? 1.15 : 0.9;
            s.box(p[0] - 1.6, c - 0.6, f + 0.2, p[0] - 0.4, c + 0.3, f + 0.5, deep);
            s.block(p[0], c, f, 2 * r, r * 0.95, 0.5, petal).block(p[0], c, f, r * 0.95, 2 * r, 0.52, petal);
            s.block(p[0], c, f - 0.15, r * 0.7, r * 0.7, 0.5, petal == petals[2] ? petals[1] : heart);
            s.straight().lit(false);
        }
    }
}
