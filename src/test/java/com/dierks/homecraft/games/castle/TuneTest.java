package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.BallBand.Sound;
import com.dierks.homecraft.games.castle.Tune.Chord;
import com.dierks.homecraft.games.castle.Tune.Note;
import com.dierks.homecraft.games.castle.Tune.Phrase;
import com.dierks.homecraft.games.castle.Tune.Voice;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ball's music by calculation: every note can be played, every bar is full, melody and chords agree, and the band keeps time. */
class TuneTest {

    @Test
    void everyPhraseIsTwoFullBarsAndEveryNoteCanBePlayed() {
        assertEquals(3, Tune.ALL.size());
        for (Tune t : Tune.ALL) {
            assertEquals(Tune.PHRASES, t.phrases().size(), t.name());
            for (Phrase p : t.phrases()) {
                assertEquals(Tune.BEATS, p.chords().size());
                double at = 0;
                for (Note n : p.melody()) {
                    assertTrue(n.at() >= at, t.name() + ": two notes at once in " + p.melody());
                    assertEquals(0, n.at() * 2 % 1, 1e-9, "on a beat or between two");
                    at = n.at() + n.beats();
                    assertTrue(t.voice(n).can(n.note()), t.name() + ": " + t.voice(n) + " can't play " + n);
                    double pitch = t.voice(n).pitch(n.note());
                    assertTrue(pitch >= 0.5 && pitch <= 2, "" + pitch);
                }
                assertTrue(at <= Tune.BEATS);
                for (Chord c : p.chords()) {
                    assertTrue(Voice.BASS.can(c.bass(false)) && Voice.BASS.can(c.bass(true)));
                    assertEquals(c.root(), c.bass(false) % 12);
                    assertEquals((c.root() + 7) % 12, c.bass(true) % 12);
                    for (int n : c.pah()) {
                        assertTrue(t.pah().can(n) && c.has(n));
                    }
                }
            }
            // half a beat of a tune that has them is a whole number of ticks, so they run evenly
            assertTrue(t.beat() % 2 == 0 || t.phrases().stream().flatMap(p -> p.melody().stream())
                    .allMatch(n -> n.at() % 1 == 0), t.name());
        }
        assertEquals(1, Voice.HARP.pitch(66), 1e-9, "the F sharp in a note block's middle");
        assertEquals(0.5, Voice.FLUTE.pitch(66), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> Voice.HARP.pitch(79));
    }

    /** On every beat the melody is a note of the chord; the few that are not are leant on, and step to one that is. */
    @Test
    void melodyAndChordsAgree() {
        for (Tune t : Tune.ALL) {
            int beats = 0;
            int off = 0;
            List<Note> all = new ArrayList<>();
            List<Chord> under = new ArrayList<>();
            for (Phrase p : t.phrases()) {
                for (Note n : p.melody()) {
                    all.add(n);
                    under.add(p.chords().get((int) n.at()));
                }
            }
            for (int i = 0; i < all.size(); i++) {
                Note n = all.get(i);
                if (under.get(i).has(n.note())) {
                    beats++;
                    continue;
                }
                String where = t.name() + ": " + BallTunes.name(n.note()) + " over " + under.get(i).name() + ", note " + i;
                if (n.at() % 1 == 0) {
                    beats++;
                    off++;
                }
                // every note that isn't in its chord moves on by a step (at most a third) to the next
                assertTrue(i + 1 < all.size(), where);
                assertTrue(Math.abs(all.get(i + 1).note() - n.note()) <= 3, where + " leaps to "
                        + BallTunes.name(all.get(i + 1).note()));
                if (n.beats() >= 1) { // a long one never rubs a half tone against the chord played with it
                    for (int c : under.get(i).pah()) {
                        assertTrue(Math.floorMod(n.note() - c, 12) != 1 && Math.floorMod(c - n.note(), 12) != 1, where
                                + " rubs on " + BallTunes.name(c));
                    }
                }
            }
            assertTrue(off * 8 <= beats, t.name() + ": " + off + " of " + beats + " beats are not in their chord");
        }
    }

    @Test
    void everyTuneBeginsAndEndsAtHomeAndSinging() {
        int[] home = {0, 2, 5}; // C, D, F
        for (int k = 0; k < 3; k++) {
            Tune t = Tune.ALL.get(k);
            List<Chord> line = new ArrayList<>();
            t.phrases().forEach(p -> line.addAll(p.chords()));
            assertEquals(home[k], line.get(0).root(), t.name());
            assertEquals(home[k], line.get(line.size() - 1).root(), t.name());
            Chord before = null;
            for (Chord c : line) {
                before = c.root() != home[k] ? c : before;
            }
            assertEquals((home[k] + 7) % 12, before.root(), t.name() + " comes home from its fifth");
            Phrase end = t.phrases().get(Tune.PHRASES - 1);
            assertEquals(home[k], end.melody().get(end.melody().size() - 1).note() % 12, t.name() + " ends on its own note");
            for (Phrase p : t.phrases()) {
                int last = 0;
                for (Note n : p.melody()) { // no leap of more than an octave within a phrase
                    assertTrue(last == 0 || Math.abs(n.note() - last) <= 12, t.name() + " leaps to " + n);
                    last = n.note();
                }
            }
        }
    }

    /** The tick each phrase's first sound is heard in, and all the notes, from the band itself. */
    @Test
    void theBandPlaysEveryNoteOnceInTimeAndLeavesNoGap() {
        for (Tune t : Tune.ALL) {
            BallBand band = new BallBand();
            band.begin(t);
            for (int i = 0; i < 4; i++) {
                assertTrue(band.tick().stream().noneMatch(s -> s.volume() == BallBand.LEAD), "it only hums");
            }
            assertEquals(0, band.left());
            for (int i = 0; i < Tune.PHRASES; i++) {
                band.play(i);
            }
            assertEquals(Tune.PHRASES * t.length(), band.left());
            int waited = 0;
            while (band.left() == Tune.PHRASES * t.length()) {
                band.tick();
                assertTrue(++waited <= t.beat(), "it begins on the next beat");
            }
            List<String> want = new ArrayList<>();
            List<String> got = new ArrayList<>();
            int start = 0;
            for (Phrase p : t.phrases()) {
                for (Note n : p.melody()) {
                    want.add(start + Math.round(n.at() * t.beat()) + " " + n.note());
                }
                start += t.length();
            }
            // the first tick of the first phrase was just played: play it again from a fresh band to read it all
            band = new BallBand();
            band.begin(t);
            for (int i = 0; i < Tune.PHRASES; i++) {
                band.play(i);
            }
            int ooms = 0;
            for (int i = 0; i < Tune.PHRASES * t.length(); i++) {
                boolean bass = false;
                for (Sound s : band.tick()) {
                    if (s.volume() == BallBand.LEAD) {
                        got.add(i + " " + s.note());
                    }
                    bass |= s.voice() == Voice.BASS;
                }
                if (bass) {
                    ooms++;
                    assertEquals(t.pickup() * t.beat(), i % t.bar(), "the bass is on the first beat of a bar");
                    assertTrue(band.downbeat());
                }
            }
            assertEquals(want, got, t.name());
            assertEquals(24, ooms);
            assertEquals(0, band.left());
        }
    }

    @Test
    void itHumsWhileItWaitsAndRestsInTheEnd() {
        Tune t = Tune.AUGUSTIN;
        BallBand band = new BallBand();
        band.begin(t);
        band.play(0);
        for (int i = 0; i < t.length(); i++) {
            band.tick();
        }
        int heard = 0;
        for (int i = 0; i < BallBand.HUM * t.bar(); i++) {
            assertTrue(band.sounds());
            heard += band.tick().size();
        }
        assertEquals(BallBand.HUM * 5, heard, "an oom and two pahs of two notes each bar");
        assertEquals(List.of(), band.tick());
        assertFalse(band.sounds());
        band.play(1);
        assertTrue(band.sounds());
        int waited = 0;
        while (band.tick().isEmpty()) {
            assertTrue(++waited < t.beat());
        }
    }

    @Test
    void aTileIsShownWithTheNoteItsPhraseBeginsWith() {
        for (Tune t : Tune.ALL) {
            BallBand band = new BallBand();
            band.begin(t);
            for (int i = 0; i < Tune.PHRASES; i++) {
                band.show(i);
                List<Sound> now = band.tick();
                assertEquals(2, now.size(), "the bass and the note");
                Chord c = t.phrases().get(i).chords().get(t.pickup());
                assertTrue(c.has(now.get(1).note()), t.name() + " " + i);
                for (int k = 1; k < t.bar(); k++) {
                    band.tick();
                }
            }
        }
    }

    @Test
    void theEndIsPlayedOnceMoreWithBellsAndALastChord() {
        for (Tune t : Tune.ALL) {
            BallBand band = new BallBand();
            band.begin(t);
            band.finale();
            assertEquals(BallBand.ENCORE * t.length() + BallBand.LAST, band.left());
            Set<Voice> heard = new HashSet<>();
            int n = 0;
            while (band.left() > 0) {
                for (Sound s : band.tick()) {
                    heard.add(s.voice());
                    s.voice().pitch(s.note());
                }
                n++;
            }
            assertEquals(BallBand.ENCORE * t.length() + BallBand.LAST, n);
            assertTrue(heard.containsAll(Set.of(Voice.BELL, t.lead(), Voice.BASS)));
            assertTrue(band.done());
            assertFalse(band.sounds());
            assertEquals(List.of(), band.tick());
            band.end();
            assertEquals(List.of(), band.tick());
        }
    }

    /** The chime that answers a step is in the chord of that moment, whenever the step comes. */
    @Test
    void theAnswerToAStepIsInTune() {
        for (Tune t : Tune.ALL) {
            BallBand band = new BallBand();
            band.begin(t);
            for (int i = 0; i < Tune.PHRASES; i++) {
                band.play(i);
            }
            for (int i = 0; i < Tune.PHRASES * t.length(); i++) {
                band.tick();
                Sound s = band.ping();
                s.voice().pitch(s.note());
                Chord c = t.phrases().get(i / t.length()).chords().get(i % t.length() / t.beat());
                assertTrue(c.has(s.note()), t.name() + " at " + i);
            }
        }
    }
}
