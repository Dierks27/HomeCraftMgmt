package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleBody.Feet;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle roamed by a real body ({@link CastleBody}), which finds what the planner's walk from floor to floor can't:
 * a slot beside a corridor, a gap between two posts, a corner one can step into and not out of. On foot she never drops
 * more than a step down (but from the bridge's rail, if she balances on it); nowhere, on foot or jumping, is she stuck
 * or past the hedge; and nowhere she gets to by herself is a place she would be fetched from.
 */
class CastleBodyTest {

    private static final Box BOX = CastleSettings.defaults().box();
    private static final CastleSite SITE = CastlePlanner.plan(BOX);
    private static final CastleBody BODY = new CastleBody(CastlePlanner.drawn(BOX));

    private static boolean may(Feet f) {
        return SITE.mayStand(BOX.minX() + f.px(), BOX.minY() + f.py(), BOX.minZ() + f.pz());
    }

    private static void holds(CastleBody.Roamed r) {
        Set<String> stuck = new TreeSet<>();
        r.stuck().forEach(f -> stuck.add(f.cell()));
        assertEquals(Set.of(), stuck, "nowhere to get into and not out of");
        Set<String> gone = new TreeSet<>();
        Set<String> fetched = new TreeSet<>();
        for (Feet f : r.seen().keySet()) {
            if (f.y() < 0 || CastlePlanner.oval(f.px() - 0.5, f.pz() - 0.5) > 1.02) {
                gone.add(f.cell() + " from " + r.seen().get(f).cell());
            } else if (!may(f)) {
                fetched.add(f.cell());
            }
        }
        assertEquals(Set.of(), gone, "nobody leaves the island");
        assertEquals(Set.of(), fetched, "nobody is fetched from where they came by themselves");
    }

    @Test
    void onFootNothingIsFallenOffAndNowhereIsATrap() {
        CastleBody.Roamed r = BODY.roam(40.5, 16, 87.5, false);
        assertTrue(r.seen().size() > 300_000, "the garden and every floor: " + r.seen().size());
        holds(r);
        Set<String> drops = new TreeSet<>();
        for (Feet f : r.seen().keySet()) {
            for (Feet t : BODY.beside(f)) {
                drop(drops, f, t);
            }
        }
        assertEquals(Set.of(), drops, "no way down but a step at a time");
        for (String name : Set.of("hall", "tea_room", "ballroom", "gallery", "tower_room", "balcony", "unicorn", "waltz")) {
            CastleSite.Spot s = SITE.spot(name);
            assertTrue(r.seen().containsKey(CastleBody.feet(s.x() - BOX.minX(), s.y() - BOX.minY(), s.z() - BOX.minZ())),
                    "walked to: " + name);
        }
    }

    /** More than a step down, unless it is off the bridge's rail or its lamps (a block and a half, onto the bridge). */
    private static void drop(Set<String> drops, Feet from, Feet to) {
        boolean bridge = from.py() <= 17.6 && to.py() >= 15.5 && from.px() > 36 && from.px() < 45 && from.pz() > 61
                && from.pz() < 66;
        if (from.py() - to.py() > 1.01 && !bridge) {
            drops.add(from.cell() + " to " + to.cell());
        }
    }

    @Test
    void jumpingLeadsNowhereWorse() {
        CastleBody.Roamed r = BODY.roam(40.5, 16, 87.5, true);
        assertTrue(r.seen().size() > 320_000, "the furniture's tops too: " + r.seen().size());
        holds(r);
        assertFalse(r.seen().keySet().stream().anyMatch(f -> f.py() > CastlePlanner.ROOM + 3), "onto no roof");
    }
}
