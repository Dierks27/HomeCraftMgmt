package com.dierks.homecraft.wand;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.CookbookItem;
import com.dierks.homecraft.gui.wand.SpellWheelMenu;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.wand.Spell.Quest;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.SheepDyeWoolEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Set;

/**
 * The Magic Wand's events: the clicks that cast, the gestures that choose, the things a quest counts, and the guards
 * that keep a spell harmless and its changes undone.
 *
 * <p><b>Casting</b> ({@link #onUse}, {@link #onUseEntity}): a right-click with the wand in the main hand, in the air,
 * at a block or at an animal. The click is cancelled, so the wand is never put on a shelf, into a decorated pot or an
 * item frame; a block that answers a tap itself (a chest, a door, one of HCM's blocks, a head) still does and nothing
 * is cast ({@link WandRules#click}). In an HCM game, or with the wand switched off, none of this happens: the event is
 * not touched at all, and the games' own guard decides.
 *
 * <p><b>Choosing</b>: swapping hands (F) with the wand in the main hand opens the spell wheel and the swap is
 * refused; sneaking and turning the hotbar dials through the spells. A Bedrock player has no swap key, so for them a
 * sneaking click opens the wheel.
 *
 * <p>Every handler here is a tag check or a map lookup for a player without a wand, and nothing runs on a timer.
 */
public final class WandListener implements Listener {

    /** The tall flowers a quest counts as picked, with every small one ({@code Tag.SMALL_FLOWERS}). */
    static final Set<Material> TALL_FLOWERS = Set.of(Material.SUNFLOWER, Material.LILAC, Material.ROSE_BUSH,
            Material.PEONY, Material.PINK_PETALS, Material.WILDFLOWERS);

    private final HomeCraftManagement plugin;
    private final WandService wand;

    public WandListener(HomeCraftManagement plugin, WandService wand) {
        this.plugin = plugin;
        this.wand = wand;
    }

    private static ItemStack inHand(Player p, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand()
                : p.getInventory().getItemInMainHand();
    }

    /** The wand is a stick here: switched off, or an HCM game's business. */
    private boolean idle(Player p) {
        return !wand.settings().enabled() || wand.inGame(p);
    }

    // ---- casting -----------------------------------------------------------------------------------------------------

    /** Whether a tap on {@code block} is the block's own business (a screen, a door, a switch, a head of HCM's). */
    static boolean answersTap(Material block) {
        if (block == null) {
            return false;
        }
        String n = block.name().toUpperCase(Locale.ROOT);
        if (n.endsWith("_HEAD") || n.endsWith("_SKULL")) {
            return true; // a grave, a wild Mini, a placed trophy: theirs to answer
        }
        return !CookbookItem.opens(true, false, block, false, false);
    }

    // Not ignoreCancelled: Bukkit marks a right-click on the air as cancelled from the start (as the Cookbook's).
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!WandItem.is(event.getItem()) || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        Player p = event.getPlayer();
        if (idle(p)) {
            return;
        }
        Block clicked = action == Action.RIGHT_CLICK_BLOCK ? event.getClickedBlock() : null;
        boolean hcmBlock = clicked != null && plugin.blockService().at(clicked.getLocation()).isPresent();
        WandRules.Click click = WandRules.click(true, event.getHand() == EquipmentSlot.HAND, clicked != null,
                clicked != null && answersTap(clicked.getType()), p.isSneaking(), hcmBlock);
        if (click != WandRules.Click.CAST) {
            return; // the off hand's echo of the click, or the block's own tap
        }
        event.setCancelled(true); // never shelved, never potted, never used on the block
        event.setUseItemInHand(Event.Result.DENY);
        if (p.isSneaking() && Bedrock.is(p)) {
            SpellWheelMenu.open(plugin, p); // Bedrock has no swap-hands key
            return;
        }
        wand.cast(p, null);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUseEntity(PlayerInteractEntityEvent event) {
        Player p = event.getPlayer();
        if (!WandItem.is(inHand(p, event.getHand())) || idle(p)) {
            return;
        }
        Entity clicked = event.getRightClicked();
        if (clicked instanceof ItemFrame || clicked instanceof Allay) {
            event.setCancelled(true); // either would take the wand
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (clicked instanceof AbstractVillager || (clicked instanceof Vehicle && !(clicked instanceof Animals))) {
            return; // a trade, a boat, a minecart: theirs
        }
        wand.cast(p, clicked);
    }

    /** A wand is never put on an armour stand. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (WandItem.is(event.getPlayerItem())) {
            event.setCancelled(true);
        }
    }

    // ---- choosing ----------------------------------------------------------------------------------------------------

    /** Swap hands with the wand in the main hand: the spell wheel, and the wand stays where it is. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        // what would go to the off hand is what the main hand holds now
        if (!WandItem.is(event.getOffHandItem())) {
            return;
        }
        Player p = event.getPlayer();
        if (wand.refusal(p) != null) {
            return; // off, a game, another world: an ordinary swap (a game's guard has its own say)
        }
        event.setCancelled(true);
        SpellWheelMenu.open(plugin, p);
    }

    /** Sneak and turn the hotbar with the wand in hand: the spell dial. Otherwise, a wand just selected gets its look. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        Player p = event.getPlayer();
        if (p.isSneaking() && wand.settings().sneakScroll()
                && WandItem.is(p.getInventory().getItem(event.getPreviousSlot())) && wand.refusal(p) == null) {
            int dir = WandRules.scroll(event.getPreviousSlot(), event.getNewSlot());
            if (dir != 0) {
                event.setCancelled(true);
                wand.dial(p, dir);
                return;
            }
        }
        if (WandItem.is(p.getInventory().getItem(event.getNewSlot()))) {
            wand.settleSoon(p);
        }
    }

    // ---- coming, going, and the wand's look --------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        wand.unlockFor(p);
        WandEffects.unscale(p);
        if (wand.holds(p)) {
            wand.book(p);
            wand.settle(p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        wand.left(event.getPlayer());
    }

    /** Another world: nobody takes a size along (a game's world least of all). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent event) {
        wand.effects().unsize(event.getPlayer());
    }

    /**
     * The wand stays with its witch through a death: it is taken out of what falls (or goes to a grave) and handed
     * back with the respawn, the way a prize is. A death that keeps the inventory keeps it anyway.
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDeathKeepWand(PlayerDeathEvent event) {
        if (event.getKeepInventory()) {
            return;
        }
        java.util.Iterator<ItemStack> drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack drop = drops.next();
            if (WandItem.is(drop)) {
                drops.remove();
                event.getItemsToKeep().add(drop);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        wand.effects().unsize(event.getPlayer());
        wand.effects().forget(event.getPlayer().getUniqueId());
    }

    /** Their pack loaded (the wand gets its picture) or won't (back to the stick): a tick later. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPack(PlayerResourcePackStatusEvent event) {
        PlayerResourcePackStatusEvent.Status s = event.getStatus();
        if (s == PlayerResourcePackStatusEvent.Status.ACCEPTED || s == PlayerResourcePackStatusEvent.Status.DOWNLOADED) {
            return;
        }
        if (wand.holds(event.getPlayer())) {
            wand.settleSoon(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && WandItem.is(event.getItem().getItemStack())) {
            wand.book(p);
            wand.settleSoon(p);
        }
    }

    /** A screen closed (a chest, the inventory): a wand that came out of it gets its holder's look. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player p && wand.holds(p)) {
            wand.book(p);
            wand.settle(p);
        }
    }

    /** A wand on the ground: nothing burns it or blows it up, and everyone sees the same wand. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        Item item = event.getEntity();
        if (!WandItem.is(item.getItemStack())) {
            return;
        }
        item.setInvulnerable(true);
        ItemStack fixed = WandItem.settled(item.getItemStack(), null, wand.pictured());
        if (fixed != null) {
            item.setItemStack(fixed);
        }
    }

    /** The recipe's result is the crafter's own wand: their look, their spell. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (!wand.isRecipe(event.getRecipe()) || event.getInventory().getResult() == null) {
            return;
        }
        if (event.getView().getPlayer() instanceof Player p) {
            event.getInventory().setResult(wand.wandFor(p));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (wand.isRecipe(event.getRecipe()) && event.getWhoClicked() instanceof Player p) {
            wand.book(p);
            wand.settleSoon(p);
        }
    }

    // ---- nothing hurts -----------------------------------------------------------------------------------------------

    /** A float's landing is soft; nothing the wand made tiny or giant is squeezed by a wall. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FALL) {
            if (event.getEntity() instanceof Player p
                    && wand.effects().landsSoftly(p.getUniqueId(), System.currentTimeMillis())) {
                event.setCancelled(true);
            }
        } else if ((cause == EntityDamageEvent.DamageCause.SUFFOCATION
                || cause == EntityDamageEvent.DamageCause.CRAMMING) && WandEffects.scaled(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    // ---- a rainbow sheep is its own colour to everything that asks ---------------------------------------------------

    /**
     * Shears take the sheep's own wool. The game has picked the wool before anybody is asked (the colour the sheep
     * happened to show), so the sheep goes back to its own colour and the wool among the drops is made that colour.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShear(PlayerShearEntityEvent event) {
        if (wand.effects().rainbow(event.getEntity())) {
            wand.effects().endRainbow(event.getEntity());
            event.setDrops(ownWool(event.getEntity(), event.getDrops()));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDispenserShear(BlockShearEntityEvent event) {
        if (wand.effects().rainbow(event.getEntity())) {
            wand.effects().endRainbow(event.getEntity());
            event.setDrops(ownWool(event.getEntity(), event.getDrops()));
        }
    }

    /** {@code drops} with every wool in {@code sheep}'s own colour (it has just been given back). */
    private static java.util.List<ItemStack> ownWool(org.bukkit.entity.Entity sheep, java.util.List<ItemStack> drops) {
        if (!(sheep instanceof org.bukkit.entity.Sheep s) || s.getColor() == null || drops == null) {
            return drops;
        }
        java.util.List<ItemStack> out = new java.util.ArrayList<>(drops.size());
        for (ItemStack drop : drops) {
            ItemStack d = drop;
            if (drop != null) {
                String own = WandRules.ownWool(drop.getType().name(), s.getColor());
                Material wool = own.equals(drop.getType().name()) ? null : Material.getMaterial(own);
                if (wool != null) {
                    d = drop.withType(wool);
                }
            }
            out.add(d);
        }
        return out;
    }

    /** A dye on a rainbow sheep is the sheep's own colour from then on. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDye(SheepDyeWoolEvent event) {
        if (wand.effects().rainbow(event.getEntity())) {
            wand.effects().dyed(event.getEntity(), event.getColor());
        }
    }

    /** Fed: a quest counts it; and a rainbow sheep is its own colour before a lamb takes after it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFeed(EntityEnterLoveModeEvent event) {
        if (wand.effects().rainbow(event.getEntity())) {
            wand.effects().endRainbow(event.getEntity());
        }
        if (event.getHumanEntity() instanceof Player p) {
            wand.count(p, Quest.Kind.FEED, null, 1);
        }
    }

    /** A rainbow sheep that dies drops its own wool. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Sheep sheep) || !wand.effects().rainbow(sheep)) {
            return;
        }
        DyeColor own = WandEffects.ownColour(sheep);
        wand.effects().endRainbow(sheep);
        if (own == null) {
            return;
        }
        Material wool = Material.matchMaterial(own.name() + "_WOOL");
        if (wool == null) {
            return;
        }
        for (ItemStack drop : event.getDrops()) {
            if (drop != null && Tag.WOOL.isTagged(drop.getType()) && drop.getType() != wool) {
                drop.setType(wool);
            }
        }
    }

    // ---- chunks ------------------------------------------------------------------------------------------------------

    /** A chunk's entities load: a leftover of a spell goes, a sheep still carrying its own colour gets it back. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        wand.effects().sweep(event.getEntities());
    }

    /** A chunk's entities unload: a rainbow sheep and a sized animal go to sleep as themselves. */
    @EventHandler
    public void onEntitiesUnload(EntitiesUnloadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof Sheep && wand.effects().rainbow(e)) {
                wand.effects().endRainbow(e);
            }
            if (e instanceof LivingEntity l && !(e instanceof Player) && wand.effects().sizeOf(e) != null) {
                wand.effects().unsize(l);
            }
        }
    }

    // ---- what a quest counts -----------------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJump(PlayerJumpEvent event) {
        if (wand.learning(event.getPlayer())) {
            wand.count(event.getPlayer(), Quest.Kind.JUMP, null, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPick(BlockBreakEvent event) {
        if (!wand.learning(event.getPlayer())) {
            return;
        }
        Material m = event.getBlock().getType();
        if (Tag.SMALL_FLOWERS.isTagged(m) || TALL_FLOWERS.contains(m)) {
            wand.count(event.getPlayer(), Quest.Kind.PICK_FLOWER, null, 1);
        }
    }
}
