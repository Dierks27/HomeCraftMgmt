package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRemainders.Cell;
import com.dierks.homecraft.util.GiveAfterWrite;
import io.papermc.paper.event.inventory.ItemCraftedEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hands back what a Kitchen ingredient leaves behind when a recipe uses it up: the jam's glass bottle
 * ({@link KitchenRemainders}, which says what, how many and why it is done here).
 *
 * <p><b>A player's craft.</b> The server reports every craft really made, whichever way the result was taken
 * ({@link ItemCraftedEvent}), just before it takes the ingredients out of the grid. What that craft owes is handed over
 * there and then: into the player's inventory, and what doesn't fit dropped at their feet. That is the moment vanilla
 * hands over a bucket that can't stay in its slot, so nothing waits that a later click, a closed window or a player
 * leaving could lose, and nothing is read from a grid something else may have changed since. The grid itself is never
 * touched. A click that made nothing is never reported, so it owes nothing.
 *
 * <p><b>A crafter</b> makes exactly one and takes one from every slot, so it owes one for each slot holding such a
 * food. Vanilla puts a crafter's remainders out of its front after the result, and so does this, a tick later: into a
 * chest, barrel, hopper, dropper, dispenser or shulker box it faces (asking as a hopper's move asks, so a block that
 * takes nothing from a hopper takes nothing here), and otherwise, or for what doesn't fit, dropped in front of it. It
 * is not left in the slot the jam emptied: a bottle there would stop the crafter's recipe.
 */
public final class KitchenRemainderListener implements Listener {

    /** How far in front of a crafter's middle its things come out (vanilla's own). */
    private static final double OUT = 0.7;

    /** What a crafter owes, to be put out of it after its result. */
    private record Owed(Block crafter, Map<Material, Integer> items) {
    }

    private final Plugin plugin;
    /** The click being worked through (clicks come one at a time, whoever makes them). */
    private final KitchenRemainders.Click click = new KitchenRemainders.Click();
    private final List<Owed> owed = new ArrayList<>();

    public KitchenRemainderListener(Plugin plugin) {
        this.plugin = plugin;
    }

    // ---- server facts to pure facts ----------------------------------------------------------------------------------

    /** A grid as {@link KitchenRemainders} counts it. */
    static List<Cell> cells(ItemStack[] items) {
        List<Cell> out = new ArrayList<>();
        if (items != null) {
            for (ItemStack it : items) {
                out.add(cell(it));
            }
        }
        return out;
    }

    private static Cell cell(ItemStack it) {
        if (it == null || it.getType().isAir() || it.getAmount() <= 0) {
            return Cell.EMPTY;
        }
        String id = KitchenItems.idOf(it);
        // a food still on a base that leaves its own remainder (a jam that is a honey bottle) is vanilla's to hand back
        boolean leavesItsOwn = id != null && it.getType().getCraftingRemainingItem() != null;
        return KitchenRemainders.cell(id, it.getAmount(), leavesItsOwn);
    }

    // ---- a player's craft --------------------------------------------------------------------------------------------

    /** A click begins (a click on a result comes here too, as the craft event it is). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        click.begin();
    }

    /** A player made one craft, and the grid still holds what it is about to use: hand over what that leaves behind. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCrafted(ItemCraftedEvent event) {
        Player p = event.getPlayer();
        if (!(p.getOpenInventory().getTopInventory() instanceof CraftingInventory grid)) {
            return;
        }
        for (Map.Entry<Material, Integer> e : click.crafted(cells(grid.getMatrix())).entrySet()) {
            ItemStack one = new ItemStack(e.getKey());
            drop(p.getLocation(), one, GiveAfterWrite.give(p.getInventory(), one, e.getValue()));
        }
    }

    private static void drop(Location at, ItemStack one, int amount) {
        World world = at.getWorld();
        if (world == null) {
            return;
        }
        for (int n : GiveAfterWrite.stacks(amount, one.getMaxStackSize())) {
            world.dropItem(at, GiveAfterWrite.withAmount(one, n));
        }
    }

    // ---- a crafter ---------------------------------------------------------------------------------------------------

    /** A crafter is about to make one (nobody refused it, and there is a result): it owes for what it uses. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        ItemStack result = event.getResult();
        if (result == null || result.isEmpty()) {
            return; // vanilla makes nothing then, and uses nothing
        }
        Block block = event.getBlock();
        if (!(block.getState(false) instanceof Crafter crafter)) {
            return;
        }
        Map<Material, Integer> items = KitchenRemainders.owed(cells(crafter.getInventory().getContents()));
        if (items.isEmpty()) {
            return;
        }
        Owed o = new Owed(block, items);
        owed.add(o);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (owed.remove(o)) {
                putOut(o);
            }
        });
    }

    /** What a crafter owes comes out of its front, as its result did; out of a block that is no crafter now, on the spot. */
    private void putOut(Owed o) {
        Block block = o.crafter();
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        Inventory from = null;
        Inventory into = null;
        if (block.getBlockData() instanceof org.bukkit.block.data.type.Crafter data
                && block.getState(false) instanceof Crafter crafter) {
            BlockFace front = KitchenRemainders.front(data.getOrientation().name());
            if (front != null) {
                at.add(front.getModX() * OUT, front.getModY() * OUT, front.getModZ() * OUT);
                Block ahead = block.getRelative(front);
                if (ahead.getWorld().isChunkLoaded(ahead.getX() >> 4, ahead.getZ() >> 4)
                        && ahead.getState(false) instanceof Container box && takesAnything(box.getInventory())) {
                    from = crafter.getInventory();
                    into = box.getInventory();
                }
            }
        }
        for (Map.Entry<Material, Integer> e : o.items().entrySet()) {
            ItemStack one = new ItemStack(e.getKey());
            for (int n : GiveAfterWrite.stacks(e.getValue(), one.getMaxStackSize())) {
                ItemStack stack = GiveAfterWrite.withAmount(one, n);
                for (ItemStack left : into == null ? List.of(stack) : moved(from, into, stack)) {
                    at.getWorld().dropItem(at, left);
                }
            }
        }
    }

    /** A box that takes any item in any slot from any side: the ones a plain {@code addItem} fills as a hopper would. */
    private static boolean takesAnything(Inventory inv) {
        return switch (inv.getType()) {
            case CHEST, BARREL, HOPPER, DROPPER, DISPENSER, SHULKER_BOX -> true;
            default -> false;
        };
    }

    /**
     * {@code stack} moved from a crafter into the box it faces, asked as vanilla asks for the crafter's own result (a
     * listener may refuse it, or say to move something else); returns what didn't go in.
     */
    private static List<ItemStack> moved(Inventory from, Inventory into, ItemStack stack) {
        InventoryMoveItemEvent move = new InventoryMoveItemEvent(from, stack.clone(), into, true);
        Bukkit.getPluginManager().callEvent(move);
        ItemStack moving = move.getItem();
        if (move.isCancelled() || moving == null || moving.isEmpty()) {
            return List.of(stack);
        }
        return new ArrayList<>(into.addItem(moving).values());
    }

    // ---- going away --------------------------------------------------------------------------------------------------

    /** The plugin is stopping in the tick of a crafter's craft: what it owes comes out now, not a tick too late. */
    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() != plugin) {
            return;
        }
        List<Owed> all = new ArrayList<>(owed);
        owed.clear();
        for (Owed o : all) {
            putOut(o);
        }
    }
}
