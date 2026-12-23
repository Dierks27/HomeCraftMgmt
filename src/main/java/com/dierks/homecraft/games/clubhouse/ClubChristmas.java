package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasRules;
import com.dierks.homecraft.arcade.christmas.ChristmasService;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Christmas in the Clubhouse (0.62.0): what {@link ChristmasService} says is up, drawn in the generated room. The tree,
 * the stockings, the garland, the wreath and the presents are decoration ({@link ChristmasDecor}, drawn by
 * {@link ClubDecor} with the room's own, so they come and go cleanly by their keys); here are the moving parts: snow
 * outside while someone is in the main room, the star's sparkle, a sparkle over each visitor's own present that only
 * they see (Lilah can't read the names: she looks for her sparkle), Santa ({@link ClubSanta}), and the taps on a present
 * or on Santa. Nothing here when the room is an owner-built one. Main thread only.
 */
final class ClubChristmas {

    /** A tap within this long of the last one is the same tap (an attack and its damage event, both hands). */
    static final long TAP_MS = 500;
    /** Snowflakes every this many ticks while someone is in the main room, and how many each time. */
    static final int SNOW_EVERY = 4;
    static final int SNOW_FLAKES = 14;

    private final Clubhouse club;
    private final ClubDecor decor;
    private final ClubSanta santa;
    /** 0.66.0: the Elf, the reindeer hunt, Santa's plate and the hint at the door, each with its own trouble. */
    private final ClubFun fun;
    private final SplittableRandom rng = new SplittableRandom();
    private final Map<UUID, Long> taps = new HashMap<>();
    private ChristmasService.View view = ChristmasService.View.NONE;
    private int ticks;
    /** After trouble, nothing moves until then (a minute), and what went wrong (said once). */
    private long restUntil;
    private String trouble;

    ClubChristmas(Clubhouse club, ClubDecor decor) {
        this.club = club;
        this.decor = decor;
        this.santa = new ClubSanta(club);
        this.fun = new ClubFun(club, decor);
    }

    private ChristmasService service() {
        return club.plugin() == null ? null : club.plugin().christmas();
    }

    /** Whether Christmas is drawn in this room: HCM's own room, open. */
    private static boolean ours(ClubhouseRoom room) {
        return room != null && room.open() && !room.hand() && room.site() != null;
    }

    /** The decoration for {@code room} now ({@link ClubDecor}'s by-the-date part). */
    List<ClubhousePlanner.Prop> props(ClubhouseRoom room) {
        ChristmasService.View v = view;
        if (!ours(room)) {
            return List.of();
        }
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        if (v.decorations()) {
            List<ChristmasDecor.Named> names = names(v);
            out.addAll(ChristmasDecor.props(room.site().box(), true, names, names, v.presents() ? v.unopened() : null));
        }
        out.addAll(fun.props(room)); // 0.66.0: the reindeer and Santa's plate (never throws)
        return out;
    }

    private static List<ChristmasDecor.Named> names(ChristmasService.View v) {
        List<ChristmasDecor.Named> out = new ArrayList<>();
        for (ChristmasRules.Seen s : v.listed()) {
            out.add(new ChristmasDecor.Named(s.id(), s.name()));
        }
        return out;
    }

    /** Where nobody walks while the tree stands in {@code room}: none when it doesn't. */
    List<Box> keepOut(ClubhouseRoom room) {
        if (!ours(room) || !view.decorations()) {
            return List.of();
        }
        return List.of(ChristmasDecor.keepOut(room.site().box()));
    }

    /**
     * Once a second while the room is open, with the visitors in it. Christmas's trouble is never the Clubhouse's:
     * anything that goes wrong takes Santa down with one WARN, and the moving parts rest a minute (the decoration
     * stays, {@link ClubDecor}'s).
     */
    void second(ClubhouseRoom room, long now, Collection<Player> visitors) {
        if (now >= restUntil) {
            try {
                secondSafe(room, now, visitors);
            } catch (RuntimeException | LinkageError e) {
                trouble(now, e);
            }
        }
        fun.second(room, ours(room), now, visitors, view); // 0.66.0: its pieces rest by themselves
    }

    private void trouble(long now, Throwable e) {
        restUntil = now + 60_000;
        String what = String.valueOf(e);
        if (!what.equals(trouble)) {
            trouble = what;
            club.log().log(java.util.logging.Level.WARNING, "Clubhouse: Christmas's Santa, snow or sparkles went wrong;"
                    + " the room stays open and they are tried again in a minute", e);
        }
        try {
            santa.remove();
        } catch (RuntimeException | LinkageError ignored) {
            // a game entity left behind is swept at the next start or chunk load
        }
    }

    private void secondSafe(ClubhouseRoom room, long now, Collection<Player> visitors) {
        ChristmasService s = service();
        try {
            view = s == null ? ChristmasService.View.NONE : s.view();
        } catch (RuntimeException e) {
            view = ChristmasService.View.NONE;
        }
        if (!ours(room)) {
            santa.remove();
            return;
        }
        santa.second(room, view.santa(), visitors, now, keepOut(room));
        if (!view.decorations()) {
            return;
        }
        World w = Bukkit.getWorld(room.world());
        Box box = room.site().box();
        List<Player> inMain = inMain(box, visitors);
        if (w == null || inMain.isEmpty()) {
            return;
        }
        // the star's glow, and each visitor's own present sparkling for them alone
        ChristmasDecor.Where tree = ChristmasDecor.Where.of(box);
        double sy = box.minY() + tree.treeY() + ChristmasDecor.starY();
        w.spawnParticle(Particle.END_ROD, box.minX() + tree.treeX(), sy, box.minZ() + tree.treeZ(),
                2, 0.25, 0.25, 0.25, 0.01);
        if (view.presents()) {
            List<ChristmasDecor.Named> names = names(view);
            for (Player p : inMain) {
                if (!view.unopened().contains(p.getUniqueId())) {
                    continue;
                }
                double[] top = ChristmasDecor.presentTop(box, names, p.getUniqueId());
                if (top != null) {
                    p.spawnParticle(Particle.WAX_ON, top[0], top[1], top[2], 4, 0.15, 0.2, 0.15, 0);
                }
            }
        }
    }

    /** Every tick: Santa's steps, and the snow. */
    void tick(ClubhouseRoom room, long now, Collection<Player> visitors) {
        fun.tick(now); // 0.66.0: the Elf's hop, the hint's pictures
        if (now < restUntil) {
            return;
        }
        try {
            tickSafe(room, now, visitors);
        } catch (RuntimeException | LinkageError e) {
            trouble(now, e);
        }
    }

    private void tickSafe(ClubhouseRoom room, long now, Collection<Player> visitors) {
        santa.tick(now);
        if (++ticks % SNOW_EVERY != 0 || !view.decorations() || !ours(room)) {
            return;
        }
        Box box = room.site().box();
        List<Player> inMain = inMain(box, visitors);
        if (inMain.isEmpty()) {
            return;
        }
        for (int i = 0; i < SNOW_FLAKES; i++) {
            double[] at = ChristmasDecor.snowPoint(box, rng.nextDouble(), rng.nextDouble(), rng.nextDouble(),
                    rng.nextDouble());
            for (Player p : inMain) {
                // drifting down: a snowflake sent on its way, slowly
                p.spawnParticle(Particle.SNOWFLAKE, at[0], at[1], at[2], 0, 0.05 * (rng.nextDouble() - 0.5), -1,
                        0.05 * (rng.nextDouble() - 0.5), 0.06);
            }
        }
    }

    private static List<Player> inMain(Box box, Collection<Player> visitors) {
        List<Player> out = new ArrayList<>();
        for (Player p : visitors) {
            Location l = p.getLocation();
            if (ChristmasDecor.insideMain(box, l.getX(), l.getY(), l.getZ())) {
                out.add(p);
            }
        }
        return out;
    }

    // ---- taps ---------------------------------------------------------------------------------------------------

    /**
     * A tap on {@code e} by {@code p} ({@code act}: the main hand's, or an attack; the off hand's only cancels): Santa or
     * a present. @return whether it was one (the caller cancels the event)
     */
    boolean tapped(Player p, Entity e, boolean act, long now) {
        try {
            int piece = fun.pieceOf(e); // 0.66.0: the Elf, a reindeer, Santa's plate
            if (piece >= 0) {
                if (act && once(p, now)) {
                    fun.tapped(p, e, piece, now);
                }
                return true;
            }
        } catch (RuntimeException | LinkageError ex) {
            return false; // not ours to answer
        }
        try {
            return tappedSafe(p, e, act, now);
        } catch (RuntimeException | LinkageError ex) {
            trouble(now, ex);
            return false;
        }
    }

    private boolean tappedSafe(Player p, Entity e, boolean act, long now) {
        if (santa.is(e)) {
            if (act && once(p, now)) {
                santaTap(p, now);
            }
            return true;
        }
        UUID owner = ChristmasDecor.presentOf(decor.keyOf(e));
        if (owner == null) {
            return false;
        }
        if (act && once(p, now)) {
            presentTap(p, owner);
        }
        return true;
    }

    private boolean once(Player p, long now) {
        Long last = taps.get(p.getUniqueId());
        if (last != null && now - last < TAP_MS && now >= last) {
            return false;
        }
        taps.put(p.getUniqueId(), now);
        return true;
    }

    private void santaTap(Player p, long now) {
        ChristmasService s = service();
        santa.tapped(p, now);
        if (s == null) {
            return;
        }
        ChristmasService.Gift g = s.santaGives(p);
        Location at = p.getLocation();
        switch (g) {
            case KEEPSAKE, CANE -> {
                ChristmasService.jingle(p, at);
                p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1.2, 0), 10, 0.4, 0.4, 0.4, 0);
            }
            case NO_ROOM -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
                p.sendMessage(Text.of("&fSanta has a candy cane for you! &7Make room in your pockets first."));
            }
            case ENOUGH -> p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, 0.8f);
            default -> {
            }
        }
    }

    private void presentTap(Player p, UUID owner) {
        Location at = p.getLocation();
        if (!owner.equals(p.getUniqueId())) {
            String name = view.nameOf(owner);
            p.sendMessage(Text.of("&7That one is for &f" + (name == null ? "someone else" : name) + "&7!"));
            p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.5f, 0.7f);
            return;
        }
        ChristmasService s = service();
        if (s == null) {
            return;
        }
        ChristmasService.Open o = s.openPresent(p);
        switch (o) {
            case OPENED -> burst(p);
            case NO_ROOM -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
                p.sendMessage(Text.of("&fThis present is yours! &7Make room in your pockets first."));
            }
            case ALREADY -> p.sendMessage(Text.of("&7You opened your present already. Merry Christmas!"));
            default -> {
            }
        }
    }

    /** Confetti and fireworks over the present, for everyone near (the opener's own title and jingle are the service's). */
    private void burst(Player p) {
        ClubhouseRoom room = club.liveRoom();
        if (room == null || room.site() == null) {
            return;
        }
        double[] top = ChristmasDecor.presentTop(room.site().box(), names(view), p.getUniqueId());
        if (top == null) {
            return;
        }
        World w = p.getWorld();
        Location at = new Location(w, top[0], top[1], top[2]);
        w.spawnParticle(Particle.FIREWORK, at, 40, 0.3, 0.3, 0.3, 0.12);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 30, 0.4, 0.4, 0.4, 0.3);
        Color[] confetti = {Color.RED, Color.LIME, Color.YELLOW, Color.AQUA, Color.FUCHSIA, Color.ORANGE};
        for (Color c : confetti) {
            w.spawnParticle(Particle.DUST, at, 8, 0.5, 0.5, 0.5, 0, new Particle.DustOptions(c, 1.2f));
        }
        w.playSound(at, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.2f);
    }

    /** {@code id} left the Clubhouse. */
    void gone(UUID id) {
        taps.remove(id);
        santa.gone(id);
        fun.gone(id);
    }

    /** Santa goes at once (the room closed or moved, the Clubhouse stopped); the decoration is {@link ClubDecor}'s. */
    void remove() {
        try {
            santa.remove();
        } catch (RuntimeException | LinkageError ignored) {
            // swept at the next start
        }
        view = ChristmasService.View.NONE;
        fun.remove();
    }

    /** 0.66.0, for the admins: the Elf, the reindeer and Santa's plate now. */
    List<String> funLines(ClubhouseRoom room) {
        return fun.statusLines(room);
    }

    /** 0.66.0, for the admins: where each reindeer is. */
    List<String> deerLines(ClubhouseRoom room) {
        return fun.deerLines(room);
    }

    /** For the admins' status. */
    String statusLine() {
        return "Christmas: " + (view.decorations() ? "decorated" : "not decorated") + (view.presents()
                ? ", " + view.unopened().size() + " present(s) under the tree" : "") + "; " + santa.statusLine();
    }

    /** Whether Santa is in the room. */
    boolean santaHere() {
        return santa.here();
    }
}
