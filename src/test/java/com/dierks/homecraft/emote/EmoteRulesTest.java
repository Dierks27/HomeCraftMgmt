package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.EmoteRules.No;
import com.dierks.homecraft.emote.EmoteRules.Now;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmoteRulesTest {

    private static No no(boolean here, boolean game, boolean hides, boolean riding, boolean wet, boolean flying, boolean ground,
                         boolean window, boolean monster, boolean busy, long since) {
        return EmoteRules.refusal(new Now(here, game, hides, riding, wet, flying, ground, window, monster, busy, since));
    }

    private static final long LONG = Long.MAX_VALUE;

    @Test
    void whoeverStandsThereMay() {
        assertNull(no(true, false, false, false, false, false, true, false, false, false, LONG));
        assertNull(no(true, false, false, false, false, false, true, false, false, false, EmoteRules.PAUSE_MS));
    }

    @Test
    void aHiderNeverGivesThemselvesAway() {
        assertEquals(No.GAME, no(true, false, true, false, false, false, true, false, false, false, LONG));
        assertEquals(No.GAME, no(true, true, false, false, false, false, true, false, false, false, LONG));
        assertEquals(No.GAME, no(false, true, true, true, true, true, false, true, true, true, 0), "before anything else");
    }

    @Test
    void everyOtherReason() {
        assertEquals(No.NOT_NOW, no(false, false, false, false, false, false, true, false, false, false, LONG));
        assertEquals(No.NOT_NOW, no(true, false, false, false, false, false, true, true, false, false, LONG));
        assertEquals(No.BUSY, no(true, false, false, false, false, false, true, false, false, true, LONG));
        assertEquals(No.BUSY, no(true, false, false, false, false, false, true, false, false, false, 400));
        assertEquals(No.RIDING, no(true, false, false, true, false, false, true, false, false, false, LONG));
        assertEquals(No.WATER, no(true, false, false, false, true, false, true, false, false, false, LONG));
        assertEquals(No.FLYING, no(true, false, false, false, false, true, true, false, false, false, LONG));
        assertEquals(No.FLYING, no(true, false, false, false, false, false, false, false, false, false, LONG), "in a jump");
        assertEquals(No.MONSTER, no(true, false, false, false, false, false, true, false, true, false, LONG));
    }

    @Test
    void theKey() {
        assertTrue(EmoteRules.opens(true, false, false), "at home with nothing in the hands");
        assertTrue(EmoteRules.opens(false, true, false), "or crouching");
        assertFalse(EmoteRules.opens(false, false, false), "else it swaps, as it always did");
        assertTrue(EmoteRules.opens(false, false, true), "in the Clubhouse always");
    }
}
