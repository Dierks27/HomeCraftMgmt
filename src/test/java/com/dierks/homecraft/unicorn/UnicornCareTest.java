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
            assertEquals(Treat.FOOD, UnicornCare.treat(food, true, false), food);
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
        assertFalse(t.used());
        assertTrue(Treat.FOOD.used() && Treat.POTION.used());
    }

    @Test
    void aHeldButtonFeedsItNoFasterThanItChews() {
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, UnicornCare.LATELY, 0));
        assertEquals(Bite.CHEWS, UnicornCare.bite(Treat.FOOD, 4, 1));
        assertEquals(Bite.CHEWS, UnicornCare.bite(Treat.POTION, 4, 0));
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.FOOD, UnicornCare.CHEWS, 1));
    }

    @Test
    void enoughIsEnoughButForMedicine() {
        assertEquals(Bite.FULL, UnicornCare.bite(Treat.FOOD, UnicornCare.CHEWS, UnicornCare.ENOUGH));
        assertEquals(Bite.TAKES, UnicornCare.bite(Treat.POTION, UnicornCare.CHEWS, UnicornCare.ENOUGH));
    }

    @Test
    void whoStrokesIt() {
        assertTrue(UnicornCare.strokes(false, true, false), "anybody's may be stroked");
        assertFalse(UnicornCare.strokes(true, true, false), "its rider gets on");
        assertTrue(UnicornCare.strokes(true, true, true), "or strokes it, sneaking");
        assertFalse(UnicornCare.strokes(false, false, false), "not with a sword");
    }
}
