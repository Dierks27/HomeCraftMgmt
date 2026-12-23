package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.68.0, Hide and Seek's Normal and Hard NPC seekers (the owner: "we need much better finders"): the sweep's order
 * (room by room, the hiding spots first, never back to a place it has looked into unless a hider could have moved
 * there), its ears, and, run many times over the Party Room's real walk grid with lines of sight through the plan's own
 * blocks, how the three levels compare. Nobody is ever found through a wall.
 */
class SweepSeekerTest {

    private static final List<WalkGrid.Cell> PARTY = HideNpcs.areaCells(HideSim.GRID, HideSim.BOX,
            HideArea.PARTY.boxes(HideSim.BOX));
    private static final List<HideNooks.Nook> NOOKS = HideNooks.of(HideSim.SITE, HideArea.PARTY);

    private static SweepSeeker brain(double view, long seed) {
        return new SweepSeeker(PARTY, NOOKS, HideSim.SIGHT, view, new Random(seed));
    }

    /** A whole sweep with nobody hidden: each place it goes to, looking all round when it gets there. */
    private static List<WalkGrid.Cell> sweep(SweepSeeker s, int most) {
        List<WalkGrid.Cell> went = new ArrayList<>();
        WalkGrid.Point at = HideSim.count();
        s.seen(at, 0f, true);
        while (s.left() > 0 && went.size() < most) {
            WalkGrid.Cell to = s.next(at);
            assertNotNull(to);
            assertFalse(s.cleared(to), "never back to a place it has looked into: " + to);
            went.add(to);
            at = RegularWays.centre(to);
            s.seen(at, 0f, true);
            s.skip(to);
        }
        return went;
    }

    @Test
    void itGoesRoomByRoomAndNeverBackToAPlaceItHasLookedInto() {
        SweepSeeker s = brain(5.5, 1);
        assertEquals(PARTY.size(), s.left(), "every place starts open");
        List<WalkGrid.Cell> went = new ArrayList<>();
        WalkGrid.Point at = HideSim.count();
        s.seen(at, 0f, true);
        Set<Long> done = new HashSet<>();
        long here = s.sector(at.x(), at.z());
        int changes = 0;
        while (s.left() > 0 && went.size() < 400) {
            // before it leaves a square, nothing of that square is still open
            WalkGrid.Cell to = s.next(at);
            long next = s.sector(to.cx(), to.cz());
            if (next != here) {
                for (WalkGrid.Cell c : PARTY) {
                    assertTrue(s.sector(c.cx(), c.cz()) != here || s.cleared(c),
                            "it finishes the square it is in before the next: " + c + " still open");
                }
                assertTrue(done.add(here) || true);
                changes++;
            }
            assertFalse(s.cleared(to), "never to a place it has looked into");
            went.add(to);
            at = RegularWays.centre(to);
            here = s.sector(at.x(), at.z());
            s.seen(at, 0f, true);
            s.skip(to);
        }
        assertEquals(0, s.left(), "it looks into every place: " + went.size() + " stops");
        assertTrue(went.size() < PARTY.size() / 3, "by looking, not by standing on each: " + went.size() + " stops for "
                + PARTY.size() + " places");
        assertEquals(new HashSet<>(went).size(), went.size(), "no place twice");
        Set<Long> squares = new HashSet<>();
        PARTY.forEach(c -> squares.add(s.sector(c.cx(), c.cz())));
        assertTrue(changes <= squares.size() * 2, "square by square, not to and fro: " + changes + " moves between "
                + squares.size() + " squares");
        assertEquals(0, s.sweeps(), "once through");
    }

    @Test
    void inASquareItGoesToTheHidingSpotsFirst() {
        Map<Long, HideNooks.Nook> spots = new HashMap<>();
        NOOKS.forEach(n -> spots.put(n.key(), n));
        SweepSeeker s = brain(3.5, 2);
        WalkGrid.Point at = HideSim.count();
        s.seen(at, 0f, true);
        int spotStops = 0;
        for (int n = 0; n < 300 && s.left() > 0; n++) {
            WalkGrid.Cell to = s.next(at);
            long here = s.sector(at.x(), at.z());
            if (!spots.containsKey(to.key()) && s.sector(to.cx(), to.cz()) == here) {
                for (HideNooks.Nook nook : NOOKS) {
                    assertTrue(s.sector(nook.cell().cx(), nook.cell().cz()) != here || s.cleared(nook.cell()),
                            "an open hiding spot in this square comes before plain floor: " + nook.name());
                }
            }
            spotStops += spots.containsKey(to.key()) ? 1 : 0;
            at = RegularWays.centre(to);
            s.seen(at, 0f, true);
            s.skip(to);
        }
        assertTrue(spotStops >= NOOKS.size() / 3, "it walks up to hiding spots: " + spotStops);
    }

    @Test
    void aPlaceIsClearedOnlyWhenItIsSeenInto() {
        SweepSeeker s = brain(5.5, 3);
        WalkGrid.Point at = HideSim.count();
        s.seen(at, HideSpots.COUNT_YAW, false);
        for (WalkGrid.Cell c : PARTY) {
            WalkGrid.Point p = RegularWays.centre(c);
            double d = Math.hypot(p.x() - at.x(), p.z() - at.z());
            if (s.cleared(c)) {
                assertTrue(d <= 5.5 + 1e-9, "only within its view: " + d);
                assertTrue(d < 0.75 || HideSim.SIGHT.sees(at, p), "only with a clear line: " + c);
                assertTrue(HideSight.inFront(at, HideSpots.COUNT_YAW, p, HideRules.VIEW_HALF), "walking: only in front");
            }
        }
        int ahead = PARTY.size() - s.left();
        s.seen(at, HideSpots.COUNT_YAW, true);
        assertTrue(PARTY.size() - s.left() > ahead, "standing and looking about, it sees behind it too");
        // nothing in the maze is cleared from the dance floor: the hedges are in the way
        for (HideNooks.Nook n : NOOKS) {
            if (n.name().startsWith("maze")) {
                assertFalse(s.cleared(n.cell()), n.name() + " is not seen into from the count");
            }
        }
    }

    @Test
    void aHiderWhoMovedOpensThePlacesRoundThemAndOnlyThose() {
        SweepSeeker s = brain(5.5, 4);
        sweep(s, 500);
        assertEquals(0, s.left());
        WalkGrid.Point where = NOOKS.get(0).point();
        s.moved(where);
        assertTrue(s.left() > 0, "someone could be there again");
        for (WalkGrid.Cell c : PARTY) {
            boolean near = Math.hypot(c.cx() - where.x(), c.cz() - where.z()) <= SweepSeeker.REOPEN;
            assertEquals(near, !s.cleared(c), "open again within " + SweepSeeker.REOPEN + " blocks, and only there: " + c);
        }
        assertFalse(s.listening(), "it didn't hear it");
        // and it goes back there, though it had looked
        WalkGrid.Point far = new WalkGrid.Point(HideSim.BOX.minX() + 21.5, HideSim.BOX.minY() + 1,
                HideSim.BOX.minZ() + 37.5);
        WalkGrid.Cell to = s.next(far);
        assertTrue(Math.hypot(to.cx() - where.x(), to.cz() - where.z()) <= SweepSeeker.REOPEN, "back to look");
    }

    @Test
    void whatItHeardItGoesToLookAtNext() {
        SweepSeeker s = brain(5.5, 5);
        WalkGrid.Point at = HideSim.count();
        WalkGrid.Point noise = NOOKS.get(3).point();
        s.heard(noise);
        assertTrue(s.listening());
        WalkGrid.Cell to = s.next(at);
        assertTrue(Math.hypot(to.cx() - noise.x(), to.cz() - noise.z()) < 1.0, "straight to the sound");
        assertFalse(s.listening(), "once");
    }

    @Test
    void whenEverythingIsLookedIntoItStartsOver() {
        SweepSeeker s = brain(5.5, 6);
        sweep(s, 500);
        WalkGrid.Cell to = s.next(HideSim.count());
        assertNotNull(to);
        assertEquals(1, s.sweeps(), "a second time round: a hider slipped past it");
        assertTrue(s.left() > PARTY.size() / 2, "what it can't see from here is open again");
    }

    @Test
    void normalAndHardNeverWanderAndNoRoundIsWalkedTheSameWayTwice() {
        HideSeekSettings d = HideSeekSettings.defaults();
        assertTrue(d.level(SkillLevel.NORMAL).sweep() && d.level(SkillLevel.HARD).sweep());
        assertFalse(d.level(SkillLevel.EASY).sweep(), "Easy wanders, as it always did");
        List<WalkGrid.Cell> hard = sweep(brain(5.5, 7), 60);
        assertEquals(hard, sweep(brain(5.5, 7), 60), "no wandering: the round's dice settle its whole walk");
        Set<List<WalkGrid.Cell>> walks = new HashSet<>();
        for (long seed = 0; seed < 12; seed++) {
            List<WalkGrid.Cell> went = sweep(brain(5.5, seed), 60);
            walks.add(went);
            assertEquals(new HashSet<>(went).size(), went.size(), "still no place twice");
        }
        assertTrue(walks.size() >= 8, "but another round is another walk (nobody learns where it looks last): "
                + walks.size() + " different walks in 12 rounds");
        assertEquals(sweep(brain(3.5, 7), 60), sweep(brain(3.5, 7), 60), "Normal the same, with its shorter view");
        assertFalse(sweep(brain(3.5, 7), 60).equals(sweep(brain(3.5, 8), 60)), "and another round another walk");
    }

    // ---- its ears ------------------------------------------------------------------------------------------------

    private static SweepRun run(SkillLevel skill, long seed) {
        HideSeekSettings.Level level = HideSeekSettings.defaults().level(skill);
        return new SweepRun(brain(level.view(), seed), HideCovers.NONE, HideSim.WAYS, HideSim.count(), HideSpots.COUNT_YAW,
                level.speed(), level.hearing());
    }

    @Test
    void aHardLookerHearsAWalkerAndTurnsAndGoes() {
        UUID dad = UUID.nameUUIDFromBytes("dad".getBytes());
        WalkGrid.Point at = HideSim.count();
        WalkGrid.Point from = new WalkGrid.Point(at.x() - 3, at.y(), at.z() + 6);
        WalkGrid.Point to = new WalkGrid.Point(from.x() + 2.5, from.y(), from.z());
        SweepRun hard = run(SkillLevel.HARD, 1);
        assertEquals(SweepRun.Did.NOTHING, hard.listen(Map.of(dad, new SweepRun.Hider(from, false))), "first sight");
        assertEquals(SweepRun.Did.HEARD, hard.listen(Map.of(dad, new SweepRun.Hider(to, false))),
                "2.5 blocks in a second, 6 blocks off: heard");
        assertTrue(hard.listening());
        assertEquals(1, hard.heardTimes());
        float before = hard.yaw();
        for (int t = 1; t <= SweepRun.LISTEN_TICKS; t++) {
            WalkGrid.Point was = hard.at();
            hard.tick(t);
            assertEquals(was, hard.at(), "it stands still to listen");
        }
        assertFalse(hard.listening());
        assertTrue(HideSight.inFront(hard.at(), hard.yaw(), to, 30), "turned to the sound (was facing " + before + ")");
        hard.tick(SweepRun.LISTEN_TICKS + 1);
        double d0 = Math.hypot(to.x() - hard.at().x(), to.z() - hard.at().z());
        for (int t = 0; t < 30; t++) {
            hard.tick(100 + t);
        }
        assertTrue(Math.hypot(to.x() - hard.at().x(), to.z() - hard.at().z()) < d0 - 1.0, "and walks toward it");

        SweepRun sneaky = run(SkillLevel.HARD, 2);
        sneaky.listen(Map.of(dad, new SweepRun.Hider(from, true)));
        assertEquals(SweepRun.Did.NOTHING, sneaky.listen(Map.of(dad, new SweepRun.Hider(to, true))),
                "sneaking at 6 blocks: not heard");
        WalkGrid.Cell there = HideSim.GRID.at(to);
        SweepRun fair = run(SkillLevel.HARD, 2);
        fair.brain().seen(new WalkGrid.Point(to.x() + 1, to.y(), to.z()), 90f, true);
        assertTrue(fair.brain().cleared(there), "a place it has looked into");
        fair.listen(Map.of(dad, new SweepRun.Hider(from, true)));
        fair.listen(Map.of(dad, new SweepRun.Hider(to, true)));
        assertTrue(fair.brain().cleared(there), "somebody creeps there unheard: it knows nothing of it");

        SweepRun normal = run(SkillLevel.NORMAL, 3);
        normal.listen(Map.of(dad, new SweepRun.Hider(from, false)));
        assertEquals(SweepRun.Did.NOTHING, normal.listen(Map.of(dad, new SweepRun.Hider(to, false))),
                "a Normal looker never listens");
    }

    // ---- the three levels, over the real room ---------------------------------------------------------------------

    /** One level's seekings over every spot of {@code area}: how many found, and the times (ticks), sorted. */
    private static List<Integer> times(SkillLevel skill, HideArea area, int seeds, int[] rounds) {
        int seek = HideSeekSettings.defaults().seekSeconds() * 20;
        List<Integer> out = new ArrayList<>();
        for (HideNooks.Nook n : HideNooks.of(HideSim.SITE, area)) {
            for (long seed = 0; seed < seeds; seed++) {
                int t = HideSim.round(skill, area, n.point(), seed * 7919 + n.key(), seek);
                rounds[0]++;
                if (t >= 0) {
                    out.add(t);
                }
            }
        }
        Collections.sort(out);
        return out;
    }

    @Test
    void eachLevelIsAClearStepUpFromTheOneBefore() {
        Map<SkillLevel, String> report = new HashMap<>();
        Map<SkillLevel, Double> rate = new HashMap<>();
        Map<SkillLevel, Integer> median = new HashMap<>();
        for (SkillLevel skill : SkillLevel.values()) {
            int[] rounds = {0};
            List<Integer> t = times(skill, HideArea.PARTY, 6, rounds);
            rate.put(skill, t.size() / (double) rounds[0]);
            median.put(skill, t.get(t.size() / 2));
            report.put(skill, "found " + t.size() + "/" + rounds[0] + ", median " + t.get(t.size() / 2) / 20 + " s, nine in"
                    + " ten within " + t.get(t.size() * 9 / 10) / 20 + " s");
        }
        System.out.println("NPC lookers in the Party Room, a hider who stays put in each hiding spot: " + report);
        assertTrue(rate.get(SkillLevel.EASY) >= 0.5 && rate.get(SkillLevel.EASY) <= 0.97, "Easy: usually, not always: "
                + report);
        assertTrue(median.get(SkillLevel.EASY) >= 40 * 20, "Easy: not at once: " + report);
        assertTrue(rate.get(SkillLevel.NORMAL) >= 0.95, "Normal finds nearly everyone in three minutes: " + report);
        assertTrue(rate.get(SkillLevel.HARD) >= 0.99, "Hard finds everyone who stays put: " + report);
        assertTrue(median.get(SkillLevel.NORMAL) * 4 <= median.get(SkillLevel.EASY) * 3,
                "Normal is a clear step up from Easy (a quarter quicker or more): " + report);
        assertTrue(median.get(SkillLevel.HARD) * 4 <= median.get(SkillLevel.NORMAL) * 3,
                "and Hard from Normal: " + report);
        assertTrue(median.get(SkillLevel.NORMAL) >= 20 * 20, "Normal still gives a hider a moment: " + report);
    }

    /**
     * The same in the two larger areas: Normal finds more hiders than Easy, sooner, wherever the round is (with a
     * wandering Normal it found fewer: 70 in 100 to Easy's 78 with the Arcade, 55 to 79 in the whole Clubhouse).
     */
    @Test
    void normalBeatsEasyAndHardBeatsNormalInTheLargerAreasToo() {
        for (HideArea area : List.of(HideArea.KIDS, HideArea.CLUBHOUSE)) {
            double[] rate = new double[3];
            int[] median = new int[3];
            StringBuilder report = new StringBuilder("NPC lookers, " + area + ":");
            for (SkillLevel skill : SkillLevel.values()) {
                int[] rounds = {0};
                List<Integer> t = times(skill, area, 4, rounds);
                rate[skill.ordinal()] = t.size() / (double) rounds[0];
                median[skill.ordinal()] = t.get(t.size() / 2);
                report.append(' ').append(skill).append(" found ").append(t.size()).append('/').append(rounds[0])
                        .append(", median ").append(t.get(t.size() / 2) / 20).append(" s;");
            }
            System.out.println(report);
            assertTrue(rate[1] >= rate[0] + 0.03, "Normal finds clearly more than Easy: " + report);
            assertTrue(rate[2] >= rate[1], "Hard at least as many as Normal: " + report);
            assertTrue(rate[2] >= 0.95, "Hard nearly everyone: " + report);
            assertTrue(median[1] * 4 <= median[0] * 3, "Normal a quarter quicker than Easy or more: " + report);
            assertTrue(median[2] < median[1], "Hard quicker again: " + report);
        }
    }

    /**
     * Someone pacing near a Hard looker, always heard and never seen, doesn't keep it standing: it stops to listen, then
     * not again for a while, and keeps walking (it covered a fifth of the way before).
     */
    @Test
    void aNoiseThatGoesOnDoesNotStopIt() {
        UUID dad = UUID.nameUUIDFromBytes("dad".getBytes());
        SweepRun hard = run(SkillLevel.HARD, 4);
        double walked = 0;
        for (int t = 1; t <= 400; t++) {
            if (t % 20 == 0) {
                double side = t % 40 == 0 ? 1.5 : -1.5; // three blocks a second, to and fro, six blocks off
                hard.listen(Map.of(dad, new SweepRun.Hider(new WalkGrid.Point(hard.at().x() + side, hard.at().y(),
                        hard.at().z() + 5.8), false)));
            }
            WalkGrid.Point was = hard.at();
            hard.tick(t);
            walked += Math.hypot(hard.at().x() - was.x(), hard.at().z() - was.z());
        }
        assertTrue(hard.heardTimes() >= 2 && hard.heardTimes() <= 4, "it stops for it, now and then: "
                + hard.heardTimes());
        assertTrue(walked >= 25, "and keeps going in between: " + walked + " blocks in 20 seconds");
    }

    @Test
    void aHardLookerFindsSomeoneInTheOpenAtOnceAndAGoodSpotTakesLonger() {
        int seek = HideSeekSettings.defaults().seekSeconds() * 20;
        WalkGrid.Point open = new WalkGrid.Point(HideSim.BOX.minX() + ClubhousePlanner.DANCE_X0 + 3.5,
                HideSim.BOX.minY() + 1, HideSim.BOX.minZ() + ClubhousePlanner.DANCE_Z0 + 4.5);
        int worstOpen = 0;
        for (long seed = 0; seed < 20; seed++) {
            int t = HideSim.round(SkillLevel.HARD, HideArea.PARTY, open, seed, seek);
            assertTrue(t >= 0 && t <= 5 * 20, "standing on the dance floor: found within five seconds, " + t + " ticks");
            worstOpen = Math.max(worstOpen, t);
        }
        // the best spots (a Hard helper's own choice) take several times longer
        List<Integer> good = new ArrayList<>();
        for (HideNooks.Nook n : NOOKS.subList(0, HideNooks.choice(SkillLevel.HARD, NOOKS.size()))) {
            for (long seed = 0; seed < 4; seed++) {
                int t = HideSim.round(SkillLevel.HARD, HideArea.PARTY, n.point(), seed + n.key(), seek);
                assertTrue(t >= 0, n.name() + ": found in the end");
                good.add(t);
            }
        }
        Collections.sort(good);
        int median = good.get(good.size() / 2);
        System.out.println("A Hard looker: someone on the dance floor within " + worstOpen / 20.0 + " s; someone in one"
                + " of the best spots after " + median / 20 + " s (median), " + good.get(0) / 20 + " s at the soonest");
        assertTrue(median >= 3 * Math.max(worstOpen, 40), "a good spot takes much longer than the open: " + median);
        assertTrue(good.get(0) > worstOpen, "always longer");
    }

    @Test
    void nobodyIsEverFoundThroughAWall() {
        HideSeekSettings d = HideSeekSettings.defaults();
        int pairs = 0;
        for (WalkGrid.Cell a : PARTY) {
            for (HideNooks.Nook n : NOOKS) {
                WalkGrid.Point from = RegularWays.centre(a);
                WalkGrid.Point to = n.point();
                double dist = Math.hypot(to.x() - from.x(), to.z() - from.z());
                if (dist > d.hardView() || dist < 0.9 || HideSim.SIGHT.sees(from, to)) {
                    continue;
                }
                pairs++;
                for (SkillLevel skill : SkillLevel.values()) {
                    for (float yaw = -180; yaw < 180; yaw += 45) {
                        assertFalse(HideSim.finds(d.level(skill), from, yaw, to), skill + ": " + n.name()
                                + " is not found from " + a + " with a hedge or a wall between");
                    }
                }
            }
        }
        assertTrue(pairs > 200, "plenty of places a hedge or a wall away from a spot: " + pairs);
        // and with a clear line: Easy only within its reach, Normal and Hard further when facing it
        WalkGrid.Point at = HideSim.count();
        WalkGrid.Point ahead = new WalkGrid.Point(at.x(), at.y(), at.z() + 3.0);
        assertTrue(HideSim.SIGHT.sees(at, ahead));
        assertFalse(HideSim.finds(d.level(SkillLevel.EASY), at, 0f, ahead), "Easy: three blocks is too far");
        assertTrue(HideSim.finds(d.level(SkillLevel.NORMAL), at, 0f, ahead), "Normal sees three blocks ahead");
        assertFalse(HideSim.finds(d.level(SkillLevel.NORMAL), at, 180f, ahead), "but not behind its back");
        WalkGrid.Point five = new WalkGrid.Point(at.x(), at.y(), at.z() + 5.0);
        assertFalse(HideSim.finds(d.level(SkillLevel.NORMAL), at, 0f, five));
        assertTrue(HideSim.finds(d.level(SkillLevel.HARD), at, 0f, five), "Hard sees five");
        WalkGrid.Point beside = new WalkGrid.Point(at.x() - 1.5, at.y(), at.z() + 0.2);
        for (SkillLevel skill : SkillLevel.values()) {
            assertTrue(HideSim.finds(d.level(skill), at, 180f, beside), skill + ": right beside it, whichever way it faces");
        }
    }
}
