package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, Hide and Seek's NPC looker: slow, a look about at each place, more and more often near someone still hidden;
 * and, run many times over the Party Room's real walk grid with a ray between its eyes and the hider through the plan's
 * own blocks, a looker a little one can be found by, or not, in a fun way: seldom in the first half minute, usually
 * before the three minutes are up, never every time.
 */
class NpcSeekerTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.box();
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final WalkGrid GRID = WalkGrid.of(SITE.plan(), List.of());
    private static final Box MINI = ClubhousePlanner.miniWorld(BOX);

    @Test
    void itWarmsUpAsTheTimeGoes() {
        assertEquals(NpcSeeker.WARM_START_PCT / 100.0, NpcSeeker.warm(0), 1e-9);
        assertEquals(NpcSeeker.WARM_END_PCT / 100.0, NpcSeeker.warm(1), 1e-9);
        assertEquals(NpcSeeker.warm(1), NpcSeeker.warm(7), 1e-9);
        assertTrue(NpcSeeker.warm(0.5) > NpcSeeker.warm(0.25));
    }

    @Test
    void aLookNearSomeoneLandsNearThemNotOnThem() {
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(GRID, BOX, HideArea.PARTY.boxes(BOX));
        NpcSeeker s = new NpcSeeker(cells, new Random(3));
        for (HideSpots.Spot spot : HideSpots.of(BOX, HideArea.PARTY)) {
            WalkGrid.Point h = HideSpots.point(BOX, spot);
            for (int n = 0; n < 20; n++) {
                WalkGrid.Cell c = s.nearHider(h);
                assertNotNull(c);
                assertTrue(Math.hypot(c.cx() - h.x(), c.cz() - h.z()) <= NpcSeeker.NEAR_HIDER + 1e-9,
                        spot.name() + ": within " + NpcSeeker.NEAR_HIDER);
            }
        }
        WalkGrid.Point from = new WalkGrid.Point(BOX.minX() + 21.5, BOX.minY() + 1, BOX.minZ() + 37.5);
        int far = 0;
        for (int n = 0; n < 200; n++) {
            WalkGrid.Cell c = s.next(from, 0, List.of());
            if (Math.hypot(c.cx() - from.x(), c.cz() - from.z()) >= NpcSeeker.WANDER_MIN) {
                far++;
            }
        }
        assertTrue(far >= 195, "a wander goes somewhere else: " + far);
        assertTrue(s.lookTicks() >= NpcSeeker.LOOK_TICKS && s.lookTicks() <= NpcSeeker.LOOK_TICKS
                + NpcSeeker.LOOK_MORE);
    }

    /** One simulated round: the tick it found the hider at {@code spot}, or -1. */
    private static int round(NpcSeeker brain, RegularWays ways, WalkGrid.Point hider, boolean crouched, long seed,
                             int seekTicks, double reach) {
        ClubhouseSite.Spot c = HideSpots.count(BOX);
        WalkGrid.Point at = new WalkGrid.Point(c.x(), c.y(), c.z());
        RegularWalk walk = null;
        int look = 0;
        double perTick = HideRules.npcPerTick(HideSeekSettings.defaults().npcSpeed());
        for (int t = 0; t < seekTicks; t++) {
            if (walk != null) {
                WalkGrid.Point was = at;
                walk.step();
                at = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
                assertTrue(walk.jumped() || Math.hypot(at.x() - was.x(), at.z() - was.z()) <= perTick + 1e-9,
                        "never faster than its pace");
                if (walk.done()) {
                    walk = null;
                    look = brain.lookTicks();
                }
            } else if (look > 0) {
                look--;
            } else {
                WalkGrid.Cell to = brain.next(at, t / (double) seekTicks, List.of(hider));
                List<RegularWalk.Leg> legs = ways.route(at, RegularWays.centre(to), null);
                if (legs == null) {
                    look = 10;
                } else {
                    walk = new RegularWalk(legs, 0f, perTick);
                }
            }
            if (t % HideNpcs.SEE_EVERY == 0 && HideRules.near(at.x(), at.y(), at.z(), hider.x(), hider.y(), hider.z(),
                    reach, HideRules.NPC_UP) && seen(at, hider, crouched)) {
                return t;
            }
        }
        return -1;
    }

    /** A ray through the plan's blocks between the looker's eyes and the hider's middle (small in the Mini World). */
    private static boolean seen(WalkGrid.Point eyeFeet, WalkGrid.Point hider, boolean crouched) {
        boolean lookerSmall = MINI.contains(eyeFeet.x(), eyeFeet.y() + 0.1, eyeFeet.z());
        boolean hiderSmall = MINI.contains(hider.x(), hider.y() + 0.1, hider.z());
        double ey = eyeFeet.y() + 1.62 * (lookerSmall ? PartyRoom.MINI : 1);
        double hy = hider.y() + (crouched ? 0.7 : 0.9) * (hiderSmall ? PartyRoom.MINI : 1);
        double dx = hider.x() - eyeFeet.x();
        double dy = hy - ey;
        double dz = hider.z() - eyeFeet.z();
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double s = 0; s <= len; s += 0.1) {
            double f = s / len;
            int x = (int) Math.floor(eyeFeet.x() + dx * f);
            int y = (int) Math.floor(ey + dy * f);
            int z = (int) Math.floor(eyeFeet.z() + dz * f);
            String b = B.get(RegularSpots.key(x, y, z));
            if (b != null && !WalkGrid.free(b) && !WalkGrid.carpet(b)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void aLittleOneIsUsuallyFoundButNotAlwaysAndNotAtOnce() {
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(GRID, BOX, HideArea.PARTY.boxes(BOX));
        RegularWays ways = new RegularWays(GRID, null, null, null);
        int seekTicks = HideSeekSettings.defaults().seekSeconds() * 20;
        double reach = HideSeekSettings.defaults().npcReach();
        List<Integer> times = new ArrayList<>();
        int rounds = 0;
        int found = 0;
        StringBuilder bySpot = new StringBuilder();
        for (HideSpots.Spot spot : HideSpots.of(BOX, HideArea.PARTY)) {
            WalkGrid.Point h = HideSpots.point(BOX, spot);
            WalkGrid.Cell hc = GRID.at(h);
            WalkGrid.Point hider = new WalkGrid.Point(h.x(), hc.h(), h.z());
            int mine = 0;
            for (long seed = 0; seed < 24; seed++) {
                NpcSeeker brain = new NpcSeeker(cells, new Random(seed * 7919 + spot.name().hashCode()));
                int t = round(brain, ways, hider, true, seed, seekTicks, reach);
                rounds++;
                if (t >= 0) {
                    found++;
                    mine++;
                    times.add(t);
                }
            }
            bySpot.append(spot.name()).append(' ').append(mine).append("/24; ");
        }
        Collections.sort(times);
        double rate = found / (double) rounds;
        int median = times.isEmpty() ? -1 : times.get(times.size() / 2);
        long quick = times.stream().filter(t -> t < 30 * 20).count();
        String report = "found " + found + "/" + rounds + ", median " + median / 20 + " s, in 30 s " + quick + " ("
                + bySpot + ")";
        System.out.println("NPC looker in the Party Room: " + report);
        assertTrue(rate >= 0.5, "usually found: " + report);
        assertTrue(rate <= 0.97, "but not always: " + report);
        assertTrue(median >= 40 * 20, "not at once: " + report);
        assertTrue(quick <= rounds / 4, "seldom in the first half minute: " + report);
    }
}
