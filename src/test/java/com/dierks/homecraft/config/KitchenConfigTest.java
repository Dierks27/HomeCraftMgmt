package com.dierks.homecraft.config;

import com.dierks.homecraft.config.KitchenConfig.Kitchen;
import com.dierks.homecraft.food.FoodCatalog;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code kitchen:} (0.63): the bundled file (or a file without the section) is exactly the shipped settings with no
 * WARN; a treat length out of range is squeezed in with one WARN; a misspelt food in {@code disabled} gets a WARN.
 */
class KitchenConfigTest {

    static YamlConfiguration bundled() throws Exception {
        try (InputStream in = KitchenConfigTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml is on the test classpath");
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                YamlConfiguration c = new YamlConfiguration();
                c.load(r);
                return c;
            }
        }
    }

    private static Kitchen parse(String yaml, List<String> warnings) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString(yaml);
        return KitchenConfig.parse(c, id -> FoodCatalog.get(id) != null, warnings::add);
    }

    @Test
    void theBundledFileIsTheShippedSettings() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertEquals(Kitchen.DEFAULTS, KitchenConfig.parse(bundled(), id -> FoodCatalog.get(id) != null,
                warnings::add));
        assertEquals(List.of(), warnings, "the bundled file parses without a WARN");
        assertTrue(bundled().isConfigurationSection(KitchenConfig.PATH), "the section ships, so the backfill adds it");
        Kitchen d = Kitchen.DEFAULTS;
        assertTrue(d.enabled());
        assertTrue(d.effects());
        assertEquals(0, d.effectSeconds(), "each food's own length");
        assertEquals(Set.of(), d.disabled());
        assertFalse(Kitchen.OFF.enabled(), "off until config.yml is read");
        assertTrue(d.bookPictures(), "0.64.0: the recipe book and JEI show the foods' pictures");
        assertTrue(bundled().isBoolean("kitchen.book_pictures"), "the key ships, so the backfill adds it");
        assertTrue(String.join(" ", bundled().getComments("kitchen.book_pictures")).contains("missing-model"),
                "and its comment says what a player without the pack sees");
    }

    @Test
    void bookPictures() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertFalse(parse("kitchen:\n  book_pictures: false\n", warnings).bookPictures());
        assertTrue(parse("kitchen:\n  book_pictures: true\n", warnings).bookPictures());
        assertTrue(parse("kitchen:\n  enabled: true\n", warnings).bookPictures(), "a missing key is the shipped value");
        assertFalse(parse("kitchen:\n  book_pictures: 'false'\n", warnings).bookPictures(), "the word, quoted");
        assertEquals(List.of(), warnings);
        assertTrue(parse("kitchen:\n  book_pictures: maybe\n", warnings).bookPictures(), "nonsense is the shipped value");
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("kitchen.book_pictures"), warnings.get(0));
        assertTrue(new Kitchen(true, true, 0, Set.of()).bookPictures(), "the four-setting form keeps it on");
        assertFalse(new Kitchen(true, true, 0, Set.of(), false).bookPictures());
    }

    @Test
    void aFileWithoutTheSectionIsTheShippedSettings() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertEquals(Kitchen.DEFAULTS, parse("other: 1\n", warnings));
        assertEquals(List.of(), warnings);
        assertEquals(Kitchen.DEFAULTS, KitchenConfig.parse(null, null, null));
    }

    @Test
    void theOwnersSettings() throws Exception {
        List<String> warnings = new ArrayList<>();
        Kitchen k = parse("kitchen:\n  enabled: true\n  effects: false\n  effect_seconds: 20\n"
                + "  disabled: [Taco, sushi_roll]\n", warnings);
        assertEquals(List.of(), warnings);
        assertFalse(k.effects());
        assertEquals(20, k.effectSeconds());
        assertEquals(Set.of("taco", "sushi_roll"), k.disabled(), "ids, lowercased");
        assertFalse(k.on("taco"));
        assertTrue(k.on("pizza"));
        assertFalse(new Kitchen(false, true, 0, Set.of()).on("pizza"), "everything off with the Kitchen");
    }

    @Test
    void mistakesGetOneWarnEach() throws Exception {
        List<String> warnings = new ArrayList<>();
        Kitchen k = parse("kitchen:\n  effect_seconds: 300\n  disabled: [tacoo]\n", warnings);
        assertEquals(60, k.effectSeconds(), "squeezed into 5-60");
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("kitchen.effect_seconds"), warnings.get(0));
        assertTrue(warnings.get(1).contains("tacoo"), warnings.get(1));
        warnings.clear();
        assertEquals(5, parse("kitchen:\n  effect_seconds: 2\n", warnings).effectSeconds());
        assertEquals(0, parse("kitchen:\n  effect_seconds: -4\n", warnings).effectSeconds(), "negative is each food's own");
        assertEquals(0, parse("kitchen:\n  effect_seconds: lots\n", warnings).effectSeconds());
        assertEquals(3, warnings.size(), warnings.toString());
        warnings.clear();
        assertEquals(Set.of(), parse("kitchen:\n  disabled: taco\n", warnings).disabled(), "a list, not a word");
        assertEquals(1, warnings.size(), warnings.toString());
    }
}
