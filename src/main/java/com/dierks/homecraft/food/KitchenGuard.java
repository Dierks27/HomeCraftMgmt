package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Furnace;
import org.bukkit.entity.Animals;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.ArrayList;
import java.util.List;

/**
 * The Kitchen's recipe checks and guards (0.63).
 *
 * <p><b>The check.</b> The server finds a Kitchen recipe by the items' materials alone ({@link KitchenService}); here
 * every item is then checked by its {@link FoodTag} id ({@link KitchenRecipes#accepts}): at a crafting table or in the
 * inventory's grid (the result is blanked), a crafter (the craft is refused), a furnace or a smoker (the smelt is refused
 * and no fuel is lit for it) and a campfire (it isn't put on, and if one got there it comes off uncooked). A plain
 * beetroot is never a tomato, and a pizza never a pumpkin pie. A crafted result gets the crafter's pack look.
 *
 * <p><b>The guards.</b> A Kitchen item (or produce) is never an ingredient in anyone else's recipe: crafting (a tomato
 * into a golden apple), a crafter, a furnace, a brewing stand, an anvil, a grindstone, a smithing table or (0.64.0, the
 * Cookbook being a book) an enchanting table. The crops'
 * own recipes ({@code farm_} keys) are theirs. A Kitchen dish (not produce or seeds, the crops' business) is never
 * placed as a block, fed to an animal or used on a block, and an ingredient that isn't eaten does nothing when used.
 *
 * <p>The items' bases are now ones vanilla does nothing with ({@link Bases}), so most of these guards have nothing left
 * to stop for an item of the day. They stay for the items made before: a batter that is still bone meal, cheese that
 * is still honeycomb, a pizza that is still a pumpkin pie, until the look-over ({@link KitchenItems#settled}) has
 * reached them.
 */
public final class KitchenGuard implements Listener {

    private final KitchenService kitchen;

    public KitchenGuard(KitchenService kitchen) {
        this.kitchen = kitchen;
    }

    // ---- what is checked (server facts to pure facts) ----------------------------------------------------------------

    static List<KitchenRecipes.Slot> slots(ItemStack[] items) {
        List<KitchenRecipes.Slot> out = new ArrayList<>();
        if (items != null) {
            for (ItemStack it : items) {
                KitchenRecipes.Slot s = KitchenItems.slot(it);
                if (s != null) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    /**
     * Whether a craft by {@code recipe} from {@code matrix} may go: a Kitchen recipe when every item is its part (and the
     * dish isn't left out); a crops' recipe always (theirs to check); anyone else's when no item carries a food id.
     */
    boolean craftAllowed(Recipe recipe, ItemStack[] matrix) {
        List<KitchenRecipes.Slot> slots = slots(matrix);
        KitchenRecipe mine = kitchen.recipe(recipe);
        if (mine != null) {
            return mine.kind() == Kind.CRAFT && kitchen.settings().on(mine.result())
                    && KitchenRecipes.accepts(mine, slots);
        }
        if (recipe instanceof org.bukkit.Keyed k && kitchen.farm(k.getKey())) {
            return true;
        }
        return KitchenRecipes.foreignAllowed(slots);
    }

    /** Whether cooking {@code source} by {@code recipe} may go, by the same rule. */
    boolean cookAllowed(Recipe recipe, ItemStack source) {
        KitchenRecipe mine = kitchen.recipe(recipe);
        List<KitchenRecipes.Slot> slots = slots(new ItemStack[]{source});
        if (mine != null) {
            return mine.kind() == Kind.COOK && kitchen.settings().on(mine.result())
                    && KitchenRecipes.accepts(mine, slots);
        }
        if (recipe instanceof org.bukkit.Keyed k && kitchen.farm(k.getKey())) {
            return true;
        }
        return KitchenRecipes.foreignAllowed(slots);
    }

    /** The Kitchen station a block is, or {@code null}. */
    static Station station(Material m) {
        return switch (m) {
            case FURNACE -> Station.FURNACE;
            case SMOKER -> Station.SMOKER;
            case CAMPFIRE, SOUL_CAMPFIRE -> Station.CAMPFIRE;
            default -> null;
        };
    }

    /**
     * Whether {@code item} would be refused cooking at {@code at} (a furnace's smelting slot, a campfire being given it):
     * a food id with no Kitchen recipe there, or a plain item of the material a Kitchen input there is registered as
     * ({@link KitchenRecipes#refusedCooking}). A Kitchen item is known by its id alone, so one made on an older base (a
     * raw pizza that was a pumpkin pie) still cooks.
     */
    boolean refusedAt(Station at, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        return KitchenRecipes.refusedCooking(at, item.getType(), KitchenItems.idOf(item),
                r -> kitchen.recipe(new NamespacedKey(kitchen.plugin(), r.key(at))) != null);
    }

    // ---- crafting ----------------------------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        if (recipe == null) {
            return;
        }
        CraftingInventory inv = event.getInventory();
        if (!craftAllowed(recipe, inv.getMatrix())) {
            inv.setResult(null);
            return;
        }
        KitchenRecipe mine = kitchen.recipe(recipe);
        if (mine != null && inv.getResult() != null) {
            HumanEntity who = event.getView().getPlayer();
            ItemStack result = KitchenItems.make(mine.result(), mine.amount());
            inv.setResult(kitchen.lookFor(who instanceof Player p ? p : null, result));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!craftAllowed(event.getRecipe(), event.getInventory().getMatrix())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        BlockState state = event.getBlock().getState(false);
        if (!(state instanceof InventoryHolder holder)) {
            return;
        }
        if (!craftAllowed(event.getRecipe(), holder.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    // ---- cooking -----------------------------------------------------------------------------------------------------

    /** A furnace, a smoker or a campfire about to finish cooking: a refused one never makes the dish. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCook(BlockCookEvent event) {
        if (cookAllowed(event.getRecipe(), event.getSource())) {
            return;
        }
        if (station(event.getBlock().getType()) == Station.CAMPFIRE) {
            ItemStack back = event.getSource().clone();
            back.setAmount(1);
            event.setResult(back); // it comes off the campfire as it went on, uncooked
        } else {
            event.setCancelled(true);
        }
    }

    /** No fuel is lit for something a furnace would refuse, and nothing of the Kitchen is burnt as fuel. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (KitchenItems.idOf(event.getFuel()) != null) {
            event.setCancelled(true);
            return;
        }
        Block b = event.getBlock();
        if (b.getState(false) instanceof Furnace f && refusedAt(station(b.getType()), f.getInventory().getSmelting())) {
            event.setCancelled(true);
        }
    }

    /**
     * A right-click: something a campfire would refuse isn't put on it (it is used, or eaten, instead); an ingredient
     * that isn't eaten does nothing when used (batter is no bone meal, cheese no honeycomb).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action a = event.getAction();
        if (a != Action.RIGHT_CLICK_BLOCK && a != Action.RIGHT_CLICK_AIR) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }
        Block clicked = event.getClickedBlock();
        if (a == Action.RIGHT_CLICK_BLOCK && clicked != null && station(clicked.getType()) == Station.CAMPFIRE
                && refusedAt(Station.CAMPFIRE, item)) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
        Dish d = FoodCatalog.get(KitchenItems.idOf(item));
        if (d != null && !d.edible()) {
            event.setUseItemInHand(Event.Result.DENY);
        }
    }

    // ---- other uses --------------------------------------------------------------------------------------------------

    /** A dish is never a block (a pumpkin pie, a string, a firework star underneath). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (FoodCatalog.get(KitchenItems.idOf(event.getItemInHand())) != null) {
            event.setCancelled(true);
        }
    }

    /** A dish is for people: never fed to an animal (a cookie underneath is no parrot food). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFeed(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Animals)) {
            return;
        }
        Player p = event.getPlayer();
        ItemStack hand = event.getHand() == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand()
                : p.getInventory().getItemInMainHand();
        if (FoodCatalog.get(KitchenItems.idOf(hand)) != null) {
            event.setCancelled(true);
        }
    }

    /** A dispenser never uses an ingredient (batter on crops, cheese on copper); food it just drops, as vanilla does. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        Dish d = FoodCatalog.get(KitchenItems.idOf(event.getItem()));
        if (d != null && !d.edible()) {
            event.setCancelled(true);
        }
    }

    /** No brewing with anything of the Kitchen (a drink in a bottle slot is no potion). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        for (ItemStack it : event.getContents().getContents()) {
            if (KitchenItems.idOf(it) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    /**
     * 0.64.0: nothing of the Kitchen is enchanted. The Cookbook is a book underneath, and an enchanting table would take
     * the levels and the lapis for a book the look-over then makes a plain Cookbook again.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPrepareEnchant(org.bukkit.event.enchantment.PrepareItemEnchantEvent event) {
        if (KitchenItems.idOf(event.getItem()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(org.bukkit.event.enchantment.EnchantItemEvent event) {
        if (KitchenItems.idOf(event.getItem()) != null) {
            event.setCancelled(true);
        }
    }

    /** An anvil, a grindstone, a smithing table (and the rest): nothing of the Kitchen is worked into anything. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareResult(com.destroystokyo.paper.event.inventory.PrepareResultEvent event) {
        for (ItemStack it : event.getInventory().getContents()) {
            if (KitchenItems.idOf(it) != null) {
                event.setResult(null);
                return;
            }
        }
    }
}
