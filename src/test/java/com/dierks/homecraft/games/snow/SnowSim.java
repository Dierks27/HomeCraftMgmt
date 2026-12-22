package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * A whole Snowball Fight round played out in numbers (0.68.0; test-side), to tune the helpers' skill levels and keep
 * them where they were tuned: the game's own round ({@link SnowRound}), arena ({@link SnowArena}), snowball arc
 * ({@link SnowAim}) and helper minds ({@link SnowBrain} with each level's {@link SnowSkill}), against stand-in players
 * ({@link Bot}) who throw at a steady rate. A snowball counts as the live game counts it: the first box it crosses, a
 * fort stopping it, a player's snowball with the players' generous reach and a helper's with its own.
 */
final class SnowSim {

    /**
     * A stand-in player.
     *
     * @param everyMs  about how long between two throws (when they have a snowball)
     * @param aim      how often (0 to 1) a throw goes where the target is (the aim help's work); the rest miss
     * @param moves    whether they run about (else they stand where they started)
     */
    record Bot(String name, long everyMs, double aim, boolean moves) {
    }

    /** A grown-up who plays properly, a four-year-old with six months of Minecraft, and someone who just stands. */
    static final Bot GROWN_UP = new Bot("grown-up", 1_200, 0.7, true);
    static final Bot CHILD = new Bot("child", 1_800, 0.45, true);
    static final Bot STEADY = new Bot("steady", 1_500, 0.6, false);

    /** How a round came out. */
    record Result(Map<String, Integer> bots, List<Integer> helpers, Map<String, Integer> hitsOnBots,
                  Map<String, Integer> helperHitsOnBots, int npcThrows, int dodges, int red, int green) {

        double helperMean() {
            return helpers.stream().mapToInt(Integer::intValue).average().orElse(0);
        }

        int helperTotal() {
            return helpers.stream().mapToInt(Integer::intValue).sum();
        }
    }

    private static final class Shot {
        final UUID thrower;
        final boolean npc;
        final long at;
        final int id;
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;

        Shot(int id, UUID thrower, boolean npc, long at, double x, double y, double z, SnowAim.Vec v) {
            this.id = id;
            this.thrower = thrower;
            this.npc = npc;
            this.at = at;
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = v.x();
            this.vy = v.y();
            this.vz = v.z();
        }
    }

    private static final class Body {
        final UUID id;
        final Bot bot;
        double x;
        double z;
        double tx;
        double tz;
        long walkAt;
        long nextThrow;
        SnowAmmo ammo;

        Body(UUID id, Bot bot, SnowArena.Spot at) {
            this.id = id;
            this.bot = bot;
            this.x = at.x();
            this.z = at.z();
            this.tx = x;
            this.tz = z;
        }
    }

    private SnowSim() {
    }

    static UUID id(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes());
    }

    /** One round of {@code minutes} at {@code level}: {@code bots} (red, in red against green) and {@code helpers}. */
    static Result round(SkillLevel level, Mode mode, List<Bot> bots, int helpers, int minutes, long seed,
                        SnowballSettings s) {
        return round(level, mode, bots, helpers, minutes, seed, s, List.of());
    }

    /** {@link #round} with the players named in {@code little} the settings' {@code gentle_players}. */
    static Result round(SkillLevel level, Mode mode, List<Bot> bots, int helpers, int minutes, long seed,
                        SnowballSettings s, List<String> little) {
        return round(SnowSkill.of(s, level), mode, bots, helpers, minutes, seed, s, little);
    }

    /** {@link #round} with the helpers' skill given outright (to try numbers no level has). */
    static Result round(SnowSkill skill, Mode mode, List<Bot> bots, int helpers, int minutes, long seed,
                        SnowballSettings s, List<String> little) {
        Random rng = new Random(seed);
        SnowArena a = new SnowArena("sim", 0, 64, 0, s.arenaSize());
        List<SnowRound.Member> members = new ArrayList<>();
        for (Bot b : bots) {
            members.add(new SnowRound.Member(id(b.name()), b.name(), false, Team.RED));
        }
        for (int n = 0; n < helpers; n++) {
            members.add(new SnowRound.Member(id("helper" + n), "helper" + n, true, Team.GREEN));
        }
        SnowRound r = new SnowRound(mode, members, 0, minutes * 60_000L, 1_000);
        Map<UUID, Body> players = new LinkedHashMap<>();
        Map<UUID, SnowBrain> minds = new LinkedHashMap<>();
        Map<Team, Integer> next = new HashMap<>();
        Map<Team, Integer> sizes = new HashMap<>();
        for (SnowRound.Member m : r.members()) {
            sizes.merge(m.team() == null ? Team.RED : m.team(), 1, Integer::sum);
        }
        int index = 0;
        for (SnowRound.Member m : r.members()) {
            Team key = m.team() == null ? Team.RED : m.team();
            SnowArena.Spot at = mode == Mode.TEAMS ? a.start(mode, m.team(), next.merge(key, 1, Integer::sum) - 1,
                    sizes.get(key)) : a.start(mode, null, index++, r.members().size());
            if (m.npc()) {
                minds.put(m.id(), new SnowBrain(m.id(), m.team(), at));
            } else {
                players.put(m.id(), new Body(m.id(), bots.get(players.size()), at));
            }
        }
        List<SnowBrain> all = new ArrayList<>(minds.values());
        Map<UUID, ArrayDeque<double[]>> tracks = new HashMap<>();
        List<Shot> shots = new ArrayList<>();
        Map<String, Integer> hitsOnBots = new LinkedHashMap<>();
        Map<String, Integer> helperHitsOnBots = new LinkedHashMap<>();
        int shotIds = 0;
        int npcThrows = 0;
        boolean started = false;
        for (long now = 0; r.phase() != SnowRound.Phase.END && r.phase() != SnowRound.Phase.DONE; now += 50) {
            r.tick(now);
            if (r.phase() != SnowRound.Phase.PLAY) {
                continue;
            }
            if (!started) {
                started = true;
                for (SnowBrain m : all) {
                    m.start(now, a, all, rng);
                }
                for (Body b : players.values()) {
                    b.ammo = new SnowAmmo(s.startSnowballs(), s.maxSnowballs(), s.refillMs(), now);
                    b.nextThrow = now + 300 + rng.nextInt(600);
                }
            }
            // where everyone is, for a throw that leads its target
            for (SnowRound.Member m : r.members()) {
                double[] at = where(m.id(), players, minds);
                ArrayDeque<double[]> t = tracks.computeIfAbsent(m.id(), k -> new ArrayDeque<>());
                t.addLast(new double[] {at[0], at[1]});
                while (t.size() > SnowNpcs.TRACK + 1) {
                    t.removeFirst();
                }
            }
            // the players
            for (Body b : players.values()) {
                if (b.bot.moves()) {
                    walk(b, a, r, rng, now, mode);
                }
                if (now >= b.nextThrow && b.ammo.take(now)) {
                    b.nextThrow = now + Math.round(b.bot.everyMs() * (0.7 + 0.6 * rng.nextDouble()));
                    Shot shot = botThrow(b, r, a, players, minds, rng, shotIds++, now);
                    if (shot != null) {
                        shots.add(shot);
                    }
                }
            }
            // the helpers
            for (SnowBrain mind : all) {
                List<SnowBrain.Foe> foes = new ArrayList<>();
                for (SnowRound.Member m : r.members()) {
                    if (m.id().equals(mind.id()) || r.friends(mind.id(), m.id())) {
                        continue;
                    }
                    double[] at = where(m.id(), players, minds);
                    ArrayDeque<double[]> t = tracks.get(m.id());
                    double vx = t.size() > 1 ? (t.getLast()[0] - t.getFirst()[0]) / (t.size() - 1) : 0;
                    double vz = t.size() > 1 ? (t.getLast()[1] - t.getFirst()[1]) / (t.size() - 1) : 0;
                    foes.add(new SnowBrain.Foe(m.id(), m.npc(), !m.npc() && little.contains(m.name()), r.score(m.id()),
                            at[0], a.y(), at[1], height(m.id(), minds), vx, vz, r.frosty(m.id(), now)));
                }
                List<SnowBrain.Ball> balls = new ArrayList<>();
                if (skill.dodge() > 0) {
                    for (Shot sh : shots) {
                        if (!sh.thrower.equals(mind.id()) && !r.friends(mind.id(), sh.thrower)) {
                            balls.add(new SnowBrain.Ball(sh.id, sh.x, sh.y, sh.z, sh.vx, sh.vy, sh.vz));
                        }
                    }
                }
                SnowBrain.Throw t = mind.tick(now, skill, s, a, foes, balls, r.topScore(), all, rng);
                if (t != null) {
                    npcThrows++;
                    shots.add(new Shot(shotIds++, mind.id(), true, now, t.fx(), t.fy(), t.fz(), t.v()));
                }
            }
            // the snowballs
            List<SnowArena.Box> forts = a.forts();
            for (Iterator<Shot> it = shots.iterator(); it.hasNext(); ) {
                Shot sh = it.next();
                double nx = sh.x + sh.vx;
                double ny = sh.y + sh.vy;
                double nz = sh.z + sh.vz;
                double best = 2;
                UUID target = null;
                for (SnowRound.Member m : r.members()) {
                    if (m.id().equals(sh.thrower) || r.friends(sh.thrower, m.id())) {
                        continue;
                    }
                    double[] at = where(m.id(), players, minds);
                    SnowArena.Box box = new SnowArena.Box(at[0] - 0.3, a.y(), at[1] - 0.3, at[0] + 0.3,
                            a.y() + height(m.id(), minds), at[1] + 0.3).grow(sh.npc ? SnowballFight.NPC_REACH
                            : s.hitReach());
                    double t = box.crossedAt(sh.x, sh.y, sh.z, nx, ny, nz);
                    if (t >= 0 && t < best) {
                        best = t;
                        target = m.id();
                    }
                }
                double wall = 2;
                for (SnowArena.Box f : forts) {
                    double t = f.crossedAt(sh.x, sh.y, sh.z, nx, ny, nz);
                    if (t >= 0 && t < wall) {
                        wall = t;
                    }
                }
                if (target != null && best <= wall) {
                    it.remove();
                    SnowRound.Hit h = r.hit(sh.thrower, target, now);
                    if (h == SnowRound.Hit.POINT && minds.containsKey(target)) {
                        minds.get(target).hit(now);
                    }
                    if (h == SnowRound.Hit.POINT && players.containsKey(target)) {
                        hitsOnBots.merge(players.get(target).bot.name(), 1, Integer::sum);
                        if (sh.npc) {
                            helperHitsOnBots.merge(players.get(target).bot.name(), 1, Integer::sum);
                        }
                    }
                    continue;
                }
                if (wall <= 1 || ny < a.y() || a.shotGone(nx, ny, nz) || now - sh.at > SnowballFight.SHOT_MS) {
                    it.remove();
                    continue;
                }
                sh.x = nx;
                sh.y = ny;
                sh.z = nz;
                sh.vx *= SnowAim.DRAG;
                sh.vy = sh.vy * SnowAim.DRAG - SnowAim.GRAVITY;
                sh.vz *= SnowAim.DRAG;
            }
        }
        Map<String, Integer> botScores = new LinkedHashMap<>();
        for (Body b : players.values()) {
            botScores.put(b.bot.name(), r.score(b.id));
        }
        List<Integer> helperScores = new ArrayList<>();
        int dodges = 0;
        for (SnowBrain m : all) {
            helperScores.add(r.score(m.id()));
            dodges += m.dodges();
        }
        return new Result(botScores, helperScores, hitsOnBots, helperHitsOnBots, npcThrows, dodges, r.teamScore(Team.RED),
                r.teamScore(Team.GREEN));
    }

    private static double[] where(UUID id, Map<UUID, Body> players, Map<UUID, SnowBrain> minds) {
        Body b = players.get(id);
        if (b != null) {
            return new double[] {b.x, b.z};
        }
        SnowBrain m = minds.get(id);
        return new double[] {m.x(), m.z()};
    }

    private static double height(UUID id, Map<UUID, SnowBrain> minds) {
        SnowBrain m = minds.get(id);
        return m != null && m.crouched() ? 1.5 : 1.8;
    }

    /** A player runs about their own part of the square: a new place every second or two, at a person's walk. */
    private static void walk(Body b, SnowArena a, SnowRound r, Random rng, long now, Mode mode) {
        if (now >= b.walkAt) {
            b.walkAt = now + 1_000 + rng.nextInt(1_500);
            double reach = a.r() - 1.0;
            double lo = mode == Mode.TEAMS ? -reach : -reach;
            double hi = mode == Mode.TEAMS ? -1.0 : reach; // red's half in red against green
            b.tx = a.x() + lo + (hi - lo) * rng.nextDouble();
            b.tz = a.z() - reach + 2 * reach * rng.nextDouble();
        }
        double dx = b.tx - b.x;
        double dz = b.tz - b.z;
        double d = Math.hypot(dx, dz);
        double step = 4.3 / 20;
        if (d > step) {
            b.x += dx / d * step;
            b.z += dz / d * step;
        }
    }

    /** A player's throw: at the nearest one they could hit (no fort between), where that one is now, or a miss. */
    private static Shot botThrow(Body b, SnowRound r, SnowArena a, Map<UUID, Body> players, Map<UUID, SnowBrain> minds,
                                 Random rng, int id, long now) {
        double ey = a.y() + 1.62;
        UUID best = null;
        double bestD = Double.MAX_VALUE;
        for (SnowRound.Member m : r.members()) {
            if (m.id().equals(b.id) || r.friends(b.id, m.id())) {
                continue;
            }
            double[] at = where(m.id(), players, minds);
            double d = Math.hypot(at[0] - b.x, at[1] - b.z);
            if (SnowBrain.blocked(a, b.x, ey, b.z, at[0], a.y() + 0.9, at[1])) {
                d += 100; // behind a fort: only when nobody else is in the open
            }
            if (d < bestD) {
                bestD = d;
                best = m.id();
            }
        }
        if (best == null) {
            return null;
        }
        double[] at = where(best, players, minds);
        double dx = at[0] - b.x;
        double dz = at[1] - b.z;
        double flat = Math.max(0.01, Math.hypot(dx, dz));
        double off = rng.nextDouble() < b.bot.aim() ? 0 : (1.3 + 1.5 * rng.nextDouble()) * (rng.nextBoolean() ? 1 : -1);
        double tx = at[0] + (-dz / flat) * off;
        double tz = at[1] + (dx / flat) * off;
        double cy = a.y() + height(best, minds) * 0.5;
        SnowAim.Vec v = SnowAim.velocity(tx - b.x, cy - ey, tz - b.z, SnowAim.PLAYER_SPEED);
        return new Shot(id, b.id, false, now, b.x + dx / flat * 0.3, ey, b.z + dz / flat * 0.3, v);
    }
}
