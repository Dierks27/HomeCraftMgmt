package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Show;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * What is seen and heard beside a dancing animal ({@link Show}): a thump, another animal's word by mistake, a rainbow
 * over it. Only sounds and particles: nothing of it is ever on the animal or in the world, so nothing has to be undone.
 */
final class DanceShow {

    private static final Color[] RAINBOW = {Color.fromRGB(0xE8413C), Color.fromRGB(0xF58B2E), Color.fromRGB(0xF9D648),
            Color.fromRGB(0x5BC94F), Color.fromRGB(0x3FA7E8), Color.fromRGB(0x9A5BD6)};
    private static final Color RED = Color.fromRGB(0xF0506E);

    private DanceShow() {
    }

    /** {@code show} goes on around {@code m}: {@code age} ticks since it began (0: now). */
    static void play(Mob m, Show show, int age) {
        World w = m.getWorld();
        Location at = m.getLocation();
        double tall = m.getHeight();
        double wide = Math.max(0.35, m.getWidth() * 0.6);
        Location middle = at.clone().add(0, tall * 0.6, 0);
        Location over = at.clone().add(0, tall + 0.2, 0);
        switch (show) {
            case CALL -> {
                if (age == 0) {
                    DanceActs.call(m, 1.15f);
                }
            }
            case STOMP -> {
                sound(m, age, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.5f, 0.8f);
                if (age == 0) {
                    w.spawnParticle(Particle.POOF, at, 4, wide * 0.6, 0.02, wide * 0.6, 0.01);
                }
            }
            case BOING -> sound(m, age, Sound.ENTITY_SLIME_JUMP, 0.5f, 1.5f);
            case BURP -> {
                word(m, age, Sound.ENTITY_PLAYER_BURP, 0.7f, small(m) ? 1.6f : 0.9f);
                puff(age, w, at, tall, wide, 4);
            }
            case TOOT -> {
                word(m, age, Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 0.8f, small(m) ? 1.1f : 0.7f);
                puff(age, w, at, tall, wide, 7);
            }
            case SNORE -> {
                if (age % 20 == 0) {
                    word(m, 0, Sound.ENTITY_FOX_SLEEP, 0.7f, small(m) ? 1.3f : 0.8f);
                }
            }
            case PURR -> word(m, age, Sound.ENTITY_CAT_PURR, 0.7f, small(m) ? 1.4f : 1f);
            case WHOOSH -> sound(m, age, Sound.ENTITY_BREEZE_JUMP, 0.35f, 1.5f);
            case SPIT -> { // out of its mouth, the way it looks
                word(m, age, Sound.ENTITY_LLAMA_SPIT, 0.7f, small(m) ? 1.5f : 1.1f);
                if (age < 3) {
                    Vector to = at.getDirection();
                    w.spawnParticle(Particle.SPIT, m.getEyeLocation().add(to.clone().multiply(wide)), 0, to.getX(),
                            to.getY() + 0.15, to.getZ(), 0.25);
                }
            }
            case RATTLE -> {
                if (age % 2 == 0 && age < 12) { // a run up the bones
                    sound(m, 0, Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 0.3f, (float) Math.pow(2, (age - 4) / 12.0));
                }
            }
            case TADA -> { // ta-daa: a little chord, and the big one
                int[] keys = age == 0 ? new int[]{3, 8} : age == 4 ? new int[]{8, 12, 15, 20} : new int[0];
                for (int key : keys) {
                    sound(m, 0, Sound.BLOCK_NOTE_BLOCK_TRUMPET, 0.35f, (float) Math.pow(2, (key - 12) / 12.0));
                }
            }
            case MOO -> word(m, age, Sound.ENTITY_COW_AMBIENT, 0.8f, 1f);
            case MEOW -> word(m, age, Sound.ENTITY_CAT_AMBIENT, 0.8f, 1.15f);
            case WOOF -> word(m, age, Sound.ENTITY_WOLF_AMBIENT, 0.8f, 1f);
            case CLUCK -> word(m, age, Sound.ENTITY_CHICKEN_AMBIENT, 0.8f, 1f);
            case PEEP -> word(m, age, Sound.ENTITY_CHICKEN_AMBIENT, 0.8f, 1.8f);
            case OINK -> word(m, age, Sound.ENTITY_PIG_AMBIENT, 0.8f, 1.6f);
            case BAA -> word(m, age, Sound.ENTITY_SHEEP_AMBIENT, 0.8f, 1.1f);
            case NEIGH -> word(m, age, Sound.ENTITY_HORSE_AMBIENT, 0.6f, 1.1f);
            case RIBBIT -> word(m, age, Sound.ENTITY_FROG_AMBIENT, 0.9f, 0.7f);
            case BUZZ -> word(m, age, Sound.ENTITY_BEE_POLLINATE, 0.7f, 1.2f);
            case RAINBOW -> { // drawn from one side to the other, and again as long as it lasts
                double radius = Math.max(0.9, m.getWidth() * 0.9);
                Vector side = side(m);
                for (int dot = 0; dot < 2; dot++) {
                    double a = Math.PI * (age * 2 % 26 + dot) / 26;
                    for (int i = 0; i < RAINBOW.length; i++) {
                        double r = radius + (RAINBOW.length - i) * 0.09;
                        dot(w, at.clone().add(side.clone().multiply(r * Math.cos(a)))
                                .add(0, tall * 0.7 + r * Math.sin(a), 0), RAINBOW[i]);
                    }
                }
            }
            case HEART -> { // a big one, drawn in the air over it, from the dip down both sides
                Vector side = side(m);
                double size = 0.045 * Math.max(0.7, Math.min(1.8, m.getWidth()));
                for (int dot = 0; dot < 2; dot++) {
                    double a = Math.PI * (age * 2 % 20 + dot) / 19;
                    double up = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
                    double out = 16 * Math.pow(Math.sin(a), 3);
                    for (int s : new int[]{-1, 1}) {
                        dot(w, over.clone().add(side.clone().multiply(s * out * size)).add(0, (up + 17) * size, 0), RED);
                    }
                }
            }
            case PETALS -> w.spawnParticle(Particle.CHERRY_LEAVES, over.clone().add(0, 0.5, 0), 1, wide, 0.1, wide, 0);
            case SNOW -> w.spawnParticle(Particle.SNOWFLAKE, over.clone().add(0, 0.6, 0), 2, wide * 1.3, 0.1, wide * 1.3,
                    0.01);
            case CONFETTI -> {
                if (age % 10 == 0) {
                    for (Color c : RAINBOW) {
                        w.spawnParticle(Particle.DUST, over, 5, wide, 0.35, wide, 0, new Particle.DustOptions(c, 0.9f));
                    }
                }
            }
            case STARS -> w.spawnParticle(Particle.FIREWORK, middle, 1, wide, tall * 0.4, wide, 0.02);
            case BUBBLES -> w.spawnParticle(m.isInWater() ? Particle.BUBBLE_COLUMN_UP : Particle.BUBBLE_POP,
                    m.isInWater() ? middle : over, 2, wide, 0.15, wide, 0.01);
            case SAND -> {
                if (age % 4 == 0) {
                    w.spawnParticle(Particle.FALLING_DUST, at.clone().add(0, 0.35, 0), 3, wide, 0.15, wide, 0,
                            org.bukkit.Material.SAND.createBlockData());
                }
            }
            case FLOAT -> {
                sound(m, age, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
                if (age % 2 == 0) {
                    w.spawnParticle(Particle.END_ROD, at, 1, wide * 0.6, 0.02, wide * 0.6, 0.005);
                }
            }
        }
    }

    private static void dot(World w, Location at, Color color) {
        w.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, new Particle.DustOptions(color, 1.1f));
    }

    /** A little cloud behind it. */
    private static void puff(int age, World w, Location at, double tall, double wide, int many) {
        if (age == 0) {
            w.spawnParticle(Particle.POOF, at.clone().subtract(at.getDirection().setY(0).multiply(wide))
                    .add(0, tall * 0.4, 0), many, 0.08, 0.08, 0.08, 0.01);
        }
    }

    /** To the right and left for whoever stands nearest: that is who it is drawn for. */
    private static Vector side(Mob m) {
        Player to = null;
        double least = Double.MAX_VALUE;
        for (Player p : m.getWorld().getPlayers()) {
            double far = p.getLocation().distanceSquared(m.getLocation());
            if (far < least) {
                least = far;
                to = p;
            }
        }
        Vector v = to == null ? m.getLocation().getDirection() : to.getLocation().subtract(m.getLocation()).toVector();
        v.setY(0);
        return v.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : new Vector(-v.getZ(), 0, v.getX()).normalize();
    }

    private static boolean small(Mob m) {
        return m instanceof Ageable a && !a.isAdult() || m.getHeight() < 0.6;
    }

    /** Out of its own mouth: an animal that is silent stays silent. */
    private static void word(Mob m, int age, Sound sound, float loud, float pitch) {
        if (!m.isSilent()) {
            sound(m, age, sound, loud, pitch);
        }
    }

    private static void sound(Mob m, int age, Sound sound, float loud, float pitch) {
        if (age == 0) {
            m.getWorld().playSound(m.getLocation(), sound, SoundCategory.NEUTRAL, loud, Math.min(2f, pitch));
        }
    }
}
