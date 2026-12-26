package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The faces of HCM's people, all of one family: big, kind eyes with a light in them, brows, a small nose, rosy cheeks and a
 * smile, sixteen dots wide. What makes each their own is a {@link Face}: the colours, the eyes' and the mouth's shape, the
 * brows, freckles. The face is on the skin; what stands out of it (a big nose, a beard, spectacles) is the head model's.
 *
 * <p><b>Blinking.</b> {@link #lids} is the same face's closed eyes on nothing: a picture that lies a hair before the face in
 * the head's model and shows itself for a tenth of a second now and then ({@link Sculpt#lids}). The client does that by
 * itself, an animated texture like flowing water: nothing is ever sent for it, and no skin is changed.
 */
final class FaceArt {

    /** How the mouth is drawn. */
    enum Mouth { SMILE, GRIN, SMIRK, GENTLE, NONE }

    /**
     * One person's face.
     *
     * @param skin   the skin's colour
     * @param iris   the eyes'
     * @param brow   the brows' (or the lashes' when {@code lashes})
     * @param lips   the mouth's
     * @param blush  how rosy the cheeks are, 0 to 1
     * @param lashes long lashes at the outer corners
     * @param merry  eyes a little closed by smiling
     * @param brows  where the brows are: how many dots over the eye's top line (1 or 2), or 0 for none painted
     * @param age    0 a child or young, 1 grown, 2 old (laughter lines)
     */
    record Face(int skin, int iris, int brow, int lips, double blush, boolean lashes, boolean merry, int brows, int age,
                Mouth mouth) {
    }

    /** The eyes: the first dot of the one seen left, and of the one seen right; the row of their lash line; four wide. */
    static final int LEFT = 2;
    static final int RIGHT = 10;
    static final int TOP = 6;
    private static final int WIDE = 4;

    private FaceArt() {
    }

    /** The whole head in skin, and the face on its front. */
    static void paint(SkinCanvas c, Face f) {
        c.cover(Part.HEAD, false, SkinCanvas.skin(f.skin));
        Panel p = c.panel(Part.HEAD, Side.FRONT);
        int white = 0xFCFAF6;
        int line = lash(f);
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? LEFT : RIGHT;
            for (int i = 0; i < WIDE; i++) {
                p.dot(x0 + i, TOP, f.merry && (i == 0 || i == WIDE - 1) ? shade(f.skin, 0.82) : line);
                p.dot(x0 + i, TOP - 1, shade(f.skin, f.age == 2 ? 0.98 : 0.93)); // the lid's own shadow
            }
            for (int row = 1; row <= 3; row++) {
                // merry eyes are pushed up by the cheeks: the lower corners are closed
                int corner = f.merry && row == 3 ? shade(f.skin, 0.8) : shade(white, row == 1 ? 0.86 : 0.97);
                p.dot(x0, TOP + row, corner).dot(x0 + 3, TOP + row, corner);
                int dark = shade(f.iris, 0.42);
                p.dot(x0 + 1, TOP + row, row == 1 ? dark : row == 2 ? shade(f.iris, 0.8) : shade(f.iris, 1.12));
                p.dot(x0 + 2, TOP + row, row == 1 ? dark : row == 2 ? dark : shade(f.iris, 1.12));
            }
            p.dot(x0 + 1, TOP + 1, 0xFFFFFF); // the light in it
            p.dot(x0 + 1, TOP + 4, shade(f.skin, f.merry ? 0.78 : 0.88)).dot(x0 + 2, TOP + 4, shade(f.skin, f.merry ? 0.78 : 0.88));
            int out = side == 0 ? x0 - 1 : x0 + WIDE;
            if (f.lashes) {
                p.dot(out, TOP, line).dot(out, TOP - 1, line);
            }
            if (f.age == 2) {
                p.dot(out, TOP + 2, shade(f.skin, 0.84)).dot(out, TOP + 4, shade(f.skin, 0.86));
            }
            for (int i = 0; f.brows > 0 && i < WIDE; i++) {
                boolean end = side == 0 ? i == 0 : i == WIDE - 1;
                p.dot(x0 + i, TOP - 1 - f.brows + (end ? 1 : 0), f.brow);
            }
            // a cheek: three dots and two, soft at the rim
            int cheek = side == 0 ? 1 : 12;
            int rosy = mix(f.skin, 0xF0584E, 0.32 * f.blush);
            for (int i = 0; i < 3; i++) {
                p.dot(cheek + i, 11, rosy);
                p.dot(cheek + i, 12, mix(f.skin, rosy, i == 1 ? 1 : 0.55));
            }
        }
        // the nose: a light along it and a shadow under
        p.dot(7, 9, shade(f.skin, 1.05)).dot(8, 9, shade(f.skin, 1.05)).dot(7, 10, shade(f.skin, 1.1))
                .dot(8, 10, shade(f.skin, 1.04)).dot(7, 11, shade(f.skin, 0.8)).dot(8, 11, shade(f.skin, 0.76));
        int corner = shade(f.lips, 0.72);
        switch (f.mouth) {
            case SMILE -> {
                p.dot(5, 12, corner).dot(10, 12, corner);
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 13, corner).dot(x, 14, mix(f.skin, f.lips, x == 6 || x == 9 ? 0.3 : 0.62));
                }
            }
            case GRIN -> {
                p.dot(4, 12, corner).dot(11, 12, corner).dot(5, 14, corner).dot(10, 14, corner);
                for (int x = 5; x <= 10; x++) {
                    p.dot(x, 12, corner).dot(x, 13, 0xFFFDF8);
                }
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 14, f.lips);
                }
                p.dot(4, 12, corner);
            }
            case SMIRK -> {
                for (int x = 5; x <= 9; x++) {
                    p.dot(x, 13, corner);
                }
                p.dot(10, 12, corner).dot(7, 14, f.lips).dot(8, 14, f.lips);
            }
            case GENTLE -> {
                p.dot(5, 12, shade(f.skin, 0.8)).dot(10, 12, shade(f.skin, 0.8));
                p.dot(6, 13, corner).dot(7, 13, corner).dot(8, 13, corner).dot(9, 13, corner);
                p.dot(6, 12, f.lips).dot(7, 12, shade(f.lips, 1.08)).dot(8, 12, shade(f.lips, 1.08)).dot(9, 12, f.lips);
                p.dot(7, 14, f.lips).dot(8, 14, f.lips);
            }
            case NONE -> { }
        }
    }

    private static int lash(Face f) {
        return f.lashes ? 0x1A1014 : f.age == 2 ? shade(f.skin, 0.8) : shade(f.brow, 0.6);
    }

    /** {@code o} of the way from {@code a} to {@code b}. */
    static int mix(int a, int b, double o) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) {
            int x = a >> s & 255;
            int y = b >> s & 255;
            r |= (int) Math.round(x + (y - x) * o) << s;
        }
        return r;
    }

    /** The front of a head with its eyes shut, clear everywhere else: 16 x 16 dots. */
    static int[] lids(Face f) {
        DressArt.Tex t = new DressArt.Tex(16, 16);
        int rows = 3;
        for (int x0 : new int[]{LEFT, RIGHT}) {
            for (int i = 0; i < WIDE; i++) {
                for (int row = 0; row <= rows; row++) {
                    t.set(x0 + i, TOP + row, row == rows ? lash(f) : shade(f.skin, row == 0 ? 0.86 : 0.95));
                }
            }
        }
        return t.px;
    }
}
