package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.FootballArt;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The stage: draws a {@link Picture} on a wall. One text display for each {@link Slot}, all standing in the middle of the
 * screen and only moved inside themselves, so the players' own computers glide them from one place to the next. A plain
 * rectangle is a text display's coloured ground, everything else letters: no block is changed, and nothing needs the pack but
 * our own pictures, for which whoever has not got it sees stand-ins (see {@link #either}).
 *
 * <p>The glass under what one reads is a thing of its own, an item of the pack: the game paints see-through items after all letters,
 * so the picture is seen through it, while the see-through ground of a text display would hide whatever it paints later. Whoever
 * has not got the pack reads the words without it; they have a shadow.
 *
 * <p>A black box behind it and a frame round it cover whatever hangs on that wall while it is on. Everybody it is not shown
 * to is never told of it, nothing of it is saved, and {@link #remove} takes all of it away.
 */
public final class TvStage implements Screen {

    /**
     * Where the screen is: the middle of its face, the way it looks (a yaw), its size in blocks.
     */
    public record Wall(World world, double x, double y, double z, float yaw, double wide, double high) {
    }

    /** The picture's middle is this far before the wall when nothing says otherwise ({@link Slot#deep}). */
    private static final double BACK = 0.1;
    private static final double FRAME = 0.2;
    private static final double FRAME_OUT = 0.36;
    private static final double FRAME_IN = 0.08;
    private static final double POINT = 0.025;

    private static final Key FONT = Key.key(ClubModels.NS, FootballArt.FONT);

    private static final class Up {
        Display entity;
        boolean on;
        int which;
        Look look;
        double x;
        double y;
        double deep;
        double w;
        double h;
        double turn;
        /** How far it has faded in, of {@link FootballArt#GLASS}. */
        int shine;
    }

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final Wall wall;
    /** Blocks of the wall to a block of the picture, the picture whole. */
    private final double size;
    private final List<Entity> box = new ArrayList<>();
    private final List<Up> ups = new ArrayList<>();
    private final Set<UUID> shown = new HashSet<>();
    private final Predicate<Player> hasPack;
    private final Set<UUID> glassy = new HashSet<>();
    private final Map<Look, Component> known = new HashMap<>();
    /** Which of the picture's things it shows, how high that is in the picture's own blocks, and from how far it is seen. */
    private final Function<Picture, List<Slot>> what;
    private final double tall;
    private final float seen;
    /** A little board on a table has a little frame, and its layers lie closer. */
    private final double thin;

    public TvStage(Plugin plugin, Consumer<Entity> tag, Predicate<Player> hasPack, Wall wall) {
        this(plugin, tag, hasPack, wall, Picture::slots, Lens.HIGH);
    }

    private TvStage(Plugin plugin, Consumer<Entity> tag, Predicate<Player> hasPack, Wall wall, Function<Picture, List<Slot>> what, double tall) {
        this.plugin = plugin;
        this.hasPack = hasPack;
        this.tag = tag;
        this.wall = wall;
        this.what = what;
        this.tall = tall;
        this.size = Math.min(wall.wide / Lens.WIDE, wall.high / tall);
        this.seen = (float) Math.max(1, size);
        this.thin = tall < Lens.HIGH ? Math.min(1, size) : 1;
    }

    /**
     * A scoreboard that follows the same picture: the score strip, and over it one field for words ({@link Board}); nothing of the
     * field, so it costs next to nothing. {@link Lens#WIDE} wide to {@link Board#HIGH} high.
     */
    public static Screen board(Plugin plugin, Consumer<Entity> tag, Predicate<Player> hasPack, Wall wall) {
        return new TvStage(plugin, tag, hasPack, wall, new Board()::of, Board.HIGH);
    }

    @Override
    public Wall wall() {
        return wall;
    }

    /** Is all of it still there? */
    @Override
    public boolean alive() {
        if (box.isEmpty()) {
            return false;
        }
        for (Entity e : box) {
            if (!e.isValid()) {
                return false;
            }
        }
        for (Up u : ups) {
            if (!u.entity.isValid()) {
                return false;
            }
        }
        return true;
    }

    /** Puts the box, the frame and one empty display for each thing of the picture there, seen by nobody yet. */
    @Override
    public void raise(Picture picture) {
        remove();
        Location at = new Location(wall.world, wall.x, wall.y, wall.z, wall.yaw, 0f);
        double w = wall.wide / 2;
        double h = wall.high / 2;
        double t = thin;
        double deep = FRAME * t;
        block(at, Material.BLACK_CONCRETE, -w, -h, 0.004, w, h, BACK * t, 2);
        double o = FRAME_OUT * t;
        double i = FRAME_IN * t;
        block(at, Material.POLISHED_BLACKSTONE, -w - o, -h - 0.2 * t, 0.002, w + o, -h + 0.06 * t, deep, 9);
        block(at, Material.POLISHED_BLACKSTONE, -w - o, h - 0.06 * t, 0.002, w + o, h + 0.12 * t, deep, 9);
        block(at, Material.POLISHED_BLACKSTONE, -w - o, -h + 0.06 * t, 0.002, -w + i, h - 0.06 * t, deep, 9);
        block(at, Material.POLISHED_BLACKSTONE, w - i, -h + 0.06 * t, 0.002, w + o, h - 0.06 * t, deep, 9);
        // a thin bright lip under the picture and the little green light that says it is on
        block(at, Material.LIGHT_GRAY_CONCRETE, -w - o, -h - 0.2 * t, deep, w + o, -h - 0.17 * t, deep + 0.006 * t, 12);
        block(at, Material.LIME_CONCRETE, w + 0.12 * t, -h - 0.1 * t, deep, w + 0.18 * t, -h - 0.04 * t, deep + 0.008 * t, 15);
        for (Slot s : what.apply(picture)) {
            Up u = new Up();
            u.entity = s.glass ? wall.world.spawn(at, ItemDisplay.class, e -> {
                hide(e);
                e.setBillboard(Display.Billboard.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                e.setViewRange(0f);
                e.setTeleportDuration(0);
            }) : wall.world.spawn(at, TextDisplay.class, e -> {
                hide(e);
                e.setBillboard(Display.Billboard.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setLineWidth(10_000);
                e.setShadowed(false);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(0));
                e.setAlignment(TextDisplay.TextAlignment.CENTER);
                e.setViewRange(0f);
                e.setTeleportDuration(0);
            });
            ups.add(u);
        }
    }

    private void hide(Entity e) {
        e.setVisibleByDefault(false); // first: nobody ever hears of it but those it is shown to
        tag.accept(e);
        e.setPersistent(false);
    }

    private void block(Location at, Material m, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        box.add(wall.world.spawn(at, BlockDisplay.class, e -> {
            hide(e);
            e.setBlock(m.createBlockData());
            e.setViewRange(seen);
            e.setBrightness(new Display.Brightness(light, light));
            e.setTransformation(new Transformation(new Vector3f((float) x0, (float) y0, (float) z0), new Quaternionf(),
                    new Vector3f((float) (x1 - x0), (float) (y1 - y0), (float) (z1 - z0)), new Quaternionf()));
        }));
    }

    /** Shows it to these and nobody else. */
    @Override
    public void viewers(Collection<? extends Player> now) {
        Set<UUID> ids = new HashSet<>();
        for (Player p : now) {
            ids.add(p.getUniqueId());
            if (shown.add(p.getUniqueId())) {
                each(e -> {
                    if (!(e instanceof ItemDisplay)) {
                        p.showEntity(plugin, e);
                    }
                });
            }
            boolean sees = hasPack.test(p);
            if (sees ? glassy.add(p.getUniqueId()) : glassy.remove(p.getUniqueId())) {
                each(e -> {
                    if (e instanceof ItemDisplay && sees) {
                        p.showEntity(plugin, e);
                    } else if (e instanceof ItemDisplay) {
                        p.hideEntity(plugin, e);
                    }
                });
            }
        }
        shown.removeIf(id -> {
            if (ids.contains(id)) {
                return false;
            }
            glassy.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                each(e -> p.hideEntity(plugin, e));
            }
            return true;
        });
    }

    private void each(Consumer<Entity> what) {
        box.forEach(what);
        for (Up u : ups) {
            what.accept(u.entity);
        }
    }

    /**
     * Draws the picture as it is now; only what changed is sent.
     *
     * @param glide ticks to glide from where things are, or 0: everything is there at once
     */
    @Override
    public void draw(Picture picture, int glide) {
        List<Slot> slots = what.apply(picture);
        for (int i = 0; i < ups.size(); i++) {
            draw(slots.get(i), ups.get(i), glide);
        }
        if (known.size() > 6000) {
            known.clear();
        }
    }

    private void draw(Slot s, Up u, int glide) {
        if (!s.on) {
            if (u.on && s.fades && glide > 0 && u.shine > 1) {
                shine(u, u.shine - 1);
            } else if (u.on) {
                u.on = false;
                u.entity.setViewRange(0f);
            }
            return;
        }
        Display e = u.entity;
        boolean jump = glide <= 0 || !u.on || u.which != s.which;
        if (!s.look.equals(u.look)) {
            if (e instanceof TextDisplay words) {
                dress(words, s.look, u.look == null);
            }
            u.look = s.look;
        }
        if (s.fades && (!u.on || u.shine < FootballArt.GLASS)) {
            shine(u, glide <= 0 ? FootballArt.GLASS : u.on ? u.shine + 1 : 1);
        }
        if (jump || Math.abs(s.x - u.x) > 4e-4 || Math.abs(s.y - u.y) > 4e-4 || Math.abs(s.deep - u.deep) > 1e-4 || Math.abs(s.w - u.w) > 4e-4
                || Math.abs(s.h - u.h) > 4e-4 || s.turn != u.turn) {
            e.setInterpolationDuration(jump ? 0 : glide);
            e.setInterpolationDelay(0);
            e.setTransformation(place(s, jump && glide > 0));
            u.x = s.x + (jump && glide > 0 ? s.lateX : 0);
            u.y = s.y + (jump && glide > 0 ? s.lateY : 0);
            u.deep = s.deep;
            u.w = s.w;
            u.h = s.h;
            u.turn = s.turn;
        }
        u.which = s.which;
        if (!u.on) {
            u.on = true;
            e.setViewRange(seen);
        }
    }

    /**
     * The glass comes and goes in a few steps, the letters are there from the second on: half see-through ones would show the black
     * box behind everything instead of the grass.
     */
    private static void shine(Up u, int now) {
        u.shine = now;
        switch (u.entity) {
            case TextDisplay words -> words.setTextOpacity(now > 1 ? (byte) 255 : HIDDEN);
            case ItemDisplay glass -> glass.setItemStack(Panes.ALL.get(now - 1));
            default -> {
            }
        }
    }

    /** Of 255; under 26 the game draws nothing of a letter. */
    private static final byte HIDDEN = 4;

    private static final class Panes {
        /** From hardly there to as dark as it gets. */
        static final List<ItemStack> ALL = new ArrayList<>();

        static {
            for (int i = 1; i <= FootballArt.GLASS; i++) {
                ItemStack it = new ItemStack(Material.PAPER);
                ItemMeta meta = it.getItemMeta();
                meta.setItemModel(NamespacedKey.fromString(FootballArt.glassId(i)));
                it.setItemMeta(meta);
                ALL.add(it);
            }
        }
    }

    private Transformation place(Slot s, boolean late) {
        double x = s.x + (late ? s.lateX : 0) - Lens.WIDE / 2;
        double y = s.y + (late ? s.lateY : 0) - tall / 2;
        if (s.look instanceof Look.Glass) { // an item stands round its middle
            return new Transformation(new Vector3f((float) ((x + s.w / 2) * size), (float) ((y + s.h / 2) * size), (float) (s.deep * thin)), new Quaternionf(),
                    new Vector3f((float) (s.w * size), (float) (s.h * size), 1f), new Quaternionf());
        }
        if (s.look instanceof Look.Plain) {
            // the ground of a single blank is 5 points wide, 2 of them left of the middle, and 10 high
            return new Transformation(new Vector3f((float) ((x + 0.4 * s.w) * size), (float) (y * size), (float) (s.deep * thin)), new Quaternionf(),
                    new Vector3f((float) (s.w * 8 * size), (float) (s.h * 4 * size), 1f), new Quaternionf());
        }
        double aside = s.look instanceof Look.Bench || s.look instanceof Look.Drawn d && d.letters().length() > 1 ? 1 : 0.5; // letters stand a little right of the middle
        Quaternionf turn = new Quaternionf().rotateZ((float) Math.toRadians(s.turn));
        Vector3f off = turn.transform(new Vector3f((float) (aside * POINT), (float) (foot(s.look) * POINT), 0));
        return new Transformation(new Vector3f((float) ((x - off.x * s.w) * size), (float) ((y - off.y * s.h) * size), (float) (s.deep * thin)),
                new Quaternionf(), new Vector3f((float) (s.w * size), (float) (s.h * size), 0.5f), turn);
    }

    /** Our own letters end two points over the foot of the row they stand in; words are counted from the row's foot. */
    private static double foot(Look look) {
        return look instanceof Look.Words ? 0 : 2;
    }

    private void dress(TextDisplay e, Look look, boolean first) {
        switch (look) {
            case Look.Plain p -> {
                if (first) {
                    e.text(Component.text(" "));
                }
                e.setBackgroundColor(Color.fromRGB(p.rgb()));
            }
            case Look.Words w -> {
                e.text(Component.text(w.text(), TextColor.color(w.rgb())));
                e.setShadowed(w.shadow());
                e.setBackgroundColor(Color.fromARGB(w.ground()));
            }
            case Look.Glass g -> {
            }
            case Look.Bench b -> e.text(either(parts(b.parts()), Component.empty()));
            case Look.Emblem h -> e.text(either(parts(h.parts()), Component.empty()));
            case Look.Man m -> e.text(known.computeIfAbsent(m, k -> man(m)));
            case Look.Drawn d -> {
                Component ours = Component.text(d.letters(), TextColor.color(d.rgb()));
                if (!d.over().isEmpty()) {
                    ours = Component.text().append(ours).append(before(Component.text(d.over(), TextColor.color(d.overRgb())))).build();
                }
                e.text(either(ours, Component.text(d.instead(), TextColor.color(d.insteadRgb()))));
            }
        }
    }

    /** Five letters over each other, each in its colour, and his number; without the pack a pawn in the shirt's colour. */
    static Component man(Look.Man m) {
        return either(parts(m.parts()), Component.text("\u265F", TextColor.color(m.kit().shirt())));
    }

    private static Component parts(List<Look.Part> parts) {
        TextComponent.Builder b = Component.text();
        for (Look.Part p : parts) {
            Component c = Component.text(p.letters(), TextColor.color(p.rgb()));
            b.append(p.before() ? before(c) : c);
        }
        return b.build();
    }

    /**
     * Letters that lie on others of the same text. Which of them the game draws first nobody can say (it goes by the sheet it
     * keeps them on), but one with a shadow it holds a hair nearer to us; the shadow itself is so thin that it is never seen.
     */
    private static Component before(Component letters) {
        return letters.shadowColor(ShadowColor.shadowColor(0x01000000));
    }

    /**
     * Our own letters for whoever has the pack, something plain for whoever has not. Nobody has to be asked: the pack's
     * language file knows the key and takes the first, without it the second is written.
     */
    static Component either(Component ours, Component instead) {
        return Component.translatable(FootballArt.EITHER, "%2$s").arguments(ours.font(FONT), instead);
    }

    @Override
    public void remove() {
        each(Entity::remove);
        box.clear();
        ups.clear();
        shown.clear();
        glassy.clear();
    }
}
