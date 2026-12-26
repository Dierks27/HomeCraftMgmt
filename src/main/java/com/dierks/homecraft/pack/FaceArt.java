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
    enum Mouth { SMILE, GRIN, LAUGH, SMIRK, GENTLE, NONE }

    /**
     * How the eyes are: {@code ROUND} and wide open under a bow; {@code EASY}, a lid resting on them, lower and calmer, a grown
     * man's; {@code BEADS}, small, dark and twinkling, an old man's who has laughed a lot.
     */
    enum Eyes { ROUND, EASY, BEADS }

    /**
     * One person's face.
     *
     * @param skin   the skin's colour
     * @param iris   the eyes'
     * @param brow   the brows' (drawn soft: a third skin)
     * @param lips   the mouth's
     * @param blush  how rosy the cheeks are, 0 to 1
     * @param lashes long lashes at the outer corners
     * @param merry  eyes that laugh: the cheeks push their lower lids up in the middle
     * @param brows  where the brows are: how many dots over the eye's top line (1 or 2), or 0 for none painted (then there is
     *               nothing over the eye that could be taken for one: his brows are the head model's)
     * @param age    0 a child or young, 1 grown, 2 old (laughter lines)
     */
    record Face(int skin, int iris, int brow, int lips, double blush, boolean lashes, boolean merry, int brows, int age,
                Mouth mouth, Eyes eyes) {
        Face(int skin, int iris, int brow, int lips, double blush, boolean lashes, boolean merry, int brows, int age, Mouth mouth) {
            this(skin, iris, brow, lips, blush, lashes, merry, brows, age, mouth, Eyes.ROUND);
        }
    }

    /** Lips without paint: a man's or a child's, their own skin a little redder. */
    static int bareLips(int skin) {
        return mix(shade(skin, 0.84), 0xA8443C, 0.3);
    }

    /** The eyes: the first dot of the one seen left, and of the one seen right; four wide. */
    static final int LEFT = 2;
    static final int RIGHT = 10;
    /** A dot lower than the middle: a high forehead is a kind, young face. Old ones keep room for their cheeks. */
    private static int top(Face f) {
        return f.age == 2 ? 6 : 7;
    }

    private static final int WIDE = 4;

    private FaceArt() {
    }

    /** The whole head in skin, and the face on its front. */
    static void paint(SkinCanvas c, Face f) {
        c.cover(Part.HEAD, false, SkinCanvas.skin(f.skin));
        Panel p = c.panel(Part.HEAD, Side.FRONT);
        int white = 0xFFFDF8;
        int top = top(f);
        int line = lash(f);
        int dark = mix(shade(f.iris, 0.3), 0x14101A, 0.5);
        for (int side = 0; side < 2; side++) {
            int s = side;
            int x0 = side == 0 ? LEFT : RIGHT;
            // from the eye's outer corner to its inner: a dot of white and a big round iris. White on both sides of it stares
            java.util.function.IntUnaryOperator at = i -> s == 0 ? x0 + i : x0 + WIDE - 1 - i;
            for (int i = 0; i < WIDE; i++) {
                boolean bow = f.age == 2 && (i == 0 || i == WIDE - 1); // an old, merry eye is a bow, not a lid
                p.dot(at.applyAsInt(i), top, bow ? shade(f.skin, 0.95) : i == WIDE - 1 ? mix(line, f.skin, 0.7) : line);
            }
            int rim = shade(f.iris, 0.55);
            int[][] eye = {{shade(white, 0.92), dark, dark, dark}, {white, f.iris, dark, rim},
                    {white, shade(f.iris, 1.25), shade(f.iris, 1.4), rim}};
            for (int row = 0; row < 3; row++) {
                for (int i = 0; i < WIDE; i++) {
                    p.dot(at.applyAsInt(i), top + 1 + row, eye[row][i]);
                }
            }
            for (int i = 1; i <= 2; i++) { // wide awake: the upper lid is a bow over the iris, not a bar
                p.dot(at.applyAsInt(i), top - 1, line).dot(at.applyAsInt(i), top, dark);
            }
            p.dot(x0 + 1, top, 0xFFFFFF); // the light in it, from the same side in both: one dot, high up
            p.dot(x0 + 1, top + 1, side == 0 ? f.iris : dark);
            int lid = shade(f.skin, 0.8);
            if (f.merry) { // the lower lid is an arch
                p.dot(at.applyAsInt(0), top + 3, lid).dot(at.applyAsInt(1), top + 3, lid).dot(at.applyAsInt(2), top + 3, lid)
                        .dot(at.applyAsInt(3), top + 3, lid);
            } else {
                p.dot(at.applyAsInt(0), top + 3, mix(white, f.skin, 0.55)); // round, not square
                p.dot(at.applyAsInt(1), top + 4, shade(f.skin, 0.88)).dot(at.applyAsInt(2), top + 4, shade(f.skin, 0.88));
            }
            if (f.eyes != Eyes.ROUND) {
                int over = shade(f.skin, f.eyes == Eyes.BEADS ? 0.9 : 0.8);
                for (int i = 0; i < WIDE; i++) { // the lid comes down on it
                    p.dot(at.applyAsInt(i), top - 1, f.skin).dot(at.applyAsInt(i), top, i == WIDE - 1 ? mix(over, f.skin, 0.4) : over);
                }
                p.dot(at.applyAsInt(0), top + 1, mix(line, f.skin, 0.35));
                for (int i = 1; i < WIDE; i++) {
                    p.dot(at.applyAsInt(i), top + 1, dark);
                }
                p.dot(x0 + 1, top + 1, 0xFFFFFF);
            }
            if (f.eyes == Eyes.BEADS) {
                // white at their outer side: without it they are two holes, and he looks tired
                p.dot(at.applyAsInt(0), top + 1, 0xFFFDF8).dot(at.applyAsInt(0), top + 2, 0xFFFDF8).dot(at.applyAsInt(0), top + 3, mix(over(f), f.skin, 0.5));
                p.dot(at.applyAsInt(3), top + 1, over(f)).dot(at.applyAsInt(3), top + 2, over(f)).dot(at.applyAsInt(3), top + 3, f.skin);
                p.dot(at.applyAsInt(1), top + 2, dark).dot(at.applyAsInt(2), top + 2, mix(dark, f.iris, 0.5));
                p.dot(at.applyAsInt(1), top + 3, over(f)).dot(at.applyAsInt(2), top + 3, over(f));
                p.dot(x0 + 1, top + 1, 0xFFFFFF);
            }
            if (f.lashes) { // up and out
                p.dot(at.applyAsInt(-1), top, line).dot(at.applyAsInt(-1), top - 1, mix(line, f.skin, 0.55));
            }
            if (f.age == 2) { // laughter lines, fanning out
                p.dot(at.applyAsInt(-1), top + 1, shade(f.skin, 0.86)).dot(at.applyAsInt(-1), top + 3, shade(f.skin, 0.84))
                        .dot(at.applyAsInt(-2), top + 4, shade(f.skin, 0.88));
            }
            if (f.age == 2) { // and the fold a long life of smiles leaves beside the mouth
                p.dot(at.applyAsInt(3), top + 5, shade(f.skin, 0.88)).dot(at.applyAsInt(2), top + 6, shade(f.skin, 0.86));
            }
            int brow = mix(f.brow, f.skin, 0.12);
            for (int i = 0; f.brows > 0 && i < WIDE; i++) { // a soft thin bow, high over the eye, its outer end the lowest: kind
                p.dot(at.applyAsInt(i), top - 2 - f.brows + (i == 0 ? 1 : 0), i == 0 || i == WIDE - 1 ? mix(brow, f.skin, 0.35) : brow);
            }
            // a cheek: round and soft, no square
            int rosy = mix(f.skin, 0xFF6A62, 0.42 * f.blush);
            int soft = mix(f.skin, rosy, 0.5);
            int c0 = top + 4;
            for (int i = 0; i < 4; i++) { // counted from the outside; its last dot leaves room for the mouth
                p.dot(at.applyAsInt(i - 2), c0, i == 3 ? p.seen(at.applyAsInt(1), c0) : i == 0 ? soft : mix(f.skin, rosy, 0.7));
                if (i < 3) {
                    p.dot(at.applyAsInt(i - 2), c0 + 1, i == 1 ? rosy : soft);
                }
            }
        }
        // the nose: a light on it and a soft shade under, no hard lines
        p.dot(7, 10, shade(f.skin, 1.1)).dot(8, 10, shade(f.skin, 1.05)).dot(7, 11, shade(f.skin, 0.88)).dot(8, 11, shade(f.skin, 0.84));
        int corner = mix(shade(f.lips, 0.72), f.skin, 0.12);
        int end = mix(corner, f.skin, 0.62); // where a smile goes into the cheek: no dark dots, they look like dirt
        switch (f.mouth) {
            case SMILE -> { // closed, wide, its ends well up
                p.dot(4, 11, end).dot(11, 11, end).dot(4, 12, mix(corner, f.skin, 0.25)).dot(11, 12, mix(corner, f.skin, 0.25));
                for (int x = 5; x <= 10; x++) {
                    p.dot(x, 13, x == 5 || x == 10 ? corner : shade(f.lips, 0.8));
                }
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 14, x == 6 || x == 9 ? mix(f.skin, f.lips, 0.6) : shade(f.lips, 1.08));
                }
            }
            case GRIN -> { // open, a row of teeth in a bow, its ends well up: delighted to see you
                p.dot(4, 12, end).dot(11, 12, end).dot(5, 13, end).dot(10, 13, end);
                for (int x = 5; x <= 10; x++) {
                    p.dot(x, 12, mix(f.skin, f.lips, x == 5 || x == 10 ? 0.7 : 0.45));
                }
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 13, 0xFFFDF8).dot(x, 14, x == 6 || x == 9 ? mix(f.skin, f.lips, 0.7) : f.lips);
                }
            }
            case LAUGH -> { // wide open, teeth above, a tongue below
                p.dot(4, 11, end).dot(11, 11, end).dot(4, 12, mix(corner, f.skin, 0.25)).dot(11, 12, mix(corner, f.skin, 0.25));
                int in = mix(corner, 0x5A1A22, 0.6);
                for (int x = 5; x <= 10; x++) {
                    p.dot(x, 12, x == 5 || x == 10 ? in : 0xFFFDF8).dot(x, 13, x == 5 || x == 10 ? corner : x == 6 || x == 9 ? in : 0xE8706E);
                }
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 14, x == 6 || x == 9 ? mix(f.skin, f.lips, 0.6) : f.lips);
                }
            }
            case SMIRK -> {
                for (int x = 5; x <= 9; x++) {
                    p.dot(x, 13, corner);
                }
                p.dot(10, 12, corner).dot(11, 11, corner).dot(7, 14, f.lips).dot(8, 14, f.lips);
            }
            case GENTLE -> {
                p.dot(5, 12, corner).dot(10, 12, corner);
                for (int x = 6; x <= 9; x++) {
                    p.dot(x, 13, corner);
                }
                p.dot(7, 14, f.lips).dot(8, 14, f.lips);
            }
            case NONE -> { }
        }
    }

    /** The front of a painted head: 16 x 16 dots, for {@link Sculpt#face}. */
    static int[] front(SkinCanvas c) {
        DressArt.Tex t = new DressArt.Tex(16, 16);
        Panel p = c.panel(Part.HEAD, Side.FRONT);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                t.set(x, y, p.seen(x, y));
            }
        }
        return t.px;
    }

    /** The shade round small eyes. */
    private static int over(Face f) {
        return shade(f.skin, 0.84);
    }

    private static int lash(Face f) {
        return f.lashes ? mix(0x1A1014, f.skin, 0.18) : f.age == 2 ? shade(f.skin, 0.7) : shade(f.brow, 0.6);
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
        int top = top(f);
        for (int x0 : new int[]{LEFT, RIGHT}) {
            for (int i = 0; i < WIDE; i++) {
                for (int row = 0; row <= rows; row++) {
                    if (row == 0 && (i == 1 || i == 2) && f.eyes == Eyes.ROUND) {
                        t.set(x0 + i, top - 1, shade(f.skin, 0.9)); // the bow over the iris
                    }
                    t.set(x0 + i, top + row, row == rows ? f.age == 2 ? shade(f.skin, 0.5) : lash(f) : shade(f.skin, row == 0 ? 0.86 : 0.95));
                }
            }
        }
        return t.px;
    }
}
