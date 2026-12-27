package com.dierks.homecraft.pack;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The three faces Lady Thimble may get: she looks straight ahead, and nothing of an eye shows when it is shut. */
class ThimbleFaceTest {

    private static final int WHITE = 0xFFF8EE;
    private static final int LIGHT = 0xFFFFFF;

    private static int dot(int[] face, int x, int y) {
        return face[y * 16 + x] & 0xFFFFFF;
    }

    @ParameterizedTest
    @EnumSource(value = ThimbleFace.class, names = "TODAY", mode = EnumSource.Mode.EXCLUDE)
    void sheLooksStraightAhead(ThimbleFace f) {
        SkinCanvas c = new SkinCanvas(true);
        f.paint(c);
        int[] face = FaceArt.front(c);
        int[] lids = f.lids();
        int lights = 0;
        for (int y = 6; y < 10; y++) {
            for (int x = 0; x < 16; x++) {
                String at = f + ", " + x + ", " + y;
                boolean white = dot(face, x, y) == WHITE;
                assertEquals(white, dot(face, 15 - x, y) == WHITE, at + ": one eye is the other's mirror");
                if (x < 7) { // as much white outside the iris as inside it
                    assertEquals(white, dot(face, 6 - x, y) == WHITE, at + ": the iris is in the middle of the eye");
                }
                if (white || dot(face, x, y) == LIGHT) {
                    assertNotEquals(0, lids[y * 16 + x] >>> 24, at + ": the lid covers it");
                }
                lights += dot(face, x, y) == LIGHT ? 1 : 0;
            }
        }
        assertEquals(2, lights, f + ": one light in each eye");
    }
}
