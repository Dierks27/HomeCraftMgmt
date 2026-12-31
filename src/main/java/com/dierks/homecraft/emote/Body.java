package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.Pose.Joint;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.emote.Pose.Place;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A figure of somebody, a display for each part of the body; or only their two arms, which hang before their own eyes. Nobody
 * is shown it until {@link #show}; nothing of it is ever saved.
 *
 * <p>A display is lit by the block it is in, and the feet of somebody on a chair are in the chair: so all of them stand a
 * good way over the feet, and every part is drawn that much lower.
 */
final class Body {

    /** One of a player's pixels, in blocks. */
    static final float PX = 0.9375f / 16;
    /** The displays stand so high over the feet, at the usual size (blocks). */
    private static final double UP = 1.4;

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final boolean slim;
    private final float size;
    private final boolean arms;
    private final float up;
    private final float crown;
    private final Map<Face, ItemStack> faces;
    private Face face = Face.OWN;
    private final Map<String, ItemDisplay> parts = new LinkedHashMap<>();
    private final Map<String, Transformation> last = new HashMap<>();
    /** How each part begins: a client that is shown one in the tick it was made is told only that. */
    private Map<String, Transformation> first;
    private Location at;

    /**
     * @param at    where the feet are and which way the body looks; for the arms, where the eyes are
     * @param arms  only the arms
     * @param begin how it stands at first
     * @param tag   marks what is put into the world
     */
    Body(Plugin plugin, Location at, Look look, double size, boolean arms, Pose begin, Consumer<Entity> tag) {
        this.plugin = plugin;
        this.tag = tag;
        this.slim = look.slim();
        this.size = (float) size;
        this.arms = arms;
        this.up = arms ? 0 : (float) lift(at, size);
        this.crown = look.helmet() ? 1.1875f : 0.625f;
        this.faces = look.faces();
        this.at = stand(at);
        this.first = places(begin);
        (arms ? look.arms() : look.parts()).forEach((part, it) -> {
            part(part.name(), it, ItemDisplay.ItemDisplayTransform.NONE);
        });
        if (!arms) {
            if (look.skirt() != null) {
                part("skirt", Look.item(look.skirt()), ItemDisplay.ItemDisplayTransform.NONE);
                part("waist", Look.item(look.skirt() + "_waist"), ItemDisplay.ItemDisplayTransform.NONE);
            }
            if (look.wings() != null) {
                part("wings", Look.item(look.wings()), ItemDisplay.ItemDisplayTransform.NONE);
            }
            if (look.crown() != null) {
                part("crown", look.crown(), ItemDisplay.ItemDisplayTransform.HEAD);
            }
            parts.get(Part.BODY.name()).setShadowRadius(0.5f * this.size);
        }
        first = null;
    }

    private static double lift(Location feet, double size) {
        double up = UP * size;
        return feet.clone().add(0, up, 0).getBlock().getType().isOccluding() ? Math.min(up, 0.9) : up;
    }

    private Location stand(Location feet) {
        Location l = feet.clone().add(0, up, 0);
        l.setPitch(0);
        if (arms) {
            l.setYaw(0);
        }
        return l;
    }

    private void part(String name, ItemStack it, ItemDisplay.ItemDisplayTransform how) {
        parts.put(name, at.getWorld().spawn(at, ItemDisplay.class, d -> {
            tag.accept(d);
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setItemStack(it);
            d.setItemDisplayTransform(how);
            if (arms) {
                d.setBillboard(Display.Billboard.CENTER); // the picture's own right, up and depth, wherever they look
            }
            Transformation t = first.get(name);
            if (t != null) {
                d.setTransformation(t);
                last.put(name, t);
            }
        }));
    }

    void show(Player viewer) {
        parts.values().forEach(d -> viewer.showEntity(plugin, d));
    }

    void hide(Player viewer) {
        parts.values().forEach(d -> viewer.hideEntity(plugin, d));
    }

    /** The eyes the arms hang before are higher or lower now. */
    void eyes(Location now) {
        if (Math.abs(now.getY() - at.getY()) > 0.01) {
            move(now, 1);
        }
    }

    /** Its feet are somewhere else, and it looks another way, in so many ticks. */
    void move(Location feet, int ticks) {
        at = stand(feet);
        for (ItemDisplay d : parts.values()) {
            d.setTeleportDuration(ticks);
            d.teleport(at);
        }
    }

    /**
     * Take a pose, in so many ticks. A part that stays as it is isn't touched: the client would play its last move again.
     */
    void pose(Pose p, int ticks) {
        places(p).forEach((name, t) -> {
            ItemDisplay d = parts.get(name);
            if (d != null && !t.equals(last.put(name, t))) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(ticks);
                d.setTransformation(t);
            }
        });
    }

    /** Another face, for whoever's look has one. */
    void face(Face f) {
        ItemDisplay head = parts.get(Part.HEAD.name());
        ItemStack it = faces.get(f);
        if (f != face && head != null && it != null) {
            head.setItemStack(it);
        }
        face = f;
    }

    private Map<String, Transformation> places(Pose p) {
        Map<String, Transformation> out = new HashMap<>();
        if (arms) {
            p.hands(slim).forEach((part, place) -> out.put(part.name(), place(place.at(), place.turn(), place.big())));
            return out;
        }
        Map<Part, Place> all = p.parts(slim);
        all.forEach((part, place) -> out.put(part.name(), place(place.at(), place.turn(), place.big())));
        Place body = all.get(Part.BODY);
        Place head = all.get(Part.HEAD);
        Vector3f one = new Vector3f(1);
        Quaternionf root = p.root();
        // the skirt hangs from the hips and gives way to the legs
        float wide = 1 + (float) (Math.max(p.get(Joint.R_LEG_OUT), p.get(Joint.L_LEG_OUT)) * 0.012
                + Math.abs(p.get(Joint.R_LEG) - p.get(Joint.L_LEG)) * 0.004 + p.get(Joint.FLARE) * 0.3);
        float high = 1 - (float) (p.get(Joint.FLARE) * 0.16); // and its hem rises as it swings out
        out.put("skirt", place(root.transform(new Vector3f(0, 2, 0)).add(down(body, 12, 0)), root, new Vector3f(wide, high, wide)));
        out.put("waist", place(down(body, 10, 0), body.turn(), one));
        out.put("wings", place(down(body, 6.5f, 3), body.turn(), new Vector3f(2, 2, 1)));
        out.put("crown", place(head.turn().transform(new Vector3f(0, 4, 0)).add(head.at()), head.turn(), new Vector3f(crown)));
        return out;
    }

    /** A place on the trunk: so far down from the neck, and to the back. */
    private static Vector3f down(Place body, float down, float back) {
        return body.turn().transform(new Vector3f(0, -down, back)).add(body.at());
    }

    /** From the person's own right, up and back to the display's. */
    private Transformation place(Vector3f where, Quaternionf turn, Vector3f big) {
        float k = PX * size;
        Vector3f scale = new Vector3f(big).mul(16 * k);
        if (arms) {
            return new Transformation(new Vector3f(where).mul(k), new Quaternionf(turn), scale,
                    new Quaternionf().rotateY((float) Math.PI));
        }
        return new Transformation(new Vector3f(-where.x * k, where.y * k - up, -where.z * k),
                new Quaternionf(-turn.x, turn.y, -turn.z, turn.w), scale, new Quaternionf());
    }

    void remove() {
        parts.values().forEach(Entity::remove);
        parts.clear();
    }
}
