package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.DressItems;
import com.dierks.homecraft.dressup.DressRules;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.dressup.Outfit;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.world.Cushions;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.CastleArt;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.wand.DanceFigure;
import com.dierks.homecraft.wand.DanceTroupe;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.EntityEffect;
import org.bukkit.FireworkEffect;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Bell;
import org.bukkit.block.DecoratedPot;
import org.bukkit.block.Lidded;
import org.bukkit.block.TileState;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.PolarBear;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.profile.PlayerTextures;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The castle's {@link CastleStage} on the running server: item displays, mobs with their wits switched off, mannequins and
 * interaction boxes, each tagged as the castle's ({@link WorldEntities#tag}) and never saved. They stand in the world the
 * castle stands in; nothing is put in a chunk that isn't loaded.
 *
 * <p>A person's clothes are worn as the vanilla stand-ins; viewers with the pack are sent the Wardrobe's own look by
 * packet ({@link #dressed}), as the Clubhouse's mirror does it.
 */
final class LiveCastleStage implements CastleStage {

    /** The hotbar slot what they carry is in, and the kit action it means (nothing). */
    static final int HAND = 0;
    static final String CARRIED = "carried";
    /** The helmet's slot, and the action of a hat in it (nothing either). */
    static final int HEAD = 39;
    static final String HAT = "hat";
    /** Ticks from the end of a tea party or a ball until somebody is told what they earned with it. */
    static final long EARNED = 60;

    /** A word is seen from about eight blocks (of the 64 a display is by itself). */
    private static final float WORDS_SEEN = 0.125f;

    /** What lets a visitor reach the castle's things as far as its blocks. */
    private static final NamespacedKey REACH = NamespacedKey.fromString("hcm:castle_reach");

    private final Castle game;
    private final Map<UUID, Entity> standing = new HashMap<>();
    private final Map<UUID, Body> people = new HashMap<>();
    private final Map<UUID, Map<Player, List<String>>> sent = new HashMap<>();
    /** Who has just changed: the server's own news of it goes out first, or it would undo the pack's look again. */
    private final Set<UUID> changed = new HashSet<>();
    /** Who wears a gold helmet for a crown, since nobody is dressed up here: a silly hat goes over it and off again. */
    private final Set<UUID> helmets = new HashSet<>();
    /** The chests and hat boxes whose lids are up. */
    private final Set<Cell> lids = new HashSet<>();
    /** What each visitor who sits sits on. */
    private final Map<UUID, Entity> seats = new HashMap<>();

    LiveCastleStage(Castle game) {
        this.game = game;
    }

    private World world() {
        CastleService s = game.service();
        return s == null || s.world().isEmpty() ? null : Bukkit.getWorld(s.world());
    }

    private static Location location(World w, Spot at) {
        return new Location(w, at.x(), at.y(), at.z(), at.yaw(), at.pitch());
    }

    // ---- standing --------------------------------------------------------------------------------------------------------

    @Override
    public UUID stand(Thing thing, Spot at) {
        World w = world();
        if (w == null || !w.isChunkLoaded((int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4)) {
            return null;
        }
        Location to = location(w, at);
        Entity e = switch (thing) {
            case Shown s -> w.spawn(to, ItemDisplay.class, d -> {
                WorldEntities.tag(d, game, null);
                d.setItemStack(item(s.material(), s.model()));
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBillboard(switch (s.turn()) {
                    case FIXED -> Display.Billboard.FIXED;
                    case UPRIGHT -> Display.Billboard.VERTICAL;
                    case ALL -> Display.Billboard.CENTER;
                });
                d.setVisibleByDefault(s.everyone());
                d.setTransformation(shape(s));
                light(d, s);
            });
            case TapBox b -> w.spawn(to, Interaction.class, i -> {
                WorldEntities.tag(i, game, null);
                i.setInteractionWidth((float) b.width());
                i.setInteractionHeight((float) b.height());
                i.setResponsive(true);
            });
            case Words words -> w.spawn(to, TextDisplay.class, d -> {
                WorldEntities.tag(d, game, null);
                d.text(Text.of(words.text()));
                d.setBillboard(Display.Billboard.VERTICAL);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(WORDS_SEEN);
                float size = (float) words.size();
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
            });
            case Body b -> body(w, to, b);
            case Cushion c -> {
                EntityType type = Cushions.type();
                yield type == null ? null : Cushions.spawn(w, to, type, c.colour(), it -> WorldEntities.tag(it, game, null));
            }
        };
        if (e == null || !e.isValid()) {
            return null;
        }
        standing.put(e.getUniqueId(), e);
        if (thing instanceof Body b && b.type() == EntityType.MANNEQUIN) {
            people.put(e.getUniqueId(), b);
            sent.put(e.getUniqueId(), new IdentityHashMap<>());
            changed.add(e.getUniqueId());
            somebody((Mannequin) e, b);
        }
        return e.getUniqueId();
    }

    /** The item a display draws: a model of the pack on plain paper, or the vanilla thing. */
    static ItemStack item(Material material, String model) {
        ItemStack it = new ItemStack(model == null ? material : Material.PAPER);
        if (model != null) {
            ItemMeta meta = it.getItemMeta();
            meta.setItemModel(NamespacedKey.fromString(model));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** An item is drawn about its middle, so it is lifted by half its height to stand on its floor. */
    private static Transformation shape(Shown s) {
        return new Transformation(new Vector3f((float) s.side(), (float) (s.up() + s.sy() / 2), (float) s.ahead()),
                new Quaternionf(), new Vector3f((float) s.sx(), (float) s.sy(), (float) s.sz()), new Quaternionf());
    }

    private static void light(Display d, Shown s) {
        d.setBrightness(s.light() < 0 ? null : new Display.Brightness(s.light(), s.light()));
    }

    private Entity body(World w, Location at, Body b) {
        Class<? extends Entity> type = b.type().getEntityClass();
        if (type == null) {
            return null;
        }
        return w.spawn(at, type, e -> {
            WorldEntities.tag(e, game, null);
            e.setSilent(true);
            e.setInvulnerable(true);
            e.setGravity(false);
            e.setCustomNameVisible(false);
            if (e instanceof LivingEntity living) {
                living.setAI(false);
                living.setCollidable(false);
                living.setCanPickupItems(false);
                living.setRemoveWhenFarAway(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(b.scale());
                }
            }
            if (e instanceof Ageable grown) {
                if (b.baby()) {
                    grown.setBaby();
                } else {
                    grown.setAdult();
                }
            }
            if (e instanceof Breedable breeder) {
                breeder.setAgeLock(true);
                breeder.setBreed(false);
            }
            if (e instanceof Mob mob) {
                mob.setAware(false);
            }
            if (e instanceof Chicken chicken) {
                chicken.setEggLayTime(Integer.MAX_VALUE); // it lays nothing
            }
            if (e instanceof Mannequin m) {
                m.setImmovable(true);
                m.setDescription(Component.empty());
                clothe(m, b);
            }
            if (b.touch() != null) {
                b.touch().accept(e);
            }
        });
    }

    @Override
    public boolean stands(UUID id) {
        Entity e = standing.get(id);
        return e != null && e.isValid();
    }

    @Override
    public void away(UUID id) {
        Entity e = standing.remove(id);
        people.remove(id);
        sent.remove(id);
        changed.remove(id);
        if (looks() != null) {
            looks().off(id);
        }
        if (e != null) {
            e.remove();
        }
    }

    @Override
    public void move(UUID id, Spot to, int ticks) {
        Entity e = standing.get(id);
        if (e == null) {
            return;
        }
        if (e instanceof Display d) {
            d.setTeleportDuration(Math.max(0, Math.min(59, ticks)));
        }
        e.teleport(location(e.getWorld(), to));
        if (e instanceof LivingEntity living) {
            living.setBodyYaw(to.yaw());
        }
    }

    @Override
    public void reshape(UUID id, Shown now, int ticks) {
        if (standing.get(id) instanceof Display d) {
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(shape(now));
            light(d, now);
        }
    }

    // ---- people --------------------------------------------------------------------------------------------------------------

    @Override
    public void dress(UUID id, Body now) {
        if (standing.get(id) instanceof Mannequin m) {
            people.put(id, now);
            clothe(m, now);
            Map<Player, List<String>> was = sent.get(id);
            if (was != null) {
                was.clear();
            }
            changed.add(id);
            somebody(m, now);
        }
    }

    /** Somebody of HCM's own is themselves to whoever has the pack; {@link #dressed} leaves them alone. */
    private void somebody(Mannequin m, Body b) {
        PeopleLooks looks = looks();
        Person who = b.who() == null ? null : People.get(b.who());
        if (looks == null) {
            return;
        }
        if (who == null) {
            looks.off(m.getUniqueId());
        } else {
            looks.wear(m, who, e -> WorldEntities.tag(e, game, null));
        }
    }

    private PeopleLooks looks() {
        return game.plugin() == null ? null : game.plugin().people();
    }

    private static void clothe(Mannequin m, Body b) {
        Player as = b.as() == null ? null : Bukkit.getPlayer(b.as());
        try {
            m.setProfile(as != null ? ResolvableProfile.resolvableProfile(as.getPlayerProfile()) : face(b.face()));
        } catch (RuntimeException | LinkageError ex) {
            m.setProfile(Mannequin.defaultProfile()); // no skin to be had: the plain figure in its clothes
        }
        Map<EquipmentSlot, DressRules.Look> looks = DressRules.looks(Outfit.of(b.outfit()));
        for (EquipmentSlot slot : DressRules.SLOTS) {
            m.getEquipment().setItem(slot, DressItems.placeholder(looks.get(slot), false, null), true);
        }
    }

    /** A default skin every client has, by its picture's name: no account's, so nothing is looked up. */
    private static ResolvableProfile face(String face) {
        if (face == null) {
            return Mannequin.defaultProfile();
        }
        boolean wide = face.startsWith(Body.WIDE);
        return ResolvableProfile.resolvableProfile().skinPatch(p -> p.body(Key.key("minecraft",
                "entity/player/" + (wide ? "" : "slim/") + face)).model(wide ? PlayerTextures.SkinModel.CLASSIC
                : PlayerTextures.SkinModel.SLIM)).build();
    }

    /**
     * A few times a second: every viewer with the pack is sent the Wardrobe's look of what each person wears, once, and
     * again when they come back in sight (a figure is always shown first in its stand-ins). Somebody who has changed since
     * the last time waits for the next.
     */
    void dressed() {
        DressService wardrobe = wardrobe();
        for (Map.Entry<UUID, Body> e : people.entrySet()) {
            if (changed.remove(e.getKey()) || wardrobe == null || e.getValue().outfit().isEmpty()
                    || e.getValue().who() != null && looks() != null && looks().works()
                    || !(standing.get(e.getKey()) instanceof Mannequin m) || !m.isValid()) {
                continue;
            }
            Map<Player, List<String>> was = sent.get(e.getKey());
            var near = m.getTrackedBy();
            was.keySet().removeIf(p -> !near.contains(p));
            for (Player viewer : near) {
                if (wardrobe.draws(viewer) && !e.getValue().outfit().equals(was.get(viewer))) {
                    viewer.sendEquipmentChange(m, DressRules.everySlot(DressRules.looks(Outfit.of(e.getValue().outfit())),
                            look -> DressItems.placeholder(look, true, null), new ItemStack(Material.AIR)));
                    was.put(viewer, e.getValue().outfit());
                }
            }
        }
    }

    @Override
    public boolean told(UUID id) {
        Entity e = standing.get(id);
        return e == null || Math.floorMod(e.getTicksLived(), 3) == 0; // as unicorn.HornTurn has it, from the client's own classes
    }

    @Override
    public double[] mount(UUID thing, UUID animal) {
        Entity d = standing.get(thing);
        Entity on = standing.get(animal);
        if (d == null || on == null || !on.addPassenger(d)) {
            return new double[3];
        }
        Location at = on.getLocation();
        on.teleport(at); // where it stands already: whoever rides it is put in their place with it
        double a = Math.toRadians(at.getYaw());
        Location up = d.getLocation();
        double dx = up.getX() - at.getX();
        double dz = up.getZ() - at.getZ();
        return new double[]{Math.cos(a) * dx + Math.sin(a) * dz, up.getY() - at.getY(), -Math.sin(a) * dx + Math.cos(a) * dz};
    }

    /** A client makes a bear on its hind legs twice as high, and puts whoever sits on it up there: the server knows nothing of it. */
    @Override
    public double rises(UUID animal, DanceFigure.Act act) {
        return act == DanceFigure.Act.REAR && standing.get(animal) instanceof PolarBear b ? b.getHeight() : 0;
    }

    @Override
    public void turn(UUID id, float yaw, float pitch, int ticks) {
        if (standing.get(id) instanceof Display d) {
            d.setTeleportDuration(ticks);
            d.setRotation(yaw, pitch);
        }
    }

    @Override
    public void spring(UUID id) {
        if (standing.get(id) instanceof Rabbit r && r.isValid()) {
            r.playEffect(EntityEffect.RABBIT_JUMP);
        }
    }

    @Override
    public void gesture(UUID id, DanceFigure.Act act, Gesture how) {
        Entity e = standing.get(id);
        if (e == null || !e.isValid()) {
            return;
        }
        switch (how) {
            case BEGINS -> DanceTroupe.begin(e, act);
            case GOES_ON -> DanceTroupe.hold(e, act);
            case ENDS -> DanceTroupe.end(e, act);
        }
    }

    @Override
    public void pose(UUID id, Pose pose) {
        if (standing.get(id) instanceof Mannequin m) {
            m.setPose(pose == Pose.BOW ? org.bukkit.entity.Pose.SNEAKING : org.bukkit.entity.Pose.STANDING, true);
        }
    }

    @Override
    public void wave(UUID id) {
        if (standing.get(id) instanceof Mannequin m) {
            m.swingMainHand();
        }
    }

    @Override
    public boolean cushions() {
        return Cushions.type() != null;
    }

    // ---- who sees it ------------------------------------------------------------------------------------------------------------

    @Override
    public List<Player> viewers() {
        World w = world();
        return w == null ? List.of() : w.getPlayers();
    }

    @Override
    public boolean draws(Player player) {
        PackModels pack = game.plugin() == null ? null : game.plugin().packModels();
        return pack != null && pack.drawsFor(player);
    }

    @Override
    public void show(Player player, UUID id, boolean seen) {
        Entity e = standing.get(id);
        if (e == null) {
            return;
        }
        if (seen) {
            player.showEntity(game.plugin(), e);
        } else {
            player.hideEntity(game.plugin(), e);
        }
    }

    // ---- the visitors ---------------------------------------------------------------------------------------------------------------

    @Override
    public Spot where(Player player) {
        Location l = player.getLocation();
        return new Spot(l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch());
    }

    @Override
    public boolean moves(Player player) {
        Input keys = player.getCurrentInput();
        return keys.isForward() || keys.isBackward() || keys.isLeft() || keys.isRight() || keys.isJump();
    }

    @Override
    public void reach(Player player, boolean far) {
        try {
            AttributeInstance near = player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
            AttributeInstance blocks = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
            if (near == null || blocks == null || far == (near.getModifier(REACH) != null)) {
                return;
            }
            near.removeModifier(REACH);
            double more = blocks.getValue() - near.getValue();
            if (far && more > 0) {
                near.addTransientModifier(new AttributeModifier(REACH, more, AttributeModifier.Operation.ADD_NUMBER));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // they reach as far as anywhere
        }
    }

    @Override
    public void hold(Player player, String art, String name) {
        if (!game.visiting(player.getUniqueId())) {
            return; // out already: the session's end takes what is left
        }
        var inv = player.getInventory();
        if (art == null) {
            if (CARRIED.equals(KitItems.action(inv.getItem(HAND)))) {
                KitItems.clear(inv, HAND);
            }
            return;
        }
        CastleArt.Art a = CastleArt.get(art);
        if (KitItems.put(inv, HAND, KitItems.tag(game, CARRIED, item(a.material(), draws(player) ? a.modelId() : null),
                "&f" + name))) {
            inv.setHeldItemSlot(HAND);
        }
    }

    @Override
    public void hat(Player player, Material hat, String name) {
        if (!game.visiting(player.getUniqueId())) {
            return; // out already: the session's end takes what is left
        }
        var inv = player.getInventory();
        if (hat != null) { // the Wardrobe draws a crown only over an empty slot, so this one shows
            KitItems.put(inv, HEAD, KitItems.tag(game, HAT, new ItemStack(hat), "&f" + name));
        } else if (HAT.equals(KitItems.action(inv.getItem(HEAD)))) {
            KitItems.clear(inv, HEAD);
            if (helmets.contains(player.getUniqueId())) {
                hat(player, Material.GOLDEN_HELMET, "Tiara");
            }
        }
    }

    @Override
    public List<String> outfit(Player player) {
        DressService wardrobe = wardrobe();
        return wardrobe == null ? List.of() : List.copyOf(wardrobe.shown(player.getUniqueId()).ids());
    }

    @Override
    public boolean dresses(Player player) {
        DressService wardrobe = wardrobe();
        return wardrobe != null && wardrobe.on(player) && wardrobe.ready(player.getUniqueId())
                && wardrobe.settings().showIn().contains(game.id());
    }

    private DressService wardrobe() {
        return game.plugin() == null ? null : game.plugin().wardrobe();
    }

    @Override
    public boolean owns(Player player, String piece) {
        DressService wardrobe = wardrobe();
        return wardrobe != null && wardrobe.owns(player.getUniqueId(), DressCatalog.get(piece));
    }

    @Override
    public Prize hunted(Player player) {
        DressService wardrobe = wardrobe();
        if (wardrobe == null || !wardrobe.on(player) || !wardrobe.ready(player.getUniqueId())
                || owns(player, DressCatalog.ROSE_TIARA)) {
            return null;
        }
        boolean now = wardrobe.tally(player, Goal.TIARA, 1);
        int need = wardrobe.settings().target(Goal.TIARA);
        return new Prize(now ? need : (int) Math.min(need, wardrobe.goal(player.getUniqueId(), Goal.TIARA)), need, now);
    }

    @Override
    public void crown(Player player, String piece, boolean keep) {
        DressService wardrobe = wardrobe();
        if (wardrobe != null && keep) {
            wardrobe.earned(player, DressCatalog.get(piece));
        } else if (wardrobe == null || !wardrobe.lend(player, DressCatalog.get(piece))) {
            helmets.add(player.getUniqueId());
            hat(player, Material.GOLDEN_HELMET, "Tiara"); // nobody is dressed here: a gold helmet will do
        }
    }

    @Override
    public void uncrown(UUID player) {
        helmets.remove(player);
        DressService wardrobe = wardrobe();
        if (wardrobe != null) {
            wardrobe.unlend(player);
        }
    }

    @Override
    public void reward(Player player, CastleActivity activity) {
        CastleRewards.pay(game.games(), game, game.settings(), player, activity.id());
        Goal goal = activity == CastleActivity.TEA ? Goal.TEAS : activity == CastleActivity.BALL ? Goal.DANCES : null;
        DressService wardrobe = wardrobe();
        if (goal == null || wardrobe == null || !wardrobe.tally(player, goal, 1)) {
            return;
        }
        UUID id = player.getUniqueId();
        Bukkit.getScheduler().runTaskLater(game.plugin(), () -> { // theirs already; told once the finale is over
            Player now = Bukkit.getPlayer(id);
            if (now != null && wardrobe.on(now)) {
                wardrobe.earned(now, DressCatalog.earnedBy(goal));
            }
        }, EARNED);
    }

    // ---- sitting ------------------------------------------------------------------------------------------------------------------------

    @Override
    public boolean sit(Player player, Spot at) {
        World w = world();
        if (w == null || !game.visiting(player.getUniqueId()) || player.isInsideVehicle()
                || !w.isChunkLoaded((int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4)) {
            return false;
        }
        rise(player.getUniqueId(), null);
        Entity seat = w.spawn(location(w, at), ItemDisplay.class, d -> WorldEntities.tag(d, game, null));
        seats.put(player.getUniqueId(), seat);
        player.setRotation(at.yaw(), 10);
        if (!seat.addPassenger(player)) {
            rise(player.getUniqueId(), null);
            return false;
        }
        return true;
    }

    /** Whether it is something a visitor sits on. */
    boolean seat(Entity e) {
        return seats.containsValue(e);
    }

    @Override
    public boolean sits(UUID player) {
        Entity seat = seats.get(player);
        return seat != null && seat.isValid() && seat.getPassengers().stream().anyMatch(p -> p.getUniqueId().equals(player));
    }

    @Override
    public void sway(UUID player, Spot to, int ticks) {
        if (seats.get(player) instanceof Display seat && seat.isValid()) {
            seat.setTeleportDuration(Math.max(0, Math.min(59, ticks)));
            seat.teleport(location(seat.getWorld(), to)); // whoever sits on it stays on it
        }
    }

    @Override
    public void rise(UUID player, Spot to) {
        Entity seat = seats.get(player);
        if (seat == null) {
            return;
        }
        seat.eject(); // while it still counts as a seat: the guard lets them
        seats.remove(player);
        seat.remove();
        Player p = Bukkit.getPlayer(player);
        World w = world();
        if (to != null && p != null && w != null && game.visiting(player)) {
            game.games().sessions().teleport(p, location(w, to));
        }
    }

    // ---- the sky -----------------------------------------------------------------------------------------------------------------------

    @Override
    public void sky(Player player, long time) {
        if (player.isPlayerTimeRelative() || player.getPlayerTimeOffset() != time) {
            player.setPlayerTime(time, false);
        }
        if (player.getPlayerWeather() != WeatherType.CLEAR) {
            player.setPlayerWeather(WeatherType.CLEAR); // no stars behind clouds
        }
    }

    @Override
    public void daylight(UUID player) {
        Player p = Bukkit.getPlayer(player);
        if (p == null) {
            return; // gone from the server, and the sky with them
        }
        if (!p.isPlayerTimeRelative() || p.getPlayerTimeOffset() != 0) {
            p.resetPlayerTime();
        }
        if (p.getPlayerWeather() != null) {
            p.resetPlayerWeather();
        }
    }

    // ---- sounds and sparkles -------------------------------------------------------------------------------------------------------------

    @Override
    public void sound(Spot at, String sound, double volume, double pitch) {
        World w = world();
        try {
            if (w != null) {
                w.playSound(location(w, at), sound, SoundCategory.MASTER, (float) volume, (float) pitch);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    @Override
    public void tell(Player player, String words) {
        player.sendActionBar(com.dierks.homecraft.util.Text.of(words));
    }

    @Override
    public void sound(Player player, String sound, double volume, double pitch) {
        try {
            player.playSound(player.getLocation(), sound, SoundCategory.MASTER, (float) volume, (float) pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    @Override
    public void sparkle(Spot at, Particle what, int count, double spread, double speed) {
        World w = world();
        try {
            if (w != null) {
                w.spawnParticle(what, at.x(), at.y(), at.z(), count, spread, spread, spread, speed);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // decoration
        }
    }

    @Override
    public void firework(Spot at, Burst how, int... colours) {
        World w = world();
        if (w == null || !w.isChunkLoaded((int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4)) {
            return;
        }
        try {
            List<Color> all = java.util.Arrays.stream(colours).mapToObj(Color::fromRGB).toList();
            FireworkEffect effect = FireworkEffect.builder().with(switch (how) {
                case BALL -> FireworkEffect.Type.BALL;
                case BIG -> FireworkEffect.Type.BALL_LARGE;
                case STAR -> FireworkEffect.Type.STAR;
                case SPARKS -> FireworkEffect.Type.BURST;
            }).withColor(all.get(0)).withFade(all.get(all.size() - 1)).trail(how == Burst.BIG).flicker(how != Burst.STAR).build();
            w.spawn(location(w, at), Firework.class, f -> {
                WorldEntities.tag(f, game, null);
                f.setPersistent(false);
                FireworkMeta meta = f.getFireworkMeta();
                meta.addEffect(effect);
                meta.setPower(0);
                f.setFireworkMeta(meta);
            }).detonate();
        } catch (RuntimeException | LinkageError ignored) {
            // decoration
        }
    }

    @Override
    public void crumbs(Spot at, Material material, int count) {
        World w = world();
        try {
            if (w != null) {
                w.spawnParticle(Particle.ITEM, at.x(), at.y(), at.z(), count, 0.12, 0.08, 0.12, 0.04, new ItemStack(material));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // decoration
        }
    }

    // ---- the castle's own blocks ---------------------------------------------------------------------------------------------------------

    @Override
    public void lid(Cell at, boolean open) {
        if (block(at) instanceof Lidded l) {
            if (open) {
                l.open();
                lids.add(at);
            } else {
                l.close();
                lids.remove(at);
            }
        }
    }

    @Override
    public void wobble(Cell at) {
        if (block(at) instanceof DecoratedPot pot) {
            pot.startWobble(DecoratedPot.WobbleStyle.POSITIVE);
        }
    }

    @Override
    public void ring(Cell at) {
        if (block(at) instanceof Bell bell) {
            bell.ring();
        }
    }

    @Override
    public void lidsDown() {
        for (Cell at : List.copyOf(lids)) {
            lid(at, false);
        }
        lids.clear(); // a chunk that is gone took its lid's place with it
    }

    /** What stands there, when it is loaded and more than a plain block. */
    private TileState block(Cell at) {
        World w = world();
        return w != null && w.isChunkLoaded(at.x() >> 4, at.z() >> 4)
                && w.getBlockAt(at.x(), at.y(), at.z()).getState(false) instanceof TileState t ? t : null;
    }
}
