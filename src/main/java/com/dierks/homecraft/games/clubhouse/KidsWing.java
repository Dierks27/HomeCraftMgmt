package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.List;
import java.util.Map;

/**
 * The children's two rooms in a tall box, nine blocks high, with the skywalk between and over them: a rainbow road at
 * the galleries' height from the hall's sunrise gate to the back wall, the Arcade Room below on one hand, the Party Room
 * and the Mini World on the other, and a slide from it down into the ball pit. The ground rooms' machines, tables and
 * toys are the planner's ({@link ClubhousePlanner}), those that moved at the places here. With only one of the two rooms
 * switched on there is no skywalk, and that room's wall to the other half is whole.
 */
final class KidsWing extends RoomWords {

    static final int TOP = 9;
    static final int CEILING = 10;
    static final int SKY_X0 = 13;
    static final int SKY_X1 = 18;
    static final int[] SLIDE_Z = {53, 54};
    /** The colours the road starts in at its gate (its stripes run on from them). */
    static final String[] ROAD = {concrete("red"), concrete("yellow"), concrete("lime"), concrete("light_blue")};
    /** The highest row a room under the skywalk's floor: the rooms' sides there are four high. */
    static final int LOW_TOP = 4;
    /** The ball pit under the slide's foot (its walls' columns, its gap, its lights' columns: the outer two, the middle). */
    static final int PIT_X0 = 2;
    static final int PIT_X1 = 8;
    static final int PIT_GAP_X = 5;
    /** The thirteenth cabinet's place: the west wall's south end is the pit's here. */
    static final int[] LAST_CABINET = {14, 54, 90};
    /** The Mini World's front door, under the giant toadstool, and the shrink-bottle stand beside it. */
    static final int[] MINI_DOOR = {22, ClubhousePlanner.MINI_Z0};
    static final int[] STAND = {19, ClubhousePlanner.MAIN_Z + 10};
    /** The balloon bunches (the two by the Mini World's door stand clear of the toadstool) and the strings of bunting. */
    static final double[][] BALLOONS = {{17.6, ClubhousePlanner.MAIN_Z + 0.6}, {25.4, ClubhousePlanner.MAIN_Z + 9.6},
            {20.8, ClubhousePlanner.MAIN_Z + 10.5}, {20.6, ClubhousePlanner.MAIN_Z + 25.6},
            {30.3, ClubhousePlanner.MAIN_Z + 25.4}};
    static final double[][] BUNTING = {{ClubhousePlanner.MAIN_Z + 7.5, 19, 31}, {ClubhousePlanner.MAIN_Z + 14.5, 19, 27},
            {ClubhousePlanner.MAIN_Z + 26.5, 19, 31}};
    static final String BLACK = concrete("black");
    static final String PURPLE = concrete("purple");
    static final String SKY = concrete("light_blue");
    static final String CLOUD = concrete("white");
    static final String RAIL = "minecraft:cherry_fence";

    /** Whether the other side room is built too: then the skywalk runs between them. */
    private final boolean walk;

    private KidsWing(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        super(b);
        this.walk = rooms.arcade() && rooms.trophy();
    }

    /** What of the wing is switched on: the Arcade Room, the Party Room, and with both the skywalk. */
    static void build(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        KidsWing w = new KidsWing(b, rooms);
        if (rooms.arcade()) {
            w.arcade();
        }
        if (rooms.trophy()) {
            w.party();
        }
        if (w.walk) {
            w.skywalk();
        }
    }

    /** The Arcade Room alone, the Party Room alone: for their seats' cushions. */
    static void arcadeOnly(ClubhousePlanner.Builder b) {
        new KidsWing(b, ClubhousePlanner.Rooms.BOTH).arcade();
    }

    static void partyOnly(ClubhousePlanner.Builder b) {
        new KidsWing(b, ClubhousePlanner.Rooms.BOTH).party();
    }

    /** Pictures in lamps, six high (the top row first): a ghost, a heart, a star, an invader, a mushroom. */
    private static final String[][] ART = {
            {".###.", "#####", "#o#o#", "#####", "#####", "#.#.#"},
            {".....", ".#.#.", "##o##", "#ooo#", ".#o#.", "..#.."},
            {"..#..", "..#..", "##o##", ".#o#.", ".###.", "#...#"},
            {"#...#", ".###.", "#o#o#", "#####", ".#.#.", "#...#"},
            {".###.", "##o##", "#o#o#", "#####", ".www.", ".www."}};
    private static final String[] INK = {concrete("cyan"), concrete("pink"), concrete("yellow"),
            concrete("lime"), concrete("red")};
    private static final String[] GLOW = {LAMP, PINKLAMP, WARM, GREENLAMP, PINKLAMP};

    private void arcade() {
        for (int k = 32; k <= 63; k++) {
            for (int i = 0; i <= 15; i++) {
                boolean end = k == 63;
                boolean wall = i == 0 || i == 15 || end;
                set(i, CEILING, k, ceiling(i, k));
                if (!wall) {
                    set(i, 0, k, floor(i, k));
                    continue;
                }
                int along = end ? i : k;
                for (int j = 0; j <= (i == 15 && !end && walk ? LOW_TOP : TOP); j++) {
                    String s = j == 0 ? BLACK : j == 1 ? PURPLE : along % 3 == 0 && j < 4 && i != 0 ? neon(along / 3) : j == 4 && !end ? BLACK
                            : j == TOP ? neon(along / 4) : j == 3 && i == 0 ? PURPLE : BLACK;
                    set(i, j, k, s);
                }
            }
        }
        // lamp pictures on the long wall, one after the other
        for (int n = 0; n < 5; n++) {
            art(0, 33 + n * 6, n, true);
        }
        lives();
        booths();
        northWall();
        pitWall();
        machines();
        lamps(1, 14);
    }

    /** Behind each cabinet place, in the places' order: its own colour of wall, none like its neighbour's or its machine's. */
    private static final String[] BOOTH = {"light_blue", "yellow", "purple", "magenta", "yellow", "light_blue", "orange",
            "orange", "lime", "magenta", "cyan", "light_blue", "orange"};

    /**
     * A booth for every cabinet: the wall behind it, three wide and three high, in a colour of its own with a lamp over the
     * machine, so each stands out and is found again ("the pink one"). In the wall only: nothing before a machine moves.
     */
    private void booths() {
        List<ClubhousePlanner.Place3> all = ClubhousePlanner.cabinets(b.box);
        for (int n = 0; n < all.size(); n++) {
            int i = all.get(n).yaw() > 0 ? 15 : 0;
            int k0 = (int) Math.floor(all.get(n).z()) - b.box.minZ();
            for (int k = k0 - 1; k <= k0 + 1; k++) {
                for (int j = 1; j <= 3; j++) {
                    set(i, j, k, j == 3 && k == k0 ? neon(n) : concrete(BOOTH[n]));
                }
                if (i == 15) {
                    set(i, 4, k, k == k0 ? concrete(BOOTH[n]) : BLACK);
                }
            }
        }
    }

    /** A rocket in lamps, four wide, for the wall beside the archway (the top row first). */
    private static final String[] ROCKET = {".rr.", ".ww.", ".oo.", "rwwr", "rwwr", ".yy."};

    /**
     * The room's own north wall beside its archway, black and neon as the others, with a rocket on it (its hall side is the
     * putting green's painted view: {@link GrandHall#CORNER_Z}).
     */
    private void northWall() {
        for (int i = 1; i <= 13; i++) {
            for (int j = 1; j <= (i <= 4 ? TOP : i <= 6 ? GrandHall.DECK : 0); j++) {
                set(i, j, 31, j == 1 || j == 3 ? PURPLE : j == 2 && i % 3 == 0 ? neon(i / 3) : j == TOP ? neon(i / 4) : BLACK);
            }
            if (i >= 5) {
                set(i, GrandHall.DECK, 31, i % 2 == 1 ? PURPLE : neon(i / 2));
            }
        }
        for (int r = 0; r < ROCKET.length; r++) {
            for (int c = 0; c < 4; c++) {
                char p = ROCKET[r].charAt(c);
                if (p != '.') {
                    set(1 + c, TOP - r, 31, p == 'r' ? concrete("red") : p == 'w' ? CLOUD : p == 'o' ? concrete("cyan") : WARM);
                }
            }
        }
    }

    /** The long wall's south end: a rainbow with lamps behind the ball pit, pink and yellow behind the bean bags. */
    private void pitWall() {
        for (int k = 50; k <= 62; k++) {
            for (int j = 1; j <= 3; j++) {
                boolean lamp = j == 3 && (k == 51 || k == 53 || k == 55 || k == 59);
                set(0, j, k, lamp ? neon(k) : k <= 56 ? RAINBOW[Math.min(k - 50, 5)] : concrete(k == 58 || k == 60
                        ? "yellow" : k == 57 || k == 61 ? "magenta" : k == 59 ? "pink" : "purple"));
            }
        }
    }

    /** Three hearts on the back wall over the prize stall: every game starts with three. */
    private void lives() {
        String[] heart = {"#.#", "#o#", ".#."};
        for (int n = 0; n < 3; n++) {
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    char p = heart[r].charAt(c);
                    if (p != '.') {
                        set(2 + n * 4 + c, 8 - r, 63, p == 'o' ? PINKLAMP : concrete(r == 0 ? "pink" : "red"));
                    }
                }
            }
        }
    }

    /** The machines on their mats, the prize stall, the claw machines, the kid race and the things to play with. */
    private void machines() {
        for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(b.box)) {
            set((int) Math.floor(c.x()) - b.box.minX(), 0, (int) Math.floor(c.z()) - b.box.minZ(), ClubhousePlanner.MAT);
        }
        for (int i = ClubhousePlanner.PRIZE_X0; i <= ClubhousePlanner.PRIZE_X1; i++) {
            set(i, 1, b.z1, concrete(i % 2 == 0 ? "magenta" : "yellow"));
            set(i, 2, b.z1, CLEAR);
            set(i, 4, b.z1, wool(i % 2 == 0 ? "red" : "white")); // the stall's awning
            set(i, 5, b.z1, neon(i));
        }
        for (int i : ClubhousePlanner.GROWN_CLAW_X) {
            set(i, 1, b.z1, ClubhousePlanner.CLAW);
            set(i, 2, b.z1, CLEAR);
            set(i, 3, b.z1, CLEAR);
            set(i, 4, b.z1, ClubhousePlanner.CLAW);
            set(i, 5, b.z1, "minecraft:shroomlight");
        }
        int n = 0;
        for (int k : ClubhousePlanner.GROWN_LAMP_Z) {
            for (int i : new int[]{4, 10}) {
                if (i > PIT_X1 && in(SLIDE_Z, k)) {
                    continue; // never in the way of whoever comes down the slide
                }
                set(i, ClubhousePlanner.SIDE_TOP, k, ClubhousePlanner.CHAIN);
                set(i, ClubhousePlanner.SIDE_TOP - 1, k, neon(n++));
            }
        }
        ClubhousePlanner.kidTable(b);
        ClubhousePlanner.playThings(b);
    }

    /** The dance floor, the trampoline, the garden path, the Mini World, the shrink-bottle stand, the stools. */
    private void toys() {
        ClubhousePlanner.danceFloor(b);
        ClubhousePlanner.trampoline(b);
        ClubhousePlanner.rug(b, ClubhousePlanner.GARDEN_X0, ClubhousePlanner.GARDEN_X1, ClubhousePlanner.MINI_Z0,
                ClubhousePlanner.GARDEN_Z1, ClubhousePlanner.PATH_TROPHY, 3);
        ClubhousePlanner.miniWorld(b);
        set(STAND[0], 1, STAND[1], ClubhousePlanner.shelf("north"));
        for (int[] l : ClubhousePlanner.PARTY_LAMPS) {
            set(l[0], ClubhousePlanner.SIDE_TOP, l[1], ClubhousePlanner.HANGING);
        }
        ClubhousePlanner.partyStools(b);
    }

    private void art(int at, int from, int n, boolean west) {
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 5; c++) {
                char p = ART[n][r].charAt(c);
                if (p == '.') {
                    continue;
                }
                String s = p == 'o' ? GLOW[n] : p == 'w' ? CLOUD : INK[n];
                set(at, TOP - r, from + 4 - c, s);
            }
        }
    }

    /** The kid race's table: purple and magenta by turns. */
    static String trackTable(int k) {
        return k % 2 == 0 ? PURPLE : concrete("magenta");
    }

    /** With nothing built upstairs, glass over the rooms' ceilings: nothing stands on it in the dark. */
    static void roof(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        for (int i = rooms.arcade() ? 0 : 16; i <= (rooms.trophy() ? 31 : 15); i++) {
            for (int k = ClubhousePlanner.MAIN_Z; k <= b.z1 + 1; k++) {
                b.set(i, CEILING + 1, k, CLEAR);
            }
        }
    }

    private static String ceiling(int i, int k) {
        boolean a = i % 4 == 3;
        boolean c = k % 4 == 1;
        if (k % 6 == 1 && i >= 1 && i <= 12) {
            return neon(k / 6); // bars of light across the whole room: what glows through its archway
        }
        return a && c ? neon(i / 4 + k / 4) : a || c ? PURPLE : BLACK;
    }

    private static String floor(int i, int k) {
        if (i >= 10 && i <= 11 && k % 3 == 2) {
            return neon(k / 3 + 1); // lit tiles down the lane from the archway to the prizes
        }
        int n = Math.floorMod(i * 5 + k * 3, 11);
        return n == 0 ? concrete("magenta") : n == 4 ? concrete("cyan") : n == 7 ? concrete("blue")
                : (i + k) % 2 == 0 ? BLACK : concrete("gray");
    }

    private void party() {
        for (int k = 32; k <= 63; k++) {
            for (int i = 16; i <= 31; i++) {
                boolean end = k == 63;
                boolean wall = i == 16 || i == 31 || end;
                set(i, CEILING, k, sky(i, k));
                if (!wall) {
                    set(i, 0, k, "minecraft:birch_planks");
                    continue;
                }
                for (int j = 0; j <= (i == 16 && !end && walk ? LOW_TOP : TOP); j++) {
                    set(i, j, k, end && i > 16 && i < 31 ? back(i, j) : side(i, k, j));
                }
            }
        }
        for (int i = 25; i <= 30; i++) { // the wall behind the trampoline (its hall side is behind GrandHall.CORNER_Z's)
            for (int j = 1; j <= (i < 27 ? GrandHall.DECK : TOP); j++) {
                set(i, j, 31, side(i, 31, j));
            }
        }
        for (int i = 19; i <= 24; i++) {
            set(i, GrandHall.DECK, 31, SKY); // and over the archway
        }
        toys();
        dollRoof();
        mousePaint();
        paint();
        toadstoolDoor();
        road();
        flowers();
        lamps(17, 30);
    }

    /** The yellow brick road from the Mini World's side door to its cave (x, z), so the way up to the cups is seen. */
    static final int[][] ROAD_AT = {{20, 53}, {21, 53}, {22, 53}, {23, 53}, {24, 53}, {25, 53}, {26, 53}, {26, 54}, {26, 55},
            {26, 56}, {26, 57}, {26, 58}, {26, 59}, {26, 60}, {26, 61}, {25, 61}, {24, 61}, {23, 61}};
    /** The cup over the cave's mouth is drawn at half an archway sign's size: a big one to whoever is small there. */
    static final float CUP_SIGN = 0.5f;

    /** The road, set in the floor, a lamp every third brick; and the cave's mouth in the trophy hall's blue and gold. */
    private void road() {
        for (int n = 0; n < ROAD_AT.length; n++) {
            set(ROAD_AT[n][0], 1, ROAD_AT[n][1], ClubhousePlanner.AIR);
            set(ROAD_AT[n][0], 0, ROAD_AT[n][1], n % 3 == 1 ? WARM : concrete(n % 3 == 0 ? "yellow" : "orange"));
        }
        for (int k = ClubhousePlanner.CAVE_Z - 1; k <= ClubhousePlanner.CAVE_Z + 1; k++) {
            set(ClubhousePlanner.CAVE_X1, 3, k, k == ClubhousePlanner.CAVE_Z ? GrandHall.DEEP : concrete("yellow"));
        }
    }

    /** The cups along the garden path are drawn at this size, under the skywalk's floor. */
    static final float PATH_CUP = 0.7f;

    /** The first cup, where the garden path leaves the dance floor: the way to the trophy hall begins here. */
    static ClubhousePlanner.Place3 pathCup(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + 18.0, box.minY() + 3.95, box.minZ() + ClubhousePlanner.MINI_Z0 + 0.5,
                180f);
    }

    /** The second, before the Mini World's side door, where its brick road begins, turned to whoever comes down the path. */
    static ClubhousePlanner.Place3 doorCup(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + 18.3, box.minY() + 3.95,
                box.minZ() + ClubhousePlanner.MINI_SIDE_DOOR[1] + 0.2, 155f);
    }

    /** Where the cup hangs over the cave's mouth, facing whoever comes down the road. */
    static ClubhousePlanner.Place3 cupSign(Box box) {
        return new ClubhousePlanner.Place3(box.minX() + ClubhousePlanner.CAVE_X1 + 1.4, box.minY() + 3.5,
                box.minZ() + ClubhousePlanner.CAVE_Z + 0.5, -90f);
    }

    /** The lamp flowers (x, z), each rising out of a hedge, and their petals' and lamps' colours. */
    private static final int[][] FLOWER_AT = {{21, 51}, {19, 57}, {19, 61}};
    private static final String[][] FLOWER = {{"pink", "ochre"}, {"yellow", "pearlescent"}, {"magenta", "ochre"}};

    /** Giant flowers with a lamp for a heart, open to the sky on a green stem three high; they stand in nobody's way. */
    private void flowers() {
        for (int n = 0; n < FLOWER_AT.length; n++) {
            int x = FLOWER_AT[n][0];
            int z = FLOWER_AT[n][1];
            for (int j = 1; j <= 3; j++) {
                set(x, j, z, "minecraft:bamboo_block[axis=y]");
            }
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                set(x + d[0], 4, z + d[1], concrete(FLOWER[n][0]));
            }
            set(x, 4, z, "minecraft:" + FLOWER[n][1] + "_froglight[axis=y]");
        }
    }

    /** The ceiling: a sky with clouds, a warm lamp in the middle of each. */
    private static String sky(int i, int k) {
        int ci = Math.floorMod(i - 17, 7);
        int ck = Math.floorMod(k - 33 + (i - 17) / 7 * 3, 6);
        boolean cloud = ck >= 2 && ck <= 3 && ci >= 1 && ci <= 5 || (ck == 1 || ck == 4) && ci >= 2 && ci <= 4;
        return ck == 2 && ci == 3 ? LAMP : cloud ? CLOUD : SKY;
    }

    private static double hill(int along) {
        return 2.4 + 1.1 * Math.sin(along * 0.55) + 0.6 * Math.sin(along * 0.23 + 1);
    }

    private static String side(int i, int k, int j) {
        int along = i == 16 || i == 31 ? k : i;
        double h = hill(along);
        if (j <= h) {
            return j <= h - 1.6 ? concrete("lime") : wool("lime"); // the near hill, the far one
        }
        int c = Math.floorMod(along * 1, 9);
        boolean cloud = j == 7 && c >= 1 && c <= 5 || j == 8 && c >= 2 && c <= 4;
        return cloud ? CLOUD : SKY;
    }

    /** The back wall: a whole rainbow over the hills. */
    private static String back(int i, int j) {
        double r = Math.hypot(i - 23.5, j - 1.0);
        int n = (int) Math.floor(8.6 - r);
        boolean hill = j <= hill(i) - 0.8;
        return hill ? j < 2 ? concrete("green") : concrete("lime") : n >= 0 && n < 6 && r < 8.6 ? RAINBOW[n]
                : i < 18 && j > 6 || i > 28 && j > 6 ? CLOUD : SKY;
    }

    /** The doll's house gets a pitched roof with a chimney. */
    private void dollRoof() {
        int z0 = ClubhousePlanner.HOUSE_Z0;
        int z1 = ClubhousePlanner.HOUSE_Z1;
        for (int k = z0; k <= z1; k++) {
            set(27, 8, k, stairs("cherry", "east", false));
            set(28, 8, k, concrete("magenta"));
            set(29, 8, k, concrete("magenta"));
            set(30, 8, k, concrete("magenta"));
            set(28, 9, k, stairs("cherry", "east", false));
            set(29, 9, k, concrete("pink"));
            set(30, 9, k, concrete("pink"));
        }
    }

    private static final int[][] CHEESE = {{22, 1, 56}, {22, 3, 58}, {22, 2, 59}, {25, 1, 58}, {25, 4, 59}, {24, 1, 55},
            {25, 4, 55}, {23, 1, 59}, {25, 3, 57}, {25, 1, 55}, {25, 2, 57}, {25, 3, 58}, {25, 1, 59}, {22, 3, 55}, {24, 3, 55},
            {23, 2, 54}, {24, 1, 54}, {23, 4, 55}};

    /** The Mouse House: white walls, a red roof with a ridge, a lit window; the little castle in white and purple. */
    private void mousePaint() {
        for (int k = ClubhousePlanner.MOUSE_Z0; k <= ClubhousePlanner.MOUSE_Z1; k++) {
            set(23, 6, k, concrete("red"));
            set(24, 6, k, concrete("red"));
            set(22, 6, k, stairs("mangrove", "east", false));
            set(25, 6, k, stairs("mangrove", "west", false));
        }
        for (int[] c : CHEESE) { // its walls are cheese: holes in a deeper yellow, and a lit window on each side
            set(c[0], c[1], c[2], concrete("yellow"));
        }
        for (int[] c : new int[][]{{22, 4, 57}, {25, 4, 57}, {25, 3, 55}, {24, 2, 55}, {25, 2, 56}, {25, 2, 58}, {24, 4, 55}}) {
            set(c[0], c[1], c[2], WARM);
        }
    }

    private static final String[][] PICTURES = { // on the long wall: the sun, a hot-air balloon, a blossom tree
            {".yyy.", "yyoyy", "yoooy", "yyoyy", ".yyy."},
            {".rwr.", "rwrwr", "rwrwr", ".rwr.", "..b.."},
            {".mmm.", "mmpmm", "pmmmm", ".mbm.", "..b.."}};
    /** The flowers painted on the walls' hills (x, y, z, colour). */
    private static final int[][] WALL_FLOWER = {{16, 3, 37, 0}, {16, 3, 43, 1}, {16, 3, 49, 2}, {31, 3, 35, 0}};
    private static final int[][] PICTURE_AT = {{40, 9}, {56, 9}, {60, 7}};

    /** The Party Room's painted things: pictures on the long wall, flowers on the hills, the castle white and purple. */
    private void paint() {
        Map<Character, String> ink = Map.of('y', concrete("yellow"), 'o', WARM, 'g',
                concrete("green"), 'p', concrete("pink"), 'b', concrete("brown"), 'r',
                concrete("red"), 'w', CLOUD, 'm', concrete("magenta"));
        for (int n = 0; n < PICTURES.length; n++) {
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < 5; c++) {
                    char p = PICTURES[n][r].charAt(c);
                    int k = PICTURE_AT[n][0] + c - 2;
                    if (p != '.' && k >= 32 && k <= 62) {
                        set(31, PICTURE_AT[n][1] - r, k, ink.get(p));
                    }
                }
            }
        }
        for (int[] f : WALL_FLOWER) { // big flowers on the hills, a lamp for a heart, down to their stems
            String petal = concrete(f[3] == 0 ? "pink" : f[3] == 1 ? "yellow" : "white");
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                set(f[0], f[1] + d[0], f[2] + d[1], petal);
            }
            set(f[0], f[1], f[2], f[3] == 1 ? PINKLAMP : WARM);
            set(f[0], 1, f[2], concrete("green")); // its stem and a leaf
            set(f[0], 1, f[2] + 1, concrete("green"));
        }
        for (int i = 20; i <= 30; i++) { // the little castle: white walls, purple battlements
            for (int k = 55; k <= 62; k++) {
                for (int j = 1; j <= 4; j++) {
                    String s = get(i, j, k);
                    if (s.startsWith("minecraft:stone_brick_stairs")) {
                        set(i, j, k, s.replace("stone_brick_stairs", "purpur_stairs"));
                    } else if (s.equals(ClubhousePlanner.CASTLE_STONE)) {
                        set(i, j, k, j == 4 ? PURPLE : j == 3 ? concrete("pink") : "minecraft:quartz_bricks");
                    }
                }
            }
        }
        for (int j = 2; j <= 7; j += 1) { // a lit window and white trim on the doll's house's stair side
            set(25, j, 48, j == 4 ? CLOUD : concrete("pink"));
        }
        for (int k = 48; k <= 51; k++) {
            set(25, 4, k, CLOUD);
            set(25, 7, k, CLOUD);
        }
        set(25, 6, 49, PINKLAMP);
        set(25, 6, 50, PINKLAMP);
        set(25, 2, 49, concrete("magenta"));
        set(25, 2, 50, concrete("magenta"));
        for (int i = 27; i <= 30; i++) {
            set(i, 4, 44, CLOUD);
            set(i, 4, 51, i == 27 ? get(27, 4, 51) : CLOUD);
        }
        dollRooms();
    }

    /**
     * The doll's house: white corners outside; in each room a wallpaper of its own, a window with a hill in it, a rug and
     * bright furniture (the same pieces in the same places: nothing new to climb).
     */
    private void dollRooms() {
        for (int j = 1; j <= 7; j++) {
            set(27, j, 44, CLOUD);
            if (j > 3) {
                set(27, j, 51, CLOUD);
            }
        }
        String[][] paper = {{"yellow", "white"}, {"pink", "magenta"}, {"purple", "pink"}, {"light_blue", "white"}};
        for (int room = 0; room < 4; room++) { // the kitchen, the living room, the bedroom, the bathroom
            int k0 = room % 2 == 0 ? 45 : 49;
            int j0 = room < 2 ? 1 : 5;
            for (int k = k0; k < k0 + (room % 2 == 0 ? 3 : 2); k++) {
                for (int j = j0; j < j0 + 3; j++) {
                    set(31, j, k, wool(paper[room][(k + j) % 2]));
                }
            }
        }
        for (int j : new int[]{2, 6}) { // a window in the kitchen and in the bedroom: sky over a hill
            set(31, j, 46, SKY);
            set(31, j + 1, 46, CLOUD);
        }
        set(28, 1, 45, stairs("cherry", "north", false)); // the kitchen's chair and counter
        set(30, 1, 45, concrete("cyan"));
        set(30, 1, 46, concrete("cyan"));
        set(30, 1, 49, wool("magenta")); // the sofa
        set(30, 1, 50, wool("magenta"));
        set(29, 5, 46, wool("purple")); // the bed, the toy box, the wardrobe
        for (int j = 5; j <= 7; j++) {
            set(30, j, 45, "minecraft:cherry_planks");
        }
        for (int i = 27; i <= 30; i++) { // the rugs
            for (int k = 45; k <= 50; k++) {
                for (int j : new int[]{1, 5}) {
                    String s = get(i, j, k);
                    if (s.endsWith("_carpet")) {
                        set(i, j, k, carpet(k < 48 ? (i + k) % 2 == 0 ? "white" : "pink" : j == 5 ? (i + k) % 2 == 0
                                ? "light_blue" : "white" : (i + k) % 2 == 0 ? "magenta" : "pink"));
                    }
                }
            }
        }
    }

    /** Everything hung from the old ceiling's row hangs on a chain from the higher one. */
    private void lamps(int i0, int i1) {
        for (int i = i0; i <= i1; i++) {
            for (int k = 32; k <= 62; k++) {
                String s = ClubhousePlanner.id(get(i, 7, k));
                if (s.endsWith("chain") || s.endsWith(":lantern")) {
                    set(i, 8, k, ClubhousePlanner.CHAIN);
                    set(i, 9, k, ClubhousePlanner.CHAIN);
                }
            }
        }
    }

    /** The skywalk: the rainbow road, its rails, its lamps, the slide, the lookout at its end. */
    private void skywalk() {
        for (int k = 32; k <= 62; k++) {
            for (int i = SKY_X0; i <= SKY_X1; i++) {
                boolean rim = i == SKY_X0 || i == SKY_X1;
                String s = rim ? k % 3 == 0 ? i == SKY_X0 ? neon(k / 3) : WARM : i == SKY_X0 ? PURPLE : CLOUD
                        : RAINBOW[Math.floorMod(k / 2, RAINBOW.length)];
                set(i, 5, k, s);
                set(i, 6, k, rim && !(i == SKY_X0 && in(SLIDE_Z, k)) ? RAIL : ClubhousePlanner.AIR);
            }
            if (k % 6 == 5) {
                for (int i = SKY_X0; i <= SKY_X1; i++) {
                    set(i, 9, k, i == 15 || i == 16 ? CLOUD : RAINBOW[Math.floorMod(i, 6)]);
                }
                set(15, 8, k, ClubhousePlanner.HANGING);
                set(16, 8, k, ClubhousePlanner.HANGING);
            }
        }
        // the slide down into the ball pit: a white chute between two sides, each step of it a colour of the rainbow
        for (int k : SLIDE_Z) {
            for (int n = 0; n < 5; n++) {
                int i = 12 - n;
                set(i, 5 - n, k, stairs("smooth_quartz", "east", false));
                for (int j = 1; j < 5 - n; j++) {
                    set(i, j, k, i >= 10 && j < 3 ? ClubhousePlanner.AIR : RAINBOW[n]);
                }
            }
        }
        for (int n = 0; n < 5; n++) { // its two sides
            for (int k : new int[]{SLIDE_Z[0] - 1, SLIDE_Z[1] + 1}) {
                int i = 12 - n;
                set(i, 5 - n, k, n < 4 ? RAINBOW[n] : ClubhousePlanner.PIT_WALL[(i + k) % 4]);
                if (n == 3) {
                    set(i, 1, k, RAINBOW[n]); // its foot: no gap one block high to creep into
                }
                set(i, 6 - n, k, n == 0 ? RAIL : n < 4 ? "minecraft:yellow_carpet" : ClubhousePlanner.PIT_RIM);
            }
        }
        // the lookout: two seats under a lamp at the end, facing back up the road
        b.seat(15, 6, 61, stairs("cherry", "south", false), "PINK");
        b.seat(16, 6, 61, stairs("cherry", "south", false), "LIGHT_BLUE");
        for (int i = 14; i <= 17; i++) {
            for (int j = 6; j <= 9; j++) {
                set(i, j, 63, j == 6 ? CLOUD : j == 9 ? WARM : i == 14 || i == 17 ? WARM : RAINBOW[j % 6]);
            }
        }
        set(14, 6, 62, ClubhousePlanner.PLANTER);
        set(17, 6, 62, ClubhousePlanner.PLANTER);
        set(14, 7, 62, ClubhousePlanner.SHRUB);
        set(17, 7, 62, ClubhousePlanner.SHRUB);
        // under it: a lamp in each cabinet's alcove, and over the garden path
        for (int k = 34; k <= 60; k += 5) {
            set(13, 4, k, light(12));
            set(17, 4, k, ClubhousePlanner.HANGING);
        }
    }

    /** The white spots of the cap (along it, up, out: -1 is the party floor's side, 1 the maze's). */
    private static final java.util.Set<String> CAP_DOTS = java.util.Set.of("-2,5,-1", "1,5,-1", "0,6,-1", "-3,5,0",
            "2,6,0", "-1,7,0", "2,5,1", "-1,5,1");

    /** The giant toadstool round the Mini World's front door: a white stem, a red cap, two lit windows. */
    private void toadstoolDoor() {
        int x = MINI_DOOR[0];
        int z = MINI_DOOR[1];
        for (int side : new int[]{-2, 2}) {
            for (int j = 1; j <= 4; j++) {
                set(x + side, j, z, j == 3 ? WARM : ("minecraft:mushroom_stem[down=false,east=true,north=true,south=true,up=false,west=true]"));
            }
        }
        int[] wide = {3, 2, 1}; // how far the cap reaches either way: rows 5, 6 and 7; a step less before and behind
        for (int out = -1; out <= 1; out++) {
            for (int j = 5; j <= 7; j++) {
                int far = wide[j - 5] - Math.abs(out);
                for (int i = -far; i <= far; i++) {
                    set(x + i, j, z + out, CAP_DOTS.contains(i + "," + j + "," + out) ? CLOUD : ClubhousePlanner.CAP);
                }
            }
        }
        for (int side : new int[]{-3, -2, 2, 3}) {
            set(x + side, 4, z, side == 3 ? CLOUD : ClubhousePlanner.CAP);
        }
        for (int side : new int[]{-3, 3}) { // the cap's rim comes down onto the hedge: no low gap to creep or grow stuck in
            set(x + side, 3, z, ClubhousePlanner.CAP);
        }
        set(x, 4, z, ClubhousePlanner.ARCH_CAP);
        set(x - 1, 4, z, ClubhousePlanner.CAP);
        set(x + 1, 4, z, ClubhousePlanner.CAP);
    }

    // ---- the rooms' air ---------------------------------------------------------------------------------

    /** The skywalk's air, from the hall's gate to the back wall: it is a room of its own, neither of the two under it. */
    static Box walk(Box box) {
        return new Box(box.minX() + SKY_X0, box.minY() + 6, box.minZ() + 31, box.minX() + SKY_X1, box.minY() + TOP,
                box.minZ() + ClubhousePlanner.z1(box));
    }

    /** A room's air: wall to wall under the skywalk's floor, and up to the ceiling on its own side of it. */
    static List<Box> room(Box box, boolean arcade) {
        int x0 = box.minX() + (arcade ? 1 : SKY_X1 + 1);
        int x1 = box.minX() + (arcade ? SKY_X0 - 1 : 30);
        return List.of(floor(box, arcade), new Box(x0, box.minY() + LOW_TOP + 1, box.minZ() + ClubhousePlanner.MAIN_Z, x1,
                box.minY() + TOP, box.minZ() + ClubhousePlanner.z1(box)));
    }

    /** The part of a room's air a visitor walks in, wall to wall. */
    static Box floor(Box box, boolean arcade) {
        int x0 = box.minX() + (arcade ? 1 : 17);
        return new Box(x0, box.minY() + 1, box.minZ() + ClubhousePlanner.MAIN_Z, x0 + 13, box.minY() + LOW_TOP,
                box.minZ() + ClubhousePlanner.z1(box));
    }
}
