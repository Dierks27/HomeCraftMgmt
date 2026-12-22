package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.PeekPlace;
import com.dierks.homecraft.games.castle.HuntRules.Hid;
import com.dierks.homecraft.games.castle.HuntRules.Phase;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The lost tiara's rules: where the castle hides, what is told, whose find it is, and hiding them oneself. */
class HuntRulesTest {

    private static final List<PeekPlace> PLACES = FakeStage.SITE.peeks();
    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);

    private static Set<Integer> set(int[] a) {
        Set<Integer> out = new HashSet<>();
        for (int i : a) {
            out.add(i);
        }
        return out;
    }

    @Test
    void thereAreSixOfEachKindAndOneOfEachInTheTurtlesRooms() {
        assertEquals(30, PLACES.size());
        for (Peek k : Peek.values()) {
            assertEquals(6, PLACES.stream().filter(p -> p.kind() == k).count(), k + "");
            for (Area a : HuntRules.NEAR) {
                assertEquals(1, PLACES.stream().filter(p -> p.kind() == k && p.area() == a).count(), k + " in " + a);
            }
        }
        PeekPlace lesson = PLACES.get(HuntRules.lesson(PLACES));
        assertTrue(lesson.kind() == Peek.CASE && lesson.area() == Area.HALL);
    }

    @Test
    void theCastleHidesThemWhereItMay() {
        for (SkillLevel level : SkillLevel.values()) {
            Set<Integer> last = Set.of();
            Set<Integer> used = new HashSet<>();
            for (long seed = 0; seed < 10_000; seed++) {
                boolean lesson = level == SkillLevel.EASY && seed % 5 == 0;
                int[] three = HuntRules.choose(PLACES, level, last, lesson, new Random(seed));
                Set<Integer> now = set(three);
                assertEquals(3, now.size(), "three places");
                Set<Peek> kinds = EnumSet.noneOf(Peek.class);
                Set<Area> areas = EnumSet.noneOf(Area.class);
                for (int p : three) {
                    assertFalse(last.contains(p), "one was there last time");
                    kinds.add(PLACES.get(p).kind());
                    areas.add(PLACES.get(p).area());
                    assertTrue(level != SkillLevel.EASY || HuntRules.NEAR.contains(PLACES.get(p).area()), "the turtle's rooms");
                    assertFalse(lesson && p == HuntRules.lesson(PLACES), "the bookcase that shows how holds none");
                }
                assertEquals(3, kinds.size(), "three pictures that differ");
                assertTrue(areas.size() >= (level == SkillLevel.HARD ? 3 : 2), areas + "");
                assertTrue(!lesson || kinds.contains(Peek.CASE), "and one is in a bookcase");
                used.addAll(now);
                last = now;
            }
            assertEquals(level == SkillLevel.EASY ? 15 : 30, used.size(), "every place has its day");
        }
    }

    @Test
    void theyAreStillHiddenAfterSomebodyHidThemAllInBookcases() {
        int[] cases = {7, 14, 1};
        for (int c : cases) {
            assertEquals(Peek.CASE, PLACES.get(c).kind());
        }
        int[] three = HuntRules.choose(PLACES, SkillLevel.EASY, set(cases), true, new Random(3));
        assertEquals(3, set(three).size(), "without a bookcase for the lesson, then");
    }

    @Test
    void whateverIsTappedAFindCountsOnceAndForEverybody() {
        HuntRules r = new HuntRules(PLACES, new Random(1));
        assertEquals(-1, r.look(LILAH, 4), "no hunt: nothing");
        assertTrue(r.start(LILAH, SkillLevel.NORMAL, false));
        assertFalse(r.start(DAD, SkillLevel.NORMAL, false), "it is on already");
        assertFalse(r.hiding(DAD, SkillLevel.NORMAL));
        int[] at = r.places();
        for (int p = 0; p < PLACES.size(); p++) {
            if (!set(at).contains(p)) {
                assertEquals(-1, r.look(LILAH, p));
            }
        }
        assertEquals(3, r.left());
        assertEquals(0, r.look(DAD, at[0]));
        assertEquals(-1, r.look(LILAH, at[0]), "it is out");
        assertEquals(2, r.look(LILAH, at[2]));
        assertEquals(Phase.HUNTING, r.phase());
        assertEquals(1, r.look(DAD, at[1]));
        assertEquals(Phase.FOUND, r.phase());
        assertEquals(-1, r.look(DAD, at[1]));
        assertEquals(Set.of(LILAH, DAD), new HashSet<>(r.players()));
        r.finish();
        assertEquals(Phase.IDLE, r.phase());
        for (int i = 0; i < 200; i++) {
            r.start(LILAH, SkillLevel.NORMAL, false);
            for (int p : r.places()) {
                assertFalse(i == 0 && set(at).contains(p), "somewhere else the next time");
            }
            for (int p : r.places()) {
                r.look(LILAH, p);
            }
            r.finish();
        }
    }

    @Test
    void onlyTheKindIsToldAndTheFoxHearsOneAtATime() {
        for (long seed = 0; seed < 500; seed++) {
            HuntRules r = new HuntRules(PLACES, new Random(seed));
            assertArrayEquals(new Peek[3], r.clues(true));
            r.start(LILAH, SkillLevel.HARD, false);
            int[] at = r.places();
            for (int j = 0; j < 3; j++) {
                Peek[] all = r.clues(true);
                Peek[] one = r.clues(false);
                for (int k = 0; k < 3; k++) {
                    assertEquals(k < j ? null : PLACES.get(at[k]).kind(), all[k]);
                    assertEquals(k == j ? PLACES.get(at[k]).kind() : null, one[k]);
                }
                r.look(LILAH, at[j]);
            }
            assertArrayEquals(new Peek[3], r.clues(true), "all found: nothing to tell");
        }
    }

    @Test
    void somebodyHidesThemThemselves() {
        HuntRules r = new HuntRules(PLACES, new Random(2));
        assertEquals(Hid.NO, r.hide(DAD, 3));
        assertTrue(r.hiding(DAD, SkillLevel.EASY));
        assertFalse(r.hiding(LILAH, SkillLevel.EASY));
        assertEquals(0, r.holding());
        assertEquals(Hid.NO, r.hide(LILAH, 3), "they are his to hide");
        assertEquals(-1, r.look(LILAH, 3), "and nobody finds one yet");
        assertEquals(Hid.IN, r.hide(DAD, 3));
        assertEquals(1, r.holding());
        assertEquals(Hid.TAKEN, r.hide(DAD, 3));
        assertEquals(Hid.NO, r.hide(DAD, 30));
        assertEquals(1, r.holding(), "he holds it still");
        assertEquals(Hid.IN, r.hide(DAD, 8));
        assertArrayEquals(new Peek[3], r.clues(true), "not while he hides");
        assertEquals(Hid.IN, r.hide(DAD, 20));
        assertEquals(Phase.HUNTING, r.phase());
        assertEquals(-1, r.holding());
        assertEquals(Hid.NO, r.hide(DAD, 21));
        assertArrayEquals(new int[]{3, 8, 20}, r.places());
        for (int p : r.places()) {
            r.look(LILAH, p);
        }
        assertEquals(Set.of(LILAH, DAD), new HashSet<>(r.players()), "it counts for whoever hid them too");
    }

    @Test
    void whateverIsLeftTheCastleHides() {
        for (long seed = 0; seed < 2000; seed++) {
            int already = (int) (seed % 3);
            HuntRules r = new HuntRules(PLACES, new Random(seed));
            r.hiding(DAD, SkillLevel.EASY);
            for (int i = 0; i < already; i++) {
                assertEquals(Hid.IN, r.hide(DAD, 20 + i));
            }
            if (seed % 2 == 0) {
                r.hideRest(SkillLevel.EASY);
                assertEquals(DAD, r.hider());
            } else {
                r.left(DAD);
                assertNull(r.hider());
            }
            assertEquals(Phase.HUNTING, r.phase());
            int[] at = r.places();
            assertEquals(3, set(at).size(), Arrays.toString(at));
            for (int i = already; i < 3; i++) {
                assertTrue(HuntRules.NEAR.contains(PLACES.get(at[i]).area()), "for her it hides them near by");
            }
            for (int p : at) {
                assertTrue(r.look(LILAH, p) >= 0);
            }
            assertEquals(Phase.FOUND, r.phase());
        }
    }

    @Test
    void aHuntCanBeFinishedWhoeverLeaves() {
        for (long seed = 0; seed < 300; seed++) {
            Random random = new Random(seed);
            HuntRules r = new HuntRules(PLACES, random);
            r.start(LILAH, SkillLevel.values()[random.nextInt(3)], false);
            int[] at = r.places();
            int leaves = random.nextInt(4);
            for (int j = 0; j < 3; j++) {
                r.look(DAD, random.nextInt(30));
                if (j == leaves) {
                    r.left(LILAH);
                    assertFalse(r.players().contains(LILAH));
                }
                r.look(DAD, at[j]);
            }
            assertEquals(Phase.FOUND, r.phase());
            r.left(DAD);
            assertTrue(r.join(new UUID(0, 9)), "whoever comes along may still be crowned");
            r.finish();
            assertEquals(Phase.IDLE, r.phase());
        }
    }
}
