package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.SkillLevel;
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
 *
 * <p>0.66.0: that is Easy. What a helper does at each skill level is {@link SnowSkill}'s numbers in {@link SnowBrain}'s
 * tick (pure: it decides, this draws the body and throws the snowball); Normal and Hard throw oftener, straighter and
 * on the run, and Hard leads a moving target and steps out of a snowball's way.
 */
final class SnowNpcs implements WorldNpcs {

    /** The NPC players' word for where an NPC in the Snowball Fight is (never in two games at once). */
    static final String WHERE = "snowball";
    /** How many ticks back a target's place is remembered, to tell how fast and which way it is moving. */
    static final int TRACK = 5;

    /** One helper in the round. */
    private static final class Body {
        final CpuPlayer npc;
        final SnowBrain mind;
        int cheer;

        Body(CpuPlayer npc, SnowBrain mind) {
            this.npc = npc;
            this.mind = mind;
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
    private SnowSkill skill;
    /** Where everyone in the round was over the last few ticks (oldest first), for a throw that leads its target. */
    private final Map<UUID, java.util.ArrayDeque<double[]>> tracks = new LinkedHashMap<>();
    private boolean started;
    private long ticks;

    SnowNpcs(SnowballFight game) {
        this.game = game;
    }

    /**
     * A round starts with these helpers (each already claimed), each at its start, at {@code level}. Their bodies come
     * next tick.
     */
    void begin(SnowRound r, CpuPlayers c, List<CpuPlayer> helpers, Map<UUID, SnowArena.Spot> starts, SkillLevel level) {
        clear();
        round = r;
        npcs = c;
        started = false;
        skill = SnowSkill.of(game.settings(), level);
        for (CpuPlayer n : helpers) {
            SnowArena.Spot at = starts.get(n.id());
            SnowRound.Member m = r.member(n.id());
            if (at != null) {
                cast.put(n.id(), new Body(n, new SnowBrain(n.id(), m == null ? null : m.team(), at)));
            }
        }
    }

    /** The level this round's helpers play at, or {@code null}. */
    SkillLevel level() {
        return skill == null ? null : skill.level();
    }

    /** Whether helper {@code id} is in the round now. */
    boolean present(UUID id) {
        return cast.containsKey(id);
    }

    /** Where helper {@code id} stands ({@code x, y, z}), or {@code null}. */
    double[] where(UUID id) {
        Body b = cast.get(id);
        return b == null ? null : new double[] {b.mind.x(), b.mind.y(), b.mind.z()};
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
        SnowBrain at = b.mind;
        return new BoundingBox(at.x() - 0.3, at.y(), at.z() - 0.3, at.x() + 0.3, at.y() + 1.8, at.z() + 0.3);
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
        if (b != null) {
            b.mind.hit(game.now());
        }
    }

    /** The time is up: the winners among the helpers jump about, the rest wave. */
    void cheer(Set<UUID> winners) {
        for (Map.Entry<UUID, Body> b : cast.entrySet()) {
            b.getValue().mind.stop();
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
            List<SnowBrain> all = minds();
            for (Body b : cast.values()) {
                b.mind.start(now, a, all, rng);
            }
        }
        if (r.phase() == SnowRound.Phase.PLAY) {
            track(r);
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
            Location at = new Location(w, b.mind.x(), b.mind.y(), b.mind.z(), b.mind.yaw(), 0f);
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

    private List<SnowBrain> minds() {
        List<SnowBrain> out = new ArrayList<>();
        for (Body b : cast.values()) {
            out.add(b.mind);
        }
        return out;
    }

    /** Where everyone is this tick, kept for {@value #TRACK} ticks. */
    private void track(SnowRound r) {
        Set<UUID> in = new java.util.HashSet<>();
        for (SnowRound.Member m : r.members()) {
            BoundingBox box = game.boxOf(m.id());
            if (box == null) {
                continue;
            }
            in.add(m.id());
            java.util.ArrayDeque<double[]> t = tracks.computeIfAbsent(m.id(), k -> new java.util.ArrayDeque<>());
            t.addLast(new double[] {box.getCenterX(), box.getCenterZ()});
            while (t.size() > TRACK + 1) {
                t.removeFirst();
            }
        }
        tracks.keySet().retainAll(in);
    }

    /**
     * A helper's tick of the throwing ({@link SnowBrain#tick}): its mind decides, and a throw it asks for flies.
     * Returns whether it is crouching.
     */
    private boolean play(Body b, SnowRound.Member self, SnowRound r, SnowArena a, World w, long now) {
        SnowballSettings s = game.settings();
        List<SnowBrain.Foe> foes = new ArrayList<>();
        for (SnowRound.Member m : r.members()) {
            if (m.id().equals(self.id()) || r.friends(self.id(), m.id())) {
                continue;
            }
            BoundingBox box = game.boxOf(m.id());
            if (box == null) {
                continue;
            }
            double vx = 0;
            double vz = 0;
            java.util.ArrayDeque<double[]> t = tracks.get(m.id());
            if (t != null && t.size() > 1) {
                vx = (t.getLast()[0] - t.getFirst()[0]) / (t.size() - 1);
                vz = (t.getLast()[1] - t.getFirst()[1]) / (t.size() - 1);
            }
            boolean little = !m.npc() && s.gentleWith(playerName(m));
            foes.add(new SnowBrain.Foe(m.id(), m.npc(), little, r.score(m.id()), box.getCenterX(), box.getMinY(),
                    box.getCenterZ(), box.getHeight(), vx, vz, r.frosty(m.id(), now)));
        }
        List<SnowBrain.Ball> balls = skill.dodge() > 0 ? game.ballsAt(self.id(), r) : List.of();
        SnowBrain.Throw t = b.mind.tick(now, skill, s, a, foes, balls, r.topScore(), minds(), rng);
        if (t != null) {
            bodies.swing(b.key());
            game.npcThrow(b.npc.id(), new Location(w, t.fx(), t.fy(), t.fz()), t.v(), bodies.body(b.key()));
        }
        return b.mind.crouched();
    }

    private static String playerName(SnowRound.Member m) {
        Player p = org.bukkit.Bukkit.getPlayer(m.id());
        return p != null ? p.getName() : m.name();
    }

    /** Helper {@code b} goes home: a puff where it stood, its body down, free for other games. */
    private void gone(Body b, World w) {
        if (w != null) {
            w.spawnParticle(Particle.POOF, new Location(w, b.mind.x(), b.mind.y() + 0.8, b.mind.z()), 12, 0.25, 0.5,
                    0.25, 0.02);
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
        skill = null;
        tracks.clear();
    }

    @Override
    public String statusLine() {
        if (cast.isEmpty()) {
            return "Snowball Fight: no NPC helper in a round";
        }
        List<String> who = new ArrayList<>();
        for (Body b : cast.values()) {
            who.add(b.npc.name() + (b.mind.dodges() > 0 ? " (dodged " + b.mind.dodges() + ")" : ""));
        }
        return "Snowball Fight NPCs (" + (skill == null ? "?" : skill.level().id()) + "): " + String.join(", ", who);
    }
}
