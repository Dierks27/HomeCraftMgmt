package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.remote.Seen;
import com.dierks.homecraft.football.remote.Tile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParlorRemoteTest {

    private static final Team A = new Team("1", "WSH", "Commanders", "", 1, 2);
    private static final Team H = new Team("2", "CIN", "Bengals", "", 3, 4);

    private static Tile tile(String id, Tile.When when, String play, boolean behind) {
        return new Tile(id, A, H, 0, when, 2, new Seen.Stop(play, 2, false, behind, ""));
    }

    /** Never over a button of the kit that is there as well: 0 party, 3 and 5 a trip, 4 watch live or the bell. */
    @Test
    void itHasAPlaceOfItsOwnInTheBar() {
        assertEquals(0, ParlorRemote.slot(false, false, false));
        assertEquals(0, ParlorRemote.slot(false, true, true));
        assertEquals(5, ParlorRemote.slot(true, false, true));
        assertEquals(4, ParlorRemote.slot(true, true, false));
        assertEquals(-1, ParlorRemote.slot(true, true, true));
    }

    @Test
    void whatWasOnLastComesOnAgain() {
        Tile one = tile("111", Tile.When.LIVE, "", false);
        Tile two = tile("222", Tile.When.LIVE, "p", false);
        Tile half = tile("333", Tile.When.REPLAY, "p", false);
        Tile whole = tile("444", Tile.When.REPLAY, "", false);
        List<Tile> all = List.of(one, two, half, whole);
        assertEquals(two, ParlorRemote.next(all, "222"), "and not the other one that is on");
        assertEquals(half, ParlorRemote.next(all, "333"));
        assertEquals(one, ParlorRemote.next(all, "444"), "that one he has seen");
        assertEquals(one, ParlorRemote.next(all, ""));
        assertNull(ParlorRemote.next(List.of(half, whole), ""));
    }

    /** Whoever was behind by choice doesn't come back to the score of now. */
    @Test
    void andWhereHeWas() {
        assertTrue(ParlorRemote.goesOn(tile("1", Tile.When.REPLAY, "p", false)));
        assertTrue(ParlorRemote.goesOn(tile("1", Tile.When.LIVE, "p", true)));
        assertFalse(ParlorRemote.goesOn(tile("1", Tile.When.LIVE, "p", false)));
        assertFalse(ParlorRemote.goesOn(tile("1", Tile.When.LIVE, "", false)));
    }

    /** The ticker under the big screen tells of a game only when it was watched to its end. */
    @Test
    void theTickerTellsNothingTheRemoteHides() {
        List<Tile> all = List.of(tile("111", Tile.When.REPLAY, "p", false));
        assertFalse(ParlorRemote.told(null, new Seen(), "WAS", "CIN"));
        assertFalse(ParlorRemote.told(all, new Seen(), "WAS", "CIN"));
        Seen done = Seen.parse("111::0:1:0:");
        assertTrue(ParlorRemote.told(all, done, "WAS", "CIN"));
        assertFalse(ParlorRemote.told(all, done, "KC", "CIN"));
    }

    /** The last week of the season, and a week later the same two again in the same stadium. */
    @Test
    void norOfTheSecondGameOfTheSameTwo() {
        Seen first = Seen.parse("111::0:1:0:");
        Tile old = tile("111", Tile.When.REPLAY, "", false);
        assertTrue(ParlorRemote.told(List.of(old, tile("222", Tile.When.SOON, "", false)), first, "WAS", "CIN"), "that one has no score yet");
        for (Tile.When when : List.of(Tile.When.LIVE, Tile.When.REPLAY)) {
            List<Tile> both = List.of(tile("222", when, "", false), old);
            assertFalse(ParlorRemote.told(both, first, "WAS", "CIN"));
            assertTrue(ParlorRemote.told(both, Seen.parse("111::0:1:0:;222::0:1:0:"), "WAS", "CIN"));
        }
    }
}
