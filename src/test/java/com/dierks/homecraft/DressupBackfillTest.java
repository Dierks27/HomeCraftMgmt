package com.dierks.homecraft;

import com.dierks.homecraft.dressup.DressSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.unicorn.UnicornSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@code dressup:} and {@code unicorn:} sections come through the backfill, not a revision, as {@code kitchen:} did:
 * an owner's older file gains every key with its bundled comments (the sections' headers too), and a value the owner
 * already set is kept.
 */
class DressupBackfillTest {

    @Test
    void anOlderFileGetsBothSectionsWithTheirComments() {
        YamlConfiguration old = LayoutFixtures.v036();
        assertFalse(old.contains("dressup"), "0.36 had no Wardrobe");
        assertFalse(old.contains("unicorn"));
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String key : List.of("dressup.enabled", "dressup.worlds", "dressup.show_in", "dressup.mirror",
                "dressup.house_mirror", "recipes.mirror.shape", "recipes.mirror.ingredients.F",
                "dressup.prices.tiara_silver", "dressup.prices.wings_butterfly", "dressup.goals.flowers",
                "dressup.goals.jumps", "dressup.prices.suit_dinner", "dressup.prices.cape_starlight",
                "dressup.goals.teas", "dressup.goals.dances", "dressup.goals.fish", "unicorn.enabled", "unicorn.price", "unicorn.worlds", "unicorn.speed",
                "unicorn.jump", "unicorn.horn", "unicorn.horn_forward", "unicorn.horn_up", "unicorn.trail",
                "unicorn.flowers", "unicorn.follow", "unicorn.come_distance", "unicorn.soft_landing",
                "unicorn.glide", "unicorn.glide_down", "unicorn.glide_forward", "unicorn.climb", "unicorn.wings",
                "unicorn.rainbow_dye", "unicorn.goodbye",
                "unicorn.needs")) {
            assertTrue(added.contains(key), key + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertEquals(List.of("GFG", "GPG", "GPG"), after.getStringList("recipes.mirror.shape"), "with its recipe");
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(after, null));
        assertEquals(UnicornSettings.DEFAULTS, UnicornSettings.parse(after, null));
        assertTrue(String.join("\n", after.getComments("dressup")).contains("Dress-up: the Wardrobe"),
                "the section's header comes with it: " + after.getComments("dressup"));
        assertTrue(String.join("\n", after.getComments("unicorn")).contains("The unicorn"),
                "and the unicorn's: " + after.getComments("unicorn"));
        assertFalse(after.getInlineComments("dressup.enabled").isEmpty(), "and each key's comment");
        assertFalse(after.getInlineComments("unicorn.speed").isEmpty());
        assertFalse(after.getComments("dressup.prices").isEmpty());
    }

    @Test
    void theOwnersOwnValuesAreKept() {
        YamlConfiguration mine = LayoutFixtures.v036();
        mine.set("dressup.enabled", false);
        mine.set("dressup.prices.dress_blue", 5);
        mine.set("unicorn.price", 0);
        List<String> added = HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertFalse(added.contains("dressup.enabled"));
        assertFalse(added.contains("unicorn.price"));
        assertTrue(added.contains("dressup.prices.suit_prince"), "a file with some prices gets the new ones: " + added);
        assertFalse(mine.getBoolean("dressup.enabled"), "switched off stays off");
        assertEquals(5, mine.getInt("dressup.prices.dress_blue"));
        assertEquals(40, mine.getInt("dressup.prices.dress_purple"), "and the rest filled in");
        assertEquals(0, mine.getInt("unicorn.price"));
        assertTrue(mine.getBoolean("unicorn.enabled"));
        mine.set("dressup.house_mirror", false);
        mine.set("recipes.mirror.ingredients.G", "IRON_INGOT");
        HomeCraftManagement.backfillConfig(mine, LayoutFixtures.bundled());
        assertFalse(mine.getBoolean("dressup.house_mirror"), "no mirrors stays no mirrors");
        assertEquals("IRON_INGOT", mine.getString("recipes.mirror.ingredients.G"), "and his own recipe his own");
    }
}
