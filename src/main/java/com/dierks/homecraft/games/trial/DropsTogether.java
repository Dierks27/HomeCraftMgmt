package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.clubhouse.ClubDoor;
import com.dierks.homecraft.games.clubhouse.ClubRoute;
import com.dierks.homecraft.games.clubhouse.ClubVisits;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Dropper's group mode on the server (0.68.0): a line-up on a Dropper drops together. The rules are
 * {@link DropTogether}'s (pure) and {@link DropperRun}'s; this class takes everyone in the line-up to the first ledge
 * (from home or from the Clubhouse, as a drop alone gets there), remembers the drops going on, and says who made it
 * when one is over.
 *
 * <p>Each dropper's run is an ordinary Dropper run of their own: its bonks, its kit, Leave game, its finish and
 * (when it landed every level by itself) its board, rewards and caps are exactly a solo drop's, once. Nothing here
 * moves a token.
 */
public final class DropsTogether {

    private final TimeTrials trials;
    /** Line-up id to its drop, while one is on. */
    private final Map<Long, DropTogether> drops = new HashMap<>();
    /** A dropper on their way to the first ledge: the drop their run joins when it is made. */
    private final Map<UUID, DropTogether> coming = new HashMap<>();
    /**
     * The Endless drops where one player of the line-up falls alone, on their own hearts and records: the drop is theirs
     * in {@link #drops} only so that the group knows a game is on until they are done. Their run never joins it.
     */
    private final Map<DropTogether, UUID> alone = new HashMap<>();

    DropsTogether(TimeTrials trials) {
        this.trials = trials;
    }

    /**
     * The leader's Go on a Dropper's line-up (its start was checked by {@code PartyRaces.start}): everyone in it who
     * is free goes to the first ledge. One who is alone drops alone, in the same way.
     */
    void start(Player host, PartyLobby lobby, Course base) {
        GamesService games = trials.games();
        if (drops.containsKey(lobby.id())) {
            return;
        }
        ClubDoor club = trials.raceMode().door();
        List<Player> free = new ArrayList<>();
        for (UUID id : lobby.members()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                continue;
            }
            if (club != null && club.spectator(id)) {
                say(lobby, "&7" + p.getName() + " is watching this one from the Clubhouse.");
                continue;
            }
            boolean inClub = club != null && club.seatable(id);
            if (!inClub && (games.canOpen(p, trials) != null || trials.sessions().session(p) != null
                    || !trials.sessions().home(p))) {
                say(lobby, "&7" + p.getName() + " isn't free to drop right now.");
                continue;
            }
            free.add(p);
        }
        if (free.isEmpty()) {
            games.tell(host, Refusal.of("Nobody is free to drop right now."));
            return;
        }
        if (lobby.start(host.getUniqueId(), 1) != null) {
            return;
        }
        Map<UUID, String> names = new LinkedHashMap<>();
        for (Player p : free) {
            names.put(p.getUniqueId(), p.getName());
        }
        long wait = 20L * games.settings(com.dierks.homecraft.games.group.PlayTogether.SPEC).dropWaitSeconds();
        long[] waits = DropTogether.waits(base, wait);
        boolean endless = EndlessScores.is(base);
        DropTogether drop = endless ? DropTogether.endless(lobby.id(), base.id(), base.name(), names, waits)
                : new DropTogether(lobby.id(), base.id(), base.name(), DropperLayout.levels(base), names, waits);
        drops.put(lobby.id(), drop);
        if (endless && free.size() == 1) {
            UUID id = free.get(0).getUniqueId(); // one alone has their own hearts, flags and records
            alone.put(drop, id);
            if (!trials.beginTogether(free.get(0), base)) {
                drop.left(id);
            }
            return;
        }
        if (endless) {
            for (UUID id : names.keySet()) {
                drop.deepest(id, best(games, id, EndlessScores.DEEP), best(games, id, EndlessScores.TEAM_ALL));
            }
            drop.ask(); // a group with a flag: its leader is asked where from, on the first ledge
        }
        say(lobby, "&bDrop together on " + base.name() + "! &7Everyone jumps on Go; whoever lands waits in the pool"
                + " for the others." + (endless ? " You have 3 hearts together: a level costs one only when nobody lands it"
                + " without a bonk." : ""));
        for (int i = 0; i < free.size(); i++) {
            UUID id = free.get(i).getUniqueId();
            games.later(trials, i / 2, () -> seat(drop, id, base));
        }
    }

    private static long best(GamesService games, UUID id, String board) {
        Long best = games.scores().best(id, EndlessScores.GAME, board);
        return best == null ? 0 : best;
    }

    private void seat(DropTogether drop, UUID id, Course base) {
        Player p = Bukkit.getPlayer(id);
        if (p == null || drops.get(drop.lobbyId()) != drop) {
            drop.left(id);
            return;
        }
        coming.put(id, drop);
        if (!trials.beginTogether(p, base)) {
            coming.remove(id);
            drop.left(id);
            PartyLobby lobby = trials.games().parties().get(drop.lobbyId());
            if (lobby != null) {
                say(lobby, "&7" + p.getName() + " couldn't come to this drop.");
            }
        }
    }

    /** The drop the run just made for {@code id} joins (their entry came from {@link #start}), or {@code null}. */
    DropTogether take(UUID id) {
        return coming.remove(id);
    }

    /** Once a second: a drop where nobody is dropping any more is over. */
    void second() {
        if (drops.isEmpty()) {
            return;
        }
        for (DropTogether drop : new ArrayList<>(drops.values())) {
            coming.entrySet().removeIf(e -> e.getValue() == drop && stale(e.getKey()));
            UUID one = alone.get(drop);
            Player p = one == null ? null : Bukkit.getPlayer(one);
            if (one != null && !falling(trials.run(one), p == null ? null : trials.sessions().session(p), trials.id(),
                    drop.courseId())) {
                drop.left(one);
            }
            if (drop.over()) {
                finish(drop);
            }
        }
    }

    /** Someone on the way whose entry was dropped (hurt, falling, gone): the group never waits for a ghost. */
    private boolean stale(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null && trials.sessions().session(p) != null) {
            return false;
        }
        DropTogether drop = coming.get(id);
        if (drop != null) {
            drop.left(id);
        }
        return true;
    }

    /**
     * Whether somebody who fell alone is still on the course {@code courseId}, or on their way there: the group's game
     * is on until they are done.
     *
     * @param run    their run now, or {@code null}
     * @param s      their session now, or {@code null} (at home, or gone)
     * @param trials Time Trials' id
     */
    static boolean falling(TrialRun run, Session s, String trials, String courseId) {
        if (run != null) {
            return run.course.id().equals(courseId);
        }
        return s != null && (s.phase() == Session.Phase.ENTERING || trials.equals(s.gameId()));
    }

    private void finish(DropTogether drop) {
        drops.remove(drop.lobbyId());
        alone.remove(drop);
        PartyLobby lobby = trials.games().parties().get(drop.lobbyId());
        if (lobby != null) {
            lobby.finish();
        }
        if (drop.endless()) {
            return; // it has no end to sum up: everybody read how deep they got when the hearts were gone
        }
        List<String> chat = new ArrayList<>();
        chat.add("&bDrop together on " + drop.courseName() + ":");
        for (DropTogether.Line l : drop.lines()) {
            chat.add("  " + DropTogether.chatLine(l));
        }
        for (DropTogether.Line l : drop.lines()) {
            Player p = Bukkit.getPlayer(l.id());
            if (p != null) {
                for (String c : chat) {
                    p.sendMessage(Text.of(c));
                }
            }
        }
    }

    /** Whether the line-up's drop is on. */
    public boolean dropping(long lobbyId) {
        return drops.containsKey(lobbyId);
    }

    /** Who the line-up's drop is still waiting for. */
    List<String> stillDropping(long lobbyId) {
        DropTogether drop = drops.get(lobbyId);
        return drop == null ? List.of() : drop.still();
    }

    /**
     * The leader's "End the game" on a drop: everyone still dropping goes back (to the Clubhouse when it is open,
     * else home with their things), nothing more counted. False when {@code leader} hosts no drop.
     */
    boolean endNow(UUID leader) {
        PartyLobby lobby = trials.party().lobby(leader);
        DropTogether drop = lobby == null || !lobby.isHost(leader) ? null : drops.get(lobby.id());
        if (drop == null) {
            return false;
        }
        drop.endNow();
        for (UUID id : lobby.members()) {
            Player p = Bukkit.getPlayer(id);
            TrialRun run = trials.run(id);
            if (p != null && run != null && (run.together == drop || id.equals(alone.get(drop)))) {
                out(p, "&7The drop was ended. Great dropping!");
            }
            drop.left(id);
        }
        return true;
    }

    /** Out of a drop: back to the Clubhouse when it can take them, else home. */
    private void out(Player p, String line) {
        ClubDoor club = Clubhouse.door(trials.games());
        if (club != null && !club.closingForRestart() && ClubRoute.sameWorld(club, p.getWorld().getName())) {
            trials.end(p);
            if (club.takeIn(p, ClubVisits.Kind.VISIT, line)) {
                return;
            }
        }
        p.sendMessage(Text.of(line));
        trials.sessions().leave(p, EndReason.FINISH);
    }

    /** Time Trials is stopping: nothing is kept. */
    void stop() {
        drops.clear();
        coming.clear();
        alone.clear();
    }

    private void say(PartyLobby lobby, String line) {
        for (UUID id : lobby.members()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendMessage(Text.of(line));
            }
        }
    }
}
