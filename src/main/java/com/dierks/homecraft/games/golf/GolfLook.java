package com.dierks.homecraft.games.golf;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.pack.PlayArt;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a golf course's tile looks like (0.68.1), the same wherever it is shown, so a child who can't read knows it again:
 * Golf of the Week is a flag on a green with a ball, Tiny Golf a little windmill with a ball ({@link PlayArt}). Without
 * the pack golf is a flag, as on the green itself: a red one for the week's, a small child's green one for Tiny Golf.
 * Any other course (the owner's own, a classic) keeps the golf ball. The look only; nothing here plays.
 */
public final class GolfLook {

    private GolfLook() {
    }

    /** The pack's picture of course {@code id} ({@code hcm:golf_week}), or {@code null} for one without its own. */
    public static String picture(String id) {
        if (Slots.DAILY_GOLF.id().equalsIgnoreCase(id)) {
            return PlayArt.modelId(PlayArt.GOLF_WEEK);
        }
        return Slots.TINY_GOLF.id().equalsIgnoreCase(id) ? PlayArt.modelId(PlayArt.GOLF_TINY) : null;
    }

    /** The plain item of course {@code id}, or {@code other} for one without its own. */
    public static Material plain(String id, Material other) {
        if (Slots.DAILY_GOLF.id().equalsIgnoreCase(id)) {
            return Material.RED_BANNER;
        }
        return Slots.TINY_GOLF.id().equalsIgnoreCase(id) ? Material.LIME_BANNER : other;
    }

    /** Course {@code id}'s tile for {@code viewer}: its picture, its flag, or the golf ball. */
    public static ItemStack tile(HomeCraftManagement plugin, Player viewer, String id, String name, String... lore) {
        return Menus.painted(plugin, viewer, Menus.icon(plain(id, Material.SNOWBALL), name, lore), picture(id));
    }
}
