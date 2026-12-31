package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.EmoteMoves.Move;
import com.dierks.homecraft.emote.Pose.Joint;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Somebody does a move: a player, or one of HCM's own people who answers.
 *
 * <p><b>The change.</b> A figure of them is made where they stand, exactly as they stand; a moment later ({@link #START}) the
 * real one goes, for each viewer's client alone ({@link Unseen}), and the figure begins. At the end it stands as they do then,
 * and the two change back in one tick. (The moment is needed: a display draws nothing until its client has ticked it once.)
 *
 * <p><b>What one sees of one's own</b> ({@link Own}): with somebody in front, one's own two arms before one's own eyes, so one
 * goes on seeing the other; alone, oneself from the front, through {@code angel.AwayCamera}; a hug one asked for, from the side.
 *
 * <p>Nothing about the player is changed on the server but their reach while their eyes are away. {@link #end} puts everything
 * back, whenever and why ever it is called.
 */
final class EmoteAct {

    /** The real one goes, and the figure begins, this many ticks after it was made. */
    static final int START = 4;
    /** A new pose is sent every so many ticks, and the client glides there in one more: so a late one doesn't stutter. */
    private static final int STEP = 2;
    private static final int GLIDE = 3;
    /** From how they stood into the move, and out of it, in so many ticks. */
    private static final double BLEND = 7;
    /** Two who stepped together begin to step back so long before the end (ticks). */
    private static final int BACK = 10;
    /** A hand held up, or open arms, wait this long for somebody (ticks). */
    static final int WAIT = 80;
    /** The figure is seen from this far. */
    private static final double SEEN = 64;
    /** The real one is hidden from a viewer this long after they were shown the figure. */
    private static final int OVERLAP = 3;

    /** From where somebody sees their own move. */
    enum Own { EYES, FRONT, SIDE, NONE }

    /** Two who do one together. */
    static final class Pair {
        final EmoteAct one;
        final EmoteAct other;
        /** When both have begun, on the service's clock, and from when on they step together. */
        final long start;
        final long go;

        Pair(EmoteAct one, EmoteAct other, long start, long go) {
            this.one = one;
            this.other = other;
            this.start = start;
            this.go = go;
        }

        EmoteAct not(EmoteAct me) {
            return me == one ? other : one;
        }
    }

    private final Emotes all;
    final LivingEntity who;
    /** Null for one of ours. */
    final Player player;
    private final Look look;
    Emote emote;
    private Move body;
    final Location stands;
    /** Which way the body looked, and the way the move is done. */
    private final float turned;
    private float faces;
    final double size;
    private final boolean sits;
    private final Pose start;
    private Body figure;
    private Body arms;
    /** Oneself for the view from behind (F5), out of the picture otherwise. */
    private Body behind;
    final Unseen unseen;
    private final EmoteTold told;
    /** At this tick what they have in their hands and on is taken out of the picture once more. */
    private int bare = -1;
    /** Who sees the figure, and since when; and who has no pack: they see the real one swing an arm. */
    private final Map<UUID, Integer> watch = new HashMap<>();
    private final Map<UUID, Integer> plain = new HashMap<>();
    private Own own;
    private Interaction camera;
    private boolean away;
    int t;
    /** How far into the move they are (ticks); it stands still while they wait for somebody. */
    int m;
    private int waited;
    /** Nobody came. */
    boolean alone;
    /** They didn't ask: they stood there when somebody held it out. */
    boolean drawnIn;
    Pair pair;
    /** Who has stood close and face to face, for how long. */
    UUID near;
    int nearFor;
    /** Out of another move into this one, over a few ticks. */
    private Pose before;
    private int since;
    private double takes;
    private Pose now;

    EmoteAct(Emotes all, LivingEntity who, Look look, Emote emote, float faces, Own own) {
        this.all = all;
        this.who = who;
        this.player = who instanceof Player p ? p : null;
        this.look = look;
        this.emote = emote;
        this.body = EmoteMoves.body(emote);
        this.stands = who.getLocation();
        this.turned = who.getBodyYaw();
        this.faces = faces;
        AttributeInstance scale = who.getAttribute(Attribute.SCALE);
        this.size = scale == null ? 1 : Math.max(0.2, Math.min(3, scale.getValue()));
        this.sits = who.isInsideVehicle();
        this.own = player == null ? Own.NONE : own;
        this.start = stance(0);
        this.now = start;
        this.told = new EmoteTold(all, who);
        this.unseen = new Unseen(told);
        if (look != null) {
            Location feet = stands.clone();
            feet.setYaw(turned);
            figure = new Body(all.plugin, feet, look, size, false, start, Emotes::mark);
            if (this.own == Own.EYES && all.draws(player)) {
                arms = new Body(all.plugin, player.getEyeLocation(), look, size, true, EmoteMoves.hands(emote).at(0), Emotes::mark);
                behind = new Body(all.plugin, back(), look, size, false, start, Emotes::mark);
            }
        }
    }

    /** How they stand now, seen from the way their body looked when it began; round and round doesn't matter. */
    private Pose stance(double whole) {
        double body = Pairs.turn(turned, who.getBodyYaw());
        return (look == null ? Pose.REST : look.stands()).sitting(sits).with(Joint.YAW, whole - body)
                .with(Joint.HEAD_TURN, Math.max(-75, Math.min(75, Pairs.turn(who.getBodyYaw(), who.getLocation().getYaw()))))
                .with(Joint.HEAD_DOWN, who.getLocation().getPitch());
    }

    /** A block behind their eyes: out of the picture from there, and right in it from behind. */
    private Location back() {
        Location l = player.getLocation();
        double yaw = Math.toRadians(l.getYaw());
        l.add(Math.sin(yaw) * size, 0, -Math.cos(yaw) * size);
        l.setPitch(0);
        return l;
    }

    /** Whether they hold something out and nobody has come yet. */
    boolean waits() {
        return emote.two() && pair == null && !alone && t > START && m >= EmoteMoves.offer(emote);
    }

    /** Whether the real one has gone and the figure moves. */
    private boolean on() {
        return t >= START;
    }

    int length() {
        return body.length();
    }

    // ---- every tick ------------------------------------------------------------------------------------------------------

    /** @return whether it goes on */
    boolean tick(long clock) {
        t++;
        if (!who.isValid() || who.isDead() || !who.getWorld().equals(stands.getWorld())
                || who.getLocation().distanceSquared(stands) > 0.3 * 0.3) {
            return false;
        }
        if (t == 1 || t % 5 == 0) {
            audience();
        }
        if (!on()) {
            return true;
        }
        for (Map.Entry<UUID, Integer> e : watch.entrySet()) {
            if (t - e.getValue() >= OVERLAP) {
                unseen.gone(e.getKey());
            }
        }
        if (told.changed()) { // they picked something up: it would hang in the air
            bare = t + 3; // when the server has told everybody of it
        }
        if (t == bare) {
            unseen.bare();
            if (player != null && (away || handless())) {
                all.hand(player, false);
            }
        }
        if (t == START) {
            if (figure != null) {
                figure.shadow();
            }
            view();
        } else if (player != null && away && !all.camera().isAway(player.getUniqueId())) {
            return false; // their eyes were brought home by the watchdog
        }
        boolean beat = advance(clock);
        if (beat) {
            EmoteBeats.beat(all, this);
        }
        if (t % STEP == 0) {
            now = pose(clock);
            int glide = t == START ? 0 : GLIDE;
            if (figure != null) {
                figure.pose(now, glide);
                figure.face(EmoteMoves.face(emote, m));
            }
            if (arms != null) {
                Pose own = EmoteMoves.hands(emote).at(m);
                arms.pose(waits() ? EmoteMoves.asking(emote, own, waited) : own, glide);
                arms.eyes(player.getEyeLocation()); // they may crouch now, or not any more
                behind.move(back(), STEP);
                behind.pose(now.plus(Joint.YAW, Pairs.turn(turned, player.getLocation().getYaw())), glide);
            }
        }
        return m <= body.length() + GLIDE;
    }

    /** One tick on, unless they wait. @return whether it is another tick of the move than the last one */
    private boolean advance(long clock) {
        if (t == START) {
            return false;
        }
        if (pair != null) {
            int to = (int) (clock - pair.start);
            boolean on = to > m;
            m = Math.max(m, to);
            return on;
        }
        if (waits()) {
            if (++waited <= WAIT) {
                return false;
            }
            nobody();
        }
        m++;
        return true;
    }

    /** Nobody came: the hand that is up waves, and the open arms close round themselves. */
    private void nobody() {
        alone = true;
        out(5);
        m = emote == Emote.FIVE ? 6 : EmoteMoves.offer(Emote.HUG);
        emote = emote == Emote.FIVE ? Emote.WAVE : Emote.SNUG;
        body = EmoteMoves.body(emote);
    }

    private void out(double ticks) {
        before = now;
        since = t;
        takes = ticks;
    }

    /** Whoever did it with them is gone: they step back to where they stand. @return whether they do; else it is simply over */
    boolean left() {
        if (!on()) {
            return false;
        }
        pair = null;
        alone = true;
        m = Math.max(m, body.length() - BACK);
        out(Math.max(1, body.length() - m));
        return true;
    }

    /** They do it together from now on. */
    void with(Pair p) {
        pair = p;
        near = null;
    }

    private Pose pose(long clock) {
        Pose p = body.at(m).sitting(sits);
        if (waits()) { // they don't stand like a statue
            p = EmoteMoves.asking(emote, p, waited);
        }
        if (before != null) {
            double k = EmoteMoves.soft((t - since) / takes);
            p = before.with(Joint.YAW, 0).towards(p, k);
            if (k >= 1) {
                before = null;
            }
        }
        double to = Pairs.turn(turned, faces);
        if (pair != null) {
            EmoteAct o = pair.not(this);
            // they step together, and back again at the end
            double how = EmoteMoves.soft((clock - pair.go) / Math.max(1.0, pair.start + EmoteMoves.offer(emote) + 3 - pair.go))
                    * (1 - EmoteMoves.soft((m - (body.length() - BACK)) / 9.0));
            p = Pairs.fit(p, emote, size, o.size, how);
            double dx = o.stands.getX() - stands.getX();
            double dz = o.stands.getZ() - stands.getZ();
            double far = Math.hypot(dx, dz);
            float yaw = far < 0.05 ? faces : Pairs.yaw(dx, dz);
            double gap = Pairs.apart(emote) * Body.PX * (size + o.size) / 2;
            // both half way; but one of ours comes all the way to whoever asked, who may be looking on from their own eyes
            double steps = (far - gap) * (player == null ? 1 : o.player == null ? 0 : 0.5) * how;
            if (far >= 0.05) {
                double angle = Math.toRadians(Pairs.turn(turned, yaw));
                p = p.plus(Joint.X, Math.sin(angle) * steps / (Body.PX * size)).plus(Joint.Z,
                        -Math.cos(angle) * steps / (Body.PX * size));
            }
            to += Pairs.turn(faces, yaw) * how;
        }
        p = p.plus(Joint.YAW, -to);
        double in = EmoteMoves.soft((t - START) / BLEND);
        if (in < 1) {
            p = start.towards(p, in);
        }
        double out = EmoteMoves.soft((m - (body.length() - BLEND)) / BLEND);
        if (out > 0) {
            p = p.towards(stance(Math.rint(p.get(Joint.YAW) / 360) * 360), out);
        }
        return p;
    }

    // ---- who sees it -----------------------------------------------------------------------------------------------------

    /** Whoever is near sees the figure from now on; whoever has no pack sees the real one, and that it moves an arm. */
    private void audience() {
        for (Player o : stands.getWorld().getPlayers()) {
            UUID id = o.getUniqueId();
            if (o.equals(player) || watch.containsKey(id) || plain.containsKey(id)
                    || o.getLocation().distanceSquared(stands) > SEEN * SEEN || !o.canSee(who)) {
                continue;
            }
            if (figure != null && all.draws(o)) {
                watch.put(id, t);
                figure.show(o, all.skirts(o));
            } else {
                plain.put(id, t);
            }
        }
    }

    /** Somebody has come in sight of the real one anew. */
    void anew(UUID viewer) {
        if (watch.containsKey(viewer)) {
            unseen.anew(viewer);
            watch.put(viewer, t);
        }
    }

    void forget(UUID viewer) {
        watch.remove(viewer);
        plain.remove(viewer);
        unseen.left(viewer);
    }

    /** Their own view of it begins. */
    private void view() {
        if (player == null) {
            return;
        }
        if (own == Own.FRONT || own == Own.SIDE) {
            if (away(own)) {
                return;
            }
            own = Own.EYES;
        }
        eyes();
    }

    /** From their own eyes: their arms in the picture instead of the game's one hand. */
    private void eyes() {
        if (figure == null || !all.draws(player)) {
            own = Own.NONE;
            return;
        }
        if (arms == null) {
            arms = new Body(all.plugin, player.getEyeLocation(), look, size, true, EmoteMoves.hands(emote).at(m), Emotes::mark);
            behind = new Body(all.plugin, back(), look, size, false, now, Emotes::mark);
        }
        all.hand(player, false);
        arms.show(player, true);
        behind.show(player, true);
    }

    /** Whether their own arms are drawn instead of the game's hand now. */
    boolean handless() {
        return own == Own.EYES && arms != null && on();
    }

    /** From outside. @return whether that works here */
    private boolean away(Own from) {
        if (figure == null || !all.draws(player) || !all.camera().works()) {
            return false;
        }
        Location at = from == Own.SIDE && pair != null ? beside() : before();
        if (at == null) {
            return false;
        }
        double high = player.getEyeHeight() / 0.85; // a thing's eyes are at 0.85 of its height: the picture doesn't sink at first
        camera = at.getWorld().spawn(at.clone().subtract(0, player.getEyeHeight(), 0), Interaction.class, x -> {
            Emotes.mark(x);
            x.setPersistent(false);
            x.setVisibleByDefault(false);
            x.setInteractionWidth(0.01f);
            x.setInteractionHeight((float) high);
            x.setResponsive(false);
            x.setRotation(at.getYaw(), at.getPitch()); // here: spawning forgets it otherwise
        });
        player.showEntity(all.plugin, camera);
        all.reach(player, false);
        away = all.camera().go(player.getUniqueId(), camera);
        if (!away) {
            all.reach(player, true);
            return false;
        }
        figure.show(player, true);
        return true;
    }

    /** A place before them with nothing in between, looking back at them; null when there is none. */
    private Location before() {
        List<Location> all = new ArrayList<>();
        for (double aside : new double[]{24, -24, 50, -50}) {
            for (double far : new double[]{2.4, 1.9}) {
                all.add(look(stands, faces + aside, far * size, 0.12 * size));
            }
        }
        return best(all);
    }

    /** A place beside the two of them. */
    private Location beside() {
        EmoteAct o = pair.not(this);
        Location mid = o.player == null ? stands.clone() : stands.clone().add(o.stands).multiply(0.5);
        float line = Pairs.yaw(o.stands.getX() - stands.getX(), o.stands.getZ() - stands.getZ());
        List<Location> all = new ArrayList<>();
        for (double side : new double[]{70, -70, 100, -100}) {
            for (double far : new double[]{2.6, 2.0}) {
                all.add(look(mid, line + side, far * Math.max(size, o.size), 0.05));
            }
        }
        return best(all);
    }

    /** The first with nothing in between, not even an animal or somebody else; if there is somebody everywhere, the first without a wall. */
    private Location best(List<Location> all) {
        List<Location> free = all.stream().filter(this::free).toList();
        return free.stream().filter(this::clear).findFirst().orElse(free.isEmpty() ? null : free.get(0));
    }

    /** So far off that way from somebody's eyes, looking back. */
    private Location look(Location feet, double yaw, double far, double up) {
        double a = Math.toRadians(yaw);
        Location l = feet.clone().add(-Math.sin(a) * far, player.getEyeHeight() + up, Math.cos(a) * far);
        l.setYaw((float) yaw + 180);
        l.setPitch((float) (4 + up * 2));
        return l;
    }

    private boolean clear(Location there) {
        Vector way = player.getEyeLocation().subtract(there).toVector();
        return there.getWorld().rayTraceEntities(there, way, way.length(), 0.5, e -> e instanceof LivingEntity && !e.equals(player)
                && (pair == null || !e.equals(pair.not(this).who)) && player.canSee(e)) == null;
    }

    private boolean free(Location there) {
        return !Emotes.blocked(player.getEyeLocation(), there.toVector(), 0.3) && there.getBlock().isPassable();
    }

    /** Somebody came to whoever asked: a high five is seen from one's own eyes, a hug from the side. */
    void met() {
        if (player == null || !on() || own == Own.NONE) {
            return;
        }
        if (emote == Emote.HUG) {
            Own was = own;
            own = Own.SIDE;
            if (was == Own.EYES) {
                noArms();
            }
            if (!away(Own.SIDE)) {
                own = away ? was : Own.EYES;
                if (own == Own.EYES) {
                    eyes();
                }
            }
        } else if (away) {
            own = Own.EYES;
            eyes(); // first: the word home says whether the game's hand is in the picture
            home();
        }
    }

    private void noArms() {
        if (arms != null) {
            arms.remove();
            behind.remove();
            arms = null;
            behind = null;
        }
    }

    private void home() {
        if (figure != null) {
            figure.hide(player);
        }
        all.camera().home(player.getUniqueId());
        all.reach(player, true);
        away = false;
    }

    // ---- for what is heard and seen with it --------------------------------------------------------------------------------

    /** Whether they see themselves from outside: then what glitters is theirs to see as well. */
    boolean outside() {
        return away;
    }

    /** A place on the figure: to its own right, up and ahead, in blocks at the usual size, as it stands in the move. */
    Location at(double right, double high, double ahead) {
        double yaw = Math.toRadians(faces);
        Location l = stands.clone();
        l.add((-Math.cos(yaw) * right - Math.sin(yaw) * ahead) * size, (sits ? high - 0.05 : high) * size,
                (-Math.sin(yaw) * right + Math.cos(yaw) * ahead) * size);
        return l;
    }

    /** What glitters round them: for the others, and for themselves only while they look on from outside. */
    void glitter(Particle what, Location at, int n, double dx, double dy, double dz, double speed) {
        for (Player p : others()) {
            p.spawnParticle(what, at, n, dx, dy, dz, speed);
        }
        if (away && !lingers(what, at)) {
            player.spawnParticle(what, at, n, dx, dy, dz, speed);
        }
    }

    /**
     * Whether it would still hang there when their eyes are back in their head, and right before them: a sparkle that is small
     * from the front fills the picture from there.
     */
    private boolean lingers(Particle what, Location at) {
        int lives = what == Particle.END_ROD ? 60 : what == Particle.FIREWORK ? 48 : what == Particle.NOTE ? 10 : 36;
        if (body.length() + GLIDE - m >= lives) {
            return false;
        }
        Vector way = at.toVector().subtract(player.getEyeLocation().toVector());
        return way.lengthSquared() < 9 && (what == Particle.FIREWORK // it sinks from over the head
                || way.angle(player.getLocation().getDirection()) < Math.toRadians(65));
    }

    void sound(Sound what, double volume, double pitch) {
        Location at = stands.clone().add(0, size, 0);
        for (Player p : others()) {
            p.playSound(at, what, SoundCategory.PLAYERS, (float) volume, (float) pitch);
        }
        if (player != null) {
            // their ears are where their eyes are: not quieter for that
            player.playSound(player, what, SoundCategory.PLAYERS, (float) volume, (float) pitch);
        }
    }

    List<Player> others() {
        return stands.getWorld().getPlayers().stream().filter(p -> watch.containsKey(p.getUniqueId())
                || plain.containsKey(p.getUniqueId())).toList();
    }

    /** For whoever has no pack: the real one's arm. */
    void swing(boolean both) {
        if (!plain.isEmpty()) {
            who.swingMainHand();
            if (both) {
                who.swingOffHand();
            }
        }
    }

    Vector ahead() {
        double yaw = Math.toRadians(faces);
        return new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    // ---- the end -----------------------------------------------------------------------------------------------------------

    /** It is over, whatever happened: the real one is there for everybody, and nothing of ours is left. */
    void end() {
        try {
            unseen.back();
        } finally {
            if (player != null) {
                if (away) {
                    all.camera().home(player.getUniqueId());
                    away = false;
                } else if (!all.camera().isAway(player.getUniqueId())) { // else their eyes are away for something else by now
                    if (own == Own.EYES && on()) {
                        all.hand(player, true);
                    }
                    if (camera != null) {
                        camera.remove(); // it never got to look through it
                    }
                }
                if (!all.camera().isAway(player.getUniqueId())) {
                    all.reach(player, true);
                }
            }
            if (figure != null) {
                figure.remove();
            }
            noArms();
        }
    }
}
