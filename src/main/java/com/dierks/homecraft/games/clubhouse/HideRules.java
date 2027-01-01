package com.dierks.homecraft.games.clubhouse;

/**
 * Hide and Seek's small rules (0.61.0; pure): when a seeker is near enough to find a hider, what the count shows, and how
 * fast an NPC seeker walks. Nothing says where somebody hides, at any level (the owner: it "makes the hide and seek too
 * easy"): no giggle, no note.
 *
 * <p>Made for a four-year-old seeker with a controller: a tap on a hider always finds them, and so does getting near
 * one you can see ({@link #near}), along the floor, whatever your size (a hider made small in the Mini World is found
 * as easily as a big one).
 */
public final class HideRules {

    /** How far up or down (blocks) a hider may be from a seeker who finds them without a tap. */
    public static final double UP = 2.2;
    /** An NPC seeker may find someone a little higher (on the doll's house's upper floor, seen from its porch). */
    static final double NPC_UP = 4.6;
    /** How long after the seeking began a looker may call everybody out (ms): "Come out, come out!". */
    public static final long CALL_AFTER_MS = 45_000;
    /** The longest a helper looks for whoever hides (ms): two minutes on Easy, three on Normal, four on Hard. */
    static long npcLooks(com.dierks.homecraft.games.SkillLevel skill) {
        return 60_000L * (skill == null ? 2 : skill.ordinal() + 2);
    }

    /** A person's walk (blocks a second), for the NPC seeker's pace next to it. */
    static final double PERSON = 4.3;

    private HideRules() {
    }

    /**
     * Whether a finder with feet at (fx, fy, fz) is near enough to a hider with feet at (tx, ty, tz) to find them (pure):
     * within {@code reach} along the floor and {@code up} up or down. Whether they can see each other is the live
     * check's (a ray between their eyes and the hider's middle).
     */
    public static boolean near(double fx, double fy, double fz, double tx, double ty, double tz, double reach, double up) {
        double dx = tx - fx;
        double dz = tz - fz;
        return dx * dx + dz * dz <= reach * reach && Math.abs(ty - fy) <= up;
    }

    /** The count's number with {@code msLeft} to go (pure): whole seconds, rounded up, never under 1 while counting. */
    public static int shown(long msLeft) {
        return (int) Math.max(1, (msLeft + 999) / 1000);
    }

    /** An NPC seeker's pace (pure): blocks a tick for {@code blocksPerSecond}, kept under half a person's walk. */
    static double npcPerTick(double blocksPerSecond) {
        double bps = Math.max(0.1, Math.min(blocksPerSecond, PERSON / 2));
        return bps / 20.0;
    }

    // ---- 0.68.0: the skill levels -----------------------------------------------------------------------------

    /** A Normal or Hard looker is never faster than this (blocks a second): a person walks {@value #PERSON}. */
    static final double SWEEP_MAX = 4.0;
    /** How wide a Normal or Hard looker sees to either side of the way it faces (degrees). */
    static final double VIEW_HALF = 75.0;
    /** A hider is heard only when moving at least this fast (blocks a second): a walk, not a shuffle. */
    static final double NOISE = 1.0;
    /** A helper hiding sneaks off only with a looker this near (blocks), but not nearer than {@value #SNEAK_MIN}. */
    static final double SNEAK_NEAR = 7.0;
    static final double SNEAK_MIN = 2.5;
    /** Not in the seeking's first seconds, and not again so soon after the last time (ms). */
    static final long SNEAK_AFTER_MS = 8_000;
    static final long SNEAK_WAIT_MS = 12_000;
    /** A sneaking helper's pace (blocks a second): a person's crouched walk is about 1.3. */
    static final double SNEAK_SPEED = 1.8;

    /** A looker's pace (pure): blocks a tick for {@code blocksPerSecond}, never over {@code max} a second. */
    static double perTick(double blocksPerSecond, double max) {
        return Math.max(0.1, Math.min(blocksPerSecond, max)) / 20.0;
    }

    /**
     * Whether a looker {@code dist} blocks (along the floor) from a hider may find them, if it can see them (pure):
     * within {@code reach} whichever way it faces, or within {@code view} when the hider is in front of it. Whether
     * anything is in the way is the live ray's: nobody is ever found through a wall.
     */
    static boolean inView(double dist, boolean inFront, double reach, double view) {
        return dist <= reach || (inFront && dist <= view);
    }

    /**
     * Whether a looker hears a hider {@code dist} blocks away moving at {@code speed} blocks a second (pure): only a
     * walk or a run, within {@code hearing} blocks, or half that when the hider is sneaking. {@code hearing} 0: never.
     */
    static boolean heard(double dist, double speed, boolean sneaking, double hearing) {
        return hearing > 0 && speed >= NOISE && dist <= (sneaking ? hearing / 2 : hearing);
    }

    /**
     * Whether a helper still hidden sneaks off to another spot now (pure): it has sneaks left ({@code max} a round),
     * the seeking is {@value #SNEAK_AFTER_MS} ms old and its last sneak {@value #SNEAK_WAIT_MS} ms ago, a looker has
     * come within {@value #SNEAK_NEAR} blocks (but is not within {@value #SNEAK_MIN}: too near to risk it), and no
     * looker has a clear line to it ({@code seen}), whichever way they face.
     *
     * @param nearest   how far the nearest looker is (blocks, along the floor)
     * @param sinceLast ms since its last sneak ended (a big number when it has not sneaked)
     */
    static boolean sneakNow(boolean seen, double nearest, int done, int max, long sinceLast, long seeking) {
        return !seen && done < max && seeking >= SNEAK_AFTER_MS && sinceLast >= SNEAK_WAIT_MS
                && nearest <= SNEAK_NEAR && nearest >= SNEAK_MIN;
    }

    /** "1:05" / "0:09": a time left, for the grown-ups' lines (pure). */
    public static String clock(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}
