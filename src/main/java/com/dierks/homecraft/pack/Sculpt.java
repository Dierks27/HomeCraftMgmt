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
               double py, double pz, int stuff) {
    }

    final On on;
    private final Tex sheet = new Tex(SHEET, SHEET);
    private int stuffs;
    private final List<Box> boxes = new ArrayList<>();
    /** The stuffs that are as bright in a room as by day, and how bright (0 to 15). */
    private final Map<Integer, Integer> bright = new HashMap<>();
    /** The closed eyes, and the ticks from one blink to the next; none when null. */
    private int[] lids;
    private int[] blinks = {};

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

    /** A box from corner to corner. */
    Sculpt box(double x0, double y0, double z0, double x1, double y1, double z1, int stuff) {
        boxes.add(new Box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1),
                Math.max(z0, z1), turn[0], turn[1], turn[2], turn[3], turn[4], turn[5], stuff));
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

    /** The head's closed eyes ({@link FaceArt#lids}), shown for two ticks after each of {@code ticks} open ones. */
    Sculpt lids(int[] picture, int... ticks) {
        lids = picture;
        blinks = ticks;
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

    /** The model's JSON, its sheet at {@code tex} (and its lids at {@code tex + "_lids"}). */
    String json(String tex) {
        double up = on == On.HEAD ? 4 : on == On.BODY ? 8 : 0; // from the measures' own zero to the model's middle
        StringBuilder el = new StringBuilder();
        for (Box b : boxes) {
            double[] a = {b.x0 + 8, b.y0 + 8 - up, b.z0 + 8, b.x1 + 8, b.y1 + 8 - up, b.z1 + 8};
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
            element(el, a, faces);
            if (bright.containsKey(b.stuff)) {
                el.append(",\"light_emission\":").append(bright.get(b.stuff));
            }
            if (b.rx != 0 || b.ry != 0 || b.rz != 0) {
                el.append(",\"rotation\":{\"origin\":[").append(num(b.px + 8)).append(',').append(num(b.py + 8 - up)).append(',')
                        .append(num(b.pz + 8)).append("],\"x\":").append(num(b.rx)).append(",\"y\":").append(num(b.ry))
                        .append(",\"z\":").append(num(b.rz)).append('}');
            }
            el.append('}');
        }
        if (lids != null) {
            element(el, new double[]{4, 4, 3.94, 12, 12, 3.94},
                    new StringBuilder("\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#l\"}"));
            el.append('}');
        }
        String shown = switch (on) {
            case HEAD -> "\"head\":{\"scale\":[1.6,1.6,1.6]}";
            case BODY, WAIST -> "\"none\":{}";
            case HAND -> hand();
        };
        return "{\"display\":{" + shown + "},\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\""
                + (lids == null ? "" : ",\"l\":\"" + tex + "_lids\"") + "},\"elements\":[" + el + "]}\n";
    }

    /**
     * The game draws an item in a hand with its middle at the end of the arm, two pixels before it, its south side up the arm:
     * turned back so that the model stands as the arm does.
     */
    private static String hand() {
        return "\"thirdperson_righthand\":{\"rotation\":[90,0,0],\"translation\":[0,-2,0]},"
                + "\"thirdperson_lefthand\":{\"rotation\":[90,0,0],\"translation\":[0,-2,0]}";
    }

    private static void element(StringBuilder el, double[] a, StringBuilder faces) {
        el.append(el.isEmpty() ? "" : ",").append("{\"from\":[").append(num(a[0])).append(',').append(num(a[1])).append(',')
                .append(num(a[2])).append("],\"to\":[").append(num(a[3])).append(',').append(num(a[4])).append(',')
                .append(num(a[5])).append("],\"faces\":{").append(faces).append('}');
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
