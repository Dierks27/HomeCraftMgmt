package com.dierks.homecraft.food;

import com.dierks.homecraft.config.KitchenConfig.Kitchen;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.farm.Crop;
import com.dierks.homecraft.pack.FoodArt;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.64.0, pictures in the recipe book and JEI ({@code kitchen.book_pictures}). The owner looked for the foods in JEI and
 * found cookies, bread and pumpkin pies: JEI's list is built from each recipe's result, and a result had no model. A
 * recipe's result now carries {@code hcm:<id>} while the switch is on and HCM's models are in the pack, and only then;
 * it is exactly the look a pack player's own copy has (one function makes both), so JEI's "show recipe" on a held food
 * finds it; and each Kitchen ingredient is registered as its two looks, the drawn one first. Matching by food id is
 * unchanged.
 */
class KitchenPicturesTest {

    private static List<KitchenRecipe> everyRecipe() {
        List<KitchenRecipe> all = new ArrayList<>(KitchenRecipes.ALL);
        all.add(CookbookItem.RECIPE);
        return all;
    }

    @Test
    void onlyWhenSwitchedOnAndThePackHasTheModels() {
        Kitchen on = Kitchen.DEFAULTS;
        Kitchen off = new Kitchen(true, true, 0, Set.of(), false);
        assertTrue(KitchenRules.bookPictures(on, true));
        assertFalse(KitchenRules.bookPictures(on, false), "no pack: no client could draw them");
        assertFalse(KitchenRules.bookPictures(off, true), "kitchen.book_pictures: false");
        assertFalse(KitchenRules.bookPictures(new Kitchen(false, true, 0, Set.of(), true), true), "the Kitchen off");
        assertFalse(KitchenRules.bookPictures(null, true));
    }

    @Test
    void aResultCarriesItsModelOnlyWhenOn() {
        for (KitchenRecipe r : everyRecipe()) {
            assertEquals("hcm:" + r.result(), KitchenRules.resultModel(r, true), r.result());
            assertNull(KitchenRules.resultModel(r, false), r.result() + " is plain with the pictures off");
            assertTrue(FoodArt.draws(r.result()), "the pack has a picture for " + r.result());
        }
        assertNull(KitchenRules.resultModel(null, true));
    }

    /**
     * The result in the recipe book and the food in a pack player's hand are the same item: both are
     * {@link KitchenItems#look}, which is {@link KitchenItems#make} and one model, the same model. So are a crafted
     * result, {@code /hcm food give}, the Cookbook's tiles and what the look-over settles an item on.
     */
    @Test
    void theResultIsThePackPlayersOwnLook() throws Exception {
        List<String> ids = new ArrayList<>(FoodCatalog.ids());
        ids.addAll(FoodTag.PRODUCE);
        for (String produce : FoodTag.PRODUCE) {
            ids.add(FoodTag.seedsOf(produce));
        }
        ids.add(CookbookItem.ID);
        for (String id : ids) {
            assertEquals(FoodArt.modelId(id), KitchenItems.modelFor(id, true), id + ": the pack-on look's model");
            assertNull(KitchenItems.modelFor(id, false), id + ": the pack-off look has none");
        }
        for (KitchenRecipe r : everyRecipe()) {
            assertEquals(KitchenItems.modelFor(r.result(), true), KitchenRules.resultModel(r, true),
                    r.result() + ": the recipe's result and the held food carry the same model");
        }
        assertNull(KitchenItems.modelFor("nope", true), "nothing the pack doesn't draw");
        // one function makes them all (the server side can't be built in a test: this pins the wiring)
        String items = source("food/KitchenItems.java");
        String look = between(items, "public static ItemStack look(String id, int amount, boolean on) {", "\n    }\n");
        assertTrue(look.contains("ItemStack item = make(id, amount);"), "the look starts from make()");
        assertEquals(1, count(look, ".setData("), "and adds one component, nothing else: " + look);
        assertTrue(look.contains("setData(DataComponentTypes.ITEM_MODEL, Key.key(model))"), look);
        String service = source("food/KitchenService.java");
        assertTrue(service.contains("ItemStack result = KitchenItems.look(r.result(), r.amount(), pictured);"),
                "a registered recipe's result is the look");
        assertTrue(service.contains("ItemStack it = KitchenItems.look(p.food(), 1, on);"),
                "and so is each ingredient picture");
        assertTrue(service.contains("RecipeChoice byId = byId(p.food(), exact.getFirst());"),
                "the drawn look is the one shown where Paper matches by food id");
        assertTrue(service.contains("id.equals(KitchenItems.idOf(stack))"), "matched by food id, whatever the look");
        // compiled against 26.2 build 107, which has no predicateChoice: looked up by name, never linked
        assertFalse(service.contains("RecipeChoice.predicateChoice("), "never called directly: it would not link on 107");
        assertTrue(service.contains("findStatic(RecipeChoice.class, \"predicateChoice\""), "looked up by name");
        assertTrue(service.contains("ItemStack fixed = KitchenItems.settled(it, on);"),
                "the look-over settles a held food on it");
        String settled = between(items, "public static ItemStack settled(ItemStack item, boolean on) {", "\n    }\n");
        assertTrue(settled.contains("kept(id, on && packModel(id) != null)") && settled.contains("item.isSimilar(want)"),
                "compared with the look itself: " + settled);
        // withModel (a crafted result, /hcm food give, a pickup) sets the same key on a make()
        assertTrue(items.contains("String model = FoodArt.modelId(id);"));
        assertTrue(source("food/KitchenGuard.java").contains("ItemStack result = KitchenItems.make(mine.result(), "
                + "mine.amount());"), "a crafted result is make() with the crafter's look");
    }

    @Test
    void aKitchenIngredientIsRegisteredAsItsTwoLooks() {
        Part tomato = Part.food("tomato");
        Part bread = Part.plain(Material.BREAD);
        assertEquals(List.of(true, false), KitchenRules.looks(tomato, true), "drawn first: the book shows the picture");
        assertEquals(List.of(), KitchenRules.looks(bread, true), "a plain vanilla part stays a material");
        assertEquals(List.of(), KitchenRules.looks(tomato, false), "pictures off: by its base material, as before");
        assertEquals(List.of(), KitchenRules.looks(null, true));
        // every tagged part of every recipe is something with an item of its own, so both looks can be made
        for (KitchenRecipe r : everyRecipe()) {
            for (Part p : r.parts()) {
                if (p.tagged()) {
                    assertTrue(FoodCatalog.get(p.food()) != null || Crop.byProduce(p.food()) != null,
                            r.result() + " takes " + p.food());
                    assertTrue(FoodArt.draws(p.food()), p.food() + " has a picture");
                    assertNotNull(KitchenRecipes.baseOf(p.food()));
                }
            }
        }
    }

    /** The check by food id is the same with the pictures on: either look is the part, a plain lookalike never. */
    @Test
    void matchingByFoodIdIsUnchanged() {
        KitchenRecipe brownie = KitchenRecipes.making("brownie").getFirst();
        List<KitchenRecipes.Slot> right = List.of(new KitchenRecipes.Slot(Material.BONE_MEAL, "batter"),
                new KitchenRecipes.Slot(Material.BRICK, "chocolate"), new KitchenRecipes.Slot(Material.BRICK, "chocolate"));
        assertTrue(KitchenRecipes.accepts(brownie, right));
        List<KitchenRecipes.Slot> brick = List.of(new KitchenRecipes.Slot(Material.BONE_MEAL, "batter"),
                new KitchenRecipes.Slot(Material.BRICK, null), new KitchenRecipes.Slot(Material.BRICK, "chocolate"));
        assertFalse(KitchenRecipes.accepts(brownie, brick), "a real brick is no chocolate");
    }

    static String source(String file) throws Exception {
        return Files.readString(Path.of("src/main/java/com/dierks/homecraft", file), StandardCharsets.UTF_8);
    }

    private static String between(String s, String from, String to) {
        int a = s.indexOf(from);
        assertTrue(a >= 0, from);
        int b = s.indexOf(to, a);
        assertTrue(b > a, to);
        return s.substring(a, b);
    }

    private static int count(String s, String what) {
        int n = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }
}
