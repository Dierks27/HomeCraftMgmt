package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Mouse Town's hiding places and what stands about in it ({@link MouseTown}; pure): in the teapot, under a cup, behind a
 * page, in a ladybird, a hole through a hedge. They are written as the great house's are ({@link HidePiece}), the numbers
 * offsets from the town's corner. Most are holes one block high: everybody down there is a mouse. The mice who live there
 * are a few turned blocks each, and never in anybody's way: nothing here is a block.
 */
final class TownPlaces extends RoomWords {

    private static final SkillLevel EASY = SkillLevel.EASY;
    private static final SkillLevel NORMAL = SkillLevel.NORMAL;
    private static final SkillLevel HARD = SkillLevel.HARD;
    private static final Side N = Side.NORTH;
    private static final Side S = Side.SOUTH;
    private static final Side W = Side.WEST;
    private static final Side E = Side.EAST;
    private static final Side UP = Side.UP;

    private static final int BLACK = 0xFF15131A;
    private static final int GILT = 0xFFFFC83D;
    private static final int SHADE = 0x46000000;
    private static final int ROSE = 0xFFF48FB9;
    private static final int RED = 0xFFD6303A;

    /** What the pictures that belong to no hiding place are called. */
    static final String TOWN = "town.";
    private static final int F = MouseTown.SHELF;

    private static final String[] HEART = {".rr.rr.", "rrrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."};

    private static final String[] STAR = {"...y...", "...y...", "yyyyyyy", ".yyyyy.", "..yyy..", ".yy.yy.", ".y...y."};
    private static final String[] MOON = {"..www..", ".www...", "www....", "www....", "www...w", ".wwwww.", "..www.."};

    /** What stands in each of the maze's dead ends, for whoever finds it: picture, size, how high. */
    private static final String[][] FINDS = {{"CAKE", "0.8", "0.45"}, {"GLOW_BERRIES", "0.8", "0.5"}, {"HONEYCOMB", "0.7", "0.4"},
            {"MUSIC_DISC_CAT", "0.8", "0.5"}, {"SEA_PICKLE", "0.8", "0.45"}, {"GOLDEN_CARROT", "0.9", "0.5"},
            {"HEART_OF_THE_SEA", "0.7", "0.5"}, {"COOKIE", "0.8", "0.45"}, {"AMETHYST_SHARD", "0.9", "0.55"}, {"BELL", "0.7", "0.5"}};

    /** On the wall behind the bubble: a house, for home. */
    private static final String[] HOME = {"....r....", "...rrr...", "..rrrrr..", ".rrrrrrr.", "rrrrrrrrr", ".wwwwwww.", ".wyywbbw.",
            ".wyywbbw.", ".wwwwbbw."};

    private final List<HidePiece> all = new ArrayList<>();
    private final HidePiece about = new HidePiece("about", "about the town", HideRoom.TOWN_SQUARE, EASY);

    private TownPlaces() {
        super(null);
        blocks();
        tea();
        books();
        pond();
        train();
        street();
        grove();
        maze();
        shelf();
        cheese();
        teddy();
        mice();
        homes();
        sprinkles();
    }

    private static final TownPlaces THE = new TownPlaces();
    /** Every piece, in the order of the walk through the town. */
    static final List<HidePiece> ALL = List.copyOf(THE.all);
    static final List<HidePlace> PLACES = ALL.stream().map(HidePiece::place).toList();

    /** Everything in the town of {@code box} that is no block. */
    static List<ClubhousePlanner.Prop> decor(Box box) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        for (HidePiece p : ALL) {
            p.props.forEach(d -> out.add(at(box, d, d.key())));
        }
        THE.about.props.forEach(d -> out.add(at(box, d, d.key().replace(HidePlace.PREFIX, TOWN))));
        return out;
    }

    private static ClubhousePlanner.Prop at(Box box, ClubhousePlanner.Prop p, String key) {
        return new ClubhousePlanner.Prop(key, p.what(), p.block(), box.minX() + p.x(), box.minY() + p.y(), box.minZ() + p.z(),
                p.yaw(), p.sx(), p.sy(), p.sz(), p.look());
    }

    private HidePiece piece(String key, String name, HideRoom room, SkillLevel level) {
        HidePiece p = new HidePiece("town_" + key, name, room, level).low();
        all.add(p);
        return p;
    }

    // ---- the castle of toy blocks, the picnic -------------------------------------------------------------------------

    private void blocks() {
        piece("castle_corner", "the corner of the toy castle's yard", HideRoom.TOWN_BLOCKS, EASY).in(1, 1, 2, 1, 1, 1).out(1, 1, 4);
        piece("castle_hole", "the hole in the toy castle's wall", HideRoom.TOWN_BLOCKS, NORMAL).in(8, 1, 4, 9, 1, 4).out(7, 1, 4);
        piece("castle_nook", "behind the toy blocks in the yard", HideRoom.TOWN_BLOCKS, EASY).in(5, 1, 1, 4, 1, 1).out(6, 1, 1);
        HidePiece hollow = piece("hollow_block", "the hollow toy block", HideRoom.TOWN_BLOCKS, HARD).in(3, 1, 2, 4, 1, 2, 4, 1, 3, 3, 1, 3)
                .out(5, 1, 3).plays(Fun.SQUEAK);
        for (int i = 3; i <= 4; i++) {
            for (int k = 2; k <= 3; k++) {
                hollow.set(i, 1, k, ClubhousePlanner.AIR);
            }
        }
        hollow.set(3, 0, 2, WARM).shell(E, concrete("pink"), 3.0, 1, 2.0, 5.0, 2.0, 4.0)
                .art(E, 3, 1.5, 0.12, HEART, java.util.Map.of('r', RED)).art(S, 4, 1.5, 0.12, HEART, java.util.Map.of('r', RED));
    }

    private void tea() {
        piece("cup", "in the teacup", HideRoom.TOWN_TEA, EASY).in(23, 1, 3).out(23, 1, 5).plays(Fun.BUBBLES);
        piece("cup_over", "under the cup that is upside down", HideRoom.TOWN_TEA, NORMAL).in(29, 1, 2).out(29, 1, 4)
                .plays(Fun.PLATES);
        piece("sugar", "between the sugar and the cup", HideRoom.TOWN_TEA, HARD).in(27, 1, 1).out(26, 1, 2);
        piece("teapot", "in the teapot", HideRoom.TOWN_TEA, NORMAL).in(27, 1, 11, 26, 1, 8).out(22, 1, 9);
        piece("teapot_back", "behind the teapot", HideRoom.TOWN_TEA, NORMAL).in(30, 1, 10, 30, 1, 11, 30, 1, 9).out(28, 1, 12);
    }

    // ---- the books ----------------------------------------------------------------------------------------------------

    private void books() {
        piece("bookworm", "the bookworm's hole", HideRoom.TOWN_BOOKS, NORMAL).in(2, 1, 20).out(3, 1, 20);
        piece("bookworm_deep", "the bookworm's room, round the corner", HideRoom.TOWN_BOOKS, HARD).in(1, 1, 31, 1, 1, 30).out(3, 1, 30);
        piece("reading_room", "the reading room in the blue book", HideRoom.TOWN_BOOKS, NORMAL).in(5, 3, 27, 5, 3, 25).out(3, 3, 19);
        piece("page", "behind the standing books", HideRoom.TOWN_BOOKS, NORMAL).in(4, 7, 32, 4, 7, 31).out(4, 7, 29);
    }

    private void pond() {
        HidePiece boat = piece("boat", "in the paper boat", HideRoom.TOWN_POND, EASY).in(13, 1, 19, 13, 1, 20).out(13, 1, 22);
        boat.panel0(W, 12, 18.2, 21.8, 1.3, 1.5, RED).panel0(E, 15, 18.2, 21.8, 1.3, 1.5, RED);
        piece("duck", "in the rubber duck", HideRoom.TOWN_POND, NORMAL).in(16, 1, 23, 16, 1, 24).out(17, 1, 27).plays(Fun.HONK);
        about.item("LILY_PAD", 13.2, 1.03, 24.4, 0, 1.3, "flat").item("LILY_PAD", 18.6, 1.03, 18.8, 40, 1.1, "flat")
                .item("PINK_TULIP", 18.6, 1.45, 18.8, 0, 0.8, "face");
    }

    private void train() {
        piece("wagon", "in the open wagon", HideRoom.TOWN_POND, EASY).in(21, 1, 21, 20, 1, 21).out(20, 1, 23);
        piece("wagon_shut", "in the closed wagon", HideRoom.TOWN_POND, NORMAL).in(20, 1, 17).out(19, 1, 19).plays(Fun.HONK);
        piece("cab", "in the engine's cab", HideRoom.TOWN_POND, NORMAL).in(21, 1, 25, 20, 1, 25).out(19, 1, 25).plays(Fun.HONK);
        for (double z : new double[]{16.5, 18.5, 20.5, 22.4, 24.5, 26.5, 28.5}) { // buttons for wheels
            for (int side : new int[]{-1, 1}) {
                double x = side < 0 ? 19.94 : 22.0;
                about.trim(concrete("black"), x, 1.0, z - 0.4, x + 0.06, 1.7, z + 0.4)
                        .trim(GOLD, x - 0.01, 1.25, z - 0.12, x + 0.07, 1.47, z + 0.12);
            }
        }
    }

    // ---- the street, the toadstools -------------------------------------------------------------------------------------

    private void street() {
        piece("milk", "in the milk carton", HideRoom.TOWN_STREET, NORMAL).in(26, 1, 18, 26, 1, 16).out(24, 1, 17).plays(Fun.KNOCK);
        piece("alley", "the alley behind the milk carton", HideRoom.TOWN_STREET, NORMAL).in(30, 1, 16, 30, 1, 15).out(30, 1, 20);
        piece("boot", "in the boot", HideRoom.TOWN_STREET, NORMAL).in(26, 1, 23).out(24, 1, 22).plays(Fun.KNOCK);
        piece("matchbox", "under the matchbox's lid", HideRoom.TOWN_STREET, NORMAL).in(28, 1, 28, 28, 1, 27).out(30, 1, 27);
        piece("crayons", "among the crayons", HideRoom.TOWN_STREET, EASY).in(27, 1, 33).out(25, 1, 33);
        piece("crayons_back", "behind the crayon box", HideRoom.TOWN_STREET, NORMAL).in(30, 1, 32, 30, 1, 33).out(30, 1, 30);
    }

    private void grove() {
        HidePiece t = piece("toadstool", "the toadstool house", HideRoom.TOWN_GROVE, NORMAL).in(13, 1, 32).out(13, 1, 30)
                .plays(Fun.KNOCK).shell(W, "minecraft:cherry_planks", 13.02, 1, 31.02, 13.98, 2.9, 31.94);
        t.panel(N, 13.06, 13.94, 1.02, 2.86, 0xFFB5527A).over().panel(N, 13.16, 13.84, 1.12, 1.9, 0xFFD9779B)
                .panel(N, 13.3, 13.7, 2.1, 2.6, 0xFFFFE9A0).over().panel(N, 13.48, 13.52, 2.1, 2.6, 0xFF6B2F49)
                .panel(N, 13.72, 13.8, 1.5, 1.58, GILT);
        HidePiece bug = piece("ladybird", "in the ladybird", HideRoom.TOWN_GROVE, HARD).in(17, 1, 29, 17, 1, 30).out(17, 1, 33)
                .plays(Fun.SQUEAK).shell(UP, concrete("red"), 17, 1, 31.02, 18, 2, 31.98);
        bug.panel(S, 17.3, 17.6, 1.3, 1.6, BLACK).set(17, 0, 30, WARM);
        about.trim(concrete("white"), 16.2, 1.2, 27.9, 16.7, 1.7, 28.0).trim(concrete("white"), 18.0, 1.2, 27.9, 18.5, 1.7, 28.0)
                .trim(concrete("black"), 16.4, 1.3, 27.86, 16.6, 1.5, 27.92).trim(concrete("black"), 18.1, 1.3, 27.86, 18.3, 1.5, 27.92);
        piece("bluecap", "behind the blue toadstool", HideRoom.TOWN_GROVE, EASY).in(18, 1, 36).out(19, 1, 37);
    }

    // ---- the great maze -------------------------------------------------------------------------------------------------

    private void maze() {
        MouseTown.Maze m = MouseTown.MAZE;
        for (int n = 0; n < m.ends.size() && n < FINDS.length; n++) {
            int[] e = m.ends.get(n);
            int[] way = null; // the one side it is open to
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                if (m.way(e[0] + d[0], e[1] + d[1])) {
                    way = d;
                }
            }
            HidePiece p = piece("maze_" + (n + 1), "a corner of the maze (" + FINDS[n][0].toLowerCase(java.util.Locale.ROOT)
                    .replace('_', ' ') + ")", HideRoom.TOWN_MAZE, n < 3 ? NORMAL : n < 6 ? HARD : EASY).in(e[0], 1, e[1])
                    .out(e[0] + 2 * way[0], 1, e[1] + 2 * way[1]).plays(Fun.LEAVES);
            if (n < 6) { // a curtain of leaves before it
                int x = e[0] + way[0];
                int z = e[1] + way[1];
                p.shell(UP, "minecraft:green_wool", x, 1, z + 0.05, x + 1, 3, z + 0.95).leafy(way[0] == 0 ? "NS" : "WE", LEAVES);
            }
            p.item(FINDS[n][0], e[0] + 0.5 - way[0] * 0.3, 1 + Double.parseDouble(FINDS[n][2]) * 0.5, e[1] + 0.5 - way[1] * 0.3, 0,
                    Double.parseDouble(FINDS[n][1]) * 0.5, "face");
        }
        int n = 0;
        for (int[] h : m.holes) {
            if (m.hole(h[0], h[1]) && n < 4) { // a mouse's way under the hedge
                boolean along = m.way(h[0] - 1, h[1]) || m.way(h[0] + 1, h[1]);
                n++;
                HidePiece p = piece("hedge_" + n, "the hole under the hedge " + n, HideRoom.TOWN_MAZE, n < 3 ? NORMAL : HARD)
                        .in(h[0], 1, h[1]).out(h[0] + (along ? 1 : 0), 1, h[1] + (along ? 0 : 1)).plays(Fun.LEAVES);
                if (n >= 3) {
                    p.shell(UP, "minecraft:green_wool", h[0] + 0.02, 1, h[1] + 0.02, h[0] + 0.98, 2, h[1] + 0.98)
                            .leafy(along ? "WE" : "NS", LEAVES);
                }
            }
        }
        int x = MouseTown.CAKE_X;
        int z = MouseTown.CAKE_Z;
        piece("cupcake", "the room in the cupcake", HideRoom.TOWN_MAZE, NORMAL).in(x - 1, 1, z - 1, x + 1, 1, z - 1).out(x, 1, z - 3)
                .plays(Fun.CAKE);
        piece("cherry", "behind the cherry on the cupcake", HideRoom.TOWN_SHELF, NORMAL).in(x + 1, F, z - 1).out(x - 1, F, z);
    }

    // ---- the shelf, the cheese, the teddy bear ----------------------------------------------------------------------------

    private void shelf() {
        piece("jar", "in the jar on the shelf", HideRoom.TOWN_SHELF, EASY).in(1, F, 45, 1, F, 44).out(1, F, 42).plays(Fun.PLATES);
        piece("picture", "behind the picture on the shelf", HideRoom.TOWN_SHELF, NORMAL).in(1, F, 54, 1, F, 55).out(2, F, 57);
        piece("flowerpot", "behind the flowerpot on the shelf", HideRoom.TOWN_SHELF, NORMAL).in(14, F, 62).out(16, F, 62);
    }

    private void cheese() {
        piece("cheese", "the cave in the cheese", HideRoom.TOWN_CHEESE, NORMAL).in(29, 1, 43, 29, 1, 42).out(23, 1, 40);
        piece("cheese_top", "the hole near the top of the cheese", HideRoom.TOWN_CHEESE, HARD).in(24, 5, 45, 25, 5, 45).out(26, 5, 42);
    }

    private void teddy() {
        piece("teddy_back", "behind the teddy bear", HideRoom.TOWN_TEDDY, NORMAL).in(30, 1, 54, 30, 1, 53, 30, 1, 55).out(30, 1, 58);
        piece("teddy_lap", "in the teddy bear's lap", HideRoom.TOWN_TEDDY, EASY).in(24, 1, 54, 24, 1, 55).out(22, 1, 54);
        piece("drum", "in the drum", HideRoom.TOWN_TEDDY, NORMAL).in(27, 1, 61).out(25, 1, 61).plays(Fun.HONK);
        piece("drum_back", "behind the drum", HideRoom.TOWN_TEDDY, EASY).in(29, 1, 61, 29, 1, 62).out(29, 1, 59);
        piece("present", "in the present", HideRoom.TOWN_TEDDY, HARD).in(27, 1, 49).out(25, 1, 49).plays(Fun.TUNE)
                .shell(UP, concrete("yellow"), 26.0, 1, 49.02, 26.98, 2, 49.98);
    }

    // ---- who lives there ----------------------------------------------------------------------------------------------------

    /** A mouse, standing at (x, y, z) and looking {@code yaw}: a body, a head, round ears, a nose, a tail, a coat. */
    private void mouse(double x, double y, double z, double yaw, String fur, String coat, double size) {
        mouse(about, x, y, z, yaw, fur, coat, size);
    }

    static void mouse(HidePiece about, double x, double y, double z, double yaw, String fur, String coat, double size) {
        double r = Math.toRadians(yaw);
        double fx = -Math.sin(r);
        double fz = Math.cos(r);
        double sx = Math.cos(r);
        double sz = Math.sin(r);
        about.turned(wool(coat), x, y, z, 0.26 * size, 0.26 * size, 0.22 * size, yaw);
        about.turned(wool(fur), x + fx * 0.03 * size, y + 0.25 * size, z + fz * 0.03 * size, 0.24 * size, 0.2 * size, 0.24 * size, yaw);
        about.turned(wool(fur), x + fx * 0.18 * size, y + 0.27 * size, z + fz * 0.18 * size, 0.12 * size, 0.1 * size, 0.12 * size, yaw);
        about.turned(concrete("pink"), x + fx * 0.25 * size, y + 0.32 * size, z + fz * 0.25 * size, 0.05 * size, 0.05 * size,
                0.04 * size, yaw);
        about.turned(wool("pink"), x - fx * 0.2 * size, y + 0.02 * size, z - fz * 0.2 * size, 0.04 * size, 0.04 * size, 0.24 * size,
                yaw);
        for (int side : new int[]{-1, 1}) {
            about.turned(concrete("pink"), x + sx * 0.13 * size * side, y + 0.4 * size, z + sz * 0.13 * size * side, 0.14 * size,
                    0.15 * size, 0.05 * size, yaw);
            about.turned(concrete("black"), x + fx * 0.15 * size + sx * 0.07 * size * side, y + 0.37 * size,
                    z + fz * 0.15 * size + sz * 0.07 * size * side, 0.035 * size, 0.045 * size, 0.03 * size, yaw);
        }
    }

    private void mice() {
        mouse(13.7, 1, 4.6, -40, "light_gray", "red", 1.2); // by the clock, waving everybody in
        mouse(22.4, 1, 10.9, 60, "white", "light_blue", 1.1); // at the teapot's door
        mouse(27.6, 2, 16.5, 90, "brown", "yellow", 1); // on its bed in the milk carton
        mouse(24.5, 1, 23.4, 95, "gray", "lime", 1.1); // before the boot
        mouse(14.5, 1, 29.7, 160, "white", "purple", 1.1); // by the toadstool
        mouse(8.4, 3, 21.4, -60, "light_gray", "orange", 1.1); // reading on the red book
        mouse(1.5, F, 40.8, -100, "brown", "pink", 1.2); // on the shelf
        mouse(22.7, 1, 46.8, 30, "gray", "blue", 1.1); // on the quilt
        mouse(11.3, 1, 37.2, 170, "light_gray", "green", 1.1); // at the maze's gate
        about.item("BOOK", 8.05, 3.2, 21.62, 120, 0.3, "flat");
    }

    /** A mouse's little round table at (x, y, z), something on it, a lamp over it. */
    private void set(double x, double y, double z, String top, String on, double lamp) {
        about.turned(wool(top), x, y + 0.24, z, 0.46, 0.05, 0.46, 0).turned(wool(top), x, y + 0.24, z, 0.46, 0.05, 0.46, 45)
                .turned("minecraft:birch_planks", x, y, z, 0.1, 0.24, 0.1, 0).item(on, x, y + 0.42, z, 0, 0.26, "face");
        if (lamp > 0) {
            about.item("LANTERN", x, y + lamp, z, 0, 0.45, "face");
        }
    }

    private void chair(double x, double y, double z, double yaw, String colour) {
        double r = Math.toRadians(yaw);
        about.turned(wool(colour), x, y, z, 0.24, 0.14, 0.24, yaw).turned(wool(colour), x + 0.1 * Math.sin(r), y + 0.14,
                z - 0.1 * Math.cos(r), 0.24, 0.2, 0.05, yaw);
    }

    /** What is in the rooms, and the pictures on the toy blocks. */
    private void homes() {
        set(27.4, 1, 9.0, "pink", "COOKIE", 2.6); // the teapot
        chair(26.8, 1, 8.9, -90, "light_blue");
        chair(28.0, 1, 9.2, 90, "yellow");
        set(4.4, 3, 26.5, "orange", "BOOK", 0); // the reading room
        chair(4.0, 3, 27.4, 200, "magenta");
        chair(5.2, 3, 26.0, 60, "lime");
        for (int n = 0; n < 5; n++) {
            about.trim(concrete(new String[]{"red", "blue", "yellow", "lime", "purple"}[n]), 3.06, 3, 25.2 + 0.13 * n, 3.32,
                    3.34 + 0.05 * (n % 2), 25.31 + 0.13 * n);
        }
        set(10.6, 1, 50.9, "pink", "CAKE", 2.4); // the cupcake
        set(12.4, 1, 50.9, "light_blue", "SWEET_BERRIES", 2.4);
        chair(10.5, 1, 50.4, 200, "yellow");
        set(26.6, 1, 17.5 + 0.9, "red", "MILK_BUCKET", 0); // the milk carton
        set(27.6, 1, 22.6, "yellow", "BREAD", 1.6); // the boot
        String[][] pictures = {HEART, STAR, MOON};
        java.util.Map<Character, Integer> ink = java.util.Map.of('r', RED, 'y', GILT, 'w', 0xFFF6F6F6);
        about.art0(S, 9, 9, 2, 0.17, pictures[1], ink).art0(S, 9, 2, 2, 0.17, pictures[0], ink).art0(S, 9, 7, 2, 0.17, pictures[2], ink)
                .art0(E, 10, 2, 2, 0.17, pictures[0], ink).art0(E, 13, 6, 2, 0.17, pictures[1], ink)
                .art0(E, 13, 4, 2, 0.17, pictures[2], ink);
    }

    /** Small things lying about, as big as a mouse or bigger. */
    private void sprinkles() {
        about.art0(S, 1, 15.5, 2.05, 0.18, HOME, java.util.Map.of('r', RED, 'w', 0xFFFFF7E4, 'y', 0xFFFFE08A, 'b', 0xFF9A5B3A));
        about.art0(N, 52, 11.5, 2.3, 0.15, HOME, java.util.Map.of('r', RED, 'w', 0xFFFFF7E4, 'y', 0xFFFFE08A, 'b', 0xFF9A5B3A)); // over
        // the other bubble, in the cupcake
        String[] dye = {"red", "yellow", "light_blue", "lime", "orange", "magenta"};
        int[][] at = {{8, 12}, {4, 11}, {18, 13}, {24, 47}, {23, 59}, {20, 36}, {11, 18}, {19, 14}, {9, 10}, {14, 2}};
        for (int n = 0; n < at.length; n++) { // buttons
            double x = at[n][0] + 0.5;
            double z = at[n][1] + 0.5;
            about.turned(concrete(dye[n % dye.length]), x, 1, z, 0.62, 0.07, 0.62, 20 * n)
                    .turned(concrete(dye[n % dye.length]), x, 1, z, 0.62, 0.07, 0.62, 20 * n + 45);
            for (int h = 0; h < 4; h++) {
                about.trim(concrete("white"), x - 0.12 + 0.16 * (h % 2), 1.07, z - 0.12 + 0.16 * (h / 2), x - 0.04 + 0.16 * (h % 2),
                        1.08, z - 0.04 + 0.16 * (h / 2));
            }
        }
        MouseHoles.pipe(about, S, 1.02, MouseTown.DOOR); // the mouse hole one comes in by, as they look in the house
        about.item("COOKIE", 25.5, 1.05, 5.4, 0, 1.6, "flat").item("SWEET_BERRIES", 22.6, 1.4, 7.2, 0, 0.9, "face").item("GOLD_NUGGET", 11.6, 1.05, 24.6, 30, 1.0, "flat").item("FEATHER", 10.6, 1.05, 33.4, 60, 1.6, "flat")
                .item("OXEYE_DAISY", 23.6, 1.6, 36.8, 0, 1.3, "face").item("ALLIUM", 10.5, 1.5, 34.5, 0, 1.0, "face")
                .item("OXEYE_DAISY", 19.4, 1.5, 28.4, 0, 1.0, "face").item("BLUE_ORCHID", 11.5, 1.45, 30.4, 0, 0.9, "face");
        for (int n = 0; n < 14; n++) { // a string of little lamps from the clock to the teddy bear, sagging between matches
            double z = 14.6 + n * 1.2;
            double y = 4.6 - 0.5 * Math.sin((n % 4) / 4.0 * Math.PI);
            about.lit().turned(concrete(dye[n % dye.length]), 24.5, y, z, 0.16, 0.2, 0.16, 15 * n);
        }
    }
}
