package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.trial.EndlessDropTest.Faller;
import com.dierks.homecraft.games.trial.EndlessDropTest.Rows;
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
        Map<UUID, String> names = new LinkedHashMap<>();
        names.put(DAD, "Dad");
        names.put(LILAH, "Lilah");
        together = DropTogether.endless(7, "fresh_dropper_endless", "Endless Dropper", names, WAIT, from);
        dad = new Faller(dads, false, together, DAD);
        lilah = new Faller(lilahs, false, together, LILAH);
        assertTrue(dad.drop.waitsForGroup(dad.port), "Dad waits for Lilah");
        assertFalse(lilah.drop.waitsForGroup(lilah.port), "one 3-2-1 for both");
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
        assertEquals(1L, lilahs.rows.get("deep"), "but it is as deep as she has been");
        both();
        assertEquals(List.of(2), lilah.port.shares);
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
        assertEquals(4L, dads.rows.get("team:all"));
        bothBonk();
        both(); // level 5: the last heart goes first, so its flag gives nothing back
        assertTrue(together.goOver());
        assertEquals(4, together.done());
        for (Rows r : List.of(dads, lilahs)) {
            assertEquals(4L, r.rows.get("team:7:38"), "the level the last heart went on doesn't count, as alone");
            assertEquals(4L, r.rows.get("team:all"));
            assertEquals(5L, r.rows.get("deep"));
            assertTrue(r.rows.keySet().stream().noneMatch(b -> b.startsWith("best:")), "never a solo record");
        }
        assertTrue(dad.port.titles.contains(DropperText.overTitle(4) + "|" + DropperText.NEW_BEST), dad.port.titles
                .toString());
        assertEquals(DropperRun.Kit.AGAIN_FLAG, dad.lastKit(), "the leader starts the next one");
        assertEquals(DropperRun.Kit.FUN, lilah.lastKit(), "she only has the way out");
        both();
        assertEquals(7, lilah.level(), "and everyone falls on for fun");
        assertEquals(4L, lilahs.rows.get("team:all"));
        assertEquals(6L, lilahs.rows.get("deep"));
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
        lilah.drop.again(lilah.port, false);
        assertEquals(1, together.goNumber(), "only the leader's click starts it");
        dad.drop.again(dad.port, false);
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
        dad.drop.again(dad.port, false);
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
    void theGroupStartsAtTheLowestFlagAndGoesRoundByLevelNumber() {
        dads.rows.put("deep", 31L);
        lilahs.rows.put("deep", 27L);
        start(26); // DropsTogether's: the lower of 31 and 26
        assertEquals(26, together.flag(), "the lower of theirs");
        assertEquals(10, dad.drop.level(), "shaft 11");
        for (int i = 0; i < 16; i++) {
            both();
        }
        assertEquals(42, lilah.level(), "through 41, which is shaft 11 again: each level is done once by its number");
        assertEquals(11, lilah.drop.level());
        assertEquals(3, together.hearts());
        assertEquals(41L, lilahs.rows.get("team:all"));
        lilah.drop.end(lilah.port);
        assertEquals(41, together.flag(), "without her, Dad's own: he has been through 41, so 41");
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
