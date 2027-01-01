package com.dierks.homecraft.angel;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.angel.AngelClock.Eyes;
import com.dierks.homecraft.angel.AngelRules.No;
import com.dierks.homecraft.angel.AngelRules.Now;
import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.angel.AngelRules.Tap;
import com.dierks.homecraft.angel.AngelRules.Taps;
import com.dierks.homecraft.angel.SkinTints.Skin;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Worn;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.pack.AngelArt;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.Whereabouts;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Snow angels (the owner: "is there any way we can make snow angels?"): tap snow twice, or hold the button, with empty hands,
 * and you flop down on your back, sweep your arms and legs, and get up beside your angel.
 *
 * <p><b>Five seconds</b> ({@link AngelClock}): the client of whoever lies there looks through a camera of ours
 * ({@link AwayCamera}), so they see themselves from above; what lies there is a figure like them ({@link AngelFigure}), and
 * for that long the others see it in their place. The player themselves never moves: not their place, game mode, things or
 * health are touched. Sneaking, being hurt and anything else that happens to them ends it at once ({@link #end}).
 *
 * <p><b>The angel</b> ({@link Angel}) is a picture on the snow ({@link AngelPrint}); no block is changed. It is kept in the
 * database and put up while somebody is near, until its snow is gone, it is snowed over, its days are up or its maker has
 * made too many newer ones. Beside somebody else's one lies down side by side with it, and a heart comes between the two.
 *
 * <p><b>Snow at home:</b> the wand's Snow spell leaves a patch of it ({@link #snowFell}), which is a picture as well. In it one
 * tap is enough, and the wand may stay in the hand ({@link #wand}).
 *
 * <p>Main thread only.
 */
public final class SnowAngels implements Listener {

    public static final String USE = "hcm.angel.use";
    /** On everything here that is in a world: it is ours, and never saved. */
    static final NamespacedKey MARK = new NamespacedKey("homecraftmanagement", "snow_angel");

    /** Angels are put up while somebody is this near (blocks), and looked after this often (ticks). */
    private static final double SEEN = 80;
    private static final int LOOK_TICKS = 40;
    /** Others see somebody lie there from this far. */
    private static final double WATCH = 96;
    /** No monster may be this near. */
    private static final double MONSTER = 6;
    /** Whoever just got up is let be for a moment (ms). */
    private static final long UP_AGAIN_MS = 700;
    /** So many patches of the wand's snow lie at once. */
    private static final int MOST_PATCHES = 12;

    private final HomeCraftManagement plugin;
    private final AngelDao dao;
    private final SkinStore skins;
    private final AwayCamera<Entity> camera;
    private AngelSettings settings = AngelSettings.DEFAULTS;
    /** Every angel there is, the oldest first, and those that are up. */
    private final List<Angel> angels = new ArrayList<>();
    private final Map<Long, AngelPrint> up = new HashMap<>();
    private final Map<String, AngelPrint> hearts = new HashMap<>();
    private final List<LyingSnow> patches = new ArrayList<>();
    private final Map<UUID, Moment> moments = new HashMap<>();
    private final Map<UUID, Taps> taps = new HashMap<>();
    /** When each player last put down or broke a block (ms). */
    private final Map<UUID, Long> built = new HashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();

    public SnowAngels(HomeCraftManagement plugin, AngelDao dao) {
        this.plugin = plugin;
        this.dao = dao;
        this.skins = new SkinStore(r -> Bukkit.getScheduler().runTaskAsynchronously(plugin, r), SkinStore::download,
                s -> plugin.getLogger().info(s));
        this.camera = new AwayCamera<>(new ClientEyes(), s -> plugin.getLogger().warning(s));
    }

    // ---- life ----------------------------------------------------------------------------------------------------------

    public void start() {
        settings = AngelSettings.parse(plugin.getConfig(), plugin.getLogger()::warning);
        for (World w : Bukkit.getWorlds()) {
            sweep(w.getEntitiesByClasses(Display.class, Mannequin.class));
        }
        try {
            angels.addAll(dao.all());
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Snow angels: couldn't read them; the old ones aren't shown", e);
        }
        var clock = Bukkit.getScheduler();
        tasks.add(clock.runTaskTimer(plugin, this::tick, 1, 1));
        tasks.add(clock.runTaskTimer(plugin, this::cameras, 1, 1)); // its own, so that nothing can keep anybody's eyes away
        tasks.add(clock.runTaskTimer(plugin, this::lookAfter, LOOK_TICKS, LOOK_TICKS));
        Bukkit.getOnlinePlayers().forEach(this::skin);
    }

    /** After {@code /hcm reload}. */
    public void reload() {
        settings = AngelSettings.parse(plugin.getConfig(), plugin.getLogger()::warning);
        if (!settings.enabled()) {
            endAll();
            takeDown();
        }
    }

    public void stop() {
        endAll();
        camera.stop();
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
        takeDown();
    }

    private void endAll() {
        for (Moment m : List.copyOf(moments.values())) {
            end(m.player.getUniqueId());
        }
    }

    /** Nothing of ours is in the world any more (the angels are remembered). */
    private void takeDown() {
        up.values().forEach(AngelPrint::remove);
        up.clear();
        hearts.values().forEach(AngelPrint::remove);
        hearts.clear();
        patches.forEach(LyingSnow::remove);
        patches.clear();
    }

    public AngelSettings settings() {
        return settings;
    }

    private static void mark(Entity e) {
        e.getPersistentDataContainer().set(MARK, PersistentDataType.BYTE, (byte) 1);
    }

    private static void sweep(Iterable<? extends Entity> all) {
        for (Entity e : all) {
            if (e.getPersistentDataContainer().has(MARK, PersistentDataType.BYTE)) {
                e.remove();
            }
        }
    }

    /** One of ours that comes out of a saved chunk is a leftover: none is ever saved. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        sweep(e.getEntities());
    }

    /** Whether {@code p} is drawn the pack's models now. */
    private boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    /** Their skin, if it is known; asked for if not. */
    public Skin skin(Player p) {
        try {
            var t = p.getPlayerProfile().getTextures();
            return skins.get(t.getSkin(), t.getSkinModel() == org.bukkit.profile.PlayerTextures.SkinModel.SLIM,
                    System.currentTimeMillis());
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- may they --------------------------------------------------------------------------------------------------------

    private boolean on(Player p) {
        return settings.enabled() && p.hasPermission(USE);
    }

    /** Whether somebody lies in the snow now, and their eyes and clicks aren't where they stand. */
    public boolean lies(Player p) {
        return moments.containsKey(p.getUniqueId()) || camera.isAway(p.getUniqueId());
    }

    /** Whose eyes are away: the one of these there is, so that nobody's are sent away twice (the emotes use it too). */
    public AwayCamera<Entity> camera() {
        return camera;
    }

    /** The Snowball Fight whose square {@code p} may lie in now, or null: they visit the Hub, and no round is on. */
    private SnowballFight square(Player p) {
        if (!Hub.visiting(plugin, p)) {
            return null;
        }
        SnowballFight f = SnowballFight.running(plugin.games());
        return f != null && f.arena() != null && f.round() == null
                && f.arena().world().equals(p.getWorld().getName()) ? f : null;
    }

    private Now now(Player p) {
        PlayerInventory inv = p.getInventory();
        boolean game = (Whereabouts.playing(plugin, p) || Whereabouts.gamesWorld(plugin, p.getWorld()))
                && square(p) == null;
        InventoryType open = p.getOpenInventory().getType();
        Long dug = built.get(p.getUniqueId());
        return new Now(!p.isDead() && p.isOnline() && p.getGameMode() != GameMode.SPECTATOR, game, p.isSneaking(), onGround(p),
                p.isInWater() || p.isInLava() || p.isSwimming(), p.isInsideVehicle() || carries(p), p.isFlying() || p.isGliding(),
                p.isSleeping(), open != InventoryType.CRAFTING && open != InventoryType.CREATIVE, monster(p),
                inv.getItemInMainHand().isEmpty() && inv.getItemInOffHand().isEmpty(),
                dug != null && System.currentTimeMillis() - dug < AngelRules.BUILDING_MS);
    }

    @SuppressWarnings("deprecation") // what the client says is good enough to lie down on
    private static boolean onGround(Player p) {
        return p.isOnGround();
    }

    private static boolean carries(Player p) {
        return p.getPassengers().stream().anyMatch(e -> e instanceof LivingEntity);
    }

    private static boolean monster(Player p) {
        for (Entity e : p.getNearbyEntities(MONSTER, 4, MONSTER)) {
            if (e instanceof Enemy && !e.isDead() || e instanceof Mob m && p.equals(m.getTarget())) {
                return true;
            }
        }
        return false;
    }

    private static double size(Player p) {
        AttributeInstance s = p.getAttribute(Attribute.SCALE);
        return s == null ? 1 : Math.max(0.2, Math.min(3, s.getValue()));
    }

    // ---- the taps ----------------------------------------------------------------------------------------------------------

    private Taps taps(Player p) {
        return taps.computeIfAbsent(p.getUniqueId(), k -> new Taps());
    }

    private LyingSnow patch(Block b) {
        for (LyingSnow s : patches) {
            if (s.at(b)) {
                return s;
            }
        }
        return null;
    }

    /** While somebody lies there their clicks are for whatever the camera looks at: they do nothing. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent e) {
        if (lies(e.getPlayer())) {
            e.setCancelled(true);
            taps(e.getPlayer()).other(System.currentTimeMillis());
        }
    }

    /** A tap on snow with nothing in the hands (last of all, when everybody else has had the click; none is ever taken). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTap(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Block b = e.getClickedBlock();
        if (b == null || !settings.enabled() || lies(p)) {
            return;
        }
        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            sweepAway(p, b);
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND || !settings.tap()) {
            return;
        }
        LyingSnow patch = patch(b);
        Location hit = e.getInteractionPoint();
        Location point = hit == null ? b.getLocation().add(0.5, 1, 0.5) : hit;
        boolean real = SnowGround.snow(b.getType()) && patch == null;
        if (!real && patch == null) {
            SnowballFight f = square(p);
            if (f == null || Double.isNaN(f.snowTop(p.getWorld(), point.getX(), point.getZ()))) {
                return;
            }
        }
        Now now = now(p);
        No no = AngelRules.refusal(now, false);
        if (!on(p) || no != null && no != No.MONSTER) {
            return; // somebody who builds, sneaks, rides or plays only clicked on snow
        }
        Tap tap = taps(p).tap(System.currentTimeMillis(), patch != null);
        if (tap == Tap.PUFF || tap == Tap.FLOP && (no != null || begin(p, point) != null)) {
            puff(point);
        }
    }

    /**
     * Every click with the wand, before it casts: in the wand's own snow it lies down, once; where an angel lies already, and
     * everywhere else, the wand is a wand. @return whether the click was this
     */
    public boolean wand(Player p, Block clicked) {
        Taps t = taps(p);
        LyingSnow patch = clicked == null || !settings.tap() || !on(p) ? null : patch(clicked);
        if (patch == null || angels.stream().anyMatch(a -> patch.words.equals(a.snow()))
                || AngelRules.refusal(now(p), true) != null) {
            t.other(System.currentTimeMillis());
            return false;
        }
        return t.tap(System.currentTimeMillis(), true) == Tap.FLOP
                && begin(p, clicked.getLocation().add(0.5, 1, 0.5)) == null;
    }

    /** A little snow flies up: here one can do something. */
    private static void puff(Location at) {
        at.getWorld().spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 0.1, 0), 8, 0.15, 0.05, 0.15, 0.03);
        at.getWorld().playSound(at, Sound.BLOCK_SNOW_STEP, 0.7f, 1.2f);
    }

    /** Hitting the wand's snow with a shovel sweeps it away, and the angels in it: for whoever wants the lawn back. */
    private void sweepAway(Player p, Block b) {
        if (!Tag.ITEMS_SHOVELS.isTagged(p.getInventory().getItemInMainHand().getType())) {
            return;
        }
        LyingSnow s = patch(b);
        if (s != null && (!plugin.config().respectTownPerms() || plugin.protection().canBuild(p, b.getLocation()))) {
            for (Angel a : List.copyOf(angels)) {
                if (s.words.equals(a.snow())) {
                    gone(a);
                }
            }
            endIn(s);
            s.puff();
            s.remove();
            patches.remove(s);
            s.world.playSound(b.getLocation(), Sound.BLOCK_SNOW_BREAK, 0.9f, 0.9f);
        }
    }

    /** This patch goes: whoever lies in it gets up, and their angel isn't kept (it would bring the snow back). */
    private void endIn(LyingSnow s) {
        for (Moment m : List.copyOf(moments.values())) {
            if (s.words.equals(m.angel.snow())) {
                m.lost = true;
                end(m.player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        built.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        built.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    // ---- lying down --------------------------------------------------------------------------------------------------------

    /** {@code /hcm angel}: lie down here, if there is snow before them. @return why not, or null when they do */
    public No ask(Player p) {
        if (!settings.enabled()) {
            return No.OFF;
        }
        if (!p.hasPermission(USE)) {
            return No.MAY_NOT;
        }
        if (lies(p)) {
            return No.BUSY;
        }
        No no = AngelRules.refusal(now(p), true);
        return no != null ? no : begin(p, null);
    }

    /** @param tapped where on the snow, or null. @return why not, or null when they do */
    private No begin(Player p, Location tapped) {
        Location l = p.getLocation();
        World w = p.getWorld();
        double size = size(p);
        SnowGround snow = new SnowGround(w, l.getY(), patches, square(p));
        List<Spot> friends = new ArrayList<>();
        for (Angel a : angels) {
            if (a.world().equals(w.getName()) && !a.owner().equals(p.getUniqueId())
                    && Math.hypot(a.spot().x() - l.getX(), a.spot().z() - l.getZ()) < 16) {
                friends.add(a.spot());
            }
        }
        for (Moment m : moments.values()) {
            if (m.world.equals(w)) {
                friends.add(m.angel.spot());
            }
        }
        List<Spot> ways = new ArrayList<>();
        LyingSnow in = tapped == null ? null : patch(tapped.clone().subtract(0, 0.5, 0).getBlock());
        if (in == null) {
            in = patch(l.clone().subtract(0, 0.5, 0).getBlock());
        }
        if (in != null) {
            ways.addAll(SnowPatch.ways(in.cells(), l.getX(), l.getY(), l.getZ(), l.getYaw(), size));
        }
        ways.addAll(AngelRules.ways(l.getX(), l.getY(), l.getZ(), l.getYaw(), size,
                tapped == null ? null : new double[]{tapped.getX(), tapped.getZ()}));
        boolean[] seen = new boolean[1];
        Spot s = AngelRules.find(ways, friends, snow, at -> {
            seen[0] = true;
            return room(p, at) > 0;
        }, l.getX(), l.getZ());
        if (s == null) {
            return seen[0] ? No.NO_ROOM : No.NO_SNOW;
        }
        double[] heart = s.at(0, 0);
        String kind = null;
        if (square(p) != null) {
            kind = Angel.SQUARE;
        } else {
            LyingSnow lies = patch(new Location(w, heart[0], s.y() - SnowPatch.THICK - 0.1, heart[1]).getBlock());
            if (lies != null) {
                kind = lies.words;
                lies.until = Math.max(lies.until, System.currentTimeMillis() + 60_000); // it won't melt under them
            }
        }
        DressService dress = plugin.wardrobe();
        Worn worn = dress == null ? new Worn(null, null, null, null, null, null) : dress.worn(p);
        if (plugin.emotes() != null) {
            plugin.emotes().end(p.getUniqueId()); // one thing at a time: two figures of somebody are one too many
        }
        Angel a = new Angel(0, w.getName(), s, p.getUniqueId(), worn.dressed(), System.currentTimeMillis(), 0, kind);
        Moment m = new Moment(p, a, worn, room(p, s));
        moments.put(p.getUniqueId(), m);
        m.audience();
        return null;
    }

    /** How high over this place the eyes can go: 1 the usual height, less under branches, 0 when they can't see it at all. */
    private static double room(Player p, Spot s) {
        Location own = p.getEyeLocation();
        if (blocked(own, new Vector(s.x(), s.y() + 0.5 * s.size(), s.z()), 0)) {
            return 0; // behind a wall
        }
        for (double high : new double[]{1, 0.8, 0.6}) {
            Eyes o = AngelClock.over(s, high);
            Vector there = new Vector(o.x(), o.y(), o.z());
            if (!blocked(own, there, 0.3) && !blocked(new Location(own.getWorld(), s.x(), s.y() + 0.4, s.z()), there, 0.3)) {
                return high;
            }
        }
        return 0;
    }

    /** Whether something solid (or water) is between the two, or up to {@code more} behind the second. */
    private static boolean blocked(Location from, Vector to, double more) {
        Vector way = to.clone().subtract(from.toVector());
        double far = way.length();
        if (far < 0.01) {
            return false;
        }
        RayTraceResult hit = from.getWorld().rayTraceBlocks(from, way, far + more, FluidCollisionMode.ALWAYS, true);
        return hit != null;
    }

    /** Somebody lies in the snow. */
    private final class Moment {
        final Player player;
        final World world;
        Angel angel;
        final AngelFigure figure;
        final Location stands;
        final Eyes own;
        final Eyes over;
        final Eyes last;
        double bow = 1;
        ItemDisplay eyes;
        boolean away;
        /** The snow under them was taken away: no angel stays. */
        boolean lost;
        /** Their own old angels under this one: out of sight, and gone once this one is kept. */
        final Set<Long> under = new HashSet<>();
        AngelPrint print;
        int stage;
        int t;
        /** Who sees the figure, and who was kept from seeing the player for it. */
        final Set<UUID> watch = new HashSet<>();
        final Set<UUID> kept = new HashSet<>();

        Moment(Player p, Angel a, Worn worn, double high) {
            player = p;
            world = p.getWorld();
            angel = a;
            stands = p.getLocation();
            Spot s = a.spot();
            Location e = p.getEyeLocation();
            own = new Eyes(e.getX(), e.getY(), e.getZ(), e.getYaw(), e.getPitch());
            over = AngelClock.over(s, high);
            last = AngelClock.look(e.getX(), e.getY(), e.getZ(), s.x(), s.y(), s.z());
            Location behind = new Location(world, e.getX(), e.getY(), e.getZ());
            Vector back = new Vector(-s.aheadX(), 0, -s.aheadZ()).multiply(AngelClock.BOW * Math.max(0.5, Math.min(2, s.size())));
            if (blocked(behind, behind.toVector().add(back), 0.3)) {
                bow = 0; // a wall behind them
            }
            DressService dress = plugin.wardrobe();
            figure = new AngelFigure(plugin, p, stands, s.size(), skin(p), worn,
                    draws -> dress == null ? Map.of() : dress.asSeen(p, draws), SnowAngels::mark);
            if (!Bedrock.is(p) && camera.works()) {
                Reach.none(p); // before their eyes go, and until they are back
                eyes = world.spawn(e, ItemDisplay.class, d -> {
                    mark(d);
                    d.setPersistent(false);
                    d.setVisibleByDefault(false);
                    d.setTeleportDuration(0);
                });
                p.showEntity(plugin, eyes);
            }
        }

        /** Whoever is near sees the figure, and not the player, who only stands there. */
        void audience() {
            for (Player o : world.getPlayers()) {
                if (o.equals(player) || watch.contains(o.getUniqueId())
                        || o.getLocation().distanceSquared(stands) > WATCH * WATCH || !o.canSee(player)) {
                    continue;
                }
                watch.add(o.getUniqueId());
                kept.add(o.getUniqueId());
                o.hidePlayer(plugin, player);
                figure.show(o, draws(o));
                if (print != null) {
                    print.show(o, draws(o));
                }
            }
        }

        private Location feet() {
            Spot s = angel.spot();
            double[] p = s.at(0, -AngelRules.HEELS);
            return new Location(world, p[0], s.y() + AngelPrint.OVER, p[1]);
        }

        /** On the way from where they stand (0) to where their feet lie (1). */
        private Location between(double k) {
            Location a = stands;
            Location b = feet();
            return new Location(world, a.getX() + (b.getX() - a.getX()) * k, a.getY() + (b.getY() - a.getY()) * k,
                    a.getZ() + (b.getZ() - a.getZ()) * k);
        }

        private Location heart() {
            Spot s = angel.spot();
            return new Location(world, s.x(), s.y() + 0.1, s.z());
        }

        /** @return whether it goes on */
        boolean tick() {
            t++;
            if (!player.isOnline() || player.isDead() || !player.getWorld().equals(world)
                    || player.getLocation().distanceSquared(stands) > 2) {
                return false;
            }
            if (t % 10 == 0) {
                if (monster(player)) {
                    return false;
                }
                audience();
            }
            if (away && camera.isAway(player.getUniqueId())) {
                Eyes e = AngelClock.eyes(t, own, last, over, angel.spot(), bow);
                if (e != null) {
                    eyes.setTeleportDuration(2);
                    eyes.teleport(new Location(world, e.x(), e.y(), e.z(), e.yaw(), e.pitch()));
                }
            }
            for (AngelClock.Do d : AngelClock.at(t)) {
                step(d);
            }
            return t < AngelClock.HOME;
        }

        private void step(AngelClock.Do what) {
            Spot s = angel.spot();
            float head = s.yaw();
            float up = head + 180; // the face looks back at where they stood, and so up when they lie
            double size = s.size();
            Location mid = heart();
            switch (what) {
                case EYES_AWAY -> {
                    if (eyes != null) {
                        away = camera.go(player.getUniqueId(), eyes);
                    }
                }
                case SEE -> {
                    if (!away) { // from their own eyes, then: at least they look at it
                        player.setRotation(last.yaw(), last.pitch());
                    }
                    if (!stout()) {
                        figure.show(player, draws(player));
                    }
                }
                case UNSEE -> {
                    if (away) {
                        figure.hide(player);
                    }
                }
                case TURN -> figure.move(between(0.22), up - 10, -4, head, 4);
                case LEAN -> {
                    figure.move(between(0.66), up, -40, head, 3);
                    figure.pose(0.9, 0.12, 6);
                }
                case DOWN -> {
                    figure.down(true);
                    figure.pose(0.9, 0.12, 3);
                    figure.move(between(1), up, -90, head, 3);
                    if (stout()) {
                        figure.show(player, draws(player));
                    }
                }
                case THUMP -> {
                    cover();
                    world.spawnParticle(Particle.SNOWFLAKE, mid.clone().add(0, 0.1, 0), 50, 0.5 * size, 0.05, 0.6 * size, 0.07);
                    world.playSound(mid, Sound.BLOCK_POWDER_SNOW_FALL, 1f, 0.8f);
                    stage = 1;
                    print = new AngelPrint(plugin, world, s, AngelArt.print(1, angel.dress()), SnowAngels::mark);
                    print.raise();
                    print.show(player, draws(player));
                    for (UUID id : watch) {
                        Player o = Bukkit.getPlayer(id);
                        if (o != null) {
                            print.show(o, draws(o));
                        }
                    }
                }
                case OUT, IN -> {
                    boolean out = what == AngelClock.Do.OUT;
                    figure.pose(out ? 2.05 : 0.42, out ? 0.5 : 0.08, AngelClock.SWEEP - 1);
                    world.playSound(mid, Sound.BLOCK_SNOW_STEP, 0.7f, out ? 1.1f : 0.9f);
                    for (int side = -1; side <= 1; side += 2) {
                        double[] p = s.at(side * 0.95, out ? 0.5 : -0.1);
                        world.spawnParticle(Particle.SNOWFLAKE, p[0], s.y() + 0.1, p[1], 9, 0.12 * size, 0.03, 0.2 * size, 0.035);
                    }
                }
                case GROW, WHOLE -> {
                    stage = what == AngelClock.Do.GROW ? 2 : 3;
                    print.model(AngelArt.print(stage, angel.dress()));
                }
                case SIT -> {
                    if (stout()) {
                        figure.hide(player);
                    }
                    figure.pose(0.6, 0.05, 5);
                    figure.move(between(0.8), up, -40, head, 4);
                }
                case STAND -> {
                    figure.down(false);
                    figure.pose(0.1, 0.02, 5);
                    figure.move(between(0.2), up, 0, head, 4);
                }
                case LOOK -> figure.move(stands, head - 1, 0, head, 4);
                case HOME -> {
                    // the end does it all
                }
            }
        }

        /**
         * Whether they are shown the stand-in: that is a body, and their client would push them out of it. So they see it only
         * while it lies there, never close to where they stand.
         */
        private boolean stout() {
            return !(figure.own() && draws(player));
        }

        /** Their own angels that this one lies on are out of sight now, under them. */
        private void cover() {
            for (Angel a : AngelRules.making(angels, angel, Integer.MAX_VALUE, Integer.MAX_VALUE)) {
                under.add(a.id());
                AngelPrint p = up.remove(a.id());
                if (p != null) {
                    p.remove();
                }
            }
        }

        void end(boolean whole) {
            if (whole && player.isOnline()) {
                player.setRotation(last.yaw(), last.pitch()); // they look at it
            }
            camera.home(player.getUniqueId());
            if (!away && eyes != null) {
                eyes.remove();
            }
            for (UUID id : kept) {
                Player o = Bukkit.getPlayer(id);
                if (o != null && player.isOnline()) {
                    o.showPlayer(plugin, player);
                }
            }
            figure.remove();
            if (print != null) {
                print.remove();
            }
            if (stage >= 2 && !lost && (!angel.onPatch() || patches.stream().anyMatch(s -> s.words.equals(angel.snow())))) {
                keep(angel);
                if (whole) {
                    Location mid = heart();
                    // white glitter over the blue (an end rod's turns brown on white snow, and looks like crumbs)
                    world.spawnParticle(Particle.FIREWORK, mid.add(0, 0.15, 0), 12, 0.4 * angel.spot().size(), 0.05,
                            0.4 * angel.spot().size(), 0.01);
                    world.playSound(mid, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, 1.5f);
                }
            } else if (!under.isEmpty()) { // no new one: the old one is still there
                under.clear();
                List.copyOf(angels).forEach(SnowAngels.this::look);
                hearts(false);
            }
        }
    }

    /** {@code p} gets up now (a game begins), if they lie. */
    public void up(Player p) {
        if (lies(p)) {
            end(p.getUniqueId());
        }
    }

    /** It is over for them, whatever happened: they see through their own eyes, everybody sees them, and nothing is left. */
    private void end(UUID who) {
        end(who, false);
    }

    private void end(UUID who, boolean whole) {
        Moment m = moments.remove(who);
        if (m != null) {
            try {
                m.end(whole);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Snow angels: getting up went wrong", e);
            }
        }
        camera.home(who); // whatever went wrong above
        Player p = Bukkit.getPlayer(who);
        if (p != null) {
            if (m != null) { // a finger that is still on the button doesn't lie down again
                taps(p).other(System.currentTimeMillis() + UP_AGAIN_MS);
            }
            Reach.own(p); // after the word home: the client has its own eyes again when it hears of it
        }
    }

    private void tick() {
        for (Moment m : moments.isEmpty() ? List.<Moment>of() : List.copyOf(moments.values())) {
            boolean on = false;
            boolean whole = false;
            try {
                on = m.tick();
                whole = !on && m.t >= AngelClock.HOME;
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Snow angels: lying in the snow went wrong", e);
            }
            if (!on) {
                end(m.player.getUniqueId(), whole);
            }
        }
    }

    private void cameras() {
        if (!camera.idle()) {
            for (UUID late : camera.tick()) {
                plugin.getLogger().warning("Snow angels: somebody was away from their eyes too long and was brought back");
                end(late);
            }
        }
    }

    // ---- what ends it, and what waits for its end ----------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSneak(PlayerToggleSneakEvent e) {
        if (e.isSneaking()) {
            end(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p) {
            end(p.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        end(e.getEntity().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        end(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        end(e.getPlayer().getUniqueId());
        forget(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMode(PlayerGameModeChangeEvent e) {
        end(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent e) {
        end(e.getEntity().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWindow(InventoryOpenEvent e) {
        end(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        end(id);
        camera.left(id);
        taps.remove(id);
        built.remove(id);
        forget(id);
        moments.values().forEach(m -> m.watch.remove(id));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        if (settings.enabled()) {
            skin(e.getPlayer()); // asked for now, so that it is there when they lie down
        }
    }

    private void forget(UUID id) {
        up.values().forEach(p -> p.forget(id));
        hearts.values().forEach(p -> p.forget(id));
    }

    private void still(Player p, Cancellable e) {
        if (lies(p)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEntityEvent e) {
        still(e.getPlayer(), e);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUseAt(PlayerInteractAtEntityEvent e) {
        still(e.getPlayer(), e);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onHit(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p) {
            still(p, e);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDig(BlockDamageEvent e) {
        still(e.getPlayer(), e);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDug(BlockBreakEvent e) {
        still(e.getPlayer(), e);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(PlayerDropItemEvent e) {
        still(e.getPlayer(), e);
    }

    /** The hand they began with stays: another thing in it could be used. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onWheel(PlayerItemHeldEvent e) {
        still(e.getPlayer(), e);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        still(e.getPlayer(), e);
    }

    // ---- the angels ----------------------------------------------------------------------------------------------------------

    /** A new angel stays: the ones it takes the place of go, and if a friend's lies beside it, there is a heart. */
    private void keep(Angel made) {
        for (Angel old : AngelRules.making(angels, made, settings.perPlayer(), settings.perChunk())) {
            gone(old);
        }
        Angel a = made;
        try {
            a = dao.add(made);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Snow angels: one couldn't be written down; it stays until a restart", e);
        }
        if (a.id() == 0) {
            a = made.withId(-System.nanoTime()); // a number of its own, for as long as the server is up
        }
        angels.add(a);
        for (LyingSnow s : patches) {
            if (s.words.equals(a.snow())) {
                s.until = a.made() + SnowPatch.WITH_ANGEL_MS;
            }
        }
        look(a);
        hearts(true);
    }

    /** An angel is no more, and nobody notices. */
    private void take(Angel a) {
        if (!angels.remove(a)) {
            return;
        }
        AngelPrint p = up.remove(a.id());
        if (p != null) {
            p.remove();
        }
        try {
            dao.delete(a.id());
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Snow angels: one couldn't be taken out of the database", e);
        }
        if (a.onPatch() && angels.stream().noneMatch(o -> a.snow().equals(o.snow()))) {
            for (LyingSnow s : patches) { // the wand's snow it lay in melts as if it had never been there
                if (s.words.equals(a.snow())) {
                    s.until = Math.min(s.until, System.currentTimeMillis() + SnowPatch.MELTS_MS);
                }
            }
        }
    }

    /** An angel is no more: a little snow blows where it was. */
    private void gone(Angel a) {
        AngelPrint p = up.get(a.id());
        World w = Bukkit.getWorld(a.world());
        if (p != null && p.up() && w != null) {
            Spot s = a.spot();
            w.spawnParticle(Particle.SNOWFLAKE, s.x(), s.y() + 0.15, s.z(), 24, 0.5 * s.size(), 0.05, 0.5 * s.size(), 0.02);
        }
        take(a);
    }

    /** Every two seconds: whatever is near somebody is up, and whatever lost its snow goes. */
    private void lookAfter() {
        long now = System.currentTimeMillis();
        if (!settings.enabled()) {
            return;
        }
        for (Iterator<LyingSnow> it = patches.iterator(); it.hasNext(); ) {
            LyingSnow s = it.next();
            boolean here = Bukkit.getWorld(s.world.getUID()) != null;
            if (!here || now > s.until || !s.check()) {
                it.remove();
                melt(s, here);
            } else if (watched(s.middle())) {
                s.raise(false);
            }
        }
        for (Angel a : List.copyOf(angels)) {
            try {
                look(a);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Snow angels: one couldn't be looked after", e);
            }
        }
        hearts(false);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!lies(p)) {
                Reach.own(p); // whatever went wrong, nobody's hand stays short
            }
        }
        built.values().removeIf(t -> now - t > AngelRules.BUILDING_MS);
    }

    private void melt(LyingSnow s, boolean here) {
        if (!here || s.cells().isEmpty()) {
            s.remove();
            return;
        }
        s.grow(false, 30);
        Bukkit.getScheduler().runTaskLater(plugin, s::remove, 32);
    }

    private static boolean watched(Location at) {
        for (Player p : at.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(at) < SEEN * SEEN) {
                return at.getChunk().isEntitiesLoaded();
            }
        }
        return false;
    }

    private void look(Angel a) {
        if (AngelRules.over(a, System.currentTimeMillis(), settings.days())
                || a.onPatch() && System.currentTimeMillis() - a.made() > SnowPatch.WITH_ANGEL_MS) {
            gone(a);
            return;
        }
        for (Moment m : moments.values()) {
            if (m.under.contains(a.id())) {
                return; // somebody lies on it
            }
        }
        World w = Bukkit.getWorld(a.world());
        AngelPrint print = up.get(a.id());
        Spot s = a.spot();
        if (w == null || !w.isChunkLoaded(a.chunkX(), a.chunkZ())) {
            if (print != null) {
                up.remove(a.id()).remove();
            }
            return;
        }
        Location mid = new Location(w, s.x(), s.y(), s.z());
        if (!whole(w, s) || !watched(mid)) {
            return; // nobody near, or a part of its ground isn't there
        }
        SnowballFight f = a.onSquare() ? SnowballFight.running(plugin.games()) : null;
        if (a.onSquare() && (f == null || f.arena() == null)) { // the square isn't drawn: it waits for it
            if (print != null) {
                up.remove(a.id()).remove();
            }
            return;
        }
        if (a.onPatch() && patches.stream().noneMatch(p -> p.words.equals(a.snow()))) { // after a restart
            LyingSnow patch = new LyingSnow(w, null, a.snow(), a.made() + SnowPatch.WITH_ANGEL_MS, SnowAngels::mark);
            patch.check();
            patches.add(patch);
            patch.raise(false);
        }
        if (AngelRules.gone(s, new SnowGround(w, s.y(), patches, f))) {
            gone(a);
            return;
        }
        Angel now = snowsOn(a, w, mid);
        String model = AngelRules.faint(now) ? AngelArt.faint(a.dress()) : AngelArt.print(AngelArt.STAGES, a.dress());
        if (print == null) {
            print = new AngelPrint(plugin, w, s, model, SnowAngels::mark);
            up.put(a.id(), print);
        }
        if (!print.up()) {
            print.raise();
        }
        print.model(model);
        show(print, w, mid);
    }

    private void show(AngelPrint print, World w, Location mid) {
        for (Player p : w.getPlayers()) {
            if (p.getLocation().distanceSquared(mid) < SEEN * SEEN) {
                print.show(p, draws(p));
            }
        }
    }

    /** Whether every chunk an angel lies in is there. */
    private static boolean whole(World w, Spot s) {
        double r = 1.2 * s.size();
        for (int x = (int) Math.floor(s.x() - r) >> 4; x <= (int) Math.floor(s.x() + r) >> 4; x++) {
            for (int z = (int) Math.floor(s.z() - r) >> 4; z <= (int) Math.floor(s.z() + r) >> 4; z++) {
                if (!w.isChunkLoaded(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Two more seconds of falling snow, if it snows on it. */
    private Angel snowsOn(Angel a, World w, Location mid) {
        if (a.onSquare() || !w.hasStorm()) {
            return a;
        }
        Block b = mid.clone().add(0, 1, 0).getBlock();
        if (b.getLightFromSky() < 15 || b.getTemperature() >= 0.15) {
            return a;
        }
        Angel now = a.snowed(a.snowed() + LOOK_TICKS / 20);
        angels.set(angels.indexOf(a), now);
        if (now.snowed() / 60 != a.snowed() / 60) {
            try {
                dao.snowed(now.id(), now.snowed());
            } catch (SQLException e) {
                plugin.getLogger().log(Level.FINE, "Snow angels: the falling snow couldn't be written down", e);
            }
        }
        return now;
    }

    /** The hearts between the angels that are up. {@code made}: one was just made, so a new heart is something to see. */
    private void hearts(boolean made) {
        List<Angel> here = new ArrayList<>();
        for (Angel a : angels) {
            AngelPrint p = up.get(a.id());
            if (p != null && p.up()) {
                here.add(a);
            }
        }
        Set<String> now = new HashSet<>();
        for (int i = 0; i < here.size(); i++) {
            for (int j = i + 1; j < here.size(); j++) {
                Spot s = AngelRules.heart(here.get(i), here.get(j));
                World w = s == null ? null : Bukkit.getWorld(here.get(i).world());
                if (w == null) {
                    continue;
                }
                String key = here.get(i).id() + "+" + here.get(j).id();
                now.add(key);
                AngelPrint h = hearts.get(key);
                Location at = new Location(w, s.x(), s.y(), s.z());
                if (h == null || !h.up()) {
                    if (h != null) {
                        h.remove();
                    }
                    h = new AngelPrint(plugin, w, s, AngelArt.HEART, SnowAngels::mark);
                    hearts.put(key, h);
                    h.raise();
                    if (made) {
                        love(at);
                    }
                }
                show(h, w, at);
            }
        }
        hearts.entrySet().removeIf(e -> {
            if (!now.contains(e.getKey())) {
                e.getValue().remove();
                return true;
            }
            return false;
        });
    }

    /** A new heart between two friends. */
    private void love(Location at) {
        World w = at.getWorld();
        w.spawnParticle(Particle.HEART, at.clone().add(0, 0.45, 0), 4, 0.45, 0.2, 0.45, 0);
        w.spawnParticle(Particle.FIREWORK, at.clone().add(0, 0.2, 0), 10, 0.25, 0.1, 0.25, 0.02);
        float[] notes = {1f, 1.26f, 1.5f, 2f};
        for (int i = 0; i < notes.length; i++) {
            float note = notes[i];
            Bukkit.getScheduler().runTaskLater(plugin, () -> w.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, note), 4L + i * 3L);
        }
    }

    // ---- the wand's snow -------------------------------------------------------------------------------------------------------

    /**
     * The wand's Snow has fallen here: a little of it stays on the ground for a while. Where there is snow already, under a roof,
     * on water or on a field, none does.
     *
     * @param over the middle of the flurry
     */
    public void snowFell(Player p, Location over) {
        World w = over.getWorld();
        if (!settings.enabled() || !settings.wandSnow() || !on(p)) {
            return;
        }
        int near = Integer.MIN_VALUE;
        for (int y = over.getBlockY(); y >= over.getBlockY() - 10; y--) {
            if (!w.getBlockAt(over.getBlockX(), y, over.getBlockZ()).isPassable()) {
                near = y;
                break;
            }
        }
        if (near == Integer.MIN_VALUE) {
            return;
        }
        int ground = near;
        long until = System.currentTimeMillis() + SnowPatch.MELTS_MS;
        for (LyingSnow s : patches) { // more of it on what lies there still
            if (s.world.equals(w) && s.middle().distance(over) < 5.5 && s.middle().toVector().setY(0)
                    .distance(over.toVector().setY(0)) < SnowPatch.REACH) {
                s.until = Math.max(s.until, until);
                return;
            }
        }
        List<SnowPatch.Cell> cells = new ArrayList<>(SnowPatch.lay(over.getBlockX(), over.getBlockZ(),
                (x, z) -> SnowGround.floor(w, x, z, ground)));
        cells.removeIf(c -> patches.stream().anyMatch(s -> s.world.equals(w) && s.lies(c.x(), c.y(), c.z())));
        if (cells.size() < SnowPatch.FEWEST) {
            return;
        }
        // everybody has one; one with an angel in it isn't theirs to lose
        for (LyingSnow s : List.copyOf(patches)) {
            if (p.getUniqueId().equals(s.by) && angels.stream().noneMatch(a -> s.words.equals(a.snow()))
                    && moments.values().stream().noneMatch(m -> s.words.equals(m.angel.snow()))) {
                patches.remove(s);
                melt(s, true);
            }
        }
        if (patches.size() >= MOST_PATCHES) {
            return;
        }
        LyingSnow s = new LyingSnow(w, p.getUniqueId(), SnowPatch.write(cells), until, SnowAngels::mark);
        patches.add(s);
        s.raise(true);
        Bukkit.getScheduler().runTaskLater(plugin, () -> s.grow(true, 30), 2);
    }

    /** Bubbles of the wand on its own snow: it melts, where no angel lies in it and {@code p} could build. @return whether it does */
    public boolean rinsed(Player p, Block ground) {
        LyingSnow s = patch(ground);
        if (s != null && angels.stream().noneMatch(a -> s.words.equals(a.snow()))
                && moments.values().stream().noneMatch(m -> s.words.equals(m.angel.snow()))
                && (!plugin.config().respectTownPerms() || plugin.protection().canBuild(p, ground.getLocation()))) {
            patches.remove(s);
            s.puff();
            melt(s, true);
            return true;
        }
        return false;
    }

    // ---- for the grown-ups -------------------------------------------------------------------------------------------------------

    /** Take away every angel (and the wand's snow) this near to a place. @return how many angels */
    public int clear(Location at, double near) {
        int n = 0;
        for (Angel a : List.copyOf(angels)) {
            if (a.world().equals(at.getWorld().getName())
                    && Math.hypot(a.spot().x() - at.getX(), a.spot().z() - at.getZ()) <= near) {
                gone(a);
                n++;
            }
        }
        for (LyingSnow s : List.copyOf(patches)) {
            if (s.world.equals(at.getWorld()) && s.middle().distance(at) <= near + SnowPatch.REACH) {
                endIn(s);
                patches.remove(s);
                melt(s, true);
            }
        }
        hearts(false);
        return n;
    }

    public List<String> statusLines() {
        return List.of("&bSnow angels: " + (settings.enabled() ? "&aon" : "&coff") + "&7, " + angels.size() + " in the snow, "
                        + up.size() + " near somebody, " + hearts.size() + " heart(s), " + patches.size()
                        + " patch(es) of the wand's snow",
                "&7Lying down now: " + moments.size() + "; seeing oneself from above: "
                        + (camera.works() ? "works" : "&cnot on this server"));
    }
}
