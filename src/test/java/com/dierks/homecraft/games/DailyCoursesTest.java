package com.dierks.homecraft.games;

import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.GamesKit.SkillSettings;
import com.dierks.homecraft.games.GamesKit.TestGame;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.Planner;
import com.dierks.homecraft.games.gen.engine.GenHost;
import com.dierks.homecraft.games.gen.engine.GenService;
import com.dierks.homecraft.games.gen.engine.GenStore;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fresh Courses as a game of the framework (GEN-SPEC §5.4, §6 S8, weekly addendum §2): it is the
 * catalog's {@code fresh_courses}, a TRIAL that is never today's pick; {@code /hcm play fresh_courses}
 * opens it and {@code fresh_parkour_tiers} is its one playable; it follows {@code games.fresh.enabled};
 * its rules and first-finish tokens follow the cadence; and anything its engine throws closes Fresh
 * Courses alone — the gate goes with it, and the other games play on.
 */
class DailyCoursesTest {

    private Host host;
    private TestGame trials;
    private GamesService games;

    @BeforeEach
    void setUp() {
        host = new Host(GamesKit.at(2026, 9, 29, 15, 0));
        trials = new TestGame("test_trials", GameKind.TRIAL, "Test Trials", TokenService.Source.GAMES_PARKOUR);
        host.config = GamesKit.config(GamesKit.common(true, 100, 600, 6), "fresh_courses", on(true));
        games = GamesKit.service(host, List.of(GamesKit.spec(trials, new SkillSettings(true, 4), null),
                DailyCourses.SPEC));
    }

    @AfterEach
    void tearDown() throws Exception {
        host.connection.close();
    }

    private static DailySettings on(boolean enabled) {
        return DailySettings.defaults().withEnabled(enabled);
    }

    @Test
    void freshCoursesComesAfterTheCourseGamesAndPlaysThroughTheFramework() {
        List<GameSpec<?>> specs = GameCatalog.SPECS;
        // After the course games it builds for (it starts after them), and before the games that
        // use its gate (Race Night races on Fresh Boat; EVENTS-DROPPER-SPEC C1 lists them after it).
        assertTrue(specs.indexOf(DailyCourses.SPEC) > specs.indexOf(com.dierks.homecraft.games.trial.TimeTrials.SPEC)
                && specs.indexOf(DailyCourses.SPEC) > specs.indexOf(com.dierks.homecraft.games.golf.MiniGolf.SPEC),
                "Fresh Courses is listed after Time Trials and Mini Golf");
        assertEquals(List.of(DailyCourses.SPEC, com.dierks.homecraft.games.event.RaceNight.SPEC,
                        com.dierks.homecraft.games.arena.FallingFloors.SPEC,
                        com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC, com.dierks.homecraft.games.hub.Hub.SPEC,
                        com.dierks.homecraft.games.lava.FloorIsLava.SPEC,
                        com.dierks.homecraft.games.cpu.CpuPlayers.SPEC,
                        com.dierks.homecraft.games.kidrace.KidRaces.SPEC,
                        com.dierks.homecraft.games.chance.sportsbook.Sportsbook.SPEC,
                        com.dierks.homecraft.games.chance.holdem.Holdem.SPEC,
                        com.dierks.homecraft.games.chance.bingo.Bingo.SPEC,
                        com.dierks.homecraft.games.kidbingo.KidBingo.SPEC,
                        com.dierks.homecraft.games.chance.poker.VideoPoker.SPEC,
                        com.dierks.homecraft.games.chance.fuse.CreeperFuse.SPEC,
                        com.dierks.homecraft.games.clubhouse.HideAndSeek.SPEC,
                        com.dierks.homecraft.games.snow.SnowballFight.SPEC,
                        com.dierks.homecraft.games.group.PlayTogether.SPEC,
                        com.dierks.homecraft.games.castle.Castle.SPEC,
                        com.dierks.homecraft.games.hideout.HideOutside.SPEC),
                specs.subList(specs.size() - 19, specs.size()),
                "then only Race Night, Falling Floors, the Clubhouse (WP-CH), the Hub (0.44.0), The Floor Is Lava and"
                        + " the NPC players, then the Arcade Room's free kid race, the Game Parlor's Sports Board,"
                        + " Texas Hold'em, Bingo Night, Picture Bingo, Video Poker, Creeper Fuse, Hide and Seek, the"
                        + " Snowball Fight and (0.68.0) Play together, then Rosebell Castle and Hide and Seek outside");
        assertEquals("fresh_courses", DailyCourses.SPEC.id(), "its id is fresh_courses");
        assertEquals(GameKind.TRIAL, DailyCourses.SPEC.kind(), "a course game");
        assertEquals(DailySettings.KEYS, DailyCourses.SPEC.keys(), "it ships its own keys");

        Game fresh = games.game("fresh_courses");
        assertInstanceOf(DailyCourses.class, fresh, "the framework built it");
        assertEquals("Fresh Courses", fresh.name(), "its name");
        assertTrue(games.enabled(fresh), "it follows games.fresh.enabled");
        assertFalse(fresh.featurable(), "never today's pick");
        assertEquals(TokenService.Source.GAMES_DAILY, fresh.source(), "its own ledger source");
        GamesService.Target t = games.resolve("Fresh_Parkour_Tiers");
        assertNotNull(t, "/hcm play fresh_parkour_tiers resolves");
        assertSame(fresh, t.game(), "to Fresh Courses");
        assertEquals("fresh_parkour_tiers", t.playable().id(), "as its level picker");
        assertNull(games.resolve("fresh_courses").playable(), "/hcm play fresh_courses opens the game itself");
        assertNull(games.resolve("daily"), "and the old daily id is nothing");
        assertFalse(fresh.play(null, "fresh_rings", null), "it plays nothing else itself (slots are course rows)");
        assertEquals(List.of("not running"), fresh.statusLines(), "status says when its engine isn't running");
        for (String line : fresh.rules()) {
            assertEquals(List.of(), com.dierks.homecraft.games.gen.api.GenCopy.copyProblems(line), line);
        }
        assertEquals("New courses every Monday: parkour, Sky Rings and golf.", fresh.rules().get(0),
                "the rules say when they change: weekly, on Monday");

        host.config = GamesKit.config(GamesKit.common(true, 100, 600, 6), "fresh_courses", on(true).withCadence(3));
        assertEquals("New courses every 3 days: parkour, Sky Rings and golf.", fresh.rules().get(0),
                "and follow the cadence");
        int hd = TokenBalance.FRESH_PARKOUR_HARD_DAILY;
        int hw = TokenBalance.FRESH_PARKOUR_HARD_WEEKLY;
        assertEquals((int) Math.floor(hd + (hw - hd) * 2 / 6.0 + 0.5), ((DailyCourses) fresh).dailyClear("fresh_parkour_hard"),
                "the first finish pays for the cadence: round(daily + (weekly - daily) * 2/6)");
        host.config = GamesKit.config(GamesKit.common(true, 100, 600, 6), "fresh_courses", on(true).withCadence(1));
        assertEquals("New courses every day: parkour, Sky Rings and golf.", fresh.rules().get(0), "daily");

        host.config = GamesKit.config(GamesKit.common(true, 100, 600, 6), "fresh_courses", on(false));
        assertFalse(games.enabled(fresh), "switched off in config it is closed");
        assertEquals("games.fresh.enabled is false", games.closedReason(fresh),
                "and status says why, with the key the owner edits");
        assertNull(games.resolve("fresh_parkour_tiers"), "and its playable is gone");
    }

    @Test
    void anythingTheEngineThrowsClosesDailyAloneAndItsGateWithIt() {
        Game daily = games.game("fresh_courses");
        boolean[] broken = {false};
        GenService engine = new GenService(host(broken), Map.<String, Planner>of());
        engine.start();
        games.generated(engine);
        assertSame(engine, games.generated(), "while daily is open its engine is the gate");
        GenTag tag = new GenTag("fresh_golf", "golf", 1, 20725, 0, 1, 'A', "abc", 0, 0, 0, List.of(), List.of(), 0);
        assertFalse(games.generated().live("fresh_golf", tag), "nothing unverified is live");

        games.guard(daily, engine::check);
        assertFalse(games.failed(daily), "a quiet check is fine");
        broken[0] = true;
        games.guard(daily, engine::check);
        assertTrue(games.failed(daily), "a throw from the engine switches Fresh Courses off");
        assertSame(GeneratedCourses.NONE, games.generated(), "and with it the gate: nothing generated is live");
        assertTrue(games.generated().live("river_run", null), "hand-built courses are untouched");
        assertFalse(games.failed(trials), "the other games are not touched");
        assertTrue(games.enabled(trials), "and stay open");
        games.coursesChanged("test_trials");
        assertEquals(1, trials.coursesChanged, "and still hear about their courses");
    }

    /** A feed writer that counts the histories it is handed, and says whether it publishes one. */
    private record Writer(int[] histories, boolean wants) implements FeedWriter {

        @Override
        public void chance(String id, String name, List<Integer> stakes, Map<Integer, Double> rtpByStake,
                           Integer dailyLimit, List<PayRow> paytable, String rules, Map<String, ?> extra) {
        }

        @Override
        public void cabinet(String id, String name, String board, String unit, boolean lowerIsBetter, Long best,
                            String holder) {
        }

        @Override
        public void course(String id, String name, String kind, String tier, Long recordMs, Long recordAt,
                           String holder) {
        }

        @Override
        public void golf(String id, String name, int holes, int par, Integer recordStrokes, Long recordAt,
                         String holder) {
        }

        @Override
        public void freshHistory(List<com.dierks.homecraft.games.gen.engine.FreshFeed.Entry> entries) {
            histories[0]++;
        }

        @Override
        public boolean wantsHistory() {
            return wants;
        }
    }

    @Test
    void onlyAWriterThatPublishesTheHistoryPaysToReadTheArchive() throws Exception {
        GenStore real = GenStore.of(host.db);
        int[] archiveReads = {0};
        GenStore counted = (GenStore) java.lang.reflect.Proxy.newProxyInstance(GenStore.class.getClassLoader(),
                new Class<?>[]{GenStore.class}, (proxy, m, args) -> {
                    if (m.getName().equals("editions")) {
                        archiveReads[0]++;
                    }
                    try {
                        return m.invoke(real, args);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        GenService engine = new GenService(host(new boolean[]{false}, counted), Map.<String, Planner>of());
        engine.start();
        DailyCourses daily = (DailyCourses) games.game("fresh_courses");
        java.lang.reflect.Field field = DailyCourses.class.getDeclaredField("engine");
        field.setAccessible(true);
        field.set(daily, engine);

        int[] histories = {0};
        daily.feed(new Writer(histories, false)); // what a screen asks: which boards are published
        assertEquals(0, histories[0], "a writer that doesn't publish the history isn't handed one");
        assertEquals(0, archiveReads[0], "and the archive isn't read for it");

        daily.feed(new Writer(histories, true)); // the website's
        assertEquals(1, histories[0], "the website's feed gets it");
        assertTrue(archiveReads[0] > 0, "read from the archive");
        assertTrue(new com.dierks.homecraft.web.ArcadeFeed(false).wantsHistory(), "the website's feed asks for it");
    }

    @Test
    void switchedOffItRunsNothingWritesNothingAndLeavesEveryOtherGameAsBefore() throws Exception {
        host.config = GamesKit.config(GamesKit.common(true, 100, 600, 6), "fresh_courses", on(false));
        games.start();
        Host without = new Host(GamesKit.at(2026, 9, 29, 15, 0));
        TestGame alone = new TestGame("test_trials", GameKind.TRIAL, "Test Trials", TokenService.Source.GAMES_PARKOUR);
        without.config = GamesKit.config(GamesKit.common(true, 100, 600, 6));
        GamesService before = GamesKit.service(without, List.of(GamesKit.spec(alone, new SkillSettings(true, 4), null)));
        before.start();
        try {
            assertEquals(without.tasks.size(), host.tasks.size(),
                    "games.fresh.enabled: false schedules exactly what a plugin without Fresh Courses does");
            assertSame(GeneratedCourses.NONE, games.generated(), "no engine is installed: nothing generated is live");
            assertTrue(games.generated().live("river_run", null), "and a hand-built course plays as before");
            assertFalse(games.generated().inArea("games", 4100, 170, 4100), "no area is kept from anyone");
            assertEquals(List.of("not running"), games.game("fresh_courses").statusLines(), "status says it isn't running");
            host.runTasks();
            assertEquals(Map.of(), new com.dierks.homecraft.storage.GenMetaDao(host.db).like("gen."),
                    "not one hcm_meta row is written");
            assertEquals(List.of(), host.dao.courses("trials"), "nor a course row");
            assertEquals(List.of(), host.dao.courses("golf"), "of either game");
            assertTrue(games.enabled(trials), "the other games are open as before");
        } finally {
            without.connection.close();
        }
    }

    /** The engine's host over the kit's database; {@code broken[0]} makes its settings throw. */
    private GenHost host(boolean[] broken) {
        return host(broken, GenStore.of(host.db));
    }

    /** The same, over {@code store}. */
    private GenHost host(boolean[] broken, GenStore store) {
        return new GenHost() {
            @Override
            public long now() {
                return host.time.now;
            }

            @Override
            public long nanoTime() {
                return System.nanoTime();
            }

            @Override
            public Logger logger() {
                return host.logger;
            }

            @Override
            public DailySettings settings() {
                if (broken[0]) {
                    throw new IllegalStateException("broken on purpose");
                }
                return on(true);
            }

            @Override
            public RestartHold restartHold() {
                return new RestartHold(List.of(), GamesKit.ZONE, 5);
            }

            @Override
            public ZoneId zone() {
                return GamesKit.ZONE;
            }

            @Override
            public DayOfWeek weekStart() {
                return DayOfWeek.MONDAY;
            }

            @Override
            public List<String> gamesWorlds() {
                return List.of("games");
            }

            @Override
            public int fallDepth() {
                return 6;
            }

            @Override
            public WorldPort world(String name) {
                return null;
            }

            @Override
            public GenStore store() {
                return store;
            }

            @Override
            public Executor planner() {
                return Runnable::run;
            }

            @Override
            public void coursesChanged(String gameId) {
                games.coursesChanged(gameId);
            }

            @Override
            public List<Person> people() {
                return List.of();
            }

            @Override
            public boolean anyoneOnline() {
                return false;
            }

            @Override
            public double mspt() {
                return 10;
            }

            @Override
            public void tell(UUID player, String line) {
            }

            @Override
            public void actionBar(UUID player, String line) {
            }

            @Override
            public void endRun(UUID player) {
            }

            @Override
            public void move(UUID player, String world, double x, double y, double z) {
            }
        };
    }
}
