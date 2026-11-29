package com.dierks.homecraft.games.clubhouse;

/**
 * Hide and Seek's small rules (0.61.0; pure): when a seeker is near enough to find a hider, when a hider still hidden
 * giggles, how high the warmer-and-colder note is, what the count shows, and how fast an NPC seeker walks.
 *
 * <p>Made for a four-year-old seeker with a controller: a tap on a hider always finds them, and so does getting near
 * one you can see ({@link #near}), along the floor, whatever your size (a hider made small in the Mini World is found
 * as easily as a big one). Nothing here needs reading: a giggle and a puff of notes say where someone is.
 */
final class HideRules {

    /** How far up or down (blocks) a hider may be from a seeker who finds them without a tap. */
    static final double UP = 2.2;
    /** An NPC seeker may find someone a little higher (on the doll's house's upper floor, seen from its porch). */
    static final double NPC_UP = 4.6;
    /** Warmer and colder: the note is at its highest this near (blocks), its lowest this far or further. */
    static final double WARM_NEAR = 2.0;
    static final double WARM_FAR = 24.0;
    static final float PITCH_LOW = 0.5f;
    static final float PITCH_HIGH = 2.0f;
    /** Warmer and colder: a note this often (ms). */
    static final long WARM_EVERY_MS = 2_000;
    /** A person's walk (blocks a second), for the NPC seeker's pace next to it. */
    static final double PERSON = 4.3;

    private HideRules() {
    }

    /**
     * Whether a finder with feet at (fx, fy, fz) is near enough to a hider with feet at (tx, ty, tz) to find them (pure):
     * within {@code reach} along the floor and {@code up} up or down. Whether they can see each other is the live
     * check's (a ray between their eyes and the hider's middle).
     */
    static boolean near(double fx, double fy, double fz, double tx, double ty, double tz, double reach, double up) {
        double dx = tx - fx;
        double dz = tz - fz;
        return dx * dx + dz * dz <= reach * reach && Math.abs(ty - fy) <= up;
    }

    /**
     * Whether a hider who last giggled {@code lastHint} ms into the seeking (negative: never yet) giggles now,
     * {@code seeking} ms in (pure): never before {@code afterMs}; then every {@code everyMs}, and twice as often in the
     * last third of the seeking ({@code totalMs}), so a little one who is stuck gets more help as the time runs out.
     */
    static boolean hintNow(long seeking, long lastHint, long afterMs, long everyMs, long totalMs) {
        if (seeking < afterMs) {
            return false;
        }
        long every = seeking * 3 >= totalMs * 2 ? Math.max(1, everyMs / 2) : everyMs;
        return lastHint < 0 || seeking - lastHint >= every;
    }

    /** Warmer and colder (pure): the note's pitch for a seeker {@code dist} blocks from the nearest hider still hidden. */
    static float pitch(double dist) {
        if (!(dist >= WARM_NEAR)) {
            return PITCH_HIGH;
        }
        if (dist >= WARM_FAR) {
            return PITCH_LOW;
        }
        double t = (WARM_FAR - dist) / (WARM_FAR - WARM_NEAR);
        return (float) (PITCH_LOW + (PITCH_HIGH - PITCH_LOW) * t);
    }

    /** The count's number with {@code msLeft} to go (pure): whole seconds, rounded up, never under 1 while counting. */
    static int shown(long msLeft) {
        return (int) Math.max(1, (msLeft + 999) / 1000);
    }

    /** An NPC seeker's pace (pure): blocks a tick for {@code blocksPerSecond}, kept under half a person's walk. */
    static double npcPerTick(double blocksPerSecond) {
        double bps = Math.max(0.1, Math.min(blocksPerSecond, PERSON / 2));
        return bps / 20.0;
    }

    /** "1:05" / "0:09": a time left, for the grown-ups' lines (pure). */
    static String clock(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}
