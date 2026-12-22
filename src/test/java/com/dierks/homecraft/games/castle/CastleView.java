package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Pictures of the castle from the real plan, as a player would see it: a small ray caster over the plan's blocks that
 * draws them with the game's own block models and textures, read from a folder the game's client was unpacked to (never
 * part of this repository), with block light, sky light and corner shading worked out as the game does it, near enough
 * to judge a room by. Test-side only: {@code CastleDrawingsTest} writes the pictures when it is told where that folder
 * is.
 */
final class CastleView {

    /** One textured face: a corner, the way right and the way down, its normal, and its texture's corner pixels. */
    private static final class Quad {
        final double[] o;
        final double[] u;
        final double[] v;
        final double[] n;
        final Tex tex;
        final double u0;
        final double v0;
        final double u1;
        final double v1;
        final int rot;
        final int cull;
        final int tint;
        final double uu;
        final double vv;

        Quad(double[] tl, double[] tr, double[] bl, Tex tex, double u0, double v0, double u1, double v1, int rot,
             int cull, int tint) {
            this.o = tl;
            this.u = sub(tr, tl);
            this.v = sub(bl, tl);
            double[] c = cross(v, u);
            double l = Math.sqrt(dot(c, c));
            this.n = l == 0 ? new double[]{0, 1, 0} : new double[]{c[0] / l, c[1] / l, c[2] / l};
            this.tex = tex;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            this.rot = rot;
            this.cull = cull;
            this.tint = tint;
            this.uu = dot(u, u);
            this.vv = dot(v, v);
        }
    }

    /** A texture's first frame. */
    private record Tex(int w, int h, int[] argb) {
        int at(double u, double v) {
            int x = Math.max(0, Math.min(w - 1, (int) (u / 16.0 * w)));
            int y = Math.max(0, Math.min(h - 1, (int) (v / 16.0 * h)));
            return argb[y * w + x];
        }
    }

    /** One block state as it is drawn. */
    private record Look(String id, List<Quad> quads, boolean opaque, boolean see, int glow) {
    }

    private static final int[][] DIRS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final List<String> DIR_NAMES = List.of("down", "up", "north", "south", "west", "east");
    private static final int GRASS = 0x79C05A;

    private final Path assets;
    private final int sx;
    private final int sy;
    private final int sz;
    private final short[] cells;
    private final List<Look> looks = new ArrayList<>();
    private final Map<String, Tex> textures = new HashMap<>();
    private final Map<String, JsonObject> models = new HashMap<>();
    private final byte[] sky;
    private final byte[] block;

    /** The plan's blocks; {@code assets} is the client's {@code assets/minecraft} folder. */
    CastleView(Plan plan, Path assets) throws IOException {
        this.assets = assets;
        Box b = plan.half();
        this.sx = b.sizeX();
        this.sy = b.sizeY();
        this.sz = b.sizeZ();
        this.cells = new short[sx * sy * sz];
        looks.add(new Look("air", List.of(), false, true, 0));
        List<Integer> of = new ArrayList<>();
        for (String s : plan.palette()) {
            of.add(looks.size());
            looks.add(look(s));
        }
        for (BlockOp op : plan.ops()) {
            cells[at(op.x() - b.minX(), op.y() - b.minY(), op.z() - b.minZ())] = of.get(op.state()).shortValue();
        }
        this.sky = new byte[cells.length];
        this.block = new byte[cells.length];
        light();
    }

    private int at(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    private Look get(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? looks.get(0) : looks.get(cells[at(x, y, z)]);
    }

    // ---- light ------------------------------------------------------------------------------------------

    private void light() {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = sy - 1; y >= 0 && !get(x, y, z).opaque(); y--) {
                    sky[at(x, y, z)] = 15;
                    q.add(new int[]{x, y, z});
                }
            }
        }
        for (int x = 0; x < sx; x++) { // the sky round the island
            for (int z = 0; z < sz; z++) {
                for (int y = 0; y < sy && !get(x, y, z).opaque(); y++) {
                    if (sky[at(x, y, z)] == 0) {
                        sky[at(x, y, z)] = 13;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        spread(sky, q);
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    int g = get(x, y, z).glow();
                    if (g > 0) {
                        block[at(x, y, z)] = (byte) g;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        spread(block, q);
    }

    private void spread(byte[] light, ArrayDeque<int[]> q) {
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int l = light[at(c[0], c[1], c[2])] - 1;
            if (l <= 0) {
                continue;
            }
            for (int[] d : DIRS) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                int z = c[2] + d[2];
                if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz || get(x, y, z).opaque()
                        || light[at(x, y, z)] >= l) {
                    continue;
                }
                light[at(x, y, z)] = (byte) l;
                q.add(new int[]{x, y, z});
            }
        }
    }

    private static double curve(double level) {
        double b = level / 15.0;
        b = b / (4 - 3 * b);
        double g = 1 - Math.pow(1 - b, 4);
        return Math.max(0.07, 0.4 * b + 0.6 * g);
    }

    /** {red, green, blue} of the light in front of a face at a point: averaged at the block's corners, as the game's. */
    private double[] shade(double px, double py, double pz, double[] n) {
        int axis = Math.abs(n[0]) > 0.9 ? 0 : Math.abs(n[1]) > 0.9 ? 1 : Math.abs(n[2]) > 0.9 ? 2 : -1;
        double sky0 = 0;
        double block0 = 0;
        double ao = 0;
        if (axis < 0) {
            int[] c = {(int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)};
            sky0 = skyAt(c[0], c[1], c[2]);
            block0 = blockAt(c[0], c[1], c[2]);
            ao = 1;
        } else {
            double[] p = {px, py, pz};
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            int layer = (int) Math.floor(p[axis] + n[axis] * 0.02);
            double fa = p[a] - 0.5;
            double fb = p[b] - 0.5;
            int ia = (int) Math.floor(p[a]);
            int ib = (int) Math.floor(p[b]);
            double ta = p[a] - ia;
            double tb = p[b] - ib;
            for (int ca = 0; ca < 2; ca++) {
                for (int cb = 0; cb < 2; cb++) {
                    double w = (ca == 0 ? 1 - ta : ta) * (cb == 0 ? 1 - tb : tb);
                    double s = 0;
                    double l = 0;
                    double o = 0;
                    int seen = 0;
                    for (int da = -1; da < 1; da++) {
                        for (int db = -1; db < 1; db++) {
                            int[] c = new int[3];
                            c[axis] = layer;
                            c[a] = ia + ca + da;
                            c[b] = ib + cb + db;
                            if (get(c[0], c[1], c[2]).opaque()) {
                                o += 0.35;
                            } else {
                                o += 1;
                                s += skyAt(c[0], c[1], c[2]);
                                l += blockAt(c[0], c[1], c[2]);
                                seen++;
                            }
                        }
                    }
                    if (seen > 0) {
                        sky0 += w * s / seen;
                        block0 += w * l / seen;
                    }
                    ao += w * o / 4;
                }
            }
        }
        double s = curve(sky0);
        double l = curve(block0);
        double r = Math.min(1, Math.max(s, l * 1.0));
        double g = Math.min(1, Math.max(s, l * 0.93));
        double b = Math.min(1, Math.max(s, l * 0.82));
        return new double[]{r * ao, g * ao, b * ao};
    }

    private double skyAt(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? 15 : sky[at(x, y, z)];
    }

    private double blockAt(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? 0 : block[at(x, y, z)];
    }

    // ---- looking ------------------------------------------------------------------------------------------

    /**
     * The view from {@code eye} (offsets from the box's corner), {@code fov} up and down.
     *
     * @param roof everything at this height and above is left out (the box's height: nothing is)
     */
    BufferedImage look(double[] eye, double yaw, double pitch, double fov, int w, int h, int roof) {
        double ya = Math.toRadians(yaw);
        double pi = Math.toRadians(pitch);
        double[] f = {-Math.sin(ya) * Math.cos(pi), -Math.sin(pi), Math.cos(ya) * Math.cos(pi)};
        double[] r = {-Math.cos(ya), 0, -Math.sin(ya)};
        double[] up = cross(r, f);
        double t = Math.tan(Math.toRadians(fov / 2));
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        IntStream.range(0, h).parallel().forEach(j -> {
            for (int i = 0; i < w; i++) {
                double[] sum = new double[3];
                for (int s = 0; s < 4; s++) { // four rays a pixel
                    double u = (i + 0.25 + (s % 2) * 0.5 - w / 2.0) / (h / 2.0) * t;
                    double v = -(j + 0.25 + (s / 2) * 0.5 - h / 2.0) / (h / 2.0) * t;
                    double[] d = {f[0] + u * r[0] + v * up[0], f[1] + u * r[1] + v * up[1], f[2] + u * r[2] + v * up[2]};
                    double l = Math.sqrt(dot(d, d));
                    double[] c = ray(eye, new double[]{d[0] / l, d[1] / l, d[2] / l}, roof);
                    sum[0] += c[0];
                    sum[1] += c[1];
                    sum[2] += c[2];
                }
                img.setRGB(i, j, rgb(sum[0] / 4, sum[1] / 4, sum[2] / 4));
            }
        });
        return img;
    }

    private static int rgb(double r, double g, double b) {
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(double c) {
        return (int) Math.max(0, Math.min(255, c));
    }

    private double[] ray(double[] eye, double[] d, int roof) {
        double[] out = new double[3];
        double left = 1;
        // into the box
        double t0 = 0;
        double t1 = 1e9;
        double[] size = {sx, sy, sz};
        for (int a = 0; a < 3; a++) {
            double inv = 1 / (Math.abs(d[a]) < 1e-12 ? 1e-12 : d[a]);
            double lo = (0 - eye[a]) * inv;
            double hi = (size[a] - eye[a]) * inv;
            t0 = Math.max(t0, Math.min(lo, hi));
            t1 = Math.min(t1, Math.max(lo, hi));
        }
        if (t0 < t1) {
            double t = t0 + 1e-7;
            int[] c = new int[3];
            int[] st = new int[3];
            double[] tm = new double[3];
            double[] td = new double[3];
            for (int a = 0; a < 3; a++) {
                double p = eye[a] + d[a] * t;
                c[a] = (int) Math.max(0, Math.min(size[a] - 1, Math.floor(p)));
                st[a] = d[a] > 0 ? 1 : -1;
                double inv = 1 / (Math.abs(d[a]) < 1e-12 ? 1e-12 : d[a]);
                td[a] = Math.abs(inv);
                tm[a] = ((c[a] + (d[a] > 0 ? 1 : 0)) - eye[a]) * inv;
            }
            double[] hitT = new double[24];
            Quad[] hitQ = new Quad[24];
            while (left > 0.02) {
                double leave = Math.min(tm[0], Math.min(tm[1], tm[2]));
                Look look = c[1] >= roof ? looks.get(0) : looks.get(cells[at(c[0], c[1], c[2])]);
                if (!look.quads().isEmpty()) {
                    int n = 0;
                    for (Quad q : look.quads()) {
                        double dn = d[0] * q.n[0] + d[1] * q.n[1] + d[2] * q.n[2];
                        if (dn >= -1e-9) {
                            continue;
                        }
                        if (q.cull >= 0) {
                            int[] k = DIRS[q.cull];
                            if (c[1] + k[1] < roof) {
                                Look next = get(c[0] + k[0], c[1] + k[1], c[2] + k[2]);
                                if (next.opaque() || (look.see() && next.id().equals(look.id()))) {
                                    continue;
                                }
                            }
                        }
                        double ox = c[0] + q.o[0] - eye[0];
                        double oy = c[1] + q.o[1] - eye[1];
                        double oz = c[2] + q.o[2] - eye[2];
                        double tt = (ox * q.n[0] + oy * q.n[1] + oz * q.n[2]) / dn;
                        if (tt < 1e-4) {
                            continue;
                        }
                        double hx = tt * d[0] - ox;
                        double hy = tt * d[1] - oy;
                        double hz = tt * d[2] - oz;
                        double s = (hx * q.u[0] + hy * q.u[1] + hz * q.u[2]) / q.uu;
                        double v = (hx * q.v[0] + hy * q.v[1] + hz * q.v[2]) / q.vv;
                        if (s < 0 || s > 1 || v < 0 || v > 1 || n >= hitT.length) {
                            continue;
                        }
                        int i = n++;
                        while (i > 0 && hitT[i - 1] > tt) {
                            hitT[i] = hitT[i - 1];
                            hitQ[i] = hitQ[i - 1];
                            i--;
                        }
                        hitT[i] = tt;
                        hitQ[i] = q;
                    }
                    for (int i = 0; i < n && left > 0.02; i++) {
                        Quad q = hitQ[i];
                        double tt = hitT[i];
                        double hx = eye[0] + tt * d[0];
                        double hy = eye[1] + tt * d[1];
                        double hz = eye[2] + tt * d[2];
                        double[] rel = {hx - c[0] - q.o[0], hy - c[1] - q.o[1], hz - c[2] - q.o[2]};
                        double s = dot(rel, q.u) / q.uu;
                        double v = dot(rel, q.v) / q.vv;
                        for (int k = 0; k < q.rot; k++) {
                            double was = s;
                            s = v;
                            v = 1 - was;
                        }
                        int argb = q.tex.at(q.u0 + s * (q.u1 - q.u0), q.v0 + v * (q.v1 - q.v0));
                        double alpha = (argb >>> 24) / 255.0;
                        if (alpha < 0.1) {
                            continue;
                        }
                        if (!look.see()) {
                            alpha = 1;
                        }
                        double[] l = look.glow() >= 14 && look.opaque() ? new double[]{1, 1, 1}
                                : shade(hx, hy, hz, q.n);
                        double face = Math.abs(q.n[1]) > 0.9 ? q.n[1] > 0 ? 1 : 0.55 : Math.abs(q.n[2]) > 0.7 ? 0.84
                                : 0.68;
                        if (look.glow() >= 14) {
                            face = Math.max(face, 0.95);
                        }
                        int tint = q.tint;
                        double k = left * alpha * face;
                        out[0] += k * l[0] * ((argb >> 16) & 255) * ((tint >> 16) & 255) / 255.0;
                        out[1] += k * l[1] * ((argb >> 8) & 255) * ((tint >> 8) & 255) / 255.0;
                        out[2] += k * l[2] * (argb & 255) * (tint & 255) / 255.0;
                        left *= 1 - alpha;
                    }
                }
                int a = tm[0] <= tm[1] && tm[0] <= tm[2] ? 0 : tm[1] <= tm[2] ? 1 : 2;
                c[a] += st[a];
                if (c[a] < 0 || c[a] >= size[a] || leave > t1) {
                    break;
                }
                tm[a] += td[a];
            }
        }
        if (left > 0) {
            double up = Math.max(0, Math.min(1, d[1] * 1.6 + 0.25));
            out[0] += left * (190 - 70 * up);
            out[1] += left * (214 - 46 * up);
            out[2] += left * (255);
        }
        return out;
    }

    // ---- models ---------------------------------------------------------------------------------------------

    private Look look(String state) throws IOException {
        int br = state.indexOf('[');
        String id = (br < 0 ? state : state.substring(0, br)).replace("minecraft:", "");
        Map<String, String> props = new LinkedHashMap<>();
        if (br >= 0) {
            for (String kv : state.substring(br + 1, state.length() - 1).split(",")) {
                int eq = kv.indexOf('=');
                props.put(kv.substring(0, eq), kv.substring(eq + 1));
            }
        }
        if (id.equals("barrier") || id.equals("light")) {
            return new Look(id, List.of(), false, true, id.equals("light") ? Integer.parseInt(props.get("level")) : 0);
        }
        List<Quad> quads = new ArrayList<>(special(id, props));
        if (quads.isEmpty()) {
            JsonObject bs = JsonParser.parseString(Files.readString(assets.resolve("blockstates/" + id + ".json"),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            if (bs.has("variants")) {
                for (Map.Entry<String, JsonElement> e : bs.getAsJsonObject("variants").entrySet()) {
                    if (matches(e.getKey(), props)) {
                        apply(quads, e.getValue(), id);
                        break;
                    }
                }
            } else {
                for (JsonElement part : bs.getAsJsonArray("multipart")) {
                    JsonObject p = part.getAsJsonObject();
                    if (!p.has("when") || when(p.getAsJsonObject("when"), props)) {
                        apply(quads, p.get("apply"), id);
                    }
                }
            }
        }
        if ("true".equals(props.get("waterlogged"))) {
            Tex water = tex("block/water_still");
            for (Quad q : cube(new double[]{0, 0, 0}, new double[]{16, 14.2, 16}, water, 0x3F76E4)) {
                quads.add(q);
            }
        }
        boolean see = id.contains("glass") || "true".equals(props.get("waterlogged"));
        boolean full = false;
        if (!see && !id.contains("leaves")) {
            int faces = 0;
            for (Quad q : quads) {
                faces += q.cull >= 0 && Math.abs(q.uu - 1) < 1e-6 && Math.abs(q.vv - 1) < 1e-6 ? 1 : 0;
            }
            full = faces >= 6;
        }
        int glow = id.contains("froglight") || id.equals("sea_lantern") || id.equals("lantern")
                || id.equals("glowstone") ? 15 : id.equals("end_rod") ? 14
                : id.contains("candle") && "true".equals(props.get("lit"))
                ? 3 * Integer.parseInt(props.getOrDefault("candles", "1")) : 0;
        return new Look(id, quads, full, see, glow);
    }

    private static boolean matches(String variant, Map<String, String> props) {
        if (variant.isEmpty()) {
            return true;
        }
        for (String kv : variant.split(",")) {
            int eq = kv.indexOf('=');
            if (!kv.substring(eq + 1).equals(props.get(kv.substring(0, eq)))) {
                return false;
            }
        }
        return true;
    }

    private static boolean when(JsonObject w, Map<String, String> props) {
        if (w.has("OR") || w.has("AND")) {
            boolean or = w.has("OR");
            for (JsonElement e : w.getAsJsonArray(or ? "OR" : "AND")) {
                if (when(e.getAsJsonObject(), props) == or) {
                    return or;
                }
            }
            return !or;
        }
        for (Map.Entry<String, JsonElement> e : w.entrySet()) {
            boolean any = false;
            for (String v : e.getValue().getAsString().split("\\|")) {
                any |= v.equals(props.get(e.getKey()));
            }
            if (!any) {
                return false;
            }
        }
        return true;
    }

    private void apply(List<Quad> out, JsonElement apply, String id) throws IOException {
        JsonObject a = apply.isJsonArray() ? apply.getAsJsonArray().get(0).getAsJsonObject() : apply.getAsJsonObject();
        int rx = a.has("x") ? a.get("x").getAsInt() : 0;
        int ry = a.has("y") ? a.get("y").getAsInt() : 0;
        JsonObject m = model(a.get("model").getAsString());
        if (!m.has("elements")) {
            return;
        }
        for (JsonElement el : m.getAsJsonArray("elements")) {
            JsonObject e = el.getAsJsonObject();
            double[] from = triple(e.getAsJsonArray("from"));
            double[] to = triple(e.getAsJsonArray("to"));
            for (Map.Entry<String, JsonElement> fe : e.getAsJsonObject("faces").entrySet()) {
                JsonObject face = fe.getValue().getAsJsonObject();
                int dir = DIR_NAMES.indexOf(fe.getKey());
                double[][] p = corners(dir, from, to);
                double[] uv = face.has("uv") ? four(face.getAsJsonArray("uv")) : uv(dir, from, to);
                if (e.has("rotation")) {
                    for (double[] c : p) {
                        turn(c, e.getAsJsonObject("rotation"));
                    }
                }
                int cull = face.has("cullface") ? DIR_NAMES.indexOf(face.get("cullface").getAsString()) : -1;
                for (double[] c : p) {
                    spin(c, rx, ry);
                }
                if (cull >= 0) {
                    double[] n = {DIRS[cull][0], DIRS[cull][1], DIRS[cull][2]};
                    double[] q = {n[0] * 8 + 8, n[1] * 8 + 8, n[2] * 8 + 8};
                    spin(q, rx, ry);
                    for (int k = 0; k < 6; k++) {
                        if (Math.abs(q[0] - 8 - DIRS[k][0] * 8) + Math.abs(q[1] - 8 - DIRS[k][1] * 8)
                                + Math.abs(q[2] - 8 - DIRS[k][2] * 8) < 1e-6) {
                            cull = k;
                            break;
                        }
                    }
                }
                int rot = face.has("rotation") ? face.get("rotation").getAsInt() / 90 : 0;
                String t = face.get("texture").getAsString();
                JsonObject ts = m.getAsJsonObject("textures");
                while (t.startsWith("#")) {
                    JsonElement x = ts.get(t.substring(1));
                    if (x == null) {
                        t = "block/stone";
                    } else {
                        t = x.isJsonObject() ? x.getAsJsonObject().get("sprite").getAsString() : x.getAsString();
                    }
                }
                int tint = !face.has("tintindex") || id.endsWith("leaves") ? 0xFFFFFF : id.contains("lily") ? 0x208030 : GRASS;
                out.add(quad(p, tex(t.replace("minecraft:", "")), uv, rot, cull, tint));
            }
        }
    }

    private static Quad quad(double[][] p, Tex t, double[] uv, int rot, int cull, int tint) {
        for (double[] c : p) {
            c[0] /= 16;
            c[1] /= 16;
            c[2] /= 16;
        }
        return new Quad(p[0], p[1], p[2], t, uv[0], uv[1], uv[2], uv[3], rot, cull, tint);
    }

    /** Top left, top right and bottom left of a face, seen from outside. */
    private static double[][] corners(int dir, double[] a, double[] b) {
        return switch (dir) {
            case 1 -> new double[][]{{a[0], b[1], a[2]}, {b[0], b[1], a[2]}, {a[0], b[1], b[2]}};
            case 0 -> new double[][]{{a[0], a[1], b[2]}, {b[0], a[1], b[2]}, {a[0], a[1], a[2]}};
            case 2 -> new double[][]{{b[0], b[1], a[2]}, {a[0], b[1], a[2]}, {b[0], a[1], a[2]}};
            case 3 -> new double[][]{{a[0], b[1], b[2]}, {b[0], b[1], b[2]}, {a[0], a[1], b[2]}};
            case 4 -> new double[][]{{a[0], b[1], a[2]}, {a[0], b[1], b[2]}, {a[0], a[1], a[2]}};
            default -> new double[][]{{b[0], b[1], b[2]}, {b[0], b[1], a[2]}, {b[0], a[1], b[2]}};
        };
    }

    private static double[] uv(int dir, double[] a, double[] b) {
        return switch (dir) {
            case 1 -> new double[]{a[0], a[2], b[0], b[2]};
            case 0 -> new double[]{a[0], 16 - b[2], b[0], 16 - a[2]};
            case 2 -> new double[]{16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]};
            case 3 -> new double[]{a[0], 16 - b[1], b[0], 16 - a[1]};
            case 4 -> new double[]{a[2], 16 - b[1], b[2], 16 - a[1]};
            default -> new double[]{16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]};
        };
    }

    private static void turn(double[] c, JsonObject r) {
        double[] o = triple(r.getAsJsonArray("origin"));
        if (!r.has("axis")) {
            return;
        }
        double ang = Math.toRadians(r.get("angle").getAsDouble());
        String axis = r.get("axis").getAsString();
        double x = c[0] - o[0];
        double y = c[1] - o[1];
        double z = c[2] - o[2];
        double s = Math.sin(ang);
        double k = Math.cos(ang);
        double f = r.has("rescale") && r.get("rescale").getAsBoolean() ? 1 / Math.max(Math.abs(k), 0.1) : 1;
        switch (axis) {
            case "x" -> {
                double ny = (y * k - z * s) * f;
                z = (y * s + z * k) * f;
                y = ny;
            }
            case "y" -> {
                double nx = (x * k + z * s) * f;
                z = (-x * s + z * k) * f;
                x = nx;
            }
            default -> {
                double nx = (x * k - y * s) * f;
                y = (x * s + y * k) * f;
                x = nx;
            }
        }
        c[0] = x + o[0];
        c[1] = y + o[1];
        c[2] = z + o[2];
    }

    /** A blockstate's own turn: {@code x} about the x axis, then {@code y} about the y axis (clockwise from above). */
    private static void spin(double[] c, int rx, int ry) {
        for (int k = 0; k < rx / 90; k++) {
            double y = c[1] - 8;
            double z = c[2] - 8;
            c[1] = 8 + z;
            c[2] = 8 - y;
        }
        for (int k = 0; k < ry / 90; k++) {
            double x = c[0] - 8;
            double z = c[2] - 8;
            c[0] = 8 - z;
            c[2] = 8 + x;
        }
    }

    private JsonObject model(String name) throws IOException {
        String n = name.replace("minecraft:", "");
        JsonObject known = models.get(n);
        if (known != null) {
            return known;
        }
        JsonObject m = JsonParser.parseString(Files.readString(assets.resolve("models/" + n + ".json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject out = new JsonObject();
        JsonObject textures = new JsonObject();
        if (m.has("parent") && !m.get("parent").getAsString().startsWith("builtin")) {
            JsonObject p = model(m.get("parent").getAsString());
            if (p.has("elements")) {
                out.add("elements", p.get("elements"));
            }
            for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("textures").entrySet()) {
                textures.add(e.getKey(), e.getValue());
            }
        }
        if (m.has("elements")) {
            out.add("elements", m.get("elements"));
        }
        if (m.has("textures")) {
            for (Map.Entry<String, JsonElement> e : m.getAsJsonObject("textures").entrySet()) {
                textures.add(e.getKey(), e.getValue());
            }
        }
        out.add("textures", textures);
        models.put(n, out);
        return out;
    }

    private Tex tex(String name) throws IOException {
        Tex t = textures.get(name);
        if (t == null) {
            BufferedImage img = ImageIO.read(assets.resolve("textures/" + name + ".png").toFile());
            int w = img.getWidth();
            int h = name.startsWith("block/") ? Math.min(img.getHeight(), w) : img.getHeight();
            int[] argb = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    argb[y * w + x] = img.getRGB(x, y);
                }
            }
            t = new Tex(w, h, argb);
            textures.put(name, t);
        }
        return t;
    }

    /** The blocks the game draws as little entities (their models aren't in the block files): near enough boxes. */
    private List<Quad> special(String id, Map<String, String> props) throws IOException {
        List<Quad> out = new ArrayList<>();
        if (id.equals("chest")) {
            Tex t = tex("entity/chest/normal");
            box(out, t, 64, 64, 0, 19, new double[]{1, 0, 1}, new double[]{14, 10, 14});
            box(out, t, 64, 64, 0, 0, new double[]{1, 9.5, 1}, new double[]{14, 5, 14});
            box(out, t, 64, 64, 0, 0, new double[]{7, 7, 15}, new double[]{2, 4, 1});
            face(out, props);
        } else if (id.equals("pink_shulker_box")) {
            Tex t = tex("entity/shulker/shulker_pink");
            box(out, t, 64, 64, 0, 28, new double[]{0, 0, 0}, new double[]{16, 8, 16});
            box(out, t, 64, 64, 0, 0, new double[]{0, 4, 0}, new double[]{16, 12, 16});
        } else if (id.equals("decorated_pot")) {
            Tex side = tex("entity/decorated_pot/decorated_pot_side");
            Tex base = tex("entity/decorated_pot/decorated_pot_base");
            out.addAll(cube(new double[]{1, 0, 1}, new double[]{15, 16, 15}, side, 0xFFFFFF));
            box(out, base, 32, 32, 0, 0, new double[]{4, 17, 4}, new double[]{8, 3, 8});
            box(out, base, 32, 32, 0, 5, new double[]{5, 16, 5}, new double[]{6, 1, 6});
        } else if (id.equals("bell")) {
            Tex t = tex("entity/bell/bell_body");
            box(out, t, 32, 32, 0, 0, new double[]{5, 6, 5}, new double[]{6, 7, 6});
            box(out, t, 32, 32, 0, 13, new double[]{4, 4, 4}, new double[]{8, 2, 8});
            JsonObject any = new JsonObject();
            any.addProperty("model", "minecraft:block/bell_floor");
            int y = switch (props.get("facing")) {
                case "east" -> 90;
                case "south" -> 180;
                case "west" -> 270;
                default -> 0;
            };
            any.addProperty("y", y);
            apply(out, any, id);
        } else if (id.endsWith("_wall_banner")) {
            Tex t = tex("block/" + id.replace("_wall_banner", "_wool"));
            out.addAll(cube(new double[]{1.35, -13, 0.3}, new double[]{14.65, 13.6, 1.2}, t, 0xFFFFFF));
            out.addAll(cube(new double[]{1.0, 13.4, 0}, new double[]{15.0, 14.8, 1.6}, tex("block/oak_planks"),
                    0xFFFFFF));
            face(out, props);
        }
        return out;
    }

    /** Turn what was drawn facing south to the way {@code facing} says. */
    private static void face(List<Quad> quads, Map<String, String> props) {
        int y = switch (props.getOrDefault("facing", "south")) {
            case "west" -> 90;
            case "north" -> 180;
            case "east" -> 270;
            default -> 0;
        };
        List<Quad> turned = new ArrayList<>();
        for (Quad q : quads) {
            double[] tl = scale(q.o, 16);
            double[] tr = scale(new double[]{q.o[0] + q.u[0], q.o[1] + q.u[1], q.o[2] + q.u[2]}, 16);
            double[] bl = scale(new double[]{q.o[0] + q.v[0], q.o[1] + q.v[1], q.o[2] + q.v[2]}, 16);
            spin(tl, 0, y);
            spin(tr, 0, y);
            spin(bl, 0, y);
            turned.add(quad(new double[][]{tl, tr, bl}, q.tex, new double[]{q.u0, q.v0, q.u1, q.v1}, q.rot, -1, q.tint));
        }
        quads.clear();
        quads.addAll(turned);
    }

    private static List<Quad> cube(double[] a, double[] b, Tex t, int tint) {
        List<Quad> out = new ArrayList<>();
        for (int dir = 0; dir < 6; dir++) {
            boolean edge = switch (dir) {
                case 0 -> a[1] == 0;
                case 1 -> b[1] == 16;
                case 2 -> a[2] == 0;
                case 3 -> b[2] == 16;
                case 4 -> a[0] == 0;
                default -> b[0] == 16;
            };
            double[] uv = uv(dir, a, b);
            for (int k = 0; k < 4; k++) {
                uv[k] = Math.max(0, Math.min(16, uv[k]));
            }
            out.add(quad(corners(dir, a, b), t, uv, 0, edge ? dir : -1, tint));
        }
        return out;
    }

    /** A box of an entity's texture, unfolded the way the game's entity textures are. */
    private static void box(List<Quad> out, Tex t, int tw, int th, int u, int v, double[] at, double[] size) {
        double w = size[0];
        double h = size[1];
        double l = size[2];
        double[] to = {at[0] + w, at[1] + h, at[2] + l};
        double kx = 16.0 / tw;
        double ky = 16.0 / th;
        double[][] uv = {{u + l + w, v, u + l + 2 * w, v + l}, {u + l, v, u + l + w, v + l},
                {u + l, v + l, u + l + w, v + l + h}, {u + 2 * l + w, v + l, u + 2 * l + 2 * w, v + l + h},
                {u, v + l, u + l, v + l + h}, {u + l + w, v + l, u + 2 * l + w, v + l + h}};
        for (int dir = 0; dir < 6; dir++) {
            double[] f = uv[dir];
            out.add(quad(corners(dir, at, to), t, new double[]{f[0] * kx, f[1] * ky, f[2] * kx, f[3] * ky}, 0, -1,
                    0xFFFFFF));
        }
    }

    // ---- small sums --------------------------------------------------------------------------------------------

    private static double[] scale(double[] a, double k) {
        return new double[]{a[0] * k, a[1] * k, a[2] * k};
    }

    private static double[] triple(JsonArray a) {
        return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static double[] four(JsonArray a) {
        return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(),
                a.get(3).getAsDouble()};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    /** The folder the pictures' textures come from ({@code HCM_CLIENT_ASSETS}: a client's {@code assets/minecraft}). */
    static Path assetsFolder() {
        String dir = System.getenv("HCM_CLIENT_ASSETS");
        Path p = dir == null || dir.isBlank() ? null : Path.of(dir.trim());
        return p != null && Files.isDirectory(p.resolve("blockstates")) ? p : null;
    }

    /** A file name for a view. */
    static String fileName(String view) {
        return "castle-" + view.toLowerCase(Locale.ROOT).replace(' ', '-') + ".png";
    }
}
