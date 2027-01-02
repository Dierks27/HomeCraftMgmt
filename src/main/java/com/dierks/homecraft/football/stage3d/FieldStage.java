package com.dierks.homecraft.football.stage3d;

import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.pack.FootballFigures;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Stands a {@link FieldScene} in a world: one item display for each thing, all of them in the field's middle and only moved inside
 * themselves, so that the players' own computers glide them, as {@code TvStage} does on its wall. Only what changed is sent.
 *
 * <p>Everything on it is a picture of ours: whoever has not got the pack is not shown it, or he would see sheets of paper run
 * about. Nobody else is ever told of it, nothing is saved, and {@link #remove} takes all of it away.
 */
public final class FieldStage implements Stage3d {

    private static final class Up {
        Prop prop;
        Display entity;
        final Seen seen = new Seen();
    }

    /** A way shorter than this nobody sees, blocks: a hair on the table, two fingers in the stadium. */
    static double still(Place place) {
        return place.yard() < 0.5 ? 0.0025 : 0.02;
    }

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final Predicate<Player> hasPack;
    private final World world;
    private final Place place;
    private final Men men;
    private final List<Up> ups = new ArrayList<>();
    private final Set<UUID> shown = new HashSet<>();
    private FieldScene scene;
    private boolean whole;

    public FieldStage(Plugin plugin, Consumer<Entity> tag, Predicate<Player> hasPack, World world, Place place, Men men) {
        this.plugin = plugin;
        this.tag = tag;
        this.hasPack = hasPack;
        this.world = world;
        this.place = place;
        this.men = men;
    }

    /** The small field where no table stands: from the next {@link #raise} on it brings its own. */
    public FieldStage whole(boolean now) {
        whole = now;
        return this;
    }

    @Override
    public Place place() {
        return place;
    }

    @Override
    public boolean alive() {
        for (Up u : ups) {
            if (!u.entity.isValid()) {
                return false;
            }
        }
        return !ups.isEmpty();
    }

    @Override
    public int entities() {
        return ups.size();
    }

    @Override
    public void raise(Tableau first) {
        remove();
        scene = new FieldScene(place, whole, men == Men.PARTS);
        Location at = new Location(world, place.x(), place.y(), place.z(), 0f, 0f);
        for (Prop p : scene.props()) {
            Up u = new Up();
            u.prop = p;
            u.entity = p.written ? world.spawn(at, TextDisplay.class, e -> {
                hide(e);
                e.setLineWidth(10_000);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(0));
                e.setShadowed(false);
            }) : world.spawn(at, ItemDisplay.class, e -> {
                hide(e);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            });
            ups.add(u);
        }
    }

    /** Nothing is on: only the empty field. Only what it takes is put up; for a game it is {@link #raise}d anew. */
    public void bare(Sky sky) {
        raise(null);
        scene.bare(sky);
        ups.removeIf(u -> {
            if (!u.prop.on) {
                u.entity.remove();
            }
            return !u.prop.on;
        });
        for (Up u : ups) {
            draw(u.prop, u, 0);
        }
    }

    private void hide(Display e) {
        e.setVisibleByDefault(false); // first: nobody ever hears of it but those it is shown to
        tag.accept(e);
        e.setPersistent(false);
        e.setBillboard(Display.Billboard.FIXED);
        e.setBrightness(new Display.Brightness(15, 15));
        e.setViewRange(0f);
        e.setTeleportDuration(0);
    }

    @Override
    public void viewers(Collection<? extends Player> now) {
        Set<UUID> ids = new HashSet<>();
        for (Player p : now) {
            if (hasPack.test(p)) {
                ids.add(p.getUniqueId());
                if (shown.add(p.getUniqueId())) {
                    ups.forEach(u -> p.showEntity(plugin, u.entity));
                }
            }
        }
        shown.removeIf(id -> {
            if (ids.contains(id)) {
                return false;
            }
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                ups.forEach(u -> p.hideEntity(plugin, u.entity));
            }
            return true;
        });
    }

    @Override
    public void draw(Tableau now, int glide) {
        scene.fill(now, glide <= 0);
        for (Up u : ups) {
            draw(u.prop, u, glide);
        }
    }

    private void draw(Prop p, Up u, int glide) {
        int what = u.seen.next(p, glide, still(place));
        if ((what & Seen.GONE) != 0) {
            u.entity.setViewRange(0f);
            return;
        }
        if ((what & Seen.LOOK) != 0) {
            switch (u.entity) {
                case ItemDisplay e -> e.setItemStack(FootballFigures.stack(p.figure));
                case TextDisplay e -> {
                    e.text(Component.text(p.words.text(), TextColor.color(p.words.rgb())));
                    e.setBillboard(p.words.turns() ? Display.Billboard.CENTER : Display.Billboard.FIXED);
                    e.setBackgroundColor(Color.fromARGB(p.words.turns() ? 0xC0101318 : 0));
                }
                default -> {
                }
            }
        }
        if ((what & Seen.MOVED) != 0) {
            int takes = (what & Seen.JUMPS) != 0 ? 0 : glide;
            Seen at = u.seen;
            if (p.written && p.words.turns()) { // letters that turn to whoever looks turn round the spot they stand on
                u.entity.setTeleportDuration(takes);
                u.entity.teleport(new Location(world, place.x() + at.x, place.y() + at.y, place.z() + at.z, 0f, 0f));
                if (takes == 0) {
                    u.entity.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f((float) p.sx), new Quaternionf()));
                }
            } else {
                u.entity.setInterpolationDuration(takes);
                u.entity.setInterpolationDelay(0);
                u.entity.setTransformation(transformation(p, at.x, at.y, at.z));
            }
        }
        if ((what & Seen.COMES) != 0) {
            u.entity.setViewRange(place.yard() < 0.5 ? 1f : 4f);
        }
    }

    /** Where it is in the display's own measures. */
    static Transformation transformation(Prop p, double x, double y, double z) {
        Vector3f at = new Vector3f((float) x, (float) y, (float) z);
        if (p.written) { // letters that lie there, their middle on the spot: a row's middle is so far over its foot
            at.sub(p.turn.transform(new Vector3f((float) (0.0125 * p.sx), (float) (0.15 * p.sy), 0)));
        } else if (!p.middle) { // an item stands round its middle
            at.add(0, (float) (p.sy / 2), 0);
        }
        return new Transformation(at, new Quaternionf(p.turn), new Vector3f((float) p.sx, (float) p.sy, (float) p.sz), new Quaternionf());
    }

    @Override
    public void remove() {
        ups.forEach(u -> u.entity.remove());
        ups.clear();
        shown.clear();
    }
}
