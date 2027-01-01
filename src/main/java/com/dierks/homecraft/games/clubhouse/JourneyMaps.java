package com.dierks.homecraft.games.clubhouse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * The JourneyMap mod on a player's own computer: it takes a server's word for what it may show, in the packet its own
 * server plugin sends ({@value #CHANNEL}; read from JourneyMap 6.0.12 for 26.3). So for a round the map in the corner is off
 * and comes back as it was; none of the player's own settings are touched. A map started anew (a join, another world) has
 * forgotten it, so {@link Veil.Book} says it again. A player without JourneyMap is sent nothing.
 */
final class JourneyMaps implements Veil.Charts {

    static final String CHANNEL = "journeymap:perm_req";

    // Every value is a word in quotes, or JourneyMap can't read it. Never "journeymapEnabled" false (the mod stops, with two
    // lines of chat), never "allowDeathPoints" false (it deletes the player's).
    static final String OFF = "{\"journeymapEnabled\":\"true\",\"minimapEnabled\":\"false\",\"radarEnabled\":\"NONE\","
            + "\"playerRadarEnabled\":\"false\",\"playerRadarNamesEnabled\":\"false\",\"villagerRadarEnabled\":\"false\","
            + "\"animalRadarEnabled\":\"false\",\"mobRadarEnabled\":\"false\",\"worldPlayerRadar\":\"NONE\","
            + "\"viewOnlyServerProperties\":\"false\"}";
    static final String NO_PLAYERS = "{\"playerRadarEnabled\":\"false\",\"playerRadarNamesEnabled\":\"false\","
            + "\"worldPlayerRadar\":\"NONE\",\"viewOnlyServerProperties\":\"false\"}";
    /** What JourneyMap itself starts with on a server without its plugin. */
    static final String ON = "{\"worldPlayerRadar\":\"NONE\",\"viewOnlyServerProperties\":\"false\"}";

    /** Nothing in a player's first moments here (ms): their map is only starting. */
    static final long SETTLED_MS = 5_000;

    /** A join and a world. */
    private record Place(int join, UUID world) {
    }

    static String json(Veil.Maps how) {
        return how == null ? ON : how == Veil.Maps.OFF ? OFF : NO_PLAYERS;
    }

    /**
     * The packet (pure).
     *
     * @param serverMod whether JourneyMap's own plugin is on this server
     */
    static byte[] bytes(String json, boolean serverMod) {
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream(text.length + 6);
        out.write(42);
        out.write(0); // not an admin of JourneyMap's
        int n = text.length;
        while ((n & ~0x7F) != 0) {
            out.write(n & 0x7F | 0x80);
            n >>>= 7;
        }
        out.write(n);
        out.writeBytes(text);
        out.write(serverMod ? 1 : 0);
        out.write(serverMod ? 1 : 0); // it keeps the waypoints
        return out.toByteArray();
    }

    @Override
    public Object place(UUID id) {
        try {
            Player p = Bukkit.getServer() == null ? null : Bukkit.getPlayer(id);
            return p == null || System.currentTimeMillis() - p.getLastLogin() < SETTLED_MS
                    || !p.getListeningPluginChannels().contains(CHANNEL) ? null
                    : new Place(System.identityHashCode(p), p.getWorld().getUID());
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public void say(UUID id, Veil.Maps how) {
        try {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                return;
            }
            boolean serverMod = Bukkit.getPluginManager().isPluginEnabled("journeymap");
            if (how == null && serverMod) {
                Bukkit.getMessenger().dispatchIncomingMessage(p, CHANNEL, new byte[]{0}); // its own plugin's answer
                return;
            }
            Plugin hcm = JavaPlugin.getProvidingPlugin(JourneyMaps.class);
            if (!hcm.isEnabled()) { // switched off in the middle of a round: nothing can be sent any more
                if (how == null && !Bukkit.isStopping()) {
                    hcm.getLogger().info("JourneyMap stays off for " + p.getName() + " until they join again or change worlds");
                }
                return;
            }
            if (!Bukkit.getMessenger().isOutgoingChannelRegistered(hcm, CHANNEL)) {
                Bukkit.getMessenger().registerOutgoingPluginChannel(hcm, CHANNEL);
            }
            p.sendPluginMessage(hcm, CHANNEL, bytes(json(how), serverMod));
        } catch (RuntimeException | LinkageError e) {
            // their map stays as it is
        }
    }
}
