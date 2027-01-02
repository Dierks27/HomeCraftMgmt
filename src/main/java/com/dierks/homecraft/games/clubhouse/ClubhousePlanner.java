package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.feast.FeastRules;
import com.dierks.homecraft.games.chance.mobraces.RaceTrack;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Makes the Clubhouse (CLUBHOUSE-SPEC §1): one room in the sky, 32 x 16 x 32, where racers wait before a race and
 * hang out after it.
 *
 * <p><b>A golf club (0.40.0, plan 4; the owner: "more clubhouse-like, like a golf club").</b> Dark-oak panelling to
 * the chair rail, cream plaster (calcite) above, tall paned windows, a dark-oak crown and a coffered ceiling of
 * dark-oak beams under the glass roof. Two rows of tall columns (x 8 and x 23) split it into rooms without hiding the
 * boards, which hang 7 to 12 blocks up on the four walls, each on a framed dark panel like a club's leaderboard:
 * <ul>
 *   <li><b>The Great Hall</b> (the middle, north): the podium on a green under the results board (2 x 2 plinths,
 *   gold, iron and copper, so 1st stands on the room's middle line); a red runner up the aisle; two 3 x 5 banquet
 *   tables, white cloth, chairs with gaps between them, ten plates on each (the Feast's plates on the outer rows,
 *   candles down the middle); a 3 x 3 table south of each, centred on the same line, the Feast Pot (a cauldron)
 *   in the middle of the west one, flowers on the east one; two chandeliers over the tables, green banners on the
 *   columns. The room to dress for a holiday.</li>
 *   <li><b>The 19th Hole</b> (the west wing): a bar with a back bar and stools, a reading nook with the jukebox
 *   in the middle of a wall of books, and armchairs by a brick fireplace.</li>
 *   <li><b>The Trophy Gallery</b> (the east wing): the trophy case on a dark-oak cabinet under the All-time records
 *   board, armchairs to look at it, a putting green with its flag in the north and a card table in the south.</li>
 *   <li><b>The Foyer</b> (the middle, south): sixteen arrival spots on a black and white marble floor under the Now
 *   playing board, each facing the podium.</li>
 * </ul>
 * The room is mirror-symmetric about its middle line (x 16.0, between blocks 15 and 16) where it can be: the hall,
 * the foyer, the windows, the columns and the beams; every odd-sized thing is centred on a line of its own.
 *
 * <p><b>Why it stays dark-mob free.</b> Plan 3 was glass because nothing a mob could spawn on was ever open to
 * the air. A mob only spawns at block light 0 (26.x), so plan 4 is lit instead: every block a mob could stand on
 * has block light over it, at night too ({@code ClubhousePlannerTest} floods the plan's light). Hidden sea
 * lanterns lie under the rugs and the runner; sconces on the columns and the walls, chandeliers, pendants, lamps,
 * candles and the fire do the rest. No way out by walking or jumping: the walls go up to a closed roof.
 *
 * <p><b>Cushions</b> (26.3): every chair, stool and armchair is a {@link #seats} spot; on a server with cushions the
 * room puts one on each ({@link ClubCushions}). On 26.2 the chairs are bare.
 *
 * <p>Pure and deterministic: the same box always gives the same plan (its {@link Plan#hash} is pinned by a test).
 * Every block's state is written whole (fences and panes join what they touch), so a verify never sees one change.
 */
public final class ClubhousePlanner {

    /**
     * The planner's version: part of the plan, so a change of the room is a change of plan. 2 (0.38.4): the
     * jukebox corner. 3 (0.38.6): the two feast tables. 4 (0.40.0): the golf club. 5 (0.41.0): the side rooms, the
     * Arcade Room and the Trophy Room, through two archways in the Foyer's south wall. 6 (0.41.1): carpet runners to the
     * side rooms in place of the stripes, dark cabinet mats, a whole floor under every armchair arm, cushions centred. 7
     * (0.42.0): the podium to the Trophy Room, the bar, the green, the jukebox alcove, the Arcade Room made over. 10:
     * Mob Races' table in the middle of the Game Parlor, the Parlor's red carpet and its bigger card tables. 11: the
     * Arcade Room filled out (the owner: "it looks very empty"): a second race table for the kid race, nine cabinet
     * mats (one for every kid game and The Floor Is Lava's), a bright rug round the table, a ball pit, a plush case,
     * bean bags and coloured lamps. 12: no ball pit (the owner: it "just sits on the floor ... a weird thing kind of
     * sitting in the hallway"). 13: the side rooms' wing grown 16 rows to the south (the owner: "make the place larger
     * so all these things can fit comfortably ... We want to fill the space"): a walled ball pit, a bean-bag nook, a
     * prize-and-plush corner, four spare cabinet places and a viewing area for the kid race downstairs; a lounge, room
     * for two more card tables and the sportsbook's wall upstairs; the Trophy Room and the secret room longer. 14
     * (0.57.0): Texas Hold'em's card table on the first spare table's place, and a mat under each of the three new
     * machines on the Parlor's walls (Bingo Night, Video Poker, Creeper Fuse); a wing at its old size is unchanged. 15
     * (0.59.0; the owner: "The rooms all have to be organized except the main room and the arcade. The trophy room is
     * massive now and very empty ... The Parlor needs to be reworked as well"): the grown wing's Trophy Room is the Kids'
     * Party Room ({@link #partyRoom}: a dance floor, a trampoline, the Mini World with its hedge maze and dollhouse, the
     * trophies at its far end), the grown Parlor laid out again round Mob Races' table ({@link #grownParlor}: a card
     * corner, the machines down the east wall, the slots corner, the sports corner and its lounge), and the secret room
     * tidied to match (its trophies at its far end, a runner to its big cup). The main room, the Arcade Room and Mob
     * Races' table are block for block as they were, and a wing kept at its old size is still plan 12's room. 16
     * (0.60.0; the owner: "For the bar, can you make several TVs?"): three TVs in the grown Parlor's sports corner
     * ({@link #sportsTvs}): one in the east wall beside the Sports Board, and two hung from the beams either end of the
     * lounge, a screen on each side; and a video wall seven by four set into the east wall's bare north end, for the
     * owner's Collins screen ({@link #videoWall(Box)}). Nothing else moved, and a wing kept at its old size is still
     * plan 12's room. 17 (0.61.0), two remakes in one plan. Downstairs (the owner: "Mini World is a HIT! Can we make it
     * larger and a bit more fun areas?"): the grown wing's Mini World runs on south over what was the Party Room's trophy
     * end, to the back wall ({@link #miniWorld(Builder)}): a meadow with the Mouse House (its mouse hole, a secret room
     * only the tiniest fit into, and a slide-out window), the castle with its lookout and its slide, a toadstool, and a
     * cave with the secret room's tiny door at its back; the garden path ends at the side doorway, and a shrink-bottle
     * stand stands by the Mini World's doorways; the party floor, the trampoline, the maze and the doll's house are as
     * they were. The podium and the record pedestals leave the Party Room for the trophy hall upstairs, in the secret
     * room's front half ({@link TrophyHall}). Upstairs (the owner: "the parlor is great - but we need to make the
     * ceilings much taller ... the TV is in a weird spot ... Maybe we remake the parlor again to give it more space?"):
     * the high Parlor ({@link SecretParlor}). The box grows {@value #HIGH_Y} high over its whole footprint (the 14 rows
     * over it claimed on their own, {@code ClubhouseRoom#LOFT_CLAIM_KEY}); the Parlor takes the whole upstairs, 30 x 30
     * and 12 blocks of clear air under a beamed ceiling and a glass roof, laid out again with the video wall high over
     * the sports bar's counter; the secret trophy room moves up into a hidden attic over the Parlor's back half
     * ({@link #attic}), the same room with the trophy hall in its front half. A box of the old height (its 14 rows not
     * claimed) keeps plan 16's Parlor and secret room where they were (the trophy hall in the secret room's front half),
     * and a wing kept at its old size is still plan 12's room. 18 (0.68.0; the owner, with a picture of the winner's
     * head at a beam: "it needs to be moved so we're not right underneath that pillar, or the roof needs to be taller,
     * or the podium needs to be shorter"): the trophy hall's podium moves three rows back, to the row midway between
     * two beams ({@link #HALL_PODIUM_Z}), and is lower ({@link #HALL_PODIUM_TOP}: two blocks, one, and a half), because
     * the hall is five blocks of air under a glass roof that is the top of the box: on the old podium's gold step,
     * three high, a head was in the beams' row with the glass on it and the next beam at its face. Now every step has a
     * standing player's two blocks and one more to spare, clear to the glass. Nothing else moved; a wing kept at its
     * old size (its podium downstairs, in a room seven high) is still plan 12's room, block for block. 19 (0.69.0; the
     * owner, of the trophy hall: "that trophy room looks really rough still"): the trophy hall made over
     * ({@link TrophyHall}): a white hall with an arch and a colour for each record, one stage with a champion's arch, a
     * bench of three either side of it, lit ledges and the big cup before a sunrise of glass. In the attic it has a glass
     * dome over the podium: the box grows {@value TrophyHall#DOME_ROWS} rows more ({@link #DOME_Y}), claimed on their own
     * ({@code ClubhouseRoom#DOME_CLAIM_KEY}); a box without them, or at the old height, has the same hall under a low
     * ceiling of coloured glass. Everything with a place keeps it but for half a block to the middle line, and the
     * records, a pillar between them now; no other room changed, and a wing kept at its old size is still plan 12's room.
     * 20 (the owner, of the trophy hall: "that clubhouse is MILES ahead of what it was", and of the rest: "Kind of clean
     * up the whole place"): in a tall box the house is new but for that hall ({@link GrandHall}, {@link KidsWing},
     * {@link SecretParlor}): one high hall under a vault of glass with galleries all round it, the children's two rooms
     * nine blocks high with a skywalk over them, and the Parlor two blocks higher, shut from every side (the owner: "The
     * casino stuff has to stay in a secret space though - I dont want kids in there"). A lower box keeps plan 19's rooms, its Parlor's ceiling closed under the glass.
     * 21 (the owner: "make the door into the trophy room in the center of the room and take the podium and move that to
     * the other side"), in every box with a trophy hall, and nothing else: its door is in the middle of the east wall
     * under the dome, its podium against the north wall facing south, the floor between free ({@link TrophyHall}); a hall
     * the owner saved before is {@link Hall#PLAN_19}.
     * 22 (the owner: "a tabletop football field in the Parlor"): the high Parlor's low table behind the lounge, in the place of two
     * of the carpet's flowers ({@link SecretParlor#FIELD_X0}), and nothing else.
     */
    public static final int ALGO = 22;
    /** The plan's "slot" name. */
    public static final String SLOT = "clubhouse";

    /** The main room's depth (z): the side rooms are south of it, in the box's last {@value #ANNEX_Z} rows. */
    public static final int MAIN_Z = 32;
    /** Plan 13: the side rooms' wing, 32 rows deep (16 from 0.41.0 to plan 12). */
    public static final int ANNEX_Z = 32;
    /**
     * The wing's depth before plan 13. A server whose 16 new rows can't be claimed (another games area too near, or
     * blocks that aren't the Clubhouse's in them) keeps its side rooms at this depth: the same rooms as plan 12.
     */
    public static final int OLD_ANNEX_Z = 16;
    /** The rows plan 13 added to the wing, claimed on their own ({@code ClubhouseRoom#WING_CLAIM_KEY}). */
    public static final int WING_Z = ANNEX_Z - OLD_ANNEX_Z;
    /** The side rooms' walls stand up to here; their glass roof is on top (they are lower than the main room). */
    public static final int SIDE_TOP = 7;
    public static final int SIDE_ROOF = 8;
    /**
     * The archways (0.41.0) in the Foyer's south wall (z = minZ + 31): three wide, three high, open (no door). The
     * Arcade Room's at x 11-13, the Trophy Room's at x 18-20 (mirrors); the colour path to each runs up its middle.
     */
    static final int ARCH_ARCADE_X0 = 11;
    static final int ARCH_TROPHY_X0 = 18;
    static final int ARCH_W = 3;
    static final int ARCH_H = 3;
    /** The first row of the Foyer (the path starts there). */
    static final int FOYER_Z0 = 19;
    /** The side rooms' west walls (x offsets): the Arcade Room's at 0, the Trophy Room's at 16; each 16 wide. */
    static final int ARCADE_X0 = 0;
    static final int TROPHY_X0 = 16;
    /** The side rooms' first and last rows of air (z offsets): plan 13's wing; {@link #z1} for a given box. */
    static final int SIDE_Z0 = MAIN_Z;
    static final int SIDE_Z1 = MAIN_Z + ANNEX_Z - 2;
    /** The last row of air of a wing kept at its old size (plan 12's {@code SIDE_Z1}). */
    static final int OLD_SIDE_Z1 = MAIN_Z + OLD_ANNEX_Z - 2;

    /** The side rooms' last row of air in {@code box} (z offset): its south wall is the row after. */
    static int z1(Box box) {
        return box.sizeZ() - 2;
    }

    /** Whether {@code box} has plan 13's grown wing (a box of the old depth keeps plan 12's rooms). */
    static boolean grown(Box box) {
        return box.sizeZ() == MAIN_Z + ANNEX_Z;
    }

    /**
     * Plan 17: the box's height with the high Parlor: the main room's {@value ClubhouseSettings#SIZE_Y} and the 14 rows
     * over it (the loft), so the upstairs can rise over the main room's roof. Only a grown wing has it.
     */
    public static final int HIGH_Y = 30;
    /** Plan 19: the tall box's height with the trophy hall's dome: {@value TrophyHall#DOME_ROWS} rows more. */
    public static final int DOME_Y = HIGH_Y + TrophyHall.DOME_ROWS;

    /**
     * Whether {@code box} is the tall one: the grown wing with the high Parlor and the attic over it (plan 19: with or
     * without the dome's rows). Plan 20's house is this box's ({@link GrandHall}, {@link KidsWing}, {@link SecretParlor});
     * the constants here are the lower boxes', and every function that gives a place chooses by the box it is asked for:
     * give it the whole box ({@link ClubhouseSite#box}), never the main room's alone.
     */
    static boolean high(Box box) {
        return (box.sizeY() == HIGH_Y || box.sizeY() == DOME_Y) && grown(box);
    }

    /** The top row of air in {@code box}'s side rooms, and the upstairs rooms' floor over them. */
    static int sideTop(Box box) {
        return high(box) ? KidsWing.TOP : SIDE_TOP;
    }

    static int upFloor(Box box) {
        return high(box) ? SecretParlor.FLOOR : UP_FLOOR;
    }

    /** Whether {@code box} has room for the trophy hall's dome (plan 19). */
    static boolean domed(Box box) {
        return box.sizeY() == DOME_Y && grown(box);
    }

    /**
     * The Arcade Room's cabinet places (x, z offsets, yaw), {@value #CABINETS} (0.42.0): two facing rows down the side
     * walls, the east row facing west and the west row facing east, taken in turn from the archway's end. Nothing of a
     * cabinet is in the plan but its coloured mat in the floor: the cabinet is a model (an entity) you can walk up to.
     * Plan 11 adds three places after the first six (whose order and places stay as they were): the west wall's
     * north end and both walls' south ends, so every kid game has a cabinet of its own and The Floor Is Lava one more.
     * The east wall's north end stays free: it is the archway's way in. Plan 13 adds four spare places after those
     * nine, down the grown wing's side walls (a mat waits on each until a game takes it); a wing kept at its old size
     * has the first {@value #OLD_CABINETS}.
     */
    static final int[][] CABINET_AT = {{14, 36, 90}, {1, 36, -90}, {14, 39, 90}, {1, 39, -90}, {14, 42, 90},
            {1, 42, -90}, {1, 33, -90}, {14, 45, 90}, {1, 45, -90}, {14, 48, 90}, {1, 48, -90}, {14, 51, 90},
            {1, 51, -90}};
    /** 0.42.0: the Arcade Room's prize counter (x 5-10) and claw machines (x 2 and 13) on its back row. */
    static final int PRIZE_X0 = 5;
    static final int PRIZE_X1 = 10;
    static final int[] CLAW_X = {2, 13};
    /** Plan 13: in the grown wing the claw machines flank the prize counter (the corners are the nooks'). */
    static final int[] GROWN_CLAW_X = {4, 11};
    /**
     * 0.42.0: the Trophy Room's beams (across, at these rows) and banners (on the side walls). (Plan 13's longer room had
     * two more of each; plan 15 made it the Party Room, with its own: {@link #PARTY_BEAM_Z}, {@link #PARTY_BANNERS}.)
     */
    static final int[] TROPHY_BEAM_Z = {38, 44};
    static final int[] TROPHY_BANNER_Z = {35, 41};
    /** Every cabinet place there can be (plan 13: nine and four spares), and a wing at its old size's. */
    public static final int CABINETS = 13;
    public static final int OLD_CABINETS = 9;

    /** The claw machines' columns in {@code box}. */
    static int[] clawX(Box box) {
        return grown(box) ? GROWN_CLAW_X : CLAW_X;
    }
    /**
     * The Trophy Room's pedestals: the podium for last week's top three at the back (2 x 1 plinths, 1st in the middle
     * and highest, gold, iron and copper as the hall's; the trophy on the west block, the holder's head on the east),
     * then {@value #RECORD_PEDESTALS} record pedestals (quartz, one high), four on each side wall, each a trophy block
     * and, south of it, its head block.
     */
    static final int[] ROOM_PODIUM_X = {23, 26, 20};
    static final int[] ROOM_PODIUM_HEIGHT = {3, 2, 1};
    static final int ROOM_PODIUM_Z = OLD_SIDE_Z1;
    static final int[] RECORD_Z = {33, 36, 39, 42};

    /** The podium's row in {@code box}: the Trophy Room's back row (plan 13: it moved back with the wall). */
    static int podiumZ(Box box) {
        return z1(box);
    }
    static final int RECORD_WEST_X = 17;
    static final int RECORD_EAST_X = 30;
    public static final int RECORD_PEDESTALS = 8;

    /** The walls stand from the floor up to here (above the floor's own layer); the roof is on top. */
    public static final int WALL_TOP = 14;
    public static final int ROOF = 15;
    /** The pedestals: heights (1st, 2nd, 3rd), their west column (each is 2 x 2), and their north row. */
    public static final int[] PODIUM_X = {15, 12, 18};
    public static final int PODIUM_Z = 2;
    /** 0.42.0: the hedge under the results board, x 13 to 18 (mirrors). */
    static final int HEDGE_X0 = 13;
    /** The arrival spots: a 4 x 4 grid on the foyer's marble, mirror-symmetric, three or more apart. */
    static final int[] SPAWN_X = {10, 14, 17, 21};
    static final int[] SPAWN_Z = {20, 23, 26, 29};
    /** The results panel on the north wall's inside (x offsets, y offsets): the board hangs on it. */
    static final int PANEL_X0 = 10;
    static final int PANEL_X1 = 21;
    static final int PANEL_Y0 = 7;
    static final int PANEL_Y1 = 11;
    /** The other walls' board panels: along 9..22 (the boards are 14.1 wide, centred on the wall). */
    static final int SIDE_PANEL_0 = 9;
    static final int SIDE_PANEL_1 = 22;
    /** The jukebox (0.38.4): in the 19th Hole's reading nook, in the middle of its wall of books. */
    static final int JUKEBOX_X = 1;
    static final int JUKEBOX_Y = 1;
    static final int JUKEBOX_Z = 16;
    /** 0.42.0: the brewing stand at the bar counter's south end. */
    static final int BREWING_Z = 10;
    /** The bar's stools (x, z), in every house: where a regular sits for a drink. */
    static final int[][] BAR_STOOLS = {{5, 3}, {5, 5}, {5, 7}, {5, 9}};

    /** Whether the main room's seat {@code s} is one of the bar's stools. */
    static boolean barStool(Box box, Seat s) {
        for (int[] at : BAR_STOOLS) {
            if ((int) Math.floor(s.x()) == box.minX() + at[0] && (int) Math.floor(s.z()) == box.minZ() + at[1]
                    && s.y() < box.minY() + 2) {
                return true;
            }
        }
        return false;
    }

    /**
     * The trophy case (0.38.4; the east wall since 0.40.0, under the All-time records board): item frames on the
     * east wall's inner face (x = minX + {@value #TROPHY_X}), over the cabinet, from z = minZ + {@value #TROPHY_Z0}
     * every {@value #TROPHY_STEP}, at most {@link ClubBoard#MAX_ROWS}. They face west.
     */
    static final int TROPHY_X = 30;
    /** The putting green's cup (0.42.0: its pole, flag, ball and putter around it). */
    static final int GREEN_CUP_X = 27;
    static final int GREEN_CUP_Z = 4;
    static final int TROPHY_Y = 2;
    static final int TROPHY_Z0 = 9;
    static final int TROPHY_STEP = 2;
    static final int TROPHY_MAX = ClubBoard.MAX_ROWS;
    /**
     * The banquet tables (0.40.0): two 3 x 5 tables on the floor's layer + 1, x 11-13 (west) and 18-20 (east),
     * z 7-11, centred on x 12 and x 19 (mirrors); a plate over each block of the outer rows (x 11 and 13, 18 and
     * 20), {@value FeastRules#CELLS} in all; candles on the middle rows.
     */
    static final int FEAST_WEST_X0 = 11;
    static final int FEAST_EAST_X0 = 18;
    static final int FEAST_Z0 = 7;
    static final int FEAST_LEN = 5;
    static final int FEAST_PLATE_Y = 2;
    /** The 3 x 3 tables south of the banquet tables, on the same middle lines: the Feast Pot on the west one. */
    static final int ROUND_Z0 = 14;
    /** The Feast Pot's block: the middle of the west 3 x 3 table. */
    static final int POT_X = 12;
    static final int POT_Z = 15;
    /** The columns: two rows, the hall's sides, every five blocks. */
    static final int[] COLUMN_X = {8, 23};
    static final int[] COLUMN_Z = {5, 10, 15, 20, 25};
    /** The ceiling's beams (on the walls' top layer): along z at these x, along x at these z. */
    static final int[] BEAM_X = {4, 8, 12, 19, 23, 27};
    static final int[] BEAM_Z = {5, 10, 15, 20, 25};
    /** Windows: two pairs near each corner of every wall (the boards' panels take the middle), tall. */
    static final int[] WINDOW_ALONG = {2, 3, 5, 6, 25, 26, 28, 29};
    static final int WINDOW_Y0 = 5;
    static final int WINDOW_Y1 = 11;
    /** The fireplace's chimney breast on the west wall, z 24-28 (south of the My stats board): no windows behind. */
    static final int CHIMNEY_Z0 = 24;
    static final int CHIMNEY_Z1 = 28;

    // ---- the blocks --------------------------------------------------------------------------------

    public static final String AIR = "minecraft:air";
    public static final String PLANKS = "minecraft:dark_oak_planks";
    public static final String HALL_FLOOR = "minecraft:spruce_planks";
    public static final String MARBLE_WHITE = "minecraft:smooth_quartz";
    public static final String MARBLE_BLACK = "minecraft:polished_deepslate";
    public static final String PLASTER = "minecraft:calcite";
    public static final String PANEL = "minecraft:polished_deepslate";
    public static final String WINDOW = "minecraft:glass_pane";
    public static final String ROOF_GLASS = "minecraft:glass";
    public static final String LIGHT = "minecraft:sea_lantern";
    public static final String HANGING = "minecraft:lantern[hanging=true,waterlogged=false]";
    public static final String STANDING = "minecraft:lantern[hanging=false,waterlogged=false]";
    public static final String CHAIN = "minecraft:iron_chain[axis=y,waterlogged=false]";
    public static final String FENCE = "minecraft:dark_oak_fence";
    public static final String GOLD = "minecraft:gold_block";
    public static final String IRON = "minecraft:iron_block";
    public static final String COPPER = "minecraft:waxed_copper_block";
    public static final String CLOTH = "minecraft:white_wool";
    public static final String CABINET = "minecraft:stripped_dark_oak_wood";
    public static final String BRICKS = "minecraft:bricks";
    public static final String BOOKS = "minecraft:bookshelf";
    public static final String JUKEBOX = "minecraft:jukebox[has_record=false]";
    public static final String POT = "minecraft:water_cauldron[level=3]";
    public static final String FLOWERS = "minecraft:potted_flowering_azalea_bush";
    public static final String GREEN = "minecraft:moss_carpet";
    public static final String STAGE_RUG = "minecraft:green_carpet";
    public static final String RUNNER = "minecraft:red_carpet";
    public static final String RUG = "minecraft:brown_carpet";
    public static final String FELT = "minecraft:green_carpet";
    public static final String CUP = "minecraft:cauldron";
    public static final String PLANTER = "minecraft:moss_block";
    public static final String SHRUB = "minecraft:flowering_azalea";
    public static final String CANDLES = "minecraft:white_candle[candles=3,lit=true,waterlogged=false]";
    public static final String SCREEN = "minecraft:iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]";
    public static final String FIRE = "minecraft:campfire[facing=east,lit=true,signal_fire=false,waterlogged=false]";
    /** 0.41.0: the colour paths (the Arcade Room's blue, the Trophy Room's gold), the Arcade Room's floor and mats. */
    /**
     * 0.41.1: the runners to the side rooms, carpet three wide like the hall's red runner, square with the archways:
     * navy to the Arcade Room, gold to the Trophy Room (0.41.0's one-block concrete stripes looked "kinda weird").
     */
    public static final String PATH_ARCADE = "minecraft:blue_carpet";
    public static final String PATH_TROPHY = "minecraft:yellow_carpet";
    public static final String ARCADE_FLOOR = "minecraft:black_concrete";
    /** Where a cabinet stands (0.41.1: dark, never purple: 0.41.0's magenta read as the missing texture). */
    public static final String MAT = "minecraft:polished_blackstone";
    public static final String TROPHY_RUG = "minecraft:red_carpet";
    public static final String PEDESTAL = "minecraft:quartz_pillar[axis=y]";
    /** 0.42.0: the putting green's pole (a thin end rod, lit), the jukebox alcove's light, the arcade's roof and neon. */
    public static final String POLE = "minecraft:end_rod[facing=up]";
    public static final String ALCOVE = "minecraft:ochre_froglight[axis=y]";
    public static final String BREWING = "minecraft:brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]";
    public static final String TINTED = "minecraft:tinted_glass";
    static final String[] NEON = {"minecraft:ochre_froglight[axis=y]", "minecraft:verdant_froglight[axis=y]",
            "minecraft:pearlescent_froglight[axis=y]"};
    static final String[] CONFETTI = {"minecraft:cyan_concrete", "minecraft:lime_concrete", "minecraft:orange_concrete",
            "minecraft:light_blue_concrete"};
    public static final String CLAW = "minecraft:red_concrete";

    /** A log (or stripped log) along an axis. */
    static String log(String axis) {
        return "minecraft:stripped_dark_oak_log[axis=" + axis + "]";
    }

    /** A chair: dark-oak stairs, bottom half, their back ("facing") away from what the sitter looks at. */
    static String chair(String facing) {
        return "minecraft:dark_oak_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
    }

    /** A stool or a coffee table: a bottom dark-oak slab. */
    static final String STOOL = "minecraft:dark_oak_slab[type=bottom,waterlogged=false]";
    /** A ledge: a top dark-oak slab. */
    static final String LEDGE = "minecraft:dark_oak_slab[type=top,waterlogged=false]";

    /** An armchair's arm: an open dark-oak trapdoor, its board against the chair ({@code facing} away from it). */
    static String arm(String facing) {
        return "minecraft:dark_oak_trapdoor[facing=" + facing + ",half=bottom,open=true,powered=false,waterlogged=false]";
    }

    /** A wall banner (green, the club's colour) on a block, facing {@code facing}. */
    static String banner(String facing) {
        return "minecraft:green_wall_banner[facing=" + facing + "]";
    }

    /** A back-bar barrel or shelf, facing into the room. */
    static String barrel(String facing) {
        return "minecraft:barrel[facing=" + facing + ",open=false]";
    }

    static String shelf(String facing) {
        return "minecraft:dark_oak_shelf[facing=" + facing + ",powered=false,side_chain=unconnected,waterlogged=false]";
    }

    /**
     * The blocks that give light (26.x levels): what {@code ClubhousePlannerTest} floods the room's light from.
     * Candles give 3 a candle.
     */
    public static int lightOf(String blockData) {
        if (blockData == null) {
            return 0;
        }
        String id = id(blockData);
        return switch (id) {
            case "minecraft:sea_lantern", "minecraft:lantern", "minecraft:glowstone", "minecraft:ochre_froglight",
                 "minecraft:verdant_froglight", "minecraft:pearlescent_froglight", "minecraft:shroomlight" -> 15;
            case "minecraft:end_rod" -> 14;
            case "minecraft:light" -> { // the invisible light over Mob Races' table: its level is its state
                int at = blockData.indexOf("level=");
                int end = at < 0 ? -1 : at + 6;
                while (end >= 0 && end < blockData.length() && Character.isDigit(blockData.charAt(end))) {
                    end++;
                }
                yield at < 0 ? 15 : Integer.parseInt(blockData.substring(at + 6, end));
            }
            case "minecraft:brewing_stand" -> 1;
            case "minecraft:campfire" -> blockData.contains("lit=true") ? 15 : 0;
            default -> {
                if (id.endsWith("candle") && blockData.contains("lit=true")) {
                    int at = blockData.indexOf("candles=");
                    yield at < 0 ? 3 : 3 * (blockData.charAt(at + 8) - '0');
                }
                yield 0;
            }
        };
    }

    /**
     * Whether light passes through a block (for the flood: air, glass, panes, chains, lanterns, fences, carpets,
     * banners, candles, pots, plants and leaves, and the invisible barrier and light blocks over Mob Races' table, which
     * light passes as it does air). Everything else stops it: slabs, stairs and trapdoors too, though light can slip
     * past some of them in the game, so the flood never counts more light than there is.
     */
    public static boolean letsLight(String blockData) {
        String id = id(blockData);
        return id.equals(AIR) || id.equals(BARRIER) || id.equals("minecraft:light") || id.equals("minecraft:glass")
                || id.endsWith("_pane") || id.endsWith("chain")
                || id.equals("minecraft:lantern") || id.endsWith("_fence") || id.endsWith("_carpet")
                || id.endsWith("_banner") || id.endsWith("candle") || id.startsWith("minecraft:potted_")
                || id.equals(SHRUB) || id.equals("minecraft:iron_bars") || id.equals("minecraft:end_rod")
                || id.endsWith("_stained_glass") || id.endsWith("_leaves");
    }

    /**
     * The blocks a mob can never stand on: glass and panes, lanterns, chains, candles, carpets, banners, plants and
     * pots, fences (too narrow), a barrier (the game spawns nothing on one) and a light block (it is air to stand
     * on). A mob could stand on anything else if it were dark there.
     */
    public static boolean noFooting(String blockData) {
        String id = id(blockData);
        return id.equals(BARRIER) || id.equals("minecraft:light") || id.equals("minecraft:glass")
                || id.endsWith("_pane") || id.equals("minecraft:lantern")
                || id.endsWith("chain") || id.endsWith("candle") || id.endsWith("_carpet") || id.endsWith("_banner")
                || id.startsWith("minecraft:potted_") || id.equals(SHRUB) || id.endsWith("_fence")
                || id.equals("minecraft:iron_bars") || id.equals("minecraft:end_rod") || id.equals(TINTED)
                || id.endsWith("_stained_glass");
    }

    static String id(String blockData) {
        return blockData.contains("[") ? blockData.substring(0, blockData.indexOf('[')) : blockData;
    }

    /**
     * A cushion's place: on a chair, a stool or an armchair, the way its sitter faces (Minecraft yaw), and its colour
     * (a dye name: "GREEN").
     */
    public record Seat(double x, double y, double z, float yaw, String color) {
    }

    /** The 26.3 cushion's width (blocks): its footprint must stay on its seat block. */
    public static final double CUSHION_WIDTH = 1.0;

    /**
     * Which side rooms the plan has (0.41.0). A room that is off is not built at all: its half of the annex is air
     * and its archway stays wall, so the main room is exactly as it was on that side.
     */
    public record Rooms(boolean arcade, boolean trophy, boolean secret, boolean parlor) {
        public static final Rooms NONE = new Rooms(false, false, false, false);
        /** Every room: the two side rooms and (0.43.0) the two upstairs. */
        public static final Rooms BOTH = new Rooms(true, true, true, true);

        public Rooms {
            secret = secret && trophy; // the secret room's way in is in the Trophy Room
            parlor = parlor && arcade; // the Game Parlor stands on the Arcade Room's roof
        }

        /** 0.41.0's two side rooms alone. */
        public Rooms(boolean arcade, boolean trophy) {
            this(arcade, trophy, false, false);
        }

        public boolean any() {
            return arcade || trophy || secret || parlor;
        }
    }

    /** A place in the room: the block's middle at the floor's top ({@code y}), and the way it faces (yaw). */
    public record Place3(double x, double y, double z, float yaw) {
    }

    /**
     * A trophy pedestal (0.41.0): where the trophy stands (its feet: the pedestal's top), where its holder's head
     * stands (the block beside it), and the way both face. Its label hangs over {@code label} and its glass case stands
     * there while it is empty: where the trophy does, or, in the trophy hall's corners (plan 21), the pair's middle, so a
     * long name reaches neither the wall nor the podium.
     */
    public record Pedestal(Place3 trophy, Place3 head, Place3 label) {

        public Pedestal(Place3 trophy, Place3 head) {
            this(trophy, head, trophy);
        }
    }

    private ClubhousePlanner() {
    }

    /**
     * The Clubhouse in {@code box}: 32 x 16 x 64 with both side rooms (plan 13; 32 x 16 x 48, their old size, is
     * plan 12's rooms), or (0.41.0) 32 x 16 x 32, the main room alone.
     *
     * @throws IllegalArgumentException when the box isn't one of the Clubhouse's sizes
     */
    public static ClubhouseSite plan(Box box) {
        return plan(box, box != null && box.sizeZ() > MAIN_Z ? Rooms.BOTH : Rooms.NONE);
    }

    /** Whether {@code depth} is one the Clubhouse's box can have: the main room alone, or with its wing (either size). */
    static boolean depthOk(int depth) {
        return depth == MAIN_Z || depth == MAIN_Z + OLD_ANNEX_Z || depth == MAIN_Z + ANNEX_Z;
    }

    /**
     * The Clubhouse in {@code box} with the side rooms {@code rooms} (0.41.0). The main room is the box's first
     * {@value #MAIN_Z} rows; with a room, the box is {@value #ANNEX_Z} deeper (the wing; {@value #OLD_ANNEX_Z} where
     * the wing keeps its old size). A deeper box with no room leaves the wing air (a room switched off is cleared).
     *
     * @param box the Clubhouse box: 32 x 16 x 64 (plan 13), 32 x 16 x 48 (its wing at the old size), or 32 x 16 x 32
     *            with no side room
     * @throws IllegalArgumentException when the box isn't the Clubhouse's size, or a 32-deep box is given a room
     */
    public static ClubhouseSite plan(Box box, Rooms rooms) {
        Rooms r = rooms == null ? Rooms.NONE : rooms;
        boolean annex = box != null && box.sizeZ() > MAIN_Z;
        if (box == null || box.sizeX() != ClubhouseSettings.SIZE_X || !depthOk(box.sizeZ())
                || box.sizeY() != ClubhouseSettings.SIZE_Y && !high(box)) {
            throw new IllegalArgumentException("the Clubhouse box is " + ClubhouseSettings.SIZE_X + " x "
                    + HIGH_Y + " x " + ClubhouseSettings.SIZE_Z + " (or " + DOME_Y + " high with its dome, or " + ClubhouseSettings.SIZE_Y + " high, or "
                    + (MAIN_Z + OLD_ANNEX_Z) + " deep with its side rooms at their old size, or " + MAIN_Z
                    + " deep without them), not "
                    + (box == null ? "missing" : box.sizeX() + " x " + box.sizeY() + " x " + box.sizeZ()));
        }
        if (!annex && r.any()) {
            throw new IllegalArgumentException("the side rooms need the box's last " + ANNEX_Z + " rows");
        }
        Builder b = new Builder(box);
        List<ClubhouseSite.Spot> podium;
        if (b.high) { // plan 20
            GrandHall.build(b, r);
            KidsWing.build(b, r);
            HideFurniture.build(b, r);
            podium = GrandHall.podium(box); // for a house without its trophy hall
        } else {
            podium = lowRooms(b, r);
        }
        if (b.high) {
            if (r.parlor()) {
                SecretParlor.build(b);
            } else if (r.secret()) {
                SecretParlor.empty(b); // its hall stands empty under the attic, so nothing hangs in the air
            } else {
                KidsWing.roof(b, r);
            }
        }
        if (r.secret()) {
            secretRoom(b); // in a tall box its floor takes the place of the Parlor's glass roof there
        }
        if (r.parlor() && !b.high) {
            parlor(b);
        }
        if (r.parlor() && b.high) {
            SecretParlor.blind(b); // no eye is small enough to look through its floor or its wall
        }
        b.join();

        List<ClubhouseSite.Spot> spawns = new ArrayList<>();
        for (int k : b.high ? GrandHall.SPAWN_Z : SPAWN_Z) {
            for (int i : SPAWN_X) {
                spawns.add(b.spot(i, 1, k, b.high ? 0f : 180f));
            }
        }
        if (grown(box) ? r.secret() : r.trophy()) {
            // 0.42.0: "Photo time!" on the Trophy Room's podium; plan 17, a grown wing (its podium left the Party Room
            // for the Mini World): in the trophy hall upstairs, at the secret room's front (the attic's in a tall box;
            // with no secret room, on the main room's green, as with no Trophy Room)
            podium = roomPodium(box);
        }
        ClubhouseSite.Spot board = b.high ? GrandHall.results(box)
                : new ClubhouseSite.Spot(box.minX() + (PANEL_X0 + PANEL_X1 + 1) / 2.0,
                box.minY() + (PANEL_Y0 + PANEL_Y1 + 1) / 2.0 - 0.5, box.minZ() + 1.1, 0f);
        Box inside = mainInside(box);
        List<Box> more = new ArrayList<>();
        if (r.arcade()) {
            more.add(arch(box, true));
            more.addAll(arcadeBoxes(box));
        }
        if (r.trophy()) {
            more.add(arch(box, false));
            more.addAll(trophyBoxes(box));
        }
        if (b.high) {
            more.addAll(GrandHall.upperWays(box, r));
            more.addAll(HidePlaces.dugOut(box, r)); // the hiding places in the walls are rooms too
            if (r.arcade() && r.trophy()) {
                more.addAll(MouseHoles.air(box));
            }
        }
        if (r.secret()) {
            more.add(secretInside(box));
        }
        if (r.parlor()) {
            more.add(parlorInside(box));
        }
        List<String> summary = b.high ? List.of("the Clubhouse: " + box.describe(), spawns.size() + " arrival spots in "
                + "the great hall under its glass vault: the toy castle's bay, the 19th Hole (bar, fireside, putting "
                + "green), the dining tables and the Feast Pot, the Rose Corner (mirror, jukebox), and upstairs all round "
                + "it the library, the Trophy Gallery and the bridge" + (r.arcade() ? "; the Arcade Room" : "")
                + (r.trophy() ? "; the Kids' Party Room with the Mini World" : "")
                + (r.arcade() && r.trophy() ? "; the skywalk and its slide" : "")
                + (r.secret() ? domed(box) ? "; the trophy hall in the attic with its glass dome"
                : "; the trophy hall in the attic" : "") + (r.parlor() ? "; the Game Parlor, shut from every side" : ""),
                "plan " + ALGO) : List.of("the Clubhouse: " + box.describe(), spawns.size() + " arrival spots in the "
                + "foyer, the Great Hall with a podium of 3 and two banquet tables (feast tables, the Feast Pot), "
                + "the 19th Hole with its bar and a jukebox, the Trophy Gallery with a putting green"
                + (r.arcade() ? ", the Arcade Room" : "") + (r.trophy() ? grown(box)
                ? ", the Kids' Party Room (a dance floor, a trampoline, the Mini World to its back wall)"
                : ", the Trophy Room" : "")
                + (r.secret() ? domed(box) ? ", a secret room in the attic with a glass dome" : high(box)
                ? ", a secret room in the attic" : ", a secret room" : "")
                + (r.parlor() ? high(box) ? ", the high Game Parlor" : ", the Game Parlor" : ""),
                "plan " + ALGO);
        Plan plan = Plan.of(SLOT, ALGO, 0L, box, b.palette, b.ops, List.of(), List.of(), null, summary, 0);
        return new ClubhouseSite(plan, spawns, podium, board, inside, more);
    }

    /** The rooms of a box that isn't tall: plan 19's main room and wing, the podium's places on its green. */
    private static List<ClubhouseSite.Spot> lowRooms(Builder b, Rooms r) {
        shell(b);
        ceiling(b);
        floor(b);
        columns(b);
        List<ClubhouseSite.Spot> podium = hall(b);
        bar(b);
        gallery(b);
        foyer(b, r);
        if (r.arcade()) {
            arcadeRoom(b);
        }
        if (r.trophy()) {
            trophyRoom(b);
        }
        return podium;
    }

    /** An archway's first column in {@code box}: the Arcade Room's or the Party Room's; its width; its height. */
    static int archX0(Box box, boolean arcade) {
        return high(box) ? arcade ? GrandHall.ARCH_ARCADE_X0 : GrandHall.ARCH_PARTY_X0
                : arcade ? ARCH_ARCADE_X0 : ARCH_TROPHY_X0;
    }

    static int archW(Box box) {
        return high(box) ? GrandHall.ARCH_W : ARCH_W;
    }

    static int archH(Box box) {
        return high(box) ? GrandHall.ARCH_H : ARCH_H;
    }

    /** An archway's air (the row of blocks through the wall): part of the room for "in the Clubhouse". */
    static Box arch(Box box, boolean arcade) {
        int x0 = box.minX() + archX0(box, arcade);
        return new Box(x0, box.minY() + 1, box.minZ() + MAIN_Z - 1, x0 + archW(box) - 1, box.minY() + archH(box),
                box.minZ() + MAIN_Z - 1);
    }

    /** The main room's air in {@code box}, wall to wall, floor to its ceiling (plan 20: the great hall's, its galleries too). */
    static Box mainInside(Box box) {
        return new Box(box.minX() + 1, box.minY() + 1, box.minZ() + 1, box.maxX() - 1,
                box.minY() + (high(box) ? GrandHall.AIR_TOP : WALL_TOP), box.minZ() + MAIN_Z - 2);
    }

    /**
     * The Arcade Room's air in {@code box} (a box with its wing). In a tall box this is its floor's part, wall to wall
     * under the skywalk; the whole room is {@link #arcadeBoxes}.
     */
    public static Box arcadeInside(Box box) {
        return high(box) ? KidsWing.floor(box, true) : new Box(box.minX() + ARCADE_X0 + 1, box.minY() + 1,
                box.minZ() + SIDE_Z0, box.minX() + ARCADE_X0 + 14, box.minY() + SIDE_TOP, box.minZ() + z1(box));
    }

    /** The Trophy Room's (the Party Room's) air in {@code box}, as {@link #arcadeInside}; the whole room: {@link #trophyBoxes}. */
    public static Box trophyInside(Box box) {
        return high(box) ? KidsWing.floor(box, false) : new Box(box.minX() + TROPHY_X0 + 1, box.minY() + 1,
                box.minZ() + SIDE_Z0, box.minX() + TROPHY_X0 + 14, box.minY() + SIDE_TOP, box.minZ() + z1(box));
    }

    /** All of the Arcade Room's air (plan 20: a tall box's room is lower under the skywalk, which belongs to neither room). */
    public static List<Box> arcadeBoxes(Box box) {
        return high(box) ? KidsWing.room(box, true) : List.of(arcadeInside(box));
    }

    /** All of the Trophy Room's (the Party Room's) air. */
    public static List<Box> trophyBoxes(Box box) {
        return high(box) ? KidsWing.room(box, false) : List.of(trophyInside(box));
    }

    /** Whether feet at (x, y, z) are in the Arcade Room, or in the Trophy Room (the Party Room). */
    public static boolean inArcade(Box box, double x, double y, double z) {
        return HideArea.contains(arcadeBoxes(box), x, y, z);
    }

    public static boolean inTrophy(Box box, double x, double y, double z) {
        return HideArea.contains(trophyBoxes(box), x, y, z);
    }

    // ---- the shell -------------------------------------------------------------------------------

    /** The walls: panelling to the chair rail, plaster, windows, the board panels, the crown; the glass roof. */
    private static void shell(Builder b) {
        int last = ClubhouseSettings.SIZE_X - 1; // the main room is square: 32 x 32
        for (int i = 0; i <= last; i++) {
            for (int k = 0; k <= last; k++) {
                boolean edgeX = i == 0 || i == last;
                boolean edgeZ = k == 0 || k == last;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                int along = edgeZ ? i : k;
                String axis = edgeZ ? "x" : "z";
                for (int j = 0; j <= WALL_TOP; j++) {
                    String block;
                    if (corner) {
                        block = j == 0 || j == WALL_TOP ? PLANKS : log("y");
                    } else if (j <= 3 || j == WALL_TOP) {
                        block = PLANKS;
                    } else if (j == 4 || j == 13) {
                        block = log(axis); // the chair rail and the crown
                    } else if (j >= WINDOW_Y0 && j <= WINDOW_Y1 && window(along) && !(i == 0 && along >= CHIMNEY_Z0)) {
                        block = edgeZ ? WINDOW + "[east=true,north=false,south=false,waterlogged=false,west=true]"
                                : WINDOW + "[east=false,north=true,south=true,waterlogged=false,west=false]";
                    } else {
                        block = panel(k == 0 && !edgeX, along, j, axis);
                    }
                    b.set(i, j, k, block);
                }
            }
        }
        for (int i = 0; i <= last; i++) {
            for (int k = 0; k <= last; k++) {
                b.set(i, ROOF, k, ROOF_GLASS);
            }
        }
    }

    /** The plaster, or a board's dark panel and its dark-oak frame (the north wall's is the results panel). */
    private static String panel(boolean north, int along, int j, String axis) {
        int a0 = north ? PANEL_X0 : SIDE_PANEL_0;
        int a1 = north ? PANEL_X1 : SIDE_PANEL_1;
        boolean inAlong = along >= a0 - 1 && along <= a1 + 1;
        boolean inHeight = j >= PANEL_Y0 - 1 && j <= PANEL_Y1 + 1;
        if (!inAlong || !inHeight) {
            return PLASTER;
        }
        if (j == PANEL_Y0 - 1 || j == PANEL_Y1 + 1) {
            return log(axis);
        }
        if (along == a0 - 1 || along == a1 + 1) {
            return log("y");
        }
        return PANEL;
    }

    /** Whether a wall column {@code along} (1..30) is a window. */
    static boolean window(int along) {
        for (int a : WINDOW_ALONG) {
            if (a == along) {
                return true;
            }
        }
        return false;
    }

    /** The coffered ceiling: dark-oak beams on the walls' top layer, open to the glass roof between them. */
    private static void ceiling(Builder b) {
        for (int i = 1; i <= 30; i++) {
            for (int z : BEAM_Z) {
                b.set(i, WALL_TOP, z, log("x"));
            }
        }
        for (int k = 1; k <= 30; k++) {
            for (int x : BEAM_X) {
                b.set(x, WALL_TOP, k, contains(BEAM_Z, k) ? PLANKS : log("z"));
            }
        }
    }

    // ---- the floor -------------------------------------------------------------------------------

    /** Dark oak in the wings, spruce in the hall, marble in the foyer, stone under the columns. */
    private static void floor(Builder b) {
        for (int i = 1; i <= 30; i++) {
            for (int k = 1; k <= 30; k++) {
                String block;
                if (i == COLUMN_X[0] || i == COLUMN_X[1]) {
                    block = MARBLE_BLACK;
                } else if (i < COLUMN_X[0] || i > COLUMN_X[1]) {
                    block = PLANKS;
                } else if (k <= 18) {
                    block = HALL_FLOOR;
                } else {
                    // 2 x 2 marble tiles, one straddling the middle line so the floor mirrors
                    int ti = Math.floorDiv(i - 15, 2);
                    int tk = Math.floorDiv(k - 19, 2);
                    block = Math.floorMod(ti + tk, 2) == 0 ? MARBLE_WHITE : MARBLE_BLACK;
                }
                b.set(i, 0, k, block);
            }
        }
    }

    /** A rug: carpet over {@code (i0..i1, k0..k1)}, a hidden sea lantern under every {@code every}-th block. */
    static void rug(Builder b, int i0, int i1, int k0, int k1, String carpet, int every) {
        for (int i = i0; i <= i1; i++) {
            for (int k = k0; k <= k1; k++) {
                b.set(i, 1, k, carpet);
                if (every > 0 && Math.floorMod(i - i0, every) == every / 2
                        && Math.floorMod(k - k0, every) == every / 2) {
                    b.set(i, 0, k, LIGHT);
                }
            }
        }
    }

    // ---- the columns -----------------------------------------------------------------------------

    /** Tall dark-oak columns, a lantern sconce on each side that faces a room. */
    private static void columns(Builder b) {
        for (int x : COLUMN_X) {
            for (int z : COLUMN_Z) {
                b.set(x, 1, z, PLANKS);
                for (int j = 2; j <= 12; j++) {
                    b.set(x, j, z, log("y"));
                }
                b.set(x, 13, z, PLANKS);
                sconce(b, x - 1, 5, z);
                sconce(b, x + 1, 5, z);
            }
        }
    }

    /** A sconce: a fence arm at (i, j, k) out of the block beside it, a lantern hanging under it. */
    private static void sconce(Builder b, int i, int j, int k) {
        b.set(i, j, k, FENCE);
        b.set(i, j - 1, k, HANGING);
    }

    // ---- the Great Hall ----------------------------------------------------------------------------

    /**
     * The green under the results board, the runner, the banquet tables, the 3 x 3 tables, the chandeliers and banners.
     * 0.42.0: the podium left the Great Hall (the owner: it "feels very out of place"); a hedge of flowering azalea
     * runs under the results board instead, and "Photo time!" is on the Trophy Room's podium. The spots returned are
     * the green's three, only for a room with no Trophy Room.
     */
    private static List<ClubhouseSite.Spot> hall(Builder b) {
        // the green under the results board, with the runner up the aisle to it
        rug(b, 11, 20, 1, 4, STAGE_RUG, 0); // lit by the runner and the sconces
        for (int k = 5; k <= 18; k++) {
            b.set(15, 1, k, RUNNER);
            b.set(16, 1, k, RUNNER);
            if (k % 3 == 0) {
                b.set(15, 0, k, LIGHT);
                b.set(16, 0, k, LIGHT);
            }
        }
        // a hedge of flowering azalea on moss under the results board, centred on the middle line
        for (int i = HEDGE_X0; i <= 31 - HEDGE_X0; i++) {
            b.set(i, 1, 1, PLANTER);
            b.set(i, 2, 1, SHRUB);
        }
        // with no Trophy Room, "Photo time!" is on the green: three places, 1st on the middle line
        List<ClubhouseSite.Spot> podium = new ArrayList<>();
        for (int n = 0; n < 3; n++) {
            podium.add(new ClubhouseSite.Spot(b.box.minX() + PODIUM_X[n] + 1.0, b.box.minY() + 1,
                    b.box.minZ() + PODIUM_Z + 1.0, 0f));
        }
        // the banquet tables: white cloth, candles down the middle, three chairs a side with gaps
        for (int x0 : new int[]{FEAST_WEST_X0, FEAST_EAST_X0}) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < FEAST_LEN; dz++) {
                    b.set(x0 + dx, 1, FEAST_Z0 + dz, CLOTH);
                }
            }
            b.set(x0 + 1, 2, FEAST_Z0, CANDLES);
            b.set(x0 + 1, 2, FEAST_Z0 + FEAST_LEN / 2, CANDLES);
            b.set(x0 + 1, 2, FEAST_Z0 + FEAST_LEN - 1, CANDLES);
            for (int dz = 0; dz < FEAST_LEN; dz += 2) {
                b.seat(x0 - 1, 1, FEAST_Z0 + dz, chair("west"), "GREEN");
                b.seat(x0 + 3, 1, FEAST_Z0 + dz, chair("east"), "GREEN");
            }
            chandelier(b, x0 + 1, FEAST_Z0 + FEAST_LEN / 2);
        }
        // the 3 x 3 tables on the same lines: the Feast Pot in the middle of the west one, flowers on the east one
        for (int x0 : new int[]{FEAST_WEST_X0, FEAST_EAST_X0}) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    b.set(x0 + dx, 1, ROUND_Z0 + dz, CLOTH);
                }
            }
            int cx = x0 + 1;
            int cz = ROUND_Z0 + 1;
            if (x0 == FEAST_EAST_X0) {
                b.set(cx, 2, cz, FLOWERS); // 0.42.0: the Feast Pot on the west one is a pot on the cloth (a display)
            }
            b.seat(cx - 2, 1, cz, chair("west"), "GREEN");
            b.seat(cx + 2, 1, cz, chair("east"), "GREEN");
            b.seat(cx, 1, cz - 2, chair("north"), "GREEN");
            b.seat(cx, 1, cz + 2, chair("south"), "GREEN");
            pendant(b, cx, cz, 9);
        }
        // the club's green banners on the hall's side of the columns
        for (int z : new int[]{10, 15}) {
            b.set(COLUMN_X[0] + 1, 10, z, banner("east"));
            b.set(COLUMN_X[1] - 1, 10, z, banner("west"));
        }
        return podium;
    }

    /**
     * A chandelier at (ci, ck): chains down from the beam, a dark-oak hub with four fence arms, candles on the arms,
     * a lantern under the hub and each arm.
     */
    private static void chandelier(Builder b, int ci, int ck) {
        for (int j = 10; j <= 13; j++) {
            b.set(ci, j, ck, CHAIN);
        }
        b.set(ci, 9, ck, PLANKS);
        b.set(ci, 8, ck, HANGING);
        int[][] arms = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] a : arms) {
            b.set(ci + a[0], 9, ck + a[1], FENCE);
            b.set(ci + a[0], 10, ck + a[1], CANDLES);
            b.set(ci + a[0], 8, ck + a[1], HANGING);
        }
    }

    /** A pendant: a chain from the beam down to a lantern at {@code j}. */
    private static void pendant(Builder b, int i, int k, int j) {
        for (int y = j + 1; y <= 13; y++) {
            b.set(i, y, k, CHAIN);
        }
        b.set(i, j, k, HANGING);
    }

    // ---- the 19th Hole (the west wing) -------------------------------------------------------------

    /** The bar, the reading nook with the jukebox, the fireplace and its armchairs. */
    private static void bar(Builder b) {
        // the back bar on the wall, the counter, the stools, pendants over it
        for (int k = 2; k <= 10; k++) {
            b.set(1, 1, k, barrel("east"));
            b.set(1, 2, k, shelf("east"));
            b.set(1, 3, k, shelf("east"));
            b.set(4, 1, k, CABINET);
        }
        for (int[] stool : BAR_STOOLS) {
            b.seat(stool[0], 1, stool[1], STOOL, "RED");
        }
        for (int k = 3; k <= 9; k += 3) {
            pendant(b, 4, k, 5);
        }
        b.set(4, 2, BREWING_Z, BREWING); // 0.42.0: a brewing stand at the counter's end (bottles and glasses: displays)
        rug(b, 2, 3, 2, 10, RUG, 3);
        // the reading nook: a wall of books, the jukebox in its middle, two armchairs and a lamp
        for (int k = 13; k <= NOOK_Z1; k++) {
            for (int j = 1; j <= 3; j++) {
                b.set(1, j, k, BOOKS);
            }
        }
        b.set(JUKEBOX_X, JUKEBOX_Y, JUKEBOX_Z, JUKEBOX);
        // 0.42.0: a lit alcove over the jukebox and a record shelf either side, so it shows across the wing
        b.set(JUKEBOX_X, JUKEBOX_Y + 1, JUKEBOX_Z, ALCOVE);
        b.set(JUKEBOX_X, JUKEBOX_Y, JUKEBOX_Z - 1, shelf("east"));
        b.set(JUKEBOX_X, JUKEBOX_Y, JUKEBOX_Z + 1, shelf("east"));
        rug(b, 2, 6, 13, 19, RUG, 3);
        armchair(b, 4, 14, "east", "BROWN");
        armchair(b, 4, 18, "east", "BROWN");
        b.set(4, 1, 16, FENCE);
        b.set(4, 2, 16, STANDING);
        // the fireplace on the wall (its chimney south of the My stats board), armchairs facing it
        for (int k = CHIMNEY_Z0; k <= CHIMNEY_Z1; k++) {
            for (int j = 1; j <= WALL_TOP; j++) { // up to the ceiling: nothing to stand on at its top
                b.set(1, j, k, BRICKS);
            }
            b.set(2, 1, k, BRICKS);
            b.set(2, 2, k, BRICKS);
            b.set(2, 3, k, LEDGE);
        }
        // the firebox: two high, the fire at its back, an iron-bar screen in front so nobody steps on the fire
        b.set(1, 1, 26, FIRE);
        b.set(1, 2, 26, AIR);
        b.set(2, 1, 26, SCREEN);
        b.set(2, 2, 26, AIR);
        b.set(2, 4, 24, CANDLES);
        b.set(2, 4, 28, CANDLES);
        rug(b, 3, 6, 22, 30, RUG, 3);
        armchair(b, 5, 24, "east", "BROWN");
        armchair(b, 5, 28, "east", "BROWN");
        b.set(4, 1, 26, STOOL); // the coffee table
        pendant(b, 4, 21, 6);
        sconce(b, 1, 5, 12);
        sconce(b, 1, 5, 21);
    }

    /** An armchair at (i, k): a chair, its back to {@code facing}, an arm each side (along the other axis). */
    private static void armchair(Builder b, int i, int k, String facing, String color) {
        armchair(b, i, 1, k, facing, color);
    }

    /** An armchair standing on the floor whose top is {@code j} (plan 13: the Parlor's lounge has them too). */
    static void armchair(Builder b, int i, int j, int k, String facing, String color) {
        b.seat(i, j, k, chair(facing), color);
        if (facing.equals("east") || facing.equals("west")) {
            armOver(b, i, j, k - 1, arm("north"));
            armOver(b, i, j, k + 1, arm("south"));
        } else {
            armOver(b, i - 1, j, k, arm("west"));
            armOver(b, i + 1, j, k, arm("east"));
        }
    }

    /**
     * An armchair's arm at (i, 1, k) (0.41.1): an open trapdoor is thin, so the floor under it shows. Where it stands on
     * a rug, the floor under it becomes the rug's colour as a whole block (and a hidden light there goes: it showed as
     * a white strip beside the east wing's armchairs).
     */
    private static void armOver(Builder b, int i, int j, int k, String arm) {
        String under = b.get(i, j, k);
        if (id(under).endsWith("_carpet")) {
            b.set(i, j - 1, k, underCarpet(id(under)));
        }
        b.set(i, j, k, arm);
    }

    /** The whole block that looks like a carpet from above: its wool (moss carpet: moss). */
    static String underCarpet(String carpet) {
        return carpet.equals("minecraft:moss_carpet") ? PLANTER : carpet.replace("_carpet", "_wool");
    }

    // ---- the Trophy Gallery (the east wing) --------------------------------------------------------

    /** The putting green, the trophy cabinet, armchairs facing it, the card table. */
    private static void gallery(Builder b) {
        // the putting green: moss, its cup a cauldron in the floor, the pin and its red flag in the cup
        for (int i = 24; i <= 30; i++) {
            for (int k = 1; k <= 7; k++) {
                b.set(i, 1, k, GREEN);
                if ((i == 25 || i == 29) && (k == 2 || k == 6)) {
                    b.set(i, 0, k, LIGHT);
                }
            }
        }
        // 0.42.0: the cup open, a thin pole standing in it (the flag, the ball and a putter are displays)
        b.set(GREEN_CUP_X, 0, GREEN_CUP_Z, CUP);
        b.set(GREEN_CUP_X, 1, GREEN_CUP_Z, POLE);
        b.set(GREEN_CUP_X, 2, GREEN_CUP_Z, POLE);
        // the trophy cabinet under the frames (the frames are entities, not in the plan)
        for (int k = TROPHY_Z0 - 1; k <= TROPHY_Z0 + (TROPHY_MAX - 1) * TROPHY_STEP + 1; k++) {
            b.set(TROPHY_X, 1, k, CABINET);
        }
        rug(b, 25, 28, 9, 23, FELT, 3);
        armchair(b, 26, 12, "west", "BROWN");
        armchair(b, 26, 20, "west", "BROWN");
        for (int k : new int[]{12, 16, 20}) {
            pendant(b, 27, k, 6);
        }
        // the card table: green felt on a post, a chair each side
        rug(b, 25, 29, 26, 30, RUG, 3);
        b.set(27, 1, 28, FENCE);
        b.set(27, 2, 28, FELT);
        b.seat(26, 1, 28, chair("west"), "RED");
        b.seat(28, 1, 28, chair("east"), "RED");
        b.seat(27, 1, 27, chair("north"), "RED");
        b.seat(27, 1, 29, chair("south"), "RED");
        pendant(b, 27, 28, 6);
        sconce(b, 30, 5, 4);
        sconce(b, 30, 5, 27);
    }

    // ---- the Foyer ---------------------------------------------------------------------------------

    /**
     * Planters in its corners, a chandelier over each half, sconces on the south wall. With a side room (0.41.0) its
     * archway is cut in the south wall, the sconce over it moves to either side of it (its sign hangs there), and a
     * colour path runs from the Foyer's first row to the archway down its middle.
     */
    private static void foyer(Builder b, Rooms rooms) {
        for (int i : new int[]{9, 22}) {
            for (int k : new int[]{19, 30}) {
                b.set(i, 1, k, PLANTER);
                b.set(i, 2, k, SHRUB);
            }
        }
        chandelier(b, 12, 25);
        chandelier(b, 19, 25);
        boolean[] on = {rooms.arcade(), rooms.trophy()};
        int[] x0 = {ARCH_ARCADE_X0, ARCH_TROPHY_X0};
        String[] path = {PATH_ARCADE, PATH_TROPHY};
        for (int n = 0; n < 2; n++) {
            int mid = x0[n] + ARCH_W / 2;
            if (!on[n]) {
                sconce(b, mid, 5, 30);
                continue;
            }
            sconce(b, x0[n] - 1, 5, 30);
            sconce(b, x0[n] + ARCH_W, 5, 30);
            for (int i = x0[n]; i < x0[n] + ARCH_W; i++) {
                for (int j = 2; j <= ARCH_H; j++) {
                    b.set(i, j, MAIN_Z - 1, AIR);
                }
                // the runner: three wide, from the Foyer's first row through the archway, ending at its far side
                for (int k = FOYER_Z0; k <= MAIN_Z - 1; k++) {
                    b.set(i, 1, k, path[n]);
                }
            }
        }
        // the hall's south corners and the north wall, either side of the podium
        sconce(b, 9, 5, 1);
        sconce(b, 22, 5, 1);
    }

    // ---- the side rooms (0.41.0) -------------------------------------------------------------------

    /**
     * A side room's shell, west wall at {@code x0}: panelling to the chair rail and plaster above (the main room's
     * walls, lower), its floor, and a glass roof at {@value #SIDE_ROOF}. Its north wall is the main room's south
     * wall, so the only way in or out is the archway.
     */
    private static void sideShell(Builder b, int x0, String floor) {
        sideShell(b, x0, floor, ROOF_GLASS, false);
    }

    /**
     * A side room's shell with its roof ({@code roof}), and (0.42.0) a neon strip of coloured froglights along its
     * own walls at y 6 when {@code neon}.
     */
    private static void sideShell(Builder b, int x0, String floor, String roof, boolean neon) {
        int z1 = b.z1 + 1; // the south wall
        for (int i = x0; i <= x0 + 15; i++) {
            for (int k = MAIN_Z; k <= z1; k++) {
                boolean edgeX = i == x0 || i == x0 + 15;
                boolean edgeZ = k == z1;
                b.set(i, SIDE_ROOF, k, roof);
                if (!edgeX && !edgeZ) {
                    b.set(i, 0, k, floor);
                    continue;
                }
                String axis = edgeZ && !edgeX ? "x" : "z";
                for (int j = 0; j <= SIDE_TOP; j++) {
                    String block;
                    if (edgeX && edgeZ) {
                        block = j == 0 || j == SIDE_TOP ? PLANKS : log("y");
                    } else if (j <= 3 || j == SIDE_TOP) {
                        block = PLANKS;
                    } else if (j == 4) {
                        block = log(axis);
                    } else if (neon && j == 6) {
                        block = NEON[Math.floorMod(i + k, NEON.length)];
                    } else {
                        block = PLASTER;
                    }
                    b.set(i, j, k, block);
                }
            }
        }
    }

    /**
     * The Arcade Room (the south-west; 0.42.0, the owner: "this thing needs to look much more like an arcade"): dim
     * under a tinted-glass roof, a neon strip of coloured froglights round its walls, an arcade carpet (black with
     * coloured confetti and lit squares), cabinets in two facing rows down the walls on dark mats, a prize counter
     * of glass cases along the back wall and a claw machine either end of it (their prizes are displays), lanterns
     * hanging low. A soft arcade chime plays now and then while anyone is in.
     *
     * <p>Plan 13, the grown wing (x 1-14, z 32-62): the old room's north part as it was (the nine cabinet places, the
     * kid race's table and its rug), then a viewing area for the table, four spare cabinet places down the side walls,
     * a walled ball pit in the middle, a bean-bag nook in the south-west corner, the prize counter between its two claw
     * machines on the back wall and a prize-and-plush corner in the south-east, a bright tiled stripe across the floor
     * and coloured lamps over it all. The east side (x 11-13) stays open from the archway to the plush counter, and a
     * lane runs round the pit.
     */
    private static void arcadeRoom(Builder b) {
        int x0 = ARCADE_X0;
        sideShell(b, x0, ARCADE_FLOOR, TINTED, true);
        for (int i = x0 + 1; i <= x0 + 14; i++) {
            for (int k = SIDE_Z0; k <= b.z1; k++) {
                if (Math.floorMod(i * 5 + k * 3, 7) == 0) {
                    b.set(i, 0, k, CONFETTI[Math.floorMod(i + 2 * k, CONFETTI.length)]);
                }
            }
        }
        if (b.big) {
            // plan 13: a bright tiled stripe across the floor north of the pit and in front of the back row
            for (int k : TILE_Z) {
                for (int i = x0 + 2; i <= x0 + 13; i++) {
                    b.set(i, 0, k, CONFETTI[Math.floorMod(i, CONFETTI.length)]);
                }
            }
        }
        for (int i = x0 + 2; i <= x0 + 13; i += 4) {
            for (int k = SIDE_Z0 + 1; k <= b.z1; k += 4) {
                b.set(i, 0, k, LIGHT);
            }
        }
        int places = b.big ? CABINETS : OLD_CABINETS;
        for (int n = 0; n < places; n++) {
            b.set(CABINET_AT[n][0], 0, CABINET_AT[n][1], MAT);
        }
        // the prize counter along the back wall: a counter with glass cases on it
        for (int i = PRIZE_X0; i <= PRIZE_X1; i++) {
            b.set(i, 1, b.z1, CABINET);
            b.set(i, 2, b.z1, ROOF_GLASS);
        }
        // a claw machine either end of the back row: a red base and top, a glass box between
        for (int i : b.big ? GROWN_CLAW_X : CLAW_X) {
            b.set(i, 1, b.z1, CLAW);
            b.set(i, 2, b.z1, ROOF_GLASS);
            b.set(i, 3, b.z1, ROOF_GLASS);
            b.set(i, 4, b.z1, CLAW);
        }
        for (int i : new int[]{x0 + 4, x0 + 11}) {
            for (int k : new int[]{SIDE_Z0 + 3, SIDE_Z0 + 9}) {
                b.set(i, SIDE_TOP, k, HANGING);
            }
        }
        if (b.big) {
            // coloured lamps on chains over the new floor
            int n = 0;
            for (int k : GROWN_LAMP_Z) {
                for (int i : new int[]{x0 + 4, x0 + 11}) {
                    b.set(i, SIDE_TOP, k, CHAIN);
                    b.set(i, SIDE_TOP - 1, k, NEON[n++ % NEON.length]);
                }
            }
        }
        kidTable(b);
        playThings(b);
    }

    /**
     * Plan 11: the kid race's table in the Arcade Room (the owner: "we need to take the mob race and plop it into the
     * arcade!", "A second track in the Arcade Room"): the Parlor's table turned to run north-south, x {@value
     * #KID_TRACK_X0} to 8 and z {@value #KID_TRACK_Z0} to 42, west of the archway's way in, so the way from the
     * archway down the east side stays wide open. Three columns of floor lie between it and the west cabinets' standing
     * places, four between it and the east ones' (the archway's lane among them), two rows between its north end and the
     * archway's row and two between its south end and the prize counter: it can be walked all the way round, and a
     * bright rug in two rings lies on that way round.
     *
     * <p>The same treatment as the Parlor's: a plain dark-wood table one block high, an invisible light where the racers
     * run, an invisible barrier over that (nobody stands or jumps onto the track), nothing in the way of seeing it.
     *
     * <p>Plan 13 gives it a viewing area south of its rug (the grown wing): a red carpet two rows deep with three bright
     * stools facing the table, and a coloured lamp over each end.
     */
    static void kidTable(Builder b) {
        for (int i = KID_TRACK_X0; i < KID_TRACK_X0 + RaceTrack.DEPTH; i++) {
            for (int k = KID_TRACK_Z0; k < KID_TRACK_Z0 + RaceTrack.LENGTH; k++) {
                b.set(ARCADE_X0 + i, 1, k, b.high ? KidsWing.trackTable(k) : TRACK_TABLE);
                b.set(ARCADE_X0 + i, 2, k, TRACK_LIGHT);
                b.set(ARCADE_X0 + i, 3, k, BARRIER);
            }
        }
        // the bright rug on the way round: a yellow ring next to the table and a light blue one round that
        for (int i = KID_TRACK_X0 - 2; i <= KID_TRACK_X0 + RaceTrack.DEPTH + 1; i++) {
            for (int k = KID_TRACK_Z0 - 2; k <= KID_TRACK_Z0 + RaceTrack.LENGTH + 1; k++) {
                int out = Math.max(Math.max(KID_TRACK_X0 - i, i - (KID_TRACK_X0 + RaceTrack.DEPTH - 1)),
                        Math.max(KID_TRACK_Z0 - k, k - (KID_TRACK_Z0 + RaceTrack.LENGTH - 1)));
                if (out == 1 || out == 2) {
                    b.set(ARCADE_X0 + i, 1, k, KID_RUG[out - 1]);
                }
            }
        }
        // coloured lamps on chains over the rug's four corners
        int n = 0;
        for (int k : new int[]{KID_TRACK_Z0 - 1, KID_TRACK_Z0 + RaceTrack.LENGTH}) {
            for (int i : new int[]{KID_TRACK_X0 - 1, KID_TRACK_X0 + RaceTrack.DEPTH}) {
                b.set(ARCADE_X0 + i, SIDE_TOP, k, CHAIN);
                b.set(ARCADE_X0 + i, SIDE_TOP - 1, k, KID_LAMPS[n++]);
            }
        }
        if (!b.big) {
            return;
        }
        // plan 13: the viewing area, the rug's width, two rows south of it, stools in the second row facing the table
        for (int i = KID_TRACK_X0 - 2; i <= KID_TRACK_X0 + RaceTrack.DEPTH + 1; i++) {
            for (int k = VIEW_Z0; k <= VIEW_Z0 + 1; k++) {
                b.set(ARCADE_X0 + i, 1, k, VIEW_RUG);
            }
        }
        for (int i : VIEW_STOOL_X) {
            b.seat(ARCADE_X0 + i, 1, VIEW_Z0 + 1, VIEW_STOOL, "YELLOW", 180f);
        }
        for (int i : new int[]{KID_TRACK_X0 - 2, KID_TRACK_X0 + RaceTrack.DEPTH + 1}) {
            b.set(ARCADE_X0 + i, SIDE_TOP, VIEW_Z0, CHAIN);
            b.set(ARCADE_X0 + i, SIDE_TOP - 1, VIEW_Z0, KID_LAMPS[n++ % KID_LAMPS.length]);
        }
    }

    /**
     * The Arcade Room's play things, all on floor nobody needs to walk on. Plan 11/12 (a wing at its old size): a glass
     * plush case on the back row and four wool bean bags. Plan 13 (the grown wing): {@link #ballPit}, {@link #beanNook}
     * and {@link #plushCorner}. Nothing to climb into: a case is glass to its top, and every top is lit.
     */
    static void playThings(Builder b) {
        if (b.big) {
            ballPit(b);
            beanNook(b);
            plushCorner(b);
            return;
        }
        // plan 12 (the owner: "The 'Ball Pit' just sits on the floor and doesn't read like a ball pit ... just a weird
        // thing kind of sitting in the hallway ... you need a bigger space"): no ball pit in the room at its old size
        for (int i : PLUSH_X) {
            b.set(ARCADE_X0 + i, 1, b.z1, CABINET);
            b.set(ARCADE_X0 + i, 2, b.z1, ROOF_GLASS);
        }
        for (int[] bag : OLD_BEAN_BAGS) {
            b.set(ARCADE_X0 + bag[0], 1, b.z1 - bag[1], BEAN_BAG[bag[2]]);
        }
    }

    /**
     * Plan 13, the ball pit (the owner: "doesn't read like a ball pit ... you need a bigger space"): in the middle of
     * the grown wing, x {@value #PIT_X0}-{@value #PIT_X1} and z {@value #PIT_Z0}-{@value #PIT_Z1}, a low padded wall one
     * block high (wool in four colours, a white carpet rim on top) with a gap in the middle of its north side to walk
     * in, a light blue carpet floor over hidden lights, and full of coloured balls ({@link #decor}: small displays two
     * and three deep, nothing to stand on or be stuck in). A lane goes all round it.
     */
    private static void ballPit(Builder b) {
        int x0 = pitX0(b.box);
        int x1 = pitX1(b.box);
        for (int i = x0; i <= x1; i++) {
            for (int k = PIT_Z0; k <= PIT_Z1; k++) {
                boolean wall = i == x0 || i == x1 || k == PIT_Z0 || k == PIT_Z1;
                if (wall && !(k == PIT_Z0 && i == pitGapX(b.box))) {
                    b.set(ARCADE_X0 + i, 1, k, PIT_WALL[Math.floorMod(i + k, PIT_WALL.length)]);
                    b.set(ARCADE_X0 + i, 2, k, PIT_RIM);
                } else {
                    b.set(ARCADE_X0 + i, 1, k, PIT_FLOOR);
                }
            }
        }
        for (int[] l : PIT_LIGHTS) {
            b.set(ARCADE_X0 + l[0] + x0 - PIT_X0, 0, l[1], LIGHT);
        }
    }

    /**
     * Plan 13, the bean-bag nook (the owner: the bean bags "just read as blocks"): the south-west corner, x 1-3 and z
     * 58-62, on a pink rug. Four bean bags round a low table, each a bright stair (pink, teal, yellow, orange) a child
     * sits in, its back away from the table, rounded off by wool displays ({@link #decor}); a cushion on each seat. Two
     * lamps on the wall over the bags and a coloured one hanging over the table; the corner behind the bags stays
     * open to walk round.
     */
    private static void beanNook(Builder b) {
        for (int i = NOOK_X0; i <= NOOK_X1; i++) {
            for (int k = NOOK_Z0; k <= b.z1; k++) {
                b.set(ARCADE_X0 + i, 1, k, NOOK_RUG);
            }
        }
        b.set(ARCADE_X0 + BEAN_TABLE[0], 1, BEAN_TABLE[1], BEAN_TABLE_BLOCK);
        for (int[] bag : BEAN_BAGS) {
            b.seat(ARCADE_X0 + bag[0], 1, bag[1], beanBag(bag), BAG_DYE[bag[2]]);
        }
        for (int k : NOOK_LAMP_Z) { // lamps on the west wall over the bags (on the floor they shut the corner in)
            sconce(b, ARCADE_X0 + NOOK_X0, NOOK_LAMP_Y, k);
        }
        b.set(ARCADE_X0 + BEAN_TABLE[0], SIDE_TOP, BEAN_TABLE[1], CHAIN);
        b.set(ARCADE_X0 + BEAN_TABLE[0], SIDE_TOP - 1, BEAN_TABLE[1], "minecraft:pearlescent_froglight[axis=y]");
    }

    /** A bean bag's block: a bright bottom stair, its back away from the table ("facing" the way its back is). */
    static String beanBag(int[] bag) {
        String facing = bag[0] < BEAN_TABLE[0] ? "west" : bag[0] > BEAN_TABLE[0] ? "east"
                : bag[1] < BEAN_TABLE[1] ? "north" : "south";
        return "minecraft:" + BAG_WOOD[bag[2]] + "_stairs[facing=" + facing
                + ",half=bottom,shape=straight,waterlogged=false]";
    }

    /**
     * Plan 13, the prize-and-plush corner (the owner: "Case is cool, but could certainly be a bit more detail"): the
     * south-east corner. A glass display case in an L along the east wall and the back wall, on a dark-wood base, two
     * glass high, a lit froglight cap on every block of it: the plushies (mob heads below, soft toys on a shelf above),
     * each over a ribbon of its prize colour, are displays ({@link #decor}). A counter stands in front of the case's
     * back part, with price tags and a bell on it.
     */
    private static void plushCorner(Builder b) {
        for (int[] c : PLUSH_CASE) {
            b.set(ARCADE_X0 + c[0], 1, c[1], CABINET);
            b.set(ARCADE_X0 + c[0], 2, c[1], ROOF_GLASS);
            b.set(ARCADE_X0 + c[0], 3, c[1], ROOF_GLASS);
            b.set(ARCADE_X0 + c[0], 4, c[1], PLUSH_LIGHT);
        }
        for (int i : PLUSH_COUNTER_X) {
            b.set(ARCADE_X0 + i, 1, PLUSH_COUNTER_Z, CABINET);
        }
    }

    /** Plan 11: the kid race's table, its north-west corner (x, z offsets): 3 wide (x) and 8 long (z). */
    static final int KID_TRACK_X0 = 6;
    static final int KID_TRACK_Z0 = MAIN_Z + 3;
    /** The rug's two rings round it, the inner first; the lamps over its corners (north-west, north-east, ...). */
    static final String[] KID_RUG = {"minecraft:yellow_carpet", "minecraft:light_blue_carpet"};
    static final String[] KID_LAMPS = {"minecraft:pearlescent_froglight[axis=y]",
            "minecraft:verdant_froglight[axis=y]", "minecraft:ochre_froglight[axis=y]", "minecraft:shroomlight"};
    /** Plan 13: the kid table's viewing area (its first row, two deep), its rug, and its stools (x) in the second row. */
    static final int VIEW_Z0 = KID_TRACK_Z0 + RaceTrack.LENGTH + 2;
    static final String VIEW_RUG = "minecraft:red_carpet";
    static final int[] VIEW_STOOL_X = {5, 7, 9};
    static final String VIEW_STOOL = "minecraft:bamboo_slab[type=bottom,waterlogged=false]";
    /** Plan 13: the rows of the bright tiled stripe, and of the coloured lamps over the grown wing. */
    static final int[] TILE_Z = {MAIN_Z + 15, MAIN_Z + 27};
    static final int[] GROWN_LAMP_Z = {MAIN_Z + 15, MAIN_Z + 22};
    /** The plush case on the back row (x), between the prize counter and the east claw machine (a wing at its old size). */
    static final int[] PLUSH_X = {11, 12};
    /**
     * The old size's bean bags (x, rows in from the back row, colour): either side of the west claw's corner, and on
     * the west wall.
     */
    static final int[][] OLD_BEAN_BAGS = {{3, 0, 0}, {4, 0, 1}, {1, 3, 2}, {1, 2, 3}};
    static final String[] BEAN_BAG = {"minecraft:lime_wool", "minecraft:light_blue_wool", "minecraft:pink_wool",
            "minecraft:yellow_wool"};
    /** Plan 13, the ball pit: its wall's corners (x, z offsets), the gap in its north side, its blocks and lights. */
    static final int PIT_X0 = 4;
    static final int PIT_X1 = 10;
    static final int PIT_Z0 = MAIN_Z + 18;
    static final int PIT_Z1 = MAIN_Z + 24;
    static final int PIT_GAP_X = 7;

    /** The pit's wall's west and east columns and its gap in {@code box}: plan 20's is under the skywalk's slide. */
    static int pitX0(Box box) {
        return high(box) ? KidsWing.PIT_X0 : PIT_X0;
    }

    static int pitX1(Box box) {
        return high(box) ? KidsWing.PIT_X1 : PIT_X1;
    }

    static int pitGapX(Box box) {
        return high(box) ? KidsWing.PIT_GAP_X : PIT_GAP_X;
    }

    static final String[] PIT_WALL = {"minecraft:red_wool", "minecraft:yellow_wool", "minecraft:blue_wool",
            "minecraft:lime_wool"};
    static final String PIT_RIM = "minecraft:white_carpet";
    static final String PIT_FLOOR = "minecraft:light_blue_carpet";
    static final int[][] PIT_LIGHTS = {{5, PIT_Z0 + 1}, {9, PIT_Z0 + 1}, {7, PIT_Z0 + 3}, {5, PIT_Z1 - 1},
            {9, PIT_Z1 - 1}};
    /** Plan 13, the bean-bag nook: its corner (x 1-3 from z 58 to the back row), rug, low table and bags. */
    static final int NOOK_X0 = 1;
    static final int NOOK_X1 = 3;
    static final int NOOK_Z0 = MAIN_Z + 26;
    static final String NOOK_RUG = "minecraft:pink_carpet";
    /** The nook's two wall lamps (sconces on the west wall: their rows, and the arm's height). */
    static final int[] NOOK_LAMP_Z = {MAIN_Z + 27, MAIN_Z + 29};
    static final int NOOK_LAMP_Y = 4;
    static final int[] BEAN_TABLE = {2, MAIN_Z + 28};
    static final String BEAN_TABLE_BLOCK = "minecraft:birch_slab[type=bottom,waterlogged=false]";
    /** The bean bags (x, z, colour), round the low table: west, east, north, south. */
    static final int[][] BEAN_BAGS = {{1, MAIN_Z + 28, 0}, {3, MAIN_Z + 28, 1}, {2, MAIN_Z + 27, 2},
            {2, MAIN_Z + 29, 3}};
    static final String[] BAG_WOOD = {"cherry", "warped", "bamboo", "acacia"};
    static final String[] BAG_WOOL = {"PINK_WOOL", "CYAN_WOOL", "YELLOW_WOOL", "ORANGE_WOOL"};
    static final String[] BAG_DYE = {"PINK", "CYAN", "YELLOW", "ORANGE"};
    /**
     * Plan 13, the prize-and-plush corner: the display case's blocks (x, z: up the east wall, then along the back wall),
     * its lit cap, and the counter (x, at one row) in front of its back part.
     */
    static final int[][] PLUSH_CASE = {{14, MAIN_Z + 25}, {14, MAIN_Z + 26}, {14, MAIN_Z + 27}, {14, MAIN_Z + 28},
            {14, MAIN_Z + 29}, {14, MAIN_Z + 30}, {13, MAIN_Z + 30}, {12, MAIN_Z + 30}};
    static final String PLUSH_LIGHT = "minecraft:pearlescent_froglight[axis=y]";
    static final int[] PLUSH_COUNTER_X = {12, 13};
    static final int PLUSH_COUNTER_Z = MAIN_Z + 28;

    /**
     * Plan 11: where the kid race's table stands in {@code box}: its north-east corner at the height of its top,
     * running south along its length and west across it (as if someone stood on that corner block facing south).
     */
    static RaceTable.Frame arcadeTable(Box box) {
        return new RaceTable.Frame(box.minX() + ARCADE_X0 + KID_TRACK_X0 + RaceTrack.DEPTH, box.minY() + 2,
                box.minZ() + KID_TRACK_Z0, 0, 1, -1, 0);
    }

    /**
     * The Trophy Room (the south-east): a red rug over hidden lights (0.41.1: no stripe across it), the podium at the
     * back (last week's top three, and from 0.42.0 every "Photo time!"), a record pedestal for each all-time record on
     * each side wall, lanterns hanging from the glass roof, and (0.42.0) the club's look: dark-oak beams across the
     * ceiling and green banners on the side walls. The trophies and the heads are entities, not in the plan.
     *
     * <p>Plan 15: in the grown wing this room is the Kids' Party Room ({@link #partyRoom}); a wing kept at its old size
     * keeps this Trophy Room, block for block.
     */
    private static void trophyRoom(Builder b) {
        if (b.big) {
            partyRoom(b);
            return;
        }
        int x0 = TROPHY_X0;
        sideShell(b, x0, PLANKS);
        rug(b, x0 + 1, x0 + 14, SIDE_Z0, b.z1, TROPHY_RUG, 3);
        String[] top = {GOLD, IRON, COPPER};
        for (int n = 0; n < 3; n++) {
            for (int dx = 0; dx < 2; dx++) {
                for (int j = 1; j <= ROOM_PODIUM_HEIGHT[n]; j++) {
                    b.set(ROOM_PODIUM_X[n] + dx, j, b.z1, j < ROOM_PODIUM_HEIGHT[n] ? PLANKS : top[n]);
                }
            }
        }
        for (int z : RECORD_Z) {
            for (int x : new int[]{RECORD_WEST_X, RECORD_EAST_X}) {
                b.set(x, 1, z, PEDESTAL);
                b.set(x, 1, z + 1, PEDESTAL);
            }
        }
        for (int i : new int[]{x0 + 4, x0 + 11}) {
            for (int k : TROPHY_BANNER_Z) { // the lanterns hang on the banners' rows (plan 12: z 35 and 41)
                b.set(i, SIDE_TOP, k, HANGING);
            }
        }
        for (int k : TROPHY_BEAM_Z) {
            for (int i = x0 + 1; i <= x0 + 14; i++) {
                b.set(i, SIDE_TOP, k, log("x"));
            }
        }
        for (int k : TROPHY_BANNER_Z) {
            b.set(x0 + 1, 5, k, banner("east"));
            b.set(x0 + 14, 5, k, banner("west"));
        }
    }

    // ---- plan 15 (0.59.0): the Kids' Party Room ----------------------------------------------------

    /**
     * Plan 15, the Kids' Party Room (the grown wing's east room; the owner: "The trophy room is massive now and very
     * empty", and for what it should be, "maybe a trampoline in there, and a place you can turn mini and run around in a
     * maze or mini world? Or a mini dollhouse"). In from the archway (x 17-30, z 32-62):
     * <ul>
     *   <li><b>The party floor</b> ({@link #danceFloor}, the north-west): a light-up dance floor, kept open for the
     *   party games to come (Musical Cushions, Red Light Green Light, Balloon Pop); balloons at its corners, bunting
     *   overhead (displays, {@link #decor}), two stools on its west edge.</li>
     *   <li><b>The trampoline</b> ({@link #trampoline}, the north-east): a bed of slime in the floor behind a padded rim
     *   (the ball pit's colours), two stools facing it. Slime only bounces a fall, so the room gives the bounce itself
     *   ({@code PartyRoom}).</li>
     *   <li><b>The Mini World</b> ({@link #miniWorld}, the middle): a hedge garden through a little purple doorway, where
     *   a visitor is small ({@code PartyRoom}); in it a hedge maze with a cake and a star at its middle, and a doll's
     *   house of two floors with chunky furniture to climb.</li>
     *   <li><b>The garden path</b>: a gold runner down the west wall, past the maze to the side doorway.</li>
     *   <li><b>The meadow</b> (plan 17, the Mini World's south half, where plan 15's trophy end was): the Mouse House
     *   ({@link #mouseHouse}), the castle ({@link #castle}), the toadstool ({@link #toadstool}) and the cave
     *   ({@link #cave}), with the secret room's tiny door at its back. The cups are in the trophy hall upstairs
     *   ({@link TrophyHall}).</li>
     *   <li><b>The shrink-bottle stand</b> (plan 17, {@link #STAND}): a shelf of tiny-you bottles by the doorways.</li>
     * </ul>
     * Every place to stand is lit, every way is walked on foot (no jump needed), nothing anywhere is lower than two blocks
     * to stand under, so nobody is ever stuck whatever their size.
     */
    private static void partyRoom(Builder b) {
        sideShell(b, TROPHY_X0, PLANKS);
        danceFloor(b);
        trampoline(b);
        rug(b, GARDEN_X0, GARDEN_X1, MINI_Z0, GARDEN_Z1, PATH_TROPHY, 3); // the gold path to the side doorway
        miniWorld(b);
        b.set(STAND[0], 1, STAND[1], shelf("east")); // plan 17: the shrink-bottle stand by the doorways
        // plan 17: the podium and the record pedestals left the Party Room (the Mini World has its back wall now): they
        // stand in the trophy hall upstairs, at the secret room's front ({@link TrophyHall})
        for (int k : PARTY_BEAM_Z) {
            for (int i = TROPHY_X0 + 1; i <= TROPHY_X0 + 14; i++) {
                b.set(i, SIDE_TOP, k, log("x"));
            }
        }
        for (int n = 0; n < PARTY_BANNERS.length; n++) {
            int[] bn = PARTY_BANNERS[n];
            b.set(bn[0], 5, bn[1], "minecraft:" + PARTY_BANNER_DYES[n % PARTY_BANNER_DYES.length] + "_wall_banner[facing="
                    + (bn[0] == TROPHY_X0 + 1 ? "east" : "west") + "]");
        }
        for (int[] l : PARTY_LAMPS) {
            b.set(l[0], SIDE_TOP, l[1], HANGING); // hung from the glass roof
        }
        partyStools(b);
    }

    /** The stools round the dance floor and the trampoline. */
    static void partyStools(Builder b) {
        for (int n = 0; n < PARTY_STOOLS.length; n++) {
            int[] s = PARTY_STOOLS[n];
            b.seat(s[0], 1, s[1], VIEW_STOOL, BAG_DYE[n % BAG_DYE.length], s[2]);
        }
    }

    /**
     * The dance floor: a checkerboard of light-up tiles (the three froglights) and coloured concrete, set in the floor
     * (nothing on it to trip over or hide behind), the room's own planks round it.
     */
    static void danceFloor(Builder b) {
        for (int i = DANCE_X0; i <= DANCE_X1; i++) {
            for (int k = DANCE_Z0; k <= DANCE_Z1; k++) {
                int di = i - DANCE_X0;
                int dk = k - DANCE_Z0;
                b.set(i, 0, k, (di + dk) % 2 == 0 ? NEON[Math.floorMod(di / 2 + dk, NEON.length)]
                        : DANCE[Math.floorMod(di + dk / 2, DANCE.length)]);
            }
        }
    }

    /**
     * The trampoline: slime in the floor against the north and east walls, a padded rim one block high (wool in the ball
     * pit's four colours, a white carpet on top) round its other two sides with a gap to bounce in by, two lanterns over
     * it hung well above the highest bounce, two stools facing it from the south. Its south edge is five blocks from the
     * Mini World's hedge: more than the furthest a bounce carries anyone while they are still higher than the hedge, so
     * nobody bounces onto it.
     */
    static void trampoline(Builder b) {
        for (int i = TRAMP_X0; i <= TRAMP_X1; i++) {
            for (int k = TRAMP_Z0; k <= TRAMP_Z1; k++) {
                b.set(i, 0, k, SLIME);
            }
        }
        for (int k = TRAMP_Z0; k <= TRAMP_RIM_Z; k++) {
            if (!contains(TRAMP_GAP_Z, k)) {
                padded(b, TRAMP_RIM_X, k);
            }
        }
        for (int i = TRAMP_RIM_X; i <= TRAMP_X1; i++) {
            padded(b, i, TRAMP_RIM_Z);
        }
    }

    /** A padded rim block (the ball pit's): coloured wool with a white carpet on top. */
    private static void padded(Builder b, int i, int k) {
        b.set(i, 1, k, PIT_WALL[Math.floorMod(i + k, PIT_WALL.length)]);
        b.set(i, 2, k, PIT_RIM);
    }

    /**
     * The Mini World: a hedge garden (a moss hedge two high, flowering on top, so neither a small nor a big visitor
     * hops over it) between the garden path and the east wall, in by a little purple doorway from the party floor and
     * out by another onto the garden path. In it:
     * <ul>
     *   <li><b>the hedge maze</b> (x 19-25, z 43-51): three by four little rooms, lit from under its grass, in at the
     *   doorway and out on its east side by the doll's house; its middle, off the way through, is gold, with a cake and
     *   a star on it ({@link #decor}; a chime and sparkles when someone gets there, {@code PartyRoom}).</li>
     *   <li><b>the doll's house</b> ({@link #dollhouse}).</li>
     *   <li><b>the lane</b> (z 52-53) along its south hedge, from the doll's house to the side doorway, with giant toys
     *   lying about ({@link #decor}).</li>
     * </ul>
     */
    static void miniWorld(Builder b) {
        for (int i = MINI_X0; i <= MAZE_X1; i++) {
            for (int k = MINI_Z0; k <= MAZE_Z1; k++) {
                boolean cell = mazeCell(i, k);
                if (cell || mazeOpen(i, k)) {
                    b.set(i, 1, k, i == MAZE_GOAL[0] && k == MAZE_GOAL[1] ? GOAL_CARPET : GREEN);
                    if (cell) {
                        b.set(i, 0, k, LIGHT);
                    }
                } else {
                    hedge(b, i, k);
                }
            }
        }
        for (int i = MAZE_X1 + 1; i <= MINI_X1; i++) {
            hedge(b, i, MINI_Z0); // the north hedge over the porch and the house
        }
        for (int k = MAZE_Z1 + 1; k <= MINI_Z1; k++) {
            hedge(b, MINI_X0, k); // the west hedge past the maze, to the back wall (plan 17)
        }
        for (int i = GARDEN_X0; i <= GARDEN_X1; i++) {
            for (int k = GARDEN_Z1 + 1; k <= MINI_Z1; k++) {
                hedge(b, i, k); // plan 17: the garden path ends at the side doorway; a hedge beyond it to the wall
            }
        }
        rug(b, MINI_X0 + 1, MINI_X1, LANE_Z0, LANE_Z1, GREEN, 3); // the lane
        rug(b, MINI_X0 + 1, MINI_X1, LANE_Z1 + 1, MINI_Z1, GREEN, 3); // plan 17: the meadow, to the back wall
        for (int k = MINI_Z0 + 1; k < STEP_Z[STEP_Z.length - 1]; k++) {
            b.set(PORCH_X, 1, k, GREEN); // the porch in front of the house
        }
        b.set(PORCH_X, 0, MINI_Z0 + 2, LIGHT);
        miniDoor(b, frontDoor(b.box)[0], frontDoor(b.box)[1], true);
        miniDoor(b, MINI_SIDE_DOOR[0], MINI_SIDE_DOOR[1], false);
        dollhouse(b);
        mouseHouse(b);
        castle(b);
        toadstool(b);
        cave(b);
    }

    /** A hedge block: moss, a flowering azalea on it (nothing stands on the azalea: no spawning there, no hopping). */
    private static void hedge(Builder b, int i, int k) {
        b.set(i, 1, k, PLANTER);
        b.set(i, 2, k, SHRUB);
    }

    /** Whether (i, k) is one of the maze's little rooms (its cells: every other block, both ways). */
    static boolean mazeCell(int i, int k) {
        return i >= MINI_X0 + 1 && i < MAZE_X1 && k >= MINI_Z0 + 1 && k < MAZE_Z1
                && (i - MINI_X0) % 2 == 1 && (k - MINI_Z0) % 2 == 1;
    }

    /** Whether the hedge block (i, k) of the maze is open: a way between two of its rooms, or its way out. */
    static boolean mazeOpen(int i, int k) {
        if (i == MAZE_EXIT[0] && k == MAZE_EXIT[1]) {
            return true;
        }
        for (int[] o : MAZE_OPEN) {
            if (o[0] == i && o[1] == k) {
                return true;
            }
        }
        return false;
    }

    /**
     * A little doorway into the Mini World at (i, k): two blocks of air under a purple lintel, between two purple pillars
     * with a glowing cap on each (along the hedge it stands in: {@code alongX} for one in a hedge running east-west), a
     * purple sill set in the floor (flat: nothing to step up onto under the lintel). Walking through it makes a visitor
     * small; walking back out, their own size.
     */
    private static void miniDoor(Builder b, int i, int k, boolean alongX) {
        int di = alongX ? 1 : 0;
        int dk = alongX ? 0 : 1;
        for (int side : new int[]{-1, 1}) {
            for (int j = 1; j <= 3; j++) {
                b.set(i + side * di, j, k + side * dk, ARCH);
            }
            b.set(i + side * di, 4, k + side * dk, ARCH_CAP);
        }
        b.set(i, 0, k, ARCH_SILL); // set in the floor: a sill on it would be a step up under the lintel
        b.set(i, 1, k, AIR);
        b.set(i, 2, k, AIR);
        b.set(i, 3, k, ARCH);
    }

    /**
     * The doll's house (x 27-30, z 44-51, against the east wall): two floors three blocks high, open to the west like a
     * real doll's house, pink end walls with lamps set in them. Downstairs a kitchen (a chequered floor, a table and a
     * chair, a counter, a fridge to the ceiling) and, through a doorway, a living room with a sofa and a rug, and a door
     * out to the lane. Upstairs, by a staircase up the porch (walled on the maze's side), a bedroom (a bed, a
     * toy box, a wardrobe to the ceiling) and a bathroom (a tub), a railing along their open front. Everything to climb
     * is one block high, so whoever stands on it has room over them, small or not; anything taller reaches the ceiling.
     */
    private static void dollhouse(Builder b) {
        for (int i = HOUSE_X0; i <= HOUSE_X1; i++) {
            for (int j = 1; j <= SIDE_TOP; j++) {
                b.set(i, j, HOUSE_Z0, DOLL_WALL);
                b.set(i, j, HOUSE_Z1, i == HOUSE_X0 && j <= 3 ? AIR : DOLL_WALL); // the door out to the lane
                if (i > HOUSE_X0 && j != HOUSE_UP && !(j > HOUSE_UP && i == HOUSE_X0 + 1)) {
                    // the inner wall: its doorway at the front downstairs, one in from the railing upstairs (the landing
                    // at the front leads through it to both rooms)
                    b.set(i, j, HOUSE_MID_Z, DOLL_WALL);
                }
            }
            for (int k = HOUSE_Z0 + 1; k < HOUSE_Z1; k++) {
                b.set(i, HOUSE_UP, k, DOLL_FLOOR);
            }
        }
        for (int[] l : HOUSE_LAMPS) {
            b.set(l[0], l[1], l[2], ARCH_CAP);
        }
        for (int[] l : HOUSE_CEILING_LIGHTS) {
            b.set(l[0], HOUSE_UP, l[1], LIGHT);
        }
        // downstairs: the kitchen's chequered floor, its table and chair, counter and fridge; the living room's sofa
        for (int i = HOUSE_X0; i <= HOUSE_X1; i++) {
            for (int k = HOUSE_Z0 + 1; k < HOUSE_MID_Z; k++) {
                b.set(i, 0, k, (i + k) % 2 == 0 ? MARBLE_WHITE : MARBLE_BLACK);
            }
        }
        b.set(DOLL_TABLE[0], 1, DOLL_TABLE[1], CLOTH);
        b.set(DOLL_TABLE[0], 1, DOLL_TABLE[1] - 1, chair("north"));
        b.set(HOUSE_X1, 1, HOUSE_Z0 + 1, MARBLE_WHITE);
        b.set(HOUSE_X1, 1, HOUSE_Z0 + 2, MARBLE_WHITE);
        for (int j = 1; j < HOUSE_UP; j++) {
            b.set(HOUSE_X1, j, HOUSE_MID_Z - 1, IRON);
        }
        b.set(HOUSE_X1, 1, HOUSE_MID_Z + 1, "minecraft:red_wool");
        b.set(HOUSE_X1, 1, HOUSE_MID_Z + 2, "minecraft:red_wool");
        for (int i = HOUSE_X0 + 1; i < HOUSE_X1; i++) {
            for (int k = HOUSE_MID_Z + 1; k < HOUSE_Z1; k++) {
                b.set(i, 1, k, "minecraft:pink_carpet");
            }
        }
        // upstairs: the bedroom's bed (a pillow at its head), toy box and wardrobe; the bathroom's tub; rugs
        int up = HOUSE_UP + 1;
        for (int i = HOUSE_X0; i <= HOUSE_X1; i++) {
            for (int k = HOUSE_Z0 + 1; k < HOUSE_Z1; k++) {
                if (k != HOUSE_MID_Z) {
                    b.set(i, up, k, k < HOUSE_MID_Z ? "minecraft:pink_carpet" : "minecraft:light_blue_carpet");
                }
            }
        }
        b.set(HOUSE_X1 - 1, up, HOUSE_Z0 + 2, "minecraft:red_wool");
        b.set(HOUSE_X1, up, HOUSE_Z0 + 2, "minecraft:white_wool");
        b.set(HOUSE_X1, up, HOUSE_Z0 + 3, "minecraft:yellow_concrete"); // the toy box, by the bed (not the railing)
        for (int j = up; j <= SIDE_TOP; j++) {
            b.set(HOUSE_X1, j, HOUSE_Z0 + 1, PLANKS);
        }
        for (int k = HOUSE_MID_Z + 1; k < HOUSE_Z1; k++) {
            b.set(HOUSE_X1, up, k, MARBLE_WHITE);
            b.set(HOUSE_X1, up + 1, k, "minecraft:light_blue_carpet");
        }
        // the staircase up the porch: a stair a block up, each on solid blocks (nothing to crawl under), walled to the
        // ceiling on the maze's side and past its top step, so nobody steps or drops off it onto the maze's hedge
        for (int n = 0; n < STEP_Z.length; n++) {
            for (int j = 1; j <= n; j++) {
                b.set(PORCH_X, j, STEP_Z[n], DOLL_FLOOR);
            }
            b.set(PORCH_X, n + 1, STEP_Z[n], DOLL_STAIRS);
            for (int j = 1; j <= SIDE_TOP; j++) {
                b.set(PORCH_X - 1, j, STEP_Z[n], DOLL_WALL);
            }
        }
        for (int j = STEP_Z.length; j <= SIDE_TOP; j++) {
            b.set(PORCH_X, j, STEP_Z[STEP_Z.length - 1] - 1, DOLL_WALL);
        }
        // a railing along the upper floor's open front (but the landing), too high to hop and joined end to end
        for (int k = HOUSE_Z0 + 1; k < HOUSE_Z1; k++) {
            if (k != HOUSE_MID_Z) {
                b.set(HOUSE_X0, up, k, RAILING);
            }
        }
    }

    // ---- plan 17 (0.61.0): the Mini World's meadow ---------------------------------------------------

    /**
     * Plan 17, the Mouse House (by the side doorway, the owner's design): a little cheese-yellow house on a solid base,
     * its one room up {@value #MOUSE_UP} blocks (the base is solid: nothing under it to crawl into). Its only way in is
     * the mouse hole ({@link #MOUSE_HOLE}) at the top of two steps outside: a gap half a block high under a top slab, so
     * only the tiniest visitor (the bar's tiny drink in the Mini World: a quarter of a block tall) gets through; a
     * visitor only Mini-World small (more than half a block tall) does not. The room behind it is two blocks high
     * everywhere, so anyone in it can grow back with room to spare; a pillar inside hides its treat from the hole. Its
     * way out is a window in its back wall ({@link #MOUSE_OUT}) at the room's floor, a drop of two blocks to the meadow:
     * nobody hops back up two blocks, at any size.
     */
    private static void mouseHouse(Builder b) {
        for (int i = MOUSE_X0; i <= MOUSE_X1; i++) {
            for (int k = MOUSE_Z0; k <= MOUSE_Z1; k++) {
                b.set(i, 0, k, PLANKS); // no hidden light under it (the meadow's carpet has them)
                boolean wall = i == MOUSE_X0 || i == MOUSE_X1 || k == MOUSE_Z0 || k == MOUSE_Z1;
                for (int j = 1; j <= MOUSE_UP; j++) {
                    b.set(i, j, k, MOUSE_WALL);
                }
                for (int j = MOUSE_UP + 1; j <= MOUSE_UP + 2; j++) {
                    b.set(i, j, k, wall ? MOUSE_WALL : AIR);
                }
                b.set(i, MOUSE_UP + 3, k, MOUSE_ROOF);
            }
        }
        b.set(MOUSE_LIGHT[0], MOUSE_UP, MOUSE_LIGHT[1], LIGHT); // a glowing tile in its floor
        for (int j = MOUSE_UP + 1; j <= MOUSE_UP + 2; j++) {
            b.set(MOUSE_PILLAR[0], j, MOUSE_PILLAR[1], MOUSE_WALL); // the treat out of sight of the hole
            b.set(MOUSE_OUT[0], j, MOUSE_OUT[1], AIR); // the window out
        }
        b.set(MOUSE_HOLE[0], MOUSE_UP + 1, MOUSE_HOLE[1], MOUSE_HOLE_SLAB); // the mouse hole under it
        // the two steps up to the hole's doorstep, from the lane's end
        for (int i = MOUSE_STEP_X; i <= MOUSE_HOLE[0]; i++) {
            b.set(i, 0, MOUSE_Z0 - 1, PLANKS);
        }
        b.set(MOUSE_STEP_X, 1, MOUSE_Z0 - 1, MOUSE_STAIRS);
        b.set(MOUSE_STEP_X + 1, 1, MOUSE_Z0 - 1, MOUSE_WALL);
        b.set(MOUSE_STEP_X + 1, 2, MOUSE_Z0 - 1, MOUSE_STAIRS);
        for (int j = 1; j <= MOUSE_UP; j++) {
            b.set(MOUSE_HOLE[0], j, MOUSE_Z0 - 1, MOUSE_WALL);
        }
    }

    /**
     * Plan 17, the castle (the meadow's back corner): a stone tower {@value #CASTLE_UP} blocks high, its top a lookout
     * over the hedges with battlements, up by a stair on its north side, down by a slide along the back wall. A way a
     * block wide between it and the Mouse House keeps the slide's foot and the Mouse House's window on the meadow. The tower
     * is solid; every step is a stair (a block up at a time); nothing over the lookout lower than the roof's beams.
     */
    private static void castle(Builder b) {
        for (int i = CASTLE_X0; i <= MINI_X1; i++) {
            for (int k = CASTLE_Z0; k <= b.z1; k++) {
                b.set(i, 0, k, PLANKS); // no hidden light under it
                for (int j = 1; j <= CASTLE_UP; j++) {
                    b.set(i, j, k, CASTLE_STONE);
                }
            }
        }
        b.set(CASTLE_LIGHT[0], CASTLE_UP, CASTLE_LIGHT[1], LIGHT); // a glowing tile in the lookout's floor
        for (int[] m : MERLONS) {
            b.set(m[0], CASTLE_UP + 1, m[1], CASTLE_STONE);
        }
        for (int n = 0; n < CASTLE_UP; n++) {
            int k = CASTLE_Z0 - CASTLE_UP + n; // the stair up its north side, a block a step, south to the lookout
            b.set(CASTLE_STAIR_X, 0, k, PLANKS);
            for (int j = 1; j <= n; j++) {
                b.set(CASTLE_STAIR_X, j, k, CASTLE_STONE);
            }
            b.set(CASTLE_STAIR_X, n + 1, k, CASTLE_STAIRS);
        }
        for (int n = 0; n < CASTLE_UP; n++) {
            int i = CASTLE_X0 - 1 - n; // the slide down, west along the back wall
            b.set(i, 0, b.z1, PLANKS);
            for (int j = 1; j < CASTLE_UP - n; j++) {
                b.set(i, j, b.z1, SLIDE_BASE);
            }
            b.set(i, CASTLE_UP - n, b.z1, SLIDE);
        }
    }

    /** Plan 17, the toadstool: a giant red mushroom, its cap high over the meadow (three blocks to stand under). */
    private static void toadstool(Builder b) {
        b.set(TOADSTOOL[0], 0, TOADSTOOL[1], PLANKS);
        for (int j = 1; j < TOADSTOOL_UP; j++) {
            b.set(TOADSTOOL[0], j, TOADSTOOL[1], STEM);
        }
        for (int di = -1; di <= 1; di++) {
            for (int dk = -1; dk <= 1; dk++) {
                b.set(TOADSTOOL[0] + di, TOADSTOOL_UP, TOADSTOOL[1] + dk, CAP);
            }
        }
        b.set(TOADSTOOL[0], TOADSTOOL_UP + 1, TOADSTOOL[1], CAP);
    }

    /**
     * Plan 17, the cave: a mossy rock against the back wall with a tunnel two blocks high into it from the east, lit
     * from its floor; at its back, the secret room's tiny door ({@link #secretDoor}: an entity, not a block).
     */
    private static void cave(Builder b) {
        for (int i = CAVE_X0; i <= CAVE_X1; i++) {
            for (int k = CAVE_Z0; k <= b.z1; k++) {
                b.set(i, 0, k, PLANKS);
                for (int j = 1; j <= 3; j++) {
                    b.set(i, j, k, j == 3 ? CAVE_TOP : CAVE_ROCK);
                }
            }
            b.set(i, 0, CAVE_Z, LIGHT);
            b.set(i, 1, CAVE_Z, AIR);
            b.set(i, 2, CAVE_Z, AIR);
        }
    }

    /** Plan 15, the dance floor's tiles (x, z offsets; the party floor is x 17-24, z 32-42) and its colours. */
    static final int DANCE_X0 = 18;
    static final int DANCE_X1 = 23;
    static final int DANCE_Z0 = MAIN_Z + 1;
    static final int DANCE_Z1 = MAIN_Z + 9;
    static final int PARTY_X1 = 24;
    static final int PARTY_Z1 = MAIN_Z + 10;
    static final String[] DANCE = {"minecraft:magenta_concrete", "minecraft:light_blue_concrete",
            "minecraft:yellow_concrete", "minecraft:lime_concrete"};
    /** Plan 15, the trampoline: its slime (x, z), its rim's column and row, the gap in the rim; slime. */
    static final int TRAMP_X0 = 26;
    static final int TRAMP_X1 = 30;
    static final int TRAMP_Z0 = MAIN_Z;
    static final int TRAMP_Z1 = MAIN_Z + 5;
    static final int TRAMP_RIM_X = 25;
    static final int TRAMP_RIM_Z = MAIN_Z + 6;
    static final int[] TRAMP_GAP_Z = {MAIN_Z + 3, MAIN_Z + 4};
    public static final String SLIME = "minecraft:slime_block";
    /** Plan 15, the Party Room's stools (x, z, the way the sitter faces): two facing the trampoline, two the dance floor. */
    static final int[][] PARTY_STOOLS = {{26, MAIN_Z + 8, 180}, {29, MAIN_Z + 8, 180}, {17, MAIN_Z + 3, -90},
            {17, MAIN_Z + 7, -90}};
    /** Plan 15, the gold garden path (x) down the west wall, past the Mini World; plan 17: to the side doorway (z). */
    static final int GARDEN_X0 = 17;
    static final int GARDEN_X1 = 18;
    static final int GARDEN_Z1 = MAIN_Z + 22;
    /** Plan 17, the shrink-bottle stand (x, z): a shelf on the party floor by the garden path and the Mini World. */
    static final int[] STAND = {GARDEN_X0, MAIN_Z + 10};
    /**
     * Plan 15, the Mini World: its hedge's corners (x, z: the west hedge, the north and south hedges), the maze's east
     * and south hedges, its doorways (the way in from the party floor and the side one onto the garden path), the maze's
     * gold middle, its way out, and its open ways between its little rooms.
     */
    static final int MINI_X0 = 19;
    static final int MINI_X1 = 30;
    static final int MINI_Z0 = MAIN_Z + 11;
    /** Plan 17: to the room's back wall (plan 15: z 54, the trophy end beyond it). */
    static final int MINI_Z1 = MAIN_Z + ANNEX_Z - 2;
    static final int MAZE_X1 = 25;
    static final int MAZE_Z1 = MAIN_Z + 19;
    static final int[] MINI_DOOR = {20, MINI_Z0};

    /** The Mini World's front doorway (x, z) in {@code box}: plan 20's stands under the giant toadstool. */
    static int[] frontDoor(Box box) {
        return high(box) ? KidsWing.MINI_DOOR : MINI_DOOR;
    }

    /** The shrink-bottle stand's place (x, z) in {@code box}. */
    static int[] standAt(Box box) {
        return high(box) ? KidsWing.STAND : STAND;
    }

    static final int[] MINI_SIDE_DOOR = {MINI_X0, MAIN_Z + 21};
    static final int[] MAZE_GOAL = {22, MAIN_Z + 16};
    static final int[] MAZE_EXIT = {MAZE_X1, MAIN_Z + 12};
    static final int[][] MAZE_OPEN = {{20, MAIN_Z + 13}, {20, MAIN_Z + 15}, {20, MAIN_Z + 17}, {21, MAIN_Z + 18},
            {23, MAIN_Z + 18}, {24, MAIN_Z + 17}, {24, MAIN_Z + 15}, {24, MAIN_Z + 13}, {21, MAIN_Z + 14},
            {22, MAIN_Z + 13}, {22, MAIN_Z + 17}};
    static final String GOAL_CARPET = "minecraft:yellow_carpet";
    static final String ARCH = "minecraft:purple_concrete";
    static final String ARCH_CAP = "minecraft:pearlescent_froglight[axis=y]";
    static final String ARCH_SILL = ARCH;
    /** Plan 15, the lane along the Mini World's south hedge (z), and the porch (x) in front of the doll's house. */
    static final int LANE_Z0 = MAIN_Z + 20;
    static final int LANE_Z1 = MAIN_Z + 21;
    static final int PORCH_X = 26;
    /**
     * Plan 15, the doll's house: its corners (x 27-30, z 44-51), its inner wall's row, its upper floor's layer, its lamps
     * (x, y, z: set in its walls) and ceiling lights (x, z: in the upper floor), its table, its blocks; the porch's stairs
     * (z, the lowest first: each a block higher, its top level with the upper floor).
     */
    static final int HOUSE_X0 = 27;
    static final int HOUSE_X1 = 30;
    static final int HOUSE_Z0 = MAIN_Z + 12;
    static final int HOUSE_Z1 = MAIN_Z + 19;
    static final int HOUSE_MID_Z = MAIN_Z + 16;
    static final int HOUSE_UP = 4;
    static final int[][] HOUSE_LAMPS = {{28, 2, HOUSE_Z0}, {28, 6, HOUSE_Z0}, {29, 2, HOUSE_Z1}, {29, 6, HOUSE_Z1},
            {29, 2, HOUSE_MID_Z}, {29, 6, HOUSE_MID_Z}};
    static final int[][] HOUSE_CEILING_LIGHTS = {{29, HOUSE_Z0 + 2}, {29, HOUSE_MID_Z + 1}};
    static final int[] DOLL_TABLE = {28, HOUSE_Z0 + 2};
    static final String DOLL_WALL = "minecraft:pink_concrete";
    static final String DOLL_FLOOR = "minecraft:birch_planks";
    static final String DOLL_STAIRS = "minecraft:birch_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]";
    static final String RAILING = "minecraft:birch_fence";
    static final int[] STEP_Z = {HOUSE_Z1, HOUSE_Z1 - 1, HOUSE_Z1 - 2, HOUSE_Z1 - 3};
    /**
     * Plan 17, the Mouse House: its corners (x, z), how high its room's floor is, its blocks; the mouse hole (in its
     * north wall, at the room's floor), the window out (in its back wall), the pillar inside, the treat's corner, the
     * light in the floor, and the first of the two steps up to the hole (x; on the row in front of the house).
     */
    static final int MOUSE_X0 = 22;
    static final int MOUSE_X1 = 25;
    static final int MOUSE_Z0 = MAIN_Z + 23;
    static final int MOUSE_Z1 = MAIN_Z + 27;
    static final int MOUSE_UP = 2;
    static final int[] MOUSE_HOLE = {23, MOUSE_Z0};
    static final int[] MOUSE_OUT = {24, MOUSE_Z1};
    static final int[] MOUSE_PILLAR = {23, MAIN_Z + 25};
    static final int[] MOUSE_TREAT = {23, MAIN_Z + 26};
    static final int[] MOUSE_LIGHT = {24, MAIN_Z + 25};
    static final int MOUSE_STEP_X = 21;
    static final String MOUSE_WALL = "minecraft:smooth_sandstone";
    static final String MOUSE_ROOF = "minecraft:red_terracotta";
    static final String MOUSE_HOLE_SLAB = "minecraft:smooth_sandstone_slab[type=top,waterlogged=false]";
    static final String MOUSE_STAIRS = "minecraft:smooth_sandstone_stairs[facing=east,half=bottom,shape=straight,"
            + "waterlogged=false]";
    /**
     * Plan 17, the castle: its tower's corners (x, z; to the room's east and back walls), its height, its battlements
     * (x, z), the light in its lookout's floor, its blocks and its slide's.
     */
    static final int CASTLE_X0 = 27;
    static final int CASTLE_Z0 = MAIN_Z + 27;
    static final int CASTLE_UP = 3;
    static final int[][] MERLONS = {{27, MAIN_Z + 27}, {29, MAIN_Z + 27}, {27, MAIN_Z + 29}};
    /** Plan 17: the castle's stair (x; its three steps run south to the lookout's way in, between the merlons). */
    static final int CASTLE_STAIR_X = 28;
    static final int[] CASTLE_LIGHT = {29, MAIN_Z + 29};
    static final String CASTLE_STONE = "minecraft:stone_bricks";
    static final String CASTLE_STAIRS = "minecraft:stone_brick_stairs[facing=south,half=bottom,shape=straight,"
            + "waterlogged=false]";
    static final String SLIDE_BASE = "minecraft:yellow_concrete";
    static final String SLIDE = "minecraft:smooth_quartz_stairs[facing=east,half=bottom,shape=straight,"
            + "waterlogged=false]";
    /** Plan 17, the toadstool: its stem (x, z), its cap's layer, its blocks. */
    static final int[] TOADSTOOL = {28, MAIN_Z + 22};
    static final int TOADSTOOL_UP = 4;
    static final String STEM = "minecraft:mushroom_stem[down=false,east=true,north=true,south=true,up=false,west=true]";
    static final String CAP = "minecraft:red_mushroom_block[down=true,east=true,north=true,south=true,up=true,"
            + "west=true]";
    /** Plan 17, the cave: its rock's columns (x), its first row (to the back wall), the tunnel's row, its blocks. */
    static final int CAVE_X0 = 20;
    static final int CAVE_X1 = 22;
    static final int CAVE_Z0 = MAIN_Z + 28;
    static final int CAVE_Z = MAIN_Z + 29;
    static final String CAVE_ROCK = "minecraft:mossy_cobblestone";
    static final String CAVE_TOP = "minecraft:mossy_stone_bricks";
    /** Plan 15, the Party Room's beams (rows clear of the doll's house), its banners (x, z) and their colours, lamps. */
    static final int[] PARTY_BEAM_Z = {MAIN_Z + 6, MAIN_Z + 24, MAIN_Z + 28};
    static final int[][] PARTY_BANNERS = {{17, MAIN_Z + 3}, {30, MAIN_Z + 3}, {17, MAIN_Z + 9}, {30, MAIN_Z + 9},
            {17, MAIN_Z + 15}, {17, MAIN_Z + 21}, {17, MAIN_Z + 27}, {30, MAIN_Z + 27}};
    static final String[] PARTY_BANNER_DYES = {"red", "yellow", "light_blue", "lime", "magenta", "orange"};
    static final int[][] PARTY_LAMPS = {{27, MAIN_Z + 2}, {29, MAIN_Z + 5}, {22, MAIN_Z + 14}, {22, MAIN_Z + 18},
            {24, MAIN_Z + 21}, {20, MAIN_Z + 25}, {27, MAIN_Z + 25}, {23, MAIN_Z + 29}};

    /**
     * Plan 15: where a visitor is small in {@code box} (a box with the grown wing): the Mini World inside its hedges,
     * the two doorways included (a step through one is a step in). Feet anywhere else are their own size.
     */
    public static Box miniWorld(Box box) {
        return new Box(box.minX() + MINI_X0, box.minY() + 1, box.minZ() + MINI_Z0, box.minX() + MINI_X1,
                box.minY() + sideTop(box), box.minZ() + MINI_Z1);
    }

    /** Plan 15: the trampoline's slime in {@code box}, and the air over it up to the ceiling (where a bounce is). */
    public static Box trampoline(Box box) {
        return new Box(box.minX() + TRAMP_X0, box.minY(), box.minZ() + TRAMP_Z0, box.minX() + TRAMP_X1,
                box.minY() + sideTop(box), box.minZ() + TRAMP_Z1);
    }

    /** Plan 15: the maze's gold middle in {@code box} (its block's middle at the floor's top). */
    public static Place3 mazeGoal(Box box) {
        return new Place3(box.minX() + MAZE_GOAL[0] + 0.5, box.minY() + 1, box.minZ() + MAZE_GOAL[1] + 0.5, 0f);
    }

    /** Plan 15: the Mini World's two doorways in {@code box} (each the middle of its opening, at the floor's top). */
    public static List<Place3> miniDoors(Box box) {
        List<Place3> out = new ArrayList<>();
        for (int[] d : new int[][]{frontDoor(box), MINI_SIDE_DOOR}) {
            out.add(new Place3(box.minX() + d[0] + 0.5, box.minY() + 1, box.minZ() + d[1] + 0.5, 0f));
        }
        return out;
    }

    /** Plan 15: the lintel over the way in (x, y, z): while it stands, the Mini World is there (a saved room may not). */
    public static int[] miniLintel(Box box) {
        return new int[]{box.minX() + frontDoor(box)[0], box.minY() + 3, box.minZ() + frontDoor(box)[1]};
    }

    /**
     * Plan 15: where the NPC regulars never walk in {@code box}: the Mini World (a regular is never small, and the maze
     * is no way to anywhere). None without the grown wing.
     */
    static List<Box> keepOut(Box box) {
        return grown(box) ? List.of(miniWorld(box)) : List.of();
    }

    /** Plan 13: the ball pit's inside in {@code box} (inside its padded wall, from its floor up to its rim's top). */
    public static Box ballPitInside(Box box) {
        return new Box(box.minX() + ARCADE_X0 + pitX0(box) + 1, box.minY() + 1, box.minZ() + PIT_Z0 + 1,
                box.minX() + ARCADE_X0 + pitX1(box) - 1, box.minY() + 2, box.minZ() + PIT_Z1 - 1);
    }

    // ---- 0.43.0: upstairs, reached by a tap (a teleport), never by a passage --------------------------------

    /** The upstairs rooms' floor (over the side rooms' roofs), the walls' top row, and their glass roof (the box's top). */
    static final int UP_FLOOR = SIDE_ROOF + 1;
    static final int UP_TOP = 14;
    /** The secret room's trophy ledges (top slabs) at these heights, and its centre pedestal. */
    static final int[] LEDGE_Y = {11, 13};
    static final int SECRET_CX = 23;
    static final int SECRET_CZ = 40;
    /**
     * The centre pedestal in the grown wing's room: plan 13 put it in the middle of the longer room; plan 15 in the
     * middle of the trophy half, its ledges from {@link #SECRET_LEDGE_Z0} to the back wall.
     */
    static final int GROWN_SECRET_CZ = MAIN_Z + 23;
    static final int SECRET_LEDGE_Z0 = MAIN_Z + 16;
    /** The upstairs rooms' beams (rows clear of the secret room's trophy places, which are on odd rows). */
    static final int[] UP_BEAM_Z = {MAIN_Z + 4, MAIN_Z + 12};
    static final int[] GROWN_UP_BEAM_Z = {MAIN_Z + 4, MAIN_Z + 12, MAIN_Z + 20, MAIN_Z + 28};

    /** The secret room's centre pedestal's row in {@code box}. */
    static int secretCz(Box box) {
        return grown(box) ? GROWN_SECRET_CZ : SECRET_CZ;
    }

    /** The upstairs beams' rows in a room of this size. */
    private static int[] upBeams(Builder b) {
        return b.big ? GROWN_UP_BEAM_Z : UP_BEAM_Z;
    }
    /**
     * The Game Parlor's two card tables (x, z offsets of each table's north-west felt block): Twenty-One and Higher or
     * Lower. Since plan 10 (the owner: "maybe we can make the 4 person tables a bit larger") each is
     * {@value #PARLOR_TABLE_W} felt wide (x) and {@value #PARLOR_TABLE_D} long (z), with a chair at each of its four
     * corners, two down each side with a gap between (two chairs side by side would be a bench).
     */
    static final int[][] PARLOR_TABLE = {{4, 41}, {10, 41}};
    static final int PARLOR_TABLE_W = 2;
    static final int PARLOR_TABLE_D = 3;
    /**
     * The Game Parlor's floor (plan 10; the owner: "if you are going to do tables in green we shouldnt use that as the
     * carpet"): a red casino carpet, so the green felt tables stand out. (Before plan 10: green carpet.)
     */
    public static final String PARLOR_CARPET = "minecraft:red_carpet";
    /** The parlor's machines on its walls (x, z, yaw): two Ore Slots, the Wheel, Coin Flip. */
    static final int[][] PARLOR_WALL = {{1, 37, -90}, {1, 40, -90}, {14, 37, 90}, {14, 40, 90}};
    /**
     * The games those stand for, in order: the walls' four, then the two tables; then (plan 14, a grown wing only)
     * {@link #PARLOR_WALL_MORE}'s three and Texas Hold'em's table ({@link #HOLDEM_TABLE}). New ones go at the END: a
     * machine's place in this list is how its display is kept.
     */
    public static final List<String> PARLOR_GAMES = List.of("ore_slots", "ore_slots", "wheel", "coin_flip",
            "twenty_one", "higher_lower", "bingo", "video_poker", "creeper_fuse", "holdem");
    /**
     * Plan 14 (0.57.0; the owner: "Let's do the games you mentioned next!"): three more machines on the grown Parlor's
     * walls (x, z, yaw): Bingo Night, Video Poker, Creeper Fuse. Each has a mat, as the first four. Plan 15 moved them
     * (plan 14 had them at x 1 z 44 and 47, x 14 z 44): Bingo Night and Video Poker down the east wall with the other
     * machines, Creeper Fuse in the slots corner on the west wall.
     */
    static final int[][] PARLOR_WALL_MORE = {{14, MAIN_Z + 15, 90}, {14, MAIN_Z + 18, 90}, {1, MAIN_Z + 27, -90}};
    /**
     * Plan 14: Texas Hold'em's card table (plan 14: x 4, z 46, the first spare table's place). Plan 15: in the card
     * corner's second row, under Twenty-One's.
     */
    static final int[] HOLDEM_TABLE = {2, MAIN_Z + 16};
    /**
     * Plan 15, the grown Parlor's card corner: Twenty-One's and Higher or Lower's tables (as {@link #PARLOR_TABLE}),
     * and the spare table beside Hold'em's, set for the next card game (its felt and its four chairs are there).
     */
    static final int[][] GROWN_PARLOR_TABLE = {{2, MAIN_Z + 10}, {8, MAIN_Z + 10}};
    static final int[] SPARE_TABLE = {8, MAIN_Z + 16};
    /**
     * Plan 15, the grown Parlor's first four machines (as {@link #PARLOR_WALL}: both Ore Slots, the Wheel, Coin Flip):
     * the Ore Slots in the slots corner on the west wall, the Wheel and Coin Flip at the head of the east wall's row.
     */
    static final int[][] GROWN_PARLOR_WALL = {{1, MAIN_Z + 21, -90}, {1, MAIN_Z + 24, -90}, {14, MAIN_Z + 9, 90},
            {14, MAIN_Z + 12, 90}};
    /** Plan 15: the lanterns over the card tables (x, z: over each one's felt). */
    static final int[][] CARD_PENDANTS = {{3, MAIN_Z + 11}, {9, MAIN_Z + 11}, {3, MAIN_Z + 17}, {9, MAIN_Z + 17}};
    public static final String FELT_BLOCK = "minecraft:green_wool";
    public static final String BRASS = "minecraft:waxed_cut_copper";
    public static final String LEDGE_SLAB = "minecraft:dark_oak_slab[type=top,waterlogged=false]";

    /** An upstairs room's air in {@code box}: x0 + 1 .. x0 + 14, over the side room. */
    static Box upInside(Box box, int x0) {
        return new Box(box.minX() + x0 + 1, box.minY() + UP_FLOOR + 1, box.minZ() + MAIN_Z + 1, box.minX() + x0 + 14,
                box.minY() + UP_TOP, box.minZ() + z1(box));
    }

    /** The secret room's air in {@code box} (plan 17, a tall box: the attic's). */
    public static Box secretInside(Box box) {
        if (high(box)) {
            return new Box(box.minX() + ATTIC_X0 + 1, box.minY() + ATTIC_FLOOR + 1, box.minZ() + ATTIC_Z0 + 1,
                    box.minX() + ATTIC_X0 + 14, box.minY() + (domed(box) ? ATTIC_FLOOR + TrophyHall.DOME_TOP - 1
                    : ATTIC_TOP), box.minZ() + z1(box));
        }
        return upInside(box, TROPHY_X0);
    }

    /** The Game Parlor's air in {@code box} (plan 17, a tall box: the whole upstairs, up to its beams). */
    public static Box parlorInside(Box box) {
        if (high(box)) {
            return new Box(box.minX() + 1, box.minY() + SecretParlor.FLOOR + 1, box.minZ() + MAIN_Z + 1, box.minX() + 30,
                    box.minY() + SecretParlor.TOP, box.minZ() + z1(box));
        }
        return upInside(box, ARCADE_X0);
    }

    /**
     * An upstairs room's shell, west wall at {@code x0}: a whole floor at {@value #UP_FLOOR} (over the side room's
     * roof), walls of their own on every side (the main room's south windows look onto a wall), panelling to a chair
     * rail and plaster above, beams under a glass roof.
     */
    private static void upShell(Builder b, int x0, String floor) {
        int z0 = MAIN_Z;
        int z1 = b.z1 + 1;
        for (int i = x0; i <= x0 + 15; i++) {
            for (int k = z0; k <= z1; k++) {
                b.set(i, UP_FLOOR, k, (i == x0 || i == x0 + 15 || k == z0 || k == z1) ? PLANKS : floor);
                b.set(i, ROOF, k, ROOF_GLASS);
                boolean edgeX = i == x0 || i == x0 + 15;
                boolean edgeZ = k == z0 || k == z1;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                String axis = edgeZ && !edgeX ? "x" : "z";
                for (int j = UP_FLOOR + 1; j <= UP_TOP; j++) {
                    String block;
                    if (edgeX && edgeZ) {
                        block = log("y");
                    } else if (j <= UP_FLOOR + 2) {
                        block = PLANKS;
                    } else if (j == UP_FLOOR + 3) {
                        block = log(axis);
                    } else {
                        block = PLASTER;
                    }
                    b.set(i, j, k, block);
                }
            }
        }
        for (int k : upBeams(b)) {
            for (int i = x0 + 1; i <= x0 + 14; i++) {
                b.set(i, UP_TOP, k, log("x"));
            }
        }
    }

    /**
     * The secret trophy room (0.43.0; the owner: "her own little trophy room (make it a secret room) that shows all
     * her high scores"), over the Trophy Room: cosy dark oak, a brown rug over hidden lights, two rows of trophy ledges
     * round three walls, a quartz pedestal in the middle (the visitor's own head and name stand on it), lanterns. Its
     * trophies are each visitor's own, drawn for them alone; the way in is a little gold star in the Trophy Room.
     *
     * <p>Plan 15, the grown wing (tidied to match the Party Room's trophy end): the ledges and the big cup's pedestal are
     * in the room's far half ({@link #SECRET_LEDGE_Z0} on), a red runner leads from the door to the cup, and a planter
     * stands in each corner by the door.
     */
    private static void secretRoom(Builder b) {
        if (b.high) {
            attic(b);
            return;
        }
        int x0 = TROPHY_X0;
        upShell(b, x0, PLANKS);
        for (int i = x0 + 1; i <= x0 + 14; i++) {
            for (int k = SIDE_Z0 + 1; k <= b.z1; k++) {
                b.set(i, UP_FLOOR + 1, k, RUG);
                if (Math.floorMod(i - x0, 3) == 2 && Math.floorMod(k - SIDE_Z0, 3) == 2) {
                    b.set(i, UP_FLOOR, k, LIGHT);
                }
            }
        }
        if (b.big) {
            TrophyHall.build(b); // plan 19 (plan 17: the weekly podium and the record pedestals, up from the Party Room)
            return;
        }
        for (int y : LEDGE_Y) {
            for (int k = SIDE_Z0 + 2; k <= b.z1 - 1; k++) {
                b.set(x0 + 1, y, k, LEDGE_SLAB);
                b.set(x0 + 14, y, k, LEDGE_SLAB);
            }
            for (int i = x0 + 2; i <= x0 + 13; i++) {
                b.set(i, y, b.z1, LEDGE_SLAB);
            }
        }
        b.set(SECRET_CX, UP_FLOOR + 1, secretCz(b.box), PEDESTAL);
        for (int i : new int[]{x0 + 4, x0 + 11}) {
            for (int k : upBeams(b)) {
                b.set(i, UP_TOP - 1, k, HANGING); // hung from the beams
            }
        }
    }

    /**
     * The Game Parlor (0.43.0; the owner: "maybe that would be fun since we have a bunch of chance games"), over the
     * Arcade Room and reached from the 19th Hole, never the Foyer: a red carpet, green felt tables, brass trim, warm lamps; two
     * Ore Slots machines and Coin Flip and the Wheel on its walls, a card table each for Twenty-One and Higher or Lower.
     * The machines are displays you tap (the games of chance's own gate: {@code hcm.games.chance}, the day's token
     * limit, Take a break, the click cooldown).
     *
     * <p>Plan 15: the grown wing's Parlor is laid out again ({@link #grownParlor}); a wing kept at its old size keeps this
     * one, block for block.
     */
    private static void parlor(Builder b) {
        if (b.big) {
            grownParlor(b);
            return;
        }
        int x0 = ARCADE_X0;
        parlorFloor(b);
        for (int[] t : PARLOR_TABLE) {
            cardTable(b, t);
        }
        for (int[] m : PARLOR_WALL) {
            b.set(m[0], UP_FLOOR, m[1], MAT);
        }
        for (int i : new int[]{x0 + 4, x0 + 11}) {
            for (int k : upBeams(b)) {
                b.set(i, UP_TOP - 1, k, HANGING); // hung from the beams
            }
        }
        raceTable(b);
    }

    /**
     * The Parlor's shell, its red carpet over hidden lights, and the brass rail along its back wall. Plan 20 (the owner:
     * "The casino stuff has to stay in a secret space"): a white ceiling between the beams, under the glass, so nobody
     * looks down into it from outside; its lamps hang from it.
     */
    private static void parlorFloor(Builder b) {
        int x0 = ARCADE_X0;
        upShell(b, x0, PLANKS);
        for (int i = x0 + 1; i <= x0 + 14; i++) {
            for (int k = MAIN_Z + 1; k <= b.z1; k++) {
                if (b.get(i, UP_TOP, k).equals(AIR)) {
                    b.set(i, UP_TOP, k, MARBLE_WHITE);
                }
            }
        }
        for (int i = x0 + 2; i <= x0 + 13; i++) {
            for (int k = SIDE_Z0 + 2; k <= b.z1 - 1; k++) {
                b.set(i, UP_FLOOR + 1, k, PARLOR_CARPET);
                if (Math.floorMod(i - x0, 3) == 2 && Math.floorMod(k - SIDE_Z0, 3) == 2) {
                    b.set(i, UP_FLOOR, k, LIGHT);
                }
            }
        }
        for (int i = x0 + 1; i <= x0 + 14; i++) {
            b.set(i, UP_FLOOR + 3, b.z1 + 1, BRASS); // a brass rail along the back wall
        }
    }

    /**
     * Plan 15, the grown wing's Parlor (the owner: "The Parlor needs to be reworked as well so the tables and casino
     * cabinets fit a bit better now that things have changed sizes"), like with like, round Mob Races' table (which is
     * where it was, block for block: it is the hit):
     * <ul>
     *   <li><b>the track</b> (the north, z 33-40): the arrival, Mob Races' table and its way round, and a clear row
     *   more before anything else; nothing on the walls beside it, a planter in each corner by the door.</li>
     *   <li><b>the card corner</b> (z 42-50): four card tables in two rows of two, Twenty-One and Higher or Lower, then
     *   Texas Hold'em and a spare table set for the next card game, a lantern on a chain over each; an aisle two wide
     *   down the middle and three rows between the two rows of tables.</li>
     *   <li><b>the machines</b> down the east wall beside the card corner (the Wheel, Coin Flip, Bingo Night, Video
     *   Poker), three apart, a lane two wide in front of them.</li>
     *   <li><b>the slots corner</b> (the south-west): both Ore Slots and Creeper Fuse on the west wall by the back row's
     *   slot machines and the Scratch Ticket's booth (those are where they were).</li>
     *   <li><b>the sports corner</b> (the south-east): the Sports Board on the east wall over its counter and stools, and
     *   the lounge's armchairs facing it across the room.</li>
     * </ul>
     * A machine's index in {@link #PARLOR_GAMES} is unchanged; only its place is new ({@link #parlorMachines}), and a
     * machine that moved is drawn again where it is now ({@code SideRooms} keeps a machine by its index and its place).
     */
    private static void grownParlor(Builder b) {
        int x0 = ARCADE_X0;
        parlorFloor(b);
        for (int[] t : GROWN_PARLOR_TABLE) {
            cardTable(b, t);
        }
        cardTable(b, HOLDEM_TABLE);
        cardTable(b, SPARE_TABLE); // set and ready, no game on it yet: its chairs come after the others'
        for (int[] m : GROWN_PARLOR_WALL) {
            b.set(m[0], UP_FLOOR, m[1], MAT);
        }
        for (int[] m : PARLOR_WALL_MORE) {
            b.set(m[0], UP_FLOOR, m[1], MAT);
        }
        for (int i : new int[]{x0 + 4, x0 + 11}) {
            for (int k : upBeams(b)) {
                b.set(i, UP_TOP - 1, k, HANGING); // hung from the beams
            }
        }
        for (int[] p : CARD_PENDANTS) { // a lantern over each card table
            b.set(x0 + p[0], UP_TOP - 1, p[1], HANGING);
        }
        for (int i : new int[]{x0 + 1, x0 + 14}) { // a planter either side of the door
            b.set(i, UP_FLOOR + 1, SIDE_Z0 + 1, PLANTER);
            b.set(i, UP_FLOOR + 2, SIDE_Z0 + 1, SHRUB);
        }
        raceTable(b);
        lounge(b);
        sportsbook(b);
        sportsTvs(b);
    }

    /**
     * Plan 16, the sports corner's TVs (0.60.0; the owner: "For the bar, can you make several TVs?"), each a black
     * screen in a polished blackstone frame, with a live score on it ({@code SportsBar} draws the scores, for everyone:
     * nothing needs the pack):
     * <ul>
     *   <li><b>the wall TV</b>: set into the east wall south of the Sports Board, a screen two wide and two high
     *   ({@link #WALL_TV_Z0} to 61) in a frame whose foot is on the floor, one frame block between it and the board;</li>
     *   <li><b>two hanging TVs</b>, one under each beam either end of the lounge ({@link #HANG_TV_Z}), a screen three
     *   wide and two high ({@link #HANG_TV_X0} to 8) between two frame posts, a picture on both sides; their foot is two
     *   blocks over the floor, so everyone walks under them, and the beams' lanterns are where they were.</li>
     * </ul>
     * The Sports Board, its counter and stools, the lounge's armchairs, every machine and Mob Races' table are where
     * they were.
     */
    private static void sportsTvs(Builder b) {
        int wall = ARCADE_X0 + 15;
        for (int k = WALL_TV_Z0 - 1; k <= WALL_TV_Z0 + 2; k++) {
            for (int j = UP_FLOOR + 1; j <= UP_FLOOR + 4; j++) {
                boolean face = k >= WALL_TV_Z0 && k <= WALL_TV_Z0 + 1 && j >= UP_FLOOR + 2 && j <= UP_FLOOR + 3;
                b.set(wall, j, k, face ? TV_SCREEN : TV_FRAME);
            }
        }
        for (int k : HANG_TV_Z) {
            for (int j = UP_TOP - 2; j <= UP_TOP - 1; j++) {
                for (int i = HANG_TV_X0 - 1; i <= HANG_TV_X0 + 3; i++) {
                    boolean post = i == HANG_TV_X0 - 1 || i == HANG_TV_X0 + 3;
                    b.set(ARCADE_X0 + i, j, k, post ? TV_FRAME : TV_SCREEN);
                }
            }
        }
        videoWall(b);
    }

    /**
     * Plan 16, the video wall (0.60.0; the owner plays real video with their own Collins plugin, which draws a video on
     * a flat rectangle of blocks they mark): a black screen {@value #VIDEO_W} wide and {@value #VIDEO_H} high set flush
     * into the east wall's north end ({@link #VIDEO_Z0} to 40, beside Mob Races' track, where the wall is bare), its
     * foot on the floor, in a polished blackstone frame (a post either end, and a row over it under the roof). Nothing
     * of HCM's stands or is drawn in front of it; it is only blocks, for the owner to make a Collins screen of
     * ({@link #videoWall(Box)} gives its corners).
     */
    private static void videoWall(Builder b) {
        int wall = ARCADE_X0 + 15;
        for (int k = VIDEO_Z0 - 1; k <= VIDEO_Z0 + VIDEO_W; k++) {
            for (int j = UP_FLOOR + 1; j <= UP_FLOOR + VIDEO_H + 1; j++) {
                boolean screen = k >= VIDEO_Z0 && k < VIDEO_Z0 + VIDEO_W && j <= UP_FLOOR + VIDEO_H;
                b.set(wall, j, k, screen ? TV_SCREEN : TV_FRAME);
            }
        }
    }

    /** The video wall's first row (z), and its size (blocks: along the wall, and up from the floor). */
    static final int VIDEO_Z0 = MAIN_Z + 2;
    public static final int VIDEO_W = 7;
    public static final int VIDEO_H = 4;

    /**
     * The video wall's screen in {@code box} (plan 16): its two corner blocks, {x1, y1, z1, x2, y2, z2} (the lower
     * north one, then the upper south one), the blocks to mark for a Collins screen; {@code null} in a wing kept at its
     * old size. Its face looks west into the Parlor.
     */
    public static int[] videoWall(Box box) {
        if (!grown(box)) {
            return null;
        }
        if (high(box)) { // plan 17: high over the sports bar's counter, on the media wall
            int x = box.minX() + SecretParlor.MEDIA_X;
            return new int[]{x, box.minY() + SecretParlor.VIDEO_Y0, box.minZ() + SecretParlor.VIDEO_Z0, x,
                    box.minY() + SecretParlor.VIDEO_Y0 + SecretParlor.VIDEO_H - 1, box.minZ() + SecretParlor.VIDEO_Z0 + SecretParlor.VIDEO_W - 1};
        }
        int x = box.minX() + ARCADE_X0 + 15;
        return new int[]{x, box.minY() + UP_FLOOR + 1, box.minZ() + VIDEO_Z0, x, box.minY() + UP_FLOOR + VIDEO_H,
                box.minZ() + VIDEO_Z0 + VIDEO_W - 1};
    }

    /** Plan 16: a TV's frame and its screen. */
    public static final String TV_FRAME = MAT;
    public static final String TV_SCREEN = "minecraft:black_concrete";
    /** The wall TV's screen's first row (z): two wide, in the east wall, its frame one row either side. */
    static final int WALL_TV_Z0 = MAIN_Z + 28;
    /** The hanging TVs' rows (under the beams either end of the lounge) and their screens' first column (x). */
    static final int[] HANG_TV_Z = {MAIN_Z + 20, MAIN_Z + 28};
    static final int HANG_TV_X0 = 6;
    /** A hanging TV's screen is this many wide. */
    static final int HANG_TV_W = 3;

    /**
     * A TV's screen (plan 16): the middle of its face (on the face itself), the way it faces (a yaw, as a machine's),
     * and its size in blocks.
     */
    public record Tv(Place3 at, double width, double height) {
    }

    /**
     * The sports corner's TV screens in {@code box} (plan 16): the wall TV's, then each hanging TV's south face and
     * north face. None in a wing kept at its old size.
     */
    public static List<Tv> parlorTvs(Box box) {
        if (!grown(box)) {
            return List.of();
        }
        List<Tv> out = new ArrayList<>();
        if (high(box)) { // plan 17: the media wall's two, either side of the board, then the hanging TV's two faces
            for (int z : SecretParlor.WALL_TV_Z) {
                out.add(new Tv(new Place3(box.minX() + SecretParlor.MEDIA_X + 0.0, box.minY() + SecretParlor.FLOOR + 3.0,
                        box.minZ() + z + 1.0,
                        90f), 2, 2));
            }
            double x = box.minX() + SecretParlor.HANG_TV_X0 + SecretParlor.HANG_TV_W / 2.0;
            double y = box.minY() + SecretParlor.HANG + 1.0;
            out.add(new Tv(new Place3(x, y, box.minZ() + SecretParlor.HANG_TV_Z + 1.0, 0f), SecretParlor.HANG_TV_W, 2));
            out.add(new Tv(new Place3(x, y, box.minZ() + SecretParlor.HANG_TV_Z, 180f), SecretParlor.HANG_TV_W, 2));
            return out;
        }
        out.add(new Tv(new Place3(box.minX() + ARCADE_X0 + 15.0, box.minY() + UP_FLOOR + 3.0,
                box.minZ() + WALL_TV_Z0 + 1.0, 90f), 2, 2));
        for (int k : HANG_TV_Z) {
            double x = box.minX() + ARCADE_X0 + HANG_TV_X0 + HANG_TV_W / 2.0;
            double y = box.minY() + UP_TOP - 1.0;
            out.add(new Tv(new Place3(x, y, box.minZ() + k + 1.0, 0f), HANG_TV_W, 2));
            out.add(new Tv(new Place3(x, y, box.minZ() + k, 180f), HANG_TV_W, 2));
        }
        return out;
    }

    /**
     * The score ticker (plan 16, drawn only: no block is its own): a long thin dark strip hung under the beams over the
     * Sports Board's counter, its face to the room (west), from under one beam to under the next.
     *
     * @param at     the middle of its face, its bottom edge's height, the way it faces
     * @param length how long it is (blocks, along z)
     * @param height how tall
     */
    public record Ticker(Place3 at, double length, double height) {
    }

    /** The score ticker's face in {@code box} (plan 16), or {@code null} in a wing kept at its old size. */
    public static Ticker parlorTicker(Box box) {
        if (!grown(box)) {
            return null;
        }
        if (high(box)) { // plan 17: along the video wall's frame's foot, just off the media wall's face
            double z0 = SecretParlor.VIDEO_Z0;
            double z1 = SecretParlor.VIDEO_Z0 + SecretParlor.VIDEO_W;
            return new Ticker(new Place3(box.minX() + SecretParlor.MEDIA_X - SecretParlor.TICKER_OFF, box.minY() + SecretParlor.VIDEO_Y0 - 1
                    + (1 - SecretParlor.TICKER_H) / 2, box.minZ() + (z0 + z1) / 2, 90f), z1 - z0, SecretParlor.TICKER_H);
        }
        double z0 = HANG_TV_Z[0] + 0.5;
        double z1 = HANG_TV_Z[1] + 0.5;
        return new Ticker(new Place3(box.minX() + ARCADE_X0 + BOOK_COUNTER_X + TICKER_IN, box.minY() + UP_TOP
                - TICKER_H, box.minZ() + (z0 + z1) / 2, 90f), z1 - z0, TICKER_H);
    }

    /** The ticker's height, and how far into the counter's column its face is (from the column's west side). */
    static final double TICKER_H = 0.45;
    static final double TICKER_IN = 0.45;

    // ---- plan 17 (0.61.0): the high Parlor, and the secret room in the attic over it --------------------------------

    /**
     * The attic (plan 17): the secret trophy room moved up over the high Parlor's back half, the same room as plan 15's
     * (the ledges, the big cup's pedestal, the runner, the planters by the door), 14 wide inside and 18 deep, its
     * north wall at {@value #ATTIC_Z0}; its floor is the Parlor's ceiling there. Nothing leads to it: the tiny dark door
     * at the back of the Mini World's cave ({@link #secretDoor}) takes its visitor up, and back down to the cave.
     */
    static final int ATTIC_X0 = 8;
    static final int ATTIC_Z0 = MAIN_Z;
    static final int ATTIC_FLOOR = SecretParlor.ROOF;
    static final int ATTIC_TOP = ATTIC_FLOOR + (UP_TOP - UP_FLOOR);
    static final int ATTIC_ROOF = ATTIC_TOP + 1;
    /** How much higher the attic's ledges are than the old secret room's. */
    static final int ATTIC_UP = ATTIC_FLOOR - UP_FLOOR;

    /** The high Parlor's or the attic's x offset of Mob Races' table in {@code box}. */
    static int trackX0(Box box) {
        return high(box) ? SecretParlor.TRACK_X0 : TRACK_X0;
    }

    /**
     * The trophy hall's podium (each plinth's west block, from the room's west wall: 1st, 2nd, 3rd, as {@link
     * #ROOM_PODIUM_X} in the Trophy Room), its row, and the record pedestals' rows (each the cup's; its head the row
     * after).
     *
     * <p>Plan 18: the podium's row is the one midway between two of the room's beams ({@link #GROWN_UP_BEAM_Z}: rows
     * 44 and 52, so four rows from each, and from the lanterns hung under them), at the head of the ledges' half; it was
     * row 45, with the beam of row 44 at the winner's face. And the steps are lower ({@link #HALL_PODIUM_TOP}).
     *
     * <p>Plan 21: it stands against the north wall and looks south, so 2nd and 3rd changed sides with it: 2nd is
     * still at the champion's right hand. Plans 17 to 19: {@link #OLD_HALL_PODIUM_X}, plans 18 and 19 in {@link
     * #MID_HALL_PODIUM_Z}, across the hall's middle.
     */
    static final int[] HALL_PODIUM_X = {7, 4, 10};
    static final int HALL_PODIUM_Z = MAIN_Z + 2;
    static final int[] OLD_HALL_PODIUM_X = {ROOM_PODIUM_X[0] - TROPHY_X0, ROOM_PODIUM_X[1] - TROPHY_X0,
            ROOM_PODIUM_X[2] - TROPHY_X0};
    static final int MID_HALL_PODIUM_Z = MAIN_Z + 16;
    /** Plan 17's row, where its podium was {@link #ROOM_PODIUM_HEIGHT} high (a saved room may still have it). */
    static final int OLD_HALL_PODIUM_Z = MAIN_Z + 13;
    /**
     * Plan 18: how high each of the trophy hall's steps is over its floor (1st, 2nd, 3rd): two blocks (planks under
     * gold), one (iron) and a half (a copper slab). The hall has {@value #HALL_AIR} blocks of air under its glass roof,
     * which is the top of the box in a room of either height, so a step can be no higher than two with a standing
     * player ({@value #HEAD_ROOM} blocks) and {@value #HEAD_SPARE} to spare over it; the Trophy Room downstairs (a wing kept at
     * its old size) is seven high and keeps {@link #ROOM_PODIUM_HEIGHT}.
     */
    static final double[] HALL_PODIUM_TOP = {2.0, 1.0, 0.5};
    /** The trophy hall's air, floor to glass (blocks); the blocks a standing player takes; the room wanted over them. */
    static final int HALL_AIR = UP_TOP - UP_FLOOR;
    static final int HEAD_ROOM = 2;
    static final int HEAD_SPARE = 1;
    /** The third step: a waxed cut-copper slab (half a block; waxed, so it stays copper). */
    static final String COPPER_STEP = "minecraft:waxed_cut_copper_slab[type=bottom,waterlogged=false]";
    /** Plans 17 and 18: the record pairs' rows, with nothing between them (plan 19: {@link TrophyHall#RECORD_Z_19}). */
    static final int[] OLD_HALL_RECORD_Z = {MAIN_Z + 3, MAIN_Z + 5, MAIN_Z + 7, MAIN_Z + 9};

    /**
     * Which trophy hall stands in a grown box: the one of now (plan 21's), or, in a room the owner saved or is editing
     * (it keeps its own blocks through an update), plan 19's (its podium across the middle), plan 18's or plan 17's. The
     * winners, the cups, the heads, the door and the visitor's own trophies go where that hall has its places, never where
     * the new plan's would be.
     */
    enum Hall {
        PLAN_17, PLAN_18, PLAN_19, NOW;

        /**
         * The hall of a grown {@code box}, going by the blocks that are there ({@code at}: the block at {x, y, z}, or
         * {@code null} for air): the one of now has 1st's gold step at the north wall, where every one before had its
         * way in; plan 19's has the big cup's four pillars (plan 18's had one) and 1st's step in the hall's middle. The
         * podium of now is looked for first: the owner may put anything on the free floor (a Christmas tree under the
         * dome), and that must never be taken for an old podium.
         */
        static Hall of(Box box, java.util.function.Function<int[], String> at) {
            if (!grown(box)) {
                return NOW;
            }
            if (firstStep(box, at, HALL_PODIUM_Z)) {
                return NOW;
            }
            if (oldPodium(box, at)) {
                return PLAN_17;
            }
            int[] h = hallAt(box);
            for (int[] c : new int[][]{{7, 0}, {8, 0}, {7, 1}, {8, 1}}) {
                String there = at.apply(new int[]{box.minX() + h[0] + c[0], box.minY() + h[1] + 1,
                        box.minZ() + TrophyHall.CUP_Z + c[1]});
                if (WalkGrid.free(there) || WalkGrid.carpet(there)) {
                    return PLAN_18;
                }
            }
            return firstStep(box, at, MID_HALL_PODIUM_Z) ? PLAN_19 : NOW;
        }

        /** Whether something solid is where both blocks of 1st's step would be, in row {@code z}. */
        private static boolean firstStep(Box box, java.util.function.Function<int[], String> at, int z) {
            int[] h = hallAt(box);
            for (int u = 7; u <= 8; u++) {
                if (WalkGrid.free(at.apply(new int[]{box.minX() + h[0] + u, box.minY() + h[1] + 2, box.minZ() + z}))) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * Whether the trophy hall of a grown {@code box} still has plan 17's podium, going by the blocks that are there
     * ({@code at}: the block at {x, y, z}, or {@code null} for air): something solid where its 1st step's top was and
     * nothing where plan 18's is. A room the owner saved or is editing keeps its own blocks through an update, so the
     * winners, the cups and the heads must go where its podium stands, not where the new plan's would.
     */
    static boolean oldPodium(Box box, java.util.function.Function<int[], String> at) {
        if (!grown(box)) {
            return false;
        }
        int[] h = hallAt(box);
        int x = box.minX() + h[0] + OLD_HALL_PODIUM_X[0];
        int floor = box.minY() + h[1];
        return !WalkGrid.free(at.apply(new int[]{x, floor + ROOM_PODIUM_HEIGHT[0], box.minZ() + OLD_HALL_PODIUM_Z}))
                && WalkGrid.free(at.apply(new int[]{x, floor + (int) Math.ceil(HALL_PODIUM_TOP[0]),
                        box.minZ() + MID_HALL_PODIUM_Z}));
    }

    /** Step {@code n}'s (0: 1st) west block in a trophy hall, from the hall's west wall. */
    static int podiumX(int n, Hall hall) {
        return (hall == Hall.NOW ? HALL_PODIUM_X : OLD_HALL_PODIUM_X)[n];
    }

    /** The podium's row in a trophy hall. */
    static int podiumRow(Hall hall) {
        return switch (hall) {
            case PLAN_17 -> OLD_HALL_PODIUM_Z;
            case PLAN_18, PLAN_19 -> MID_HALL_PODIUM_Z;
            case NOW -> HALL_PODIUM_Z;
        };
    }

    /** The way a trophy hall's winners look: south into the hall; before, north to its door. */
    static float podiumYaw(Hall hall) {
        return hall == Hall.NOW ? 0f : 180f;
    }

    /** How high the trophy hall's step {@code n} (0: 1st) is over its floor, in plan 18's podium or plan 17's. */
    private static double hallStep(int n, boolean old) {
        return old ? ROOM_PODIUM_HEIGHT[n] : HALL_PODIUM_TOP[n];
    }

    /** The trophy hall's west wall (x offset) and floor (y offset) in a grown {@code box}: the attic's, or the secret room's. */
    static int[] hallAt(Box box) {
        return high(box) ? new int[]{ATTIC_X0, ATTIC_FLOOR} : new int[]{TROPHY_X0, UP_FLOOR};
    }

    /**
     * The attic (plan 17): the secret trophy room over the high Parlor's back half: its floor (lights in it, which are
     * the Parlor's ceiling lights there), and on it the trophy hall ({@link TrophyHall}, plan 19), under its dome in a box
     * with the rows for it.
     */
    private static void attic(Builder b) {
        for (int i = 0; i <= 15; i++) {
            for (int k = ATTIC_Z0; k <= b.z1 + 1; k++) {
                boolean edge = i == 0 || i == 15 || k == ATTIC_Z0 || k == b.z1 + 1;
                boolean light = !edge && i % 3 == 2 && Math.floorMod(k - ATTIC_Z0, 3) == 2;
                b.set(ATTIC_X0 + i, ATTIC_FLOOR, k, light ? LIGHT : PLANKS);
            }
        }
        TrophyHall.build(b);
    }

    /**
     * A card table one block high (felt on the floor: no jumping), its north-west felt block at {@code t}, the cards in
     * its middle, a chair either side of its first and last rows (0.44.2-0.49.0: one block of felt and two chairs).
     */
    static void cardTable(Builder b, int[] t) {
        int east = t[0] + PARLOR_TABLE_W;
        int south = t[1] + PARLOR_TABLE_D - 1;
        for (int k = t[1]; k <= south; k++) {
            for (int i = t[0]; i < east; i++) {
                b.set(i, upFloor(b.box) + 1, k, FELT_BLOCK);
            }
            if (k == t[1] || k == south) {
                b.seat(t[0] - 1, upFloor(b.box) + 1, k, chair("west"), "GREEN");
                b.seat(east, upFloor(b.box) + 1, k, chair("east"), "GREEN");
            }
        }
    }

    /**
     * Plan 13, the Parlor's lounge: a black velvet rug, two armchairs facing east across the room to the sportsbook's
     * board, a side table (a dark-oak post with a white top), and floor lamps. Plan 15 moved it from the south-west to
     * the middle of the south end, across from the board, with one side table between its armchairs.
     */
    private static void lounge(Builder b) {
        int floor = UP_FLOOR + 1;
        for (int i = LOUNGE_X0; i <= LOUNGE_X1; i++) {
            for (int k = LOUNGE_Z0; k <= LOUNGE_Z1; k++) {
                b.set(ARCADE_X0 + i, floor, k, LOUNGE_RUG);
            }
        }
        for (int k : LOUNGE_CHAIR_Z) {
            armchair(b, ARCADE_X0 + LOUNGE_CHAIR_X, floor, k, "west", "RED");
        }
        for (int[] t : LOUNGE_TABLES) {
            b.set(ARCADE_X0 + t[0], floor, t[1], FENCE);
            b.set(ARCADE_X0 + t[0], floor + 1, t[1], SIDE_TABLE_TOP);
        }
        for (int[] l : LOUNGE_LAMPS) {
            b.set(ARCADE_X0 + l[0], floor, l[1], FENCE);
            b.set(ARCADE_X0 + l[0], floor + 1, l[1], STANDING);
        }
    }

    /**
     * Plan 13, the sportsbook's place ({@value #SPORTSBOOK_GAME}): its big board is a display on the Parlor's east
     * wall ({@link #parlorBoards}, drawn by {@code SideRooms} only while that game is there and open), {@value
     * #BOARD_W} wide over z {@value #BOARD_Z0} to 57; in front of it a counter one block high and three stools facing
     * it, an aisle between the counter and the wall.
     */
    private static void sportsbook(Builder b) {
        int floor = UP_FLOOR + 1;
        for (int k = BOOK_COUNTER_Z0; k <= BOOK_COUNTER_Z1; k++) {
            b.set(ARCADE_X0 + BOOK_COUNTER_X, floor, k, CABINET);
        }
        for (int k : BOOK_STOOL_Z) {
            b.seat(ARCADE_X0 + BOOK_COUNTER_X - 1, floor, k, STOOL, "RED", -90f);
        }
    }

    /**
     * The lounge's rug, its armchairs (x; rows), side table and floor lamps (x, z). Plan 13: x 2-6, z 50-57 in the
     * south-west; plan 15: x 5-9, z 52-58, across from the Sports Board.
     */
    static final int LOUNGE_X0 = 5;
    static final int LOUNGE_X1 = 9;
    static final int LOUNGE_Z0 = MAIN_Z + 20;
    static final int LOUNGE_Z1 = MAIN_Z + 26;
    static final String LOUNGE_RUG = "minecraft:black_carpet";
    static final int LOUNGE_CHAIR_X = 7;
    static final int[] LOUNGE_CHAIR_Z = {MAIN_Z + 21, MAIN_Z + 25};
    static final int[][] LOUNGE_TABLES = {{7, MAIN_Z + 23}};
    static final int[][] LOUNGE_LAMPS = {{5, MAIN_Z + 21}, {5, MAIN_Z + 25}};
    static final String SIDE_TABLE_TOP = "minecraft:white_carpet";
    /**
     * Plan 13, the sportsbook: its game, its board's place (x, z, yaw: the board's middle at the wall's foot). Plan 15
     * moved it one row south (z 54 to 55), so Video Poker at the end of the east wall's row has room before it.
     */
    public static final String SPORTSBOOK_GAME = "sportsbook";
    static final int[] SPORTSBOOK = {14, MAIN_Z + 23, 90};
    /** The board's first row (z) and its size (blocks): it hangs on the wall over the counter. */
    static final int BOARD_Z0 = MAIN_Z + 20;
    public static final int BOARD_W = 7;
    public static final int BOARD_H = 3;
    /** The counter in front of the board (x; from row to row) and its stools' rows (one column further in). */
    static final int BOOK_COUNTER_X = 13;
    static final int BOOK_COUNTER_Z0 = MAIN_Z + 21;
    static final int BOOK_COUNTER_Z1 = MAIN_Z + 25;
    static final int[] BOOK_STOOL_Z = {MAIN_Z + 21, MAIN_Z + 23, MAIN_Z + 25};

    /**
     * Mob Races' table (plan 10; the owner: "I hope you make a mini track and you literally see the tiny mobs running
     * on the track!", "make the track as small as you can", "it would be fun to be able to walk around it"): in the
     * open middle of the Game Parlor, {@value RaceTrack#LENGTH} blocks long (x {@value #TRACK_X0} to 11) and
     * {@value RaceTrack#DEPTH} deep (z 36 to 38), one block high, centred on the room's middle line. A clear row of
     * felt lies between it and the arrival row to its north, two between it and the card tables to its south, and two
     * columns between each end and the machines' mats on the side walls: it can be walked all the way round.
     *
     * <p>Its blocks are a plain dark-wood table and nothing else that is seen; the racetrack on it is drawn
     * ({@link RaceTable}), as the racers are. The block over the table is where they run: it is air to them and to
     * the eye, an invisible light block ({@link #TRACK_LIGHT}) so that the track and the racers are lit as brightly as
     * anything in the room, all over. An invisible barrier lies over that: nobody can step or jump onto the track, and
     * nothing is in the way of seeing it or of walking round it. Two lanterns already hang from the beam over its
     * north corners; two more hang over its south ones.
     */
    static void raceTable(Builder b) {
        int x0 = b.high ? SecretParlor.TRACK_X0 : TRACK_X0; // plan 17: the same table, moved as one piece
        for (int i = x0; i < x0 + RaceTrack.LENGTH; i++) {
            for (int k = TRACK_Z0; k < TRACK_Z0 + RaceTrack.DEPTH; k++) {
                b.set(ARCADE_X0 + i, upFloor(b.box) + 1, k, TRACK_TABLE); // in place of the felt there
                b.set(ARCADE_X0 + i, upFloor(b.box) + 2, k, TRACK_LIGHT);
                b.set(ARCADE_X0 + i, upFloor(b.box) + 3, k, BARRIER);
            }
        }
        if (b.high) {
            return; // its lanterns hang from the high ceiling ({@link SecretParlor#PENDANTS})
        }
        for (int i : new int[]{TRACK_X0, TRACK_X0 + RaceTrack.LENGTH - 1}) {
            b.set(ARCADE_X0 + i, UP_TOP - 1, TRACK_Z0 + RaceTrack.DEPTH - 1, HANGING);
        }
    }

    /**
     * Mob Races' table: its north-west corner (x, z offsets), the block it is made of, the invisible light the racers
     * run in and the barrier over it.
     */
    static final int TRACK_X0 = 4;
    static final int TRACK_Z0 = MAIN_Z + 4;
    public static final String TRACK_TABLE = "minecraft:stripped_dark_oak_wood";
    public static final String TRACK_LIGHT = "minecraft:light[level=15,waterlogged=false]";
    public static final String BARRIER = "minecraft:barrier";

    /**
     * Where Mob Races' table stands in {@code box}: its north-west corner at the height of its top, running east
     * along its length and south across it (as if someone stood on that corner block facing east).
     */
    static RaceTable.Frame raceTable(Box box) {
        return new RaceTable.Frame(box.minX() + ARCADE_X0 + trackX0(box), box.minY() + upFloor(box) + 2,
                box.minZ() + TRACK_Z0, 1, 0, 0, 1);
    }

    /**
     * The middle of the low table for the little football field in {@code box}, at the height of its top (x, y, z), or null where the
     * Parlor is not the high one of a tall box.
     */
    static double[] fieldTable(Box box) {
        return !high(box) ? null : new double[]{box.minX() + SecretParlor.FIELD_X0 + SecretParlor.FIELD_LONG / 2.0, box.minY() + SecretParlor.FLOOR + 1.5,
                box.minZ() + SecretParlor.FIELD_Z0 + SecretParlor.FIELD_DEEP / 2.0};
    }

    /**
     * Where the secret room's visitor arrives, and the door back out. In the trophy hall of now (plan 21): out of the
     * east wall under the middle of the dome, looking across to the west one; before, and in a wing at its old size, at
     * the north end, facing in.
     */
    public static ClubhouseSite.Spot secretArrival(Box box) {
        return secretArrival(box, Hall.NOW);
    }

    static ClubhouseSite.Spot secretArrival(Box box, Hall hall) {
        Place3 at = grown(box) && hall == Hall.NOW ? doorway(box, 2.5) : secretMiddle(box, hall, 1, SIDE_Z0 + 2.5, 0f);
        return new ClubhouseSite.Spot(at.x(), at.y(), at.z(), at.yaw());
    }

    public static Place3 secretExit(Box box) {
        return secretExit(box, Hall.NOW);
    }

    static Place3 secretExit(Box box, Hall hall) {
        return grown(box) && hall == Hall.NOW ? doorway(box, 1.15) : secretMiddle(box, hall, 1, SIDE_Z0 + 1.15, 0f);
    }

    /** Before the trophy hall's door in the middle of its east wall, {@code out} from the wall's far side, facing in. */
    private static Place3 doorway(Box box, double out) {
        int[] h = hallAt(box);
        return new Place3(box.minX() + h[0] + TrophyHall.LAST + 1 - out, box.minY() + h[1] + 1,
                box.minZ() + TrophyHall.DOOR_Z + 0.5, 90f);
    }

    /** The secret room's centre pedestal top (the visitor's big gold cup stands there). */
    public static Place3 secretCentre(Box box) {
        return secretCentre(box, Hall.NOW);
    }

    static Place3 secretCentre(Box box, Hall hall) {
        return secretMiddle(box, hall, 2, newer(box, hall) ? // on the corner of its plinth's four pillars
                TrophyHall.CUP_Z + 1.0 : secretCz(box) + 0.5, 180f);
    }

    /** Whether the hall is plan 19's or the one of now: made over, everything on the room's true middle line. */
    private static boolean newer(Box box, Hall hall) {
        return grown(box) && hall.compareTo(Hall.PLAN_19) >= 0;
    }

    /** Whether a column ({@code x}, {@code z} from the tall box's corner) is the attic's, its walls too. */
    static boolean overAttic(int x, int z) {
        return x >= ATTIC_X0 && x <= ATTIC_X0 + TrophyHall.LAST && z >= ATTIC_Z0;
    }

    /**
     * A place on the secret room's middle line, {@code up} over its floor's layer. Plan 19: the room's true middle (the
     * runner, the podium and the big cup on one line); before, and in a wing at its old size, half a block west of it.
     */
    private static Place3 secretMiddle(Box box, Hall hall, int up, double z, float yaw) {
        int[] h = hallAt(box);
        double x = h[0] + (newer(box, hall) ? 8.0 : SECRET_CX - TROPHY_X0 + 0.5);
        return new Place3(box.minX() + x, box.minY() + h[1] + up, box.minZ() + z, yaw);
    }

    /**
     * The secret room's trophy places, on its ledges (each a ledge top's middle, facing into the room): the lower row
     * round the three walls first, then the upper row (plan 19's hall: {@link TrophyHall#shelf}).
     */
    public static List<Place3> secretShelf(Box box) {
        return secretShelf(box, Hall.NOW);
    }

    static List<Place3> secretShelf(Box box, Hall hall) {
        List<Place3> out = new ArrayList<>();
        int x0 = high(box) ? ATTIC_X0 : TROPHY_X0; // plan 17: the same ledges, up in the attic
        int up = high(box) ? ATTIC_UP : 0;
        if (newer(box, hall)) {
            return TrophyHall.shelf(box, hall); // plan 19: from the middle of the back wall outward
        }
        for (int y : LEDGE_Y) {
            double top = box.minY() + y + up + 1;
            for (int k = grown(box) ? SECRET_LEDGE_Z0 + 1 : SIDE_Z0 + 3; k <= z1(box) - 1; k += 2) {
                out.add(new Place3(box.minX() + x0 + 1.5, top, box.minZ() + k + 0.5, -90f));
            }
            for (int i = x0 + 3; i <= x0 + 12; i += 2) {
                out.add(new Place3(box.minX() + i + 0.5, top, box.minZ() + z1(box) + 0.5, 180f));
            }
            for (int k = z1(box) - 1; k >= (grown(box) ? SECRET_LEDGE_Z0 + 1 : SIDE_Z0 + 3); k -= 2) {
                out.add(new Place3(box.minX() + x0 + 14.5, top, box.minZ() + k + 0.5, 90f));
            }
        }
        return out;
    }

    /**
     * The way into the secret room (0.45.0, the owner: "Make the dark door the secret room and the star the casino"):
     * a dark-oak door standing against the Trophy Room's back wall, east of the podium, facing into the room; and
     * where its visitor returns. (0.43.0-0.44.2: a gold star on that wall.) Plan 17, a grown wing: a half-size door at
     * the back of the Mini World's cave, and its visitor returns to the cave; up the stairs it leads to the secret room
     * (the attic over the high Parlor in a tall box, {@link #secretArrival}).
     */
    public static Place3 secretDoor(Box box) {
        if (grown(box)) { // plan 17: a tiny door at the back of the Mini World's cave, facing out of it (east)
            return new Place3(box.minX() + CAVE_X0, box.minY() + 1, box.minZ() + CAVE_Z, -90f);
        }
        return new Place3(box.minX() + TROPHY_X0 + 13, box.minY() + 1, box.minZ() + z1(box), 180f);
    }

    public static ClubhouseSite.Spot secretReturn(Box box) {
        if (grown(box)) { // plan 17: back in the cave, a step out from its tiny door, facing out
            return new ClubhouseSite.Spot(box.minX() + CAVE_X0 + 1.5, box.minY() + 1, box.minZ() + CAVE_Z + 0.5, -90f);
        }
        return new ClubhouseSite.Spot(box.minX() + TROPHY_X0 + 13.5, box.minY() + 1, box.minZ() + z1(box) - 1.5, 0f);
    }

    /** Plan 17: whether the secret room's door in {@code box} is the Mini World's tiny one. */
    public static boolean tinySecretDoor(Box box) {
        return grown(box);
    }

    /** Plan 17: the shrink-bottle stand's shelf block in {@code box}: {x, y, z}. */
    public static int[] stand(Box box) {
        return new int[]{box.minX() + standAt(box)[0], box.minY() + 1, box.minZ() + standAt(box)[1]};
    }

    /** Plan 17: the mouse hole's air in {@code box} (the half block under its slab, and the column it is in). */
    public static Box mouseHole(Box box) {
        return new Box(box.minX() + MOUSE_HOLE[0], box.minY() + MOUSE_UP + 1, box.minZ() + MOUSE_HOLE[1],
                box.minX() + MOUSE_HOLE[0], box.minY() + MOUSE_UP + 1, box.minZ() + MOUSE_HOLE[1]);
    }

    /** Plan 17: the Mouse House's room in {@code box} (its air, over its floor), the hole and the window not in it. */
    public static Box mouseRoom(Box box) {
        return new Box(box.minX() + MOUSE_X0 + 1, box.minY() + MOUSE_UP + 1, box.minZ() + MOUSE_Z0 + 1,
                box.minX() + MOUSE_X1 - 1, box.minY() + MOUSE_UP + 2, box.minZ() + MOUSE_Z1 - 1);
    }

    /** Plan 17: where the Mouse House's treat is in {@code box} (its block's middle on the room's floor). */
    public static Place3 mouseTreat(Box box) {
        return new Place3(box.minX() + MOUSE_TREAT[0] + 0.5, box.minY() + MOUSE_UP + 1, box.minZ() + MOUSE_TREAT[1] + 0.5,
                0f);
    }

    /** Plan 17: where someone at the mouse hole goes when they must be put out first: the lane, in front of its steps. */
    public static ClubhouseSite.Spot mouseOut(Box box) {
        return new ClubhouseSite.Spot(box.minX() + MOUSE_STEP_X - 0.5, box.minY() + 1, box.minZ() + LANE_Z1 + 0.5,
                0f);
    }

    /**
     * The Game Parlor's way in (0.52.1; the owner, after their four-year-old walked straight up to the lever and into the
     * Parlor: "lets make it much harder to find the secret parlor"): one book in the reading nook's wall of books, the
     * top row, second from its south end. Nothing marks it, and only a crouched tap opens it (a plain tap does
     * nothing), the way a secret passage opens when you know which book to pull. The place is the book block itself.
     * (0.50.0-0.52.0: a small lever beside the books; 0.45.0-0.49.0: a glowing gold star.) Plan 20, a tall box: a book of
     * the library upstairs, in the last bookcase before the north windows, far from anything a child taps; any other box
     * {@link #PARLOR_BOOK}.
     */
    public static Place3 parlorStar(Box box) {
        int[] book = high(box) ? GrandHall.BOOK : PARLOR_BOOK;
        return new Place3(box.minX() + book[0] + 0.5, box.minY() + book[1], box.minZ() + book[2] + 0.5, high(box) ? -90f : 0f);
    }

    /**
     * The way in of a Clubhouse that isn't tall (x, y, z offsets): since plan 20 one plank of the hall's bare north wall,
     * at a grown-up's height, between the bar and the podium. (It was a book of the nook, two blocks from the jukebox and
     * beside a hiding place.) No block changed for it: it is a plank like its neighbours, more than four and a half blocks
     * from anything a child taps, sits on or hides at.
     */
    static final int[] PARLOR_BOOK = {9, 3, 0};

    /** The reading nook's wall of books runs along the west wall from z 13 to here. */
    static final int NOOK_Z1 = 19;

    public static ClubhouseSite.Spot parlorReturn(Box box) {
        if (high(box)) { // before its bookcase
            return new ClubhouseSite.Spot(box.minX() + 3.5, box.minY() + GrandHall.DECK + 1,
                    box.minZ() + GrandHall.BOOK[2] + 0.5, -90f);
        }
        return new ClubhouseSite.Spot(box.minX() + PARLOR_BOOK[0] + 0.5, box.minY() + 1, box.minZ() + 2.5, 0f); // before it
    }

    public static ClubhouseSite.Spot parlorArrival(Box box) {
        return new ClubhouseSite.Spot(box.minX() + ARCADE_X0 + parlorMidX(box), box.minY() + upFloor(box) + 1, box.minZ() + SIDE_Z0 + 2.5,
                0f);
    }

    public static Place3 parlorExit(Box box) {
        return new Place3(box.minX() + ARCADE_X0 + parlorMidX(box), box.minY() + upFloor(box) + 1, box.minZ() + SIDE_Z0 + 1.15, 0f);
    }

    /** The Parlor's door's and arrival's x (a block's middle): plan 17's on the room's middle line. */
    private static double parlorMidX(Box box) {
        return high(box) ? 15.5 : 7.5;
    }

    /** The Scratch Ticket's booth (0.46.1): what a Parlor machine is called when it is the ticket's, not a game's. */
    public static final String TICKET = "ticket";
    /**
     * The booth's place (x, z, yaw): the middle of the Parlor's back wall, facing the room. No block is its own. Its z
     * is the grown wing's back row: the place is always the box's back row ({@link #z1}), as the slot machines' are.
     */
    static final int[] PARLOR_TICKET = {7, SIDE_Z1, 180};

    /** Where the Scratch Ticket's booth stands in the Game Parlor (0.46.1): a display on the floor, like a machine. */
    public static Place3 parlorTicket(Box box) {
        return new Place3(box.minX() + PARLOR_TICKET[0] + 0.5, box.minY() + upFloor(box) + 1,
                box.minZ() + z1(box) + 0.5, PARLOR_TICKET[2]);
    }

    /**
     * The slot machines along the Parlor's back row (x, z, yaw): Nether Slots, Farm Slots and The Motherlode, then
     * Deep Mine (x 11) and Mob Slots (x 13), standing against the back wall and facing the room, the Scratch Ticket's
     * booth (x 7) between them. Like the booth, each is a display with NO block of its own, so adding them changes no
     * block and {@link #ALGO} stays as it is. New machines go at the END of this list: a machine's place in it is how
     * its display is kept.
     */
    static final int[][] PARLOR_ROW = {{3, SIDE_Z1, 180}, {5, SIDE_Z1, 180}, {9, SIDE_Z1, 180},
            {11, SIDE_Z1, 180}, {13, SIDE_Z1, 180}};
    /** The games those stand for, in order. Each is drawn only while its game is there and open. */
    public static final List<String> PARLOR_ROW_GAMES = List.of("nether_slots", "farm_slots", "motherlode",
            "deep_mine", "mob_slots");

    /** Where the back row's slot machines stand in the Game Parlor: {@link #PARLOR_ROW_GAMES}' places. */
    public static List<Place3> parlorRow(Box box) {
        List<Place3> out = new ArrayList<>();
        for (int[] m : PARLOR_ROW) {
            out.add(new Place3(box.minX() + ARCADE_X0 + m[0] + 0.5, box.minY() + upFloor(box) + 1,
                    box.minZ() + z1(box) + 0.5, m[2]));
        }
        return out;
    }

    /** Where a card table's cards lie: the middle of its felt. */
    private static Place3 tableTop(Box box, int[] t) {
        return new Place3(box.minX() + t[0] + PARLOR_TABLE_W / 2.0, box.minY() + upFloor(box) + 2,
                box.minZ() + t[1] + PARLOR_TABLE_D / 2.0, 0f);
    }

    /**
     * The Game Parlor's machines: {@link #PARLOR_GAMES}' places, the walls' four then the two tables' tops; in a grown
     * wing (plan 14) then the three more on the walls and Texas Hold'em's table top. Plan 15: the same machines, in the
     * same order, at the grown Parlor's new places ({@link #GROWN_PARLOR_WALL}, {@link #GROWN_PARLOR_TABLE}).
     */
    public static List<Place3> parlorMachines(Box box) {
        List<Place3> out = new ArrayList<>();
        boolean high = high(box); // plan 17: the same machines, in the same order, at the high Parlor's places
        for (int[] m : high ? SecretParlor.WALL : grown(box) ? GROWN_PARLOR_WALL : PARLOR_WALL) {
            out.add(new Place3(box.minX() + m[0] + 0.5, box.minY() + upFloor(box) + 1, box.minZ() + m[1] + 0.5, m[2]));
        }
        for (int[] t : high ? SecretParlor.TABLE : grown(box) ? GROWN_PARLOR_TABLE : PARLOR_TABLE) { // cards: the middle
            out.add(tableTop(box, t));
        }
        if (grown(box)) { // plan 14
            for (int[] m : high ? SecretParlor.WALL_MORE : PARLOR_WALL_MORE) {
                out.add(new Place3(box.minX() + m[0] + 0.5, box.minY() + upFloor(box) + 1, box.minZ() + m[1] + 0.5, m[2]));
            }
            out.add(tableTop(box, high ? SecretParlor.HOLDEM_TABLE : HOLDEM_TABLE));
        }
        return out;
    }

    /**
     * A big board on a Parlor wall that a game is played at (plan 13): its game, its place (the middle of the board's
     * foot, on the floor against the wall, facing the room, as a machine's place is), and its size in blocks (along the
     * wall, and up). {@code SideRooms} draws it from this alone: the game's model if there is one, a plain dark board
     * if not, and a tap on it opens {@code machine:<game>}.
     *
     * @param named whether the game's name hangs over it (plan 20's has the ticker there, and says what it is itself)
     */
    public record Board(String game, Place3 at, int width, int height, boolean named) {

        public Board(String game, Place3 at, int width, int height) {
            this(game, at, width, height, true);
        }
    }

    /** The games with a board on a Parlor wall, in order (new ones at the END, as the back row's). */
    public static final List<String> PARLOR_BOARD_GAMES = List.of(SPORTSBOOK_GAME);

    /**
     * The Parlor's wall boards in {@code box} (plan 13): the sportsbook's on the east wall. None in a wing kept at its
     * old size (there is no room for one there).
     */
    public static List<Board> parlorBoards(Box box) {
        if (!grown(box)) {
            return List.of();
        }
        if (high(box)) { // plan 17: on the media wall, under the video wall
            int[] at = SecretParlor.SPORTSBOOK;
            return List.of(new Board(SPORTSBOOK_GAME, new Place3(box.minX() + at[0] + 0.5, box.minY() + SecretParlor.FLOOR
                    + 1 - SecretParlor.BOARD_DOWN, box.minZ() + at[1] + 0.5, at[2]), BOARD_W, BOARD_H, false));
        }
        int[] at = SPORTSBOOK;
        return List.of(new Board(SPORTSBOOK_GAME, new Place3(box.minX() + ARCADE_X0 + at[0] + 0.5,
                box.minY() + upFloor(box) + 1, box.minZ() + at[1] + 0.5, at[2]), BOARD_W, BOARD_H));
    }

    /**
     * Where "Photo time!" stands on the Trophy Room's podium (0.42.0): 1st, 2nd, 3rd, each in the middle of its
     * 2 x 1 plinth (its cup and head are taken down for the photo), facing the archway.
     */
    static List<ClubhouseSite.Spot> roomPodium(Box box) {
        return roomPodium(box, Hall.NOW);
    }

    /** {@link #roomPodium(Box)} in a grown box's {@code hall}: on the podium that stands in it. */
    static List<ClubhouseSite.Spot> roomPodium(Box box, Hall hall) {
        List<ClubhouseSite.Spot> out = new ArrayList<>();
        if (grown(box)) { // plan 17: the trophy hall's podium, upstairs
            int[] h = hallAt(box);
            for (int n = 0; n < 3; n++) {
                out.add(new ClubhouseSite.Spot(box.minX() + h[0] + podiumX(n, hall) + 1.0,
                        box.minY() + h[1] + 1 + hallStep(n, hall == Hall.PLAN_17), box.minZ() + podiumRow(hall) + 0.5,
                        podiumYaw(hall)));
            }
            return out;
        }
        for (int n = 0; n < 3; n++) {
            out.add(new ClubhouseSite.Spot(box.minX() + ROOM_PODIUM_X[n] + 1.0, box.minY() + ROOM_PODIUM_HEIGHT[n] + 1,
                    box.minZ() + podiumZ(box) + 0.5, 180f));
        }
        return out;
    }

    private static boolean contains(int[] values, int v) {
        for (int x : values) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    // ---- the places the room's entities go -----------------------------------------------------------

    /** The jukebox block of the generated room in {@code box}: {x, y, z}. */
    public static int[] jukebox(Box box) {
        return new int[]{box.minX() + (high(box) ? GrandHall.JUKEBOX_X : JUKEBOX_X), box.minY() + JUKEBOX_Y,
                box.minZ() + (high(box) ? GrandHall.JUKEBOX_Z : JUKEBOX_Z)};
    }

    /** The Feast Pot's block in {@code box} (show only: the real pot is in the home world): {x, y, z}. */
    public static int[] pot(Box box) {
        return new int[]{box.minX() + (high(box) ? GrandHall.POT_X : POT_X), box.minY() + 2,
                box.minZ() + (high(box) ? GrandHall.POT_Z : POT_Z)};
    }

    /**
     * The trophy case's frame positions in {@code box} (0.38.4): {@value #TROPHY_MAX} blocks of air on the east
     * wall's inner face, over the cabinet, under the All-time records board; the frames face west.
     */
    public static List<int[]> trophyFrames(Box box) {
        List<int[]> out = new ArrayList<>();
        for (int n = 0; n < TROPHY_MAX; n++) {
            out.add(new int[]{box.minX() + TROPHY_X, box.minY() + (high(box) ? GrandHall.TROPHY_Y : TROPHY_Y),
                    box.minZ() + TROPHY_Z0 + n * TROPHY_STEP});
        }
        return out;
    }

    /**
     * The feast plates in {@code box}: {@value FeastRules#CELLS} blocks of air, one over each block of the banquet
     * tables' outer rows, the west and east table taken in turn so both fill together; each frame faces up.
     */
    public static List<int[]> feastCells(Box box) {
        if (high(box)) {
            return GrandHall.feastCells(box);
        }
        List<int[]> out = new ArrayList<>();
        for (int n = 0; n < 2 * 2 * FEAST_LEN; n++) {
            int k = n / 2;
            int x0 = n % 2 == 0 ? FEAST_WEST_X0 : FEAST_EAST_X0;
            int side = k / FEAST_LEN == 0 ? 0 : 2; // the table's west row, then its east row
            out.add(new int[]{box.minX() + x0 + side, box.minY() + FEAST_PLATE_Y,
                    box.minZ() + FEAST_Z0 + k % FEAST_LEN});
        }
        return out;
    }

    /**
     * The feast line in {@code box}: over the aisle between the banquet tables, a little above the plates, facing
     * south to the foyer.
     */
    public static WallBoards.Wall feastLine(Box box) {
        if (high(box)) {
            return GrandHall.feastLine(box);
        }
        double x = box.minX() + 16.0;                                   // the middle line
        double z = box.minZ() + FEAST_Z0 + FEAST_LEN / 2.0;             // the tables' middle
        return new WallBoards.Wall(x, box.minY() + 4.0, z, WallBoards.turn(0f), FEAST_LINE_SCALE, FEAST_LINE_WIDTH);
    }

    /** The feast line's size and wrap: two short lines, readable across the room. */
    static final float FEAST_LINE_SCALE = 1.5f;
    static final int FEAST_LINE_WIDTH = 200;

    /**
     * The Arcade Room's cabinet places in {@code box} (0.41.0), in the order the kid set fills them: each the middle of
     * its mat at the floor's top, facing into the room. Plan 13's grown wing has {@value #CABINETS} (four of them
     * spares, after the nine there were); any other box the first {@value #OLD_CABINETS}.
     */
    public static List<Place3> cabinets(Box box) {
        List<Place3> out = new ArrayList<>();
        int places = grown(box) ? CABINETS : OLD_CABINETS;
        for (int n = 0; n < places; n++) {
            int[] c = high(box) && n == CABINETS - 1 ? KidsWing.LAST_CABINET : CABINET_AT[n];
            out.add(new Place3(box.minX() + c[0] + 0.5, box.minY() + 1, box.minZ() + c[1] + 0.5, c[2]));
        }
        return out;
    }

    /**
     * The Trophy Room's pedestals in {@code box} (0.41.0): the podium's three (1st, 2nd, 3rd, facing north to the
     * archway) and then the {@value #RECORD_PEDESTALS} record pedestals (the west wall's north to south facing east,
     * then the east wall's facing west). Plan 17: in the grown wing (the Mini World runs to the Party Room's back wall)
     * they stand in the trophy hall upstairs, at the secret room's front ({@link #hallAt}: the attic's in a tall box),
     * in the same order.
     */
    public static List<Pedestal> pedestals(Box box) {
        return pedestals(box, Hall.NOW);
    }

    /** {@link #pedestals(Box)} in a grown box's {@code hall}: the podium's three and the records where it has them. */
    static List<Pedestal> pedestals(Box box, Hall hall) {
        List<Pedestal> out = new ArrayList<>();
        if (grown(box)) { // plan 17: in the trophy hall upstairs, the same eleven in the same order
            int[] h = hallAt(box);
            for (int n = 0; n < 3; n++) {
                double y = box.minY() + h[1] + 1 + hallStep(n, hall == Hall.PLAN_17);
                double z = box.minZ() + podiumRow(hall) + 0.5;
                double x = box.minX() + h[0] + podiumX(n, hall);
                float yaw = podiumYaw(hall);
                // the head at the cup's left, as they look; plan 19: the lower ones' heads on the outside
                int head = n == (hall == Hall.PLAN_19 ? 2 : hall == Hall.NOW ? 1 : -1) ? 0 : 1;
                out.add(new Pedestal(new Place3(x + 1.5 - head, y, z, yaw), new Place3(x + 0.5 + head, y, z, yaw)));
            }
            for (int[] side : new int[][]{{h[0] + 1, -90}, {h[0] + 14, 90}}) {
                if (hall == Hall.NOW) { // the first of either side is in the corner by the podium, its cup by the wall
                    double y = box.minY() + h[1] + 2; // (by the podium the lantern at its end stood before the cup)
                    double z = box.minZ() + TrophyHall.CORNER_Z + 0.5;
                    double x = box.minX() + side[0] + 0.5;
                    int in = side[1] < 0 ? 1 : -1;
                    out.add(new Pedestal(new Place3(x, y, z, 0f), new Place3(x + in, y, z, 0f),
                            new Place3(x + in * 0.5, y, z, 0f)));
                }
                for (int z : hall == Hall.NOW ? TrophyHall.RECORD_Z : hall == Hall.PLAN_19 ? TrophyHall.RECORD_Z_19
                        : OLD_HALL_RECORD_Z) {
                    double x = box.minX() + side[0] + 0.5;
                    out.add(new Pedestal(new Place3(x, box.minY() + h[1] + 2, box.minZ() + z + 0.5, side[1]),
                            new Place3(x, box.minY() + h[1] + 2, box.minZ() + z + 1.5, side[1])));
                }
            }
            return out;
        }
        for (int n = 0; n < 3; n++) {
            double y = box.minY() + ROOM_PODIUM_HEIGHT[n] + 1;
            double z = box.minZ() + podiumZ(box) + 0.5;
            out.add(new Pedestal(new Place3(box.minX() + ROOM_PODIUM_X[n] + 0.5, y, z, 180f),
                    new Place3(box.minX() + ROOM_PODIUM_X[n] + 1.5, y, z, 180f)));
        }
        for (int[] side : new int[][]{{RECORD_WEST_X, -90}, {RECORD_EAST_X, 90}}) {
            for (int z : RECORD_Z) {
                double x = box.minX() + side[0] + 0.5;
                out.add(new Pedestal(new Place3(x, box.minY() + 2, box.minZ() + z + 0.5, side[1]),
                        new Place3(x, box.minY() + 2, box.minZ() + z + 1.5, side[1])));
            }
        }
        return out;
    }

    /**
     * Where the sign over an archway hangs in {@code box} (0.41.0): the model's middle, a little out from the Foyer's
     * south wall over the archway, facing north into the Foyer.
     */
    public static Place3 door(Box box, boolean arcade) {
        if (high(box)) {
            return GrandHall.sign(box, arcade);
        }
        int x0 = archX0(box, arcade);
        return new Place3(box.minX() + x0 + ARCH_W / 2.0, box.minY() + DOOR_Y, box.minZ() + MAIN_Z - 1 - DOOR_OUT,
                180f);
    }

    /** How much larger than its own size an archway's sign is drawn in {@code box} (plan 20: seen from across the hall). */
    public static float doorScale(Box box) {
        return high(box) ? 1.7f : 1f;
    }

    /** The door sign's middle: this high over the floor's layer, and this far out from the wall's face. */
    static final double DOOR_Y = 5.25;
    static final double DOOR_OUT = 0.75;

    /**
     * A piece of decoration that isn't a block (0.42.0): an item or a block drawn by a display, nothing to take or
     * break (ClubDecor draws them).
     *
     * @param key   a stable name ("bar.bottle.3")
     * @param what  the item's or block's material name ({@code GLASS_BOTTLE}, {@code RED_WOOL}), or (0.61.0) a ball
     *              of HCM's pack, {@code hcm:ball_<colour>} ({@link com.dierks.homecraft.pack.BallArt}): its model for a
     *              player with the pack, a firework star of its colour for anyone else
     * @param block a block display (its corner at x, y, z) rather than an item display (its middle at x, y, z)
     * @param look  for an item: {@code face} (turns to whoever looks), {@code flat} (lying on the table), {@code
     *              wall} (flat against the wall, facing {@code yaw}), {@code lean} (leaning, facing {@code yaw}), {@code
     *              ball} (plan 13: turned wholly to whoever looks, from above too)
     */
    public record Prop(String key, String what, boolean block, double x, double y, double z, float yaw, float sx,
                       float sy, float sz, String look) {

        static Prop item(String key, String what, double x, double y, double z, float yaw, float size, String look) {
            return new Prop(key, what, false, x, y, z, yaw, size, size, size, look);
        }
    }

    /**
     * The room's decoration (0.42.0) in {@code box} with {@code rooms}: the Feast Pot on the west 3 x 3 table's cloth
     * with bread and a pie beside it; bottles on the back bar and glasses on the counter; a big record over the
     * jukebox's alcove and a record on each shelf beside it; the putting green's flag, ball and putter; and, with the
     * Arcade Room, prizes in its counter's glass cases and its claw machines.
     */
    public static List<Prop> decor(Box box, Rooms rooms) {
        List<Prop> out = new ArrayList<>();
        double x0 = box.minX();
        double y0 = box.minY();
        double z0 = box.minZ();
        // the Feast Pot: a small pot of food on the cloth (its bottom on the cloth's top), bread and a pie by it
        int[] pot = pot(box);
        out.add(potProp(pot[0] + 0.5, y0 + 2, pot[2] + 0.5));
        out.add(new Prop("feast.stew", "ORANGE_TERRACOTTA", true, pot[0] + 0.5, y0 + 2 + POT_SIZE * 0.5, pot[2] + 0.5, 0f,
                POT_SIZE * 0.76f, POT_SIZE * 0.3f, POT_SIZE * 0.76f, "turn"));
        out.add(Prop.item("feast.bread", "BREAD", pot[0] - 0.1, y0 + 2.02, pot[2] + 1.2, 0f, 0.4f, "flat"));
        out.add(Prop.item("feast.pie", "PUMPKIN_PIE", pot[0] + 1.1, y0 + 2.02, pot[2] - 0.2, 0f, 0.4f, "flat"));
        // the back bar's bottles stand ON its shelves (0.44.2: the shelves' own items, ClubDecor.stockBar); glasses
        // on the counter
        for (int k : high(box) ? new int[]{3, 6} : new int[]{3, 6, 9}) { // (the tall house's brewing stand is at 9)
            out.add(Prop.item("bar.glass." + k, "GLASS_BOTTLE", x0 + 4.5, y0 + 2.2, z0 + k + 0.5, -90f, 0.4f, "face"));
        }
        // the jukebox: a big record over its alcove, a record on each shelf beside it
        int[] juke = jukebox(box);
        boolean tall = high(box);
        double face = juke[0] + (tall ? -0.04 : 1.04); // in the west wall, or (plan 20) in the east one
        float yaw = tall ? 90f : -90f;
        out.add(Prop.item("jukebox.sign", "MUSIC_DISC_CAT", face, y0 + JUKEBOX_Y + 2.5, juke[2] + 0.5, yaw, 1.3f, "wall"));
        out.add(Prop.item("jukebox.shelf.0", "MUSIC_DISC_13", face, y0 + JUKEBOX_Y + 0.5, juke[2] - 0.5, yaw, 0.6f,
                "wall"));
        out.add(Prop.item("jukebox.shelf.1", "MUSIC_DISC_BLOCKS", face, y0 + JUKEBOX_Y + 0.5, juke[2] + 1.5, yaw, 0.6f,
                "wall"));
        // the putting green: a small red flag on the pole, a ball near the cup, a putter by the edge
        double cupX = x0 + (tall ? GrandHall.GREEN_CUP_X : GREEN_CUP_X);
        double cupZ = z0 + (tall ? GrandHall.GREEN_CUP_Z : GREEN_CUP_Z);
        out.add(tall // (the flag's flat side to whoever comes to play: from the east, or from the south)
                ? new Prop("green.flag", "RED_WOOL", true, cupX + 0.48, y0 + 2.5, cupZ + 0.5, 0f, 0.04f, 0.42f, 0.7f, "block")
                : new Prop("green.flag", "RED_WOOL", true, cupX + 0.5, y0 + 2.55, cupZ + 0.48, 0f, 0.55f, 0.32f, 0.04f,
                        "block"));
        out.add(Prop.item("green.ball", "SNOWBALL", cupX - 0.7, y0 + 1.18, cupZ + 0.9, 0f, 0.3f, "face"));
        out.add(tall ? Prop.item("green.putter", "IRON_HOE", x0 + 1.3, y0 + 1.55, z0 + 25.4, -90f, 0.9f, "lean")
                : Prop.item("green.putter", "IRON_HOE", x0 + 29.6, y0 + 1.55, z0 + 1.8, 90f, 0.9f, "lean"));
        if (rooms != null && rooms.arcade() && box.sizeZ() > MAIN_Z) {
            int back = z1(box);
            String[] prizes = ARCADE_PRIZES;
            for (int i = PRIZE_X0; i <= PRIZE_X1; i++) {
                out.add(Prop.item("arcade.prize." + i, prizes[(i - PRIZE_X0) % prizes.length], x0 + i + 0.5,
                        y0 + 2.5, z0 + back + 0.5, 0f, 0.55f, "face"));
            }
            String[] plush = CLAW_PLUSH;
            int[] claws = clawX(box);
            for (int c = 0; c < claws.length; c++) {
                for (int m = 0; m < 3; m++) {
                    out.add(Prop.item("arcade.claw." + c + "." + m, plush[(c + m) % plush.length],
                            x0 + claws[c] + 0.3 + m * 0.2, y0 + 2.2 + (m % 2) * 0.15, z0 + back + 0.35 + m * 0.15,
                            0f, 0.35f, "face"));
                }
                out.add(Prop.item("arcade.claw." + c + ".hook", "IRON_CHAIN", x0 + claws[c] + 0.5, y0 + 3.5,
                        z0 + back + 0.5, 0f, 0.6f, "face"));
            }
            if (grown(box)) {
                ballPit(out, box);
                beanBags(out, box);
                plushCase(out, box);
            } else {
                // plan 11: the plush case's plushies, two to a glass case
                String[] plushies = {"CREEPER_HEAD", "PIGLIN_HEAD", "ZOMBIE_HEAD", "DRAGON_HEAD"};
                for (int c = 0; c < PLUSH_X.length; c++) {
                    for (int m = 0; m < 2; m++) {
                        out.add(Prop.item("arcade.plush." + c + "." + m, plushies[(2 * c + m) % plushies.length],
                                x0 + ARCADE_X0 + PLUSH_X[c] + 0.3 + 0.4 * m, y0 + 2.35, z0 + back + 0.5, 0f,
                                headSize(plushies[(2 * c + m) % plushies.length], 0.4f), "face"));
                    }
                }
            }
        }
        if (rooms != null && rooms.trophy() && grown(box)) {
            partyDecor(out, box);
        }
        if (rooms != null && rooms.secret() && grown(box)) {
            out.addAll(TrophyHall.decor(box)); // plan 19
        }
        if (rooms != null) {
            out.addAll(HidePlaces.decor(box, rooms)); // plan 20: the hiding places
        }
        return out;
    }

    /**
     * Plan 15: the balloon clusters (x, z: where their weight sits on the floor) and what the balloons are. Plan 17: the
     * two by the podium went with it; one by the Mouse House's steps and one by the castle, in the Mini World's meadow
     * (giant balloons to whoever is small).
     */
    static final double[][] BALLOONS = {{17.6, MAIN_Z + 0.6}, {24.4, MAIN_Z + 9.4}, {21.6, MAIN_Z + 10.4},
            {20.6, MAIN_Z + 25.6}, {30.3, MAIN_Z + 25.4}};

    /** Where the balloon bunches stand in {@code box}. */
    static double[][] balloons(Box box) {
        return high(box) ? KidsWing.BALLOONS : BALLOONS;
    }

    /** 0.61.0: solid bright colours, a balloon's body in concrete (0.59.0's were dye items, flat and hard to read). */
    static final String[] BALLOON_COLOURS = {"RED_CONCRETE", "YELLOW_CONCRETE", "LIGHT_BLUE_CONCRETE", "LIME_CONCRETE",
            "PINK_CONCRETE", "MAGENTA_CONCRETE", "ORANGE_CONCRETE"};
    /** Each cluster's balloons: where each one's middle floats from the weight (x, up, z), each at its own height. */
    static final double[][] BALLOON_AT = {{0, 2.55, 0}, {0.36, 2.85, 0.26}, {-0.32, 3.1, -0.22}};
    /**
     * 0.61.0, a balloon's body: overlapping boxes of its colour, so it reads round from every side and taller than wide,
     * a little wider over its middle than under it (an egg's shape). Each is {width x, height, width z, how far its
     * middle is over the balloon's middle}: a tall core, two crossing belts, a narrower crown. Under it a knot, and a
     * white shine near its top.
     */
    static final double[][] BALLOON_BODY = {{0.30, 0.60, 0.30, 0.0}, {0.44, 0.36, 0.32, 0.05},
            {0.32, 0.36, 0.44, 0.05}, {0.38, 0.16, 0.38, 0.19}};
    static final double BALLOON_KNOT = 0.08;
    /** A balloon's bottom (its core's) under its middle, and its widest half-width (its belts'). */
    static final double BALLOON_HALF_H = 0.30;
    static final double BALLOON_HALF_W = 0.22;
    /** 0.61.0: how far a balloon bobs up and back (blocks), and how long each way takes (ticks). */
    public static final float BALLOON_BOB = 0.05f;
    public static final int BALLOON_BOB_TICKS = 40;
    /** The bunting: each string's row (z), its ends (x), its height; a flag every so far along it. */
    static final double[][] BUNTING = {{MAIN_Z + 4.5, 17, 31}, {MAIN_Z + 14.5, 17, 27}, {MAIN_Z + 26.5, 17, 31}};
    static final double BUNTING_Y = 5.7;
    static final double FLAG_STEP = 0.7;
    static final float FLAG_SIZE = 0.3f;
    static final String[] FLAG_COLOURS = {"RED_WOOL", "YELLOW_WOOL", "LIGHT_BLUE_WOOL", "LIME_WOOL", "MAGENTA_WOOL",
            "ORANGE_WOOL"};

    /**
     * Plan 15, the Party Room's decoration: balloon clusters (0.61.0: each balloon a rounded, egg-shaped body of solid
     * colour with a knot and a shine, {@link #balloon}, on its white string down to a little gold weight) by the archway,
     * the trampoline, the Mini World's door, and (plan 17) by the Mouse House's steps and the castle; strings of bunting across the room (little flags turned on their corners, in the party colours);
     * the maze's prize, a cake with a candle and a star floating over it; and giant toys lying about the Mini World's
     * lane (a cookie, an apple, a marble), giant to whoever is small. Nothing here is a block, so nothing is in anyone's
     * way.
     */
    private static void partyDecor(List<Prop> out, Box box) {
        double x0 = box.minX();
        double y0 = box.minY();
        double z0 = box.minZ();
        double[][] balloons = balloons(box);
        for (int c = 0; c < balloons.length; c++) {
            double cx = x0 + balloons[c][0];
            double cz = z0 + balloons[c][1];
            out.add(new Prop("party.balloon." + c + ".weight", "GOLD_BLOCK", true, cx - 0.09, y0 + 1, cz - 0.09, 0f,
                    0.18f, 0.18f, 0.18f, "block"));
            for (int n = 0; n < BALLOON_AT.length; n++) {
                double[] at = BALLOON_AT[n];
                balloon(out, "party.balloon." + c + "." + n, BALLOON_COLOURS[(c * 3 + n) % BALLOON_COLOURS.length],
                        cx + at[0], y0 + 1 + at[1], cz + at[2], y0 + 1.18);
            }
        }
        double[][] bunting = high(box) ? KidsWing.BUNTING : BUNTING;
        for (int s = 0; s < bunting.length; s++) {
            double z = z0 + bunting[s][0];
            double xa = x0 + bunting[s][1];
            double xb = x0 + bunting[s][2];
            double y = y0 + BUNTING_Y;
            out.add(new Prop("party.bunting." + s + ".string", "WHITE_WOOL", true, xa, y - 0.012, z - 0.012, 0f,
                    (float) (xb - xa), 0.024f, 0.024f, "block"));
            int n = 0;
            for (double x = xa + FLAG_STEP / 2; x < xb - 0.2; x += FLAG_STEP) {
                out.add(new Prop("party.bunting." + s + "." + n, FLAG_COLOURS[(n + s) % FLAG_COLOURS.length], true, x,
                        y - FLAG_SIZE * 0.72, z, 0f, FLAG_SIZE, FLAG_SIZE, 0.03f, "diamond"));
                n++;
            }
        }
        // the maze's prize: a cake (a block, so it is round from every side) and a star turning over it
        double gx = x0 + MAZE_GOAL[0];
        double gz = z0 + MAZE_GOAL[1];
        out.add(new Prop("party.goal.cake", "CANDLE_CAKE", true, gx + 0.15, y0 + 1 + RegularSpots.CARPET, gz + 0.15,
                0f, 0.7f, 0.7f, 0.7f, "block"));
        out.add(Prop.item("party.goal.star", "NETHER_STAR", gx + 0.5, y0 + 2.45, gz + 0.5, 0f, 0.7f, "ball"));
        // giant toys in the lane
        double lane = z0 + LANE_Z0;
        // 0.61.0: toys a child won't ask to eat (they were a cookie and an apple): a frisbee and a doll
        out.add(Prop.item("party.toy.frisbee", "MUSIC_DISC_CAT", x0 + 28.5, y0 + 1.08, lane + 1.0, 25f, 1.1f, "flat"));
        out.add(Prop.item("party.toy.doll", "TOTEM_OF_UNDYING", x0 + 22.6, y0 + 1.5, lane + 0.7, 0f, 1.0f, "face"));
        out.add(Prop.item("party.toy.marble", "HEART_OF_THE_SEA", x0 + 25.4, y0 + 1.32, lane + 1.3, 0f, 0.6f, "ball"));
        // plan 17: the shrink-bottle stand's sign, a pink bottle turning over it
        out.add(Prop.item("party.stand.bottle", "DRAGON_BREATH", x0 + standAt(box)[0] + 0.5, y0 + 2.45, z0 + standAt(box)[1] + 0.5, 0f,
                0.6f, "ball"));
        // plan 17: little mushrooms and flowers round the toadstool and by the cave
        String[][] garden = {{"ALLIUM", "27.2", "57.6"}, {"CORNFLOWER", "29.6", "57.3"},
                {"PINK_TULIP", "23.6", "60.7"}, {"AZURE_BLUET", "23.4", "62.4"}, {"POPPY", "20.4", "58.4"},
                {"DANDELION", "21.4", "59.2"}, {"BLUE_ORCHID", "26.3", "54.6"}, {"OXEYE_DAISY", "29.8", "54.3"}};
        for (int n = 0; n < garden.length; n++) {
            out.add(Prop.item("party.garden." + n, garden[n][0], x0 + Double.parseDouble(garden[n][1]), y0 + 1.35,
                    z0 + Double.parseDouble(garden[n][2]), 0f, 0.7f, "face"));
        }
        // plan 17: the Mouse House's treat, only seen from inside: a tiny present and a gold star over it
        double tx = x0 + MOUSE_TREAT[0] + 0.5;
        double ty = y0 + MOUSE_UP + 1;
        double tz = z0 + MOUSE_TREAT[1] + 0.5;
        out.add(new Prop("party.nook.present", "PINK_SHULKER_BOX", true, tx - 0.2, ty, tz - 0.2, 0f, 0.4f, 0.4f, 0.4f,
                "block"));
        out.add(new Prop("party.nook.ribbon", "YELLOW_CONCRETE", true, tx - 0.04, ty, tz - 0.21, 0f, 0.08f, 0.42f, 0.42f,
                "block"));
        out.add(Prop.item("party.nook.star", "NETHER_STAR", tx, ty + 0.85, tz, 0f, 0.4f, "ball"));
    }

    /**
     * 0.61.0, one balloon with its middle at (bx, by, bz) and its string from {@code from} (the weight's top) up to its
     * knot: the body's boxes ({@link #BALLOON_BODY}) in {@code colour}, the knot, the shine and the string. Its parts'
     * keys are {@code key} and a part's name ({@link #balloonPart}).
     */
    static void balloon(List<Prop> out, String key, String colour, double bx, double by, double bz, double from) {
        String[] part = {"core", "belt_x", "belt_z", "crown"};
        for (int n = 0; n < BALLOON_BODY.length; n++) {
            double[] b = BALLOON_BODY[n];
            out.add(new Prop(key + "." + part[n], colour, true, bx - b[0] / 2, by + b[3] - b[1] / 2, bz - b[2] / 2, 0f,
                    (float) b[0], (float) b[1], (float) b[2], "block"));
        }
        double bottom = by - BALLOON_HALF_H;
        out.add(new Prop(key + ".knot", colour, true, bx - BALLOON_KNOT / 2, bottom - BALLOON_KNOT, bz - BALLOON_KNOT / 2,
                0f, (float) BALLOON_KNOT, (float) BALLOON_KNOT, (float) BALLOON_KNOT, "block"));
        out.add(new Prop(key + ".shine", "WHITE_CONCRETE", true, bx - 0.13, by + 0.1, bz - BALLOON_HALF_W - 0.012, 0f,
                0.07f, 0.1f, 0.03f, "block"));
        double to = bottom - BALLOON_KNOT;
        out.add(new Prop(key + ".string", "WHITE_WOOL", true, bx - 0.012, from, bz - 0.012, 0f, 0.024f,
                (float) (to - from), 0.024f, "block"));
    }

    /** 0.61.0: whether a decoration's key is part of a balloon that bobs (its body, knot or shine; not its string). */
    public static boolean balloonPart(String key) {
        return key != null && key.startsWith("party.balloon.") && !key.endsWith(".string") && !key.endsWith(".weight");
    }

    /** 0.61.0: the balloon a part's key is of ({@code party.balloon.2.1}), so its parts bob together. */
    public static String balloonOf(String key) {
        int last = key.lastIndexOf('.');
        return last < 0 ? key : key.substring(0, last);
    }

    /**
     * Plan 13: what the balls in the pit are, each drawn turned to whoever looks. 0.61.0 (the owner: "Is there any way
     * we can recolor the balls so we don't have to use apples in the ball pit? I ask because Lilah keeps asking if we
     * can eat them."): real ball-pit balls, HCM's pack's {@code hcm:ball_<colour>} in seven bright colours, and for a
     * player without the pack a firework star tinted the same colour ({@link com.dierks.homecraft.pack.BallArt}): no
     * apple, no chorus fruit, nothing that looks like food.
     */
    static final String[] BALLS = com.dierks.homecraft.pack.BallArt.BALLS.stream()
            .map(com.dierks.homecraft.pack.BallArt.Ball::modelId).toArray(String[]::new);
    /** A ball's size (its display's scale), and where the four of each block lie in it (x, z, a layer). */
    static final float BALL_SIZE = 0.5f;
    static final double[][] BALL_AT = {{0.27, 0.3, 0}, {0.74, 0.27, 1}, {0.3, 0.73, 1}, {0.72, 0.7, 0}};
    /** The height of each layer of balls over the pit's floor block (its carpet is a sixteenth). */
    static final double[] BALL_LAYER = {0.24, 0.44, 0.64};

    /**
     * Plan 13, the ball pit's balls: four over each block of its floor, two layers deep,
     * and a third layer heaped in its middle, every colour mixed. Item displays turned to whoever looks, so each
     * reads as a ball from any side.
     */
    private static void ballPit(List<Prop> out, Box box) {
        int n = 0;
        int x0 = pitX0(box);
        int x1 = pitX1(box);
        for (int i = x0 + 1; i <= x1 - 1; i++) {
            for (int k = PIT_Z0 + 1; k <= PIT_Z1 - 1; k++) {
                boolean middle = Math.abs(i - (x0 + x1) / 2) <= 1 && Math.abs(k - (PIT_Z0 + PIT_Z1) / 2) <= 1;
                for (int m = 0; m < BALL_AT.length; m++) {
                    double[] at = BALL_AT[m];
                    int layer = (int) at[2];
                    String what = BALLS[Math.floorMod(i * 3 + k * 5 + m * 2, BALLS.length)];
                    out.add(Prop.item("arcade.ball." + n++, what, box.minX() + ARCADE_X0 + i + at[0],
                            box.minY() + 1 + BALL_LAYER[layer], box.minZ() + k + at[1], 0f, BALL_SIZE, "ball"));
                }
                if (middle) { // the heap in the middle
                    String what = BALLS[Math.floorMod(i + k, BALLS.length)];
                    out.add(Prop.item("arcade.ball." + n++, what, box.minX() + ARCADE_X0 + i + 0.5,
                            box.minY() + 1 + BALL_LAYER[2], box.minZ() + k + 0.5, 0f, BALL_SIZE, "ball"));
                }
            }
        }
    }

    /**
     * Plan 13, the bean bags' soft sides: each bag's stair wrapped in its wool, a little wider than its block so it
     * bulges (its seat's top left showing for the cushion and the sitter), a padded back, and a rolled top on the back.
     */
    private static void beanBags(List<Prop> out, Box box) {
        for (int n = 0; n < BEAN_BAGS.length; n++) {
            int[] bag = BEAN_BAGS[n];
            String wool = BAG_WOOL[bag[2]];
            double x = box.minX() + ARCADE_X0 + bag[0];
            double y = box.minY() + 1;
            double z = box.minZ() + bag[1];
            out.add(new Prop("arcade.bag." + n + ".base", wool, true, x - 0.06, y, z - 0.06, 0f, 1.12f, 0.42f, 1.12f,
                    "block"));
            // its back: the half of the block away from the table (the stair's "facing" side)
            double bx = bag[0] < BEAN_TABLE[0] ? x - 0.06 : bag[0] > BEAN_TABLE[0] ? x + 0.46 : x - 0.06;
            double bz = bag[1] < BEAN_TABLE[1] ? z - 0.06 : bag[1] > BEAN_TABLE[1] ? z + 0.46 : z - 0.06;
            boolean alongX = bag[0] != BEAN_TABLE[0]; // a bag west or east of the table has its back along z
            float sx = alongX ? 0.6f : 1.12f;
            float sz = alongX ? 1.12f : 0.6f;
            out.add(new Prop("arcade.bag." + n + ".back", wool, true, bx, y + 0.42, bz, 0f, sx, 0.5f, sz, "block"));
            out.add(new Prop("arcade.bag." + n + ".roll", wool, true, bx + (alongX ? 0.06 : 0.1), y + 0.92,
                    bz + (alongX ? 0.1 : 0.06), 0f, alongX ? 0.48f : 0.92f, 0.12f, alongX ? 0.92f : 0.48f, "block"));
        }
    }

    /** Plan 13: the plush case's toys, below (mob heads) and above (soft toys), and their ribbons' colours. */
    static final String[] PLUSH_LOW = {"CREEPER_HEAD", "PIGLIN_HEAD", "ZOMBIE_HEAD", "DRAGON_HEAD", "SKELETON_SKULL",
            "PLAYER_HEAD"};
    static final String[] PLUSH_HIGH = {"NAUTILUS_SHELL", "HEART_OF_THE_SEA", "SHULKER_SHELL", "RABBIT_FOOT",
            "SLIME_BALL", "FEATHER", "AMETHYST_SHARD", "PRISMARINE_CRYSTALS"};
    /**
     * 0.61.0 (the owner: Lilah keeps asking if she can eat them): nothing in the Arcade Room looks like food. The prize
     * counter's prizes and the claw machines' plushies.
     */
    static final String[] ARCADE_PRIZES = {"NAUTILUS_SHELL", "AMETHYST_SHARD", "DIAMOND", "TOTEM_OF_UNDYING",
            "MUSIC_DISC_PIGSTEP", "FIREWORK_ROCKET"};
    static final String[] CLAW_PLUSH = {"SLIME_BALL", "FEATHER", "EMERALD", "HEART_OF_THE_SEA"};
    /**
     * 0.61.0 (the owner: shrink the heads a bit so they fit; the dragon's would stick out of the case): a mob head's size
     * in the case, and the dragon's, whose head is twice as long as the others and turns with whoever looks.
     */
    static final float PLUSH_HEAD = 0.4f;
    static final float PLUSH_DRAGON = 0.26f;

    /** A plushie's size in a case: a dragon's head smaller, so its long snout stays inside the glass (pure). */
    static float headSize(String what, float size) {
        return "DRAGON_HEAD".equals(what) ? Math.min(size, PLUSH_DRAGON) : size;
    }

    static final String[] RIBBONS = {"BLUE_WOOL", "RED_WOOL", "YELLOW_WOOL", "LIME_WOOL", "MAGENTA_WOOL"};

    /**
     * Plan 13, the prize-and-plush case's insides: in each of its glass blocks a mob-head plush on the base, a thin
     * white shelf a block up with a soft toy on it, and a ribbon of its prize colour along the base's front edge; on
     * the counter, price tags lying flat and a bell.
     */
    private static void plushCase(List<Prop> out, Box box) {
        double x0 = box.minX() + ARCADE_X0;
        double y0 = box.minY();
        double z0 = box.minZ();
        for (int n = 0; n < PLUSH_CASE.length; n++) {
            int[] c = PLUSH_CASE[n];
            boolean side = c[0] == 14 && c[1] < PLUSH_CASE[PLUSH_CASE.length - 1][1]; // on the east wall, facing west
            float yaw = side ? 90f : 180f;
            double cx = x0 + c[0] + 0.5;
            double cz = z0 + c[1] + 0.5;
            out.add(Prop.item("arcade.plush." + n + ".low", PLUSH_LOW[n % PLUSH_LOW.length], cx, y0 + 2.25, cz, yaw,
                    headSize(PLUSH_LOW[n % PLUSH_LOW.length], PLUSH_HEAD), "face"));
            out.add(new Prop("arcade.shelf." + n, "WHITE_CONCRETE", true, x0 + c[0] + 0.04, y0 + 3.0, z0 + c[1] + 0.04,
                    0f, 0.92f, 0.05f, 0.92f, "block"));
            out.add(Prop.item("arcade.plush." + n + ".high", PLUSH_HIGH[n % PLUSH_HIGH.length], cx, y0 + 3.3, cz, yaw,
                    0.45f, "face"));
            // the ribbon along the front edge of the base: the west face on the east wall, the north face at the back
            double rx = side ? x0 + c[0] + 0.02 : x0 + c[0] + 0.05;
            double rz = side ? z0 + c[1] + 0.05 : z0 + c[1] + 0.02;
            out.add(new Prop("arcade.ribbon." + n, RIBBONS[n % RIBBONS.length], true, rx, y0 + 2.0, rz, 0f,
                    side ? 0.05f : 0.9f, 0.08f, side ? 0.9f : 0.05f, "block"));
        }
        double top = y0 + 2.02;
        double cz = z0 + PLUSH_COUNTER_Z + 0.5;
        out.add(Prop.item("arcade.tag.0", "NAME_TAG", x0 + PLUSH_COUNTER_X[0] + 0.45, top, cz - 0.1, 30f, 0.4f, "flat"));
        out.add(Prop.item("arcade.tag.1", "NAME_TAG", x0 + PLUSH_COUNTER_X[0] + 0.85, top, cz + 0.15, -20f, 0.4f,
                "flat"));
        out.add(Prop.item("arcade.bell", "BELL", x0 + PLUSH_COUNTER_X[1] + 0.5, y0 + 2.2, cz, 180f, 0.45f, "fixed"));
    }

    /** The back bar's shelves in {@code box} (0.44.2), {x, y, z} each: two rows along the bar's wall. */
    public static List<int[]> barShelves(Box box) {
        List<int[]> out = new ArrayList<>();
        for (int k = 2; k <= 10; k++) {
            for (int j = 2; j <= 3; j++) {
                out.add(new int[]{box.minX() + 1, box.minY() + j, box.minZ() + k});
            }
        }
        return out;
    }

    /** The Feast Pot's size on the cloth (blocks): a real cauldron, whole from every side, a little smaller than a block. */
    static final float POT_SIZE = 0.9f;

    /** The Feast Pot standing at (x, z) with its bottom at {@code y}. */
    static Prop potProp(double x, double y, double z) {
        return new Prop("feast.pot", "CAULDRON", true, x, y, z, 0f, POT_SIZE, POT_SIZE, POT_SIZE, "turn");
    }

    /**
     * The planner's regions in {@code box} with {@code rooms} (0.42.0), by name: what a save says it covers, so a room
     * added in a later release (a region the save doesn't name) is built from HCM's plan into the owner's saved room
     * ({@link ClubSave#merged}). The main room, then each side room's half of the wing (16 wide, its whole depth).
     */
    public static Map<String, Box> regions(Box box, Rooms rooms) {
        Map<String, Box> out = new java.util.LinkedHashMap<>();
        if (high(box)) { // plan 20: a new house, under new names, so a save of the rooms before it covers none of it
            highRegions(out, box, rooms);
            return out;
        }
        out.put("main", new Box(box.minX(), box.minY(), box.minZ(), box.minX() + 31, box.maxY(), box.minZ() + MAIN_Z - 1));
        if (box.sizeZ() > MAIN_Z) {
            if (rooms.arcade()) {
                out.put("arcade", new Box(box.minX() + ARCADE_X0, box.minY(), box.minZ() + MAIN_Z,
                        box.minX() + ARCADE_X0 + 15, box.minY() + SIDE_ROOF, box.maxZ()));
            }
            if (rooms.trophy()) {
                out.put("trophy", new Box(box.minX() + TROPHY_X0, box.minY(), box.minZ() + MAIN_Z,
                        box.minX() + TROPHY_X0 + 15, box.minY() + SIDE_ROOF, box.maxZ()));
            }
            if (rooms.secret()) {
                out.put("secret", new Box(box.minX() + TROPHY_X0, box.minY() + UP_FLOOR, box.minZ() + MAIN_Z,
                        box.minX() + TROPHY_X0 + 15, box.maxY(), box.maxZ()));
            }
            if (rooms.parlor()) {
                out.put("parlor", new Box(box.minX() + ARCADE_X0, box.minY() + UP_FLOOR, box.minZ() + MAIN_Z,
                        box.minX() + ARCADE_X0 + 15, box.maxY(), box.maxZ()));
                // plan 20: its closed ceiling has a name of its own, so an owner's saved Parlor gets it too and is
                // otherwise left as it is (nobody may look into it from outside)
                out.put("parlor.ceiling", new Box(box.minX() + ARCADE_X0, box.minY() + UP_TOP, box.minZ() + MAIN_Z,
                        box.minX() + ARCADE_X0 + 15, box.maxY(), box.maxZ()));
            }
        }
        return out;
    }

    /** The great hall's region: a save that covers it is of plan 20's house. */
    static final String HALL_REGION = "hall.v20";

    /**
     * The tall box's regions (plan 20). Each is the whole of what it names, its walls and its ceiling too, so together
     * they cover the box: the hall to the top of the box; the children's rooms up to the Parlor's floor (the skywalk over
     * them has a name of its own, and overlaps both); the Parlor from its floor up to the box's top. The trophy hall in
     * the attic keeps its name: a save of it is still the owner's.
     */
    private static void highRegions(Map<String, Box> out, Box box, Rooms rooms) {
        int x = box.minX();
        int y = box.minY();
        int z = box.minZ() + MAIN_Z;
        out.put(HALL_REGION, new Box(x, y, box.minZ(), x + 31, box.maxY(), z - 1));
        if (rooms.arcade()) {
            out.put("arcade.v20", new Box(x, y, z, x + 15, y + KidsWing.CEILING, box.maxZ()));
        }
        if (rooms.trophy()) {
            out.put("party.v20", new Box(x + 16, y, z, x + 31, y + KidsWing.CEILING, box.maxZ()));
        }
        if (rooms.arcade() && rooms.trophy()) {
            out.put("skywalk", new Box(x + KidsWing.SKY_X0, y + KidsWing.LOW_TOP, z, x + KidsWing.SKY_X1,
                    y + KidsWing.TOP, box.maxZ()));
        }
        if (rooms.parlor()) {
            out.put("parlor.v20", new Box(x, y + SecretParlor.FLOOR, z, x + 31, box.maxY(), box.maxZ()));
        }
        if (rooms.secret()) {
            out.put("secret.attic", new Box(x + ATTIC_X0, y + ATTIC_FLOOR, box.minZ() + ATTIC_Z0, x + ATTIC_X0 + 15,
                    box.maxY(), box.maxZ()));
        }
    }

    /** Where the cushions go in {@code box} (26.3): one on every chair, stool and armchair. */
    public static List<Seat> seats(Box box) {
        Builder b = new Builder(box);
        if (b.high) {
            GrandHall.seats(b);
            return b.seats;
        }
        hall(b);
        bar(b);
        gallery(b);
        return b.seats;
    }

    /**
     * The Game Parlor's chairs' cushions (0.50.0; the owner: "put some cushions on these ... seats would ya"): the card
     * tables' chairs, only while the Parlor is built ({@link #seats} is the rooms downstairs).
     */
    public static List<Seat> parlorSeats(Box box) {
        Builder b = new Builder(box);
        if (b.high) {
            SecretParlor.build(b);
        } else {
            parlor(b);
        }
        return b.seats; // the card tables' first (Twenty-One's four, Higher or Lower's; a grown wing's Hold'em's and the
        // spare table's), then the lounge's, the stools
    }

    /**
     * Plan 13: the Arcade Room's seats' cushions, only while it is built: the kid race's viewing stools and the bean
     * bags. None in a wing at its old size.
     */
    public static List<Seat> arcadeSeats(Box box) {
        Builder b = new Builder(box);
        if (b.high) {
            KidsWing.arcadeOnly(b);
        } else {
            arcadeRoom(b);
        }
        return b.seats;
    }

    /**
     * The grown wing's east room's seats' cushions, only while it is built: plan 13's Trophy Room's two armchairs; plan
     * 15's Party Room's four stools ({@link #PARTY_STOOLS}; plan 17: its armchairs went with the trophy end). None in a
     * wing at its old size.
     */
    public static List<Seat> trophySeats(Box box) {
        Builder b = new Builder(box);
        if (b.high) {
            KidsWing.partyOnly(b);
        } else {
            trophyRoom(b);
        }
        return b.seats;
    }

    /**
     * Plan 19: the trophy hall's two benches' cushions (four across from its door, two beside it), only while it is
     * built and in a grown wing (the old size's secret room has none).
     */
    public static List<Seat> secretSeats(Box box) {
        return secretSeats(box, Hall.NOW);
    }

    /** {@link #secretSeats(Box)} in the {@code hall} that stands: plan 19's had three either side of its podium. */
    static List<Seat> secretSeats(Box box, Hall hall) {
        if (!newer(box, hall)) {
            return List.of();
        }
        if (hall == Hall.PLAN_19) {
            int[] h = hallAt(box);
            List<Seat> out = new ArrayList<>();
            for (int z = MID_HALL_PODIUM_Z - 3; z < MID_HALL_PODIUM_Z; z++) {
                for (int u : new int[]{1, TrophyHall.LAST - 1}) {
                    out.add(new Seat(box.minX() + h[0] + u + 0.5, box.minY() + h[1] + 1.5, box.minZ() + z + 0.5,
                            u == 1 ? -90f : 90f, "RED"));
                }
            }
            return out;
        }
        Builder b = new Builder(box);
        TrophyHall.build(b);
        return b.seats;
    }

    // ---- the builder -------------------------------------------------------------------------------

    /** The plan being built: one op per block (a later set replaces an earlier one), in box offsets. */
    static final class Builder {
        final Box box;
        final List<String> palette = new ArrayList<>();
        final List<BlockOp> ops = new ArrayList<>();
        final Map<Long, Integer> at = new HashMap<>();
        final List<Seat> seats = new ArrayList<>();
        /** The side rooms' last row of air (z offset), and whether the wing is plan 13's grown one. */
        final int z1;
        final boolean big;
        /** Plan 17: the tall box, the high Parlor and the attic. */
        final boolean high;

        Builder(Box box) {
            this.box = box;
            this.z1 = z1(box);
            this.big = grown(box);
            this.high = high(box);
        }

        void set(int i, int j, int k, String block) {
            long key = key(i, j, k);
            if (block.equals(AIR)) {
                Integer was = at.remove(key);
                if (was != null) {
                    ops.set(was, null);
                }
                return;
            }
            int state = palette.indexOf(block);
            if (state < 0) {
                palette.add(block);
                state = palette.size() - 1;
            }
            BlockOp op = new BlockOp(box.minX() + i, box.minY() + j, box.minZ() + k, (short) state);
            Integer was = at.get(key);
            if (was != null) {
                ops.set(was, op);
            } else {
                at.put(key, ops.size());
                ops.add(op);
            }
        }

        /**
         * A seat block, and a cushion's place on it (0.41.1): centred on the block, on the seat's top (half a block up),
         * facing the way the sitter faces. The 26.3 cushion is about a block wide and centred on its position, so 0.40.0's
         * quarter-block nudge toward the seat's front left it hanging over the edge ("a bit wonky"); centred, its whole
         * footprint is on its seat block ({@link #CUSHION_WIDTH}).
         */
        void seat(int i, int j, int k, String block, String color) {
            set(i, j, k, block);
            float yaw = 90f; // a stool: facing the bar, west
            if (block.contains("_stairs")) {
                String f = block.substring(block.indexOf("facing=") + 7);
                f = f.substring(0, f.indexOf(','));
                yaw = switch (f) {
                    case "north" -> 0f;
                    case "south" -> 180f;
                    case "east" -> 90f;
                    default -> -90f;
                };
            }
            seats.add(new Seat(box.minX() + i + 0.5, box.minY() + j + 0.5, box.minZ() + k + 0.5, yaw, color));
        }

        /** A stool facing {@code yaw} (plan 13: the kid race's viewing stools, the sportsbook's). */
        void seat(int i, int j, int k, String block, String color, float yaw) {
            set(i, j, k, block);
            seats.add(new Seat(box.minX() + i + 0.5, box.minY() + j + 0.5, box.minZ() + k + 0.5, yaw, color));
        }

        String get(int i, int j, int k) {
            Integer n = at.get(key(i, j, k));
            BlockOp op = n == null ? null : ops.get(n);
            return op == null ? AIR : palette.get(op.state());
        }

        /** Fences and panes join what they touch, as the game would, so a verify never finds one changed. */
        void join() {
            List<long[]> fences = new ArrayList<>();
            for (Map.Entry<Long, Integer> e : at.entrySet()) {
                BlockOp op = ops.get(e.getValue());
                if (op == null) {
                    continue;
                }
                String id = id(palette.get(op.state()));
                if (id.endsWith("_fence")) {
                    fences.add(new long[]{op.x() - box.minX(), op.y() - box.minY(), op.z() - box.minZ()});
                }
            }
            fences.sort((p, q) -> Long.compare(key((int) p[0], (int) p[1], (int) p[2]),
                    key((int) q[0], (int) q[1], (int) q[2])));
            for (long[] p : fences) {
                int i = (int) p[0];
                int j = (int) p[1];
                int k = (int) p[2];
                String id = id(get(i, j, k));
                set(i, j, k, id + "[east=" + joins(get(i + 1, j, k), "west") + ",north=" + joins(get(i, j, k - 1), "south")
                        + ",south=" + joins(get(i, j, k + 1), "north") + ",waterlogged=false,west="
                        + joins(get(i - 1, j, k), "east") + "]");
            }
            ops.removeIf(java.util.Objects::isNull);
        }

        /**
         * Whether a fence joins a neighbour, whose side towards the fence is {@code face}: another fence, a whole solid
         * block, or (a tall box) the whole back of a stair.
         */
        boolean joins(String n, String face) {
            String id = id(n);
            return id.endsWith("_fence") || SOLID.contains(id) || high && (whole(id)
                    || id.endsWith("_stairs") && n.contains("facing=" + face + ","));
        }

        ClubhouseSite.Spot spot(int i, int j, int k, float yaw) {
            return new ClubhouseSite.Spot(box.minX() + i + 0.5, box.minY() + j, box.minZ() + k + 0.5, yaw);
        }

        static long key(int i, int j, int k) {
            return ((long) i << 32) | ((long) j << 16) | k;
        }
    }

    /** Whether a block is a whole solid one by its kind (plan 20's many colours; leaves are not: no fence joins them). */
    static boolean whole(String id) {
        return SOLID.contains(id) || id.endsWith("_concrete") || id.endsWith("_wool") || id.endsWith("_planks")
                || id.endsWith("_froglight") || id.endsWith("_stained_glass") || id.endsWith("_log") || id.endsWith("_bricks")
                || id.endsWith("cut_copper") || id.endsWith("mushroom_stem") || id.endsWith("mushroom_block")
                || WHOLE_TOO.contains(id);
    }

    private static final Set<String> WHOLE_TOO = Set.of("minecraft:lapis_block", "minecraft:polished_diorite", "minecraft:chiseled_quartz_block",
            "minecraft:polished_blackstone", "minecraft:tinted_glass");

    /** The whole solid blocks of the plan (a fence joins them). */
    static final Set<String> SOLID = Set.of(PLANKS, HALL_FLOOR, MARBLE_WHITE, MARBLE_BLACK, PLASTER, LIGHT, // PANEL is MARBLE_BLACK
            GOLD, IRON, COPPER, CLOTH, CABINET, BRICKS, BOOKS, "minecraft:jukebox", "minecraft:barrel", PLANTER,
            "minecraft:stripped_dark_oak_log", "minecraft:glass", ARCADE_FLOOR, MAT,
            "minecraft:quartz_pillar", "minecraft:green_wool", "minecraft:brown_wool", "minecraft:red_wool",
            "minecraft:ochre_froglight", "minecraft:verdant_froglight", "minecraft:pearlescent_froglight", CLAW,
            "minecraft:cyan_concrete", "minecraft:lime_concrete", "minecraft:orange_concrete",
            "minecraft:light_blue_concrete", "minecraft:lime_wool", "minecraft:light_blue_wool", "minecraft:pink_wool",
            "minecraft:yellow_wool", "minecraft:shroomlight", "minecraft:blue_wool", "minecraft:black_wool",
            // plan 15: the Party Room's
            SLIME, "minecraft:magenta_concrete", "minecraft:yellow_concrete", ARCH, DOLL_WALL, DOLL_FLOOR);
}
