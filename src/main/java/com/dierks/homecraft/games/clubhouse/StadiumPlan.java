package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.List;

/**
 * The stadium one goes to from the bar of the Parlor: a field as large as life, a yard a block, in a bowl of seats with round
 * corners, a wide board over the far side, four masts of light, and a box of twelve seats at midfield for whoever comes.
 *
 * <p>Only what is the same every week is of blocks, all of it in neutral greys: the grass's own colours and lines, the people and the
 * teams' colours are displays ({@link StadiumDress}), for the hosts change with the game. No team's, league's or
 * place's name is in it, and nothing of a game of chance.
 *
 * <p>It is a plan of its own, claimed, built and checked on its own ({@link StadiumRoom}). Pure and deterministic. Every
 * number is an offset from the box's corner; the far side is north.
 */
final class StadiumPlan extends RoomWords {

    static final int SIZE_X = 176;
    static final int SIZE_Y = 48;
    static final int SIZE_Z = 112;
    static final int ALGO = 1;
    static final String SLOT = "clubhouse_stadium";

    /** The top of the grass, and the middle of the field on it. */
    static final int GRASS = 4;
    static final double[] FIELD = {88, 50};

    // ---- the bowl: rings round the turf, a block wide each, counted from its edge ------------------------------------------

    /** The turf: its middle, half its size, how round its corners are. */
    private static final double MID_X = 88;
    private static final double MID_Z = 48.5;
    private static final double HALF_X = 68;
    private static final double HALF_Z = 31.5;
    static final double ROUND = 14;
    /** Rows of the lower and of the upper tier, the wall between them (a ring), the one behind the last. */
    static final int LOWER = 8;
    static final int UPPER = 4;
    static final int STEP = LOWER + 1;
    static final int BACK = STEP + UPPER + 1;
    /** The top of the first row's floor, over the wall at the turf; each row is a block higher than the one before it. */
    static final int FIRST = 6;
    static final int SECOND = FIRST + LOWER + 3;
    /** The top of the wall behind the last row. */
    static final int RIM = SECOND + UPPER + 4;

    // ---- the box at midfield ---------------------------------------------------------------------------------------------

    /** Its side walls (x), its front wall, its first and second floor's first row, its back wall (z), and the floors' tops. */
    static final int BOX_X0 = 81;
    static final int BOX_X1 = 94;
    static final int BOX_Z0 = 80;
    static final int BOX_Z1 = 83;
    static final int BOX_Z2 = 86;
    static final int LOW = 8;
    static final int HIGH = 10;
    /** The seats' places along a row: two beside each other right at the fifty yard line go first. */
    private static final int[] SEAT_X = {87, 88, 84, 85, 90, 91};
    private static final int[] SEAT_Z = {82, 84};
    /** The way back: a double door behind the seats (its left leaf's x). */
    static final int DOOR = 87;

    /** The board: the middle of its face, its size. */
    static final double BOARD_Z = 2.1;
    static final double BOARD_WIDE = 44;
    static final double BOARD_HIGH = 9.6;
    static final double BOARD_FOOT = RIM + 0.6;

    private static final String STEPS = "minecraft:light_gray_concrete";
    private static final String AISLE = "minecraft:smooth_stone";
    private static final String DARK = "minecraft:gray_concrete";
    private static final String STEEL = "minecraft:polished_deepslate";
    private static final String BARRIER = "minecraft:barrier[waterlogged=false]";

    private StadiumPlan(ClubhousePlanner.Builder b) {
        super(b);
    }

    /** One of the seats: where its cushion lies, and which way one looks from it. */
    record Seat(double x, double y, double z, float yaw) {
    }

    static boolean is(Box box) {
        return box != null && box.sizeX() == SIZE_X && box.sizeY() == SIZE_Y && box.sizeZ() == SIZE_Z;
    }

    /** All of it a visitor may be seen in. */
    static Box inside(Box box) {
        return box;
    }

    /** Where the field lies. */
    static Place field(Box box) {
        return new Place(box.minX() + FIELD[0], box.minY() + GRASS, box.minZ() + FIELD[1], 0, 1);
    }

    /** Every seat, those one is taken to first at the front. */
    static List<Seat> seats(Box box) {
        List<Seat> out = new ArrayList<>();
        for (int z : SEAT_Z) {
            for (int x : SEAT_X) {
                out.add(new Seat(box.minX() + x + 0.5, box.minY() + floor(z) + 0.5, box.minZ() + z + 0.5, 180f));
            }
        }
        return out;
    }

    /** The top of the box's floor in that row. */
    static int floor(int z) {
        return z < BOX_Z1 ? LOW : HIGH;
    }

    /** Where one stands on getting up, when he is nowhere a visitor may walk. */
    static ClubhouseSite.Spot stand(Box box) {
        return new ClubhouseSite.Spot(box.minX() + 86.5, box.minY() + LOW, box.minZ() + 81.5, 180f);
    }

    /** May feet be there: in the box's two rows and the air over them? */
    static boolean walks(Box box, double x, double y, double z) {
        double i = x - box.minX();
        double j = y - box.minY();
        double k = z - box.minZ();
        return i > BOX_X0 && i < BOX_X1 + 1 && k > BOX_Z0 && k < BOX_Z2 + 1 && j >= LOW - 0.5 && j < HIGH + 3;
    }

    /** How far outside the turf a spot is (its column's middle), in blocks; less than 0 on it. */
    static double out(double x, double z) {
        double qx = Math.abs(x - MID_X) - (HALF_X - ROUND);
        double qz = Math.abs(z - MID_Z) - (HALF_Z - ROUND);
        return qx > 0 && qz > 0 ? Math.hypot(qx, qz) - ROUND : Math.max(qx, qz) - ROUND;
    }

    private static int ring(int i, int k) {
        return (int) Math.floor(out(i + 0.5, k + 0.5));
    }

    /** The top of the floor of a ring that has seats, or -1. */
    static int top(int ring) {
        return ring >= 1 && ring <= LOWER ? FIRST + ring - 1 : ring > STEP && ring < BACK ? SECOND + ring - STEP - 1 : -1;
    }

    static boolean inBox(int i, int k) {
        return i >= BOX_X0 && i <= BOX_X1 && k >= BOX_Z0 && k <= BOX_Z2;
    }

    static ClubhouseSite plan(Box box) {
        if (!is(box)) {
            throw new IllegalArgumentException("the stadium's box is " + SIZE_X + " x " + SIZE_Y + " x " + SIZE_Z);
        }
        ClubhousePlanner.Builder b = new ClubhousePlanner.Builder(box);
        StadiumPlan p = new StadiumPlan(b);
        p.bowl();
        p.box();
        p.board();
        for (int x : new int[]{13, 161}) {
            p.mast(x, 8, true);
            p.mast(x, 88, false);
        }
        p.lights();
        b.join();
        Plan plan = Plan.of(SLOT, ALGO, 0L, box, b.palette, b.ops, List.of(), List.of(), null,
                List.of("the stadium: " + box.describe(), "plan " + ALGO), 0);
        ClubhouseSite.Spot at = stand(box);
        return new ClubhouseSite(plan, List.of(at), List.of(), at, inside(box));
    }

    private void bowl() {
        for (int i = 0; i < SIZE_X; i++) {
            for (int k = 0; k < SIZE_Z; k++) {
                int r = ring(i, k);
                if (r <= 0) {
                    set(i, GRASS - 1, k, "minecraft:moss_block");
                }
                if (r == 0) { // the wall at the turf, with a white edge
                    set(i, GRASS, k, DARK);
                    set(i, GRASS + 1, k, WHITE);
                } else if (r == STEP) {
                    for (int j = FIRST + LOWER - 1; j < SECOND; j++) {
                        boolean lamp = j == SECOND - 3 && Math.floorMod(i + k, 6) == 0;
                        set(i, j, k, j == SECOND - 1 ? WHITE : lamp ? WARM : DARK);
                    }
                } else if (r == BACK) {
                    for (int j = SECOND + UPPER - 1; j < RIM; j++) {
                        set(i, j, k, j == RIM - 1 ? WHITE : DARK);
                    }
                } else if (top(r) > 0) {
                    set(i, top(r) - 1, k, aisle(i, k) ? AISLE : STEPS);
                }
            }
        }
    }

    /** The steps between two blocks of seats: on the straight sides every twelfth column. */
    static boolean aisle(int i, int k) {
        boolean far = k < 31;
        boolean near = k > 66;
        if (i >= 34 && i < 142 && far) {
            return Math.floorMod(i - 34, 12) == 11;
        }
        if (near && i >= 33 && i < 143) {
            return i < 88 ? Math.floorMod(i - 33, 12) == 0 : Math.floorMod(i - 95, 12) == 11;
        }
        return false;
    }

    /** Two rows of seats with a clear look over the whole field; nobody climbs out of it, for the air round it is shut. */
    private void box() {
        for (int i = BOX_X0; i <= BOX_X1; i++) {
            for (int k = BOX_Z0; k <= BOX_Z2; k++) {
                for (int j = GRASS; j < RIM; j++) {
                    set(i, j, k, AIR);
                }
                boolean side = i == BOX_X0 || i == BOX_X1;
                int floor = floor(k);
                if (k == BOX_Z0) {
                    for (int j = GRASS; j < LOW - 1; j++) { // a block lower than the floor: from the first row one sees the near side line
                        set(i, j, k, j == LOW - 2 ? WHITE : DARK);
                    }
                    for (int j = LOW - 1; j < HIGH + 4; j++) {
                        set(i, j, k, BARRIER);
                    }
                } else if (k == BOX_Z2) {
                    for (int j = HIGH - 2; j <= HIGH + 3; j++) {
                        set(i, j, k, side || j == HIGH + 3 ? WHITE : STEEL);
                    }
                } else if (side) {
                    for (int j = k == BOX_Z0 + 1 ? LOW - 2 : LOW - 1; j < floor; j++) {
                        set(i, j, k, WHITE);
                    }
                    for (int j = floor; j < HIGH + 4; j++) {
                        set(i, j, k, BARRIER);
                    }
                } else {
                    set(i, floor - 1, k, "minecraft:dark_oak_planks");
                    if (floor == HIGH) {
                        set(i, floor - 2, k, "minecraft:dark_oak_planks");
                    }
                }
            }
        }
        for (int z : SEAT_Z) {
            for (int x : SEAT_X) {
                set(x, floor(z), z, "minecraft:polished_deepslate_slab[type=bottom,waterlogged=false]");
            }
        }
        for (int x : new int[]{86, 89}) { // two steps up between the rows
            set(x, LOW, BOX_Z1 - 1, stairs("dark_oak", "south", false));
            set(x, LOW + 1, BOX_Z1, stairs("dark_oak", "south", false));
        }
        // the lit door back to the bar
        for (int leaf = 0; leaf < 2; leaf++) {
            for (int j = 0; j < 2; j++) {
                set(DOOR + leaf, HIGH + j, BOX_Z2, "minecraft:iron_door[facing=north,half=" + (j == 0 ? "lower" : "upper") + ",hinge="
                        + (leaf == 0 ? "right" : "left") + ",open=false,powered=false]");
            }
            set(DOOR + leaf, HIGH + 2, BOX_Z2, WARM);
        }
        for (int j = 0; j < 3; j++) {
            set(DOOR - 1, HIGH + j, BOX_Z2, WARM);
            set(DOOR + 2, HIGH + j, BOX_Z2, WARM);
        }
    }

    /** What the board hangs on. */
    private void board() {
        int x0 = (int) (FIELD[0] - BOARD_WIDE / 2) - 1;
        int x1 = (int) (FIELD[0] + BOARD_WIDE / 2);
        int k = (int) BOARD_Z - 1;
        int y1 = (int) Math.ceil(BOARD_FOOT + BOARD_HIGH);
        for (int i = x0; i <= x1; i++) {
            for (int j = RIM; j <= y1; j++) {
                set(i, j, k, i == x0 || i == x1 || j == RIM || j == y1 ? DARK : "minecraft:black_concrete");
            }
        }
        for (int i : new int[]{x0 + 4, x0 + 5, x1 - 5, x1 - 4}) {
            for (int j = GRASS; j < RIM; j++) {
                set(i, j, k, DARK);
            }
        }
    }

    /** A mast with a rack of lamps, looking to the field. */
    private void mast(int i, int k, boolean north) {
        int foot = RIM - 1;
        int top = SIZE_Y - 8;
        for (int j = foot; j <= top; j++) {
            set(i, j, k, DARK);
            set(i + 1, j, k, DARK);
        }
        int face = north ? k + 1 : k - 1;
        for (int a = -4; a <= 5; a++) {
            for (int j = top - 3; j <= top + 2; j++) {
                boolean frame = a == -4 || a == 5 || j == top - 3 || j == top + 2;
                set(i + a, j, k, DARK);
                set(i + a, j, face, frame ? DARK : "minecraft:pearlescent_froglight[axis=z]");
            }
        }
    }

    /** Lamps nobody sees, so that it is as bright by night as by day. */
    private void lights() {
        for (int i = 2; i < SIZE_X; i += 4) {
            for (int k = 2; k < SIZE_Z; k += 4) {
                int r = ring(i, k);
                int at = r < 0 ? GRASS + 2 : top(r) > 0 ? top(r) + 1 : r == STEP ? SECOND + 1 : -1;
                if (inBox(i, k)) {
                    at = k > BOX_Z0 && k < BOX_Z2 && i > BOX_X0 && i < BOX_X1 ? floor(k) + 2 : -1;
                }
                if (at > 0 && get(i, at, k).equals(AIR)) {
                    set(i, at, k, light(15));
                }
            }
        }
    }

    private static final String AIR = ClubhousePlanner.AIR;
}
