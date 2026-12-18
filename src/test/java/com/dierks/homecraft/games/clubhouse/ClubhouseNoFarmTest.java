package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.food.farm.Crop;
import com.dierks.homecraft.pack.BallArt;
import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.CropArt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * 0.63.0, as {@link ArcadeNoFoodTest} (Lilah keeps asking if she can eat the things in the Arcade Room): the farm's
 * plants and produce never get into the Clubhouse's displays. No Arcade Room prize, plush, claw or ball pit list names a
 * crop's produce or its base item, and none of the Clubhouse's or the ball pit's pack models is a growing plant.
 */
class ClubhouseNoFarmTest {

    @Test
    void noCropOnShowInTheArcadeRoom() {
        List<String> shown = new ArrayList<>();
        shown.addAll(List.of(ClubhousePlanner.PLUSH_LOW));
        shown.addAll(List.of(ClubhousePlanner.PLUSH_HIGH));
        shown.addAll(List.of(ClubhousePlanner.ARCADE_PRIZES));
        shown.addAll(List.of(ClubhousePlanner.CLAW_PLUSH));
        shown.addAll(List.of(ClubhousePlanner.BALLS));
        for (String s : shown) {
            String low = s.toLowerCase(java.util.Locale.ROOT);
            for (Crop c : Crop.values()) {
                assertFalse(low.equals(c.id()) || low.equals(c.seedsId()), "a crop on show: " + s);
                assertFalse(s.equals(c.produceBase().name()), "looks like " + c.displayName() + ": " + s);
                assertFalse(c.look().fruit() != null && s.equals(c.look().fruit().name()), "a plant's fruit: " + s);
            }
            assertFalse(low.startsWith("crop_") || low.startsWith("hcm:crop_"), "a growing plant on show: " + s);
            assertFalse(FoodTag.PRODUCE.contains(low), s);
        }
    }

    @Test
    void noGrowingPlantAmongTheClubhousesModels() {
        for (ClubModels.Model m : ClubModels.all()) {
            assertFalse(m.name().startsWith("crop_"), m.name());
            assertFalse(CropArt.names().contains(m.name()), m.name());
        }
        for (String ball : BallArt.names()) {
            assertFalse(CropArt.names().contains(ball), ball);
        }
    }
}
