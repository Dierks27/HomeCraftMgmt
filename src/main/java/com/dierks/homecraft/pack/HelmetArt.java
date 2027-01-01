package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.Paint.Shape;

/**
 * One football helmet for all teams, seen from the side and looking right, in four pictures of {@link #W} by {@link #H} pixels:
 * a rim round it, its shell, its stripe and the bars before the face, each to be tinted. Our own drawing, never a team's mark on
 * it. Whoever shows a team by its helmet takes it from here. Pure: no server.
 */
final class HelmetArt {

    static final int W = 28;
    static final int H = 24;

    static final int RIM = 0;
    static final int SHELL = 1;
    static final int STRIPE = 2;
    static final int BARS = 3;

    /** The stripe's pixels: over the crown from the back to the forehead. */
    private static final int[][] CREST = {{6, 1}, {7, 1}, {8, 0}, {9, 0}, {10, 0}, {11, 0}, {12, 1}, {13, 1}, {14, 1}, {15, 2}, {16, 3}, {17, 4},
            {18, 5}, {9, 1}, {10, 1}, {11, 1}, {12, 2}, {13, 2}, {14, 2}, {15, 3}, {16, 4}, {17, 5}};

    private HelmetArt() {
    }

    /** The four of them, one to lie over the other in this order: 0xAARRGGBB, clear or solid. */
    static int[][] parts() {
        int[][] out = new int[4][W * H];
        Shape hole = Paint.rect(15, 12, 23, 22);
        Shape back = Paint.ellipse(11.5, 11.5, 10, 10).or(Paint.rect(5, 14, 15, 20));
        fill(out[SHELL], back.minus(hole), 0x8C8C8C);
        fill(out[SHELL], Paint.ellipse(11.5, 10.5, 9, 9).or(Paint.rect(5, 14, 15, 19)).minus(hole), 0xD8D8D8);
        fill(out[SHELL], Paint.ellipse(8, 5.5, 2.4, 2), 0xFFFFFF); // the light on it
        fill(out[SHELL], Paint.rect(9, 12, 12, 15), 0x8C8C8C); // the ear
        for (int[] at : CREST) {
            out[STRIPE][(at[1] + 1) * W + at[0] + 1] = 0xFFFFFFFF;
        }
        for (Shape s : new Shape[]{Paint.rect(14, 12, 24, 13), Paint.rect(14, 16, 25, 17), Paint.rect(14, 19, 23, 20), Paint.rect(23, 12, 24, 15),
                Paint.rect(24, 15, 25, 18), Paint.rect(22, 18, 24, 19)}) {
            fill(out[BARS], s, 0xE3E6EA);
        }
        fill(out[BARS], Paint.rect(19, 13, 20, 19), 0x8C939B);
        for (int i = 0; i < W * H; i++) {
            boolean near = false;
            for (int k = 0; k < 9; k++) {
                int x = i % W + k % 3 - 1;
                int y = i / W + k / 3 - 1;
                near |= x >= 0 && y >= 0 && x < W && y < H && (out[SHELL][y * W + x] | out[STRIPE][y * W + x] | out[BARS][y * W + x]) != 0;
            }
            out[RIM][i] = near ? 0xFFFFFFFF : 0;
        }
        return out;
    }

    private static void fill(int[] px, Shape s, int rgb) {
        for (int i = 0; i < px.length; i++) {
            if (Paint.covers(s, i % W, i / W)) {
                px[i] = 0xFF000000 | rgb;
            }
        }
    }
}
