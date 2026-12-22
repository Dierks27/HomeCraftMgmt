package com.dierks.homecraft.games.castle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who has been still for too long: a visitor who neither steps nor taps for {@code idle_minutes} goes home, warned a
 * minute before (a tablet left on the sofa doesn't keep her things in a castle all night). Any step or tap starts the
 * time again. Pure.
 */
final class CastleIdle {

    static final long MINUTE = 60_000L;
    /** A step: anything less is a client settling. */
    static final double STEP = 0.15;

    enum Do {
        NOTHING, WARN, HOME
    }

    private static final class State {
        long since;
        double x;
        double y;
        double z;
        boolean warned;
    }

    private final Map<UUID, State> all = new HashMap<>();

    /** They tapped something, or just came. */
    void stirred(UUID player, long now) {
        State s = all.computeIfAbsent(player, k -> new State());
        s.since = now;
        s.warned = false;
    }

    /** Once a second, where they are. */
    Do second(UUID player, double x, double y, double z, long now, int minutes) {
        State s = all.get(player);
        if (s == null || Math.abs(x - s.x) + Math.abs(y - s.y) + Math.abs(z - s.z) > STEP) {
            stirred(player, now);
            s = all.get(player);
            s.x = x;
            s.y = y;
            s.z = z;
            return Do.NOTHING;
        }
        long still = now - s.since;
        if (still >= minutes * MINUTE) {
            return Do.HOME;
        }
        if (!s.warned && still >= (minutes - 1) * MINUTE) {
            s.warned = true;
            return Do.WARN;
        }
        return Do.NOTHING;
    }

    void forget(UUID player) {
        all.remove(player);
    }

    void clear() {
        all.clear();
    }
}
