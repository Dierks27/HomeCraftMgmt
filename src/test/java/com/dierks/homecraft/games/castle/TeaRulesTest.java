package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.TeaRules.Answer;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Guest;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tea party on paper: every level can be finished by one and by two; the turtle's wishes stay to be seen, the
 * rabbit's have to be remembered; a wrong food changes nothing; nobody who has gone is waited for; and whatever anybody
 * does, in whatever order, there is always a way to the end.
 */
class TeaRulesTest {

    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);

    private long now = 1000;

    private TeaRules laid(SkillLevel level, long seed, UUID... who) {
        TeaRules r = new TeaRules(new Random(seed));
        lay(r, level, who);
        return r;
    }

    private void lay(TeaRules r, SkillLevel level, UUID... who) {
        for (int i = 1; i <= TeaRules.LAYING; i++) {
            assertEquals(i, r.lay(who[i % who.length], level, now));
        }
        assertEquals(Phase.SERVING, r.phase());
        assertEquals(0, r.lay(who[0], level, now), "nothing more to lay");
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

    private void serveAll(TeaRules r, UUID who) {
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            for (Food f : r.wants(seat)) {
                assertEquals(Answer.RIGHT, r.offer(who, seat, f, now));
            }
        }
    }

    @Test
    void aPartyForOneOnEveryLevel() {
        int[] guests = {2, 3, 4};
        for (SkillLevel l : SkillLevel.values()) {
            for (long seed = 0; seed < 200; seed++) {
                TeaRules r = laid(l, seed, LILAH);
                assertEquals(guests[l.ordinal()], guests(r).size());
                Set<Food> all = EnumSet.noneOf(Food.class);
                for (int g : guests(r)) {
                    List<Food> w = r.wants(g);
                    assertEquals(l == SkillLevel.HARD ? 2 : 1, w.size());
                    if (l == SkillLevel.HARD) {
                        assertEquals(1, w.stream().filter(Food::drink).count(), "a treat and a drink: " + w);
                    }
                    assertTrue(all.add(w.get(0)), "no two want the same treat");
                }
                assertTrue(r.place(LILAH) >= 0 && r.animal(r.place(LILAH)) == null, "a place of her own");
                serveAll(r, LILAH);
                assertEquals(Phase.CAKE, r.phase());
                assertEquals(List.of(2, 1, 0), List.of(r.bite(LILAH, now), r.bite(LILAH, now), r.bite(LILAH, now)));
                assertEquals(Phase.CHEERS, r.phase());
                assertFalse(r.clink(LILAH, now + TeaRules.CUPS_MS - 1), "the cups are only coming");
                now += TeaRules.CUPS_MS;
                assertTrue(r.clink(LILAH, now));
                assertEquals(Phase.OVER, r.phase());
                assertEquals(Set.of(LILAH), r.earned());
                Set<Guest> last = came(r);
                r.clear();
                assertEquals(Phase.BARE, r.phase());
                lay(r, l, LILAH);
                assertNotEquals(last, came(r), "never the same animals twice running");
            }
        }
    }

    private static Set<Guest> came(TeaRules r) {
        Set<Guest> out = new HashSet<>();
        guests(r).forEach(g -> out.add(r.animal(g)));
        return out;
    }

    @Test
    void onTheTurtleTheWishesStayAndOnTheRabbitTheyHaveToBeRemembered() {
        TeaRules easy = laid(SkillLevel.EASY, 1, LILAH);
        easy.atSideboard(LILAH);
        now += 600_000;
        guests(easy).forEach(g -> assertTrue(easy.open(g, LILAH, now), "the turtle's stay"));

        TeaRules r = laid(SkillLevel.NORMAL, 1, LILAH);
        int g = guests(r).get(0);
        assertTrue(r.open(g, LILAH, now));
        r.atSideboard(LILAH);
        guests(r).forEach(i -> assertFalse(r.open(i, LILAH, now), "she is at the sideboard: now remember"));
        assertEquals(Answer.SHOWN, r.offer(LILAH, g, null, now), "an empty hand asks again");
        assertTrue(r.open(g, LILAH, now));
        assertFalse(r.open(guests(r).get(1), LILAH, now), "only that one");
        assertFalse(r.open(g, LILAH, now + TeaRules.RABBIT_MS), "and it closes by itself");

        TeaRules fox = laid(SkillLevel.HARD, 1, LILAH);
        fox.show(guests(fox).get(0), LILAH, now);
        assertFalse(fox.open(guests(fox).get(0), LILAH, now + TeaRules.FOX_MS), "sooner on the fox");
        assertTrue(TeaRules.FOX_MS < TeaRules.RABBIT_MS);
    }

    @Test
    void aWrongFoodChangesNothingAndThreeInARowBringHelp() {
        TeaRules r = laid(SkillLevel.NORMAL, 3, LILAH);
        int g = guests(r).get(0);
        Food right = r.wants(g).get(0);
        Food wrong = Food.values()[(right.ordinal() + 1) % Food.values().length];
        r.atSideboard(LILAH);
        for (int i = 1; i <= 3; i++) {
            assertFalse(r.helped());
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, now));
            assertEquals(List.of(right), r.wants(g), "it still wants what it wanted");
            assertTrue(r.open(g, LILAH, now), "and shows it again");
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, now + 600));
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, now + 1200), "a small hand taps three times");
            now += 1200 + TeaRules.SAME_MS;
        }
        assertTrue(r.helped(), "after the third every wish stays");
        r.atSideboard(LILAH);
        guests(r).forEach(i -> assertTrue(r.open(i, LILAH, now + 600_000)));
        assertEquals(Answer.RIGHT, r.offer(LILAH, g, right, now));
        assertEquals(Answer.NOTHING, r.offer(LILAH, g, right, now), "served once, however often it is tapped");
        assertTrue(r.helped(), "for the rest of the party");
        r.clear();
        assertFalse(r.helped());

        lay(r, SkillLevel.NORMAL, LILAH);
        int a = guests(r).get(0);
        Food fine = r.wants(a).get(0);
        Food not = Food.values()[(fine.ordinal() + 1) % Food.values().length];
        r.offer(LILAH, a, not, now);
        now += TeaRules.SAME_MS;
        r.offer(LILAH, a, not, now);
        r.offer(LILAH, a, fine, now);
        int b = guests(r).get(1);
        r.offer(LILAH, b, Food.values()[(r.wants(b).get(0).ordinal() + 1) % Food.values().length], now);
        assertFalse(r.helped(), "three in a row, not three in all");
    }

    @Test
    void forTwoBothEatAndBothCupsClinkInAnyOrder() {
        TeaRules r = laid(SkillLevel.NORMAL, 5, LILAH, DAD);
        assertNotEquals(r.place(LILAH), r.place(DAD));
        serveAll(r, LILAH);
        assertEquals(Phase.CAKE, r.phase());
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
        assertEquals(Set.of(LILAH), r.earned(), "he laid the table but served nobody");
    }

    @Test
    void aPlayerSitsDownAndWishes() {
        TeaRules r = laid(SkillLevel.HARD, 9, LILAH);
        int guest = guests(r).get(0);
        assertFalse(r.wish(DAD, guest, Food.TOAST, now), "an animal sits there");
        assertFalse(r.wish(DAD, r.place(LILAH), Food.TOAST, now), "that is hers");
        int seat = r.free(4) ? 4 : 5;
        assertTrue(r.wish(DAD, seat, Food.TOAST, now));
        assertEquals(DAD, r.guest(seat));
        r.atSideboard(LILAH);
        assertTrue(r.open(seat, LILAH, now + 600_000), "his wish stays to be seen, whatever the level");
        assertTrue(r.wish(DAD, seat, Food.DONUT, now), "he may think again");
        assertEquals(List.of(Food.DONUT), r.wants(seat));
        assertEquals(Answer.SHOWN, r.offer(DAD, seat, Food.DONUT, now), "nobody serves themselves");
        for (int g : guests(r)) {
            for (Food f : r.wants(g)) {
                r.offer(LILAH, g, f, now);
            }
        }
        assertEquals(Phase.SERVING, r.phase(), "he is still waiting");
        assertEquals(Answer.WRONG, r.offer(LILAH, seat, Food.TOAST, now));
        assertEquals(Answer.RIGHT, r.offer(LILAH, seat, Food.DONUT, now));
        assertFalse(r.maySit(DAD, seat), "he has eaten");
        assertEquals(Phase.CAKE, r.phase());
        assertEquals(Set.of(DAD, LILAH), r.earned());
    }

    @Test
    void nobodyWhoHasGoneIsWaitedFor() {
        // out of the castle, with a wish of his own open
        TeaRules r = laid(SkillLevel.EASY, 2, LILAH);
        r.wish(DAD, 5, Food.TOAST, now);
        serveAnimals(r, LILAH);
        assertEquals(Phase.SERVING, r.phase());
        r.left(DAD, now);
        assertEquals(Phase.CAKE, r.phase());
        assertNull(r.guest(5));
        // off in the garden while the cake is eaten
        TeaRules t = laid(SkillLevel.EASY, 2, LILAH, DAD);
        serveAnimals(t, DAD);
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
        TeaRules u = laid(SkillLevel.EASY, 2, LILAH);
        serveAnimals(u, LILAH);
        u.present(List.of(), now);
        assertEquals(Phase.CAKE, u.phase());
        assertEquals(2, u.bite(DAD, now), "somebody else may eat instead");
    }

    /** Dad tapped the pot once to show her how, and stands there with his telephone. */
    @Test
    void whoeverDoesNothingIsNotWaitedForLong() {
        TeaRules r = laid(SkillLevel.EASY, 4, DAD, LILAH);
        serveAnimals(r, LILAH);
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
        TeaRules t = laid(SkillLevel.EASY, 4, DAD, LILAH);
        serveAnimals(t, LILAH);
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
        TeaRules r = laid(SkillLevel.EASY, 6, LILAH, DAD);
        assertTrue(r.wish(LILAH, r.place(LILAH), Food.TOAST, now));
        assertEquals(Answer.SHOWN, r.offer(LILAH, r.place(LILAH), Food.TOAST, now), "the animals first");
        serveAnimals(r, DAD);
        assertEquals(Phase.SERVING, r.phase());
        assertEquals(Answer.SHOWN, r.offer(LILAH, r.place(LILAH), null, now));
        assertEquals(Answer.RIGHT, r.offer(LILAH, r.place(LILAH), Food.TOAST, now), "then she may fetch it herself");
        assertEquals(Phase.CAKE, r.phase());
        // and when nobody does anything at all, she gets up
        TeaRules t = laid(SkillLevel.EASY, 6, LILAH, DAD);
        t.wish(LILAH, t.place(LILAH), Food.TOAST, now);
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
        assertEquals(Phase.CAKE, t.phase());
        assertTrue(t.place(LILAH) >= 0, "with a cake at her place");
    }

    @Test
    void whoeverSitsDownElsewhereLeavesAFreeStool() {
        TeaRules r = laid(SkillLevel.EASY, 6, LILAH, DAD);
        assertTrue(r.wish(DAD, 1, Food.TOAST, now));
        r.offer(LILAH, 1, Food.TOAST, now);
        assertFalse(r.maySit(DAD, 1), "he has eaten");
        assertTrue(r.wish(DAD, 0, Food.DONUT, now));
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            assertEquals(r.free(seat), r.free(seat) && r.maySit(LILAH, seat), "a free stool is one to sit on: " + seat);
        }
        assertTrue(r.free(1));
    }

    /** Whoever taps the pot: the party is for the gentlest in the room, also when she comes in while it is laid. */
    @Test
    void aGentlerPlayerWhoComesWhileItIsLaidMakesItGentler() {
        for (long seed = 0; seed < 100; seed++) {
            TeaRules r = new TeaRules(new Random(seed));
            r.lay(DAD, SkillLevel.HARD, now);
            r.lay(DAD, SkillLevel.HARD, now);
            assertEquals(4, guests(r).size());
            assertEquals(3, r.lay(LILAH, seed % 2 == 0 ? SkillLevel.EASY : SkillLevel.NORMAL, now));
            assertEquals(seed % 2 == 0 ? 2 : 3, guests(r).size());
            Set<Food> all = EnumSet.noneOf(Food.class);
            for (int g : guests(r)) {
                assertEquals(1, r.wants(g).size());
                assertTrue(all.add(r.wants(g).get(0)), "no two want the same");
            }
            r.lay(DAD, SkillLevel.HARD, now);
            r.lay(DAD, SkillLevel.HARD, now);
            assertEquals(seed % 2 == 0 ? SkillLevel.EASY : SkillLevel.NORMAL, r.level(), "never harder again");
            serveAnimals(r, LILAH);
            assertEquals(Phase.CAKE, r.phase());
            Set<Guest> last = came(r);
            r.clear();
            r.lay(DAD, r.level(), now);
            assertNotEquals(last, came(r));
        }
    }

    /** Two on the rabbit: Dad's errand shuts nothing she is looking at. */
    @Test
    void eachLooksForThemselves() {
        TeaRules r = laid(SkillLevel.NORMAL, 1, LILAH, DAD);
        int g = guests(r).get(0);
        now += 60_000;
        assertFalse(r.open(g, LILAH, now));
        r.offer(LILAH, g, null, now);
        assertTrue(r.open(g, LILAH, now));
        assertFalse(r.open(g, DAD, now), "he didn't ask");
        r.atSideboard(DAD);
        assertTrue(r.open(g, LILAH, now + 4000));
        r.atSideboard(LILAH);
        assertFalse(r.open(g, LILAH, now));
        r.showAll(g, now);
        assertTrue(r.open(g, LILAH, now) && r.open(g, DAD, now), "somebody sits down: everybody sees it");
    }

    private void serveAnimals(TeaRules r, UUID who) {
        for (int g : guests(r)) {
            for (Food f : r.wants(g)) {
                assertEquals(Answer.RIGHT, r.offer(who, g, f, now));
            }
        }
    }

    /** Four players tap at random, wander off, leave and come back; then one alone plays it to its end. */
    @Test
    void whateverAnybodyDoesTheEndCanBeReached() {
        UUID[] who = {LILAH, DAD, new UUID(0, 3), new UUID(0, 4)};
        for (long seed = 0; seed < 4000; seed++) {
            Random rnd = new Random(seed);
            TeaRules r = new TeaRules(rnd);
            int steps = rnd.nextInt(80);
            for (int i = 0; i < steps && r.phase() != Phase.OVER; i++) {
                UUID p = who[rnd.nextInt(who.length)];
                Phase before = r.phase();
                now += rnd.nextInt(3000);
                Food f = Food.values()[rnd.nextInt(8)];
                switch (rnd.nextInt(9)) {
                    case 0 -> r.left(p, now);
                    case 1 -> r.present(rnd.nextBoolean() ? List.of() : List.of(p), now);
                    case 2 -> r.wish(p, rnd.nextInt(6), f, now);
                    case 3 -> r.bite(p, now);
                    case 4 -> r.clink(p, now);
                    case 5 -> r.atSideboard(p);
                    case 6, 7 -> r.offer(p, rnd.nextInt(6), rnd.nextInt(4) == 0 ? null : f, now);
                    default -> r.lay(p, SkillLevel.values()[rnd.nextInt(3)], now);
                }
                assertTrue(r.phase().ordinal() >= before.ordinal(), "it never goes back");
                Set<Integer> taken = new HashSet<>();
                for (UUID id : r.players()) {
                    if (r.place(id) >= 0) {
                        assertTrue(taken.add(r.place(id)), "a stool each");
                        assertNull(r.animal(r.place(id)), "and none an animal's");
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
            List<UUID> here = seed % 2 == 0 ? List.of(last) : List.of(who[(int) (seed / 2 % 4)], last);
            for (int i = 0; i < 80 && r.phase() != Phase.OVER; i++) {
                now += 1000;
                r.present(here, now);
                r.lay(last, SkillLevel.NORMAL, now);
                for (int s = 0; s < 6; s++) {
                    for (Food f : r.wants(s)) {
                        r.offer(last, s, f, now);
                    }
                }
                r.bite(last, now);
                r.clink(last, now);
            }
            assertEquals(Phase.OVER, r.phase(), "seed " + seed);
        }
    }
}
