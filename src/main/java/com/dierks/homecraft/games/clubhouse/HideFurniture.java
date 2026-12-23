package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The great house's hiding places, each drawn as a piece of its room's furniture (plan 20; the owner: "really think about
 * some great places and A LOT of them to hide in for hide and seek"): a clock, a cake, a rocket, coats by the door, a
 * waterfall of leaves, a door painted in a hill. What a place needs of the house's blocks is changed when the house is
 * planned ({@link #build}); its pictures are the room's decoration ({@link HidePlaces#decor}). The words they are written
 * in are {@link HidePiece}'s; the rules every one of them keeps are the tests'.
 */
final class HideFurniture extends RoomWords {

    private static final SkillLevel EASY = SkillLevel.EASY;
    private static final SkillLevel NORMAL = SkillLevel.NORMAL;
    private static final SkillLevel HARD = SkillLevel.HARD;
    private static final Side N = Side.NORTH;
    private static final Side S = Side.SOUTH;
    private static final Side W = Side.WEST;
    private static final Side E = Side.EAST;
    private static final Side UP = Side.UP;

    private static final int BLACK = 0xFF15131A;
    private static final int DARK = 0xFF3A2A1E;
    private static final int BROWN = 0xFF7A4E2B;
    private static final int TAN = 0xFFC79A62;
    private static final int CREAM = 0xFFFFF3D6;
    private static final int SNOW = 0xFFF6F6F6;
    private static final int GREY = 0xFF8D929A;
    private static final int STEEL = 0xFFC9CED6;
    private static final int GILT = 0xFFFFC83D;
    private static final int RED = 0xFFD6303A;
    private static final int ROSE = 0xFFF48FB9;
    private static final int PINK = 0xFFFFC2DC;
    private static final int ORANGE = 0xFFFF8F2E;
    private static final int YELLOW = 0xFFFFDE4A;
    private static final int LIME = 0xFF7ED957;
    private static final int GREEN = 0xFF2F9E4B;
    private static final int TEAL = 0xFF2BB7B3;
    private static final int SKY = 0xFF7CCBFF;
    private static final int BLUE = 0xFF2F5FD0;
    private static final int PURPLE = 0xFF8A4FD3;
    /** Hardly there: the edge of a door in a painted wall. */
    private static final int HINT = 0x2C000000;
    private static final int SHADE = 0x50000000;

    private static final String CLOUD = "minecraft:snow_block";
    private static final String HEDGE = "minecraft:flowering_azalea_leaves[distance=7,persistent=true,waterlogged=false]";

    private final List<HidePiece> all = new ArrayList<>();

    private HideFurniture() {
        super(null);
        front();
        barAndFire();
        green();
        den();
        rose();
        dining();
        library();
        gallery();
        bridge();
        skywalk();
        arcade();
        toys();
        party();
        garden();
        mini();
        all.addAll(HideMore.pieces()); // the party floor's own, and the hall's hard ones
        all.addAll(MouseHoles.pieces()); // and those for whoever is small
    }

    /** Every piece, in the order of the walk through the house. */
    static final List<HidePiece> ALL = List.copyOf(new HideFurniture().all);

    /** The house's blocks changed for the places, with the rooms that are switched on. */
    static void build(ClubhousePlanner.Builder b, ClubhousePlanner.Rooms rooms) {
        for (HidePiece p : ALL) {
            if (HidePlaces.stands(p.place(), rooms)) {
                for (HidePiece.Edit e : p.edits) {
                    b.set(e.i(), e.j(), e.k(), e.block());
                }
            }
        }
    }

    private HidePiece piece(String key, String name, HideRoom room, SkillLevel level) {
        HidePiece p = new HidePiece(key, name, room, level);
        all.add(p);
        return p;
    }

    // ---- the front door -------------------------------------------------------------------------------------------

    private void front() {
        piece("clock", "the grandfather clock", HideRoom.FRONT, NORMAL).in(8, 1, 1).out(8, 1, 2).plays(Fun.CLOCK)
                .shell(E, "minecraft:dark_oak_planks", 8.05, 1, 1, 8.95, 3.65, 1.94)
                .panel(S, 8.14, 8.86, 2.78, 3.52, DARK).panel(S, 8.2, 8.8, 1.3, 2.35, GILT)
                .over().panel(S, 8.24, 8.76, 1.34, 2.31, 0xFF241812).panel(S, 8.19, 8.81, 2.83, 3.47, CREAM)
                .over().panel(S, 8.48, 8.52, 1.75, 2.31, GILT).panel(S, 8.38, 8.62, 1.52, 1.76, GILT)
                .panel(E, 1.1, 1.84, 1.15, 3.5, SHADE).panel(W, 1.1, 1.84, 1.15, 3.5, SHADE)
                .item("CLOCK", 8.5, 3.15, 1.975, 0, 0.62, "wall")
                .trim(OAK, 7.98, 3.65, 1, 9.02, 3.8, 2.0).trim(OAK, 8.2, 3.8, 1.2, 8.8, 3.98, 1.85)
                .trim(GOLD, 8.42, 3.98, 1.42, 8.58, 4.14, 1.58);

        HidePiece guard = piece("sentry", "the guard's sentry box", HideRoom.FRONT, EASY).in(23, 1, 1).out(23, 1, 2)
                .plays(Fun.TUNE).shell(E, "minecraft:white_wool", 23.04, 1.5, 1, 23.96, 3.35, 1.95)
                .stripes("SWE", 0.12, BLUE).over()
                .panel(S, 23.2, 23.8, 1.5, 3.1, 0xFF1D2A55);
        guard.over().panel(S, 23.28, 23.72, 1.5, 2.12, RED).panel(S, 23.38, 23.62, 2.12, 2.44, 0xFFEFC19B)
                .panel(S, 23.36, 23.64, 2.44, 2.98, BLACK) // a toy guard is painted in it, in his tall hat
                .over().panel(S, 23.47, 23.53, 1.5, 2.1, SNOW).panel(S, 23.43, 23.46, 2.28, 2.33, BLACK)
                .panel(S, 23.54, 23.57, 2.28, 2.33, BLACK).over().panel(S, 23.28, 23.72, 1.72, 1.78, GILT)
                .trim(wool("blue"), 22.98, 3.35, 0.98, 24.02, 3.55, 2.0).trim(wool("blue"), 23.18, 3.55, 1.16, 23.82, 3.8, 1.82)
                .trim(wool("blue"), 23.36, 3.8, 1.34, 23.64, 4.05, 1.64).trim(GOLD, 23.43, 4.05, 1.42, 23.57, 4.19, 1.56);

        HidePiece coats = piece("coats", "the coats by the front door", HideRoom.FRONT, EASY).in(10, 1, 1, 11, 1, 1)
                .out(10, 1, 2).plays(Fun.SWISH).shell(E, "minecraft:brown_wool", 10, 1.42, 1, 12, 2.72, 1.9);
        int[] cloth = {RED, YELLOW, BLUE, 0xFF3E8E41, ROSE, 0xFF9C5BD1};
        for (int n = 0; n < cloth.length; n++) {
            double x = 10.03 + n * 0.328;
            coats.panel(S, x, x + 0.3, n % 2 == 0 ? 1.42 : 1.58, 2.6, cloth[n]);
        }
        coats.over();
        for (int n = 0; n < cloth.length; n++) {
            double x = 10.03 + n * 0.328;
            coats.panel(S, x + 0.14, x + 0.16, n % 2 == 0 ? 1.42 : 1.58, 2.5, SHADE).panel(S, x + 0.17, x + 0.21, 1.9, 1.94, GILT)
                    .panel(S, x + 0.17, x + 0.21, 2.15, 2.19, GILT).panel(S, x, x + 0.05, 1.7, 2.45, 0x38000000);
        }
        coats.trim(OAK, 10, 2.72, 1.0, 12, 2.86, 1.12);
        String[] hats = {"LEATHER_HELMET", "GOLDEN_HELMET", "LEATHER_HELMET"};
        for (int n = 0; n < hats.length; n++) {
            coats.item(hats[n], 10.4 + n * 0.62, 2.98, 1.3, 0, 0.5, "wall");
        }
        for (int n = 0; n < 5; n++) { // the boots under them stand still: one pair may not
            coats.item("LEATHER_BOOTS", 10.2 + n * 0.4, 1.16, 1.86, 0, 0.36, "wall");
        }

        piece("parcels", "the parcels by the door", HideRoom.FRONT, EASY).in(20, 1, 1, 21, 1, 1).out(21, 1, 2)
                .set(20, 1, 2, wool("light_blue"))
                .trim(wool("yellow"), 20.42, 1, 1.985, 20.58, 2.015, 3.015).trim(wool("yellow"), 19.985, 1, 2.42, 21.015, 2.015, 2.58)
                .turned(wool("pink"), 20.45, 2, 2.5, 0.6, 0.45, 0.6, 18).turned(wool("white"), 20.45, 2, 2.5, 0.62, 0.46, 0.1, 18)
                .turned(wool("white"), 20.45, 2, 2.5, 0.1, 0.46, 0.62, 18);
    }

    // ---- the 19th Hole --------------------------------------------------------------------------------------------

    private void barAndFire() {
        piece("barrel", "the root-beer barrel", HideRoom.BAR, NORMAL).in(6, 1, 1).out(6, 1, 2).plays(Fun.BUBBLES)
                .round(UP, "minecraft:spruce_planks", 6.5, 1.5, 0.49, 1, 2.95)
                .band("SWE", 1.28, 1.4, 0xFF4B4F57).band("SWE", 2.5, 2.62, 0xFF4B4F57).band("SWE", 1.9, 1.98, 0xFF4B4F57)
                .panel(S, 6.4, 6.6, 2.1, 2.3, BLACK) // (the last box's south side: the bung)
                .trim(OAK, 6.12, 2.95, 1.12, 6.88, 3.02, 1.88)
                .turned("minecraft:gold_block", 6.5, 1.5, 2.06, 0.1, 0.1, 0.16, 0);

        piece("bar", "behind the bar", HideRoom.BAR, EASY).in(2, 1, 6, 3, 1, 5, 2, 1, 5).out(2, 1, 10);

        HidePiece screen = piece("screen", "the folding screen", HideRoom.BAR, NORMAL).in(1, 1, 1).out(2, 1, 1)
                .plays(Fun.SWISH).shell(N, "minecraft:white_concrete", 1, 1, 1, 1.94, 3, 2);
        for (double z : new double[]{1, 1.31, 1.64, 1.95}) {
            screen.panel(E, z, z + 0.05, 1, 3, BROWN);
        }
        screen.panel(E, 1, 2, 2.93, 3, BROWN).panel(E, 1, 2, 1, 1.08, BROWN).over().panel(E, 1.12, 1.9, 1.9, 1.94, 0xFF6B4A35)
                .panel(E, 1.55, 1.59, 1.6, 2.5, 0xFF6B4A35)
                .over().panel(E, 1.42, 1.72, 2.4, 2.62, ROSE).panel(E, 1.5, 1.86, 2.2, 2.36, PINK)
                .panel(E, 1.12, 1.28, 1.94, 2.06, ROSE).panel(E, 1.7, 1.84, 1.8, 1.9, PINK);

        HidePiece logs = piece("logs", "the log store", HideRoom.FIRESIDE, NORMAL).in(1, 1, 11).out(2, 1, 11)
                .plays(Fun.KNOCK).shell(UP, "minecraft:dark_oak_planks", 1, 1, 11, 1.95, 3, 12);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 2; c++) {
                double z = 11.02 + c * 0.49;
                logs.panel(E, z, z + 0.46, 1.02 + r * 0.49, 1.48 + r * 0.49, r == 2 && c == 0 ? 0xFF1A120C : BROWN);
            }
        }
        logs.over();
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 2; c++) {
                if (r != 2 || c != 0) { // one log is missing: a hole to look out of
                    double z = 11.09 + c * 0.49;
                    logs.panel(E, z, z + 0.32, 1.09 + r * 0.49, 1.41 + r * 0.49, TAN);
                }
            }
        }
        logs.over();
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 2; c++) {
                if (r != 2 || c != 0) {
                    double z = 11.19 + c * 0.49;
                    logs.panel(E, z, z + 0.12, 1.19 + r * 0.49, 1.31 + r * 0.49, 0xFF9C6D3C);
                }
            }
        }

        piece("basket", "the wood basket", HideRoom.FIRESIDE, NORMAL).in(1, 1, 17).out(1, 1, 18).plays(Fun.KNOCK)
                .shell(UP, "minecraft:bamboo_mosaic", 1.02, 1, 17.02, 1.92, 2.72, 17.94)
                .band("ES", 1.0, 1.14, 0xFFA7793B).band("ES", 2.58, 2.72, 0xFFA7793B).band("ES", 1.78, 1.86, 0x60704A1E)
                .turned("minecraft:spruce_log[axis=y]", 1.3, 2.5, 17.3, 0.26, 0.62, 0.26, 12)
                .turned("minecraft:birch_log[axis=y]", 1.66, 2.5, 17.35, 0.24, 0.5, 0.24, 40)
                .turned("minecraft:oak_log[axis=y]", 1.45, 2.5, 17.68, 0.26, 0.7, 0.26, -20);

        piece("armchair", "behind the big armchair", HideRoom.FIRESIDE, EASY).in(6, 1, 12).out(6, 1, 11);

        for (boolean west : new boolean[]{true, false}) {
            int x = west ? 8 : 23;
            piece(west ? "leaves_west" : "leaves_east", west ? "the waterfall of leaves by the bar"
                    : "the waterfall of leaves by the dining room", HideRoom.LEAVES, NORMAL).in(x, 1, 9, x, 1, 10)
                    .out(west ? 9 : 22, 1, 9).plays(Fun.LEAVES)
                    .shell(UP, "minecraft:green_wool", x + 0.08, 1, 9, x + 0.92, 5, 11).leafy("WE", HEDGE);
        }
        piece("pillar_west", "behind the west pillar", HideRoom.BAR, EASY).in(7, 1, 12).out(7, 1, 11);
        piece("pillar_east", "behind the east pillar", HideRoom.DINING, EASY).in(24, 1, 12).out(24, 1, 11);
    }

    // ---- the putting green ----------------------------------------------------------------------------------------

    private void green() {
        piece("hill_cupboard", "the cupboard in the hill, under the stairs", HideRoom.GREEN, HARD)
                .in(7, 1, 20, 6, 1, 20, 7, 1, 21, 6, 1, 21, 6, 1, 22).out(6, 1, 23).plays(Fun.KNOCK)
                .dig(6, 7, 20, 21).dig(6, 6, 22, 22).set(6, 0, 20, WARM)
                .set(6, 1, 21, carpet("red")).set(7, 1, 21, carpet("red")).set(6, 1, 20, carpet("yellow")).set(7, 1, 20,
                        carpet("yellow"))
                .shell(W, "minecraft:lime_wool", 6, 1, 22, 7, 3, 23)
                .panel(S, 6.16, 6.84, 1, 2.7, HINT).panel(S, 6.26, 6.74, 2.7, 2.84, HINT)
                .over().panel(S, 6.68, 6.74, 1.8, 1.86, GILT) // the knob gives it away
                .turned("minecraft:spruce_planks", 7.7, 1.06, 20.35, 0.4, 0.42, 0.4, 20)
                .item("LANTERN", 7.7, 1.68, 20.35, 40, 0.5, "face");

        piece("windmill", "the mini-golf windmill", HideRoom.GREEN, NORMAL).in(6, 1, 29).out(6, 1, 28).plays(Fun.SQUEAK)
                .shell(W, "minecraft:white_concrete", 6.05, 1, 29.05, 6.95, 3.25, 29.95)
                .band("NWE", 1, 1.16, RED).over().panel(N, 6.28, 6.72, 1, 2.2, GREEN).panel(E, 29.3, 29.7, 2.1, 2.5, DARK)
                .over().panel(N, 6.32, 6.68, 1.04, 2.16, 0xFF3FBF5F).over().panel(N, 6.6, 6.65, 1.55, 1.61, GILT)
                .panel(E, 29.34, 29.66, 2.14, 2.46, SKY)
                .trim(wool("red"), 5.98, 3.25, 28.98, 7.02, 3.5, 30).trim(wool("red"), 6.16, 3.5, 29.16, 6.84, 3.78, 29.84)
                .trim(wool("red"), 6.34, 3.78, 29.34, 6.66, 4.05, 29.66)
                .sail("minecraft:birch_planks", 6.5, 2.95, 28.93, 1.9, 0.2, 0.04, 180)
                .sail("minecraft:birch_planks", 6.5, 2.95, 28.92, 0.2, 1.9, 0.04, 180)
                .trim(GOLD, 6.42, 2.87, 28.84, 6.58, 3.03, 29.05);

        HidePiece bag = piece("golf_bag", "the giant golf bag", HideRoom.GREEN, NORMAL).in(1, 1, 24).out(2, 1, 24)
                .plays(Fun.KNOCK).round(UP, "minecraft:red_wool", 1.5, 24.5, 0.48, 1.06, 2.95);
        bag.band("ES", 1.3, 1.42, 0xFF1F6B3A).band("ES", 1.9, 2.02, 0xFF1F6B3A).band("ES", 2.5, 2.62, 0xFF1F6B3A)
                .band("ES", 2.8, 2.95, DARK).over().mid("ES", -0.06, 0.06, 1.1, 2.8, 0xA01F6B3A);
        for (int m = 0; m < 4; m++) {
            bag.turned("minecraft:iron_block", 1.28 + 0.16 * m, 2.9, 24.36 + 0.13 * ((m * 2) % 3), 0.05, 0.62 + 0.13 * (m % 3), 0.05,
                    0).turned(m % 2 == 0 ? "minecraft:iron_block" : "minecraft:dark_oak_planks", 1.32 + 0.16 * m,
                    3.5 + 0.13 * (m % 3), 24.36 + 0.13 * ((m * 2) % 3), 0.24, 0.14, 0.1, 30 * m);
        }

        piece("golf_hill", "the door in the golf hills", HideRoom.GREEN, HARD).in(4, 1, 30).out(4, 1, 29).plays(Fun.KNOCK)
                .dig(4, 4, 30, 30).shell(E, "minecraft:lime_wool", 4, 1, 30, 5, 3, 31)
                .panel(N, 4.14, 4.86, 1, 2.72, HINT).over().panel(N, 4.2, 4.26, 1.8, 1.86, GILT);

        HidePiece booth = piece("ticket_booth", "the ticket booth", HideRoom.GREEN, NORMAL).in(7, 1, 30).out(7, 1, 29)
                .plays(Fun.COINS).shell(W, "minecraft:red_concrete", 7.03, 1, 30.04, 7.97, 3, 30.98)
                .panel(N, 7.16, 7.84, 1.95, 2.72, DARK).panel(E, 30.2, 30.8, 1.95, 2.72, DARK)
                .panel(N, 7.03, 7.97, 1.78, 1.9, GILT).panel(E, 30.04, 30.98, 1.78, 1.9, GILT);
        booth.over().panel(N, 7.16, 7.34, 2.0, 2.72, 0xFF8E1F2A).panel(N, 7.66, 7.84, 2.0, 2.72, 0xFF8E1F2A)
                .panel(E, 30.2, 30.36, 2.0, 2.72, 0xFF8E1F2A).panel(E, 30.64, 30.8, 2.0, 2.72, 0xFF8E1F2A)
                .panel(N, 7.3, 7.7, 1.25, 1.55, YELLOW).panel(E, 30.3, 30.7, 1.25, 1.55, YELLOW)
                .over().panel(N, 7.38, 7.62, 1.32, 1.48, ORANGE).panel(E, 30.38, 30.62, 1.32, 1.48, ORANGE);
        for (int m = 0; m < 5; m++) {
            booth.trim(wool(m % 2 == 0 ? "red" : "white"), 6.9 + m * 0.22, 3, 29.86, 7.12 + m * 0.22, 3.2, 31);
        }
        booth.trim(GOLD, 6.9, 3.2, 29.86, 8.0, 3.28, 31);
    }

    // ---- the star den ---------------------------------------------------------------------------------------------

    private void den() {
        HidePiece stars = piece("stars", "behind the stars", HideRoom.DEN, HARD).in(15, 1, 26, 16, 1, 26, 14, 1, 26, 17, 1, 26)
                .out(17, 1, 27).plays(Fun.SWISH).dig(14, 17, 26, 26).set(15, 0, 26, WARM)
                .set(14, 4, 26, WARM).set(17, 4, 26, WARM)
                .shell(UP, DEEP_CLOTH, 14, 1, 26, 18, 3, 26.98).folds("S", 0.25).over();
        double[][] at = {{14.3, 2.6}, {14.75, 1.7}, {15.3, 2.35}, {15.8, 1.4}, {16.3, 2.7}, {16.7, 1.9}, {17.2, 2.4}, {17.65, 1.6}};
        for (double[] s : at) {
            stars.panel(S, s[0] - 0.05, s[0] + 0.05, s[1] - 0.05, s[1] + 0.05, YELLOW);
        }
        stars.over();
        for (int m = 0; m < at.length; m += 3) {
            stars.panel(S, at[m][0] - 0.1, at[m][0] + 0.1, at[m][1] - 0.02, at[m][1] + 0.02, CREAM)
                    .panel(S, at[m][0] - 0.02, at[m][0] + 0.02, at[m][1] - 0.1, at[m][1] + 0.1, CREAM);
        }

        piece("cushion_fort", "the cushion fort", HideRoom.DEN, EASY).in(14, 1, 27).out(14, 1, 28).plays(Fun.SQUEAK)
                .shell(UP, "minecraft:light_blue_wool", 14, 1.45, 27, 15, 2.78, 27.95).folds("SE", 0.17)
                .over().band("SE", 1.45, 1.55, PINK).over().panel(S, 14.22, 14.42, 1.95, 2.15, YELLOW)
                .panel(S, 14.6, 14.78, 2.3, 2.48, SNOW).panel(S, 14.58, 14.74, 1.72, 1.88, ROSE)
                .turned(wool("magenta"), 14.5, 2.78, 27.5, 0.8, 0.22, 0.7, 14).turned(wool("yellow"), 14.45, 3, 27.45, 0.5, 0.18,
                        0.5, -20);

        piece("cushions", "the other end of the cushions", HideRoom.DEN, EASY).in(17, 1, 27).out(17, 1, 28);
        piece("rainbow_corner", "the den's rainbow corner", HideRoom.DEN, EASY).in(14, 1, 30).out(14, 1, 29);
    }

    private static final String DEEP_CLOTH = "minecraft:blue_wool";

    // ---- the Rose Corner ------------------------------------------------------------------------------------------

    private void rose() {
        HidePiece shoes = piece("shoe_cupboard", "the princess's shoe cupboard, under the stairs", HideRoom.ROSE, NORMAL)
                .in(24, 1, 20, 25, 1, 20, 24, 1, 21, 25, 1, 21, 25, 1, 22).out(25, 1, 23).plays(Fun.KNOCK)
                .dig(24, 25, 20, 21).dig(25, 25, 22, 22).set(25, 0, 20, PINKLAMP)
                .set(24, 1, 20, carpet("pink")).set(25, 1, 20, carpet("pink")).set(24, 1, 21, carpet("magenta"))
                .set(25, 1, 21, carpet("magenta"))
                .shell(E, "minecraft:pink_concrete", 25, 1, 22, 26, 3, 22.98).stripes("S", 0.1, 0xFFFFF0F6)
                .over().panel(S, 25.02, 25.1, 1, 3, 0xFFC94F86).panel(S, 25.9, 25.98, 1, 3, 0xFFC94F86)
                .panel(S, 25.02, 25.98, 2.9, 3, 0xFFC94F86).panel(S, 25.78, 25.85, 1.85, 1.93, GILT);
        String[] shoe = {"GOLDEN_BOOTS", "LEATHER_BOOTS", "DIAMOND_BOOTS", "GOLDEN_BOOTS", "IRON_BOOTS", "LEATHER_BOOTS"};
        for (int m = 0; m < shoe.length; m++) { // two shelves of tiny shoes on the back wall
            shoes.item(shoe[m], 24.3 + 0.55 * (m % 3), m < 3 ? 1.72 : 2.4, 20.1, 0, 0.34, "wall");
        }
        shoes.trim("minecraft:cherry_planks", 24, 1.5, 20, 26, 1.55, 20.25).trim("minecraft:cherry_planks", 24, 2.18, 20, 26, 2.23,
                20.25);

        piece("cubicle", "the changing cubicle", HideRoom.ROSE, EASY).in(29, 1, 29, 30, 1, 29).out(28, 1, 29)
                .plays(Fun.SWISH).shell(N, "minecraft:pink_wool", 29.05, 1.5, 29.05, 31, 3.4, 30).folds("NW", 0.16)
                .over().band("NW", 1.5, 1.6, 0xFFFFF0F6)
                .trim(GOLD, 28.98, 3.4, 29.0, 31, 3.48, 29.08).trim(GOLD, 28.98, 3.4, 29.0, 29.06, 3.48, 30);

        // opposite the mirror
        HidePiece rail = piece("dress_rail", "in the dress rail", HideRoom.ROSE, EASY).in(26, 1, 23, 27, 1, 23)
                .out(26, 1, 24).plays(Fun.SWISH).shell(W, "minecraft:magenta_wool", 26.05, 1.35, 23.12, 27.95, 2.75, 23.88);
        int[] dress = {ROSE, SKY, YELLOW, 0xFFC79BFF, LIME, PINK};
        for (Side s : new Side[]{S, N}) {
            for (int m = 0; m < 4; m++) {
                double x = 26.07 + m * 0.47;
                int c = dress[(m + (s == N ? 3 : 0)) % dress.length];
                rail.panel(s, x, x + 0.45, 1.35, 1.95, c).panel(s, x + 0.09, x + 0.36, 1.95, 2.2, c)
                        .panel(s, x + 0.13, x + 0.32, 2.2, 2.62, c);
            }
        }
        rail.over();
        for (Side s : new Side[]{S, N}) {
            for (int m = 0; m < 4; m++) {
                double x = 26.07 + m * 0.47;
                rail.panel(s, x + 0.11, x + 0.34, 2.17, 2.24, GILT).panel(s, x, x + 0.45, 1.35, 1.42, 0xC0FFFFFF)
                        .panel(s, x + 0.2, x + 0.25, 1.42, 2.17, 0x30FFFFFF);
            }
        }
        rail.trim(GOLD, 26, 2.78, 23.46, 28, 2.86, 23.54).trim(GOLD, 26, 1, 23.46, 26.06, 2.86, 23.54)
                .trim(GOLD, 27.94, 1, 23.46, 28, 2.86, 23.54);

        piece("blossom_tree", "the hollow blossom tree", HideRoom.ROSE, NORMAL).in(30, 1, 23).out(29, 1, 23)
                .plays(Fun.LEAVES).shell(UP, "minecraft:cherry_log[axis=y]", 30.05, 1, 23.05, 31, 4, 23.95)
                .panel(W, 23.05, 23.13, 1, 4, 0x30000000).panel(W, 23.8, 23.95, 1, 4, 0x38000000)
                .over().art(W, 23.5, 2.45, 0.09, new String[]{".pp.pp.", "ppppppp", "ppkkkpp", ".pkkkp.", "..pkp..", "...p..."},
                        Map.of('p', ROSE, 'k', BLACK)) // a heart to look out of
                .trim("minecraft:cherry_log[axis=y]", 29.86, 1, 23.12, 30.05, 1.3, 23.4)
                .trim("minecraft:cherry_log[axis=y]", 30.2, 1, 22.86, 30.55, 1.24, 23.05)
                .blossom(29.7, 3.5, 22.95, 0.9);

        HidePiece hats = piece("hat_boxes", "the hat-box tower", HideRoom.ROSE, NORMAL).in(24, 1, 24).out(25, 1, 24)
                .plays(Fun.SQUEAK);
        String[] box = {"pink", "white", "magenta", "light_blue"};
        double[][] tier = {{0.49, 1, 1.62}, {0.44, 1.62, 2.18}, {0.4, 2.18, 2.72}, {0.33, 2.72, 3.1}};
        hats.round(UP, concrete(box[0]), 24.5, 24.5, tier[0][0], tier[0][1], tier[0][2]);
        for (int m = 1; m < tier.length; m++) {
            double r = tier[m][0];
            double s = r * 0.72;
            hats.more(concrete(box[m]), 24.5 - r, tier[m][1], 24.5 - s, 24.5 + r, tier[m][2], 24.5 + s)
                    .more(concrete(box[m]), 24.5 - s, tier[m][1], 24.5 - r, 24.5 + s, tier[m][2], 24.5 + r);
        }
        hats.band("SWEN", 1.44, 1.62, 0x40000000);
        for (int m = 0; m < tier.length; m++) { // each lid's edge, a ribbon down its front
            double r = tier[m][0] + 0.02;
            hats.trim(concrete(box[(m + 1) % 4]), 24.5 - r, tier[m][2] - 0.13, 24.5 - r * 0.74, 24.5 + r, tier[m][2] - 0.02,
                    24.5 + r * 0.74);
        }
        hats.turned(wool("yellow"), 24.5, 3.1, 24.5, 0.34, 0.12, 0.12, 45).turned(wool("yellow"), 24.5, 3.1, 24.5, 0.34, 0.12, 0.12,
                -45);
    }

    // ---- the dining room ------------------------------------------------------------------------------------------

    private void dining() {
        piece("oven", "the baker's oven", HideRoom.DINING, NORMAL).in(24, 1, 1).out(24, 1, 2).plays(Fun.KNOCK)
                .shell(E, "minecraft:quartz_bricks", 24.02, 1, 1, 25, 3.1, 1.97)
                .panel(S, 24.14, 24.88, 1.5, 2.55, 0xFF4B4F57).panel(S, 24.24, 24.78, 2.55, 2.65, 0xFF4B4F57)
                .over().panel(S, 24.2, 24.82, 1.56, 2.5, 0xFF1A0F0A).over().panel(S, 24.26, 24.76, 1.58, 1.76, ORANGE)
                .panel(S, 24.34, 24.68, 1.76, 1.9, YELLOW).panel(S, 24.2, 24.82, 1.95, 1.99, GREY)
                .item("BREAD", 24.51, 2.16, 2.0, 0, 0.42, "wall")
                .trim("minecraft:quartz_bricks", 23.96, 3.1, 1, 25.06, 3.24, 2.04)
                .trim("minecraft:quartz_bricks", 24.26, 3.24, 1.1, 24.76, 5, 1.6)
                .trim("minecraft:iron_block", 24.14, 1.36, 1.97, 24.88, 1.44, 2.12);

        HidePiece china = piece("china_cupboard", "the china cupboard", HideRoom.DINING, NORMAL).in(30, 1, 1).out(29, 1, 1)
                .plays(Fun.PLATES).shell(E, "minecraft:birch_planks", 30.04, 1, 1, 31, 3.2, 1.96)
                .panel(W, 1.06, 1.46, 1.12, 3.08, CREAM).panel(W, 1.5, 1.9, 1.12, 3.08, CREAM)
                .panel(S, 30.12, 30.5, 1.12, 3.08, CREAM).panel(S, 30.54, 30.94, 1.12, 3.08, CREAM).over();
        for (int r = 0; r < 3; r++) {
            for (Side s : new Side[]{W, S}) {
                double base = s == W ? 1.15 : 30.2;
                for (int c = 0; c < 2; c++) {
                    double a = base + c * 0.44;
                    china.panel(s, a, a + 0.22, 1.45 + r * 0.55, 1.67 + r * 0.55, r == 1 ? ROSE : BLUE);
                }
            }
        }
        china.over();
        for (int r = 0; r < 3; r++) {
            for (Side s : new Side[]{W, S}) {
                double base = s == W ? 1.15 : 30.2;
                for (int c = 0; c < 2; c++) {
                    double a = base + c * 0.44;
                    china.panel(s, a + 0.05, a + 0.17, 1.5 + r * 0.55, 1.62 + r * 0.55, SNOW);
                }
            }
        }
        china.panel(W, 1.44, 1.47, 1.95, 2.1, GILT).panel(W, 1.49, 1.52, 1.95, 2.1, GILT)
                .trim("minecraft:birch_planks", 29.98, 3.2, 1, 31, 3.34, 2.02);

        piece("dining_curtains", "the dining-room curtains", HideRoom.DINING, NORMAL).in(30, 1, 8, 30, 1, 9).out(29, 1, 8)
                .plays(Fun.SWISH).shell(N, "minecraft:red_wool", 30.1, 1, 8, 31, 4, 10).folds("WNS", 0.17)
                .over().band("WNS", 1, 1.1, GILT).trim(GOLD, 30.02, 4, 7.9, 30.12, 4.1, 10.1);

        HidePiece pot = piece("soup_pot", "the giant soup pot", HideRoom.DINING, NORMAL).in(30, 1, 21).out(30, 1, 22)
                .plays(Fun.BUBBLES).round(UP, "minecraft:waxed_copper_block", 30.5, 21.5, 0.49, 1, 2.75);
        pot.band("NSW", 2.55, 2.75, 0xFF9A4B2A).band("NSW", 1, 1.14, 0xFF7E3B20).band("NSW", 1.62, 1.68, 0x60FFFFFF)
                .trim("minecraft:waxed_cut_copper", 29.82, 2.2, 21.36, 30.02, 2.34, 21.64)
                .turned("minecraft:waxed_cut_copper", 30.44, 2.86, 21.46, 0.94, 0.09, 0.94, 24)
                .turned("minecraft:gold_block", 30.44, 2.95, 21.46, 0.16, 0.14, 0.16, 24);

        piece("chairs_north", "between the chairs of the first table", HideRoom.DINING, EASY).in(29, 1, 6).out(30, 1, 6);
        piece("chairs_south", "between the chairs of the second table", HideRoom.DINING, EASY).in(29, 1, 13).out(30, 1, 13);
        piece("feast_table", "behind the Feast Pot's table", HideRoom.DINING, EASY).in(30, 1, 19).out(30, 1, 20);
    }

    // ---- upstairs -------------------------------------------------------------------------------------------------

    private void library() {
        HidePiece tent = piece("book_tent", "the reading tent", HideRoom.LIBRARY, NORMAL).in(2, 6, 29, 3, 6, 29).out(3, 6, 28)
                .plays(Fun.SWISH).shell(W, "minecraft:white_wool", 2.02, 6, 29.02, 3.98, 7.95, 30).stripes("NE", 0.16, SKY)
                .over().panel(N, 2.62, 3.38, 6, 7.5, 0xFF2B4C78).over().panel(N, 2.98, 3.02, 6, 7.5, 0xFF16304F)
                .panel(N, 2.62, 2.7, 6, 7.5, 0x40FFFFFF);
        for (int m = 0; m < 5; m++) { // its roof goes up in steps to the ridge
            tent.trim(wool(m % 2 == 0 ? "light_blue" : "white"), 1.98 + m * 0.2, 7.95 + m * 0.2, 28.98, 4.02 - m * 0.2,
                    8.15 + m * 0.2, 30);
        }
        for (int m = 0; m < 6; m++) {
            tent.item(m % 2 == 0 ? "GLOWSTONE_DUST" : "GOLD_NUGGET", 2.1 + m * 0.36, 7.86 - 0.08 * (m % 2), 28.96, 180, 0.2, "wall");
        }

        HidePiece globe = piece("globe", "the globe", HideRoom.LIBRARY, NORMAL).in(2, 6, 24).out(3, 6, 24).plays(Fun.SQUEAK)
                .shell(UP, "minecraft:light_blue_concrete", 2.02, 6.55, 24.04, 3.1, 8.0, 24.96)
                .more("minecraft:light_blue_concrete", 2.06, 6.7, 23.9, 3.0, 7.85, 25.1)
                .more("minecraft:light_blue_concrete", 2.1, 6.4, 24.1, 2.96, 8.15, 24.9)
                .more("minecraft:dark_oak_planks", 2.08, 6, 24.08, 2.92, 6.5, 24.92);
        globe.on(2.02, 6.55, 24.04, 3.1, 8.0, 24.96).panel(E, 24.16, 24.52, 7.1, 7.72, 0xFF5BBF5A)
                .panel(E, 24.3, 24.44, 6.85, 7.1, 0xFF5BBF5A).panel(E, 24.6, 24.84, 6.9, 7.3, 0xFFE2C36B)
                .panel(E, 24.62, 24.8, 7.6, 7.8, SNOW)
                .on(2.06, 6.7, 23.9, 3.0, 7.85, 25.1).panel(N, 2.3, 2.75, 7.0, 7.5, 0xFF5BBF5A).panel(N, 2.2, 2.4, 7.5, 7.7,
                        0xFFE2C36B).panel(S, 2.35, 2.8, 7.1, 7.6, 0xFF5BBF5A)
                .trim(GOLD, 2.4, 8.15, 24.4, 2.6, 8.35, 24.6);

        piece("reading_chair", "behind the reading chair", HideRoom.LIBRARY, EASY).in(2, 6, 15).out(2, 6, 14);
    }

    private void gallery() {
        piece("tea_curtains", "behind the tea-room curtains", HideRoom.GALLERY, NORMAL)
                .in(30, 6, 4, 30, 6, 3, 30, 6, 5).out(29, 6, 4).plays(Fun.SWISH)
                .shell(N, "minecraft:pink_wool", 30.12, 6, 3, 31, 10, 6).folds("WNS", 0.18).over().band("WNS", 6, 6.12, 0xFFFFF0F6)
                .trim(GOLD, 30.04, 10, 2.9, 30.14, 10.1, 6.1);
        piece("sunset_curtains", "behind the sunset curtains", HideRoom.GALLERY, NORMAL)
                .in(30, 6, 27, 30, 6, 26, 30, 6, 28).out(29, 6, 27).plays(Fun.SWISH)
                .shell(N, "minecraft:orange_wool", 30.12, 6, 26, 31, 10, 29).folds("WNS", 0.18).over().band("WNS", 6, 6.12, YELLOW)
                .trim(GOLD, 30.04, 10, 25.9, 30.14, 10.1, 29.1);

        HidePiece statues = piece("statues", "the empty place among the statues", HideRoom.GALLERY, EASY).in(24, 6, 15)
                .out(25, 6, 15).plays(Fun.SQUEAK);
        for (int side : new int[]{-1, 1}) {
            double z = 15.5 + side * 1.5;
            String stone = "minecraft:smooth_stone";
            statues.trim("minecraft:quartz_bricks", 24.08, 6.02, z - 0.42, 24.92, 6.3, z + 0.42);
            if (side < 0) { // the princess
                statues.trim(stone, 24.2, 6.3, z - 0.3, 24.8, 6.75, z + 0.3).trim(stone, 24.3, 6.75, z - 0.2, 24.7, 7.05, z + 0.2)
                        .trim(stone, 24.35, 7.05, z - 0.18, 24.65, 7.45, z + 0.18)
                        .trim(stone, 24.38, 7.5, z - 0.14, 24.66, 7.8, z + 0.14)
                        .trim(GOLD, 24.36, 7.8, z - 0.16, 24.68, 7.88, z + 0.16).trim(GOLD, 24.48, 7.88, z - 0.04, 24.56, 7.98, z + 0.04)
                        .trim(stone, 24.42, 6.95, z - 0.34, 24.58, 7.4, z - 0.2).trim(stone, 24.42, 6.95, z + 0.2, 24.58, 7.4, z + 0.34);
            } else { // the knight
                statues.trim(stone, 24.38, 6.3, z - 0.2, 24.62, 6.85, z - 0.03).trim(stone, 24.38, 6.3, z + 0.03, 24.62, 6.85, z + 0.2)
                        .trim(stone, 24.34, 6.85, z - 0.22, 24.66, 7.45, z + 0.22)
                        .trim(stone, 24.36, 7.5, z - 0.15, 24.66, 7.82, z + 0.15)
                        .trim("minecraft:black_concrete", 24.655, 7.62, z - 0.1, 24.67, 7.68, z + 0.1)
                        .trim(wool("red"), 24.45, 7.82, z - 0.05, 24.55, 8.02, z + 0.05)
                        .trim(stone, 24.42, 6.9, z - 0.38, 24.58, 7.42, z - 0.22).trim(stone, 24.42, 6.9, z + 0.22, 24.58, 7.42, z + 0.38)
                        .trim("minecraft:iron_block", 24.66, 6.8, z - 0.28, 24.7, 7.35, z + 0.02);
            }
        }
        statues.trim(GOLD, 24.1, 6.065, 15.1, 24.9, 6.075, 15.9);

        piece("trunk", "the travelling trunk", HideRoom.GALLERY, NORMAL).in(24, 6, 1).out(24, 6, 2).plays(Fun.KNOCK)
                .shell(E, "minecraft:brown_wool", 24.02, 6, 1, 24.98, 8.2, 1.95).band("SWE", 6, 6.12, DARK)
                .band("SWE", 8.08, 8.2, DARK).over().panel(S, 24.24, 24.34, 6, 8.2, TAN).panel(S, 24.66, 24.76, 6, 8.2, TAN)
                .panel(W, 1.2, 1.3, 6, 8.2, TAN).panel(W, 1.65, 1.75, 6, 8.2, TAN)
                .over().panel(S, 24.4, 24.6, 7.05, 7.25, GILT).panel(S, 24.08, 24.22, 7.4, 7.62, RED)
                .panel(S, 24.42, 24.62, 7.55, 7.75, SKY).panel(S, 24.78, 24.94, 6.8, 7.0, LIME).panel(S, 24.4, 24.62, 6.45, 6.62, YELLOW)
                .panel(W, 1.36, 1.6, 7.2, 7.42, PINK).panel(W, 1.36, 1.58, 6.6, 6.8, SNOW)
                .over().panel(S, 24.12, 24.18, 7.46, 7.56, SNOW).panel(S, 24.48, 24.56, 7.6, 7.7, SNOW)
                .panel(S, 24.46, 24.54, 7.08, 7.16, DARK);
    }

    private void bridge() {
        HidePiece chest = piece("toy_chest", "the toy chest", HideRoom.BRIDGE, NORMAL).in(5, 6, 30).out(5, 6, 29)
                .plays(Fun.SQUEAK).shell(E, "minecraft:cherry_planks", 5.02, 6, 30.05, 5.98, 7.9, 31)
                .panel(N, 5.02, 5.98, 6, 6.1, 0xFFC94F86).panel(N, 5.02, 5.98, 7.8, 7.9, 0xFFC94F86)
                .panel(E, 30.05, 31, 7.8, 7.9, 0xFFC94F86)
                .art(N, 5.5, 7.0, 0.1, new String[]{"...y...", "...y...", "yyyyyyy", ".yyyyy.", "..yyy..", ".yy.yy.", ".y...y."},
                        Map.of('y', YELLOW));
        chest.trim("minecraft:cherry_planks", 4.98, 8.02, 30.0, 6.0, 8.16, 31).trim("minecraft:cherry_planks", 5.02, 7.9, 30.8, 5.98,
                8.02, 31);
        teddy(chest, 5.5, 8.16, 30.5, 0.62, 180);

        HidePiece jack = piece("jack_box", "the jack-in-the-box", HideRoom.BRIDGE, NORMAL).in(26, 6, 30).out(26, 6, 29)
                .plays(Fun.TUNE).shell(W, "minecraft:yellow_concrete", 26.02, 6, 30.05, 26.98, 7.8, 31).stripes("NW", 0.12, RED)
                .over().panel(N, 26.2, 26.8, 6.6, 7.2, BLUE).over()
                .art(N, 26.5, 6.9, 0.09, new String[]{"..w..", ".www.", "wwwww", ".www.", "..w.."}, Map.of('w', SNOW));
        jack.trim("minecraft:blue_concrete", 25.98, 7.8, 30.0, 27, 7.92, 31).trim(GOLD, 25.86, 6.9, 30.45, 26.02, 7.0, 30.55)
                .trim(GOLD, 25.86, 6.9, 30.45, 25.92, 7.2, 30.55).trim("minecraft:red_concrete", 25.82, 7.2, 30.42, 25.96, 7.34, 30.58);
        for (int m = 0; m < 3; m++) { // the spring, and who sits on it
            jack.turned("minecraft:iron_block", 26.5, 7.92 + m * 0.12, 30.5, 0.34, 0.05, 0.34, m * 30);
        }
        jack.turned(wool("white"), 26.5, 8.28, 30.5, 0.36, 0.36, 0.36, 0).turned("minecraft:red_concrete", 26.5, 8.42, 30.3, 0.1,
                0.1, 0.06, 0).turned(wool("lime"), 26.5, 8.64, 30.5, 0.4, 0.1, 0.4, 0).turned(wool("magenta"), 26.36, 8.74, 30.5,
                0.12, 0.3, 0.12, 0).turned(wool("light_blue"), 26.64, 8.74, 30.5, 0.12, 0.3, 0.12, 0);

        for (boolean left : new boolean[]{true, false}) {
            int x = left ? 13 : 18;
            piece(left ? "sunrise_left" : "sunrise_right", left ? "the left sunrise curtain" : "the right sunrise curtain",
                    HideRoom.BRIDGE, NORMAL).in(x, 6, 30).out(x, 6, 29).plays(Fun.SWISH)
                    .shell(left ? W : E, "minecraft:yellow_wool", x, 6, 30.1, x + 1, 9.6, 31).folds("NWE", 0.17)
                    .over().band("NWE", 6, 6.14, ORANGE).over().band("NWE", 7.3, 7.42, RED)
                    .trim(GOLD, x - 0.04, 9.6, 30.02, x + 1.04, 9.72, 30.12);
        }
    }

    /** A teddy bear standing at (x, y, z), {@code s} times a block high, looking along {@code yaw}. */
    private static void teddy(HidePiece p, double x, double y, double z, double s, double yaw) {
        String fur = wool("brown");
        double a = Math.toRadians(yaw);
        double[][] part = {{0, 0, 0, 0.62, 0.56, 0.44, 0}, {0, 0.52, 0.02, 0.5, 0.42, 0.42, 0}, {0.2, 0.84, 0, 0.17, 0.17, 0.12, 0},
                {-0.2, 0.84, 0, 0.17, 0.17, 0.12, 0}, {0.2, 0, 0.24, 0.2, 0.18, 0.3, 0}, {-0.2, 0, 0.24, 0.2, 0.18, 0.3, 0},
                {0, 0.58, 0.24, 0.22, 0.16, 0.08, 1}, {0, 0.1, 0.225, 0.36, 0.36, 0.03, 1}, {0, 0.68, 0.29, 0.08, 0.06, 0.03, 2},
                {0.12, 0.74, 0.235, 0.05, 0.06, 0.02, 2}, {-0.12, 0.74, 0.235, 0.05, 0.06, 0.02, 2}};
        for (double[] q : part) { // side, up, ahead, wide, high, long, colour
            double px = x + s * (q[2] * -Math.sin(a) + q[0] * Math.cos(a));
            double pz = z + s * (q[2] * Math.cos(a) + q[0] * Math.sin(a));
            p.turned(q[6] == 0 ? fur : q[6] == 1 ? "minecraft:birch_planks" : "minecraft:black_concrete", px, y + s * q[1], pz,
                    s * q[3], s * q[4], s * q[5], yaw);
        }
    }

    // ---- the skywalk ----------------------------------------------------------------------------------------------

    private void skywalk() {
        for (boolean first : new boolean[]{true, false}) {
            int x = first ? 17 : 14;
            int z = first ? 44 : 38;
            double c = x + 0.5;
            double k = z + 0.5;
            Side front = first ? W : E;
            HidePiece cloud = piece(first ? "cloud" : "sleepy_cloud", first ? "the little cloud" : "the sleepy cloud",
                    HideRoom.SKYWALK, NORMAL).in(x, 6, z).out(first ? 16 : 15, 6, z).plays(Fun.SWISH).lit()
                    .shell(UP, CLOUD, x + 0.02, 6, z - 0.12, x + 0.98, 8.0, z + 1.12)
                    .more(CLOUD, x + 0.06, 6.2, z - 0.42, x + 0.94, 7.7, z + 1.42)
                    .more(CLOUD, x + 0.1, 6.35, z + 0.08, x + 0.9, 8.35, z + 0.92);
            cloud.on(x + 0.02, 6, z - 0.12, x + 0.98, 8.0, z + 1.12);
            if (first) {
                cloud.panel(front, k - 0.3, k - 0.18, 7.3, 7.44, BLACK).panel(front, k + 0.18, k + 0.3, 7.3, 7.44, BLACK)
                        .panel(front, k - 0.14, k + 0.14, 7.08, 7.13, BLACK).panel(front, k - 0.44, k - 0.3, 7.1, 7.22, PINK)
                        .panel(front, k + 0.3, k + 0.44, 7.1, 7.22, PINK);
            } else {
                cloud.panel(front, k - 0.34, k - 0.14, 7.32, 7.36, BLACK).panel(front, k + 0.14, k + 0.34, 7.32, 7.36, BLACK)
                        .panel(front, k - 0.07, k + 0.07, 7.02, 7.14, 0xFF6B6F86).panel(front, k - 0.46, k - 0.32, 7.1, 7.22, PINK)
                        .panel(front, k + 0.32, k + 0.46, 7.1, 7.22, PINK);
            }
            cloud.turned(CLOUD, c, 6.02, z - 0.5, 0.5, 0.44, 0.5, 20).turned(CLOUD, c, 6.02, z + 1.5, 0.46, 0.36,
                    0.46, 50);
        }

        HidePiece gold = piece("pot_of_gold", "the pot of gold", HideRoom.SKYWALK, NORMAL).in(17, 6, 59).out(17, 6, 60)
                .plays(Fun.COINS).round(UP, "minecraft:black_concrete", 17.5, 59.5, 0.49, 6, 7.62)
                .band("NSW", 7.4, 7.62, 0xFF35323C).band("NSW", 6.5, 6.56, 0x50FFFFFF)
                .more(GOLD, 17.13, 7.62, 59.13, 17.87, 7.86, 59.87).more(GOLD, 17.25, 7.86, 59.25, 17.75, 8.02, 59.75);
        for (int m = 0; m < 7; m++) {
            gold.item("GOLD_NUGGET", 17.18 + 0.32 * (m % 3), 7.98 + 0.05 * (m % 2), 59.2 + 0.3 * (m / 3), 40 * m, 0.34, "flat");
        }
        for (int m = 0; m < 5; m++) { // the rainbow comes down into it
            gold.trim(RAINBOW[m], 17.98 - 0.09 * m, 7.7, 59.42, 18.07 - 0.09 * m, 9.0, 59.58);
        }

        HidePiece basket = piece("balloon_basket", "the balloon basket", HideRoom.SKYWALK, EASY).in(17, 6, 50).out(16, 6, 50)
                .plays(Fun.SWISH).shell(N, "minecraft:bamboo_mosaic", 17.03, 6, 50.03, 17.97, 7.12, 50.97)
                .band("NSWE", 7.0, 7.12, 0xFFA7793B).panel(W, 50.28, 50.72, 6.04, 7.0, 0x48000000);
        for (double[] rope : new double[][]{{17.06, 50.06}, {17.9, 50.06}, {17.06, 50.9}, {17.9, 50.9}}) {
            basket.trim(wool("white"), rope[0], 7.12, rope[1], rope[0] + 0.04, 8.35, rope[1] + 0.04);
        }
        String[] silk = {"red", "yellow", "light_blue", "lime"};
        double[][] ball = {{0.42, 8.2, 8.4}, {0.66, 8.4, 8.7}, {0.8, 8.7, 9.45}, {0.66, 9.45, 9.75}, {0.4, 9.75, 9.92}};
        for (int m = 0; m < ball.length; m++) {
            double r = ball[m][0];
            basket.trim(wool(silk[m % 4]), 17.5 - r, ball[m][1], 50.5 - r * 0.72, 17.5 + r, ball[m][2], 50.5 + r * 0.72)
                    .trim(wool(silk[(m + 1) % 4]), 17.5 - r * 0.72, ball[m][1], 50.5 - r, 17.5 + r * 0.72, ball[m][2], 50.5 + r);
        }

        piece("lookout_bench", "behind the lookout's bench", HideRoom.SKYWALK, EASY).in(15, 6, 62, 16, 6, 62)
                .out(14, 6, 61).set(14, 7, 62, ClubhousePlanner.AIR).set(14, 6, 62, ClubhousePlanner.AIR);
    }

    // ---- the Arcade Room ------------------------------------------------------------------------------------------

    private void arcade() {
        HidePiece photo = piece("photo_booth", "the photo booth", HideRoom.ARCADE, EASY).in(14, 1, 32, 13, 1, 32)
                .out(12, 1, 32).plays(Fun.FLASH).shell(E, "minecraft:light_gray_concrete", 13.05, 1.6, 32, 15, 3.5, 32.95)
                .panel(W, 32.06, 32.9, 1.6, 3.2, 0xFFB3263A).panel(S, 13.05, 15, 3.24, 3.5, YELLOW)
                .panel(W, 32, 32.95, 3.24, 3.5, YELLOW)
                .over().panel(W, 32.14, 32.24, 1.6, 3.2, SHADE).panel(W, 32.4, 32.5, 1.6, 3.2, SHADE)
                .panel(W, 32.66, 32.76, 1.6, 3.2, SHADE);
        int[] back = {SKY, PINK, YELLOW, LIME};
        for (int m = 0; m < 4; m++) { // four little photographs on its side, each a face
            double x = 13.3 + m * 0.42;
            photo.on(13.05, 1.6, 32, 15, 3.5, 32.95).panel(S, x, x + 0.34, 2.2, 2.72, SNOW).over()
                    .panel(S, x + 0.03, x + 0.31, 2.3, 2.69, back[m]).over()
                    .panel(S, x + 0.1, x + 0.24, 2.4, 2.58, m % 2 == 0 ? 0xFFEFC19B : 0xFFB98A5E).over()
                    .panel(S, x + 0.1, x + 0.24, 2.54, 2.62, m % 2 == 0 ? 0xFFE8C04A : DARK)
                    .panel(S, x + 0.13, x + 0.15, 2.48, 2.5, BLACK).panel(S, x + 0.19, x + 0.21, 2.48, 2.5, BLACK)
                    .panel(S, x + 0.14, x + 0.2, 2.43, 2.445, RED);
        }
        photo.trim("minecraft:gray_concrete", 13.0, 3.5, 32, 15, 3.62, 33.0).trim("minecraft:black_concrete", 13.75, 3.62, 32.35,
                14.25, 3.95, 32.75).trim("minecraft:white_concrete", 13.62, 3.7, 32.45, 13.75, 3.87, 32.65)
                .trim("minecraft:gray_concrete", 13.05, 1, 32.9, 13.12, 1.6, 32.97)
                .trim("minecraft:gray_concrete", 14.92, 1, 32.9, 15, 1.6, 32.97);

        HidePiece rocket = piece("rocket", "the rocket ride", HideRoom.ARCADE, EASY).in(4, 1, 32).out(4, 1, 33).plays(Fun.ROCKET)
                .round(UP, "minecraft:white_concrete", 4.5, 32.5, 0.47, 1.45, 3.2)
                .band("SWE", 1.45, 1.65, RED).band("SWE", 2.0, 2.06, GREY)
                .panel(S, 4.24, 4.76, 2.3, 2.82, RED).over().panel(S, 4.3, 4.7, 2.36, 2.76, 0xFF1D2A55).over()
                .panel(S, 4.34, 4.46, 2.6, 2.72, 0x90FFFFFF)
                .more("minecraft:red_concrete", 4.16, 3.2, 32.16, 4.84, 3.5, 32.84)
                .more("minecraft:red_concrete", 4.28, 3.5, 32.28, 4.72, 3.8, 32.72)
                .more("minecraft:red_concrete", 4.4, 3.8, 32.4, 4.6, 4.1, 32.6);
        for (double[] fin : new double[][]{{3.72, 32.44, 4.05, 32.56}, {4.95, 32.44, 5.28, 32.56}}) {
            rocket.trim("minecraft:red_concrete", fin[0], 1.02, fin[1], fin[2], 1.95, fin[3]);
        }
        rocket.trim(GOLD, 4.46, 4.1, 32.46, 4.54, 4.3, 32.54);

        HidePiece hatch = piece("launch_hatch", "the launch hatch in the wall", HideRoom.ARCADE, HARD).in(2, 1, 31)
                .out(2, 1, 32).plays(Fun.KNOCK).dig(2, 2, 31, 31).shell(W, "minecraft:black_concrete", 2, 1, 31, 3, 3, 31.98)
                .more("minecraft:purple_concrete", 2, 1, 31, 3, 2, 31.99);
        for (double[] r : new double[][]{{2.16, 1.18}, {2.8, 1.18}, {2.16, 2.78}, {2.8, 2.78}, {2.16, 1.98}, {2.8, 1.98}}) {
            hatch.panel(S, r[0], r[0] + 0.04, r[1], r[1] + 0.04, 0x60FFFFFF); // rivets
        }

        piece("panel_pink", "the pink panel between the machines", HideRoom.ARCADE, HARD).in(15, 1, 47).out(14, 1, 47)
                .plays(Fun.KNOCK).dig(15, 15, 47, 47).shell(S, "minecraft:magenta_concrete", 15.01, 1, 47, 16, 3, 48)
                .panel(W, 47.04, 47.96, 1, 2.96, 0x20000000).over().panel(W, 47.86, 47.9, 1.9, 2.1, 0x70000000);
        piece("panel_yellow", "the yellow panel between the machines", HideRoom.ARCADE, HARD).in(15, 1, 41).out(14, 1, 41)
                .plays(Fun.KNOCK).dig(15, 15, 41, 41).shell(N, "minecraft:yellow_concrete", 15.01, 1, 41, 16, 3, 42)
                .panel(W, 41.9, 41.96, 1, 2.98, 0x90000000).panel(W, 41.04, 41.9, 1, 2.96, 0x1E000000); // a crack: ajar

        HidePiece sheet = piece("dust_sheet", "the machine under the dust sheet", HideRoom.ARCADE, NORMAL).in(1, 1, 49)
                .out(2, 1, 49).plays(Fun.BOO).shell(UP, "minecraft:white_wool", 1, 1.03, 49.03, 1.95, 2.86, 49.97)
                .folds("ENS", 0.16).over().panel(E, 49.24, 49.4, 2.24, 2.5, BLACK).panel(E, 49.6, 49.76, 2.24, 2.5, BLACK)
                .panel(E, 49.45, 49.55, 1.98, 2.1, 0xFF4A4650);
        sheet.trim(wool("white"), 1, 2.86, 49.14, 1.8, 3.0, 49.86);

        HidePiece tyres = piece("tyre_tower", "the tyre tower", HideRoom.ARCADE, NORMAL).in(8, 1, 48).out(8, 1, 49)
                .plays(Fun.HONK).round(UP, "minecraft:black_concrete", 8.5, 48.5, 0.49, 1, 3.1);
        for (int m = 0; m < 6; m++) {
            double y = 1.02 + m * 0.35;
            tyres.band("NSWE", y + 0.29, y + 0.35, 0xFF55525C);
            if (m % 2 == 1) {
                tyres.band("NSWE", y + 0.1, y + 0.18, m % 4 == 1 ? RED : SNOW);
            }
        }

        piece("cabinets_west", "between two machines on the long wall", HideRoom.ARCADE, EASY).in(1, 1, 41).out(2, 1, 41);
        piece("cabinets_east", "between two machines under the skywalk", HideRoom.ARCADE, EASY).in(14, 1, 44).out(13, 1, 44);

        piece("passage", "the passage between the rooms", HideRoom.ARCADE, HARD).in(15, 1, 56, 16, 1, 56).out(14, 1, 56)
                .plays(Fun.KNOCK).dig(15, 16, 56, 56).set(15, 0, 56, PINKLAMP)
                .shell(N, "minecraft:black_concrete", 15.02, 1, 56, 16.97, 3, 57)
                .more("minecraft:purple_concrete", 15.01, 1, 56, 16.96, 2, 57).panel(W, 56.05, 56.95, 1, 2.95, 0x1EFFFFFF)
                .shell(N, "minecraft:lime_wool", 15.05, 1, 56, 16.99, 3, 57).panel(E, 56.1, 56.9, 1, 2.8, HINT);
    }

    /** The toys at the room's south end. */
    private void toys() {
        HidePiece beads = piece("under_slide", "under the slide", HideRoom.TOYS, NORMAL).in(10, 1, 53, 10, 1, 54)
                .out(11, 1, 53).plays(Fun.SQUEAK).shell(UP, "minecraft:purple_concrete", 10, 1, 53, 11, 3, 55);
        int[] bead = {ROSE, YELLOW, SKY, LIME, ORANGE};
        for (int m = 0; m < 7; m++) {
            double z = 53.08 + m * 0.28;
            beads.panel(E, z + 0.06, z + 0.09, 1, 3, SNOW);
        }
        beads.over();
        for (int m = 0; m < 7; m++) {
            for (int r = 0; r < 4; r++) {
                double z = 53.08 + m * 0.28;
                double y = 1.1 + r * 0.48 + 0.12 * (m % 3);
                beads.panel(E, z, z + 0.15, y, y + 0.15, bead[(m + r) % bead.length]);
            }
        }

        piece("ball_mountain", "the ball mountain", HideRoom.TOYS, NORMAL).in(3, 1, 55).out(4, 1, 55).plays(Fun.SQUEAK)
                .shell(UP, "minecraft:light_blue_wool", 3, 1.06, 55, 3.96, 2.5, 56)
                .more("minecraft:light_blue_wool", 3.05, 1.06, 55.1, 3.8, 2.75, 55.95).heap();

        HidePiece claw = piece("claw", "the big claw machine", HideRoom.TOYS, EASY).in(11, 1, 62).out(11, 1, 61)
                .plays(Fun.TUNE).dig(11, 11, 62, 62).shell(UP, "minecraft:purple_concrete", 11, 1, 62, 12, 1.95, 63)
                .panel(N, 11, 12, 1, 1.12, YELLOW).panel(N, 11.32, 11.68, 1.3, 1.62, 0xFF15131A).over()
                .panel(N, 11.38, 11.46, 1.4, 1.5, RED).panel(N, 11.54, 11.62, 1.4, 1.5, LIME);
        String[] plush = {"SLIME_BALL", "HEART_OF_THE_SEA", "EMERALD", "AMETHYST_SHARD", "NAUTILUS_SHELL"};
        for (int m = 0; m < plush.length; m++) { // up to a child's chin in plush: her face is one more
            claw.item(plush[m], 11.12 + 0.19 * m, 2.02 + 0.06 * (m % 2), 62.1, 180, 0.3, "wall");
        }

        HidePiece bear = piece("giant_teddy", "the giant teddy", HideRoom.TOYS, NORMAL).in(13, 1, 59).out(13, 1, 58)
                .plays(Fun.SQUEAK).shell(UP, "minecraft:brown_wool", 13.03, 1, 59.06, 13.97, 2.1, 59.94)
                .panel(N, 13.24, 13.76, 1.15, 1.9, 0xFFD9B27C)
                .more("minecraft:brown_wool", 13.1, 2.1, 59.1, 13.9, 2.95, 59.9)
                .panel(N, 13.33, 13.67, 2.2, 2.5, 0xFFD9B27C).panel(N, 13.24, 13.33, 2.58, 2.7, BLACK)
                .panel(N, 13.67, 13.76, 2.58, 2.7, BLACK).over().panel(N, 13.43, 13.57, 2.4, 2.48, BLACK)
                .panel(N, 13.48, 13.52, 2.28, 2.4, BLACK);
        bear.trim(wool("brown"), 13.02, 2.82, 59.4, 13.28, 3.1, 59.6).trim(wool("brown"), 13.72, 2.82, 59.4, 13.98, 3.1, 59.6)
                .trim(wool("pink"), 13.07, 2.88, 59.385, 13.23, 3.04, 59.4).trim(wool("pink"), 13.77, 2.88, 59.385, 13.93, 3.04, 59.4)
                .trim(wool("brown"), 13.04, 1, 58.72, 13.38, 1.34, 59.06).trim(wool("brown"), 13.62, 1, 58.72, 13.96, 1.34, 59.06)
                .trim(wool("red"), 13.3, 2.0, 59.0, 13.48, 2.18, 59.06).trim(wool("red"), 13.52, 2.0, 59.0, 13.7, 2.18, 59.06)
                .trim(GOLD, 13.46, 2.04, 58.98, 13.54, 2.12, 59.06);

        piece("ball_pit", "in the ball pit", HideRoom.TOYS, EASY).in(7, 1, 55).out(6, 1, 55);
        piece("behind_pit", "behind the ball pit", HideRoom.TOYS, EASY).in(1, 1, 53, 1, 1, 54).out(1, 1, 50);

        HidePiece pillows = piece("pillow_fort", "the pillow fort", HideRoom.TOYS, NORMAL).in(1, 1, 62, 1, 1, 61)
                .out(2, 1, 62).plays(Fun.SWISH).shell(N, "minecraft:magenta_wool", 1, 1.06, 61, 1.96, 2.8, 63);
        String[] soft = {"yellow", "light_blue", "lime", "pink", "orange", "white"};
        int[] tint = {YELLOW, SKY, LIME, PINK, ORANGE, SNOW};
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                double z = 61.04 + c * 0.66 + (r % 2 == 0 ? 0 : -0.02);
                pillows.panel(E, z, z + 0.6, 1.1 + r * 0.43, 1.48 + r * 0.43, tint[(r * 2 + c) % tint.length]);
            }
        }
        pillows.over();
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                double z = 61.04 + c * 0.66;
                pillows.panel(E, z, z + 0.6, 1.1 + r * 0.43, 1.17 + r * 0.43, 0x40000000);
            }
        }
        for (int m = 0; m < 3; m++) {
            pillows.turned(wool(soft[m]), 1.5, 2.8, 61.4 + 0.6 * m, 0.7, 0.2, 0.55, 10 - 12 * m);
        }

        piece("toy_counter", "behind the toy counter", HideRoom.TOYS, EASY).in(13, 1, 61, 12, 1, 61).out(11, 1, 61);
    }

    // ---- the Party Room -------------------------------------------------------------------------------------------

    private void party() {
        HidePiece stage = piece("puppet_theatre", "the puppet theatre", HideRoom.PARTY, EASY)
                .in(29, 1, 42, 28, 1, 42, 30, 1, 42).out(27, 1, 42).plays(Fun.PUPPETS)
                .shell(UP, "minecraft:red_wool", 28, 1.38, 42.05, 31, 3.5, 43).stripes("NW", 0.2, 0xFFFFF0D8)
                .over().panel(N, 28.5, 30.5, 2.05, 3.2, GILT).over().panel(N, 28.58, 30.42, 2.12, 3.13, 0xFF20304F);
        stage.over().panel(N, 28.58, 28.86, 2.12, 3.13, 0xFF9C1F2C).panel(N, 30.14, 30.42, 2.12, 3.13, 0xFF9C1F2C)
                .over().panel(N, 28.58, 30.42, 2.12, 2.24, 0xFF4E9A4B)
                .art(N, 29.86, 2.55, 0.075, new String[]{"y.y.y", "yyyyy", "sssss", "sksks", "sssss", ".sms.", "ppppp", "ppppp"},
                        Map.of('y', GILT, 's', 0xFFF2C9A0, 'k', BLACK, 'm', RED, 'p', ROSE))
                .art(N, 29.14, 2.55, 0.075, new String[]{"g.g.g", "ggggg", "gwgwg", "gkgkg", "ggggg", "gmmmg", ".ggg.", "ggggg"},
                        Map.of('g', GREEN, 'w', SNOW, 'k', BLACK, 'm', RED));
        stage.trim("minecraft:red_concrete", 27.94, 3.5, 41.98, 31, 3.68, 43).trim(GOLD, 27.94, 3.68, 41.98, 31, 3.76, 42.1)
                .diamond("minecraft:gold_block", 29.5, 3.9, 42.05, 0.24, 0.06, 180);

        HidePiece cake = piece("birthday_cake", "the birthday cake", HideRoom.PARTY, NORMAL).in(30, 1, 39).out(30, 1, 40)
                .plays(Fun.CAKE).round(UP, "minecraft:pink_concrete", 30.46, 39.5, 0.53, 1, 1.85)
                .more("minecraft:white_concrete", 30.02, 1.85, 39.08, 30.9, 2.5, 39.92)
                .more("minecraft:white_concrete", 30.12, 1.85, 39.0, 30.8, 2.5, 40.0)
                .more("minecraft:pink_concrete", 30.1, 2.5, 39.14, 30.82, 3.05, 39.86);
        cake.on(29.93, 1, 39.12, 30.99, 1.85, 39.88);
        for (int m = 0; m < 5; m++) { // icing runs down each layer
            cake.panel(W, 39.14 + m * 0.15, 39.24 + m * 0.15, 1.6 - 0.1 * (m % 2), 1.85, SNOW);
        }
        cake.on(30.12, 1.85, 39.0, 30.8, 2.5, 40.0);
        for (int m = 0; m < 5; m++) {
            cake.panel(N, 30.14 + m * 0.13, 30.22 + m * 0.13, 2.28 - 0.08 * (m % 2), 2.5, ROSE)
                    .panel(S, 30.14 + m * 0.13, 30.22 + m * 0.13, 2.28 - 0.08 * (m % 2), 2.5, ROSE);
        }
        cake.on(30.02, 1.85, 39.08, 30.9, 2.5, 39.92);
        for (int m = 0; m < 6; m++) {
            cake.panel(W, 39.1 + m * 0.14, 39.19 + m * 0.14, 2.28 - 0.08 * (m % 2), 2.5, ROSE);
        }
        String[] wax = {"light_blue", "yellow", "lime", "magenta"};
        for (int m = 0; m < 4; m++) {
            double x = 30.24 + 0.32 * (m % 2);
            double z = 39.3 + 0.32 * (m / 2);
            cake.trim(concrete(wax[m]), x, 3.05, z, x + 0.08, 3.4, z + 0.08).item("BLAZE_POWDER", x + 0.04, 3.5, z + 0.04, 0, 0.18,
                    "face");
        }
        cake.trim("minecraft:smooth_quartz", 29.86, 1.0, 38.98, 31, 1.05, 40.02);
    }

    private void garden() {
        HidePiece g = piece("secret_garden", "the secret garden in the hedge", HideRoom.GARDEN, HARD)
                .in(17, 1, 57, 18, 1, 57, 17, 1, 56, 18, 1, 56, 17, 1, 58, 18, 1, 58, 17, 1, 55, 18, 1, 55).out(18, 1, 54).plays(Fun.LEAVES)
                .dig(17, 18, 55, 61);
        for (int k = 55; k <= 61; k++) { // under a roof of leaves, a wall of them to the Mini World
            g.set(17, 3, k, HEDGE).set(18, 3, k, HEDGE).set(19, 2, k, k == 57 || k == 61 ? "minecraft:bamboo_block[axis=y]" : HEDGE);
            for (int i = 17; i <= 18; i++) {
                g.set(i, 0, k, "minecraft:moss_block");
            }
        }
        g.set(17, 2, 62, HEDGE).set(18, 2, 62, HEDGE).set(18, 0, 57, WARM).set(17, 0, 55, WARM).set(17, 0, 61, GREENLAMP)
                .shell(UP, "minecraft:green_wool", 17, 1, 55.06, 19, 3, 55.93).leafy("NS", HEDGE)
                .item("PINK_TULIP", 17.3, 1.35, 56.4, 0, 0.7, "face").item("OXEYE_DAISY", 18.75, 1.35, 58.6, 0, 0.7, "face")
                .item("ALLIUM", 17.25, 1.4, 58.7, 0, 0.8, "face").item("CORNFLOWER", 18.8, 1.35, 56.3, 0, 0.7, "face")
                .item("LANTERN", 17.28, 2.76, 57.5, 0, 0.42, "face");
        cat(g, 17.35, 1, 57.4);

        HidePiece shed = piece("garden_shed", "the gardener's nook, behind the secret garden", HideRoom.GARDEN, HARD)
                .in(18, 1, 61, 17, 1, 61, 17, 1, 60, 18, 1, 60, 17, 1, 59, 18, 1, 59).out(18, 1, 58).plays(Fun.LEAVES)
                .shell(UP, "minecraft:green_wool", 17, 1, 59.06, 19, 3, 59.93).leafy("NS", HEDGE);
        shed.item("IRON_SHOVEL", 17.12, 1.8, 61.3, 90, 0.8, "wall").item("WOODEN_HOE", 17.12, 1.8, 60.6, 90, 0.8, "wall")
                .turned("minecraft:flower_pot", 18.7, 1, 61.7, 0.9, 0.9, 0.9, 0).turned("minecraft:potted_poppy", 18.35, 1, 61.72,
                        0.9, 0.9, 0.9, 0);

        piece("flower_door", "the door by the painted flower", HideRoom.GARDEN, HARD).in(16, 1, 46).out(17, 1, 46)
                .plays(Fun.KNOCK).dig(16, 16, 46, 46).shell(N, "minecraft:lime_wool", 16, 1, 46, 16.99, 3, 47)
                .panel(E, 46.14, 46.86, 1, 2.72, HINT).over().panel(E, 46.74, 46.8, 1.8, 1.86, GILT);
        piece("toes_door", "the second door in the hills", HideRoom.GARDEN, NORMAL).in(16, 1, 52).out(17, 1, 52)
                .plays(Fun.KNOCK).dig(16, 16, 52, 52).shell(S, "minecraft:lime_wool", 16, 1.32, 52, 16.99, 3, 53)
                .panel(E, 52.12, 52.88, 1.32, 2.8, HINT).over().panel(E, 52.18, 52.24, 1.9, 1.96, GILT);
    }

    /** A cat asleep. */
    private static void cat(HidePiece p, double x, double y, double z) {
        p.turned(wool("orange"), x, y, z, 0.42, 0.2, 0.3, 20).turned(wool("orange"), x + 0.2, y, z + 0.1, 0.2, 0.18, 0.2, 20)
                .turned(wool("white"), x + 0.24, y, z + 0.2, 0.1, 0.08, 0.06, 20).turned(wool("orange"), x + 0.14, y + 0.17, z + 0.1,
                        0.05, 0.06, 0.05, 20).turned(wool("orange"), x + 0.26, y + 0.17, z + 0.14, 0.05, 0.06, 0.05, 20)
                .turned(wool("orange"), x - 0.1, y, z + 0.2, 0.34, 0.07, 0.08, 5);
    }

    /** The Mini World's own corners, as they stand: whoever goes in there is small. */
    private void mini() {
        for (HideSpots.Spot s : HideSpots.TALL_MINI) {
            piece("mini_" + s.name().replace("'", "").replace(' ', '_'), s.name(), HideRoom.MINI, HideSpots.miniLevel(s.name()))
                    .in(s.i(), 1, s.k()).out(s.i(), 1, s.k());
        }
    }
}
