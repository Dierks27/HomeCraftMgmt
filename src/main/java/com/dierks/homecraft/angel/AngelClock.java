package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Spot;

/**
 * The five seconds in the snow, tick by tick: what happens when ({@link #at}), and where the eyes of whoever lies there
 * are carried ({@link #eyes}): up out of their own head, over their face, and back again. Pure.
 */
public final class AngelClock {

    /** Something that happens at a tick. */
    public enum Do {
        /** The eyes leave their owner. */
        EYES_AWAY,
        /** The figure turns its back to the snow. */
        TURN,
        /** From now on they see themselves. */
        SEE,
        /** Falling. */
        LEAN, DOWN,
        /** In the snow: a thump, a cloud of flakes, and the print begins. */
        THUMP,
        /** Arms and legs out, and in. */
        OUT, IN,
        /** The print's second and third stage. */
        GROW, WHOLE,
        /** Up again: sitting. */
        SIT,
        /** They don't see the figure any more: the eyes come back into its head. */
        UNSEE,
        /** Standing: that is for the others. */
        STAND,
        /** It turns round to look at its angel. */
        LOOK,
        /** Home, and they are themselves. */
        HOME
    }

    static final int AWAY = 2;
    static final int THUMP = 13;
    static final int SWEEP = 11;
    static final int SWEEPS = 6;
    static final int FIRST = 15;
    /** The last sweep is done. */
    static final int UP = FIRST + SWEEPS * SWEEP + 2;
    static final int BACK = UP + 3;
    /** The eyes' way, there and back: this many steps of two ticks. */
    static final int STEPS = 7;
    static final int GLIDE = STEPS * 2;
    public static final int HOME = BACK + GLIDE + 1;

    private AngelClock() {
    }

    private static final Do[] NONE = {};

    /** What happens at tick {@code t}. */
    public static Do[] at(int t) {
        if (t >= FIRST && t < FIRST + SWEEPS * SWEEP && (t - FIRST) % SWEEP == 0) {
            int n = (t - FIRST) / SWEEP;
            Do sweep = n % 2 == 0 ? Do.OUT : Do.IN;
            return n == 1 ? new Do[]{sweep, Do.GROW} : n == 3 ? new Do[]{sweep, Do.WHOLE} : new Do[]{sweep};
        }
        return switch (t) {
            case AWAY -> new Do[]{Do.EYES_AWAY};
            case 3 -> new Do[]{Do.TURN};
            case 6 -> new Do[]{Do.SEE};
            case 7 -> new Do[]{Do.LEAN};
            case 10 -> new Do[]{Do.DOWN};
            case THUMP -> new Do[]{Do.THUMP};
            case UP -> new Do[]{Do.SIT};
            case UP + 4 -> new Do[]{Do.UNSEE, Do.STAND};
            case UP + 8 -> new Do[]{Do.LOOK};
            case HOME -> new Do[]{Do.HOME};
            default -> NONE;
        };
    }

    /** Where eyes are and look. */
    public record Eyes(double x, double y, double z, float yaw, float pitch) {
    }

    /** The usual height of the eyes over the snow while they look down, and how steeply they do. */
    static final double HIGH = 2.75;
    static final double HIGH_MORE = 0.35;
    static final float DOWN = 78;
    /** Their place: so far from the angel's middle towards its heels. */
    static final double BEHIND = 0.505;
    /** On their way they bow back by this much, so that they leave a head at its back, not through the face. */
    static final double BOW = 1.3;

    /** The place the eyes look down from; {@code high} is 1 for the usual height, less under a low roof. */
    public static Eyes over(Spot s, double high) {
        double[] p = s.at(0, -BEHIND);
        return new Eyes(p[0], s.y() + (HIGH * s.size() + HIGH_MORE) * high, p[1], s.yaw(), DOWN);
    }

    /**
     * Where the eyes are carried to at tick {@code t}, each time for two ticks; null when they rest.
     *
     * @param own  their owner's own eyes, as they were when it began
     * @param last how they look when they are back (at the angel)
     * @param over where they look down from ({@link #over})
     * @param bow  how much of the bow there is room for (0 to 1)
     */
    public static Eyes eyes(int t, Eyes own, Eyes last, Eyes over, Spot s, double bow) {
        boolean there = t > AWAY && t <= AWAY + GLIDE;
        boolean back = t > BACK && t <= BACK + GLIDE;
        int n = there ? t - AWAY - 1 : t - BACK - 1;
        if (!there && !back || n % 2 != 0) {
            return null;
        }
        double k = ease((n / 2 + 1) / (double) STEPS);
        Eyes a = there ? own : over;
        Eyes b = there ? over : last;
        double out = -BOW * Math.max(0.5, Math.min(2, s.size())) * bow * Math.sin(Math.PI * k);
        return new Eyes(a.x + (b.x - a.x) * k + s.aheadX() * out, a.y + (b.y - a.y) * k, a.z + (b.z - a.z) * k + s.aheadZ() * out,
                (float) (a.yaw + turn(a.yaw, b.yaw) * k), (float) (a.pitch + (b.pitch - a.pitch) * k));
    }

    /** How the eyes look at a place on the ground. */
    public static Eyes look(double x, double y, double z, double toX, double toY, double toZ) {
        double flat = Math.hypot(toX - x, toZ - z);
        return new Eyes(x, y, z, (float) Math.toDegrees(Math.atan2(-(toX - x), toZ - z)),
                (float) Math.max(-80, Math.min(80, Math.toDegrees(Math.atan2(y - toY, flat)))));
    }

    /** From one yaw to another, the short way round. */
    static double turn(double from, double to) {
        return ((to - from) % 360 + 540) % 360 - 180;
    }

    /** Softly begun and ended. */
    static double ease(double t) {
        return t * t * (3 - 2 * t);
    }
}
