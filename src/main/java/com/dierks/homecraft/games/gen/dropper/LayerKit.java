package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.GenRandom;

import java.util.List;

/**
 * The obstacle layers' shapes (EVENTS-DROPPER-SPEC §B.1.3, §B.1.5 step 3): a template says which
 * blocks of a plate start solid (11 x 11, or 15 x 15 and 9 x 9 in a wide half); the planner then cuts
 * the path opening and the witness's tube out of it, so a template can never block the proven way down.
 *
 * <ul>
 *   <li>{@link Template#PLATE}: a whole plate; the only way through is the path opening.</li>
 *   <li>{@link Template#RING}: a centre plate with an open border (1 or 2 wide) along the walls.</li>
 *   <li>{@link Template#BARS}: solid bars two wide with one-wide slits between, along x or z.</li>
 *   <li>{@link Template#CROSS}: two solid 3-wide bars crossing the shaft, open quarters between.</li>
 *   <li>{@link Template#TWIN}: a whole plate with two good openings, each proven by its own witness:
 *       a real choice (layer 1 only).</li>
 *   <li>{@link Template#CHECKER}: 2 x 2 squares, solid and open by turns.</li>
 *   <li>{@link Template#DECOY}: a whole plate with a second hole whose column the next layer blocks
 *       (never the last layer).</li>
 *   <li>{@link Template#PICTURE}: a picture ({@link #picture}) centred on the path opening, with nothing
 *       round it: a snowflake, a flower, a star or a heart, and the way down is through its middle.</li>
 * </ul>
 * Pure; the draws come from the layer's own {@link GenRandom} stream.
 */
public final class LayerKit {

    /** A layer's template. */
    public enum Template { PLATE, RING, BARS, CROSS, TWIN, CHECKER, DECOY, PICTURE }

    /**
     * A template with its drawn parameters: RING's border width, BARS' axis and phase, CROSS's
     * centre, CHECKER's phase, PICTURE's picture.
     */
    public record Shape(Template template, int a, int b) {

        /**
         * Whether cell (i, j) (from 0, along x and z) of a plate {@code n} a side starts solid. A PICTURE
         * hangs on its opening, not on the shaft, so for it this is only the plate it is cut from:
         * {@link LayerKit#picture} says which of its cells stay.
         */
        public boolean solid(int i, int j, int n) {
            return switch (template) {
                case PLATE, TWIN, DECOY, PICTURE -> true;
                case RING -> i >= a && j >= a && i < n - a && j < n - a;
                case BARS -> Math.floorMod((a == 0 ? i : j) + b, 3) != 2;
                case CROSS -> Math.abs(i - a) <= 1 || Math.abs(j - b) <= 1;
                case CHECKER -> Math.floorMod((i >> 1) + (j >> 1) + a, 2) == 0;
            };
        }

        /** For admin lines: {@code RING/2}. */
        public String describe() {
            return switch (template) {
                case RING -> "RING/" + a;
                case BARS -> "BARS/" + (a == 0 ? "x" : "z");
                case PICTURE -> "PICTURE/" + PICTURE_NAMES.get(a);
                default -> template.name();
            };
        }
    }

    private LayerKit() {
    }

    /** Draw {@code t}'s parameters for a plate {@code n} a side. */
    public static Shape shape(Template t, GenRandom rng, int n) {
        return switch (t) {
            case RING -> new Shape(t, rng.nextInt(1, 2), 0);
            case BARS -> new Shape(t, rng.nextInt(2), rng.nextInt(3));
            case CROSS -> new Shape(t, rng.nextInt(3, n - 4), rng.nextInt(3, n - 4));
            case CHECKER -> new Shape(t, rng.nextInt(2), 0);
            case PICTURE -> new Shape(t, rng.nextInt(PICTURES.size()), 0);
            default -> new Shape(t, 0, 0);
        };
    }

    // ---- the pictures ---------------------------------------------------------------------------------

    /** A picture is this many blocks a side. */
    public static final int PICTURE_SIDE = 13;
    /** The pictures, for the admin line, in {@link #PICTURES}' order. */
    static final List<String> PICTURE_NAMES = List.of("snowflake", "flower", "star", "heart");
    /**
     * The pictures, {@code #} solid, top row first, as seen from the ledge. The 3 x 3 in the middle is always
     * open: it is the way through.
     */
    static final List<List<String>> PICTURES = List.of(
            List.of(
                    "......#......",
                    "#.....#.....#",
                    ".#..#.#.#..#.",
                    "..#..###..#..",
                    "...#######...",
                    ".#.##...##.#.",
                    "#####...#####",
                    ".#.##...##.#.",
                    "...#######...",
                    "..#..###..#..",
                    ".#..#.#.#..#.",
                    "#.....#.....#",
                    "......#......"),
            List.of(
                    "....#####....",
                    "...#######...",
                    "...#######...",
                    ".##.#####.##.",
                    "####.###.####",
                    "#####...#####",
                    "#####...#####",
                    "#####...#####",
                    "####.###.####",
                    ".##.#####.##.",
                    "...#######...",
                    "...#######...",
                    "....#####...."),
            List.of(
                    "......#......",
                    ".....###.....",
                    ".....###.....",
                    "....#####....",
                    "#############",
                    ".####...####.",
                    "..###...###..",
                    "..###...###..",
                    "..#########..",
                    ".###########.",
                    ".#####.#####.",
                    "####.....####",
                    "##.........##"),
            List.of(
                    "..###...###..",
                    ".#####.#####.",
                    "#############",
                    "#############",
                    "#############",
                    "#####...#####",
                    "#####...#####",
                    ".####...####.",
                    ".###########.",
                    "..#########..",
                    "...#######...",
                    "....#####....",
                    "......#......"));

    /**
     * Whether picture {@code which} has a block (dx, dz) away from its middle; nothing outside it. It lies
     * with its top away from the ledge, so whoever stands there facing {@code forward} sees it upright.
     */
    static boolean picture(int which, DropProgram.Dir forward, int dx, int dz) {
        int fx = (int) forward.ux();
        int fz = (int) forward.uz();
        int row = PICTURE_SIDE / 2 - (dx * fx + dz * fz); // away from the ledge is up
        int col = PICTURE_SIDE / 2 + (dz * fx - dx * fz); // to the right hand is right
        return row >= 0 && row < PICTURE_SIDE && col >= 0 && col < PICTURE_SIDE
                && PICTURES.get(which).get(row).charAt(col) == '#';
    }

    /** How many cells of a plate {@code n} a side start solid. */
    public static int solidCount(Shape s, int n) {
        int count = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (s.solid(i, j, n)) {
                    count++;
                }
            }
        }
        return count;
    }
}
