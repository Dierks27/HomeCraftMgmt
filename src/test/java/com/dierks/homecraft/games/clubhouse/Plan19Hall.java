package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan 19's trophy hall (0.69.0 to 0.75.0), as a saved room may still have it: the podium across its middle under the
 * dome, the door in its north wall. Its blocks exactly as {@link TrophyHall} set them then ({@link
 * TrophyHallTest#PLAN_19_HASH}), so a test can put it back into a room. Only the blocks: its places are the planner's
 * ({@link ClubhousePlanner.Hall#PLAN_19}).
 */
final class Plan19Hall {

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
    /** The records' first rows (the cup's; its head the row after), and the pillars' rows between the pairs. */
    static final int[] RECORD_Z = {Z0 + 1, Z0 + 4, Z0 + 7, Z0 + 10};
    static final int[] RECORD_PILLAR_Z = {Z0 + 3, Z0 + 6, Z0 + 9, Z0 + 12};
    /** Each record's own colour, west wall then east, from the door (so a child can say "mine is the pink one"). */
    static final String[] RECORD_COLOURS = {"red", "orange", "white", "lime", "pink", "magenta", "purple",
            "light_blue"};
    /** The window seats' rows, and the podium's. */
    static final int[] SEAT_Z = {Z0 + 13, Z0 + 14, Z0 + 15};
    static final int STAGE_Z = Z0 + 16;
    /** The ledges' pilasters. */
    static final int[] LEDGE_PILLAR_Z = {Z0 + 20, Z0 + 24, Z0 + 28};
    /** The big cup's plinth: its four pillars' first row. */
    static final int CUP_Z = Z0 + 23;
    /** The sunrise's middle over the floor: just over the upper ledge. */
    static final double SUN_H = 5.3;
    /** The low ceiling's short beams. */
    static final int[] BEAM_Z = {Z0 + 6, Z0 + 12, Z0 + 20, Z0 + 28};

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

    private Plan19Hall(Form form) {
        this.form = form;
    }

    private void make() {
        shell();
        carpet();
        entrance();
        records();
        seats();
        ledges();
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
     * The carpet: soft white and grey squares; the red runner between gold edges from the door to the podium's rug, an
     * eight-sided red one in a gold ring that ends at the stage; a row of plain floor; and the big cup's own, two blocks
     * of red round its plinth in a gold ring.
     */
    private void carpet() {
        for (int u = 1; u < LAST; u++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                String c = (u + z) % 2 == 0 ? "white" : "light_gray";
                if (z < STAGE_Z - 4 && off(u) < 3) {
                    c = off(u) < 2 ? "red" : "yellow";
                }
                int rug = z <= STAGE_Z + 1 ? rug(off(u), STAGE_Z - z, 6, 4, 8) : rug(off(u), Math.abs(z - (CUP_Z + 0.5)),
                        4.5, 4.5, 8);
                if (rug > 0) {
                    c = rug == 2 && z != STAGE_Z + 1 ? "red" : "yellow";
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

    /** The north wall: the little door in a white portal with gold caps, a window (or the club's books) either side. */
    private void entrance() {
        both(6, 1, Z0 + 1, CHISELED);
        both(6, 2, Z0 + 1, PILLAR);
        both(6, 3, Z0 + 1, PILLAR);
        both(6, 4, Z0 + 1, GOLD);
        both(7, 4, Z0 + 1, shoulder("west"));
        both(7, 1, Z0, OAK);
        both(7, 2, Z0, OAK);
        both(7, 3, Z0, bay());
        for (int u = 2; u <= 4; u++) {
            for (int h = 2; h <= 4; h++) {
                both(u, h, Z0, form.sky() ? CLEAR : h == 3 ? QUARTZ : ClubhousePlanner.BOOKS);
            }
        }
    }

    /** Eight records, four a side: each pair under its own arch on deep blue, a pillar with a gold cap between. */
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
                set(1, 4, k, banner(RECORD_COLOURS[n], "east"));
                set(LAST - 1, 4, k, banner(RECORD_COLOURS[n + 4], "west"));
            }
            both(2, 4, z, light(15)); // no lamp to see: the record is lit from the front
        }
    }

    /** A bench of three either side of the stage, looking at it, a window (or books) behind. */
    private void seats() {
        for (int z : SEAT_Z) {
            both(1, 1, z, ClubhousePlanner.chair("west"));
            for (int h = 2; h <= 4; h++) {
                both(0, h, z, form.sky() ? CLEAR : ClubhousePlanner.BOOKS);
            }
        }
    }

    /** The visitor's own trophies: two rows of ledges round three walls, lit, on deep blue, over a white foot. */
    private void ledges() {
        for (int h : new int[]{2, 4}) {
            for (int z = STAGE_Z; z < Z1 - 1; z++) {
                both(1, h, z, LEDGE);
                if (z % 2 == 0) {
                    both(1, h + 1, z, light(13)); // between the cups
                }
            }
            for (int u = 2; u <= LAST - 2; u++) {
                set(u, h, Z1 - 1, LEDGE);
            }
            both(2, h + 1, Z1 - 1, light(13));
            both(1, h + 1, Z1 - 1, light(13));
        }
        for (int z = STAGE_Z; z < Z1 - 1; z++) {
            boolean pillar = z == STAGE_Z || in(LEDGE_PILLAR_Z, z);
            for (int h = 2; h <= 4; h++) {
                both(0, h, z, pillar ? PILLAR : bay());
            }
            both(1, 1, z, pillar ? CHISELED : QUARTZ);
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
     * The stage: one step across its whole front (each place's own metal before it), stairs up to the gold either side of
     * it, a lamp at each end. Behind it a wall of deep blue velvet between white pillars, four high behind 2nd and 3rd
     * (a silver cup is white: it needs the blue), the champion's arch in its middle. Its back, which the visitor's own
     * half looks at, is as finished as its front. The gold is two blocks deep, so nobody steps back off it into a hole.
     */
    private void stage() {
        int z = STAGE_Z;
        for (int u = 3; u <= LAST - 3; u++) {
            set(u, 1, z - 1, STEP);
        }
        both(6, 1, z - 1, step("south")); // up to 1st with no jump: half a block at a time, from the front
        both(3, 1, z, CHISELED);
        both(3, 2, z, ClubhousePlanner.STANDING);
        both(6, 1, z, QUARTZ);
        both(6, 2, z, step("south"));
        for (int k = z; k <= z + 1; k++) {
            both(7, 1, k, CHISELED);
            both(7, 2, k, GOLD);
        }
        for (int u = 4; u <= 5; u++) {
            set(u, 1, z, ClubhousePlanner.COPPER_STEP);
            set(u, 1, z - 1, ClubhousePlanner.COPPER_STEP);
            set(LAST - u, 1, z, ClubhousePlanner.IRON);
            set(LAST - u, 1, z - 1, SILVER_STEP);
            both(u, 1, z + 1, QUARTZ);
            for (int h = 2; h <= 4; h++) {
                both(u, h, z + 1, VELVET);
            }
            both(u, 5, z + 1, STEP);
        }
        for (int h = 1; h <= 5; h++) {
            both(3, h, z + 1, h == 1 ? CHISELED : h == 5 ? GOLD : PILLAR);
        }
        int top = form.dome() ? 6 : WALLS; // the row of the arch's gold caps
        for (int h = 1; h <= top; h++) {
            both(6, h, z + 1, h == 1 ? CHISELED : h == top ? GOLD : PILLAR);
            both(6, h, z + 2, h == 1 ? CHISELED : h == top ? GOLD : PILLAR);
            both(7, h, z + 2, h == 1 ? QUARTZ : VELVET);
            if (h > 2) {
                both(7, h, z + 1, light(15));
            }
        }
        both(6, 4, z, banner("red", "north"));
        if (form.dome()) { // the low ceiling is the arch's own top there
            both(7, top, z + 1, shoulder("west"));
            for (int k = z + 1; k <= z + 2; k++) {
                both(6, top + 1, k, step("east"));
                both(7, top + 1, k, GOLD);
            }
        }
    }

    /** The big gold cup's plinth: four pillars and a step all round. */
    private void bigCup() {
        for (int u = 6; u <= 9; u++) {
            set(u, 1, CUP_Z - 1, step("south"));
            set(u, 1, CUP_Z + 2, step("north"));
        }
        for (int z = CUP_Z; z <= CUP_Z + 1; z++) {
            both(6, 1, z, step("east"));
            both(7, 1, z, PILLAR);
        }
    }

    // ---- the low ceiling ---------------------------------------------------------------------------------

    /**
     * The low ceiling, in the row the glass roof had: glass from deep blue by the walls to white over the middle (glass
     * all of it, so nothing can stand on the roof), and short beams out from the walls with a lantern under each gold end. Nothing is over the middle.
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
            both(1, WALLS, z, z < STAGE_Z ? QUARTZ : LEDGE); // over the ledges a slab: a cup's icon hangs under it
            both(2, WALLS, z, ClubhousePlanner.log("x"));
            both(3, WALLS, z, GOLD);
            both(3, WALLS - 1, z, HANGING);
        }
    }

    // ---- the dome ----------------------------------------------------------------------------------------

    /** Whether a column is inside the rotunda's eight sides (14 x 13). */
    static boolean inside(int u, int z) {
        double dz = Math.abs(z - STAGE_Z);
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
                if (Math.abs(z - STAGE_Z) <= 7) {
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
        for (int h = 1; h <= 5; h++) { // two columns carry either great arch
            both(3, h, STAGE_Z - 7, h == 5 ? QUARTZ : h == 4 ? GOLD : h == 1 ? CHISELED : PILLAR);
            both(3, h, STAGE_Z + 7, h == 5 ? GOLD : h == 1 ? CHISELED : PILLAR);
        }
        for (int z : new int[]{Z0 + 2, Z0 + 6, STAGE_Z + 9, Z1 - 2}) { // lamps nobody sees: the vaults by night
            both(7, 8, z, light(15));
        }
        both(4, 4, Z0 + 4, HANGING); // none in the back half: they would hang before the sunrise
        for (int h = 5; h <= 7; h++) {
            both(4, h, Z0 + 4, CHAIN);
        }
    }

    private static boolean rib(int z) {
        return z == Z0 + 4 || z == Z0 + 28;
    }

    /**
     * The rotunda over the stage: its drum (a tall window to either side, gold-capped piers, a pillar in each white
     * corner), the two great arches, and the dome.
     */
    private void rotunda() {
        for (int u = 0; u <= LAST; u++) {
            for (int z = STAGE_Z - 7; z <= STAGE_Z + 7; z++) {
                double dx = off(u);
                double dz = Math.abs(z - STAGE_Z);
                boolean arch = dz == 7 && dx < 4;
                boolean wall = u == 0 || u == LAST;
                boolean back = z > STAGE_Z; // there the ledges' upper cups stand in the walls' top row: it stays open
                if (!inside(u, z) && !wall && !arch) {
                    if (!back) {
                        set(u, WALLS, z, QUARTZ); // the corners' own low ceiling
                    } else if (dz == 7 && dx == 3.5) {
                        set(u, WALLS, z, shoulder(u < 8 ? "west" : "east")); // out from the back column's head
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
                for (int z = STAGE_Z - 7; z <= STAGE_Z + 7; z++) {
                    double d = Math.hypot(off(u), z - STAGE_Z);
                    if (d < r[n] && d >= r[n + 1]) {
                        set(u, DOME_TOP - 4 + n, z, n == 4 && d < 1 ? WARM : ring[n]);
                    }
                }
            }
        }
        for (int d : new int[]{-3, 3}) {
            both(3, CEILING + 3, STAGE_Z + d, light(15)); // and the rotunda
        }
        // the chandelier, high over the winner: a gold heart on two chains, six arms, six lanterns
        int h = DOME_TOP - 3;
        for (int j = h + 1; j < DOME_TOP; j++) {
            both(7, j, STAGE_Z, CHAIN);
        }
        both(7, h, STAGE_Z, GOLD);
        both(6, h, STAGE_Z, ClubhousePlanner.FENCE);
        both(5, h, STAGE_Z, ClubhousePlanner.FENCE);
        both(5, h - 1, STAGE_Z, HANGING);
        for (int d : new int[]{-1, 1}) {
            both(7, h, STAGE_Z + d, ClubhousePlanner.FENCE);
            both(7, h, STAGE_Z + 2 * d, ClubhousePlanner.FENCE);
            both(7, h - 1, STAGE_Z + 2 * d, HANGING);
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

    /** {@code plan}'s blocks by place, with plan 19's hall in place of the one there. */
    static Map<Long, String> blocks(Plan plan, Box box) {
        Map<Long, String> b = new HashMap<>(RegularSpots.blocks(plan));
        Form f = Form.of(box);
        Plan19Hall hall = new Plan19Hall(f);
        hall.make();
        for (int u = 0; u <= LAST; u++) {
            for (int z = Z0; z <= Z1; z++) {
                for (int h = 1; h <= (f.dome() ? DOME_TOP : CEILING); h++) {
                    long k = RegularSpots.key(box.minX() + f.x0() + u, box.minY() + f.floor() + h, box.minZ() + z);
                    String there = b.remove(k);
                    if (hall.get(u, h, z).equals(ClubhousePlanner.FENCE)) {
                        b.put(k, there); // the chandelier's arms, joined as the planner joins them: they never moved
                    } else if (!hall.get(u, h, z).equals(ClubhousePlanner.AIR)) {
                        b.put(k, hall.get(u, h, z));
                    }
                }
            }
        }
        return b;
    }
}
