package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.world.KitGuardListener;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The ways of the small at work: in at a mouse hole and out of the one in Mouse Town's wall; home again through it, or
 * in the bubble by the clock and out where one came from; the toadstool tables, whose pink bottle makes a mouse and whose
 * cake makes one big again; the bell on the cupcake and the finds in the great maze.
 *
 * <p>Only somebody small gets into a drain (a hole one block high, or in the Mini World, where everybody is small), so a
 * big person who follows stands before a mouse hole until they drink too. While somebody plays Hide and Seek neither a
 * drain nor the bubble takes them anywhere, and no bell and no find makes a sound: nothing tells who is where. Main
 * thread only.
 */
final class MouseWays {

    /** How fast a bubble rises (blocks a tick). */
    static final double RISE = 0.42;
    /** After a trip no way takes the same person for this long (ticks). */
    static final int REST_TICKS = 40;
    /** Mouse Town's things stay up this long after the last one left it (seconds). */
    static final int STAYS_SECONDS = 20;
    static final long RING_MS = 6_000;
    static final long TAP_MS = 400;

    private final Clubhouse club;
    private final Map<UUID, String> cameBy = new HashMap<>();
    private final Map<UUID, Long> restUntil = new HashMap<>();
    private final Map<UUID, Integer> stood = new HashMap<>();
    /** Who came in by the town's mouse hole and is still beside it. */
    private final java.util.Set<UUID> atDoor = new java.util.HashSet<>();
    private final Map<UUID, Long> rangAt = new HashMap<>();
    private final Map<UUID, Long> tapAt = new HashMap<>();
    private long ticks;
    private long townUntil = -1;
    private List<MouseHoles.Gate> gates = List.of();
    private String gatesOf;

    MouseWays(Clubhouse club) {
        this.club = club;
    }

    /** The gate whose block feet at (x, y, z) are in, in the house {@code box}, or {@code null} (pure). */
    static MouseHoles.Gate gate(Box box, double x, double y, double z) {
        for (MouseHoles.Gate g : MouseHoles.GATES) {
            if ((int) Math.floor(x) - box.minX() == g.at()[0] && (int) Math.floor(z) - box.minZ() == g.at()[2]
                    && Math.abs(y - box.minY() - g.at()[1]) < 0.6) {
                return g;
            }
        }
        return null;
    }

    static MouseHoles.Gate named(String key) {
        for (MouseHoles.Gate g : MouseHoles.GATES) {
            if (g.key().equals(key)) {
                return g;
            }
        }
        return MouseHoles.GATES.getFirst();
    }

    /** The ways down {@code room} has, worked out once a plan ({@link MouseHoles#open}). */
    private List<MouseHoles.Gate> gates(ClubhouseRoom room) {
        String now = room.site().plan().hash() + "@" + room.site().box();
        if (!now.equals(gatesOf)) {
            gatesOf = now;
            gates = MouseHoles.open(room.site());
        }
        return gates;
    }

    /** Where the bubble lets go of somebody who came down {@code gate}. */
    static ClubhouseSite.Spot back(Box box, MouseHoles.Gate gate) {
        return new ClubhouseSite.Spot(box.minX() + gate.back()[0] + 0.5, box.minY() + gate.back()[1] + 0.1,
                box.minZ() + gate.back()[2] + 0.5, gate.yaw());
    }

    /** What stands about for the small now: the tables; the drains' looks and the town's own things while there is a town. */
    List<ClubhousePlanner.Prop> props(ClubhouseRoom room) {
        if (!MouseTownRoom.wanted(room)) {
            return List.of();
        }
        List<ClubhousePlanner.Prop> out = new ArrayList<>(MouseHoles.tables(room.site().box(), MouseHoles.TABLES));
        ClubhouseSite town = club.town();
        if (town != null) {
            out.addAll(MouseHoles.drains(room.site().box(), gates(room)));
            if (townUntil >= ticks) {
                out.addAll(TownPlaces.decor(town.box()));
                for (ClubhousePlanner.Prop p : MouseHoles.tables(town.box(), MouseHoles.TOWN_TABLES)) {
                    out.add(new ClubhousePlanner.Prop("town" + p.key(), p.what(), p.block(), p.x(), p.y(), p.z(), p.yaw(), p.sx(),
                            p.sy(), p.sz(), p.look()));
                }
            }
        }
        return out;
    }

    /** Somebody is in the town, or on the way: its things stand. */
    void awake() {
        townUntil = ticks + 20L * STAYS_SECONDS;
    }

    /** Whether the town's things are to stand now. */
    boolean isAwake() {
        return townUntil >= ticks;
    }

    void tick(ClubhouseRoom room, Predicate<UUID> visitor, long now) {
        ticks++;
        ClubhouseSite town = club.town();
        World w = town == null || room == null || !MouseTownRoom.wanted(room) ? null : Bukkit.getWorld(room.world());
        if (w == null) {
            return;
        }
        Box house = room.site().box();
        Box box = town.box();
        Box in = MouseTown.inside(box);
        if (townUntil >= ticks && ticks % 4 == 0) { // the bubbles' ways glimmer, all the way up
            for (MouseTown.Lift l : MouseTown.LIFTS) {
                double h = box.minY() + 1 + ticks / 4 % (l.top() - 1);
                w.spawnParticle(Particle.END_ROD, box.minX() + l.x() + 0.5, h, box.minZ() + l.z() + 0.5, 1, 0.3, 0.2, 0.3, 0.01);
                w.spawnParticle(Particle.BUBBLE_POP, box.minX() + l.x() + 0.5, box.minY() + 1.4, box.minZ() + l.z() + 0.5, 1, 0.3,
                        0.4, 0.3, 0.01);
            }
        }
        for (Player p : w.getPlayers()) {
            UUID id = p.getUniqueId();
            if (!visitor.test(id) || p.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            double x = p.getX();
            double y = p.getY();
            double z = p.getZ();
            boolean plays = HideAndSeek.plays(club.games(), id);
            if (in.contains(x, y, z)) {
                awake();
                if (!MouseTown.byDoor(box, x, z)) {
                    atDoor.remove(id);
                }
                if (!plays && MouseTown.inDoor(box, x, y, z) && !atDoor.contains(id) && !p.isSneaking()
                        && ticks >= restUntil.getOrDefault(id, 0L)) {
                    up(p, w, room); // home by the hole one came in by
                    continue;
                }
                if (!plays) {
                    bubble(p, w, room, box, y);
                    rings(p, w, box, x, y, z, now);
                }
                continue;
            }
            stood.remove(id);
            MouseHoles.Gate g = club.sizes().small(id) ? gate(house, x, y, z) : null;
            if (g != null && gates(room).contains(g) && !plays && ticks >= restUntil.getOrDefault(id, 0L)) {
                down(p, w, box, g);
            } else if (ticks % 10 == 0) {
                for (MouseHoles.Gate s : gates(room)) { // a glimmer that says: here is a way
                    double gx = house.minX() + s.at()[0] + 0.5;
                    double gz = house.minZ() + s.at()[2] + 0.5;
                    if (Math.hypot(gx - x, gz - z) < 7 && Math.abs(house.minY() + 1 - y) < 3) {
                        p.spawnParticle(Particle.END_ROD, gx, house.minY() + 1.3, gz, 1, 0.2, 0.15, 0.2, 0.005);
                    }
                }
            }
        }
    }

    /** In at a mouse hole, and out of the one in the town's wall. */
    private void down(Player p, World w, Box box, MouseHoles.Gate g) {
        cameBy.put(p.getUniqueId(), g.key());
        restUntil.put(p.getUniqueId(), ticks + REST_TICKS);
        awake();
        w.playSound(p.getLocation(), Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 0.8f, 1.5f);
        club.drawNow();
        atDoor.add(p.getUniqueId());
        ClubhouseSite.Spot to = MouseTown.door(box);
        club.moveTo(p, to);
        p.playSound(new Location(w, to.x(), to.y(), to.z()), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
    }

    /** The bubble: a moment on its tile, and up it goes. A crouch is how to stop. */
    private void bubble(Player p, World w, ClubhouseRoom room, Box box, double y) {
        UUID id = p.getUniqueId();
        MouseTown.Lift lift = MouseTown.lift(box, p.getX(), y, p.getZ());
        if (lift == null || p.isSneaking() || ticks < restUntil.getOrDefault(id, 0L)) {
            stood.remove(id);
            return;
        }
        int n = stood.merge(id, 1, Integer::sum);
        if (n < lift.stand()) {
            return;
        }
        if (y >= box.minY() + lift.top()) {
            up(p, w, room);
            return;
        }
        Vector v = new Vector((box.minX() + lift.x() + 0.5 - p.getX()) * 0.2, RISE, (box.minZ() + lift.z() + 0.5
                - p.getZ()) * 0.2); // kept in the middle of it
        p.setVelocity(v);
        p.setFallDistance(0f);
        if (n == lift.stand()) {
            w.playSound(p.getLocation(), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 0.8f, 1.3f);
        }
        if (n % 3 == 0) {
            w.spawnParticle(Particle.BUBBLE_POP, p.getLocation().add(0, 0.3, 0), 6, 0.3, 0.3, 0.3, 0.02);
        }
    }

    /** Home again: where they came down, else by another way down, else at an arrival spot (all of them walled up). */
    private void up(Player p, World w, ClubhouseRoom room) {
        UUID id = p.getUniqueId();
        stood.remove(id);
        restUntil.put(id, ticks + REST_TICKS);
        atDoor.remove(id);
        p.setVelocity(new Vector());
        MouseHoles.Gate by = named(cameBy.get(id));
        List<MouseHoles.Gate> open = gates(room);
        ClubhouseSite.Spot to = open.isEmpty() ? room.spawn(0) : back(room.site().box(), open.contains(by) ? by : open.getFirst());
        club.moveTo(p, to);
        w.playSound(new Location(w, to.x(), to.y(), to.z()), Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 1f, 1.2f);
        w.spawnParticle(Particle.END_ROD, to.x(), to.y() + 0.4, to.z(), 12, 0.3, 0.3, 0.3, 0.03);
    }

    /** The bell on the cupcake, and the finds in the maze's dead ends: a note each, higher and higher. */
    private void rings(Player p, World w, Box box, double x, double y, double z, long now) {
        int i = (int) Math.floor(x) - box.minX();
        int j = (int) Math.floor(y + 0.05) - box.minY();
        int k = (int) Math.floor(z) - box.minZ();
        boolean bell = i == MouseTown.BELL[0] && j == MouseTown.BELL[1] && k == MouseTown.BELL[2];
        int find = -1;
        for (int n = 0; j == 1 && n < MouseTown.MAZE.ends.size(); n++) {
            int[] e = MouseTown.MAZE.ends.get(n);
            find = e[0] == i && e[1] == k ? n : find;
        }
        Long last = rangAt.get(p.getUniqueId());
        if (!bell && find < 0 || last != null && now - last < RING_MS || HideAndSeek.roundOn(club.games())) {
            return;
        }
        rangAt.put(p.getUniqueId(), now);
        Location at = new Location(w, x, y + 0.4, z);
        if (!bell) {
            float pitch = 0.7f + 0.12f * (MouseTown.MAZE.ends.size() - find);
            w.playSound(at, Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 1f, Math.min(2f, pitch));
            w.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, Math.min(2f, pitch * 1.26f));
            w.spawnParticle(Particle.HAPPY_VILLAGER, at, 12, 0.3, 0.3, 0.3, 0);
            return;
        }
        w.playSound(at, Sound.BLOCK_BELL_USE, 1f, 1.4f);
        w.playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.7f);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 40, 0.4, 0.5, 0.4, 0.3);
        for (int n = 0; n < 24; n++) { // the whole town glimmers
            w.spawnParticle(Particle.END_ROD, box.minX() + 3 + (n * 7) % 27, box.minY() + 5 + n % 5 * 2, box.minZ() + 4 + (n * 11) % 56,
                    4, 1.2, 0.8, 1.2, 0.02);
        }
    }

    /** A tap by {@code p} on {@code e}: a bottle or a cake of a toadstool table. Whether it was one. */
    boolean tapped(Player p, Entity e, boolean hand, long now) {
        if (p == null || !(e instanceof Interaction)) {
            return false;
        }
        String key = club.decorKey(e);
        if (key == null || !key.startsWith(MouseHoles.TABLE) && !key.startsWith("town" + MouseHoles.TABLE)) {
            return false;
        }
        KitGuardListener.tappedEntity(p.getUniqueId());
        Long last = tapAt.get(p.getUniqueId());
        if (!hand || last != null && now - last < TAP_MS) {
            return true;
        }
        tapAt.put(p.getUniqueId(), now);
        if (key.endsWith(".bottle")) {
            club.sip(p, now);
        } else {
            club.cake(p);
        }
        return true;
    }

    void gone(UUID id) {
        cameBy.remove(id);
        restUntil.remove(id);
        stood.remove(id);
        atDoor.remove(id);
        rangAt.remove(id);
        tapAt.remove(id);
    }

    void stop() {
        cameBy.clear();
        restUntil.clear();
        stood.clear();
        atDoor.clear();
        rangAt.clear();
        tapAt.clear();
        townUntil = -1;
    }
}
