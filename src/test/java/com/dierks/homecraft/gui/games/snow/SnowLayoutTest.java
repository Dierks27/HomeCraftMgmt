package com.dierks.homecraft.gui.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby;
import com.dierks.homecraft.gui.MenuStyle;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, the Snowball Fight's setup screen: a row a choice, nothing on top of anything else, the big button a whole
 * row, the way out and How to play where every games screen has them, and the helpers' places.
 */
class SnowLayoutTest {

    @Test
    void everyPictureHasASlotOfItsOwn() {
        Set<Integer> used = new HashSet<>();
        List<Integer> singles = List.of(SnowLayout.HEADER, SnowLayout.HOW_LABEL, SnowLayout.EVERYONE, SnowLayout.TEAMS,
                SnowLayout.MY_RED, SnowLayout.MY_GREEN, SnowLayout.TIME_LABEL, SnowLayout.WHO_LABEL,
                MenuStyle.helpSlot(SnowLayout.SIZE), SnowLayout.SIZE - 5);
        for (int s : singles) {
            assertTrue(used.add(s), "slot " + s + " twice");
        }
        for (int[] row : new int[][] {SnowLayout.TIMES, SnowLayout.PLAYERS, SnowLayout.HELPERS}) {
            for (int s : row) {
                assertTrue(used.add(s), "slot " + s + " twice");
            }
        }
        for (int s = SnowLayout.BIG_FROM; s <= SnowLayout.BIG_TO; s++) {
            assertTrue(used.add(s), "the big button's row is its own: " + s);
        }
        for (int s : used) {
            assertTrue(s >= 0 && s < SnowLayout.SIZE);
        }
        assertEquals(36, SnowLayout.BIG_FROM % 9 + 36, "the big button starts a row");
        assertEquals(SnowLayout.BIG_FROM + 8, SnowLayout.BIG_TO, "and fills it");
        assertEquals(SnowLobby.MINUTES.size(), SnowLayout.TIMES.length);
        assertEquals(22, SnowLayout.timeSlot(3));
        assertEquals(-1, SnowLayout.timeSlot(4));
        assertEquals(49, SnowLayout.SIZE - 5, "All done in the middle of the bottom row");
    }

    @Test
    void theHelpersPlacesShowWhoIsInAndOneMore() {
        assertEquals(List.of("npc", "add", ""), SnowLayout.helperPlaces(1, 3, true));
        assertEquals(List.of("npc", "npc", "npc"), SnowLayout.helperPlaces(3, 3, true));
        assertEquals(List.of("add", "", ""), SnowLayout.helperPlaces(0, 3, true));
        assertEquals(List.of("", "", ""), SnowLayout.helperPlaces(1, 3, false), "helpers off: none");
        assertEquals(List.of("npc", "", ""), SnowLayout.helperPlaces(1, 1, true), "one at most: no + after it");
        assertTrue(MenuStyle.visible(SnowLayout.title()) > 0);
    }
}
