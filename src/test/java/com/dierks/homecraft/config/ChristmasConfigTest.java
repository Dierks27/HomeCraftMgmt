package com.dierks.homecraft.config;

import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code arcade.events.christmas} (0.62.0): the bundled file (or a file without the section) is exactly the shipped
 * settings with no WARN; a day or a time that can't be read keeps the shipped one with one WARN naming the key; each
 * number is squeezed into its range with one WARN; Santa's times the wrong way round fall back to the shipped ones.
 */
class ChristmasConfigTest {

    private static YamlConfiguration bundled() throws Exception {
        try (InputStream in = ChristmasConfigTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml is on the test classpath");
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                YamlConfiguration c = new YamlConfiguration();
                c.load(r);
                return c;
            }
        }
    }

    private static YamlConfiguration yaml(String section) throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("arcade:\n  events:\n    christmas:\n" + section.indent(6));
        return c;
    }

    @Test
    void theBundledFileIsTheShippedSettings() throws Exception {
        List<String> warnings = new ArrayList<>();
        assertEquals(Christmas.DEFAULTS, ChristmasConfig.parse(bundled(), warnings::add));
        assertEquals(List.of(), warnings, "the bundled file parses without a WARN");
        assertTrue(bundled().isConfigurationSection(ChristmasConfig.PATH), "the section ships, so the backfill adds it");
    }

    @Test
    void theShippedSettings() {
        Christmas d = Christmas.DEFAULTS;
        assertTrue(d.enabled());
        assertEquals(MonthDay.of(12, 1), d.decorFrom(), "decorated from 1 December ...");
        assertEquals(MonthDay.of(1, 6), d.decorTo(), "... over New Year to Twelfth Night");
        assertEquals(MonthDay.of(12, 25), d.presentsFrom(), "presents on Christmas morning ...");
        assertEquals(MonthDay.of(1, 1), d.presentsTo(), "... staying until New Year's Day for late visitors");
        assertEquals(100, d.presentTokens());
        assertEquals(MonthDay.of(12, 24), d.santaDay(), "Santa on Christmas Eve");
        assertEquals(LocalTime.of(9, 0), d.santaFrom());
        assertEquals(LocalTime.of(21, 0), d.santaTo());
        assertEquals(10, d.keepsakeTokens());
        assertEquals(3, d.canesPerDay(), "a few candy canes a day");
        assertEquals(30, d.caneSpeedSeconds(), "Speed I for about 30 seconds");
        assertEquals(30, d.recentDays(), "players seen in the last 30 days");
        assertEquals(16, d.maxPlayers());
        assertEquals(7, d.announceFromHour());
        assertFalse(Christmas.OFF.enabled(), "off until config.yml is read");
        assertEquals(Christmas.DEFAULTS, Christmas.OFF.withEnabled(true));
    }

    @Test
    void noSectionIsTheShippedSettingsWithoutAWarn() {
        List<String> warnings = new ArrayList<>();
        assertEquals(Christmas.DEFAULTS, ChristmasConfig.parse(new YamlConfiguration(), warnings::add));
        assertEquals(Christmas.DEFAULTS, ChristmasConfig.parse(null, warnings::add));
        assertEquals(List.of(), warnings);
    }

    @Test
    void theOwnersOwnDaysAndTimes() throws Exception {
        List<String> warnings = new ArrayList<>();
        Christmas c = ChristmasConfig.parse(yaml("""
                enabled: false
                decorations_from: "11-28"
                decorations_to: "01-02"
                presents_from: "12-24"
                presents_to: "12-31"
                santa_day: "12-23"
                santa_from: "8:30"
                santa_to: "20:15"
                canes_per_day: 5
                cane_speed_seconds: 45
                """), warnings::add);
        assertEquals(List.of(), warnings);
        assertFalse(c.enabled());
        assertEquals(MonthDay.of(11, 28), c.decorFrom());
        assertEquals(MonthDay.of(1, 2), c.decorTo());
        assertEquals(MonthDay.of(12, 24), c.presentsFrom());
        assertEquals(MonthDay.of(12, 31), c.presentsTo());
        assertEquals(MonthDay.of(12, 23), c.santaDay());
        assertEquals(LocalTime.of(8, 30), c.santaFrom());
        assertEquals(LocalTime.of(20, 15), c.santaTo());
        assertEquals(5, c.canesPerDay());
        assertEquals(45, c.caneSpeedSeconds());
    }

    @Test
    void aDayOrTimeThatCantBeReadKeepsTheShippedOneWithAWarn() throws Exception {
        List<String> warnings = new ArrayList<>();
        Christmas c = ChristmasConfig.parse(yaml("""
                decorations_from: "December 1"
                presents_from: "02-30"
                santa_from: "nine"
                """), warnings::add);
        assertEquals(Christmas.DEFAULTS.decorFrom(), c.decorFrom());
        assertEquals(Christmas.DEFAULTS.presentsFrom(), c.presentsFrom());
        assertEquals(Christmas.DEFAULTS.santaFrom(), c.santaFrom());
        assertEquals(3, warnings.size(), String.valueOf(warnings));
        assertTrue(warnings.get(0).contains("decorations_from"));
        assertTrue(warnings.get(1).contains("presents_from"));
        assertTrue(warnings.get(2).contains("santa_from"));
    }

    @Test
    void santasTimesTheWrongWayRoundAreTheShippedOnes() throws Exception {
        List<String> warnings = new ArrayList<>();
        Christmas c = ChristmasConfig.parse(yaml("""
                santa_from: "21:00"
                santa_to: "09:00"
                """), warnings::add);
        assertEquals(LocalTime.of(9, 0), c.santaFrom());
        assertEquals(LocalTime.of(21, 0), c.santaTo());
        assertEquals(1, warnings.size());
    }

    @Test
    void numbersAreSqueezedIntoTheirRanges() throws Exception {
        List<String> warnings = new ArrayList<>();
        Christmas c = ChristmasConfig.parse(yaml("""
                present_tokens: 9999
                keepsake_tokens: -5
                canes_per_day: 50
                cane_speed_seconds: 0
                recent_days: 1000
                max_players: 40
                announce_from_hour: 25
                """), warnings::add);
        assertEquals(500, c.presentTokens());
        assertEquals(0, c.keepsakeTokens());
        assertEquals(20, c.canesPerDay());
        assertEquals(1, c.caneSpeedSeconds());
        assertEquals(365, c.recentDays());
        assertEquals(16, c.maxPlayers(), "the tree has room for 16 presents");
        assertEquals(23, c.announceFromHour());
        assertEquals(7, warnings.size(), String.valueOf(warnings));
    }

    @Test
    void daysAndTimesRead() {
        assertEquals(MonthDay.of(2, 29), ChristmasConfig.parseDay("02-29"));
        assertNull(ChristmasConfig.parseDay("2-29"));
        assertNull(ChristmasConfig.parseDay("13-01"));
        assertEquals("01-06", ChristmasConfig.dayText(MonthDay.of(1, 6)));
        assertEquals(LocalTime.of(9, 5), ChristmasConfig.parseTime("09:05"));
        assertEquals(LocalTime.of(9, 5), ChristmasConfig.parseTime("9:05"));
        assertNull(ChristmasConfig.parseTime("24:00"));
        assertNull(ChristmasConfig.parseTime("9"));
    }
}
