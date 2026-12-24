package com.dierks.homecraft.unicorn;

import java.util.List;

/**
 * The Unicorn Flute's tune: seven notes of HCM's own, in D, that hop up, fall back and end up high, like a question the
 * unicorn answers. Written for this flute and taken from no song or game. Pure: no server.
 */
final class FluteTune {

    /**
     * One note.
     *
     * @param at   ticks after the first one
     * @param step half tones over the lowest note a note block's flute plays (0 to 24)
     */
    record Note(int at, int step) {

        /** The pitch a note block's sound is played at for it (0.5 to 2). */
        float pitch() {
            return (float) Math.pow(2, (step - 12) / 12.0);
        }

        /** The colour of the note that flies up (a note particle's 0 to 1). */
        double colour() {
            return step / 24.0;
        }
    }

    /** A, D, E, high B, A, F sharp, high D. */
    static final List<Note> NOTES = List.of(new Note(0, 3), new Note(4, 8), new Note(6, 10), new Note(10, 17),
            new Note(14, 15), new Note(17, 12), new Note(21, 20));

    /** The unicorn answers this long after the first note (ticks): the last one has just rung out. */
    static final int TICKS = 30;

    private FluteTune() {
    }
}
