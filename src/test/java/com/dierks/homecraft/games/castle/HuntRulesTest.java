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
        assertTrue(lesson.kind() == Peek.VASE && lesson.area() == Area.HALL);
    }

    @Test
    void theCastleHidesThemWhereItMay() {
        for (SkillLevel level : SkillLevel.values()) {
            Set<Integer> last = Set.of();
            Set<Integer> used = new HashSet<>();
            for (long seed = 0; seed < 10_000; seed++) {
                boolean lesson = seed % 5 == 0;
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
                    assertFalse(lesson && p == HuntRules.lesson(PLACES), "the vase Lady Thimble looks into holds none");
                }
                assertEquals(3, kinds.size(), "three pictures that differ");
                assertTrue(areas.size() >= (level == SkillLevel.HARD ? 3 : 2), areas + "");
                assertTrue(!lesson || level == SkillLevel.HARD || kinds.contains(Peek.VASE), "and one is in a vase, as in the picture");
                used.addAll(now);
                last = now;
            }
            assertEquals(level == SkillLevel.EASY ? 15 : 30, used.size(), "every place has its day");
        }
    }

    @Test
    void theyAreStillHiddenAfterSomebodyHidThemAllInVases() {
        int[] cases = {0, 6, 10};
        for (int c : cases) {
            assertEquals(Peek.VASE, PLACES.get(c).kind());
        }
        int[] three = HuntRules.choose(PLACES, SkillLevel.EASY, set(cases), true, new Random(3));
        assertEquals(3, set(three).size(), "without a vase in the pictures, then");
    }

    /** Her very first: one jewel, in the hall and never in the vase that is shown to her; the other two are there. */
    @Test
    void theFirstHuntOfAllIsForOneJewelInTheHall() {
        Set<Integer> used = new HashSet<>();
        Random random = new Random(4);
        for (int i = 0; i < 200; i++) {
            HuntRules r = new HuntRules(PLACES, random);
            assertTrue(r.start(LILAH, SkillLevel.EASY, true, true));
            assertTrue(!r.found(0) && r.found(1) && r.found(2) && r.left() == 1 && r.hidden() == 1);
            int at = r.places()[0];
            assertTrue(PLACES.get(at).area() == Area.HALL && at != HuntRules.lesson(PLACES));
            assertEquals(PLACES.get(at).kind(), r.clues()[0]);
            r.nearer(); // nobody stumbles over those that are there
            assertEquals(-1, r.look(LILAH, HuntRules.lesson(PLACES)));
            used.add(at);
            assertEquals(0, r.look(LILAH, at));
            assertEquals(HuntRules.Phase.FOUND, r.phase());
            r.finish();
            assertTrue(r.start(LILAH, SkillLevel.EASY, false), "and then a whole one");
            assertEquals(3, r.left());
            assertEquals(3, r.hidden());
        }
        assertEquals(4, used.size());
    }

    /** However long nobody has found anything: what Lady Thimble has shown to be empty stays so. */
    @Test
    void theVaseSheLooksIntoIsEmptyForWhoeverIsHelpedToo() {
        int vase = HuntRules.lesson(PLACES);
        for (SkillLevel level : SkillLevel.values()) {
            for (long seed = 0; seed < 50; seed++) {
                HuntRules r = new HuntRules(PLACES, new Random(seed));
                r.start(LILAH, level, true);
                r.patience(0);
                assertEquals(-1, r.look(LILAH, vase));
                r.gentler(SkillLevel.EASY);
                assertEquals(-1, r.look(LILAH, vase));
            }
        }
    }

    @Test
    void whateverIsTappedAFindCountsOnceAndForEverybody() {
        HuntRules r = new HuntRules(PLACES, new Random(1));
        assertEquals(-1, r.look(LILAH, 4), "no hunt: nothing");
        assertTrue(r.start(LILAH, SkillLevel.NORMAL, false));
        assertFalse(r.start(DAD, SkillLevel.NORMAL, false), "it is on already");
        assertFalse(r.hiding(DAD, SkillLevel.NORMAL));
        r.patience(99);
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
    void onlyTheKindIsToldAndTheFoxHearsNothing() {
        for (long seed = 0; seed < 500; seed++) {
            HuntRules r = new HuntRules(PLACES, new Random(seed));
            boolean fox = seed % 2 == 0;
            assertArrayEquals(new Peek[3], r.clues());
            r.start(LILAH, fox ? SkillLevel.HARD : SkillLevel.NORMAL, false);
            int[] at = r.places();
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    assertEquals(k < j || fox ? null : PLACES.get(at[k]).kind(), r.clues()[k]);
                }
                r.look(LILAH, at[j]);
            }
            assertArrayEquals(new Peek[3], r.clues(), "all found: nothing to tell");
        }
    }

    @Test
    void whoeverLooksInVainForLongIsHelpedAndNeverKnows() {
        for (long seed = 0; seed < 600; seed++) {
            SkillLevel level = SkillLevel.values()[(int) (seed % 3)];
            Random random = new Random(seed);
            HuntRules r = new HuntRules(PLACES, random);
            r.start(LILAH, level, false);
            Set<Integer> seen = new HashSet<>();
            int vain = 0;
            while (r.phase() == Phase.HUNTING) { // she taps whatever is there, twice, and never looks at a picture
                Peek[] kinds = new Peek[3];
                for (int k = 0; k < 3; k++) {
                    kinds[k] = r.found(k) ? null : PLACES.get(r.places()[k]).kind();
                    assertEquals(level == SkillLevel.HARD ? null : kinds[k], r.clues()[k]);
                }
                int p = random.nextInt(PLACES.size());
                boolean before = seen.contains(p);
                int j = r.look(LILAH, p);
                if (j >= 0) {
                    assertEquals(PLACES.get(p).kind(), kinds[j], "the picture was true");
                    assertFalse(before, "nothing comes to where she has looked");
                    vain = 0;
                } else {
                    vain += seen.add(p) ? 1 : 0;
                    assertTrue(vain <= HuntRules.PATIENCE || !Arrays.asList(kinds).contains(PLACES.get(p).kind()) || before,
                            "the next of the right kind has it");
                }
                seen.add(p);
                assertEquals(-1, r.look(LILAH, p));
            }
        }
    }

    @Test
    void withATurtleInTheMiddleOfItWhatIsLeftIsNear() {
        for (long seed = 0; seed < 2000; seed++) {
            Random random = new Random(seed);
            HuntRules r = new HuntRules(PLACES, random);
            r.start(DAD, seed % 2 == 0 ? SkillLevel.HARD : SkillLevel.NORMAL, false);
            int[] was = r.places();
            Set<Integer> seen = new HashSet<>();
            for (int i = random.nextInt(11); i > 0; i--) {
                int p = random.nextInt(PLACES.size());
                seen.add(p);
                r.look(DAD, p);
            }
            if (r.phase() != Phase.HUNTING) {
                continue; // that was quick
            }
            boolean[] found = {r.found(0), r.found(1), r.found(2)};
            Peek[] told = r.clues();
            r.nearer();
            assertTrue(seed % 2 == 0 || Arrays.equals(told, r.clues()), "every picture is as true as before");
            assertEquals(SkillLevel.EASY, r.level());
            int[] now = r.places();
            for (int j = 0; j < 3; j++) {
                if (found[j] || HuntRules.NEAR.contains(PLACES.get(was[j]).area())) {
                    assertEquals(was[j], now[j]);
                    continue;
                }
                assertTrue(HuntRules.NEAR.contains(PLACES.get(now[j]).area()));
                Peek kind = PLACES.get(now[j]).kind();
                boolean other = java.util.stream.IntStream.range(0, 30).anyMatch(i -> !seen.contains(i)
                        && PLACES.get(i).kind() == kind && HuntRules.NEAR.contains(PLACES.get(i).area()));
                assertTrue(!seen.contains(now[j]) || !other, "where nobody has looked, if there is such a place");
            }
            for (int j = 0; j < 3; j++) {
                assertEquals(found[j] ? -1 : j, r.look(LILAH, now[j]));
            }
            assertEquals(Phase.FOUND, r.phase());
        }
    }

    @Test
    void whatSomebodyHidStaysWhereTheyHidIt() {
        HuntRules r = new HuntRules(PLACES, new Random(5));
        r.hiding(DAD, SkillLevel.NORMAL);
        for (int p : new int[]{27, 20, 23}) {
            assertEquals(Hid.IN, r.hide(DAD, p));
        }
        r.nearer();
        assertArrayEquals(new int[]{27, 20, 23}, r.places());
        assertEquals(1, r.mine(DAD, 20));
        assertEquals(-1, r.mine(DAD, 0));
        assertEquals(-1, r.mine(LILAH, 20));
        for (int p = 0; p < 20; p++) {
            assertEquals(-1, r.look(LILAH, p));
        }
        r.left(DAD);
        r.nearer();
        assertTrue(HuntRules.NEAR.contains(PLACES.get(r.places()[0]).area()), "with him gone it is the castle's again");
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
        assertArrayEquals(new Peek[3], r.clues(), "not while he hides");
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
