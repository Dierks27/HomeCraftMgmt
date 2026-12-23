package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.world.KitGuardListener;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.RayTraceResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * One router for every tap in the castle, whatever it lands on and with either button (a controller's tap is one of
 * them). What was tapped is a <b>key</b>:
 *
 * <ul>
 *   <li>a <b>block</b> of the plan has the key {@link CastleSite#tap} gives it ({@code table}, {@code peek:12});</li>
 *   <li>an <b>entity</b> has the key it was {@link #mark}ed with ({@link CastleProps#tap} and a
 *       {@link CastleFigures.Figure#tap figure's tap} do that);</li>
 *   <li>another <b>visitor</b> is {@link #VISITOR}.</li>
 * </ul>
 * Whoever {@link #answer}s that key hears it, once: {@value #GAP_MS} ms must lie between two answers of the same thing to
 * the same player, since one tap can arrive as two or three clicks. Nothing in a tapped block's place opens, and the item
 * in hand is not used as well.
 *
 * <p>Most tap targets are real blocks, unseen barriers among them, so nothing overlaps and none costs an entity. Only keys
 * somebody answers count as taps: a flower bed nobody looks after yet leaves the Home item working when it is aimed at.
 * Somebody in the box without a visit has no taps, and no block here is used by them either; {@link #anyone} is for the
 * one thing that stands elsewhere.
 */
final class CastleTaps {

    static final long GAP_MS = 500;
    /** The key of another visitor, tapped themselves ({@link Tap#on} is who). */
    static final String VISITOR = "visitor";

    /**
     * One tap.
     *
     * @param at where on the thing it landed (an entity: where that stands)
     * @param on the visitor who was tapped, for {@link #VISITOR}
     */
    record Tap(Player player, String key, Spot at, Player on) {

        /** The number after the key's colon ({@code food:3} is 3), or -1. */
        int number() {
            try {
                return Integer.parseInt(key.substring(key.indexOf(':') + 1));
            } catch (NumberFormatException e) {
                return -1;
            }
        }
    }

    private final Castle castle;
    /** Who answers: the whole key ({@code home}), or its kind with the colon ({@code peek:}). */
    private final Map<String, Consumer<Tap>> answers = new HashMap<>();
    private final Set<String> forAnyone = new HashSet<>();
    private final Map<UUID, String> marked = new HashMap<>();
    private final Map<String, Long> last = new HashMap<>();
    /** Told of whoever has just tapped something else than a way home. */
    private Consumer<Player> other = p -> { };
    private final Predicate<Block> isTap = b -> key(b) != null;

    CastleTaps(Castle castle) {
        this.castle = castle;
    }

    /**
     * {@code answer} is told of every tap on {@code key} (a kind ends in a colon and gets all its numbers). A thing is one
     * activity's: a key somebody answers already is a mistake, and said so at once. Only {@link #VISITOR} is everybody's:
     * each who answers it is told, in turn, and does something only when the tap means something to them.
     */
    void answer(String key, Consumer<Tap> answer) {
        if (answers.containsKey(key) && !VISITOR.equals(key)) {
            throw new IllegalStateException("a tap on '" + key + "' is answered already");
        }
        answers.merge(key, answer, Consumer::andThen);
    }

    /** {@link #answer}, and for somebody who isn't visiting the castle too. */
    void anyone(String key, Consumer<Tap> answer) {
        answer(key, answer);
        forAnyone.add(key);
    }

    /** {@code told} hears who tapped anything that is answered and is no way home, before it is. */
    void other(Consumer<Player> told) {
        this.other = told;
    }

    /** A tap on this entity means {@code key}. */
    void mark(UUID entity, String key) {
        marked.put(entity, key);
    }

    void unmark(UUID entity) {
        marked.remove(entity);
    }

    /** For the tests: what a tap on each entity means now. */
    Map<UUID, String> marks() {
        return Map.copyOf(marked);
    }

    /** Listen, before the kit guard hears the same click. */
    void start(GamesService games) {
        KitGuardListener.tapBlocks(isTap);
        games.on(castle, PlayerInteractEvent.class, EventPriority.LOWEST, false, this::clicked);
        // the games' guard cancels any touch of a game entity first, so these read cancelled events as well
        games.on(castle, PlayerInteractEntityEvent.class, EventPriority.HIGH, false,
                e -> touched(e, e.getPlayer(), e.getRightClicked(), e.getHand() == EquipmentSlot.HAND));
        games.on(castle, PrePlayerAttackEntityEvent.class, EventPriority.HIGH, false,
                e -> touched(e, e.getPlayer(), e.getAttacked(), true));
        games.on(castle, EntityDamageByEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (e.getDamager() instanceof Player p) {
                touched(e, p, e.getEntity(), true);
            }
        });
    }

    void stop() {
        KitGuardListener.noTapBlocks(isTap);
        last.clear();
        marked.clear();
    }

    void clicked(PlayerInteractEvent e) {
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_BLOCK && a != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        Player p = e.getPlayer();
        Block b = e.getClickedBlock();
        if (!castle.visiting(p.getUniqueId())) {
            if (a == Action.RIGHT_CLICK_BLOCK && b != null
                    && castle.inBox(b.getWorld().getName(), b.getX(), b.getY(), b.getZ())) {
                // somebody here without a visit (an admin's /hcm games castle tp): no session keeps them from sleeping
                // in the bed, which would move their spawn here, or from emptying a flower pot
                e.setUseInteractedBlock(Event.Result.DENY);
                castle.guarded(p);
            }
            return;
        }
        castle.stirred(p);
        String key = key(b);
        if (key == null) {
            return;
        }
        e.setUseInteractedBlock(Event.Result.DENY);
        e.setUseItemInHand(Event.Result.DENY);
        KitGuardListener.tapOnly(e);
        if (e.getHand() == EquipmentSlot.OFF_HAND) {
            return; // the client's second go with the other hand
        }
        tapped(p, key, landed(e, b), null);
    }

    /** Where on a block a click landed: as the client says, else where the player looks, else the block's middle. */
    private static Spot landed(PlayerInteractEvent e, Block b) {
        try {
            Location l = e.getInteractionPoint();
            if (l == null) {
                RayTraceResult r = e.getPlayer().rayTraceBlocks(6);
                l = r == null || !b.equals(r.getHitBlock()) ? null : r.getHitPosition().toLocation(b.getWorld());
            }
            if (l != null) {
                return new Spot(l.getX(), l.getY(), l.getZ(), 0, 0);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the block's middle does
        }
        return new Spot(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 0, 0);
    }

    private void touched(Cancellable e, Player p, Entity target, boolean counts) {
        String key = marked.get(target.getUniqueId());
        Player on = null;
        if (key == null && target instanceof Player other && castle.visiting(other.getUniqueId())) {
            key = VISITOR;
            on = other;
        }
        if (key == null || answerOf(answers, key) == null) {
            return;
        }
        boolean visiting = castle.visiting(p.getUniqueId());
        if (!visiting && !forAnyone.contains(key)) {
            return;
        }
        e.setCancelled(true);
        KitGuardListener.tappedEntity(p.getUniqueId());
        if (counts) {
            if (visiting) {
                castle.stirred(p);
            }
            Location l = target.getLocation();
            tapped(p, key, new Spot(l.getX(), l.getY(), l.getZ(), l.getYaw(), 0), on);
        }
    }

    /** One click on {@code key}: answered, unless it is the same tap again. */
    private void tapped(Player p, String key, Spot at, Player on) {
        press(p, key, at, on, System.currentTimeMillis());
    }

    /** {@link #tapped} at a time of the tests' own. */
    void press(Player p, String key, Spot at, Player on, long now) {
        Consumer<Tap> answer = answerOf(answers, key);
        if (answer != null && fresh(last, p.getUniqueId(), key, now)) {
            if (!CastleSite.HOME.equals(key) && !CastleSite.BED.equals(key)) {
                other.accept(p);
            }
            answer.accept(new Tap(p, key, at, on));
        }
    }

    /** What a tap on {@code b} means, when somebody answers it; else {@code null}. */
    private String key(Block b) {
        CastleService s = castle.service();
        CastleSite site = s == null ? null : s.site();
        if (b == null || site == null || !s.holds(b.getWorld().getName(), b.getX(), b.getY(), b.getZ())) {
            return null;
        }
        String key = site.tap(b.getX(), b.getY(), b.getZ());
        return key == null || answerOf(answers, key) == null ? null : key;
    }

    /** Who answers {@code key}, or {@code null}. */
    static <T> T answerOf(Map<String, T> answers, String key) {
        T whole = answers.get(key);
        int colon = key.indexOf(':');
        return whole != null || colon < 0 ? whole : answers.get(key.substring(0, colon + 1));
    }

    /** Whether this tap counts: not within {@value #GAP_MS} ms of the same player's last on the same thing. */
    static boolean fresh(Map<String, Long> last, UUID player, String key, long now) {
        Long was = last.get(player + " " + key);
        if (was != null && now - was < GAP_MS) {
            return false;
        }
        last.values().removeIf(t -> now - t > 60_000);
        last.put(player + " " + key, now);
        return true;
    }
}
