package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.cpu.CpuLevel;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.NpcBodies;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The Snowball Fight's NPC helpers (0.62.0): NPC players as mannequins (the NPC players' own bodies, {@link NpcBodies}),
 * moved here once a tick inside the NPC players' guard ({@link WorldNpcs}).
 *
 * <p>Each one runs to a fort on its side, crouches behind it for a moment, stands up and throws, a few times, then runs
 * to another. Its throws come every few seconds, never on a beat ({@link SnowAim#nextGap}), at the other helpers as much
 * as at people, at a player who is behind less, at a little one least ({@link SnowAim#pick}); and they miss on purpose
 * more often than not ({@link SnowAim#miss}). The game, not this, counts what a snowball does. NPCs never touch tokens.
 */
final class SnowNpcs implements WorldNpcs {

    /** The NPC players' word for where an NPC in the Snowball Fight is (never in two games at once). */
    static final String WHERE = "snowball";
    /** How far a helper runs a tick (about 3 blocks a second: a child runs faster). */
    static final double STEP = 0.15;
    /** A helper waits this long after Go before its first throw, so everyone has a moment to look round. */
    static final long FIRST_THROW_MS = 1_200;

    /** One helper in the round. */
    private static final class Body {
        final CpuPlayer npc;
        double x;
        double y;
        double z;
        float yaw;
        SnowArena.Spot to;
        long crouchUntil;
        long nextThrow;
        int throwsHere;
        int cheer;

        Body(CpuPlayer npc, SnowArena.Spot at) {
            this.npc = npc;
            this.x = at.x();
            this.y = at.y();
            this.z = at.z();
            this.yaw = at.yaw();
        }

        String key() {
            return "snow:" + npc.key();
        }
    }

    private final SnowballFight game;
    private final SplittableRandom rng = new SplittableRandom();
    private final Map<UUID, Body> cast = new LinkedHashMap<>();
    private NpcBodies bodies;
    private CpuPlayers npcs;
    private SnowRound round;
    private boolean started;
    private long ticks;

    SnowNpcs(SnowballFight game) {
        this.game = game;
    }

    /** A round starts with these helpers (each already claimed), each at its start. Their bodies come next tick. */
    void begin(SnowRound r, CpuPlayers c, List<CpuPlayer> helpers, Map<UUID, SnowArena.Spot> starts) {
        clear();
        round = r;
        npcs = c;
        started = false;
        for (CpuPlayer n : helpers) {
            SnowArena.Spot at = starts.get(n.id());
            if (at != null) {
                cast.put(n.id(), new Body(n, at));
            }
        }
    }

    /** Whether helper {@code id} is in the round now. */
    boolean present(UUID id) {
        return cast.containsKey(id);
    }

    /** Where helper {@code id} stands ({@code x, y, z}), or {@code null}. */
    double[] where(UUID id) {
        Body b = cast.get(id);
        return b == null ? null : new double[] {b.x, b.y, b.z};
    }

    /** Helper {@code id}'s body box: its mannequin's, else one a person's size where it stands. */
    BoundingBox box(UUID id) {
        Body b = cast.get(id);
        if (b == null) {
            return null;
        }
        Mannequin m = bodies == null ? null : bodies.body(b.key());
        if (m != null && m.isValid()) {
            return m.getBoundingBox();
        }
        return new BoundingBox(b.x - 0.3, b.y, b.z - 0.3, b.x + 0.3, b.y + 1.8, b.z + 0.3);
    }

    /** Which helper {@code e} is the body of, or {@code null}. */
    UUID npcOf(Entity e) {
        if (e == null || bodies == null) {
            return null;
        }
        for (Map.Entry<UUID, Body> b : cast.entrySet()) {
            Mannequin m = bodies.body(b.getValue().key());
            if (m != null && m.getUniqueId().equals(e.getUniqueId())) {
                return b.getKey();
            }
        }
        return null;
    }

    /** Helper {@code id} was hit: it ducks a moment longer. */
    void hit(UUID id) {
        Body b = cast.get(id);
        if (b != null && b.to == null) {
            b.crouchUntil = Math.max(b.crouchUntil, game.now() + 600);
        }
    }

    /** The time is up: the winners among the helpers jump about, the rest wave. */
    void cheer(Set<UUID> winners) {
        for (Map.Entry<UUID, Body> b : cast.entrySet()) {
            b.getValue().to = null;
            b.getValue().cheer = winners.contains(b.getKey()) ? 12 : 4;
        }
    }

    // ---- WorldNpcs ------------------------------------------------------------------------------------------------

    @Override
    public void tick(CpuPlayers c, long tick) {
        npcs = c;
        ticks++;
        if (bodies == null) {
            bodies = new NpcBodies(c);
        }
        SnowRound r = game.round();
        SnowArena a = game.arena();
        World w = game.world();
        if (r == null || r != round || r.phase() == SnowRound.Phase.DONE || a == null || w == null) {
            if (!cast.isEmpty() || bodies.size() > 0) {
                clear();
            }
            return;
        }
        long now = game.now();
        if (r.phase() == SnowRound.Phase.PLAY && !started) {
            started = true;
            for (Body b : cast.values()) {
                b.nextThrow = now + FIRST_THROW_MS + rng.nextLong(1_500);
                b.throwsHere = 0;
                b.to = cover(b, r, a);
            }
        }
        for (Body b : new ArrayList<>(cast.values())) {
            SnowRound.Member m = r.member(b.npc.id());
            if (m == null) {
                gone(b, w);
                continue;
            }
            boolean crouch = false;
            if (r.phase() == SnowRound.Phase.PLAY) {
                crouch = play(b, m, r, a, w, now);
            } else if (r.phase() == SnowRound.Phase.END && b.cheer > 0 && ticks % 8 == 0) {
                bodies.swing(b.key());
                b.cheer--;
            }
            Location at = new Location(w, b.x, b.y, b.z, b.yaw, 0f);
            Mannequin body = bodies.place(b.key(), b.npc, CpuLevel.EASY, at, crouch ? Pose.SNEAKING : Pose.STANDING,
                    false, false);
            if (body != null && ticks % 20 == 1) {
                bodies.hold(b.key(), r.phase() == SnowRound.Phase.PLAY ? Material.SNOWBALL : null);
            }
        }
        if (ticks % 20 == 0) {
            bodies.views(w);
        }
    }

    /** A helper's tick of the throwing: run, crouch, stand and throw. Returns whether it is crouching. */
    private boolean play(Body b, SnowRound.Member m, SnowRound r, SnowArena a, World w, long now) {
        if (b.to != null) {
            double dx = b.to.x() - b.x;
            double dz = b.to.z() - b.z;
            double d = Math.hypot(dx, dz);
            if (d <= STEP) {
                b.x = b.to.x();
                b.z = b.to.z();
                b.yaw = b.to.yaw();
                b.to = null;
                b.crouchUntil = now + 700 + rng.nextLong(1_100);
                b.throwsHere = 1 + rng.nextInt(3);
            } else {
                b.x += dx / d * STEP;
                b.z += dz / d * STEP;
                b.yaw = SnowArena.yawTo(b.x, b.z, b.to.x(), b.to.z());
            }
            return false;
        }
        if (now < b.crouchUntil) {
            return true;
        }
        if (now >= b.nextThrow) {
            throwOne(b, m, r, w, now);
            b.nextThrow = now + SnowAim.nextGap(game.settings().npcThrowSeconds(), rng.nextDouble());
            b.throwsHere--;
            if (b.throwsHere <= 0) {
                b.to = cover(b, r, a);
            } else {
                b.crouchUntil = now + 500 + rng.nextLong(900);
            }
        }
        return false;
    }

    /** One throw: someone picked by the gentle weights, aimed well or missed on purpose. */
    private void throwOne(Body b, SnowRound.Member self, SnowRound r, World w, long now) {
        SnowballSettings s = game.settings();
        List<SnowAim.Target> targets = new ArrayList<>();
        List<double[]> at = new ArrayList<>();
        for (SnowRound.Member m : r.members()) {
            if (m.id().equals(self.id()) || r.friends(self.id(), m.id())) {
                continue;
            }
            BoundingBox box = game.boxOf(m.id());
            if (box == null) {
                continue;
            }
            double cx = box.getCenterX();
            double cy = box.getMinY() + box.getHeight() * 0.55;
            double cz = box.getCenterZ();
            double dist = Math.hypot(cx - b.x, cz - b.z);
            boolean little = !m.npc() && s.gentleWith(playerName(m));
            targets.add(new SnowAim.Target(m.id(), m.npc(), little, r.score(m.id()), dist));
            at.add(new double[] {cx, cy, cz});
        }
        int i = SnowAim.pick(targets, r.topScore(), s.gentle(), rng.nextDouble());
        if (i < 0) {
            return;
        }
        double[] t = at.get(i);
        double dx = t[0] - b.x;
        double dz = t[2] - b.z;
        double flat = Math.max(0.01, Math.hypot(dx, dz));
        double off = SnowAim.miss(s.npcAccuracy(), targets.get(i), s.gentle(), rng.nextDouble(), rng.nextDouble(),
                rng.nextDouble());
        // the miss goes to the side, across the line of the throw
        double tx = t[0] + (-dz / flat) * off;
        double tz = t[2] + (dx / flat) * off;
        b.yaw = SnowArena.yawTo(b.x, b.z, t[0], t[2]);
        double fx = b.x + dx / flat * 0.6;
        double fz = b.z + dz / flat * 0.6;
        double fy = b.y + 1.5;
        SnowAim.Vec v = SnowAim.velocity(tx - fx, t[1] - fy, tz - fz, SnowAim.NPC_SPEED);
        Mannequin body = bodies.body(b.key());
        bodies.swing(b.key());
        game.npcThrow(b.npc.id(), new Location(w, fx, fy, fz), v, body);
    }

    private static String playerName(SnowRound.Member m) {
        Player p = org.bukkit.Bukkit.getPlayer(m.id());
        return p != null ? p.getName() : m.name();
    }

    /** A place to hide next: behind a fort on its side, not where another helper is or was just now. */
    private SnowArena.Spot cover(Body b, SnowRound r, SnowArena a) {
        SnowRound.Member m = r.member(b.npc.id());
        Team side = m == null ? null : m.team();
        List<SnowArena.Spot> spots = new ArrayList<>(a.covers(side));
        spots.removeIf(s -> Math.hypot(s.x() - b.x, s.z() - b.z) < 1.0);
        for (Body o : cast.values()) {
            if (o == b) {
                continue;
            }
            spots.removeIf(s -> Math.hypot(s.x() - o.x, s.z() - o.z) < 1.2
                    || (o.to != null && Math.hypot(s.x() - o.to.x(), s.z() - o.to.z()) < 1.2));
        }
        if (spots.isEmpty()) {
            return null;
        }
        return spots.get(rng.nextInt(spots.size()));
    }

    /** Helper {@code b} goes home: a puff where it stood, its body down, free for other games. */
    private void gone(Body b, World w) {
        if (w != null) {
            w.spawnParticle(Particle.POOF, new Location(w, b.x, b.y + 0.8, b.z), 12, 0.25, 0.5, 0.25, 0.02);
        }
        if (bodies != null) {
            bodies.remove(b.key());
        }
        if (npcs != null) {
            npcs.release(b.npc, WHERE);
        }
        cast.remove(b.npc.id());
    }

    /** Every helper goes home (the round over, the game stopping, the NPC players switched off). */
    @Override
    public void clear() {
        World w = game.world();
        for (Body b : new ArrayList<>(cast.values())) {
            gone(b, w);
        }
        cast.clear();
        if (bodies != null) {
            bodies.clear();
        }
        round = null;
        started = false;
    }

    @Override
    public String statusLine() {
        if (cast.isEmpty()) {
            return "Snowball Fight: no NPC helper in a round";
        }
        List<String> who = new ArrayList<>();
        for (Body b : cast.values()) {
            who.add(b.npc.name());
        }
        return "Snowball Fight NPCs: " + String.join(", ", who);
    }
}
