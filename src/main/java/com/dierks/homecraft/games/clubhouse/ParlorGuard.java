package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.NoPush;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The owner's fixed rule while the server runs ("The casino stuff has to stay in a secret space though - I dont want
 * kids in there"), over what the blocks already do ({@link SecretParlor}). Once a second ({@link #second}):
 * <ul>
 *   <li><b>Nobody without both permissions is in there</b> ({@link SideRooms#PARLOR_WAY_IN}), however they came: a
 *   teleport, a way back after a restart, a permission taken away while they were inside. They are put at an arrival
 *   spot. A teleport into it is stopped before it happens ({@link #keptOut}).</li>
 *   <li><b>Nothing of whoever is in there shows outside</b>: a name tag is seen through floors and walls, and so is the
 *   bar's glowing drink, so everyone inside is on a team whose name tags are never shown ({@link #TEAM}; as Hide and
 *   Seek's, {@link HideTags}), and stops glowing; nobody's locator bar shows their dot; and while somebody is in there, a
 *   map of anybody outside shows no players ({@link Veil}). All end as they leave, quit, or the Clubhouse stops; a
 *   crash's leftovers come off at the start ({@link #start}).</li>
 * </ul>
 * What is heard in there goes to those inside alone ({@code GamesService#parlorSound}).
 */
final class ParlorGuard {

    /** The team's name on the main scoreboard. */
    static final String TEAM = "hcm_parlor";

    /** Where the Parlor is: a player in it, and one inside walls HCM built (an owner-built room's are not known). */
    interface Where {
        boolean in(Player p);

        boolean walled(Player p);

        /** The Parlor and the stadium one goes to from it ({@link Stadium}): as secret the one as the other. */
        static Where of(ClubhouseRoom room, Predicate<Player> stadium) {
            return new Where() {
                @Override
                public boolean in(Player p) {
                    // (the owner's own arrival spot counts a few blocks round it; the walls HCM built, all of the room)
                    return walled(p) || stadium.test(p) || room.inParlor(p.getWorld().getName(), p.getX(), p.getY(), p.getZ());
                }

                @Override
                public boolean walled(Player p) {
                    return stadium.test(p) || room.inParlorWalls(p.getWorld().getName(), p.getX(), p.getY(), p.getZ());
                }
            };
        }
    }

    /** The maps of the others in that world. */
    interface Others {
        void noPlayers(Player p);

        void back(UUID id);

        /** Once a second: what was told is told again where it was forgotten. */
        default void second() {
        }
    }

    private static final Others NOBODY = new Others() {
        @Override
        public void noPlayers(Player p) {
        }

        @Override
        public void back(UUID id) {
        }
    };

    private final HideTags tags;
    /** Who is on the team now: their name on the scoreboard. */
    private final Map<UUID, String> inside = new HashMap<>();
    /** Who is off the locator bar now. */
    private final Set<UUID> offBar = new HashSet<>();
    /** Whether a player is on the Clubhouse's no-push team now (a visitor is put back on it, one gone home isn't). */
    private final Predicate<UUID> visitor;
    /** Ends a player's glow (the bar's drink, an outline seen through every floor) and takes their dot off everyone's bar. */
    private final Consumer<Player> unseen;
    /** The dot of a player who left is back on the locator bar. */
    private final Consumer<UUID> seenAgain;
    private final Others others;
    /** Whose map shows no players now. */
    private final Set<UUID> noPlayers = new HashSet<>();

    ParlorGuard(HideTags tags, Predicate<UUID> visitor, Consumer<Player> unseen, Consumer<UUID> seenAgain) {
        this(tags, visitor, unseen, seenAgain, NOBODY);
    }

    ParlorGuard(HideTags tags, Predicate<UUID> visitor, Consumer<Player> unseen, Consumer<UUID> seenAgain, Others others) {
        this.others = others;
        this.tags = tags;
        this.visitor = visitor;
        this.unseen = unseen;
        this.seenAgain = seenAgain;
    }

    /** The server's own: over the main scoreboard. */
    static ParlorGuard live(Predicate<UUID> visitor) {
        Veil veil = Veil.live(TEAM, LocatorBar.PARLOR);
        return new ParlorGuard(veil.tags(), visitor, veil::cloak, veil::uncloak, new Others() {
            @Override
            public void noPlayers(Player p) {
                veil.maps(p, Veil.Maps.NO_PLAYERS);
            }

            @Override
            public void back(UUID id) {
                veil.mapsBack(id);
            }

            @Override
            public void second() {
                veil.second();
            }
        });
    }

    /** Whether a player may be in the Parlor: both permissions. */
    static boolean may(Player p) {
        return SideRooms.allOf(SideRooms.PARLOR_WAY_IN, p::hasPermission);
    }

    /** Whether a teleport of {@code p} to {@code x, y, z} in {@code world} is stopped: into the Parlor, and they may not. */
    static boolean keptOut(ClubhouseRoom room, Player p, String world, double x, double y, double z) {
        return room != null && room.inParlorWalls(world, x, y, z) && !may(p);
    }

    /** The team is emptied (it survives a crash). Returns how many were still on it. */
    int start() {
        stop();
        return tags.clearAll();
    }

    /**
     * Once a second: whoever may not be in the Parlor is out ({@code putOut}), whoever is in there has no name tag, and
     * whoever left has theirs again.
     *
     * @return who is in the Parlor and may be
     */
    List<UUID> second(Collection<? extends Player> players, Where parlor, Consumer<Player> putOut) {
        List<UUID> in = new ArrayList<>();
        for (Player p : players) {
            if (!parlor.in(p)) {
                continue;
            }
            if (!may(p)) {
                if (parlor.walled(p)) {
                    putOut.accept(p);
                }
                continue;
            }
            in.add(p.getUniqueId());
            entered(p);
        }
        for (UUID id : held()) {
            if (!in.contains(id)) {
                left(id);
            }
        }
        maps(players, in);
        return in;
    }

    /** While somebody is in there, no map of anybody else in that world shows a player. */
    private void maps(Collection<? extends Player> players, List<UUID> in) {
        Set<UUID> now = new HashSet<>();
        for (Player p : in.isEmpty() ? List.<Player>of() : players) {
            if (!in.contains(p.getUniqueId())) {
                now.add(p.getUniqueId());
                others.noPlayers(p);
            }
        }
        for (UUID id : noPlayers) {
            if (!now.contains(id)) {
                others.back(id);
            }
        }
        noPlayers.clear();
        noPlayers.addAll(now);
        others.second();
    }

    /** Everyone something is hidden of now. */
    private Set<UUID> held() {
        Set<UUID> all = new HashSet<>(inside.keySet());
        all.addAll(offBar);
        return all;
    }

    /** {@code p} is in the Parlor: no name tag, no glow, on nobody's locator bar. */
    void entered(Player p) {
        unseen.accept(p);
        offBar.add(p.getUniqueId());
        tagOff(p.getUniqueId(), p.getName());
    }

    /** {@code entry}'s name tag is hidden from here on (unless Hide and Seek hides it already: it is that team's). */
    void tagOff(UUID id, String entry) {
        String on = tags.teamOf(entry);
        if (!inside.containsKey(id) && (TEAM.equals(on) || !HideTags.hides(on)) && tags.on(entry)) {
            inside.put(id, entry);
        }
    }

    /** {@code id} is out of the Parlor (or of the Clubhouse): their name tag back, on the team they came from. */
    void left(UUID id) {
        if (offBar.remove(id)) {
            seenAgain.accept(id);
        }
        String entry = inside.remove(id);
        if (entry != null) {
            tags.off(entry, team -> !HideTags.hides(team) && (!NoPush.TEAM.equals(team) || visitor.test(id)));
        }
    }

    /** Everyone's back (the Clubhouse closed or stopped). */
    void stop() {
        for (UUID id : held()) {
            left(id);
        }
        noPlayers.forEach(others::back);
        noPlayers.clear();
    }

    /** Whether {@code id}'s name tag is hidden by this now. */
    boolean holds(UUID id) {
        return inside.containsKey(id);
    }
}
