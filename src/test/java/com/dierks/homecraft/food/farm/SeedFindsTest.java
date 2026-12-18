package com.dierks.homecraft.food.farm;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, where seeds are found ({@link SeedFinds}): a seed from grass at the configured chance; each seed most often
 * where it would grow (rice by water, chili where it's hot, corn on the plains, strawberries in the woods), and every seed
 * still possible anywhere; village house chests by the village's biome. At the shipped 6 %, a player breaking grass
 * finds a seed within a few minutes.
 */
class SeedFindsTest {

    private static Crop most(Map<Crop, Integer> w) {
        Crop best = null;
        for (Map.Entry<Crop, Integer> e : w.entrySet()) {
            if (best == null || e.getValue() > w.get(best)) {
                best = e.getKey();
            }
        }
        return best;
    }

    @Test
    void eachSeedIsMostCommonWhereItWouldGrow() {
        assertEquals(Crop.RICE, most(SeedFinds.weights("minecraft:swamp", false)));
        assertEquals(Crop.RICE, most(SeedFinds.weights("minecraft:mangrove_swamp", true)));
        assertEquals(Crop.RICE, most(SeedFinds.weights("minecraft:river", false)));
        assertEquals(Crop.RICE, most(SeedFinds.weights("minecraft:plains", true)), "by a pond on the plains too");
        assertEquals(Crop.CHILI_PEPPER, most(SeedFinds.weights("minecraft:desert", false)));
        assertEquals(Crop.CHILI_PEPPER, most(SeedFinds.weights("minecraft:badlands", false)));
        assertEquals(Crop.CORN, most(SeedFinds.weights("minecraft:plains", false)));
        assertEquals(Crop.CORN, most(SeedFinds.weights("minecraft:sunflower_plains", false)));
        assertEquals(Crop.STRAWBERRY, most(SeedFinds.weights("minecraft:forest", false)));
        assertEquals(Crop.STRAWBERRY, most(SeedFinds.weights("minecraft:cherry_grove", false)));
        assertEquals(Crop.LETTUCE, most(SeedFinds.weights("minecraft:snowy_plains", false)));
        Map<Crop, Integer> savanna = SeedFinds.weights("minecraft:savanna", false);
        assertTrue(savanna.get(Crop.CHILI_PEPPER) > savanna.get(Crop.LETTUCE), "savanna: hot");
        assertTrue(savanna.get(Crop.TOMATO) > savanna.get(Crop.LETTUCE), "tomatoes like it warm");
    }

    @Test
    void everySeedCanTurnUpAnywhere() {
        for (String biome : new String[]{"minecraft:plains", "minecraft:desert", "minecraft:the_void", "", null,
                "minecraft:dark_forest", "minecraft:ice_spikes"}) {
            for (boolean water : new boolean[]{false, true}) {
                Map<Crop, Integer> w = SeedFinds.weights(biome, water);
                assertEquals(Crop.values().length, w.size());
                for (Crop c : Crop.values()) {
                    assertTrue(w.get(c) >= 1, c + " in " + biome);
                }
            }
        }
        Map<Crop, Integer> dry = SeedFinds.weights("minecraft:desert", false);
        assertEquals(SeedFinds.DRY_RICE, dry.get(Crop.RICE), "rice in a dry desert: the rarest");
    }

    @Test
    void pickFollowsTheWeights() {
        Map<Crop, Integer> w = new EnumMap<>(Crop.class);
        w.put(Crop.TOMATO, 1);
        w.put(Crop.RICE, 3);
        assertEquals(Crop.TOMATO, SeedFinds.pick(w, 0.0));
        assertEquals(Crop.TOMATO, SeedFinds.pick(w, 0.2499));
        assertEquals(Crop.RICE, SeedFinds.pick(w, 0.25));
        assertEquals(Crop.RICE, SeedFinds.pick(w, 0.9999));
        assertEquals(Crop.RICE, SeedFinds.pick(w, 1.0), "the top of the range is the last seed");
        Map<Crop, Integer> swamp = SeedFinds.weights("minecraft:swamp", true);
        Random r = new Random(11);
        Map<Crop, Integer> seen = new EnumMap<>(Crop.class);
        for (int i = 0; i < 20_000; i++) {
            seen.merge(SeedFinds.pick(swamp, r.nextDouble()), 1, Integer::sum);
        }
        int total = swamp.values().stream().mapToInt(Integer::intValue).sum();
        for (Crop c : Crop.values()) {
            double want = 20_000.0 * swamp.get(c) / total;
            assertEquals(want, seen.getOrDefault(c, 0), want * 0.1 + 30, c + " about its share");
        }
    }

    @Test
    void theChanceIsTheConfiguredOne() {
        assertTrue(SeedFinds.drops(0.06, 0.0));
        assertTrue(SeedFinds.drops(0.06, 0.0599));
        assertFalse(SeedFinds.drops(0.06, 0.06));
        assertFalse(SeedFinds.drops(0, 0.0), "0: never");
        assertTrue(SeedFinds.drops(1, 0.9999), "1: always");
        Random r = new Random(5);
        int found = 0;
        for (int i = 0; i < 100_000; i++) {
            found += SeedFinds.drops(FarmSettings.DEFAULTS.grassChance(), r.nextDouble()) ? 1 : 0;
        }
        assertEquals(6_000, found, 400);
    }

    @Test
    void foundWithinAFewMinutesOfLooking() {
        // a player breaks grass about once a second: at the shipped chance, 9 in 10 find a seed within a minute
        double none = Math.pow(1 - FarmSettings.DEFAULTS.grassChance(), 60);
        assertTrue(none < 0.1, "only " + none + " find nothing in a minute");
        double noneIn3 = Math.pow(1 - FarmSettings.DEFAULTS.grassChance(), 180);
        assertTrue(noneIn3 < 0.0001, "everyone has one within three minutes");
    }

    @Test
    void villageChestsByTheirVillage() {
        assertEquals("minecraft:desert", SeedFinds.villageBiome("minecraft:chests/village/village_desert_house"));
        assertEquals("minecraft:plains", SeedFinds.villageBiome("minecraft:chests/village/village_plains_house"));
        assertEquals("minecraft:snowy_plains", SeedFinds.villageBiome("minecraft:chests/village/village_snowy_house"));
        assertEquals("minecraft:taiga", SeedFinds.villageBiome("minecraft:chests/village/village_taiga_house"));
        assertEquals("minecraft:savanna", SeedFinds.villageBiome("minecraft:chests/village/village_savanna_house"));
        assertNull(SeedFinds.villageBiome("minecraft:chests/village/village_weaponsmith"), "a smithy isn't a house");
        assertNull(SeedFinds.villageBiome("minecraft:chests/simple_dungeon"));
        assertNull(SeedFinds.villageBiome(null));
        assertEquals(Crop.CHILI_PEPPER, most(SeedFinds.weights(
                SeedFinds.villageBiome("minecraft:chests/village/village_desert_house"), false)));
    }
}
