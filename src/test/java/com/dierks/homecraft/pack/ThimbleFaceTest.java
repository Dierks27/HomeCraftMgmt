package com.dierks.homecraft.pack;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The three faces Lady Thimble may get: she looks straight ahead, and nothing of an eye shows when it is shut. */
class ThimbleFaceTest {

    private static final int WHITE = 0xFFF8EE;

    private static boolean white(int[] face, int x, int y) {
        return (face[y * 16 + x] & 0xFFFFFF) == WHITE;
    }

    @ParameterizedTest
    @EnumSource(value = ThimbleFace.class, names = "TODAY", mode = EnumSource.Mode.EXCLUDE)
    void sheLooksStraightAhead(ThimbleFace f) {
        SkinCanvas c = new SkinCanvas(true);
        f.paint(c);
        int[] face = FaceArt.front(c);
        int[] lids = f.lids();
        for (int y = 6; y < 11; y++) {
            for (int x = 0; x < 16; x++) {
                assertEquals(white(face, x, y), white(face, 15 - x, y), f + ": one eye is the other's mirror, " + x + ", " + y);
                if (white(face, x, y)) {
                    assertNotEquals(0, lids[y * 16 + x] >>> 24, f + ": the lid covers the white, " + x + ", " + y);
                }
            }
            for (int x = 0; x < 8; x++) { // as much white outside the iris as inside it
                if (white(face, x, y)) {
                    int mirror = (f == ThimbleFace.C ? 7 : 6) - x;
                    assertEquals(true, white(face, mirror, y), f + ": the iris is in the middle of the eye, " + x + ", " + y);
                }
            }
        }
    }
}
