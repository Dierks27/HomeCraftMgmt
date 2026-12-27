package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.SkinTints.Clothes;
import com.dierks.homecraft.angel.SkinTints.Outer;
import com.dierks.homecraft.angel.SkinTints.Picture;
import com.dierks.homecraft.angel.SkinTints.Skin;
import com.dierks.homecraft.dressup.Worn;
import com.dierks.homecraft.pack.AngelArt;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.util.LookName;
import com.destroystokyo.paper.ClientOption;
import com.destroystokyo.paper.SkinParts;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Whoever lies in the snow, as everybody sees them for these five seconds: a figure like them, with arms and legs that sweep.
 *
 * <p><b>With the pack</b> it is made of item displays, a limb each, in the colours of their own skin and of what they have on
 * ({@link SkinTints}), with the Wardrobe's own skirt, wings and crown. All of them stand where the feet are; the figure is
 * laid down by the displays' own pitch, and an arm or a leg turns at its joint. (The game's own figure can lie, but its
 * arms are stiff then.)
 *
 * <p><b>Without the pack, or while the skin isn't known,</b> it is a mannequin that lies there asleep.
 *
 * <p>Nobody is shown anything until {@link #show}; nothing of it is ever saved.
 */
final class AngelFigure {

    /** One of a player's pixels, in blocks. */
    private static final float PX = 0.9375f / 16;

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final Player who;
    private final float size;
    /** Empty while the skin isn't known. */
    private final Map<String, ItemDisplay> parts = new LinkedHashMap<>();
    private final Map<String, Transformation> last = new HashMap<>();
    /** What the head piece is scaled by, and how high it sits (pixels). */
    private float headScale = 0.625f;
    private double headUp = 28;
    private Mannequin plain;
    /** Who sees that one, and whether they have the pack. */
    private final Map<UUID, Boolean> watch = new HashMap<>();
    private final Function<Boolean, Map<EquipmentSlot, ItemStack>> worn;
    private Location at;
    private float sleepYaw;
    private boolean down;

    /**
     * @param feet where they stand, looking the way they do
     * @param skin their skin, or null when it isn't known
     * @param worn what they have on, as somebody with (or without) the pack sees it
     * @param tag  marks what is put into the world
     */
    AngelFigure(Plugin plugin, Player who, Location feet, double size, Skin skin, Worn wearing,
                Function<Boolean, Map<EquipmentSlot, ItemStack>> worn, Consumer<Entity> tag) {
        this.plugin = plugin;
        this.who = who;
        this.size = (float) size;
        this.worn = worn;
        this.tag = tag;
        this.at = feet.clone();
        at.setPitch(0);
        if (skin != null) {
            Outer o = outer(who);
            Clothes c = new Clothes(picture(wearing.chest()), picture(wearing.legs()), picture(wearing.feet()));
            limb("head", Limb.HEAD, SkinTints.head(skin, o));
            limb("body", Limb.BODY, SkinTints.body(skin, o, c));
            limb("armR", SkinTints.arm(true, skin.slim()), SkinTints.arm(skin, o, c, true));
            limb("armL", SkinTints.arm(false, skin.slim()), SkinTints.arm(skin, o, c, false));
            limb("legR", Limb.LEG, SkinTints.leg(skin, o, c, true));
            limb("legL", Limb.LEG, SkinTints.leg(skin, o, c, false));
            if (wearing.skirt() != null) {
                part("skirt", item(wearing.skirt()), ItemDisplay.ItemDisplayTransform.NONE);
                part("spread", item(AngelArt.spread(wearing.skirt())), ItemDisplay.ItemDisplayTransform.NONE);
                part("waist", item(wearing.skirt() + "_waist"), ItemDisplay.ItemDisplayTransform.NONE);
            }
            if (wearing.wings() != null) {
                part("wings", item(wearing.wings()), ItemDisplay.ItemDisplayTransform.NONE);
            }
            if (wearing.head() != null) {
                head(wearing.head());
            }
        }
        pose(0.05, 0.02, 0);
    }

    private static Picture picture(DressArt.Sheet s) {
        return s == null ? null : new Picture(s.px(), s.w(), s.h());
    }

    /** Which parts of their skin's second layer they show. */
    private static Outer outer(Player p) {
        try {
            SkinParts s = p.getClientOption(ClientOption.SKIN_PARTS);
            return new Outer(s.hasHatsEnabled(), s.hasJacketEnabled(), s.hasRightSleeveEnabled(), s.hasLeftSleeveEnabled(),
                    s.hasRightPantsEnabled(), s.hasLeftPantsEnabled());
        } catch (RuntimeException e) {
            return Outer.ALL;
        }
    }

    private void head(ItemStack it) {
        String type = it.getType().name();
        if (type.endsWith("_HEAD") || type.endsWith("_SKULL")) { // a hat that is a head sits round theirs, a little bigger
            headScale = 1.1875f;
            headUp = 28;
        }
        part("crown", it, ItemDisplay.ItemDisplayTransform.HEAD);
    }

    private static ItemStack item(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
        return it;
    }

    private void limb(String name, Limb l, int[] tints) {
        ItemStack it = item(l.model());
        List<Color> colours = new ArrayList<>(tints.length);
        for (int c : tints) {
            colours.add(Color.fromRGB(c));
        }
        it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addColors(colours).build());
        part(name, it, ItemDisplay.ItemDisplayTransform.NONE);
    }

    private void part(String name, ItemStack it, ItemDisplay.ItemDisplayTransform how) {
        parts.put(name, at.getWorld().spawn(at, ItemDisplay.class, d -> {
            tag.accept(d);
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setItemStack(it);
            d.setItemDisplayTransform(how);
        }));
    }

    /** Whether it is drawn in their own skin for whoever has the pack. */
    boolean own() {
        return !parts.isEmpty();
    }

    // ---- who sees it ---------------------------------------------------------------------------------------------------

    /** @param draws whether they have the pack */
    void show(Player viewer, boolean draws) {
        if (draws && own()) {
            parts.values().forEach(d -> viewer.showEntity(plugin, d));
            return;
        }
        if (plain == null || !plain.isValid()) {
            plain = mannequin();
        }
        watch.put(viewer.getUniqueId(), draws);
        showPlain(viewer, draws);
    }

    private void showPlain(Player viewer, boolean draws) {
        viewer.showEntity(plugin, plain);
        if (draws) { // no skin to paint with: at least in their crown and dress
            viewer.sendEquipmentChange(plain, worn.apply(true));
        }
    }

    void hide(Player viewer) {
        parts.values().forEach(d -> viewer.hideEntity(plugin, d));
        if (watch.remove(viewer.getUniqueId()) != null && plain != null) {
            viewer.hideEntity(plugin, plain);
        }
    }

    private Mannequin mannequin() {
        return at.getWorld().spawn(asleep(), Mannequin.class, m -> {
            tag.accept(m);
            m.setPersistent(false);
            m.setVisibleByDefault(false);
            m.setInvulnerable(true);
            m.setImmovable(true);
            m.setGravity(false);
            m.setSilent(true);
            m.setCollidable(false);
            m.setCanPickupItems(false);
            m.setDescription(Component.empty());
            LookName.give(m, "&f" + who.getName());
            try {
                m.setProfile(ResolvableProfile.resolvableProfile(who.getPlayerProfile()));
                m.setSkinParts(who.getClientOption(ClientOption.SKIN_PARTS));
            } catch (RuntimeException e) {
                // no skin to be had: the plain figure in their clothes
            }
            AttributeInstance scale = m.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(size);
            }
            worn.apply(false).forEach((slot, it) -> m.getEquipment().setItem(slot, it, true));
            m.setPose(down ? Pose.SLEEPING : Pose.STANDING, true);
        });
    }

    // ---- how it lies ---------------------------------------------------------------------------------------------------

    /** A sleeper lies from its feet along its body's right hand side, half in the ground. */
    private Location asleep() {
        Location l = at.clone();
        l.setPitch(0);
        if (down) {
            l.setYaw(sleepYaw);
            l.add(0, 2 * PX * size, 0);
        }
        return l;
    }

    /**
     * Put its feet somewhere, turned and laid down, in so many ticks.
     *
     * @param head the way its head points when it lies (a yaw)
     */
    void move(Location to, float yaw, float pitch, float head, int ticks) {
        at = to.clone();
        at.setYaw(yaw);
        at.setPitch(pitch);
        for (ItemDisplay d : parts.values()) {
            d.setTeleportDuration(ticks);
            d.teleport(at);
        }
        sleepYaw = 90 - head;
        if (plain != null && plain.isValid()) {
            if (plain.getPose() != (down ? Pose.SLEEPING : Pose.STANDING)) {
                // a new one: a client turns the body of one it knows after its head, slowly, and it would lie askew
                plain.remove();
                plain = mannequin();
                watch.forEach((id, draws) -> {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) {
                        showPlain(p, draws);
                    }
                });
            } else {
                plain.teleport(asleep());
            }
        }
    }

    /** Whether it lies in the snow: its skirt and its wings are flat under it then. */
    void down(boolean lies) {
        down = lies;
    }

    /**
     * Its arms and legs.
     *
     * @param arm how far an arm is out from the side, and {@code leg} a leg (radians)
     */
    void pose(double arm, double leg, int ticks) {
        put("head", 0, 24, 0, 0, 1, 1, 1, ticks);
        put("body", 0, 24, 0, 0, 1, 1, 1, ticks);
        put("armR", 5, 22, 0.06, arm, 1, 1, 1, ticks);
        put("armL", -5, 22, 0.06, -arm, 1, 1, 1, ticks);
        put("legR", 2, 12, 0.03, leg, 1, 1, 1, ticks);
        put("legL", -2, 12, 0.06, -leg, 1, 1, 1, ticks);
        double wide = 1 + leg * 0.9;
        // lying, a flat one is spread over it: the round one's sides are in the dark then, as the game lights them
        put("skirt", 0, 14, down ? -0.4 : 0, 0, down ? wide * 0.85 : wide, 1, down ? 0.2 : 1, ticks);
        double flat = down ? 1 : 0;
        put("spread", 0, 12.8, down ? -2.7 : 0, 0, wide * flat, flat, flat, ticks);
        put("waist", 0, 14, 0, 0, 1, 1, 1, ticks);
        // lying, her wings open and close a little with her arms, and leave the angel's own to be seen round them
        put("wings", 0, 17.5, down ? -0.6 : 3, 0, down ? 1.2 + 0.2 * arm : 2, down ? 1.55 : 2, down ? 0.4 : 1, ticks);
        put("crown", 0, headUp, 0, 0, headScale, headScale, headScale, ticks);
    }

    /**
     * One part: {@code x} to their own right, {@code y} up, {@code z} to the back, in pixels, and how far it is turned
     * outwards. A part that stays as it is isn't touched: the client would play its last move again.
     */
    private void put(String name, double x, double y, double z, double turn, double sx, double sy, double sz, int ticks) {
        ItemDisplay d = parts.get(name);
        if (d == null) {
            return;
        }
        float k = PX * size;
        Transformation t = new Transformation(new Vector3f((float) -x * k, (float) y * k, (float) -z * k),
                new Quaternionf().rotateZ((float) -turn),
                new Vector3f((float) sx * 16 * k, (float) sy * 16 * k, (float) sz * 16 * k), new Quaternionf());
        if (t.equals(last.put(name, t))) {
            return;
        }
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(t);
    }

    void remove() {
        parts.values().forEach(Entity::remove);
        parts.clear();
        if (plain != null) {
            plain.remove();
        }
    }
}
