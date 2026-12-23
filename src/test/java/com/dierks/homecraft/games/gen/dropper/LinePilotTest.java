package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.Plan;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The pilots of the line kinds: they follow the path the witness flew, looking a few ticks ahead, from
 * anywhere along the ledge, late and a little off; and the proof really flies all of them.
 */
class LinePilotTest {

    private static final char[] LINES = "PSGTZLN".toCharArray();

    /** One level of a kind, its blocks, and the path its witness flies. */
    private record Level(DropWorld world, DropCheck.View view, List<double[]> path) {

        static Level of(char letter) {
            Plan p = DropperFixtures.widePlan(String.valueOf(letter), 1);
            DropRules.Level tier = DropRules.Level.of(letter);
            DropWorld w = DropperFixtures.world(p);
            DropCheck.View v = DropperFixtures.view(p, 0, tier);
            return new Level(w, v, DropCheck.witness(w, v, DropperFixtures.witness(p, 0), tier.tube()).result().path());
        }

        DropRun.Result fly(double exit, double timing, boolean jump, int late, double aim, double clearance) {
            return DropRun.fly(world, DropPilot.start(view.edgeX(), view.edgeZ(), view.fx(), view.fz(), -view.fz(),
                    view.fx(), exit, timing, view.ledgeTop(), jump), new LinePilot(path, late, aim, view.fx(), view.fz()),
                    clearance, DropSim.MAX_TICKS, Double.NaN, true);
        }
    }

    @Test
    void itsFirstTickIsTheWalkOffAndThenItGoesForThePointTheLineIsAtFiveTicksOn() {
        Level l = Level.of('S');
        LinePilot p = new LinePilot(l.path(), 0, 0, l.view().fx(), l.view().fz());
        assertArrayEquals(new double[]{l.view().fx(), l.view().fz()}, p.input(0, l.view().witnessStart()), 0,
                "still walking off the ledge");
        DropSim.Body body = l.view().witnessStart();
        for (int t = 0; t < 20; t++) {
            body = body.tick(0, 0);
        }
        double[] goal = LinePilot.at(l.path(), body, 0);
        DropSim.Body later = body;
        for (int t = 0; t < LinePilot.AHEAD; t++) {
            later = later.tick(0, 0);
        }
        assertEquals(later.y(), goal[1], 1.0, "as high as its feet will be then");
        double[] behind = LinePilot.at(l.path(), body, 1);
        assertEquals(goal[3] - 1, behind[3], 1e-9, "a tick late, it goes for where the line was a tick before");
        double[] key = p.input(20, body);
        double ex = goal[0] - body.x() - body.vx() * LinePilot.REACH;
        double ez = goal[2] - body.z() - body.vz() * LinePilot.REACH;
        double len = Math.sqrt(ex * ex + ez * ez);
        assertTrue(len > LinePilot.BAND, "whoever just fell straight is off the line by then: " + len);
        assertArrayEquals(new double[]{ex / len, ez / len}, key, 1e-12, "full walking input toward it");
    }

    /**
     * Someone who steps off at the ledge's end, 1.2 blocks from where the witness did, steers for the line and
     * goes through every hole. On the long kinds there is time to be right on it by the last plate; on the
     * short, wide-moving ones (Picture, Swirl, Giant Steps) the holes leave the room instead.
     */
    @Test
    void whoeverStartsAtTheLedgesEndGoesThroughEveryHoleAndFindsTheLineOnALongFall() {
        for (char c : LINES) {
            Level l = Level.of(c);
            List<Integer> rows = l.view().layerRows();
            List<double[]> line = DropCheck.crossings(l.path(), rows);
            for (double exit : new double[]{-1.2, 1.2}) {
                DropRun.Result r = l.fly(exit, 0.5, false, 0, 0, 0);
                assertTrue(r.splashed(), c + " from " + exit + ": into the water");
                List<double[]> at = DropCheck.crossings(r.path(), rows);
                assertEquals(rows.size(), at.size(), c + " from " + exit + ": through every plate");
                double[] mine = at.get(at.size() - 1);
                double[] its = line.get(line.size() - 1);
                double off = Math.hypot(mine[0] - its[0], mine[1] - its[1]);
                if ("TZLN".indexOf(c) >= 0) {
                    assertTrue(off < 0.3, c + " from " + exit + ": " + off + " off the line at the last plate");
                }
            }
        }
    }

    @Test
    void theProofFliesAHundredAndEightyDifferentPilots() {
        Level l = Level.of('G');
        assertEquals(List.of(), DropCheck.line(l.world(), l.view(), l.path(), false, null), "a real level lets all by");
        // the last plate closed: nobody gets through, so every flight is named
        int row = l.view().layerRows().get(l.view().layerRows().size() - 1);
        for (int x = l.view().x1(); x <= l.view().x2(); x++) {
            for (int z = l.view().z1(); z <= l.view().z2(); z++) {
                l.world().set(x, row, z, DropWorld.SOLID);
            }
        }
        long[] work = {0};
        List<DropCheck.Miss> all = DropCheck.line(l.world(), l.view(), l.path(), false, work);
        Set<String> labels = new HashSet<>();
        all.forEach(m -> labels.add(m.label()));
        assertEquals(5 * 3 * 2 * 2 * 3, all.size(), "exits, moments of the step, on time or late, walk or jump, aims");
        assertEquals(all.size(), labels.size(), "each its own");
        assertTrue(work[0] > 180L * 40, "and every tick flown is counted: " + work[0]);
        assertEquals(1, DropCheck.line(l.world(), l.view(), l.path(), true, null).size(), "the planner stops at the first");
    }
}
