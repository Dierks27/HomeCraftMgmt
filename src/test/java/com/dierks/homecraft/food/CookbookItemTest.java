package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipes.Slot;
import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.64.0, the Cookbook you hold: a book tagged as a Kitchen item, with its own picture in the pack and a recipe of the
 * Kitchen's (a book and wheat) that clashes with nothing; a right-click opens it, but never in an HCM game, and a
 * crafting table still answers its own tap.
 */
class CookbookItemTest {

    @Test
    void aBookTaggedAsAKitchenItem() throws Exception {
        assertEquals("cookbook", CookbookItem.ID);
        assertEquals(Material.GUSTER_BANNER_PATTERN, CookbookItem.BASE, "a sheet of paper without the pack: no book,"
                + " or JEI lists the Cookbook under the bookshelf and the enchanting table");
        assertNull(FoodCatalog.get(CookbookItem.ID), "not a dish: nothing eats it and no treat comes of it");
        assertTrue(FoodArt.draws(CookbookItem.ID), "its own picture in the pack");
        assertEquals("hcm:cookbook", KitchenItems.modelFor(CookbookItem.ID, true), "for a holder whose pack loaded");
        assertNull(KitchenItems.modelFor(CookbookItem.ID, false), "its plain base for everyone else");
        assertTrue(PackModels.modelNames().contains(CookbookItem.ID), "so the owner's drop-in can replace it");
        // tagged with the Kitchen's own tag, so the Kitchen's guards and its look-over hold for it
        String src = KitchenPicturesTest.source("food/CookbookItem.java");
        assertTrue(src.contains("FoodTag.tag(item, ID);"), "tagged");
        assertTrue(src.contains("return ID.equals(KitchenItems.idOf(item));"), "and known by its tag, not its looks");
        assertTrue(KitchenPicturesTest.source("food/KitchenItems.java").contains("return CookbookItem.item(amount);"),
                "the one item every Cookbook is");
    }

    @Test
    void itsRecipeIsABookAndWheat() {
        KitchenRecipe r = CookbookItem.RECIPE;
        assertEquals(Kind.CRAFT, r.kind());
        assertEquals(CookbookItem.ID, r.result());
        assertEquals(1, r.amount());
        assertEquals("food_cookbook", r.key(null));
        assertEquals(List.of("food_cookbook"), r.keys());
        List<Material> takes = new ArrayList<>();
        for (Part p : r.parts()) {
            assertFalse(p.tagged(), "plain vanilla things only: anyone can make one on day one");
            assertEquals(1, p.plain().size());
            takes.add(p.plain().getFirst());
        }
        assertEquals(List.of(Material.BOOK, Material.WHEAT), takes);
        assertTrue(r.parts().size() <= 4, "it fits the inventory's own grid");
        assertFalse(KitchenRecipes.ALL.contains(r), "not one of the foods' recipes");
        assertNull(KitchenRecipes.byKey("food_cookbook"), "nor under a food's key");
        // a book and wheat make it, a Cookbook is never the book, and wheat alone or two books don't
        assertTrue(KitchenRecipes.accepts(r, List.of(new Slot(Material.WHEAT, null), new Slot(Material.BOOK, null))));
        assertFalse(KitchenRecipes.accepts(r, List.of(new Slot(Material.BOOK, CookbookItem.ID),
                new Slot(Material.WHEAT, null))), "a Cookbook is not a plain book");
        assertFalse(KitchenRecipes.accepts(r, List.of(new Slot(Material.WHEAT, null))));
        assertFalse(KitchenRecipes.accepts(r, List.of(new Slot(Material.BOOK, null), new Slot(Material.BOOK, null))));
        // and nobody else's recipe takes a Cookbook (a bookshelf, an enchanting table)
        assertFalse(KitchenRecipes.foreignAllowed(List.of(new Slot(Material.BOOK, CookbookItem.ID))));
    }

    /** No Kitchen recipe takes a book at all, so the recipe book can never mistake one for the other. */
    @Test
    void itClashesWithNoKitchenRecipe() {
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            for (Part p : r.parts()) {
                assertFalse(KitchenRecipes.materials(p).contains(Material.BOOK), r.result() + " takes a book");
            }
            assertFalse(r.keys().contains("food_cookbook"));
        }
        for (Dish d : FoodCatalog.ALL) {
            assertFalse(d.base() == Material.BOOK, d.id() + " is a book underneath");
            assertFalse(d.base() == CookbookItem.BASE, d.id() + " is the Cookbook underneath");
        }
        for (com.dierks.homecraft.food.farm.Crop c : com.dierks.homecraft.food.farm.Crop.values()) {
            assertFalse(c.seedsBase() == CookbookItem.BASE || c.produceBase() == CookbookItem.BASE, c.id());
        }
    }

    @Test
    void registeredAndUnlockedWithTheKitchens() throws Exception {
        String service = KitchenPicturesTest.source("food/KitchenService.java");
        assertTrue(service.contains("added += register(CookbookItem.RECIPE);"), "registered with the Kitchen's recipes");
        assertTrue(service.contains("p.discoverRecipes(new ArrayList<>(registered.keySet()));"),
                "and every registered key is unlocked for a player on join");
        int register = service.indexOf("void registerRecipes() {");
        int off = service.indexOf("if (!k.enabled()) {", register);
        int book = service.indexOf("register(CookbookItem.RECIPE)", register);
        assertTrue(register >= 0 && off > register && book > off, "only while the Kitchen is on");
    }

    @Test
    void aRightClickOpensIt() {
        assertTrue(CookbookItem.opens(true, false, null, false, false), "in the air");
        assertTrue(CookbookItem.opens(true, false, Material.GRASS_BLOCK, false, false), "on a block");
        assertTrue(CookbookItem.opens(true, false, Material.CHISELED_BOOKSHELF, false, false),
                "on a chiseled bookshelf: read, never shelved");
        assertTrue(CookbookItem.opens(true, false, Material.CAMPFIRE, false, false), "nothing cooks a Cookbook");
        assertFalse(CookbookItem.opens(false, false, null, false, false), "a plain book is no Cookbook");
    }

    @Test
    void neverInAGame() {
        assertFalse(CookbookItem.opens(true, true, null, false, false));
        assertFalse(CookbookItem.opens(true, true, Material.GRASS_BLOCK, false, false));
        assertFalse(CookbookItem.opens(true, true, Material.GRASS_BLOCK, true, false), "sneaking or not");
    }

    @Test
    void aTableStillAnswersItsOwnTap() {
        for (Material m : Set.of(Material.CRAFTING_TABLE, Material.FURNACE, Material.SMOKER, Material.CHEST,
                Material.BARREL, Material.OAK_DOOR, Material.SPRUCE_TRAPDOOR, Material.OAK_FENCE_GATE,
                Material.STONE_BUTTON, Material.LEVER, Material.RED_BED, Material.SHULKER_BOX,
                Material.BLUE_SHULKER_BOX, Material.LECTERN)) {
            assertTrue(CookbookItem.answersTaps(m), m.name());
            assertFalse(CookbookItem.opens(true, false, m, false, false), m + " opens itself");
            assertTrue(CookbookItem.opens(true, false, m, true, false), "sneaking reads the book at a " + m);
        }
        assertFalse(CookbookItem.answersTaps(Material.STONE));
        assertFalse(CookbookItem.answersTaps(Material.FARMLAND));
        assertFalse(CookbookItem.answersTaps(null));
        assertFalse(CookbookItem.opens(true, false, Material.STONE, false, true), "one of HCM's own blocks: its to answer");
        assertFalse(CookbookItem.opens(true, false, Material.STONE, true, true));
    }
}
