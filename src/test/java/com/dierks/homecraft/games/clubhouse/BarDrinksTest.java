package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bar's drinks (0.50.0): what a drink does, and which bottle a tap takes. */
class BarDrinksTest {

    @Test
    void everySillyThingCanComeUpAndNeverTheSameTwiceInARow() {
        Set<BarDrinks.Silly> seen = EnumSet.noneOf(BarDrinks.Silly.class);
        for (int roll = 0; roll < 100; roll++) {
            BarDrinks.Silly s = BarDrinks.pick(null, roll);
            seen.add(s);
            assertNotEquals(s, BarDrinks.pick(s, roll), "a second drink is something else");
        }
        assertEquals(EnumSet.allOf(BarDrinks.Silly.class), seen);
    }

    @Test
    void aSillyThingLastsAWhileNotLong() {
        assertEquals(20 * 20, BarDrinks.SILLY_TICKS, "20 seconds");
        assertTrue(BarDrinks.TINY > 0.3 && BarDrinks.TINY < 1, "small, not vanishing");
    }

    @Test
    void aTapTakesTheBottleItAimedAt() {
        // the back bar faces east: someone looking at it faces west, their left is south (z up)
        assertEquals(0, BarDrinks.slotAt("east", 1.0, 0.9));
        assertEquals(1, BarDrinks.slotAt("east", 1.0, 0.5));
        assertEquals(2, BarDrinks.slotAt("east", 1.0, 0.1));
        assertEquals(0, BarDrinks.slotAt("west", 0.0, 0.1));
        assertEquals(2, BarDrinks.slotAt("south", 0.95, 1.0));
        assertEquals(-1, BarDrinks.slotAt("up", 0.5, 0.5));
    }

    /**
     * 0.61.0 (the owner: "we only have a short window of the double shrink"): tiny you lasts up to the Mini World's
     * length while its drinker is in the Mini World, the bar's 20 seconds anywhere else (so it ends at once on leaving
     * the Mini World after those), with one warning five seconds before it wears off there.
     */
    @Test
    void tinyYouLastsLongerInTheMiniWorldWithAWarning() {
        int mini = ClubhouseSettings.MINI_DRINK_SECONDS * 20;
        assertEquals(60 * 20, BarDrinks.tinyLimit(true, mini), "60 seconds from the drink in the Mini World");
        assertEquals(BarDrinks.SILLY_TICKS, BarDrinks.tinyLimit(false, mini), "20 outside it");
        assertEquals(BarDrinks.SILLY_TICKS, BarDrinks.tinyLimit(true, 10), "never shorter in it");
        assertEquals(ClubhouseSettings.defaults().miniDrinkSeconds(), ClubhouseSettings.MINI_DRINK_SECONDS);
        int warned = 0;
        for (int t = 0; t < mini; t++) {
            if (BarDrinks.warnAt(t, true, mini)) {
                warned++;
                assertEquals(mini - BarDrinks.WARN_TICKS, t, "five seconds before");
            }
            assertFalse(BarDrinks.warnAt(t, false, mini), "no warning outside it (it is the bar's 20 seconds)");
        }
        assertEquals(1, warned, "once");
        // left the Mini World 30 seconds in: past the bar's 20, so it wears off now
        assertTrue(30 * 20 >= BarDrinks.tinyLimit(false, mini));
        assertTrue(30 * 20 < BarDrinks.tinyLimit(true, mini));
        assertEquals(0.15, PartyRoom.MINI * BarDrinks.TINY, 1e-9, "both at once: about a quarter of a block tall");
    }
}
