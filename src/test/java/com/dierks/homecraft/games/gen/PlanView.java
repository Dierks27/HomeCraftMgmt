package com.dierks.homecraft.games.gen;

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
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Pictures of any generated place from its real {@link Plan}, as a player would see it: a small ray caster over the
 * plan's blocks that draws them with the game's own block models and textures, read from a folder the game's client was
 * unpacked to (never part of this repository), with block light, sky light and corner shading worked out as the game
 * does it, near enough to judge a room by. What a plan has no blocks for (displays, boards, heads, people) can be stood
 * in it before looking: {@link #block}, {@link #model}, {@link #item}, {@link #picture}, {@link #head}, {@link #person}.
 *
 * <p>Places are offsets from the plan's box's corner, in blocks. Test-side only. The folder is the client's
 * {@code assets/minecraft} (blockstates, models, textures) and is named by {@code HCM_CLIENT_ASSETS}.
 */
public final class PlanView {

    /**
     * Where a picture is taken from: the eye, which way it looks, how many degrees it sees up and down, and the height
     * from which up nothing is drawn (to look into a room from above; {@link #ALL} draws everything).
     */
    public record Eye(double x, double y, double z, double yaw, double pitch, double fov, int roof) {

        /** An eye that sees everything. */
        public Eye(double x, double y, double z, double yaw, double pitch, double fov) {
            this(x, y, z, yaw, pitch, fov, ALL);
        }
    }

    /** {@link Eye#roof}: nothing is left out. */
    public static final int ALL = Integer.MAX_VALUE;
    /** How high a standing player's eyes are over their feet. */
    public static final double EYES = 1.62;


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
        /** Of a thing that stands free (its corners are the box's own, not a block's), how brightly it is lit, else 0. */
        double free;
        /** Seen only from its own side, as the game draws a block display's faces and a text's background. */
        boolean front;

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
    private record Look(String id, List<Quad> quads, boolean opaque, boolean see, int glow, int flat) {

        /** Whether no light passes it. */
        boolean dark() {
            return opaque || id.equals("tinted_glass");
        }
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
    /** Drawn as at midnight: the sky dark, only the place's own lights. */
    private boolean night;

    /** The plan's blocks; {@code assets} is the client's {@code assets/minecraft} folder. */
    public PlanView(Plan plan, Path assets) throws IOException {
        this.assets = assets;
        Box b = plan.half();
        this.sx = b.sizeX();
        this.sy = b.sizeY() + 3; // what displays stand on the roof is seen too
        this.sz = b.sizeZ();
        this.cells = new short[sx * sy * sz];
        looks.add(new Look("air", List.of(), false, true, 0, 0));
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
                for (int y = sy - 1; y >= 0 && !get(x, y, z).dark(); y--) {
                    if (y + 1 < sy && shut(x, y, z, y + 1)) {
                        break;
                    }
                    sky[at(x, y, z)] = 15;
                    q.add(new int[]{x, y, z});
                }
            }
        }
        for (int x = 0; x < sx; x++) { // the sky round the island
            for (int z = 0; z < sz; z++) {
                for (int y = 0; y < sy && !get(x, y, z).dark(); y++) {
                    if (y > 0 && shut(x, y - 1, z, y)) {
                        break;
                    }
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
                if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz || get(x, y, z).dark()
                        || light[at(x, y, z)] >= l) {
                    continue;
                }
                if (d[1] > 0 && shut(c[0], c[1], c[2], y) || d[1] < 0 && shut(x, y, z, c[1])) {
                    continue; // a slab's or a stair's whole side lets no light up or down
                }
                light[at(x, y, z)] = (byte) l;
                q.add(new int[]{x, y, z});
            }
        }
    }

    /** Whether no light passes between the block at (x, low, z) and the one over it: a slab's or stair's whole side. */
    private boolean shut(int x, int low, int z, int high) {
        return get(x, low, z).flat() > 0 || get(x, high, z).flat() < 0;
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
        double l = x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? 15 : sky[at(x, y, z)];
        return night ? Math.max(0, l - 11) : l;
    }

    private double blockAt(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? 0 : block[at(x, y, z)];
    }

    // ---- looking ------------------------------------------------------------------------------------------

    /** The plan's blocks no picture was found for, but those nobody sees: a drawing without them would mislead. */
    public List<String> missing() {
        return looks.stream().filter(l -> l.quads().isEmpty()).map(Look::id)
                .filter(id -> !List.of("air", "barrier", "light").contains(id)).distinct().toList();
    }

    /** Draw it by night (only its own lights) or, as it starts, by day. */
    public void night(boolean on) {
        night = on;
    }

    /** What {@code e} sees, {@code w} x {@code h} pixels. */
    public BufferedImage look(Eye e, int w, int h) {
        return look(new double[]{e.x(), e.y(), e.z()}, e.yaw(), e.pitch(), e.fov(), w, h, e.roof());
    }

    /** {@link #look(Eye, int, int)}, written as a png (its folder made). */
    public void write(Eye e, int w, int h, java.io.File to) throws IOException {
        to.getAbsoluteFile().getParentFile().mkdirs();
        ImageIO.write(look(e, w, h), "png", to);
    }

    /**
     * The view from {@code eye} (offsets from the box's corner), {@code fov} up and down.
     *
     * @param roof everything at this height and above is left out (the box's height: nothing is)
     */
    private BufferedImage look(double[] eye, double yaw, double pitch, double fov, int w, int h, int roof) {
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

    /**
     * What stands free in one block, between where the ray comes into it and where it leaves: nearest first, and nothing
     * behind a whole face of the block itself.
     */
    private double free(double[] eye, double[] d, double from, double to, List<Quad> here, Look look, int[] c, double[] out,
                        double left) {
        if (here == null) {
            return left;
        }
        double wall = to;
        for (Quad q : look.quads()) { // the block's own nearest whole face hides what is behind it
            double tt = hit(eye, d, q, c[0], c[1], c[2]);
            if (tt > from - 1e-9 && tt < wall && !look.see()) {
                wall = tt;
            }
        }
        double after = from - 1e-9;
        while (left > 0.02) {
            Quad best = null;
            double least = wall + 1e-9;
            for (Quad q : here) {
                double tt = q.front && dot(q.n, d) >= 0 ? -1 : hit(eye, d, q, 0, 0, 0);
                if (tt > after && tt < least) {
                    least = tt;
                    best = q;
                }
            }
            if (best == null) {
                return left;
            }
            after = least + 1e-9;
            double[] rel = {eye[0] + least * d[0] - best.o[0], eye[1] + least * d[1] - best.o[1],
                    eye[2] + least * d[2] - best.o[2]};
            double[] st = turned(dot(rel, best.u) / best.uu, dot(rel, best.v) / best.vv, best.rot);
            int argb = best.tex.at(best.u0 + st[0] * (best.u1 - best.u0), best.v0 + st[1] * (best.v1 - best.v0));
            double alpha = (argb >>> 24) / 255.0;
            if (alpha < 0.1) {
                continue;
            }
            double up = best.n[1] * (dot(best.n, d) < 0 ? 1 : -1);
            double face = up > 0.7 ? 1 : up < -0.7 ? 0.6 : 0.68 + 0.18 * Math.abs(best.n[2]);
            double k = left * alpha * Math.min(1, best.free > 1 ? 1 : face * best.free);
            out[0] += k * ((argb >> 16) & 255) * ((best.tint >> 16) & 255) / 255.0;
            out[1] += k * ((argb >> 8) & 255) * ((best.tint >> 8) & 255) / 255.0;
            out[2] += k * (argb & 255) * (best.tint & 255) / 255.0;
            left *= 1 - alpha;
        }
        return left;
    }

    /** How far along a ray a face is, or -1. */
    private static double hit(double[] eye, double[] d, Quad q, int x, int y, int z) {
        double dn = d[0] * q.n[0] + d[1] * q.n[1] + d[2] * q.n[2];
        if (Math.abs(dn) < 1e-9) {
            return -1;
        }
        double ox = x + q.o[0] - eye[0];
        double oy = y + q.o[1] - eye[1];
        double oz = z + q.o[2] - eye[2];
        double tt = (ox * q.n[0] + oy * q.n[1] + oz * q.n[2]) / dn;
        double hx = tt * d[0] - ox;
        double hy = tt * d[1] - oy;
        double hz = tt * d[2] - oz;
        double s = (hx * q.u[0] + hy * q.u[1] + hz * q.u[2]) / q.uu;
        double v = (hx * q.v[0] + hy * q.v[1] + hz * q.v[2]) / q.vv;
        return tt < 1e-4 || s < 0 || s > 1 || v < 0 || v > 1 ? -1 : tt;
    }

    /** A place on a face (across, down) on its texture turned {@code rot} quarters. */
    private static double[] turned(double s, double v, int rot) {
        for (int k = 0; k < rot; k++) {
            double was = s;
            s = v;
            v = 1 - was;
        }
        return new double[]{s, v};
    }

    private static int rgb(double r, double g, double b) {
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(double c) {
        return (int) Math.max(0, Math.min(255, c));
    }

    // ---- things that stand free: displays, boards, heads and people ---------------------------------------

    private final Map<Integer, List<Quad>> loose = new HashMap<>();

    /** A face standing free, seen from both sides (or its front alone), at its corners (top left, top right, bottom left) and its picture's. */
    private void loose(double[] tl, double[] tr, double[] bl, Tex tex, double[] uv, int rot, int tint, double light,
                       boolean front) {
        Quad q = new Quad(tl, tr, bl, tex, uv[0], uv[1], uv[2], uv[3], rot, -1, tint);
        q.front = front;
        if (q.uu < 1e-9 || q.vv < 1e-9) {
            return;
        }
        q.free = light;
        double[] br = {tr[0] + bl[0] - tl[0], tr[1] + bl[1] - tl[1], tr[2] + bl[2] - tl[2]};
        int[] lo = new int[3];
        int[] hi = new int[3];
        for (int a = 0; a < 3; a++) {
            lo[a] = (int) Math.floor(Math.min(Math.min(tl[a], tr[a]), Math.min(bl[a], br[a])) - 1e-6);
            hi[a] = (int) Math.floor(Math.max(Math.max(tl[a], tr[a]), Math.max(bl[a], br[a])) + 1e-6);
        }
        for (int x = Math.max(0, lo[0]); x <= Math.min(sx - 1, hi[0]); x++) {
            for (int y = Math.max(0, lo[1]); y <= Math.min(sy - 1, hi[1]); y++) {
                for (int z = Math.max(0, lo[2]); z <= Math.min(sz - 1, hi[2]); z++) {
                    loose.computeIfAbsent(at(x, y, z), k -> new ArrayList<>()).add(q);
                }
            }
        }
    }

    /** The light a display at a place has: its own (0 to 15), or that of the block it is in. */
    private double lightAt(double[] p, int own) {
        double[] l = shade(p[0], p[1], p[2], new double[]{0.5, 0.5, 0.5});
        return own < 0 ? Math.max(0.2, (l[0] + l[1] + l[2]) / 3) : curve(own);
    }

    /** Take down everything stood in the place so far. */
    public void clear() {
        loose.clear();
    }

    /**
     * Quads in a block's own space (0 to 1) stood in the place: {@code anchor} (in that space) put at {@code p}, scaled
     * by {@code size}, tipped {@code tip} degrees back about the way across, then turned so its south looks along
     * {@code yaw}.
     *
     * @param own the light it is drawn in (0 to 15), or -1 for the light where it stands
     */
    private void stand(List<Quad> quads, double[] p, double[] anchor, double[] size, double yaw, double tip, int own) {
        stand(quads, p, anchor, size, yaw, tip, own, false);
    }

    private void stand(List<Quad> quads, double[] p, double[] anchor, double[] size, double yaw, double tip, int own,
                       boolean front) {
        double light = lightAt(p, own);
        double a = Math.toRadians(yaw);
        double t = Math.toRadians(tip);
        for (Quad q : quads) {
            double[][] c = {q.o, {q.o[0] + q.u[0], q.o[1] + q.u[1], q.o[2] + q.u[2]},
                    {q.o[0] + q.v[0], q.o[1] + q.v[1], q.o[2] + q.v[2]}};
            double[][] w = new double[3][];
            for (int k = 0; k < 3; k++) {
                double x = (c[k][0] - anchor[0]) * size[0];
                double y0 = (c[k][1] - anchor[1]) * size[1];
                double z0 = (c[k][2] - anchor[2]) * size[2];
                double y = y0 * Math.cos(t) + z0 * Math.sin(t);
                double z = z0 * Math.cos(t) - y0 * Math.sin(t);
                w[k] = new double[]{p[0] + x * Math.cos(a) - z * Math.sin(a), p[1] + y,
                        p[2] + x * Math.sin(a) + z * Math.cos(a)};
            }
            loose(w[0], w[1], w[2], q.tex, new double[]{q.u0, q.v0, q.u1, q.v1}, q.rot, q.tint, own >= 15 ? 1.2 : light,
                    front);
        }
    }

    private static final double[] CORNER = {0, 0, 0};
    private static final double[] FOOT = {0.5, 0, 0.5};
    private static final double[] MIDDLE = {0.5, 0.5, 0.5};

    /** A block display: {@code state} drawn {@code sx} x {@code sy} x {@code sz} with its low corner at the place. */
    public void block(String state, double x, double y, double z, double sx, double sy, double sz, int own)
            throws IOException {
        stand(quadsOf(state), new double[]{x, y, z}, CORNER, new double[]{sx, sy, sz}, 0, 0, own, true);
    }

    /** A block display standing on its place by its foot's middle, turned to {@code yaw}. */
    public void turned(String state, double x, double y, double z, double sx, double sy, double sz, double yaw, int own)
            throws IOException {
        stand(quadsOf(state), new double[]{x, y, z}, FOOT, new double[]{sx, sy, sz}, yaw, 0, own, true);
    }

    /** A bar standing free by its middle, turned to {@code yaw}. */
    public void sail(String state, double x, double y, double z, double sx, double sy, double sz, double yaw, int own)
            throws IOException {
        stand(quadsOf(state), new double[]{x, y, z}, MIDDLE, new double[]{sx, sy, sz}, yaw, 0, own, true);
    }

    /** A flat patch of colour (a text display's background), {@code w} x {@code h} over its place, toward {@code yaw}. */
    public void panel(int argb, double x, double y, double z, double w, double h, double yaw, int own) {
        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, argb);
        stand(List.of(new Quad(new double[]{-w / 2, h, 0}, new double[]{w / 2, h, 0}, new double[]{-w / 2, 0, 0}, texOf(img), 0,
                0, 16, 16, 0, -1, 0xFFFFFF)), new double[]{x, y, z}, CORNER, new double[]{1, 1, 1}, yaw, 0, own, true);
    }

    /** A flag turned on its corner about its middle, which is its place. */
    public void diamond(String state, double x, double y, double z, double sx, double sy, double sz, double yaw, int own)
            throws IOException {
        List<Quad> out = new ArrayList<>();
        for (Quad q : quadsOf(state)) { // turned an eighth in its own plane first
            double[][] c = {q.o, {q.o[0] + q.u[0], q.o[1] + q.u[1], q.o[2] + q.u[2]},
                    {q.o[0] + q.v[0], q.o[1] + q.v[1], q.o[2] + q.v[2]}};
            for (int k = 0; k < 3; k++) {
                double dx = (c[k][0] - 0.5) * sx;
                double dy = (c[k][1] - 0.5) * sy;
                c[k] = new double[]{(dx - dy) * Math.sqrt(0.5), (dx + dy) * Math.sqrt(0.5), (c[k][2] - 0.5) * sz};
            }
            out.add(new Quad(c[0], c[1], c[2], q.tex, q.u0, q.v0, q.u1, q.v1, q.rot, -1, q.tint));
        }
        stand(out, new double[]{x, y, z}, CORNER, new double[]{1, 1, 1}, yaw, 0, own, true);
    }

    /**
     * An item model ({@code json}: its textures and elements), drawn as an item display with no transform does it: its
     * middle at the place, its north side toward {@code yaw}.
     */
    public void model(String json, double x, double y, double z, double yaw, double size, int own) throws IOException {
        List<Quad> quads = new ArrayList<>();
        build(quads, JsonParser.parseString(json).getAsJsonObject(), 0, 0, "model");
        stand(quads, new double[]{x, y, z}, MIDDLE, new double[]{size, size, size}, yaw + 180, 0, own);
    }

    /**
     * An item by its id: its flat picture {@code size} across with its middle at the place, toward {@code yaw}
     * ({@code flat}: lying on its back); an item with no picture of its own is drawn as its block.
     */
    public void item(String id, double x, double y, double z, double yaw, double size, boolean flat, int own)
            throws IOException {
        if (Files.exists(assets.resolve("textures/item/" + id + ".png"))) {
            picture(ImageIO.read(assets.resolve("textures/item/" + id + ".png").toFile()), x, y, z, size, size, yaw,
                    flat ? 90 : 0, own);
        } else {
            stand(quadsOf(id), new double[]{x, y, z}, MIDDLE, new double[]{size, size, size}, yaw, 0, own);
        }
    }

    /** A picture hung with its middle at the place, {@code w} x {@code h} blocks, toward {@code yaw}, tipped back. */
    public void picture(BufferedImage img, double x, double y, double z, double w, double h, double yaw, double tip,
                        int own) {
        double[] tl = {0.5 - w / 2, 0.5 + h / 2, 0.5};
        double[] tr = {0.5 + w / 2, 0.5 + h / 2, 0.5};
        double[] bl = {0.5 - w / 2, 0.5 - h / 2, 0.5};
        stand(List.of(new Quad(tl, tr, bl, texOf(img), 0, 0, 16, 16, 0, -1, 0xFFFFFF)), new double[]{x, y, z}, MIDDLE,
                new double[]{1, 1, 1}, yaw, tip, own);
    }

    /** Lines in the game's own letters ({@code colours}: one a line), centred, on {@code back} (0: nothing behind). */
    public BufferedImage words(List<String> lines, int[] colours, int w, int h, int back) throws IOException {
        BufferedImage font = ImageIO.read(assets.resolve("textures/font/ascii.png").toFile());
        int g = font.getWidth() / 16;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, back);
            }
        }
        int top = (h - lines.size() * 10) / 2 + 1;
        for (int n = 0; n < lines.size(); n++) {
            for (int draw = 0, x = 0; draw < 2; draw++) { // measured first, then drawn
                x = draw == 0 ? 0 : (w - x) / 2;
                for (char c : lines.get(n).toCharArray()) {
                    int wide = c == ' ' ? 3 : 0;
                    for (int i = 0; i < g * g && c != ' '; i++) {
                        if (font.getRGB(c % 16 * g + i % g, c / 16 * g + i / g) >>> 24 > 127) {
                            wide = Math.max(wide, i % g + 1);
                            int px = x + i % g;
                            int py = top + n * 10 + i / g;
                            if (draw == 1 && px >= 0 && py >= 0 && px < w && py < h) {
                                img.setRGB(px, py, 0xFF000000 | colours[n % colours.length]);
                            }
                        }
                    }
                    x += wide + 1;
                }
            }
        }
        return img;
    }

    /** A head resting on the place by its bottom's middle, looking along {@code yaw}, {@code size} times as big as worn. */
    public void head(String skin, double x, double y, double z, double yaw, double size, int own) throws IOException {
        List<Quad> quads = new ArrayList<>();
        Tex t = tex("entity/" + skin);
        box(quads, t, 64, t.h * 64 / t.w, 0, 0, new double[]{4, 0, 4}, new double[]{8, 8, 8});
        stand(quads, new double[]{x, y, z}, FOOT, new double[]{size, size, size}, yaw + 180, 0, own);
    }

    /** Someone standing on the place, 1.8 blocks tall, looking along {@code yaw}, in a skin ({@code player/wide/steve}). */
    public void person(String skin, double x, double y, double z, double yaw) throws IOException {
        List<Quad> quads = new ArrayList<>();
        Tex t = tex("entity/" + skin);
        box(quads, t, 64, 64, 0, 0, new double[]{4, 24, 4}, new double[]{8, 8, 8});
        box(quads, t, 64, 64, 16, 16, new double[]{4, 12, 6}, new double[]{8, 12, 4});
        box(quads, t, 64, 64, 40, 16, new double[]{12, 12, 6}, new double[]{4, 12, 4});
        box(quads, t, 64, 64, 32, 48, new double[]{0, 12, 6}, new double[]{4, 12, 4});
        box(quads, t, 64, 64, 0, 16, new double[]{8, 0, 6}, new double[]{4, 12, 4});
        box(quads, t, 64, 64, 16, 48, new double[]{4, 0, 6}, new double[]{4, 12, 4});
        double s = 0.9375;
        stand(quads, new double[]{x, y, z}, FOOT, new double[]{s, s, s}, yaw + 180, 0, -1);
    }

    /** A block's faces; for an id with no state the game has no picture for, its item's, or its plain model's. */
    private List<Quad> quadsOf(String state) throws IOException {
        List<Quad> known = shapes.get(state);
        if (known == null) {
            String id = state.contains("[") ? state.substring(0, state.indexOf('[')) : state;
            known = Files.exists(assets.resolve("blockstates/" + id.replace("minecraft:", "") + ".json"))
                    ? look(state).quads() : List.of(); // an id the game no longer has is drawn as nothing
            if (known.isEmpty()) { // no state given and none matched: as its item, or its block, is drawn
                for (String m : List.of("item/", "block/")) {
                    if (known.isEmpty() && Files.exists(assets.resolve("models/" + m + state + ".json"))) {
                        known = new ArrayList<>();
                        build(known, model(m + state), 0, 0, state);
                    }
                }
            }
            shapes.put(state, known);
        }
        return known;
    }

    private final Map<String, List<Quad>> shapes = new HashMap<>();

    private static Tex texOf(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        return new Tex(w, h, img.getRGB(0, 0, w, h, null, 0, w));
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
            double came = t;
            while (left > 0.02) {
                double leave = Math.min(tm[0], Math.min(tm[1], tm[2]));
                left = free(eye, d, came, leave, loose.get(at(c[0], c[1], c[2])), looks.get(cells[at(c[0], c[1], c[2])]), c,
                        out, left);
                came = leave;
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
                        double[] sv = turned(dot(rel, q.u) / q.uu, dot(rel, q.v) / q.vv, q.rot);
                        int argb = q.tex.at(q.u0 + sv[0] * (q.u1 - q.u0), q.v0 + sv[1] * (q.v1 - q.v0));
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
            out[0] += left * (night ? 12 - 6 * up : 190 - 70 * up);
            out[1] += left * (night ? 14 - 7 * up : 214 - 46 * up);
            out[2] += left * (night ? 28 - 10 * up : 255);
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
            return new Look(id, List.of(), false, true, id.equals("light") ? Integer.parseInt(props.get("level")) : 0, 0);
        }
        List<Quad> quads = new ArrayList<>(special(id, props));
        if (quads.isEmpty()) {
            JsonObject bs = JsonParser.parseString(Files.readString(assets.resolve("blockstates/" + id + ".json"),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            if (bs.has("variants")) {
                JsonObject all = bs.getAsJsonObject("variants");
                String key = null;
                for (int pass = 0; pass < 3 && key == null; pass++) { // what the state says; else upright; else any that fits
                    for (String k : all.keySet()) {
                        if (key == null && (pass != 1 || k.contains("axis=y")) && matches(k, props, pass > 0)) {
                            key = k;
                        }
                    }
                }
                if (key != null) {
                    apply(quads, all.get(key), id);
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
        boolean see = id.contains("glass") || id.equals("slime_block") || id.equals("honey_block") || id.endsWith("ice")
                || "true".equals(props.get("waterlogged"));
        boolean full = false;
        if (!see && !id.contains("leaves")) {
            int faces = 0;
            for (Quad q : quads) {
                faces += q.cull >= 0 && Math.abs(q.uu - 1) < 1e-6 && Math.abs(q.vv - 1) < 1e-6 ? 1 : 0;
            }
            full = faces >= 6;
        }
        return new Look(id, quads, full, see, glow(id, "true".equals(props.get("lit")), props), !id.endsWith("_slab") && !id.endsWith("_stairs") ? 0
                : "bottom".equals(props.getOrDefault("type", props.get("half"))) ? -1 : 1);
    }

    /** How much light a block gives. */
    private static int glow(String id, boolean lit, Map<String, String> props) {
        if (id.contains("candle")) {
            return lit ? 3 * Integer.parseInt(props.getOrDefault("candles", "1")) : 0;
        }
        return switch (id) {
            case "sea_lantern", "lantern", "glowstone", "shroomlight", "jack_o_lantern", "beacon" -> 15;
            case "ochre_froglight", "verdant_froglight", "pearlescent_froglight" -> 15;
            case "campfire", "redstone_lamp", "copper_bulb", "waxed_copper_bulb" -> lit ? 15 : 0;
            case "end_rod", "torch", "wall_torch" -> 14;
            case "soul_lantern", "soul_torch", "soul_wall_torch", "crying_obsidian" -> 10;
            case "enchanting_table", "ender_chest", "glow_lichen" -> 7;
            case "magma_block" -> 3;
            case "brewing_stand", "brown_mushroom" -> 1;
            default -> 0;
        };
    }

    /** Whether a variant is the state {@code props} says; {@code loose}: what the state leaves unsaid may be anything. */
    private static boolean matches(String variant, Map<String, String> props, boolean loose) {
        if (variant.isEmpty()) {
            return true;
        }
        for (String kv : variant.split(",")) {
            int eq = kv.indexOf('=');
            String said = props.get(kv.substring(0, eq));
            if (said == null ? !loose : !said.equals(kv.substring(eq + 1))) {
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
        build(out, model(a.get("model").getAsString()), rx, ry, id);
    }

    /** A model's faces, turned {@code rx} then {@code ry} degrees. */
    private void build(List<Quad> out, JsonObject m, int rx, int ry, String id) throws IOException {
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
int tint = face.has("tintindex") ? tint(id) : 0xFFFFFF;
                out.add(quad(p, tex(t.replace("minecraft:", "")), uv, rot, cull, tint));
            }
        }
    }

    /** The colour the game gives a block's grey parts (in a plains biome). */
    private static int tint(String id) {
        return switch (id) {
            case "spruce_leaves" -> 0x619961;
            case "birch_leaves" -> 0x80A755;
            case "oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "vine" -> 0x77AB2F;
            case "lily_pad" -> 0x208030;
            case "water_cauldron" -> 0x3F76E4;
            default -> id.endsWith("leaves") ? 0xFFFFFF : GRASS;
        };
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
        } else if (id.endsWith("shulker_box")) {
            Tex t = tex("entity/shulker/shulker" + (id.equals("shulker_box") ? "" : "_"
                    + id.replace("_shulker_box", "")));
            box(out, t, 64, 64, 0, 28, new double[]{0, 0, 0}, new double[]{16, 8, 16});
            box(out, t, 64, 64, 0, 0, new double[]{0, 4, 0}, new double[]{16, 12, 16});
        } else if (id.equals("decorated_pot")) {
            Tex side = tex("entity/decorated_pot/decorated_pot_side");
            Tex base = tex("entity/decorated_pot/decorated_pot_base");
            out.addAll(cube(new double[]{1, 0, 1}, new double[]{15, 16, 15}, side, 0xFFFFFF));
            box(out, base, 32, 32, 0, 0, new double[]{4, 17, 4}, new double[]{8, 3, 8});
            box(out, base, 32, 32, 0, 5, new double[]{5, 16, 5}, new double[]{6, 1, 6});
        } else if (id.equals("bell") && props.containsKey("facing")) {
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
    public static Path assetsFolder() {
        String dir = System.getenv("HCM_CLIENT_ASSETS");
        Path p = dir == null || dir.isBlank() ? null : Path.of(dir.trim());
        return p != null && Files.isDirectory(p.resolve("blockstates")) ? p : null;
    }
}
