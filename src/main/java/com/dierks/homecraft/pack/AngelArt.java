package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.WardrobePage;
import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * What a snow angel is drawn with ({@code angel}):
 *
 * <ul>
 *   <li><b>The figure that lies in the snow</b>, in anybody's own skin: a model for each {@link Limb}, made of one small
 *   square for each pixel of a skin, every square with a tint of its own. The server puts the colours into the item
 *   ({@code custom_model_data}, {@code angel.SkinTints}), in the order of {@link #cells}: so any skin works, and the pack
 *   is never built again for one.</li>
 *   <li><b>The print</b>: a half-clear blue picture, so it takes the light the snow has, and a low white rim round it. It
 *   grows in three stages while the arms sweep; a dress leaves a wider skirt; an old one, snowed on, is fainter.</li>
 *   <li><b>The heart</b> between two of them.</li>
 *   <li><b>A dress's skirt spread flat</b> over the figure's legs: the round one's sides are dark on somebody who lies.</li>
 * </ul>
 *
 * <p>An owner's file at the same path, or an item definition of the same name, replaces any of it. Pure: no server.
 */
public final class AngelArt {

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";
    private static final String DIR = "angel";

    /**
     * A part of the body, as the game's own player has it: how many pixels wide, high and deep, and where its box begins
     * from its joint ({@code x} to the person's own right, {@code y} up, {@code z} to the back).
     */
    public enum Limb {
        HEAD("angel_head", 8, 8, 8, -4, 0, -4),
        BODY("angel_body", 8, 12, 4, -4, -12, -2),
        /** The arms, four wide or (a slim skin's) three. */
        ARM_RIGHT("angel_arm_right", 4, 12, 4, -1, -10, -2),
        ARM_LEFT("angel_arm_left", 4, 12, 4, -3, -10, -2),
        ARM_RIGHT_SLIM("angel_arm_right_slim", 3, 12, 4, -1, -10, -2),
        ARM_LEFT_SLIM("angel_arm_left_slim", 3, 12, 4, -2, -10, -2),
        LEG("angel_leg", 4, 12, 4, -2, -12, -2),
        // the same cut at the elbow and at the knee, for whoever does an emote ({@link EmoteArt}). Both halves have the two
        // rows round the joint: they fill the corner of a bent one, and lie in the same place in a straight one
        UPPER_RIGHT("emote_upper_right", ARM_RIGHT, 0, 6, -1, -4),
        UPPER_LEFT("emote_upper_left", ARM_LEFT, 0, 6, -3, -4),
        UPPER_RIGHT_SLIM("emote_upper_right_slim", ARM_RIGHT_SLIM, 0, 6, -1, -4),
        UPPER_LEFT_SLIM("emote_upper_left_slim", ARM_LEFT_SLIM, 0, 6, -2, -4),
        LOWER_ARM("emote_lower_arm", ARM_RIGHT, 4, 8, -2, -6),
        LOWER_ARM_SLIM("emote_lower_arm_slim", ARM_RIGHT_SLIM, 4, 8, -1.5, -6),
        THIGH("emote_thigh", LEG, 0, 6, -2, -6),
        SHIN("emote_shin", LEG, 4, 8, -2, -6);

        private final String model;
        public final int wide;
        public final int high;
        public final int deep;
        final double x;
        final double y;
        final double z;
        /** The whole limb this is a half of (or null), and which of its rows is this one's first. */
        public final Limb whole;
        public final int from;

        Limb(String model, int wide, int high, int deep, double x, double y, double z) {
            this(model, wide, high, deep, x, y, z, null, 0);
        }

        Limb(String model, Limb whole, int from, int high, double x, double y) {
            this(model, whole.wide, high, whole.deep, x, y, whole.z, whole, from);
        }

        Limb(String model, int wide, int high, int deep, double x, double y, double z, Limb whole, int from) {
            this.model = model;
            this.wide = wide;
            this.high = high;
            this.deep = deep;
            this.x = x;
            this.y = y;
            this.z = z;
            this.whole = whole;
            this.from = from;
        }

        /** Those that aren't cut. */
        static List<Limb> wholes() {
            return java.util.Arrays.stream(values()).filter(l -> l.whole == null).toList();
        }

        /** Its model's name ({@code hcm:<name>}). */
        public String model() {
            return model;
        }
    }

    /** A side of a limb, in the order of the tints. */
    public enum Side { FRONT, BACK, RIGHT, LEFT, TOP, BOTTOM }

    /** One pixel of a limb: its side, and where on that side as a skin's picture has it (from the upper left). */
    public record Cell(Side side, int u, int v) {
    }

    /** Every pixel of a limb, in the order its tints are numbered. */
    public static List<Cell> cells(Limb l) {
        List<Cell> out = new ArrayList<>();
        for (Side s : Side.values()) {
            int w = s == Side.RIGHT || s == Side.LEFT ? l.deep : l.wide;
            int h = s == Side.TOP || s == Side.BOTTOM ? l.deep : l.high;
            for (int v = 0; v < h; v++) {
                for (int u = 0; u < w; u++) {
                    out.add(new Cell(s, u, v));
                }
            }
        }
        return out;
    }

    // ---- the print's names ---------------------------------------------------------------------------------------------

    /** The stages it grows in: the lying place, half swept, and whole. */
    public static final int STAGES = 3;
    public static final String HEART = "angel_heart";
    /**
     * A picture is this many dots square, 32 to a block at the usual size, and so this many blocks wide. (Sixteens only: a
     * picture of any other size takes the far-off sharpness of every block in the game down with it.)
     */
    static final int DOTS = 80;
    private static final double PER_BLOCK = 32;
    public static final double WIDE = DOTS / PER_BLOCK;
    /** How far up from the picture's lower edge the heels are (blocks). */
    public static final double HEELS = 0.245;

    /** The print's model at a stage; a dress is wider only once it is whole. */
    public static String print(int stage, boolean dress) {
        int s = Math.max(1, Math.min(STAGES, stage));
        return "angel_print_" + s + (dress && s == STAGES ? "_dress" : "");
    }

    /** The whole print, snowed on. */
    public static String faint(boolean dress) {
        return "angel_print_old" + (dress ? "_dress" : "");
    }

    /** The flat skirt over the legs of somebody who lies there in a dress ({@code skirt_blue} standing). */
    public static String spread(String skirt) {
        return "angel_" + skirt;
    }

    private static List<Piece> dresses() {
        return DressCatalog.of(Piece.Kind.DRESS, WardrobePage.PRINCESS);
    }

    /** Every model name here. */
    public static List<String> names() {
        List<String> out = new ArrayList<>();
        for (Piece p : dresses()) {
            out.add(spread(SkirtArt.name(p.id())));
        }
        for (Limb l : Limb.wholes()) {
            out.add(l.model);
        }
        for (int s = 1; s <= STAGES; s++) {
            out.add(print(s, false));
        }
        out.addAll(List.of(print(STAGES, true), faint(false), faint(true), HEART));
        return out;
    }

    private AngelArt() {
    }

    // ---- the limbs' models ---------------------------------------------------------------------------------------------

    /** A limb's model: a square for each {@link #cells pixel}, its joint in the model's middle. */
    static String limb(Limb l) {
        StringBuilder b = new StringBuilder("{\"textures\":{\"t\":\"" + texture("white") + "\",\"particle\":\""
                + texture("white") + "\"},\"elements\":[");
        double x0 = 8 + l.x;
        double y0 = 8 + l.y;
        double z0 = 8 + l.z;
        double x1 = x0 + l.wide;
        double y1 = y0 + l.high;
        double z1 = z0 + l.deep;
        int n = 0;
        for (Cell c : cells(l)) {
            int u = c.u();
            int v = c.v();
            double[] q = switch (c.side()) { // {from, to}: a flat square of one pixel
                case FRONT -> new double[]{x1 - u - 1, y1 - v - 1, z0, x1 - u, y1 - v, z0}; // the picture's left is their right
                case BACK -> new double[]{x0 + u, y1 - v - 1, z1, x0 + u + 1, y1 - v, z1};
                case RIGHT -> new double[]{x1, y1 - v - 1, z1 - u - 1, x1, y1 - v, z1 - u}; // its last column is at the front
                case LEFT -> new double[]{x0, y1 - v - 1, z0 + u, x0, y1 - v, z0 + u + 1};
                case TOP -> new double[]{x1 - u - 1, y1, z1 - v - 1, x1 - u, y1, z1 - v}; // its last row is at the front
                case BOTTOM -> new double[]{x1 - u - 1, y0, z1 - v - 1, x1 - u, y0, z1 - v};
            };
            String face = switch (c.side()) {
                case FRONT -> "north";
                case BACK -> "south";
                case RIGHT -> "east";
                case LEFT -> "west";
                case TOP -> "up";
                case BOTTOM -> "down";
            };
            b.append(n == 0 ? "" : ",").append("{\"from\":[").append(num(q[0])).append(',').append(num(q[1])).append(',').append(num(q[2]))
                    .append("],\"to\":[").append(num(q[3])).append(',').append(num(q[4])).append(',').append(num(q[5]))
                    .append("],\"faces\":{\"").append(face)
                    .append("\":{\"uv\":[0,0,16,16],\"texture\":\"#t\",\"tintindex\":").append(n).append("}}}");
            n++;
        }
        return b.append("]}\n").toString();
    }

    /** A limb's item definition: as many tints as it has pixels, each read from the item. */
    static String limbItem(Limb l) {
        return "{\"model\":" + tinted(l, model(l.model)) + "}\n";
    }

    /** A limb's model with its tints, as a part of an item definition. */
    static String tinted(Limb l, String model) {
        StringBuilder b = new StringBuilder("{\"type\":\"minecraft:model\",\"model\":\"" + model + "\",\"tints\":[");
        int n = cells(l).size();
        for (int i = 0; i < n; i++) {
            b.append(i == 0 ? "" : ",").append("{\"type\":\"minecraft:custom_model_data\",\"index\":").append(i)
                    .append(",\"default\":-1}");
        }
        return b.append("]}").toString();
    }

    // ---- the print's shape ---------------------------------------------------------------------------------------------

    /**
     * How far outside the angel a place is, in blocks at the usual size (below 0: inside).
     *
     * @param x to the right of the middle line, seen from above with the head at the top
     * @param y up from the heels
     */
    public static double outside(double x, double y, int stage, boolean dress) {
        double d = Math.hypot(x, y - 1.63) - 0.25; // the head
        d = Math.min(d, Math.hypot(x, y - Math.max(0.72, Math.min(1.28, y))) - 0.245); // the body
        double ax = Math.abs(x);
        // a wing: what an arm sweeps from the shoulder, its tips like feathers
        double wx = ax - 0.20;
        double wy = y - 1.27;
        double a = angle(wx, wy);
        double q = Math.hypot(wx, wy);
        double to = stage == 1 ? 60 : stage == 2 ? 92 : 126;
        double r = 0.765 + 0.045 * Math.abs(Math.sin(Math.toRadians((a - 16) * 180 / 17)))
                - 0.10 * sq(Math.max(0, (a - 95) / 31));
        d = Math.min(d, slice(q, r, Math.max(16 - a, a - to)));
        // the skirt: what a leg sweeps from the hip
        double sx = ax - 0.05;
        double sy = y - 0.80;
        a = angle(sx, sy);
        q = Math.hypot(sx, sy);
        to = stage == 1 ? 14 : stage == 2 ? 22 : dress ? 40 : 30;
        r = 0.78 + 0.03 * Math.abs(Math.sin(Math.toRadians(a * 180 / 15)));
        return Math.min(d, slice(q, r, Math.max(-8 - a, a - to)));
    }

    /** From straight down (0) over straight out (90) to straight up (180). */
    private static double angle(double x, double y) {
        return Math.toDegrees(Math.atan2(x, -y));
    }

    private static double sq(double v) {
        return v * v;
    }

    /** How far outside a slice of a disc: {@code q} from its middle, {@code off} degrees past its nearer side. */
    private static double slice(double q, double r, double off) {
        return Math.max(q - r, off > 0 ? q * Math.sin(Math.toRadians(Math.min(90, off))) : -0.2);
    }

    /** {@link #outside} for each dot of the picture, row by row. */
    private static double[] field(int stage, boolean dress) {
        double[] f = new double[DOTS * DOTS];
        for (int j = 0; j < DOTS; j++) {
            for (int i = 0; i < DOTS; i++) {
                f[j * DOTS + i] = outside((i + 0.5 - DOTS / 2.0) / PER_BLOCK, (DOTS - j - 0.5) / PER_BLOCK - HEELS, stage,
                        dress);
            }
        }
        return f;
    }

    // ---- its picture ---------------------------------------------------------------------------------------------------

    private static int argb(int rgb, double alpha) {
        return (int) Math.round(255 * Math.max(0, Math.min(1, alpha))) << 24 | rgb;
    }

    private static final int[][] SPARKLES = {{24, 34}, {56, 26}, {40, 56}, {16, 26}, {64, 38}, {34, 66}, {50, 64}};

    /** The print's picture: blue and half clear over the snow itself; {@code strong} is how deep it looks (1 is soft). */
    static int[] picture(int stage, boolean dress, double strong, boolean sparkles) {
        double[] f = field(stage, dress);
        int[] px = new int[DOTS * DOTS];
        for (int j = 0; j < DOTS; j++) {
            for (int i = 0; i < DOTS; i++) {
                double v = f[j * DOTS + i];
                if (v < 0) {
                    px[j * DOTS + i] = inside(f, i, j, v, strong);
                } else if (v < 0.035) {
                    px[j * DOTS + i] = argb(0xFFFFFF, 0.92 * Math.min(1, strong)); // the pushed-up edge
                } else if (v < 0.11) {
                    px[j * DOTS + i] = argb(0x96B4DE, (v < 0.075 ? 0.20 : 0.08) * strong); // and its shade
                }
            }
        }
        if (sparkles) {
            for (int[] s : SPARKLES) {
                if (f[s[1] * DOTS + s[0]] < 0) {
                    px[s[1] * DOTS + s[0]] = 0xFFFFFFFF;
                    for (int[] q : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        px[(s[1] + q[1]) * DOTS + s[0] + q[0]] = argb(0xEBF6FF, 0.78);
                    }
                }
            }
        }
        return px;
    }

    /** A dot in the angel: light from the upper left, so the wall there throws shade and the one across catches light. */
    private static int inside(double[] f, int i, int j, double v, double strong) {
        double alpha = 0.30 + 0.16 * Math.min(1, -v / 0.10);
        int c = 0x789ED6;
        if (f[Math.max(0, j - 3) * DOTS + Math.max(0, i - 3)] > 0) {
            alpha = 0.62;
            c = 0x6288C8;
        } else if (f[Math.min(DOTS - 1, j + 3) * DOTS + Math.min(DOTS - 1, i + 3)] > 0) {
            alpha = 0.16;
            c = 0x96BAE6;
        }
        double x = Math.abs((i + 0.5 - DOTS / 2.0) / PER_BLOCK);
        double y = (DOTS - j - 0.5) / PER_BLOCK - HEELS;
        // feathers: soft rays from the shoulder, and a row across them
        double a = angle(x - 0.20, y - 1.27);
        double q = Math.hypot(x - 0.20, y - 1.27);
        if (q > 0.22 && x > 0.22 && y > 0.62 && a > 18 && a < 125) {
            double k = (a - 18) / 17 % 1;
            alpha += k < 0.16 ? 0.17 : 0;
            alpha += Math.abs(q - 0.52 - 0.03 * Math.sin(k * Math.PI)) < 0.022 ? 0.13 : 0;
        }
        // folds from the hip
        a = angle(x - 0.05, y - 0.80);
        q = Math.hypot(x - 0.05, y - 0.80);
        if (y < 0.62 && q > 0.25 && a > 5 && a / 15 % 1 < 0.15) {
            alpha += 0.13;
        }
        if (Math.hypot(x, y - 1.63) < 0.25) {
            alpha += 0.05;
        }
        return argb(c, Math.min(0.85, alpha * strong));
    }

    /** A little unevenness, always the same: 0 to 1. */
    private static double speck(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1274126177;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 1023) / 1023.0;
    }

    /** The snow pushed up along the edge: low boxes, white on top and pale blue at the sides. */
    private static final double RIM = 0.13;

    /** One box of the rim: {x0, z0, x1, z1} in dots, and how high (model units). */
    record Lump(int x0, int z0, int x1, int z1, double high) {
    }

    /** The rim's boxes: every dot within a hair of the edge, gathered into as few boxes as go. */
    static List<Lump> rim(int stage, boolean dress) {
        double[] f = field(stage, dress);
        boolean[] open = new boolean[DOTS * DOTS];
        for (int i = 0; i < f.length; i++) {
            open[i] = f[i] >= 0 && f[i] < 0.05;
        }
        List<Lump> out = new ArrayList<>();
        for (int j = 0; j < DOTS; j++) {
            for (int i = 0; i < DOTS; i++) {
                if (!open[j * DOTS + i]) {
                    continue;
                }
                int k = i;
                while (k < DOTS && open[j * DOTS + k]) {
                    k++;
                }
                int e = j + 1;
                while (e < DOTS && whole(open, i, k, e)) {
                    e++;
                }
                for (int b = j; b < e; b++) {
                    for (int a = i; a < k; a++) {
                        open[b * DOTS + a] = false;
                    }
                }
                out.add(new Lump(i, j, k, e, RIM * (0.75 + 0.5 * speck(i, j, 2))));
            }
        }
        return out;
    }

    private static boolean whole(boolean[] open, int from, int to, int row) {
        for (int i = from; i < to; i++) {
            if (!open[row * DOTS + i]) {
                return false;
            }
        }
        return true;
    }

    /** The rim's white, with a hair of blue in it. */
    private static int[] white() {
        int[] px = new int[16 * 16];
        for (int i = 0; i < px.length; i++) {
            double g = speck(i % 16, i / 16, 5);
            px[i] = 0xFF0000FF | 248 + (int) (6 * g) << 16 | 252 + (int) (3 * g) << 8;
        }
        return px;
    }

    private static final int HEART_DOTS = 32;
    /** How wide the heart's picture is beside two angels of the usual size (blocks). */
    public static final double HEART_WIDE = 1.0;

    /** The heart: pink, pressed into the snow as the angels are. */
    static int[] heart() {
        int n = HEART_DOTS;
        int[] px = new int[n * n];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                int c = 0;
                if (heart(i, j, 1)) {
                    c = !heart(Math.max(0, i - 3), Math.max(0, j - 3), 1) ? argb(0xD65482, 0.84)
                            : !heart(Math.min(n - 1, i + 3), Math.min(n - 1, j + 3), 1) ? argb(0xFFB0CC, 0.67)
                            : argb(0xF078A0, 0.75);
                } else if (heart(i, j, 1.16)) {
                    c = argb(0xFFFFFF, 0.92);
                } else if (heart(i, j, 1.34)) {
                    c = argb(0x96B4DE, 0.2);
                }
                px[j * n + i] = c;
            }
        }
        for (int[] s : new int[][]{{9, 11}, {10, 10}, {9, 10}, {11, 9}, {10, 9}, {10, 11}}) {
            px[s[1] * n + s[0]] = argb(0xFFFFFF, 0.92); // a glint
        }
        return px;
    }

    private static boolean heart(int i, int j, double grown) {
        double r = HEART_DOTS * 0.325 * grown;
        double x = (i + 0.5 - HEART_DOTS / 2.0) / r;
        double y = -(j + 0.5 - HEART_DOTS * 0.54) / r;
        double k = x * x + y * y - 1;
        return k * k * k - x * x * y * y * y < 0;
    }

    // ---- the files -----------------------------------------------------------------------------------------------------

    /** {@code hcm:block/angel/<name>}: on 26.x a model's boxes read the block atlas. */
    private static String texture(String name) {
        return NS + ":block/" + DIR + "/" + name;
    }

    static String texturePath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    private static String model(String name) {
        return NS + ":item/" + DIR + "/" + name;
    }

    static String modelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    private static String num(double v) {
        String s = String.format(Locale.ROOT, "%.3f", v);
        return s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
    }

    /** A picture lying flat in the middle of its block, with a rim (or none) standing on it. */
    static String flat(String picture, List<Lump> rim) {
        StringBuilder b = new StringBuilder("{\"textures\":{\"t\":\"" + texture(picture) + "\",\"particle\":\""
                + texture("rim") + "\",\"w\":\"" + texture("rim") + "\",\"s\":\"" + texture("rim_side") + "\"},\"elements\":["
                + "{\"from\":[0,8,0],\"to\":[16,8,16],\"faces\":{\"up\":{\"uv\":[0,0,16,16],\"texture\":\"#t\"}}}");
        double k = 16.0 / DOTS;
        for (Lump l : rim) {
            int w = Math.min(16, l.x1() - l.x0());
            String side = "{\"uv\":[0,0," + w + ",1],\"texture\":\"#s\"}";
            b.append(",{\"from\":[").append(num(l.x0() * k)).append(",8,").append(num(l.z0() * k)).append("],\"to\":[")
                    .append(num(l.x1() * k)).append(',').append(num(8 + l.high())).append(',').append(num(l.z1() * k))
                    .append("],\"faces\":{\"up\":{\"uv\":[0,0,").append(w).append(',').append(Math.min(16, l.z1() - l.z0()))
                    .append("],\"texture\":\"#w\"}");
            for (String s : new String[]{"north", "south", "east", "west"}) {
                b.append(",\"").append(s).append("\":").append(side);
            }
            b.append("}}");
        }
        return b.append("]}\n").toString();
    }

    /** The flat skirt's sides hang down from here (pixels from the middle), this steeply (degrees), to the snow beside the legs. */
    private static final double FOLD = 7;
    private static final int HANGS = 40;

    /** The flat skirt: a picture facing to the front, the middle of the waist in the model's middle, its sides bent back. */
    static String skirt(String picture) {
        double w = SkirtArt.FLAT_W / SkirtArt.PER_UNIT / 2;
        StringBuilder b = new StringBuilder("{\"textures\":{\"t\":\"" + texture(picture) + "\",\"particle\":\""
                + texture(picture) + "\"},\"elements\":[");
        for (int side = -1; side <= 1; side++) {
            double from = side < 0 ? -w : side == 0 ? -FOLD : FOLD;
            double to = side < 0 ? -FOLD : side == 0 ? FOLD : w;
            b.append(side < 0 ? "" : ",").append("{\"from\":[").append(num(8 + from)).append(',')
                    .append(num(8 - SkirtArt.FLAT_H / SkirtArt.PER_UNIT)).append(",8],\"to\":[").append(num(8 + to)).append(",8,8],");
            if (side != 0) {
                b.append("\"rotation\":{\"origin\":[").append(num(8 + side * FOLD)).append(",8,8],\"axis\":\"y\",\"angle\":")
                        .append(-side * HANGS).append("},");
            }
            b.append("\"faces\":{\"north\":{\"uv\":[").append(num((w - to) / w * 8)).append(",0,").append(num((w - from) / w * 8))
                    .append(",16],\"texture\":\"#t\"}}}");
        }
        return b.append("]}\n").toString();
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static void add(List<PackFile> out, String name, String item, String model) {
        out.add(new PackFile(ClubModels.itemPath(name), utf8(item), name, What.NAME));
        out.add(new PackFile(modelPath(name), utf8(model), name, What.PATH));
    }

    private static void add(List<PackFile> out, String name, int[] px, int dots, List<Lump> rim) {
        add(out, name, "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model(name) + "\"}}\n", flat(name, rim));
        out.add(new PackFile(texturePath(name), DressArt.png(px, dots, dots), name, What.PATH));
    }

    /** How deep the print looks: a new one, and one that was snowed on. */
    private static final double DEEP = 1.35;
    private static final double FAINT = 0.55;

    private static volatile List<PackFile> all;

    private static List<PackFile> all() {
        List<PackFile> a = all;
        if (a != null) {
            return a;
        }
        List<PackFile> out = new ArrayList<>();
        int[] solid = new int[16 * 16];
        java.util.Arrays.fill(solid, 0xFFFFFFFF);
        out.add(new PackFile(texturePath("white"), DressArt.png(solid, 16, 16), null, What.PATH));
        out.add(new PackFile(texturePath("rim"), DressArt.png(white(), 16, 16), null, What.PATH));
        int[] pale = new int[16 * 16];
        java.util.Arrays.fill(pale, 0xFFCDE4FF);
        out.add(new PackFile(texturePath("rim_side"), DressArt.png(pale, 16, 16), null, What.PATH));
        for (Limb l : Limb.wholes()) {
            add(out, l.model, limbItem(l), limb(l));
        }
        for (int s = 1; s < STAGES; s++) { // still growing, and half under whoever makes it: no rim yet
            add(out, print(s, false), picture(s, false, DEEP, true), DOTS, List.of());
        }
        for (boolean dress : new boolean[]{false, true}) {
            add(out, print(STAGES, dress), picture(STAGES, dress, DEEP, true), DOTS, rim(STAGES, dress));
            add(out, faint(dress), picture(STAGES, dress, FAINT, false), DOTS, List.of());
        }
        add(out, HEART, heart(), HEART_DOTS, List.of());
        for (Piece p : dresses()) {
            String name = spread(SkirtArt.name(p.id()));
            add(out, name, "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model(name) + "\"}}\n", skirt(name));
            out.add(new PackFile(texturePath(name), DressArt.png(SkirtArt.spread(p), SkirtArt.FLAT_W, SkirtArt.FLAT_H), name,
                    What.PATH));
        }
        a = Collections.unmodifiableList(out);
        all = a;
        return a;
    }

    /** The files here a drop-in source replaces by path (as {@link DressArt#repaintedBy}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = new TreeSet<>();
        for (PackFile f : all()) {
            if (f.what() == What.PATH) {
                mine.add(f.path());
            }
        }
        Set<String> out = new TreeSet<>();
        for (String raw : paths) {
            String p = raw.replace('\\', '/');
            int at = p.indexOf(ROOT);
            if (at == 0 || at > 0 && p.charAt(at - 1) == '/') {
                String tail = p.substring(at);
                if (mine.contains(tail)) {
                    out.add(tail);
                }
            }
        }
        return out;
    }

    /** These files by path: none of a name in {@code owners}, and none whose path is in {@code repainted}. */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : all()) {
            if (!(f.name() != null && owners != null && owners.contains(f.name()))
                    && !(f.what() == What.PATH && repainted != null && repainted.contains(f.path()))) {
                out.put(f.path(), f.bytes());
            }
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        List<String> out = new ArrayList<>();
        for (PackFile f : all()) {
            if (!kept.contains(f.path())) {
                out.add(f.path());
            }
        }
        return out;
    }
}
