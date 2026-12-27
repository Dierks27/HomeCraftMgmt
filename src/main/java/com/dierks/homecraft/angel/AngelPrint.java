package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.pack.AngelArt;
import com.dierks.homecraft.pack.DressArt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * An angel's print in the world, or the heart between two: the pack's picture lying on the snow for whoever draws it, and
 * five thin slabs of ice in the shape of an angel (or two, of pink glass, for a heart) for whoever doesn't. Never saved.
 */
final class AngelPrint {

    /** A hair over the snow, so that the two don't fight for the same place. */
    static final double OVER = 0.012;
    /** A heart lies a hair higher still: it and a wing never flicker into each other. */
    private static final double HEART_OVER = 0.02;
    /** One slab of the plain one: right and up from the middle, how wide and long, and how far it is turned (radians). */
    private record Slab(double right, double up, double wide, double tall, double turn) {
    }

    private static final Slab[] ANGEL = {new Slab(0, 0.62, 0.42, 0.42, 0), new Slab(0, -0.05, 0.4, 0.95, 0),
            new Slab(0.56, 0.24, 0.8, 0.5, 0.35), new Slab(-0.56, 0.24, 0.8, 0.5, -0.35), new Slab(0, -0.74, 0.95, 0.42, 0)};
    private static final Slab[] LOVE = {new Slab(0.055, 0, 0.13, 0.26, -0.785), new Slab(-0.055, 0, 0.13, 0.26, 0.785)};

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    final Spot spot;
    private final World world;
    private final boolean heart;
    private ItemDisplay picture;
    private final List<BlockDisplay> slabs = new ArrayList<>();
    private String model;
    /** Who is shown it, and whether as the picture. */
    private final Map<UUID, Boolean> shown = new HashMap<>();

    AngelPrint(Plugin plugin, World world, Spot spot, String model, Consumer<Entity> tag) {
        this.plugin = plugin;
        this.world = world;
        this.spot = spot;
        this.model = model;
        this.heart = model.equals(AngelArt.HEART);
        this.tag = tag;
    }

    private Location at() {
        return new Location(world, spot.x(), spot.y() + (heart ? HEART_OVER : OVER), spot.z(), spot.yaw(), 0);
    }

    private static ItemStack item(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
        return it;
    }

    /** Whether it is (still) in the world. */
    boolean up() {
        return picture != null && picture.isValid();
    }

    void raise() {
        remove();
        float k = (float) (spot.size() * (heart ? AngelArt.HEART_WIDE : AngelArt.WIDE));
        picture = world.spawn(at(), ItemDisplay.class, d -> {
            tag.accept(d);
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setItemStack(item(model));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(k, k, k), new Quaternionf()));
            d.setViewRange((float) Math.max(1, spot.size()));
        });
    }

    /** It is another picture now (a stage further, or snowed on). */
    void model(String now) {
        if (!now.equals(model)) {
            model = now;
            if (up()) {
                picture.setItemStack(item(now));
            }
        }
    }

    /** @param draws whether they have the pack */
    void show(Player viewer, boolean draws) {
        Boolean was = shown.put(viewer.getUniqueId(), draws);
        if (was != null && was == draws) {
            return;
        }
        if (!draws && slabs.isEmpty()) {
            plain();
        }
        if (draws) {
            viewer.showEntity(plugin, picture);
            slabs.forEach(s -> viewer.hideEntity(plugin, s));
        } else {
            viewer.hideEntity(plugin, picture);
            slabs.forEach(s -> viewer.showEntity(plugin, s));
        }
    }

    /** They are gone; the plain slabs go too when nobody is left who sees those. */
    void forget(UUID viewer) {
        shown.remove(viewer);
        if (!slabs.isEmpty() && !shown.containsValue(false)) {
            slabs.forEach(Entity::remove);
            slabs.clear();
        }
    }

    private void plain() {
        float k = (float) spot.size();
        for (Slab s : heart ? LOVE : ANGEL) {
            slabs.add(world.spawn(at(), BlockDisplay.class, d -> {
                tag.accept(d);
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setBlock((heart ? Material.PINK_STAINED_GLASS : Material.PACKED_ICE).createBlockData());
                Quaternionf turn = new Quaternionf().rotateY((float) s.turn());
                Vector3f corner = turn.transform(new Vector3f((float) -s.wide() / 2 * k, 0, (float) -s.tall() / 2 * k));
                d.setTransformation(new Transformation(
                        new Vector3f((float) -s.right() * k + corner.x, 0, (float) s.up() * k + corner.z), turn,
                        new Vector3f((float) s.wide() * k, 0.03f, (float) s.tall() * k), new Quaternionf()));
            }));
        }
    }

    void remove() {
        if (picture != null) {
            picture.remove();
            picture = null;
        }
        slabs.forEach(Entity::remove);
        slabs.clear();
        shown.clear();
    }
}
