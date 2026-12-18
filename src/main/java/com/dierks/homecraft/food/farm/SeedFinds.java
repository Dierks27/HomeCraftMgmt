package com.dierks.homecraft.food.farm;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * 0.63.0: where seeds are found (pure). Breaking short or tall grass or a fern sometimes drops one of the six seeds, as
 * vanilla's grass drops wheat seeds ({@code grass_seed_chance}, {@code tall_grass_seed_chance}); which one is weighted by
 * where it grew, so each crop is easiest to find where it would grow: rice by water, in swamps, rivers, beaches and
 * jungles; chili peppers where it is hot and dry (desert, savanna, badlands, jungle); corn and tomatoes on the plains;
 * strawberries in the woods; lettuce in the cool north (and the woods). Every seed can still turn up anywhere, only rarer.
 *
 * <p>Village chests (houses) get a few seeds too ({@code village_chest_chance}), weighted by the village's own biome.
 */
public final class SeedFinds {

    /** Every seed's weight anywhere: a seed is never impossible to find. */
    static final int BASE = 2;
    /** Rice far from any water and outside wet biomes: rarer still. */
    static final int DRY_RICE = 1;
    /** How much more often a seed is found where it belongs. */
    static final int AT_HOME = 6;

    private SeedFinds() {
    }

    /** What kind of place a biome is (by its key, {@code minecraft:swamp}; several can apply). */
    static boolean wet(String biome) {
        return has(biome, "swamp", "mangrove", "river", "beach", "jungle", "lush");
    }

    static boolean hot(String biome) {
        return has(biome, "desert", "savanna", "badlands", "jungle", "bamboo");
    }

    static boolean open(String biome) {
        return has(biome, "plains", "meadow", "savanna");
    }

    static boolean woods(String biome) {
        return has(biome, "forest", "birch", "cherry", "grove", "taiga", "meadow");
    }

    static boolean cool(String biome) {
        return has(biome, "taiga", "snowy", "frozen", "ice_spikes", "jagged", "windswept_hills", "windswept_forest",
                "windswept_gravelly") || (biome != null && biome.toLowerCase(Locale.ROOT).endsWith(":grove"));
    }

    private static boolean has(String biome, String... words) {
        String b = biome == null ? "" : biome.toLowerCase(Locale.ROOT);
        for (String w : words) {
            if (b.contains(w)) {
                return true;
            }
        }
        return false;
    }

    /** Each seed's weight in {@code biome}, with water within a few blocks or not. */
    public static Map<Crop, Integer> weights(String biome, boolean nearWater) {
        Map<Crop, Integer> w = new EnumMap<>(Crop.class);
        for (Crop c : Crop.values()) {
            w.put(c, BASE);
        }
        boolean wet = wet(biome);
        // rice by water outdoes anything else growing there (a pond on the plains is still rice's place)
        w.put(Crop.RICE, (wet || nearWater) ? BASE + (wet ? AT_HOME : 0) + (nearWater ? AT_HOME + 2 : 0) : DRY_RICE);
        if (hot(biome)) {
            w.merge(Crop.CHILI_PEPPER, AT_HOME, Integer::sum);
            w.merge(Crop.TOMATO, AT_HOME / 2, Integer::sum);
        }
        if (open(biome) && !cool(biome)) { // snowy plains are no place for corn
            w.merge(Crop.CORN, AT_HOME, Integer::sum);
            w.merge(Crop.TOMATO, AT_HOME / 2, Integer::sum);
        }
        if (woods(biome)) {
            w.merge(Crop.STRAWBERRY, AT_HOME, Integer::sum);
            w.merge(Crop.LETTUCE, AT_HOME / 2, Integer::sum);
        }
        if (cool(biome)) {
            w.merge(Crop.LETTUCE, AT_HOME, Integer::sum);
        }
        return w;
    }

    /** The crop {@code roll} (in [0, 1)) lands on, weighted by {@code weights}, in {@link Crop}'s order. */
    public static Crop pick(Map<Crop, Integer> weights, double roll) {
        int total = 0;
        for (int v : weights.values()) {
            total += Math.max(0, v);
        }
        if (total <= 0) {
            return Crop.values()[0];
        }
        double at = Math.max(0, Math.min(0.999_999_999, roll)) * total;
        int run = 0;
        Crop last = null;
        for (Crop c : Crop.values()) {
            int v = Math.max(0, weights.getOrDefault(c, 0));
            if (v == 0) {
                continue;
            }
            run += v;
            last = c;
            if (at < run) {
                return c;
            }
        }
        return last;
    }

    /** Whether breaking a plant of grass drops a seed: {@code roll} in [0, 1) under the chance. */
    public static boolean drops(double chance, double roll) {
        return chance > 0 && roll < chance;
    }

    /**
     * The biome a village's house chest stands for, by its loot table's key ({@code chests/village/village_desert_house}),
     * or null when the table is not a village house's.
     */
    public static String villageBiome(String lootTable) {
        if (lootTable == null) {
            return null;
        }
        String t = lootTable.toLowerCase(Locale.ROOT);
        if (!t.contains("chests/village/village_") || !t.endsWith("_house")) {
            return null;
        }
        String kind = t.substring(t.indexOf("village_") + "village_".length(), t.length() - "_house".length());
        return switch (kind) {
            case "plains" -> "minecraft:plains";
            case "desert" -> "minecraft:desert";
            case "savanna" -> "minecraft:savanna";
            case "snowy" -> "minecraft:snowy_plains";
            case "taiga" -> "minecraft:taiga";
            default -> "minecraft:" + kind;
        };
    }
}
