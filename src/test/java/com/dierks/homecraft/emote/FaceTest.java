package com.dierks.homecraft.emote;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class FaceTest {

    private static final int SKIN = 0xE8C0A0;
    private static final int HAIR = 0x402818;

    /** A head: hair for two rows, eyes with a white and a pupil in row {@code eyes}, skin else. */
    private static int[] head(int eyes) {
        int[] h = new int[384];
        Arrays.fill(h, HAIR);
        for (int i = 16; i < 64; i++) {
            h[i] = SKIN;
        }
        if (eyes >= 0) {
            h[eyes * 8 + 1] = 0xFFFFFF;
            h[eyes * 8 + 2] = 0x3050A0;
            h[eyes * 8 + 5] = 0x3050A0;
            h[eyes * 8 + 6] = 0xFFFFFF;
        }
        return h;
    }

    @Test
    void theEyesAreFoundWhereTheyAre() {
        for (int row = 3; row <= 5; row++) {
            assertEquals(row, Face.eyes(head(row), SKIN));
        }
        assertEquals(-1, Face.eyes(head(-1), SKIN), "nobody's eyes");
    }

    @Test
    void closedEyesAreALineAndNothingElseChanges() {
        int[] own = head(4);
        int[] shut = Face.CLOSED.on(own);
        for (int i = 0; i < own.length; i++) {
            boolean eye = i == 33 || i == 34 || i == 37 || i == 38;
            if (eye) {
                assertNotEquals(own[i], shut[i], "at " + i);
            } else {
                assertEquals(own[i], shut[i], "at " + i);
            }
        }
        assertEquals(0xFFFFFF, own[33], "the skin itself is left alone");
    }

    @Test
    void aLaughHasAMouthAndOneWithoutEyesKeepsTheirFace() {
        int[] laugh = Face.LAUGH.on(head(4));
        assertNotEquals(SKIN, laugh[6 * 8 + 3]);
        assertNotEquals(SKIN, laugh[6 * 8 + 2]);
        assertArrayEquals(head(-1), Face.CLOSED.on(head(-1)));
        assertArrayEquals(head(4), Face.OWN.on(head(4)));
        for (Face f : Face.values()) { // whatever the skin is: only ever the front
            int[] all = f.on(new int[384]);
            for (int i = 64; i < all.length; i++) {
                assertEquals(0, all[i]);
            }
        }
    }
}
