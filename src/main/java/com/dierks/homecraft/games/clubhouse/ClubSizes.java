package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * How big everybody in the Clubhouse is, in one place. The pink potion makes a mouse of whoever drinks it
 * ({@value #MOUSE} of their size: a hole one block high is a doorway), and so do the Mini World and Mouse Town of whoever
 * is in them; the potion in one of those two makes a crumb ({@value #CRUMB}), as it always has. Never smaller, and a
 * crumb nowhere else: the smaller an eye the nearer it gets to a wall, and at that size a wide view looks into walls.
 *
 * <p><b>Out of a small place one is oneself again</b> (0.75.2; the owner: "you stay shrunk in the main clubhouse unless you eat
 * the cake"): whoever walks out of the Mini World or comes home from Mouse Town has no potion in them any more. Drunk out in
 * the Clubhouse it lasts its time, for the mouse holes there.
 *
 * <p><b>Nobody grows in a wall.</b> Shrinking is at once. Growing waits until there is room: where they stand, or in the
 * middle of their own block, off the wall they lean on; in a hole one block high they stay small, however long the potion
 * has been over (nobody is pushed out of a hiding place), and grow as they come out. Whoever leaves the Clubhouse is taken out of the hole first
 * ({@link Clubhouse#outOfMouseHouse}). The size is a transient modifier: it is never saved, so neither a quit nor a crash
 * keeps anybody small.
 *
 * <p>Main thread only.
 */
final class ClubSizes {

    /** A mouse's size, and a crumb's. */
    static final double MOUSE = PartyRoom.MINI;
    static final double CRUMB = 0.15;
    /** A body's width and height at its own size. */
    static final double WIDE = 0.6;
    static final double HIGH = 1.8;
    /** How often (ticks) whoever has no room to grow is looked at again. */
    static final int AGAIN = 5;

    /** Puts a player a step aside. */
    interface Mover {
        /** Whether they are there now (another plugin may say no, or somebody rides on them). */
        boolean move(Player p, Location to);
    }

    private final NamespacedKey key;
    private final Mover mover;
    private final Set<UUID> potion = new HashSet<>();
    private final Map<UUID, Double> sizes = new HashMap<>();
    /** Who is in one of the small places. */
    private final Set<UUID> inSmall = new HashSet<>();
    private long ticks;

    ClubSizes(NamespacedKey key, Mover mover) {
        this.key = key;
        this.mover = mover;
    }

    /** How big somebody is (pure): in one of the small places or not, with the potion in them or not. */
    static double size(boolean smallPlace, boolean potion, boolean spectator) {
        return spectator ? 1 : smallPlace ? potion ? CRUMB : MOUSE : potion ? MOUSE : 1;
    }

    /**
     * What lies under somebody's feet and is no wall: a carpet is a sixteenth high, and whoever is put on a carpeted floor
     * stands a hair in it until their first step (0.75.2: they stayed a mouse at the trophy hall's door).
     */
    static final double CARPET = 0.07;

    /** The room a body {@code size} big takes with its feet at (x, y, z) (pure), a hair less than it, as the game counts. */
    static BoundingBox body(double x, double y, double z, double size) {
        double half = WIDE * size / 2 - 1e-3;
        return new BoundingBox(x - half, y + CARPET, z - half, x + half, y + HIGH * size - 1e-3, z + half);
    }

    /** Where somebody at (x, y, z) grows to {@code size}: there, else in the middle of that block, else {@code null}: not yet (pure). */
    static double[] roomFor(double x, double y, double z, double size, Predicate<BoundingBox> free) {
        if (free.test(body(x, y, z, size))) {
            return new double[]{x, y, z};
        }
        double mx = Math.floor(x) + 0.5;
        double mz = Math.floor(z) + 0.5;
        return free.test(body(mx, y, mz, size)) ? new double[]{mx, y, mz} : null;
    }

    /** {@code id} drank the potion, or it wore off. */
    void potion(UUID id, boolean on) {
        if (on) {
            potion.add(id);
        } else {
            potion.remove(id);
        }
    }

    boolean potion(UUID id) {
        return potion.contains(id);
    }

    /** Whether {@code id} is a mouse or a crumb now. */
    boolean small(UUID id) {
        return sizes.containsKey(id);
    }

    double of(UUID id) {
        return sizes.getOrDefault(id, 1.0);
    }

    /** Whether somebody's potion is over with this step (pure): out of the small places, unless they play a round. */
    static boolean out(boolean wasSmallPlace, boolean smallPlace, boolean plays) {
        return wasSmallPlace && !smallPlace && !plays;
    }

    /**
     * Every tick: everybody in the Clubhouse the size they should be; {@code small}: the places that make one small;
     * {@code plays}: who is in a round of Hide and Seek (a mouse there stays one); {@code out}: ends somebody's potion.
     */
    void tick(World w, List<Box> small, Predicate<UUID> visitor, Predicate<UUID> plays, java.util.function.Consumer<Player> out) {
        ticks++;
        for (UUID id : new ArrayList<>(sizes.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                sizes.remove(id);
            } else if (w == null || !visitor.test(id) || !p.getWorld().equals(w)) {
                set(p, 1, false);
            }
        }
        if (w == null) {
            inSmall.clear();
            return;
        }
        for (Player p : w.getPlayers()) {
            UUID id = p.getUniqueId();
            if (!visitor.test(id)) {
                inSmall.remove(id);
                continue;
            }
            boolean here = HideArea.contains(small, p.getX(), p.getY(), p.getZ());
            if (out(inSmall.contains(id), here, plays.test(id))) {
                out.accept(p);
            }
            if (here) {
                inSmall.add(id);
            } else {
                inSmall.remove(id);
            }
            double want = size(here, potion.contains(id),
                    p.getGameMode() == GameMode.SPECTATOR);
            double have = of(id);
            if (want < have) {
                set(p, want, true);
            } else if (want > have && ticks % AGAIN == 0) {
                double[] at = roomFor(p.getX(), p.getY(), p.getZ(), want, b -> !w.hasCollisionsIn(b));
                if (at != null && ready(at, p.getX(), p.getZ(), () -> aside(p, at))) {
                    set(p, want, true);
                }
            }
        }
    }

    private boolean aside(Player p, double[] at) {
        Location to = p.getLocation();
        to.setX(at[0]);
        to.setZ(at[2]);
        return mover.move(p, to);
    }

    /**
     * Whether somebody at (x, z) grows now that there is room at {@code at} (pure): where they are, or once {@code aside} has
     * really put them there. If it hasn't they stay small beside their wall, and it is tried again in a moment.
     */
    static boolean ready(double[] at, double x, double z, java.util.function.BooleanSupplier aside) {
        return at[0] == x && at[2] == z || aside.getAsBoolean();
    }

    /** Whether {@code p} has room for their own size where they are. */
    static boolean fits(Player p) {
        return !p.getWorld().hasCollisionsIn(body(p.getX(), p.getY(), p.getZ(), 1));
    }

    private void set(Player p, double size, boolean fuss) {
        double was = of(p.getUniqueId());
        if (size == 1) {
            sizes.remove(p.getUniqueId());
        } else {
            sizes.put(p.getUniqueId(), size);
        }
        AttributeInstance a = key == null ? null : p.getAttribute(Attribute.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(key);
        if (size != 1) {
            a.addTransientModifier(new AttributeModifier(key, size - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1,
                    EquipmentSlotGroup.ANY));
        }
        if (fuss && size != was) {
            boolean less = size < was;
            Location at = p.getLocation().add(0, Math.max(0.3, 0.8 * size), 0);
            p.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, less ? 1.8f : 0.9f);
            p.getWorld().spawnParticle(less ? Particle.WAX_ON : Particle.WAX_OFF, at, 14, 0.3, 0.5, 0.3, 0.0);
        }
    }

    /** {@code id} left the Clubhouse: their own size, no potion in them. */
    void gone(UUID id, Player p) {
        potion.remove(id);
        inSmall.remove(id);
        if (p != null) {
            set(p, 1, false);
        }
        sizes.remove(id);
    }

    void stop() {
        for (UUID id : List.copyOf(sizes.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                set(p, 1, false);
            }
        }
        sizes.clear();
        inSmall.clear();
        potion.clear();
    }
}
