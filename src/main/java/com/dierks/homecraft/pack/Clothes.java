package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;

/**
 * Clothes over a skin, on the game's armour plan at twice its dots (128 x 64), painted with the skin painter's own stuffs. The
 * plan has one arm and one leg, {@link Part#RIGHT_ARM} and {@link Part#RIGHT_LEG}; the left ones are their mirror image.
 * On the {@code humanoid} layer the body and the arms lie a whole pixel off the skin, and so do the feet; on the
 * {@code humanoid_leggings} layer the hips and the legs half a pixel. Arms are four wide on slim people too.
 */
final class Clothes {

    static final int W = 128;
    static final int H = 64;

    private Clothes() {
    }

    /**
     * Whether this place of a leg's front or back lies past the middle between the legs, where the other leg's is just as far
     * out and the two would flicker: leave it clear. The inner dot next to it is where a dark seam parts two boots.
     */
    static boolean past(SkinCanvas.Panel p, double x) {
        return p.side == SkinCanvas.Side.FRONT && x > 3.5 || p.side == SkinCanvas.Side.BACK && x < 0.5;
    }

    /** The dot beside {@link #past}. */
    static boolean seam(SkinCanvas.Panel p, double x) {
        return p.side == SkinCanvas.Side.FRONT && x > 3 || p.side == SkinCanvas.Side.BACK && x < 1;
    }

    /** One layer: what {@code ink} paints on the body, the arm and the leg; {@link SkinCanvas#CLEAR} where there is nothing. */
    static Tex humanoid(RoundInk ink) {
        SkinCanvas c = new SkinCanvas(false);
        for (Part p : new Part[]{Part.BODY, Part.RIGHT_ARM, Part.RIGHT_LEG}) {
            c.cover(p, false, ink);
        }
        Tex t = new Tex(W, H);
        System.arraycopy(c.t.px, 0, t.px, 0, W * H); // the armour plan is the skin plan's upper half
        return t;
    }
}
