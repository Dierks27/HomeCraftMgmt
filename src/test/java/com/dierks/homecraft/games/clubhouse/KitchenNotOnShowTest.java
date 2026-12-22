package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.pack.FoodArt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63: the Kitchen's foods stay in the kitchen. Nothing the Clubhouse shows (its decorations, the ball pit, the claw
 * machines, the display case, the prize counter) is one of the Kitchen's foods, ingredients or produce, by its pack
 * model or its id: Lilah already asks if she can eat the things in the Arcade Room ({@link ArcadeNoFoodTest}).
 */
class KitchenNotOnShowTest {

    /** Everything the Clubhouse shows: its decorations, and the Arcade Room's lists. */
    private static List<String> shown() {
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
        return shown;
    }

    /**
     * Nor is anything on show the music disc or the banner pattern a Kitchen or farm item is built on (what the item
     * looks like to a player without the pack; an ingredient, a crop and a seed packet each have one of their own, so
     * that no vanilla recipe names them). The Clubhouse shows discs of its own (the jukebox corner's Cat, 13 and Blocks,
     * the prize counter's Pigstep), and none of those is a base, so a tomato never looks like a prize on the counter.
     * If this fails, show another disc: there are four the Kitchen leaves alone, and its own must stay as they are
     * for the items players hold.
     */
    @Test
    void noKitchenBaseIsOnShow() {
        java.util.Map<String, String> bases = new java.util.TreeMap<>();
        for (com.dierks.homecraft.food.Dish d : com.dierks.homecraft.food.FoodCatalog.ALL) {
            bases.put(d.base().name(), d.id());
        }
        for (com.dierks.homecraft.food.farm.Crop c : com.dierks.homecraft.food.farm.Crop.values()) {
            bases.put(c.produceBase().name(), c.id());
            bases.put(c.seedsBase().name(), c.seedsId());
        }
        bases.put(com.dierks.homecraft.food.CookbookItem.BASE.name(), com.dierks.homecraft.food.CookbookItem.ID);
        bases.keySet().removeIf(b -> !b.startsWith("MUSIC_DISC_") && !b.endsWith("_BANNER_PATTERN"));
        assertTrue(bases.size() >= 20, "the discs and the patterns the Kitchen and the farm are built on: " + bases);
        boolean discOnShow = false;
        for (String what : shown()) {
            String w = what == null ? "" : what.toUpperCase(Locale.ROOT);
            assertFalse(bases.containsKey(w), what + " is on show, and is what " + bases.get(w) + " is built on");
            discOnShow |= w.startsWith("MUSIC_DISC_");
        }
        assertTrue(discOnShow, "fixture: the Clubhouse does show discs, so this checks something");
    }

    @Test
    void noKitchenFoodIsOnShow() {
        List<String> shown = shown();
        for (String what : shown) {
            String w = what == null ? "" : what.toLowerCase(Locale.ROOT);
            for (String id : FoodArt.names()) {
                assertFalse(w.equals(FoodArt.modelId(id)) || w.equals(id), "a Kitchen food on show: " + what);
            }
        }
    }
}
