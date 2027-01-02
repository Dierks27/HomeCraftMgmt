package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballFigures.Figure;
import com.dierks.homecraft.pack.FootballFigures.Files;
import com.dierks.homecraft.pack.FootballMan.Turn;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A football field's grass and what is painted on it, as flat models: ten yards at a time, or all of it at once for the little
 * field. The colours are the item's. Everything is made by the yard ({@link FootballFigures#YARDS} of them are a block at scale
 * 1): a piece looks along the field toward the visitors' goal line, its middle on the middle of its model's foot.
 */
public final class FootballPaint {

    /** The whole field: words none; grass, lighter grass, the grass beside it, lines, end zones. */
    public static final String FIELD = "football_field";
    /** Ten yards of paint, and the same with its grass: the word says which; lines, then grass and lighter grass. */
    private static final String PAINT = "football_paint";
    private static final String TURF = "football_turf";

    /** Pixels to a yard, and how many yards the pieces are across: from outside one side line to outside the other. */
    private static final int DOTS = 8;
    private static final int ACROSS = 54;
    /** What is painted lies so much over the grass, units. */
    private static final double OVER = 0.05;

    private static final String[] GLYPHS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001", "111100111001111"};

    private FootballPaint() {
    }

    /**
     * Ten yards of lines, marks and numbers, from that ten yard line on toward 100; -1 and 10 are the end zones' edges.
     *
     * @param grass with grass under it, or the paint alone
     */
    public static ItemStack paint(int ten, boolean grass) {
        return FootballFigures.stack(piece(ten, grass, 0xE9EFE6, 0x427F37, 0x49883D));
    }

    /** The same in other light. */
    public static Figure piece(int ten, boolean grass, int line, int green, int lighter) {
        return new Figure(grass ? TURF : PAINT, List.of(String.valueOf(ten)), grass ? List.of(line, green, lighter) : List.of(line));
    }

    public static Figure field(int green, int lighter, int beside, int line, int zone) {
        return new Figure(FIELD, List.of(), List.of(green, lighter, beside, line, zone));
    }

    /** Across the field from the far side line to the near one: a picture's columns; its rows go back along the field. */
    private static final int W = ACROSS * DOTS;
    private static final int H = 10 * DOTS;

    static void files(Files f) {
        int[] grass = new int[W * H];
        for (int i = 0; i < grass.length; i++) {
            int x = i % W;
            int y = i / W;
            int a = Math.floorMod((x * 73 ^ y * 151) * 2654435 >> 7, 100);
            int tuft = Math.floorMod((x / 2 * 37 ^ y / 3 * 91) * 9176 >> 5, 100);
            int v = a < 12 ? 0xE2 : a > 92 ? 0xFF : tuft < 18 ? 0xEC : 0xF6;
            grass[i] = 0xFF000000 | v << 16 | v << 8 | v;
        }
        f.picture("grass", grass, W, H);
        FootballMesh m = new FootballMesh(null, false);
        flat(m, "grass", 0, 5, -27, 27, 0, new double[]{0, 8, 16, 16}, 0);
        flat(m, "grass", 5, 10, -27, 27, 0, new double[]{0, 0, 16, 8}, 1);
        String turf = f.model("turf", m);
        Map<String, String> paints = new LinkedHashMap<>();
        Map<String, String> turfs = new LinkedHashMap<>();
        List<String> all = new ArrayList<>();
        for (int ten = -1; ten <= 10; ten++) {
            String name = "paint_" + (ten < 0 ? "home" : ten == 10 ? "away" : ten);
            f.picture(name, dots(ten), W, H);
            m = new FootballMesh(null, false);
            flat(m, name, 0, 10, -27, 27, OVER, new double[]{0, 0, 16, 16}, 0);
            String model = f.model(name, m);
            paints.put(String.valueOf(ten), FootballMesh.one(model, 0));
            turfs.put(String.valueOf(ten), FootballMesh.all(List.of(FootballMesh.one(model, 0), FootballMesh.one(turf, 1, 2))));
            Turn at = at(ten * 10);
            boolean zone = ten < 0 || ten == 10;
            all.add(FootballMesh.at(at, zone ? FootballMesh.one(turf, 4, 4) : FootballMesh.one(turf, 0, 1)));
            all.add(FootballMesh.at(at, FootballMesh.one(model, 3)));
        }
        f.item(PAINT, FootballMesh.pick(0, paints, FootballMesh.NOTHING));
        f.item(TURF, FootballMesh.pick(0, turfs, FootballMesh.NOTHING));
        // the grass beside it: along the side lines and behind the end lines
        m = new FootballMesh(null, false);
        flat(m, "grass", 0, 10, 27, 28, 0, new double[]{1, 0, 1 + 16.0 / ACROSS, 16}, 0);
        flat(m, "grass", 0, 10, -28, -27, 0, new double[]{5, 0, 5 + 16.0 / ACROSS, 16}, 0);
        String sides = f.model("beside", m);
        for (int ten = -1; ten <= 10; ten++) {
            all.add(FootballMesh.at(at(ten * 10), FootballMesh.one(sides, 2)));
        }
        m = new FootballMesh(null, false);
        flat(m, "grass", 0, 2.5, -28, 28, 0, new double[]{0, 4, 16, 8}, 0);
        String ends = f.model("behind", m);
        all.add(FootballMesh.at(at(110), FootballMesh.one(ends, 2)));
        all.add(FootballMesh.at(at(-12.5), FootballMesh.one(ends, 2)));
        f.item(FIELD, FootballMesh.all(all));
    }

    /** From the middle of the field to that yard line. */
    private static Turn at(double line) {
        return Turn.NONE.at(0, 0, (line - 50) * FootballFigures.YARD);
    }

    /** A flat piece, yards along the field and across it. */
    private static void flat(FootballMesh m, String picture, double x0, double x1, double z0, double z1, double up, double[] uv, int tint) {
        double y = FootballFigures.YARD;
        m.element(Turn.NONE, new double[]{z0 * y, up, x0 * y}, new double[]{z1 * y, up, x1 * y}, "up", uv, FootballFigures.texture(picture), tint);
    }

    /** What is painted on those ten yards, white on nothing. */
    private static int[] dots(int ten) {
        int[] px = new int[W * H];
        java.util.Arrays.fill(px, 0x00FFFFFF);
        for (int x = 0; x < H; x++) {
            boolean line = ten >= 0 && ten < 10 ? x < (ten == 0 ? 2 : 1) || x > H - (ten == 9 ? 3 : 2) || x == H / 2 - 1 || x == H / 2 : x < 2 || x > H - 3;
            for (int z = 0; z < W; z++) {
                if (line || z < 3 || z >= W - 3) {
                    set(px, x, z);
                }
            }
        }
        if (ten < 0 || ten > 9) {
            return px;
        }
        for (int yard = 1; yard < 10; yard++) { // the short marks, a yard from one to the next
            for (double at : new double[]{-26, -3.1, 3.1, 26}) {
                int z = (int) ((at + ACROSS / 2.0) * DOTS);
                for (int i = -3; i < 3; i++) {
                    set(px, yard * DOTS, z + i);
                }
            }
        }
        int here = Math.min(ten, 10 - ten);
        int there = Math.min(ten + 1, 9 - ten);
        if (here > 0) { // on the camera's side read from there, on the other from over there
            glyph(px, 0, 6, true);
            glyph(px, here, 6, false);
            arrow(px, ten, 24);
        }
        if (there > 0) {
            glyph(px, there, H - 21, true);
            glyph(px, 0, H - 21, false);
            arrow(px, ten + 1, H - 29);
        }
        return px;
    }

    private static final int SIZE = 5;
    private static final int ROW = (int) ((17.5 + ACROSS / 2.0) * DOTS);

    private static void glyph(int[] px, int digit, int x0, boolean near) {
        for (int i = 0; i < 3 * SIZE; i++) {
            for (int j = 0; j < 5 * SIZE; j++) {
                if (GLYPHS[digit].charAt(j / SIZE * 3 + i / SIZE) == '1') {
                    int x = near ? x0 + i : x0 + 3 * SIZE - 1 - i;
                    int z = ROW - 5 * SIZE / 2 + j;
                    set(px, x, near ? z : W - 1 - z);
                }
            }
        }
    }

    /** A little arrow beside the number, toward the nearer goal line; none at the fifty. */
    private static void arrow(int[] px, int line, int x0) {
        boolean back = line < 5;
        if (line == 5 || back != x0 > H / 2) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            for (int j = -(i / 2); j <= i / 2; j++) {
                int x = back ? x0 + i : x0 + 5 - i;
                set(px, x, ROW + j - 4);
                set(px, x, W - 1 - ROW - j + 4);
            }
        }
    }

    private static void set(int[] px, int x, int z) {
        px[(H - 1 - x) * W + z] = 0xFFFFFFFF;
    }
}
