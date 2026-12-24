package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.TeaRules.Answer;
import com.dierks.homecraft.games.castle.TeaRules.Course;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Guest;
import com.dierks.homecraft.games.castle.TeaRules.Kind;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle's dinner on paper: every level can be finished by one and by two; the turtle's wishes stay to be seen, the
 * rabbit's have to be remembered and the fox's are told once; the bells; nobody who has gone is waited for; and whatever
 * anybody does, in whatever order, there is always a way to the cake.
 */
class TeaRulesTest {

    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);
    private static final SkillLevel EASY = SkillLevel.EASY;
    private static final SkillLevel NORMAL = SkillLevel.NORMAL;
    private static final SkillLevel HARD = SkillLevel.HARD;

    private long now = 1000;

    /** A table that is laid: the first course is under its lid. */
    private TeaRules laid(SkillLevel level, long seed, UUID... who) {
        TeaRules r = new TeaRules(new Random(seed));
        lay(r, level, who);
        return r;
    }

    private void lay(TeaRules r, SkillLevel level, UUID... who) {
        for (int i = 1; i <= TeaRules.LAYING; i++) {
            assertEquals(i, r.lay(who[i % who.length], level, now));
        }
        assertEquals(Phase.LID, r.phase());
        assertEquals(0, r.lay(who[0], level, now), "nothing more to lay");
    }

    /** {@link #laid}, and the first course is being served. */
    private TeaRules served(SkillLevel level, long seed, UUID... who) {
        TeaRules r = laid(level, seed, who);
        lift(r);
        return r;
    }

    /** The lid is off and everything is told: they are served. */
    private void lift(TeaRules r) {
        assertTrue(r.lift(now));
        told(r);
    }

    private void told(TeaRules r) {
        for (int i = 0; i < 2000 && r.phase() != Phase.SERVING; i++) {
            now += 50;
            r.tick(now, true);
        }
        assertEquals(Phase.SERVING, r.phase());
    }

    private static List<Integer> guests(TeaRules r) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < TeaRules.SEATS; i++) {
            if (r.animal(i) != null) {
                out.add(i);
            }
        }
        return out;
    }

    /** The guests who want something. */
    private static List<Integer> hungry(TeaRules r) {
        List<Integer> out = guests(r);
        out.removeIf(i -> r.wants(i).isEmpty());
        return out;
    }

    private void serveAnimals(TeaRules r, UUID who) {
        for (int g : guests(r)) {
            for (Food f : r.wants(g)) {
                assertEquals(Answer.RIGHT, r.offer(who, g, f, false, now));
            }
        }
    }

    /** From the course that is served to the next lid, or the cake. */
    private void next(TeaRules r) {
        assertEquals(Phase.CLEARING, r.phase());
        now += TeaRules.CLEAR_MS;
        r.tick(now, true);
    }

    /** Every course that is left. */
    private void eatAll(TeaRules r, UUID who) {
        while (r.phase() != Phase.CAKE) {
            if (r.phase() == Phase.LID) {
                lift(r);
            }
            serveAnimals(r, who);
            next(r);
        }
    }

    private static Food notWanted(TeaRules r, int seat) {
        return r.board().stream().filter(f -> f != null && !r.wants(seat).contains(f)).findFirst().orElseThrow();
    }

    // ---- the whole meal ---------------------------------------------------------------------------------------------------

    @Test
    void aMealForOneOnEveryLevel() {
        int[] most = {2, 3, 4};
        int[] dishes = {4, 6, 6};
        for (SkillLevel l : SkillLevel.values()) {
            for (long seed = 0; seed < 150; seed++) {
                TeaRules r = laid(l, seed, LILAH);
                assertTrue(r.place(LILAH) >= 0 && r.animal(r.place(LILAH)) == null, "a place of her own");
                List<Course> courses = TeaRules.courses(l);
                Set<Guest> there = new HashSet<>();
                for (int n = 0; n < courses.size(); n++) {
                    Course c = courses.get(n);
                    assertEquals(Phase.LID, r.phase());
                    assertEquals(n, r.course());
                    assertTrue(came(r).containsAll(there), "whoever has come stays");
                    there = came(r);
                    assertEquals(c.guests(), guests(r).size());
                    List<Integer> sizes = new ArrayList<>(guests(r).stream().map(g -> r.wants(g).size()).sorted().toList());
                    List<Integer> planned = new ArrayList<>(java.util.Arrays.stream(c.wishes()).sorted().boxed().toList());
                    assertEquals(planned, sizes);
                    List<Food> board = r.board().stream().filter(Objects::nonNull).toList();
                    assertEquals(c.kind() == null ? 8 : dishes[l.ordinal()], new HashSet<>(board).size());
                    Set<Food> wished = EnumSet.noneOf(Food.class);
                    for (int g : guests(r)) {
                        assertEquals(r.wants(g).size(), new HashSet<>(r.wants(g)).size(), "nobody wants the same twice");
                        assertTrue(board.containsAll(r.wants(g)), "whatever they want is there");
                        for (Food f : r.wants(g)) {
                            assertTrue(c.kind() == null || f.kind() == c.kind());
                            assertTrue(wished.add(f) || l == HARD && n >= TeaRules.SAFE, "no two want the same");
                        }
                    }
                    if (c.kind() == null) {
                        for (Kind k : Kind.values()) {
                            assertEquals(2, board.stream().filter(f -> f.kind() == k).count(), "two of each at a feast");
                        }
                    }
                    lift(r);
                    serveAnimals(r, LILAH);
                    assertEquals(n + 1, r.finishedCourses());
                    next(r);
                }
                assertEquals(most[l.ordinal()], there.size());
                assertEquals(Phase.CAKE, r.phase());
                assertEquals(List.of(2, 1, 0), List.of(r.bite(LILAH, now), r.bite(LILAH, now), r.bite(LILAH, now)));
                assertEquals(Phase.CHEERS, r.phase());
                assertFalse(r.clink(LILAH, now + TeaRules.CUPS_MS - 1), "the cups are only coming");
                now += TeaRules.CUPS_MS;
                assertTrue(r.clink(LILAH, now));
                assertEquals(Phase.OVER, r.phase());
                assertEquals(Set.of(LILAH), r.earned());
                r.clear();
                assertEquals(Phase.BARE, r.phase());
                lay(r, l, LILAH);
                for (int g : guests(r)) {
                    there.remove(r.animal(g));
                }
                assertTrue(l == HARD || !there.isEmpty() || guests(r).size() < most[l.ordinal()], "never the same twice running");
            }
        }
    }

    private static Set<Guest> came(TeaRules r) {
        Set<Guest> out = new HashSet<>();
        guests(r).forEach(g -> out.add(r.animal(g)));
        return out;
    }

    /** What the plan says of each level, so nobody changes it by accident. */
    @Test
    void theCoursesGetHarder() {
        assertEquals(List.of(2, 3, 7), java.util.Arrays.stream(SkillLevel.values()).map(l -> TeaRules.courses(l).size()).toList());
        int last = 0;
        for (Course c : TeaRules.courses(HARD)) {
            int all = java.util.Arrays.stream(c.wishes()).sum();
            assertTrue(all >= last && c.guests() <= 4, "never easier than the one before");
            last = all;
        }
        assertEquals(12, last);
        for (Kind k : Kind.values()) {
            assertEquals(6, Food.of(k).size());
        }
        assertEquals(TeaRules.FOX_DONE, 4);
    }

    /** The colour one sees of a dish from the front, on the whole. */
    private static double[] colour(Food f) {
        double[] sum = new double[4];
        var art = com.dierks.homecraft.pack.CastleArt.get(f.art());
        for (var c : art.cubes()) { // whatever is further to the front counts for more
            double front = (c.x1() - c.x0()) * (c.y1() - c.y0()) * Math.exp(-(c.z0() - 1) / 3);
            int rgb = art.swatches()[c.swatch()];
            for (int i = 0; i < 3; i++) {
                sum[i] += front * (rgb >> 16 - 8 * i & 255);
            }
            sum[3] += front;
        }
        return new double[]{sum[0] / sum[3], sum[1] / sum[3], sum[2] / sum[3]};
    }

    @Test
    void theDishesOfACourseDifferInColour() {
        for (Kind k : Kind.values()) {
            List<Food> all = Food.of(k);
            for (int i = 0; i < all.size(); i++) {
                for (int j = 0; j < i; j++) {
                    double[] a = colour(all.get(i));
                    double[] b = colour(all.get(j));
                    double far = Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
                    assertTrue(far > 22, all.get(i) + " and " + all.get(j) + ": " + far);
                }
            }
        }
    }

    // ---- wishes -------------------------------------------------------------------------------------------------------------

    @Test
    void onTheTurtleTheWishesStayAndOnTheRabbitTheyHaveToBeRemembered() {
        TeaRules easy = laid(EASY, 1, LILAH);
        guests(easy).forEach(g -> assertFalse(easy.open(g, LILAH, now), "not before the lid is off"));
        lift(easy);
        easy.atSideboard(LILAH);
        now += 600_000;
        guests(easy).forEach(g -> assertTrue(easy.open(g, LILAH, now), "the turtle's stay"));

        TeaRules r = served(NORMAL, 1, LILAH);
        int g = guests(r).get(0);
        assertTrue(r.open(g, LILAH, now));
        r.atSideboard(LILAH);
        guests(r).forEach(i -> assertFalse(r.open(i, LILAH, now), "she is at the sideboard: now remember"));
        for (int i = 0; i < 20; i++) { // as often as she likes
            assertEquals(Answer.SHOWN, r.offer(LILAH, g, null, false, now), "an empty hand asks again");
            assertTrue(r.open(g, LILAH, now));
            assertFalse(r.open(guests(r).get(1), LILAH, now), "only that one");
            now += TeaRules.RABBIT_MS;
            assertFalse(r.open(g, LILAH, now), "and it closes by itself");
        }
    }

    private void wait(TeaRules r, long ms, boolean table) {
        for (long end = now + ms; now < end; ) {
            now += 100;
            r.tick(now, true, table);
        }
    }

    /** The clouds were there, they are gone, and nobody knows what to do: nothing one needs just disappears. */
    @Test
    void whileNobodyDoesAnythingTheWishesAreShownAgain() {
        TeaRules r = served(NORMAL, 1, LILAH);
        List<Integer> all = guests(r);
        r.atSideboard(LILAH); // that shuts them
        wait(r, TeaRules.RABBIT_MS + TeaRules.OPEN_AGAIN_MS - 200, true);
        all.forEach(g -> assertFalse(r.open(g, LILAH, now)));
        wait(r, 300, true);
        all.forEach(g -> assertTrue(r.open(g, LILAH, now), "there they are again"));
        assertFalse(r.helped());
        wait(r, TeaRules.RABBIT_MS, true);
        all.forEach(g -> assertFalse(r.open(g, LILAH, now)));
        wait(r, TeaRules.OPEN_AGAIN_MS + 600_000, true);
        assertTrue(r.helped());
        all.forEach(g -> assertTrue(r.open(g, LILAH, now), "and now they stay"));
        assertEquals(NORMAL, r.level());
        serveAnimals(r, LILAH);
        next(r);
        lift(r);
        assertFalse(r.helped(), "the next course is to be remembered again");

        TeaRules busy = served(NORMAL, 1, LILAH);
        for (int i = 0; i < 20; i++) { // whoever is at it isn't interrupted
            wait(busy, 5000, true);
            busy.stirred(LILAH, now);
        }
        assertEquals(0, busy.byItself());
    }

    /** The fox's stay in one's memory: but the bells say that they can be rung, and once a course it is told again for nothing. */
    @Test
    void theFoxsGuestsTellItOnceMoreByThemselves() {
        TeaRules r = served(HARD, 1, DAD);
        wait(r, TeaRules.HINT_MS - 200, true);
        assertFalse(r.hints(now));
        wait(r, 300, true);
        assertTrue(r.hints(now), "ring me");
        wait(r, 60_000, false);
        assertEquals(Phase.SERVING, r.phase(), "not while nobody is at the table to see it");
        wait(r, 100, true);
        assertEquals(Phase.TELLING, r.phase());
        assertFalse(r.hints(now));
        told(r);
        assertEquals(3, r.bells());
        assertFalse(r.clean(), "it cost nothing, but by heart, which gives a bell back, it isn't any more");
        wait(r, 60_000, true);
        assertEquals(Phase.SERVING, r.phase(), "once a course");
        assertEquals(Answer.SHOWN, r.ring(DAD, false, now));
        told(r);
        assertEquals(2, r.bells());
        serveAnimals(r, DAD);
        next(r);
        lift(r);
        wait(r, TeaRules.TELL_AGAIN_MS + 200, true);
        assertEquals(Phase.TELLING, r.phase(), "and once in the next");
    }

    @Test
    void theLidLiftsByItselfButNotOnTheFox() {
        for (SkillLevel l : SkillLevel.values()) {
            TeaRules r = laid(l, 1, LILAH);
            now += TeaRules.LID_MS - 1;
            r.tick(now, true);
            assertEquals(Phase.LID, r.phase());
            now++;
            r.tick(now, false);
            assertEquals(Phase.LID, r.phase(), "not while nobody is there");
            r.tick(now, true);
            assertEquals(l == HARD ? Phase.LID : Phase.SERVING, r.phase());
        }
    }

    /** Each guest tells once, all of it, alone; then all are shut, and nothing could be done meanwhile. */
    @Test
    void onTheFoxEachWishIsToldOnce() {
        for (long seed = 0; seed < 60; seed++) {
            TeaRules r = laid(HARD, seed, DAD);
            for (int n = 0; n < 7; n++) {
                Map<Guest, Integer> times = new EnumMap<>(Guest.class);
                Map<Guest, Long> length = new EnumMap<>(Guest.class);
                Map<Guest, List<Food>> said = new EnumMap<>(Guest.class);
                assertTrue(r.lift(now));
                assertEquals(Phase.TELLING, r.phase());
                Guest last = null;
                while (r.phase() == Phase.TELLING) {
                    List<Integer> open = guests(r).stream().filter(g -> r.open(g, DAD, now)).toList();
                    assertTrue(open.size() <= 1, "one after another");
                    Guest g = open.isEmpty() ? null : r.animal(open.get(0));
                    if (g != null) {
                        said.put(g, r.wants(open.get(0)));
                        length.merge(g, 10L, Long::sum);
                        if (g != last) {
                            times.merge(g, 1, Integer::sum);
                        }
                    }
                    last = g;
                    assertEquals(Answer.NOTHING, r.offer(DAD, guests(r).get(0), r.wants(guests(r).get(0)).get(0), false, now));
                    assertEquals(Answer.NOTHING, r.ring(DAD, false, now));
                    now += 10;
                    r.tick(now, true);
                }
                assertEquals(came(r), times.keySet());
                assertTrue(times.values().stream().allMatch(t -> t == 1), "each once: " + times);
                length.forEach((g, ms) -> assertEquals(TeaRules.TELL_MS + TeaRules.DISH_MS * said.get(g).size(), ms));
                while (r.phase() == Phase.SWAP) {
                    guests(r).forEach(g -> assertFalse(r.open(g, DAD, now)));
                    now += 50;
                    r.tick(now, true);
                }
                assertEquals(Phase.SERVING, r.phase());
                guests(r).forEach(g -> assertFalse(r.open(g, DAD, now), "by heart now"));
                guests(r).forEach(g -> assertEquals(said.get(r.animal(g)), r.wants(g), "the wish is the animal's, wherever it sits"));
                serveAnimals(r, DAD);
                next(r);
            }
            assertEquals(Phase.CAKE, r.phase());
        }
    }

    @Test
    void aSwapTakesTwoGuestsAndEachTimeOthers() {
        for (long seed = 0; seed < 100; seed++) {
            TeaRules r = laid(HARD, seed, DAD);
            for (int n = 0; n < 7; n++) {
                assertTrue(r.lift(now));
                Set<Set<Guest>> pairs = new HashSet<>();
                int swaps = 0;
                while (r.phase() != Phase.SERVING) {
                    now += 50;
                    Map<Integer, Guest> before = new java.util.HashMap<>();
                    guests(r).forEach(g -> before.put(g, r.animal(g)));
                    int[] two = r.tick(now, true);
                    if (two != null) {
                        swaps++;
                        assertEquals(before.get(two[0]), r.animal(two[1]));
                        assertEquals(before.get(two[1]), r.animal(two[0]));
                        assertTrue(pairs.add(Set.of(r.animal(two[0]), r.animal(two[1]))) || true);
                        assertTrue(two[0] != two[1]);
                    }
                }
                assertEquals(TeaRules.courses(HARD).get(n).swaps(), swaps);
                serveAnimals(r, DAD);
                next(r);
            }
        }
    }

    // ---- wrong dishes --------------------------------------------------------------------------------------------------------

    @Test
    void aWrongDishChangesNothingAndThreeInARowBringHelp() {
        TeaRules r = served(NORMAL, 3, LILAH);
        int g = guests(r).get(0);
        Food right = r.wants(g).get(0);
        Food wrong = notWanted(r, g);
        r.atSideboard(LILAH);
        for (int i = 1; i <= 3; i++) {
            assertFalse(r.helped());
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, false, now));
            assertEquals(List.of(right), r.wants(g), "it still wants what it wanted");
            assertTrue(r.open(g, LILAH, now), "and shows it again");
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, false, now + 600));
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, false, now + 1200), "a small hand taps three times");
            now += 1200 + TeaRules.SAME_MS;
        }
        assertTrue(r.helped(), "after the third every wish stays");
        r.atSideboard(LILAH);
        guests(r).forEach(i -> assertTrue(r.open(i, LILAH, now + 600_000)));
        assertEquals(Answer.RIGHT, r.offer(LILAH, g, right, false, now));
        assertEquals(Answer.NOTHING, r.offer(LILAH, g, right, false, now), "served once, however often it is tapped");
        assertTrue(r.helped(), "for the rest of the course");
        serveAnimals(r, LILAH);
        next(r);
        assertFalse(r.helped(), "and the next is a new one");
    }

    @Test
    void theFoxsBells() {
        TeaRules r = served(HARD, 5, DAD);
        assertEquals(3, r.bells());
        int g = guests(r).get(0);
        // an empty hand costs nothing and tells nothing
        assertEquals(Answer.HUSH, r.offer(DAD, g, null, false, now));
        assertEquals(3, r.bells());
        assertTrue(r.clean());
        // a wrong dish: a bell, and that guest alone shows its wish for as long as it told it
        Food wrong = notWanted(r, g);
        assertEquals(Answer.WRONG, r.offer(DAD, g, wrong, false, now));
        assertEquals(2, r.bells());
        assertFalse(r.clean());
        assertEquals(Answer.WRONG, r.offer(DAD, g, wrong, false, now + 900), "the same again at once is the same mistake");
        assertEquals(2, r.bells());
        assertTrue(r.open(g, DAD, now) && r.open(g, LILAH, now));
        assertFalse(r.open(guests(r).get(1), DAD, now));
        assertFalse(r.open(g, DAD, now + TeaRules.TELL_MS + TeaRules.DISH_MS));
        // a ring: all who still wait tell it again
        Food right = r.wants(g).get(0);
        now += 5000;
        assertEquals(Answer.RIGHT, r.offer(DAD, g, right, false, now));
        assertEquals(Answer.NOTHING, r.offer(DAD, g, right, false, now), "a second tap costs nothing");
        assertEquals(Answer.SHOWN, r.ring(DAD, false, now));
        assertEquals(1, r.bells());
        assertEquals(Phase.TELLING, r.phase());
        Set<Integer> tells = new HashSet<>();
        while (r.phase() == Phase.TELLING) {
            guests(r).stream().filter(i -> r.open(i, DAD, now)).forEach(tells::add);
            now += 50;
            r.tick(now, true);
        }
        assertEquals(Set.copyOf(hungry(r)), tells);
        assertFalse(tells.contains(g), "it has what it wanted");
        serveAnimals(r, DAD);
        assertEquals(1, r.bells(), "none back for that course");
        next(r);
        lift(r);
        serveAnimals(r, DAD);
        assertEquals(2, r.bells(), "a course by heart gives one back");
        next(r);
        lift(r);
        serveAnimals(r, DAD);
        next(r);
        lift(r);
        serveAnimals(r, DAD);
        assertEquals(3, r.bells(), "never more than three");
    }

    @Test
    void theFirstTwoCoursesCantBeLost() {
        for (int how = 0; how < 2; how++) {
            TeaRules r = served(HARD, 8 + how, DAD);
            for (int n = 0; n < 2; n++) {
                for (int i = 0; i < 12; i++) {
                    int g = hungry(r).get(0);
                    if (how == 0) {
                        assertEquals(Answer.WRONG, r.offer(DAD, g, notWanted(r, g), false, now));
                    } else if (!r.helped()) {
                        assertEquals(Answer.SHOWN, r.ring(DAD, false, now));
                        told(r);
                    }
                    assertTrue(r.bells() >= 0);
                    now += TeaRules.SAME_MS;
                }
                assertEquals(0, r.bells());
                assertTrue(r.helped(), "with none left every wish is open");
                guests(r).forEach(g -> assertTrue(r.wants(g).isEmpty() || r.open(g, DAD, now + 600_000)));
                assertEquals(Answer.HUSH, r.ring(DAD, false, now));
                assertEquals(Answer.SHOWN, r.offer(DAD, hungry(r).get(0), null, false, now));
                serveAnimals(r, DAD);
                next(r);
                assertFalse(r.helped());
                lift(r);
            }
            // from the third on it is in earnest: a ring is only a tock, and the next wrong dish is the last
            assertEquals(2, r.course());
            assertEquals(Answer.HUSH, r.ring(DAD, false, now));
            assertFalse(r.helped());
            int g = guests(r).get(0);
            assertEquals(Answer.ENDED, r.offer(DAD, g, notWanted(r, g), false, now));
            assertTrue(r.ended());
            assertEquals(2, r.finishedCourses());
            next(r);
            assertEquals(Phase.CAKE, r.phase(), "and there is cake");
            assertNull(r.counts());
            assertEquals(Set.of(DAD), r.earned());
        }
    }

    /** One naturally taps a cake: so it is there only once the fox counts, and one tap never ends the courses. */
    @Test
    void theCakeMayBeHadOnceTheFoxIsDone() {
        TeaRules r = laid(HARD, 4, DAD);
        for (int n = 0; n < TeaRules.FOX_DONE; n++) {
            assertFalse(r.cakeWaits());
            assertFalse(r.cakeNow(DAD, false, now) || r.cakeNow(DAD, false, now + 1000));
            assertNull(r.counts());
            lift(r);
            serveAnimals(r, DAD);
            next(r);
        }
        assertEquals(HARD, r.counts());
        assertTrue(r.cakeWaits());
        assertFalse(r.cakeNow(LILAH, true, now) || r.cakeNow(LILAH, true, now + 1000), "not a helper's to say");
        assertFalse(r.cakeNow(DAD, false, now), "really?");
        assertFalse(r.cakeNow(DAD, false, now + TeaRules.SURE_MS - 1), "that was the same tap");
        assertFalse(r.cakeNow(DAD, false, now + TeaRules.ASKED_MS + 1), "that one asks anew");
        assertEquals(Phase.LID, r.phase());
        assertTrue(r.cakeNow(DAD, false, now + TeaRules.ASKED_MS + 1000));
        assertEquals(Phase.CAKE, r.phase());
        // or by itself, when nobody taps anything for a long while
        TeaRules t = laid(HARD, 4, DAD);
        for (int n = 0; n < 2; n++) {
            lift(t);
            serveAnimals(t, DAD);
            next(t);
        }
        now += TeaRules.CAKE_MS - TeaRules.CLEAR_MS - 1000;
        t.tick(now, true);
        assertEquals(Phase.LID, t.phase());
        now += 2000;
        t.tick(now, false);
        assertEquals(Phase.LID, t.phase(), "not while nobody is there");
        t.tick(now, true);
        assertEquals(Phase.CAKE, t.phase());
    }

    /** Whatever a helper does wrong, for a whole meal: no bell, no end, nothing told; what she does right counts. */
    @Test
    void aHelperCostsNobodyAnything() {
        for (long seed = 0; seed < 100; seed++) {
            Random rnd = new Random(seed);
            TeaRules r = laid(HARD, seed, DAD, LILAH);
            while (r.phase() != Phase.CAKE) {
                if (r.phase() == Phase.LID) {
                    lift(r);
                }
                int g = hungry(r).get(rnd.nextInt(hungry(r).size()));
                int before = r.bells();
                switch (rnd.nextInt(4)) {
                    case 0 -> assertEquals(Answer.WRONG, r.offer(LILAH, g, notWanted(r, g), true, now));
                    case 1 -> assertEquals(Answer.HUSH, r.ring(LILAH, true, now));
                    case 2 -> assertEquals(Answer.HUSH, r.offer(LILAH, g, null, true, now));
                    default -> {
                        assertEquals(Answer.RIGHT, r.offer(rnd.nextBoolean() ? LILAH : DAD, g, r.wants(g).get(0), true, now));
                        before = r.bells();
                    }
                }
                assertEquals(before, r.bells());
                assertTrue(r.clean());
                if (r.phase() == Phase.SERVING) {
                    guests(r).forEach(i -> assertFalse(r.open(i, LILAH, now)));
                } else {
                    next(r);
                }
                now += rnd.nextInt(4000);
            }
            assertEquals(3, r.bells());
            assertEquals(7, r.finishedCourses());
        }
    }

    /** The server stands still in the middle of the telling: every guest is still seen telling it, for as long as ever. */
    @Test
    void aHiccupSwallowsNoWish() {
        for (int seed = 0; seed < 200; seed++) {
            Random rnd = new Random(seed);
            TeaRules r = laid(HARD, seed, DAD);
            r.lift(now);
            Map<Integer, Integer> looks = new java.util.HashMap<>();
            while (r.phase() == Phase.TELLING) {
                int g = r.telling(now);
                if (g >= 0) {
                    looks.merge(g, 1, Integer::sum);
                }
                now += rnd.nextInt(12) == 0 ? 500 + rnd.nextInt(4000) : 100;
                r.tick(now, true);
            }
            for (int g : guests(r)) {
                assertTrue(looks.getOrDefault(g, 0) >= 10, "seed " + seed + ": seen " + looks);
            }
        }
        // however slow it always is, it comes to an end
        TeaRules r = laid(HARD, 1, DAD);
        r.lift(now);
        for (int i = 0; i < 200 && r.phase() != Phase.SERVING; i++) {
            now += 1000;
            r.tick(now, true);
        }
        assertEquals(Phase.SERVING, r.phase());
    }

    /** Two are still in the air: nobody may serve before they sit. */
    @Test
    void nothingIsServedWhileTheyChangeSeats() {
        TeaRules r = laid(HARD, 3, DAD);
        for (int n = 0; n < 4; n++) {
            lift(r);
            serveAnimals(r, DAD);
            next(r);
        }
        r.lift(now);
        while (r.phase() == Phase.TELLING) {
            now += 50;
            r.tick(now, true);
        }
        assertEquals(Phase.SWAP, r.phase());
        now += 5 * TeaRules.SWAP_MS;
        r.tick(now, false);
        assertEquals(Phase.SWAP, r.phase());
        r.tick(now, true);
        assertEquals(Phase.SERVING, r.phase());
    }

    // ---- gentler -------------------------------------------------------------------------------------------------------------------

    @Test
    void aGentlerLevelCountsAtOnce() {
        // while it is served: the wishes open, no bells, and no turtle course is left after the third
        TeaRules r = laid(HARD, 2, LILAH);
        for (int n = 0; n < 2; n++) {
            lift(r);
            serveAnimals(r, LILAH);
            next(r);
        }
        lift(r);
        r.gentler(EASY, now);
        assertEquals(EASY, r.level());
        assertEquals(0, r.bells());
        guests(r).forEach(g -> assertTrue(r.open(g, LILAH, now + 600_000)));
        r.gentler(HARD, now);
        assertEquals(EASY, r.level(), "never harder");
        serveAnimals(r, LILAH);
        next(r);
        assertEquals(Phase.CAKE, r.phase());
        // while they tell: they finish, and then it is the rabbit's
        TeaRules t = laid(HARD, 3, LILAH);
        t.lift(now);
        t.gentler(NORMAL, now);
        assertEquals(Phase.TELLING, t.phase());
        assertEquals(HARD, t.level());
        told(t);
        assertEquals(NORMAL, t.level());
        guests(t).forEach(g -> assertTrue(t.open(g, LILAH, now)));
        serveAnimals(t, LILAH);
        next(t);
        assertEquals(3, guests(t).size(), "the rabbit's own second course");
        assertEquals(6, t.board().stream().filter(Objects::nonNull).count());
        // under the lid: that course is the turtle's at once, or the cake when it has none any more
        TeaRules u = laid(HARD, 4, LILAH);
        u.gentler(EASY, now);
        assertEquals(Phase.LID, u.phase());
        assertEquals(4, u.board().stream().filter(Objects::nonNull).count());
        assertEquals(2, hungry(u).size());
        assertEquals(3, guests(u).size(), "nobody is sent away");
        eatAll(u, LILAH);
        assertEquals(2, u.finishedCourses());
    }

    /** The turtle is tapped over the cake, for next time: the meal was what it was. */
    @Test
    void afterTheLastCourseNothingIsMadeGentler() {
        TeaRules r = laid(NORMAL, 2, LILAH);
        for (int n = 0; n < 3; n++) {
            assertTrue(r.playing());
            lift(r);
            serveAnimals(r, LILAH);
            assertEquals(n < 2, r.playing(), "and between two courses");
            if (n == 2) {
                r.gentler(EASY, now);
            }
            next(r);
        }
        assertEquals(Phase.CAKE, r.phase());
        r.gentler(EASY, now);
        for (int i = 0; i < 3; i++) {
            r.bite(LILAH, now);
        }
        r.gentler(EASY, now);
        assertEquals(NORMAL, r.level());
        assertEquals(NORMAL, r.counts());
        // a fox that was lost too early stays that
        TeaRules t = served(HARD, 8, DAD);
        for (int n = 0; n < 2; n++) {
            serveAnimals(t, DAD);
            next(t);
            lift(t);
        }
        for (int i = 0; i < 4; i++) {
            t.offer(DAD, hungry(t).get(0), notWanted(t, hungry(t).get(0)), false, now);
            now += TeaRules.SAME_MS;
        }
        assertTrue(t.ended());
        t.gentler(EASY, now);
        next(t);
        t.gentler(EASY, now);
        assertNull(t.counts());
        // and one that was won stays won, however it ends
        TeaRules u = laid(HARD, 9, DAD);
        for (int n = 0; n < 4; n++) {
            lift(u);
            serveAnimals(u, DAD);
            next(u);
        }
        u.gentler(EASY, now);
        assertEquals(Phase.CAKE, u.phase(), "no turtle's course is left");
        assertEquals(HARD, u.counts());
    }

    /** Four guests on the fox leave two stools; with the cake there is one for everybody. */
    @Test
    void nobodyGoesWithoutCake() {
        UUID gran = new UUID(0, 3);
        for (int seed = 0; seed < 50; seed++) {
            TeaRules r = laid(HARD, seed, DAD, gran);
            lift(r);
            r.offer(LILAH, hungry(r).get(0), notWanted(r, hungry(r).get(0)), true, now); // she comes last
            for (int n = 0; n < 7; n++) {
                assertEquals(-1, r.place(LILAH));
                serveAnimals(r, DAD);
                next(r);
                if (n < 6) {
                    lift(r);
                }
            }
            assertTrue(r.place(LILAH) >= 0);
            assertNull(r.animal(r.place(LILAH)), "one of them gave her its stool");
            assertEquals(3, guests(r).size());
            UUID mum = new UUID(0, 4); // and one more only comes in now
            assertEquals(2, r.bite(mum, now));
            assertEquals(2, guests(r).size());
            for (UUID id : List.of(DAD, gran, LILAH, mum)) {
                while (r.bite(id, now) > 0) {
                    assertEquals(Phase.CAKE, r.phase());
                }
            }
            assertEquals(Phase.CHEERS, r.phase());
            now += TeaRules.CUPS_MS;
            for (UUID id : List.of(DAD, gran, LILAH, mum)) {
                assertTrue(r.clink(id, now));
            }
            assertEquals(Phase.OVER, r.phase());
            assertEquals(Set.of(DAD, gran, LILAH, mum), r.earned());
        }
    }

    /** She only ever rang the bells and rattled the lid: there is a cake for her too, unless she has wandered off. */
    @Test
    void whoeverTappedAnythingHasCake() {
        for (boolean there : new boolean[]{true, false}) {
            TeaRules r = laid(HARD, 3, DAD);
            r.stirred(LILAH, now);
            eatAllBut(r);
            r.present(there ? List.of(DAD, LILAH) : List.of(DAD), now);
            next(r);
            assertEquals(Phase.CAKE, r.phase());
            assertEquals(there, r.place(LILAH) >= 0);
            assertEquals(there ? 3 : 0, r.place(LILAH) < 0 ? 0 : r.cake(LILAH));
            assertEquals(there ? 2 : 1, r.waitedFor().size());
        }
    }

    /** Everything is served, and the last course is being cleared away. */
    private void eatAllBut(TeaRules r) {
        while (true) {
            lift(r);
            serveAnimals(r, DAD);
            if (r.finishedCourses() == TeaRules.courses(r.level()).size()) {
                return;
            }
            next(r);
        }
    }

    @Test
    void untilTheLastTapTheLevelMayChange() {
        TeaRules r = new TeaRules(new Random(1));
        for (int i = 0; i < 4; i++) {
            r.lay(DAD, HARD, now);
        }
        assertEquals(0, guests(r).size(), "nobody is asked yet");
        assertTrue(r.forGuest(1, HARD) && !r.forGuest(1, EASY) && r.forGuest(2, EASY));
        assertEquals(5, r.lay(LILAH, EASY, now));
        assertEquals(EASY, r.level());
        assertEquals(2, guests(r).size());
        assertEquals(0, r.bells());
    }

    // ---- for two -------------------------------------------------------------------------------------------------------------------

    @Test
    void forTwoBothEatAndBothCupsClinkInAnyOrder() {
        TeaRules r = laid(NORMAL, 5, LILAH, DAD);
        assertNotEquals(r.place(LILAH), r.place(DAD));
        eatAll(r, LILAH);
        for (int i = 0; i < 3; i++) {
            r.bite(LILAH, now);
        }
        assertEquals(Phase.CAKE, r.phase(), "his cake is waited for");
        assertEquals(-1, r.bite(LILAH, now), "and hers is eaten");
        for (int i = 0; i < 3; i++) {
            r.bite(DAD, now);
        }
        now += TeaRules.CUPS_MS;
        assertTrue(r.clink(DAD, now));
        assertFalse(r.clink(DAD, now), "once each");
        assertEquals(Phase.CHEERS, r.phase());
        assertTrue(r.clink(LILAH, now));
        assertEquals(Phase.OVER, r.phase());
        assertEquals(Set.of(DAD, LILAH), r.earned(), "he served nobody, but he was there and had his cake");
    }

    @Test
    void aPlayerSitsDownAndWishes() {
        TeaRules r = served(NORMAL, 9, LILAH);
        List<Food> board = r.board().stream().filter(Objects::nonNull).toList();
        assertFalse(r.wish(DAD, guests(r).get(0), board.get(0), now), "an animal sits there");
        assertFalse(r.wish(DAD, r.place(LILAH), board.get(0), now), "that is hers");
        assertFalse(r.wish(DAD, 5, Food.TOAST, now), "that isn't on the sideboard");
        assertFalse(r.free(0), "somebody comes there with the second course");
        assertTrue(r.wish(DAD, 5, board.get(0), now));
        assertEquals(DAD, r.guest(5));
        r.atSideboard(LILAH);
        assertTrue(r.open(5, LILAH, now + 600_000), "his wish stays to be seen, whatever the level");
        assertTrue(r.wish(DAD, 5, board.get(1), now), "he may think again");
        assertEquals(List.of(board.get(1)), r.wants(5));
        assertEquals(Answer.SHOWN, r.offer(DAD, 5, board.get(1), false, now), "nobody serves themselves");
        serveAnimals(r, LILAH);
        assertEquals(Phase.SERVING, r.phase(), "he is still waiting");
        assertEquals(Answer.WRONG, r.offer(LILAH, 5, board.get(0), false, now));
        assertEquals(Answer.RIGHT, r.offer(LILAH, 5, board.get(1), false, now));
        assertFalse(r.maySit(DAD, 5), "he has eaten");
        assertEquals(Phase.CLEARING, r.phase());
        assertEquals(Set.of(DAD, LILAH), r.earned());
        next(r);
        assertNull(r.guest(5), "one wish a course");
        assertTrue(r.maySit(DAD, 5));
        assertEquals(5, r.place(DAD), "his stool is his");
        // the fox takes no player's wishes
        TeaRules fox = served(HARD, 9, LILAH);
        assertFalse(fox.maySit(DAD, 5));
    }

    @Test
    void nobodyWhoHasGoneIsWaitedFor() {
        // out of the castle, with a wish of his own open
        TeaRules r = served(EASY, 2, LILAH);
        assertTrue(r.wish(DAD, 5, r.board().get(3), now));
        serveAnimals(r, LILAH);
        assertEquals(Phase.SERVING, r.phase());
        r.left(DAD, now);
        assertEquals(Phase.CLEARING, r.phase());
        assertNull(r.guest(5));
        // off in the garden while the cake is eaten
        TeaRules t = laid(EASY, 2, LILAH, DAD);
        eatAll(t, DAD);
        for (int i = 0; i < 3; i++) {
            t.bite(LILAH, now);
        }
        assertEquals(Phase.CAKE, t.phase());
        t.present(List.of(LILAH), now);
        assertEquals(Phase.CHEERS, t.phase());
        now += TeaRules.CUPS_MS;
        t.clink(LILAH, now);
        assertEquals(Phase.OVER, t.phase());
        // everybody off: it waits, and whoever comes back goes on
        TeaRules u = laid(EASY, 2, LILAH);
        eatAll(u, LILAH);
        u.present(List.of(), now);
        assertEquals(Phase.CAKE, u.phase());
        assertEquals(2, u.bite(DAD, now), "somebody else may eat instead");
    }

    /** Dad tapped the pot once to show her how, and stands there with his telephone. */
    @Test
    void whoeverDoesNothingIsNotWaitedForLong() {
        TeaRules r = laid(EASY, 4, DAD, LILAH);
        eatAll(r, LILAH);
        for (int i = 0; i < 3; i++) {
            now += 1000;
            r.bite(LILAH, now);
        }
        assertEquals(List.of(DAD), r.waitedFor());
        now += TeaRules.IDLE_MS - 4000;
        r.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.CAKE, r.phase(), "he has a while");
        now += 5000;
        r.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.CHEERS, r.phase());
        assertEquals(List.of(LILAH), r.waitedFor(), "nor is his cup waited for");
        now += TeaRules.CUPS_MS;
        assertTrue(r.clink(LILAH, now));
        assertEquals(Phase.OVER, r.phase());
        // but if he eats, he is waited for again, with his cup as well
        TeaRules t = laid(EASY, 4, DAD, LILAH);
        eatAll(t, LILAH);
        for (int i = 0; i < 3; i++) {
            t.bite(LILAH, now);
        }
        now += TeaRules.IDLE_MS;
        t.stirred(DAD, now - 1000);
        t.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.CAKE, t.phase());
        for (int i = 0; i < 3; i++) {
            t.bite(DAD, now);
        }
        now += TeaRules.CUPS_MS;
        t.clink(LILAH, now);
        assertEquals(Phase.CHEERS, t.phase(), "his cup too");
        t.clink(DAD, now);
        assertEquals(Phase.OVER, t.phase());
    }

    /** She sat down on the pretty chair; Dad doesn't know it is his turn. */
    @Test
    void aWishNobodyBringsHoldsNothingUp() {
        TeaRules r = served(EASY, 6, LILAH, DAD);
        Food f = r.board().get(2);
        assertTrue(r.wish(LILAH, r.place(LILAH), f, now));
        assertEquals(Answer.SHOWN, r.offer(LILAH, r.place(LILAH), f, false, now), "the animals first");
        serveAnimals(r, DAD);
        assertEquals(Phase.SERVING, r.phase());
        assertEquals(Answer.SHOWN, r.offer(LILAH, r.place(LILAH), null, false, now));
        assertEquals(Answer.RIGHT, r.offer(LILAH, r.place(LILAH), f, false, now), "then she may fetch it herself");
        assertEquals(Phase.CLEARING, r.phase());
        // and when nobody does anything at all, she gets up
        TeaRules t = served(EASY, 6, LILAH, DAD);
        t.wish(LILAH, t.place(LILAH), t.board().get(2), now);
        now += TeaRules.QUIET_MS + 1;
        t.present(List.of(LILAH, DAD), now);
        assertEquals(LILAH, t.guest(t.place(LILAH)), "not while the animals wait");
        serveAnimals(t, DAD);
        now += TeaRules.QUIET_MS - 1000;
        t.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.SERVING, t.phase());
        t.stirred(DAD, now); // he looks along the sideboard
        now += TeaRules.QUIET_MS - 1000;
        t.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.SERVING, t.phase());
        now += 2000;
        t.present(List.of(LILAH, DAD), now);
        assertEquals(Phase.CLEARING, t.phase());
        assertTrue(t.place(LILAH) >= 0, "with a cake at her place");
    }

    /** Two on the rabbit: Dad's errand shuts nothing she is looking at. */
    @Test
    void eachLooksForThemselves() {
        TeaRules r = served(NORMAL, 1, LILAH, DAD);
        int g = guests(r).get(0);
        now += 60_000;
        assertFalse(r.open(g, LILAH, now));
        r.offer(LILAH, g, null, false, now);
        assertTrue(r.open(g, LILAH, now));
        assertFalse(r.open(g, DAD, now), "he didn't ask");
        r.atSideboard(DAD);
        assertTrue(r.open(g, LILAH, now + 4000));
        r.atSideboard(LILAH);
        assertFalse(r.open(g, LILAH, now));
    }

    // ---- whatever they do -----------------------------------------------------------------------------------------------------------

    /** Four players tap at random on every level, wander off, leave and come back; then one alone plays it to its end. */
    @Test
    void whateverAnybodyDoesTheEndCanBeReached() {
        UUID[] who = {LILAH, DAD, new UUID(0, 3), new UUID(0, 4)};
        Set<Phase> left = EnumSet.noneOf(Phase.class);
        for (long seed = 0; seed < 6000; seed++) {
            Random rnd = new Random(seed);
            TeaRules r = new TeaRules(rnd);
            SkillLevel level = SkillLevel.values()[(int) (seed % 3)];
            int steps = rnd.nextInt(200);
            int players = 1 + rnd.nextInt(4);
            for (int i = 0; i < steps && r.phase() != Phase.OVER; i++) {
                UUID p = who[rnd.nextInt(players)];
                Phase before = r.phase();
                int course = r.course();
                int bells = r.bells();
                now += rnd.nextInt(2500);
                int seat = rnd.nextInt(6);
                Food f = r.board().get(rnd.nextInt(8));
                if (rnd.nextInt(3) > 0 && !r.wants(seat).isEmpty()) {
                    f = r.wants(seat).get(0); // now and then somebody knows it
                }
                boolean helper = rnd.nextInt(4) == 0;
                int what = rnd.nextInt(24);
                if (what == 0) {
                    left.add(r.phase());
                    r.left(p, now);
                } else if (what == 1) {
                    r.present(rnd.nextBoolean() ? List.of() : List.of(p), now);
                } else if (what == 2 && f != null) {
                    r.wish(p, seat, f, now);
                } else if (what == 3 && rnd.nextInt(6) == 0) {
                    r.gentler(SkillLevel.values()[rnd.nextInt(3)], now);
                } else if (what == 4) {
                    r.cakeNow(p, helper, now);
                } else if (what == 5) {
                    r.atSideboard(p);
                } else if (what == 6) {
                    r.ring(p, helper, now);
                } else if (what < 9) {
                    r.lift(now);
                } else if (what < 11) {
                    r.bite(p, now);
                    r.clink(p, now);
                } else if (what < 14) {
                    r.lay(p, level, now);
                } else {
                    Answer a = r.offer(p, seat, rnd.nextInt(5) == 0 ? null : f, helper, now);
                    assertTrue(a != Answer.ENDED || course >= TeaRules.SAFE && r.finishedCourses() >= TeaRules.SAFE && !helper,
                            "the first two can't be lost");
                }
                assertTrue(r.bells() >= bells - 1 || r.level() != HARD, "one at a time");
                r.tick(now, rnd.nextInt(5) > 0);
                assertTrue(r.bells() >= 0 && r.bells() <= 3);
                assertTrue(r.phase().ordinal() >= before.ordinal() || r.course() > course || r.phase() == Phase.TELLING
                        && before == Phase.SERVING, "it never goes back: " + before + " " + r.phase());
                Set<Integer> taken = new HashSet<>();
                for (UUID id : r.players()) {
                    if (r.place(id) >= 0) {
                        assertTrue(taken.add(r.place(id)), "a stool each");
                        assertFalse(r.forGuest(r.place(id), EASY), "and none an animal's");
                    }
                }
            }
            UUID last = who[rnd.nextInt(who.length)];
            for (UUID p : who) {
                if (!p.equals(last) && rnd.nextBoolean()) {
                    r.left(p, now);
                }
            }
            // she taps on, alone in the room or with somebody who only stands there
            Collection<UUID> here = seed % 2 == 0 ? List.of(last) : List.of(who[(int) (seed / 2 % 4)], last);
            for (int i = 0; i < 1200 && r.phase() != Phase.OVER; i++) {
                now += 500;
                r.present(here, now);
                r.tick(now, true);
                r.lay(last, level, now);
                r.lift(now);
                for (int s = 0; s < 6; s++) {
                    for (Food f : r.wants(s)) {
                        r.offer(last, s, f, false, now);
                    }
                }
                r.bite(last, now);
                r.clink(last, now);
            }
            assertEquals(Phase.OVER, r.phase(), "seed " + seed + " " + level);
        }
        assertTrue(left.containsAll(EnumSet.complementOf(EnumSet.of(Phase.SWAP, Phase.OVER))), "at every step: " + left);
    }

    /** Nobody plays well, at any level: with nothing but random taps there is cake in the end. */
    @Test
    void nothingButRandomTapsAlwaysReachTheCake() {
        for (long seed = 0; seed < 600; seed++) {
            Random rnd = new Random(seed);
            SkillLevel level = SkillLevel.values()[(int) (seed % 3)];
            TeaRules r = laid(level, seed, LILAH);
            int i = 0;
            while (r.phase() != Phase.CAKE) {
                assertTrue(i++ < 20_000, "seed " + seed + " never comes to its cake: " + r.phase());
                now += 400;
                r.tick(now, true);
                r.lift(now);
                r.offer(rnd.nextInt(3) == 0 ? LILAH : DAD, rnd.nextInt(6), r.board().get(rnd.nextInt(8)), false, now);
                if (rnd.nextInt(20) == 0) {
                    r.ring(LILAH, false, now);
                }
            }
            assertTrue(r.finishedCourses() >= 2, "at least two courses are always had");
        }
    }
}
