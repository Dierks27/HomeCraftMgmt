package com.dierks.homecraft;

import com.dierks.homecraft.food.farm.FarmSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, {@code food.farm} comes through the backfill, not a revision (as {@code arcade.radar}, {@code RadarBackfillTest}):
 * an owner's file from before it gains every key with its comments (the section's header too), a value the owner already
 * set is kept, and {@code config_revision} is never written.
 */
class FarmBackfillTest {

    private static final List<String> KEYS = List.of("enabled", "worlds", "grow_minutes", "grass_seed_chance",
            "tall_grass_seed_chance", "village_chest_chance", "rice_needs_water", "right_click_harvest",
            "max_plants_per_chunk");

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v0381();
        assertFalse(old.contains("food"), "0.38.1 had no Kitchen");
        Object revision = old.get("config_revision");
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : KEYS) {
            assertTrue(added.contains("food.farm." + key), key + ": " + added);
        }
        assertFalse(added.contains("config_revision"));
        assertEquals(revision, old.get("config_revision"));
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertEquals(FarmSettings.DEFAULTS, FarmSettings.parse(after, null), "the shipped farm, as the bundled file");
        assertTrue(String.join("\n", after.getComments("food.farm")).contains("tomatoes, lettuce, corn"),
                "the section's header comes with it: " + after.getComments("food.farm"));
        for (String key : KEYS) {
            assertFalse(after.getComments("food.farm." + key).isEmpty(), key + " is explained");
        }
    }

    @Test
    void theOwnersOwnValueIsKept() {
        YamlConfiguration mine = LayoutFixtures.v0381();
        mine.set("food.farm.grow_minutes", 45);
        HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertEquals(45, mine.getInt("food.farm.grow_minutes"), "as the owner set it");
        assertEquals(0.06, mine.getDouble("food.farm.grass_seed_chance"), "and the rest filled in");
    }

    @Test
    void theRevisionDoesNotMove() {
        assertEquals(30, HomeCraftManagement.CONFIG_REVISION, "the farm rides the backfill, not a new revision");
    }
}
