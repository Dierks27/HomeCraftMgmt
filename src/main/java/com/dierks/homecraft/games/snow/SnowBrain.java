package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Team;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * One Snowball Fight helper's mind (0.68.0; pure: positions come in as numbers, a throw goes out as numbers): where it
 * stands, where it is running to, whether it is crouched, and when and at whom it throws, a tick at a time, by its
 * skill level's numbers ({@link SnowSkill}). The live game draws its body where this says and throws the snowballs it
 * asks for ({@link SnowNpcs}); the tests play whole rounds with it.
 *
 * <p>Every level: run to a fort on its side, crouch behind it a moment, stand up and throw a few times with a duck
 * between, then run to another fort. Normal and Hard also throw on the run. Hard steps out of the way of a snowball
 * coming at it (not every time), leads a moving target and throws harder.
 */
public final class SnowBrain {

    /** A helper waits this long after Go before its first throw, so everyone has a moment to look round. */
    public static final long FIRST_THROW_MS = 1_200;
    /** A snowball passing this near (blocks, along the ground) within this many ticks is one to dodge. */
    public static final double DODGE_NEAR = 1.0;
    public static final int DODGE_TICKS = 14;
    /** A dodge: this far to the side, for at most this long, at this many times its run. */
    public static final double DODGE_STEP = 1.7;
    public static final long DODGE_MS = 500;
    public static final double DODGE_HASTE = 1.5;
    /** Where the snowball leaves: this far in front of the body, this high over its feet. */
    public static final double HAND_OUT = 0.6;
    public static final double HAND_UP = 1.5;

    /**
     * Someone a helper may throw at.
     *
     * @param y      their feet
     * @param height how tall they are now
     * @param vx     how far they move a tick along x ({@code vz}: along z)
     * @param frosty whether they were hit a moment ago (a snowball that reaches them now is a puff and no point)
     */
    public record Foe(UUID id, boolean npc, boolean little, int score, double x, double y, double z, double height,
                      double vx, double vz, boolean frosty) {

        /** Someone who was not just hit. */
        public Foe(UUID id, boolean npc, boolean little, int score, double x, double y, double z, double height,
                   double vx, double vz) {
            this(id, npc, little, score, x, y, z, height, vx, vz, false);
        }
    }

    /** A snowball in the air that could hit this helper: where it is and how it moves a tick. */
    public record Ball(Object id, double x, double y, double z, double vx, double vy, double vz) {
    }

    /** A throw: at whom, from where, and how fast. */
    public record Throw(UUID at, double fx, double fy, double fz, SnowAim.Vec v) {
    }

    private final UUID id;
    private final Team team;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private SnowArena.Spot to;
    private long crouchUntil;
    private long nextThrow;
    private int throwsHere;
    private double[] dodgeTo;
    private long dodgeUntil;
    private final Set<Object> noticed = new HashSet<>();
    private UUID last;
    private boolean crouched;
    private int dodges;

    public SnowBrain(UUID id, Team team, SnowArena.Spot at) {
        this.id = id;
        this.team = team;
        this.x = at.x();
        this.y = at.y();
        this.z = at.z();
        this.yaw = at.yaw();
    }

    public UUID id() {
        return id;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public float yaw() {
        return yaw;
    }

    /** Whether it is crouched behind a fort now. */
    public boolean crouched() {
        return crouched;
    }

    /** Whether it is on its way somewhere. */
    public boolean running() {
        return to != null || dodgeTo != null;
    }

    /** How many times it has stepped out of a snowball's way. */
    public int dodges() {
        return dodges;
    }

    /** The throwing starts: its first throw in a moment, and off to a fort. */
    public void start(long now, SnowArena a, List<SnowBrain> all, RandomGenerator rng) {
        nextThrow = now + FIRST_THROW_MS + rng.nextLong(1_500);
        throwsHere = 0;
        to = cover(a, all, rng);
    }

    /** It was hit: it ducks a moment longer (when it is behind a fort). */
    public void hit(long now) {
        if (to == null) {
            crouchUntil = Math.max(crouchUntil, now + 600);
        }
    }

    /** The round is over: it stays where it is. */
    public void stop() {
        to = null;
        dodgeTo = null;
        crouched = false;
    }

    /**
     * One tick of the throwing: a dodge, a run, a crouch, or a throw (returned; {@code null}: none).
     *
     * @param foes  everyone it may throw at now (never itself or its own side)
     * @param balls the snowballs in the air that are not its own side's
     * @param top   the round's best score
     * @param all   every helper's mind, itself among them (no two take one fort)
     */
    public Throw tick(long now, SnowSkill k, SnowballSettings s, SnowArena a, List<Foe> foes, List<Ball> balls, int top,
                      List<SnowBrain> all, RandomGenerator rng) {
        crouched = false;
        if (k.dodge() > 0) {
            look(now, k, a, balls, rng);
        }
        if (dodgeTo != null) {
            double dx = dodgeTo[0] - x;
            double dz = dodgeTo[1] - z;
            double d = Math.hypot(dx, dz);
            double step = k.step() * DODGE_HASTE;
            if (now >= dodgeUntil || d <= step) {
                if (d <= step) {
                    x = dodgeTo[0];
                    z = dodgeTo[1];
                }
                dodgeTo = null;
                if (to == null) {
                    to = cover(a, all, rng); // out from behind its fort: to one again
                }
            } else {
                x += dx / d * step;
                z += dz / d * step;
            }
            return null;
        }
        if (to != null) {
            double dx = to.x() - x;
            double dz = to.z() - z;
            double d = Math.hypot(dx, dz);
            if (d <= k.step()) {
                x = to.x();
                z = to.z();
                yaw = to.yaw();
                to = null;
                crouchUntil = now + k.crouchArrive() + rng.nextLong(Math.max(1, k.crouchArriveMore()));
                throwsHere = k.throwsLow() + rng.nextInt(Math.max(1, k.throwsHigh() - k.throwsLow() + 1));
                return null;
            }
            x += dx / d * k.step();
            z += dz / d * k.step();
            yaw = SnowArena.yawTo(x, z, to.x(), to.z());
            if (k.onTheRun() && now >= nextThrow) {
                Throw out = throwOne(k, s, a, foes, top, rng);
                nextThrow = now + k.nextGap(rng.nextDouble());
                return out;
            }
            return null;
        }
        if (now < crouchUntil) {
            crouched = true;
            return null;
        }
        if (now >= nextThrow) {
            Throw out = throwOne(k, s, a, foes, top, rng);
            nextThrow = now + k.nextGap(rng.nextDouble());
            throwsHere--;
            if (throwsHere <= 0) {
                to = cover(a, all, rng);
            } else {
                crouchUntil = now + k.crouchBetween() + rng.nextLong(Math.max(1, k.crouchBetweenMore()));
            }
            return out;
        }
        return null;
    }

    /** A snowball coming at it that it has not thought about yet: it steps out of its way, {@code dodge} of the time. */
    private void look(long now, SnowSkill k, SnowArena a, List<Ball> balls, RandomGenerator rng) {
        Set<Object> seen = new HashSet<>();
        for (Ball b : balls) {
            seen.add(b.id());
            if (noticed.contains(b.id()) || !SnowAim.coming(b.x(), b.y(), b.z(), b.vx(), b.vy(), b.vz(), x, y, z,
                    DODGE_NEAR, DODGE_TICKS)) {
                continue;
            }
            noticed.add(b.id());
            if (dodgeTo != null || rng.nextDouble() >= k.dodge()) {
                continue;
            }
            // to the side of the snowball's line, the side it is already on
            double flat = Math.hypot(b.vx(), b.vz());
            if (flat < 1e-6) {
                continue;
            }
            double px = -b.vz() / flat;
            double pz = b.vx() / flat;
            double side = (x - b.x()) * px + (z - b.z()) * pz >= 0 ? 1 : -1;
            double tx = x + px * side * DODGE_STEP;
            double tz = z + pz * side * DODGE_STEP;
            if (!a.inside(tx, tz, -0.5)) {
                tx = x - px * side * DODGE_STEP; // the square's edge: the other way
                tz = z - pz * side * DODGE_STEP;
            }
            if (!a.inside(tx, tz, 0)) {
                continue;
            }
            dodgeTo = new double[] {tx, tz};
            dodgeUntil = now + DODGE_MS;
            dodges++;
        }
        noticed.retainAll(seen);
    }

    /** Whether a fort stands between a hand at {@code (fx, fy, fz)} and {@code (tx, ty, tz)}. */
    public static boolean blocked(SnowArena a, double fx, double fy, double fz, double tx, double ty, double tz) {
        for (SnowArena.Box f : a.forts()) {
            double t = f.crossedAt(fx, fy, fz, tx, ty, tz);
            if (t >= 0 && t <= 1) {
                return true;
            }
        }
        return false;
    }

    /** One throw: someone picked by the level's weights, aimed well or missed on purpose; {@code null}: nobody to throw at. */
    private Throw throwOne(SnowSkill k, SnowballSettings s, SnowArena a, List<Foe> foes, int top, RandomGenerator rng) {
        if (foes.isEmpty()) {
            return null;
        }
        double hy = y + HAND_UP;
        double[] weights = new double[foes.size()];
        List<SnowAim.Target> targets = new ArrayList<>();
        for (int i = 0; i < foes.size(); i++) {
            Foe f = foes.get(i);
            SnowSkill kk = f.little() && !f.npc() ? k.forLittle(s) : k;
            double cy = f.y() + f.height() * 0.55;
            SnowAim.Target t = new SnowAim.Target(f.id(), f.npc(), f.little(), f.score(),
                    Math.hypot(f.x() - x, f.z() - z));
            targets.add(t);
            boolean open = kk.openBias() == 1.0 || !blocked(a, x, hy, z, f.x(), cy, f.z());
            weights[i] = SnowAim.weight(t, top, kk, open, f.id().equals(last)) * (f.frosty() ? kk.frosty() : 1.0);
        }
        int i = SnowAim.pick(weights, rng.nextDouble());
        if (i < 0) {
            return null;
        }
        Foe f = foes.get(i);
        SnowSkill kk = f.little() && !f.npc() ? k.forLittle(s) : k;
        double cx = f.x();
        double cy = f.y() + f.height() * 0.55;
        double cz = f.z();
        if (kk.lead()) {
            SnowAim.Vec at = SnowAim.lead(cx - x, cy - hy, cz - z, f.vx(), f.vz(), kk.ballSpeed());
            cx = x + at.x();
            cz = z + at.z();
        }
        double dx = cx - x;
        double dz = cz - z;
        double flat = Math.max(0.01, Math.hypot(dx, dz));
        double off = SnowAim.miss(kk, targets.get(i), rng.nextDouble(), rng.nextDouble(), rng.nextDouble());
        // the miss goes to the side, across the line of the throw
        double tx = cx + (-dz / flat) * off;
        double tz = cz + (dx / flat) * off;
        yaw = SnowArena.yawTo(x, z, cx, cz);
        double fx = x + dx / flat * HAND_OUT;
        double fz = z + dz / flat * HAND_OUT;
        last = f.id();
        return new Throw(f.id(), fx, hy, fz, SnowAim.velocity(tx - fx, cy - hy, tz - fz, kk.ballSpeed()));
    }

    /** A place to hide next: behind a fort on its side, not where another helper is or is going. */
    private SnowArena.Spot cover(SnowArena a, List<SnowBrain> all, RandomGenerator rng) {
        List<SnowArena.Spot> spots = new ArrayList<>(a.covers(team));
        spots.removeIf(p -> Math.hypot(p.x() - x, p.z() - z) < 1.0);
        for (SnowBrain o : all) {
            if (o == this) {
                continue;
            }
            spots.removeIf(p -> Math.hypot(p.x() - o.x, p.z() - o.z) < 1.2
                    || (o.to != null && Math.hypot(p.x() - o.to.x(), p.z() - o.to.z()) < 1.2));
        }
        if (spots.isEmpty()) {
            return null;
        }
        return spots.get(rng.nextInt(spots.size()));
    }
}
