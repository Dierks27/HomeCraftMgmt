package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Palette;
import com.dierks.homecraft.games.gen.api.Plan;
import com.dierks.homecraft.games.gen.api.PlanShift;
import com.dierks.homecraft.games.gen.api.SignText;
import com.dierks.homecraft.games.trial.Course;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Dropper's proof (EVENTS-DROPPER-SPEC §B.1.6), rule by rule: a real plan passes, and one
 * hand-spoiled plan per rule fails with the reason an admin would need. Every spoiled plan starts
 * from a real one, so each test breaks exactly one thing.
 */
class DropperValidatorTest {

    /** One easy level, one medium level, and two levels, all real plans. */
    private static Plan easy() {
        return DropperFixtures.plan("E", 3);
    }

    private static Plan medium() {
        return DropperFixtures.plan("M", 3);
    }

    private static List<String> problems(Plan p, String mix) {
        return DropperValidator.problems(p, mix);
    }

    private static void assertFlags(List<String> problems, String words, String why) {
        assertTrue(problems.stream().anyMatch(s -> s.contains(words)), why + ": expected \"" + words + "\" in "
                + problems);
    }

    // ---- real plans pass -------------------------------------------------------------------------

    @Test
    void realPlansOfEveryTierPass() {
        for (String mix : List.of("E", "M", "H", "X", "EM", "EEMMH", "HHHHH", "EEMHX")) {
            Plan p = DropperFixtures.plan(mix, 3);
            assertEquals(List.of(), problems(p, mix), mix + ": the planner's own plan is proven");
            assertEquals(List.of(), DropperValidator.problems(p), mix + ": and so from the mix its pools name");
        }
    }

    @Test
    void theWrongMixIsFound() {
        List<String> two = problems(easy(), "EE");
        assertFlags(two, "the mix EE has 2", "a one-level plan for a two-level slot");
        List<String> hard = problems(medium(), "H");
        assertFlags(hard, "drops 40 to its water; a hard level drops 48", "a medium level isn't a hard one");
        assertFlags(hard, "a hard pool is 5", "nor is its pool");
        List<String> extreme = problems(easy(), "X");
        assertFlags(extreme, "drops 32 to its water; an extreme level drops 128", "an easy level isn't the Long Drop");
        assertFlags(extreme, "an extreme pool is 6", "nor is its pool");
        assertFlags(problems(easy(), "Q"), "a dropper mix is", "a mix that isn't one");
        assertFlags(DropperValidator.problems(null, "E"), "no plan", "no plan at all");
    }

    // ---- rule 1: the witness ------------------------------------------------------------------------

    @Test
    void aBlockInThePathOpeningStopsTheWitness() {
        Plan p = medium();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
        DropCheck.Flight f = DropCheck.witness(DropperFixtures.world(p), v, DropperFixtures.witness(p, 0), 0);
        double[] at = f.crossings().get(0);
        Plan blocked = DropperFixtures.with(p, (int) Math.floor(at[0]), v.layerRows().get(0), (int) Math.floor(at[1]),
                DropBlocks.shade(0, 0, 4));
        List<String> out = problems(blocked, "M");
        assertFlags(out, "level 1's witness (", "the block the witness falls through is in its way");
        assertFlags(out, "touches the block at", "and it says which block");
    }

    @Test
    void aBlockInsideTheWitnessTubeButClearOfItsBodyIsABreach() {
        Plan p = easy();
        double r = DropRules.Level.EASY.tube();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        DropProgram witness = DropperFixtures.witness(p, 0);
        DropWorld w = DropperFixtures.world(p);
        int[] best = null;
        double bestClearance = -1;
        for (int row : v.layerRows()) {
            for (int x = v.x1(); x <= v.x2(); x++) {
                for (int z = v.z1(); z <= v.z2(); z++) {
                    if (w.get(x, row, z) != DropWorld.AIR) {
                        continue;
                    }
                    w.set(x, row, z, DropWorld.SOLID);
                    double d = clearance(w, v, witness, r);
                    w.set(x, row, z, DropWorld.AIR);
                    if (d > 0 && d < r && d > bestClearance) {
                        bestClearance = d;
                        best = new int[]{x, row, z};
                    }
                }
            }
        }
        assertNotNull(best, "some open block of a layer is inside the witness's tube but clear of its body");
        Plan breached = DropperFixtures.with(p, best[0], best[1], best[2], DropBlocks.shade(0, 0, 4));
        assertFlags(problems(breached, "E"), "touches the block at " + best[0] + "," + best[1] + "," + best[2],
                "a block " + bestClearance + " from the witness's body, a breach of " + (r - bestClearance)
                        + " into its clearance r = " + r);
    }

    /** How close the witness's body comes to a block: the smallest clearance at which it touches, or -1. */
    private static double clearance(DropWorld w, DropCheck.View v, DropProgram p, double r) {
        if (DropCheck.witness(w, v, p, 0).result().outcome() != DropRun.Outcome.SPLASH) {
            return -1; // the body itself hits it
        }
        if (DropCheck.witness(w, v, p, r).result().outcome() == DropRun.Outcome.SPLASH) {
            return r; // outside the tube altogether
        }
        double lo = 0;
        double hi = r;
        for (int i = 0; i < 20; i++) {
            double mid = (lo + hi) / 2;
            if (DropCheck.witness(w, v, p, mid).result().outcome() == DropRun.Outcome.SPLASH) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    @Test
    void aMissingWitnessIsNoProof() {
        Plan p = DropperFixtures.withSummary(easy(), lines -> {
            lines.removeIf(l -> l.startsWith("level 1 witness"));
            return lines;
        });
        assertFlags(problems(p, "E"), "has no witness", "a plan must carry the proof of every level");
    }

    // ---- rule 5: openings and inputs ---------------------------------------------------------------

    @Test
    void tooManyInputChangesAreFound() {
        Plan p = easy();
        String text = DropperFixtures.witness(p, 0).encode();
        // the same path to the splash, then two more changes long after it: only the count differs
        String busy = text.substring(0, text.length() - 1) + "150 E1 -*";
        Plan spoiled = DropperFixtures.withSummary(p, lines -> {
            lines.replaceAll(l -> l.startsWith("level 1 witness: ") ? "level 1 witness: " + busy : l);
            return lines;
        });
        int changes = DropProgram.parse(busy).changes(DropperFixtures.view(p, 0, DropRules.Level.EASY).forward());
        assertTrue(changes > 1, "the spoiled program makes " + changes + " changes");
        List<String> out = problems(spoiled, "E");
        assertFlags(out, "changes its input " + changes + " times; at most 1", "Easy allows one change");
        assertFlags(out, "changes its input after layer 1", "and it must come before the first layer");
    }

    @Test
    void anOpeningUnderTheTiersMinimumIsFound() {
        // a block that closes part of layer 1's opening but none of the witness's tube: search a few real
        // plans (often the tube fills the whole 3 x 3 opening, and then there is no such block)
        List<String> found = null;
        for (int n = 3; n < 12 && found == null; n++) {
            Plan p = DropperFixtures.plan("M", n);
            DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
            DropCheck.Flight f = DropCheck.witness(DropperFixtures.world(p), v, DropperFixtures.witness(p, 0), 0);
            int row = v.layerRows().get(0);
            double[] at = f.crossings().get(0);
            for (int x = (int) at[0] - 2; x <= (int) at[0] + 2 && found == null; x++) {
                for (int z = (int) at[1] - 2; z <= (int) at[1] + 2 && found == null; z++) {
                    if (DropperFixtures.blockAt(p, x, row, z) != null) {
                        continue;
                    }
                    List<String> out = problems(DropperFixtures.with(p, x, row, z, DropBlocks.shade(0, 0, 4)), "M");
                    boolean narrowed = out.stream().anyMatch(s -> s.contains("by an opening of"));
                    boolean flew = out.stream().noneMatch(s -> s.startsWith("level 1's witness ("));
                    if (narrowed && flew) {
                        found = out;
                    }
                }
            }
        }
        assertNotNull(found, "some block narrows layer 1's opening under 3 while the witness still flies clear");
        assertFlags(found, "goes through layer 1 by an opening of 2", "the opening is measured round the witness");
        assertFlags(found, "at least 3", "against Medium's minimum");
    }

    // ---- rule 2: the pilots -------------------------------------------------------------------------

    @Test
    void aBlockOnlyTheSloppyLatePilotsHitIsFound() {
        Plan p = medium();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
        List<String> found = null;
        for (int row : v.layerRows()) {
            for (int x = v.x1(); x <= v.x2() && found == null; x++) {
                for (int z = v.z1(); z <= v.z2() && found == null; z++) {
                    if (DropperFixtures.blockAt(p, x, row, z) != null) {
                        continue;
                    }
                    List<String> out = problems(DropperFixtures.with(p, x, row, z, DropBlocks.shade(0, 0, 4)), "M");
                    boolean pilots = out.stream().anyMatch(s -> s.contains("a pilot ("));
                    boolean witnessFine = out.stream().noneMatch(s -> s.contains("witness"));
                    if (pilots && witnessFine) {
                        found = out;
                    }
                }
            }
            if (found != null) {
                break;
            }
        }
        assertNotNull(found, "some block leaves the witness its clearance but is in a real player's way");
        assertFlags(found, "level 1: a pilot (", "the plan fails on the pilot alone, named");
    }

    // ---- rule 3: enclosure ------------------------------------------------------------------------------

    @Test
    void aGapInTheWallsIsFound() {
        Plan p = easy();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        int gx = v.x1() - 1;
        int gy = v.ledgeTop() - 10;
        int gz = v.z1() + 5;
        Plan spoiled = DropperFixtures.without(p, op -> op.x() == gx && op.y() == gy && op.z() == gz);
        assertEquals(p.ops().size() - 1, spoiled.ops().size(), "one wall block taken out");
        assertFlags(problems(spoiled, "E"), "walls have 1 block missing", "a gap a body fits through");
    }

    @Test
    void aRoofIsFound() {
        Plan p = easy();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        List<int[]> roof = new ArrayList<>();
        for (int x = v.x1() - 1; x <= v.x2() + 1; x++) {
            for (int z = v.z1() - 1; z <= v.z2() + 1; z++) {
                roof.add(new int[]{x, v.ledgeTop() + DropperGeometry.WALL_ABOVE, z});
            }
        }
        assertFlags(problems(DropperFixtures.withAll(p, roof, DropBlocks.GLASS), "E"), "a shaft has no roof",
                "the Games world's noon sky lights the shaft: there is no roof");
    }

    @Test
    void aJumpableLedgeIsFound() {
        Plan p = easy();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        int lift = 3;
        int row = v.ledgeTop() - 1;
        Plan lowered = DropperFixtures.without(p, op -> op.y() == row && op.x() >= v.ledge()[0]
                && op.x() <= v.ledge()[2] && op.z() >= v.ledge()[1] && op.z() <= v.ledge()[3]);
        List<int[]> raised = new ArrayList<>();
        for (int x = v.ledge()[0]; x <= v.ledge()[2]; x++) {
            for (int z = v.ledge()[1]; z <= v.ledge()[3]; z++) {
                raised.add(new int[]{x, row + lift, z});
            }
        }
        Plan high = DropperFixtures.withAll(lowered, raised, DropBlocks.LEDGE);
        Course c = DropperFixtures.course(p);
        Course.Spot s = c.start();
        high = DropperFixtures.withCourse(high, c.withStart(new Course.Spot(s.x(), s.y() + lift, s.z(), s.yaw(),
                s.pitch())));
        List<SignText> signs = new ArrayList<>();
        for (SignText t : p.signs()) {
            signs.add(new SignText(t.x(), t.y() + lift, t.z(), t.blockData(), t.lines()));
        }
        high = DropperFixtures.withSigns(high, signs);
        List<String> out = problems(high, "E");
        assertFlags(out, "4 above its ledge", "the walls end 1 above the ledge: a 1.25 jump clears them");
        assertFlags(out, "a player could get out of its shaft", "and the flood fill from the ledge leaks out");
    }

    @Test
    void aHoleInTheFloorIsFound() {
        Plan p = medium();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
        double[] box = DropMarks.poolBox(v.pool());
        int floor = v.surfaceY() - DropperGeometry.POOL_DEPTH - 1;
        int hx = (int) box[0] > v.x1() ? v.x1() : v.x2();
        Plan spoiled = DropperFixtures.without(p, op -> op.x() == hx && op.y() == floor && op.z() == v.z1());
        assertFlags(problems(spoiled, "M"), "floor has 1 hole", "the floor under the rim must be whole");
    }

    // ---- rule 4: sealed pools -----------------------------------------------------------------------

    /** A rim block right beside the level's pool, at the water's top row: {x, y, z}. */
    private static int[] besideThePool(Plan p, DropCheck.View v) {
        double[] box = DropMarks.poolBox(v.pool());
        int y = v.surfaceY() - 1;
        int zMid = (int) ((box[2] + box[5]) / 2);
        int xMid = (int) ((box[0] + box[3]) / 2);
        int[][] tries = {{(int) box[0] - 1, y, zMid}, {(int) box[3], y, zMid}, {xMid, y, (int) box[2] - 1},
                {xMid, y, (int) box[5]}};
        for (int[] t : tries) {
            if (DropBlocks.RIM_LAST.equals(DropperFixtures.blockAt(p, t[0], t[1], t[2]))
                    || DropBlocks.RIM.equals(DropperFixtures.blockAt(p, t[0], t[1], t[2]))) {
                return t;
            }
        }
        throw new AssertionError("a 7 x 7 pool in an 11 x 11 shaft has a rim on some side");
    }

    @Test
    void waterBesideAirIsFound() {
        Plan p = medium();
        int[] rim = besideThePool(p, DropperFixtures.view(p, 0, DropRules.Level.MEDIUM));
        Plan spoiled = DropperFixtures.without(p, op -> op.x() == rim[0] && op.y() == rim[1] && op.z() == rim[2]);
        assertFlags(problems(spoiled, "M"), "air beside or under it: pools must be sealed",
                "water with air beside it would flow");
    }

    @Test
    void waterOutsideAPoolBoxIsFound() {
        Plan p = medium();
        int[] rim = besideThePool(p, DropperFixtures.view(p, 0, DropRules.Level.MEDIUM));
        Plan spoiled = DropperFixtures.with(p, rim[0], rim[1], rim[2], DropBlocks.WATER);
        List<String> out = problems(spoiled, "M");
        assertFlags(out, "1 water block is outside every pool box",
                "sealed, but not where the course says the pool is");
        assertFalse(out.stream().anyMatch(s -> s.contains("must be sealed")), "it is still sealed: " + out);
    }

    @Test
    void aPoolBoxThatIsntAllWaterIsFound() {
        Plan p = medium();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
        double[] box = DropMarks.poolBox(v.pool());
        Plan spoiled = DropperFixtures.with(p, (int) box[0], v.surfaceY() - 1, (int) box[2], DropBlocks.RIM);
        assertFlags(problems(spoiled, "M"), "pool box has 1 block that isn't water",
                "a player standing there would count as a splash");
    }

    @Test
    void aPoolAtTheHalfsEdgeIsFound() {
        Plan p = easy();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        Box h = p.half();
        Plan spoiled = DropperFixtures.withHalf(p, new Box(v.x1(), h.minY(), h.minZ(), h.maxX(), h.maxY(), h.maxZ()));
        assertFlags(problems(spoiled, "E"), "level 1's pool isn't a block inside the half",
                "a pool must be at least a block inside, walls and all");
    }

    // ---- rule 6: the marks ------------------------------------------------------------------------------

    @Test
    void marksOutOfOrderAreFound() {
        Plan p = DropperFixtures.plan("EM", 3);
        Course c = DropperFixtures.course(p);
        Course swapped = c.withCheckpoints(List.of(c.checkpoints().get(1), c.checkpoints().get(0)));
        assertFlags(problems(DropperFixtures.withCourse(p, swapped), "EM"), "out of order",
                "a ledge where the first pool should be");
    }

    @Test
    void aFallLineAboveAPoolIsFound() {
        Plan p = easy();
        Course c = DropperFixtures.course(p);
        double floor = DropMarks.floorRow(DropMarks.poolOf(c, 0));
        assertFlags(problems(DropperFixtures.withCourse(p, c.withFallY(floor + 1)), "E"), "fall height",
                "a fall line over the pool floor would void a splash");
    }

    @Test
    void aMarkOffItsBlocksIsFound() {
        Plan p = easy();
        Course c = DropperFixtures.course(p);
        Course.Spot s = c.start();
        Course moved = c.withStart(new Course.Spot(s.x() + 6, s.y(), s.z() + 6, s.yaw(), s.pitch()));
        assertFlags(problems(DropperFixtures.withCourse(p, moved), "E"), "ledge mark isn't over its ledge",
                "the start must be on the lime ledge");
    }

    @Test
    void aLedgeThatSaysTheWrongWayIsFound() {
        Plan p = DropperFixtures.plan("EM", 3);
        Course c = DropperFixtures.course(p);
        Course.Mark ledge = c.checkpoints().get(1);
        DropProgram.Dir way = DropMarks.forward(ledge);
        assertNotNull(way, "the planner's marks say which way the shaft is");
        DropProgram.Dir wrong = way == DropProgram.Dir.N ? DropProgram.Dir.E : DropProgram.Dir.N;
        Course turned = c.withCheckpoints(List.of(c.checkpoints().get(0),
                DropMarks.ledge(ledge.x(), ledge.y(), ledge.z(), wrong)));
        assertFlags(problems(DropperFixtures.withCourse(p, turned), "EM"), "says its shaft is",
                "whoever is put there would walk off the wrong side");
    }

    // ---- rule 7: inside the half, and not too big ------------------------------------------------

    @Test
    void anOpOutsideTheHalfIsFound() {
        Plan p = easy();
        Box h = p.half();
        assertFlags(problems(DropperFixtures.with(p, h.maxX() + 1, h.minY() + 5, h.minZ(), DropBlocks.shade(0, 0, 4)), "E"),
                "1 block is outside the half", "nothing may be built outside the half");
    }

    @Test
    void aBlockSetTwiceIsFound() {
        Plan p = easy();
        List<BlockOp> ops = new ArrayList<>(p.ops());
        ops.add(ops.get(0));
        Plan twice = DropperFixtures.rebuild(p, p.half(), p.palette(), ops, p.signs(), DropperFixtures.course(p),
                p.summary());
        assertFlags(problems(twice, "E"), "1 block is set twice", "two writes to one block");
    }

    /** Glass in {@code rows} whole slices of z of a plan's half: {x, y, z} each, for a plan too big. */
    private static List<int[]> slices(Box h, int... rows) {
        List<int[]> filler = new ArrayList<>();
        for (int z : rows) {
            for (int x = h.minX(); x <= h.maxX(); x++) {
                for (int y = h.minY(); y <= h.maxY(); y++) {
                    filler.add(new int[]{x, y, z});
                }
            }
        }
        return filler;
    }

    @Test
    void aPlanIsHeldToTheCapItWasMadeUnder() {
        assertEquals(40_000, DropperValidator.maxOps(1), "an old one's cap is what it was");
        assertEquals(250_000, DropperValidator.maxOps(2), "a wide one's holds 25 shafts");
        // an old Dropper in its 144-tall half, plus its three unused rows of z filled solid: over 40,000
        Plan old = DropperFixtures.old().stream().filter(o -> o.mix().equals("EEMHX")).findFirst().orElseThrow().plan();
        Box h = old.half();
        Plan big = DropperFixtures.withAll(old, slices(h, h.minZ(), h.maxZ() - 1, h.maxZ()), "minecraft:glass");
        assertTrue(big.ops().size() > 40_000, "the spoiled plan has " + big.ops().size());
        assertFlags(problems(big, "EEMHX"), "a dropper places at most 40000", "the old block budget");
        Plan tower = DropperFixtures.widePlan(DropperFixtures.TOWER, 0);
        Box w = tower.half();
        assertTrue(tower.ops().size() < 200_000, "the Endless Dropper's 25 shafts: " + tower.ops().size());
        Plan over = DropperFixtures.withAll(tower, slices(w, w.maxZ(), w.maxZ() - 1, w.maxZ() - 2, w.maxZ() - 3),
                "minecraft:glass");
        assertTrue(over.ops().size() > 250_000, "spoiled: " + over.ops().size());
        assertFlags(problems(over, DropperFixtures.TOWER), "a dropper places at most 250000", "and the new one");
    }

    // ---- rule 8: the palette ------------------------------------------------------------------------

    @Test
    void flowingWaterAndBlocksOffThePaletteAreRefused() {
        Plan p = medium();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.MEDIUM);
        double[] box = DropMarks.poolBox(v.pool());
        Plan flowing = DropperFixtures.with(p, (int) box[0] + 1, v.surfaceY() - 1, (int) box[2] + 1,
                "minecraft:water[level=1]");
        assertFlags(problems(flowing, "M"), "minecraft:water[level=1], which a dropper may not place",
                "only a still source");
        Plan lava = DropperFixtures.with(p, v.x1(), v.layerRows().get(0), v.z1(), "minecraft:lava");
        assertFlags(problems(lava, "M"), "minecraft:lava, which a dropper may not place", "no other fluid");
        Plan sand = DropperFixtures.with(p, v.x1(), v.layerRows().get(0), v.z1(), "minecraft:sand");
        assertFlags(problems(sand, "M"), "minecraft:sand", "nothing that falls");
        assertFalse(Palette.allowed(DropBlocks.WATER), "and water is still off the shared palette");
    }

    // ---- rule 9: signs ------------------------------------------------------------------------------

    @Test
    void aSignWithTheWrongWordsIsFound() {
        Plan p = easy();
        SignText s = p.signs().get(0);
        Plan wrong = DropperFixtures.withSigns(p, List.of(new SignText(s.x(), s.y(), s.z(), s.blockData(),
                List.of("LEVEL 2 of 2", "Step off and", "fall into the", "WATER!"))));
        assertFlags(problems(wrong, "E"), "no sign reading LEVEL 1 of 1", "the sign names this level");
    }

    @Test
    void aSignFacingAwayStandingOrMissingIsFound() {
        Plan p = easy();
        SignText s = p.signs().get(0);
        String away = s.blockData().contains("north") ? Palette.wallSign("south") : Palette.wallSign("north");
        Plan backwards = DropperFixtures.withSigns(p, List.of(new SignText(s.x(), s.y(), s.z(), away, s.lines())));
        assertFlags(problems(backwards, "E"), "no sign reading LEVEL 1 of 1", "a sign facing the wall can't be read");
        Plan standing = DropperFixtures.withSigns(p, List.of(new SignText(s.x(), s.y(), s.z(), Palette.sign(0),
                s.lines())));
        assertFlags(problems(standing, "E"), "isn't on a wall", "a standing sign in the shaft is in the way");
        assertFlags(problems(DropperFixtures.withSigns(p, List.of()), "E"), "one sign a level: 0 for 1",
                "every level has its sign");
        Box h = p.half();
        Plan outside = DropperFixtures.withSigns(p, List.of(s, new SignText(h.maxX() + 3, s.y(), s.z(),
                s.blockData(), s.lines())));
        assertFlags(problems(outside, "E"), "is outside the half", "a sign outside the half");
    }

    // ---- the level's shape --------------------------------------------------------------------------

    @Test
    void anObstacleTooCloseToTheWaterIsFound() {
        Plan p = easy();
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        Plan low = DropperFixtures.with(p, v.x1(), v.surfaceY() + 2, v.z1(), DropBlocks.shade(0, 0, 4));
        assertFlags(problems(low, "E"), "an obstacle 2 over its water; at least 6 clear",
                "the last metres over the splash are clear air");
    }

    // ---- the line kinds and the wide shafts ------------------------------------------------------------

    /** A one-level plan of each line kind, and of X in a wide shaft. */
    private static final String WIDE_KINDS = "PSGTZLNX";

    private static Plan wide(char letter) {
        return DropperFixtures.widePlan(String.valueOf(letter), 2);
    }

    private static DropCheck.View wideView(char letter) {
        return DropperFixtures.view(wide(letter), 0, DropRules.Level.of(letter));
    }

    @Test
    void everyKindPassesInAWideShaft() {
        for (char c : WIDE_KINDS.toCharArray()) {
            Plan p = wide(c);
            assertEquals(List.of(), problems(p, "" + c), c + ": the planner's own plan is proven");
            assertEquals(List.of(), DropperValidator.problems(p), c + ": and so from the kind its pool and drop name");
        }
    }

    @Test
    void aHoleOneBlockTooSmallIsFound() {
        for (char c : "PSGTZLN".toCharArray()) {
            Plan p = wide(c);
            DropRules.Level tier = DropRules.Level.of(c);
            DropCheck.View v = wideView(c);
            int found = 0;
            for (int j = 0; j < tier.layers(); j++) {
                // the plate's row of holes the witness goes through, one block narrower on its low x side
                double[] at = DropCheck.witness(DropperFixtures.world(p), v, DropperFixtures.witness(p, 0), 0)
                        .crossings().get(j);
                int row = v.layerRows().get(j);
                int x1 = (int) Math.floor(at[0]);
                while (DropperFixtures.world(p).get(x1 - 1, row, (int) Math.floor(at[1])) == DropWorld.AIR
                        && x1 > v.x1() && at[0] - x1 < tier.opening()) {
                    x1--;
                }
                List<int[]> strip = new ArrayList<>();
                for (int z = (int) Math.floor(at[1]) - 2; z <= (int) Math.floor(at[1]) + 2; z++) {
                    if (z >= v.z1() && z <= v.z2()) {
                        strip.add(new int[]{x1, row, z});
                    }
                }
                List<String> out = problems(DropperFixtures.withAll(p, strip, DropBlocks.shade(0, j, 4)), "" + c);
                assertFalse(out.isEmpty(), c + " plate " + (j + 1) + ": a hole a block too small is refused");
                found += out.stream().anyMatch(o -> o.contains("opening of") || o.contains("touches")) ? 1 : 0;
            }
            assertEquals(tier.layers(), found, c + ": for the hole itself, at every plate");
        }
    }

    @Test
    void aMovedPlateIsFound() {
        for (char c : "PSGTZLN".toCharArray()) {
            Plan p = wide(c);
            DropCheck.View v = wideView(c);
            int row = v.layerRows().get(1);
            Plan lower = moved(p, v, row, 0, -1);
            assertFlags(problems(lower, "" + c), "plates don't hang on its beat", c + ": a plate a block too low");
            Plan aside = moved(p, v, row, 2, 0);
            assertFalse(problems(aside, "" + c).isEmpty(), c + ": a plate two blocks aside isn't over its line");
        }
    }

    /** The plan with the plate at {@code row} moved {@code dx} along x and {@code dy} up. */
    private static Plan moved(Plan p, DropCheck.View v, int row, int dx, int dy) {
        List<BlockOp> ops = new ArrayList<>();
        for (BlockOp op : p.ops()) {
            boolean inside = op.x() >= v.x1() && op.x() <= v.x2() && op.z() >= v.z1() && op.z() <= v.z2();
            if (!inside || op.y() != row) {
                if (!inside || op.y() != row + dy || dy == 0) {
                    ops.add(op);
                }
                continue;
            }
            int span = v.x2() - v.x1() + 1;
            ops.add(new BlockOp(v.x1() + Math.floorMod(op.x() - v.x1() + dx, span), row + dy, op.z(), op.state()));
        }
        return DropperFixtures.rebuild(p, p.half(), p.palette(), ops, p.signs(), DropperFixtures.course(p), p.summary());
    }

    @Test
    void aMissingWallAndAWallInsideAreFound() {
        for (char c : "PT".toCharArray()) {
            Plan p = wide(c);
            DropCheck.View v = wideView(c);
            int y = v.ledgeTop() - 20;
            Plan gap = DropperFixtures.without(p, op -> op.x() == v.x2() + 1 && op.y() == y && op.z() == v.z1() + 4);
            assertFlags(problems(gap, "" + c), "walls have 1 block missing", c + ": a gap in a wide shaft's wall");
            Plan glass = DropperFixtures.with(p, v.x1(), v.surfaceY() + 2, v.z1(), DropBlocks.GLASS);
            assertFlags(problems(glass, "" + c), "1 block of wall inside its shaft",
                    c + ": glass nobody sees in the way of the fall");
        }
    }

    @Test
    void aLampSwappedForASolidIsFound() {
        for (char c : WIDE_KINDS.toCharArray()) {
            Plan p = wide(c);
            BlockOp lamp = p.ops().stream().filter(op -> DropBlocks.LAMP.equals(p.blockOf(op))).findFirst().orElseThrow();
            assertFlags(problems(DropperFixtures.with(p, lamp.x(), lamp.y(), lamp.z(), DropBlocks.LIGHT), "" + c),
                    " layers; ", c + ": a sea lantern where a lamp was is one more thing to bonk on");
        }
    }

    @Test
    void aLineKindWithTheWrongDropOrThePoolOfAnotherIsFound() {
        assertFlags(problems(wide('Z'), "N"), "a needle pool is 5", "a Zigzag is as deep as a Needle, its pool isn't");
        assertFlags(problems(wide('Z'), "T"), "shaft isn't 9 x 9", "nor is its shaft a Tube's");
        assertFlags(problems(wide('S'), "P"), "drops 94 to its water; a picture level drops 54", "nor a Swirl a Picture");
        assertFlags(problems(DropperFixtures.plan("M", 3), "T"), "shaft isn't 9 x 9 inside its walls",
                "a line kind never passes in a narrow shaft");
        assertEquals(List.of(), problems(DropperFixtures.widePlan("M", 3), "M"), "while M stands in either");
    }

    // ---- courses made before version 2 -------------------------------------------------------------------

    @Test
    void theDroppersOfTheReleaseBeforeStayProvenWhereTheyStandAndWhereTheyAreMoved() {
        List<DropperFixtures.Old> all = DropperFixtures.old();
        assertEquals(8, all.size(), "two of each mix a half");
        for (DropperFixtures.Old o : all) {
            Plan p = o.plan();
            String which = o.mix() + " " + o.half() + " " + o.hash();
            assertEquals(1, p.algo(), which + ": made by planner version 1");
            assertEquals(o.hash(), Plan.hash(p.palette(), p.ops(), p.signs(), p.course()), which + ": read back whole");
            assertEquals(o.mix(), DropMarks.mix(DropperFixtures.course(p)), which + ": its marks still name its mix");
            assertEquals(List.of(), DropperValidator.problems(p), which + ": proven where it stood");
            assertEquals(List.of(), problems(p, o.mix()), which + ": as the mix it was made for");
            Plan q = PlanShift.to(p, Box.sized(8768, 128, 6944, p.half().sizeX(), p.half().sizeY(), p.half().sizeZ()));
            assertEquals(o.mix(), DropMarks.mix(DropperFixtures.course(q)), which + ": moved, its mix");
            assertEquals(List.of(), DropperValidator.problems(q), which + ": and proven at the Classic Dropper's new spot");
        }
    }
}
