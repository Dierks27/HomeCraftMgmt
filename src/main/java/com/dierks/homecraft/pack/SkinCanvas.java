package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.Paint.Shape;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * A person's skin, painted in code: the game's own 64 x 64 plan of a player at twice the dots ({@value #SIZE} x {@value
 * #SIZE}), as the gentleman's suits are, so a face has room for eyes that look at you. Both layers, slim and wide arms.
 *
 * <p><b>Measures.</b> Everything here is counted in the skin's own pixels (a head is 8 x 8 x 8, a body 8 x 12 x 4), from the
 * top left of a {@link Panel} as somebody standing before that side sees it; a pixel is {@value #K} x {@value #K} dots, so
 * half pixels are fine. {@link Side#RIGHT} is the person's own right. The outer layer ({@code over}) lies a quarter of a
 * pixel off the body and half a pixel off the head: collars, cuffs, belts, a waistcoat.
 *
 * <p>The body's own layer must have no hole in it: {@link #holes} counts them, and a test keeps it at none (but in arms that are a model of their own, {@link Sculpt.On#ARM}).
 */
final class SkinCanvas {

    /** Dots to one of the skin's pixels, and the picture's width and height. */
    static final int K = 2;
    static final int SIZE = 64 * K;

    /** A part of the body: where its two layers begin on the plan, and its width, height and depth. */
    enum Part {
        HEAD(0, 0, 32, 0, 8, 8, 8),
        BODY(16, 16, 16, 32, 8, 12, 4),
        RIGHT_ARM(40, 16, 40, 32, 4, 12, 4),
        LEFT_ARM(32, 48, 48, 48, 4, 12, 4),
        RIGHT_LEG(0, 16, 0, 32, 4, 12, 4),
        LEFT_LEG(16, 48, 0, 48, 4, 12, 4);

        final int u;
        final int v;
        final int overU;
        final int overV;
        private final int w;
        final int h;
        final int d;

        Part(int u, int v, int overU, int overV, int w, int h, int d) {
            this.u = u;
            this.v = v;
            this.overU = overU;
            this.overV = overV;
            this.w = w;
            this.h = h;
            this.d = d;
        }

        boolean arm() {
            return this == RIGHT_ARM || this == LEFT_ARM;
        }

        /** Its width: a slim person's arms are three pixels wide. */
        int wide(boolean slim) {
            return slim && arm() ? 3 : w;
        }
    }

    /** A side of a part, as the person has it: their right, their front... */
    enum Side { RIGHT, FRONT, LEFT, BACK, TOP, BOTTOM }

    /** The four sides that go round a part. */
    static final Side[] ROUND = {Side.RIGHT, Side.FRONT, Side.LEFT, Side.BACK};

    /** What colour a dot is: (x, y) its middle in the skin's pixels, or {@link #KEEP}. */
    @FunctionalInterface
    interface Ink {
        int at(double x, double y);
    }

    /** The same for a band round a part: which side as well. */
    @FunctionalInterface
    interface RoundInk {
        int at(Panel side, double x, double y);
    }

    /** "Leave this dot as it is", and "make this dot clear". */
    static final int KEEP = -1;
    static final int CLEAR = -2;

    final Tex t = new Tex(SIZE, SIZE);
    final boolean slim;

    SkinCanvas(boolean slim) {
        this.slim = slim;
    }

    /** One side of one part, on the body's own layer or the outer one. */
    final class Panel {
        final Part part;
        final Side side;
        /** Its width and height in the skin's pixels. */
        final int w;
        final int h;
        private final int u0;
        private final int v0;

        private Panel(Part part, boolean over, Side side) {
            this.part = part;
            this.side = side;
            int wide = part.wide(slim);
            int d = part.d;
            boolean lid = side == Side.TOP || side == Side.BOTTOM;
            this.w = side == Side.RIGHT || side == Side.LEFT ? d : wide;
            this.h = lid ? d : part.h;
            this.u0 = (over ? part.overU : part.u) + switch (side) {
                case RIGHT -> 0;
                case FRONT, TOP -> d;
                case LEFT, BOTTOM -> d + wide;
                case BACK -> 2 * d + wide;
            };
            this.v0 = (over ? part.overV : part.v) + (lid ? 0 : d);
        }

        /** Every dot, from its middle. */
        Panel ink(Ink ink) {
            for (int y = 0; y < h * K; y++) {
                for (int x = 0; x < w * K; x++) {
                    int rgb = ink.at((x + 0.5) / K, (y + 0.5) / K);
                    if (rgb == CLEAR) {
                        t.clear(u0 * K + x, v0 * K + y, u0 * K + x + 1, v0 * K + y + 1);
                    } else if (rgb != KEEP) {
                        t.set(u0 * K + x, v0 * K + y, rgb);
                    }
                }
            }
            return this;
        }

        Panel fill(int rgb) {
            return ink((x, y) -> rgb);
        }

        Panel fill(Shape s, int rgb) {
            return ink((x, y) -> s.in(x, y) ? rgb : KEEP);
        }

        /** Fill x0..x1 by y0..y1 (halves are fine). */
        Panel box(double x0, double y0, double x1, double y1, int rgb) {
            return fill(Paint.rect(x0, y0, x1, y1), rgb);
        }

        /** One dot, counted in dots. */
        Panel dot(int x, int y, int rgb) {
            if (x >= 0 && y >= 0 && x < w * K && y < h * K) {
                t.set(u0 * K + x, v0 * K + y, rgb);
            }
            return this;
        }

        /** The colour of a dot, or {@link #KEEP} where there is none. */
        int seen(int x, int y) {
            return t.solid(u0 * K + x, v0 * K + y) ? t.px[(v0 * K + y) * SIZE + u0 * K + x] & 0xFFFFFF : KEEP;
        }

        /** What is painted there times {@code f} (darker below 1, lighter above). */
        Panel tone(Shape s, double f) {
            for (int y = 0; y < h * K; y++) {
                for (int x = 0; x < w * K; x++) {
                    if (s.in((x + 0.5) / K, (y + 0.5) / K) && seen(x, y) != KEEP) {
                        dot(x, y, shade(seen(x, y), f));
                    }
                }
            }
            return this;
        }
    }

    Panel panel(Part part, Side side) {
        return new Panel(part, false, side);
    }

    Panel over(Part part, Side side) {
        return new Panel(part, true, side);
    }

    /** Paint all round a part between two heights (pixels from its top). */
    SkinCanvas round(Part part, boolean over, double y0, double y1, RoundInk ink) {
        for (Side s : ROUND) {
            Panel p = new Panel(part, over, s);
            p.ink((x, y) -> y >= y0 && y < y1 ? ink.at(p, x, y) : KEEP);
        }
        return this;
    }

    /** A plain or softly shaded band round a part. */
    SkinCanvas band(Part part, boolean over, double y0, double y1, int rgb) {
        return round(part, over, y0, y1, (p, x, y) -> rgb);
    }

    /** A whole part in one stuff, its lids too. */
    SkinCanvas cover(Part part, boolean over, RoundInk ink) {
        for (Side s : Side.values()) {
            Panel p = new Panel(part, over, s);
            p.ink((x, y) -> ink.at(p, x, y));
        }
        return this;
    }

    // ---- stuffs ----------------------------------------------------------------------------------------------------------

    /** Skin: warm, a little darker to the edges and under the chin, hardly a grain. */
    static RoundInk skin(int rgb) {
        return (p, x, y) -> {
            double f = 1 + (speck((int) (x * K), (int) (y * K), p.side.ordinal() * 7 + p.part.ordinal()) % 5 - 2) * 0.008;
            double edge = Math.min(x, p.w - x);
            f -= edge < 0.5 ? 0.06 : 0;
            f -= p.side == Side.BOTTOM ? 0.16 : p.side == Side.BACK ? 0.04 : 0;
            return shade(rgb, f);
        };
    }

    /** Cloth with soft folds that fall down it: {@code folds} of them across a side, a grain, darker to the hem and the edges. */
    static RoundInk cloth(int rgb, double folds, int salt) {
        return (p, x, y) -> {
            double wave = Math.sin((x / p.w * folds + 0.35 * Math.sin(y * 0.55 + salt)) * Math.PI * 2 + salt * 1.7);
            double f = 1.02 + 0.075 * wave - 0.10 * y / 12;
            f += (speck((int) (x * K), (int) (y * K), salt + p.side.ordinal() * 13) % 7 - 3) * 0.009;
            double edge = Math.min(x, p.w - x);
            f -= edge < 0.5 ? 0.07 : 0;
            f -= p.side == Side.BOTTOM ? 0.2 : 0;
            return shade(rgb, f);
        };
    }

    /** Knitted: little stitches in rows. */
    static RoundInk knit(int rgb, int salt) {
        return (p, x, y) -> {
            int i = (int) (x * K);
            int j = (int) (y * K);
            double f = ((i + (j / 2) % 2) % 2 == 0 ? 1.05 : 0.93) - 0.06 * y / 12 - (p.side == Side.BOTTOM ? 0.15 : 0);
            return shade(rgb, f + (speck(i, j, salt) % 5 - 2) * 0.01);
        };
    }

    /** White fur (or any other): curls of light and shade. */
    static RoundInk fur(int rgb, int salt) {
        return (p, x, y) -> {
            int n = speck((int) (x * K), (int) (y * K), salt + p.side.ordinal() * 31) % 8;
            return shade(rgb, n < 2 ? 0.86 : n < 4 ? 0.93 : 1);
        };
    }

    /** Polished leather: a light along the upper left, dark below. */
    static RoundInk leather(int rgb, int salt) {
        return (p, x, y) -> {
            double f = 1.0 - 0.18 * y / p.h + (Math.abs(x - p.w * 0.3) < 0.6 ? 0.16 : 0);
            return shade(rgb, f + (speck((int) (x * K), (int) (y * K), salt) % 5 - 2) * 0.012);
        };
    }

    /** Hair lying down: strands, lighter where the light falls on the crown. */
    static RoundInk hair(int rgb, int salt) {
        return (p, x, y) -> {
            int i = (int) (x * K);
            int n = speck(i, p.side.ordinal(), salt) % 6;
            double f = 0.9 + n * 0.045 + (speck(i, (int) (y * K / 3), salt + 5) % 4 - 1.5) * 0.03;
            f += p.side != Side.TOP && y > 1 && y < 2.5 ? 0.12 : 0; // the shine round it
            return shade(rgb, f - (p.side == Side.BOTTOM ? 0.2 : 0));
        };
    }

    // ---- checking --------------------------------------------------------------------------------------------------------

    /** How many dots of the body's own layer are clear: somebody would be seen through there. */
    static int holes(int[] px, boolean slim) {
        return holes(px, slim, true);
    }

    /** @param arms whether those in the arms count */
    static int holes(int[] px, boolean slim, boolean arms) {
        SkinCanvas c = new SkinCanvas(slim);
        System.arraycopy(px, 0, c.t.px, 0, px.length);
        int n = 0;
        for (Part part : Part.values()) {
            for (Side s : part.arm() && !arms ? new Side[0] : Side.values()) {
                Panel p = c.panel(part, s);
                for (int y = 0; y < p.h * K; y++) {
                    for (int x = 0; x < p.w * K; x++) {
                        n += p.seen(x, y) == KEEP ? 1 : 0;
                    }
                }
            }
        }
        return n;
    }

    byte[] png() {
        return DressArt.png(t.px, SIZE, SIZE);
    }
}
