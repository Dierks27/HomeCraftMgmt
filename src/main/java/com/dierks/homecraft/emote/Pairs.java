package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.Pose.Joint;

/** Two people: who stands before whom, and how two figures of any size meet. Pure; blocks and Minecraft's own yaw. */
final class Pairs {

    /** Somebody is in front when they are this near and so many degrees off the look at most. */
    static final double FRONT = 8;
    static final double FRONT_ASIDE = 50;
    /** So close, and face to face, a hug or a high five that is held out happens by itself. */
    static final double HUG_NEAR = 2.2;
    static final double FIVE_NEAR = 2.4;
    static final double NEAR_ASIDE = 60;
    /** When both hold out the same, or one taps the other, they may stand this far apart. */
    static final double ASKED_NEAR = 3.2;
    /** And never higher or lower than this. */
    static final double STEP = 0.7;

    private Pairs() {
    }

    /** The yaw from one place to another. */
    static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** From one yaw to another the short way: -180 to 180, right is more. */
    static double turn(double from, double to) {
        double d = (to - from) % 360;
        return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    /** Whether something so far off is within {@code far} blocks and {@code aside} degrees of a look. */
    static boolean before(double yaw, double dx, double dz, double far, double aside) {
        double d = Math.hypot(dx, dz);
        return d <= far && (d < 0.3 || Math.abs(turn(yaw, yaw(dx, dz))) <= aside);
    }

    /** Whether two look at each other, so near. {@code dx, dy, dz} is from the first to the second. */
    static boolean face(double yawA, double yawB, double dx, double dy, double dz, double near) {
        return Math.abs(dy) <= STEP && before(yawA, dx, dz, near, NEAR_ASIDE) && before(yawB, -dx, -dz, near, NEAR_ASIDE);
    }

    /** How far apart the two figures stand (pixels of the usual size). */
    static double apart(Emote e) {
        return e == Emote.HUG ? 9 : 20;
    }

    /**
     * How one of two of different sizes does it: the hands meet at the height between the two. {@code size} is this one's,
     * {@code other} the other's.
     */
    static Pose fit(Pose p, Emote e, double size, double other, double how) {
        double up = (26 * other - 26 * size) / 2 / size; // to the middle between the two, in this one's own pixels
        if (Math.abs(up) < 0.5 || how <= 0) {
            return p;
        }
        double tall = Math.max(0, -up); // the tall one leans and bends the knees
        if (e == Emote.HUG) {
            return p.plus(Joint.LEAN, how * Math.min(35, tall * 3)).plus(Joint.R_LEG, how * Math.min(25, tall * 2))
                    .plus(Joint.L_LEG, how * Math.min(25, tall * 2)).plus(Joint.R_KNEE, how * Math.min(50, tall * 4))
                    .plus(Joint.L_KNEE, how * Math.min(50, tall * 4));
        }
        double arm = Math.toDegrees(Math.asin(Math.max(-0.7, Math.min(0.7, up / 12))));
        return p.plus(Joint.R_OUT, how * arm).plus(Joint.LEAN, how * Math.min(25, tall * 1.5))
                .plus(Joint.R_LEG, how * Math.min(25, tall)).plus(Joint.L_LEG, how * Math.min(25, tall))
                .plus(Joint.R_KNEE, how * Math.min(50, tall * 2)).plus(Joint.L_KNEE, how * Math.min(50, tall * 2));
    }
}
