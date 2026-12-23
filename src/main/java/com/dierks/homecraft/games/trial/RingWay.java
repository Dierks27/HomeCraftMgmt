package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.gen.rings.RingShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a flyer has to go next, as plain numbers ({@link RingGuide} shows it): how a ring stands and the bars of
 * light round it, whether it is on the flyer's screen, which way the arrow before their eyes points, and whether they
 * flew past it. No Bukkit, so every rule here is tested.
 */
final class RingWay {

    /** Bars round the next ring, touching one another: a bright hoop. */
    static final int NEXT_BARS = 20;
    /** Bars round the ring after it, thin and with gaps: a dashed one. */
    static final int AFTER_BARS = 12;
    static final double NEXT_THICK = 1.2;
    static final double AFTER_THICK = 0.9;
    /** How much of its share of the circle a bar of the ring after next fills. */
    static final double AFTER_FILL = 0.5;
    /** A Sky Rings frame's blocks reach this far past the checkpoint's radius: the light goes just outside them. */
    static final double FRAME = 2.4;
    /** A hand-built mark's light stands this far outside its sphere. */
    static final double PLAIN = 0.6;

    /**
     * The edge of "on the screen", as how far a ring is to the side and up over how far it is ahead: inside the first
     * pair the arrow goes, outside the second it comes. Vanilla's 70 degree view reaches 0.7 up and down and about
     * 1.2 to the sides.
     */
    static final double[] SEEN = {0.75, 0.42};
    static final double[] LOST = {0.95, 0.55};
    /** Behind the flyer further round than this, the arrow keeps the side it had: it never flips on the way round. */
    static final double KEEP_SIDE = 150;
    /** The arrow's oval round the middle of the screen, in blocks at {@link #AHEAD}. */
    static final float OVAL_X = 1.15f;
    static final float OVAL_Y = 0.85f;
    /** The arrow is this far before the eyes. */
    static final float AHEAD = 3f;

    /** A flight that came this near a ring and then leaves it by {@link #PAST} flew past it... */
    static final double NEAR = 45;
    static final double PAST = 15;
    /** ...and one that never came near is going the wrong way after this many blocks away from it. */
    static final double AWAY = 40;
    /** Coming back this much after a miss, the next approach counts afresh. */
    static final double BACK = 15;

    private RingWay() {
    }

    /** A target as a circle: its middle, the radius its light stands at, and the way it faces (0 = along z). */
    record Hoop(Point at, double radius, float yaw) {
    }

    /**
     * One bar of light: a unit block's place (from {@code anchor}), turn and size.
     */
    record Bar(Vector3f place, Quaternionf turn, Vector3f size) {
    }

    /** Every target of {@code course}, in order, as a {@link Hoop}. */
    static List<Hoop> hoops(Course course) {
        List<Course.Mark> marks = course.targets();
        List<Hoop> out = new ArrayList<>(marks.size());
        boolean blocks = course.elytra() != null || course.gen() != null; // Sky Rings: square to x or z
        for (int i = 0; i < marks.size(); i++) {
            Point here = marks.get(i).center();
            Point from = i == 0 ? course.start().point() : marks.get(i - 1).center();
            Point to = i + 1 < marks.size() ? marks.get(i + 1).center() : null;
            out.add(new Hoop(here, marks.get(i).radius() + (blocks ? FRAME : PLAIN),
                    blocks ? squareYaw(from, here, to) : freeYaw(from, here, to)));
        }
        return out;
    }

    /**
     * How a Sky Rings ring stands: facing the axis nearer the flight into it, as {@code RingsPlanner} laid it; into a
     * diagonal's ring, the axis the course goes on along.
     */
    static float squareYaw(Point from, Point here, Point to) {
        double hx = here.x() - from.x();
        double hz = here.z() - from.z();
        double off = RingShape.offNormal(hx, hz, RingShape.Normal.Z);
        if (to != null && Math.abs(off - 45) < 3) { // block centres are whole blocks: a diagonal is a degree or two off
            hx = to.x() - here.x();
            hz = to.z() - here.z();
        }
        return RingShape.normalFor(hx, hz) == RingShape.Normal.X ? 90f : 0f;
    }

    /** How a hand-built target's light stands: square to half way between the flight in and the flight out. */
    static float freeYaw(Point from, Point here, Point to) {
        double[] in = flat(from, here);
        double[] on = to == null ? in : flat(here, to);
        double x = in[0] + on[0];
        double z = in[1] + on[1];
        if (Math.hypot(x, z) < 1e-6) {
            x = in[0];
            z = in[1];
        }
        return Math.hypot(x, z) < 1e-6 ? 0f : (float) Math.toDegrees(Math.atan2(x, z));
    }

    private static double[] flat(Point a, Point b) {
        double x = b.x() - a.x();
        double z = b.z() - a.z();
        double d = Math.hypot(x, z);
        return d < 1e-6 ? new double[]{0, 0} : new double[]{x / d, z / d};
    }

    /** The bars of {@code hoop}'s light seen from {@code anchor}, {@code grow} times as wide. */
    static List<Bar> bars(Hoop hoop, Point anchor, boolean next, double grow) {
        int n = next ? NEXT_BARS : AFTER_BARS;
        double thick = next ? NEXT_THICK : AFTER_THICK;
        double r = hoop.radius() * grow;
        double share = 2 * r * Math.tan(Math.PI / n);
        float length = (float) (next ? share + thick * 0.3 : share * AFTER_FILL);
        Vector3f size = new Vector3f(length, (float) thick, (float) thick);
        Quaternionf stand = new Quaternionf().rotateY((float) Math.toRadians(hoop.yaw()));
        List<Bar> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * (i + 0.5) / n;
            Quaternionf turn = new Quaternionf(stand).rotateZ((float) (a + Math.PI / 2));
            Vector3f middle = stand.transform(new Vector3f((float) (r * Math.cos(a)), (float) (r * Math.sin(a)), 0));
            Vector3f half = turn.transform(new Vector3f(size).mul(0.5f)); // a block turns round its corner
            Vector3f place = new Vector3f((float) (hoop.at().x() - anchor.x()), (float) (hoop.at().y() - anchor.y()),
                    (float) (hoop.at().z() - anchor.z())).add(middle).sub(half);
            out.add(new Bar(place, turn, new Vector3f(size)));
        }
        return out;
    }

    // ---- what is before the eyes ------------------------------------------------------------------

    /**
     * Where a target is from a flyer's eyes: {@code right}, {@code up} and {@code ahead} in their own view, in blocks,
     * and how far they would have to turn ({@code turn}, right is +) and look up ({@code climb}), in degrees.
     */
    record Sight(double right, double up, double ahead, double turn, double climb) {

        /** Whether it is inside {@code edge} of the screen. */
        boolean within(double[] edge) {
            return ahead > 0 && Math.abs(right) <= edge[0] * ahead && Math.abs(up) <= edge[1] * ahead;
        }
    }

    /** {@code target} from {@code eye} looking along {@code yaw} and {@code pitch} (Minecraft's: down is +). */
    static Sight sight(Point eye, float yaw, float pitch, Point target) {
        double dx = target.x() - eye.x();
        double dy = target.y() - eye.y();
        double dz = target.z() - eye.z();
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        double flat = -dx * Math.sin(y) + dz * Math.cos(y);
        double right = -dx * Math.cos(y) - dz * Math.sin(y);
        double ahead = flat * Math.cos(p) - dy * Math.sin(p);
        double up = flat * Math.sin(p) + dy * Math.cos(p);
        double across = Math.hypot(dx, dz);
        double turn = across < 1e-6 ? 0 : Math.toDegrees(Math.atan2(right, flat));
        double climb = Math.toDegrees(Math.atan2(dy, across)) + pitch;
        return new Sight(right, up, ahead, turn, climb);
    }

    /**
     * The way to steer on the screen, in degrees (0 = right, 90 = up): straight at it while it is in front, and round
     * the shorter way when it is behind. {@code side} is the side the arrow last had (1 right, -1 left, 0 none).
     */
    static double steer(Sight s, int side) {
        if (s.ahead() > 0.2 * Math.hypot(s.right(), s.up())) {
            return Math.toDegrees(Math.atan2(s.up(), s.right()));
        }
        double turn = Math.max(Math.abs(s.turn()), 1);
        int to = Math.abs(s.turn()) > KEEP_SIDE && side != 0 ? side : s.turn() < 0 ? -1 : 1;
        return Math.toDegrees(Math.atan2(s.climb(), to * turn));
    }

    /** The side of {@link #steer}'s answer: 1 right, -1 left. */
    static int side(double steer) {
        return Math.cos(Math.toRadians(steer)) < 0 ? -1 : 1;
    }

    /** The arrow for {@code steer} as one of eight ("→"), for a player whose client draws no displays. */
    static String word(double steer) {
        String[] eight = {"→", "↗", "↑", "↖", "←", "↙", "↓", "↘"};
        return eight[Math.floorMod((int) Math.round(steer / 45), 8)];
    }

    // ---- flown past ---------------------------------------------------------------------------------

    /** Whether a flyer flew past the ring they are after, from how far it is each tick. */
    static final class Miss {
        private double closest = Double.MAX_VALUE;
        private double farthest;
        private boolean missed;

        /** A new ring, or put back at the last one. */
        void reset() {
            closest = Double.MAX_VALUE;
            missed = false;
        }

        /** A miss that isn't over: they haven't turned back yet. */
        boolean missed() {
            return missed;
        }

        /** The ring is {@code distance} away now, flying away from it or not: whether they just missed it. */
        boolean at(double distance, boolean away) {
            if (missed) {
                farthest = Math.max(farthest, distance);
                if (!away && distance < farthest - BACK) {
                    missed = false;
                    closest = distance;
                }
                return false;
            }
            closest = Math.min(closest, distance);
            if (away && distance > closest + (closest < NEAR ? PAST : AWAY)) {
                missed = true;
                farthest = distance;
                return true;
            }
            return false;
        }
    }
}
