package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pip drawn finer is still Pip: what a child knows him by is where it was, in the colours it had. */
class PipArtTest {

    private static final PeopleArt.Made PIP = PipArt.made();

    private static void near(int want, int got, int much, String what) {
        for (int s = 0; s <= 16; s += 8) {
            assertTrue(Math.abs((want >> s & 255) - (got >> s & 255)) <= much, what + ": " + Integer.toHexString(got));
        }
    }

    @Test
    void hisFaceIsWhereItWas() {
        SkinCanvas.Panel face = PIP.skin().panel(Part.HEAD, Side.FRONT);
        for (int y = 8; y < 10; y++) {
            for (int i = 0; i < 2; i++) {
                assertEquals(0xFFFFFF, face.seen(2 + i, y), "the whites, outside");
                assertEquals(0xFFFFFF, face.seen(12 + i, y), "the whites, outside");
                assertEquals(0, face.seen(4 + i, y), "the blacks, inside");
                assertEquals(0, face.seen(10 + i, y), "the blacks, inside");
            }
        }
        for (int x = 0; x < 16; x++) {
            near(0x303030, face.seen(x, 7), 0x18, "a straight fringe, down to his eyes");
            near(0xE08E50, face.seen(x, 10), 0x1C, "his own skin under them");
        }
        near(0x774320, face.seen(7, 13), 0x10, "his mouth");
        near(0x774320, face.seen(8, 12), 0x10, "his mouth");
        for (int x = 4; x < 12; x++) {
            near(0xF29F5F, face.seen(x, 11), 0x10, "nothing over his mouth that could be a moustache");
        }
    }

    @Test
    void hisClothesAreWhatTheyWere() {
        SkinCanvas c = PIP.skin();
        near(0x2F63AF, c.panel(Part.BODY, Side.FRONT).seen(2, 2), 0x20, "the strap over his right shoulder");
        assertTrue((c.panel(Part.BODY, Side.FRONT).seen(13, 2) >> 8 & 255) > (c.panel(Part.BODY, Side.FRONT).seen(13, 2) & 255) * 2,
                "none over the other: green shirt");
        near(0x757575, c.panel(Part.LEFT_ARM, Side.FRONT).seen(4, 20), 0x20, "the grey arm, on his left");
        near(0xF29F5F, c.panel(Part.RIGHT_ARM, Side.FRONT).seen(4, 16), 0x10, "his own, on his right");
        near(0x6484B0, c.over(Part.LEFT_LEG, Side.FRONT).seen(4, 12), 0x20, "the hems, rolled up");
    }

    /** Nothing stands off his head, or it would be a cap; the light lock is where it was, left in the fringe. */
    @Test
    void hisHairKeepsItsShape() {
        assertTrue(PIP.head().boxes().isEmpty());
        SkinCanvas.Panel face = PIP.skin().panel(Part.HEAD, Side.FRONT);
        for (int y = 2; y < 6; y++) {
            near(0x494949, face.seen(4, y), 0x0C, "the light lock");
            near(0x494949, face.seen(5, y), 0x0C, "the light lock");
        }
    }

    /** His face is as bright as it always was in every room; so are his lids, or each blink would be a flash. */
    @Test
    void heIsLitAsHeAlwaysWas() {
        assertFalse(PIP.head().hasLit());
        assertNull(PIP.head().facePng());
        assertTrue(PIP.head().blinks());
        assertTrue(PIP.head().json("hcm:block/people/person_pip_head").contains("\"#l\""));
    }
}
