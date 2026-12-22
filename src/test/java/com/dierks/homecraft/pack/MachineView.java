package com.dierks.homecraft.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws the pack's box models ({@link ClubModels}: the cabinets, machines, cups and door signs) without the game, to
 * look at them while they are made. Every box, turned element, texture corner, cut-out pixel and {@code light_emission}
 * is drawn as 26.x's client does it for an item display with no transform, with the client's own light on an entity: a
 * face's normal is snapped to the nearest of the six sides, so the top is brightest, a front to the north or south gets
 * 74 of every 100, one to the east or west only 50 (the Arcade Room's cabinets all face east or west).
 *
 * <p>Run {@link #main}: {@code MachineView <folder> <name,name|all> [title]}. For each model it writes
 * {@code <name>.png} (three-quarter and front, large, and as seen from six blocks away on both a dark and a light wall)
 * and one {@code sheet.png} of them all. {@code HCM_CLIENT_ASSETS} is a client's {@code assets/minecraft} folder, for
 * vanilla block textures.
 */
public final class MachineView {

    /** One face: four corners (model units) with their texture points (0..1), its picture, how it is lit. */
    record Quad(double[][] p, double[][] uv, BufferedImage tex, double[] normal, int emission) {
    }

    /** How bright the room is where the model stands (0 to 15). */
    private static final int ROOM = 11;
    private static final int[] DARK_WALL = {0x3A2A5C, 0x241B38};
    private static final int[] LIGHT_WALL = {0xC9C4BC, 0xA8262B};

    private final Path assets;
    private final Map<String, byte[]> pack;
    private final Map<String, BufferedImage> textures = new HashMap<>();

    /** @param pack HCM's files by path ({@link PackModels#files}) */
    public MachineView(Map<String, byte[]> pack, Path assets) {
        this.pack = pack;
        this.assets = assets;
    }

    // ---- the model ---------------------------------------------------------------------------------------------------

    private BufferedImage texture(String id) throws IOException {
        BufferedImage had = textures.get(id);
        if (had != null) {
            return had;
        }
        String ns = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
        String path = id.substring(id.indexOf(':') + 1);
        BufferedImage img;
        if (ns.equals("minecraft")) {
            Path f = assets == null ? null : assets.resolve("textures/" + path + ".png");
            img = f != null && Files.exists(f) ? ImageIO.read(f.toFile()) : null;
        } else {
            byte[] b = pack.get("assets/" + ns + "/textures/" + path + ".png");
            img = b == null ? null : ImageIO.read(new ByteArrayInputStream(b));
        }
        if (img == null) { // the missing texture
            System.err.println("no texture " + id);
            img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, 0xFFFF00FF);
            img.setRGB(1, 1, 0xFFFF00FF);
            img.setRGB(1, 0, 0xFF000000);
            img.setRGB(0, 1, 0xFF000000);
        } else if (img.getHeight() > img.getWidth() && img.getHeight() % img.getWidth() == 0 && ns.equals("minecraft")) {
            img = img.getSubimage(0, 0, img.getWidth(), img.getWidth()); // an animated texture's first frame
        }
        textures.put(id, img);
        return img;
    }

    List<Quad> quads(String name) throws IOException {
        JsonObject m = JsonParser.parseString(new String(pack.get(ClubModels.placeholderModelPath(name)),
                java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject tex = m.getAsJsonObject("textures");
        List<Quad> out = new ArrayList<>();
        for (JsonElement el : m.getAsJsonArray("elements")) {
            JsonObject e = el.getAsJsonObject();
            double[] a = vec(e.getAsJsonArray("from"));
            double[] b = vec(e.getAsJsonArray("to"));
            int emission = e.has("light_emission") ? e.get("light_emission").getAsInt() : 0;
            for (Map.Entry<String, JsonElement> f : e.getAsJsonObject("faces").entrySet()) {
                JsonObject face = f.getValue().getAsJsonObject();
                String t = face.get("texture").getAsString();
                while (t.startsWith("#")) {
                    t = tex.get(t.substring(1)).getAsString();
                }
                double[] uv = face.has("uv") ? vec(face.getAsJsonArray("uv")) : defaultUv(a, b, f.getKey());
                int turn = face.has("rotation") ? face.get("rotation").getAsInt() / 90 : 0;
                double[][] p = corners(a, b, f.getKey());
                double[][] c = new double[4][];
                for (int i = 0; i < 4; i++) { // top left, bottom left, bottom right, top right, as the client goes round
                    int k = (i + turn) % 4;
                    c[i] = new double[]{(k < 2 ? uv[0] : uv[2]) / 16, (k == 0 || k == 3 ? uv[1] : uv[3]) / 16};
                }
                if (e.has("rotation")) {
                    JsonObject r = e.getAsJsonObject("rotation");
                    turn(p, r.get("axis").getAsString(), Math.toRadians(r.get("angle").getAsDouble()),
                            vec(r.getAsJsonArray("origin")));
                }
                double[] n = cross(sub(p[1], p[0]), sub(p[2], p[0]));
                out.add(new Quad(p, c, texture(t), snap(n), emission));
            }
        }
        return out;
    }

    static double[] vec(JsonArray a) {
        double[] v = new double[a.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = a.get(i).getAsDouble();
        }
        return v;
    }

    private static double[] defaultUv(double[] a, double[] b, String side) {
        return switch (side) {
            case "down" -> new double[]{a[0], 16 - b[2], b[0], 16 - a[2]};
            case "up" -> new double[]{a[0], a[2], b[0], b[2]};
            case "north" -> new double[]{16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]};
            case "south" -> new double[]{a[0], 16 - b[1], b[0], 16 - a[1]};
            case "west" -> new double[]{a[2], 16 - b[1], b[2], 16 - a[1]};
            default -> new double[]{16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]};
        };
    }

    /** A side's corners seen from outside: top left, bottom left, bottom right, top right. */
    private static double[][] corners(double[] a, double[] b, String side) {
        return switch (side) {
            case "north" -> new double[][]{{b[0], b[1], a[2]}, {b[0], a[1], a[2]}, {a[0], a[1], a[2]}, {a[0], b[1], a[2]}};
            case "south" -> new double[][]{{a[0], b[1], b[2]}, {a[0], a[1], b[2]}, {b[0], a[1], b[2]}, {b[0], b[1], b[2]}};
            case "west" -> new double[][]{{a[0], b[1], a[2]}, {a[0], a[1], a[2]}, {a[0], a[1], b[2]}, {a[0], b[1], b[2]}};
            case "east" -> new double[][]{{b[0], b[1], b[2]}, {b[0], a[1], b[2]}, {b[0], a[1], a[2]}, {b[0], b[1], a[2]}};
            case "up" -> new double[][]{{a[0], b[1], a[2]}, {a[0], b[1], b[2]}, {b[0], b[1], b[2]}, {b[0], b[1], a[2]}};
            default -> new double[][]{{a[0], a[1], b[2]}, {a[0], a[1], a[2]}, {b[0], a[1], a[2]}, {b[0], a[1], b[2]}};
        };
    }

    static void turn(double[][] p, String axis, double t, double[] o) {
        double c = Math.cos(t);
        double s = Math.sin(t);
        for (double[] v : p) {
            double x = v[0] - o[0];
            double y = v[1] - o[1];
            double z = v[2] - o[2];
            switch (axis) {
                case "x" -> set(v, x, y * c - z * s, y * s + z * c);
                case "y" -> set(v, x * c + z * s, y, z * c - x * s);
                default -> set(v, x * c - y * s, x * s + y * c, z);
            }
            for (int i = 0; i < 3; i++) {
                v[i] += o[i];
            }
        }
    }

    private static void set(double[] v, double x, double y, double z) {
        v[0] = x;
        v[1] = y;
        v[2] = z;
    }

    /** The nearest of the six sides, as the client picks a face's normal: down, up, north, south, west, east in turn. */
    private static double[] snap(double[] n) {
        double[][] d = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        double best = 0;
        double[] out = d[1];
        double len = Math.sqrt(dot(n, n));
        for (double[] k : d) {
            double v = dot(k, n) / len;
            if (v > best + 1e-6) {
                best = v;
                out = k;
            }
        }
        return out;
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /** The client's light on an entity's face whose model is turned so that its north looks along {@code eastWest}. */
    private static double shade(double[] n, boolean eastWest) {
        double[] w = eastWest ? new double[]{-n[2], n[1], n[0]} : n;
        double len = Math.sqrt(0.04 + 1 + 0.49);
        double l0 = Math.max(0, (0.2 * w[0] + w[1] - 0.7 * w[2]) / len);
        double l1 = Math.max(0, (-0.2 * w[0] + w[1] + 0.7 * w[2]) / len);
        return Math.min(1, (l0 + l1) * 0.6 + 0.4);
    }

    /** How bright a light level is on the screen, at the default brightness. */
    private static double level(int l) {
        double f = l / 15.0;
        double b = f / (4 - 3 * f);
        return (b + 1 - Math.pow(1 - b, 4)) / 2;
    }

    /**
     * One picture of a model.
     *
     * @param yaw      where the eye stands round it: 0 straight in front (its north), 90 at its west side
     * @param pitch    how far down the eye looks
     * @param dist     how far away the eye is, in blocks, from the point it looks at
     * @param fov      how much it sees, top to bottom, in degrees
     * @param middle   the height it looks at (model units)
     * @param eastWest the model stands facing east or west
     * @param wall     the colour behind and the floor's
     * @param floor    the floor's height (model units)
     */
    public BufferedImage look(String name, double yaw, double pitch, double dist, double fov, double middle,
                              boolean eastWest, int[] wall, double floor, int w, int h) throws IOException {
        int ss = 3;
        int bw = w * ss;
        int bh = h * ss;
        double[] depth = new double[bw * bh];
        java.util.Arrays.fill(depth, Double.MAX_VALUE);
        double[] rgb = new double[bw * bh * 3];
        double ry = Math.toRadians(yaw);
        double rp = Math.toRadians(pitch);
        double[] back = {-Math.sin(ry) * Math.cos(rp), Math.sin(rp), -Math.cos(ry) * Math.cos(rp)}; // toward the eye
        double[] aim = {8, middle, 8};
        double[] eye = {aim[0] + back[0] * dist * 16, aim[1] + back[1] * dist * 16, aim[2] + back[2] * dist * 16};
        double[] right = norm(cross(new double[]{0, 1, 0}, back));
        double[] up = cross(back, right);
        double focal = bh / 2.0 / Math.tan(Math.toRadians(fov) / 2);
        // the room: a wall behind and a floor with a soft shadow
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                double[] ray = new double[3];
                for (int i = 0; i < 3; i++) {
                    ray[i] = right[i] * (x + 0.5 - bw / 2.0) + up[i] * (bh / 2.0 - y - 0.5) - back[i] * focal;
                }
                int c = wall[0];
                double f = 1;
                if (ray[1] < 0) {
                    double t = (floor - eye[1]) / ray[1];
                    double fx = eye[0] + ray[0] * t;
                    double fz = eye[2] + ray[2] * t;
                    if (fz < 24) {
                        c = wall[1];
                        double r = Math.max(Math.abs(fx - 8), Math.abs(fz - 8));
                        f = r < 13 ? 0.6 + 0.4 * Math.max(0, (r - 7) / 6) : 1;
                    }
                }
                int o = (y * bw + x) * 3;
                rgb[o] = (c >> 16 & 255) * f;
                rgb[o + 1] = (c >> 8 & 255) * f;
                rgb[o + 2] = (c & 255) * f;
            }
        }
        for (Quad q : quads(name)) {
            double light = shade(q.normal, eastWest) * level(Math.max(ROOM, q.emission));
            double[][] s = new double[4][];
            for (int i = 0; i < 4; i++) {
                double[] v = sub(q.p[i], eye);
                double z = -dot(v, back);
                s[i] = new double[]{bw / 2.0 + dot(v, right) * focal / z, bh / 2.0 - dot(v, up) * focal / z, 1 / z,
                        q.uv[i][0] / z, q.uv[i][1] / z};
            }
            triangle(s[0], s[1], s[2], q.tex, light, depth, rgb, bw, bh);
            triangle(s[0], s[2], s[3], q.tex, light, depth, rgb, bw, bh);
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] c = new double[3];
                for (int k = 0; k < ss * ss; k++) {
                    int o = ((y * ss + k / ss) * bw + x * ss + k % ss) * 3;
                    for (int i = 0; i < 3; i++) {
                        c[i] += rgb[o + i] / (ss * ss);
                    }
                }
                out.setRGB(x, y, (int) c[0] << 16 | (int) c[1] << 8 | (int) c[2]);
            }
        }
        return out;
    }

    /** One triangle, its back not drawn (the client leaves out a face's back). */
    private static void triangle(double[] a, double[] b, double[] c, BufferedImage tex, double light, double[] depth,
                                 double[] rgb, int w, int h) {
        double area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
        if (area >= 0) {
            return;
        }
        int x0 = (int) Math.max(0, Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
        int x1 = (int) Math.min(w - 1, Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
        int y0 = (int) Math.max(0, Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
        int y1 = (int) Math.min(h - 1, Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double wa = ((b[0] - px) * (c[1] - py) - (c[0] - px) * (b[1] - py)) / area;
                double wb = ((c[0] - px) * (a[1] - py) - (a[0] - px) * (c[1] - py)) / area;
                double wc = 1 - wa - wb;
                if (wa < 0 || wb < 0 || wc < 0) {
                    continue;
                }
                double iz = wa * a[2] + wb * b[2] + wc * c[2];
                double z = 1 / iz;
                int at = y * w + x;
                if (z >= depth[at]) {
                    continue;
                }
                double u = (wa * a[3] + wb * b[3] + wc * c[3]) * z;
                double v = (wa * a[4] + wb * b[4] + wc * c[4]) * z;
                int tx = Math.floorMod((int) Math.floor(u * tex.getWidth()), tex.getWidth());
                int ty = Math.floorMod((int) Math.floor(v * tex.getHeight()), tex.getHeight());
                int p = tex.getRGB(tx, ty);
                if (p >>> 24 < 26) {
                    continue;
                }
                depth[at] = z;
                rgb[at * 3] = (p >> 16 & 255) * light;
                rgb[at * 3 + 1] = (p >> 8 & 255) * light;
                rgb[at * 3 + 2] = (p & 255) * light;
            }
        }
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] norm(double[] a) {
        double l = Math.sqrt(dot(a, a));
        return new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /** Three-quarter, front, and from six blocks away on a dark wall (facing east) and a light one (facing north). */
    public BufferedImage card(ClubModels.Model m) throws IOException {
        boolean tall = m.kind() == ClubModels.Kind.CABINET;
        double mid = tall ? 8 : 7;
        double floor = tall ? -8 : 0;
        double near = tall ? 4.4 : 2.6;
        double pitch = m.kind() == ClubModels.Kind.TROPHY ? 24 : 14;
        BufferedImage big = new BufferedImage(1500, 700, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = big.createGraphics();
        g.drawImage(look(m.name(), 32, pitch, near, 32, mid, false, DARK_WALL, floor, 560, 700), 0, 0, null);
        g.drawImage(look(m.name(), 0, tall ? 6 : 10, near, 32, mid, false, DARK_WALL, floor, 460, 700), 560, 0, null);
        g.drawImage(look(m.name(), -22, 8, 6, 40, mid, true, DARK_WALL, floor, 240, 350), 1020, 0, null);
        g.drawImage(look(m.name(), 22, 8, 6, 40, mid, false, LIGHT_WALL, floor, 240, 350), 1260, 0, null);
        g.drawImage(look(m.name(), 215, 20, near, 40, mid, false, LIGHT_WALL, floor, 240, 350), 1020, 350, null);
        g.drawImage(look(m.name(), -50, 30, near, 40, mid, true, DARK_WALL, floor, 240, 350), 1260, 350, null);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.drawString(m.name(), 12, 26);
        g.dispose();
        return big;
    }

    /** The client's {@code assets/minecraft} folder {@code HCM_CLIENT_ASSETS} names, or null. */
    static Path assets() {
        String env = System.getenv("HCM_CLIENT_ASSETS");
        return env == null ? null : Path.of(env);
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out);
        MachineView v = new MachineView(PackModels.files(Set.of(), Set.of()), assets());
        List<ClubModels.Model> models = new ArrayList<>();
        for (ClubModels.Model m : ClubModels.all()) {
            if (args[1].equals("all") || List.of(args[1].split(",")).contains(m.name())) {
                models.add(m);
            }
        }
        int cw = 250;
        int ch = 330;
        int cols = Math.min(8, models.size());
        BufferedImage sheet = new BufferedImage(cols * cw, ((models.size() + cols - 1) / cols) * ch,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        for (int n = 0; n < models.size(); n++) {
            ClubModels.Model m = models.get(n);
            ImageIO.write(v.card(m), "png", new File(out.toFile(), m.name() + ".png"));
            boolean tall = m.kind() == ClubModels.Kind.CABINET;
            g.drawImage(v.look(m.name(), 28, tall ? 10 : 20, tall ? 4.6 : 2.8, 32, tall ? 8 : 7, false,
                    (n % cols + n / cols) % 2 == 0 ? DARK_WALL : new int[]{0x4A3870, 0x2D2247}, tall ? -8 : 0, cw, ch),
                    n % cols * cw, n / cols * ch, null);
            g.drawString(m.name(), n % cols * cw + 8, n / cols * ch + 20);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(out.toFile(), "sheet.png"));
        System.out.println(models.size() + " models drawn in " + out);
    }

    private MachineView() {
        this(Map.of(), null);
    }
}
