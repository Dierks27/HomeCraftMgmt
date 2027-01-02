package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.List;

/**
 * The stadium one goes to from the bar of the Parlor: a field as large as life, a yard a block, in a bowl of seats with round
 * corners, a wide board over the far side, four masts of light, and four boxes of seats for whoever comes ({@link Stand}): low at
 * midfield, high up over it, and among the people behind either goal.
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
    static final int ALGO = 2;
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

    // ---- the other boxes ---------------------------------------------------------------------------------------------------

    /** Behind the goals, a cut through the rows from {@code z} to {@code z}: two rows of people sit before it, then its front edge (a ring), its seats, a way, its back wall. */
    static final int END_Z0 = 43;
    static final int END_Z1 = 53;
    static final int END_FRONT = 3;
    static final int END_SEATS = 4;
    static final int END_BACK = 6;
    static final int END_FLOOR = 10;
    private static final int[] END_SEAT_Z = {49, 50, 47, 46, 52, 44};
    private static final int END_DOOR = 48;
    /** High up: a box on the wall behind the near side's last row. Its side walls, its front (only air, shut), its seats and its back wall, its floor. */
    static final int TOP_X0 = 81;
    static final int TOP_X1 = 94;
    static final int TOP_Z0 = 89;
    static final int TOP_SEATS = 90;
    static final int TOP_Z1 = 93;
    static final int TOP_FLOOR = RIM + 1;

    /** Where one may sit: one click after the other, in this order. {@code yaw}, {@code pitch}: how he looks at the field from there. */
    enum Stand {
        LOW("&bMidfield, close to the grass", 180f, 6f),
        HIGH("&bHigh up over midfield", 180f, 27f),
        LEFT("&bBehind the left goal", -90f, 7f),
        RIGHT("&bBehind the right goal", 90f, 7f);

        final String words;
        final float yaw;
        final float pitch;

        Stand(String words, float yaw, float pitch) {
            this.words = words;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        /** The way to the field, one block long. */
        org.bukkit.util.Vector ahead() {
            double a = Math.toRadians(yaw);
            return new org.bukkit.util.Vector(-Math.sin(a), 0, Math.cos(a));
        }

        Stand next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** What was written down once; the seat at midfield for anything else. */
        static Stand of(String word) {
            for (Stand s : values()) {
                if (s.name().equalsIgnoreCase(word)) {
                    return s;
                }
            }
            return LOW;
        }
    }

    /** The board: the middle of its face, its size. */
    static final double BOARD_Z = 2.1;
    static final double BOARD_WIDE = 44;
    static final double BOARD_HIGH = 9.6;
    static final double BOARD_FOOT = RIM + 0.6;

    private static final String STEPS = "minecraft:light_gray_concrete";
    private static final String AISLE = "minecraft:smooth_stone";
    private static final String DARK = "minecraft:gray_concrete";
    private static final String STEEL = "minecraft:polished_deepslate";
    private static final String PLANKS = "minecraft:dark_oak_planks";
    private static final String SLAB = "minecraft:polished_deepslate_slab[type=bottom,waterlogged=false]";
    private static final String BARRIER = "minecraft:barrier[waterlogged=false]";

    private StadiumPlan(ClubhousePlanner.Builder b) {
        super(b);
    }

    /** One of the seats: where its cushion lies, and which way one looks from it. */
    record Seat(Stand stand, double x, double y, double z, float yaw) {
    }

    /** The column of a ring behind that goal. */
    private static int end(Stand s, int ring) {
        return s == Stand.LEFT ? 19 - ring : 156 + ring;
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
                out.add(seat(box, Stand.LOW, x, floor(z), z));
            }
        }
        for (int x : SEAT_X) {
            out.add(seat(box, Stand.HIGH, x, TOP_FLOOR, TOP_SEATS));
        }
        for (Stand s : List.of(Stand.LEFT, Stand.RIGHT)) {
            for (int z : END_SEAT_Z) {
                out.add(seat(box, s, end(s, END_SEATS), END_FLOOR, z));
            }
        }
        return out;
    }

    private static Seat seat(Box box, Stand s, int i, int floor, int k) {
        return new Seat(s, box.minX() + i + 0.5, box.minY() + floor + 0.5, box.minZ() + k + 0.5, s.yaw);
    }

    /** The middle of each lit door's foot, at the face of its wall. */
    static ClubhouseSite.Spot door(Box box, Stand s) {
        double x = box.minX();
        double y = box.minY();
        double z = box.minZ();
        return switch (s) {
            case LOW -> new ClubhouseSite.Spot(x + DOOR + 1, y + HIGH, z + BOX_Z2, 180f);
            case HIGH -> new ClubhouseSite.Spot(x + DOOR + 1, y + TOP_FLOOR, z + TOP_Z1, 180f);
            case LEFT -> new ClubhouseSite.Spot(x + end(s, END_BACK) + 1, y + END_FLOOR, z + END_DOOR + 1, s.yaw);
            case RIGHT -> new ClubhouseSite.Spot(x + end(s, END_BACK), y + END_FLOOR, z + END_DOOR + 1, s.yaw);
        };
    }

    /** The top of the box's floor in that row. */
    static int floor(int z) {
        return z < BOX_Z1 ? LOW : HIGH;
    }

    /** Where one stands in each of them when every seat is taken. */
    static ClubhouseSite.Spot stand(Box box, Stand s) {
        return switch (s) {
            case LOW -> new ClubhouseSite.Spot(box.minX() + 86.5, box.minY() + LOW, box.minZ() + 81.5, s.yaw);
            case HIGH -> new ClubhouseSite.Spot(box.minX() + 88, box.minY() + TOP_FLOOR, box.minZ() + TOP_SEATS + 1.5, s.yaw);
            case LEFT, RIGHT -> new ClubhouseSite.Spot(box.minX() + end(s, END_SEATS + 1) + 0.5, box.minY() + END_FLOOR, box.minZ() + 48.5, s.yaw);
        };
    }

    static ClubhouseSite.Spot stand(Box box) {
        return stand(box, Stand.LOW);
    }

    /** Which box feet are in, or null: they are in none. */
    static Stand where(Box box, double x, double y, double z) {
        double i = x - box.minX();
        double j = y - box.minY();
        double k = z - box.minZ();
        if (i > BOX_X0 && i < BOX_X1 + 1 && k > BOX_Z0 && k < BOX_Z2 + 1 && j >= LOW - 0.5 && j < HIGH + 3) {
            return Stand.LOW;
        }
        if (i > TOP_X0 && i < TOP_X1 + 1 && k > TOP_Z0 && k < TOP_Z1 + 1 && j >= TOP_FLOOR - 0.5 && j < TOP_FLOOR + 3) {
            return Stand.HIGH;
        }
        if (k > END_Z0 && k < END_Z1 + 1 && j >= END_FLOOR - 0.5 && j < END_FLOOR + 3) {
            for (Stand s : List.of(Stand.LEFT, Stand.RIGHT)) {
                if (i > Math.min(end(s, END_FRONT), end(s, END_BACK)) && i < Math.max(end(s, END_FRONT), end(s, END_BACK)) + 1) {
                    return s;
                }
            }
        }
        return null;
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

    /** Is that column cut out of the rows for one of the boxes behind the goals? */
    static boolean inEnd(int i, int k) {
        int r = ring(i, k);
        return k >= END_Z0 && k <= END_Z1 && r >= END_FRONT && r <= END_BACK;
    }

    static ClubhouseSite plan(Box box) {
        if (!is(box)) {
            throw new IllegalArgumentException("the stadium's box is " + SIZE_X + " x " + SIZE_Y + " x " + SIZE_Z);
        }
        ClubhousePlanner.Builder b = new ClubhousePlanner.Builder(box);
        StadiumPlan p = new StadiumPlan(b);
        p.bowl();
        p.box();
        p.behind(Stand.LEFT);
        p.behind(Stand.RIGHT);
        p.high();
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
                    set(i, floor - 1, k, PLANKS);
                    if (floor == HIGH) {
                        set(i, floor - 2, k, PLANKS);
                    }
                }
            }
        }
        for (int z : SEAT_Z) {
            for (int x : SEAT_X) {
                set(x, floor(z), z, SLAB);
            }
        }
        for (int x : new int[]{86, 89}) { // two steps up between the rows
            set(x, LOW, BOX_Z1 - 1, stairs("dark_oak", "south", false));
            set(x, LOW + 1, BOX_Z1, stairs("dark_oak", "south", false));
        }
        door(HIGH, (along, j, b) -> set(DOOR + along, j, BOX_Z2, b), "north");
    }

    private interface OnWall {
        void set(int along, int y, String block);
    }

    /** The lit door back to the bar, two leaves wide. {@code along}: steps to the right for whoever comes out of it. */
    private void door(int floor, OnWall on, String facing) {
        for (int leaf = 0; leaf < 2; leaf++) {
            for (int j = 0; j < 2; j++) {
                on.set(leaf, floor + j, "minecraft:iron_door[facing=" + facing + ",half=" + (j == 0 ? "lower" : "upper") + ",hinge="
                        + (leaf == 0 ? "right" : "left") + ",open=false,powered=false]");
            }
            on.set(leaf, floor + 2, WARM);
        }
        for (int j = 0; j < 3; j++) {
            on.set(-1, floor + j, WARM);
            on.set(2, floor + j, WARM);
        }
    }

    /** One row of seats behind a goal, a little over the heads of the two rows before it, and a way behind it. */
    private void behind(Stand s) {
        for (int k = END_Z0; k <= END_Z1; k++) {
            boolean side = k == END_Z0 || k == END_Z1;
            for (int r = END_FRONT; r <= END_BACK; r++) {
                int i = end(s, r);
                for (int j = top(r); j < END_FLOOR + 6; j++) {
                    set(i, j, k, AIR);
                }
                if (r == END_BACK) {
                    for (int j = END_FLOOR - 2; j <= END_FLOOR + 3; j++) { // under the door too, or one sees the sky there
                        set(i, j, k, side || j == END_FLOOR + 3 ? WHITE : STEEL);
                    }
                    continue;
                }
                boolean front = r == END_FRONT; // a block lower than the floor: over it one sees the end line
                for (int j = top(r); j < END_FLOOR - 1; j++) {
                    set(i, j, k, front || side ? WHITE : DARK);
                }
                if (!front) {
                    set(i, END_FLOOR - 1, k, side ? WHITE : PLANKS);
                }
                for (int j = front ? END_FLOOR - 1 : END_FLOOR; side || front ? j < END_FLOOR + 4 : false; j++) {
                    set(i, j, k, BARRIER);
                }
            }
        }
        for (int k : END_SEAT_Z) {
            set(end(s, END_SEATS), END_FLOOR, k, SLAB);
        }
        int wall = end(s, END_BACK);
        boolean left = s == Stand.LEFT;
        door(END_FLOOR, (along, j, b) -> set(wall, j, left ? END_DOOR + along : END_DOOR + 1 - along, b), left ? "east" : "west");
        for (int k : new int[]{END_Z0 + 2, 48, END_Z1 - 2}) {
            set(end(s, END_SEATS + 1), END_FLOOR + 2, k, light(15));
        }
    }

    /** One row of seats under a roof, on the wall behind the near side's last row: from up there one sees how they line up. */
    private void high() {
        int f = TOP_FLOOR;
        for (int i = TOP_X0; i <= TOP_X1; i++) {
            boolean side = i == TOP_X0 || i == TOP_X1;
            for (int k = TOP_Z0; k <= TOP_Z1 + 1; k++) {
                if (k >= TOP_SEATS) {
                    set(i, f - 1, k, side || k > TOP_Z1 ? WHITE : PLANKS);
                }
                for (int j = f; j < f + 5 && k <= TOP_Z1; j++) {
                    boolean wall = k == TOP_Z1 || side && k == TOP_Z1 - 1;
                    set(i, j, k, wall ? j == f + 4 ? WHITE : STEEL : side || k == TOP_Z0 ? BARRIER : AIR);
                }
                set(i, f + 5, k, k == TOP_Z0 || side ? WHITE : DARK);
            }
        }
        for (int i : SEAT_X) {
            set(i, f, TOP_SEATS, SLAB);
        }
        door(f, (along, j, b) -> set(DOOR + along, j, TOP_Z1, b), "north");
        for (int i : new int[]{TOP_X0 + 3, 88, TOP_X1 - 3}) {
            set(i, f + 2, TOP_SEATS + 1, light(15));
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
                if (inEnd(i, k)) {
                    continue; // they have their own
                }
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
