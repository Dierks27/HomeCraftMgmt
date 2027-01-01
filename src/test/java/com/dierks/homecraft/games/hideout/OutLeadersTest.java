package com.dierks.homecraft.games.hideout;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Two leaders who choose at once, far from each other: each has the places round themselves. */
class OutLeadersTest {

    @Test
    void anotherLeadersPlacesAreNotMine() {
        OutHelpers h = new OutHelpers(null, null);
        UUID dad = new UUID(0, 1);
        UUID far = new UUID(0, 2);
        h.know(far, null, new OutNooks.Cell(5000, 64, 5000), 28, List.of(new OutNooks.Nook(new OutNooks.Cell(5010, 64, 5000), 0.1)));
        assertEquals(0, h.ready(dad, 28));
        h.know(dad, null, new OutNooks.Cell(0, 64, 0), 28, List.of(new OutNooks.Nook(new OutNooks.Cell(10, 64, 0), 0.1),
                new OutNooks.Nook(new OutNooks.Cell(-10, 64, 0), 0.1)));
        assertEquals(1, h.ready(far, 28), "and mine don't push theirs away");
        assertEquals(2, h.ready(dad, 28));
        assertEquals(0, h.ready(dad, 16), "another size is looked for anew");
        h.forget(far);
        assertEquals(0, h.ready(far, 28));
    }
}
