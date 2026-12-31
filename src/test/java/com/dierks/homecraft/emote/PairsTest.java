package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.Pose.Joint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Minecraft's yaw: 0 looks to +z, 90 to -x. */
class PairsTest {

    @Test
    void whoIsInFront() {
        assertEquals(0, Pairs.yaw(0, 3), 1e-6);
        assertEquals(90, Pairs.yaw(-3, 0), 1e-6);
        assertEquals(-20, Pairs.turn(10, 350), 1e-6);
        assertTrue(Pairs.before(0, 0.5, 4, 8, 50));
        assertFalse(Pairs.before(0, 0, -4, 8, 50), "behind");
        assertFalse(Pairs.before(0, 0, 9, 8, 50), "too far");
        assertTrue(Pairs.before(0, 0.1, -0.1, 8, 50), "right where they stand");
    }

    @Test
    void faceToFace() {
        assertTrue(Pairs.face(0, 180, 0, 0, 1.6, Pairs.HUG_NEAR));
        assertFalse(Pairs.face(0, 0, 0, 0, 1.6, Pairs.HUG_NEAR), "somebody who looks away isn't hugged");
        assertFalse(Pairs.face(0, 180, 0, 1, 1.6, Pairs.HUG_NEAR), "nor from a step up");
        assertFalse(Pairs.face(0, 180, 0, 0, 2.4, Pairs.HUG_NEAR));
    }

    @Test
    void aDadAndAChildMeetInTheMiddle() {
        Pose p = EmoteMoves.body(Emote.FIVE).at(9);
        assertSame(p, Pairs.fit(p, Emote.FIVE, 1, 1, 1), "two of a size do it as it is");
        Pose tall = Pairs.fit(p, Emote.FIVE, 1, 0.6, 1);
        Pose small = Pairs.fit(p, Emote.FIVE, 0.6, 1, 1);
        double before = p.hand(true, false).y - 0.6 * p.hand(true, false).y;
        double now = tall.hand(true, false).y - 0.6 * small.hand(true, false).y;
        assertTrue(Math.abs(now) < Math.abs(before) * 0.6, "the hands come nearer: " + before + " to " + now);
        assertTrue(tall.get(Joint.LEAN) > p.get(Joint.LEAN) && small.get(Joint.LEAN) == p.get(Joint.LEAN));
        Pose hug = Pairs.fit(EmoteMoves.body(Emote.HUG).at(20), Emote.HUG, 1.2, 0.6, 1);
        assertTrue(hug.get(Joint.LEAN) <= 38 + 1 && hug.get(Joint.R_KNEE) <= 50, "but not to the ground");
    }
}
