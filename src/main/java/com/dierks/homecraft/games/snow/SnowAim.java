package com.dierks.homecraft.games.snow;

import java.util.List;
import java.util.UUID;

/**
 * How snowballs fly and who they are thrown at (0.62.0). Pure: positions come in as numbers.
 *
 * <ul>
 *   <li><b>The arc</b> ({@link #velocity}): a snowball moves by its speed each tick, then loses 1 in 100 of it and
 *   falls by 0.03 a tick. The throw that lands on a spot is worked out from that, so an NPC helper's good throw
 *   really arrives, and a child's throw that the aim help takes ({@link #helped}) lands where she meant it.</li>
 *   <li><b>A helper's throws</b> ({@link #nextGap}, {@link #pick}, {@link #miss}): one every few seconds, never on a
 *   beat; aimed at the other helpers as much as at people, at a player who is behind less than at one who is
 *   ahead, and least at a little one; and missed on purpose more often than not.</li>
 * </ul>
 */
public final class SnowAim {

    /** A snowball's fall each tick, and what is left of its speed after each tick. */
    public static final double GRAVITY = 0.03;
    public static final double DRAG = 0.99;
    /** How fast a player's snowball leaves the hand (the game's own throw), and a helper's. */
    public static final double PLAYER_SPEED = 1.5;
    public static final double NPC_SPEED = 1.1;
    /** The aim help reaches no further than this. */
    public static final double HELP_RANGE = 24.0;

    /** A direction or a speed in blocks a tick. */
    public record Vec(double x, double y, double z) {

        public double length() {
            return Math.sqrt(x * x + y * y + z * z);
        }
    }

    /** Someone a helper may throw at: where they are, how far, and what the gentleness needs to know. */
    public record Target(UUID id, boolean npc, boolean little, int score, double distance) {
    }

    private SnowAim() {
    }

    // ---- the arc -------------------------------------------------------------------------------------------------

    /**
     * The throw from the hand to a spot {@code dx, dy, dz} away, moving {@code speed} blocks a tick along the ground
     * at first (less for a long throw that must go up more); a far spot gets a faster throw so it lands in under three
     * seconds.
     */
    public static Vec velocity(double dx, double dy, double dz, double speed) {
        double flat = Math.hypot(dx, dz);
        if (flat < 1e-6) {
            return new Vec(0, dy >= 0 ? speed : -speed, 0);
        }
        double h = Math.max(0.3, speed);
        double ticks = ticksFor(flat, h);
        while (Double.isNaN(ticks) || ticks > 60) {
            h *= 1.15; // too far for this speed along the ground: throw harder
            ticks = ticksFor(flat, h);
        }
        double s = sum(ticks);
        double vy = (dy + GRAVITY * (ticks - s) / (1 - DRAG)) / s;
        return new Vec(dx / flat * h, vy, dz / flat * h);
    }

    /** The ticks a throw moving {@code h} along the ground takes to go {@code flat} (NaN: it never gets there). */
    static double ticksFor(double flat, double h) {
        double reach = h / (1 - DRAG); // as far as it ever goes
        if (flat >= reach) {
            return Double.NaN;
        }
        // h * (1 - DRAG^n) / (1 - DRAG) = flat
        return Math.log(1 - flat * (1 - DRAG) / h) / Math.log(DRAG);
    }

    /** {@code 1 + DRAG + DRAG^2 + ...}, {@code n} of them (n may be a fraction). */
    static double sum(double n) {
        return (1 - Math.pow(DRAG, n)) / (1 - DRAG);
    }

    /**
     * Where a throw is after {@code ticks} ticks, by the same rule the game's snowballs follow: it moves, then slows
     * and falls (for the tests, and for an admin's check).
     */
    public static Vec after(Vec v, int ticks) {
        double x = 0;
        double y = 0;
        double z = 0;
        double vx = v.x();
        double vy = v.y();
        double vz = v.z();
        for (int t = 0; t < ticks; t++) {
            x += vx;
            y += vy;
            z += vz;
            vx *= DRAG;
            vy = vy * DRAG - GRAVITY;
            vz *= DRAG;
        }
        return new Vec(x, y, z);
    }

    // ---- a child's throw -----------------------------------------------------------------------------------------

    /**
     * The aim help: the one of {@code spots} (each {@code {x, y, z}}, relative to the eye) nearest to where the eye
     * looks ({@code look}, any length), within {@code degrees} and {@link #HELP_RANGE}; or -1 for none. Nearer in angle
     * wins; on a tie, nearer.
     */
    public static int helped(Vec look, List<double[]> spots, double degrees) {
        if (look == null || spots == null || degrees <= 0) {
            return -1;
        }
        double ll = look.length();
        if (ll < 1e-9) {
            return -1;
        }
        double cosMax = Math.cos(Math.toRadians(degrees));
        int best = -1;
        double bestCos = -2;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < spots.size(); i++) {
            double[] s = spots.get(i);
            double d = Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]);
            if (d < 1e-6 || d > HELP_RANGE) {
                continue;
            }
            double cos = (s[0] * look.x() + s[1] * look.y() + s[2] * look.z()) / (d * ll);
            if (cos < cosMax) {
                continue;
            }
            if (cos > bestCos + 1e-9 || (Math.abs(cos - bestCos) <= 1e-9 && d < bestDist)) {
                best = i;
                bestCos = cos;
                bestDist = d;
            }
        }
        return best;
    }

    // ---- a helper's throws ---------------------------------------------------------------------------------------

    /** The wait before a helper's next throw: about {@code seconds}, between 0.6 and 1.4 of it ({@code r} in [0, 1)). */
    public static long nextGap(double seconds, double r) {
        double f = 0.6 + 0.8 * Math.max(0.0, Math.min(1.0, r));
        return Math.round(seconds * 1000.0 * f);
    }

    /**
     * How much a helper wants to throw at {@code t}, against the round's best score {@code top}: a helper or a far
     * target a little less; with {@code gentle}, a player less, and a player behind the leader less again; a little one
     * least of all.
     */
    public static double weight(Target t, int top, boolean gentle) {
        double w = 1.0;
        if (t.distance() > 16) {
            w *= 0.4;
        }
        if (t.npc()) {
            return w;
        }
        if (gentle) {
            w *= 0.7;
            double ahead = (t.score() + 1.0) / (Math.max(0, top) + 1.0); // 1 for the leader, small for one behind
            w *= 0.4 + 0.6 * Math.min(1.0, ahead);
        }
        if (t.little()) {
            w *= 0.35;
        }
        return w;
    }

    /** The target a helper throws at ({@code r} in [0, 1) picks by weight), or -1 when there is none. */
    public static int pick(List<Target> targets, int top, boolean gentle, double r) {
        if (targets == null || targets.isEmpty()) {
            return -1;
        }
        double total = 0;
        for (Target t : targets) {
            total += weight(t, top, gentle);
        }
        if (total <= 0) {
            return -1;
        }
        double at = Math.max(0.0, Math.min(0.999999, r)) * total;
        for (int i = 0; i < targets.size(); i++) {
            at -= weight(targets.get(i), top, gentle);
            if (at < 0) {
                return i;
            }
        }
        return targets.size() - 1;
    }

    /**
     * How often (out of 100) a helper's throw at {@code t} is aimed well: {@code accuracy}, less at a player when
     * gentle, much less at a little one.
     */
    public static double aimedChance(int accuracy, Target t, boolean gentle) {
        double a = Math.max(0, Math.min(100, accuracy));
        if (t == null || t.npc()) {
            return a;
        }
        if (gentle) {
            a *= 0.75;
        }
        if (t.little()) {
            a *= 0.4;
        }
        return a;
    }

    /**
     * How far to the side of {@code t} a helper's throw lands (blocks; the sign is the side): a small wobble for an
     * aimed one, a clear miss (1.3 to 2.8 blocks) otherwise. {@code r1} decides which, {@code r2} how far, {@code r3}
     * the side; each in [0, 1).
     */
    public static double miss(int accuracy, Target t, boolean gentle, double r1, double r2, double r3) {
        boolean aimed = r1 * 100.0 < aimedChance(accuracy, t, gentle);
        double off = aimed ? 0.25 * r2 : 1.3 + 1.5 * r2;
        return r3 < 0.5 ? -off : off;
    }
}
