package com.dierks.homecraft.unicorn;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flute's tune: short, all of it within what a note block's flute plays, in one key, and nobody else's. */
class FluteTuneTest {

    @Test
    void sevenNotesThatAFlutePlays() {
        List<FluteTune.Note> notes = FluteTune.NOTES;
        assertEquals(7, notes.size());
        int before = -1;
        for (FluteTune.Note n : notes) {
            assertTrue(n.at() > before, "one after the other");
            before = n.at();
            assertTrue(n.pitch() >= 0.5f && n.pitch() <= 2f, "a sound's pitch: " + n.pitch());
            assertTrue(n.colour() >= 0 && n.colour() <= 1);
            // step 0 is F sharp; D major is these seven of the twelve
            assertTrue(Set.of(0, 1, 3, 5, 7, 8, 10).contains(n.step() % 12), "in D: " + n.step());
        }
        assertTrue(before < FluteTune.TICKS, "the last one sounds before the unicorn answers");
        assertTrue(FluteTune.TICKS <= 40, "and she doesn't wait long for it");
        assertEquals(1f, new FluteTune.Note(0, 12).pitch(), 1e-6f);
    }

    /** Horse songs of games are three falling notes said twice; this one has no three notes twice and starts upwards. */
    @Test
    void itIsATuneOfItsOwn() {
        List<Integer> steps = FluteTune.NOTES.stream().map(FluteTune.Note::step).toList();
        assertTrue(steps.get(0) < steps.get(1) && steps.get(1) < steps.get(2));
        Set<List<Integer>> threes = new HashSet<>();
        List<Integer> leaps = new ArrayList<>();
        for (int i = 0; i + 2 < steps.size(); i++) {
            assertTrue(threes.add(steps.subList(i, i + 3)), "no phrase twice");
        }
        for (int i = 1; i < steps.size(); i++) {
            leaps.add(steps.get(i) - steps.get(i - 1));
            assertNotEquals(0, leaps.getLast());
        }
        assertEquals(List.of(5, 2, 7, -2, -3, 8), leaps);
    }
}
