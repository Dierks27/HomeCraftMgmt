package com.dierks.homecraft.games.hideout;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Whose turn it is to look (pure): whoever looked longest ago, and before them whoever never did. In the first round that
 * is the leader, who comes first in the list. Kept in memory only.
 */
final class OutTurns {

    private final Map<UUID, Long> looked = new HashMap<>();
    private long round;

    /** Who looks next of {@code players}, the leader first; {@code null} for nobody. */
    UUID next(List<UUID> players) {
        UUID best = null;
        for (UUID p : players) {
            if (best == null || looked.getOrDefault(p, 0L) < looked.getOrDefault(best, 0L)) {
                best = p;
            }
        }
        return best;
    }

    /** {@code who} looks in the round that begins now. */
    void looks(UUID who) {
        looked.put(who, ++round);
    }

    void clear() {
        looked.clear();
        round = 0;
    }
}
