package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.FluteArt;
import com.dierks.homecraft.pack.WingArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/**
 * The unicorn's items and tags.
 *
 * <ul>
 *   <li><b>The Unicorn Flute</b> you hold ({@link #call}): a goat horn (what a player without HCM's pack sees) tagged
 *   {@link #CALL}, drawn by the pack as a flute ({@code hcm:unicorn_flute}). A right-click plays it and calls your
 *   unicorn; it is never used up, and it is only a way to call: the unicorn itself is a row in the database, and whoever
 *   has one has the flute whenever they are at home ({@link UnicornFlutes}). It stays with its owner: {@code
 *   arcade.looks.BoundItemGuard} lets it into no chest, no frame and onto no ground, so flutes never pile up. Up to
 *   0.75 it was a Unicorn Horn; one of those becomes a flute when it is seen ({@link #old}).</li>
 *   <li><b>The coat</b> ({@link #coat}): the horse armour the unicorn wears, worth no armour, whose {@code equippable}
 *   names the equipment asset {@code hcm:unicorn} (a {@code horse_body} layer: the rainbow mane and tail, the golden
 *   hooves). A viewer without the pack is drawn nothing for it: a plain white horse.</li>
 *   <li><b>The horn</b> on its head: an item display riding along, {@code hcm:unicorn_horn} for viewers with the pack
 *   and a vanilla end rod for everyone else ({@link #horn}).</li>
 *   <li><b>Its wings</b>, displays too ({@link #wing}).</li>
 * </ul>
 */
public final class UnicornItems {

    /** On the item that calls a unicorn: {@link #FLUTE}, or 1 on the horn it was before. */
    public static final NamespacedKey CALL = key("unicorn_call");
    /** On a unicorn: its owner's UUID. Never saved; one that loads with a chunk is a leftover. */
    public static final NamespacedKey UNICORN = key("unicorn");
    /** On a part of a unicorn (its horn, a wing, a flower behind it): what it is. */
    public static final NamespacedKey PART = key("unicorn_part");

    private static final byte FLUTE = 2;

    private UnicornItems() {
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey("homecraftmanagement", name);
    }

    /** The Unicorn Flute, in the pack's look for a holder who is drawn it. */
    public static ItemStack call(boolean draws) {
        ItemStack item = new ItemStack(Material.GOAT_HORN);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of("&dUnicorn Flute"));
        meta.lore(java.util.List.of(Text.of("&7Right-click: play it, and your unicorn comes!")));
        meta.getPersistentDataContainer().set(CALL, PersistentDataType.BYTE, FLUTE);
        item.setItemMeta(meta);
        item.unsetData(DataComponentTypes.INSTRUMENT); // it is no goat horn: it blows nothing and has no cooldown
        item.unsetData(DataComponentTypes.USE_COOLDOWN);
        withModel(item, draws);
        return item;
    }

    /** Whether {@code item} is a Unicorn Flute (or the horn it was before). */
    public static boolean isCall(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        try {
            return item.getPersistentDataContainer().has(CALL, PersistentDataType.BYTE);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Whether {@code item} is still the horn the flute was before: it is made a flute where it lies. */
    public static boolean old(ItemStack item) {
        return isCall(item) && item.getPersistentDataContainer().getOrDefault(CALL, PersistentDataType.BYTE, (byte) 1)
                != FLUTE;
    }

    /** The flute drawn by the pack ({@code on}) or as its plain base. @return whether it changed */
    public static boolean withModel(ItemStack item, boolean on) {
        Key want = Key.key(DressArt.modelId(FluteArt.FLUTE));
        Key have = item.isDataOverridden(DataComponentTypes.ITEM_MODEL) ? item.getData(DataComponentTypes.ITEM_MODEL)
                : null;
        if (on && !want.equals(have)) {
            item.setData(DataComponentTypes.ITEM_MODEL, want);
            return true;
        }
        if (!on && want.equals(have)) {
            item.resetData(DataComponentTypes.ITEM_MODEL);
            return true;
        }
        return false;
    }

    /** The coat: leather horse armour dyed pink (what Bedrock shows), no armour value, drawn as {@code hcm:unicorn}. */
    public static ItemStack coat() {
        ItemStack item = new ItemStack(Material.LEATHER_HORSE_ARMOR);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(Text.of("&dUnicorn's Coat"));
        meta.getPersistentDataContainer().set(PART, PersistentDataType.STRING, "coat");
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(Color.fromRGB(0xFFC4E6)));
        item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes().build());
        Equippable own = item.getData(DataComponentTypes.EQUIPPABLE);
        Equippable.Builder worn = Equippable.equippable(EquipmentSlot.BODY).damageOnHurt(false).dispensable(false)
                .swappable(false).assetId(Key.key(DressArt.modelId(DressArt.UNICORN)));
        if (own != null) {
            worn.equipSound(own.equipSound());
            if (own.allowedEntities() != null) {
                worn.allowedEntities(own.allowedEntities());
            }
        }
        item.setData(DataComponentTypes.EQUIPPABLE, worn.build());
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                DataComponentTypes.DYED_COLOR, DataComponentTypes.ATTRIBUTE_MODIFIERS).build());
        return item;
    }

    /** The horn a display shows: the pack's model, or (for a viewer without the pack) an end rod. */
    public static ItemStack horn(boolean pack) {
        if (!pack) {
            return new ItemStack(Material.END_ROD);
        }
        ItemStack item = new ItemStack(Material.GOLD_NUGGET);
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(DressArt.HORN)));
        return item;
    }

    /** What a plain wing's glass panes are, for the rainbow: one after the other. */
    private static final Material[] PANES = {Material.RED_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE,
            Material.YELLOW_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.PURPLE_STAINED_GLASS_PANE};

    /**
     * A wing a display shows: the pack's model in {@code colour} (a dye's shades go on the item, {@link WingArt}), or for
     * a viewer without the pack a feather, or a pane of glass in the dye's colour; the rainbow's is the {@code turn}-th
     * of its colours.
     */
    static ItemStack wing(WingColour colour, boolean left, boolean pack, int turn) {
        if (!pack) {
            return new ItemStack(switch (colour) {
                case PEARL -> Material.FEATHER;
                case RAINBOW -> PANES[Math.floorMod(turn, PANES.length)];
                default -> Material.valueOf(colour.name() + "_STAINED_GLASS_PANE");
            });
        }
        ItemStack item = new ItemStack(Material.FEATHER);
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(colour.model(left))));
        if (colour.dyed()) {
            CustomModelData.Builder shades = CustomModelData.customModelData();
            for (int rgb : colour.shades()) {
                shades.addColor(Color.fromRGB(rgb));
            }
            item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, shades.build());
        }
        return item;
    }

    /** The owner a unicorn is tagged with, or null when {@code e} is no unicorn (or its tag can't be read). */
    public static UUID ownerOf(Entity e) {
        try {
            String s = e == null ? null : e.getPersistentDataContainer().get(UNICORN, PersistentDataType.STRING);
            return s == null ? null : UUID.fromString(s);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /** Whether {@code e} is a unicorn (anyone's). */
    public static boolean isUnicorn(Entity e) {
        try {
            return e != null && e.getPersistentDataContainer().has(UNICORN, PersistentDataType.STRING);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /** Whether {@code e} is a part of a unicorn: its horn, a wing, a flower behind it. */
    public static boolean isPart(Entity e) {
        try {
            return e != null && e.getPersistentDataContainer().has(PART, PersistentDataType.STRING);
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
