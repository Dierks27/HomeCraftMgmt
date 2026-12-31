package com.dierks.homecraft.emote;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnseenTest {

    private final List<String> said = new ArrayList<>();
    private boolean here = true;
    private final UUID dad = new UUID(1, 1);
    private final Unseen unseen = new Unseen(new Unseen.Told() {
        @Override
        public boolean here(UUID viewer) {
            return here;
        }

        @Override
        public void clothes(UUID viewer, boolean on) {
            said.add(on ? "dressed" : "bare");
        }

        @Override
        public void seen(UUID viewer, boolean seen) {
            said.add(seen ? "seen" : "gone");
        }
    });

    /** Never an empty dress that stands there, never somebody bare. */
    @Test
    void clothesFirstBothWays() {
        unseen.gone(dad);
        unseen.gone(dad);
        assertEquals(List.of("bare", "gone"), said, "said once");
        assertTrue(unseen.isGone(dad));
        said.clear();
        unseen.back();
        unseen.back();
        assertEquals(List.of("dressed", "seen"), said, "and back once");
        assertFalse(unseen.isGone(dad));
    }

    @Test
    void whoeverComesInSightAnewIsToldAgain() {
        unseen.gone(dad);
        unseen.anew(dad);
        unseen.gone(dad);
        assertEquals(List.of("bare", "gone", "bare", "gone"), said);
    }

    @Test
    void nobodyIsToldAnythingWhoIsntThere() {
        here = false;
        unseen.gone(dad);
        unseen.back();
        here = true;
        unseen.gone(dad);
        here = false;
        said.clear();
        unseen.back();
        assertEquals(List.of(), said);
        assertFalse(unseen.isGone(dad), "forgotten all the same");
    }
}
