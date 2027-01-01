package com.dierks.homecraft.wand;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.farm.FarmService;
import com.dierks.homecraft.food.farm.Plant;
import com.dierks.homecraft.gui.wand.SpellWheelMenu;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.wand.Spell.Quest;
import com.dierks.homecraft.wand.WandTaps.Clicked;
import com.dierks.homecraft.wand.WandTaps.EntityTap;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.type.CaveVinesPlant;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.Steerable;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.SheepDyeWoolEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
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
import org.bukkit.inventory.PlayerInventory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The Magic Wand's events: the clicks that cast, the gestures that choose, the things a quest counts, and the guards
 * that keep a spell harmless, its changes undone and the wand itself from ever being lost.
 *
 * <p><b>Casting</b> ({@link #onUse}, {@link #onUseEntity}): a right-click with the wand in the main hand, in the air,
 * at a block or at an animal. Whose click it is, is {@link WandTaps}: if the thing clicked has a use of its own (a
 * chest, a berry bush with berries, cake, a ripe plant of the farm, her dog, her horse), that use happens and nothing
 * is cast; anything else is a cast, and a cast cancels the click, so the wand is never put on a shelf, into a
 * decorated pot or an item frame, not even while the wand rests after a spell and nothing can be cast. A press the
 * thing answered stays the thing's for as long as the button is down ({@link WandRules#samePress}): the berries come
 * off the bush, and the click after it does not cast at the bare bush. In an HCM game, or with the wand switched off,
 * none of this happens: the event is not touched at all, and the games' own guard decides.
 *
 * <p><b>Choosing</b>: swapping hands (F) with the wand in the main hand opens the spell wheel and the swap is
 * refused; sneaking and turning the hotbar dials through the spells. A Bedrock player has no swap key, so for them a
 * sneaking click opens the wheel.
 *
 * <p><b>The wand on the ground</b> ({@link WandService#guardOnGround}) never despawns, is never burnt, pricked or
 * blown up, and is picked up by nothing but a player: not a mob, not a hopper. Through a death it is handed back with
 * the respawn, from wherever it was (her things, her cursor, a crafting grid).
 *
 * <p>Every handler here is a tag check or a map lookup for a player without a wand, and nothing runs on a timer.
 */
public final class WandListener implements Listener {

    /** The tall flowers a quest counts as picked, with every small one ({@code Tag.SMALL_FLOWERS}). */
    static final Set<Material> TALL_FLOWERS = Set.of(Material.SUNFLOWER, Material.LILAC, Material.ROSE_BUSH,
            Material.PEONY, Material.PINK_PETALS, Material.WILDFLOWERS);

    /** The chest-like screens whose wands get the opener's look (as the Kitchen's foods do). */
    private static final Set<InventoryType> STORAGE = Set.of(InventoryType.CHEST, InventoryType.ENDER_CHEST,
            InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.HOPPER, InventoryType.DISPENSER,
            InventoryType.DROPPER);

    private final HomeCraftManagement plugin;
    private final WandService wand;
    /** When something other than the wand last answered each player's click (ms), or the same press went on. */
    private final Map<UUID, Long> answered = new HashMap<>();
    /** The click on an entity being handled, and what the entity was before anybody acted on it ({@link #onAskEntity}). */
    private PlayerInteractEntityEvent asked;
    private Clicked askedWhat;

    public WandListener(HomeCraftManagement plugin, WandService wand) {
        this.plugin = plugin;
        this.wand = wand;
    }

    private static ItemStack inHand(Player p, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand()
                : p.getInventory().getItemInMainHand();
    }

    /** The wand is just an item here: switched off, an HCM game's business, or its holder lies in the snow. */
    private boolean idle(Player p) {
        return !wand.settings().enabled() || wand.inGame(p) || plugin.angels() != null && plugin.angels().lies(p);
    }

    /** Something else answered {@code p}'s click: the rest of this press isn't the wand's either. */
    private void answered(Player p) {
        answered.put(p.getUniqueId(), System.currentTimeMillis());
    }

    /** Whether {@code p}'s click is still the press something else answered; if so, the press goes on from here. */
    private boolean stillPressed(Player p) {
        if (!WandRules.samePress(answered.get(p.getUniqueId()), System.currentTimeMillis())) {
            return false;
        }
        answered(p);
        return true;
    }

    // ---- casting -----------------------------------------------------------------------------------------------------

    /**
     * Whether a tap on {@code block} is the block's own business ({@link WandTaps#answers}): the game's own word on
     * whether it answers a right-click, and for the few that answer only some of the time, whether they do now.
     * ({@code isInteractable} is marked deprecated only because it can't see a block's state, the berries on a bush;
     * that is exactly what {@link WandTaps#when} adds. The prize items ask the same question the same way.)
     */
    @SuppressWarnings("deprecation")
    private static boolean answersTap(Player p, Block block, ItemStack held) {
        Material type = block.getType();
        String name = type.name();
        if (type == Material.JUKEBOX && held != null && held.hasData(DataComponentTypes.JUKEBOX_PLAYABLE)) {
            return false; // a wand that somehow still plays would be taken as a disc: never
        }
        boolean interactable;
        try {
            interactable = type.isInteractable();
        } catch (RuntimeException e) {
            interactable = true; // can't tell: the block's own business, and the wand does nothing
        }
        boolean ready = switch (WandTaps.when(name)) {
            case ALWAYS -> true;
            case RIPE -> ripe(block.getBlockData());
            case FULL -> block.getBlockData() instanceof Levelled l && l.getLevel() >= l.getMaximumLevel();
            case LEADING -> leading(p);
        };
        return WandTaps.answers(name, interactable, ready);
    }

    /** Berries to pick: a sweet berry bush from its third stage, glow berry vines that carry some. */
    private static boolean ripe(BlockData data) {
        if (data instanceof CaveVinesPlant vines) {
            return vines.hasBerries();
        }
        return data instanceof Ageable age && age.getAge() >= 2;
    }

    /** Whether {@code p} has an animal on a lead (then a fence ties it). */
    private static boolean leading(Player p) {
        try {
            for (Entity e : p.getNearbyEntities(10, 10, 10)) {
                if (e instanceof LivingEntity l && l.isLeashed() && p.equals(l.getLeashHolder())) {
                    return true;
                }
            }
        } catch (RuntimeException ignored) {
            // nobody
        }
        return false;
    }

    // Not ignoreCancelled: Bukkit marks a right-click on the air as cancelled from the start (as the Cookbook's).
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!WandItem.is(event.getItem())) {
            return;
        }
        Player p = event.getPlayer();
        if (idle(p)) {
            return;
        }
        wand.clicks(p);
        // The server says so itself while the wand rests after a spell, and still offers the block the click: so this
        // only means "no cast", never "nothing to do" (a pot would swallow the wand, a charged anchor blow up).
        boolean denied = event.useItemInHand() == Event.Result.DENY;
        Block clicked = action == Action.RIGHT_CLICK_BLOCK ? event.getClickedBlock() : null;
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            offHand(p, event, clicked, denied);
            return;
        }
        boolean hcmBlock = clicked != null && plugin.blockService().at(clicked.getLocation()).isPresent();
        WandRules.Click click = WandRules.click(true, true, clicked != null,
                clicked != null && answersTap(p, clicked, event.getItem()), p.isSneaking(), hcmBlock);
        if (click != WandRules.Click.CAST) {
            answered(p);
            return; // the block's own tap
        }
        if (plugin.angels() != null && plugin.angels().wand(p, clicked)) { // in the snow it made itself: a snow angel
            event.setCancelled(true);
            answered(p);
            return;
        }
        WandRules.Press press = WandRules.press(click, denied, stillPressed(p));
        event.setCancelled(true); // never shelved, never potted, never used on the block
        event.setUseItemInHand(Event.Result.DENY);
        if (press != WandRules.Press.CAST) {
            return; // resting, or the button is still down from picking the berries
        }
        if (p.isSneaking() && Bedrock.is(p)) {
            SpellWheelMenu.open(plugin, p); // Bedrock has no swap-hands key
            return;
        }
        wand.cast(p, null);
    }

    /**
     * A click with a wand that sits in the off hand, where it doesn't cast. It is never silently dead: with an empty
     * main hand it moves over, ready for the next click; with something else there she gets the soft puff.
     */
    private void offHand(Player p, PlayerInteractEvent event, Block clicked, boolean denied) {
        if (clicked != null && WandTaps.takes(clicked.getType().name())) {
            event.setCancelled(true); // not into a pot or onto a shelf from this hand either
        }
        if (denied) {
            return;
        }
        PlayerInventory inv = p.getInventory();
        ItemStack main = inv.getItemInMainHand();
        switch (WandRules.offHand(main.getType().isAir(), WandItem.is(main))) {
            case TO_MAIN -> {
                event.setCancelled(true);
                ItemStack off = inv.getItemInOffHand();
                if (WandItem.is(off)) {
                    inv.setItemInOffHand(null);
                    inv.setItemInMainHand(off);
                    p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, 1.4f);
                    wand.settleSoon(p);
                }
            }
            case HINT -> wand.hint(p);
            case NOTHING -> {
                // the main hand's wand has answered this click
            }
        }
    }

    /** What {@code clicked} is, as far as a click with the wand goes ({@link WandTaps.Clicked}). */
    private Clicked what(Player p, Entity clicked) {
        if (clicked instanceof Interaction) {
            Plant plant = plantAt(clicked);
            if (plant == null) {
                return Clicked.CLICK_BOX;
            }
            FarmService farm = plugin.farm();
            return plant.ripe() && farm != null && farm.settings().rightClickHarvest() ? Clicked.PLANT_RIPE
                    : Clicked.PLANT_GROWING;
        }
        if (clicked instanceof ItemFrame frame) {
            return frame.getItem().getType().isAir() ? Clicked.TAKER : Clicked.FRAME_FULL;
        }
        if (clicked instanceof Allay) {
            return Clicked.TAKER;
        }
        if (clicked instanceof AbstractVillager) {
            return Clicked.TRADER;
        }
        if (clicked instanceof Vehicle && !(clicked instanceof Animals)) {
            return Clicked.VEHICLE;
        }
        if (clicked instanceof LivingEntity l && l.isLeashed() && p.equals(l.getLeashHolder())) {
            return Clicked.LEASHED;
        }
        if (clicked instanceof Animals animal) {
            boolean free = animal.isAdult() && animal.getPassengers().isEmpty();
            if (animal instanceof Steerable pig) {
                if (free && pig.hasSaddle()) {
                    return Clicked.RIDE;
                }
            } else if (animal instanceof Vehicle && free) {
                return Clicked.RIDE; // a horse, a donkey, a camel: she gets on (or it shakes her off)
            }
            if (animal instanceof Sittable && animal instanceof Tameable pet && pet.isTamed()
                    && p.getUniqueId().equals(pet.getOwnerUniqueId())) {
                return Clicked.PET;
            }
        }
        return Clicked.OTHER;
    }

    /** The farm's plant whose click box {@code box} is, or null. */
    private Plant plantAt(Entity box) {
        FarmService farm = plugin.farm();
        if (farm == null) {
            return null;
        }
        try {
            Location at = box.getLocation();
            return farm.plant(new Plant.Pos(at.getWorld().getName(), at.getBlockX(), at.getBlockY(), at.getBlockZ()));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * First of all, before anybody acts on the click: what is it she clicked on? The farm picks a ripe plant in this
     * very event, at the same priority as {@link #onUseEntity} and ahead of it, and the plant is a growing one again by
     * the time the wand is asked; so the answer is kept from here, and one click never picks and casts.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAskEntity(PlayerInteractEntityEvent event) {
        asked = null;
        askedWhat = null;
        Player p = event.getPlayer();
        if (!WandItem.is(inHand(p, event.getHand())) || idle(p)) {
            return;
        }
        askedWhat = whatOrNull(p, event.getRightClicked());
        asked = event;
    }

    /** {@link #what}, or null when it can't be told. */
    private Clicked whatOrNull(Player p, Entity clicked) {
        try {
            return what(p, clicked);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUseEntity(PlayerInteractEntityEvent event) {
        boolean known = asked == event;
        Clicked before = askedWhat;
        asked = null;
        askedWhat = null;
        Player p = event.getPlayer();
        if (!WandItem.is(inHand(p, event.getHand())) || idle(p)) {
            return;
        }
        wand.clicks(p);
        Entity clicked = event.getRightClicked();
        Clicked what = known ? before : whatOrNull(p, clicked);
        EntityTap tap = what == null ? EntityTap.THEIRS : WandTaps.entity(what); // can't tell: its own business
        if (tap == EntityTap.THEIRS && what != null && DanceRules.takesClick(what, true, true, p.isSneaking())
                && (wand.dances(p, clicked) || wand.washes(p, clicked))) {
            tap = EntityTap.GUARD_AND_CAST; // Dance is for her horse and her dog as well, and a bath
        }
        if (tap == EntityTap.GUARD_AND_CAST) {
            event.setCancelled(true); // it would take the wand, from either hand
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (tap == EntityTap.THEIRS) {
            answered(p);
            return;
        }
        if (stillPressed(p)) {
            return; // the finger that picked the plant is still on the button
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

    /**
     * Swap hands with the wand in the main hand: the spell wheel, and the wand stays where it is. Where the wand
     * isn't hers to use (another world) nothing opens, but it still stays in her hand: in the off hand it would be
     * dead weight ({@link WandRules#swap}). Swapping a wand back from the off hand is an ordinary swap.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        // what would go to the off hand is what the main hand holds now
        if (!WandItem.is(event.getOffHandItem())) {
            if (WandItem.is(event.getMainHandItem())) {
                wand.settleSoon(event.getPlayer()); // coming back to the main hand
            }
            return;
        }
        Player p = event.getPlayer();
        switch (WandRules.swap(wand.settings().enabled(), wand.inGame(p), wand.refusal(p) == null)) {
            case WHEEL -> {
                event.setCancelled(true);
                SpellWheelMenu.open(plugin, p);
            }
            case STAY -> {
                event.setCancelled(true);
                wand.hint(p);
            }
            case NONE -> {
                // off, or a game: an ordinary swap (a game's guard has its own say)
            }
        }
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
            // a number key to a slot further off: she is choosing that slot, and gets it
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
            // a new spell of theirs, once the world stands around them and their pack is there
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline()) {
                    wand.surprise(p);
                }
            }, 160L);
        }
    }

    /** A wand on the cursor goes back into her things before the game throws it down; then the book is put away. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        wand.cursorBack(event.getPlayer());
        wand.left(event.getPlayer());
        answered.remove(event.getPlayer().getUniqueId());
    }

    /** Another world: nobody takes a size along (a game's world least of all). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent event) {
        wand.effects().unsize(event.getPlayer());
    }

    /**
     * The wand stays with its witch through a death: it is taken out of what falls (or goes to a grave) and handed
     * back with the respawn, the way a prize is. That goes for a wand on her cursor or in a crafting grid too, which
     * the game would otherwise throw on the ground where she died whatever the death keeps. A death that keeps the
     * inventory keeps the rest anyway.
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDeathKeepWand(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        for (ItemStack loose : wand.takeLoose(p)) {
            if (!event.getKeepInventory()) {
                event.getItemsToKeep().add(loose);
            } else if (!p.getInventory().addItem(loose).isEmpty()) {
                p.getWorld().dropItem(p.getLocation(), loose); // no free slot: at her feet, where it lies safe
            }
        }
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

    /** Their pack loaded (the wand gets its picture) or won't (back to the plain look): a tick later. */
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

    /**
     * A screen closing (a chest, the inventory, also at a quit): a wand still on the cursor goes back into her things
     * first, and a wand that came out of the screen gets its holder's look.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) {
            return;
        }
        wand.cursorBack(p);
        if (wand.holds(p)) {
            wand.book(p);
            wand.settle(p);
        }
    }

    /** A chest opened: a wand in it gets the opener's look (never a pack picture for eyes that can't draw it). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player p && STORAGE.contains(event.getInventory().getType())) {
            wand.settle(event.getInventory(), p);
        }
    }

    // ---- the wand on the ground ----------------------------------------------------------------------------------------

    /** A wand lands on the ground (Q, a full inventory, a closed screen): from now on nothing can take it but a player. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        wand.guardOnGround(event.getEntity());
    }

    /** A wand never despawns (one dropped under an earlier build has no unlimited lifetime yet: it gets it now). */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onDespawn(ItemDespawnEvent event) {
        if (WandItem.is(event.getEntity().getItemStack())) {
            event.setCancelled(true);
            wand.guardOnGround(event.getEntity());
        }
    }

    /** No mob picks a wand up: not a zombie, a fox, an allay or a villager. Only a player does. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMobPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player) && WandItem.is(event.getItem().getItemStack())) {
            event.setCancelled(true);
        }
    }

    /** No hopper or hopper minecart takes a wand from the ground. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopper(InventoryPickupItemEvent event) {
        if (WandItem.is(event.getItem().getItemStack())) {
            event.setCancelled(true);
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

    /**
     * A float's landing is soft. Nothing the wand made tiny or giant is squeezed by a wall or a crowd, and a tiny one
     * doesn't drown in water that is shallow for its own size. Nothing burns, pricks or blows up a wand on the ground
     * (the void can't be helped).
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        EntityDamageEvent.DamageCause cause = event.getCause();
        Entity hurt = event.getEntity();
        if (hurt instanceof Item item) {
            if (cause != EntityDamageEvent.DamageCause.VOID && WandItem.is(item.getItemStack())) {
                event.setCancelled(true);
            }
            return;
        }
        if (cause == EntityDamageEvent.DamageCause.FALL) {
            if (hurt instanceof Player p && wand.effects().landsSoftly(p.getUniqueId(), System.currentTimeMillis())) {
                event.setCancelled(true);
            }
        } else if (cause == EntityDamageEvent.DamageCause.SUFFOCATION
                || cause == EntityDamageEvent.DamageCause.CRAMMING) {
            if (WandEffects.scaled(hurt)) {
                event.setCancelled(true);
            }
        } else if (cause == EntityDamageEvent.DamageCause.DROWNING && hurt instanceof LivingEntity l
                && wand.effects().shallowForOwnSize(l)) {
            event.setCancelled(true);
            l.setRemainingAir(l.getMaximumAir()); // a fresh breath, as its own head would have above the water
        }
    }

    /**
     * Nobody rides an animal the wand resized: getting on gives it its own size back first (a rider on a giant horse
     * would have their head in the ceiling). Where a tiny one has no room to grow, it can't be ridden yet.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (event.getMount() instanceof LivingEntity mount && !(mount instanceof Player) && WandEffects.scaled(mount)
                && !wand.effects().ownSizeFor(mount)) {
            event.setCancelled(true);
        }
    }

    /** A resized animal that turns into another (a sheared mooshroom) takes its size along, so it still fits. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (!(event.getEntity() instanceof LivingEntity from) || from instanceof Player || !WandEffects.scaled(from)) {
            return;
        }
        for (Entity to : event.getTransformedEntities()) {
            if (to instanceof LivingEntity l) {
                wand.effects().carry(from, l);
            }
        }
    }

    // ---- a hop tramples nothing ----------------------------------------------------------------------------------------

    /**
     * An animal coming down from a Happy Hop tramples nothing: not farmland (and so not the crop or the Kitchen's
     * plant on it), not turtle eggs. The animals that hop are kept off such ground in the first place
     * ({@link WandRules#hops}); this is for the one that drifts. The game asks here before it changes the block.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHopLanding(EntityInteractEvent event) {
        if (wand.effects().hopping(event.getEntity()) && WandRules.fragile(event.getBlock().getType().name())) {
            event.setCancelled(true);
        }
    }

    /** And whatever block a hopping animal would change in those few seconds stays as it is. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHopChange(EntityChangeBlockEvent event) {
        if (wand.effects().hopping(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    // ---- a dance ends before anything else happens to the animal ------------------------------------------------------

    /** Hit, burnt, out of breath: it has its wits about it again at once, and does what it would do. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurtDancer(EntityDamageEvent event) {
        wand.effects().floor().end(event.getEntity(), false);
    }

    /** And nobody is ever hurt by a dance (a pufferfish that puffs itself up to the beat). */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHurtByDancer(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        if (wand.effects().floor().dances(event.getDamager())) {
            event.setCancelled(true);
        }
    }

    /** A pufferfish loses its puff by its own clock, in the middle of a move: while it dances the music says when. */
    @EventHandler(ignoreCancelled = true)
    public void onPuffDancer(io.papermc.paper.event.entity.PufferFishStateChangeEvent event) {
        if (wand.effects().floor().dances(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    /** Somebody gets on it, or it gets into a boat or a minecart. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMountDancer(EntityMountEvent event) {
        wand.effects().floor().end(event.getMount(), true);
        wand.effects().floor().end(event.getEntity(), true);
    }

    /**
     * Its owner tells it to sit (or to get up) without the wand: that is what it does, from how it was before. Somebody
     * feeds it: it eats.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTellDancer(PlayerInteractEntityEvent event) {
        Entity e = event.getRightClicked();
        if (!wand.effects().floor().dances(e)) {
            return;
        }
        Player p = event.getPlayer();
        if (event.getHand() == EquipmentSlot.OFF_HAND && WandItem.is(inHand(p, EquipmentSlot.HAND))) {
            event.setCancelled(true); // the other hand's half of a click with the wand: no wheat into a dancing cow
            return;
        }
        ItemStack held = inHand(p, event.getHand());
        boolean told = e instanceof Tameable pet && pet.isTamed() && p.getUniqueId().equals(pet.getOwnerUniqueId());
        boolean fed = !held.isEmpty() && e instanceof org.bukkit.entity.Animals a && a.isBreedItem(held);
        if (told || fed) {
            wand.effects().floor().end(e, true);
        }
    }

    /** The world is saved: nobody goes into it with a sleeping mind. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSaveDancers(org.bukkit.event.world.WorldSaveEvent event) {
        wand.effects().floor().forSaving(event.getWorld());
    }

    /** Into a bucket it goes as itself. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketDancer(org.bukkit.event.player.PlayerBucketEntityEvent event) {
        wand.effects().floor().end(event.getEntity(), true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTameDancer(org.bukkit.event.entity.EntityTameEvent event) {
        wand.effects().floor().end(event.getEntity(), true);
    }

    /** It turns into something else (a sheared mooshroom, a hoglin): nothing of the dance goes along. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTransformDancer(EntityTransformEvent event) {
        if (!wand.effects().floor().dances(event.getEntity())) {
            return;
        }
        wand.effects().floor().end(event.getEntity(), false);
        for (Entity to : event.getTransformedEntities()) {
            wand.effects().floor().wake(to);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeathOfDancer(EntityDeathEvent event) {
        wand.effects().floor().end(event.getEntity(), false);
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
        wand.effects().floor().end(event.getEntity(), true); // it has other things on its mind now
        if (event.getHumanEntity() instanceof Player p) {
            wand.count(p, Quest.Kind.FEED, null, 1);
        }
    }

    /**
     * A lamb never takes after a rainbow. The game has already coloured the lamb by the time anyone is asked, from
     * the colours its parents happened to show, so a parent that is a rainbow (fed first and cast on after, the one
     * order {@link #onFeed} can't see) gets its own colour back here and the lamb is given one of its parents' own
     * colours ({@link WandRules#lambColour}). No off-colour lamb is ever born, and none is left behind.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreed(EntityBreedEvent event) {
        LivingEntity mother = event.getMother();
        LivingEntity father = event.getFather();
        if (!marked(mother) && !marked(father)) {
            return;
        }
        wand.effects().endRainbow(mother);
        wand.effects().endRainbow(father);
        if (event.getEntity() instanceof Sheep lamb) {
            lamb.setColor(WandRules.lambColour(mother instanceof Sheep m ? m.getColor() : null,
                    father instanceof Sheep f ? f.getColor() : null, ThreadLocalRandom.current().nextBoolean()));
        }
    }

    /** Whether {@code e} is a sheep showing a rainbow's colour: on the clock, or still carrying its own colour's mark. */
    private boolean marked(Entity e) {
        return e instanceof Sheep s && (wand.effects().rainbow(s) || WandEffects.ownColour(s) != null);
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

    /**
     * A chunk's entities load: a leftover of a spell goes, a sheep still carrying its own colour gets it back, an
     * animal still carrying a size goes back on the clock, and a wand lying there is safe (and on today's base).
     */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        wand.effects().sweep(event.getEntities());
        for (Entity e : event.getEntities()) {
            if (e instanceof Item item) {
                wand.guardOnGround(item);
            }
        }
    }

    /**
     * A chunk's entities unload: a rainbow sheep and a dancing animal go to sleep as themselves. A sized animal is <b>not touched</b>: its
     * size is saved with it, and its clock notices by itself that it is gone and lets go ({@link WandEffects.Sized}).
     * Taking the size off here would grow it wherever it happens to stand, and nothing may be moved while a chunk
     * unloads.
     */
    @EventHandler
    public void onEntitiesUnload(EntitiesUnloadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof Sheep && wand.effects().rainbow(e)) {
                wand.effects().endRainbow(e);
            }
            wand.effects().floor().end(e, false);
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
