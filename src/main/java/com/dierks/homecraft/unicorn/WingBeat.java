package com.dierks.homecraft.unicorn;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a unicorn holds its wings, pure: folded along its flanks, unfolding, held out in a glide with a slow beat now and
 * then, and folding away again. A wing is told where to be every {@link #EVERY} ticks, and a client moves it there evenly.
 *
 * <p>Angles are the left wing's, in degrees: {@code sweep} back along the body, {@code lift} of its tip, {@code roll} of its
 * front edge upward. The right one is its reflection.
 */
final class WingBeat {

    /** A wing's place is said anew every this many ticks. */
    static final int EVERY = 3;
    /** From folded to wide open, and back (ticks). */
    static final int OPENS = 12;
    static final int FOLDS = 15;
    /** One beat, and how long the wings are held still between beats (ticks). */
    static final int BEAT = 27;
    static final int REST = 60;

    /** The shoulder of the left wing, from the rider's seat: outward, up, forward (blocks). */
    static final Vector3f SHOULDER = new Vector3f(0.31f, -0.10f, 0.44f);
    /**
     * Held out straight, their wings are beside and under whoever sits between them, where nobody looks. So the rider is shown
     * them held forward by this much (degrees; a bird does the same as it comes down) and a little nearer the neck: then the
     * feathers stand in both lower corners of what they see, and the way ahead is free.
     */
    static final double FORWARD = 20;
    static final float NEARER = 0.1f;
    /**
     * The folded wing's, a little out and higher, so that it lies on the flank and not in it. And on the saddle: vanilla's
     * stands 0.378 out from the middle, and the innermost feathers clear it by a hundredth of a block here. (At 0.40 and
     * 0.02 they were 0.05 inside, and its brown flap showed through the wing.)
     */
    static final Vector3f FOLDED = new Vector3f(0.455f, 0.045f, 0.46f);
    /** How large a folded wing is beside an open one. */
    static final float SMALL = 0.56f;

    /** One wing's place: where its shoulder is, how it is turned, how large it is. */
    record Pose(Vector3f place, Quaternionf turn, float size) {

        /** The other side's. */
        Pose mirrored() {
            return new Pose(new Vector3f(-place.x, place.y, place.z), new Quaternionf(turn.x, -turn.y, -turn.z, turn.w), size);
        }
    }

    /** Where somebody looks at it from. */
    enum From {
        FRONT, BEHIND, LEFT, RIGHT;

        /** Who stands {@code ahead} of it and {@code left} of it (blocks, its own way round); on its back: from behind. */
        static From at(double ahead, double left) {
            if (Math.abs(left) > Math.abs(ahead)) {
                return left > 0 ? LEFT : RIGHT;
            }
            return ahead > 0 ? FRONT : BEHIND;
        }
    }

    private boolean wide;
    /** How far open: 0 folded, 1 wide. */
    private double open;
    /** How far they are shown off (0 to 1): stood up to be looked at, not laid on the air. */
    private double proud;
    /** ... to somebody who stands there. */
    private From from = From.FRONT;
    /** Ticks since they began to open. */
    private int since;

    /** Whether they are open or opening. */
    boolean wide() {
        return wide;
    }

    /** Whether they lie still at the flanks, so that nothing has to be said. */
    boolean still() {
        return !wide && open <= 0;
    }

    void open() {
        if (!wide) {
            wide = true;
            since = 0;
        }
    }

    void fold() {
        wide = false;
    }

    /** They are opened to be looked at, from before and behind: at once, if they lay folded. */
    void showOff(From from) {
        if (open <= 0) {
            proud = 1;
            this.from = from;
        }
    }

    /** One strong beat now (a jump, a landing, a new colour). */
    void beat() {
        since = 0;
    }

    /** Whether the next step begins a beat (it is heard). */
    boolean begins() {
        return Math.floorMod(since, BEAT + REST) == 0;
    }

    /** {@link #EVERY} ticks go by. In the air ({@code flies}) nothing is shown off. */
    void step(boolean flies) {
        since += EVERY;
        double to = open + (wide ? EVERY / (double) OPENS : -EVERY / (double) FOLDS);
        open = to < 1e-6 ? 0 : Math.min(1, to);
        proud = open <= 0 ? 0 : flies ? Math.max(0, proud - EVERY / 12.0) : proud;
    }

    /** A wing's place now, as its rider is shown it or everybody else. */
    Pose now(boolean riders, boolean left) {
        Pose p = pose(open, lift(since), riders, proud, riders ? From.BEHIND : from, left);
        return left ? p : p.mirrored();
    }

    /** How far the tips are up (degrees), {@code t} ticks after the wings opened: a beat at once, and then one a while. */
    static double lift(int t) {
        int round = Math.floorMod(t, BEAT + REST);
        if (round < BEAT) {
            // up first and then down: half a beat above, half below, gently begun and ended
            double p = round / (double) BEAT;
            return HELD + 27 * Math.sin(2 * Math.PI * p) * Math.sin(Math.PI * p) * 1.3;
        }
        return HELD + 2.5 * Math.sin(2 * Math.PI * (round - BEAT) / REST);
    }

    /** Held out, the tips are this far up (degrees). */
    static final double HELD = 13;

    /** Between folded ({@code open} 0) and wide open (1), the tips {@code lift} up. */
    static Pose pose(double open, double lift, boolean riders) {
        return pose(open, lift, riders, 0, From.FRONT, true);
    }

    /**
     * The same, shown off ({@code proud} 1) to who looks {@code from} there: their upper side, which has the light, leans to
     * them. From before the feathers stand up like a fan, from behind they hang as a swan's, and to who stands beside it it
     * holds the near wing low and the far one high. A client draws what faces the ground or the horizon at half its
     * brightness, and the colour is what is to be seen. (The right wing's is told as if it were a left one.)
     */
    static Pose pose(double open, double lift, boolean riders, double proud, From from, boolean left) {
        double s = open * open * (3 - 2 * open);
        Quaternionf folded = turn(82, 7, -80);
        Quaternionf out = turn(riders ? -FORWARD : -3, riders ? HELD - 3 + (lift - HELD) * 0.5 : lift, (lift - HELD) * 0.25)
                .slerp(shown(from, left, (lift - HELD) * 0.5), (float) proud);
        Vector3f shoulder = riders ? new Vector3f(SHOULDER).add(0, 0, NEARER) : SHOULDER;
        return new Pose(new Vector3f(FOLDED).lerp(shoulder, (float) s), folded.slerp(out, (float) s),
                (float) (SMALL + (1 - SMALL) * s));
    }

    private static Quaternionf shown(From from, boolean left, double beat) {
        return switch (from) {
            case FRONT -> turn(8, 34 + beat, 50);
            case BEHIND -> turn(8, 34 + beat, -50);
            case LEFT, RIGHT -> turn(8, (left == (from == From.LEFT) ? -28 : 44) + beat, 0);
        };
    }

    private static Quaternionf turn(double sweep, double lift, double roll) {
        return new Quaternionf().rotateY((float) Math.toRadians(sweep)).rotateZ((float) Math.toRadians(lift))
                .rotateX((float) Math.toRadians(roll));
    }
}
