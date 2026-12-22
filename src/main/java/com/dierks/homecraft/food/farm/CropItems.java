package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.food.Bases;
import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * 0.63.0: the farm's items, for the Kitchen and the farm alike: each crop's produce ({@code tomato}) and its seeds
 * ({@code tomato_seeds}), tagged with their food id ({@link FoodTag#tag}) on a vanilla base vanilla does nothing with
 * ({@link Crop#produceBase}, {@link Crop#seedsBase}; what the base would do by itself is taken off,
 * {@link Bases#inert}), with a short English name. The name is the item's own name ({@code item_name}), not a custom
 * one, so vanilla's recipe book counts a tomato as an ingredient the player has.
 *
 * <p>Recognise them only by their id ({@link FoodTag#id}, {@link #crop}, {@link #seedsCrop}), never by comparing whole
 * items: the Kitchen sets or clears each item's pack model ({@code hcm:<id>}) with its holder's pack, and paints the
 * pictures, so two tomatoes can differ. Nothing here sets an item model.
 *
 * <p>Raw produce that is sensible to eat raw (tomato, lettuce, corn, strawberry) is lightly edible, like vanilla's raw
 * vegetables; rice and chili peppers are not eaten raw.
 */
public final class CropItems {

    /** How long eating raw produce takes, as vanilla's. */
    static final float EAT_SECONDS = 1.6f;

    private CropItems() {
    }

    /** {@code amount} of the produce of crop {@code id} ({@code tomato}). */
    public static ItemStack produce(String id, int amount) {
        Crop crop = Crop.byProduce(id);
        if (crop == null) {
            throw new IllegalArgumentException("not a crop: " + id);
        }
        return produce(crop, amount);
    }

    /** {@code amount} seeds of crop {@code id} ({@code tomato}, or its seeds id {@code tomato_seeds}). */
    public static ItemStack seeds(String id, int amount) {
        Crop crop = Crop.of(id);
        if (crop == null) {
            throw new IllegalArgumentException("not a crop: " + id);
        }
        return seeds(crop, amount);
    }

    /** {@code amount} of {@code crop}'s produce. */
    public static ItemStack produce(Crop crop, int amount) {
        ItemStack item = new ItemStack(crop.produceBase(), Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(crop.colour() + crop.displayName())); // an item name: the recipe book counts it
        item.setItemMeta(meta);
        FoodTag.tag(item, crop.id());
        // the food last, after the meta (as the candy cane's): raw veg is a little food, rice and chilis none
        if (crop.edibleRaw()) {
            item.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(crop.nutrition())
                    .saturation(crop.saturation()).build());
            if (!item.hasData(DataComponentTypes.CONSUMABLE)) {
                item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(EAT_SECONDS)
                        .animation(ItemUseAnimation.EAT).build());
            }
        } else {
            item.unsetData(DataComponentTypes.FOOD);
            item.unsetData(DataComponentTypes.CONSUMABLE);
        }
        return plain(item);
    }

    /** {@code item} with nothing of its base's own left (a disc's song, a pattern's print), in full stacks. */
    private static ItemStack plain(ItemStack item) {
        Bases.inert(item);
        return Bases.stack(item, Bases.FULL);
    }

    /** {@code amount} of {@code crop}'s seeds. */
    public static ItemStack seeds(Crop crop, int amount) {
        ItemStack item = new ItemStack(crop.seedsBase(), Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of("&f" + crop.seedsName()));
        meta.lore(List.of(Text.of(crop.wantsWater() ? "&7Plant on farmland near water" : "&7Plant on farmland")));
        item.setItemMeta(meta);
        FoodTag.tag(item, crop.seedsId());
        return plain(item);
    }

    /** The crop whose produce {@code item} is, or null. */
    public static Crop crop(ItemStack item) {
        return Crop.byProduce(FoodTag.id(item));
    }

    /** The crop whose seeds {@code item} are, or null. */
    public static Crop seedsCrop(ItemStack item) {
        return Crop.bySeeds(FoodTag.id(item));
    }

    /**
     * Whether {@code item} is a farm item made of a dye: it must never dye anything. None is made of one now; corn, rice
     * and chilis grown before the bases changed were, and stay so until the Kitchen's look-over reaches them.
     */
    public static boolean dyeBased(ItemStack item) {
        return item != null && item.getType().name().endsWith("_DYE") && isFarmItem(item);
    }

    /** Whether {@code item} is any crop's produce or seeds (the farm's own items). */
    public static boolean isFarmItem(ItemStack item) {
        String id = FoodTag.id(item);
        return id != null && (Crop.byProduce(id) != null || Crop.bySeeds(id) != null);
    }
}
