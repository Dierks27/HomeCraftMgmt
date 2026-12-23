package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.TokenBalance;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.GenFailed;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.LegacyBoxes;
import com.dierks.homecraft.games.gen.api.Palette;
import com.dierks.homecraft.games.gen.api.Plan;
import com.dierks.homecraft.games.gen.api.PlanCodec;
import com.dierks.homecraft.games.gen.api.PlanInput;
import com.dierks.homecraft.games.gen.api.PlanShift;
import com.dierks.homecraft.games.gen.api.PlannedTrial;
import com.dierks.homecraft.games.gen.api.Planner;
import com.dierks.homecraft.games.gen.api.SignText;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.trial.Course;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Dropper's planner (EVENTS-DROPPER-SPEC §B.1.5): 2,000 seeds of each shipped mix all plan and
 * pass the independent validator; three seeds a mix are pinned; the plan stays inside its half and
 * its block budget; the layouts really differ; the SAFE_STRAIGHT fallback passes every tier, so a
 * course is never missing a level; and every host makes the same plan, because its work is counted,
 * never timed.
 */
class DropperPlannerTest {

    private static final DropperPlanner PLANNER = new DropperPlanner();
    private static final int SEEDS = 2_000;

    // ---- 2,000 seeds a mix ------------------------------------------------------------------------

    @Test
    void twoThousandEasyDroppersAllPlanAndPassTheValidator() {
        manySeeds("EEE", SEEDS);
    }

    @Test
    void twoThousandDroppersOfTheOldShippedMixAllPlanAndPassTheValidator() {
        manySeeds("EEMMH", SEEDS);
    }

    @Test
    void twoThousandAllHardDroppersAllPlanAndPassTheValidator() {
        manySeeds("HHHHH", SEEDS);
    }

    @Test
    void twoThousandDroppersOfTheShippedMixWithTheLongDropAllPlanAndPassTheValidator() {
        manySeeds("EEMHX", SEEDS);
    }

    @Test
    void threeHundredAllLongDropDroppersAllPlanAndPassTheValidator() {
        manySeeds("XXXXX", 300);
    }

    /**
     * Plan {@code seeds} seeds of {@code mix} (half A and B by turns, in parallel: plans are pure and
     * independent) and check every one: it plans (so its own validator passed), it places at most
     * 40,000 blocks, all inside its half, within its work budget (a typical plan well under it: 60k
     * for E, M and H, 250k with a Long Drop); no level ever falls back to the straight drop; and the
     * layouts differ.
     */
    private static void manySeeds(String mix, int seeds) {
        Map<Integer, String> failed = new ConcurrentHashMap<>();
        Set<String> hashes = ConcurrentHashMap.newKeySet();
        Map<LayerKit.Template, AtomicInteger> templates = new ConcurrentHashMap<>();
        AtomicInteger maxOps = new AtomicInteger();
        AtomicInteger outside = new AtomicInteger();
        AtomicLong maxWork = new AtomicLong();
        AtomicLong totalWork = new AtomicLong();
        AtomicInteger twins = new AtomicInteger();
        AtomicInteger decoys = new AtomicInteger();
        AtomicInteger straight = new AtomicInteger();
        IntStream.range(0, seeds).parallel().forEach(n -> {
            char h = n % 2 == 0 ? 'A' : 'B';
            PlanInput in = DropperFixtures.input(mix, n, h);
            DropperPlanner.Build b;
            try {
                b = PLANNER.build(in, false);
            } catch (GenFailed e) {
                failed.put(n, e.getMessage());
                return;
            }
            Plan p = b.plan();
            hashes.add(p.hash());
            maxOps.accumulateAndGet(p.ops().size(), Math::max);
            for (BlockOp op : p.ops()) {
                if (!in.half().contains(op.x(), op.y(), op.z())) {
                    outside.incrementAndGet();
                }
            }
            maxWork.accumulateAndGet(p.work(), Math::max);
            totalWork.addAndGet(p.work());
            straight.addAndGet(b.safeLevels());
            for (DropperPlanner.LevelPlan lp : b.levels()) {
                twins.addAndGet(lp.twin() != null ? 1 : 0);
                for (int j = 0; j < lp.shapes().length; j++) {
                    templates.computeIfAbsent(lp.shapes()[j].template(), t -> new AtomicInteger()).incrementAndGet();
                    decoys.addAndGet(lp.decoys()[j] == null ? 0 : lp.decoys()[j].length);
                }
            }
        });
        long typical = mix.contains("X") ? 250_000 : 60_000;
        assertTrue(failed.isEmpty(), mix + ": every seed plans and passes the validator; these didn't: "
                + new TreeMap<>(failed).entrySet().stream().limit(5).toList());
        assertTrue(hashes.size() >= seeds * 95 / 100, mix + ": at least 95% of the layouts are different: "
                + hashes.size() + " of " + seeds);
        assertTrue(maxOps.get() <= 40_000, mix + ": within the block cap: " + maxOps.get());
        assertEquals(0, outside.get(), mix + ": every block inside its half");
        assertTrue(maxWork.get() <= DropperPlanner.WORK_BUDGET, mix + ": within the work budget: " + maxWork.get());
        assertTrue(totalWork.get() / seeds < typical, mix + ": a typical plan flies under " + typical / 1000
                + "k ticks: " + totalWork.get() / seeds);
        assertEquals(0, straight.get(), mix + ": a real seed never needs the straight fallback");
        for (LayerKit.Template t : DropRules.levels(mix).get(DropRules.levels(mix).size() - 1).templates()) {
            assertTrue(templates.containsKey(t), mix + ": the " + t + " template is drawn: " + templates.keySet());
        }
        if (mix.contains("M") || mix.contains("H")) {
            assertTrue(twins.get() > 0, mix + ": some levels offer a real choice of two openings");
        }
        if (mix.contains("H") || mix.contains("X")) {
            assertTrue(decoys.get() > 0, mix + ": some Hard or Long Drop layers have a decoy");
        }
    }

    // ---- wide halves, every kind ------------------------------------------------------------------------

    /**
     * Every shipped wide mix, one of each narrow letter, and ten each of the two hardest kinds to draw, at all
     * four spots and in both halves (the falls are worked out in absolute numbers, so where a course
     * stands matters): all plan and pass the validator within the budget, hardly a level falls back to the
     * straight drop, and a recalled or kept copy of any would be proven where it is moved.
     */
    @Test
    void wideDroppersOfEveryMixPlanAtEverySpotInBothHalves() {
        record Case(String mix, int z, char half, int seed) {
        }
        List<Case> cases = new ArrayList<>();
        for (String mix : List.of(DropperFixtures.DROP, DropperFixtures.DEEP, DropperFixtures.TOWER, "EEMHX",
                "NNNNNNNNNN", "LLLLLLLLLL")) {
            for (int z : DropperFixtures.WIDE_Z) {
                for (char h : new char[]{'A', 'B'}) {
                    for (int n = 0; n < 8; n++) {
                        cases.add(new Case(mix, z, h, n + (h == 'A' ? 0 : 100)));
                    }
                }
            }
        }
        List<String> failed = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger levels = new AtomicInteger();
        AtomicInteger straight = new AtomicInteger();
        AtomicInteger maxOps = new AtomicInteger();
        AtomicLong maxWork = new AtomicLong();
        cases.parallelStream().forEach(c -> {
            try {
                PlanInput in = DropperFixtures.wideInput(c.mix(), c.seed(), c.z(), c.half());
                DropperPlanner.Build b = PLANNER.build(in, false);
                levels.addAndGet(b.levels().size());
                straight.addAndGet(b.safeLevels());
                maxOps.accumulateAndGet(b.plan().ops().size(), Math::max);
                maxWork.accumulateAndGet(b.work(), Math::max);
                for (BlockOp op : b.plan().ops()) {
                    if (!in.half().contains(op.x(), op.y(), op.z())) {
                        failed.add(c + ": a block outside its half");
                        break;
                    }
                }
            } catch (GenFailed e) {
                failed.add(c + ": " + e.getMessage());
            }
        });
        assertEquals(List.of(), failed, "every one plans and passes the validator");
        assertTrue(straight.get() * 200 < levels.get(), "fewer than 1 straight level in 200: " + straight.get() + " of "
                + levels.get());
        assertTrue(maxOps.get() < 200_000, "the biggest places " + maxOps.get() + " blocks, well under the cap");
        assertTrue(maxWork.get() < 1_000_000, "and none comes near the work budget: " + maxWork.get());
    }

    /** A line kind's holes move from plate to plate as much as its row asks, and its Swirl turns one way all down. */
    @Test
    void aLineKindsHolesFollowItsLine() {
        for (int n = 0; n < 3; n++) {
            DropperPlanner.Build b = build(DropperFixtures.TOWER, n);
            Plan p = b.plan();
            for (DropperPlanner.LevelPlan lp : b.levels()) {
                DropRules.Level tier = lp.tier();
                if (!tier.line()) {
                    continue;
                }
                String where = "seed " + n + " level " + (lp.index() + 1) + " (" + tier + ")";
                assertFalse(lp.safe(), where + ": drawn, not the straight fallback");
                DropCheck.View v = DropperFixtures.view(p, lp.index(), tier);
                List<double[]> at = DropCheck.witness(DropperFixtures.world(p), v, lp.witness(), tier.tube()).crossings();
                double sum = 0;
                for (int j = 1; j < at.size(); j++) {
                    double move = Math.hypot(at.get(j)[0] - at.get(j - 1)[0], at.get(j)[1] - at.get(j - 1)[1]);
                    assertTrue(move >= tier.minOffset() - 1e-6, where + ": plate " + (j + 1) + " moves " + move);
                    assertEquals(tier.gapMin(), Math.round(at.get(j)[2] - at.get(j - 1)[2]), 1, where + ": on its beat");
                    sum += move;
                }
                assertTrue(sum / (at.size() - 1) >= tier.meanMove() - 1e-6, where + ": " + sum / (at.size() - 1)
                        + " a plate on average");
                assertTrue(lp.witness().changes(lp.forward()) <= DropRules.LINE_CHANGES, where + ": " + lp.witness());
                for (DropperPlanner.Rect hole : lp.open()) {
                    assertTrue(hole.sizeX() >= tier.opening() && hole.sizeX() <= tier.opening() + 1
                            && hole.sizeZ() >= tier.opening() && hole.sizeZ() <= tier.opening() + 1,
                            where + ": its holes are never widened: " + hole.size());
                }
                if (tier == DropRules.Level.SWIRL) {
                    List<DropProgram.Dir> compass = DropProgram.Dir.compass();
                    List<DropProgram.Segment> keys = lp.witness().segments();
                    int way = Math.floorMod(compass.indexOf(keys.get(1).dir()) - compass.indexOf(keys.get(0).dir()), 8);
                    assertTrue(way == 1 || way == 7, where + ": an eighth of a circle a turn: " + lp.witness());
                    for (int k = 1; k < keys.size(); k++) {
                        assertEquals(way, Math.floorMod(compass.indexOf(keys.get(k).dir())
                                - compass.indexOf(keys.get(k - 1).dir()), 8), where + ": always the same way round");
                        if (k > 1 && k < keys.size() - 1) {
                            assertEquals(keys.get(1).ticks(), keys.get(k).ticks(), where + ": at one pace");
                        }
                    }
                }
            }
        }
    }

    private static DropperPlanner.Build build(String mix, int n) {
        try {
            return PLANNER.build(DropperFixtures.wideInput(mix, n, DropperFixtures.WIDE_Z.get(0), 'A'), false);
        } catch (GenFailed e) {
            throw new AssertionError(mix + " seed " + n + " plans: " + e.getMessage(), e);
        }
    }

    /** Every plate of a Picture is the level's one picture, upright from the ledge, open in its middle. */
    @Test
    void everyPlateOfAPictureIsItsPictureRoundTheWayDown() {
        Set<Integer> seen = new java.util.TreeSet<>();
        for (int n = 0; n < 16; n++) {
            DropperPlanner.LevelPlan lp = build("P", n).levels().get(0);
            Plan p = DropperFixtures.widePlan("P", n);
            seen.add(lp.shapes()[0].a());
            for (int j = 0; j < lp.rows().length; j++) {
                assertEquals(lp.shapes()[0], lp.shapes()[j], "seed " + n + ": one picture a level");
                DropperPlanner.Rect o = lp.open()[j];
                int cx = Math.floorDiv(o.x1() + o.x2(), 2);
                int cz = Math.floorDiv(o.z1() + o.z2(), 2);
                for (int x = lp.shaft().x1(); x <= lp.shaft().x2(); x++) {
                    for (int z = lp.shaft().z1(); z <= lp.shaft().z2(); z++) {
                        boolean drawn = LayerKit.picture(lp.shapes()[j].a(), lp.forward(), x - cx, z - cz);
                        String is = DropperFixtures.blockAt(p, x, lp.rows()[j], z);
                        if (is != null) {
                            assertTrue(drawn, "seed " + n + ": nothing solid but the picture");
                            assertEquals(DropBlocks.shade(0, j, 4), is, "in the plate's shade");
                        } else if (drawn) {
                            assertTrue(o.grow(1).contains(x, z), "and it is whole but for the way through");
                        }
                    }
                }
                assertTrue(o.sizeX() >= 3 && o.sizeZ() >= 3, "a middle three wide at least");
            }
        }
        assertEquals(Set.of(0, 1, 2, 3), seen, "all four are drawn");
    }

    @Test
    void theWallsPlatesAndLampsOfAWideDropperAreWhereTheyShouldBe() {
        for (String mix : List.of(DropperFixtures.DROP, DropperFixtures.TOWER)) {
            DropperPlanner.Build b = build(mix, 0);
            Plan p = DropperFixtures.widePlan(mix, 0);
            for (DropperPlanner.LevelPlan lp : b.levels()) {
                DropperGeometry.Shaft s = lp.shaft();
                int i = lp.index();
                String where = mix + " level " + (i + 1);
                int top = s.wallTop();
                int mid = s.z1() + s.side() / 2;
                boolean east = i % 5 < 4;
                assertEquals(east ? DropBlocks.WHITE_WALL : DropBlocks.GLASS,
                        DropperFixtures.blockAt(p, s.x2() + 1, top, mid), where + "'s wall along +x: white toward a cell");
                assertEquals(i % 5 > 0 ? DropBlocks.WHITE_WALL : DropBlocks.GLASS,
                        DropperFixtures.blockAt(p, s.x1() - 1, top, mid), where + "'s along -x");
                boolean south = i / 5 < (mix.length() - 1) / 5;
                assertEquals(south ? DropBlocks.WHITE_WALL : DropBlocks.GLASS,
                        DropperFixtures.blockAt(p, s.x1() + s.side() / 2, top, s.z2() + 1), where + "'s along +z");
                for (int j = 0; j < lp.rows().length; j++) {
                    for (int x = s.x1(); x <= s.x2(); x++) {
                        for (int z = s.z1(); z <= s.z2(); z++) {
                            String is = DropperFixtures.blockAt(p, x, lp.rows()[j], z);
                            assertTrue(is == null || is.equals(DropBlocks.shade(i, j, lp.rows().length)) || is.equals(DropBlocks.LIGHT)
                                    && j < lp.tier().litLayers(), where + " plate " + (j + 1) + " is one shade: " + is);
                            assertLamp(p, s, x, lp.rows()[j] + 1, z, where + " over plate " + (j + 1));
                        }
                    }
                }
                int surface = DropperGeometry.surface(s, lp.tier());
                for (int x = s.x1(); x <= s.x2(); x++) {
                    for (int z = s.z1(); z <= s.z2(); z++) {
                        assertLamp(p, s, x, surface, z, where + " over the water");
                        for (int y = s.ledgeRow(); y <= p.half().maxY(); y++) {
                            assertNotEquals(DropBlocks.LAMP, DropperFixtures.blockAt(p, x, y, z),
                                    where + ": no lamp from the ledge up");
                        }
                        String under = DropperFixtures.blockAt(p, x, DropperGeometry.floorRow(s, lp.tier()), z);
                        assertEquals(i == mix.length() - 1 ? DropBlocks.RIM_LAST : DropBlocks.RIM, under,
                                where + ": the pool's floor is its rim's, no lanterns");
                    }
                }
            }
        }
    }

    private static void assertLamp(Plan p, DropperGeometry.Shaft s, int x, int y, int z, String where) {
        boolean lamp = (x - s.x1()) % 3 == 1 && (z - s.z1()) % 3 == 1;
        assertEquals(lamp ? DropBlocks.LAMP : null, DropperFixtures.blockAt(p, x, y, z),
                where + ": a lamp every third block, and nothing else, at " + x + "," + y + "," + z);
    }

    // ---- pinned and repeatable ----------------------------------------------------------------------

    @Test
    void threeSeedsOfEachMixMakeExactlyThePinnedLayouts() {
        // Planner version 2: the plates' shades, the lamps, the white walls between shafts and Hard's own
        // offset rule changed every layout, and the wide halves came with every kind of level. The first five
        // stand in the narrow boxes (LegacyBoxes), as version 1's did, the last three in the first wide half. Pinned
        // again before its release: ledges say which way their shaft is, and the last plate is the lightest.
        Map<String, List<String>> golden = Map.of(
                "EEE", List.of("da90fa8dce5d", "101f8fbf0219", "3433c212a6cb"),
                "EEMMH", List.of("3a4568e3174a", "154923edc52e", "360e1b0d973e"),
                "HHHHH", List.of("c39a23571e14", "7263a0e1bdcc", "5f80f13d9c33"),
                "EEMHX", List.of("bfd3a8621f31", "ecb43612c7ee", "29aff69d7edb"),
                "XXXXX", List.of("e905c9a2b0d7", "3b2397c3ab76", "79e37d3bc6b5"),
                DropperFixtures.DROP, List.of("1fc2671139e9", "7c11055def93", "8abc058cd680"),
                DropperFixtures.DEEP, List.of("8f04ca90efdd", "cd0e10216d3c", "59315f68d185"),
                DropperFixtures.TOWER, List.of("f9e6d1d9d027", "053f451b9403", "ce2c9b929798"));
        Map<String, List<String>> made = new java.util.TreeMap<>();
        for (String mix : List.of("EEE", "EEMMH", "HHHHH", "EEMHX", "XXXXX")) {
            made.put(mix, List.of(DropperFixtures.plan(mix, 0).hash(), DropperFixtures.plan(mix, 1).hash(),
                    DropperFixtures.plan(mix, 2).hash()));
        }
        for (String mix : List.of(DropperFixtures.DROP, DropperFixtures.DEEP, DropperFixtures.TOWER)) {
            made.put(mix, List.of(DropperFixtures.widePlan(mix, 0).hash(), DropperFixtures.widePlan(mix, 1).hash(),
                    DropperFixtures.widePlan(mix, 2).hash()));
        }
        assertEquals(new java.util.TreeMap<>(golden), made,
                "a change to what the planner makes for a seed bumps ALGO and re-pins these");
    }

    @Test
    void theSamePlanComesOutEveryTimeWithTheSameCountedWork() throws GenFailed {
        for (String mix : List.of("EEE", "EEMMH", "HHHHH", "EEMHX")) {
            Plan a = new DropperPlanner().plan(DropperFixtures.input(mix, 7, 'B'));
            Plan b = new DropperPlanner().plan(DropperFixtures.input(mix, 7, 'B'));
            assertEquals(a.hash(), b.hash(), mix + ": the same seed makes the same blocks");
            assertEquals(a.work(), b.work(), mix + ": after the same counted work, on any host");
            assertEquals(a.summary(), b.summary(), mix + ": and says the same about it");
            assertTrue(a.work() > 0, mix + ": the work is really counted: " + a.work());
        }
    }

    @Test
    void aLevelIsTheSameWhateverTheOtherLevelsAre() throws GenFailed {
        Plan ee = PLANNER.plan(DropperFixtures.input("EE", 11, 'A'));
        Plan em = PLANNER.plan(DropperFixtures.input("EM", 11, 'A'));
        Plan mm = PLANNER.plan(DropperFixtures.input("MM", 11, 'A'));
        Box half = ee.half();
        assertEquals(inside(ee, DropperGeometry.shaft(half, 0)), inside(em, DropperGeometry.shaft(half, 0)),
                "level 1 is fork(\"level:0\"): making level 2 medium doesn't touch it");
        assertEquals(inside(em, DropperGeometry.shaft(half, 1)), inside(mm, DropperGeometry.shaft(half, 1)),
                "level 2 is fork(\"level:1\"): making level 1 medium doesn't touch it");
        assertFalse(inside(ee, DropperGeometry.shaft(half, 1)).equals(inside(em, DropperGeometry.shaft(half, 1))),
                "while a level of another tier is really another level");
    }

    /** A shaft's inside blocks, as text lines in a stable order. */
    private static List<String> inside(Plan p, DropperGeometry.Shaft s) {
        List<String> out = new ArrayList<>();
        for (BlockOp op : p.ops()) {
            if (s.inside(op.x(), op.z())) {
                out.add(op.x() + "," + op.y() + "," + op.z() + " " + p.blockOf(op));
            }
        }
        Collections.sort(out);
        return out;
    }

    // ---- between the sampled starts ---------------------------------------------------------------

    /**
     * The pilots leave from every 0.3 blocks of the ledge's edge and a few moments of the walking
     * step, and a child leaves from anywhere: a proof flown from one exact moment passed levels that
     * bonked a pilot stepping off two hundredths of a block later. So real plans are flown again from
     * the starts halfway between the sampled ones and from both ends of the step, walking and jumping,
     * at every delay, and sloppy: every one still reaches the water, keeping at least half the pilots'
     * own clearance (r/4) from every block.
     */
    @Test
    void pilotsLeavingBetweenTheSampledStartsStillReachTheWater() {
        double[] timings = {0.001, 0.333, 0.667, 0.999};
        double[] exits = {-1.05, -0.75, -0.45, -0.15, 0.15, 0.45, 0.75, 1.05};
        List<String> missed = new ArrayList<>();
        int flown = 0;
        for (String mix : List.of("EEE", "EEMMH", "HHHHH", "EEMHX")) {
            List<DropRules.Level> tiers = DropRules.levels(mix);
            for (int n = 0; n < 6; n++) {
                Plan p = DropperFixtures.plan(mix, n);
                DropWorld w = DropperFixtures.world(p);
                for (int i = 0; i < tiers.size(); i++) {
                    DropRules.Level tier = tiers.get(i);
                    DropCheck.View v = DropperFixtures.view(p, i, tier);
                    DropCheck.Flight f = DropCheck.witness(w, v, DropperFixtures.witness(p, i), tier.tube());
                    List<DropPilot.Target> targets = DropCheck.targets(w, v, f.crossings());
                    List<String> labels = new ArrayList<>();
                    List<DropSim.Body> starts = new ArrayList<>();
                    List<DropPilot> pilots = new ArrayList<>();
                    for (double t : timings) {
                        for (double e : exits) {
                            for (int d : tier.delays()) {
                                for (boolean jump : new boolean[]{false, true}) {
                                    labels.add((jump ? "jump" : "walk") + " off at " + e + ", step " + t + ", " + d
                                            + " ticks late");
                                    starts.add(DropPilot.start(v.edgeX(), v.edgeZ(), v.fx(), v.fz(), -v.fz(), v.fx(),
                                            e, t, v.ledgeTop(), jump));
                                    pilots.add(new DropPilot(v.fx(), v.fz(), targets, d, 0));
                                }
                            }
                            double aim = e < 0 ? tier.aimError() : -tier.aimError();
                            labels.add("sloppy " + aim + " degrees off at " + e + ", step " + t);
                            starts.add(DropPilot.start(v.edgeX(), v.edgeZ(), v.fx(), v.fz(), -v.fz(), v.fx(), e, t,
                                    v.ledgeTop(), false));
                            pilots.add(new DropPilot(v.fx(), v.fz(), targets, tier.delays()[1], aim));
                        }
                    }
                    for (int k = 0; k < starts.size(); k++) {
                        DropRun.Result r = DropRun.fly(w, starts.get(k), pilots.get(k), tier.tube() / 4,
                                DropSim.MAX_TICKS, Double.NaN, false);
                        flown++;
                        if (!r.splashed()) {
                            missed.add(mix + " seed " + n + " level " + (i + 1) + ": " + labels.get(k) + " "
                                    + r.outcome());
                        }
                    }
                }
            }
        }
        assertTrue(flown > 15_000, "a real sample of starts was flown: " + flown);
        assertTrue(missed.isEmpty(), missed.size() + " of " + flown + " pilots leaving between the sampled starts"
                + " didn't reach the water with r/4 to spare: " + missed.stream().limit(5).toList());
    }

    /**
     * The start the game really gives: somebody put on a ledge who only walks straight on, the way they are turned,
     * leaves by its front edge, and from there the way down that was proven is theirs. On every kind, and with
     * nothing touched. (Turned toward the pool instead, about one Well, Zigzag or Needle in five began by walking
     * off the side of the ledge and into the first plates.)
     */
    @Test
    void whoeverWalksStraightOnAsTheyArePutOnALedgeCanFallThrough() {
        List<String> missed = Collections.synchronizedList(new ArrayList<>());
        Set<DropRules.Level> kinds = Collections.synchronizedSet(EnumSet.noneOf(DropRules.Level.class));
        List<String> cases = new ArrayList<>();
        for (int n = 0; n < 8; n++) {
            for (String mix : List.of(DropperFixtures.DROP, DropperFixtures.DEEP, DropperFixtures.TOWER)) {
                cases.add(mix + " " + n);
            }
        }
        cases.parallelStream().forEach(c -> {
            String mix = c.split(" ")[0];
            Plan p = DropperFixtures.widePlan(mix, Integer.parseInt(c.split(" ")[1]));
            Course course = ((PlannedTrial) p.course()).course();
            DropWorld w = DropperFixtures.world(p);
            List<DropRules.Level> tiers = DropRules.levels(mix);
            for (int i = 0; i < tiers.size(); i++) {
                DropRules.Level tier = tiers.get(i);
                DropCheck.View v = DropperFixtures.view(p, i, tier);
                Course.Mark ledge = DropMarks.ledgeOf(course, i);
                double yaw = Math.toRadians(i == 0 ? course.start().yaw()
                        : DropMarks.facing(ledge, DropMarks.poolOf(course, i)));
                double dx = -Math.sin(yaw);
                double dz = Math.cos(yaw);
                assertEquals(v.fx(), dx, 1e-5, c + " level " + (i + 1) + ": straight out over the shaft");
                assertEquals(v.fz(), dz, 1e-5, c + " level " + (i + 1));
                // walking on from the ledge's middle: the last step that begins over the ledge
                double ahead = Math.abs(v.edgeX() - ledge.x()) + Math.abs(v.edgeZ() - ledge.z()) + DropSim.HALF_WIDTH;
                double timing = 1 - Math.ceil(ahead / DropSim.GROUND_WALK) + ahead / DropSim.GROUND_WALK;
                DropCheck.Flight f = DropCheck.witness(w, v, DropperFixtures.witness(p, i), tier.tube());
                for (boolean jump : new boolean[]{false, true}) {
                    DropRun.Controller pilot = tier.line() ? new LinePilot(f.result().path(), 0, 0, dx, dz)
                            : new DropPilot(v.fx(), v.fz(), DropCheck.targets(w, v, f.crossings()), 0, 0);
                    DropRun.Result r = DropRun.fly(w, DropPilot.start(v.edgeX(), v.edgeZ(), dx, dz, -dz, dx, 0, timing,
                            v.ledgeTop(), jump), pilot, 0, DropSim.MAX_TICKS, Double.NaN, false);
                    if (!r.splashed()) {
                        missed.add(c + " level " + (i + 1) + " " + tier + (jump ? ", jumping: " : ": ") + r.outcome());
                    }
                }
                kinds.add(tier);
            }
        });
        assertEquals(EnumSet.complementOf(EnumSet.of(DropRules.Level.EASY)), kinds, "every kind the three have");
        assertEquals(List.of(), missed);
    }

    /**
     * The same for the line kinds, who follow the witness's line: from every 0.15 blocks of the ledge's edge
     * and twelve moments strictly inside one walking step, walking and jumping, on time and a tick late.
     * Nobody who flies the line touches anything.
     */
    @Test
    void linePilotsLeavingBetweenTheSampledStartsNeverTouchAnything() {
        List<String> missed = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger flown = new AtomicInteger();
        record Case(String mix, int n) {
        }
        List<Case> cases = new ArrayList<>();
        for (int n = 0; n < 6; n++) {
            for (String mix : List.of(DropperFixtures.DROP, DropperFixtures.DEEP, DropperFixtures.TOWER, "NNNNNNNNNN")) {
                cases.add(new Case(mix, n));
            }
        }
        cases.parallelStream().forEach(c -> {
            Plan p = DropperFixtures.widePlan(c.mix(), c.n());
            DropWorld w = DropperFixtures.world(p);
            List<DropRules.Level> tiers = DropRules.levels(c.mix());
            for (int i = 0; i < tiers.size(); i++) {
                DropRules.Level tier = tiers.get(i);
                if (!tier.line()) {
                    continue;
                }
                DropCheck.View v = DropperFixtures.view(p, i, tier);
                List<double[]> path = DropCheck.witness(w, v, DropperFixtures.witness(p, i), tier.tube()).result().path();
                for (int e = -8; e <= 8; e++) {
                    for (int t = 0; t < 12; t++) {
                        for (int late = 0; late <= 1; late++) {
                            for (boolean jump : new boolean[]{false, true}) {
                                double exit = 0.15 * e;
                                double timing = 0.04 + 0.08 * t;
                                DropRun.Result r = DropRun.fly(w, DropPilot.start(v.edgeX(), v.edgeZ(), v.fx(), v.fz(),
                                                -v.fz(), v.fx(), exit, timing, v.ledgeTop(), jump),
                                        new LinePilot(path, late, 0, v.fx(), v.fz()), 0, DropSim.MAX_TICKS, Double.NaN,
                                        false);
                                flown.incrementAndGet();
                                if (!r.splashed()) {
                                    missed.add(c + " level " + (i + 1) + ": " + (jump ? "jump" : "walk") + " off at "
                                            + exit + ", step " + timing + ", " + late + " late: " + r.outcome());
                                }
                            }
                        }
                    }
                }
            }
        });
        assertTrue(flown.get() > 200_000, "a real sample of starts was flown: " + flown);
        assertTrue(missed.isEmpty(), missed.size() + " of " + flown + " didn't reach the water: "
                + missed.stream().limit(5).toList());
    }

    // ---- never missing a level --------------------------------------------------------------------

    @Test
    void theStraightFallbackPassesEveryTiersPilots() throws GenFailed {
        for (String mix : List.of("EEEEE", "MMMMM", "HHHHH", "XXXXX")) {
            for (int n = 0; n < 24; n++) {
                char h = n % 2 == 0 ? 'A' : 'B';
                DropperPlanner.Build b = PLANNER.build(DropperFixtures.input(mix, n, h), true);
                assertEquals(5, b.safeLevels(), mix + " seed " + n + ": every level straight, and every one proven");
                for (DropperPlanner.LevelPlan lp : b.levels()) {
                    assertTrue(lp.safe(), mix + ": level " + (lp.index() + 1) + " is SAFE_STRAIGHT");
                    for (int j = 0; j < lp.open().length; j++) {
                        assertEquals(LayerKit.Template.PLATE, lp.shapes()[j].template(), mix + ": plain plates");
                        int k = lp.tier().minOpening() + 2;
                        assertTrue(lp.open()[j].sizeX() >= k && lp.open()[j].sizeZ() >= k, mix + ": level "
                                + (lp.index() + 1) + " layer " + (j + 1) + " opens the tier's minimum + 2 ("
                                + k + "): " + lp.open()[j].size());
                    }
                }
            }
        }
        for (int n = 0; n < 8; n++) {
            for (int z : DropperFixtures.WIDE_Z) {
                String mix = "EMHXPSGTZLN";
                DropperPlanner.Build b = PLANNER.build(DropperFixtures.wideInput(mix, n, z, n % 2 == 0 ? 'A' : 'B'), true);
                assertEquals(mix.length(), b.safeLevels(), "every kind has a proven straight drop in a wide shaft too");
            }
        }
    }

    @Test
    void aStarvedWorkBudgetStillMakesEveryLevelAsAStraightDrop() throws GenFailed {
        PlanInput starved = new PlanInput(DropperSlots.DROPPER_SLOT, LegacyBoxes.half(DropperSlots.DROPPER_SLOT, 'A'),
                'A', DropperFixtures.DAY, 0, 99, "EEMMH", 6, 1, null);
        DropperPlanner.Build b = PLANNER.build(starved, false);
        assertEquals(5, b.levels().size(), "a course is never missing a level");
        assertEquals(5, b.safeLevels(), "with no budget to search, every level is the proven straight drop");
        assertTrue(b.plan().summary().getLast().endsWith("5 straight"), "and the admin line says so: "
                + b.plan().summary().getLast());
    }

    // ---- the Planner contract (C0) -----------------------------------------------------------------

    @Test
    void itIsTheDropperGenerator() {
        assertInstanceOf(Planner.class, PLANNER, "a Fresh Courses generator");
        assertEquals("dropper", PLANNER.id(), "generator id dropper");
        assertEquals(DropperSlots.DROPPER, PLANNER.id(), "the id its slots name");
        assertEquals(2, PLANNER.algo(), "version 2");
        assertEquals(3_000_000, DropperPlanner.WORK_BUDGET, "the budget GenService.WORK gives it");
        for (Slots.Def d : DropperSlots.ALL) {
            assertEquals(PLANNER.id(), d.generator(), d.id() + " is made by it");
            assertEquals(Slots.GAME_TRIALS, d.game(), d.id() + "'s row is an ordinary trials row");
            assertTrue(DropperGeometry.fits(d.half('A'), DropRules.levels(d.tierOrMix())),
                    d.id() + "'s half fits a shaft per level of its mix");
        }
    }

    @Test
    void theSlotsAreTheSpecsTable() {
        assertEquals(List.of("fresh_dropper", "fresh_dropper_deep", "fresh_dropper_endless", "fresh_classic_dropper"),
                DropperSlots.ALL.stream().map(Slots.Def::id).toList(), "the ladder, and the Classic beside it");
        assertEquals("MPHTSGPX", DropperSlots.DROPPER_SLOT.tierOrMix(), "Dropper: 8 levels to the Long Drop");
        assertEquals(10, DropRules.levels(DropperSlots.DEEP.tierOrMix()).size(), "Deep Dropper: 10");
        assertEquals(25, DropRules.levels(DropperSlots.ENDLESS.tierOrMix()).size(), "Endless Dropper: 25 shafts");
        assertEquals(new Box(8768, 128, 5696, 8863, 303, 5743), DropperSlots.DROPPER_SLOT.half('A'),
                "the Dropper's half A, 176 tall");
        assertEquals(new Box(9440, 128, 7568, 9535, 303, 7663), DropperSlots.ENDLESS.half('B'),
                "the Endless one's half B, 576 past A and twice as deep");
        assertEquals(6944, DropperSlots.CLASSIC.originZ(), "the Classic Dropper between them, along z");
        assertTrue(DropperSlots.ALL.stream().allMatch(Slots.Def::enabled),
                "all ship on (inside games.fresh, which ships off)");
        assertEquals(List.of(TokenBalance.FRESH_DROPPER_DAILY, TokenBalance.FRESH_DROPPER_DEEP_DAILY,
                TokenBalance.FRESH_DROPPER_ENDLESS_DAILY), List.of(DropperSlots.DROPPER_SLOT.dailyClear(),
                DropperSlots.DEEP.dailyClear(), DropperSlots.ENDLESS.dailyClear()),
                "a first finish pays the token balance's daily amounts");
        assertEquals(List.of(TokenBalance.FRESH_DROPPER_WEEKLY, TokenBalance.FRESH_DROPPER_DEEP_WEEKLY,
                TokenBalance.FRESH_DROPPER_ENDLESS_WEEKLY), List.of(DropperSlots.DROPPER_SLOT.weeklyClear(),
                DropperSlots.DEEP.weeklyClear(), DropperSlots.ENDLESS.weeklyClear()), "and its weekly ones");
    }

    @Test
    void rederivingFromItsTagMakesTheSameLayout() throws GenFailed {
        Plan p = DropperFixtures.plan("EEMMH", 4);
        GenTag tag = tag(p, DropRules.refMs("EEMMH"));
        PlanInput in = DropperFixtures.input("EEMMH", 99, 'A');
        assertEquals(p.hash(), PLANNER.rederive(in, tag).hash(), "the tag's seed, not the input's, makes the layout");
        PlanInput read = DropperFixtures.input(DropMarks.mix(DropperFixtures.course(p)), 99, 'A');
        assertEquals(p.hash(), PLANNER.rederive(read, tag).hash(),
                "an admin changed the mix since: the engine reads it back from the live course's pools");
        GenFailed e = assertThrows(GenFailed.class, () -> PLANNER.rederive(DropperFixtures.input("EEEEE", 99, 'A'), tag),
                "only the mix it is given is tried");
        assertTrue(e.getMessage().contains("as EEEEE"), "and said: " + e.getMessage());
        assertEquals(PLANNER.plan(in).hash(), PLANNER.rederive(in, null).hash(), "no tag: just a plan of the input");
    }

    @Test
    void aTagTheSeedNoLongerMakesOrAnOlderVersionIsRefused() {
        Plan p = DropperFixtures.plan("EEE", 4);
        PlanInput in = DropperFixtures.input("EEE", 4, 'A');
        GenTag wrong = new GenTag("fresh_dropper_easy", "dropper", 2, DropperFixtures.DAY, 0, p.seed(), 'A',
                "000000000000", DropRules.refMs("EEE"), 0, 0, List.of(), List.of(), 0, 7);
        GenFailed e = assertThrows(GenFailed.class, () -> PLANNER.rederive(in, wrong), "a hash it no longer makes");
        assertTrue(e.getMessage().contains("no longer makes"), "said plainly: " + e.getMessage());
        GenTag old = new GenTag("fresh_dropper_easy", "dropper", 1, DropperFixtures.DAY, 0, p.seed(), 'A',
                p.hash(), DropRules.refMs("EEE"), 0, 0, List.of(), List.of(), 0, 7);
        assertThrows(GenFailed.class, () -> PLANNER.rederive(in, old), "another version's layout isn't re-derived");
    }

    private static GenTag tag(Plan p, long refMs) {
        return new GenTag(p.slot(), "dropper", DropperPlanner.ALGO, DropperFixtures.DAY, 0, p.seed(), 'A', p.hash(),
                refMs, 0, 0, List.of(), List.of(), 0, 7);
    }

    @Test
    void everyFailureIsAGenFailed() {
        Slots.Def d = DropperSlots.DROPPER_SLOT;
        assertThrows(GenFailed.class, () -> PLANNER.plan(new PlanInput(d, LegacyBoxes.half(d, 'A'), 'A', 1, 0, 1, "EQE",
                6, 0, null)), "a bad mix");
        assertThrows(GenFailed.class, () -> PLANNER.plan(new PlanInput(d, LegacyBoxes.half(d, 'A'), 'A', 1, 0, 1, "easy",
                6, 0, null)), "a trial tier is not a mix");
        assertThrows(GenFailed.class, () -> PLANNER.plan(new PlanInput(d, Box.sized(0, 0, 0, 40, 64, 16), 'A', 1, 0,
                1, "EEEEE", 6, 0, null)), "a half too narrow for five shafts");
        GenFailed low = assertThrows(GenFailed.class, () -> PLANNER.plan(new PlanInput(d, LegacyBoxes.half(d, 'A'), 'A',
                1, 0, 1, "EXE", 6, 0, null)), "a 64-tall half is too short for a Long Drop");
        assertTrue(low.getMessage().contains("too small"), "said plainly: " + low.getMessage());
        GenFailed stop = assertThrows(GenFailed.class, () -> PLANNER.plan(new PlanInput(d, LegacyBoxes.half(d, 'A'), 'A',
                1, 0, 1, "EEMMH", 6, 0, () -> true)), "a cancelled job");
        assertEquals("cancelled", stop.getMessage(), "gives up as cancelled");
    }

    // ---- what a plan holds --------------------------------------------------------------------------

    @Test
    void theCourseIsTheLedgesAndPoolsInOrderWithTheTimesOfItsMix() {
        Plan p = DropperFixtures.plan("EEMHX", 5);
        Course c = DropperFixtures.course(p);
        PlannedTrial t = (PlannedTrial) p.course();
        assertEquals("fresh_dropper", c.id(), "the row is the slot");
        assertEquals(DropperPlanner.KIND, c.kind(), "the planner's kind");
        assertEquals(com.dierks.homecraft.games.trial.TrialKind.DROPPER, c.kind(),
                "a dropper row (C1 added TrialKind.DROPPER, so the stand-in is gone)");
        assertEquals(DropRules.tier("EEMHX"), c.tier(), "the mix's tier: hard, by the Long Drop");
        assertEquals(com.dierks.homecraft.games.trial.Tier.HARD, c.tier(), "hard");
        assertEquals(8, c.checkpoints().size(), "pool, ledge four times: at most 8 for 5 levels");
        assertEquals(5, DropMarks.levels(c), "five levels");
        assertEquals(19_100, t.refMs(), "the reference time, 19.1 s");
        assertEquals(DropRules.minSeconds("EEMHX"), c.minSeconds().intValue(), "the shortest honest time");
        assertEquals(List.of(), DropMarks.problems(c), "a well-formed dropper");
        int lowest = Integer.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            lowest = Math.min(lowest, DropMarks.floorRow(DropMarks.poolOf(c, i)));
            assertEquals(DropperGeometry.ledgeTop(p.half()), DropMarks.ledgeOf(c, i).y(), 1e-9,
                    "level " + (i + 1) + "'s ledge top is 8 under the half's top (136 in the tall half)");
        }
        assertEquals(p.half().minY() + 136, DropMarks.ledgeOf(c, 4).y(), 1e-9, "at 136 of 0-143");
        assertEquals(p.half().minY() + 8, DropMarks.surface(DropMarks.poolOf(c, 4)), 1e-9, "the Long Drop's water at 8");
        assertEquals(p.half().minY(), c.fallY(), 1e-9, "the fall line at the half's bottom, 4 under its floor");
        assertEquals(lowest - DropperGeometry.FALL_BELOW_FLOOR, c.fallY(), 1e-9,
                "the fall line is 4 under the lowest floor");
        DropCheck.View v = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        assertEquals(DropMarks.yaw(v.fx(), v.fz()), c.start().yaw(), 1e-4, "the start faces into the shaft");
        assertEquals(DropperPlanner.START_PITCH, c.start().pitch(), 0, "looking down into it");
    }

    @Test
    void layersComeFromTheTiersDepthsAndLedgesFromEveryWall() {
        Set<DropProgram.Dir> facings = EnumSet.noneOf(DropProgram.Dir.class);
        for (String mix : List.of("EEE", "EEMMH", "HHHHH")) {
            for (int n = 0; n < 8; n++) {
                Plan p = DropperFixtures.plan(mix, n);
                for (int i = 0; i < mix.length(); i++) {
                    DropRules.Level tier = DropRules.levels(mix).get(i);
                    DropCheck.View v = DropperFixtures.view(p, i, tier);
                    facings.add(v.forward());
                    List<Integer> rows = v.layerRows();
                    assertEquals(tier.layers(), rows.size(), mix + " level " + (i + 1) + ": the tier's layers");
                    int first = v.ledgeTop() - rows.get(0) - 1;
                    assertTrue(first >= tier.firstMin() && first <= tier.firstMax(), mix + " level " + (i + 1)
                            + ": the first layer " + first + " below the ledge, in " + tier.firstMin() + "-"
                            + tier.firstMax());
                    for (int j = 1; j < rows.size(); j++) {
                        int gap = rows.get(j - 1) - rows.get(j);
                        assertTrue(gap >= tier.gapMin() && gap <= tier.gapMax(), mix + " level " + (i + 1) + ": layer "
                                + (j + 1) + " is " + gap + " under the last, in " + tier.gapMin() + "-"
                                + tier.gapMax());
                    }
                }
            }
        }
        assertEquals(4, facings.size(), "the ledge goes on a seeded wall: all four are drawn " + facings);
    }

    @Test
    void theWitnessSplashesAtLeastRPlusTheHalfBodyInsideThePool() {
        for (String mix : List.of("EEMMH", "HHHHH", "EEMHX")) {
            for (int n = 0; n < 8; n++) {
                Plan p = DropperFixtures.plan(mix, n);
                for (int i = 0; i < mix.length(); i++) {
                    DropRules.Level tier = DropRules.levels(mix).get(i);
                    DropCheck.View v = DropperFixtures.view(p, i, tier);
                    DropRun.Result r = DropCheck.witness(DropperFixtures.world(p), v, DropperFixtures.witness(p, i), 0)
                            .result();
                    assertTrue(r.splashed(), mix + " level " + (i + 1) + ": the witness splashes");
                    double[] box = DropMarks.poolBox(v.pool());
                    double margin = Math.min(Math.min(r.body().x() - box[0], box[3] - r.body().x()),
                            Math.min(r.body().z() - box[2], box[5] - r.body().z()));
                    assertTrue(margin >= tier.tube() + DropSim.HALF_WIDTH - 1e-9, mix + " level " + (i + 1)
                            + ": it enters the water " + margin + " inside the pool's edge, at least r + 0.3");
                }
            }
        }
    }

    @Test
    void aFailingPilotWidensItsOpeningByOneTowardTheBlockItHit() {
        DropperGeometry.Shaft s = DropperGeometry.shaft(LegacyBoxes.half(DropperSlots.DROPPER_SLOT, 'A'), 1);
        DropperPlanner.Rect open = new DropperPlanner.Rect(s.x1() + 4, s.z1() + 4, s.x1() + 6, s.z1() + 6);
        assertEquals(new DropperPlanner.Rect(s.x1() + 3, s.z1() + 4, s.x1() + 6, s.z1() + 6),
                DropperPlanner.widen(s, open, s.x1() + 3, s.z1() + 5), "a hit to the west grows it one block west");
        assertEquals(new DropperPlanner.Rect(s.x1() + 4, s.z1() + 4, s.x1() + 7, s.z1() + 7),
                DropperPlanner.widen(s, open, s.x1() + 7, s.z1() + 7), "a hit off a corner grows both ways");
        DropperPlanner.Rect atWall = new DropperPlanner.Rect(s.x1(), s.z1(), s.x1() + 2, s.z1() + 2);
        assertNull(DropperPlanner.widen(s, atWall, s.x1() - 1, s.z1() + 1), "never through the wall");
        assertNull(DropperPlanner.widen(s, open, s.x1() + 5, s.z1() + 5), "a hit inside it can't widen it");
        assertEquals(2, DropperPlanner.WIDENINGS, "at most twice a layer, then the level is redrawn");
        assertEquals(80, DropperPlanner.REDRAWS, "at most 80 redraws, then the straight drop");
    }

    @Test
    void poolsAreSealedAndHoldOnlyStillWater() {
        for (String mix : List.of("EEE", "EEMMH", "HHHHH")) {
            for (int n = 0; n < 6; n++) {
                Plan p = DropperFixtures.plan(mix, n);
                DropWorld w = DropperFixtures.world(p);
                Course c = DropperFixtures.course(p);
                List<double[]> boxes = new ArrayList<>();
                for (int i = 0; i < DropMarks.levels(c); i++) {
                    boxes.add(DropMarks.poolBox(DropMarks.poolOf(c, i)));
                }
                int water = 0;
                for (BlockOp op : p.ops()) {
                    String b = p.blockOf(op);
                    if (!DropBlocks.isWater(b)) {
                        continue;
                    }
                    water++;
                    assertEquals(DropBlocks.WATER, b, mix + ": water is only ever a still source");
                    assertTrue(boxes.stream().anyMatch(x -> op.x() >= x[0] && op.x() + 1 <= x[3] && op.z() >= x[2]
                            && op.z() + 1 <= x[5] && op.y() >= x[1] && op.y() + 1 <= x[4]),
                            mix + ": water only in a pool box: " + op);
                    for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                        int x = op.x() + d[0];
                        int y = op.y() + d[1];
                        int z = op.z() + d[2];
                        assertTrue(w.get(x, y, z) == DropWorld.WATER || w.solid(x, y, z),
                                mix + " seed " + n + ": water at " + op + " has water or a block beside and under it");
                    }
                }
                int expected = 0;
                for (DropRules.Level l : DropRules.levels(mix)) {
                    expected += l.pool() * l.pool() * DropperGeometry.POOL_DEPTH;
                }
                assertEquals(expected, water,
                        mix + ": each pool is its tier's size, 3 deep, and nothing else is water");
            }
        }
    }

    @Test
    void theColoursMeanWhatTheyAlwaysMean() {
        Plan p = DropperFixtures.plan("EEMMH", 2);
        Course c = DropperFixtures.course(p);
        for (int i = 0; i < 5; i++) {
            DropRules.Level tier = DropRules.levels("EEMMH").get(i);
            DropCheck.View v = DropperFixtures.view(p, i, tier);
            for (int row : v.layerRows()) {
                for (int x = v.x1(); x <= v.x2(); x++) {
                    for (int z = v.z1(); z <= v.z2(); z++) {
                        String b = DropperFixtures.blockAt(p, x, row, z);
                        assertTrue(b == null || b.equals(DropBlocks.shade(i, v.layerRows().indexOf(row), v.layerRows().size()))
                                || b.equals(DropBlocks.LIGHT),
                                "level " + (i + 1) + "'s plates are one shade each, or guide lights: " + b);
                    }
                }
            }
            assertEquals(DropBlocks.LEDGE, DropperFixtures.blockAt(p, v.ledge()[0], v.ledgeTop() - 1, v.ledge()[1]),
                    "level " + (i + 1) + "'s ledge is lime, the start colour");
            String wall = DropperFixtures.blockAt(p, v.x1() + 5, v.ledgeTop(), v.z1() - 1);
            assertEquals("minecraft:glass", wall, "level " + (i + 1) + "'s outside walls are clear glass");
            if (!tier.wholeFloor(DropperGeometry.INSIDE)) {
                String rim = i == 4 ? DropBlocks.RIM_LAST : DropBlocks.RIM;
                double[] box = DropMarks.poolBox(DropMarks.poolOf(c, i));
                int rx = (int) box[0] > v.x1() ? (int) box[0] - 1 : (int) box[3];
                assertEquals(rim, DropperFixtures.blockAt(p, rx, v.surfaceY() - 1, (int) box[2]),
                        "the floor round level " + (i + 1) + "'s pool is "
                                + (i == 4 ? "gold, the finish" : "light blue"));
            } else {
                assertEquals(DropBlocks.LIGHT, DropperFixtures.blockAt(p, v.x1(), v.surfaceY() - 4, v.z1()),
                        "an Easy pool glows from below");
            }
        }
        DropCheck.View first = DropperFixtures.view(p, 0, DropRules.Level.EASY);
        assertEquals("minecraft:white_concrete", DropperFixtures.blockAt(p, first.x2() + 1, first.ledgeTop(),
                first.z1() + 3), "the wall two shafts share is white: the next one's colours don't show through");
    }

    @Test
    void easyLightsEveryOpeningMediumTheFirstAndHardNone() {
        Plan p = DropperFixtures.plan("EEMMH", 3);
        for (int i = 0; i < 5; i++) {
            DropRules.Level tier = DropRules.levels("EEMMH").get(i);
            DropCheck.View v = DropperFixtures.view(p, i, tier);
            for (int j = 0; j < v.layerRows().size(); j++) {
                int lights = 0;
                for (int x = v.x1(); x <= v.x2(); x++) {
                    for (int z = v.z1(); z <= v.z2(); z++) {
                        String b = DropperFixtures.blockAt(p, x, v.layerRows().get(j), z);
                        lights += DropBlocks.LIGHT.equals(b) ? 1 : 0;
                    }
                }
                if (j < tier.litLayers()) {
                    assertTrue(lights > 0, "level " + (i + 1) + " (" + tier + ") layer " + (j + 1) + " is lit");
                } else {
                    assertEquals(0, lights, "level " + (i + 1) + " (" + tier + ") layer " + (j + 1) + " is not");
                }
            }
        }
    }

    @Test
    void eachLevelHasItsSignItsHeadroomAndItsProofInTheSummary() {
        Plan p = DropperFixtures.plan("EEMHX", 6);
        assertEquals(5, p.signs().size(), "one sign a level");
        for (int i = 0; i < 5; i++) {
            SignText s = p.signs().get(i);
            List<String> want = i == 4 ? List.of("LEVEL 5 of 5", "THE LONG DROP", "steer all the", "way down!")
                    : List.of("LEVEL " + (i + 1) + " of 5", "Step off and", "fall into the", "WATER!");
            assertEquals(want, s.lines(), "level " + (i + 1) + "'s sign" + (i == 4 ? ": the Long Drop's words" : ""));
            assertTrue(s.blockData().startsWith(Palette.WALL_SIGN), "on the wall");
            DropperGeometry.Shaft sh = DropperGeometry.shaft(p.half(), i);
            Box room = p.keepClear().get(i);
            assertTrue(room.contains(new Box(sh.x1(), sh.ledgeTop(), sh.z1(), sh.x2(), p.half().maxY(), sh.z2())),
                    "level " + (i + 1) + "'s inside and the air over its ledge are kept clear");
            assertTrue(p.half().contains(room), "inside the half");
            assertNotNull(DropperFixtures.witness(p, i), "level " + (i + 1) + "'s witness is in the summary, readable");
        }
        assertTrue(p.summary().get(0).contains("(EEMHX)"), "the first line names the mix: " + p.summary().get(0));
        String five = p.summary().stream().filter(l -> l.startsWith("level 5 (")).findFirst().orElse("");
        assertTrue(five.startsWith("level 5 (X, ember): ledge facing "), "the Long Drop's line: " + five);
        assertTrue(five.endsWith(", pool 6x6"), "ends with its pool: " + five);
        assertEquals(List.of(), DropperValidator.problems(p, "EEMHX"), "and the whole plan is proven");
        Plan old = DropperFixtures.plan("EEMMH", 6);
        for (SignText s : old.signs()) {
            assertEquals("WATER!", s.lines().get(3), "an E, M or H level keeps its old sign");
        }
    }

    @Test
    void aDropperMovedToTheClassicSlotOrArchivedIsStillProven() {
        Plan p = DropperFixtures.plan("EEMMH", 8);
        Plan recalled = PlanShift.to(p, LegacyBoxes.half(DropperSlots.CLASSIC, 'B'));
        assertEquals(List.of(), DropperValidator.problems(recalled),
                "moved whole blocks away it is the same course, proven from its own pools' mix");
        // an old 64-tall edition recalled into the Classic once it is 144 tall: placed at its own size in the corner
        Box tall = LegacyBoxes.tall(DropperSlots.CLASSIC, 'B');
        Box corner = Box.sized(tall.minX(), tall.minY(), tall.minZ(), p.half().sizeX(), p.half().sizeY(), p.half().sizeZ());
        assertTrue(tall.contains(corner), "a 64-tall edition fits the tall Classic");
        assertEquals(List.of(), DropperValidator.problems(PlanShift.to(p, corner)),
                "and is still proven there, inside its own half, its ledges 56 up as they were");
        Plan x = DropperFixtures.plan("EEMHX", 8);
        assertEquals(List.of(), DropperValidator.problems(PlanShift.to(x, tall)),
                "an edition with the Long Drop recalls into the tall Classic the same way");
        PlanCodec.Read back = PlanCodec.decode(PlanCodec.encode(p));
        assertTrue(back.ok(), "a dropper plan is archived: " + back.problem());
        assertEquals(p.hash(), back.plan().hash(), "and reads back the same layout");
        assertEquals(p.summary(), back.plan().summary(), "with its witnesses");
        assertEquals(List.of(), DropperValidator.problems(back.plan(), "EEMMH"), "still proven");
    }

    @Test
    void theWitnessTextIsItsShortestForm() {
        for (String mix : List.of("EEE", "EEMMH", "HHHHH", "EEMHX")) {
            for (int n = 0; n < 3; n++) {
                Plan p = DropperFixtures.plan(mix, n);
                for (int i = 0; i < mix.length(); i++) {
                    DropProgram w = DropperFixtures.witness(p, i);
                    assertEquals(w.normalised().encode(), w.encode(), mix + " seed " + n + " level " + (i + 1)
                            + ": no repeated keys or empty segments for an admin to puzzle over");
                }
            }
        }
    }

    // ---- the Long Drop ------------------------------------------------------------------------------

    /**
     * What makes the Long Drop the Long Drop: its witness steers all the way to the water (the last key
     * is held, never let go), turns 3 to 5 times, and every plate's hole is at least half a block from
     * the one before, so the line keeps sliding; its plates come one beat apart (6-7 ticks of fall);
     * its holes are unlit; and about half its plates carry false holes.
     */
    @Test
    void theLongDropsWitnessSteersToTheWaterAndItsHolesKeepSliding() {
        int levels = 0;
        int decoyPlates = 0;
        int twoHoled = 0;
        for (int n = 0; n < 12; n++) {
            Plan p = DropperFixtures.plan("EEMHX", n);
            DropWorld w = DropperFixtures.world(p);
            DropCheck.View v = DropperFixtures.view(p, 4, DropRules.Level.EXTREME);
            DropProgram witness = DropperFixtures.witness(p, 4);
            String where = "EEMHX seed " + n + " level 5";
            DropProgram.Segment last = witness.segments().get(witness.segments().size() - 1);
            assertTrue(last.dir() != DropProgram.Dir.NONE, where + ": the last key is held to the water: " + witness);
            assertFalse(witness.encode().contains("-"), where + ": never let go: " + witness);
            int changes = witness.changes(v.forward());
            assertTrue(changes >= 3 && changes <= 5, where + ": 3 to 5 turns: " + witness);
            for (DropProgram.Segment s : witness.segments()) {
                assertTrue(List.of(DropProgram.Dir.N, DropProgram.Dir.E, DropProgram.Dir.S, DropProgram.Dir.W)
                        .contains(s.dir()), where + ": quarter turns only, along the axes: " + witness);
            }
            DropCheck.Flight f = DropCheck.witness(w, v, witness, DropRules.Level.EXTREME.tube());
            assertTrue(f.result().splashed(), where + ": the witness splashes");
            assertEquals(8, f.crossings().size(), where + ": through all 8 plates");
            for (int j = 1; j < 8; j++) {
                double[] a = f.crossings().get(j - 1);
                double[] b = f.crossings().get(j);
                double offset = Math.hypot(b[0] - a[0], b[1] - a[1]);
                assertTrue(offset >= 0.5 - 1e-9, where + ": plate " + (j + 1) + "'s crossing is " + offset
                        + " from plate " + j + "'s, at least 0.5");
                int gap = (int) Math.round(b[2] - a[2]);
                assertTrue(gap >= 6 && gap <= 7, where + ": plates " + j + " and " + (j + 1) + " are " + gap
                        + " ticks apart, one beat");
            }
            int depth = v.ledgeTop() - v.layerRows().get(0) - 1;
            assertTrue(depth >= 10 && depth <= 12, where + ": the first plate " + depth + " down, like Hard's");
            assertEquals(128, v.ledgeTop() - v.surfaceY(), where + ": 128 blocks to the water");
            assertEquals(6, (int) Math.rint(2 * DropMarks.halfWidth(v.pool())), where + ": a 6-wide pool");
            for (int row : v.layerRows()) {
                for (int x = v.x1(); x <= v.x2(); x++) {
                    for (int z = v.z1(); z <= v.z2(); z++) {
                        assertFalse(DropBlocks.LIGHT.equals(DropperFixtures.blockAt(p, x, row, z)), where + ": unlit");
                    }
                }
            }
            for (String line : p.summary()) {
                if (line.startsWith("level 5 (X")) {
                    levels++;
                    decoyPlates += line.split(" decoy", -1).length - 1;
                    twoHoled += line.split(" 2 decoys", -1).length - 1;
                }
            }
        }
        assertEquals(12, levels, "every plan's Long Drop line was read");
        assertTrue(decoyPlates > 0, "some plates carry a false hole");
        assertTrue(twoHoled > 0, "some carry two");
    }
}
