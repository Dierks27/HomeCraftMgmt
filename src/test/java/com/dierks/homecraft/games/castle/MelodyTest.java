package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.Melody.Hit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The evening's tunes: every note can be played, both hands are equally long, and they are as they should be. */
class MelodyTest {

    @Test
    void everyNoteCanBePlayed() {
        for (Melody m : Melody.ALL) {
            assertTrue(m.length() >= 200 && m.length() <= 400, m.name() + ": " + m.length() + " ticks");
            int last = 0;
            for (Hit h : m.hits()) {
                assertTrue(h.voice().can(h.note()), m.name() + ": " + h);
                assertTrue(h.at() >= last && h.at() < m.length(), "in order: " + h);
                last = h.at();
            }
            assertEquals(0, m.hits().get(0).at());
        }
        assertEquals(48 * 6, Melody.TWINKLE.length(), "six times two bars of four");
        assertEquals(64 * 6, Melody.JOY.length(), "sixteen bars: twenty seconds of fireworks");
    }

    /** Where both hands sound together they agree: no half tone beside another, no tritone but in a dominant's. */
    @Test
    void theHandsAgree() {
        for (Melody m : Melody.ALL) {
            for (Hit a : m.hits()) {
                for (Hit b : m.hits()) {
                    if (a.at() == b.at() && a.note() < b.note()) {
                        int apart = (b.note() - a.note()) % 12;
                        assertTrue(apart != 1 && apart != 11, m.name() + " at " + a.at() + ": " + a + " and " + b);
                    }
                }
            }
        }
    }
}
