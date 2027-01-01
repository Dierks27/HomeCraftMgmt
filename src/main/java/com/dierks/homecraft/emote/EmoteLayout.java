package com.dierks.homecraft.emote;

import java.util.List;

/**
 * What stands where on the emotes' screen. Pure.
 *
 * <p>Every move is a picture two slots wide and high, four in a row with a gap down the middle: a small hand can't miss it.
 * <b>The slot in the middle of the lowest row is "the last one again"</b>, not the way out as everywhere else: the mouse
 * stands on it when the screen opens, so the key that opened the screen, pressed once more, does it. The way out is at the
 * top of the gap (and Escape, and the inventory's key).
 */
public final class EmoteLayout {

    public static final int SIZE = 54;
    public static final int AGAIN = 49;
    public static final int EXIT = 4;
    private static final int[] COLUMNS = {0, 2, 5, 7};

    private EmoteLayout() {
    }

    /** The four slots of a move's picture; the picture itself is in the first. */
    public static int[] slots(Emote e) {
        int n = Emote.all().indexOf(e);
        int first = n / COLUMNS.length * 18 + COLUMNS[n % COLUMNS.length];
        return new int[]{first, first + 1, first + 9, first + 10};
    }

    /** The gap between the pictures. */
    public static List<Integer> gap() {
        return List.of(13, 22, 31, 40);
    }
}
