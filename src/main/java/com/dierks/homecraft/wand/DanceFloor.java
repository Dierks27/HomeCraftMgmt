package com.dierks.homecraft.wand;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Show;
import com.dierks.homecraft.wand.DanceFigure.Step;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The animals that dance now (the Dance spell), all to one clock: whoever joins falls in with the bar the others are
 * in, so several are always in time with each other. One {@link WandEffects.Running}, there only while somebody dances.
 *
 * <p>Each dance is drawn once, when it begins ({@link DanceMix}), to one of the tunes ({@link DanceTune}). Whoever joins
 * dances to the tune that is playing; when that is over and somebody dances on, the next one begins. When several dance
 * near each other they all do the same thing for a bar now and then, as a line.
 *
 * <p>It dances <b>to whoever wanded it</b>: it turns to them before its first bar, and after them when they walk round
 * it. After the bow it goes on looking at them, only one that sat, lay or hung there before turns back first.
 *
 * <p><b>How a real animal dances.</b> Its mind is put to sleep ({@code setAware(false)}: no wandering off, no fright,
 * no hunting) but its body is not: it still falls, floats, is pushed and is hurt as ever. Each tick it is given the
 * little speed that takes it to where the dance has it ({@link DanceMix}), so walls, fences and floors stop it as
 * they always do, and it is never more than a third of a block from its own spot. It hops off the ground by itself
 * and comes down by itself, never over farmland or eggs. Beside lava, fire or a berry bush it dances where it stands,
 * without a step or a hop.
 *
 * <p><b>It is always put back.</b> Before anything changes, how it was is written on it ({@link WandKeys#DANCE}).
 * {@link #end} is the one way out (the music is over, it was hit, somebody gets on it, its chunk unloads, the plugin
 * stops), and it gives the mind back first. The game saves an animal's sleeping mind with it, so after a crash in the
 * middle of a dance {@link #wake} finds the mark the moment the animal loads and does the same. (When the whole world
 * is saved they are themselves for that moment: {@link #forSaving}.) The breath of a figure
 * ({@link WandKeys#DANCE_SIZE}) is never saved at all, and an animal that is Tiny or Giant doesn't do it.
 */
final class DanceFloor implements WandEffects.Running {

    /** At most this many dance at once on the server: one more just gets the soft puff. */
    static final int MAX = 40;
    /** One tune is heard for all that dance within this distance of its first dancer. */
    private static final double EARSHOT = 20;
    /** How long it calms down before it dances (ticks). */
    private static final int CALM = 5;
    /** How long before it falls asleep a bat flies to where it will hang (ticks). */
    static final int NOD_OFF = 9;

    /** Somebody dancing. */
    private static final class Dancer {
        final Mob mob;
        final Dance dance;
        final String before;
        /** What it does, tick by tick, up to its last bar. */
        List<Step> steps = List.of();
        /** The tick of the music {@link #steps} begins with. */
        long from;
        /** What was drawn for it, and the tick that begins with: before it there may be the rest of another move. */
        DanceMix.Drawn drawn;
        long begins;
        /** What it has done of this dance before {@link #drawn}: it was wanded again. */
        List<DancePhrase> done = List.of();
        DanceMemory.Seen memory;
        /** Who it dances to, or null, and how far it is turned to them from the way it stood; and should be. */
        UUID to;
        double front;
        double toThem;
        /** How far up (or down) it hangs when it sleeps, for a bat: 9 when there is no room for that. */
        double hang;
        double hung;
        /** The tick of the music its last bar is over. */
        long until;
        /** Its own spot, and which way it stood; null until it has its feet on the ground. */
        Location home;
        /** Its mind went to sleep. */
        boolean asleep;
        int waited;
        double size = 1;
        /** How much room there is for steps to the side (0 to 1). */
        double room = 1;
        boolean hops = true;
        /** Where its steps go, and whether something that burns or pricks was there, or at its side, when it began. */
        BoundingBox reach;
        boolean reached;
        boolean touched;
        /** How far under its spot it swims, for one that has no water over it to go up in. */
        double deep;
        double sunk;
        boolean held;
        double yaw;
        double pitch;
        double lift;
        double rise;
        double squash;
        Act act;
        Show show;
        /** Since when it goes on. */
        int shown;
        /** It is in a line with others in this bar. */
        boolean line;
        /** It was asked to stop, and takes its bow. */
        boolean bows;

        Dancer(Mob mob, Dance dance, String before) {
            this.mob = mob;
            this.dance = dance;
            this.before = before;
        }
    }

    private final WandEffects fx;
    private final Map<UUID, Dancer> dancers = new LinkedHashMap<>();
    private final DanceMemory memory = new DanceMemory();
    private final List<DanceTune> heard = new ArrayList<>();
    private DanceTune tune = DanceTune.ALL.getFirst();
    /** How many lines there were, and what this one does. */
    private long lines;
    private DancePhrase line;
    /** Shy ones that stand there a moment longer after their bow, and for how many ticks yet. */
    private final Map<Mob, Integer> resting = new LinkedHashMap<>();
    private long now;
    private boolean on;

    DanceFloor(WandEffects fx) {
        this.fx = fx;
    }

    int size() {
        return dancers.size();
    }

    boolean dances(Entity e) {
        return e != null && !dancers.isEmpty() && dancers.containsKey(e.getUniqueId());
    }

    /** {@code mob} dances, and nobody in particular asked for it. */
    boolean start(Mob mob, int seconds) {
        return start(mob, seconds, null);
    }

    /**
     * {@code mob} dances for about {@code seconds}, always to the end of a bar. One that dances already does that so much
     * longer, with new moves. False when the floor is full.
     *
     * @param who the player who wants to see it, or null: it turns to them, and never does the same dance twice for them
     */
    boolean start(Mob mob, int seconds, Player who) {
        Dancer d = dancers.get(mob.getUniqueId());
        if (d == null && dancers.size() >= MAX) {
            return false;
        }
        if (d != null) {
            lookAt(d, who);
            d.bows = false;
            if (d.until - now > DanceFigure.BAR) {
                more(d, DanceRules.until(DanceRules.nextBar(now), seconds));
            } else {
                draw(d, DanceRules.nextBar(Math.max(d.until, now)), seconds); // when it has bowed: another dance
            }
            return true;
        }
        d = new Dancer(mob, Dance.of(mob.getType().name(), baby(mob)), DanceActs.before(mob));
        lookAt(d, who);
        int ready = CALM + 1 + DanceRules.turning(d.toThem);
        if (!on || dancers.isEmpty()) {
            now = -ready; // the first one starts a new tune from the top, as soon as it has calmed down and turned round
            newTune();
        }
        draw(d, DanceRules.nextBar(now + ready), seconds); // with a whole bar: till then it listens
        resting.remove(mob);
        mark(d);
        dancers.put(mob.getUniqueId(), d);
        if (!on) {
            on = true;
            fx.add(this);
        }
        return true;
    }

    private void newTune() {
        tune = DanceTune.next(ThreadLocalRandom.current(), heard);
        heard.addFirst(tune);
        if (heard.size() > DanceTune.ALL.size()) {
            heard.removeLast();
        }
    }

    private static String[] keys(Dancer d) {
        String animal = d.mob.getUniqueId().toString();
        return d.to == null ? new String[]{animal} : new String[]{animal, d.to + d.mob.getType().name()};
    }

    /** A new dance for {@code d} from {@code begins} on: none of those it, or whoever it is for, has just seen. */
    private void draw(Dancer d, long begins, int seconds) {
        int bar = DanceFigure.BAR;
        List<Step> steps = new ArrayList<>();
        long from = begins;
        if (d.until > 0) { // its bow comes first
            for (from = now; from + steps.size() < begins; ) {
                steps.add(step(d, from + steps.size()));
            }
        }
        d.until = DanceRules.until(begins, seconds);
        String[] keys = keys(d);
        d.drawn = DanceMix.draw(d.mob.getType().name(), baby(d.mob), ThreadLocalRandom.current().nextLong(), begins / bar,
                (int) ((d.until - begins) / bar) - 1, tune.mood(), memory.last(keys));
        steps.addAll(d.drawn.steps());
        d.steps = steps;
        d.from = from;
        d.begins = begins;
        d.done = List.of();
        d.memory = memory.begins(d.drawn, keys);
    }

    /**
     * {@code d} dances on up to {@code until}: all that was drawn for it stays but the big one for the end, if that has
     * not begun, and new moves come after it. So whoever keeps the button down sees it do one thing after another, and
     * not the beginnings of ten dances.
     */
    private void more(Dancer d, long until) {
        int bar = DanceFigure.BAR;
        if (until <= d.until) {
            return; // it dances as long as that already
        }
        List<Step> steps = new ArrayList<>(now < d.begins ? d.steps.subList(0, (int) (d.begins - d.from)) : List.of());
        List<DancePhrase> moves = d.drawn.phrases();
        int begun = now < d.begins ? 0 : d.drawn.begun((now - d.begins) / bar);
        // those that are over are only remembered, not danced again
        List<DancePhrase> done = new ArrayList<>(d.done);
        for (DancePhrase over : moves.subList(0, Math.max(0, begun - 1))) {
            done.add(over);
            d.begins += (long) over.length() * bar;
        }
        List<DancePhrase> stays = new ArrayList<>(moves.subList(Math.max(0, begun - 1), Math.max(begun, moves.size() - 1)));
        d.done = List.copyOf(done.subList(Math.max(0, done.size() - 20), done.size()));
        List<DancePhrase> all = new ArrayList<>(d.done);
        all.addAll(stays);
        long next = d.begins + (long) new DanceMix.Drawn(stays).bars() * bar;
        List<DanceMix.Drawn> before = new ArrayList<>(memory.last(keys(d)));
        before.remove(d.memory.dance());
        List<DancePhrase> rest = DanceMix.more(d.mob.getType().name(), baby(d.mob), ThreadLocalRandom.current().nextLong(),
                all, next / bar, (int) ((until - next) / bar) - 1, tune.mood(), before).phrases();
        stays.addAll(rest);
        all.addAll(rest);
        d.drawn = new DanceMix.Drawn(stays);
        steps.addAll(d.drawn.steps());
        d.steps = steps;
        d.from = now < d.begins ? d.from : d.begins;
        d.until = until;
        memory.was(d.memory, new DanceMix.Drawn(all));
    }

    /** Only what it really danced was seen. */
    private void remember(Dancer d) {
        if (now < d.until - DanceFigure.BAR && d.memory != null) {
            List<DancePhrase> all = new ArrayList<>(d.done);
            all.addAll(d.drawn.phrases().subList(0, now < d.begins ? 0 : d.drawn.begun((now - d.begins) / DanceFigure.BAR)));
            memory.was(d.memory, new DanceMix.Drawn(all));
        }
    }

    /** It turns to {@code who}, wherever they stand now. */
    private static void lookAt(Dancer d, Player who) {
        Location home = d.home == null ? d.mob.getLocation() : d.home;
        if (who != null && who.getWorld().equals(home.getWorld())) {
            d.to = who.getUniqueId();
            Location at = who.getLocation();
            d.toThem = DanceRules.front(d.mob.getType().name(), home.getYaw(), at.getX() - home.getX(),
                    at.getZ() - home.getZ());
        }
    }

    /** A bar begins, and they may have walked round it. */
    private static void follow(Dancer d) {
        Player p = d.to == null || d.home == null ? null : Bukkit.getPlayer(d.to);
        if (p != null && p.getWorld().equals(d.home.getWorld()) && DanceRules.follows(p.getLocation().getX() - d.home.getX(),
                p.getLocation().getZ() - d.home.getZ())) {
            double was = d.toThem;
            lookAt(d, p);
            if (Math.abs(DanceRules.turned(was, d.toThem, 360) - was) < 30) {
                d.toThem = was; // a step to the side is no reason
            }
        }
    }

    /** What {@code d} does by itself in tick {@code t} of the music. */
    private static Step step(Dancer d, long t) {
        long left = d.until - t;
        if (left <= 0) {
            return DanceMix.LISTENS.at((int) Math.floorMod(t, (long) DanceFigure.BAR)); // it turns back
        }
        if (left <= DanceFigure.BAR) {
            return d.dance.finale((int) (DanceFigure.BAR - left));
        }
        return t < d.from ? DanceMix.LISTENS.at((int) Math.floorMod(t, (long) DanceFigure.BAR))
                : d.steps.get((int) (t - d.from));
    }

    private static void mark(Dancer d) {
        d.mob.getPersistentDataContainer().set(WandKeys.DANCE, PersistentDataType.STRING, d.before);
    }

    private static boolean baby(Mob m) {
        return m instanceof Ageable a && !a.isAdult();
    }

    // ---- the music ---------------------------------------------------------------------------------------------------

    @Override
    public boolean tick(int beat) {
        List<Location> bands = new ArrayList<>(2);
        if (Math.floorMod(now, DanceFigure.BAR) == 0) {
            if (DanceTune.over(now, dancers.values().stream().mapToLong(d -> d.until).max().orElse(now) - now)) {
                newTune();
            }
            line();
            dancers.values().forEach(DanceFloor::follow);
        }
        List<DanceTune.Note> notes = now < 0 ? List.of() : tune.at(now);
        for (Dancer d : new ArrayList<>(dancers.values())) {
            try {
                if (over(d)) {
                    end(d, true);
                    if (now >= d.until) {
                        rest(d.mob);
                    }
                    continue;
                }
                if (!notes.isEmpty() && now < d.until) {
                    play(d, notes, bands);
                }
                dance(d);
            } catch (RuntimeException e) {
                end(d, false); // one that trips stops dancing; the others go on
            }
        }
        now++;
        stir();
        if (dancers.isEmpty() && resting.isEmpty()) {
            on = false;
            return false;
        }
        return true;
    }

    /** A shy one stays a moment where it bowed: she would think she had frightened it, were it off like a shot. */
    private void rest(Mob m) {
        if (m.isValid() && !m.isDead() && DanceRules.shy(m.getType().name(), m instanceof Tameable t && t.isTamed())) {
            Bukkit.getMobGoals().addGoal(m, -1, new Calm(m));
            resting.put(m, DanceRules.REST);
        }
    }

    /** Those that rest are off when their moment is over, or at once when somebody hurts them. */
    private void stir() {
        for (Mob m : new ArrayList<>(resting.keySet())) {
            int left = resting.get(m) - 1;
            if (left > 0 && m.isValid() && m.getNoDamageTicks() == 0 && m.getFireTicks() <= 0) {
                resting.put(m, left);
                if (m instanceof Rabbit) {
                    // a rabbit hops on to where it last wanted to go, whatever its goals say: so it hops on the spot
                    m.setVelocity(new Vector(0, m.getVelocity().getY(), 0));
                }
            } else {
                resting.remove(m);
                Bukkit.getMobGoals().removeGoal(m, Calm.KEY);
            }
        }
    }

    /** The clock lets go of everybody (the wand is switched off, a reload, a stop). */
    @Override
    public void end() {
        for (Dancer d : new ArrayList<>(dancers.values())) {
            end(d, true);
        }
        for (Mob m : resting.keySet()) {
            Bukkit.getMobGoals().removeGoal(m, Calm.KEY);
        }
        resting.clear();
        on = false;
    }

    /** A bar begins: is it one for all together, and who has somebody to dance it with? */
    private void line() {
        long bar = now / DanceFigure.BAR;
        List<Dancer> all = new ArrayList<>();
        for (Dancer d : dancers.values()) {
            d.line = false;
            if (DanceMix.line(bar) && !d.bows && d.home != null && now >= d.begins && DanceMix.joins(d.drawn, d.done.isEmpty(),
                    (now - d.begins) / DanceFigure.BAR)) {
                all.add(d);
            }
        }
        List<DancePhrase> beside = new ArrayList<>();
        for (Dancer d : all) {
            for (Dancer other : all) {
                d.line |= other != d && other.home.getWorld().equals(d.home.getWorld())
                        && other.home.distanceSquared(d.home) < EARSHOT * EARSHOT;
            }
            if (d.line) {
                long in = (now - d.begins) / DanceFigure.BAR;
                if (in > 0) {
                    beside.add(d.drawn.in(in - 1));
                }
                beside.add(d.drawn.in(in + 1));
            }
        }
        if (!beside.isEmpty()) {
            line = DanceMix.together(lines++, line, beside);
        }
    }

    /**
     * {@code world} is being saved: all that dance in it are themselves again for that moment, mind and all, and go on in
     * the next tick. So nobody sleeps in a backup. (The game also saves single chunks between, and says nothing of it:
     * for those there is the mark.)
     */
    void forSaving(World world) {
        for (Dancer d : dancers.values()) {
            if (d.asleep && d.mob.getWorld().equals(world)) {
                release(d.mob, d.before);
                d.asleep = false;
                d.waited = CALM;
                d.act = null;
                d.squash = 0;
            }
        }
    }

    private boolean over(Dancer d) {
        Mob m = d.mob;
        if (now >= d.until && !turnsBack(d) || !m.isValid() || m.isDead() || !m.getPassengers().isEmpty()
                || m.isInsideVehicle() || m.getFireTicks() > 0) { // burning: it runs for the water
            return true;
        }
        if (now % 5 == 0 && !fx.on(Spell.DANCE)) {
            return true;
        }
        if (now % 5 == 0 && m instanceof org.bukkit.entity.HappyGhast && stoodOn(m)) {
            return true; // it is a floor of its own: it keeps still for them
        }
        if (d.home == null) {
            return false;
        }
        Location at = m.getLocation();
        if (!at.getWorld().equals(d.home.getWorld())) {
            return true;
        }
        double off = Math.hypot(at.getX() - d.home.getX(), at.getZ() - d.home.getZ());
        if (DanceRules.carriedOff(off, at.getY() - d.home.getY())) {
            return true;
        }
        if (m.isLeashed() && m.getLeashHolder().getLocation().distanceSquared(at) > DanceRules.LEAD * DanceRules.LEAD) {
            return true; // somebody walks on with it: it goes along
        }
        if (now % 5 == 0 && DanceRules.dangerCame(fx.hazardNear(m, d.reach, WandRules.OWN_CLEARANCE),
                beside(m, 0.01), d.reached, d.touched)) {
            return true; // lava or fire comes: it needs its own mind to get away
        }
        // one that breathes air and is under water swims up for some, long before it needs to
        return m.isUnderWater() && !m.canBreatheUnderwater()
                && m.getRemainingAir() < DanceRules.enoughAir(m.getMaximumAir());
    }

    /** Whether one that is about to sit, lie or hang as before still has to turn back the way it did. */
    private boolean turnsBack(Dancer d) {
        if (d.before.equals(DanceActs.PLAIN) || d.home == null || !d.asleep || now > d.until + 2 * DanceFigure.BEAT) {
            return false;
        }
        d.to = null;
        d.toThem = 0;
        return Math.abs(DanceRules.turned(0, d.front, 180)) > 5;
    }

    /** Whether something that burns or pricks is right at its side, nearer than {@code gap}. */
    private boolean beside(Mob m, double gap) {
        return fx.hazardNear(m, m.getBoundingBox(), gap);
    }

    /** Whether a player stands on its back. */
    private static boolean stoodOn(Mob m) {
        BoundingBox box = m.getBoundingBox();
        BoundingBox back = new BoundingBox(box.getMinX(), box.getMaxY() - 0.1, box.getMinZ(), box.getMaxX(),
                box.getMaxY() + 1, box.getMaxZ());
        return !m.getWorld().getNearbyEntities(back, e -> e instanceof Player p
                && p.getGameMode() != org.bukkit.GameMode.SPECTATOR).isEmpty();
    }

    /** The tune at the first dancer of a place, a coloured note over everybody, and now and then its own call. */
    private void play(Dancer d, List<DanceTune.Note> notes, List<Location> bands) {
        Mob m = d.mob;
        Location at = m.getLocation().add(0, m.getHeight(), 0);
        World w = at.getWorld();
        boolean band = true;
        for (Location b : bands) {
            band &= !b.getWorld().equals(w) || b.distanceSquared(at) > EARSHOT * EARSHOT;
        }
        if (band) {
            bands.add(at);
            for (DanceTune.Note n : notes) {
                w.playSound(at, sound(n.voice()), SoundCategory.NEUTRAL, n.loud(), n.pitch());
            }
        }
        int inBar = (int) (now % DanceFigure.BAR);
        if (inBar % DanceFigure.BEAT == 0) {
            for (DanceTune.Note n : notes) {
                if (n.lead()) {
                    // a note's colour is its height, as over a note block
                    w.spawnParticle(Particle.NOTE, at.clone().add(0, 0.35, 0), 0, n.key() / 24.0, 0, 0, 1);
                }
            }
        }
        long bar = now / DanceFigure.BAR;
        if (bar % 2 == 1 && inBar == 3 * DanceFigure.BEAT && d.show == null) {
            DanceActs.call(m, d.dance.voice());
        }
    }

    private static Sound sound(DanceTune.Voice voice) {
        return switch (voice) {
            case XYLOPHONE -> Sound.BLOCK_NOTE_BLOCK_XYLOPHONE;
            case FLUTE -> Sound.BLOCK_NOTE_BLOCK_FLUTE;
            case BELL -> Sound.BLOCK_NOTE_BLOCK_BELL;
            case BIT -> Sound.BLOCK_NOTE_BLOCK_BIT;
            case HARP -> Sound.BLOCK_NOTE_BLOCK_HARP;
            case TRUMPET -> Sound.BLOCK_NOTE_BLOCK_TRUMPET;
            case STEEL -> Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE;
            case DIDGERIDOO -> Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO;
            case BASS -> Sound.BLOCK_NOTE_BLOCK_BASS;
            case BANJO -> Sound.BLOCK_NOTE_BLOCK_BANJO;
            case GUITAR -> Sound.BLOCK_NOTE_BLOCK_GUITAR;
            case DRUM -> Sound.BLOCK_NOTE_BLOCK_BASEDRUM;
            case SNARE -> Sound.BLOCK_NOTE_BLOCK_SNARE;
            case HAT -> Sound.BLOCK_NOTE_BLOCK_HAT;
        };
    }

    // ---- one step ----------------------------------------------------------------------------------------------------

    private void dance(Dancer d) {
        Mob m = d.mob;
        if (!d.asleep) {
            // A few ticks to calm down in, with nothing on its mind but standing still. Only its own mind takes a run
            // back (a cat that shied away): asleep at once, it would run on the spot for the whole dance.
            if (d.waited == 0) {
                Bukkit.getMobGoals().addGoal(m, -1, new Calm(m));
            }
            m.setTarget(null);
            m.getPathfinder().stopPathfinding();
            m.setJumping(false);
            if (d.waited++ < CALM) {
                return;
            }
            Bukkit.getMobGoals().removeGoal(m, Calm.KEY);
            mark(d);
            m.setAware(false);
            m.setTarget(null);
            DanceActs.rise(m);
            d.asleep = true;
            d.waited = 0;
        }
        boolean wet = m.isInWater();
        if (d.home == null) {
            // A parrot that has just taken off has no weight, and keeps none with its mind asleep: at its first hop it
            // would rise and rise.
            boolean flies = d.dance.body() == Dance.Body.WINGS || !m.hasGravity()
                    || m instanceof Parrot && !m.isOnGround() && high(m);
            if (!flies && !wet && !m.isOnGround() && (d.waited++ < 40 || Math.abs(m.getVelocity().getY()) > 0.1)) {
                return; // it comes down first
            }
            settle(d, flies || wet && !m.isOnGround());
        }
        long left = d.until - now;
        Step s = d.line ? line.at((int) (now % DanceFigure.BAR)) : step(d, now);
        boolean baby = baby(m);
        boolean can = s.act() != null && DanceRules.looksRight(d.dance.kind(), s.act(), baby)
                && !(s.act() == Act.PUFF && d.reached) && !(m instanceof Bat && s.act() == Act.NAP && d.hang > 1);
        act(d, can ? s.act() : null);
        if (m instanceof Bat) { // it flies to where it will hang before it falls asleep
            boolean naps = s.act() == Act.NAP || left > DanceFigure.BAR + NOD_OFF && step(d, now + NOD_OFF).act() == Act.NAP;
            d.hung += Math.max(-0.08, Math.min(0.08, (naps && d.hang < 1 ? d.hang : 0) - d.hung));
        }
        double size = d.size * d.room * (baby ? 1.25 : 1); // a little one's steps are big for its legs

        d.front = DanceRules.turned(d.front, d.toThem, DanceRules.TO_HER);
        // (its steps go by where its front should be, also when its face is at the other end)
        double turned = Math.toRadians(d.home.getYaw() + d.front - (d.to == null ? 0 : DanceRules.nose(d.dance.kind())));
        double sin = Math.sin(turned);
        double cos = Math.cos(turned);
        Location at = m.getLocation();
        double vx = clamp(d.home.getX() + (s.x() * cos - s.z() * sin) * size - at.getX());
        double vz = clamp(d.home.getZ() + (s.x() * sin + s.z() * cos) * size - at.getZ());
        double vy;
        if (d.held) {
            if (s.hop() > 0 && !d.reached) {
                d.rise = s.hop() * 0.45; // a hop in the water, or in the air
            }
            d.lift = Math.max(0, d.lift + d.rise);
            d.rise -= 0.03;
            d.sunk = Math.min(d.sunk + 0.04, d.deep * Math.min(1, (left - 5) / 30.0)); // and up again for the bow
            double up = d.reached ? 0 : height(d, s.y() * Math.min(1, d.size)) - Math.max(0, d.sunk);
            vy = clamp(d.home.getY() + up + d.lift + d.hung - at.getY());
        } else if (s.show() == Show.FLOAT && d.hops) {
            vy = clamp(d.home.getY() + s.y() - at.getY());
            m.setFallDistance(0); // it is set down, it doesn't fall
        } else {
            vy = m.getVelocity().getY();
            if (s.hop() > 0 && d.hops && m.isOnGround()) {
                vy = s.hop() * DanceRules.spring(m.getHeight(), baby);
                fx.hopped(m, System.currentTimeMillis() + WandRules.HOP_GUARD_MS);
            }
        }
        m.setVelocity(new Vector(vx, vy, vz));
        d.yaw = DanceRules.turned(d.yaw, s.yaw());
        d.pitch += Math.max(-14, Math.min(14, s.pitch() - d.pitch));
        m.setRotation((float) (d.home.getYaw() + d.front + d.yaw), (float) d.pitch);
        breathe(d, s.squash());
        show(d, s.show() == Show.FLOAT && !d.hops ? null : s.show());
        if (left == DanceFigure.BEAT) {
            m.getWorld().spawnParticle(Particle.HEART, at.add(0, m.getHeight() + 0.3, 0), 3, 0.3, 0.15, 0.3, 0);
        }
    }

    private static double clamp(double v) {
        return Math.max(-0.2, Math.min(0.2, v));
    }

    /** Its spot is where it stands now: how big its steps are, whether there is room for them and it may hop. */
    private void settle(Dancer d, boolean held) {
        Mob m = d.mob;
        d.home = m.getLocation();
        lookAt(d, d.to == null ? null : Bukkit.getPlayer(d.to)); // it may have turned round since
        d.held = held;
        BoundingBox box = m.getBoundingBox();
        d.size = DanceRules.stride(box.getWidthX());
        double steps = 0.36 * d.size * (baby(m) ? 1.25 : 1);
        d.reach = box.clone().expand(steps, held ? 0.7 : 0, steps, steps, 0.8, steps);
        d.reached = fx.hazardNear(m, d.reach, WandRules.OWN_CLEARANCE);
        d.touched = beside(m, 0.07); // more than it moves then, or it would seem to have come nearer
        d.hops = !d.reached && !WandSpells.overFragile(m);
        // beside a fire only as much as it takes to turn on the spot, and right beside it not even that
        d.room = d.touched ? 0 : d.reached ? 0.08 : roomy(m, box, steps, held) ? 1 : 0.15;
        if (d.dance.body() == Dance.Body.FINS && !d.reached && !watery(d, m.getHeight() + 0.6) && watery(d, -0.7)) {
            d.deep = 0.6;
        }
        if (m instanceof Bat) {
            double tall = m.getHeight();
            d.hang = 9;
            for (boolean other : new boolean[]{true, false}) {
                double to = DanceRules.hang(d.home.getY(), tall, other);
                BoundingBox way = box.clone().union(box.clone().shift(0, to, 0));
                if (tall < 1 && Math.abs(to) < 0.75 && !m.wouldCollideUsing(way)) {
                    d.hang = to;
                }
            }
        }
    }

    /** Whether the ground is so far under a bird that it would only sink, with its mind asleep. */
    private static boolean high(Mob m) {
        return !m.wouldCollideUsing(m.getBoundingBox().shift(0, -1.2, 0).union(m.getBoundingBox()));
    }

    private static boolean watery(Dancer d, double up) {
        return WandEffects.watery(d.home.clone().add(0, up, 0).getBlock());
    }

    /** Whether nothing is in the way {@code r} to every side, and the ground (for one that walks) goes on that far. */
    private static boolean roomy(Mob m, BoundingBox box, double r, boolean held) {
        BoundingBox wide = box.clone().expand(r, 0, r).shift(0, 0.05, 0);
        if (m.wouldCollideUsing(wide)) {
            return false;
        }
        if (held) {
            return true;
        }
        for (int[] to : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            // all of its underside still over something: a ledge is no place for a waltz
            double cx = box.getCenterX() + to[0] * (box.getWidthX() / 2 + r);
            double cz = box.getCenterZ() + to[1] * (box.getWidthZ() / 2 + r);
            if (!m.wouldCollideUsing(new BoundingBox(cx - 0.05, box.getMinY() - 0.6, cz - 0.05, cx + 0.05,
                    box.getMinY() - 0.02, cz + 0.05))) {
                return false;
            }
        }
        return true;
    }

    /** How far up it goes now: one that swims never comes out of the water, so there it goes down instead. */
    private static double height(Dancer d, double up) {
        if (up <= 0 || d.dance.body() != Dance.Body.FINS || d.deep > 0) {
            return up;
        }
        return watery(d, d.mob.getHeight() + 0.6) ? up : -up;
    }

    private void act(Dancer d, Act act) {
        if (act != d.act) {
            if (d.act != null) {
                DanceActs.off(d.mob, d.act);
            }
            d.act = act;
            if (act != null) {
                DanceActs.on(d.mob, act);
            }
        } else if (act != null) {
            DanceActs.hold(d.mob, act);
        }
        DanceActs.noBite(d.mob, act);
        if (act != Act.BALL && d.mob.isAware() && !DanceActs.busy(d.mob)) {
            d.mob.setAware(false); // out of its ball again
        }
    }

    private static void show(Dancer d, Show show) {
        d.shown = show == d.show ? d.shown + 1 : 0;
        d.show = show;
        if (show != null) {
            DanceShow.play(d.mob, show, d.shown);
        }
    }

    /** A hair smaller for a breath: never saved, never bigger than itself, and not for one the wand has resized. */
    private void breathe(Dancer d, double much) {
        double want = fx.sizeOf(d.mob) != null || much < 0.002 ? 0 : much;
        if (Math.abs(want - d.squash) < 0.002 && (want > 0 || d.squash == 0)) {
            return;
        }
        d.squash = want;
        AttributeInstance a = d.mob.getAttribute(Attribute.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(WandKeys.DANCE_SIZE);
        if (want > 0) {
            a.addTransientModifier(new AttributeModifier(WandKeys.DANCE_SIZE, -want,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        }
    }

    // ---- the way out -------------------------------------------------------------------------------------------------

    /**
     * {@code e}'s dance is over now, if it dances. {@code home}: back on its very spot (not for one that was just hit, or
     * is going somewhere).
     */
    void end(Entity e, boolean home) {
        Dancer d = e == null || dancers.isEmpty() ? null : dancers.get(e.getUniqueId());
        if (d != null) {
            end(d, home);
        }
    }

    /** {@code e} stops dancing: with the next beat comes the bow it always ends with. One that hasn't begun just stops. */
    void bow(Entity e) {
        Dancer d = e == null ? null : dancers.get(e.getUniqueId());
        if (d == null) {
            return;
        }
        if (d.home == null || !d.asleep) {
            end(d, true);
            return;
        }
        long over = DanceRules.bowed(now);
        if (over < d.until) {
            remember(d);
            d.until = over;
            d.line = false;
            d.bows = true;
        }
    }

    private void end(Dancer d, boolean home) {
        if (dancers.remove(d.mob.getUniqueId(), d)) {
            Mob m = d.mob;
            remember(d);
            if (home && d.home != null && m.isValid() && !m.isDead() && m.getPassengers().isEmpty()
                    && !m.isInsideVehicle()) {
                Location at = m.getLocation();
                if (at.getWorld().equals(d.home.getWorld()) && DanceRules.backHome(at.distance(d.home), d.held
                        || m.isOnGround())) {
                    Location back = d.home.clone();
                    back.setYaw(at.getYaw()); // it goes on looking at whoever it danced for
                    back.setPitch(at.getPitch());
                    m.teleport(back);
                }
            }
            release(m, d.before);
        }
    }

    /** Standing still, before everything else it might want: the moment before its mind goes to sleep. */
    private record Calm(Mob mob) implements Goal<Mob> {
        static final GoalKey<Mob> KEY = GoalKey.of(Mob.class, new NamespacedKey(WandKeys.NAMESPACE, "dance_calm"));

        @Override
        public boolean shouldActivate() {
            return true;
        }

        @Override
        public GoalKey<Mob> getKey() {
            return KEY;
        }

        @Override
        public EnumSet<GoalType> getTypes() {
            // (not TARGET as well: then the server puts it with the goals that only choose whom to go after, and it would
            // walk off all the same)
            return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
        }
    }

    /** {@code m} as it was: its mind back first, then its gestures and its size, and the mark goes last. */
    private static void release(Mob m, String before) {
        m.setAware(true);
        try {
            Bukkit.getMobGoals().removeGoal(m, Calm.KEY);
            DanceActs.putBack(m, before);
            AttributeInstance a = m.getAttribute(Attribute.SCALE);
            if (a != null) {
                a.removeModifier(WandKeys.DANCE_SIZE);
            }
        } finally {
            m.getPersistentDataContainer().remove(WandKeys.DANCE);
        }
    }

    /**
     * An animal that still carries the mark of a dance nobody plays (the server crashed in the middle of it): it is
     * given its mind back and put as it was. True when it carried one.
     */
    boolean wake(Entity e) {
        if (!(e instanceof Mob m) || dances(e)) {
            return false;
        }
        String before = m.getPersistentDataContainer().get(WandKeys.DANCE, PersistentDataType.STRING);
        if (before == null) {
            return false;
        }
        release(m, before);
        return true;
    }
}
