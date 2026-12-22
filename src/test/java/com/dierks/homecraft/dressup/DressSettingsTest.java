package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code dressup:} as it is read: the bundled config.yml is exactly the shipped settings with
 * no WARN, a file without the section reads the same, and a bad value gives one WARN naming its key and the shipped
 * (or nearest allowed) value.
 */
class DressSettingsTest {

    @Test
    void theBundledFileIsTheShippedSettings() {
        List<String> warns = new ArrayList<>();
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(bundled, warns::add));
        assertEquals(List.of(), warns);
        // and every sold piece and every countable goal is written out in it, for the owner to change
        for (Piece p : DressCatalog.ALL) {
            assertEquals(p.sold(), bundled.contains("dressup.prices." + p.id()), p.id());
            if (p.sold()) {
                assertEquals(p.price(), bundled.getInt("dressup.prices." + p.id()));
            }
        }
        for (Goal g : Goal.values()) {
            assertEquals(g != Goal.MIRROR, bundled.contains("dressup.goals." + g.id()), g.id());
        }
    }

    @Test
    void aFileWithoutTheSectionsReadsAsShipped() {
        List<String> warns = new ArrayList<>();
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(new YamlConfiguration(), warns::add));
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(null, null));
        assertEquals(List.of(), warns);
        assertTrue(DressSettings.DEFAULTS.enabled());
        assertEquals(Set.of("clubhouse", "hub"), DressSettings.DEFAULTS.showIn());
        assertFalse(DressSettings.OFF.enabled(), "before config.yml is read nobody is dressed");
    }

    @Test
    void theOwnersValuesAreRead() {
        YamlConfiguration c = new YamlConfiguration();
        c.set("dressup.enabled", false);
        c.set("dressup.mirror", false);
        c.set("dressup.worlds", List.of("World", " lobby "));
        c.set("dressup.show_in", List.of("clubhouse"));
        c.set("dressup.prices.dress_blue", 5);
        c.set("dressup.prices.wings_fairy", 0);
        c.set("dressup.goals.flowers", 3);
        List<String> warns = new ArrayList<>();
        DressSettings s = DressSettings.parse(c, warns::add);
        assertEquals(List.of(), warns);
        assertFalse(s.enabled());
        assertFalse(s.mirror());
        assertEquals(Set.of("world", "lobby"), s.worlds());
        assertEquals(Set.of("clubhouse"), s.showIn());
        assertEquals(5, s.price(DressCatalog.get("dress_blue")));
        assertEquals(0, s.price(DressCatalog.get("wings_fairy")), "0: not for sale");
        assertEquals(40, s.price(DressCatalog.get("dress_purple")), "a piece not named keeps its shipped price");
        assertEquals(0, s.price(DressCatalog.get("crown_gold")), "a starter has no price");
        assertEquals(0, s.price(DressCatalog.get("crown_flower")), "a goal's piece is not sold");
        assertEquals(3, s.target(Goal.FLOWERS));
        assertEquals(Goal.ANIMALS.target(), s.target(Goal.ANIMALS));
        assertEquals(1, s.target(Goal.MIRROR));
    }

    @Test
    void aBadValueWarnsOnceAndKeepsGoing() {
        YamlConfiguration c = new YamlConfiguration();
        c.set("dressup.enabled", "maybe");
        c.set("dressup.worlds", "world");
        c.set("dressup.prices.dress_blue", -4);
        c.set("dressup.prices.dress_sparkle", 10);
        c.set("dressup.prices.crown_gold", 10);
        c.set("dressup.prices.dress_yellow", "lots");
        c.set("dressup.goals.flowers", 0);
        c.set("dressup.goals.mirror", 5);
        c.set("dressup.goals.dragons", 5);
        List<String> warns = new ArrayList<>();
        DressSettings s = DressSettings.parse(c, warns::add);
        assertEquals(9, warns.size(), warns.toString());
        assertTrue(s.enabled(), "not true or false: the shipped value");
        assertEquals(Set.of(), s.worlds());
        assertEquals(0, s.price(DressCatalog.get("dress_blue")), "below 0: 0");
        assertEquals(40, s.price(DressCatalog.get("dress_yellow")));
        assertEquals(1, s.target(Goal.FLOWERS), "a goal takes at least one");
        for (String key : List.of("dressup.enabled", "dressup.worlds", "dressup.prices.dress_blue", "dress_sparkle",
                "crown_gold", "dressup.prices.dress_yellow", "dressup.goals.flowers", "mirror", "dragons")) {
            assertTrue(warns.stream().anyMatch(w -> w.contains(key)), key + " in " + warns);
        }
    }
}
