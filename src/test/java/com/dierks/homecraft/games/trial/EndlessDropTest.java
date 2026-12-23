package com.dierks.homecraft.games.trial;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.dierks.homecraft.games.trial.DropperCourses.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Endless Dropper alone: which shaft a level is in, the hearts, the flags and the records ({@link EndlessDrop}), and
 * the run that plays them ({@link DropperRun}) with a player who only falls where a test sends them.
 *
 * <p>Pinned: level 26 is shaft 11 again and 41 too, on one clock and with no finish ever; a bonk costs a heart and
 * nothing else; a flag gives one back, up to level 25 and never above three; after the last heart they fall on from the
 * same ledge and their deepest still rises, but not their best; a go from a flag never counts for the best; every row is
 * written at its landing and only when it rises; a test or a run that broke a rule writes and pays nothing; and however
 * the run ends the player can be pushed again.
 */
class EndlessDropTest {

    static final int SHAFTS = 25;
    static final long TICK = 50_000_000L;

    /** Records in a map: what was written, in order. */
    static final class Rows implements EndlessDrop.Book {
        final Map<String, Long> rows = new HashMap<>();
        final List<String> writes = new ArrayList<>();

        @Override
        public long read(String board) {
            return rows.getOrDefault(board, 0L);
        }

        @Override
        public void write(String board, int level) {
            rows.put(board, (long) level);
            writes.add(board + "=" + level);
        }
    }

    /** {@code n} shafts in a row, 24 apart, each a ledge at y 100 and an 11 x 11 pool at y 68. */
    static Course course(int n) {
        List<Course.Mark> marks = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            if (k > 0) {
                marks.add(com.dierks.homecraft.games.gen.dropper.DropMarks.ledge(10.5 + 24 * k, 100, 10.5));
            }
            marks.add(com.dierks.homecraft.games.gen.dropper.DropMarks.pool(12.5 + 24 * k, 68, 12.5, 11));
        }
        Course.Mark finish = marks.remove(marks.size() - 1);
        return new Course("fresh_dropper_endless", TrialKind.DROPPER, "Endless Dropper", Tier.HARD, "games",
                new Course.Spot(10.5, 100, 10.5, 0f, 30f), marks, finish, 44.0, 4, true, false, 1);
    }

    /** One player: their run, their records, and what the server was told to do. */
    static final class Faller {
        final TrialRun run;
        final Port port;
        final Rows rows;
        final DropperRun drop;

        static final class Port extends DropperRunTest.FakePort {
            int flags;
            final List<Integer> shares = new ArrayList<>();
            /** The flags the kit in hand offers. */
            List<Integer> offered = List.of();

            Port(TrialRun run) {
                super(run);
            }

            @Override
            public void flag() {
                flags++;
            }

            @Override
            public void kit(DropperRun.Kit kit, List<Integer> flags) {
                super.kit(kit, flags);
                offered = flags;
            }

            @Override
            public void share(int level) {
                shares.add(level);
            }
        }

        Faller(Rows rows, boolean test, DropTogether together, UUID id) {
            this.rows = rows;
            run = new TrialRun(id, course(SHAFTS), test, TimeTrials.COUNTDOWN_TICKS + 1);
            port = new Port(run);
            drop = DropperRun.start(run, port, true, together, new EndlessDrop(SHAFTS, "7:38", test ? null : rows));
            run.drop = drop;
        }

        Faller(Rows rows) {
            this(rows, false, null, UUID.randomUUID());
        }

        /** Go!, as Time Trials' countdown does it: a progress made where they stand. */
        Faller go() {
            assertEquals(DropperRun.Stage.TIMED, drop.stage(), "the 3-2-1 can run");
            run.progress = new Progress(run.course, drop.startPoint(), port.nanos);
            run.phase = TrialRun.Phase.RUNNING;
            tick(drop.startPoint(), false);
            return this;
        }

        void tick(Point to, boolean water) {
            port.tick++;
            port.nanos += TICK;
            if (to != null) {
                drop.moved(port, to, port.nanos);
            }
            drop.running(port, to, water);
        }

        /** Where they stand: their level's ledge. */
        Point ledge() {
            double[] s = DropperLayout.stand(run.course, drop.level());
            return at(s[0], s[1], s[2]);
        }

        /** Fall into this level's pool, and wait out the hop. */
        void land() {
            splash();
            for (int i = 0; i < 20 && drop.hopping(); i++) {
                tick(null, true);
            }
        }

        /** Only the splash. */
        void splash() {
            Point l = ledge();
            for (double y = 100; y > 66; y -= 3) {
                if (!drop.hopping()) {
                    tick(at(l.x() + 2, y, 12.5), y < 69);
                }
            }
            assertTrue(drop.hopping(), "splashed in level " + drop.endless().level());
        }

        void land(int times) {
            for (int i = 0; i < times; i++) {
                land();
            }
        }

        /** Land on a plate halfway down. */
        void bonk() {
            port.tick += DropperRules.BONK_GAP;
            Point l = ledge();
            tick(at(l.x() + 2, 90, 12.5), false);
            assertTrue(drop.bonk(port, DropperRules.Why.FALL_DAMAGE), "a bonk");
        }

        int level() {
            return drop.endless().level();
        }

        String lastTitle() {
            return port.titles.get(port.titles.size() - 1);
        }

        DropperRun.Kit lastKit() {
            return port.kits.get(port.kits.size() - 1);
        }
    }

    // ---- levels and flags --------------------------------------------------------------------------------

    @Test
    void theLevelsGoRoundTheLastFifteenShaftsForEver() {
        assertEquals(0, EndlessDrop.shaft(1, 25));
        assertEquals(24, EndlessDrop.shaft(25, 25), "level 25 is the last shaft");
        assertEquals(10, EndlessDrop.shaft(26, 25), "26 is shaft 11");
        assertEquals(24, EndlessDrop.shaft(40, 25));
        assertEquals(10, EndlessDrop.shaft(41, 25), "and 41 again");
        for (int level = 26; level < 400; level++) {
            int s = EndlessDrop.shaft(level, 25);
            assertTrue(s >= 10 && s < 25, "level " + level + " is one of the last 15");
            assertEquals(EndlessDrop.shaft(level + 15, 25), s);
        }
        assertEquals(0, EndlessDrop.shaft(16, 15), "a course of exactly 15 goes round all of them");
    }

    @Test
    void aFlagIsTheLastOneTheyGotToAndTheOnesBeforeItCanBePickedToo() {
        int[][] want = {{0, 1}, {4, 1}, {5, 1}, {6, 6}, {10, 6}, {11, 11}, {25, 21}, {26, 26}, {34, 31}};
        for (int[] w : want) {
            assertEquals(w[1], EndlessDrop.flag(w[0]), "deepest " + w[0]);
            assertTrue(EndlessDrop.flag(w[0]) <= Math.max(1, w[0]), "never past where they have been");
        }
        assertEquals(List.of(), EndlessDrop.flags(1), "no flag yet: only the top");
        assertEquals(List.of(6), EndlessDrop.flags(6));
        assertEquals(List.of(11, 6), EndlessDrop.flags(11));
        assertEquals(List.of(41, 36, 31), EndlessDrop.flags(41), "three at most, the deepest first");
    }

    @Test
    void theFirstFinishIsPaidInThirdsThatAddUpToAllOfIt() {
        assertEquals(List.of(5, 5, 5), List.of(EndlessScores.share(5, 15), EndlessScores.share(10, 15),
                EndlessScores.share(15, 15)), "15 a week");
        assertEquals(List.of(2, 3, 3), List.of(EndlessScores.share(5, 8), EndlessScores.share(10, 8),
                EndlessScores.share(15, 8)), "8 a day");
        for (int total = 0; total <= 100; total++) {
            assertEquals(total, EndlessScores.share(5, total) + EndlessScores.share(10, total)
                    + EndlessScores.share(15, total));
        }
        assertEquals(0, EndlessScores.share(20, 15), "no other level pays");
    }

    // ---- a go ----------------------------------------------------------------------------------------------

    @Test
    void theFirstTimeThereIsNothingToChooseAndItStartsAtTheTop() {
        Faller f = new Faller(new Rows());
        assertEquals(DropperRun.Stage.TIMED, f.drop.stage(), "straight to the 3-2-1: no practice drop, no question");
        assertEquals(List.of(DropperRun.Kit.ENDLESS), f.port.kits);
        assertTrue(f.port.onTeam, "nobody can push them");
        assertFalse(f.port.collidable);
        f.go();
        f.land();
        assertEquals(2, f.level());
        assertEquals(DropperText.levelTitle(2) + "|" + DropperText.hearts(3), f.lastTitle(), "hearts, nothing to read");
        assertEquals(List.of("best:7:38=2", "best:all=2", "deep=2"), f.rows.writes,
                "written at the landing: the level they got to, as the title and the bar say it");
        assertEquals(DropperText.hearts(3) + " &fLevel 2", f.drop.clockLine(f.port.nanos));
    }

    @Test
    void aBonkCostsAHeartAndPutsThemBackOnTheSameLedge() {
        Faller f = new Faller(new Rows()).go();
        f.land(2);
        f.bonk();
        assertEquals(3, f.level(), "never back a level");
        assertEquals(2, f.drop.endless().hearts());
        assertEquals(DropperLayout.stand(f.run.course, 2)[0], f.port.lastTeleport()[0], 1e-9, "level 3's ledge, at once");
        assertEquals(DropperText.BONK_TITLE + "|" + DropperText.hearts(2), f.lastTitle());
        f.land();
        assertEquals(4, f.level(), "and on it goes");
        assertEquals(4L, f.rows.rows.get("best:all"));
    }

    @Test
    void backToTheLedgeIsOnlyABonkOnceTheyHaveLeftIt() {
        Faller f = new Faller(new Rows()).go();
        f.port.tick += 50;
        assertTrue(f.drop.bonk(f.port, DropperRules.Why.KIT), "it answers");
        assertEquals(3, f.drop.endless().hearts(), "standing on the ledge: nothing lost");
        assertEquals(0, f.drop.bonks());
        f.port.tick += 50;
        f.tick(at(12.5, 85, 12.5), false);
        assertTrue(f.drop.bonk(f.port, DropperRules.Why.KIT));
        assertEquals(2, f.drop.endless().hearts(), "fallen a way: a bonk");
    }

    @Test
    void aFlagGivesAHeartBackUpToLevel25AndNeverAboveThree() {
        Faller f = new Faller(new Rows()).go();
        f.land(5);
        assertEquals(1, f.port.flags, "level 5: a firework, once they stand on the next ledge");
        assertEquals(3, f.drop.endless().hearts(), "three is the most");
        f.bonk();
        f.bonk();
        assertEquals(1, f.drop.endless().hearts());
        f.land(5);
        assertEquals(2, f.drop.endless().hearts(), "level 10 gives one back");
        f.land(15);
        assertEquals(3, f.drop.endless().hearts(), "and 15, and no more than three");
        f.bonk();
        f.land(5);
        assertEquals(31, f.level());
        assertEquals(2, f.drop.endless().hearts(), "after 25 none comes back");
        assertEquals(6, f.port.flags, "but 30 is a flag all the same");
    }

    @Test
    void past25TheRunGoesOnRoundOnTheSameClockAndNeverFinishes() {
        Faller f = new Faller(new Rows()).go();
        long started = f.run.progress.startNanos();
        f.land(25);
        assertEquals(26, f.level());
        assertEquals(10, f.drop.level(), "shaft 11");
        assertEquals(DropperLayout.stand(f.run.course, 10)[0], f.port.lastTeleport()[0], 1e-9, "on its ledge");
        f.land(15);
        assertEquals(41, f.level());
        assertEquals(10, f.drop.level(), "and shaft 11 again");
        f.land(3);
        assertEquals(44, f.level());
        assertEquals(started, f.run.progress.startNanos(), "one clock from Go");
        assertEquals(List.of(), f.port.finishes, "Time Trials' finish is never called");
        assertTrue(f.run.running());
        assertEquals(44L, f.rows.rows.get("best:all"));
        assertEquals(44L, f.rows.rows.get("deep"));
    }

    @Test
    void afterTheLastHeartTheyFallOnFromTheSameLedgeAndOnlyTheDeepestStillRises() {
        Faller f = new Faller(new Rows()).go();
        f.land(11);
        f.bonk();
        f.bonk();
        f.bonk();
        EndlessDrop e = f.drop.endless();
        assertTrue(e.over());
        assertEquals(DropperText.overTitle(12) + "|" + DropperText.NEW_BEST, f.lastTitle(),
                "how deep, and a new best: the very number the bar shows, never one less");
        assertEquals(12, f.level(), "still on level 12's ledge");
        assertEquals(12, e.reached());
        assertEquals(DropperLayout.stand(f.run.course, 11)[0], f.port.lastTeleport()[0], 1e-9);
        assertEquals(DropperRun.Kit.AGAIN, f.lastKit(), "Back to the ledge, and further on the flags and New go!");
        assertEquals(List.of(11, 6), f.port.offered);
        f.bonk();
        f.land(4);
        assertEquals(16, f.level(), "nothing else changes: bonk or land, it goes on");
        assertEquals(12L, f.rows.rows.get("best:all"), "the go is over: its number stands");
        assertEquals(12L, f.rows.rows.get("best:7:38"));
        assertEquals(16L, f.rows.rows.get("deep"), "the deepest rises for fun");
        assertEquals(1, f.port.titles.stream().filter(t -> t.contains(DropperText.NEW_BEST)).count(), "told once");
        assertFalse(f.port.titles.toString().toLowerCase().contains("lost"), "nobody is ever told they lost");
        assertEquals(16, e.flag(), "and moves their flag");
        f.tick(f.ledge(), false);
        assertEquals(List.of(16, 11, 6), f.port.offered, "which the hotbar offers at once");
    }

    @Test
    void newGoStartsAtTheTopAtOnceAndAnotherBestIsOnlyABetterOne() {
        Faller f = new Faller(new Rows()).go();
        f.land(3);
        f.bonk();
        f.bonk();
        f.bonk();
        assertEquals(DropperRun.Kit.AGAIN, f.lastKit(), "no flag yet: only New go!");
        assertEquals(List.of(), f.port.offered);
        f.drop.again(f.port, 1);
        assertEquals(4, f.level(), "a click still on its way throws nobody to the top");
        f.port.tick += DropperRun.AGAIN_AFTER;
        f.drop.again(f.port, 6);
        assertEquals(4, f.level(), "nor one on a flag they don't have");
        f.drop.again(f.port, 1);
        for (int i = 0; i < 5 && f.drop.hopping(); i++) {
            f.tick(null, false);
        }
        assertEquals(1, f.level());
        assertEquals(3, f.drop.endless().hearts());
        assertEquals(DropperRun.Kit.ENDLESS, f.lastKit());
        assertEquals(100, f.port.lastTeleport()[1], 1e-9);
        assertEquals(10.5, f.port.lastTeleport()[0], 1e-9, "level 1's ledge, with no 3-2-1");
        int writes = f.rows.writes.size();
        f.land(2);
        assertEquals(writes, f.rows.writes.size(), "nothing beaten, nothing written");
        f.bonk();
        f.bonk();
        f.bonk();
        assertEquals(DropperText.overTitle(3) + "|" + DropperText.OVER_SUBTITLE, f.lastTitle(), "no new best this time");
        f.port.tick += 100;
        f.drop.again(f.port, 1);
        for (int i = 0; i < 5 && f.drop.hopping(); i++) {
            f.tick(null, false);
        }
        f.land(4);
        assertEquals(5L, f.rows.rows.get("best:all"), "and this one is");
    }

    @Test
    void someoneWithAFlagIsAskedAndAGoFromItNeverCountsForTheBest() {
        Rows rows = new Rows();
        rows.rows.put("deep", 12L);
        rows.rows.put("best:all", 7L);
        Faller f = new Faller(rows);
        assertEquals(DropperRun.Stage.OFFER, f.drop.stage(), "the 3-2-1 waits for the pick");
        assertEquals(List.of(DropperRun.Kit.WHERE), f.port.kits);
        assertEquals(List.of(11, 6), f.port.offered, "both flags they have reached");
        f.drop.again(f.port, 11);
        assertEquals(TimeTrials.COUNTDOWN_TICKS + 1, f.run.countdown, "then a whole 3-2-1");
        assertEquals(11, f.level(), "on level 11's ledge");
        assertEquals(DropperLayout.stand(f.run.course, 10)[0], f.drop.startPoint().x(), 1e-9, "where the count holds them");
        f.go();
        assertEquals(20, f.run.progress.reachedTargets(), "everything up to that ledge is behind them");
        f.land(5);
        assertEquals(16, f.level());
        assertEquals(List.of("deep=13", "deep=14", "deep=15", "deep=16"), rows.writes, "only the deepest, and only once it rises");
        assertEquals(List.of(11, 12, 13, 14, 15), f.port.shares, "a share is a landing, however they got there");
    }

    @Test
    void theTopAndAnEarlierFlagCanBePickedToo() {
        Rows rows = new Rows();
        rows.rows.put("deep", 12L);
        Faller f = new Faller(rows);
        f.drop.again(f.port, 1);
        assertEquals(1, f.level());
        assertEquals(0, f.port.teleports.size(), "they stand there already");
        f.go().land();
        assertEquals(2L, rows.rows.get("best:all"));

        Faller six = new Faller(rows);
        six.drop.again(six.port, 6);
        assertEquals(6, six.level(), "the flag before the deepest: easier levels are never gone");
        six.go().land();
        assertEquals(12L, rows.rows.get("deep"), "and nothing sinks");
    }

    /** One hotbar: what lies in each slot, by its kit action. */
    private static final class Hotbar implements com.dierks.homecraft.games.world.KitItems.Slots<String> {
        final String[] slots = new String[41];

        @Override
        public String get(int slot) {
            return slots[slot];
        }

        @Override
        public void set(int slot, String item) {
            slots[slot] = item;
        }

        @Override
        public int firstEmpty() {
            for (int i = 0; i < 36; i++) {
                if (slots[i] == null) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public boolean empty(String item) {
            return item == null;
        }

        @Override
        public boolean kit(String item) {
            return !item.startsWith("mine");
        }
    }

    @Test
    void whenTheHeartsAreGoneTheItemInHandIsStillTheLedgeAndANewGoHasToBeReachedFor() {
        Hotbar bar = new Hotbar();
        DropperHooks.kit(bar, DropperRun.Kit.ENDLESS, List.of(), a -> a);
        assertEquals(DropperHooks.LEDGE_ITEM, bar.slots[0]);
        bar.slots[4] = "mine: a Mini that arrived meanwhile";
        DropperHooks.kit(bar, DropperRun.Kit.AGAIN, List.of(16, 11, 6), a -> a);
        assertEquals(DropperHooks.LEDGE_FREE_ITEM, bar.slots[0], "the same click as all game: back to the ledge, free");
        assertEquals("mine: a Mini that arrived meanwhile", bar.slots[1], "theirs moves aside");
        assertNull(bar.slots[2]);
        assertEquals(List.of("dropper_flag_16", "dropper_flag_11", "dropper_flag_6", DropperRun.NEW_GO_ACTION),
                List.of(bar.slots[3], bar.slots[4], bar.slots[5], bar.slots[6]), "the flags before the top");
        assertEquals(DropperHooks.LEAVE_ACTION, bar.slots[8]);
        DropperHooks.kit(bar, DropperRun.Kit.ENDLESS, List.of(), a -> a);
        assertNull(bar.slots[3], "a new go: they are gone again");
        assertNull(bar.slots[6]);
        assertEquals("mine: a Mini that arrived meanwhile", bar.slots[1]);
        DropperHooks.kit(bar, DropperRun.Kit.FUN, List.of(), a -> a);
        assertEquals(DropperHooks.LEDGE_FREE_ITEM, bar.slots[0], "behind the leader too there is a way back up");
        DropperHooks.kit(bar, DropperRun.Kit.WHERE, List.of(6), a -> a);
        assertEquals("dropper_flag_6", bar.slots[0], "before a go the flag comes first");
        assertEquals(16, DropperHooks.flagLevel("dropper_flag_16"));
        assertEquals(0, DropperHooks.flagLevel("dropper_flag_x"));
        assertEquals(0, DropperHooks.flagLevel(DropperRun.NEW_GO_ACTION));
    }

    @Test
    void aHabitOfClickingNeverThrowsAChildOffTheLevelTheyAreOn() {
        Faller f = new Faller(new Rows()).go();
        f.land(8);
        f.bonk();
        f.bonk();
        f.bonk();
        assertEquals(DropperText.overTitle(9), f.lastTitle().split("\\|")[0]);
        for (int i = 0; i < 20; i++) {
            f.port.tick += 40;
            f.drop.bonk(f.port, DropperRules.Why.KIT); // the item in slot 0, over and over
        }
        assertEquals(9, f.level(), "still level 9");
        f.land();
        assertEquals(10, f.level(), "and on it goes");
    }

    @Test
    void aTestAndARunThatBrokeARuleWriteAndPayNothing() {
        Faller test = new Faller(new Rows(), true, null, UUID.randomUUID()).go();
        test.land(6);
        assertEquals(List.of(), test.port.shares);
        assertEquals(List.of(), test.rows.writes);
        assertTrue(test.drop.clockLine(0).contains("Test"));

        Faller flew = new Faller(new Rows()).go();
        flew.land(2);
        flew.run.voided = "flying";
        int writes = flew.rows.writes.size();
        flew.land(4);
        assertEquals(writes, flew.rows.writes.size(), "nothing after it");
        assertEquals(List.of(1, 2), flew.port.shares);
        assertTrue(flew.drop.clockLine(0).contains("won't count"), "and the bar says so");
    }

    @Test
    void leavingInMidFallGivesBackWhatTheRunTookOnce() {
        for (int when = 0; when < 4; when++) {
            Faller f = new Faller(new Rows());
            if (when > 0) {
                f.go();
            }
            if (when == 2) {
                f.land(26); // round again
                f.tick(at(f.ledge().x() + 2, 80, 12.5), false); // and in the air
            }
            if (when == 3) {
                f.land();
                f.bonk();
                f.bonk();
                f.bonk(); // the hearts are gone, falling for fun
            }
            f.drop.end(f.port);
            f.drop.end(f.port);
            assertTrue(f.port.collidable && !f.port.onTeam, "case " + when + ": can be pushed again");
            assertEquals(List.of(true, false), f.port.noPushCalls, "case " + when + ": on once, off once");
        }
    }

    @Test
    void onlyTheEndlessCourseIsOne() {
        assertFalse(EndlessScores.is(DropperCourses.hand()));
        assertFalse(EndlessScores.is(course(3)), "one with no tag, whatever its id: only Fresh Courses' own");
        assertFalse(EndlessScores.is((Course) null));
        assertNull(DropperRun.start(new TrialRun(UUID.randomUUID(), DropperCourses.hand(), false, 1),
                new DropperRunTest.FakePort(new TrialRun(UUID.randomUUID(), DropperCourses.hand(), false, 1)), false)
                .endless());
        assertNotNull(new Faller(new Rows()).drop.endless());
    }
}
