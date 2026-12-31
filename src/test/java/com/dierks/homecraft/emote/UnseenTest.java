package com.dierks.homecraft.emote;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnseenTest {

    private final List<String> said = new ArrayList<>();
    private boolean here = true;
    private final UUID dad = new UUID(1, 1);
    private UUID stuck = new UUID(9, 9);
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
            if (stuck.equals(viewer)) {
                throw new IllegalStateException("this one can't be told");
            }
            said.add(seen ? "seen" : "gone");
        }

        @Override
        public void free(UUID viewer) {
            said.add("free");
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
        assertEquals(List.of("dressed", "seen", "free"), said, "and back once");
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
        assertEquals(List.of("free"), said, "but what the server keeps from them is given back");
        assertFalse(unseen.isGone(dad), "forgotten all the same");
    }

    /** Somebody they were hidden from altogether goes to another world: they must not stay hidden from them there. */
    @Test
    void whoeverGoesToAnotherWorldIsSetFree() {
        unseen.gone(dad);
        said.clear();
        unseen.left(dad);
        assertEquals(List.of("free"), said);
        assertFalse(unseen.isGone(dad));
        said.clear();
        unseen.back();
        assertEquals(List.of(), said);
    }

    /** What they pick up in the meantime would hang in the air. */
    @Test
    void whatTheyPickUpIsHiddenAsWell() {
        unseen.bare();
        assertEquals(List.of(), said, "nobody they are gone for");
        unseen.gone(dad);
        said.clear();
        unseen.bare();
        assertEquals(List.of("bare"), said);
    }

    @Test
    void oneWhoCantBeToldKeepsNobodyElseFromSeeing() {
        List<UUID> all = List.of(dad, new UUID(1, 2), new UUID(1, 3), new UUID(1, 4));
        all.forEach(unseen::gone);
        said.clear();
        stuck = all.get(1);
        assertThrows(IllegalStateException.class, unseen::back);
        assertEquals(3, said.stream().filter("seen"::equals).count());
        assertEquals(4, said.stream().filter("free"::equals).count());
        all.forEach(v -> assertFalse(unseen.isGone(v)));
    }
}
