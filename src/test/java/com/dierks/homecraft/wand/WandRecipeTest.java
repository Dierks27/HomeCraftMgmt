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
        assertEquals(Material.STICK, WandService.RECIPE.getFirst(), "a stick still makes the wand");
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
        // a wand carries the Kitchen's tag: no recipe of anyone's ever takes it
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

    @Test
    void theWandIsBuiltOnAnItemTheGameDoesNothingWith() {
        // a stick is in 109 recipes, is furnace fuel and is bought by a fletcher: the recipe book counted a wand as a
        // stick, a hopper fed it to a furnace, and a recipe viewer listed "Magic Wand" under every stick recipe
        assertEquals(Material.MUSIC_DISC_OTHERSIDE, WandItem.BASE);
        assertFalse(WandService.RECIPE.contains(WandItem.BASE), "making a wand never takes a wand's own base");
        assertEquals("minecraft:stick", WandItem.PLAIN_MODEL.asString(), "without the pack it is drawn as a stick");
        // no Kitchen recipe names the base as a plain ingredient either
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            for (KitchenRecipe.Part p : r.parts()) {
                assertFalse(p.plain().contains(WandItem.BASE), r.result() + " takes the wand's base");
            }
        }
    }

    @Test
    void aWandMadeOnAStickIsStillAWandAndIsRebuilt() {
        assertTrue(WandItem.base(WandItem.BASE));
        assertTrue(WandItem.base(Material.STICK), "a wand an earlier build made: recognised, then converted");
        assertEquals(java.util.Set.of(Material.STICK), WandItem.OLD_BASES);
        assertFalse(WandItem.OLD_BASES.contains(WandItem.BASE));
        assertFalse(WandItem.base(Material.BLAZE_ROD));
        assertFalse(WandItem.base(Material.MUSIC_DISC_13));
        assertFalse(WandItem.base(null));
        // a converted old wand is still protected by the Kitchen's tag, on either base
        for (Material base : List.of(WandItem.BASE, Material.STICK)) {
            assertFalse(KitchenRecipes.foreignAllowed(List.of(new Slot(base, WandItem.ID),
                    new Slot(Material.COAL, null))), base + ": no torch out of a wand");
        }
    }
}
