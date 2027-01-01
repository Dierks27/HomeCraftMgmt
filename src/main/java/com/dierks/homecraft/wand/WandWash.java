package com.dierks.homecraft.wand;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import com.dierks.homecraft.wand.WandEffects.Running;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.EntityEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Wolf;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The Bubbles spell on somebody with a spell on them: it washes off. Foam grows all over them, the colours run down into a
 * puddle, and what comes out from under it is as it was before; an animal shakes itself dry. A dancer bows first, Tiny and
 * Giant are their own size again (where there is room for it: {@link WandEffects.Sized#washed}), and a float ends in a
 * pillow of foam.
 *
 * <p>Nothing is taken off here but what the wand put on, and by the same ways it comes off by itself ({@link WandEffects},
 * {@link DanceFloor#bow}). Which spells may be washed off whom is {@link WashRules#may}.
 */
final class WandWash {

    private static final int[] FOAM = {0xFFFFFF, 0xFFFFFF, 0xF2FBFF, 0xFFF0FA, 0xEAF6FF};
    private static final int BLOBS = 24;

    private final WandEffects fx;
    /** Who has foam on them now. */
    private final Set<UUID> foamy = new HashSet<>();

    WandWash(WandEffects fx) {
        this.fx = fx;
    }

    void clear() {
        foamy.clear();
    }

    /** The spells on {@code e} that last, none when it has foam on it already. */
    Set<Spell> on(Entity e) {
        EnumSet<Spell> out = EnumSet.noneOf(Spell.class);
        if (!(e instanceof LivingEntity) || !e.isValid() || e.isDead() || foamy.contains(e.getUniqueId())) {
            return out;
        }
        if (fx.rainbow(e)) {
            out.add(Spell.RAINBOW_SHEEP);
        }
        if (fx.floor().dances(e)) {
            out.add(Spell.DANCE);
        }
        WandEffects.Sized size = fx.sizeOf(e);
        if (size != null) {
            out.add(size.spell);
        }
        if (e instanceof Player p && fx.floats(p)) {
            out.add(Spell.FLOAT);
        }
        return out;
    }

    /** Whether bubbles at {@code e} are for it: a spell is on it, or the foam that takes it off. */
    boolean concerns(Entity e) {
        return foamy.contains(e.getUniqueId()) || !on(e).isEmpty();
    }

    /** Foam over {@code e}, and the spells on it come off. */
    void wash(LivingEntity e) {
        Set<Spell> spells = on(e);
        if (!spells.isEmpty()) {
            foamy.add(e.getUniqueId());
            fx.add(new Foam(e, spells));
        }
    }

    private static ThreadLocalRandom rnd() {
        return ThreadLocalRandom.current();
    }

    /** One blob of foam: where it sits on a body, in its widths and heights from its feet, and how big it is. */
    private record Blob(TextDisplay d, double x, double y, double z, float size) {
    }

    private final class Foam implements Running {
        private final LivingEntity e;
        private final Set<Spell> spells;
        private final int[] tints;
        private final List<Blob> blobs = new ArrayList<>();
        private final World w;
        private boolean off;
        private boolean held;
        /** The beat it began to shake itself, or -1, and the way it stood. */
        private int shakes = -1;
        private float yaw;

        Foam(LivingEntity e, Set<Spell> spells) {
            this.e = e;
            this.spells = spells;
            this.w = e.getWorld();
            this.tints = spells.contains(Spell.RAINBOW_SHEEP)
                    ? WandRules.RAINBOW.stream().filter(c -> c != org.bukkit.DyeColor.CYAN)
                    .mapToInt(c -> c.getColor().asRGB()).toArray()
                    : spells.stream().flatMapToInt(s -> java.util.stream.IntStream.of(s.rgb(), 0xFFFFFF, s.rgb(), 0xFFB3E6))
                    .toArray();
        }

        private double wide() {
            return Math.max(0.35, e.getBoundingBox().getWidthX());
        }

        @Override
        public boolean tick(int beat) {
            if (!e.isValid() || e.isDead() || !e.getWorld().equals(w)) {
                return false;
            }
            if (beat == 0) {
                begin();
            }
            if (beat == 2) {
                blobs.forEach(b -> shape(b, b.size, 0, 8));
            }
            if (beat == WashRules.OFF) {
                off();
            }
            if (beat == WashRules.SLIDES) {
                blobs.forEach(b -> shape(b, 0.02f, (float) (-b.y * e.getHeight()), WashRules.SLIDE));
            }
            if (beat == WashRules.SLIDES + WashRules.SLIDE) {
                clearFoam();
            }
            if (beat % 2 == 0) {
                follow();
            }
            if (beat < WashRules.SLIDES + WashRules.SLIDE && beat % 5 == 0) {
                Location at = e.getLocation().add(0, e.getHeight() * 0.6, 0);
                w.spawnParticle(Particle.BUBBLE_POP, at, 5, wide() * 0.5, e.getHeight() * 0.3, wide() * 0.5, 0.02);
                w.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 0.6f, 1.2f + rnd().nextFloat() * 0.6f);
            }
            run(beat);
            if (spells.contains(Spell.FLOAT) && fx.floats((Player) e) && WashRules.letsGo(up())) {
                fx.unfloat((Player) e); // she is near enough to the foam down there
            }
            return e instanceof Player p ? dry(p, beat) : shake((Mob) e, beat);
        }

        private void begin() {
            Location at = e.getLocation().add(0, e.getHeight() * 0.5, 0);
            w.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 0.45f, 1.5f);
            w.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.8f, 1.5f);
            if (spells.contains(Spell.DANCE)) {
                fx.floor().bow(e);
            } else if (e instanceof Mob m) {
                hold(m);
            }
            boolean self = e instanceof Player;
            for (int i = 0; i < BLOBS && fx.roomFor(1); i++) {
                double a = 2.4 * i; // round and round, evenly
                double y = (i + 0.7) / BLOBS * (self ? 0.72 : 1); // (not before a player's own eyes)
                double r = self ? 0.7 : y > 0.8 ? 0.4 : 0.85; // all round it, and a heap on its back
                float size = (float) ((2.6 + rnd().nextDouble(1.9)) * Math.max(0.7, Math.min(2.2, 0.35 + wide() * 0.9)));
                int tint = FOAM[i % FOAM.length];
                TextDisplay d = fx.show(at, TextDisplay.class, t -> {
                    t.text(Component.text("\u25CF", TextColor.color(tint)));
                    t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                    t.setShadowed(false);
                    t.setBillboard(Display.Billboard.CENTER);
                    t.setTeleportDuration(2);
                    t.setTransformation(sized(0.02f, 0));
                });
                if (d != null) {
                    blobs.add(new Blob(d, Math.cos(a) * r, y, Math.sin(a) * r, size));
                }
            }
            follow();
        }

        private void shape(Blob b, float size, float down, int ticks) {
            b.d.setInterpolationDelay(0);
            b.d.setInterpolationDuration(ticks);
            b.d.setTransformation(sized(size, down));
        }

        private static Transformation sized(float size, float down) {
            return new Transformation(new Vector3f(0, down - 0.12f * size, 0), new AxisAngle4f(),
                    new Vector3f(size, size, size), new AxisAngle4f());
        }

        /** The foam stays on whoever walks off with it. */
        private void follow() {
            Location feet = e.getLocation();
            double wide = wide();
            double tall = e.getHeight();
            for (Blob b : blobs) {
                b.d.teleport(new Location(w, feet.getX() + b.x * wide, feet.getY() + b.y * tall, feet.getZ() + b.z * wide));
            }
        }

        private void clearFoam() {
            blobs.forEach(b -> fx.remove(b.d));
            blobs.clear();
        }

        /** The magic runs down them with the water, stripe after stripe, and away over the ground. */
        private void run(int beat) {
            if (beat < WashRules.RUNS || beat > WashRules.RUN_DRY + 14) {
                return;
            }
            Location feet = e.getLocation();
            double r = wide() * 0.62;
            for (int i = 0; i < tints.length; i++) {
                double high = WashRules.runs(beat, i);
                if (high < 0) {
                    continue;
                }
                Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(tints[i] & 0xFFFFFF), 1.1f);
                double turn = rnd().nextDouble(Math.PI);
                for (int k = 0; k < 5; k++) {
                    double a = turn + Math.PI * 2 * k / 5;
                    double out = high > 0.12 ? r : r * 1.9; // and a puddle at its feet
                    w.spawnParticle(Particle.DUST, feet.getX() + Math.cos(a) * out, feet.getY() + 0.06
                            + high * e.getHeight(), feet.getZ() + Math.sin(a) * out, 1, 0.05, 0.02, 0.05, 0, dust);
                }
            }
            if (beat % 3 == 0) {
                w.spawnParticle(Particle.SPLASH, feet, 4, r, 0.05, r, 0);
            }
        }

        private void off() {
            if (off) {
                return;
            }
            off = true;
            if (spells.contains(Spell.RAINBOW_SHEEP) && e instanceof Sheep s) {
                fx.endRainbow(s);
            }
            WandEffects.Sized size = fx.sizeOf(e);
            if (size != null && spells.contains(size.spell)) {
                size.washed();
            }
            w.playSound(e.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.5f);
        }

        /** It shakes itself dry, as soon as it has bowed. */
        private boolean shake(Mob m, int beat) {
            if (!m.getPassengers().isEmpty()) {
                return beat < WashRules.SLIDES + WashRules.SLIDE; // somebody got on: it is clean without
            }
            if (beat < WashRules.SHAKE_FROM || beat < WashRules.LATEST && fx.floor().dances(m)) {
                return true;
            }
            if (shakes < 0) {
                shakes = beat;
                hold(m);
                yaw = m.getBodyYaw();
                w.playSound(m.getLocation(), Sound.ENTITY_WOLF_SHAKE, 0.9f, 1.2f);
                if (m instanceof Wolf) {
                    m.playEffect(EntityEffect.WOLF_SHAKE);
                }
            }
            int t = beat - shakes;
            if (t < WashRules.SHAKES) {
                if (!(m instanceof Wolf)) {
                    float now = yaw + (float) WashRules.wag(t);
                    m.setRotation(now, 0f);
                    m.setBodyYaw(now);
                }
                Location at = m.getLocation().add(0, m.getHeight() * 0.7, 0);
                w.spawnParticle(Particle.SPLASH, at, 10, wide() * 0.6, m.getHeight() * 0.25, wide() * 0.6, 0.2);
                w.spawnParticle(Particle.FALLING_WATER, at, 3, wide() * 0.8, m.getHeight() * 0.2, wide() * 0.8, 0);
                return true;
            }
            clean(m);
            Sound says = m.getAmbientSound();
            if (says != null) {
                w.playSound(m.getLocation(), says, 0.8f, 1.35f);
            }
            return false;
        }

        /** A player is clean as soon as the foam is gone and their feet are on the ground. */
        private boolean dry(Player p, int beat) {
            if (beat < WashRules.SLIDES + WashRules.SLIDE || beat < WashRules.LATEST && spells.contains(Spell.FLOAT)
                    && up() > 0.1 && !p.isInWater()) {
                return true;
            }
            if (spells.contains(Spell.FLOAT)) {
                fx.unfloat(p);
                Location at = p.getLocation(); // down in a pillow of foam
                w.spawnParticle(Particle.CLOUD, at, 18, 0.6, 0.08, 0.6, 0.02);
                w.spawnParticle(Particle.BUBBLE_POP, at.clone().add(0, 0.2, 0), 20, 0.7, 0.15, 0.7, 0.03);
                w.playSound(at, Sound.BLOCK_WOOL_FALL, 0.9f, 1.1f);
            }
            clean(p);
            return false;
        }

        /** How far over the ground they are (blocks): up to a little more than it matters. */
        private double up() {
            RayTraceResult hit = w.rayTraceBlocks(e.getLocation().add(0, 0.05, 0), new Vector(0, -1, 0), WashRules.DROPS + 2,
                    FluidCollisionMode.ALWAYS, true);
            return hit == null ? WashRules.DROPS + 2 : Math.max(0, e.getLocation().getY() - hit.getHitPosition().getY());
        }

        private void clean(LivingEntity t) {
            Location at = t.getLocation().add(0, t.getHeight() * 0.6, 0);
            w.spawnParticle(Particle.WAX_OFF, at, 14, wide() * 0.5, t.getHeight() * 0.35, wide() * 0.5, 0);
            w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.8f);
            if (t instanceof Mob) {
                w.spawnParticle(Particle.HEART, t.getLocation().add(0, t.getHeight() + 0.3, 0), 2, 0.25, 0.1, 0.25, 0);
            }
        }

        /** It stands still for its bath. One that sits sits on. */
        private void hold(Mob m) {
            if (!held && !(m instanceof Sittable s && s.isSitting())) {
                held = true;
                Bukkit.getMobGoals().addGoal(m, -1, new Still(m));
            }
            m.getPathfinder().stopPathfinding();
        }

        /** Whatever ended it: the spells are off, and the foam is gone. */
        @Override
        public void end() {
            try {
                if (e.isValid()) {
                    off();
                }
                if (held) {
                    Bukkit.getMobGoals().removeGoal((Mob) e, Still.KEY);
                }
            } finally {
                foamy.remove(e.getUniqueId());
                clearFoam();
            }
        }
    }

    /** Standing still, before everything else it might want. */
    private record Still(Mob mob) implements Goal<Mob> {
        static final GoalKey<Mob> KEY = GoalKey.of(Mob.class, new NamespacedKey(WandKeys.NAMESPACE, "wash_still"));

        @Override
        public boolean shouldActivate() {
            return true;
        }

        @Override
        public GoalKey<Mob> getKey() {
            return KEY;
        }

        @Override
        public EnumSet<GoalType> getTypes() {
            return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
        }
    }
}
