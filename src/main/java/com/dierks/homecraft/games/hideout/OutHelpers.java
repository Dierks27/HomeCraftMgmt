package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.clubhouse.HideRound;
import com.dierks.homecraft.games.clubhouse.Veil;
import com.dierks.homecraft.games.cpu.CpuLevel;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcBodies;
import com.dierks.homecraft.games.cpu.NpcCrowd;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The regulars who hide outside: each stands crouched in a place found in the real country round the leader
 * ({@link OutNooks}) from the start of the count, and doesn't move, sound or show until it is found or the time is up. The
 * places are worked out off the main thread from copies of chunks that are loaded anyway; no block is ever written. Their
 * bodies are the NPC players' own ({@link NpcBodies}), their names hidden with everybody's ({@link Veil}). Main thread only,
 * but for the search.
 */
public final class OutHelpers implements WorldNpcs {

    /** The NPC players' word for where one is. */
    private static final String WHERE = OutSettings.ID;
    /** How far under and over the leader is looked (blocks): up the hill and upstairs, but nobody hides deep down a cave. */
    private static final int UNDER = 8;
    private static final int OVER = 16;
    /** The places stay good for this long (ms), while the leader stays near where they were worked out. */
    private static final long FRESH_MS = 120_000;
    private static final int WAVES = 3;

    /** The places round one spot. */
    private static final class Search {
        final UUID leader;
        final World world;
        final OutNooks.Cell middle;
        final int radius;
        final long at = System.nanoTime();
        /** Null while it still looks. */
        List<OutNooks.Nook> found;

        Search(UUID leader, World world, OutNooks.Cell middle, int radius) {
            this.leader = leader;
            this.world = world;
            this.middle = middle;
            this.radius = radius;
        }

        boolean covers(Player p, int radius) {
            Location l = p.getLocation();
            return radius == this.radius && p.getWorld() == world && p.getUniqueId().equals(leader)
                    && System.nanoTime() - at < FRESH_MS * 1_000_000L && cell(l).equals(middle);
        }
    }

    /** One regular who hides. */
    private static final class Body {
        final CpuPlayer npc;
        final Location at;
        /** The mannequin whose name is hidden already. */
        UUID tagged;
        boolean found;
        int waves;
        long glowsUntil;

        Body(CpuPlayer npc, Location at) {
            this.npc = npc;
            this.at = at;
        }

        String key() {
            return "hideout:" + npc.key();
        }
    }

    private final Game game;
    private final Veil veil;
    private final Random rng = new Random();
    private final Map<UUID, Body> cast = new LinkedHashMap<>();
    /** Where somebody hid last round. */
    private Set<OutNooks.Cell> last = new HashSet<>();
    /** What is known for each leader who has the screen open, or had: two may choose at once, far from each other. */
    private final Map<UUID, Search> searches = new HashMap<>();
    private NpcBodies bodies;
    private CpuPlayers npcs;
    private HideRound round;
    private long ticks;

    public OutHelpers(Game game, Veil veil) {
        this.game = game;
        this.veil = veil;
    }

    private static HomeCraftManagement plugin() {
        return org.bukkit.plugin.java.JavaPlugin.getPlugin(HomeCraftManagement.class);
    }

    private static OutNooks.Cell cell(Location l) {
        return new OutNooks.Cell(l.getBlockX(), l.getBlockY(), l.getBlockZ());
    }

    // ---- the search ---------------------------------------------------------------------------------------------

    /** The screen opens: the good places round {@code leader} are looked for, if they aren't known already. */
    public void prepare(Player leader, int radius) {
        Search known = searches.get(leader.getUniqueId());
        if (known != null && known.covers(leader, radius)) {
            return;
        }
        Search s = new Search(leader.getUniqueId(), leader.getWorld(), cell(leader.getLocation()), radius);
        searches.put(s.leader, s);
        int chunks = (s.middle.x() + radius + 1 >> 4) - (s.middle.x() - radius - 1 >> 4) + 1;
        Map<Long, ChunkSnapshot> copies = new HashMap<>(chunks * chunks * 2);
        for (int x = s.middle.x() - radius - 1 >> 4; x <= s.middle.x() + radius + 1 >> 4; x++) {
            for (int z = s.middle.z() - radius - 1 >> 4; z <= s.middle.z() + radius + 1 >> 4; z++) {
                if (s.world.isChunkLoaded(x, z)) {
                    copies.put(chunk(x, z), s.world.getChunkAt(x, z).getChunkSnapshot(false, false, false, false));
                }
            }
        }
        int floor = Math.max(s.world.getMinHeight(), s.middle.y() - UNDER);
        int top = Math.min(s.world.getMaxHeight() - 1, s.middle.y() + OVER);
        long seed = rng.nextLong();
        HomeCraftManagement plugin = plugin();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<OutNooks.Nook> found;
            try {
                found = OutNooks.of(ground(copies, s, floor, top), s.middle, radius, new Random(seed));
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(Level.WARNING, game.name() + ": no hiding places for the helpers", e);
                found = List.of();
            }
            List<OutNooks.Nook> result = found;
            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> s.found = ours(s, result));
            }
        });
    }

    private static long chunk(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private static OutGround ground(Map<Long, ChunkSnapshot> copies, Search s, int floor, int top) {
        int minX = s.middle.x() - s.radius - 1;
        int minZ = s.middle.z() - s.radius - 1;
        int wide = 2 * s.radius + 3;
        OutGround g = new OutGround(minX, floor, minZ, wide, top - floor + 1);
        Map<Material, Integer> kinds = new java.util.EnumMap<>(Material.class);
        for (int x = minX; x < minX + wide; x++) {
            for (int z = minZ; z < minZ + wide; z++) {
                ChunkSnapshot c = copies.get(chunk(x >> 4, z >> 4));
                for (int y = floor; c != null && y <= top; y++) {
                    Material m = c.getBlockType(x & 15, y, z & 15);
                    g.set(x, y, z, kinds.computeIfAbsent(m, k -> OutGround.kind(k.name(), k.isCollidable(), k.isOccluding())));
                }
            }
        }
        return g;
    }

    /** Each place asked about once: never in somebody else's land. */
    private List<OutNooks.Nook> ours(Search s, List<OutNooks.Nook> all) {
        Player p = Bukkit.getPlayer(s.leader);
        if (p == null) {
            return List.of();
        }
        List<OutNooks.Nook> out = new ArrayList<>(all);
        out.removeIf(n -> plugin().protection().claimedByOthers(p, new Location(s.world, n.at().x(), n.at().y(), n.at().z())));
        return out;
    }

    /** How many good places {@code leader} has round them (0 while it still looks). */
    public int ready(UUID leader, int radius) {
        Search s = searches.get(leader);
        return s == null || s.radius != radius || s.found == null ? 0 : s.found.size();
    }

    /** The places round {@code middle} are {@code found} (the tests). */
    void know(UUID leader, World world, OutNooks.Cell middle, int radius, List<OutNooks.Nook> found) {
        Search s = new Search(leader, world, middle, radius);
        s.found = found;
        searches.put(leader, s);
    }

    /** {@code leader} is gone. */
    public void forget(UUID leader) {
        searches.remove(leader);
    }

    // ---- the round ----------------------------------------------------------------------------------------------

    /**
     * Up to {@code n} regulars for {@code leader}'s round, each with a place to hide (claimed here; {@link #clear} gives them back). Fewer or none
     * where there is no place, nobody free, or one of {@code players} wants no NPCs.
     */
    public List<HideRound.Cast> cast(int n, Player leader, int radius, List<UUID> players) {
        clear();
        CpuPlayers c = CpuPlayers.of(plugin().games());
        Search search = searches.get(leader.getUniqueId());
        if (n <= 0 || c == null || ready(leader.getUniqueId(), radius) == 0 || leader.getWorld() != search.world
                || !NpcCrowd.welcome(players, c::wants)) {
            return List.of();
        }
        npcs = c;
        OutNooks.Cell middle = cell(leader.getLocation()); // they may have walked a few steps since
        List<OutNooks.Nook> good = new ArrayList<>(search.found);
        good.removeIf(k -> !OutNooks.fits(k.at(), middle, radius) || !stillGood(search.world, k.at()));
        List<HideRound.Cast> out = new ArrayList<>();
        Set<OutNooks.Cell> taken = new HashSet<>();
        List<CpuPlayer> who = NpcCrowd.pick(c.roster(), new HashSet<>(c.busy()), n, c.rng());
        for (OutNooks.Nook k : OutNooks.pick(good, Math.min(n, who.size()), last, rng)) {
            CpuPlayer npc = who.get(out.size());
            if (!c.claim(npc, WHERE)) {
                break;
            }
            Location at = new Location(search.world, k.at().x() + 0.5, k.at().y(), k.at().z() + 0.5);
            at.setYaw(facing(search.world, k.at()));
            cast.put(npc.id(), new Body(npc, at));
            taken.add(k.at());
            out.add(new HideRound.Cast(npc.id(), CpuRoster.tagged(c.name(npc)), true));
        }
        last = taken;
        return out;
    }

    /** Whether a body still fits there, a moment before it comes: nothing in it, a whole block under it. */
    private static boolean stillGood(World w, OutNooks.Cell c) {
        if (!w.isChunkLoaded(c.x() >> 4, c.z() >> 4)) {
            return false;
        }
        Block feet = w.getBlockAt(c.x(), c.y(), c.z());
        Block head = feet.getRelative(0, 1, 0);
        return feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()
                && feet.getRelative(0, -1, 0).getType().isOccluding();
    }

    /** With its back to what hides it, looking out. */
    private static float facing(World w, OutNooks.Cell c) {
        int x = 0;
        int z = 0;
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (w.getBlockAt(c.x() + s[0], c.y(), c.z() + s[1]).isPassable()) {
                x += s[0];
                z += s[1];
            }
        }
        return (float) Math.toDegrees(Math.atan2(-x, z));
    }

    /** The round they were cast for begins: their bodies come at the next tick. */
    public void begin(HideRound r) {
        round = r;
    }

    public boolean present(UUID id) {
        return cast.containsKey(id);
    }

    /** Where {@code id}'s feet are: x, y, z, or {@code null}. */
    public double[] feet(UUID id) {
        Body b = cast.get(id);
        return b == null ? null : new double[]{b.at.getX(), b.at.getY(), b.at.getZ()};
    }

    public BoundingBox box(UUID id) {
        Body b = cast.get(id);
        if (b == null) {
            return null;
        }
        Mannequin m = bodies == null ? null : bodies.body(b.key());
        return m != null ? m.getBoundingBox() : BoundingBox.of(b.at.clone().add(-0.3, 0, -0.3), b.at.clone().add(0.3, 1.5, 0.3));
    }

    /** Whose body {@code e} is, or {@code null}. */
    public UUID npcOf(Entity e) {
        if (e instanceof Mannequin && bodies != null) {
            for (Body b : cast.values()) {
                Mannequin m = bodies.body(b.key());
                if (m != null && m.getUniqueId().equals(e.getUniqueId())) {
                    return b.npc.id();
                }
            }
        }
        return null;
    }

    /** {@code id} was found: it stands up and waves. */
    public void found(UUID id) {
        Body b = cast.get(id);
        if (b != null) {
            b.found = true;
            b.waves = WAVES;
        }
    }

    /** The time is up: whoever wasn't found stands up, waves, and glows for {@code ticks}. */
    public void reveal(int ticks) {
        for (Body b : cast.values()) {
            if (!b.found) {
                b.glowsUntil = this.ticks + ticks;
                found(b.npc.id());
            }
        }
    }

    // ---- WorldNpcs ------------------------------------------------------------------------------------------------

    @Override
    public void tick(CpuPlayers c, long tick) {
        ticks++;
        npcs = c;
        if (cast.isEmpty()) {
            return;
        }
        if (round == null || round.phase() == HideRound.Phase.DONE) {
            clear();
            return;
        }
        if (bodies == null) {
            bodies = new NpcBodies(c);
        }
        for (Body b : List.copyOf(cast.values())) {
            HideRound.Member m = round.member(b.npc.id());
            if (m == null || m.role() == HideRound.Role.OUT) {
                down(b);
                continue;
            }
            Mannequin body = bodies.place(b.key(), b.npc, CpuLevel.EASY, b.at, b.found ? Pose.STANDING : Pose.SNEAKING, false, false);
            if (body == null) {
                continue; // nobody near: it is there again when the chunk is
            }
            if (!body.getUniqueId().equals(b.tagged) && veil.hideBody(body)) {
                body.setCustomNameVisible(false);
                b.tagged = body.getUniqueId();
            }
            boolean glows = ticks < b.glowsUntil;
            if (glows != body.isGlowing()) {
                body.setGlowing(glows);
            }
            if (b.waves > 0 && ticks % 10 == 0) {
                bodies.swing(b.key());
                b.waves--;
            }
        }
        if (ticks % 20 == 1 && !cast.isEmpty()) {
            bodies.views(cast.values().iterator().next().at.getWorld());
        }
    }

    /** Home: a puff, its name given back, and free for another game. */
    private void down(Body b) {
        cast.remove(b.npc.id());
        Mannequin m = bodies == null ? null : bodies.body(b.key());
        if (m != null) {
            veil.showBody(m);
            b.at.getWorld().spawnParticle(Particle.POOF, b.at.clone().add(0, 0.8, 0), 12, 0.25, 0.5, 0.25, 0.02);
            bodies.remove(b.key());
        }
        if (npcs != null) {
            npcs.release(b.npc, WHERE);
        }
    }

    /** Every body gone and everybody free again. The places stay known for the next round. */
    @Override
    public void clear() {
        for (Body b : List.copyOf(cast.values())) {
            down(b);
        }
        if (bodies != null) {
            bodies.clear();
        }
        round = null;
    }

    @Override
    public String statusLine() {
        if (cast.isEmpty()) {
            return game.name() + ": no helper in a round";
        }
        List<String> out = new ArrayList<>();
        for (Body b : cast.values()) {
            out.add(b.npc.name() + " at " + b.at.getBlockX() + " " + b.at.getBlockY() + " " + b.at.getBlockZ() + (b.found ? " (found)" : ""));
        }
        return game.name() + " helpers: " + String.join(", ", out);
    }
}
