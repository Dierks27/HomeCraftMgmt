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
        easy.atSideboard();
        now += 600_000;
        guests(easy).forEach(g -> assertTrue(easy.open(g, now), "the turtle's stay"));

        TeaRules r = laid(SkillLevel.NORMAL, 1, LILAH);
        int g = guests(r).get(0);
        assertTrue(r.open(g, now));
        r.atSideboard();
        guests(r).forEach(i -> assertFalse(r.open(i, now), "she is at the sideboard: now remember"));
        assertEquals(Answer.SHOWN, r.offer(LILAH, g, null, now), "an empty hand asks again");
        assertTrue(r.open(g, now));
        assertFalse(r.open(guests(r).get(1), now), "only that one");
        assertFalse(r.open(g, now + TeaRules.RABBIT_MS), "and it closes by itself");

        TeaRules fox = laid(SkillLevel.HARD, 1, LILAH);
        fox.show(guests(fox).get(0), now);
        assertFalse(fox.open(guests(fox).get(0), now + TeaRules.FOX_MS), "sooner on the fox");
        assertTrue(TeaRules.FOX_MS < TeaRules.RABBIT_MS);
    }

    @Test
    void aWrongFoodChangesNothingAndThreeInARowBringHelp() {
        TeaRules r = laid(SkillLevel.NORMAL, 3, LILAH);
        int g = guests(r).get(0);
        Food right = r.wants(g).get(0);
        Food wrong = Food.values()[(right.ordinal() + 1) % Food.values().length];
        r.atSideboard();
        for (int i = 1; i <= 3; i++) {
            assertFalse(r.helped());
            assertEquals(Answer.WRONG, r.offer(LILAH, g, wrong, now));
            assertEquals(List.of(right), r.wants(g), "it still wants what it wanted");
            assertTrue(r.open(g, now), "and shows it again");
        }
        assertTrue(r.helped(), "after the third every wish stays");
        r.atSideboard();
        guests(r).forEach(i -> assertTrue(r.open(i, now + 600_000)));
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
        assertFalse(r.wish(DAD, guest, Food.TOAST), "an animal sits there");
        assertFalse(r.wish(DAD, r.place(LILAH), Food.TOAST), "that is hers");
        int seat = r.free(4) ? 4 : 5;
        assertTrue(r.wish(DAD, seat, Food.TOAST));
        assertEquals(DAD, r.guest(seat));
        r.atSideboard();
        assertTrue(r.open(seat, now + 600_000), "his wish stays to be seen, whatever the level");
        assertTrue(r.wish(DAD, seat, Food.DONUT), "he may think again");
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
        r.wish(DAD, 5, Food.TOAST);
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
        t.clink(LILAH, now);
        assertEquals(Phase.OVER, t.phase());
        // everybody off: it waits, and whoever comes back goes on
        TeaRules u = laid(SkillLevel.EASY, 2, LILAH);
        serveAnimals(u, LILAH);
        u.present(List.of(), now);
        assertEquals(Phase.CAKE, u.phase());
        assertEquals(2, u.bite(DAD, now), "somebody else may eat instead");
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
                    case 2 -> r.wish(p, rnd.nextInt(6), f);
                    case 3 -> r.bite(p, now);
                    case 4 -> r.clink(p, now);
                    case 5 -> r.atSideboard();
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
            for (int i = 0; i < 60 && r.phase() != Phase.OVER; i++) { // she is alone in the room now, and taps on
                now += 1000;
                r.present(List.of(last), now);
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
