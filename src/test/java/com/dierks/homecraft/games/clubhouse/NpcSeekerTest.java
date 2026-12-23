package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, Hide and Seek's Easy NPC looker: slow, a look about at each place, mostly from one easy hiding place to the
 * next, and never told where anybody is; and, run many times over the Party Room's real walk grid with a ray between its eyes and the hider through the plan's
 * own blocks, a looker a little one can be found by, or not, in a fun way: seldom in the first half minute, usually
 * before the three minutes are up, never every time.
 */
class NpcSeekerTest {

    @Test
    void itWandersMostlyToEasyPlacesAndIsNeverToldWhereAnybodyIs() {
        for (java.lang.reflect.Method m : NpcSeeker.class.getMethods()) {
            assertFalse(m.getName().equals("next") && m.getParameterCount() != 1, "it is given nothing but where it is");
        }
        HideSim.House house = HideSim.GREAT;
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(house.ways(), house.box(), HideArea.CLUBHOUSE.boxes(house.box()));
        List<HideNooks.Nook> nooks = HideNooks.of(house.site(), HideArea.CLUBHOUSE);
        Map<Long, com.dierks.homecraft.games.SkillLevel> level = new java.util.HashMap<>();
        nooks.forEach(n -> level.put(n.key(), n.place().level()));
        NpcSeeker s = new NpcSeeker(cells, nooks, new Random(3));
        WalkGrid.Point from = house.count();
        int[] went = new int[4];
        for (int n = 0; n < 2000; n++) {
            WalkGrid.Cell c = s.next(from);
            var l = level.get(c.key());
            went[l == null ? 3 : l.ordinal()]++;
        }
        assertTrue(went[0] > 1.5 * went[1] && went[1] > 100, "easy places most, normal ones now and then: "
                + java.util.Arrays.toString(went));
        assertTrue(went[2] < 40, "a hard one only by wandering into it: " + went[2]);
        assertTrue(s.lookTicks() >= NpcSeeker.LOOK_GREAT && s.lookTicks() <= NpcSeeker.LOOK_GREAT + NpcSeeker.LOOK_MORE_GREAT);
    }

    @Test
    void aLittleOneIsUsuallyFoundButNotAlwaysAndNotAtOnce() {
        for (HideSim.House house : List.of(HideSim.LOW, HideSim.GREAT)) {
            int seekTicks = HideSeekSettings.defaults().seekSeconds() * 20;
            List<Integer> times = new ArrayList<>();
            int rounds = 0;
            for (HideNooks.Nook n : HideNooks.of(house.site(), HideArea.PARTY)) {
                if (n.place() != null && n.place().level() == com.dierks.homecraft.games.SkillLevel.HARD) {
                    continue; // an Easy looker doesn't look there
                }
                for (long seed = 0; seed < 12; seed++) {
                    int t = HideSim.round(house, com.dierks.homecraft.games.SkillLevel.EASY, HideArea.PARTY, n.point(),
                            seed * 7919 + n.key(), seekTicks);
                    rounds++;
                    if (t >= 0) {
                        times.add(t);
                    }
                }
            }
            Collections.sort(times);
            double rate = times.size() / (double) rounds;
            int median = times.isEmpty() ? -1 : times.get(times.size() / 2);
            long quick = times.stream().filter(t -> t < 30 * 20).count();
            String report = "found " + times.size() + "/" + rounds + ", median " + median / 20 + " s, in 30 s " + quick;
            System.out.println("Easy looker in the Party Room: " + report);
            assertTrue(rate >= 0.5, "usually found: " + report);
            assertTrue(rate <= 0.97, "but not always: " + report);
            assertTrue(median >= 35 * 20, "not at once: " + report);
            assertTrue(quick <= rounds / 3, "seldom in the first half minute: " + report);
        }
    }
}
