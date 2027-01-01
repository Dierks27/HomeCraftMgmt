package com.dierks.homecraft.pack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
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
 * <p>A footballer ({@link FootballMan}) comes {@link #DIRS} ways round in each {@link Pose}. What is written for him, one over
 * the other and each part in its own colour, is told by {@link #footballer}: his shadow, what always has the same colour (skin,
 * gloves, shoes, a dark rim, the ball when he has it), shirt, trousers, trimmings, his number, and his head as letters of its own, so
 * that he can look where he doesn't run. No team's logo anywhere. Nothing is painted half see-through: the game lets a letter
 * hide what is behind it even where it is glass, and the black wall would show. What is to be seen through is an item ({@link #glassId}).
 *
 * <p>In the pack: {@code assets/hcm/font/football.json} and {@code textures/font/football_<sheet>.png}; the owner's drop-in
 * may bring a PNG at the same path. Pure: no server.
 */
public final class FootballArt {

    /** The font, and the one line of the language file ({@link PackModels#lang}): with the pack the first, else the second. */
    public static final String FONT = "football";
    public static final String EITHER = "hcm.either";

    /** Pixels to a letter's point in the pictures of the men and the ball; all others have two. */
    static final int FINE = 4;
    /** A footballer's picture is this many letter points wide and high. */
    public static final int MAN_WIDE = FootballMan.CELL / FINE;
    public static final int DIRS = FootballMan.DIRS;
    /** Ways to hold the head: straight ahead, turned to his right, turned to his left. */
    public static final int HEADS = 3;
    /** So far it is turned then, in {@link #DIRS}. */
    private static final int TURNED = 3;

    /** The last three are the officials' alone, and SIT is the bench's: arms straight out to both sides, crossed over the head, one arm ahead: first down. */
    public enum Pose {
        STAND, READY, SET, SNAP,
        RUN0, RUN1, RUN2, RUN3, RUN4, RUN5, RUN6, RUN7,
        CARRY0, CARRY1, CARRY2, CARRY3, CARRY4, CARRY5, CARRY6, CARRY7,
        BACK0, BACK1, BACK2, BACK3,
        DROP0, DROP1, DROP2, DROP3,
        HOLD, GIVE, BLOCK0, BLOCK1, AIM, THROW, SWING, KICK, CATCH, DIVE, WRAP, FALL, FALL_BALL, DOWN, DOWN_BALL, LIE, KNEE, KNEE_BALL,
        JOY0, JOY1, JOY_BALL0, JOY_BALL1, DANCE0, DANCE1,
        REACH0, REACH1, REACH2, REACH3, REACH4, REACH5, REACH6, REACH7,
        UP0, UP1, UP2, UP3, UP4, UP5, UP6, UP7,
        SIT, WIDE, CROSS, POINT;

        /** Yards from one picture of the legs to the next: forwards, and backwards. */
        private static final double STEP = 0.55;
        private static final double SMALL_STEP = 0.5;

        /** His legs after so many yards of running. */
        public static Pose run(double yards) {
            return values()[RUN0.ordinal() + Math.floorMod((int) Math.floor(yards / STEP), 8)];
        }

        /** Running with both arms ahead: to take hold of somebody, or to shove him along. */
        public static Pose reach(double yards) {
            return values()[REACH0.ordinal() + run(yards).ordinal() - RUN0.ordinal()];
        }

        /** Running with both hands up for the ball. */
        public static Pose up(double yards) {
            return values()[UP0.ordinal() + run(yards).ordinal() - RUN0.ordinal()];
        }

        /** The same going backwards, face to the ball. */
        public static Pose back(double yards) {
            return values()[BACK0.ordinal() + Math.floorMod((int) Math.floor(yards / SMALL_STEP), 4)];
        }

        /** The two men who push each other take small steps. */
        public static Pose block(double yards) {
            return Math.floorMod((int) Math.floor(yards / SMALL_STEP), 2) == 0 ? BLOCK0 : BLOCK1;
        }

        /** The same with the ball in his arm, where there is such a picture. */
        public Pose withBall() {
            return switch (this) {
                case STAND, READY, BLOCK0, BLOCK1, CATCH, WRAP, SWING, KICK -> HOLD;
                case THROW -> AIM;
                case RUN0, RUN1, RUN2, RUN3, RUN4, RUN5, RUN6, RUN7 -> values()[ordinal() - RUN0.ordinal() + CARRY0.ordinal()];
                case REACH0, REACH1, REACH2, REACH3, REACH4, REACH5, REACH6, REACH7 -> values()[ordinal() - REACH0.ordinal() + CARRY0.ordinal()];
                case UP0, UP1, UP2, UP3, UP4, UP5, UP6, UP7 -> values()[ordinal() - UP0.ordinal() + CARRY0.ordinal()];
                case BACK0, BACK1, BACK2, BACK3 -> values()[ordinal() - BACK0.ordinal() + DROP0.ordinal()];
                case FALL, DIVE -> FALL_BALL;
                case DOWN, LIE -> DOWN_BALL;
                case KNEE -> KNEE_BALL;
                case JOY0 -> JOY_BALL0;
                case JOY1 -> JOY_BALL1;
                default -> this;
            };
        }

        /** Do his legs move in it? Whoever goes over the grass is shown in one of these, or he slides. */
        public boolean legs() {
            return ordinal() >= RUN0.ordinal() && ordinal() <= DROP3.ordinal() || this == BLOCK0 || this == BLOCK1
                    || ordinal() >= REACH0.ordinal() && ordinal() <= UP7.ordinal();
        }

        /** Is the ball in the picture? */
        public boolean hasBall() {
            return this == HOLD || this == GIVE || this == AIM || this == FALL_BALL || this == DOWN_BALL || this == KNEE_BALL
                    || this == JOY_BALL0 || this == JOY_BALL1 || ordinal() >= CARRY0.ordinal() && ordinal() <= CARRY7.ordinal() || ordinal() >= DROP0.ordinal() && ordinal() <= DROP3.ordinal();
        }
    }

    /** So many letter points before his middle a center's hand is, down at the ball. */
    public static final double SNAP_REACH = 9.6;

    /** What a footballer does: the first of them all. */
    public static final List<Pose> PLAYER = List.of(Pose.values()).subList(0, Pose.SIT.ordinal());

    /** Pixels to a yard in the grass and the crowd, and how high their pictures are. */
    public static final int YARD = 8;
    public static final int GRASS_HIGH = 154;
    public static final int CROWD_HIGH = 18;
    public static final int CROWDS = 24;
    /** The ball's picture and how many there are, turned by and by; and the puffs behind it. */
    public static final int BALL = 24;
    public static final int BALLS = 8;
    static final int TRAILS = 4;
    /** The ring's and the goal's pictures. */
    public static final int RING_W = 40;
    public static final int RING_H = 16;
    public static final int GOAL_W = 28;
    public static final int GOAL_H = 96;
    /** In the right goal's picture: the middles of the far and the near post from its left edge, and where the bar meets them. */
    public static final double GOAL_FAR = 6;
    public static final double GOAL_NEAR = 23.5;
    public static final double GOAL_FAR_BAR = 33.7;
    public static final double GOAL_NEAR_BAR = 24.1;

    /** The men's letters begin here: our font is all ours, any letter will do. */
    private static final int MEN = 0x4000;
    private static final int GRASS = 0xE600;
    private static final int CROWD = 0xEC00;
    private static final int FANS = 0xEC40;
    private static final int BENCH = 0xEC80;
    private static final int THINGS = 0xE780;
    /** Steps of a pixel of the men to either side, at most {@link #FAR}. */
    private static final int STEPS = 0xE000;
    private static final int FAR = 100;
    private static final int FALLING = 0xED00;
    /** Back over the gap after any letter; one empty yard. */
    public static final char CLOSE = '\uE7F1';
    public static final char EMPTY_YARD = '\uE7F2';
    /** Back over ten yards of letters. */
    public static final char BACK_TEN = '\uE7F3';
    /** Back over the flag, and over a row of the rain or the snow. */
    public static final char BACK_FLAG = '\uE7F4';
    public static final char BACK_SKY = '\uE7F5';
    /** What a referee ever does; both arms up is a touchdown, or a good kick. */
    public static final List<Pose> REFEREE = List.of(Pose.STAND, Pose.RUN0, Pose.RUN1, Pose.RUN2, Pose.RUN3, Pose.RUN4,
            Pose.BACK0, Pose.BACK1, Pose.BACK2, Pose.JOY0, Pose.THROW, Pose.WIDE, Pose.CROSS, Pose.POINT, Pose.KNEE);
    /** The bench's letters are this many pixels high, and this many wide: a yard, when its men are as big as those on the field. */
    public static final int BENCH_HIGH = 80;
    /** So much of it is over the grass they sit on; when they jump they come a little nearer. */
    public static final int BENCH_UP = 68;
    private static final int BENCH_WIDE = 22;
    public static final double BENCH_YARD = BENCH_WIDE / (double) FINE;
    /** Two letters for each man and for the table with the drinks. */
    private static final int BENCHES = 2 * FootballMan.SITTERS + 2;
    /** Who sits where, two yards each: twenty yards for the hosts, and from ten yards farther on twenty for the guests. */
    private static final int TABLE = FootballMan.SITTERS;
    private static final int[] SEATS = {0, 2, 1, TABLE, 0, 1, TABLE, 2, 0, 1};
    /** Back over the gap after one of the bench's letters, an empty yard, and back over ten yards of them. */
    public static final char BENCH_CLOSE = (char) (STEPS + FAR + BENCH_WIDE - FINE * ((int) (0.5 + BENCH_YARD) + 1));
    public static final char BENCH_EMPTY = (char) (STEPS + FAR + BENCH_WIDE);
    public static final String BENCH_BACK = String.valueOf((char) (STEPS + FAR - 2 * BENCH_WIDE)).repeat(5);
    /** Rain and snow: square letters this many pixels wide, side by side and two rows of them, in so many steps of falling. */
    public static final int SKY = 128;
    public static final int RAIN_STEPS = 4;
    public static final int SNOW_STEPS = 16;
    public static final int MARKER_W = 10;
    public static final int MARKER_H = 26;
    public static final int FLAG_W = 40;
    public static final int FLAG_H = 48;
    public static final int FLAGS = 4;

    /** A team's helmet on the score strip, and the lights for its timeouts: pixels. */
    public static final int EMBLEM_W = HelmetArt.W;
    public static final int EMBLEM_H = HelmetArt.H;
    public static final int LIGHTS_W = 44;
    public static final int LIGHTS_H = 16;
    private static final int EMBLEMS = 0xE7B0;
    private static final int LIGHTS = 0xE7C0;

    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)(assets/" + ClubModels.NS + "/textures/font/football_[a-z_]+\\.png)$");

    private FootballArt() {
    }

    // ---- the letters -------------------------------------------------------------------------------------------------

    /** What a part of a footballer is coloured with; what is {@link #FIXED} has its colours already. */
    public enum Ink {
        SHADOW, FIXED, SHIRT, NUMBER, TROUSERS, TRIM, HELMET
    }

    /**
     * Letters all in one ink.
     *
     * @param before to be drawn nearer to us than the others: only these ever lie on something else, for which of its letters
     *               the game draws first nobody can say
     */
    public record Stroke(String letters, Ink ink, boolean before) {
    }

    /**
     * A footballer, to be written stroke after stroke, one over the other. His feet are in the middle of the foot of the text. He
     * looks {@code dir} of {@link #DIRS} ways, counted from the right of the screen, toward the camera first.
     *
     * @param head   0 to {@link #HEADS}: ahead, to his right, to his left (a man lying or falling only looks ahead)
     * @param number what stands on his shirt, at most two digits; only written where it is seen
     */
    public static List<Stroke> footballer(Pose does, int dir, int head, String number) {
        Pose pose = FootballMan.same(does);
        int d = Math.floorMod(dir, DIRS);
        Men men = Men.ALL;
        Pen pen = new Pen();
        boolean low = FootballMan.low(pose);
        FootballMan.Man m = men.painted[pose.ordinal()][d];
        for (Sheet s : low ? men.low : FootballMan.tall(pose) ? men.tall : men.upright) {
            pen.at(s, s.poses.indexOf(pose), d, s.x, s.ink);
        }
        pen.before = true;
        if (m.number() != null) {
            pen.number(men.numbers, number, m);
        }
        if (!low) {
            int way = Math.floorMod(d + (head == 1 ? TURNED : head == 2 ? -TURNED : 0), DIRS);
            int top = m.headY() - FootballMan.HEAD / 2;
            for (Sheet s : men.heads[(top - men.headTop) / FINE]) {
                pen.at(s, Math.floorMod(top, FINE) / 2, way, m.headX() - FootballMan.HEAD / 2, s.ink);
            }
        }
        return pen.done();
    }

    /** Writes letters one over the other, always knowing where it stands: pixels from the picture's left edge. */
    private static final class Pen {
        private final List<Stroke> out = new ArrayList<>();
        private final StringBuilder b = new StringBuilder();
        private Ink ink = Ink.SHADOW;
        private int x;
        /** Do the letters lie on others? */
        private boolean before;
        private boolean was;

        void at(Sheet s, int row, int column, int left, Ink with) {
            if (s.empty[row * s.columns + column]) {
                return;
            }
            if (with != ink || before != was) {
                flush();
                ink = with;
                was = before;
            }
            to(left);
            b.append((char) (s.first + row * s.columns + column));
            x += FINE * ((int) (0.5 + s.w / (double) FINE) + 1);
        }

        void number(Sheet[] sheets, String digits, FootballMan.Man m) {
            int n = digits.length();
            if (n == 0 || n > 2 || !digits.chars().allMatch(c -> c >= '0' && c <= '9')) {
                return;
            }
            int wide = m.narrow() ? FootballMan.DIGIT_NARROW : FootballMan.DIGIT_W;
            int left = m.number()[0] - (n * (wide + 1) - 1) / 2;
            int top = m.number()[1] - FootballMan.DIGIT_H / 2;
            for (int i = 0; i < n; i++) {
                at(sheets[top / FINE], top % FINE, digits.charAt(i) - '0' + (m.narrow() ? 10 : 0), left + i * (wide + 1), Ink.NUMBER);
            }
        }

        private void to(int where) {
            while (where != x) {
                int go = Math.max(-FAR, Math.min(FAR, where - x));
                b.append((char) (STEPS + FAR + go));
                x += go;
            }
        }

        private void flush() {
            if (!b.isEmpty()) {
                out.add(new Stroke(b.toString(), ink, was));
                b.setLength(0);
            }
        }

        /** Two empty rows under it: so every letter hangs from its row, which the game wants of a small one high up. */
        List<Stroke> done() {
            to(FootballMan.CELL + FINE);
            String none = String.valueOf((char) (STEPS + FAR));
            b.append('\n').append(none).append('\n').append(none);
            flush();
            return out;
        }
    }

    /** A referee, striped, in one letter with all his colours. */
    public static char referee(Pose pose, int dir) {
        Sheet s = Men.ALL.referees;
        return (char) (s.first + Math.max(0, REFEREE.indexOf(FootballMan.same(pose))) * DIRS + Math.floorMod(dir, DIRS));
    }

    /** The people in the crowd who wear the home team's colour, to be written over {@link #crowd}. */
    public static char fans(int yard, boolean up) {
        return (char) (FANS + (up ? CROWDS : 0) + Math.floorMod(yard * 11, CROWDS));
    }

    /** What the men on the bench at the far side line are painted with, one picture beside the other; the first has the bench itself. */
    public static final List<Ink> BENCH_INKS = List.of(Ink.FIXED, Ink.SHIRT, Ink.TROUSERS, Ink.TRIM, Ink.HELMET);

    /** What is of that ink in a yard of the bench; {@code jump} 0 sitting, 1 and 2 jumping by turns. */
    public static char bench(int yard, Ink ink, int jump) {
        int at = Math.floorMod(yard - 25, 30) % (2 * SEATS.length);
        return (char) (BENCH + (jump * BENCH_INKS.size() + BENCH_INKS.indexOf(ink)) * BENCHES + 2 * SEATS[at / 2] + at % 2);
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

    /** The ball in the air or on the grass, turned by {@code turn} eighths of half a circle: 0 level, 2 rising to the right, 4 upright. */
    public static char ball(int turn) {
        return (char) (THINGS + Math.floorMod(turn, BALLS));
    }

    /** Its shadow on the grass, to be tinted; and the small ball in an official's hands. */
    public static final char SHADOW = (char) (THINGS + 10);
    public static final char HELD = (char) (THINGS + 11);
    /** A puff of the trail behind the ball, to be tinted, the first the biggest. */
    public static char trail(int n) {
        return (char) (THINGS + 12 + Math.min(TRAILS - 1, n));
    }

    public static final char RING = (char) (THINGS + 16);
    /** The point under a name, down to whom it belongs, to be tinted. */
    public static final char POINTER = (char) (THINGS + 9);
    /** The goal at the right end, and at the left. */
    public static final char GOAL_RIGHT = (char) (THINGS + 18);
    public static final char GOAL_LEFT = (char) (THINGS + 19);
    /** Each one's near post by itself: laid over the goal once more, so that a ball flies before the far post and behind this one. */
    public static final char NEAR_POST_RIGHT = (char) (THINGS + 20);
    public static final char NEAR_POST_LEFT = (char) (THINGS + 21);

    /** What a helmet of the score strip is painted with, in the order of {@link #emblem}. */
    public enum Coat {
        RIM, SHELL, STRIPE, BARS
    }

    /**
     * One coat of a team's helmet, to be tinted; looking right, or left. They lie side by side, and are written one after the
     * other with {@link #EMBLEM_BACK} between them.
     */
    public static char emblem(Coat coat, boolean left) {
        return (char) (EMBLEMS + (left ? Coat.values().length : 0) + coat.ordinal());
    }

    /** Back over a helmet. */
    public static final char EMBLEM_BACK = (char) (STEPS + FAR - EMBLEM_W - FINE);

    /** Round lights in a dark box, as many as a team has timeouts in a half ({@code of}, 3 or 2), and those it still has are lit. */
    public static char timeouts(int left, int of) {
        return (char) (LIGHTS + (of == 2 ? 4 : 0) + Math.max(0, Math.min(of, left)));
    }

    /** The ball beside the team that has it: with a light rim, to be seen on any team's colour. */
    public static final char HAS_BALL = (char) (LIGHTS + 7);

    /** The slanted front and end of the banner round an instant replay, and the big ball before it ({@link WipeArt}). */
    public static final char WIPE_FRONT = '\uE7D0';
    public static final char WIPE_END = '\uE7D1';
    public static final char WIPE_BALL = '\uE7D2';
    /** How wide and high an edge is in letter points, and the ball either way; that one stands round its middle. */
    public static final double WIPE_W = WipeArt.EDGE_W / 2.0;
    public static final double WIPE_H = WipeArt.EDGE_H / 2.0;
    public static final double WIPE_BALL_W = WipeArt.BALL / 2.0;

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
        Men men = Men.ALL;
        for (Sheet x : men.all) {
            sheet(out, font, x);
        }
        out.put(texturePath("grass"), DressArt.png(grassSheet(), YARD * 16, GRASS_HIGH * 3));
        provider(font, "grass", GRASS_HIGH / 2, GRASS_HIGH / 2, GRASS, 16, 3);
        int[][] crowd = crowdSheets();
        out.put(texturePath("crowd"), DressArt.png(crowd[0], YARD * CROWDS, CROWD_HIGH * 2));
        provider(font, "crowd", CROWD_HIGH / 2, CROWD_HIGH / 2, CROWD, CROWDS, 2);
        out.put(texturePath("fans"), DressArt.png(crowd[1], YARD * CROWDS, CROWD_HIGH * 2));
        provider(font, "fans", CROWD_HIGH / 2, CROWD_HIGH / 2, FANS, CROWDS, 2);
        out.put(texturePath("bench"), DressArt.png(bench(), BENCH_WIDE * BENCHES, BENCH_HIGH * 3 * BENCH_INKS.size()));
        provider(font, "bench", BENCH_UP / FINE, BENCH_HIGH / FINE, BENCH, BENCHES, 3 * BENCH_INKS.size());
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
        out.put(texturePath("ball"), DressArt.png(balls(), BALL * THING_COLUMNS, BALL * 2));
        provider(font, "ball", BALL / FINE / 2, BALL / FINE, THINGS, THING_COLUMNS, 2);
        out.put(texturePath("ring"), DressArt.png(ring(), RING_W, RING_H));
        provider(font, "ring", RING_H / FINE / 2, RING_H / FINE, RING, 1, 1);
        out.put(texturePath("goal"), DressArt.png(goals(), GOAL_W * 4, GOAL_H));
        provider(font, "goal", GOAL_H / 2, GOAL_H / 2, GOAL_RIGHT, 4, 1);
        out.put(texturePath("emblem"), DressArt.png(emblems(), EMBLEM_W * 8, EMBLEM_H));
        provider(font, "emblem", EMBLEM_H / FINE, EMBLEM_H / FINE, EMBLEMS, 8, 1);
        out.put(texturePath("lights"), DressArt.png(lights(), LIGHTS_W * 8, LIGHTS_H));
        provider(font, "lights", LIGHTS_H / 2, LIGHTS_H / 2, LIGHTS, 8, 1);
        out.put(texturePath("wipe"), DressArt.png(whole(WipeArt.edges(), WipeArt.EDGE_W * 2, WipeArt.EDGE_W, WipeArt.EDGE_H), WipeArt.EDGE_W * 2, WipeArt.EDGE_H));
        provider(font, "wipe", WipeArt.EDGE_H / 2, WipeArt.EDGE_H / 2, WIPE_FRONT, 2, 1);
        out.put(texturePath("big_one"), DressArt.png(whole(WipeArt.ball(), WipeArt.BALL, WipeArt.BALL, WipeArt.BALL), WipeArt.BALL, WipeArt.BALL));
        provider(font, "big_one", WipeArt.BALL / 4, WipeArt.BALL / 2, WIPE_BALL, 1, 1);
        font.append("{\"type\":\"space\",\"advances\":{\"").append(CLOSE)
                .append("\":-1,\"").append(EMPTY_YARD).append("\":").append(YARD / 2)
                .append(",\"").append(BACK_TEN).append("\":").append(-10 * YARD / 2)
                .append(",\"").append(BACK_FLAG).append("\":").append(-FLAG_W / 2 - 1).append(",\"").append(BACK_SKY).append("\":").append(-4 * SKY / 2);
        for (int x = -FAR; x <= FAR; x++) {
            font.append(",\"").append((char) (STEPS + FAR + x)).append("\":").append(x / (double) FINE);
        }
        font.append("}}\n]}\n");
        out.put("assets/" + ClubModels.NS + "/font/" + FONT + ".json", font.toString().getBytes(StandardCharsets.UTF_8));
        glass(out);
        return out;
    }

    /** The dark glass under what one reads comes in so many steps, each darker than the one before. */
    public static final int GLASS = 3;
    /** How dark the last one is, of 255: white words are read on it in the snow too, and the men are seen through it. */
    private static final int DARK = 158;

    /** {@code hcm:football_glass_<step>}, from 1 to {@link #GLASS}. */
    public static String glassId(int step) {
        return ClubModels.NS + ":football_glass_" + step;
    }

    /** Plain panes of one colour: a flat item, its one face to the front. */
    private static void glass(Map<String, byte[]> out) {
        for (int step = 1; step <= GLASS; step++) {
            String name = "football_glass_" + step;
            int[] px = new int[16 * 16];
            java.util.Arrays.fill(px, DARK * step / GLASS << 24 | 0x07090C);
            out.put("assets/" + ClubModels.NS + "/textures/block/football/glass_" + step + ".png", DressArt.png(px, 16, 16));
            out.put(ClubModels.itemPath(name), ("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS + ":item/placeholder/" + name + "\"}}\n")
                    .getBytes(StandardCharsets.UTF_8));
            out.put(ClubModels.placeholderModelPath(name), ("{\"textures\":{\"glass\":\"" + ClubModels.NS + ":block/football/glass_" + step + "\",\"particle\":\"" + ClubModels.NS
                    + ":block/football/glass_" + step + "\"},\"elements\":[{\"from\":[0,0,8],\"to\":[16,16,8],\"shade\":false,\"faces\":{\"north\":{\"uv\":[0,0,16,16],"
                    + "\"texture\":\"#glass\"}}}]}\n").getBytes(StandardCharsets.UTF_8));
        }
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

    /** A sheet of the men's letters, cut to what is painted in it. */
    private static void sheet(Map<String, byte[]> out, StringBuilder font, Sheet s) {
        String path = texturePath(s.name);
        if (!out.containsKey(path)) {
            out.put(path, DressArt.png(whole(s.px.clone(), s.w * s.columns, s.w, s.h), s.w * s.columns, s.h * s.rows));
        }
        provider(font, s.name, MEN_TOP - s.y / FINE, s.h / FINE, s.first, s.columns, s.rows);
    }

    // ---- the footballers' letters ------------------------------------------------------------------------------------

    /** The first row of a footballer's text is this many points higher than the last; the top of his picture against its foot. */
    private static final int ROWS_UP = 20;
    private static final int MEN_TOP = FootballMan.FEET / FINE - 2 - ROWS_UP;

    /**
     * Letters painted in one picture.
     *
     * @param poses what its rows are, or empty
     * @param x     its left and top edge in a man's picture, pixels; for a head or a digit only the top counts
     * @param w     a letter's size, pixels
     * @param empty where there is nothing to be written
     */
    private record Sheet(String name, int first, List<Pose> poses, Ink ink, int x, int y, int w, int h, int columns, int rows, int[] px, boolean[] empty) {

        int next() {
            return first + columns * rows;
        }
    }

    /** All men there are, painted once. */
    private static final class Men {

        static final Men ALL = new Men();

        final FootballMan.Man[][] painted = new FootballMan.Man[Pose.values().length][DIRS];
        final List<Sheet> all = new ArrayList<>();
        final List<Sheet> upright;
        final List<Sheet> tall;
        final List<Sheet> low;
        /** For each height a head is at: helmet, trimmings, face; the first for this many pixels from the top. */
        final Sheet[][] heads;
        final int headTop;
        /** For each height, in letter points. */
        final Sheet[] numbers = new Sheet[FootballMan.CELL / FINE];
        final Sheet referees;
        private int next = MEN;

        Men() {
            int top = FootballMan.CELL;
            int end = 0;
            boolean[] used = new boolean[numbers.length];
            List<Pose> poses = PLAYER.stream().filter(p -> FootballMan.same(p) == p).toList();
            for (Pose p : poses) {
                for (int d = 0; d < DIRS; d++) {
                    FootballMan.Man m = FootballMan.man(p, d);
                    painted[p.ordinal()][d] = m;
                    if (!FootballMan.low(p)) {
                        top = Math.min(top, m.headY() - FootballMan.HEAD / 2);
                        end = Math.max(end, m.headY() - FootballMan.HEAD / 2);
                    }
                    if (m.number() != null) {
                        used[(m.number()[1] - FootballMan.DIGIT_H / 2) / FINE] = true;
                    }
                }
            }
            upright = layers("man", poses.stream().filter(p -> !FootballMan.low(p) && !FootballMan.tall(p)).toList(), 4);
            tall = layers("tall", poses.stream().filter(FootballMan::tall).toList(), 4);
            low = layers("low", poses.stream().filter(FootballMan::low).toList(), 5);
            headTop = Math.floorDiv(top, FINE) * FINE;
            heads = heads((end - headTop) / FINE + 1);
            Sheet digits = null;
            for (int y = 0; y < numbers.length; y++) {
                if (used[y]) {
                    digits = digits(digits, y * FINE);
                    numbers[y] = digits;
                }
            }
            int[][] referee = new int[DIRS * REFEREE.size()][];
            for (int i = 0; i < referee.length; i++) {
                referee[i] = FootballMan.referee(REFEREE.get(i / DIRS), i % DIRS);
            }
            referees = whole(referee);
        }

        private List<Sheet> layers(String name, List<Pose> poses, int layers) {
            List<Sheet> out = new ArrayList<>();
            List<int[]> shadows = new ArrayList<>();
            for (Pose p : poses) {
                for (int d = 0; d < DIRS; d++) {
                    shadows.add(shadow(painted[p.ordinal()][d].layers(), FootballMan.low(p) ? 1 + d % (DIRS / 2) : 0));
                }
            }
            out.add(add(name + "_shadow", poses, Ink.SHADOW, FootballMan.CELL, DIRS, shadows));
            int[] order = {FootballMan.FIXED, FootballMan.SHIRT, FootballMan.TROUSERS, FootballMan.TRIM, FootballMan.HELMET};
            Ink[] inks = {Ink.FIXED, Ink.SHIRT, Ink.TROUSERS, Ink.TRIM, Ink.HELMET};
            for (int l = 0; l < layers; l++) {
                List<int[]> cells = new ArrayList<>();
                for (Pose p : poses) {
                    for (int d = 0; d < DIRS; d++) {
                        cells.add(painted[p.ordinal()][d].layers()[order[l]]);
                    }
                }
                out.add(add(name + "_" + inks[l].name().toLowerCase(java.util.Locale.ROOT), poses, inks[l], FootballMan.CELL, DIRS, cells));
            }
            return out;
        }

        /** Puts square pictures into one sheet and leaves away what is empty in all of them. */
        private Sheet add(String name, List<Pose> poses, Ink ink, int size, int columns, List<int[]> cells) {
            int x0 = size;
            int y0 = size;
            int x1 = 0;
            int y1 = 0;
            boolean[] empty = new boolean[cells.size()];
            for (int n = 0; n < empty.length; n++) {
                empty[n] = true;
                for (int i = 0; i < size * size; i++) {
                    if (cells.get(n)[i] != 0) {
                        empty[n] = false;
                        x0 = Math.min(x0, i % size);
                        x1 = Math.max(x1, i % size + 1);
                        y0 = Math.min(y0, i / size);
                        y1 = Math.max(y1, i / size + 1);
                    }
                }
            }
            y0 = y0 / FINE * FINE;
            y1 = (y1 + FINE - 1) / FINE * FINE;
            int w = x1 - x0;
            int h = y1 - y0;
            int rows = (cells.size() + columns - 1) / columns;
            int[] px = new int[w * columns * h * rows];
            for (int n = 0; n < empty.length; n++) {
                for (int y = 0; y < h; y++) {
                    System.arraycopy(cells.get(n), (y0 + y) * size + x0, px, (n / columns * h + y) * w * columns + n % columns * w, w);
                }
            }
            return keep(new Sheet(name, next, poses, ink, x0, y0, w, h, columns, rows, px, empty));
        }

        private Sheet keep(Sheet s) {
            all.add(s);
            next = s.next();
            return s;
        }

        /** The heads: two rows, the second two pixels lower, and all that once for every height in letter points. */
        private Sheet[][] heads(int heights) {
            int size = FootballMan.HEAD;
            int[] order = {FootballMan.HELMET, FootballMan.TRIM, FootballMan.FIXED};
            Ink[] inks = {Ink.HELMET, Ink.TRIM, Ink.FIXED};
            int[][] px = new int[3][size * DIRS * (size + FINE) * 2];
            boolean[][] empty = new boolean[3][DIRS * 2];
            for (int d = 0; d < DIRS; d++) {
                int[][] one = FootballMan.helmet(d);
                for (int l = 0; l < 3; l++) {
                    boolean none = true;
                    for (int i = 0; i < size * size; i++) {
                        int c = one[order[l]][i];
                        none &= c == 0;
                        for (int row = 0; row < 2; row++) {
                            px[l][(row * (size + FINE) + i / size + row * 2) * size * DIRS + d * size + i % size] = c;
                        }
                    }
                    empty[l][d] = none;
                    empty[l][DIRS + d] = none;
                }
            }
            Sheet[][] out = new Sheet[heights][3];
            for (int y = 0; y < heights; y++) {
                for (int l = 0; l < 3; l++) {
                    out[y][l] = keep(new Sheet("head_" + inks[l].name().toLowerCase(java.util.Locale.ROOT), next, List.of(), inks[l], 0, headTop + y * FINE,
                            size, size + FINE, DIRS, 2, px[l], empty[l]));
                }
            }
            return out;
        }

        /** The digits, straight and aslant, in four rows each a pixel lower. */
        private Sheet digits(Sheet same, int top) {
            int w = FootballMan.DIGIT_W;
            int h = 12;
            int[] px = same != null ? same.px : new int[w * 20 * h * FINE];
            for (int n = 0; same == null && n < 20; n++) {
                String[] rows = (n < 10 ? DIGIT : DIGIT_ASLANT)[n % 10];
                for (int row = 0; row < FINE; row++) {
                    for (int y = 0; y < FootballMan.DIGIT_H; y++) {
                        for (int x = 0; x < rows[y].length(); x++) {
                            if (rows[y].charAt(x) == '#') {
                                px[(row * h + row + y) * w * 20 + n * w + x] = 0xFFFFFFFF;
                            }
                        }
                    }
                }
            }
            return keep(new Sheet("numbers", next, List.of(), Ink.NUMBER, 0, top, w, h, 20, FINE, px, new boolean[20 * FINE]));
        }

        /** The referees whole, a letter each, their middle in its middle. */
        private Sheet whole(int[][] cells) {
            Sheet s = add("referee", List.of(), Ink.FIXED, FootballMan.CELL, DIRS, List.of(cells));
            all.removeLast();
            int half = Math.max(FootballMan.CELL / 2 - s.x, s.x + s.w - FootballMan.CELL / 2);
            int w = (2 * half + 7) / 8 * 8;
            int left = FootballMan.CELL / 2 - w / 2;
            int[] px = new int[w * DIRS * FootballMan.CELL * REFEREE.size()];
            for (int n = 0; n < cells.length; n++) {
                for (int y = 0; y < FootballMan.CELL; y++) {
                    for (int x = Math.max(0, -left); x < Math.min(w, FootballMan.CELL - left); x++) {
                        px[(n / DIRS * FootballMan.CELL + y) * w * DIRS + n % DIRS * w + x] = cells[n][y * FootballMan.CELL + left + x];
                    }
                }
            }
            // these stand in a text of one row
            return keep(new Sheet("referee", s.first, List.of(), Ink.FIXED, left, -ROWS_UP * FINE, w, FootballMan.CELL, DIRS, REFEREE.size(), px, s.empty));
        }
    }

    /** Paints the men now if nobody has yet: a second's work, better done in the background. */
    public static void prepare() {
        Men.ALL.getClass();
    }

    /** How wide a referee's letter is, in letter points. */
    public static double refereeWide() {
        return Men.ALL.referees.w / (double) FINE;
    }

    /**
     * What lies on the grass under a man, but not where he is himself: round when he stands (0), long the way he lies (1 to half
     * of {@link #DIRS}).
     */
    private static int[] shadow(int[][] man, int lies) {
        int size = FootballMan.CELL;
        int[] out = new int[size * size];
        double way = 2 * Math.PI * (lies - 1) / DIRS;
        double flat = Math.sin(Math.toRadians(FootballMan.LOOK_DOWN));
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double along = (x + 0.5 - size / 2.0) / FootballMan.PX;
                double near = (y + 0.5 - FootballMan.FEET + (lies == 0 ? 1 : 2)) / FootballMan.PX / flat;
                double a = lies == 0 ? along : along * Math.cos(way) + near * Math.sin(way);
                double b = lies == 0 ? near : -along * Math.sin(way) + near * Math.cos(way);
                boolean on = (lies == 0 ? a * a / 46 + b * b / 42 : a * a / 170 + b * b / 40) < 1;
                int i = y * size + x;
                for (int[] l : man) {
                    on &= l[i] == 0;
                }
                out[i] = on ? 0xFFFFFFFF : 0;
            }
        }
        return out;
    }

    /** The digits on the shirts, two pixels thick; and the same seen aslant. */
    private static final String[][] DIGIT = {
            {".####.", "######", "##..##", "##..##", "##..##", "##..##", "##..##", "######", ".####."},
            {"..##..", ".###..", "####..", "..##..", "..##..", "..##..", "..##..", "######", "######"},
            {".####.", "######", "##..##", "....##", "...##.", "..##..", ".##...", "######", "######"},
            {"#####.", "######", "....##", "..####", "..####", "....##", "....##", "######", "#####."},
            {"...##.", "..###.", ".####.", "##.##.", "##.##.", "######", "######", "...##.", "...##."},
            {"######", "######", "##....", "#####.", "######", "....##", "....##", "######", "#####."},
            {".####.", "#####.", "##....", "#####.", "######", "##..##", "##..##", "######", ".####."},
            {"######", "######", "....##", "...##.", "...##.", "..##..", "..##..", ".##...", ".##..."},
            {".####.", "######", "##..##", "######", ".####.", "##..##", "##..##", "######", ".####."},
            {".####.", "######", "##..##", "##..##", "######", ".#####", "....##", ".#####", ".####."}};
    private static final String[][] DIGIT_ASLANT = {
            {".###.", "#####", "##.##", "##.##", "##.##", "##.##", "##.##", "#####", ".###."},
            {"..##.", ".###.", "####.", "..##.", "..##.", "..##.", "..##.", ".####", ".####"},
            {".###.", "#####", "#..##", "...##", "..##.", ".##..", "##...", "#####", "#####"},
            {"####.", "#####", "...##", ".####", ".####", "...##", "...##", "#####", "####."},
            {"..##.", ".###.", ".###.", "##.#.", "##.#.", "#####", "#####", "..##.", "..##."},
            {"#####", "#####", "##...", "####.", "#####", "...##", "...##", "#####", "####."},
            {".###.", "####.", "##...", "####.", "#####", "##.##", "##.##", "#####", ".###."},
            {"#####", "#####", "...##", "..##.", "..##.", ".##..", ".##..", "##...", "##..."},
            {".###.", "#####", "##.##", "#####", ".###.", "##.##", "##.##", "#####", ".###."},
            {".###.", "#####", "##.##", "##.##", "#####", ".####", "...##", ".####", ".###."}};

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
            for (int i = 0; i < (n >= 8 && n < 16 ? 0 : 9); i++) { // calm, for the men to stand out; the painted end zones are plain
                int x = r.nextInt(YARD - 1);
                int y = r.nextInt(GRASS_HIGH);
                int c = r.nextInt(3) == 0 ? 0xFF3C7631 : 0xFF458339;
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
                        dot(px, w, x0, y0 + Math.max(0, Math.min(GRASS_HIGH - 1, y + h)), 0xFFCFDEC8);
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
                                dot(px, w, x0 + x, y0 + row(side * 16.5) - 5 + y, 0xFFB4CDAA);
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

    private static int shade(int argb, double by) {
        int r = (int) Math.min(255, (argb >> 16 & 255) * by);
        int g = (int) Math.min(255, (argb >> 8 & 255) * by);
        int b = (int) Math.min(255, (argb & 255) * by);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void dot(int[] px, int w, int x, int y, int argb) {
        px[y * w + x] = argb;
    }

    private static final int[] HAIR = {0x2A1C14, 0x4A3222, 0x8A6A3C, 0x15151A, 0x8C8C90};
    private static final int[] SHIRTS = {0x8E2F36, 0x2F4B86, 0xB9B9BE, 0x55595F, 0xA8792E, 0x3B3F46, 0x6D4B82, 0x9C9FA6, 0x2F6E5E};

    /**
     * Two rows of people, smaller than the men before them but of the same kind, one in each yard: sitting and (the second half) on
     * their feet with their arms up; and apart from them everybody in the home team's colour, to be tinted.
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
                    px[(y0 + y) * w + x] = y % 9 == 8 ? 0xFF14171D : 0xFF1D2128;
                }
            }
            for (int row = 0; row < 2; row++) {
                for (int seat = 0; seat < CROWDS; seat++) {
                    int looks = r.nextInt(3);
                    boolean dark = r.nextInt(3) == 0;
                    boolean fan = r.nextInt(5) < 2;
                    int shirt = 0xFF000000 | (fan ? 0xFFFFFF : SHIRTS[r.nextInt(SHIRTS.length)]);
                    int hair = 0xFF000000 | HAIR[r.nextInt(HAIR.length)];
                    boolean cap = fan && r.nextInt(2) == 0;
                    boolean waves = fan && r.nextInt(4) == 0;
                    int aside = r.nextInt(2);
                    if (r.nextInt(14) == 0) {
                        continue;
                    }
                    double dim = 0.56 + 0.16 * row + 0.1 * up;
                    int skin = shade(dark ? 0xFF7A5138 : 0xFFC79A78, dim);
                    int x = seat * YARD + aside;
                    int y = y0 + row * 9 + (up == 1 ? 0 : 1);
                    int[] on = fan ? fans : px;
                    for (int dy = 4; dy < 9 - (up == 1 ? 0 : 1); dy++) { // shoulders, darker below
                        for (int dx = dy == 4 ? 1 : 0; dx < (dy == 4 ? 6 : 7); dx++) {
                            dot(on, w, x + dx, y + dy, shade(shirt, dim * (dx == 6 || dy > 6 ? 0.8 : 1)));
                        }
                    }
                    for (int dy = 0; dy < 4; dy++) {
                        for (int dx = 2; dx < 5; dx++) {
                            boolean eye = dy == 2 && dx == (looks == 0 ? 2 : looks == 1 ? 4 : 3);
                            if (dy == 0 && cap) {
                                dot(fans, w, x + dx, y, shade(0xFFFFFFFF, dim));
                            } else {
                                dot(px, w, x + dx, y + dy, dy == 0 ? shade(hair, dim) : eye ? shade(skin, 0.45) : skin);
                            }
                        }
                    }
                    for (int arm = 0; (up == 1 || waves) && arm < 7; arm += 6) { // both hands in the air
                        for (int dy = 0; dy < 5; dy++) {
                            dot(dy < 2 ? px : on, w, x + arm, y + dy, dy < 2 ? skin : shade(shirt, dim));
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
     * The men waiting at the side line, as big as those on the field, a row for each of {@link #BENCH_INKS}, in the first also what
     * they sit on; first sitting, then jumping, every second one, and then the others.
     */
    private static int[] bench() {
        int w = BENCH_WIDE * BENCHES;
        int[] px = new int[w * BENCH_HIGH * 3 * BENCH_INKS.size()];
        int feet = BENCH_UP - 2;
        for (int jump = 0; jump < 3; jump++) {
            int top = jump * BENCH_INKS.size() * BENCH_HIGH;
            for (int x = 0; x < w - 2 * BENCH_WIDE; x++) { // what they sit on, light metal on thin legs
                for (int up = 1; up < 16; up++) {
                    boolean leg = x % (2 * BENCH_WIDE) < 2;
                    int c = up > 11 ? 0xFFD5DAE0 : up > 7 ? 0xFF98A1AC : up == 7 ? FootballMan.RIM : leg ? 0xFF6E7681 : 0;
                    if (c != 0) {
                        dot(px, w, x, top + feet - up, c);
                    }
                }
            }
            for (int who = 0; who < FootballMan.SITTERS; who++) {
                int[][] man = FootballMan.bench(who, jump == 0 ? 0 : who % 2 == jump - 1 ? 2 : 1);
                for (int y = 0; y < BENCH_HIGH; y++) {
                    for (int x = 0; x < 2 * BENCH_WIDE; x++) {
                        int i = (FootballMan.FEET - feet - (jump == 0 ? 0 : 9) + y) * FootballMan.CELL + FootballMan.CELL / 2 - BENCH_WIDE + x;
                        int at = who * 2 * BENCH_WIDE + x;
                        for (int ink = 0; ink < BENCH_INKS.size(); ink++) { // as FootballMan counts them
                            if (man[ink][i] != 0) {
                                dot(px, w, at, top + y, 0);
                                dot(px, w, at, top + ink * BENCH_HIGH + y, man[ink][i]);
                            }
                        }
                    }
                }
            }
            table(px, w, TABLE * 2 * BENCH_WIDE, top + feet);
        }
        return whole(px, w, BENCH_WIDE, BENCH_HIGH);
    }

    /** A folding table with two drinks barrels and a few cups. */
    private static void table(int[] px, int w, int x0, int foot) {
        for (int x = 3; x < 41; x++) {
            for (int up = 0; up < 22; up++) {
                boolean edge = x == 3 || x == 40 || up == 21 || up == 14;
                int c = up > 13 ? edge ? FootballMan.RIM : up > 17 ? 0xFFE9EBEE : 0xFFB4BAC2 : x > 4 && x < 8 || x > 35 && x < 39 ? 0xFF59606A : 0;
                if (c != 0) {
                    dot(px, w, x0 + x, foot - up, c);
                }
            }
        }
        for (int n = 0; n < 2; n++) {
            int left = n == 0 ? 7 : 22;
            for (int x = 0; x < 14; x++) {
                for (int up = 0; up < 22; up++) {
                    boolean rim = x == 0 || x == 13 || up == 0 || up == 21;
                    int c = n == 0 ? 0xFFFF8A1E : 0xFF3E7FD0;
                    dot(px, w, x0 + left + x, foot - 18 - up, rim ? FootballMan.RIM : up > 15 ? 0xFFF2F2F2 : x > 9 ? shade(c, 0.82) : c);
                }
            }
        }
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
                px[i] = in[i] ? ring || y < 9 && dx * dx + (y - 4.5) * (y - 4.5) < 3 ? 0xFFFFFFFF : x >= MARKER_W / 2 + 1 ? 0xFFD9660A : 0xFFFF8A1E : beside ? FootballMan.RIM : 0;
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
                    px[y * w + n * FLAG_W + x] = in[i] ? c[i] : beside ? FootballMan.RIM : 0;
                }
            }
        }
        return whole(px, w, FLAG_W, FLAG_H);
    }

    private static final int THING_COLUMNS = 8;

    /**
     * In pixels as big as the men's: the ball by itself in eight turns, the same blocks as in a man's arm; its shadow, the small ball in an official's hands and
     * the puffs behind a flying one.
     */
    private static int[] balls() {
        int w = BALL * THING_COLUMNS;
        int[] px = new int[w * BALL * 2];
        for (int n = 0; n < 16; n++) {
            boolean ball = n < BALLS || n == HELD - THINGS;
            int[] block = ball ? FootballMan.ball(BALL, n < BALLS ? 180.0 * n / BALLS : 0, n < BALLS ? 2.5 : FootballMan.PX) : null;
            for (int y = 0; y < BALL; y++) {
                for (int x = 0; x < BALL; x++) {
                    double dx = x + 0.5 - BALL / 2.0;
                    double dy = BALL / 2.0 - y - 0.5;
                    int c = 0;
                    if (ball) {
                        c = block[y * BALL + x];
                    } else if (n == SHADOW - THINGS) {
                        c = dx * dx / 60 + dy * dy / 9 < 1 ? 0xFFFFFFFF : 0;
                    } else if (n == POINTER - THINGS) {
                        c = dy <= 4 && dy >= -4 && Math.abs(dx) < dy + 5 ? 0xFFFFFFFF : 0;
                    } else if (n >= 12) {
                        c = Math.max(Math.abs(dx), Math.abs(dy)) < 4 - (n - 12) * 0.9 ? 0xFFFFFFFF : 0;
                    }
                    px[(n / THING_COLUMNS * BALL + y) * w + n % THING_COLUMNS * BALL + x] = c;
                }
            }
        }
        return whole(px, w, BALL, BALL);
    }

    private static int[] ring() {
        int[] px = new int[RING_W * RING_H];
        for (int y = 0; y < RING_H; y++) {
            for (int x = 0; x < RING_W; x++) {
                double dx = (x + 0.5 - RING_W / 2.0) / (RING_W / 2.0);
                double dy = (y + 0.5 - RING_H / 2.0) / (RING_H / 2.0);
                double d = Math.sqrt(dx * dx + dy * dy);
                px[y * RING_W + x] = d < 1 && d > 0.76 ? 0xFFFFFFFF : 0;
            }
        }
        px[RING_W * RING_H - 1] = 0x01000000;
        return px;
    }

    /**
     * The goal, seen from the side line and only a little from the front, so that its two posts stand apart; the foot of the picture
     * is the end line. First the whole of it, right and left, then the near post of each alone.
     */
    private static int[] goals() {
        int w = GOAL_W * 4;
        int[] px = new int[w * GOAL_H];
        for (int n = 0; n < 4; n++) {
            boolean right = n % 2 == 0;
            boolean whole = n < 2;
            for (int y = 0; y < GOAL_H; y++) {
                for (int x = 0; x < GOAL_W; x++) {
                    int up = GOAL_H - 1 - y;
                    int bx = right ? x : GOAL_W - 1 - x;
                    // from the far post's foot (left, high) to the near post's (right, low)
                    double bar = GOAL_FAR_BAR + (bx + 0.5 - GOAL_FAR) / (GOAL_NEAR - GOAL_FAR) * (GOAL_NEAR_BAR - GOAL_FAR_BAR);
                    boolean post = (whole && (bx == 5 || bx == 6) || bx >= 22 && bx <= 24) && up >= bar - 1;
                    boolean cross = bx >= (whole ? 5 : 22) && bx <= 24 && Math.abs(up - bar) < 1.1;
                    boolean foot = whole && bx >= 13 && bx <= 15 && up < 30;
                    if (post || cross || foot) {
                        boolean dark = bx == 6 || bx == 24 || bx == 15 || cross && up < bar;
                        px[y * w + n * GOAL_W + x] = foot && up < 9 ? dark ? 0xFF24467E : 0xFF2F5BA2 : dark ? 0xFFC79A12 : 0xFFFFD23C;
                    }
                }
            }
            for (int post = whole ? 0 : 1; post < 2; post++) { // a little ribbon on each post
                for (int d = 0; d < 7; d++) {
                    int bx = post == 0 ? 7 : 25;
                    int x = Math.min(GOAL_W - 1, (right ? bx : GOAL_W - bx) + d / 3);
                    dot(px, w, n * GOAL_W + x, d, 0xFFFF5A2A);
                }
            }
            px[(GOAL_H - 1) * w + n * GOAL_W + GOAL_W - 1] = 0x01000000;
        }
        return px;
    }

    /** The helmets' coats, no two on one spot: nobody can say which letter the game draws first. */
    private static int[] emblems() {
        int w = EMBLEM_W * 8;
        int[] px = new int[w * EMBLEM_H];
        int[][] parts = HelmetArt.parts();
        for (int i = 0; i < EMBLEM_W * EMBLEM_H; i++) {
            int top = parts.length - 1;
            while (top >= 0 && parts[top][i] == 0) {
                top--;
            }
            if (top >= 0) {
                int x = i % EMBLEM_W;
                // a little lighter than it is elsewhere: so small a white shell would look grey
                int c = top == HelmetArt.SHELL ? shade(parts[top][i], 1.1) : parts[top][i];
                px[i / EMBLEM_W * w + top * EMBLEM_W + x] = c;
                px[i / EMBLEM_W * w + (parts.length + top) * EMBLEM_W + EMBLEM_W - 1 - x] = c;
            }
        }
        return whole(px, w, EMBLEM_W, EMBLEM_H);
    }

    /** None to three of three lights, none to two of two, and the ball. */
    private static int[] lights() {
        int w = LIGHTS_W * 8;
        int[] px = new int[w * LIGHTS_H];
        double cx = LIGHTS_W / 2.0;
        double cy = LIGHTS_H / 2.0;
        for (int n = 0; n < 7; n++) {
            int of = n < 4 ? 3 : 2;
            double first = cx - (of - 1) * 7;
            light(px, w, n, Paint.round(first - 8, 0, first + (of - 1) * 14 + 8, LIGHTS_H, 8), 0x14171C);
            for (int k = 0; k < of; k++) {
                boolean lit = k < n % 4;
                double x = first + 14 * k;
                light(px, w, n, Paint.circle(x, cy, 5.2), lit ? 0xFFE030 : 0x4A515C);
                light(px, w, n, lit ? Paint.circle(x - 1.5, cy - 1.5, 1.8) : Paint.circle(x, cy, 3.6), lit ? 0xFFF8C8 : 0x2A2F37);
            }
        }
        light(px, w, 7, lens(cx, cy, 15, 8), 0xF4F4F4);
        light(px, w, 7, lens(cx, cy, 13, 6.4), 0x8A4620);
        light(px, w, 7, lens(cx, cy - 0.8, 11.5, 5), 0xA85A2C);
        light(px, w, 7, Paint.rect(cx - 5, cy - 1, cx + 5, cy + 1), 0xFFFFFF);
        for (int x = -4; x <= 4; x += 4) {
            light(px, w, 7, Paint.rect(cx + x - 0.99, cy - 3, cx + x + 1, cy + 3), 0xFFFFFF);
        }
        return whole(px, w, LIGHTS_W, LIGHTS_H);
    }

    /** As wide and as high to each side as that, and pointed at its ends. */
    private static Paint.Shape lens(double cx, double cy, double wide, double high) {
        double r = (wide * wide + high * high) / (2 * high);
        return Paint.circle(cx, cy + r - high, r).and(Paint.circle(cx, cy - r + high, r));
    }

    private static void light(int[] px, int w, int n, Paint.Shape s, int rgb) {
        for (int y = 0; y < LIGHTS_H; y++) {
            for (int x = 0; x < LIGHTS_W; x++) {
                if (Paint.covers(s, x, y)) {
                    px[y * w + n * LIGHTS_W + x] = 0xFF000000 | rgb;
                }
            }
        }
    }
}
