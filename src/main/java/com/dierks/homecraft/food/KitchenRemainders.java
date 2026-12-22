package com.dierks.homecraft.food;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;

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
 * <p><b>How many.</b> One craft takes one from every slot, so it owes one for each slot holding such a food
 * ({@link #owed}), whoever makes it. A crafter makes one at a time. A player's click can make many, and the server says
 * so craft by craft, though now and then twice for the same one: {@link Click} counts each craft once.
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
    }

    /**
     * A slot holding {@code amount} of an item with the food id {@code food} ({@code null}: none), whose base
     * {@code leavesItsOwn} remainder in vanilla or not. One that does is vanilla's to hand back, not the Kitchen's.
     */
    public static Cell cell(String food, int amount, boolean leavesItsOwn) {
        return new Cell(leavesItsOwn ? null : food, amount);
    }

    /**
     * What one craft from {@code grid} owes: it takes one from every slot, so one for each slot holding a food that
     * hands something back, by item.
     */
    public static Map<Material, Integer> owed(List<Cell> grid) {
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
     * The crafts one click on a result makes, each counted once. The server reports every craft with the grid as it
     * was before the craft took from it, but a shift-click whose result only partly fits is reported twice for one
     * craft: for what went into the inventory, then for the rest, thrown out. Nothing is taken from the grid between
     * the two, and every craft takes something, so a report with the grid as it was at the last one is the same craft.
     */
    public static final class Click {

        private List<Cell> last;

        /** Another click begins: its first craft counts even from a grid that looks like the last one (refilled). */
        public void begin() {
            last = null;
        }

        /** The server reports a craft from {@code grid}: what that craft owes, nothing when it is counted already. */
        public Map<Material, Integer> crafted(List<Cell> grid) {
            if (grid.equals(last)) {
                return Map.of();
            }
            last = List.copyOf(grid);
            return owed(grid);
        }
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
