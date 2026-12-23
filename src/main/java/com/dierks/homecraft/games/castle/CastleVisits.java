package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.clubhouse.ClubDoor;
import com.dierks.homecraft.games.clubhouse.ClubRoute;
import com.dierks.homecraft.games.clubhouse.ClubVisits;
import com.dierks.homecraft.games.world.Session;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Who comes into the castle and how they go back: every hand-over between home, the Clubhouse and the castle, and what
 * the {@link CastleRoom}s are told of it. {@link Castle} gives it the running castle and the server ({@link Live}); the
 * tests give it the world sessions' own state machine and the Clubhouse's own door, so each way in and out runs for real.
 *
 * <p><b>In.</b> From home: a world session of their own, which keeps their things. From the Clubhouse: their session is
 * handed over in place and moved here; a move that can't be made hands it straight back. Whoever arrives when the
 * castle filled up or closed meanwhile goes back at once.
 *
 * <p><b>Out.</b> Back to the Clubhouse if they came from it (and it takes them), else home. Whatever way somebody is out
 * ({@link #gone}), the castle forgets them once and every room hears it: first that they left, then, when nobody is in
 * any more, that everything of theirs goes away.
 */
final class CastleVisits {

    /** What the castle needs of the server to move somebody. */
    interface Live {

        /** The Clubhouse's door, or {@code null} without one. */
        ClubDoor club();

        /** Someone online, or {@code null}. */
        Player player(UUID id);

        /** Whether a world is loaded. */
        boolean world(String name);

        /** Why no session may begin now (the restart hold, the games closing), or {@code null}. */
        Refusal closed();

        /** A world session of the castle's own; {@code in} once they are there. Tells them why when it can't be. */
        boolean enter(Player p, String world, CastleSite.Spot at, Consumer<Player> in);

        /** The session's own move; {@code there} is told once how it went, or it is false and nothing moved. */
        boolean move(Player p, String world, CastleSite.Spot at, Consumer<Boolean> there);

        /** Their world session, whichever game's, or {@code null}. */
        Session session(Player p);

        /** End their session: home, with their things. */
        void leave(Player p, EndReason why);

        void tell(Player p, String line);

        /** {@link #tell}, with the little sound of a no. */
        void refuse(Player p, String line);

        void refuse(Player p, Refusal why);

        /** On the plaza and counted in: the kit, a bell, a few petals. */
        void welcome(Player p, boolean fromClub);

        /** They get up from whatever they sit on: nobody goes anywhere sitting. */
        void rise(Player p);

        /** What the castle put on them comes off, while they are still in its session. */
        void calm(Player p);

        /** They are out: nothing of theirs (a ring of petals, a fall, the idle clock) is waited for. */
        void forget(UUID id);
    }

    private final Game castle;
    private final Supplier<CastleService> service;
    private final Live live;
    private final List<CastleRoom> rooms;
    private final Runnable empty;
    /** Who was handed out from the Clubhouse: they go back there, not home. */
    private final Set<UUID> fromClub = new HashSet<>();

    /** @param empty the last visitor is out: everything the rooms have goes away */
    CastleVisits(Game castle, Supplier<CastleService> service, List<CastleRoom> rooms, Live live, Runnable empty) {
        this.empty = empty;
        this.castle = castle;
        this.service = service;
        this.rooms = rooms;
        this.live = live;
    }

    // ---- in -------------------------------------------------------------------------------------------------------

    /**
     * Into the castle, by whichever way is theirs.
     *
     * @return whether they are on their way (told why when not)
     */
    boolean visit(Player p) {
        CastleService s = service.get();
        UUID id = p.getUniqueId();
        String why = s == null ? CastleText.CLOSED : s.joinRefusal(id);
        if (why != null) {
            return refuse(p, why);
        }
        String world = s.world();
        CastleSite.Spot at = world.isEmpty() || !live.world(world) ? null : s.arrival();
        if (at == null) {
            return refuse(p, CastleText.FIXING);
        }
        ClubDoor club = live.club();
        if (club != null && club.seatable(id)) {
            return fromClubhouse(club, p, world, at);
        }
        return live.enter(p, world, at, this::arrived);
    }

    /**
     * The hand-out from the Clubhouse, as the Floor Is Lava's: nothing is taken or moved before the entry check passes;
     * the session becomes the castle's in place, then its own teleport takes them to the plaza. A move that can't be made
     * hands them straight back: they are still in the Clubhouse.
     */
    private boolean fromClubhouse(ClubDoor club, Player p, String world, CastleSite.Spot at) {
        UUID id = p.getUniqueId();
        if (!ClubRoute.sameWorld(club, world)) {
            return refuse(p, CastleText.NO_ROOM);
        }
        Refusal closed = live.closed();
        if (closed != null) {
            live.refuse(p, closed);
            return false;
        }
        if (!club.handOut(p, castle, CastleService.REF)) {
            return refuse(p, CastleText.NO_ROOM);
        }
        fromClub.add(id);
        boolean moving = live.move(p, world, at, ok -> {
            if (ok) {
                arrived(p);
            } else {
                handBack(club, p);
            }
        });
        return moving || handBack(club, p);
    }

    /** The move to the castle failed: the session is the Clubhouse's again, and they are told. Always false. */
    private boolean handBack(ClubDoor club, Player p) {
        fromClub.remove(p.getUniqueId());
        club.handBack(p, ClubVisits.Kind.VISIT);
        return refuse(p, CastleText.NO_ROOM);
    }

    /** On the plaza, with a session: counted in and welcomed; or back again if it closed or filled up meanwhile. */
    private void arrived(Player p) {
        UUID id = p.getUniqueId();
        CastleService s = service.get();
        String why = s == null ? CastleText.CLOSED : s.joined(id);
        if (why != null) {
            live.tell(p, why);
            sendBack(p);
            return;
        }
        live.welcome(p, fromClub.contains(id));
        for (CastleRoom room : rooms) {
            room.came(p);
        }
    }

    private boolean refuse(Player p, String line) {
        live.refuse(p, line);
        return false;
    }

    // ---- out ------------------------------------------------------------------------------------------------------

    /** A visit is over: back to the Clubhouse if they came from it, else home with their things. */
    void sendBack(Player p) {
        if (!ours(p)) {
            return;
        }
        live.rise(p);
        if (!backToClub(p)) {
            live.leave(p, EndReason.FINISH);
        }
    }

    /**
     * Back to the Clubhouse, for a visitor who was handed out from it: the castle forgets them and the session is handed
     * back in place. False (still the castle's session) when they didn't come from it, it is closed or closing for a
     * restart, or it couldn't take them: the caller sends them home.
     */
    private boolean backToClub(Player p) {
        UUID id = p.getUniqueId();
        ClubDoor club = fromClub.contains(id) ? live.club() : null;
        Session sess = live.session(p);
        if (club == null || club.closingForRestart() || sess == null || !ClubRoute.sameWorld(club, sess.world())) {
            return false;
        }
        gone(id); // the castle first: the session isn't ending, so nothing else tells it
        live.calm(p);
        return club.takeIn(p, ClubVisits.Kind.VISIT, CastleText.BACK_IN_CLUB);
    }

    /** {@link #sendBack}, and out of the castle at once: it is closing or being replaced, and waits for nobody's trip. */
    void sendOut(UUID id) {
        Player p = live.player(id);
        if (p != null) {
            sendBack(p);
        }
        gone(id);
    }

    /** Everyone out, before a new castle takes this one's place. */
    void allOut() {
        CastleService s = service.get();
        if (s != null) {
            s.visitors().forEach(this::sendOut);
        }
    }

    /**
     * A visitor is out, whatever way, and only once: nobody waits for them, and the rooms hear it. (A session's end has
     * already put their own effects back.)
     */
    void gone(UUID id) {
        fromClub.remove(id);
        live.forget(id);
        CastleService s = service.get();
        if (s == null || !s.visiting(id)) {
            return;
        }
        s.left(id);
        for (CastleRoom room : rooms) {
            room.left(id);
        }
        if (s.visitors().isEmpty()) {
            empty.run();
        }
    }

    /**
     * Once a second: a visitor whose session ended, or is ending, somewhere the castle wasn't told is gone; and with
     * {@code closing} (a restart is a minute away) everyone goes home, for the Clubhouse is closing too.
     *
     * @return who is in and stays
     */
    List<Player> second(boolean closing) {
        List<Player> in = new ArrayList<>();
        CastleService s = service.get();
        for (UUID id : s == null ? List.<UUID>of() : s.visitors()) {
            Player p = live.player(id);
            if (p == null || !inside(p)) {
                gone(id);
            } else if (closing) {
                live.tell(p, CastleText.RESTART_HOME);
                live.rise(p);
                live.leave(p, EndReason.FINISH);
            } else {
                in.add(p);
            }
        }
        return in;
    }

    /** Who is in and staying, each online. */
    List<Player> here() {
        List<Player> in = new ArrayList<>();
        CastleService s = service.get();
        for (UUID id : s == null ? List.<UUID>of() : s.visitors()) {
            Player p = live.player(id);
            if (p != null && inside(p)) {
                in.add(p);
            }
        }
        return in;
    }

    /** The castle stopped: whoever is still on the way is the framework's to end. */
    void clear() {
        fromClub.clear();
    }

    /** Whether {@code p} is in the castle's own session, and staying. */
    boolean inside(Player p) {
        Session s = live.session(p);
        return s != null && s.phase() == Session.Phase.ACTIVE && castle.id().equals(s.gameId());
    }

    private boolean ours(Player p) {
        Session s = live.session(p);
        return s != null && castle.id().equals(s.gameId());
    }
}
