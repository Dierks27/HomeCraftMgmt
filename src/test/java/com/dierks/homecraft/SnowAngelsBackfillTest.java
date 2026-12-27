package com.dierks.homecraft;

import com.dierks.homecraft.angel.AngelSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The {@code snow_angels:} section comes through the backfill, not a revision, as {@code wand:} did. */
class SnowAngelsBackfillTest {

    private static final List<String> KEYS = List.of("enabled", "tap", "wand_snow", "days", "per_player", "per_chunk");

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("snow_angels"));
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : KEYS) {
            assertTrue(added.contains("snow_angels." + key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertTrue(String.join("\n", after.getComments("snow_angels")).contains("Snow angels"),
                "the section's header comes with it: " + after.getComments("snow_angels"));
        for (String key : KEYS) {
            assertFalse(after.getInlineComments("snow_angels." + key).isEmpty(), key + " says what it is");
        }
        List<String> warns = new ArrayList<>();
        assertEquals(AngelSettings.DEFAULTS, AngelSettings.parse(after, warns::add), "and reads as shipped");
        assertEquals(List.of(), warns);
    }

    @Test
    void theOwnersOwnValuesAreKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("snow_angels.tap", false);
        mine.set("snow_angels.days", 30);
        HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        AngelSettings s = AngelSettings.parse(LayoutFixtures.reread(mine), null);
        assertEquals(new AngelSettings(true, false, true, 30, 12, 6), s);
    }

    @Test
    void nonsenseIsSaidAndNotUsed() {
        YamlConfiguration odd = new YamlConfiguration();
        odd.set("snow_angels.enabled", "perhaps");
        odd.set("snow_angels.days", 900);
        odd.set("snow_angels.per_player", "many");
        List<String> warns = new ArrayList<>();
        assertEquals(new AngelSettings(true, true, true, 60, 12, 6), AngelSettings.parse(odd, warns::add));
        assertEquals(3, warns.size(), warns.toString());
        assertEquals(AngelSettings.DEFAULTS, AngelSettings.parse(null, null));
    }
}
