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

    /** Whoever just waved may be hugged at once; but not on a chair, in the water or in a game. */
    @Test
    void onlyThePauseIsForgivenForAHug() {
        Now waved = new Now(true, false, false, false, false, false, true, false, false, false, 100);
        assertEquals(No.BUSY, EmoteRules.refusal(waved));
        assertNull(EmoteRules.refusal(waved.rested()));
        Now sits = new Now(true, false, false, true, false, false, true, false, false, false, 100);
        assertEquals(No.RIDING, EmoteRules.refusal(sits.rested()));
        Now lies = new Now(true, false, false, false, false, false, true, false, false, true, 100);
        assertEquals(No.BUSY, EmoteRules.refusal(lies.rested()));
    }

    /** With something in the hand: twice at once, and everything is in the hand it was in. */
    @Test
    void twiceAtOnceIsOneWord() {
        assertFalse(EmoteRules.twice(null, 50));
        assertTrue(EmoteRules.twice(50L, 50 + EmoteRules.TWICE));
        assertFalse(EmoteRules.twice(50L, 51 + EmoteRules.TWICE), "an ordinary swap, and later another");
    }

    @Test
    void theKey() {
        assertTrue(EmoteRules.opens(true, false, false), "at home with nothing in the hands");
        assertTrue(EmoteRules.opens(false, true, false), "or crouching");
        assertFalse(EmoteRules.opens(false, false, false), "else it swaps, as it always did");
        assertTrue(EmoteRules.opens(false, false, true), "in the Clubhouse always");
    }
}
