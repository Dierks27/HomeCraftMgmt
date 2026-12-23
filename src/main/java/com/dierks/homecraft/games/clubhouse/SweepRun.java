package com.dierks.homecraft.games.clubhouse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A Normal or Hard NPC seeker on its feet (0.68.0; pure): where it is and which way it faces, a tick at a time, walking
 * the walk grid to wherever {@link SweepSeeker} sends it, looking as it goes and looking about when it gets there, and
 * (Hard) stopping to turn to a sound. The live game draws its body where this says and asks the real world who it can
 * see; the tests run this same class over the plan's own blocks.
 */
final class SweepRun {

    /** How often (ticks) it takes in what is in front of it while it walks. */
    static final int SEE_EVERY = 4;
    /** How long it stands and turns to a sound it heard (ticks). */
    static final int LISTEN_TICKS = 16;
    /**
     * After it stopped for a sound it doesn't stop for another for this long (ticks): it still turns its search there
     * ({@link SweepSeeker#heard}), but someone pacing behind a wall can't keep it standing.
     */
    static final int CALM_TICKS = 100;

    /** How long it looks in once it has lifted a curtain (ticks). */
    static final int PEEP = 12;

    /** What a tick did, for the live game's sounds. */
    enum Did {
        NOTHING, ARRIVED, HEARD,
        /** Plan 20: it lifts the curtain it stands before ({@link SweepRun#lifted}). */
        LIFTED
    }

    /** A hider still hidden, as the looker's ears have it: where, and whether they creep. */
    record Hider(WalkGrid.Point at, boolean sneaking) {
    }

    private final LookerBrain brain;
    private final HideCovers covers;
    private final RegularWays ways;
    private final double perTick;
    private final double hearing;
    private final Map<UUID, WalkGrid.Point> last = new HashMap<>();
    private WalkGrid.Point at;
    private float yaw;
    private RegularWalk walk;
    private WalkGrid.Cell target;
    private int look;
    private float lookFrom;
    private int listen;
    private int calm;
    private WalkGrid.Point heardAt;
    private int heardTimes;
    /** The place whose curtain it stands before, thinking; then lifts; the last one it lifted, while it goes in there. */
    private HidePlace before;
    private HidePlace lifted;
    private int think;
    private boolean peeping;

    /** The place whose curtain it lifted last ({@link Did#LIFTED}). */
    HidePlace lifted() {
        return lifted;
    }

    /**
     * @param covers  what is closed in the house now: it lifts a curtain before it goes in, or sees in from before it
     * @param speed   its pace, blocks a second (never over {@link HideRules#SWEEP_MAX})
     * @param hearing how near it hears a hider who walks (0: never)
     */
    SweepRun(LookerBrain brain, HideCovers covers, RegularWays ways, WalkGrid.Point at, float yaw, double speed,
             double hearing) {
        this.brain = brain;
        this.covers = covers;
        this.ways = ways;
        this.at = at;
        this.yaw = yaw;
        this.perTick = HideRules.perTick(speed, HideRules.SWEEP_MAX);
        this.hearing = hearing;
    }

    WalkGrid.Point at() {
        return at;
    }

    float yaw() {
        return yaw;
    }

    LookerBrain brain() {
        return brain;
    }

    /** Blocks a tick. */
    double perTick() {
        return perTick;
    }

    /** Whether it is standing, turned to a sound. */
    boolean listening() {
        return listen > 0;
    }

    /** How many times it has stopped for a sound. */
    int heardTimes() {
        return heardTimes;
    }

    /** One tick ({@code tick}: the game's count, for what happens every few). */
    Did tick(long tick) {
        if (calm > 0) {
            calm--;
        }
        if (listen > 0) {
            listen--;
            if (heardAt != null) {
                float want = (float) Math.toDegrees(Math.atan2(-(heardAt.x() - at.x()), heardAt.z() - at.z()));
                float d = RegularSpots.wrap(want - yaw);
                yaw = RegularSpots.wrap(yaw + Math.signum(d) * Math.min(Math.abs(d), 25f));
            }
            if (listen == 0) {
                walk = null; // off to where the sound came from
                target = null;
                look = 0;
            }
            return Did.NOTHING;
        }
        if (think > 0) { // before a curtain: a moment, then up it goes
            if (--think > 0) {
                return Did.NOTHING;
            }
            lifted = before;
            before = null;
            look = PEEP;
            lookFrom = yaw;
            peeping = true;
            return Did.LIFTED;
        }
        if (peeping) { // it looks in from where it stands; what it can't see into from there it goes into
            if (--look > 0) {
                return Did.NOTHING;
            }
            peeping = false;
            brain.seen(at, yaw, true);
            if (target != null && brain.cleared(target)) {
                walk = null;
                target = null;
                look = SweepSeeker.GLANCE;
            }
        }
        if (walk != null) {
            HidePlace next = covers.any() ? covers.behind(walk.peek()) : null;
            if (next != null && !next.equals(lifted) && !next.equals(covers.behind(at))) {
                before = next;
                think = Math.max(1, brain.liftTicks());
                return Did.NOTHING;
            }
            if (next == null && lifted != null && covers.behind(at) == null) {
                lifted = null; // it has left it, or gone by
            }
            walk.step();
            at = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
            yaw = walk.yaw();
            if (walk.done()) {
                walk = null;
                target = null;
                look = brain.lookTicks();
                lookFrom = yaw;
                brain.seen(at, yaw, true);
                return Did.ARRIVED;
            }
            if (tick % SEE_EVERY == 0) {
                brain.seen(at, yaw, false);
                if (target != null && brain.cleared(target)) {
                    walk = null; // it has seen into the place it was going to: a glance, and on
                    target = null;
                    look = SweepSeeker.GLANCE;
                    lookFrom = yaw;
                }
            }
            return Did.NOTHING;
        }
        if (look > 0) {
            look--;
            yaw = RegularSpots.wrap(lookFrom + (float) (95 * Math.sin(look / 4.0)));
            if (look == 0) {
                brain.seen(at, yaw, true);
            }
            return Did.NOTHING;
        }
        WalkGrid.Cell to = brain.next(at);
        List<RegularWalk.Leg> legs = to == null ? null : ways.route(at, RegularWays.centre(to), null);
        if (legs == null) {
            brain.skip(to); // no way there from here: not tried again
            look = 4;
            lookFrom = yaw;
        } else {
            walk = new RegularWalk(legs, yaw, perTick);
            target = to;
        }
        return Did.NOTHING;
    }

    /**
     * Once a second, it listens to the hiders still hidden ({@code hidden}: each one's feet now): one it hears ({@link
     * HideRules#heard}) makes it go and look there, stopping and turning to it first unless it did so a moment ago ({@link
     * Did#HEARD} when it stops). One it doesn't hear it knows nothing of.
     */
    Did listen(Map<UUID, Hider> hidden) {
        Did did = Did.NOTHING;
        for (Map.Entry<UUID, Hider> e : hidden.entrySet()) {
            WalkGrid.Point p = e.getValue().at();
            WalkGrid.Point was = last.put(e.getKey(), p);
            if (was == null) {
                continue;
            }
            double speed = Math.hypot(p.x() - was.x(), p.z() - was.z()); // blocks in the last second
            double dist = Math.hypot(p.x() - at.x(), p.z() - at.z());
            if (HideRules.heard(dist, speed, e.getValue().sneaking(), hearing)) {
                brain.heard(p);
                heardAt = p;
                if (calm == 0) {
                    listen = LISTEN_TICKS;
                    calm = CALM_TICKS;
                    heardTimes++;
                    did = Did.HEARD;
                }
            }
        }
        last.keySet().retainAll(hidden.keySet());
        return did;
    }
}
