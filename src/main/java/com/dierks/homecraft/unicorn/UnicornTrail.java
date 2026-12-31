package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.util.Bedrock;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The long band behind a gliding unicorn, in the colours of its wings: from its leap to some steps after it has come down
 * it lies in the sky where the unicorn went, and fades from its far end ({@link TrailRules}).
 *
 * <p><b>Why displays.</b> The game's own trail and dust are single dots: at the far end of a village nothing is left of the
 * one, and the other flickers and has to be sent again and again. A piece of the band is two sheets of coloured letters (one
 * is seen from its front alone), sent once, which each client lets grow, hang and fade by itself: ten small messages for a
 * block and a half of band. They need no pack.
 * Only a Bedrock player can't draw them (a text display is a name tag there): they are sent dust instead.
 *
 * <p><b>Nothing stays.</b> They are never saved, are parts of a unicorn like its horn (what nobody here knows is swept away
 * with those), hang for a quarter of a minute at most, and are gone at once with {@link #clear}. A band whose unicorn is gone
 * fades by itself. Main thread only.
 */
final class UnicornTrail {

    /** Half gone: a text's opacity is a signed byte to the clients, which count from 255 down to here evenly, and no further. */
    private static final byte HALF = (byte) -128;

    /** The band is seen from as far as this (blocks). */
    private static final double SEEN = 128;

    /** One unicorn's end of its band. */
    private static final class Head {
        final String world;
        /** Where it has been and the band hasn't yet. */
        final Deque<Vector3d> ahead = new ArrayDeque<>();
        boolean laying;
        int grounded;
        int since;
        /** The tick it was last told of. */
        int seen;
        /** Where the band ends, the way its last piece went, what is to its right, and when it was cut there. */
        Vector3d end;
        Vector3d way;
        Vector3d right = new Vector3d(1, 0, 0);
        int cut;
        double leans = Double.NaN;

        Head(String world) {
            this.world = world;
        }

        void endsHere() {
            laying = false;
            ahead.clear();
            end = null;
            way = null;
            leans = Double.NaN;
        }
    }

    private static final class Piece {
        final UUID horse;
        final TextDisplay[] sides;
        final TrailRules.Sheet[] sheets;
        final int born;
        /** How long it takes to grow (ticks). */
        final int grows;
        /** Its middle. */
        final Vector3d at;
        /** Riders who are too near to be shown it. */
        final Set<UUID> hiddenFrom = new HashSet<>(2);
        /** When it began to fade; -1: it doesn't yet. */
        int fades = -1;

        Piece(UUID horse, TextDisplay[] sides, TrailRules.Sheet[] sheets, int born, int grows) {
            this.horse = horse;
            this.sides = sides;
            this.sheets = sheets;
            this.born = born;
            this.grows = grows;
            this.at = TrailRules.on(sheets[0], 0.5, 0.5);
        }
    }

    private final Plugin plugin;
    private final Map<UUID, Head> heads = new HashMap<>();
    /** The oldest first. */
    private final List<Piece> pieces = new ArrayList<>();
    /** Who has ridden a unicorn this tick, but nobody on Bedrock. */
    private final Map<UUID, Player> riders = new HashMap<>();
    private final Map<WingColour, Component[]> letters = new EnumMap<>(WingColour.class);
    private int ticks;

    UnicornTrail(Plugin plugin) {
        this.plugin = plugin;
    }

    // ---- laying it -------------------------------------------------------------------------------------------------

    /** Every tick, where {@code h} is. {@code gliding}: what its glide says; {@code on}: the setting. */
    void follow(AbstractHorse h, boolean gliding, WingColour colour, boolean on) {
        if (!on) {
            if (!heads.isEmpty() || !pieces.isEmpty()) {
                clear();
            }
            return;
        }
        String world = h.getWorld().getName();
        Head head = heads.computeIfAbsent(h.getUniqueId(), id -> new Head(world));
        Vector3d now = new Vector3d(h.getX(), h.getY() + TrailRules.UP, h.getZ());
        if (!head.world.equals(world) || !head.ahead.isEmpty() && head.ahead.peekLast().distanceSquared(now) > 64) {
            heads.put(h.getUniqueId(), head = new Head(world)); // it was put somewhere else: no band leads there
        }
        head.seen = ticks;
        for (Entity e : h.getPassengers()) {
            if (e instanceof Player p && !Bedrock.is(p)) {
                riders.put(p.getUniqueId(), p);
            }
        }
        head.grounded = h.isOnGround() || h.isInWater() ? head.grounded + 1 : 0;
        head.since = gliding ? 0 : head.since + 1;
        head.ahead.addLast(now);
        boolean laid = head.laying;
        head.laying = TrailRules.lays(laid, gliding, head.grounded, head.since);
        if (laid && !head.laying) {
            head.endsHere();
            return;
        }
        if (!head.laying) { // it may leap at any moment
            int keeps = head.grounded > 0 ? TrailRules.RUN_UP : TrailRules.REMEMBERED;
            while (head.ahead.size() > keeps) {
                head.ahead.removeFirst();
            }
            return;
        }
        // one step a tick, or two while it catches up with the leap; and never up to the saddle
        for (int i = 0; i < 2 && !head.ahead.isEmpty()
                && head.ahead.peekFirst().distance(now) > TrailRules.BEHIND; i++) {
            goesOn(h, head, head.ahead.removeFirst(), colour);
        }
    }

    private void goesOn(AbstractHorse h, Head head, Vector3d to, WingColour colour) {
        if (head.end == null) {
            head.end = to;
            head.cut = ticks;
            return;
        }
        Vector3d way = new Vector3d(to).sub(head.end);
        if (!TrailRules.cuts(way.length(), TrailRules.turned(head.way, way))) {
            return;
        }
        List<Vector3d> sights = new ArrayList<>();
        List<Player> notShown = new ArrayList<>(2);
        List<Player> bedrock = new ArrayList<>(0);
        for (Player p : h.getWorld().getPlayers()) {
            Vector3d sight = new Vector3d(p.getX(), p.getEyeLocation().getY(), p.getZ()).sub(to);
            if (sight.length() < SEEN && !h.equals(p.getVehicle())) {
                sights.add(sight.normalize());
            }
            if (Bedrock.is(p)) {
                bedrock.add(p);
                notShown.add(p);
            } else if (h.equals(p.getVehicle())) {
                notShown.add(p);
            }
        }
        head.right = TrailRules.right(new Vector3d(way).normalize(), head.right);
        head.leans = TrailRules.lean(head.leans, way, head.right, sights);
        TrailRules.Sheet[] sheets = {TrailRules.sheet(head.end, to, head.way, head.right, head.leans, true),
                TrailRules.sheet(head.end, to, head.way, head.right, head.leans, false)};
        TextDisplay[] sides = {hang(h.getWorld(), sheets[0], colour, notShown),
                hang(h.getWorld(), sheets[1], colour, notShown)};
        dust(bedrock, sheets[0], colour);
        Piece made = new Piece(h.getUniqueId(), sides, sheets, ticks, Math.clamp(ticks - head.cut, 1, 8));
        notShown.stream().filter(p -> !bedrock.contains(p)).forEach(p -> made.hiddenFrom.add(p.getUniqueId()));
        pieces.add(made);
        head.way = way;
        head.end = to;
        head.cut = ticks;
        int each = 0;
        int all = 0;
        for (Piece p : pieces) {
            if (p.fades < 0) {
                all++;
                each += p.horse.equals(h.getUniqueId()) ? 1 : 0;
            }
        }
        int over = TrailRules.tooMany(each, all);
        for (Iterator<Piece> it = pieces.iterator(); over > 0 && it.hasNext();) {
            Piece p = it.next();
            if (p.fades < 0) {
                fade(p);
                over--;
            }
        }
    }

    /** The piece as dust, for who can't draw it: large grains that last a few seconds. */
    private static void dust(List<Player> bedrock, TrailRules.Sheet s, WingColour colour) {
        if (bedrock.isEmpty()) {
            return;
        }
        int[] rgb = TrailRules.stripes(colour);
        for (int i = 0; i < rgb.length; i++) {
            Vector3d at = TrailRules.on(s, (i + 0.5) / rgb.length, 0.5);
            for (Player p : bedrock) {
                if (p.getLocation().distanceSquared(new Location(p.getWorld(), at.x, at.y, at.z)) < SEEN * SEEN) {
                    p.spawnParticle(Particle.DUST, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0,
                            new Particle.DustOptions(Color.fromRGB(rgb[i]), 3f), true);
                }
            }
        }
    }

    private TextDisplay hang(World w, TrailRules.Sheet s, WingColour colour, List<Player> notShown) {
        Component line = letters.computeIfAbsent(colour, UnicornTrail::lines)[s.front() ? 0 : 1];
        Vector3d at = s.from();
        return w.spawn(new Location(w, at.x, at.y, at.z), TextDisplay.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "trail");
            made.text(line);
            made.setDefaultBackground(false);
            made.setBackgroundColor(Color.fromARGB(0));
            made.setBrightness(new Display.Brightness(15, 15)); // it shines by itself at night
            made.setViewRange((float) (SEEN / 64)); // (it is said in 64 blocks)
            made.setTransformation(lies(s, TrailRules.WIDE, 0.01));
            for (Player p : notShown) {
                p.hideEntity(plugin, made);
            }
        });
    }

    /** The six letters, for the side seen from above and the one from below. */
    private static Component[] lines(WingColour colour) {
        int[] rgb = TrailRules.stripes(colour);
        TextComponent.Builder front = Component.text();
        TextComponent.Builder back = Component.text();
        for (int i = 0; i < rgb.length; i++) {
            front.append(letter(rgb[i]));
            back.append(letter(rgb[rgb.length - 1 - i]));
        }
        return new Component[]{front.build(), back.build()};
    }

    private static Component letter(int rgb) {
        return Component.text("\u2588", TextColor.color(rgb)).shadowColor(ShadowColor.shadowColor(0xFF000000 | rgb));
    }

    private static Transformation lies(TrailRules.Sheet s, double wide, double length) {
        return new Transformation(TrailRules.place(s, wide), s.turn(), TrailRules.stretch(wide, length), new Quaternionf());
    }

    // ---- every tick ------------------------------------------------------------------------------------------------

    /** One tick of every piece: it grows in the tick after it was made, hangs, fades and goes. */
    void tick() {
        heads.values().removeIf(head -> ticks - head.seen > 2);
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext();) {
            Piece p = it.next();
            clear(p);
            if (!p.sides[0].isValid() && !p.sides[1].isValid()) {
                remove(p); // its chunk is gone, and they with it
                it.remove();
            } else if (p.fades >= 0) {
                if (ticks - p.fades > TrailRules.FADES) {
                    remove(p);
                    it.remove();
                }
            } else if (ticks - p.born >= TrailRules.HANGS) {
                fade(p);
            } else if (ticks - p.born == 1) {
                move(p, p.grows, TrailRules.WIDE);
            }
        }
        riders.clear();
        ticks++;
    }

    /** Out of the eyes of a rider who is near it, and shown again when they are gone on ({@link TrailRules#CLEAR}). */
    private void clear(Piece p) {
        for (Player rider : riders.values()) {
            boolean near = p.at.distanceSquared(rider.getX(), rider.getY() + 1, rider.getZ())
                    < TrailRules.CLEAR * TrailRules.CLEAR;
            if (near && p.hiddenFrom.add(rider.getUniqueId())) {
                for (TextDisplay d : p.sides) {
                    rider.hideEntity(plugin, d);
                }
            } else if (!near && p.hiddenFrom.remove(rider.getUniqueId())) {
                show(p, rider);
            }
        }
        for (Iterator<UUID> it = p.hiddenFrom.iterator(); it.hasNext();) {
            UUID id = it.next();
            if (!riders.containsKey(id)) { // they have got off
                it.remove();
                show(p, Bukkit.getPlayer(id));
            }
        }
    }

    private void show(Piece p, Player to) {
        for (TextDisplay d : p.sides) {
            if (to != null && d.isValid()) {
                to.showEntity(plugin, d);
            }
        }
    }

    private void fade(Piece p) {
        p.fades = ticks;
        for (TextDisplay d : p.sides) {
            d.setTextOpacity(HALF);
        }
        move(p, TrailRules.FADES, TrailRules.WIDE * TrailRules.THIN);
    }

    private static void move(Piece p, int in, double wide) {
        for (int i = 0; i < p.sides.length; i++) {
            TextDisplay d = p.sides[i];
            if (d.isValid()) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(in);
                d.setTransformation(lies(p.sheets[i], wide, p.sheets[i].length()));
            }
        }
    }

    private static void remove(Piece p) {
        for (TextDisplay d : p.sides) {
            d.remove();
        }
    }

    // ---- who asks ---------------------------------------------------------------------------------------------------

    /** Whether {@code id} is a piece of a band that hangs here (and no leftover). */
    boolean has(UUID id) {
        for (Piece p : pieces) {
            if (p.sides[0].getUniqueId().equals(id) || p.sides[1].getUniqueId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** How many pieces hang in the sky. */
    int count() {
        return pieces.size();
    }

    /** Every band is gone at once. */
    void clear() {
        pieces.forEach(UnicornTrail::remove);
        pieces.clear();
        heads.clear();
    }
}
