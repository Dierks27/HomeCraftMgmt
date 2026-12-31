package com.dierks.homecraft.unicorn;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whoever leaves a unicorn in the air floats down: got off, thrown, or the unicorn simply gone from under them. It is the
 * game's own slow falling, a couple of seconds at a time and renewed while they are up there, and a lighter weight that is
 * never saved with anybody ({@link #LIGHT}), so nothing stays on them: both are taken off as they land, and after a crash the
 * one runs out by itself and the other is gone. Somebody's own potion of slow falling is left alone.
 */
final class UnicornFloat {

    /** What is given at a time, and how much of it may be left when it is renewed (ticks). */
    private static final int GIVEN = 50;
    private static final int RENEWED = 30;
    /** Landed, a fall still doesn't hurt for this long (ticks): the news of it may come after. */
    private static final int AFTER = 6;
    /** They have surely come down after this long (ticks), whatever holds them up. */
    private static final int LONGEST = 20 * 120;

    /** Under their unicorn's gentle fall somebody by themselves weighs this much less: about four blocks a second. */
    private static final NamespacedKey LIGHT = new NamespacedKey("homecraftmanagement", "unicorn_float");
    private static final double LIGHTER = -0.95;

    private static final class Falling {
        int age;
        int landed;
        final WingColour colour;

        Falling(WingColour colour) {
            this.colour = colour;
        }
    }

    private final Map<UUID, Falling> falling = new HashMap<>();
    /** Whether somebody is where the unicorns are (not in a game). */
    private final Predicate<Player> home;

    UnicornFloat(Predicate<Player> home) {
        this.home = home;
    }

    /** {@code p} is in the air without their unicorn from now on. */
    void begin(Player p, WingColour colour) {
        p.setFallDistance(0f);
        falling.put(p.getUniqueId(), new Falling(colour));
        renew(p);
        AttributeInstance weight = p.getAttribute(Attribute.GRAVITY);
        if (weight != null && weight.getModifier(LIGHT) == null) {
            weight.addTransientModifier(new AttributeModifier(LIGHT, LIGHTER, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    /** Whether no fall hurts {@code p} now. */
    boolean spares(Player p) {
        return falling.containsKey(p.getUniqueId());
    }

    void tick() {
        for (Iterator<Map.Entry<UUID, Falling>> it = falling.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Falling> e = it.next();
            Player p = Bukkit.getPlayer(e.getKey());
            Falling f = e.getValue();
            f.age++;
            if (p == null) {
                it.remove();
                continue;
            }
            boolean ends = p.isDead() || p.isFlying() || p.isGliding() || p.isInsideVehicle() || f.age > LONGEST
                    || !home.test(p);
            if (ends || f.landed > 0 || f.age > 3 && (down(p) || p.isInWater() || p.isInLava() || p.isClimbing())) {
                if (f.landed++ == 0) {
                    takeOff(p);
                }
                if (ends || f.landed > AFTER) {
                    it.remove();
                }
                continue;
            }
            p.setFallDistance(0f);
            renew(p);
            if (f.age % 2 == 0) {
                p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 0.6, 0), 2, 0.3, 0.4, 0.3, 0,
                        new Particle.DustOptions(Color.fromRGB(f.colour.sparkle(f.age / 2)), 1.1f));
            }
        }
    }

    @SuppressWarnings("deprecation") // what the player's game says is what it takes a fall by
    private static boolean down(Player p) {
        return p.isOnGround() || UnicornGlide.air(p.getLocation()) < 0.06;
    }

    private static void renew(Player p) {
        PotionEffect has = p.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (has == null || !has.isInfinite() && has.getDuration() < RENEWED) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, GIVEN, 0, true, false, false));
        }
    }

    /** Only what was given here: a longer one is their own. */
    private static void takeOff(Player p) {
        AttributeInstance weight = p.getAttribute(Attribute.GRAVITY);
        if (weight != null) {
            weight.removeModifier(LIGHT);
        }
        PotionEffect has = p.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (has != null && !has.isInfinite() && has.getDuration() <= GIVEN && has.isAmbient()) {
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
        }
    }

    /** {@code p} goes: nothing of ours is saved with them. */
    void forget(Player p) {
        if (falling.remove(p.getUniqueId()) != null) {
            takeOff(p);
        }
    }

    void clear() {
        for (UUID id : falling.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                takeOff(p);
            }
        }
        falling.clear();
    }
}
