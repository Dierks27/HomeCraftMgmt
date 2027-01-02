package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballMan.Box;
import com.dierks.homecraft.pack.FootballMan.Part;
import com.dierks.homecraft.pack.FootballMan.Turn;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Writes {@link FootballMan}'s blocks out as item models that stand in the room. Every side of a block is cut into the patches
 * that have one colour (a model's face can only be tinted as a whole), each a thin face of its own, painted a pixel to a unit:
 * shades of grey where the item says the colour, darker along the edges of a block, as pixel art is. What lies inside another
 * block is left out.
 *
 * <p>A model's x is his right, y up, and z the other way he looks: the game turns an item round before it draws it, so that
 * he then looks along. Two units are one of a model's pixels: he is a block high. Pure.
 */
final class FootballMesh {

    /** A model's pixels to one of a man's units. */
    static final double K = 0.5;

    /** One picture many patches share. Equal ones are painted once, each with a rim of itself, or the next one would shine through. */
    static final class Sheet {
        static final int SIDE = 256;
        final String name;
        private final int high;
        private final int[] px;
        private final Map<String, double[]> known = new HashMap<>();
        private int x;
        private int y;
        private int row;

        Sheet(String name, int high) {
            this.name = name;
            this.high = high;
            this.px = new int[SIDE * high];
        }

        /** Where it is, in a model's measure of a picture: left, top, right, bottom. */
        double[] add(int[] of, int w, int h) {
            return known.computeIfAbsent(w + " " + Arrays.toString(of), k -> put(of, w, h));
        }

        private double[] put(int[] of, int w, int h) {
            if (x + w + 2 > SIDE) {
                x = 0;
                y += row;
                row = 0;
            }
            if (y + h + 2 > high) {
                throw new IllegalStateException("no more room on " + name);
            }
            for (int j = -1; j <= h; j++) {
                for (int i = -1; i <= w; i++) {
                    px[(y + 1 + j) * SIDE + x + 1 + i] = of[Math.max(0, Math.min(h - 1, j)) * w + Math.max(0, Math.min(w - 1, i))];
                }
            }
            double k = 16.0 / SIDE;
            double in = 0.02; // never a hair of its neighbour
            double l = 16.0 / high;
            double[] at = {(x + 1 + in) * k, (y + 1 + in) * l, (x + 1 + w - in) * k, (y + 1 + h - in) * l};
            x += w + 2;
            row = Math.max(row, h + 2);
            return at;
        }

        byte[] png() {
            return DressArt.png(px, SIDE, high);
        }
    }

    private final Sheet sheet;
    private final boolean referee;
    private final Map<String, String> pictures = new java.util.LinkedHashMap<>();
    private final StringBuilder elements = new StringBuilder();
    private int count;
    private double low = 99;
    private double high = -99;

    FootballMesh(Sheet sheet, boolean referee) {
        this.sheet = sheet;
        this.referee = referee;
    }

    int count() {
        return count;
    }

    /** The lowest and the highest number in it: the game allows -16 to 32. */
    double low() {
        return low;
    }

    double high() {
        return high;
    }

    // the six sides of a block: how it is called in the model, which way it looks (right, up, ahead)
    private static final String[] SIDES = {"east", "west", "up", "down", "north", "south"};

    /** These blocks, {@code all} of them what may hide them. */
    FootballMesh add(List<Box> some, List<Box> all) {
        for (Box b : some) {
            for (int s = 0; s < 6; s++) {
                side(b, s, all);
            }
        }
        return this;
    }

    FootballMesh add(List<Box> all) {
        return add(all, all);
    }

    private void side(Box b, int s, List<Box> all) {
        double[] lo = {b.r0(), b.u0(), b.f0()};
        double[] hi = {b.r1(), b.u1(), b.f1()};
        int axis = s / 2;
        boolean plus = s % 2 == 0;
        // the way the picture's columns and rows go, as the game lays a picture on that side
        int across = axis == 0 ? 2 : 0;
        int down = axis == 1 ? 2 : 1;
        boolean mirrored = s == 1 || s == 4; // the column's measure falls from left to right
        boolean falls = s != 3; // the row's measure falls from top to bottom
        int w = (int) Math.max(1, Math.round(hi[across] - lo[across]));
        int h = (int) Math.max(1, Math.round(hi[down] - lo[down]));
        int[] layer = new int[w * h];
        int[] rgb = new int[w * h];
        double[] hit = new double[7];
        hit[4 + axis] = plus ? 1 : -1;
        hit[1 + axis] = plus ? hi[axis] : lo[axis];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double x = (i + 0.5) / w;
                double y = (j + 0.5) / h;
                hit[1 + across] = mirrored ? hi[across] - x * (hi[across] - lo[across]) : lo[across] + x * (hi[across] - lo[across]);
                hit[1 + down] = falls ? hi[down] - y * (hi[down] - lo[down]) : lo[down] + y * (hi[down] - lo[down]);
                if (hidden(b, hit, axis, plus, all)) {
                    layer[j * w + i] = -1;
                    continue;
                }
                int[] coat = referee ? new int[]{FootballMan.FIXED, FootballMan.stripes(b, hit)} : FootballMan.coat(b, hit);
                int tint = coat[0] == FootballMan.TRIM && b.part() == Part.SHELL ? FootballMan.LAYERS : coat[0];
                layer[j * w + i] = tint;
                boolean edge = w > 2 && h > 2 && (i == 0 || j == 0 || i == w - 1 || j == h - 1);
                double light = (edge ? 0.84 : 1) * (0.965 + 0.035 * ((i * 7 + j * 13 + (i * j) % 5) % 3 / 2.0));
                rgb[j * w + i] = FootballMan.shade(coat[1] == 0xFFFFFF ? 0xFCFCFC : coat[1], light);
            }
        }
        patches(b, s, w, h, layer, rgb, axis, across, down, mirrored, falls, plus ? hi[axis] : lo[axis]);
    }

    private static boolean hidden(Box b, double[] hit, int axis, boolean plus, List<Box> all) {
        double[] p = {hit[1], hit[2], hit[3]};
        p[axis] += plus ? 0.03 : -0.03;
        double[] at = b.turn().point(p[0], p[1], p[2]);
        for (Box o : all) {
            if (o == b) {
                continue;
            }
            double[] m = o.turn().m();
            double[] in = new double[3];
            for (int j = 0; j < 3; j++) {
                in[j] = m[j] * (at[0] - m[3]) + m[4 + j] * (at[1] - m[7]) + m[8 + j] * (at[2] - m[11]);
            }
            if (in[0] > o.r0() && in[0] < o.r1() && in[1] > o.u0() && in[1] < o.u1() && in[2] > o.f0() && in[2] < o.f1()) {
                return true;
            }
        }
        return false;
    }

    /** Cuts a side into rectangles of one colour each; what is hidden may be in any of them. */
    private void patches(Box b, int s, int w, int h, int[] layer, int[] rgb, int axis, int across, int down, boolean mirrored, boolean falls, double at) {
        boolean[] done = new boolean[w * h];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int kind = layer[j * w + i];
                if (done[j * w + i] || kind < 0) {
                    continue;
                }
                int to = i + 1;
                while (to < w && fits(layer, done, j * w + to, kind)) {
                    to++;
                }
                while (layer[j * w + to - 1] < 0) {
                    to--;
                }
                int foot = j + 1;
                rows:
                while (foot < h) {
                    for (int k = i; k < to; k++) {
                        if (!fits(layer, done, foot * w + k, kind)) {
                            break rows;
                        }
                    }
                    foot++;
                }
                while (foot > j + 1 && none(layer, w, i, to, foot - 1)) {
                    foot--;
                }
                int pw = to - i;
                int ph = foot - j;
                int[] px = new int[pw * ph];
                int last = 0xFF808080;
                for (int y = 0; y < ph; y++) {
                    for (int x = 0; x < pw; x++) {
                        int n = (j + y) * w + i + x;
                        done[n] = true;
                        last = rgb[n] == 0 ? last : rgb[n];
                        px[y * pw + x] = last;
                    }
                }
                double[] lo = {b.r0(), b.u0(), b.f0()};
                double[] hi = {b.r1(), b.u1(), b.f1()};
                double wide = hi[across] - lo[across];
                double tall = hi[down] - lo[down];
                double[] from = new double[3];
                double[] till = new double[3];
                from[axis] = till[axis] = at;
                from[across] = mirrored ? hi[across] - wide * to / w : lo[across] + wide * i / w;
                till[across] = mirrored ? hi[across] - wide * i / w : lo[across] + wide * to / w;
                from[down] = falls ? hi[down] - tall * foot / h : lo[down] + tall * j / h;
                till[down] = falls ? hi[down] - tall * j / h : lo[down] + tall * foot / h;
                element(b.turn(), from, till, SIDES[s], sheet.add(px, pw, ph), sheet.name, kind - 1);
            }
        }
    }

    private static boolean fits(int[] layer, boolean[] done, int n, int kind) {
        return !done[n] && (layer[n] == kind || layer[n] < 0);
    }

    private static boolean none(int[] layer, int w, int from, int to, int row) {
        for (int k = from; k < to; k++) {
            if (layer[row * w + k] >= 0) {
                return false;
            }
        }
        return true;
    }

    /** One face in somebody's measures, turned with him. {@code tint} under 0: as it is painted. */
    void element(Turn turn, double[] from, double[] to, String side, double[] uv, String picture, int tint) {
        double[] m = turn.m();
        double[] mid = turn.point((from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2);
        double[] o = {8 + mid[0] * K, mid[1] * K, 8 - mid[2] * K};
        double[] half = {(to[0] - from[0]) / 2 * K, (to[1] - from[1]) / 2 * K, (to[2] - from[2]) / 2 * K};
        double[] a = angles(model(m));
        StringBuilder e = elements.append(count++ == 0 ? "" : ",").append("{\"from\":[");
        for (int i = 0; i < 3; i++) {
            e.append(i > 0 ? "," : "").append(num(o[i] - half[i]));
            low = Math.min(low, o[i] - half[i]);
        }
        e.append("],\"to\":[");
        for (int i = 0; i < 3; i++) {
            e.append(i > 0 ? "," : "").append(num(o[i] + half[i]));
            high = Math.max(high, o[i] + half[i]);
        }
        e.append(']');
        if (Math.abs(a[0]) + Math.abs(a[1]) + Math.abs(a[2]) > 1e-4) {
            e.append(",\"rotation\":{\"origin\":[").append(num(o[0])).append(',').append(num(o[1])).append(',').append(num(o[2])).append("],\"x\":")
                    .append(num(a[0])).append(",\"y\":").append(num(a[1])).append(",\"z\":").append(num(a[2])).append('}');
        }
        String key = pictures.computeIfAbsent(picture, p -> "p" + pictures.size());
        e.append(",\"faces\":{\"").append(side).append("\":{\"uv\":[").append(num(uv[0])).append(',').append(num(uv[1])).append(',').append(num(uv[2])).append(',')
                .append(num(uv[3])).append("],\"texture\":\"#").append(key).append('"').append(tint < 0 ? "" : ",\"tintindex\":" + tint).append("}}}");
    }

    byte[] json() {
        StringBuilder t = new StringBuilder();
        pictures.forEach((pic, key) -> t.append(t.isEmpty() ? "\"particle\":\"" + pic + "\"" : "").append(",\"").append(key).append("\":\"").append(pic).append('"'));
        return ("{\"textures\":{" + t + "},\"elements\":[" + elements + "]}\n").getBytes(StandardCharsets.UTF_8);
    }

    /** What a painted side looks like: its dot, counted from the left and the top, as 0xAARRGGBB. */
    interface Brush {
        int at(int x, int y, int w, int h);
    }

    /** One colour, darker along the edges, a little uneven. */
    static Brush flat(int rgb) {
        return (x, y, w, h) -> {
            boolean edge = w > 2 && h > 2 && (x == 0 || y == 0 || x == w - 1 || y == h - 1);
            return FootballMan.shade(rgb, (edge ? 0.86 : 1) * (0.96 + 0.04 * ((x * 7 + y * 13 + x * y % 5) % 3 / 2.0)));
        };
    }

    /**
     * A plain block in somebody's measures (right, up, ahead) with that many dots to a unit.
     *
     * @param sides which sides are seen: letters of "east", "west", "up", "down", "north", "south" ("ewudns")
     */
    FootballMesh solid(Turn t, double[] lo, double[] hi, double dots, Brush brush, int tint, String sides) {
        for (int s = 0; s < 6; s++) {
            if (sides.indexOf(SIDES[s].charAt(0)) < 0) {
                continue;
            }
            int axis = s / 2;
            int across = axis == 0 ? 2 : 0;
            int down = axis == 1 ? 2 : 1;
            int w = (int) Math.max(1, Math.round((hi[across] - lo[across]) * dots));
            int h = (int) Math.max(1, Math.round((hi[down] - lo[down]) * dots));
            int[] px = new int[w * h];
            for (int i = 0; i < px.length; i++) {
                px[i] = brush.at(i % w, i / w, w, h);
            }
            double[] from = lo.clone();
            double[] to = hi.clone();
            from[axis] = to[axis] = s % 2 == 0 ? hi[axis] : lo[axis];
            element(t, from, to, SIDES[s], sheet.add(px, w, h), sheet.name, tint);
        }
        return this;
    }

    FootballMesh solid(double r0, double u0, double f0, double r1, double u1, double f1, double dots, int rgb) {
        return solid(Turn.NONE, new double[]{r0, u0, f0}, new double[]{r1, u1, f1}, dots, flat(rgb), -1, "ewudns");
    }

    // ---- turns -------------------------------------------------------------------------------------------------------

    /** A man's turn in a model's axes, where ahead is the other way; row by row. */
    static double[] model(double[] m) {
        return new double[]{m[0], m[1], -m[2], m[4], m[5], -m[6], -m[8], -m[9], m[10]};
    }

    /** A turn as degrees about x, then y, then z, as a model's blocks have them. */
    static double[] angles(double[] r) {
        double y = Math.asin(Math.max(-1, Math.min(1, -r[6])));
        return new double[]{Math.toDegrees(Math.atan2(r[7], r[8])), Math.toDegrees(y), Math.toDegrees(Math.atan2(r[3], r[0]))};
    }

    /** Puts a model that was made round the spot between his feet (or round the middle of it) where that turn is: a part of an item definition. */
    static String transformation(Turn t) {
        double[] r = model(t.m());
        double[] c = {0.5, 0, 0.5};
        double[] shift = {t.m()[3] * K / 16, t.m()[7] * K / 16, -t.m()[11] * K / 16};
        StringBuilder b = new StringBuilder("{\"translation\":[");
        for (int i = 0; i < 3; i++) {
            double back = r[i * 3] * c[0] + r[i * 3 + 1] * c[1] + r[i * 3 + 2] * c[2];
            b.append(i == 0 ? "" : ",").append(six(c[i] - back + shift[i]));
        }
        double[] q = quaternion(r);
        return b.append("],\"left_rotation\":[").append(six(q[0])).append(',').append(six(q[1])).append(',').append(six(q[2])).append(',').append(six(q[3]))
                .append("],\"scale\":[1,1,1],\"right_rotation\":[0,0,0,1]}").toString();
    }

    static double[] quaternion(double[] r) {
        double w = Math.sqrt(Math.max(0, 1 + r[0] + r[4] + r[8])) / 2;
        double x = Math.sqrt(Math.max(0, 1 + r[0] - r[4] - r[8])) / 2;
        double y = Math.sqrt(Math.max(0, 1 - r[0] + r[4] - r[8])) / 2;
        double z = Math.sqrt(Math.max(0, 1 - r[0] - r[4] + r[8])) / 2;
        if (w > 1e-4) {
            return new double[]{Math.copySign(x, r[7] - r[5]), Math.copySign(y, r[2] - r[6]), Math.copySign(z, r[3] - r[1]), w};
        }
        // half round: the signs are told by what goes together
        int big = x >= y && x >= z ? 0 : y >= z ? 1 : 2;
        double[] q = {x, y, z, w};
        double[][] with = {{1, r[1] + r[3], r[2] + r[6]}, {r[1] + r[3], 1, r[5] + r[7]}, {r[2] + r[6], r[5] + r[7], 1}};
        for (int i = 0; i < 3; i++) {
            q[i] = i == big ? q[i] : Math.copySign(q[i], with[big][i]);
        }
        return q;
    }

    static String num(double d) {
        String s = String.format(Locale.ROOT, "%.3f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.equals("-0") ? "0" : s;
    }

    static String six(double d) {
        String s = String.format(Locale.ROOT, "%.6f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.equals("-0") ? "0" : s;
    }

    // ---- parts of item definitions -------------------------------------------------------------------------------------

    /** One model, its tints out of the item's colours with these numbers. */
    static String one(String model, int... colours) {
        List<String> t = new ArrayList<>();
        for (int c : colours) {
            t.add("{\"type\":\"minecraft:custom_model_data\",\"index\":" + c + ",\"default\":16777215}");
        }
        return "{\"type\":\"minecraft:model\",\"model\":\"" + model + "\"" + (t.isEmpty() ? "" : ",\"tints\":[" + String.join(",", t) + "]") + "}";
    }

    static String all(List<String> models) {
        return "{\"type\":\"minecraft:composite\",\"models\":[" + String.join(",", models) + "]}";
    }

    static final String NOTHING = "{\"type\":\"minecraft:empty\"}";

    /** One of the item's words picks which of these. */
    static String pick(int word, Map<String, String> cases, String otherwise) {
        List<String> c = new ArrayList<>();
        cases.forEach((when, model) -> c.add("{\"when\":" + (when.contains(",") ? "[\"" + when.replace(",", "\",\"") + "\"]" : "\"" + when + "\"") + ",\"model\":" + model + "}"));
        return "{\"type\":\"minecraft:select\",\"property\":\"minecraft:custom_model_data\",\"index\":" + word + ",\"fallback\":" + otherwise + ",\"cases\":["
                + String.join(",", c) + "]}";
    }

    /** The same, turned and moved. */
    static String at(Turn t, String model) {
        return model.substring(0, model.length() - 1) + ",\"transformation\":" + transformation(t) + "}";
    }
}
