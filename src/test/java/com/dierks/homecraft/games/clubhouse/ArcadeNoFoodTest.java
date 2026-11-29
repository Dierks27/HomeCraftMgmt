package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * 0.61.0, the owner: Lilah keeps asking if she can eat the things in the Arcade Room. The display case, the claw
 * machines and the prize counter show no food.
 */
class ArcadeNoFoodTest {

    @Test
    void nothingOnShowInTheArcadeRoomIsFood() {
        List<String> shown = new ArrayList<>();
        shown.addAll(List.of(ClubhousePlanner.PLUSH_LOW));
        shown.addAll(List.of(ClubhousePlanner.PLUSH_HIGH));
        shown.addAll(List.of(ClubhousePlanner.ARCADE_PRIZES));
        shown.addAll(List.of(ClubhousePlanner.CLAW_PLUSH));
        shown.addAll(List.of(ClubhousePlanner.BALLS));
        for (String s : shown) {
            assertFalse(BallPitBallsTest.FOOD.contains(s), "looks like food: " + s);
        }
        for (String fishy : List.of("PUFFERFISH", "TROPICAL_FISH", "COOKIE", "CAKE", "HONEYCOMB", "TURTLE_EGG")) {
            assertFalse(shown.contains(fishy), "gone from the room: " + fishy);
        }
    }
}
