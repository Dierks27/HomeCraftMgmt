package com.dierks.homecraft.food;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What an ingredient hands back when a recipe uses it up (pure, no server).
 *
 * <p>The owner: "if you have to use a bottle to make the jam, you should get your bottle back after you use it."
 * Vanilla decides what an ingredient leaves behind by the item it is made of (a honey bottle leaves a glass bottle, a
 * milk bucket a bucket), and an item cannot say so for itself. The jam used to be a honey bottle, so its bottle came
 * back by that rule; it now sits on a base vanilla does nothing with ({@link Bases}), which leaves nothing. So the
 * Kitchen says it here, by food id ({@link #BACK}), and {@link KitchenRemainderListener} hands the item over.
 *
 * <p><b>How many.</b> A crafting grid makes one, or (a shift-click, a held drop key) as many as it can, and the server
 * says only that a craft is about to happen, never how many were made. So the grid is read twice, before the craft
 * and after it, and what left a slot is what was used ({@link #used}). A craft takes one from every slot at once, so
 * no more can have been used from any slot than the smallest stack in the grid had; a grid that changed some other way
 * never counts for more than that. A crafter makes exactly one each time, so each of its slots holding such a food
 * owes one ({@link #crafter}).
 *
 * <p><b>A food on an older base that still hands something back itself</b> (a jam that is still a honey bottle) is
 * left to vanilla: read with {@link #cell} it counts as a plain item, so nobody gets two bottles.
 */
public final class KitchenRemainders {

    /**
     * What a food hands back when it is used as an ingredient, by its {@link FoodTag} id: one for each one used. A
     * food with something to hand back goes here, and the item must be one that went into making it
     * ({@code KitchenRemaindersTest}), so nothing comes out of the Kitchen that didn't go in.
     */
    static final Map<String, Material> BACK = Map.of(
            "jam", Material.GLASS_BOTTLE);

    private KitchenRemainders() {
    }

    /** What one of the food {@code id} hands back when it is used as an ingredient, or {@code null}: nothing. */
    public static Material back(String id) {
        return id == null ? null : BACK.get(id);
    }

    /**
     * One slot of a crafting grid as the count sees it.
     *
     * @param food   the food id of what is in it, or {@code null}: empty, a plain item, or a food vanilla already
     *               hands something back for
     * @param amount how many are in it (0: empty)
     */
    public record Cell(String food, int amount) {

        /** An empty slot. */
        public static final Cell EMPTY = new Cell(null, 0);

        public Cell {
            amount = Math.max(0, amount);
            food = amount == 0 ? null : food;
        }

        public boolean empty() {
            return amount == 0;
        }
    }

    /**
     * A slot holding {@code amount} of an item with the food id {@code food} ({@code null}: none), whose base
     * {@code leavesItsOwn} remainder in vanilla or not. One that does is vanilla's to hand back, not the Kitchen's.
     */
    public static Cell cell(String food, int amount, boolean leavesItsOwn) {
        return new Cell(leavesItsOwn ? null : food, amount);
    }

    /**
     * One thing to hand back.
     *
     * @param slot     the grid slot it was used from
     * @param item     what comes back
     * @param amount   how many
     * @param slotFree whether that slot is empty now: vanilla leaves a remainder there, and puts the rest (and any
     *                 from a slot that still holds something) in the player's inventory
     */
    public record Back(int slot, Material item, int amount, boolean slotFree) {
    }

    /**
     * How many crafts a grid holding {@code before} can have made at most: the smallest stack in it (a craft takes one
     * from every slot), 0 for an empty grid.
     */
    static int most(List<Cell> before) {
        int most = 0;
        for (Cell c : before) {
            if (!c.empty() && (most == 0 || c.amount() < most)) {
                most = c.amount();
            }
        }
        return most;
    }

    /**
     * How many of a food that hands something back were used from each slot, a grid being {@code before} when the craft
     * was about to happen and {@code after} once it had. A slot counts when it held such a food and now holds fewer of
     * it, or nothing; a slot holding more, or something else, was changed some other way and counts for nothing, as
     * does everything when the two are not the same grid. Never more than {@link #most} from a slot.
     */
    static int[] used(List<Cell> before, List<Cell> after) {
        int[] out = new int[before.size()];
        if (before.size() != after.size()) {
            return out;
        }
        int most = most(before);
        for (int i = 0; i < out.length; i++) {
            Cell was = before.get(i);
            Cell now = after.get(i);
            if (back(was.food()) == null) {
                continue;
            }
            int gone;
            if (now.empty()) {
                gone = was.amount();
            } else if (was.food().equals(now.food())) {
                gone = was.amount() - now.amount();
            } else {
                gone = 0;
            }
            out[i] = Math.max(0, Math.min(gone, most));
        }
        return out;
    }

    /** What a crafting grid owes for the crafts that took it from {@code before} to {@code after}, slot by slot. */
    public static List<Back> back(List<Cell> before, List<Cell> after) {
        int[] used = used(before, after);
        List<Back> out = new ArrayList<>();
        for (int i = 0; i < used.length; i++) {
            if (used[i] > 0) {
                out.add(new Back(i, back(before.get(i).food()), used[i], after.get(i).empty()));
            }
        }
        return out;
    }

    /** Whether anything in {@code grid} would hand something back when used. */
    public static boolean any(List<Cell> grid) {
        for (Cell c : grid) {
            if (back(c.food()) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * What a crafter holding {@code grid} owes for the one craft it is about to make: it takes one from every slot, so
     * one for each slot holding a food that hands something back, by item.
     */
    public static Map<Material, Integer> crafter(List<Cell> grid) {
        Map<Material, Integer> out = new EnumMap<>(Material.class);
        for (Cell c : grid) {
            Material item = back(c.food());
            if (item != null) {
                out.merge(item, 1, Integer::sum);
            }
        }
        return out;
    }

    /**
     * The side a crafter puts its result out of, from its block's orientation ({@code "north_up"}, {@code "DOWN_EAST"}:
     * the front comes first), or {@code null} when that is no orientation.
     */
    public static BlockFace front(String orientation) {
        if (orientation == null) {
            return null;
        }
        int cut = orientation.indexOf('_');
        return switch ((cut < 0 ? orientation : orientation.substring(0, cut)).toUpperCase(java.util.Locale.ROOT)) {
            case "UP" -> BlockFace.UP;
            case "DOWN" -> BlockFace.DOWN;
            case "NORTH" -> BlockFace.NORTH;
            case "SOUTH" -> BlockFace.SOUTH;
            case "EAST" -> BlockFace.EAST;
            case "WEST" -> BlockFace.WEST;
            default -> null;
        };
    }
}
