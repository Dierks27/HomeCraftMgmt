package com.dierks.homecraft.games.clubhouse;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Christmas Elf's hop (0.66.0): two little hops up from its hiding place and back, and all the while it keeps facing
 * the way it has turned (to whoever found it), never back the way its hiding place faces.
 */
class ClubElfTest {

    /** A hiding place that faces west (yaw 90). */
    private static final Location HOME = new Location(null, 100.5, 65, -20.5, 90f, 0f);

    @Test
    void theHopKeepsTheElfFacingItsFinder() {
        float turned = -135f; // it turned to the player who tapped it
        for (long ms = 0; ms <= 2 * ClubElf.HOP_MS + 100; ms += 25) {
            Location at = ClubElf.hopAt(HOME, ms, turned);
            assertEquals(turned, at.getYaw(), 1e-6, "still facing its finder " + ms + " ms into the hop");
            assertEquals(HOME.getX(), at.getX(), 1e-9);
            assertEquals(HOME.getZ(), at.getZ(), 1e-9);
            assertTrue(at.getY() >= HOME.getY() && at.getY() <= HOME.getY() + ClubElf.HOP + 1e-9, "a little hop");
        }
        assertEquals(90f, HOME.getYaw(), 1e-6, "the hiding place itself is not turned");
    }

    @Test
    void twoHopsUpAndBackDownToItsPlace() {
        assertEquals(HOME.getY(), ClubElf.hopAt(HOME, 0, 0f).getY(), 1e-9, "from its place");
        assertEquals(HOME.getY() + ClubElf.HOP, ClubElf.hopAt(HOME, ClubElf.HOP_MS / 2, 0f).getY(), 1e-6, "up");
        assertEquals(HOME.getY(), ClubElf.hopAt(HOME, ClubElf.HOP_MS, 0f).getY(), 1e-6, "down");
        assertEquals(HOME.getY() + ClubElf.HOP, ClubElf.hopAt(HOME, ClubElf.HOP_MS * 3 / 2, 0f).getY(), 1e-6, "again");
        assertTrue(ClubElf.hopping(0) && ClubElf.hopping(2 * ClubElf.HOP_MS - 1));
        assertFalse(ClubElf.hopping(2 * ClubElf.HOP_MS), "two hops, then it stands");
        assertFalse(ClubElf.hopping(-1));
        assertEquals(HOME.getY(), ClubElf.hopAt(HOME, 2 * ClubElf.HOP_MS, 0f).getY(), 1e-9, "back on its place");
        assertEquals(HOME.getY(), ClubElf.hopAt(HOME, 60_000, 45f).getY(), 1e-9);
        assertEquals(45f, ClubElf.hopAt(HOME, 60_000, 45f).getYaw(), 1e-6, "and it stays turned when the hop is over");
    }
}
