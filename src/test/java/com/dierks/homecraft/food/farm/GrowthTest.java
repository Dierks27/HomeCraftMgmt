package com.dierks.homecraft.food.farm;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, how a plant grows ({@link Growth}): one stage per step by the clock, about grow_minutes sprout to ripe; a plant
 * nobody looked at (an unloaded chunk, a server that was off) has caught up the moment it is looked at, keeping the time
 * it had toward its next stage; bone meal is one stage and starts the new stage's clock; picking goes back to flowering
 * (tomato, strawberry, chili) or to a sprout (lettuce, corn, rice).
 */
class GrowthTest {

    private static final long MIN = 60_000L;
    private static final Plant.Pos POS = new Plant.Pos("world", 10, 64, -3);

    private static Plant sprout(Crop c, long at) {
        return Plant.planted("world", POS.x(), POS.y(), POS.z(), c, UUID.randomUUID(), at);
    }

    @Test
    void aStepIsAThirdOfTheGrowingTimeGiveOrTakeAlittle() {
        long step = Growth.step(20, Crop.TOMATO, POS);
        double third = 20 * MIN / 3.0;
        assertTrue(step >= third * (1 - Growth.JITTER) && step <= third * (1 + Growth.JITTER), "about 6 2/3 minutes: " + step);
        assertEquals(step, Growth.step(20, Crop.TOMATO, POS), "the same place, the same step");
        assertTrue(Growth.step(20, Crop.CORN, POS) > Growth.step(20, Crop.LETTUCE, POS), "corn is slower than lettuce");
        assertEquals(Math.round(Growth.step(20, Crop.TOMATO, POS) * 2.0), Growth.step(40, Crop.TOMATO, POS), 1,
                "twice the minutes, twice the step");
    }

    @Test
    void neighboursDontAllRipenInTheSameSecond() {
        Set<Long> steps = new HashSet<>();
        for (int x = 0; x < 20; x++) {
            steps.add(Growth.step(20, Crop.RICE, new Plant.Pos("world", x, 64, 0)));
        }
        assertTrue(steps.size() > 15, "a row of rice ripens over a little while: " + steps.size());
    }

    @Test
    void oneStageEachStepUpToRipe() {
        long t0 = 1_000_000L;
        long step = 7 * MIN;
        Plant p = sprout(Crop.TOMATO, t0);
        assertEquals(0, Growth.stageAt(p, t0, step));
        assertEquals(0, Growth.stageAt(p, t0 + step - 1, step), "not a moment early");
        assertEquals(1, Growth.stageAt(p, t0 + step, step));
        assertEquals(2, Growth.stageAt(p, t0 + 2 * step + 5, step));
        assertEquals(3, Growth.stageAt(p, t0 + 3 * step, step), "ripe after three steps");
        assertEquals(3, Growth.stageAt(p, t0 + 300 * step, step), "and stays ripe");
        assertEquals(0, Growth.stageAt(p, t0 - 5 * step, step), "a clock set back never shrinks it");
        assertEquals(t0 + step, Growth.nextAt(p, step));
    }

    @Test
    void catchUpKeepsTheTimeTowardTheNextStage() {
        long t0 = 50_000L;
        long step = 5 * MIN;
        Plant p = sprout(Crop.STRAWBERRY, t0);
        // its chunk was unloaded for one and a half steps
        Plant later = Growth.now(p, t0 + step + step / 2, step);
        assertEquals(1, later.stage(), "caught up a stage");
        assertEquals(t0 + step, later.since(), "it reached stage 1 when it would have, not when it was looked at");
        assertEquals(t0 + 2 * step, Growth.nextAt(later, step), "so stage 2 comes on time");
        assertSame(later, Growth.now(later, t0 + step + 10, step), "nothing changes until then");
        // a server off for a day: ripe, and no next stage
        Plant ripe = Growth.now(p, t0 + 24 * 60 * MIN, step);
        assertEquals(Crop.RIPE, ripe.stage());
        assertEquals(Long.MAX_VALUE, Growth.nextAt(ripe, step));
    }

    @Test
    void boneMealIsOneStageAndStartsTheNewStagesClock() {
        long t0 = 0L;
        long step = 10 * MIN;
        Plant p = sprout(Crop.CORN, t0);
        Plant fed = Growth.boneMeal(p, t0 + MIN, step);
        assertEquals(1, fed.stage(), "one stage up");
        assertEquals(t0 + MIN, fed.since(), "from now");
        // fed again near the end of a step that had nearly grown it anyway: it counts the stage it had reached
        Plant twice = Growth.boneMeal(fed, t0 + MIN + step + 1, step);
        assertEquals(3, twice.stage(), "it had grown to 2 by itself, bone meal took it to 3");
        assertNull(Growth.boneMeal(twice, t0 + 2 * step, step), "ripe: bone meal isn't used");
        assertEquals(Crop.RIPE, Growth.boneMeal(Growth.boneMeal(Growth.boneMeal(p, 1, step), 2, step), 3, step).stage(),
                "three bone meal: ripe");
    }

    @Test
    void pickingGoesBackToFloweringOrStartsOver() {
        long step = 6 * MIN;
        for (Crop c : Crop.values()) {
            Plant ripe = sprout(c, 0).at(Crop.RIPE, 0);
            Plant picked = Growth.picked(ripe, 100 * MIN);
            assertEquals(100 * MIN, picked.since());
            if (c == Crop.TOMATO || c == Crop.STRAWBERRY || c == Crop.CHILI_PEPPER) {
                assertEquals(Crop.FLOWERING, picked.stage(), c + " grows back");
                assertTrue(c.regrows());
                assertEquals(Crop.RIPE, Growth.stageAt(picked, 100 * MIN + step, step), c + " ripe again a step later");
            } else {
                assertEquals(0, picked.stage(), c + " is planted again for you");
                assertTrue(!c.regrows());
            }
        }
    }

    @Test
    void anAdminsGrowIsOneStage() {
        Plant p = sprout(Crop.RICE, 0);
        assertEquals(1, Growth.grown(p, 5, MIN).stage());
        assertNull(Growth.grown(p.at(Crop.RIPE, 0), 5, MIN));
    }

    @Test
    void aStageOutsideTheRangeIsSqueezed() {
        assertEquals(Crop.RIPE, sprout(Crop.TOMATO, 0).at(9, 0).stage());
        assertEquals(0, sprout(Crop.TOMATO, 0).at(-2, 0).stage());
    }
}
