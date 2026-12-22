package com.dierks.homecraft.games.golf;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.trial.Parties;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.gui.games.golf.GolfPartyMenu;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Golf together, around the round itself (EVENTS-OWNER-DECISIONS D4; 0.68.0: a group's line-up, no longer a party
 * with invites of its own). The group's leader (or a player alone) picks a golf course on the Play together screen, or
 * taps "Play together" on the course's own screen: that makes the line-up of up to {@value GolfGroup#MAX} through C1's
 * {@link Parties} ({@link #lineUp}: exactly who is in the group, nothing to answer) and opens its screen
 * ({@link GolfPartyMenu}). Only the leader starts (Go is the group's: {@code PlayTogether}); leaving the group takes a
 * player out of the line-up.
 *
 * <p>Starting takes everyone free to hole 1 at once ({@link GolfRounds#startGroup}); from there the round
 * is {@link GolfGroup}'s turn flow. When the round is over the line-up opens again, so the same
 * friends can play again. Nothing here moves tokens: each player's round is a normal round for the
 * boards and rewards, and playing together pays nothing extra.
 */
public final class GolfTogether {

    private final MiniGolf golf;

    GolfTogether(MiniGolf golf) {
        this.golf = golf;
    }

    private GamesService games() {
        return golf.games();
    }

    private Parties parties() {
        return games().parties();
    }

    /** The golf party the player is in, or {@code null}. */
    public PartyLobby party(UUID player) {
        PartyLobby l = parties().of(player);
        return l != null && l.kind() == PartyLobby.Kind.GOLF ? l : null;
    }

    /** A golf party by id, or {@code null} once it closed. */
    public PartyLobby lobby(long id) {
        PartyLobby l = parties().get(id);
        return l != null && l.kind() == PartyLobby.Kind.GOLF ? l : null;
    }

    /**
     * 0.68.0, the group's line-up for a round on {@code courseId}: {@code leader} hosts it and {@code members} are
     * in it (up to {@value GolfGroup#MAX}), with no invite and nothing to answer ({@link Parties#lineUp}). A player
     * alone makes a line-up of one, where NPC golfers may keep them company.
     *
     * @return why not, in plain words, or {@code null} when the line-up stands
     */
    public String lineUp(Player leader, String courseId, List<UUID> members) {
        GolfCourse c = golf.playableCourse(courseId);
        if (c == null) {
            return "That course is closed right now.";
        }
        UUID id = leader.getUniqueId();
        List<UUID> all = new ArrayList<>(members == null ? List.of() : members);
        if (!all.contains(id)) {
            all.add(0, id);
        }
        if (all.size() > GolfGroup.MAX) {
            return "Mini golf fits " + GolfGroup.MAX + " players - you are " + all.size() + ".";
        }
        return parties().lineUp(PartyLobby.Kind.GOLF, c.id(), id, GolfGroup.MAX, all) == null
                ? "Your last game is still going." : null;
    }

    /** The line-up's screen: who's coming and the leader's Go. Nothing when they have no golf line-up. */
    public void openLobby(Player p, Runnable back) {
        PartyLobby l = party(p.getUniqueId());
        if (l == null) {
            p.sendMessage(Text.of("&7Pick a golf course to play first."));
            return;
        }
        new GolfPartyMenu(golf.plugin(), golf, p, l.id(), back).open(p);
    }

    /** Who the line-up's round is still waiting for (their names): everyone in it while it plays. */
    public List<String> stillPlaying(PartyLobby l) {
        List<String> out = new ArrayList<>();
        if (l != null && l.state() == PartyLobby.State.PLAYING) {
            for (UUID id : l.members()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null && games().sessions().session(p) != null
                        && golf.id().equals(games().sessions().session(p).gameId())) {
                    out.add(p.getName());
                }
            }
        }
        return out;
    }

    /**
     * 0.68.0, the leader's "End the game": everyone still on the course leaves their round (Leave game's own way:
     * back to the Clubhouse when they came from it, else home), and the line-up opens again. False when
     * {@code leader} hosts no round.
     */
    public boolean endNow(Player leader) {
        PartyLobby l = party(leader.getUniqueId());
        if (l == null || !l.isHost(leader.getUniqueId()) || l.state() != PartyLobby.State.PLAYING) {
            return false;
        }
        tellParty(l, "&e" + leader.getName() + " ended the round.");
        for (UUID id : l.members()) {
            Player p = Bukkit.getPlayer(id);
            com.dierks.homecraft.games.world.Session s = p == null ? null : games().sessions().session(p);
            if (s != null && golf.id().equals(s.gameId())) {
                games().sessions().leave(p, com.dierks.homecraft.games.EndReason.FINISH);
            }
        }
        l.finish();
        return true;
    }

    /**
     * The host's Start: everyone in the party, online and free, goes to hole 1 at once. Refused (the
     * host told why) unless everyone can play now: a friend still in another game, a restart due, or
     * fewer than 2 players.
     */
    public void start(Player host) {
        PartyLobby l = party(host.getUniqueId());
        if (l == null) {
            games().tell(host, Refusal.of(PartyLobby.Why.NOT_IN.message()));
            return;
        }
        PartyLobby.Why why = l.canStart(host.getUniqueId());
        if (why != null) {
            games().tell(host, Refusal.of(why.message()));
            return;
        }
        GolfCourse c = golf.playableCourse(l.course());
        if (c == null) {
            games().tell(host, Refusal.of("That course is closed right now."));
            return;
        }
        Refusal restart = games().restartRefusal();
        if (restart != null) {
            games().tell(host, restart);
            return;
        }
        List<Player> players = new ArrayList<>();
        for (UUID id : l.members()) {
            Player m = Bukkit.getPlayer(id);
            if (m == null) {
                continue; // gone: they're dropped from the party when they quit
            }
            String busy = startProblem(m, c);
            if (busy != null) {
                tellParty(l, "&7" + busy); // 0.68.0: the others still play; nobody holds the round up
                continue;
            }
            players.add(m);
        }
        List<UUID> npcIds = golf.golfNpcs().coming(l, players); // stage 2: the NPCs keeping them company
        if (players.isEmpty() || players.size() + npcIds.size() < PartyLobby.MIN_PLAYERS) {
            games().tell(host, Refusal.of(PartyLobby.Why.TOO_FEW.message()));
            return;
        }
        if (l.start(host.getUniqueId()) != null) {
            games().tell(host, Refusal.of(PartyLobby.Why.NOT_OPEN.message()));
            return;
        }
        for (Player m : players) {
            m.closeInventory(); // the party screen: a world game starts only with nothing open
        }
        tellParty(l, "&dGolf together &7- everyone to hole 1 of " + c.name() + "!");
        if (!golf.rounds().startGroup(l.id(), c, players)) {
            l.finish(); // nobody could go: open again
            games().tell(host, Refusal.of("Nobody could get to the first tee right now."));
        } else {
            golf.golfNpcs().started(l.id(), players, npcIds); // stage 2: on the shared card, never in a round
        }
    }

    /** Why a party member can't start now, or {@code null}. */
    private String startProblem(Player m, GolfCourse c) {
        if (ClubGolf.waiting(games(), m.getUniqueId(), c.world())) {
            return null; // WP-CH: waiting in the Clubhouse after the last round: handed straight to hole 1
        }
        if (games().sessions().session(m) != null || !games().sessions().home(m)) {
            return m.getName() + " is still in another game.";
        }
        Refusal r = games().canOpen(m, golf);
        return r == null ? null : m.getName() + " can't play golf right now.";
    }

    /** The group's round is over: the party opens again ("play again" with the same friends). */
    void roundOver(long partyId) {
        PartyLobby l = lobby(partyId);
        if (l != null) {
            l.finish();
        }
    }

    /** A quit: the player leaves their golf line-up (a host's passes on). */
    void quit(UUID player) {
        PartyLobby l = party(player);
        if (l == null) {
            return;
        }
        PartyLobby.Left left = parties().leave(player);
        if (!left.closed()) {
            tellParty(l, "&7A player left the round's group.");
        }
    }

    /** Golf stops: every golf party closes. */
    void stop() {
        for (PartyLobby l : parties().all()) {
            if (l.kind() == PartyLobby.Kind.GOLF) {
                parties().close(l.id());
            }
        }
    }

    /** A line to everyone in the party who is online. */
    void tellParty(PartyLobby l, String line) {
        if (l == null) {
            return;
        }
        for (UUID id : l.members()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendMessage(Text.of(line));
                try {
                    Sounds.received(p);
                } catch (RuntimeException | LinkageError ignored) {
                    // a sound is decoration
                }
            }
        }
    }

    /** A player's name for the screens (the party's members may be offline for a moment). */
    public static String name(UUID player) {
        Player p = Bukkit.getPlayer(player);
        if (p != null) {
            return p.getName();
        }
        String n = Bukkit.getOfflinePlayer(player).getName();
        return n == null ? "a player" : n;
    }
}
