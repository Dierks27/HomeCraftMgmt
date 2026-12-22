package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Snowball Fight's setup (0.62.0), before Go: who is in, how they play (everyone for themselves, or red against
 * green, each player on the side they tapped), how long (2, 3 or 5 minutes), and how many NPC helpers join. Pure.
 */
public final class SnowLobby {

    /** How a round is played. */
    public enum Mode {
        /** Everyone for themselves: every hit on anyone is a point. */
        EVERYONE,
        /** Red against green: a hit on the other side is a point for your side. */
        TEAMS
    }

    /** A side in {@link Mode#TEAMS}. */
    public enum Team {
        RED, GREEN;

        public Team other() {
            return this == RED ? GREEN : RED;
        }
    }

    /** Why Go can't start a round yet. */
    public enum Why {
        /** Nobody has joined. */
        NOBODY,
        /** Everyone for themselves needs two at least (a helper counts). */
        NEED_TWO,
        /** Red against green needs someone on each side (helpers fill the emptier one). */
        NEED_OTHER_SIDE
    }

    /** The lengths a round can be, in minutes. */
    public static final List<Integer> MINUTES = List.of(2, 3, 5);
    /** The length a new setup starts on. */
    public static final int DEFAULT_MINUTES = 3;

    /** Who plays, on which side (a side matters only in {@link Mode#TEAMS}). */
    public record Entry(UUID id, String name, Team team) {
    }

    /**
     * What Go starts with: each player and their side, and each helper's side in order; or why not.
     *
     * @param players the players in, in the order they joined
     * @param helpers each helper's side
     * @param why     why not, or {@code null}
     */
    public record Plan(List<Entry> players, List<Team> helpers, Why why) {
    }

    private final Map<UUID, Entry> players = new LinkedHashMap<>();
    private Mode mode = Mode.EVERYONE;
    private int minutes = DEFAULT_MINUTES;
    private int helpers;
    private SkillLevel skill;

    /**
     * A setup. {@code helpersWelcome}: helpers may play with whoever opened it, so a child alone starts with one helper
     * to throw at (and none when they can't play). The helpers are Normal ones.
     */
    public SnowLobby(boolean helpersWelcome) {
        this(helpersWelcome, SkillLevel.DEFAULT);
    }

    /** {@link #SnowLobby(boolean)} starting on config's skill level (0.68.0). */
    public SnowLobby(boolean helpersWelcome, SkillLevel skill) {
        this.helpers = helpersWelcome ? 1 : 0;
        this.skill = skill == null ? SkillLevel.DEFAULT : skill;
    }

    /** How clever the NPC helpers are (0.68.0): a picture choice, kept for the next round's screen. */
    public SkillLevel skill() {
        return skill;
    }

    public void skill(SkillLevel s) {
        if (s != null) {
            skill = s;
        }
    }

    /** {@code id} is in (on red, the side everyone starts on). @return whether they weren't before */
    public boolean join(UUID id, String name) {
        if (id == null || players.containsKey(id)) {
            return false;
        }
        players.put(id, new Entry(id, name == null ? "?" : name, Team.RED));
        return true;
    }

    /** {@code id} is out. @return whether they were in */
    public boolean leave(UUID id) {
        return id != null && players.remove(id) != null;
    }

    public boolean in(UUID id) {
        return id != null && players.containsKey(id);
    }

    public boolean empty() {
        return players.isEmpty();
    }

    public List<UUID> players() {
        return List.copyOf(players.keySet());
    }

    public List<Entry> entries() {
        return List.copyOf(players.values());
    }

    public String name(UUID id) {
        Entry e = players.get(id);
        return e == null ? "?" : e.name();
    }

    public Team team(UUID id) {
        Entry e = players.get(id);
        return e == null ? Team.RED : e.team();
    }

    /** {@code id} plays on {@code team}. @return whether that changed anything */
    public boolean team(UUID id, Team team) {
        Entry e = players.get(id);
        if (e == null || team == null || e.team() == team) {
            return false;
        }
        players.put(id, new Entry(id, e.name(), team));
        return true;
    }

    public Mode mode() {
        return mode;
    }

    public void mode(Mode m) {
        if (m != null) {
            mode = m;
        }
    }

    public int minutes() {
        return minutes;
    }

    /** One of {@link #MINUTES}; anything else is ignored. */
    public void minutes(int m) {
        if (MINUTES.contains(m)) {
            minutes = m;
        }
    }

    public int helpers() {
        return helpers;
    }

    /** {@code n} helpers, kept within 0 and {@code max}. */
    public void helpers(int n, int max) {
        helpers = Math.max(0, Math.min(Math.max(0, max), n));
    }

    /**
     * What Go would start: the players, and each helper's side (each goes to the side with fewer on it, green when
     * even, so a child and a parent on red play the helpers on green); or why not.
     *
     * @param welcome whether helpers may play now
     * @param max     the most helpers
     */
    public Plan plan(boolean welcome, int max) {
        List<Entry> in = entries();
        int n = welcome ? Math.max(0, Math.min(helpers, max)) : 0;
        if (in.isEmpty()) {
            return new Plan(in, List.of(), Why.NOBODY);
        }
        List<Team> sides = new ArrayList<>();
        if (mode == Mode.EVERYONE) {
            for (int i = 0; i < n; i++) {
                sides.add(null);
            }
            return new Plan(in, sides, in.size() + n >= 2 ? null : Why.NEED_TWO);
        }
        int red = 0;
        int green = 0;
        for (Entry e : in) {
            if (e.team() == Team.RED) {
                red++;
            } else {
                green++;
            }
        }
        for (int i = 0; i < n; i++) {
            Team t = red < green ? Team.RED : Team.GREEN;
            sides.add(t);
            if (t == Team.RED) {
                red++;
            } else {
                green++;
            }
        }
        return new Plan(in, sides, red > 0 && green > 0 ? null : Why.NEED_OTHER_SIDE);
    }
}
