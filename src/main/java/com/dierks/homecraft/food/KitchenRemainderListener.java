package com.dierks.homecraft.food;

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent;
import com.dierks.homecraft.food.KitchenRemainders.Back;
import com.dierks.homecraft.food.KitchenRemainders.Cell;
import com.dierks.homecraft.util.GiveAfterWrite;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.Crafter;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hands back what a Kitchen ingredient leaves behind when a recipe uses it up: the jam's glass bottle
 * ({@link KitchenRemainders}, which says what, how many and why it is done here).
 *
 * <p><b>A player's craft.</b> When a craft is about to happen (and nobody refused it) the grid is noted; one tick later
 * it is read again and what left it is handed back, as vanilla hands back a bucket: one into the slot the ingredient
 * emptied, the rest into the player's inventory, and whatever doesn't fit dropped at their feet. That covers a click,
 * a shift-click that makes many, a number key, the drop key, the inventory's own grid and a grid the recipe book
 * filled, each by what really left the grid; a click that made nothing owes nothing. Whatever the player does next
 * with an inventory (another click, a drag, the recipe book, closing it, leaving, dying) settles the craft first,
 * while the grid is still as the craft left it, so taking things out of the grid is never read as using them. One who
 * is leaving or dying gets it all in the inventory or at their feet, never in a grid that is going away.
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

    /** A craft that is about to happen: whose, in which grid, and what the grid held. */
    private record Craft(Player player, CraftingInventory grid, List<Cell> before) {
    }

    /** What a crafter owes, to be put out of it after its result. */
    private record Owed(Block crafter, Map<Material, Integer> items) {
    }

    private final Plugin plugin;
    private final Map<UUID, Craft> crafts = new HashMap<>();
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

    /** A craft nobody refused is about to happen: note the grid, and read it again once it has. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) {
            return;
        }
        settle(p.getUniqueId(), true); // (the click's own start did already)
        CraftingInventory grid = event.getInventory();
        List<Cell> before = cells(grid.getMatrix());
        if (!KitchenRemainders.any(before)) {
            return;
        }
        Craft craft = new Craft(p, grid, before);
        crafts.put(p.getUniqueId(), craft);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (crafts.get(p.getUniqueId()) == craft) {
                settle(p.getUniqueId(), true);
            }
        });
    }

    /**
     * The craft {@code id} has waiting is done: what left the grid is handed back. One goes into the slot it emptied
     * only for a player who is {@code staying}: one leaving or dying gets it in the inventory or at their feet, where
     * it is theirs whatever becomes of the grid. Nothing when the grid is no longer the one the player has open (it
     * was put away, which empties it without a craft; closing it settles before that happens, so this never should be).
     */
    private void settle(UUID id, boolean staying) {
        Craft craft = crafts.remove(id);
        if (craft == null) {
            return;
        }
        Player p = craft.player();
        CraftingInventory grid = craft.grid();
        if (!grid.equals(p.getOpenInventory().getTopInventory())) {
            return;
        }
        boolean here = p.isOnline() && !p.isDead();
        for (Back back : KitchenRemainders.back(craft.before(), cells(grid.getMatrix()))) {
            int left = back.amount();
            if (back.slotFree() && staying && here) {
                grid.setItem(back.slot() + 1, new ItemStack(back.item())); // slot 0 is the result
                left--;
            }
            ItemStack one = new ItemStack(back.item());
            // into the inventory; what doesn't fit (or all of it, for one who is dead or gone) at their feet
            drop(p.getLocation(), one, here ? GiveAfterWrite.give(p.getInventory(), one, left) : left);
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

    // Whatever a player does next with an inventory settles the craft before it, on the grid as the craft left it.

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeClick(InventoryClickEvent event) {
        settle(event.getWhoClicked(), true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeDrag(InventoryDragEvent event) {
        settle(event.getWhoClicked(), true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeClose(InventoryCloseEvent event) {
        InventoryCloseEvent.Reason why = event.getReason();
        settle(event.getPlayer(), why != InventoryCloseEvent.Reason.DISCONNECT && why != InventoryCloseEvent.Reason.DEATH);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeBookFill(PlayerRecipeBookClickEvent event) {
        settle(event.getPlayer(), true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeQuit(PlayerQuitEvent event) {
        settle(event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void beforeDeath(PlayerDeathEvent event) {
        settle(event.getEntity(), false);
    }

    private void settle(HumanEntity who, boolean staying) {
        if (!crafts.isEmpty()) {
            settle(who.getUniqueId(), staying);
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
        Map<Material, Integer> items = KitchenRemainders.crafter(cells(crafter.getInventory().getContents()));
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

    /** The plugin is stopping in the tick of a craft: everything waiting is handed back now, not a tick too late. */
    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() != plugin) {
            return;
        }
        for (UUID id : new ArrayList<>(crafts.keySet())) {
            settle(id, false);
        }
        List<Owed> all = new ArrayList<>(owed);
        owed.clear();
        for (Owed o : all) {
            putOut(o);
        }
    }
}
