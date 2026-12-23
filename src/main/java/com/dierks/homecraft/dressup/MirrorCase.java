package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.clubhouse.ClubMirrorSpot;
import com.dierks.homecraft.pack.MirrorArt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * One mirror's frame and case as it stands in the world: the pack's ({@link MirrorArt}, one item display) for every player
 * who draws HCM's pack, and {@link MirrorFrame}'s gold, quartz and glass for any other. Both close round the figure on
 * every side. The Clubhouse's mirror and the ones in people's houses are the same piece of furniture.
 */
final class MirrorCase {

    private final List<Entity> plain = new ArrayList<>();
    private final ItemDisplay drawn;
    /** Who is shown the pack's in place of the plain one. */
    private final Set<UUID> drawers = new HashSet<>();

    MirrorCase(World w, ClubMirrorSpot.Spot s) {
        List<MirrorFrame.Bar> bars = new ArrayList<>(MirrorFrame.frame());
        bars.addAll(MirrorFrame.box());
        for (MirrorFrame.Bar b : bars) {
            plain.add(MirrorFrame.spawn(w, s, b));
        }
        Location mid = MirrorFrame.point(w, s, 0, MirrorArt.MIDDLE_UP, MirrorArt.MIDDLE_OUT);
        mid.setYaw(s.yaw());
        drawn = w.spawn(mid, ItemDisplay.class, d -> {
            MirrorFrame.tag(d, "frame");
            d.setItemStack(model(MirrorArt.MODEL));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setVisibleByDefault(false);
        });
    }

    /** A piece of paper that is drawn as the pack's {@code model}. */
    static ItemStack model(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString(model));
        it.setItemMeta(meta);
        return it;
    }

    /** Whether every part of it still stands. */
    boolean standing() {
        return drawn.isValid() && plain.stream().allMatch(Entity::isValid);
    }

    boolean has(Entity e) {
        return drawn.equals(e) || plain.contains(e);
    }

    /** {@code p} sees the one they can draw. */
    void show(Plugin plugin, Player p, boolean draws) {
        UUID id = p.getUniqueId();
        if (draws && drawers.add(id)) {
            p.showEntity(plugin, drawn);
            plain.forEach(b -> p.hideEntity(plugin, b));
        } else if (!draws && drawers.remove(id)) {
            p.hideEntity(plugin, drawn);
            plain.forEach(b -> p.showEntity(plugin, b));
        }
    }

    /** {@code id} left the server: they are shown the right one afresh when they are back. */
    void forget(UUID id) {
        drawers.remove(id);
    }

    void remove() {
        plain.forEach(Entity::remove);
        drawn.remove();
        drawers.clear();
    }
}
