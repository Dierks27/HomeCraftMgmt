package com.dierks.homecraft.games.castle;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What each visitor carries ({@link CastleKit#hands}): one hand, one thing, and always known whose it is. The tea party's
 * foods and the lost tiara's jewels are carried in the same hand, so a room never uses {@link CastleStage#hold} itself:
 *
 * <pre>{@code
 * if (kit.hands().give(p, this, "castle_food_donut", "Donut", false, () -> hands.remove(id))) { ... }
 * kit.hands().empty(p, this);   // only when it is still this room's
 * }</pre>
 */
final class CastleHands {

    private record Held(Object of, boolean firm, Runnable gone) {
    }

    private final CastleStage stage;
    private final Map<UUID, Held> held = new HashMap<>();

    CastleHands(CastleStage stage) {
        this.stage = stage;
    }

    /**
     * {@code of} (a room) puts something in {@code p}'s hand. Whatever another room had put there goes back to it.
     *
     * @param firm nobody else's thing may take its place until it is {@link #empty emptied}
     * @param gone told when another room's thing took its place
     * @return whether it is in the hand: not when somebody else's firm thing is
     */
    boolean give(Player p, Object of, String art, String name, boolean firm, Runnable gone) {
        UUID id = p.getUniqueId();
        Held was = held.get(id);
        if (was != null && was.of() != of) {
            if (was.firm()) {
                return false;
            }
            was.gone().run();
        }
        held.put(id, new Held(of, firm, gone));
        stage.hold(p, art, name);
        return true;
    }

    /** Whether there is nothing in their hand. */
    boolean free(Player p) {
        return !held.containsKey(p.getUniqueId());
    }

    /** What {@code of} had put in their hand goes; anything else stays. */
    void empty(Player p, Object of) {
        Held was = held.get(p.getUniqueId());
        if (was != null && was.of() == of) {
            held.remove(p.getUniqueId());
            stage.hold(p, null, null);
        }
    }

    /** They went home; whichever room is told first may say so. */
    void left(UUID player) {
        held.remove(player);
    }

    /** Nobody is there any more. */
    void clear() {
        held.clear();
    }
}
