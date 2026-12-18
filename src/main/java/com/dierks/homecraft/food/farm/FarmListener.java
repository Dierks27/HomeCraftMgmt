package com.dierks.homecraft.food.farm;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 0.63.0: the farm's events ({@link FarmService}).
 *
 * <ul>
 *   <li><b>Seeds</b> drop from broken grass and ferns, and turn up in village chests.</li>
 *   <li><b>Planting</b>: a right-click on the top of farmland with seeds. The seeds' vanilla side never plants: the item
 *   is not used on any block (no wheat from tomato seeds), and no farm item is ever placed as its base block (a lettuce is
 *   no dripleaf, a strawberry no berry bush).</li>
 *   <li><b>The plant</b>: right-click with bone meal grows it a stage; right-click when ripe picks it; left-click breaks
 *   it. Each only where the player could build; planting, bone meal and breaking not in adventure mode (picking is, as
 *   picking sweet berries is).</li>
 *   <li><b>Its farmland</b> stays farmland under it (it never dries out to dirt); trampled, broken, pushed or blown up,
 *   or with water or a block in the plant's place, the plant pops off with what breaking it gives.</li>
 *   <li><b>Its entities</b> come and go with the chunk; a leftover is swept when its chunk's entities load; each player
 *   sees the picture or the stand-in by their pack.</li>
 *   <li><b>The vanilla side</b> of the farm's items: no vanilla recipe, crafter or brewing stand takes one (a tomato is
 *   no apple for a golden apple, rice no sugar for a potion), and no villager picks one up to plant.</li>
 * </ul>
 */
public final class FarmListener implements Listener {

    /** A click on a plant is taken once in this many ticks (the client can send two for one press). */
    static final long CLICK_TICKS = 3;

    private final FarmService farm;
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public FarmListener(FarmService farm) {
        this.farm = farm;
    }

    // ---- planting -----------------------------------------------------------------------------------------------------

    /** Seeds are never used on a block the vanilla way (they would plant wheat, pumpkins, pitchers ...). */
    @EventHandler(priority = EventPriority.LOW)
    public void onSeedUse(PlayerInteractEvent e) {
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && CropItems.seedsCrop(e.getItem()) != null) {
            e.setUseItemInHand(Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) {
            return;
        }
        Block clicked = e.getClickedBlock();
        Player p = e.getPlayer();
        ItemStack item = e.getItem();
        Crop seeds = CropItems.seedsCrop(item);
        if (seeds != null) {
            if (e.useInteractedBlock() == Event.Result.DENY || e.getBlockFace() != BlockFace.UP
                    || clicked.getType() != Material.FARMLAND || !once(p)) {
                return; // another plugin said no, or not the top of farmland
            }
            EquipmentSlot hand = e.getHand() == null ? EquipmentSlot.HAND : e.getHand();
            if (farm.plant(p, clicked, seeds, hand)) {
                p.swingHand(hand);
            }
            return;
        }
        // bone meal on the farmland under a plant (a click that missed the plant itself)
        if (item != null && item.getType() == Material.BONE_MEAL && clicked.getType() == Material.FARMLAND
                && e.useInteractedBlock() != Event.Result.DENY) {
            Plant plant = farm.onSoil(clicked);
            if (plant != null && once(p)) {
                e.setUseItemInHand(Event.Result.DENY);
                feed(p, plant, e.getHand() == null ? EquipmentSlot.HAND : e.getHand());
            }
        }
    }

    /** Corn, rice and chilis are made of dyes: they never dye a sheep, a collar ... */
    @EventHandler(priority = EventPriority.LOW)
    public void onDyeEntity(PlayerInteractEntityEvent e) {
        ItemStack hand = e.getHand() == EquipmentSlot.OFF_HAND ? e.getPlayer().getInventory().getItemInOffHand()
                : e.getPlayer().getInventory().getItemInMainHand();
        if (CropItems.dyeBased(hand) && !farm.isFarmEntity(e.getRightClicked())) {
            e.setCancelled(true);
        }
    }

    /** ... or a sign's words. */
    @EventHandler(priority = EventPriority.LOW)
    public void onDyeSign(PlayerInteractEvent e) {
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null
                && Tag.ALL_SIGNS.isTagged(e.getClickedBlock().getType()) && CropItems.dyeBased(e.getItem())) {
            e.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    /** No farm item is ever placed as its vanilla block (and a block never goes where a plant stands). */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (farm.probing()) {
            return; // the farm's own question
        }
        if (CropItems.isFarmItem(e.getItemInHand()) || farm.at(e.getBlockPlaced()) != null) {
            e.setCancelled(true);
        }
    }

    // ---- the plant's hit box ------------------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEntityEvent e) {
        Entity clicked = e.getRightClicked();
        if (!(clicked instanceof Interaction) || !farm.isFarmEntity(clicked)) {
            return;
        }
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) {
            return; // one click: the main hand's event decides (the off hand's bone meal too)
        }
        Player p = e.getPlayer();
        Plant plant = farm.ofEntity(clicked);
        if (plant == null || !once(p)) {
            return;
        }
        ItemStack main = p.getInventory().getItemInMainHand();
        ItemStack off = p.getInventory().getItemInOffHand();
        EquipmentSlot meal = main.getType() == Material.BONE_MEAL ? EquipmentSlot.HAND
                : off.getType() == Material.BONE_MEAL ? EquipmentSlot.OFF_HAND : null;
        if (meal != null && !plant.ripe()) {
            feed(p, plant, meal);
            return;
        }
        if (plant.ripe() && farm.settings().rightClickHarvest() && mayTouch(p, plant)) {
            if (farm.pick(p, plant)) {
                p.swingHand(EquipmentSlot.HAND);
            }
        }
    }

    /** A left-click on a plant breaks it; nothing else ever hurts a farm entity. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onHit(EntityDamageByEntityEvent e) {
        Entity hit = e.getEntity();
        if (!farm.isFarmEntity(hit)) {
            return;
        }
        e.setCancelled(true);
        if (!(e.getDamager() instanceof Player p)) {
            return;
        }
        Plant plant = farm.ofEntity(hit);
        if (plant == null || !once(p)) {
            return;
        }
        if (FarmService.builder(p) && mayTouch(p, plant)) {
            farm.breakPlant(p, plant);
        }
    }

    private void feed(Player p, Plant plant, EquipmentSlot hand) {
        if (!FarmService.builder(p) || !mayTouch(p, plant)) {
            return;
        }
        if (farm.feed(p, plant)) {
            if (p.getGameMode() != GameMode.CREATIVE) {
                ItemStack meal = p.getInventory().getItem(hand);
                if (meal != null && meal.getType() == Material.BONE_MEAL) {
                    meal.setAmount(meal.getAmount() - 1);
                    p.getInventory().setItem(hand, meal.getAmount() <= 0 ? null : meal);
                }
            }
            p.swingHand(hand);
        }
    }

    private boolean mayTouch(Player p, Plant plant) {
        var w = Bukkit.getWorld(plant.world());
        if (w == null) {
            return false;
        }
        Block space = w.getBlockAt(plant.x(), plant.y(), plant.z());
        return farm.mayBuild(p, space, space.getRelative(0, -1, 0), p.getInventory().getItemInMainHand(),
                EquipmentSlot.HAND);
    }

    /** True at most once per {@link #CLICK_TICKS} for a player (a press can come as two events). */
    private boolean once(Player p) {
        long tick = Bukkit.getCurrentTick();
        Long last = lastClick.get(p.getUniqueId());
        if (last != null && tick - last < CLICK_TICKS && tick >= last) {
            return false;
        }
        lastClick.put(p.getUniqueId(), tick);
        if (lastClick.size() > 256) {
            lastClick.entrySet().removeIf(en -> tick - en.getValue() > 200);
        }
        return true;
    }

    // ---- the farmland and the plant's place ---------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        Material m = b.getType();
        if (m == Material.FARMLAND) {
            Plant plant = farm.onSoil(b);
            if (plant != null) {
                farm.pop(plant, "its farmland was broken");
            }
            return;
        }
        boolean tall = m == Material.TALL_GRASS || m == Material.LARGE_FERN;
        if ((tall || m == Material.SHORT_GRASS || m == Material.FERN)
                && e.getPlayer().getGameMode() != GameMode.CREATIVE
                && e.getPlayer().getInventory().getItemInMainHand().getType() != Material.SHEARS) {
            ItemStack seed = farm.grassSeed(b, tall);
            if (seed != null) {
                b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.4, 0.5), seed);
            }
        }
    }

    /** A plant keeps its farmland from drying out to dirt, as a vanilla crop does. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFade(BlockFadeEvent e) {
        if (e.getBlock().getType() == Material.FARMLAND && farm.onSoil(e.getBlock()) != null) {
            e.setCancelled(true);
        }
    }

    /**
     * No mob changes a plant's place (a farmer villager planting wheat there); falling sand or gravel landing on it pops
     * it (below), as it would a vanilla crop. Trampled farmland pops the plant.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChangeGuard(EntityChangeBlockEvent e) {
        if (!(e.getEntity() instanceof FallingBlock) && farm.at(e.getBlock()) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrample(EntityChangeBlockEvent e) {
        Block b = e.getBlock();
        if (e.getEntity() instanceof FallingBlock) {
            Plant landedOn = farm.at(b);
            if (landedOn != null) {
                farm.pop(landedOn, "a block fell on it");
            }
            return;
        }
        if (b.getType() == Material.FARMLAND && e.getTo() != Material.FARMLAND) {
            Plant plant = farm.onSoil(b);
            if (plant != null) {
                farm.pop(plant, "its farmland was trampled");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) {
        Plant plant = farm.at(e.getToBlock());
        if (plant != null) {
            farm.pop(plant, "water washed it away");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent e) {
        Plant plant = farm.at(e.getBlock());
        if (plant != null) {
            farm.pop(plant, "water washed it away");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPush(BlockPistonExtendEvent e) {
        pushed(e.getBlocks(), e.getDirection());
        Plant plant = farm.at(e.getBlock().getRelative(e.getDirection()));
        if (plant != null) {
            farm.pop(plant, "a piston pushed into it");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPull(BlockPistonRetractEvent e) {
        pushed(e.getBlocks(), e.getDirection());
    }

    private void pushed(List<Block> blocks, BlockFace dir) {
        for (Block b : blocks) {
            Plant onIt = b.getType() == Material.FARMLAND ? farm.onSoil(b) : null;
            if (onIt != null) {
                farm.pop(onIt, "its farmland was pushed");
            }
            Plant into = farm.at(b.getRelative(dir));
            if (into != null) {
                farm.pop(into, "a block was pushed into it");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        exploded(e.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        exploded(e.blockList());
    }

    private void exploded(List<Block> blocks) {
        for (Block b : blocks) {
            Plant plant = b.getType() == Material.FARMLAND ? farm.onSoil(b) : farm.at(b);
            if (plant != null) {
                farm.pop(plant, "it was blown up");
            }
        }
    }

    // ---- chunks and views ---------------------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent e) {
        farm.chunkLoaded(e.getWorld(), e.getChunk().getX(), e.getChunk().getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent e) {
        farm.chunkUnloaded(e.getWorld(), e.getChunk().getX(), e.getChunk().getZ());
    }

    /** A farm entity that loads from the chunk is always a leftover (they are never saved): it goes. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        int n = farm.sweep(e.getEntities());
        if (n > 0) {
            Bukkit.getLogger().fine("Farm: swept " + n + " leftover plant entities.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        farm.setViews(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        farm.setViews(e.getPlayer());
    }

    /** Their pack's answer: the plants' pictures (loaded) or the stand-ins, looked at a tick later. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPack(PlayerResourcePackStatusEvent e) {
        PlayerResourcePackStatusEvent.Status s = e.getStatus();
        if (s == PlayerResourcePackStatusEvent.Status.ACCEPTED || s == PlayerResourcePackStatusEvent.Status.DOWNLOADED) {
            return;
        }
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(farm.plugin(), () -> farm.setViews(p));
    }

    // ---- finding seeds in chests --------------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLoot(LootGenerateEvent e) {
        if (e.getLootTable() == null || e.getWorld() == null) {
            return;
        }
        ItemStack seeds = farm.chestSeeds(e.getWorld(), e.getLootTable().getKey().toString());
        if (seeds != null) {
            e.getLoot().add(seeds);
        }
    }

    // ---- the vanilla side of the farm's items -------------------------------------------------------------------------

    /** No vanilla recipe takes a farm item (a tomato is no beetroot for soup, rice no white dye for a bed). */
    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(PrepareItemCraftEvent e) {
        if (vanilla(e.getRecipe()) && holdsFarmItem(e.getInventory().getMatrix())) {
            e.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent e) {
        if (vanilla(e.getRecipe()) && e.getBlock().getState() instanceof org.bukkit.block.Crafter c
                && holdsFarmItem(c.getInventory().getContents())) {
            e.setCancelled(true);
        }
    }

    /** No brewing stand takes one (a strawberry is no nether wart for an awkward potion). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBrew(BrewEvent e) {
        if (CropItems.isFarmItem(e.getContents().getIngredient())) {
            e.setCancelled(true);
        }
    }

    /** No villager picks one up (a farmer would plant vanilla wheat from tomato seeds). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Villager && CropItems.isFarmItem(e.getItem().getItemStack())) {
            e.setCancelled(true);
        }
    }

    private static boolean vanilla(Recipe r) {
        return r instanceof Keyed k && "minecraft".equals(k.getKey().getNamespace());
    }

    private static boolean holdsFarmItem(ItemStack[] items) {
        if (items == null) {
            return false;
        }
        for (ItemStack it : items) {
            if (CropItems.isFarmItem(it)) {
                return true;
            }
        }
        return false;
    }
}
