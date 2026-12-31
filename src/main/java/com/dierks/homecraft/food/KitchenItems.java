package com.dierks.homecraft.food;

import com.dierks.homecraft.dressup.MirrorItem;
import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.unicorn.RainbowDye;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.UseRemainder;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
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
 * for a drink, and what comes back (a bowl, a glass bottle); they replace the base's own, so the poisonous potato
 * under a pizza poisons nobody. An ingredient that isn't eaten has both taken off, so a stew underneath is no stew.
 * Whatever else the base would do by itself comes off too ({@link Bases#inert}). Effects are not on the item:
 * {@link KitchenService} gives them when it is eaten, under the config of the day.
 *
 * <p><b>An item made on an older base</b> (a jam that was a honey bottle) is still that food: everything recognises it
 * by its id. {@link #settled} makes it the item of the day, material and all.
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
     * {@code amount} of the dish, produce or (0.64.0) seed packet {@code id}, or the Cookbook, with no model (the plain
     * base), or {@code null} for an unknown id. This is the one item every copy of {@code id} is: {@link #look} only
     * adds the pack's model to it.
     */
    public static ItemStack make(String id, int amount) {
        Dish d = FoodCatalog.get(id);
        if (d == null) {
            if (CookbookItem.ID.equals(id)) {
                return CookbookItem.item(amount); // 0.64.0
            }
            if (MirrorItem.ID.equals(id)) {
                return MirrorItem.item(amount); // no food, but looked after like one: see MirrorItem
            }
            if (RainbowDye.ID.equals(id)) {
                return RainbowDye.item(amount); // the same
            }
            com.dierks.homecraft.food.farm.Crop seeds = com.dierks.homecraft.food.farm.Crop.bySeeds(id);
            if (seeds != null) {
                return com.dierks.homecraft.food.farm.CropItems.seeds(seeds, amount); // 0.64.0: for the Cookbook
            }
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
        }
        // What the vanilla item underneath would do by itself comes off (a disc's song, a bottle's omen), and the
        // stack size is the Kitchen's whatever the base's: a bowl, a bottle or a jar by sixteen, the rest by
        // sixty-four.
        Bases.inert(item);
        Bases.stack(item, stack(d));
        return item;
    }

    /**
     * What comes in a jar and stacks by {@link #STACK} like a bowl or a bottle. Jam was a honey bottle, which stacks by
     * sixteen; it keeps that on its new base, so no stack of jam is ever larger than the honey bottle an older version
     * of the plugin would make of it again.
     */
    static final java.util.Set<String> JARS = java.util.Set.of("jam");

    /**
     * How high {@code d} stacks: a bowl food, a drink and a jar ({@link #JARS}) by {@link #STACK}, everything else by a
     * full stack. Each is what the item stacked to on the base it had before, never more.
     */
    static int stack(Dish d) {
        return remainder(d.style()) != null || JARS.contains(d.id()) ? STACK : Bases.FULL;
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

    /**
     * The name of the Kitchen or farm item with food id {@code id}, in plain text (pure): "Pizza", "Strawberry Jam",
     * "Tomato", "Tomato Seeds", "Cookbook". An id nobody makes any more reads as its own words ("old_pie" as "Old
     * pie"); {@code null} for no id. For wherever an item is named in words (a Pallet's letter, the line over a Copper
     * Golem's head): the material underneath is only a stand-in, and its name ("Music disc mall") means nothing.
     */
    public static String plainName(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        Dish d = FoodCatalog.get(id);
        if (d != null) {
            return Text.plain(d.name());
        }
        com.dierks.homecraft.food.farm.Crop crop = com.dierks.homecraft.food.farm.Crop.byProduce(id);
        if (crop != null) {
            return crop.displayName();
        }
        crop = com.dierks.homecraft.food.farm.Crop.bySeeds(id);
        if (crop != null) {
            return crop.seedsName();
        }
        if (CookbookItem.ID.equals(id)) {
            return Text.plain(CookbookItem.NAME);
        }
        if (MirrorItem.ID.equals(id)) {
            return Text.plain(MirrorItem.NAME);
        }
        if (RainbowDye.ID.equals(id)) {
            return Text.plain(RainbowDye.NAME);
        }
        String words = id.replace('_', ' ').trim();
        return words.isEmpty() ? null : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /** {@link #plainName(String)} of the food {@code item} is, or {@code null} when it carries no food id. */
    public static String plainNameOf(ItemStack item) {
        return plainName(idOf(item));
    }

    /** One grid slot as the recipe check sees it, or {@code null} for an empty one. */
    public static KitchenRecipes.Slot slot(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        return new KitchenRecipes.Slot(item.getType(), idOf(item));
    }

    // ---- 0.64.0: one exact item per id and look -------------------------------------------------------------------

    /**
     * The pack's model for {@code id} when the look is {@code on} ({@code hcm:<id>}), or {@code null}: the one thing a
     * drawn item has that a plain one hasn't. Pure.
     */
    public static String modelFor(String id, boolean on) {
        return on ? packModel(id) : null;
    }

    /** What the pack draws {@code id} as, or {@code null} for an id it has no picture for. */
    private static String packModel(String id) {
        return MirrorItem.ID.equals(id) ? MirrorItem.MODEL : RainbowDye.ID.equals(id) ? RainbowDye.MODEL
                : FoodArt.draws(id) ? FoodArt.modelId(id) : null;
    }

    /**
     * 0.64.0, the one exact item for {@code id} in a look: {@link #make} and, when {@code on}, the pack's model, nothing
     * else. A recipe's result in the recipe book, the ingredient pictures it takes, a crafted result, {@code /hcm food
     * give} and the two-second look-over all come from here, so a pizza in a player's hand has exactly the components of
     * the pizza a recipe makes. JEI (through CraftBridge) tells Kitchen items apart by their whole component patch, so
     * its "show recipe" on a held food only finds the food when the two are the same.
     */
    public static ItemStack look(String id, int amount, boolean on) {
        ItemStack item = make(id, amount);
        String model = modelFor(id, on);
        if (item != null && model != null) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(model));
        }
        return item;
    }

    private static final java.util.Map<String, ItemStack> PLAIN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, ItemStack> DRAWN = new java.util.concurrent.ConcurrentHashMap<>();

    /** One of {@code id} in a look, made once and kept to compare with (never handed out: {@link #look} is). */
    private static ItemStack kept(String id, boolean on) {
        java.util.Map<String, ItemStack> map = on ? DRAWN : PLAIN;
        ItemStack have = map.get(id);
        if (have == null) {
            have = look(id, 1, on);
            if (have != null) {
                map.put(id, have);
            }
        }
        return have;
    }

    /**
     * What {@code item} should be for a holder whose pack look is {@code on}, or {@code null} when it is exactly that
     * already (or carries no food id): {@link #look} of its id, as many as there are. An item of an id nobody makes any
     * more only has its model put on or taken off. So an item made by an older version (on another base: the result
     * is the item of the day, its material too), or one that picked up a stray difference, becomes the one a recipe
     * takes and JEI knows. Nothing is lost or made: as many come back as went in.
     *
     * <p>Never a stack larger than the item allows ({@link #fits}): a stack of more than the item of the day stacks to
     * is left exactly as it is (still that food, by its id) until it has been split into stacks that fit.
     */
    public static ItemStack settled(ItemStack item, boolean on) {
        String id = idOf(item);
        if (id == null) {
            return null;
        }
        ItemStack want = kept(id, on && packModel(id) != null);
        if (want == null) {
            ItemStack copy = item.clone();
            return withModel(copy, on) ? copy : null;
        }
        if (item.isSimilar(want)) {
            return null;
        }
        if (!fits(item.getAmount(), want.getMaxStackSize())) {
            return null; // too many for one stack of the item of the day: left as it is
        }
        ItemStack out = want.clone();
        out.setAmount(item.getAmount());
        return out;
    }

    /** Whether {@code amount} of an item is one stack of it: no more than it stacks to ({@code max}). Pure. */
    static boolean fits(int amount, int max) {
        return amount <= Math.max(1, max);
    }

    /** Whether {@code item} wears its food's pack model now ({@code hcm:<id>}). */
    public static boolean drawn(ItemStack item) {
        String id = idOf(item);
        String model = id == null ? null : packModel(id);
        if (model == null) {
            return false;
        }
        Key have = item.getData(DataComponentTypes.ITEM_MODEL);
        return have != null && have.asString().equals(model);
    }

    /**
     * {@link #settled} in the look {@code item} has now: for an item nobody is looking at (one in a furnace's input,
     * one a chest spilled), which keeps its look and only becomes the item of the day.
     */
    public static ItemStack settledAsItIs(ItemStack item) {
        return settled(item, drawn(item));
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
