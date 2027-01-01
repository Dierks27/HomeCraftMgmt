package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * What stands out of a person: hair, a beard, a hat, a round belly, a sack, a thimble. A model of boxes, each turned as it
 * likes, in painted stuffs; all of one model on one {@value #SHEET} x {@value #SHEET} sheet.
 *
 * <p><b>Measures.</b> The player model's own pixels, whatever the thing is worn on ({@link On}): {@code x} to the person's own
 * right, {@code y} up, {@code z} to their back, so their face looks to {@code -z}.
 * <ul>
 *   <li>{@link On#HEAD}: (0, 0, 0) is the middle of the neck, the head is -4..4, 0..8, -4..4. It turns and nods with the
 *   head, being the item on it. It may reach 24 pixels from the head's middle.</li>
 *   <li>{@link On#BODY}: (0, 0, 0) is the ground between the feet; the legs are 0..12 high, the body 12..24. An item display
 *   that rides on the figure draws it, turned as the body is ({@code people.PeopleLooks}). From 16 below to 32 above.</li>
 *   <li>{@link On#WAIST}: (0, 0, 0) is the middle of the waist, 14 pixels over the ground: what goes with a skirt CraftBridge
 *   Client draws ({@link SkirtArt}).</li>
 *   <li>{@link On#HAND}: (0, 0, 0) is the end of the hand, the arm goes up from there; the item held in that hand.</li>
 *   <li>{@link On#ARM}: the same place, for what is round the arm itself, a sleeve and the hand in it: it swings with the arm, and
 *   has full light from every side. The arm goes to 12.</li>
 *   <li>{@link On#LIMB}: a part of an emote's figure ({@link EmoteArt}), in whatever measures it is told its joint's place in
 *   ({@link #joint}).</li>
 * </ul>
 *
 * <p><b>Stuffs.</b> {@link #stuff} paints one of sixteen tiles, 32 dots square (16 pixels): two dots to a pixel, as on the
 * skins. A face takes its part of the tile from where it is in the model, so strands and folds go on from box to box.
 */
final class Sculpt {

    /** Where it is worn. */
    enum On { HEAD, BODY, WAIST, HAND, ARM, LIMB }

    static final int SHEET = 128;
    private static final int TILE = 32;
    /** Dots to a pixel. */
    private static final int K = 2;

    /** What a tile's dot is: (x, y) in dots. */
    @FunctionalInterface
    interface Dots {
        int at(int x, int y);
    }

    /**
     * One box: its corners, the turn (degrees about x, then y, then z) about a point, its stuff, and that of its top and bottom;
     * {@code sides}, {@code under}: whether its narrow sides are drawn ({@link #seamless}), and what looks down. With
     * {@code at} it has no edges, only a front and, {@code under}, its inside: that part (from, to, in dots) of the painted sheet ({@link #shell}).
     */
    record Box(double x0, double y0, double z0, double x1, double y1, double z1, double rx, double ry, double rz, double px,
               double py, double pz, int stuff, int ends, Light light, boolean sides, boolean under, double[] at) {
        boolean lit() {
            return light != Light.SHADE;
        }
    }

    /**
     * Which side of a box is drawn in its full colour ({@link #LEAN}); each a model of its own in the item, called after the
     * first with {@code tail}. {@code SHADE}: none but its top, as the game does by itself.
     */
    enum Light {
        SHADE(""), FRONT("_lit"), BACK("_lit_back"), RIGHT("_lit_right"), LEFT("_lit_left");

        final String tail;

        Light(String tail) {
            this.tail = tail;
        }

        /** The turn that lays its side up: degrees about x, and about z. */
        double[] over() {
            return switch (this) {
                case SHADE -> new double[]{0, 0};
                case FRONT -> new double[]{LEAN, 0};
                case BACK -> new double[]{-LEAN, 0};
                case RIGHT -> new double[]{0, LEAN};
                case LEFT -> new double[]{0, -LEAN};
            };
        }
    }

    /**
     * Some boxes of a model that is held any way up, in a model of their own: all laid over by the same turn, which the item takes back.
     *
     * @param by degrees about x, y and z, two of them 0
     */
    record Lay(String tail, double[] by, java.util.function.Predicate<Box> of) {
    }

    /**
     * The lit parts of an emote figure's arm ({@link On#LIMB}). {@link #LEAN} takes a side for its top, and that is light only while the arm
     * hangs: here each side may be taken for its end instead, or for what is further round to one side.
     */
    List<Lay> lays(EmoteArt.Toward to) {
        List<Lay> out = new ArrayList<>();
        if (to == EmoteArt.Toward.TOP || to == EmoteArt.Toward.END) {
            for (Light l : lights()) {
                double k = to == EmoteArt.Toward.TOP ? 1 : -RAISED / LEAN;
                out.add(new Lay(l.tail, new double[]{l.over()[0] * k, 0, l.over()[1] * k}, b -> b.light == l && !(to == EmoteArt.Toward.END && steep(b))));
            }
            return out;
        }
        for (int i = 0; i < 3; i++) { // a shell's sides are 30 degrees apart: each is turned to just before the corner between two of the six directions
            int g = 30 * i;
            out.add(new Lay("_lit" + g, new double[]{0, to == EmoteArt.Toward.LEFT ? g - ROUND : g + ROUND, 0},
                    b -> b.lit() && Math.floorMod(Math.round(looks(b)), 90) == g));
        }
        return out;
    }

    /** What isn't in any of them: its tops, and what looks up too much to be taken for its end. */
    Lay rest(EmoteArt.Toward to) {
        return new Lay("", new double[3], b -> !b.lit() || to == EmoteArt.Toward.END && steep(b));
    }

    private static boolean steep(Box b) {
        return -turns(b.rx, b.ry, b.rz)[5] > 0.12;
    }

    /** Which way a box looks: degrees round the person, 0 before them, 90 to their right. */
    private static double looks(Box b) {
        double[] m = turns(b.rx, b.ry, b.rz);
        return Math.toDegrees(Math.atan2(-m[2], m[8]));
    }

    /**
     * How far the {@link #lit} part of a model is laid over (degrees about x). The game lights a side of an item by the one of
     * the six directions it looks to most: a front, however it is turned, is drawn at half to three quarters of its colour. So
     * the lit part's boxes lie on their back by a little more than half a right angle, where their fronts count as tops, and
     * the head's display stands them up again: their fronts are drawn in their full colour whichever way the head looks. The
     * same for what looks back or to a side ({@link Light}), laid over the other way.
     */
    static final double LEAN = 46;
    /** The same the other way round; a little further, for a sleeve gets wider downwards and looks up already. Less than 7 degrees of that are taken for its side. */
    static final double RAISED = 52;
    /** And how far round to one side. */
    private static final double ROUND = 43;

    /** How far an item in a hand is turned so that it stands as the arm does. */
    static final double HELD = 90;
    /**
     * Somebody who holds something has that arm a little before them (degrees). The lit part of what is in a hand is turned by
     * as much the other way, about the hand: whatever the arm does, it hangs straight down, or stands upright.
     */
    static final double HANGS = -18;
    /** How much higher it is for that (and a little further back): what is in the fist would go below it with the turn. */
    private static final double GRIP = 0.9;

    final On on;
    private final Tex sheet = new Tex(SHEET, SHEET);
    private int stuffs;
    private final List<Box> boxes = new ArrayList<>();
    /** The stuffs that are as bright in a room as by day, and how bright (0 to 15). */
    private final Map<Integer, Integer> bright = new HashMap<>();
    /** The closed eyes, and the ticks from one blink to the next; none when null. */
    private int[] lids;
    private int[] blinks = {};
    /** The face that lies on the head's front, in full light; none when null. */
    private int[] face;
    private Light light = Light.SHADE;
    private boolean seamless;
    /** What is added now goes on in a next piece below: it has no underside, which would be a dark line. */
    private boolean joined;
    /** The stuff of the tops and bottoms of what is added now, or -1: the same as its sides. */
    private int ends = -1;
    /** The lids are drawn in the head's own light, for a face that is only on the skin. */
    private boolean plainLids;

    /** The turn everything added now gets, about a point: a whole lock, a hat's tip. */
    private double[] turn = {0, 0, 0, 0, 0, 0};

    /** {@link On#LIMB}: where the joint it turns about is. */
    private double jointX;
    private double jointY;

    Sculpt(On on) {
        this.on = on;
    }

    /** A part of an emote's figure turns about this place, and is drawn from there. */
    Sculpt joint(double x, double y) {
        jointX = x;
        jointY = y;
        return this;
    }

    // ---- stuffs ----------------------------------------------------------------------------------------------------------

    /** A new stuff, painted dot by dot; its number. */
    int stuff(Dots dots) {
        if (stuffs == 16) {
            throw new IllegalStateException("sixteen stuffs at most");
        }
        int n = stuffs++;
        for (int y = 0; y < TILE; y++) {
            for (int x = 0; x < TILE; x++) {
                sheet.set(n % 4 * TILE + x, n / 4 * TILE + y, dots.at(x, y));
            }
        }
        return n;
    }

    /**
     * {@code stuff} is never darker than in this much light (0 to 15), and is still shaded by its shape: white fur and hair, which
     * are grey in a room otherwise. Only for who stands in rooms: outside by night it would glow.
     */
    int bright(int stuff, int light) {
        bright.put(stuff, light);
        return stuff;
    }

    /** One colour with a hardly seen grain. */
    int plain(int rgb) {
        return stuff((x, y) -> shade(rgb, 1 + (speck(x, y, 3) % 5 - 2) * 0.012));
    }

    /** Hair or a beard: strands of light and dark that fall down it. */
    int hair(int rgb, double contrast, int salt) {
        return stuff((x, y) -> {
            int n = speck(x, (y + speck(x, 0, salt) % 11) / 11, salt) % 7;
            int m = speck(x / 2, y / 5, salt + 9) % 5;
            return shade(rgb, 1 + (n - 3.4) * 0.05 * contrast + (m - 2) * 0.02 * contrast);
        });
    }

    /** Fur: curls. */
    int fur(int rgb, int salt) {
        return stuff((x, y) -> {
            int n = speck(x, y, salt) % 9;
            int m = speck((x + y / 2) / 2, y / 2, salt + 4) % 4;
            return shade(rgb, (n < 2 ? 0.93 : 1) - (m == 0 ? 0.09 : m == 1 ? 0.03 : 0));
        });
    }

    /** Curls, like a sheep's or a big soft beard's: round locks one over the other, lit from above. */
    int curls(int rgb, double contrast, int salt) {
        return stuff((x, y) -> {
            int row = y / 6;
            double dx = Math.floorMod(x + row % 2 * 4, 8) - 3.5;
            double dy = y % 6 - 1.0;
            double r = Math.hypot(dx, dy * 0.95);
            double f = r > 4.2 ? -0.16 : r > 3.2 ? -0.07 : dy < 1.5 ? 0.02 : Math.abs(dx) < 1.2 ? -0.03 : 0;
            return shade(rgb, 1 + contrast * (f + (speck(x, y, salt) % 5 - 2) * 0.008));
        });
    }

    /** Heavy cloth: soft folds and a nap. */
    int cloth(int rgb, int salt) {
        return stuff((x, y) -> shade(rgb, 1 + 0.06 * Math.sin(x * Math.PI / 8 + 0.7 * Math.sin(y * 0.2 + salt))
                + (speck(x, y, salt) % 7 - 3) * 0.013));
    }

    /** Metal: a light that runs across it. */
    int metal(int rgb) {
        return stuff((x, y) -> {
            int d = (x + y) % 8;
            return shade(rgb, d == 0 ? 1.55 : d == 1 ? 1.3 : d < 5 ? 1 : 0.84);
        });
    }

    // ---- boxes -----------------------------------------------------------------------------------------------------------

    /**
     * Turn everything added from now on by these degrees about a point, about x, then y, then z: x above 0 leans what is over
     * the point to the back, y above 0 turns its front to the person's left, z above 0 leans what is over it to their left.
     */
    Sculpt turned(double rx, double ry, double rz, double px, double py, double pz) {
        turn = new double[]{rx, ry, rz, px, py, pz};
        return this;
    }

    Sculpt straight() {
        return turned(0, 0, 0, 0, 0, 0);
    }

    /** On the head, at the waist or in the hand: what is added from now on is in full light from the front ({@link #LEAN}), or not any more. */
    Sculpt lit(boolean on) {
        if (on && this.on == On.BODY) {
            throw new IllegalStateException("what rides on the body has nothing that stands it up again");
        }
        light = on ? Light.FRONT : Light.SHADE;
        return this;
    }

    /**
     * On the head, at the waist or round an arm: what is added from now on and looks {@code to} there (degrees round the person, 0 before them, 90 to their
     * right) is in full light from there, behind and at the sides too.
     *
     * @return where it is to look, as near to {@code to} as the light goes: a side reaches {@value #REACH} degrees to both sides
     */
    double lit(double to) {
        if (on == On.BODY || on == On.HAND) {
            throw new IllegalStateException("only the head's and an arm's display and the waist's item can stand it up again");
        }
        int quarter = Math.floorMod((int) Math.round(to / 90), 4);
        light = new Light[]{Light.FRONT, Light.RIGHT, Light.BACK, Light.LEFT}[quarter];
        double off = Math.IEEEremainder(to - quarter * 90, 360);
        return quarter * 90 + Math.max(-REACH, Math.min(REACH, off));
    }

    /**
     * What is added now has no narrow sides, or has them again. In full light a side is a dark line down the edge; where the next
     * piece lies right behind, as in the folds of a skirt, that is seen instead.
     */
    Sculpt seamless(boolean on) {
        seamless = on;
        return this;
    }

    private static final double REACH = 33;

    /**
     * Long hair, a piece of it: from place to place (x, y, z and how wide it is there, from the top), one round box from each to
     * the next, all of them looking {@code to} (degrees round the person) in full light. They turn with the way in their own
     * plane and lean back where it goes out; where it goes in they are steps, for a front that looks down is dark.
     *
     * @param d     how thick
     * @param stuff the stuff of each piece, over again from the first when there are more pieces
     */
    Sculpt strand(double to, double d, int[] stuff, double[]... way) {
        double[] keep = turn;
        Light was = light;
        double looks = Math.toRadians(lit(to));
        double[] side = {Math.cos(looks), Math.sin(looks)}; // to the piece's own right, x and z
        double[] out = {Math.sin(looks), -Math.cos(looks)};
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            double across = (b[0] - a[0]) * side[0] + (b[2] - a[2]) * side[1];
            double proud = Math.max(0, (b[0] - a[0]) * out[0] + (b[2] - a[2]) * out[1]);
            double down = a[1] - b[1];
            double high = Math.hypot(down, proud);
            double lean = Math.toDegrees(Math.atan2(proud, down));
            double roll = Math.toDegrees(Math.atan2(across, high));
            double w = (a[3] + b[3]) / 2;
            double len = Math.hypot(across, high);
            double[] ry = turns(0, -Math.toDegrees(looks), 0);
            double[] angles = angles(times(ry, times(turns(lean, 0, 0), turns(0, 0, roll))));
            double x = (a[0] + b[0]) / 2;
            double y = (a[1] + b[1]) / 2;
            double z = (a[2] + b[2]) / 2;
            turn = new double[]{angles[0], angles[1], angles[2], x, y, z};
            int s = stuff[i % stuff.length];
            double up = y + Math.min(0.4, w * 0.25); // round the bend with no gap: over it, where it is light
            joined = i + 2 < way.length;
            box(x - w / 2, y - len * 0.48, z - d / 2, x + w / 2, up + len * 0.48, z + d / 2, s);
            boolean had = seamless;
            seamless = true; // the piece itself is behind its ridge
            box(x - w * 0.31, y - len / 2, z - d / 2 - 0.07, x + w * 0.31, up + len / 2, z + d / 2 + 0.07, s);
            seamless = had;
            joined = false;
        }
        turn = keep;
        light = was;
        return this;
    }

    private static double[] times(double[] a, double[] b) {
        double[] m = new double[9];
        for (int k = 0; k < 9; k++) {
            m[k] = a[k / 3 * 3] * b[k % 3] + a[k / 3 * 3 + 1] * b[3 + k % 3] + a[k / 3 * 3 + 2] * b[6 + k % 3];
        }
        return m;
    }

    /** A box from corner to corner. */
    Sculpt box(double x0, double y0, double z0, double x1, double y1, double z1, int stuff) {
        boxes.add(new Box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1),
                Math.max(z0, z1), turn[0], turn[1], turn[2], turn[3], turn[4], turn[5], stuff, ends < 0 ? stuff : ends, light, !seamless, !joined, null));
        return this;
    }

    /** A box about its middle. */
    Sculpt block(double x, double y, double z, double w, double h, double d, int stuff) {
        return box(x - w / 2, y - h / 2, z - d / 2, x + w / 2, y + h / 2, z + d / 2, stuff);
    }

    /**
     * A lock of hair hanging from a point: {@code w} wide, {@code h} long, {@code d} thick, turned by {@code rx}, {@code ry},
     * {@code rz} about that point (rx above 0 swings its end to the back, rz above 0 to the person's right), getting narrower
     * to its end.
     */
    Sculpt lock(double x, double y, double z, double w, double h, double d, double rx, double ry, double rz, int stuff) {
        double[] keep = turn;
        turn = new double[]{-rx, ry, rz, x, y, z};
        box(x - w / 2, y - h * 0.62, z - d / 2, x + w / 2, y, z + d / 2, stuff);
        box(x - w * 0.36, y - h * 0.86, z - d * 0.38, x + w * 0.36, y - h * 0.6, z + d * 0.38, stuff);
        box(x - w * 0.2, y - h, z - d * 0.25, x + w * 0.2, y - h * 0.84, z + d * 0.25, stuff);
        turn = keep;
        return this;
    }

    /**
     * A strip of cloth {@code w} wide that hangs in one piece through these places, from the top: height and depth, height and
     * depth... A veil, a ribbon.
     */
    Sculpt ribbon(double x, double w, double thick, int stuff, double... yz) {
        double[] keep = turn;
        for (int i = 0; i + 3 < yz.length; i += 2) {
            double dy = yz[i] - yz[i + 2];
            double dz = yz[i + 3] - yz[i + 1];
            double len = Math.hypot(dy, dz);
            turn = new double[]{-Math.toDegrees(Math.atan2(dz, dy)), 0, 0, x, yz[i], yz[i + 1]};
            box(x - w / 2, yz[i] - len - 0.05, yz[i + 1] - thick / 2, x + w / 2, yz[i], yz[i + 1] + thick / 2, stuff);
        }
        turn = keep;
        return this;
    }

    /** Something round from above, between two heights: half as wide as {@code hx}, reaching to z0 and z1, its corners off. */
    Sculpt drum(double y0, double y1, double hx, double z0, double z1, int stuff) {
        double c = Math.min(hx, (z1 - z0) / 2) * 0.32;
        box(-hx, y0, z0 + 2 * c, hx, y1, z1 - 2 * c, stuff);
        box(-hx + c * 0.8, y0 + 0.01, z0 + c * 0.7, hx - c * 0.8, y1 - 0.01, z1 - c * 0.7, stuff);
        box(-hx + 2 * c, y0 + 0.02, z0, hx - 2 * c, y1 - 0.02, z1, stuff);
        return this;
    }

    /**
     * Something really round from above, between two heights: sixteen sides, all of them even, so that a hat's brim or its band
     * is no flight of steps. Its axis is at x and z (0 when not said); it is turned as everything else is ({@link #turned}).
     */
    Sculpt disc(double y0, double y1, double r, int stuff) {
        return disc(0, 0, y0, y1, r, stuff);
    }

    Sculpt disc(double x, double z, double y0, double y1, double r, int stuff) {
        double[] keep = turn;
        double[] t = turns(keep[0], keep[1], keep[2]);
        // the axis' foot, turned about the point; there each of the eight bars is turned about the axis as well
        double[] a = {x - keep[3], y0 - keep[4], z - keep[5]};
        double[] foot = {t[0] * a[0] + t[1] * a[1] + t[2] * a[2] + keep[3], t[3] * a[0] + t[4] * a[1] + t[5] * a[2] + keep[4],
                t[6] * a[0] + t[7] * a[1] + t[8] * a[2] + keep[5]};
        double w = r * Math.tan(Math.PI / 16);
        for (int i = 0; i < 8; i++) {
            double[] by = turns(0, i * 22.5, 0);
            double[] m = new double[9];
            for (int k = 0; k < 9; k++) {
                m[k] = t[k / 3 * 3] * by[k % 3] + t[k / 3 * 3 + 1] * by[3 + k % 3] + t[k / 3 * 3 + 2] * by[6 + k % 3];
            }
            double[] angles = angles(m);
            turn = new double[]{angles[0], angles[1], angles[2], foot[0], foot[1], foot[2]};
            double hair = i * 0.006; // no two lids in one plane
            box(foot[0] - w, foot[1] + hair, foot[2] - r, foot[0] + w, foot[1] + y1 - y0 - hair, foot[2] + r, stuff);
        }
        turn = keep;
        return this;
    }

    /** A ball: drums one on the other. */
    Sculpt ball(double x, double y, double z, double r, int stuff) {
        block(x, y, z, 2 * r, r, r, stuff);
        block(x, y, z, r, 2 * r, r, stuff);
        block(x, y, z, r, r, 2 * r, stuff);
        block(x, y, z, 1.62 * r, 1.62 * r, r * 0.98, stuff);
        block(x, y, z, r * 0.98, 1.62 * r, 1.62 * r, stuff);
        return block(x, y, z, 1.62 * r, r * 0.98, 1.62 * r, stuff);
    }

    /** A curl: a small round thing, tilted. */
    Sculpt curl(double x, double y, double z, double r, double rz, int stuff) {
        double[] keep = turn;
        turn = new double[]{0, 0, rz, x, y, z};
        block(x, y, z, 1.66 * r, 1.66 * r, 1.2 * r, stuff);
        block(x, y, z, 2 * r, 1.1 * r, r, stuff);
        block(x, y, z, 1.1 * r, 2 * r, r, stuff);
        turn = keep;
        return this;
    }

    /**
     * A tuft of fur, a lock of a beard, a scale of a cape: a plate whose lower edge is at (x, y, z) and stands out, its face to
     * the sky, so it is drawn in its full colour from every side, with a shade under its edge.
     *
     * @param to   where it looks: degrees round the person, 0 before them, 90 to their right
     * @param lean how far it leans back: 46 at least, for the light
     * @param roll tilted to a side (up to 20 or so)
     */
    Sculpt plate(double to, double x, double y, double z, double w, double h, double d, double lean, double roll, int stuff) {
        double[] keep = turn;
        turn = new double[]{lean, -to, roll, x, y, z};
        box(x - w / 2, y, z, x + w / 2, y + h, z + d, stuff);
        turn = keep;
        return this;
    }

    /**
     * A ruffle all round: {@code n} plates edge to edge on an oval, half as wide as {@code hx}, from z0 to z1, their lower edges
     * at {@code y}, {@code h} long, leaning {@code front} degrees before and behind and {@code side} at the sides. A fur
     * brim or hem in two or three of them, the fall of a cape. Only from {@code open} degrees on from the front.
     */
    Sculpt ruffle(double y, double hx, double z0, double z1, int n, double h, double d, double front, double side, double open,
                  int... stuff) {
        double mid = (z0 + z1) / 2;
        double hz = (z1 - z0) / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double to = Math.toDegrees(Math.atan2(Math.sin(a) / hx, Math.cos(a) / hz));
            if (Math.abs(to) < open) {
                continue;
            }
            double r = Math.hypot(hx * Math.sin(a), hz * Math.cos(a));
            double round = 2 * Math.tan(Math.PI / n) * Math.hypot(hx * Math.cos(a), hz * Math.sin(a)) / r;
            double lean = front + (side - front) * Math.abs(Math.sin(Math.toRadians(to)));
            double in = Math.sin(Math.toRadians(lean));
            double len = Math.min(h, 0.75 * r / in); // never through to the other side
            int strips = (int) Math.ceil(len / 1.1);
            double[] keep = turn;
            turn = new double[]{lean, -to, 0, Math.sin(a) * hx, y, mid - Math.cos(a) * hz};
            for (int k = 0; k < strips; k++) { // narrower to its top, as the whole goes in there
                double y0 = len * k / strips;
                double w = Math.max(0.2, (r - y0 * in) * round) + 0.12;
                box(turn[3] - w / 2, y + y0, turn[5], turn[3] + w / 2, y + len * (k + 1) / strips, turn[5] + d, stuff[i % stuff.length]);
            }
            turn = keep;
        }
        return this;
    }

    /** A puff of a beard or of curls: a round thing as deep as {@code d}, turned to a side; for the {@link #lit} part. */
    Sculpt puff(double x, double y, double z, double r, double d, double ry, int stuff) {
        double[] keep = turn;
        turn = new double[]{0, ry, 0, x, y, z};
        block(x, y, z, 2 * r, 0.9 * r, 0.8 * d, stuff).block(x, y, z, 0.9 * r, 2 * r, 0.8 * d, stuff);
        block(x, y, z, 1.6 * r, 1.6 * r, d, stuff);
        turn = keep;
        return this;
    }

    /** A fat lock that hangs straight down from {@code y0} to {@code y1}, round at its end, which goes {@code out} to the side. */
    Sculpt lobe(double x, double y0, double y1, double z, double w, double d, double out, int stuff) {
        double h = y0 - y1;
        box(x - w / 2, y1 + h * 0.36, z - d / 2, x + w / 2, y0, z + d / 2, stuff);
        box(x + out * 0.4 - w * 0.43, y1 + h * 0.14, z - d * 0.42, x + out * 0.4 + w * 0.43, y1 + h * 0.38, z + d / 2, stuff);
        return box(x + out - w * 0.28, y1, z - d * 0.32, x + out + w * 0.28, y1 + h * 0.16, z + d / 2, stuff);
    }

    /** Something round that goes along a line: x, y and half its width at each place. A hat's soft tip, a braid's rope. */
    Sculpt tube(double z, int stuff, double[]... way) {
        double[] keep = turn;
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            double x = (a[0] + b[0]) / 2;
            double y = (a[1] + b[1]) / 2;
            double r = (a[2] + b[2]) / 2;
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]) + r * 0.22;
            turn = new double[]{0, 0, Math.toDegrees(Math.atan2(a[0] - b[0], b[1] - a[1])), x, y, z};
            block(x, y, z, 2 * r, len, 0.72 * r, stuff).block(x, y, z, 1.5 * r, len - 0.02, 1.55 * r, stuff)
                    .block(x, y, z, 0.72 * r, len - 0.04, 2 * r, stuff);
        }
        turn = keep;
        return this;
    }

    /** The same; its tops and bottoms in {@code ends}: a shade darker, and its pieces are one smooth cloth, not steps. */
    Sculpt tube(double z, int stuff, int ends, double[]... way) {
        this.ends = ends;
        tube(z, stuff, way);
        this.ends = -1;
        return this;
    }

    /**
     * Hair that falls in soft locks round a head, from {@code top} down to {@code bottom}: {@code n} fat locks side by side on
     * an oval ({@code hx}, from z0 to z1), none as long as the next, each in full light wherever it looks. Only from
     * {@code open} degrees on from the front.
     *
     * @param ends how much further down some of them go
     */
    Sculpt fall(double top, double bottom, double hx, double z0, double z1, int n, double open, double ends, int... stuff) {
        double mid = (z0 + z1) / 2;
        double hz = (z1 - z0) / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double to = Math.toDegrees(Math.atan2(Math.sin(a) / hx, Math.cos(a) / hz));
            if (Math.abs(to) < open) {
                continue;
            }
            int salt = speck(i, n, 3);
            double w = 2 * Math.PI / n * Math.hypot(hx * Math.cos(a), hz * Math.sin(a)) * 1.25;
            double proud = i % 2 * 0.3;
            double x = Math.sin(a) * (hx + proud);
            double z = mid - Math.cos(a) * (hz + proud);
            double looks = lit(to);
            lock(x, top, z, w, top - bottom + salt % 4 * ends / 3, 1.3, -3, -looks, salt % 5 - 2, stuff[salt % stuff.length]);
        }
        return lit(false);
    }

    /** A ring of fur: {@code n} puffs round an oval, each in full light wherever it looks; from {@code open} degrees on. */
    Sculpt fur(double y, double hx, double z0, double z1, int n, double r, double open, int... stuff) {
        double mid = (z0 + z1) / 2;
        double hz = (z1 - z0) / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double to = Math.toDegrees(Math.atan2(Math.sin(a) / hx, Math.cos(a) / hz));
            if (Math.abs(to) >= open) {
                double looks = lit(to);
                puff(Math.sin(a) * hx, y + i % 2 * 0.15, mid - Math.cos(a) * hz, r, 1.5, -looks, stuff[i % stuff.length]);
            }
        }
        return lit(false);
    }

    /**
     * A band edge to edge along these places seen from above (x and z), from the first to the last: a headband, a tiara, close
     * to the hair and without a loose end. {@code askew}: how much higher it is for every pixel to the person's right.
     */
    Sculpt belt(double y0, double y1, double d, double askew, int stuff, double[]... way) {
        double[] keep = turn;
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            double x = (a[0] + b[0]) / 2;
            double z = (a[1] + b[1]) / 2;
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]) + d * 0.35;
            double up = x * askew;
            turn = new double[]{0, -Math.toDegrees(Math.atan2(b[1] - a[1], b[0] - a[0])), 0, x, 0, z};
            box(x - len / 2, y0 + up, z - d / 2, x + len / 2, y1 + up, z + d / 2, stuff);
        }
        turn = keep;
        return this;
    }

    /**
     * A nose: a ridge and two slopes from it down to the cheeks, all in full light. A block's side would be in the game's darkest
     * shade, and from a little aside that is a smudge in the middle of a face.
     *
     * @param y its middle, over the neck
     * @param d how far its ridge stands out
     */
    Sculpt nose(double y, double w, double h, double d, int stuff) {
        double[] keep = turn;
        Light was = light;
        light = Light.FRONT;
        double flat = 0.2; // half of the ridge itself: two slopes alone would leave a line between them
        double slope = Math.min(29, Math.toDegrees(Math.atan2(d, w / 2 - flat)));
        double len = (w / 2 - flat) / Math.cos(Math.toRadians(slope));
        double z = -4 - d;
        for (int side = -1; side <= 1; side += 2) {
            turn = new double[]{0, -side * slope, 0, side * flat, y, z};
            box(side * flat, y - h / 2, z, side * (flat + len), y + h / 2, z + 0.4, stuff);
            box(side * flat, y - h / 2 - 0.2, z, side * (flat + len * 0.55), y + h / 2 + 0.35, z + 0.38, stuff);
        }
        turn = new double[]{0, 0, 0, 0, 0, 0};
        box(-flat, y - h / 2 - 0.2, z + 0.002, flat, y + h / 2 + 0.35, z + 0.4, stuff); // no prouder than the slopes: its side would be a line
        turn = keep;
        light = was;
        return this;
    }

    // ---- painted shells --------------------------------------------------------------------------------------------------

    /** What a shell looks like at a place (in the model's own measures): its colour, or -1 where there is nothing. */
    @FunctionalInterface
    interface Solid {
        int at(double x, double y, double z);
    }

    /** The painted sheet's width in dots, and how many of them go to a pixel: finer than the stuffs, for soft lines. */
    static final int PAINT = 256;
    static final int FINE = 4;

    private Tex paint;
    /** What is painted now has an inside as well: a skirt or a sleeve one can look into. */
    private boolean hollow;
    private int shelfX = 1;
    private int shelfY = 1;
    private int shelfHigh;

    /**
     * A thin skin round something: hair that falls, a skirt, a bodice. Twelve sides, 30 degrees each, from ring to ring, in full
     * light wherever they look. It is painted as one piece: {@code ink} is asked for each dot where that dot is, so a lock
     * or a hem runs on over all of its sides, and what is not there is a hole.
     *
     * @param from  the first side: 0 looks before the person, 3 to their right, 6 behind, -3 to their left
     * @param to    the last one
     * @param rings from the top: how high, its middle (x and z), half as wide, half as deep, how round its corners are. The
     *              next ring is never narrower, or what looks down there is dark
     */
    Sculpt shell(Solid ink, int from, int to, double[]... rings) {
        double[] keep = turn;
        Light was = light;
        for (int k = 0; k + 1 < rings.length; k++) {
            for (int i = from; i <= to; i++) {
                panel(ink, i, rings[k], rings[k + 1]);
            }
        }
        turn = keep;
        light = was;
        return this;
    }

    /** Shells made from now on have an inside too, in the shade: a skirt, a sleeve; or not any more. */
    Sculpt hollow(boolean on) {
        hollow = on;
        return this;
    }

    /** How far a ring reaches to side {@code i}, from its middle. */
    private static double reach(double[] ring, int i) {
        double a = Math.toRadians(30 * i);
        double r = ring[5];
        return (ring[3] - r) * Math.abs(Math.sin(a)) + (ring[4] - r) * Math.abs(Math.cos(a)) + r;
    }

    /** Where side {@code i} of a ring ends, along it from the foot of its middle: to its own right and left. */
    private static double end(double[] ring, int i, int next) {
        double c = Math.cos(Math.toRadians(30));
        double s = Math.sin(Math.toRadians(30));
        return (reach(ring, i + next) - reach(ring, i) * c) / s;
    }

    private void panel(Solid ink, int i, double[] top, double[] low) {
        double a = Math.toRadians(30 * i);
        double[] out = {Math.sin(a), -Math.cos(a)};
        double[] across = {Math.cos(a), Math.sin(a)}; // to the panel's own right
        double[][] at = new double[2][]; // each end: how far out, up, and from where to where along it
        double[][] rings = {low, top};
        for (int e = 0; e < 2; e++) {
            double[] g = rings[e];
            double along = g[1] * across[0] + g[2] * across[1];
            at[e] = new double[]{g[1] * out[0] + g[2] * out[1] + reach(g, i), g[0], along - end(g, i, -1), along + end(g, i, 1)};
        }
        double x0 = Math.min(at[0][2], at[1][2]) - 0.1;
        double x1 = Math.max(at[0][3], at[1][3]) + 0.1;
        double rise = at[1][1] - at[0][1];
        double in = at[0][0] - at[1][0];
        double high = Math.hypot(rise, in);
        if (x1 - x0 < 0.25 || high < 0.05) {
            return;
        }
        double[] up = {-in / high * out[0], rise / high, -in / high * out[1]};
        double[] n = {rise / high * out[0], in / high, rise / high * out[1]};
        double lap = 0.5 / FINE;
        double[] foot = {out[0] * at[0][0], at[0][1], out[1] * at[0][0]};
        light = n[1] > 0.72 || on == On.BODY ? Light.SHADE // a top by itself
                : new Light[]{Light.FRONT, Light.RIGHT, Light.BACK, Light.LEFT}[Math.floorMod((int) Math.round(i / 3.0), 4)];
        picture((s, y) -> {
            double o = y / high;
            return s > at[0][2] + (at[1][2] - at[0][2]) * o - lap && s < at[0][3] + (at[1][3] - at[0][3]) * o + lap
                    ? ink.at(foot[0] + across[0] * s + up[0] * y, foot[1] + up[1] * y, foot[2] + across[1] * s + up[2] * y) : -1;
        }, x0, x1, 0, high, foot, new double[]{across[0], 0, across[1]}, up, n);
    }

    /** What a {@link #card} shows: the dot {@code x} to the person's right of its middle (as they would turn to look there), {@code y} up. */
    @FunctionalInterface
    interface Flat {
        int at(double x, double y);
    }

    /**
     * A flat cut-out picture that stands at (x, y, z), {@code w} wide and {@code h} high about it, and looks {@code to} there, in full
     * light: a flower. It leans back by {@code lean} degrees.
     */
    Sculpt card(Flat ink, double to, double lean, double x, double y, double z, double w, double h) {
        double[] keep = turn;
        Light was = light;
        double a = Math.toRadians(lit(to));
        double b = Math.toRadians(lean);
        double[] out = {Math.sin(a), -Math.cos(a)};
        picture(ink, -w / 2, w / 2, -h / 2, h / 2, new double[]{x, y, z}, new double[]{Math.cos(a), 0, Math.sin(a)},
                new double[]{-Math.sin(b) * out[0], Math.cos(b), -Math.sin(b) * out[1]},
                new double[]{Math.cos(b) * out[0], Math.sin(b), Math.cos(b) * out[1]});
        turn = keep;
        light = was;
        return this;
    }

    /** {@code ink} from x0 to x1 and y0 to y1 on the plane through {@code o} with these three directions: across, up, out. */
    private void picture(Flat ink, double x0, double x1, double y0, double y1, double[] o, double[] across, double[] up, double[] n) {
        int w = (int) Math.ceil((x1 - x0) * FINE - 1e-6);
        int h = (int) Math.max(1, Math.round((y1 - y0) * FINE));
        int[][] dots = new int[h][w];
        int u0 = w;
        int u1 = -1;
        int v0 = h;
        int v1 = -1;
        for (int v = 0; v < h; v++) {
            for (int u = 0; u < w; u++) { // what one sees at the left is at its own right
                dots[v][u] = ink.at(x1 - (u + 0.5) / FINE, y1 - (v + 0.5) / h * (y1 - y0));
                if (dots[v][u] >= 0) {
                    u0 = Math.min(u0, u);
                    u1 = Math.max(u1, u);
                    v0 = Math.min(v0, v);
                    v1 = Math.max(v1, v);
                }
            }
        }
        if (u1 < 0) {
            return; // nothing of it here
        }
        int[] sheet = shelf(u1 - u0 + 1, v1 - v0 + 1);
        for (int v = v0 - 1; v <= v1 + 1; v++) { // and its rim once more all round, or a smaller picture of it has clear seams
            for (int u = u0 - 1; u <= u1 + 1; u++) {
                int c = dots[Math.max(v0, Math.min(v1, v))][Math.max(u0, Math.min(u1, u))];
                if (c >= 0) {
                    paint.set(sheet[0] + u - u0, sheet[1] + v - v0, c);
                }
            }
        }
        double x = x1 - (u0 + u1 + 1) / 2.0 / FINE;
        double y = y1 - (v0 + v1 + 1) / 2.0 / h * (y1 - y0);
        double wide = (u1 - u0 + 1.0) / FINE;
        double high = (v1 - v0 + 1.0) / h * (y1 - y0);
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            c[i] = o[i] + across[i] * x + up[i] * y;
        }
        // the turn that lays the box's x, y and z along across, up and in
        double[] t = angles(new double[]{across[0], up[0], -n[0], across[1], up[1], -n[1], across[2], up[2], -n[2]});
        boxes.add(new Box(c[0] - wide / 2, c[1] - high / 2, c[2], c[0] + wide / 2, c[1] + high / 2, c[2] + 0.2, t[0], t[1], t[2],
                c[0], c[1], c[2], 0, 0, light, false, hollow,
                new double[]{sheet[0], sheet[1], sheet[0] + u1 - u0 + 1, sheet[1] + v1 - v0 + 1}));
    }

    /** Room for so many dots on the painted sheet: side by side on shelves. */
    private int[] shelf(int w, int h) {
        if (paint == null) {
            paint = new Tex(PAINT, PAINT * 2);
        }
        if (shelfX + w + 1 > PAINT) {
            shelfX = 1;
            shelfY += shelfHigh + 2;
            shelfHigh = 0;
        }
        if (w + 2 > PAINT || shelfY + h + 1 > paint.h) {
            throw new IllegalStateException("the painted sheet is full");
        }
        int[] at = {shelfX, shelfY};
        shelfX += w + 2;
        shelfHigh = Math.max(shelfHigh, h);
        return at;
    }

    private int paintHigh() {
        int all = shelfY + shelfHigh + 1;
        return all > PAINT ? 2 * PAINT : all > PAINT / 2 ? PAINT : PAINT / 2;
    }

    /** The painted sheet, for {@code tex + "_paint"}; null without a {@link #shell}. */
    byte[] paintPng() {
        return paint == null ? null : DressArt.png(java.util.Arrays.copyOf(paint.px, PAINT * paintHigh()), PAINT, paintHigh());
    }

    /** The head's front in full light: the skin's own face, laid a hair before it ({@link FaceArt#front}). */
    Sculpt face(int[] picture) {
        face = picture;
        return this;
    }

    /** The head's closed eyes ({@link FaceArt#lids}), shown for two ticks after each of {@code ticks} open ones. */
    Sculpt lids(int[] picture, int... ticks) {
        lids = picture;
        blinks = ticks;
        return this;
    }

    /** The lids lie over the skin's own face, in its light: for a head without {@link #face}, or a blink would be a flash. */
    Sculpt plain() {
        plainLids = true;
        return this;
    }

    List<Box> boxes() {
        return boxes;
    }

    // ---- as it is seen ---------------------------------------------------------------------------------------------------

    /** One dot of it in its own measures: its four corners, and its colour; {@code lit}: in full light. */
    record Dot(double[][] at, int rgb, boolean lit) {
    }

    /** Every dot of it, about its joint ({@link On#LIMB}) or its own zero, for a picture made without the game ({@link EmotePainter}). A side's corners go round one way, seen from outside. */
    List<Dot> dots() {
        List<Dot> out = new ArrayList<>();
        if (face != null) {
            Box b = new Box(-4, 0, -4.06, 4, 8, -4.06, 0, 0, 0, 0, 0, 0, 0, 0, Light.FRONT, true, true, null);
            side(out, b, 0, 16, 16, (u, v) -> face[v * 16 + u]);
        }
        for (Box b : boxes) {
            if (b.at != null) {
                int u0 = (int) b.at[0];
                int v0 = (int) b.at[1];
                side(out, b, 0, (int) b.at[2] - u0, (int) b.at[3] - v0, (u, v) -> paint.px[(v0 + v) * paint.w + u0 + u]);
                continue;
            }
            for (int s = 0; s < 6; s++) {
                if (s > 1 && s < 4 && !b.sides || s == 5 && !b.under) {
                    continue;
                }
                double w = s == 2 || s == 3 ? b.z1 - b.z0 : b.x1 - b.x0;
                double h = s > 3 ? b.z1 - b.z0 : b.y1 - b.y0;
                int tile = s > 3 ? b.ends : b.stuff;
                double u0 = s == 0 ? -b.x1 : s == 2 ? -b.z1 : s == 3 ? b.z0 : b.x0; // as face() has it
                double v0 = s == 4 ? b.z0 : s == 5 ? -b.z1 : -b.y1;
                side(out, b, s, (int) Math.ceil(w * K), (int) Math.ceil(h * K), (u, v) -> sheet.px[
                        (tile / 4 * TILE + (int) wrap(Math.floor(v0 * K) + v)) * SHEET + tile % 4 * TILE + (int) wrap(Math.floor(u0 * K) + u)]);
            }
        }
        return out;
    }

    /** One side of a box, {@code w} by {@code h} dots: before, behind, its right, its left, above, below. */
    private void side(List<Dot> out, Box b, int side, int w, int h, Dots px) {
        double[] m = turns(b.rx, b.ry, b.rz);
        for (int v = 0; v < h; v++) {
            for (int u = 0; u < w; u++) {
                int c = px.at(u, v);
                if (c >>> 24 < 128) {
                    continue;
                }
                double[][] at = new double[4][];
                for (int i = 0; i < 4; i++) {
                    double a = (u + (i == 1 || i == 2 ? 1 : 0)) / (double) w; // across, from the left as one looks at it
                    double d = (v + (i > 1 ? 1 : 0)) / (double) h; // and down
                    double x = side == 2 ? b.x1 : side == 3 ? b.x0 : side == 0 ? b.x1 + (b.x0 - b.x1) * a : b.x0 + (b.x1 - b.x0) * a;
                    double y = side == 4 ? b.y1 : side == 5 ? b.y0 : b.y1 + (b.y0 - b.y1) * d;
                    double z = side == 0 ? b.z0 : side == 1 ? b.z1 : side == 2 ? b.z1 + (b.z0 - b.z1) * a : side == 3 ? b.z0 + (b.z1 - b.z0) * a
                            : side == 4 ? b.z0 + (b.z1 - b.z0) * d : b.z1 + (b.z0 - b.z1) * d;
                    double[] p = {x - b.px, y - b.py, z - b.pz};
                    at[i] = new double[]{m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + b.px - jointX, m[3] * p[0] + m[4] * p[1] + m[5] * p[2] + b.py - jointY,
                            m[6] * p[0] + m[7] * p[1] + m[8] * p[2] + b.pz};
                }
                out.add(new Dot(at, c & 0xFFFFFF, b.lit()));
            }
        }
    }

    // ---- the files -------------------------------------------------------------------------------------------------------

    byte[] png() {
        return DressArt.png(sheet.px, SHEET, SHEET);
    }

    boolean blinks() {
        return lids != null;
    }

    /** The sides that have something in full light, each a model of its own beside the first. */
    List<Light> lights() {
        return java.util.Arrays.stream(Light.values()).filter(l -> l == Light.FRONT && hasLit()
                || l != Light.SHADE && boxes.stream().anyMatch(b -> b.light == l)).toList();
    }

    /** Is there a part of it in full light from the front? */
    boolean hasLit() {
        return face != null || lids != null && !plainLids || boxes.stream().anyMatch(b -> b.light == Light.FRONT);
    }

    byte[] facePng() {
        return face == null ? null : DressArt.png(face, 16, 16);
    }

    /** Eyes open (nothing), and below it eyes shut. */
    byte[] lidsPng() {
        int[] px = new int[16 * 32];
        System.arraycopy(lids, 0, px, 16 * 16, 16 * 16);
        return DressArt.png(px, 16, 32);
    }

    String lidsMeta() {
        StringBuilder b = new StringBuilder();
        for (int t : blinks) {
            b.append(b.isEmpty() ? "" : ",").append("{\"index\":0,\"time\":").append(t).append("},{\"index\":1,\"time\":2}");
        }
        return "{\"animation\":{\"frames\":[" + b + "]}}\n";
    }

    /** The model's JSON, its sheet at {@code tex}: all of it but the {@link #lit} part. */
    String json(String tex) {
        return json(tex, false);
    }

    String json(String tex, boolean front) {
        return json(tex, front ? Light.FRONT : Light.SHADE);
    }

    /** One of its models; the front's has the face and the lids too, at {@code tex + "_face"} and {@code tex + "_lids"}. */
    String json(String tex, Light which) {
        return json(tex, which, new Lay(which.tail, new double[]{which.over()[0], 0, which.over()[1]}, b -> b.light == which));
    }

    /** One of an arm's lit parts. */
    String json(String tex, Lay lay) {
        return json(tex, null, lay);
    }

    private String json(String tex, Light which, Lay lay) {
        double[] by = lay.by;
        boolean light = which == Light.FRONT;
        double up = on == On.HEAD ? 4 : on == On.BODY ? 8 : on == On.HAND && light ? -GRIP : jointY; // from the measures' own zero to the model's middle
        double back = on == On.HAND && light ? 0.7 : 0;
        StringBuilder el = new StringBuilder();
        for (Box b : boxes) {
            if (!lay.of.test(b)) {
                continue;
            }
            StringBuilder faces = new StringBuilder();
            double w = b.x1 - b.x0;
            double h = b.y1 - b.y0;
            double d = b.z1 - b.z0;
            if (b.at != null) {
                double kx = 16.0 / PAINT;
                double ky = 16.0 / paintHigh();
                String v = six(b.at[1] * ky);
                String low = six(b.at[3] * ky);
                faces.append("\"north\":{\"uv\":[").append(six(b.at[0] * kx)).append(',').append(v).append(',').append(six(b.at[2] * kx))
                        .append(',').append(low).append("],\"texture\":\"#p\"}");
                if (b.under) {
                    faces.append(",\"south\":{\"uv\":[").append(six(b.at[2] * kx)).append(',').append(v).append(',')
                            .append(six(b.at[0] * kx)).append(',').append(low).append("],\"texture\":\"#p\"}");
                }
                element(el, b, jointX, up, back, by, faces, 0);
                continue;
            }
            face(faces, "north", b.stuff, -b.x1, -b.y1, w, h);
            face(faces, "south", b.stuff, b.x0, -b.y1, w, h);
            if (b.sides) {
                face(faces, "east", b.stuff, -b.z1, -b.y1, d, h);
                face(faces, "west", b.stuff, b.z0, -b.y1, d, h);
            }
            face(faces, "up", b.ends, b.x0, b.z0, w, d);
            if (b.under) {
                face(faces, "down", b.ends, b.x0, -b.z1, w, d);
            }
            element(el, b, jointX, up, back, by, faces, bright.getOrDefault(b.stuff, 0));
        }
        int glow = bright.isEmpty() ? 0 : bright.values().iterator().next();
        if (light && face != null) {
            element(el, new Box(-4, 0, -4.06, 4, 8, -4.06, 0, 0, 0, 0, 0, 0, 0, 0, Light.FRONT, true, true, null), 0, up, back, by,
                    new StringBuilder("\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#f\"}"), glow);
        }
        boolean blinksHere = lids != null && which == (plainLids ? Light.SHADE : Light.FRONT);
        if (blinksHere) {
            element(el, new Box(-4, 0, -4.12, 4, 8, -4.12, 0, 0, 0, 0, 0, 0, 0, 0, which, true, true, null), 0, up, back, by,
                    new StringBuilder("\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#l\"}"), glow);
        }
        double[] over = {by[0], by[2]};
        String shown = switch (on) {
            case HEAD -> "\"head\":{" + (which != Light.SHADE ? "\"rotation\":[" + num(-over[0]) + ",0," + num(-over[1]) + "]," : "") + "\"scale\":[1.6,1.6,1.6]}";
            case BODY, WAIST, LIMB -> "\"none\":{}";
            case HAND -> hand(light);
            case ARM -> arm(over);
        };
        return "{\"display\":{" + shown + "},\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\""
                + (light && face != null ? ",\"f\":\"" + tex + "_face\"" : "")
                + (boxes.stream().anyMatch(b -> b.at != null && lay.of.test(b)) ? ",\"p\":\"" + tex + "_paint\"" : "")
                + (blinksHere ? ",\"l\":\"" + tex + "_lids\"" : "") + "},\"elements\":[" + el + "]}\n";
    }

    /**
     * The game draws an item in a hand with its middle at the end of the arm, two pixels before it, its south side up the arm:
     * turned back so that the model stands as the arm does (and its lit part, which lies on its back, that much less).
     */
    private static String hand(boolean light) {
        String at = "\":{\"rotation\":[" + num(light ? HELD - LEAN + HANGS : HELD) + ",0,0],\"translation\":[0,-2,0]}";
        return "\"thirdperson_righthand" + at + ",\"thirdperson_lefthand" + at;
    }

    /** How far from her side what is round an arm hangs (degrees): clear of a skirt. */
    private static final double ASIDE = 5;

    /**
     * The same for what is round an arm. It hangs from the shoulder, ten pixels up: straight down, for the game holds the arm of
     * who has something in their hand {@value #HANGS} degrees before them; and a little aside. The game itself mirrors the left one.
     */
    private static String arm(double[] over) {
        StringBuilder out = new StringBuilder();
        for (int side = 1; side >= -1; side -= 2) {
            double[] hangs = times(turns(HELD, 0, 0), times(turns(HANGS, 0, 0), turns(0, 0, side * ASIDE)));
            double[] m = times(hangs, turns(-over[0], 0, -over[1]));
            double[] shoulder = {-10 * hangs[1], -10 * hangs[4], 10 - 10 * hangs[7]};
            out.append(side > 0 ? "\"thirdperson_righthand" : ",\"thirdperson_lefthand").append("\":{\"rotation\":[")
                    .append(num(Math.toDegrees(Math.atan2(-m[5], m[8])))).append(',').append(num(side * Math.toDegrees(Math.asin(m[2])))).append(',')
                    .append(num(side * Math.toDegrees(Math.atan2(-m[1], m[0])))).append("],\"translation\":[").append(num(side * shoulder[0])).append(',')
                    .append(num(shoulder[1] - 2)).append(',').append(num(shoulder[2])).append("]}");
        }
        return out.toString();
    }

    private static void element(StringBuilder el, Box b, double aside, double up, double back, double[] by, StringBuilder faces, int glow) {
        double[] to = {b.x0 - aside, b.y0 - up, b.z0 + back, b.x1 - aside, b.y1 - up, b.z1 + back}; // about the model's middle
        double[] o = {b.px - aside, b.py - up, b.pz + back};
        double[] turn = {b.rx, b.ry, b.rz};
        if (b.lit()) { // laid over about the model's middle: its point goes there, and it is turned about it once more
            double[] m = turns(by[0], by[1], by[2]);
            double[] p = {m[0] * o[0] + m[1] * o[1] + m[2] * o[2], m[3] * o[0] + m[4] * o[1] + m[5] * o[2],
                    m[6] * o[0] + m[7] * o[1] + m[8] * o[2]};
            for (int i = 0; i < 6; i++) {
                to[i] += p[i % 3] - o[i % 3];
            }
            o = p;
            turn = by[1] != 0 ? angles(times(m, turns(turn[0], turn[1], turn[2]))) : by[0] != 0 ? lean(turn, by[0])
                    : new double[]{turn[0], turn[1], turn[2] + by[2]};
        }
        el.append(el.isEmpty() ? "" : ",").append("{\"from\":[").append(num(to[0] + 8)).append(',').append(num(to[1] + 8)).append(',')
                .append(num(to[2] + 8)).append("],\"to\":[").append(num(to[3] + 8)).append(',').append(num(to[4] + 8)).append(',')
                .append(num(to[5] + 8)).append("],\"faces\":{").append(faces).append('}');
        if (glow > 0) {
            el.append(",\"light_emission\":").append(glow);
        }
        if (turn[0] != 0 || turn[1] != 0 || turn[2] != 0) {
            el.append(",\"rotation\":{\"origin\":[").append(num(o[0] + 8)).append(',').append(num(o[1] + 8)).append(',')
                    .append(num(o[2] + 8)).append("],\"x\":").append(num(turn[0])).append(",\"y\":").append(num(turn[1]))
                    .append(",\"z\":").append(num(turn[2])).append('}');
        }
        el.append('}');
    }

    /** These turns (about x, then y, then z), and after them {@link #LEAN} about x: as three such turns again. */
    static double[] lean(double[] t) {
        return lean(t, LEAN);
    }

    private static double[] lean(double[] t, double over) {
        double[] m = turns(t[0], t[1], t[2]);
        double c = Math.cos(Math.toRadians(over));
        double s = Math.sin(Math.toRadians(over));
        double[] r = {m[0], m[1], m[2], c * m[3] - s * m[6], c * m[4] - s * m[7], c * m[5] - s * m[8],
                s * m[3] + c * m[6], s * m[4] + c * m[7], s * m[5] + c * m[8]};
        return angles(r);
    }

    /** A turn's matrix ({@link #turns}) as degrees about x, then y, then z again. */
    private static double[] angles(double[] r) {
        double y = Math.asin(Math.max(-1, Math.min(1, -r[6])));
        return new double[]{Math.toDegrees(Math.atan2(r[7], r[8])), Math.toDegrees(y), Math.toDegrees(Math.atan2(r[3], r[0]))};
    }

    /**
     * What stands the lit part of a model at the waist up again, as the item's own {@code transformation}: there it has no
     * display of its own. About the model's middle.
     */
    static String upright(Light l) {
        return upright(new double[]{l.over()[0], 0, l.over()[1]});
    }

    /** @param by how it was laid over ({@link Lay}) */
    static String upright(double[] by) {
        double[] m = turns(-by[0], -by[1], -by[2]);
        double[] t = new double[3];
        for (int i = 0; i < 3; i++) {
            t[i] = 0.5 - 0.5 * (m[i * 3] + m[i * 3 + 1] + m[i * 3 + 2]);
        }
        double x = Math.toRadians(-by[0] / 2); // two of the three are 0
        double y = Math.toRadians(-by[1] / 2);
        double z = Math.toRadians(-by[2] / 2);
        return "{\"translation\":[" + six(t[0]) + "," + six(t[1]) + "," + six(t[2]) + "],\"left_rotation\":[" + six(Math.sin(x))
                + "," + (y == 0 ? "0" : six(Math.sin(y))) + "," + six(Math.sin(z)) + "," + six(Math.cos(x) * Math.cos(y) * Math.cos(z)) + "],\"scale\":[1,1,1],\"right_rotation\":[0,0,0,1]}";
    }

    private static String six(double d) {
        return String.format(Locale.ROOT, "%.6f", d);
    }

    /** The matrix of a turn about x, then y, then z, row by row. */
    static double[] turns(double x, double y, double z) {
        double a = Math.cos(Math.toRadians(x));
        double b = Math.sin(Math.toRadians(x));
        double c = Math.cos(Math.toRadians(y));
        double d = Math.sin(Math.toRadians(y));
        double e = Math.cos(Math.toRadians(z));
        double f = Math.sin(Math.toRadians(z));
        return new double[]{e * c, e * d * b - f * a, e * d * a + f * b, f * c, f * d * b + e * a, f * d * a - e * b,
                -d, c * b, c * a};
    }

    /** A face's part of its tile: from where it is, moved in when it would reach over the tile's edge. */
    private static void face(StringBuilder out, String side, int stuff, double x, double y, double w, double h) {
        double pw = Math.min(TILE, w * K);
        double ph = Math.min(TILE, h * K);
        double u = Math.min(TILE - pw, wrap(x * K));
        double v = Math.min(TILE - ph, wrap(y * K));
        double k = 16.0 / SHEET;
        double in = 0.02; // never a hair of the next tile
        out.append(out.isEmpty() ? "" : ",").append('"').append(side).append("\":{\"uv\":[")
                .append(num((stuff % 4 * TILE + u + in) * k)).append(',').append(num((stuff / 4 * TILE + v + in) * k)).append(',')
                .append(num((stuff % 4 * TILE + u + pw - in) * k)).append(',')
                .append(num((stuff / 4 * TILE + v + ph - in) * k)).append("],\"texture\":\"#s\"}");
    }

    private static double wrap(double d) {
        return d - Math.floor(d / TILE) * TILE;
    }

    private static String num(double d) {
        String s = String.format(Locale.ROOT, "%.3f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.equals("-0") ? "0" : s;
    }
}
