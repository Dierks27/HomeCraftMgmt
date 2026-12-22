package com.dierks.homecraft.food;

import com.dierks.homecraft.food.Dish.Group;
import com.dierks.homecraft.food.Dish.Style;
import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import com.dierks.homecraft.pack.FoodArt;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Kitchen's catalog (0.63, the owner: "I think we need to add a bunch of food to minecraft"): about 30 foods across
 * meals, breakfast, treats and drinks, each with a unique id, a base item, a picture and a way to make it; the numbers
 * (a big meal beats a steak a little, a snack is quick, a drink is drunk); and the rules that keep the recipe book's
 * click-to-fill and the recipe check from mixing two things up.
 */
class FoodCatalogTest {

    @Test
    void aboutThirtyFoodsInFourGroups() {
        int foods = FoodCatalog.foods().size();
        assertTrue(foods >= 28 && foods <= 36, "about 30 foods: " + foods);
        for (Group g : List.of(Group.MEAL, Group.BREAKFAST, Group.TREAT, Group.DRINK)) {
            assertTrue(FoodCatalog.of(g).size() >= 5, "a handful of " + g + ": " + FoodCatalog.of(g).size());
        }
        assertTrue(FoodCatalog.of(Group.INGREDIENT).size() >= 8, "and the ingredients they're made from");
    }

    @Test
    void everyDishIsComplete() {
        Set<String> ids = new HashSet<>();
        for (Dish d : FoodCatalog.ALL) {
            assertTrue(d.id().matches("[a-z][a-z0-9_]*"), "a snake_case id: " + d.id());
            assertTrue(ids.add(d.id()), "a unique id: " + d.id());
            assertFalse(FoodTag.PRODUCE.contains(d.id()), "not a produce id: " + d.id());
            assertFalse(d.id().endsWith("_seeds"), "not a seed id: " + d.id());
            assertNotNull(d.base(), d.id() + " has a base item");
            assertTrue(FoodArt.draws(d.id()), d.id() + " has a picture");
            assertEquals("hcm:" + d.id(), d.modelId());
            assertEquals(FoodArt.modelId(d.id()), d.modelId());
            assertFalse(KitchenRecipes.making(d.id()).isEmpty(), d.id() + " has a recipe");
            assertNotNull(d.name());
            assertTrue(d.name().length() <= 22, "a short name: " + d.name());
            if (d.lore() != null) {
                assertTrue(d.lore().replaceAll("&.", "").length() <= 20, "one short line at most: " + d.lore());
            }
            assertEquals(d, FoodCatalog.get(d.id()));
        }
        assertEquals(List.of(), FoodArt.missing(), "every dish has a picture");
        for (String produce : FoodTag.PRODUCE) {
            assertTrue(FoodArt.draws(produce), "the crops' " + produce + " has a picture");
            assertTrue(FoodArt.draws(FoodTag.seedsOf(produce)), "and its seed packet");
            assertNotNull(Produce.base(produce), "and a base the recipes register it as");
        }
        assertNull(FoodCatalog.get("nope"));
    }

    @Test
    void theNumbers() {
        // vanilla's steak: 8 hunger, 12.8 saturation, 1.6 s
        for (Dish d : FoodCatalog.ALL) {
            if (!d.edible()) {
                assertEquals(0, d.nutrition(), d.id());
                assertNull(d.treat(), "an ingredient that isn't eaten gives no treat: " + d.id());
                continue;
            }
            assertTrue(d.nutrition() >= 2 && d.nutrition() <= 10, "2-10 hunger: " + d.id());
            assertTrue(d.saturation() > 0 && d.saturation() <= d.nutrition() * 1.5f, "sensible saturation: " + d.id());
            assertTrue(d.seconds() >= 0.5f && d.seconds() <= 2.0f, "a sensible eating time: " + d.id());
            if (d.nutrition() <= 4 && d.group() != Group.DRINK) {
                assertTrue(d.seconds() <= 1.0f, "a snack is quick: " + d.id());
            }
            if (d.nutrition() >= 9) {
                assertTrue(d.saturation() >= 12f, "a big meal beats a steak a little: " + d.id());
            }
        }
        long big = FoodCatalog.ALL.stream().filter(d -> d.nutrition() > 8).count();
        assertTrue(big >= 6, "several meals beat a steak: " + big);
        assertTrue(FoodCatalog.ALL.stream().allMatch(d -> d.nutrition() <= 10), "but only a little");
    }

    @Test
    void drinksAreDrunkAndBowlsComeBack() {
        for (Dish d : FoodCatalog.of(Group.DRINK)) {
            assertEquals(Style.DRINK, d.style(), d.id());
            assertEquals(Material.OMINOUS_BOTTLE, d.base(), "a drink is in a bottle (one no brewing stand takes): "
                    + d.id());
            assertTrue(d.tint() >= 0, "with its own colour: " + d.id());
            assertEquals(Material.GLASS_BOTTLE, KitchenItems.remainder(d.style()), "the bottle comes back");
        }
        assertEquals(Material.BOWL, KitchenItems.remainder(Style.BOWL), "the bowl comes back");
        assertNull(KitchenItems.remainder(Style.EAT));
        int bowls = 0;
        for (Dish d : FoodCatalog.ALL) {
            if (d.style() == Style.BOWL) {
                bowls++;
                assertTrue(d.base().name().endsWith("_STEW") || d.base().name().endsWith("_SOUP"),
                        "a bowl food looks like one: " + d.id() + " " + d.base());
                boolean bowlIn = false;
                for (KitchenRecipe r : KitchenRecipes.making(d.id())) {
                    bowlIn |= r.parts().contains(Part.plain(Material.BOWL));
                }
                assertTrue(bowlIn, "a bowl goes in, so one comes back: " + d.id());
            }
            if (d.style() == Style.DRINK) {
                boolean bottle = false;
                for (KitchenRecipe r : KitchenRecipes.making(d.id())) {
                    bottle |= r.parts().contains(Part.plain(Material.GLASS_BOTTLE)) || r.kind() == Kind.COOK;
                }
                assertTrue(bottle, "a glass bottle goes in, so one comes back: " + d.id());
            }
        }
        assertTrue(bowls >= 4, "soups and bowls: " + bowls);
    }

    /** Whether {@code id} can be made from vanilla things alone (no produce anywhere down its recipes). */
    private static boolean vanillaOnly(String id, Set<String> seen) {
        if (FoodTag.PRODUCE.contains(id)) {
            return false;
        }
        if (!seen.add(id)) {
            return false;
        }
        for (KitchenRecipe r : KitchenRecipes.making(id)) {
            boolean ok = true;
            for (Part p : r.parts()) {
                if (p.tagged() && !vanillaOnly(p.food(), new HashSet<>(seen))) {
                    ok = false;
                }
            }
            if (ok) {
                return true;
            }
        }
        return false;
    }

    @Test
    void everyRecipeIsMadeOfKnownThingsAndMostFoodsNeedNoFarm() {
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            assertNotNull(FoodCatalog.get(r.result()), "makes a dish: " + r.result());
            assertTrue(r.amount() >= 1 && r.amount() <= 4, r.result());
            assertFalse(r.parts().isEmpty(), r.result());
            assertTrue(r.parts().size() <= 9, "fits a crafting table: " + r.result());
            if (r.kind() == Kind.COOK) {
                assertEquals(1, r.parts().size(), "one thing cooks: " + r.result());
                assertFalse(r.stations().isEmpty(), r.result());
            } else {
                assertTrue(r.stations().isEmpty(), r.result());
            }
            for (Part p : r.parts()) {
                if (p.tagged()) {
                    assertTrue(FoodCatalog.get(p.food()) != null || FoodTag.PRODUCE.contains(p.food()),
                            "a known part: " + p.food() + " in " + r.result());
                    assertFalse(p.food().endsWith("_seeds"), "nobody eats seeds");
                } else {
                    assertFalse(p.plain().isEmpty(), r.result());
                }
                assertFalse(KitchenRecipes.materials(p).isEmpty(), "registered as a material: " + p);
            }
        }
        int vanilla = 0;
        List<String> farmed = new ArrayList<>();
        for (Dish d : FoodCatalog.foods()) {
            if (vanillaOnly(d.id(), new HashSet<>())) {
                vanilla++;
            } else {
                farmed.add(d.id());
            }
        }
        assertTrue(vanilla * 3 >= FoodCatalog.foods().size() * 2,
                "most foods can be made before anyone has farmed: " + vanilla + "; needing crops: " + farmed);
        assertFalse(farmed.isEmpty(), "and the crops are worth growing");
        // the produce goes where it makes sense
        for (String[] use : new String[][]{{"tomato", "tomato_sauce"}, {"tomato", "cheeseburger"},
                {"lettuce", "cheeseburger"}, {"lettuce", "taco"}, {"corn", "popcorn"}, {"corn", "tortilla"},
                {"rice", "sushi_roll"}, {"rice", "fried_rice"}, {"strawberry", "strawberry_shortcake"},
                {"strawberry", "strawberry_smoothie"}, {"strawberry", "strawberry_ice_cream"},
                {"chili_pepper", "taco"}}) {
            boolean in = false;
            for (KitchenRecipe r : KitchenRecipes.making(use[1])) {
                in |= r.parts().contains(Part.food(use[0]));
            }
            assertTrue(in, use[0] + " goes in " + use[1]);
        }
        assertTrue(KitchenRecipes.making("pizza").getFirst().parts().contains(Part.food("raw_pizza")),
                "raw pizza cooks into pizza");
    }

    @Test
    void everyStationIsUsed() {
        Set<Station> used = new HashSet<>();
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            used.addAll(r.stations());
        }
        assertEquals(Set.of(Station.values()), used, "the furnace, the smoker and the campfire all cook something");
    }

    /** What each tagged input's base is, the produce included (whatever {@link Produce} returns: on merge, CropItems'). */
    private static Map<String, Material> inputBases() {
        Map<String, Material> out = new TreeMap<>();
        for (String id : KitchenRecipes.inputs()) {
            out.put(id, KitchenRecipes.baseOf(id));
        }
        return out;
    }

    @Test
    void noTwoInputsLookTheSameToTheServer() {
        // Every tagged input's base is its own: no two ingredients (or produce) share one, and none is a vanilla item a
        // Kitchen recipe also takes plain. Otherwise the recipe book's click-to-fill and the server's material match could
        // take the one for the other. If this fails after merging the crops, give the produce a different base.
        // (The bases are items vanilla does nothing with, VanillaUsesTest; this still has to hold among themselves:
        // where the recipes are registered by material, two inputs on one base would make two recipes one.)
        Map<String, Material> bases = inputBases();
        assertTrue(bases.size() >= 20, "the ingredients, the foods cooked on and the six crops: " + bases.keySet());
        Map<Material, String> seen = new HashMap<>();
        for (Map.Entry<String, Material> e : bases.entrySet()) {
            assertNotNull(e.getValue(), "a base for " + e.getKey());
            String other = seen.put(e.getValue(), e.getKey());
            assertNull(other, e.getKey() + " and " + other + " are both " + e.getValue());
        }
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            for (Part p : r.parts()) {
                if (!p.tagged()) {
                    for (Material m : p.plain()) {
                        assertFalse(seen.containsKey(m), r.result() + " takes plain " + m + ", which is "
                                + seen.get(m) + "'s base");
                    }
                }
            }
        }
    }

    @Test
    void noTwoRecipesTakeTheSameMaterials() {
        // The server finds a recipe by materials; two Kitchen recipes with the same ones would hide each other.
        Map<String, String> crafted = new HashMap<>();
        Map<String, String> cooked = new HashMap<>();
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            if (r.kind() == Kind.CRAFT) {
                List<String> mats = new ArrayList<>();
                for (Part p : r.parts()) {
                    mats.add(KitchenRecipes.materials(p).toString());
                }
                mats.sort(String::compareTo);
                String other = crafted.put(mats.toString(), r.result());
                assertNull(other, r.result() + " and " + other + " take the same materials " + mats);
            } else {
                for (Station s : r.stations()) {
                    for (Material m : KitchenRecipes.materials(r.input())) {
                        String other = cooked.put(s + ":" + m, r.result());
                        assertNull(other, r.result() + " and " + other + " both cook " + m + " at " + s);
                        assertEquals(r, KitchenRecipes.cookedFrom(s, m));
                    }
                }
            }
        }
    }

    @Test
    void theRecipeKeys() {
        Set<String> keys = new HashSet<>();
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            for (String k : r.keys()) {
                assertTrue(k.matches("food_[a-z0-9_]+"), k);
                assertTrue(keys.add(k), "a unique key: " + k);
                assertEquals(r, KitchenRecipes.byKey(k));
                assertFalse(KitchenRecipes.farmKey(k), "never the crops' prefix: " + k);
            }
        }
        assertEquals("food_pizza_smoker", KitchenRecipes.making("pizza").getFirst().key(Station.SMOKER));
        assertEquals("food_cheeseburger", KitchenRecipes.making("cheeseburger").getFirst().key(null));
        assertTrue(KitchenRecipes.farmKey("farm_tomato_seeds"));
        assertNull(KitchenRecipes.byKey("food_nothing"));
    }
}
