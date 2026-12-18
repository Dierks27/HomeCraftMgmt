package com.dierks.homecraft.food;

import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.datacomponent.item.UseRemainder;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * The Kitchen's items (0.63): each dish built from its {@link Dish}, and the pack's model switched on and off.
 *
 * <p><b>The item.</b> The dish's base with its name as an item name (not a custom name, so vanilla's recipe book counts
 * it as an ingredient the player has), at most one short line of lore, and its {@link FoodTag} id. A food gets Paper's
 * {@code food} and {@code consumable} components: its hunger, saturation, eating time, the drinking animation and sound
 * for a drink, and what comes back (a bowl, a glass bottle). An ingredient that isn't eaten has both taken off, so a
 * pumpkin pie underneath is no pie. Effects are not on the item: {@link KitchenService} gives them when it is eaten,
 * under the config of the day.
 *
 * <p><b>The picture.</b> A player whose HCM pack loaded sees {@code hcm:<id>} ({@link FoodArt}); everyone else sees the
 * plain base, never a missing model. The model is put on and taken off by {@link #withModel}, by the holder's pack
 * status, for any item with a {@link FoodTag} id the pack draws, the crops' produce and seeds included.
 */
public final class KitchenItems {

    /** Bowl foods and drinks stack this high (vanilla's stews and potions don't stack at all). */
    static final int STACK = 16;

    private KitchenItems() {
    }

    /**
     * {@code amount} of the dish or produce {@code id}, with no model (the plain base: what a recipe's result is), or
     * {@code null} for an unknown id.
     */
    public static ItemStack make(String id, int amount) {
        Dish d = FoodCatalog.get(id);
        if (d == null) {
            return Produce.item(id, amount);
        }
        ItemStack item = new ItemStack(d.base(), Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(FoodCatalog.colour(d.group()) + d.name()));
        if (d.lore() != null) {
            meta.lore(List.of(Text.of(d.lore())));
        }
        meta.getPersistentDataContainer().set(Keys.FOOD, PersistentDataType.STRING, d.id());
        item.setItemMeta(meta);
        // the components go on last, after the meta (as the candy apple's do)
        if (!d.edible()) {
            item.unsetData(DataComponentTypes.FOOD);
            item.unsetData(DataComponentTypes.CONSUMABLE);
            item.unsetData(DataComponentTypes.USE_REMAINDER);
        } else {
            item.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(d.nutrition())
                    .saturation(d.saturation()).canAlwaysEat(alwaysEdible(d)).build());
            boolean drink = d.style() == Dish.Style.DRINK;
            item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(d.seconds())
                    .animation(drink ? ItemUseAnimation.DRINK : ItemUseAnimation.EAT)
                    .sound(Key.key(drink ? "minecraft:entity.generic.drink" : "minecraft:entity.generic.eat"))
                    .hasConsumeParticles(!drink).build());
            Material back = remainder(d.style());
            if (back != null) {
                item.setData(DataComponentTypes.USE_REMAINDER, UseRemainder.useRemainder(new ItemStack(back)));
            } else {
                item.unsetData(DataComponentTypes.USE_REMAINDER);
            }
            if (back != null && d.base().getMaxStackSize() < STACK) {
                item.setData(DataComponentTypes.MAX_STACK_SIZE, STACK);
            }
        }
        if (d.base() == Material.POTION) {
            // a drink's colour in its bottle, and no "No Effects" line
            PotionContents.Builder pc = PotionContents.potionContents();
            if (d.tint() >= 0) {
                pc.customColor(Color.fromRGB(d.tint()));
            }
            item.setData(DataComponentTypes.POTION_CONTENTS, pc.build());
            item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                    .addHiddenComponents(DataComponentTypes.POTION_CONTENTS).build());
        }
        return item;
    }

    /** What comes back after eating: a bowl, a glass bottle, or nothing. */
    static Material remainder(Dish.Style s) {
        return switch (s) {
            case BOWL -> Material.BOWL;
            case DRINK -> Material.GLASS_BOTTLE;
            default -> null;
        };
    }

    /** Drinks and treats can be had when full (as a honey bottle can); meals and breakfast wait for hunger. */
    static boolean alwaysEdible(Dish d) {
        return d.group() == Dish.Group.DRINK || d.group() == Dish.Group.TREAT;
    }

    /** The {@link FoodTag} id of an item, read from its data view (no meta copy), or {@code null}. */
    public static String idOf(ItemStack item) {
        if (item == null || Keys.FOOD == null || item.getType().isAir()) {
            return null;
        }
        try {
            return item.getPersistentDataContainer().get(Keys.FOOD, PersistentDataType.STRING);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** One grid slot as the recipe check sees it, or {@code null} for an empty one. */
    public static KitchenRecipes.Slot slot(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        return new KitchenRecipes.Slot(item.getType(), idOf(item));
    }

    /**
     * {@code item} drawn by HCM's pack ({@code on}: {@code hcm:<id>}) or as its plain base; an item without a food id the
     * pack draws, or one already so, is left as it is. Changes {@code item} in place and returns whether it changed.
     */
    public static boolean withModel(ItemStack item, boolean on) {
        String id = idOf(item);
        if (id == null || !FoodArt.draws(id)) {
            return false;
        }
        String model = FoodArt.modelId(id);
        Key have = item.getData(DataComponentTypes.ITEM_MODEL);
        boolean drawn = have != null && have.asString().equals(model);
        if (on && !drawn) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(model));
            return true;
        }
        if (!on && drawn) {
            item.resetData(DataComponentTypes.ITEM_MODEL);
            return true;
        }
        return false;
    }
}
