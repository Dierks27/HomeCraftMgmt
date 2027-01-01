package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Box;
import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.Shape3;
import com.dierks.homecraft.pack.DressArt.What;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.ellipse;
import static com.dierks.homecraft.pack.Paint.line;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.rect;
import static com.dierks.homecraft.pack.Paint.round;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The Unicorn Flute's art, a part of {@link DressArt}'s: a flute in the colours of the unicorn's mane, with a
 * gold bell and a ribbon.
 *
 * <ul>
 *   <li><b>{@code hcm:unicorn_flute}</b>: its picture in a slot, and in a hand a box model held like a wand.</li>
 *   <li><b>The pictures over the hot bar</b>: what the flute has to say, for somebody who can't read. They are letters of
 *   a font of their own ({@code hcm:pictures}: one letter is one picture, {@value #TALL} pixels tall and clear at the
 *   foot, so it stands over the words), with spaces that take the pen back, so that a picture is as wide as nothing and
 *   the words close up under its middle.</li>
 * </ul>
 */
public final class FluteArt {

    /** The flute's model name. */
    public static final String FLUTE = "unicorn_flute";
    /** The pictures' font: {@code hcm:pictures}. */
    public static final String FONT = "pictures";
    static final String FONT_PATH = "assets/" + ClubModels.NS + "/font/" + FONT + ".json";

    /** A picture over the hot bar. */
    public enum Said {
        /** A unicorn beside a little house: it is at home. */
        AT_HOME,
        /** A house with an arrow out of its door to the sun and the grass: go outside. */
        GO_OUTSIDE,
        /** The flute, with notes flying from it: it is here, play it. */
        FLUTE,
        /** The flute over a full bag. */
        BAG_FULL,
        /** The unicorn and a waving hand: played now, the flute says goodbye to it. */
        GOODBYE,
        /** The flute, and the unicorn: played now, it comes. */
        COMES,
        /** Two bubbles, a carrot and an apple: it is hungry. Over the unicorn too ({@link #picture()}). */
        HUNGRY,
        /** Two bubbles, a heart with a plaster on it and a potion: it has a little ouch. */
        OUCH,
        /** A unicorn beside an hourglass: first the game is played. */
        WAITS;

        String file() {
            return "unicorn_say_" + name().toLowerCase(java.util.Locale.ROOT);
        }

        private String letter(int kind) {
            return String.valueOf((char) (0xE000 + ordinal() * 3 + kind));
        }

        /** The picture alone, for a line of its own. */
        public String picture() {
            return letter(1);
        }

        /** What draws it, in {@link #FONT}: the pen back half its width, the picture, and back the rest. */
        public String text() {
            return letter(0) + letter(1) + letter(2);
        }
    }

    static final int N = Paint.N;
    /** A picture over the hot bar: two icons side by side, and clear rows at the foot where the words are. */
    static final int WIDE = 2 * N + 4;
    static final int FOOT = 12;
    static final int TALL = N + FOOT;

    /** The pipe's colours: the unicorn's mane, from the bell up. */
    private static final int[] MANE = {0xFF8FC8, 0xC08BFF, 0x7CC4F2, 0x8EE0A0};
    private static final int HOLE = 0x4A3560;
    private static final int RIBBON = 0xFF4F9A;

    private FluteArt() {
    }

    // ---- the flute ---------------------------------------------------------------------------------------------------

    /** The flute in a slot: from its gold bell at the bottom left to its mouth at the top right, and a note. */
    static void icon(Paint p) {
        // the ribbon's tails, behind it
        p.fill(line(14, 19, 17.5, 28.5, 2.6), RIBBON);
        p.fill(line(14, 19, 24.5, 24, 2.6), RIBBON);
        p.fill(poly(1.5, 21.5, 10.5, 30.5, 13.2, 23.4, 8.6, 18.8), DressArt.GOLD); // the bell
        p.over(poly(10.5, 30.5, 13.2, 23.4, 11.4, 21.6, 7, 27), DressArt.GOLD_DARK);
        p.over(line(3, 21.4, 7, 19.8, 1.4), DressArt.GOLD_LIGHT);
        for (int i = 0; i < MANE.length; i++) { // the pipe, in the colours of the unicorn's mane
            double t = 4.6 * i;
            p.fill(line(10.4 + t, 21.6 - t, 13.2 + t, 18.8 - t, 5.4), MANE[i]);
        }
        p.over(line(12.6, 23.4, 28, 8, 1.5), 0x8A5DB0); // its shaded side
        p.over(line(9.2, 19.4, 24.4, 4.2, 1.3), 0xFFFFFF); // and its lit one
        p.fill(line(26.6, 5.4, 29.2, 2.8, 3.4), DressArt.GOLD); // the mouth
        p.over(line(26.2, 4.2, 28.4, 2, 1.1), DressArt.GOLD_LIGHT);
        for (double t : new double[]{0, 4.1, 8.2}) {
            p.over(circle(15.8 + t, 16.2 - t, 1.25), HOLE);
        }
        p.fill(circle(14, 19, 2), RIBBON); // the ribbon's knot
        p.over(circle(13.6, 18.6, 0.9), 0xFFFFFF);
        note(p, 5, 11, 0xFFC83D);
    }

    /** An eighth note, its head at (x, y). */
    private static void note(Paint p, double x, double y, int rgb) {
        p.fill(ellipse(x, y, 2.6, 2.1), rgb);
        p.fill(rect(x + 1, y - 7, x + 2.6, y), rgb);
        p.fill(poly(x + 1, y - 7.5, x + 6, y - 5, x + 6, y - 2.6, x + 1, y - 4.6), rgb);
    }

    /** The flute in a hand: upright through the middle of its block, its mouth at the top. */
    static Shape3 shape() {
        int[] sw = {MANE[0], MANE[1], MANE[2], MANE[3], DressArt.GOLD, DressArt.GOLD_LIGHT, HOLE, RIBBON, 0xFFFFFF};
        List<Box> b = new ArrayList<>();
        double[] at = {1.6, 5, 8.4, 11.8, 15.2};
        for (int i = 0; i < MANE.length; i++) { // the pipe: a square and two plates across it, near enough round
            b.add(new Box(7.1, at[i], 7.1, 8.9, at[i + 1], 8.9, i));
            b.add(new Box(6.8, at[i], 7.4, 9.2, at[i + 1], 8.6, i));
            b.add(new Box(7.4, at[i], 6.8, 8.6, at[i + 1], 9.2, i));
        }
        double[][] gold = {{-1, -0.2, 2.2, 4}, {-0.2, 0.7, 1.8, 5}, {0.7, 1.6, 1.45, 4}, // the bell
                {4.8, 5.2, 1.35, 5}, {11.6, 12, 1.35, 5}, {15.2, 15.9, 1.35, 4}, {15.9, 17.2, 0.8, 5}}; // bands, a mouth
        for (double[] g : gold) {
            b.add(new Box(8 - g[2], g[0], 8 - g[2], 8 + g[2], g[1], 8 + g[2], (int) g[3]));
        }
        for (double y : new double[]{6.1, 7.7, 9.3, 10.6}) { // the holes, on three sides
            b.add(new Box(9.15, y, 7.6, 9.3, y + 0.8, 8.4, 6));
            b.add(new Box(6.7, y, 7.6, 6.85, y + 0.8, 8.4, 6));
            b.add(new Box(7.6, y, 6.7, 8.4, y + 0.8, 6.85, 6));
        }
        b.add(new Box(7.4, 13, 6.65, 8.6, 13.8, 6.85, 6)); // where it is blown
        b.add(new Box(7.3, 3.2, 9.2, 8.7, 4.6, 10.1, 8)); // the ribbon: a knot, two loops, two tails
        b.add(new Box(5.2, 3.3, 9.3, 7.3, 4.9, 9.9, 7));
        b.add(new Box(8.7, 3.3, 9.3, 10.8, 4.9, 9.9, 7));
        b.add(new Box(6.2, -0.6, 9.5, 7.2, 3.3, 9.8, 7));
        b.add(new Box(8.8, -1.6, 9.5, 9.8, 3.3, 9.8, 7));
        return new Shape3(sw, b);
    }

    /** The box model held as vanilla holds a tool ({@code item/handheld}, which leans its picture's corner forward). */
    static String modelJson() {
        String held = "\"display\":{\"thirdperson_righthand\":" + held(-90, 10, 0, 4, 0.5, 0.85)
                + ",\"thirdperson_lefthand\":" + held(90, -10, 0, 4, 0.5, 0.85)
                + ",\"firstperson_righthand\":" + held(-90, -20, 1.13, 3.2, 1.13, 0.68)
                + ",\"firstperson_lefthand\":" + held(90, 20, 1.13, 3.2, 1.13, 0.68) + "},";
        return "{" + held + DressArt.modelJson(FLUTE, shape()).substring(1);
    }

    private static String held(int y, int z, double tx, double ty, double tz, double scale) {
        return "{\"rotation\":[0," + y + "," + z + "],\"translation\":[" + tx + "," + ty + "," + tz + "],\"scale\":["
                + scale + "," + scale + "," + scale + "]}";
    }

    // ---- the pictures over the hot bar -------------------------------------------------------------------------------

    /** The picture of {@code said}, {@link #WIDE} by {@link #TALL}, its last {@link #FOOT} rows clear. */
    static int[] picture(Said said) {
        Paint left = new Paint();
        Paint right = new Paint();
        switch (said) {
            case AT_HOME -> {
                left.copy(DressArt.icon(DressArt.CALL));
                house(right, true);
                right.outline();
            }
            case GO_OUTSIDE -> {
                house(left, false);
                left.outline();
                left.fill(poly(15, 21, 24, 21, 24, 16.5, 31.8, 24, 24, 31.5, 24, 27, 15, 27), 0xFFFFFF);
                left.fill(poly(16, 22.2, 25.2, 22.2, 25.2, 19.5, 30, 24, 25.2, 28.5, 25.2, 25.8, 16, 25.8), 0x43C05A);
                meadow(right);
                right.outline();
            }
            case FLUTE -> {
                left.copy(DressArt.icon(FLUTE));
                note(right, 6, 21, 0xC08BFF);
                note(right, 15, 13, 0x7CC4F2);
                note(right, 24, 24, 0xFFC83D);
                right.outline();
            }
            case GOODBYE -> {
                left.copy(DressArt.icon(DressArt.CALL));
                wave(right);
                right.outline();
            }
            case COMES -> {
                left.copy(DressArt.icon(FLUTE));
                right.copy(DressArt.icon(DressArt.CALL));
            }
            case HUNGRY -> {
                bubble(left);
                left.fill(line(16, 11, 12, 5.5, 2.2), 0x57B84B); // a carrot
                left.fill(line(16, 11, 16.5, 4.5, 2.2), 0x6BD05C);
                left.fill(line(16, 11, 20.5, 6, 2.2), 0x57B84B);
                left.fill(poly(11, 11.5, 13, 9.8, 19, 9.8, 21, 11.5, 17, 25.5, 15, 25.5), 0xFF8A24);
                left.over(line(12.6, 13.8, 16, 14.4, 1), 0xE56A0A);
                left.over(line(16.2, 18.4, 18.6, 18, 1), 0xE56A0A);
                left.outline();
                bubble(right);
                right.fill(circle(12.9, 17.4, 5.3).or(circle(19.1, 17.4, 5.3)).or(ellipse(16, 19.4, 7.4, 5.6)), 0xE8433F); // an apple
                right.over(ellipse(12, 15.6, 1.5, 2.2), 0xFF9A90);
                right.fill(line(16, 13, 16.8, 7.8, 1.7), 0x8A5A33);
                right.fill(ellipse(20, 8.8, 3, 1.7), 0x57B84B);
                right.outline();
            }
            case OUCH -> {
                bubble(left);
                left.fill(WandArt.heart(16, 15.5, 8.2), 0xFF4F6E);
                left.fill(line(9.5, 20.5, 22.5, 10.5, 4.6), 0xF6CFA0); // a plaster
                left.over(line(14.2, 17, 17.8, 14, 4.2), 0xFFE9CC);
                left.outline();
                bubble(right);
                right.fill(rect(13.6, 6, 18.4, 13), 0xD6ECF8); // a potion
                right.fill(rect(13, 4.6, 19, 7.2), 0xB9824A);
                right.fill(circle(16, 17.6, 6.9), 0xD6ECF8);
                right.over(circle(16, 17.8, 5.4).and((x, y) -> y > 15), 0xFF4F7B);
                right.over(circle(13.6, 17.6, 1.1), 0xFFFFFF);
                right.outline();
            }
            case WAITS -> {
                left.copy(DressArt.icon(DressArt.CALL));
                hourglass(right);
                right.outline();
            }
            default -> {
                left.copy(DressArt.icon(FLUTE));
                bag(right);
                right.outline();
            }
        }
        int[] out = new int[WIDE * TALL];
        for (int y = 0; y < N; y++) {
            System.arraycopy(left.px, y * N, out, y * WIDE, N);
            System.arraycopy(right.px, y * N, out, y * WIDE + N + 4, N);
        }
        return out;
    }

    /** A little house with a red roof and a round door, lit and with a heart over it when somebody waits there. */
    private static void house(Paint p, boolean lit) {
        p.fill(rect(21, 6, 25, 13), 0xB5654A); // the chimney
        p.fill(rect(5, 15, 27, 30.5), 0xFFE9C4);
        p.over(rect(5, 27.5, 27, 30.5), 0xE3BF8C);
        p.fill(poly(1, 17, 16, 3.5, 31, 17), 0xE8594F);
        p.over(poly(1, 17, 31, 17, 29, 15, 3, 15), 0xB93C3A);
        p.over(round(12, 19.5, 20, 33, 4), 0x8A5A33);
        p.over(circle(18, 25.5, 0.9), DressArt.GOLD);
        p.over(rect(6.8, 19.5, 10.8, 23.5), lit ? 0xFFD95E : 0x8FCBEF);
        p.over(rect(21.2, 19.5, 25.2, 23.5), lit ? 0xFFD95E : 0x8FCBEF);
        if (lit) {
            p.over(WandArt.heart(16, 11.5, 3.4), 0xFFFFFF);
        }
    }

    /** Outside: a big sun over a green hill with flowers. */
    private static void meadow(Paint p) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            p.fill(line(16 + 8.5 * Math.cos(a), 11.5 + 8.5 * Math.sin(a), 16 + 10.6 * Math.cos(a),
                    11.5 + 10.6 * Math.sin(a), 2), 0xFFB52E);
        }
        p.fill(circle(16, 11.5, 6.6), 0xFFD23B);
        p.over(circle(14.5, 10, 3.4), 0xFFEE9A);
        p.fill(ellipse(16, 33, 17, 11), 0x5CC25A);
        p.over(ellipse(16, 38, 19, 11), 0x43A047);
        for (double[] f : new double[][]{{8, 27}, {16, 25}, {24, 27.5}}) {
            p.over(circle(f[0], f[1], 1.8), f[0] == 16 ? 0xFFFFFF : 0xFF8FC8);
            p.over(circle(f[0], f[1], 0.7), 0xFFD23B);
        }
    }

    /** A white bubble. */
    private static void bubble(Paint p) {
        p.fill(circle(16, 15.2, 14.6), 0xFFFFFF);
        p.over(circle(16, 15.2, 14.6).minus(circle(14.6, 13.6, 14)), 0xDCEBFA);
        p.fill(circle(16, 30.2, 1.6), 0xFFFFFF);
    }

    /** A hand that waves, with a line on each side for which way. */
    private static void wave(Paint p) {
        int skin = 0xFFC79A;
        double[][] fingers = {{11.4, 17, 7.6, 8.4}, {14.6, 15, 12.8, 4.6}, {18, 15, 18.4, 4.4}, {21.2, 16.6, 23.8, 7.2}};
        for (double[] f : fingers) {
            p.fill(line(f[0], f[1], f[2], f[3], 3.9), skin);
        }
        p.fill(line(21.5, 23.5, 27.6, 17.6, 4.1), skin); // the thumb
        p.fill(round(9.4, 14, 23, 28.6, 5), skin);
        p.over(line(12, 26.4, 20.5, 26.4, 1.5), 0xE8A878);
        p.over(line(13.4, 20.4, 18.8, 19.2, 1.1), 0xE8A878);
        for (double[] m : new double[][]{{2.6, 13.4, 4, 8.6}, {5.6, 24.6, 3.4, 20.6}, {29.4, 12, 28, 7.2}}) {
            p.fill(line(m[0], m[1], m[2], m[3], 1.9), 0x7CC4F2);
        }
    }

    /** An hourglass, half run through. */
    private static void hourglass(Paint p) {
        p.fill(poly(9, 6, 23, 6, 23, 10, 17.8, 16.5, 23, 23, 23, 27, 9, 27, 9, 23, 14.2, 16.5, 9, 10), 0xD6ECF8);
        p.over(poly(10.5, 10.5, 21.5, 10.5, 17, 16.2, 15, 16.2), 0xFFC83D); // the sand still to run
        p.over(line(16, 15, 16, 24, 1.6), 0xFFC83D);
        p.over(poly(10, 27, 10, 25.5, 16, 20.8, 22, 25.5, 22, 27), 0xFFC83D);
        p.over(line(11.2, 8, 11.2, 9.4, 1.3), 0xFFFFFF);
        for (double y : new double[]{2.5, 26.5}) { // its wooden foot, and the same on top
            p.fill(round(5.5, y, 26.5, y + 4.5, 1.6), 0xB9824A);
            p.over(rect(5.5, y + 3, 26.5, y + 4.5), 0x8A5A33);
        }
    }

    /** A bag so full it won't close. */
    private static void bag(Paint p) {
        p.fill(circle(10.5, 9, 3.6), 0x7CC4F2);
        p.fill(rect(14, 4, 20, 12), 0xE8594F);
        p.fill(circle(23, 9, 3.4), 0x7ED957);
        p.fill(round(4, 10.5, 28, 30.5, 6), 0xB9824A);
        p.over(round(4, 10.5, 28, 14.5, 1.5), 0x8A5A33);
        p.over(round(9, 19, 23, 27, 2), shade(0xB9824A, 1.2));
        p.over(circle(16, 19, 1.5), DressArt.GOLD);
    }

    /** How far the client moves the pen for a picture: to its last painted column, and one more. */
    static int advance(int[] picture) {
        for (int x = WIDE - 1; x >= 0; x--) {
            for (int y = 0; y < TALL; y++) {
                if (picture[y * WIDE + x] >>> 24 != 0) {
                    return x + 2;
                }
            }
        }
        return 1;
    }

    static String fontJson() {
        StringBuilder spaces = new StringBuilder();
        StringBuilder pictures = new StringBuilder();
        for (Said s : Said.values()) {
            int wide = advance(picture(s));
            int before = wide / 2;
            spaces.append(spaces.isEmpty() ? "" : ",").append(quoted(s.letter(0))).append(':').append(-before)
                    .append(',').append(quoted(s.letter(2))).append(':').append(before - wide);
            pictures.append(",{\"type\":\"bitmap\",\"file\":\"").append(ClubModels.NS).append(":font/").append(s.file())
                    .append(".png\",\"height\":").append(TALL).append(",\"ascent\":").append(TALL).append(",\"chars\":[")
                    .append(quoted(s.letter(1))).append("]}");
        }
        return "{\"providers\":[{\"type\":\"space\",\"advances\":{" + spaces + "}}" + pictures + "]}\n";
    }

    private static String quoted(String letter) {
        return String.format("\"\\u%04x\"", (int) letter.charAt(0));
    }

    static String picturePath(Said s) {
        return "assets/" + ClubModels.NS + "/textures/font/" + s.file() + ".png";
    }

    // ---- the files ---------------------------------------------------------------------------------------------------

    /** Every file of the flute's but its flat picture, which goes with {@link DressArt}'s own. */
    static void files(List<PackFile> out) {
        String hands = "[\"thirdperson_righthand\",\"thirdperson_lefthand\",\"firstperson_righthand\","
                + "\"firstperson_lefthand\"]";
        out.add(new PackFile(ClubModels.itemPath(FLUTE), utf8("{\"model\":{\"type\":\"minecraft:select\",\"property\":"
                + "\"minecraft:display_context\",\"cases\":[{\"when\":" + hands + ",\"model\":{\"type\":"
                + "\"minecraft:model\",\"model\":\"" + ClubModels.NS + ":item/" + DressArt.DIR + "/" + FLUTE + "\"}}],"
                + "\"fallback\":" + DressArt.flatDefinition(FLUTE) + "}}\n"), FLUTE, What.NAME));
        out.add(new PackFile(DressArt.wornModelPath(FLUTE), utf8(modelJson()), FLUTE, What.PATH));
        out.add(new PackFile(DressArt.sheetPath(FLUTE), DressArt.png(DressArt.sheet(shape().swatches()), 16, 16), FLUTE,
                What.PATH));
        out.add(new PackFile(FONT_PATH, utf8(fontJson()), null, What.NAME)); // always this one: it measures the pictures
        for (Said s : Said.values()) {
            out.add(new PackFile(picturePath(s), DressArt.png(picture(s), WIDE, TALL), null, What.PATH));
        }
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
