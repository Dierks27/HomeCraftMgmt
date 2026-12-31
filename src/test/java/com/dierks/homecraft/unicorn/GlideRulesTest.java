package com.dierks.homecraft.unicorn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The glide on a rider's game written out here by its own rules (26.3's {@code LivingEntity.travelInAir} and
 * {@code AbstractHorse.getRiddenInput}): the horse is moved there, and the server only says how heavy and how quick it is.
 */
class GlideRulesTest {

    private static final double DOWN = UnicornSettings.DEFAULTS.glideDown();
    private static final double FORWARD = UnicornSettings.DEFAULTS.glideForward();

    /** A ridden horse in the air. */
    private static final class Horse {
        double x;
        double y;
        double vx;
        double vy;

        void tick(double gravity, double speed, boolean forward) {
            vx += forward ? speed * 0.1 * 0.98 : 0;
            x += vx;
            y += vy;
            vy = (vy - gravity) * 0.98;
            vx *= 0.91;
        }
    }

    @Test
    void itOpensItsWingsInAFallAndNotInAStep() {
        assertTrue(GlideRules.opens(true, false, false, 0.2, 8));
        assertFalse(GlideRules.opens(true, false, false, 0.2, 2), "down a step of two blocks it just steps");
        assertFalse(GlideRules.opens(true, false, false, 0.0, 8), "at the top of a jump");
        assertFalse(GlideRules.opens(true, false, false, -0.4, 8), "going up");
        assertFalse(GlideRules.opens(true, true, false, 0.2, 8), "on the ground");
        assertFalse(GlideRules.opens(true, false, true, 0.2, 8), "in the water");
        assertFalse(GlideRules.opens(false, false, false, 0.2, 8), "switched off");
    }

    /** Three blocks on for every one down: off a mountain and into the town at its foot, about as quick as it runs. */
    @Test
    void itComesDownSlowlyAndFarForward() {
        Horse h = new Horse();
        h.vx = 0.4;
        h.vy = -DOWN / 20;
        int ticks = 0;
        while (h.y > -60) {
            h.tick(GlideRules.gravity(DOWN, true), GlideRules.speed(FORWARD), true);
            ticks++;
        }
        assertEquals(DOWN, 60 / (ticks / 20.0), 0.15, "blocks down a second");
        assertEquals(FORWARD, h.x / (ticks / 20.0), 0.3, "and on");
        assertEquals(3, h.x / 60, 0.2);
    }

    /** Let go of the key it comes down where it is, a good deal quicker, and never quickly. */
    @Test
    void whoLetsGoComesDownWhereTheyAre() {
        Horse h = new Horse();
        h.vx = 0.42;
        h.vy = -DOWN / 20;
        for (int i = 0; i < 200; i++) {
            h.tick(GlideRules.gravity(DOWN, false), GlideRules.speed(FORWARD), false);
        }
        assertTrue(h.x < 5, "it has stopped: " + h.x);
        assertEquals(DOWN * GlideRules.LETS_GO, -h.vy * 20, 0.3);
    }

    /** No flight: once it glides, no tick takes it up again, whatever its rider does. */
    @Test
    void itNeverRises() {
        assertTrue(GlideRules.gravity(1.5) > 0);
        assertTrue(GlideRules.caught(0.6, DOWN, 1) > 0);
        Horse h = new Horse();
        h.vy = -GlideRules.caught(0.5, DOWN, 1);
        double y = 0;
        for (int i = 0; i < 500; i++) {
            h.tick(GlideRules.gravity(DOWN, i % 7 < 3), GlideRules.speed(FORWARD), i % 7 < 3);
            assertTrue(h.y < y);
            y = h.y;
        }
    }

    /**
     * The server throws out whoever hangs in the air: a horse that comes down less than a thirty-second of a block a tick for 80
     * ticks (more for a light one). Even the slowest glide the config allows is quicker than that.
     */
    @Test
    void itIsNeverTakenForFlying() {
        assertTrue(1.5 / 20 > 0.03125 * 2);
        assertTrue(UnicornSettings.DEFAULTS.glideDown() / 20 > 0.03125 * 4);
    }

    @Test
    void theWingsCatchTheAirOnlyWhenItFallsFast() {
        double fall = 0.5;
        for (int steps = GlideRules.STEPS; steps > 0; steps--) { // no step is a jolt
            double next = GlideRules.caught(fall, DOWN, steps);
            assertTrue(next < fall && fall - next < 0.13, "from " + fall + " to " + next);
            fall = next;
        }
        assertEquals(DOWN / 20 * 1.1, fall, 1e-9);
        assertEquals(0.05, GlideRules.caught(0.05, DOWN, 3), "never pushed down");
    }

    /**
     * The shipped jump with its lighter weight. A key held as long as you like is a jump of 0.756 of the whole (the client's
     * {@code LocalPlayer} and {@code getPlayerJumpPendingScale}): three blocks then, and about five let go at the right moment.
     */
    @Test
    void theJumpIsHigherAndSofter() {
        double strength = UnicornSettings.DEFAULTS.jump() * GlideRules.SPRING;
        assertTrue(jump(strength * 0.756) > 3 && jump(strength * 0.756) < 3.6, "held: " + jump(strength * 0.756));
        assertTrue(jump(strength) > 4.5 && jump(strength) < 5.5, "just right: " + jump(strength));
        assertTrue(GlideRules.GENTLE_GRAVITY < GlideRules.HORSE_GRAVITY);
    }

    private static double jump(double strength) {
        double height = 0;
        for (double v = strength; v > 0; v = (v - GlideRules.GENTLE_GRAVITY) * 0.98) {
            height += v;
        }
        return height;
    }

    @Test
    void whoLeavesItInTheAirFloats() {
        assertTrue(GlideRules.floats(true, false, 8));
        assertFalse(GlideRules.floats(true, false, 1.0), "off its back is no fall");
        assertFalse(GlideRules.floats(true, true, 8));
        assertFalse(GlideRules.floats(false, false, 8), "switched off");
    }
}
