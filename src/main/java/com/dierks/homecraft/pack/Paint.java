package com.dierks.homecraft.pack;

/**
 * A tiny pixel canvas for HCM's painted item icons (0.63, the Kitchen's foods): {@link #N} x {@link #N} ARGB pixels,
 * each clear or solid (no halo), shapes filled where they cover at least half a pixel (4 x 4 samples, the same every
 * time). Pure: no server, no AWT.
 */
final class Paint {

    /** The picture's size in pixels. */
    static final int N = CardArt.SIZE;

    /** A shape: whether a point (pixel units, y down) is inside. */
    @FunctionalInterface
    interface Shape {
        boolean in(double x, double y);

        default Shape and(Shape o) {
            return (x, y) -> in(x, y) && o.in(x, y);
        }

        default Shape or(Shape o) {
            return (x, y) -> in(x, y) || o.in(x, y);
        }

        default Shape minus(Shape o) {
            return (x, y) -> in(x, y) && !o.in(x, y);
        }

        /** The same shape moved by (dx, dy). */
        default Shape at(double dx, double dy) {
            return (x, y) -> in(x - dx, y - dy);
        }
    }

    final int[] px = new int[N * N];

    // ---- shapes ----------------------------------------------------------------------------------------------------

    static Shape circle(double cx, double cy, double r) {
        return (x, y) -> (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r;
    }

    static Shape ellipse(double cx, double cy, double rx, double ry) {
        return (x, y) -> ((x - cx) * (x - cx)) / (rx * rx) + ((y - cy) * (y - cy)) / (ry * ry) <= 1;
    }

    /** A rectangle from (x0, y0) to (x1, y1), in pixel edges: rect(2, 3, 4, 5) is the four pixels 2-3 by 3-4. */
    static Shape rect(double x0, double y0, double x1, double y1) {
        return (x, y) -> x >= x0 && x < x1 && y >= y0 && y < y1;
    }

    /** A rectangle with round corners of radius r. */
    static Shape round(double x0, double y0, double x1, double y1, double r) {
        return (x, y) -> {
            if (x < x0 || x >= x1 || y < y0 || y >= y1) {
                return false;
            }
            double cx = Math.max(x0 + r, Math.min(x1 - r, x));
            double cy = Math.max(y0 + r, Math.min(y1 - r, y));
            return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r;
        };
    }

    /** A polygon through the points x0, y0, x1, y1, ... (even-odd). */
    static Shape poly(double... xy) {
        return (x, y) -> {
            boolean in = false;
            int n = xy.length / 2;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double xi = xy[2 * i];
                double yi = xy[2 * i + 1];
                double xj = xy[2 * j];
                double yj = xy[2 * j + 1];
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                    in = !in;
                }
            }
            return in;
        };
    }

    /** A stroke from (x0, y0) to (x1, y1), w wide, with round ends. */
    static Shape line(double x0, double y0, double x1, double y1, double w) {
        return (x, y) -> {
            double dx = x1 - x0;
            double dy = y1 - y0;
            double len = dx * dx + dy * dy;
            double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / len));
            double px = x0 + t * dx - x;
            double py = y0 + t * dy - y;
            return px * px + py * py <= w * w / 4;
        };
    }

    /** A wavy band: between y = mid +- h/2, its middle line rising and falling by amp every period pixels. */
    static Shape wave(double x0, double x1, double mid, double h, double amp, double period) {
        return (x, y) -> {
            if (x < x0 || x >= x1) {
                return false;
            }
            double m = mid + amp * Math.sin(2 * Math.PI * (x - x0) / period);
            return Math.abs(y - m) <= h / 2;
        };
    }

    /** Everything below (y >= y0). */
    static Shape below(double y0) {
        return (x, y) -> y >= y0;
    }

    /** Everything above (y < y0). */
    static Shape above(double y0) {
        return (x, y) -> y < y0;
    }

    // ---- painting --------------------------------------------------------------------------------------------------

    /** How many of the pixel's 16 samples the shape covers. */
    private static int cover(Shape s, int x, int y) {
        int in = 0;
        for (int sy = 0; sy < 4; sy++) {
            for (int sx = 0; sx < 4; sx++) {
                in += s.in(x + (sx + 0.5) / 4.0, y + (sy + 0.5) / 4.0) ? 1 : 0;
            }
        }
        return in;
    }

    /** Whether the shape covers at least half the pixel. */
    static boolean covers(Shape s, int x, int y) {
        return cover(s, x, y) >= 8;
    }

    /** Fill the shape with {@code rgb} (solid). */
    Paint fill(Shape s, int rgb) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (covers(s, x, y)) {
                    px[y * N + x] = 0xFF000000 | rgb;
                }
            }
        }
        return this;
    }

    /** Fill the shape with {@code rgb}, but only where something is already painted. */
    Paint over(Shape s, int rgb) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (solid(x, y) && covers(s, x, y)) {
                    px[y * N + x] = 0xFF000000 | rgb;
                }
            }
        }
        return this;
    }

    /** Paint the shape's own edge (its pixels with a 4-neighbour outside it) in {@code rgb}. */
    Paint edge(Shape s, int rgb) {
        boolean[] in = new boolean[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                in[y * N + x] = covers(s, x, y);
            }
        }
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (in[y * N + x] && (!at(in, x - 1, y) || !at(in, x + 1, y) || !at(in, x, y - 1)
                        || !at(in, x, y + 1))) {
                    px[y * N + x] = 0xFF000000 | rgb;
                }
            }
        }
        return this;
    }

    private static boolean at(boolean[] in, int x, int y) {
        return x >= 0 && y >= 0 && x < N && y < N && in[y * N + x];
    }

    /** One pixel. */
    Paint dot(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < N && y < N) {
            px[y * N + x] = 0xFF000000 | rgb;
        }
        return this;
    }

    /** Clear the shape. */
    Paint clear(Shape s) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (covers(s, x, y)) {
                    px[y * N + x] = 0;
                }
            }
        }
        return this;
    }

    boolean solid(int x, int y) {
        return x >= 0 && y >= 0 && x < N && y < N && px[y * N + x] >>> 24 == 255;
    }

    /**
     * The finishing outline, the way vanilla's items have one: every solid pixel next to a clear one (or the picture's
     * edge) is darkened, so the icon reads on a light slot, a white snowy ground and a dark chest alike.
     */
    Paint outline() {
        int[] out = px.clone();
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (solid(x, y) && (!solid(x - 1, y) || !solid(x + 1, y) || !solid(x, y - 1) || !solid(x, y + 1))) {
                    out[y * N + x] = 0xFF000000 | shade(px[y * N + x] & 0xFFFFFF, 0.55);
                }
            }
        }
        System.arraycopy(out, 0, px, 0, px.length);
        return this;
    }

    /** {@code rgb} with each channel times {@code f} (darker below 1, lighter towards white above 1). */
    static int shade(int rgb, double f) {
        int r = rgb >>> 16 & 0xFF;
        int g = rgb >>> 8 & 0xFF;
        int b = rgb & 0xFF;
        if (f <= 1) {
            return ch(r * f) << 16 | ch(g * f) << 8 | ch(b * f);
        }
        double t = Math.min(1, f - 1);
        return ch(r + (255 - r) * t) << 16 | ch(g + (255 - g) * t) << 8 | ch(b + (255 - b) * t);
    }

    private static int ch(double c) {
        return (int) Math.round(Math.max(0, Math.min(255, c)));
    }

    /** The whole of another picture, in place of whatever is here. */
    Paint copy(int[] src) {
        System.arraycopy(src, 0, px, 0, px.length);
        return this;
    }

    /** A copy of {@code src} (a whole picture) shrunk to half size and put with its top left at (ox, oy). */
    Paint stamp(int[] src, int ox, int oy) {
        for (int y = 0; y < N / 2; y++) {
            for (int x = 0; x < N / 2; x++) {
                // the most solid of the four, preferring the darker so an outline survives
                int pick = 0;
                int solidCount = 0;
                for (int sy = 0; sy < 2; sy++) {
                    for (int sx = 0; sx < 2; sx++) {
                        int p = src[(2 * y + sy) * N + 2 * x + sx];
                        if (p >>> 24 == 255) {
                            solidCount++;
                            if (pick == 0 || lum(p) < lum(pick)) {
                                pick = p;
                            }
                        }
                    }
                }
                if (solidCount >= 2) {
                    dot(ox + x, oy + y, pick & 0xFFFFFF);
                }
            }
        }
        return this;
    }

    private static int lum(int p) {
        return (p >>> 16 & 0xFF) * 3 + (p >>> 8 & 0xFF) * 6 + (p & 0xFF);
    }
}
