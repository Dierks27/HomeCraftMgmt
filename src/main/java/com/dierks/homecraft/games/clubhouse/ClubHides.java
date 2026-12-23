package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.clubhouse.HidePlace.Cover;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;
import com.dierks.homecraft.games.world.KitGuardListener;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The hiding places' curtains and doors at work (plan 20): a tap (either click) opens one for a moment and then it falls
 * shut, a helper who looks for somebody lifts it, and it flies open when somebody in it is found. All of it is pictures
 * ({@link ClubDecor} draws them): there is no block in the way, open or shut.
 *
 * <p>While nobody plays Hide and Seek in the room a tap is a little treat too ({@link Fun}): the clock strikes, the photo
 * booth flashes, the jack-in-the-box plays its tune. While a round is on every place only opens, all with the same soft
 * sound: nothing about it tells who is inside. Main thread only.
 */
final class ClubHides {

    /** How long a tap holds one open (ticks), and how long it takes to open. */
    static final int OPEN_TICKS = 60;
    static final int MOVE_TICKS = 6;
    /** How much is left of it at its side while it is open. */
    static final float GATHERED = 0.06f;
    /** Two taps closer than this are one (a click sends two packets). */
    static final long TAP_MS = 400;

    private final Clubhouse club;
    private final ClubDecor decor;
    private HideCovers covers = HideCovers.NONE;
    private String planOf;
    private long ticks;
    /** When each open place falls shut (this clock's ticks). */
    private final Map<String, Long> open = new HashMap<>();
    /** How each moved picture looked, to be put back. */
    private final Map<UUID, Transformation> shut = new HashMap<>();
    private final Map<UUID, Long> tapAt = new HashMap<>();

    ClubHides(Clubhouse club, ClubDecor decor) {
        this.club = club;
        this.decor = decor;
    }

    /** What the places hide now. */
    HideCovers covers() {
        return covers;
    }

    /** Once a second: the places of the room that stands, and which of their pictures are really there. */
    void second(ClubhouseRoom room) {
        second(room == null || room.hand() ? null : room.site());
    }

    /** The same for the places of {@code site} (Mouse Town has a set of its own), {@code null}: none. */
    void second(ClubhouseSite site) {
        String now = site == null ? null : site.plan().hash() + "@" + site.box();
        if (!java.util.Objects.equals(now, planOf)) {
            remove();
            planOf = now;
            covers = site == null ? HideCovers.NONE : HideCovers.of(site);
        }
        if (!covers.any()) {
            return;
        }
        Set<String> drawn = new HashSet<>();
        for (ClubDecor.Placed p : decor.placed(HidePlace.PREFIX)) {
            Entity e = "tap".equals(p.prop().look()) ? null : Bukkit.getEntity(p.id());
            if (e != null && e.isValid() && p.prop().key().contains(".c")) { // a cover's own picture
                drawn.add(HidePlaces.keyOf(p.prop().key()));
            }
        }
        for (HidePlace p : covers.places()) {
            covers.missing(p.key(), p.closed() && !drawn.contains(p.key()));
        }
    }

    /** Every tick: those open long enough fall shut. */
    void tick() {
        ticks++;
        for (Map.Entry<String, Long> e : Map.copyOf(open).entrySet()) {
            if (ticks >= e.getValue()) {
                shut(e.getKey());
            }
        }
    }

    /** {@code key}'s cover opens (again) for {@code howLong} ticks. */
    void open(String key, int howLong) {
        HidePlace p = place(key);
        if (p == null || !p.closed()) {
            return;
        }
        Long until = open.put(key, Math.max(ticks + howLong, open.getOrDefault(key, 0L)));
        covers.open(key, true);
        if (until != null) {
            return; // open already
        }
        for (int c = 0; c < p.covers().size(); c++) {
            for (ClubDecor.Placed d : decor.placed(p.prefix(c))) {
                move(d, p.covers().get(c));
            }
        }
        taps(p, true);
    }

    private void shut(String key) {
        open.remove(key);
        covers.open(key, false);
        HidePlace p = place(key);
        if (p == null) {
            return;
        }
        for (ClubDecor.Placed d : decor.placed(p.prefix())) {
            Transformation was = shut.remove(d.id());
            if (was != null && Bukkit.getEntity(d.id()) instanceof Display e) {
                set(e, was);
            }
        }
        taps(p, false);
    }

    /** While it is open nothing stands before whoever is in it: a tap there is a tap on them. */
    private void taps(HidePlace p, boolean away) {
        for (ClubDecor.Placed d : decor.placed(p.prefix() + "tap")) {
            if (Bukkit.getEntity(d.id()) instanceof Interaction i) {
                i.setInteractionWidth(away ? 0.01f : d.prop().sx());
                i.setInteractionHeight(away ? 0.01f : d.prop().sy());
            }
        }
    }

    private HidePlace place(String key) {
        for (HidePlace p : covers.places()) {
            if (p.key().equals(key)) {
                return p;
            }
        }
        return null;
    }

    private void move(ClubDecor.Placed d, Cover c) {
        if (!(Bukkit.getEntity(d.id()) instanceof Display e)) {
            return;
        }
        Transformation was = shut.computeIfAbsent(d.id(), k -> e.getTransformation());
        Location at = e.getLocation();
        com.dierks.homecraft.games.gen.api.Box box = covers.box();
        set(e, gathered(was, at.getX() - box.minX(), at.getY() - box.minY(), at.getZ() - box.minZ(), d.prop(), c));
    }

    private static void set(Display e, Transformation to) {
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(MOVE_TICKS);
        e.setTransformation(to);
    }

    /**
     * A picture of cover {@code c} gathered at the side it opens to (pure): moved there and squeezed along the way.
     *
     * @param was how it is drawn shut
     * @param x   where its display stands (an offset from the box's corner), and y, z
     */
    static Transformation gathered(Transformation was, double x, double y, double z, ClubhousePlanner.Prop p, Cover c) {
        double[] b = c.boxes().getFirst().clone();
        for (double[] o : c.boxes()) {
            for (int n = 0; n < 3; n++) {
                b[n] = Math.min(b[n], o[n]);
                b[n + 3] = Math.max(b[n + 3], o[n + 3]);
            }
        }
        Side s = c.opens();
        double dx = s.dx == 0 ? 0 : ((s.dx < 0 ? b[0] : b[3]) - x) * (1 - GATHERED);
        double dy = s != Side.UP ? 0 : (b[4] - y) * (1 - GATHERED);
        double dz = s.dz == 0 ? 0 : ((s.dz < 0 ? b[2] : b[5]) - z) * (1 - GATHERED);
        Vector3f to = new Vector3f(was.getTranslation());
        Vector3f size = new Vector3f(was.getScale());
        if (p.block()) {
            to.add((float) dx, (float) dy, (float) dz);
            size.mul(s.dx != 0 ? GATHERED : 1, s == Side.UP ? GATHERED : 1, s.dz != 0 ? GATHERED : 1);
        } else { // a flat patch or a ball faces its own way: its right hand is along the wall
            double yaw = Math.toRadians(p.yaw());
            double rx = Math.cos(yaw);
            double rz = Math.sin(yaw);
            to.add((float) (dx * rx + dz * rz), (float) dy, (float) (-dx * rz + dz * rx));
            boolean along = Math.abs(rx) > 0.5 ? s.dx != 0 : s.dz != 0;
            size.mul(along ? GATHERED : 1, s == Side.UP ? GATHERED : 1, 1);
            if (along) {
                to.x -= was.getTranslation().x * (1 - GATHERED);
            }
            if (!"panel".equals(p.look())) {
                size.set(GATHERED, GATHERED, GATHERED);
            }
        }
        return new Transformation(to, new Quaternionf(was.getLeftRotation()), size, new Quaternionf(was.getRightRotation()));
    }

    // ---- a tap ------------------------------------------------------------------------------------------------------

    /**
     * A tap by {@code p} on {@code e}: a closed place opens. Returns whether it was one (the click does nothing else).
     *
     * @param hand whether this is the click's own hand (its second packet does nothing)
     */
    boolean tapped(Player p, Entity e, boolean hand, long now) {
        if (p == null || !(e instanceof Interaction)) {
            return false;
        }
        String key = HidePlaces.keyOf(decor.keyOf(e));
        HidePlace place = key == null ? null : place(key);
        if (place == null) {
            return false;
        }
        KitGuardListener.tappedEntity(p.getUniqueId()); // the held kit item doesn't act on it too
        Long last = tapAt.get(p.getUniqueId());
        if (!hand || last != null && now - last < TAP_MS) {
            return true;
        }
        tapAt.put(p.getUniqueId(), now);
        boolean round = HideAndSeek.roundOn(club.games());
        if (round && place.holds(covers.box(), p.getX(), p.getY(), p.getZ())) {
            return true; // whoever hides in it doesn't give themselves away with a tap
        }
        open(key, OPEN_TICKS);
        if (round) {
            HideAndSeek.lifted(club.games(), p, place, covers.box());
        }
        World w = p.getWorld();
        Location at = middle(w, place);
        w.playSound(at, Sound.BLOCK_WOOL_STEP, 0.9f, 1.3f);
        if (!round) {
            fun(w, at, place.play());
        }
        return true;
    }

    private Location middle(World w, HidePlace p) {
        WalkGrid.Point at = p.at(covers.box(), p.cells().size() - 1);
        return new Location(w, at.x(), at.y() + 1.2, at.z());
    }

    /** A place's little treat. */
    private static void fun(World w, Location at, Fun fun) {
        switch (fun) {
            case CLOCK -> chimes(w, at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, 0.8f);
            case PLATES -> chimes(w, at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 1.9f);
            case TUNE -> chimes(w, at, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.2f, 1.5f);
            case COINS -> {
                w.playSound(at, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.5f);
                w.spawnParticle(Particle.WAX_ON, at, 12, 0.4, 0.4, 0.4, 0.0);
            }
            case FLASH -> {
                w.playSound(at, Sound.ITEM_SPYGLASS_USE, 1.0f, 1.6f);
                w.spawnParticle(Particle.END_ROD, at, 24, 0.4, 0.5, 0.4, 0.06);
            }
            case ROCKET -> {
                w.playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.7f, 0.9f);
                w.spawnParticle(Particle.CLOUD, at.clone().subtract(0, 1.1, 0), 24, 0.4, 0.05, 0.4, 0.04);
            }
            case BOO -> {
                w.playSound(at, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 1.0f, 0.7f);
                w.spawnParticle(Particle.CLOUD, at, 8, 0.3, 0.4, 0.3, 0.02);
            }
            case LEAVES -> {
                w.playSound(at, Sound.BLOCK_AZALEA_LEAVES_BREAK, 0.9f, 1.0f);
                w.spawnParticle(Particle.CHERRY_LEAVES, at, 14, 0.5, 0.6, 0.5, 0.02);
            }
            case BUBBLES -> {
                w.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 1.0f, 0.8f);
                w.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 0.6, 0), 8, 0.3, 0.2, 0.3, 0.0);
            }
            case HONK -> w.playSound(at, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 0.9f, 1.7f);
            case SQUEAK -> w.playSound(at, Sound.ENTITY_PARROT_AMBIENT, 0.7f, 1.7f);
            case CAKE -> {
                chimes(w, at, Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 1.0f, 1.5f);
                w.spawnParticle(Particle.HEART, at.clone().add(0, 0.9, 0), 4, 0.3, 0.2, 0.3, 0.0);
            }
            case PUPPETS -> {
                w.playSound(at, Sound.ENTITY_VILLAGER_YES, 0.8f, 1.6f);
                w.spawnParticle(Particle.NOTE, at.clone().add(0, 0.8, 0), 5, 0.8, 0.2, 0.2, 1.0);
            }
            case KNOCK -> w.playSound(at, Sound.BLOCK_WOODEN_TRAPDOOR_OPEN, 0.6f, 1.2f);
            default -> {
            }
        }
    }

    private static void chimes(World w, Location at, Sound sound, float low, float high) {
        w.playSound(at, sound, 1.0f, low);
        w.playSound(at, sound, 0.7f, high);
        w.spawnParticle(Particle.NOTE, at.clone().add(0, 0.8, 0), 3, 0.3, 0.2, 0.3, 1.0);
    }

    /** Everything shut again and forgotten (the room closed or changed). */
    void remove() {
        for (String key : List.copyOf(open.keySet())) {
            shut(key);
        }
        open.clear();
        shut.clear();
        covers = HideCovers.NONE;
        planOf = null;
    }

    void left(UUID id) {
        tapAt.remove(id);
    }

    String statusLine() {
        long closed = covers.places().stream().filter(covers::closed).count();
        return "Hiding places: " + covers.places().size() + " (" + closed + " closed now)";
    }
}
