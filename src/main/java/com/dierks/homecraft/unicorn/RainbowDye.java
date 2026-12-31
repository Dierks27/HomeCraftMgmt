package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.food.Bases;
import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.WingArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * The Rainbow Dye: a pinch of each colour of the rainbow, mixed. Clicked on her unicorn it gives it rainbow wings, and one
 * is used up. It does nothing else.
 *
 * <p>It carries the Kitchen's tag ({@link FoodTag}, id {@value #ID}), as the Cookbook, the Magic Wand and the Wardrobe
 * Mirror do, so what the Kitchen does for its items holds for it: its picture is on it only for a holder whose pack loaded,
 * wherever it lies; it is never an ingredient, never fuel, never worked on an anvil, never sold to Crate; and JEI knows it
 * in either look. Underneath is no dye, which any sheep, sign, collar, banner or firework would take, but an item the game
 * does nothing with ({@link #BASE}, held to it by {@code RainbowDyeTest}).
 */
public final class RainbowDye {

    /** Its {@link FoodTag} id, and its picture's name. */
    public static final String ID = WingArt.DYE;
    /** The vanilla item underneath: a music disc (its music taken off it), which no recipe names. */
    public static final Material BASE = Material.MUSIC_DISC_PIGSTEP;
    /** Its picture for a holder with the pack, and for one without: a dye that shimmers. */
    public static final String MODEL = DressArt.modelId(WingArt.DYE);
    static final Key PLAIN_MODEL = Key.key("minecraft", "magenta_dye");
    /** Its name, '&amp;'-coded: a colour for each letter would be hard to read, so the word that matters has them. */
    public static final String NAME = "&cR&6a&ei&an&bb&9o&dw &dDye";
    static final List<String> LORE = List.of("&7Click your unicorn with it:", "&7rainbow wings!");

    /** What it is mixed from: one of each, anywhere in a crafting table. */
    public static final List<Material> RECIPE = List.of(Material.RED_DYE, Material.ORANGE_DYE, Material.YELLOW_DYE,
            Material.LIME_DYE, Material.LIGHT_BLUE_DYE, Material.PURPLE_DYE);

    private RainbowDye() {
    }

    /** {@code amount} of it in the plain look ({@code food.KitchenItems#look} puts the picture on). */
    public static ItemStack item(int amount) {
        ItemStack item = new ItemStack(BASE, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(NAME));
        meta.lore(LORE.stream().map(Text::of).toList());
        item.setItemMeta(meta);
        FoodTag.tag(item, ID);
        Bases.inert(item);
        Bases.stack(item, Bases.FULL);
        item.setData(DataComponentTypes.RARITY, ItemRarity.COMMON);
        item.setData(DataComponentTypes.ITEM_MODEL, PLAIN_MODEL);
        return item;
    }

    /** Whether {@code item} is one, in either look. */
    public static boolean is(ItemStack item) {
        return item != null && item.getType() == BASE && FoodTag.is(item, ID);
    }
}
