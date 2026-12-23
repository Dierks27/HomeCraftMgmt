package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What the great house has for whoever is as small as a mouse (plan 20; pure): the mouse holes in the skirting board of
 * the wall between the children's rooms, with a shop and a bed behind it; tents under the two dining tables; cupboards,
 * cellars and holes in the Mini World that a big child can't even see are there; the ways down to Mouse Town
 * ({@link #GATES}); and the toadstool tables with the pink bottle that makes one small and the cake that makes one big
 * ({@link #TABLES}). Every hole is one block high, so nobody big fits in one, and none is in the library, the west
 * gallery or any bookcase, nor within reach of anything that is a secret.
 */
final class MouseHoles extends RoomWords {

    private static final SkillLevel EASY = SkillLevel.EASY;
    private static final SkillLevel NORMAL = SkillLevel.NORMAL;
    private static final SkillLevel HARD = SkillLevel.HARD;
    private static final Side N = Side.NORTH;
    private static final Side S = Side.SOUTH;
    private static final Side W = Side.WEST;
    private static final Side E = Side.EAST;
    private static final Side UP = Side.UP;

    private static final int CREAM = 0xFFF7ECD2;
    private static final int LINE = 0xFFC9A877;
    private static final int LIT = 0xFFFFE08A;
    private static final int WOOD = 0xFF9A5B3A;
    private static final int GILT = 0xFFFFC83D;
    private static final int BLACK = 0xFF15131A;
    private static final int GREY = 0xFFB9BEC6;
    private static final int PINK = 0xFFF48FB9;

    /** A table top over a hollow: a closed trapdoor, as white as the cloth beside it. */
    static final String TABLE_TOP = "minecraft:pale_oak_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]";
    /** The wall of the mouse holes (x), the first and last of the street behind it (z), and its two doorways. */
    static final int WALL = 16;
    static final int STREET_Z0 = 33;
    static final int STREET_Z1 = 38;
    static final int[] DOORWAYS = {33, 37};

    /** A way down to Mouse Town: its key, the block one steps into, and the one one comes back to (offsets), and that way's yaw. */
    record Gate(String key, int[] at, int[] back, float yaw) {
    }

    /** By the garden path, in the hearth's pillar, and in the Mini World's meadow (the way back when nobody knows better). */
    static final List<Gate> GATES = List.of(new Gate("meadow", new int[]{30, 1, 56}, new int[]{29, 1, 55}, 90f),
            new Gate("path", new int[]{16, 1, 44}, new int[]{18, 1, 44}, -90f),
            new Gate("hearth", new int[]{2, 1, 16}, new int[]{4, 1, 17}, -90f));

    /** The toadstool tables in the house: x, z of the middle, and the way they face. */
    static final double[][] TABLES = {{3.5, 18.5, 0}, {25.6, 42.4, 180}, {28.5, 9.0, 90}};
    /** And in Mouse Town. */
    static final double[][] TOWN_TABLES = {{12.0, 2.6, 0}, {19.4, 15.0, 180}, {23.4, 47.6, 90}, {12.6, 47.7, 0}};

    private final List<HidePiece> all = new ArrayList<>();

    private MouseHoles() {
        super(null);
        street();
        tables();
        mini();
    }

    /** Every piece of it, for the great house's list. */
    static List<HidePiece> pieces() {
        return new MouseHoles().all;
    }

    private HidePiece piece(String key, String name, HideRoom room, SkillLevel level) {
        HidePiece p = new HidePiece(key, name, room, level);
        all.add(p);
        return p;
    }

    // ---- the street in the skirting -------------------------------------------------------------------------------------

    private void street() {
        HidePiece shop = piece("mouse_shop", "the mouse's shop behind the skirting", HideRoom.MICE, NORMAL).low()
                .in(WALL, 1, 35, WALL, 1, 34, WALL, 1, 36).out(17, 1, 33).plays(Fun.SQUEAK);
        for (int k = STREET_Z0; k <= STREET_Z1; k++) {
            shop.set(WALL, 1, k, ClubhousePlanner.AIR);
            shop.set(WALL, 0, k, k == 35 || k == 38 ? WARM : "minecraft:cherry_planks");
        }
        shop.skin(UP, 16.9, 1, 34, 17, 2, 37);
        board(shop, 34, 37);
        for (int n = 0; n < 3; n++) { // three little house fronts painted on the board
            double z = 34.5 + n;
            int[] coat = {0xFFE58A9B, 0xFF8CC7E8, 0xFFBFDC8A};
            shop.panel(E, z - 0.36, z + 0.36, 1.08, 1.66, coat[n]);
            shop.over().panel(E, z - 0.3, z - 0.06, 1.3, 1.54, LIT).panel(E, z + 0.06, z + 0.28, 1.08, 1.52, WOOD)
                    .over().panel(E, z + 0.09, z + 0.13, 1.28, 1.32, GILT).panel(E, z - 0.19, z - 0.17, 1.3, 1.54, WOOD);
            for (int s = 0; s < 4; s++) { // a gable in steps
                shop.panel(E, z - 0.4 + 0.1 * s, z + 0.4 - 0.1 * s, 1.66 + 0.06 * s, 1.72 + 0.06 * s, 0xFF8E3B46);
            }
        }
        shop.trim("minecraft:cherry_planks", 16.02, 1.0, 34.3, 16.24, 1.22, 35.4) // its counter, cheese on it
                .trim(concrete("yellow"), 16.05, 1.22, 34.5, 16.2, 1.32, 34.7).trim(concrete("orange"), 16.05, 1.22, 34.85, 16.18, 1.36, 35.0)
                .item("LANTERN", 16.5, 1.78, 35.5, 0, 0.3, "face");
        TownPlaces.mouse(shop, 16.32, 1, 36.3, -60, "white", "pink", 0.9);
        HidePiece bed = piece("mouse_bed", "the mouse's bed behind the skirting", HideRoom.MICE, NORMAL).low().in(WALL, 1, 38)
                .out(17, 1, 37).plays(Fun.TUNE).skin(UP, 16.9, 1, 38, 17, 2, 39);
        board(bed, 38, 39);
        bed.panel(E, 38.24, 38.76, 1.3, 1.62, WOOD).over().panel(E, 38.29, 38.71, 1.35, 1.57, LIT)
                .over().panel(E, 38.49, 38.51, 1.35, 1.57, WOOD)
                .trim("minecraft:cherry_planks", 16.04, 1.0, 38.5, 16.5, 1.1, 38.98).trim(wool("light_blue"), 16.06, 1.1, 38.52, 16.48,
                        1.16, 38.8).trim(wool("white"), 16.1, 1.1, 38.8, 16.44, 1.18, 38.95);
        for (int k : DOORWAYS) { // the doorways' frames, a mouse over each
            shop.trim("minecraft:cherry_planks", 16.96, 1, k, 17.03, 1.86, k + 0.09).trim("minecraft:cherry_planks", 16.96, 1, k + 0.91,
                    17.03, 1.86, k + 1).trim("minecraft:cherry_planks", 16.96, 1.86, k, 17.03, 1.99, k + 1);
            for (int c = 0; c < 2; c++) {
                shop.trim("minecraft:cherry_planks", 16.96, 1.74, k + 0.09 + 0.71 * c, 17.03, 1.86, k + 0.2 + 0.71 * c);
            }
            shop.art0(E, 17, k + 0.5, 2.3, 0.07, MOUSE, INK);
        }
        // the ways down by the garden path and in the hearth's pillar
        shop.set(WALL, 1, 44, ClubhousePlanner.AIR).set(WALL, 0, 44, "minecraft:black_concrete")
                .set(2, 1, 16, ClubhousePlanner.AIR).set(2, 0, 16, "minecraft:black_concrete");
    }

    /** The skirting board itself: cream, a line along its top and its foot. */
    private static void board(HidePiece p, double z0, double z1) {
        p.panel(E, z0, z1, 1, 2, CREAM).over().panel(E, z0, z1, 1.94, 2, LINE).panel(E, z0, z1, 1, 1.05, LINE);
    }

    static final String[] MOUSE = {".pg...gp.", "ppgg.ggpp", ".ggggggg.", ".gbgggbg.", ".ggggggg.", "..ggpgg.."};
    static final Map<Character, Integer> INK = Map.of('p', PINK, 'g', GREY, 'b', BLACK);

    // ---- under the tables -------------------------------------------------------------------------------------------------

    private void tables() {
        for (int n = 0; n < 2; n++) {
            int z0 = n == 0 ? 3 : 10;
            HidePiece t = piece(n == 0 ? "tent_north" : "tent_south", "the tent under the dining table" + (n == 0 ? "" : " by the pot"),
                    HideRoom.DINING, NORMAL).low().in(27, 1, z0 + 2, 27, 1, z0 + 1, 27, 1, z0 + 3, 27, 1, z0, 27, 1, z0 + 4,
                            26, 1, z0 + 1, 28, 1, z0 + 1, 26, 1, z0 + 3, 28, 1, z0 + 3)
                    .out(27, 1, n == 0 ? 8 : 9).plays(Fun.SQUEAK);
            for (int k = z0; k < z0 + 5; k++) {
                t.set(27, 1, k, TABLE_TOP).set(27, 0, k, k == z0 + 2 ? WARM : wool("red"));
            }
            for (int k = z0 + 1; k <= z0 + 3; k += 2) { // between the chairs the cloth hangs down to the floor, nothing behind it
                for (int i = 26; i <= 28; i += 2) {
                    t.set(i, 1, k, TABLE_TOP).set(i, 0, k, wool("red"));
                }
                hem(t.skin(W, UP, 26, 1, k, 26.08, 1.8, k + 1), W, k);
                hem(t.skin(E, UP, 28.92, 1, k, 29, 1.8, k + 1), E, k);
            }
            hem(t.skin(N, UP, 27, 1, z0, 28, 1.8, z0 + 0.08), N, 27).over().art(N, 27.5, 1.42, 0.075, MOUSE, INK);
            hem(t.skin(S, UP, 27, 1, z0 + 4.92, 28, 1.8, z0 + 5), S, 27).over().art(S, 27.5, 1.42, 0.075, MOUSE, INK);
            t.turned(wool("yellow"), 27.2, 1, z0 + 2.2, 0.3, 0.08, 0.3, 20)
                    .item("COOKIE", 27.75, 1.03, z0 + 3.4, 30, 0.4, "flat");
        }
    }

    /** A block's width of white table cloth hanging on side {@code s}: a red thread along its hem, a fold or two. */
    private static HidePiece hem(HidePiece t, Side s, double from) {
        t.panel(s, from, from + 1, 1.0, 1.8, 0xFFF6F6F6).over().panel(s, from, from + 1, 1.06, 1.1, 0xFFD6303A);
        for (int f = 0; f < 3; f++) {
            t.panel(s, from + 0.16 + 0.3 * f, from + 0.21 + 0.3 * f, 1.12, 1.8, 0xFFDFDFDC); // (never see-through: nothing whole is behind it)
        }
        return t;
    }

    // ---- the Mini World's cupboards, cellars and holes ----------------------------------------------------------------------

    private void mini() {
        HidePiece stairs = piece("doll_stairs", "under the doll's stairs", HideRoom.MINI, NORMAL).low().in(26, 1, 49, 26, 1, 48)
                .out(26, 1, 46).plays(Fun.KNOCK);
        for (int k = 48; k <= 50; k++) {
            stairs.set(26, 1, k, ClubhousePlanner.AIR);
        }
        stairs.set(26, 0, 49, PINKLAMP);
        piece("doll_oven", "the doll's oven", HideRoom.MINI, NORMAL).in(30, 1, 46).out(29, 1, 46).plays(Fun.PLATES)
                .set(30, 1, 46, ClubhousePlanner.AIR).set(30, 0, 46, WARM).shell(UP, concrete("cyan"), 30, 1, 46, 30.98, 2, 47)
                .panel(W, 46.1, 46.9, 1.08, 1.62, 0xFFE8EEF2).over().panel(W, 46.18, 46.82, 1.16, 1.5, 0xFF5A2A14)
                .panel(W, 46.14, 46.86, 1.72, 1.92, 0xFFE8EEF2)
                .over().panel(W, 46.26, 46.74, 1.16, 1.3, 0xFFFF9A3D).panel(W, 46.2, 46.28, 1.78, 1.86, 0xFFD6303A)
                .panel(W, 46.4, 46.48, 1.78, 1.86, 0xFFD6303A).panel(W, 46.6, 46.68, 1.78, 1.86, 0xFFD6303A);
        piece("doll_fridge", "the doll's fridge", HideRoom.MINI, NORMAL).in(30, 1, 47).out(29, 1, 47).plays(Fun.PLATES)
                .set(30, 1, 47, ClubhousePlanner.AIR).set(30, 2, 47, ClubhousePlanner.AIR)
                .shell(N, "minecraft:iron_block", 30, 1, 47, 30.98, 3, 48).panel(W, 47.06, 47.94, 1.04, 2.96, 0xFFEAF1F5)
                .over().panel(W, 47.82, 47.88, 1.6, 2.4, 0xFF9AA6AE).panel(W, 47.3, 47.44, 2.5, 2.64, 0xFFD6303A)
                .panel(W, 47.5, 47.64, 2.4, 2.54, 0xFFFFDE4A);
        piece("doll_wardrobe", "the doll's wardrobe", HideRoom.MINI, HARD).in(30, 5, 45).out(29, 5, 45).plays(Fun.SWISH)
                .set(30, 5, 45, ClubhousePlanner.AIR).set(30, 6, 45, ClubhousePlanner.AIR)
                .shell(UP, "minecraft:cherry_planks", 30, 5, 45, 30.98, 7, 46).panel(W, 45.06, 45.48, 5.08, 6.92, 0xFFE9A7B8)
                .panel(W, 45.52, 45.94, 5.08, 6.92, 0xFFE9A7B8).over().panel(W, 45.4, 45.45, 5.9, 6.1, GILT)
                .panel(W, 45.55, 45.6, 5.9, 6.1, GILT);
        piece("toadstool_stem", "in the toadstool's stem", HideRoom.MINI, HARD).low().in(28, 1, 54).out(27, 1, 54).plays(Fun.KNOCK)
                .set(28, 1, 54, ClubhousePlanner.AIR).shell(UP, ClubhousePlanner.STEM, 28, 1, 54, 29, 2, 55)
                .panel(W, 54.24, 54.76, 1, 1.72, 0xFFC98A5A).over().panel(W, 54.4, 54.6, 1.36, 1.56, LIT)
                .panel(W, 54.66, 54.71, 1.3, 1.35, GILT);
        HidePiece cellar = piece("cheese_cellar", "the cellar of the Mouse House", HideRoom.MINI, NORMAL).low()
                .in(23, 1, 58, 23, 1, 56, 24, 1, 56, 24, 1, 58).out(26, 1, 57).plays(Fun.SQUEAK);
        for (int i = 23; i <= 25; i++) {
            for (int k = i == 25 ? 57 : 56; k <= (i == 25 ? 57 : 58); k++) {
                cellar.set(i, 1, k, ClubhousePlanner.AIR);
            }
        }
        cellar.set(23, 0, 57, WARM).turned(concrete("yellow"), 24.6, 1, 56.4, 0.4, 0.22, 0.4, 45)
                .turned(concrete("orange"), 24.6, 1.22, 56.4, 0.3, 0.16, 0.3, 20).turned(concrete("yellow"), 24.7, 1, 58.6, 0.4, 0.22,
                        0.4, 10);
        HidePiece dungeon = piece("castle_dungeon", "the throne room in the little castle", HideRoom.MINI, NORMAL)
                .in(28, 1, 61, 29, 1, 61, 29, 1, 60).out(26, 1, 60).plays(Fun.TUNE);
        for (int i = 28; i <= 29; i++) {
            for (int k = 60; k <= 61; k++) {
                dungeon.set(i, 1, k, ClubhousePlanner.AIR).set(i, 2, k, ClubhousePlanner.AIR).set(i, 0, k, wool("red"));
            }
        }
        dungeon.set(27, 1, 60, ClubhousePlanner.AIR).set(29, 0, 60, WARM)
                .trim(GOLD, 29.4, 1, 61.3, 29.9, 1.2, 61.8).trim(GOLD, 29.8, 1.2, 61.3, 29.9, 1.7, 61.8)
                .trim(wool("red"), 29.42, 1.2, 61.34, 29.8, 1.25, 61.76);
        piece("maze_crawl", "the hole under the maze's hedge", HideRoom.MINI, HARD).low().in(23, 1, 45).out(24, 1, 45).plays(Fun.LEAVES)
                .set(23, 1, 45, ClubhousePlanner.AIR).set(23, 2, 45, LEAVES)
                .shell(UP, "minecraft:green_wool", 23.02, 1, 45.02, 23.98, 2, 45.98).leafy("WE", LEAVES);
        piece("maze_secret", "the secret hole to the maze's middle", HideRoom.MINI, HARD).low().in(21, 1, 48).out(20, 1, 48)
                .plays(Fun.LEAVES).set(21, 1, 48, ClubhousePlanner.AIR).set(21, 2, 48, LEAVES)
                .shell(UP, "minecraft:green_wool", 21.02, 1, 48.02, 21.98, 2, 48.98).leafy("WE", LEAVES);
    }

    // ---- what is not a place ----------------------------------------------------------------------------------------------

    /** The holes one block high that are ways (offsets): the street's doorways and the drains. */
    static List<int[]> ways() {
        List<int[]> out = new ArrayList<>();
        for (int k : DOORWAYS) {
            out.add(new int[]{WALL, 1, k});
        }
        out.add(GATES.get(1).at());
        out.add(GATES.get(2).at());
        out.add(new int[]{27, 1, 60}); // the little castle's door, the cellar's, and into the dark under the stairs
        out.add(new int[]{25, 1, 57});
        out.add(new int[]{23, 1, 57});
        out.add(new int[]{24, 1, 57});
        out.add(new int[]{26, 1, 50});
        return out;
    }

    /** The air in the wall between the rooms: rooms of the house too, for whoever is in it. */
    static List<Box> air(Box box) {
        int x = box.minX() + WALL;
        int y = box.minY() + 1;
        int z = box.minZ();
        return List.of(new Box(x, y, z + STREET_Z0, x, y, z + STREET_Z1), new Box(x, y, z + 44, x, y, z + 44));
    }

    /** What the pictures of the ways down are called, and of the tables ({@code tiny.<n>.bottle}, {@code tiny.<n>.cake}). */
    static final String DRAIN = "drain.";
    static final String TABLE = "tiny.";

    /**
     * The ways down that are really open in {@code site}: in a room its owner saved a wall or a pillar may be whole again, or
     * something may stand where the bubble lets one out.
     */
    static List<Gate> open(ClubhouseSite site) {
        Box box = site.box();
        WalkGrid grid = HidePlaces.grid(site);
        List<Gate> out = new ArrayList<>();
        for (Gate g : GATES) {
            WalkGrid.Cell in = grid.at(HidePlace.point(box, g.at()));
            WalkGrid.Cell back = grid.at(HidePlace.point(box, g.back()));
            if (in != null && !in.seat() && back != null && !back.seat() && back.y() == box.minY() + g.back()[1]) {
                out.add(g);
            }
        }
        return List.copyOf(out);
    }

    /** The drains' looks in the house of {@code box}, while there is a town to go down to. */
    static List<ClubhousePlanner.Prop> drains(Box box) {
        return drains(box, GATES);
    }

    /** Those of {@code gates} alone. */
    static List<ClubhousePlanner.Prop> drains(Box box, List<Gate> gates) {
        HidePiece p = new HidePiece("x", "", HideRoom.MICE, EASY);
        String copper = "minecraft:waxed_cut_copper";
        for (Gate g : gates) {
            switch (g.key()) {
                case "meadow" -> { // a ring of copper round a dark hole in the grass, flowers round it
                    double x = 30.5;
                    double z = 56.5;
                    for (int n = 0; n < 8; n++) {
                        double r = Math.toRadians(45 * n);
                        p.turned(copper, x + 0.4 * Math.cos(r), 1.05, z + 0.4 * Math.sin(r), 0.14, 0.12, 0.34, 45 * n);
                    }
                    p.turned(concrete("black"), x, 1.05, z, 0.7, 0.03, 0.7, 0).turned(concrete("black"), x, 1.05, z, 0.7, 0.03, 0.7, 45);
                    p.item("PINK_TULIP", 30.85, 1.3, 55.7, 0, 0.5, "face").item("OXEYE_DAISY", 30.8, 1.3, 57.3, 0, 0.5, "face")
                            .item("CORNFLOWER", 29.8, 1.28, 57.2, 0, 0.45, "face");
                }
                case "path" -> pipe(p, E, 17, 44); // a copper pipe's mouth in the wall, a mouse over it
                default -> { // and one on each side of the hearth's pillar
                    pipe(p, E, 3, 16);
                    pipe(p, S, 17, 2);
                }
            }
        }
        return at(box, p, DRAIN);
    }

    private static void pipe(HidePiece p, Side s, double face, int along) {
        String copper = "minecraft:waxed_cut_copper";
        double[][] bars = {{0, 0, 0.12, 1}, {0.88, 0, 1, 1}, {0.12, 0.88, 0.88, 1}, {0.12, 0.76, 0.24, 0.88}, {0.76, 0.76, 0.88, 0.88}};
        for (double[] b : bars) {
            if (s.dx != 0) {
                p.trim(copper, face - 0.02, 1 + b[1], along + b[0], face + 0.05, 1 + b[3], along + b[2]);
            } else {
                p.trim(copper, along + b[0], 1 + b[1], face - 0.02, along + b[2], 1 + b[3], face + 0.05);
            }
        }
        p.art0(s, face, along + 0.5, 2.3, 0.07, MOUSE, INK);
    }

    /** The toadstool tables: a pink bottle to make one small, a cake to make one big, each with its own tap. */
    static List<ClubhousePlanner.Prop> tables(Box box, double[][] where) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        for (int n = 0; n < where.length; n++) {
            HidePiece p = new HidePiece("x", "", HideRoom.MICE, EASY);
            double x = where[n][0];
            double z = where[n][1];
            double r = Math.toRadians(where[n][2]);
            double rx = Math.cos(r); // along the table, to the right of whoever stands before it... or their left: it is a picture
            double rz = Math.sin(r);
            p.turned(ClubhousePlanner.STEM, x, 1, z, 0.2, 0.3, 0.2, where[n][2]);
            p.turned(ClubhousePlanner.CAP, x, 1.3, z, 0.86, 0.1, 0.5, where[n][2]).turned(ClubhousePlanner.CAP, x, 1.4, z, 0.7, 0.04, 0.38,
                    where[n][2]);
            double bx = x - 0.2 * rx;
            double bz = z - 0.2 * rz;
            p.lit().turned(glass("pink"), bx, 1.44, bz, 0.17, 0.18, 0.17, where[n][2]).turned(concrete("pink"), bx, 1.45, bz, 0.13, 0.12,
                    0.13, where[n][2]).turned(glass("white"), bx, 1.62, bz, 0.08, 0.1, 0.08, where[n][2])
                    .turned("minecraft:oak_planks", bx, 1.7, bz, 0.07, 0.05, 0.07, where[n][2]);
            double cx = x + 0.2 * rx;
            double cz = z + 0.2 * rz;
            p.turned("minecraft:cake[bites=0]", cx, 1.44, cz, 0.36, 0.36, 0.36, where[n][2]);
            String key = TABLE + n + ".";
            out.addAll(at(box, p, key));
            out.add(new ClubhousePlanner.Prop(key + "bottle", "INTERACTION", false, box.minX() + bx, box.minY() + 1, box.minZ() + bz, 0f,
                    0.4f, 0.8f, 0.4f, "tap"));
            out.add(new ClubhousePlanner.Prop(key + "cake", "INTERACTION", false, box.minX() + cx, box.minY() + 1, box.minZ() + cz, 0f,
                    0.4f, 0.8f, 0.4f, "tap"));
        }
        return out;
    }

    private static List<ClubhousePlanner.Prop> at(Box box, HidePiece p, String prefix) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        for (ClubhousePlanner.Prop d : p.props) {
            out.add(new ClubhousePlanner.Prop(prefix + d.key().substring((HidePlace.PREFIX + "x.").length()), d.what(), d.block(),
                    box.minX() + d.x(), box.minY() + d.y(), box.minZ() + d.z(), d.yaw(), d.sx(), d.sy(), d.sz(), d.look()));
        }
        return out;
    }
}
