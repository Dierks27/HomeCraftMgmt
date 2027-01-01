package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.ellipse;
import static com.dierks.homecraft.pack.Paint.line;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The unicorn's wings and the Rainbow Dye, a part of {@link DressArt}'s.
 *
 * <ul>
 *   <li><b>A wing</b> is a box model of feathers in rows, as a bird has them: a downy arm, two rows of small feathers over
 *   it, a row of larger ones, and the long flight feathers fanned out behind. The left and the right one are each
 *   other's reflection. Its shoulder is the model's middle, so whoever hangs it on a horse turns it about there.</li>
 *   <li><b>Three pictures, one shape.</b> {@code hcm:unicorn_wing_left} is painted in greys and takes its colours from the
 *   item itself ({@code custom_model_data}: {@link #SHADES} of them, from the shoulder to the tips), so sixteen dyes are
 *   one model; {@code hcm:unicorn_wing_pearl_left}, the wings it has before any dye, is white with a soft shimmer that
 *   wanders; {@code hcm:unicorn_wing_rainbow_left} has every row in its own colour from red to violet, and the colours
 *   move slowly outward. Those two are animated textures: the game turns them by itself, for nothing.</li>
 *   <li><b>{@code hcm:rainbow_dye}</b>: a little heap of dye in six colours.</li>
 * </ul>
 */
public final class WingArt {

    /** The wings' model names, each with {@code _left} or {@code _right} after it. */
    public static final String DYED = "unicorn_wing";
    public static final String PEARL = "unicorn_wing_pearl";
    public static final String RAINBOW = "unicorn_wing_rainbow";
    /** The Rainbow Dye's model name. */
    public static final String DYE = "rainbow_dye";

    /** The colours a dyed wing takes from its item, in this order: the shoulder's, the next two rows', the long feathers'
     * and their tips'. */
    public static final int SHADES = 5;

    /** The model is this much smaller than the wing, so that a whole wing has room in it: a display makes it this again. */
    public static final float SCALE = 1.6f;

    /** A sheet is this many pixels square, and an animated one has this many of them. */
    static final int SHEET = 32;
    static final int FRAMES = 12;
    /** An animated sheet shows each of its pictures for this long (ticks), one melting into the next. */
    static final int FRAME_TICKS = 10;

    private WingArt() {
    }

    /** Every model name here. */
    static List<String> names() {
        List<String> out = new ArrayList<>();
        for (String kind : List.of(DYED, PEARL, RAINBOW)) {
            out.add(kind + "_left");
            out.add(kind + "_right");
        }
        return out;
    }

    // ---- the shape ---------------------------------------------------------------------------------------------------

    /** A feather's or the arm's part of the sheet (pixels), and the shade it takes. */
    private enum Row {
        ARM(24, 0, 30, 16, 1), FIRST(16, 16, 24, 24, 0), SECOND(16, 0, 24, 16, 1), THIRD(8, 0, 16, 22, 2),
        LONG(0, 0, 8, 22, 3), TIP(0, 22, 8, 32, 4);

        final int u0;
        final int v0;
        final int u1;
        final int v1;
        final int shade;

        Row(int u0, int v0, int u1, int v1, int shade) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            this.shade = shade;
        }
    }

    /** Where the arm goes, from the shoulder: outward, up, forward (blocks). */
    private static final double[] SHOULDER = {0, 0, 0};
    private static final double[] WRIST = {0.98, 0.30, 0.44};
    private static final double[] HAND = {1.56, 0.40, 0.40};

    /** One feather: where it grows, which way (degrees behind straight outward, and how far it droops), how large. */
    private record Feather(double[] root, double back, double droop, double length, double wide) {
    }

    /** The long feathers, the outermost first. */
    private static List<Feather> feathers() {
        List<Feather> out = new ArrayList<>();
        int hand = 8;
        for (int i = 0; i < hand; i++) {
            double t = i / (double) (hand - 1);
            out.add(new Feather(between(HAND, WRIST, t), 14 + 62 * Math.pow(t, 0.9), 4 + 5 * t,
                    1.32 + 0.16 * Math.sin(Math.PI * Math.min(1, t * 1.3)) - 0.22 * t, 0.30));
        }
        int arm = 7;
        for (int i = 0; i <= arm; i++) { // the first right at the wrist, or there is a slit to see through
            double t = i / (double) arm;
            out.add(new Feather(between(WRIST, SHOULDER, t * 0.94), 80 + 18 * t, 10 + 8 * t, 1.12 - 0.42 * t, 0.29));
        }
        return out;
    }

    private static double[] between(double[] a, double[] b, double t) {
        return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    /** The wing's boxes as JSON: {@code side} 1 for the left one, -1 for the right. */
    private static String elements(int side) {
        StringBuilder b = new StringBuilder();
        List<Feather> all = feathers();
        for (int i = 0; i < all.size(); i++) {
            Feather f = all.get(i);
            double lift = -0.004 * i; // each a hair's breadth under the one before
            double tip = 0.31;
            plane(b, side, f, 0, 1 - tip, lift, 1, Row.LONG);
            plane(b, side, f, 1 - tip, 1, lift, 1, Row.TIP);
            for (int face : new int[]{1, -1}) { // the rows over them, on the back of the wing and under it
                plane(b, side, f, 0.10, 0.56, lift * 0.5 + face * 0.045, 1.04, Row.THIRD);
                plane(b, side, f, 0.10, 0.36, lift * 0.3 + face * 0.075, 1.04, Row.SECOND);
                plane(b, side, f, 0.10, 0.23, lift * 0.2 + face * 0.10, 1.04, Row.FIRST);
            }
        }
        bone(b, side, SHOULDER, WRIST, 0.13);
        bone(b, side, WRIST, HAND, 0.11);
        return b.toString();
    }

    /** A flat piece of a feather, from {@code from} to {@code to} of its length, {@code lift} over it. */
    private static void plane(StringBuilder b, int side, Feather f, double from, double to, double lift, double wider,
                              Row row) {
        double back = Math.toRadians(f.back());
        double droop = Math.toRadians(f.droop());
        double[] along = {Math.cos(back) * Math.cos(droop), -Math.sin(droop), -Math.sin(back) * Math.cos(droop)};
        double[] across = {Math.sin(back), 0, Math.cos(back)};
        double w = f.wide() * wider / 2;
        box(b, side, f.root(), along, across, new double[]{-w, lift, from * f.length()},
                new double[]{w, lift, to * f.length()}, row, false);
    }

    /** A piece of the arm, square. */
    private static void bone(StringBuilder b, int side, double[] a, double[] z, double thick) {
        double[] along = unit(z[0] - a[0], z[1] - a[1], z[2] - a[2]);
        double flat = Math.hypot(along[0], along[2]);
        double[] across = {-along[2] / flat, 0, along[0] / flat};
        double long0 = Math.sqrt(Math.pow(z[0] - a[0], 2) + Math.pow(z[1] - a[1], 2) + Math.pow(z[2] - a[2], 2));
        box(b, side, a, along, across, new double[]{-thick, -thick * 0.85, -0.06}, new double[]{thick, thick * 0.85,
                long0 + 0.05}, Row.ARM, true);
    }

    private static double[] unit(double x, double y, double z) {
        double n = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / n, y / n, z / n};
    }

    /**
     * A box whose own forward lies along {@code along} and whose side lies along {@code across}, {@code lo} to {@code hi} (side, up,
     * forward) from {@code root}. All in the wing's own directions: outward, up, forward.
     */
    private static void box(StringBuilder b, int side, double[] root, double[] along, double[] across, double[] lo,
                            double[] hi, Row row, boolean all) {
        // In a model a display shows, left is minus x and forward is minus z.
        double[] z = {-side * along[0], along[1], -along[2]};
        double[] x = {-side * across[0], across[1], -across[2]};
        double[] y = {z[1] * x[2] - z[2] * x[1], z[2] * x[0] - z[0] * x[2], z[0] * x[1] - z[1] * x[0]};
        double lo1 = lo[1];
        double hi1 = hi[1];
        if (y[1] < 0) { // the reflected wing: its own up is still up
            for (int i = 0; i < 3; i++) {
                x[i] = -x[i];
                y[i] = -y[i];
            }
        }
        double ry = Math.asin(Math.max(-1, Math.min(1, -x[2])));
        double rx = Math.atan2(y[2], z[2]);
        double rz = Math.atan2(x[1], x[0]);
        double k = 16 / SCALE;
        double[] o = {8 - side * root[0] * k, 8 + root[1] * k, 8 - root[2] * k};
        b.append(b.isEmpty() ? "" : ",").append("{\"from\":[").append(num(o[0] + lo[0] * k)).append(',')
                .append(num(o[1] + lo1 * k)).append(',').append(num(o[2] + lo[2] * k)).append("],\"to\":[")
                .append(num(o[0] + hi[0] * k)).append(',').append(num(o[1] + hi1 * k)).append(',')
                .append(num(o[2] + hi[2] * k)).append("],\"rotation\":{\"origin\":[").append(num(o[0])).append(',')
                .append(num(o[1])).append(',').append(num(o[2])).append("],\"x\":").append(num(Math.toDegrees(rx)))
                .append(",\"y\":").append(num(Math.toDegrees(ry))).append(",\"z\":").append(num(Math.toDegrees(rz)))
                .append("},\"faces\":{");
        double s = 16.0 / SHEET;
        String uv = "{\"uv\":[" + num(row.u0 * s) + "," + num(row.v0 * s) + "," + num(row.u1 * s) + "," + num(row.v1 * s)
                + "],\"texture\":\"#t\",\"tintindex\":" + row.shade + "}";
        String under = "{\"uv\":[" + num(row.u0 * s) + "," + num(row.v1 * s) + "," + num(row.u1 * s) + ","
                + num(row.v0 * s) + "],\"texture\":\"#t\",\"tintindex\":" + row.shade + "}";
        b.append("\"up\":").append(uv).append(",\"down\":").append(under);
        if (all) {
            for (String face : List.of("north", "south")) {
                b.append(",\"").append(face).append("\":").append(uv);
            }
            for (String face : List.of("east", "west")) {
                b.append(",\"").append(face).append("\":{\"rotation\":90,").append(uv.substring(1));
            }
        }
        b.append("}}");
    }

    private static String num(double d) {
        String s = String.format(Locale.ROOT, "%.3f", d);
        s = s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
        return s.equals("-0") ? "0" : s;
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /** How light the feathers are at (x, y) of the sheet: 0 to 1, or less than 0 where there is nothing. */
    private static double light(int x, int y) {
        for (Row r : Row.values()) {
            if (x < r.u0 || x >= r.u1 || y < r.v0 || y >= r.v1) {
                continue;
            }
            if (r == Row.ARM) {
                return 0.86 + 0.14 * ((x * 5 + y * 3) % 7) / 6.0;
            }
            // a tip goes on where its long feather ends
            double from = r == Row.TIP ? Row.LONG.v0 : r.v0;
            double to = r == Row.LONG ? Row.TIP.v1 : r.v1;
            double half = (r.u1 - r.u0) / 2.0;
            double off = Math.abs(x + 0.5 - r.u0 - half);
            double end = to - y - 0.5; // how far to the feather's end
            double round = half * 1.1;
            double wide = end < round ? half * Math.sqrt(Math.max(0, 1 - Math.pow(1 - end / round, 2))) : half;
            if (off > wide - 0.02) {
                return -1;
            }
            double t = (y - from) / (to - from);
            double v = 0.87 + 0.13 * t; // darker where it grows out
            if (off < 0.6) {
                v += 0.05; // the quill
            } else if ((y + (int) (off + 0.5)) % 4 == 0) {
                v -= 0.055; // the barbs slant away from it
            }
            if (wide - off < 1.0) {
                v -= 0.10; // its edge, so that each feather is seen by itself
            }
            return Math.max(0, Math.min(1, v));
        }
        return -1;
    }

    /** The greys a dyed wing multiplies its colours with. */
    static int[] greys() {
        int[] px = new int[SHEET * SHEET];
        for (int y = 0; y < SHEET; y++) {
            for (int x = 0; x < SHEET; x++) {
                double v = light(x, y);
                int g = (int) Math.round(255 * v);
                px[y * SHEET + x] = v < 0 ? 0 : 0xFF000000 | g << 16 | g << 8 | g;
            }
        }
        return px;
    }

    /** How far out in the wing (0 the shoulder, 1 the tips) the feathers' row at (x, y) of the sheet is. */
    private static double out(int x, int y) {
        for (Row r : Row.values()) {
            if (x >= r.u0 && x < r.u1 && y >= r.v0 && y < r.v1) {
                double t = (y - r.v0) / (double) (r.v1 - r.v0);
                return switch (r) {
                    case ARM -> 0;
                    case FIRST -> 0.17;
                    case SECOND -> 0.34;
                    case THIRD -> 0.52;
                    case LONG -> 0.70 + 0.04 * t;
                    case TIP -> 0.86;
                };
            }
        }
        return 0;
    }

    /** The rainbow from red (0) to violet (1), and back to red by 1.2: what the rows of a rainbow wing are painted in. */
    static final int[] BOW = {0xFF4B5C, 0xFF9A3D, 0xFFDF4A, 0x6BDB63, 0x4FB2F7, 0xA97BF2};

    /** The colour {@code at} (0 to 1, and round again) of a ring of colours. */
    static int ring(int[] colours, double at) {
        double p = (at - Math.floor(at)) * colours.length;
        int i = (int) p % colours.length;
        return mix(colours[i], colours[(i + 1) % colours.length], p - Math.floor(p));
    }

    static int mix(int a, int b, double t) {
        int r = (int) Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    /** The pearl's sheen: white, and a breath of pink, gold and blue in it. */
    private static final int[] SHEEN = {0xFFFFFF, 0xFFFFFF, 0xFFE3F1, 0xFFFFFF, 0xFFF6DC, 0xFFFFFF, 0xFFFFFF, 0xE0EEFF};

    /** All {@link #FRAMES} pictures of an animated wing, one under the other. */
    static int[] moving(boolean rainbow) {
        int[] px = new int[SHEET * SHEET * FRAMES];
        for (int f = 0; f < FRAMES; f++) {
            double turn = f / (double) FRAMES;
            for (int y = 0; y < SHEET; y++) {
                for (int x = 0; x < SHEET; x++) {
                    double v = light(x, y);
                    if (v < 0) {
                        continue;
                    }
                    int c;
                    if (rainbow) {
                        c = ring(BOW, out(x, y) * 5 / 6 / 0.86 - turn);
                        v = 0.25 + 0.75 * v + (v > 0.97 ? 0.03 : 0);
                    } else {
                        c = ring(SHEEN, out(x, y) * 1.2 + y * 0.012 - turn);
                        v = 0.18 + 0.82 * v;
                        c = mix(c, 0xD5DEEE, Math.max(0, 0.9 - v) * 1.3); // its shade is a cool one, never grey
                        v = 0.45 + 0.55 * v;
                    }
                    px[(f * SHEET + y) * SHEET + x] = 0xFF000000 | shade(c, Math.min(1, v));
                }
            }
        }
        return px;
    }

    private static String meta() {
        return "{\"animation\":{\"frametime\":" + FRAME_TICKS + ",\"interpolate\":true}}\n";
    }

    // ---- the Rainbow Dye ---------------------------------------------------------------------------------------------

    /** A heap of dye like the game's own, a stripe of each of the six colours over it, and it glitters. */
    static void dyeIcon(Paint p) {
        Paint.Shape heap = ellipse(16, 23.5, 12.5, 6.5).or(poly(5, 22, 9, 13, 14, 7.5, 19, 8.5, 24, 14, 27.5, 22));
        p.fill(heap, BOW[5]);
        for (int i = 0; i < BOW.length; i++) { // bows, one within the other
            double r = 24 - i * 3.6;
            p.over(ellipse(16, 31, r * 0.86, r).and(heap), BOW[i]);
        }
        p.over(line(9.5, 15, 13.5, 9.5, 1.2).and(heap), 0xFFFFFF);
        p.over(circle(20.5, 13, 0.9), 0xFFFFFF);
        for (double[] c : new double[][]{{4.5, 28.5, 1.7, 0}, {27.8, 28.2, 1.6, 4}, {30, 23, 1.1, 2}, {2.6, 23.4, 1.1, 5}}) {
            p.fill(circle(c[0], c[1], c[2]), BOW[(int) c[3]]); // crumbs of it
        }
        for (double[] s : new double[][]{{26, 6, 5}, {5.5, 9, 4}}) {
            p.fill(DressArt.star(s[0], s[1], s[2], s[2] * 0.42), 0xFFF6C8);
        }
    }

    // ---- the files ---------------------------------------------------------------------------------------------------

    /** Every file of the wings'; the dye's flat picture goes with {@link DressArt}'s own. */
    static void files(List<PackFile> out) {
        for (String kind : List.of(DYED, PEARL, RAINBOW)) {
            boolean dyed = kind.equals(DYED);
            for (int side : new int[]{1, -1}) {
                String name = kind + (side > 0 ? "_left" : "_right");
                StringBuilder tints = new StringBuilder();
                for (int i = 0; i < SHADES && dyed; i++) {
                    tints.append(i == 0 ? ",\"tints\":[" : ",").append("{\"type\":\"minecraft:custom_model_data\",\"index\":")
                            .append(i).append(",\"default\":-1}");
                }
                out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":\""
                        + ClubModels.NS + ":item/" + DressArt.DIR + "/" + name + "\"" + tints + (dyed ? "]" : "")
                        + "}}\n"), name, What.NAME));
                String t = ClubModels.NS + ":block/" + DressArt.DIR + "/" + kind;
                out.add(new PackFile(DressArt.wornModelPath(name), utf8("{\"textures\":{\"t\":\"" + t + "\",\"particle\":\"" + t
                        + "\"},\"elements\":[" + elements(side) + "]}\n"), name, What.PATH));
            }
            int[] px = dyed ? greys() : moving(kind.equals(RAINBOW));
            out.add(new PackFile(DressArt.sheetPath(kind), DressArt.png(px, SHEET, px.length / SHEET), null, What.PATH));
            if (!dyed) {
                out.add(new PackFile(DressArt.sheetPath(kind) + ".mcmeta", utf8(meta()), null, What.PATH));
            }
        }
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
