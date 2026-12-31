package com.dierks.homecraft.unicorn;

/**
 * How a unicorn floats down, as plain sums with no server (the owner: "She could kind of jump off the edge on the horse and
 * kind of float down into town").
 *
 * <p><b>Who moves it.</b> A ridden horse is moved by its rider's own game; the server only hears where it is. So nothing is
 * pushed from here tick by tick (that stutters): the horse is given a feather's {@link #gravity} and quicker air
 * ({@link #speed}), which its rider's game reckons with by itself, evenly, every tick. Only as the wings catch
 * the air is its fall slowed by hand ({@link #caught}).
 *
 * <p><b>No flight.</b> From the moment it glides it only ever goes down. It begins in the air alone, and a jump begins on
 * the ground alone.
 */
public final class GlideRules {

    /** The wings open when it falls and there is more air than this under it (blocks). */
    static final double AIR = 2.3;
    /** ... and is falling at least this fast (blocks a tick), so that the top of a jump isn't the end of it. */
    static final double FALLING = 0.03;
    /** The weight of a horse in the air by itself, and of a unicorn that isn't gliding: a jump is higher and softer. */
    static final double HORSE_GRAVITY = 0.08;
    static final double GENTLE_GRAVITY = 0.05;
    /**
     * ... and it springs this much harder than {@code unicorn.jump}. The game lets go of a jump held too long: whoever keeps
     * the key down, as a small child does, gets three quarters of it, and that has to be a good jump.
     */
    static final double SPRING = 1.25;
    /** What a tick of air leaves of a fall, and of a run (vanilla's own). */
    static final double FALL_KEPT = 0.98;
    static final double RUN_KEPT = 0.91;
    /** Nearer to the ground than this it slows to its walking pace again, so that it doesn't shoot off as it lands (blocks). */
    static final double FLARE = 1.1;
    /** Nobody at the reins, it comes down this much quicker. */
    static final double LETS_GO = 1.6;
    /** A rider who is thrown or steps off in the air floats down when there is more air than this under them (blocks). */
    static final double HIGH = 1.6;

    /** The wings catch the air in this many steps. */
    static final int STEPS = 3;

    private GlideRules() {
    }

    /**
     * Whether the wings open now.
     *
     * @param on       {@code unicorn.glide}
     * @param grounded it stands on something
     * @param wet      it is in water or lava
     * @param fall     how fast it falls (blocks a tick; a rise is less than 0)
     * @param air      how much air is under it (blocks)
     */
    static boolean opens(boolean on, boolean grounded, boolean wet, double fall, double air) {
        return on && !grounded && !wet && fall >= FALLING && air > AIR;
    }

    /** The weight that ends in a steady fall of {@code down} blocks a second. */
    static double gravity(double down) {
        return down / 20 * (1 - FALL_KEPT) / FALL_KEPT;
    }

    /**
     * The weight while gliding, whose steady fall is {@code down} blocks a second with the reins held forward and
     * {@link #LETS_GO} times that without: let go of the key and it comes down where it is.
     */
    static double gravity(double down, boolean forward) {
        return gravity(forward ? down : down * LETS_GO);
    }

    /**
     * The movement speed at which a ridden horse goes {@code along} blocks a second through the air: its rider's game
     * adds a tenth of it each tick and keeps {@link #RUN_KEPT} of the whole.
     */
    static double speed(double along) {
        return along / 20 * (1 - RUN_KEPT) * 10 / 0.98;
    }

    /**
     * How fast it falls (blocks a tick) as the wings catch the air, {@code steps} steps before they have: from step to step
     * nearer to the glide's own pace, and as slow as it was when it is slower.
     */
    static double caught(double fall, double down, int steps) {
        double glide = down / 20 * 1.1;
        return fall <= glide ? fall : glide + (fall - glide) * (steps - 1) / steps;
    }

    /** Whether someone who has just left a unicorn, {@code air} blocks up, floats the rest. */
    static boolean floats(boolean on, boolean grounded, double air) {
        return on && !grounded && air > HIGH;
    }
}
