package com.dierks.homecraft.games.castle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Going home: one tap on a pink door, the bed or the Home item starts a ring of petals round the visitor; after
 * {@value #TICKS} ticks they go. Walking more than {@value #STAY} blocks away stops it, and so does tapping anything else
 * after a door or the bed ({@link #stay}), so a tap by mistake costs nothing, and there is nothing to read and no second tap
 * to know about.
 *
 * <p>Pure: told of the tap and of where they are, it answers what to show and when to go.
 */
final class HomeDoor {

    /** Three seconds. */
    static final int TICKS = 60;
    /** How far they may move and still go. */
    static final double STAY = 2.0;

    /** What they tapped: the bed plays a lullaby. */
    enum From {
        DOOR, BED, ITEM
    }

    /** What to do for a visitor now. */
    enum Do {
        NOTHING,
        /** Still going: draw the petals. */
        PETALS,
        /** They walked away: they stay. */
        STAYED,
        /** Now. */
        GO
    }

    private record Going(From from, double x, double y, double z, int ticks) {
    }

    private final Map<UUID, Going> all = new HashMap<>();

    /**
     * A tap: start, from where they stand.
     *
     * @return whether it began (false: it already had; a second tap changes nothing)
     */
    boolean tap(UUID player, From from, double x, double y, double z) {
        return all.putIfAbsent(player, new Going(from, x, y, z, 0)) == null;
    }

    /** One tick of one visitor, wherever they are now. */
    Do tick(UUID player, double x, double y, double z) {
        Going g = all.get(player);
        if (g == null) {
            return Do.NOTHING;
        }
        double dx = x - g.x();
        double dy = y - g.y();
        double dz = z - g.z();
        if (dx * dx + dy * dy + dz * dz > STAY * STAY) {
            all.remove(player);
            return Do.STAYED;
        }
        if (g.ticks() + 1 >= TICKS) {
            all.remove(player);
            return Do.GO;
        }
        all.put(player, new Going(g.from(), g.x(), g.y(), g.z(), g.ticks() + 1));
        return Do.PETALS;
    }

    /** How far along they are (0 to 1), or -1 when they aren't going. */
    double progress(UUID player) {
        Going g = all.get(player);
        return g == null ? -1 : (double) g.ticks() / TICKS;
    }

    /** What they tapped, or {@code null}. */
    From from(UUID player) {
        Going g = all.get(player);
        return g == null ? null : g.from();
    }

    /**
     * They tapped something else: somebody who plays on didn't mean the door or the bed. The Home item is meant; it isn't
     * hit beside anything.
     *
     * @return whether that stopped it
     */
    boolean stay(UUID player) {
        Going g = all.get(player);
        return g != null && g.from() != From.ITEM && all.remove(player, g);
    }

    void forget(UUID player) {
        all.remove(player);
    }

    void clear() {
        all.clear();
    }
}
