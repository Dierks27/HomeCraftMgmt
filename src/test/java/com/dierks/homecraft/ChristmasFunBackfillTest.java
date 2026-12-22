package com.dierks.homecraft;

import com.dierks.homecraft.config.ChristmasConfig;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.config.ChristmasFunConfigTest;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.66.0, the little Christmas events' keys come through the backfill, not a revision (as {@code food.farm},
 * {@code FarmBackfillTest}): an owner's file from before them gains every key with its comments, a file that has
 * Christmas's section already gains only the new ones, and a value the owner set is kept.
 */
class ChristmasFunBackfillTest {

    private static final List<String> KEYS = ChristmasFunConfigTest.KEYS;

    private static YamlConfiguration yaml(String section) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("arcade:\n  events:\n    christmas:\n" + section.indent(6));
        return c;
    }

    @Test
    void anOlderFileGetsTheKeysWithTheirComments() {
        YamlConfiguration old = LayoutFixtures.v0381();
        assertFalse(old.contains(ChristmasConfig.PATH), "0.38.1 had no Christmas");
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : KEYS) {
            assertTrue(added.contains(ChristmasConfig.PATH + "." + key), key + ": not backfilled");
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertEquals(Fun.DEFAULTS, ChristmasConfig.parseFun(after, null));
        for (String section : List.of("elf", "reindeer", "cookies", "arrival_hint")) {
            assertFalse(after.getComments(ChristmasConfig.PATH + "." + section).isEmpty(), section + " is explained");
        }
    }

    @Test
    void aFileWithChristmasButNotTheLittleEventsGainsThemAndKeepsItsOwn() throws Exception {
        YamlConfiguration mine = yaml("""
                enabled: true
                present_tokens: 250
                elf:
                  tokens: 7
                """);
        List<String> added = HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertTrue(added.contains(ChristmasConfig.PATH + ".reindeer.enabled"), added.toString());
        assertTrue(added.contains(ChristmasConfig.PATH + ".elf.enabled"));
        assertFalse(added.contains(ChristmasConfig.PATH + ".elf.tokens"), "the owner's own is kept");
        assertEquals(7, mine.getInt(ChristmasConfig.PATH + ".elf.tokens"));
        assertEquals(250, mine.getInt(ChristmasConfig.PATH + ".present_tokens"));
        assertEquals(7, ChristmasConfig.parseFun(LayoutFixtures.reread(mine), null).elfTokens());
    }

    @Test
    void theRevisionDoesNotMove() {
        assertEquals(30, HomeCraftManagement.CONFIG_REVISION, "the little events ride the backfill, not a new revision");
    }
}
