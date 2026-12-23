package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mouse Town (the owner: "She LOVES being tiny ... She loves to drink a small potion, then go into the mini maze and turn
 * into a TINY little mouse sized person", and "right now I wish it was a larger small world for sure ... use as much space
 * as you want"): a whole town for mice under the floor of the great house, as wide and as long as the house and
 * {@value #SIZE_Y} blocks high, built of what children lose. Everybody in it is a mouse ({@link ClubSizes}), so a teapot
 * is a house, a book is a hill and a teddy bear is as big as a church.
 *
 * <p>North to south: Button Square, where one comes in by a mouse hole beside a great clock and rises home again in
 * a bubble; the tea picnic beside it; a mountain of picture books to climb, with a tunnel right through
 * them; a pond in a saucer with a boat and a duck; a train; a street of houses (a milk carton, a boot, a matchbox, a
 * box of crayons); a grove of toadstools; a mountain of cheese; a teddy bear; and the great maze, with a cupcake in its
 * middle that has a room inside and a bell on top. High along the walls runs a shelf, up by the books, over a pencil to
 * the cupcake, and down a slide.
 *
 * <p>It is a plan of its own ({@link #plan}), claimed, built and checked on its own ({@link MouseTownRoom}): the house
 * above is the same with it or without. Nothing in it is higher than a child gets on her own: a step is a stair, and
 * wherever one can fall one can walk back from. Pure and deterministic. Every number is an offset from the box's corner.
 */
final class MouseTown extends RoomWords {

    static final int SIZE_X = 32;
    static final int SIZE_Y = 24;
    static final int SIZE_Z = 64;
    /** The town's own version, part of its plan. */
    static final int ALGO = 1;
    static final String SLOT = "clubhouse_mice";
    /** Its ceiling (the evening sky). */
    static final int SKY = SIZE_Y - 1;

    // ---- Button Square ----------------------------------------------------------------------------------------------

    /** The middle of the big button (the corner of four blocks). */
    static final double[] LANDING = {16, 9};
    /**
     * The mouse hole one comes in by and may go home by, in the north wall beside the clock (its x; 0.75.1, the owner:
     * "when you enter the mouse world, you come in from the roof, which is really odd").
     */
    static final int DOOR = 13;
    /** The bubble that takes one home: a gold tile by the clock. */
    static final int[] LIFT = {15, 3};
    /** The other one, for whoever has found the middle of the great maze: at the back of the cupcake's room. */
    static final int[] CAKE_LIFT = {11, 51};
    /** The start post of Hide and Seek down here, where its looker counts (facing the clock). */
    static final int[] POST = {20, 6};
    static final int[] COUNT = {18, 1};

    // ---- the great maze ---------------------------------------------------------------------------------------------

    static final int MAZE_X0 = 1;
    static final int MAZE_X1 = 21;
    static final int MAZE_Z0 = 38;
    static final int MAZE_Z1 = 62;
    /** The cupcake in its middle. */
    static final int CAKE_X = 11;
    static final int CAKE_Z = 50;
    /** The bell on the cupcake (the block one stands in to ring it), over its frosting. */
    static final int LOOKOUT = 9;
    static final int[] BELL = {11, LOOKOUT, 50};
    /** Its ways in. */
    static final int[] GATE = {10, MAZE_Z0};
    static final int[] EAST_GATE = {MAZE_X1, 57};

    /** The shelf along the walls: the block one walks in. */
    static final int SHELF = 9;

    /** The maze, worked out once: which of its hedges are open, which one creeps under, its dead ends. */
    static final Maze MAZE = new Maze();

    private MouseTown(ClubhousePlanner.Builder b) {
        super(b);
    }

    /** Whether {@code box} is a town's. */
    static boolean is(Box box) {
        return box != null && box.sizeX() == SIZE_X && box.sizeY() == SIZE_Y && box.sizeZ() == SIZE_Z;
    }

    /** The town's box under the house whose corner is {@code origin}'s. */
    static Box under(Box house) {
        return Box.sized(house.minX(), house.minY() - SIZE_Y, house.minZ(), SIZE_X, SIZE_Y, SIZE_Z);
    }

    /** The town's air. */
    static Box inside(Box box) {
        return new Box(box.minX() + 1, box.minY() + 1, box.minZ() + 1, box.maxX() - 1, box.minY() + SKY - 1, box.maxZ() - 1);
    }

    /** The town in {@code box}. */
    static ClubhouseSite plan(Box box) {
        if (!is(box)) {
            throw new IllegalArgumentException("Mouse Town's box is " + SIZE_X + " x " + SIZE_Y + " x " + SIZE_Z);
        }
        ClubhousePlanner.Builder b = new ClubhousePlanner.Builder(box);
        new MouseTown(b).build();
        for (HidePiece p : TownPlaces.ALL) {
            for (HidePiece.Edit e : p.edits) {
                b.set(e.i(), e.j(), e.k(), e.block());
            }
        }
        b.join();
        List<ClubhouseSite.Spot> spawns = new ArrayList<>();
        for (int[] s : new int[][]{{16, 9}, {14, 8}, {17, 7}, {14, 10}, {17, 11}, {12, 9}, {19, 9}, {16, 12}}) {
            spawns.add(b.spot(s[0], 1, s[1], 0f));
        }
        Plan plan = Plan.of(SLOT, ALGO, 0L, box, b.palette, b.ops, List.of(), List.of(), null,
                List.of("Mouse Town: " + box.describe(), "plan " + ALGO), 0);
        return new ClubhouseSite(plan, spawns, List.of(), b.spot(15, 9, 1, 0f), inside(box));
    }

    private void build() {
        shell();
        ground();
        square();
        castle();
        tea();
        books();
        pond();
        train();
        street();
        grove();
        maze();
        cupcake();
        cheese();
        teddy();
        shelf();
        lights();
    }

    // ---- words --------------------------------------------------------------------------------------------------------

    private void fill(int i0, int i1, int j0, int j1, int k0, int k1, String s) {
        for (int i = i0; i <= i1; i++) {
            for (int j = j0; j <= j1; j++) {
                for (int k = k0; k <= k1; k++) {
                    set(i, j, k, s);
                }
            }
        }
    }

    /** What a block of a round thing is made of, or {@code null} for none. */
    private interface Paint {
        String at(int i, int j, int k);
    }

    /** Every block of the round thing about (x, y, z) with these radii. */
    private void round(double x, double y, double z, double rx, double ry, double rz, Paint paint) {
        for (int i = (int) Math.floor(x - rx); i <= x + rx; i++) {
            for (int j = Math.max(1, (int) Math.floor(y - ry)); j <= y + ry; j++) {
                for (int k = (int) Math.floor(z - rz); k <= z + rz; k++) {
                    double a = (i + 0.5 - x) / rx;
                    double c = (j + 0.5 - y) / ry;
                    double d = (k + 0.5 - z) / rz;
                    if (a * a + c * c + d * d <= 1 && i > 0 && i < 31 && k > 0 && k < 63 && j < SKY) {
                        String s = paint.at(i, j, k);
                        if (s != null) {
                            set(i, j, k, s);
                        }
                    }
                }
            }
        }
    }

    /** A flat disc of the floor. */
    private void disc(double x, double z, double r, int j, Paint paint) {
        for (int i = (int) Math.floor(x - r); i <= x + r; i++) {
            for (int k = (int) Math.floor(z - r); k <= z + r; k++) {
                if (Math.hypot(i + 0.5 - x, k + 0.5 - z) <= r) {
                    String s = paint.at(i, j, k);
                    if (s != null) {
                        set(i, j, k, s);
                    }
                }
            }
        }
    }

    // ---- the evening round it ----------------------------------------------------------------------------------------

    private static final String[] DUSK = {"orange", "orange", "pink", "pink", "magenta", "magenta", "purple", "purple"};

    private static double hill(int along, double shift) {
        return 3.4 + 1.6 * Math.sin(along * 0.33 + shift) + 0.8 * Math.sin(along * 0.71 + 2 * shift);
    }

    /** The painted world: two rows of hills, a sunset over them, and the night with its stars at the top. */
    private static String dusk(int along, int j, double shift) {
        double near = hill(along, shift) - 1.2;
        double far = hill(along + 9, shift + 2) + 1.4;
        if (j <= near) {
            return wool("green");
        }
        if (j <= far) {
            return wool("lime");
        }
        int band = j - 5 + ((along * 7 + j * 3) % 5 == 0 ? 1 : 0); // the colours run into each other a little
        if (band < DUSK.length) {
            return concrete(DUSK[Math.max(0, band)]);
        }
        boolean star = Math.floorMod(along * 13 + j * 29 + (int) (shift * 7), 37) == 0;
        return star ? j % 2 == 0 ? PINKLAMP : WARM : concrete("blue");
    }

    private void shell() {
        for (int i = 0; i < SIZE_X; i++) {
            for (int j = 0; j < SIZE_Y; j++) {
                for (int k = 0; k < SIZE_Z; k++) {
                    boolean side = i == 0 || i == SIZE_X - 1;
                    boolean end = k == 0 || k == SIZE_Z - 1;
                    if (j == SKY) {
                        int s = Math.floorMod(i * 11 + k * 17 + i * k * 3, 41);
                        set(i, j, k, s == 0 ? PINKLAMP : s == 20 ? WARM : concrete("blue"));
                    } else if (side) {
                        set(i, j, k, dusk(k, j, i == 0 ? 0 : 1.7));
                    } else if (end) {
                        set(i, j, k, dusk(i, j, k == 0 ? 3.1 : 4.4));
                    }
                }
            }
        }
        for (int i = 21; i <= 28; i++) { // the moon, over the south end
            for (int k = 40; k <= 47; k++) {
                boolean in = Math.hypot(i + 0.5 - 25, k + 0.5 - 44) <= 3.6;
                boolean out = Math.hypot(i + 0.5 - 26.8, k + 0.5 - 43) <= 3.1;
                if (in && !out) {
                    set(i, SKY, k, WARM);
                }
            }
        }
    }

    private void ground() {
        for (int i = 1; i <= 30; i++) {
            for (int k = 1; k <= 62; k++) {
                String s;
                if (i >= 22 && k <= 14) {
                    s = wool((i + k) % 2 == 0 ? "red" : "white"); // the picnic cloth
                } else if (k <= 14 || i <= 10 && k <= 36) {
                    s = k % 2 == 0 ? "minecraft:birch_planks" : "minecraft:oak_planks"; // floorboards
                } else if (i >= 22 && k >= 36) {
                    s = quilt(i, k);
                } else if (i >= 22 && i <= 24) {
                    s = (i + k) % 2 == 0 ? concrete("yellow") : concrete("orange"); // the street
                } else if (i <= MAZE_X1 && k >= MAZE_Z0) {
                    s = "minecraft:moss_block";
                } else {
                    s = Math.floorMod(i * 5 + k * 3, 7) == 0 ? "minecraft:moss_block" : wool("lime");
                }
                set(i, 0, k, s);
            }
        }
    }

    private static final String[] PATCH = {"pink", "light_blue", "yellow", "magenta", "lime", "orange", "white", "cyan"};

    /** A patchwork quilt: patches of three by three, a seam of white stitches. */
    private static String quilt(int i, int k) {
        int a = (i - 22) / 3;
        int c = (k - 36) / 3;
        return wool(PATCH[Math.floorMod(a * 3 + c * 5, PATCH.length)]);
    }

    // ---- Button Square ----------------------------------------------------------------------------------------------

    private void square() {
        disc(LANDING[0], LANDING[1], 4.6, 0, (i, j, k) -> {
            double r = Math.hypot(i + 0.5 - LANDING[0], k + 0.5 - LANDING[1]);
            boolean hole = Math.abs(Math.abs(i + 0.5 - LANDING[0]) - 1.5) < 0.1 && Math.abs(Math.abs(k + 0.5 - LANDING[1]) - 1.5) < 0.1;
            return hole ? PINKLAMP : r > 3.6 ? concrete("magenta") : concrete("pink");
        });
        for (int[] e : new int[][]{{9, 11, 0}, {20, 12, 1}, {12, 13, 2}}) { // smaller ones let into the boards
            String[] c = {"light_blue", "yellow", "lime"};
            disc(e[0], e[1], 1.5, 0, (i, j, k) -> concrete(c[e[2]]));
        }
        // the clock on the north wall, as big as a barn
        for (int i = 9; i <= 22; i++) {
            for (int j = 2; j <= 17; j++) {
                double r = Math.hypot(i + 0.5 - 16, j + 0.5 - 9.5);
                if (r <= 6.2) {
                    set(i, j, 0, r > 5.2 ? GOLD : concrete("white"));
                }
            }
        }
        for (int[] n : new int[][]{{15, 14}, {16, 14}, {15, 4}, {16, 4}, {11, 9}, {20, 9}, {11, 10}, {20, 10}}) {
            set(n[0], n[1], 0, concrete("black"));
        }
        for (int[] n : new int[][]{{16, 10}, {16, 11}, {16, 12}, {16, 13}, {15, 9}, {14, 8}, {13, 7}}) { // its hands
            set(n[0], n[1], 0, concrete("red"));
        }
        set(16, 9, 0, GOLD);
        for (int i : new int[]{11, 12, 19, 20}) { // two bells on top
            set(i, 15, 0, GOLD);
            set(i, 16, 0, GOLD);
        }
        set(DOOR, 1, 0, "minecraft:black_concrete"); // the mouse hole one comes in by, dark behind its copper frame
        // the bubble's tile, in a ring of light
        for (int i = LIFT[0] - 1; i <= LIFT[0] + 1; i++) {
            for (int k = LIFT[1] - 1; k <= LIFT[1] + 1; k++) {
                set(i, 0, k, i == LIFT[0] && k == LIFT[1] ? GOLD : "minecraft:verdant_froglight[axis=y]");
            }
        }
        // two spools of thread for tables, and a thimble
        spool(12, 11, "light_blue");
        spool(19, 4, "orange");
        thimble(11, 7);
    }

    /** A spool of thread: two boards and the thread between. */
    private void spool(int i, int k, String thread) {
        set(i, 1, k, wool(thread));
        set(i, 2, k, slab("birch", false));
    }

    private void thimble(int i, int k) {
        set(i, 1, k, "minecraft:iron_block");
        set(i, 2, k, "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]");
    }

    // ---- the castle of toy blocks -----------------------------------------------------------------------------------

    /** A toy block: two by two by two, a lit picture's worth of another colour on its faces. */
    private void toyBlock(int i, int j, int k, String colour, String mark) {
        fill(i, i + 1, j, j + 1, k, k + 1, concrete(colour));
        set(i, j + 1, k + 1, concrete(mark));
        set(i + 1, j, k + 1, concrete(mark));
    }

    /** In the north-west corner: a wall of toy blocks with a gate to the south and a hole to the east, a yard behind it. */
    private void castle() {
        fill(1, 9, 0, 0, 1, 8, wool("light_blue"));
        for (int i = 1; i <= 8; i++) {
            for (int k = 1; k <= 8; k++) {
                if ((i + k) % 2 == 0) {
                    set(i, 0, k, wool("white"));
                }
            }
        }
        toyBlock(1, 1, 7, "red", "yellow");
        toyBlock(6, 1, 7, "blue", "white");
        toyBlock(1, 3, 7, "yellow", "red");
        toyBlock(6, 3, 7, "lime", "magenta");
        fill(3, 5, 4, 4, 7, 8, concrete("orange")); // the lintel over its gate
        fill(3, 5, 5, 5, 8, 8, concrete("purple"));
        set(3, 6, 8, concrete("purple"));
        set(5, 6, 8, concrete("purple"));
        for (int i : new int[]{1, 2, 6, 7}) {
            set(i, 5, 7 + i % 2, concrete("white"));
        }
        toyBlock(8, 1, 5, "magenta", "yellow");
        toyBlock(8, 1, 3, "yellow", "blue");
        toyBlock(8, 1, 1, "lime", "red");
        toyBlock(8, 3, 1, "light_blue", "white");
        toyBlock(8, 3, 5, "orange", "purple");
        fill(8, 9, 1, 1, 4, 4, ClubhousePlanner.AIR);
        toyBlock(8, 1, 7, "white", "pink");
        toyBlock(11, 1, 3, "orange", "yellow"); // two before the hole, so nobody looks in from the clock
        toyBlock(11, 1, 5, "purple", "pink");
        toyBlock(3, 1, 2, "pink", "white"); // one stands in the yard, one lies hollow in the corner
        fill(1, 3, 3, 3, 1, 1, concrete("cyan"));
        fill(1, 3, 1, 1, 0, 0, wool("green"));
        set(7, 0, 5, WARM);
        set(2, 0, 5, PINKLAMP);
    }

    // ---- the tea picnic ---------------------------------------------------------------------------------------------

    /** The teapot's middle; its room is hollowed out of it and its door looks west. */
    static final double[] POT = {27, 9.5};

    private void tea() {
        String china = concrete("white");
        round(POT[0], 3.4, POT[1], 3.6, 3.7, 3.6, (i, j, k) -> j == 3 ? concrete("pink") : j == 5 ? concrete("light_blue") : china);
        fill(25, 28, 1, 4, 8, 11, ClubhousePlanner.AIR);
        for (int[] c : new int[][]{{25, 8}, {25, 11}, {28, 8}}) { // its room is as round as a room can be
            fill(c[0], c[0], 1, 4, c[1], c[1], china);
        }
        fill(29, 29, 1, 2, 12, 12, ClubhousePlanner.AIR);
        fill(29, 30, 1, 1, 11, 11, ClubhousePlanner.AIR);
        disc(POT[0], POT[1], 2.4, 0, (i, j, k) -> i + k == 36 ? WARM : wool("pink"));
        for (int i = 25; i <= 28; i++) { // the lid and its knob
            for (int k = 8; k <= 10; k++) {
                set(i, 7, k, concrete("pink"));
            }
        }
        set(26, 8, 9, GOLD);
        set(27, 8, 9, GOLD);
        for (int k = 9; k <= 10; k++) { // its door: a chip in the china, two blocks high
            set(23, 1, k, ClubhousePlanner.AIR);
            set(23, 2, k, ClubhousePlanner.AIR);
            set(24, 1, k, ClubhousePlanner.AIR);
            set(24, 2, k, ClubhousePlanner.AIR);
        }
        set(23, 3, 9, concrete("pink"));
        set(23, 3, 10, concrete("pink"));
        for (int[] s : new int[][]{{27, 4, 5}, {27, 5, 4}, {27, 6, 4}}) { // the spout to the north
            set(s[0], s[1], s[2], china);
            set(s[0] - 1, s[1], s[2], china);
        }
        for (int[] h : new int[][]{{27, 5, 13}, {27, 5, 14}, {27, 4, 14}, {27, 3, 14}, {27, 2, 14}, {27, 2, 13}}) { // the handle
            set(h[0], h[1], h[2], concrete("pink"));
        }
        // a cup with a chip in its rim to walk in by
        cup(23, 3, "light_blue");
        set(23, 1, 4, ClubhousePlanner.AIR);
        set(23, 2, 4, ClubhousePlanner.AIR);
        // a cup the wrong way up, propped on a sugar cube
        for (int i = 28; i <= 30; i++) {
            for (int k = 1; k <= 3; k++) {
                set(i, 3, k, concrete(i == 29 && k == 2 ? "white" : "yellow"));
                if (i != 29 || k != 2) {
                    set(i, 2, k, china);
                    set(i, 1, k, china);
                }
            }
        }
        set(29, 1, 3, ClubhousePlanner.AIR);
        // sugar cubes, a biscuit on its edge, a slice of cake
        for (int[] c : new int[][]{{25, 1, 1}, {26, 1, 1}, {25, 2, 1}, {26, 1, 3}, {27, 1, 3}, {27, 2, 3}, {24, 1, 1}, {24, 1, 13}, {23, 1, 13}, {23, 2, 13}}) {
            set(c[0], c[1], c[2], "minecraft:snow_block");
        }
        for (int j = 1; j <= 5; j++) {
            for (int k = 1; k <= 5; k++) {
                if (Math.hypot(j - 3, k - 3) <= 2.4 && j + 0 > 0) {
                    set(30, j + 0, k + 3, (j * 3 + k * 5) % 7 == 0 ? "minecraft:brown_concrete" : "minecraft:orange_terracotta");
                }
            }
        }
        for (int n = 0; n < 3; n++) { // the slice of cake: sponge, cream, sponge, frosting
            for (int k = 12 + n; k <= 14; k++) {
                int i = 30 - n;
                set(i, 1, k, "minecraft:yellow_wool");
                set(i, 2, k, wool("pink"));
                set(i, 3, k, "minecraft:snow_block");
            }
        }
        set(30, 4, 14, concrete("red"));
    }

    /** A cup three wide with its middle's corner at (i, k): two high, hollow. */
    private void cup(int i, int k, String band) {
        for (int di = -1; di <= 1; di++) {
            for (int dk = -1; dk <= 1; dk++) {
                if (di != 0 || dk != 0) {
                    set(i + di, 1, k + dk, concrete("white"));
                    set(i + di, 2, k + dk, concrete(band));
                } else {
                    set(i, 1, k, ClubhousePlanner.AIR);
                    set(i, 2, k, ClubhousePlanner.AIR);
                }
            }
        }
    }

    // ---- the mountain of books --------------------------------------------------------------------------------------

    /** Each book lying down: x0, x1, z0, z1, its lower board's row, and its colour. Each is two high. */
    static final Object[][] BOOKS = {{1, 9, 16, 35, 1, "red"}, {1, 7, 20, 35, 3, "light_blue"}, {1, 5, 24, 35, 5, "yellow"},
            {1, 3, 28, 35, 7, "lime"}};

    private void books() {
        for (Object[] o : BOOKS) {
            int x1 = (int) o[1];
            int z0 = (int) o[2];
            int z1 = (int) o[3];
            int j = (int) o[4];
            String cover = concrete((String) o[5]);
            for (int i = 1; i <= x1; i++) {
                for (int k = z0; k <= z1; k++) {
                    boolean spine = i == x1; // its back is to the middle of the town, its pages to the north and south
                    set(i, j, k, spine ? cover : "minecraft:snow_block");
                    set(i, j + 1, k, cover);
                }
            }
            for (int k = z0 + 2; k < z1; k += 5) { // gold bands across its back
                set(x1, j, k, GOLD);
            }
        }
        // the ways up: a ribbon of steps before each
        String[] ribbon = {"cherry", "warped", "bamboo", "crimson"};
        for (int n = 0; n < BOOKS.length; n++) {
            int x = (int) BOOKS[n][1] - 1;
            int z = (int) BOOKS[n][2];
            int j = (int) BOOKS[n][4];
            for (int i = x - 1; i <= x; i++) {
                set(i, j, z - 2, stairs(ribbon[n], "south", false));
                set(i, j, z - 1, wool(n % 2 == 0 ? "pink" : "white"));
                set(i, j + 1, z - 1, stairs(ribbon[n], "south", false));
            }
        }
        // the tunnel right through the lowest one, with a way out in its back
        for (int k = 16; k <= 35; k++) {
            for (int i = 3; i <= 4; i++) {
                set(i, 1, k, ClubhousePlanner.AIR);
            }
            set(3, 0, k, k % 5 == 3 ? WARM : "minecraft:snow_block");
            set(4, 0, k, "minecraft:snow_block");
        }
        for (int i = 5; i <= 9; i++) {
            set(i, 1, 26, ClubhousePlanner.AIR);
            set(i, 0, 26, i == 7 ? WARM : "minecraft:snow_block");
        }
        set(2, 1, 20, ClubhousePlanner.AIR); // a hole a bookworm ate, and a longer one round a corner
        fill(1, 2, 1, 1, 30, 30, ClubhousePlanner.AIR);
        set(1, 1, 31, ClubhousePlanner.AIR);
        set(1, 0, 31, PINKLAMP);
        // the reading room inside the blue one: in by its pages, round a corner, a window in its back
        fill(3, 5, 3, 3, 24, 27, ClubhousePlanner.AIR);
        fill(2, 3, 3, 3, 20, 24, ClubhousePlanner.AIR);
        set(4, 2, 26, WARM);
        set(6, 3, 26, glass("yellow"));
        set(7, 3, 26, glass("yellow"));
        // four thin books standing on the yellow one, a gap behind them, open at its north end
        for (int k = 30; k <= 33; k++) {
            fill(5, 5, 7, k % 2 == 0 ? 10 : 9, k, k, concrete(new String[]{"magenta", "orange", "purple", "pink"}[k - 30]));
        }
        fill(4, 4, 7, 9, 33, 33, concrete("cyan"));
    }

    // ---- the pond in a saucer ---------------------------------------------------------------------------------------

    static final double[] POND = {16, 21.5};

    private void pond() {
        disc(POND[0], POND[1], 5.2, 0, (i, j, k) -> {
            double r = Math.hypot(i + 0.5 - POND[0], k + 0.5 - POND[1]);
            return r > 4.2 ? concrete((i * 3 + k) % 4 == 0 ? "pink" : "white") : (i * 7 + k * 3) % 11 == 0 ? LAMP : concrete("light_blue");
        });
        // the paper boat: a hull of snow with a red stripe, a mast and a sail
        for (int k = 18; k <= 21; k++) {
            for (int i = 12; i <= 14; i++) {
                boolean hull = i != 13 || k == 18 || k == 21;
                if (hull) {
                    set(i, 1, k, k == 18 && i != 13 ? ClubhousePlanner.AIR : "minecraft:snow_block");
                }
            }
        }
        set(13, 2, 18, wool("white"));
        set(13, 3, 18, wool("white"));
        set(13, 4, 18, wool("red"));
        set(13, 2, 17, wool("white"));
        set(13, 1, 21, ClubhousePlanner.AIR); // in at the back
        // the duck: as big as a bus, hollow, a way in under its tail
        round(17, 2.2, 23.8, 2.5, 2.1, 2.5, (i, j, k) -> concrete("yellow"));
        fill(16, 17, 1, 2, 23, 25, ClubhousePlanner.AIR);
        fill(17, 17, 1, 1, 26, 26, ClubhousePlanner.AIR);
        set(17, 3, 26, concrete("yellow"));
        set(16, 2, 26, concrete("yellow"));
        set(16, 1, 26, concrete("yellow"));
        round(17, 5.4, 22.3, 1.6, 1.6, 1.6, (i, j, k) -> concrete("yellow"));
        set(16, 5, 20, concrete("orange"));
        set(17, 5, 20, concrete("orange"));
        set(15, 6, 21, concrete("black"));
        set(18, 6, 21, concrete("black"));
    }

    // ---- the train ----------------------------------------------------------------------------------------------------

    private void train() {
        for (int k = 15; k <= 35; k++) { // its rails
            set(20, 0, k, k % 2 == 0 ? "minecraft:spruce_planks" : "minecraft:iron_block");
            set(21, 0, k, k % 2 == 0 ? "minecraft:spruce_planks" : "minecraft:iron_block");
        }
        // the engine: a boiler, a chimney, a cab with a door each side
        fill(20, 21, 1, 2, 27, 29, concrete("red"));
        fill(20, 21, 2, 2, 29, 29, concrete("black"));
        set(20, 3, 28, concrete("black"));
        set(20, 4, 28, GOLD);
        set(21, 3, 28, concrete("black"));
        set(21, 4, 28, GOLD);
        fill(20, 21, 1, 4, 26, 26, concrete("blue"));
        set(20, 3, 26, glass("yellow"));
        set(21, 3, 26, glass("yellow"));
        fill(20, 21, 4, 4, 24, 26, concrete("yellow"));
        fill(20, 21, 1, 1, 24, 24, concrete("blue"));
        // an open wagon full of toys, and a closed one to run through
        fill(20, 21, 1, 1, 20, 22, concrete("lime"));
        set(20, 1, 21, ClubhousePlanner.AIR);
        set(21, 1, 21, ClubhousePlanner.AIR);
        set(20, 1, 22, ClubhousePlanner.AIR);
        set(21, 2, 20, concrete("pink"));
        fill(20, 21, 1, 3, 16, 18, concrete("orange"));
        fill(20, 20, 1, 2, 17, 18, ClubhousePlanner.AIR);
        set(21, 2, 17, glass("light_blue"));
        fill(20, 21, 4, 4, 16, 18, concrete("purple"));
    }

    // ---- the street -----------------------------------------------------------------------------------------------------

    /** The street's lamps: matches stood on end. */
    private void match(int i, int k) {
        set(i, 1, k, "minecraft:stripped_birch_log[axis=y]");
        set(i, 2, k, "minecraft:stripped_birch_log[axis=y]");
        set(i, 3, k, "minecraft:shroomlight");
    }

    private void street() {
        // a milk carton: white and blue, its roof folded to a ridge; a room downstairs, a back door onto the alley
        for (int j = 1; j <= 6; j++) {
            for (int i = 25; i <= 29; i++) {
                for (int k = 15; k <= 19; k++) {
                    boolean wall = i == 25 || i == 29 || k == 15 || k == 19;
                    if (wall || j == 4) {
                        set(i, j, k, j == 1 || j == 4 ? concrete("light_blue") : concrete("white"));
                    }
                }
            }
        }
        for (int i = 25; i <= 29; i++) {
            set(i, 7, 15, stairs("quartz", "south", false));
            set(i, 7, 19, stairs("quartz", "north", false));
            set(i, 7, 16, concrete("white"));
            set(i, 7, 18, concrete("white"));
            set(i, 7, 17, concrete("white"));
            set(i, 8, 17, concrete("light_blue"));
        }
        for (int j = 1; j <= 2; j++) {
            set(25, j, 17, ClubhousePlanner.AIR);
        }
        set(29, 1, 18, ClubhousePlanner.AIR);
        for (int[] w : new int[][]{{25, 5, 16}, {25, 5, 18}, {25, 5, 17}}) {
            set(w[0], w[1], w[2], glass("yellow"));
        }
        set(27, 4, 17, WARM);
        set(27, 0, 17, wool("red"));
        set(28, 1, 16, wool("white")); // a bed, a table
        set(27, 1, 16, wool("blue"));

        // a boot: its foot a hall with a door in the toe, its leg a tower
        for (int j = 1; j <= 3; j++) {
            for (int i = 25; i <= 29; i++) {
                for (int k = 21; k <= 24; k++) {
                    boolean wall = i == 25 || i == 29 || k == 21 || k == 24;
                    if ((wall || j == 3) && !(j == 3 && i == 25)) {
                        set(i, j, k, j == 1 ? "minecraft:brown_concrete" : "minecraft:orange_terracotta");
                    }
                }
            }
        }
        for (int j = 4; j <= 7; j++) {
            for (int i = 27; i <= 29; i++) {
                for (int k = 21; k <= 24; k++) {
                    boolean wall = i == 27 || i == 29 || k == 21 || k == 24;
                    if (wall || j == 7) {
                        set(i, j, k, j == 7 ? wool("red") : "minecraft:orange_terracotta");
                    }
                }
            }
        }
        for (int j = 3; j <= 6; j++) { // its laces
            set(27, j, 22 + j % 2, wool("white"));
        }
        set(27, 5, 22, glass("yellow"));
        set(25, 1, 22, ClubhousePlanner.AIR);
        set(25, 2, 22, ClubhousePlanner.AIR);
        set(28, 3, 22, WARM);
        set(29, 1, 23, ClubhousePlanner.AIR);

        // a matchbox: its drawer half out with a bed in it, the gap under its sleeve behind
        for (int i = 25; i <= 29; i++) {
            for (int k = 26; k <= 29; k++) {
                boolean sleeve = i >= 27;
                if (sleeve) {
                    set(i, 3, k, concrete("red"));
                    if (k == 26 || k == 29) {
                        set(i, 1, k, concrete("blue"));
                        set(i, 2, k, concrete("yellow"));
                    }
                } else if (k == 26 || k == 29 || i == 25) {
                    set(i, 1, k, "minecraft:birch_planks");
                }
            }
        }
        set(25, 1, 27, ClubhousePlanner.AIR);
        set(26, 1, 28, wool("pink"));
        set(27, 1, 28, wool("white"));
        set(28, 0, 28, WARM);

        // a box of crayons, some standing, one lying down before it
        for (int i = 26; i <= 29; i++) {
            for (int k = 31; k <= 34; k++) {
                boolean wall = i == 26 || i == 29 || k == 31 || k == 34;
                if (wall) {
                    set(i, 1, k, concrete("yellow"));
                    set(i, 2, k, concrete(k == 31 || k == 34 || i == 29 ? "yellow" : "green"));
                }
            }
        }
        set(26, 1, 33, ClubhousePlanner.AIR);
        set(26, 2, 33, ClubhousePlanner.AIR);
        String[] wax = {"red", "blue", "lime", "orange"};
        int[][] at = {{28, 32}, {28, 33}, {27, 32}, {26, 34}};
        for (int n = 0; n < at.length; n++) {
            for (int j = n == 3 ? 3 : 1; j <= 4 + n % 2; j++) {
                set(at[n][0], j, at[n][1], concrete(wax[n]));
            }
            set(at[n][0], 5 + n % 2, at[n][1], "minecraft:" + new String[]{"red", "blue", "lime", "orange"}[n] + "_terracotta");
        }
        for (int k = 32; k <= 35; k++) {
            set(24, 1, k, k == 35 ? "minecraft:purple_terracotta" : concrete("purple"));
        }
        match(24, 15); // beside the ways into the alley behind the houses, never in one
        match(24, 21);
        match(24, 26);
        match(24, 31);
    }

    // ---- toadstools and flowers ---------------------------------------------------------------------------------------

    private void toadstool(int i, int k, int up, int r, String cap, String under) {
        for (int j = 1; j < up; j++) {
            set(i, j, k, ClubhousePlanner.STEM);
        }
        for (int di = -r; di <= r; di++) {
            for (int dk = -r; dk <= r; dk++) {
                double d = Math.hypot(di, dk);
                if (d <= r + 0.3 && k + dk < MAZE_Z0) {
                    boolean dot = Math.floorMod(di * 3 + dk * 5 + up, 6) == 0;
                    set(i + di, up, k + dk, d < 0.5 ? under : d <= r - 0.9 || r < 2 ? dot ? concrete("white") : cap : cap);
                    if (d <= r - 0.7) {
                        set(i + di, up + 1, k + dk, dot ? concrete("white") : cap);
                    }
                }
            }
        }
    }

    private void flower(int i, int k, int up, String petal) {
        for (int j = 1; j < up; j++) {
            set(i, j, k, "minecraft:bamboo_block[axis=y]");
        }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(i + d[0], up, k + d[1], concrete(petal));
        }
        set(i, up, k, WARM);
    }

    private void grove() {
        // the big one is a house: a fat stem with a room in it
        fill(12, 14, 1, 4, 31, 33, ClubhousePlanner.STEM);
        toadstool(13, 32, 5, 4, ClubhousePlanner.CAP, "minecraft:shroomlight");
        fill(13, 13, 1, 2, 32, 32, ClubhousePlanner.AIR);
        fill(13, 13, 1, 2, 31, 31, ClubhousePlanner.AIR);
        set(12, 3, 31, WARM);
        set(14, 3, 31, WARM);
        toadstool(18, 35, 4, 2, concrete("light_blue"), PINKLAMP);
        toadstool(11, 36, 3, 1, concrete("purple"), WARM);
        flower(11, 28, 4, "pink");
        flower(15, 28, 3, "white");
        flower(16, 36, 3, "yellow");
        // a ladybird, hollow, its head to the north
        round(17.5, 1.3, 30.5, 1.7, 1.8, 2.1, (i, j, k) -> k <= 28 ? concrete("black") : (i * 5 + j * 3 + k * 2) % 5 == 0
                ? concrete("black") : concrete("red"));
        fill(17, 17, 1, 1, 29, 32, ClubhousePlanner.AIR);
    }

    // ---- the great maze -----------------------------------------------------------------------------------------------

    /**
     * The great maze (pure): ten little rooms by twelve, hedges between them, a clearing in the middle. The same every
     * time: grown from one seed, then some hedges more opened, so there is always more than one way.
     */
    static final class Maze {

        static final int W = 10;
        static final int L = 12;
        /** The hedges between two rooms that are open, and those with only a hole at their foot (x, z). */
        final List<int[]> open = new ArrayList<>();
        final List<int[]> holes = new ArrayList<>();
        /** The dead ends (x, z), the furthest from the north gate first. */
        final List<int[]> ends = new ArrayList<>();
        private final Map<Integer, List<Integer>> next = new HashMap<>();

        Maze() {
            java.util.Random r = new java.util.Random(20L);
            boolean[] seen = new boolean[W * L];
            List<int[]> shut = new ArrayList<>();
            java.util.ArrayDeque<Integer> way = new java.util.ArrayDeque<>();
            way.push(at((GATE[0] - 2) / 2, 0));
            seen[way.peek()] = true;
            while (!way.isEmpty()) {
                int c = way.peek();
                List<Integer> free = new ArrayList<>();
                for (int n : round(c)) {
                    if (!seen[n]) {
                        free.add(n);
                    }
                }
                if (free.isEmpty()) {
                    way.pop();
                    continue;
                }
                int n = free.get(r.nextInt(free.size()));
                seen[n] = true;
                join(c, n);
                way.push(n);
            }
            for (int c = 0; c < W * L; c++) {
                for (int n : round(c)) {
                    if (n > c && !joined(c, n)) {
                        shut.add(new int[]{c, n});
                    }
                }
            }
            java.util.Collections.shuffle(shut, r);
            for (int n = 0; n < 9; n++) {
                join(shut.get(n)[0], shut.get(n)[1]);
            }
            for (int n = 9; n < 16; n++) {
                holes.add(between(shut.get(n)[0], shut.get(n)[1]));
            }
            Map<Integer, Integer> far = new HashMap<>();
            java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
            int start = at((GATE[0] - 2) / 2, 0);
            far.put(start, 0);
            q.add(start);
            while (!q.isEmpty()) {
                int c = q.poll();
                for (int n : next.getOrDefault(c, List.of())) {
                    if (far.putIfAbsent(n, far.get(c) + 1) == null) {
                        q.add(n);
                    }
                }
            }
            List<Integer> dead = new ArrayList<>();
            for (int c = 0; c < W * L; c++) {
                if (!clearing(c) && next.get(c).size() == 1 && c != start && !cell(c)[0].equals(-1)) {
                    dead.add(c);
                }
            }
            dead.sort((a, b) -> far.get(b) != far.get(a).intValue() ? far.get(b) - far.get(a) : a - b);
            for (int c : dead) {
                ends.add(new int[]{cell(c)[0], cell(c)[1]});
            }
        }

        private static int at(int cx, int cz) {
            return cz * W + cx;
        }

        /** The block of a little room. */
        private static Integer[] cell(int c) {
            return new Integer[]{2 + 2 * (c % W), MAZE_Z0 + 1 + 2 * (c / W)};
        }

        private static boolean clearing(int c) {
            int cx = c % W;
            int cz = c / W;
            return cx >= 3 && cx <= 6 && cz >= 4 && cz <= 7;
        }

        private static List<Integer> round(int c) {
            int cx = c % W;
            int cz = c / W;
            List<Integer> out = new ArrayList<>();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = cx + d[0];
                int nz = cz + d[1];
                if (nx >= 0 && nx < W && nz >= 0 && nz < L) {
                    out.add(at(nx, nz));
                }
            }
            return out;
        }

        private static int[] between(int a, int c) {
            return new int[]{(cell(a)[0] + cell(c)[0]) / 2, (cell(a)[1] + cell(c)[1]) / 2};
        }

        private boolean joined(int a, int c) {
            return next.getOrDefault(a, List.of()).contains(c);
        }

        private void join(int a, int c) {
            next.computeIfAbsent(a, n -> new ArrayList<>()).add(c);
            next.computeIfAbsent(c, n -> new ArrayList<>()).add(a);
            open.add(between(a, c));
        }

        /** Whether (i, k) is open to walk through: a little room, an open hedge, the clearing, a gate. */
        boolean way(int i, int k) {
            if (i == GATE[0] && k == GATE[1] || i == EAST_GATE[0] && k == EAST_GATE[1]) {
                return true;
            }
            if (i <= MAZE_X0 || i >= MAZE_X1 || k <= MAZE_Z0 || k >= MAZE_Z1) {
                return false;
            }
            if (i >= 8 && i <= 14 && k >= 47 && k <= 53) {
                return true;
            }
            if (i % 2 == 0 && (k - MAZE_Z0) % 2 == 1) {
                return true;
            }
            for (int[] o : open) {
                if (o[0] == i && o[1] == k) {
                    return true;
                }
            }
            return false;
        }

        boolean hole(int i, int k) {
            for (int[] h : holes) {
                if (h[0] == i && h[1] == k) {
                    return !way(i, k);
                }
            }
            return false;
        }
    }

    private void maze() {
        for (int i = MAZE_X0; i <= MAZE_X1; i++) {
            for (int k = MAZE_Z0; k <= MAZE_Z1; k++) {
                if (MAZE.way(i, k)) {
                    boolean lamp = i % 4 == 2 && (k - MAZE_Z0) % 4 == 1;
                    set(i, 0, k, lamp ? GREENLAMP : (i + k) % 3 == 0 ? "minecraft:moss_block" : concrete("lime"));
                    continue;
                }
                set(i, 1, k, MAZE.hole(i, k) ? ClubhousePlanner.AIR : Math.floorMod(i * 7 + k * 5, 6) == 0 ? LEAVES
                        : "minecraft:moss_block"); // mostly thick; here and there one peeps through
                set(i, 2, k, LEAVES);
            }
        }
        // the north gate, a lollipop either side; the east one between two candy canes
        for (int side : new int[]{-1, 1}) {
            int x = GATE[0] + side;
            for (int j = 1; j <= 4; j++) {
                set(x, j, MAZE_Z0, concrete("white"));
            }
            round(x + side + 0.5, 6, MAZE_Z0 + 0.5, 1.6, 1.6, 0.6, (i, j, k) -> concrete((i + j) % 2 == 0
                    ? side < 0 ? "red" : "light_blue" : "white"));
            int z = EAST_GATE[1] + side;
            for (int j = 1; j <= 4; j++) {
                set(MAZE_X1, j, z, concrete(j % 2 == 0 ? "red" : "white"));
            }
        }
        set(MAZE_X1, 4, EAST_GATE[1], concrete("red"));
    }

    /** The cupcake: a room in its paper cup, a lookout on its frosting. */
    private void cupcake() {
        for (int i = CAKE_X - 2; i <= CAKE_X + 2; i++) {
            for (int k = CAKE_Z - 2; k <= CAKE_Z + 2; k++) {
                boolean corner = Math.abs(i - CAKE_X) == 2 && Math.abs(k - CAKE_Z) == 2;
                boolean wall = Math.abs(i - CAKE_X) == 2 || Math.abs(k - CAKE_Z) == 2;
                if (corner) {
                    continue;
                }
                for (int j = 1; j <= 4; j++) {
                    if (wall) {
                        set(i, j, k, (i + k) % 2 == 0 ? concrete("magenta") : concrete("white"));
                    }
                }
                set(i, 0, k, wool((i + k) % 2 == 0 ? "pink" : "white"));
            }
        }
        for (int di = -1; di <= 1; di++) { // the second bubble's tile, a light on either side of it
            set(CAKE_LIFT[0] + di, 0, CAKE_LIFT[1], di == 0 ? GOLD : "minecraft:verdant_froglight[axis=y]");
        }
        for (int j = 1; j <= 2; j++) {
            set(CAKE_X, j, CAKE_Z - 2, ClubhousePlanner.AIR);
        }
        round(CAKE_X + 0.5, 5.2, CAKE_Z + 0.5, 3.6, 1.4, 3.6, (i, j, k) -> j < 5 ? null : frosting(i, j, k));
        round(CAKE_X + 0.5, 7.1, CAKE_Z + 0.5, 2.7, 2.0, 2.7, (i, j, k) -> j > 8 || j < 5 ? null : frosting(i, j, k));
        for (int i = CAKE_X - 1; i <= CAKE_X + 1; i++) {
            for (int k = CAKE_Z - 1; k <= CAKE_Z + 1; k++) {
                set(i, 5, k, frosting(i, 5, k));
                set(i, LOOKOUT - 1, k, i == CAKE_X && k == CAKE_Z ? GOLD : wool("pink"));
            }
        }
        set(CAKE_X, 5, CAKE_Z, WARM);
        set(CAKE_X + 1, LOOKOUT, CAKE_Z + 1, concrete("red")); // the cherry
    }

    private static String frosting(int i, int j, int k) {
        int s = Math.floorMod(i * 7 + j * 5 + k * 11, 13);
        return s == 0 ? concrete("yellow") : s == 4 ? concrete("light_blue") : s == 8 ? concrete("lime") : wool("pink");
    }

    // ---- the cheese ---------------------------------------------------------------------------------------------------

    /** How high the cheese is at a row (it rises to the south), and whether it reaches that far. */
    static int cheeseTop(int k) {
        return k < 37 || k > 46 ? 0 : 2 + (k - 37) * 5 / 9;
    }

    private void cheese() {
        for (int i = 24; i <= 30; i++) {
            for (int k = 37; k <= 46; k++) {
                int top = cheeseTop(k);
                for (int j = 1; j <= top; j++) {
                    boolean rind = i == 30 || k == 46;
                    int hole = Math.floorMod(i * 17 + j * 23 + k * 31, 19);
                    set(i, j, k, rind ? concrete("orange") : hole < 2 ? "minecraft:yellow_terracotta" : hole == 5
                            ? WARM : concrete("yellow"));
                }
            }
        }
        // up its slope, a step wide of slabs: each block's rise is a stair
        for (int k = 37; k <= 46; k++) {
            if (k == 37 || cheeseTop(k) > cheeseTop(k - 1)) {
                int j = cheeseTop(k) + (k == 37 ? -1 : 0);
                for (int i = 26; i <= 27; i++) {
                    if (k == 37) {
                        set(i, 1, 36, stairs("bamboo", "south", false));
                        set(i, 1, 37, concrete("yellow"));
                        set(i, 2, 37, stairs("bamboo", "south", false));
                    } else {
                        set(i, j, k, stairs("bamboo", "south", false));
                    }
                }
            }
        }
        // the tunnels: in from the street's end, a fork, out onto the quilt
        for (int i = 24; i <= 28; i++) {
            set(i, 1, 40, ClubhousePlanner.AIR);
        }
        for (int k = 40; k <= 44; k++) {
            set(28, 1, k, ClubhousePlanner.AIR);
        }
        for (int i = 24; i <= 28; i++) {
            set(i, 1, 44, ClubhousePlanner.AIR);
        }
        for (int j = 1; j <= 2; j++) { // a round cave where they meet
            for (int i = 27; i <= 29; i++) {
                for (int k = 42; k <= 43; k++) {
                    set(i, j, k, ClubhousePlanner.AIR);
                }
            }
        }
        set(28, 0, 42, WARM);
        set(28, 0, 44, WARM);
        set(26, 0, 40, WARM);
        fill(25, 25, 5, 5, 43, 45, ClubhousePlanner.AIR); // a hole near its top, off the slope
        set(24, 5, 45, ClubhousePlanner.AIR);
        set(24, 4, 45, WARM);
    }

    // ---- the teddy bear -----------------------------------------------------------------------------------------------

    private void teddy() {
        Paint fur = (i, j, k) -> (i * 3 + j * 5 + k * 7) % 6 == 0 ? "minecraft:brown_concrete" : "minecraft:brown_wool";
        String pale = "minecraft:white_terracotta";
        round(27.4, 3.6, 54.5, 2.3, 4.0, 3.2, (i, j, k) -> i == 25 && Math.hypot(j + 0.5 - 3.6, k + 0.5 - 54.5) < 2.2
                ? pale : fur.at(i, j, k));
        for (int side : new int[]{-1, 1}) {
            round(25.4, 1.8, 54.5 + side * 2.6, 2.4, 1.5, 1.4, (i, j, k) -> i <= 23 ? pale : fur.at(i, j, k)); // legs
            round(25.6, 4.6, 54.5 + side * 3.6, 1.7, 1.2, 1.2, fur); // arms
            round(27.6, 12.4, 54.5 + side * 2.4, 1.0, 1.5, 1.5, (i, j, k) -> i == 26 ? pale : fur.at(i, j, k)); // ears
        }
        round(27.2, 9.6, 54.5, 2.6, 2.8, 3.1, fur); // the head
        round(24.9, 8.8, 54.5, 1.2, 1.3, 1.6, (i, j, k) -> pale); // the snout
        set(23, 9, 54, concrete("black"));
        set(24, 10, 52, concrete("black"));
        set(24, 10, 56, concrete("black"));
        set(24, 10, 54, "minecraft:brown_wool");
        for (int k = 52; k <= 56; k++) { // a bow
            set(25, 7, k, k == 54 ? GOLD : concrete("red"));
        }
        set(24, 7, 53, concrete("red"));
        set(24, 7, 55, concrete("red"));
        // a present, tied with gold
        for (int i = 26; i <= 28; i++) {
            for (int j = 1; j <= 3; j++) {
                for (int k = 48; k <= 50; k++) {
                    set(i, j, k, i == 27 || k == 49 ? j == 3 ? GOLD : concrete("yellow") : concrete("light_blue"));
                }
            }
        }
        fill(26, 27, 1, 1, 49, 49, ClubhousePlanner.AIR);
        set(27, 4, 49, concrete("yellow"));
        set(26, 4, 49, concrete("yellow"));
        set(28, 4, 49, concrete("yellow"));
        // a drum beside it
        for (int j = 1; j <= 2; j++) {
            for (int i = 26; i <= 28; i++) {
                for (int k = 60; k <= 62; k++) {
                    set(i, j, k, i == 27 && k == 61 ? ClubhousePlanner.AIR : concrete((i + k + j) % 2 == 0 ? "red" : "yellow"));
                }
            }
        }
        fill(26, 28, 3, 3, 60, 62, "minecraft:white_wool");
        set(26, 1, 61, ClubhousePlanner.AIR);
        set(27, 0, 61, WARM);
    }

    // ---- the shelf ----------------------------------------------------------------------------------------------------

    private void shelf() {
        for (int k = 36; k <= 62; k++) { // along the west wall, from the top of the books
            for (int i = 1; i <= 2; i++) {
                set(i, SHELF - 1, k, "minecraft:cherry_planks");
            }
        }
        for (int i = 3; i <= 22; i++) { // and along the south one
            for (int k = 61; k <= 62; k++) {
                set(i, SHELF - 1, k, "minecraft:cherry_planks");
            }
        }
        for (int n = 0; n < 4; n++) { // its brackets
            set(1, SHELF - 2, 40 + 6 * n, GOLD);
            set(6 + 5 * n, SHELF - 2, 62, GOLD);
        }
        for (int i = 3; i <= 9; i++) { // the pencil, from the shelf to the cupcake
            String s = i == 3 ? wool("pink") : i == 4 ? "minecraft:iron_block" : i == 9 ? "minecraft:birch_planks" : concrete("yellow");
            set(i, SHELF - 1, 50, s);
            set(i, SHELF - 1, 49, i == 9 ? concrete("black") : s);
        }
        // the ruler to slide down by: from the shelf's end to the drum's side
        for (int n = 0; n < 8; n++) {
            for (int k = 61; k <= 62; k++) {
                int i = 23 + n;
                if (i > 25 && k <= 62 && SHELF - 1 - n <= 3) {
                    continue; // the drum stands there: the slide ends before it
                }
                set(i, SHELF - 1 - n, k, stairs("smooth_quartz", "west", false));
            }
        }
        // jars of fireflies, one lying down to run through, a picture leaning on the wall, a plant in a pot
        for (int[] jar : new int[][]{{1, 39}, {8, 62}}) {
            set(jar[0], SHELF, jar[1], glass("yellow"));
            set(jar[0], SHELF + 1, jar[1], glass("yellow"));
            set(jar[0], SHELF + 2, jar[1], slab("cherry", false));
        }
        for (int k = 43; k <= 46; k++) {
            set(1, SHELF + 1, k, glass("light_blue"));
            set(1, SHELF, k, k == 46 ? concrete("red") : ClubhousePlanner.AIR);
        }
        for (int k = 53; k <= 56; k++) {
            for (int j = SHELF; j <= SHELF + 3; j++) {
                boolean frame = k == 53 || k == 56 || j == SHELF || j == SHELF + 3;
                set(2, j, k, frame ? GOLD : j == SHELF + 1 ? concrete("lime") : concrete("light_blue"));
            }
        }
        set(2, SHELF, 56, ClubhousePlanner.AIR); // room to slip in behind it
        for (int i = 13; i <= 15; i++) {
            set(i, SHELF, 61, "minecraft:orange_terracotta");
            set(i, SHELF + 1, 61, "minecraft:orange_terracotta");
            set(i, SHELF + 2, 61, LEAVES);
        }
        set(14, SHELF + 3, 61, LEAVES);
    }

    /** Lamps nobody sees, so that the whole town glows evenly. */
    private void lights() {
        for (int j : new int[]{3, 6, 11, 16}) {
            for (int i = 2 + j % 2 * 2; i <= 29; i += 5) {
                for (int k = 2 + j % 4; k <= 61; k += 5) {
                    if (get(i, j, k).equals(ClubhousePlanner.AIR) && get(i, j - 1, k).equals(ClubhousePlanner.AIR)) {
                        set(i, j, k, light(15));
                    }
                }
            }
        }
    }

    // ---- places -------------------------------------------------------------------------------------------------------

    private static ClubhouseSite.Spot spot(Box box, double x, double y, double z, float yaw) {
        return new ClubhouseSite.Spot(box.minX() + x, box.minY() + y, box.minZ() + z, yaw);
    }

    /** Where one comes in: a step out of the mouse hole, the whole square ahead. */
    static ClubhouseSite.Spot door(Box box) {
        return spot(box, DOOR + 0.5, 1, 1.8, -12f);
    }

    /** Whether feet at (x, y, z) are in the mouse hole's mouth: against the wall, between its posts (pure). */
    static boolean inDoor(Box box, double x, double y, double z) {
        return Math.abs(x - (box.minX() + DOOR + 0.5)) < 0.4 && y >= box.minY() + 0.9 && y < box.minY() + 1.9
                && z >= box.minZ() + 1 && z < box.minZ() + 1.35;
    }

    /** Whether they are still about it (pure): whoever has just come in goes home by it only once they have been away. */
    static boolean byDoor(Box box, double x, double z) {
        return Math.hypot(x - (box.minX() + DOOR + 0.5), z - (box.minZ() + 1)) < 1.4;
    }

    static ClubhouseSite.Spot count(Box box) {
        return spot(box, COUNT[0] + 0.5, 1, COUNT[1] + 0.5, 180f);
    }

    static ClubhousePlanner.Place3 post(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + POST[0] + 0.5, box.minY() + 1, box.minZ() + POST[1] + 0.5, 90f);
    }

    /** The big button: where whoever is found sits out. */
    static Box home(Box box) {
        return new Box(box.minX() + 12, box.minY() + 1, box.minZ() + 5, box.minX() + 19, box.minY() + 4, box.minZ() + 12);
    }

    static ClubhouseSite.Spot start(Box box) {
        return spot(box, LANDING[0], 1, LANDING[1], 0f);
    }

    /**
     * A bubble that takes one home: its tile (x, z offsets), the row it bursts in, and how long one stands on the tile
     * before it rises (ticks).
     */
    record Lift(int x, int z, int top, int stand) {

        /** Its tile's air, up to where it bursts and over. */
        Box way(Box box) {
            return new Box(box.minX() + x, box.minY() + 1, box.minZ() + z, box.minX() + x, box.minY() + top + 1, box.minZ() + z);
        }
    }

    /** By the clock, up into the evening sky; and in the cupcake (a longer moment: one looks about in there first). */
    static final List<Lift> LIFTS = List.of(new Lift(LIFT[0], LIFT[1], SKY - 3, 12), new Lift(CAKE_LIFT[0], CAKE_LIFT[1], 3, 30));

    /** The bubble whose tile feet at (x, y, z) are over, or {@code null}. */
    static Lift lift(Box box, double x, double y, double z) {
        for (Lift l : LIFTS) {
            if (l.way(box).contains(x, y, z)) {
                return l;
            }
        }
        return null;
    }
}
