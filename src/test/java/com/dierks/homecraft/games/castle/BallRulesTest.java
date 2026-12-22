package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.BallRules.Colour;
import com.dierks.homecraft.games.castle.BallRules.Event;
import com.dierks.homecraft.games.castle.BallRules.Phase;
import com.dierks.homecraft.games.castle.BallRules.What;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ball's rules by themselves: every pattern, every way of standing about, and nobody who can hold it up. */
class BallRulesTest {

    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);
    private static final UUID GRAN = new UUID(0, 3);

    /** A floor and who is where. */
    private static final class Floor {
        final BallRules rules;
        final Map<UUID, Integer> room = new LinkedHashMap<>();
        final List<Event> events = new ArrayList<>();

        Floor(long seed) {
            rules = new BallRules(new Random(seed));
        }

        Floor run(int ticks) {
            for (int i = 0; i < ticks; i++) {
                List<Event> now = rules.tick(room);
                events.addAll(now);
            }
            return this;
        }

        boolean saw(What w) {
            return events.stream().anyMatch(e -> e.what() == w);
        }

        long count(What w) {
            return events.stream().filter(e -> e.what() == w).count();
        }

        /** Everybody in the room to where they begin, and the first pattern shown. */
        void begin(SkillLevel level, UUID... who) {
            for (UUID id : who) {
                room.put(id, -1);
            }
            rules.call(level);
            run(1);
            for (int i = 0; i < who.length && i < 2; i++) {
                room.put(who[i], rules.start(Colour.values()[i]));
            }
            run(1);
            assertEquals(Phase.SHOW, rules.phase());
            rules.shown();
        }

        /** Every dancer to where they should be, and what follows is shown. */
        void step() {
            for (Colour c : Colour.values()) {
                if (rules.dancer(c) != null) {
                    room.put(rules.dancer(c), rules.target(c));
                }
            }
            run(1);
            if (rules.phase() == Phase.SHOW) {
                rules.shown();
            }
        }
    }

    @Test
    void theTurnedFloorIsTheSameFloor() {
        Set<Integer> all = new HashSet<>();
        for (int t = 0; t < BallRules.TILES; t++) {
            all.add(BallRules.turned(t));
            assertEquals(t, BallRules.turned(BallRules.turned(t)));
            for (int u = 0; u < BallRules.TILES; u++) {
                assertEquals(BallRules.beside(t, u), BallRules.beside(BallRules.turned(t), BallRules.turned(u)));
            }
        }
        assertEquals(9, all.size());
        assertEquals(BallRules.MIDDLE, BallRules.turned(BallRules.MIDDLE));
        assertFalse(BallRules.beside(2, 3));
        assertTrue(BallRules.beside(0, 4) && BallRules.beside(1, 5) && !BallRules.beside(0, 2));
    }

    @Test
    void groupsAreAsLongAsTheLevelSays() {
        assertEquals(1, BallRules.size(SkillLevel.EASY, 5));
        for (int s = 0; s < 12; s += 3) {
            assertEquals(3, BallRules.size(SkillLevel.NORMAL, s));
        }
        assertEquals(3, BallRules.size(SkillLevel.HARD, 0));
        assertEquals(4, BallRules.size(SkillLevel.HARD, 3));
        assertEquals(5, BallRules.size(SkillLevel.HARD, 7));
        assertEquals(2, BallRules.size(SkillLevel.NORMAL, 10), "after a gentler start there may be fewer left");
    }

    /** Every pattern can be walked tile to tile, alone and for two, and two never cross or meet before the end. */
    @Test
    void everyPatternCanBeDanced() {
        for (SkillLevel level : SkillLevel.values()) {
            for (int two = 0; two < 2; two++) {
                Set<List<Integer>> different = new HashSet<>();
                for (long seed = 0; seed < 400; seed++) {
                    Floor f = new Floor(seed);
                    if (two == 1) {
                        f.begin(level, LILAH, DAD);
                    } else {
                        f.begin(level, LILAH);
                    }
                    List<Integer> walked = new ArrayList<>();
                    int last = BallRules.START;
                    for (int s = 0; s < BallRules.STEPS; s++) {
                        assertEquals(s, f.rules.step());
                        int t = f.rules.target(Colour.PINK);
                        assertTrue(BallRules.beside(last, t), level + ": from " + last + " to " + t);
                        if (two == 1) {
                            int his = f.rules.target(Colour.BLUE);
                            assertEquals(8 - t, his);
                            assertNotEquals(t, his, "they never meet");
                            assertNotEquals(last, his, "nor go where the other just was");
                        }
                        walked.add(t);
                        last = t;
                        f.step();
                    }
                    assertEquals(Phase.GOLD, f.rules.phase());
                    different.add(walked);
                    f.step();
                    assertEquals(Phase.FINALE, f.rules.phase());
                    assertEquals(two + 1, f.rules.danced().size());
                    assertEquals(0, f.count(What.WRONG));
                }
                assertTrue(different.size() > 300, "a new one every time: " + different.size());
            }
        }
    }

    @Test
    void theTurtlesTileGlowsAndTheOthersAreRemembered() {
        Floor easy = new Floor(1);
        easy.begin(SkillLevel.EASY, LILAH);
        assertTrue(easy.rules.glows() && easy.rules.single());
        assertFalse(easy.rules.again());
        Floor normal = new Floor(1);
        normal.begin(SkillLevel.NORMAL, LILAH);
        assertFalse(normal.rules.glows());
        assertEquals(List.of(0, 1, 2), normal.rules.todo());
        normal.step();
        assertEquals(List.of(1, 2), normal.rules.todo());
        assertTrue(normal.rules.again());
        assertEquals(Phase.SHOW, normal.rules.phase());
        assertEquals(1, normal.rules.step(), "nothing is undone");
    }

    private static int wrongFor(Floor f, UUID who) {
        for (int t = 0; t < BallRules.TILES; t++) {
            if (t != f.rules.target(f.rules.colour(who)) && t != f.room.get(who)) {
                return t;
            }
        }
        throw new AssertionError();
    }

    @Test
    void crossingATileIsNoMistakeAndStayingOnOneIsOnlyABoop() {
        Floor f = new Floor(3);
        f.begin(SkillLevel.NORMAL, LILAH);
        f.run(BallRules.AGAIN / 2); // where she stands anyway is no mistake
        assertFalse(f.saw(What.WRONG));
        int wrong = wrongFor(f, LILAH);
        f.room.put(LILAH, wrong);
        f.run(BallRules.SETTLE - 2);
        f.room.put(LILAH, -1);
        f.run(3);
        assertFalse(f.saw(What.WRONG), "she only crossed it");
        f.room.put(LILAH, wrong);
        f.run(BallRules.SETTLE + 2);
        assertEquals(1, f.count(What.WRONG));
        assertEquals(Phase.SHOW, f.rules.phase(), "it is shown again");
        assertEquals(0, f.rules.step());
        f.rules.shown();
        f.run(BallRules.SETTLE * 3);
        assertEquals(1, f.count(What.WRONG), "she still stands there: that is the same one");
        f.step();
        assertEquals(1, f.rules.step());
    }

    @Test
    void threeMistakesInARowMakeTheRestOfTheGroupGlow() {
        Floor f = new Floor(4);
        f.begin(SkillLevel.HARD, LILAH);
        f.step();
        for (int i = 0; i < 3; i++) {
            assertFalse(f.rules.glows(), "" + i);
            f.room.put(LILAH, wrongFor(f, LILAH));
            f.run(BallRules.SETTLE + 2);
            f.rules.shown();
        }
        assertEquals(3, f.count(What.WRONG));
        assertTrue(f.saw(What.HELP) && f.rules.glows());
        f.step();
        assertTrue(f.rules.glows(), "to the end of the group");
        f.step();
        assertFalse(f.rules.glows(), "the next one is to be remembered again");
        assertEquals(4, f.rules.todo().size());
    }

    @Test
    void theSameWrongTileTwiceAtOnceIsOneMistake() {
        Floor f = new Floor(5);
        f.begin(SkillLevel.NORMAL, LILAH);
        int wrong = wrongFor(f, LILAH);
        for (int i = 0; i < 4; i++) {
            f.room.put(LILAH, wrong);
            f.run(BallRules.SETTLE + 1);
            f.rules.shown();
            f.room.put(LILAH, -1);
            f.run(2);
        }
        assertEquals(4, f.count(What.WRONG));
        assertFalse(f.saw(What.HELP));
    }

    @Test
    void nothingIsTimedAndWhatWasForgottenIsShownAgain() {
        Floor f = new Floor(6);
        f.begin(SkillLevel.NORMAL, LILAH);
        f.room.put(LILAH, -1);
        int shows = 0;
        for (int i = 0; i < 40; i++) {
            f.run(BallRules.AGAIN);
            assertEquals(Phase.SHOW, f.rules.phase());
            f.rules.shown();
            shows++;
        }
        assertEquals(shows + 1, f.count(What.SHOW));
        f.step();
        assertEquals(1, f.rules.step(), "minutes later it goes on as if nothing had been");
        Floor easy = new Floor(6);
        easy.begin(SkillLevel.EASY, LILAH);
        easy.room.put(LILAH, -1);
        easy.run(20_000);
        assertEquals(Phase.DANCE, easy.rules.phase());
        assertTrue(easy.rules.glows());
    }

    @Test
    void forTwoBothMustStandRightAtOnceInAnyOrder() {
        Floor f = new Floor(7);
        f.begin(SkillLevel.NORMAL, LILAH, DAD);
        assertEquals(Colour.PINK, f.rules.colour(LILAH));
        assertEquals(Colour.BLUE, f.rules.colour(DAD));
        f.room.put(DAD, f.rules.target(Colour.BLUE));
        f.run(5);
        assertEquals(0, f.rules.step());
        assertTrue(f.rules.there(Colour.BLUE) && !f.rules.there(Colour.PINK));
        assertEquals(List.of(new Event(What.THERE, DAD, f.rules.target(Colour.BLUE))),
                f.events.stream().filter(e -> e.what() == What.THERE).toList());
        f.room.put(DAD, BallRules.MIDDLE); // he had it: wandering off is no mistake, but he must come back
        f.room.put(LILAH, f.rules.target(Colour.PINK));
        f.run(BallRules.SETTLE * 2);
        assertEquals(0, f.rules.step());
        assertEquals(0, f.count(What.WRONG));
        f.room.put(DAD, f.rules.target(Colour.BLUE));
        f.run(1);
        assertEquals(1, f.rules.step());
    }

    @Test
    void onTheFoxEachOfTwoSeesEveryOtherStep() {
        Floor f = new Floor(8);
        f.begin(SkillLevel.HARD, LILAH, DAD);
        for (int s : f.rules.todo()) {
            assertNotEquals(f.rules.shownTo(s, LILAH), f.rules.shownTo(s, DAD));
            assertTrue(f.rules.shownTo(s, GRAN), "whoever watches sees it all");
        }
        Floor alone = new Floor(8);
        alone.begin(SkillLevel.HARD, LILAH);
        alone.rules.todo().forEach(s -> assertTrue(alone.rules.shownTo(s, LILAH)));
        Floor rabbit = new Floor(8);
        rabbit.begin(SkillLevel.NORMAL, LILAH, DAD);
        rabbit.rules.todo().forEach(s -> assertTrue(rabbit.rules.shownTo(s, LILAH) && rabbit.rules.shownTo(s, DAD)));
    }

    @Test
    void oneOfTwoWhoOnlyWatchesIsNotWaitedForLong() {
        Floor f = new Floor(9);
        f.room.put(LILAH, -1);
        f.room.put(DAD, -1);
        f.rules.call(SkillLevel.EASY);
        f.run(1);
        assertEquals(BallRules.START, f.rules.start(Colour.PINK));
        assertEquals(1, f.rules.start(Colour.BLUE));
        f.room.put(LILAH, BallRules.START);
        f.run(BallRules.CALLING - 2);
        assertEquals(Phase.CALL, f.rules.phase());
        assertTrue(f.rules.there(Colour.PINK) && !f.rules.there(Colour.BLUE));
        assertEquals(1, f.count(What.THERE), "she is told that she stands right");
        f.run(4);
        assertEquals(Phase.SHOW, f.rules.phase());
        assertNull(f.rules.dancer(Colour.BLUE));
        assertFalse(f.rules.two());
    }

    @Test
    void whoeverStandsOnTheBlueOneIsBlue() {
        Floor f = new Floor(9);
        f.room.put(LILAH, -1);
        f.room.put(DAD, -1);
        f.rules.call(SkillLevel.EASY);
        f.run(1);
        f.room.put(LILAH, 1);
        f.run(BallRules.CALLING + 2);
        assertEquals(Colour.BLUE, f.rules.colour(LILAH));
        f.rules.shown();
        for (int i = 0; i < BallRules.STEPS + 1; i++) {
            f.step();
        }
        assertEquals(Phase.FINALE, f.rules.phase(), "she can dance it alone on blue as well");
    }

    @Test
    void aSecondDancerComesInBetweenTwoGroupsAndNotInOne() {
        Floor f = new Floor(10);
        f.begin(SkillLevel.NORMAL, LILAH);
        f.step();
        f.room.put(DAD, 0);
        f.run(BallRules.JOIN + 2);
        f.step();
        assertFalse(f.rules.two());
        f.step();
        assertTrue(f.rules.two(), "with the next group");
        assertTrue(f.saw(What.JOINED));
        while (f.rules.phase() == Phase.DANCE) {
            assertNotEquals(BallRules.MIDDLE, f.rules.target(Colour.PINK));
            f.step();
        }
        assertEquals(12, f.rules.step());
    }

    /** At any step, a partner may leave the castle, walk off or fall asleep: the other always comes to the end. */
    @Test
    void aPartnerGoneAtAnyStepNeverHoldsItUp() {
        for (SkillLevel level : SkillLevel.values()) {
            for (int at = 0; at <= BallRules.STEPS; at++) {
                for (int how = 0; how < 3; how++) {
                    Floor f = new Floor(at * 3 + how);
                    f.begin(level, LILAH, DAD);
                    for (int i = 0; i < at; i++) {
                        f.step();
                    }
                    UUID gone = at % 2 == 0 ? DAD : LILAH;
                    UUID stays = at % 2 == 0 ? LILAH : DAD;
                    int step = f.rules.step();
                    if (how == 0) {
                        f.room.remove(gone);
                        f.rules.left(gone);
                    } else if (how == 1) {
                        f.room.put(gone, -1);
                    }
                    f.room.put(stays, f.rules.target(f.rules.colour(stays)));
                    f.run(how == 0 ? 1 : how == 1 ? BallRules.AWAY + 2 : 1);
                    for (int i = 0; i < 4 && f.rules.step() == step && f.rules.phase() != Phase.FINALE; i++) {
                        if (f.rules.phase() == Phase.SHOW) {
                            f.rules.shown(); // meanwhile it was shown again
                        }
                        f.run(BallRules.IDLE / 3);
                    }
                    assertTrue(f.rules.step() == step + 1 || f.rules.phase() == Phase.FINALE, level + " " + at + " " + how);
                    assertNull(f.rules.colour(gone), level + " " + at + " " + how);
                    if (f.rules.phase() == Phase.SHOW) {
                        f.rules.shown();
                    }
                    for (int i = 0; i < 13 && f.rules.phase() != Phase.FINALE; i++) {
                        f.step();
                    }
                    assertEquals(Phase.FINALE, f.rules.phase());
                }
            }
        }
    }

    @Test
    void whoeverIsOnTheFloorTakesThePlaceOfOneWhoIsNot() {
        Floor f = new Floor(11);
        f.begin(SkillLevel.NORMAL, DAD);
        f.step();
        f.room.put(DAD, -1); // you do it
        f.room.put(LILAH, 0);
        f.run(BallRules.TAKEN + 2);
        assertEquals(LILAH, f.rules.dancer(Colour.PINK));
        assertEquals(Phase.SHOW, f.rules.phase(), "she has seen none of it");
        f.rules.shown();
        while (f.rules.phase() != Phase.FINALE) {
            f.step();
        }
        assertEquals(Set.of(DAD, LILAH), Set.copyOf(f.rules.danced()), "he danced a step as well");
    }

    @Test
    void theOnlyDancerLeftTheCastleAndAnotherGoesOn() {
        Floor f = new Floor(12);
        f.begin(SkillLevel.EASY, LILAH);
        f.step();
        f.room.remove(LILAH);
        f.rules.left(LILAH);
        f.room.put(DAD, (f.rules.target(Colour.PINK) + 1) % 9);
        f.run(BallRules.JOIN + 3);
        assertEquals(DAD, f.rules.dancer(Colour.PINK));
        assertEquals(1, f.rules.step());
        assertEquals(List.of(), List.copyOf(f.rules.danced()));
    }

    @Test
    void itGetsGentlerAndNeverHarder() {
        Floor f = new Floor(13);
        f.begin(SkillLevel.HARD, DAD);
        f.rules.gentler(SkillLevel.NORMAL);
        f.rules.gentler(SkillLevel.HARD);
        assertEquals(SkillLevel.NORMAL, f.rules.level());
        f.step();
        f.step();
        f.step();
        assertEquals(3, f.rules.todo().size());
        f.rules.gentler(SkillLevel.EASY);
        f.step();
        f.step();
        f.step();
        assertTrue(f.rules.single());
    }

    @Test
    void anEmptyRoomEndsIt() {
        Floor f = new Floor(14);
        f.begin(SkillLevel.NORMAL, LILAH);
        f.step();
        f.room.clear();
        f.run(BallRules.EMPTY - 1);
        assertNotEquals(Phase.REST, f.rules.phase());
        f.room.put(LILAH, -1); // back in time: it is where it was
        f.run(5);
        assertEquals(1, f.rules.step());
        f.room.clear();
        f.run(BallRules.EMPTY + 1);
        assertEquals(Phase.REST, f.rules.phase());
        assertEquals(1, f.count(What.ENDED));
        assertEquals(0, f.rules.step());
    }

    /** Whatever three people do on the floor, nothing breaks, and whoever then dances properly comes to the end. */
    @Test
    void anythingAtAllAndThenItCanStillBeFinished() {
        for (long seed = 0; seed < 1500; seed++) {
            Random r = new Random(seed);
            Floor f = new Floor(seed);
            f.rules.call(SkillLevel.values()[r.nextInt(3)]);
            List<UUID> all = List.of(LILAH, DAD, GRAN);
            for (int i = 0; i < 120; i++) {
                UUID who = all.get(r.nextInt(3));
                switch (r.nextInt(8)) {
                    case 0 -> f.room.put(who, -1);
                    case 1 -> {
                        f.room.remove(who);
                        if (r.nextBoolean()) {
                            f.rules.left(who);
                        }
                    }
                    case 2 -> f.rules.again();
                    case 3, 4 -> {
                        Colour c = f.rules.colour(who);
                        f.room.put(who, c != null && f.rules.target(c) >= 0 ? f.rules.target(c) : r.nextInt(9));
                    }
                    default -> f.room.put(who, r.nextInt(9));
                }
                f.run(r.nextInt(60));
                if (f.rules.phase() == Phase.SHOW) {
                    f.rules.shown();
                }
            }
            if (f.rules.phase() == Phase.FINALE || f.rules.phase() == Phase.REST) {
                continue;
            }
            f.room.clear();
            f.room.put(LILAH, -1); // the others go home, wherever they danced
            f.rules.left(DAD);
            f.rules.left(GRAN);
            f.run(3);
            for (int i = 0; i < 60 && f.rules.phase() != Phase.FINALE; i++) {
                if (f.rules.phase() == Phase.SHOW) {
                    f.rules.shown();
                }
                Colour c = f.rules.colour(LILAH);
                f.room.put(LILAH, c != null && f.rules.target(c) >= 0 ? f.rules.target(c) : BallRules.START);
                f.run(BallRules.TAKEN + BallRules.CALLING + 2);
            }
            assertEquals(Phase.FINALE, f.rules.phase(), "seed " + seed);
            assertTrue(f.rules.danced().contains(LILAH));
        }
    }
}
