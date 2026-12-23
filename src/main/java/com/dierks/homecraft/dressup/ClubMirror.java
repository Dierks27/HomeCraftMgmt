package com.dierks.homecraft.dressup;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.DressRules.Look;
import com.dierks.homecraft.games.clubhouse.ClubMirrorSpot;
import com.dierks.homecraft.gui.dressup.WardrobeMenu;
import com.dierks.homecraft.util.LookName;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Wardrobe's mirror in the Clubhouse: a tall gold frame against the Foyer's wall with a figure standing in it, and
 * one tap target over the lot. Tap it and the Wardrobe opens; the figure becomes your reflection (your own skin, what you
 * have on) and changes as you change. Left alone it goes back to showing an outfit from the catalog, a new one every
 * little while, which is the Wardrobe's shop window.
 *
 * <p><b>Where</b>: {@link ClubMirrorSpot}, worked out from the room's plan and checked to be clear; no mirror in a
 * Clubhouse built by hand, or while the Clubhouse is closed.
 *
 * <p><b>What it is made of</b>: the frame and the closed case every Wardrobe Mirror has ({@link MirrorCase}: the figure is
 * seen through the glass and from nowhere else), a mannequin, its wings and an interaction. Every part is tagged ({@link DressItems#ENTITY}), never saved, can't be hurt or moved, and is swept when
 * a chunk loads with one in it or the plugin starts. The figure wears the vanilla stand-ins, so nobody is ever shown a
 * missing model; viewers with the pack are sent the pack's look by equipment packets.
 */
public final class ClubMirror {

    /** The tap target is {@link ClubMirrorSpot}'s (it keeps the box clear). */
    static final double TAP_OUT = ClubMirrorSpot.TAP_OUT;
    static final float TAP_W = (float) ClubMirrorSpot.TAP_W;
    static final float TAP_H = (float) ClubMirrorSpot.TAP_H;
    /** A reflection is kept this long after its player's last tap or change, while they stay near (ms). */
    static final long REFLECT_MS = 60_000;
    static final double NEAR = 7.0;
    /** The shop window shows a new outfit this often (seconds). */
    static final int SHOW_SECONDS = 12;

    /** The outfits the shop window goes through. */
    static final String[][] SHOW = {{"crown_gold", "dress_pink"}, {"tiara_silver", "dress_blue", "shoes_glass"},
            {"hat_princess", "dress_purple", "wings_fairy"}, {"crown_flower", "dress_green", "wings_butterfly"},
            {"tiara_star", "dress_yellow", "shoes_gold"}, {"crown_gold", "dress_rainbow", "shoes_ruby",
            "wings_fairy"}};

    private final HomeCraftManagement plugin;
    private final DressService service;
    private MirrorCase frame;
    private MirrorWings wings;
    private UUID figure;
    private UUID tap;
    private ClubMirrorSpot.Place at;
    private Outfit shown = Outfit.NONE;
    private UUID reflecting;
    private long reflectUntil;
    private int seconds;
    private boolean viewPending;
    private String said;

    ClubMirror(HomeCraftManagement plugin, DressService service) {
        this.plugin = plugin;
        this.service = service;
    }

    /** Whether {@code e} is a part of a mirror (this one or a leftover). */
    static boolean ours(Entity e) {
        try {
            return e != null && e.getPersistentDataContainer().has(DressItems.ENTITY, PersistentDataType.STRING);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /** Whether {@code e} is a part of this mirror. */
    boolean is(Entity e) {
        return e != null && (e.getUniqueId().equals(tap) || e.getUniqueId().equals(figure)
                || frame != null && frame.has(e) || wings != null && wings.is(e));
    }

    // ---- standing --------------------------------------------------------------------------------------------------

    /** Once a second: the mirror stands while it should, and its figure shows what it should. */
    void second() {
        seconds++;
        ClubMirrorSpot.Place place = null;
        List<String> why = new ArrayList<>();
        try {
            if (service.settings().enabled() && service.settings().mirror() && plugin.games() != null) {
                place = ClubMirrorSpot.place(plugin.games(), why);
            }
        } catch (RuntimeException e) {
            place = null;
        }
        if (!why.isEmpty() && !why.toString().equals(said)) {
            said = why.toString();
            plugin.getLogger().info("Wardrobe: no clear spot for the mirror in the Clubhouse (" + String.join("; ", why)
                    + ") - the Wardrobe still opens with /hcm wardrobe.");
        }
        World w = place == null ? null : Bukkit.getWorld(place.world());
        if (w == null || !w.isChunkLoaded((int) Math.floor(place.spot().x()) >> 4,
                (int) Math.floor(place.spot().z()) >> 4) || !anyoneIn(w)) {
            remove();
            return;
        }
        if (!place.equals(at) || !standing()) {
            remove();
            build(w, place);
        }
        Mannequin m = figure();
        if (m == null) {
            return;
        }
        for (Player p : w.getPlayers()) {
            frame.show(plugin, p, service.draws(p));
        }
        long now = System.currentTimeMillis();
        Player who = reflecting == null ? null : Bukkit.getPlayer(reflecting);
        if (who != null && (now > reflectUntil || !who.getWorld().equals(w)
                || who.getLocation().distanceSquared(m.getLocation()) > NEAR * NEAR)) {
            who = null;
        }
        if (who == null && reflecting != null) {
            reflecting = null;
            m.setProfile(Mannequin.defaultProfile());
            show(m, window());
        } else if (who == null && seconds % SHOW_SECONDS == 0) {
            show(m, window());
        }
    }

    /** The shop window's outfit now. */
    private Outfit window() {
        return Outfit.of(Set.of(SHOW[(seconds / SHOW_SECONDS) % SHOW.length]));
    }

    private boolean anyoneIn(World w) {
        return !w.getPlayers().isEmpty();
    }

    private boolean standing() {
        return figure != null && tap != null && Bukkit.getEntity(figure) != null && Bukkit.getEntity(tap) != null
                && frame != null && frame.standing() && wings != null && wings.valid();
    }

    private Mannequin figure() {
        Entity e = figure == null ? null : Bukkit.getEntity(figure);
        return e instanceof Mannequin m && m.isValid() ? m : null;
    }

    /** Every part is taken down. */
    void remove() {
        Set<UUID> all = new HashSet<>();
        if (figure != null) {
            all.add(figure);
        }
        if (tap != null) {
            all.add(tap);
        }
        for (UUID id : all) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
        if (frame != null) {
            frame.remove();
            frame = null;
        }
        if (wings != null) {
            wings.remove();
            wings = null;
        }
        figure = null;
        tap = null;
        at = null;
        reflecting = null;
    }

    private void build(World w, ClubMirrorSpot.Place place) {
        ClubMirrorSpot.Spot s = place.spot();
        frame = new MirrorCase(w, s);
        // the figure in it
        Location stand = MirrorFrame.point(w, s, 0, MirrorRoom.STAGE, MirrorRoom.FIGURE_OUT);
        stand.setYaw(s.yaw());
        wings = new MirrorWings(stand);
        Mannequin m = w.spawn(stand, Mannequin.class, made -> {
            MirrorFrame.tag(made, "figure");
            made.setInvulnerable(true);
            made.setImmovable(true);
            made.setGravity(false);
            made.setSilent(true);
            made.setCollidable(false);
            made.setCanPickupItems(false);
            made.setRemoveWhenFarAway(false);
            made.setDescription(Text.of("&dTap the mirror!"));
            LookName.give(made, "&dWardrobe Mirror");
            AttributeInstance scale = made.getAttribute(Attribute.SCALE);
            if (scale != null) { // it never turns, so it may be a little bigger than one that does
                scale.setBaseValue(MirrorRoom.SHOP_SCALE);
            }
        });
        figure = m.getUniqueId();
        Interaction i = w.spawn(MirrorFrame.point(w, s, 0, 0, TAP_OUT), Interaction.class, made -> {
            MirrorFrame.tag(made, "tap");
            made.setInteractionWidth(TAP_W);
            made.setInteractionHeight(TAP_H);
            made.setResponsive(true);
        });
        tap = i.getUniqueId();
        at = place;
        reflecting = null;
        show(m, window());
    }

    // ---- the figure ------------------------------------------------------------------------------------------------

    /** The figure wears {@code outfit}: the vanilla stand-ins really, the pack's look by packet for whoever draws it. */
    private void show(Mannequin m, Outfit outfit) {
        shown = outfit;
        Map<EquipmentSlot, Look> looks = DressRules.looks(outfit);
        for (EquipmentSlot slot : DressRules.SLOTS) {
            ItemStack item = DressItems.placeholder(looks.get(slot), false, null);
            m.getEquipment().setItem(slot, item, true);
        }
        wings.wear(outfit.get(Piece.Kind.WINGS) == null ? null : outfit.get(Piece.Kind.WINGS).id());
        viewSoon();
    }

    /**
     * Twice a second: viewers with the pack are sent the pack's look of what the figure wears, in every armour slot. A
     * slot with nothing to show is sent empty, which is what the figure really has there ({@link #show} sets it to
     * nothing). The wings are at its back, not on it ({@link MirrorWings}).
     */
    void view() {
        Mannequin m = figure();
        if (m == null) {
            return;
        }
        Map<EquipmentSlot, ItemStack> pack = DressRules.everySlot(DressRules.looks(shown),
                look -> DressItems.wingless(DressItems.placeholder(look, true, null)), new ItemStack(Material.AIR));
        for (Player viewer : m.getTrackedBy()) {
            boolean draws = service.draws(viewer);
            wings.show(plugin, viewer, draws);
            if (draws) {
                DressService.send(viewer, m, pack);
            }
        }
    }

    /** The pack's look is sent again in a tick (someone new sees the figure, or it changed). */
    void viewSoon() {
        if (viewPending) {
            return;
        }
        viewPending = true;
        try {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                viewPending = false;
                view();
            }, 2L);
        } catch (RuntimeException e) {
            viewPending = false;
        }
    }

    /** A tap: the first one ever earns the Star Tiara; the figure becomes the player's reflection; the Wardrobe opens. */
    void tapped(Player p) {
        if (!service.on(p)) {
            return; // dress-up is off, or off for them: the mirror is only a mirror
        }
        reflect(p);
        open(plugin, service, p);
    }

    /** What a tap on any mirror does: it counts for the Star Tiara, chimes, and the Wardrobe opens. */
    static void open(HomeCraftManagement plugin, DressService service, Player p) {
        service.count(p, Goal.MIRROR, 1);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
        WardrobeMenu.open(plugin, p, null);
    }

    /** {@code p} changed their outfit: their reflection follows (when the figure is theirs, or nobody's and they are near). */
    void changed(Player p) {
        Mannequin m = figure();
        if (m == null || !m.getWorld().equals(p.getWorld())
                || p.getLocation().distanceSquared(m.getLocation()) > NEAR * NEAR) {
            return;
        }
        if (reflecting == null || reflecting.equals(p.getUniqueId())) {
            reflect(p);
        }
    }

    private void reflect(Player p) {
        Mannequin m = figure();
        if (m == null) {
            return;
        }
        if (!p.getUniqueId().equals(reflecting)) {
            try {
                m.setProfile(ResolvableProfile.resolvableProfile(p.getPlayerProfile()));
            } catch (RuntimeException e) {
                // no skin: the default figure in their outfit
            }
        }
        reflecting = p.getUniqueId();
        reflectUntil = System.currentTimeMillis() + REFLECT_MS;
        Outfit outfit = service.outfit(p.getUniqueId());
        // an empty reflection would look broken: with nothing on, the figure shows the starter crown
        show(m, outfit.empty() ? Outfit.of(Set.of(DressCatalog.STARTER_HEAD)) : outfit);
    }

    /** The wings' soft beat (every other tick, with the mirrors in people's houses). */
    void tick() {
        Mannequin m = wings == null || at == null ? null : figure();
        if (m != null) {
            wings.follow(m.getLocation(), at.spot().yaw(), at.spot().yaw(), MirrorRoom.SHOP_SCALE);
        }
    }

    /** {@code id} left the server: their reflection goes back to the shop window at the next second. */
    void gone(UUID id) {
        if (frame != null) {
            frame.forget(id);
            wings.forget(id);
        }
        if (id.equals(reflecting)) {
            reflectUntil = 0;
        }
    }

    /** For the admin's status. */
    public String statusLine() {
        if (at == null) {
            return "the mirror: not standing" + (said == null ? "" : " (" + said + ")");
        }
        return "the mirror: in the Clubhouse at " + Math.round(at.spot().x() * 10) / 10.0 + ", "
                + Math.round(at.spot().y()) + ", " + Math.round(at.spot().z() * 10) / 10.0
                + (reflecting != null ? ", reflecting someone" : ", showing " + String.join(" + ", shown.ids()));
    }
}
