package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * 0.63.0, the Kitchen's farm: six new crops planted on farmland, grown, picked and broken like vanilla's ({@link Crop}).
 *
 * <p><b>What a plant is.</b> A row in {@code farm_plants} ({@link FarmDao}) and, while its chunk is loaded, a few display
 * entities ({@link PlantViews}). All of them are kept in memory (a family server has a few hundred), by place and by
 * chunk. Nothing is ticked per plant: a plant's stage is worked out from the clock ({@link Growth}), and one task every
 * two seconds looks only at the plants whose next stage has come (a queue by time), so a field of a few hundred costs
 * nothing between stages. A chunk that loads shows its plants as they are now (caught up); one that unloads takes them
 * away.
 *
 * <p><b>The rules.</b> Seeds are planted with a right-click on the top of farmland with nothing over it, only where the
 * player could place a block (Towny and WorldGuard through {@code ProtectionService}, and any other protection that
 * listens for a block being placed, by asking it with a {@link BlockPlaceEvent} of its own). Rice wants water within 4
 * blocks (the same water that keeps farmland wet). A plant keeps its farmland from drying out, as a vanilla crop does,
 * and pops off with what breaking it gives when the farmland is trampled, broken, pushed or blown up, or water or a
 * block takes its place. The listener is {@link FarmListener}.
 */
public final class FarmService {

    /** How often the queue is looked at (ticks): growth shows within two seconds of its time. */
    static final long PERIOD_TICKS = 40L;
    /** How far a farm's water may be (blocks, each way), as vanilla's farmland. */
    static final int WATER_REACH = 4;
    /** How far from broken grass water counts toward rice seeds. */
    static final int GRASS_WATER_REACH = 3;
    /** Who sees a plant ripen (blocks). */
    static final double SPARKLE_RANGE = 32;

    private final HomeCraftManagement plugin;
    private final FarmDao dao;
    private final NamespacedKey key;
    private final PlantViews looks;
    private final Random rnd = new Random();

    private FarmSettings settings = FarmSettings.OFF;
    private final Map<Plant.Pos, Plant> plants = new HashMap<>();
    private final Map<Plant.Chunk, Set<Plant.Pos>> byChunk = new HashMap<>();
    private final Map<Plant.Pos, PlantViews.View> views = new HashMap<>();
    /** Every farm entity standing, to its plant's place. */
    private final Map<UUID, Plant.Pos> owned = new HashMap<>();
    /** Each loaded plant's next stage time, and the queue of them by time (stale entries are skipped). */
    private final Map<Plant.Pos, Long> dueAt = new HashMap<>();
    private final PriorityQueue<Due> queue = new PriorityQueue<>();
    /** Chunks that loaded, to show next tick. */
    private final Set<Plant.Chunk> toShow = new LinkedHashSet<>();
    private boolean showQueued;
    private BukkitTask task;
    private boolean loaded;
    /** True while the farm asks the server whether a player may build (its own guards let that ask through). */
    private boolean probing;

    private record Due(long at, Plant.Pos pos) implements Comparable<Due> {
        @Override
        public int compareTo(Due o) {
            return Long.compare(at, o.at);
        }
    }

    public FarmService(HomeCraftManagement plugin, FarmDao dao) {
        this.plugin = plugin;
        this.dao = dao;
        this.key = new NamespacedKey(plugin, "farm_plant");
        this.looks = new PlantViews(plugin, key);
    }

    // ---- lifecycle ----------------------------------------------------------------------------------------------------

    /** Read the settings and (the first time) every plant, sweep leftovers, show the loaded plants, start the queue. */
    public void start() {
        readSettings();
        if (!loaded) {
            try {
                for (Plant p : dao.all()) {
                    index(p);
                }
                loaded = true;
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Farm: could not read the plants - nothing grows until the next"
                        + " start.", e);
                return;
            }
        }
        int swept = 0;
        for (World w : Bukkit.getWorlds()) {
            swept += sweep(w.getEntities());
        }
        if (swept > 0) {
            plugin.getLogger().info("Farm: swept " + swept + " leftover plant entit" + (swept == 1 ? "y" : "ies") + ".");
        }
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                Plant.Chunk ck = new Plant.Chunk(w.getName(), c.getX(), c.getZ());
                if (byChunk.containsKey(ck)) {
                    showChunk(w, ck);
                }
            }
        }
        if (task == null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, PERIOD_TICKS, PERIOD_TICKS);
        }
        plugin.getLogger().info("Farm: " + plants.size() + " plant" + (plants.size() == 1 ? "" : "s") + ", "
                + views.size() + " in loaded chunks" + (settings.enabled() ? "" : " (the farm is switched off)") + ".");
    }

    /** {@code /hcm reload}: the new settings (the plants stay as they are). */
    public void reload() {
        readSettings();
    }

    private void readSettings() {
        settings = FarmSettings.parse(plugin.getConfig(), m -> plugin.getLogger().warning("Config: " + m));
    }

    /** Every plant's entities taken away (the rows stay); the queue stops. */
    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (PlantViews.View v : views.values()) {
            PlantViews.remove(v);
        }
        views.clear();
        owned.clear();
        dueAt.clear();
        queue.clear();
        toShow.clear();
    }

    // ---- reading ------------------------------------------------------------------------------------------------------

    public FarmSettings settings() {
        return settings;
    }

    HomeCraftManagement plugin() {
        return plugin;
    }

    NamespacedKey key() {
        return key;
    }

    PlantViews looks() {
        return looks;
    }

    /** Whether the farm's own place-check is running (its guards let it through). */
    boolean probing() {
        return probing;
    }

    /** The plant at {@code pos} as it is now, or null. */
    public Plant plant(Plant.Pos pos) {
        Plant p = plants.get(pos);
        return p == null ? null : Growth.now(p, now(), step(p));
    }

    /** The plant standing on the farmland {@code soil} (its block is the one above), or null. */
    Plant onSoil(Block soil) {
        return plant(new Plant.Pos(soil.getWorld().getName(), soil.getX(), soil.getY() + 1, soil.getZ()));
    }

    /** The plant whose block {@code b} is, or null. */
    Plant at(Block b) {
        return plant(new Plant.Pos(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
    }

    /** The plant an entity belongs to (a farm entity), or null. */
    Plant ofEntity(Entity e) {
        Plant.Pos pos = owned.get(e.getUniqueId());
        if (pos == null) {
            pos = looks.tagOf(e);
        }
        return pos == null ? null : plant(pos);
    }

    /** Whether {@code e} is a farm entity (standing or a leftover). */
    boolean isFarmEntity(Entity e) {
        return owned.containsKey(e.getUniqueId()) || looks.tagOf(e) != null;
    }

    /** Every plant (as now), for the status line. */
    public List<Plant> all() {
        long now = now();
        List<Plant> out = new ArrayList<>(plants.size());
        for (Plant p : plants.values()) {
            out.add(Growth.now(p, now, step(p)));
        }
        return out;
    }

    /** How many plants have entities standing now, and how many entities. */
    public int[] standing() {
        return new int[]{views.size(), owned.size()};
    }

    long now() {
        try {
            return plugin.clock().nowMillis();
        } catch (RuntimeException e) {
            return System.currentTimeMillis();
        }
    }

    long step(Plant p) {
        return Growth.step(settings.growMinutes(), p.crop(), p.pos());
    }

    /** Whether the farm is in {@code w} (the settings' worlds, or the economy's). */
    public boolean inWorld(World w) {
        return w != null && settings.inWorld(w.getName(), economyWorlds());
    }

    private List<String> economyWorlds() {
        try {
            return plugin.config().worlds().economyEnabled();
        } catch (RuntimeException ignored) {
            return List.of(); // no economy settings: every world
        }
    }

    /** When each admin was last told why the farm is not in a world ({@link FarmSettings#adminHint}): not every click. */
    private final Map<UUID, Long> hinted = new HashMap<>();
    private static final long HINT_EVERY_MS = 30_000;

    // ---- the index ----------------------------------------------------------------------------------------------------

    private void index(Plant p) {
        plants.put(p.pos(), p);
        byChunk.computeIfAbsent(p.pos().chunk(), k -> new LinkedHashSet<>()).add(p.pos());
    }

    private void unindex(Plant.Pos pos) {
        plants.remove(pos);
        Set<Plant.Pos> in = byChunk.get(pos.chunk());
        if (in != null) {
            in.remove(pos);
            if (in.isEmpty()) {
                byChunk.remove(pos.chunk());
            }
        }
        dueAt.remove(pos);
        PlantViews.View v = views.remove(pos);
        if (v != null) {
            for (UUID id : PlantViews.ids(v)) {
                owned.remove(id);
            }
            PlantViews.remove(v);
        }
    }

    /** How many plants a chunk has. */
    int inChunk(Plant.Chunk c) {
        Set<Plant.Pos> in = byChunk.get(c);
        return in == null ? 0 : in.size();
    }

    // ---- the views ----------------------------------------------------------------------------------------------------

    /** A chunk loaded: its plants are shown next tick (once its own load has finished). */
    void chunkLoaded(World w, int cx, int cz) {
        Plant.Chunk c = new Plant.Chunk(w.getName(), cx, cz);
        if (!byChunk.containsKey(c)) {
            return;
        }
        toShow.add(c);
        if (!showQueued) {
            showQueued = true;
            Bukkit.getScheduler().runTask(plugin, this::showPending);
        }
    }

    private void showPending() {
        showQueued = false;
        List<Plant.Chunk> now = new ArrayList<>(toShow);
        toShow.clear();
        for (Plant.Chunk c : now) {
            World w = Bukkit.getWorld(c.world());
            if (w != null && w.isChunkLoaded(c.cx(), c.cz())) {
                showChunk(w, c);
            }
        }
    }

    /** A chunk unloads: its plants' entities go (they are never saved). */
    void chunkUnloaded(World w, int cx, int cz) {
        Plant.Chunk c = new Plant.Chunk(w.getName(), cx, cz);
        toShow.remove(c);
        Set<Plant.Pos> in = byChunk.get(c);
        if (in == null) {
            return;
        }
        for (Plant.Pos pos : in) {
            hide(pos);
        }
    }

    private void hide(Plant.Pos pos) {
        PlantViews.View v = views.remove(pos);
        dueAt.remove(pos);
        if (v != null) {
            for (UUID id : PlantViews.ids(v)) {
                owned.remove(id);
            }
            PlantViews.remove(v);
        }
    }

    /** Show every plant of a loaded chunk as it is now; a plant whose farmland is gone pops off. */
    private void showChunk(World w, Plant.Chunk c) {
        Set<Plant.Pos> in = byChunk.get(c);
        if (in == null) {
            return;
        }
        for (Plant.Pos pos : new ArrayList<>(in)) {
            PlantViews.View v = views.get(pos);
            if (v != null && v.whole()) {
                continue;
            }
            if (v != null) {
                hide(pos);
            }
            Plant p = plant(pos);
            if (p == null) {
                continue;
            }
            if (!soilOk(w, pos)) {
                pop(p, "its farmland is gone");
                continue;
            }
            plants.put(pos, p);
            show(w, p);
        }
    }

    /** Make {@code p}'s entities, set each player's view of them, and queue its next stage. */
    private void show(World w, Plant p) {
        PackModels pack = plugin.packModels();
        PlantViews.View v;
        try {
            v = looks.spawn(w, p, pack != null && pack.active());
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Farm: could not show the plant at " + p.pos(), e);
            return;
        }
        views.put(p.pos(), v);
        for (UUID id : PlantViews.ids(v)) {
            owned.put(id, p.pos());
        }
        for (Player pl : w.getPlayers()) {
            looks.show(pl, v, draws(pl));
        }
        queue(p);
    }

    private void queue(Plant p) {
        long at = Growth.nextAt(p, step(p));
        if (at == Long.MAX_VALUE) {
            dueAt.remove(p.pos());
            return;
        }
        dueAt.put(p.pos(), at);
        queue.add(new Due(at, p.pos()));
    }

    /** {@code p} changed (grown, fed, picked): its entities show it, its next stage is queued. */
    private void refresh(Plant p) {
        PlantViews.View v = views.get(p.pos());
        World w = Bukkit.getWorld(p.world());
        if (v == null || w == null) {
            return;
        }
        if (!v.whole()) {
            hide(p.pos());
            show(w, p);
            return;
        }
        boolean fruit = looks.update(w, v, p);
        if (fruit && v.fruit != null) {
            owned.put(v.fruit.getUniqueId(), p.pos());
            for (Player pl : w.getPlayers()) {
                looks.show(pl, v, draws(pl));
            }
        }
        queue(p);
    }

    /** Whether {@code p} is drawn HCM's pack. */
    boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    /** {@code p}'s view of every plant in their world: the picture or the stand-in, by their pack. */
    void setViews(Player p) {
        if (p == null || !p.isOnline()) {
            return;
        }
        boolean d = draws(p);
        String world = p.getWorld().getName();
        for (PlantViews.View v : views.values()) {
            if (v.pos.world().equals(world)) {
                looks.show(p, v, d);
            }
        }
    }

    /** A chunk's entities loaded: any farm entity that isn't standing for a plant now is a leftover and goes. */
    int sweep(Collection<Entity> entities) {
        List<Entity> gone = leftovers(entities, Entity::getUniqueId, looks::tagOf, owned.keySet());
        for (Entity e : gone) {
            e.remove();
        }
        return gone.size();
    }

    /**
     * The leftovers among {@code entities} (pure): each that carries the farm's tag ({@code tag} gives its plant's
     * place, or null for any other entity) but isn't one of the entities standing for a plant now ({@code standing}).
     * A farm entity is never saved with its chunk, so one that loads from it is always left over from before (a crash,
     * an older build): it goes, whatever plant it names, and the plant (if it is still there) is shown afresh.
     */
    static <E> List<E> leftovers(Collection<E> entities, java.util.function.Function<E, UUID> id,
                                 java.util.function.Function<E, Plant.Pos> tag, Set<UUID> standing) {
        List<E> out = new ArrayList<>();
        for (E e : entities) {
            if (!standing.contains(id.apply(e)) && tag.apply(e) != null) {
                out.add(e);
            }
        }
        return out;
    }

    // ---- the clock ----------------------------------------------------------------------------------------------------

    /** Every two seconds: the plants whose next stage has come grow (only those), and the patrol's few are looked at. */
    void tick() {
        patrol();
        long now = now();
        int guard = 0;
        while (!queue.isEmpty() && queue.peek().at() <= now && guard++ < 2_000) {
            Due d = queue.poll();
            Long want = dueAt.get(d.pos());
            if (want == null || want != d.at()) {
                continue; // stale: the plant changed since
            }
            dueAt.remove(d.pos());
            Plant stored = plants.get(d.pos());
            PlantViews.View v = views.get(d.pos());
            World w = Bukkit.getWorld(d.pos().world());
            if (stored == null || v == null || w == null) {
                continue;
            }
            Plant p = Growth.now(stored, now, step(stored));
            if (!soilOk(w, p.pos())) {
                pop(p, "its farmland is gone");
                continue;
            }
            plants.put(p.pos(), p);
            int was = v.stage;
            refresh(p);
            if (p.ripe() && was < Crop.RIPE) {
                sparkle(w, p, Particle.HAPPY_VILLAGER, 6);
            }
        }
    }

    /** The patrol's place in the standing plants, and how many it looks at each tick. */
    private final List<Plant.Pos> patrolRound = new ArrayList<>();
    private int patrolAt;
    static final int PATROL_EACH_TICK = 8;

    /**
     * A few standing plants each tick, round and round (a few hundred take a minute or so): one whose farmland went
     * without an event (WorldEdit, {@code /fill}, another plugin) pops off, and one whose entities were killed is shown
     * again. Eight block lookups every two seconds, however big the farm.
     */
    private void patrol() {
        if (patrolAt >= patrolRound.size()) {
            patrolRound.clear();
            patrolRound.addAll(views.keySet());
            patrolAt = 0;
        }
        for (int i = 0; i < PATROL_EACH_TICK && patrolAt < patrolRound.size(); i++) {
            Plant.Pos pos = patrolRound.get(patrolAt++);
            PlantViews.View v = views.get(pos);
            World w = Bukkit.getWorld(pos.world());
            if (v == null || w == null || !w.isChunkLoaded(pos.x() >> 4, pos.z() >> 4)) {
                continue;
            }
            Plant p = plant(pos);
            if (p == null) {
                continue;
            }
            if (!soilOk(w, pos)) {
                pop(p, "its farmland is gone");
            } else if (!v.whole()) {
                hide(pos);
                show(w, p);
            }
        }
    }

    // ---- the actions --------------------------------------------------------------------------------------------------

    /** Why {@code player} can't plant {@code crop} on {@code soil} now, or null when they can (nothing is changed). */
    String refusal(Player player, Block soil, Crop crop) {
        if (!builder(player)) {
            return "You can't plant in " + player.getGameMode().name().toLowerCase(java.util.Locale.ROOT) + " mode.";
        }
        if (!settings.enabled()) {
            return "The farm is switched off.";
        }
        if (!inWorld(soil.getWorld())) {
            List<String> here = new ArrayList<>();
            for (World w : Bukkit.getWorlds()) {
                here.add(w.getName());
            }
            return settings.notHere(economyWorlds(), here);
        }
        if (soil.getType() != Material.FARMLAND) {
            return "Seeds go on farmland: till the ground with a hoe first.";
        }
        Block space = soil.getRelative(0, 1, 0);
        if (!space.isEmpty() || at(space) != null) {
            return "Something is growing there already.";
        }
        if (inChunk(new Plant.Pos(space.getWorld().getName(), space.getX(), space.getY(), space.getZ()).chunk())
                >= settings.maxPlantsPerChunk()) {
            return "This field is full! Plant a little further away.";
        }
        if (crop.wantsWater() && settings.riceNeedsWater() && !nearWater(soil, WATER_REACH, 0, 1)) {
            return "Rice needs water nearby! Plant it within 4 blocks of water.";
        }
        return null;
    }

    /** Whether {@code p} may change blocks at all (survival or creative; adventure and spectator players may not). */
    static boolean builder(Player p) {
        return p != null && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.CREATIVE);
    }

    /** {@code player} plants {@code crop} on {@code soil} with the seeds in {@code hand}; true when it was planted. */
    boolean plant(Player player, Block soil, Crop crop, EquipmentSlot hand) {
        String no = refusal(player, soil, crop);
        if (no != null) {
            player.sendActionBar(com.dierks.homecraft.util.Text.of("&e" + no));
            if (settings.enabled() && builder(player) && !inWorld(soil.getWorld()) && player.hasPermission("hcm.admin")) {
                // an admin can put it right: say which setting, in chat where it stays to be read
                long now = System.currentTimeMillis();
                Long last = hinted.get(player.getUniqueId());
                if (last == null || now - last >= HINT_EVERY_MS) {
                    hinted.put(player.getUniqueId(), now);
                    player.sendMessage(com.dierks.homecraft.util.Text.of("&e"
                            + settings.adminHint(soil.getWorld().getName(), economyWorlds())));
                }
            }
            if (crop.wantsWater() && no.startsWith("Rice")) {
                soil.getWorld().spawnParticle(Particle.DRIPPING_WATER, soil.getLocation().add(0.5, 1.2, 0.5), 8,
                        0.3, 0.2, 0.3, 0);
            }
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.7f);
            return false;
        }
        Block space = soil.getRelative(0, 1, 0);
        ItemStack held = player.getInventory().getItem(hand);
        if (!mayBuild(player, space, soil, held, hand)) {
            player.sendActionBar(com.dierks.homecraft.util.Text.of("&cYou can't plant here."));
            return false;
        }
        Plant p = Plant.planted(space.getWorld().getName(), space.getX(), space.getY(), space.getZ(), crop,
                player.getUniqueId(), now());
        try {
            dao.save(p);
        } catch (SQLException e) {
            plugin.getLogger().warning("Farm: could not save a plant at " + p.pos() + ": " + e.getMessage());
            return false;
        }
        index(p);
        if (player.getGameMode() != GameMode.CREATIVE && held != null) {
            held.setAmount(held.getAmount() - 1);
            player.getInventory().setItem(hand, held.getAmount() <= 0 ? null : held);
        }
        show(space.getWorld(), p);
        space.getWorld().playSound(space.getLocation().add(0.5, 0.2, 0.5), Sound.ITEM_CROP_PLANT, 1f, 1f);
        quest(player, com.dierks.homecraft.config.PluginConfig.QuestType.PLANT_CROPS);
        return true;
    }

    /** Bone meal on {@code p}: one stage up. True when it grew (the bone meal is used). */
    boolean feed(Player player, Plant p) {
        Plant fed = Growth.boneMeal(p, now(), step(p));
        if (fed == null) {
            return false;
        }
        if (!save(fed)) {
            return false;
        }
        World w = Bukkit.getWorld(p.world());
        if (w != null) {
            sparkle(w, fed, Particle.HAPPY_VILLAGER, 10);
            w.playSound(center(w, fed), Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        }
        return true;
    }

    /** Pick a ripe {@code p}: its produce pops out and it goes back to growing. True when it was ripe. */
    boolean pick(Player player, Plant p) {
        if (!p.ripe()) {
            return false;
        }
        CropDrops.Drops got = CropDrops.picked(p.crop(), p.stage(), rnd);
        Plant after = Growth.picked(p, now());
        if (!save(after)) {
            return false;
        }
        World w = Bukkit.getWorld(p.world());
        if (w != null) {
            drop(w, p, got);
            w.playSound(center(w, p), p.crop().regrows() ? Sound.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES
                    : Sound.BLOCK_CROP_BREAK, 1f, 1f);
            sparkle(w, p, Particle.HAPPY_VILLAGER, 4);
        }
        quest(player, com.dierks.homecraft.config.PluginConfig.QuestType.HARVEST_CROPS);
        return true;
    }

    /** {@code player} breaks {@code p}: what it gives pops out (nothing in creative), and it is gone. */
    void breakPlant(Player player, Plant p) {
        boolean creative = player != null && player.getGameMode() == GameMode.CREATIVE;
        remove(p, creative ? CropDrops.Drops.NONE : CropDrops.broken(p.crop(), p.stage(), rnd));
        if (p.ripe() && player != null && !creative) {
            quest(player, com.dierks.homecraft.config.PluginConfig.QuestType.HARVEST_CROPS);
        }
    }

    /** {@code p} pops off (its farmland went, water came): what breaking it gives pops out, and it is gone. */
    void pop(Plant p, String why) {
        remove(p, CropDrops.broken(p.crop(), p.stage(), rnd));
    }

    /** An admin grows {@code p} one stage; true when it wasn't ripe. */
    public boolean grow(Plant p) {
        Plant up = Growth.grown(p, now(), step(p));
        if (up == null) {
            return false;
        }
        boolean ok = save(up);
        World w = Bukkit.getWorld(p.world());
        if (ok && w != null) {
            sparkle(w, up, Particle.HAPPY_VILLAGER, 6);
        }
        return ok;
    }

    /** Every plant within {@code radius} of {@code at}, as now. */
    public List<Plant> near(Location at, double radius) {
        List<Plant> out = new ArrayList<>();
        if (at == null || at.getWorld() == null) {
            return out;
        }
        String world = at.getWorld().getName();
        double r2 = radius * radius;
        for (Plant p : all()) {
            if (p.world().equals(world)) {
                double dx = p.x() + 0.5 - at.getX();
                double dy = p.y() + 0.5 - at.getY();
                double dz = p.z() + 0.5 - at.getZ();
                if (dx * dx + dy * dy + dz * dz <= r2) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    private void remove(Plant p, CropDrops.Drops drops) {
        try {
            dao.delete(p.pos());
        } catch (SQLException e) {
            plugin.getLogger().warning("Farm: could not forget the plant at " + p.pos() + ": " + e.getMessage());
        }
        unindex(p.pos());
        World w = Bukkit.getWorld(p.world());
        if (w != null && w.isChunkLoaded(p.x() >> 4, p.z() >> 4)) {
            drop(w, p, drops);
            w.playSound(center(w, p), Sound.BLOCK_CROP_BREAK, 1f, 1f);
            w.spawnParticle(Particle.BLOCK, center(w, p), 10, 0.25, 0.2, 0.25, 0,
                    PlantViews.block(p.crop(), p.stage()));
        }
    }

    /** Store {@code p} and show it; false (nothing changed) when it couldn't be stored. */
    private boolean save(Plant p) {
        try {
            dao.save(p);
        } catch (SQLException e) {
            plugin.getLogger().warning("Farm: could not save the plant at " + p.pos() + ": " + e.getMessage());
            return false;
        }
        plants.put(p.pos(), p);
        refresh(p);
        return true;
    }

    private void drop(World w, Plant p, CropDrops.Drops d) {
        Location at = center(w, p);
        if (d.produce() > 0) {
            w.dropItemNaturally(at, CropItems.produce(p.crop(), d.produce()));
        }
        if (d.seeds() > 0) {
            w.dropItemNaturally(at, CropItems.seeds(p.crop(), d.seeds()));
        }
    }

    private static Location center(World w, Plant p) {
        return new Location(w, p.x() + 0.5, p.y() + 0.3, p.z() + 0.5);
    }

    private void sparkle(World w, Plant p, Particle particle, int n) {
        Location at = center(w, p).add(0, 0.2, 0);
        for (Player pl : w.getPlayers()) {
            if (pl.getLocation().distanceSquared(at) <= SPARKLE_RANGE * SPARKLE_RANGE) {
                pl.spawnParticle(particle, at, n, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    private void quest(Player player, com.dierks.homecraft.config.PluginConfig.QuestType type) {
        try {
            if (player != null && player.getGameMode() != GameMode.CREATIVE && plugin.quests() != null) {
                plugin.quests().record(player, type, 1);
            }
        } catch (RuntimeException ignored) {
            // quests are a bonus: the farm works without them
        }
    }

    // ---- the world ----------------------------------------------------------------------------------------------------

    /** Whether the plant at {@code pos} still has its farmland under it and nothing in its place. */
    static boolean soilOk(World w, Plant.Pos pos) {
        Block space = w.getBlockAt(pos.x(), pos.y(), pos.z());
        return space.isEmpty() && space.getRelative(0, -1, 0).getType() == Material.FARMLAND;
    }

    /** Whether there is water within {@code reach} of {@code b} sideways, from {@code down} below to {@code up} above. */
    static boolean nearWater(Block b, int reach, int down, int up) {
        for (int dy = -down; dy <= up; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    Block n = b.getRelative(dx, dy, dz);
                    Material m = n.getType();
                    if (m == Material.WATER) {
                        return true;
                    }
                    if (m == Material.AIR) {
                        continue;
                    }
                    BlockData data = n.getBlockData();
                    if (data instanceof Waterlogged wl && wl.isWaterlogged()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Biome key of a block ({@code minecraft:plains}), or "" when it can't be read. */
    static String biomeOf(Block b) {
        try {
            return b.getBiome().getKey().toString();
        } catch (RuntimeException | LinkageError e) {
            return "";
        }
    }

    /**
     * Whether {@code player} may build in {@code space} (against {@code against}, holding {@code hand}): Towny and
     * WorldGuard through HCM's protection check (when {@code respect_town_perms} is on), then any protection listening
     * for a block being placed, by asking it with a place event of the farm's own that changes nothing.
     */
    boolean mayBuild(Player player, Block space, Block against, ItemStack hand, EquipmentSlot slot) {
        try {
            if (plugin.config().respectTownPerms() && plugin.protection() != null
                    && !plugin.protection().canBuild(player, space.getLocation())) {
                return false;
            }
        } catch (RuntimeException ignored) {
            // no protection settings: ask the place event alone
        }
        BlockPlaceEvent ask = new BlockPlaceEvent(space, space.getState(), against,
                hand == null ? new ItemStack(Material.AIR) : hand, player, true,
                slot == null ? EquipmentSlot.HAND : slot);
        probing = true;
        try {
            Bukkit.getPluginManager().callEvent(ask);
        } finally {
            probing = false;
        }
        return !ask.isCancelled() && ask.canBuild();
    }

    /** A seed from broken grass ({@code tall}: tall grass or a large fern) at {@code b}, or null for none this time. */
    ItemStack grassSeed(Block b, boolean tall) {
        if (!settings.enabled() || !inWorld(b.getWorld())) {
            return null;
        }
        double chance = tall ? settings.tallGrassChance() : settings.grassChance();
        if (!SeedFinds.drops(chance, rnd.nextDouble())) {
            return null;
        }
        boolean water = nearWater(b, GRASS_WATER_REACH, 2, 1);
        Crop c = SeedFinds.pick(SeedFinds.weights(biomeOf(b), water), rnd.nextDouble());
        return CropItems.seeds(c, 1);
    }

    /** A few seeds for a village house's chest ({@code lootTable} its key), or null for none this time. */
    ItemStack chestSeeds(World w, String lootTable) {
        String biome = SeedFinds.villageBiome(lootTable);
        if (biome == null || !settings.enabled() || !inWorld(w)
                || !SeedFinds.drops(settings.villageChestChance(), rnd.nextDouble())) {
            return null;
        }
        Crop c = SeedFinds.pick(SeedFinds.weights(biome, false), rnd.nextDouble());
        return CropItems.seeds(c, 1 + rnd.nextInt(3));
    }

    /** How many plants there are of each crop and stage (as now). */
    public Map<Crop, int[]> census() {
        Map<Crop, int[]> out = new EnumMap<>(Crop.class);
        for (Crop c : Crop.values()) {
            out.put(c, new int[Crop.STAGES]);
        }
        for (Plant p : all()) {
            out.get(p.crop())[p.stage()]++;
        }
        return out;
    }

    /** The worlds the farm has plants in. */
    public Set<String> worlds() {
        Set<String> out = new HashSet<>();
        for (Plant.Pos p : plants.keySet()) {
            out.add(p.world());
        }
        return out;
    }
}
