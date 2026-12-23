package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan 19 (0.69.0), the trophy hall made over (the owner: "that trophy room looks really rough still"): a white hall
 * with one great line down its middle. Plan 21 opened it up (the owner: "make the door into the trophy room in the
 * center of the room and take the podium and move that to the other side. So it's not just sitting right in the
 * middle"): the tiny door is in the middle of the east wall, so one steps out under the dome, onto a round rug with a big
 * gold star and nothing else. To the right a red runner leads between the records, each under an arch of its own with
 * its own colour, to the podium against the north wall: one white stage, a velvet wall behind it, a big number at each
 * place, a champion's arch over 1st, a record in the corner on either side. To the left are the visitor's own trophies on
 * their lit ledges round their big gold cup on its plinth, a sun rising over it at the end of the hall.
 *
 * <p><b>One hall, two ceilings.</b> {@link Form#dome}: the middle is a rotunda, eight-sided, open {@value
 * #DOME_TOP} blocks up to a glass dome that goes from blue to white to gold, a chandelier high over the star, and
 * either half has a glass vault. It needs {@value #DOME_ROWS} rows over the hall. Without them (they are another's, or
 * the room keeps its old height) the same hall has a low ceiling of coloured glass in the row its glass roof always had,
 * hung with lanterns on short beams.
 *
 * <p><b>The places.</b> All numbers here are the hall's own: {@code u} 0 to 15 across from its west wall, {@code h} over
 * its floor (1 is the first row of air), {@code z} the box's row. Everything mirrors about u 8.0 but what the door
 * takes: the west wall has a bench of four and a ledge of seven places across from it, the east wall a bench of two, the
 * door and a ledge of six. A room the owner saved keeps its own hall, so it keeps that hall's places too
 * ({@link ClubhousePlanner.Hall}).
 *
 * <p>Pure, as the planner is. What is drawn by displays ({@link #decor}: thin gold edges, stars) only adds to it: the
 * hall is whole without them.
 */
final class TrophyHall {

    /** Where the hall is: its west wall (x) and its floor (y) in the box, its ceiling, and whether its walls see the sky. */
    record Form(int x0, int floor, boolean dome, boolean sky) {

        /** The hall's form in {@code box} (a grown wing's). */
        static Form of(Box box) {
            int[] at = ClubhousePlanner.hallAt(box);
            return new Form(at[0], at[1], ClubhousePlanner.domed(box), ClubhousePlanner.high(box));
        }
    }

    /** The first and last rows (walls), the rows of air at the walls, and the row of the low ceiling. */
    static final int Z0 = ClubhousePlanner.MAIN_Z;
    static final int Z1 = Z0 + ClubhousePlanner.ANNEX_Z - 1;
    static final int LAST = 15;
    static final int WALLS = 5;
    static final int CEILING = WALLS + 1;
    /** The dome's top row over the hall's floor, and how many rows more than the low hall it takes. */
    static final int DOME_TOP = 15;
    static final int DOME_ROWS = DOME_TOP - CEILING;
    /** The dome's middle row, the podium's (its back to the north wall), and the door's, in the east wall. */
    static final int DOME_Z = Z0 + 16;
    static final int STAGE_Z = ClubhousePlanner.HALL_PODIUM_Z;
    static final int DOOR_Z = DOME_Z;
    /**
     * The records: one in either corner beside the podium (its row, facing the hall), three along either wall (each its
     * first row, the cup's; its head the row after), and the pillars' rows round those.
     */
    static final int CORNER_Z = Z0 + 1;
    static final int[] RECORD_Z = {Z0 + 4, Z0 + 7, Z0 + 10};
    static final int[] RECORD_PILLAR_Z = {Z0 + 3, Z0 + 6, Z0 + 9, Z0 + 12};
    /** Each record's own colour, west wall then east, from the podium (so a child can say "mine is the pink one"). */
    static final String[] RECORD_COLOURS = {"red", "orange", "white", "lime", "pink", "magenta", "purple",
            "light_blue"};
    /** The window seats' rows: four across from the door, two beside it. */
    static final int[] SEAT_WEST_Z = {Z0 + 13, Z0 + 14, Z0 + 15, Z0 + 16};
    static final int[] SEAT_EAST_Z = {Z0 + 13, Z0 + 14};
    /** The ledges' first rows (west, east), and their pilasters. */
    static final int[] LEDGE_Z = {Z0 + 17, Z0 + 18};
    static final int[] LEDGE_PILLAR_Z = {Z0 + 20, Z0 + 24, Z0 + 28};
    /** The big cup's plinth: its four pillars' first row. */
    static final int CUP_Z = Z0 + 23;
    /** The sunrise's middle over the floor: just over the upper ledge. */
    static final double SUN_H = 5.3;
    /** The low ceiling's short beams. */
    static final int[] BEAM_Z = {Z0 + 6, Z0 + 12, Z0 + 20, Z0 + 28};
    /** The dome's round rug: as far as this from its middle. */
    static final double RUG_R = 4.9;

    static final String QUARTZ = ClubhousePlanner.MARBLE_WHITE;
    static final String PILLAR = ClubhousePlanner.PEDESTAL;
    static final String CHISELED = "minecraft:chiseled_quartz_block";
    static final String GOLD = ClubhousePlanner.GOLD;
    static final String OAK = ClubhousePlanner.PLANKS;
    static final String DEEP = "minecraft:blue_concrete";
    static final String VELVET = "minecraft:blue_wool";
    static final String CLEAR = ClubhousePlanner.ROOF_GLASS;
    static final String WARM = ClubhousePlanner.ALCOVE;
    static final String GLOW = "minecraft:shroomlight";
    static final String LEDGE = ClubhousePlanner.LEDGE_SLAB;
    static final String HANGING = ClubhousePlanner.HANGING;
    static final String CHAIN = ClubhousePlanner.CHAIN;
    static final String STEP = "minecraft:smooth_quartz_slab[type=bottom,waterlogged=false]";
    /** Before the silver step: copper's is copper; there is no iron slab. */
    static final String SILVER_STEP = "minecraft:smooth_stone_slab[type=bottom,waterlogged=false]";

    private final Form form;
    private final Map<Long, String> b = new LinkedHashMap<>();

    private TrophyHall(Form form) {
        this.form = form;
    }

    /** Build the hall into {@code out} over the floor that is there already (its lights are the ceiling's below). */
    static void build(ClubhousePlanner.Builder out) {
        Form f = Form.of(out.box);
        TrophyHall hall = new TrophyHall(f);
        hall.make();
        int top = f.dome() ? DOME_TOP : CEILING;
        for (int u = 0; u <= LAST; u++) {
            for (int z = Z0; z <= Z1; z++) {
                for (int h = 1; h <= top; h++) {
                    out.set(f.x0() + u, f.floor() + h, z, hall.get(u, h, z));
                }
            }
        }
        for (int z : SEAT_WEST_Z) {
            out.seat(f.x0() + 1, f.floor() + 1, z, hall.get(1, 1, z), "RED");
        }
        for (int z : SEAT_EAST_Z) {
            out.seat(f.x0() + LAST - 1, f.floor() + 1, z, hall.get(LAST - 1, 1, z), "RED");
        }
    }

    private void make() {
        shell();
        carpet();
        records();
        seats();
        ledges();
        entrance();
        stage();
        bigCup();
        if (form.dome()) {
            vaults();
            rotunda();
        } else {
            lowCeiling();
        }
        stairCorners();
    }

    // ---- the blocks' own words ---------------------------------------------------------------------------

    private void set(int u, int h, int z, String block) {
        if (block == null) {
            b.remove(ClubhousePlanner.Builder.key(u, h, z));
        } else {
            b.put(ClubhousePlanner.Builder.key(u, h, z), block);
        }
    }

    private String get(int u, int h, int z) {
        return b.getOrDefault(ClubhousePlanner.Builder.key(u, h, z), ClubhousePlanner.AIR);
    }

    /** The same either side of the middle line: what faces west on one side faces east on the other. */
    private void both(int u, int h, int z, String block) {
        set(u, h, z, block);
        set(LAST - u, h, z, block == null ? null : block.contains("facing=west") ? block.replace("facing=west",
                "facing=east") : block.replace("facing=east", "facing=west"));
    }

    static String stairs(String kind, String facing, boolean top) {
        return "minecraft:" + kind + "_stairs[facing=" + facing + ",half=" + (top ? "top" : "bottom")
                + ",shape=straight,waterlogged=false]";
    }

    /** White stairs, upside down for an arch's shoulder. */
    private static String shoulder(String facing) {
        return stairs("smooth_quartz", facing, true);
    }

    private static String step(String facing) {
        return stairs("smooth_quartz", facing, false);
    }

    private static String glass(String colour) {
        return "minecraft:" + colour + "_stained_glass";
    }

    private static String carpet(String colour) {
        return "minecraft:" + colour + "_carpet";
    }

    private static String banner(String colour, String facing) {
        return "minecraft:" + colour + "_wall_banner[facing=" + facing + "]";
    }

    private static String light(int level) {
        return "minecraft:light[level=" + level + ",waterlogged=false]";
    }

    /**
     * What the records and the cups stand before: deep blue glass where the wall sees the sky (it glows by day, and from
     * outside by night), deep blue wall where a room is behind it.
     */
    private String bay() {
        return form.sky() ? glass("blue") : DEEP;
    }

    /** How far a column is from the middle line, in cells (0.5 at the least). */
    private static double off(int u) {
        return Math.abs(u - 7.5);
    }

    // ---- the hall ----------------------------------------------------------------------------------------

    /** The walls: a dark-oak foot and corner posts (the house's own wood), white over it. */
    private void shell() {
        for (int u = 0; u <= LAST; u++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean side = u == 0 || u == LAST;
                boolean end = z == Z0 || z == Z1;
                if (!side && !end) {
                    continue;
                }
                for (int h = 1; h <= WALLS; h++) {
                    set(u, h, z, side && end ? ClubhousePlanner.log("y") : h == 1 ? OAK : QUARTZ);
                }
            }
        }
    }

    /**
     * The carpet: soft white and grey squares; under the dome a round rug, blue in a gold ring, its big star laid on it
     * ({@link #decor}); the red runner between gold edges comes to it from the podium's own rug, from the door and
     * from the big cup's, red round its plinth in a gold ring.
     */
    private void carpet() {
        for (int u = 1; u < LAST; u++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                String c = (u + z) % 2 == 0 ? "white" : "light_gray";
                if (z < DOME_Z && off(u) < 3) {
                    c = off(u) < 2 ? "red" : "yellow";
                }
                if (u > 8 && Math.abs(z - DOOR_Z) <= 1) {
                    c = z == DOOR_Z ? "red" : "yellow";
                }
                int rug = z < DOME_Z ? rug(off(u), z - STAGE_Z, 6, 4, 8) : rug(off(u), Math.abs(z - (CUP_Z + 0.5)),
                        4.5, 3.5, 8);
                if (rug > 0) {
                    c = rug == 2 || off(u) < 2 && z < CUP_Z ? "red" : "yellow"; // the runner goes right on, both ways
                }
                double r = Math.hypot(off(u), z - DOME_Z);
                if (r < RUG_R) {
                    c = r < RUG_R - 1 ? "blue" : off(u) < 2 || z == DOOR_Z && u > 8 ? "red" : "yellow";
                }
                set(u, 1, z, carpet(c));
            }
        }
    }

    /** An eight-sided rug: 0 outside it, 1 its gold ring, 2 its red. */
    private static int rug(double dx, double dz, double w, double d, double cut) {
        if (dx > w || dz > d || dx + dz > cut) {
            return 0;
        }
        return dx > w - 1 || dz > d - 1 || dx + dz > cut - 1.4 ? 1 : 2;
    }

    /** The middle of the east wall: the little door in a white portal with gold caps, under the dome's tall window. */
    private void entrance() {
        int w = LAST - 1;
        for (int z = DOOR_Z - 1; z <= DOOR_Z + 1; z += 2) {
            set(w, 1, z, CHISELED);
            set(w, 2, z, PILLAR);
            set(w, 3, z, PILLAR);
            set(w, 4, z, GOLD);
            for (int h = 2; h <= 4; h++) {
                set(LAST, h, z, PILLAR);
            }
        }
        set(w, 4, DOOR_Z, QUARTZ);
        set(LAST, 1, DOOR_Z, OAK);
        set(LAST, 2, DOOR_Z, OAK);
        set(LAST, 3, DOOR_Z, bay());
    }

    /**
     * Eight records, four a side: each pair under its own arch on deep blue, a pillar with a gold cap between; the first
     * of either side in the corner by the podium, facing the hall.
     */
    private void records() {
        for (int z : RECORD_PILLAR_Z) {
            both(1, 1, z, CHISELED);
            both(1, 2, z, PILLAR);
            both(1, 3, z, PILLAR);
            both(1, 4, z, GOLD);
            both(1, 5, z, QUARTZ);
            for (int h = 2; h <= 4; h++) {
                both(0, h, z, PILLAR);
            }
        }
        for (int n = 0; n < RECORD_Z.length; n++) {
            int z = RECORD_Z[n];
            for (int k = z; k <= z + 1; k++) {
                both(1, 1, k, PILLAR);
                for (int h = 2; h <= 4; h++) {
                    both(0, h, k, bay());
                }
                both(1, 5, k, shoulder(k == z ? "north" : "south"));
                set(1, 4, k, banner(RECORD_COLOURS[n + 1], "east"));
                set(LAST - 1, 4, k, banner(RECORD_COLOURS[n + 5], "west"));
            }
            both(2, 4, z, light(15)); // no lamp to see: the record is lit from the front
        }
        for (int u = 1; u <= 2; u++) {
            both(u, 1, CORNER_Z, PILLAR);
            for (int h = 2; h <= 4; h++) {
                both(u, h, Z0, bay());
            }
            both(u, 5, CORNER_Z, shoulder(u == 1 ? "west" : "east"));
            set(u, 4, CORNER_Z, banner(RECORD_COLOURS[0], "south"));
            set(LAST - u, 4, CORNER_Z, banner(RECORD_COLOURS[4], "south"));
        }
        both(2, 4, CORNER_Z + 1, light(15));
    }

    /** The benches, a window (or books) behind each seat: they look across the star, with the podium to one side. */
    private void seats() {
        for (int z : SEAT_WEST_Z) {
            seat(1, 0, z, "west");
        }
        for (int z : SEAT_EAST_Z) {
            seat(LAST - 1, LAST, z, "east");
        }
    }

    private void seat(int u, int wall, int z, String back) {
        set(u, 1, z, ClubhousePlanner.chair(back));
        for (int h = 2; h <= 4; h++) {
            set(wall, h, z, form.sky() ? CLEAR : ClubhousePlanner.BOOKS);
        }
    }

    /** The visitor's own trophies: two rows of ledges round three walls, lit, on deep blue, over a white foot. */
    private void ledges() {
        for (int side = 0; side < 2; side++) {
            int u = side == 0 ? 1 : LAST - 1;
            for (int z = LEDGE_Z[side]; z < Z1 - 1; z++) {
                // the west one begins with a pilaster, the east one at the portal
                boolean pillar = side == 0 && z == LEDGE_Z[side] || in(LEDGE_PILLAR_Z, z);
                for (int h = 2; h <= 4; h++) {
                    set(side == 0 ? 0 : LAST, h, z, pillar ? PILLAR : bay());
                }
                set(u, 1, z, pillar ? CHISELED : QUARTZ);
                for (int h : new int[]{2, 4}) {
                    set(u, h, z, LEDGE);
                    if (z % 2 == 0) {
                        set(u, h + 1, z, light(13)); // between the cups
                    }
                }
            }
        }
        for (int h : new int[]{2, 4}) {
            for (int u = 2; u <= LAST - 2; u++) {
                set(u, h, Z1 - 1, LEDGE);
            }
            both(1, h + 1, Z1 - 1, light(13));
        }
        for (int u = 1; u < 8; u++) { // two pairs of jewels in the foot, by the big cup
            both(u, 1, Z1 - 1, u == 3 ? "minecraft:lapis_block" : u == 5 ? "minecraft:amethyst_block" : u % 2 == 0
                    ? CHISELED : QUARTZ);
        }
        for (int u = 3; u <= LAST - 3; u++) {
            for (int h = 2; h <= 4; h++) {
                set(u, h, Z1, bay());
            }
            set(u, WALLS, Z1, sunrise(u, WALLS)); // the sun comes up over the upper ledge
        }
    }

    private static boolean in(int[] values, int v) {
        for (int x : values) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    /**
     * A sun half risen over the upper ledge, in rings: the sun and the glow round it are lamps, so it shines by night
     * too; the sky is glass, from pink to blue.
     */
    private static String sunrise(int u, int h) {
        double r = Math.hypot(off(u), h - SUN_H);
        return r < 1.75 ? WARM : r < 2.7 ? GLOW : r < 3.8 ? glass("pink") : r < 4.8
                ? glass("magenta") : r < 5.8 ? glass("purple") : glass("light_blue");
    }

    /**
     * The stage, its back to the north wall: one step across its whole front (each place's own metal before it), stairs up
     * to the gold either side of it, a lamp at each end. Behind it a wall of deep blue velvet between white pillars, four
     * high behind 2nd and 3rd (a silver cup is white: it needs the blue), the champion's arch in its middle. The gold is
     * two blocks deep, so nobody steps back off it into a hole; behind that is the hall's own wall, velvet too there.
     */
    private void stage() {
        int z = STAGE_Z;
        for (int u = 3; u <= LAST - 3; u++) {
            set(u, 1, z + 1, STEP);
        }
        both(6, 1, z + 1, step("north")); // up to 1st with no jump: half a block at a time, from the front
        both(3, 1, z, CHISELED);
        both(3, 2, z, ClubhousePlanner.STANDING);
        both(6, 1, z, QUARTZ);
        both(6, 2, z, step("north"));
        for (int k = z - 1; k <= z; k++) {
            both(7, 1, k, CHISELED);
            both(7, 2, k, GOLD);
        }
        for (int u = 4; u <= 5; u++) { // the champion's right hand is 2nd's side
            set(u, 1, z, ClubhousePlanner.IRON);
            set(u, 1, z + 1, SILVER_STEP);
            set(LAST - u, 1, z, ClubhousePlanner.COPPER_STEP);
            set(LAST - u, 1, z + 1, ClubhousePlanner.COPPER_STEP);
            both(u, 1, z - 1, QUARTZ);
            for (int h = 2; h <= 4; h++) {
                both(u, h, z - 1, VELVET);
            }
            both(u, 5, z - 1, STEP);
        }
        for (int h = 1; h <= 5; h++) {
            both(3, h, z - 1, h == 1 ? CHISELED : h == 5 ? GOLD : PILLAR);
        }
        int top = form.dome() ? 6 : WALLS; // the row of the arch's gold caps
        for (int h = 1; h <= top; h++) {
            both(6, h, z - 1, h == 1 ? CHISELED : h == top ? GOLD : PILLAR);
            if (h > 1 && h <= WALLS) {
                both(7, h, z - 2, VELVET);
            }
            if (h > 2) {
                both(7, h, z - 1, light(15));
            }
        }
        both(6, 4, z, banner("red", "south"));
        if (form.dome()) { // the low ceiling is the arch's own top there
            both(7, top, z - 1, shoulder("west"));
            both(6, top + 1, z - 1, step("east"));
            both(7, top + 1, z - 1, GOLD);
        }
    }

    /**
     * The big gold cup's plinth: four pillars, gold round their top and foot ({@link #decor}). It had steps all round, and
     * a column stood either side of it: without them there are five blocks to walk on every side of it.
     */
    private void bigCup() {
        for (int z = CUP_Z; z <= CUP_Z + 1; z++) {
            both(7, 1, z, PILLAR);
        }
    }

    // ---- the low ceiling ---------------------------------------------------------------------------------

    /**
     * The low ceiling, in the row the glass roof had: glass from deep blue by the walls to white over the middle (glass
     * all of it, so nothing can stand on the roof), and short beams out from the walls with a lantern under each gold
     * end. Nothing is over the middle.
     */
    private void lowCeiling() {
        for (int u = 0; u <= LAST; u++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean edge = u == 0 || u == LAST || z == Z0 || z == Z1;
                double d = off(u);
                set(u, CEILING, z, glass(edge || d < 3 ? "white" : d < 5 ? "light_blue"
                        : "blue"));
            }
        }
        for (int z : BEAM_Z) {
            both(1, WALLS, z, z < DOME_Z ? QUARTZ : LEDGE); // over the ledges a slab: a cup's icon hangs under it
            both(2, WALLS, z, ClubhousePlanner.log("x"));
            both(3, WALLS, z, GOLD);
            both(3, WALLS - 1, z, HANGING);
        }
    }

    // ---- the dome ----------------------------------------------------------------------------------------

    /** Whether a column is inside the rotunda's eight sides (14 x 13). */
    static boolean inside(int u, int z) {
        double dz = Math.abs(z - DOME_Z);
        return off(u) <= 6.5 && dz <= 6 && off(u) + dz <= 9.5;
    }

    private static boolean drum(int u, int z) {
        if (inside(u, z)) {
            return false;
        }
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                if (inside(u + i, z + k)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The row of the glass vault over a column: low at the walls, {@code 9} along the middle. */
    static int vault(int u) {
        return off(u) > 6 ? 6 : off(u) > 4 ? 7 : off(u) > 2 ? 8 : 9;
    }

    /**
     * The front and the back half's roofs: vaults of the dome's own glass, deep blue at the walls to white along the
     * middle, on white ribs with gold keystones, the sunrise in each end.
     */
    private void vaults() {
        for (int u = 0; u <= LAST; u++) {
            for (int z = Z0; z <= Z1; z++) {
                if (Math.abs(z - DOME_Z) <= 7) {
                    continue;
                }
                int h = vault(u);
                boolean end = z == Z0 || z == Z1;
                set(u, h, z, rib(z) && off(u) < 1 ? GOLD : end || rib(z) || off(u) == 7.5 ? QUARTZ : glass(off(u) > 4
                        ? "blue" : off(u) > 2 ? "light_blue" : "white"));
                for (int j = CEILING; j < h && end; j++) {
                    set(u, j, z, sunrise(u, j));
                }
            }
        }
        // the great arches' feet hang free: a column under each stood in the way round the big cup, left one block to the
        // records, and hid 3rd's step from whoever stands at the door
        both(3, 5, DOME_Z + 7, GOLD); // (the one toward the podium has its gold in the corner's ceiling)
        for (int z : new int[]{Z0 + 2, Z0 + 6, DOME_Z + 9, Z1 - 2}) { // lamps nobody sees: the vaults by night
            both(7, 8, z, light(15));
        }
        both(4, 4, Z0 + 6, HANGING); // none in the south half: they would hang before the sunrise
        for (int h = 5; h <= 7; h++) {
            both(4, h, Z0 + 6, CHAIN);
        }
    }

    private static boolean rib(int z) {
        return z == Z0 + 6 || z == Z0 + 28;
    }

    /**
     * The rotunda over the star: its drum (a tall window to either side, gold-capped piers, a pillar in each white
     * corner), the two great arches, and the dome.
     */
    private void rotunda() {
        for (int u = 0; u <= LAST; u++) {
            for (int z = DOME_Z - 7; z <= DOME_Z + 7; z++) {
                double dx = off(u);
                double dz = Math.abs(z - DOME_Z);
                boolean arch = dz == 7 && dx < 4;
                boolean wall = u == 0 || u == LAST;
                boolean back = z > DOME_Z; // there the ledges' upper cups stand in the walls' top row: it stays open
                if (!inside(u, z) && !wall && !arch) {
                    if (!back) {
                        set(u, WALLS, z, dz == 7 && dx == 4.5 ? GOLD : QUARTZ); // the corners' own low ceiling
                    } else if (dz == 7 && dx == 3.5) {
                        set(u, WALLS, z, shoulder(u < 8 ? "west" : "east")); // out from the arch's foot
                    }
                    if (back) {
                        set(u, CEILING, z, QUARTZ);
                    }
                    for (int h = CEILING; dz == 7 && h <= vault(u); h++) {
                        set(u, h, z, QUARTZ); // the vault's end, down to it
                    }
                }
                if (!drum(u, z)) {
                    continue;
                }
                boolean pier = dz == 7 && dx > 3 || dx > 7 && dz >= 3;
                boolean window = dx > 7 && !pier;
                boolean pillar = dx == 5.5 && dz == 5; // in the middle of a corner
                for (int h = CEILING; h <= CEILING + 4; h++) {
                    boolean crown = h == CEILING + 4;
                    boolean lamp = crown && (dz == 0 || dx < 1 || pillar);
                    String s = crown ? pier ? GOLD : lamp ? WARM : QUARTZ : window ? CLEAR : pillar && h == CEILING + 3
                            ? GOLD : pier || pillar ? PILLAR : QUARTZ;
                    if (arch) { // open up to either half's vault
                        int v = vault(u);
                        s = h < v ? null : crown ? s : QUARTZ;
                        if (h == v - 1 && (dx == 3.5 || dx == 1.5)) {
                            s = shoulder(u < 8 ? "west" : "east");
                        }
                    }
                    set(u, h, z, s);
                }
            }
        }
        double[] r = {7.9, 6.9, 5.8, 4.3, 2.4, -1};
        String[] ring = {glass("blue"), glass("light_blue"), glass("white"), glass("white"), GOLD};
        for (int n = 0; n < ring.length; n++) {
            for (int u = 0; u <= LAST; u++) {
                for (int z = DOME_Z - 7; z <= DOME_Z + 7; z++) {
                    double d = Math.hypot(off(u), z - DOME_Z);
                    if (d < r[n] && d >= r[n + 1]) {
                        set(u, DOME_TOP - 4 + n, z, n == 4 && d < 1 ? WARM : ring[n]);
                    }
                }
            }
        }
        for (int d : new int[]{-3, 3}) {
            both(3, CEILING + 3, DOME_Z + d, light(15)); // and the rotunda
        }
        // the chandelier, high over the star: a gold heart on two chains, six arms, six lanterns
        int h = DOME_TOP - 3;
        for (int j = h + 1; j < DOME_TOP; j++) {
            both(7, j, DOME_Z, CHAIN);
        }
        both(7, h, DOME_Z, GOLD);
        both(6, h, DOME_Z, ClubhousePlanner.FENCE);
        both(5, h, DOME_Z, ClubhousePlanner.FENCE);
        both(5, h - 1, DOME_Z, HANGING);
        for (int d : new int[]{-1, 1}) {
            both(7, h, DOME_Z + d, ClubhousePlanner.FENCE);
            both(7, h, DOME_Z + 2 * d, ClubhousePlanner.FENCE);
            both(7, h - 1, DOME_Z + 2 * d, HANGING);
        }
    }

    // ---- stair corners, as the game shapes them ----------------------------------------------------------

    private static final Map<String, int[]> WAY = Map.of("north", new int[]{0, -1}, "south", new int[]{0, 1}, "west",
            new int[]{-1, 0}, "east", new int[]{1, 0});
    private static final List<String> TURN = List.of("north", "east", "south", "west");

    private static String part(String block, String name) {
        int i = block.indexOf(name + "=") + name.length() + 1;
        int e = i;
        while (e < block.length() && block.charAt(e) != ',' && block.charAt(e) != ']') {
            e++;
        }
        return block.substring(i, e);
    }

    /** The stairs next to (u, h, z) toward {@code dir} ({@code way} 1) or away from it (-1), or {@code null}. */
    private String next(int u, int h, int z, String dir, int way) {
        int[] d = WAY.get(dir);
        String s = get(u + way * d[0], h, z + way * d[1]);
        return s.contains("_stairs[") ? s : null;
    }

    /** Blocks are set without the game shaping them, so each stair's corner is worked out here as it would be. */
    private void stairCorners() {
        Map<Long, String> out = new HashMap<>();
        b.forEach((key, s) -> {
            if (!s.contains("_stairs[")) {
                return;
            }
            int u = (int) (key >> 32);
            int h = (int) (key >> 16 & 0xFFFF);
            int z = (int) (key & 0xFFFF);
            String f = part(s, "facing");
            String half = part(s, "half");
            String left = TURN.get((TURN.indexOf(f) + 3) % 4);
            String shape = "straight";
            for (int way : new int[]{1, -1}) {
                String o = next(u, h, z, f, way);
                if (o == null || !part(o, "half").equals(half)) {
                    continue;
                }
                String of = part(o, "facing");
                if (TURN.indexOf(of) % 2 == TURN.indexOf(f) % 2) {
                    continue;
                }
                String side = next(u, h, z, of, -way);
                if (side != null && part(side, "facing").equals(f) && part(side, "half").equals(half)) {
                    continue; // a straight run beside it: no corner
                }
                shape = (way > 0 ? "outer_" : "inner_") + (of.equals(left) ? "left" : "right");
                break;
            }
            out.put(key, s.replace("shape=straight", "shape=" + shape));
        });
        b.putAll(out);
    }

    // ---- the visitor's own places ------------------------------------------------------------------------

    /**
     * The visitor's places on the ledges, in the order their trophies fill them: the back wall first, from its middle
     * outward, so the first few stand together round the big cup; then the side walls, from the back wall toward the
     * star, a side at a time while both have one; of each, the lower row before the upper.
     */
    static List<ClubhousePlanner.Place3> shelf(Box box, ClubhousePlanner.Hall hall) {
        boolean now = hall == ClubhousePlanner.Hall.NOW;
        Form f = Form.of(box);
        double x0 = box.minX() + f.x0();
        double y0 = box.minY() + f.floor() + 1;
        List<ClubhousePlanner.Place3> out = new ArrayList<>();
        for (int h : new int[]{2, 4}) { // plan 19 had five a row here and seven along either wall
            for (int u : now ? new int[]{7, 9, 5, 11, 3, 13} : new int[]{8, 6, 10, 4, 12}) {
                out.add(new ClubhousePlanner.Place3(x0 + u, y0 + h, box.minZ() + Z1 - 0.5, 180f));
            }
        }
        for (int h : new int[]{2, 4}) {
            for (int z = Z1 - 2; z > DOME_Z; z -= 2) {
                out.add(new ClubhousePlanner.Place3(x0 + 1.5, y0 + h, box.minZ() + z + 0.5, -90f));
                if (!now || z > LEDGE_Z[1]) {
                    out.add(new ClubhousePlanner.Place3(x0 + LAST - 0.5, y0 + h, box.minZ() + z + 0.5, 90f));
                }
            }
        }
        return out;
    }

    // ---- what displays add ------------------------------------------------------------------------------

    /** What the hall's decoration is called, all of it. */
    static final String DECOR = "hall.";

    /**
     * Whether the hall in {@code box} has its dome, going by the blocks that are there ({@code at}: the block at {x, y,
     * z}, or {@code null} for air): the two in the dome's middle.
     */
    static boolean domeStands(Box box, java.util.function.Function<int[], String> at) {
        Form f = Form.of(box);
        if (!f.dome()) {
            return false;
        }
        for (int u = 7; u <= 8; u++) {
            if (WalkGrid.free(at.apply(new int[]{box.minX() + f.x0() + u, box.minY() + f.floor() + DOME_TOP,
                    box.minZ() + DOME_Z}))) {
                return false;
            }
        }
        return true;
    }

    /** What of it only goes with the dome. */
    static boolean ofTheDome(String key) {
        return key.startsWith("hall.sun") || key.startsWith("hall.star.") || key.startsWith("hall.roof.");
    }

    /** An eight-pointed gold star flat under something ({@code y} its top), two squares one over the other. */
    private static void starUnder(List<ClubhousePlanner.Prop> out, String key, String what, double x, double y, double z,
                                  float size) {
        for (int k = 0; k < 2; k++) {
            out.add(new ClubhousePlanner.Prop(key + "." + k, what, true, x, y - 0.04 - k * 0.01, z, 45 * k, size, 0.04f,
                    size, "turn+lit"));
        }
    }

    /**
     * An eight-pointed star upright on a wall, its middle at the place: two squares, one on its corner.
     *
     * @param side whether the wall runs north to south (the star looks east or west) rather than east to west
     */
    private static void starOn(List<ClubhousePlanner.Prop> out, String key, String what, double x, double y, double z,
                               float size, boolean side) {
        out.add(new ClubhousePlanner.Prop(key + ".0", what, true, x - (side ? 0.02 : size / 2), y - size / 2,
                z - (side ? size / 2 : 0.02), 0, side ? 0.04f : size, size, side ? size : 0.04f, "block+lit"));
        out.add(new ClubhousePlanner.Prop(key + ".1", what, true, x, y, z, side ? 90 : 0, size, size, 0.05f,
                "diamond+lit"));
    }

    /** The bars of 1, 2 and 3, each {left, bottom, width, height} in a digit 5 wide and 9 high, as its reader sees it. */
    private static final int[][][] DIGITS = {
            {{0, 0, 5, 2}, {2, 2, 2, 7}, {0, 6, 2, 2}},
            {{0, 0, 5, 2}, {0, 2, 2, 2}, {0, 4, 5, 1}, {3, 5, 2, 2}, {0, 7, 5, 2}},
            {{0, 0, 5, 2}, {3, 2, 2, 5}, {1, 4, 2, 1}, {0, 7, 5, 2}}};
    /** What 1, 2 and 3 are made of: blue on 1st's gold step; silver and copper on the velvet over 2nd and 3rd. */
    static final String[] NUMBERS = {"BLUE_CONCRETE", "IRON_BLOCK", "COPPER_BLOCK"};
    /**
     * How high they start over the floor, how far south of the podium's row (on the gold's front and on the velvet;
     * plan 19's looked north), and the size of a digit's ninth.
     */
    static final double[] NUMBER_UP = {2.07, 4.08, 4.08};
    static final double[] NUMBER_Z = {0.97, 0.0, 0.0};
    private static final double[] NUMBER_Z_19 = {-0.03, 0.94, 0.94};
    static final double NINTH = 0.095;

    /**
     * The hall's decoration that is no block: thin gold edges on the stage, the ledges and the plinth, a big number for each
     * place of the podium (they read with nobody there), and gold stars.
     */
    static List<ClubhousePlanner.Prop> decor(Box box) {
        return decor(box, ClubhousePlanner.Hall.NOW);
    }

    /** {@link #decor(Box)} of the hall that stands: this one's, or plan 19's in a room the owner saved. */
    static List<ClubhousePlanner.Prop> decor(Box box, ClubhousePlanner.Hall hall) {
        boolean now = hall == ClubhousePlanner.Hall.NOW;
        int stage = now ? STAGE_Z : ClubhousePlanner.MID_HALL_PODIUM_Z;
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        Form f = Form.of(box);
        double x0 = box.minX() + f.x0();
        double y0 = box.minY() + f.floor();
        double z0 = box.minZ();
        String gold = "GOLD_BLOCK";
        out.add(new ClubhousePlanner.Prop("hall.stage", gold, true, x0 + 3, y0 + 1.4, z0 + stage + (now ? 2.0 : -1.015), 0,
                10f, 0.1f, 0.015f, "block"));
        for (int h : new int[]{1, 2, 4}) { // the ledges' front edges, and a line along their foot
            double y = y0 + h + (h == 1 ? 0.88 : 0.94);
            for (int side = 0; side < 2; side++) {
                int from = now ? LEDGE_Z[side] : stage;
                out.add(new ClubhousePlanner.Prop("hall.ledge." + h + "." + side, gold, true, x0 + (side == 0 ? 2.0
                        : LAST - 1.015), y, z0 + from, 0, 0.015f, 0.06f, Z1 - 1 - from, "block"));
            }
            out.add(new ClubhousePlanner.Prop("hall.ledge." + h + ".back", gold, true, x0 + 2, y, z0 + Z1 - 1.015, 0, 12f,
                    0.06f, 0.015f, "block"));
        }
        // how far the gold round its top and its foot is out, and how high the foot's is
        double[] plinth = now ? new double[]{0.02, 0.06, 1.0} : new double[]{0.515, 1.015, 1.38};
        out.add(new ClubhousePlanner.Prop("hall.plinth.top", gold, true, x0 + 7 - plinth[0], y0 + 1.86,
                z0 + CUP_Z - plinth[0], 0, (float) (2 + 2 * plinth[0]), 0.13f, (float) (2 + 2 * plinth[0]), "block"));
        out.add(new ClubhousePlanner.Prop("hall.plinth.foot", gold, true, x0 + 7 - plinth[1], y0 + plinth[2],
                z0 + CUP_Z - plinth[1], 0, (float) (2 + 2 * plinth[1]), now ? 0.18f : 0.11f, (float) (2 + 2 * plinth[1]),
                "block"));
        for (int n = 0; n < DIGITS.length; n++) {
            double middle = ClubhousePlanner.podiumX(n, hall) + 1;
            for (int k = 0; k < DIGITS[n].length; k++) {
                int[] d = DIGITS[n][k]; // who reads it looks north: their left is west (plan 19's looked south)
                out.add(new ClubhousePlanner.Prop("hall.number." + (n + 1) + "." + k, NUMBERS[n], true, x0 + middle
                        + (now ? d[0] - 2.5 : 2.5 - d[0] - d[2]) * NINTH, y0 + NUMBER_UP[n] + d[1] * NINTH, z0 + stage
                        + (now ? NUMBER_Z : NUMBER_Z_19)[n], 0, (float) (d[2]
                        * NINTH), (float) (d[3] * NINTH), 0.06f, "block+lit"));
            }
        }
        for (int side = 0; side < 2; side++) { // on the drapes, on every record's flags
            starOn(out, "hall.badge.drape." + side, gold, x0 + (side == 0 ? 6.5 : 9.5), y0 + 4.1, z0 + stage + (now ? 0.14
                    : 0.86), 0.3f, false);
            int[] rows = now ? RECORD_Z : RECORD_Z_19;
            for (int n = 0; n < rows.length; n++) {
                starOn(out, "hall.badge.record." + side + "." + n, gold, x0 + (side == 0 ? 1.14 : LAST - 0.14), y0 + 4.2,
                        z0 + rows[n] + 1, 0.42f, true);
            }
            if (now) {
                starOn(out, "hall.badge.corner." + side, gold, x0 + (side == 0 ? 2 : LAST - 1), y0 + 4.2,
                        z0 + CORNER_Z + 0.14, 0.42f, false);
            } else { // its podium was seen from behind too
                starOn(out, "hall.badge.wing." + side, gold, x0 + (side == 0 ? 5 : 11), y0 + 3.6, z0 + stage + 2.02,
                        0.55f, false);
            }
        }
        if (now) { // the star in the rug: gold round blue round gold, flat enough to walk on
            double z = z0 + DOME_Z + 0.5;
            starUnder(out, "hall.rug", gold, x0 + 8, y0 + RUG_UP, z, 4.8f);
            starUnder(out, "hall.rug.blue", "BLUE_CONCRETE", x0 + 8, y0 + RUG_UP + 0.02, z, 3.5f);
            starUnder(out, "hall.rug.heart", gold, x0 + 8, y0 + RUG_UP + 0.04, z, 1.7f);
        } else {
            starOn(out, "hall.badge.back", gold, x0 + 8, y0 + 4.2, z0 + stage + 3.02, 1.0f, false);
            starOn(out, "hall.badge.heart", "OCHRE_FROGLIGHT", x0 + 8, y0 + 4.2, z0 + stage + 3.05, 0.55f, false);
        }
        if (f.dome()) {
            double cx = x0 + 8;
            double cz = z0 + DOME_Z + 0.5;
            starUnder(out, "hall.sun", gold, cx, y0 + DOME_TOP - 3, cz, 2.0f);
            starUnder(out, "hall.sun.heart", "OCHRE_FROGLIGHT", cx, y0 + DOME_TOP - 3.05, cz, 1.2f);
            for (int n = 0; n < 12; n++) { // little stars in the dome's blue, close under its glass
                double a = Math.PI / 6 * (n + 0.5);
                starUnder(out, "hall.star." + n, gold, cx + STAR_R * Math.sin(a), y0 + DOME_TOP - 3,
                        cz + STAR_R * Math.cos(a), n % 2 == 0 ? 0.42f : 0.28f);
            }
            // outside: a gold line along the walls' tops, and a spire on the dome
            double yTop = y0 + CEILING - 0.02;
            for (int side = 0; side < 2; side++) {
                out.add(new ClubhousePlanner.Prop("hall.roof.side." + side, gold, true, x0 + (side == 0 ? -0.08 : LAST + 0.98),
                        yTop - 0.18, z0 + Z0 - 0.08, 0, 0.1f, 0.18f, Z1 - Z0 + 1.16f, "block"));
                out.add(new ClubhousePlanner.Prop("hall.roof.end." + side, gold, true, x0 - 0.08, yTop - 0.18,
                        z0 + (side == 0 ? Z0 - 0.08 : Z1 + 0.98), 0, LAST + 1.16f, 0.18f, 0.1f, "block"));
            }
            double roof = y0 + DOME_TOP + 1;
            out.add(new ClubhousePlanner.Prop("hall.roof.spire.0", gold, true, cx, roof, cz, 45, 0.9f, 0.3f, 0.9f, "turn"));
            out.add(new ClubhousePlanner.Prop("hall.roof.spire.1", gold, true, cx, roof + 0.3, cz, 0, 0.16f, 1.2f, 0.16f,
                    "turn"));
            starOn(out, "hall.roof.star", gold, cx, roof + 1.75, cz, 0.6f, true);
        }
        return out;
    }

    /** How high over the floor the rug's star has its top: just over the carpet. */
    private static final double RUG_UP = 1.12;
    /** Plan 19's records, four pairs along either wall. */
    static final int[] RECORD_Z_19 = {Z0 + 1, Z0 + 4, Z0 + 7, Z0 + 10};

    /** How far from the dome's middle its little stars hang: under its light-blue ring, not past it. */
    static final double STAR_R = 6.4;
}
