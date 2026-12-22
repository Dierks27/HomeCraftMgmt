package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.world.KitGuardListener;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * One router for every tap in the castle: a click on a block, either button (a controller's tap is one of them), is
 * looked up among the plan's tap cells ({@link CastleSite#tap}) and given to whoever answers that key, once
 * ({@value #GAP_MS} ms between two answers of the same thing to the same player, since one tap can arrive as two clicks).
 * Nothing in a tapped block's place opens, and the item in hand is not used as well. Somebody in the box without a visit
 * has no taps, and no block here is used by them either.
 *
 * <p>Tap targets are real blocks, mostly unseen barriers, so nothing overlaps and none costs an entity. Only keys
 * somebody answers count as taps: a flower bed nobody looks after yet leaves the Home item working when it is aimed at.
 */
final class CastleTaps {

    static final long GAP_MS = 500;

    private final Castle castle;
    /** Who answers: the whole key ({@code home}), or its kind with the colon ({@code peek:}). */
    private final Map<String, BiConsumer<Player, String>> answers = new HashMap<>();
    private final Map<String, Long> last = new HashMap<>();
    private final Predicate<Block> isTap = b -> key(b) != null;

    CastleTaps(Castle castle) {
        this.castle = castle;
    }

    /** {@code answer} is told of every tap on {@code key} (a kind ends in a colon and gets all its numbers). */
    void answer(String key, BiConsumer<Player, String> answer) {
        answers.put(key, answer);
    }

    /** Listen, before the kit guard hears the same click. */
    void start(GamesService games) {
        KitGuardListener.tapBlocks(isTap);
        games.on(castle, PlayerInteractEvent.class, EventPriority.LOWEST, false, this::clicked);
    }

    void stop() {
        KitGuardListener.noTapBlocks(isTap);
        last.clear();
    }

    void clicked(PlayerInteractEvent e) {
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_BLOCK && a != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        Player p = e.getPlayer();
        if (!castle.visiting(p.getUniqueId())) {
            Block b = e.getClickedBlock();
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
        String key = key(e.getClickedBlock());
        if (key == null) {
            return;
        }
        e.setUseInteractedBlock(Event.Result.DENY);
        e.setUseItemInHand(Event.Result.DENY);
        KitGuardListener.tapOnly(e);
        if (e.getHand() == EquipmentSlot.OFF_HAND) {
            return; // the client's second go with the other hand
        }
        if (fresh(last, p.getUniqueId(), key, System.currentTimeMillis())) {
            answerOf(answers, key).accept(p, key);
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
