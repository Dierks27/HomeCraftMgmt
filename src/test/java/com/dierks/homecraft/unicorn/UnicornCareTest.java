package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornCare.Bite;
import com.dierks.homecraft.unicorn.UnicornCare.Treat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Being kind to a unicorn: what it likes, that nothing is wasted on it, and that an apple in the hand keeps nobody from riding. */
class UnicornCareTest {

    @Test
    void whatItLikes() {
        for (String food : List.of("APPLE", "CARROT", "GOLDEN_APPLE", "GOLDEN_CARROT", "SUGAR", "WHEAT", "HAY_BLOCK")) {
            assertEquals(food.startsWith("GOLDEN") ? Treat.GOLD : Treat.FOOD, UnicornCare.treat(food, true, false), food);
            assertNull(UnicornCare.treat(food, false, false), "a prize made on one is no food: " + food);
        }
        for (String bottle : List.of("POTION", "SPLASH_POTION", "LINGERING_POTION")) {
            assertEquals(Treat.POTION, UnicornCare.treat(bottle, true, true), bottle);
            assertNull(UnicornCare.treat(bottle, true, false), "water or poison: " + bottle);
            assertNull(UnicornCare.treat(bottle, false, true), "the Kitchen's own drinks are for people: " + bottle);
        }
        assertNull(UnicornCare.treat("MILK_BUCKET", true, false));
        assertNull(UnicornCare.treat("PINK_DYE", true, false), "that is for its wings");
    }

    @Test
    void oneNobodyCanMakeAgainIsOnlyLicked() {
        Treat t = UnicornCare.treat("ENCHANTED_GOLDEN_APPLE", true, false);
        assertEquals(Treat.TOO_GOOD, t);
        for (boolean needs : new boolean[]{true, false}) {
            assertEquals(Bite.LICKS, UnicornCare.bite(t, needs, UnicornCare.LATELY, 0, false));
        }
    }

    @Test
    void oneThingAtATime() {
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, false, UnicornCare.LATELY, 0, false));
        for (Treat t : Treat.values()) {
            assertEquals(Bite.CHEWS, UnicornCare.bite(t, false, 4, 1, false));
            assertEquals(Bite.CHEWS, UnicornCare.bite(t, true, 4, 1, false));
        }
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, false, UnicornCare.CHEWS, 1, false));
    }

    @Test
    void aWellOneTakesOneCostlyThingAndLicksTheNext() {
        for (Treat t : new Treat[]{Treat.POTION, Treat.GOLD}) {
            assertEquals(Bite.TAKES, UnicornCare.bite(t, false, UnicornCare.CHEWS, 1, false));
            assertEquals(Bite.LICKS, UnicornCare.bite(t, false, UnicornCare.CHEWS, 1, true));
            assertEquals(Bite.TAKES, UnicornCare.bite(t, true, UnicornCare.CHEWS, 1, true), "but what makes it well helps");
        }
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, false, UnicornCare.CHEWS, 1, true), "an apple is an apple");
    }

    @Test
    void nobodyIsPutInTheSaddleWhileItThanksThem() {
        assertTrue(UnicornCare.THANKS > UnicornCare.CHEWS && UnicornCare.THANKS > UnicornService.NUZZLES + 20, "nose, then a hop");
    }

    @Test
    void enoughIsEnoughForAWellOne() {
        for (Treat t : Treat.values()) {
            assertEquals(Bite.FULL, UnicornCare.bite(t, false, UnicornCare.CHEWS, UnicornCare.ENOUGH, false), "and a click gets on");
        }
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, true, UnicornCare.CHEWS, UnicornCare.ENOUGH, false));
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.POTION, true, UnicornCare.CHEWS, UnicornCare.ENOUGH, true));
    }

    @Test
    void whoStrokesIt() {
        assertTrue(UnicornCare.strokes(false, true, false), "anybody's may be stroked");
        assertFalse(UnicornCare.strokes(true, true, false), "its rider gets on");
        assertTrue(UnicornCare.strokes(true, true, true), "or strokes it, sneaking");
        assertFalse(UnicornCare.strokes(false, false, false), "not with a sword");
    }
}
