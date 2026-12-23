package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.GenRandom;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The layer templates (EVENTS-DROPPER-SPEC §B.1.3, §B.1.5 step 3): which blocks of a plate
 * start solid before the planner cuts the proven path through them.
 */
class LayerKitTest {

    private static final int N = DropperGeometry.INSIDE;

    @Test
    void plateTwinAndDecoyStartWallToWall() {
        for (LayerKit.Template t : new LayerKit.Template[]{LayerKit.Template.PLATE, LayerKit.Template.TWIN,
                LayerKit.Template.DECOY}) {
            assertEquals(N * N, LayerKit.solidCount(new LayerKit.Shape(t, 0, 0), N),
                    t + " starts as a whole plate: its holes are cut by the planner");
        }
    }

    @Test
    void aRingIsACentrePlateWithAnOpenBorder() {
        LayerKit.Shape ring = new LayerKit.Shape(LayerKit.Template.RING, 2, 0);
        assertFalse(ring.solid(0, 5, N), "the border along the wall is open");
        assertFalse(ring.solid(1, 5, N), "two wide");
        assertTrue(ring.solid(2, 5, N), "then the centre plate");
        assertTrue(ring.solid(8, 8, N), "to 2 from the far wall");
        assertFalse(ring.solid(9, 8, N), "and open again");
        assertEquals(7 * 7, LayerKit.solidCount(ring, N), "a 7 x 7 centre");
        assertEquals("RING/2", ring.describe(), "for the admin line");
    }

    @Test
    void barsAreTwoSolidThenOneOpenAcrossTheShaft() {
        LayerKit.Shape bars = new LayerKit.Shape(LayerKit.Template.BARS, 0, 0);
        assertTrue(bars.solid(0, 3, N) && bars.solid(1, 3, N), "two solid");
        assertFalse(bars.solid(2, 3, N), "one open");
        assertTrue(bars.solid(2, 3, N) == bars.solid(2, 7, N), "running the whole way along z");
        assertEquals("BARS/x", bars.describe(), "bars stepping along x");
        LayerKit.Shape other = new LayerKit.Shape(LayerKit.Template.BARS, 1, 0);
        assertFalse(other.solid(3, 2, N), "the other axis: open where j is 2");
        assertEquals("BARS/z", other.describe(), "stepping along z");
    }

    @Test
    void aCrossIsTwoThreeWideBarsWithOpenQuarters() {
        LayerKit.Shape cross = new LayerKit.Shape(LayerKit.Template.CROSS, 5, 5);
        assertTrue(cross.solid(4, 0, N) && cross.solid(6, 10, N), "the bar along z, three wide round 5");
        assertTrue(cross.solid(0, 4, N) && cross.solid(10, 6, N), "and the bar along x");
        assertFalse(cross.solid(1, 1, N), "an open quarter");
        assertEquals(2 * 3 * N - 9, LayerKit.solidCount(cross, N), "two bars of 3 x 11 sharing a 3 x 3 middle");
    }

    @Test
    void aCheckerIsTwoByTwoSquaresByTurns() {
        LayerKit.Shape c = new LayerKit.Shape(LayerKit.Template.CHECKER, 0, 0);
        assertTrue(c.solid(0, 0, N) && c.solid(1, 1, N), "the first square solid");
        assertFalse(c.solid(2, 0, N) || c.solid(0, 3, N), "its neighbours open");
        assertTrue(c.solid(2, 2, N), "and the next diagonal solid");
        LayerKit.Shape flipped = new LayerKit.Shape(LayerKit.Template.CHECKER, 1, 0);
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                assertTrue(c.solid(i, j, N) != flipped.solid(i, j, N),
                        "the other phase is the exact opposite at " + i + "," + j);
            }
        }
    }

    @Test
    void theDrawnParametersStayInsideTheShaftAndFollowTheSeed() {
        GenRandom a = new GenRandom(42);
        GenRandom b = new GenRandom(42);
        boolean farCross = false;
        for (int k = 0; k < 400; k++) {
            int n = k % 2 == 0 ? N : DropperGeometry.WIDE;
            for (LayerKit.Template t : LayerKit.Template.values()) {
                LayerKit.Shape s = LayerKit.shape(t, a, n);
                assertEquals(s, LayerKit.shape(t, b, n), "the same stream draws the same shape");
                switch (t) {
                    case RING -> assertTrue(s.a() >= 1 && s.a() <= 2, "a ring's border is 1 or 2 wide: " + s);
                    case CROSS -> {
                        assertTrue(s.a() >= 3 && s.a() <= n - 4 && s.b() >= 3 && s.b() <= n - 4,
                                "a cross's middle keeps its bars off the walls: " + s);
                        farCross |= s.a() == DropperGeometry.WIDE - 4;
                    }
                    case PICTURE -> assertTrue(s.a() >= 0 && s.a() < 4, "one of four pictures: " + s);
                    case BARS -> assertTrue(s.a() >= 0 && s.a() <= 1 && s.b() >= 0 && s.b() <= 2, "bars: " + s);
                    default -> assertTrue(LayerKit.solidCount(s, N) > 0, t + " leaves something solid");
                }
            }
        }
        assertTrue(farCross, "in a wide shaft a cross may stand as far over as 11");
    }

    // ---- pictures ---------------------------------------------------------------------------------------

    @Test
    void everyPictureIsThirteenASideWithItsMiddleOpenAndMostOfItSolid() {
        assertEquals(List.of("snowflake", "flower", "star", "heart"), LayerKit.PICTURE_NAMES, "the four pictures");
        assertEquals(4, LayerKit.PICTURES.size(), "each drawn");
        for (int which = 0; which < 4; which++) {
            String name = LayerKit.PICTURE_NAMES.get(which);
            int solid = 0;
            for (int row = 0; row < 13; row++) {
                String line = LayerKit.PICTURES.get(which).get(row);
                assertEquals(13, line.length(), name + ": 13 blocks a row");
                assertEquals(line, new StringBuilder(line).reverse().toString(), name + ": the same left and right");
                solid += (int) line.chars().filter(c -> c == '#').count();
            }
            assertEquals(13, LayerKit.PICTURES.get(which).size(), name + ": 13 rows");
            assertTrue(solid >= 60, name + ": enough of it to see: " + solid);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    assertFalse(LayerKit.picture(which, DropProgram.Dir.S, dx, dz), name + ": its middle is the way down");
                }
            }
            assertFalse(LayerKit.picture(which, DropProgram.Dir.S, 7, 0), name + ": nothing past its edge");
        }
        assertEquals("PICTURE/heart", new LayerKit.Shape(LayerKit.Template.PICTURE, 3, 0).describe(), "for the admin line");
    }

    @Test
    void aPictureStandsUprightForWhoeverIsOnTheLedge() {
        int heart = 3;
        // the heart's point is its bottom: the side nearest the ledge
        assertTrue(LayerKit.picture(heart, DropProgram.Dir.S, 0, -6), "facing south, the ledge is north of it");
        assertFalse(LayerKit.picture(heart, DropProgram.Dir.S, 0, 6), "and the notch is away from the ledge");
        assertTrue(LayerKit.picture(heart, DropProgram.Dir.N, 0, 6), "facing north");
        assertTrue(LayerKit.picture(heart, DropProgram.Dir.E, -6, 0), "facing east");
        assertTrue(LayerKit.picture(heart, DropProgram.Dir.W, 6, 0), "facing west");
    }
}
