package com.dierks.homecraft;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.games.group.GroupSettings;
import com.dierks.homecraft.games.group.PlayTogether;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.68.0: an owner's config from before playing together ({@code games.group}) is given the whole block by the
 * backfill, with its comments, and reads as shipped; an owner's own choice in it is kept; and nothing the old party
 * races read was taken away, so an older file loads without a warning about a key that is gone.
 */
class GroupConfigBackfillTest {

    private static YamlConfiguration backfilled(YamlConfiguration c) {
        HomeCraftManagement.migrateConfig(c, "world");
        HomeCraftManagement.backfillConfig(c, LayoutFixtures.bundled());
        return LayoutFixtures.reread(c);
    }

    @Test
    void anOlderFileGetsTheWholeBlockWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v0381();
        assertNull(old.get("games.group"), "fixture: 0.38.1 knew no groups");
        YamlConfiguration after = backfilled(old);
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(GroupSettings.KEYS,
                new ArrayList<>(after.getConfigurationSection("games.group").getKeys(false)), "every key, in order");
        for (String k : GroupSettings.KEYS) {
            String key = "games.group." + k;
            assertEquals(bundled.get(key), after.get(key), key + " is the shipped value");
            assertEquals(bundled.getComments(key), after.getComments(key), key + " comes with its comment");
            assertFalse(after.getComments(key).isEmpty(), key + " is explained");
        }
        assertEquals(bundled.getComments("games.group"), after.getComments("games.group"), "and the block's header");
        List<String> warns = new ArrayList<>();
        assertEquals(GroupSettings.defaults(), GamesConfig.parse(after, warns::add).settings(PlayTogether.SPEC));
        assertTrue(warns.stream().noneMatch(w -> w.contains("games.group") || w.contains("party")),
                "nothing about groups or the old parties is warned about: " + warns);
    }

    @Test
    void anOwnersOwnChoiceIsKeptAndTheRestFilledIn() {
        YamlConfiguration mine = LayoutFixtures.bundled();
        mine.set("games.group", null);
        mine.set("games.group.go_seconds", 0);
        mine.set("games.group.enabled", false);
        YamlConfiguration after = backfilled(mine);
        assertEquals(0, after.getInt("games.group.go_seconds"), "the owner's own value");
        assertFalse(after.getBoolean("games.group.enabled"), "and their off switch");
        assertEquals(20, after.getInt("games.group.race_minutes"), "the rest is filled in");
        GroupSettings read = GamesConfig.parse(after, w -> { }).settings(PlayTogether.SPEC);
        assertFalse(read.enabled());
        assertEquals(0, read.goSeconds());
    }

    @Test
    void theKeysTheOldPartyRacesReadAreStillThere() {
        YamlConfiguration bundled = LayoutFixtures.bundled();
        for (String k : List.of("games.trials.party_max", "games.trials.warmup_seconds")) {
            assertTrue(bundled.contains(k), k + " still ships: no key was removed in 0.68.0");
        }
    }
}
