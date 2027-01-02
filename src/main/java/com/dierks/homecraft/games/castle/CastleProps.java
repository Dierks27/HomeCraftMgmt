package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Cushion;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import com.dierks.homecraft.games.castle.CastleStage.Thing;
import com.dierks.homecraft.games.castle.CastleStage.Turn;
import com.dierks.homecraft.games.castle.CastleStage.Words;
import com.dierks.homecraft.pack.CastleArt;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The things a part of the castle shows, each under a name of its own: put one there, move it, take it away.
 *
 * <pre>{@code
 * props.put("teapot", Prop.art("castle_teapot", spot).scale(1.2));   // the pack's model, or its plain look
 * props.put("clue", Prop.item(Material.BOOKSHELF, spot).upright());  // a vanilla thing, the same for everybody
 * props.glide("teapot", elsewhere, 20);                              // there in a second
 * props.bounce("teapot");
 * props.take("teapot");
 * }</pre>
 *
 * <p><b>The pack or the plain look, for each player.</b> A model of {@link CastleArt} can stand twice in the same place: the
 * model, sent only to players whose pack loaded, and its plain look, sent only to everybody else. Nobody ever sees both,
 * or a missing model; and a look nobody near needs isn't there at all, so a family that all has the pack costs the server
 * half as much.
 *
 * <p>{@link #put} with what is there already changes nothing but who sees it ({@link Prop#only} is asked again), so a room
 * can put everything it wants shown once a second, or oftener, and be done. Something that vanished (an admin's {@code /kill}) is made again within a second. {@link #clear} takes the lot.
 * A room gets its own from {@link CastleKit#set}.
 */
final class CastleProps {

    /**
     * Something shown. {@code at} is the middle of its floor, and its front faces {@code at}'s yaw.
     *
     * @param model    a pack model's id, or {@code null} for a vanilla thing everybody sees
     * @param plain    the plain look
     * @param side     moved so far to its left, {@code up}, and {@code ahead} (towards its front, so towards the viewer when
     *                 it turns to them): how a wish is drawn in front of its cloud
     * @param light    0 to 15, or -1 for the light where it stands
     * @param only     who sees it, or {@code null} for everybody
     */
    record Prop(String model, List<CastleArt.Part> plain, Spot at, double scale, double side, double up, double ahead,
                Turn turn, int light, Predicate<Player> only) {

        /** A model of {@link CastleArt}. */
        static Prop art(String name, Spot at) {
            CastleArt.Art art = CastleArt.get(name);
            return new Prop(art.modelId(), art.plain(), at, 1, 0, 0, 0, Turn.FIXED, -1, null);
        }

        /** Another model of HCM's pack ({@code hcm:unicorn_horn}), and what stands in for it. */
        static Prop model(String id, Material plain, Spot at) {
            return new Prop(id, List.of(new CastleArt.Part(plain, 0, 0, 0, 1, 1, 1)), at, 1, 0, 0, 0, Turn.FIXED, -1, null);
        }

        /** A vanilla block or item, the same for everybody. */
        static Prop item(Material material, Spot at) {
            return new Prop(null, List.of(new CastleArt.Part(material, 0, 0, 0, 1, 1, 1)), at, 1, 0, 0, 0, Turn.FIXED, -1,
                    null);
        }

        Prop scale(double s) {
            return new Prop(model, plain, at, s, side, up, ahead, turn, light, only);
        }

        /** A vanilla thing drawn so wide, high and deep (blocks): a pane, a bar, a tile. */
        Prop stretch(double w, double h, double d) {
            return new Prop(model, List.of(new CastleArt.Part(plain.get(0).material(), 0, 0, 0, w, h, d)), at, scale, side,
                    up, ahead, turn, light, only);
        }

        Prop shift(double side, double up, double ahead) {
            return new Prop(model, plain, at, scale, side, up, ahead, turn, light, only);
        }

        /** It turns round to whoever looks, staying upright: for a picture that must be read from anywhere. */
        Prop upright() {
            return new Prop(model, plain, at, scale, side, up, ahead, Turn.UPRIGHT, light, only);
        }

        /** Always this bright. */
        Prop light(int level) {
            return new Prop(model, plain, at, scale, side, up, ahead, turn, level, only);
        }

        /** Only for these players; asked again once a second, and whenever it is {@link CastleProps#put} again. */
        Prop only(Predicate<Player> who) {
            return new Prop(model, plain, at, scale, side, up, ahead, turn, light, who);
        }

        Prop at(Spot to) {
            return new Prop(model, plain, to, scale, side, up, ahead, turn, light, only);
        }

        /** What it is drawn of: the model first, when there is one, then the pieces of the plain look. */
        List<Shown> shown() {
            List<Shown> out = new ArrayList<>();
            boolean everyone = model == null && only == null;
            if (model != null) {
                out.add(new Shown(plain.get(0).material(), model, side, up, ahead, scale, scale, scale, turn, light, false));
            }
            for (CastleArt.Part p : plain) { // a part is counted as the model is: its left is the viewer's right
                out.add(new Shown(p.material(), null, side - p.x() * scale, up + p.y() * scale, ahead - p.z() * scale,
                        p.sx() * scale, p.sy() * scale, p.sz() * scale, turn, light, everyone));
            }
            return out;
        }

        /** Whether what stands for this can stand for {@code o}: for everybody and for some are made differently. */
        private boolean sameButPlace(Prop o) {
            return Objects.equals(model, o.model) && plain.equals(o.plain) && turn == o.turn && light == o.light
                    && (only == null) == (o.only == null);
        }

        /** The same in everything but whom it is for. */
        private boolean looksLike(Prop o) {
            return (only == null) == (o.only == null)
                    && new Prop(model, plain, at, scale, side, up, ahead, turn, light, o.only).equals(o);
        }
    }

    /** Nobody further than this from something is asked how they want to see it (the Clubhouse is in the same world). */
    static final double FAR = 160;

    /** Something shown: what it is drawn of ({@link Prop#shown}), each with its id, or {@code null} where nobody needs it. */
    private static final class Standing {
        Prop prop;
        /** The animal it goes along with, or {@code null}; and where that carries it. */
        UUID on;
        double[] seat = new double[3];
        double lift;
        /** How much of its size it is drawn at while it grows or bounces. */
        double times = 1;
        UUID[] ids = {};
        /** Which look each viewer sees, as last set. */
        final Map<Player, Look> seen = new IdentityHashMap<>();
    }

    private enum Look {
        NONE, MODEL, PLAIN
    }

    private record Box(Spot at, Thing thing, String key, UUID id) {
    }

    private final CastleStage stage;
    private final CastleTaps taps;
    private final CastleSet set;
    private final Map<String, Standing> props = new LinkedHashMap<>();
    private final Map<String, Box> boxes = new LinkedHashMap<>();

    CastleProps(CastleStage stage, CastleTaps taps, CastleSet set) {
        this.stage = stage;
        this.taps = taps;
        this.set = set;
    }

    // ---- showing ----------------------------------------------------------------------------------------------------------

    /** Show {@code prop} as {@code name}: left alone when it stands so already, moved or changed when it does not. */
    void put(String name, Prop prop) {
        Standing s = props.get(name);
        if (s != null && whole(s)) {
            if (s.prop.looksLike(prop)) {
                s.prop = prop;
                if (prop.only() != null) {
                    view(s);
                }
                return;
            }
            if (s.prop.sameButPlace(prop)) {
                boolean moved = !s.prop.at().equals(prop.at());
                s.prop = prop;
                draw(name, s, 1, 0);
                for (UUID id : s.ids) {
                    if (moved && id != null) {
                        move(s, id, prop.at(), 0);
                    }
                }
                view(s);
                return;
            }
        }
        down(s);
        Standing made = new Standing();
        made.prop = prop;
        props.put(name, made);
        view(made);
    }

    /** {@link #put}, growing from nothing. */
    void grow(String name, Prop prop) {
        if (has(name)) {
            put(name, prop);
            return;
        }
        Standing s = new Standing();
        s.prop = prop;
        s.times = 0.05;
        props.put(name, s);
        view(s);
        set.after(2, () -> draw(name, s, 1, 6));
    }

    /** It moves to {@code to} in so many ticks (up to 59). */
    void glide(String name, Spot to, int ticks) {
        Standing s = props.get(name);
        if (s != null) {
            s.prop = s.prop.at(to);
            for (UUID id : s.ids) {
                if (id != null) {
                    move(s, id, to, ticks);
                }
            }
        }
    }

    private void move(Standing s, UUID id, Spot to, int ticks) {
        if (s.on == null) {
            stage.move(id, to, ticks);
        } else {
            stage.turn(id, to.yaw(), to.pitch(), ticks);
        }
    }

    /**
     * It goes along with this animal from now on ({@link CastleStage#mount}): {@code up} over the animal's feet and {@code
     * ahead} of their middle, leaning as its place has it. Said again with another place, it moves there in so many ticks.
     */
    void ride(String name, UUID animal, double up, double ahead, int ticks) {
        Standing s = props.get(name);
        if (s == null || animal == null) {
            return;
        }
        if (!animal.equals(s.on)) {
            s.on = animal;
            for (UUID id : s.ids) {
                if (id != null) {
                    s.seat = stage.mount(id, animal);
                }
            }
        }
        double lean = Math.toRadians(s.prop.at().pitch()); // it leans about where it is carried: so its place is turned back first
        double y = up - s.seat[1];
        double z = ahead - s.seat[2];
        s.prop = s.prop.shift(-s.seat[0], y * Math.cos(lean) + z * Math.sin(lean) - s.lift, z * Math.cos(lean) - y * Math.sin(lean));
        draw(name, s, 1, ticks);
    }

    /** From its floor to the middle it is carried by (blocks, as big as it is drawn): said before {@link #ride}. */
    void middle(String name, double over) {
        Standing s = props.get(name);
        if (s != null) {
            s.lift = over;
        }
    }

    /** It grows or shrinks to {@code scale} in so many ticks. */
    void size(String name, double scale, int ticks) {
        Standing s = props.get(name);
        size(name, scale, s == null ? 0 : s.prop.up(), ticks);
    }

    /** {@link #size}, and it is lifted to {@code up} meanwhile: a lid stays on its box. */
    void size(String name, double scale, double up, int ticks) {
        Standing s = props.get(name);
        if (s != null) {
            s.prop = s.prop.scale(scale).shift(s.prop.side(), up, s.prop.ahead());
            draw(name, s, 1, ticks);
        }
    }

    /** What still stands as {@code name} is drawn {@code times} its own size, in so many ticks. */
    private void draw(String name, Standing s, double times, int ticks) {
        if (props.get(name) == s) {
            s.times = times;
            List<Shown> shown = drawn(s);
            for (int i = 0; i < s.ids.length; i++) {
                if (s.ids[i] != null) {
                    stage.reshape(s.ids[i], shown.get(i), ticks);
                }
            }
        }
    }

    /** A little pop: bigger for a moment, and as it was. */
    void bounce(String name) {
        Standing s = props.get(name);
        if (s != null) {
            draw(name, s, 1.3, 3);
            set.after(4, () -> draw(name, s, 1, 4));
        }
    }

    /** So high goes a {@link #hop}. */
    static final double HOP = 0.12;

    /** A little hop, and it always lands where it stands: for a thing that calls, and what lies under it stays clear. */
    void hop(String name) {
        Standing s = props.get(name);
        if (s != null) {
            lift(s, HOP);
            set.after(4, () -> {
                if (props.get(name) == s) {
                    lift(s, 0);
                }
            });
        }
        Box b = boxes.get(name);
        if (b != null && b.id() != null && b.thing() instanceof Cushion) {
            stage.move(b.id(), b.at().plus(0, HOP, 0), 3);
            set.after(4, () -> {
                if (boxes.get(name) == b && stage.stands(b.id())) {
                    stage.move(b.id(), b.at(), 3);
                }
            });
        }
    }

    private void lift(Standing s, double up) {
        for (UUID id : s.ids) {
            if (id != null) {
                stage.move(id, s.prop.at().plus(0, up, 0), 3);
            }
        }
    }

    boolean has(String name) {
        return props.containsKey(name);
    }

    /** What stands as {@code name}, or {@code null}. */
    Prop get(String name) {
        Standing s = props.get(name);
        return s == null ? null : s.prop;
    }

    /** Take it away, and the tap box of that name. */
    void take(String name) {
        down(props.remove(name));
        untap(boxes.remove(name));
    }

    /** Take away everything whose name begins so. */
    void takeAll(String prefix) {
        Set<String> names = new HashSet<>(props.keySet());
        names.addAll(boxes.keySet());
        for (String n : names) {
            if (n.startsWith(prefix)) {
                take(n);
            }
        }
    }

    // ---- tapping --------------------------------------------------------------------------------------------------------------

    /**
     * An unseen box over something, its floor's middle at {@code at}: a tap on it is a tap on {@code key}
     * ({@link CastleTaps#answer}). Boxes of different keys must not overlap: a tap lands on the first its ray meets.
     */
    void tap(String name, Spot at, double width, double height, String key) {
        touch(name, at, new TapBox(width, height), key);
    }

    /** {@link #tap}, with anything that can be touched: a cushion is its own box. */
    void touch(String name, Spot at, Thing thing, String key) {
        Box was = boxes.get(name);
        if (was != null && was.at().equals(at) && was.thing().equals(thing) && was.key().equals(key) && was.id() != null
                && stage.stands(was.id())) {
            return;
        }
        untap(was);
        UUID id = stage.stand(thing, at);
        if (id != null && !(thing instanceof Words)) {
            taps.mark(id, key);
        }
        boxes.put(name, new Box(at, thing, key, id));
    }

    /** A word over something, for whoever reads and is near ({@link CastleStage.Words}); {@link #take} takes it away. */
    void say(String name, Spot at, String words, double size) {
        touch(name, at, new Words(words, size), "");
    }

    private void untap(Box b) {
        if (b != null && b.id() != null) {
            taps.unmark(b.id());
            stage.away(b.id());
        }
    }

    // ---- standing ----------------------------------------------------------------------------------------------------------------

    private static List<Shown> drawn(Standing s) {
        return s.prop.scale(s.prop.scale() * s.times).shown();
    }

    /** Whether nothing of it vanished. */
    private boolean whole(Standing s) {
        for (UUID id : s.ids) {
            if (id != null && !stage.stands(id)) {
                return false;
            }
        }
        return true;
    }

    private void down(Standing s) {
        if (s != null) {
            for (UUID id : s.ids) {
                if (id != null) {
                    stage.away(id);
                }
            }
            s.ids = new UUID[0];
            s.seen.clear();
        }
    }

    private Look look(Prop p, Player v) {
        if (p.only() != null && !p.only().test(v)) {
            return Look.NONE;
        }
        return p.model() != null && stage.draws(v) ? Look.MODEL : Look.PLAIN;
    }

    /** Every look somebody near needs stands, no other does, and everybody sees theirs; only what changed is sent. */
    private void view(Standing s) {
        Prop p = s.prop;
        List<Shown> shown = drawn(s);
        if (s.ids.length != shown.size()) {
            down(s);
            s.ids = new UUID[shown.size()];
        }
        Map<Player, Look> want = new IdentityHashMap<>();
        for (Player v : stage.viewers()) {
            Spot at = stage.where(v);
            if (at != null && at.from(p.at()) <= FAR) {
                want.put(v, look(p, v));
            }
        }
        boolean everyone = p.model() == null && p.only() == null;
        for (int i = 0; i < s.ids.length; i++) {
            Look mine = i == 0 && p.model() != null ? Look.MODEL : Look.PLAIN;
            boolean needed = everyone || want.containsValue(mine);
            if (!needed && s.ids[i] != null) {
                stage.away(s.ids[i]);
                s.ids[i] = null;
            } else if (needed && s.ids[i] == null) {
                s.ids[i] = stage.stand(shown.get(i), p.at()); // null while it isn't loaded: the next second tries again
                if (s.ids[i] != null && s.on != null) {
                    s.seat = stage.mount(s.ids[i], s.on);
                    stage.turn(s.ids[i], p.at().yaw(), p.at().pitch(), 3);
                }
                s.seen.values().removeIf(l -> l == mine);
            }
        }
        if (everyone) {
            return;
        }
        want.forEach((v, look) -> {
            // nothing known of them (new here, or away too long): what the server last showed them may be either look
            Look was = s.seen.put(v, look);
            for (int i = 0; i < s.ids.length; i++) {
                Look mine = i == 0 && p.model() != null ? Look.MODEL : Look.PLAIN;
                if (s.ids[i] != null && look != was && (was == null || look == mine || was == mine)) {
                    stage.show(v, s.ids[i], look == mine);
                }
            }
        });
        s.seen.keySet().removeIf(v -> !want.containsKey(v));
    }

    /** Once a second: what vanished is made again, and everybody's view is right. */
    void second() {
        for (Standing s : List.copyOf(props.values())) {
            if (!whole(s)) {
                down(s);
            }
            view(s);
        }
        for (Map.Entry<String, Box> e : List.copyOf(boxes.entrySet())) {
            Box b = e.getValue();
            touch(e.getKey(), b.at(), b.thing(), b.key());
        }
    }

    /** Everything away, now. */
    void clear() {
        props.values().forEach(this::down);
        props.clear();
        boxes.values().forEach(this::untap);
        boxes.clear();
    }
}
