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
 * </ul>
 *
 * <p><b>Stuffs.</b> {@link #stuff} paints one of sixteen tiles, 32 dots square (16 pixels): two dots to a pixel, as on the
 * skins. A face takes its part of the tile from where it is in the model, so strands and folds go on from box to box.
 */
final class Sculpt {

    /** Where it is worn. */
    enum On { HEAD, BODY, WAIST, HAND }

    static final int SHEET = 128;
    private static final int TILE = 32;
    /** Dots to a pixel. */
    private static final int K = 2;

    /** What a tile's dot is: (x, y) in dots. */
    @FunctionalInterface
    interface Dots {
        int at(int x, int y);
    }

    /** One box: its corners, the turn (degrees about x, then y, then z) about a point, and its stuff. */
    record Box(double x0, double y0, double z0, double x1, double y1, double z1, double rx, double ry, double rz, double px,
               double py, double pz, int stuff, boolean lit) {
    }

    /**
     * How far the {@link #lit} part of a model is laid over (degrees about x). The game lights a side of an item by the one of
     * the six directions it looks to most: a front, however it is turned, is drawn at half to three quarters of its colour. So
     * the lit part's boxes lie on their back by a little more than half a right angle, where their fronts count as tops, and
     * the head's display stands them up again: their fronts are drawn in their full colour whichever way the head looks.
     */
    static final double LEAN = 46;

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
    private boolean lit;
    /** The lids are drawn in the head's own light, for a face that is only on the skin. */
    private boolean plainLids;

    /** The turn everything added now gets, about a point: a whole lock, a hat's tip. */
    private double[] turn = {0, 0, 0, 0, 0, 0};

    Sculpt(On on) {
        this.on = on;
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

    /** On the head: what is added from now on is in full light from the front ({@link #LEAN}), or not any more. */
    Sculpt lit(boolean on) {
        if (on && this.on != On.HEAD) {
            throw new IllegalStateException("only the head's display can stand it up again");
        }
        lit = on;
        return this;
    }

    /** A box from corner to corner. */
    Sculpt box(double x0, double y0, double z0, double x1, double y1, double z1, int stuff) {
        boxes.add(new Box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1),
                Math.max(z0, z1), turn[0], turn[1], turn[2], turn[3], turn[4], turn[5], stuff, lit));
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

    /** A bobble of fur: a ball in three ruffles. */
    Sculpt bobble(double x, double y, double z, double r, int stuff) {
        ball(x, y, z, r * 0.8, stuff);
        double[][] rows = {{0.3, 0.86, 58}, {-0.25, 1.05, 48}, {-0.75, 0.86, 48}};
        for (double[] k : rows) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI / 4 * i;
                plate(45 * i, x + Math.sin(a) * r * k[1], y + r * k[0], z - Math.cos(a) * r * k[1], r * k[1] * 0.86, r * 0.95,
                        r * 0.25, k[2], 0, stuff);
            }
        }
        return this;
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

    // ---- the files -------------------------------------------------------------------------------------------------------

    byte[] png() {
        return DressArt.png(sheet.px, SHEET, SHEET);
    }

    boolean blinks() {
        return lids != null;
    }

    /** Is there a part of it in full light, a model of its own beside the first? */
    boolean hasLit() {
        return face != null || lids != null && !plainLids || boxes.stream().anyMatch(Box::lit);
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

    /** One of its two models; the lit one has the face and the lids too, at {@code tex + "_face"} and {@code tex + "_lids"}. */
    String json(String tex, boolean light) {
        double up = on == On.HEAD ? 4 : on == On.BODY ? 8 : 0; // from the measures' own zero to the model's middle
        StringBuilder el = new StringBuilder();
        for (Box b : boxes) {
            if (b.lit != light) {
                continue;
            }
            StringBuilder faces = new StringBuilder();
            double w = b.x1 - b.x0;
            double h = b.y1 - b.y0;
            double d = b.z1 - b.z0;
            face(faces, "north", b.stuff, -b.x1, -b.y1, w, h);
            face(faces, "south", b.stuff, b.x0, -b.y1, w, h);
            face(faces, "east", b.stuff, -b.z1, -b.y1, d, h);
            face(faces, "west", b.stuff, b.z0, -b.y1, d, h);
            face(faces, "up", b.stuff, b.x0, b.z0, w, d);
            face(faces, "down", b.stuff, b.x0, -b.z1, w, d);
            element(el, b, up, faces, bright.getOrDefault(b.stuff, 0));
        }
        int glow = bright.isEmpty() ? 0 : bright.values().iterator().next();
        if (light && face != null) {
            element(el, new Box(-4, 0, -4.06, 4, 8, -4.06, 0, 0, 0, 0, 0, 0, 0, true), up,
                    new StringBuilder("\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#f\"}"), glow);
        }
        if (light != plainLids && lids != null) {
            element(el, new Box(-4, 0, -4.12, 4, 8, -4.12, 0, 0, 0, 0, 0, 0, 0, light), up,
                    new StringBuilder("\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#l\"}"), glow);
        }
        String shown = switch (on) {
            case HEAD -> "\"head\":{" + (light ? "\"rotation\":[" + num(-LEAN) + ",0,0]," : "") + "\"scale\":[1.6,1.6,1.6]}";
            case BODY, WAIST -> "\"none\":{}";
            case HAND -> hand();
        };
        return "{\"display\":{" + shown + "},\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\""
                + (light && face != null ? ",\"f\":\"" + tex + "_face\"" : "")
                + (light != plainLids && lids != null ? ",\"l\":\"" + tex + "_lids\"" : "") + "},\"elements\":[" + el + "]}\n";
    }

    /**
     * The game draws an item in a hand with its middle at the end of the arm, two pixels before it, its south side up the arm:
     * turned back so that the model stands as the arm does.
     */
    private static String hand() {
        return "\"thirdperson_righthand\":{\"rotation\":[90,0,0],\"translation\":[0,-2,0]},"
                + "\"thirdperson_lefthand\":{\"rotation\":[90,0,0],\"translation\":[0,-2,0]}";
    }

    private static void element(StringBuilder el, Box b, double up, StringBuilder faces, int glow) {
        double[] to = {b.x0, b.y0 - up, b.z0, b.x1, b.y1 - up, b.z1}; // about the model's middle
        double[] o = {b.px, b.py - up, b.pz};
        double[] turn = {b.rx, b.ry, b.rz};
        if (b.lit) { // laid over about the model's middle: its point goes there, and it is turned about it once more
            double[] m = lean(turn);
            double c = Math.cos(Math.toRadians(LEAN));
            double s = Math.sin(Math.toRadians(LEAN));
            double[] p = {o[0], o[1] * c - o[2] * s, o[1] * s + o[2] * c};
            for (int i = 0; i < 6; i++) {
                to[i] += p[i % 3] - o[i % 3];
            }
            o = p;
            turn = m;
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
        double[] m = turns(t[0], t[1], t[2]);
        double c = Math.cos(Math.toRadians(LEAN));
        double s = Math.sin(Math.toRadians(LEAN));
        double[] r = {m[0], m[1], m[2], c * m[3] - s * m[6], c * m[4] - s * m[7], c * m[5] - s * m[8],
                s * m[3] + c * m[6], s * m[4] + c * m[7], s * m[5] + c * m[8]};
        double y = Math.asin(Math.max(-1, Math.min(1, -r[6])));
        return new double[]{Math.toDegrees(Math.atan2(r[7], r[8])), Math.toDegrees(y), Math.toDegrees(Math.atan2(r[3], r[0]))};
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
