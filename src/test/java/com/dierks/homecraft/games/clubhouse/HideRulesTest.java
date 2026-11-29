package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.config.GamesConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.61.0, Hide and Seek's small rules: finding, the giggles, warmer and colder, the count, and its settings. */
class HideRulesTest {

    @Test
    void nearIsAlongTheFloorAndForgivingForALittleOne() {
        assertTrue(HideRules.near(0, 64, 0, 2.0, 64, 1.0, 2.5, HideRules.UP), "2.2 away along the floor: found");
        assertFalse(HideRules.near(0, 64, 0, 2.0, 64, 1.6, 2.5, HideRules.UP), "2.6 away: not yet");
        assertTrue(HideRules.near(0, 64, 0, 1, 66, 0, 2.5, HideRules.UP), "bouncing on the trampoline is still near");
        assertFalse(HideRules.near(0, 64, 0, 1, 68.5, 0, 2.5, HideRules.UP), "up on the doll's upper floor isn't");
        assertTrue(HideRules.near(0, 64, 0, 1, 68.5, 0, 2.5, HideRules.NPC_UP),
                "an NPC looker on the porch sees up there (with a ray between them)");
    }

    @Test
    void theGigglesStartLateAndComeFasterNearTheEnd() {
        long after = 45_000;
        long every = 15_000;
        long total = 180_000;
        assertFalse(HideRules.hintNow(44_999, -1, after, every, total), "not before 45 seconds");
        assertTrue(HideRules.hintNow(45_000, -1, after, every, total));
        assertFalse(HideRules.hintNow(59_999, 45_000, after, every, total));
        assertTrue(HideRules.hintNow(60_000, 45_000, after, every, total), "then every 15");
        assertTrue(HideRules.hintNow(127_500, 120_000, after, every, total), "the last third: every 7.5");
        assertFalse(HideRules.hintNow(127_499, 120_000, after, every, total));
        assertTrue(HideRules.hintNow(0, -1, 0, every, total), "hint_after 0: from the start");
    }

    @Test
    void warmerIsHigherAndColderLower() {
        assertEquals(HideRules.PITCH_HIGH, HideRules.pitch(1.0));
        assertEquals(HideRules.PITCH_HIGH, HideRules.pitch(Double.NaN), "nothing measured: no fuss");
        assertEquals(HideRules.PITCH_LOW, HideRules.pitch(40));
        float last = HideRules.pitch(HideRules.WARM_FAR);
        for (double d = HideRules.WARM_FAR - 1; d >= HideRules.WARM_NEAR; d -= 1) {
            float p = HideRules.pitch(d);
            assertTrue(p > last, "nearer is higher at " + d);
            last = p;
        }
    }

    @Test
    void theCountShowsWholeSecondsDownToOne() {
        assertEquals(30, HideRules.shown(30_000));
        assertEquals(10, HideRules.shown(9_001));
        assertEquals(1, HideRules.shown(1));
        assertEquals(1, HideRules.shown(0), "never 0 while counting");
        assertEquals("1:05", HideRules.clock(64_100));
        assertEquals("0:09", HideRules.clock(9_000));
    }

    @Test
    void anNpcLooksAboutAtUnderHalfAPersonsWalk() {
        assertEquals(1.6 / 20, HideRules.npcPerTick(1.6), 1e-12);
        assertTrue(HideRules.npcPerTick(HideSeekSettings.SPEED_MAX) * 20 <= HideRules.PERSON / 2);
        assertTrue(HideRules.npcPerTick(100) * 20 <= HideRules.PERSON / 2, "whatever it is given");
        assertTrue(HideRules.npcPerTick(HideSeekSettings.defaults().npcSpeed()) < RegularWalk.PER_TICK / 2,
                "slower than half a regular's walk");
    }

    @Test
    void theSettingsShipAsTheirDefaultsAndAreClamped() {
        HideSeekSettings d = HideSeekSettings.defaults();
        assertTrue(d.enabled());
        assertEquals(30, d.countSeconds(), "about 30 seconds to hide");
        assertTrue(d.seekSeconds() >= 180 && d.seekSeconds() <= 240, "three to four minutes to look");
        List<String> warns = new ArrayList<>();
        HideSeekSettings read = HideSeekSettings.parse(new GamesConfig.Node("games.hide_seek", Map.of(
                "count_seconds", 1, "seek_seconds", 5000, "npc_speed", 9.0, "max_helpers", 7, "find_reach", 0.1),
                warns::add), d);
        assertEquals(HideSeekSettings.COUNT_MIN, read.countSeconds());
        assertEquals(HideSeekSettings.SEEK_MAX, read.seekSeconds());
        assertEquals(HideSeekSettings.SPEED_MAX, read.npcSpeed());
        assertEquals(HideSeekSettings.HELPERS_MAX, read.maxHelpers());
        assertEquals(HideSeekSettings.REACH_MIN, read.findReach());
        assertEquals(5, warns.size(), "one WARN each: " + warns);
        assertEquals(d, HideSeekSettings.parse(new GamesConfig.Node("games.hide_seek", Map.of(), w -> { }), d));
    }

    @Test
    void theCopyIsShortAndKind() {
        assertTrue(HideText.RULES.size() >= 2 && HideText.RULES.size() <= 5, "two to five lines");
        for (String s : List.of(HideText.COVER, HideText.HIDE, HideText.READY, HideText.FOUND_YOU,
                HideText.ALL_FOUND, HideText.HIDERS_WIN, HideText.PUT_BACK, HideText.found("Lilah", "Pip"))) {
            assertTrue(com.dierks.homecraft.gui.MenuStyle.visible(s) <= 40, "short: " + s);
            assertFalse(s.toLowerCase().contains("lose") || s.toLowerCase().contains("lost"),
                    "nobody is told they lost: " + s);
        }
    }
}
