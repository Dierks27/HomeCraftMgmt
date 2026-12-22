package com.dierks.homecraft.games.castle;

import java.util.Set;

/**
 * What the castle's blocks are like to a body and to light, for the few dozen kinds it is built of: how high they
 * stand, whether you can walk through them, how bright they shine and whether light passes. It is what lets the
 * planner prove on paper that every room can be walked to and that none is dark.
 */
final class CastleBlocks {

    static final String BARRIER = "barrier[waterlogged=false]";
    static final String LIGHT = "light[level=15,waterlogged=false]";

    private static final double[][] NONE = {};
    private static final double[][] FULL = {{0, 1}};

    /** Things to walk through: light, flowers, petals, grass, banners, hanging blossoms. */
    private static final Set<String> THIN = Set.of("light", "pink_petals", "wildflowers", "short_grass", "pink_tulip",
            "azure_bluet", "oxeye_daisy", "lily_of_the_valley", "allium", "peony", "lilac", "rose_bush", "spore_blossom",
            "pink_wall_banner", "magenta_wall_banner", "white_wall_banner", "cornflower", "white_tulip");

    private CastleBlocks() {
    }

    /**
     * The heights a block fills in its cell, {from, to} each: nothing for what can be walked through. A shape narrower
     * than its cell counts as the whole cell, so a way found past it is never too tight.
     */
    static double[][] solid(String state) {
        if (state == null) {
            return NONE;
        }
        String id = CastleBuilder.id(state);
        if (THIN.contains(id)) {
            return NONE;
        }
        if (id.endsWith("_slab")) {
            return "bottom".equals(CastleBuilder.prop(state, "type")) ? new double[][]{{0, 0.5}} : new double[][]{{0.5, 1}};
        }
        if (id.endsWith("_carpet")) {
            return new double[][]{{0, 0.0625}};
        }
        if (id.endsWith("_fence")) {
            return new double[][]{{0, 1.5}};
        }
        if (id.endsWith("_bed")) {
            return new double[][]{{0, 0.5625}};
        }
        if (id.startsWith("potted_") || id.endsWith("candle")) {
            return new double[][]{{0, 0.375}};
        }
        return switch (id) {
            case "lily_pad" -> new double[][]{{0, 0.09375}};
            case "lantern" -> new double[][]{{0, 0.625}};
            case "chest" -> new double[][]{{0, 0.875}};
            default -> FULL;
        };
    }

    /** Whether a stair the right way up: it can be stood on at half its height and at its top. */
    static boolean step(String state) {
        return state != null && CastleBuilder.id(state).endsWith("_stairs")
                && "bottom".equals(CastleBuilder.prop(state, "half"));
    }

    /** Whether it is a whole block with whole sides. */
    static boolean full(String state) {
        if (state == null) {
            return false;
        }
        String id = CastleBuilder.id(state);
        return solid(state) == FULL && !id.endsWith("_stairs") && !id.endsWith("_pane") && !id.endsWith("_door")
                && !Set.of("bell", "lectern", "lightning_rod", "waxed_lightning_rod", "end_rod", "iron_chain",
                "decorated_pot", "flowering_azalea", "azalea").contains(id);
    }

    /** Whether no light passes. */
    static boolean opaque(String state) {
        if (!full(state)) {
            return state != null && CastleBuilder.id(state).endsWith("_stairs");
        }
        String id = CastleBuilder.id(state);
        return !id.contains("glass") && !id.endsWith("_leaves") && !id.equals("barrier") && glow(state) == 0;
    }

    /** How bright it shines, 0 to 15. */
    static int glow(String state) {
        if (state == null) {
            return 0;
        }
        String id = CastleBuilder.id(state);
        if (id.endsWith("froglight") || id.equals("lantern") || id.equals("light") || id.equals("sea_lantern")) {
            return 15;
        }
        if (id.equals("end_rod")) {
            return 14;
        }
        if (id.endsWith("candle") && "true".equals(CastleBuilder.prop(state, "lit"))) {
            return 3 * Integer.parseInt(CastleBuilder.prop(state, "candles"));
        }
        return 0;
    }
}
