package com.dierks.homecraft.wand;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The counters waiting to be written: a spin of the dial or a run of jumps is one write of the newest value, not one
 * for every notch, and a learned spell's count never comes back.
 */
class WandPendingTest {

    private static final UUID HER = UUID.fromString("00000000-0000-0000-0000-000000000004");
    private static final UUID DAD = UUID.fromString("00000000-0000-0000-0000-000000000040");

    @Test
    void aSpinOfTheDialIsOneWriteOfWhereItStopped() {
        WandPending pending = new WandPending();
        assertTrue(pending.isEmpty());
        for (int notch = 1; notch <= 30; notch++) {
            pending.put(HER, WandBook.SELECTED, notch % 12);
        }
        assertEquals(1, pending.size(), "thirty notches, one row to write");
        assertEquals(Map.of(WandBook.SELECTED, 6L), pending.take(HER));
        assertTrue(pending.isEmpty(), "taken is gone: nothing is written twice");
        assertEquals(Map.of(), pending.take(HER));
    }

    @Test
    void jumpsAndTheDialWaitTogether() {
        WandPending pending = new WandPending();
        String jumps = WandBook.questKey(Spell.FLOAT);
        for (int jump = 1; jump <= 7; jump++) {
            pending.put(HER, jumps, jump);
        }
        pending.put(HER, WandBook.SELECTED, 3);
        pending.put(DAD, WandBook.SELECTED, 1);
        assertEquals(3, pending.size());
        Map<UUID, Map<String, Long>> all = pending.takeAll();
        assertEquals(Map.of(jumps, 7L, WandBook.SELECTED, 3L), all.get(HER));
        assertEquals(Map.of(WandBook.SELECTED, 1L), all.get(DAD));
        assertTrue(pending.isEmpty());
        assertTrue(pending.takeAll().isEmpty());
    }

    @Test
    void aLearnedSpellsCountIsNeverWrittenBackOverIt() {
        // the last step learns the spell: it is written at once and its quest row removed. A count of 8 still
        // waiting from a moment ago must not be written after that and bring the finished quest back.
        WandPending pending = new WandPending();
        String quest = WandBook.questKey(Spell.BLOOM);
        pending.put(HER, quest, 8);
        pending.put(HER, WandBook.SELECTED, 2);
        pending.forget(HER, quest);
        assertEquals(Map.of(WandBook.SELECTED, 2L), pending.take(HER));
        // forgetting the last one leaves nothing behind
        pending.put(HER, quest, 1);
        pending.forget(HER, quest);
        assertTrue(pending.isEmpty());
        pending.forget(HER, quest);
        pending.forget(DAD, quest);
    }

    @Test
    void aResetBookLeavesNothingWaiting() {
        WandPending pending = new WandPending();
        pending.put(HER, WandBook.SELECTED, 5);
        pending.put(DAD, WandBook.SELECTED, 1);
        pending.drop(HER);
        assertFalse(pending.isEmpty());
        assertEquals(1, pending.size());
        assertEquals(Map.of(), pending.take(HER));
        assertEquals(Map.of(WandBook.SELECTED, 1L), pending.take(DAD));
    }
}
