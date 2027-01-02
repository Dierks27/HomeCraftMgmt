package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Pose;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import com.dierks.homecraft.wand.DanceFigure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The people and animals of a part of the castle, each under a name of its own. They do nothing by themselves (no wits, no
 * voice, nothing can hurt or push them): every step, hop and bow is asked for here.
 *
 * <pre>{@code
 * Figure fox = figures.add("fox", Body.animal(EntityType.FOX, 1), spot).tap("seat:2", 1, 1.1);
 * fox.wear("castle_crown", 0.7, 0.4, 0.6);   // on its head, wherever it goes
 * fox.leap(stool, 1.2, 14, () -> fox.hop(1));
 * lady.walk(List.of(corner, door), 3, () -> lady.wave());
 * }</pre>
 *
 * <p>One walk or leap at a time: a new one takes the last one's place, and the last one's {@code then} is never called.
 * Both look where they are going; whoever must look elsewhere on the way (two who waltz face to face, somebody who spins)
 * is {@link Figure#place placed} once a tick instead.
 * Gestures (hop, bow, shake, nod, wave) go on top of either. A figure that vanished is made again within a second.
 * A room gets its own from {@link CastleKit#set}.
 */
final class CastleFigures {

    /** A hop takes this long (ticks) and goes this high (blocks). */
    static final int HOP = 8;
    static final double HIGH = 0.35;
    /** A bow, a shake of the head, a nod (ticks). */
    static final int BOW = 24;
    static final int SHAKE = 18;
    static final int NOD = 14;

    private final CastleStage stage;
    private final CastleTaps taps;
    private final CastleProps props;
    private final Map<String, Figure> all = new LinkedHashMap<>();

    CastleFigures(CastleStage stage, CastleTaps taps, CastleSet set) {
        this.stage = stage;
        this.taps = taps;
        this.props = new CastleProps(stage, taps, set);
    }

    /** Somebody new called {@code name}, standing at {@code at}; whoever had the name goes. */
    Figure add(String name, Body body, Spot at) {
        remove(name);
        Figure f = new Figure(name, body, at);
        all.put(name, f);
        f.up();
        return f;
    }

    /** Who is called {@code name}, or {@code null}. */
    Figure get(String name) {
        return all.get(name);
    }

    void remove(String name) {
        Figure f = all.remove(name);
        if (f != null) {
            f.down();
            props.takeAll(name + "/");
        }
    }

    int size() {
        return all.size();
    }

    void tick() {
        for (Figure f : List.copyOf(all.values())) {
            if (all.get(f.name) == f) {
                f.tick();
            }
        }
    }

    /** Once a second: who vanished is there again, and what they wear is seen right. */
    void second() {
        for (Figure f : all.values()) {
            if (f.id == null || !stage.stands(f.id) || f.box != null && (f.boxId == null || !stage.stands(f.boxId))) {
                f.down();
                f.up();
            }
        }
        props.second();
    }

    /** Everybody away, now. */
    void clear() {
        all.values().forEach(Figure::down);
        all.clear();
        props.clear();
    }

    /** Somebody. */
    final class Figure {
        private final String name;
        private Body body;
        private Spot at;
        private UUID id;
        private String key;
        private TapBox box;
        private UUID boxId;
        private Spot boxAt;
        private final Map<String, double[]> worn = new LinkedHashMap<>();

        private List<Spot> line = List.of();
        private int leg;
        private double pace;
        private boolean paused;
        private Spot from;
        private Spot to;
        private double high;
        private int leapTicks;
        private int leapDone;
        private Runnable then;

        private int hops;
        private int hopTick;
        private int bowTick;
        private int shakeTick;
        private int nodTick;
        private Spot sent;
        /** Whether what they wear goes the way their clients walk them ({@link #swift}), and where it was sent last. */
        private boolean swift;
        private Spot dressedAt;

        private Figure(String name, Body body, Spot at) {
            this.name = name;
            this.body = body;
            this.at = at;
        }

        private void up() {
            id = stage.stand(body, at);
            sent = at;
            if (id != null && key != null) {
                taps.mark(id, key);
            }
            boxUp();
        }

        private void boxUp() {
            if (box != null) {
                boxId = stage.stand(box, at);
                boxAt = at;
                if (boxId != null) {
                    taps.mark(boxId, key);
                }
            }
        }

        private void down() {
            for (UUID gone : new UUID[]{id, boxId}) {
                if (gone != null) {
                    taps.unmark(gone);
                    stage.away(gone);
                }
            }
            id = null;
            boxId = null;
        }

        // ---- who they are

        /** A tap on them is a tap on {@code key}, in a box so wide and high round them (a small hand aims badly). */
        Figure tap(String key, double width, double height) {
            this.key = key;
            this.box = new TapBox(width, height);
            if (id != null) { // they stay as they are: somebody who came down on another stool doesn't blink
                taps.mark(id, key);
            }
            if (boxId != null) {
                taps.unmark(boxId);
                stage.away(boxId);
                boxId = null;
            }
            boxUp();
            return this;
        }

        /**
         * They wear a model of {@code CastleArt}, or carry it over their head: {@code up} over their feet and
         * {@code ahead} of their middle. It goes where they go, hops too. One of each name.
         */
        Figure wear(String art, double up, double ahead, double scale) {
            return wear(art, Prop.art(art, at).scale(scale), up, ahead);
        }

        /**
         * {@link #wear(String, double, double, double)} with any prop, as {@code what}. A place of the prop's own counts
         * for one thing only: its pitch is how far it leans forward.
         */
        Figure wear(String what, Prop prop, double up, double ahead) {
            double[] how = {up, ahead, prop.at().pitch()};
            worn.put(what, how);
            props.put(name + "/" + what, prop.at(placed(how)));
            return this;
        }

        void takeOff(String what) {
            worn.remove(what);
            props.take(name + "/" + what);
        }

        /** {@code what} they wear sits elsewhere on them from now on: an animal got up on its hind legs. */
        void shift(String what, double up, double ahead, double lean) {
            if (worn.containsKey(what)) {
                worn.put(what, new double[]{up, ahead, lean});
                if (swift) {
                    dressedAt = null; // with the next step they are told
                } else {
                    props.glide(name + "/" + what, placed(worn.get(what)), 3);
                }
            }
        }

        /**
         * For somebody who is always on the move: what they wear, and the box round them, are moved only when everybody is told
         * where they have got to, in the same three steps ({@link CastleStage#told}). So it stays on them, however they run.
         */
        Figure swift() {
            swift = true;
            dressedAt = at;
            return this;
        }

        /** They leave the ground: for a rabbit, whose legs have to be told. */
        void spring() {
            if (id != null) {
                stage.spring(id);
            }
        }

        /** A gesture of their kind's own. */
        void gesture(DanceFigure.Act act, CastleStage.Gesture how) {
            if (id != null) {
                stage.gesture(id, act, how);
            }
        }

        /** What they have on, or whose face, changes. */
        void dress(Body now) {
            if (!now.equals(body)) {
                body = now;
                if (id != null) {
                    stage.dress(id, now);
                }
            }
        }

        Body body() {
            return body;
        }

        /** Where they are (a hop left out). */
        Spot at() {
            return at;
        }

        // ---- going somewhere

        /**
         * Walk along these corners at {@code pace} blocks a second, then do {@code then} ({@code null}: nothing). A corner
         * higher or lower than the last is come to evenly, so a line in the air is flown.
         */
        void walk(List<Spot> corners, double pace, Runnable then) {
            this.line = List.copyOf(corners);
            this.leg = 0;
            this.pace = pace / 20;
            this.paused = false;
            this.to = null;
            this.then = then;
        }

        /** One leap to {@code to}, {@code high} blocks up on the way, in so many ticks. */
        void leap(Spot to, double high, int ticks, Runnable then) {
            this.line = List.of();
            this.from = at;
            this.to = to;
            this.high = high;
            this.leapTicks = Math.max(1, ticks);
            this.leapDone = 0;
            this.then = then;
        }

        /**
         * Exactly here, looking exactly that way, and on no walk or leap any more (its {@code then} is never called): said
         * once a tick, this is any movement there is. Gestures go on top, and what they wear comes along.
         */
        void place(Spot spot) {
            this.line = List.of();
            this.to = null;
            this.then = null;
            this.at = spot;
        }

        /** Stand still in the middle of a walk, or go on. */
        void pause(boolean still) {
            paused = still;
        }

        /** Whether this body is theirs. */
        boolean is(UUID body) {
            return body.equals(id);
        }

        /** Whether they are on their way somewhere. */
        boolean going() {
            return to != null || !line.isEmpty();
        }

        /** Turn to look at {@code spot}. */
        void face(Spot spot) {
            at = at.facing(spot);
        }

        void turn(double yaw) {
            at = at.turned(yaw);
        }

        // ---- gestures

        void hop(int times) {
            if (hops == 0) {
                hopTick = 0;
            }
            hops = Math.max(hops, times);
        }

        void bow() {
            bowTick = BOW;
        }

        /** Shake the head: no. */
        void shake() {
            shakeTick = SHAKE;
        }

        void nod() {
            nodTick = NOD;
        }

        void wave() {
            if (id != null) {
                stage.wave(id);
            }
        }

        // ---- every tick

        private void tick() {
            Runnable done = to != null ? leaping() : walking();
            double up = 0;
            float yaw = at.yaw();
            float pitch = at.pitch();
            if (hops > 0) {
                up = HIGH * Math.sin(Math.PI * ++hopTick / HOP);
                if (hopTick >= HOP) {
                    hopTick = 0;
                    hops--;
                    up = 0;
                }
            }
            if (shakeTick > 0) {
                yaw += (float) (28 * Math.sin(Math.PI * 2 * --shakeTick / 9.0));
            }
            if (nodTick > 0) {
                pitch += (float) (18 * Math.sin(Math.PI * --nodTick / NOD));
            }
            if (bowTick > 0) {
                if (id != null && (bowTick == BOW || bowTick == 1)) {
                    stage.pose(id, bowTick == 1 ? Pose.STAND : Pose.BOW);
                }
                pitch = --bowTick == 0 ? at.pitch() : 40;
            }
            Spot now = new Spot(at.x(), at.y() + up, at.z(), yaw, pitch);
            if (!now.equals(sent) && id != null) {
                stage.move(id, now, 1);
                sent = now;
                if (swift) {
                    along(now, done);
                    return;
                }
                if (boxId != null && (at.x() != boxAt.x() || at.y() != boxAt.y() || at.z() != boxAt.z())) {
                    stage.move(boxId, at, 0); // a hop is left out: the box stays where a small hand aims
                    boxAt = at;
                }
                Spot still = at;
                at = now;
                worn.forEach((what, w) -> props.glide(name + "/" + what, placed(w), 1));
                at = still;
            } else if (swift) {
                along(now, done);
                return;
            }
            if (done != null) {
                done.run();
            }
        }

        /** {@link #swift}: what goes along, when it is time for it. */
        private void along(Spot now, Runnable done) {
            if (id != null && !now.equals(dressedAt) && stage.told(id)) {
                Spot still = at;
                at = now;
                worn.forEach((what, w) -> props.glide(name + "/" + what, placed(w), 3));
                at = still;
                dressedAt = now;
                if (boxId != null && !at.equals(boxAt)) {
                    stage.move(boxId, at, 0);
                    boxAt = at;
                }
            }
            if (done != null) {
                done.run();
            }
        }

        private Spot placed(double[] how) {
            Spot s = at.ahead(how[1], 0);
            return new Spot(s.x(), s.y() + how[0], s.z(), at.yaw(), (float) how[2]);
        }

        private Runnable walking() {
            if (line.isEmpty() || paused) {
                return null;
            }
            double left = pace;
            while (leg < line.size()) {
                Spot next = line.get(leg);
                double far = Math.hypot(at.from(next), next.y() - at.y());
                if (far > left) {
                    double k = left / far;
                    at = new Spot(at.x() + (next.x() - at.x()) * k, at.y() + (next.y() - at.y()) * k,
                            at.z() + (next.z() - at.z()) * k, at.yaw(), 0).facing(next);
                    return null;
                }
                at = new Spot(next.x(), next.y(), next.z(), far < 1e-3 ? at.yaw() : at.facing(next).yaw(), 0);
                left -= far;
                leg++;
            }
            line = List.of();
            return finished();
        }

        private Runnable leaping() {
            double k = (double) ++leapDone / leapTicks;
            at = new Spot(from.x() + (to.x() - from.x()) * k,
                    from.y() + (to.y() - from.y()) * k + high * 4 * k * (1 - k), from.z() + (to.z() - from.z()) * k,
                    k >= 1 ? to.yaw() : from.from(to) < 0.05 ? from.yaw() : from.facing(to).yaw(), 0);
            if (k < 1) {
                return null;
            }
            to = null;
            return finished();
        }

        private Runnable finished() {
            Runnable done = then;
            then = null;
            return done;
        }
    }

    /** The names of everybody there. */
    List<String> names() {
        return new ArrayList<>(all.keySet());
    }
}
