package com.dierks.homecraft.pack;

import org.bukkit.Material;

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
import java.util.function.Supplier;

/**
 * Rosebell Castle's models in the pack, {@code hcm:castle_<name>}: every one a box model made here in code (as the
 * Wardrobe's crowns are), its colours on one little sheet at {@code assets/hcm/textures/block/castle/<name>.png} (under
 * {@code block/}, where a model's boxes find it), and beside it what a player without the pack is shown instead.
 *
 * <p><b>Adding art.</b> Each part of the castle has its own page, a class with {@code static List<Art> all()}:
 * {@link CastleTeaArt} (the tea party), {@link CastleSignArt} (signs, doors, the hostess's pictures),
 * {@link CastleHuntArt} (the lost tiara), {@link CastleBallArt} (the ball), {@link CastleShowArt} (the dancing animals) and
 * {@link CastleEveningArt} (the garden and the
 * tower room). Add a model to its page with a {@link Model} and it is in the pack, in the previews and under the tests;
 * nothing else needs to know of it. Every name starts with {@value #PREFIX}.
 *
 * <p>An owner's drop-in wins, as everywhere in the pack: its {@code items/<name>.json} replaces a model whole, its file
 * at the same path a model's boxes or its colours.
 */
public final class CastleArt {

    static final String NS = ClubModels.NS;
    static final String DIR = "castle";
    /** Every name starts so. */
    public static final String PREFIX = "castle_";
    private static final String ROOT = "assets/" + NS + "/";
    /** The most colours a model has. */
    static final int SWATCHES = 16;

    /** The pages, in order. */
    private static final List<Supplier<List<Art>>> PAGES = List.of(CastleTeaArt::all, CastleSignArt::all,
            CastleHuntArt::all, CastleBallArt::all, CastleEveningArt::all, CastleShowArt::all);

    /** One box, in model units (16 to a block; the model's floor is y 0, its middle x 8, z 8), in one colour. */
    public record Cube(double x0, double y0, double z0, double x1, double y1, double z1, int swatch, boolean glow) {
    }

    /**
     * One piece of the plain look: {@code material} (its own vanilla model or picture) drawn {@code sx} by {@code sy} by
     * {@code sz} blocks big, its bottom's middle at (x, y, z) blocks from the model's own (z grows away from the viewer).
     */
    public record Part(Material material, double x, double y, double z, double sx, double sy, double sz) {
    }

    /** One model: its name, its colours, its boxes, and its plain look. */
    public record Art(String name, int[] swatches, List<Cube> cubes, List<Part> plain) {

        /** What an item in a hand or a menu is made of for somebody without the pack: its plain look's first piece. */
        public Material material() {
            return plain.get(0).material();
        }

        public String modelId() {
            return CastleArt.modelId(name);
        }
    }

    private CastleArt() {
    }

    // ---- making one ----------------------------------------------------------------------------------------------------

    /**
     * Makes an {@link Art}. Everything is counted from the middle of the model's floor: x and z from -24 to 24, y from 0
     * to 32, 16 to a block; <b>its front is its north side (z below 0)</b>, the side a display turns to where it faces.
     * Colours are named by their place in {@code swatches}.
     */
    static final class Model {
        private final String name;
        private final int[] swatches;
        private final List<Cube> cubes = new ArrayList<>();
        private final List<Part> plain = new ArrayList<>();
        private boolean glow;

        Model(String name, int... swatches) {
            if (!name.startsWith(PREFIX) || swatches.length == 0 || swatches.length > SWATCHES) {
                throw new IllegalArgumentException(name + ": " + swatches.length + " colours");
            }
            this.name = name;
            this.swatches = swatches;
        }

        /** Whether the boxes after this shine by themselves (a flame, a lit lamp). */
        Model glow(boolean on) {
            glow = on;
            return this;
        }

        /** A box between two corners. */
        Model box(double x0, double y0, double z0, double x1, double y1, double z1, int swatch) {
            cubes.add(new Cube(8 + Math.min(x0, x1), Math.min(y0, y1), 8 + Math.min(z0, z1), 8 + Math.max(x0, x1),
                    Math.max(y0, y1), 8 + Math.max(z0, z1), swatch, glow));
            return this;
        }

        /** A box by its middle on x and z, its width, height and depth, standing at {@code y}. */
        Model block(double x, double y, double z, double w, double h, double d, int swatch) {
            return box(x - w / 2, y, z - d / 2, x + w / 2, y + h, z + d / 2, swatch);
        }

        /** A flat round plate lying down (its strips never overlap, so nothing flickers). */
        Model disc(double cx, double cz, double r, double y0, double y1, int swatch) {
            return ring(cx, cz, r, 0, y0, y1, swatch);
        }

        /** A round plate with a round hole in it, lying down. */
        Model ring(double cx, double cz, double r, double hole, double y0, double y1, int swatch) {
            for (double[] s : strips(r, hole)) {
                box(cx + s[2], y0, cz + s[0], cx + s[3], y1, cz + s[1], swatch);
            }
            return this;
        }

        /** A round plate standing up, facing the viewer; {@code cy} is its middle's height. */
        Model wheel(double cx, double cy, double r, double z0, double z1, int swatch) {
            return hoop(cx, cy, r, 0, z0, z1, swatch);
        }

        /** A round plate with a round hole in it, standing up, facing the viewer. */
        Model hoop(double cx, double cy, double r, double hole, double z0, double z1, int swatch) {
            for (double[] s : strips(r, hole)) {
                box(cx + s[2], cy + s[0], z0, cx + s[3], cy + s[1], z1, swatch);
            }
            return this;
        }

        /** A ball standing at {@code y}, {@code r} wide each way, squashed to {@code h} high, in {@code layers} plates. */
        Model ball(double cx, double y, double cz, double r, double h, int layers, int swatch) {
            for (int i = 0; i < layers; i++) {
                double at = (i + 0.5) / layers * 2 - 1;
                disc(cx, cz, r * Math.sqrt(1 - at * at * 0.92), y + h * i / layers, y + h * (i + 1) / layers, swatch);
            }
            return this;
        }

        /** The strips a round plate is drawn in: {from, to} across, {from, to} along. */
        private static List<double[]> strips(double r, double hole) {
            int n = r < 1 ? 1 : r < 2.2 ? 3 : r < 4 ? 5 : r < 5.3 ? 7 : r < 9 ? 9 : 13;
            List<double[]> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                double a = -r + 2 * r * i / n;
                double b = -r + 2 * r * (i + 1) / n;
                double m = (a + b) / 2;
                double w = n == 1 ? r * 0.9 : Math.sqrt(r * r - m * m);
                if (Math.abs(m) < hole) {
                    double in = Math.sqrt(hole * hole - m * m);
                    out.add(new double[]{a, b, -w, -in});
                    out.add(new double[]{a, b, in, w});
                } else {
                    out.add(new double[]{a, b, -w, w});
                }
            }
            return out;
        }

        /** Everything so far, left for right. */
        Model flip() {
            cubes.replaceAll(c -> new Cube(16 - c.x1(), c.y0(), c.z0(), 16 - c.x0(), c.y1(), c.z1(), c.swatch(), c.glow()));
            return this;
        }

        /** The plain look: one vanilla thing, {@code size} blocks big, standing on the floor. */
        Model plain(Material material, double size) {
            return plain(material, 0, 0, 0, size, size, size);
        }

        /** One more piece of the plain look (blocks, from the middle of the floor). */
        Model plain(Material material, double x, double y, double z, double sx, double sy, double sz) {
            plain.add(new Part(material, x, y, z, sx, sy, sz));
            return this;
        }

        Art done() {
            for (Cube c : cubes) {
                if (Math.min(Math.min(c.x0(), c.y0()), c.z0()) < -16 || Math.max(Math.max(c.x1(), c.y1()), c.z1()) > 32
                        || c.swatch() < 0 || c.swatch() >= swatches.length) {
                    throw new IllegalStateException(name + ": a box the game can't draw: " + c);
                }
            }
            if (cubes.isEmpty() || plain.isEmpty()) {
                throw new IllegalStateException(name + " has no boxes or no plain look");
            }
            return new Art(name, swatches.clone(), List.copyOf(cubes), List.copyOf(plain));
        }
    }

    /** A colour a bit darker (under 1) or lighter (over 1). */
    static int shade(int rgb, double by) {
        int r = (int) Math.min(255, (rgb >> 16 & 255) * by);
        int g = (int) Math.min(255, (rgb >> 8 & 255) * by);
        int b = (int) Math.min(255, (rgb & 255) * by);
        return r << 16 | g << 8 | b;
    }

    // ---- what there is -----------------------------------------------------------------------------------------------------

    private static volatile Map<String, Art> all;

    /** Every model, by name, page by page. */
    public static Map<String, Art> all() {
        Map<String, Art> a = all;
        if (a == null) {
            Map<String, Art> made = new LinkedHashMap<>();
            for (Supplier<List<Art>> page : PAGES) {
                for (Art art : page.get()) {
                    if (made.put(art.name(), art) != null) {
                        throw new IllegalStateException("two models named " + art.name());
                    }
                }
            }
            a = Collections.unmodifiableMap(made);
            all = a;
        }
        return a;
    }

    /** The model of this name; a wrong name is a mistake in the code, so it throws. */
    public static Art get(String name) {
        Art a = all().get(name);
        if (a == null) {
            throw new IllegalArgumentException("no castle model named " + name);
        }
        return a;
    }

    /** How high a model is, drawn its own size (blocks). */
    public static double high(String name) {
        return get(name).cubes().stream().mapToDouble(Cube::y1).max().orElse(0) / 16;
    }

    /** Every model's name. */
    public static Set<String> names() {
        return all().keySet();
    }

    /** {@code hcm:<name>}. */
    public static String modelId(String name) {
        return NS + ":" + name;
    }

    // ---- the pack's files --------------------------------------------------------------------------------------------------

    static String modelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    static String sheetPath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    static String definition(String name) {
        return "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/" + DIR + "/" + name + "\"}}\n";
    }

    /** A box model's JSON: its sheet as the one texture, how it sits in a menu, in a hand and in a frame, its boxes. */
    static String modelJson(Art art) {
        StringBuilder el = new StringBuilder();
        for (Cube c : art.cubes()) {
            int u = c.swatch() % 4 * 4;
            int v = c.swatch() / 4 * 4;
            String uv = "[" + num(u + 0.25) + "," + num(v + 0.25) + "," + num(u + 3.75) + "," + num(v + 3.75) + "]";
            StringBuilder faces = new StringBuilder();
            for (String f : new String[]{"north", "east", "south", "west", "up", "down"}) {
                faces.append(faces.length() == 0 ? "" : ",").append('"').append(f).append("\":{\"uv\":").append(uv)
                        .append(",\"texture\":\"#s\"}");
            }
            el.append(el.length() == 0 ? "" : ",").append("{\"from\":[").append(num(c.x0())).append(',')
                    .append(num(c.y0())).append(',').append(num(c.z0())).append("],\"to\":[").append(num(c.x1()))
                    .append(',').append(num(c.y1())).append(',').append(num(c.z1())).append("],")
                    .append(c.glow() ? "\"light_emission\":15,\"shade\":false," : "").append("\"faces\":{").append(faces)
                    .append("}}");
        }
        String tex = NS + ":block/" + DIR + "/" + art.name();
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"display\":{" + displays(art)
                + "},\"elements\":[" + el + "]}\n";
    }

    /**
     * How a model of any size sits where the game draws items: filling a menu slot as a block does (its front to the
     * left), held in the middle of a hand, and flat in a frame. A display entity uses none of these.
     */
    private static String displays(Art art) {
        double[] lo = {99, 99, 99};
        double[] hi = {-99, -99, -99};
        for (Cube c : art.cubes()) {
            double[] a = {c.x0(), c.y0(), c.z0()};
            double[] b = {c.x1(), c.y1(), c.z1()};
            for (int i = 0; i < 3; i++) {
                lo[i] = Math.min(lo[i], a[i]);
                hi[i] = Math.max(hi[i], b[i]);
            }
        }
        double[] mid = {(lo[0] + hi[0]) / 2 - 8, (lo[1] + hi[1]) / 2 - 8, (lo[2] + hi[2]) / 2 - 8};
        double w = hi[0] - lo[0];
        double h = hi[1] - lo[1];
        double d = hi[2] - lo[2];
        double big = Math.max(Math.max(w, d), h);
        // seen at a slant, a box is (w + d) x sin 45 wide and h x cos 30 + (w + d) x sin 45 x sin 30 high
        double seen = Math.max((w + d) * 0.7071, h * 0.866 + (w + d) * 0.3536);
        return place("gui", 30, 225, 15.0 / seen, mid, 0) + "," + place("fixed", 0, 180, 13.0 / big, mid, 0) + ","
                + place("ground", 0, 0, 5.0 / big, mid, 3) + ","
                + place("firstperson_righthand", 0, 155, 7.0 / big, mid, 2) + ","
                + place("firstperson_lefthand", 0, 155, 7.0 / big, mid, 2) + ","
                + place("thirdperson_righthand", 75, 45, 7.0 / big, mid, 2.5) + ","
                + place("thirdperson_lefthand", 75, 45, 7.0 / big, mid, 2.5);
    }

    /** One display transform: turned, sized, and moved so the model's own middle is where the slot's is. */
    private static String place(String where, double rx, double ry, double scale, double[] mid, double up) {
        double s = Math.min(4, scale);
        double x = mid[0] * s;
        double y = mid[1] * s;
        double z = mid[2] * s;
        double b = Math.toRadians(ry);
        double x1 = x * Math.cos(b) + z * Math.sin(b);
        double z1 = -x * Math.sin(b) + z * Math.cos(b);
        double a = Math.toRadians(rx);
        double y2 = y * Math.cos(a) - z1 * Math.sin(a);
        double z2 = y * Math.sin(a) + z1 * Math.cos(a);
        return "\"" + where + "\":{\"rotation\":[" + num(rx) + "," + num(ry) + ",0],\"translation\":[" + num(-x1) + ","
                + num(up - y2) + "," + num(-z2) + "],\"scale\":[" + num(s) + "," + num(s) + "," + num(s) + "]}";
    }

    private static String num(double d) {
        return d == Math.rint(d) ? Integer.toString((int) d)
                : String.format(Locale.ROOT, "%.2f", d).replaceAll("0$", "");
    }

    /** One file: its path, its bytes, and whether a drop-in replaces it by a file at the same path. */
    private record PackFile(String name, String path, byte[] bytes, boolean byPath) {
    }

    private static volatile List<PackFile> written;

    private static List<PackFile> packFiles() {
        List<PackFile> w = written;
        if (w == null) {
            List<PackFile> out = new ArrayList<>();
            for (Art art : all().values()) {
                out.add(new PackFile(art.name(), ClubModels.itemPath(art.name()), utf8(definition(art.name())), false));
                out.add(new PackFile(art.name(), modelPath(art.name()), utf8(modelJson(art)), true));
                out.add(new PackFile(art.name(), sheetPath(art.name()), DressArt.png(DressArt.sheet(art.swatches()), 16,
                        16), true));
            }
            w = Collections.unmodifiableList(out);
            written = w;
        }
        return w;
    }

    /** The files a drop-in source replaces by having one at the same path (a zip may have one extra folder in front). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = new TreeSet<>();
        for (PackFile f : packFiles()) {
            if (f.byPath()) {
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

    /** The castle's files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : packFiles()) {
            if (!(owners != null && owners.contains(f.name()))
                    && !(f.byPath() && repainted != null && repainted.contains(f.path()))) {
                out.put(f.path(), f.bytes());
            }
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        List<String> out = new ArrayList<>();
        for (PackFile f : packFiles()) {
            if (!kept.contains(f.path())) {
                out.add(f.path());
            }
        }
        return out;
    }
}
