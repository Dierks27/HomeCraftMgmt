package com.dierks.homecraft.games.castle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fox in {@link TeaMemory}'s model: nobody goes without two courses, and the last ones are hard for grown-ups. */
class TeaMemoryTest {

    @Test
    void theFoxIsForGrownUps() {
        double[] one = TeaMemory.reached(1500, TeaMemory.GROWN);
        double[] two = TeaMemory.reached(1500, TeaMemory.GROWN, TeaMemory.GROWN);
        double[] small = TeaMemory.reached(1500, TeaMemory.FOUR);
        System.out.println(TeaMemory.line("grown-up", one) + "\n" + TeaMemory.line("two grown-ups", two) + "\n"
                + TeaMemory.line("small child alone", small));
        for (double[] who : new double[][]{one, two, small}) {
            assertEquals(1, who[1], 1e-9, "the first two courses can't be lost");
        }
        assertTrue(one[3] > 0.35, "the medal can be won: " + one[3]);
        assertTrue(one[6] < 0.4, "all seven are something to talk about: " + one[6]);
        assertTrue(two[6] < 0.75, "for two as well: " + two[6]);
        assertTrue(two[6] > one[6], "two who talk get further");
    }
}
