package com.dierks.homecraft.dressup;

import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * The Wardrobe Mirror as something to carry: crafted, put up in a house ({@link HouseMirrors}), taken down and carried off.
 *
 * <p>It carries the Kitchen's tag ({@link FoodTag}, id {@value #ID}), as the Cookbook and the Magic Wand do, so what the
 * Kitchen does for its items holds for it: its picture is on it only for a holder whose pack loaded, wherever it lies; it
 * is never an ingredient, never fuel, never worked on an anvil, never sold to Crate; and JEI knows it with or without its
 * picture. Underneath is a block that can be put down but that no recipe takes and nobody can gather ({@link #BASE}): where
 * it is put down the mirror stands at once, and the client's own guess at the sound is a chime.
 */
public final class MirrorItem {

    /** Its {@link FoodTag} id. */
    public static final String ID = "house_mirror";
    /** Its key in the {@code recipes:} section. */
    public static final String RECIPE = "mirror";
    /** The vanilla block underneath: no recipe names it, and it can't be had in survival. */
    public static final Material BASE = Material.BUDDING_AMETHYST;
    /** Its picture for a holder with the pack, and for one without: a tall blue pane. */
    public static final String MODEL = DressArt.modelId(DressArt.MIRROR);
    static final Key PLAIN_MODEL = Key.key("minecraft", "light_blue_stained_glass_pane");
    /** Its name, '&amp;'-coded. */
    public static final String NAME = "&dWardrobe Mirror";
    static final List<String> LORE = List.of("&7Put it up in your house, then tap it", "&7Crouch and hit it to take it down");

    private MirrorItem() {
    }

    /** {@code amount} mirrors in the plain look ({@code food.KitchenItems#look} puts the picture on). */
    public static ItemStack item(int amount) {
        ItemStack item = new ItemStack(BASE, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(NAME));
        meta.lore(LORE.stream().map(Text::of).toList());
        item.setItemMeta(meta);
        FoodTag.tag(item, ID);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 16);
        item.setData(DataComponentTypes.RARITY, ItemRarity.COMMON);
        item.setData(DataComponentTypes.ITEM_MODEL, PLAIN_MODEL);
        return item;
    }

    /** Whether {@code item} is one, in either look. */
    public static boolean is(ItemStack item) {
        return item != null && item.getType() == BASE && FoodTag.is(item, ID);
    }
}
