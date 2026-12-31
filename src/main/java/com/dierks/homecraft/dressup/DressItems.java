package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.DressRules.Facts;
import com.dierks.homecraft.dressup.DressRules.Look;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The Wardrobe's items: the placeholder that stands in an empty armour slot, and real armour drawn as a piece.
 *
 * <p><b>A placeholder</b> is a sheet of paper that only looks like something worn: it has no armour value, nothing to
 * wear out or enchant, none of the things a real golden helmet or leather boots do (piglins, powder snow, the cold),
 * its piece's name, and two tags: the look it is ({@link #PIECE}) and whose it is ({@link #OWNER}). For a wearer who is
 * drawn HCM's pack it carries the piece's picture ({@code item_model = hcm:<id>}, which on a head is the crown's own
 * model) and an {@code equippable} naming the piece's equipment asset, which is what draws a dress, shoes or wings on
 * the body. For anyone else it carries vanilla's own picture of the stand-in ({@code item_model =
 * minecraft:golden_helmet}) and vanilla's equipment asset ({@code minecraft:gold}, or {@code minecraft:leather} dyed
 * the dress's colour), so it is drawn as a golden helmet or dyed leather by a client with no pack at all.
 *
 * <p><b>Restyled armour</b> is the player's own item with two things changed and nothing else: its {@code equippable}'s
 * asset (so it is drawn as the piece; on the head the asset is taken away and the item model set, so the crown's model
 * is drawn) and the tag {@link #SKIN}. {@link #unskinned} puts both back to the item type's own.
 */
public final class DressItems {

    /** On a placeholder: the look it is ({@link Look#key}). */
    public static final NamespacedKey PIECE = key("dressup");
    /** On a placeholder: its wearer's UUID. */
    public static final NamespacedKey OWNER = key("dressup_owner");
    /** On real armour drawn as a piece: the look's key. */
    public static final NamespacedKey SKIN = key("dressup_skin");
    /** On an entity of the Wardrobe's (the Clubhouse mirror's parts): what it is. Never saved; swept when seen again. */
    public static final NamespacedKey ENTITY = key("dressup_entity");

    private DressItems() {
    }

    /** A key in the plugin's own namespace (the same one {@link Keys} makes, without needing the plugin). */
    static NamespacedKey key(String name) {
        return new NamespacedKey("homecraftmanagement", name);
    }

    private static Key model(String name) {
        return Key.key(DressArt.modelId(name));
    }

    // ---- the placeholder -----------------------------------------------------------------------------------------

    /**
     * What every placeholder is made of: paper. Not a piece of armour, on purpose: a real golden helmet calms piglins
     * and real leather boots walk on powder snow, and dress-up is for looks. It looks like armour only through its
     * components (its item model, and the equipment asset its {@code equippable} names).
     *
     * <p>One thing the material can't help: the game takes a quarter off the damage of a falling anvil, block or
     * dripstone for anything at all in the head slot (a carved pumpkin, a mob's head). For a placeholder that quarter
     * is put back ({@code DressService.onFallingBlock}), so a paper crown protects from nothing.
     */
    static final Material BASE = Material.PAPER;

    /** The vanilla item a look's stand-in looks like to someone without the pack. */
    static Material standIn(Look look) {
        return switch (look.slot()) {
            case HEAD -> look.icon().plain();
            case CHEST -> Material.LEATHER_CHESTPLATE;
            case LEGS -> Material.LEATHER_LEGGINGS;
            default -> Material.LEATHER_BOOTS;
        };
    }

    /** The vanilla equipment asset a stand-in is drawn from when worn: {@code minecraft:gold}, {@code leather} ... */
    static Key standInAsset(Material standIn) {
        String n = standIn.name();
        String asset = n.startsWith("GOLDEN_") ? "gold" : n.startsWith("CHAINMAIL_") ? "chainmail"
                : n.startsWith("IRON_") ? "iron" : n.startsWith("DIAMOND_") ? "diamond" : "leather";
        return Key.key("minecraft", asset);
    }

    /**
     * A new placeholder for {@code look}, bound to {@code owner}: in the pack's look for a wearer who is drawn it, else
     * looking like the vanilla stand-in (a golden helmet, dyed leather); {@code null} when there is nothing to show
     * (wings alone without the pack). Either way it is paper with no attribute at all.
     */
    public static ItemStack placeholder(Look look, boolean draws, UUID owner) {
        if (look == null || (!draws && !look.standIn())) {
            return null;
        }
        Piece piece = look.icon();
        Material standIn = standIn(look);
        ItemStack item = new ItemStack(BASE);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of("&d" + piece.name()));
        meta.lore(List.of(Text.of("&7Click: back to the Wardrobe")));
        meta.getPersistentDataContainer().set(PIECE, PersistentDataType.STRING, look.key());
        meta.getPersistentDataContainer().set(OWNER, PersistentDataType.STRING, owner == null ? "" : owner.toString());
        item.setItemMeta(meta);
        // the components go on last, after the meta (as the Kitchen's do)
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        if (standIn.name().startsWith("LEATHER_")) {
            // a suit's trousers have a colour of their own
            int dye = look.slot() == EquipmentSlot.LEGS && DressCatalog.suit(piece) ? piece.accent() : piece.colour();
            item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(Color.fromRGB(dye)));
        }
        item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes().build());
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                DataComponentTypes.DYED_COLOR, DataComponentTypes.ATTRIBUTE_MODIFIERS).build());
        Equippable.Builder worn = Equippable.equippable(look.slot()).damageOnHurt(false).swappable(false)
                .dispensable(false);
        if (draws) {
            item.setData(DataComponentTypes.ITEM_MODEL, model(piece.id()));
            if (look.asset() != null) {
                worn.assetId(model(look.asset()));
            }
        } else {
            item.setData(DataComponentTypes.ITEM_MODEL, standIn.getKey()); // vanilla's own picture of the stand-in
            worn.assetId(standInAsset(standIn));
        }
        item.setData(DataComponentTypes.EQUIPPABLE, worn.build());
        return item;
    }

    // ---- real armour, drawn as a piece ---------------------------------------------------------------------------

    /**
     * {@code real} drawn as {@code look}: a copy with its {@code equippable} naming the look's asset under {@code key}
     * (on the head: no asset, and the piece's item model) and the {@link #SKIN} tag. Everything else is as it was.
     */
    public static ItemStack skinned(ItemStack real, Look look, String key) {
        ItemStack item = real.clone();
        Equippable own = item.getData(DataComponentTypes.EQUIPPABLE);
        EquipmentSlot slot = own == null ? look.slot() : own.slot();
        Equippable.Builder worn = Equippable.equippable(slot);
        if (own != null) {
            worn.equipSound(own.equipSound()).dispensable(own.dispensable()).swappable(own.swappable())
                    .damageOnHurt(own.damageOnHurt()).equipOnInteract(own.equipOnInteract())
                    .canBeSheared(own.canBeSheared()).shearSound(own.shearSound());
            if (own.cameraOverlay() != null) {
                worn.cameraOverlay(own.cameraOverlay());
            }
            if (own.allowedEntities() != null) {
                worn.allowedEntities(own.allowedEntities());
            }
        }
        if (look.slot() == EquipmentSlot.HEAD) {
            item.setData(DataComponentTypes.ITEM_MODEL, model(look.icon().id()));
        } else {
            worn.assetId(model(key));
        }
        item.setData(DataComponentTypes.EQUIPPABLE, worn.build());
        item.editPersistentDataContainer(pdc -> pdc.set(SKIN, PersistentDataType.STRING, key));
        return item;
    }

    /** {@code item} with its own look back: a copy with the item type's own {@code equippable} and model, the tag off. */
    public static ItemStack unskinned(ItemStack item) {
        ItemStack out = item.clone();
        out.resetData(DataComponentTypes.EQUIPPABLE);
        Key shown = out.getData(DataComponentTypes.ITEM_MODEL);
        if (shown != null && shown.namespace().equals("hcm")) {
            out.resetData(DataComponentTypes.ITEM_MODEL);
        }
        out.editPersistentDataContainer(pdc -> pdc.remove(SKIN));
        return out;
    }

    // ---- a figure in a mirror ------------------------------------------------------------------------------------

    /** The wings {@code worn} on the chest is drawn with (their id), or null when it has none of the Wardrobe's. */
    static String wings(ItemStack worn) {
        return DressArt.wingsOf(asset(worn));
    }

    /** {@code worn} without the Wardrobe's wings, for a figure whose wings are drawn apart: the dress alone, or air. */
    static ItemStack wingless(ItemStack worn) {
        String asset = asset(worn);
        if (DressArt.wingsOf(asset) == null) {
            return worn;
        }
        String dress = DressArt.gownOrSuitOf(asset);
        if (dress == null) {
            return new ItemStack(Material.AIR);
        }
        ItemStack out = worn.clone();
        out.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.CHEST).assetId(model(dress)).build());
        return out;
    }

    /** Whether a dress of the Wardrobe's is drawn on {@code worn} (and so, for some, a wide skirt). */
    static boolean dressed(ItemStack worn) {
        return DressArt.dressOf(asset(worn)) != null;
    }

    /** The head piece {@code worn} is drawn as (its id), or null. */
    static String headPiece(ItemStack worn) {
        if (worn == null || worn.getType().isAir()) {
            return null;
        }
        Key shown = worn.getData(DataComponentTypes.ITEM_MODEL);
        return shown != null && shown.namespace().equals("hcm") ? shown.value() : null;
    }

    /** The equipment asset {@code worn} is drawn from, or null. */
    static String assetOf(ItemStack worn) {
        return asset(worn);
    }

    private static String asset(ItemStack worn) {
        if (worn == null || worn.getType().isAir()) {
            return null;
        }
        Equippable e = worn.getData(DataComponentTypes.EQUIPPABLE);
        return e == null || e.assetId() == null ? null : e.assetId().asString();
    }

    // ---- reading -------------------------------------------------------------------------------------------------

    /** The armour slot a plain piece of armour is for, by its name; null for anything else (an elytra, a pumpkin). */
    static EquipmentSlot armourSlot(Material type) {
        String n = type.name().toUpperCase(Locale.ROOT);
        if (n.endsWith("_HELMET")) {
            return EquipmentSlot.HEAD;
        }
        if (n.endsWith("_CHESTPLATE")) {
            return EquipmentSlot.CHEST;
        }
        if (n.endsWith("_LEGGINGS")) {
            return EquipmentSlot.LEGS;
        }
        return n.endsWith("_BOOTS") ? EquipmentSlot.FEET : null;
    }

    /**
     * What {@code item} is to dress-up. {@code slot} is the armour slot it is in (plain armour of that slot can be
     * restyled), or null anywhere else; {@code holder} is whose inventory it is in.
     */
    public static Facts facts(EquipmentSlot slot, ItemStack item, UUID holder) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return Facts.EMPTY;
        }
        try {
            var pdc = item.getPersistentDataContainer();
            String piece = pdc.get(PIECE, PersistentDataType.STRING);
            if (piece != null) {
                String owner = pdc.get(OWNER, PersistentDataType.STRING);
                Key shown = item.getData(DataComponentTypes.ITEM_MODEL);
                return Facts.placeholder(piece, shown != null && shown.namespace().equals("hcm"),
                        holder != null && holder.toString().equals(owner));
            }
            boolean trimmed = item.hasData(DataComponentTypes.TRIM);
            String skin = pdc.get(SKIN, PersistentDataType.STRING);
            if (skin != null) {
                return Facts.skinned(skin, trimmed);
            }
            if (slot != null && armourSlot(item.getType()) == slot
                    && !item.isDataOverridden(DataComponentTypes.EQUIPPABLE)
                    && !item.isDataOverridden(DataComponentTypes.ITEM_MODEL)
                    && (Keys.BOUND_TO == null || !pdc.has(Keys.BOUND_TO, PersistentDataType.STRING))) {
                return Facts.armour(trimmed);
            }
        } catch (RuntimeException e) {
            return Facts.OTHER; // an item that can't be read is left alone
        }
        return Facts.OTHER;
    }

    /** Whether {@code item} is one of dress-up's placeholders. */
    public static boolean isPlaceholder(ItemStack item) {
        return facts(null, item, null).state() == DressRules.State.PLACEHOLDER;
    }

    /**
     * Whether an armour slot holding {@code item} counts as empty to someone with a real item to put there
     * ({@link DressRules#free}): nothing, or only a placeholder, which {@code setItem} then simply overwrites.
     */
    public static boolean free(ItemStack item) {
        return item == null || item.getType().isAir() || DressRules.free(facts(null, item, null));
    }

    /** Whether {@code item} is real armour drawn as a piece. */
    public static boolean isSkinned(ItemStack item) {
        return facts(null, item, null).state() == DressRules.State.SKINNED;
    }

    /** The armour slot {@code item} goes on when it is put on (its {@code equippable}'s), or null. */
    public static EquipmentSlot wornOn(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        try {
            Equippable e = item.getData(DataComponentTypes.EQUIPPABLE);
            return e != null && DressRules.SLOTS.contains(e.slot()) ? e.slot() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
