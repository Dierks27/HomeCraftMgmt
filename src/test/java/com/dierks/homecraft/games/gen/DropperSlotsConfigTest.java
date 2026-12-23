package com.dierks.homecraft.games.gen;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.api.Planner;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.dropper.DropperPlanner;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The droppers in {@code games.fresh} (EVENTS-DROPPER-SPEC §B.1.2, §B.1.8; WIRING §2): their rows ship
 * ON (the orchestrator's decision: they run only while {@code games.fresh.enabled} is on) with a
 * {@code mix} (not a tier) and their origins; their first-finish tokens are the
 * Dropper's 15 a week and 8 a day, the Deep Dropper's 20 and 10 and the Endless one's 15 and 8; a mix is read in any
 * case, and one that doesn't fit switches that dropper off alone with one WARN; the Easy Dropper is retired: a leftover
 * entry says nothing, and a recalled edition still pays its 10 and 5; the planner is registered; and the new-courses line
 * calls all three "Dropper".
 */
class DropperSlotsConfigTest {

    private static Map<String, Object> shipped() throws Exception {
        try (InputStream in = DropperSlotsConfigTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml is on the test classpath");
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                YamlConfiguration c = new YamlConfiguration();
                c.load(r);
                return GamesConfig.tree(c.getConfigurationSection("games.fresh"));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void put(Map<String, Object> root, String dotted, Object value) {
        String[] parts = dotted.split("\\.");
        Map<String, Object> m = root;
        for (int i = 0; i < parts.length - 1; i++) {
            Object next = m.get(parts[i]);
            if (!(next instanceof Map<?, ?>)) {
                next = new LinkedHashMap<String, Object>();
                m.put(parts[i], next);
            }
            m = (Map<String, Object>) next;
        }
        m.put(parts[parts.length - 1], value);
    }

    private static DailySettings parse(Map<String, Object> fresh, List<String> warns) {
        GamesConfig.Node n = new GamesConfig.Node("games.fresh", fresh, warns::add);
        DailySettings s = DailySettings.parse(n, DailySettings.defaults());
        return n.invalid() ? null : s;
    }

    @Test
    void theDroppersShipOnWithTheirMixesOriginsAndTokens() throws Exception {
        List<String> warns = new ArrayList<>();
        DailySettings s = parse(shipped(), warns);
        assertEquals(List.of(), warns, "the shipped block has no WARN");
        assertFalse(s.enabled(), "Fresh Courses itself ships off, so nothing is built until the owner switches it on");
        assertArrayEquals(new int[]{8768, 128, 5696}, s.slot("fresh_dropper").origin(), "the Dropper's area, under golf");
        assertArrayEquals(new int[]{8768, 128, 6320}, s.slot("fresh_dropper_deep").origin(), "a row further along z");
        assertArrayEquals(new int[]{8768, 128, 7568}, s.slot("fresh_dropper_endless").origin(), "the last");
        assertTrue(s.archive().classics().stream().anyMatch(c -> c.id().equals("fresh_classic_dropper")
                && java.util.Arrays.equals(c.origin(), new int[]{8768, 128, 6944})), "Classic Dropper between them");
        assertEquals("MPHTSGPX", s.slot("fresh_dropper").tierOrMix(), "8 levels");
        assertEquals("SGTZXLGZNL", s.slot("fresh_dropper_deep").tierOrMix(), "10 harder ones");
        assertEquals("MPHTS PGXSL PZTXG SZGZL TNZNL".replace(" ", ""), s.slot("fresh_dropper_endless").tierOrMix(), "25");
        int[][] tokens = {{15, 8}, {20, 10}, {15, 8}};
        List<String> ids = List.of("fresh_dropper", "fresh_dropper_deep", "fresh_dropper_endless");
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            assertTrue(s.slot(id).enabled(), id + " ships on inside games.fresh");
            assertEquals(DailySettings.defaults().slot(id), s.slot(id), "the defaults agree with config.yml: " + id);
            assertEquals(tokens[i][0], s.dailyClear(id, 7), id + "'s first finish in a week");
            assertEquals(tokens[i][1], s.dailyClear(id, 1), id + "'s in a day");
            assertTrue(DailySettings.KEYS.contains("slots." + id + ".mix"), "a dropper's difficulty is a mix");
            assertFalse(DailySettings.KEYS.contains("slots." + id + ".tier"), "not a tier");
            assertTrue(DailySettings.KEYS.contains("rewards.clear_weekly." + id), "its weekly tokens are a key");
        }
        assertTrue(DailySettings.KEYS.contains("classics.slots.fresh_classic_dropper.origin"),
                "Classic Dropper's place is a key");
    }

    @Test
    void theRetiredEasyDropperHasNoSettingsButItsOldCoursesStillPay() throws Exception {
        Map<String, Object> fresh = shipped();
        put(fresh, "slots.fresh_dropper_easy.enabled", true);
        put(fresh, "slots.fresh_dropper_easy.mix", "EEE");
        put(fresh, "slots.fresh_dropper_easy.origin", List.of(7488, 160, 6768));
        put(fresh, "rewards.clear_weekly.fresh_dropper_easy", 40);
        List<String> warns = new ArrayList<>();
        DailySettings s = parse(fresh, warns);
        assertEquals(List.of(), warns, "a leftover entry is ignored quietly");
        assertNull(s.slot("fresh_dropper_easy"), "and nothing of it is a course");
        assertEquals(DailySettings.defaults().slots().size(), s.slots().size(), "no more courses than the shipped ones");
        assertEquals(10, s.dailyClear("fresh_dropper_easy", 7), "a recalled edition's first finish pays what it always"
                + " did, from its definition");
        assertEquals(5, s.dailyClear("fresh_dropper_easy", 1), "and a daily one's");
        YamlConfiguration whole = LayoutFixtures.bundled();
        whole.createSection("games.fresh.slots.fresh_dropper_easy").set("mix", "EEE");
        whole.set("games.fresh.slots.fresh_dropper_easy.half_gap", 32);
        whole.set("games.fresh.rewards.clear_daily.fresh_dropper_easy", 5);
        LayoutFixtures.parse(whole, warns);
        assertEquals(List.of(), warns, "nor is it called a typo in the whole file");
    }

    @Test
    void aMixIsReadInAnyCaseAndOneThatDoesNotFitSwitchesThatDropperOffAlone() throws Exception {
        Map<String, Object> fresh = shipped();
        put(fresh, "enabled", true);
        put(fresh, "slots.fresh_dropper.mix", "eemhhnll");
        put(fresh, "slots.fresh_dropper_deep.mix", "SGTZXLGZNLS");
        List<String> warns = new ArrayList<>();
        DailySettings s = parse(fresh, warns);
        assertNotNull(s, "a bad dropper never closes Fresh Courses");
        assertEquals("EEMHHNLL", s.slot("fresh_dropper").tierOrMix(), "a mix is upper-cased");
        assertTrue(s.slot("fresh_dropper").enabled(), "and the Dropper is on");
        assertFalse(s.slot("fresh_dropper_deep").enabled(), "eleven levels don't fit: the Deep Dropper is off");
        assertEquals(1, warns.size(), "with one WARN: " + warns);
        assertTrue(warns.get(0).startsWith("games.fresh.slots.fresh_dropper_deep")
                && warns.get(0).contains("dropper mix"), "naming it, and saying what a mix is: " + warns);
        assertTrue(s.slot("fresh_parkour_easy").enabled(), "the rest keep working");

        put(fresh, "slots.fresh_dropper_deep.mix", "SGTZXLGZNL");
        put(fresh, "slots.fresh_dropper_endless.mix", "MPHTSPGXSLPZTX");
        warns.clear();
        s = parse(fresh, warns);
        assertFalse(s.slot("fresh_dropper_endless").enabled(), "14 levels are fewer than the lap it goes round");
        assertEquals(1, warns.size(), "with one WARN: " + warns);
        assertTrue(warns.get(0).contains("15-25"), "saying how many: " + warns);
        put(fresh, "slots.fresh_dropper_endless.mix", "MPHTSPGXSLPZTXG");
        assertTrue(parse(fresh, warns).slot("fresh_dropper_endless").enabled(), "15 is enough");
    }

    @Test
    void thePlannerIsRegisteredForTheDropperGenerator() {
        Map<String, Planner> planners = DailyCourses.planners();
        assertTrue(planners.get(Slots.DROPPER) instanceof DropperPlanner, "dropper slots are made by the DropperPlanner");
        for (Slots.Def d : Slots.ALL) {
            assertNotNull(planners.get(d.generator()), d.id() + " has its planner");
        }
        assertEquals(Slots.DROPPER, new DropperPlanner().id(), "its id is the slots' generator");
    }

    @Test
    void theNewCoursesLineCallsEveryDropperDropper() {
        for (Slots.Def d : List.of(Slots.FRESH_DROPPER, Slots.DEEP_DROPPER, Slots.ENDLESS_DROPPER)) {
            assertEquals("Dropper", NewCoursesNudge.shortName(d.id()), d.name());
        }
        assertEquals("Golf", NewCoursesNudge.shortName(Slots.TINY_GOLF.id()), "like both golf courses are Golf");
    }
}
