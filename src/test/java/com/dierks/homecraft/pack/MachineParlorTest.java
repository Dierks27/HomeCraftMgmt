package com.dierks.homecraft.pack;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What {@link MachineParlor}'s models need beyond {@link MachineArtTest}: low things on a table, signs seen from below. */
class MachineParlorTest {

    private static double[] reach(String name) throws IOException {
        double[] at = {99, 99, -99, -99}; // lowest y, nearest and furthest z, highest y
        for (MachineView.Quad q : new MachineView(PackModels.files(Set.of(), Set.of()), null).quads(name)) {
            for (double[] p : q.p()) {
                at[0] = Math.min(at[0], p[1]);
                at[1] = Math.min(at[1], p[2]);
                at[2] = Math.max(at[2], p[2]);
                at[3] = Math.max(at[3], p[1]);
            }
        }
        return at;
    }

    @Test
    void paintsTheWholeFamily() {
        Map<String, Function<String, MachineModel>> out = new LinkedHashMap<>();
        MachineParlor.add(out);
        assertEquals(Set.of("machine_coin", "machine_cards", "machine_ticket", "machine_sportsbook", "machine_holdem",
                "machine_bingo", "door_arcade", "door_trophy"), out.keySet());
        out.keySet().forEach(n -> assertTrue(ClubModels.named(n) != null && MachineArt.json(n) != null, n));
    }

    /** Whoever sits at a card table looks over what lies on it at the others. */
    @Test
    void cardTablesStayLow() throws IOException {
        for (String name : new String[]{"machine_cards", "machine_holdem"}) {
            assertTrue(reach(name)[3] <= 6.5, name + " is " + reach(name)[3] + " tall");
        }
    }

    /** The signs hang over a way through: they have an underside, and the arcade's star is flat against the wall. */
    @Test
    void doorSignsAreMadeToBeSeenFromBelow() throws IOException {
        for (String name : new String[]{"door_arcade", "door_trophy"}) {
            assertTrue(MachineArt.json(name).contains("\"down\""), name);
        }
        assertTrue(reach("door_arcade")[2] > 15.5 && reach("door_arcade")[2] <= 16);
    }
}
