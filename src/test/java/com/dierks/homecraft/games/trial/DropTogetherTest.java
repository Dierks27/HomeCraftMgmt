package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.dropper.DropMarks;
import com.dierks.homecraft.games.gen.dropper.DropRules;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Dropper's group mode (0.68.0): {@link DropTogether}'s rules, and two real {@link DropperRun}s dropping the
 * hand-built three-level Dropper together through {@link DropperRunTest.FakePort}, with no server. One 3-2-1 for
 * all; whoever splashes waits in the pool; the level is done when everyone has landed or the gentle wait is over;
 * someone who hasn't landed by then is carried along, never left behind, never told off in red, and never counted.
 */
class DropTogetherTest {

    private static final UUID DAD = new UUID(0, 1);
    private static final UUID LILAH = new UUID(0, 2);
    private static final long TICK = 50_000_000L;
    /** 20 seconds, as shipped. */
    private static final long WAIT = 400;

    private static DropTogether drop(UUID... who) {
        Map<UUID, String> names = new LinkedHashMap<>();
        for (UUID id : who) {
            names.put(id, id.equals(DAD) ? "Dad" : "Lilah");
        }
        return new DropTogether(7, "drop", "The Dropper", 3, names, WAIT);
    }

    // ---- the rules -------------------------------------------------------------------------------------

    @Test
    void the321BeginsForEveryoneOnTheTickTheLastOneArrives() {
        DropTogether d = drop(DAD, LILAH);
        assertFalse(d.go(DAD, 100), "Dad is on the ledge, Lilah is still on her way: he waits");
        assertFalse(d.go(DAD, 150));
        assertTrue(d.go(LILAH, 160), "she arrives: go");
        assertTrue(d.go(DAD, 160), "for both, on the same tick");
    }

    @Test
    void aStragglerNeverHoldsTheStartForLong() {
        DropTogether d = drop(DAD, LILAH);
        assertFalse(d.go(DAD, 100));
        assertFalse(d.go(DAD, 100 + DropTogether.ARRIVE_TICKS - 1));
        assertTrue(d.go(DAD, 100 + DropTogether.ARRIVE_TICKS), "ten seconds on, the drop starts without her");
        assertTrue(d.go(LILAH, 900), "and she starts when she gets there");
    }

    @Test
    void someoneWhoNeverComesIsNotWaitedFor() {
        DropTogether d = drop(DAD, LILAH);
        d.left(LILAH); // her entry was refused
        assertTrue(d.go(DAD, 100), "Dad drops alone, at once");
        d.finished(DAD, 30_000, true);
        assertTrue(d.over());
    }

    @Test
    void aLevelIsDoneWhenEveryoneHasLandedOrTheWaitIsOver() {
        DropTogether d = drop(DAD, LILAH);
        d.go(DAD, 0);
        d.go(LILAH, 0);
        assertFalse(d.released(0, 50), "nobody has landed");
        d.splashed(DAD, 0, 100);
        assertFalse(d.released(0, 101), "Dad waits in the pool for Lilah");
        assertEquals(List.of("Lilah"), d.waitingFor(0), "the pool says who for");
        assertEquals(20, d.secondsLeft(0, 100));
        d.splashed(LILAH, 0, 220);
        assertTrue(d.released(0, 220), "she landed: on they go, at once");
        assertTrue(d.released(0, 5_000), "and a level that is done stays done");

        d.splashed(DAD, 1, 400);
        assertFalse(d.released(1, 400 + WAIT - 1), "she gets the whole wait to land by herself");
        assertTrue(d.released(1, 400 + WAIT), "then the group moves on");
        assertFalse(d.landed(LILAH, 1), "she hasn't landed: she is carried");
        d.carried(LILAH, 1);
        assertTrue(d.landed(LILAH, 1));
        assertTrue(d.wasCarried(LILAH));
        assertFalse(d.wasCarried(DAD));
    }

    @Test
    void theWaitIsAboutSevenFallsHoweverDeepTheLevelIs() {
        for (Slots.Def slot : List.of(Slots.FRESH_DROPPER, Slots.DEEP_DROPPER, Slots.ENDLESS_DROPPER)) {
            List<DropRules.Level> kinds = DropRules.levels(slot.tierOrMix());
            Course c = marks(kinds);
            long[] waits = DropTogether.waits(c, 400);
            assertEquals(kinds.size(), waits.length);
            for (int i = 0; i < waits.length; i++) {
                DropRules.Level kind = kinds.get(i);
                assertTrue(waits[i] >= 400 && waits[i] <= 800, slot.name() + " " + kind + " waits " + waits[i]);
                assertTrue(waits[i] >= 6 * (kind.fallTicks() + 20), kind + ": at least six whole tries in " + waits[i]);
                assertEquals(Math.max(100, waits[i] / 4), DropTogether.waits(c, 100)[i], 1,
                        kind + ": an owner's shorter wait is shorter on every level");
            }
        }
        assertEquals(List.of(400L, 420L), java.util.Arrays.stream(DropTogether.waits(marks(List.of(
                DropRules.Level.MEDIUM, DropRules.Level.HARD)), 400)).boxed().toList(), "the short ones as they were");
        DropTogether d = DropTogether.endless(7, "e", "Endless", Map.of(DAD, "Dad"), new long[]{100, 200, 300});
        assertEquals(200, d.waitTicks(1));
        assertEquals(100, d.waitTicks(3), "level 4 is shaft 1 again: it waits as long");
    }

    /** A course with a level of each of {@code kinds}, by its marks alone. */
    private static Course marks(List<DropRules.Level> kinds) {
        List<Course.Mark> cps = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            if (i > 0) {
                cps.add(DropMarks.ledge(3.5 + 16 * i, 296, 3.5));
            }
            cps.add(DropMarks.pool(8 + 16 * i, 296 - kinds.get(i).drop(), 8, kinds.get(i).pool()));
        }
        return new Course("d", TrialKind.DROPPER, "Dropper", Tier.HARD, "games", new Course.Spot(3.5, 296, 3.5, 0, 30),
                cps.subList(0, cps.size() - 1), cps.get(cps.size() - 1), 100.0, 4, true, false, 1);
    }

    @Test
    void someoneWhoLeavesOrLogsOffIsNeverWaitedFor() {
        DropTogether d = drop(DAD, LILAH);
        d.go(DAD, 0);
        d.go(LILAH, 0);
        d.splashed(DAD, 0, 100);
        assertFalse(d.released(0, 110));
        d.left(LILAH);
        assertTrue(d.released(0, 111), "Dad goes on at once");
        assertFalse(d.over(), "and is still dropping");
        d.finished(DAD, 41_000, true);
        assertTrue(d.over());
    }

    @Test
    void theEndSaysWhoMadeItAndNeverScoldsTheOneWhoWasCarried() {
        DropTogether d = drop(DAD, LILAH);
        d.go(DAD, 0);
        d.go(LILAH, 0);
        d.carried(LILAH, 0);
        d.finished(DAD, 41_200, true);
        assertEquals(List.of("Lilah"), d.still(), "still waiting for her");
        d.finished(LILAH, 60_000, false);
        assertTrue(d.over());
        List<DropTogether.Line> lines = d.lines();
        assertEquals("Dad", lines.get(0).name(), "who landed every level comes first, by time");
        assertEquals("&fDad &70:41.2", DropTogether.chatLine(lines.get(0)));
        String hers = DropTogether.chatLine(lines.get(1));
        assertEquals("&fLilah &a- made it, with a little help", hers);
        assertFalse(hers.contains("&c"), "never red");
        assertFalse(hers.toLowerCase().contains("count"), "never said to not count");
    }

    @Test
    void theLeadersEndReleasesEveryLevel() {
        DropTogether d = drop(DAD, LILAH);
        d.go(DAD, 0);
        d.go(LILAH, 0);
        assertFalse(d.released(2, 10));
        d.endNow();
        assertTrue(d.endedEarly());
        assertTrue(d.released(0, 10));
        assertTrue(d.released(2, 10));
    }

    // ---- two real runs, dropping together ----------------------------------------------------------------

    private final Course course = DropperCourses.hand();

    private static final class Dropper {
        final TrialRun run;
        final DropperRunTest.FakePort port;
        DropperRun drop;

        Dropper(UUID id, Course course) {
            run = new TrialRun(id, course, false, TimeTrials.COUNTDOWN_TICKS + 1);
            port = new DropperRunTest.FakePort(run);
        }

        void start(DropTogether together) {
            run.together = together;
            drop = DropperRun.start(run, port, true, together);
            run.drop = drop;
        }

        void go() {
            run.progress = new Progress(run.course, run.course.start().point(), port.nanos);
            run.phase = TrialRun.Phase.RUNNING;
        }
    }

    /** One tick for every dropper: each moves to its own place (null: stays put), then each run ticks. */
    private static void step(List<Dropper> all, Map<Dropper, Point> to, Map<Dropper, Boolean> water) {
        for (Dropper d : all) {
            d.port.tick++;
            d.port.nanos += TICK;
            Point at = to.get(d);
            if (at != null && d.run.running()) {
                d.drop.moved(d.port, at, d.port.nanos);
            }
        }
        for (Dropper d : all) {
            d.drop.running(d.port, to.get(d), Boolean.TRUE.equals(water.get(d)));
        }
    }

    /** {@code who} falls from {@code top} to {@code bottom} at (x, z) while everyone else stands still. */
    private static void fall(List<Dropper> all, Dropper who, double x, double z, double top, double bottom) {
        Map<Dropper, Point> to = new java.util.HashMap<>();
        Map<Dropper, Boolean> water = new java.util.HashMap<>();
        to.put(who, at(x, top, z));
        step(all, to, water);
        double y = top;
        double vy = 0;
        int level = who.drop.level();
        while (y > bottom && who.run.running() && !who.drop.hopping() && who.drop.level() == level) {
            vy = (vy - 0.08) * 0.98;
            y = Math.max(bottom, y + vy);
            to.put(who, at(x, y, z));
            water.put(who, y < bottom + 3.5);
            step(all, to, water);
        }
    }

    private static void idle(List<Dropper> all, int ticks) {
        for (int i = 0; i < ticks; i++) {
            step(all, new java.util.HashMap<>(), new java.util.HashMap<>());
        }
    }

    private static Point at(double x, double y, double z) {
        return new Point(x, y, z);
    }

    @Test
    void aDropTogetherOffersNoPracticeDropAndGoesStraightToItsOne321() {
        Dropper dad = new Dropper(DAD, course);
        dad.start(drop(DAD, LILAH));
        assertEquals(DropperRun.Stage.TIMED, dad.drop.stage(), "no practice offer, though warm-ups are on");
        assertEquals(List.of(DropperRun.Kit.DROP), dad.port.kits);
        assertTrue(dad.port.titles.get(0).startsWith(DropperText.TOGETHER_TITLE), dad.port.titles.toString());
        assertTrue(dad.port.onTeam, "nobody pushes anybody in the shaft");
        assertTrue(dad.drop.waitsForGroup(dad.port), "he waits on the ledge until Lilah is there");
        assertEquals(DropperText.WAIT_START_BAR, dad.port.bars.get(0));
    }

    @Test
    void whoeverSplashesWaitsInThePoolAndBothHopToTheNextLedgeOnTheSameTick() {
        DropTogether together = drop(DAD, LILAH);
        Dropper dad = new Dropper(DAD, course);
        Dropper lilah = new Dropper(LILAH, course);
        List<Dropper> all = List.of(dad, lilah);
        dad.start(together);
        lilah.start(together);
        assertFalse(dad.drop.waitsForGroup(dad.port) && lilah.drop.waitsForGroup(lilah.port), "both here: go");
        assertFalse(dad.drop.waitsForGroup(dad.port));
        dad.go();
        lilah.go();

        fall(all, dad, 12.5, 12.5, 100, 66);
        assertEquals(1, dad.run.progress.reachedTargets(), "Dad splashed into pool 1");
        assertTrue(dad.drop.hopping(), "and is held there");
        int before = dad.port.teleports.size();
        idle(all, 60);
        assertEquals(before, dad.port.teleports.size(), "three seconds on he is still in the pool: no hop without her");
        assertEquals("&7Waiting for &fLilah", dad.drop.clockLine(dad.port.nanos), "his action bar says who for");
        assertEquals(DropperText.SPLASH_TITLE + "|" + DropperText.WAIT_SUBTITLE, dad.port.titles.get(dad.port.titles.size() - 1));

        fall(all, lilah, 12.5, 12.5, 100, 66);
        assertEquals(1, lilah.run.progress.reachedTargets(), "Lilah splashed too");
        idle(all, 3);
        assertEquals(before + 1, dad.port.teleports.size(), "now Dad hops");
        assertEquals(1, lilah.port.teleports.size(), "and so does Lilah");
        assertEquals(dad.port.lastTeleport()[0], lilah.port.lastTeleport()[0], 1e-9, "to the same ledge");
        assertEquals(1, dad.drop.level(), "level 2, together");
        assertEquals(1, lilah.drop.level());
        assertNull(dad.run.voided, "Dad's run still counts");
        assertNull(lilah.run.voided, "and so does hers: she landed it herself");
        assertFalse(lilah.drop.carried());
    }

    @Test
    void someoneWhoHasntLandedWhenTheWaitIsOverIsCarriedAlongAndNeverLeftBehind() {
        DropTogether together = drop(DAD, LILAH);
        Dropper dad = new Dropper(DAD, course);
        Dropper lilah = new Dropper(LILAH, course);
        List<Dropper> all = List.of(dad, lilah);
        dad.start(together);
        lilah.start(together);
        dad.drop.waitsForGroup(dad.port);
        lilah.drop.waitsForGroup(lilah.port);
        dad.go();
        lilah.go();
        // Lilah stands on the ledge (she is 4); Dad drops
        Map<Dropper, Point> stand = new java.util.HashMap<>();
        stand.put(lilah, at(10.5, 100, 10.5));
        step(all, stand, new java.util.HashMap<>());
        fall(all, dad, 12.5, 12.5, 100, 66);
        for (int i = 0; i < WAIT + 5; i++) {
            step(all, stand, new java.util.HashMap<>());
        }
        assertEquals(1, dad.drop.level(), "the wait is over: Dad is on level 2");
        assertEquals(1, lilah.drop.level(), "and so is Lilah: carried along");
        assertTrue(lilah.drop.carried());
        assertNull(lilah.run.voided, "nothing is wrong with her run, and her clock never says it won't count");
        assertFalse(lilah.drop.clockLine(lilah.port.nanos).contains("won't count"));
        FairPlay.Verdict good = new FairPlay.Verdict(FairPlay.Kind.COUNTED, null);
        assertEquals(DropperRun.CARRIED, DropperHooks.judged(lilah.run, good).reason(), "but it has no time");
        assertFalse(DropperHooks.judged(lilah.run, good).counts());
        assertEquals(good, DropperHooks.judged(dad.run, good), "Dad's has");
        FairPlay.Verdict flew = new FairPlay.Verdict(FairPlay.Kind.VOID, "flying");
        assertEquals(flew, DropperHooks.judged(lilah.run, flew), "and a run that broke a rule is that, carried or not");
        assertTrue(lilah.drop.helpedFinish(), "one of three levels: she can still finish it");
        assertFalse(dad.drop.helpedFinish(), "his is an ordinary one");
        assertTrue(lilah.port.titles.contains(DropperText.CARRY_TITLE + "|" + DropperText.CARRY_SUBTITLE),
                lilah.port.titles.toString());
        assertEquals(0, lilah.drop.bonks(), "being carried is never a bonk");
        assertEquals(dad.port.lastTeleport()[0], lilah.port.lastTeleport()[0], 1e-9, "the same ledge");
        assertNotEquals(DropperText.BONK_TITLE, lilah.port.titles.get(lilah.port.titles.size() - 1).split("\\|")[0]);
    }

    @Test
    void carriedPastTheLastPoolSheFinishesWithTheGroupAndReadsItKindly() {
        DropTogether together = new DropTogether(7, "drop", "The Dropper", 1, Map.of(DAD, "Dad", LILAH, "Lilah"), 40);
        // a one-level view of the rules: the last pool's wait over, she is carried past it, and that is her finish
        together.go(DAD, 0);
        together.go(LILAH, 0);
        together.splashed(DAD, 0, 10);
        together.finished(DAD, 20_000, true);
        assertTrue(together.released(0, 50));
        together.carried(LILAH, 0);
        together.finished(LILAH, 25_000, false);
        assertTrue(together.over(), "nobody is left in the shaft");
        assertTrue(DropperText.HELPED.startsWith("&a"), "her line is green");
        assertFalse(DropperText.HELPED.contains("didn't count"));
        assertFalse(DropperText.HELPED_TITLE.contains("&c"));
        assertTrue(DropperText.HELPED_STAR.startsWith("&a") && DropperText.HELPED_STAR.contains("a star"));
    }

    @Test
    void theResultsOfAFinishWithHelpAreNeverARedDidntCount() {
        assertTrue(result(false, DropperRun.CARRIED).helped());
        assertFalse(result(false, "flying").helped(), "a run that broke a rule still says so");
        assertFalse(result(true, null).helped());
    }

    private static TimeTrials.Result result(boolean counted, String reason) {
        return new TimeTrials.Result("fresh_dropper", "Dropper", 60_000, counted, false, reason, false, false, null, 0, null,
                3);
    }

    @Test
    void aRunThatEndsAnyOtherWayIsNeverWaitedFor() {
        DropTogether together = drop(DAD, LILAH);
        Dropper dad = new Dropper(DAD, course);
        Dropper lilah = new Dropper(LILAH, course);
        List<Dropper> all = new ArrayList<>(List.of(dad, lilah));
        dad.start(together);
        lilah.start(together);
        dad.drop.waitsForGroup(dad.port);
        lilah.drop.waitsForGroup(lilah.port);
        dad.go();
        lilah.go();
        fall(all, dad, 12.5, 12.5, 100, 66);
        lilah.drop.end(lilah.port); // Leave game, a quit, the session ending
        assertFalse(lilah.port.onTeam, "off the no-push team as ever");
        all.remove(lilah);
        idle(all, 3);
        assertEquals(1, dad.drop.level(), "Dad goes on at once");
    }
}
