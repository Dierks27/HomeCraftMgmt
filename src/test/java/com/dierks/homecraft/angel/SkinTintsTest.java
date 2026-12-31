package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.SkinTints.Clothes;
import com.dierks.homecraft.angel.SkinTints.Outer;
import com.dierks.homecraft.angel.SkinTints.Picture;
import com.dierks.homecraft.angel.SkinTints.Skin;
import com.dierks.homecraft.pack.AngelArt;
import com.dierks.homecraft.pack.AngelArt.Cell;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.AngelArt.Side;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Every dot of a skin comes to the place on the figure where the game puts it. */
class SkinTintsTest {

    /** A picture whose every dot says where it is. */
    private static Picture plan(int w, int h, int mark) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y * w + x] = 0xFF000000 | mark << 16 | y << 8 | x;
            }
        }
        return new Picture(px, w, h);
    }

    private static Picture clear(int w, int h) {
        return new Picture(new int[w * h], w, h);
    }

    private static int dot(int mark, int x, int y) {
        return mark << 16 | y << 8 | x;
    }

    private static int at(Limb l, int[] tints, Side s, int u, int v) {
        return tints[AngelArt.cells(l).indexOf(new Cell(s, u, v))];
    }

    private static final Outer BARE = new Outer(false, false, false, false, false, false);

    @Test
    void theHeadLooksOutOfTheFront() {
        Skin s = new Skin(plan(64, 64, 1), false);
        int[] head = SkinTints.head(s, BARE);
        assertEquals(384, head.length);
        assertEquals(dot(1, 8, 8), at(Limb.HEAD, head, Side.FRONT, 0, 0));
        assertEquals(dot(1, 15, 15), at(Limb.HEAD, head, Side.FRONT, 7, 7));
        assertEquals(dot(1, 0, 8), at(Limb.HEAD, head, Side.RIGHT, 0, 0));
        assertEquals(dot(1, 16, 8), at(Limb.HEAD, head, Side.LEFT, 0, 0));
        assertEquals(dot(1, 24, 8), at(Limb.HEAD, head, Side.BACK, 0, 0));
        assertEquals(dot(1, 8, 0), at(Limb.HEAD, head, Side.TOP, 0, 0));
        assertEquals(dot(1, 16, 0), at(Limb.HEAD, head, Side.BOTTOM, 0, 0));
        assertEquals(dot(1, 40, 8), at(Limb.HEAD, SkinTints.head(s, Outer.ALL), Side.FRONT, 0, 0), "her hair over it");
    }

    @Test
    void armsAndLegsAreTheirOwn() {
        Skin wide = new Skin(plan(64, 64, 1), false);
        int[] right = SkinTints.arm(wide, BARE, Clothes.NONE, true);
        int[] left = SkinTints.arm(wide, BARE, Clothes.NONE, false);
        assertEquals(224, right.length);
        assertEquals(dot(1, 44, 20), at(Limb.ARM_RIGHT, right, Side.FRONT, 0, 0));
        assertEquals(dot(1, 36, 52), at(Limb.ARM_LEFT, left, Side.FRONT, 0, 0));
        Skin slim = new Skin(plan(64, 64, 1), true);
        right = SkinTints.arm(slim, BARE, Clothes.NONE, true);
        assertEquals(192, right.length);
        assertEquals(dot(1, 44, 20), at(Limb.ARM_RIGHT_SLIM, right, Side.FRONT, 0, 0));
        assertEquals(dot(1, 51, 20), at(Limb.ARM_RIGHT_SLIM, right, Side.BACK, 0, 0), "one dot nearer than on a wide arm");
        assertEquals(dot(1, 4, 20), at(Limb.LEG, SkinTints.leg(wide, BARE, Clothes.NONE, true), Side.FRONT, 0, 0));
        assertEquals(dot(1, 20, 52), at(Limb.LEG, SkinTints.leg(wide, BARE, Clothes.NONE, false), Side.FRONT, 0, 0));
        assertEquals(dot(1, 4, 36), at(Limb.LEG, SkinTints.leg(wide, Outer.ALL, Clothes.NONE, true), Side.FRONT, 0, 0));
    }

    @Test
    void anOldSkinsLeftIsItsRightMirrored() {
        Skin old = new Skin(plan(64, 32, 1), false);
        int[] left = SkinTints.arm(old, Outer.ALL, Clothes.NONE, false);
        assertEquals(dot(1, 47, 20), at(Limb.ARM_LEFT, left, Side.FRONT, 0, 0));
        assertEquals(dot(1, 43, 20), at(Limb.ARM_LEFT, left, Side.LEFT, 0, 0), "outside stays outside, the front in front");
        assertEquals(dot(1, 20, 20), at(Limb.BODY, SkinTints.body(old, Outer.ALL, Clothes.NONE), Side.FRONT, 0, 0));
    }

    @Test
    void aDressIsPaintedOverIt() {
        Skin s = new Skin(plan(64, 64, 1), true);
        Clothes dress = new Clothes(plan(128, 64, 2), plan(64, 32, 3), null);
        assertEquals(dot(2, 40, 40), at(Limb.BODY, SkinTints.body(s, Outer.ALL, dress), Side.FRONT, 0, 0), "twice as fine");
        assertEquals(dot(3, 4, 20), at(Limb.LEG, SkinTints.leg(s, Outer.ALL, dress, true), Side.FRONT, 0, 0));
        assertEquals(dot(3, 7, 20), at(Limb.LEG, SkinTints.leg(s, Outer.ALL, dress, false), Side.FRONT, 0, 0), "mirrored");
        assertEquals(dot(4, 4, 20), at(Limb.LEG, SkinTints.leg(s, Outer.ALL, new Clothes(null, plan(64, 32, 3),
                plan(64, 32, 4)), true), Side.FRONT, 0, 0), "shoes over everything");
        Clothes nothing = new Clothes(clear(64, 32), clear(64, 32), clear(64, 32));
        assertEquals(dot(1, 20, 36), at(Limb.BODY, SkinTints.body(s, Outer.ALL, nothing), Side.FRONT, 0, 0));
    }

    @Test
    void whatIsNoSkinIsNone() {
        assertFalse(Skin.fits(null));
        assertFalse(Skin.fits(clear(128, 128)));
        assertFalse(Skin.fits(clear(64, 63)));
        assertFalse(Skin.fits(new Picture(new int[5], 64, 64)));
    }

    /** An arm cut at the elbow is the same arm: each half has its own rows, and the cut never shows a hand. */
    @Test
    void halvesAreTheWholeCutInTwo() {
        Skin skin = new Skin(plan(64, 64, 0), false);
        for (boolean leg : new boolean[]{false, true}) {
            int[] whole = leg ? SkinTints.leg(skin, Outer.ALL, Clothes.NONE, true) : SkinTints.arm(skin, Outer.ALL, Clothes.NONE, true);
            Limb all = leg ? Limb.LEG : Limb.ARM_RIGHT;
            for (Limb half : leg ? new Limb[]{Limb.THIGH, Limb.SHIN} : new Limb[]{Limb.UPPER_RIGHT, Limb.LOWER_ARM}) {
                int[] tints = SkinTints.half(half, whole);
                java.util.List<Cell> cells = AngelArt.cells(half);
                assertEquals(cells.size(), tints.length);
                for (int i = 0; i < tints.length; i++) {
                    Cell c = cells.get(i);
                    boolean lid = c.side() == Side.TOP || c.side() == Side.BOTTOM;
                    boolean cut = c.side() == (half.from == 0 ? Side.BOTTOM : Side.TOP);
                    Cell from = cut ? new Cell(Side.FRONT, c.u(), 5) : lid ? c : new Cell(c.side(), c.u(), c.v() + half.from);
                    assertEquals(whole[AngelArt.cells(all).indexOf(from)], tints[i], half + " " + c);
                }
            }
        }
    }
}
