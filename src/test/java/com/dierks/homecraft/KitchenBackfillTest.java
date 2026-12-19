package com.dierks.homecraft;

import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code kitchen:} section (0.63) comes through the backfill, not a revision, as {@code arcade.events.christmas} and
 * {@code games.snowball} did: an owner's older file gains every key with its bundled comments (the section's header
 * too), and a value the owner already set is kept.
 */
class KitchenBackfillTest {

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("kitchen"), "0.36 had no Kitchen");
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : List.of("kitchen.enabled", "kitchen.effects", "kitchen.effect_seconds", "kitchen.disabled",
                "kitchen.book_pictures")) {
            assertTrue(added.contains(key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertTrue(after.getBoolean("kitchen.enabled"));
        assertTrue(after.getBoolean("kitchen.effects"));
        assertEquals(0, after.getInt("kitchen.effect_seconds"));
        assertEquals(List.of(), after.getStringList("kitchen.disabled"));
        assertTrue(String.join("\n", after.getComments("kitchen")).contains("The Kitchen (0.63)"),
                "the section's header comes with it: " + after.getComments("kitchen"));
        assertFalse(after.getInlineComments("kitchen.effects").isEmpty(), "and each key's comment");
    }

    /** 0.64.0: a 0.63 file, which has the section but not {@code book_pictures}, gains just that key, commented. */
    @Test
    void a063FileGetsBookPictures() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("kitchen.enabled", true);
        mine.set("kitchen.effects", false);
        mine.set("kitchen.effect_seconds", 0);
        mine.set("kitchen.disabled", List.of("taco"));
        List<String> added = HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertTrue(added.contains("kitchen.book_pictures"), added.toString());
        assertFalse(added.contains("kitchen.effects"), "the owner's own keys are left alone");
        YamlConfiguration after = LayoutFixtures.reread(mine);
        assertTrue(after.getBoolean("kitchen.book_pictures"), "on, as shipped");
        assertFalse(after.getBoolean("kitchen.effects"));
        assertTrue(String.join("\n", after.getComments("kitchen.book_pictures")).contains("JEI"),
                "with its comment: " + after.getComments("kitchen.book_pictures"));
        YamlConfiguration off = LayoutFixtures.v036();
        off.set("kitchen.book_pictures", false);
        HomeCraftManagement.backfillConfig(off, LayoutFixtures.bundled());
        assertFalse(off.getBoolean("kitchen.book_pictures"), "switched off stays off");
    }

    @Test
    void theOwnersOwnValueIsKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("kitchen.effects", false);
        mine.set("kitchen.disabled", List.of("taco"));
        HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertFalse(mine.getBoolean("kitchen.effects"), "no treats, as the owner set it");
        assertEquals(List.of("taco"), mine.getStringList("kitchen.disabled"));
        assertTrue(mine.getBoolean("kitchen.enabled"), "and the rest filled in");
    }
}
