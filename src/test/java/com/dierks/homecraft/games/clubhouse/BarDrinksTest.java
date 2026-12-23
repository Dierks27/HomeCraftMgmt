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
     * 0.61.0 (the owner: "we only have a short window of the double shrink"), and plan 20: tiny you lasts long enough to
     * go exploring, everywhere, with one warning five seconds before it wears off.
     */
    @Test
    void tinyYouLastsLongEnoughToGoExploringWithAWarning() {
        assertEquals(4 * 60 * 20, BarDrinks.tinyLimit(ClubhouseSettings.MINI_DRINK_SECONDS * 20), "four minutes");
        assertEquals(300 * 20, BarDrinks.tinyLimit(300 * 20), "longer when config says so");
        assertEquals(ClubhouseSettings.defaults().miniDrinkSeconds(), ClubhouseSettings.MINI_DRINK_SECONDS);
        int warned = 0;
        for (int t = 0; t < BarDrinks.TINY_TICKS; t++) {
            if (BarDrinks.warnAt(t, 60 * 20)) {
                warned++;
                assertEquals(BarDrinks.TINY_TICKS - BarDrinks.WARN_TICKS, t, "five seconds before");
            }
        }
        assertEquals(1, warned, "once");
    }
}
