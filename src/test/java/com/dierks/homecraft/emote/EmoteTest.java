package com.dierks.homecraft.emote;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmoteTest {

    @Test
    void elevenCanBePicked() {
        assertEquals(11, Emote.all().size());
        Set<String> ids = new HashSet<>();
        for (Emote e : Emote.values()) {
            assertTrue(e.id().matches("[a-z]+") && ids.add(e.id()), e.id());
        }
        assertEquals(2, Emote.all().stream().filter(Emote::two).count());
    }

    @Test
    void aWordFindsIt() {
        for (Emote e : Emote.all()) {
            assertEquals(e, Emote.byId(e.id()));
            assertEquals(e, Emote.byId(e.id().toUpperCase()));
        }
        assertEquals(Emote.FIVE, Emote.byId("high_five"));
        assertEquals(Emote.FIVE, Emote.byId("five"));
        assertEquals(Emote.BOW, Emote.byId("curtsy"), "whoever wears a skirt curtsies anyway");
        for (String no : new String[]{null, "", "catch", "peekaboo"}) {
            assertNull(Emote.byId(no), no);
        }
    }

    @Test
    void aBowIsACurtsyInASkirt() {
        assertEquals(Emote.CURTSY, Emote.BOW.dressed(true));
        assertEquals(Emote.BOW, Emote.BOW.dressed(false));
        assertEquals(Emote.WAVE, Emote.WAVE.dressed(true));
    }

    @Test
    void theScreenHasEveryPictureOnceAndNothingLiesOverAnother() {
        Set<Integer> taken = new HashSet<>(EmoteLayout.gap());
        assertTrue(taken.add(EmoteLayout.EXIT) && taken.add(EmoteLayout.AGAIN));
        for (Emote e : Emote.all()) {
            int[] s = EmoteLayout.slots(e);
            assertEquals(4, s.length);
            assertTrue(s[1] == s[0] + 1 && s[2] == s[0] + 9 && s[3] == s[0] + 10 && s[0] % 9 < 8, e + " " + Arrays.toString(s));
            for (int slot : s) {
                assertTrue(slot >= 0 && slot < EmoteLayout.SIZE && taken.add(slot), e + " " + slot);
            }
        }
        assertEquals(49, EmoteLayout.AGAIN, "the mouse stands there as the screen opens");
        assertFalse(EmoteLayout.EXIT == EmoteLayout.AGAIN);
    }
}
