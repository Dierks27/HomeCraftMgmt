package com.dierks.homecraft.unicorn;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the wings are held: folded at the flanks, open and slowly beating, and never a jerk between. */
class WingBeatTest {

    /** Where the tip of the left wing is, from the seat: outward, up, forward. */
    private static Vector3f tip(WingBeat.Pose p) {
        return new Vector3f(2.6f, 0.4f, 0f).mul(p.size()).rotate(p.turn()).add(p.place());
    }

    @Test
    void theyOpenAndFoldAndThenLieStill() {
        WingBeat b = new WingBeat();
        assertTrue(b.still());
        assertFalse(b.wide());
        b.open();
        for (int t = 0; t < WingBeat.OPENS; t += WingBeat.EVERY) {
            assertFalse(b.still());
            b.next();
        }
        assertEquals(1f, b.now().size(), 1e-6);
        b.fold();
        for (int t = 0; t < WingBeat.FOLDS; t += WingBeat.EVERY) {
            assertFalse(b.still());
            b.next();
        }
        assertTrue(b.still(), "folded: nobody is told anything any more");
        assertEquals(WingBeat.SMALL, b.now().size(), 1e-6);
    }

    /** Open they reach out to the side; folded they lie along the body, behind the shoulder and no higher than her. */
    @Test
    void whereTheyAre() {
        Vector3f open = tip(WingBeat.pose(1, WingBeat.HELD, 0));
        assertTrue(open.x > 2.3, "out: " + open);
        assertTrue(open.y > 0.4 && open.y < 1.4, "a little up: " + open);
        Vector3f folded = tip(WingBeat.pose(0, WingBeat.HELD, 0));
        assertTrue(folded.x < 0.8 && folded.x > 0.3, "at the flank: " + folded);
        assertTrue(folded.z < -0.7, "back along the body: " + folded);
        assertTrue(folded.y < 0.6, "she sees over them: " + folded);
    }

    @Test
    void aBeatGoesUpAndDownAndThenTheyAreHeldALongWhile() {
        double most = -90;
        double least = 90;
        for (int t = 0; t < WingBeat.BEAT; t++) {
            most = Math.max(most, WingBeat.lift(t));
            least = Math.min(least, WingBeat.lift(t));
        }
        assertTrue(most > 30 && most < 50, "up: " + most);
        assertTrue(least < 0 && least > -25, "down, never into the way of its legs: " + least);
        for (int t = WingBeat.BEAT; t < WingBeat.BEAT + WingBeat.REST; t++) {
            assertEquals(WingBeat.HELD, WingBeat.lift(t), 3);
        }
        assertEquals(0, (WingBeat.BEAT + WingBeat.REST) % WingBeat.EVERY, "a beat begins on a step");
    }

    /** From one step to the next the tip never leaps, whatever begins when. */
    @Test
    void noJerks() {
        WingBeat b = new WingBeat();
        Vector3f before = tip(b.now());
        for (int step = 0; step < 200; step++) {
            if (step == 3 || step == 90) {
                b.open();
            } else if (step == 60 || step == 93) {
                b.fold();
            }
            Vector3f at = tip(b.next());
            assertTrue(at.distance(before) < 1.75, "step " + step + ": " + at.distance(before));
            before = at;
        }
    }

    @Test
    void theRightOneIsTheReflection() {
        WingBeat.Pose left = WingBeat.pose(0.4, 25, 0);
        WingBeat.Pose right = left.mirrored();
        Vector3f l = new Vector3f(1.3f, 0.2f, -0.6f).rotate(left.turn()).add(left.place());
        Vector3f r = new Vector3f(-1.3f, 0.2f, -0.6f).rotate(new Quaternionf(right.turn())).add(right.place());
        assertEquals(-l.x, r.x, 1e-5);
        assertEquals(l.y, r.y, 1e-5);
        assertEquals(l.z, r.z, 1e-5);
    }
}
