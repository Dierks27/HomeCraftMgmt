package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.people.CastlePeople;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.util.LookName;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * The Christmas Elf (0.66.0): one little mannequin, half a player's size, in a green suit with a red cap and red boots
 * (dyed leather; whoever has the pack sees the Elf of {@code pack.ElfArt}: pointed ears, a coat with bells, curled shoes),
 * standing still in today's hiding place ({@link ChristmasFunDecor#elfSpot}). No name is ever drawn over its head (a
 * look-at mod is told "Elf", {@link LookName}) and it makes no sound until it is tapped (the owner: nothing that leads to
 * it, "it's just too easy"): then it hops and waves. A tap target a little bigger than it is
 * stands round it, so a small player's tap lands.
 *
 * <p>Both are game entities ({@link WorldEntities#tag}): never saved, swept at every start, untouchable. It stands only
 * while someone is in the Clubhouse, and is taken down when the room closes, the place changes or anything goes wrong.
 * Main thread only.
 */
final class ClubElf {

    /** The suit's colours. */
    static final int GREEN = 0x2E9B3A;
    static final int RED = 0xC8102E;
    /** The tap target round it, and how far under its feet the target starts. */
    static final float TAP_W = 0.8f;
    static final float TAP_H = 1.15f;
    static final double TAP_DOWN = 0.03;
    /** A hop: how high, and how long (ms). */
    static final double HOP = 0.35;
    static final long HOP_MS = 450;

    private final Clubhouse club;
    private UUID body;
    private UUID tap;
    private String worldName;
    private ChristmasFunDecor.Place at;
    private Location home;
    private long hopFrom = Long.MIN_VALUE;

    ClubElf(Clubhouse club) {
        this.club = club;
    }

    /**
     * Once a second: the Elf stands at {@code want} in {@code box} of world {@code w} while {@code anyoneIn}; with no
     * place ({@code null}) or nobody in, it is taken down.
     */
    void second(World w, com.dierks.homecraft.games.gen.api.Box box, ChristmasFunDecor.Place want, boolean anyoneIn) {
        if (w == null || want == null || !anyoneIn) {
            remove();
            return;
        }
        Mannequin m = live();
        if (m != null && want.equals(at) && w.getName().equals(worldName) && tapLive()) {
            return;
        }
        remove();
        Location to = new Location(w, box.minX() + want.x(), box.minY() + want.y(), box.minZ() + want.z(), want.yaw(), 0f);
        if (!w.isChunkLoaded(to.getBlockX() >> 4, to.getBlockZ() >> 4)) {
            return;
        }
        Mannequin made = w.spawn(to, Mannequin.class, e -> {
            WorldEntities.tag(e, club, null);
            e.setInvulnerable(true);
            e.setImmovable(true);
            e.setGravity(false);
            e.setSilent(true);
            e.setCollidable(false);
            e.setCanPickupItems(false);
            e.setRemoveWhenFarAway(false);
            LookName.give(e, "&aElf");
            e.setDescription(net.kyori.adventure.text.Component.empty());
            AttributeInstance scale = e.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(ChristmasFunDecor.ELF_SCALE);
            }
            e.getEquipment().setHelmet(cap());
            e.getEquipment().setChestplate(ClubSanta.leather(Material.LEATHER_CHESTPLATE, GREEN, null));
            e.getEquipment().setLeggings(ClubSanta.leather(Material.LEATHER_LEGGINGS, GREEN, null));
            e.getEquipment().setBoots(ClubSanta.leather(Material.LEATHER_BOOTS, RED, null));
        });
        Interaction box2 = w.spawn(to.clone().add(0, -TAP_DOWN, 0), Interaction.class, i -> {
            WorldEntities.tag(i, club, null);
            i.setInteractionWidth(TAP_W);
            i.setInteractionHeight(TAP_H);
            i.setResponsive(true);
        });
        if (people() != null) {
            people().wear(made, CastlePeople.ELF, e -> WorldEntities.tag(e, club, null));
        }
        body = made.getUniqueId();
        tap = box2.getUniqueId();
        worldName = w.getName();
        at = want;
        home = to;
    }

    /** The Elf's red cap: what it wears, and its picture in the hint at the door (so the two are always the same). */
    static org.bukkit.inventory.ItemStack cap() {
        return ClubSanta.leather(Material.LEATHER_HELMET, RED, null);
    }

    /** Every tick: a hop's way up and back down, facing the way it has turned (to whoever found it). */
    void tick(long now) {
        if (hopFrom == Long.MIN_VALUE || home == null) {
            return;
        }
        Mannequin m = live();
        if (m == null) {
            hopFrom = Long.MIN_VALUE;
            return;
        }
        long since = now - hopFrom;
        if (!hopping(since)) {
            hopFrom = Long.MIN_VALUE;
        }
        m.teleport(hopAt(home, since, m.getLocation().getYaw()));
    }

    /** Whether a hop begun {@code sinceMs} ago is still going: two little hops. */
    static boolean hopping(long sinceMs) {
        return sinceMs >= 0 && sinceMs < 2 * HOP_MS;
    }

    /**
     * Where the Elf's body is {@code sinceMs} into a hop from {@code home}: up and down twice, back at {@code home}'s
     * height when it is over, and always facing {@code yaw}, the way the body faces now. ({@code home} carries the
     * hiding place's own facing: teleporting to it turned the Elf away from its finder a tick after it had turned to
     * them.)
     */
    static Location hopAt(Location home, long sinceMs, float yaw) {
        double up = hopping(sinceMs) ? HOP * Math.abs(Math.sin(Math.PI * sinceMs / (double) HOP_MS)) : 0;
        Location to = home.clone().add(0, up, 0);
        to.setYaw(yaw);
        return to;
    }

    /** Whether {@code e} is the Elf (its body or its tap target). */
    boolean is(Entity e) {
        if (e == null) {
            return false;
        }
        UUID id = e.getUniqueId();
        return id.equals(body) || id.equals(tap);
    }

    /** Found: it turns to {@code p}, hops twice and waves. */
    void hop(Player p, long now) {
        wave(p);
        hopFrom = now;
    }

    /** It turns to {@code p} and waves. */
    void wave(Player p) {
        Mannequin m = live();
        if (m == null) {
            return;
        }
        Location l = m.getLocation();
        double dx = p.getX() - l.getX();
        double dz = p.getZ() - l.getZ();
        m.setRotation((float) Math.toDegrees(Math.atan2(-dx, dz)), 0f);
        m.swingMainHand();
    }

    /** Where it stands (its head), or {@code null}. */
    Location head() {
        return home == null || live() == null ? null : home.clone().add(0, ChristmasFunDecor.ELF_HEIGHT, 0);
    }

    /** Where it hides now, or {@code null}. */
    ChristmasFunDecor.Place place() {
        return live() == null ? null : at;
    }

    /** It is taken down at once. */
    void remove() {
        if (body != null && people() != null) {
            people().off(body); // its coat first
        }
        for (UUID id : new UUID[]{body, tap}) {
            Entity e = id == null ? null : Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
        body = null;
        tap = null;
        at = null;
        home = null;
        hopFrom = Long.MIN_VALUE;
    }

    private PeopleLooks people() {
        return club.plugin() == null ? null : club.plugin().people();
    }

    private Mannequin live() {
        Entity e = body == null ? null : Bukkit.getEntity(body);
        return e instanceof Mannequin m && m.isValid() ? m : null;
    }

    private boolean tapLive() {
        Entity e = tap == null ? null : Bukkit.getEntity(tap);
        return e != null && e.isValid();
    }
}
