package com.dierks.homecraft;

import com.dierks.homecraft.dressup.DressSettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Config revision 30: {@code dressup.show_in} gains {@code castle} once on a file from 0.66 to 0.68, so she arrives at the
 * castle with her dress on; a list the owner emptied or changed is respected; a fresh file needs no step; and an older
 * file gets the {@code games.castle} block from the backfill.
 */
class CastleConfigMigrationTest {

    /** A 0.68.0 file: the shipped Wardrobe list with its shipped comment. */
    private static YamlConfiguration v068(List<String> showIn) {
        YamlConfiguration c = LayoutFixtures.bundled();
        c.set("config_revision", 29);
        c.set("games.castle", null);
        c.set(CastleConfigMigration.KEY, showIn);
        c.setComments(CastleConfigMigration.KEY, CastleConfigMigration.SHIPPED);
        return LayoutFixtures.reread(c);
    }

    @Test
    void theShippedListGainsTheCastleOnceWithItsNewComment() {
        YamlConfiguration c = v068(List.of("clubhouse", "hub"));
        List<String> log = HomeCraftManagement.migrateConfig(c, "world");
        assertTrue(log.contains(CastleConfigMigration.ADDED), log.toString());
        assertTrue(log.contains("Config migration: config_revision 29 → 31."), log.toString());
        assertEquals(List.of("clubhouse", "hub", "castle"), c.getStringList(CastleConfigMigration.KEY));
        assertEquals(LayoutFixtures.bundled().getComments(CastleConfigMigration.KEY),
                c.getComments(CastleConfigMigration.KEY), "the comment names the castle now");
        assertEquals(DressSettings.DEFAULTS.showIn(), DressSettings.parse(c, null).showIn());
        List<String> again = new ArrayList<>();
        CastleConfigMigration.apply(c, again);
        assertEquals(List.of(), again, "a second run changes nothing");
        HomeCraftManagement.migrateConfig(c, "world");
        assertEquals(List.of("clubhouse", "hub", "castle"), c.getStringList(CastleConfigMigration.KEY));
    }

    @Test
    void theOwnersOwnListIsRespected() {
        for (List<String> theirs : List.of(List.<String>of(), List.of("hub"), List.of("castle", "clubhouse"))) {
            YamlConfiguration c = v068(theirs);
            assertFalse(HomeCraftManagement.migrateConfig(c, "world").contains(CastleConfigMigration.ADDED),
                    theirs.toString());
            assertEquals(theirs, c.getStringList(CastleConfigMigration.KEY));
        }
        YamlConfiguration mine = v068(List.of("Clubhouse"));
        mine.setComments(CastleConfigMigration.KEY, List.of("dresses in the club, please"));
        HomeCraftManagement.migrateConfig(mine, "world");
        assertEquals(List.of("Clubhouse", "castle"), mine.getStringList(CastleConfigMigration.KEY));
        assertEquals(List.of("dresses in the club, please"), mine.getComments(CastleConfigMigration.KEY));
    }

    @Test
    void aFreshFileNeedsNoStepAndAnOlderOneGetsTheCastle() {
        YamlConfiguration fresh = LayoutFixtures.bundled();
        assertEquals(31, fresh.getInt("config_revision"));
        assertEquals(List.of("clubhouse", "hub", "castle"), fresh.getStringList(CastleConfigMigration.KEY));
        YamlConfiguration old = v068(List.of("clubhouse", "hub"));
        assertFalse(old.contains("games.castle"));
        List<String> added = HomeCraftManagement.backfillConfig(old, LayoutFixtures.bundled());
        for (String k : com.dierks.homecraft.games.castle.CastleSettings.KEYS) {
            assertTrue(added.contains("games.castle." + k), k + " in " + added);
        }
        YamlConfiguration after = LayoutFixtures.reread(old);
        assertTrue(after.getBoolean("games.castle.enabled"), "switched on");
        assertTrue(String.join("\n", after.getComments("games.castle")).contains("Rosebell Castle"),
                after.getComments("games.castle").toString());
        YamlConfiguration v036 = LayoutFixtures.v036();
        HomeCraftManagement.migrateConfig(v036, "world");
        HomeCraftManagement.backfillConfig(v036, LayoutFixtures.bundled());
        assertEquals(List.of("clubhouse", "hub", "castle"), v036.getStringList(CastleConfigMigration.KEY),
                "a file from before the Wardrobe takes this version's list");
    }

    /** A file from 0.70.0 has the castle already: it gains what came after with its shipped values, and keeps its own. */
    @Test
    void aCastleOf070GainsTheEveningsKeys() {
        YamlConfiguration c = LayoutFixtures.bundled();
        for (String k : List.of("evening_sky", "clue_pictures", "tokens", "daily_cap")) {
            c.set("games.castle." + k, null);
        }
        c.set("games.castle.max_players", 3);
        c = LayoutFixtures.reread(c);
        HomeCraftManagement.migrateConfig(c, "world");
        List<String> added = HomeCraftManagement.backfillConfig(c, LayoutFixtures.bundled());
        assertEquals(List.of("games.castle.evening_sky", "games.castle.clue_pictures", "games.castle.tokens",
                "games.castle.daily_cap"), added);
        YamlConfiguration after = LayoutFixtures.reread(c);
        assertEquals(3, after.getInt("games.castle.max_players"), "his own stays");
        assertTrue(after.getBoolean("games.castle.evening_sky"));
        assertEquals(List.of(2, 6), List.of(after.getInt("games.castle.tokens"), after.getInt("games.castle.daily_cap")));
        assertFalse(after.getComments("games.castle.tokens").isEmpty(), "with its words");
    }
}
