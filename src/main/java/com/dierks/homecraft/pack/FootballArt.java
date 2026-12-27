package com.dierks.homecraft.pack;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The little footballers, the ball, the grass and the crowd of the Parlor's big screen, painted here in code as the letters
 * of a font of our own, {@code hcm:football}. A letter in a text display is a flat picture anyone can tint, always as bright
 * as it was painted: a screen shines, a box model lying flat on a wall would be drawn half dark.
 *
 * <p>A footballer is built of blocks, seen from the high seats at the side line ({@link #LOOK_DOWN}), {@link #DIRS} ways round
 * in {@link Pose}, and cut into {@link #LAYERS} sheets: what always has the same colour (skin, face mask, shoes, a dark
 * rim), and in shades of grey, to be tinted, shirt, trousers, helmet and trimmings. The five letters are written over each
 * other, a step back after each ({@link #BACK}). No team's logo anywhere. Nothing is painted half see-through: the game lets a
 * letter hide what is behind it even where it is glass, and the black wall would show.
 *
 * <p>In the pack: {@code assets/hcm/font/football.json} and {@code textures/font/football_<sheet>.png}; the owner's drop-in
 * may bring a PNG at the same path. Pure: no server.
 */
public final class FootballArt {

    /** The font, and the one line of the language file ({@link PackModels#lang}): with the pack the first, else the second. */
    public static final String FONT = "football";
    public static final String EITHER = "hcm.either";

    /** A footballer's picture is this many pixels square, his feet this far down in it, and a letter's point is two pixels. */
    public static final int CELL = 40;
    public static final int FEET = 33;
    public static final int DIRS = 16;
    public static final int LAYERS = 5;
    /** What each sheet is, bottom to top. */
    public static final int FIXED = 0;
    public static final int SHIRT = 1;
    public static final int TROUSERS = 2;
    public static final int HELMET = 3;
    public static final int TRIM = 4;
    /** How far down the camera looks, degrees. */
    static final double LOOK_DOWN = 21;

    /** The last two are the officials' alone: arms straight out to both sides, and crossed over the head. */
    public enum Pose {
        STAND, SET, RUN0, RUN1, RUN2, RUN3, BLOCK, AIM, THROW, KICK, CATCH, DOWN, JOY0, JOY1, DANCE0, DANCE1, WIDE, CROSS
    }

    /** What a footballer does: the first of them all. */
    public static final java.util.List<Pose> PLAYER = java.util.List.of(Pose.values()).subList(0, Pose.WIDE.ordinal());

    /** A digit on a shirt, pixels. */
    static final int DIGIT_W = 3;
    static final int DIGIT_H = 5;
    private static final int DIGIT_CELL = 5;
    private static final int SIGNS = 32;

    /** Pixels to a yard in the grass and the crowd, and how high their pictures are. */
    public static final int YARD = 8;
    public static final int GRASS_HIGH = 154;
    public static final int CROWD_HIGH = 18;
    public static final int CROWDS = 24;
    /** The ball's, the ring's and the goal's pictures. */
    public static final int BALL_W = 16;
    public static final int BALL_H = 16;
    public static final int RING_W = 32;
    public static final int RING_H = 12;
    public static final int GOAL_W = 24;
    public static final int GOAL_H = 96;

    private static final int MEN = 0xE000;
    private static final int GRASS = 0xE600;
    private static final int CROWD = 0xEC00;
    private static final int FANS = 0xEC40;
    private static final int BENCH = 0xEC80;
    private static final int THINGS = 0xE780;
    private static final int REFEREES = 0xE800;
    /** The digits, a row for each height they stand at in the picture; and steps of half a point to either side. */
    private static final int NUMBERS = 0xE900;
    private static final int STEPS = 0xEB60;
    private static final int FALLING = 0xED00;
    /** Back over a footballer's letter; back over the gap after any letter; one empty yard. */
    public static final char BACK = '\uE7F0';
    public static final char CLOSE = '\uE7F1';
    public static final char EMPTY_YARD = '\uE7F2';
    /** Back over ten yards of letters. */
    public static final char BACK_TEN = '\uE7F3';
    /** Back over the flag, and over a row of the rain or the snow. */
    public static final char BACK_FLAG = '\uE7F4';
    public static final char BACK_SKY = '\uE7F5';
    /** What a referee ever does; both arms up is a touchdown, or a good kick. */
    public static final java.util.List<Pose> REFEREE = java.util.List.of(Pose.STAND, Pose.RUN0, Pose.RUN1, Pose.RUN2, Pose.RUN3, Pose.JOY0,
            Pose.THROW, Pose.WIDE, Pose.CROSS);
    /** The bench's letters are this many pixels high. */
    public static final int BENCH_HIGH = 14;
    public static final int BENCHES = 8;
    /** Rain and snow: square letters this many pixels wide, side by side and two rows of them, in so many steps of falling. */
    public static final int SKY = 128;
    public static final int RAIN_STEPS = 4;
    public static final int SNOW_STEPS = 16;
    public static final int MARKER_W = 10;
    public static final int MARKER_H = 26;
    public static final int FLAG_W = 40;
    public static final int FLAG_H = 48;
    public static final int FLAGS = 4;

    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)(assets/" + ClubModels.NS + "/textures/font/football_[a-z]+\\.png)$");

    private FootballArt() {
    }

    // ---- the letters -------------------------------------------------------------------------------------------------

    /** One sheet's letter of a footballer; the way he looks is counted from the right of the screen, toward the camera first. */
    public static char man(int layer, Pose pose, int dir) {
        return (char) (MEN + layer * 0x100 + pose.ordinal() * DIRS + Math.floorMod(dir, DIRS));
    }

    /** A referee, striped, in one letter with all his colours. */
    public static char referee(Pose pose, int dir) {
        return (char) (REFEREES + Math.max(0, REFEREE.indexOf(pose)) * DIRS + Math.floorMod(dir, DIRS));
    }

    /**
     * A number on a footballer's shirt, to be written after his last letter and to be tinted: it ends where it began. It always
     * lies flat toward us, on his back, his breast or his shoulder, or nobody could read it. At most two digits; {@code patch}
     * is the piece of shirt round them, for the arms and the helmet are often in the way. The digits are cut out of the patch:
     * the game writes letters in any order it likes, and nothing may lie on something else.
     */
    public static String number(String digits, Pose pose, int dir, boolean patch) {
        int n = digits.length();
        if (n == 0 || n > 2) {
            return "";
        }
        int[] at = CHEST[pose.ordinal()][Math.floorMod(dir, DIRS)];
        int row = NUMBERS + (at[1] - TOP) * SIGNS;
        int wide = DIGIT_W + 1;
        int x = at[0] - n * wide / 2; // pixels; the cursor stands behind his last letter, 21 points on
        StringBuilder b = new StringBuilder().append(step(x - CELL - 2 - (patch ? 1 : 0)));
        if (patch) {
            b.append((char) (row + 20)).append(step(1 - after(1)));
        }
        for (int i = 0; i < n; i++) {
            b.append((char) (row + digits.charAt(i) - '0' + (patch ? 10 : 0))).append(step(wide - after(wide)));
        }
        return b.append(step(CELL + 2 - x - n * wide)).toString();
    }

    /** How far the game goes on after a letter so many pixels wide, in half points. */
    private static int after(int wide) {
        return 2 * ((int) (0.5 + wide / 2.0) + 1);
    }

    /** Half a point to the right for each step, or to the left. */
    private static char step(int halves) {
        return (char) (STEPS + 60 + halves);
    }

    /** The people in the crowd who wear the home team's colour, to be written over {@link #crowd}. */
    public static char fans(int yard, boolean up) {
        return (char) (FANS + (up ? CROWDS : 0) + Math.floorMod(yard * 11, CROWDS));
    }

    /** The men on the bench at the far side line, and over them their shirts; {@code jump} 0 sitting, 1 and 2 jumping by turns. */
    public static char bench(int yard, boolean shirts, int jump) {
        return (char) (BENCH + (jump * 2 + (shirts ? 1 : 0)) * BENCHES + Math.floorMod(yard * 3, BENCHES));
    }

    /** One letter of the rain or the snow. */
    public static char falling(boolean snow, int step) {
        return (char) (FALLING + (snow ? 16 + Math.floorMod(step, SNOW_STEPS) : Math.floorMod(step, RAIN_STEPS)));
    }

    /** The same a row lower. */
    public static char fallingLow(boolean snow, int step) {
        return (char) (falling(snow, step) + 64);
    }

    /** A big flag in the wind, its staff's foot in the middle of the picture's foot; and over it its stripe. */
    public static char flag(int wind, boolean stripe) {
        return (char) (THINGS + 32 + Math.floorMod(wind, FLAGS) + (stripe ? FLAGS : 0));
    }

    /** The orange stake at the side line where the first down is. */
    public static final char MARKER = (char) (THINGS + 24);

    /** What the grass shows in the yard from {@code yard} to the next: small marks, or a piece of a number. */
    public static char grass(int yard) {
        int ten = Math.floorMod(yard + 5, 10) - 5; // -5 to 4: how far from the nearest ten
        int line = yard - ten;
        if (line >= 10 && line <= 90 && ten >= -2 && ten <= 1) {
            int number = Math.min(line, 100 - line) / 10; // 1 to 5
            return (char) (GRASS + 16 + (number - 1) * 4 + ten + 2);
        }
        if (yard == 0) {
            return bare(yard);
        }
        return (char) (GRASS + (Math.floorMod(yard, 5) == 0 ? 0 : 1 + Math.floorMod(yard * 7, 6)));
    }

    /** A yard of an end zone or beyond: only a little life in the grass, and the orange pylons at its corners. */
    public static char bare(int yard) {
        if (yard == -10 || yard == 0 || yard == 100 || yard == 109) {
            return (char) (GRASS + (yard == 109 ? 15 : 14));
        }
        return (char) (GRASS + 8 + Math.floorMod(yard * 5, 6));
    }

    /** The crowd over a yard, sitting or up with its arms in the air. */
    public static char crowd(int yard, boolean up) {
        return (char) (CROWD + (up ? CROWDS : 0) + Math.floorMod(yard * 11, CROWDS));
    }

    /** The ball: 0 level, 1 rising to the right, 2 falling to the right. */
    public static char ball(int tilt) {
        return (char) (THINGS + tilt);
    }

    public static final char SHADOW = (char) (THINGS + 3);
    public static final char RING = (char) (THINGS + 8);
    /** The goal at the right end, and at the left. */
    public static final char GOAL_RIGHT = (char) (THINGS + 12);
    public static final char GOAL_LEFT = (char) (THINGS + 13);

    // ---- the pack ----------------------------------------------------------------------------------------------------

    private static volatile Map<String, byte[]> painted;

    static String texturePath(String sheet) {
        return "assets/" + ClubModels.NS + "/textures/font/football_" + sheet + ".png";
    }

    static Map<String, byte[]> files(Set<String> repainted) {
        Map<String, byte[]> all = painted;
        if (all == null) {
            all = paint();
            painted = all;
        }
        Map<String, byte[]> out = new LinkedHashMap<>(all);
        out.keySet().removeAll(repainted);
        return out;
    }

    static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches()) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    /** The files of ours that the owner's drop-in stands in for. */
    static Set<String> leftOut(Set<String> repainted) {
        Set<String> out = new TreeSet<>(repainted);
        out.removeIf(p -> !TEXTURE.matcher(p).matches());
        return out;
    }

    private static Map<String, byte[]> paint() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        StringBuilder font = new StringBuilder("{\"providers\":[\n");
        int[][] men = men();
        out.put(texturePath("referee"), DressArt.png(referees(), CELL * DIRS, CELL * REFEREE.size()));
        provider(font, "referee", FEET / 2 - 2, CELL / 2, REFEREES, DIRS, REFEREE.size());
        for (int l = 0; l < LAYERS; l++) {
            String sheet = new String[]{"plain", "shirt", "trousers", "helmet", "trim"}[l];
            out.put(texturePath(sheet), DressArt.png(men[l], CELL * DIRS, CELL * PLAYER.size()));
            provider(font, sheet, FEET / 2 - 2, CELL / 2, MEN + l * 0x100, DIRS, PLAYER.size());
        }
        out.put(texturePath("numbers"), DressArt.png(numbers(), SIGNS * DIGIT_CELL, CELL * TOPS));
        provider(font, "numbers", FEET / 2 - 2, CELL / 2, NUMBERS, SIGNS, TOPS);
        out.put(texturePath("grass"), DressArt.png(grassSheet(), YARD * 16, GRASS_HIGH * 3));
        provider(font, "grass", GRASS_HIGH / 2, GRASS_HIGH / 2, GRASS, 16, 3);
        int[][] crowd = crowdSheets();
        out.put(texturePath("crowd"), DressArt.png(crowd[0], YARD * CROWDS, CROWD_HIGH * 2));
        provider(font, "crowd", CROWD_HIGH / 2, CROWD_HIGH / 2, CROWD, CROWDS, 2);
        out.put(texturePath("fans"), DressArt.png(crowd[1], YARD * CROWDS, CROWD_HIGH * 2));
        provider(font, "fans", CROWD_HIGH / 2, CROWD_HIGH / 2, FANS, CROWDS, 2);
        out.put(texturePath("bench"), DressArt.png(bench(), YARD * BENCHES, BENCH_HIGH * 6));
        provider(font, "bench", BENCH_HIGH / 2, BENCH_HIGH / 2, BENCH, BENCHES, 6);
        out.put(texturePath("rain"), DressArt.png(rain(), SKY * RAIN_STEPS, SKY));
        provider(font, "rain", SKY / 2, SKY / 2, FALLING, RAIN_STEPS, 1);
        provider(font, "rain", 0, SKY / 2, FALLING + 64, RAIN_STEPS, 1);
        out.put(texturePath("snow"), DressArt.png(snow(), SKY * SNOW_STEPS / 2, SKY * 2));
        provider(font, "snow", SKY / 2, SKY / 2, FALLING + 16, SNOW_STEPS / 2, 2);
        provider(font, "snow", 0, SKY / 2, FALLING + 80, SNOW_STEPS / 2, 2);
        out.put(texturePath("marker"), DressArt.png(marker(), MARKER_W, MARKER_H));
        provider(font, "marker", MARKER_H / 2, MARKER_H / 2, MARKER, 1, 1);
        out.put(texturePath("flag"), DressArt.png(flags(), FLAG_W * FLAGS, FLAG_H * 2));
        provider(font, "flag", FLAG_H / 2, FLAG_H / 2, THINGS + 32, FLAGS, 2);
        out.put(texturePath("ball"), DressArt.png(balls(), BALL_W * 4, BALL_H));
        provider(font, "ball", BALL_H / 2, BALL_H / 2, THINGS, 4, 1);
        out.put(texturePath("ring"), DressArt.png(ring(), RING_W, RING_H));
        provider(font, "ring", RING_H / 2, RING_H / 2, THINGS + 8, 1, 1);
        out.put(texturePath("goal"), DressArt.png(goals(), GOAL_W * 2, GOAL_H));
        provider(font, "goal", GOAL_H / 2, GOAL_H / 2, THINGS + 12, 2, 1);
        font.append("{\"type\":\"space\",\"advances\":{\"").append(BACK).append("\":").append(-CELL / 2 - 1).append(",\"").append(CLOSE)
                .append("\":-1,\"").append(EMPTY_YARD).append("\":").append(YARD / 2)
                .append(",\"").append(BACK_TEN).append("\":").append(-10 * YARD / 2)
                .append(",\"").append(BACK_FLAG).append("\":").append(-FLAG_W / 2 - 1).append(",\"").append(BACK_SKY).append("\":").append(-4 * SKY / 2);
        for (int h = -60; h <= 60; h++) {
            font.append(",\"").append(step(h)).append("\":").append(h / 2.0);
        }
        font.append("}}\n]}\n");
        out.put("assets/" + ClubModels.NS + "/font/" + FONT + ".json", font.toString().getBytes(StandardCharsets.UTF_8));
        return out;
    }

    private static void provider(StringBuilder font, String sheet, int ascent, int height, int first, int columns, int rows) {
        font.append("{\"type\":\"bitmap\",\"file\":\"").append(ClubModels.NS).append(":font/football_").append(sheet)
                .append(".png\",\"ascent\":").append(ascent).append(",\"height\":").append(height).append(",\"chars\":[");
        for (int r = 0; r < rows; r++) {
            font.append(r == 0 ? "\"" : ",\"");
            for (int c = 0; c < columns; c++) {
                font.append((char) (first + r * columns + c));
            }
            font.append('"');
        }
        font.append("]},\n");
    }

    // ---- the footballers ---------------------------------------------------------------------------------------------

    /** A turn and a shift in space: right of him, up, before him. */
    private record Turn(double[] m) {

        static final Turn NONE = new Turn(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

        Turn then(double[] o) {
            double[] r = new double[12];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 4; j++) {
                    r[i * 4 + j] = m[i * 4] * o[j] + m[i * 4 + 1] * o[4 + j] + m[i * 4 + 2] * o[8 + j] + (j == 3 ? m[i * 4 + 3] : 0);
                }
            }
            return new Turn(r);
        }

        Turn at(double r, double u, double f) {
            return then(new double[]{1, 0, 0, r, 0, 1, 0, u, 0, 0, 1, f});
        }

        /** Swings what hangs down forward (and what stands up backward). */
        Turn swing(double degrees) {
            double c = Math.cos(Math.toRadians(degrees));
            double s = Math.sin(Math.toRadians(degrees));
            return then(new double[]{1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0});
        }

        /** Swings what hangs down out to his right. */
        Turn aside(double degrees) {
            double c = Math.cos(Math.toRadians(degrees));
            double s = Math.sin(Math.toRadians(degrees));
            return then(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        }
    }

    private enum Part {
        CHEST, SHOULDERS, HEAD, MASK, SLEEVE, ARM, HAND, THIGH, SHIN, SHOE
    }

    private record Box(Part part, Turn turn, double r0, double u0, double f0, double r1, double u1, double f1, int which) {
    }

    /**
     * The blocks of a pose. Arms and legs: how far each swings forward at the shoulder or hip and bends at the elbow or knee.
     */
    private static java.util.List<Box> body(Pose p) {
        double lean = 4;
        double low = 0;
        double back = 0;
        double[] arm = {6, 12, 6, 12}; // left shoulder, left elbow, right shoulder, right elbow
        double[] leg = {0, 0, 0, 0};
        double wide = 8;
        switch (p) {
            case STAND -> leg = new double[]{4, -4, -4, -2};
            case SET -> {
                lean = 52;
                low = 3.5;
                back = -2;
                leg = new double[]{58, -78, 24, -66};
                arm = new double[]{52, 0, 40, 40};
            }
            case RUN0 -> {
                lean = 16;
                leg = new double[]{42, -20, -34, -34};
                arm = new double[]{-48, 70, 46, 80};
            }
            case RUN1 -> {
                lean = 16;
                low = -0.7;
                leg = new double[]{6, -6, 22, -86};
                arm = new double[]{-12, 75, 14, 80};
            }
            case RUN2 -> {
                lean = 16;
                leg = new double[]{-34, -34, 42, -20};
                arm = new double[]{46, 80, -48, 70};
            }
            case RUN3 -> {
                lean = 16;
                low = -0.7;
                leg = new double[]{22, -86, 6, -6};
                arm = new double[]{14, 80, -12, 75};
            }
            case BLOCK -> {
                lean = 26;
                low = 1.6;
                leg = new double[]{40, -52, -14, -30};
                arm = new double[]{86, 26, 92, 20};
                wide = -4;
            }
            case AIM -> {
                lean = -6;
                leg = new double[]{26, -14, -20, -8};
                arm = new double[]{64, 10, 132, 112};
                wide = 22;
            }
            case THROW -> {
                lean = 18;
                leg = new double[]{38, -24, -30, -14};
                arm = new double[]{-24, 40, 112, 6};
            }
            case KICK -> {
                lean = -10;
                leg = new double[]{-8, -6, 78, -8};
                arm = new double[]{74, 10, -34, 14};
                wide = 26;
            }
            case CATCH -> {
                lean = 2;
                leg = new double[]{26, -20, -18, -20};
                arm = new double[]{138, 22, 142, 22};
                wide = -10;
            }
            case JOY0 -> {
                lean = -4;
                low = -1.5;
                leg = new double[]{34, -64, -8, -40};
                arm = new double[]{170, 4, 170, 4};
                wide = -24;
            }
            case JOY1 -> {
                lean = 0;
                leg = new double[]{10, -8, -8, -4};
                arm = new double[]{172, 14, 172, 14};
                wide = -40;
            }
            case DANCE0 -> { // one knee up, one fist to the sky
                lean = 5;
                leg = new double[]{74, -92, -6, -8};
                arm = new double[]{158, 18, 46, 104};
                wide = 14;
            }
            case DANCE1 -> {
                lean = 5;
                leg = new double[]{-6, -8, 74, -92};
                arm = new double[]{46, 104, 158, 18};
                wide = 14;
            }
            case WIDE -> {
                arm = new double[]{0, 0, 0, 0};
                wide = 86;
            }
            case CROSS -> {
                arm = new double[]{170, 6, 170, 6};
                wide = 24;
            }
            default -> {
            }
        }
        Turn all = Turn.NONE.at(0, 9 - low, back);
        if (p == Pose.DOWN) { // flat on his front, arms ahead
            all = Turn.NONE.at(0, 4, -7.5).swing(-86);
            lean = 0;
            arm = new double[]{120, 50, 112, 60};
            leg = new double[]{6, -20, -6, -6};
            wide = 16;
        }
        java.util.List<Box> out = new java.util.ArrayList<>();
        Turn chest = all.swing(-lean);
        out.add(new Box(Part.CHEST, chest, -4, 0, -2.6, 4, 7.5, 2.6, 0));
        out.add(new Box(Part.SHOULDERS, chest, -6.2, 5.4, -3.2, 6.2, 9.4, 3.2, 0));
        Turn head = chest.at(0, 9.2, 0.6).swing(p == Pose.DOWN ? 60 : lean * 0.8);
        out.add(new Box(Part.HEAD, head, -3.7, 0, -3.8, 3.7, 6, 3.6, 0));
        out.add(new Box(Part.HEAD, head, -2.7, 6, -2.8, 2.7, 7.2, 2.8, 0));
        out.add(new Box(Part.MASK, head, -2.7, 0.2, 3.6, 2.7, 3.2, 5.2, 0));
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 2;
            Turn a = chest.at(side * 6.6, 8.4, 0).aside(side * wide).swing(arm[i]);
            out.add(new Box(Part.SLEEVE, a, -1.7, -4, -1.8, 1.7, 0.8, 1.8, side));
            Turn e = a.at(0, -4, 0).swing(arm[i + 1]);
            double reach = arm[i] > 125 ? 1.7 : 0; // arms up are seen over the helmet
            out.add(new Box(Part.ARM, e, -1.4, -3.4 - reach, -1.4, 1.4, 0.4, 1.4, side));
            out.add(new Box(Part.HAND, e, -1.6, -5.4 - reach, -1.6, 1.6, -3.4 - reach, 1.6, side));
            Turn t = all.at(side * 2.2, 0.6, 0).swing(leg[i]);
            out.add(new Box(Part.THIGH, t, -1.9, -5, -2.2, 1.9, 0.4, 2.2, side));
            Turn k = t.at(0, -4.8, 0).swing(leg[i + 1]);
            out.add(new Box(Part.SHIN, k, -1.6, -3.4, -1.7, 1.6, 0.4, 1.7, side));
            out.add(new Box(Part.SHOE, k, -1.8, -5, -1.8, 1.8, -3.4, 2.8, side));
        }
        return out;
    }

    /** The middle of his shirt in his picture by pose and way, and there the top row of a number's pixels. */
    private static final int[][][] CHEST = new int[Pose.values().length][DIRS][];
    private static final int TOP;
    private static final int TOPS;

    static {
        double down = Math.toRadians(LOOK_DOWN);
        int top = CELL;
        int low = 0;
        for (Pose p : PLAYER) {
            double[] m = body(p).getFirst().turn.m;
            double up = p == Pose.DOWN ? 4 : 5.8;
            double r = m[1] * up + m[3];
            double u = m[5] * up + m[7];
            double f = m[9] * up + m[11];
            for (int d = 0; d < DIRS; d++) {
                double way = 2 * Math.PI * d / DIRS;
                double along = -Math.sin(way) * r + Math.cos(way) * f;
                double near = Math.cos(way) * r + Math.sin(way) * f;
                int y = (int) Math.round(FEET - (u * Math.cos(down) - near * Math.sin(down)) - DIGIT_H / 2.0);
                CHEST[p.ordinal()][d] = new int[]{(int) Math.round(CELL / 2.0 + along), y};
                top = Math.min(top, y);
                low = Math.max(low, y);
            }
        }
        TOP = top;
        TOPS = low - top + 1;
    }

    private static final int SKIN = 0x9A6A48;
    private static final int RIM = 0xFF14171B;

    /** All sheets, each {@link #DIRS} pictures wide and one row a pose. */
    static int[][] men() {
        int wide = CELL * DIRS;
        int[][] sheets = new int[LAYERS][wide * CELL * PLAYER.size()];
        for (Pose p : PLAYER) {
            java.util.List<Box> body = body(p);
            for (int d = 0; d < DIRS; d++) {
                int[][] one = man(body, 2 * Math.PI * d / DIRS, false);
                for (int l = 0; l < LAYERS; l++) {
                    for (int y = 0; y < CELL; y++) {
                        System.arraycopy(one[l], y * CELL, sheets[l], (p.ordinal() * CELL + y) * wide + d * CELL, CELL);
                    }
                    // a letter ends at its last painted column: one hardly there makes them all as wide
                    int last = (p.ordinal() * CELL + CELL - 1) * wide + d * CELL + CELL - 1;
                    if (sheets[l][last] == 0) {
                        sheets[l][last] = 0x01000000;
                    }
                }
            }
        }
        return sheets;
    }

    /** The referees' one sheet: a row for each of {@link #REFEREE}. */
    static int[] referees() {
        int wide = CELL * DIRS;
        int[] sheet = new int[wide * CELL * REFEREE.size()];
        for (int p = 0; p < REFEREE.size(); p++) {
            java.util.List<Box> body = body(REFEREE.get(p));
            for (int d = 0; d < DIRS; d++) {
                int[] one = man(body, 2 * Math.PI * d / DIRS, true)[FIXED];
                for (int y = 0; y < CELL; y++) {
                    System.arraycopy(one, y * CELL, sheet, (p * CELL + y) * wide + d * CELL, CELL);
                }
                sheet[(p * CELL + CELL - 1) * wide + d * CELL + CELL - 1] = 0x01000000;
            }
        }
        return sheet;
    }

    private static int[][] man(java.util.List<Box> body, double heading, boolean referee) {
        int[][] out = new int[LAYERS][CELL * CELL];
        double[] deep = new double[CELL * CELL];
        java.util.Arrays.fill(deep, Double.NEGATIVE_INFINITY);
        double down = Math.toRadians(LOOK_DOWN);
        double[] right = {-Math.sin(heading), 0, Math.cos(heading)}; // on the field: along, up, toward the camera
        double[] ahead = {Math.cos(heading), 0, Math.sin(heading)};
        double[] eye = {0, Math.sin(down), Math.cos(down)};
        for (int py = 0; py < CELL; py++) {
            for (int px = 0; px < CELL; px++) {
                double sx = px + 0.5 - CELL / 2.0;
                double sy = FEET - py - 0.5;
                // a point of the ray: sx along, sy up the screen
                double[] from = {sx, sy * Math.cos(down), -sy * Math.sin(down)};
                double[] a = {dot(from, right), from[1], dot(from, ahead)};
                double[] v = {-dot(eye, right), -eye[1], -dot(eye, ahead)};
                for (Box b : body) {
                    if (referee && b.part == Part.MASK) {
                        continue;
                    }
                    double[] hit = hit(b, a, v);
                    if (hit != null && -hit[0] > deep[py * CELL + px]) {
                        deep[py * CELL + px] = -hit[0];
                        double[] n = {hit[4], hit[5], hit[6]};
                        double[] m = b.turn.m;
                        // his own right, up, ahead, then on the field
                        double[] w = {m[0] * n[0] + m[1] * n[1] + m[2] * n[2], m[4] * n[0] + m[5] * n[1] + m[6] * n[2],
                                m[8] * n[0] + m[9] * n[1] + m[10] * n[2]};
                        double along = w[0] * right[0] + w[2] * ahead[0];
                        double near = w[0] * right[2] + w[2] * ahead[2];
                        double light = Math.min(1, 0.62 + 0.38 * Math.max(0, w[1]) + 0.26 * Math.max(0, near) - 0.1 * along);
                        for (int l = 0; l < LAYERS; l++) {
                            out[l][py * CELL + px] = 0;
                        }
                        if (referee) {
                            out[FIXED][py * CELL + px] = shade(0xFF000000 | stripes(b, hit), light);
                        } else {
                            colour(b, hit, light, out, py * CELL + px);
                        }
                    }
                }
            }
        }
        // where one part stands well before another, a darker seam; round all of him a dark rim
        double[] was = deep.clone();
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                int i = y * CELL + x;
                boolean solid = was[i] > Double.NEGATIVE_INFINITY;
                boolean beside = false;
                boolean before = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    if (nx >= 0 && ny >= 0 && nx < CELL && ny < CELL && was[ny * CELL + nx] > Double.NEGATIVE_INFINITY) {
                        beside = true;
                        before |= solid && was[ny * CELL + nx] > was[i] + 2.4;
                    }
                }
                if (!solid && beside) {
                    out[FIXED][i] = RIM;
                } else if (before) {
                    for (int l = 0; l < LAYERS; l++) {
                        out[l][i] = shade(out[l][i], 0.6);
                    }
                }
            }
        }
        return out;
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /** Where a ray meets a box: how far, the spot in the box's own measures and the side's outward direction; or null. */
    private static double[] hit(Box b, double[] from, double[] way) {
        double[] m = b.turn.m;
        double[] o = {from[0] - m[3], from[1] - m[7], from[2] - m[11]};
        double[] a = new double[3];
        double[] v = new double[3];
        for (int j = 0; j < 3; j++) {
            a[j] = m[j] * o[0] + m[4 + j] * o[1] + m[8 + j] * o[2];
            v[j] = m[j] * way[0] + m[4 + j] * way[1] + m[8 + j] * way[2];
        }
        double[] lo = {b.r0, b.u0, b.f0};
        double[] hi = {b.r1, b.u1, b.f1};
        double in = Double.NEGATIVE_INFINITY;
        double out = Double.POSITIVE_INFINITY;
        int axis = 0;
        for (int j = 0; j < 3; j++) {
            if (Math.abs(v[j]) < 1e-9) {
                if (a[j] < lo[j] || a[j] > hi[j]) {
                    return null;
                }
                continue;
            }
            double p = (lo[j] - a[j]) / v[j];
            double q = (hi[j] - a[j]) / v[j];
            if (Math.min(p, q) > in) {
                in = Math.min(p, q);
                axis = j;
            }
            out = Math.min(out, Math.max(p, q));
        }
        if (in > out) {
            return null;
        }
        double[] n = new double[3];
        n[axis] = v[axis] > 0 ? -1 : 1;
        return new double[]{in, a[0] + v[0] * in, a[1] + v[1] * in, a[2] + v[2] * in, n[0], n[1], n[2]};
    }

    private static void colour(Box b, double[] h, double light, int[][] out, int i) {
        double r = h[1];
        double u = h[2];
        double f = h[3];
        int layer;
        int rgb = 0xFFFFFF;
        switch (b.part) {
            case CHEST -> layer = u < 0.9 ? TRIM : SHIRT;
            case SHOULDERS -> layer = SHIRT;
            case HEAD -> {
                boolean front = h[6] > 0.5 && u < 5 && Math.abs(r) < 3 || Math.abs(h[4]) > 0.5 && f > 1.9 && u < 4.4;
                boolean ear = Math.abs(h[4]) > 0.5 && u > 2 && u < 3.4 && f > -1 && f < 0.6;
                if (front || ear) {
                    layer = FIXED; // the face
                    rgb = ear || u > 4 ? 0x2A2622 : SKIN;
                } else {
                    layer = Math.abs(r) < 1.1 ? TRIM : HELMET; // a stripe over the middle
                }
            }
            case MASK -> { // the bars before it
                layer = FIXED;
                rgb = u > 2.2 || u < 1.1 || Math.abs(r) < 0.6 ? 0xD5D9DE : 0x4A3324;
            }
            case SLEEVE -> layer = u < -2.4 && u > -3.4 ? TRIM : SHIRT;
            case ARM -> {
                layer = FIXED;
                rgb = SKIN;
            }
            case HAND -> {
                layer = FIXED;
                rgb = 0xE4E4E4;
            }
            case THIGH -> layer = Math.abs(h[4]) > 0.5 && Math.abs(f) < 0.8 ? TRIM : TROUSERS;
            case SHIN -> layer = u > -0.8 ? TROUSERS : u > -2 ? TRIM : FIXED;
            default -> {
                layer = FIXED;
                rgb = 0x26282C;
            }
        }
        if (b.part == Part.SHIN && layer == FIXED) {
            rgb = 0xEDEDED;
        }
        out[layer][i] = shade(0xFF000000 | rgb, light);
    }

    /** A referee's colours: a shirt in black and white stripes, white trousers, a black cap. */
    private static int stripes(Box b, double[] h) {
        return switch (b.part) {
            case CHEST, SHOULDERS -> Math.floorMod((int) Math.floor((Math.abs(h[4]) > 0.5 ? h[3] : h[1]) / 1.5 + 0.5), 2) == 0 ? 0x1C1C20 : 0xF4F4F4;
            case SLEEVE -> Math.floorMod((int) Math.floor(h[2] / 1.4), 2) == 0 ? 0x1C1C20 : 0xF4F4F4;
            case HEAD -> h[2] > 3.9 ? 0x1C1C20 : h[6] < -0.5 || Math.abs(h[4]) > 0.5 && h[3] < -0.6 ? 0x4A3324 : h[6] > 0.5 && h[2] > 2.6 && h[2] < 3.6 && Math.abs(h[1]) > 0.8
                    && Math.abs(h[1]) < 2.4 ? 0x2A2622 : 0xC08A62;
            case ARM, HAND -> 0xC08A62;
            case THIGH -> 0xF0F0F0;
            case SHIN -> h[2] > -1.6 ? 0xF0F0F0 : 0x1C1C20;
            default -> 0x1C1C20;
        };
    }

    private static int shade(int argb, double by) {
        int r = (int) Math.min(255, (argb >> 16 & 255) * by);
        int g = (int) Math.min(255, (argb >> 8 & 255) * by);
        int b = (int) Math.min(255, (argb & 255) * by);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** The digits of the shirts, narrow, in white; one row of pictures for each height they are ever at. */
    private static final String[] SMALL = {"####.##.##.####", ".#.##..#..#.###", "###..#####..###", "###..#.##..####", "#.##.####..#..#",
            "####..###..####", "####..####.####", "###..#..#.#..#.", "####.#####.####", "####.####..####"};

    /** In every row: the ten digits, the ten pieces of shirt they are cut out of (with the gap behind them), and its left edge. */
    private static int[] numbers() {
        int w = SIGNS * DIGIT_CELL;
        int[] px = new int[w * CELL * TOPS];
        for (int row = 0; row < TOPS; row++) {
            int top = row * CELL + TOP + row;
            for (int d = 0; d < 10; d++) {
                for (int y = -1; y <= DIGIT_H; y++) {
                    for (int x = 0; x <= DIGIT_W; x++) {
                        boolean inside = y >= 0 && y < DIGIT_H;
                        boolean on = inside && x < DIGIT_W && SMALL[d].charAt(y * DIGIT_W + x) == '#';
                        if (on) {
                            dot(px, w, d * DIGIT_CELL + x, top + y, 0xFFFFFFFF);
                        } else if (inside || x < DIGIT_W) {
                            dot(px, w, (10 + d) * DIGIT_CELL + x, top + y, 0xFFF6F6F6);
                        }
                    }
                }
                px[(row * CELL + CELL - 1) * w + d * DIGIT_CELL + DIGIT_W] = 0x01000000;
            }
            for (int y = 0; y < DIGIT_H; y++) {
                dot(px, w, 20 * DIGIT_CELL, top + y, 0xFFF6F6F6);
            }
        }
        return px;
    }

    // ---- the grass, the crowd, the ball ------------------------------------------------------------------------------

    /** The digits lying on the grass, squat as the camera sees them. */
    private static final String[][] DIGITS = {
            {".#####.", "##...##", "##...##", "##...##", "##...##", "##...##", ".#####."},
            {"..##...", ".###...", "..##...", "..##...", "..##...", "..##...", ".######"},
            {".#####.", "##...##", "....##.", "..###..", ".##....", "##.....", "#######"},
            {"######.", ".....##", ".....##", "..####.", ".....##", ".....##", "######."},
            {"##..##.", "##..##.", "##..##.", "#######", "....##.", "....##.", "....##."},
            {"#######", "##.....", "######.", ".....##", ".....##", "##...##", ".#####."}};

    /**
     * Three rows of sixteen yards: on a line and between lines, and bare ones; then the numbers 1 to 5, each with its nought in
     * four yards. The yard's left edge is the line.
     */
    private static int[] grassSheet() {
        int w = YARD * 16;
        int[] px = new int[w * GRASS_HIGH * 3];
        for (int n = 0; n < 48; n++) {
            boolean life = n < 36;
            if (!life) {
                continue;
            }
            int x0 = n % 16 * YARD;
            int y0 = n / 16 * GRASS_HIGH;
            Random r = new Random(n * 7919L + 5);
            for (int i = 0; i < (n >= 8 && n < 16 ? 0 : 34); i++) { // the painted end zones are plain
                int x = r.nextInt(YARD - 1);
                int y = r.nextInt(GRASS_HIGH);
                int c = r.nextInt(3) == 0 ? 0xFF37702E : 0xFF458339;
                px[(y0 + y) * w + x0 + x] = c;
                px[(y0 + y) * w + x0 + x + 1] = c;
            }
            if (n == 14 || n == 15) { // pylons, the far one and the near one
                for (int side = 0; side < 2; side++) {
                    for (int y = 0; y < 5; y++) {
                        for (int x = 0; x < 2; x++) {
                            dot(px, w, x0 + (n == 14 ? x : YARD - 1 - x), y0 + (side == 0 ? y : GRASS_HIGH - 1 - y), x == 0 ? 0xFFFF8A1E : 0xFFD9660A);
                        }
                    }
                }
            }
            int number = n >= 16 ? (n - 16) / 4 + 1 : 0;
            int piece = n >= 16 ? (n - 16) % 4 : 0;
            if (n >= 1 && n < 8 || number > 0 && piece != 2) { // a line has no marks of its own
                for (double z : new double[]{-26, -3.08, 3.08, 26}) {
                    int y = row(z);
                    for (int h = Math.abs(z) > 20 ? -2 : -1; h <= 1; h++) {
                        dot(px, w, x0, y0 + Math.max(0, Math.min(GRASS_HIGH - 1, y + h)), 0xFFE9EFE6);
                    }
                }
            }
            if (number > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    for (int x = 0; x < YARD; x++) {
                        for (int y = 0; y < 11; y++) {
                            int gx = (piece - 2) * YARD + x; // from the line
                            int gy = y;
                            if (side < 0) { // written for the other side of the field
                                gx = -1 - gx;
                                gy = 10 - y;
                            }
                            int d = gx < 0 ? number : 0;
                            int cx = gx < 0 ? gx + 12 : gx - 2;
                            int cy = gy * 7 / 11;
                            if (cx >= 0 && cx < 10 && DIGITS[d][cy].charAt(cx * 7 / 10) == '#') {
                                dot(px, w, x0 + x, y0 + row(side * 16.5) - 5 + y, 0xFFE9EFE6);
                            }
                        }
                    }
                }
            }
            for (int y = 0; y < GRASS_HIGH; y += GRASS_HIGH - 1) {
                if (px[(y0 + y) * w + x0 + YARD - 1] == 0) {
                    px[(y0 + y) * w + x0 + YARD - 1] = 0x01000000; // not seen, only there to make the letter this wide
                }
            }
        }
        return px;
    }

    private static int row(double z) {
        return (int) Math.floor((z + 26.65) / 53.3 * GRASS_HIGH);
    }

    private static void dot(int[] px, int w, int x, int y, int argb) {
        px[y * w + x] = argb;
    }

    private static final int[] SHIRTS = {0x8E2F36, 0x2F4B86, 0xB9B9BE, 0x55595F, 0xA8792E, 0x3B3F46, 0x6D4B82, 0x9C9FA6, 0x2F6E5E};

    /**
     * Three rows of people, only dots of colour, sitting and (the second half) on their feet with their arms up; and apart from
     * them everybody in the home team's colour, to be tinted.
     */
    private static int[][] crowdSheets() {
        int w = YARD * CROWDS;
        int[] px = new int[w * CROWD_HIGH * 2];
        int[] fans = new int[w * CROWD_HIGH * 2];
        for (int up = 0; up < 2; up++) {
            Random r = new Random(1920); // the same people
            int y0 = up * CROWD_HIGH;
            for (int y = 0; y < CROWD_HIGH; y++) {
                for (int x = 0; x < w; x++) {
                    px[(y0 + y) * w + x] = y % 6 == 5 ? 0xFF1B1E26 : 0xFF23272F;
                }
            }
            for (int row = 0; row < 3; row++) {
                for (int seat = 0; seat < w / 4; seat++) {
                    if (r.nextInt(12) == 0) {
                        continue;
                    }
                    int x = seat * 4 + (row & 1);
                    int y = row * 6 - up;
                    boolean fan = r.nextInt(5) < 2;
                    int shirt = fan ? 0xFFFFFF : SHIRTS[r.nextInt(SHIRTS.length)];
                    double dim = 0.6 + 0.13 * row + 0.12 * up;
                    int skin = shade(0xFF000000 | (r.nextInt(3) == 0 ? 0x7A5138 : 0xC79A78), dim);
                    int[] on = fan ? fans : px;
                    for (int dx = 0; dx < 3; dx++) {
                        for (int dy = 3; dy < 5 + up; dy++) {
                            dot(on, w, Math.min(w - 1, x + dx), y0 + y + dy, shade(0xFF000000 | shirt, dy > 3 ? dim * 0.85 : dim));
                        }
                    }
                    dot(px, w, x + 1, y0 + y + 1, skin);
                    dot(px, w, x + 1, y0 + y + 2, skin);
                    if (fan && r.nextInt(4) == 0 && up == 0) { // a waving one, arms up
                        dot(fans, w, x, y0 + y + 1, shade(0xFFFFFFFF, dim));
                        dot(fans, w, Math.min(w - 1, x + 2), y0 + y + 1, shade(0xFFFFFFFF, dim));
                    }
                    for (int arm = 0; up == 1 && arm < 3; arm += 2) {
                        for (int dy = Math.max(0, -y); dy < 3; dy++) {
                            dot(on, w, Math.min(w - 1, x + arm), y0 + y + dy, dy == 0 ? skin : shade(0xFF000000 | shirt, dim));
                        }
                    }
                }
            }
        }
        for (int c = 1; c <= CROWDS * 2; c++) {
            int at = (c > CROWDS ? CROWD_HIGH * w : 0) + ((c - 1) % CROWDS + 1) * YARD - 1;
            if (fans[at] == 0) {
                fans[at] = 0x01000000;
            }
        }
        return new int[][]{px, fans};
    }

    /**
     * The men waiting at the side line: a row with their heads, legs and the bench, under it one with their shirts and helmets in
     * white; first sitting, then jumping with their arms up, every second one, and then the others.
     */
    private static int[] bench() {
        int w = YARD * BENCHES;
        int[] px = new int[w * BENCH_HIGH * 6];
        for (int jump = 0; jump < 3; jump++) {
            int y0 = jump * 2 * BENCH_HIGH + 2;
            for (int n = 0; n < BENCHES; n++) {
                int x = n * YARD;
                boolean up = jump > 0 && n % 2 == jump - 1;
                int tall = up ? -2 : n % 3;
                if (n == 6) { // a drinks barrel
                    for (int y = 5; y < 12; y++) {
                        for (int dx = 2; dx < 6; dx++) {
                            dot(px, w, x + dx, y0 + y, y < 7 ? 0xFFF2F2F2 : dx == 5 ? 0xFFD9660A : 0xFFFF8A1E);
                        }
                    }
                } else if (n != 3) {
                    for (int dx = 2; dx < 6; dx++) {
                        dot(px, w, x + dx, y0 + 3 + tall, 0xFF9A6A48);
                        for (int y = 0; y < 3; y++) {
                            dot(px, w, x + dx, y0 + BENCH_HIGH + y + tall, y == 0 ? 0xFFFFFFFF : 0xFFE0E0E0);
                        }
                    }
                    for (int dx = 1; dx < 7; dx++) {
                        for (int y = 4 + tall; y < (up ? 8 : 9); y++) {
                            dot(px, w, x + dx, y0 + BENCH_HIGH + y, dx == 1 || dx == 6 ? 0xFFC8C8C8 : 0xFFF4F4F4);
                        }
                    }
                    for (int y = 9; y < 12; y++) {
                        for (int dx : new int[]{2, 3, 4, 5}) {
                            dot(px, w, x + dx, y0 + y - (up ? 1 : 0), y == 11 ? 0xFF1C1C20 : 0xFFB9BCC2);
                        }
                    }
                    if (jump > 0) { // arms up
                        for (int dx = 1; dx < 7; dx += 5) {
                            for (int y = 0; y < 4; y++) {
                                dot(px, w, x + dx, y0 + BENCH_HIGH * (y == 0 ? 0 : 1) + y + tall, y == 0 ? 0xFF9A6A48 : 0xFFE0E0E0);
                            }
                        }
                    }
                }
                for (int row = 1; row <= 2; row++) {
                    int at = ((jump * 2 + row) * BENCH_HIGH - 1) * w + x + YARD - 1;
                    if (px[at] == 0) {
                        px[at] = 0x01000000;
                    }
                }
            }
        }
        return px;
    }

    // ---- rain and snow, the marker, the flag ----------------------------------------------------------------------------

    /** Short slanting strokes; each step a quarter of the picture lower, and after four it is the first again. */
    private static int[] rain() {
        int w = SKY * RAIN_STEPS;
        int[] px = new int[w * SKY];
        Random r = new Random(77);
        for (int i = 0; i < 26; i++) {
            int x = r.nextInt(SKY);
            int y = r.nextInt(SKY);
            int c = r.nextInt(3) == 0 ? 0xFFB9CCDD : 0xFF93A9BE;
            for (int step = 0; step < RAIN_STEPS; step++) {
                for (int d = 0; d < 7; d++) {
                    dot(px, w, step * SKY + Math.floorMod(x - d / 3 - step * 8, SKY), Math.floorMod(y + d + step * SKY / RAIN_STEPS, SKY), c);
                }
            }
        }
        return whole(px, w, SKY, SKY);
    }

    /** Flakes, big ones before and small ones behind, drifting down; the small ones half as fast. */
    private static int[] snow() {
        int across = SNOW_STEPS / 2;
        int w = SKY * across;
        int[] px = new int[w * SKY * 2];
        Random r = new Random(1225);
        for (int i = 0; i < 26; i++) {
            boolean big = i < 9;
            int x = r.nextInt(SKY);
            int y = r.nextInt(SKY);
            double sway = r.nextDouble() * 2 * Math.PI;
            for (int step = 0; step < SNOW_STEPS; step++) {
                int fall = step * SKY / SNOW_STEPS / (big ? 1 : 2);
                int gx = x + (int) Math.round(3 * Math.sin(sway + 2 * Math.PI * step / SNOW_STEPS));
                for (int half = 0; half < (big ? 1 : 2); half++) { // a small one is where another one was when it starts anew
                    int gy = y + fall + half * SKY / 2;
                    for (int d = 0; d < (big ? 9 : 4); d++) {
                        int n = big ? 3 : 2;
                        if (big && (d == 0 || d == 2 || d == 6 || d == 8)) {
                            continue;
                        }
                        dot(px, w, step % across * SKY + Math.floorMod(gx + d % n, SKY), step / across * SKY + Math.floorMod(gy + d / n, SKY), big ? 0xFFFFFFFF : 0xFFE3EAF0);
                    }
                }
            }
        }
        return whole(px, w, SKY, SKY);
    }

    /** Makes every letter of a sheet as wide as its cell: a dot at its last corner nobody sees. */
    private static int[] whole(int[] px, int w, int wide, int high) {
        for (int y = high - 1; y < px.length / w; y += high) {
            for (int x = wide - 1; x < w; x += wide) {
                if (px[y * w + x] == 0) {
                    px[y * w + x] = 0x01000000;
                }
            }
        }
        return px;
    }

    /** An orange stake with a round head and white rings, dark round the edge. */
    private static int[] marker() {
        int[] px = new int[MARKER_W * MARKER_H];
        boolean[] in = new boolean[px.length];
        for (int y = 1; y < MARKER_H; y++) {
            for (int x = 1; x < MARKER_W - 1; x++) {
                double dx = x + 0.5 - MARKER_W / 2.0;
                in[y * MARKER_W + x] = y < 9 ? dx * dx + (y - 4.5) * (y - 4.5) < 15 : Math.abs(dx) < 2;
            }
        }
        for (int y = 0; y < MARKER_H; y++) {
            for (int x = 0; x < MARKER_W; x++) {
                int i = y * MARKER_W + x;
                boolean beside = x > 0 && in[i - 1] || x < MARKER_W - 1 && in[i + 1] || y > 0 && in[i - MARKER_W] || y < MARKER_H - 1 && in[i + MARKER_W];
                double dx = x + 0.5 - MARKER_W / 2.0;
                boolean ring = y >= 9 && (y / 4) % 2 == 1;
                px[i] = in[i] ? ring || y < 9 && dx * dx + (y - 4.5) * (y - 4.5) < 3 ? 0xFFFFFFFF : x >= MARKER_W / 2 + 1 ? 0xFFD9660A : 0xFFFF8A1E : beside ? RIM : 0;
            }
        }
        return whole(px, MARKER_W, MARKER_W, MARKER_H);
    }

    /** The flag's cloth and staff in white, four times in the wind; in the second row the stripe over it. */
    private static int[] flags() {
        int w = FLAG_W * FLAGS;
        int[] px = new int[w * FLAG_H * 2];
        for (int n = 0; n < FLAGS; n++) {
            boolean[] in = new boolean[FLAG_W * FLAG_H];
            int[] c = new int[FLAG_W * FLAG_H];
            int staff = FLAG_W / 2;
            for (int y = 1; y < FLAG_H - 1; y++) {
                in[y * FLAG_W + staff] = true;
                c[y * FLAG_W + staff] = 0xFFE4E4E4;
            }
            for (int x = 1; x < staff; x++) { // the cloth streams out behind the staff
                double phase = 2 * Math.PI * ((staff - x) / 13.0 - n / (double) FLAGS);
                double far = Math.min(1, (staff - x) / 6.0);
                int top = 4 + (int) Math.round(1.8 * Math.sin(phase) * far);
                double light = 0.88 + 0.12 * Math.cos(phase) * far;
                for (int y = top; y < top + 17; y++) {
                    in[y * FLAG_W + x] = true;
                    c[y * FLAG_W + x] = shade(0xFFFFFFFF, light);
                    if (y - top >= 6 && y - top < 11) {
                        px[(FLAG_H + y) * w + n * FLAG_W + x] = c[y * FLAG_W + x];
                    }
                }
            }
            for (int y = 0; y < FLAG_H; y++) {
                for (int x = 0; x < FLAG_W; x++) {
                    int i = y * FLAG_W + x;
                    boolean beside = x > 0 && in[i - 1] || x < FLAG_W - 1 && in[i + 1] || y > 0 && in[i - FLAG_W] || y < FLAG_H - 1 && in[i + FLAG_W];
                    px[y * w + n * FLAG_W + x] = in[i] ? c[i] : beside ? RIM : 0;
                }
            }
        }
        return whole(px, w, FLAG_W, FLAG_H);
    }

    private static int[] balls() {
        int w = BALL_W * 4;
        int[] px = new int[w * BALL_H];
        for (int n = 0; n < 4; n++) {
            double turn = n == 1 ? Math.toRadians(32) : n == 2 ? Math.toRadians(-32) : 0;
            for (int y = 0; y < BALL_H; y++) {
                for (int x = 0; x < BALL_W; x++) {
                    double dx = x + 0.5 - BALL_W / 2.0;
                    double dy = BALL_H / 2.0 - y - 0.5;
                    double a = dx * Math.cos(turn) + dy * Math.sin(turn);
                    double b = -dx * Math.sin(turn) + dy * Math.cos(turn);
                    int c = 0;
                    if (n == 3) {
                        c = dx * dx / 30 + dy * dy / 4 < 1 ? 0xFF2B5324 : 0; // its shadow
                    } else {
                        double rim = lens(a, b, 7.6, 4.8);
                        double in = lens(a, b, 6.4, 3.7);
                        if (in < 1) {
                            c = Math.abs(b - 1.2) < 0.5 && Math.abs(a) < 2.6 || Math.abs(a) > 3.7 && Math.abs(a) < 4.7 ? 0xFFFFFFFF : b > 0 ? 0xFFB5652F : 0xFF8E4A20;
                        } else if (rim < 1) {
                            c = 0xFF1B0F08;
                        }
                    }
                    px[y * w + n * BALL_W + x] = c;
                }
            }
            px[(BALL_H - 1) * w + n * BALL_W + BALL_W - 1] = 0x01000000;
        }
        return px;
    }

    /** A ball's outline: a long round with pointed ends. */
    private static double lens(double a, double b, double half, double high) {
        double s = Math.abs(a) / half;
        return s >= 1 ? 2 : Math.abs(b) / (high * (1 - s * s) + 0.001);
    }

    private static int[] ring() {
        int[] px = new int[RING_W * RING_H];
        for (int y = 0; y < RING_H; y++) {
            for (int x = 0; x < RING_W; x++) {
                double dx = (x + 0.5 - RING_W / 2.0) / (RING_W / 2.0);
                double dy = (y + 0.5 - RING_H / 2.0) / (RING_H / 2.0);
                double d = Math.sqrt(dx * dx + dy * dy);
                px[y * RING_W + x] = d < 1 && d > 0.74 ? 0xFFFFFFFF : 0;
            }
        }
        px[RING_W * RING_H - 1] = 0x01000000;
        return px;
    }

    /** The goal, seen a little from the front so that its two posts stand apart; the foot of the picture is the end line. */
    private static int[] goals() {
        int w = GOAL_W * 2;
        int[] px = new int[w * GOAL_H];
        for (int n = 0; n < 2; n++) {
            for (int y = 0; y < GOAL_H; y++) {
                for (int x = 0; x < GOAL_W; x++) {
                    int up = GOAL_H - 1 - y;
                    int bx = n == 0 ? x : GOAL_W - 1 - x;
                    // from the far post's foot (left, high) to the near post's (right, low)
                    double bar = 34 - (bx - 3) * 0.55;
                    boolean post = (bx == 3 || bx == 4 || bx == 20 || bx == 21) && up >= bar - 1;
                    boolean cross = bx >= 3 && bx <= 21 && Math.abs(up - bar) < 1.1;
                    boolean foot = (bx == 11 || bx == 12 || bx == 13) && up < 30;
                    if (post || cross || foot) {
                        boolean dark = bx == 4 || bx == 21 || bx == 13 || cross && up < bar;
                        px[y * w + n * GOAL_W + x] = foot && up < 9 ? dark ? 0xFF24467E : 0xFF2F5BA2 : dark ? 0xFFC79A12 : 0xFFFFD23C;
                    }
                }
            }
            for (int post = 0; post < 2; post++) { // a little ribbon on each post
                for (int d = 0; d < 7; d++) {
                    int bx = (post == 0 ? 4 : 21) + (n == 0 ? 1 : 1);
                    int x = Math.min(GOAL_W - 1, (n == 0 ? bx : GOAL_W - bx) + d / 3);
                    dot(px, w, n * GOAL_W + x, d, 0xFFFF5A2A);
                }
            }
            px[(GOAL_H - 1) * w + n * GOAL_W + GOAL_W - 1] = 0x01000000;
        }
        return px;
    }
}
