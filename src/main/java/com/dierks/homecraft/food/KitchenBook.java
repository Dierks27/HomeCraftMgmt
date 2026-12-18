package com.dierks.homecraft.food;

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent;
import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The recipe book's click-to-fill for the Kitchen's recipes (0.63). Vanilla fills a grid by the items' materials, so it
 * could put a plain beetroot where a tomato goes (or a plain bone meal for the batter) and the result would stay empty.
 * A click on a Kitchen recipe is filled here instead, by food id: the right tomato, the right batter. Shift-click fills
 * as many as the player has (and the slots hold). When the player hasn't got everything, vanilla is left to show the
 * recipe's ghost in the grid, so the pictures still say what is missing.
 */
public final class KitchenBook implements Listener {

    private final KitchenService kitchen;

    public KitchenBook(KitchenService kitchen) {
        this.kitchen = kitchen;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBookClick(PlayerRecipeBookClickEvent event) {
        KitchenRecipe r = kitchen.recipe(event.getRecipe());
        if (r == null) {
            return;
        }
        Player p = event.getPlayer();
        Inventory top = p.getOpenInventory().getTopInventory();
        try {
            boolean done;
            if (r.kind() == Kind.CRAFT && top instanceof CraftingInventory grid) {
                done = fillGrid(p, grid, r, event.isMakeAll());
            } else if (r.kind() == Kind.COOK && top instanceof FurnaceInventory furnace) {
                done = fillFurnace(p, furnace, r, event.isMakeAll());
            } else {
                return;
            }
            if (done) {
                event.setCancelled(true);
                p.updateInventory();
            }
        } catch (RuntimeException e) {
            kitchen.plugin().getLogger().fine("Kitchen: recipe book fill for " + p.getName() + ": " + e.getMessage());
        }
    }

    /** Whether an inventory item may be used for a plain part: no food id, no custom name, not enchanted. */
    private static boolean usable(ItemStack it) {
        if (it == null || it.getType().isAir()) {
            return false;
        }
        if (it.hasItemMeta()) {
            var meta = it.getItemMeta();
            if (meta.hasDisplayName() || meta.hasEnchants()) {
                return false;
            }
        }
        return !com.dierks.homecraft.util.TokenPrizes.carries(it);
    }

    /** The player's storage slots (0-35) holding items that are part {@code part}. */
    private static List<Integer> sources(PlayerInventory inv, Part part) {
        List<Integer> out = new ArrayList<>();
        ItemStack[] all = inv.getStorageContents();
        for (int i = 0; i < all.length; i++) {
            ItemStack it = all[i];
            if (it == null || it.getType().isAir()) {
                continue;
            }
            String id = KitchenItems.idOf(it);
            if (part.takes(it.getType(), id) && (part.tagged() || usable(it))) {
                out.add(i);
            }
        }
        return out;
    }

    private static int total(PlayerInventory inv, List<Integer> slots) {
        int n = 0;
        for (int s : slots) {
            n += inv.getItem(s).getAmount();
        }
        return n;
    }

    /** Take {@code n} items from {@code slots}: one stack of them (the first slot's item), or {@code null}. */
    private static ItemStack take(PlayerInventory inv, List<Integer> slots, int n) {
        ItemStack first = null;
        int left = n;
        for (int s : slots) {
            ItemStack it = inv.getItem(s);
            if (it == null || it.getType().isAir()) {
                continue;
            }
            if (first == null) {
                first = it.clone();
            }
            int t = Math.min(left, it.getAmount());
            it.setAmount(it.getAmount() - t);
            inv.setItem(s, it.getAmount() <= 0 ? null : it);
            left -= t;
            if (left == 0) {
                break;
            }
        }
        if (first == null || left > 0) {
            return null;
        }
        first.setAmount(n);
        return first;
    }

    /** Put {@code items} back in the player's inventory; whether all of them fit. */
    private static boolean giveBack(Player p, List<ItemStack> items) {
        boolean all = true;
        for (ItemStack it : items) {
            if (it == null || it.getType().isAir()) {
                continue;
            }
            Map<Integer, ItemStack> left = p.getInventory().addItem(it);
            for (ItemStack l : left.values()) {
                all = false;
                p.getWorld().dropItemNaturally(p.getLocation(), l);
            }
        }
        return all;
    }

    private boolean fillGrid(Player p, CraftingInventory grid, KitchenRecipe r, boolean all) {
        ItemStack[] matrix = grid.getMatrix();
        if (r.parts().size() > matrix.length) {
            return false; // the 2 x 2 grid: vanilla says it needs a crafting table
        }
        PlayerInventory inv = p.getInventory();
        // what is in the grid goes back first, as vanilla does (it may be the very ingredients)
        List<ItemStack> inGrid = new ArrayList<>();
        for (ItemStack it : matrix) {
            if (it != null && !it.getType().isAir()) {
                inGrid.add(it.clone());
            }
        }
        // how many crafts the player has the parts for: parts that are the same thing share their items
        Map<String, Integer> need = new HashMap<>();
        Map<String, Part> byName = new HashMap<>();
        for (Part part : r.parts()) {
            need.merge(part.toString(), 1, Integer::sum);
            byName.put(part.toString(), part);
        }
        if (!inGrid.isEmpty()) {
            grid.setMatrix(new ItemStack[matrix.length]);
            giveBack(p, inGrid);
        }
        int times = Integer.MAX_VALUE;
        Map<String, List<Integer>> from = new HashMap<>();
        for (Map.Entry<String, Integer> e : need.entrySet()) {
            List<Integer> slots = sources(inv, byName.get(e.getKey()));
            from.put(e.getKey(), slots);
            int have = total(inv, slots);
            int max = slots.isEmpty() ? 1 : inv.getItem(slots.getFirst()).getMaxStackSize();
            times = Math.min(times, Math.min(have / e.getValue(), max));
        }
        if (times <= 0 || times == Integer.MAX_VALUE) {
            return false; // not everything: vanilla shows the recipe's ghost
        }
        if (!all) {
            times = 1;
        }
        ItemStack[] filled = new ItemStack[matrix.length];
        for (int i = 0; i < r.parts().size(); i++) {
            Part part = r.parts().get(i);
            ItemStack stack = take(inv, from.get(part.toString()), times);
            if (stack == null) {
                // should not happen (counted above): put back what was placed
                List<ItemStack> back = new ArrayList<>();
                for (ItemStack f : filled) {
                    back.add(f);
                }
                giveBack(p, back);
                return true;
            }
            filled[i] = stack;
        }
        grid.setMatrix(filled);
        return true;
    }

    private boolean fillFurnace(Player p, FurnaceInventory furnace, KitchenRecipe r, boolean all) {
        Station at = KitchenGuard.station(furnace.getLocation() == null ? null
                : furnace.getLocation().getBlock().getType());
        if (at == null || !r.stations().contains(at)) {
            return false;
        }
        PlayerInventory inv = p.getInventory();
        ItemStack was = furnace.getSmelting();
        if (was != null && !was.getType().isAir()) {
            if (r.input().takes(was.getType(), KitchenItems.idOf(was)) && !all) {
                // already cooking this: one more on top, if it stacks
                List<Integer> slots = sources(inv, r.input());
                if (slots.isEmpty() || was.getAmount() >= was.getMaxStackSize()) {
                    return true;
                }
                ItemStack one = inv.getItem(slots.getFirst());
                if (!one.isSimilar(was)) {
                    return true;
                }
                take(inv, slots, 1);
                was.setAmount(was.getAmount() + 1);
                furnace.setSmelting(was);
                return true;
            }
            furnace.setSmelting(null);
            giveBack(p, List.of(was));
        }
        List<Integer> slots = sources(inv, r.input());
        if (slots.isEmpty()) {
            return false;
        }
        ItemStack first = inv.getItem(slots.getFirst());
        List<Integer> same = new ArrayList<>();
        for (int s : slots) {
            if (inv.getItem(s).isSimilar(first)) {
                same.add(s);
            }
        }
        int n = all ? Math.min(total(inv, same), first.getMaxStackSize()) : 1;
        ItemStack stack = take(inv, same, n);
        if (stack != null) {
            furnace.setSmelting(stack);
        }
        return true;
    }
}
