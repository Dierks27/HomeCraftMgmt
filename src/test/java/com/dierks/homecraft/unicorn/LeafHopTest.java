package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.LeafHop.Is;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A slope or a flat wood as rows of letters from above to below, one letter a block along x: '#' ground, 'l' leaves, ' ' air. */
class LeafHopTest {

    /** The lowest row is y 0; it stands in block x 2 on whatever is under it. */
    private static LeafHop.Wood wood(String... rows) {
        return (x, y, z) -> {
            int row = rows.length - 1 - y;
            if (row < 0 || x < 0) {
                return row < 0 ? Is.FREE : Is.STOPS;
            }
            char c = row >= rows.length || x >= rows[row].length() ? '#' : rows[row].charAt(x);
            return c == '#' ? Is.STOPS : c == 'l' ? Is.LEAVES : Is.FREE;
        };
    }

    private static LeafHop.Place from(LeafHop.Wood w) {
        return LeafHop.behind(w, 2.5, 1, 0.5, 1, 0, 2);
    }

    @Test
    void behindTheLeavesOnTheFlat() {
        LeafHop.Place p = from(wood(
                "           ",
                "    ll     ",
                "    ll     ",
                "    ll     ",
                "###########"));
        assertNotNull(p);
        assertEquals(1, p.y());
        assertEquals(6.75, p.x(), 0.01, "with all of it out of them");
    }

    /** Low branches over a step of two blocks: no room to climb, and nothing but leaves in the way. */
    @Test
    void upAStepUnderLowBranches() {
        LeafHop.Place p = from(wood(
                "           ",
                "           ",
                "   llll    ",
                "   llll    ",
                "    #######",
                "    #######",
                "###########"));
        assertNotNull(p);
        assertEquals(3, p.y());
    }

    /** The trunk in the middle of the leaves is gone round. */
    @Test
    void pastATrunk() {
        LeafHop.Wood w = (x, y, z) -> y <= 0 ? Is.STOPS : x >= 4 && x <= 6 && z >= -2 && z <= 3
                ? x == 5 && z == 0 ? Is.STOPS : Is.LEAVES : Is.FREE;
        LeafHop.Place p = LeafHop.behind(w, 2.5, 1, 0.5, 1, 0, 2);
        assertNotNull(p);
        assertEquals(1, p.y());
        assertTrue(p.x() > 3.5 && Math.abs(p.z() - 0.5) > 1, "on, and past it: " + p);
    }

    @Test
    void nothingButLeavesIsGoneThrough() {
        assertNull(from(wood("    l#    ", "    l#    ", "    l#    ", "    l#    ", "    l#    ", "##########")), "a wall behind them");
        assertNull(from(wood("          ", "          ", "          ", "##########")), "no leaves: whatever holds it, it isn't they");
        assertNull(from(wood("  llllllllllllllllll", "  llllllllllllllllll", "  llllllllllllllllll", "  llllllllllllllllll",
                "  llllllllllllllllll", "  llllllllllllllllll", "####################")), "too deep");
    }

    /** Never out over an edge. */
    @Test
    void thereIsGroundWhereItComesOut() {
        assertNull(from(new LeafHop.Wood() {
            private final LeafHop.Wood w = wood("    ll         ", "    ll         ", "    ll         ", "######         ");

            @Override
            public Is at(int x, int y, int z) {
                return w.at(x, y, z);
            }
        }));
    }
}
