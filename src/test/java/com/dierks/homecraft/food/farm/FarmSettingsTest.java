package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, {@code food.farm}: the bundled file is exactly the shipped settings with no WARN; a number out of range is
 * squeezed with one WARN naming the key; the worlds default to the economy's. The backfill: {@code FarmBackfillTest}.
 */
class FarmSettingsTest {

    private static YamlConfiguration yaml(String section) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("food:\n  farm:\n" + section.indent(4));
        return c;
    }

    @Test
    void theBundledFileIsTheShippedSettings() {
        List<String> warnings = new ArrayList<>();
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(FarmSettings.DEFAULTS, FarmSettings.parse(bundled, warnings::add));
        assertEquals(List.of(), warnings);
        assertTrue(bundled.isConfigurationSection(FarmSettings.PATH), "the section ships, so the backfill adds it");
    }

    @Test
    void theShippedSettings() {
        FarmSettings d = FarmSettings.DEFAULTS;
        assertTrue(d.enabled());
        assertEquals(List.of(), d.worlds(), "the economy's worlds");
        assertEquals(20, d.growMinutes());
        assertEquals(0.06, d.grassChance());
        assertEquals(0.08, d.tallGrassChance());
        assertEquals(0.5, d.villageChestChance());
        assertTrue(d.riceNeedsWater());
        assertTrue(d.rightClickHarvest());
        assertEquals(128, d.maxPlantsPerChunk());
        assertFalse(FarmSettings.OFF.enabled());
        assertEquals(FarmSettings.DEFAULTS, FarmSettings.OFF.withEnabled(true));
    }

    @Test
    void noSectionIsTheShippedSettingsWithoutAWarn() {
        List<String> warnings = new ArrayList<>();
        assertEquals(FarmSettings.DEFAULTS, FarmSettings.parse(new YamlConfiguration(), warnings::add));
        assertEquals(FarmSettings.DEFAULTS, FarmSettings.parse(null, warnings::add));
        assertEquals(List.of(), warnings);
    }

    @Test
    void theOwnersOwnSettings() throws Exception {
        List<String> warnings = new ArrayList<>();
        FarmSettings s = FarmSettings.parse(yaml("""
                enabled: false
                worlds: [world, farmland]
                grow_minutes: 5
                grass_seed_chance: 0.5
                tall_grass_seed_chance: 1
                village_chest_chance: 0
                rice_needs_water: false
                right_click_harvest: false
                max_plants_per_chunk: 16
                """), warnings::add);
        assertEquals(List.of(), warnings);
        assertEquals(new FarmSettings(false, List.of("world", "farmland"), 5, 0.5, 1, 0, false, false, 16), s);
    }

    @Test
    void outOfRangeIsSqueezedWithOneWarnEach() throws Exception {
        List<String> warnings = new ArrayList<>();
        FarmSettings s = FarmSettings.parse(yaml("""
                grow_minutes: 0
                grass_seed_chance: 3
                tall_grass_seed_chance: lots
                max_plants_per_chunk: 99999
                """), warnings::add);
        assertEquals(1, s.growMinutes());
        assertEquals(1, s.grassChance());
        assertEquals(FarmSettings.DEFAULTS.tallGrassChance(), s.tallGrassChance(), "not a number: the shipped one");
        assertEquals(1024, s.maxPlantsPerChunk());
        assertEquals(4, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("food.farm.grow_minutes"), warnings.get(0));
        assertTrue(warnings.get(2).contains("food.farm.tall_grass_seed_chance"), warnings.get(2));
    }

    @Test
    void theWorlds() {
        FarmSettings economy = FarmSettings.DEFAULTS;
        assertTrue(economy.inWorld("world", List.of("world")));
        assertTrue(economy.inWorld("World", List.of("world")), "names as Bukkit's: any case");
        assertFalse(economy.inWorld("games", List.of("world")), "not the Games' worlds");
        assertTrue(economy.inWorld("anything", List.of()), "no worlds named anywhere: everywhere");
        assertFalse(economy.inWorld(null, List.of()));
        FarmSettings own = new FarmSettings(true, List.of("farm"), 20, 0.06, 0.08, 0.5, true, true, 128);
        assertTrue(own.inWorld("farm", List.of("world")));
        assertFalse(own.inWorld("world", List.of("world")), "the farm's own list wins");
    }
}
