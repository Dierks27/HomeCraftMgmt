package com.dierks.homecraft.food;

import com.dierks.homecraft.util.Keys;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * The shared contract of the Kitchen (0.63): every new food, ingredient, crop produce and seed item carries its catalog
 * id under {@link Keys#FOOD}. Recipes and the pack's model switch recognise items by this id, never by exact item
 * equality (the item model is set or cleared with the player's pack status, so two copies of a tomato can differ).
 * Ids are lowercase snake case and double as pack model names ({@code hcm:<id>}). 0.64.0: the Cookbook you hold
 * ({@link CookbookItem}, id {@code cookbook}) carries the tag too, so the Kitchen's look-over and guards hold for it.
 */
public final class FoodTag {

    /** Crop produce, grown by {@code food.farm} and used by the Kitchen's recipes. */
    public static final List<String> PRODUCE = List.of("tomato", "lettuce", "corn", "rice", "strawberry", "chili_pepper");

    /** The seed id of a produce id ("tomato" gives "tomato_seeds"). */
    public static String seedsOf(String produce) {
        return produce + "_seeds";
    }

    private FoodTag() {
    }

    /** The item's food id, or null when it has none (or is null or air). */
    public static String id(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(Keys.FOOD, PersistentDataType.STRING);
    }

    /** True when the item carries exactly this food id. */
    public static boolean is(ItemStack item, String id) {
        return id != null && id.equals(id(item));
    }

    /** Tags the item with a food id (in place) and returns it. */
    public static ItemStack tag(ItemStack item, String id) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(Keys.FOOD, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
}
