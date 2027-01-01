package com.dierks.homecraft;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.games.hideout.HideOutside;
import com.dierks.homecraft.games.hideout.OutSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An owner's config from before Hide and Seek outside is given its whole block by the backfill. */
class HideOutsideConfigBackfillTest {

    private static YamlConfiguration backfilled(YamlConfiguration c) {
        HomeCraftManagement.migrateConfig(c, "world");
        HomeCraftManagement.backfillConfig(c, LayoutFixtures.bundled());
        return LayoutFixtures.reread(c);
    }

    @Test
    void anOlderFileGetsTheWholeBlockWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v0381();
        assertNull(old.get("games.hide_outside"));
        YamlConfiguration after = backfilled(old);
        YamlConfiguration bundled = LayoutFixtures.bundled();
        for (String k : OutSettings.KEYS) {
            String key = "games.hide_outside." + k;
            assertEquals(bundled.get(key), after.get(key), key);
            assertEquals(bundled.getComments(key), after.getComments(key), key);
            assertFalse(after.getComments(key).isEmpty(), key + " is explained");
        }
        YamlConfiguration mine = LayoutFixtures.bundled();
        mine.set("games.hide_outside", null);
        mine.set("games.hide_outside.night_sight", false);
        OutSettings read = GamesConfig.parse(backfilled(mine), w -> { }).settings(HideOutside.SPEC);
        assertFalse(read.nightSight(), "the owner's own choice is kept");
        assertTrue(read.mapsOff(), "and the rest is filled in");
    }
}
