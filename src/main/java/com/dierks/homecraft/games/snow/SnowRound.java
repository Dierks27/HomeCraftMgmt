package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One round of the Snowball Fight (0.62.0): a short "3, 2, 1", the throwing, then a celebration. Pure: the time comes
 * in, and what happened goes out as {@link Event}s for the game to show.
 *
 * <p><b>Scoring.</b> A snowball that reaches someone is a point for whoever threw it (in red against green, a point for
 * their side too), unless it is someone on their own side, or themselves. Someone just hit is frosty for a moment
 * ({@code frostMs}): another snowball on them then is a puff of snow and no point, so a little one is never buried in
 * snowballs. Nobody is ever hurt, slowed or out: a hit is only a point.
 *
 * <p><b>Winning.</b> Everyone for themselves: whoever has the most points (all of them on a tie). Red against green:
 * the side with more (both on a tie). Nothing scored at all: everyone wins.
 */
public final class SnowRound {

    public enum Phase { COUNTDOWN, PLAY, END, DONE }

    /** How it ended: played to the end of the time, or stopped (everyone left, the game switched off). */
    public enum Outcome { NONE, FINISHED, STOPPED }

    /** What a snowball reaching someone did. */
    public enum Hit {
        /** A point for the thrower. */
        POINT,
        /** They were still frosty from the last one: a puff of snow, no point. */
        FROSTY,
        /** Someone on the thrower's own side (or the thrower): nothing. */
        FRIEND,
        /** Not now, or not someone in the round: nothing. */
        NONE
    }

    /** Someone in the round: a player or an NPC helper, and their side ({@code null} for everyone for themselves). */
    public record Member(UUID id, String name, boolean npc, Team team) {
    }

    /** What the game shows. */
    public record Event(Kind kind) {
        public enum Kind { GO, ENDED, DONE }
    }

    /** The countdown before the throwing. */
    public static final long COUNTDOWN_MS = 3_000L;
    /** How long someone just hit stays frosty. */
    public static final long FROST_MS = 1_000L;

    private final Mode mode;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final Set<UUID> gone = new LinkedHashSet<>();
    private final Map<UUID, Integer> scores = new HashMap<>();
    private final Map<UUID, Integer> hitsTaken = new HashMap<>();
    private final Map<UUID, Long> frostyUntil = new HashMap<>();
    private final long startedAt;
    private final long playMs;
    private final long endMs;
    private Phase phase = Phase.COUNTDOWN;
    private Outcome outcome = Outcome.NONE;
    private long phaseAt;

    public SnowRound(Mode mode, List<Member> members, long now, long playMs, long endMs) {
        this.mode = mode == null ? Mode.EVERYONE : mode;
        for (Member m : members) {
            Team t = this.mode == Mode.TEAMS ? (m.team() == null ? Team.RED : m.team()) : null;
            this.members.put(m.id(), new Member(m.id(), m.name(), m.npc(), t));
            scores.put(m.id(), 0);
        }
        this.startedAt = now;
        this.phaseAt = now;
        this.playMs = Math.max(1_000L, playMs);
        this.endMs = Math.max(0L, endMs);
    }

    // ---- reading -------------------------------------------------------------------------------------------------

    public Mode mode() {
        return mode;
    }

    public Phase phase() {
        return phase;
    }

    public Outcome outcome() {
        return outcome;
    }

    /** When the round began (its rewards' ref). */
    public long startedAt() {
        return startedAt;
    }

    public long playMs() {
        return playMs;
    }

    /** Everyone still in, in the order they came. */
    public List<Member> members() {
        List<Member> out = new ArrayList<>();
        for (Member m : members.values()) {
            if (!gone.contains(m.id())) {
                out.add(m);
            }
        }
        return out;
    }

    /** {@code id}'s member while they are still in, else {@code null}. */
    public Member member(UUID id) {
        return id == null || gone.contains(id) ? null : members.get(id);
    }

    public boolean in(UUID id) {
        return member(id) != null;
    }

    /** Whether any player (not a helper) is still in. */
    public boolean anyPlayer() {
        for (Member m : members()) {
            if (!m.npc()) {
                return true;
            }
        }
        return false;
    }

    public int score(UUID id) {
        return scores.getOrDefault(id, 0);
    }

    /** How many snowballs reached {@code id} (points or frosty puffs). */
    public int hitsTaken(UUID id) {
        return hitsTaken.getOrDefault(id, 0);
    }

    /** A side's points: everyone who played on it, those who left too (their points stay with the side). */
    public int teamScore(Team t) {
        int n = 0;
        for (Member m : members.values()) {
            if (m.team() == t) {
                n += score(m.id());
            }
        }
        return n;
    }

    /** The most points anyone still in has. */
    public int topScore() {
        int best = 0;
        for (Member m : members()) {
            best = Math.max(best, score(m.id()));
        }
        return best;
    }

    /** Whether {@code id} is frosty at {@code now} (hit a moment ago). */
    public boolean frosty(UUID id, long now) {
        Long until = frostyUntil.get(id);
        return until != null && now < until;
    }

    /** Whether {@code id} may throw now: in, and the throwing is on. */
    public boolean canThrow(UUID id) {
        return phase == Phase.PLAY && in(id);
    }

    /** Milliseconds left of the phase now on (the countdown, the throwing or the celebration). */
    public long left(long now) {
        long length = switch (phase) {
            case COUNTDOWN -> COUNTDOWN_MS;
            case PLAY -> playMs;
            case END -> endMs;
            case DONE -> 0L;
        };
        return Math.max(0L, phaseAt + length - now);
    }

    /** How far the throwing has gone, 0 to 1 (1 before it starts is never shown). */
    public double played(long now) {
        if (phase == Phase.COUNTDOWN) {
            return 0.0;
        }
        if (phase != Phase.PLAY) {
            return 1.0;
        }
        return Math.min(1.0, Math.max(0.0, (now - phaseAt) / (double) playMs));
    }

    /** Whether {@code a} and {@code b} are on the same side (always false for everyone for themselves). */
    public boolean friends(UUID a, UUID b) {
        if (a != null && a.equals(b)) {
            return true;
        }
        Member ma = members.get(a);
        Member mb = members.get(b);
        return mode == Mode.TEAMS && ma != null && mb != null && ma.team() == mb.team();
    }

    /**
     * Who won: the top scorers still in (everyone for themselves), or everyone on the side with more points (both
     * sides on a tie); nothing scored, everyone still in.
     */
    public Set<UUID> winners() {
        Set<UUID> out = new LinkedHashSet<>();
        List<Member> in = members();
        if (mode == Mode.TEAMS) {
            int red = teamScore(Team.RED);
            int green = teamScore(Team.GREEN);
            for (Member m : in) {
                if (red == green || (m.team() == Team.RED) == (red > green)) {
                    out.add(m.id());
                }
            }
            return out;
        }
        int best = topScore();
        for (Member m : in) {
            if (score(m.id()) == best) {
                out.add(m.id());
            }
        }
        return out;
    }

    /** The winning side, or {@code null} for a tie or everyone for themselves. */
    public Team winningTeam() {
        if (mode != Mode.TEAMS) {
            return null;
        }
        int red = teamScore(Team.RED);
        int green = teamScore(Team.GREEN);
        return red == green ? null : red > green ? Team.RED : Team.GREEN;
    }

    // ---- what happens --------------------------------------------------------------------------------------------

    /** The clock moves on: the countdown ends, the time runs out, the celebration ends. */
    public List<Event> tick(long now) {
        List<Event> out = new ArrayList<>();
        if (phase == Phase.COUNTDOWN && now - phaseAt >= COUNTDOWN_MS) {
            phase = Phase.PLAY;
            phaseAt = now;
            out.add(new Event(Event.Kind.GO));
        }
        if (phase == Phase.PLAY && now - phaseAt >= playMs) {
            phase = Phase.END;
            phaseAt = now;
            outcome = Outcome.FINISHED;
            out.add(new Event(Event.Kind.ENDED));
        }
        if (phase == Phase.END && now - phaseAt >= endMs) {
            phase = Phase.DONE;
            phaseAt = now;
            out.add(new Event(Event.Kind.DONE));
        }
        return out;
    }

    /** A snowball {@code thrower} threw reached {@code target} at {@code now}. */
    public Hit hit(UUID thrower, UUID target, long now) {
        if (phase != Phase.PLAY || !in(thrower) || !in(target)) {
            return Hit.NONE;
        }
        if (friends(thrower, target)) {
            return Hit.FRIEND;
        }
        hitsTaken.merge(target, 1, Integer::sum);
        if (frosty(target, now)) {
            return Hit.FROSTY;
        }
        frostyUntil.put(target, now + FROST_MS);
        scores.merge(thrower, 1, Integer::sum);
        return Hit.POINT;
    }

    /**
     * {@code id} left (home, a quit, out of the Hub, a helper gone). The round goes on while a player is still in; the
     * last player leaving stops it at once.
     */
    public List<Event> leave(UUID id, long now) {
        if (id == null || !members.containsKey(id) || !gone.add(id)) {
            return List.of();
        }
        if (phase != Phase.DONE && !anyPlayer()) {
            return abandon(now);
        }
        return List.of();
    }

    /** It stops now, with nothing to celebrate (everyone left, the game or the season switched off). */
    public List<Event> abandon(long now) {
        if (phase == Phase.DONE) {
            return List.of();
        }
        phase = Phase.DONE;
        phaseAt = now;
        outcome = Outcome.STOPPED;
        return List.of(new Event(Event.Kind.DONE));
    }
}
