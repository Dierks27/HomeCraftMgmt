package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParlorRemoteTest {

    /** Never over a button of the kit that is there as well: 0 party, 3 and 5 a trip, 4 watch live or the bell. */
    @Test
    void itHasAPlaceOfItsOwnInTheBar() {
        assertEquals(0, ParlorRemote.slot(false, false, false));
        assertEquals(0, ParlorRemote.slot(false, true, true));
        assertEquals(5, ParlorRemote.slot(true, false, true));
        assertEquals(4, ParlorRemote.slot(true, true, false));
        assertEquals(-1, ParlorRemote.slot(true, true, true));
    }
}
