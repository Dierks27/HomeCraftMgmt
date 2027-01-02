package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;
import com.dierks.homecraft.pack.Paint.Shape;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The remote control of the Parlor's big screen: the thing in the hand, and the painted buttons of its screens, up to three
 * slots wide and two high ({@code oversized_in_gui}; the other slots of a button hold {@link #NONE}).
 *
 * <p>Most buttons are one ready picture ({@link #fixed}). Three are put together by the item itself, out of words and colours it
 * carries ({@code custom_model_data}): a game ({@link #GAME}), a helmet on its colour ({@link #HELMET}) and a big play
 * ({@link #PLAY}). So thirty-two teams need thirty-two names and not a thousand pictures. Teams' names and colours, never a
 * logo. Letters are our own, four wide and seven high.
 *
 * <p>An owner's file at the same path, or an item definition of the same name, replaces any of it. Pure: no server.
 */
public final class RemoteArt {

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";
    private static final String DIR = "remote";

    /** In the hand. */
    public static final String REMOTE = "remote";
    /** The slots of a button beside the one its picture is in. */
    public static final String NONE = "remote_none";
    /** Words: visitors, hosts, {@link End}, what stands under it (a day, or the time by {@link #clock}: five words), {@link #FRAMED}. */
    public static final String GAME = "remote_game";
    /** Words: team. Colours: {@link #helmet}. The visitors' looks right, the hosts' left. */
    public static final String HELMET = "remote_helmet";
    public static final String HELMET_LEFT = "remote_helmet_left";
    /** Words: {@link Big}, quarter ("Q1" to "Q4", "OT"), {@link #clock}. Colours: {@link #play}. */
    public static final String PLAY = "remote_play";
    /** The word for a yellow frame: that one is on the screen. */
    public static final String FRAMED = "on";

    /** What a game's button says at its right end. */
    public enum End {
        LIVE, SOON, REPLAY, HALF1, HALF2, HALF3, HALF4, SEEN, OFF;

        public String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The kinds of big plays. */
    public enum Big {
        TOUCHDOWN("TOUCHDOWN"), FIELD_GOAL("FIELD GOAL"), TURNOVER("TURNOVER"), LONG("LONG GAIN"), STOP("STOP"), SAFETY("SAFETY"), BLOCKED("BLOCKED");

        private final String label;

        Big(String label) {
            this.label = label;
        }

        public String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The names on the buttons, by the short code of the score strip. */
    static final Map<String, String> TEAMS = new TreeMap<>(Map.ofEntries(
            Map.entry("ARI", "CARDINALS"), Map.entry("ATL", "FALCONS"), Map.entry("BAL", "RAVENS"), Map.entry("BUF", "BILLS"),
            Map.entry("CAR", "PANTHERS"), Map.entry("CHI", "BEARS"), Map.entry("CIN", "BENGALS"), Map.entry("CLE", "BROWNS"),
            Map.entry("DAL", "COWBOYS"), Map.entry("DEN", "BRONCOS"), Map.entry("DET", "LIONS"), Map.entry("GB", "PACKERS"),
            Map.entry("HOU", "TEXANS"), Map.entry("IND", "COLTS"), Map.entry("JAX", "JAGUARS"), Map.entry("KC", "CHIEFS"),
            Map.entry("LAC", "CHARGERS"), Map.entry("LAR", "RAMS"), Map.entry("LV", "RAIDERS"), Map.entry("MIA", "DOLPHINS"),
            Map.entry("MIN", "VIKINGS"), Map.entry("NE", "PATRIOTS"), Map.entry("NO", "SAINTS"), Map.entry("NYG", "GIANTS"),
            Map.entry("NYJ", "JETS"), Map.entry("PHI", "EAGLES"), Map.entry("PIT", "STEELERS"), Map.entry("SEA", "SEAHAWKS"),
            Map.entry("SF", "49ERS"), Map.entry("TB", "BUCCANEERS"), Map.entry("TEN", "TITANS"), Map.entry("WSH", "COMMANDERS"),
            Map.entry("AFC", "AFC"), Map.entry("NFC", "NFC"), // the all-star game
            Map.entry("TBD", "TBD"))); // whoever wins the game before it

    static final List<String> DAYS = List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");

    private RemoteArt() {
    }

    // ---- for whoever makes the items -----------------------------------------------------------------------------------

    /** A ready picture's model name. */
    public static String fixed(String button) {
        return "remote_" + button;
    }

    /** The word for a team's name; one without a name here, as in a playoff game whose teams are not known yet, is "TBD". */
    public static String team(String code) {
        String c = code.toUpperCase(Locale.ROOT);
        return TEAMS.containsKey(c) ? c : "TBD";
    }

    /** "7:56" as the four words the buttons want: each digit in its place, "-" for none. */
    public static List<String> clock(String told) {
        String c = told == null ? "" : told.trim();
        int at = c.indexOf(':');
        if (at < 1 || !c.matches("\\d{1,2}:\\d{2}.*")) {
            return List.of("-", "-", "-", "-");
        }
        return List.of(at == 2 ? c.substring(0, 1) : "-", c.substring(at - 1, at), c.substring(at + 1, at + 2), c.substring(at + 2, at + 3));
    }

    /** The colours of {@link #GAME}: upper half, lower half, the light on its edge, the shade on its edge, and each name's ink. */
    public static int[] game(int away, int home, int inkAway, int inkHome) {
        return new int[]{away, home, lighter(away), darker(home), inkAway, inkHome};
    }

    /** The colours of {@link #HELMET}. */
    public static int[] helmet(int ground, int ink, int shell, int stripe) {
        return new int[]{ground, lighter(ground), darker(ground), ink, mix(shell, 0xFFFFFF, 0.18), stripe};
    }

    /** The colours of {@link #PLAY}. */
    public static int[] play(int ground, int ink) {
        return new int[]{ground, lighter(ground), darker(ground), ink};
    }

    private static int lighter(int c) {
        return mix(c, 0xFFFFFF, 0.3);
    }

    private static int darker(int c) {
        return mix(c, 0, 0.3);
    }

    private static int mix(int a, int b, double part) {
        int out = 0;
        for (int i = 0; i < 24; i += 8) {
            out |= (int) Math.round((a >> i & 255) * (1 - part) + (b >> i & 255) * part) << i;
        }
        return out;
    }

    // ---- letters -------------------------------------------------------------------------------------------------------

    private static final Map<Character, String[]> LETTERS = new java.util.HashMap<>();

    private static void letter(char c, String rows) {
        LETTERS.put(c, rows.split(" "));
    }

    static {
        letter('A', "0110 1001 1001 1111 1001 1001 1001");
        letter('B', "1110 1001 1001 1110 1001 1001 1110");
        letter('C', "0111 1000 1000 1000 1000 1000 0111");
        letter('D', "1110 1001 1001 1001 1001 1001 1110");
        letter('E', "1111 1000 1000 1110 1000 1000 1111");
        letter('F', "1111 1000 1000 1110 1000 1000 1000");
        letter('G', "0111 1000 1000 1011 1001 1001 0111");
        letter('H', "1001 1001 1001 1111 1001 1001 1001");
        letter('I', "111 010 010 010 010 010 111");
        letter('J', "0011 0001 0001 0001 0001 1001 0110");
        letter('K', "1001 1001 1010 1100 1010 1001 1001");
        letter('L', "1000 1000 1000 1000 1000 1000 1111");
        letter('M', "10001 11011 10101 10101 10001 10001 10001");
        letter('N', "1001 1101 1101 1011 1011 1001 1001");
        letter('O', "0110 1001 1001 1001 1001 1001 0110");
        letter('P', "1110 1001 1001 1110 1000 1000 1000");
        letter('Q', "0110 1001 1001 1001 1001 1011 0111");
        letter('R', "1110 1001 1001 1110 1010 1001 1001");
        letter('S', "0111 1000 1000 0110 0001 0001 1110");
        letter('T', "11111 00100 00100 00100 00100 00100 00100");
        letter('U', "1001 1001 1001 1001 1001 1001 0110");
        letter('V', "10001 10001 10001 01010 01010 00100 00100");
        letter('W', "10001 10001 10001 10101 10101 11011 10001");
        letter('X', "1001 1001 1001 0110 1001 1001 1001");
        letter('Y', "10001 10001 01010 00100 00100 00100 00100");
        letter('Z', "1111 0001 0010 0100 1000 1000 1111");
        letter('0', "0110 1001 1001 1001 1001 1001 0110");
        letter('1', "0010 0110 0010 0010 0010 0010 0111");
        letter('2', "0110 1001 0001 0010 0100 1000 1111");
        letter('3', "1110 0001 0001 0110 0001 0001 1110");
        letter('4', "1001 1001 1001 1111 0001 0001 0001");
        letter('5', "1111 1000 1000 1110 0001 0001 1110");
        letter('6', "0110 1000 1000 1110 1001 1001 0110");
        letter('7', "1111 0001 0001 0010 0010 0100 0100");
        letter('8', "0110 1001 1001 0110 1001 1001 0110");
        letter('9', "0110 1001 1001 0111 0001 0001 0110");
        letter(':', "0 0 1 0 1 0 0");
        letter('-', "000 000 000 111 000 000 000");
        letter(' ', "00 00 00 00 00 00 00");
    }

    /** How many letter pixels a word takes. */
    static int wide(String t) {
        int n = -1;
        for (char c : t.toCharArray()) {
            n += LETTERS.get(c)[0].length() + 1;
        }
        return n;
    }

    /** A picture, four dots to a pixel of the screen; clear or solid. */
    static final class Pic {
        final int w;
        final int h;
        final int[] px;

        Pic(int w, int h) {
            this.w = w;
            this.h = h;
            this.px = new int[w * h];
        }

        Pic fill(Shape s, int rgb) {
            return fill(s, rgb, 1);
        }

        /** {@code part}: how much of the colour, over what is there already. */
        Pic fill(Shape s, int rgb, double part) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (Paint.covers(s, x, y) && (part >= 1 || px[y * w + x] != 0)) {
                        px[y * w + x] = 0xFF000000 | (part >= 1 ? rgb : mix(px[y * w + x] & 0xFFFFFF, rgb, part));
                    }
                }
            }
            return this;
        }

        /** Cuts away what is not in the shape. */
        Pic only(Shape s) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (!Paint.covers(s, x, y)) {
                        px[y * w + x] = 0;
                    }
                }
            }
            return this;
        }

        Pic word(String t, double x, double y, int dots, int rgb) {
            for (char c : t.toCharArray()) {
                String[] rows = LETTERS.get(c);
                for (int j = 0; j < rows.length; j++) {
                    for (int i = 0; i < rows[j].length(); i++) {
                        if (rows[j].charAt(i) == '1') {
                            fill(Paint.rect(x + i * dots, y + j * dots, x + (i + 1) * dots, y + (j + 1) * dots), rgb);
                        }
                    }
                }
                x += (rows[0].length() + 1) * dots;
            }
            return this;
        }

        Pic middle(String t, double cx, double y, int dots, int rgb) {
            return word(t, Math.round(cx - wide(t) * dots / 2.0), y, dots, rgb);
        }

        /** Round corners, a light upper edge, a darker lower one. */
        Pic button(double r) {
            fill(Paint.rect(0, 0, w, 3), 0xFFFFFF, 0.27);
            fill(Paint.rect(0, h - 4, w, h), 0, 0.27);
            return only(Paint.round(0, 0, w, h, r));
        }

        Pic frame(int thick) {
            return fill(Paint.round(0, 0, w, h, 8).minus(Paint.round(thick, thick, w - thick, h - thick, 8 - thick / 2.0)), YELLOW);
        }
    }

    // ---- colours -------------------------------------------------------------------------------------------------------

    private static final int WHITE = 0xF4F4F4;
    private static final int DARK = 0x2A2E36;
    private static final int RED = 0xC8102E;
    private static final int BLUE = 0x2F6FD6;
    private static final int CREAM = 0xFFF3D6;
    private static final int YELLOW = 0xFFE36E;
    private static final int GOLD = 0xFFC94A;
    private static final int GREEN = 0x35B34A;
    private static final int GREY = 0x8A919B;

    // ---- small pictures ------------------------------------------------------------------------------------------------

    private static void football(Pic p, double x, double y, double w, double h) {
        p.fill(Paint.ellipse(x + w / 2, y + h / 2, w / 2, h / 2), 0x6E3518).fill(Paint.ellipse(x + w / 2, y + h * 0.45, w / 2, h * 0.45), 0x9A4E22)
                .fill(Paint.rect(x + w * 0.27, y + h * 0.44, x + w * 0.73, y + h * 0.54), WHITE);
        for (int k = 0; k < 4; k++) {
            double at = x + w * (0.33 + 0.105 * k);
            p.fill(Paint.rect(at, y + h * 0.3, at + Math.max(2, w * 0.035), y + h * 0.7), WHITE);
        }
    }

    private static Shape arrow(double x, double y, double s) {
        return Paint.poly(x, y, x + s * 0.85, y + s / 2, x, y + s);
    }

    private static Shape tick(double x, double y, double s, double w) {
        return Paint.line(x, y + s * 0.55, x + s * 0.35, y + s * 0.9, w).or(Paint.line(x + s * 0.35, y + s * 0.9, x + s, y + s * 0.1, w));
    }

    /** Part of a ring; angles in degrees as a clock's hand goes, 0 to the right. */
    private static Shape arc(double cx, double cy, double r, double w, double from, double to) {
        return (x, y) -> {
            double d = Math.hypot(x - cx, y - cy);
            double a = Math.toDegrees(Math.atan2(y - cy, x - cx));
            while (a < from) {
                a += 360;
            }
            return d <= r && d >= r - w && a <= to;
        };
    }

    private static Shape dot(double cx, double cy, double r) {
        return Paint.circle(cx, cy, r);
    }

    /** A card in the dark colour or any other. */
    private static Pic card(int cols, int rows, int ground) {
        Pic p = new Pic((cols * 18 - 1) * 4, (rows * 18 - 1) * 4);
        return p.fill(Paint.rect(0, 0, p.w, p.h), ground);
    }

    private static Pic tab(String word, int ground, boolean on, boolean ball) {
        Pic p = card(2, 1, ground);
        if (ball) {
            football(p, 7, 23, 30, 20);
        } else {
            p.fill(Paint.rect(7, 20, 34, 41), WHITE).fill(Paint.rect(10, 23, 31, 38), 0x2B3B55).fill(Paint.rect(14, 44, 27, 47), WHITE);
        }
        p.word(word, 40 + Math.max(0, (p.w - 45 - wide(word) * 3) / 2), 24, 3, 0xFFFFFF).button(8);
        return on ? p.frame(6) : p.fill(Paint.rect(0, 0, p.w, p.h), 0x14141A, 0.3);
    }

    /** What is drawn on a round button, 68 dots wide, round its middle. */
    private interface Sign {
        void on(Pic p, int ink);
    }

    private static final double C = 34;

    private static Pic round(int face, Sign sign) {
        return round(face, face == CREAM ? BLUE : WHITE, sign);
    }

    private static Pic round(int face, int ink, Sign sign) {
        Pic p = new Pic(68, 68);
        p.fill(dot(C, C + 4, 30), mix(face, 0, 0.3)).fill(dot(C, C - 1, 30), face).fill(arc(C, C - 1, 26, 3, 200, 290), mix(face, 0xFFFFFF, 0.5));
        sign.on(p, ink);
        return p;
    }

    private static void speaker(Pic p, int ink) {
        p.fill(Paint.poly(15, 27, 23, 27, 32, 19, 32, 47, 23, 39, 15, 39), ink);
    }

    private static void mic(Pic p, int ink) {
        p.fill(Paint.round(27, 13, 41, 37, 7), ink).fill(arc(C, 30, 15, 4, 0, 180), ink).fill(Paint.rect(32, 44, 36, 52), ink)
                .fill(Paint.rect(25, 50, 43, 54), ink);
    }

    private static void slash(Pic p, int face) {
        p.fill(Paint.line(17, 17, 51, 50, 9), face).fill(Paint.line(17, 17, 51, 50, 5), 0xD9433A);
    }

    private static final Map<String, Pic> FIXED = new LinkedHashMap<>();

    static {
        for (boolean on : new boolean[]{true, false}) {
            FIXED.put("games" + (on ? "_on" : ""), tab("GAMES", 0x2E8B3D, on, true));
            FIXED.put("tv" + (on ? "_on" : ""), tab("TV", 0x2F6FB6, on, false));
            FIXED.put("power" + (on ? "_on" : ""), round(on ? GREEN : GREY, (p, ink) -> p.fill(arc(C, C, 15, 6, -50, 230), ink).fill(Paint.rect(31, 14, 37, 32), ink)));
        }
        FIXED.put("close", round(0xD9433A, (p, ink) -> p.fill(Paint.line(23, 22, 45, 44, 7).or(Paint.line(45, 22, 23, 44, 7)), ink)));
        FIXED.put("return", round(0x2F6FB6, (p, ink) -> p.fill(Paint.poly(17, 33, 33, 18, 33, 26, 50, 26, 50, 40, 33, 40, 33, 48), ink)));
        FIXED.put("right", round(CREAM, (p, ink) -> p.fill(Paint.poly(51, 33, 35, 18, 35, 26, 18, 26, 18, 40, 35, 40, 35, 48), 0xD9433A)));
        FIXED.put("left", round(CREAM, (p, ink) -> p.fill(Paint.poly(17, 33, 33, 18, 33, 26, 50, 26, 50, 40, 33, 40, 33, 48), 0xD9433A)));
        // the sound
        FIXED.put("softer", round(CREAM, (p, ink) -> {
            speaker(p, ink);
            p.fill(Paint.rect(38, 30, 52, 36), ink);
        }));
        FIXED.put("louder", round(CREAM, (p, ink) -> {
            speaker(p, ink);
            p.fill(Paint.rect(38, 30, 52, 36), ink).fill(Paint.rect(42, 26, 48, 40), ink);
        }));
        FIXED.put("sound_on", round(CREAM, (p, ink) -> {
            speaker(p, ink);
            p.fill(arc(33, 33, 11, 4, -55, 55), ink).fill(arc(33, 33, 19, 4, -55, 55), ink);
        }));
        FIXED.put("sound_off", round(CREAM, (p, ink) -> {
            speaker(p, ink);
            p.fill(Paint.line(40, 27, 51, 39, 5).or(Paint.line(51, 27, 40, 39, 5)), 0xD9433A);
        }));
        // what the TV does
        FIXED.put("pause", round(CREAM, (p, ink) -> p.fill(Paint.rect(23, 20, 31, 46), ink).fill(Paint.rect(37, 20, 45, 46), ink)));
        FIXED.put("resume", round(CREAM, (p, ink) -> p.fill(arrow(25, 19, 28), ink)));
        FIXED.put("next", round(CREAM, (p, ink) -> p.fill(Paint.poly(22, 21, 39, 33, 22, 45), ink).fill(Paint.rect(41, 20, 46, 46), ink)));
        FIXED.put("back", round(CREAM, (p, ink) -> p.fill(Paint.poly(46, 21, 29, 33, 46, 45), ink).fill(Paint.rect(22, 20, 27, 46), ink)));
        FIXED.put("five", round(CREAM, (p, ink) -> p.fill(arc(C, C - 1, 21, 6, -60, 230), ink).fill(Paint.poly(33, 3, 33, 24, 18, 14), ink)
                .middle("5", C, 23, 3, ink)));
        FIXED.put("big", round(CREAM, (p, ink) -> {
            p.fill(DressArt.star(C, 24, 15, 7), 0xE0A91E);
            football(p, 19, 36, 30, 17);
        }));
        FIXED.put("live", label("GO LIVE", RED, p -> p.fill(dot(24, 33, 9), 0xFFFFFF)));
        // to the stadium, and back to the bar
        FIXED.put("stadium", round(0x4E9E46, (p, ink) -> {
            p.fill(Paint.ellipse(C, 40, 25, 15), 0x8A929C).fill(Paint.ellipse(C, 41, 20, 10.5), 0xC3C9D0).fill(Paint.ellipse(C, 43, 15, 7), 0x2F7A33)
                    .fill(Paint.rect(33, 36, 35, 50), WHITE).fill(Paint.rect(26, 37, 27.5, 49), WHITE).fill(Paint.rect(40.5, 37, 42, 49), WHITE);
            football(p, 21, 10, 26, 16);
        }));
        FIXED.put("bar", round(0xC98A3A, (p, ink) -> p.fill(Paint.round(18, 20, 50, 28, 4), 0xB21E2B).fill(Paint.rect(20, 28, 48, 31), GOLD)
                .fill(Paint.poly(23, 31, 27, 31, 23, 54, 19, 54).or(Paint.poly(41, 31, 45, 31, 49, 54, 45, 54)), 0x4A2E1A).fill(Paint.rect(22, 42, 46, 45), 0x4A2E1A)));
        // Hank
        for (boolean on : new boolean[]{true, false}) {
            int face = on ? 0x8BD48A : CREAM;
            String tail = on ? "_on" : "";
            FIXED.put("hank" + tail, round(face, on ? 0x1F5E2B : BLUE, (p, ink) -> {
                mic(p, ink);
                p.fill(arc(C, 24, 22, 4, -35, 35), ink).fill(arc(C, 24, 22, 4, 145, 215), ink);
            }));
            FIXED.put("hank_less" + tail, round(face, on ? 0x1F5E2B : BLUE, RemoteArt::mic));
            FIXED.put("hank_off" + tail, round(face, on ? 0x1F5E2B : BLUE, (p, ink) -> {
                mic(p, ink);
                slash(p, face);
            }));
        }
        // the little field on its table
        for (boolean on : new boolean[]{true, false}) {
            FIXED.put("field" + (on ? "_on" : ""), round(on ? 0x8BD48A : CREAM, (p, ink) -> {
                p.fill(Paint.poly(19, 29, 49, 29, 58, 47, 10, 47), on ? 0x2E8B3D : 0x7C8A80).fill(Paint.rect(10, 47, 58, 52), 0x5A3A22);
                for (int i = 1; i < 4; i++) {
                    p.fill(Paint.line(19 + i * 7.5, 29, 10 + i * 12, 47, 1.6), 0xFFFFFF);
                }
                p.fill(Paint.line(34, 27, 34, 21, 3).or(Paint.line(27, 21, 41, 21, 3)).or(Paint.line(27, 21, 27, 11, 3)).or(Paint.line(41, 21, 41, 11, 3)), on ? 0xE0A91E : 0x9A9A8A);
            }));
        }
        // a game's own page
        FIXED.put("watch_live", big("WATCH LIVE", RED, p -> p.fill(dot(106, 46, 26), 0xFFFFFF).fill(dot(106, 46, 16), RED).fill(dot(106, 46, 9), 0xFFFFFF)));
        FIXED.put("go_on", big("GO ON", 0xD9931F, p -> p.fill(arrow(86, 20, 54), 0xFFFFFF).fill(Paint.rect(70, 20, 79, 74), 0xFFFFFF)));
        FIXED.put("play_it", big("PLAY", 0x2E8B3D, p -> p.fill(arrow(84, 20, 54), 0xFFFFFF)));
        FIXED.put("waits", big("WAIT", 0x24508A, p -> p.fill(dot(106, 47, 27), WHITE).fill(Paint.rect(104, 28, 109, 50), 0x24508A).fill(Paint.rect(104, 46, 121, 51), 0x24508A)));
        FIXED.put("stopped", label("GO ON", 0xD9931F, p -> p.fill(arrow(18, 20, 28), 0xFFFFFF).fill(Paint.rect(10, 20, 15, 48), 0xFFFFFF)));
        FIXED.put("missed", label("MISSED", 0x6A3FA0, p -> p.fill(Paint.poly(27, 20, 9, 34, 27, 48), 0xFFFFFF).fill(Paint.poly(45, 20, 27, 34, 45, 48), 0xFFFFFF)));
        FIXED.put("kickoff", label("KICKOFF", 0x2E8B3D, p -> football(p, 9, 22, 34, 22)));
        for (int q = 1; q <= 4; q++) {
            FIXED.put("q" + q, quarter(q, 0x3A5FA8));
            FIXED.put("q" + q + "_not", quarter(q, 0x5A606B));
        }
        FIXED.put("spoiler", spoiler());
        // what the TV shows
        FIXED.put("is_live", state("LIVE", RED, p -> p.fill(dot(106, 46, 21), 0xFFFFFF)));
        FIXED.put("is_replay", state("REPLAY", DARK, p -> p.fill(arrow(90, 26, 40), WHITE)));
        FIXED.put("is_behind", state("REWOUND", 0x6A3FA0, p -> p.fill(Paint.poly(104, 26, 76, 46, 104, 66), WHITE).fill(Paint.poly(134, 26, 106, 46, 134, 66), WHITE)));
        FIXED.put("is_paused", state("PAUSED", 0x8A5A14, p -> p.fill(Paint.rect(86, 26, 100, 66), WHITE).fill(Paint.rect(112, 26, 126, 66), WHITE)));
        FIXED.put("is_soon", state("COMING UP", 0x24508A, p -> p.fill(dot(106, 46, 22), WHITE).fill(Paint.rect(104, 30, 108, 48), 0x24508A).fill(Paint.rect(104, 45, 119, 49), 0x24508A)));
        FIXED.put("is_over", state("FINAL", DARK, p -> p.fill(tick(84, 24, 44, 9), WHITE)));
        FIXED.put("is_getting", state("ONE MOMENT", DARK, p -> p.fill(dot(78, 46, 8), WHITE).fill(dot(106, 46, 8), WHITE).fill(dot(134, 46, 8), WHITE)));
        FIXED.put("is_not", state("NOT PLAYED", 0x5A606B, p -> p.fill(Paint.line(90, 30, 122, 62, 8).or(Paint.line(122, 30, 90, 62, 8)), WHITE)));
        FIXED.put("is_off", state("OFF", 0x15171B, p -> p.fill(arc(106, 47, 21, 6, -50, 230), GREY).fill(Paint.rect(103, 20, 109, 46), GREY)));
    }

    private interface Draw {
        void on(Pic p);
    }

    /** Three slots, one high: a sign and a word. */
    private static Pic label(String word, int ground, Draw sign) {
        Pic p = card(3, 1, ground);
        sign.on(p);
        return p.word(word, 46 + Math.max(0, (p.w - 54 - wide(word) * 4) / 2), 20, 4, 0xFFFFFF).button(8);
    }

    /** Three slots, two high. */
    private static Pic big(String word, int ground, Draw sign) {
        Pic p = card(3, 2, ground);
        p.fill(dot(106, 46, 44), mix(ground, 0xFFFFFF, 0.14));
        sign.on(p);
        p.fill(Paint.rect(0, 98, p.w, p.h), mix(ground, 0, 0.38));
        return p.middle(word, 106, 106, 4, 0xFFFFFF).button(12);
    }

    private static Pic state(String word, int ground, Draw sign) {
        Pic p = card(3, 2, ground);
        sign.on(p);
        p.middle(word, 106, 90, wide(word) > 46 ? 3 : 4, WHITE).button(12);
        // it goes on without a seam from the card left of it
        for (int y = 0; y < p.h; y++) {
            for (int x = 0; x < 12; x++) {
                if (p.px[y * p.w + x] == 0) {
                    p.px[y * p.w + x] = 0xFF000000 | mix(ground, y < p.h / 2 ? 0xFFFFFF : 0, 0.27);
                }
            }
        }
        return p;
    }

    private static Pic quarter(int q, int ground) {
        return card(1, 1, ground).middle("Q" + q, 34, 20, 4, ground == 0x5A606B ? 0xA9AFB8 : 0xFFFFFF).button(8);
    }

    private static Pic spoiler() {
        Pic p = card(3, 1, 0xF2C230);
        for (int x = -68; x < p.w; x += 34) { // stripes, as on a door one does not open by accident
            p.fill(Paint.poly(x, 68, x + 17, 68, x + 85, 0, x + 68, 0), 0x1D1F24);
        }
        p.fill(Paint.round(7, 9, p.w - 7, p.h - 10, 6), 0x1D1F24);
        return p.middle("BIG PLAYS", 106, 13, 3, 0xFFFFFF).middle("SPOILERS", 106, 37, 3, 0xF2C230).button(8);
    }

    // ---- what the put-together ones are made of -------------------------------------------------------------------------

    /** The right end of a game's button, 11 by 17 pixels. */
    private static Pic end(End e) {
        int ground = e == End.LIVE ? RED : e == End.SOON ? 0x24508A : e == End.OFF ? 0x5A606B : DARK;
        Pic p = new Pic(44, 68).fill(Paint.rect(0, 0, 44, 68), ground);
        switch (e) {
            case LIVE -> p.fill(dot(22, 19, 9.5), 0xFFFFFF).middle("LIVE", 22, 40, 2, 0xFFFFFF);
            case SOON -> p.fill(dot(22, 20, 13), WHITE).fill(Paint.rect(20, 10, 23, 22), ground).fill(Paint.rect(20, 19, 30, 22), ground);
            case SEEN -> p.fill(tick(9, 8, 25, 6), 0x6FD36B);
            case OFF -> p.fill(Paint.line(13, 11, 31, 29, 5).or(Paint.line(31, 11, 13, 29, 5)), WHITE);
            default -> p.fill(arrow(13, 8, 25), e == End.REPLAY ? WHITE : GOLD);
        }
        if (e.name().startsWith("HALF")) {
            p.fill(Paint.rect(5, 60, 39, 65), 0x5A606B).fill(Paint.rect(5, 60, 5 + 34 * (e.ordinal() - End.HALF1.ordinal() + 1) / 4.0, 65), GOLD);
        }
        p.fill(Paint.rect(0, 0, 44, 3), 0xFFFFFF, 0.27).fill(Paint.rect(0, 64, 44, 68), 0, 0.27);
        return p.only(Paint.round(-20, 0, 44, 68, 8));
    }

    /** The left end of a big play's button, 16 by 17 pixels. */
    private static Pic kind(Big b) {
        Pic p = new Pic(68, 68).fill(Paint.rect(0, 0, 68, 68), DARK);
        switch (b) {
            case TOUCHDOWN -> {
                p.fill(DressArt.star(34, 32, 30, 15), GOLD);
                football(p, 14, 23, 40, 23);
            }
            case FIELD_GOAL -> {
                p.fill(Paint.rect(31, 38, 37, 60), 0xFFD84D).fill(Paint.rect(14, 36, 54, 42), 0xFFD84D).fill(Paint.rect(14, 8, 19, 40), 0xFFD84D)
                        .fill(Paint.rect(49, 8, 54, 40), 0xFFD84D);
                football(p, 25, 14, 19, 13);
            }
            case TURNOVER -> p.fill(Paint.rect(12, 20, 42, 27), 0xFF6B5E).fill(Paint.poly(40, 11, 58, 23.5, 40, 36), 0xFF6B5E)
                    .fill(Paint.rect(26, 43, 56, 50), 0x6FD36B).fill(Paint.poly(28, 34, 10, 46.5, 28, 59), 0x6FD36B);
            case LONG -> {
                for (int x = 10; x < 60; x += 12) {
                    p.fill(Paint.rect(x, 46, x + 3, x % 24 == 10 ? 58 : 54), 0xB9C0CA);
                }
                p.fill(Paint.rect(8, 23, 42, 33), 0x6FC3FF).fill(Paint.poly(38, 11, 61, 28, 38, 45), 0x6FC3FF);
            }
            case STOP, BLOCKED -> p.fill(octagon(34, 33, 27), WHITE).fill(octagon(34, 33, 23), 0xD9433A).fill(Paint.rect(18, 29, 50, 38), WHITE);
            case SAFETY -> p.fill(Paint.round(14, 8, 54, 58, 12), 0x3E8E4F).middle("2", 34, 12, 6, WHITE);
        }
        p.fill(Paint.rect(0, 0, 68, 3), 0xFFFFFF, 0.27).fill(Paint.rect(0, 64, 68, 68), 0, 0.27);
        Pic out = new Pic(64, 68); // two dots less on either side
        for (int y = 0; y < 68; y++) {
            System.arraycopy(p.px, y * 68 + 2, out.px, y * 64, 64);
        }
        return out.only(Paint.round(0, 0, 90, 68, 8));
    }

    private static Shape octagon(double cx, double cy, double r) {
        double[] xy = new double[16];
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            xy[2 * i] = cx + r * Math.cos(a);
            xy[2 * i + 1] = cy + r * Math.sin(a);
        }
        return Paint.poly(xy);
    }

    /** A word alone, one dot to a letter's pixel, in white: the item tints it. */
    private static Pic word(String t) {
        return new Pic(wide(t), 7).word(t, 0, 0, 1, 0xFFFFFF);
    }

    private static final int[][] STRIPE = {{6, 1}, {7, 1}, {8, 0}, {9, 0}, {10, 0}, {11, 0}, {12, 1}, {13, 1}, {14, 1}, {15, 2}, {16, 3}, {17, 4},
            {18, 5}, {9, 1}, {10, 1}, {11, 1}, {12, 2}, {13, 2}, {14, 2}, {15, 3}, {16, 4}, {17, 5}};

    /** One helmet for all: its shell in greys (tinted), its stripe (tinted), the grille, and a white rim behind it. Looks right. */
    private static Pic[] helmetParts() {
        int w = 28;
        int h = 24;
        Shape hole = Paint.rect(15, 12, 23, 22);
        Shape back = Paint.ellipse(11.5, 11.5, 10, 10).or(Paint.rect(5, 14, 15, 20));
        Pic shell = new Pic(w, h).fill(back.minus(hole), 0x8C8C8C).fill(Paint.ellipse(11.5, 10.5, 9, 9).or(Paint.rect(5, 14, 15, 19)).minus(hole), 0xD8D8D8)
                .fill(Paint.ellipse(8, 5.5, 2.4, 2), 0xFFFFFF).fill(Paint.rect(9, 12, 12, 15), 0x8C8C8C);
        Pic stripe = new Pic(w, h);
        for (int[] at : STRIPE) {
            stripe.px[(at[1] + 1) * w + at[0] + 1] = 0xFFFFFFFF;
        }
        Pic bars = new Pic(w, h);
        for (Shape s : new Shape[]{Paint.rect(14, 12, 24, 13), Paint.rect(14, 16, 25, 17), Paint.rect(14, 19, 23, 20), Paint.rect(23, 12, 24, 15),
                Paint.rect(24, 15, 25, 18), Paint.rect(22, 18, 24, 19)}) {
            bars.fill(s, 0xE3E6EA);
        }
        bars.fill(Paint.rect(19, 13, 20, 19), 0x8C939B);
        Pic rim = new Pic(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean near = false;
                for (int k = 0; k < 9; k++) {
                    int xx = x + k % 3 - 1;
                    int yy = y + k / 3 - 1;
                    near |= xx >= 0 && yy >= 0 && xx < w && yy < h && (shell.px[yy * w + xx] | stripe.px[yy * w + xx] | bars.px[yy * w + xx]) != 0;
                }
                if (near) {
                    rim.px[y * w + x] = 0xFFFFFFFF;
                }
            }
        }
        return new Pic[]{rim, shell, stripe, bars};
    }

    /** The thing in the hand, sixteen dots wide. */
    static Pic inHand() {
        Pic p = new Pic(16, 16);
        int body = 0x2B2F38;
        p.fill(Paint.rect(4, 0, 12, 16).minus(Paint.rect(4, 0, 5, 1)).minus(Paint.rect(11, 0, 12, 1)).minus(Paint.rect(4, 15, 5, 16)).minus(Paint.rect(11, 15, 12, 16)), 0x15171C);
        p.fill(Paint.rect(5, 1, 11, 15), body).fill(Paint.rect(5, 1, 6, 15), 0x474D59);
        p.fill(Paint.rect(9, 2, 11, 4), GREEN).fill(Paint.rect(6, 2, 8, 4), 0xD9433A);
        p.fill(Paint.rect(6, 5, 11, 9), 0x9A4E22).fill(Paint.rect(7, 6, 10, 7), WHITE);
        for (int[] at : new int[][]{{6, 5}, {10, 5}, {6, 8}, {10, 8}}) {
            p.px[at[1] * 16 + at[0]] = 0xFF000000 | body;
        }
        p.fill(Paint.rect(6, 10, 8, 12), 0xE9574E).fill(Paint.rect(9, 10, 11, 12), 0x9470E0);
        return p.fill(Paint.rect(6, 13, 8, 14), CREAM).fill(Paint.rect(9, 13, 11, 14), CREAM);
    }

    /** Small and low in one's own hand, or it would stand before the picture it is for. */
    private static final String HELD = "\"firstperson_righthand\":{\"rotation\":[0,-90,25],\"translation\":[2.5,1.2,1.13],\"scale\":[0.36,0.36,0.36]},"
            + "\"firstperson_lefthand\":{\"rotation\":[0,90,-25],\"translation\":[2.5,1.2,1.13],\"scale\":[0.36,0.36,0.36]}";

    // ---- the files -----------------------------------------------------------------------------------------------------

    private static String texture(String name) {
        return NS + ":block/" + DIR + "/" + name;
    }

    static String texturePath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    private static String modelId(String name) {
        return NS + ":item/" + DIR + "/" + name;
    }

    static String modelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String num(double d) {
        return String.format(Locale.ROOT, "%.4f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    /** One picture on a button: whose, where (pixels of the screen from the button's corner), how near, and which tint. */
    private record Layer(String picture, double x, double y, double w, double h, double z, int tint, boolean flip) {
        Layer(String picture, double x, double y, double w, double h, double z, int tint) {
            this(picture, x, y, w, h, z, tint, false);
        }
    }

    private static final class Files {
        final List<PackFile> out = new ArrayList<>();
        private final Map<String, Pic> pics = new LinkedHashMap<>();

        /** Pictures are padded to whole sixteens, or the game could make no smaller ones of anything beside them. */
        void picture(String name, Pic p) {
            pics.put(name, p);
            int w = (p.w + 15) / 16 * 16;
            int h = (p.h + 15) / 16 * 16;
            int[] px = new int[w * h];
            for (int y = 0; y < p.h; y++) {
                System.arraycopy(p.px, y * p.w, px, y * w, p.w);
            }
            out.add(new PackFile(texturePath(name), DressArt.png(px, w, h), null, What.PATH));
        }

        /** A flat thing over {@code cols} by {@code rows} slots, drawn from the first of them. */
        String model(String name, int cols, int rows, Layer... layers) {
            double w = cols * 18 - 1;
            double h = rows * 18 - 1;
            Map<String, String> keys = new LinkedHashMap<>();
            StringBuilder boxes = new StringBuilder();
            for (Layer l : layers) {
                String key = keys.computeIfAbsent(texture(l.picture), k -> "t" + keys.size());
                Pic p = pics.get(l.picture);
                double u = 16.0 * p.w / ((p.w + 15) / 16 * 16);
                double v = 16.0 * p.h / ((p.h + 15) / 16 * 16);
                boxes.append(boxes.isEmpty() ? "" : ",").append("{\"from\":[").append(num(l.x / w * 16)).append(',').append(num(16 - (l.y + l.h) / h * 16)).append(',')
                        .append(num(8 + l.z)).append("],\"to\":[").append(num((l.x + l.w) / w * 16)).append(',').append(num(16 - l.y / h * 16)).append(',')
                        .append(num(8 + l.z)).append("],\"faces\":{\"south\":{\"uv\":[").append(l.flip ? num(u) + ",0,0," + num(v) : "0,0," + num(u) + "," + num(v))
                        .append("],\"texture\":\"#").append(key).append('"').append(l.tint < 0 ? "" : ",\"tintindex\":" + l.tint).append("}}}");
            }
            StringBuilder t = new StringBuilder("\"particle\":\"" + keys.keySet().iterator().next() + "\"");
            keys.forEach((pic, key) -> t.append(",\"").append(key).append("\":\"").append(pic).append('"'));
            out.add(new PackFile(modelPath(name), utf8("{\"textures\":{" + t + "},\"gui_light\":\"front\",\"elements\":[" + boxes + "],\"display\":{\"gui\":{\"scale\":["
                    + num(w / 16) + "," + num(h / 16) + ",1],\"translation\":[" + num((cols - 1) * 9) + "," + num(-(rows - 1) * 9) + ",0]}}}\n"), null, What.PATH));
            return name;
        }

        void item(String name, boolean big, String model) {
            out.add(new PackFile(ClubModels.itemPath(name), utf8("{" + (big ? "\"oversized_in_gui\":true," : "") + "\"model\":" + model + "}\n"), name, What.NAME));
        }
    }

    /** One model, its tints out of the item's colours with these numbers. */
    private static String one(String model, int... colours) {
        StringBuilder t = new StringBuilder();
        for (int c : colours) {
            t.append(t.isEmpty() ? "" : ",").append("{\"type\":\"minecraft:custom_model_data\",\"index\":").append(c).append(",\"default\":16777215}");
        }
        return "{\"type\":\"minecraft:model\",\"model\":\"" + modelId(model) + "\"" + (t.isEmpty() ? "" : ",\"tints\":[" + t + "]") + "}";
    }

    private static String all(List<String> models) {
        return "{\"type\":\"minecraft:composite\",\"models\":[" + String.join(",", models) + "]}";
    }

    /** One of the item's words picks which of these; any other word is nothing. */
    private static String pick(int word, Map<String, String> cases) {
        StringBuilder b = new StringBuilder("{\"type\":\"minecraft:select\",\"property\":\"minecraft:custom_model_data\",\"index\":").append(word)
                .append(",\"fallback\":{\"type\":\"minecraft:empty\"},\"cases\":[");
        boolean first = true;
        for (Map.Entry<String, String> c : cases.entrySet()) {
            b.append(first ? "" : ",").append("{\"when\":\"").append(c.getKey()).append("\",\"model\":").append(c.getValue()).append('}');
            first = false;
        }
        return b.append("]}").toString();
    }

    private static volatile List<PackFile> files;

    private static List<PackFile> all() {
        List<PackFile> a = files;
        if (a != null) {
            return a;
        }
        Files f = new Files();
        f.picture("plain", new Pic(16, 16).fill(Paint.rect(0, 0, 16, 16), 0xFFFFFF));
        f.picture(REMOTE, inHand());
        f.out.add(new PackFile(modelPath(REMOTE), utf8("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + texture(REMOTE)
                + "\"},\"display\":{" + HELD + "}}\n"), null, What.PATH));
        f.item(REMOTE, false, one(REMOTE));
        f.out.add(new PackFile(modelPath(NONE), utf8("{\"textures\":{\"particle\":\"" + texture("plain") + "\"},\"elements\":[]}\n"), null, What.PATH));
        f.item(NONE, false, one(NONE));
        FIXED.forEach((name, p) -> {
            f.picture(name, p);
            int cols = (p.w / 4 + 1) / 18;
            int rows = (p.h / 4 + 1) / 18;
            f.item(fixed(name), cols + rows > 2, one(f.model(name, cols, rows, new Layer(name, 0, 0, p.w / 4.0, p.h / 4.0, 0, -1))));
        });
        for (String code : TEAMS.keySet()) {
            f.picture("name_" + code.toLowerCase(Locale.ROOT), word(TEAMS.get(code)));
        }
        for (char c : "0123456789:".toCharArray()) {
            f.picture("digit_" + (c == ':' ? "colon" : c), word(String.valueOf(c)));
        }
        game(f);
        helmets(f);
        plays(f);
        a = Collections.unmodifiableList(f.out);
        files = a;
        return a;
    }

    /** "12:34" out of four words: every digit in its place, whatever the others are. */
    private static List<String> time(Files f, String name, int word, double x, double y, double size, double z, int... colour) {
        List<String> out = new ArrayList<>();
        double[] at = {0, 5, 12, 17};
        int tint = colour.length == 0 ? -1 : 0;
        for (int i = 0; i < 4; i++) {
            Map<String, String> digits = new LinkedHashMap<>();
            for (int d = 0; d < 10; d++) {
                digits.put(String.valueOf(d), one(f.model(name + i + "_" + d, 3, 1, new Layer("digit_" + d, x + at[i] * size, y, 4 * size, 7 * size, z, tint)), colour));
            }
            if (i == 1) { // where there is an hour there is a colon
                f.model(name + "_colon", 3, 1, new Layer("digit_colon", x + 10 * size, y, size, 7 * size, z, tint));
                digits.replaceAll((d, m) -> all(List.of(m, one(name + "_colon", colour))));
            }
            out.add(pick(word + i, digits));
        }
        return out;
    }

    private static void game(Files f) {
        Shape all = Paint.round(0, 0, 212, 68, 8);
        f.picture("half_up", new Pic(212, 34).fill(all, 0xFFFFFF));
        f.picture("half_down", new Pic(212, 34).fill(all.at(0, -34), 0xFFFFFF));
        f.picture("edge_up", new Pic(212, 3).fill(all, 0xFFFFFF));
        f.picture("edge_down", new Pic(212, 4).fill(all.at(0, -64), 0xFFFFFF));
        f.picture("frame", new Pic(212, 68).frame(5));
        List<String> out = new ArrayList<>();
        out.add(one(f.model("game_ground", 3, 1, new Layer("half_up", 0, 0, 53, 8.5, 0, 0), new Layer("half_down", 0, 8.5, 53, 8.5, 0, 1),
                new Layer("edge_up", 0, 0, 53, 0.75, 0.1, 2), new Layer("edge_down", 0, 16, 53, 1, 0.1, 3)), 0, 1, 2, 3));
        for (int i = 0; i < 2; i++) {
            Map<String, String> names = new LinkedHashMap<>();
            for (String code : TEAMS.keySet()) {
                String pic = "name_" + code.toLowerCase(Locale.ROOT);
                names.put(code, one(f.model("game_" + pic + (i == 0 ? "_up" : "_down"), 3, 1,
                        new Layer(pic, 2.5, i == 0 ? 2 : 9.5, wide(TEAMS.get(code)) * 0.75, 5.25, 0.2, 0)), 4 + i));
            }
            out.add(pick(i, names));
        }
        Map<String, String> ends = new LinkedHashMap<>();
        for (End e : End.values()) {
            f.picture("end_" + e.word(), end(e));
            ends.put(e.word(), one(f.model("game_end_" + e.word(), 3, 1, new Layer("end_" + e.word(), 42, 0, 11, 17, 0.2, -1))));
        }
        out.add(pick(2, ends));
        Map<String, String> days = new LinkedHashMap<>();
        for (String d : DAYS) {
            f.picture("day_" + d.toLowerCase(Locale.ROOT), word(d));
            days.put(d, one(f.model("game_day_" + d.toLowerCase(Locale.ROOT), 3, 1,
                    new Layer("day_" + d.toLowerCase(Locale.ROOT), 42 + (11 - wide(d) * 0.5) / 2, 10.5, wide(d) * 0.5, 3.5, 0.3, -1))));
        }
        out.add(pick(3, days));
        out.addAll(time(f, "game_time", 4, 42.25, 10.5, 0.5, 0.3));
        out.add(pick(8, Map.of(FRAMED, one(f.model("game_frame", 3, 1, new Layer("frame", 0, 0, 53, 17, 0.4, -1))))));
        f.item(GAME, true, all(out));
    }

    private static void helmets(Files f) {
        Pic[] parts = helmetParts();
        String[] names = {"helmet_rim", "helmet_shell", "helmet_stripe", "helmet_bars"};
        for (int i = 0; i < names.length; i++) {
            f.picture(names[i], parts[i]);
        }
        for (boolean left : new boolean[]{false, true}) {
            Shape all = left ? Paint.rect(0, 0, 216, 140) : Paint.round(0, 0, 400, 300, 12);
            String tail = left ? "_left" : "";
            // the corners: the upper left one and the lower left one are round on the first card only
            Shape card = left ? all : all.and(Paint.round(0, -300, 400, 140, 12));
            f.picture("card" + tail, new Pic(216, 140).fill(card, 0xFFFFFF));
            f.picture("card_up" + tail, new Pic(216, 3).fill(card, 0xFFFFFF));
            f.picture("card_down" + tail, new Pic(216, 4).fill(card.at(0, -136), 0xFFFFFF));
            List<String> out = new ArrayList<>();
            out.add(one(f.model("helmet_ground" + tail, 3, 2, new Layer("card" + tail, 0, 0, 54, 35, 0, 0), new Layer("card_up" + tail, 0, 0, 54, 0.75, 0.1, 1),
                    new Layer("card_down" + tail, 0, 34, 54, 1, 0.1, 2)), 0, 1, 2));
            double w = 28 * 0.75;
            double x = 27 - w / 2;
            out.add(one(f.model("helmet_all" + tail, 3, 2, new Layer(names[0], x, 3, w, 18, 0.2, -1, left), new Layer(names[1], x, 3, w, 18, 0.3, 0, left),
                    new Layer(names[2], x, 3, w, 18, 0.4, 1, left), new Layer(names[3], x, 3, w, 18, 0.5, -1, left)), 4, 5));
            Map<String, String> words = new LinkedHashMap<>();
            for (String code : TEAMS.keySet()) {
                String pic = "name_" + code.toLowerCase(Locale.ROOT);
                double size = wide(TEAMS.get(code)) > 48 ? 0.75 : 1;
                double wide = wide(TEAMS.get(code)) * size;
                words.put(code, one(f.model("helmet_" + pic + tail, 3, 2, new Layer(pic, Math.round(27 - wide / 2), 24, wide, 7 * size, 0.2, 0)), 3));
            }
            out.add(pick(0, words));
            f.item(left ? HELMET_LEFT : HELMET, true, all(out));
        }
    }

    private static void plays(Files f) {
        List<String> out = new ArrayList<>();
        out.add(one(f.model("play_ground", 3, 1, new Layer("half_up", 0, 0, 53, 8.5, 0, 0), new Layer("half_down", 0, 8.5, 53, 8.5, 0, 0),
                new Layer("edge_up", 0, 0, 53, 0.75, 0.1, 1), new Layer("edge_down", 0, 16, 53, 1, 0.1, 2)), 0, 1, 2));
        Map<String, String> kinds = new LinkedHashMap<>();
        for (Big b : Big.values()) {
            f.picture("kind_" + b.word(), kind(b));
            f.picture("word_" + b.word(), word(b.label));
            kinds.put(b.word(), all(List.of(one(f.model("play_kind_" + b.word(), 3, 1, new Layer("kind_" + b.word(), 0, 0, 16, 17, 0.2, -1))),
                    one(f.model("play_word_" + b.word(), 3, 1, new Layer("word_" + b.word(), 17.25, 2.25, wide(b.label) * 0.75, 5.25, 0.2, 0)), 3))));
        }
        out.add(pick(0, kinds));
        Map<String, String> quarters = new LinkedHashMap<>();
        for (String q : List.of("Q1", "Q2", "Q3", "Q4", "OT")) {
            String name = q.toLowerCase(Locale.ROOT);
            f.picture("quarter_" + name, word(q));
            quarters.put(q, one(f.model("play_quarter_" + name, 3, 1, new Layer("quarter_" + name, 17.25, 9.5, wide(q) * 0.75, 5.25, 0.2, 0)), 3));
        }
        out.add(pick(1, quarters));
        out.addAll(time(f, "play_time", 2, 27, 9.5, 0.75, 0.2, 3));
        f.item(PLAY, true, all(out));
    }

    /** Every model name here. */
    public static List<String> names() {
        return all().stream().filter(f -> f.what() == What.NAME).map(PackFile::name).toList();
    }

    /** The files a drop-in source replaces by having one at the same path (a zip may have one extra folder in front). */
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
            if (at >= 0 && (at == 0 || p.charAt(at - 1) == '/') && mine.contains(p.substring(at))) {
                out.add(p.substring(at));
            }
        }
        return out;
    }

    /** The files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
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
