package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.Spell.Quest;
import com.dierks.homecraft.wand.WandBook.Credit;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Spell School's rules, on one player's book: three spells from the start, one quest at a time in order, only the
 * right thing counts, the last step learns the spell, and the chosen spell is always one that can be cast.
 */
class WandBookTest {

    private static final Predicate<Spell> ALL = s -> true;

    @Test
    void aNewBookHasTheStartingSpells() {
        WandBook book = new WandBook();
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.DANCE), book.known(ALL));
        assertSame(Spell.SPARKLE, book.selected(ALL), "the first one is on the wand");
        assertSame(Spell.BLOOM, book.next(ALL), "and the third is the first to learn");
        assertFalse(book.knows(Spell.BLOOM));
        assertFalse(book.knows(null));
        assertEquals(0, book.progress(Spell.BLOOM));
        assertEquals(0, book.progress(Spell.SPARKLE), "a starting spell has no quest");
    }

    @Test
    void onlyTheNextSpellsQuestCounts() {
        WandBook book = new WandBook();
        assertNull(book.credit(Quest.Kind.CAST, Spell.BUBBLES, 1, ALL), "Bloom asks for Sparkle, not Bubbles");
        assertNull(book.credit(Quest.Kind.JUMP, null, 1, ALL), "nor for jumping");
        assertNull(book.credit(Quest.Kind.CAST, null, 1, ALL));
        assertNull(book.credit(Quest.Kind.CAST, Spell.SPARKLE, 0, ALL), "nothing counted is nothing");
        assertEquals(new Credit(Spell.BLOOM, 1, false), book.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL));
        assertEquals(1, book.progress(Spell.BLOOM));
        assertEquals(0, book.progress(Spell.FIREWORKS), "a later quest waits its turn (Bubbles counted for nothing)");
    }

    @Test
    void theLastStepLearnsTheSpellAndTheNextQuestBegins() {
        WandBook book = new WandBook();
        for (int i = 1; i < 9; i++) {
            Credit c = book.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL);
            assertEquals(new Credit(Spell.BLOOM, i, false), c);
        }
        assertEquals(new Credit(Spell.BLOOM, 9, true), book.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL));
        assertTrue(book.knows(Spell.BLOOM));
        assertEquals(9, book.progress(Spell.BLOOM), "a learned spell's bar is full");
        assertSame(Spell.BUTTERFLIES, book.next(ALL));
        assertNull(book.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL), "Sparkle counts for nothing now");
        // a big step never goes over the goal
        assertEquals(new Credit(Spell.BUTTERFLIES, 3, true), book.credit(Quest.Kind.CAST, Spell.BLOOM, 50, ALL));
    }

    @Test
    void theWholeSchoolInOrder() {
        WandBook book = new WandBook();
        int steps = 0;
        for (Spell next = book.next(ALL); next != null; next = book.next(ALL)) {
            Quest q = next.quest();
            Spell cast = q.kind() == Quest.Kind.CAST ? Spell.byId(q.spell()) : null;
            assertTrue(cast == null || book.knows(cast), next.id() + " asks for a spell she has: " + q.spell());
            Credit c = book.credit(q.kind(), cast, 1, ALL);
            assertSame(next, c.spell());
            assertTrue(++steps < 500);
        }
        assertEquals(Spell.values().length, book.learned().size());
        assertEquals(List.of(Spell.values()), book.known(ALL));
        assertNull(book.credit(Quest.Kind.JUMP, null, 1, ALL), "nothing left to learn");
    }

    @Test
    void choosingAndDialling() {
        WandBook book = new WandBook();
        assertFalse(book.select(Spell.GIANT), "not learned: not chosen");
        assertSame(Spell.SPARKLE, book.selected(ALL));
        assertTrue(book.select(Spell.BUBBLES));
        assertSame(Spell.BUBBLES, book.selected(ALL));
        assertSame(Spell.DANCE, book.cycle(1, ALL));
        assertSame(Spell.SPARKLE, book.cycle(-1, ALL));
        book.learn(Spell.FLOAT);
        assertSame(Spell.FLOAT, book.cycle(1, ALL));
        assertSame(Spell.SPARKLE, book.cycle(-1, ALL));
        assertTrue(book.select(Spell.DANCE));
        assertSame(Spell.SPARKLE, book.cycle(1, ALL), "round and round");
        assertTrue(book.select(Spell.BUBBLES));
        // the chosen spell switched off: the wand casts the first that is on, and the dial skips it
        Predicate<Spell> noBubbles = s -> s != Spell.BUBBLES;
        assertSame(Spell.SPARKLE, book.selected(noBubbles));
        assertEquals(List.of(Spell.SPARKLE, Spell.FLOAT, Spell.DANCE), book.known(noBubbles));
        assertSame(Spell.FLOAT, book.cycle(1, noBubbles));
        assertNull(book.selected(s -> false), "nothing on: nothing to cast");
        assertNull(book.cycle(1, s -> false));
    }

    @Test
    void anAdminsUnlockJustStopsBeingNext() {
        WandBook book = new WandBook();
        assertTrue(book.learn(Spell.BLOOM));
        assertFalse(book.learn(Spell.BLOOM), "already learned");
        assertFalse(book.learn(null));
        assertSame(Spell.BUTTERFLIES, book.next(ALL));
        assertTrue(book.learn(Spell.GIANT), "out of turn");
        assertSame(Spell.BUTTERFLIES, book.next(ALL), "the School carries on where it was");
        assertTrue(book.known(ALL).contains(Spell.GIANT));
    }

    @Test
    void aSwitchedOffSpellIsSkippedAndNeverBlocksTheSchool() {
        Predicate<Spell> noBloom = s -> s != Spell.BLOOM;
        WandBook book = new WandBook();
        assertSame(Spell.BUTTERFLIES, book.next(noBloom), "Bloom is off: Butterflies is next");
        // Butterflies asks for Bloom, which can't be cast: it is learned at once rather than never
        assertEquals(List.of(Spell.BUTTERFLIES), book.settle(noBloom));
        assertTrue(book.knows(Spell.BUTTERFLIES));
        assertSame(Spell.FIREWORKS, book.next(noBloom), "and the next quest can be done (cast Bubbles)");
        assertEquals(List.of(), book.settle(noBloom));
        assertEquals(List.of(), new WandBook().settle(ALL), "with everything on, nothing is given away");
    }

    @Test
    void aBookComesBackFromItsCounters() {
        Map<String, Long> counters = new HashMap<>();
        counters.put(WandBook.learnedKey(Spell.BLOOM), 1L);
        counters.put(WandBook.questKey(Spell.BUTTERFLIES), 2L);
        counters.put(WandBook.questKey(Spell.FLOAT), 999L);
        counters.put(WandBook.SELECTED, (long) Spell.BLOOM.number());
        counters.put("wand:learned:abracadabra", 1L);
        counters.put("wand:something_new", 7L);
        WandBook book = WandBook.of(counters);
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.BLOOM, Spell.DANCE), book.known(ALL));
        assertSame(Spell.BLOOM, book.selected(ALL));
        assertEquals(2, book.progress(Spell.BUTTERFLIES));
        assertEquals(Spell.FLOAT.quest().goal(), book.progress(Spell.FLOAT), "never over the goal");
        assertEquals(new Credit(Spell.BUTTERFLIES, 3, true), book.credit(Quest.Kind.CAST, Spell.BLOOM, 1, ALL));
        // a chosen spell that isn't learned (an admin's reset) falls back to the first
        Map<String, Long> odd = new HashMap<>();
        odd.put(WandBook.SELECTED, (long) Spell.GIANT.number());
        assertSame(Spell.SPARKLE, WandBook.of(odd).selected(ALL));
        odd.put(WandBook.SELECTED, 99L);
        assertSame(Spell.SPARKLE, WandBook.of(odd).selected(ALL));
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.DANCE), WandBook.of(null).known(ALL));
    }

    @Test
    void danceIsEverybodysAndShownToEachOnce() {
        // a player in the middle of the School, from before there was a Dance
        Map<String, Long> old = new HashMap<>();
        old.put(WandBook.learnedKey(Spell.BLOOM), 1L);
        old.put(WandBook.questKey(Spell.BUTTERFLIES), 2L);
        old.put(WandBook.SELECTED, (long) Spell.BLOOM.number());
        WandBook book = WandBook.of(old);
        assertTrue(book.knows(Spell.DANCE), "hers at once");
        assertSame(Spell.BUTTERFLIES, book.next(ALL), "and the School goes on where it was");
        assertEquals(2, book.progress(Spell.BUTTERFLIES));
        assertSame(Spell.BLOOM, book.selected(ALL));
        assertSame(Spell.DANCE, book.surprise(ALL), "she hasn't seen it yet");
        assertNull(book.surprise(s -> s != Spell.DANCE), "switched off: nothing to show");
        assertTrue(book.meet(Spell.DANCE));
        assertFalse(book.meet(Spell.DANCE), "once");
        assertNull(book.surprise(ALL));
        assertFalse(book.meet(Spell.SPARKLE), "the first two were always there");
        // and it is never shown again: its learned mark says so
        old.put(WandBook.learnedKey(Spell.DANCE), 1L);
        assertNull(WandBook.of(old).surprise(ALL));
        // somebody with every spell has nothing more to learn, and still gets the new one
        for (Spell s : Spell.values()) {
            old.put(WandBook.learnedKey(s), 1L);
        }
        old.remove(WandBook.learnedKey(Spell.DANCE));
        assertNull(WandBook.of(old).next(ALL));
        assertSame(Spell.DANCE, WandBook.of(old).surprise(ALL));
    }

    @Test
    void theKeysAreTheWandsOwn() {
        assertEquals("wand:spell", WandBook.SELECTED);
        assertEquals("wand:learned:bloom", WandBook.learnedKey(Spell.BLOOM));
        assertEquals("wand:quest:rainbow_sheep", WandBook.questKey(Spell.RAINBOW_SHEEP));
        for (Spell s : Spell.values()) {
            assertTrue(WandBook.learnedKey(s).startsWith(WandBook.PREFIX));
            assertTrue(WandBook.questKey(s).startsWith(WandBook.PREFIX));
        }
    }
}
