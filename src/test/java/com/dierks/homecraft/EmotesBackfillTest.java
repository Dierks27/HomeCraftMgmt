package com.dierks.homecraft;

import com.dierks.homecraft.emote.EmoteSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The {@code emotes:} section comes through the backfill, not a revision, as {@code snow_angels:} did. */
class EmotesBackfillTest {

    private static final List<String> KEYS = List.of("enabled", "own_view", "answers");

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("emotes"));
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : KEYS) {
            assertTrue(added.contains("emotes." + key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertTrue(String.join("\n", after.getComments("emotes")).contains("Emotes"), "with its header");
        for (String key : KEYS) {
            assertFalse(after.getInlineComments("emotes." + key).isEmpty(), key + " says what it is");
        }
        List<String> warns = new ArrayList<>();
        assertEquals(EmoteSettings.DEFAULTS, EmoteSettings.parse(after, warns::add), "and reads as shipped");
        assertEquals(List.of(), warns);
    }

    @Test
    void theOwnersOwnValuesAreKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("emotes.enabled", false);
        mine.set("emotes.own_view", "Eyes");
        HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertEquals(new EmoteSettings(false, EmoteSettings.View.EYES, true),
                EmoteSettings.parse(LayoutFixtures.reread(mine), null));
    }

    @Test
    void nonsenseIsSaidAndNotUsed() {
        YamlConfiguration odd = new YamlConfiguration();
        odd.set("emotes.answers", "perhaps");
        odd.set("emotes.own_view", "sideways");
        List<String> warns = new ArrayList<>();
        assertEquals(EmoteSettings.DEFAULTS, EmoteSettings.parse(odd, warns::add));
        assertEquals(2, warns.size(), warns.toString());
        assertEquals(EmoteSettings.DEFAULTS, EmoteSettings.parse(null, null));
    }
}
