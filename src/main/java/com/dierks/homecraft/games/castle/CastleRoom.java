package com.dierks.homecraft.games.castle;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Something to do in the castle (the tea party, the ball, the lost tiara, the evening): what the castle tells each of
 * them, inside its own guard. {@link Castle#rooms} holds the ones there are, each made with the {@link CastleKit}; while
 * the castle is empty nothing is called and nothing of theirs stands about (the kit sees to that for whatever stands in a
 * {@link CastleSet}).
 */
interface CastleRoom {

    /** What Lady Thimble leads somebody here for, while there is something to do; {@code null}: nothing. */
    default CastleActivity activity() {
        return null;
    }

    /**
     * Whether a show of its own is on that nothing should talk over: {@link CastleEvening} waits with the rose, the flower
     * and the bell until it is done.
     */
    default boolean busy() {
        return false;
    }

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

    /**
     * The last visitor left, or the castle stops (a reload, a failure): forget the round. When it stops, visitors may still
     * be in and nobody was told they {@link #left}; the site is there either way. It can come twice, or before anybody came.
     */
    default void stop() {
    }
}
