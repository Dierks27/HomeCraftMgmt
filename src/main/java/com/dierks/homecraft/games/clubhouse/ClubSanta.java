package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.ItemArmorTrim;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Santa on Christmas Eve (0.62.0): one mannequin in the Clubhouse, a bit bigger than everybody else, a bell in his hand. Who
 * has the pack sees Santa himself ({@link People#SANTA}, painted by {@code pack.SantaArt}): the beard, the red coat with its fur
 * over a round belly, the floppy hat, the sack of toys on his back. Without it he wears what he always did: a red suit with
 * white trim (red leather with the quartz trim, the Santa Cap collector's own look on his head), black boots, a red sack at
 * his side.
 *
 * <p><b>What he does.</b> While Christmas says he is visiting and someone is in the Clubhouse, he walks in at the
 * Foyer's door (the regulars' own, {@link RegularWays}) and goes about the main room on the regulars' walk grid, round
 * the tree ({@link ChristmasDecor#keepOut}), from one of his {@link #STOPS} to another, staying a while at each. When a
 * visitor comes near he stops, turns to them, waves, says "Ho ho ho! Merry Christmas!" and jingles. Tap him for a candy
 * cane ({@code ChristmasService#santaGives}).
 *
 * <p><b>Going.</b> At the end of his visit he walks out at the door and is taken down there; with nobody visiting, the
 * room closed, the Clubhouse stopped or the server stopping, he is taken down at once. He is a game entity
 * ({@link WorldEntities#tag}): never saved, swept at every start, untouchable (the games' guard cancels every touch;
 * invulnerable, immovable, not collidable, no gravity). Main thread only.
 */
final class ClubSanta {

    /** His name over his head. */
    static final String NAME = "&c&lSanta";
    /** What he says to a visitor who comes near. */
    static final String HO_HO = "&c&lSanta&f: Ho ho ho! Merry Christmas!";
    /** He is a big man. */
    static final double SIZE = 1.15;
    /** How near a visitor comes before he stops for them (blocks), and how long before he greets them again. */
    static final double GREET_REACH = 4.5;
    static final long GREET_AGAIN_MS = 90_000;
    /** How long he stops for a greeting or a tap, and how long he stays at a stop. */
    static final long PAUSE_MS = 2_500;
    static final long STAY_MS = 15_000;
    static final int STAY_MORE_MS = 15_000;
    /** A bit slower than a regular: he's carrying a sack. */
    static final double PACE = RegularWalk.PER_TICK * 0.8;

    /**
     * His stops in the main room (block offsets from the box's corner) and the way he faces there: in front of the tree,
     * the hall's middle, by the fireplace, in the Foyer among the arrivals, the gallery, by the bar.
     */
    static final int[][] STOPS = {{15, 8, 180}, {16, 12, 0}, {8, 26, 90}, {15, 22, 180}, {24, 16, -90}, {7, 6, 90}};
    /** The same in the tall house (plan 20): before the arrivals, by the toy castle, the fire, the road, the tables, the bar. */
    static final int[][] TALL_STOPS = {{15, 12, 180}, {16, 20, 180}, {6, 14, 90}, {10, 22, 180}, {25, 9, -90}, {6, 6, 90}};

    static int[][] stops(Box box) {
        return ClubhousePlanner.high(box) ? TALL_STOPS : STOPS;
    }

    /** The suit's colours (the Santa Cap collector's red), and its trim. */
    static final int RED = 0xB02E26;
    static final int BLACK = 0x1D1D21;

    private final Clubhouse club;
    private final SplittableRandom rng = new SplittableRandom();
    private final Map<UUID, Long> greeted = new HashMap<>();
    private UUID body;
    private String worldName;
    private RegularWays ways;
    private ClubhouseSite siteOf;
    private List<Box> keepOf = List.of();
    private RegularWalk walk;
    private int stop = -1;
    private long stayUntil;
    private long pauseUntil;
    private boolean leaving;
    private int beat;

    ClubSanta(Clubhouse club) {
        this.club = club;
    }

    /**
     * Once a second while the room is open: {@code on} whether Christmas says he is visiting, {@code visitors} the real
     * players in the Clubhouse now, {@code keep} where he never walks (the tree).
     */
    void second(ClubhouseRoom room, boolean on, Collection<Player> visitors, long now, List<Box> keep) {
        World w = room == null ? null : Bukkit.getWorld(room.world());
        if (w == null || !room.open() || room.hand() || room.site() == null || visitors.isEmpty()) {
            remove(); // nobody to see him go
            return;
        }
        worldName = w.getName();
        if (room.site() != siteOf || !keep.equals(keepOf)) {
            siteOf = room.site();
            keepOf = keep;
            try {
                ways = RegularWays.of(siteOf, room.builtRooms(), keep);
            } catch (RuntimeException e) {
                ways = null; // no walks: he steps from stop to stop
            }
        }
        Mannequin m = live();
        if (!on) {
            if (m != null && !leaving && !walkOut(m)) {
                remove();
            }
            return;
        }
        if (leaving) { // wanted again on his way out: he turns round
            leaving = false;
            walk = null;
        }
        beat++;
        if (m == null) {
            comeIn(w, now);
            return;
        }
        greet(m, visitors, now);
        if (walk == null && now >= stayUntil && now >= pauseUntil) {
            next(w, m, now);
        }
        if (walk != null && beat % 3 == 0) {
            w.playSound(m.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.25f, 1.6f + 0.2f * (beat % 2)); // sleigh bells
        }
    }

    /** Every tick: a step along his walk (not while he stops for someone). */
    void tick(long now) {
        if (walk == null || now < pauseUntil) {
            return;
        }
        Mannequin m = live();
        World w = worldName == null ? null : Bukkit.getWorld(worldName);
        if (m == null || w == null) {
            walk = null;
            return;
        }
        walk.step();
        if (!w.isChunkLoaded((int) Math.floor(walk.x()) >> 4, (int) Math.floor(walk.z()) >> 4)) {
            remove();
            return;
        }
        m.teleport(new Location(w, walk.x(), walk.y(), walk.z(), walk.yaw(), 0f));
        m.setRotation(walk.yaw(), 0f);
        if (walk.done()) {
            walk = null;
            if (leaving) {
                remove(); // out at the door
                return;
            }
            if (stop >= 0) {
                m.setRotation(stops(siteOf.box())[stop][2], 0f);
            }
            stayUntil = now + STAY_MS + rng.nextInt(STAY_MORE_MS);
        }
    }

    /** Whether {@code e} is Santa. */
    boolean is(Entity e) {
        return e != null && body != null && body.equals(e.getUniqueId());
    }

    /** Whether he is in the room now. */
    boolean here() {
        return live() != null;
    }

    /** A tap: he stops, turns to {@code p} and waves. */
    void tapped(Player p, long now) {
        Mannequin m = live();
        if (m == null) {
            return;
        }
        pauseUntil = Math.max(pauseUntil, now + PAUSE_MS);
        face(m, p);
        m.swingMainHand();
    }

    /** {@code id} left the Clubhouse: greeted again next time. */
    void gone(UUID id) {
        greeted.remove(id);
    }

    /** He is taken down at once. */
    void remove() {
        Entity e = body == null ? null : Bukkit.getEntity(body);
        if (body != null && people() != null) {
            people().off(body); // his coat and his sack first
        }
        if (e != null) {
            e.remove();
        }
        body = null;
        walk = null;
        leaving = false;
        stop = -1;
        greeted.clear();
    }

    /** For the admins' status. */
    String statusLine() {
        Mannequin m = live();
        if (m == null) {
            return "Santa: not in the Clubhouse";
        }
        return "Santa: in the Clubhouse" + (leaving ? ", on his way out" : walk != null ? ", walking"
                : stop >= 0 ? ", at stop " + stop : "");
    }

    // ---- walking ----------------------------------------------------------------------------------------------------

    /** He comes in at the door and walks to the tree (or appears there, with no way to walk). */
    private void comeIn(World w, long now) {
        stop = 0;
        WalkGrid.Point to = stopPoint(0);
        if (to == null) {
            return;
        }
        List<RegularWalk.Leg> legs = ways == null ? null : ways.walkIn(to);
        if (legs == null) {
            make(w, new Location(w, to.x(), to.y(), to.z(), stops(siteOf.box())[0][2], 0f));
            stayUntil = now + STAY_MS;
            return;
        }
        walk = new RegularWalk(legs, 180f, PACE);
        make(w, new Location(w, walk.x(), walk.y(), walk.z(), walk.yaw(), 0f));
    }

    /** On to another stop. */
    private void next(World w, Mannequin m, long now) {
        int pick = rng.nextInt(STOPS.length - 1);
        int to = pick >= stop ? pick + 1 : pick;
        WalkGrid.Point p = stopPoint(to);
        if (p == null) {
            stayUntil = now + STAY_MS;
            return;
        }
        stop = to;
        Location here = m.getLocation();
        List<RegularWalk.Leg> legs = ways == null ? null
                : ways.route(new WalkGrid.Point(here.getX(), here.getY(), here.getZ()), p, null);
        if (legs == null) {
            m.teleport(new Location(w, p.x(), p.y(), p.z(), stops(siteOf.box())[to][2], 0f));
            stayUntil = now + STAY_MS + rng.nextInt(STAY_MORE_MS);
            return;
        }
        walk = new RegularWalk(legs, here.getYaw(), PACE);
    }

    /** He walks out at the door; {@code false} when there is no way (he is taken down where he is). */
    private boolean walkOut(Mannequin m) {
        if (ways == null) {
            return false;
        }
        Location here = m.getLocation();
        List<RegularWalk.Leg> legs = ways.walkOut(new WalkGrid.Point(here.getX(), here.getY(), here.getZ()), null);
        if (legs == null) {
            return false;
        }
        walk = new RegularWalk(legs, here.getYaw(), PACE);
        leaving = true;
        pauseUntil = 0;
        return true;
    }

    /** Where stop {@code n} is on the grid (its cell's middle, at its floor), or {@code null}. */
    private WalkGrid.Point stopPoint(int n) {
        if (siteOf == null) {
            return null;
        }
        Box box = siteOf.box();
        WalkGrid grid = ways == null ? WalkGrid.of(siteOf.plan()) : ways.grid();
        return stopPoint(box, grid, n);
    }

    /** Where stop {@code n} of {@link #STOPS} is in {@code box} on {@code grid}, or {@code null} off the grid (pure). */
    static WalkGrid.Point stopPoint(Box box, WalkGrid grid, int n) {
        int[] s = stops(box)[n];
        WalkGrid.Cell c = grid.at(box.minX() + s[0] + 0.5, box.minY() + 1.1, box.minZ() + s[1] + 0.5);
        return c == null ? null : RegularWays.centre(c);
    }

    // ---- greeting ---------------------------------------------------------------------------------------------------

    /** A visitor near him who hasn't been greeted lately: he stops, turns, waves, "Ho ho ho!" and a jingle. */
    private void greet(Mannequin m, Collection<Player> visitors, long now) {
        Location at = m.getLocation();
        for (Player p : visitors) {
            if (!p.getWorld().equals(at.getWorld())) {
                continue;
            }
            Location l = p.getLocation();
            double dx = l.getX() - at.getX();
            double dz = l.getZ() - at.getZ();
            if (dx * dx + dz * dz > GREET_REACH * GREET_REACH || Math.abs(l.getY() - at.getY()) > 3) {
                continue;
            }
            Long last = greeted.get(p.getUniqueId());
            if (last != null && now - last < GREET_AGAIN_MS) {
                continue;
            }
            greeted.put(p.getUniqueId(), now);
            pauseUntil = now + PAUSE_MS;
            face(m, p);
            m.swingMainHand();
            p.sendMessage(Text.of(HO_HO));
            com.dierks.homecraft.arcade.christmas.ChristmasService.jingle(p, at);
            at.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 2.1, 0), 6, 0.3, 0.2, 0.3, 0);
            return; // one a second
        }
    }

    private static void face(Mannequin m, Player p) {
        Location to = p.getLocation().toVector().subtract(m.getLocation().toVector()).toLocation(m.getWorld());
        m.setRotation((float) Math.toDegrees(Math.atan2(-to.getX(), to.getZ())), 0f);
    }

    // ---- the body ---------------------------------------------------------------------------------------------------

    private Mannequin live() {
        Entity e = body == null ? null : Bukkit.getEntity(body);
        if (e instanceof Mannequin m && m.isValid()) {
            return m;
        }
        if (body != null) {
            body = null; // gone (its chunk unloaded): made again at the next second
            walk = null;
            leaving = false;
        }
        return null;
    }

    private void make(World w, Location at) {
        if (!w.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            walk = null;
            return;
        }
        Mannequin m = w.spawn(at, Mannequin.class, made -> {
            WorldEntities.tag(made, club, null);
            made.setInvulnerable(true);
            made.setImmovable(true);
            made.setGravity(false);
            made.setSilent(true);
            made.setCollidable(false);
            made.setCanPickupItems(false);
            made.setRemoveWhenFarAway(false);
            made.setCustomNameVisible(true);
            made.customName(Text.of(NAME));
            made.setDescription(Text.of("&fHo ho ho!"));
            AttributeInstance size = made.getAttribute(Attribute.SCALE);
            if (size != null) {
                size.setBaseValue(SIZE);
            }
            dress(made);
        });
        body = m.getUniqueId();
        leaving = false;
        if (people() != null) {
            people().wear(m, People.SANTA, e -> WorldEntities.tag(e, club, null));
        }
    }

    private PeopleLooks people() {
        return club.plugin() == null ? null : club.plugin().people();
    }

    /** The suit: the Santa Cap's look on his head, red with white trim, black boots, a bell and his sack. */
    private static void dress(Mannequin m) {
        // his own equipment (a mannequin's: nobody's inventory)
        m.getEquipment().setHelmet(leather(Material.LEATHER_HELMET, RED, "rib"));
        m.getEquipment().setChestplate(leather(Material.LEATHER_CHESTPLATE, RED, "rib"));
        m.getEquipment().setLeggings(leather(Material.LEATHER_LEGGINGS, RED, "coast"));
        m.getEquipment().setBoots(leather(Material.LEATHER_BOOTS, BLACK, null));
        m.getEquipment().setItemInMainHand(new ItemStack(Material.BELL));
        m.getEquipment().setItemInOffHand(new ItemStack(Material.RED_BUNDLE));
        // no drop chances: a mannequin is no mob (it never drops anything, and the setters refuse it)
    }

    /** A piece of the suit: leather dyed {@code rgb}, with the white quartz trim in {@code pattern} (none for null). */
    static ItemStack leather(Material m, int rgb, String pattern) {
        ItemStack it = new ItemStack(m);
        it.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(Color.fromRGB(rgb)));
        if (pattern != null) {
            try {
                TrimPattern tp = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN)
                        .get(NamespacedKey.minecraft(pattern));
                TrimMaterial tm = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_MATERIAL)
                        .get(NamespacedKey.minecraft("quartz"));
                if (tp != null && tm != null) {
                    it.setData(DataComponentTypes.TRIM, ItemArmorTrim.itemArmorTrim(new ArmorTrim(tm, tp)));
                }
            } catch (RuntimeException ignored) {
                // no trim: the red alone
            }
        }
        it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes().build());
        return it;
    }
}
