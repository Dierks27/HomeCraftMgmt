package com.dierks.homecraft.games.trial;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The way through an elytra course, shown to its flyer (the owner: "there is nothing that tells you or shows you or
 * indicates what the next ring is. So a few times I completely got lost"). Made for eyes on the sky, and for a player
 * who can't read:
 * <ul>
 *   <li>the <b>next ring</b> has a thick glowing hoop of light round it, one colour on every course and by day and
 *       night, seen through clouds and whatever is in between; the one after it a thin, dull, dashed one, so the line can
 *       be planned; a ring flown through loses its light;</li>
 *   <li>when the next ring isn't on the screen, an <b>arrow</b> of the same colour before the eyes points the way to
 *       turn, and a trail of light runs from the flyer to the ring (also to one far off);</li>
 *   <li>through a ring: its hoop flares, sparks and a chime, and the light is on the next one. <b>Past</b> a ring: a
 *       "Turn back!" and two falling notes, the hoop beats, and only that ring is lit until they turn.</li>
 * </ul>
 *
 * <p><b>The same for everybody</b> (a race, Race Night and the Weekly Cup are won by time): it is on for every flight,
 * with no switch, and tells nobody anything about another flyer. Each flyer has their own lights, which nobody else
 * is sent but a spectator riding along in their view. A client that draws no display entities (Bedrock) has the hoop
 * in particles and the arrow on the clock line.
 *
 * <p><b>Light.</b> The hoops stand still: they are made once a ring. Only the arrow moves, one display, while it is
 * up. The hoops hang on an anchor near the flyer, not at the ring, so one is seen from any distance whatever the
 * server's tracking range; a flyer far from the anchor gets a new one.
 *
 * <p><b>Nothing stays.</b> Everything goes when the run is no longer flown ({@link #guides}), at its end, a quit or
 * the game's stop ({@link #end}, {@link #stop}); the entities are the game's, never saved, so a crash's are swept.
 *
 * <p>The rules are {@link RingWay}'s and the server is behind {@link Stage}, so this is tested without one.
 */
final class RingGuide {

    /** What is put into the world for one flyer. */
    interface Stage {
        /** The light round {@code ring}, for {@code p} alone, or {@code null} when it can't be made now. */
        Light light(Player p, Point anchor, RingWay.Hoop ring, boolean next);

        /** The arrow before {@code p}'s eyes, or {@code null} when it can't be made now. */
        Arrow arrow(Player p);

        /** Sparks and a chime: through a ring. */
        void through(Player p);

        /** "Turn back!" and two falling notes: past a ring. */
        void past(Player p);

        /** A trail of light from {@code eye} toward {@code to}. */
        void trail(Player p, Point eye, Point to);

        /** {@code ring} drawn in particles, for a client that draws no displays. */
        void dust(Player p, RingWay.Hoop ring);

        /** Whether {@code p}'s client draws display entities. */
        boolean draws(Player p);

        /** The farthest from its anchor {@code p} may be and still surely be sent a light. */
        double reach(Player p);

        /** The spectators in {@code p}'s view now. */
        List<Player> riding(Player p);
    }

    /** One ring's light. */
    interface Light {
        /** Whether it still stands and its flyer is sent it. */
        boolean up();

        /** Flare: the ring was flown through. */
        void flare();

        /** One beat, wide or back: the ring was missed. */
        void beat(boolean wide);

        /** Seen by its flyer and by {@code riding}, and by nobody else. */
        void share(List<Player> riding);

        void remove();
    }

    /** The arrow before the eyes. */
    interface Arrow {
        boolean up();

        /** Point it {@code steer} degrees round the screen (0 = right, 90 = up). */
        void point(double steer);

        /** Seen by its flyer and by {@code riding}, and by nobody else. */
        void share(List<Player> riding);

        void remove();
    }

    /** The lights and their watchers are looked after this often (ticks). */
    static final int LOOK_EVERY = 10;
    /** The arrow turns this often, and only by this much or more (degrees). */
    static final int TURN_EVERY = 2;
    static final double TURN_LEAST = 1.5;
    /** The ring is off the screen this many ticks before the arrow comes; back on it, the arrow goes at once. */
    static final int SETTLE = 4;
    /** Closer than this past the ring's own edge it slides off the screen because they are at it: no arrow. */
    static final double AT_IT = 14;
    /** The trail, this often; and always toward a ring farther than this. */
    static final int TRAIL_EVERY = 4;
    static final double FAR = 130;
    /** A flared hoop goes after this many ticks; a missed one beats this often. */
    static final int FLARE_FOR = 8;
    static final int BEAT_EVERY = 8;

    private static final class Flight {
        final TrialRun run;
        final List<RingWay.Hoop> hoops;
        final RingWay.Miss miss = new RingWay.Miss();
        int index = -1;
        Point anchor;
        Light next;
        Light after;
        Light flaring;
        long flareEnds;
        Arrow arrow;
        double steer = Double.NaN;
        double told = Double.NaN;
        int side;
        int settle;
        boolean lost;
        boolean through;
        boolean moved;
        Point last;
        long lit;

        Flight(TrialRun run) {
            this.run = run;
            this.hoops = RingWay.hoops(run.course);
        }
    }

    private final Stage stage;
    private final Map<UUID, Flight> flights = new HashMap<>();
    /** Flyers whose arrow stays down until this tick: a command may be about to move them to another world. */
    private final Map<UUID, Long> hush = new HashMap<>();
    private long tick;

    RingGuide(Stage stage) {
        this.stage = stage;
    }

    /** Whether {@code run} is flown and shown the way now: an elytra course, from its 3-2-1 to its last ring. */
    static boolean guides(TrialRun run) {
        if (run == null || run.course.kind() != TrialKind.ELYTRA || !run.course.ready()) {
            return false;
        }
        return switch (run.phase) {
            case COUNTDOWN -> !run.suspended; // on its way to the start: nothing yet
            case RUNNING -> run.progress != null && !run.progress.finished();
            case DONE, PARKED -> false;
        };
    }

    /** One tick of the whole game, before any flyer's. */
    void tick() {
        tick++;
    }

    /** One tick of {@code p}'s run. */
    void tick(Player p, TrialRun run) {
        UUID id = p.getUniqueId();
        Location at = guides(run) ? p.getEyeLocation() : null;
        if (at == null || at.getWorld() == null || !at.getWorld().getName().equals(run.course.world())) {
            end(id);
            return;
        }
        Flight f = flights.get(id);
        if (f == null || f.run != run) {
            end(id);
            f = new Flight(run);
            flights.put(id, f);
        }
        Point eye = TimeTrials.point(at);
        boolean draws = stage.draws(p);
        int index = run.progress == null ? 0 : run.progress.reachedTargets();
        boolean afresh = f.moved && !run.suspended;
        if (index != f.index || afresh) {
            f.index = index;
            f.miss.reset();
            arrowDown(f);
            relight(p, f, eye, draws, f.through && !afresh);
            f.through = false;
            if (afresh) {
                f.moved = false;
                f.last = null; // the jump itself is no flight away from the ring
            }
        }
        if (f.flaring != null && tick >= f.flareEnds) {
            f.flaring.remove();
            f.flaring = null;
        }
        if (draws && tick % LOOK_EVERY == 0) {
            look(p, f, eye);
        }
        RingWay.Hoop ring = f.hoops.get(f.index);
        if (!draws && tick % LOOK_EVERY == 0) {
            stage.dust(p, ring);
        }
        if (run.suspended) { // being put back: from there it starts afresh
            f.moved = true;
            arrowDown(f);
            return;
        }
        missed(p, f, eye, ring, draws);
        arrow(p, f, eye, at.getYaw(), at.getPitch(), ring, draws);
        if (tick % TRAIL_EVERY == 0 && run.phase == TrialRun.Phase.RUNNING
                && (f.lost || f.miss.missed() || eye.distance(ring.at()) > FAR)) {
            stage.trail(p, eye, ring.at());
        }
    }

    /**
     * {@code id} was put somewhere else (back at the last ring, to the start): from there it all starts afresh, with
     * the next tick. Told by the teleport itself, as one that lands between two ticks is never seen under way.
     */
    void moved(UUID id) {
        Flight f = flights.get(id);
        if (f != null) {
            f.moved = true;
        }
    }

    /** {@code p} flew through a ring: the answer now, the light on the next one with the next tick. */
    void through(Player p) {
        Flight f = flights.get(p.getUniqueId());
        if (f != null) {
            f.through = true;
            stage.through(p);
        }
    }

    /** What stands before the clock line for a client without displays ("→ "), else nothing. */
    String word(Player p) {
        Flight f = flights.get(p.getUniqueId());
        return f == null || !f.lost || Double.isNaN(f.steer) || stage.draws(p) ? "" : "&d&l" + RingWay.word(f.steer) + " ";
    }

    /** {@code p} typed a command, which may take them to another world: nothing rides them meanwhile. */
    void quiet(UUID id, int ticks) {
        Flight f = flights.get(id);
        if (f != null) {
            arrowDown(f);
            hush.put(id, tick + ticks);
        }
    }

    /** {@code id}'s flight is over: every light goes. */
    void end(UUID id) {
        hush.remove(id);
        Flight f = flights.remove(id);
        if (f != null) {
            arrowDown(f);
            for (Light l : new Light[]{f.next, f.after, f.flaring}) {
                if (l != null) {
                    l.remove();
                }
            }
        }
    }

    /** The game stops: every light of every flight goes. */
    void stop() {
        for (UUID id : new ArrayList<>(flights.keySet())) {
            end(id);
        }
    }

    /** How many ticks the game has had. */
    long ticks() {
        return tick;
    }

    /** How many flights have lights now. */
    int flights() {
        return flights.size();
    }

    // ---- the hoops ----------------------------------------------------------------------------------

    /** New lights on the ring the flyer is after and the one behind it, hung near {@code eye}; then the old ones go. */
    private void relight(Player p, Flight f, Point eye, boolean draws, boolean flare) {
        Light wasNext = f.next;
        Light wasAfter = f.after;
        f.next = null;
        f.after = null;
        f.anchor = eye;
        f.lit = tick;
        if (draws) {
            f.next = stage.light(p, eye, f.hoops.get(f.index), true);
            f.after = f.index + 1 < f.hoops.size() && !f.miss.missed()
                    ? stage.light(p, eye, f.hoops.get(f.index + 1), false) : null;
            share(f, stage.riding(p)); // who rides along sees the jump with them
        }
        if (wasAfter != null) {
            wasAfter.remove();
        }
        if (wasNext == null) {
            return;
        }
        if (!flare) {
            wasNext.remove();
            return;
        }
        if (f.flaring != null) {
            f.flaring.remove();
        }
        wasNext.flare();
        f.flaring = wasNext;
        f.flareEnds = tick + FLARE_FOR;
    }

    /** Once in a while: the lights are still there, near enough to be sent. */
    private void look(Player p, Flight f, Point eye) {
        boolean gone = f.next == null || !f.next.up() || f.after != null && !f.after.up();
        if (gone && tick - f.lit >= LOOK_EVERY * 2 || eye.flatDistance(f.anchor) > stage.reach(p)) {
            relight(p, f, eye, true, false);
        }
        share(f, stage.riding(p));
    }

    private static void share(Flight f, List<Player> riding) {
        for (Light l : new Light[]{f.next, f.after}) {
            if (l != null) {
                l.share(riding);
            }
        }
        if (f.arrow != null) {
            f.arrow.share(riding);
        }
    }

    // ---- past the ring --------------------------------------------------------------------------------

    private void missed(Player p, Flight f, Point eye, RingWay.Hoop ring, boolean draws) {
        double d = eye.distance(ring.at());
        boolean away = f.last != null && d > f.last.distance(ring.at());
        boolean before = f.miss.missed();
        if (f.run.phase == TrialRun.Phase.RUNNING && f.miss.at(d, away)) {
            stage.past(p);
            if (f.after != null) { // one light only: this one first
                f.after.remove();
                f.after = null;
            }
        } else if (before && !f.miss.missed()) {
            relight(p, f, eye, draws, false);
        }
        if (f.miss.missed() && f.next != null && tick % BEAT_EVERY == 0) {
            f.next.beat(tick / BEAT_EVERY % 2 == 0);
        }
        f.last = eye;
    }

    // ---- the arrow --------------------------------------------------------------------------------------

    private void arrow(Player p, Flight f, Point eye, float yaw, float pitch, RingWay.Hoop ring, boolean draws) {
        RingWay.Sight s = RingWay.sight(eye, yaw, pitch, ring.at());
        boolean atIt = !f.miss.missed() && eye.distance(ring.at()) < ring.radius() + AT_IT;
        boolean want = f.lost ? !s.within(RingWay.SEEN) : !s.within(RingWay.LOST) && !atIt;
        f.settle = want == f.lost ? 0 : f.settle + 1;
        if (f.settle >= SETTLE || !want || f.miss.missed()) { // in sight again: gone at once
            f.lost = want;
            f.settle = 0;
        }
        if (!f.lost) {
            if (f.arrow != null) {
                arrowDown(f);
            }
            return;
        }
        f.steer = RingWay.steer(s, f.side);
        f.side = RingWay.side(f.steer);
        if (!draws || hushed(p.getUniqueId())) {
            return;
        }
        if (f.arrow == null || !f.arrow.up()) {
            f.arrow = stage.arrow(p);
            f.told = Double.NaN;
            if (f.arrow != null) {
                f.arrow.share(stage.riding(p));
            }
        }
        if (f.arrow != null && (Double.isNaN(f.told) || tick % TURN_EVERY == 0
                && Math.abs(Math.IEEEremainder(f.steer - f.told, 360)) >= TURN_LEAST)) {
            f.arrow.point(f.steer);
            f.told = f.steer;
        }
    }

    private boolean hushed(UUID id) {
        Long until = hush.get(id);
        if (until != null && tick >= until) {
            hush.remove(id);
            until = null;
        }
        return until != null;
    }

    private static void arrowDown(Flight f) {
        f.lost = false;
        f.settle = 0;
        f.side = 0;
        f.steer = Double.NaN;
        if (f.arrow != null) {
            f.arrow.remove();
            f.arrow = null;
        }
    }
}
