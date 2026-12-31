package com.dierks.homecraft.pack;

import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws HCM's people without the game, to look at them while they are made: the player's model in its skin (both layers),
 * the clothes on the armour's shape, what is on the head, what rides on the body, the skirt CraftBridge Client draws; in the
 * client's own measures and light.
 *
 * <p>Run {@link #main}: {@code PersonView <folder> <id,id|all> [noskirt] [shut]}. For everybody it writes {@code <id>.png}:
 * from the front, three quarters, the side and behind, walking, the face near by, and as small as across a hall.
 * {@code shut}: with the eyes closed.
 */
public final class PersonView {

    /** One face: four corners (x to the person's right, y up from the ground, z to the back, in pixels) and their texture points;
     * {@code n}: where the game takes it to look to, for its light, or null: as it is. */
    record Quad(double[][] p, double[][] uv, BufferedImage tex, double[] n) {
    }

    /** A place: a turn and where it is. */
    private record At(double[] m, double x, double y, double z) {
        double[] on(double a, double b, double c) {
            return new double[]{m[0] * a + m[1] * b + m[2] * c + x, m[3] * a + m[4] * b + m[5] * c + y,
                    m[6] * a + m[7] * b + m[8] * c + z};
        }
    }

    private final Map<String, byte[]> pack;
    private final Map<String, BufferedImage> pictures = new HashMap<>();
    private final boolean skirts;
    private final boolean shut;

    PersonView(Map<String, byte[]> pack, boolean skirts, boolean shut) {
        this.pack = pack;
        this.skirts = skirts;
        this.shut = shut;
    }

    private BufferedImage picture(String path) throws IOException {
        BufferedImage had = pictures.get(path);
        if (had == null) {
            byte[] b = pack.get(path);
            if (b == null) {
                throw new IOException("not in the pack: " + path);
            }
            had = ImageIO.read(new ByteArrayInputStream(b));
            pictures.put(path, had);
        }
        return had;
    }

    private static double[] turn(char axis, double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return switch (axis) {
            case 'x' -> new double[]{1, 0, 0, 0, c, -s, 0, s, c};
            case 'y' -> new double[]{c, 0, s, 0, 1, 0, -s, 0, c};
            default -> new double[]{c, -s, 0, s, c, 0, 0, 0, 1};
        };
    }

    private static double[] times(double[] a, double[] b) {
        double[] r = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    r[i * 3 + j] += a[i * 3 + k] * b[k * 3 + j];
                }
            }
        }
        return r;
    }

    /** A box of the player's model: its plan at (u, v) of a w0 x h0 plan; lo is its corner in its part, y down as the game counts. */
    private static void cube(List<Quad> out, BufferedImage tex, double tw, double th, double u, double v, double[] lo,
                             double[] size, double grow, At at, boolean mirror) {
        double w = size[0];
        double h = size[1];
        double d = size[2];
        double x0 = lo[0] - grow;
        double x1 = lo[0] + w + grow;
        double y0 = lo[1] - grow;
        double y1 = lo[1] + h + grow;
        double z0 = lo[2] - grow;
        double z1 = lo[2] + d + grow;
        if (mirror) {
            double x = x0;
            x0 = x1;
            x1 = x;
        }
        double[][][] f = {{{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z1}, {u, v + d, u + d, v + d + h}},
                {{x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {u + d, v + d, u + d + w, v + d + h}},
                {{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z0}, {u + d + w, v + d, u + 2 * d + w, v + d + h}},
                {{x1, y0, z1}, {x0, y0, z1}, {x1, y1, z1}, {u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h}},
                {{x0, y0, z1}, {x1, y0, z1}, {x0, y0, z0}, {u + d, v, u + d + w, v + d}},
                {{x0, y1, z1}, {x1, y1, z1}, {x0, y1, z0}, {u + d + w, v, u + d + 2 * w, v + d}}};
        for (double[][] q : f) {
            double[][] c = new double[4][];
            double[] a = q[0];
            double[] b = q[1];
            double[] e = q[2];
            double[][] corners = {a, e, {b[0] + e[0] - a[0], b[1] + e[1] - a[1], b[2] + e[2] - a[2]}, b};
            for (int i = 0; i < 4; i++) {
                double[] g = at.on(corners[i][0], corners[i][1], corners[i][2]);
                c[i] = new double[]{-g[0], 24 - g[1], g[2]}; // the game's model hangs head down and looks the other way
            }
            double[] r = q[3];
            out.add(new Quad(c, new double[][]{{r[0] / tw, r[1] / th}, {r[0] / tw, r[3] / th}, {r[2] / tw, r[3] / th},
                    {r[2] / tw, r[1] / th}}, tex, null));
        }
    }

    /** A box model of the pack, its middle at {@code at}, one unit {@code scale} pixels; {@code head}: with its head's scale. */
    private void model(List<Quad> out, String name, At at, double scale) throws IOException {
        model(out, name, at, scale, false);
    }

    /** @param left in the left hand */
    private void model(List<Quad> out, String name, At at, double scale, boolean left) throws IOException {
        byte[] b = pack.getOrDefault(PeopleArt.modelPath(name), pack.get("assets/hcm/models/item/" + DressArt.DIR + "/" + name + ".json")); // the Wardrobe's own skirts too
        if (b == null) {
            throw new IOException("no model " + name);
        }
        for (Sculpt.Light l : Sculpt.Light.values()) {
            if (l != Sculpt.Light.SHADE && pack.containsKey(PeopleArt.modelPath(name + l.tail))) {
                model(out, name + l.tail, at, scale, left);
            }
        }
        JsonObject m = JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject display = m.getAsJsonObject("display");
        boolean hand = display != null && display.has("thirdperson_righthand");
        JsonObject shown = display == null || hand ? null : display.getAsJsonObject("head");
        if (hand) { // the item's own turn, about the end of the hand; the game mirrors the left one's
            JsonObject held = display.getAsJsonObject(left ? "thirdperson_lefthand" : "thirdperson_righthand");
            double[] a = MachineView.vec(held.getAsJsonArray("rotation"));
            double[] t = MachineView.vec(held.getAsJsonArray("translation"));
            double k = left ? -1 : 1;
            double[] back = turn('x', -Math.PI / 2);
            double[] turned = times(times(back, turn('x', Math.toRadians(a[0]))), times(turn('y', k * Math.toRadians(a[1])), turn('z', k * Math.toRadians(a[2]))));
            double[] to = at.on(k * t[0], back[4] * (t[1] + 2) + back[5] * t[2], back[7] * (t[1] + 2) + back[8] * t[2]);
            at = new At(times(at.m, turned), to[0], to[1], to[2]);
        }
        double roll = shown != null && shown.has("rotation")
                ? Math.toRadians(shown.getAsJsonArray("rotation").get(2).getAsDouble()) : 0;
        double stand = shown != null && shown.has("rotation")
                ? Math.toRadians(shown.getAsJsonArray("rotation").get(0).getAsDouble()) : 0;
        if (shown == null && !hand) { // at the waist the item itself stands its lit parts up again
            for (Sculpt.Light l : Sculpt.Light.values()) {
                if (l != Sculpt.Light.SHADE && name.endsWith(l.tail)) {
                    stand = Math.toRadians(-l.over()[0]);
                    roll = Math.toRadians(-l.over()[1]);
                }
            }
        }
        for (JsonElement el : m.getAsJsonArray("elements")) {
            JsonObject e = el.getAsJsonObject();
            double[] a = MachineView.vec(e.getAsJsonArray("from"));
            double[] z = MachineView.vec(e.getAsJsonArray("to"));
            for (Map.Entry<String, JsonElement> f : e.getAsJsonObject("faces").entrySet()) {
                JsonObject face = f.getValue().getAsJsonObject();
                String t = m.getAsJsonObject("textures").get(face.get("texture").getAsString().substring(1)).getAsString();
                BufferedImage img = picture("assets/hcm/textures/" + t.substring(t.indexOf(':') + 1) + ".png");
                if (t.endsWith("_lids")) {
                    if (!shut) {
                        continue;
                    }
                    img = img.getSubimage(0, 16, 16, 16);
                }
                double[] uv = MachineView.vec(face.getAsJsonArray("uv"));
                double[][] p = corners(a, z, f.getKey());
                if (e.has("rotation")) {
                    JsonObject r = e.getAsJsonObject("rotation");
                    double[] o = MachineView.vec(r.getAsJsonArray("origin"));
                    for (String axis : new String[]{"x", "y", "z"}) {
                        MachineView.turn(p, axis, Math.toRadians(r.get(axis).getAsDouble()), o);
                    }
                }
                double[][] n = {MachineView.snap(cross(sub(p[1], p[0]), sub(p[2], p[0]))).clone()};
                double[] zero = {0, 0, 0};
                MachineView.turn(n, "x", stand, zero);
                MachineView.turn(n, "z", roll, zero);
                double[] far = at.on(n[0][0], n[0][1], n[0][2]);
                double[] near = at.on(0, 0, 0);
                MachineView.turn(p, "x", stand, new double[]{8, 8, 8});
                MachineView.turn(p, "z", roll, new double[]{8, 8, 8});
                double[][] c = new double[4][];
                for (int i = 0; i < 4; i++) {
                    c[i] = at.on((p[i][0] - 8) * scale, (p[i][1] - 8) * scale, (p[i][2] - 8) * scale);
                }
                out.add(new Quad(c, new double[][]{{uv[0] / 16, uv[1] / 16}, {uv[0] / 16, uv[3] / 16},
                        {uv[2] / 16, uv[3] / 16}, {uv[2] / 16, uv[1] / 16}}, img, sub(far, near)));
            }
        }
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

    /** Somebody, standing ({@code step} 0) or in the middle of a step, the head turned by {@code look} degrees. */
    List<Quad> person(Person who, double step, double look) throws IOException {
        List<Quad> out = new ArrayList<>();
        BufferedImage skin = picture(PeopleArt.skinPath(who));
        double[] none = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        double small = who.legs() != null && who.legs().startsWith("dress_") && skirts ? 0.4 : 1;
        At head = new At(turn('y', -Math.toRadians(look)), 0, 0, 0);
        At body = new At(none, 0, 0, 0);
        double held = who.hand() ? step * 0.5 - Math.PI / 10 : step; // an arm that holds something is a little before them
        At ra = new At(times(turn('z', 0.05), turn('x', held)), -5, 2, 0);
        At la = new At(times(turn('z', -0.05), turn('x', who.both() ? -step * 0.5 - Math.PI / 10 : -step)), 5, 2, 0);
        At rl = new At(turn('x', -step * 1.2 * small), -1.9, 12, 0);
        At ll = new At(turn('x', step * 1.2 * small), 1.9, 12, 0);
        for (int over = 0; over < 2; over++) {
            double g = over * 0.25;
            cube(out, skin, 64, 64, over * 32, 0, new double[]{-4, -8, -4}, new double[]{8, 8, 8}, over * 0.5, head, false);
            cube(out, skin, 64, 64, 16, 16 + over * 16, new double[]{-4, 0, -2}, new double[]{8, 12, 4}, g, body, false);
            double w = who.slim() ? 3 : 4;
            cube(out, skin, 64, 64, 40, 16 + over * 16, new double[]{who.slim() ? -2 : -3, -2, -2}, new double[]{w, 12, 4}, g, ra,
                    false);
            cube(out, skin, 64, 64, 32 + over * 16, 48, new double[]{-1, -2, -2}, new double[]{w, 12, 4}, g, la, false);
            cube(out, skin, 64, 64, 0, 16 + over * 16, new double[]{-2, 0, -2}, new double[]{4, 12, 4}, g, rl, false);
            cube(out, skin, 64, 64, 16 - over * 16, 48, new double[]{-2, 0, -2}, new double[]{4, 12, 4}, g, ll, false);
        }
        for (String[] w : new String[][]{{who.legs(), "humanoid_leggings"}, {who.feet(), "feet"}, {who.chest(), "humanoid"}}) {
            if (w[0] == null) {
                continue;
            }
            boolean feet = w[1].equals("feet");
            boolean legs = w[1].equals("humanoid_leggings");
            String layer = feet ? "humanoid" : w[1];
            String texture = JsonParser.parseString(new String(pack.get(DressArt.equipmentPath(w[0])), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("layers").getAsJsonArray(layer).get(0).getAsJsonObject().get("texture").getAsString();
            BufferedImage t = picture(DressArt.layerPath(layer, texture.substring(4))); // a gown with wings has the gown's own picture
            double g = legs ? 0.5 : 1;
            if (!feet) {
                cube(out, t, 64, 32, 16, 16, new double[]{-4, 0, -2}, new double[]{8, 12, 4}, g, body, false);
            }
            if (!feet && !legs) {
                cube(out, t, 64, 32, 40, 16, new double[]{-3, -2, -2}, new double[]{4, 12, 4}, g, ra, false);
                cube(out, t, 64, 32, 40, 16, new double[]{-1, -2, -2}, new double[]{4, 12, 4}, g, la, true);
            } else {
                cube(out, t, 64, 32, 0, 16, new double[]{-2, 0, -2}, new double[]{4, 12, 4}, g - 0.1, rl, false);
                cube(out, t, 64, 32, 0, 16, new double[]{-2, 0, -2}, new double[]{4, 12, 4}, g - 0.1, ll, true);
            }
        }
        if (who.head()) {
            model(out, who.headModel(), new At(turn('y', Math.toRadians(-look)), 0, 28, 0), 1);
        }
        if (who.body()) {
            model(out, who.bodyModel(), new At(none, 0, 8, 0), 1);
        }
        if (who.hand()) { // the end of the arm: ten down from its joint, in its middle
            double[] flip = {-1, 0, 0, 0, -1, 0, 0, 0, 1};
            for (At arm : who.both() ? new At[]{ra, la} : new At[]{ra}) {
                double[] end = arm.on((who.slim() ? 0.5 : 1) * Math.signum(arm.x), 10, 0);
                model(out, who.handModel(), new At(times(times(flip, arm.m), flip), -end[0], 24 - end[1], end[2]), 1, arm == la);
            }
        }
        if (skirts && who.legs() != null && who.legs().startsWith("dress_")) {
            String skirt = "skirt_" + who.legs().substring(6);
            model(out, skirt, new At(none, 0, 14, 0), 1);
            model(out, skirt + "_waist", new At(none, 0, 14, 0), 1);
        }
        return out;
    }

    // ---- drawing ---------------------------------------------------------------------------------------------------------

    /**
     * One picture.
     *
     * @param yaw    where the eye stands round them: 0 before them, 90 at their right hand
     * @param pitch  how far down it looks
     * @param middle the height it looks at (pixels over the ground)
     * @param high   how many pixels of theirs the picture is high
     */
    static BufferedImage look(List<Quad> quads, double yaw, double pitch, double middle, double high, int wall, int w, int h) {
        int ss = 2;
        int bw = w * ss;
        int bh = h * ss;
        double[] depth = new double[bw * bh];
        java.util.Arrays.fill(depth, -1e9);
        double[] rgb = new double[bw * bh * 3];
        for (int i = 0; i < bw * bh; i++) {
            double f = 1 - 0.25 * (i / bw) / bh;
            for (int k = 0; k < 3; k++) {
                rgb[i * 3 + k] = (wall >> 16 - 8 * k & 255) * f;
            }
        }
        double a = Math.toRadians(yaw);
        double b = Math.toRadians(pitch);
        double[] to = {Math.sin(a) * Math.cos(b), Math.sin(b), -Math.cos(a) * Math.cos(b)}; // to the eye
        double[] right = {-Math.cos(a), 0, -Math.sin(a)};
        double[] up = {right[1] * to[2] - right[2] * to[1], right[2] * to[0] - right[0] * to[2],
                right[0] * to[1] - right[1] * to[0]};
        if (up[1] < 0) {
            up = new double[]{-up[0], -up[1], -up[2]};
        }
        double k = bh / high;
        for (Quad q : quads) {
            double[][] s = new double[4][];
            for (int i = 0; i < 4; i++) {
                double[] p = {q.p[i][0], q.p[i][1] - middle, q.p[i][2]};
                s[i] = new double[]{bw / 2.0 + dot(p, right) * k, bh / 2.0 - dot(p, up) * k, dot(p, to), q.uv[i][0], q.uv[i][1]};
            }
            double[] n = cross(sub(q.p[1], q.p[0]), sub(q.p[2], q.p[0]));
            double len = Math.sqrt(dot(n, n));
            if (len < 1e-9) {
                continue;
            }
            double toEye = dot(n, to) / len;
            double sign = toEye < 0 ? -1 : 1; // no back is left out: what faces the eye is what is lit
            double[] u = q.n != null ? q.n : new double[]{n[0] / len * sign, n[1] / len * sign, n[2] / len * sign};
            double l = Math.sqrt(1.53);
            double light = Math.min(1, (Math.max(0, (0.2 * u[0] + u[1] - 0.7 * u[2]) / l)
                    + Math.max(0, (-0.2 * u[0] + u[1] + 0.7 * u[2]) / l)) * 0.6 + 0.4);
            triangle(s[0], s[1], s[2], q.tex, light, depth, rgb, bw, bh);
            triangle(s[0], s[2], s[3], q.tex, light, depth, rgb, bw, bh);
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] c = new double[3];
                for (int i = 0; i < ss * ss; i++) {
                    int o = ((y * ss + i / ss) * bw + x * ss + i % ss) * 3;
                    for (int j = 0; j < 3; j++) {
                        c[j] += rgb[o + j] / (ss * ss);
                    }
                }
                out.setRGB(x, y, (int) c[0] << 16 | (int) c[1] << 8 | (int) c[2]);
            }
        }
        return out;
    }

    private static void triangle(double[] a, double[] b, double[] c, BufferedImage tex, double light, double[] depth,
                                 double[] rgb, int w, int h) {
        double area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
        if (Math.abs(area) < 1e-9) {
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
                double z = wa * a[2] + wb * b[2] + wc * c[2];
                int at = y * w + x;
                if (z <= depth[at]) {
                    continue;
                }
                int tx = Math.max(0, Math.min(tex.getWidth() - 1, (int) ((wa * a[3] + wb * b[3] + wc * c[3]) * tex.getWidth())));
                int ty = Math.max(0, Math.min(tex.getHeight() - 1, (int) ((wa * a[4] + wb * b[4] + wc * c[4]) * tex.getHeight())));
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

    /** Somebody from all sides. */
    BufferedImage card(Person who) throws IOException {
        List<Quad> still = person(who, 0, 0);
        List<Quad> walk = person(who, 0.45, 0);
        List<Quad> turned = person(who, 0.2, 45); // a head turns this far before the body follows: what hangs from it must not sink in
        BufferedImage big = new BufferedImage(1600, 1000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = big.createGraphics();
        int wall = 0x8FA3B5;
        double[] yaw = {0, 35, 90, 180, 215};
        for (int i = 0; i < 5; i++) {
            g.drawImage(look(still, yaw[i], 8, 21, 50, i % 2 == 0 ? wall : 0x9FB1C0, 320, 520), i * 320, 0, null);
        }
        g.drawImage(look(still, 0, 2, 28, 18, 0xB5A58F, 480, 480), 0, 520, null);
        g.drawImage(look(still, 32, 6, 28, 18, 0xA8987F, 480, 480), 480, 520, null);
        g.drawImage(look(walk, 60, 8, 21, 50, 0x6E7E6A, 300, 480), 960, 520, null);
        g.drawImage(look(turned, -25, 8, 21, 50, 0x5C6B78, 220, 480), 1260, 520, null);
        g.drawImage(look(still, 20, 5, 21, 170, 0x4A3F52, 120, 480), 1480, 520, null);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString(who.id(), 10, 24);
        g.dispose();
        return big;
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out);
        List<String> more = List.of(args).subList(2, args.length);
        Map<String, byte[]> pack = new HashMap<>(DressArt.files(Set.of(), Set.of()));
        pack.putAll(PeopleArt.files(Set.of(), Set.of()));
        PersonView v = new PersonView(pack, !more.contains("noskirt"), more.contains("shut"));
        for (Person p : People.ALL) {
            if (args[1].equals("all") || List.of(args[1].split(",")).contains(p.id())) {
                ImageIO.write(v.card(p), "png", new File(out.toFile(), p.id() + ".png"));
                ImageIO.write(v.picture(PeopleArt.skinPath(p)), "png", new File(out.toFile(), p.id() + "_skin.png"));
            }
        }
    }
}
