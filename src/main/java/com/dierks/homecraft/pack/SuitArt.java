package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.pack.DressArt.Box;
import com.dierks.homecraft.pack.DressArt.Shape3;
import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.Paint.Shape;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.dierks.homecraft.pack.DressArt.GOLD;
import static com.dierks.homecraft.pack.DressArt.GOLD_DARK;
import static com.dierks.homecraft.pack.DressArt.GOLD_LIGHT;
import static com.dierks.homecraft.pack.DressArt.RAINBOW;
import static com.dierks.homecraft.pack.DressArt.SILVER;
import static com.dierks.homecraft.pack.DressArt.SILVER_DARK;
import static com.dierks.homecraft.pack.DressArt.WHITE;
import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.ellipse;
import static com.dierks.homecraft.pack.Paint.line;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.rect;
import static com.dierks.homecraft.pack.Paint.round;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The gentleman's page of the Wardrobe, painted: suits with lapels, shirt fronts, bow ties, buttons, cuffs and trousers
 * (never a skirt), hats and a crown, a monocle and a moustache, shoes and capes. {@link DressArt} makes the pack's files
 * from them exactly as it does from the dresses; nothing here knows about files.
 *
 * <p><b>The sheets</b> are the armour's own, painted twice as fine as the dresses' ({@value #W} x {@value #H}: the game
 * reads a sheet by its proportions), so a bow tie has a knot and a lapel its light edge. Everything is placed in
 * <i>skin pixels</i>, halves allowed: the front of the body is 8 wide and 12 high with (0, 0) at its top left as somebody
 * sees it.
 *
 * <p><b>What the armour's shape does to a suit</b> (all of it seen in the client):
 * <ul>
 *   <li>the top row of the body and the arms lies above the shoulder, behind the chin: a bow tie hangs from row 1;</li>
 *   <li>the sleeves stand as far forward as the chest and cover its outer pixel and a half on either side while the arms
 *   hang: what matters on the chest is painted between {@value #EDGE} and 8 less that;</li>
 *   <li>a sleeve ends two rows above the hand and a trouser leg a row above the sole, so the wearer's own hands and shoes
 *   show;</li>
 *   <li>a coat's tails are painted on the back of the legs, so they swing with every step;</li>
 *   <li>black is never one black: a light edge on the lapels, a braid down the trousers, white at the neck and wrists.</li>
 * </ul>
 * Pure: no server.
 */
final class SuitArt {

    /** The size of every sheet here. */
    static final int W = 128;
    static final int H = 64;
    /** How much of the chest's side the sleeves cover. */
    static final double EDGE = 1.6;
    /** The row a sleeve ends at (its white cuff just above), and a trouser leg. */
    static final double WRIST = 9.5;
    static final double ANKLE = 10.5;

    private SuitArt() {
    }

    // ---- the sheet's sides -------------------------------------------------------------------------------------------

    /** One side of one of the model's boxes, its top left at (u, v) of the 64 x 32 layout; painted in skin pixels. */
    record Side(Tex t, int u, int v, int w, int h) {

        private interface Dot {
            void at(int x, int y, double px, double py);
        }

        private void each(Dot d) {
            for (int y = 0; y < h * 2; y++) {
                for (int x = 0; x < w * 2; x++) {
                    d.at(u * 2 + x, v * 2 + y, (x + 0.5) / 2, (y + 0.5) / 2);
                }
            }
        }

        Side fill(Shape s, int rgb) {
            each((x, y, px, py) -> {
                if (s.in(px, py)) {
                    t.set(x, y, rgb);
                }
            });
            return this;
        }

        Side box(double x0, double y0, double x1, double y1, int rgb) {
            return fill(rect(x0, y0, x1, y1), rgb);
        }

        /** What is painted already, darker or lighter. */
        Side tint(Shape s, double f) {
            each((x, y, px, py) -> {
                if (s.in(px, py) && t.solid(x, y)) {
                    t.set(x, y, shade(t.px[y * t.w + x] & 0xFFFFFF, f));
                }
            });
            return this;
        }

        Side clear(Shape s) {
            each((x, y, px, py) -> {
                if (s.in(px, py)) {
                    t.px[y * t.w + x] = 0;
                }
            });
            return this;
        }

        /** The dots of {@code s} that have {@code dx}, {@code dy} (in half pixels) outside it. */
        Side rim(Shape s, double dx, double dy, int rgb) {
            return fill((x, y) -> s.in(x, y) && !s.in(x + dx / 2, y + dy / 2), rgb);
        }

        /** Cloth: lit from above, a little darker towards the hem. */
        Side cloth(int rgb) {
            each((x, y, px, py) -> t.set(x, y, shade(rgb, 1.06 - 0.14 * py / h)));
            return this;
        }

        /** One dot, half a pixel wide. */
        Side dot(double x, double y, int rgb) {
            return fill(rect(x, y, x + 0.5, y + 0.5), rgb);
        }
    }

    private static final Shape ALL = (x, y) -> true;

    /** The three boxes of the armour's sheet that are worn here, side by side. */
    private record Coat(Tex t) {
        Side right() {
            return new Side(t, 16, 20, 4, 12); // back to front
        }

        Side front() {
            return new Side(t, 20, 20, 8, 12);
        }

        Side left() {
            return new Side(t, 28, 20, 4, 12); // front to back
        }

        Side back() {
            return new Side(t, 32, 20, 8, 12);
        }

        Side top() {
            return new Side(t, 20, 16, 8, 4); // back to front
        }

        Side hem() {
            return new Side(t, 28, 16, 8, 4);
        }

        /** An arm's sides: outer (back to front), front (outer to inner), inner (front to back), back (inner to outer). */
        Side[] arm() {
            return sides(40);
        }

        Side armTop() {
            return new Side(t, 44, 16, 4, 4);
        }

        /** A leg's sides, in the same order. */
        Side[] leg() {
            return sides(0);
        }

        Side legTop() {
            return new Side(t, 4, 16, 4, 4);
        }

        private Side[] sides(int u) {
            return new Side[]{new Side(t, u, 20, 4, 12), new Side(t, u + 4, 20, 4, 12), new Side(t, u + 8, 20, 4, 12),
                    new Side(t, u + 12, 20, 4, 12)};
        }
    }

    // ---- a jacket ------------------------------------------------------------------------------------------------------

    /** {@code s} as in a mirror down the middle of the chest. */
    private static Shape other(Shape s) {
        return (x, y) -> s.in(8 - x, y);
    }

    private static Shape both(Shape s) {
        return s.or(other(s));
    }

    /** The opening of a jacket down to its button at row {@code y}. */
    private static Shape opening(double y) {
        return poly(2.4, -1, 5.6, -1, 5.6, 0.5, 4, y, 2.4, 0.5);
    }

    /** The viewer's left lapel of a jacket that closes at row {@code y}, with a peak at row 3. */
    private static Shape peaked(double y) {
        return poly(1.5, -1, 1.5, 2.2, 1, 2.6, 1.4, 3.6, 3.4, y + 0.4, 4, y + 0.4, 4, y, 2.4, 0.5, 2.4, -1);
    }

    /** The same without a notch: a round shawl collar, {@code w} wide. */
    private static Shape shawl(double y, double w) {
        return (x, yy) -> {
            double inner = yy <= 0.5 ? 2.4 : 2.4 + 1.6 * (yy - 0.5) / (y - 0.5);
            double k = Math.max(0, Math.min(1, (yy - 0.2) / (y + 0.6)));
            double wide = w * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(k * 2 - 0.75) / 1.3, 2.4)));
            return yy < y + 0.6 && x >= inner - wide && x < Math.max(inner, yy > y ? 4 : 0);
        };
    }

    /** The cloth of a coat or jacket: the body all round, the sleeves down to their white cuffs. */
    private static void cloth(Coat c, int rgb, int cuff, int link) {
        for (Side s : new Side[]{c.right(), c.front(), c.left(), c.back(), c.top(), c.hem()}) {
            s.cloth(rgb);
        }
        c.hem().tint(ALL, 0.7);
        c.right().tint(rect(0, 0, 0.5, 12), 0.84).tint(rect(3.5, 0, 4, 12), 0.92);
        c.left().tint(rect(3.5, 0, 4, 12), 0.84).tint(rect(0, 0, 0.5, 12), 0.92);
        c.back().tint(rect(0, 0, 0.5, 12), 0.88).tint(rect(7.5, 0, 8, 12), 0.88);
        c.armTop().cloth(shade(rgb, 1.05));
        Side[] arm = c.arm();
        for (int i = 0; i < 4; i++) {
            arm[i].cloth(rgb);
            arm[i].clear(rect(0, WRIST, 4, 12));
            if (cuff >= 0) {
                arm[i].box(0, 8.5, 4, WRIST, cuff).box(0, 9, 4, WRIST, shade(cuff, 0.9));
            }
        }
        arm[1].tint(rect(1, 0, 2, 8.5), 1.04); // a lit fold down the front of the sleeve, a dark seam at its back
        arm[2].tint(ALL, 0.86);
        arm[3].tint(rect(2.5, 0, 3, 8.5), 0.84);
        if (link >= 0) {
            arm[0].dot(2.5, 8.5, link);
        }
    }

    /** The back of a jacket: a seam down the middle, a vent at its foot, the collar. */
    private static void back(Coat c, int rgb, int collar, double vent) {
        Side b = c.back();
        b.tint(rect(3.5, 1.5, 4, 12), 0.8).tint(rect(4, 1.5, 4.5, 12), 1.05);
        b.box(2, 0, 6, 1.5, collar);
        b.fill(rect(2, 1, 6, 1.5), shade(collar, 1.25));
        if (vent > 0) {
            b.box(3.5, vent, 4.5, 12, shade(rgb, 0.55));
        }
    }

    /** A white shirt front in the opening, with its pleats. */
    private static void shirt(Side f, Shape opening, int white) {
        f.fill(opening, white);
        f.fill(opening.and(rect(3, 2.5, 3.5, 12).or(rect(4.5, 2.5, 5, 12))), shade(white, 0.88));
    }

    /** A pair of lapels with a light edge, which is what makes a dark suit read from across a room. */
    private static void lapels(Side f, Shape left, int rgb, int edge) {
        f.fill(both(left), rgb);
        f.rim(left, -1, 0, edge).rim(other(left), 1, 0, edge);
        f.fill(both((x, y) -> left.in(x, y) && !left.in(x, y + 0.5) && !left.in(x - 0.5, y)), edge);
    }

    /** A bow tie: two ends and a lighter knot, below the chin. */
    private static void bow(Side f, int rgb, int knot) {
        f.fill(poly(2.5, 1, 3.5, 1.5, 4.5, 1.5, 5.5, 1, 5.5, 3, 4.5, 2.5, 3.5, 2.5, 2.5, 3), rgb);
        f.box(3.5, 1.5, 4.5, 2.5, knot);
        f.box(2.5, 1, 3, 1.5, shade(rgb, 1.25)).box(5, 1, 5.5, 1.5, shade(rgb, 1.25));
    }

    /** A pocket's flap on either side, and a breast pocket's folded handkerchief on the viewer's right. */
    private static void pockets(Side f, int line, int square) {
        f.box(1.5, 8.5, 3, 9, line).box(5, 8.5, 6.5, 9, line);
        if (square >= 0) {
            f.box(6, 5.5, 7, 6, square).dot(6, 5, square);
        }
    }

    /** Two studs down the middle of a shirt front, as wide as the knot over them. */
    private static void studs(Side f, int rgb) {
        f.box(3.5, 3.5, 4.5, 4, rgb).box(3.5, 5, 4.5, 5.5, rgb);
    }

    /**
     * A coat worn open, its front cut away from the waist in a curve: narrow lapels down either edge, and between them a
     * waistcoat with a straight foot, open a dot in the middle, and the shirt over it. Below that the trousers show.
     */
    private static void open(Coat c, int lapel, int bright, int calm, int vest, int seam) {
        Side f = c.front();
        Shape open = (x, y) -> Math.abs(x - 4) < 1.75 + Math.pow(Math.max(0, y - 7.9) / 4.2, 1.6) * 2.6;
        Shape waistcoat = open.and(rect(0, 0, 8, 9.5).minus(rect(3.5, 9, 4.5, 9.5)));
        cutaway(c, open.minus(waistcoat));
        f.fill(waistcoat, vest);
        f.fill(waistcoat.and((x, y) -> !open.in(x - 0.5, y) || !open.in(x + 0.5, y)), seam); // in the coat's shadow
        Shape v = poly(2, -1, 6, -1, 6, 0.6, 4, 4.7, 2, 0.6).and(open);
        f.fill(poly(1.4, -1, 6.6, -1, 6.6, 0.8, 4, 5.7, 1.4, 0.8).and(open), seam); // the waistcoat's own edge
        f.fill(v, 0xFFFFFF);
        Shape left = poly(1, -1, 2.4, -1, 2.4, 7.2, 1.9, 7.2, 1.4, 4.4, 0.6, 3.4, 1, 2.6);
        f.fill(both(left), lapel);
        f.rim(left, 1, 0, bright).rim(other(left), -1, 0, bright);
        f.fill((x, y) -> y > 7 && !open.in(x, y) && open.in(x, y + 0.5), calm);
        f.fill((x, y) -> y > 7 && !open.in(x, y) && (open.in(x + 0.5, y) || open.in(x - 0.5, y)), calm);
    }

    /** The front's closed edge from the button down, opening a little at the foot over the trousers. */
    private static void front(Side f, double from, int rgb, int trousers) {
        f.box(3.5, from, 4, 12, shade(rgb, 0.72)).box(4, from, 4.5, 12, shade(rgb, 1.1));
        f.fill(poly(4, 9, 5, 12.1, 3, 12.1), trousers);
    }

    /** A suit's chest: the jacket (or coat, or waistcoat) and its sleeves. */
    static Tex jacket(Piece piece) {
        Tex t = new Tex(W, H);
        Coat c = new Coat(t);
        Side f = c.front();
        int rgb = piece.colour();
        int legs = piece.accent();
        switch (piece.id()) {
            case "suit_dinner" -> {
                cloth(c, rgb, 0xFFFFFF, 0x2A2C36);
                back(c, rgb, shade(rgb, 0.96), 9);
                front(f, 7, rgb, legs);
                shirt(f, opening(7), 0xFAFCFF);
                Shape collar = shawl(7, 1.6);
                f.fill(both(collar), 0xFFFFFF); // satin, a clear step whiter than the cloth
                f.rim(collar, -1, 0, 0xBDB195).rim(other(collar), 1, 0, 0xBDB195);
                f.fill(opening(7).and((x, y) -> !opening(7).in(x - 0.5, y) || !opening(7).in(x + 0.5, y)), 0xC3C8D8);
                pockets(f, 0xB9AE95, -1);
                bow(f, 0x0E0E14, 0x4A4E60);
                studs(f, 0x1C1D26);
                f.box(3.5, 7.5, 4.5, 8.5, 0x20222B).dot(3.5, 7.5, 0x5A6078);
                f.box(5, 2.5, 6, 4.5, 0xFFD23A).box(4.5, 3, 6.5, 4, 0xFFD23A).box(5, 3, 6, 4, 0x7A4312); // a sunflower: round, its heart dark
                f.dot(5, 2.5, 0xFFE98A).dot(4.5, 3, 0xFFE98A).dot(5.5, 4.5, 0x4E9A3A).dot(5.5, 5, 0x4E9A3A);
            }
            case "suit_midnight" -> {
                cloth(c, rgb, 0xFFFFFF, SILVER);
                back(c, rgb, 0x0F1736, 0);
                c.back().box(2.5, 8.5, 3, 9, SILVER).box(5, 8.5, 5.5, 9, SILVER);
                open(c, 0x0F1736, 0x5570C8, 0x3E55A0, 0xF4F6FC, 0xC3CCE2);
                bow(f, 0x8FD3FF, 0xEAF8FF); // ice blue: a white one is not seen on a white shirt
                f.box(2.5, 3, 3.5, 3.5, 0xA9B8DA).box(4.5, 3, 5.5, 3.5, 0xA9B8DA).box(3.5, 2.5, 4.5, 3, 0xA9B8DA);
                for (double y : new double[]{6.5, 7.5, 8.5}) {
                    f.box(3.5, y - 0.5, 4.5, y, SILVER_DARK);
                }
                f.dot(1.5, 7.5, SILVER).dot(6, 7.5, SILVER);
                f.box(5.5, 3, 6, 4.5, 0xBFE9FF).box(5, 3.5, 6.5, 4, 0xBFE9FF).dot(5.5, 3.5, 0xFFFFFF); // a snowflake
            }
            case "suit_prince" -> prince(c, rgb, legs);
            case "suit_velvet" -> {
                cloth(c, rgb, WHITE, GOLD);
                for (Side s : new Side[]{c.right(), f, c.left(), c.back(), c.arm()[0], c.arm()[1], c.arm()[3]}) {
                    s.each((x, y, px, py) -> { // the velvet's nap
                        int n = speck(x, y, 31) % 9;
                        if (t.solid(x, y) && (n < 2) && !(s.u() >= 40 && py > 8.4)) {
                            t.set(x, y, shade(t.px[y * W + x] & 0xFFFFFF, n == 0 ? 1.12 : 0.86));
                        }
                    });
                }
                back(c, rgb, 0x16131A, 9);
                front(f, 7, rgb, legs);
                shirt(f, opening(7), WHITE);
                Shape collar = shawl(7, 1.5);
                f.fill(both(collar), 0x16131A);
                f.rim(collar, -1, 0, 0x6A6078).rim(other(collar), 1, 0, 0x6A6078);
                bow(f, 0x0E0E14, 0x4A4E60);
                studs(f, GOLD);
                for (double y : new double[]{8, 9.5}) { // two frogs
                    f.box(2, y, 6, y + 0.5, 0x16131A).dot(2, y - 0.5, 0x16131A).dot(5.5, y - 0.5, 0x16131A);
                    f.box(3.5, y, 4.5, y + 0.5, GOLD);
                }
                f.box(5.5, 5.5, 6.5, 6, GOLD).dot(6, 5, GOLD);
                for (Side s : c.arm()) { // quilted cuffs
                    s.box(0, 6.5, 4, 8.5, 0x16131A);
                    s.fill((x, y) -> y >= 6.5 && y < 8.5 && (Math.floor(x * 2) + Math.floor(y * 2)) % 3 == 0, 0x2E2937);
                }
            }
            case "suit_rose" -> {
                cloth(c, rgb, 0xFFFFFF, 0xF2447F);
                back(c, rgb, 0x8C93A6, 0);
                c.back().box(2.5, 8.5, 3, 9, 0xFF8FC8).box(5, 8.5, 5.5, 9, 0xFF8FC8);
                open(c, 0x8C93A6, 0xD3D8E4, 0x7C8296, 0xFF8FC8, 0xE070A8);
                bow(f, 0xE02E6C, 0xFF9CC2);
                for (double y : new double[]{6, 7, 8}) { // buttons as one knows them
                    f.box(3.5, y, 4.5, y + 0.5, 0xC2407E);
                }
                c.arm()[0].box(0, 8, 4, 8.5, 0xFF8FC8);
                c.arm()[1].box(0, 8, 4, 8.5, 0xFF8FC8);
                c.arm()[2].box(0, 8, 4, 8.5, 0xFF8FC8);
                c.arm()[3].box(0, 8, 4, 8.5, 0xFF8FC8);
            }
            case "suit_rainbow" -> waistcoat(c, legs);
            case "suit_starlight" -> {
                cloth(c, rgb, WHITE, GOLD);
                back(c, rgb, 0x24123F, 9);
                front(f, 7, rgb, legs);
                shirt(f, opening(7), WHITE);
                lapels(f, peaked(7), 0x24123F, 0x9B6BD6);
                bow(f, GOLD, GOLD_DARK);
                studs(f, GOLD);
                f.box(3.5, 7.5, 4.5, 8.5, GOLD).dot(3.5, 7.5, GOLD_LIGHT);
                star(f, 1.5, 8.5);
                star(f, 5, 9.5);
                star(c.back(), 2, 3);
                star(c.back(), 5, 5.5);
                star(c.back(), 1.5, 8);
                star(c.back(), 5.5, 9.5);
                for (double[] at : new double[][]{{2, 7}, {2.5, 11}, {5.5, 8}, {6, 6}, {1.5, 6}}) {
                    f.dot(at[0], at[1], GOLD_LIGHT);
                }
                for (double[] at : new double[][]{{4, 2.5}, {6, 3.5}, {2.5, 6}, {6.5, 7.5}, {3, 10}, {4.5, 8.5}, {1, 5}}) {
                    c.back().dot(at[0], at[1], GOLD_LIGHT);
                }
                star(c.arm()[0], 1, 4);
                star(c.arm()[1], 1, 6);
                star(c.arm()[3], 1.5, 5);
                for (double[] at : new double[][]{{0.5, 1.5}, {2.5, 2.5}, {2.5, 6.5}, {0.5, 7}}) {
                    c.arm()[0].dot(at[0], at[1], GOLD_LIGHT);
                    c.arm()[1].dot(3 - at[0], at[1], GOLD_LIGHT);
                    c.arm()[3].dot(at[0], at[1] + 0.5, GOLD_LIGHT);
                }
                for (Side s : new Side[]{c.right(), c.left()}) {
                    star(s, 1, 6);
                    s.dot(2.5, 9, GOLD_LIGHT).dot(1, 10.5, GOLD_LIGHT);
                }
            }
            default -> { // the classic black tuxedo
                cloth(c, rgb, WHITE, SILVER);
                back(c, rgb, 0x343848, 9);
                front(f, 7, rgb, legs);
                shirt(f, opening(7), WHITE);
                lapels(f, peaked(7), 0x343848, 0x646A84);
                pockets(f, 0x0C0D12, 0xFDFDFF);
                f.box(1.5, 8, 3, 8.5, 0x343848).box(5, 8, 6.5, 8.5, 0x343848);
                bow(f, 0x0E0E14, 0x4A4E60);
                studs(f, 0x1C1D26);
                f.box(3.5, 7.5, 4.5, 8.5, 0x4A4E60).dot(3.5, 7.5, 0x9298B0);
                f.box(5.5, 3, 6.5, 4, 0xD0213A).dot(5.5, 3, 0xFF6B7D).dot(5.5, 4, 0x3E8E3A); // a red rose
            }
        }
        return t;
    }

    /** Clear a coat's front below its cut, and the same on the front of its two sides, so the trousers show there. */
    private static void cutaway(Coat c, Shape cut) {
        c.front().clear(cut);
        c.right().clear(poly(4.1, 9.8, 4.1, 12.1, 2, 12.1));
        c.left().clear(poly(-0.1, 9.8, -0.1, 12.1, 2, 12.1));
        c.hem().clear(rect(0, 0, 8, 4));
    }

    /** A plus-shaped star, a pixel and a half across, its top left at (x, y). */
    private static void star(Side s, double x, double y) {
        s.box(x + 0.5, y, x + 1, y + 1.5, GOLD).box(x, y + 0.5, x + 1.5, y + 1, GOLD).dot(x + 0.5, y + 0.5, GOLD_LIGHT);
    }

    /** The Prince's Coat: a closed blue tunic, gold collar, frogs and epaulettes, a crimson sash and a white belt. */
    private static void prince(Coat c, int rgb, int breeches) {
        cloth(c, rgb, 0xFFFFFF, -1);
        Side f = c.front();
        Side b = c.back();
        b.tint(rect(3.5, 2, 4, 9), 0.8);
        for (Side s : new Side[]{c.right(), f, c.left(), b}) { // a standing collar all round
            s.box(0, 0, 8, 1.5, s.w() == 4 ? shade(rgb, 1.06) : GOLD);
        }
        f.box(0, 0, 1.5, 1.5, shade(rgb, 1.06)).box(6.5, 0, 8, 1.5, shade(rgb, 1.06));
        b.box(0, 0, 1.5, 1.5, shade(rgb, 1.06)).box(6.5, 0, 8, 1.5, shade(rgb, 1.06));
        f.box(1.5, 1, 6.5, 1.5, GOLD_DARK).box(3.5, 0, 4.5, 1.5, 0xFDFDFF);
        b.box(1.5, 1, 6.5, 1.5, GOLD_DARK);
        for (double y : new double[]{2.5, 4, 5.5, 7}) { // the frogs
            double to = y < 5 ? 4.5 : 6; // the star has the other side to itself
            f.box(2, y, to, y + 0.5, GOLD);
            f.dot(2, y, GOLD_LIGHT).dot(to - 0.5, y, GOLD_LIGHT).box(3.5, y, 4.5, y + 0.5, GOLD_LIGHT);
        }
        for (Side s : new Side[]{c.right(), f, c.left(), b}) { // the belt, and the skirts of the coat under it
            s.box(0, 9, 8, 10, 0xF3F1EA).box(0, 9.5, 8, 10, 0xD5D2C6);
            s.box(0, 11.5, 8, 12, GOLD);
        }
        f.box(3, 8.5, 5, 10.5, GOLD).box(3.5, 9, 4.5, 10, GOLD_DARK);
        f.fill(poly(4, 10.5, 4.8, 12.1, 3.2, 12.1), breeches);
        // the sash: from the wearer's right shoulder to the left hip, and up the back
        sash(f, line(1.2, 0.5, 7.6, 9, 1.7));
        sash(b, line(0.4, 9, 6.8, 0.5, 1.7));
        c.left().box(0, 8, 4, 9.5, 0xD0213A).box(0, 9, 4, 9.5, 0xA3162E);
        f.box(6, 8, 7.5, 9.5, GOLD).dot(6.5, 8.5, 0xD0213A); // its rosette
        // a star on the breast
        f.box(5.5, 2.5, 6, 4, GOLD_LIGHT).box(5, 3, 6.5, 3.5, GOLD_LIGHT).dot(5.5, 3, 0xD0213A);
        // epaulettes: a gold board with a fringe, all round the shoulder
        c.armTop().cloth(GOLD).fill(rect(0.5, 0.5, 3.5, 3.5), 0xFFD95A).tint(rect(0, 1.5, 4, 2), 0.9);
        Side[] arm = c.arm();
        for (int i = 0; i < 4; i++) {
            Side s = arm[i];
            s.box(0, 0, 4, 1.5, GOLD).box(0, 1, 4, 1.5, GOLD_LIGHT);
            s.fill((x, y) -> y >= 1.5 && y < 3 && Math.floor(x * 2) % 2 == 0, GOLD);
            s.fill((x, y) -> y >= 1.5 && y < 2.5 && Math.floor(x * 2) % 2 == 1, GOLD_DARK);
            s.box(0, 7, 4, 8.5, GOLD).box(0, 7, 4, 7.5, GOLD_DARK).box(0, 7.5, 4, 8, 0xFFD95A);
        }
    }

    private static void sash(Side s, Shape band) {
        s.fill(band, 0xD0213A);
        s.rim(band, 0, 1, 0xA3162E).rim(band, 0, -1, 0xF0586B);
    }

    /** The Rainbow Waistcoat: a white shirt with its sleeves rolled up, six bands as on her skirt, a watch chain. */
    private static void waistcoat(Coat c, int navy) {
        int white = 0xFDFBF7;
        for (Side s : new Side[]{c.top(), c.right(), c.front(), c.left()}) {
            s.cloth(white);
        }
        c.hem().cloth(shade(navy, 0.8));
        Shape body = rect(0, 0, 8, 12);
        double[] band = {0, 3, 5, 6.5, 8.5, 10, 12}; // the red one longer: the chin hides its top
        for (Side s : new Side[]{c.right(), c.front(), c.left()}) {
            for (int i = 0; i < 6; i++) {
                s.fill(body.and(rect(0, band[i], 8, band[i + 1])), RAINBOW[i]);
                s.fill(body.and(rect(0, band[i + 1] - 0.5, 8, band[i + 1])), shade(RAINBOW[i], 0.93));
            }
        }
        Side f = c.front();
        Shape v = poly(2.2, -1, 5.8, -1, 5.8, 0.4, 4, 5.4, 2.2, 0.4);
        Shape edge = poly(1.7, -1, 6.3, -1, 6.3, 0.4, 4, 6.4, 1.7, 0.4).minus(v);
        shirt(f, v, white);
        f.fill(edge, navy);
        f.box(3.5, 6, 4, 11, navy);
        f.box(0, 0, 0.5, 5, navy).box(7.5, 0, 8, 5, navy);
        f.fill(poly(4, 10.4, 5.1, 12.1, 2.9, 12.1), navy);
        for (double y : new double[]{6.5, 8, 9.5}) {
            f.dot(4, y, GOLD);
        }
        f.box(5.5, 7.5, 6.5, 8, navy).box(1.5, 7.5, 2.5, 8, navy);
        // the watch chain: a bow of gold from the button to the pocket, the watch's rim looking out of it
        for (double[] at : new double[][]{{4.5, 8}, {4.5, 8.5}, {5, 9}, {5.5, 9}, {6, 8.5}, {6, 8}}) {
            f.dot(at[0], at[1], GOLD);
        }
        f.box(5.5, 7, 6.5, 7.5, GOLD_LIGHT);
        bow(f, navy, GOLD);
        // the back: navy satin with a half belt
        Side b = c.back().cloth(navy);
        b.box(2, 0, 6, 1, white).tint(rect(3.5, 1, 4, 12), 0.8);
        b.box(1.5, 8, 6.5, 8.5, shade(navy, 1.3)).box(3, 7.5, 5, 9, SILVER).box(3.5, 8, 4.5, 8.5, navy);
        // the shirt's sleeves, rolled above the elbow's middle: his own forearms show
        Side[] arm = c.arm();
        c.armTop().cloth(white);
        for (Side s : arm) {
            s.cloth(white);
            s.box(0, 5, 4, 6.5, 0xEDEDF4).box(0, 5, 4, 5.5, 0xC4C6D6).box(0, 6, 4, 6.5, 0xD2D4E0);
            s.clear(rect(0, 6.5, 4, 12));
        }
        arm[1].tint(rect(1, 0, 1.5, 5), 0.93);
        arm[0].tint(rect(1.5, 1, 2, 5), 0.93).tint(rect(3, 2, 3.5, 5), 0.95);
        arm[2].tint(ALL, 0.92);
        arm[3].tint(rect(2, 1, 2.5, 5), 0.92);
    }

    // ---- trousers --------------------------------------------------------------------------------------------------------

    /** A suit's legs: trousers with a crease and a braid, and a coat's tails behind them. */
    static Tex trousers(Piece piece) {
        Tex t = new Tex(W, H);
        Coat c = new Coat(t);
        int rgb = piece.accent();
        Side[] leg = c.leg();
        c.legTop().cloth(rgb);
        for (Side s : leg) {
            s.cloth(rgb);
        }
        leg[2].tint(ALL, 0.82);
        leg[3].tint(ALL, 0.92);
        double lit = lum(rgb) < 60 ? 1.07 : 1.05;
        leg[1].tint(rect(1.5, 0, 2, 12), lit).tint(rect(2, 0, 2.5, 12), 0.86).tint(rect(3.5, 0, 4, 12), 0.8);
        leg[3].tint(rect(2, 0, 2.5, 12), 0.84);
        for (Side s : new Side[]{c.right(), c.front(), c.left(), c.back()}) { // the hips, under the coat
            s.cloth(rgb).clear(rect(0, 0, 8, 7));
        }
        c.front().tint(rect(3.5, 7, 4, 12), 0.75);
        int braid = switch (piece.id()) {
            case "suit_midnight" -> 0x5570C8;
            case "suit_prince", "suit_starlight" -> GOLD;
            case "suit_rose", "suit_rainbow" -> -1;
            default -> 0x4A4E60;
        };
        if (piece.id().equals("suit_rose")) { // pinstripes
            for (Side s : leg) {
                s.fill((x, y) -> Math.floor(x * 2) % 3 == 0, 0x747A92);
            }
            c.front().fill((x, y) -> y >= 7 && Math.floor(x * 2) % 3 == 0, 0x747A92);
        }
        if (braid >= 0) {
            boolean two = piece.id().equals("suit_midnight");
            leg[0].box(1, 0, two ? 1.5 : 2.5, 12, braid);
            if (two) {
                leg[0].box(2, 0, 2.5, 12, braid);
            }
        }
        for (Side s : leg) {
            s.clear(rect(0, ANKLE, 4, 12));
            s.tint(rect(0, ANKLE - 0.5, 4, ANKLE), 0.8);
        }
        switch (piece.id()) { // what hangs behind: a tailcoat's two tails, a tunic's skirts
            case "suit_midnight" -> { // the trousers behind them a good deal darker, or one sees two blue lines and no tails
                leg[3].tint(ALL, 0.6);
                tails(leg, shade(piece.colour(), 1.12), 0x5570C8, 9, 1.0);
            }
            case "suit_rose" -> tails(leg, piece.colour(), 0xFF8FC8, 6.5, 1.2);
            case "suit_prince" -> {
                Shape skirt = rect(0, 0, 4, 3);
                for (Side s : new Side[]{leg[0], leg[3]}) {
                    s.each((x, y, px, py) -> {
                        if (skirt.in(px, py)) {
                            t.set(x, y, shade(piece.colour(), 0.96 - 0.03 * py));
                        }
                    });
                    s.box(0, 2.5, 4, 3, GOLD);
                }
            }
            default -> {
            }
        }
        return t;
    }

    private static double lum(int rgb) {
        return 0.3 * (rgb >> 16 & 255) + 0.59 * (rgb >> 8 & 255) + 0.11 * (rgb & 255);
    }

    /** One of a coat's two tails on the back of each leg: {@code rows} long, its outer edge drawn in as it falls. */
    private static void tails(Side[] leg, int cloth, int edge, double rows, double in) {
        Shape tail = poly(-1, -1, 4.1, -1, 3.9, 0, 3.6 - in, rows, -1, rows);
        Side back = leg[3];
        back.each((x, y, px, py) -> {
            if (tail.in(px, py)) {
                back.t().set(x, y, shade(cloth, 0.97 - 0.02 * py));
            }
        });
        back.fill((x, y) -> tail.in(x, y) && (!tail.in(x + 0.5, y) || !tail.in(x, y + 0.5)) && x < 4, edge);
        back.fill(rect(0, 0, 0.5, rows).and(tail), shade(cloth, 0.7));
    }

    // ---- shoes -----------------------------------------------------------------------------------------------------------

    /** A pair of gentleman's shoes on the feet's layer, their soles dark, their toes shining. */
    static Tex shoes(Piece piece) {
        Tex t = new Tex(W, H);
        Coat c = new Coat(t);
        Side[] leg = c.leg();
        Side under = new Side(t, 8, 16, 4, 4);
        int rgb = piece.colour();
        int black = 0x15151C;
        int sole = 0x3A3036;
        double from = piece.id().equals("shoes_riding") ? 5 : 9;
        for (Side s : leg) {
            s.box(0, from, 4, 11.5, rgb).box(0, 11.5, 4, 12, sole);
        }
        under.box(0, 0, 4, 4, sole);
        switch (piece.id()) {
            case "shoes_spats" -> {
                for (Side s : leg) {
                    s.box(0, 8.5, 4, 12, black).box(0, 11.5, 4, 12, sole);
                    s.box(0, 8.5, 4, 10.5, rgb);
                    s.box(0, 8.5, 4, 9, 0xD5D0C4);
                }
                leg[1].box(0.5, 10.5, 3.5, 11, rgb); // down over the instep
                leg[1].box(1, 11, 2, 11.5, 0xA9AEC2).tint(rect(0, 8.5, 0.5, 10.5).or(rect(3.5, 8.5, 4, 10.5)), 0.9);
                leg[0].box(0, 10.5, 4, 11, rgb).dot(2.5, 9.5, 0x3E4254).dot(2.5, 10.5, 0x3E4254); // two buttons
                leg[2].box(0, 10.5, 4, 11, rgb);
                leg[3].box(0, 10.5, 4, 11, rgb);
                leg[3].tint(rect(0, 8.5, 4, 11), 0.9);
            }
            case "shoes_riding" -> {
                for (Side s : leg) {
                    s.box(0, 5, 4, 5.5, 0xFFD95A).box(0, 5.5, 4, 6, GOLD);
                    s.tint(rect(0, 9.5, 4, 10), 0.6);
                    s.box(0, 10, 4, 10.5, 0x2E2B34);
                }
                leg[1].box(1, 6, 1.5, 9.5, 0x5C5866).box(1.5, 6, 2, 8.5, 0x36333E);
                leg[0].box(2.5, 6, 3, 9, 0x4A4652);
                leg[1].box(0.5, 10.5, 1.5, 11, 0x8A8694);
                leg[3].box(1.5, 10.5, 2.5, 11, GOLD); // a spur
            }
            case "shoes_brogue" -> {
                int cap = 0x6A3716;
                for (Side s : leg) {
                    s.box(0, 9, 4, 9.5, shade(rgb, 0.85));
                }
                leg[1].box(0, 10.5, 4, 11.5, cap);
                leg[1].fill((x, y) -> y >= 10 && y < 10.5 && Math.floor(x * 2) % 2 == 0, piece.accent());
                leg[1].box(1.5, 9, 2.5, 9.5, 0xF3E3B0);
                leg[1].box(0.5, 11, 1.5, 11.5, shade(cap, 1.35));
                for (Side s : new Side[]{leg[0], leg[2]}) {
                    s.fill((x, y) -> y >= 10.5 && y < 11 && Math.floor(x * 2) % 2 == 0, piece.accent());
                }
                leg[3].box(0.5, 10, 3.5, 11.5, cap);
                for (Side s : leg) {
                    s.box(0, 11.5, 4, 12, 0x2E1B10);
                }
                under.box(0, 0, 4, 4, 0x2E1B10);
            }
            default -> { // patent leather
                for (Side s : leg) {
                    s.box(0, 9, 4, 9.5, 0x30323E);
                }
                leg[1].box(1, 10.5, 2, 11, 0xFFFFFF).box(0.5, 10, 3, 10.5, 0x2A2C38); // one glint on a round toe
                leg[0].box(1, 10.5, 3.5, 11, 0x5A6078);
                leg[3].tint(rect(0, 9.5, 4, 11.5), 0.7).box(1, 10, 3, 10.5, 0x3E4254);
            }
        }
        // a dark line between the two, so that they are a pair of shoes and not one box: the two boxes overlap by a pixel and
        // a half in front, each showing the other's edge, so the line is on the inner pixel's outer half, its edge soft
        double top = piece.id().equals("shoes_spats") ? 8.5 : from;
        double dark = lum(rgb) < 60 ? 0.2 : 0.45;
        leg[1].tint(rect(3, top, 3.5, 12), dark).tint(rect(3.5, top, 4, 12), 0.82);
        leg[3].tint(rect(0.5, top, 1, 12), dark).tint(rect(0, top, 0.5, 12), 0.82);
        leg[2].tint(rect(0, top, 4, 12), 0.6);
        return t;
    }

    // ---- capes ------------------------------------------------------------------------------------------------------------

    /**
     * Where the middle of the back is in a cape's half at a row (0-20), in columns from its outer edge: the elytra's two
     * halves hang fifteen degrees apart, so the middle lies further out in every row. Each half is cut there, and the two
     * meet as one cloth.
     */
    static double seam(double row) {
        return 5.2 + 0.245 * row;
    }

    /**
     * A cape on the wings' layer: a heavy cloth from shoulder to shoulder, closed at its outer edge and its foot (the
     * model is four pixels thick: left open, it would be two sheets one behind the other). Outside it is the cape's colour,
     * inside its lining.
     */
    static Tex cape(Piece piece) {
        Tex t = new Tex(W, H);
        String id = piece.id();
        int lining = switch (id) {
            case "cape_opera" -> piece.accent();
            case "cape_royal" -> 0xF8E4CC;
            default -> 0x9B6BD6;
        };
        boolean plain = id.equals("cape_opera"); // nothing on it but its folds: few, soft and not all alike
        // the outside: its columns run from the shoulder (0) to the spine
        new Side(t, 36, 2, 10, 20).each((x, y, i, r) -> {
            if (i < seam(r)) {
                double d = seam(r) - i; // from the middle of the back
                double fold = plain ? 1 + (0.07 + 0.05 * r / 20) * Math.cos(d * Math.PI * 2 / 5 + 0.9 * Math.sin(d * 0.8))
                        : 1 + 0.17 * Math.cos(d * Math.PI * 2 / 3.1) * Math.min(1, 0.35 + r / 9);
                t.set(x, y, shade(outside(id, piece, r, d), fold));
            }
        });
        // its outer edge, as thick as the cloth: the same cloth going round
        new Side(t, 34, 2, 2, 20).each((x, y, i, r) -> t.set(x, y, shade(outside(id, piece, r, 40), 0.94)));
        // the inside, from the spine to the shoulder
        new Side(t, 24, 2, 10, 20).each((x, y, j, r) -> {
            double i = 10 - j;
            if (i < seam(r)) {
                double d = seam(r) - i;
                t.set(x, y, shade(lining, 0.86 + 0.14 * Math.cos(d * Math.PI * 2 / 3.1)));
            }
        });
        // what is between the two at the top and at the foot
        new Side(t, 24, 0, 10, 2).each((x, y, j, r) -> {
            if (10 - j < seam(0)) {
                t.set(x, y, shade(outside(id, piece, 0.2, 40), 0.9));
            }
        });
        new Side(t, 34, 0, 10, 2).each((x, y, j, r) -> {
            if (10 - j < seam(20)) {
                t.set(x, y, shade(lining, 0.7));
            }
        });
        return t;
    }

    /** A cape's outside at a row, {@code d} from the middle of the back. */
    private static int outside(String id, Piece piece, double r, double d) {
        switch (id) {
            case "cape_opera" -> {
                return r < 1.5 ? 0x3E4254 : r >= 19.5 ? piece.accent() : 0x1D1F2A;
            }
            case "cape_royal" -> {
                boolean fur = r < 3 || r >= 17;
                if (fur) {
                    double row = r < 3 ? r : r - 17;
                    int band = (int) Math.floor(row / 1.5);
                    double at = (d + (band % 2 == 0 ? 0 : 1.25)) % 2.5;
                    return d > 0.9 && d < 30 && at >= 1 && at < 1.5 && row - band * 1.5 >= 0.5 ? 0x1A1A20 : piece.accent();
                }
                return r < 3.5 || r >= 16.5 ? GOLD : piece.colour();
            }
            default -> {
                double k = r / 20;
                int from = 0x1B1B4B;
                int to = 0x6A45B0;
                int base = 0;
                for (int s = 0; s <= 16; s += 8) {
                    int a = from >> s & 255;
                    int b = to >> s & 255;
                    base |= (int) Math.round(a + (b - a) * k) << s;
                }
                if (r >= 19.5) {
                    return GOLD;
                }
                double[][] big = {{2.6, 5.2}, {5, 9.7}, {2.2, 13.7}, {5.9, 16.2}};
                for (double[] s : big) {
                    double dx = Math.abs(d - s[0]);
                    double dy = Math.abs(r - s[1]);
                    if (dx < 0.3 && dy < 0.3) {
                        return GOLD_LIGHT;
                    }
                    if (dx + dy < 0.95 && Math.min(dx, dy) < 0.3) {
                        return GOLD;
                    }
                }
                int n = speck((int) Math.floor(d * 2), (int) Math.floor(r * 2), 77);
                return r > 1 && d < 30 && n % 41 == 0 ? GOLD_LIGHT : base;
            }
        }
    }

    // ---- what is worn on the head -------------------------------------------------------------------------------------------

    private static void add(List<Box> b, int swatch, double x0, double y0, double z0, double x1, double y1, double z1) {
        b.add(new Box(x0, y0, z0, x1, y1, z1, swatch));
    }

    /** The same box on both sides of the face. */
    private static void pair(List<Box> b, int swatch, double x0, double y0, double z0, double x1, double y1, double z1) {
        add(b, swatch, x0, y0, z0, x1, y1, z1);
        add(b, swatch, 16 - x1, y0, z0, 16 - x0, y1, z1);
    }

    private static void ring(List<Box> b, int swatch, double lo, double hi, double y0, double y1, double t) {
        add(b, swatch, lo, y0, lo, hi, y1, lo + t);
        add(b, swatch, lo, y0, hi - t, hi, y1, hi);
        add(b, swatch, lo, y0, lo + t, lo + t, y1, hi - t);
        add(b, swatch, hi - t, y0, lo + t, hi, y1, hi - t);
    }

    /** What is worn on the head and isn't made of anything that glints. */
    static final Set<String> FELT = Set.of("hat_top", "hat_bowler", "moustache_curly");

    /** The box model of a gentleman's hat, crown or funny face; {@code null} for any other name. */
    static Shape3 shape(String id) {
        List<Box> b = new ArrayList<>();
        switch (id) {
            case "hat_top" -> {
                int[] sw = {0x1D1E28, 0x3A3E50, 0x0F1016, 0x9E1B32};
                add(b, 0, -1.8, 13.7, -1.8, 17.8, 14.7, 17.8); // the brim, rolled up at the sides
                add(b, 1, -2.4, 14.2, 0, -1.4, 15.2, 16);
                add(b, 1, 17.4, 14.2, 0, 18.4, 15.2, 16);
                add(b, 0, 0.7, 14.7, 0.7, 15.3, 22.5, 15.3);
                add(b, 1, 0.2, 22.5, 0.2, 15.8, 24.5, 15.8);
                add(b, 2, 1, 24.5, 1, 15, 24.8, 15);
                add(b, 3, 0.4, 14.7, 0.4, 15.6, 16.9, 15.6);
                add(b, 1, 3, 17, 0.5, 5, 22.4, 0.7);
                return new Shape3(sw, b);
            }
            case "crown_king" -> {
                int[] sw = {GOLD, GOLD_DARK, GOLD_LIGHT, 0xA3162E, 0xFBF7EE, 0x1A1A20, 0xE5233A, 0x3F8BE5, 0x2FBF5B};
                ring(b, 4, 0.6, 15.4, 13.6, 15.4, 1.4); // the fur, with its black tails
                for (double a : new double[]{3.6, 11.9}) {
                    add(b, 5, a, 14.1, 0.45, a + 0.5, 15, 0.65);
                    add(b, 5, a, 14.1, 15.35, a + 0.5, 15, 15.55);
                    add(b, 5, 0.45, 14.1, a, 0.65, 15, a + 0.5);
                    add(b, 5, 15.35, 14.1, a, 15.55, 15, a + 0.5);
                }
                ring(b, 0, 1, 15, 15.4, 17.6, 1);
                add(b, 3, 2, 15.4, 2, 14, 19.6, 14); // the velvet
                add(b, 3, 3.2, 19.6, 3.2, 12.8, 21, 12.8);
                for (double[] s : new double[][]{{7.2, 1}, {7.2, 13.4}, {1, 7.2}, {13.4, 7.2}}) {
                    add(b, 0, s[0], 17.6, s[1], s[0] + 1.6, 21.4, s[1] + 1.6);
                }
                add(b, 0, 7.2, 20.8, 1.6, 8.8, 22, 14.4); // two arches, the orb and its cross
                add(b, 0, 1.6, 20.8, 7.2, 14.4, 21.9, 8.8);
                add(b, 2, 6.9, 22, 6.9, 9.1, 23.8, 9.1);
                add(b, 0, 7.6, 23.8, 7.6, 8.4, 26.4, 8.4);
                add(b, 0, 6.8, 24.8, 7.6, 9.2, 25.5, 8.4);
                for (double[] s : new double[][]{{1, 1}, {13.6, 1}, {1, 13.6}, {13.6, 13.6}}) {
                    add(b, 0, s[0], 17.6, s[1], s[0] + 1.4, 19.4, s[1] + 1.4);
                    add(b, 2, s[0] + 0.3, 19.4, s[1] + 0.3, s[0] + 1.1, 20.2, s[1] + 1.1);
                }
                add(b, 6, 7.2, 15.7, 0.6, 8.8, 17.3, 1.1);
                add(b, 7, 7.2, 15.7, 14.9, 8.8, 17.3, 15.4);
                add(b, 7, 0.6, 15.7, 7.2, 1.1, 17.3, 8.8);
                add(b, 8, 14.9, 15.7, 7.2, 15.4, 17.3, 8.8);
                add(b, 7, 3.7, 16, 0.7, 4.7, 17, 1.1);
                add(b, 8, 11.3, 16, 0.7, 12.3, 17, 1.1);
                return new Shape3(sw, b);
            }
            case "hat_bowler" -> {
                int[] sw = {0x4A342A, 0x6B4E3E, 0x1A1412, 0xD0213A, 0xF26A5A};
                add(b, 0, -1.2, 13.8, -1.6, 17.2, 14.6, 17.6);
                add(b, 1, -1.6, 14.2, 1, -0.6, 15.3, 15);
                add(b, 1, 16.6, 14.2, 1, 17.6, 15.3, 15);
                double[][] dome = {{0.7, 14.6, 18}, {1.1, 18, 19.6}, {1.8, 19.6, 20.9}, {3, 20.9, 21.9},
                        {4.8, 21.9, 22.5}};
                for (int i = 0; i < dome.length; i++) {
                    double[] s = dome[i];
                    add(b, i < 4 ? 0 : 1, s[0], s[1], s[0], 16 - s[0], s[2], 16 - s[0]);
                }
                add(b, 2, 0.4, 14.6, 0.4, 15.6, 15.9, 15.6);
                add(b, 3, 15.6, 14.9, 6.5, 16.1, 19, 8.2); // the feather
                add(b, 4, 15.65, 18, 7.4, 16.05, 20.6, 8.8);
                return new Shape3(sw, b);
            }
            case "hat_straw" -> {
                int[] sw = {0xEBCB7C, 0xC9A452, RAINBOW[5], RAINBOW[4], RAINBOW[3], RAINBOW[2], RAINBOW[1], RAINBOW[0]};
                add(b, 0, -2.2, 13.8, -2.2, 18.2, 14.5, 18.2);
                add(b, 1, -2.1, 13.65, -2.1, 18.1, 13.8, 18.1);
                add(b, 0, 0.7, 14.5, 0.7, 15.3, 18.6, 15.3);
                add(b, 1, 1.2, 18.6, 1.2, 14.8, 18.9, 14.8);
                for (int i = 0; i < 6; i++) { // the ribbon: the rainbow, red on top
                    add(b, 2 + i, 0.4, 14.5 + i * 0.45, 0.4, 15.6, 14.95 + i * 0.45, 15.6);
                }
                add(b, 3, 15.6, 14.7, 4.6, 16.2, 17, 6.6);
                add(b, 3, 15.6, 14.7, 7.4, 16.2, 17, 9.4);
                add(b, 7, 15.6, 15.3, 6.4, 16.3, 16.4, 7.6);
                return new Shape3(sw, b);
            }
            case "monocle_gold" -> { // on the face, in front of a skin's outer layer; the eye shows through the ring
                int[] sw = {GOLD, GOLD_DARK, 0xFFFFFF};
                add(b, 0, 3.4, 9, 0.05, 6.2, 9.7, 0.75);
                add(b, 0, 3.4, 4.7, 0.05, 6.2, 5.4, 0.75);
                add(b, 0, 2.4, 5.7, 0.05, 3.1, 8.7, 0.75);
                add(b, 0, 6.5, 5.7, 0.05, 7.2, 8.7, 0.75);
                add(b, 0, 2.8, 8.5, 0.1, 3.5, 9.3, 0.7);
                add(b, 0, 6.1, 8.5, 0.1, 6.8, 9.3, 0.7);
                add(b, 1, 2.8, 5.1, 0.1, 3.5, 5.9, 0.7);
                add(b, 1, 6.1, 5.1, 0.1, 6.8, 5.9, 0.7);
                add(b, 2, 5.4, 8.1, 0.3, 6, 8.7, 0.6);
                double[][] links = {{2.4, 5.2}, {2, 4.4}, {1.7, 3.5}, {1.35, 2.7}, {1, 1.9}};
                for (int i = 0; i < links.length; i++) {
                    add(b, i % 2, links[i][0] - 0.25, links[i][1] - 0.3, 0.2, links[i][0] + 0.25, links[i][1] + 0.3, 0.65);
                }
                add(b, 1, 0.2, 1.8, 0.6, 0.6, 2.3, 2.6);
                add(b, 0, 0.2, 2.1, 2.6, 0.6, 2.6, 4.4);
                return new Shape3(sw, b);
            }
            case "moustache_curly" -> {
                int[] sw = {0x4A2C17, 0x8A5A34, 0x33200F}; // over the mouth, well under the eyes; its upper edge light
                add(b, 0, 6.4, 3.3, -0.15, 9.6, 4.5, 0.75);
                add(b, 1, 6.4, 4.5, -0.15, 9.6, 4.9, 0.75);
                pair(b, 0, 4.6, 2.9, -0.05, 6.5, 4.1, 0.75);
                pair(b, 1, 4.6, 4.1, -0.05, 6.5, 4.5, 0.75);
                pair(b, 0, 3.4, 3.2, 0, 4.7, 4.4, 0.75);
                pair(b, 1, 2.6, 3.9, 0, 3.5, 5.6, 0.75);
                pair(b, 1, 3.1, 5.3, 0.05, 4.1, 5.9, 0.7);
                add(b, 2, 7.8, 3.3, -0.2, 8.2, 4.9, 0.75);
                return new Shape3(sw, b);
            }
            default -> {
                return null;
            }
        }
    }

    // ---- the Wardrobe's pictures ---------------------------------------------------------------------------------------------

    /** A gentleman's piece as its picture. */
    static void icon(Paint p, Piece piece) {
        switch (piece.kind()) {
            case HEAD -> headIcon(p, piece);
            case DRESS -> suitIcon(p, piece);
            case SHOES -> shoesIcon(p, piece);
            case WINGS -> capeIcon(p, piece);
        }
    }

    private static Shape flip(Shape s) {
        return (x, y) -> s.in(32 - x, y);
    }

    private static Shape two(Shape s) {
        return s.or(flip(s));
    }

    /** A bow tie in a picture, its knot at (16, y). */
    private static void iconBow(Paint p, double y, int rgb, int knot) {
        p.fill(two(poly(16, y - 0.5, 11.5, y - 2.4, 11.5, y + 2.4, 16, y + 0.5)), rgb);
        p.fill(rect(15, y - 1, 17, y + 1), knot);
    }

    /** A suit: the jacket on its shoulders, its sleeves, the shirt front, the trousers under it. */
    private static void suitIcon(Paint p, Piece piece) {
        String id = piece.id();
        int c = piece.colour();
        int legs = piece.accent();
        Shape leg = poly(10, 18, 16, 18, 15.6, 31, 9.8, 31);
        Shape sleeve = poly(9.5, 5, 11.5, 6, 10.5, 13, 8, 20.5, 4, 19.5, 6, 10);
        Shape body = poly(12, 3.5, 20, 3.5, 23, 5.5, 23, 21, 9, 21, 9, 5.5);
        p.fill(two(leg), legs);
        p.over(rect(15.2, 21, 16.8, 31), shade(legs, 0.6));
        p.over(two(rect(12, 20, 13, 31)), shade(legs, lum(legs) < 60 ? 1.14 : 0.93));
        if (id.equals("suit_rainbow")) {
            p.fill(two(poly(9.5, 5, 12, 5, 11.5, 12, 9, 15, 5, 14, 6, 9)), WHITE);
            p.over(two(poly(5, 12, 9.6, 13.4, 9, 15.4, 4.5, 14)), 0xC4C6D6);
            for (int i = 0; i < 6; i++) {
                p.fill(body.and(rect(0, 3 + i * 3, 32, 6.01 + i * 3)), RAINBOW[i]);
            }
            p.fill(poly(12, 3, 20, 3, 16, 12.5), 0x24305E);
            p.fill(poly(13, 3, 19, 3, 16, 10.5), WHITE);
            p.over(rect(15.5, 12, 16.5, 21), 0x24305E);
            for (int y : new int[]{13, 16, 19}) {
                p.dot(16, y, GOLD).dot(17, y, GOLD);
            }
            iconBow(p, 5.8, 0x24305E, GOLD);
            return;
        }
        if (id.equals("suit_midnight") || id.equals("suit_rose")) { // the tails beside the legs
            p.fill(two(poly(8, 19, 11, 19, 10.5, id.equals("suit_rose") ? 26 : 29.5, 7.8, id.equals("suit_rose") ? 24 : 27)), c);
        }
        p.fill(two(sleeve), shade(c, 0.92));
        p.over(two(line(9.6, 8, 7.4, 18, 1)), shade(c, lum(c) < 60 ? 0.6 : 0.8));
        p.fill(two(poly(4.1, 18.6, 8.4, 19.6, 8, 21.4, 3.6, 20.4)), 0xFFFFFF);
        p.fill(body, c);
        p.over(rect(9, 5, 10.4, 21), shade(c, lum(c) < 60 ? 1.1 : 0.9));
        Shape open = poly(12.5, 3, 19.5, 3, 16, 14);
        Shape lapel = poly(12.5, 3, 16, 14, 14.6, 14, 10.5, 9.2, 10.4, 7.4, 11.6, 7.4, 11, 4);
        int satin = 0x343848;
        int edge = 0x757C98;
        int bow = 0x0E0E14;
        int knot = 0x5A6078;
        switch (id) {
            case "suit_dinner" -> {
                satin = 0xFFFFFF;
                edge = 0xB3A78C;
                lapel = poly(12.5, 3, 16, 14, 14.4, 14.4, 11, 10, 10.6, 6, 11.5, 3.6);
            }
            case "suit_midnight" -> {
                satin = 0x0F1736;
                edge = 0x6E88E0;
                bow = 0x8FD3FF;
                knot = 0xEAF8FF;
            }
            case "suit_velvet" -> {
                satin = 0x16131A;
                edge = 0x6A6078;
                lapel = poly(12.5, 3, 16, 14, 14.2, 15, 10.4, 10, 10, 6, 11.2, 3.6);
            }
            case "suit_rose" -> {
                satin = 0x8C93A6;
                edge = 0xDDE2EE;
                bow = 0xF2447F;
                knot = 0xFFA8CF;
            }
            case "suit_starlight" -> {
                satin = 0x24123F;
                edge = 0x9B6BD6;
                bow = GOLD;
                knot = GOLD_DARK;
            }
            default -> {
            }
        }
        if (id.equals("suit_prince")) {
            p.fill(rect(12, 3, 20, 5.6), GOLD);
            p.fill(rect(15, 3, 17, 5.6), 0xFFFFFF);
            for (double y : new double[]{7, 10, 13}) {
                p.fill(rect(11.5, y, 20.5, y + 1.2), GOLD);
            }
            p.fill(rect(9, 18, 23, 20), 0xF3F1EA);
            p.fill(line(10.5, 4.5, 22.5, 19.5, 3.2).and(body), 0xD0213A);
            p.over(line(9.6, 6, 21.4, 20.6, 1).and(body), 0xA3162E);
            p.fill(two(poly(6.4, 4, 12, 3.4, 12, 6.4, 5.4, 7.4)), GOLD);
            for (int x = 5; x < 12; x += 2) {
                p.dot(x, 8, GOLD).dot(x, 9, GOLD_DARK).dot(31 - x, 8, GOLD).dot(31 - x, 9, GOLD_DARK);
            }
            p.fill(star(19.5, 9.3, 2.2, 1), GOLD_LIGHT);
            p.fill(two(poly(4.4, 17, 8.9, 18, 8.4, 20, 3.8, 19)), GOLD);
            p.fill(two(rect(10, 22, 11, 31)), GOLD);
            return;
        }
        p.fill(open, WHITE);
        if (id.equals("suit_midnight")) {
            p.fill(poly(13.4, 10, 18.6, 10, 21, 17, 18.6, 19.5, 16, 17.4, 13.4, 19.5, 11, 17), 0xF2F5FB);
            p.fill(poly(9, 21, 9, 18.5, 11, 17.5, 13.4, 19.5, 16, 17.4, 18.6, 19.5, 21, 17.5, 23, 18.5, 23, 21), legs);
            p.dot(15, 14, SILVER_DARK).dot(15, 16, SILVER_DARK);
        } else if (id.equals("suit_rose")) {
            p.fill(poly(14, 8.5, 18, 8.5, 21, 17, 18.6, 19.5, 16, 17.8, 13.4, 19.5, 11, 17), 0xFF8FC8);
            p.fill(poly(9, 21, 9, 19.5, 11, 17, 13.4, 19.5, 16, 17.8, 18.6, 19.5, 21, 17, 23, 19.5, 23, 21), legs);
            p.fill(poly(13.2, 3, 18.8, 3, 16, 9.8), WHITE);
        } else {
            p.over(rect(15.5, 14, 16.4, 21), shade(c, lum(c) < 60 ? 0.5 : 0.8));
        }
        Shape l = lapel;
        p.fill(two(l), satin);
        p.over(two((x, y) -> l.in(x, y) && !l.in(x - 1, y + 0.3)), edge);
        iconBow(p, 5.8, bow, knot);
        switch (id) {
            case "suit_dinner" -> {
                p.fill(circle(21.4, 9.4, 1.9), 0xFFC83A);
                p.fill(circle(21.4, 9.4, 0.8), 0x6B3E12);
                p.fill(circle(16, 16, 1), 0x20222B);
            }
            case "suit_midnight" -> {
                for (int y : new int[]{12, 15}) {
                    p.dot(10, y, SILVER).dot(21, y, SILVER);
                }
                p.fill(rect(20, 8, 23, 9).or(rect(21, 7, 22, 10)), 0xBFE9FF);
            }
            case "suit_velvet" -> {
                p.fill(rect(12.5, 16, 19.5, 17).or(rect(12.5, 18.6, 19.5, 19.6)), 0x16131A);
                p.dot(15, 16, GOLD).dot(16, 16, GOLD).dot(15, 18, GOLD).dot(16, 18, GOLD);
                p.fill(two(poly(4.6, 16.4, 9, 17.6, 8.4, 20, 3.8, 19)), 0x16131A);
                p.fill(rect(20, 10, 22, 11), GOLD);
            }
            case "suit_rose" -> {
                p.fill(two(circle(15, 13, 1.2)), WHITE); // her heart
                p.fill(poly(13.8, 13.4, 18.2, 13.4, 16, 16), WHITE);
            }
            case "suit_starlight" -> {
                for (double[] s : new double[][]{{11.5, 16.5}, {20.7, 13.6}, {20, 18.8}, {7, 14}, {25, 12}}) {
                    p.fill(star(s[0], s[1], 2, 0.9), GOLD);
                }
                p.fill(rect(15, 15, 17, 17), GOLD_LIGHT);
                p.over(two(rect(10, 21, 11, 31)), GOLD);
            }
            default -> {
                p.fill(circle(21, 8.8, 1.7), 0xD0213A);
                p.dot(20, 8, 0xFF7F8E);
                p.fill(rect(19.6, 12, 22, 13.4), WHITE);
                p.fill(rect(15, 15, 17, 17), 0x757C98);
            }
        }
    }

    private static Shape star(double cx, double cy, double r, double inner) {
        return DressArt.star(cx, cy, r, inner);
    }

    private static void headIcon(Paint p, Piece piece) {
        int c = piece.colour();
        switch (piece.id()) {
            case "hat_top" -> {
                p.fill(ellipse(16, 25.5, 14, 4), c);
                p.over(ellipse(16, 25, 12.5, 3), 0x3A3E50);
                p.fill(poly(7.5, 5, 24.5, 5, 23, 24.5, 9, 24.5), c);
                p.fill(ellipse(16, 24.5, 7, 1.8), c);
                p.fill(ellipse(16, 5.5, 8.5, 2.6), 0x3A3E50);
                p.over(poly(10, 8.5, 12.4, 9, 12.8, 19, 11, 18.6), 0x565C76);
                p.fill(poly(8.6, 19, 23.4, 19, 23, 24.5, 16, 26, 9, 24.5), piece.accent());
                p.over(poly(10.6, 19, 12.6, 19, 12.8, 25.5, 11, 25), 0xD0485E);
            }
            case "crown_king" -> {
                p.fill(ellipse(16, 15, 10.5, 8.5), piece.accent());
                p.over(ellipse(13, 13, 5, 5), 0xC4324A);
                p.fill(poly(4.5, 23, 4.5, 10, 8.5, 15.5, 10, 23).or(poly(27.5, 23, 27.5, 10, 23.5, 15.5, 22, 23)), GOLD);
                p.fill(two(ellipse(16, 15.6, 11.5, 9.4).minus(ellipse(16, 16.4, 9.2, 7.6)).and(rect(0, 0, 32, 20))), GOLD);
                p.fill(rect(14.8, 7, 17.2, 21), GOLD);
                p.fill(circle(16, 6.2, 2), GOLD_LIGHT);
                p.fill(rect(15.2, 0.6, 16.8, 5).or(rect(13.6, 1.8, 18.4, 3.2)), GOLD);
                p.fill(rect(4.5, 19, 27.5, 24), GOLD);
                p.over(rect(4.5, 22.8, 27.5, 24), GOLD_DARK);
                p.fill(circle(16, 21.3, 1.8), 0xE5233A);
                p.fill(circle(9.8, 21.3, 1.4), 0x3F8BE5);
                p.fill(circle(22.2, 21.3, 1.4), 0x2FBF5B);
                p.fill(round(3.5, 24, 28.5, 29.5, 2.4), 0xFBF7EE);
                for (int x : new int[]{7, 12, 19, 24}) {
                    p.dot(x, 26, 0x1A1A20).dot(x, 27, 0x1A1A20);
                }
            }
            case "hat_bowler" -> {
                p.fill(ellipse(16, 23.5, 14, 4.2), c);
                p.over(ellipse(16, 22.6, 12.6, 3), 0x6B4E3E);
                p.fill(poly(20.5, 19, 28.5, 6, 29, 11, 24, 21), piece.accent());
                p.over(line(22, 19.5, 28.2, 8, 1), 0xFF8A7A);
                p.fill(ellipse(16, 15.5, 9.4, 9.5).and(Paint.above(23)), c);
                p.over(ellipse(12.6, 11.5, 4, 4.4), 0x6B4E3E);
                p.over(ellipse(11.8, 10.4, 1.8, 2), 0x8C6A56);
                p.fill(poly(6.6, 18.4, 25.4, 18.4, 25, 22.4, 16, 24, 7, 22.4), 0x1A1412);
            }
            case "hat_straw" -> {
                p.fill(ellipse(16, 22.5, 14.5, 5.2), c);
                p.over(ellipse(16, 23.6, 14.5, 5.2).minus(ellipse(16, 21.8, 14, 5)), 0xC9A452);
                p.fill(poly(7, 11, 25, 11, 25, 21, 16, 23.5, 7, 21), c);
                p.fill(ellipse(16, 11, 9, 3), 0xF6DF9E);
                p.over(ellipse(16, 11, 7, 2), c);
                for (int i = 0; i < 6; i++) {
                    double y = 14 + i * 1.34;
                    p.fill(poly(7, y, 16, y + 2.2, 25, y, 25, y + 1.36, 16, y + 3.56, 7, y + 1.36), RAINBOW[i]);
                }
            }
            case "monocle_gold" -> {
                p.fill(circle(13.5, 12.5, 10), GOLD);
                p.over(circle(13.5, 12.5, 10).minus(circle(12.8, 11.8, 9.6)), GOLD_DARK);
                p.fill(circle(13.5, 12.5, 7.4), piece.accent());
                p.over(line(9.5, 13, 14, 7.5, 2), WHITE);
                p.over(line(13.5, 16, 16.5, 12, 1.4), WHITE);
                double[][] links = {{21.5, 20.5}, {23.5, 22.6}, {24.6, 25.2}, {23.4, 27.6}, {20.8, 28.6}, {18.2, 28}};
                for (int i = 0; i < links.length; i++) {
                    p.fill(circle(links[i][0], links[i][1], 1.4), i % 2 == 0 ? GOLD : GOLD_LIGHT);
                }
            }
            default -> { // moustache_curly
                Shape half = ellipse(11.6, 18, 6, 4.4).or(ellipse(6.6, 16.4, 4.4, 4.4)).minus(ellipse(6.4, 13.4, 3, 3.2))
                        .or(circle(3.4, 13, 1.9)).or(circle(5, 10.8, 1.7)).or(circle(7, 11.4, 1.2));
                p.fill(two(half), c);
                p.over(two(ellipse(11.4, 16, 4.6, 1.5)), piece.accent());
                p.over(two(ellipse(3, 13.4, 0.8, 1.6)), 0x8C5C36);
                p.over(rect(15.4, 16, 16.6, 22), 0x33200F);
            }
        }
    }

    private static void shoesIcon(Paint p, Piece piece) {
        int c = piece.colour();
        boolean boots = piece.id().equals("shoes_riding");
        for (int[] at : boots ? new int[][]{{0, 0}, {13, 3}} : new int[][]{{0, 0}, {11, 7}}) {
            int x = at[0];
            int y = at[1];
            if (boots) {
                p.fill(poly(7, 3, 16, 3, 15.5, 25, 8, 25).at(x, y), c);
                p.fill(ellipse(7.5, 23, 6, 3.6).or(rect(7, 20, 15.6, 26.6)).at(x, y), c);
                p.over(line(9.5, 8, 9.8, 19, 1.4).at(x, y), 0x6A6676);
                p.fill(rect(6.6, 3, 16.4, 7).at(x, y), GOLD);
                p.over(rect(6.6, 5.6, 16.4, 7).at(x, y), GOLD_DARK);
                p.over(rect(1, 25, 16, 27).at(x, y), 0x3A3036);
                p.fill(rect(12.6, 25, 15.8, 28).at(x, y), 0x3A3036);
                p.over(ellipse(4.6, 21.4, 2, 0.8).at(x, y), 0x8A8694);
                p.fill(circle(16.2, 22.5, 1.2).at(x, y), GOLD);
                continue;
            }
            Shape shoe = ellipse(9, 16.4, 6.5, 3.9).or(poly(4, 15, 12, 9.5, 18.5, 9, 18.5, 19, 8, 20)).at(x, y);
            boolean spats = piece.id().equals("shoes_spats");
            boolean brogue = piece.id().equals("shoes_brogue");
            p.fill(shoe, spats ? piece.accent() : c);
            if (spats) {
                p.over(poly(8, 15.5, 11, 8, 20, 8, 20, 17, 13, 17.4, 9.5, 18.6).at(x, y), c);
                p.over(poly(17, 8, 20, 8, 20, 17, 17, 17).at(x, y), 0xD5D0C4);
                p.dot(x + 14, y + 11, 0x15151C).dot(x + 14, y + 13, 0x15151C).dot(x + 14, y + 15, 0x15151C);
                p.dot(x + 5, y + 15, WHITE).dot(x + 6, y + 14, WHITE);
            } else {
                if (brogue) {
                    p.over(ellipse(5, 17, 4.2, 4.4).at(x, y), 0x6A3716);
                    for (int[] d : new int[][]{{9, 14}, {9, 16}, {9, 18}, {12, 17}, {14, 17}, {16, 17}, {5, 15}}) {
                        p.dot(x + d[0], y + d[1], 0xE8BE8C);
                    }
                    p.over(rect(16, 9, 20, 19).at(x, y), shade(c, 0.8));
                } else {
                    p.over(ellipse(6.6, 14.8, 2.6, 1).at(x, y), WHITE);
                    p.over(line(11, 17.4, 16, 17, 1).at(x, y), 0x5A6078);
                    p.over(rect(16.6, 9, 20, 19).at(x, y), 0x30323E);
                }
                int lace = brogue ? 0xF3E3B0 : 0x9AA0B8;
                p.over(line(9.5, 12.4, 11.5, 13.8, 1).or(line(11.8, 10.8, 13.8, 12.4, 1)).at(x, y), lace);
            }
            p.over(rect(2, 19, 19, 21).at(x, y), brogue ? 0x2E1B10 : 0x3A3036);
            p.fill(rect(15, 19, 18.5, 21.6).at(x, y), brogue ? 0x2E1B10 : 0x3A3036);
        }
    }

    private static void capeIcon(Paint p, Piece piece) {
        String id = piece.id();
        int lining = id.equals("cape_opera") ? piece.accent() : id.equals("cape_royal") ? 0xF8E4CC : 0x9B6BD6;
        Shape cloth = poly(11, 5, 21, 5, 25, 9, 29, 29, 22, 30, 16, 29, 10, 30, 3, 29, 7, 9);
        Shape inside = poly(13.6, 6, 18.4, 6, 21.6, 30, 10.4, 30);
        for (int y = 5; y < 31; y++) {
            int rgb = id.equals("cape_starlight") ? outside(id, piece, (y - 5) * 0.76, 40) : piece.colour();
            p.fill(cloth.and(rect(0, y, 32, y + 1)), rgb);
        }
        p.over(two(line(10, 10, 7.6, 29, 1.2)), shade(piece.colour(), id.equals("cape_opera") ? 1.2 : 1.25));
        p.over(two(line(12, 10, 10.6, 29, 1)), shade(piece.colour(), 0.6));
        p.over(inside, lining);
        p.over(two(line(14.4, 8, 13.2, 30, 1)), shade(lining, 0.78));
        p.over(line(16, 8, 16, 30, 1), shade(lining, 0.86));
        switch (id) {
            case "cape_opera" -> {
                p.fill(two(poly(10, 2, 15, 7, 9.6, 10.4, 7.4, 8)), 0x343848);
                p.over(two(line(10.4, 3.2, 13.6, 6.8, 1)), lining);
                p.fill(circle(16, 7.4, 1.8), SILVER);
            }
            case "cape_royal" -> {
                p.fill(poly(10, 3, 22, 3, 25.5, 8, 23.6, 11.6, 16, 9.6, 8.4, 11.6, 6.5, 8), piece.accent());
                p.over(two(poly(3.4, 26, 10, 27, 10, 31, 2, 31)), piece.accent());
                p.fill(circle(16, 8.4, 1.8), GOLD);
                for (int[] d : new int[][]{{10, 5}, {13, 7}, {9, 8}, {5, 28}, {8, 28}}) {
                    p.dot(d[0], d[1], 0x1A1A20).dot(31 - d[0], d[1], 0x1A1A20);
                }
            }
            default -> {
                p.fill(two(poly(11, 3, 15.4, 7, 10, 9.4, 8, 7.4)), 0x3A3A86);
                p.fill(circle(16, 7.4, 1.8), GOLD);
                for (double[] s : new double[][]{{8, 14, 2}, {6.6, 23, 2.2}, {24.6, 17, 2.2}, {25.4, 26, 2}, {23, 11, 1.4}}) {
                    p.fill(star(s[0], s[1], s[2], s[2] * 0.42), GOLD);
                }
            }
        }
    }

    /** The pane over a piece that isn't theirs yet: pale, seen through, with a golden padlock in its corner. */
    static int[] locked() {
        Paint p = new Paint();
        p.fill(round(23, 14, 30, 24, 3).minus(round(25, 16, 28, 26, 1.2)), 0xD9E1EA);
        p.fill(rect(22, 21, 31, 30), GOLD);
        p.over(rect(22, 28, 31, 30), GOLD_DARK);
        p.over(rect(22, 21, 31, 22), GOLD_LIGHT);
        p.fill(rect(26, 23, 27, 27), 0x5A3A08);
        p.outline();
        for (int i = 0; i < p.px.length; i++) {
            if (p.px[i] == 0) {
                p.px[i] = 0x9CBCD0E8;
            }
        }
        return p.px;
    }

    /** The picture that turns to the gentleman's page: a top hat over a moustache over a bow tie. */
    static void gentlemanIcon(Paint p) {
        p.fill(round(6, 21, 26, 31, 3), WHITE); // a shirt front
        p.over(two(poly(6, 21, 11, 21, 7.5, 31, 5, 31)), 0x1C1D26);
        p.fill(rect(9, 1.6, 23, 9.6), 0x1D1E28);
        p.over(rect(10.6, 2.4, 12.4, 7), 0x565C76);
        p.fill(rect(9, 7, 23, 9.6), 0xC22A44);
        p.fill(round(4.6, 9.4, 27.4, 12.4, 1.4), 0x1D1E28);
        p.over(rect(6, 9.6, 26, 10.6), 0x3A3E50);
        p.fill(two(ellipse(12.4, 17, 4.6, 2.6).or(ellipse(7.8, 16.2, 3, 2.4)).minus(ellipse(7.6, 14.6, 1.8, 1.6))
                .or(circle(5.6, 14.6, 1.2))), 0x5A361C);
        p.over(two(ellipse(12, 15.8, 3.4, 0.9)), 0x8C5C36);
        p.fill(two(poly(16, 24.6, 9, 21.4, 9, 29.2, 16, 26)), 0x15151C);
        p.over(two(poly(9, 21.4, 11, 22.3, 11, 24, 9, 24)), 0x4A4E60);
        p.fill(rect(14.2, 23.4, 17.8, 27.2), 0x5A6078);
    }

    /** The picture that turns back to the princess's page: a crown over a pink dress. */
    static void princessIcon(Paint p) {
        p.fill(poly(11.5, 19, 20.5, 19, 28, 31, 4, 31), 0xFF8FC8);
        p.over(poly(11.5, 19, 14, 19, 9.5, 31, 4, 31), 0xFFB5DB);
        p.over(rect(0, 29, 32, 31), 0xFFE3F2);
        p.fill(poly(11.5, 13, 14, 13, 16, 15, 18, 13, 20.5, 13, 21, 20, 11, 20), 0xF07FBA);
        p.fill(two(circle(9.4, 15.2, 2.9)), 0xFFC1E0);
        p.fill(rect(11, 19, 21, 21.2), WHITE);
        p.fill(poly(7, 11, 7, 2.6, 11.4, 6.4, 16, 0.6, 20.6, 6.4, 25, 2.6, 25, 11), GOLD);
        p.over(rect(7, 9.4, 25, 11), GOLD_DARK);
        p.over(poly(7, 9.4, 7, 2.6, 9.4, 5, 9.4, 9.4), GOLD_LIGHT);
        p.fill(circle(16, 8, 1.7), 0xE5233A);
        p.fill(two(circle(11.2, 8.4, 1.1)), 0x3F8BE5);
    }
}
