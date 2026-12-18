package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.pack.FoodArt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * 0.63: the Kitchen's foods stay in the kitchen. Nothing the Clubhouse shows (its decorations, the ball pit, the claw
 * machines, the display case, the prize counter) is one of the Kitchen's foods, ingredients or produce, by its pack
 * model or its id: Lilah already asks if she can eat the things in the Arcade Room ({@link ArcadeNoFoodTest}).
 */
class KitchenNotOnShowTest {

    @Test
    void noKitchenFoodIsOnShow() {
        List<String> shown = new ArrayList<>();
        for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(ClubhouseSettings.defaults().box(),
                ClubhousePlanner.Rooms.BOTH)) {
            shown.add(p.what());
        }
        shown.addAll(List.of(ClubhousePlanner.PLUSH_LOW));
        shown.addAll(List.of(ClubhousePlanner.PLUSH_HIGH));
        shown.addAll(List.of(ClubhousePlanner.ARCADE_PRIZES));
        shown.addAll(List.of(ClubhousePlanner.CLAW_PLUSH));
        shown.addAll(List.of(ClubhousePlanner.BALLS));
        for (String what : shown) {
            String w = what == null ? "" : what.toLowerCase(Locale.ROOT);
            for (String id : FoodArt.names()) {
                assertFalse(w.equals(FoodArt.modelId(id)) || w.equals(id), "a Kitchen food on show: " + what);
            }
        }
    }
}
