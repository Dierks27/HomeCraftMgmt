package com.dierks.homecraft.unicorn;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * One unicorn in the air: told by where it has been each tick whether it falls, it is made a feather while it does
 * ({@link GlideRules}) and a horse again when it lands. Only the horse's own attributes are ever changed, and a unicorn is
 * never saved, so nothing of a glide outlives it.
 */
final class UnicornGlide {

    /** What a tick brought. */
    enum Now {
        /** It stands, walks, jumps or swims. */
        NOTHING,
        /** The wings have just caught the air. */
        BEGAN,
        GLIDES,
        /** It has just come down out of a glide. */
        LANDED
    }

    /** How far down the ground is looked for (blocks). */
    private static final double LOOKS = 8;
    /** Its feet, from its middle (blocks): the ground is looked for under each, so that an edge holds it. */
    private static final double FOOT = 0.66;
    /** It moves as it did on average over this many ticks: a rider's game is heard of now twice in a tick and now not at all. */
    private static final int OVER = 3;
    /** ... and how fast it glides is told over this many: slowly enough that no hitch of a line looks like a fall or a halt. */
    private static final int LONG = 10;

    private final Location[] been = new Location[LONG + 1];
    private boolean gliding;
    /** In how many more steps its fall is slowed ({@link GlideRules#caught}). */
    private int catching;
    private int since;
    /** For how many ticks the ground has been right under it, and it has been held up while its rider holds on. */
    private int near;
    private int held;
    /** How high it was when the wings opened. */
    private double from;

    boolean gliding() {
        return gliding;
    }

    /** For how long it has been gliding (ticks). */
    int since() {
        return since;
    }

    /** Whether its rider holds on and it gets no further. */
    boolean heldUp() {
        return held >= GlideRules.HELD_UP;
    }

    /** It starts afresh with that, somewhere else. */
    void letOn() {
        held = 0;
    }

    /** How far it has come down since the wings opened (blocks). */
    double fallen(AbstractHorse h) {
        return from - h.getY();
    }

    /** One tick. {@code rider}: who holds the reins, or null. */
    Now tick(AbstractHorse h, Player rider, UnicornSettings s) {
        Location at = h.getLocation();
        if (been[LONG] == null || !been[LONG].getWorld().equals(at.getWorld()) || been[LONG].distanceSquared(at) > 100) {
            java.util.Arrays.fill(been, at);
        }
        System.arraycopy(been, 1, been, 0, LONG);
        been[LONG] = at;
        Vector moves = at.toVector().subtract(been[LONG - OVER].toVector()).multiply(1.0 / OVER);
        boolean wet = h.isInWater() || h.isInLava();
        boolean forward = rider != null && rider.getCurrentInput().isForward();
        held = forward && Math.hypot(moves.getX(), moves.getZ()) < GlideRules.HARDLY ? held + 1 : 0;
        if (!gliding) {
            double fall = -moves.getY();
            if (!GlideRules.opens(s.glide(), h.isOnGround(), wet, fall, LOOKS)
                    || !GlideRules.opens(s.glide(), false, false, fall, air(h))) {
                return Now.NOTHING; // (the ground is looked for only while it falls)
            }
            gliding = true;
            catching = GlideRules.STEPS;
            since = 0;
            near = 0;
            from = at.getY();
            feather(h, forward, s.glideDown() / 20, s, LOOKS);
            return Now.BEGAN;
        }
        since++;
        double air = air(h);
        // Its rider's game says that it stands: once at least, and it may be missed. So the ground itself is asked too.
        near = air < GlideRules.DOWN ? near + 1 : 0;
        if (h.isOnGround() || near >= GlideRules.DOWN_FOR || wet || !s.glide()) {
            gliding = false;
            walk(h, s);
            return Now.LANDED;
        }
        double pace = s.glideDown() / 20;
        double falls = since < LONG ? pace : (been[0].getY() - at.getY()) / LONG;
        if (catching == 0 && forward && !heldUp() && falls > pace * GlideRules.QUICK) {
            catching = GlideRules.STEPS; // it was heard of too late, or fell on before it was caught
        }
        if (catching > 0 && !HornTurn.toldNow(h.getTicksLived())) {
            // Never in a tick the clients are told of it anyway: the server knows nothing of a ridden horse's own way
            // and would tell the rider's game a moment later that it stands still.
            double fall = since < LONG ? -moves.getY() : Math.min(falls, -moves.getY());
            double slow = GlideRules.caught(fall, s.glideDown(), catching--);
            if (slow < fall) {
                // (never quicker on than it glides: after a hitch several steps of its rider's come at once)
                double on = Math.min(1, s.glideForward() / 20 / Math.max(1e-6, Math.hypot(moves.getX(), moves.getZ())));
                h.setVelocity(moves.multiply(on * GlideRules.RUN_KEPT).setY(-slow));
            }
        }
        feather(h, forward, falls, s, air);
        return Now.GLIDES;
    }

    private void feather(AbstractHorse h, boolean forward, double fall, UnicornSettings s, double air) {
        UnicornService.set(h, Attribute.GRAVITY, GlideRules.gravity(s.glideDown(), forward, heldUp(), fall));
        UnicornService.set(h, Attribute.MOVEMENT_SPEED, air > GlideRules.FLARE
                ? Math.max(s.speed(), GlideRules.speed(s.glideForward())) : s.speed());
    }

    /** Its legs again: the weight and the pace it has on the ground. */
    static void walk(AbstractHorse h, UnicornSettings s) {
        UnicornService.set(h, Attribute.GRAVITY, s.glide() ? GlideRules.GENTLE_GRAVITY : GlideRules.HORSE_GRAVITY);
        UnicornService.set(h, Attribute.MOVEMENT_SPEED, s.speed());
    }

    /** How much air is under {@code h}: from its feet to the first thing or water under any of them, {@link #LOOKS} at most. */
    private static double air(AbstractHorse h) {
        double least = LOOKS;
        for (int foot = 0; foot < 5; foot++) {
            double dx = foot == 4 ? 0 : (foot & 1) == 0 ? FOOT : -FOOT;
            double dz = foot == 4 ? 0 : (foot & 2) == 0 ? FOOT : -FOOT;
            least = Math.min(least, air(h.getLocation().add(dx, 0, dz)));
        }
        return least;
    }

    /** How much air is under a place, {@link #LOOKS} at most. */
    static double air(Location at) {
        World w = at.getWorld();
        if (!w.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            return LOOKS;
        }
        RayTraceResult hit = w.rayTraceBlocks(at.clone().add(0, 0.05, 0), new Vector(0, -1, 0), LOOKS,
                FluidCollisionMode.ALWAYS, true);
        return hit == null ? LOOKS : Math.max(0, at.getY() - hit.getHitPosition().getY());
    }

    /** Who holds the reins of {@code h}, or null. */
    static Player rider(AbstractHorse h) {
        for (Entity e : h.getPassengers()) {
            if (e instanceof Player p) {
                return p;
            }
        }
        return null;
    }
}
