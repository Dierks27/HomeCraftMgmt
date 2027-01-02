package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballFigures.Files;
import com.dierks.homecraft.pack.FootballMan.Box;
import com.dierks.homecraft.pack.FootballMan.Turn;
import com.dierks.homecraft.pack.FootballMesh.Sheet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What stands and lies round the men: goals, the two lines and their orange stakes, the ring under who has the ball, the tail of a
 * ball in the air, the hosts' big flag, the benches, the little people who watch the small field, and its table. All but the
 * bench and the table are made by the yard ({@link FootballFigures#YARDS}) and look along the field toward the visitors' goal
 * line, their middle on the middle of the model's foot.
 */
final class FootballYard {

    private static final double Y = FootballFigures.YARD;
    private static final int GOLD = 0xFFD23C;

    private FootballYard() {
    }

    static void files(Files f, Sheet sheet, Sheet wood) {
        goal(f, sheet);
        lines(f, sheet);
        flag(f, sheet);
        benches(f, sheet);
        fans(f);
        table(f, wood);
    }

    /** A block by the yard: along the field, up, across. */
    private static FootballMesh box(FootballMesh m, double x0, double y0, double z0, double x1, double y1, double z1, double dots, int rgb, int tint) {
        return m.solid(Turn.NONE, new double[]{z0 * Y, y0 * Y, x0 * Y}, new double[]{z1 * Y, y1 * Y, x1 * Y}, dots, FootballMesh.flat(rgb), tint, "ewudns");
    }

    /** One goal, its post behind the end line, bent forward to the bar; what is round the post's foot is in the hosts' colour. */
    private static void goal(Files f, Sheet sheet) {
        double g = 0.2;
        FootballMesh m = new FootballMesh(sheet, false);
        box(m, 1.3, 0, -0.5, 2.3, 2, 0.5, 2, 0xFCFCFC, 0);
        box(m, 1.6, 2, -g, 2, 2.9, g, 2, GOLD, -1);
        box(m, -g, 2.9, -g, 2, 3.3, g, 2, GOLD, -1);
        box(m, -g, 3.3, -3.3, g, 3.7, 3.3, 1, GOLD, -1);
        for (int side = -1; side <= 1; side += 2) {
            box(m, -g, 3.7, side * 3.1 - g, g, 13, side * 3.1 + g, 1, GOLD, -1);
            box(m, -0.06, 12.1, side * 3.1 - 0.25, 0.06, 12.7, side * 3.1 + 1.4, 1, 0xFF8A1E, -1); // a ribbon that tells the wind
        }
        f.item(FootballFigures.GOAL, FootballMesh.one(f.model("goal", m), 0));
    }

    private static void lines(Files f, Sheet sheet) {
        FootballMesh m = new FootballMesh(sheet, false);
        m.solid(Turn.NONE, new double[]{-26.65 * Y, 0, -0.19 * Y}, new double[]{26.65 * Y, 0, 0.19 * Y}, 0.5, (x, y, w, h) -> 0xFFFFFFFF, 0, "u");
        f.item(FootballFigures.LINE, FootballMesh.one(f.model("line", m), 0));
        m = new FootballMesh(sheet, false);
        for (int side = -1; side <= 1; side += 2) {
            box(m, -0.18, 0, side * 27.5 - 0.18, 0.18, 2.6, side * 27.5 + 0.18, 2, 0xFF8A1E, -1);
            box(m, -0.5, 2.1, side * 27.5 - 0.24, 0.5, 3, side * 27.5 + 0.24, 2, 0xFF8A1E, -1);
        }
        f.item(FootballFigures.STAKES, FootballMesh.one(f.model("stakes", m)));
        int n = 32;
        int[] ring = new int[n * n];
        int[] tail = new int[n * n];
        for (int i = 0; i < ring.length; i++) {
            double far = Math.hypot(i % n - 15.5, i / n - 15.5) / 15.5;
            ring[i] = far < 1 && far > 0.7 ? 0xFFFFFFFF : 0x00FFFFFF;
            tail[i] = far < 0.6 ? 0xB0FFFFFF : far < 1 ? 0x58FFFFFF : 0x00FFFFFF;
        }
        f.picture("ring", ring, n, n);
        f.picture("tail", tail, n, n);
        double[] whole = {0, 0, 16, 16};
        m = new FootballMesh(null, false);
        m.element(Turn.NONE, new double[]{-16, 0, -16}, new double[]{16, 0, 16}, "up", whole, FootballFigures.texture("ring"), 0);
        f.item(FootballFigures.RING, FootballMesh.one(f.model("ring", m), 0));
        m = new FootballMesh(null, false); // a little cloud, the same from all sides
        for (String side : new String[]{"north", "south", "east", "west", "up", "down"}) {
            int axis = side.equals("east") || side.equals("west") ? 0 : side.equals("up") || side.equals("down") ? 1 : 2;
            double[] from = {-16, 0, -16};
            double[] to = {16, 32, 16};
            from[axis] = to[axis] = switch (side) {
                case "east", "north" -> 16;
                case "west", "south" -> -16;
                case "up" -> 32;
                default -> 0;
            };
            m.element(Turn.NONE, from, to, side, new double[]{6, 6, 10, 10}, FootballFigures.texture("tail"), 0);
        }
        f.item(FootballFigures.TAIL, FootballMesh.one(f.model("tail", m), 0));
    }

    /** The hosts' flag on its pole, which he carries before him: it flies back over his head, in waves. */
    private static void flag(Files f, Sheet sheet) {
        Map<String, String> waves = new LinkedHashMap<>();
        int parts = 8;
        double one = 1.1;
        for (int n = 0; n < FootballFigures.WAVES; n++) {
            FootballMesh m = new FootballMesh(sheet, false);
            box(m, 0.75, 0.9, -0.1, 0.95, 9.4, 0.1, 1, 0xE8E2D0, -1);
            box(m, 0.65, 9.4, -0.2, 1.05, 9.8, 0.2, 2, GOLD, -1);
            double x = 0.75;
            double z = 0;
            for (int i = 0; i < parts; i++) {
                double angle = 34 * Math.min(1, (i + 1) / 3.0) * Math.sin(2 * Math.PI * (i / 5.0 - n / (double) FootballFigures.WAVES));
                Turn t = Turn.NONE.at(z * Y, 0, x * Y).spin(angle);
                double[][] bands = {{4.2, 5.4, 1}, {5.4, 7.8, 0}, {7.8, 9, 1}};
                for (double[] b : bands) {
                    for (String s : new String[]{"e", "w"}) {
                        m.solid(t, new double[]{0, b[0] * Y, -one * Y}, new double[]{0, b[1] * Y, 0}, 1, (px, py, w, h) -> angle * (s.equals("e") ? 1 : -1) > 4 ? 0xFFDADADA : 0xFFFCFCFC, (int) b[2], s);
                    }
                }
                x -= one * Math.cos(Math.toRadians(angle));
                z -= one * Math.sin(Math.toRadians(angle));
            }
            waves.put(String.valueOf(n), FootballMesh.one(f.model("flag_" + n, m), 0, 1));
        }
        f.item(FootballFigures.FLAG, FootballMesh.pick(0, waves, waves.get("0")));
    }

    /** From one place on the bench to the next: a little over two yards, when its men are as big as those on the field. */
    static final double PLACE = 23;
    private static final int[] PLACES = {0, 2, 1, -1, 0, 1, -1, 2, 0, 1};

    /** A team's bench with eight men and two tables with drinks, in the men's measure; the word says how they jump: 0, 1, 2. They look ahead. */
    private static void benches(Files f, Sheet sheet) {
        String[][] men = new String[FootballMan.SITTERS][3];
        for (int who = 0; who < men.length; who++) {
            for (int jump = 0; jump < 3; jump++) {
                List<Box> boxes = FootballMan.sitter(who, jump);
                men[who][jump] = FootballMesh.one(f.model("sitter_" + who + "_" + jump, new FootballMesh(sheet, false).add(boxes)), 0, 1, 2, 3, 4);
            }
        }
        String bench = FootballMesh.one(f.model("bench", new FootballMesh(sheet, false).solid(-PLACE / 2, 4.6, -7.5, PLACE / 2, 6, -1.5, 1, 0xC8CCD2)
                .solid(-8, 0, -5.5, -6.5, 4.6, -3.5, 1, 0x7C828A).solid(6.5, 0, -5.5, 8, 4.6, -3.5, 1, 0x7C828A)));
        FootballMesh m = new FootballMesh(sheet, false).solid(-9, 7, -7, 9, 8, 1, 1, 0xDADDE2);
        for (int side = -1; side <= 1; side += 2) {
            m.solid(side * 7.5 - 0.7, 0, -6, side * 7.5 + 0.7, 7, 0, 1, 0x7C828A);
            m.solid(side * 4.5 - 3, 8, -6, side * 4.5 + 3, 15, 0, 1, 0xF07A1E).solid(side * 4.5 - 3.3, 15, -6.3, side * 4.5 + 3.3, 16.2, 0.3, 1, 0xF4F4F4);
        }
        String drinks = FootballMesh.one(f.model("drinks", m));
        Map<String, String> jumps = new LinkedHashMap<>();
        for (int jump = 0; jump < 3; jump++) {
            List<String> all = new ArrayList<>();
            for (int i = 0; i < PLACES.length; i++) {
                int who = PLACES[i];
                Turn at = Turn.NONE.at((i - (PLACES.length - 1) / 2.0) * PLACE, 0, 0);
                if (who < 0) {
                    all.add(FootballMesh.at(at, drinks));
                } else {
                    all.add(FootballMesh.at(at, bench));
                    all.add(FootballMesh.at(at, men[who][jump == 0 ? 0 : 1 + (jump + i) % 2]));
                }
            }
            jumps.put(String.valueOf(jump), FootballMesh.all(all));
        }
        f.item(FootballFigures.BENCH, FootballMesh.pick(0, jumps, jumps.get("0")));
    }

    // ---- the little people -------------------------------------------------------------------------------------------

    private static final int ROWS = 3;
    private static final int SEATS = 12;
    private static final int SEAT = 8;
    private static final int HEIGHT = 16;

    /**
     * Twenty yards of people in three rows, upright cards, looking ahead. Words: what they do (0 sitting, 1 and 2 on their feet) and which twenty
     * yards; colours: the hosts' and the visitors'.
     */
    private static void fans(Files f) {
        int w = 96;
        int h = 48;
        double wide = FootballFigures.FANS_LONG * Y;
        double tall = 3.2 * Y;
        int kinds = 3;
        Map<String, String> does = new LinkedHashMap<>();
        for (int up = 0; up < 3; up++) {
            Map<String, String> which = new LinkedHashMap<>();
            for (int kind = 0; kind < kinds; kind++) {
                int[][] px = new int[3][w * h];
                java.util.Random r = new java.util.Random(77 + kind);
                for (int row = 0; row < ROWS; row++) {
                    for (int seat = 0; seat < SEATS; seat++) {
                        person(px, w, seat * SEAT, row * HEIGHT, r, up, seat + row);
                    }
                }
                String name = "fans_" + up + "_" + kind;
                FootballMesh m = new FootballMesh(null, false);
                for (int layer = 0; layer < 3; layer++) {
                    String pic = name + new String[]{"", "_home", "_away"}[layer];
                    f.picture(pic, px[layer], w, h);
                    for (int row = 0; row < ROWS; row++) {
                        double foot = (0.2 + row * 1.15) * Y;
                        double deep = -row * 1.1 * Y + layer * 0.02;
                        double v = row * 16.0 / ROWS;
                        m.element(Turn.NONE, new double[]{-wide / 2, foot, deep}, new double[]{wide / 2, foot + tall, deep}, "north",
                                new double[]{0, v, 16, v + 16.0 / ROWS}, FootballFigures.texture(pic), layer - 1);
                    }
                }
                which.put(String.valueOf(kind), FootballMesh.one(f.model(name, m), 0, 1));
            }
            does.put(String.valueOf(up), FootballMesh.pick(1, which, which.get("0")));
        }
        f.item(FootballFigures.FANS, FootballMesh.pick(0, does, does.get("0")));
    }

    private static final int[] SKINS = {0xE6B48C, 0xC48A60, 0x8E5A3C, 0xF0C8A4, 0x6E4630};
    private static final int[] HAIRS = {0x2E2018, 0x5B3A22, 0xC89B52, 0x8A8A8A, 0x1A1A1C};
    private static final int[] SHIRTS = {0xE8E8E8, 0x3A4250, 0x7D8896, 0xC4A25A, 0x5577AA};

    /** One of them, eight dots wide: a shirt that may be in a team's colour, a face, hair or a cap. */
    private static void person(int[][] px, int w, int x0, int y0, java.util.Random r, int up, int beat) {
        int who = r.nextInt(100);
        int layer = who < 52 ? 1 : who < 68 ? 2 : 0;
        int shirt = layer > 0 ? 0xFAFAFA : SHIRTS[r.nextInt(SHIRTS.length)];
        int skin = SKINS[r.nextInt(SKINS.length)];
        int hair = HAIRS[r.nextInt(HAIRS.length)];
        boolean cap = r.nextInt(4) == 0;
        boolean away = r.nextInt(13) == 0; // an empty place here and there
        if (away) {
            return;
        }
        int lift = up == 0 ? 0 : (beat + up) % 2 == 0 ? 2 : 1;
        int y = y0 + HEIGHT - 1 - lift;
        for (int j = 0; j < 7 + lift; j++) {
            for (int i = 1; i < 7; i++) {
                px[layer][(y + lift - j) * w + x0 + i] = FootballMan.shade(shirt, i == 1 || i == 6 ? 0.78 : 1);
            }
        }
        for (int j = 0; j < 4; j++) {
            for (int i = 2; i < 6; i++) {
                boolean top = j == 3 || j == 2 && (i == 2 || i == 5) && !cap;
                int l = top && cap ? layer : 0;
                px[l][(y - 7 - j) * w + x0 + i] = top ? FootballMan.shade(cap ? shirt : hair, 1) : j == 1 && (i == 3 || i == 4) ? 0xFF2A211C : 0xFF000000 | skin;
            }
        }
        if (up > 0) { // arms up
            for (int j = 4; j < 11; j++) {
                for (int i : new int[]{0, 7}) {
                    px[j < 8 ? layer : 0][(y - j) * w + x0 + i] = j < 8 ? FootballMan.shade(shirt, 0.9) : 0xFF000000 | skin;
                }
            }
        }
    }

    // ---- the table ---------------------------------------------------------------------------------------------------

    /** Units to a block of the table at {@link FootballFigures#TABLE_SIZE}. */
    private static final double B = 8;
    private static final int WOOD = 0x4A2F1C;
    private static final int BRASS = 0xD9A441;

    /** Dark planks with their grain along the longer side. */
    private static int plank(int x, int y, int w, int h) {
        boolean along = w >= h;
        int a = along ? x : y;
        int b = along ? y : x;
        int of = Math.min(w, h);
        int board = b / 4;
        boolean seam = of > 3 && (b % 4 == 0 && b > 0) || (a + board * 11) % 32 == 0 && Math.max(w, h) > 20;
        int grain = Math.floorMod((a / 3 * 31 ^ b * 57 ^ board * 13) * 7919 >> 3, 7);
        boolean edge = b == 0 || b == of - 1;
        return FootballMan.shade(WOOD, (seam ? 0.66 : 0.9 + grain * 0.035) * (edge ? 1.12 : 1));
    }

    /**
     * The little field's frame: a rim of dark wood with brass corners round nine blocks by four, its upper edge a hair over the grass,
     * and on the far side a ledge for the benches and the people. At scale {@link FootballFigures#TABLE_SIZE} it is as big as it is; the
     * middle of its foot is the middle of the field, on the grass's height. Looks the way the men's {@code x} grows.
     */
    private static void table(Files f, Sheet sheet) {
        FootballMesh m = new FootballMesh(sheet, false);
        double x = 4.5;
        double z = 2;
        double far = FAR;
        double top = 0.035;
        double low = -0.16;
        double w = 0.09;
        FootballMesh.Brush wood = FootballYard::plank;
        slab(m, -x - w, low, z, x + w, top, z + w, wood); // toward us
        slab(m, -x - w, low, -far - w, x + w, top, -far, wood);
        slab(m, -x - w, low, -far, -x, top, z, wood);
        slab(m, x, low, -far, x + w, top, z, wood);
        slab(m, -x, low, -far, x, 0.004, -z, wood); // the ledge
        slab(m, -x, 0.004, -far, x, 0.5, -far + 0.03, wood); // and behind the people a wall
        for (int i = 0; i < 4; i++) {
            double cx = (i % 2 == 0 ? -1 : 1) * (x + w / 2);
            double cz = i < 2 ? z + w / 2 : -far - w / 2;
            double e = w / 2 + 0.018;
            m.solid((cz - e) * B, (low - 0.01) * B, (cx - e) * B, (cz + e) * B, (top + 0.012) * B, (cx + e) * B, 2, BRASS);
        }
        // the scoreboard's two posts and its back, high enough to look under it from behind
        for (int side = -1; side <= 1; side += 2) {
            slab(m, side * 1.35 - 0.04, 0.004, -far - w, side * 1.35 + 0.04, FootballFigures.BOARD_UP + 0.3, -far - w + 0.05, wood);
        }
        slab(m, -1.72, FootballFigures.BOARD_UP - 0.42, -far - w - 0.02, 1.72, FootballFigures.BOARD_UP + 0.4, -far - w, wood);
        String table = FootballMesh.one(f.model("table", m));
        // and for a room that has no table there: all of it, down to the floor
        m = new FootballMesh(sheet, false);
        m.solid(Turn.NONE, new double[]{-z * B, -0.5 * B, -x * B}, new double[]{z * B, -0.02 * B, x * B}, 2, wood, -1, "ewns");
        f.item(FootballFigures.TABLE, FootballMesh.pick(0, Map.of("whole", FootballMesh.all(List.of(table, FootballMesh.one(f.model("table_legs", m))))), table));
    }

    /** How far behind the field's middle the ledge ends, blocks. */
    static final double FAR = 2.45;

    private static void slab(FootballMesh m, double x0, double y0, double z0, double x1, double y1, double z1, FootballMesh.Brush brush) {
        m.solid(Turn.NONE, new double[]{z0 * B, y0 * B, x0 * B}, new double[]{z1 * B, y1 * B, x1 * B}, 2, brush, -1, "ewuns"); // nobody sees it from below
    }
}
