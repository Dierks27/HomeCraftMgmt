package com.dierks.homecraft.wand;

import com.dierks.homecraft.HomeCraftManagement;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Everything of the wand that lasts longer than the click: the things a spell shows for a moment (flowers, bubbles,
 * butterflies, a rainbow) and the three changes that must always be put back (a sheep's colour, a size, and an animal that
 * dances: {@link DanceFloor}).
 *
 * <p><b>One clock, only while something is going on.</b> A spell adds a {@link Running}; the first one starts a task
 * that ticks them all, and the task stops itself when the last one ends. With nobody casting there is no task at all.
 *
 * <p><b>What a spell shows</b> is display entities tagged {@link WandKeys#ENTITY}, never saved with their chunk, and
 * each known here while it is shown ({@link #live}). {@link #sweep} removes any tagged entity that isn't (a leftover
 * from a stopped server or a reload), at start, on a reload and whenever a chunk's entities load.
 *
 * <p><b>A size</b> is a scale modifier under the wand's own key ({@link WandKeys#SIZE}), multiplied onto whatever the
 * scale already is. The Clubhouse's Mini World and its shrinking drink do the same under their own keys, so each takes
 * off only its own and nothing is ever written to the base value.
 *
 * <p><b>On a player</b> the modifier is transient (never saved): a restart or a quit leaves them their own size
 * whatever happens here, and the game itself lays a player flat in a gap too low to stand in, so that is always safe.
 *
 * <p><b>On an animal</b> it is the other way round, because an animal can't crouch: one that walked under a
 * one-block overhang while tiny and then grew would have its head in the ceiling and smother. So an animal's size is
 * <i>saved with it</i>, modifier and mark ({@link WandKeys#SIZED}), and comes off in one place only
 * ({@link Sized#off}), which is reached only when the animal fits at its own size ({@link WandRules#comesOffNow},
 * {@link #hasRoom}). A chunk unloading, {@code /hcm reload}, a stop and a crash all just forget the clock: the
 * animal stays tiny, and the next time it is loaded {@link #sweep} finds the mark and puts it back on the clock
 * with its time already up, so it grows the first moment it has room. Nothing is ever moved to make room, and an
 * unloading animal is not touched at all.
 *
 * <p><b>Being a different size is never the reason something is hurt.</b> Room is not only walls: a body is never
 * grown into lava, fire, a cactus or a berry bush ({@link #hazardNear}), and a Giant that comes near one goes back to
 * its own size at once. A tiny one standing in water that is shallow for its own size doesn't drown
 * ({@link #shallowForOwnSize}); walls and crowds don't squeeze a resized one ({@code WandListener.onHurt}); a resized
 * animal gets its own size back before anyone rides it ({@link #ownSizeFor}).
 *
 * <p><b>A rainbow sheep</b> has its own colour written on it ({@link WandKeys#SHEEP}) before its first colour changes,
 * and gets it back when the minute is up, when it is sheared, dyed or fed, when it dies (its wool drops in its own
 * colour), when the wand stops, and, should the server stop in between, the next time its chunk loads.
 */
public final class WandEffects {

    /** Something a spell started that goes on for a while. */
    interface Running {
        /** One tick. {@code beat} counts this effect's own ticks from 0. False: it is over ({@link #end} follows). */
        boolean tick(int beat);

        /** It is over, one way or another: whatever it showed goes, whatever it changed is put back. */
        void end();
    }

    private static final class Slot {
        final Running running;
        int beat;

        Slot(Running running) {
            this.running = running;
        }
    }

    /** At most this many things shown at once across the server: past it a spell is sparkles only. */
    static final int MAX_LIVE = 400;

    private final HomeCraftManagement plugin;
    private final List<Slot> running = new ArrayList<>();
    private final List<Slot> starting = new ArrayList<>();
    /** Every entity a spell is showing now. */
    private final Set<UUID> live = new HashSet<>();
    /** The sizes the wand gave: the animal's or player's id to its size. */
    private final Map<UUID, Sized> sized = new HashMap<>();
    /** The rainbow sheep. */
    private final Map<UUID, Rainbow> rainbows = new HashMap<>();
    /** Who floated, and until when a fall doesn't hurt them (ms). */
    private final Map<UUID, Long> floaters = new HashMap<>();
    /** Whose slow fall is the Float spell's own (and no potion of theirs), and until when (ms). */
    private final Map<UUID, Long> feathers = new HashMap<>();
    /** The animals Happy Hop lifted, and until when what they land on is safe from them (ms). */
    private final Map<UUID, Long> hoppers = new HashMap<>();
    /** The animals that dance. */
    private final DanceFloor floor = new DanceFloor(this);
    private BukkitTask task;
    private boolean ticking;

    WandEffects(HomeCraftManagement plugin) {
        this.plugin = plugin;
    }

    /** The bubbles that wash spells off. */
    private final WandWash wash = new WandWash(this);

    WandWash wash() {
        return wash;
    }

    /** The animals that dance now. */
    DanceFloor floor() {
        return floor;
    }

    /** Whether the wand and {@code spell} are switched on. */
    boolean on(Spell spell) {
        return plugin.wand() != null && plugin.wand().settings().on(spell);
    }

    // ---- the clock ---------------------------------------------------------------------------------------------------

    /** Start {@code r}; the clock starts with the first. */
    void add(Running r) {
        (ticking ? starting : running).add(new Slot(r));
        if (task == null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }
    }

    private void tick() {
        ticking = true;
        try {
            for (Iterator<Slot> it = running.iterator(); it.hasNext(); ) {
                Slot s = it.next();
                boolean on;
                try {
                    on = s.running.tick(s.beat++);
                } catch (RuntimeException e) {
                    on = false; // a spell that trips is over, and tidied up below
                }
                if (!on) {
                    it.remove();
                    endQuietly(s.running);
                }
            }
        } finally {
            ticking = false;
        }
        running.addAll(starting);
        starting.clear();
        if (running.isEmpty() && task != null) {
            task.cancel();
            task = null;
        }
    }

    private void endQuietly(Running r) {
        try {
            r.end();
        } catch (RuntimeException e) {
            plugin.getLogger().fine("Wand: an effect did not end cleanly: " + e);
        }
    }

    /**
     * Everything ends now: what is shown goes, every sheep is its own colour, and every size comes off that safely
     * can. An animal that is tiny somewhere it doesn't fit at its own size keeps its size and its mark
     * ({@link Sized#end}); {@link #sweep} takes it up again. The clock stops.
     */
    void stopAll() {
        List<Slot> all = new ArrayList<>(running);
        all.addAll(starting);
        running.clear();
        starting.clear();
        for (Slot s : all) {
            endQuietly(s.running);
        }
        for (Sized s : new ArrayList<>(sized.values())) {
            s.end();
        }
        sized.clear();
        hoppers.clear();
        for (Rainbow r : new ArrayList<>(rainbows.values())) {
            r.restore();
        }
        rainbows.clear();
        floaters.clear();
        feathers.clear();
        wash.clear();
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** How many effects are running, things are shown, sizes are on, sheep are rainbows and animals dance (the status line). */
    int[] counts() {
        return new int[]{running.size() + starting.size(), live.size(), sized.size(), rainbows.size(),
                floor.size()};
    }

    // ---- what a spell shows ------------------------------------------------------------------------------------------

    /** Whether there is room for more things to be shown. */
    boolean roomFor(int more) {
        return live.size() + more <= MAX_LIVE;
    }

    /**
     * Spawn something a spell shows: tagged, never saved, known here until {@link #remove}. Null when it couldn't be
     * spawned.
     */
    <T extends Display> T show(Location at, Class<T> type, Consumer<T> setup) {
        World w = at.getWorld();
        if (w == null) {
            return null;
        }
        try {
            T made = w.spawn(at, type, e -> {
                e.setPersistent(false);
                e.getPersistentDataContainer().set(WandKeys.ENTITY, PersistentDataType.BYTE, (byte) 1);
                setup.accept(e);
            });
            live.add(made.getUniqueId());
            return made;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** {@link #show} for these players' eyes only (a picture only pack players can draw, a new spell's fanfare). */
    <T extends Display> T showTo(Collection<? extends Player> viewers, Location at, Class<T> type, Consumer<T> setup) {
        T made = show(at, type, e -> {
            e.setVisibleByDefault(false);
            setup.accept(e);
        });
        if (made != null) {
            for (Player p : viewers) {
                try {
                    p.showEntity(plugin, made);
                } catch (RuntimeException ignored) {
                    // they just don't see it
                }
            }
        }
        return made;
    }

    /** Take away something a spell showed. */
    void remove(Entity e) {
        if (e != null) {
            live.remove(e.getUniqueId());
            try {
                e.remove();
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
    }

    /**
     * Look over {@code entities} (a chunk's as they load, a world's at start): a wand entity nobody is showing is
     * removed; a sheep still carrying its own colour from a rainbow nobody is running gets it back; an animal still
     * carrying a size nobody is timing goes back on the clock, to get its own size the moment it fits; one still
     * carrying a dance nobody plays gets its mind back.
     *
     * @return how many were tidied
     */
    int sweep(Collection<? extends Entity> entities) {
        int tidied = 0;
        for (Entity e : entities) {
            try {
                if (e instanceof Display) {
                    if (!live.contains(e.getUniqueId())
                            && e.getPersistentDataContainer().has(WandKeys.ENTITY, PersistentDataType.BYTE)) {
                        e.remove();
                        tidied++;
                    }
                    continue;
                }
                if (e instanceof Sheep sheep && !rainbows.containsKey(e.getUniqueId())
                        && sheep.getPersistentDataContainer().has(WandKeys.SHEEP, PersistentDataType.STRING)) {
                    restore(sheep);
                    tidied++;
                }
                if (floor.wake(e)) {
                    tidied++;
                }
                if (e instanceof LivingEntity l && !(e instanceof Player) && !sized.containsKey(e.getUniqueId())
                        && l.getPersistentDataContainer().has(WandKeys.SIZED, PersistentDataType.STRING)) {
                    adopt(l);
                    tidied++;
                }
            } catch (RuntimeException ignored) {
                // an entity that can't be read is left alone
            }
        }
        return tidied;
    }

    // ---- floating ----------------------------------------------------------------------------------------------------

    /** {@code p} floated: a fall doesn't hurt them until {@code untilMs}. */
    void floated(Player p, long untilMs) {
        floaters.put(p.getUniqueId(), untilMs);
    }

    /** Whether a fall now is the end of a float (and forgets it: one landing). */
    boolean landsSoftly(UUID player, long now) {
        Long until = floaters.remove(player);
        return until != null && now <= until;
    }

    void forget(UUID player) {
        floaters.remove(player);
        feathers.remove(player);
    }

    /** The slow fall {@code p} has now is the spell's, until {@code untilMs}. */
    void feather(Player p, long untilMs) {
        feathers.put(p.getUniqueId(), untilMs);
    }

    /** Whether {@code p} is in the air on the Float spell's feather. */
    @SuppressWarnings("deprecation") // (what the client says of its feet is good enough here)
    boolean floats(Player p) {
        Long until = feathers.get(p.getUniqueId());
        return until != null && System.currentTimeMillis() < until && !p.isOnGround() && !p.isInsideVehicle()
                && p.hasPotionEffect(PotionEffectType.SLOW_FALLING);
    }

    /** The feather is gone; whatever fall is left doesn't hurt. */
    void unfloat(Player p) {
        if (feathers.remove(p.getUniqueId()) != null) {
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            floated(p, System.currentTimeMillis() + 10_000L);
        }
    }

    // ---- hopping -----------------------------------------------------------------------------------------------------

    /** Happy Hop lifted {@code animal}: until {@code untilMs} nothing it lands on is trampled or changed by it. */
    void hopped(Entity animal, long untilMs) {
        long now = System.currentTimeMillis();
        hoppers.values().removeIf(until -> until < now);
        hoppers.put(animal.getUniqueId(), untilMs);
    }

    /** Whether {@code e} is in the air (or just down) from a Happy Hop. */
    boolean hopping(Entity e) {
        if (hoppers.isEmpty() || e == null) {
            return false;
        }
        Long until = hoppers.get(e.getUniqueId());
        if (until == null) {
            return false;
        }
        if (System.currentTimeMillis() > until) {
            hoppers.remove(e.getUniqueId());
            return false;
        }
        return true;
    }

    // ---- sizes -------------------------------------------------------------------------------------------------------

    /** A size the wand gave. */
    final class Sized implements Running {
        final UUID id;
        final Spell spell;
        final boolean self;
        /** Not a player: its size is saved with it, and comes off only where it fits. */
        final boolean animal;
        final UUID world;
        long until;
        private boolean off;

        Sized(LivingEntity target, Spell spell, boolean self, long until) {
            this.id = target.getUniqueId();
            this.spell = spell;
            this.self = self;
            this.animal = !(target instanceof Player);
            this.world = target.getWorld().getUID();
            this.until = until;
        }

        private LivingEntity target() {
            Entity e = Bukkit.getEntity(id);
            return e instanceof LivingEntity l ? l : null;
        }

        @Override
        public boolean tick(int beat) {
            if (off) {
                return false;
            }
            boolean giant = spell == Spell.GIANT;
            if (beat % 5 != 0 && !(giant && beat % 2 == 0)) {
                return true;
            }
            LivingEntity t = target();
            boolean present = t != null && t.isValid() && (!(t instanceof Player p) || p.isOnline());
            if (giant && present && (hazardNear(t, t.getBoundingBox(), WandRules.GIANT_CLEARANCE)
                    || (animal && t instanceof org.bukkit.entity.Mob mob && mob.getTarget() != null))) {
                // a giant by the fire, or a giant dog that goes after something: its own size again at once,
                // before being big can burn it or lend it a longer reach
                off(t);
                return false;
            }
            if (beat % 5 != 0) {
                return true;
            }
            WandRules.SizeEnd why = WandRules.sizeEnds(System.currentTimeMillis(), until, present,
                    t != null && t.isDead(), t != null && t.getWorld().getUID().equals(world),
                    t instanceof Player p && plugin.wand() != null && plugin.wand().inGame(p),
                    plugin.wand() != null && plugin.wand().settings().on(spell));
            if (why == null) {
                return true;
            }
            if (why == WandRules.SizeEnd.GONE && animal) {
                forget(); // unloading or unloaded: not touched; its saved mark brings it back to the clock
                return false;
            }
            if (!WandRules.comesOffNow(why, spell, t == null || hasRoom(t, 1.0, this), animal)) {
                return true; // no room to grow here: it waits, as long as it takes
            }
            off(t);
            return false;
        }

        /** It is washed off: its time is up now, and it comes off as it always does, where there is room. */
        void washed() {
            until = 0;
        }

        /**
         * The clock is letting go of it (everything stops, or its tick tripped): the size comes off if that is safe
         * here and now, and otherwise an animal keeps it, with its mark, for {@link #sweep} to find.
         */
        @Override
        public void end() {
            if (off) {
                return;
            }
            LivingEntity t = target();
            if (animal && (t == null || !t.isValid() || !WandRules.comesOffNow(WandRules.SizeEnd.STOPPED, spell,
                    hasRoom(t, 1.0, this), true))) {
                forget();
                return;
            }
            off(t);
        }

        /** Off the clock without touching the animal: it keeps its size and its mark. */
        void forget() {
            off = true;
            sized.remove(id, this);
        }

        /** The size off, with a little puff when it was there. Safe to call twice. Only where there is room. */
        void off() {
            off(target());
        }

        /** {@link #off()} for a target already in hand (one leaving: it may not be found by its id any more). */
        void off(LivingEntity t) {
            if (off) {
                return;
            }
            off = true;
            sized.remove(id, this);
            if (t != null && unscale(t)) {
                WandSpells.puff(t);
            }
        }
    }

    /** The wand's size on {@code e} now, or null. */
    Sized sizeOf(Entity e) {
        return e == null ? null : sized.get(e.getUniqueId());
    }

    /**
     * Give {@code target} the size of {@code spell} until {@code until} (ms); any size the wand gave before goes.
     * An animal's is saved with it, under its mark; a player's never is.
     */
    void resize(LivingEntity target, Spell spell, boolean self, long until) {
        Sized before = sized.get(target.getUniqueId());
        if (before != null) {
            before.off = true; // replaced: no puff, the new size follows at once
            sized.remove(target.getUniqueId());
        }
        AttributeInstance a = target.getAttribute(Attribute.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(WandKeys.SIZE);
        AttributeModifier size = new AttributeModifier(WandKeys.SIZE, WandRules.modifier(WandRules.scale(spell, self)),
                AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY);
        if (target instanceof Player) {
            a.addTransientModifier(size);
        } else {
            target.getPersistentDataContainer().set(WandKeys.SIZED, PersistentDataType.STRING, spell.id());
            a.addModifier(size);
        }
        Sized now = new Sized(target, spell, self, until);
        sized.put(target.getUniqueId(), now);
        add(now);
    }

    /**
     * An animal found carrying a size nobody is timing (its chunk unloaded, the plugin reloaded, the server stopped
     * or crashed while it was sized): back on the clock with its time already up, so it gets its own size the first
     * moment it fits. A mark with no size behind it just goes.
     */
    private void adopt(LivingEntity animal) {
        double scale = wandScale(animal);
        if (scale == 1.0) {
            unscale(animal); // a mark with no size behind it
            return;
        }
        // what it carries is told from the modifier itself; the mark only says "look at me"
        Sized again = new Sized(animal, scale < 1.0 ? Spell.TINY : Spell.GIANT, false, 0L);
        sized.put(animal.getUniqueId(), again);
        add(again);
    }

    /**
     * A tiny animal's size goes from {@code from} to what it is turning into ({@code to}: a sheared mooshroom's cow),
     * so it doesn't come out full size in a gap it only fitted into tiny. The new one is taken onto the clock a tick
     * later, once it is in the world, and grows where it fits. A giant's size is not carried: smaller always fits,
     * and what it turns into (a pig struck by lightning) may be nothing the wand would ever make bigger.
     */
    void carry(LivingEntity from, LivingEntity to) {
        try {
            AttributeInstance had = from.getAttribute(Attribute.SCALE);
            AttributeModifier size = had == null ? null : had.getModifier(WandKeys.SIZE);
            String mark = from.getPersistentDataContainer().get(WandKeys.SIZED, PersistentDataType.STRING);
            AttributeInstance a = to.getAttribute(Attribute.SCALE);
            if (size == null || size.getAmount() >= 0 || mark == null || a == null || to instanceof Player) {
                return;
            }
            a.removeModifier(WandKeys.SIZE);
            a.addModifier(new AttributeModifier(WandKeys.SIZE, size.getAmount(),
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
            to.getPersistentDataContainer().set(WandKeys.SIZED, PersistentDataType.STRING, mark);
            Sized old = sized.get(from.getUniqueId());
            if (old != null) {
                old.forget();
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (to.isValid() && !sized.containsKey(to.getUniqueId())) {
                    sweep(List.of(to));
                }
            });
        } catch (RuntimeException e) {
            plugin.getLogger().fine("Wand: a size could not be carried over: " + e);
        }
    }

    /**
     * Take the wand's size off {@code target} now, whatever it was. For a player only (a quit, a death, another
     * world, a game): the game keeps a player safe in a low gap. An animal's size comes off through its clock.
     */
    void unsize(LivingEntity target) {
        Sized s = sized.get(target.getUniqueId());
        if (s != null) {
            s.off(target);
        }
        unscale(target);
    }

    /**
     * {@code animal} gets its own size back now if it fits (somebody is getting on it); false when it carries the
     * wand's size and there is no room to take it off, so it must not be ridden yet.
     */
    boolean ownSizeFor(LivingEntity animal) {
        if (!scaled(animal)) {
            return true;
        }
        Sized s = sized.get(animal.getUniqueId());
        if (s == null) {
            sweep(List.of(animal));
            s = sized.get(animal.getUniqueId());
        }
        if (s == null ? !hasRoomAtOwnSize(animal) : !hasRoom(animal, 1.0, s)) {
            return false;
        }
        if (s != null) {
            s.off(animal);
        } else {
            unscale(animal);
        }
        return true;
    }

    /** The wand's own modifier and mark off; true when the modifier was on. Never touches anyone else's. */
    static boolean unscale(LivingEntity target) {
        try {
            if (!(target instanceof Player)) {
                target.getPersistentDataContainer().remove(WandKeys.SIZED);
            }
            AttributeInstance a = target.getAttribute(Attribute.SCALE);
            if (a == null || a.getModifier(WandKeys.SIZE) == null) {
                return false;
            }
            a.removeModifier(WandKeys.SIZE);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Whether {@code e} carries the wand's size now. */
    static boolean scaled(Entity e) {
        return wandScale(e) != 1.0;
    }

    /** What the wand's modifier multiplies {@code e}'s size by now: 0.5 for Tiny, 1 for none. */
    static double wandScale(Entity e) {
        try {
            if (!(e instanceof LivingEntity l)) {
                return 1.0;
            }
            AttributeInstance a = l.getAttribute(Attribute.SCALE);
            AttributeModifier m = a == null ? null : a.getModifier(WandKeys.SIZE);
            double scale = m == null ? 1.0 : 1.0 + m.getAmount();
            return scale > 0 ? scale : 1.0;
        } catch (RuntimeException ex) {
            return 1.0;
        }
    }

    /**
     * Whether {@code target} has room to be {@code wandScale} times its own size where it stands (1: with the wand's
     * modifier off): its box, grown about its feet, touches no block, and reaches nothing that hurts without being
     * touched ({@link #hazardNear}). {@code having} is the size it has from the wand now, or null.
     */
    boolean hasRoom(LivingEntity target, double wandScale, Sized having) {
        return hasRoom(target, wandScale, having == null ? 1.0 : WandRules.scale(having.spell, having.self));
    }

    /** {@link #hasRoom} at its own size, for an animal whose size nobody is timing: told from the modifier itself. */
    private boolean hasRoomAtOwnSize(LivingEntity target) {
        return hasRoom(target, 1.0, wandScale(target));
    }

    private boolean hasRoom(LivingEntity target, double wandScale, double now) {
        try {
            double factor = wandScale / now;
            if (factor <= 1.0) {
                return true; // smaller always fits
            }
            BoundingBox box = target.getBoundingBox();
            double cx = box.getCenterX();
            double cz = box.getCenterZ();
            double halfX = box.getWidthX() / 2 * factor;
            double halfZ = box.getWidthZ() / 2 * factor;
            double height = box.getHeight() * factor;
            // a hair in from the floor and the sides, so standing on a block or beside a wall is not "touching" it
            BoundingBox grown = new BoundingBox(cx - halfX + 0.02, box.getMinY() + 0.05, cz - halfZ + 0.02,
                    cx + halfX - 0.02, box.getMinY() + height, cz + halfZ - 0.02);
            if (target.wouldCollideUsing(grown)) {
                return false;
            }
            return !hazardNear(target, grown, wandScale > 1.0 ? WandRules.GIANT_CLEARANCE : WandRules.OWN_CLEARANCE);
        } catch (RuntimeException | LinkageError e) {
            // Can't tell. A player is safe either way (the game lays them flat); an animal growing back is the one
            // that could smother, so that waits.
            return target instanceof Player || wandScale > 1.0;
        }
    }

    /**
     * Whether anything that hurts without being bumped into ({@link WandRules#hurtsWithoutTouching}: lava, fire, a
     * cactus, a berry bush) is in {@code box} or within {@code clearance} of its sides and top.
     */
    boolean hazardNear(LivingEntity target, BoundingBox box, double clearance) {
        try {
            World w = target.getWorld();
            int x0 = (int) Math.floor(box.getMinX() - clearance);
            int x1 = (int) Math.floor(box.getMaxX() + clearance);
            int y0 = (int) Math.floor(box.getMinY() - 0.1);
            int y1 = (int) Math.floor(box.getMaxY() + clearance);
            int z0 = (int) Math.floor(box.getMinZ() - clearance);
            int z1 = (int) Math.floor(box.getMaxZ() + clearance);
            if ((long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1) > 2_000) {
                return false; // nothing the wand sizes is this big
            }
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }
                    for (int y = Math.max(y0, w.getMinHeight()); y <= Math.min(y1, w.getMaxHeight() - 1); y++) {
                        if (WandRules.hurtsWithoutTouching(w.getBlockAt(x, y, z).getType().name())) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Whether {@code e} is under water only because the wand made it smaller: at its own size its eyes would be out
     * (a pond one block deep). Then it doesn't drown ({@link WandRules#sparedDrowning}).
     */
    boolean shallowForOwnSize(LivingEntity e) {
        try {
            double scale = wandScale(e);
            if (scale >= 1.0) {
                return false;
            }
            Location eyes = e.getLocation().add(0, e.getEyeHeight() / scale, 0);
            return WandRules.sparedDrowning(scale, watery(eyes.getBlock()));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    static boolean watery(org.bukkit.block.Block b) {
        return switch (b.getType()) {
            case WATER, BUBBLE_COLUMN, KELP, KELP_PLANT, SEAGRASS, TALL_SEAGRASS -> true;
            default -> b.getBlockData() instanceof org.bukkit.block.data.Waterlogged wet && wet.isWaterlogged();
        };
    }

    // ---- the rainbow sheep -------------------------------------------------------------------------------------------

    /** A sheep being a rainbow. */
    final class Rainbow implements Running {
        final UUID id;
        final long until;
        private boolean over;

        Rainbow(Sheep sheep, long until) {
            this.id = sheep.getUniqueId();
            this.until = until;
        }

        private Sheep sheep() {
            return Bukkit.getEntity(id) instanceof Sheep s ? s : null;
        }

        @Override
        public boolean tick(int beat) {
            if (over) {
                return false;
            }
            if (beat % 8 != 0) {
                return true;
            }
            Sheep s = sheep();
            boolean present = s != null && s.isValid();
            if (WandRules.rainbowEnds(System.currentTimeMillis(), until, present, s != null && s.isDead(),
                    plugin.wand() != null && plugin.wand().settings().on(Spell.RAINBOW_SHEEP))) {
                return false;
            }
            s.setColor(WandRules.rainbow(beat / 8));
            return true;
        }

        @Override
        public void end() {
            restore();
        }

        /** Its own colour back, and the mark off. Safe to call twice. */
        void restore() {
            backTo(sheep());
        }

        /** {@link #restore()} for a sheep already in hand (one unloading: it may not be found by its id any more). */
        void backTo(Sheep s) {
            if (over) {
                return;
            }
            over = true;
            rainbows.remove(id, this);
            if (s != null) {
                WandEffects.restore(s);
            }
        }
    }

    /** Whether {@code sheep} is a rainbow now. */
    boolean rainbow(Entity sheep) {
        return sheep != null && rainbows.containsKey(sheep.getUniqueId());
    }

    /** Make {@code sheep} a rainbow until {@code until} (ms): its own colour is written on it first. */
    void rainbow(Sheep sheep, long until) {
        Rainbow before = rainbows.remove(sheep.getUniqueId());
        if (before != null) {
            before.over = true; // the new minute takes over; the colour written on the sheep stays its own
        }
        String stored = sheep.getPersistentDataContainer().get(WandKeys.SHEEP, PersistentDataType.STRING);
        sheep.getPersistentDataContainer().set(WandKeys.SHEEP, PersistentDataType.STRING,
                WandRules.sheepKeeps(stored, sheep.getColor()));
        Rainbow now = new Rainbow(sheep, until);
        rainbows.put(sheep.getUniqueId(), now);
        add(now);
    }

    /** End {@code sheep}'s rainbow now (sheared, fed, dead, unloading): its own colour is back before anything reads it. */
    void endRainbow(Entity sheep) {
        Rainbow r = sheep == null ? null : rainbows.get(sheep.getUniqueId());
        if (r != null) {
            r.backTo(sheep instanceof Sheep s ? s : null);
        }
        if (sheep instanceof Sheep s) {
            restore(s); // whatever the clock knew: a sheep carrying its own colour gets it back
        }
    }

    /** A dye on a rainbow sheep: that colour is its own from now on, and the rainbow is over. */
    void dyed(Sheep sheep, DyeColor colour) {
        if (!sheep.getPersistentDataContainer().has(WandKeys.SHEEP, PersistentDataType.STRING)) {
            return;
        }
        sheep.getPersistentDataContainer().set(WandKeys.SHEEP, PersistentDataType.STRING, colour.name());
        endRainbow(sheep);
    }

    /** The colour written on {@code sheep}, or null when it carries none. */
    static DyeColor ownColour(Sheep sheep) {
        try {
            return WandRules.sheepColour(sheep.getPersistentDataContainer().get(WandKeys.SHEEP,
                    PersistentDataType.STRING));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Give {@code sheep} the colour written on it and take the mark off; a sheep without the mark is left alone. */
    static void restore(Sheep sheep) {
        try {
            if (!sheep.getPersistentDataContainer().has(WandKeys.SHEEP, PersistentDataType.STRING)) {
                return;
            }
            DyeColor own = ownColour(sheep);
            if (own != null) {
                sheep.setColor(own);
            }
            sheep.getPersistentDataContainer().remove(WandKeys.SHEEP);
        } catch (RuntimeException ignored) {
            // the mark stays, and the next load tries again
        }
    }
}
