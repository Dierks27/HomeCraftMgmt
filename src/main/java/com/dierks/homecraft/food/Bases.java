package com.dierks.homecraft.food;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.ItemStack;

/**
 * The vanilla item under a Kitchen or farm item, made to do nothing by itself.
 *
 * <p>The owner, of JEI: "since we use a honey jar for the jam, all the recipes that show the honey jar also show you can
 * use the jam." JEI matches every variant of an item against a vanilla recipe that names that item, so the only cure is
 * a base no vanilla recipe names ({@link FoodCatalog}, {@code food.farm.Crop}, {@link CookbookItem#BASE}; held to it by
 * {@code VanillaUsesTest}). The items vanilla does nothing with are few, and most of them still carry one thing of
 * their own in a component: a music disc plays in a jukebox, a banner pattern prints in a loom, an ominous bottle gives
 * a Bad Omen, a suspicious stew its effect. {@link #inert} takes those off, so what is left is a picture and a stack
 * size, and {@link #stack} gives it the stack size the Kitchen means it to have.
 *
 * <p>Both are called last, after the item's meta is set (as its food components are): setting an item's meta can put
 * a base's own components back.
 */
public final class Bases {

    /** An ingredient (but the jam: a jar), a crop's produce, a seed packet and a food eaten out of hand stack so. */
    public static final int FULL = 64;

    private Bases() {
    }

    /**
     * Takes off {@code item} (in place) what the vanilla item underneath would do by itself: play in a jukebox, print a
     * banner, give a Bad Omen or a stew's effect. Taking off a component the item never had changes nothing, so this is
     * safe on any base.
     */
    public static ItemStack inert(ItemStack item) {
        item.unsetData(DataComponentTypes.JUKEBOX_PLAYABLE);
        item.unsetData(DataComponentTypes.PROVIDES_BANNER_PATTERNS);
        item.unsetData(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
        item.unsetData(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
        return item;
    }

    /**
     * {@code item} (in place) stacks to {@code want}: said on the item only where its base stacks differently (a disc
     * and a stew by ones), so an item on a base that already stacks so carries nothing extra.
     */
    public static ItemStack stack(ItemStack item, int want) {
        if (item.getType().getMaxStackSize() != want) {
            item.setData(DataComponentTypes.MAX_STACK_SIZE, want);
        }
        return item;
    }
}
