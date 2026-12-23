package com.dierks.homecraft.games.clubhouse;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Who can open the secret Game Parlor, told to the admins. Its two permissions are everybody's until they are taken away
 * (the owner asked for it open, with a way to lock it down), so a child on the server can open the secret book like anyone
 * else until somebody locks them out. The first time each player who is no admin and can open it is on together with an
 * admin, the admins read so, once ever for that player, with the one command that keeps them out.
 */
final class ParlorKeys {

    static final String ADMIN = "hcm.admin";
    /** How often it is looked at, in seconds. */
    static final int EVERY = 10;
    /** Where it is kept that the admins have read about a player ({@code <key><uuid>}). */
    static final String TOLD = ClubhouseRoom.META_PREFIX + "parlor.told.";

    private ParlorKeys() {
    }

    /**
     * Tell every admin among {@code online} about each other player who can open the Parlor and was not {@code told} of yet.
     *
     * @param remember the player told of now
     * @return who that was
     */
    static List<String> tell(Collection<? extends Player> online, Predicate<UUID> told, Consumer<UUID> remember,
                             java.util.function.BiConsumer<Player, String> say) {
        List<Player> admins = new ArrayList<>();
        List<Player> guests = new ArrayList<>();
        for (Player p : online) {
            if (p.hasPermission(ADMIN)) {
                admins.add(p);
            } else if (ParlorGuard.may(p)) {
                guests.add(p);
            }
        }
        List<String> out = new ArrayList<>();
        for (Player g : guests) {
            if (admins.isEmpty() || told.test(g.getUniqueId())) {
                continue;
            }
            remember.accept(g.getUniqueId());
            out.add(g.getName());
            for (Player a : admins) {
                say.accept(a, line(g.getName()));
            }
        }
        return out;
    }

    static String line(String name) {
        return "&6" + name + " &ecan open the secret Game Parlor. &7To keep them out: &f/lp user " + name + " permission set "
                + SideRooms.PARLOR_PERMISSION + " false &8(only admins read this, once for each player)";
    }
}
