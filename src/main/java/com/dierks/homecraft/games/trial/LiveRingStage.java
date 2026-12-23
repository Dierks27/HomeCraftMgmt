package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.util.Bedrock;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * {@link RingGuide}'s lights on the server: vanilla blocks and one vanilla letter in display entities, so they look
 * the same with the resource pack and without it. Each is the game's own entity ({@link WorldEntities#tag}), hidden
 * from everyone as it spawns and then shown to its flyer. A light is decoration: whatever fails here costs a light,
 * never a flight.
 */
final class LiveRingStage implements RingGuide.Stage {

    /** The colour to follow: no sky, cloud or land has it. The rainbow's magenta ring comes nearest, unlit. */
    static final int PINK = 0xFF2BD6;
    private static final Color FOLLOW = Color.fromRGB(PINK);
    /** Pinks no ring is built of, strong enough without the glow too (a shader may leave it out). */
    static final Material NEXT = Material.BRAIN_CORAL_BLOCK;
    static final Material AFTER = Material.PINK_CONCRETE;
    /** The ring after next glows as well, or a short view's fog hides it (100 to 200 blocks off), but in a dull shade. */
    private static final Color LATER = Color.fromRGB(0xA8689F);
    /** Seen from this many times a display's 64 blocks. */
    private static final float VIEW = 8f;
    /** A flyer farther than this from the anchor gets a new one (Paper sends displays 128 blocks far as shipped). */
    private static final double REACH = 96;
    private static final double FLARE = 1.35;
    private static final double BEAT = 1.18;

    private static final String ARROW = "⬆";
    private static final float ARROW_SIZE = 3.6f;
    /** The letter's middle over its line's foot, in blocks at size 1. */
    private static final float ARROW_MIDDLE = 0.14f;

    /** The trail's sparks: from this far before the eyes, this far apart, this many at most. */
    private static final double TRAIL_FROM = 7;
    private static final double TRAIL_STEP = 4;
    private static final int TRAIL_MOST = 12;

    private final TimeTrials trials;

    LiveRingStage(TimeTrials trials) {
        this.trials = trials;
    }

    private Plugin plugin() {
        return trials.games().plugin();
    }

    @Override
    public RingGuide.Light light(Player p, Point anchor, RingWay.Hoop ring, boolean next) {
        Hoop light = new Hoop(p, anchor, ring, next);
        return light.spawn() ? light : null;
    }

    @Override
    public RingGuide.Arrow arrow(Player p) {
        TextDisplay td = spawn(p, p.getLocation(), TextDisplay.class, d -> {
            d.text(Component.text(ARROW, TextColor.color(PINK)));
            d.setBillboard(Display.Billboard.CENTER); // turned with the flyer's own view: it stays where it is on the screen
            d.setSeeThrough(true);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(0));
            d.setInterpolationDuration(RingGuide.TURN_EVERY + 1);
            d.setTransformation(pose(90));
        }, true);
        return td == null ? null : new Pointer(p, td);
    }

    @Override
    public void through(Player p) {
        decorate(() -> {
            Location eye = p.getEyeLocation();
            Location ahead = eye.add(eye.getDirection().multiply(4));
            p.spawnParticle(Particle.FIREWORK, ahead, 24, 1.2, 1.2, 1.2, 0.08);
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.4f);
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.2f);
        });
    }

    @Override
    public void past(Player p) {
        TimeTrials.title(p, "", "&dTurn back!", 30);
        decorate(() -> p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1f, 1.2f));
        GamesService games = trials.games();
        games.later(trials, 5, () -> decorate(() -> p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO,
                1f, 0.8f)));
    }

    @Override
    public void trail(Player p, Point eye, Point to) {
        decorate(() -> {
            double d = eye.distance(to);
            Particle.DustOptions dust = new Particle.DustOptions(FOLLOW, 1.6f);
            for (int i = 0; i < TRAIL_MOST; i++) {
                double at = TRAIL_FROM + i * TRAIL_STEP;
                if (at >= d) {
                    return;
                }
                Point x = Geometry.along(eye, to, at / d);
                p.spawnParticle(Particle.DUST, x.x(), x.y(), x.z(), 1, 0, 0, 0, 0, dust, true);
            }
        });
    }

    @Override
    public void dust(Player p, RingWay.Hoop ring) {
        decorate(() -> {
            Particle.DustOptions dust = new Particle.DustOptions(FOLLOW, 4f);
            Quaternionf stand = new Quaternionf().rotateY((float) Math.toRadians(ring.yaw()));
            for (int i = 0; i < 16; i++) {
                double a = 2 * Math.PI * i / 16;
                Vector3f v = stand.transform(new Vector3f((float) (ring.radius() * Math.cos(a)),
                        (float) (ring.radius() * Math.sin(a)), 0));
                p.spawnParticle(Particle.DUST, ring.at().x() + v.x, ring.at().y() + v.y, ring.at().z() + v.z, 1,
                        0, 0, 0, 0, dust, true);
            }
        });
    }

    @Override
    public boolean draws(Player p) {
        return !Bedrock.is(p);
    }

    @Override
    public double reach(Player p) {
        return Math.max(32, Math.min(REACH, p.getViewDistance() * 16 - 24));
    }

    @Override
    public List<Player> riding(Player p) {
        List<Player> out = new ArrayList<>();
        for (Player q : p.getWorld().getPlayers()) {
            if (q != p && q.getGameMode() == GameMode.SPECTATOR && p.equals(q.getSpectatorTarget())) {
                out.add(q);
            }
        }
        return out;
    }

    /**
     * One display for {@code p}'s eyes only: hidden before anyone is sent it, never saved, always fully lit. A
     * {@code carried} one rides the flyer, so it never trails behind at any speed; it is mounted before it is shown,
     * as a 26.3 server tells a player what they carry only together with the thing itself.
     */
    private <T extends Display> T spawn(Player p, Location at, Class<T> kind, Consumer<T> more, boolean carried) {
        try {
            World w = at.getWorld();
            if (w == null || !w.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                return null;
            }
            T made = w.spawn(at, kind, d -> {
                d.setVisibleByDefault(false);
                WorldEntities.tag(d, trials, p.getUniqueId());
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(VIEW);
                more.accept(d);
            });
            if (carried && !p.addPassenger(made)) {
                made.remove();
                return null;
            }
            p.showEntity(plugin(), made);
            return made;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static void decorate(Runnable what) {
        try {
            what.run();
        } catch (RuntimeException | LinkageError ignored) {
            // a sparkle or a sound: the flight goes on without it
        }
    }

    /**
     * The arrow {@code steer} degrees round its oval, pointing outward, in the flyer's own view. What a player carries
     * sits 0.2 over their eyes, so the oval does too: the lines under the crosshair stay clear of the arrow.
     */
    static Transformation pose(double steer) {
        double a = Math.toRadians(steer);
        Quaternionf turn = new Quaternionf().rotateZ((float) (a - Math.PI / 2));
        Vector3f middle = turn.transform(new Vector3f(0, ARROW_MIDDLE * ARROW_SIZE, 0));
        Vector3f place = new Vector3f((float) (RingWay.OVAL_X * Math.cos(a)),
                (float) (RingWay.OVAL_Y * Math.sin(a)), -RingWay.AHEAD).sub(middle);
        return new Transformation(place, turn, new Vector3f(ARROW_SIZE), new Quaternionf());
    }

    /** What {@link Hoop} and {@link Pointer} share: who sees their entities. */
    private abstract class Shown {
        final Player flyer;
        private final Set<UUID> guests = new HashSet<>();

        Shown(Player flyer) {
            this.flyer = flyer;
        }

        abstract List<? extends Entity> parts();

        public void share(List<Player> riding) {
            Set<UUID> now = new HashSet<>();
            for (Player q : riding) {
                now.add(q.getUniqueId());
                if (guests.add(q.getUniqueId())) {
                    parts().forEach(e -> q.showEntity(plugin(), e));
                }
            }
            guests.removeIf(id -> {
                if (now.contains(id)) {
                    return false;
                }
                Player q = plugin().getServer().getPlayer(id);
                if (q != null) {
                    parts().forEach(e -> q.hideEntity(plugin(), e));
                }
                return true;
            });
        }

        public void remove() {
            parts().forEach(Entity::remove);
        }
    }

    /** The bars round one ring. */
    private final class Hoop extends Shown implements RingGuide.Light {
        private final Point anchor;
        private final RingWay.Hoop ring;
        private final boolean next;
        private final List<BlockDisplay> bars = new ArrayList<>();

        Hoop(Player flyer, Point anchor, RingWay.Hoop ring, boolean next) {
            super(flyer);
            this.anchor = anchor;
            this.ring = ring;
            this.next = next;
        }

        boolean spawn() {
            Location at = new Location(flyer.getWorld(), anchor.x(), anchor.y(), anchor.z());
            BlockData look = (next ? NEXT : AFTER).createBlockData();
            for (RingWay.Bar b : RingWay.bars(ring, anchor, next, 1)) {
                BlockDisplay made = LiveRingStage.this.spawn(flyer, at, BlockDisplay.class, d -> {
                    d.setBlock(look);
                    d.setTransformation(as(b));
                    d.setGlowing(true); // no fog and no hill hides an outline
                    d.setGlowColorOverride(next ? FOLLOW : LATER);
                }, false);
                if (made == null) {
                    remove();
                    return false;
                }
                bars.add(made);
            }
            return true;
        }

        @Override
        List<? extends Entity> parts() {
            return bars;
        }

        @Override
        public boolean up() {
            BlockDisplay one = bars.get(0);
            return one.isValid() && one.getTrackedBy().contains(flyer);
        }

        @Override
        public void flare() {
            bars.forEach(d -> d.setGlowColorOverride(Color.WHITE));
            grow(FLARE, RingGuide.FLARE_FOR - 2);
        }

        @Override
        public void beat(boolean wide) {
            grow(wide ? BEAT : 1, RingGuide.BEAT_EVERY);
        }

        private void grow(double to, int ticks) {
            List<RingWay.Bar> want = RingWay.bars(ring, anchor, next, to);
            for (int i = 0; i < bars.size(); i++) {
                BlockDisplay d = bars.get(i);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(ticks);
                d.setTransformation(as(want.get(i)));
            }
        }

        private static Transformation as(RingWay.Bar b) {
            return new Transformation(b.place(), b.turn(), b.size(), new Quaternionf());
        }
    }

    /** The arrow, carried by its flyer. */
    private final class Pointer extends Shown implements RingGuide.Arrow {
        private final TextDisplay text;

        Pointer(Player flyer, TextDisplay text) {
            super(flyer);
            this.text = text;
        }

        @Override
        List<? extends Entity> parts() {
            return List.of(text);
        }

        @Override
        public boolean up() {
            return text.isValid() && flyer.equals(text.getVehicle());
        }

        @Override
        public void point(double steer) {
            text.setInterpolationDelay(0);
            text.setTransformation(pose(steer));
        }
    }
}
