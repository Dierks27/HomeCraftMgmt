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

import java.util.ArrayList;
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
 * it lies in the sky where the unicorn went, and thins away from its far end ({@link TrailRules}, {@link TrailLine}).
 *
 * <p><b>Why displays.</b> The game's own trail and dust are single dots: at the far end of a village nothing is left of the
 * one, and the other flickers and has to be sent again and again. A piece of the band is two sheets of coloured letters (one
 * is seen from its front alone), sent once, which each client lets grow, hang and thin away by itself: ten small messages for
 * two blocks of band. They need no pack.
 * Only a Bedrock player can't draw them (a text display is a name tag there): they are sent dust instead.
 *
 * <p><b>Nothing stays.</b> They are never saved, are parts of a unicorn like its horn (what nobody here knows is swept away
 * with those), hang for a quarter of a minute at most, and are gone at once with {@link #clear}. A band whose unicorn is gone
 * goes by itself. Main thread only.
 */
final class UnicornTrail {

    /** The band is seen from as far as this (blocks). */
    private static final double SEEN = 128;

    /** One unicorn and the band behind it. */
    private static final class Head {
        final String world;
        TrailLine line = new TrailLine();
        boolean laying;
        int grounded;
        int since;
        /** How high it was when it last stood on something, and whether it has been in a real flight since. */
        double leapt = Double.NaN;
        boolean high;
        boolean glided;
        /** The tick it was last told of, and when that was (nanoseconds). */
        int seen;
        long at = System.nanoTime();
        /** When the last piece was cut. */
        int cut;

        Head(String world) {
            this.world = world;
        }
    }

    /** Somebody on a unicorn: where they sit is told by that, evenly ({@link TrailRules#CLEAR}). */
    private record Rider(Player player, Vector3d seat) {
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
        /** When it began to thin; -1: it doesn't yet. */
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
    private final Map<UUID, Rider> riders = new HashMap<>();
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
        Head head = heads.get(h.getUniqueId());
        Vector3d now = new Vector3d(h.getX(), h.getY() + TrailRules.UP, h.getZ());
        long time = System.nanoTime();
        if (head == null || !head.world.equals(world)
                || !head.line.goesTo(now, (time - head.at) / 1e9, gliding || head.laying)) {
            heads.put(h.getUniqueId(), head = new Head(world)); // it was put somewhere else: no band leads there
            head.line.goesTo(now, 0, false);
        }
        head.seen = ticks;
        head.at = time;
        for (Entity e : h.getPassengers()) {
            if (e instanceof Player p && !Bedrock.is(p)) {
                riders.put(p.getUniqueId(), new Rider(p, new Vector3d(h.getX(), h.getY() + TrailRules.SEAT, h.getZ())));
            }
        }
        boolean down = h.isOnGround() || h.isInWater();
        head.grounded = down ? head.grounded + 1 : 0;
        if (down || head.glided && !gliding || Double.isNaN(head.leapt)) { // (a landing may be missed, but not by its glide)
            head.leapt = h.getY();
            head.high = false;
        } else if (!head.high && gliding) {
            head.high = TrailRules.flight(head.leapt - h.getY(), UnicornGlide.air(h.getLocation()));
        }
        head.glided = gliding;
        boolean flies = gliding && head.high;
        head.since = flies ? 0 : head.since + 1;
        boolean laid = head.laying;
        head.laying = TrailRules.lays(laid, flies, head.grounded, head.since);
        if (laid && !head.laying) {
            head.line = new TrailLine(); // the band ends here
            head.line.goesTo(now, 0, false);
            return;
        }
        if (!head.laying) { // it may leap at any moment
            head.line.keeps(head.grounded > 0 ? TrailRules.RUN_UP : TrailRules.REMEMBERED);
            return;
        }
        for (int i = head.line.steps(); i > 0; i--) { // and never up to the saddle
            Vector3d to = head.line.next(now);
            if (to == null) {
                break;
            }
            goesOn(h, head, to, colour);
        }
    }

    private void goesOn(AbstractHorse h, Head head, Vector3d to, WingColour colour) {
        if (!head.line.begun()) {
            head.cut = ticks;
        }
        if (!head.line.cuts(to)) {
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
        TrailRules.Sheet[] sheets = head.line.lay(to, sights);
        TextDisplay[] sides = {hang(h.getWorld(), sheets[0], colour, notShown),
                hang(h.getWorld(), sheets[1], colour, notShown)};
        dust(bedrock, sheets[0], colour);
        Piece made = new Piece(h.getUniqueId(), sides, sheets, ticks, Math.clamp(ticks - head.cut, 1, 8));
        notShown.stream().filter(p -> !bedrock.contains(p)).forEach(p -> made.hiddenFrom.add(p.getUniqueId()));
        pieces.add(made);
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

    /** One tick of every piece: it grows in the tick after it was made, hangs, thins and goes. */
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
        for (Map.Entry<UUID, Rider> e : riders.entrySet()) {
            boolean was = p.hiddenFrom.contains(e.getKey());
            boolean hides = TrailRules.hides(was, p.at.distance(e.getValue().seat()));
            if (hides && !was) {
                p.hiddenFrom.add(e.getKey());
                for (TextDisplay d : p.sides) {
                    e.getValue().player().hideEntity(plugin, d);
                }
            } else if (was && !hides) {
                p.hiddenFrom.remove(e.getKey());
                show(p, e.getValue().player());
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
