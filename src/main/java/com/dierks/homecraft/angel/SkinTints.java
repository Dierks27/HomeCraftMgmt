package com.dierks.homecraft.angel;

import com.dierks.homecraft.pack.AngelArt;
import com.dierks.homecraft.pack.AngelArt.Cell;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.AngelArt.Side;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The colours of the figure that lies in the snow: a skin and what is painted over it (a dress, a suit, shoes), pixel by
 * pixel in the order the pack's limbs are numbered ({@link AngelArt#cells}). Pure: pictures in, colours out.
 *
 * <p>A skin's second layer (hair, a jacket) is painted flat onto the first. A skin of the old kind, half as high, has one
 * arm and one leg: the left ones are those mirrored, as the game does it.
 */
public final class SkinTints {

    /** A picture: its ARGB dots, row by row. */
    public record Picture(int[] px, int w, int h) {
        int at(double x, double y) {
            int i = (int) x;
            int j = (int) y;
            return i < 0 || j < 0 || i >= w || j >= h ? 0 : px[j * w + i];
        }
    }

    /** A skin, and whether it has the slim arms. */
    public record Skin(Picture picture, boolean slim) {

        /** Whether this can be a skin at all: 64 wide, 64 or (the old kind) 32 high. */
        static boolean fits(Picture p) {
            return p != null && p.w() == 64 && (p.h() == 64 || p.h() == 32) && p.px().length == p.w() * p.h();
        }

        boolean old() {
            return picture.h() == 32;
        }
    }

    /** Which parts of the second layer somebody shows (their own skin settings). */
    public record Outer(boolean hat, boolean jacket, boolean rightSleeve, boolean leftSleeve, boolean rightLeg, boolean leftLeg) {
        public static final Outer ALL = new Outer(true, true, true, true, true, true);
    }

    /**
     * What is painted over the skin, as the game's armour layers are; each may be null.
     *
     * @param chest what is worn on the chest (body and arms)
     * @param legs  what is worn on the legs (hips and legs)
     * @param feet  what is worn on the feet
     */
    public record Clothes(Picture chest, Picture legs, Picture feet) {
        public static final Clothes NONE = new Clothes(null, null, null);
    }

    /**
     * One coat of paint: a picture whose plan is {@code plan} wide, where this limb's box begins on it, whether it is the
     * other side's limb mirrored, and how wide the limb is there (a dress has four-wide sleeves for slim arms too).
     */
    private record Coat(Picture picture, int u, int v, boolean mirrored, int wide, boolean solid) {
    }

    private SkinTints() {
    }

    /** The two arms' limbs for a skin. */
    public static Limb arm(boolean right, boolean slim) {
        return right ? slim ? Limb.ARM_RIGHT_SLIM : Limb.ARM_RIGHT : slim ? Limb.ARM_LEFT_SLIM : Limb.ARM_LEFT;
    }

    public static int[] head(Skin s, Outer o) {
        return paint(Limb.HEAD, List.of(coat(s.picture(), 0, 0, 8), second(s, o.hat(), 32, 0, 8)));
    }

    public static int[] body(Skin s, Outer o, Clothes c) {
        return paint(Limb.BODY, List.of(coat(s.picture(), 16, 16, 8), second(s, o.jacket() && !s.old(), 16, 32, 8),
                over(c.legs(), 16, 16, false, 8), over(c.chest(), 16, 16, false, 8)));
    }

    public static int[] arm(Skin s, Outer o, Clothes c, boolean right) {
        int w = s.slim() ? 3 : 4;
        Coat skin = right || s.old() ? new Coat(s.picture(), 40, 16, !right, w, true) : coat(s.picture(), 32, 48, w);
        Coat sleeve = s.old() ? NOTHING : right ? second(s, o.rightSleeve(), 40, 32, w) : second(s, o.leftSleeve(), 48, 48, w);
        return paint(arm(right, s.slim()), List.of(skin, sleeve, over(c.chest(), 40, 16, !right, 4)));
    }

    public static int[] leg(Skin s, Outer o, Clothes c, boolean right) {
        Coat skin = right || s.old() ? new Coat(s.picture(), 0, 16, !right, 4, true) : coat(s.picture(), 16, 48, 4);
        Coat trousers = s.old() ? NOTHING : right ? second(s, o.rightLeg(), 0, 32, 4) : second(s, o.leftLeg(), 0, 48, 4);
        return paint(Limb.LEG, List.of(skin, trousers, over(c.legs(), 0, 16, !right, 4), over(c.feet(), 0, 16, !right, 4)));
    }

    /**
     * The colours of one half of a limb ({@link Limb#whole}) out of the whole one's. The end where it is cut has the colours of
     * the front's row beside it, never the hand's or the sole's.
     */
    public static int[] half(Limb half, int[] whole) {
        List<Cell> all = AngelArt.cells(half.whole);
        Map<Cell, Integer> at = new HashMap<>();
        for (int i = 0; i < all.size(); i++) {
            at.put(all.get(i), i);
        }
        Side cut = half.from == 0 ? Side.BOTTOM : Side.TOP;
        List<Cell> cells = AngelArt.cells(half);
        int[] out = new int[cells.size()];
        for (int i = 0; i < out.length; i++) {
            Cell c = cells.get(i);
            boolean lid = c.side() == Side.TOP || c.side() == Side.BOTTOM;
            out[i] = whole[at.get(c.side() == cut ? new Cell(Side.FRONT, c.u(), 5)
                    : lid ? c : new Cell(c.side(), c.u(), c.v() + half.from))];
        }
        return out;
    }

    private static final Coat NOTHING = new Coat(null, 0, 0, false, 4, false);

    private static Coat coat(Picture p, int u, int v, int wide) {
        return new Coat(p, u, v, false, wide, true);
    }

    private static Coat second(Skin s, boolean on, int u, int v, int wide) {
        return on ? new Coat(s.picture(), u, v, false, wide, false) : NOTHING;
    }

    private static Coat over(Picture p, int u, int v, boolean mirrored, int wide) {
        return new Coat(p, u, v, mirrored, wide, false);
    }

    private static int[] paint(Limb l, List<Coat> coats) {
        List<Cell> cells = AngelArt.cells(l);
        int[] out = new int[cells.size()];
        List<Coat> real = new ArrayList<>();
        for (Coat c : coats) {
            if (c.picture() != null) {
                real.add(c);
            }
        }
        for (int i = 0; i < out.length; i++) {
            int c = 0x808080;
            for (Coat coat : real) {
                c = over(c, look(l, cells.get(i), coat), coat.solid());
            }
            out[i] = c & 0xFFFFFF;
        }
        return out;
    }

    /** The dot of a coat that lies on a cell, in the plan every skin and every piece of armour is cut from. */
    private static int look(Limb l, Cell cell, Coat c) {
        Side side = cell.side();
        double u = cell.u();
        double v = cell.v();
        int d = l.deep;
        boolean flank = side == Side.RIGHT || side == Side.LEFT;
        if (c.mirrored()) {
            u = (flank ? d : l.wide) - 1 - u;
            side = side == Side.RIGHT ? Side.LEFT : side == Side.LEFT ? Side.RIGHT : side;
        }
        int w = c.wide();
        if (!flank && w != l.wide) {
            u = u * w / l.wide; // a wide sleeve on a slim arm
        }
        double x = c.u() + switch (side) {
            case RIGHT -> u;
            case FRONT, TOP -> d + u;
            case LEFT, BOTTOM -> d + w + u;
            case BACK -> 2 * d + w + u;
        };
        double y = c.v() + (side == Side.TOP || side == Side.BOTTOM ? v : d + v);
        double k = c.picture().w() / 64.0; // a dress is painted finer than a skin
        return c.picture().at((x + 0.25) * k, (y + 0.25) * k);
    }

    /** {@code b} over {@code a}; what is almost clear is nothing, what is almost solid is solid. */
    static int over(int a, int b, boolean solid) {
        int al = b >>> 24;
        if (solid || al > 235) {
            return b;
        }
        if (al < 20) {
            return a;
        }
        int r = 0;
        for (int s = 0; s < 24; s += 8) {
            r |= ((b >> s & 255) * al + (a >> s & 255) * (255 - al)) / 255 << s;
        }
        return r;
    }
}
