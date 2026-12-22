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
 * butterflies, a rainbow) and the two changes that must always be put back (a sheep's colour, a size).
 *
 * <p><b>One clock, only while something is going on.</b> A spell adds a {@link Running}; the first one starts a task
 * that ticks them all, and the task stops itself when the last one ends. With nobody casting there is no task at all.
 *
 * <p><b>What a spell shows</b> is display entities tagged {@link WandKeys#ENTITY}, never saved with their chunk, and
 * each known here while it is shown ({@link #live}). {@link #sweep} removes any tagged entity that isn't (a leftover
 * from a stopped server or a reload), at start, on a reload and whenever a chunk's entities load.
 *
 * <p><b>A size</b> is a transient scale modifier under the wand's own key ({@link WandKeys#SIZE}), multiplied onto
 * whatever the scale already is. The Clubhouse's Mini World and its shrinking drink do the same under their own keys,
 * so each takes off only its own and nothing is ever written to the base value. A transient modifier is never saved,
 * so a restart, a quit or an unloaded chunk leaves the animal or the player their own size whatever happens here; the
 * rest of the ways out are {@link WandRules#sizeEnds}.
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
    private BukkitTask task;
    private boolean ticking;

    WandEffects(HomeCraftManagement plugin) {
        this.plugin = plugin;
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

    /** Everything ends now: what is shown goes, every sheep and every size is put back. The clock stops. */
    void stopAll() {
        List<Slot> all = new ArrayList<>(running);
        all.addAll(starting);
        running.clear();
        starting.clear();
        for (Slot s : all) {
            endQuietly(s.running);
        }
        for (Sized s : new ArrayList<>(sized.values())) {
            s.off();
        }
        sized.clear();
        for (Rainbow r : new ArrayList<>(rainbows.values())) {
            r.restore();
        }
        rainbows.clear();
        floaters.clear();
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** How many effects are running, things are shown, sizes are on and sheep are rainbows (the status line). */
    int[] counts() {
        return new int[]{running.size() + starting.size(), live.size(), sized.size(), rainbows.size()};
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
     * removed; a sheep still carrying its own colour from a rainbow nobody is running gets it back.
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
                } else if (e instanceof Sheep sheep && !rainbows.containsKey(e.getUniqueId())
                        && sheep.getPersistentDataContainer().has(WandKeys.SHEEP, PersistentDataType.STRING)) {
                    restore(sheep);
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
    }

    // ---- sizes -------------------------------------------------------------------------------------------------------

    /** A size the wand gave. */
    final class Sized implements Running {
        final UUID id;
        final Spell spell;
        final boolean self;
        final UUID world;
        final long until;
        private boolean off;

        Sized(LivingEntity target, Spell spell, boolean self, long until) {
            this.id = target.getUniqueId();
            this.spell = spell;
            this.self = self;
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
            if (beat % 5 != 0) {
                return true;
            }
            LivingEntity t = target();
            boolean present = t != null && t.isValid() && (!(t instanceof Player p) || p.isOnline());
            WandRules.SizeEnd why = WandRules.sizeEnds(System.currentTimeMillis(), until, present,
                    t != null && t.isDead(), t != null && t.getWorld().getUID().equals(world),
                    t instanceof Player p && plugin.wand() != null && plugin.wand().inGame(p),
                    plugin.wand() != null && plugin.wand().settings().on(spell));
            if (why == null) {
                return true;
            }
            return !WandRules.comesOffNow(why, spell, t == null || hasRoom(t, 1.0, this));
        }

        @Override
        public void end() {
            off();
        }

        /** The modifier off, with a little puff when it was there. Safe to call twice. */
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

    /** Give {@code target} the size of {@code spell} until {@code until} (ms); any size the wand gave before goes. */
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
        a.addTransientModifier(new AttributeModifier(WandKeys.SIZE, WandRules.modifier(WandRules.scale(spell, self)),
                AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        Sized now = new Sized(target, spell, self, until);
        sized.put(target.getUniqueId(), now);
        add(now);
    }

    /** Take the wand's size off {@code target} now, whatever it was (a quit, a death, another world, a game). */
    void unsize(LivingEntity target) {
        Sized s = sized.get(target.getUniqueId());
        if (s != null) {
            s.off(target);
        }
        unscale(target);
    }

    /** The wand's own modifier off; true when it was on. Never touches anyone else's. */
    static boolean unscale(LivingEntity target) {
        try {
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
        try {
            if (!(e instanceof LivingEntity l)) {
                return false;
            }
            AttributeInstance a = l.getAttribute(Attribute.SCALE);
            return a != null && a.getModifier(WandKeys.SIZE) != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * Whether {@code target} has room to be {@code wandScale} times its own size where it stands (1: with the wand's
     * modifier off): its box, grown about its feet, touches no block. {@code having} is the size it has from the wand
     * now, or null.
     */
    boolean hasRoom(LivingEntity target, double wandScale, Sized having) {
        try {
            double now = having == null ? 1.0 : WandRules.scale(having.spell, having.self);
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
            return !target.wouldCollideUsing(grown);
        } catch (RuntimeException | LinkageError e) {
            return true; // can't tell: as before
        }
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
