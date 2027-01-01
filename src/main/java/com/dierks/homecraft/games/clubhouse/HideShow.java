package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What a round of Hide and Seek shows and does to one player, and takes back ({@link #release}): eyes covered, a glow, a
 * picture before their eyes for someone who can't read, the hearts and sparks. Shared by every Hide and Seek; each game
 * has its own. Only what this put on is taken off again. Main thread only.
 */
public final class HideShow {

    /** How long a picture stays (ticks), how far ahead of the eyes it floats and how big it is (blocks). */
    static final int PICTURE_TICKS = (int) (HideRound.FOUND_SHOW_MS / 50);
    static final double PICTURE_AHEAD = 1.6;
    static final float PICTURE_SIZE = 0.5f;
    /** Eyes are covered for this long at a time (ticks), so a crash leaves nobody blind for longer. */
    static final int BLIND_TICKS = 60;

    /** So many blocks of the way to somebody are shown at once. */
    private static final int PATH_STEPS = 48;

    /** A picture floating in front of one player: the item's entity, and when it goes (ticks). */
    private record Picture(UUID entity, long until) {
    }

    /** The round's line is written every second: one older than this (ticks) is an old story. */
    private static final int BAR_TICKS = 30;

    /** The line over one player's hot bar, and when it was written (ticks). */
    private record Bar(String line, long at) {
    }

    /** Something else said on that line for a moment: what it makes of the line, and until when (ticks). */
    private record Aside(Function<String, Component> over, long until) {
    }

    private final Game game;
    private final GamesService games;
    private final Set<UUID> blinded = new HashSet<>();
    private final Set<UUID> glowing = new HashSet<>();
    private final Map<UUID, Picture> pictures = new HashMap<>();
    private final Map<UUID, Bar> bars = new HashMap<>();
    private final Map<UUID, Aside> asides = new HashMap<>();
    private long ticks;

    public HideShow(Game game, GamesService games) {
        this.game = game;
        this.games = games;
    }

    /** Times in ticks. */
    public void title(Player p, String big, String small, int in, int stay, int out) {
        p.showTitle(Title.title(Text.of(big), Text.of(small), Title.Times.times(Duration.ofMillis(in * 50L),
                Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L))));
    }

    /** The round's line over {@code p}'s hot bar, with what is said aside now. */
    public void bar(Player p, String line) {
        bars.put(p.getUniqueId(), new Bar(line, ticks));
        write(p);
    }

    /**
     * Something that isn't the round's has an answer for {@code p}: it stands on the round's line (empty for whoever
     * counts) as long as a picture does, and the count goes on beneath it. False, and nothing, while one is still up.
     */
    public boolean aside(Player p, Function<String, Component> over) {
        if (asides.putIfAbsent(p.getUniqueId(), new Aside(over, ticks + PICTURE_TICKS)) != null) {
            return false;
        }
        write(p);
        return true;
    }

    private void write(Player p) {
        Bar bar = bars.get(p.getUniqueId());
        String line = bar == null || ticks - bar.at() > BAR_TICKS ? "" : bar.line();
        Aside aside = asides.get(p.getUniqueId());
        p.sendActionBar(aside == null ? Text.of(line) : aside.over().apply(line));
    }

    /** Eyes covered for three seconds: called every second while the count lasts. */
    public void blind(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, BLIND_TICKS, 0, false, false, false));
        blinded.add(p.getUniqueId());
    }

    public void unblind(Player p) {
        if (blinded.remove(p.getUniqueId())) {
            p.removePotionEffect(PotionEffectType.BLINDNESS);
        }
    }

    /** {@code p} glows, where they hid. */
    public void glow(Player p, int ticks) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ticks, 0, false, false, false));
        glowing.add(p.getUniqueId());
    }

    /** A glow that isn't this game's goes: a glowy drink would show a hider through walls. */
    public void noGlow(Player p) {
        if (!glowing.contains(p.getUniqueId()) && p.hasPotionEffect(PotionEffectType.GLOWING)) {
            p.removePotionEffect(PotionEffectType.GLOWING);
        }
    }

    /** The spyglass with the looking's horn: {@code p} looks now. */
    public void looksNow(Player p) {
        picture(p, Material.SPYGLASS, Sound.ITEM_GOAT_HORN_SOUND_0, 1.2f, false);
    }

    /** A picture of {@code m} with a sound, for {@code p}; {@code alone}: nobody else sees it (they are hiding). */
    public void picture(Player p, Material m, Sound sound, float pitch, boolean alone) {
        picture(p, new ItemStack(m), sound, pitch, alone);
    }

    public void picture(Player p, ItemStack icon, Sound sound, float pitch, boolean alone) {
        removePicture(p.getUniqueId());
        try {
            p.playSound(p.getLocation(), sound, 0.7f, pitch);
            ItemDisplay d = p.getWorld().spawn(inFront(p), ItemDisplay.class, e -> {
                WorldEntities.tag(e, game, null);
                e.setVisibleByDefault(!alone);
                e.setItemStack(icon);
                e.setBillboard(Display.Billboard.CENTER);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                e.setTeleportDuration(1);
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(PICTURE_SIZE, PICTURE_SIZE, PICTURE_SIZE), new Quaternionf()));
                e.setBrightness(new Display.Brightness(15, 15));
            });
            if (alone && games.plugin() != null) {
                p.showEntity(games.plugin(), d);
            }
            pictures.put(p.getUniqueId(), new Picture(d.getUniqueId(), ticks + PICTURE_TICKS));
        } catch (RuntimeException | LinkageError ignored) {
            // the title says it too
        }
    }

    /** Where a player's picture floats: a little ahead of their eyes and under the title (nearer in a cupboard, or a mouse's). */
    private static Location inFront(Player p) {
        Location eye = p.getEyeLocation();
        RayTraceResult wall = p.getWorld().rayTraceBlocks(eye, eye.getDirection(), PICTURE_AHEAD, FluidCollisionMode.NEVER, true);
        double far = wall == null ? PICTURE_AHEAD : Math.max(0.2, wall.getHitPosition().distance(eye.toVector()) - 0.15);
        Location at = eye.clone().add(eye.getDirection().multiply(far));
        at.setY(at.getY() - 0.3 * far / PICTURE_AHEAD);
        return at;
    }

    /** Every tick: each picture stays in front of its player, and goes when its time is up. */
    public void tick() {
        ticks++;
        for (Map.Entry<UUID, Picture> e : new ArrayList<>(pictures.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            Entity d = Bukkit.getEntity(e.getValue().entity());
            if (p == null || d == null || ticks >= e.getValue().until() || d.getWorld() != p.getWorld()) {
                removePicture(e.getKey());
            } else {
                d.teleport(inFront(p));
            }
        }
        for (Map.Entry<UUID, Aside> e : List.copyOf(asides.entrySet())) {
            if (ticks >= e.getValue().until()) {
                asides.remove(e.getKey());
                Player p = Bukkit.getPlayer(e.getKey());
                if (p != null) {
                    write(p);
                }
            }
        }
    }

    private void removePicture(UUID id) {
        Picture was = pictures.remove(id);
        Entity d = was == null || Bukkit.getServer() == null ? null : Bukkit.getEntity(was.entity());
        if (d != null) {
            d.remove();
        }
    }

    /** No picture before anybody's eyes. */
    public void noPictures() {
        for (UUID id : List.copyOf(pictures.keySet())) {
            removePicture(id);
        }
    }

    /** Somebody with their feet there was found: hearts, a curtain of sparks, a happy sound. */
    public void found(World w, double x, double y, double z) {
        Location l = new Location(w, x, y + 1.0, z);
        w.spawnParticle(Particle.HEART, l.clone().add(0, 0.8, 0), 8, 0.4, 0.4, 0.4, 0.0);
        w.spawnParticle(Particle.FIREWORK, l, 30, 0.3, 0.5, 0.3, 0.08);
        w.playSound(l, Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.4f);
        w.playSound(l, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.8f);
    }

    /** Everyone is found: a cheer over the looker, whose feet are there. */
    public void everybodyFound(World w, double x, double y, double z) {
        Location l = new Location(w, x, y + 1.5, z);
        w.spawnParticle(Particle.FIREWORK, l, 50, 0.6, 0.8, 0.6, 0.12);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, l, 30, 0.5, 0.6, 0.5, 0.3);
    }

    /** The hiders won: the spot of one of them, whose feet are there, sparkles. */
    public void sparkles(World w, double x, double y, double z) {
        Location l = new Location(w, x, y + 0.5, z);
        w.spawnParticle(Particle.END_ROD, l, 10, 0.3, 0.9, 0.3, 0.02);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, l.clone().add(0, 1.2, 0), 8, 0.3, 0.3, 0.3, 0.2);
    }

    /** A way of sparkles for {@code p} alone, from before their feet to somebody's who won, along the ground. */
    public void path(Player p, Location from, double[] to, double away) {
        Particle.DustOptions pink = new Particle.DustOptions(Color.fromRGB(0xFF7AD9), 2.0f);
        Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(0xFFD84A), 2.0f);
        for (int i = 2; i < Math.min(PATH_STEPS, away); i++) {
            double part = i / away;
            Location l = new Location(p.getWorld(), from.getX() + (to[0] - from.getX()) * part,
                    from.getY() + (to[1] - from.getY()) * part, from.getZ() + (to[2] - from.getZ()) * part);
            for (int up = 0; up < 8 && !l.getBlock().isPassable(); up++) {
                l.add(0, 1, 0);
            }
            for (int down = 0; down < 6 && l.clone().subtract(0, 1, 0).getBlock().isPassable(); down++) {
                l.subtract(0, 1, 0);
            }
            l.setY(l.getBlockY() + 0.7); // over the grass
            p.spawnParticle(Particle.DUST, l, 3, 0.12, 0.12, 0.12, 0, i % 2 == 0 ? pink : gold);
            p.spawnParticle(Particle.END_ROD, l, 1, 0.1, 0.2, 0.1, 0.01);
        }
    }

    /** Everything this did to {@code id} undone ({@code p} null: gone). As often as you like. */
    public void release(UUID id, Player p) {
        if (p != null) {
            unblind(p);
            if (glowing.remove(id)) {
                p.removePotionEffect(PotionEffectType.GLOWING);
            }
        }
        blinded.remove(id);
        glowing.remove(id);
        bars.remove(id);
        asides.remove(id);
        removePicture(id);
    }

    /** The same for everybody. */
    public void stop() {
        Set<UUID> all = new HashSet<>(blinded);
        all.addAll(glowing);
        for (UUID id : all) {
            release(id, Bukkit.getServer() == null ? null : Bukkit.getPlayer(id));
        }
        bars.clear();
        asides.clear();
        noPictures();
    }

    /** Whether {@code p} has a clear line to that body: no wall, no closed door. */
    public static boolean sees(Player p, BoundingBox body) {
        return HideNpcs.seen(p.getWorld(), p.getEyeLocation(), body, p, HideCovers.NONE);
    }
}
