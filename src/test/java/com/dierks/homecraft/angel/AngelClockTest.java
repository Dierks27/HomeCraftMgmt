package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelClock.Do;
import com.dierks.homecraft.angel.AngelClock.Eyes;
import com.dierks.homecraft.angel.AngelRules.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AngelClockTest {

    @Test
    void itTakesAboutFiveSecondsAndEverythingHappensOnceAndInOrder() {
        List<Do> all = new ArrayList<>();
        for (int t = 0; t < 400; t++) {
            all.addAll(List.of(AngelClock.at(t)));
        }
        assertEquals(List.of(Do.EYES_AWAY, Do.TURN, Do.SEE, Do.LEAN, Do.DOWN, Do.THUMP, Do.OUT, Do.IN, Do.GROW, Do.OUT, Do.IN,
                Do.WHOLE, Do.OUT, Do.IN, Do.SIT, Do.STAND, Do.UNSEE, Do.LOOK, Do.HOME), all);
        assertTrue(AngelClock.HOME >= 80 && AngelClock.HOME <= 120, AngelClock.HOME + " ticks");
        assertTrue(AngelClock.HOME < AwayCamera.LONGEST, "and the watchdog never bites a good one");
    }

    @Test
    void theEyesGoOutOfTheHeadOverTheFaceAndHomeAgain() {
        for (double size : new double[]{0.35, 1, 2.5}) {
            Spot s = new Spot(5, 64.125, 5 + 1.455 * size, 20, size);
            Eyes own = new Eyes(5, 64 + 1.62 * size, 5, 380 - 370, 12);
            Eyes over = AngelClock.over(s, 1);
            Eyes last = AngelClock.look(own.x(), own.y(), own.z(), s.x(), s.y(), s.z());
            Eyes was = own;
            Eyes end = null;
            for (int t = 0; t <= AngelClock.HOME; t++) {
                Eyes e = AngelClock.eyes(t, own, last, over, s, 1);
                if (e == null) {
                    continue;
                }
                double step = Math.sqrt(sq(e.x() - was.x()) + sq(e.y() - was.y()) + sq(e.z() - was.z()));
                assertTrue(step < 1.4 * Math.max(1, size), "no jump: " + step + " at " + t);
                assertTrue(Math.abs(e.yaw() - was.yaw()) < 40, "no spin");
                was = e;
                if (t == AngelClock.AWAY + AngelClock.GLIDE - 1) {
                    near(over, e);
                }
                end = e;
            }
            near(last, end);
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    private static void near(Eyes a, Eyes b) {
        assertEquals(a.x(), b.x(), 1e-6);
        assertEquals(a.y(), b.y(), 1e-6);
        assertEquals(a.z(), b.z(), 1e-6);
        assertEquals(a.pitch(), b.pitch(), 1e-3);
        assertEquals(0, AngelClock.turn(a.yaw(), b.yaw()), 1e-3);
    }

    @Test
    void whenItIsOverTheyLookAtTheirAngel() {
        Eyes e = AngelClock.look(0, 65.62, 0, 0, 64, 1.455); // to the south
        assertEquals(0, e.yaw(), 1e-3);
        assertEquals(48, e.pitch(), 1);
        assertEquals(-90, AngelClock.look(0, 65, 0, 3, 64, 0).yaw(), 1e-3, "east");
    }

    @Test
    void theShortWayRound() {
        assertEquals(20, AngelClock.turn(170, -170), 1e-9);
        assertEquals(-20, AngelClock.turn(-170, 170), 1e-9);
    }
}
