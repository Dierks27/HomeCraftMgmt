package com.dierks.homecraft.dressup;

import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.DressArt.Sheet;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What somebody has on, as whoever draws the pack sees it, taken apart into what a figure of our own is made of
 * ({@code angel.AngelFigure}). Real armour's own look isn't in it: the server has no picture of that.
 *
 * @param chest the picture on body and arms, or null
 * @param legs  the picture on hips and legs, or null
 * @param feet  the picture on the feet, or null
 * @param skirt the wide skirt's model name ({@code skirt_blue}), or null
 * @param wings the wings' or the cape's id, or null
 * @param head  what is on the head, or null
 */
public record Worn(Sheet chest, Sheet legs, Sheet feet, String skirt, String wings, ItemStack head) {

    private static final Map<String, Sheet> PAINTED = new ConcurrentHashMap<>();

    static Worn of(Map<EquipmentSlot, ItemStack> seen) {
        String chest = DressItems.assetOf(seen.get(EquipmentSlot.CHEST));
        String legs = DressItems.assetOf(seen.get(EquipmentSlot.LEGS));
        String feet = DressItems.assetOf(seen.get(EquipmentSlot.FEET));
        String dress = DressArt.dressOf(chest);
        String skirt = dress == null ? null : "skirt_" + dress.substring("dress_".length());
        return new Worn(sheet("humanoid", DressArt.gownOrSuitOf(chest)), sheet("humanoid_leggings", DressArt.gownOrSuitOf(legs)),
                sheet("humanoid", feet != null && feet.startsWith("hcm:") ? feet.substring(4) : null),
                skirt != null && DressArt.names().contains(skirt) ? skirt : null, DressArt.wingsOf(chest),
                head(seen.get(EquipmentSlot.HEAD)));
    }

    /** The Wardrobe's pieces painted on chest, legs and feet, by their ids, each null when there is none. */
    public static String[] ids(Map<EquipmentSlot, ItemStack> seen) {
        String feet = DressItems.assetOf(seen.get(EquipmentSlot.FEET));
        String[] ids = {DressArt.gownOrSuitOf(DressItems.assetOf(seen.get(EquipmentSlot.CHEST))),
                DressArt.gownOrSuitOf(DressItems.assetOf(seen.get(EquipmentSlot.LEGS))),
                feet != null && feet.startsWith("hcm:") ? feet.substring(4) : null};
        for (int i = 0; i < ids.length; i++) {
            ids[i] = DressCatalog.get(ids[i]) == null ? null : ids[i];
        }
        return ids;
    }

    private static Sheet sheet(String layer, String id) {
        Piece piece = id == null ? null : DressCatalog.get(id);
        return piece == null ? null : PAINTED.computeIfAbsent(layer + "/" + id, k -> DressArt.sheet(layer, piece));
    }

    /** A crown, a hat, a block: what is drawn as an item on a head. A helmet is drawn from a picture we don't have. */
    private static ItemStack head(ItemStack it) {
        if (it == null || it.getType().isAir()) {
            return null;
        }
        var worn = it.getData(DataComponentTypes.EQUIPPABLE);
        return worn != null && worn.assetId() != null ? null : it.clone();
    }

    /** Whether any of it is a dress (it leaves a wider print). */
    public boolean dressed() {
        return skirt != null;
    }
}
