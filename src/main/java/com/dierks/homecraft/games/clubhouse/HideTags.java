package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.NoPush;
import org.bukkit.Bukkit;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Hide and Seek's name tags (0.61.0): a name tag shows through walls, so a hider's would give them away. While a round
 * is on, everyone in it (and every NPC helper's body) is on one main-scoreboard team, {@value #TEAM}, whose name tags
 * are never shown and whose players never push each other (as the Clubhouse's no-push team, {@link NoPush}, which they
 * come from: a player is on one team of a scoreboard at a time).
 *
 * <p><b>Put back as it was.</b> {@link #on} remembers the team each one was on (in the Clubhouse, the no-push team) and
 * {@link #off} puts them back on it, if it still exists and the caller still wants them there (a player leaving the
 * Clubhouse is not put back on the no-push team the Clubhouse is taking them off). The Clubhouse takes a leaver out of
 * the round before it takes them off the no-push team, so the two never cross. The team is saved with the world, so
 * after a crash its members stay on it with nothing to put back: {@link #clearAll} (the game's start) empties it.
 *
 * <p>With the TAB plugin this hides no player (TAB has teams of its own): {@link Veil} asks TAB as well.
 *
 * <p>Nothing here throws: a scoreboard that isn't there (no server, a test) is a no-op.
 */
final class HideTags {

    /** The team's name on the main scoreboard. */
    static final String TEAM = "hcm_hide";

    /** The teams nobody on them has a name tag: nobody is put back on one. */
    private static final Set<String> HIDING = Set.of(TEAM, ParlorGuard.TEAM, Veil.OUTSIDE);

    static boolean hides(String team) {
        return team != null && HIDING.contains(team);
    }

    /** The main scoreboard's teams, as this needs them: the live one is Bukkit's, a test's is a map. */
    interface Board {

        /** The team {@code entry} is on, or {@code null}. */
        String teamOf(String entry);

        /** Make sure {@code team} exists, its name tags never show and nobody on it pushes. */
        void ensureHidden(String team);

        boolean exists(String team);

        /** Put {@code entry} on {@code team} (off any other team it was on). */
        void add(String team, String entry);

        void remove(String team, String entry);

        /** Everyone on {@code team} (empty when it doesn't exist). */
        Set<String> entries(String team);
    }

    private final Supplier<Board> board;
    /** The team this one keeps. */
    private final String team;
    /** Who is on the team through this helper now → the team they were on before ({@code null}: none). */
    private final Map<String, String> held = new HashMap<>();

    HideTags(Supplier<Board> board) {
        this(board, TEAM);
    }

    /** The same over a team of its own (the Game Parlor's, {@link ParlorGuard}). */
    HideTags(Supplier<Board> board, String team) {
        this.board = board;
        this.team = team;
    }

    /** Over the main scoreboard, read when it is used. */
    static HideTags live(String team) {
        return new HideTags(HideTags::mainBoard, team);
    }

    /** The team {@code entry} is on now, or {@code null}. */
    String teamOf(String entry) {
        Board b = board();
        try {
            return b == null || entry == null ? null : b.teamOf(entry);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** {@code entry} (a player's name, or an entity's id) has no name tag until {@link #off}. False if it couldn't. */
    boolean on(String entry) {
        if (entry == null) {
            return false;
        }
        Board b = board();
        if (b == null) {
            return false;
        }
        try {
            if (held.containsKey(entry)) {
                return true;
            }
            String before = b.teamOf(entry);
            b.ensureHidden(team);
            b.add(team, entry);
            held.put(entry, team.equals(before) ? null : before);
            return true;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * {@code entry}'s name tag back: off the team, and back on the team they came from when it still exists, they are on
     * no other, and {@code backTo} says yes to it.
     */
    void off(String entry, Predicate<String> backTo) {
        if (entry == null) {
            return;
        }
        boolean mine = held.containsKey(entry);
        String before = held.remove(entry);
        Board b = board();
        if (b == null) {
            return;
        }
        try {
            if (team.equals(b.teamOf(entry))) {
                b.remove(team, entry);
            }
            if (mine && before != null && b.exists(before) && b.teamOf(entry) == null
                    && (backTo == null || backTo.test(before))) {
                b.add(before, entry);
            }
        } catch (RuntimeException | LinkageError e) {
            // a scoreboard that fails can't be put back
        }
    }

    boolean isOn(String entry) {
        return entry != null && held.containsKey(entry);
    }

    /** Everyone this helper put on the team, off it (the round is over, or the game stopping). Returns how many. */
    int offAll(Predicate<String> backTo) {
        int n = 0;
        for (String entry : Set.copyOf(held.keySet())) {
            off(entry, backTo);
            n++;
        }
        return n;
    }

    /** The game is starting: the team is emptied (it survives a crash) and nothing remembered. Returns how many. */
    int clearAll() {
        held.clear();
        Board b = board();
        if (b == null) {
            return 0;
        }
        try {
            if (!b.exists(team)) {
                return 0;
            }
            Set<String> left = new HashSet<>(b.entries(team));
            for (String entry : left) {
                b.remove(team, entry);
            }
            return left.size();
        } catch (RuntimeException | LinkageError e) {
            return 0;
        }
    }

    private Board board() {
        try {
            return board.get();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Bukkit's main scoreboard, or {@code null} while there is none. */
    private static Board mainBoard() {
        if (Bukkit.getServer() == null) {
            return null;
        }
        ScoreboardManager m = Bukkit.getScoreboardManager();
        Scoreboard s = m == null ? null : m.getMainScoreboard();
        return s == null ? null : new Live(s);
    }

    /** {@link Board} over a real scoreboard. */
    private record Live(Scoreboard s) implements Board {

        @Override
        public String teamOf(String entry) {
            Team t = s.getEntryTeam(entry);
            return t == null ? null : t.getName();
        }

        @Override
        public void ensureHidden(String team) {
            Team t = s.getTeam(team);
            if (t == null) {
                t = s.registerNewTeam(team);
            }
            if (t.canSeeFriendlyInvisibles()) {
                t.setCanSeeFriendlyInvisibles(false);
            }
            if (t.getOption(Team.Option.NAME_TAG_VISIBILITY) != Team.OptionStatus.NEVER) {
                t.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
            }
            if (t.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.NEVER) {
                t.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            }
        }

        @Override
        public boolean exists(String team) {
            return s.getTeam(team) != null;
        }

        @Override
        public void add(String team, String entry) {
            Team t = s.getTeam(team);
            if (t != null) {
                t.addEntry(entry);
            }
        }

        @Override
        public void remove(String team, String entry) {
            Team t = s.getTeam(team);
            if (t != null) {
                t.removeEntry(entry);
            }
        }

        @Override
        public Set<String> entries(String team) {
            Team t = s.getTeam(team);
            return t == null ? Set.of() : Set.copyOf(t.getEntries());
        }
    }
}
