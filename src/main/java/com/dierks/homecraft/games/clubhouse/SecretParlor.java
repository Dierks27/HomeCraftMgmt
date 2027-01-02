package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.chance.mobraces.RaceTrack;

import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.AIR;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.CANDLES;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.CHAIN;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.FENCE;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.HANGING;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.LOUNGE_RUG;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.MAIN_Z;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.MAT;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.PARLOR_CARPET;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.PLANTER;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.SHRUB;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.SIDE_TABLE_TOP;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.STANDING;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.STOOL;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.TV_FRAME;
import static com.dierks.homecraft.games.clubhouse.ClubhousePlanner.TV_SCREEN;

/**
 * The Game Parlor of a tall box, over the whole wing (plan 17's room, two blocks higher since plan 20 and shut from
 * every side): the games of chance, the card tables, Mob Races and the sports bar. Nothing of it shows anywhere else:
 * no window and no lamp in its outer walls, a ceiling nothing sees through, no way in but the secret book
 * ({@link ClubhousePlanner#parlorStar}). Offsets from the box's corner.
 */
final class SecretParlor extends RoomWords {

    private SecretParlor(ClubhousePlanner.Builder b) {
        super(b);
    }

    static void build(ClubhousePlanner.Builder b) {
        SecretParlor p = new SecretParlor(b);
        p.shell();
        p.furnish();
    }

    /** The rows in which the blocks nobody sees are glass ({@link #blind}), and the first column of rooms they lie under. */
    private static final int BLIND_Y0 = 8;
    private static final int BLIND_Y1 = 12;
    private static final int BLIND_Z0 = MAIN_Z - 1;

    /**
     * Under the Parlor and before it every block that is shut in by whole blocks on all six sides is glass, once everything
     * stands. The game draws no face between two whole blocks and none from behind: an eye as small as a mouse's, pressed to a wall or
     * a ceiling, is nearer to it than the nearest thing the game draws, so it looks into the wall, and through a solid
     * stack right into the room behind it. The far side of a pane is a whole block's face, and that is drawn: the look
     * ends there. Nobody ever sees the glass itself, nothing stands on it, nothing spawns in it.
     */
    static void blind(ClubhousePlanner.Builder b) {
        java.util.List<int[]> shut = new java.util.ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            for (int j = BLIND_Y0; j <= BLIND_Y1; j++) {
                for (int k = BLIND_Z0; k <= 62; k++) {
                    if (dense(b, i, j, k) && dense(b, i - 1, j, k) && dense(b, i + 1, j, k) && dense(b, i, j - 1, k)
                            && dense(b, i, j + 1, k) && dense(b, i, j, k - 1) && dense(b, i, j, k + 1)) {
                        shut.add(new int[]{i, j, k});
                    }
                }
            }
        }
        for (int[] c : shut) {
            b.set(c[0], c[1], c[2], "minecraft:glass");
        }
    }

    /** A whole block nothing is seen through. */
    private static boolean dense(ClubhousePlanner.Builder b, int i, int j, int k) {
        String id = ClubhousePlanner.id(b.get(i, j, k));
        return ClubhousePlanner.whole(id) && !id.endsWith("glass") && !id.equals(ClubhousePlanner.SLIME);
    }

    /** Its shell alone, with the Parlor switched off: what the attic stands on. */
    static void empty(ClubhousePlanner.Builder b) {
        new SecretParlor(b).shell();
    }

    /** The walls' top row (its beams), the opaque ceiling over them, and the glass on top of that (nothing stands on it). */
    static final int TOP = 21;
    static final int CEILING = 22;
    /** Its floor, over the children's rooms' ceilings. */
    static final int FLOOR = 11;
    static final int ROOF = 23;
    /** The beams across the room (rows), and the two down it (columns: under the attic's side walls). */
    static final int[] BEAM_Z = {MAIN_Z + 6, MAIN_Z + 12, MAIN_Z + 18, MAIN_Z + 24};
    static final int[] BEAM_X = {8, 23};
    /** The lowest anything hung comes (a lantern, a chandelier's lanterns, the hanging TV's foot): 6 blocks of air under. */
    static final int HANG = 17;
    /** Mob Races' table's north-west corner (x): on the room's middle line. */
    static final int TRACK_X0 = 12;
    /**
     * The machines (x, z, yaw) in {@link ClubhousePlanner#PARLOR_WALL}'s order (both Ore Slots, the Wheel, Coin Flip): the Ore Slots where
     * they were in the slots corner, the Wheel and Coin Flip at the head of the west wall's row.
     */
    static final int[][] WALL = {{1, MAIN_Z + 21, -90}, {1, MAIN_Z + 24, -90}, {1, MAIN_Z + 6, -90},
            {1, MAIN_Z + 9, -90}};
    /** Twenty-One's and Higher or Lower's tables (as {@link ClubhousePlanner#PARLOR_TABLE}), then Hold'em's and the spare one. */
    static final int[][] TABLE = {{6, MAIN_Z + 10}, {12, MAIN_Z + 10}};
    static final int[] HOLDEM_TABLE = {6, MAIN_Z + 16};
    static final int[] SPARE_TABLE = {12, MAIN_Z + 16};
    /** Bingo Night, Video Poker (down the west wall), Creeper Fuse (where it was, in the slots corner). */
    static final int[][] WALL_MORE = {{1, MAIN_Z + 12, -90}, {1, MAIN_Z + 15, -90},
            {1, MAIN_Z + 27, -90}};
    /** A lantern on a chain over each card table (under the beams), and over Mob Races' table's south corners. */
    static final int[][] PENDANTS = {{7, MAIN_Z + 12}, {13, MAIN_Z + 12}, {7, MAIN_Z + 18}, {13, MAIN_Z + 18},
            {TRACK_X0, MAIN_Z + 4 + RaceTrack.DEPTH - 1}, {TRACK_X0 + RaceTrack.LENGTH - 1,
            MAIN_Z + 4 + RaceTrack.DEPTH - 1}};
    /** The chandeliers (x, z): over the north corners and the slots corner (never in front of the video wall). */
    static final int[][] CHANDELIERS = {{5, BEAM_Z[0]}, {26, BEAM_Z[0]}, {5, BEAM_Z[3]}};
    /** The card corner's rug (x, rows): four tables and their chairs on it. */
    static final int CARDS_X0 = 4;
    static final int CARDS_X1 = 15;
    static final int CARDS_Z0 = MAIN_Z + 9;
    static final int CARDS_Z1 = MAIN_Z + 19;
    /** The planters: the corners, either side of the door, along the back wall behind the lounge. */
    static final int[][] PLANTERS = {{1, MAIN_Z + 1}, {13, MAIN_Z + 1}, {18, MAIN_Z + 1}, {30, MAIN_Z + 1},
            {1, MAIN_Z + 30}, {16, MAIN_Z + 30}, {21, MAIN_Z + 30}, {26, MAIN_Z + 30}, {30, MAIN_Z + 30}};
    /** Two high tables in the north-east corner to watch the races from, a stool either side of each (x, z). */
    static final int[][] TABLES = {{24, MAIN_Z + 4}, {24, MAIN_Z + 8}};
    /**
     * The sports bar: the counter (x; rows), its seven stools a column further in (rows), the aisle behind it (x 29),
     * and the media wall in front of the east wall (x {@value #MEDIA_X}, rows {@value #MEDIA_Z0} to 57, from the floor up
     * to the beams): the video wall high over it, the Sports Board on it over the counter, a score TV either side of
     * the board, the ticker along the video wall's foot.
     */
    static final int BAR_X = 28;
    static final int BAR_Z0 = MAIN_Z + 12;
    static final int BAR_Z1 = MAIN_Z + 25;
    static final int[] STOOL_Z = {MAIN_Z + 12, MAIN_Z + 14, MAIN_Z + 16, MAIN_Z + 18, MAIN_Z + 20, MAIN_Z + 22,
            MAIN_Z + 24};
    static final int MEDIA_X = 30;
    static final int MEDIA_Z0 = MAIN_Z + 11;
    static final int MEDIA_Z1 = MAIN_Z + 25;
    /** The Sports Board's place (x, z, yaw): its middle, on the media wall over the counter. */
    static final int[] SPORTSBOOK = {29, MAIN_Z + 18, 90};
    /** How far under the floor's top its place is, so that as drawn it ends under the ticker (plan 20: the floor rose). */
    static final double BOARD_DOWN = 0.9;
    /**
     * The video wall's screen: its first row (z), its foot's height, and its size (about 16:9, a frame round it). Its
     * foot is over the Sports Board as drawn (the board, its name over it) and the ticker on the frame's foot row.
     */
    static final int VIDEO_Z0 = MAIN_Z + 13;
    static final int VIDEO_Y0 = 16;
    public static final int VIDEO_W = 11;
    public static final int VIDEO_H = 6;
    /** The score TVs in the media wall either side of the board: each screen's first row (z), two wide, two high. */
    static final int[] WALL_TV_Z = {MAIN_Z + 12, MAIN_Z + 23};
    /** The hanging TV (a picture each side): its row (under a beam), its screen's first column (x) and its width. */
    static final int HANG_TV_Z = MAIN_Z + 24;
    static final int HANG_TV_X0 = 14;
    static final int HANG_TV_W = 4;
    /** The ticker on the video wall's frame's foot: how far off the media wall's face, and how tall. */
    static final double TICKER_OFF = 0.09;
    static final double TICKER_H = 0.6;
    /**
     * The lounge: a black velvet rug (x, rows), a front row of three armchairs and a back row of two facing the media
     * wall, side tables between the front row's, floor lamps at the back row's ends.
     */
    static final int LOUNGE_X0 = 17;
    static final int LOUNGE_X1 = 23;
    static final int LOUNGE_Z0 = MAIN_Z + 13;
    static final int LOUNGE_Z1 = MAIN_Z + 23;
    static final int[][] LOUNGE_CHAIRS = {{22, MAIN_Z + 14}, {22, MAIN_Z + 18}, {22, MAIN_Z + 22},
            {18, MAIN_Z + 16}, {18, MAIN_Z + 20}};
    static final int[][] LOUNGE_TABLES = {{22, MAIN_Z + 16}, {22, MAIN_Z + 20}};
    static final int[][] LOUNGE_LAMPS = {{18, MAIN_Z + 13}, {18, MAIN_Z + 23}};


    /** The ceiling's fill, a dark green tile: from outside, under the glass, it is a plain green roof. */
    static final String TILE = "minecraft:dark_prismarine";
    /** Its posts and arches' ground, over the machines' heads. */
    private static final String TEAL = "minecraft:warped_planks";
    /** Four marble columns under the beams' crossings (x; rows), never before the video wall. */
    static final int[] COLUMN_Z = {BEAM_Z[0], BEAM_Z[3]};

    /** How far along a wall (its first and last places inside are 1 and 30, or their rows): 0 in the corners, 14 in the middle. */
    private static int wall(int along) {
        return Math.min(along - 1, 30 - along);
    }

    /** Whether a marble pilaster stands there: in the corners, every seven, and a pair in the middle of the wall. */
    private static boolean post(int along) {
        return Math.floorMod(wall(along), 7) == 0;
    }

    /** Whether nothing may hang there (from the video wall's rows to its viewers): under the ceiling east of the columns. */
    private static boolean beforeScreen(int i, int k) {
        return i > BEAM_X[1] && k >= VIDEO_Z0 - 1 && k <= VIDEO_Z0 + VIDEO_W;
    }

    /**
     * A whole floor over the children's rooms, walls with no window in them, an opaque ceiling under a roof of glass. With
     * the Parlor switched off it stands empty under the attic.
     */
    private void shell() {
        int z0 = MAIN_Z;
        int z1 = b.z1 + 1;
        for (int i = 0; i <= 31; i++) {
            for (int k = z0; k <= z1; k++) {
                boolean edgeX = i == 0 || i == 31;
                boolean edgeZ = k == z0 || k == z1;
                boolean rim = i <= 1 || i >= 30 || k <= z0 + 1 || k >= b.z1;
                set(i, FLOOR, k, edgeX || edgeZ ? WHITE : rim ? MAT : OAK); // the machines stand on a dark stone rim
                set(i, ROOF, k, CLEAR);
                set(i, CEILING, k, edgeX || edgeZ ? WHITE : TILE);
                if (!edgeX && !edgeZ) {
                    continue;
                }
                for (int j = FLOOR + 1; j <= TOP; j++) {
                    set(i, j, k, skin(edgeX && edgeZ ? 1 : edgeZ ? i : k - z0, j));
                }
            }
        }
        lining();
        ceiling();
        carpet();
    }

    /**
     * The outer walls, whole blocks with no window and no lamp in them: from outside a plain white upper
     * storey with the hall's blue hangings under a green roof, and nothing that says there is a room. Their foot is the
     * machines' wall inside: white marble with a dark band, a pilaster every seven.
     */
    private static String skin(int along, int j) {
        int m = Math.floorMod(wall(along), 7);
        if (m == 0) {
            return j == FLOOR + 1 ? CHISELED : j == FLOOR + 4 ? GOLD : PILLAR;
        }
        if (j == FLOOR + 2 || j == FLOOR + 3) {
            return TILE; // a dark band behind the machines, of the roof's tiles
        }
        return m >= 2 && m <= 5 && j >= FLOOR + 6 && j <= TOP - 2 ? j == TOP - 2 ? GOLD : wool("blue") : WHITE;
    }

    /** Its lining, a block in from the outer walls and over the machines' heads: nothing of it shows outside. */
    private void lining() {
        int z0 = MAIN_Z + 1;
        for (int i = 1; i <= 30; i++) {
            for (int k = z0; k <= b.z1; k++) {
                boolean end = k == z0 || k == b.z1;
                if (i != 1 && i != 30 && !end) {
                    continue;
                }
                for (int j = FLOOR + 5; j <= TOP; j++) {
                    set(i, j, k, bay(end ? i : k - MAIN_Z, j));
                }
            }
        }
    }

    /** The lining: dark green between white pilasters with gold capitals, a gilded arch of warm lamps in each bay. */
    private static String bay(int along, int j) {
        int m = Math.floorMod(wall(along), 7);
        if (j == TOP) {
            return m == 0 ? GOLD : WHITE; // the cornice
        }
        if (m == 0) {
            return j == TOP - 1 || j == FLOOR + 5 ? GOLD : PILLAR;
        }
        int d = Math.abs(2 * m - 7); // 5, 3, 1, 1, 3, 5
        int foot = FLOOR + 5;
        return d == 1 && j >= foot && j <= foot + 2 ? WARM : d <= 3 && j == foot + 3 || d == 1
                && j == foot + 4 || d == 3 && j >= foot && j < foot + 3 ? GOLD : TEAL;
    }

    /**
     * The ceiling: white beams between dark green coffers, a gilded star of warm lamps in each; beside the
     * attic they hang a block lower (a lamp in the ceiling itself would shine out of the roof there), but before the video
     * wall, where all is dark and open to the top.
     */
    private void ceiling() {
        for (int i = 2; i <= 29; i++) {
            for (int k = MAIN_Z + 2; k <= b.z1 - 1; k++) {
                boolean beam = in(BEAM_Z, k);
                if (!beforeScreen(i, k) && (beam || i < BEAM_X[0] || i > BEAM_X[1])) {
                    set(i, TOP, k, beam ? "minecraft:quartz_pillar[axis=x]" : TILE);
                }
            }
        }
        for (int i : BEAM_X) {
            for (int k = MAIN_Z + 2; k <= b.z1 - 1; k++) {
                set(i, TOP, k, in(BEAM_Z, k) ? GOLD : "minecraft:quartz_pillar[axis=z]");
            }
        }
        for (int i : new int[]{BEAM_X[0] + 5, BEAM_X[1] - 5}) { // the ribs between the three rows of coffers
            for (int k = MAIN_Z + 1; k <= b.z1; k++) {
                set(i, CEILING, k, WHITE);
            }
        }
        for (int n = 0; n < 5; n++) {
            int k = MAIN_Z + 3 + 6 * n; // each coffer's middle row
            for (int i : new int[]{10, 15, 20}) {
                star(i, CEILING, k);
            }
            star(4, TOP, k);
            if (!beforeScreen(26, k)) {
                star(26, TOP, k);
            }
        }
    }

    /** A gilded star of two warm lamps (the west one at i). */
    private void star(int i, int j, int k) {
        for (int a = 0; a <= 1; a++) {
            set(i + a, j, k, WARM);
            set(i + a, j, k - 1, GOLD);
            set(i + a, j, k + 1, GOLD);
        }
        set(i - 1, j, k, GOLD);
        set(i + 2, j, k, GOLD);
    }

    /** The gold flowers in the carpet (their middles: x, z), in the open floor north and south of the rugs. */
    private static final int[][] FLOWERS = {{5, MAIN_Z + 5}, {27, MAIN_Z + 6}, {5, MAIN_Z + 26}, {10, MAIN_Z + 26},
            {25, MAIN_Z + 26}};

    /** The carpet over hidden lights: red in a gold edge, a gold flower here and there. */
    private void carpet() {
        for (int i = 2; i <= 29; i++) {
            for (int k = MAIN_Z + 2; k <= b.z1 - 1; k++) {
                boolean edge = i == 2 || i == 29 || k == MAIN_Z + 2 || k == b.z1 - 1;
                set(i, FLOOR + 1, k, edge ? carpet("yellow") : PARLOR_CARPET);
                if (Math.floorMod(i, 3) == 2 && Math.floorMod(k - MAIN_Z, 3) == 2) {
                    set(i, FLOOR, k, LAMP);
                }
            }
        }
        for (int[] f : FLOWERS) {
            set(f[0], FLOOR + 1, f[1], carpet("yellow"));
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                set(f[0] + d[0], FLOOR + 1, f[1] + d[1], carpet("orange"));
            }
        }
    }

    /** A black velvet rug in a gold edge. */
    private void rug(int i0, int i1, int k0, int k1) {
        for (int i = i0; i <= i1; i++) {
            for (int k = k0; k <= k1; k++) {
                set(i, FLOOR + 1, k, i == i0 || i == i1 || k == k0 || k == k1 ? carpet("yellow") : LOUNGE_RUG);
            }
        }
    }

    /** The four columns under the crossings of the beams. */
    private void columns() {
        for (int i : BEAM_X) {
            for (int k : COLUMN_Z) {
                for (int j = FLOOR + 1; j < TOP; j++) {
                    set(i, j, k, j == FLOOR + 1 ? CHISELED : j == TOP - 1 ? GOLD : PILLAR);
                }
            }
        }
    }

    /**
     * Plan 17, the high Parlor (0.61.0; the owner: "we need to make the ceilings much taller ... Maybe we remake the
     * parlor again to give it more space?"): the whole upstairs, 30 x 30, nine blocks of air from the carpet to
     * the beams (twelve before plan 20: the children's rooms under it grew), like with like:
     * <ul>
     *   <li><b>the door and the races</b> (the north middle): the arrival on the room's middle line, Mob Races' table
     *   (the same table, block for block, moved as one piece onto the middle line) with clear rows all round it, a
     *   lantern on a chain over its south corners; two high tables with stools in the north-east corner to watch
     *   from.</li>
     *   <li><b>the machines</b> down the west wall, three apart: the Wheel, Coin Flip, Bingo Night, Video Poker, then
     *   in the slots corner both Ore Slots and Creeper Fuse (where they were), the back row's slot machines and the
     *   Scratch Ticket's booth (where they were); a lane three wide in front.</li>
     *   <li><b>the card corner</b> (the west middle): four card tables in two rows of two, Twenty-One and Higher or
     *   Lower, then Texas Hold'em and a spare table set for the next card game, a lantern over each.</li>
     *   <li><b>the sports bar</b> (the east): a counter fourteen long with seven stools, and over it the media wall:
     *   the video wall high up ({@link #VIDEO_W} x {@link #VIDEO_H}, for the owner's Collins screen), the
     *   Sports Board under it over the counter, a score TV either side of the board, the score ticker along the video
     *   wall's foot; across the room the lounge's two rows of armchairs face it, and a third TV hangs over the room.</li>
     * </ul>
     * Chandeliers hang in the corners, never in front of the video wall. A machine's index in {@link ClubhousePlanner#PARLOR_GAMES} is
     * unchanged; only its place is new ({@code SideRooms} draws a moved machine again where it is now).
     */
    private void furnish() {
        int floor = FLOOR + 1;
        rug(CARDS_X0, CARDS_X1, CARDS_Z0, CARDS_Z1);
        columns();
        for (int[] t : TABLE) {
            ClubhousePlanner.cardTable(b, t);
        }
        ClubhousePlanner.cardTable(b, HOLDEM_TABLE);
        ClubhousePlanner.cardTable(b, SPARE_TABLE); // set and ready, no game on it yet: its chairs come after the others'
        for (int[] m : WALL) {
            set(m[0], FLOOR, m[1], MAT);
        }
        for (int[] m : WALL_MORE) {
            set(m[0], FLOOR, m[1], MAT);
        }
        ClubhousePlanner.raceTable(b);
        for (int[] p : PENDANTS) {
            pendant(p[0], p[1], HANG + 1);
        }
        for (int[] c : CHANDELIERS) {
            chandelier(c[0], c[1]);
        }
        crown();
        for (int[] p : PLANTERS) {
            set(p[0], floor, p[1], PLANTER);
            set(p[0], floor + 1, p[1], SHRUB);
        }
        for (int[] t : TABLES) { // a post with a top, a stool either side facing it
            set(t[0], floor, t[1], FENCE);
            set(t[0], floor + 1, t[1], SIDE_TABLE_TOP);
            b.seat(t[0] - 1, floor, t[1], STOOL, "RED", -90f);
            b.seat(t[0] + 1, floor, t[1], STOOL, "RED", 90f);
        }
        lounge();
        bar();
        fieldTable();
    }

    /**
     * Plan 22 (the owner: "a tabletop football field in the Parlor, like the Mob Races table. Walk around it and lean in"): the low
     * table for the little football field, nine blocks by four, on the free carpet behind the lounge: half a block high, so
     * that one looks down on the play and not along the grass, a barrier over it. A row is free all round it.
     */
    static final int FIELD_X0 = 13;
    static final int FIELD_Z0 = MAIN_Z + 25;
    static final int FIELD_LONG = 9;
    static final int FIELD_DEEP = 4;
    static final String FIELD_TABLE = "minecraft:dark_oak_slab[type=bottom,waterlogged=false]";

    private void fieldTable() {
        for (int i = FIELD_X0; i < FIELD_X0 + FIELD_LONG; i++) {
            for (int k = FIELD_Z0; k < FIELD_Z0 + FIELD_DEEP; k++) {
                set(i, FLOOR + 1, k, FIELD_TABLE);
                set(i, FLOOR + 2, k, ClubhousePlanner.BARRIER);
            }
        }
    }

    /** A lantern on a chain at (i, j, k), the chain up to the beams (never through one). */
    private void pendant(int i, int k, int j) {
        for (int y = j + 1; y <= TOP; y++) {
            if (b.get(i, y, k).equals(AIR)) {
                set(i, y, k, CHAIN);
            }
        }
        set(i, j, k, HANGING);
    }

    /** A chandelier: a lamp in a gold cross, candles on its ends and lanterns under them, {@value #HANG} + 1 the lowest. */
    private void chandelier(int ci, int ck) {
        int hub = HANG + 2;
        for (int j = hub + 1; j <= TOP; j++) {
            if (b.get(ci, j, ck).equals(AIR)) {
                set(ci, j, ck, CHAIN);
            }
        }
        set(ci, hub, ck, WARM);
        for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(ci + a[0], hub, ck + a[1], GOLD);
            set(ci + a[0], hub + 1, ck + a[1], CANDLES);
            set(ci + a[0], hub - 1, ck + a[1], HANGING);
        }
    }

    /** The great chandelier over Mob Races' table, on the room's middle line: a gold star with ten lanterns under it. */
    private void crown() {
        int k = MAIN_Z + 5;
        int hub = HANG + 2;
        for (int i = 15; i <= 16; i++) {
            set(i, hub + 2, k, CHAIN);
            set(i, hub + 1, k, GOLD);
            set(i, hub, k, WARM);
            for (int d = -1; d <= 1; d += 2) {
                set(i, hub, k + d, GOLD);
                set(i, hub - 1, k + d, HANGING);
                set(i, hub + 1, k + d, CANDLES);
            }
        }
        for (int a = 1; a <= 2; a++) {
            both(16 + a, hub, k, GOLD);
            both(16 + a, hub + 1, k, CANDLES);
            both(16 + a, hub - 1, k, HANGING);
        }
    }

    /** The lounge: its rug, its armchairs facing the media wall (east), side tables and floor lamps. */
    private void lounge() {
        int floor = FLOOR + 1;
        rug(LOUNGE_X0, LOUNGE_X1, LOUNGE_Z0, LOUNGE_Z1);
        for (int[] c : LOUNGE_CHAIRS) {
            ClubhousePlanner.armchair(b, c[0], floor, c[1], "west", "RED");
        }
        for (int[] t : LOUNGE_TABLES) {
            set(t[0], floor, t[1], FENCE);
            set(t[0], floor + 1, t[1], SIDE_TABLE_TOP);
        }
        for (int[] l : LOUNGE_LAMPS) {
            set(l[0], floor, l[1], FENCE);
            set(l[0], floor + 1, l[1], STANDING);
        }
    }

    /**
     * The sports bar: the counter and its stools, the media wall (the video wall, the score TVs, the board's dark
     * ground) and the hanging TV.
     */
    private void bar() {
        int floor = FLOOR + 1;
        for (int k = BAR_Z0; k <= BAR_Z1; k++) {
            set(BAR_X, floor, k, k == BAR_Z0 || k == BAR_Z1 ? GOLD : k % 2 == 0 ? WHITE : PILLAR);
        }
        for (int k : STOOL_Z) {
            b.seat(BAR_X - 1, floor, k, STOOL, "RED", -90f);
        }
        for (int k = MEDIA_Z0; k <= MEDIA_Z1; k++) {
            for (int j = floor; j <= TOP; j++) {
                boolean post = k == MEDIA_Z0 || k == MEDIA_Z1 || k == VIDEO_Z0 - 2;
                set(MEDIA_X, j, k, mediaScreen(j, k) ? TV_SCREEN : post ? j == floor || j == VIDEO_Y0 - 1 || j == TOP ? GOLD
                        : PILLAR : TV_FRAME);
            }
        }
        for (int k : new int[]{MEDIA_Z0 - 2, MEDIA_Z0 - 1, MEDIA_Z1 + 1, MEDIA_Z1 + 2}) { // a red curtain either side
            for (int j = floor; j <= TOP; j++) {
                set(MEDIA_X, j, k, j == TOP ? GOLD : k % 2 == 0 ? wool("red") : "minecraft:red_nether_bricks");
            }
        }
        int k = HANG_TV_Z;
        for (int j = HANG; j <= HANG + 1; j++) {
            for (int i = HANG_TV_X0 - 1; i <= HANG_TV_X0 + HANG_TV_W; i++) {
                boolean post = i == HANG_TV_X0 - 1 || i == HANG_TV_X0 + HANG_TV_W;
                set(i, j, k, post ? TV_FRAME : TV_SCREEN);
            }
        }
        for (int i : new int[]{HANG_TV_X0 - 1, HANG_TV_X0 + HANG_TV_W}) {
            for (int j = HANG + 2; j < TOP; j++) {
                set(i, j, k, CHAIN); // hung from the beam on two chains
            }
        }
    }

    /** Whether a block of the media wall (at height j, row k) is a screen: the video wall's or a score TV's. */
    static boolean mediaScreen(int j, int k) {
        boolean video = k >= VIDEO_Z0 && k < VIDEO_Z0 + VIDEO_W && j >= VIDEO_Y0
                && j < VIDEO_Y0 + VIDEO_H;
        boolean tv = false;
        for (int z : WALL_TV_Z) {
            tv |= k >= z && k <= z + 1 && j >= FLOOR + 2 && j <= FLOOR + 3;
        }
        return video || tv;
    }
}
