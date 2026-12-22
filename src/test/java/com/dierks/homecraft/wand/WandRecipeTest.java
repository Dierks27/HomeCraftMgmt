package com.dierks.homecraft.wand;

import com.dierks.homecraft.food.KitchenRecipe;
import com.dierks.homecraft.food.KitchenRecipes;
import com.dierks.homecraft.food.KitchenRecipes.Slot;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Magic Wand's recipe (a stick, an amethyst shard and glow berries, anywhere in a grid) is nobody else's: no
 * vanilla recipe takes those three (none takes glow berries at all, and the four with amethyst shards are shaped and
 * take no stick), no Kitchen recipe does, and the Kitchen's own guard lets it through. And a wand, once made, is never
 * an ingredient in anything: it carries the Kitchen's tag, which no foreign recipe may use.
 */
class WandRecipeTest {

    @Test
    void threeDifferentThingsAFourYearOldCanFind() {
        assertEquals(List.of(Material.STICK, Material.AMETHYST_SHARD, Material.GLOW_BERRIES), WandService.RECIPE);
        assertEquals(3, new HashSet<>(WandService.RECIPE).size());
        assertTrue(WandService.RECIPE.size() <= 4, "it fits the 2 x 2 grid in her inventory");
        assertEquals(WandItem.BASE, WandService.RECIPE.getFirst(), "a stick becomes the wand");
        assertEquals("homecraftmanagement:magic_wand", WandKeys.RECIPE.toString());
        assertEquals("hcm.wand.use", WandService.USE);
    }

    @Test
    void noKitchenRecipeTakesTheSameThings() {
        List<Slot> grid = new ArrayList<>();
        for (Material m : WandService.RECIPE) {
            grid.add(new Slot(m, null));
        }
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            assertFalse(KitchenRecipes.accepts(r, grid), "the Kitchen's " + r.result() + " is made of the same");
            for (KitchenRecipe.Part p : r.parts()) {
                assertFalse(p.plain().contains(Material.AMETHYST_SHARD), r.result() + " takes an amethyst shard");
            }
            assertFalse("magic_wand".equals(r.result()));
        }
        assertTrue(KitchenRecipes.foreignAllowed(grid), "plain things: the Kitchen's guard lets the wand be made");
        assertFalse(KitchenRecipes.farmKey(WandKeys.RECIPE.getKey()), "and it isn't taken for one of the farm's");
        assertEquals(null, KitchenRecipes.byKey(WandKeys.RECIPE.getKey()), "nor for one of the Kitchen's");
    }

    @Test
    void aWandIsNeverAnIngredient() {
        // a wand is a stick underneath, but a tagged one: torches, ladders and fences never take it
        Slot wand = new Slot(WandItem.BASE, WandItem.ID);
        assertFalse(KitchenRecipes.foreignAllowed(List.of(wand, new Slot(Material.COAL, null))), "no torch");
        assertFalse(KitchenRecipes.foreignAllowed(List.of(wand)));
        // not even a second wand out of a wand
        assertFalse(KitchenRecipes.foreignAllowed(List.of(wand, new Slot(Material.AMETHYST_SHARD, null),
                new Slot(Material.GLOW_BERRIES, null))));
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            for (KitchenRecipe.Part p : r.parts()) {
                assertFalse(p.takes(WandItem.BASE, WandItem.ID), "the Kitchen's " + r.result() + " takes a wand");
            }
        }
    }
}
