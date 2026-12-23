package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.MirrorRoom;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Wardrobe Mirror as the pack draws it ({@code hcm:house_mirror}; {@code dressup.MirrorCase} puts it up, in the
 * Clubhouse and in people's houses): a tall gold frame with an arched top, a crown with a pink gem over it and a rose at
 * each upper corner, before a closed cream and pink case like a little wardrobe's: gold edges and gold hearts on its back
 * and its sides, a gold cornice round its lid. The figure in it is a real one, on a round pink stage between a pale silver
 * back and a pane of glass with a shine, and it is seen through that glass and from nowhere else: the case has no gap, and
 * its inside is as big as {@link MirrorRoom} says the figure needs.
 *
 * <p>One box model in three sheets, all under {@code textures/block/dressup/} like the Wardrobe's others: the metal and the
 * flowers ({@code house_mirror}), the panels ({@code house_mirror_panels}) and the glass ({@code house_mirror_glass}, the one
 * that is see-through). An owner's file at the same path replaces any of them, or the model. Pure: no server.
 */
public final class MirrorArt {

    /** The model's name, and its id. */
    public static final String NAME = "house_mirror";
    public static final String MODEL = DressArt.modelId(NAME);
    /** Where the display that draws it stands: its middle over the floor and out from the wall (blocks). */
    public static final double MIDDLE_UP = 1.5;
    public static final double MIDDLE_OUT = 0.47;
    /** Each sheet is this many pixels square. */
    static final int SHEET = 64;
    static final String PANELS = NAME + "_panels";
    static final String GLASS = NAME + "_glass";

    private static final int GOLD = 0xF2BE3E;
    private static final int GOLD_LIGHT = 0xFFE58C;
    private static final int GOLD_DARK = 0xC4861F;
    private static final int PINK = 0xFF9CC6;
    private static final int ROSE = 0xF0578F;
    private static final int ROSE_DARK = 0xC93A70;
    private static final int LEAF = 0x6DBB55;
    private static final int GEM = 0xFF4F9E;
    private static final int GEM_LIGHT = 0xFFC2E0;
    private static final int CREAM = 0xFFF4EC;
    private static final int CREAM_DARK = 0xF1DCD9;
    /** The metal and flower sheet's squares, 8 x 8 each, by their place. */
    static final int[] SWATCHES = {GOLD, GOLD_LIGHT, GOLD_DARK, PINK, ROSE, ROSE_DARK, LEAF, GEM, GEM_LIGHT, CREAM};
    private static final int G = 0;
    private static final int GL = 1;
    private static final int GD = 2;
    private static final int PK = 3;
    private static final int RO = 4;
    private static final int RD = 5;
    private static final int LF = 6;
    private static final int GM = 7;
    private static final int GML = 8;
    private static final int CR = 9;

    /** The panels' places on their sheet: {x, y, wide, high} in pixels. */
    private static final int[] INSIDE = {0, 0, 22, 40};
    private static final int[] BACK = {23, 0, 25, 41};
    private static final int[] SIDE = {49, 0, 15, 41};
    private static final int[] WALL = {0, 41, 12, 22};
    /** The glass on its sheet. */
    private static final int[] PANE = {0, 0, 42, 64};

    /**
     * One box. {@code a} is along the wall from the middle, {@code u} up from the floor, {@code o} out from the wall, all in
     * sixteenths of a block; {@code faces} are the six faces' pictures, null for a face nobody sees.
     */
    record Box(double a0, double u0, double o0, double a1, double u1, double o1, Face[] faces) {
    }

    /** A face's picture: which sheet, and where on it (pixels). */
    record Face(String sheet, double x, double y, double w, double h) {
    }

    private static final String[] SIDES = {"north", "east", "south", "west", "up", "down"};

    private MirrorArt() {
    }

    private static Face swatch(int i) {
        return new Face(NAME, i % 8 * 8 + 0.25, i / 8 * 8 + 0.25, 7.5, 7.5);
    }

    private static Face at(String sheet, int[] r) {
        return new Face(sheet, r[0], r[1], r[2], r[3]);
    }

    private static Box box(double a0, double u0, double o0, double a1, double u1, double o1, int swatch) {
        Face f = swatch(swatch);
        return new Box(a0, u0, o0, a1, u1, o1, new Face[]{f, f, f, f, f, f});
    }

    /** The same box on the left and on the right. */
    private static void both(List<Box> b, double a0, double u0, double o0, double a1, double u1, double o1, int swatch) {
        b.add(box(a0, u0, o0, a1, u1, o1, swatch));
        b.add(box(-a1, u0, o0, -a0, u1, o1, swatch));
    }

    /** A rose looking out of the frame, {@code r} wide each way about (a, u), with two leaves. */
    private static void rose(List<Box> b, double a, double u, double o, double r) {
        b.add(box(a - r * 1.35, u - r * 1.05, o - 0.2, a - r * 0.35, u - r * 0.35, o + 0.35, LF));
        b.add(box(a + r * 0.35, u - r * 1.05, o - 0.2, a + r * 1.35, u - r * 0.35, o + 0.35, LF));
        b.add(box(a - r, u - r * 0.62, o, a + r, u + r * 0.62, o + 0.8, PK));
        b.add(box(a - r * 0.62, u - r, o, a + r * 0.62, u + r, o + 0.85, PK));
        b.add(box(a - r * 0.66, u - r * 0.66, o + 0.8, a + r * 0.66, u + r * 0.66, o + 1.3, RO));
        b.add(box(a - r * 0.3, u - r * 0.3, o + 1.3, a + r * 0.3, u + r * 0.3, o + 1.65, RD));
    }

    /** Every box of it: the case, then the frame before it. */
    static List<Box> boxes() {
        List<Box> b = new ArrayList<>();
        theCase(b);
        List<Box> front = new ArrayList<>();
        theFrame(front);
        for (Box f : front) {
            b.add(new Box(f.a0(), f.u0(), f.o0() + FRONT, f.a1(), f.u1(), f.o1() + FRONT, f.faces()));
        }
        // the glass
        double glass = MirrorRoom.GLASS * 16;
        b.add(new Box(-10.3, 2.6, glass, 10.3, 39.1, glass + 0.1, new Face[]{at(GLASS, PANE), null, null, null, null, null}));
        return b;
    }

    /** How far out the frame stands (it was drawn for a shallower case). */
    private static final double FRONT = 2.7;

    /** A gold heart standing out from a panel, by its rows: {half its width, from, to}; the top row is two round halves. */
    private static final double[][] HEART = {{1, -4.6, -3.3}, {2.2, -3.3, -1.9}, {3.3, -1.9, -0.4}, {4.2, -0.4, 1.9}};

    /** The closed case behind the frame, and what stands in it. */
    private static void theCase(List<Box> b) {
        double back = MirrorRoom.BACK * 16;
        double front = 12.9 + FRONT;
        Face cream = swatch(CR);
        Face side = at(PANELS, SIDE);
        Face wall = at(PANELS, WALL);
        // its back (silver inside, painted outside), its two sides, its lid, its floor
        b.add(new Box(-12.6, 0, 0.5, 12.6, 41, back, new Face[]{at(PANELS, INSIDE), cream, at(PANELS, BACK), cream, cream,
                cream}));
        b.add(new Box(11, 0, back, 12.6, 41, front, new Face[]{null, side, null, wall, cream, cream}));
        b.add(new Box(-12.6, 0, back, -11, 41, front, new Face[]{null, wall, null, side, cream, cream}));
        b.add(new Box(-11, 39.6, back, 11, 41, front, new Face[]{null, null, null, null, cream, wall}));
        // (a rug under it, a sixteenth high, stays under its floor)
        b.add(new Box(-11, 0, back, 11, 1.15, front, new Face[]{null, null, null, null, cream, cream}));
        // gold round its edges: a plinth, a cornice, the two corners at the back
        both(b, 12.6, 0, 0.1, 13.3, 2.2, front, G);
        both(b, 12.6, 2.2, 0.1, 13, 2.7, front, GL);
        both(b, 12.6, 39.4, 0.1, 13.3, 41.5, front, G);
        both(b, 12.6, 38.9, 0.1, 13, 39.4, front, GL);
        both(b, 12.6, 2.7, 0.1, 13.05, 38.9, 1.7, G);
        both(b, 11.6, 2.2, 0.12, 12.6, 39.4, 0.5, G);
        b.add(box(-12.6, 0, 0.1, 12.6, 2.2, 0.5, G));
        b.add(box(-12.6, 2.2, 0.16, 12.6, 2.7, 0.5, GL));
        b.add(box(-12.6, 39.4, 0.1, 12.6, 41.5, 0.5, G));
        b.add(box(-12.6, 38.9, 0.16, 12.6, 39.4, 0.5, GL));
        b.add(box(-12.6, 41, 0.5, 12.6, 41.5, 1.7, G));
        both(b, 11.4, 41, 1.7, 12.6, 41.5, front, G);
        // on the lid a pink panel, and a small gold knob with a gem
        b.add(box(-10.4, 41, 2.7, 10.4, 41.2, 14, PK));
        b.add(box(-2.4, 41.2, 5.6, 2.4, 41.7, 10.4, GL));
        b.add(box(-1.5, 41.7, 6.5, 1.5, 42.6, 9.5, G));
        b.add(box(-0.8, 42.6, 7.2, 0.8, 43.6, 8.8, GM));
        // a heart on the back, a smaller one on each side
        for (double[] r : HEART) {
            b.add(box(-r[0], 20.5 + r[1], 0.12, r[0], 20.5 + r[2], 0.5, G));
            both(b, 12.6, 20.5 + r[1] * 0.55, 8 - r[0] * 0.55, 12.95, 20.5 + r[2] * 0.55, 8 + r[0] * 0.55, G);
        }
        both(b, 0.5, 22.4, 0.12, 3.7, 23.8, 0.5, G);
        both(b, 1.6, 21.2, 0.06, 2.9, 22.8, 0.12, GL);
        for (int way = -1; way <= 1; way += 2) {
            double o = 8 + way * 1.16;
            both(b, 12.6, 21.54, o - 0.88, 12.95, 22.32, o + 0.88, G);
        }
        // the figure's little stage: a gold rim, a pink cushion
        double mid = (MirrorRoom.BACK + MirrorRoom.GLASS) * 8;
        double top = MirrorRoom.STAGE * 16;
        stage(b, mid, 7.5, 1.15, top - 1.2, G);
        stage(b, mid, 7.65, top - 1.6, top - 1.1, GL);
        stage(b, mid, 7.1, top - 1.1, top, PK);
        curtain(b, front - 0.45);
    }

    /**
     * A pink curtain inside, close behind the glass: three swags under the arch with a gold hem, and a fold hanging down
     * on each side, tied back with gold. It is over everybody's head but a tall hat's, and beside every skirt.
     */
    private static void curtain(List<Box> b, double o) {
        int folds = 21;
        double wide = 21.0 / folds;
        for (int i = 0; i < folds; i++) {
            double a = -10.5 + i * wide;
            double t = (a + wide / 2 + 10.5) / 7 % 1; // along its swag, 0 to 1
            double low = 34.4 - 2.6 * Math.sin(Math.PI * t) + 0.6 * Math.abs(i - folds / 2) / folds;
            double out = i % 2 == 0 ? 0.35 : 0;
            b.add(box(a, low + 0.5, o - 0.35 + out, a + wide, 39.6, o + out, i % 2 == 0 ? PK : GML));
            b.add(box(a, low, o - 0.4 + out, a + wide, low + 0.5, o + 0.08 + out, GL));
        }
        double[][] fall = {{9.3, 24, 34.8, PK}, {10, 14, 35, GML}, {8.6, 29, 34.6, GML}, {9.7, 11, 24, PK}};
        for (double[] f : fall) { // {from here to the side, from, to, colour}
            both(b, f[0], f[1], o - 0.8 - f[0] * 0.02, 11, f[2], o - 0.42 - f[0] * 0.02, (int) f[3]);
        }
        both(b, 9.45, 22.6, o - 1.1, 11, 23.6, o - 0.4, GL);
    }

    /** A round plate {@code r} wide each way about the figure's place, of five strips side by side. */
    private static void stage(List<Box> b, double mid, double r, double u0, double u1, int swatch) {
        b.add(box(-r * 0.4, u0, mid - r, r * 0.4, u1, mid + r, swatch));
        both(b, r * 0.4, u0, mid - r * 0.8, r * 0.75, u1, mid + r * 0.8, swatch);
        both(b, r * 0.75, u0, mid - r * 0.44, r, u1, mid + r * 0.44, swatch);
    }

    /** The gold frame: a foot, two posts, an arch, and the crown over it. */
    private static void theFrame(List<Box> b) {
        // the foot: two steps, a heart of a gem in the middle
        b.add(box(-13.8, 0, 11.6, 13.8, 1.8, 14.9, G));
        b.add(box(-13.2, 1.8, 12, 13.2, 2.7, 14.6, GL));
        both(b, 12.2, 0, 11.4, 14.2, 2.4, 15.2, GD);
        b.add(box(-0.95, 0.75, 14.9, -0.05, 1.6, 15.3, GM));
        b.add(box(0.05, 0.75, 14.9, 0.95, 1.6, 15.3, GM));
        b.add(box(-0.55, 0.3, 14.9, 0.55, 1, 15.28, GM));
        // the posts: a dark edge, a round of gold, a bright bead at the glass, a ring now and then
        both(b, 10.7, 2.7, 12.4, 13, 39, 14.4, G);
        both(b, 12.7, 2.7, 12.2, 13.5, 39, 13.8, GD);
        both(b, 10.1, 2.7, 13, 10.9, 34.4, 14.9, GL);
        for (double u : new double[]{5.4, 14.6, 23.8, 33}) {
            both(b, 10.5, u, 12.3, 13.7, u + 0.7, 15, GL);
            both(b, 10.3, u + 0.7, 12.3, 13.9, u + 1.7, 15.3, GD);
            both(b, 10.5, u + 1.7, 12.3, 13.7, u + 2.4, 15, GL);
        }
        // the arch: steps drawing in to the top, each with its bright edge
        double[][] steps = {{34.4, 35.9, 9.3}, {35.9, 37.1, 8}, {37.1, 38.1, 6.2}, {38.1, 38.9, 3.8}};
        double before = 10.1;
        for (double[] s : steps) {
            both(b, s[2] + 0.5, s[0], 12.6, 10.9, s[1] + 0.02, 14.3, G);
            both(b, s[2], s[0], 13, s[2] + 0.7, s[1] + 0.5, 14.85, GL);
            both(b, s[2] + 0.6, s[0], 13.02, before + 0.4, s[0] + 0.6, 14.83, GL);
            before = s[2];
        }
        b.add(box(-3.9, 38.9, 13, 3.9, 39.5, 14.85, GL));
        b.add(box(-13, 39, 12.4, 13, 41.2, 14.5, G));
        b.add(box(-13.7, 41.2, 12.1, 13.7, 42, 15, GL));
        // the crest: scrolls running up to a crown
        both(b, 9.2, 42, 12.8, 11.8, 42.8, 14.6, G);
        both(b, 7, 42, 12.7, 9.8, 43.6, 14.7, G);
        both(b, 8, 43.4, 12.9, 9.4, 44.3, 14.5, GD);
        both(b, 11.2, 42.6, 12.9, 12.4, 43.6, 14.5, GD);
        b.add(box(-7.2, 42, 12.6, 7.2, 42.7, 14.9, GD));
        b.add(box(-6.2, 42.7, 12.3, 6.2, 44.7, 15.1, G));
        b.add(box(-6.5, 42.7, 12.2, 6.5, 43.2, 15.3, GL));
        b.add(box(-6.4, 44.3, 12.25, 6.4, 44.75, 15.2, GL));
        for (double[] p : new double[][]{{-5.4, 1.6, 46.3}, {-2.7, 1.3, 45.8}, {0, 2, 47}, {2.7, 1.3, 45.8}, {5.4, 1.6, 46.3}}) {
            b.add(box(p[0] - p[1] / 2, 44.7, 13, p[0] + p[1] / 2, p[2] - 0.6, 14.5, G));
            b.add(box(p[0] - p[1] / 4, p[2] - 0.6, 13.2, p[0] + p[1] / 4, p[2], 14.3, GL));
        }
        both(b, 4.8, 46.2, 13.1, 6, 47.3, 14.4, GML);
        both(b, 2.2, 45.7, 13.2, 3.2, 46.6, 14.3, GM);
        b.add(box(-0.75, 46.8, 13, 0.75, 48, 14.5, GML));
        b.add(box(-1.2, 43.25, 15.1, 1.2, 44.3, 15.7, GM));
        b.add(box(-0.6, 43.7, 15.7, 0.5, 44.15, 15.8, GML));
        both(b, 2.7, 43.4, 15.1, 3.7, 44.2, 15.45, GML);
        both(b, 4.8, 43.4, 15.1, 5.6, 44.2, 15.4, RO);
        rose(b, 11.8, 39.9, 14.5, 2.3);
        rose(b, -11.8, 39.9, 14.5, 2.3);
    }

    // ---- the sheets --------------------------------------------------------------------------------------------------------

    /** The metal, the flowers and the gems: 8 x 8 squares, each with a lit upper left, a shaded lower right and a glint. */
    static int[] sheet() {
        DressArt.Tex t = new DressArt.Tex(SHEET, SHEET);
        for (int i = 0; i < SWATCHES.length; i++) {
            int c = SWATCHES[i];
            int x = i % 8 * 8;
            int y = i / 8 * 8;
            for (int v = 0; v < 8; v++) {
                for (int u = 0; u < 8; u++) {
                    double lit = u + v <= 3 ? 1.12 : u + v >= 11 ? 0.86 : u + v >= 9 ? 0.94 : 1;
                    if (i <= GD && (u + v == 6 || u + v == 5 && u % 2 == 0)) {
                        lit = 1.18; // the shine across the gold
                    }
                    t.set(x + u, y + v, CastleArt.shade(c, lit));
                }
            }
        }
        return t.px;
    }

    private static int mix(int a, int b, double k) {
        double f = Math.max(0, Math.min(1, k));
        int r = (int) Math.round((a >> 16 & 255) * (1 - f) + (b >> 16 & 255) * f);
        int g = (int) Math.round((a >> 8 & 255) * (1 - f) + (b >> 8 & 255) * f);
        int l = (int) Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | l;
    }

    /** The silver behind the figure, the painted back, and the sides. */
    static int[] panels() {
        DressArt.Tex t = new DressArt.Tex(SHEET, SHEET);
        t.fill(0, 0, SHEET, SHEET, CREAM);
        for (int[] r : new int[][]{INSIDE, WALL}) {
            for (int y = 0; y < r[3]; y++) {
                for (int x = 0; x < r[2]; x++) {
                    int c = mix(0xE6EEFB, 0xB4C3E4, (double) y / r[3]);
                    int slant = Math.floorMod(x * 2 + y, 34);
                    if (slant < 7 || slant > 10 && slant < 13) {
                        c = mix(c, 0xFFFFFF, 0.28); // light falling across it
                    }
                    int edge = Math.min(Math.min(x, r[2] - 1 - x), y);
                    if (edge < 2) {
                        c = mix(c, 0x8E9CC8, edge == 0 ? 0.3 : 0.14);
                    }
                    t.set(r[0] + x, r[1] + y, c);
                }
            }
        }
        frame(t, BACK);
        frame(t, SIDE);
        // a pink heart over and one under the gold one that stands out in the middle of the back
        heart(t, BACK[0] + 12, 9, 2, PINK, GEM_LIGHT);
        heart(t, BACK[0] + 12, 31, 2, PINK, GEM_LIGHT);
        return t.px;
    }

    /** A panel's moulding: a soft edge, a pink line inside it, a gold dot in each corner. */
    private static void frame(DressArt.Tex t, int[] r) {
        for (int y = 0; y < r[3]; y++) {
            for (int x = 0; x < r[2]; x++) {
                int edge = Math.min(Math.min(x, r[2] - 1 - x), Math.min(y, r[3] - 1 - y));
                int c = edge == 0 ? CREAM_DARK : edge == 2 ? PINK : edge == 3 ? CREAM_DARK : CREAM;
                t.set(r[0] + x, r[1] + y, c);
            }
        }
        for (int[] at : new int[][]{{2, 2}, {r[2] - 3, 2}, {2, r[3] - 3}, {r[2] - 3, r[3] - 3}}) {
            t.set(r[0] + at[0], r[1] + at[1], GOLD);
        }
    }

    private static void heart(DressArt.Tex t, int cx, int cy, int r, int colour, int light) {
        for (int y = -r; y <= r + 1; y++) {
            for (int x = -r - 1; x <= r + 1; x++) {
                double u = x / (r + 0.6);
                double v = -(y - 0.3) / (r + 0.4);
                double k = u * u + v * v - 0.62;
                if (k * k * k - u * u * v * v * v <= 0) {
                    double shine = Math.hypot(x + r * 0.55, y + r * 0.45);
                    t.set(cx + x, cy + y, shine < r * 0.32 ? light : colour);
                }
            }
        }
    }

    /** The glass: hardly there, with two slanting shines and a few sparkles. The one sheet that is see-through. */
    static int[] glass() {
        int[] px = new int[SHEET * SHEET];
        for (int y = 0; y < PANE[3]; y++) {
            for (int x = 0; x < PANE[2]; x++) {
                int slant = x + y / 2;
                int alpha = slant >= 13 && slant < 20 ? 62 : slant >= 23 && slant < 26 ? 46 : slant >= 52 && slant < 58 ? 40 : 16;
                px[y * SHEET + x] = alpha << 24 | (alpha > 16 ? 0xFFFFFF : 0xCFE6FF);
            }
        }
        for (int[] s : new int[][]{{33, 12}, {8, 47}, {35, 52}}) { // sparkles
            for (int d = -2; d <= 2; d++) {
                int a = d == 0 ? 210 : Math.abs(d) == 1 ? 130 : 60;
                px[s[1] * SHEET + s[0] + d] = a << 24 | 0xFFFFFF;
                px[(s[1] + d) * SHEET + s[0]] = a << 24 | 0xFFFFFF;
            }
        }
        return px;
    }

    // ---- the model ---------------------------------------------------------------------------------------------------------

    private static String num(double d) {
        String s = String.format(Locale.ROOT, "%.3f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.equals("-0") ? "0" : s;
    }

    /** A box's place in the model: {x0, y0, z0, x1, y1, z1}; its front is its north side, its middle (8, 8, 8). */
    static double[] place(Box b) {
        double z = 8 + MIDDLE_OUT * 16;
        double y = 8 - MIDDLE_UP * 16;
        return new double[]{8 + b.a0(), y + b.u0(), z - b.o1(), 8 + b.a1(), y + b.u1(), z - b.o0()};
    }

    static String json() {
        StringBuilder el = new StringBuilder();
        for (Box b : boxes()) {
            double[] p = place(b);
            StringBuilder faces = new StringBuilder();
            for (int i = 0; i < SIDES.length; i++) {
                Face f = b.faces()[i];
                if (f == null) {
                    continue;
                }
                double k = 16.0 / SHEET;
                faces.append(faces.length() == 0 ? "" : ",").append('"').append(SIDES[i]).append("\":{\"uv\":[")
                        .append(num(f.x() * k)).append(',').append(num(f.y() * k)).append(',')
                        .append(num((f.x() + f.w()) * k)).append(',').append(num((f.y() + f.h()) * k))
                        .append("],\"texture\":\"#").append(key(f.sheet())).append("\"}");
            }
            el.append(el.length() == 0 ? "" : ",").append("{\"from\":[").append(num(p[0])).append(',').append(num(p[1]))
                    .append(',').append(num(p[2])).append("],\"to\":[").append(num(p[3])).append(',').append(num(p[4]))
                    .append(',').append(num(p[5])).append("],\"faces\":{").append(faces).append("}}");
        }
        String at = ClubModels.NS + ":block/" + DressArt.DIR + "/";
        return "{\"textures\":{\"particle\":\"" + at + NAME + "\",\"m\":\"" + at + NAME + "\",\"p\":\"" + at + PANELS
                + "\",\"g\":\"" + at + GLASS + "\"},\"elements\":[" + el + "]}\n";
    }

    private static String key(String sheet) {
        return sheet.equals(PANELS) ? "p" : sheet.equals(GLASS) ? "g" : "m";
    }
}
