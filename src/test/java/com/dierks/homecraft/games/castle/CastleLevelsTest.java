package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleLevels.Round;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One level for everybody: who chooses, for how long, whose word counts in the middle of a round, and who only helps. */
class CastleLevelsTest {

    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);
    private static final UUID GRAN = new UUID(0, 3);
    private static final CastleActivity TEA = CastleActivity.TEA;

    private final Map<UUID, Map<String, Long>> kept = new HashMap<>();
    private final List<UUID> here = new ArrayList<>();
    private boolean broken;
    private final CastleLevels levels = new CastleLevels(new CastleLevels.Store() {
        @Override
        public Map<String, Long> load(UUID player) throws Exception {
            if (broken) {
                throw new Exception("no database");
            }
            return kept.getOrDefault(player, Map.of());
        }

        @Override
        public void set(UUID player, String key, long value) throws Exception {
            if (broken) {
                throw new Exception("no database");
            }
            kept.computeIfAbsent(player, k -> new HashMap<>()).put(key, value);
        }
    });

    CastleLevelsTest() {
        levels.visitors(() -> here);
        here.addAll(List.of(LILAH, DAD));
    }

    private void leaves(UUID who) {
        levels.forget(who); // as the castle does it: told first, out a moment later
        here.remove(who);
    }

    private void finishes(Round r, SkillLevel at, UUID... who) {
        for (UUID id : who) {
            levels.done(id, TEA);
            levels.finished(id, r, at);
        }
    }

    @Test
    void nobodyIsMovedUpBehindTheirBack() {
        here.remove(DAD);
        for (int i = 0; i < 12; i++) {
            Round r = levels.begin(TEA);
            assertEquals(SkillLevel.EASY, r.level(), "the second and the tenth time too");
            assertNull(r.by());
            finishes(r, SkillLevel.EASY, LILAH);
        }
        assertEquals(12, levels.times(LILAH, TEA));
        assertNull(levels.usual(LILAH, TEA), "she never asked for it");
        assertEquals(Map.of("castle.done.tea", 12L), kept.get(LILAH));
    }

    @Test
    void whatEachChoseInOlderTimesIsNoLongerRead() {
        kept.put(LILAH, new HashMap<>(Map.of("castle.level.tea", 3L, "castle.done.tea", 5L)));
        here.remove(DAD);
        assertEquals(SkillLevel.EASY, levels.next(TEA));
        assertEquals(5, levels.times(LILAH, TEA), "but what they did is");
    }

    @Test
    void whateverIsTappedIsPlayedByEverybody() {
        levels.choose(DAD, TEA, SkillLevel.HARD);
        Round r = levels.begin(TEA);
        assertEquals(SkillLevel.HARD, r.level(), "though it is her first");
        assertEquals(DAD, r.by());
        assertEquals(SkillLevel.EASY, levels.next(CastleActivity.BALL), "each activity has its own");
        levels.choose(LILAH, TEA, SkillLevel.NORMAL);
        assertEquals(SkillLevel.NORMAL, levels.next(TEA), "the last tap counts");
    }

    @Test
    void aUsualLevelIsTappedAndFinished() {
        levels.choose(DAD, TEA, SkillLevel.HARD);
        Round r = levels.begin(TEA);
        assertNull(levels.usual(DAD, TEA), "not before it is finished");
        finishes(r, SkillLevel.HARD, DAD, LILAH);
        assertEquals(SkillLevel.HARD, levels.usual(DAD, TEA));
        assertNull(levels.usual(LILAH, TEA), "she only came along");
        assertEquals(3L, kept.get(DAD).get("castle.usual.tea"));
        // another day
        leaves(DAD);
        assertEquals(SkillLevel.EASY, levels.next(TEA));
        here.remove(LILAH);
        here.add(DAD);
        assertEquals(SkillLevel.HARD, levels.next(TEA), "alone he is offered the fox");
        here.add(LILAH);
        assertEquals(SkillLevel.EASY, levels.next(TEA), "with her there the gentlest: he taps the fox once");
    }

    @Test
    void aChoiceLeavesWithItsOwner() {
        levels.choose(DAD, TEA, SkillLevel.HARD);
        levels.choose(LILAH, TEA, SkillLevel.HARD); // the same: she is with him
        assertEquals(DAD, levels.begin(TEA).by());
        levels.begin(TEA);
        assertEquals(SkillLevel.HARD, levels.begin(TEA).level(), "round after round");
        leaves(LILAH);
        assertEquals(SkillLevel.HARD, levels.next(TEA));
        here.add(LILAH);
        leaves(DAD);
        assertEquals(SkillLevel.EASY, levels.next(TEA));
        levels.choose(LILAH, TEA, SkillLevel.NORMAL);
        levels.clear();
        assertEquals(SkillLevel.EASY, levels.next(TEA), "nor does one outlast the castle's evening");
    }

    /** She taps the fox by accident, alone: the turtle puts it right at any moment. */
    @Test
    void herOwnMistakeIsPutRightAtOnce() {
        here.remove(DAD);
        levels.choose(LILAH, TEA, SkillLevel.HARD);
        Round r = levels.begin(TEA);
        assertFalse(levels.helper(LILAH, r, here), "nobody to help: she plays it");
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertEquals(SkillLevel.EASY, levels.now(r));
        finishes(r, SkillLevel.EASY, LILAH);
        assertEquals(SkillLevel.EASY, levels.usual(LILAH, TEA));
    }

    /** She taps the turtle in the middle of his fox: his goes on, and the next is hers. */
    @Test
    void hersIsTheNextRound() {
        levels.choose(DAD, TEA, SkillLevel.HARD);
        Round r = levels.begin(TEA);
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertEquals(SkillLevel.HARD, levels.now(r));
        assertEquals(SkillLevel.EASY, levels.next(TEA), "the stand changes at once");
        assertTrue(levels.tapped(DAD, r), "it is still his");
        assertFalse(levels.helper(DAD, r, here));
        assertTrue(levels.helper(LILAH, r, here));
        levels.choose(DAD, TEA, SkillLevel.EASY); // he thinks so too: his word counts at once
        assertEquals(SkillLevel.EASY, levels.now(r));
        levels.choose(DAD, TEA, SkillLevel.HARD);
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertEquals(SkillLevel.HARD, levels.now(r));
        // harder never counts within a round
        Round next = levels.begin(TEA);
        levels.choose(DAD, TEA, SkillLevel.HARD);
        assertEquals(SkillLevel.EASY, levels.now(next));
        // when he leaves in the middle she is the player, and her tap counts
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        leaves(DAD);
        assertFalse(levels.helper(LILAH, r, here));
        assertEquals(SkillLevel.EASY, levels.now(r));
    }

    @Test
    void whenNobodyChoseAnybodyMayMakeItGentler() {
        levels.usual(DAD, TEA, SkillLevel.NORMAL);
        levels.usual(LILAH, TEA, SkillLevel.NORMAL);
        Round r = levels.begin(TEA);
        assertEquals(SkillLevel.NORMAL, r.level());
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertEquals(SkillLevel.EASY, levels.now(r));
    }

    @Test
    void whoHelpsAndWhoPlays() {
        levels.choose(DAD, TEA, SkillLevel.HARD);
        Round r = levels.begin(TEA);
        assertTrue(levels.helper(LILAH, r, here));
        assertFalse(levels.helper(LILAH, r, List.of(LILAH)), "he is off in the garden: she plays");
        levels.usual(LILAH, TEA, SkillLevel.EASY);
        assertTrue(levels.helper(LILAH, r, here), "the turtle is her usual one");
        here.add(GRAN);
        assertTrue(levels.helper(GRAN, r, here));
        levels.choose(GRAN, TEA, SkillLevel.HARD);
        assertFalse(levels.helper(GRAN, r, here), "she tapped it too: she plays in earnest");
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertFalse(levels.helper(GRAN, r, here), "whatever somebody else would like next");
        levels.finished(GRAN, r, SkillLevel.HARD);
        assertEquals(SkillLevel.HARD, levels.usual(GRAN, TEA));
        levels.choose(LILAH, TEA, SkillLevel.HARD); // a slip of her finger, and right again
        assertFalse(levels.helper(LILAH, r, here));
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        assertTrue(levels.helper(LILAH, r, here));
        levels.usual(LILAH, TEA, SkillLevel.NORMAL);
        assertFalse(levels.helper(LILAH, r, here), "one day she is no helper any more");
        levels.choose(LILAH, TEA, SkillLevel.EASY);
        levels.usual(LILAH, TEA, SkillLevel.EASY);
        assertTrue(levels.helper(LILAH, r, here));
        Round rabbit = new Round(TEA, SkillLevel.NORMAL, DAD);
        assertFalse(levels.helper(LILAH, rabbit, here), "only on the fox");
    }

    @Test
    void withoutTheDatabaseThereIsAGentleGame() {
        broken = true;
        assertEquals(SkillLevel.EASY, levels.next(TEA));
        levels.choose(DAD, TEA, SkillLevel.NORMAL);
        assertEquals(SkillLevel.NORMAL, levels.next(TEA));
        finishes(levels.begin(TEA), SkillLevel.NORMAL, DAD);
        assertEquals(SkillLevel.NORMAL, levels.usual(DAD, TEA), "as long as he is here");
    }
}
