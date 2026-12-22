package com.dierks.homecraft;

import com.dierks.homecraft.dressup.DressSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code dressup:} section comes through the backfill, not a revision, as {@code kitchen:} did:
 * an owner's older file gains every key with its bundled comments (the sections' headers too), and a value the owner
 * already set is kept.
 */
class DressupBackfillTest {

    @Test
    void anOlderFileGetsTheSectionWithItsComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("dressup"), "0.36 had no Wardrobe");
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : List.of("dressup.enabled", "dressup.worlds", "dressup.show_in", "dressup.mirror",
                "dressup.prices.tiara_silver", "dressup.prices.wings_butterfly", "dressup.goals.flowers",
                "dressup.goals.jumps")) {
            assertTrue(added.contains(key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(after, null));
        assertTrue(String.join("\n", after.getComments("dressup")).contains("Dress-up: the Wardrobe"),
                "the section's header comes with it: " + after.getComments("dressup"));
        assertFalse(after.getInlineComments("dressup.enabled").isEmpty(), "and each key's comment");
        assertFalse(after.getComments("dressup.prices").isEmpty());
    }

    @Test
    void theOwnersOwnValuesAreKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("dressup.enabled", false);
        mine.set("dressup.prices.dress_blue", 5);
        List<String> added = HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertFalse(added.contains("dressup.enabled"));
        assertFalse(mine.getBoolean("dressup.enabled"), "switched off stays off");
        assertEquals(5, mine.getInt("dressup.prices.dress_blue"));
        assertEquals(40, mine.getInt("dressup.prices.dress_purple"), "and the rest filled in");
    }
}
