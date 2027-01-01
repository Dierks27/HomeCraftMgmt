package com.dierks.homecraft.wand;

/**
 * Bubbles wash spells off: the rules, as plain facts in and answers out (no server). Who is meant, how the foam's little
 * show goes tick by tick, and when a float may end. {@link WandWash} has the foam.
 */
final class WashRules {

    private WashRules() {
    }

    // ---- who ---------------------------------------------------------------------------------------------------------

    /** Everybody with a spell on them this near to the one she means is in the bubbles too (blocks). */
    static final double BESIDE = 1.8;
    /** At most this many are washed at once. */
    static final int MOST = 8;

    /**
     * How far beside the line she looks along somebody with a spell on them may be and still be meant, {@code far} blocks
     * away: a cloud of bubbles is wide, and the further off, the harder a small hand finds it with a stick.
     */
    static double near(double far) {
        return Math.min(2.4, 1.2 + 0.1 * Math.max(0, far));
    }

    /**
     * Whether the bubbles may take the spells off somebody, as the spells themselves ask: an animal only where the caster
     * could build; a player always, since a size or a float is only ever their own doing.
     */
    static boolean may(boolean player, boolean canBuild, boolean builder) {
        return player || WandRules.mayTouch(Spell.Touch.ANIMAL, false, canBuild, builder);
    }

    /** A click with the wand so soon after the last one (ms) goes on with what that washed: no spell is ready again by then. */
    static final long GOES_ON_MS = 800;

    static boolean goesOn(Long last, long now) {
        return last != null && now - last <= GOES_ON_MS;
    }

    /**
     * Whether the caster herself is washed: a spell is on her, she points at no creature (as Tiny and Giant do), and this
     * press of the button has washed nothing else: a small hand holds it down longer than a sheep's bath takes.
     */
    static boolean herself(boolean enchanted, boolean pointsAtSomebody, boolean washedSomethingElse) {
        return enchanted && !pointsAtSomebody && !washedSomethingElse;
    }

    // ---- the show ----------------------------------------------------------------------------------------------------

    /** The foam is thick, and under it the spells come off (ticks from the cast). */
    static final int OFF = 20;
    /** The magic runs down with the water from here to there. */
    static final int RUNS = 12;
    static final int RUN_DRY = 46;
    /** The foam slides down from here, this long. */
    static final int SLIDES = 32;
    static final int SLIDE = 14;
    /** Then it shakes itself dry, this long, and is done. */
    static final int SHAKE_FROM = 44;
    static final int SHAKES = 15;
    /** One that is still bowing when it should shake is waited for, up to here. */
    static final int LATEST = 110;
    /** It turns this far to each side (degrees), one way for three ticks (the game sends a turn that often). */
    private static final double WAG = 24;

    /** How high the colour {@code stripe} (0 first) is on its way down at {@code beat}: 1 at the top, 0 at its feet, -1 not there. */
    static double runs(int beat, int stripe) {
        double down = (beat - RUNS - 3.0 * stripe) / 14;
        return down < 0 || down > 1 ? -1 : 1 - down;
    }

    /** How far it is turned at {@code beat} of its shake: wide, then less and less, and in the end as it stood. */
    static double wag(int beat) {
        if (beat < 0 || beat >= SHAKES - 3) {
            return 0;
        }
        return (beat / 3 % 2 == 0 ? WAG : -WAG) * (1 - 0.6 * beat / SHAKES);
    }

    // ---- a float -----------------------------------------------------------------------------------------------------

    /** So far over the ground (blocks) the feather goes and she drops into the foam; from higher up it carries her down first. */
    static final double DROPS = 4;

    /** Whether the feather may go now, {@code up} blocks over the ground. */
    static boolean letsGo(double up) {
        return up <= DROPS;
    }
}
