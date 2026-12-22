package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import com.dierks.homecraft.games.castle.CastleStage.Turn;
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
 * <p><b>The pack or the plain look, for each player.</b> A model of {@link CastleArt} stands twice in the same place: the
 * model, sent only to players whose pack loaded, and its plain look, sent only to everybody else. Nobody ever sees both,
 * or a missing model.
 *
 * <p>{@link #put} with what is there already changes nothing, so a room can put everything it wants shown once a second and
 * be done. Something that vanished (an admin's {@code /kill}) is made again within a second. {@link #clear} takes the lot.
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

        /** Only for these players; asked again once a second. */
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

        private boolean sameButPlace(Prop o) {
            return Objects.equals(model, o.model) && plain.equals(o.plain) && turn == o.turn && light == o.light;
        }
    }

    private static final class Standing {
        Prop prop;
        final List<UUID> ids = new ArrayList<>();
        /** Each viewer's view as last set: whether the model, whether the plain look. */
        final Map<Player, Integer> seen = new IdentityHashMap<>();
    }

    private record Box(Spot at, TapBox box, String key, UUID id) {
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
            if (s.prop.equals(prop)) {
                return;
            }
            if (s.prop.sameButPlace(prop)) {
                boolean moved = !s.prop.at().equals(prop.at());
                s.prop = prop;
                List<Shown> shown = prop.shown();
                for (int i = 0; i < shown.size(); i++) {
                    stage.reshape(s.ids.get(i), shown.get(i), 0);
                    if (moved) {
                        stage.move(s.ids.get(i), prop.at(), 0);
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
        up(made, 1);
    }

    /** {@link #put}, growing from nothing. */
    void grow(String name, Prop prop) {
        if (has(name)) {
            put(name, prop);
            return;
        }
        Standing s = new Standing();
        s.prop = prop;
        props.put(name, s);
        up(s, 0.05);
        set.after(2, () -> draw(name, s, 1, 6));
    }

    /** It moves to {@code to} in so many ticks (up to 59). */
    void glide(String name, Spot to, int ticks) {
        Standing s = props.get(name);
        if (s != null) {
            s.prop = s.prop.at(to);
            for (UUID id : s.ids) {
                stage.move(id, to, ticks);
            }
        }
    }

    /** It grows or shrinks to {@code scale} in so many ticks. */
    void size(String name, double scale, int ticks) {
        Standing s = props.get(name);
        if (s != null) {
            s.prop = s.prop.scale(scale);
            draw(name, s, 1, ticks);
        }
    }

    /** What still stands as {@code name} is drawn {@code times} its own size, in so many ticks. */
    private void draw(String name, Standing s, double times, int ticks) {
        if (props.get(name) == s) {
            List<Shown> shown = s.prop.scale(s.prop.scale() * times).shown();
            for (int i = 0; i < s.ids.size(); i++) {
                stage.reshape(s.ids.get(i), shown.get(i), ticks);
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
        Box was = boxes.get(name);
        TapBox box = new TapBox(width, height);
        if (was != null && was.at().equals(at) && was.box().equals(box) && was.key().equals(key) && was.id() != null
                && stage.stands(was.id())) {
            return;
        }
        untap(was);
        UUID id = stage.stand(box, at);
        if (id != null) {
            taps.mark(id, key);
        }
        boxes.put(name, new Box(at, box, key, id));
    }

    private void untap(Box b) {
        if (b != null && b.id() != null) {
            taps.unmark(b.id());
            stage.away(b.id());
        }
    }

    // ---- standing ----------------------------------------------------------------------------------------------------------------

    private boolean whole(Standing s) {
        if (s.ids.size() != s.prop.shown().size()) {
            return false;
        }
        for (UUID id : s.ids) {
            if (!stage.stands(id)) {
                return false;
            }
        }
        return true;
    }

    private void up(Standing s, double times) {
        s.seen.clear();
        for (Shown thing : s.prop.scale(s.prop.scale() * times).shown()) {
            UUID id = stage.stand(thing, s.prop.at());
            if (id == null) {
                down(s); // not loaded: the next second tries again
                return;
            }
            s.ids.add(id);
        }
        view(s);
    }

    private void down(Standing s) {
        if (s != null) {
            s.ids.forEach(stage::away);
            s.ids.clear();
            s.seen.clear();
        }
    }

    /** Every viewer sees the look that is theirs; only what changed is sent. */
    private void view(Standing s) {
        Prop p = s.prop;
        if (p.model() == null && p.only() == null || s.ids.isEmpty()) {
            return;
        }
        List<Player> viewers = stage.viewers();
        for (Player v : viewers) {
            boolean may = p.only() == null || p.only().test(v);
            boolean draws = p.model() != null && stage.draws(v);
            int want = !may ? 0 : draws ? 1 : 2;
            Integer was = s.seen.put(v, want);
            if (was != null && was == want) {
                continue;
            }
            int models = p.model() == null ? 0 : 1;
            for (int i = 0; i < s.ids.size(); i++) {
                boolean see = i < models ? want == 1 : want == 2;
                boolean saw = was != null && (i < models ? was == 1 : was == 2);
                if (see != saw) {
                    stage.show(v, s.ids.get(i), see);
                }
            }
        }
        s.seen.keySet().removeIf(v -> viewers.stream().noneMatch(o -> o == v));
    }

    /** Once a second: what vanished is made again, and everybody's view is right. */
    void second() {
        for (Standing s : List.copyOf(props.values())) {
            if (whole(s)) {
                view(s);
            } else {
                down(s);
                up(s, 1);
            }
        }
        for (Map.Entry<String, Box> e : List.copyOf(boxes.entrySet())) {
            Box b = e.getValue();
            tap(e.getKey(), b.at(), b.box().width(), b.box().height(), b.key());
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
