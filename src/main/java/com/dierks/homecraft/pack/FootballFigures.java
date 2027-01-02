package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;
import com.dierks.homecraft.pack.FootballArt.Pose;
import com.dierks.homecraft.pack.FootballMan.Body;
import com.dierks.homecraft.pack.FootballMan.Box;
import com.dierks.homecraft.pack.FootballMan.Turn;
import com.dierks.homecraft.pack.FootballMesh.Sheet;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The men of the big screen as figures one can walk round, and everything else a field has that isn't grass: for the little field
 * on its table and for the stadium. A man is {@link FootballMan}'s own blocks, pose for pose, so what runs on the table is what
 * runs on the screen. One item model for each way to hold himself; the item says which, where his head looks, his number and his
 * colours ({@code custom_model_data}), so the pack is never built again for a team.
 *
 * <p>All are made so that an item display with no display transform of its own shows them: a man stands on the middle of the
 * model's foot, a block high, and looks along the display's yaw. {@link #ball} alone hangs in the middle of its model.
 *
 * <p>No team's logo, no brand. An owner's file at the same path, or an item definition of the same name, replaces any of it.
 */
public final class FootballFigures {

    /** What an item of ours is: its model's name, its words and its colours (0xRRGGBB), in the order the model asks for them. */
    public record Figure(String item, List<String> words, List<Integer> rgb) {
        public Figure {
            words = List.copyOf(words);
            rgb = List.copyOf(rgb);
        }
    }

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";
    private static final String DIR = "football";

    public static final String MAN = "football_man";
    public static final String JUDGE = "football_judge";
    /** One of the parts of a man, for the big field: the word says which. */
    public static final String PART = "football_part";
    public static final String SHADE = "football_shade";
    public static final String BALL = "football_ball";
    public static final String BENCH = "football_bench";
    public static final String RING = "football_ring";
    public static final String TAIL = "football_tail";
    public static final String GOAL = "football_goal";
    public static final String FLAG = "football_flag";
    public static final String LINE = "football_line";
    public static final String STAKES = "football_stakes";
    public static final String FANS = "football_fans";
    public static final String TABLE = "football_table";

    /** A yard in the measure the men's blocks are made in, in everything that is as big as the field says: {@link #YARDS} of them make a model's block. */
    static final double YARD = 1.6;
    /** So many yards a display at scale 1 shows as one block, of whatever is made by the yard: goal, flag, lines, people. */
    public static final int YARDS = 20;
    /** At this scale the table's frame is as big as the table. */
    public static final int TABLE_SIZE = 4;
    /** The middle of the scoreboard over the table, blocks over the grass, and how far it is behind the field's middle; its size. */
    public static final double BOARD_UP = 1.95;
    public static final double BOARD_BACK = 2.45 + 0.07;
    public static final double BOARD_WIDE = 3.2;
    public static final double BOARD_HIGH = BOARD_WIDE * 2.4 / 11;
    /** How many waves a flag has. */
    public static final int WAVES = 8;
    /** So many yards of people are one item. */
    public static final int FANS_LONG = 20;

    private FootballFigures() {
    }

    // ---- items -------------------------------------------------------------------------------------------------------

    /** Where his head looks. */
    public enum Head { AHEAD, RIGHT, LEFT }

    /**
     * A player.
     *
     * @param number what is on his shirt, or ""
     * @param rgb    shirt, trousers, trimmings, helmet, the helmet's stripe, number
     */
    public static Figure man(Pose pose, Head head, String number, List<Integer> rgb) {
        boolean two = number.length() == 2;
        String first = two ? "t" + number.charAt(0) : number.length() == 1 ? "m" + number : "";
        return new Figure(MAN, List.of(word(pose), head == Head.AHEAD || FootballMan.low(pose) ? "" : head == Head.RIGHT ? "r" : "l", first, two ? number.substring(1) : ""), rgb);
    }

    /** One of the seven in stripes. */
    public static Figure judge(Pose pose) {
        return new Figure(JUDGE, List.of(word(FootballArt.REFEREE.contains(FootballMan.same(pose)) ? pose : Pose.STAND)), List.of());
    }

    public static Figure figure(String item, List<String> words, Integer... rgb) {
        return new Figure(item, words, List.of(rgb));
    }

    /** A football, as big to a man as it is in his arm; its middle is the model's. */
    public static ItemStack ball() {
        return stack(figure(BALL, List.of()));
    }

    public static ItemStack stack(Figure f) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(NS, f.item));
        if (!f.words.isEmpty() || !f.rgb.isEmpty()) {
            it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addStrings(f.words)
                    .addColors(f.rgb.stream().map(Color::fromRGB).toList()).build());
        }
        return it;
    }

    static String word(Pose p) {
        return FootballMan.same(p).name().toLowerCase(Locale.ROOT);
    }

    // ---- a man in five parts -----------------------------------------------------------------------------------------------

    /** How many parts a man has: his body with the head on it, the arms, the legs. */
    public static final int PARTS = 5;
    /** From foot to crown in the measure the parts are told in. */
    public static final double TALL = 32;

    /**
     * A part of somebody who stands at the origin and looks ahead: where the joint is that it hangs on, and how it is turned there, in
     * {@link #TALL}ths of his height (right of him, up, ahead). Its model hangs on that joint by the model's middle.
     *
     * @param word what it is called in {@link #PART}
     * @param turn row by row, right, up, ahead
     */
    public record Limb(String word, double x, double y, double z, double[] turn) {
    }

    /** A man in his parts, and how big his shadow is: its middle right of him and ahead, and half its width and length. */
    public record Jointed(List<Limb> limbs, double[] shade) {
    }

    /**
     * How somebody in that pose holds his parts. In a run the legs are wherever they are by now, not in one of the eight pictures.
     *
     * @param stride yards his legs have gone ({@link Pose#run})
     */
    public static Jointed parts(Pose pose, double stride, boolean judge) {
        FootballMan.Bend b = FootballMan.bend(pose);
        int first = running(pose);
        if (first >= 0) {
            double swing = 52 * Math.cos(2 * Math.PI * stride / 4.4);
            b.leg[0] = swing;
            b.leg[2] = -swing;
            if (first < Pose.REACH0.ordinal()) { // the others have their arms out for somebody, or for the ball
                b.arm[0] = -swing;
                b.arm[2] = swing;
            }
        }
        if (judge) {
            b.air = 0;
        }
        return jointed(FootballMan.standing(b, false), judge);
    }

    /** The first picture of the run that pose is of, or -1. */
    private static int running(Pose p) {
        for (Pose first : new Pose[]{Pose.RUN0, Pose.CARRY0, Pose.REACH0, Pose.UP0}) {
            int n = p.ordinal() - first.ordinal();
            if (n >= 0 && n < 8) {
                return first.ordinal();
            }
        }
        return -1;
    }

    private static Jointed jointed(Body b, boolean judge) {
        List<Limb> out = new ArrayList<>();
        for (Part p : pieces(b, judge)) {
            double[] m = p.turn.m();
            out.add(new Limb(p.word, m[3], m[7], m[11], new double[]{m[0], m[1], m[2], m[4], m[5], m[6], m[8], m[9], m[10]}));
        }
        return new Jointed(out, under(b.boxes()));
    }

    /**
     * One of them with its blocks, which are counted from its joint.
     *
     * @param neck where the middle of his head is, seen from there: of a body whose head can turn; else null
     */
    private record Part(String word, Turn turn, List<Box> boxes, Turn neck) {
    }

    /** Takes a body apart again: body and head, left arm and leg, right arm and leg. What the word says tells all its blocks. */
    private static List<Part> pieces(Body b, boolean judge) {
        List<Part> out = new ArrayList<>();
        List<List<Box>> groups = new ArrayList<>();
        for (Box x : b.boxes()) {
            boolean begins = x.part() == FootballMan.Part.BODY || x.part() == FootballMan.Part.PADS && (groups.size() > 1 || groups.getFirst().size() > 1)
                    || x.part() == FootballMan.Part.LEG && groups.getLast().getLast().part() != FootballMan.Part.LEG || x.part() == FootballMan.Part.FACE;
            if (begins) {
                groups.add(new ArrayList<>());
            }
            groups.getLast().add(x);
        }
        boolean low = groups.getLast().getFirst().part() == FootballMan.Part.FACE;
        // a ball belongs to whatever it moves with: to the breast, but for one in his hand
        List<Box> body = new ArrayList<>(groups.getFirst());
        for (List<Box> g : groups.subList(1, groups.size())) {
            g.removeIf(x -> {
                boolean breast = x.part() == FootballMan.Part.BALL && !(g.getFirst().part() == FootballMan.Part.PADS && held(g, x));
                if (breast) {
                    body.add(x);
                }
                return breast;
            });
        }
        Turn neck = Turn.NONE.at(b.head()[0], b.head()[1], b.head()[2]);
        if (low) {
            body.addAll(groups.getLast());
        } else if (judge) {
            FootballMan.cap(body, neck);
        }
        out.add(part("body", body, judge, low || judge ? null : neck));
        for (List<Box> g : groups.subList(1, low ? groups.size() - 1 : groups.size())) {
            out.add(part(g.getFirst().part() == FootballMan.Part.LEG ? "leg" : "arm", g, judge, null));
        }
        return out;
    }

    /** Is that ball in the hand of that arm, and not under it: farther from the shoulder than the elbow is? */
    private static boolean held(List<Box> arm, Box ball) {
        return back(arm.getFirst().turn(), ball.turn()).m()[7] < -8;
    }

    /** One turn as it is seen from another. */
    private static Turn back(Turn from, Turn t) {
        double[] a = from.m();
        double[] b = t.m();
        double[] r = new double[12];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 4; j++) {
                for (int k = 0; k < 3; k++) {
                    r[i * 4 + j] += a[k * 4 + i] * (b[k * 4 + j] - (j == 3 ? a[k * 4 + 3] : 0));
                }
            }
        }
        return new Turn(r);
    }

    private static Part part(String name, List<Box> boxes, boolean judge, Turn neck) {
        Turn t = boxes.getFirst().turn();
        List<Box> own = new ArrayList<>();
        long shape = 7;
        for (Box x : boxes) {
            Turn at = back(t, x.turn());
            own.add(new Box(x.part(), at, x.r0(), x.u0(), x.f0(), x.r1(), x.u1(), x.f1()));
            for (double d : at.m()) {
                shape = shape * 31 + Math.round(d * 100);
            }
            for (double d : new double[]{x.part().ordinal(), x.r0(), x.u0(), x.f0(), x.r1(), x.u1(), x.f1()}) {
                shape = shape * 31 + Math.round(d * 100);
            }
        }
        Turn on = neck == null ? null : back(t, neck);
        for (double d : on == null ? new double[0] : on.m()) {
            shape = shape * 31 + Math.round(d * 100);
        }
        return new Part((judge ? "j_" : "") + name + "_" + Long.toHexString(shape & 0xFFFFFFL), t, own, on);
    }

    /** So far his head is turned in one of {@link #limb}'s steps, degrees, and how many of them there are to a side. */
    public static final double STEP = 20;
    public static final int STEPS = 2;

    /**
     * The part with its colours.
     *
     * @param number on the body alone
     * @param looks  on the body alone: how many {@link #STEP}s his head is turned to his right
     */
    public static Figure limb(String word, String number, int looks, List<Integer> rgb) {
        if (word.startsWith("j_")) {
            return new Figure(PART, List.of(word), List.of());
        }
        boolean two = number.length() == 2;
        return !word.startsWith("body") ? new Figure(PART, List.of(word), rgb)
                : new Figure(PART, List.of(word, two ? "t" + number.charAt(0) : number.length() == 1 ? "m" + number : "", two ? number.substring(1) : "", looks == 0 ? "" : String.valueOf(looks)), rgb);
    }

    private static void limbs(Files f, Sheet sheet) {
        Map<String, String> words = new LinkedHashMap<>();
        String digits = digits(1);
        Map<String, String> looks = new LinkedHashMap<>();
        for (int i = -STEPS; i <= STEPS; i++) {
            if (i != 0) {
                looks.put(String.valueOf(i), FootballMesh.at(Turn.NONE.spin(i * STEP), FootballMesh.one(modelId("head"), GEAR)));
            }
        }
        String heads = FootballMesh.pick(3, looks, FootballMesh.one(modelId("head"), GEAR));
        for (boolean judge : new boolean[]{false, true}) {
            for (Pose p : judge ? FootballArt.REFEREE : FootballArt.PLAYER) {
                FootballMan.Bend b = FootballMan.bend(p);
                for (Part one : pieces(FootballMan.standing(b, false), judge)) {
                    if (words.containsKey(one.word)) {
                        continue;
                    }
                    List<Box> up = one.boxes.stream().map(x -> new Box(x.part(), lifted(x.turn()), x.r0(), x.u0(), x.f0(), x.r1(), x.u1(), x.f1())).toList();
                    String model = f.model("part_" + one.word, new FootballMesh(sheet, judge).add(up));
                    String it = judge ? FootballMesh.one(model) : FootballMesh.one(model, GEAR);
                    if (one.word.startsWith("body")) {
                        List<String> all = new ArrayList<>(List.of(it, FootballMesh.at(Turn.NONE.at(0, 16, 0), digits)));
                        if (one.neck != null) {
                            all.add(FootballMesh.at(lifted(one.neck), heads));
                        }
                        it = FootballMesh.all(all);
                    }
                    words.put(one.word, it);
                }
            }
        }
        f.item(PART, FootballMesh.pick(0, words, FootballMesh.NOTHING));
        FootballMesh m = new FootballMesh(null, false);
        m.element(Turn.NONE, new double[]{-16, 16, -16}, new double[]{16, 16, 16}, "up", new double[]{0, 0, 16, 16}, texture("shade"), -1);
        f.item(SHADE, FootballMesh.one(f.model("shade", m)));
    }

    /** So that the joint is the model's middle, which a display turns it about. */
    private static Turn lifted(Turn t) {
        double[] m = t.m().clone();
        m[7] += 16;
        return new Turn(m);
    }

    // ---- the files -----------------------------------------------------------------------------------------------------

    static String texture(String name) {
        return NS + ":block/" + DIR + "/" + name; // with smaller versions for far away: no item's picture has any
    }

    private static String modelId(String name) {
        return NS + ":item/" + DIR + "/" + name;
    }

    static final class Files {
        final List<PackFile> out = new ArrayList<>();

        void picture(String name, int[] px, int w, int h) {
            if (w % 16 != 0 || h % 16 != 0) {
                throw new IllegalArgumentException(name);
            }
            out.add(new PackFile(ROOT + "textures/block/" + DIR + "/" + name + ".png", DressArt.png(px, w, h), null, What.PATH));
        }

        String model(String name, FootballMesh m) {
            if (m.low() < -16 || m.high() > 32) {
                throw new IllegalArgumentException(name + " " + m.low() + " " + m.high());
            }
            out.add(new PackFile(ROOT + "models/item/" + DIR + "/" + name + ".json", m.json(), null, What.PATH));
            return modelId(name);
        }

        void item(String name, String model) {
            out.add(new PackFile(ClubModels.itemPath(name), ("{\"model\":" + model + "}\n").getBytes(StandardCharsets.UTF_8), name, What.NAME));
        }
    }

    private static final int[] GEAR = {0, 1, 2, 3, 4};
    private static final int NUMBER = 5;
    /** How far his head is turned then, degrees. */
    private static final double TURNED = 40;

    private static volatile List<PackFile> files;

    private static List<PackFile> all() {
        List<PackFile> a = files;
        if (a != null) {
            return a;
        }
        Files f = new Files();
        Sheet sheet = new Sheet(texture("men"), 512);
        shade(f);
        digits(f);
        men(f, sheet);
        judges(f, sheet);
        limbs(f, sheet);
        FootballMesh ball = new FootballMesh(sheet, false);
        List<Box> boxes = new ArrayList<>();
        FootballMan.ball(boxes, Turn.NONE.at(0, 16, 0));
        f.item(BALL, FootballMesh.one(f.model("ball", ball.add(boxes))));
        Sheet wood = new Sheet(texture("table"), 512);
        FootballYard.files(f, sheet, wood);
        FootballPaint.files(f);
        for (Sheet s : List.of(sheet, wood)) {
            f.out.add(new PackFile(ROOT + "textures/block/" + s.name.substring(s.name.indexOf(DIR)) + ".png", s.png(), null, What.PATH));
        }
        a = Collections.unmodifiableList(f.out);
        files = a;
        return a;
    }

    /** So high over the grass that it lies on whatever is painted there, units. */
    public static final double SHADE_UP = 1.15;

    /** What lies on the grass under a man: soft, so that the lines are still seen through it. */
    private static void shade(Files f) {
        int n = 32;
        int[] px = new int[n * n];
        for (int i = 0; i < px.length; i++) {
            double far = Math.hypot(i % n - 15.5, i / n - 15.5) / 15.5;
            px[i] = far > 1 ? 0x00101810 : (far < 0.72 ? 0x62 : 0x34) << 24 | 0x101810;
        }
        f.picture("shade", px, n, n);
    }

    /** Under these blocks, a little smaller than they reach. */
    private static void shade(FootballMesh m, List<Box> boxes) {
        double[] r = under(boxes);
        m.element(Turn.NONE, new double[]{r[0] - r[2], SHADE_UP, r[1] - r[3]}, new double[]{r[0] + r[2], SHADE_UP, r[1] + r[3]}, "up", new double[]{0, 0, 16, 16}, texture("shade"), -1);
    }

    /** The middle of what is near the grass of these blocks, right and ahead, and half as wide and as long as it is. */
    private static double[] under(List<Box> boxes) {
        double[] r = {99, -99, 99, -99};
        for (Box b : boxes) {
            for (int c = 0; c < 8; c++) {
                double[] p = b.turn().point((c & 1) == 0 ? b.r0() : b.r1(), (c & 2) == 0 ? b.u0() : b.u1(), (c & 4) == 0 ? b.f0() : b.f1());
                if (p[1] < 9) {
                    r = new double[]{Math.min(r[0], p[0]), Math.max(r[1], p[0]), Math.min(r[2], p[2]), Math.max(r[3], p[2])};
                }
            }
        }
        return new double[]{(r[0] + r[1]) / 2, (r[2] + r[3]) / 2, Math.max(7, (r[1] - r[0]) / 2 + 1), Math.max(7, (r[3] - r[2]) / 2 + 1)};
    }

    private static final String[] DIGITS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001010010", "111101111101111", "111101111001111"};
    /** A digit on a shirt, in units. */
    private static final double DIGIT = 3.5;
    private static final double DIGIT_HIGH = 6;

    private static void digits(Files f) {
        int[] px = new int[16 * 16 * 10];
        for (int d = 0; d < 10; d++) {
            for (int i = 0; i < 16 * 16; i++) { // each letter's dot three by three
                int x = i % 16 / 3;
                int y = i / 16 / 3;
                px[d * 256 + i] = x < 3 && y < 5 && DIGITS[d].charAt(y * 3 + x) == '1' ? 0xFFFFFFFF : 0x00FFFFFF;
            }
        }
        f.picture("digits", px, 16, 160);
        for (int d = 0; d < 10; d++) {
            f.model("digit_t" + d, digit(d, -1));
            f.model("digit_m" + d, digit(d, 0));
            f.model("digit_o" + d, digit(d, 1));
        }
    }

    /** One digit on his breast and on his back; {@code place} -1 the first of two, 1 the second, 0 alone. */
    private static FootballMesh digit(int d, int place) {
        FootballMesh m = new FootballMesh(null, false);
        double mid = place * (DIGIT + 0.5) / 2; // to the right of whoever reads it
        double foot = 3.7;
        double[] uv = {0, d * 1.6, 9, (d * 16 + 15) / 10.0};
        m.element(Turn.NONE, new double[]{-mid - DIGIT / 2, foot, 3.1}, new double[]{-mid + DIGIT / 2, foot + DIGIT_HIGH, 3.1}, "north", uv, texture("digits"), 0);
        m.element(Turn.NONE, new double[]{mid - DIGIT / 2, foot, -3.1}, new double[]{mid + DIGIT / 2, foot + DIGIT_HIGH, -3.1}, "south", uv, texture("digits"), 0);
        return m;
    }

    /** The number on a chest: its first digit is the item's word so and so, its second the next. */
    private static String digits(int word) {
        Map<String, String> first = new LinkedHashMap<>();
        Map<String, String> second = new LinkedHashMap<>();
        for (int d = 0; d < 10; d++) {
            first.put("t" + d, FootballMesh.one(modelId("digit_t" + d), NUMBER));
            first.put("m" + d, FootballMesh.one(modelId("digit_m" + d), NUMBER));
            second.put("" + d, FootballMesh.one(modelId("digit_o" + d), NUMBER));
        }
        return FootballMesh.all(List.of(FootballMesh.pick(word, first, FootballMesh.NOTHING), FootballMesh.pick(word + 1, second, FootballMesh.NOTHING)));
    }

    private static void men(Files f, Sheet sheet) {
        String digits = digits(2);
        List<Box> head = new ArrayList<>();
        FootballMan.head(head, Turn.NONE);
        String one = FootballMesh.one(f.model("head", new FootballMesh(sheet, false).add(head)), GEAR);
        Map<String, String> turned = new LinkedHashMap<>();
        turned.put("r", FootballMesh.at(Turn.NONE.spin(TURNED), one));
        turned.put("l", FootballMesh.at(Turn.NONE.spin(-TURNED), one));
        String heads = FootballMesh.pick(1, turned, one);
        Map<String, String> poses = new LinkedHashMap<>();
        for (Pose p : FootballArt.PLAYER) {
            if (FootballMan.same(p) != p) {
                continue;
            }
            Body b = FootballMan.body(p, false);
            List<Box> hides = new ArrayList<>(b.boxes());
            Turn neck = Turn.NONE.at(b.head()[0], b.head()[1], b.head()[2]);
            if (!FootballMan.low(p)) {
                FootballMan.head(hides, neck);
            }
            FootballMesh m = new FootballMesh(sheet, false).add(b.boxes(), b.boxes());
            shade(m, b.boxes());
            List<String> parts = new ArrayList<>(List.of(FootballMesh.one(f.model(word(p), m), GEAR)));
            if (!FootballMan.low(p)) {
                parts.add(FootballMesh.at(neck, heads));
            }
            parts.add(FootballMesh.at(b.chest(), digits));
            poses.put(word(p), FootballMesh.all(parts));
        }
        f.item(MAN, FootballMesh.pick(0, poses, poses.get(word(Pose.STAND))));
    }

    private static void judges(Files f, Sheet sheet) {
        Map<String, String> poses = new LinkedHashMap<>();
        for (Pose p : FootballArt.REFEREE) {
            FootballMan.Bend bend = FootballMan.bend(p);
            bend.air = 0; // he tells something with his arms, and stands
            Body b = FootballMan.standing(bend, false);
            List<Box> boxes = new ArrayList<>(b.boxes());
            FootballMan.cap(boxes, Turn.NONE.at(b.head()[0], b.head()[1], b.head()[2]));
            FootballMesh m = new FootballMesh(sheet, true).add(boxes);
            shade(m, b.boxes());
            poses.put(word(p), FootballMesh.one(f.model("judge_" + word(p), m)));
        }
        f.item(JUDGE, FootballMesh.pick(0, poses, poses.get(word(Pose.STAND))));
    }

    /** Every model name here. */
    public static List<String> names() {
        return all().stream().filter(f -> f.what() == What.NAME).map(PackFile::name).toList();
    }

    /** The files a drop-in source replaces by having one at the same path (a zip may have one extra folder in front). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = new TreeSet<>();
        for (PackFile f : all()) {
            if (f.what() == What.PATH) {
                mine.add(f.path());
            }
        }
        Set<String> out = new TreeSet<>();
        for (String raw : paths) {
            String p = raw.replace('\\', '/');
            int at = p.indexOf(ROOT);
            if (at >= 0 && (at == 0 || p.charAt(at - 1) == '/') && mine.contains(p.substring(at))) {
                out.add(p.substring(at));
            }
        }
        return out;
    }

    /** The files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : all()) {
            if (!(f.name() != null && owners != null && owners.contains(f.name()))
                    && !(f.what() == What.PATH && repainted != null && repainted.contains(f.path()))) {
                out.put(f.path(), f.bytes());
            }
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        return all().stream().map(PackFile::path).filter(p -> !kept.contains(p)).toList();
    }
}
