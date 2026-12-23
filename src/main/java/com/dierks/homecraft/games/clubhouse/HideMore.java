package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * More hiding places for the great house, where a round showed there were too few ({@link HideFurniture} has the others):
 * on the party floor itself, so the Party Room alone is a game that lasts, and hard ones in the hall and upstairs, so a
 * grown-up has to look there too: a pillar that is a picture, a panel in the side of the stairs, a bush. None of
 * these is in the library or the west gallery, in a bookcase or near one.
 */
final class HideMore extends RoomWords {

    private static final SkillLevel EASY = SkillLevel.EASY;
    private static final SkillLevel NORMAL = SkillLevel.NORMAL;
    private static final SkillLevel HARD = SkillLevel.HARD;
    private static final Side N = Side.NORTH;
    private static final Side S = Side.SOUTH;
    private static final Side W = Side.WEST;
    private static final Side E = Side.EAST;
    private static final Side UP = Side.UP;

    private static final int SNOW = 0xFFF6F6F6;
    private static final int GILT = 0xFFFFC83D;
    private static final int RED = 0xFFD6303A;
    private static final int ROSE = 0xFFF48FB9;
    private static final int YELLOW = 0xFFFFDE4A;
    private static final int ORANGE = 0xFFFF8F2E;
    private static final int LIME = 0xFF7ED957;
    private static final int SKY = 0xFF7CCBFF;
    private static final int PURPLE = 0xFF8A4FD3;
    private static final int BLACK = 0xFF15131A;
    /** The crack that gives a panel away to whoever looks for it. */
    private static final int CRACK = 0x34000000;

    private final List<HidePiece> all = new ArrayList<>();

    private HideMore() {
        super(null);
        party();
        hall();
    }

    static List<HidePiece> pieces() {
        return new HideMore().all;
    }

    private HidePiece piece(String key, String name, HideRoom room, SkillLevel level) {
        HidePiece p = new HidePiece(key, name, room, level);
        all.add(p);
        return p;
    }

    // ---- the party floor ----------------------------------------------------------------------------------------------

    private void party() {
        HidePiece gifts = piece("presents", "the pile of presents", HideRoom.PARTY, NORMAL).in(24, 1, 37).out(23, 1, 37)
                .plays(Fun.TUNE).shell(UP, wool("light_blue"), 24.03, 1, 37.03, 24.97, 2.25, 37.97)
                .mid("NSWE", -0.09, 0.09, 1, 2.25, YELLOW)
                .more(wool("pink"), 24.12, 2.25, 37.12, 24.88, 2.95, 37.88).mid("NSWE", -0.06, 0.06, 2.25, 2.95, SNOW)
                .band("NSWE", 2.56, 2.66, SNOW);
        for (int n = 0; n < 2; n++) { // the bow, and two that didn't fit on the pile
            gifts.turned(wool("yellow"), 24.5, 2.95, 37.5, 0.46, 0.13, 0.14, 45 + 90 * n);
        }
        gifts.turned(wool("lime"), 25.45, 2.07, 37.4, 0.42, 0.34, 0.42, 15).turned(wool("white"), 25.45, 2.07, 37.4, 0.44, 0.35, 0.08, 15)
                .turned(wool("magenta"), 25.5, 2.07, 38.35, 0.5, 0.26, 0.4, -20).turned(wool("yellow"), 25.5, 2.07, 38.35, 0.08, 0.27,
                        0.42, -20);

        HidePiece streamers = piece("streamers", "behind the paper streamers", HideRoom.PARTY, EASY).in(24, 1, 32).out(24, 1, 33)
                .plays(Fun.SWISH).shell(E, wool("pink"), 24.03, 1.42, 32, 25, 3.5, 32.95);
        int[] paper = {RED, ORANGE, YELLOW, LIME, SKY, PURPLE};
        for (int m = 0; m < 6; m++) {
            streamers.panel(S, 24.03 + m * 0.161, 24.03 + (m + 1) * 0.161, 1.42 + 0.09 * (m % 2), 3.5, paper[m])
                    .panel(W, 32 + m * 0.158, 32 + (m + 1) * 0.158, 1.42 + 0.09 * (m % 2), 3.5, paper[5 - m]);
        }
        streamers.trim(GOLD, 23.97, 3.5, 32, 25, 3.58, 33.0);

        HidePiece gum = piece("gumballs", "the giant gumball machine", HideRoom.PARTY, NORMAL).in(20, 1, 32).out(20, 1, 33)
                .plays(Fun.COINS).round(UP, concrete("red"), 20.5, 32.5, 0.46, 1, 1.75);
        gum.on(20.17, 1, 32.04, 20.83, 1.75, 32.96).panel(S, 20.36, 20.64, 1.2, 1.55, GILT).over()
                .panel(S, 20.47, 20.53, 1.28, 1.47, 0xFF7A4E2B)
                .more(concrete("white"), 20.06, 1.75, 32.06, 20.94, 2.75, 32.94);
        int[] sweet = {RED, YELLOW, SKY, LIME, ROSE, ORANGE, PURPLE};
        for (int r = 0; r < 3; r++) { // full to the top; painted on, so whoever is in it looks out through them
            for (Side side : new Side[]{S, W, E}) {
                for (int c = 0; c < 3; c++) {
                    double a = (side == S ? 20.21 : 32.21) + 0.29 * c;
                    double up = 1.93 + 0.31 * r;
                    int ink = sweet[(r * 3 + c * 2 + side.ordinal()) % sweet.length];
                    gum.panel(side, a - 0.13, a + 0.13, up - 0.07, up + 0.07, ink).panel(side, a - 0.08, a + 0.08, up - 0.13, up + 0.13, ink);
                }
            }
        }
        gum.trim(concrete("red"), 20.0, 2.75, 32.02, 21.0, 2.95, 33.0).trim(concrete("red"), 20.25, 2.95, 32.25, 20.75, 3.1, 32.75)
                .trim(GOLD, 20.43, 3.1, 32.43, 20.57, 3.24, 32.57);

        HidePiece cart = piece("popcorn", "the popcorn cart", HideRoom.PARTY, EASY).in(26, 1, 39).out(26, 1, 40).plays(Fun.SQUEAK)
                .shell(N, concrete("white"), 26.04, 1.42, 39.02, 26.96, 2.15, 39.9).stripes("SWE", 0.115, RED)
                .more(concrete("red"), 26.04, 1, 39.02, 26.12, 1.42, 39.9) // (its side comes down to the wheel, towards the post)
                .more(wool("yellow"), 26.08, 2.15, 39.06, 26.92, 2.75, 39.86);
        int[] corn = {0xFFFFF6D0, 0xFFFFE9A0, SNOW};
        for (int m = 0; m < 9; m++) { // the popcorn behind its glass
            double a = 26.1 + 0.26 * (m % 3) + 0.05 * (m / 3 % 2);
            cart.panel(S, a, a + 0.2, 2.18 + 0.19 * (m / 3), 2.34 + 0.19 * (m / 3), corn[m % 3]);
        }
        for (int m = 0; m < 5; m++) {
            cart.trim(wool(m % 2 == 0 ? "red" : "white"), 25.95 + 0.22 * m, 2.75, 38.95, 26.17 + 0.22 * m, 2.95, 40.0);
        }
        cart.trim(BLACK_WAX, 26.6, 1, 39.88, 26.94, 1.34, 39.94).trim(GOLD, 26.73, 1.13, 39.93, 26.81, 1.21, 39.96)
                .trim(BLACK_WAX, 26.02, 1, 39.88, 26.2, 1.34, 39.94);

        HidePiece stall = piece("ice_cream", "the ice-cream stall", HideRoom.PARTY, EASY).in(28, 1, 39, 29, 1, 39).out(28, 1, 40)
                .plays(Fun.PLATES).shell(UP, concrete("pink"), 28.02, 1.42, 39.04, 29.98, 2.1, 39.9).stripes("S", 0.14, SNOW)
                .more(concrete("pink"), 28.02, 1, 39.04, 28.1, 1.42, 39.9).more(concrete("pink"), 28.1, 1, 39.04, 29.98, 1.42, 39.1)
                .more(concrete("light_blue"), 28.06, 2.1, 39.08, 29.94, 2.85, 39.86).on(28.06, 2.1, 39.08, 29.94, 2.85, 39.86);
        int[] scoop = {ROSE, 0xFFFFF1C4, 0xFF9BE3B4, 0xFFB98A5E};
        for (int m = 0; m < 4; m++) { // four cones painted on it
            double x = 28.34 + 0.44 * m;
            stall.panel(S, x - 0.1, x + 0.1, 2.46, 2.66, scoop[m]).panel(S, x - 0.06, x + 0.06, 2.66, 2.72, scoop[m])
                    .panel(S, x - 0.075, x + 0.075, 2.32, 2.46, 0xFFD9A45B).panel(S, x - 0.035, x + 0.035, 2.18, 2.32, 0xFFD9A45B);
        }
        for (int m = 0; m < 7; m++) {
            stall.trim(wool(m % 2 == 0 ? "white" : "light_blue"), 27.95 + 0.3 * m, 2.85, 38.98, 28.25 + 0.3 * m, 3.02, 40.04);
        }

        HidePiece drum = piece("big_drum", "the big party drum", HideRoom.PARTY, NORMAL).in(17, 1, 40).out(18, 1, 40)
                .plays(Fun.HONK).round(UP, concrete("red"), 17.5, 40.5, 0.48, 1, 2.75)
                .band("NSE", 1, 1.2, GILT).band("NSE", 2.55, 2.75, GILT);
        String[] cord = {"w.....w", "ww...ww", ".w...w.", ".ww.ww.", "..w.w..", "..www..", "...w..."}; // its cords go up and down
        for (Side s : new Side[]{N, S, E}) {
            double[] box = s == E ? new double[]{17.02, 1, 40.154, 17.98, 2.75, 40.846} : new double[]{17.154, 1, 40.02, 17.846, 2.75, 40.98};
            drum.on(box[0], box[1], box[2], box[3], box[4], box[5]).art(s, s == E ? 40.5 : 17.5, 1.875, 0.099, cord, Map.of('w', SNOW));
        }
        drum.trim(wool("white"), 17.12, 2.75, 40.12, 17.88, 2.8, 40.88).turned("minecraft:birch_planks", 17.42, 2.8, 40.5, 0.06, 0.06, 0.6, 30)
                .turned("minecraft:birch_planks", 17.6, 2.8, 40.5, 0.06, 0.06, 0.6, -25);

        piece("sun_door", "the door behind the trampoline", HideRoom.PARTY, NORMAL).in(28, 1, 31).out(28, 1, 32).plays(Fun.KNOCK)
                .dig(28, 28, 31, 31).shell(E, concrete("lime"), 28, 1, 31, 29, 2, 31.99)
                .more(wool("lime"), 28, 2, 31, 29, 3, 31.99).on(28, 1, 31, 29, 3, 31.99)
                .panel(S, 28.12, 28.88, 1, 2.8, 0x2C000000).over()
                .art(S, 28.5, 2.05, 0.1, new String[]{"y..y..y", ".yyyyy.", ".ykyky.", "yyyyyyy", ".ykkky.", ".yyyyy.", "y..y..y"},
                        Map.of('y', YELLOW, 'k', BLACK));

        HidePiece tower = piece("balloon_tower", "the tower of balloons", HideRoom.PARTY, NORMAL).in(24, 1, 42).out(24, 1, 41)
                .plays(Fun.SQUEAK);
        String[] silk = {"magenta", "yellow", "light_blue", "lime"};
        for (int m = 0; m < 4; m++) {
            double r = 0.49 - 0.02 * m;
            double s = r * 0.72;
            double y0 = 1 + 0.5 * m;
            if (m == 0) {
                tower.round(UP, concrete(silk[m]), 24.5, 42.5, r, y0, y0 + 0.5);
            } else {
                tower.more(concrete(silk[m]), 24.5 - r, y0, 42.5 - s, 24.5 + r, y0 + 0.5, 42.5 + s)
                        .more(concrete(silk[m]), 24.5 - s, y0, 42.5 - r, 24.5 + s, y0 + 0.5, 42.5 + r);
            }
            tower.panel(N, 24.24, 24.36, y0 + 0.28, y0 + 0.42, 0xC0FFFFFF).panel(N, 24.24, 24.76, y0, y0 + 0.05, 0x40000000);
        }
        tower.turned(concrete("pink"), 24.5, 3.0, 42.5, 0.6, 0.55, 0.6, 20).turned(concrete("pink"), 24.5, 3.05, 42.5, 0.6, 0.45, 0.6, 65);
    }

    private static final String BLACK_WAX = "minecraft:black_concrete";

    // ---- the hall and upstairs, for whoever thinks they know them all ---------------------------------------------------

    private void hall() {
        HidePiece bush = piece("door_bush", "the bush by the front door", HideRoom.FRONT, HARD).in(12, 1, 1).out(12, 1, 2)
                .plays(Fun.LEAVES).dig(12, 12, 1, 1).shell(UP, ClubhousePlanner.PLANTER, 12, 1, 1, 13, 2, 2)
                .more(wool("green"), 12.06, 2, 1.06, 12.94, 2.95, 1.94).leafy("SWE", LEAVES);
        bush.trim(LEAVES, 12.1, 2.95, 1.1, 12.9, 3.2, 1.9);

        pillar("bar_pillar", "the pillar by the bar", HideRoom.BAR, 8, 7, 9, S);
        pillar("dining_pillar", "the pillar by the dining room", HideRoom.DINING, 23, 3, 22, S);

        for (boolean west : new boolean[]{true, false}) {
            int x = west ? 8 : 23;
            piece(west ? "stairs_west" : "stairs_east", west ? "the panel in the side of the west stairs"
                    : "the panel in the side of the east stairs", west ? HideRoom.FIRESIDE : HideRoom.DINING, HARD)
                    .in(x, 1, 19).out(west ? 9 : 22, 1, 19).plays(Fun.KNOCK).dig(x, x, 19, 19)
                    .shell(S, WHITE, x, 1, 19, x + 1, 3, 20)
                    .panel(west ? E : W, 19.03, 19.05, 1, 3, CRACK).panel(west ? E : W, 19.8, 19.84, 1.9, 1.98, 0x50FFC83D);
        }

        // upstairs: the corner post of the tea room, and the bush at the skywalk's far end
        piece("tea_post", "the corner post of the tea room", HideRoom.GALLERY, HARD).in(30, 6, 1).out(29, 6, 1).plays(Fun.KNOCK)
                .set(30, 6, 1, ClubhousePlanner.AIR).set(30, 7, 1, ClubhousePlanner.AIR)
                .shell(N, CHISELED, 30, 6, 1, 31, 7, 2).more(PILLAR, 30, 7, 1, 31, 8, 2).on(30, 7, 1, 31, 8, 2)
                .panel(W, 1.9, 1.93, 7, 8, CRACK);
        piece("lookout_bush", "the bush at the lookout", HideRoom.SKYWALK, HARD).in(17, 6, 62).out(17, 6, 61).plays(Fun.LEAVES)
                .set(17, 6, 62, ClubhousePlanner.AIR).set(17, 7, 62, ClubhousePlanner.AIR)
                .shell(UP, ClubhousePlanner.PLANTER, 17, 6, 62, 18, 7, 63)
                .more(wool("green"), 17.06, 7, 62.06, 17.94, 7.95, 62.94).leafy("NWE", LEAVES)
                .trim(LEAVES, 17.1, 7.95, 62.1, 17.9, 8.2, 62.9);
    }

    /** One of the hall's pillars, that isn't one: its foot and its shaft as they were, and a hair's crack. */
    private void pillar(String key, String name, HideRoom room, int x, int z, int out, Side crack) {
        piece(key, name, room, HARD).in(x, 1, z).out(out, 1, z).plays(Fun.KNOCK).dig(x, x, z, z)
                .shell(UP, CHISELED, x, 1, z, x + 1, 2, z + 1).more(PILLAR, x, 2, z, x + 1, 3, z + 1)
                .panel(crack, x + 0.86, x + 0.88, 2, 3, CRACK);
    }
}
