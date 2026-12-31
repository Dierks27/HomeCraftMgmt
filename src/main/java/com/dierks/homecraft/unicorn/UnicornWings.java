package com.dierks.homecraft.unicorn;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * One unicorn's wings: item displays that ride on it as its horn does, turned with its body ({@link HornTurn}) and moved
 * by {@link WingBeat}.
 *
 * <p>There is a pair for each way of seeing them, made only while somebody near sees them so: for the rider, whose own
 * game turns the horse at once, and for everybody else, who sees it turn a moment later; and of each a pair of the
 * pack's and a plain one of vanilla things (feathers, or panes of coloured glass) for whoever has no pack.
 */
final class UnicornWings {

    /** How a pair is seen: by the rider or by the others, with the pack or without. */
    private record Seen(boolean riders, boolean pack) {
    }

    private record Wing(UUID id, Seen seen, boolean left) {
    }

    /** The rainbow's plain panes take turns this often (ticks). */
    private static final int PANE_TICKS = 12;

    private final Plugin plugin;
    private final Predicate<Player> draws;
    private final List<Wing> wings = new ArrayList<>(4);
    final WingBeat beat = new WingBeat();
    private WingColour colour;
    /** Shown open, standing, until this tick of its own. */
    private int shown;
    private int age;

    UnicornWings(Plugin plugin, Predicate<Player> draws, WingColour colour) {
        this.plugin = plugin;
        this.draws = draws;
        this.colour = colour;
    }

    WingColour colour() {
        return colour;
    }

    boolean has(UUID id) {
        return wings.stream().anyMatch(w -> w.id().equals(id));
    }

    // ---- making and taking away --------------------------------------------------------------------------------------

    /** Exactly the pairs somebody sees now, each shown to those it is for. */
    void show(AbstractHorse h, UUID rider) {
        List<Seen> wanted = new ArrayList<>(4);
        List<Player> near = h.getWorld().getPlayers();
        for (Player p : near) {
            Seen s = seenBy(p, rider);
            if (!wanted.contains(s)) {
                wanted.add(s);
            }
        }
        for (Iterator<Wing> it = wings.iterator(); it.hasNext();) {
            Wing w = it.next();
            if (!wanted.contains(w.seen()) || Bukkit.getEntity(w.id()) == null) {
                it.remove();
                remove(h, w);
            }
        }
        for (Seen s : wanted) {
            for (boolean left : new boolean[]{true, false}) {
                if (wings.stream().noneMatch(w -> w.left() == left && w.seen().equals(s))) {
                    wings.add(make(h, s, left));
                }
            }
        }
        for (Wing w : wings) {
            Entity part = Bukkit.getEntity(w.id());
            if (part == null) {
                continue;
            }
            for (Player p : near) {
                if (w.seen().equals(seenBy(p, rider))) {
                    p.showEntity(plugin, part);
                } else {
                    p.hideEntity(plugin, part);
                }
            }
        }
    }

    private Seen seenBy(Player p, UUID rider) {
        return new Seen(p.getUniqueId().equals(rider), draws.test(p));
    }

    private Wing make(AbstractHorse h, Seen seen, boolean left) {
        ItemDisplay d = h.getWorld().spawn(h.getLocation(), ItemDisplay.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "wing");
            made.setItemStack(UnicornItems.wing(colour, left, seen.pack(), age / PANE_TICKS));
            made.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            made.setVisibleByDefault(false);
            made.setTeleportDuration(HornTurn.HORSE_SENDS_EVERY);
            made.setTransformation(at(beat.now(seen.riders()), seen.pack(), left));
            made.setRotation(h.getBodyYaw(), 0f);
        });
        h.addPassenger(d);
        return new Wing(d.getUniqueId(), seen, left);
    }

    private static void remove(AbstractHorse h, Wing w) {
        Entity part = Bukkit.getEntity(w.id());
        if (part != null) {
            if (h != null) {
                h.removePassenger(part);
            }
            part.remove();
        }
    }

    /** They go ({@code h} may be null: the horse is gone already). */
    void clear(AbstractHorse h) {
        for (Wing w : wings) {
            remove(h, w);
        }
        wings.clear();
    }

    // ---- colour ------------------------------------------------------------------------------------------------------

    void colour(WingColour c) {
        colour = c;
        paint();
    }

    private void paint() {
        for (Wing w : wings) {
            if (Bukkit.getEntity(w.id()) instanceof ItemDisplay d) {
                d.setItemStack(UnicornItems.wing(colour, w.left(), w.seen().pack(), age / PANE_TICKS));
            }
        }
    }

    /** Held open for {@code ticks}, with a beat, wherever it stands: look at them, from before it ({@code front}) or behind. */
    void open(int ticks, boolean front) {
        shown = Math.max(shown, age + ticks);
        beat.showOff(front);
        beat.open();
        beat.beat();
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    /** One tick: open while it glides or shows them, folded otherwise. @return whether a beat began just now */
    boolean tick(boolean gliding) {
        age++;
        if (gliding || age < shown) {
            beat.open();
        } else {
            beat.fold();
        }
        if (colour == WingColour.RAINBOW && age % PANE_TICKS == 0 && wings.stream().anyMatch(w -> !w.seen().pack())) {
            paint();
        }
        if (age % WingBeat.EVERY != 0 || beat.still()) {
            return false;
        }
        boolean began = beat.begins();
        beat.step(gliding);
        for (Wing w : wings) {
            if (Bukkit.getEntity(w.id()) instanceof ItemDisplay d) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(WingBeat.EVERY);
                d.setTransformation(at(beat.now(w.seen().riders()), w.seen().pack(), w.left()));
            }
        }
        return began && beat.wide();
    }

    /** Turned with the body: the rider's to {@code riders}, everybody else's to {@code others}, in {@code steps} steps. */
    void turn(AbstractHorse h, float riders, float others, int steps) {
        for (Wing w : wings) {
            if (!(Bukkit.getEntity(w.id()) instanceof ItemDisplay part)) {
                continue;
            }
            if (part.getTeleportDuration() != steps) {
                part.setTeleportDuration(steps);
            }
            part.setRotation(w.seen().riders() ? riders : others, 0f);
            if (!h.getPassengers().contains(part)) {
                h.addPassenger(part);
            }
        }
    }

    private static Transformation at(WingBeat.Pose left, boolean pack, boolean isLeft) {
        WingBeat.Pose p = isLeft ? left : left.mirrored();
        if (pack) {
            float s = p.size() * com.dierks.homecraft.pack.WingArt.SCALE;
            return new Transformation(p.place(), p.turn(), new Vector3f(s, s, s), new Quaternionf());
        }
        // a flat thing laid down: its middle out on the wing, its picture's top to the back
        float s = p.size() * 1.55f;
        Vector3f middle = new Vector3f((isLeft ? 0.85f : -0.85f) * p.size(), 0.12f * p.size(), -0.15f * p.size());
        return new Transformation(new Vector3f(p.place()).add(middle.rotate(p.turn())),
                new Quaternionf(p.turn()).rotateX((float) Math.toRadians(-90)), new Vector3f(s, s * 0.8f, s),
                new Quaternionf());
    }

    /** Where the tip of a wing is now, from the seat of a horse at {@code seat} that looks along {@code yaw}. */
    Location tip(Location seat, float yaw, boolean left) {
        WingBeat.Pose p = left ? beat.now(false) : beat.now(false).mirrored();
        Vector3f out = new Vector3f(left ? 1.9f : -1.9f, 0.35f, 0.1f).mul(p.size()).rotate(p.turn()).add(p.place());
        double a = Math.toRadians(yaw);
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        return seat.clone().add(out.x * cos - out.z * sin, out.y, out.x * sin + out.z * cos);
    }
}
