package com.dierks.homecraft.config;

import com.dierks.homecraft.config.WandConfig.Wand;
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
 * The {@code wand:} section: the shipped file reads as the shipped settings with no WARN; every spell has its switch
 * and its cooldown; a bad value says so, names its path and falls back; the wand's worlds follow the economy's unless
 * named.
 */
class WandConfigTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y;
    }

    @Test
    void theShippedFileIsTheShippedSettings() {
        List<String> warns = new ArrayList<>();
        Wand wand = WandConfig.parse(LayoutFixtures.bundled(), warns::add);
        assertEquals(List.of(), warns, "the bundled config.yml reads clean");
        assertEquals(Wand.DEFAULTS, wand);
        assertTrue(wand.enabled());
        assertTrue(wand.sneakScroll());
        assertEquals(List.of(), wand.worlds());
        assertEquals(60, wand.sheepSeconds(), "a minute of rainbow");
        assertEquals(16, wand.danceSeconds(), "once through the dance");
        for (Spell s : Spell.values()) {
            assertTrue(LayoutFixtures.bundled().isBoolean("wand.spells." + s.id() + ".enabled"),
                    s.id() + " has its switch in config.yml");
            assertEquals(s.cooldown(), LayoutFixtures.bundled().getDouble("wand.spells." + s.id()
                    + ".cooldown_seconds"), s.id() + "'s cooldown in config.yml is the catalog's");
            assertTrue(wand.on(s));
            assertEquals(Math.round(s.cooldown() * 1000), wand.cooldownMs(s));
        }
        assertEquals(30_000, wand.cooldownMs(Spell.GROW));
        assertEquals(Spell.values().length,
                LayoutFixtures.bundled().getConfigurationSection("wand.spells").getKeys(false).size(),
                "and config.yml names no spell that isn't one");
    }

    @Test
    void noSectionIsTheDefaultsAndBeforeTheFileIsReadItIsOff() {
        List<String> warns = new ArrayList<>();
        assertEquals(Wand.DEFAULTS, WandConfig.parse(new YamlConfiguration(), warns::add));
        assertEquals(Wand.DEFAULTS, WandConfig.parse(null, null));
        assertEquals(List.of(), warns);
        assertFalse(Wand.OFF.enabled());
        assertFalse(Wand.OFF.on(Spell.SPARKLE), "nothing is on while the wand is off");
        assertFalse(Wand.DEFAULTS.on(null));
    }

    @Test
    void theOwnersValuesAreRead() throws Exception {
        List<String> warns = new ArrayList<>();
        Wand wand = WandConfig.parse(yaml("""
                wand:
                  enabled: true
                  worlds: [world, ' lilahs_world ']
                  sneak_scroll: false
                  bloom_seconds: 20
                  rainbow_sheep_seconds: 120
                  size_seconds: 45
                  float_seconds: 10
                  dance_seconds: 20
                  bubbles_wash: false
                  spells:
                    grow: {enabled: true, cooldown_seconds: 120}
                    giant: {enabled: false}
                    sparkle: {cooldown_seconds: 0.5}
                    bubbles: {cooldown_seconds: '2.5'}
                """), warns::add);
        assertEquals(List.of(), warns);
        assertEquals(List.of("world", "lilahs_world"), wand.worlds());
        assertFalse(wand.sneakScroll());
        assertEquals(20, wand.bloomSeconds());
        assertEquals(120, wand.sheepSeconds());
        assertEquals(45, wand.sizeSeconds());
        assertEquals(10, wand.floatSeconds());
        assertEquals(20, wand.danceSeconds());
        assertFalse(wand.bubblesWash());
        assertTrue(Wand.DEFAULTS.bubblesWash());
        assertEquals(120_000, wand.cooldownMs(Spell.GROW));
        assertFalse(wand.on(Spell.GIANT));
        assertEquals(5_000, wand.cooldownMs(Spell.GIANT), "its cooldown stays the shipped one");
        assertTrue(wand.on(Spell.TINY));
        assertEquals(500, wand.cooldownMs(Spell.SPARKLE));
        assertEquals(2_500, wand.cooldownMs(Spell.BUBBLES), "a number in quotes is still a number");
    }

    @Test
    void aBadValueSaysSoAndFallsBack() throws Exception {
        List<String> warns = new ArrayList<>();
        Wand wand = WandConfig.parse(yaml("""
                wand:
                  enabled: maybe
                  worlds: world
                  sneak_scroll: 'yes please'
                  bloom_seconds: 1
                  rainbow_sheep_seconds: 9000
                  size_seconds: lots
                  float_seconds: 99
                  dance_seconds: 600
                  spells:
                    grow: {cooldown_seconds: 0}
                    sparkle: {cooldown_seconds: 0.01}
                    snow: {cooldown_seconds: soon}
                    rainbow: {cooldown_seconds: 99999}
                    float: {enabled: perhaps}
                    abracadabra: {enabled: true}
                """), warns::add);
        assertTrue(wand.enabled(), "not true or false: the shipped value");
        assertEquals(List.of(), wand.worlds());
        assertTrue(wand.sneakScroll());
        assertEquals(3, wand.bloomSeconds(), "clamped");
        assertEquals(300, wand.sheepSeconds(), "clamped");
        assertEquals(30, wand.sizeSeconds(), "not a number: the shipped value");
        assertEquals(15, wand.floatSeconds());
        assertEquals(60, wand.danceSeconds());
        assertEquals(5_000, wand.cooldownMs(Spell.GROW), "Grow is never a farm: at least five seconds");
        assertEquals(500, wand.cooldownMs(Spell.SPARKLE), "never so short a held button floods");
        assertEquals(6_000, wand.cooldownMs(Spell.SNOW));
        assertEquals(3_600_000, wand.cooldownMs(Spell.RAINBOW));
        assertTrue(wand.on(Spell.FLOAT));
        String all = String.join("\n", warns);
        for (String path : List.of("wand.enabled", "wand.worlds", "wand.sneak_scroll", "wand.bloom_seconds",
                "wand.rainbow_sheep_seconds", "wand.size_seconds", "wand.float_seconds", "wand.dance_seconds",
                "wand.spells.grow.cooldown_seconds", "wand.spells.sparkle.cooldown_seconds",
                "wand.spells.snow.cooldown_seconds", "wand.spells.rainbow.cooldown_seconds",
                "wand.spells.float.enabled", "abracadabra")) {
            assertTrue(all.contains(path), "a WARN names " + path + ": " + all);
        }
        assertEquals(14, warns.size(), all);
        assertTrue(all.contains("sparkle, bubbles"), "the unknown spell's WARN lists the real ones: " + all);
    }

    @Test
    void theWandsWorlds() {
        Wand shipped = Wand.DEFAULTS;
        List<String> economy = List.of("world", "world_nether");
        assertTrue(shipped.inWorld("world", economy), "with none named: the economy's worlds");
        assertTrue(shipped.inWorld("WORLD_NETHER", economy));
        assertFalse(shipped.inWorld("games", economy));
        assertFalse(shipped.inWorld(null, economy));
        assertTrue(shipped.inWorld("anywhere", List.of()), "nothing named anywhere: every world");
        assertTrue(shipped.inWorld("anywhere", null));
        Wand named = new Wand(true, List.of("lilahs_world"), 12, 60, 30, 6, 16, true, true, null);
        assertTrue(named.inWorld("Lilahs_World", economy));
        assertFalse(named.inWorld("world", economy), "named: only those");
        for (Spell s : Spell.values()) {
            assertTrue(named.on(s), "no spell settings given: every spell as shipped");
            assertEquals(Math.round(s.cooldown() * 1000), named.cooldownMs(s));
        }
    }
}
