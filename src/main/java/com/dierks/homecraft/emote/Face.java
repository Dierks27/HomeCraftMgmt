package com.dierks.homecraft.emote;

import java.util.Arrays;

/**
 * What a player's face does in a move. A skin has one face, and it is straight; so the head of the figure is made once more
 * with the eyes closed, the mouth open, or both. Where the eyes are is found in the skin itself; one without eyes to be found
 * keeps them. Pure: colours in, colours out.
 */
enum Face {
    /** As the skin has it. */
    OWN(false, false),
    /** A cheer. */
    OPEN(false, true),
    /** A hug, a kiss. */
    CLOSED(true, false),
    /** A laugh. */
    LAUGH(true, true);

    /** The front of the head is the first of a head's pixels ({@code pack.AngelArt#cells}), this many wide and high. */
    private static final int N = 8;
    /** So far must an eye be from the skin round it (red, green and blue together). */
    private static final int STANDS_OUT = 90;
    private static final int MOUTH = 0x5E1620;
    private static final int TONGUE = 0xD8606C;

    private final boolean eyes;
    private final boolean mouth;

    Face(boolean eyes, boolean mouth) {
        this.eyes = eyes;
        this.mouth = mouth;
    }

    /** The colours of a head that makes this face; {@code head} stays as it is. */
    int[] on(int[] head) {
        int[] out = head.clone();
        if (this == OWN) {
            return out;
        }
        int skin = skin(head);
        int row = eyes(head, skin);
        if (eyes && row >= 0) {
            close(head, out, skin, row);
        }
        if (mouth) {
            int top = Math.min(6, row < 0 ? 6 : row + 2);
            for (int x = 2; x <= 5; x++) {
                out[top * N + x] = MOUTH;
            }
            out[(top + 1) * N + 3] = TONGUE;
            out[(top + 1) * N + 4] = TONGUE;
        }
        return out;
    }

    /** The colour of the face: the one in the middle of the lower half's, by brightness. */
    private static int skin(int[] head) {
        Integer[] c = new Integer[4 * 6];
        for (int i = 0; i < c.length; i++) {
            c[i] = head[(4 + i / 6) * N + 1 + i % 6];
        }
        Arrays.sort(c, (a, b) -> Integer.compare(bright(a), bright(b)));
        return c[c.length / 2];
    }

    private static int bright(int c) {
        return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255);
    }

    private static int far(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255))
                + Math.abs((a & 255) - (b & 255));
    }

    /** The row the eyes are in, or -1: both sides stand out there, and the nose between them doesn't. */
    static int eyes(int[] head, int skin) {
        int best = -1;
        int most = 0;
        for (int y = 2; y <= 5; y++) {
            int left = Math.max(far(head[y * N + 1], skin), far(head[y * N + 2], skin));
            int right = Math.max(far(head[y * N + 5], skin), far(head[y * N + 6], skin));
            int nose = Math.max(far(head[y * N + 3], skin), far(head[y * N + 4], skin));
            // two colours side by side are the white and the pupil; hair is one
            int two = Math.min(far(head[y * N + 1], head[y * N + 2]), far(head[y * N + 5], head[y * N + 6]));
            int score = Math.min(left, right) + 2 * two - nose;
            if (Math.min(left, right) > STANDS_OUT && nose < Math.min(left, right) && score > most) {
                most = score;
                best = y;
            }
        }
        return best;
    }

    /** What stands out in that row is a lid now, and a dark line. */
    private static void close(int[] head, int[] out, int skin, int row) {
        int line = shade(skin, 0.38);
        for (int x : new int[]{1, 2, 5, 6}) {
            if (far(head[row * N + x], skin) > STANDS_OUT / 2) {
                out[row * N + x] = line;
            }
        }
    }

    private static int shade(int c, double k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }
}
