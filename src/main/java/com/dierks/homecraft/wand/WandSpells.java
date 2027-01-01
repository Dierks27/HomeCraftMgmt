package com.dierks.homecraft.wand;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.farm.FarmService;
import com.dierks.homecraft.food.farm.Plant;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.wand.WandEffects.Running;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * What each spell does ({@link Spell}). Every one is a picture, a sound or a gentle nudge: particles, display entities
 * that fade ({@link WandEffects}), a harmless firework, a hop. The ones that change something ask first
 * ({@link WandRules#mayTouch}): Grow where the caster could build, Rainbow Sheep, a dance and a size on an animal
 * likewise, and each of those that last puts itself back.
 *
 * <p>Nothing here places a block, drops an item or hurts anything; no spell does anything to another player beyond
 * sparkles around them. Whether a cast may happen at all (a game, the world, the cooldown) is decided before this is
 * called ({@link WandService#cast}).
 */
final class WandSpells {

    /** What a cast came to. */
    enum Outcome {
        /** It did its thing: the cooldown starts and it counts toward a quest. */
        DONE,
        /**
         * It put something back (a size cast again): the cooldown starts, and a quest counts it too. She cast the
         * spell and saw it work; a star that only lights for every other Tiny would tell a child who can't read that
         * half her casts were wrong.
         */
        UNDONE,
        /** There was nothing for it to do here (no sheep, no crop, no room, not allowed): a soft puff. */
        FIZZLE
    }

    /** How far a spell reaches (blocks). */
    static final double REACH = 14;
    /** How far Grow reaches: an arm's length, as bone meal. */
    static final double GROW_REACH = 6;

    /** The crops Grow grows a stage (a real change, so only these and only where the caster could build). */
    static final Set<Material> CROPS = Set.of(Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS,
            Material.MELON_STEM, Material.PUMPKIN_STEM, Material.NETHER_WART, Material.COCOA,
            Material.SWEET_BERRY_BUSH, Material.TORCHFLOWER_CROP);
    /**
     * What Bloom's flowers come up on: the ground of every place she is likely to stand outdoors (grass, a beach, a
     * snowfield), so the quest that asks for Bloom can be done wherever the wand works. Never farmland.
     */
    static final Set<Material> SOIL = Set.of(Material.GRASS_BLOCK, Material.MOSS_BLOCK, Material.PODZOL,
            Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT, Material.MYCELIUM, Material.PALE_MOSS_BLOCK,
            Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.MUD, Material.SNOW_BLOCK);
    /** What may already stand where a Bloom flower comes up (nothing is replaced: the flower is only a picture). */
    static final Set<Material> COVER = Set.of(Material.SHORT_GRASS, Material.FERN, Material.SNOW,
            Material.SHORT_DRY_GRASS, Material.LEAF_LITTER);
    /** Bloom's flowers (pink ones twice: it is a princess's wand). */
    static final List<Material> FLOWERS = List.of(Material.PINK_TULIP, Material.ALLIUM, Material.POPPY,
            Material.DANDELION, Material.CORNFLOWER, Material.OXEYE_DAISY, Material.AZURE_BLUET,
            Material.BLUE_ORCHID, Material.RED_TULIP, Material.ORANGE_TULIP, Material.WHITE_TULIP,
            Material.LILY_OF_THE_VALLEY, Material.PINK_TULIP, Material.PINK_PETALS);

    private final HomeCraftManagement plugin;
    private final WandService wand;
    private final WandEffects fx;
    /** The blocks a Bloom flower stands on now (so a second cast doesn't plant one inside another). */
    private final Set<Long> blooming = new HashSet<>();
    /** The Blooms that stand now. */
    private final List<Bed> beds = new ArrayList<>();
    /** Each caster's one rainbow: a new one takes the old one's place, so they never pile up. */
    private final java.util.Map<java.util.UUID, Object> bows = new java.util.HashMap<>();

    /** Whose press has washed something other than themselves, and when it was last heard of (ms). */
    private final java.util.Map<java.util.UUID, Long> washed = new java.util.HashMap<>();

    WandSpells(HomeCraftManagement plugin, WandService wand, WandEffects fx) {
        this.plugin = plugin;
        this.wand = wand;
        this.fx = fx;
    }

    /** One Bloom's flowers: where they are, and whether bubbles have washed them off. */
    private static final class Bed {
        final Location middle;
        boolean washed;

        Bed(Location middle) {
            this.middle = middle;
        }
    }

    void clear() {
        blooming.clear();
        beds.clear();
        bows.clear();
        washed.clear();
    }

    /** A player left: their rainbow goes out, and their finger is off the button. */
    void left(java.util.UUID player) {
        bows.remove(player);
        washed.remove(player);
    }

    private static ThreadLocalRandom rnd() {
        return ThreadLocalRandom.current();
    }

    // ---- where she points --------------------------------------------------------------------------------------------

    /**
     * Where a cast points.
     *
     * @param eye    the caster's eyes
     * @param dir    the way they look
     * @param tip    the wand's tip, a little in front and to the side
     * @param ground the solid block the look ends on, or null (the sky)
     * @param point  where the look ends: on the animal, on the block, or {@link #REACH} away in the air
     * @param target the living thing pointed at, or null
     */
    record Aim(Location eye, Vector dir, Location tip, Block ground, Location point, LivingEntity target) {
    }

    Aim aim(Player p, Entity hint) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        World w = p.getWorld();
        RayTraceResult hit = null;
        try {
            hit = w.rayTraceBlocks(eye, dir, REACH, FluidCollisionMode.NEVER, true);
        } catch (RuntimeException ignored) {
            // no ray: the open air
        }
        double reach = hit == null ? REACH : Math.min(REACH, hit.getHitPosition().distance(eye.toVector()));
        // An armor stand is furniture or floating words (a grave's name, a hologram), never somebody a spell is cast at:
        // the ray goes through it, so the words over a grave don't swallow a spell meant for the sky.
        LivingEntity target = hint instanceof LivingEntity l && !(l instanceof ArmorStand) && l.isValid()
                && l.getWorld().equals(w) && l.getLocation().distanceSquared(eye) <= REACH * REACH ? l : null;
        if (target == null) {
            try {
                RayTraceResult seen = w.rayTraceEntities(eye, dir, reach, 0.35, e -> e != p
                        && e instanceof LivingEntity && !(e instanceof ArmorStand)
                        && !(e instanceof Player o && (o.getGameMode()
                        == GameMode.SPECTATOR || !p.canSee(o))));
                target = seen != null && seen.getHitEntity() instanceof LivingEntity l ? l : null;
            } catch (RuntimeException ignored) {
                // nobody
            }
        }
        Location point;
        if (target != null) {
            point = target.getLocation().add(0, target.getHeight() * 0.6, 0);
        } else if (hit != null) {
            point = hit.getHitPosition().toLocation(w);
        } else {
            point = eye.clone().add(dir.clone().multiply(REACH));
        }
        Vector right = new Vector(-dir.getZ(), 0, dir.getX());
        if (right.lengthSquared() > 1.0e-6) {
            right.normalize();
        }
        Location tip = eye.clone().add(dir.clone().multiply(0.7)).add(right.multiply(0.3)).add(0, -0.25, 0);
        return new Aim(eye, dir, tip, hit == null ? null : hit.getHitBlock(), point, target);
    }

    // ---- the cast ----------------------------------------------------------------------------------------------------

    Outcome cast(Player p, Spell spell, Entity hint) {
        Aim aim = aim(p, hint);
        return switch (spell) {
            case SPARKLE -> sparkle(p, aim);
            case BUBBLES -> bubbles(p, aim);
            case BLOOM -> bloom(p, aim);
            case BUTTERFLIES -> butterflies(p, aim);
            case FIREWORKS -> fireworks(p, aim);
            case RAINBOW_SHEEP -> rainbowSheep(p, aim);
            case FLOAT -> floaty(p);
            case HAPPY_HOP -> happyHop(p, aim);
            case GROW -> grow(p, hint);
            case SNOW -> snow(p, aim);
            case RAINBOW -> rainbow(p);
            case TINY, GIANT -> size(p, spell, aim);
            case DANCE -> dance(p, aim);
        };
    }

    /** Nothing to do here: a little grey puff at the wand's tip and a soft hiss, for the caster alone. */
    void fizzle(Player p) {
        Aim aim = aim(p, null);
        p.spawnParticle(Particle.SMOKE, aim.tip(), 6, 0.08, 0.08, 0.08, 0.01);
        p.playSound(aim.tip(), Sound.BLOCK_FIRE_EXTINGUISH, 0.18f, 1.9f);
    }

    /** A size coming off: a little white puff, heard nearby. */
    static void puff(LivingEntity e) {
        try {
            Location at = e.getLocation().add(0, e.getHeight() * 0.5, 0);
            e.getWorld().spawnParticle(Particle.POOF, at, 10, 0.25, 0.3, 0.25, 0.02);
            e.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.6f, 1.2f);
        } catch (RuntimeException ignored) {
            // cosmetic
        }
    }

    private static void chime(Location at, float pitch) {
        at.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, pitch);
    }

    private static Particle.DustOptions dust(int rgb, float size) {
        return new Particle.DustOptions(Color.fromRGB(rgb & 0xFFFFFF), size);
    }

    // ---- Sparkle -----------------------------------------------------------------------------------------------------

    private Outcome sparkle(Player p, Aim aim) {
        World w = p.getWorld();
        Vector path = aim.point().toVector().subtract(aim.tip().toVector());
        double length = Math.max(0.5, path.length());
        Vector step = path.clone().multiply(0.45 / length);
        int points = (int) Math.ceil(length / 0.45);
        Location at = aim.tip().clone();
        chime(aim.tip(), 1.3f + rnd().nextFloat() * 0.6f);
        fx.add(new Running() {
            int drawn;

            @Override
            public boolean tick(int beat) {
                for (int i = 0; i < 8 && drawn < points; i++, drawn++) {
                    at.add(step);
                    w.spawnParticle(Particle.END_ROD, at, 1, 0.04, 0.04, 0.04, 0.0);
                    if (drawn % 2 == 0) {
                        w.spawnParticle(Particle.WAX_ON, at, 1, 0.12, 0.12, 0.12, 0.0);
                    }
                    if (drawn % 3 == 0) {
                        w.spawnParticle(Particle.ELECTRIC_SPARK, at, 1, 0.1, 0.1, 0.1, 0.0);
                    }
                }
                if (drawn < points) {
                    return true;
                }
                w.spawnParticle(Particle.END_ROD, at, 14, 0.1, 0.1, 0.1, 0.07);
                w.spawnParticle(Particle.WAX_ON, at, 10, 0.35, 0.35, 0.35, 0.0);
                w.spawnParticle(Particle.FIREWORK, at, 8, 0.1, 0.1, 0.1, 0.05);
                chime(at, 1.9f);
                return false;
            }

            @Override
            public void end() {
                // particles only: nothing to take away
            }
        });
        return Outcome.DONE;
    }

    // ---- Bubbles -----------------------------------------------------------------------------------------------------

    private static final int[] BUBBLE_TINTS = {0xBFEFFF, 0xFFFFFF, 0xD9C8FF, 0xFFD1E8, 0xC8FFF0};

    private Outcome bubbles(Player p, Aim aim) {
        World w = p.getWorld();
        Location washed = wand.settings().bubblesWash() ? wash(p, aim) : null;
        Location from = washed != null ? washed : aim.target() != null || aim.eye().distance(aim.point()) < 5 ? aim.point().clone()
                : aim.eye().clone().add(aim.dir().clone().multiply(4));
        w.playSound(from, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.7f, 1.6f);
        w.spawnParticle(Particle.BUBBLE_POP, from, 12, 0.5, 0.4, 0.5, 0.02);
        if (!fx.roomFor(9)) {
            w.spawnParticle(Particle.BUBBLE_POP, from.clone().add(0, 1, 0), 30, 0.8, 0.8, 0.8, 0.05);
            return Outcome.DONE;
        }
        List<TextDisplay> made = new ArrayList<>();
        List<Location> goals = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            Location at = from.clone().add(rnd().nextDouble(-0.9, 0.9), rnd().nextDouble(-0.3, 0.5),
                    rnd().nextDouble(-0.9, 0.9));
            float size = 0.9f + rnd().nextFloat() * 1.6f;
            int tint = BUBBLE_TINTS[rnd().nextInt(BUBBLE_TINTS.length)];
            TextDisplay bubble = fx.show(at, TextDisplay.class, d -> {
                d.text(Component.text("\u25CB", TextColor.color(tint)));
                d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                d.setShadowed(false);
                d.setBillboard(Display.Billboard.CENTER);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(40 + rnd().nextInt(15));
                d.setTransformation(new Transformation(new Vector3f(0, -0.12f * size, 0), new AxisAngle4f(),
                        new Vector3f(size, size, size), new AxisAngle4f()));
            });
            if (bubble != null) {
                made.add(bubble);
                goals.add(at.clone().add(rnd().nextDouble(-1.4, 1.4), 2.2 + rnd().nextDouble(2.2),
                        rnd().nextDouble(-1.4, 1.4)));
            }
        }
        fx.add(new Running() {
            @Override
            public boolean tick(int beat) {
                if (beat == 2) {
                    for (int i = 0; i < made.size(); i++) {
                        made.get(i).teleport(goals.get(i));
                    }
                }
                if (beat < 44) {
                    return true;
                }
                // they pop one after another
                int i = beat - 44;
                if (i < made.size()) {
                    TextDisplay b = made.get(i);
                    Location at = goals.get(i);
                    w.spawnParticle(Particle.BUBBLE_POP, at, 3, 0.1, 0.1, 0.1, 0.01);
                    w.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 0.5f, 1.2f + rnd().nextFloat() * 0.6f);
                    fx.remove(b);
                }
                return i < made.size();
            }

            @Override
            public void end() {
                for (TextDisplay b : made) {
                    fx.remove(b);
                }
            }
        });
        return Outcome.DONE;
    }

    /** Whether the bubbles of {@code p} may wash something off {@code e}. */
    boolean mayWash(Player p, Entity e) {
        return wand.settings().bubblesWash() && e != null && fx.wash().concerns(e)
                && !(e instanceof Player o && (o.getGameMode() == GameMode.SPECTATOR || !p.canSee(o)))
                && WashRules.may(e instanceof Player, wand.canBuild(p, e.getLocation()), builder(p));
    }

    /** Whether this click of {@code p}'s is still the press that has washed something other than themselves; if so, it goes on. */
    boolean stillWashes(Player p) {
        long now = System.currentTimeMillis();
        if (!WandRules.samePress(washed.get(p.getUniqueId()), now)) {
            washed.remove(p.getUniqueId());
            return false;
        }
        washed.put(p.getUniqueId(), now);
        return true;
    }

    /**
     * Whatever spell is where she points is washed off: who she points at or just beside, whoever with a spell on them
     * stands right next to that one, she herself when she points at nobody, and Bloom's flowers and the wand's snow on the
     * ground she looks at. @return where the bubbles go, or null when there is no spell to wash off
     */
    private Location wash(Player p, Aim aim) {
        LivingEntity meant = mayWash(p, aim.target()) ? aim.target() : enchanted(p, aim);
        if (meant == null) {
            boolean rinsed = aim.ground() != null && rinse(p, aim);
            boolean still = stillWashes(p);
            if (rinsed) {
                washed.put(p.getUniqueId(), System.currentTimeMillis());
            }
            if (!WashRules.herself(mayWash(p, p), aim.target() != null, rinsed || still)) {
                return rinsed ? aim.point().clone().add(0, 0.5, 0) : null;
            }
            meant = p;
        } else {
            washed.put(p.getUniqueId(), System.currentTimeMillis());
        }
        List<LivingEntity> all = new ArrayList<>(List.of(meant));
        for (Entity e : meant.getNearbyEntities(WashRules.BESIDE, WashRules.BESIDE, WashRules.BESIDE)) {
            if (e != p && all.size() < WashRules.MOST && e instanceof LivingEntity l && mayWash(p, l)) {
                all.add(l);
            }
        }
        all.forEach(fx.wash()::wash);
        return meant.getLocation().add(0, meant.getHeight() * 0.6, 0);
    }

    /** The one with a spell on it that she points nearly at: what her bubbles are for. */
    private LivingEntity enchanted(Player p, Aim aim) {
        Vector eye = aim.eye().toVector();
        LivingEntity best = null;
        double least = 1;
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (!(e instanceof LivingEntity l) || !fx.wash().concerns(e)) {
                continue;
            }
            Vector to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(aim.dir());
            if (along < 0.2 || along > REACH) {
                continue;
            }
            double off = Math.max(0, to.subtract(aim.dir().clone().multiply(along)).length() - e.getWidth() / 2)
                    / WashRules.near(along);
            if (off < least && p.hasLineOfSight(e) && mayWash(p, e)) {
                least = off;
                best = l;
            }
        }
        return best;
    }

    /** The bubbles come down on the ground she looks at: magic flowers fold up, and the wand's snow melts. @return whether any did */
    private boolean rinse(Player p, Aim aim) {
        boolean any = false;
        for (Bed bed : beds) {
            if (!bed.washed && bed.middle.getWorld().equals(p.getWorld()) && bed.middle.distance(aim.point()) < 3.2) {
                bed.washed = true;
                any = true;
            }
        }
        return plugin.angels() != null && plugin.angels().rinsed(p, aim.ground()) || any;
    }

    // ---- Bloom -------------------------------------------------------------------------------------------------------

    private static long key(Block b) {
        return b.getWorld().getUID().getLeastSignificantBits() * 31 + b.getBlockKey();
    }

    private Outcome bloom(Player p, Aim aim) {
        Block ground = aim.ground();
        if (ground == null || !fx.roomFor(7)) {
            return Outcome.FIZZLE;
        }
        World w = p.getWorld();
        List<Block> spots = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 1; dy >= -1; dy--) {
                    Block soil = ground.getRelative(dx, dy, dz);
                    Block above = soil.getRelative(0, 1, 0);
                    if (SOIL.contains(soil.getType()) && (above.getType().isAir() || COVER.contains(above.getType()))
                            && !blooming.contains(key(above))) {
                        spots.add(above);
                        break;
                    }
                }
            }
        }
        if (spots.isEmpty()) {
            return Outcome.FIZZLE;
        }
        java.util.Collections.shuffle(spots, rnd());
        int life = wand.settings().bloomSeconds() * 20;
        List<BlockDisplay> flowers = new ArrayList<>();
        List<Float> sizes = new ArrayList<>();
        List<Long> taken = new ArrayList<>();
        for (Block spot : spots.subList(0, Math.min(7, spots.size()))) {
            BlockData flower = FLOWERS.get(rnd().nextInt(FLOWERS.size())).createBlockData();
            float size = 0.8f + rnd().nextFloat() * 0.35f;
            BlockDisplay d = fx.show(spot.getLocation(), BlockDisplay.class, e -> {
                e.setBlock(flower);
                e.setTransformation(flowerAt(0.02f));
            });
            if (d != null) {
                flowers.add(d);
                sizes.add(size);
                taken.add(key(spot));
                blooming.add(key(spot));
            }
        }
        if (flowers.isEmpty()) {
            return Outcome.FIZZLE;
        }
        Location centre = ground.getLocation().add(0.5, 1.2, 0.5);
        w.playSound(centre, Sound.BLOCK_GRASS_PLACE, 0.8f, 1.3f);
        chime(centre, 1.5f);
        w.spawnParticle(Particle.CHERRY_LEAVES, centre.clone().add(0, 1.2, 0), 24, 1.6, 0.5, 1.6, 0.0);
        w.spawnParticle(Particle.HAPPY_VILLAGER, centre, 14, 1.6, 0.3, 1.6, 0.0);
        Bed bed = new Bed(centre);
        beds.add(bed);
        fx.add(new Running() {
            int end = life;

            @Override
            public boolean tick(int beat) {
                if (bed.washed && beat > 12 && beat < end - 32) {
                    end = beat + 32; // when the bubbles have come down on them
                    w.playSound(centre, Sound.ENTITY_GENERIC_SPLASH, 0.4f, 1.6f);
                }
                if (beat == end - 12 && bed.washed) {
                    for (BlockDisplay d : flowers) {
                        w.spawnParticle(Particle.BUBBLE_POP, d.getLocation().add(0.5, 0.5, 0.5), 6, 0.2, 0.25, 0.2, 0.02);
                    }
                    w.playSound(centre, Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 0.9f, 1.3f);
                }
                if (beat == 2 || beat == end - 12) {
                    boolean up = beat == 2;
                    for (int i = 0; i < flowers.size(); i++) {
                        BlockDisplay d = flowers.get(i);
                        d.setInterpolationDelay(0);
                        d.setInterpolationDuration(up ? 10 : 12);
                        d.setTransformation(flowerAt(up ? sizes.get(i) : 0.02f));
                    }
                }
                return beat < end;
            }

            @Override
            public void end() {
                beds.remove(bed);
                for (BlockDisplay d : flowers) {
                    fx.remove(d);
                }
                taken.forEach(blooming::remove);
            }
        });
        return Outcome.DONE;
    }

    /** A flower at {@code size}, standing on the middle of its block. */
    private static Transformation flowerAt(float size) {
        float in = 0.5f - size / 2;
        return new Transformation(new Vector3f(in, 0, in), new AxisAngle4f(), new Vector3f(size, size, size),
                new AxisAngle4f());
    }

    // ---- Butterflies -------------------------------------------------------------------------------------------------

    private static final int[] BUTTERFLY_TINTS = {0xFF7FBF, 0x5BB8FF, 0xFFD23B};

    private Outcome butterflies(Player p, Aim aim) {
        World w = p.getWorld();
        Location anchor = aim.target() != null || aim.eye().distance(aim.point()) < 7 ? aim.point().clone()
                : aim.eye().clone().add(aim.dir().clone().multiply(5));
        anchor.add(0, 0.8, 0);
        // the painted butterflies are for eyes that draw HCM's pack; anyone else near gets coloured motes instead
        List<Player> pack = new ArrayList<>();
        List<Player> plain = new ArrayList<>();
        for (Player near : w.getPlayers()) {
            if (near.getLocation().distanceSquared(anchor) <= 48 * 48) {
                (wand.draws(near) ? pack : plain).add(near);
            }
        }
        int n = 6;
        List<ItemDisplay> made = new ArrayList<>();
        List<Integer> tints = new ArrayList<>();
        List<Location> at = new ArrayList<>();
        boolean entities = !pack.isEmpty() && fx.roomFor(n);
        for (int i = 0; i < n; i++) {
            int kind = i % WandArt.BUTTERFLIES.size();
            Location start = aim.tip().clone();
            at.add(start);
            tints.add(BUTTERFLY_TINTS[kind]);
            if (!entities) {
                continue;
            }
            ItemStack picture = new ItemStack(Material.PAPER);
            picture.setData(DataComponentTypes.ITEM_MODEL, Key.key(WandArt.modelId(WandArt.BUTTERFLIES.get(kind))));
            ItemDisplay d = fx.showTo(pack, start, ItemDisplay.class, e -> {
                e.setItemStack(picture);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                e.setBillboard(Display.Billboard.CENTER);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTeleportDuration(12);
                e.setTransformation(wings(0.55f, 0.55f));
            });
            if (d != null) {
                made.add(d);
            }
        }
        w.playSound(anchor, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 0.6f, 1.6f);
        chime(aim.tip(), 1.7f);
        List<Player> motes = entities ? plain : new ArrayList<>(w.getPlayers());
        int life = 160;
        fx.add(new Running() {
            @Override
            public boolean tick(int beat) {
                if (beat % 12 == 1) {
                    for (int i = 0; i < n; i++) {
                        Location to = anchor.clone().add(rnd().nextDouble(-2.4, 2.4), rnd().nextDouble(-0.8, 1.4),
                                rnd().nextDouble(-2.4, 2.4));
                        at.set(i, to);
                        if (i < made.size()) {
                            made.get(i).teleport(to);
                        }
                    }
                }
                if (beat % 4 == 0) {
                    boolean open = beat % 8 == 0;
                    boolean last = beat >= life - 8;
                    for (ItemDisplay d : made) {
                        d.setInterpolationDelay(0);
                        d.setInterpolationDuration(4);
                        d.setTransformation(last ? wings(0.02f, 0.02f) : wings(open ? 0.55f : 0.16f, 0.55f));
                    }
                    for (Player viewer : motes) {
                        if (!viewer.isOnline() || !viewer.getWorld().equals(w)) {
                            continue;
                        }
                        for (int i = 0; i < n; i++) {
                            viewer.spawnParticle(Particle.DUST, at.get(i), 2, 0.12, 0.12, 0.12, 0.0,
                                    dust(tints.get(i), 1.1f));
                        }
                    }
                }
                return beat < life;
            }

            @Override
            public void end() {
                for (ItemDisplay d : made) {
                    fx.remove(d);
                }
            }
        });
        return Outcome.DONE;
    }

    /** A butterfly's picture {@code wide} across and {@code tall} high: narrow and wide again is a wing beat. */
    private static Transformation wings(float wide, float tall) {
        return new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(wide, tall, 0.55f),
                new AxisAngle4f());
    }

    // ---- Fireworks ---------------------------------------------------------------------------------------------------

    private static final Color[] SKY = {Color.FUCHSIA, Color.AQUA, Color.YELLOW, Color.LIME, Color.ORANGE,
            Color.fromRGB(0xFF7FBF), Color.fromRGB(0xB37BFF), Color.WHITE, Color.RED};
    private static final FireworkEffect.Type[] SHAPES = {FireworkEffect.Type.BALL, FireworkEffect.Type.BALL_LARGE,
            FireworkEffect.Type.STAR, FireworkEffect.Type.BURST};

    private Outcome fireworks(Player p, Aim aim) {
        // where she points, a little short of whatever is there, and never at her feet
        double far = Math.max(3.0, aim.eye().distance(aim.point()) - 0.8);
        Location at = aim.eye().clone().add(aim.dir().clone().multiply(Math.min(far, REACH)));
        if (aim.ground() != null && at.getY() < aim.point().getY() + 1.5 && aim.dir().getY() < -0.3) {
            at.setY(aim.point().getY() + 2.0); // pointed at the ground: over it
        }
        Color a = SKY[rnd().nextInt(SKY.length)];
        Color b = SKY[rnd().nextInt(SKY.length)];
        // util.Fireworks tags each rocket, and the prize listener cancels whatever a tagged one would hurt
        Fireworks.spawn(at, List.of(a, b), Color.WHITE, SHAPES[rnd().nextInt(SHAPES.length)], rnd().nextBoolean(),
                true, 1);
        return Outcome.DONE;
    }

    // ---- Rainbow Sheep -----------------------------------------------------------------------------------------------

    /** Whether a spell may change {@code e} at all: an ordinary animal, never one of HCM's own or anyone's ride. */
    boolean ordinary(Entity e) {
        return e instanceof Animals a && ordinary(a);
    }

    private static boolean ordinary(org.bukkit.entity.Mob a) {
        Set<String> tags = new HashSet<>();
        for (NamespacedKey k : a.getPersistentDataContainer().getKeys()) {
            tags.add(k.toString());
        }
        boolean own = a.hasAI() && !a.isInvulnerable() && a.isPersistent() && !a.hasMetadata("NPC");
        boolean ridden = !a.getPassengers().isEmpty() || a.isInsideVehicle();
        return WandRules.ordinaryAnimal(true, a.isValid() && !a.isDead(), own, WandRules.hcmOwned(tags), ridden);
    }

    /**
     * Whether Tiny and Giant may be cast on {@code e}: an {@link #ordinary} animal of a gentle kind
     * ({@link WandRules#gentle}: the allow-list), never one that could turn on somebody with a longer reach.
     */
    boolean sizable(Entity e) {
        if (!ordinary(e)) {
            return false;
        }
        boolean tamed = e instanceof org.bukkit.entity.Tameable t && t.isTamed();
        boolean fierce = (e instanceof org.bukkit.entity.Mob m && m.getTarget() != null)
                || (e instanceof org.bukkit.entity.Rabbit r
                && r.getRabbitType() == org.bukkit.entity.Rabbit.Type.THE_KILLER_BUNNY);
        return WandRules.gentle(e.getType().name(), tamed, fierce);
    }

    private static boolean builder(Player p) {
        return p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.CREATIVE;
    }

    private Outcome rainbowSheep(Player p, Aim aim) {
        if (!(aim.target() instanceof Sheep sheep) || !ordinary(sheep)) {
            return Outcome.FIZZLE;
        }
        if (!WandRules.mayTouch(Spell.Touch.ANIMAL, false, wand.canBuild(p, sheep.getLocation()), builder(p))) {
            return Outcome.FIZZLE;
        }
        fx.rainbow(sheep, System.currentTimeMillis() + wand.settings().sheepSeconds() * 1000L);
        Location at = sheep.getLocation().add(0, 1.0, 0);
        World w = sheep.getWorld();
        for (int i = 0; i < WandRules.RAINBOW.size(); i++) {
            w.spawnParticle(Particle.DUST, at, 4, 0.5, 0.4, 0.5, 0.0,
                    dust(WandRules.RAINBOW.get(i).getColor().asRGB(), 1.3f));
        }
        w.playSound(at, Sound.ENTITY_SHEEP_AMBIENT, 0.8f, 1.5f);
        chime(at, 1.2f);
        return Outcome.DONE;
    }

    // ---- Float -------------------------------------------------------------------------------------------------------

    private Outcome floaty(Player p) {
        if (p.isInsideVehicle() || p.isGliding() || p.isFlying() || p.isSleeping()) {
            return Outcome.FIZZLE;
        }
        int ticks = wand.settings().floatSeconds() * 20;
        Vector v = p.getVelocity();
        p.setVelocity(new Vector(v.getX(), 0.72, v.getZ()));
        PotionEffect have = p.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (have == null || have.getDuration() < ticks) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, ticks, 0, true, false, true));
            fx.feather(p, System.currentTimeMillis() + ticks * 50L);
        }
        // however the fall ends (the feather wearing off a block too soon), this float's landing is a soft one
        fx.floated(p, System.currentTimeMillis() + ticks * 50L + 15_000L);
        Location at = p.getLocation();
        World w = p.getWorld();
        w.spawnParticle(Particle.CLOUD, at, 12, 0.3, 0.05, 0.3, 0.02);
        w.spawnParticle(Particle.END_ROD, at.clone().add(0, 0.6, 0), 8, 0.3, 0.4, 0.3, 0.02);
        w.playSound(at, Sound.ENTITY_PHANTOM_FLAP, 0.5f, 1.7f);
        chime(at, 1.6f);
        return Outcome.DONE;
    }

    // ---- Happy Hop ---------------------------------------------------------------------------------------------------

    /**
     * The animals near where she points do a little hop, straight up and down. Nothing is ever trampled by it: an
     * animal on or beside farmland, turtle eggs or a dripstone tip stays on the ground and only gets its hearts
     * ({@link WandRules#hops}), and for a few seconds after a hop nothing the animal lands on can be changed by it
     * ({@code WandListener.onHopLanding}), so a crop, the Kitchen's plants and their soil are safe on anyone's land.
     */
    private Outcome happyHop(Player p, Aim aim) {
        Location centre = aim.target() != null || aim.eye().distance(aim.point()) < 10 ? aim.point()
                : p.getLocation();
        World w = p.getWorld();
        int hopped = 0;
        long safeUntil = System.currentTimeMillis() + WandRules.HOP_GUARD_MS;
        for (Entity e : w.getNearbyEntities(centre, 6, 4, 6)) {
            if (hopped >= 12 || !ordinary(e)) {
                continue;
            }
            LivingEntity animal = (LivingEntity) e;
            if (WandRules.hops(animal.isOnGround(), overFragile(animal))) {
                fx.hopped(animal, safeUntil);
                // straight up: it comes down where it stood, never over an edge or onto the field beside it
                animal.setVelocity(new Vector(0, 0.38 + rnd().nextDouble(0.06), 0));
            }
            Location over = animal.getLocation().add(0, animal.getHeight() + 0.3, 0);
            w.spawnParticle(Particle.HEART, over, 2, 0.2, 0.1, 0.2, 0.0);
            w.spawnParticle(Particle.NOTE, over, 1, 0.2, 0.1, 0.2, 1.0);
            hopped++;
        }
        if (hopped == 0) {
            return Outcome.FIZZLE;
        }
        w.playSound(centre, Sound.ENTITY_RABBIT_JUMP, 1.0f, 1.3f);
        w.playSound(centre, Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 0.7f, 1.5f);
        return Outcome.DONE;
    }

    /**
     * Whether anything a landing would break or be hurt by ({@link WandRules#fragile}) is under {@code animal} or
     * within a step of it: the block it stands on and the one its feet are in, out to a little past its sides.
     */
    static boolean overFragile(LivingEntity animal) {
        try {
            org.bukkit.util.BoundingBox box = animal.getBoundingBox();
            World w = animal.getWorld();
            int x0 = (int) Math.floor(box.getMinX() - 0.6);
            int x1 = (int) Math.floor(box.getMaxX() + 0.6);
            int z0 = (int) Math.floor(box.getMinZ() - 0.6);
            int z1 = (int) Math.floor(box.getMaxZ() + 0.6);
            int y0 = (int) Math.floor(box.getMinY() - 0.3);
            int y1 = (int) Math.floor(box.getMinY() + 0.1);
            if ((long) (x1 - x0 + 1) * (z1 - z0 + 1) > 200) {
                return true; // too big to look under: it stays down
            }
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                        return true;
                    }
                    for (int y = y0; y <= y1; y++) {
                        if (WandRules.fragile(w.getBlockAt(x, y, z).getType().name())) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (RuntimeException e) {
            return true; // can't tell: it stays down
        }
    }

    // ---- Grow --------------------------------------------------------------------------------------------------------

    private Outcome grow(Player p, Entity hint) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Block looked = null;
        if (hint instanceof Interaction plantBox && hint.getWorld().equals(w)) {
            looked = plantBox.getLocation().getBlock(); // one of the farm's plants was tapped: its own block
        } else {
            try {
                RayTraceResult hit = w.rayTraceBlocks(eye, eye.getDirection(), GROW_REACH, FluidCollisionMode.NEVER,
                        false);
                looked = hit == null ? null : hit.getHitBlock();
            } catch (RuntimeException ignored) {
                // nothing
            }
        }
        if (looked == null) {
            return Outcome.FIZZLE;
        }
        // the crop itself, or the farmland under it
        Block crop = looked.getType() == Material.FARMLAND || looked.getType() == Material.SOUL_SAND
                ? looked.getRelative(0, 1, 0) : looked;
        if (!WandRules.mayTouch(Spell.Touch.WORLD, false, wand.canBuild(p, crop.getLocation()), builder(p))) {
            return Outcome.FIZZLE;
        }
        Location at = crop.getLocation().add(0.5, 0.4, 0.5);
        FarmService farm = plugin.farm();
        if (farm != null) {
            Plant plant = farm.plant(new Plant.Pos(w.getName(), crop.getX(), crop.getY(), crop.getZ()));
            if (plant != null) {
                if (!farm.grow(plant)) {
                    return Outcome.FIZZLE; // ripe already
                }
                grown(w, at);
                return Outcome.DONE;
            }
        }
        if (!CROPS.contains(crop.getType()) || !(crop.getBlockData() instanceof Ageable age)
                || age.getAge() >= age.getMaximumAge()) {
            return Outcome.FIZZLE;
        }
        age.setAge(age.getAge() + 1);
        BlockState next = crop.getState();
        next.setBlockData(age);
        BlockGrowEvent ask = new BlockGrowEvent(crop, next);
        Bukkit.getPluginManager().callEvent(ask); // as a crop growing by itself: a plugin that minds may say no
        if (ask.isCancelled()) {
            return Outcome.FIZZLE;
        }
        next.update(true);
        grown(w, at);
        return Outcome.DONE;
    }

    private static void grown(World w, Location at) {
        w.spawnParticle(Particle.HAPPY_VILLAGER, at, 12, 0.3, 0.3, 0.3, 0.0);
        w.spawnParticle(Particle.END_ROD, at, 4, 0.2, 0.3, 0.2, 0.01);
        w.playSound(at, Sound.ITEM_BONE_MEAL_USE, 0.9f, 1.2f);
        chime(at, 1.4f);
    }

    // ---- Snow --------------------------------------------------------------------------------------------------------

    /** So many ticks after the first flakes there is snow on the ground. */
    private static final int SNOW_LIES = 24;

    private Outcome snow(Player p, Aim aim) {
        World w = p.getWorld();
        Location over = (aim.eye().distance(aim.point()) < 10 ? aim.point().clone() : aim.eye().clone()
                .add(aim.dir().clone().multiply(6))).add(0, 3.2, 0);
        w.playSound(over, Sound.BLOCK_POWDER_SNOW_STEP, 0.9f, 1.4f);
        chime(over, 2.0f);
        fx.add(new Running() {
            @Override
            public boolean tick(int beat) {
                if (beat % 2 == 0) {
                    w.spawnParticle(Particle.SNOWFLAKE, over, 9, 2.0, 0.25, 2.0, 0.01);
                    w.spawnParticle(Particle.WHITE_ASH, over, 6, 2.0, 0.6, 2.0, 0.0);
                }
                if (beat == SNOW_LIES && plugin.angels() != null && p.isOnline()) {
                    plugin.angels().snowFell(p, over); // a little of it stays, to lie down in
                }
                if (beat % 20 == 0) {
                    w.spawnParticle(Particle.END_ROD, over, 3, 1.8, 0.2, 1.8, 0.0);
                    w.playSound(over, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.35f, 1.8f + rnd().nextFloat() * 0.2f);
                }
                return beat < 120;
            }

            @Override
            public void end() {
                // particles only
            }
        });
        return Outcome.DONE;
    }

    // ---- Rainbow -----------------------------------------------------------------------------------------------------

    private static final int[] BOW = {0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x1E88E5, 0x8E24AA};

    /**
     * A rainbow across her view (0.68.1; it used to run from her feet to where she pointed, and looking along it she
     * saw a jumbled column of colours): a bow standing some blocks in front of her, a foot to each side
     * ({@link WandRules#bow}), smaller and nearer in a room, and never behind the wall. In particles: each mote is its own packet to everyone near,
     * so the bow is drawn on a budget ({@link WandRules#RAINBOW_BUDGET} a second: few, fat motes, redrawn as the last
     * ones fade, every other time between the ones before), and each caster has one at a time (a new one replaces hers).
     */
    private Outcome rainbow(Player p) {
        World w = p.getWorld();
        Location from = p.getLocation();
        double yaw = Math.toRadians(from.getYaw());
        Vector ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        Location eye = p.getEyeLocation();
        double free = free(eye, ahead, WandRules.BOW_AWAY + 1);
        double most = WandRules.BOW_AWAY;
        Location there = eye.clone().add(ahead.clone().multiply(WandRules.bow(free, most, most, 0, 0).away()));
        double tall = eye.getY() - from.getY();
        WandRules.Bow bow = WandRules.bow(free, Math.min(free(there, right, most),
                free(there, right.clone().multiply(-1), most)), free(there, new Vector(0, 1, 0), 2 * most) + tall,
                -from.getPitch(), tall);
        Vector foot = from.toVector().add(ahead.clone().multiply(bow.away())).add(new Vector(0, 0.15, 0));
        int points = WandRules.rainbowPoints(Math.PI * bow.half());
        java.util.UUID caster = p.getUniqueId();
        Object mine = new Object();
        bows.put(caster, mine);
        w.playSound(from, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 0.8f);
        fx.add(new Running() {
            @Override
            public boolean tick(int beat) {
                if (bows.get(caster) != mine) {
                    return false; // she cast another: that one is her rainbow now
                }
                if (beat < 20 && beat % 4 == 0) {
                    w.playSound(from, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, 0.9f + beat / 20f);
                }
                if (beat % WandRules.RAINBOW_EVERY != 0) {
                    return beat < WandRules.RAINBOW_TICKS;
                }
                double shown = Math.min(1.0, (beat + WandRules.RAINBOW_EVERY) / 16.0); // it grows across in a second
                double between = beat / WandRules.RAINBOW_EVERY % 2 == 0 ? 0 : 0.5;
                for (int band = 0; band < BOW.length; band++) {
                    Particle.DustOptions colour = dust(BOW[band], WandRules.bowMote(bow.half()));
                    for (int i = 0; i + between <= points * shown; i++) {
                        double[] at = bow.at(band, (i + between) / points);
                        w.spawnParticle(Particle.DUST, foot.getX() + right.getX() * at[0], foot.getY() + at[1],
                                foot.getZ() + right.getZ() * at[0], 1, 0, 0, 0, 0, colour);
                    }
                }
                return beat < WandRules.RAINBOW_TICKS;
            }

            @Override
            public void end() {
                bows.remove(caster, mine); // particles only: nothing else to take away
            }
        });
        return Outcome.DONE;
    }

    /** How far it is from {@code at} the way {@code dir} goes until something solid (at most {@code most}). */
    private static double free(Location at, Vector dir, double most) {
        try {
            RayTraceResult hit = at.getWorld().rayTraceBlocks(at, dir, most, FluidCollisionMode.NEVER, true);
            return hit == null ? most : hit.getHitPosition().distance(at.toVector());
        } catch (RuntimeException e) {
            return most; // no ray: the open air
        }
    }

    // ---- Dance -------------------------------------------------------------------------------------------------------

    /**
     * Whether {@code p} may have {@code e} dance: any ordinary animal whatever its kind, somebody's pet too, where
     * {@code p} could build; not one that is in a fight or that is a plugin's puppet.
     */
    boolean mayDance(Player p, Entity e) {
        return dancer(e) && WandRules.mayTouch(Spell.Touch.ANIMAL, false, wand.canBuild(p, e.getLocation()),
                builder(p));
    }

    private static boolean dancer(Entity e) {
        if (!(e instanceof org.bukkit.entity.Mob m) || !DanceRules.animal(m.getType().name(), m instanceof Animals
                || m instanceof org.bukkit.entity.WaterMob || m instanceof org.bukkit.entity.Ambient)) {
            return false;
        }
        LivingEntity after = m.getTarget();
        boolean puppet = !m.isAware() && !m.getPersistentDataContainer().has(WandKeys.DANCE);
        return ordinary(m) && !puppet && m.getFireTicks() <= 0 && !DanceRules.fighting(after != null, after instanceof Player,
                after instanceof org.bukkit.entity.Enemy);
    }

    private Outcome dance(Player p, Aim aim) {
        Entity target = aim.target() != null ? aim.target() : nearest(p, aim);
        if (!(target instanceof org.bukkit.entity.Mob mob) || !mayDance(p, mob)
                || !fx.floor().start(mob, wand.settings().danceSeconds(), p)) {
            return Outcome.FIZZLE;
        }
        World w = mob.getWorld();
        Location at = mob.getLocation().add(0, mob.getHeight() * 0.6, 0);
        double wide = Math.max(0.3, mob.getWidth() * 0.6);
        w.spawnParticle(Particle.WAX_ON, at, 14, wide, mob.getHeight() * 0.4, wide, 0.0);
        w.spawnParticle(Particle.END_ROD, at, 8, wide * 0.6, mob.getHeight() * 0.3, wide * 0.6, 0.04);
        chime(at, 1.6f);
        return Outcome.DONE;
    }

    /** She points at nobody, but just beside an animal: that one is meant ({@link DanceRules#NEAR}). */
    private Entity nearest(Player p, Aim aim) {
        Vector eye = aim.eye().toVector();
        double far = Math.min(REACH, aim.eye().distance(aim.point()) + DanceRules.NEAR);
        Entity best = null;
        double least = DanceRules.NEAR;
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (!dancer(e)) {
                continue;
            }
            Vector to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(aim.dir());
            if (along < 0.3 || along > far || !p.hasLineOfSight(e)) {
                continue;
            }
            double off = to.subtract(aim.dir().clone().multiply(along)).length() - e.getWidth() / 2;
            if (off < least) {
                least = off;
                best = e;
            }
        }
        return best;
    }

    // ---- Tiny and Giant ----------------------------------------------------------------------------------------------

    private Outcome size(Player p, Spell spell, Aim aim) {
        LivingEntity target;
        boolean self;
        if (aim.target() == null) {
            target = p;
            self = true;
        } else if (sizable(aim.target())) {
            target = aim.target();
            self = false;
        } else {
            // a player, a monster, a villager, one of HCM's own, an animal that can turn on someone: sparkles about
            // them, and nothing else
            aim.target().getWorld().spawnParticle(Particle.WAX_ON, aim.point(), 10, 0.3, 0.4, 0.3, 0.0);
            return Outcome.FIZZLE;
        }
        if (self && (p.isInsideVehicle() || p.isGliding() || p.isSleeping())) {
            return Outcome.FIZZLE;
        }
        if (!WandRules.mayTouch(Spell.Touch.SIZE, self, wand.canBuild(p, target.getLocation()), builder(p))) {
            return Outcome.FIZZLE;
        }
        WandEffects.Sized having = fx.sizeOf(target);
        World w = target.getWorld();
        Location at = target.getLocation().add(0, target.getHeight() * 0.5, 0);
        if (WandRules.sizeStep(having == null ? null : having.spell, spell) == WandRules.SizeStep.UNDO) {
            if (!fx.hasRoom(target, 1.0, having)) {
                return noRoom(target);
            }
            having.off();
            return Outcome.UNDONE;
        }
        if (!fx.hasRoom(target, WandRules.scale(spell, self), having)) {
            return noRoom(target);
        }
        fx.resize(target, spell, self, System.currentTimeMillis() + wand.settings().sizeSeconds() * 1000L);
        boolean small = spell == Spell.TINY;
        w.spawnParticle(small ? Particle.WAX_ON : Particle.WAX_OFF, at, 16, 0.35, 0.5, 0.35, 0.0);
        w.spawnParticle(Particle.END_ROD, at, 6, 0.3, 0.4, 0.3, 0.02);
        w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.9f, small ? 1.9f : 0.6f);
        w.playSound(at, small ? Sound.ENTITY_PUFFER_FISH_BLOW_OUT : Sound.ENTITY_PUFFER_FISH_BLOW_UP, 0.6f,
                small ? 1.5f : 0.8f);
        return Outcome.DONE;
    }

    /** No room to be that big here: a puff over its head, and nothing changes. */
    private static Outcome noRoom(LivingEntity target) {
        Location over = target.getLocation().add(0, target.getHeight() + 0.3, 0);
        target.getWorld().spawnParticle(Particle.SMOKE, over, 8, 0.25, 0.1, 0.25, 0.01);
        return Outcome.FIZZLE;
    }
}
