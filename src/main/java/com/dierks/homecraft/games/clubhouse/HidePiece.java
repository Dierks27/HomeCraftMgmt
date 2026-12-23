package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HidePlace.Cover;
import com.dierks.homecraft.games.clubhouse.HidePlace.Fun;
import com.dierks.homecraft.games.clubhouse.HidePlace.Side;

import java.util.ArrayList;
import java.util.List;

/**
 * The words the hiding places are written in ({@link HideFurniture}): one piece of furniture with a place in it. Every
 * number is an offset from the box's corner, every colour {@code 0xAARRGGBB}.
 *
 * <ul>
 *   <li>{@link #shell}: a closed picture that fills the place's air, one block drawn as big as it. The game draws only
 *   its outside, so somebody in it sees out.</li>
 *   <li>{@link #panel}: a flat patch of colour on the shell, seen from outside alone.</li>
 *   <li>{@link #trim}: a real-looking part round it (a rail, a roof, a wheel), seen from both sides.</li>
 *   <li>{@link #set}: a block of the house changed for it.</li>
 * </ul>
 */
final class HidePiece {

    /** A block of the house that is changed ({@link ClubhousePlanner#AIR}: taken away). */
    record Edit(int i, int j, int k, String block) {
    }

    /** How far each layer of colour stands off the one under it. */
    private static final double LAYER = 0.004;

    final String key;
    private final String name;
    private final HideRoom room;
    private final SkillLevel level;
    private final List<int[]> cells = new ArrayList<>();
    private int[] out;
    private Fun play = Fun.SWISH;
    final List<Edit> edits = new ArrayList<>();
    final List<ClubhousePlanner.Prop> props = new ArrayList<>();
    private final List<List<double[]>> covers = new ArrayList<>();
    private final List<Side> opens = new ArrayList<>();
    private double[] last;
    private int layer;
    private boolean bright;
    private boolean low;
    private int n;

    HidePiece(String key, String name, HideRoom room, SkillLevel level) {
        this.key = key;
        this.name = name;
        this.room = room;
        this.level = level;
    }

    /** It is a hole one block high, for somebody small alone. */
    HidePiece low() {
        low = true;
        return this;
    }

    HidePlace place() {
        List<Cover> all = new ArrayList<>();
        for (int c = 0; c < covers.size(); c++) {
            all.add(new Cover(covers.get(c), opens.get(c)));
        }
        return new HidePlace(key, name, room, level, cells, out, all, play, low);
    }

    // ---- the place -----------------------------------------------------------------------------------------------

    /** Blocks somebody hides in, the best first: x, y, z, x, y, z... */
    HidePiece in(int... xyz) {
        for (int m = 0; m < xyz.length; m += 3) {
            cells.add(new int[]{xyz[m], xyz[m + 1], xyz[m + 2]});
        }
        return this;
    }

    /** The block one steps out to. */
    HidePiece out(int x, int y, int z) {
        out = new int[]{x, y, z};
        return this;
    }

    HidePiece plays(Fun fun) {
        play = fun;
        return this;
    }

    HidePiece set(int i, int j, int k, String block) {
        edits.add(new Edit(i, j, k, block));
        return this;
    }

    /** The place's air, two high, where the house had whole blocks. */
    HidePiece dig(int i0, int i1, int k0, int k1) {
        for (int i = i0; i <= i1; i++) {
            for (int k = k0; k <= k1; k++) {
                set(i, 1, k, ClubhousePlanner.AIR);
                set(i, 2, k, ClubhousePlanner.AIR);
            }
        }
        return this;
    }

    // ---- its look -------------------------------------------------------------------------------------------------

    /** A new cover: the picture {@code block} fills this box, and gathers at {@code open} when somebody opens it. */
    HidePiece shell(Side open, String block, double x0, double y0, double z0, double x1, double y1, double z1) {
        covers.add(new ArrayList<>());
        opens.add(open);
        for (double x = Math.floor(x0 + 0.3); x < x1 - 0.3; x++) { // what a tap finds: one a block, in front of nothing else
            for (double z = Math.floor(z0 + 0.3); z < z1 - 0.3; z++) {
                float w = (float) Math.min(1, Math.min(Math.max(x1 - x0, 0.6), Math.max(z1 - z0, 0.6)));
                props.add(new ClubhousePlanner.Prop(HidePlace.PREFIX + key + ".tap" + (covers.size() - 1) + "." + n++,
                        "INTERACTION", false, x + 0.5, y0, z + 0.5, 0f, w, (float) (Math.min(y1, y0 + 2.4) - y0), w, "tap"));
            }
        }
        return more(block, x0, y0, z0, x1, y1, z1);
    }

    /**
     * A new cover that is only a thin skin over the front of a hole in a wall: no block is drawn in it, the patches that
     * follow on it are seen from the room alone, and whoever is in the hole looks out.
     */
    HidePiece skin(Side open, double x0, double y0, double z0, double x1, double y1, double z1) {
        return skin(x1 - x0 < z1 - z0 ? Side.EAST : Side.SOUTH, open, x0, y0, z0, x1, y1, z1);
    }

    /** The same on a wall that looks {@code face} into the room: what a tap finds reaches into the hole, never out of the wall. */
    HidePiece skin(Side face, Side open, double x0, double y0, double z0, double x1, double y1, double z1) {
        covers.add(new ArrayList<>());
        opens.add(open);
        double[] b = {x0, y0, z0, x1, y1, z1};
        covers.getLast().add(b);
        last = b;
        layer = 0;
        boolean wall = x1 - x0 < z1 - z0;
        for (double a = wall ? z0 : x0; a < (wall ? z1 : x1) - 0.3; a++) {
            props.add(new ClubhousePlanner.Prop(HidePlace.PREFIX + key + ".tap" + (covers.size() - 1) + "." + n++, "INTERACTION",
                    false, wall ? (x0 + x1) / 2 - 0.3 * face.dx : a + 0.5, y0, wall ? a + 0.5 : (z0 + z1) / 2 - 0.3 * face.dz, 0f, 0.9f,
                    (float) (y1 - y0), 0.9f, "tap"));
        }
        return this;
    }

    /** Another box of the same cover (its parts all hold whoever stands in it, so none is seen from inside). */
    HidePiece more(String block, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[] b = {x0, y0, z0, x1, y1, z1};
        covers.getLast().add(b);
        last = b;
        layer = 0;
        moving(block, x0, y0, z0, x1, y1, z1);
        return this;
    }

    /** A round thing standing at (x, z): two boxes crossed. */
    HidePiece round(Side open, String block, double x, double z, double r, double y0, double y1) {
        double s = r * 0.72;
        shell(open, block, x - r, y0, z - s, x + r, y1, z + s);
        return more(block, x - s, y0, z - r, x + s, y1, z + r);
    }

    private void moving(String block, double x0, double y0, double z0, double x1, double y1, double z1) {
        props.add(new ClubhousePlanner.Prop(cover(), block, true, x0, y0, z0, 0f, (float) (x1 - x0), (float) (y1 - y0),
                (float) (z1 - z0), bright ? "block+lit" : "block"));
    }

    /** What is drawn from here on shines by itself, day and night. */
    HidePiece lit() {
        bright = true;
        return this;
    }

    private String cover() {
        return HidePlace.PREFIX + key + ".c" + (covers.size() - 1) + "." + n++;
    }

    private String fixed() {
        return HidePlace.PREFIX + key + ".t." + n++;
    }

    /** The next patches go on this box (one of its own, or part of one): nothing is drawn yet. */
    HidePiece on(double x0, double y0, double z0, double x1, double y1, double z1) {
        last = new double[]{x0, y0, z0, x1, y1, z1};
        layer = 0;
        return this;
    }

    /** The next patches lie over the ones before. */
    HidePiece over() {
        layer++;
        return this;
    }

    /**
     * A patch of colour on side {@code s} of the last box: from {@code a0} to {@code a1} along it (x on a north or south
     * side, z on a west or east one) and from {@code b0} to {@code b1} up.
     */
    HidePiece panel(Side s, double a0, double a1, double b0, double b1, int argb) {
        double off = LAYER * (layer + 1);
        double mid = (a0 + a1) / 2;
        double x = s.dx == 0 ? mid : (s.dx < 0 ? last[0] : last[3]) + s.dx * off;
        double z = s.dz == 0 ? mid : (s.dz < 0 ? last[2] : last[5]) + s.dz * off;
        props.add(new ClubhousePlanner.Prop(cover(), String.format("#%08X", argb), false, x, b0, z, s.yaw,
                (float) (a1 - a0), (float) (b1 - b0), 1f, "panel"));
        return this;
    }

    /** A patch on side {@code s} of a block of the house whose face there is at {@code face}: it never moves. */
    HidePiece panel0(Side s, double face, double a0, double a1, double b0, double b1, int argb) {
        double mid = (a0 + a1) / 2;
        double x = s.dx == 0 ? mid : face + s.dx * LAYER;
        double z = s.dz == 0 ? mid : face + s.dz * LAYER;
        props.add(new ClubhousePlanner.Prop(fixed(), String.format("#%08X", argb), false, x, b0, z, s.yaw, (float) (a1 - a0),
                (float) (b1 - b0), 1f, "panel"));
        return this;
    }

    /** The same patch on more than one side of the last box, measured from its middle. */
    HidePiece mid(String sides, double a0, double a1, double b0, double b1, int argb) {
        for (Side s : sides(sides)) {
            double m = s.dx == 0 ? (last[0] + last[3]) / 2 : (last[2] + last[5]) / 2;
            panel(s, m + a0, m + a1, b0, b1, argb);
        }
        return this;
    }

    /** A band all the way along the named sides ("NSWE") of the cover, on whichever of its boxes comes out furthest there. */
    HidePiece band(String sides, double b0, double b1, int argb) {
        double[] was = last;
        for (double[] box : covers.getLast()) {
            last = box;
            for (Side s : sides(sides)) {
                if (outermost(box, s, b0, b1)) {
                    panel(s, s.dx == 0 ? box[0] : box[2], s.dx == 0 ? box[3] : box[5], b0, b1, argb);
                }
            }
        }
        last = was;
        return this;
    }

    private boolean outermost(double[] box, Side s, double b0, double b1) {
        double mid = (b0 + b1) / 2;
        if (mid < box[1] || mid > box[4]) {
            return false;
        }
        for (double[] o : covers.getLast()) {
            boolean further = s.dx < 0 ? o[0] < box[0] : s.dx > 0 ? o[3] > box[3] : s.dz < 0 ? o[2] < box[2] : o[5] > box[5];
            if (further && mid >= o[1] && mid <= o[4]) {
                return false;
            }
        }
        return true;
    }

    /** A hanging cloth's folds on the named sides of the last box: dark and plain by turns, {@code wide} each. */
    HidePiece folds(String sides, double wide) {
        for (Side s : sides(sides)) {
            double a0 = s.dx == 0 ? last[0] : last[2];
            double a1 = s.dx == 0 ? last[3] : last[5];
            int count = Math.max(1, (int) Math.round((a1 - a0) / (2 * wide)));
            double w = (a1 - a0) / count;
            for (int m = 0; m < count; m++) {
                panel(s, a0 + (m + 0.1) * w, a0 + (m + 0.5) * w, last[1], last[4], 0x3E000000);
            }
        }
        return this;
    }

    /** Upright stripes of colour on the named sides of the last box, a gap as wide between them. */
    HidePiece stripes(String sides, double wide, int argb) {
        for (Side s : sides(sides)) {
            double a0 = s.dx == 0 ? last[0] : last[2];
            double a1 = s.dx == 0 ? last[3] : last[5];
            int count = Math.max(1, (int) Math.round((a1 - a0) / (2 * wide)));
            double w = (a1 - a0) / count;
            for (int m = 0; m < count; m++) {
                panel(s, a0 + m * w, a0 + (m + 0.5) * w, last[1], last[4], argb);
            }
        }
        return this;
    }

    /** A picture in little squares ({@code art}: the top row first, {@code '.'} nothing) with its middle at (mid, up). */
    HidePiece art(Side s, double mid, double up, double dot, String[] art, java.util.Map<Character, Integer> ink) {
        for (int r = 0; r < art.length; r++) {
            int c = 0;
            while (c < art[r].length()) {
                char p = art[r].charAt(c);
                int c1 = c;
                while (c1 < art[r].length() && art[r].charAt(c1) == p) {
                    c1++;
                }
                if (p != '.') { // squares side by side in one colour are one patch
                    double b = up + (art.length / 2.0 - r) * dot;
                    double half = art[r].length() / 2.0;
                    boolean turned = s == Side.NORTH || s == Side.EAST; // its left as one stands before it
                    double a = turned ? mid + (half - c1) * dot : mid + (c - half) * dot;
                    panel(s, a, a + (c1 - c) * dot, b - dot, b, ink.get(p));
                }
                c = c1;
            }
        }
        return this;
    }

    /** The same picture on a block of the house whose face there is at {@code face}: it never moves. */
    HidePiece art0(Side s, double face, double mid, double up, double dot, String[] art, java.util.Map<Character, Integer> ink) {
        for (int r = 0; r < art.length; r++) {
            for (int c = 0; c < art[r].length(); c++) {
                int c1 = c;
                while (c1 < art[r].length() && art[r].charAt(c1) == art[r].charAt(c)) {
                    c1++;
                }
                if (art[r].charAt(c) != '.') {
                    double b = up + (art.length / 2.0 - r) * dot;
                    double half = art[r].length() / 2.0;
                    boolean turned = s == Side.NORTH || s == Side.EAST;
                    double a = turned ? mid + (half - c1) * dot : mid + (c - half) * dot;
                    panel0(s, face, a, a + (c1 - c) * dot, b - dot, b, ink.get(art[r].charAt(c)));
                }
                c = c1 - 1;
            }
        }
        return this;
    }

    /** A part of it that stays where it is, whoever opens it. */
    HidePiece trim(String block, double x0, double y0, double z0, double x1, double y1, double z1) {
        props.add(new ClubhousePlanner.Prop(fixed(), block, true, x0, y0, z0, 0f, (float) (x1 - x0), (float) (y1 - y0),
                (float) (z1 - z0), "block"));
        return this;
    }

    /** A part standing at (x, y, z) by its middle, turned {@code yaw}. */
    HidePiece turned(String block, double x, double y, double z, double w, double h, double l, double yaw) {
        props.add(new ClubhousePlanner.Prop(fixed(), block, true, x, y, z, (float) yaw, (float) w, (float) h, (float) l,
                bright ? "turn+lit" : "turn"));
        return this;
    }

    /** A square turned on its corner with its middle at (x, y, z), facing {@code yaw}. */
    HidePiece diamond(String block, double x, double y, double z, double size, double thick, double yaw) {
        props.add(new ClubhousePlanner.Prop(fixed(), block, true, x, y, z, (float) yaw, (float) size, (float) size,
                (float) thick, "diamond"));
        return this;
    }

    /** A bar that turns slowly about its middle at (x, y, z) on a wall that faces {@code yaw}, starting at {@code from}. */
    HidePiece sail(String block, double x, double y, double z, double w, double h, double thick, double yaw) {
        props.add(new ClubhousePlanner.Prop(fixed(), block, true, x, y, z, (float) yaw, (float) w, (float) h,
                (float) thick, "sail"));
        return this;
    }

    HidePiece item(String what, double x, double y, double z, double yaw, double size, String look) {
        props.add(ClubhousePlanner.Prop.item(fixed(), what, x, y, z, (float) yaw, (float) size, look));
        return this;
    }

    /** Leaves over the named sides of the last box, in the leaf's own size; from inside they are seen, and through. */
    HidePiece leafy(String sides, String block) {
        for (Side s : sides(sides)) {
            double a0 = s.dx == 0 ? last[0] : last[2];
            double a1 = s.dx == 0 ? last[3] : last[5];
            for (double y = last[1]; y < last[4] - 0.05; y++) {
                for (double a = a0; a < a1 - 0.05; a++) {
                    double h = Math.min(1, last[4] - y);
                    double at = s.dx == 0 ? s.dz < 0 ? last[2] - 0.06 : last[5] + 0.01 : s.dx < 0 ? last[0] - 0.06
                            : last[3] + 0.01;
                    if (s.dx == 0) {
                        moving(block, a, y, at, a + 1, y + h, at + 0.05);
                    } else {
                        moving(block, at, y, a, at + 0.05, y + h, a + 1);
                    }
                }
            }
        }
        return this;
    }

    /** A bunch of blossom in its own size with its corner at (x, y, z). */
    HidePiece blossom(double x, double y, double z, double size) {
        return trim(GrandHall.BLOSSOM, x, y, z, x + size, y + size, z + size);
    }

    /** The ball pit's balls heaped over the last box, on the two sides that look into the pit and on top. */
    HidePiece heap() {
        String[] balls = ClubhousePlanner.BALLS;
        int m = 0;
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                double up = 1.24 + r * 0.42;
                double side = 0.04 * (3 - r);
                ball(balls[m++ % balls.length], 3.18 + c * 0.34 + (r % 2) * 0.1, up, 54.94 - side + r * 0.04);
                ball(balls[m++ % balls.length], 4.0 + side - r * 0.04, up, 55.18 + c * 0.32 + (r % 2) * 0.08);
            }
        }
        for (int c = 0; c < 5; c++) {
            ball(balls[(m + 2 * c) % balls.length], 3.25 + 0.3 * (c % 3), 2.76, 55.3 + 0.36 * (c / 3));
        }
        return this;
    }

    private void ball(String what, double x, double y, double z) {
        ball(what, x, y, z, 0.5);
    }

    /** One of the ball pit's balls on the cover, with its middle at (x, y, z). */
    HidePiece ball(String what, double x, double y, double z, double size) {
        props.add(ClubhousePlanner.Prop.item(cover(), what, x, y, z, 0f, (float) size, "ball"));
        return this;
    }

    private static List<Side> sides(String s) {
        List<Side> out = new ArrayList<>();
        for (char c : s.toCharArray()) {
            out.add(c == 'N' ? Side.NORTH : c == 'S' ? Side.SOUTH : c == 'W' ? Side.WEST : Side.EAST);
        }
        return out;
    }
}
