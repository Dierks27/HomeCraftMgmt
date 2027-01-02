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
    /** Yards the wave is long, and yards from one to the next. */
    private static final double WAVE_WIDE = 13;
    private static final double WAVE_LONG = 125;
    /** So many draws from one jump to the next while they cheer. */
    private static final int BEAT = 5;

    /** Four rows of people. {@code along}: which yard line they sit at. */
    record Piece(double x, double y, double z, float yaw, int wide, int kind, double along) {
    }

    private static final class People {
        final Piece at;
        final ItemDisplay entity;
        Mood mood;
        boolean up;

        People(Piece at, ItemDisplay entity) {
            this.at = at;
            this.entity = entity;
        }
    }

    private final Plugin plugin;
    private final Consumer<Entity> tag;
    private final World world;
    private final Box box;
    private final List<Entity> all = new ArrayList<>();
    private final List<People> people = new ArrayList<>();
    /** Ten yards each, the end zones first and last. */
    private final List<ItemDisplay> grass = new ArrayList<>();
    private final List<ItemDisplay> beside = new ArrayList<>();
    private final TextDisplay[] names = new TextDisplay[2];
    private final ItemDisplay[] benches = new ItemDisplay[2];
    private final List<ItemDisplay> ribbons = new ArrayList<>();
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

    // ---- where the people sit ----------------------------------------------------------------------------------------------

    /** Every piece of the crowd, as offsets from the box's corner. Pure. */
    static List<Piece> pieces() {
        List<Piece> out = new ArrayList<>();
        int[][] groups = {{1, StadiumPlan.FIRST}, {1 + StadiumArt.ROWS, StadiumPlan.FIRST + StadiumArt.ROWS}, {StadiumPlan.STEP + 1, StadiumPlan.SECOND}};
        int kind = 0;
        for (int g = 0; g < groups.length; g++) {
            double d = groups[g][0] + 0.35;
            int y = groups[g][1];
            for (int k = 0; k < 9; k++) { // the far side
                out.add(piece(39.5 + 12 * k, y, 17 - d, 0f, 11, kind++));
            }
            for (int k = 0; k < 4; k++) { // the near side, left and right of the box
                out.add(piece(39.5 + 12 * k, y, 80 + d, 180f, 11, kind++));
                out.add(piece(100.5 + 12 * k, y, 80 + d, 180f, 11, kind++));
            }
            if (g == 2) {
                out.add(piece(88, y, 80 + d, 180f, 11, kind++));
            }
            for (int k = 0; k < 3; k++) { // behind the goals
                out.add(piece(20 - d, y, 36.8 + 11.7 * k, -90f, 11, kind++));
                out.add(piece(156 + d, y, 36.8 + 11.7 * k, 90f, 11, kind++));
            }
            for (int c = 0; c < 4; c++) { // and round the corners
                double mx = c % 2 == 0 ? 20 + StadiumPlan.ROUND : 156 - StadiumPlan.ROUND;
                double mz = c < 2 ? 17 + StadiumPlan.ROUND : 80 - StadiumPlan.ROUND;
                for (int a = 15; a < 90; a += 30) {
                    double turn = Math.toRadians(a);
                    double ox = Math.cos(turn) * (c % 2 == 0 ? -1 : 1);
                    double oz = Math.sin(turn) * (c < 2 ? -1 : 1);
                    float yaw = (float) Math.toDegrees(Math.atan2(ox, -oz)); // looking inward: (-ox, -oz)
                    out.add(piece(mx + ox * (StadiumPlan.ROUND + d), y, mz + oz * (StadiumPlan.ROUND + d), yaw, g == 0 ? 7 : g == 1 ? 9 : 11, kind++));
                }
            }
        }
        return out;
    }

    private static Piece piece(double x, double y, double z, float yaw, int wide, int kind) {
        return new Piece(x, y, z, yaw, wide, kind * 7 % 11, x - StadiumPlan.FIELD[0] + 50);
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
        ribbons.add(slab(x0 + 88, low, z0 + 8.05, 108, 1.1, 0.06, NOBODY));
        ribbons.add(slab(x0 + 11.05, low, z0 + 48.5, 0.06, 1.1, 35, NOBODY));
        ribbons.add(slab(x0 + 164.95, low, z0 + 48.5, 0.06, 1.1, 35, NOBODY));
        for (double[] f : FLAGS) {
            ItemDisplay e = item(x0 + f[0], box.minY() + StadiumPlan.RIM, z0 + f[1], 0f, StadiumItems.of(StadiumArt.FLAG, List.of(), NOBODY, 0xF4F4F4));
            e.setTransformation(whole(new Vector3f(0, 1.1f, 0), new Vector3f(2.2f)));
            flags.add(e);
        }
        for (Piece p : pieces()) {
            ItemDisplay e = item(x0 + p.x, box.minY() + p.y, z0 + p.z, p.yaw, null);
            e.setBrightness(new Display.Brightness(11, 15));
            e.setTransformation(sits(0));
            people.add(new People(p, e));
        }
        nobody();
    }

    /** The paint's pieces are so many yards to a block of a display. */
    private static final float YARDS = FootballFigures.YARDS;
    private static final double[][] FLAGS = {{40, 2.5}, {52, 2.5}, {124, 2.5}, {136, 2.5}, {5.5, 34}, {5.5, 48.5}, {5.5, 63}, {170.5, 34}, {170.5, 48.5}, {170.5, 63}};

    private void plain(double ax, double bx, double az, double bz, double y) {
        beside.add(slab(box.minX() + (ax + bx) / 2, y + PAINT - 0.01, box.minZ() + (az + bz) / 2, bx - ax, 0.02, bz - az, NOBODY));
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
        colours(NOBODY, NOBODY, 0xF4F4F4);
        for (int i = 0; i < 2; i++) {
            names[i].text(Component.empty());
            benches[i].setItemStack(null);
        }
        kits[0] = kits[1] = null;
        for (People p : people) {
            mood(p, Mood.AWAY);
            jump(p, false);
        }
    }

    /** These two play now: the grass, the ribbon, the flags and the shirts of those who came. */
    void game(Tableau now) {
        game = true;
        Kit home = now.homeKit;
        Kit away = Kit.home(now.away);
        light(now.sky, home.shirt());
        colours(home.shirt(), away.shirt(), home.second());
        kits[0] = now.homeKit;
        kits[1] = now.awayKit;
        sitting[0] = sitting[1] = -1;
        String name = now.home.name().toUpperCase(Locale.ROOT);
        int ink = Kit.apart(home.second(), home.shirt()) > 200 ? home.second() : Kit.ink(home.shirt());
        float size = (float) Math.min(6.4 / 7, 44.0 / (name.length() * 6)) * 40;
        for (int i = 0; i < 2; i++) { // flat on the grass, the tops of its letters toward the end line
            names[i].text(Component.text(name, TextColor.color(ink)));
            Quaternionf turn = new Quaternionf().rotateY((float) (i == 0 ? Math.PI / 2 : -Math.PI / 2)).rotateX((float) -Math.PI / 2);
            names[i].setTransformation(new Transformation(turn.transform(new Vector3f(-0.0125f * size, -0.15f * size, 0)), turn, new Vector3f(size), new Quaternionf()));
        }
        for (People p : people) {
            p.mood = null;
            mood(p, Mood.SIT);
        }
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

    private void colours(int home, int away, int second) {
        hosts = home;
        guests = away;
        ribbons.forEach(e -> e.setItemStack(StadiumItems.of(StadiumArt.PLAIN, List.of(), home)));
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

    /** Every second tick. */
    void draw(Tableau now) {
        beat++;
        light(now.sky, now.homeKit.shirt());
        bench(0, now.homeCheers && !now.empty);
        bench(1, now.awayCheers && !now.empty);
        for (int i = 0; i < people.size(); i++) {
            People p = people.get(i);
            boolean wave = !Double.isNaN(now.wave) && floorMod(now.wave - p.at.along, WAVE_LONG) < WAVE_WIDE;
            boolean up = now.homeCheers || wave;
            if (mood(p, up ? Mood.UP : Mood.SIT)) {
                jump(p, up);
            } else if (now.homeCheers && (beat + i * 3) % BEAT == 0) {
                jump(p, !p.up);
            } else if (!up && p.up) {
                jump(p, false);
            }
        }
    }

    private static double floorMod(double a, double b) {
        return a - b * Math.floor(a / b);
    }

    private boolean mood(People p, Mood mood) {
        if (p.mood == mood) {
            return false;
        }
        p.mood = mood;
        p.entity.setItemStack(StadiumItems.of(StadiumArt.CROWD, List.of(StadiumArt.crowd(p.at.wide, p.at.kind, mood)), hosts, guests));
        return true;
    }

    private static void jump(People p, boolean up) {
        if (p.up == up) {
            return;
        }
        p.up = up;
        p.entity.setInterpolationDelay(0);
        p.entity.setInterpolationDuration(4);
        p.entity.setTransformation(sits(up ? 0.35 : 0));
    }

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
