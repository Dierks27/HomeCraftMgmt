package com.dierks.homecraft.people;

import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.profile.PlayerTextures;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.logging.Logger;

/**
 * Puts HCM's own people ({@link People}) on the figures that stand for them, for whoever is drawn the pack.
 *
 * <p><b>Two looks of one figure.</b> The mannequin itself is always dressed as somebody without the pack must see it: a skin
 * every client has, dyed leather, vanilla things. A client without HCM's textures (Bedrock through Geyser, a pack turned down)
 * would draw the purple-black missing picture for a painted skin, so it is never told of one. A viewer who loaded the pack
 * is sent, for that figure alone and a tick or two after it comes in sight: the painted skin ({@link SkinPacket}), what is on
 * the head and the clothes (equipment packets, as the Wardrobe's), and is shown what rides on the body, an item display
 * nobody else sees. Somebody whose pack is still loading is looked at again every second, and so is somebody who has the look:
 * if they are not drawn the pack any more, they are told the plain figure again. The server's own figure is never changed by it.
 *
 * <p><b>What a figure's owner does:</b> {@link #wear} once it stands, {@link #again} after changing its profile or its
 * equipment (the server's own news of that goes to everybody and undoes the look), {@link #off} when it is taken down. Walks,
 * waves, bows, sizes and names stay the owner's. Blinking is in the pack: nothing is sent for it.
 *
 * <p>Main thread only (but for one packet after a tap). If the server is not as {@link SkinPacket} expects, that is said once and everybody keeps the look
 * without the pack.
 */
public final class PeopleLooks implements Listener {

    /** Ticks from a figure's coming in sight, or its change, until the look is sent: the server's own news goes out first. */
    static final int SOON = 2;
    /** From a tap until the skin is told again (ms): the server's own news of the figure goes out right after the event. */
    private static final long AFTER_TAP_MS = 2;
    /** Ticks until somebody who isn't drawn the pack is looked at again: it may still be loading. */
    static final int LATER = 20;
    /** One of the player model's pixels, in blocks, on a figure of the usual size. */
    static final float PIXEL = 0.9375f / 16;
    /** How high a standing figure's box is, where its riders are carried. */
    static final double TALL = 1.8;

    private static final class Figure {
        final Mannequin body;
        final Person who;
        ItemDisplay rides;
        /** Who is sent the look in how many ticks. */
        final Map<UUID, Integer> soon = new HashMap<>();
        /** Who has been sent it. */
        final Set<UUID> sent = new HashSet<>();
        /** Who sees something else in its place for a moment ({@link PeopleLooks#away}). */
        final Set<UUID> away = new HashSet<>();

        Figure(Mannequin body, Person who) {
            this.body = body;
            this.who = who;
        }
    }

    private final Plugin plugin;
    private final Logger log;
    private final Predicate<Player> draws;
    private final Map<UUID, Figure> figures = new HashMap<>();
    private final Map<String, SkinPacket> skins = new HashMap<>();
    private boolean broken;
    /** How often sending went wrong: once may be somebody just leaving, {@link #ENOUGH} times is a server that is different. */
    private int wrong;
    private static final int ENOUGH = 5;
    private int ticks;

    /** @param draws whether a player is drawn HCM's pack */
    public PeopleLooks(Plugin plugin, Predicate<Player> draws) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        this.draws = draws;
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    /**
     * {@code body} is {@code who} from now on, to everybody drawn the pack.
     *
     * @param tag marks what rides on it as its game's, before it is in the world
     */
    public void wear(Mannequin body, Person who, Consumer<Entity> tag) {
        off(body.getUniqueId());
        Figure f = new Figure(body, who);
        figures.put(body.getUniqueId(), f);
        if (who.body()) {
            f.rides = body.getWorld().spawn(body.getLocation(), ItemDisplay.class, d -> {
                tag.accept(d);
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemStack(item(who.bodyModel(), null, null));
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(1);
                d.setTransformation(place(size(body)));
            });
            if (!body.addPassenger(f.rides)) {
                f.rides.remove();
                f.rides = null;
            }
        }
        again(body.getUniqueId());
    }

    /** The figure's profile or equipment was changed, or its size: everybody is sent the look anew. */
    public void again(UUID body) {
        Figure f = figures.get(body);
        if (f == null) {
            return;
        }
        for (Player p : f.body.getTrackedBy()) {
            f.soon.put(p.getUniqueId(), SOON);
        }
    }

    /** The figure is taken down (or is itself again): what rides on it goes with it. */
    public void off(UUID body) {
        Figure f = figures.remove(body);
        if (f != null && f.rides != null) {
            f.rides.remove();
        }
    }

    /** Who the figure is, or null when it is nobody of ours. */
    public Person who(UUID body) {
        Figure f = figures.get(body);
        return f == null ? null : f.who;
    }

    /**
     * For this viewer another figure stands in this one's place for a moment (an emote's, {@code emote.EmoteAct}): what rides on
     * the body goes, and nothing is told about it until {@link #back}. The figure's own clothes are the caller's to take off.
     */
    public void away(Player viewer, UUID body) {
        Figure f = figures.get(body);
        if (f != null) {
            f.away.add(viewer.getUniqueId());
            if (f.rides != null) {
                viewer.hideEntity(plugin, f.rides);
            }
        }
    }

    /** It stands there itself again: this viewer is told its look at once, in the same tick. */
    public void back(Player viewer, UUID body) {
        Figure f = figures.get(body);
        if (f == null || !f.away.remove(viewer.getUniqueId())) {
            return;
        }
        int again = broken || !f.body.isTrackedBy(viewer) ? 0 : draws.test(viewer) ? send(viewer, f) : LATER;
        if (again > 0) {
            f.soon.put(viewer.getUniqueId(), again);
        } else {
            f.soon.remove(viewer.getUniqueId());
        }
    }

    /** Whether this server lets us show one viewer another skin; if not, the figures are only what they are for everybody. */
    public boolean works() {
        return !broken;
    }

    /** Whether it is somebody of ours. */
    public boolean has(UUID body) {
        return figures.containsKey(body);
    }

    /** When the plugin stops. */
    public void stop() {
        for (UUID id : Set.copyOf(figures.keySet())) {
            off(id);
        }
    }

    /** Somebody sees the figure for the first time, or again: they see it as it is for all, and in a moment as it is meant. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent event) {
        Figure f = figures.get(event.getEntity().getUniqueId());
        if (f != null) {
            f.sent.remove(event.getPlayer().getUniqueId());
            f.soon.put(event.getPlayer().getUniqueId(), SOON);
            if (f.rides != null) { // a client that sees somebody anew turns their body to where they look: what hangs on it too
                f.body.setBodyYaw(f.body.getYaw());
            }
        }
    }

    /**
     * Somebody taps the figure. The games' guard cancels every touch, and to whoever's touch was cancelled the server tells
     * all it knows of the figure again, the skin for all as well: Santa would show another face until he comes in sight again.
     * That news goes out right after this event, so the painted skin follows it by a hair, long before the next picture.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTap(PlayerInteractEntityEvent event) {
        tapped(event.getPlayer(), event.getRightClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTap(PlayerInteractAtEntityEvent event) {
        tapped(event.getPlayer(), event.getRightClicked());
    }

    private void tapped(Player player, Entity what) {
        Figure f = figures.get(what.getUniqueId());
        SkinPacket skin = f == null ? null : skins.get(f.who.id());
        if (skin == null || broken || f.soon.containsKey(player.getUniqueId()) || f.away.contains(player.getUniqueId())
                || !draws.test(player)) {
            return;
        }
        int id = f.body.getEntityId();
        Bukkit.getAsyncScheduler().runDelayed(plugin, t -> {
            try {
                skin.send(player, id);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                // the look is sent once more below
            }
        }, AFTER_TAP_MS, TimeUnit.MILLISECONDS);
        f.soon.put(player.getUniqueId(), SOON);
    }

    private void tick() {
        boolean look = ++ticks % LATER == 0;
        Map<UUID, Boolean> drawn = new HashMap<>(); // asked once for each player, not once for each figure
        for (var it = figures.values().iterator(); it.hasNext(); ) {
            Figure f = it.next();
            if (!f.body.isValid()) {
                if (f.rides != null) {
                    f.rides.remove();
                }
                it.remove();
                continue;
            }
            if (f.rides != null) {
                f.rides.setRotation(f.body.getBodyYaw(), 0); // it hangs from the body, which turns more slowly than the head
            }
            if (look && !broken && !f.sent.isEmpty()) {
                for (UUID id : Set.copyOf(f.sent)) {
                    Player p = Bukkit.getPlayer(id);
                    if (p == null || !f.body.isTrackedBy(p)) {
                        f.sent.remove(id);
                        f.away.remove(id);
                    } else if (f.away.contains(id)) {
                        continue; // it isn't seen now
                    } else if (!drawn.computeIfAbsent(id, k -> draws.test(p))) { // the pack is gone, or being loaded anew
                        f.sent.remove(id);
                        plain(p, f);
                        f.soon.put(id, LATER);
                    }
                }
            }
            due(f.soon, id -> {
                Player p = Bukkit.getPlayer(id);
                if (broken || p == null || !f.body.isTrackedBy(p)) {
                    return 0;
                }
                if (f.away.contains(id)) {
                    return 1; // when it is back
                }
                return draws.test(p) ? send(p, f) : LATER;
            });
        }
    }

    /**
     * One tick for everybody who waits: whoever's time has come is told to {@code then}, which answers in how many ticks they
     * are to be asked again, 0 for never.
     */
    static void due(Map<UUID, Integer> soon, ToIntFunction<UUID> then) {
        for (var it = soon.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            int left = e.getValue() > 1 ? e.getValue() - 1 : then.applyAsInt(e.getKey());
            if (left > 0) {
                e.setValue(left);
            } else {
                it.remove();
            }
        }
    }

    /** @return in how many ticks to try again, 0 when it is done */
    private int send(Player viewer, Figure f) {
        try {
            SkinPacket skin = skins.get(f.who.id());
            if (skin == null) {
                skin = new SkinPacket(f.body, profile(f.who));
                skins.put(f.who.id(), skin);
            }
            skin.send(viewer, f.body.getEntityId());
            viewer.sendEquipmentChange(f.body, worn(f));
            if (f.rides != null) {
                viewer.showEntity(plugin, f.rides);
            }
            f.sent.add(viewer.getUniqueId());
            wrong = 0;
            return 0;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (++wrong < ENOUGH && skins.containsKey(f.who.id())) {
                return LATER; // the packet can be made: this one didn't get through
            }
            broken = true;
            log.warning("People: this server can't show a painted skin to one viewer (" + e + "): Santa, Lady Thimble and the"
                    + " others keep their plain look");
            return 0;
        }
    }

    /** The figure as everybody without the pack sees it, to one who had the look. */
    private void plain(Player viewer, Figure f) {
        try {
            new SkinPacket(f.body, f.body.getProfile()).send(viewer, f.body.getEntityId());
            Map<EquipmentSlot, ItemStack> own = new EnumMap<>(EquipmentSlot.class);
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
                    EquipmentSlot.HAND, EquipmentSlot.OFF_HAND}) {
                own.put(s, f.body.getEquipment().getItem(s));
            }
            viewer.sendEquipmentChange(f.body, own);
            if (f.rides != null) {
                viewer.hideEntity(plugin, f.rides);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            log.fine("People: " + viewer.getName() + " keeps the look of " + f.who.id() + " until they come by again (" + e + ")");
        }
    }

    // ---- what they have on -----------------------------------------------------------------------------------------------

    private static ResolvableProfile profile(Person who) {
        return ResolvableProfile.resolvableProfile().skinPatch(p -> p.body(Key.key("hcm", who.skin()))
                .model(who.slim() ? PlayerTextures.SkinModel.SLIM : PlayerTextures.SkinModel.CLASSIC)).build();
    }

    /**
     * What a viewer with the pack is told the figure wears: nothing but this, except what it holds and the wings it flies with.
     * Nothing at all while it is invisible: the game would draw hair and clothes in the air.
     */
    private static Map<EquipmentSlot, ItemStack> worn(Figure f) {
        Person who = f.who;
        Map<EquipmentSlot, ItemStack> out = new EnumMap<>(EquipmentSlot.class);
        if (f.body.isInvisible()) {
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                out.put(s, new ItemStack(Material.AIR));
            }
            return out;
        }
        out.put(EquipmentSlot.HEAD, who.head() ? item(who.headModel(), null, null) : new ItemStack(Material.AIR));
        out.put(EquipmentSlot.CHEST, clothes(EquipmentSlot.CHEST, who.chest()));
        out.put(EquipmentSlot.LEGS, clothes(EquipmentSlot.LEGS, who.legs()));
        out.put(EquipmentSlot.FEET, clothes(EquipmentSlot.FEET, who.feet()));
        ItemStack wings = f.body.getEquipment().getChestplate();
        if (wings != null && wings.getType() == Material.ELYTRA) {
            out.put(EquipmentSlot.CHEST, wings);
        }
        if (who.hand()) {
            out.put(EquipmentSlot.HAND, item(who.handModel(), null, null));
            out.put(EquipmentSlot.OFF_HAND, who.both() ? item(who.handModel(), null, null) : new ItemStack(Material.AIR));
        }
        return out;
    }

    private static ItemStack clothes(EquipmentSlot slot, String asset) {
        return asset == null ? new ItemStack(Material.AIR) : item(null, slot, asset);
    }

    private static ItemStack item(String model, EquipmentSlot slot, String asset) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.editMeta(m -> m.itemName(Text.of("&f")));
        if (model != null) {
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
        }
        if (asset != null) {
            it.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(slot).assetId(Key.key(DressArt.modelId(asset)))
                    .build());
        }
        it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes().build());
        return it;
    }

    private static double size(Mannequin body) {
        AttributeInstance scale = body.getAttribute(Attribute.SCALE);
        return scale == null ? 1 : scale.getValue();
    }

    /**
     * How the model that rides on a figure lies: its measures are the player model's pixels from the ground, its own middle
     * eight of them up, and it is carried at the top of the figure's box. (That is reckoned, not asked: a figure just made
     * bigger says its old height until its next tick.)
     */
    static Transformation place(double size) {
        float k = (float) (size * PIXEL * 16);
        return new Transformation(new Vector3f(0, (float) (size * (8 * PIXEL - TALL)), 0), new Quaternionf(),
                new Vector3f(k, k, k), new Quaternionf());
    }
}
