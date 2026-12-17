package com.dierks.homecraft.games.snow;

/**
 * One player's snowballs in a round (0.62.0): a few to start, one more every {@code refillMs} up to the most, and a
 * short gap between two throws (holding the button throws a steady stream, never a whole handful at once). Pure.
 */
public final class SnowAmmo {

    /** The shortest gap between two throws. */
    public static final long THROW_GAP_MS = 250L;

    private final int max;
    private final long refillMs;
    private int count;
    private long nextAt;
    private long thrownAt = Long.MIN_VALUE / 2;

    public SnowAmmo(int start, int max, long refillMs, long now) {
        this.max = Math.max(1, max);
        this.refillMs = Math.max(100L, refillMs);
        this.count = Math.max(0, Math.min(this.max, start));
        this.nextAt = now + this.refillMs;
    }

    public int count() {
        return count;
    }

    public int max() {
        return max;
    }

    /**
     * The snowballs that came while time passed. A full hand waits: the clock starts again from the first throw.
     *
     * @return whether the count changed
     */
    public boolean refill(long now) {
        if (count >= max) {
            nextAt = Math.max(nextAt, now + refillMs);
            return false;
        }
        int before = count;
        while (count < max && now >= nextAt) {
            count++;
            nextAt += refillMs;
        }
        if (count >= max) {
            nextAt = now + refillMs;
        }
        return count != before;
    }

    /** Whether a throw may go now: one in hand, and not too soon after the last. */
    public boolean ready(long now) {
        refill(now);
        return count > 0 && now - thrownAt >= THROW_GAP_MS;
    }

    /**
     * Throw one at {@code now}.
     *
     * @return whether one was thrown (false: none in hand, or too soon)
     */
    public boolean take(long now) {
        if (!ready(now)) {
            return false;
        }
        if (count >= max) {
            nextAt = now + refillMs; // a full hand starts filling again from this throw
        }
        count--;
        thrownAt = now;
        return true;
    }

    /** Milliseconds until the next snowball comes (0 with a full hand). */
    public long untilNext(long now) {
        return count >= max ? 0L : Math.max(0L, nextAt - now);
    }
}
