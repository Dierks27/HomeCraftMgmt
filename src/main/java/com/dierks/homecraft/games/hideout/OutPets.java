package com.dierks.homecraft.games.hideout;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.Tameable;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A dog that runs to whoever hides would tell where they are: until its person is found, whoever looks doesn't see it. Only
 * their own clients are told so; the animal is never touched, and a server's stop forgets it all.
 */
final class OutPets {

    private final Plugin plugin;
    /** Each looker, and the animals they don't see. */
    private final Map<UUID, Set<UUID>> unseen = new HashMap<>();

    OutPets(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Once a second: {@code lookers} don't see the pets of {@code hidden} in the playground, and see all the others. */
    void look(org.bukkit.World w, BoundingBox field, Collection<UUID> hidden, Collection<Player> lookers) {
        Set<UUID> pets = new HashSet<>();
        if (!hidden.isEmpty() && !lookers.isEmpty()) {
            for (Entity e : w.getNearbyEntities(field, x -> x instanceof Tameable)) {
                if (((Tameable) e).getOwnerUniqueId() instanceof UUID owner && hidden.contains(owner)
                        && !(e instanceof Sittable s && s.isSitting())) { // who sits at home leads nobody anywhere
                    pets.add(e.getUniqueId());
                }
            }
        }
        for (Player p : lookers) {
            Set<UUID> mine = unseen.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
            for (UUID id : List.copyOf(mine)) {
                if (!pets.contains(id)) {
                    mine.remove(id);
                    show(p, id);
                }
            }
            for (UUID id : pets) {
                Entity e = mine.contains(id) ? null : Bukkit.getEntity(id);
                if (e != null) {
                    mine.add(id);
                    p.hideEntity(plugin, e);
                }
            }
        }
    }

    /** {@code id} sees them all again ({@code p} may be gone: then there is nothing to do). */
    void release(UUID id, Player p) {
        Set<UUID> mine = unseen.remove(id);
        if (mine != null && p != null) {
            mine.forEach(e -> show(p, e));
        }
    }

    private void show(Player p, UUID id) {
        Entity e = Bukkit.getEntity(id);
        if (e != null) {
            p.showEntity(plugin, e);
        }
    }
}
