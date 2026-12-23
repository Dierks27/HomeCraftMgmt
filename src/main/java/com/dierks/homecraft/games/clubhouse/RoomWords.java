package com.dierks.homecraft.games.clubhouse;

/**
 * The words the rooms of the tall Clubhouse are written in (plan 20): one block, a mirrored pair, and the names of the
 * blocks they share. {@link GrandHall}, {@link KidsWing} and {@link SecretParlor} each build one part of the house with
 * them; every place is an offset from the box's corner, and every state is written whole.
 */
abstract class RoomWords {

    static final String WHITE = ClubhousePlanner.MARBLE_WHITE;
    static final String PILLAR = "minecraft:quartz_pillar[axis=y]";
    static final String CHISELED = "minecraft:chiseled_quartz_block";
    static final String GOLD = ClubhousePlanner.GOLD;
    static final String OAK = ClubhousePlanner.PLANKS;
    static final String CLEAR = ClubhousePlanner.ROOF_GLASS;
    static final String LAMP = ClubhousePlanner.LIGHT;
    static final String WARM = "minecraft:ochre_froglight[axis=y]";
    static final String PINKLAMP = "minecraft:pearlescent_froglight[axis=y]";
    static final String GREENLAMP = "minecraft:verdant_froglight[axis=y]";
    static final String LEAVES = "minecraft:flowering_azalea_leaves[distance=7,persistent=true,waterlogged=false]";
    static final String[] RAINBOW = {concrete("red"), concrete("orange"), concrete("yellow"), concrete("lime"),
            concrete("light_blue"), concrete("purple")};

    final ClubhousePlanner.Builder b;

    RoomWords(ClubhousePlanner.Builder b) {
        this.b = b;
    }

    /** One block (air takes away what was there). */
    final void set(int i, int j, int k, String s) {
        b.set(i, j, k, s);
    }

    /** The block and its mirror image over the house's middle line (x 16.0). */
    final void both(int i, int j, int k, String s) {
        b.set(i, j, k, s);
        b.set(31 - i, j, k, flip(s));
    }

    final String get(int i, int j, int k) {
        return b.get(i, j, k);
    }

    /** A state seen in a mirror that stands north to south. */
    static String flip(String s) {
        return s.contains("facing=west") ? s.replace("facing=west", "facing=east")
                : s.contains("facing=east") ? s.replace("facing=east", "facing=west") : s;
    }

    static String stairs(String kind, String facing, boolean top) {
        return TrophyHall.stairs(kind, facing, top);
    }

    static String slab(String kind, boolean top) {
        return "minecraft:" + kind + "_slab[type=" + (top ? "top" : "bottom") + ",waterlogged=false]";
    }

    static String carpet(String c) {
        return "minecraft:" + c + "_carpet";
    }

    static String concrete(String c) {
        return "minecraft:" + c + "_concrete";
    }

    static String wool(String c) {
        return "minecraft:" + c + "_wool";
    }

    static String glass(String c) {
        return "minecraft:" + c + "_stained_glass";
    }

    /** An invisible light: a lamp nobody sees. */
    static String light(int n) {
        return "minecraft:light[level=" + n + ",waterlogged=false]";
    }

    /** One of the three froglights, round and round. */
    static String neon(int n) {
        return ClubhousePlanner.NEON[Math.floorMod(n, ClubhousePlanner.NEON.length)];
    }

    static boolean in(int[] a, int v) {
        for (int x : a) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    /** A flat board of {@code face} in a gold-cornered oak frame, in the wall z = {@code k} (its offsets the board's own). */
    final void panel(int i0, int i1, int j0, int j1, int k, String face) {
        for (int i = i0 - 1; i <= i1 + 1; i++) {
            for (int j = j0 - 1; j <= j1 + 1; j++) {
                set(i, j, k, framed(i < i0 || i > i1, j < j0 || j > j1, face));
            }
        }
    }

    /** {@link #panel} in the wall x = {@code i}. */
    final void sidePanel(int i, int k0, int k1, int j0, int j1, String face) {
        for (int k = k0 - 1; k <= k1 + 1; k++) {
            for (int j = j0 - 1; j <= j1 + 1; j++) {
                set(i, j, k, framed(k < k0 || k > k1, j < j0 || j > j1, face));
            }
        }
    }

    private static String framed(boolean side, boolean end, String face) {
        return side && end ? GOLD : side || end ? OAK : face;
    }
}
