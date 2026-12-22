package com.dierks.homecraft.config;

import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The little Christmas events' settings (0.66.0), under {@code arcade.events.christmas}: the bundled file (or a file
 * without the keys) is the shipped settings with no WARN; each piece has its own switch; a day that can't be read keeps
 * the shipped one with one WARN naming the key, a number is squeezed into its range. The backfill is
 * {@code ChristmasFunBackfillTest}'s.
 */
public class ChristmasFunConfigTest {

    public static final List<String> KEYS = List.of("elf.enabled", "elf.from", "elf.to", "elf.tokens",
            "reindeer.enabled", "reindeer.from", "reindeer.to", "reindeer.tokens", "cookies.enabled",
            "cookies.plate_from", "cookies.thanks_from", "cookies.thanks_to", "cookies.tokens", "cookies.canes",
            "arrival_hint");

    private static YamlConfiguration yaml(String section) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("arcade:\n  events:\n    christmas:\n" + section.indent(6));
        return c;
    }

    @Test
    void theBundledFileIsTheShippedSettings() {
        List<String> warnings = new ArrayList<>();
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(Fun.DEFAULTS, ChristmasConfig.parseFun(bundled, warnings::add));
        assertEquals(Christmas.DEFAULTS, ChristmasConfig.parse(bundled, warnings::add), "and Christmas's own as before");
        assertEquals(List.of(), warnings);
        for (String key : KEYS) {
            assertTrue(bundled.contains(ChristmasConfig.PATH + "." + key), "ships, so the backfill adds it: " + key);
        }
    }

    @Test
    void theShippedSettings() {
        Fun d = Fun.DEFAULTS;
        assertTrue(d.elf() && d.reindeer() && d.cookies() && d.hint(), "all on");
        assertEquals(MonthDay.of(12, 1), d.elfFrom());
        assertEquals(MonthDay.of(1, 1), d.elfTo(), "the Elf to New Year's Day");
        assertEquals(3, d.elfTokens(), "a few tokens a day");
        assertEquals(MonthDay.of(12, 1), d.reindeerFrom());
        assertEquals(MonthDay.of(1, 1), d.reindeerTo());
        assertEquals(40, d.reindeerTokens());
        assertEquals(MonthDay.of(12, 23), d.plateFrom(), "the plate from the 23rd");
        assertEquals(MonthDay.of(12, 25), d.thanksFrom(), "crumbs on Christmas morning");
        assertEquals(MonthDay.of(1, 1), d.thanksTo());
        assertEquals(15, d.cookieTokens());
        assertEquals(2, d.cookieCanes());
        assertFalse(Fun.OFF.elf() || Fun.OFF.reindeer() || Fun.OFF.cookies() || Fun.OFF.hint(), "off until loaded");
    }

    @Test
    void noKeysIsTheShippedSettingsWithoutAWarn() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertEquals(Fun.DEFAULTS, ChristmasConfig.parseFun(new YamlConfiguration(), warnings::add));
        assertEquals(Fun.DEFAULTS, ChristmasConfig.parseFun(null, warnings::add));
        assertEquals(Fun.DEFAULTS, ChristmasConfig.parseFun(yaml("enabled: true\n"), warnings::add),
                "0.62.0's section, before the little events");
        assertEquals(List.of(), warnings);
    }

    @Test
    void eachPieceSwitchesOffByItself() throws Exception {
        List<String> warnings = new ArrayList<>();
        Fun f = ChristmasConfig.parseFun(yaml("""
                elf:
                  enabled: false
                reindeer:
                  from: "12-10"
                  tokens: 25
                cookies:
                  enabled: false
                  canes: 4
                arrival_hint: false
                """), warnings::add);
        assertEquals(List.of(), warnings);
        assertFalse(f.elf());
        assertTrue(f.reindeer());
        assertEquals(MonthDay.of(12, 10), f.reindeerFrom());
        assertEquals(25, f.reindeerTokens());
        assertFalse(f.cookies());
        assertEquals(4, f.cookieCanes());
        assertFalse(f.hint());
        assertEquals(Fun.DEFAULTS.elfTokens(), f.elfTokens(), "the rest as shipped");
    }

    @Test
    void aBadDayOrNumberKeepsItsRangeWithOneWarnEach() throws Exception {
        List<String> warnings = new ArrayList<>();
        Fun f = ChristmasConfig.parseFun(yaml("""
                elf:
                  from: "December"
                  tokens: 999
                reindeer:
                  tokens: -4
                cookies:
                  thanks_from: "13-40"
                  canes: 50
                """), warnings::add);
        assertEquals(Fun.DEFAULTS.elfFrom(), f.elfFrom());
        assertEquals(ChristmasConfig.MAX_ELF_TOKENS, f.elfTokens());
        assertEquals(0, f.reindeerTokens());
        assertEquals(Fun.DEFAULTS.thanksFrom(), f.thanksFrom());
        assertEquals(ChristmasConfig.MAX_COOKIE_CANES, f.cookieCanes());
        assertEquals(5, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("arcade.events.christmas.elf.from"), warnings.get(0));
    }
}
