package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.gen.api.Plan;
import com.dierks.homecraft.games.gen.api.PlanInput;
import com.dierks.homecraft.games.gen.api.PlannedTrial;
import com.dierks.homecraft.games.gen.api.RingsV3Boxes;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.rings.RingShape;
import com.dierks.homecraft.games.gen.rings.RingsPlanner;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The ring guide's sums. Pinned here: every ring of a real Sky Rings plan has its light standing the way its blocks
 * do and just outside them; a hand-built course's stands square to the flight through it; the arrow points the way
 * to steer whatever way the flyer looks, and doesn't flip while they turn round; and a ring counts as missed once it
 * was flown past, or flown away from for long, never while it is being flown at.
 */
class RingWayTest {

    private static final Point EYE = new Point(0, 100, 0);
    private static final RingsPlanner PLANNER = new RingsPlanner();

    @Test
    void theLightStandsRoundTheBlocksOfEveryRingOfARealPlan() throws Exception {
        for (String tier : List.of("easy", "medium", "hard")) {
            for (long seed = 1; seed <= 12; seed++) {
                Plan plan = PLANNER.plan(new PlanInput(Slots.SKY_RINGS, RingsV3Boxes.half(Slots.SKY_RINGS, 'A'),
                        'A', 20725, 0, seed, tier, 6, 0, null));
                Course c = ((PlannedTrial) plan.course()).course();
                Set<List<Integer>> blocks = new HashSet<>();
                plan.ops().forEach(o -> blocks.add(List.of(o.x(), o.y(), o.z())));
                List<RingWay.Hoop> hoops = RingWay.hoops(c);
                assertEquals(c.targets().size(), hoops.size(), "every ring and the gold one");
                for (int i = 0; i < hoops.size(); i++) {
                    Course.Mark m = c.targets().get(i);
                    RingWay.Hoop h = hoops.get(i);
                    int r = (int) Math.round(m.radius()) + 1;
                    RingShape.Normal n = h.yaw() == 0 ? RingShape.Normal.Z : RingShape.Normal.X;
                    for (int[] v : RingShape.voxels((int) Math.floor(m.x()), (int) Math.floor(m.y()),
                            (int) Math.floor(m.z()), r, n)) {
                        assertTrue(blocks.contains(List.of(v[0], v[1], v[2])),
                                tier + " " + seed + ": ring " + (i + 1) + " stands the way its light does");
                    }
                    assertTrue(h.radius() - RingWay.NEXT_THICK / 2 > r + 0.5, "the light is outside the blocks");
                }
            }
        }
    }

    @Test
    void theBarsMakeARoundHoopWhereverTheyHangFrom() {
        RingWay.Hoop hoop = new RingWay.Hoop(new Point(50, 80, -20), 9.4, 90);
        Point anchor = new Point(10, 120, 30);
        for (boolean next : new boolean[]{true, false}) {
            List<RingWay.Bar> bars = RingWay.bars(hoop, anchor, next, 1);
            assertEquals(next ? RingWay.NEXT_BARS : RingWay.AFTER_BARS, bars.size());
            for (RingWay.Bar b : bars) {
                Vector3f half = b.turn().transform(new Vector3f(b.size()).mul(0.5f));
                Vector3f middle = new Vector3f(b.place()).add(half);
                Point at = new Point(anchor.x() + middle.x, anchor.y() + middle.y, anchor.z() + middle.z);
                assertEquals(9.4, at.distance(hoop.at()), 0.01, "on the circle");
                assertEquals(50, at.x(), 0.01, "in the plane it stands in");
                Vector3f along = b.turn().transform(new Vector3f(1, 0, 0));
                double out = along.x * (at.x() - 50) + along.y * (at.y() - 80) + along.z * (at.z() + 20);
                assertEquals(0, out, 0.01, "along the circle");
            }
        }
        double whole = RingWay.bars(hoop, anchor, true, 1).stream().mapToDouble(b -> b.size().x).sum();
        double dashed = RingWay.bars(hoop, anchor, false, 1).stream().mapToDouble(b -> b.size().x).sum();
        assertTrue(whole > 2 * Math.PI * 9.4 && dashed < 0.6 * 2 * Math.PI * 9.4, "next is whole, the one after dashed");
    }

    @Test
    void aHandBuiltTargetFacesTheFlightThroughIt() {
        Course c = new Course("old_loop", TrialKind.ELYTRA, "Old Loop", Tier.EASY, "games",
                new Course.Spot(0, 100, 0, 0, 0), List.of(new Course.Mark(0, 90, 60, 4), new Course.Mark(60, 80, 120, 4)),
                new Course.Mark(120, 70, 120, 5), null, null, true, false, 1);
        List<RingWay.Hoop> h = RingWay.hoops(c);
        assertEquals(22.5, h.get(0).yaw(), 0.01, "half way between south and south-east");
        assertEquals(67.5, h.get(1).yaw(), 0.01);
        assertEquals(90, h.get(2).yaw(), 0.01, "the last: the way in");
        assertTrue(h.get(0).radius() > 4, "outside the mark");
        assertEquals(0, RingWay.freeYaw(EYE, EYE, null), "marks on one spot: no fuss");
    }

    // ---- the arrow ------------------------------------------------------------------------------

    @Test
    void theSightIsTheFlyersOwn() {
        // looking south (+z): west (-x) is on the right
        RingWay.Sight s = RingWay.sight(EYE, 0, 0, new Point(-10, 105, 20));
        assertEquals(10, s.right(), 1e-9);
        assertEquals(5, s.up(), 1e-9);
        assertEquals(20, s.ahead(), 1e-9);
        assertTrue(s.turn() > 0 && s.climb() > 0, "turn right, look up");
        // looking 45 down, straight at something as far below as it is ahead
        RingWay.Sight d = RingWay.sight(EYE, 90, 45, new Point(-30, 70, 0));
        assertEquals(0, d.right(), 1e-9);
        assertEquals(0, d.up(), 1e-9);
        assertEquals(Math.hypot(30, 30), d.ahead(), 1e-9);
        assertEquals(0, d.climb(), 1e-9);
        assertTrue(d.within(RingWay.SEEN));
    }

    @Test
    void theArrowPointsTheWayToSteerWhateverWayTheyLook() {
        for (int yaw = -180; yaw < 180; yaw += 15) {
            assertEquals("→", word(yaw, 0, yaw + 100, 0), "right: " + yaw);
            assertEquals("←", word(yaw, 0, yaw - 100, 0), "left: " + yaw);
            assertEquals("↑", word(yaw, 30, yaw, 40), "up");
            assertEquals("↓", word(yaw, -30, yaw, -45), "down");
            assertEquals("→", word(yaw, 0, yaw + 170, 5), "behind: the shorter way round");
            assertEquals("←", word(yaw, 0, yaw - 170, 5));
        }
    }

    /** The one thing that matters: whoever turns the way it points, from any look at all, soon has the ring before them. */
    @Test
    void whoeverFollowsTheArrowComesToSeeTheRing() {
        for (int yaw = 0; yaw < 360; yaw += 20) {
            for (int pitch = -80; pitch <= 80; pitch += 20) {
                for (int height = -60; height <= 60; height += 30) {
                    double y = yaw;
                    double p = pitch;
                    int side = 0;
                    int steps = 0;
                    Point ring = toward(130, height, 90);
                    while (true) {
                        RingWay.Sight s = RingWay.sight(EYE, (float) y, (float) p, ring);
                        if (s.within(RingWay.SEEN)) {
                            break;
                        }
                        double steer = RingWay.steer(s, side);
                        side = RingWay.side(steer);
                        y += 6 * Math.cos(Math.toRadians(steer));
                        p = Math.max(-90, Math.min(90, p - 6 * Math.sin(Math.toRadians(steer))));
                        assertTrue(++steps <= 60, "from " + yaw + "/" + pitch + " to a ring at " + height + ": lost");
                    }
                }
            }
        }
    }

    /** The arrow's word for a ring toward ({@code to}, {@code height} degrees up) from a look along yaw and pitch. */
    private static String word(double yaw, double pitch, double to, double height) {
        return RingWay.word(RingWay.steer(RingWay.sight(EYE, (float) yaw, (float) pitch, toward(to, height, 90)), 0));
    }

    private static Point toward(double yaw, double height, double far) {
        double y = Math.toRadians(yaw);
        double h = Math.toRadians(height);
        return new Point(EYE.x() - Math.sin(y) * Math.cos(h) * far, EYE.y() + Math.sin(h) * far,
                EYE.z() + Math.cos(y) * Math.cos(h) * far);
    }

    @Test
    void aFlyerWhoTurnsRoundAsTheArrowSaysNeverSeesItFlip() {
        for (int start : new int[]{-179, -165, 165, 179}) {
            double off = start; // the ring is this far round to the right
            int side = start < 0 ? 1 : -1; // the arrow already pointed the longer way: it stays
            int first = side;
            for (int i = 0; i < 60; i++) {
                RingWay.Sight s = RingWay.sight(EYE, 0, 0, toward(off, 0, 90));
                if (s.within(RingWay.SEEN)) {
                    break;
                }
                side = RingWay.side(RingWay.steer(s, side));
                assertEquals(first, side, "from " + start + " at " + off);
                off = Math.IEEEremainder(off - 9 * side, 360); // they turn the way it points
            }
            assertTrue(Math.abs(off) < 45, "and come round to it: " + off);
        }
    }

    // ---- flown past ---------------------------------------------------------------------------------

    @Test
    void aRingFlownPastIsMissedOnceAndCountsAfreshOnceTheyTurnBack() {
        RingWay.Miss m = new RingWay.Miss();
        int missed = 0;
        for (double d = 100; d >= 12; d -= 1.5) {
            assertFalse(m.at(d, false), "flying at it");
        }
        for (double d = 12; d <= 80; d += 1.5) {
            missed += m.at(d, true) ? 1 : 0;
        }
        assertEquals(1, missed, "said once");
        assertTrue(m.missed());
        for (double d = 80; d >= 10; d -= 1.5) {
            assertFalse(m.at(d, false));
        }
        assertFalse(m.missed(), "they turned back");
        for (double d = 10; d <= 40; d += 1.5) {
            missed += m.at(d, true) ? 1 : 0;
        }
        assertEquals(2, missed, "past it again: said again");
        m.reset();
        assertFalse(m.missed(), "put back at the last ring: afresh");
    }

    @Test
    void theWrongWayIsAMissTooButAWideTurnIsNot() {
        RingWay.Miss m = new RingWay.Miss();
        for (double d = 100; d < 135; d += 1.5) {
            assertFalse(m.at(d, true), "a wide turn off the last ring");
        }
        boolean said = false;
        for (double d = 135; d < 160; d += 1.5) {
            said |= m.at(d, true);
        }
        assertTrue(said, "on and on the wrong way");
        RingWay.Miss hover = new RingWay.Miss();
        hover.at(20, false);
        assertFalse(hover.at(50, false), "moved there by a reset, not flying away");
    }
}
