package com.dierks.homecraft;

import com.dierks.homecraft.config.WandConfig;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.wand.Spell;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code wand:} section comes through the backfill, not a revision, as {@code kitchen:} did: an owner's older file
 * gains every key with its bundled comments (the section's header too), and a value the owner already set is kept.
 */
class WandBackfillTest {

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("wand"), "0.36 had no Magic Wand");
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        List<String> want = new ArrayList<>(List.of("wand.enabled", "wand.worlds", "wand.sneak_scroll",
                "wand.bloom_seconds", "wand.rainbow_sheep_seconds", "wand.size_seconds", "wand.float_seconds",
                "wand.dance_seconds", "wand.bubbles_wash"));
        for (Spell s : Spell.values()) {
            want.add("wand.spells." + s.id() + ".enabled");
            want.add("wand.spells." + s.id() + ".cooldown_seconds");
        }
        for (String key : want) {
            assertTrue(added.contains(key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertTrue(after.getBoolean("wand.enabled"));
        assertEquals(List.of(), after.getStringList("wand.worlds"));
        assertEquals(60, after.getInt("wand.rainbow_sheep_seconds"));
        assertEquals(30, after.getDouble("wand.spells.grow.cooldown_seconds"));
        assertTrue(String.join("\n", after.getComments("wand")).contains("The Magic Wand"),
                "the section's header comes with it: " + after.getComments("wand"));
        assertFalse(after.getComments("wand.worlds").isEmpty(), "and each key's comment");
        assertFalse(after.getComments("wand.spells").isEmpty());
        for (Spell s : Spell.values()) {
            assertFalse(after.getInlineComments("wand.spells." + s.id() + ".enabled").isEmpty()
                    && after.getComments("wand.spells." + s.id()).isEmpty(), s.id() + " says what it is");
        }
        List<String> warns = new ArrayList<>();
        assertEquals(WandConfig.Wand.DEFAULTS, WandConfig.parse(after, warns::add), "and reads as shipped");
        assertEquals(List.of(), warns);
    }

    @Test
    void theOwnersOwnValueIsKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("wand.enabled", false);
        mine.set("wand.spells.grow.cooldown_seconds", 120);
        mine.set("wand.spells.giant.enabled", false);
        List<String> added = HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertFalse(added.contains("wand.enabled"), "the owner's own keys are left alone");
        assertFalse(added.contains("wand.spells.grow.cooldown_seconds"));
        assertTrue(added.contains("wand.spells.grow.enabled"), "and the rest filled in round them");
        assertTrue(added.contains("wand.spells.giant.cooldown_seconds"));
        YamlConfiguration after = LayoutFixtures.reread(mine);
        assertFalse(after.getBoolean("wand.enabled"), "off, as the owner set it");
        assertEquals(120, after.getInt("wand.spells.grow.cooldown_seconds"));
        assertFalse(after.getBoolean("wand.spells.giant.enabled"));
        assertTrue(after.getBoolean("wand.spells.sparkle.enabled"));
    }

    @Test
    void aFileThatHasItAllGainsNothing() {
        YamlConfiguration now = LayoutFixtures.bundled();
        List<String> added = HomeCraftManagement.backfillConfig(now, LayoutFixtures.bundled());
        for (String key : added) {
            assertFalse(key.startsWith("wand"), "nothing of the wand to add: " + key);
        }
    }
}
