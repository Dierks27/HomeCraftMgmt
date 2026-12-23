package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.gui.Menus;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * What a Dropper's tile looks like, the same wherever it is shown (Fresh Courses, the group's picker, the Games
 * screen), so a child who can't read knows each one again: a bucket of powder snow is the Dropper, a pufferfish the Deep
 * Dropper, and a shining heart of the sea the Endless one, whose number is how deep that player has ever been. Chosen by
 * the course's id, never by its tier: they are all hard ones. Any other Dropper (a classic, a kept one) is a bucket of
 * water. The look only; nothing here plays.
 */
public final class DropperLook {

    private DropperLook() {
    }

    /** The picture of course {@code id}, or {@code other} for one without its own. */
    public static Material plain(String id, Material other) {
        if (Slots.FRESH_DROPPER.id().equalsIgnoreCase(id)) {
            return Material.POWDER_SNOW_BUCKET;
        }
        if (Slots.DEEP_DROPPER.id().equalsIgnoreCase(id)) {
            return Material.PUFFERFISH_BUCKET;
        }
        return endless(id) ? Material.HEART_OF_THE_SEA : other;
    }

    /** Whether course {@code id}'s tile always shines. */
    public static boolean glints(String id) {
        return endless(id);
    }

    /**
     * The number on course {@code id}'s tile: 1 the Dropper, 2 the Deep Dropper, and on the Endless one the viewer's
     * deepest level, at most what a stack can show (64); 1, which shows as nothing, for anything else.
     */
    public static int number(String id, long deepest) {
        if (endless(id)) {
            return (int) Math.max(1, Math.min(64, deepest));
        }
        return Slots.DEEP_DROPPER.id().equalsIgnoreCase(id) ? 2 : 1;
    }

    /** {@link #number(String, long)} for {@code viewer} (their deepest is only read where it is shown). */
    public static int number(GamesService games, UUID viewer, String id) {
        return number(id, endless(id) && games != null ? deepest(games, viewer) : 0);
    }

    /** {@code player}'s deepest level ever on the Endless Dropper, 0 for none. */
    public static long deepest(GamesService games, UUID player) {
        Long d = games.scores().best(player, EndlessScores.GAME, EndlessScores.DEEP);
        return d == null ? 0 : d;
    }

    /** Course {@code id}'s number and shine on {@code tile} for {@code viewer}; any other course's as it is. */
    public static ItemStack dress(GamesService games, UUID viewer, String id, ItemStack tile) {
        if (plain(id, null) == null) {
            return tile;
        }
        int n = number(games, viewer, id);
        if (n > 1) {
            tile.editMeta(m -> m.setMaxStackSize(64)); // a bucket holds no number of its own
            Menus.count(tile, n);
        }
        return glints(id) ? Menus.glint(tile, true) : tile;
    }

    private static boolean endless(String id) {
        return Slots.ENDLESS_DROPPER.id().equalsIgnoreCase(id);
    }
}
