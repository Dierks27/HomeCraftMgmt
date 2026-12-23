package com.dierks.homecraft.dressup;

import com.dierks.homecraft.pack.DressArt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The wings on a figure in a mirror. The game's own wings stand as far out behind a back as they are long, further than
 * the case is deep; so the figure wears none ({@link DressItems#wingless}), and these are at its back instead: the wings'
 * own picture, spread flat, turning with the body and folding a little as it turns ({@link MirrorRoom#wing}), and beating
 * softly now and then. Only for players who draw the pack, like the wings themselves.
 */
final class MirrorWings {

    /** How long a change of theirs takes (ticks), and how often they beat (updates). */
    private static final int SOFT = 4;
    private static final int BEAT = 24;

    private final ItemDisplay body;
    private final Set<UUID> shownTo = new HashSet<>();
    private String piece;
    private float yaw = Float.NaN;
    private float wide = -1;
    private int n;

    /** @param at where the figure stands */
    MirrorWings(Location at) {
        body = at.getWorld().spawn(at, ItemDisplay.class, d -> {
            MirrorFrame.tag(d, "wings");
            d.setVisibleByDefault(false);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setTeleportDuration(2);
            d.setBrightness(new Display.Brightness(12, 15)); // they shimmer, also in a room that is a little dark
        });
    }

    boolean valid() {
        return body.isValid();
    }

    boolean is(Entity e) {
        return body.equals(e);
    }

    void remove() {
        body.remove();
        shownTo.clear();
    }

    /** Whether there are any. */
    boolean worn() {
        return piece != null;
    }

    /** The wings' id, or null for none. */
    void wear(String wings) {
        if (!Objects.equals(piece, wings)) {
            piece = wings;
            body.setItemStack(wings == null ? new ItemStack(Material.AIR) : MirrorCase.model(DressArt.modelId(wings)));
        }
    }

    /** Whether {@code viewer} sees them. */
    void show(Plugin plugin, Player viewer, boolean sees) {
        if (sees && shownTo.add(viewer.getUniqueId())) {
            viewer.showEntity(plugin, body);
        } else if (!sees && shownTo.remove(viewer.getUniqueId())) {
            viewer.hideEntity(plugin, body);
        }
    }

    void forget(UUID id) {
        shownTo.remove(id);
    }

    /**
     * They go with the figure: every other tick, whether it moved or not.
     *
     * @param feet   where it stands
     * @param points where its body points (yaw)
     * @param front  the way the mirror looks (yaw)
     * @param scale  how big the figure is
     */
    void follow(Location feet, float points, float front, double scale) {
        if (piece == null || !valid()) {
            return;
        }
        double a = Math.toRadians(points);
        Location at = feet.clone().add(Math.sin(a) * MirrorRoom.WING_BACK, MirrorRoom.PX * 17.5 * scale,
                -Math.cos(a) * MirrorRoom.WING_BACK);
        at.setYaw(points);
        at.setPitch(0);
        if (yaw != points || body.getLocation().distanceSquared(at) > 1e-6) {
            yaw = points;
            body.teleport(at);
        }
        n++;
        boolean beat = n % BEAT < 2 || n % BEAT > 3 && n % BEAT < 6; // twice, then a rest
        float w = (float) (2 * MirrorRoom.wing(MirrorPlace.wrap(points - front)) * (beat ? 0.84 : 1)
                * Math.min(1, scale / MirrorRoom.SCALE));
        if (Math.abs(w - wide) > 0.01) {
            wide = w;
            float high = (float) (2 * MirrorRoom.WING * Math.min(1, scale / MirrorRoom.SCALE));
            body.setInterpolationDelay(0);
            body.setInterpolationDuration(SOFT);
            body.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(w, high, (float) (2 * MirrorRoom.WING_THICK * 16)), new Quaternionf()));
        }
    }
}
