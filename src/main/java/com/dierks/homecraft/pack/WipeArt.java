package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.Paint.Shape;

/**
 * What the banner before and after an instant replay is made of besides plain rectangles: its slanted edges, and the big ball
 * that pulls it over the screen. Letters of the font in {@link FootballArt}, which puts them into the pack. Pure: no server.
 */
final class WipeArt {

    /** The slanted edges, pixels: one letter for the banner's front, one for its end. To be tinted. */
    static final int EDGE_W = 24;
    static final int EDGE_H = 48;
    /** The ball's picture is a square, with the ball level in its middle. */
    static final int BALL = 48;

    private WipeArt() {
    }

    /** Leaning forward like a slash: what is before its line, and what is behind it. */
    static int[] edges() {
        int w = EDGE_W * 2;
        int[] px = new int[w * EDGE_H];
        for (int y = 0; y < EDGE_H; y++) {
            double line = EDGE_W * (1 - (y + 0.5) / EDGE_H);
            for (int x = 0; x < EDGE_W; x++) {
                px[y * w + (x + 0.5 < line ? 0 : EDGE_W) + x] = 0xFFFFFFFF;
            }
        }
        return px;
    }

    static int[] ball() {
        int[] px = new int[BALL * BALL];
        double c = BALL / 2.0;
        Shape body = lens(c, c, 22, 12.5);
        fill(px, lens(c, c, 23.9, 14.5), 0x2A140B);
        fill(px, body, 0x7C3C1C);
        fill(px, body.and(Paint.ellipse(c, c - 2.5, 21, 10)), 0x9A4F26);
        fill(px, body.and(Paint.ellipse(c, c - 5.5, 15, 5)), 0xB9683A);
        for (int side = -1; side <= 1; side += 2) {
            fill(px, body.and(Paint.rect(c + side * 13.5 - 1.5, 0, c + side * 13.5 + 1.5, BALL)), 0xF4F4F4);
        }
        fill(px, Paint.rect(c - 8, c - 4, c + 8, c - 2), 0xFFFFFF);
        for (int x = -6; x <= 6; x += 4) {
            fill(px, Paint.rect(c + x - 1, c - 7, c + x + 1, c + 1), 0xFFFFFF);
        }
        return px;
    }

    /** As wide and as high to each side as that, and pointed at its ends. */
    private static Shape lens(double cx, double cy, double wide, double high) {
        double r = (wide * wide + high * high) / (2 * high);
        return Paint.circle(cx, cy + r - high, r).and(Paint.circle(cx, cy - r + high, r));
    }

    private static void fill(int[] px, Shape s, int rgb) {
        for (int i = 0; i < px.length; i++) {
            if (Paint.covers(s, i % BALL, i / BALL)) {
                px[i] = 0xFF000000 | rgb;
            }
        }
    }
}
