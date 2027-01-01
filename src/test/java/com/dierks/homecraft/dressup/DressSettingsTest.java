package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.unicorn.UnicornSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code dressup:} and {@code unicorn:} as they are read: the bundled config.yml is exactly the shipped settings with
 * no WARN, a file without the sections reads the same, and a bad value gives one WARN naming its key and the shipped
 * (or nearest allowed) value.
 */
class DressSettingsTest {

    @Test
    void theBundledFileIsTheShippedSettings() {
        List<String> warns = new ArrayList<>();
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(bundled, warns::add));
        assertEquals(UnicornSettings.DEFAULTS, UnicornSettings.parse(bundled, warns::add));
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
        assertEquals(UnicornSettings.DEFAULTS, UnicornSettings.parse(new YamlConfiguration(), warns::add));
        assertEquals(DressSettings.DEFAULTS, DressSettings.parse(null, null));
        assertEquals(UnicornSettings.DEFAULTS, UnicornSettings.parse(null, null));
        assertEquals(List.of(), warns);
        assertTrue(DressSettings.DEFAULTS.enabled());
        assertEquals(Set.of("clubhouse", "hub", com.dierks.homecraft.games.castle.Castle.SPEC.id()),
                DressSettings.DEFAULTS.showIn(), "the lobbies, and Rosebell Castle");
        assertFalse(DressSettings.OFF.enabled(), "before config.yml is read nobody is dressed");
        assertFalse(UnicornSettings.OFF.enabled());
    }

    @Test
    void theOwnersValuesAreRead() {
        YamlConfiguration c = new YamlConfiguration();
        c.set("dressup.enabled", false);
        c.set("dressup.mirror", false);
        c.set("dressup.house_mirror", false);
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
        assertFalse(s.houseMirror());
        assertFalse(s.makesMirrors());
        assertTrue(DressSettings.DEFAULTS.makesMirrors(), "as shipped a mirror can be made for a house");
        assertFalse(DressSettings.OFF.makesMirrors());
        c.set("dressup.house_mirror", true);
        assertFalse(DressSettings.parse(c, warns::add).makesMirrors(), "with dress-up off there is nothing to open");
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
        c.set("dressup.prices.suit_prince", 15);
        c.set("dressup.prices.suit_tuxedo", 0);
        c.set("dressup.goals.teas", 2);
        DressSettings t = DressSettings.parse(c, warns::add);
        assertEquals(15, t.price(DressCatalog.get("suit_prince")));
        assertEquals(2, t.target(Goal.TEAS));
        assertEquals(3, t.target(Goal.DANCES));
        assertEquals(10, t.target(Goal.FISH));
        assertEquals(1, warns.size(), "everybody has the tuxedo: " + warns);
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

    @Test
    void theUnicornsValuesAreReadAndKeptInRange() {
        YamlConfiguration c = new YamlConfiguration();
        c.set("unicorn.enabled", false);
        c.set("unicorn.price", 0);
        c.set("unicorn.worlds", List.of("World"));
        c.set("unicorn.speed", 0.25);
        c.set("unicorn.jump", 0.5);
        c.set("unicorn.horn", false);
        c.set("unicorn.horn_forward", 1.3);
        c.set("unicorn.horn_up", 0.5);
        c.set("unicorn.trail", false);
        c.set("unicorn.flowers", false);
        c.set("unicorn.follow", false);
        c.set("unicorn.come_distance", 40);
        c.set("unicorn.glide", false);
        c.set("unicorn.glide_down", 4);
        c.set("unicorn.glide_forward", 6.5);
        c.set("unicorn.climb", 1.5);
        c.set("unicorn.wings", false);
        c.set("unicorn.rainbow_dye", false);
        c.set("unicorn.soft_landing", true);
        c.set("unicorn.goodbye", false);
        c.set("unicorn.needs", false);
        List<String> warns = new ArrayList<>();
        UnicornSettings s = UnicornSettings.parse(c, warns::add);
        assertEquals(List.of(), warns);
        assertEquals(new UnicornSettings(false, 0, Set.of("world"), 0.25, 0.5, false, 1.3, 0.5, false, false, false,
                40, false, 4.0, 6.5, 1.5, false, false, true, false, false), s);

        YamlConfiguration bad = new YamlConfiguration();
        bad.set("unicorn.speed", 3.0); // a rocket
        bad.set("unicorn.jump", "high");
        bad.set("unicorn.price", -1);
        bad.set("unicorn.come_distance", 1);
        bad.set("unicorn.trail", "sometimes");
        bad.set("unicorn.glide_down", 0); // it would hang in the air, and be thrown out for flying
        UnicornSettings t = UnicornSettings.parse(bad, warns::add);
        assertEquals(6, warns.size(), warns.toString());
        assertEquals(3.2, t.glideDown());
        assertEquals(0.4, t.speed(), "never faster than the fastest vanilla horse or so");
        assertEquals(UnicornSettings.DEFAULTS.jump(), t.jump());
        assertEquals(0, t.price());
        assertEquals(6, t.comeDistance());
        assertTrue(t.trail());
        // the shipped pace is gentle: a little faster than a walk on foot, well under a fast horse; a low jump
        assertTrue(UnicornSettings.DEFAULTS.speed() <= 0.225 && UnicornSettings.DEFAULTS.speed() >= 0.15);
        assertTrue(UnicornSettings.DEFAULTS.jump() <= 0.7);
        assertTrue(UnicornSettings.DEFAULTS.price() > 0);
        // as shipped it floats down on its wings, also for an owner whose file still says soft_landing: false
        assertTrue(UnicornSettings.DEFAULTS.glide());
        assertTrue(UnicornSettings.DEFAULTS.wings());
        assertFalse(UnicornSettings.DEFAULTS.softLanding());
        assertTrue(t.glide(), "a file without the key is the shipped value");
        assertFalse(UnicornSettings.OFF.glide());
    }
}
