package com.dierks.homecraft.games.castle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nobody is ever hurt, frightened or lost by falling in the castle. A drop of more than {@value #DROP} blocks turns into
 * a slow float until they land; anyone below the island or outside the castle's box is set down on the plaza at once; and
 * anyone who has stood for {@value #STRAY_TICKS} ticks where nobody can get to by themselves (a roof, a ledge: some way up
 * the planner didn't see) is set down there too.
 *
 * <p>Pure: told where a visitor's feet are once a tick, it answers what to do.
 */
final class SafeFall {

    /** A longer drop than this is floated down. */
    static final double DROP = 3.0;
    /** How long someone may stand where nobody can get to before they are fetched: five seconds. */
    static final int STRAY_TICKS = 100;
    /** Feet below this many blocks over the box's bottom have fallen off the island. */
    static final int UNDER = 14;

    /** What to do for a visitor now. */
    enum Do {
        NOTHING,
        /** Begin (or keep up) the slow fall. */
        FLOAT,
        /** They landed: the slow fall is over. */
        LANDED,
        /** Set them down on the plaza. */
        FETCH
    }

    private static final class State {
        double top = Double.NEGATIVE_INFINITY;
        boolean floating;
        int stray;
    }

    private final Map<UUID, State> all = new HashMap<>();

    /**
     * One tick of one visitor.
     *
     * @param x      their feet
     * @param ground whether they stand on something (or sit, swim or climb: nothing is falling)
     */
    Do tick(CastleSite site, UUID player, double x, double y, double z, boolean ground) {
        State s = all.computeIfAbsent(player, k -> new State());
        if (!site.box().contains(x, y, z) || y < site.box().minY() + UNDER) {
            forget(player);
            return Do.FETCH;
        }
        if (!ground) {
            s.stray = 0;
            s.top = Math.max(s.top, y);
            if (s.floating || s.top - y > DROP) {
                s.floating = true;
                return Do.FLOAT;
            }
            return Do.NOTHING;
        }
        s.top = y;
        s.stray = site.mayStand(x, y, z) ? 0 : s.stray + 1;
        if (s.stray >= STRAY_TICKS) {
            forget(player);
            return Do.FETCH;
        }
        if (s.floating) {
            s.floating = false;
            return Do.LANDED;
        }
        return Do.NOTHING;
    }

    /** They were moved, or they left: whatever was falling isn't any more. */
    void forget(UUID player) {
        all.remove(player);
    }

    void clear() {
        all.clear();
    }
}
