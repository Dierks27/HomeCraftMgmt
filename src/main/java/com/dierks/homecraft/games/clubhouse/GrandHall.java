package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * The Clubhouse's great hall in a tall box: one high nave of glass with galleries all round it. Offsets from the box's
 * corner; the nave is x 9-22, the aisles under the galleries x 1-8 and 23-30, the walk round upstairs is at y 6.
 *
 * <ul>
 *   <li>Everybody arrives at the north door and looks south: the toy castle under its gold arch in the middle, the way to
 *   the Arcade Room on the right hand, to the Party Room on the left, the galleries over them, the results board high on
 *   the south wall.</li>
 *   <li>The west aisle is the 19th Hole (the bar, the fireplace, the putting green), the east one the dining room and the
 *   Rose Corner (the dress-up mirror, the jukebox).</li>
 *   <li>Upstairs, by a stair in either aisle: the library (west), the Trophy Gallery (east), the bridge over the two
 *   archways with the skywalk's sunrise gate.</li>
 * </ul>
 * A side room that is switched off leaves whole wall: no archway, no balcony, no road to it; without both, no gate.
 */
final class GrandHall extends RoomWords {

    static final int DECK = 5;
    static final int WALL_TOP = 17;
    /** The highest a visitor's feet can be in the hall's air, under the vault's ridge. */
    static final int AIR_TOP = 21;
    static final int[] COLUMN_Z = {3, 7, 12, 17, 26};
    static final int[] RIB_Z = {1, 7, 13, 18, 24, 30};
    /** The stairs up to the galleries: their steps (x; mirrored in the east) and their first row. */
    static final int STAIR_X0 = 5;
    static final int STAIR_X1 = 7;
    static final int STAIR_Z0 = 18;
    /** The bay under the tree: the toy castle's niche in its front, the den behind it. */
    static final int BAY_X0 = 13;
    static final int BAY_X1 = 18;
    static final int BAY_Z0 = 23;
    static final int BRIDGE_Z0 = 26;
    /** The balcony over an archway (its columns; mirrored in the east). */
    static final int BALCONY_X0 = 6;
    static final int BALCONY_X1 = 11;
    static final int[] FEAST_Z0 = {3, 10};
    /** The tables' west column: a walk is left between their east chairs and the windows. */
    static final int FEAST_X0 = 26;
    static final int[] TEA = {27, 4};

    /** The archways' first columns (the Arcade Room's; the Party Room's is its mirror), five wide and four high. */
    static final int ARCH_ARCADE_X0 = 8;
    static final int ARCH_PARTY_X0 = 19;
    static final int ARCH_W = 5;
    static final int ARCH_H = 4;
    /** The boards' first rows, each five high: the results (south), Now playing (north), the records and My stats (sides). */
    static final int RESULTS_Y = 15;
    static final int PLAYING_Y = 7;
    static final int SIDE_BOARD_Y = 10;
    /** The first row of the hall's south end (the two archways, the den under the tree): Hide and Seek's Foyer. */
    static final int SOUTH_END_Z0 = 23;
    /** The arrival spots' rows, inside the north door, facing south. */
    static final int[] SPAWN_Z = {4, 6, 8, 10};
    /** The jukebox, in the Rose Corner's lit wall; the Feast Pot's table; the putting green's cup; the bar
     * counter's rows, the chimney's. */
    static final int JUKEBOX_X = 30;
    static final int JUKEBOX_Z = 26;
    static final int POT_X = 28;
    static final int POT_Z = 18;
    static final int GREEN_CUP_X = 3;
    static final int GREEN_CUP_Z = 27;
    static final int BAR_Z0 = 3;
    static final int BAR_Z1 = 9;
    static final int CHIMNEY_Z0 = 12;
    static final int CHIMNEY_Z1 = 16;
    /**
     * The south wall of the putting green's corner and of the Rose Corner (and, over them, of the galleries' two corners)
     * stands one row in from the hall's own: that one's other side is a children's room's, painted as the room is
     * ({@link KidsWing}).
     */
    static final int CORNER_Z = 30;
    /** The record frames' height, in the case along the east gallery. */
    static final int TROPHY_Y = 7;
    /** The secret book (x, y, z): the library's last bookcase before the north windows, its top row, second from the left. */
    static final int[] BOOK = {1, 8, 5};

    static final String WOOD = "minecraft:spruce_planks";
    static final String DEEP = concrete("blue");
    static final String VELVET = wool("blue");
    static final String GREENWALL = wool("green");
    static final String FENCE = ClubhousePlanner.FENCE;
    static final String STANDING = ClubhousePlanner.STANDING;
    static final String HANGING = ClubhousePlanner.HANGING;
    static final String CHAIN = ClubhousePlanner.CHAIN;
    static final String BOOKS = ClubhousePlanner.BOOKS;
    /** Clear glass before the fire: it is seen, and nobody gets to it. */
    static final String FIRE_GLASS = "minecraft:glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]";
    static final String BLOSSOM = "minecraft:cherry_leaves[distance=7,persistent=true,waterlogged=false]";
    /**
     * The view painted round the putting green's corner, left to right as somebody on the green sees it (six columns on
     * the south wall, seven on the west one), from the ceiling down: b sky, w cloud, y the low sun (behind the flag), g and t
     * a tree and its trunk, l and g the hills.
     */
    private static final String[] VIEW = {"bgbbwwbbyybww", "gggbbbbbyybbb", "ltllllbbllllb", "lllgglllgggll"};

    /** The picture between the fire and the green: the sun going down in the sea (p, o the sky, s the sun, y its light). */
    private static final String[] SUNSET = {"poop", "osso", "byyb"};

    /** Whether the Arcade Room (the west half) and the Party Room (the east half) are built. */
    private final boolean arcade;
    private final boolean party;

    private GrandHall(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        super(b);
        this.arcade = rooms.arcade();
        this.party = rooms.trophy();
    }

    static void build(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        GrandHall h = new GrandHall(b, rooms);
        h.shell();
        h.roof();
        h.floor();
        h.galleries();
        h.bay();
        h.northWall();
        h.southWall();
        h.furnish();
        h.chandeliers();
        h.greens();
    }

    /** The furniture alone, for the cushions' places. */
    static void seats(ClubhousePlanner.Builder b) {
        new GrandHall(b, ClubhousePlanner.Rooms.BOTH).furnish();
    }

    private void furnish() {
        bar();
        fireside();
        golf();
        dining();
        roseCorner();
        b.seat(15, 1, 27, slab("cherry", false), "PINK", 0f); // the den's two cushions
        b.seat(16, 1, 27, slab("cherry", false), "LIGHT_BLUE", 0f);
        library();
        trophies();
    }

    /** Whether the wall of column {@code i} belongs to a side room that is built. */
    private boolean open(int i) {
        return i <= 15 ? arcade : party;
    }

    private static double off(int i) {
        return Math.abs(i - 15.5);
    }

    // ---- the shell ---------------------------------------------------------------------------------------

    /** The glass vault's row over a column. */
    static int vault(int i) {
        double d = off(i);
        return d > 12 ? 18 : d > 9 ? 19 : d > 6 ? 20 : d > 3 ? 21 : 22;
    }

    private void shell() {
        for (int k = 0; k <= 31; k++) {
            for (int i = 0; i <= 31; i++) {
                boolean side = i == 0 || i == 31;
                boolean end = k == 0 || k == 31;
                if (!side && !end) {
                    continue;
                }
                int top = side ? WALL_TOP : vault(i) - 1;
                for (int j = 0; j <= top; j++) {
                    String s = j == 0 ? OAK : j == 1 ? OAK : j < DECK ? WHITE : j == DECK ? ClubhousePlanner.log(side ? "z" : "x")
                            : j == DECK + 1 ? OAK : WHITE;
                    set(i, j, k, side && end ? ClubhousePlanner.log("y") : s);
                }
            }
        }
        // the galleries' tall windows, two in each long wall and two in the north wall
        for (int z0 : new int[]{2, 26}) {
            for (int n = 0; n < 4; n++) {
                for (int j = 8; j <= 15; j++) {
                    boolean edge = n == 0 || n == 3;
                    if (j == 15 && edge) {
                        continue;
                    }
                    String g = edge || j == 15 ? glass(j > 13 ? "blue" : "light_blue") : CLEAR;
                    both(0, j, z0 + n, g);
                    if (z0 == 2) {
                        both(z0 + n, j, 0, g);
                    }
                }
                both(0, 7, z0 + n, GOLD);
                if (z0 == 2) {
                    both(z0 + n, 7, 0, GOLD);
                }
            }
        }
    }

    private void roof() {
        for (int k = 0; k <= 31; k++) {
            for (int i = 0; i <= 31; i++) {
                int h = vault(i);
                double d = off(i);
                boolean edge = i == 0 || i == 31 || k == 0 || k == 31;
                set(i, h, k, edge ? WHITE : glass(d > 12 ? "blue" : d > 6 ? "light_blue" : "white"));
            }
        }
        for (int k : RIB_Z) {
            for (int i = 1; i <= 15; i++) {
                int h = vault(i) - 1;
                both(i, h, k, i == 15 ? GOLD : WHITE);
                if (vault(i) != vault(i + 1) && i < 15 && k != 30) { // (before the results board: nothing)
                    both(i, h - 1, k, stairs("smooth_quartz", "west", true));
                }
            }
            boolean tall = k <= 7 || k >= 24;
            for (int j = tall ? DECK + 1 : 16; j <= WALL_TOP; j++) { // pilasters, or a corbel over a board
                both(1, j, k, j == 16 ? GOLD : j == DECK + 1 && tall ? CHISELED : PILLAR);
            }
        }
        for (int i = 14; i <= 17; i++) { // the ridge, end to end
            for (int k = 1; k <= 30; k++) {
                if (i == 14 || i == 17) {
                    if (!in(RIB_Z, k)) {
                        set(i, 21, k, ClubhousePlanner.log("z"));
                    }
                }
            }
        }
        for (int k = 4; k <= 28; k += 6) { // lamps nobody sees, for the night
            both(12, 19, k, light(15));
            both(4, 16, k, light(15));
        }
    }

    // ---- the floor ---------------------------------------------------------------------------------------

    private void floor() {
        for (int i = 1; i <= 30; i++) {
            for (int k = 1; k <= 30; k++) {
                boolean nave = i >= 9 && i <= 22;
                String s;
                if (nave) {
                    int ti = Math.floorDiv(i - 15, 2);
                    int tk = Math.floorDiv(k, 2);
                    s = Math.floorMod(ti + tk, 2) == 0 ? WHITE : "minecraft:polished_diorite";
                } else {
                    s = i == 8 || i == 23 ? ClubhousePlanner.log("z") : i > 23 ? "minecraft:oak_planks"
                            : k % 6 == 0 ? "minecraft:stripped_spruce_log[axis=x]" : WOOD;
                }
                set(i, 0, k, s);
            }
        }
        // the star in the middle of the hall
        for (int i = 11; i <= 20; i++) {
            for (int k = 12; k <= 21; k++) {
                double dx = Math.abs(i - 15.5);
                double dz = Math.abs(k - 16.5);
                double r = Math.hypot(dx, dz);
                if (r > 4.6) {
                    continue;
                }
                double mn = Math.min(dx, dz);
                double mx = Math.max(dx, dz);
                boolean ray = mn < 1 && mx < 3 || mn == 0.5 && mx == 3.5 || dx == dz && mx < 2;
                set(i, 0, k, r > 4 ? GOLD : r < 1 ? WARM : ray ? concrete("yellow") : dx == dz ? concrete("light_blue") : DEEP);
            }
        }
        for (int i = 9; i <= 11; i++) { // the two roads: blue to the Arcade Room, yellow to the Party Room
            for (int k = 11; k <= 31; k++) {
                if (i == 11 && k >= 14 && k <= 19) {
                    continue; // the star
                }
                if (arcade) {
                    set(i, 1, k, ClubhousePlanner.PATH_ARCADE);
                }
                if (party) {
                    set(31 - i, 1, k, ClubhousePlanner.PATH_TROPHY);
                }
                if (i == 10 && k % 3 == 2) {
                    both(i, 0, k, LAMP);
                }
            }
        }
        for (int i : new int[]{12, 19}) { // under the arrivals' feet, lamps between the spots
            for (int k : new int[]{5, 9}) {
                set(i, 0, k, WARM);
            }
        }
    }

    // ---- the galleries -----------------------------------------------------------------------------------

    private boolean hole(int i, int k) {
        int m = i <= 15 ? i : 31 - i;
        return m >= STAIR_X0 && m <= STAIR_X1 && k >= STAIR_Z0 && k <= STAIR_Z0 + 4;
    }

    /** Whether the walk round has a floor over (i, k). */
    static boolean deck(int i, int k) {
        return i <= 8 || i >= 23 || k <= 3 || k >= BRIDGE_Z0 || i >= BAY_X0 && i <= BAY_X1 && k >= BAY_Z0;
    }

    private void galleries() {
        for (int i = 1; i <= 30; i++) {
            for (int k = 1; k <= 30; k++) {
                if (!deck(i, k) || hole(i, k)) {
                    continue;
                }
                int m = Math.min(i, 31 - i);
                boolean edge = !deck(i + 1, k) && i < 30 || !deck(i - 1, k) && i > 1 || !deck(i, k + 1) && k < 30
                        || !deck(i, k - 1) && k > 1;
                boolean beam = m < 8 && (in(COLUMN_Z, k) || k == 22) && k < 24; // the aisles' ceiling: white between beams
                boolean lamp = m == 4 && (k == 5 || k == 10 || k == 14); // (the runner lies on them)
                set(i, DECK, k, edge ? WHITE : beam ? ClubhousePlanner.log("x") : lamp ? WARM : WHITE);
                if (edge) {
                    set(i, DECK + 1, k, FENCE);
                    continue;
                }
                if (m == 1) {
                    continue; // the wall's foot: shelves, cases, pilasters
                }
                // the runner all the way round: red with gold edges
                boolean gold = m <= 7 && k > 3 && k < BRIDGE_Z0 ? m == 7 || m == 2 : k == 1 || k == 30 || k == BRIDGE_Z0 + 1 && (m < BAY_X0);
                boolean stage = i >= BAY_X0 && i <= BAY_X1 && k >= BAY_Z0; // green under the tree
                set(i, DECK + 1, k, carpet(stage ? k == 30 ? "yellow" : "green" : gold ? "yellow" : "red"));
            }
        }
        for (int k : COLUMN_Z) {
            both(8, 1, k, CHISELED);
            both(8, 2, k, PILLAR);
            both(8, 3, k, PILLAR);
            both(8, 4, k, GOLD);
            both(8, DECK, k, WHITE);
            both(8, DECK + 1, k, CHISELED);
            both(8, DECK + 2, k, STANDING);
            for (int d : new int[]{-1, 1}) {
                if (k + d > 0 && get(8, 4, k + d).equals(ClubhousePlanner.AIR) && k + d != STAIR_Z0) {
                    both(8, 4, k + d, stairs("smooth_quartz", d < 0 ? "south" : "north", true));
                }
            }
        }
        // the stair in either aisle: three wide, a white side with a rail to the hall
        for (int n = 0; n < 5; n++) {
            int k = STAIR_Z0 + n;
            for (int i = STAIR_X0; i <= STAIR_X1; i++) {
                for (int j = 1; j <= n; j++) {
                    both(i, j, k, WHITE);
                }
                both(i, n + 1, k, stairs("smooth_quartz", "south", false));
            }
            for (int j = 1; j <= n + 1; j++) {
                both(8, j, k, WHITE);
            }
            if (n < 4) {
                both(8, n + 2, k, FENCE);
                both(8, n + 3, k, FENCE); // (two high: each step's rail joins the next one's)
            }
            both(4, DECK + 1, k, FENCE);
            both(4, DECK, k, WHITE);
        }
        for (int n = 2; n < 5; n++) { // the stairs' sides wear their aisle's colours: green by the fire, pink by the roses
            for (int j = 1; j < n; j++) {
                set(STAIR_X0, j, STAIR_Z0 + n, GREENWALL);
                set(31 - STAIR_X0, j, STAIR_Z0 + n, wool("pink"));
            }
        }
        for (int i = STAIR_X0; i <= STAIR_X1; i++) { // and their backs what they look on: the green's hills, the roses' stripes
            for (int j = 1; j <= 4; j++) {
                set(i, j, STAIR_Z0 + 4, wool(j == 1 ? "green" : j == 2 || j == 3 && i == STAIR_X0 ? "lime" : j == 4 && i == STAIR_X1
                        ? "white" : "light_blue"));
                set(31 - i, j, STAIR_Z0 + 4, wool(i == STAIR_X0 + 1 ? "white" : "pink"));
            }
        }
        both(8, DECK, STAIR_Z0 + 4, WHITE);
        both(8, DECK + 1, STAIR_Z0 + 4, FENCE);
        for (int i = 4; i <= 8; i++) {
            both(i, DECK + 1, STAIR_Z0 - 1, i == 8 ? CHISELED : FENCE);
        }
        both(4, DECK + 1, STAIR_Z0 + 4, CHISELED);
        both(4, DECK + 2, STAIR_Z0 + 4, STANDING);
        // lamps under the galleries
        for (int k : new int[]{5, 10, 15, 24, 28}) {
            both(6, 4, k, HANGING);
        }
        for (int i : new int[]{11, 14}) {
            both(i, 4, 2, HANGING);
        }
        both(10, 4, 28, HANGING);
        for (int k : new int[]{4, 14, 28}) {
            both(3, 9, k, light(14));
        }
    }

    /** The bay in the middle of the bridge: the toy castle's niche, the den behind it, the tree's stage on top. */
    private void bay() {
        for (int j = 1; j < DECK; j++) {
            for (int k = BAY_Z0; k <= 27; k++) {
                for (int i = BAY_X0; i <= 15; i++) {
                    boolean niche = i >= 14 && k <= 24;
                    boolean den = i > BAY_X0 && k == 27;
                    both(i, j, k, niche || den ? ClubhousePlanner.AIR : i > BAY_X0 && k == 25 ? DEEP : WHITE);
                }
            }
        }
        for (int k : new int[]{BAY_Z0, BRIDGE_Z0}) { // the bay's corners
            both(BAY_X0, 1, k, CHISELED);
            both(BAY_X0, 2, k, PILLAR);
            both(BAY_X0, 3, k, PILLAR);
            both(BAY_X0, 4, k, GOLD);
        }
        both(BAY_X0, DECK + 1, BAY_Z0, CHISELED);
        both(BAY_X0, DECK + 2, BAY_Z0, STANDING);
        for (int j = 2; j <= 3; j++) { // the bay's sides, seen from either road
            both(BAY_X0, j, 24, concrete("pink"));
            both(BAY_X0, j, 25, concrete("pink"));
        }
        both(14, 4, BAY_Z0, stairs("smooth_quartz", "west", true));
        both(14, 1, 25, concrete("magenta"));
        both(14, 3, 25, WARM);
        both(15, 4, 25, PINKLAMP);
        both(15, 4, 24, light(15));
        both(14, DECK, BAY_Z0, GOLD); // (between them hangs December's wreath)
        for (int i = 14; i <= 17; i++) {
            for (int k = 22; k <= 24; k++) {
                set(i, 1, k, carpet(k == 22 ? "magenta" : "pink"));
            }
        }
        // its walls are the night sky, with little lamps for stars
        for (int i = 14; i <= 15; i++) {
            for (int j = 1; j < DECK; j++) {
                boolean star = (i * 3 + j * 5) % 7 == 0;
                both(i, j, 26, star ? WARM : DEEP);
                both(i, j, 31, (i * 5 + j * 3) % 8 == 2 ? PINKLAMP : DEEP);
            }
        }
        // the den under the bridge, from one archway to the other: a rug, cushions of light, fairy lamps
        for (int k = 27; k <= 30; k++) {
            for (int i = BAY_X0; i <= 15; i++) {
                if (k == 27 || k == 30 && i == BAY_X0) {
                    continue;
                }
                both(i, 1, k, carpet((i + k) % 2 == 0 ? "light_blue" : "white"));
            }
        }
        for (int j = 1; j < DECK; j++) {
            both(BAY_X0, j, 30, WHITE);
            both(BAY_X0, j, 27, WHITE);
        }
        both(BAY_X0, 4, 28, stairs("smooth_quartz", "north", true));
        both(BAY_X0, 4, 29, stairs("smooth_quartz", "south", true));
        for (int i : new int[]{BAY_X0, BAY_X1}) { // no way through to a room that is off (with both off it is a nook)
            for (int j = 1; j < DECK && !open(i) && (arcade || party); j++) {
                set(i, j, 28, WHITE);
                set(i, j, 29, WHITE);
            }
        }
        both(14, 4, 28, HANGING);
        for (int j = 1; j < DECK; j++) { // its two ways in are a rainbow's ends
            both(BAY_X0, j, 27, concrete(new String[]{"purple", "light_blue", "yellow", "pink"}[j - 1]));
            both(BAY_X0, j, 30, concrete(new String[]{"purple", "light_blue", "yellow", "pink"}[j - 1]));
        }
        // the feet of the rails over the two roads: where each road's picture hangs
        for (int i = 9; i <= 12; i++) {
            both(i, DECK + 1, BRIDGE_Z0, WHITE);
            both(i, DECK + 2, BRIDGE_Z0, FENCE);
            both(i, DECK, BRIDGE_Z0, i == 10 || i == 11 ? GOLD : WHITE);
        }
        both(9, 4, BRIDGE_Z0, stairs("smooth_quartz", "west", true));
        both(12, 4, BRIDGE_Z0, stairs("smooth_quartz", "east", true));
    }

    /** The north wall: the club's front door under the gallery, the Now playing board over it, a rose of sunrise glass. */
    private void northWall() {
        for (int j = 1; j <= 4; j++) {
            both(13, j, 0, j == 4 ? GOLD : j == 1 ? CHISELED : PILLAR);
            both(14, j, 0, j == 4 ? WARM : ClubhousePlanner.log("y"));
            both(15, j, 0, j == 4 ? GOLD : j == 2 ? "minecraft:waxed_copper_block" : OAK);
        }
        for (int i = 9; i <= 11; i++) {
            for (int j = 2; j <= 4; j++) {
                both(i, j, 0, j == 4 ? glass("light_blue") : CLEAR);
            }
        }
        for (int i = 3; i <= 6; i++) { // a window at the end of the bar, and of the dining room
            for (int j = 2; j <= 4; j++) {
                both(i, j, 0, j == 4 ? glass("light_blue") : CLEAR);
            }
        }
        panel(8, 23, PLAYING_Y, PLAYING_Y + 4, 0, DEEP);
        for (int i = 3; i <= 28; i++) {
            for (int j = 13; j < vault(i); j++) {
                double r = Math.hypot(off(i), j - 12.4);
                if (r < 11.4) {
                    set(i, j, 0, r < 2 ? glass("yellow") : r < 3.8 ? glass("orange") : r < 5.6 ? glass("pink") : r < 7.4
                            ? glass("magenta") : r < 9.2 ? glass("purple") : r < 10.4 ? glass("light_blue") : GOLD);
                }
            }
        }
    }

    /** The south wall: the two archways, the balconies into both rooms, the skywalk's gate in its sunrise, the results. */
    private void southWall() {
        int k = 31;
        for (int i = 1; i <= 15; i++) { // the sunrise round the gate, all of it whole blocks: a room is behind it
            for (int j = DECK + 1; j <= 13; j++) {
                double r = Math.hypot(off(i), j - 6.2);
                String s = r < 4.4 ? WARM : r < 5.3 ? concrete("yellow") : r < 6.2 ? concrete("orange") : r < 7.1
                        ? concrete("pink") : r < 8 ? concrete("magenta") : r < 8.9 ? concrete("purple") : null;
                if (s != null) {
                    both(i, j, k, s);
                }
            }
        }
        for (int i = 5; i <= 13; i++) {
            both(i, DECK, k, WHITE);
        }
        if (arcade) {
            wayIn(true);
        }
        if (party) {
            wayIn(false);
        }
        for (int i = 14; i <= 17 && arcade && party; i++) { // the gate: the skywalk needs both rooms under it
            for (int j = DECK + 1; j <= 9; j++) {
                set(i, j, k, j < 9 || i == 15 || i == 16 ? ClubhousePlanner.AIR
                        : stairs("smooth_quartz", i == 14 ? "west" : "east", true));
            }
            set(i, DECK, k, KidsWing.ROAD[i - 14]);
        }
        panel(10, 21, RESULTS_Y, RESULTS_Y + 4, k, DEEP);
        // deep blue hangings either side, a gold star on each
        for (int i = 3; i <= 6; i++) {
            for (int j = 11; j <= 17; j++) {
                both(i, j, k, j == 17 ? GOLD : j == 11 && (i == 3 || i == 6) ? WHITE : VELVET);
            }
        }
        for (int[] star : new int[][]{{4, 14}, {5, 14}, {4, 15}, {5, 15}, {4, 13}, {5, 13}, {3, 14}, {6, 14}}) {
            both(star[0], star[1], k, star[1] == 14 && star[0] >= 4 && star[0] <= 5 ? WARM : GOLD);
        }
    }

    /** One room's archway between its lit jambs, its road through it, and the balcony over it. */
    private void wayIn(boolean west) {
        int k = 31;
        String[] jamb = west ? new String[]{PINKLAMP, concrete("magenta"), GREENLAMP, concrete("purple")}
                : new String[]{WARM, concrete("orange"), WARM, concrete("pink")};
        for (int j = 1; j <= ARCH_H; j++) {
            for (int m = ARCH_ARCADE_X0; m < ARCH_ARCADE_X0 + ARCH_W; m++) {
                boolean shoulder = j == ARCH_H && (m == ARCH_ARCADE_X0 || m == ARCH_ARCADE_X0 + ARCH_W - 1);
                half(west, m, j, k, shoulder ? stairs("smooth_quartz", m == ARCH_ARCADE_X0 ? "west" : "east", true)
                        : j == 1 && m >= 9 && m <= 11 ? west ? ClubhousePlanner.PATH_ARCADE : ClubhousePlanner.PATH_TROPHY
                        : ClubhousePlanner.AIR);
            }
            half(west, ARCH_ARCADE_X0 - 1, j, k, jamb[j - 1]);
            half(west, ARCH_ARCADE_X0 + ARCH_W, j, k, jamb[j - 1]);
        }
        for (int j = DECK + 1; j <= 9; j++) {
            for (int m = BALCONY_X0; m <= BALCONY_X1; m++) {
                boolean end = m == BALCONY_X0 || m == BALCONY_X1;
                half(west, m, j, k, j == DECK + 1 ? FENCE : j == 9 && end ? stairs("smooth_quartz",
                        m == BALCONY_X0 ? "west" : "east", true) : ClubhousePlanner.AIR);
            }
            half(west, BALCONY_X0 - 1, j, k, j == 9 ? GOLD : PILLAR);
            half(west, BALCONY_X1 + 1, j, k, j == 9 ? GOLD : PILLAR);
        }
    }

    /** A block of the west half, or its mirror image in the east half. */
    private void half(boolean west, int i, int j, int k, String s) {
        set(west ? i : 31 - i, j, k, west ? s : flip(s));
    }

    // ---- the 19th Hole: the bar, the fireside, the putting green ------------------------------------------

    private void bar() {
        for (int k = 1; k <= 24; k++) { // green panels between dark posts
            for (int j = 1; j < DECK; j++) {
                set(0, j, k, j == 1 ? OAK : k % 5 == 1 ? ClubhousePlanner.log("y") : j == 4 ? ClubhousePlanner.log("z") : GREENWALL);
            }
        }
        for (int r = 0; r < SUNSET.length; r++) { // between the fire and the green, a framed picture in the wall
            for (int c = 0; c < 4; c++) {
                char p = SUNSET[r].charAt(c);
                set(0, 4 - r, 21 - c, p == 's' ? WARM : concrete(p == 'o' ? "orange" : p == 'p' ? "pink" : p == 'y' ? "yellow"
                        : "blue"));
            }
        }
        for (int j = 2; j <= 4; j++) {
            set(0, j, 17, GOLD);
            set(0, j, 22, GOLD);
        }
        for (int k = 2; k <= 10; k++) {
            set(1, 1, k, ClubhousePlanner.barrel("east"));
            set(1, 2, k, ClubhousePlanner.shelf("east"));
            set(1, 3, k, ClubhousePlanner.shelf("east"));
            set(1, 4, k, k % 2 == 0 ? WARM : GOLD);
        }
        for (int k = BAR_Z0; k <= BAR_Z1; k++) { // open at both ends: a child walks round behind it to the bottles
            set(4, 1, k, k == BAR_Z0 || k == BAR_Z1 ? GOLD : WHITE);
        }
        for (int[] stool : ClubhousePlanner.BAR_STOOLS) {
            b.seat(stool[0], 1, stool[1], ClubhousePlanner.STOOL, "RED");
        }
        set(4, 2, BAR_Z1, ClubhousePlanner.BREWING);
        set(4, 4, 4, HANGING);
        set(4, 4, 7, HANGING);
        for (int k = 2; k <= 10; k++) {
            set(2, 1, k, carpet("green"));
            set(3, 1, k, carpet("green"));
        }
    }

    private void fireside() {
        int z0 = CHIMNEY_Z0;
        int z1 = CHIMNEY_Z1;
        int mid = (z0 + z1) / 2;
        for (int k = z0; k <= z1; k++) {
            boolean post = k == z0 || k == z1;
            for (int j = 1; j <= 4; j++) { // a white chimney with a gold star's light over its mantel
                set(1, j, k, j == 4 ? post ? CHISELED : k == mid ? WARM : GOLD : WHITE);
            }
            set(2, 1, k, post ? CHISELED : FIRE_GLASS);
            set(2, 2, k, post ? PILLAR : FIRE_GLASS); // two high: nobody small hops in to the fire
            set(2, 3, k, ClubhousePlanner.LEDGE);
            if (!post) {
                set(1, 1, k, ClubhousePlanner.FIRE);
                set(1, 2, k, ClubhousePlanner.AIR);
                set(0, 2, k, "minecraft:bricks");
                set(0, 1, k, "minecraft:bricks");
            }
        }
        set(2, 4, z0, ClubhousePlanner.CANDLES);
        set(2, 4, z1, ClubhousePlanner.CANDLES);
        for (int i = 3; i <= 6; i++) {
            for (int k = z0 - 1; k <= z1 + 1; k++) {
                boolean rim = i == 6 || k == z0 - 1 || k == z1 + 1;
                set(i, 1, k, carpet(rim ? "yellow" : "red"));
            }
        }
        chair(5, 1, z0, "east", "BROWN");
        chair(5, 1, z1, "east", "BROWN");
        set(4, 1, mid, ClubhousePlanner.STOOL);
    }

    private void chair(int i, int j, int k, String facing, String colour) {
        if (j > DECK) { // its thin arms stand on the gallery itself: no wool to show in the ceiling below
            set(i, j, k - 1, ClubhousePlanner.AIR);
            set(i, j, k + 1, ClubhousePlanner.AIR);
        }
        ClubhousePlanner.armchair(b, i, j, k, facing, colour);
    }

    /** The putting green: moss with a lime edge, painted hills behind it, the cup with its lit pole. */
    private void golf() {
        for (int i = 1; i <= 6; i++) {
            for (int k = 24; k <= 29; k++) {
                set(i, 1, k, i == 6 || k == 24 || k == 29 ? carpet("lime") : ClubhousePlanner.GREEN);
            }
        }
        for (int n = 0; n < 13; n++) {
            for (int j = 1; j <= 4; j++) {
                char c = VIEW[4 - j].charAt(n);
                set(n < 6 ? 6 - n : 0, j, n < 6 ? CORNER_Z : 35 - n, c == 'y' ? WARM : wool(c == 'w' ? "white" : c == 't' ? "brown"
                        : c == 'l' ? "lime" : c == 'g' ? "green" : "light_blue"));
            }
        }
        for (int i = 2; i <= 7; i++) { // the sky goes on over it (upstairs a carpet lies on it)
            for (int k = 24; k <= 30; k++) {
                if (get(i, DECK, k).equals(WHITE)) {
                    set(i, DECK, k, i == 3 && k == 25 || i == 4 && k == 29 ? WARM : wool((i + 2 * k) % 7 < 2 ? "white" : "light_blue"));
                }
            }
        }
        for (int[] sand : new int[][]{{5, 26}, {5, 27}, {6, 27}, {6, 26}}) { // a bunker
            set(sand[0], 1, sand[1], ClubhousePlanner.AIR);
            set(sand[0], 0, sand[1], "minecraft:smooth_sandstone");
        }
        set(3, 0, 24, LAMP);
        set(3, 0, 29, LAMP);
        int cx = GREEN_CUP_X;
        int cz = GREEN_CUP_Z;
        set(cx, 0, cz, ClubhousePlanner.CUP);
        set(cx, 1, cz, ClubhousePlanner.POLE);
        set(cx, 2, cz, ClubhousePlanner.POLE);
        set(1, 1, 23, ClubhousePlanner.PLANTER);
        set(1, 2, 23, ClubhousePlanner.SHRUB);
    }

    // ---- the dining room, the Rose Corner ----------------------------------------------------------------

    private void dining() {
        for (int k = 2; k <= 20; k++) { // a row of windows over the tables
            for (int j = 2; j <= 4; j++) {
                boolean post = k % 5 == 2;
                set(31, j, k, post ? PILLAR : j == 4 ? glass("light_blue") : CLEAR);
            }
        }
        for (int i = 25; i <= 30; i++) {
            for (int k = 2; k <= 15; k++) {
                set(i, 1, k, carpet(i == 25 || k == 2 || k == 15 ? "yellow" : "red"));
            }
        }
        for (int z0 : FEAST_Z0) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 5; dz++) {
                    set(FEAST_X0 + dx, 1, z0 + dz, ClubhousePlanner.CLOTH);
                }
            }
            for (int dz = 0; dz < 5; dz++) {
                set(FEAST_X0 + 1, 2, z0 + dz, dz % 2 == 0 ? ClubhousePlanner.CANDLES : carpet("red"));
            }
            set(FEAST_X0 + 1, 2, z0 + 2, ClubhousePlanner.FLOWERS);
            for (int dz = 0; dz < 5; dz += 2) {
                b.seat(FEAST_X0 - 1, 1, z0 + dz, ClubhousePlanner.chair("west"), "GREEN");
                b.seat(FEAST_X0 + 3, 1, z0 + dz, ClubhousePlanner.chair("east"), "GREEN");
            }
            set(FEAST_X0 + 1, 4, z0 + 1, HANGING);
            set(FEAST_X0 + 1, 4, z0 + 3, HANGING);
        }
        // the Feast Pot's own table
        int px = POT_X;
        int pz = POT_Z;
        for (int i = px - 1; i <= px + 1; i++) {
            for (int k = pz - 1; k <= pz + 1; k++) {
                set(i, 1, k, ClubhousePlanner.CLOTH);
            }
        }
        b.seat(px, 1, pz + 2, ClubhousePlanner.chair("south"), "GREEN");
        b.seat(px + 2, 1, pz, ClubhousePlanner.chair("east"), "GREEN");
        set(px, 4, pz, HANGING);
    }

    /** The Rose Corner by the way to the Party Room: the dress-up mirror between velvet, the jukebox in its lit wall. */
    private void roseCorner() {
        int z = JUKEBOX_Z;
        for (int i = 24; i <= 30; i++) {
            for (int k = 23; k <= 30; k++) {
                set(i, 0, k, (i + k) % 2 == 0 ? "minecraft:cherry_planks" : WHITE);
            }
        }
        for (int k = 22; k <= 30; k++) {
            for (int j = 1; j <= 4; j++) {
                set(31, j, k, j == 1 ? CHISELED : k % 2 == 0 ? wool("pink") : wool("white"));
            }
        }
        for (int k = z - 2; k <= z + 2; k++) {
            for (int j = 1; j <= 4; j++) {
                String[] c = {concrete("magenta"), concrete("purple"), concrete("pink")};
                set(30, j, k, j == 4 ? PINKLAMP : c[Math.abs(k - z)]);
            }
        }
        set(30, 1, z, ClubhousePlanner.JUKEBOX);
        set(30, 2, z, WARM);
        set(30, 1, z - 1, ClubhousePlanner.shelf("west"));
        set(30, 1, z + 1, ClubhousePlanner.shelf("west"));
        for (int j = 1; j <= 4; j++) { // the mirror's alcove
            set(25, j, CORNER_Z, j == 4 ? PINKLAMP : wool("magenta"));
            set(26, j, CORNER_Z, j == 4 ? PINKLAMP : wool("magenta"));
            set(27, j, CORNER_Z, j == 4 ? GOLD : PILLAR);
            set(28, j, CORNER_Z, concrete("pink"));
            set(29, j, CORNER_Z, WHITE);
            set(30, j, CORNER_Z, concrete("pink"));
        }
        for (int i = 25; i <= 28; i++) {
            for (int k = z - 2; k < CORNER_Z; k++) {
                set(i, 1, k, carpet(i == 25 || i == 28 || k == z - 2 ? "white" : "pink"));
            }
        }
        b.seat(28, 1, z - 2, slab("cherry", false), "PINK", -90f); // low, either side: nothing hides the jukebox
        b.seat(28, 1, z + 2, slab("cherry", false), "MAGENTA", -90f);
        set(27, 3, z, light(15)); // a lamp nobody sees
        for (int i = 24; i <= 29; i++) { // its own ceiling (upstairs a carpet lies on it)
            for (int k = 23; k <= 30; k++) {
                if (get(i, DECK, k).equals(WHITE)) {
                    boolean lamp = (i == 25 || i == 28) && (k == 25 || k == 29);
                    set(i, DECK, k, lamp ? PINKLAMP : i == 24 || i == 29 || k == 23 || k == 30 ? wool("pink") : WHITE);
                }
            }
        }
        for (int[] at : new int[][]{{30, 4, 29}, {29, 4, 29}, {30, 4, 23}, {29, 4, 23}}) {
            set(at[0], at[1], at[2], BLOSSOM); // a cherry tree's branches in its two corners
        }
        set(24, 1, CORNER_Z, ClubhousePlanner.PLANTER); // beside the way in, in the recess of the archway's jamb
        set(24, 2, CORNER_Z, "minecraft:potted_cherry_sapling");
    }

    // ---- upstairs ----------------------------------------------------------------------------------------

    /** The library: bookcases of three shelves between white posts under the My stats board, reading chairs. */
    private void library() {
        int[][] cases = {{2, 6}, {9, 12}, {14, 17}, {19, 23}};
        for (int[] c : cases) {
            for (int k = c[0]; k <= c[1]; k++) {
                for (int j = 6; j <= 8; j++) {
                    set(1, j, k, BOOKS);
                }
            }
        }
        for (int k : new int[]{8, 13, 18}) {
            set(1, 6, k, CHISELED);
            set(1, 7, k, PILLAR);
            set(1, 8, k, GOLD);
        }
        sidePanel(0, 8, 23, SIDE_BOARD_Y, SIDE_BOARD_Y + 4, DEEP);
        chair(3, 6, 10, "west", "BLUE");
        chair(3, 6, 15, "west", "BLUE");
        for (int k = 26; k <= 28; k++) {
            set(1, 6, k, BOOKS);
        }
        for (int i = 3; i <= 6; i++) { // the readers' blue rug, a lamp between their chairs
            for (int k = 9; k <= 16; k++) {
                if (get(i, 6, k).endsWith("_carpet")) {
                    set(i, 6, k, carpet(i == 6 || k == 9 || k == 16 ? "light_blue" : "blue"));
                }
            }
        }
        for (int[] at : new int[][]{{3, 12}, {3, 13}}) {
            set(at[0], 6, at[1], CHISELED);
        }
        set(3, 7, 12, STANDING);
        set(3, 7, 13, ClubhousePlanner.FLOWERS);
        for (int i = 2; i <= 4; i++) { // the corner's bookcase (behind it: the Arcade Room's own wall)
            for (int j = 6; j <= 9; j++) {
                set(i, j, CORNER_Z, j < 9 ? BOOKS : OAK);
            }
        }
        set(2, 10, CORNER_Z, ClubhousePlanner.FLOWERS);
        set(4, 10, CORNER_Z, ClubhousePlanner.CANDLES);
        for (int k : new int[]{10, 15, 21}) { // green on the bookcases' tops, and candles
            set(1, 9, k, ClubhousePlanner.FLOWERS);
            set(1, 9, k + 1, ClubhousePlanner.CANDLES);
        }
    }

    /** The Trophy Gallery: the eight records in a lit blue case under the All-time records board; the tea table. */
    private void trophies() {
        sidePanel(31, 8, 23, SIDE_BOARD_Y, SIDE_BOARD_Y + 4, DEEP);
        for (int k = 8; k <= 24; k++) {
            boolean frame = k % 2 == 1 && k >= 9 && k <= 23;
            set(30, 6, k, k == 8 || k == 24 ? CHISELED : frame ? "minecraft:lapis_block" : CHISELED);
            set(31, 7, k, frame ? DEEP : WHITE);
            set(31, 8, k, frame ? DEEP : WHITE);
            if (!frame) {
                set(30, 7, k, k == 8 || k == 24 ? ClubhousePlanner.AIR : PILLAR);
                set(30, 8, k, k == 8 || k == 24 ? ClubhousePlanner.AIR : GOLD);
            } else {
                set(30, 8, k, WARM);
            }
        }
        for (int i = 27; i <= 29; i++) { // a gold star in its corner (behind it: the Party Room's own wall)
            for (int j = 6; j <= 9; j++) {
                set(i, j, CORNER_Z, j == 6 ? OAK : j == 9 ? GOLD : i == 28 && j == 8 ? WARM : DEEP);
            }
        }
        set(28, 10, CORNER_Z, ClubhousePlanner.FLOWERS);
        int x = TEA[0];
        int z = TEA[1];
        for (int i = x - 2; i <= x + 2; i++) {
            for (int k = z - 2; k <= z + 2; k++) {
                double r = Math.hypot(i - x, k - z);
                set(i, 6, k, carpet(r < 2.4 ? "pink" : "white"));
            }
        }
        set(x, 6, z, "minecraft:cherry_fence");
        set(x, 7, z, carpet("white"));
        b.seat(x - 1, 6, z, stairs("cherry", "west", false), "PINK");
        b.seat(x + 1, 6, z, stairs("cherry", "east", false), "PINK");
        b.seat(x, 6, z - 1, stairs("cherry", "north", false), "PINK");
        b.seat(x, 6, z + 1, stairs("cherry", "south", false), "PINK");
    }

    private void chandeliers() {
        for (int k : new int[]{7, 18}) {
            int h = 17; // over the line from any place to the results board
            for (int j = h + 1; j <= 21; j++) {
                if (get(15, j, k).equals(ClubhousePlanner.AIR)) {
                    both(15, j, k, CHAIN);
                }
            }
            for (int d = 0; d <= 1; d++) {
                both(15, h, k + d, d == 0 ? GOLD : WARM);
            }
            int[][] ring = {{14, 0}, {13, 0}, {13, 1}, {14, 1}, {15, -1}, {15, -2}, {15, 2}, {15, 3}, {14, -1}, {14, 2}};
            for (int[] r : ring) {
                both(r[0], h, k + r[1], FENCE);
            }
            for (int[] r : new int[][]{{13, 0}, {13, 1}, {15, -2}, {15, 3}, {14, -1}, {14, 2}}) {
                both(r[0], h - 1, k + r[1], HANGING);
                both(r[0], h + 1, k + r[1], ClubhousePlanner.CANDLES);
            }
        }
    }

    /** Flowering green over the galleries' edge. */
    private void greens() {
        for (int k : new int[]{5, 6, 9, 10, 14, 15}) {
            set(22, DECK, k, LEAVES);
            if (k % 2 == 1 || k == 10) {
                set(22, DECK - 1, k, LEAVES);
            }
            if (k != 14 && k != 15) { // there the bar's picture hangs: barSign
                set(9, DECK, k, LEAVES);
                if (k % 2 == 1) {
                    set(9, DECK - 1, k, LEAVES);
                }
            }
        }
        for (int i : new int[]{9, 10, 14, 15}) {
            both(i, DECK, 4, LEAVES);
        }
        both(9, 1, 1, ClubhousePlanner.PLANTER);
        both(9, 2, 1, ClubhousePlanner.SHRUB);
        both(12, 1, 1, ClubhousePlanner.PLANTER);
        both(12, 2, 1, ClubhousePlanner.SHRUB);
    }

    // ---- the places -------------------------------------------------------------------------------------

    static List<int[]> feastCells(Box box) {
        List<int[]> out = new ArrayList<>();
        for (int n = 0; n < 20; n++) {
            int m = n / 2;
            out.add(new int[]{box.minX() + FEAST_X0 + (m / 5 == 0 ? 0 : 2), box.minY() + 2,
                    box.minZ() + FEAST_Z0[n % 2] + m % 5});
        }
        return out;
    }

    /** The feast line, over the gap between the two tables, to the hall. */
    static WallBoards.Wall feastLine(Box box) {
        return new WallBoards.Wall(box.minX() + 24.2, box.minY() + 3.35, box.minZ() + 9.0, WallBoards.turn(90f),
                ClubhousePlanner.FEAST_LINE_SCALE, ClubhousePlanner.FEAST_LINE_WIDTH);
    }

    /** The results board, on the south wall over the gate: the first thing over the arrivals' heads. */
    static ClubhouseSite.Spot results(Box box) {
        return new ClubhouseSite.Spot(box.minX() + 16.0, box.minY() + 17.0, box.minZ() + 30.9, 180f);
    }

    /**
     * Where "Photo time!" stands in a house whose trophy hall is switched off: on the star in the middle of the hall,
     * 1st in its middle, facing the arrivals.
     */
    static List<ClubhouseSite.Spot> podium(Box box) {
        List<ClubhouseSite.Spot> out = new ArrayList<>();
        for (double x : new double[]{16.0, 13.5, 18.5}) {
            out.add(new ClubhouseSite.Spot(box.minX() + x, box.minY() + 1, box.minZ() + 17.0, 180f));
        }
        return out;
    }

    /** What is walked upstairs outside the hall: the two balconies over the archways, the gate and the skywalk behind it. */
    static List<Box> upperWays(Box box, ClubhousePlanner.Rooms rooms) {
        List<Box> out = new ArrayList<>();
        int y = box.minY() + DECK + 1;
        int z = box.minZ() + ClubhousePlanner.MAIN_Z - 1;
        if (rooms.arcade()) {
            out.add(new Box(box.minX() + BALCONY_X0, y, z, box.minX() + BALCONY_X1, y + 3, z));
        }
        if (rooms.trophy()) {
            out.add(new Box(box.minX() + 31 - BALCONY_X1, y, z, box.minX() + 31 - BALCONY_X0, y + 3, z));
        }
        if (rooms.arcade() && rooms.trophy()) {
            out.add(KidsWing.walk(box));
        } else if (rooms.arcade() || rooms.trophy()) { // no skywalk: the room is as high there as everywhere
            int x = box.minX() + (rooms.arcade() ? KidsWing.SKY_X0 : 17);
            out.add(new Box(x, box.minY() + KidsWing.LOW_TOP + 1, z + 1, x + 1, box.minY() + KidsWing.TOP,
                    box.minZ() + ClubhousePlanner.z1(box)));
        }
        return out;
    }

    /** The wall the toy castle stands against, at the back of its niche. */
    static ClubMirrorSpot.Spot toyWall(Box box) {
        return new ClubMirrorSpot.Spot(box.minX() + 16, box.minY() + 1.0, box.minZ() + BAY_Z0 + 2, 0, -1);
    }

    /** The dress-up mirror's wall, between its velvet hangings in the Rose Corner. */
    static ClubMirrorSpot.Spot mirrorWall(Box box) {
        return new ClubMirrorSpot.Spot(box.minX() + 26.0, box.minY() + 1.0, box.minZ() + CORNER_Z, 0, -1);
    }

    /** The toy castle's niche and the step before it. */
    static Box toyNiche(Box box) {
        return new Box(box.minX() + 14, box.minY() + 1, box.minZ() + BAY_Z0 - 1, box.minX() + 17, box.minY() + 4,
                box.minZ() + BAY_Z0 + 1);
    }

    /**
     * Where the bar's picture (a bottle, {@link WaySigns}) hangs: its middle, at the west gallery's edge down the hall,
     * turned to the arrivals, who all look south: beside the joystick, over the way in to the bar and the fire.
     */
    static ClubhousePlanner.Place3 barSign(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + 9.7, box.minY() + 5.3, box.minZ() + 14.9, -135f);
    }

    /**
     * Where the Rose Corner's picture (a dress) hangs: over its way in, by the road to the Party Room, turned halfway to
     * the arrivals so they see more than its edge.
     */
    static ClubhousePlanner.Place3 roseSign(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + 22.54, box.minY() + 4.9, box.minZ() + 22.4, 135f);
    }

    /** The road's picture: on the bridge over it, facing whoever arrives. */
    static ClubhousePlanner.Place3 sign(Box box, boolean arcade) {
        return new ClubhousePlanner.Place3(box.minX() + (arcade ? 11.0 : 21.0), box.minY() + 6.1, box.minZ() + BRIDGE_Z0 - 0.6,
                180f);
    }
}
