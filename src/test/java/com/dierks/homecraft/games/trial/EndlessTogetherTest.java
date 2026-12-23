package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.trial.EndlessDropTest.Faller;
import com.dierks.homecraft.games.trial.EndlessDropTest.Rows;
import com.dierks.homecraft.games.world.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Endless Dropper together: three hearts between them, and a level costs one only when nobody landed it without a
 * bonk. Pinned with Dad and Lilah in the shaft: one of two bonking costs nothing, both bonking one heart and never two;
 * whoever hasn't landed is carried along; the numbers written are the group's for each of them, never a solo best; the
 * leader's new go takes everyone on one tick; someone leaving takes no hearts with them; and round the last shafts the
 * group still counts levels, not shafts.
 *
 * <p>Also that a group is never stuck where it once got to: the leader picks the start, a level nobody lands takes the
 * hearts in the end, and nobody's own flag stands past a level they were carried along.
 */
class EndlessTogetherTest {

    private static final UUID DAD = new UUID(0, 1);
    private static final UUID LILAH = new UUID(0, 2);
    private static final long WAIT = 60;

    private DropTogether together;
    private Faller dad;
    private Faller lilah;
    private final Rows dads = new Rows();
    private final Rows lilahs = new Rows();

    private void start(int from) {
        arrive();
        dad.go();
        lilah.go();
        assertEquals(from, together.startLevel());
    }

    /** Both on the first ledge, a group with a flag still to be asked where from; the 3-2-1 hasn't counted. */
    private void line() {
        Map<UUID, String> names = new LinkedHashMap<>();
        names.put(DAD, "Dad");
        names.put(LILAH, "Lilah");
        together = DropTogether.endless(7, "fresh_dropper_endless", "Endless Dropper", names, new long[]{WAIT});
        for (UUID id : names.keySet()) {
            Rows r = id == DAD ? dads : lilahs;
            together.deepest(id, r.read("deep"), r.read("team:all")); // DropsTogether's
        }
        together.ask();
        dad = new Faller(dads, false, together, DAD);
        lilah = new Faller(lilahs, false, together, LILAH);
    }

    private void arrive() {
        line();
        assertTrue(dad.drop.waitsForGroup(dad.port), "Dad waits for Lilah");
        assertFalse(lilah.drop.waitsForGroup(lilah.port), "one 3-2-1 for both");
    }

    /** A countdown tick for both; whether either still waits. */
    private boolean waiting() {
        dad.port.tick++;
        lilah.port.tick = dad.port.tick;
        boolean d = dad.drop.waitsForGroup(dad.port);
        return lilah.drop.waitsForGroup(lilah.port) | d;
    }

    /** The leader picks {@code from}, and both are off from its ledge. */
    private void pick(int from) {
        line();
        assertTrue(waiting());
        dad.drop.again(dad.port, from);
        for (int i = 0; i < 4 && waiting(); i++) {
            // to the ledge, and together again there
        }
        dad.go();
        lilah.go();
    }

    @BeforeEach
    void drop() {
        start(1);
    }

    /** Ticks for both, on one clock; {@code null} stands still where they are. */
    private void idle(int ticks) {
        for (int i = 0; i < ticks; i++) {
            long t = Math.max(dad.port.tick, lilah.port.tick);
            for (Faller f : List.of(dad, lilah)) {
                f.port.tick = t;
                if (f.run.running() && !f.drop.ended()) {
                    f.tick(f.drop.hopping() ? null : f.ledge(), f.drop.hopping());
                }
            }
        }
    }

    /** Both land this level. */
    private void both() {
        dad.splash();
        lilah.port.tick = dad.port.tick;
        lilah.splash();
        idle(4);
    }

    private void bothBonk() {
        dad.bonk();
        lilah.port.tick = dad.port.tick;
        lilah.bonk();
    }

    @Test
    void oneOfTwoBonkingCostsNothingAndTheLevelIsSaved() {
        lilah.bonk();
        lilah.bonk();
        lilah.bonk();
        lilah.bonk();
        assertEquals(3, together.hearts(), "her bonks can't end Dad's go");
        both();
        assertEquals(3, together.hearts(), "Dad landed it clean");
        assertEquals(2, dad.level());
        assertEquals(2, lilah.level());
        dad.bonk();
        both();
        assertEquals(3, together.hearts(), "and she saves the one he bonked");
        assertEquals(2, together.done());
    }

    @Test
    void whenBothBonkALevelCostsOneHeartHoweverOftenAndNotBeforeItIsDone() {
        bothBonk();
        bothBonk();
        assertEquals(3, together.hearts(), "not until the level is done");
        both();
        assertEquals(2, together.hearts(), "one, for four bonks");
        for (int level = 2; level <= 4; level++) {
            both();
        }
        assertEquals(2, together.hearts());
        both();
        assertEquals(5, together.done());
        assertEquals(3, together.hearts(), "the flag at level 5 gives it back");
        assertEquals(1, dad.port.flags);
        assertEquals(1, lilah.port.flags, "with a firework for each");
    }

    @Test
    void whoeverHasNotLandedIsCarriedAlongAndItIsNeverACheat() {
        dad.splash();
        assertTrue(dad.drop.clockLine(0).contains("Lilah"), "Dad waits in the pool");
        idle((int) WAIT + 6);
        assertEquals(2, dad.level());
        assertEquals(2, lilah.level(), "she came along");
        assertNull(lilah.run.voided, "her run goes on counting: she may land the next herself");
        assertEquals(3, together.hearts(), "Dad landed it clean");
        assertEquals(List.of(), lilah.port.shares, "no tokens for a level she was carried past");
        assertEquals(List.of(1), dad.port.shares);
        assertNull(lilahs.rows.get("deep"), "and not as deep as she has been by herself");
        assertEquals(2L, lilahs.rows.get("team:all"), "but as deep as they have been together");
        both();
        assertEquals(List.of(2), lilah.port.shares);
    }

    @Test
    void herOwnFlagNeverStandsPastALevelSheWasCarriedAlong() {
        lilahs.rows.put("deep", 7L);
        dads.rows.put("deep", 7L);
        pick(6);
        both(); // 6: she had been there
        assertEquals(7L, lilahs.rows.get("deep"));
        dad.splash(); // 7: she is carried
        idle((int) WAIT + 6);
        for (int i = 0; i < 14; i++) {
            both(); // and lands every one after it, down to 21
        }
        assertEquals(22, lilah.level());
        assertEquals(22L, dads.rows.get("deep"), "he landed them all");
        assertEquals(7L, lilahs.rows.get("deep"), "she never landed 7: her own flag is still the one at 6");
        assertEquals(6, EndlessDrop.flag(lilahs.read("deep")));
        assertEquals(22L, lilahs.rows.get("team:all"));
        assertEquals(21, together.flag(), "together they may start where they got to together");
    }

    @Test
    void theGroupsNumberIsWrittenForEachAsItRisesAndNoSoloBestIs() {
        both();
        both();
        bothBonk();
        both();
        bothBonk();
        both();
        assertEquals(1, together.hearts());
        assertEquals(5L, dads.rows.get("team:all"));
        bothBonk();
        both(); // level 5: the last heart goes first, so its flag gives nothing back
        assertTrue(together.goOver());
        assertEquals(4, together.done());
        for (Rows r : List.of(dads, lilahs)) {
            assertEquals(5L, r.rows.get("team:7:38"), "they got to level 5, as alone");
            assertEquals(5L, r.rows.get("team:all"));
            assertEquals(6L, r.rows.get("deep"));
            assertTrue(r.rows.keySet().stream().noneMatch(b -> b.startsWith("best:")), "never a solo record");
        }
        assertTrue(dad.port.titles.contains(DropperText.overTitle(5) + "|" + DropperText.NEW_BEST), dad.port.titles
                .toString());
        assertEquals(DropperRun.Kit.AGAIN, dad.lastKit(), "the leader starts the next one");
        assertEquals(List.of(6), dad.port.offered, "from their flag, or the top");
        assertEquals(DropperRun.Kit.FUN, lilah.lastKit(), "she has the way back to the ledge");
        both();
        assertEquals(7, lilah.level(), "and everyone falls on for fun");
        assertEquals(5L, lilahs.rows.get("team:all"));
        assertEquals(7L, lilahs.rows.get("deep"));
    }

    // ---- never stuck ---------------------------------------------------------------------------------------

    @Test
    void theLeaderIsAskedWhereFromBeforeTheShared321() {
        for (Rows r : List.of(dads, lilahs)) {
            r.rows.put("deep", 22L);
        }
        line();
        assertEquals(DropperRun.Kit.WHERE, dad.lastKit());
        assertEquals(List.of(21, 16, 11), dad.port.offered);
        assertEquals(DropperRun.Kit.ENDLESS, lilah.lastKit(), "she only waits");
        assertTrue(waiting());
        assertTrue(waiting(), "both are there, and nothing counts until he has said");
        assertTrue(lilah.port.bars.contains(DropperText.whereBar("Dad")), lilah.port.bars.toString());
        lilah.drop.again(lilah.port, 1);
        assertTrue(together.asking(), "it is his to say");
        dad.drop.again(dad.port, 17);
        assertTrue(together.asking(), "and only one of the flags, or the top");
        dad.drop.again(dad.port, 1);
        assertFalse(together.asking());
        int waits = 0;
        while (waiting()) {
            assertTrue(++waits < 5, "then the 3-2-1");
        }
        dad.go();
        lilah.go();
        assertEquals(1, dad.level(), "both on level 1, the easy one");
        assertEquals(1, lilah.level());
        assertEquals(0, lilah.port.teleports.size(), "where they stood already");
        assertEquals(DropperRun.Kit.ENDLESS, dad.lastKit());
        both();
        assertEquals(List.of(1), lilah.port.shares, "and the week's tokens at 5, 10 and 15 are ahead of them");
        assertEquals(2, together.reached());
    }

    @Test
    void aFlagTakesEveryoneToItsLedgeBeforeThe321() {
        for (Rows r : List.of(dads, lilahs)) {
            r.rows.put("deep", 12L);
        }
        pick(11);
        for (Faller f : List.of(dad, lilah)) {
            assertEquals(11, f.level());
            assertEquals(DropperLayout.stand(f.run.course, 10)[0], f.port.lastTeleport()[0], 1e-9);
            assertEquals(1, f.port.teleports.size());
        }
        both();
        assertEquals(12, lilah.level());
    }

    @Test
    void aLeaderWhoSaysNothingStartsThemAtTheTopAndOneWhoLeavesPassesTheQuestionOn() {
        for (Rows r : List.of(dads, lilahs)) {
            r.rows.put("deep", 12L);
        }
        line();
        waiting();
        dad.port.tick += DropTogether.ASK_TICKS;
        waiting();
        assertFalse(together.asking());
        assertEquals(1, together.startLevel());
        for (int i = 0; i < 4; i++) {
            waiting();
        }
        assertFalse(waiting(), "off they go");

        line();
        waiting();
        dad.drop.end(dad.port);
        lilah.port.tick++;
        lilah.drop.waitsForGroup(lilah.port);
        assertEquals(DropperRun.Kit.WHERE, lilah.lastKit(), "she leads now, and is asked");
        lilah.drop.again(lilah.port, 6);
        assertEquals(6, together.startLevel());
    }

    @Test
    void aGroupMayStartWhereAllOfThemGotToInAGroup() {
        dads.rows.put("deep", 40L);
        dads.rows.put("team:all", 24L);
        lilahs.rows.put("deep", 7L);
        lilahs.rows.put("team:all", 17L);
        line();
        assertEquals(16, together.flag(), "her 17 with a group, which is deeper than her own 7");
        lilahs.rows.put("team:all", 3L);
        line();
        assertEquals(6, together.flag(), "else her own");
        lilahs.rows.clear();
        line();
        assertEquals(1, together.flag());
        assertFalse(together.asking(), "somebody who has never been down: from the top, and nothing to ask");
    }

    @Test
    void aLevelNobodyCanLandTakesTheHeartsInTheEndAndThenANewGoIsThere() {
        both();
        for (int i = 1; i <= DropTogether.STUCK * 3; i++) {
            assertFalse(together.goOver());
            lilah.bonk();
            assertEquals(3 - (i - 1) / DropTogether.STUCK, together.hearts(), "her bonks alone cost nothing");
            dad.port.tick = lilah.port.tick;
            dad.bonk();
            assertEquals(3 - i / DropTogether.STUCK, together.hearts(), "bonk " + i + " of both");
        }
        assertTrue(together.goOver());
        idle(2);
        assertEquals(2, dad.level(), "still on level 2's ledge");
        assertTrue(dad.port.titles.contains(DropperText.overTitle(2) + "|" + DropperText.NEW_BEST), dad.port.titles
                .toString());
        assertEquals(DropperRun.Kit.AGAIN, dad.lastKit());
        assertEquals(DropperRun.Kit.FUN, lilah.lastKit());
        assertEquals(2L, dads.rows.get("team:all"));
        idle(40);
        dad.drop.again(dad.port, 1);
        idle(4);
        assertEquals(1, lilah.level());
        assertEquals(3, together.hearts());
        bothBonk();
        assertEquals(3, together.hearts(), "and the count of bonks starts over too");
    }

    @Test
    void aLevelThatHasCostAHeartWhileNobodyCouldLandItCostsNoSecondOneWhenItIsDone() {
        for (int i = 0; i < DropTogether.STUCK; i++) {
            bothBonk();
        }
        assertEquals(2, together.hearts());
        both();
        assertEquals(2, together.hearts());
        assertEquals(1, together.done());
        bothBonk();
        both();
        assertEquals(1, together.hearts(), "the next one is a level like any other");
    }

    @Test
    void whateverSomeoneWasDoingInTheOldGoIsNeverWrittenIntoTheNewOne() {
        loseAll(); // levels 1 to 3
        idle(40);
        dad.drop.again(dad.port, 1); // a new go, and in the same tick she splashes into level 4, for fun
        Point l = lilah.ledge();
        lilah.port.tick = dad.port.tick;
        for (double y = 100; y > 66; y -= 3) {
            if (!lilah.drop.hopping()) {
                lilah.port.nanos += EndlessDropTest.TICK;
                lilah.drop.moved(lilah.port, DropperCourses.at(l.x() + 2, y, 12.5), lilah.port.nanos);
            }
        }
        assertFalse(together.landed(LILAH, 3), "it was the old go's level 4");
        idle(4);
        assertEquals(1, lilah.level(), "she is on level 1 with Dad");
        assertEquals(1, dad.level());
        for (int level = 1; level <= 3; level++) {
            both();
        }
        idle(6);
        assertEquals(4, lilah.level(), "and level 4 is still to do");
        assertFalse(together.released(3, dad.port.tick));

        loseAllFrom4();
        idle(40);
        lilah.tick(DropperCourses.at(lilah.ledge().x() + 2, 90, 12.5), false);
        dad.port.tick = lilah.port.tick;
        dad.drop.again(dad.port, 1);
        lilah.port.tick += DropperRules.BONK_GAP;
        lilah.drop.bonk(lilah.port, DropperRules.Why.FALL_DAMAGE);
        idle(4);
        both();
        dad.bonk();
        both();
        assertEquals(3, together.hearts(), "nor is a bonk");
    }

    private void loseAllFrom4() {
        while (!together.goOver()) {
            bothBonk();
            both();
        }
    }

    private void loseAll() {
        for (int i = 0; i < 3; i++) {
            bothBonk();
            both();
        }
        assertTrue(together.goOver());
    }

    @Test
    void theLeadersNewGoTakesEveryoneToItsLedgeOnOneTick() {
        loseAll();
        idle(40);
        lilah.drop.again(lilah.port, 1);
        assertEquals(1, together.goNumber(), "only the leader's click starts it");
        dad.drop.again(dad.port, 1);
        assertEquals(2, together.goNumber());
        int d = dad.port.teleports.size();
        int l = lilah.port.teleports.size();
        idle(1);
        assertEquals(d + 1, dad.port.teleports.size());
        assertEquals(l + 1, lilah.port.teleports.size(), "both on the same tick");
        assertEquals(1, dad.level());
        assertEquals(1, lilah.level());
        assertEquals(10.5, lilah.port.lastTeleport()[0], 1e-9);
        assertEquals(3, together.hearts());
        idle(3);
        both();
        assertEquals(2, lilah.level(), "and the levels are to do again");
        assertEquals(1, together.done());
    }

    @Test
    void aNewGoWhileOneIsWaitingInThePoolTakesThemToo() {
        loseAll();
        idle(40);
        lilah.splash(); // she waits in level 4's pool
        dad.port.tick = lilah.port.tick;
        dad.drop.again(dad.port, 1);
        idle(4);
        assertEquals(1, lilah.level());
        assertFalse(lilah.drop.hopping(), "on the first ledge, free to jump");
        both();
        assertEquals(2, lilah.level());
    }

    @Test
    void someoneWhoLeavesDropsOutAndTheOthersKeepTheHeartsAndTheLead() {
        bothBonk();
        both();
        assertEquals(2, together.hearts());
        dad.drop.end(dad.port); // Leave game, or the connection went
        assertTrue(dad.port.collidable && !dad.port.onTeam);
        lilah.splash();
        for (int i = 0; i < 4; i++) {
            lilah.tick(null, true);
        }
        assertEquals(3, lilah.level(), "nobody waits for someone gone");
        assertEquals(2, together.hearts(), "his leaving cost nothing");
        lilah.bonk();
        lilah.land();
        lilah.bonk();
        lilah.land();
        assertTrue(together.goOver());
        assertEquals(DropperRun.Kit.AGAIN, lilah.lastKit(), "and she leads now");
        lilah.drop.end(lilah.port);
        assertTrue(together.over(), "nobody left: the drop is over");
    }

    @Test
    void whenTheLeaderLeavesAfterTheHeartsAreGoneTheNextOneGetsTheNewGo() {
        loseAll();
        assertEquals(DropperRun.Kit.FUN, lilah.lastKit());
        dad.drop.end(dad.port);
        lilah.tick(lilah.ledge(), false);
        assertEquals(DropperRun.Kit.AGAIN, lilah.lastKit());
    }

    @Test
    void theGroupsFlagIsTheLowerOfTheirsAndItGoesRoundByLevelNumber() {
        dads.rows.put("deep", 31L);
        lilahs.rows.put("deep", 27L);
        pick(26);
        assertEquals(26, together.flag(), "the lower of theirs");
        assertEquals(10, dad.drop.level(), "shaft 11");
        for (int i = 0; i < 16; i++) {
            both();
        }
        assertEquals(42, lilah.level(), "through 41, which is shaft 11 again: each level is done once by its number");
        assertEquals(11, lilah.drop.level());
        assertEquals(3, together.hearts());
        assertEquals(42L, lilahs.rows.get("team:all"));
        lilah.drop.end(lilah.port);
        assertEquals(41, together.flag(), "without her, Dad's own: he has got to 42, so 41");
    }

    @Test
    void aGroupsGameIsOnWhileOneOfThemFallsAlone() {
        TrialRun run = new TrialRun(DAD, EndlessDropTest.course(5), false, 1);
        String endless = run.course.id();
        Session coming = session("trials", Session.Phase.ENTERING);
        Session there = session("trials", Session.Phase.ACTIVE);
        Session club = session("clubhouse", Session.Phase.ACTIVE);
        assertTrue(DropsTogether.falling(run, there, "trials", endless), "falling");
        assertTrue(DropsTogether.falling(null, coming, "trials", endless), "on the way from home");
        assertTrue(DropsTogether.falling(null, there, "trials", endless), "just there");
        assertFalse(DropsTogether.falling(null, club, "trials", endless), "back in the Clubhouse: the game is over");
        assertFalse(DropsTogether.falling(null, null, "trials", endless), "home, or gone");
        assertFalse(DropsTogether.falling(run, there, "trials", "fresh_dropper"), "or on another course by now");
    }

    private static Session session(String game, Session.Phase phase) {
        return new Session(DAD, game, "", "s", "games", phase, 0);
    }

    @Test
    void pastTheLastCountedLevelNobodyIsStuck() {
        assertTrue(together.released(DropTogether.ENDLESS_LEVELS, 5));
        assertTrue(together.landed(DAD, DropTogether.ENDLESS_LEVELS));
        together.splashed(DAD, DropTogether.ENDLESS_LEVELS, 5);
        together.bonked(DAD, DropTogether.ENDLESS_LEVELS);
    }

    @Test
    void aDropWithAFinishHasNoHearts() {
        DropTogether d = new DropTogether(7, "drop", "Dropper", 8, Map.of(DAD, "Dad"), WAIT);
        d.go(DAD, 0);
        d.bonked(DAD, 0);
        d.splashed(DAD, 0, 5);
        assertTrue(d.released(0, 5));
        assertFalse(d.endless());
        assertEquals(3, d.hearts());
        assertFalse(d.newGo(DAD, 1));
    }
}
