package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.engine.BukkitWorldPort;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.games.gen.engine.WorldPort;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.storage.GenMetaDao;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The castle's {@link CastleHost} on the running server: the Games world through Fresh Courses' own port, the claim in
 * {@code hcm_meta}, the region checks against everything else the plugin builds, and the people.
 */
final class LiveCastleHost implements CastleHost {

    private final Castle game;
    private final Map<String, BukkitWorldPort> ports = new HashMap<>();
    private final Map<String, World> portWorlds = new HashMap<>();

    LiveCastleHost(Castle game) {
        this.game = game;
    }

    private GamesService games() {
        return game.games();
    }

    @Override
    public long now() {
        return games().clock().nowMillis();
    }

    @Override
    public long nanoTime() {
        return System.nanoTime();
    }

    @Override
    public <T> CompletableFuture<T> offThread(Supplier<T> work) {
        try {
            return CompletableFuture.supplyAsync(work, r -> Bukkit.getScheduler().runTaskAsynchronously(game.plugin(), r));
        } catch (RuntimeException e) { // the plugin is going away: do it here
            return CastleHost.super.offThread(work);
        }
    }

    @Override
    public Logger logger() {
        return game.log();
    }

    @Override
    public CastleSettings settings() {
        return game.settings();
    }

    /** Fresh Courses' settings (its world, slots, keep area and safe spot), or {@code null}. */
    private DailySettings fresh() {
        try {
            return games().settings(DailyCourses.SPEC);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The Games world, as the Clubhouse finds it: {@code games.fresh.world}, else the first listed. */
    @Override
    public String worldName() {
        DailySettings d = fresh();
        if (d != null && !d.world().isBlank()) {
            return d.world();
        }
        for (String w : games().config().common().worlds()) {
            if (w != null && !w.isBlank()) {
                return w;
            }
        }
        return "";
    }

    @Override
    public WorldPort world(String name) {
        World w = name == null || name.isBlank() ? null : Bukkit.getWorld(name);
        if (w == null) {
            return null;
        }
        String key = w.getName();
        if (portWorlds.get(key) != w) {
            portWorlds.put(key, w);
            ports.put(key, new BukkitWorldPort(game.plugin(), w));
        }
        return ports.get(key);
    }

    @Override
    public String claim() throws Exception {
        return new GenMetaDao(game.plugin().database()).get(CastleService.CLAIM_KEY);
    }

    @Override
    public void claim(String value) throws Exception {
        new GenMetaDao(game.plugin().database()).set(CastleService.CLAIM_KEY, value);
    }

    @Override
    public List<String> regionProblems(Box box, String world) {
        DailySettings d = fresh();
        WorldPort port = world(world);
        Regions.WorldFacts facts = null;
        if (port != null) {
            boolean listed = false;
            for (String w : games().config().common().worlds()) {
                listed |= w != null && w.equalsIgnoreCase(port.name());
            }
            facts = new Regions.WorldFacts(port.name(), listed, port.minHeight(), port.maxHeight(), port.border(),
                    port.spawn(), d == null ? null : d.safeSpot());
        }
        List<Regions.Extra> others = new ArrayList<>(CastleRegions.liveOthers(games()));
        others.addAll(com.dierks.homecraft.games.clubhouse.Clubhouse.townExtra(games())); // Mouse Town, once it stands
        return CastleRegions.problems(box, d, others, handBuilt(), facts);
    }

    /** Every hand-built course's footprint, or {@code null} when the rows can't be read now. */
    private List<Regions.Area> handBuilt() {
        try {
            List<GamesDao.CourseRow> rows = new ArrayList<>(games().dao().courses(Slots.GAME_TRIALS));
            rows.addAll(games().dao().courses(Slots.GAME_GOLF));
            return Regions.handBuilt(rows);
        } catch (SQLException | RuntimeException e) {
            logger().log(Level.WARNING, "Rosebell Castle: could not read the hand-built courses to check its box", e);
            return null;
        }
    }

    @Override
    public List<Person> people() {
        List<Person> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Location l = p.getLocation();
            Session s = games().sessions().session(p);
            out.add(new Person(p.getUniqueId(), p.getName(), l.getWorld() == null ? "" : l.getWorld().getName(),
                    l.getX(), l.getY(), l.getZ(), s == null ? null : s.gameId(), s == null ? null : s.ref()));
        }
        return out;
    }

    @Override
    public boolean anyoneOnline() {
        return !Bukkit.getOnlinePlayers().isEmpty();
    }

    @Override
    public double mspt() {
        return Bukkit.getAverageTickTime();
    }

    /** To {@code games.fresh.safe_spot}, or the world's spawn; someone in another game is their session's to move. */
    @Override
    public void toSafety(UUID player, String world) {
        Player p = Bukkit.getPlayer(player);
        World w = Bukkit.getWorld(world);
        if (p == null || w == null || games().sessions().session(p) != null) {
            return;
        }
        DailySettings d = fresh();
        double[] spot = d == null ? null : d.safeSpot();
        Location at = p.getLocation();
        p.teleport(spot != null ? new Location(w, spot[0], spot[1], spot[2], at.getYaw(), at.getPitch())
                : w.getSpawnLocation());
        p.sendMessage(Text.of(CastleText.MOVED));
    }

    @Override
    public void sendBack(UUID player) {
        game.sendOut(player);
    }

    @Override
    public void tell(UUID player, String line) {
        Player p = Bukkit.getPlayer(player);
        if (p != null && line != null) {
            p.sendMessage(Text.of(line));
        }
    }
}
