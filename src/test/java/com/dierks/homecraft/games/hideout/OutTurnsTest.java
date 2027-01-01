package com.dierks.homecraft.games.hideout;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Turn and turn about, the leader first. */
class OutTurnsTest {

    private final UUID a = new UUID(0, 1);
    private final UUID b = new UUID(0, 2);
    private final UUID c = new UUID(0, 3);
    private final OutTurns turns = new OutTurns();

    private UUID round(UUID... players) {
        UUID next = turns.next(List.of(players));
        turns.looks(next);
        return next;
    }

    @Test
    void twoTakeTurns() {
        assertEquals(a, round(a, b));
        assertEquals(b, round(a, b));
        assertEquals(a, round(a, b));
        assertNull(turns.next(List.of()));
    }

    @Test
    void threeTakeTurnsAndWhoeverIsNewComesBeforeTheOthersAgain() {
        assertEquals(a, round(a, b));
        assertEquals(b, round(a, b));
        assertEquals(c, round(a, b, c), "never looked: first");
        assertEquals(a, round(a, b, c));
        assertEquals(c, round(b, c).equals(b) ? turns.next(List.of(a, c)) : null, "one is away: whose turn it is of the rest");
    }

    @Test
    void aTappedHeadLooksAndTheTurnsGoOnFromThere() {
        turns.looks(b);
        turns.looks(b);
        assertEquals(a, turns.next(List.of(b, a)));
    }
}
