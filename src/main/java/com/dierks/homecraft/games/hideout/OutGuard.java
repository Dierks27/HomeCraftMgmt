package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.util.Text;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What can't happen in a round outside ({@link OutRules}): nobody who plays is hurt, nothing of the home is broken,
 * placed or used up, nobody flies, glides or rides. Doors, gates, trapdoors and levers work, for one hides behind them.
 * While no round is on every one of these asks one question and is done.
 */
final class OutGuard {

    private final HideOutside game;
    /** When each player last read the kind word (ms). */
    private final Map<UUID, Long> told = new HashMap<>();

    OutGuard(HideOutside game) {
        this.game = game;
    }

    private <E extends Event> void on(Class<E> type, EventPriority priority, Consumer<E> then) {
        game.games().on(game, type, priority, false, then);
    }

    /** An event that can't happen to, or by, somebody who plays; they read the word when {@code word}. */
    private <E extends Event & Cancellable> void never(Class<E> type, Function<E, Entity> who, boolean word) {
        on(type, EventPriority.LOWEST, e -> {
            if (who.apply(e) instanceof Player p && in(p)) {
                e.setCancelled(true);
                if (word) {
                    word(p);
                }
            }
        });
    }

    private boolean in(Entity e) {
        return e instanceof Player p && game.in(p.getUniqueId());
    }

    private boolean spared(Entity e) {
        return e instanceof Player p && game.spared(p.getUniqueId());
    }

    private void word(Player p) {
        Long last = told.get(p.getUniqueId());
        if (last == null || game.now() - last >= OutRules.WORD_MS) {
            told.put(p.getUniqueId(), game.now());
            p.sendActionBar(Text.of(OutText.NOT_NOW));
        }
    }

    void listen() {
        // ---- nobody is hurt ----
        on(EntityDamageEvent.class, EventPriority.LOWEST, this::hurt);
        on(EntityCombustEvent.class, EventPriority.LOWEST, e -> cancel(e, spared(e.getEntity())));
        on(FoodLevelChangeEvent.class, EventPriority.LOWEST, e -> cancel(e, spared(e.getEntity())
                && e.getEntity() instanceof Player p && e.getFoodLevel() < p.getFoodLevel()));
        on(EntityTargetEvent.class, EventPriority.LOWEST, e -> cancel(e, spared(e.getTarget())));
        on(CreatureSpawnEvent.class, EventPriority.LOWEST, e -> cancel(e, e.getEntity() instanceof Enemy
                && (e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
                || e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.PATROL) && game.ours(e.getLocation())));

        // ---- nothing is changed ----
        never(BlockBreakEvent.class, BlockBreakEvent::getPlayer, true);
        never(BlockDamageEvent.class, BlockDamageEvent::getPlayer, true);
        never(BlockPlaceEvent.class, BlockPlaceEvent::getPlayer, true);
        never(EntityPlaceEvent.class, EntityPlaceEvent::getPlayer, true);
        never(PlayerBucketEmptyEvent.class, PlayerBucketEmptyEvent::getPlayer, true);
        never(PlayerBucketFillEvent.class, PlayerBucketFillEvent::getPlayer, true);
        never(HangingBreakByEntityEvent.class, HangingBreakByEntityEvent::getRemover, true);
        never(HangingPlaceEvent.class, HangingPlaceEvent::getPlayer, true);
        never(PlayerArmorStandManipulateEvent.class, PlayerArmorStandManipulateEvent::getPlayer, true);
        never(PlayerBedEnterEvent.class, PlayerBedEnterEvent::getPlayer, false);
        on(PlayerInteractEvent.class, EventPriority.LOWEST, this::used);

        // ---- on their own two feet ----
        never(EntityMountEvent.class, EntityMountEvent::getEntity, false);
        on(PlayerToggleFlightEvent.class, EventPriority.LOWEST, e -> cancel(e, e.isFlying() && in(e.getPlayer())));
        on(EntityToggleGlideEvent.class, EventPriority.LOWEST, e -> cancel(e, e.isGliding() && in(e.getEntity())));
        on(PlayerMoveEvent.class, EventPriority.NORMAL, e -> {
            if (!e.isCancelled() && game.holds(e.getPlayer())) {
                game.games().sessions().hold(e);
            }
        });

        // ---- a tap, and the key ----
        on(PrePlayerAttackEntityEvent.class, EventPriority.LOWEST, e -> tap(e, e.getPlayer(), e.getAttacked(), true));
        on(PlayerInteractEntityEvent.class, EventPriority.LOWEST,
                e -> tap(e, e.getPlayer(), e.getRightClicked(), e.getHand() == EquipmentSlot.HAND));
        on(PlayerInteractAtEntityEvent.class, EventPriority.LOWEST, e -> tap(e, e.getPlayer(), e.getRightClicked(), false));
        on(PlayerSwapHandItemsEvent.class, EventPriority.LOWEST, e -> {
            if (in(e.getPlayer())) {
                e.setCancelled(true); // the hands stay as they are
                game.key(e.getPlayer());
            }
        });

        // ---- gone ----
        on(PlayerTeleportEvent.class, EventPriority.MONITOR, e -> {
            if (!e.isCancelled() && OutRules.away(e.getCause())) {
                game.taken(e.getPlayer(), e.getTo());
            }
        });
        on(PlayerChangedWorldEvent.class, EventPriority.MONITOR, e -> game.worldChanged(e.getPlayer()));
        on(PlayerDeathEvent.class, EventPriority.LOWEST, e -> game.out(e.getEntity().getUniqueId(), e.getEntity(), true));
    }

    private static void cancel(Cancellable e, boolean yes) {
        if (yes) {
            e.setCancelled(true);
        }
    }

    private static Entity hitter(EntityDamageByEntityEvent e) {
        return e.getDamager() instanceof Projectile a && a.getShooter() instanceof Player p ? p : e.getDamager();
    }

    private void hurt(EntityDamageEvent e) {
        if (spared(e.getEntity()) && OutRules.spares(e.getCause())) {
            e.setCancelled(true);
        } else if (e instanceof EntityDamageByEntityEvent by) { // and nobody who plays hurts an animal of the home
            cancel(e, in(hitter(by)));
        }
        if (e instanceof EntityDamageByEntityEvent by && hitter(by) instanceof Player p) {
            game.hits(p.getUniqueId()); // who hits after a round can be hit
        }
    }

    /** A click on a body finds it; on anything else (a dog, a frame, a boat) it does nothing. */
    private void tap(Cancellable e, Player p, Entity at, boolean counts) {
        boolean body = game.body(at);
        if (!in(p) && !body) {
            return;
        }
        e.setCancelled(true);
        if (body && counts && in(p)) {
            game.tapped(p, at);
        }
    }

    /** A click on a block or into the air: doors work; food and a spyglass do; nothing else is used up or changed. */
    private void used(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (!in(p)) {
            return;
        }
        Material block = e.getClickedBlock() == null ? null : e.getClickedBlock().getType();
        if (e.getAction() == Action.PHYSICAL) {
            cancel(e, block == Material.FARMLAND || block == Material.TURTLE_EGG);
            return;
        }
        if (e.getHand() != EquipmentSlot.OFF_HAND) {
            game.pointed(p); // a hider a few blocks off: the hand needn't reach them
        }
        ItemStack hand = e.getItem();
        boolean fine = hand == null || hand.getType() == Material.SPYGLASS || hand.getType().isEdible() && block == null;
        if (e.getAction().isRightClick() && !fine) {
            e.setUseItemInHand(Event.Result.DENY);
        }
        if (e.getAction() == Action.LEFT_CLICK_BLOCK || e.getAction() == Action.RIGHT_CLICK_BLOCK
                && !OutRules.usable(block == null ? "" : block.name())) {
            e.setUseInteractedBlock(Event.Result.DENY);
            word(p);
            if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
                e.setUseItemInHand(Event.Result.DENY);
            }
        }
    }
}
