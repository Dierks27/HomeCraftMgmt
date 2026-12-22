package com.dierks.homecraft.wand;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What of the spell books is waiting to be written to the database: for each player, the counters that changed since
 * the last write, each with its newest value. Pure (no server, no database): {@link WandService} holds one and writes
 * what {@link #take} and {@link #takeAll} hand back.
 *
 * <p><b>Why.</b> Two things change many times a second: the chosen spell while she spins the dial (every notch of the
 * mouse wheel) and a quest's progress while she jumps. Each used to be a write of its own, on the server's thread. Now
 * the book in memory is the truth while she plays, the newest value of each counter is kept here, and one write a
 * couple of seconds after the first change carries them all; a quit, a reload and a stop write at once.
 *
 * <p><b>What a crash can lose</b> is at most those couple of seconds of dial turns and quest steps: which spell was
 * chosen, a jump or two. Never a spell: a learned spell is written the moment it is learned, not through here, and
 * {@link #forget} then drops its quest's waiting count so an old count is never written back over it.
 */
final class WandPending {

    private final Map<UUID, Map<String, Long>> waiting = new LinkedHashMap<>();

    /** {@code key} of {@code player} is {@code value} now: the newest value is the one that will be written. */
    void put(UUID player, String key, long value) {
        waiting.computeIfAbsent(player, k -> new LinkedHashMap<>()).put(key, value);
    }

    /** {@code key} of {@code player} was written (or removed) directly: nothing older waits for it. */
    void forget(UUID player, String key) {
        Map<String, Long> mine = waiting.get(player);
        if (mine != null) {
            mine.remove(key);
            if (mine.isEmpty()) {
                waiting.remove(player);
            }
        }
    }

    /** Nothing of {@code player} waits any more (their book was reset). */
    void drop(UUID player) {
        waiting.remove(player);
    }

    /** What waits for {@code player}, which then waits no more. Never null. */
    Map<String, Long> take(UUID player) {
        Map<String, Long> mine = waiting.remove(player);
        return mine == null ? Map.of() : mine;
    }

    /** Everything that waits, which then waits no more. */
    Map<UUID, Map<String, Long>> takeAll() {
        Map<UUID, Map<String, Long>> all = new LinkedHashMap<>(waiting);
        waiting.clear();
        return all;
    }

    boolean isEmpty() {
        return waiting.isEmpty();
    }

    /** How many counters wait, over all players. */
    int size() {
        int n = 0;
        for (Map<String, Long> mine : waiting.values()) {
            n += mine.size();
        }
        return n;
    }
}
