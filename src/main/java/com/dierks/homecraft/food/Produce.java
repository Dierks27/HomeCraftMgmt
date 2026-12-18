package com.dierks.homecraft.food;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/**
 * The crops' produce as the Kitchen sees it: the one place its recipes, its tests and {@code /hcm food give} get a
 * tomato from.
 *
 * <p><b>The merge hook.</b> The crops ({@code food.farm.CropItems}) are built on their own branch. Until they are merged
 * this is a stand-in: a plain item of {@link #STAND_IN}'s base with the produce's {@link FoodTag} id and name. On merge,
 * point {@link #base} and {@link #item} at {@code CropItems} (its produce base material and its produce item); nothing
 * else in the Kitchen names a produce base. The recipes take produce by its {@link FoodTag} id only, never by the item's
 * exact look, so whatever else {@code CropItems} puts on a tomato makes no difference.
 *
 * <p>Two rules the merge must keep ({@code FoodCatalogTest} checks them against whatever this returns): each produce's
 * base is different from every Kitchen ingredient's and every other produce's, and none is an item a Kitchen recipe
 * also takes plain (an apple, sweet berries, wheat, a carrot ...); otherwise the recipe book's click-to-fill could pick
 * the wrong one. And the produce item's name should be an item name ({@code ItemMeta#itemName}), not a custom display
 * name, so vanilla's recipe book counts it as an ingredient the player has.
 */
final class Produce {

    /**
     * The stand-in bases, until {@code CropItems} is merged: the same bases the crops' branch gives its produce today (a
     * beetroot tomato, big dripleaf lettuce, yellow dye corn, white dye rice, nether wart strawberry, orange dye chili),
     * none of them a thing a Kitchen recipe takes plain.
     */
    static final Map<String, Material> STAND_IN = Map.of(
            "tomato", Material.BEETROOT,
            "lettuce", Material.BIG_DRIPLEAF,
            "corn", Material.YELLOW_DYE,
            "rice", Material.WHITE_DYE,
            "strawberry", Material.NETHER_WART,
            "chili_pepper", Material.ORANGE_DYE);

    /** The stand-ins' names. */
    static final Map<String, String> NAMES = Map.of(
            "tomato", "Tomato",
            "lettuce", "Lettuce",
            "corn", "Corn",
            "rice", "Rice",
            "strawberry", "Strawberry",
            "chili_pepper", "Chili Pepper");

    private Produce() {
    }

    /** Whether {@code id} is a produce id ({@link FoodTag#PRODUCE}). */
    static boolean is(String id) {
        return id != null && FoodTag.PRODUCE.contains(id);
    }

    /** The base material a produce item is made of (the merge points this at {@code CropItems}). */
    static Material base(String id) {
        return STAND_IN.get(id);
    }

    /** {@code amount} of the produce {@code id}, tagged, or {@code null} for an unknown id (needs a server). */
    static ItemStack item(String id, int amount) {
        Material base = base(id);
        if (base == null) {
            return null;
        }
        ItemStack item = new ItemStack(base, Math.max(1, amount));
        var meta = item.getItemMeta();
        meta.itemName(com.dierks.homecraft.util.Text.of("&a" + NAMES.get(id)));
        item.setItemMeta(meta);
        return FoodTag.tag(item, id);
    }
}
