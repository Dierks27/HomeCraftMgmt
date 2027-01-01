package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.hideout.OutField.At;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The playground: a square on whole blocks; near past the edge is put back, far off is gone. */
class OutFieldTest {

    @Test
    void theEdgeRunsBetweenBlocksWhereverTheLeaderStands() {
        for (double x : new double[]{100.0, 100.3, 100.99}) {
            OutField f = OutField.round(x, -7.2, 16);
            assertEquals(100.5, f.midX());
            assertEquals(-7.5, f.midZ());
            assertEquals(33, f.size(), "sixteen blocks to every side and the one they stand on");
            assertEquals(At.IN, f.at(84.0, -7.5), "the last block's far side");
            assertEquals(At.OVER, f.at(83.9, -7.5));
        }
    }

    @Test
    void aSquareSoACornerIsInside() {
        OutField f = OutField.round(0, 0, 28);
        assertEquals(At.IN, f.at(28.9, -27.9));
        assertEquals(At.OVER, f.at(29.1, 0));
        assertEquals(At.OVER, f.at(0.5, 29 + OutField.NEAR), "a pearl: put back");
        assertEquals(At.GONE, f.at(0.5, 29.1 + OutField.NEAR), "off home by a command: out of the round");
    }
}
