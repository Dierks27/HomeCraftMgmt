package com.dierks.homecraft;

import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Config revision 31, three Droppers and no easy one, on 0.70.0's own config.yml (a verbatim copy): untouched it ends
 * exactly as a fresh install's Fresh Courses, comments included, with two INFO lines; an owner's own mix, spot, switch and
 * rewards stay; and a second start runs nothing.
 */
class DroppersMigrationTest {

    /** What revision 31 says about a file nobody edited: the areas, then the mix. */
    static final List<String> MOVED = List.of(
            "Config migration: the bigger Dropper areas get their new spots (Dropper [7488, 160, 7360] -> [8768, 128, 5696];"
                    + " Classic Dropper [7488, 160, 7952] -> [8768, 128, 6944]). After the restart the old areas are emptied"
                    + " by themselves (pools first, only Fresh Courses' own blocks); /hcm games check shows it.",
            "Config migration: the Dropper's shipped mix EEMHX becomes MPHTSGPX: 8 levels in wider shafts, with new kinds"
                    + " of drop. The Deep Dropper and the Endless Dropper are new, and the Easy Dropper is retired;"
                    + " everything earned on it stays.");

    private static final String SLOTS = "games.fresh.slots.";

    private static List<String> migrate(YamlConfiguration c) {
        List<String> log = HomeCraftManagement.migrateConfig(c, "world");
        HomeCraftManagement.backfillConfig(c, LayoutFixtures.bundled());
        return log;
    }

    private static DailySettings fresh(YamlConfiguration c, List<String> warns) {
        return LayoutFixtures.parse(c, warns).settings(DailyCourses.SPEC);
    }

    @Test
    void anUntouched070FileEndsExactlyAsAFreshInstalls() {
        YamlConfiguration c = LayoutFixtures.v0700();
        List<String> log = new ArrayList<>(MOVED);
        log.add("Config migration: config_revision 30 → 31.");
        log.add("Config migration: Hide and Seek gives no hints any more, so hint_after_seconds, hint_every_seconds, warmer_colder"
                + " went from games.hide_seek."); // 0.75.0
        assertEquals(log, migrate(c));
        assertFalse(c.saveToString().contains("warmer_colder"), "nor is any of the hints' settings left to be told as a typo");
        YamlConfiguration after = LayoutFixtures.reread(c);
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(bundled.getConfigurationSection("games.fresh").getValues(true).keySet(),
                after.getConfigurationSection("games.fresh").getValues(true).keySet(), "the same keys: the new courses are"
                        + " in, the easy one is out");
        List<String> warns = new ArrayList<>();
        assertEquals(fresh(bundled, warns), fresh(after, warns), "read the same");
        assertEquals(List.of(), warns);
        for (String key : List.of("games.fresh.slots", "games.fresh.rewards", "games.fresh.keep.area")) {
            assertEquals(bundled.getComments(key), after.getComments(key), key + "'s comment is this version's");
        }
        assertFalse(after.saveToString().contains("fresh_dropper_easy"), "nothing of it is left");
        String once = c.saveToString();
        assertEquals(List.of(), migrate(c), "a second start runs nothing");
        assertEquals(once, c.saveToString());
    }

    @Test
    void theOwnersOwnMixSpotSwitchAndRewardsStay() {
        YamlConfiguration c = LayoutFixtures.v0700();
        c.set(SLOTS + "fresh_dropper.mix", "HHHHH");
        c.set(SLOTS + "fresh_dropper.origin", List.of(12288, 160, 7360));
        c.set(SLOTS + "fresh_dropper.enabled", false);
        c.set("games.fresh.rewards.clear_weekly.fresh_dropper", 12);
        List<String> log = migrate(c);
        assertEquals("HHHHH", c.getString(SLOTS + "fresh_dropper.mix"));
        assertEquals(List.of(12288, 160, 7360), c.getIntegerList(SLOTS + "fresh_dropper.origin"));
        assertFalse(c.getBoolean(SLOTS + "fresh_dropper.enabled"));
        assertEquals(12, c.getInt("games.fresh.rewards.clear_weekly.fresh_dropper"));
        List<String> warned = log.stream().filter(l -> l.startsWith(HomeCraftManagement.WARN)).toList();
        assertEquals(2, warned.size(), "a WARN each for the spot and the mix: " + log);
        assertTrue(warned.get(0).contains("96 x 176 x 48"), "the new size: " + warned);
        assertTrue(warned.get(1).contains("/hcm games gen mix fresh_dropper MPHTSGPX"), "and the command: " + warned);
        assertEquals(List.of(8768, 128, 6944), c.getIntegerList("games.fresh.classics.slots.fresh_classic_dropper.origin"),
                "the Classic's untouched spot moves all the same");
        assertTrue(c.getBoolean(SLOTS + "fresh_dropper_deep.enabled"), "the new ones come switched on");
        assertTrue(c.getBoolean(SLOTS + "fresh_dropper_endless.enabled"));
    }

    @Test
    void theSpots035KeptMoveTooWithTheirOldGap() {
        YamlConfiguration c = LayoutFixtures.v0700();
        c.set(SLOTS + "fresh_dropper.origin", List.of(5376, 160, 4160));
        c.set(SLOTS + "fresh_dropper.half_gap", 32);
        c.set("games.fresh.classics.slots.fresh_classic_dropper.origin", List.of(5376, 160, 4224));
        c.set("games.fresh.classics.slots.fresh_classic_dropper.half_gap", 32);
        migrate(c);
        List<String> warns = new ArrayList<>();
        assertEquals(fresh(LayoutFixtures.bundled(), warns), fresh(c, warns), "at the shipped spots, 576 apart");
        assertNull(c.get(SLOTS + "fresh_dropper.half_gap"));
    }

    @Test
    void aBareSwitchForTheEasyOneOrTheDropperIsNoTrap() {
        YamlConfiguration c = LayoutFixtures.v0700();
        c.set(SLOTS + "fresh_dropper_easy", false);
        c.set(SLOTS + "fresh_dropper", false);
        migrate(c);
        assertNull(c.get(SLOTS + "fresh_dropper_easy"));
        assertFalse(c.getBoolean(SLOTS + "fresh_dropper.enabled"), "off stays off");
        assertEquals("MPHTSGPX", c.getString(SLOTS + "fresh_dropper.mix"));
    }
}
