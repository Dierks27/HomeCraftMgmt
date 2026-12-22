package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Station;
import com.dierks.homecraft.food.KitchenRecipes.Slot;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How a Kitchen recipe is matched (0.63): the server finds it by materials, then every item is checked by its food id.
 * The right tagged items make it, in any order; an untagged lookalike (a plain beetroot for a tomato, a plain bone meal
 * for the batter) never does, nor a Kitchen item where a plain vanilla one goes (a pizza for a pumpkin pie); and nobody
 * else's recipe takes a Kitchen item.
 */
class KitchenRecipesTest {

    private static KitchenRecipe recipe(String result) {
        return KitchenRecipes.making(result).getFirst();
    }

    /** A tagged item as the check sees it: its base material and its id. */
    private static Slot tagged(String id) {
        Material m = KitchenRecipes.baseOf(id);
        assertNotNull(m, id);
        return new Slot(m, id);
    }

    /** A plain vanilla item: no food id. */
    private static Slot plain(Material m) {
        return new Slot(m, null);
    }

    private static List<Slot> grid(Slot... s) {
        return new ArrayList<>(Arrays.asList(s));
    }

    @Test
    void theRightTaggedItemsMakeItInAnyOrder() {
        KitchenRecipe burger = recipe("cheeseburger");
        assertTrue(KitchenRecipes.accepts(burger, grid(plain(Material.BREAD), plain(Material.COOKED_BEEF),
                tagged("cheese"), tagged("lettuce"), tagged("tomato"))));
        assertTrue(KitchenRecipes.accepts(burger, grid(tagged("tomato"), tagged("cheese"), plain(Material.COOKED_BEEF),
                tagged("lettuce"), plain(Material.BREAD))), "shapeless: any order");
        KitchenRecipe pizza = recipe("raw_pizza");
        assertTrue(KitchenRecipes.accepts(pizza, grid(tagged("dough"), tagged("tomato_sauce"), tagged("cheese"))));
        KitchenRecipe grilled = recipe("grilled_cheese");
        assertTrue(KitchenRecipes.accepts(grilled, grid(tagged("toast"), tagged("cheese"), tagged("toast"))));
    }

    @Test
    void anUntaggedLookalikeNeverMakesIt() {
        KitchenRecipe burger = recipe("cheeseburger");
        // a plain item of the tomato's base, with no food id
        assertFalse(KitchenRecipes.accepts(burger, grid(plain(Material.BREAD), plain(Material.COOKED_BEEF),
                tagged("cheese"), tagged("lettuce"), plain(KitchenRecipes.baseOf("tomato")))), "a plain lookalike");
        // a plain honeycomb for the cheese
        assertFalse(KitchenRecipes.accepts(burger, grid(plain(Material.BREAD), plain(Material.COOKED_BEEF),
                plain(Material.HONEYCOMB), tagged("lettuce"), tagged("tomato"))));
        // another Kitchen item on the same base is no better
        assertFalse(KitchenRecipes.accepts(recipe("waffles"), grid(plain(Material.BONE_MEAL), tagged("batter"),
                plain(Material.SUGAR))), "a plain bone meal is no batter");
        // a cooked recipe: plain feather on the campfire is no marshmallow
        KitchenRecipe toasted = recipe("toasted_marshmallow");
        assertTrue(KitchenRecipes.accepts(toasted, grid(tagged("marshmallow"))));
        assertFalse(KitchenRecipes.accepts(toasted, grid(plain(Material.FEATHER))));
        assertFalse(toasted.input().takes(Material.FEATHER, null));
        assertTrue(toasted.input().takes(Material.FEATHER, "marshmallow"));
    }

    @Test
    void aKitchenItemIsNeverAPlainVanillaOne() {
        // bread on a campfire is toast; a Kitchen item that happens to be bread underneath (a taco) is not bread
        KitchenRecipe toast = KitchenRecipes.cookedFrom(Station.CAMPFIRE, Material.BREAD);
        assertNotNull(toast);
        assertTrue(KitchenRecipes.accepts(toast, grid(plain(Material.BREAD))));
        assertFalse(KitchenRecipes.accepts(toast, grid(new Slot(Material.BREAD, "taco"))));
        // a hot dog takes plain bread and a plain cooked porkchop: a Kitchen food built on either won't do
        KitchenRecipe hotDog = recipe("hot_dog");
        assertTrue(KitchenRecipes.accepts(hotDog, grid(plain(Material.BREAD), plain(Material.COOKED_PORKCHOP))));
        assertFalse(KitchenRecipes.accepts(hotDog, grid(new Slot(Material.BREAD, "grilled_cheese"),
                plain(Material.COOKED_PORKCHOP))));
        assertFalse(KitchenRecipes.accepts(hotDog, grid(plain(Material.BREAD),
                new Slot(Material.COOKED_PORKCHOP, "bacon_and_eggs"))));
        // the wrong food id on the right material
        assertFalse(KitchenRecipes.accepts(recipe("pizza"), grid(new Slot(Material.PUMPKIN_PIE, "pizza"))),
                "a baked pizza doesn't go back in the oven");
        assertTrue(KitchenRecipes.accepts(recipe("pizza"), grid(tagged("raw_pizza"))));
    }

    /** A tagged item as it was made before the bases changed. */
    private static Slot old(String id) {
        Material m = VanillaUsesTest.OLD.get(id);
        assertNotNull(m, id);
        assertFalse(m == KitchenRecipes.baseOf(id), id + " has a new base");
        return new Slot(m, id);
    }

    /**
     * The bases changed (no vanilla recipe names one now). What players already hold was made on the old ones, and is
     * the same food by its id: every recipe still takes it, alone or mixed with new ones, and it still cooks.
     */
    @Test
    void anItemMadeOnAnOlderBaseIsStillThatFood() {
        assertTrue(VanillaUsesTest.OLD.keySet().containsAll(KitchenRecipes.inputs()), "every input had a base");
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            List<Slot> was = new ArrayList<>();
            List<Slot> mixed = new ArrayList<>();
            boolean flip = false;
            for (KitchenRecipe.Part p : r.parts()) {
                was.add(p.tagged() ? old(p.food()) : plain(p.plain().getFirst()));
                mixed.add(!p.tagged() ? plain(p.plain().getFirst()) : (flip = !flip) ? old(p.food()) : tagged(p.food()));
            }
            assertTrue(KitchenRecipes.accepts(r, was), r.result() + " from items made on the old bases");
            assertTrue(KitchenRecipes.accepts(r, mixed), r.result() + " from old and new together");
            if (r.kind() == KitchenRecipe.Kind.COOK) {
                for (Station at : r.stations()) {
                    Slot in = was.getFirst();
                    assertEquals(r, KitchenRecipes.cooking(at, in.type(), in.food()), r.result() + " at " + at);
                    assertFalse(KitchenRecipes.refusedCooking(at, in.type(), in.food(), any -> true),
                            "an old " + in + " still cooks at " + at);
                }
            }
        }
        // a raw pizza that is still a pumpkin pie goes in the oven; the plain pie it was built on never did
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, Material.PUMPKIN_PIE, "raw_pizza", any -> true));
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, Material.PUMPKIN_PIE, null, any -> true),
                "a plain pumpkin pie is nobody's stand-in any more: vanilla's business");
    }

    @Test
    void whatIsRefusedCooking() {
        Material rawPizza = KitchenRecipes.baseOf("raw_pizza");
        // its own recipe cooks it, where it is registered
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, rawPizza, "raw_pizza", any -> true));
        assertFalse(KitchenRecipes.refusedCooking(Station.SMOKER, rawPizza, "raw_pizza", any -> true));
        assertTrue(KitchenRecipes.refusedCooking(Station.CAMPFIRE, rawPizza, "raw_pizza", any -> true),
                "a pizza doesn't bake on a campfire");
        assertTrue(KitchenRecipes.refusedCooking(Station.FURNACE, rawPizza, "raw_pizza", any -> false),
                "nor anywhere while pizza is left out");
        // a Kitchen item with no recipe there
        assertTrue(KitchenRecipes.refusedCooking(Station.FURNACE, KitchenRecipes.baseOf("pizza"), "pizza", any -> true),
                "a baked pizza doesn't go back in");
        assertTrue(KitchenRecipes.refusedCooking(Station.FURNACE, KitchenRecipes.baseOf("marshmallow"), "marshmallow",
                any -> true), "a marshmallow only toasts on a campfire");
        assertFalse(KitchenRecipes.refusedCooking(Station.CAMPFIRE, KitchenRecipes.baseOf("marshmallow"), "marshmallow",
                any -> true));
        // a plain vanilla item: an egg fries, a plain item of an input's base is refused (the server would find the
        // Kitchen's recipe for it by its material), anything else is vanilla's business
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, Material.EGG, null, any -> true));
        assertTrue(KitchenRecipes.refusedCooking(Station.FURNACE, rawPizza, null, any -> true),
                "a plain " + rawPizza + " is no raw pizza");
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, rawPizza, null, any -> false),
                "with pizza left out nothing is registered for it");
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, Material.BEEF, null, any -> true));
        assertFalse(KitchenRecipes.refusedCooking(Station.FURNACE, Material.IRON_ORE, null, any -> true));
        // no station (a blast furnace): only a food id is refused
        assertTrue(KitchenRecipes.refusedCooking(null, rawPizza, "raw_pizza", any -> true));
        assertFalse(KitchenRecipes.refusedCooking(null, Material.EGG, null, any -> true));
    }

    @Test
    void anyFishForSushi() {
        KitchenRecipe sushi = recipe("sushi_roll");
        assertTrue(KitchenRecipes.accepts(sushi, grid(tagged("rice"), tagged("rice"), plain(Material.DRIED_KELP),
                plain(Material.SALMON))));
        assertTrue(KitchenRecipes.accepts(sushi, grid(tagged("rice"), tagged("rice"), plain(Material.DRIED_KELP),
                plain(Material.COD))));
        assertFalse(KitchenRecipes.accepts(sushi, grid(tagged("rice"), tagged("rice"), new Slot(Material.DRIED_KELP,
                "sushi_roll"), plain(Material.COD))), "a sushi roll is no seaweed");
    }

    @Test
    void theCountsMustAgree() {
        KitchenRecipe grilled = recipe("grilled_cheese");
        assertFalse(KitchenRecipes.accepts(grilled, grid(tagged("toast"), tagged("cheese"))), "one short");
        assertFalse(KitchenRecipes.accepts(grilled, grid(tagged("toast"), tagged("toast"), tagged("cheese"),
                tagged("cheese"))), "one over");
        assertFalse(KitchenRecipes.accepts(grilled, grid(tagged("toast"), tagged("cheese"), tagged("cheese"))),
                "the right count of the wrong things");
        assertFalse(KitchenRecipes.accepts(null, grid()));
        assertFalse(KitchenRecipes.accepts(grilled, null));
    }

    @Test
    void nobodyElsesRecipeTakesAKitchenItem() {
        // a tomato (or anything of the Kitchen) never goes into vanilla's recipes: golden apples, honeycomb blocks, dyes
        assertFalse(KitchenRecipes.foreignAllowed(grid(tagged("tomato"), plain(Material.GOLD_INGOT))));
        assertFalse(KitchenRecipes.foreignAllowed(grid(tagged("cheese"), tagged("cheese"), tagged("cheese"),
                tagged("cheese"))));
        assertFalse(KitchenRecipes.foreignAllowed(grid(tagged("jam"))), "jam is no honey bottle for sugar");
        assertTrue(KitchenRecipes.foreignAllowed(grid(plain(Material.HONEYCOMB), plain(Material.HONEYCOMB))),
                "plain things are vanilla's business");
        assertTrue(KitchenRecipes.foreignAllowed(grid()));
    }
}
