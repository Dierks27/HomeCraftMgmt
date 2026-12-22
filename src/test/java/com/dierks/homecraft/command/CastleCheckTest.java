package com.dierks.homecraft.command;

import com.dierks.homecraft.command.ArenaCheck.Claim;
import com.dierks.homecraft.command.CastleCheck.Facts;
import com.dierks.homecraft.command.GamesCheck.Line;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rosebell Castle's rows in {@code /hcm games check}: one plain OK line when all is well or it is off, else what to do. */
class CastleCheckTest {

    private static final String BOX = "x 7936..8015, y 144..207, z 8544..8639";

    private static List<Line> rows(Facts f) {
        List<Line> out = new ArrayList<>();
        CastleCheck.rows(f, out);
        return out;
    }

    private static Line one(Facts f) {
        List<Line> out = rows(f);
        assertEquals(1, out.size(), "one line: " + out);
        return out.get(0);
    }

    @Test
    void offOrWellIsOneOkLine() {
        assertEquals(GamesCheck.Status.OK, one(null).status());
        assertTrue(one(null).what().contains("games.castle.enabled"));
        assertEquals("Rosebell Castle: box fits (" + BOX + "), claimed, castle ready", one(new Facts(true, "games", true,
                BOX, List.of(), Claim.CLAIMED, null, true)).what());
        assertEquals("Rosebell Castle: box fits (" + BOX + "), empty (claimed at its first build), castle being built",
                one(new Facts(true, "games", true, BOX, List.of(), Claim.UNCLAIMED, null, false)).what());
    }

    @Test
    void whatIsWrongSaysWhatToDo() {
        assertTrue(one(new Facts(true, "", false, BOX, List.of(), Claim.CLAIMED, null, false)).fix()
                .contains("games.worlds"));
        assertTrue(one(new Facts(true, "games", false, BOX, List.of(), Claim.CLAIMED, null, false)).what()
                .contains("'games' isn't loaded"));
        Line near = one(new Facts(true, "games", true, BOX, List.of("castle is only 8 blocks from floor_is_lava"),
                Claim.CLAIMED, "its box can't be used", false));
        assertEquals(GamesCheck.Status.FAIL, near.status(), "the reason once, not twice");
        assertTrue(near.fix().contains("games.castle.origin"));
        assertEquals(GamesCheck.Status.WARN, one(new Facts(true, "games", true, BOX, List.of(), Claim.MOVED, null, true))
                .status());
        assertTrue(one(new Facts(true, "games", true, BOX, List.of(), Claim.UNCLAIMED, "its box has 3 blocks -"
                + " /hcm games castle claim confirm clears them", false)).fix().startsWith("/hcm games castle claim"));
        assertTrue(one(new Facts(true, "games", true, BOX, List.of(), Claim.CLAIMED, "it couldn't be built", false)).fix()
                .contains("rebuild"));
    }
}
