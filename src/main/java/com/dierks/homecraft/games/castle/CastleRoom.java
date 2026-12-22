package com.dierks.homecraft.games.castle;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Something to do in the castle (the tea party, the ball, the lost tiara, the evening): what the castle tells each of
 * them, inside its own guard. {@link Castle#rooms} holds the ones there are; while the castle is empty nothing is called
 * and nothing of theirs may be standing about.
 */
interface CastleRoom {

    /** One tick, while somebody is visiting. */
    default void tick() {
    }

    /** Once a second, while somebody is visiting. */
    default void second() {
    }

    /** Somebody came in and stands on the plaza. */
    default void came(Player player) {
    }

    /** Somebody left, whatever way: nothing of theirs may be waited for. */
    default void left(UUID player) {
    }

    /** The last visitor left, or the castle stops: everything of this room's away, now. */
    default void stop() {
    }
}
