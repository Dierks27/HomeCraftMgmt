package com.dierks.homecraft.unicorn;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Which way a unicorn's horn points (0.68.1), pure: the way the player SEES its head point, not the way the server has
 * turned it. The horn is an item display and a horse is a mob, and a client turns the two quite differently, so a horn
 * that was simply given the server's direction every tick hung a block away from the head for a quarter of a second
 * whenever the unicorn turned round. What a 26.3 client does (from its own classes):
 *
 * <ul>
 *   <li><b>A horse on foot.</b> The server tells its place and direction only every third tick
 *   ({@link #HORSE_SENDS_EVERY}), and the client walks there in three even steps; while it moves, its body points where
 *   it has got to. A display is told every tick and turns in as many even steps as its teleport duration says. So on
 *   foot the horn is turned in the very tick the horse is told of ({@link #toldNow}), and takes the same three steps:
 *   the two turn as one, however sharp the turn.</li>
 *   <li><b>A horse with a rider.</b> Every client turns it with its rider, at once. The rider's own client is ahead of
 *   the server, so their horn takes the newest direction in one step. Everybody else sees the rider turn a moment
 *   later (told every second tick, two steps, and the horse a tick behind its rider), so theirs is given what the
 *   rider's was {@link #WATCHED_LATE} ticks ago.</li>
 *   <li><b>The neck.</b> A ridden horse bows and lifts its head with its rider's look, about the root of its neck. The
 *   horn goes with it ({@link #pose}). With the head level it is exactly where {@code horn_forward} and
 *   {@code horn_up} put it.</li>
 * </ul>
 *
 * <p><b>What it can't follow.</b> A client nods a moving horse's head with every stride (up to about 9 degrees each way,
 * so a tenth of a block at the horn) and throws it up when the horse rears. Where in its stride a horse is, each
 * client works out by itself and tells nobody, so no display the server moves can keep time with it: only a horn drawn
 * by the client, as part of the head, could.
 */
final class HornTurn {

    /** A horse's direction goes to the clients every this many ticks, and they take as many to turn it. */
    static final int HORSE_SENDS_EVERY = 3;
    /** Everyone but the rider sees a ridden horse this many ticks behind what the server has. */
    static final int WATCHED_LATE = 2;
    /** The root of the neck in vanilla's horse model, from where a rider sits: forward and up (blocks). */
    static final float NECK_FORWARD = 0.825f;
    static final float NECK_UP = -0.07f;

    /** While a horse grazes its head is bowed this far (degrees: from 30 to 125 in vanilla's model) ... */
    static final float GRAZING = 95f;
    /** ... and the root of its neck is this much lower (blocks). */
    static final float GRAZING_DROP = 0.48f;

    /** Where the horn stands (from the seat, its own forward) and how it is tilted. */
    record Pose(Vector3f place, Quaternionf turn) {
    }

    private final float[] yaws = new float[WATCHED_LATE + 1];
    private final float[] pitches = new float[WATCHED_LATE + 1];
    private boolean known;

    /**
     * Whether the clients are told in this tick where a horse that has lived {@code ticksLived} ticks has got to: the
     * first time before its first step, then every third tick. The server tells them early in its tick, after the
     * scheduler's tasks have run and before anything moves, so a task that asks this and turns the horn is in time.
     */
    static boolean toldNow(int ticksLived) {
        return Math.floorMod(ticksLived, HORSE_SENDS_EVERY) == 0;
    }

    /** One more tick with a rider: where they look now. */
    void look(float yaw, float pitch) {
        for (int i = known ? 1 : yaws.length; i < yaws.length; i++) {
            yaws[i - 1] = yaws[i];
            pitches[i - 1] = pitches[i];
        }
        for (int i = known ? yaws.length - 1 : 0; i < yaws.length; i++) {
            yaws[i] = yaw;
            pitches[i] = pitch;
        }
        known = true;
    }

    /** Nobody rides any more: the next rider starts afresh. */
    void forgetLook() {
        known = false;
    }

    /** The direction for the rider's own horn, or for the one everybody else sees. */
    float yaw(boolean riders) {
        return yaws[riders ? yaws.length - 1 : 0];
    }

    /** How far the head is bowed (degrees): half of how far the rider looks down, as vanilla has it. */
    float bow(boolean riders) {
        return pitches[riders ? pitches.length - 1 : 0] * 0.5f;
    }

    /**
     * The horn {@code forward} of the seat and {@code up} over it, leaning {@code tilt} (radians), its own foot
     * {@code lift} below its middle, on a head bowed by {@code bow} degrees.
     */
    static Pose pose(float forward, float up, float tilt, float lift, float bow) {
        Quaternionf lean = new Quaternionf().rotateX(tilt);
        Vector3f place = new Vector3f(0, up, forward).add(new Vector3f(0, lift, 0).rotate(lean));
        if (bow == 0f) {
            return new Pose(place, lean);
        }
        Quaternionf neck = new Quaternionf().rotateX((float) Math.toRadians(bow));
        Vector3f root = new Vector3f(0, NECK_UP, NECK_FORWARD);
        return new Pose(place.sub(root).rotate(neck).add(root), new Quaternionf(neck).mul(lean));
    }

    /** {@link #pose} on the head of a horse that grazes: bowed all the way and let down to the grass. */
    static Pose grazing(float forward, float up, float tilt, float lift) {
        Pose bowed = pose(forward, up, tilt, lift, GRAZING);
        return new Pose(bowed.place().sub(0, GRAZING_DROP, 0), bowed.turn());
    }
}
