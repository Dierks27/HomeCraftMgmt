package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.45.0, the owner: "make the dark door the secret room and the star the casino so you must know how to get into it
 * so no kiddos can play. Also maybe make a permission that I can set for folks." The Parlor's star needs its own
 * permission AND the games of chance's; the secret room's door only its own.
 */
class ParlorWayInTest {

    @Test
    void theParlorsStarNeedsBothPermissions() {
        assertEquals("hcm.clubhouse.parlor+hcm.games.chance", SideRooms.PARLOR_WAY_IN);
        assertTrue(SideRooms.allOf(SideRooms.PARLOR_WAY_IN, Set.of("hcm.clubhouse.parlor", "hcm.games.chance")::contains));
        assertFalse(SideRooms.allOf(SideRooms.PARLOR_WAY_IN, Set.of("hcm.games.chance")::contains),
                "locked down: the Parlor's permission taken away");
        assertFalse(SideRooms.allOf(SideRooms.PARLOR_WAY_IN, Set.of("hcm.clubhouse.parlor")::contains),
                "a child without the games of chance never sees the star");
        assertTrue(SideRooms.allOf(SideRooms.SECRET_PERMISSION, Set.of("hcm.clubhouse.secretroom")::contains));
        assertFalse(SideRooms.allOf(SideRooms.SECRET_PERMISSION, Set.<String>of()::contains));
    }

    /** What the father is told, in the status and in the shipped words: the book the planner has. */
    @Test
    void theOwnersWordsNameTheRightBook() throws java.io.IOException {
        ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(ClubhouseSettings.defaults().domeBox());
        assertEquals("the secret way into the Game Parlor: crouch and tap the book at 6081 168 8549 (only for players"
                + " with both hcm.clubhouse.parlor and hcm.games.chance)", ClubhouseAdmin.parlorLine(book, true));
        assertEquals("the secret way into the Game Parlor: crouch and tap the north wall's plank at 6089 163 8544 (only for"
                + " players with both hcm.clubhouse.parlor and hcm.games.chance)", ClubhouseAdmin.parlorLine(
                ClubhousePlanner.parlorStar(ClubhouseSettings.defaults().box()), false));
        for (String f : java.util.List.of("config.yml", "plugin.yml")) {
            String s = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources", f))
                    .replaceAll("\\s+#?\\s*", " ");
            assertTrue(s.toLowerCase(java.util.Locale.ROOT).contains("top row, second book from the left"), f);
            assertTrue(s.contains("last bookcase by the tall windows"), f);
        }
        String guide = java.nio.file.Files.readString(java.nio.file.Path.of("docs/games-guide.md"));
        assertFalse(guide.contains("second book"), "children may read the guide: it says to ask the owner");
    }
}
