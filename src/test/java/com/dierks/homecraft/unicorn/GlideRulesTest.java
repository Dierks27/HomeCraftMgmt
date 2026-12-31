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
        /** The ground under it, and whether its rider's game says that it stands there. */
        double floor = -1e9;
        boolean stands;

        void tick(double gravity, double speed, boolean forward) {
            vx = Math.abs(vx) < 0.003 ? 0 : vx; // (LivingEntity.aiStep: less than that is no movement at all)
            vy = Math.abs(vy) < 0.003 ? 0 : vy;
            vx += forward ? speed * 0.1 * 0.98 : 0;
            x += vx;
            stands = vy < 0 && y + vy <= floor;
            y += vy;
            if (stands) {
                y = floor;
                vy = 0;
            }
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
            h.tick(GlideRules.gravity(DOWN, true, false, -h.vy), GlideRules.speed(FORWARD), true);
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
            h.tick(GlideRules.gravity(DOWN, false, false, -h.vy), GlideRules.speed(FORWARD), false);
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
            h.tick(GlideRules.gravity(DOWN, i % 7 < 3, false, -h.vy), GlideRules.speed(FORWARD), i % 7 < 3);
            assertTrue(h.y < y);
            y = h.y;
        }
    }

    /**
     * Its fall may be stopped for a moment while its wings are open: it has landed and the news of it was missed, a cobweb held
     * it, a blast threw it up. Whatever the config says and however late the server hears of it, it falls again at once, and
     * on the ground its rider's game goes on saying that it stands.
     */
    @Test
    void itNeverHangsInTheAir() {
        for (double down = 1; down <= 10; down += 0.5) {
            double pace = Math.max(down, 3.1) / 20;
            for (int late = 0; late <= 8; late += 4) {
                for (double from : new double[]{0, 0.6, -0.002}) { // (upward)
                    Horse h = new Horse();
                    h.vy = from;
                    java.util.ArrayDeque<Double> heard = new java.util.ArrayDeque<>();
                    double y = 0;
                    double top = 0;
                    for (int i = 0; i < 100; i++) {
                        heard.add(-h.vy);
                        double fall = heard.size() > late ? heard.poll() : 0.14;
                        y = h.y;
                        h.tick(GlideRules.gravity(down, true, false, fall), GlideRules.speed(FORWARD), true);
                        top = Math.max(top, h.y);
                    }
                    assertTrue(h.y - y < -pace * 0.7, down + " down, " + late + " late, from " + from + ": " + (h.y - y));
                    assertTrue(top < 7, "and a blast is no lift: " + top);
                }
            }
            Horse h = new Horse();
            h.floor = 0;
            for (int i = 0; i < 100; i++) {
                h.tick(GlideRules.gravity(down, true, false, 0.14), GlideRules.speed(FORWARD), true); // (the feather's weight stays on)
                assertTrue(i < 1 || h.stands, "it stands there, tick " + i);
            }
        }
    }

    /** With a wall before it there is nothing to look at: down along it more than twice as quick, and no quicker than is gentle. */
    @Test
    void alongAWallItIsQuicker() {
        double wall = 49 * GlideRules.gravity(DOWN, true, true, 0.3) * 20;
        assertTrue(wall > DOWN * 2 && wall < 10, "blocks a second: " + wall);
    }

    /** A waterfall, a vine or a ledge on the way down is no landing; standing somewhere for two seconds is. */
    @Test
    void whoFloatsFloatsOnBehindAWaterfall() {
        int rests = 0;
        for (int i = 0; i < 5; i++) {
            rests = GlideRules.rests(rests, true, false, 0); // on a ledge
        }
        assertEquals(5, rests);
        assertEquals(0, GlideRules.rests(rests, false, false, 40), "off it again, high up: they float on");
        assertEquals(6, GlideRules.rests(rests, false, false, 0.8), "a hop is no way off");
        assertEquals(0, GlideRules.rests(0, false, false, 0.8), "not down yet");
        for (int i = 0; i < 500; i++) {
            rests = GlideRules.rests(rests, false, true, 40); // up and down a vine, for as long as they like
        }
        assertEquals(1, rests, "they hang there still");
        for (int i = 0; i < GlideRules.RESTS; i++) {
            rests = GlideRules.rests(rests, true, true, 0);
        }
        assertTrue(rests > GlideRules.RESTS, "down for good");
    }

    /**
     * The server throws out whoever hangs in the air: a horse that comes down less than a thirty-second of a block a tick for 80
     * ticks (more for a light one). Even the slowest glide the config allows is quicker than that.
     */
    @Test
    void itIsNeverTakenForFlying() {
        assertTrue(49 * GlideRules.LEAST > 0.03125 * 4);
        assertTrue(UnicornSettings.DEFAULTS.glideDown() / 20 > 0.03125 * 5);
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
