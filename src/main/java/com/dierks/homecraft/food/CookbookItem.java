package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 0.64.0, the Cookbook you hold (the owner: "make the cookbook an item so you can open it and read it like a recipe
 * book"): a vanilla item ({@link #BASE}) named Cookbook, tagged with the Kitchen's own tag ({@link FoodTag}, id
 * {@value #ID}).
 * Right-clicking it, in the air or on a block, opens the picture Cookbook ({@code gui.food.CookbookMenu}), the same
 * one {@code /hcm cookbook} opens. It is never used up.
 *
 * <p><b>Tagged as a Kitchen item</b>, so everything the Kitchen already does for its items holds for it too: its
 * picture ({@code hcm:cookbook}, {@code pack.FoodArt}) is on it only for a holder whose pack loaded and its plain
 * base otherwise ({@link KitchenItems#settled}; a Cookbook made as a book becomes this one there); it is never an
 * ingredient in anyone else's recipe, never fuel, never renamed on an anvil and never sold to Crate
 * ({@link KitchenGuard}).
 *
 * <p><b>Its recipe</b> is one of the Kitchen's ({@link #RECIPE}: a book and wheat, shapeless, so it fits the
 * inventory's own grid), registered and unlocked with the rest by {@link KitchenService}; no vanilla recipe and no
 * Kitchen recipe takes a book and wheat alone.
 *
 * <p><b>In an HCM game</b> it doesn't open ({@link #opens}): a session takes only its own screens, and outside items
 * do nothing there. A tap on a chiseled bookshelf opens the Cookbook (one made as a book would otherwise be shelved).
 */
public final class CookbookItem {

    /** Its {@link FoodTag} id, and its pack model's name ({@code hcm:cookbook}). */
    public static final String ID = "cookbook";
    /**
     * The vanilla item underneath: what a player without HCM's pack sees, a sheet of paper (a banner pattern that
     * prints nothing, {@link Bases#inert}). It was a book, and JEI then showed the Cookbook under the bookshelf, the
     * enchanting table and the book and quill, as it shows every variant of a book; no vanilla recipe takes this one.
     */
    public static final Material BASE = Material.GUSTER_BANNER_PATTERN;
    /** Its name, '&amp;'-coded. */
    public static final String NAME = "&6Cookbook";
    /** Its one line. */
    public static final String LORE = "&7Right-click to read";

    /** A book and wheat, anywhere in a grid: one Cookbook. */
    public static final KitchenRecipe RECIPE = new KitchenRecipe(ID, 1, Kind.CRAFT, Set.of(),
            List.of(Part.plain(Material.BOOK), Part.plain(Material.WHEAT)));

    private CookbookItem() {
    }

    /** {@code amount} Cookbooks, plain (no model: {@link KitchenItems#look} puts it on). */
    public static ItemStack item(int amount) {
        ItemStack item = new ItemStack(BASE, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(NAME));
        meta.lore(List.of(Text.of(LORE)));
        item.setItemMeta(meta);
        FoodTag.tag(item, ID);
        Bases.inert(item);
        return Bases.stack(item, 1);
    }

    /** Whether {@code item} is a Cookbook (by its tag; a plain book isn't). */
    public static boolean is(ItemStack item) {
        return ID.equals(KitchenItems.idOf(item));
    }

    /**
     * Whether a right-click with the Cookbook opens it (pure): never in an HCM game, never on one of HCM's own blocks
     * (the PC, a printer: theirs to answer), and not on a block that answers a tap itself (a crafting table, a furnace, a
     * chest, a door: you read a recipe and then open the table with the book still in your hand) unless sneaking, as
     * vanilla uses the held item rather than the block then. Anything else, and the air, opens it.
     *
     * @param cookbook whether the item used is a Cookbook
     * @param inGame   whether the player is in an HCM game session
     * @param clicked  the block tapped, or {@code null} for the air
     * @param sneaking whether the player is sneaking
     * @param hcmBlock whether the block tapped is one of HCM's own
     */
    public static boolean opens(boolean cookbook, boolean inGame, Material clicked, boolean sneaking,
                                boolean hcmBlock) {
        if (!cookbook || inGame) {
            return false;
        }
        if (clicked == null) {
            return true;
        }
        if (hcmBlock) {
            return false;
        }
        return sneaking || !answersTaps(clicked);
    }

    /** The blocks whose own screen or switch a tap is for (never a chiseled bookshelf: the Cookbook isn't shelved). */
    private static final Set<Material> TAPPED = Set.of(Material.CRAFTING_TABLE, Material.FURNACE, Material.SMOKER,
            Material.BLAST_FURNACE, Material.CRAFTER, Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST,
            Material.BARREL, Material.HOPPER, Material.DROPPER, Material.DISPENSER, Material.BREWING_STAND,
            Material.ENCHANTING_TABLE, Material.ANVIL, Material.CHIPPED_ANVIL, Material.DAMAGED_ANVIL,
            Material.GRINDSTONE, Material.STONECUTTER, Material.LOOM, Material.CARTOGRAPHY_TABLE,
            Material.SMITHING_TABLE, Material.BEACON, Material.LECTERN, Material.LEVER, Material.BELL,
            Material.NOTE_BLOCK, Material.JUKEBOX, Material.REPEATER, Material.COMPARATOR, Material.DAYLIGHT_DETECTOR);

    /** Whether a tap on {@code block} is the block's own business: a screen, a door, a switch, a bed. */
    static boolean answersTaps(Material block) {
        if (block == null) {
            return false;
        }
        if (TAPPED.contains(block)) {
            return true;
        }
        String n = block.name().toUpperCase(Locale.ROOT);
        return n.endsWith("_DOOR") || n.endsWith("_TRAPDOOR") || n.endsWith("_FENCE_GATE") || n.endsWith("_BUTTON")
                || n.endsWith("SHULKER_BOX") || n.endsWith("_BED") || n.endsWith("_SIGN");
    }
}
