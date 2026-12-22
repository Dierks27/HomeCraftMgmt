package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.Paint.Shape;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * One machine being built: boxes with painted faces, written out as a client's box model and its textures.
 *
 * <p><b>Where things are</b> (as whoever stands in front of the machine sees it, 16 units to a block): {@code x} runs
 * from 0 at their left to 16 at their right, {@code y} from the bottom up (a cabinet's floor is -8 and its top 24; a cup,
 * a card table's things and a door sign run from 0 to 16), {@code z} from 0 at the front to 16 at the back. The written
 * model is turned to face north, as {@link ClubModels} asks. Stay inside those bounds.
 *
 * <p><b>Painting.</b> Give a box a {@link MachineSkin} and every face is painted by itself at {@value #DETAIL} pixels a
 * unit; put a {@link MachineCanvas} on a face ({@link Box#on}) for a picture, at any detail (four pixels a unit is as
 * fine as it should get). The pictures are packed into {@value #SHEET}-pixel sheets, equal ones once, and every face gets
 * its own corners on them, so nothing ever runs off a texture.
 *
 * <p><b>Light.</b> Every part glows a little ({@link #DIM}) so no machine is a black hole in a dim room; screens,
 * marquees and lamps get {@link #LIT}.
 *
 * <p><b>Turned parts.</b> {@link #turned} turns whatever is built inside it, by 22.5 or 45 degrees either way round one
 * axis: what every client can draw. Pure: no server.
 */
final class MachineModel {

    /** A box's sides, as the viewer in front sees them. */
    enum Side {
        FRONT("north"), BACK("south"), LEFT("east"), RIGHT("west"), TOP("up"), BOTTOM("down");

        final String json;

        Side(String json) {
            this.json = json;
        }
    }

    /** A sheet's side in pixels. */
    static final int SHEET = 64;
    /** Pixels a unit that a skin paints with. */
    static final int DETAIL = 2;
    /** How much light a part gives off: enough to see it by in a dim room, or a lamp's, a screen's and a cup's. */
    static final int DIM = 14;
    static final int LIT = 15;

    /** A picture on a face: the canvas, the part of it shown (pixels), turned over left to right or not. */
    private record Face(MachineCanvas c, double u0, double v0, double u1, double v1, String vanilla) {
    }

    private record Turn(char axis, double angle, double x, double y, double z) {
    }

    /** One box. */
    final class Box {
        final double x0;
        final double y0;
        final double z0;
        final double x1;
        final double y1;
        final double z1;
        private final EnumMap<Side, Face> faces = new EnumMap<>(Side.class);
        private final Turn turn;
        private int glow = DIM;

        private Box(double x0, double y0, double z0, double x1, double y1, double z1, Turn turn) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.turn = turn;
        }

        private double across(Side s) {
            return s == Side.LEFT || s == Side.RIGHT ? z1 - z0 : x1 - x0;
        }

        private double down(Side s) {
            return s == Side.TOP || s == Side.BOTTOM ? z1 - z0 : y1 - y0;
        }

        /** These sides (none named: all six) painted by {@code skin}. */
        Box skin(MachineSkin skin, Side... sides) {
            for (Side s : sides.length == 0 ? Side.values() : sides) {
                if (across(s) <= 0 || down(s) <= 0) {
                    continue;
                }
                MachineCanvas c = new MachineCanvas((int) Math.max(1, Math.min(64, Math.round(across(s) * DETAIL))),
                        (int) Math.max(1, Math.min(64, Math.round(down(s) * DETAIL))));
                skin.paint(c, s);
                on(s, c);
            }
            return this;
        }

        /** This picture on this side, filling it. Upright as seen from outside; the top's lower edge is the front. */
        Box on(Side s, MachineCanvas c) {
            return on(s, c, 0, 0, c.w, c.h);
        }

        /** Part of a picture on this side: from pixel (u0, v0) to (u1, v1); u0 past u1 turns it over. */
        Box on(Side s, MachineCanvas c, double u0, double v0, double u1, double v1) {
            faces.put(s, new Face(c, u0, v0, u1, v1, null));
            return this;
        }

        /** A vanilla block's texture ({@code "block/diamond_ore"}) on this side. */
        Box vanilla(Side s, String texture) {
            if (!texture.startsWith("block/")) {
                throw new IllegalArgumentException("a box can only show a block/ texture, not " + texture);
            }
            faces.put(s, new Face(null, 0, 0, 16, 16, "minecraft:" + texture));
            return this;
        }

        /** Leave these sides out: the ones nobody can see. */
        Box no(Side... sides) {
            for (Side s : sides) {
                faces.remove(s);
            }
            return this;
        }

        /** Only these sides. */
        Box only(Side... sides) {
            faces.keySet().retainAll(Arrays.asList(sides));
            return this;
        }

        /** How much light it gives, 0 to 15. */
        Box glow(int light) {
            glow = light;
            return this;
        }

        Box lit() {
            return glow(LIT);
        }
    }

    final String name;
    private final List<Box> boxes = new ArrayList<>();
    private Turn turn;

    MachineModel(String name) {
        this.name = name;
    }

    // ---- building ----------------------------------------------------------------------------------------------------

    /** A box from (x0, y0, z0) to (x1, y1, z1), every side in {@code skin}. */
    Box box(double x0, double y0, double z0, double x1, double y1, double z1, MachineSkin skin) {
        return bare(x0, y0, z0, x1, y1, z1).skin(skin);
    }

    /** A box with nothing on it yet: add its sides with {@link Box#on} and {@link Box#skin}. */
    Box bare(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (x1 < x0 || y1 < y0 || z1 < z0) {
            throw new IllegalArgumentException(name + ": a box inside out: " + x0 + "," + y0 + "," + z0 + " to " + x1
                    + "," + y1 + "," + z1);
        }
        Box b = new Box(x0, y0, z0, x1, y1, z1, turn);
        boxes.add(b);
        return b;
    }

    /** A box of one mirrored pair: this one, and its twin across the middle (x 8). Both are given back. */
    List<Box> pair(double x0, double y0, double z0, double x1, double y1, double z1, MachineSkin skin) {
        return List.of(box(x0, y0, z0, x1, y1, z1, skin), box(16 - x1, y0, z0, 16 - x0, y1, z1, skin));
    }

    /**
     * Everything built in {@code parts} turned round the point (x, y, z).
     *
     * @param axis  {@code 'x'}: a positive angle tips the top away from the viewer (a screen leaning back);
     *              {@code 'y'}: a positive angle turns the front toward the viewer's right;
     *              {@code 'z'}: a positive angle turns it clockwise
     * @param angle -45, -22.5, 22.5 or 45
     */
    MachineModel turned(char axis, double angle, double x, double y, double z, Runnable parts) {
        if (Math.abs(angle) != 45 && Math.abs(angle) != 22.5 || "xyz".indexOf(axis) < 0) {
            throw new IllegalArgumentException(name + ": a part turns 22.5 or 45 degrees round x, y or z, not " + angle);
        }
        if (turn != null) {
            throw new IllegalStateException(name + ": a turned part can't be turned again");
        }
        turn = new Turn(axis, angle, x, y, z);
        try {
            parts.run();
        } finally {
            turn = null;
        }
        return this;
    }

    /** A flat picture standing at depth {@code z}, seen from in front and (mirrored) from behind: cut-outs welcome. */
    Box card(MachineCanvas c, double x0, double y0, double x1, double y1, double z) {
        return bare(x0, y0, z, x1, y1, z).on(Side.FRONT, c).on(Side.BACK, c, c.w, 0, 0, c.h);
    }

    /**
     * A picture made solid, {@code unit} units a pixel, its lower left corner at (x, y) and its front at {@code z0}: the
     * way a held item looks, for toppers, badges and prizes. Clear pixels are left out; its edge takes the colour of
     * the pixel it is on. Keep it under about 24 pixels a side.
     */
    MachineModel relief(MachineCanvas c, double x, double y, double z0, double z1, double unit, int glow) {
        boolean[] done = new boolean[c.w * c.h];
        for (int py = 0; py < c.h; py++) {
            for (int px = 0; px < c.w; px++) {
                if (done[py * c.w + px] || !c.solid(px, py)) {
                    continue;
                }
                int wide = 1;
                while (px + wide < c.w && c.solid(px + wide, py) && !done[py * c.w + px + wide]) {
                    wide++;
                }
                int tall = 1;
                while (py + tall < c.h && run(c, done, px, py + tall, wide)) {
                    tall++;
                }
                for (int b = 0; b < tall; b++) {
                    Arrays.fill(done, (py + b) * c.w + px, (py + b) * c.w + px + wide, true);
                }
                Box b = bare(x + px * unit, y + (c.h - py - tall) * unit, z0, x + (px + wide) * unit,
                        y + (c.h - py) * unit, z1).glow(glow);
                b.on(Side.FRONT, c, px, py, px + wide, py + tall);
                b.on(Side.BACK, c, px + wide, py, px, py + tall);
                b.on(Side.LEFT, c, px, py, px + 1, py + tall);
                b.on(Side.RIGHT, c, px + wide - 1, py, px + wide, py + tall);
                b.on(Side.TOP, c, px, py, px + wide, py + 1);
                b.on(Side.BOTTOM, c, px, py + tall - 1, px + wide, py + tall);
            }
        }
        return this;
    }

    private static boolean run(MachineCanvas c, boolean[] done, int px, int y, int wide) {
        if (c.solid(px - 1, y) && !done[y * c.w + px - 1] || c.solid(px + wide, y) && !done[y * c.w + px + wide]) {
            return false; // a wider row: its own box
        }
        for (int i = 0; i < wide; i++) {
            if (!c.solid(px + i, y) || done[y * c.w + px + i]) {
                return false;
            }
        }
        return true;
    }

    // ---- round things ------------------------------------------------------------------------------------------------

    /**
     * A round post, cup or drum standing up: {@code sides} 8 or 16. {@code wrap} is painted once and rolled round it,
     * its middle at the front ({@link #polish} is a metal one); its lid and its underside are one flat
     * colour each, {@code lid} and {@code under} (-1: left open).
     */
    void drum(double cx, double cz, double y0, double y1, double r, int sides, MachineCanvas wrap, int lid, int under,
              int glow) {
        double half = r * Math.tan(Math.PI / sides);
        for (int i = 0; i < sides / 4; i++) {
            double a = i * 360.0 / sides;
            double angle = a > 45 ? a - 90 : a;
            Runnable parts = () -> {
                for (int s = 0; s < 2; s++) {
                    boolean frontBack = s == 0;
                    Box b = frontBack ? bare(cx - half, y0, cz - r, cx + half, y1, cz + r)
                            : bare(cx - r, y0, cz - half, cx + r, y1, cz + half);
                    b.glow(glow);
                    if (lid >= 0) { // the bars cross in one plane, all one colour: nothing to flicker
                        b.on(Side.TOP, MachineCanvas.of(2, 2, lid));
                    }
                    if (under >= 0) {
                        b.on(Side.BOTTOM, MachineCanvas.of(2, 2, under));
                    }
                    Side[] two = frontBack ? new Side[]{Side.FRONT, Side.BACK} : new Side[]{Side.LEFT, Side.RIGHT};
                    for (Side side : two) {
                        // where it looks, going round from the front to the viewer's right
                        double at = switch (side) {
                            case FRONT -> 0;
                            case RIGHT -> 90;
                            case BACK -> 180;
                            default -> 270;
                        } + angle;
                        double mid = ((at / 360 + 0.5) % 1 + 1) % 1; // 0.5 is the front
                        double wide = 1.0 / sides;
                        double from = mid - wide / 2;
                        if (from < 0) { // the seam, at the very back
                            from = 0;
                        }
                        b.on(side, wrap, from * wrap.w, 0, Math.min(1, from + wide) * wrap.w, wrap.h);
                    }
                }
            };
            if (angle == 0) {
                parts.run();
            } else {
                turned('y', angle, cx, y0, cz, parts);
            }
        }
    }

    /** A flat round picture lying at height {@code y}, seen from above ({@link #disc} cuts one round). */
    Box spot(double cx, double cz, double y, double r, MachineCanvas c) {
        return bare(cx - r, y, cz - r, cx + r, y, cz + r).on(Side.TOP, c);
    }

    /**
     * A round hollow, for a cup's mouth: its rim, a flat ring from {@code inner} to {@code r} at height {@code y1}, its
     * inside wall down to {@code y0} and its floor. Put it on an open-topped {@link #drum} of radius {@code r} and as
     * many {@code sides}.
     */
    void mouth(double cx, double cz, double y0, double y1, double r, double inner, int sides, int ring, int inside,
               int glow) {
        double half = r * Math.tan(Math.PI / sides);
        MachineCanvas top = MachineCanvas.of(2, 2, ring); // the ring's pieces lie over each other, all one colour
        spot(cx, cz, y0, inner, disc(inner, sides, 2, MachineColors.dark(inside, 1))).glow(glow);
        MachineCanvas wall = new MachineCanvas(2, 4).bands(inside, MachineColors.dark(inside, 1), 2);
        for (int i = 0; i < sides / 4; i++) {
            double a = i * 360.0 / sides;
            double angle = a > 45 ? a - 90 : a;
            Runnable parts = () -> {
                bare(cx - half, y0, cz - r, cx + half, y1, cz - inner).on(Side.TOP, top).on(Side.BACK, wall).glow(glow);
                bare(cx - half, y0, cz + inner, cx + half, y1, cz + r).on(Side.TOP, top).on(Side.FRONT, wall).glow(glow);
                bare(cx - r, y0, cz - half, cx - inner, y1, cz + half).on(Side.TOP, top).on(Side.RIGHT, wall).glow(glow);
                bare(cx + inner, y0, cz - half, cx + r, y1, cz + half).on(Side.TOP, top).on(Side.LEFT, wall).glow(glow);
            };
            if (angle == 0) {
                parts.run();
            } else {
                turned('y', angle, cx, y0, cz, parts);
            }
        }
    }

    /**
     * A cut-out picture that looks solid for next to nothing: itself in front at {@code z0} and its shape in {@code edge}
     * in {@code layers} behind it, a pixel apart. For a badge with something right behind it, seen from the front.
     */
    void badge(MachineCanvas c, double x, double y, double z0, double unit, int layers, int edge, int glow) {
        MachineCanvas shape = new MachineCanvas(c.w, c.h).fill((px, py) -> c.solid((int) Math.floor(px),
                (int) Math.floor(py)), edge);
        for (int i = 0; i <= layers; i++) {
            double z = z0 + i * unit;
            bare(x, y, z, x + c.w * unit, y + c.h * unit, z).on(Side.FRONT, i == 0 ? c : shape).glow(glow);
        }
    }

    /** A round picture's canvas for radius {@code r}, painted {@code rgb} and lit, clear outside the {@code sides}. */
    static MachineCanvas disc(double r, int sides, int detail, int rgb) {
        int n = (int) Math.max(2, Math.min(64, Math.round(2 * r * detail)));
        MachineCanvas c = MachineCanvas.of(n, n, rgb);
        Shape s = round(n / 2.0, n / 2.0, n / 2.0, sides);
        c.clear((x, y) -> !s.in(x, y));
        if (n >= 8) {
            c.edge(s, MachineColors.light(rgb, 1));
        }
        return c;
    }

    /** The outline a drum or wheel of so many sides has: its flat sides {@code r} (and a hair) from the middle. */
    static Shape round(double cx, double cy, double r, int sides) {
        return (x, y) -> {
            for (int i = 0; i < sides; i++) {
                double t = 2 * Math.PI * i / sides;
                if ((x - cx) * Math.cos(t) + (y - cy) * Math.sin(t) > r + 0.2) {
                    return false;
                }
            }
            return true;
        };
    }

    /**
     * A wheel standing up, facing the viewer: a round picture in front ({@code face}, square, cut round by this), a plain
     * back, and a rim of {@code sides} (8 or 16) flat pieces, each painted by {@code rim} (0 at the top, then clockwise).
     */
    void wheel(double cx, double cy, double z0, double z1, double r, int sides, MachineCanvas face, MachineCanvas back,
               IntFunction<MachineSkin> rim, int glow) {
        for (MachineCanvas c : new MachineCanvas[]{face, back}) {
            if (c != null) {
                Shape s = round(c.w / 2.0, c.h / 2.0, c.w / 2.0, sides);
                c.clear((x, y) -> !s.in(x, y));
            }
        }
        if (face != null) {
            bare(cx - r, cy - r, z0, cx + r, cy + r, z0).on(Side.FRONT, face).glow(glow);
        }
        if (back != null) {
            bare(cx - r, cy - r, z1, cx + r, cy + r, z1).on(Side.BACK, back);
        }
        double half = r * Math.tan(Math.PI / sides);
        for (int i = 0; i < sides / 4; i++) {
            double a = i * 360.0 / sides;
            double angle = a > 45 ? a - 90 : a;
            Runnable parts = () -> {
                for (int s = 0; s < 2; s++) {
                    Box b = s == 0 ? bare(cx - half, cy - r, z0, cx + half, cy + r, z1)
                            : bare(cx - r, cy - half, z0, cx + r, cy + half, z1);
                    b.glow(glow);
                    for (Side side : s == 0 ? new Side[]{Side.TOP, Side.BOTTOM} : new Side[]{Side.RIGHT, Side.LEFT}) {
                        double at = switch (side) {
                            case TOP -> 0;
                            case RIGHT -> 90;
                            case BOTTOM -> 180;
                            default -> 270;
                        } + angle;
                        b.skin(rim.apply((int) Math.round((at + 360) % 360 * sides / 360) % sides), side);
                    }
                }
            };
            if (angle == 0) {
                parts.run();
            } else {
                turned('z', angle, cx, cy, z0, parts);
            }
        }
    }

    /** A polished metal wrap for a {@link #drum}: bright bands down it, a lit rim and a dark foot. */
    static MachineCanvas polish(int rgb, int h) {
        MachineCanvas c = new MachineCanvas(64, Math.max(1, h));
        for (int x = 0; x < 64; x++) {
            // the front is x 32: a broad light left of it, a thin white glint, a shadow to the right
            int d = x - 32;
            int p = d >= -13 && d < -9 ? MachineColors.light(rgb, 3) : d >= -17 && d < -3 ? MachineColors.light(rgb, 1)
                    : d >= 7 && d < 15 ? MachineColors.dark(rgb, 1) : d >= 15 && d < 20 ? MachineColors.dark(rgb, 2)
                    : d >= 20 && d < 24 ? MachineColors.light(rgb, 1) : d < -24 || d > 28 ? MachineColors.dark(rgb, 1)
                    : rgb;
            for (int y = 0; y < c.h; y++) {
                c.dot(x, y, p);
            }
        }
        return c;
    }

    // ---- writing it out ----------------------------------------------------------------------------------------------

    int size() {
        return boxes.size();
    }

    /** A part of a sheet: which sheet, and its top left corner there. */
    private record Spot(int sheet, int x, int y) {
    }

    private static final class Sheet {
        final MachineCanvas c = new MachineCanvas(SHEET, SHEET);
        final boolean cut;
        final List<int[]> shelves = new ArrayList<>(); // y, height, how far it is filled

        Sheet(boolean cut) {
            this.cut = cut;
        }

        /** A place for w x h pixels, or null. */
        int[] room(int w, int h) {
            int below = 0;
            for (int[] s : shelves) {
                if (h <= s[1] && s[2] + w <= SHEET) {
                    int[] at = {s[2], s[0]};
                    s[2] += w;
                    return at;
                }
                below = s[0] + s[1];
            }
            if (below + h > SHEET) {
                return null;
            }
            shelves.add(new int[]{below, h, w});
            return new int[]{0, below};
        }
    }

    private String json;
    private Map<String, byte[]> pictures;

    private static String key(MachineCanvas c) {
        return c.w + "x" + Arrays.hashCode(c.px) + ":" + Arrays.stream(c.px).asLongStream().sum();
    }

    private void write() {
        if (json != null) {
            return;
        }
        // every different picture once, the tallest first, so the shelves fill well; cut-outs on sheets of their own
        Map<String, MachineCanvas> all = new LinkedHashMap<>();
        for (Box b : boxes) {
            for (Face f : b.faces.values()) {
                if (f.c != null) {
                    all.putIfAbsent(key(f.c), f.c);
                }
            }
        }
        List<Map.Entry<String, MachineCanvas>> order = new ArrayList<>(all.entrySet());
        order.sort((a, b) -> a.getValue().h != b.getValue().h ? b.getValue().h - a.getValue().h
                : b.getValue().w - a.getValue().w);
        List<Sheet> sheets = new ArrayList<>();
        Map<String, Spot> spots = new HashMap<>();
        for (Map.Entry<String, MachineCanvas> e : order) {
            MachineCanvas c = e.getValue();
            boolean cut = c.cutOut();
            // a pixel of itself round it where there is room, so nothing of its neighbour shows in the small far-away
            // versions of the sheet
            int mx = c.w + 2 <= SHEET ? 1 : 0;
            int my = c.h + 2 <= SHEET ? 1 : 0;
            int w = c.w + 2 * mx;
            int h = c.h + 2 * my;
            int[] at = null;
            int n = 0;
            for (; n < sheets.size() && at == null; n++) {
                at = sheets.get(n).cut == cut ? sheets.get(n).room(w, h) : null;
            }
            if (at == null) {
                sheets.add(new Sheet(cut));
                n = sheets.size();
                at = sheets.get(n - 1).room(w, h);
            }
            MachineCanvas on = sheets.get(n - 1).c;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    on.px[(at[1] + y) * SHEET + at[0] + x] = c.px[Math.clamp(y - my, 0, c.h - 1) * c.w
                            + Math.clamp(x - mx, 0, c.w - 1)];
                }
            }
            spots.put(e.getKey(), new Spot(n - 1, at[0] + mx, at[1] + my));
        }
        Map<String, byte[]> png = new LinkedHashMap<>();
        StringBuilder tex = new StringBuilder();
        for (int n = 0; n < sheets.size(); n++) {
            Sheet s = sheets.get(n);
            if (!s.cut) { // no clear pixels: they would eat holes into the small far-away versions
                for (int i = 0; i < s.c.px.length; i++) {
                    if (s.c.px[i] == 0) {
                        s.c.px[i] = i % SHEET > 0 ? s.c.px[i - 1] : i >= SHEET ? s.c.px[i - SHEET] : 0xFF000000;
                    }
                }
            }
            String id = MachineArt.DIR + name + "_" + n;
            png.put("assets/" + ClubModels.NS + "/textures/" + id + ".png", DressArt.png(s.c.px, SHEET, SHEET));
            tex.append(",\"").append(n).append("\":\"").append(ClubModels.NS).append(':').append(id).append('"');
        }
        Map<String, String> vanilla = new LinkedHashMap<>();
        StringBuilder els = new StringBuilder();
        for (Box b : boxes) {
            if (!b.faces.isEmpty()) {
                els.append(els.isEmpty() ? "" : ",\n").append(element(b, spots, vanilla));
            }
        }
        vanilla.forEach((id, k) -> tex.append(",\"").append(k).append("\":\"").append(id).append('"'));
        String particle = sheets.isEmpty() ? vanilla.keySet().iterator().next()
                : ClubModels.NS + ":" + MachineArt.DIR + name + "_0";
        json = "{\"textures\":{\"particle\":\"" + particle + "\"" + tex + "},\"elements\":[\n" + els + "\n]}\n";
        pictures = png;
    }

    private static String element(Box b, Map<String, Spot> spots, Map<String, String> vanilla) {
        // the viewer's left is the model's east: x is written the other way round
        StringBuilder s = new StringBuilder("{\"from\":[" + n(16 - b.x1) + "," + n(b.y0) + "," + n(b.z0) + "],\"to\":["
                + n(16 - b.x0) + "," + n(b.y1) + "," + n(b.z1) + "]");
        if (b.turn != null) {
            s.append(",\"rotation\":{\"origin\":[").append(n(16 - b.turn.x)).append(',').append(n(b.turn.y)).append(',')
                    .append(n(b.turn.z)).append("],\"axis\":\"").append(b.turn.axis).append("\",\"angle\":")
                    .append(n(b.turn.angle)).append('}');
        }
        if (b.glow > 0) {
            s.append(",\"light_emission\":").append(b.glow);
        }
        s.append(",\"faces\":{");
        boolean first = true;
        for (Map.Entry<Side, Face> e : b.faces.entrySet()) {
            Face f = e.getValue();
            double u0 = f.u0;
            double v0 = f.v0;
            double u1 = f.u1;
            double v1 = f.v1;
            String texture;
            if (f.vanilla != null) {
                texture = vanilla.computeIfAbsent(f.vanilla, k -> "v" + vanilla.size());
            } else {
                Spot at = spots.get(key(f.c));
                double k = 16.0 / SHEET;
                u0 = (u0 + at.x) * k;
                u1 = (u1 + at.x) * k;
                v0 = (v0 + at.y) * k;
                v1 = (v1 + at.y) * k;
                texture = String.valueOf(at.sheet);
            }
            if (e.getKey() == Side.TOP) { // the client's top picture has its upper edge at the front: turned half round
                double u = u0;
                double v = v0;
                u0 = u1;
                v0 = v1;
                u1 = u;
                v1 = v;
            }
            s.append(first ? "" : ",").append('"').append(e.getKey().json).append("\":{\"uv\":[").append(n(u0)).append(',')
                    .append(n(v0)).append(',').append(n(u1)).append(',').append(n(v1)).append("],\"texture\":\"#")
                    .append(texture).append("\"}");
            first = false;
        }
        return s.append("}}").toString();
    }

    private static String n(double v) {
        double r = Math.round(v * 10000) / 10000.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    /** The box model's JSON. */
    String json() {
        write();
        return json;
    }

    /** Its sheets as PNGs, by pack path. */
    Map<String, byte[]> pictures() {
        write();
        return pictures;
    }
}
