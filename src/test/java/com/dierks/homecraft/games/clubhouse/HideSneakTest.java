package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.66.0, a helper hiding sneaks to another spot (Normal once a round, Hard twice): only when a looker has come close
 * and has no line to it, only to a spot it can reach unseen, and never a step while anyone could see it; read over the
 * Party Room's real walk grid with lines of sight through the plan's own blocks.
 */
class HideSneakTest {

    private static final List<HideNooks.Nook> NOOKS = HideNooks.of(HideSim.SITE, HideArea.PARTY);
    private static final List<WalkGrid.Cell> CELLS = HideNpcs.areaCells(HideSim.GRID, HideSim.BOX,
            HideArea.PARTY.boxes(HideSim.BOX));
    private static final long LONG_AGO = Long.MAX_VALUE;

    @Test
    void itSneaksOnlyWithALookerCloseAndNoLineToIt() {
        assertTrue(HideRules.sneakNow(false, 5.0, 0, 2, LONG_AGO, 20_000), "a looker five blocks off, unseen: now");
        assertFalse(HideRules.sneakNow(true, 5.0, 0, 2, LONG_AGO, 20_000), "never when a looker has a line to it");
        assertFalse(HideRules.sneakNow(false, HideRules.SNEAK_NEAR + 0.1, 0, 2, LONG_AGO, 20_000),
                "nobody near: it stays put");
        assertFalse(HideRules.sneakNow(false, HideRules.SNEAK_MIN - 0.1, 0, 2, LONG_AGO, 20_000),
                "a looker right beside it: too near to risk it");
        assertTrue(HideRules.sneakNow(false, HideRules.SNEAK_NEAR, 0, 2, LONG_AGO, 20_000));
        assertTrue(HideRules.sneakNow(false, HideRules.SNEAK_MIN, 0, 2, LONG_AGO, 20_000));
        assertFalse(HideRules.sneakNow(false, 5.0, 0, 2, LONG_AGO, HideRules.SNEAK_AFTER_MS - 1),
                "not in the seeking's first seconds");
        assertTrue(HideRules.sneakNow(false, 5.0, 1, 2, HideRules.SNEAK_WAIT_MS, 60_000), "a second time, later");
        assertFalse(HideRules.sneakNow(false, 5.0, 1, 2, HideRules.SNEAK_WAIT_MS - 1, 60_000), "not so soon again");
        assertFalse(HideRules.sneakNow(false, 5.0, 2, 2, LONG_AGO, 120_000), "at most twice a round on Hard");
        assertFalse(HideRules.sneakNow(false, 5.0, 1, 1, LONG_AGO, 120_000), "once on Normal");
        assertFalse(HideRules.sneakNow(false, 5.0, 0, 0, LONG_AGO, 120_000), "never on Easy");
        HideSeekSettings d = HideSeekSettings.defaults();
        assertEquals(0, d.level(com.dierks.homecraft.games.SkillLevel.EASY).moves());
        assertEquals(1, d.level(com.dierks.homecraft.games.SkillLevel.NORMAL).moves());
        assertEquals(2, d.level(com.dierks.homecraft.games.SkillLevel.HARD).moves());
        assertTrue(HideRules.SNEAK_SPEED < HideRules.PERSON / 2, "a creep, not a run");
    }

    /** Every place in the room a looker could stand that is close to {@code n} with no line to it. */
    private static List<WalkGrid.Point> closeAndBlind(HideNooks.Nook n) {
        List<WalkGrid.Point> out = new ArrayList<>();
        for (WalkGrid.Cell c : CELLS) {
            WalkGrid.Point p = RegularWays.centre(c);
            double d = Math.hypot(p.x() - n.point().x(), p.z() - n.point().z());
            if (d >= HideRules.SNEAK_MIN && d <= HideRules.SNEAK_NEAR && !HideSim.SIGHT.sees(p, n.point())) {
                out.add(p);
            }
        }
        return out;
    }

    @Test
    void whereItGoesIsFarFreeAndReachedUnseen() {
        int plans = 0;
        int tried = 0;
        Random rng = new Random(11);
        for (HideNooks.Nook from : NOOKS) {
            List<WalkGrid.Point> lookers = closeAndBlind(from);
            for (int n = 0; n < 6 && !lookers.isEmpty(); n++) {
                WalkGrid.Point looker = lookers.get(rng.nextInt(lookers.size()));
                List<HideNooks.Nook> taken = List.of(from, NOOKS.get(rng.nextInt(NOOKS.size())));
                tried++;
                HideSneak.Plan plan = HideSneak.where(NOOKS, from.point(), taken, List.of(looker), HideSim.WAYS,
                        HideSim.SIGHT);
                if (plan == null) {
                    continue; // nowhere to go unseen from here: it stays
                }
                plans++;
                HideNooks.Nook to = plan.to();
                String what = from.name() + " -> " + to.name() + ", a looker at " + looker;
                assertTrue(Math.hypot(to.point().x() - from.point().x(), to.point().z() - from.point().z())
                        >= HideSneak.FAR, what + ": a new place, not the next corner");
                assertTrue(Math.hypot(to.point().x() - looker.x(), to.point().z() - looker.z()) >= HideSneak.FAR,
                        what + ": not at the looker's feet");
                assertTrue(Math.hypot(to.point().x() - looker.x(), to.point().z() - looker.z())
                        > Math.hypot(from.point().x() - looker.x(), from.point().z() - looker.z()),
                        what + ": away from the looker");
                for (HideNooks.Nook t : taken) {
                    assertFalse(t.key() == to.key(), what + ": nobody else's spot");
                }
                assertTrue(HideSneak.unseen(HideSim.SIGHT, plan.route(), List.of(looker)), what + ": unseen all the way");
                // and walked, tick by tick, with the looker standing where it is: never a step in its sight
                HideSneak.Walk walk = new HideSneak.Walk(plan.route(), 0f, HideSim.SIGHT);
                int ticks = 0;
                HideSneak.Walk.Did did = HideSneak.Walk.Did.STEPPED;
                while (did != HideSneak.Walk.Did.ARRIVED && did != HideSneak.Walk.Did.GAVE_UP && ticks++ < 4000) {
                    WalkGrid.Point was = walk.at();
                    did = walk.tick(List.of(looker), false);
                    if (!was.equals(walk.at())) {
                        assertFalse(HideSim.SIGHT.sees(looker, was) || HideSim.SIGHT.sees(looker, walk.at()),
                                what + ": seen moving at " + walk.at());
                        assertTrue(Math.hypot(walk.at().x() - was.x(), walk.at().z() - was.z())
                                <= HideRules.SNEAK_SPEED / 20 + 1e-9, "at a creep");
                        assertNotNull(HideSim.GRID.at(walk.at()), "on the walk grid");
                    }
                }
                assertEquals(to.cell(), HideSim.GRID.at(walk.at()), what + ": it gets there");
            }
        }
        System.out.println("Sneaking in the Party Room: a way found unseen for " + plans + " of " + tried
                + " hider-and-looker places");
        assertTrue(plans >= tried / 4, "often there is somewhere to go: " + plans + "/" + tried);
        assertTrue(plans < tried, "and sometimes there is not, and it stays");
        assertNull(HideSneak.where(NOOKS, NOOKS.get(0).point(), List.of(), List.of(), HideSim.WAYS, HideSim.SIGHT),
                "nobody looking: nothing to sneak from");
    }

    /**
     * A looker who walks about while a helper sneaks: whatever the looker does, the helper's body never moves on a tick
     * when the looker has a line to where it is or to where it would step.
     */
    @Test
    void itFreezesTheMomentAnyoneCouldSeeItAndNeverMovesInSight() {
        Random rng = new Random(5);
        int walks = 0;
        int froze = 0;
        int gaveUp = 0;
        for (HideNooks.Nook from : NOOKS) {
            List<WalkGrid.Point> starts = closeAndBlind(from);
            if (starts.isEmpty()) {
                continue;
            }
            WalkGrid.Point looker = starts.get(rng.nextInt(starts.size()));
            HideSneak.Plan plan = HideSneak.where(NOOKS, from.point(), List.of(from), List.of(looker), HideSim.WAYS,
                    HideSim.SIGHT);
            if (plan == null) {
                continue;
            }
            walks++;
            // the looker sets off to the helper's old spot (it had heard something) at a Hard looker's pace
            List<RegularWalk.Leg> chase = HideSim.WAYS.route(looker, from.point(), null);
            RegularWalk seeker = chase == null ? null : new RegularWalk(chase, 0f,
                    HideRules.perTick(HideSeekSettings.defaults().hardSpeed(), HideRules.SWEEP_MAX));
            HideSneak.Walk walk = new HideSneak.Walk(plan.route(), 0f, HideSim.SIGHT);
            HideSneak.Walk.Did did = HideSneak.Walk.Did.STEPPED;
            int ticks = 0;
            while (did != HideSneak.Walk.Did.ARRIVED && did != HideSneak.Walk.Did.GAVE_UP && ticks++ < 4000) {
                if (seeker != null && !seeker.done()) {
                    seeker.step();
                    looker = new WalkGrid.Point(seeker.x(), seeker.y(), seeker.z());
                }
                WalkGrid.Point was = walk.at();
                WalkGrid.Point eyes = looker;
                did = walk.tick(List.of(eyes), false);
                if (did == HideSneak.Walk.Did.FROZE) {
                    froze++;
                    assertEquals(was, walk.at(), "frozen: not a step");
                } else if (!was.equals(walk.at())) {
                    assertFalse(HideSim.SIGHT.sees(eyes, was), from.name() + ": it moved off a place in sight");
                    assertFalse(HideSim.SIGHT.sees(eyes, walk.at()), from.name() + ": it moved into sight");
                }
            }
            gaveUp += did == HideSneak.Walk.Did.GAVE_UP ? 1 : 0;
        }
        System.out.println("Sneaking with the looker on the move: " + walks + " sneaks, frozen for " + froze + " ticks"
                + " in all, " + gaveUp + " given up");
        assertTrue(walks >= 5, "enough sneaks to tell: " + walks);
        // a looker standing in its way: frozen until it gives up, and it never moved
        HideNooks.Nook from = NOOKS.get(0);
        WalkGrid.Point looker = closeAndBlind(from).get(0);
        HideSneak.Plan plan = null;
        for (WalkGrid.Point l : closeAndBlind(from)) {
            plan = HideSneak.where(NOOKS, from.point(), List.of(from), List.of(l), HideSim.WAYS, HideSim.SIGHT);
            if (plan != null) {
                looker = l;
                break;
            }
        }
        assertNotNull(plan, "a way from " + from.name());
        HideSneak.Walk stuck = new HideSneak.Walk(plan.route(), 0f, HideSim.SIGHT);
        WalkGrid.Point start = stuck.at();
        for (int t = 0; t < HideSneak.FROZEN_MAX; t++) {
            assertEquals(HideSneak.Walk.Did.FROZE, stuck.tick(List.of(looker), true), "the world says it is watched");
        }
        assertEquals(HideSneak.Walk.Did.GAVE_UP, stuck.tick(List.of(looker), true), "five seconds: it hides where it is");
        assertEquals(start, stuck.at(), "and it never moved");
    }

    @Test
    void aStepIsOnlyTakenWithNoLineToEitherEnd() {
        WalkGrid.Point looker = HideSim.count();
        WalkGrid.Point open = new WalkGrid.Point(looker.x(), looker.y(), looker.z() + 4);
        WalkGrid.Point hidden = NOOKS.get(0).point();
        assertTrue(HideSim.SIGHT.sees(looker, open));
        assertFalse(HideSim.SIGHT.sees(looker, hidden));
        assertFalse(HideSneak.mayStep(HideSim.SIGHT, open, hidden, List.of(looker)), "it is seen where it stands");
        assertFalse(HideSneak.mayStep(HideSim.SIGHT, hidden, open, List.of(looker)), "it would step into sight");
        assertTrue(HideSneak.mayStep(HideSim.SIGHT, hidden, hidden, List.of(looker)));
        assertTrue(HideSneak.mayStep(HideSim.SIGHT, open, open, List.of()), "nobody looking");
        assertTrue(HideSneak.seen(HideSim.SIGHT, open, List.of(NOOKS.get(1).point(), looker)), "any one looker is enough");
    }
}
