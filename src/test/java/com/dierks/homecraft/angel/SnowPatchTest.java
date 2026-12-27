package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Snow;
import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.angel.SnowPatch.Cell;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowPatchTest {

    private static Snow in(List<Cell> cells) {
        return new Snow() {
            @Override
            public double top(double x, double z) {
                for (Cell c : cells) {
                    if (c.x() == (int) Math.floor(x) && c.z() == (int) Math.floor(z)) {
                        return c.y() + SnowPatch.THICK;
                    }
                }
                return Double.NaN;
            }

            @Override
            public boolean clear(double x, double z, double top) {
                return true;
            }
        };
    }

    @Test
    void itIsRoundAndLiesOnItsOwnGround() {
        List<Cell> flat = SnowPatch.lay(100, -20, (x, z) -> 64);
        assertEquals(37, flat.size());
        assertTrue(flat.contains(new Cell(103, 64, -20)) && !flat.contains(new Cell(103, 64, -17)));
        List<Cell> step = SnowPatch.lay(0, 0, (x, z) -> x > 1 ? 65 : x < -2 ? 70 : 64);
        assertTrue(step.contains(new Cell(2, 65, 0)), "a step up");
        assertTrue(step.stream().noneMatch(c -> c.x() == -3), "but not on the roof next door");
        assertEquals(List.of(), SnowPatch.lay(0, 0, (x, z) -> x == 0 ? 64 : Double.NaN), "seven cells are no snow to lie in");
    }

    @Test
    void itIsWrittenDownWithTheAngelInIt() {
        List<Cell> cells = SnowPatch.lay(-5, 3, (x, z) -> x < -5 ? 63.9375 : 64);
        assertEquals(cells, SnowPatch.read(SnowPatch.write(cells)));
        assertEquals(List.of(new Cell(1, 2, 3)), SnowPatch.read("1,2.0,3;oops;4,5"));
        assertEquals(List.of(), SnowPatch.read(null));
    }

    /** The heart of it: whichever way she looks, wherever she stands, Dad fits beside her in it. */
    @Test
    void twoFitSideBySideInIt() {
        List<Cell> cells = SnowPatch.lay(0, 0, (x, z) -> 64);
        Snow snow = in(cells);
        for (float yaw = -180; yaw < 180; yaw += 15) {
            for (double[] stands : new double[][]{{0.5, 0.5}, {3.5, 0.5}, {-2.5, -1.5}, {0.5, -4}}) {
                Spot hers = AngelRules.find(SnowPatch.ways(cells, stands[0], 64, stands[1], yaw, 1), List.of(), snow, s -> true,
                        stands[0], stands[1]);
                assertNotNull(hers, "she fits, looking " + yaw);
                List<Spot> ways = SnowPatch.ways(cells, 0.5, 64, 2.5, yaw + 77, 1);
                Spot his = AngelRules.find(ways, List.of(hers), snow, s -> true, 0.5, 2.5);
                assertNotNull(his, "and so does he, " + yaw);
                assertNotNull(AngelRules.heart(new Angel(1, "w", hers, new UUID(1, 1), false, 1, 0, null),
                        new Angel(2, "w", his, new UUID(2, 2), false, 2, 0, null)), "with a heart, " + yaw);
            }
        }
    }

    /** She stands anywhere in it, and is beside her angel when she is up. */
    @Test
    void theyGetUpBesideTheirAngel() {
        List<Cell> cells = SnowPatch.lay(0, 0, (x, z) -> 64);
        Snow snow = in(cells);
        Random r = new Random(3);
        for (double size : new double[]{0.35, 1}) {
            for (int i = 0; i < 600; i++) {
                double x = 0.5 + 6 * r.nextDouble() - 3;
                double z = 0.5 + 6 * r.nextDouble() - 3;
                float yaw = 360 * r.nextFloat();
                List<Spot> ways = new ArrayList<>(SnowPatch.ways(cells, x, 64, z, yaw, size));
                ways.addAll(AngelRules.ways(x, 64, z, yaw, size, null));
                Spot s = AngelRules.find(ways, List.of(), snow, a -> true, x, z);
                assertNotNull(s);
                assertFalse(AngelRules.under(s, x, z), size + ": " + x + " " + z + " " + s);
            }
        }
    }

    @Test
    void itIsThinAtItsEdge() {
        List<Cell> cells = SnowPatch.lay(0, 0, (x, z) -> 64);
        Set<Cell> rim = SnowPatch.rim(cells);
        assertEquals(16, rim.size());
        assertTrue(rim.contains(new Cell(3, 64, 0)) && !rim.contains(new Cell(0, 64, 0)));
    }
}
