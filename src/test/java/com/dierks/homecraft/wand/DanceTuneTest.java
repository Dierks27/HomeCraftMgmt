package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceTune.Note;
import com.dierks.homecraft.wand.DanceTune.Voice;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tunes: in key, every strong note at home in its chord, each another one, and no tune twice in a row. */
class DanceTuneTest {

    private static final int BAR = DanceFigure.BAR;
    private static final int TUNE = DanceTune.BARS * BAR;

    private static List<Note> lead(DanceTune tune, int t) {
        return tune.at(t).stream().filter(Note::lead).toList();
    }

    @Test
    void manyTunesInDifferentMoods() {
        assertTrue(DanceTune.ALL.size() >= 6, "five new ones and the first: " + DanceTune.ALL.size());
        Set<String> titles = new HashSet<>();
        Set<Voice> leads = new HashSet<>();
        Set<DanceTune.Mood> moods = EnumSet.noneOf(DanceTune.Mood.class);
        for (DanceTune tune : DanceTune.ALL) {
            assertTrue(titles.add(tune.title()), tune.title());
            moods.add(tune.mood());
            for (int t = 0; t < TUNE; t++) {
                lead(tune, t).forEach(n -> leads.add(n.voice()));
            }
        }
        assertEquals(DanceTune.ALL.size(), leads.size(), "each has an instrument of its own for the melody");
        assertEquals(EnumSet.allOf(DanceTune.Mood.class), moods);
    }

    @Test
    void everyTuneGoesRoundAndFitsTheBars() {
        for (DanceTune tune : DanceTune.ALL) {
            int melody = 0;
            for (int t = 0; t < TUNE; t++) {
                List<Note> notes = tune.at(t);
                assertEquals(notes, tune.at(t + TUNE), "round and round");
                assertEquals(notes, tune.at(t - TUNE));
                assertTrue(notes.isEmpty() || t % 10 == 0 || t % 10 >= 5, tune.title() + " is on the beat: " + t);
                for (Note n : notes) {
                    assertTrue(n.key() >= 0 && n.key() <= 24, tune.title() + ": a note a note block has: " + n);
                    assertTrue(n.pitch() >= 0.5f && n.pitch() <= 2f && n.loud() > 0 && n.loud() <= 1);
                    assertTrue(n.voice().under <= n.voice().lead / 2, "the melody is on top");
                }
                melody += lead(tune, t).size();
                if (t % BAR == 3 * DanceFigure.BEAT) {
                    assertFalse(notes.isEmpty(), "the animals call on this beat: " + tune.title() + " at " + t);
                }
            }
            assertTrue(melody >= 20, tune.title() + " is a tune: " + melody);
        }
    }

    /** The chord of a moment, off its accompaniment: nothing else is in there. */
    private static Set<Integer> under(DanceTune tune, int t) {
        int from = t / 20 * 20;
        Set<Integer> out = new HashSet<>();
        for (int i = from; i < from + 20; i++) {
            for (Note n : tune.at(i)) {
                if (!n.lead() && !EnumSet.of(Voice.DRUM, Voice.SNARE, Voice.HAT).contains(n.voice())) {
                    out.add(n.key() % 12);
                }
            }
        }
        return out;
    }

    /** How far apart two notes are for the ear: 1 is a scrape. */
    private static int apart(int a, int b) {
        int d = Math.floorMod(a - b, 12);
        return Math.min(d, 12 - d);
    }

    @Test
    void strongNotesSitInTheirChord() {
        int[] major = {0, 2, 4, 5, 7, 9, 11};
        assertEquals(12 + 7 + 4, DanceTune.key("5'", 4, major));
        assertEquals(-1, DanceTune.key(".", 4, major));
        assertEquals(List.of(9, 13, 16), java.util.Arrays.stream(DanceTune.chord("IV", 4, major)).boxed().toList());
        assertEquals(List.of(13, 16, 20), java.util.Arrays.stream(DanceTune.chord("vi", 4, major)).boxed().toList());
        for (DanceTune tune : DanceTune.ALL) {
            List<Integer> melody = new ArrayList<>();
            List<Integer> when = new ArrayList<>();
            for (int t = 0; t < TUNE; t++) {
                for (Note n : lead(tune, t)) {
                    melody.add(n.key());
                    when.add(t);
                    // nothing that sounds with it scrapes against it
                    for (Note other : tune.at(t)) {
                        assertTrue(other.lead() || EnumSet.of(Voice.DRUM, Voice.SNARE, Voice.HAT).contains(other.voice())
                                || apart(n.key(), other.key()) != 1, tune.title() + " scrapes at " + t + ": " + tune.at(t));
                    }
                }
            }
            for (int i = 0; i < melody.size(); i++) {
                int t = when.get(i);
                int next = i + 1 < melody.size() ? melody.get(i + 1) : melody.get(i);
                assertTrue(Math.abs(next - melody.get(i)) <= 12, tune.title() + " can be sung at " + t);
                if (t % 20 == 0) {
                    Set<Integer> chord = tune.chordAt(t);
                    assertTrue(chord.containsAll(under(tune, t)), tune.title() + " " + chord + " " + under(tune, t));
                    // of the chord, or one step beside it and straight home
                    assertTrue(chord.contains(melody.get(i) % 12) || Math.abs(next - melody.get(i)) <= 2
                                    && chord.contains(next % 12),
                            tune.title() + " is out of its chord " + chord + " at " + t + ": " + melody.get(i));
                }
            }
            int home = Math.floorMod(tune.at(0).stream().filter(n -> !n.lead()).findFirst().orElseThrow().key(), 12);
            assertEquals(home, tune.at((DanceTune.BARS - 1) * BAR).stream().filter(n -> !n.lead()).findFirst().orElseThrow()
                    .key() % 12, tune.title() + " comes home");
            assertTrue(tune.chordAt(TUNE - 1).contains(melody.getLast() % 12), tune.title() + " ends well");
        }
    }

    @Test
    void noTwoTunesAreTheSameMelody() {
        for (DanceTune a : DanceTune.ALL) {
            for (DanceTune b : DanceTune.ALL) {
                if (a == b) {
                    continue;
                }
                int same = 0;
                for (int bar = 0; bar < DanceTune.BARS; bar++) {
                    same += shape(a, bar).equals(shape(b, bar)) ? 1 : 0;
                }
                assertTrue(same <= 1, a.title() + " and " + b.title() + " have " + same + " bars in common");
            }
        }
    }

    /** A bar of melody whatever key it is in: when, and how far from its first note. */
    private static List<Integer> shape(DanceTune tune, int bar) {
        List<Integer> out = new ArrayList<>();
        int first = -1;
        for (int t = 0; t < BAR; t++) {
            for (Note n : lead(tune, bar * BAR + t)) {
                first = first < 0 ? n.key() : first;
                out.add(t);
                out.add(n.key() - first);
            }
        }
        return out;
    }

    @Test
    void neverTheTuneJustHeard() {
        Random rng = new Random(5);
        List<DanceTune> heard = new ArrayList<>();
        Set<DanceTune> all = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            DanceTune next = DanceTune.next(rng, heard);
            assertFalse(heard.subList(0, Math.min(3, heard.size())).contains(next), "not one of the last three");
            all.add(next);
            heard.addFirst(next);
        }
        assertEquals(new HashSet<>(DanceTune.ALL), all);
    }

    @Test
    void theNextTuneWhenOneIsOverAndSomebodyDancesOn() {
        int round = DanceTune.BARS * DanceFigure.BAR;
        assertTrue(DanceTune.over(round, 200) && DanceTune.over(5L * round, 120));
        assertFalse(DanceTune.over(0, 320), "the first has only begun");
        assertFalse(DanceTune.over(round - 1, 200) || DanceTune.over(round + 40, 200), "never in the middle");
        assertFalse(DanceTune.over(round, 80), "nor for the last bar and the bow");
    }
}
