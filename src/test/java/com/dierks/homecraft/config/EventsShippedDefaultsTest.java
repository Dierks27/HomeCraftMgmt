package com.dierks.homecraft.config;

import com.dierks.homecraft.games.GameCatalog;
import com.dierks.homecraft.games.TokenBalance;
import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.arena.FallingFloorsSettings;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseSettings;
import com.dierks.homecraft.games.cup.CupOptIn;
import com.dierks.homecraft.games.cup.CupRules;
import com.dierks.homecraft.games.cup.live.CupSettings;
import com.dierks.homecraft.games.cup.live.WeeklyCup;
import com.dierks.homecraft.games.event.RaceNight;
import com.dierks.homecraft.games.event.RaceNightSettings;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.trial.TimeTrialsSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The events batch as it ships, in one place (EVENTS-RECONCILED, the owner's choices): everything is
 * off or harmless except what the owner wants on.
 * <ul>
 *   <li>warm-ups ON ({@code games.trials.warmup_seconds: 180}), party races up to 8;</li>
 *   <li>the Weekly Cup ON, and on by default on Fresh parkour, Sky Rings, Ice Boat and Dropper
 *       courses (the shipped weekly Fresh schedule keeps one layout a whole Cup week), never golf;</li>
 *   <li>the two droppers ON inside {@code games.fresh}, which itself ships OFF (the Ice Boat stays off);</li>
 *   <li>Race Night OFF (with the 20/12/8 + 5 prizes when it is on), Falling Floors OFF;</li>
 *   <li>the Clubhouse ON (it builds itself in its own empty box, and moves no tokens), 30 minutes a
 *       visit, and back to it after a party race, Race Night and golf together; a boat run with a
 *       rider in the back counts as normal ({@code games.trials.rider_runs_count: true}).</li>
 * </ul>
 * Each is read from the bundled config.yml through the real parser, so a config.yml edit that
 * switches one of them fails here, not on the owner's server.
 */
class EventsShippedDefaultsTest {

    private static YamlConfiguration bundled() throws Exception {
        try (InputStream in = EventsShippedDefaultsTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml is on the test classpath");
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                YamlConfiguration c = new YamlConfiguration();
                c.load(r);
                return c;
            }
        }
    }

    @Test
    void theEventsBatchShipsOffOrHarmlessExceptWhatTheOwnerWantsOn() throws Exception {
        YamlConfiguration yml = bundled();
        List<String> warns = new ArrayList<>();
        GamesConfig.Parsed parsed = GamesConfig.parse(yml.getConfigurationSection("games"), warns::add, null);
        assertEquals(List.of(), warns, "the shipped games block reads without a WARN");
        for (var spec : List.of(TimeTrials.SPEC, WeeklyCup.SPEC, DailyCourses.SPEC, RaceNight.SPEC, FallingFloors.SPEC,
                Clubhouse.SPEC)) {
            assertTrue(GameCatalog.SPECS.contains(spec), spec.id() + " is parsed from config.yml, not only defaulted");
            assertTrue(parsed.readable(spec.id()), spec.id() + "'s shipped block is readable");
        }

        TimeTrialsSettings trials = parsed.settings(TimeTrials.SPEC);
        assertEquals(180, yml.getInt("games.trials.warmup_seconds"), "config.yml: warm-ups of 3:00");
        assertEquals(180, trials.warmupSeconds(), "warm-ups ship ON at 180 seconds (D3)");
        assertTrue(trials.warmupsOn(), "and are offered");
        assertEquals(8, trials.partyMax(), "a party race holds up to 8 (D4)");
        assertTrue(yml.getBoolean("games.trials.rider_runs_count"), "config.yml: a run with a rider counts");
        assertTrue(trials.riderRunsCount(), "ride along ships with the driver's run counting as normal (WP-CH)");

        CupSettings cup = parsed.settings(WeeklyCup.SPEC);
        assertTrue(yml.getBoolean("games.cup.enabled"), "config.yml: the Cup is on");
        assertTrue(cup.enabled(), "the Weekly Cup ships ON (D2)");
        assertEquals(TokenBalance.CUP_ENTRY, cup.entry(), "the token balance's entry");
        assertEquals(TokenBalance.CUP_TOPUP, cup.serverTopup(), "and top-up");
        assertTrue(cup.serverTopup() >= 2 * cup.entry(), "at least twice the entry, so nobody in a Cup of 2 or 3 loses");

        DailySettings fresh = parsed.settings(DailyCourses.SPEC);
        assertFalse(fresh.enabled(), "Fresh Courses ships OFF: nothing is built until the owner turns it on");
        assertTrue(fresh.slot("fresh_dropper_deep").enabled()
                && fresh.slot("fresh_dropper_endless").enabled(), "the Deep and the Endless Dropper ship on inside games.fresh");
        assertTrue(fresh.slot("fresh_dropper").enabled(), "the Dropper ships on inside games.fresh");
        assertFalse(fresh.slot("fresh_boat").enabled(), "the Ice Boat ships off");

        DayOfWeek weekStart = DayOfWeek.valueOf(yml.getString("arcade.quests.week_starts").toUpperCase(java.util.Locale.ROOT));
        ZoneId zone = ZoneId.of(yml.getString("clock.time_zone"));
        boolean weekly = CupRules.freshEligible(fresh.edition(zone, weekStart));
        assertTrue(weekly, "the shipped Fresh schedule (weekly, from the quests' week start) keeps a layout a whole Cup week");
        for (String kind : List.of("parkour", "elytra", "boat", "dropper")) {
            assertTrue(CupOptIn.on(null, new CupOptIn.Course(true, false, kind), weekly),
                    "a Fresh " + kind + " course runs a Cup by default");
        }
        assertFalse(CupOptIn.on(null, new CupOptIn.Course(true, false, "golf"), weekly), "never golf");
        assertFalse(CupOptIn.on(null, new CupOptIn.Course(false, false, "parkour"), weekly),
                "a hand-built course only after /hcm games cup on <id>");

        RaceNightSettings night = parsed.settings(RaceNight.SPEC);
        assertFalse(yml.getBoolean("games.race_night.enabled"), "config.yml: Race Night is off");
        assertFalse(night.enabled(), "Race Night ships OFF");
        assertEquals(TokenBalance.RACE_PRIZES, night.prizes(), "the token balance's prizes when it is on");
        assertEquals(TokenBalance.RACE_FINISHER_PRIZE, night.finisherPrize(), "plus its prize for every other finisher");

        FallingFloorsSettings floors = parsed.settings(FallingFloors.SPEC);
        assertFalse(yml.getBoolean("games.falling_floors.enabled"), "config.yml: Falling Floors is off");
        assertFalse(floors.enabled(), "Falling Floors ships OFF");

        ClubhouseSettings club = parsed.settings(Clubhouse.SPEC);
        assertTrue(yml.getBoolean("games.clubhouse.enabled"), "config.yml: the Clubhouse is on");
        assertTrue(club.enabled(), "the Clubhouse ships ON: it builds itself in an empty box (CLUBHOUSE-SPEC §5)");
        assertEquals(0, yml.getInt("games.clubhouse.max_minutes"), "config.yml: as long as they like");
        assertEquals(0, club.maxMinutes(), "a visit lasts as long as they like (0.85.1)");
        assertTrue(yml.getBoolean("games.clubhouse.party_after"), "config.yml: party_after");
        assertTrue(club.partyAfter(), "party racers come back to the Clubhouse after the race");
        assertTrue(yml.getBoolean("games.clubhouse.race_night_after"), "config.yml: race_night_after");
        assertTrue(club.raceNightAfter(), "everyone at the track goes to the Clubhouse at the end of Race Night");
        assertTrue(yml.getBoolean("games.clubhouse.golf_after"), "config.yml: golf_after");
        assertTrue(club.golfAfter(), "a golf-together group goes to the Clubhouse when its round ends");
        assertTrue(yml.getBoolean("games.clubhouse.solo_first"), "config.yml: solo_first");
        assertTrue(club.soloFirst(), "0.38.3: a course's or a round's Start goes through the Clubhouse first");
        assertTrue(yml.getBoolean("games.clubhouse.solo_after"), "config.yml: solo_after");
        assertTrue(club.soloAfter(), "0.38.3: a solo finish comes back to the Clubhouse");
        assertEquals(5, yml.getInt("games.clubhouse.first_seconds"), "config.yml: 5 seconds");
        assertEquals(5, club.firstSeconds(), "on to the course 5 seconds after arriving");
        assertTrue(yml.getBoolean("games.clubhouse.boards"), "config.yml: boards");
        assertTrue(club.boards(), "0.38.3: the walls' boards ship on");
        assertEquals(ClubhouseSettings.ORIGIN, yml.getIntegerList("games.clubhouse.origin"),
                "config.yml: the shipped corner (ExtraBoxesApartTest keeps it apart from everything else)");
        assertEquals(ClubhouseSettings.defaults(), club, "the shipped block is exactly the Clubhouse's defaults");
    }
}
