package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The Wardrobe's Big Pink Bow, tied on top of a head: two loops that open to both sides out of a knot, with a cream button of four
 * holes on it before and behind, and two tails down the back. A bow from before too: the knot is over the hair, and the loops are
 * cut like a ribbon's, wide at their ends, no two balls behind somebody's ears. Soft where the other head
 * pieces are boxes: it is made as the castle's people's hair is ({@link Sculpt}), its loops in full light from both sides.
 */
final class BowArt {

    static final String ID = "bow_pink";

    private static final int PINK = 0xFF8FC4;
    private static final int CREAM = 0xFFF6E6;
    private static final int HOLE = 0x9A6A58;
    /** The knot's middle: on top of the head, behind its middle. */
    private static final double Y = 9.8;
    private static final double Z = 2.3;
    /** How far a loop reaches, where it is highest, and half of that. */
    private static final double END = 5.6;
    private static final double FULL = 4.3;
    private static final double HIGH = 2.15;

    private BowArt() {
    }

    /** Cloth: {@code v} 0 in a fold, 1 where the light is. */
    private static int silk(double v) {
        int[] tones = {0xD25C97, 0xE673AC, 0xF985BC, 0xFF98CA, 0xFFAFD7, 0xFFCBE6};
        return tones[(int) Math.max(0, Math.min(5, v * 6))];
    }

    /** Half as high as a loop is, {@code m} pixels from the knot. */
    private static double half(double m) {
        double t = Math.max(0, Math.min(1, (m - 0.5) / (FULL - 0.5)));
        double open = 0.8 + (HIGH - 0.8) * Math.pow(t, 0.9);
        return m < FULL ? open : m > END ? 0 : HIGH * Math.pow(Math.max(0, 1 - Math.pow((m - FULL) / (END - FULL), 2.6)), 0.55);
    }

    /** The loops' middle climbs a little to both ends. */
    private static double climb(double m) {
        return 0.05 * m;
    }

    /** The front or the back of both loops, {@code grow} times as big as they are: gathers out of the knot, a shade into each loop. */
    private static int loops(double x, double y, double grow) {
        double m = Math.abs(x) / grow;
        double v = (y - climb(Math.abs(x))) / grow;
        double h = half(m);
        if (Math.abs(v) > h || m > END) {
            return -1;
        }
        double up = v / h; // -1 at its lower edge, 1 at the upper
        double light = 0.60 + 0.24 * up - 0.10 * up * up;
        double from = Math.atan2(v, m - 0.2);
        light -= m < 4.4 && Math.abs(Math.abs(from) - 0.21) < 0.055 + 0.03 / Math.max(0.4, m) ? 0.24 : 0; // two gathers
        double deep = Math.hypot((m - 3.7) / 1.25, v / 0.75); // where one looks into the loop
        light -= deep < 1 ? 0.30 : 0;
        light -= Math.abs(up) > 0.9 || m > END - 0.35 ? 0.16 : 0;
        light += Math.hypot((m - 3.6) / 1.4, (v - 1.42 + (4 - m) * 0.25) / 0.36) < 1 ? 0.2 : 0;
        return silk(light);
    }

    static Sculpt worn() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int rose = s.cloth(PINK, 61);
        int side = s.cloth(shade(PINK, 0.94), 62);
        int knot = s.cloth(0xF47DB6, 63);
        int cream = s.plain(CREAM);
        // the loops' own thickness: a band of cloth that follows their edge, and a narrower one round what is fatter
        for (int k = -1; k <= 1; k += 2) {
            rim(s, k, 1, 1.7, rose, side);
            rim(s, k, 0.84, 2.5, rose, side);
        }
        for (int face = 0; face < 2; face++) {
            int to = face * 180;
            double out = face == 0 ? -1 : 1;
            s.card((x, y) -> loops(x, y, 1), to, 0, 0, Y, Z + out * 0.87, 2 * END + 0.2, 6);
            s.card((x, y) -> loops(x, y, 0.84), to, 0, 0, Y, Z + out * 1.27, 2 * END, 6);
        }
        // the knot
        s.block(0, Y, Z, 1.7, 2.5, 2.9, knot).block(0, Y, Z, 2.1, 1.9, 2.8, knot);
        for (int face = 0; face < 2; face++) {
            double out = face == 0 ? -1 : 1;
            s.card((x, y) -> Math.abs(x) > 1.05 - Math.max(0, Math.abs(y) - 0.9) * 0.6 || Math.abs(y) > 1.25 ? -1
                    : silk(0.55 + 0.2 * y - (Math.abs(Math.abs(x) - 0.45) < 0.13 ? 0.22 : 0)), face * 180, 0, 0, Y, Z + out * 1.48, 2.2, 2.6);
        }
        // the button, before and behind, as thick as a button is
        for (int face = 0; face < 2; face++) {
            double out = face == 0 ? -1 : 1;
            s.block(0, Y, Z + out * 1.6, 1.4, 1.4, 0.4, cream);
            s.card((x, y) -> {
                double r = Math.hypot(x, y);
                boolean hole = Math.abs(Math.abs(x) - 0.38) < 0.14 && Math.abs(Math.abs(y) - 0.38) < 0.14; // one dot each: bigger ones are a window
                return r > 1.2 ? -1 : hole ? HOLE : r > 0.95 ? mix(CREAM, 0xE2B98C, 0.55) : x - y > 0.9 ? 0xFFFFFF : CREAM;
            }, face * 180, 0, 0, Y, Z + out * 1.85, 3, 3);
        }
        // under the loops, down to the hair: it is tied there and does not hover. The loops' own undersides would be dark lines
        for (int face = 0; face < 2; face++) {
            s.card((x, y) -> {
                double m = Math.abs(x);
                double v = 8.65 + y - Y;
                if (loops(x, v - 0.2, 0.84) >= 0 || m > 4.3 - 0.9 * Math.max(0, -y)) {
                    return -1;
                }
                int loop = loops(x, v, 1);
                return loop >= 0 ? loop : silk(0.44 + 0.12 * y - (Math.abs(m - 1.6 - y * 0.6) < 0.15 ? 0.1 : 0));
            }, face * 180, 0, 0, 8.65, Z + (face == 0 ? -1.29 : 1.29), 9, 1.5);
        }
        // two tails, over the edge of the head and down it, cut in at their ends; from the front the head hides them
        s.block(0, 8.7, 3.95, 1.8, 0.3, 1.8, rose);
        for (int k = -1; k <= 1; k += 2) {
            int sign = k;
            s.turned(0, 0, k * 21.8, k * 0.42, 9, 4.82).block(k * 0.42, 7.2, 4.82, 0.8, 3.4, 0.05, side).straight(); // what one sees of it from the side
            for (int face = 0; face < 2; face++) {
                s.card((x, y) -> {
                    double down = 2.7 - y; // from the head's edge
                    double mid = sign * (0.42 + 0.40 * down);
                    double half = 0.62 + 0.14 * down;
                    double in = Math.abs(x - mid) / half;
                    return down < 0 || in > 1 || down > 5.1 - 0.8 * (1 - in) ? -1
                            : silk(0.62 - 0.05 * down - (in > 0.8 ? 0.15 : 0) + (Math.abs(in - 0.3) < 0.18 ? 0.12 : 0));
                }, face * 180, 0, sign * 0.2, 6.4, 4.72 + face * 0.2 + sign * 0.06, 7, 5.4);
            }
        }
        return s;
    }

    /** The band round one loop, {@code grow} times as big as it is and {@code deep}: what looks to its side in the light from there. */
    private static void rim(Sculpt s, int k, double grow, double deep, int rose, int side) {
        double[] far = {0.5, 1.6, 2.6, 3.5, FULL, 4.8, 5.15, 5.4, END - 0.02};
        for (int up = -1; up <= 1; up += 2) {
            for (int i = 0; i + 1 < far.length; i++) {
                double x0 = far[i] * grow;
                double x1 = far[i + 1] * grow;
                double y0 = climb(x0) + up * (half(far[i]) * grow - 0.12);
                double y1 = climb(x1) + up * (i + 2 == far.length ? 0 : half(far[i + 1]) * grow - 0.12);
                double len = Math.hypot(x1 - x0, y1 - y0) + 0.14;
                double tilt = Math.toDegrees(Math.atan2(y1 - y0, x1 - x0));
                boolean end = Math.abs(tilt) > 46;
                double x = k * (x0 + x1) / 2;
                double y = Y + (y0 + y1) / 2;
                if (end && up > 0) { // its face to the side
                    s.lit(k * 90);
                    s.turned(0, 0, k * (90 - Math.abs(tilt)), x, y, Z).block(x, y, Z, 0.24, len, deep - 0.04, rose);
                } else if (end) { // never over: what looks down is dark. Upright, and no further out than the loop is there
                    s.lit(k * 90);
                    s.straight().block(k * (Math.min(x0, x1) - 0.12), y, Z, 0.24, Math.abs(y1 - y0) + 0.06, deep - 0.04, rose);
                } else {
                    s.turned(0, 0, k * tilt, x, y, Z).block(x, y, Z, len, 0.24, deep - 0.04, up > 0 ? rose : side);
                }
                s.straight().lit(false);
            }
        }
    }

    /** How big it is, for who asks a head piece for its boxes ({@link DressArt#shape}): in that one's measures. Its pictures lie
     * inside the band that is counted here. */
    static DressArt.Shape3 shape() {
        List<DressArt.Box> out = new ArrayList<>();
        for (Sculpt.Box b : worn().boxes()) {
            if (b.at() == null) {
                out.add(new DressArt.Box(8 + 1.6 * b.x0(), 8 + 1.6 * (b.y0() - 4), 8 + 1.6 * b.z0(), 8 + 1.6 * b.x1(), 8 + 1.6 * (b.y1() - 4),
                        8 + 1.6 * b.z1(), b.stuff() == 3 ? 1 : 0));
            }
        }
        return new DressArt.Shape3(new int[]{PINK, CREAM}, out);
    }

    /** What is worn, all of its lights in one item. */
    static String worn(String def) {
        StringBuilder all = new StringBuilder();
        String one = "{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS + ":item/" + DressArt.DIR + "/" + ID + "_worn";
        all.append(one).append("\"}");
        worn().lights().forEach(l -> all.append(',').append(one).append(l.tail).append("\"}"));
        return "{\"model\":{\"type\":\"minecraft:select\",\"property\":\"minecraft:display_context\",\"cases\":[{\"when\":[\"head\"],"
                + "\"model\":{\"type\":\"minecraft:composite\",\"models\":[" + all + "]}}],\"fallback\":" + def + "}}\n";
    }

    static void files(List<PackFile> out) {
        Sculpt s = worn();
        String sheet = ClubModels.NS + ":block/" + DressArt.DIR + "/" + ID;
        out.add(new PackFile(DressArt.wornModelPath(ID + "_worn"), s.json(sheet).getBytes(StandardCharsets.UTF_8), ID, What.PATH));
        for (Sculpt.Light l : s.lights()) {
            out.add(new PackFile(DressArt.wornModelPath(ID + "_worn" + l.tail), s.json(sheet, l).getBytes(StandardCharsets.UTF_8), ID, What.PATH));
        }
        out.add(new PackFile(DressArt.sheetPath(ID), s.png(), ID, What.PATH));
        out.add(new PackFile(DressArt.sheetPath(ID + "_paint"), s.paintPng(), ID, What.PATH));
    }

    /** Its picture in the Wardrobe. */
    static void icon(Paint p) {
        for (int k = -1; k <= 1; k += 2) {
            double m = 16;
            p.fill(poly(m + k, 14, m + 6 * k, 29.5, m + 8.5 * k, 26.5, m + 12 * k, 27, m + 4 * k, 13), 0xF27FB7); // a tail
            p.over(poly(m + k, 14, m + 6 * k, 29.5, m + 7 * k, 28, m + 3 * k, 14), 0xD25C97);
            p.fill(poly(m, 10, m + 6 * k, 4.5, m + 11 * k, 3, m + 14.5 * k, 5.5, m + 15.3 * k, 11, m + 14 * k, 17, m + 10.5 * k, 19.5, m + 6 * k, 18, m, 15.5),
                    PINK);
            p.over(poly(m, 13.5, m + 6 * k, 15, m + 15.3 * k, 12.5, m + 14 * k, 17, m + 10.5 * k, 19.5, m + 6 * k, 18, m, 15.5), 0xE673AC);
            p.over(poly(m + 6 * k, 6, m + 11 * k, 4.5, m + 13.5 * k, 6.5, m + 12 * k, 7.5, m + 7 * k, 8), 0xFFCBE6);
            p.over(Paint.ellipse(m + 10.2 * k, 11.8, 3, 1.6), 0xD25C97);
            p.over(poly(m + 2 * k, 11.5, m + 7.4 * k, 10.6, m + 7.4 * k, 12.6, m + 2 * k, 13), 0xD25C97);
        }
        p.fill(poly(12.5, 7.5, 19.5, 7.5, 19.5, 17.5, 12.5, 17.5), 0xF27FB7); // the knot
        p.over(circle(16, 13, 4.4), CREAM);
        p.over(circle(16, 13, 4.4).minus(circle(16, 13, 3.4)), 0xEBCFAE);
        for (int i = 0; i < 4; i++) {
            p.over(Paint.rect(14 + i % 2 * 3, 11 + i / 2 * 3, 15 + i % 2 * 3, 12 + i / 2 * 3), HOLE);
        }
    }
}
