package com.dierks.homecraft.food;

import com.dierks.homecraft.food.farm.Crop;
import com.dierks.homecraft.food.farm.CropItems;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The crops' produce as the Kitchen sees it: the one place its recipes, its tests and {@code /hcm food give} get a
 * tomato from. Both come from the farm ({@link Crop}, {@link CropItems}): a beetroot tomato, big dripleaf lettuce, yellow
 * dye corn, white dye rice, nether wart strawberry and orange dye chili pepper, each named with its item name and tagged
 * with its {@link FoodTag} id. The recipes take produce by that id only, never by the item's exact look.
 *
 * <p>Two rules ({@code FoodCatalogTest} checks them against whatever this returns): each produce's base is different from
 * every Kitchen ingredient's and every other produce's, and none is an item a Kitchen recipe also takes plain (an apple,
 * sweet berries, wheat, a carrot ...); otherwise the recipe book's click-to-fill could pick the wrong one. And the produce
 * item's name is an item name ({@code ItemMeta#itemName}), not a custom display name, so vanilla's recipe book counts it
 * as an ingredient the player has.
 */
final class Produce {

    private Produce() {
    }

    /** Whether {@code id} is a produce id ({@link FoodTag#PRODUCE}). */
    static boolean is(String id) {
        return id != null && FoodTag.PRODUCE.contains(id);
    }

    /** The base material a produce item is made of ({@link Crop#produceBase}), or {@code null} for an unknown id. */
    static Material base(String id) {
        Crop crop = Crop.byProduce(id);
        return crop == null ? null : crop.produceBase();
    }

    /** {@code amount} of the produce {@code id} ({@link CropItems#produce}), or {@code null} for an unknown id. */
    static ItemStack item(String id, int amount) {
        return Crop.byProduce(id) == null ? null : CropItems.produce(id, amount);
    }
}
