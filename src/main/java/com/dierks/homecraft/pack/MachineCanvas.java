package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.Paint.Shape;

import java.util.Arrays;

/**
 * A picture for a machine's face, any size from 1 to 64 pixels a side: {@link Paint}'s shapes ({@code Paint.circle},
 * {@code round}, {@code poly}, {@code line}...; pixel units, y down) in the machines' house style. The main brush is
 * {@link #toy}: a colour, a highlight up and to the left, a shadow down and to the right, a dark plum outline. Pixels
 * are clear or solid, and the same every time. Every method returns the canvas. Pure.
 */
final class MachineCanvas {

    final int w;
    final int h;
    final int[] px;

    MachineCanvas(int w, int h) {
        if (w < 1 || h < 1 || w > 64 || h > 64) {
            throw new IllegalArgumentException("a machine's picture is 1 to 64 pixels a side, not " + w + " x " + h);
        }
        this.w = w;
        this.h = h;
        this.px = new int[w * h];
    }

    /** A new canvas all in {@code rgb}. */
    static MachineCanvas of(int w, int h, int rgb) {
        return new MachineCanvas(w, h).fill(rgb);
    }

    MachineCanvas copy() {
        MachineCanvas c = new MachineCanvas(w, h);
        System.arraycopy(px, 0, c.px, 0, px.length);
        return c;
    }

    boolean solid(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && px[y * w + x] != 0;
    }

    int get(int x, int y) {
        return px[y * w + x] & 0xFFFFFF;
    }

    /** Whether any pixel is clear. */
    boolean cutOut() {
        return Arrays.stream(px).anyMatch(p -> p == 0);
    }

    // ---- brushes -----------------------------------------------------------------------------------------------------

    MachineCanvas dot(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < w && y < h) {
            px[y * w + x] = 0xFF000000 | rgb;
        }
        return this;
    }

    MachineCanvas fill(int rgb) {
        Arrays.fill(px, 0xFF000000 | rgb);
        return this;
    }

    MachineCanvas fill(Shape s, int rgb) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (Paint.covers(s, x, y)) {
                    dot(x, y, rgb);
                }
            }
        }
        return this;
    }

    /** Fill, but only where something is painted already. */
    MachineCanvas over(Shape s, int rgb) {
        return fill((x, y) -> solid((int) Math.floor(x), (int) Math.floor(y)) && s.in(x, y), rgb);
    }

    /** Make the shape clear: a cut-out. */
    MachineCanvas clear(Shape s) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (Paint.covers(s, x, y)) {
                    px[y * w + x] = 0;
                }
            }
        }
        return this;
    }

    /** The shape's own rim of pixels. */
    MachineCanvas edge(Shape s, int rgb) {
        boolean[] in = mask(s);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (at(in, x, y) && !(at(in, x - 1, y) && at(in, x + 1, y) && at(in, x, y - 1) && at(in, x, y + 1))) {
                    dot(x, y, rgb);
                }
            }
        }
        return this;
    }

    private boolean[] mask(Shape s) {
        boolean[] in = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                in[y * w + x] = Paint.covers(s, x, y);
            }
        }
        return in;
    }

    private boolean at(boolean[] in, int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && in[y * w + x];
    }

    /** The house style: {@code rgb} lit from the upper left, shaded to the lower right, outlined in plum. */
    MachineCanvas toy(Shape s, int rgb) {
        return toy(s, rgb, MachineColors.ink(rgb));
    }

    /** {@link #toy(Shape, int)} with its own outline colour. */
    MachineCanvas toy(Shape s, int rgb, int outline) {
        soft(s, rgb);
        return edge(s, outline);
    }

    /** Lit and shaded, with no outline. */
    MachineCanvas soft(Shape s, int rgb) {
        fill(s, rgb);
        fill(s.minus(s.at(-2, -2)), MachineColors.dark(rgb, 1));
        fill(s.minus(s.at(2, 2)), MachineColors.light(rgb, 1));
        return this;
    }

    /** Top to bottom in {@code steps} flat bands (pixel art, not a smooth blend). */
    MachineCanvas bands(int top, int bottom, int steps) {
        for (int y = 0; y < h; y++) {
            int c = MachineColors.mix(top, bottom, steps < 2 ? 0 : (double) (y * steps / h) / (steps - 1));
            for (int x = 0; x < w; x++) {
                dot(x, y, c);
            }
        }
        return this;
    }

    /** A sunburst: {@code n} rays of {@code a} and {@code b} round a point. */
    MachineCanvas rays(double cx, double cy, int n, int a, int b) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double t = Math.atan2(y + 0.5 - cy, x + 0.5 - cx) / (2 * Math.PI) + 1.0;
                dot(x, y, ((int) Math.floor(t * 2 * n)) % 2 == 0 ? a : b);
            }
        }
        return this;
    }

    /** Stripes {@code wide} pixels across, leaning {@code lean} pixels a row (0: upright). */
    MachineCanvas stripes(double wide, double lean, int a, int b) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                dot(x, y, Math.floorMod((int) Math.floor((x + y * lean) / wide), 2) == 0 ? a : b);
            }
        }
        return this;
    }

    /** Squares of {@code a} and {@code b}. */
    MachineCanvas checks(int size, int a, int b) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                dot(x, y, (x / size + y / size) % 2 == 0 ? a : b);
            }
        }
        return this;
    }

    /** A frame round the whole canvas, {@code thick} pixels, with an ink line inside and out. */
    MachineCanvas frame(int thick, int rgb) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int d = Math.min(Math.min(x, y), Math.min(w - 1 - x, h - 1 - y));
                if (d <= thick + 1) {
                    boolean lit = x <= y ? x <= h - 1 - y : y <= w - 1 - x;
                    dot(x, y, d == 0 || d == thick + 1 ? MachineColors.ink(rgb) : lit ? MachineColors.light(rgb, 1)
                            : rgb);
                }
            }
        }
        return this;
    }

    /** Pixels from rows of letters: {@code key} is letter, colour, letter, colour...; any other letter is left alone. */
    MachineCanvas sprite(int x0, int y0, String[] rows, Object... key) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                for (int k = 0; k < key.length; k += 2) {
                    if ((Character) key[k] == rows[y].charAt(x)) {
                        dot(x0 + x, y0 + y, (Integer) key[k + 1]);
                    }
                }
            }
        }
        return this;
    }

    /** Another canvas put down with its top left at the place (its clear pixels leave what is there). */
    MachineCanvas put(MachineCanvas c, int x0, int y0) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                if (c.solid(x, y)) {
                    dot(x0 + x, y0 + y, c.get(x, y));
                }
            }
        }
        return this;
    }

    /**
     * One of HCM's 32 x 32 icons put down at the place, from the ARGB pixels {@code FoodArt.paint("corn")},
     * {@code CardArt.face}, {@code CardArt.back} or {@code BallArt.paint} give.
     */
    MachineCanvas icon(int[] argb, int x0, int y0) {
        int n = (int) Math.round(Math.sqrt(argb.length));
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (argb[y * n + x] >>> 24 > 127) {
                    dot(x0 + x, y0 + y, argb[y * n + x] & 0xFFFFFF);
                }
            }
        }
        return this;
    }

    /** Left and right changed over. */
    MachineCanvas mirrored() {
        MachineCanvas c = new MachineCanvas(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                c.px[y * w + x] = px[y * w + w - 1 - x];
            }
        }
        return c;
    }

    // ---- shapes and little pictures the machines share ---------------------------------------------------------------

    /** A star with {@code n} points, its first one up. */
    static Shape star(double cx, double cy, double r, double inner, int n) {
        double[] p = new double[4 * n];
        for (int i = 0; i < 2 * n; i++) {
            double t = Math.PI * i / n - Math.PI / 2;
            double k = i % 2 == 0 ? r : inner;
            p[2 * i] = cx + k * Math.cos(t);
            p[2 * i + 1] = cy + k * Math.sin(t);
        }
        return Paint.poly(p);
    }

    /** The house star: plump, five points. */
    static Shape star(double cx, double cy, double r) {
        return star(cx, cy, r, r * 0.5, 5);
    }

    /** The star for small places, where {@link #star} would come out a blot: 9 x 7 pixels, its middle at (cx, cy). */
    MachineCanvas littleStar(int cx, int cy, int rgb) {
        return sprite(cx - 4, cy - 3, new String[]{"....y....", "...yyy...", "yyyyyyyyy", ".yyyyyyy.", "..yyyyy..",
                ".yyy.yyy.", ".y.....y."}, 'y', rgb);
    }

    /** {@link #littleStar} in an outline: 11 x 9 pixels. */
    MachineCanvas littleStar(int cx, int cy, int rgb, int outline) {
        return littleStar(cx - 1, cy, outline).littleStar(cx + 1, cy, outline).littleStar(cx, cy - 1, outline)
                .littleStar(cx, cy + 1, outline).littleStar(cx, cy, rgb);
    }

    /** The cut gem for small places, where {@link #jewel} would lose its point: 9 x 7 pixels, its middle at (cx, cy). */
    MachineCanvas littleGem(int cx, int cy, int rgb) {
        return sprite(cx - 4, cy - 3, new String[]{"..kkkkk..", ".klllcck.", "klwlcccdk", "kllccccdk", ".klcccdk.",
                "..klcdk..", "...kkk..."}, 'k', MachineColors.ink(rgb), 'l', MachineColors.light(rgb, 2), 'c', rgb, 'd',
                MachineColors.dark(rgb, 1), 'w', MachineColors.WHITE);
    }

    static Shape heart(double cx, double cy, double r) {
        return Paint.circle(cx - r * 0.5, cy - r * 0.3, r * 0.56).or(Paint.circle(cx + r * 0.5, cy - r * 0.3, r * 0.56))
                .or(Paint.poly(cx - r * 1.02, cy - r * 0.08, cx + r * 1.02, cy - r * 0.08, cx, cy + r));
    }

    /** A cut gem: a flat top and a point below. */
    static Shape gem(double cx, double cy, double r) {
        return Paint.poly(cx - r * 0.55, cy - r * 0.75, cx + r * 0.55, cy - r * 0.75, cx + r, cy - r * 0.2, cx,
                cy + r * 0.9, cx - r, cy - r * 0.2);
    }

    /** A cut gem painted: its facets as well as its outline. */
    MachineCanvas jewel(double cx, double cy, double r, int rgb) {
        toy(gem(cx, cy, r), rgb);
        over(Paint.poly(cx - r * 0.45, cy - r * 0.2, cx + r * 0.45, cy - r * 0.2, cx, cy + r * 0.75).and(gem(cx, cy, r - 1)),
                MachineColors.light(rgb, 2));
        return dot((int) (cx - r * 0.4), (int) (cy - r * 0.5), MachineColors.WHITE);
    }

    /** A four-pointed glint. */
    MachineCanvas glint(int cx, int cy, int r) {
        for (int d = -r; d <= r; d++) {
            dot(cx + d, cy, Math.abs(d) == r ? MachineColors.CREAM : MachineColors.WHITE);
            dot(cx, cy + d, Math.abs(d) == r ? MachineColors.CREAM : MachineColors.WHITE);
        }
        return this;
    }

    /**
     * The house's little face, the kind the food has: two tall eyes with a glint, rosy cheeks and a smile. {@code size}
     * 1 is six pixels across, 2 is ten, 3 is sixteen.
     */
    MachineCanvas face(int cx, int cy, int size) {
        int k = MachineColors.INK;
        int gap = size == 1 ? 2 : size == 2 ? 3 : 5;
        int ew = size == 3 ? 3 : size;
        int eh = size == 1 ? 2 : size == 2 ? 3 : 5;
        for (int side = -1; side <= 1; side += 2) {
            int ex = side < 0 ? cx - gap - ew + 1 : cx + gap - 1;
            for (int y = 0; y < eh; y++) {
                for (int x = 0; x < ew; x++) {
                    dot(ex + x, cy - eh + y, k);
                }
            }
            if (size > 1) {
                dot(ex, cy - eh, MachineColors.WHITE);
            }
            if (size == 3) {
                dot(ex + 1, cy - eh, MachineColors.WHITE);
                dot(ex, cy - eh + 1, MachineColors.WHITE);
            }
            int bx = side < 0 ? cx - gap - ew - (size > 1 ? 1 : 0) : cx + gap + ew - 1 - (size == 1 ? 1 : 0);
            for (int x = 0; x < size; x++) {
                dot(bx + x - (side < 0 ? size - 2 : 0), cy + 1, MachineColors.BLUSH);
            }
        }
        int half = size;
        for (int x = -half; x < half; x++) {
            boolean end = x == -half || x == half - 1;
            dot(cx + x, cy + (end ? 0 : 1) + (size == 3 ? 1 : 0), k);
            if (size == 3 && !end) {
                dot(cx + x, cy + 3, x == -half + 1 || x == half - 2 ? k : MachineColors.ROSE);
            }
            if (size == 3 && x > -half + 1 && x < half - 2) {
                dot(cx + x, cy + 4, k);
            }
        }
        return this;
    }

    private static final String[] LETTERS = {"A010101111101101", "B110101110101110", "C011100100100011",
            "D110101101101110", "E111100110100111", "F111100110100100", "G011100101101011", "H101101111101101",
            "I111010010010111", "J001001001101010", "K101101110101101", "L100100100100111", "N110101101101101",
            "O010101101101010", "P110101110100100", "R110101110101101", "S011100010001110", "T111010010010010",
            "U101101101101011", "V101101101101010", "X101101010101101", "Y101101010010010", "Z111001010100111",
            "0111101101101111", "1010110010010111", "2110001010100111", "3110001010001110", "4101101111001001",
            "5111100110001110", "6011100111101111", "7111001010010010", "8111101111101111", "9111101111001110",
            "?110001010000010", "!010010010000010", "+000010111010000"};

    /** Small capitals and numbers, 3 x 5 pixels a letter and one between (no M, Q or W: they need more room). */
    MachineCanvas words(String s, int x0, int y0, int rgb) {
        for (int i = 0; i < s.length(); i++) {
            for (String l : LETTERS) {
                if (l.charAt(0) == s.charAt(i)) {
                    for (int k = 0; k < 15; k++) {
                        if (l.charAt(k + 1) == '1') {
                            dot(x0 + i * 4 + k % 3, y0 + k / 3, rgb);
                        }
                    }
                }
            }
        }
        return this;
    }
}
