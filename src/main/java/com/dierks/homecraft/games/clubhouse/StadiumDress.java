package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.football.tv.Kit;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.FootballFigures;
import com.dierks.homecraft.pack.FootballPaint;
import com.dierks.homecraft.pack.StadiumArt;
import com.dierks.homecraft.pack.StadiumArt.Mood;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * What the stadium wears for a game, all of it displays, for the hosts change with the game: the grass with its lines and end
 * zones, the hosts' colour round the upper tier, flags on the rim, and the people: they sit, they jump up when the hosts score, and
 * the wave goes round in a break. With no game on the grass is plain and the seats are empty.
 *
 * <p>Nobody ever hears of any of it but those it is shown to, and nothing of it is saved. Main thread only.
 */
final class StadiumDress {

    /** The ribbon and the flags while nobody plays. */
    private static final int NOBODY = 0x5D6873;
    /** From how far all of it is seen, in the game's own measure (64 blocks each). */
    private static final float FAR = 3f;
    /** The grass's colours lie this much over the blocks: a man's own shadow is drawn a little over that. */
    private static final double PAINT = 0.008;
    /** The row of both benches, an offset from the box's corner. */
    private static final double BENCH = 20.4;
    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final World world;
    private final Box box;
    private final List<Entity> all = new ArrayList<>();
    private final StadiumCrowd crowd = new StadiumCrowd();
    private final List<ItemDisplay> people = new ArrayList<>();
    /** Ten yards each, the end zones first and last. */
    private final List<ItemDisplay> grass = new ArrayList<>();
    private final List<ItemDisplay> beside = new ArrayList<>();
    private final TextDisplay[] names = new TextDisplay[2];
    private final ItemDisplay[] benches = new ItemDisplay[2];
    private final List<TextDisplay> ribbons = new ArrayList<>();
    private final List<ItemDisplay> flags = new ArrayList<>();
    private final Viewers shown;
    private int hosts = NOBODY;
    private int guests = NOBODY;
    private int beat;

    StadiumDress(Plugin plugin, Consumer<Entity> tag, World world, Box box) {
        this.plugin = plugin;
        this.tag = tag;
        this.world = world;
        this.box = box;
        this.shown = new Viewers(plugin);
    }

    // ---- putting it up -----------------------------------------------------------------------------------------------------

    boolean up() {
        return !all.isEmpty();
    }

    boolean alive() {
        for (Entity e : all) {
            if (!e.isValid()) {
                return false;
            }
        }
        return !all.isEmpty();
    }

    int entities() {
        return all.size();
    }

    /** All of it, seen by nobody yet, in nobody's colours. */
    void raise() {
        remove();
        double x0 = box.minX();
        double y0 = box.minY() + StadiumPlan.GRASS;
        double z0 = box.minZ();
        for (int ten = -1; ten <= 10; ten++) { // ten yards each; the end zones take the hosts' colour
            double x = x0 + StadiumPlan.FIELD[0] + ten * 10 - 50;
            ItemDisplay e = item(x, y0 + PAINT, z0 + StadiumPlan.FIELD[1], -90f, null);
            e.setTransformation(whole(new Vector3f(0, 8 / 16f * YARDS, 0), new Vector3f(YARDS)));
            grass.add(e);
        }
        for (int i = 0; i < 2; i++) { // the hosts' name in them, read from the middle of the field; and the two benches on the far side
            int way = i == 0 ? -1 : 1;
            names[i] = world.spawn(new Location(world, x0 + StadiumPlan.FIELD[0] + way * 55, y0 + 0.05, z0 + StadiumPlan.FIELD[1], 0f, 0f), TextDisplay.class, e -> {
                hide(e);
                e.setLineWidth(10_000);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(0));
            });
            all.add(names[i]);
            benches[i] = item(x0 + StadiumPlan.FIELD[0] + way * 15, y0, z0 + BENCH, 0f, null);
            float man = (float) Place.MAN;
            benches[i].setTransformation(whole(new Vector3f(0, man / 2, 0), new Vector3f(man)));
        }
        // the grass beside it, out to the wall
        double half = 27;
        double near = StadiumPlan.FIELD[1] + half;
        double far = StadiumPlan.FIELD[1] - half;
        plain(20, 156, near, 80.5, y0);
        plain(20, 156, 16.5, far, y0);
        plain(19.5, 28, far, near, y0);
        plain(148, 156.5, far, near, y0);
        // a ribbon of light between the tiers
        double low = box.minY() + StadiumPlan.SECOND - 2.3;
        ribbons.add(ribbon(x0 + 88, low, z0 + 8.06, 0f));
        ribbons.add(ribbon(x0 + 11.06, low, z0 + 48.5, -90f));
        ribbons.add(ribbon(x0 + 164.94, low, z0 + 48.5, 90f));
        for (double[] f : FLAGS) {
            ItemDisplay e = item(x0 + f[0], box.minY() + StadiumPlan.RIM, z0 + f[1], 0f, StadiumItems.of(StadiumArt.FLAG, List.of(), NOBODY, 0xF4F4F4));
            e.setTransformation(whole(new Vector3f(0, 1.1f, 0), new Vector3f(2.2f)));
            flags.add(e);
        }
        for (StadiumCrowd.Piece p : crowd.all()) {
            ItemDisplay e = item(x0 + p.x(), box.minY() + p.y(), z0 + p.z(), p.yaw(), null);
            e.setBrightness(new Display.Brightness(13, 15));
            e.setTransformation(sits(0));
            people.add(e);
        }
        nobody();
    }

    /** The paint's pieces are so many yards to a block of a display. */
    private static final float YARDS = FootballFigures.YARDS;
    private static final double[][] FLAGS = {{40, 2.5}, {52, 2.5}, {124, 2.5}, {136, 2.5}, {5.5, 34}, {5.5, 48.5}, {5.5, 63}, {170.5, 34}, {170.5, 48.5}, {170.5, 63}};

    private void plain(double ax, double bx, double az, double bz, double y) {
        beside.add(slab(box.minX() + (ax + bx) / 2, y + PAINT - 0.01, box.minZ() + (az + bz) / 2, bx - ax, 0.02, bz - az, NOBODY));
    }

    private TextDisplay ribbon(double x, double y, double z, float yaw) {
        TextDisplay made = world.spawn(new Location(world, x, y, z, yaw, 0f), TextDisplay.class, e -> {
            hide(e);
            e.setLineWidth(100_000);
            e.setDefaultBackground(false);
            e.setTransformation(whole(new Vector3f(), new Vector3f(RIBBON)));
        });
        all.add(made);
        return made;
    }

    /** How big its letters are (40 points to a block at 1), and how long it is on the far side and at the ends, blocks. */
    private static final float RIBBON = 5f;
    private static final double[] RIBBON_LONG = {107, 35, 35};

    /** A word again and again, as often as it fits on so many blocks; with no word the bare band. */
    static String band(String word, double blocks) {
        double points = blocks * 40 / RIBBON;
        if (word.isEmpty()) {
            return " ".repeat((int) (points / 4)); // a blank is four points
        }
        String one = word + "   \u2605   ";
        double long_ = word.length() * 6 + 32;
        return ("   \u2605   " + one.repeat((int) Math.max(1, (points - 32) / long_))).trim();
    }

    private ItemDisplay slab(double x, double y, double z, double wide, double high, double deep, int rgb) {
        ItemDisplay e = item(x, y, z, 0f, StadiumItems.of(StadiumArt.PLAIN, List.of(), rgb));
        e.setTransformation(whole(new Vector3f(), new Vector3f((float) wide, (float) high, (float) deep)));
        return e;
    }

    private ItemDisplay item(double x, double y, double z, float yaw, ItemStack stack) {
        ItemDisplay made = world.spawn(new Location(world, x, y, z, yaw, 0f), ItemDisplay.class, e -> {
            hide(e);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            if (stack != null) {
                e.setItemStack(stack);
            }
        });
        all.add(made);
        return made;
    }

    private void hide(Display e) {
        e.setVisibleByDefault(false); // first: nobody ever hears of it but those it is shown to
        tag.accept(e);
        e.setPersistent(false);
        e.setBillboard(Display.Billboard.FIXED);
        e.setBrightness(new Display.Brightness(15, 15));
        e.setViewRange(FAR);
    }

    private static Transformation whole(Vector3f at, Vector3f size) {
        return new Transformation(at, new Quaternionf(), size, new Quaternionf());
    }

    /** A piece's foot is the front edge of its first row ({@link StadiumArt}). */
    private static Transformation sits(double up) {
        return whole(new Vector3f(0, (float) (2 + up), -1.5f), new Vector3f(4f));
    }

    void viewers(Collection<? extends Player> now) {
        shown.only(now, all);
    }

    void remove() {
        all.forEach(Entity::remove);
        all.clear();
        people.clear();
        grass.clear();
        beside.clear();
        ribbons.clear();
        flags.clear();
        shown.clear();
        hosts = NOBODY;
        guests = NOBODY;
        sky = null;
        game = null;
    }

    // ---- a game ------------------------------------------------------------------------------------------------------------

    /** Is a game on, as far as this knows? Null: nothing is up. */
    private Boolean game;

    /** Nobody plays: no colours, and the seats are empty. May be said again and again. */
    void nobody() {
        if (Boolean.FALSE.equals(game)) {
            return;
        }
        game = false;
        light(Sky.DAY, 0);
        colours(NOBODY, NOBODY, 0xF4F4F4, "");
        for (int i = 0; i < 2; i++) {
            names[i].text(Component.empty());
            benches[i].setItemStack(null);
        }
        kits[0] = kits[1] = null;
        crowd.all(Mood.AWAY, changes);
    }

    /** These two play now: the grass, the ribbon, the flags and the shirts of those who came. */
    void game(Tableau now) {
        game = true;
        Kit home = now.homeKit;
        Kit away = Kit.home(now.away);
        light(now.sky, home.shirt());
        String name = now.home.name().toUpperCase(Locale.ROOT);
        colours(home.shirt(), away.shirt(), home.second(), name);
        kits[0] = now.homeKit;
        kits[1] = now.awayKit;
        sitting[0] = sitting[1] = -1;
        int ink = Kit.apart(home.second(), home.shirt()) > 200 ? home.second() : Kit.ink(home.shirt());
        float size = (float) Math.min(6.4 / 7, 44.0 / (name.length() * 6)) * 40;
        for (int i = 0; i < 2; i++) { // flat on the grass, the tops of its letters toward the end line
            names[i].text(Component.text(name, TextColor.color(ink)));
            Quaternionf turn = new Quaternionf().rotateY((float) (i == 0 ? Math.PI / 2 : -Math.PI / 2)).rotateX((float) -Math.PI / 2);
            names[i].setTransformation(new Transformation(turn.transform(new Vector3f(-0.0125f * size, -0.15f * size, 0)), turn, new Vector3f(size), new Quaternionf()));
        }
        crowd.all(Mood.SIT, changes);
    }

    private final Kit[] kits = new Kit[2];
    /** How each bench is just now: 0 they sit, 1 and 2 they jump. */
    private final int[] sitting = new int[2];
    private Sky sky;
    private int zone;

    /** The grass in that light; {@code zone}: the end zones' colour, 0 for none. */
    private void light(Sky now, int zone) {
        if (now == sky && zone == this.zone) {
            return;
        }
        sky = now;
        this.zone = zone;
        int[] g = now.ground();
        for (int i = 0; i < grass.size(); i++) {
            boolean end = (i == 0 || i == grass.size() - 1) && zone != 0;
            grass.get(i).setItemStack(FootballFigures.stack(FootballPaint.piece(i - 1, true, g[3], end ? zone : g[0], end ? zone : g[1])));
        }
        beside.forEach(e -> e.setItemStack(StadiumItems.of(StadiumArt.PLAIN, List.of(), g[2])));
    }

    private void colours(int home, int away, int second, String word) {
        hosts = home;
        guests = away;
        for (int i = 0; i < ribbons.size(); i++) {
            ribbons.get(i).text(Component.text(band(word, RIBBON_LONG[i]), TextColor.color(Kit.apart(second, home) > 200 ? second : Kit.ink(home))));
            ribbons.get(i).setBackgroundColor(Color.fromRGB(home));
        }
        flags.forEach(e -> e.setItemStack(StadiumItems.of(StadiumArt.FLAG, List.of(), home, second)));
    }

    /** Both teams' men on their benches: they jump when theirs score. */
    private void bench(int i, boolean cheers) {
        int now = cheers ? 1 + (beat / 3 + i) % 2 : 0;
        if (kits[i] != null && sitting[i] != now) {
            sitting[i] = now;
            Kit k = kits[i];
            benches[i].setItemStack(FootballFigures.stack(FootballFigures.figure(FootballFigures.BENCH, List.of(String.valueOf(now)), k.shirt(), k.trousers(), k.second(), k.helmet(), k.stripe())));
        }
    }

    /** Every second tick. @param over the game is over, and the people go home */
    void draw(Tableau now, boolean over) {
        beat++;
        light(now.sky, now.homeKit.shirt());
        bench(0, now.homeCheers && !now.empty);
        bench(1, now.awayCheers && !now.empty);
        crowd.next(now, over, changes);
    }

    private final StadiumCrowd.Changes changes = new StadiumCrowd.Changes() {
        @Override
        public void mood(int i) {
            StadiumCrowd.Piece p = crowd.all().get(i);
            people.get(i).setItemStack(StadiumItems.of(StadiumArt.CROWD, List.of(StadiumArt.crowd(p.wide(), p.kind(), crowd.mood(i))), hosts, guests));
        }

        @Override
        public void jump(int i) {
            ItemDisplay e = people.get(i);
            e.setInterpolationDelay(0);
            e.setInterpolationDuration(4);
            e.setTransformation(sits(crowd.up(i) ? 0.35 : 0));
        }
    };

    /** Things of our pack with their words and colours. */
    static final class StadiumItems {

        private StadiumItems() {
        }

        static ItemStack of(String model, List<String> words, int... colours) {
            ItemStack it = new ItemStack(Material.PAPER);
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
            CustomModelData.Builder b = CustomModelData.customModelData().addStrings(words);
            for (int c : colours) {
                b.addColor(Color.fromRGB(c & 0xFFFFFF));
            }
            it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, b.build());
            return it;
        }
    }
}
