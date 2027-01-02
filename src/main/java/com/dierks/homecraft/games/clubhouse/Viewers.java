package com.dierks.homecraft.games.clubhouse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Who is told of some things that nobody hears of by himself ({@code setVisibleByDefault(false)}). */
final class Viewers {

    private final Plugin plugin;
    private final Set<UUID> shown = new HashSet<>();

    Viewers(Plugin plugin) {
        this.plugin = plugin;
    }

    /** These see them, and nobody else. */
    void only(Collection<? extends Player> now, List<? extends Entity> things) {
        Set<UUID> ids = new HashSet<>();
        for (Player p : now) {
            ids.add(p.getUniqueId());
            if (shown.add(p.getUniqueId())) {
                things.forEach(e -> p.showEntity(plugin, e));
            }
        }
        shown.removeIf(id -> {
            if (ids.contains(id)) {
                return false;
            }
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                things.forEach(e -> p.hideEntity(plugin, e));
            }
            return true;
        });
    }

    /** They are gone. */
    void clear() {
        shown.clear();
    }
}
