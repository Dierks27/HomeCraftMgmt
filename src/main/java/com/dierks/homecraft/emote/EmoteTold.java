package com.dierks.homecraft.emote;

import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.people.PeopleLooks;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scoreboard.Team;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * {@link Unseen}'s word to a viewer's client. Somebody who is on a scoreboard team with the real one that shows its members
 * their invisible friends would see them half clear: from such a viewer they are hidden altogether instead, and so they are
 * from everybody on a server where the packet can't be made.
 */
final class EmoteTold implements Unseen.Told {

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND};

    private final Emotes all;
    private final LivingEntity who;
    /** Whom they are hidden from altogether. */
    private final Set<UUID> hidden = new HashSet<>();

    EmoteTold(Emotes all, LivingEntity who) {
        this.all = all;
        this.who = who;
    }

    @Override
    public boolean here(UUID viewer) {
        Player p = Bukkit.getPlayer(viewer);
        return p != null && p.isOnline() && who.isValid() && p.getWorld().equals(who.getWorld());
    }

    @Override
    public void clothes(UUID viewer, boolean on) {
        Player p = Bukkit.getPlayer(viewer);
        PeopleLooks people = all.plugin.people();
        boolean ours = people != null && people.has(who.getUniqueId());
        if (p == null || on && hidden.contains(viewer)) {
            return; // shown again, they are told all of it by the server
        }
        if (!on) {
            if (ours) {
                people.away(p, who.getUniqueId());
            }
            p.sendEquipmentChange(who, nothing());
        } else if (ours) {
            p.sendEquipmentChange(who, held()); // what it holds is its own; the look follows at once
            people.back(p, who.getUniqueId());
        } else {
            Map<EquipmentSlot, ItemStack> all = held();
            DressService dress = this.all.plugin.wardrobe();
            if (who instanceof Player wearer && dress != null) {
                all.putAll(dress.asSeen(wearer, this.all.draws(p)));
            }
            p.sendEquipmentChange(who, all);
        }
    }

    private static Map<EquipmentSlot, ItemStack> nothing() {
        Map<EquipmentSlot, ItemStack> out = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot s : SLOTS) {
            out.put(s, new ItemStack(Material.AIR));
        }
        return out;
    }

    /** What they really have on and in their hands. */
    private Map<EquipmentSlot, ItemStack> held() {
        Map<EquipmentSlot, ItemStack> out = nothing();
        if (who.getEquipment() != null) {
            for (EquipmentSlot s : SLOTS) {
                ItemStack it = who.getEquipment().getItem(s);
                out.put(s, it == null ? new ItemStack(Material.AIR) : it);
            }
        }
        return out;
    }

    /** What they had on and in their hands when this was asked last. */
    private Map<EquipmentSlot, ItemStack> had;

    /** Whether that is something else now. */
    boolean changed() {
        Map<EquipmentSlot, ItemStack> now = held();
        now.replaceAll((s, it) -> it.clone());
        boolean other = had != null && !had.equals(now);
        had = now;
        return other;
    }

    @Override
    public void seen(UUID viewer, boolean seen) {
        Player p = Bukkit.getPlayer(viewer);
        if (p == null) {
            return;
        }
        if (seen) {
            if (hidden.contains(viewer)) {
                free(viewer);
            } else {
                all.seen(p, who, true);
            }
        } else if (friends(p) || !all.seen(p, who, false)) {
            hidden.add(viewer);
            p.hideEntity(all.plugin, who);
        }
    }

    /** Whoever they are hidden from altogether sees them again, wherever either of the two is now. */
    @Override
    public void free(UUID viewer) {
        if (!hidden.remove(viewer)) {
            return;
        }
        Player p = Bukkit.getPlayer(viewer);
        if (p == null) {
            return; // gone from the server, and with them what was kept from them
        }
        p.showEntity(all.plugin, who);
        if (all.plugin.people() != null) {
            all.plugin.people().back(p, who.getUniqueId());
        }
    }

    /** Whether the viewer is shown their invisible friends, and this is one. */
    private boolean friends(Player viewer) {
        if (!(who instanceof Player p)) {
            return false;
        }
        Team mine = viewer.getScoreboard().getEntryTeam(viewer.getName());
        return mine != null && mine.canSeeFriendlyInvisibles() && mine.hasEntry(p.getName());
    }
}
