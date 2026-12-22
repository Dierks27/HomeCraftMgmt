package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.unicorn.UnicornRules.Call;
import com.dierks.homecraft.unicorn.UnicornRules.Follow;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.Whereabouts;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The unicorn: a white horse with a rainbow mane, golden hooves and a horn, to call and ride.
 *
 * <p><b>What it is.</b> A vanilla horse (white, no markings), tamed, saddled and owned by its rider, wearing the coat
 * ({@link UnicornItems#coat}: horse armour of no value whose equipment asset paints the mane, tail and hooves), with a
 * horn: an item display that rides on it and turns as its head is seen to ({@link HornTurn}). It is tagged
 * with its owner, never saved, can't be hurt, leashed, bred, fed, pushed through a portal or into a boat, tramples
 * nothing and drops nothing; its inventory opens (so the E key shows your own things while you ride) but nothing in it
 * moves. Only its owner rides it.
 *
 * <p><b>One each.</b> {@link UnicornRules.Book} holds who has which out. A call ({@link #call}) makes one appear beside
 * you, brings yours to your side, or (when yours is far off or in another world) sends it away and makes it appear
 * again. It is sent away when you log off, change world, die, go into a game, or leave it far behind
 * ({@link UnicornRules#sentAway}), and anything tagged as a unicorn that the book doesn't know (after a crash, in a
 * chunk that loads) is removed when seen.
 *
 * <p><b>Riding</b> is gentle ({@code unicorn.speed}, {@code unicorn.jump}). Nothing hurts the unicorn. Its rider falls
 * as a rider on any horse does (unhurt up to six blocks, hurt beyond), so it is no free way down a cliff in survival;
 * {@code unicorn.soft_landing: true} spares the rider every fall instead ({@link UnicornRules#fall}).
 * Sparkles follow it when it moves, and little flowers bloom behind it for a moment: block displays, never blocks.
 * With nobody on it, it walks after its owner. Main thread only.
 */
public final class UnicornService implements Listener {

    /** The permission to call and ride a unicorn (everyone has it; the unicorn itself must be theirs). */
    public static final String USE = "hcm.unicorn.use";
    /** Clicks of the horn nearer together than this are one call (ticks). */
    static final int CALL_GAP_TICKS = 8;
    /** A flower stays this long (ticks), and at most this many stand behind one unicorn. */
    static final int FLOWER_TICKS = 50;
    static final int MAX_FLOWERS = 14;
    static final float HORN_SIZE = 0.55f;
    static final float HORN_TILT = (float) Math.toRadians(30);
    static final Material[] FLOWERS = {Material.POPPY, Material.DANDELION, Material.AZURE_BLUET, Material.CORNFLOWER,
            Material.PINK_TULIP, Material.OXEYE_DAISY, Material.ALLIUM};
    static final int[] SPARKLE = {0xFF8FC8, 0xC08BFF, 0x7CC4F2, 0x8EE0A0, 0xFFE25A};

    /** One of a unicorn's horns: drawn by the pack or an end rod, and turned for its rider's eyes or everybody else's. */
    private static final class Horn {
        final UUID id;
        final boolean pack;
        final boolean riders;
        /** How far the head it stands on is bowed (degrees). */
        float bow;

        Horn(UUID id, boolean pack, boolean riders) {
            this.id = id;
            this.pack = pack;
            this.riders = riders;
        }
    }

    /** One unicorn that is out. */
    private static final class Out {
        final UUID owner;
        final UUID horse;
        /** Its horns: one is seen by each player ({@link #showHorn}). */
        final List<Horn> horns = new ArrayList<>(4);
        final HornTurn turn = new HornTurn();
        /** Who rides it, as the horns were last shown. */
        UUID rider;
        Location last;
        int sinceFlower;
        final List<UUID> flowers = new ArrayList<>();
        final Map<UUID, Integer> flowerAge = new HashMap<>();

        Out(UUID owner, UUID horse) {
            this.owner = owner;
            this.horse = horse;
        }
    }

    private final HomeCraftManagement plugin;
    private final DressService wardrobe;
    private final UnicornRules.Book book = new UnicornRules.Book();
    private final Map<UUID, Out> out = new HashMap<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private UnicornSettings settings = UnicornSettings.OFF;
    private int ticks;
    /** The tick of each player's last call by a click. */
    private final Map<UUID, Integer> lastCall = new HashMap<>();

    public UnicornService(HomeCraftManagement plugin, DressService wardrobe) {
        this.plugin = plugin;
        this.wardrobe = wardrobe;
    }

    // ---- life ----------------------------------------------------------------------------------------------------

    public void start() {
        readSettings();
        int n = sweep();
        if (n > 0) {
            plugin.getLogger().info("Unicorn: removed " + n + " leftover unicorn part(s).");
        }
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L));
    }

    /**
     * {@code /hcm reload}: the settings read again, and every unicorn that is out made to match them: its pace and its
     * landing, and its horn taken off and put on again, so {@code unicorn.horn}, {@code horn_forward} and
     * {@code horn_up} show at once (they are there to be nudged until the horn sits right).
     */
    public void reload() {
        readSettings();
        for (Out o : new ArrayList<>(out.values())) {
            AbstractHorse h = horse(o);
            if (h != null) {
                try {
                    tune(h);
                    horns(o, h);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Unicorn: a unicorn couldn't take the new settings; it is"
                            + " sent away", e);
                    forget(o);
                }
            }
        }
    }

    /** The horn of {@code o} as the settings have it now: any that rides is removed, and (with the horn on) made again. */
    private void horns(Out o, AbstractHorse h) {
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part != null) {
                h.removePassenger(part);
                part.remove();
            }
        }
        o.horns.clear();
        if (settings.horn()) {
            for (boolean riders : new boolean[]{false, true}) {
                o.horns.add(new Horn(hornOn(h, true), true, riders));
                o.horns.add(new Horn(hornOn(h, false), false, riders));
            }
            showHorn(o);
        }
    }

    private void readSettings() {
        settings = UnicornSettings.parse(plugin.getConfig(), s -> plugin.getLogger().warning("Unicorn: " + s));
    }

    /** On disable: every unicorn goes, while the worlds are still up. */
    public void stop() {
        for (BukkitTask t : tasks) {
            t.cancel();
        }
        tasks.clear();
        dismissAll("the server is stopping");
        sweep();
    }

    public UnicornSettings settings() {
        return settings;
    }

    /** How many unicorns are out. */
    public int count() {
        return out.size();
    }

    // ---- where -----------------------------------------------------------------------------------------------------

    private boolean worldAllowed(World w) {
        return settings.worlds().isEmpty() ? plugin.sandbox().allowed(w)
                : settings.worlds().contains(w.getName().toLowerCase(Locale.ROOT));
    }

    /** Whether the unicorns are on for {@code p}: the switch, and their own permission ({@link #USE}). */
    public boolean on(Player p) {
        return settings.enabled() && p.hasPermission(USE);
    }

    /**
     * Why {@code p} can't call a unicorn here (or get on theirs), or null. Every way to call asks here: the horn, the
     * command, the Wardrobe's tile. Without {@link #USE} the unicorns are off for that player.
     */
    public String refusal(Player p) {
        boolean inSession;
        boolean home;
        boolean gamesWorld;
        try {
            inSession = Whereabouts.inGameSession(plugin, p);
            home = Whereabouts.homeFromGames(plugin, p);
            gamesWorld = Whereabouts.gamesWorld(plugin, p.getWorld());
        } catch (RuntimeException e) {
            return "Not right now.";
        }
        return UnicornRules.refusal(on(p), wardrobe.ownsUnicorn(p.getUniqueId()), p.isDead(),
                p.getGameMode() == GameMode.SPECTATOR, inSession, home, gamesWorld, worldAllowed(p.getWorld()));
    }

    // ---- a call ----------------------------------------------------------------------------------------------------

    /**
     * {@code p} calls their unicorn: it appears beside them, comes to their side, or is sent away and appears again.
     *
     * @return null when it answered, else why not (already said to the player when {@code tell})
     */
    public String call(Player p, boolean tell) {
        String no = refusal(p);
        if (no == null && p.isInsideVehicle() && !UnicornItems.isUnicorn(p.getVehicle())) {
            no = "Get down first, then call.";
        }
        if (no != null) {
            if (tell) {
                p.sendMessage(Text.of("&d" + no));
                p.playSound(p.getLocation(), Sound.ENTITY_HORSE_BREATHE, 0.6f, 1.2f);
            }
            return no;
        }
        giveHorn(p); // a horn that was lost (or put away in her ender chest) is hers again when she calls another way
        Out o = out.get(p.getUniqueId());
        AbstractHorse h = o == null ? null : horse(o);
        if (o != null && h == null) {
            forget(o);
            o = null;
        }
        boolean sameWorld = h != null && h.getWorld().equals(p.getWorld());
        double distance = sameWorld ? h.getLocation().distance(p.getLocation()) : Double.MAX_VALUE;
        boolean riding = h != null && h.equals(p.getVehicle());
        Call what = UnicornRules.call(h != null, riding, sameWorld, distance, settings.comeDistance());
        switch (what) {
            case RIDING -> {
                return null;
            }
            case GREET -> {
                greet(p, h);
                return null;
            }
            case COME -> {
                Location beside = beside(p);
                if (beside == null) {
                    greet(p, h);
                    return null;
                }
                h.getPathfinder().stopPathfinding();
                h.teleport(beside);
                h.setBodyYaw(beside.getYaw()); // the whole of it faces the way it was put, not its head alone
                greet(p, h);
                return null;
            }
            case AGAIN -> dismiss(p.getUniqueId());
            default -> {
            }
        }
        Location beside = beside(p);
        if (beside == null) {
            if (tell) {
                p.sendMessage(Text.of("&dThere's no room for your unicorn here. Try outside."));
            }
            return "no room";
        }
        appear(p, beside);
        return null;
    }

    private void greet(Player p, AbstractHorse h) {
        Location at = h.getLocation();
        p.playSound(at, Sound.ENTITY_HORSE_AMBIENT, 0.7f, 1.5f);
        p.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
        puff(at.clone().add(0, 1.2, 0), 10);
    }

    /** A place beside {@code p} with room for a horse (a floor, two blocks of air, 1.4 wide), or null. */
    private Location beside(Player p) {
        Location at = p.getLocation();
        Vector look = at.getDirection().setY(0);
        if (look.lengthSquared() < 1.0e-4) {
            look = new Vector(0, 0, 1);
        }
        look.normalize();
        Vector right = new Vector(-look.getZ(), 0, look.getX());
        Vector[] tries = {right.clone().multiply(1.8), right.clone().multiply(-1.8), look.clone().multiply(2.2),
                look.clone().multiply(-2.2), right.clone().multiply(1.8).add(look.clone().multiply(1.6)),
                right.clone().multiply(-1.8).add(look.clone().multiply(1.6))};
        for (Vector v : tries) {
            for (int dy = 1; dy >= -2; dy--) {
                Location c = at.clone().add(v).add(0, dy, 0);
                c.setY(Math.floor(c.getY()));
                if (roomAt(c)) {
                    c.setYaw(at.getYaw());
                    c.setPitch(0);
                    return c;
                }
            }
        }
        return null;
    }

    /** Whether a horse can stand with its feet at {@code c}: something to stand on, and air round it two blocks up. */
    private static boolean roomAt(Location c) {
        World w = c.getWorld();
        if (w == null || !w.isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) {
            return false;
        }
        int y = c.getBlockY();
        if (y <= w.getMinHeight() || y + 2 >= w.getMaxHeight()) {
            return false;
        }
        double half = 0.7;
        for (double dx = -half; dx <= half; dx += half) {
            for (double dz = -half; dz <= half; dz += half) {
                Block feet = w.getBlockAt((int) Math.floor(c.getX() + dx), y, (int) Math.floor(c.getZ() + dz));
                if (!feet.isPassable() || feet.isLiquid() || !feet.getRelative(0, 1, 0).isPassable()
                        || feet.getRelative(0, 1, 0).isLiquid()) {
                    return false;
                }
            }
        }
        Block under = w.getBlockAt(c.getBlockX(), y - 1, c.getBlockZ());
        return under.getType().isSolid();
    }

    // ---- appearing and going -----------------------------------------------------------------------------------------

    private void appear(Player p, Location at) {
        UUID owner = p.getUniqueId();
        Horse h = at.getWorld().spawn(at, Horse.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.UNICORN, PersistentDataType.STRING, owner.toString());
            made.setColor(Horse.Color.WHITE);
            made.setStyle(Horse.Style.NONE);
            made.setAdult();
            made.setAgeLock(true);
            made.setBreed(false);
            made.setTamed(true);
            made.setOwner(p);
            made.setInvulnerable(true);
            made.setRemoveWhenFarAway(false);
            made.setCanPickupItems(false);
            made.customName(Text.of("&d" + p.getName() + "'s Unicorn"));
            made.setCustomNameVisible(false);
            made.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            made.getInventory().setArmor(UnicornItems.coat());
            tune(made);
            var health = made.getAttribute(Attribute.MAX_HEALTH);
            if (health != null) {
                made.setHealth(health.getValue());
            }
        });
        try {
            Bukkit.getMobGoals().removeAllGoals(h); // it stands where it is left, and follows only its owner
        } catch (RuntimeException e) {
            // it keeps a horse's own habits
        }
        UUID before = book.put(owner, h.getUniqueId());
        if (before != null) {
            Entity old = Bukkit.getEntity(before);
            if (old != null) {
                old.remove();
            }
        }
        Out o = new Out(owner, h.getUniqueId());
        o.last = at.clone();
        out.put(owner, o);
        horns(o, h);
        World w = at.getWorld();
        w.playSound(at, Sound.ENTITY_HORSE_AMBIENT, 0.8f, 1.5f);
        w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.1f);
        w.playSound(at, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 0.5f, 1.6f);
        puff(at.clone().add(0, 1.0, 0), 30);
    }

    /**
     * Its gentle legs: the speed and the hop from the config, and how it lands ({@link UnicornRules#fall}): as a
     * vanilla horse, which passes a long fall on to its rider, or with {@code unicorn.soft_landing} never at all.
     */
    private void tune(AbstractHorse h) {
        set(h, Attribute.MOVEMENT_SPEED, settings.speed());
        set(h, Attribute.JUMP_STRENGTH, settings.jump());
        double[] fall = UnicornRules.fall(settings.softLanding());
        set(h, Attribute.SAFE_FALL_DISTANCE, fall[0]);
        set(h, Attribute.FALL_DAMAGE_MULTIPLIER, fall[1]);
    }

    private static void set(AbstractHorse h, Attribute a, double v) {
        AttributeInstance i = h.getAttribute(a);
        if (i != null) {
            i.setBaseValue(v);
        }
    }

    /** The horn: an item display that rides the horse, in front of and over the saddle, tilted forward. */
    private UUID hornOn(AbstractHorse h, boolean pack) {
        ItemDisplay d = h.getWorld().spawn(h.getLocation(), ItemDisplay.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "horn");
            made.setItemStack(UnicornItems.horn(pack));
            made.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            made.setVisibleByDefault(false);
            made.setTeleportDuration(HornTurn.HORSE_SENDS_EVERY);
            made.setTransformation(hornAt(pack, 0f));
            made.setRotation(h.getBodyYaw(), 0f);
        });
        h.addPassenger(d);
        return d.getUniqueId();
    }

    /** Where a horn stands on a head bowed by {@code bow} degrees. */
    private Transformation hornAt(boolean pack, float bow) {
        // an end rod's own middle is half way up it: lifted so that it too stands on the forehead
        HornTurn.Pose at = HornTurn.pose((float) settings.hornForward(), (float) settings.hornUp(), HORN_TILT,
                pack ? 0f : 0.5f * HORN_SIZE, bow);
        return new Transformation(at.place(), at.turn(), new Vector3f(HORN_SIZE, HORN_SIZE, HORN_SIZE),
                new Quaternionf());
    }

    /**
     * Each player near is shown one horn: the one they can draw (the pack's model, or the end rod), turned for the
     * rider's eyes when they ride it and for everybody else's otherwise ({@link HornTurn}).
     */
    private void showHorn(Out o) {
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part == null) {
                continue;
            }
            for (Player viewer : part.getWorld().getPlayers()) {
                if (horn.pack == wardrobe.draws(viewer) && horn.riders == viewer.getUniqueId().equals(o.rider)) {
                    viewer.showEntity(plugin, part);
                } else {
                    viewer.hideEntity(plugin, part);
                }
            }
        }
    }

    /**
     * One horn turned. On foot it takes as many steps as the horse does; under a rider one, and it bows with the head.
     */
    private void turn(AbstractHorse h, Horn horn, float yaw, float bow, int steps) {
        if (!(Bukkit.getEntity(horn.id) instanceof ItemDisplay part)) {
            return;
        }
        if (part.getTeleportDuration() != steps) {
            part.setTeleportDuration(steps);
        }
        part.setRotation(yaw, 0f);
        if (Math.abs(bow - horn.bow) >= 0.5f || bow == 0f && horn.bow != 0f) {
            horn.bow = bow;
            part.setInterpolationDelay(0);
            part.setInterpolationDuration(steps);
            part.setTransformation(hornAt(horn.pack, bow));
        }
        if (!h.getPassengers().contains(part)) {
            h.addPassenger(part);
        }
    }

    /** The horns turned with the head, as each player sees it ({@link HornTurn}). */
    private void turnHorns(Out o, AbstractHorse h) {
        Player rider = null;
        for (Entity e : h.getPassengers()) {
            if (e instanceof Player p) {
                rider = p;
                break;
            }
        }
        UUID now = rider == null ? null : rider.getUniqueId();
        if (!Objects.equals(now, o.rider)) {
            o.rider = now;
            o.turn.forgetLook();
            showHorn(o);
        }
        if (rider != null) {
            Location look = rider.getLocation();
            o.turn.look(look.getYaw(), look.getPitch());
            for (Horn horn : o.horns) {
                turn(h, horn, o.turn.yaw(horn.riders), o.turn.bow(horn.riders), 1);
            }
            return;
        }
        // It looks where it goes: a client draws the neck bent (away from under the horn) while the head is behind.
        // (A mob's getYaw() is its head's; its body's is the way it walks.)
        float yaw = h.getBodyYaw();
        if (h.getYaw() != yaw) {
            h.setRotation(yaw, 0f);
        }
        if (HornTurn.toldNow(h.getTicksLived())) {
            for (Horn horn : o.horns) {
                turn(h, horn, yaw, 0f, HornTurn.HORSE_SENDS_EVERY);
            }
        }
    }

    private AbstractHorse horse(Out o) {
        Entity e = Bukkit.getEntity(o.horse);
        return e instanceof AbstractHorse h && h.isValid() && !h.isDead() ? h : null;
    }

    /** Send {@code owner}'s unicorn away. @return whether one was out */
    public boolean dismiss(UUID owner) {
        Out o = out.get(owner);
        if (o == null) {
            return false;
        }
        Entity e = Bukkit.getEntity(o.horse);
        if (e != null) {
            puff(e.getLocation().add(0, 1.0, 0), 16);
            e.getWorld().playSound(e.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 0.9f);
        }
        forget(o);
        return true;
    }

    /** Every unicorn goes, and anything tagged as one that the book doesn't know with them. @return how many were out */
    public int dismissAll(String why) {
        int n = 0;
        for (UUID owner : new ArrayList<>(out.keySet())) {
            n += dismiss(owner) ? 1 : 0;
        }
        sweep();
        return n;
    }

    /** The unicorn and all its parts are removed, and the book forgets it. */
    private void forget(Out o) {
        Entity e = Bukkit.getEntity(o.horse);
        if (e != null) {
            for (Entity rider : new ArrayList<>(e.getPassengers())) {
                e.removePassenger(rider);
                if (UnicornItems.isPart(rider)) {
                    rider.remove();
                }
            }
            e.remove();
        }
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part != null) {
                part.remove();
            }
        }
        for (UUID id : o.flowers) {
            Entity part = Bukkit.getEntity(id);
            if (part != null) {
                part.remove();
            }
        }
        out.remove(o.owner);
        book.remove(o.owner);
    }

    /** Remove everything tagged as a unicorn or a part that the book doesn't know, in every loaded world. */
    private int sweep() {
        int n = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (leftover(e)) {
                    e.remove();
                    n++;
                }
            }
        }
        return n;
    }

    private boolean leftover(Entity e) {
        if (UnicornItems.isUnicorn(e)) {
            return book.leftover(UnicornItems.ownerOf(e), e.getUniqueId());
        }
        if (UnicornItems.isPart(e)) {
            for (Out o : out.values()) {
                if (o.flowers.contains(e.getUniqueId())
                        || o.horns.stream().anyMatch(horn -> horn.id.equals(e.getUniqueId()))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    private void tick() {
        ticks++;
        boolean second = ticks % 20 == 0;
        for (Out o : new ArrayList<>(out.values())) {
            try {
                tick(o, second);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Unicorn: a unicorn's tick failed; it is sent away", e);
                forget(o);
            }
        }
        if (second) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                settleHorns(p);
            }
        }
    }

    private void tick(Out o, boolean second) {
        AbstractHorse h = horse(o);
        if (h == null) {
            forget(o); // its chunk unloaded, or something removed it: it is simply gone
            return;
        }
        Player owner = Bukkit.getPlayer(o.owner);
        boolean riding = owner != null && h.equals(owner.getVehicle());
        if (second) {
            boolean sameWorld = owner != null && owner.getWorld().equals(h.getWorld());
            double distance = sameWorld ? owner.getLocation().distance(h.getLocation()) : Double.MAX_VALUE;
            String why = UnicornRules.sentAway(owner == null ? settings.enabled() : on(owner), owner != null,
                    owner != null && owner.isDead(),
                    owner != null && !Whereabouts.homeFromGames(plugin, owner), sameWorld, riding, distance,
                    worldAllowed(h.getWorld()));
            if (why != null) {
                dismiss(o.owner);
                return;
            }
            keepDressed(h);
            showHorn(o);
            if (!riding && h.getPassengers().stream().noneMatch(e -> e instanceof Player)) {
                follow(h, owner, distance);
            }
        }
        turnHorns(o, h);
        trail(o, h);
    }

    /** Its saddle and its coat are what they should be (whatever a hopper, a plugin or a click tried). */
    private void keepDressed(AbstractHorse h) {
        if (h.getFireTicks() > 0) {
            h.setFireTicks(0); // nothing hurts it, so nothing should look as if it did
        }
        if (h instanceof Horse horse) {
            ItemStack saddle = horse.getInventory().getSaddle();
            if (saddle == null || saddle.getType() != Material.SADDLE) {
                horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            }
            ItemStack coat = horse.getInventory().getArmor();
            if (coat == null || coat.getType() != Material.LEATHER_HORSE_ARMOR) {
                horse.getInventory().setArmor(UnicornItems.coat());
            }
        }
    }

    private void follow(AbstractHorse h, Player owner, double distance) {
        Follow f = UnicornRules.follow(settings.follow(), owner.isInsideVehicle(), distance);
        if (f == Follow.WALK) {
            h.getPathfinder().moveTo(owner, 1.1);
        } else if (f == Follow.STEP_BESIDE) {
            Location beside = beside(owner);
            if (beside != null && owner.isOnGround()) {
                h.getPathfinder().stopPathfinding();
                h.teleport(beside);
                h.setBodyYaw(beside.getYaw()); // the whole of it faces the way it was put, not its head alone
            }
        } else if (distance < 3.0) {
            h.getPathfinder().stopPathfinding();
        }
    }

    /** Sparkles where it runs, and now and then a flower behind it. */
    private void trail(Out o, AbstractHorse h) {
        Location now = h.getLocation();
        // the flowers grow, stand and go
        for (UUID id : new ArrayList<>(o.flowers)) {
            int age = o.flowerAge.merge(id, 1, Integer::sum);
            Entity e = Bukkit.getEntity(id);
            if (e == null || age > FLOWER_TICKS) {
                if (e != null) {
                    e.remove();
                }
                o.flowers.remove(id);
                o.flowerAge.remove(id);
            } else if (e instanceof BlockDisplay d && (age == 2 || age == FLOWER_TICKS - 8)) {
                float s = age == 2 ? 0.75f : 0.02f;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(6);
                d.setTransformation(new Transformation(new Vector3f(-s / 2, 0, -s / 2), new Quaternionf(),
                        new Vector3f(s, s, s), new Quaternionf()));
            }
        }
        if (o.last == null || !o.last.getWorld().equals(now.getWorld())) {
            o.last = now.clone();
            return;
        }
        if (ticks % 2 != 0) {
            return;
        }
        double moved = Math.hypot(now.getX() - o.last.getX(), now.getZ() - o.last.getZ());
        Vector back = moved > 1.0e-3 ? new Vector(o.last.getX() - now.getX(), 0, o.last.getZ() - now.getZ())
                .normalize() : null;
        o.last = now.clone();
        if (moved < 0.12 || back == null) {
            return;
        }
        World w = now.getWorld();
        if (settings.trail()) {
            Location at = now.clone().add(back.clone().multiply(0.9)).add(0, 0.5, 0);
            int rgb = SPARKLE[rng.nextInt(SPARKLE.length)];
            w.spawnParticle(Particle.DUST, at, 3, 0.35, 0.3, 0.35, 0, new Particle.DustOptions(Color.fromRGB(rgb),
                    1.1f));
            w.spawnParticle(Particle.END_ROD, at, 1, 0.3, 0.25, 0.3, 0.01);
            if (rng.nextInt(3) == 0) {
                w.spawnParticle(Particle.WAX_OFF, at, 1, 0.3, 0.3, 0.3, 0);
            }
        }
        if (settings.flowers() && ++o.sinceFlower >= 3 && o.flowers.size() < MAX_FLOWERS) {
            o.sinceFlower = 0;
            Location at = now.clone().add(back.clone().multiply(1.3)).add((rng.nextDouble() - 0.5) * 1.2, 0,
                    (rng.nextDouble() - 0.5) * 1.2);
            Block feet = at.getBlock();
            Block under = feet.getRelative(0, -1, 0);
            if (feet.getType().isAir() && UnicornRules.bloomsOn(under.getType().name())) {
                Location spot = new Location(w, at.getX(), feet.getY(), at.getZ());
                Material flower = FLOWERS[rng.nextInt(FLOWERS.length)];
                BlockDisplay d = w.spawn(spot, BlockDisplay.class, made -> {
                    made.setPersistent(false);
                    made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "flower");
                    made.setBlock(flower.createBlockData());
                    made.setTransformation(new Transformation(new Vector3f(-0.01f, 0, -0.01f), new Quaternionf(),
                            new Vector3f(0.02f, 0.02f, 0.02f), new Quaternionf()));
                });
                o.flowers.add(d.getUniqueId());
                o.flowerAge.put(d.getUniqueId(), 0);
            }
        }
    }

    private void puff(Location at, int n) {
        try {
            World w = at.getWorld();
            w.spawnParticle(Particle.END_ROD, at, n, 0.5, 0.6, 0.5, 0.03);
            for (int i = 0; i < Math.max(1, n / 3); i++) {
                w.spawnParticle(Particle.DUST, at, 2, 0.6, 0.6, 0.6, 0, new Particle.DustOptions(
                        Color.fromRGB(SPARKLE[i % SPARKLE.length]), 1.3f));
            }
        } catch (RuntimeException e) {
            // no sparkles
        }
    }

    /**
     * Once a second: the Unicorn Horn in {@code p}'s things is drawn the way they can draw it (the pack's picture, or
     * the goat horn), and there is one: a second one (a Creative copy) goes, and so does the horn of a player whose
     * unicorn was taken back while they were away.
     */
    private void settleHorns(Player p) {
        try {
            boolean draws = wardrobe.draws(p);
            var inv = p.getInventory();
            boolean hers = !wardrobe.ready(p.getUniqueId()) || wardrobe.ownsUnicorn(p.getUniqueId());
            for (int spare : UnicornRules.spareHorns(Arrays.asList(inv.getContents()), UnicornItems::isCall, hers)) {
                inv.setItem(spare, null);
            }
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack item = inv.getItem(i);
                if (UnicornItems.isCall(item)) {
                    ItemStack copy = item.clone();
                    if (UnicornItems.withModel(copy, draws)) {
                        inv.setItem(i, copy);
                    }
                }
            }
        } catch (RuntimeException e) {
            // next second
        }
    }

    // ---- giving ------------------------------------------------------------------------------------------------------

    /** Whether {@code p} carries a Unicorn Horn (in the bag, the off hand or on the cursor). */
    public boolean hasHorn(Player p) {
        if (UnicornItems.isCall(p.getItemOnCursor())) {
            return true;
        }
        for (ItemStack item : p.getInventory().getContents()) {
            if (UnicornItems.isCall(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Put a Unicorn Horn in {@code p}'s things, unless they carry one or are in a game (a game's inventory is the game's).
     * Horns never pile up: one can't be thrown away or put in a chest ({@code arcade.looks.BoundItemGuard} keeps it with
     * her, as it does a bound hat), and one put away in her ender chest goes from there when she is given one here.
     *
     * @return whether one was given
     */
    public boolean giveHorn(Player p) {
        if (hasHorn(p) || !Whereabouts.homeFromGames(plugin, p) || Whereabouts.gamesWorld(plugin, p.getWorld())) {
            return false;
        }
        if (!p.getInventory().addItem(UnicornItems.call(wardrobe.draws(p))).isEmpty()) {
            return false;
        }
        clearHorns(p.getEnderChest());
        return true;
    }

    private static void clearHorns(Inventory inv) {
        for (int slot : UnicornRules.spareHorns(Arrays.asList(inv.getContents()), UnicornItems::isCall, false)) {
            inv.setItem(slot, null);
        }
    }

    /** An admin gives {@code id} the unicorn (and, when they are online and at home, its horn). */
    public boolean give(UUID id) throws SQLException {
        boolean changed = wardrobe.giveUnicorn(id, true);
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            giveHorn(p);
            if (changed) {
                p.sendMessage(Text.of("&dA unicorn is yours! &7Right-click the Unicorn Horn to call it."));
                p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
            }
        }
        return changed;
    }

    /** An admin takes the unicorn back: the row, the one that is out and the horns they carry. */
    public boolean take(UUID id) throws SQLException {
        boolean changed = wardrobe.giveUnicorn(id, false);
        dismiss(id);
        Player p = Bukkit.getPlayer(id);
        if (p != null && Whereabouts.homeFromGames(plugin, p)) {
            clearHorns(p.getInventory());
            clearHorns(p.getEnderChest());
        }
        return changed;
    }

    /** Buy the unicorn in the Wardrobe: tokens once, then its horn. */
    public Buy buy(Player p) {
        Buy b = wardrobe.buyUnicorn(p, on(p) ? settings.price() : 0);
        if (b == Buy.BOUGHT) {
            giveHorn(p);
        }
        return b;
    }

    /** Lines for the admin's status. */
    public List<String> statusLines() {
        List<String> lines = new ArrayList<>();
        lines.add("&dUnicorns &7- " + (settings.enabled() ? "&aon" : "&coff &7(unicorn.enabled)") + "&7, " + out.size()
                + " out, price " + (settings.price() > 0 ? settings.price() + " tokens" : "none (an admin gives it)")
                + ", speed " + settings.speed() + ", jump " + settings.jump() + ", horn " + (settings.horn() ? "on"
                : "off") + ", soft landing " + (settings.softLanding() ? "on" : "off"));
        for (Out o : out.values()) {
            Player owner = Bukkit.getPlayer(o.owner);
            AbstractHorse h = horse(o);
            lines.add("&7  " + (owner == null ? o.owner : owner.getName()) + ": " + (h == null ? "gone"
                    : h.getWorld().getName() + " " + h.getLocation().getBlockX() + ", " + h.getLocation().getBlockY()
                    + ", " + h.getLocation().getBlockZ() + (owner != null && h.equals(owner.getVehicle())
                    ? " (ridden)" : "")));
        }
        return lines;
    }

    // ---- events ------------------------------------------------------------------------------------------------------

    /**
     * The Unicorn Horn: a right-click calls. Never used up, never anything else. A click on a block that does
     * something itself (a door, a chest, a bed, a button) is that block's: it opens, and the horn does nothing
     * ({@link UnicornRules#hornTap}), so a child who keeps the horn in her hand can still open her door.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (!UnicornItems.isCall(e.getItem())) {
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return; // a left click is still a punch: she can pick a flower with the horn in her hand
        }
        Block on = e.getAction() == Action.RIGHT_CLICK_BLOCK ? e.getClickedBlock() : null;
        if (UnicornRules.hornTap(on != null, on != null && on.getType().isInteractable(), e.getPlayer().isSneaking())
                == UnicornRules.HornTap.THE_BLOCKS) {
            e.setUseItemInHand(org.bukkit.event.Event.Result.DENY); // the block's click goes on; the horn stays a horn
            return;
        }
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND || e.getHand() == EquipmentSlot.OFF_HAND) {
            callOnce(e.getPlayer());
        }
    }

    /** A call from a click: one a moment, however fast the button is pressed (and a click on an animal counts twice). */
    private void callOnce(Player p) {
        Integer last = lastCall.get(p.getUniqueId());
        if (last != null && ticks - last < CALL_GAP_TICKS) {
            return;
        }
        lastCall.put(p.getUniqueId(), ticks);
        call(p, true);
    }

    /** A tap on a unicorn: its owner gets on; nothing else ever happens to it (no feeding, no leash, no name tag). */
    @EventHandler(priority = EventPriority.HIGH)
    public void onTap(PlayerInteractEntityEvent e) {
        Entity target = e.getRightClicked();
        if (UnicornItems.isPart(target) && target.getVehicle() != null) {
            target = target.getVehicle();
        }
        if (!UnicornItems.isUnicorn(target)) {
            if (UnicornItems.isCall(e.getPlayer().getInventory().getItem(e.getHand()))) {
                e.setCancelled(true); // the horn is no goat horn and nothing to feed or dress an animal with
                callOnce(e.getPlayer());
            }
            return;
        }
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player p = e.getPlayer();
        UUID owner = UnicornItems.ownerOf(target);
        if (!p.getUniqueId().equals(owner)) {
            p.sendActionBar(Text.of("&dThis unicorn waits for its own rider."));
            return;
        }
        if (book.leftover(owner, target.getUniqueId()) || refusal(p) != null || p.isInsideVehicle()) {
            return;
        }
        if (target.getPassengers().stream().noneMatch(x -> x instanceof Player)) {
            if (target instanceof AbstractHorse h) {
                h.getPathfinder().stopPathfinding();
            }
            target.addPassenger(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onTapAt(PlayerInteractAtEntityEvent e) {
        if (UnicornItems.isUnicorn(e.getRightClicked()) || UnicornItems.isPart(e.getRightClicked())) {
            e.setCancelled(true);
        }
    }

    /**
     * Nothing hurts a unicorn. {@code /kill} doesn't either (it is a damage like any other, and a death would drop a
     * saddle), but it does what the admin meant: the unicorn is sent away, and one the book doesn't know is removed.
     * With {@code unicorn.soft_landing} a rider on one takes no fall damage; without it they fall as on any horse.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity()) || UnicornItems.isPart(e.getEntity())) {
            e.setCancelled(true);
            if (e.getCause() == EntityDamageEvent.DamageCause.KILL && UnicornItems.isUnicorn(e.getEntity())) {
                killed(e.getEntity());
            }
        } else if (e.getEntity() instanceof Player p && UnicornRules.sparesRider(settings.softLanding(),
                e.getCause() == EntityDamageEvent.DamageCause.FALL, UnicornItems.isUnicorn(p.getVehicle()))) {
            e.setCancelled(true);
        }
    }

    /** {@code /kill} on a unicorn: its owner's is sent away with all its parts; a leftover is simply removed. */
    private void killed(Entity unicorn) {
        try {
            UUID owner = UnicornItems.ownerOf(unicorn);
            if (book.leftover(owner, unicorn.getUniqueId())) {
                for (Entity rider : new ArrayList<>(unicorn.getPassengers())) {
                    unicorn.removePassenger(rider);
                    if (UnicornItems.isPart(rider)) {
                        rider.remove();
                    }
                }
                unicorn.remove();
            } else {
                dismiss(owner);
            }
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Unicorn: a killed unicorn couldn't be sent away", ex);
        }
    }

    /** Should one ever die all the same, it leaves nothing. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
            UUID owner = UnicornItems.ownerOf(e.getEntity());
            Out o = owner == null ? null : out.get(owner);
            if (o != null && o.horse.equals(e.getEntity().getUniqueId())) {
                forget(o);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLeash(PlayerLeashEntityEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBreed(EntityBreedEvent e) {
        if (UnicornItems.isUnicorn(e.getMother()) || UnicornItems.isUnicorn(e.getFather())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLove(EntityEnterLoveModeEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPortal(EntityPortalEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity()) || UnicornItems.isPart(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    /** A unicorn never gets into a boat or a minecart. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onVehicle(VehicleEnterEvent e) {
        if (UnicornItems.isUnicorn(e.getEntered())) {
            e.setCancelled(true);
        }
    }

    /** It tramples no farmland and presses no plate. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onStep(EntityInteractEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlock(EntityChangeBlockEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    /** Its saddle and coat stay on it: its inventory opens (your own things are under it) but nothing in it moves. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Entity holder && UnicornItems.isUnicorn(holder)
                && (e.getClickedInventory() == e.getView().getTopInventory() || e.isShiftClick()
                || e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Entity holder && UnicornItems.isUnicorn(holder)) {
            int top = e.getView().getTopInventory().getSize();
            for (int raw : e.getRawSlots()) {
                if (raw < top) {
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        lastCall.remove(e.getPlayer().getUniqueId());
        dismiss(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        dismiss(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOwnerDeath(PlayerDeathEvent e) {
        dismiss(e.getEntity().getUniqueId());
    }

    /**
     * Her horn stays with her through a death: it is taken out of what drops (before a grave gathers it) and kept, so
     * she can call her unicorn the moment she is back. A second horn she carried is simply gone.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onOwnerDrops(PlayerDeathEvent e) {
        if (e.getKeepInventory()) {
            return;
        }
        try {
            boolean kept = false;
            for (Iterator<ItemStack> it = e.getDrops().iterator(); it.hasNext();) {
                ItemStack item = it.next();
                if (UnicornItems.isCall(item)) {
                    it.remove();
                    if (!kept) {
                        e.getItemsToKeep().add(item);
                        kept = true;
                    }
                }
            }
        } catch (RuntimeException ex) {
            // the horn goes with the drops (the guard lets none land); the next call gives her a new one
        }
    }

    /** A join: whatever the player came back sitting on, if it is a unicorn, is a leftover. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Entity v = p.isOnline() ? p.getVehicle() : null;
            if (v != null && leftover(v)) {
                p.leaveVehicle();
                v.remove();
            }
        }, 2L);
    }

    /** A unicorn or a part that loads with a chunk was never saved on purpose: a leftover, removed. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) {
            if (leftover(en)) {
                en.remove();
            }
        }
    }
}
