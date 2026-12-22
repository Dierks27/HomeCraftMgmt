package com.dierks.homecraft.wand;

import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Set;

/**
 * The Magic Wand item: named Magic Wand, tagged {@link WandKeys#WAND}. A right-click casts the chosen spell
 * ({@link WandListener}); it is never used up.
 *
 * <p><b>What it is underneath</b> ({@link #BASE}): an item the game itself does nothing with. It was a stick at first,
 * and a stick is in 109 recipes, burns in a furnace and is bought by a fletcher: the recipe book counts a wand as a
 * stick and pulls it into the grid for a torch, a hopper feeds it to a furnace, and a recipe viewer (JEI) lists
 * "Magic Wand" under every recipe that takes a stick. So it is built on a music disc (otherside) with the one thing a
 * disc does by itself, playing in a jukebox, taken off: no recipe, fuel, compost, brewing or trade names that item.
 * A wand an earlier build made on a stick is still a wand ({@link #OLD_BASES}), and becomes this one the first time
 * it is looked over ({@link #settled}: in her things when she joins, when it is picked up, in a chest that is opened,
 * on the ground as its chunk loads).
 *
 * <p><b>Two looks, one wand.</b> For a holder whose HCM pack loaded it carries the wand's picture
 * ({@code hcm:magic_wand_<spell>}, {@link WandArt}: the star in the chosen spell's colour, the spell's little picture
 * beside it); for everyone else it is drawn as a plain stick with a shimmer ({@link #PLAIN_MODEL}), never a disc and
 * never a missing model. {@link #settled} puts a wand in the look its holder should see; nothing else about two wands
 * ever differs, and which spell it casts is the holder's, not the item's (hand yours to someone and it casts theirs).
 *
 * <p><b>Never lost to anything.</b> It also carries the Kitchen's tag ({@link FoodTag}, id {@value #ID}), as the
 * Cookbook does, so every guard the Kitchen already has holds for it: it is never an ingredient in anyone's recipe,
 * never fuel, never worked on an anvil, a grindstone or a smithing table, never enchanted, and never sold to Crate
 * ({@code food.KitchenGuard}, the market's own check). What a right-click could do with it (a shelf, a decorated pot,
 * an item frame) and what could happen to it on the ground is {@link WandListener}'s.
 *
 * <p><b>The sweep.</b> It has its own cooldown group ({@link #GROUP}), so the wait after a spell shows as the item's
 * cooldown sweep on wands only, never on anything beside it.
 */
public final class WandItem {

    /** Its Kitchen tag id, and its picture's name ({@code hcm:magic_wand}). */
    public static final String ID = WandArt.WAND;
    /**
     * The vanilla item underneath: one no vanilla recipe, fuel, compost, brewing or trade names, and none of the
     * Kitchen's items is built on.
     */
    public static final Material BASE = Material.MUSIC_DISC_OTHERSIDE;
    /** What earlier builds made a wand on: still a wand by its tag, and rebuilt on {@link #BASE} when looked over. */
    public static final Set<Material> OLD_BASES = Set.of(Material.STICK);
    /** How a wand is drawn for a player without HCM's pack: the vanilla stick, shimmering. */
    public static final Key PLAIN_MODEL = Key.key("minecraft", "stick");
    /** Its name, '&amp;'-coded. */
    public static final String NAME = "&dMagic Wand";
    /** Its two lines, for the grown-up who reads them. */
    public static final List<String> LORE = List.of("&7Right-click: cast your spell", "&7Swap hands (F): choose a spell");
    /** Its cooldown group: the sweep after a cast is on wands only. */
    public static final Key GROUP = Key.key("hcm", "magic_wand");

    private WandItem() {
    }

    /** One wand, plain: drawn as a shimmering stick (no picture: {@link #look} puts it on). */
    public static ItemStack make() {
        ItemStack item = new ItemStack(BASE, 1);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of(NAME));
        meta.lore(LORE.stream().map(Text::of).toList());
        meta.getPersistentDataContainer().set(WandKeys.WAND, PersistentDataType.BYTE, (byte) 1);
        if (Keys.FOOD != null) {
            meta.getPersistentDataContainer().set(Keys.FOOD, PersistentDataType.STRING, ID);
        }
        item.setItemMeta(meta);
        // After the meta, never before: setting an item's meta can put its base's own components back.
        item.unsetData(DataComponentTypes.JUKEBOX_PLAYABLE); // no jukebox takes it, and no song is named on it
        item.setData(DataComponentTypes.RARITY, ItemRarity.COMMON); // nothing of the disc shows
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(0.05f).cooldownGroup(GROUP).build());
        item.setData(DataComponentTypes.ITEM_MODEL, PLAIN_MODEL);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true); // a plain stick that shimmers
        return item;
    }

    /**
     * The pack's model for a wand whose holder has {@code spell} chosen (null: none) when the look is {@code drawn}, or
     * null for the plain look. Pure.
     */
    public static String modelFor(Spell spell, boolean drawn) {
        if (!drawn) {
            return null;
        }
        return WandArt.modelId(spell == null ? WandArt.WAND : spell.wandPicture());
    }

    /**
     * The one exact wand for a holder with {@code spell} chosen in a look: {@link #make} and, when {@code drawn}, the
     * pack's model in place of the shimmer.
     */
    public static ItemStack look(Spell spell, boolean drawn) {
        ItemStack item = make();
        String model = modelFor(spell, drawn);
        if (model != null) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(model));
            item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
        }
        return item;
    }

    /** Whether a wand could be built on {@code type}: today's base, or one an earlier build used. Pure. */
    public static boolean base(Material type) {
        return type == BASE || (type != null && OLD_BASES.contains(type));
    }

    /**
     * Whether {@code item} is a Magic Wand: by its tag, on today's base or an older one (a plain stick or a plain
     * disc isn't).
     */
    public static boolean is(ItemStack item) {
        if (item == null || !base(item.getType())) {
            return false;
        }
        try {
            return item.getPersistentDataContainer().has(WandKeys.WAND, PersistentDataType.BYTE);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * What {@code item} (a wand) should be for a holder with {@code spell} chosen whose pack look is {@code drawn}, or
     * {@code null} when it is exactly that already (or is no wand). A wand on an older base comes back on today's.
     */
    public static ItemStack settled(ItemStack item, Spell spell, boolean drawn) {
        if (!is(item)) {
            return null;
        }
        ItemStack want = look(spell, drawn);
        if (item.isSimilar(want)) {
            return null;
        }
        want.setAmount(Math.max(1, item.getAmount()));
        return want;
    }
}
