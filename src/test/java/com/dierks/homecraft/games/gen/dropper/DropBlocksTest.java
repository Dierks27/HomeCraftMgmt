package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.Palette;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Dropper's blocks (EVENTS-DROPPER-SPEC §B.1.3, §B.1.6 rule 8, §B.1.9): the colour language, the
 * shades that tell one plate from the next, what each block does to a falling player, and the lint that
 * admits water only as a still source and light only as the lamp.
 */
class DropBlocksTest {

    /**
     * How light each shade's top looks: the CIE L* (0 black, 100 white) of the mean linear colour of its
     * 26.3 texture ({@code smooth_sandstone} shows {@code sandstone_top}). Measured, never tuned: a new
     * block in a family is measured from its texture and added here.
     */
    private static final Map<String, Double> LIGHTNESS = Map.ofEntries(
            Map.entry("blue_concrete", 25.4), Map.entry("cyan_concrete", 45.9), Map.entry("light_blue_wool", 67.4),
            Map.entry("diamond_block", 87.2), Map.entry("nether_wart_block", 23.2),
            Map.entry("pink_terracotta", 43.8), Map.entry("pink_wool", 70.2), Map.entry("pale_oak_planks", 88.2),
            Map.entry("dark_oak_planks", 20.5), Map.entry("spruce_planks", 39.0), Map.entry("oak_planks", 57.6),
            Map.entry("smooth_sandstone", 85.5), Map.entry("obsidian", 5.3), Map.entry("purple_concrete", 29.8),
            Map.entry("magenta_wool", 50.3), Map.entry("brown_concrete", 28.9),
            Map.entry("orange_terracotta", 44.4), Map.entry("orange_wool", 63.3));

    private static double lightness(String block) {
        Double l = LIGHTNESS.get(block.substring("minecraft:".length()));
        assertNotNull(l, block + " has its measured lightness here");
        return l;
    }

    // ---- shades -----------------------------------------------------------------------------------------

    @Test
    void everyFamilyRunsFromDarkToLightInFourClearSteps() {
        assertEquals(List.of("sea", "rose", "honey", "violet", "ember"),
                DropBlocks.FAMILIES.stream().map(DropBlocks.Family::name).toList(), "five families");
        for (DropBlocks.Family f : DropBlocks.FAMILIES) {
            assertEquals(DropBlocks.SHADES, f.shades().size(), f.name() + ": four shades");
            for (int i = 1; i < f.shades().size(); i++) {
                double step = lightness(f.shades().get(i)) - lightness(f.shades().get(i - 1));
                assertTrue(step >= 15, f.name() + ": " + f.shades().get(i) + " is " + step + " lighter than "
                        + f.shades().get(i - 1) + ", at least 15");
            }
        }
    }

    @Test
    void aPlateAndWhatShowsThroughItsHoleAreNeverNearInShade() {
        for (int level = 0; level < DropRules.MAX_LEVELS; level++) {
            List<String> shades = DropBlocks.FAMILIES.get(DropBlocks.family(level)).shades();
            for (DropRules.Level kind : DropRules.Level.values()) {
                int plates = kind.layers();
                String name = kind + " in " + DropBlocks.FAMILIES.get(DropBlocks.family(level)).name();
                for (int plate = 0; plate + 1 < plates; plate++) {
                    double gap = Math.abs(lightness(DropBlocks.shade(level, plate, plates))
                            - lightness(DropBlocks.shade(level, plate + 1, plates)));
                    assertTrue(gap >= 15, name + ", plates " + (plate + 1) + " and " + (plate + 2) + " are " + gap
                            + " apart in lightness, at least 15 (dark again after the lightest too)");
                }
                String last = DropBlocks.shade(level, plates - 1, plates);
                assertEquals(shades.get(shades.size() - 1), last, name + ": the last plate is the lightest");
                for (double water : WATER) {
                    double gap = Math.abs(lightness(last) - water);
                    assertTrue(gap >= 12, name + ": its last plate is " + gap + " from the water under its hole");
                }
            }
            assertEquals(shades.get(0), DropBlocks.shade(level, 0, 8), "eight plates begin with the darkest");
            assertEquals(shades.get(2), DropBlocks.shade(level, 0, 6), "the Swirl's six with the third");
        }
    }

    /**
     * How light a pool's water looks from over it, by day and under the lamps at night: the least and the most of it
     * in the real client's pictures.
     */
    private static final double[] WATER = {30, 44};

    @Test
    void noTwoShaftsSideBySideShareAFamily() {
        for (int row = 0; row < 5; row++) {
            for (int column = 0; column < 5; column++) {
                int here = DropBlocks.family(row * 5 + column);
                if (column < 4) {
                    assertNotEquals(here, DropBlocks.family(row * 5 + column + 1), "along a row at " + row + "," + column);
                }
                if (row < 4) {
                    assertNotEquals(here, DropBlocks.family((row + 1) * 5 + column), "row to row at " + row + "," + column);
                }
            }
        }
        assertEquals(List.of(0, 1, 2, 3, 4), List.of(DropBlocks.family(0), DropBlocks.family(1), DropBlocks.family(2),
                DropBlocks.family(3), DropBlocks.family(4)), "and the first five shafts are all five families");
    }

    @Test
    void noPlateIsTheStartsTheCheckpointsOrTheFinishsColour() {
        Set<String> plates = new HashSet<>();
        DropBlocks.FAMILIES.forEach(f -> plates.addAll(f.shades()));
        for (String signal : List.of(Palette.START, Palette.CHECKPOINT, Palette.FINISH, DropBlocks.LIGHT,
                DropBlocks.WHITE_WALL)) {
            assertFalse(plates.contains(signal), "no plate is " + signal + ": it means something else here");
        }
        assertEquals(Palette.START, DropBlocks.LEDGE, "the ledge is the start colour");
        assertEquals(Palette.CHECKPOINT, DropBlocks.RIM, "the floor round a pool is a checkpoint");
        assertEquals(Palette.FINISH, DropBlocks.RIM_LAST, "and round the last pool the finish");
    }

    // ---- what a block does ------------------------------------------------------------------------------

    @Test
    void eachBlockDoesWhatItShouldToAFallingPlayer() {
        assertEquals(DropWorld.WALL, DropBlocks.kind("minecraft:blue_stained_glass"),
                "stained glass is a wall (the courses made before version 2)");
        assertEquals(DropWorld.WALL, DropBlocks.kind("minecraft:glass"), "so is clear glass");
        assertEquals(DropWorld.WALL, DropBlocks.kind("minecraft:white_concrete"), "and the white between two shafts");
        assertEquals(DropWorld.LEDGE, DropBlocks.kind(DropBlocks.LEDGE), "lime is the ledge");
        assertEquals(DropWorld.WATER, DropBlocks.kind(DropBlocks.WATER), "water is the splash");
        assertEquals(DropWorld.SOLID, DropBlocks.kind(DropBlocks.LIGHT), "a guide light is solid: a bonk");
        assertEquals(DropWorld.SOLID, DropBlocks.kind(DropBlocks.RIM), "so is the floor round a pool");
        assertEquals(DropWorld.AIR, DropBlocks.kind(DropBlocks.LAMP), "a lamp is nothing at all: you fall through it");
        for (DropBlocks.Family f : DropBlocks.FAMILIES) {
            for (String shade : f.shades()) {
                assertEquals(DropWorld.SOLID, DropBlocks.kind(shade), "and every plate is solid: " + shade);
            }
        }
        assertEquals(DropWorld.SOLID, DropBlocks.kind("minecraft:yellow_concrete"), "an old one's too");
    }

    @Test
    void aDropperPlacesOnlyPlainFullCubesStillWaterAndLamps() {
        for (String ok : List.of("minecraft:red_concrete", "minecraft:lime_concrete", "minecraft:gold_block",
                "minecraft:sea_lantern", "minecraft:glass", "minecraft:purple_stained_glass", DropBlocks.WATER,
                "minecraft:white_concrete", "minecraft:light[level=15]")) {
            assertTrue(DropBlocks.allowed(ok), ok + " is a Dropper block");
        }
        DropBlocks.FAMILIES.forEach(f -> f.shades().forEach(b -> assertTrue(DropBlocks.allowed(b), b + " is a plate")));
        for (String bad : List.of("minecraft:water[level=1]", "minecraft:water", "minecraft:lava",
                "minecraft:sand", "minecraft:smooth_stone_slab[type=bottom]", "minecraft:oak_sign",
                "minecraft:magenta_glazed_terracotta[facing=north]", "minecraft:slime_block",
                "minecraft:red_concrete[x=1]", "minecraft:light", "minecraft:light[level=7]",
                "minecraft:light[level=15,waterlogged=true]", "minecraft:pink_concrete")) {
            assertFalse(DropBlocks.allowed(bad), bad + " is not: only still water, full light, only full cubes");
        }
    }

    @Test
    void waterAndTheDroppersOwnBlocksAreNeverOnTheSharedPalette() {
        assertFalse(Palette.allowed(DropBlocks.WATER),
                "water stays out of Palette.ALLOWED: every other generator refuses it");
        assertTrue(DropBlocks.POOL_WATER.contains(DropBlocks.WATER), "the Dropper admits it through its own set");
        for (String b : DropBlocks.PENDING_C1) {
            assertFalse(DropBlocks.isWater(b), "nothing pending for C1 is a fluid: " + b);
        }
        Set<String> own = new HashSet<>();
        own.add(Palette.id(DropBlocks.LAMP));
        for (DropBlocks.Family f : DropBlocks.FAMILIES) {
            for (String b : f.shades()) {
                if (!Palette.allowed(b)) {
                    own.add(b);
                }
            }
        }
        assertEquals(own, Palette.DROPPER_BLOCKS, "the Dropper's own set is the shades nobody else has, and the light");
    }
}
