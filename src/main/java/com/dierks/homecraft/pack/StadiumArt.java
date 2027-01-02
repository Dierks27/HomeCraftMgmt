package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.What;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the stadium is dressed with ({@code games.clubhouse.StadiumDress}): its people, a plain piece in any colour, the big flag on
 * the rim; and the football that stands on the Parlor's bar, the little stool that takes one back to it and the cushion that takes
 * one to another seat.
 *
 * <p><b>The people</b> ({@link #CROWD}) are painted on upright cards, four rows of seats to an item, each row on its own step: so a
 * dozen yards of them cost one thing and two dozen faces, from behind as from before. Only the two rows right before the seats behind
 * a goal are in the round ({@link #NEAR}). The item's word says which of them ({@link #crowd}), its colours are
 * the hosts' shirts and the visitors'. Everybody else wears what he likes. They look Minecraft-like, and
 * like nobody in particular.
 *
 * <p>All pictures are under {@code textures/block/}, where the game makes smaller ones for far away, and their sides are multiples of
 * 16. An owner's file at the same path, or an item definition of the same name, replaces any of it. Pure: no server.
 */
public final class StadiumArt {

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";
    private static final String DIR = "stadium";

    /** A word: {@link #crowd}. Colours: the hosts' shirts, the visitors'. */
    public static final String CROWD = "stadium_crowd";
    /** A box a block wide each way round its middle, in the one colour it is given. */
    public static final String PLAIN = "stadium_plain";
    /** Colours: the cloth, its stripe. A pole two blocks high with a cloth, from its foot. */
    public static final String FLAG = "stadium_flag";
    /** The football on its tee. */
    public static final String BALL = "stadium_ball";
    /** The little bar stool. */
    public static final String STOOL = "stadium_stool";
    /** A cushion for a seat. */
    public static final String CUSHION = "stadium_cushion";
    /** Two rows of people of blocks, in the same place as a piece of {@link #CROWD}. A word: {@link #near}. Colours as that one's. */
    public static final String NEAR = "stadium_near";

    /** So many people sit beside each other in a piece: on the straight sides, and in the three rings of a corner. */
    public static final int[] WIDTHS = {11, 7, 9};
    /** Rows of a piece, and how many pieces look different. */
    public static final int ROWS = 4;
    public static final int KINDS = 4;

    /** What they do. */
    public enum Mood { SIT, UP, AWAY }

    private static final int DOTS = 16;
    private static final int SEATS = 12;
    private static final int STRIPS = 6;
    /** A model's pixels to a yard. */
    private static final double YARD = 4;

    private StadiumArt() {
    }

    /** Which piece of the crowd: {@code wide} of {@link #WIDTHS}, {@code kind} any number. */
    public static String crowd(int wide, int kind, Mood mood) {
        return "w" + wide + "_" + Math.floorMod(kind, KINDS) + "_" + mood.name().toLowerCase(Locale.ROOT);
    }

    public static String near(Mood mood) {
        return mood.name().toLowerCase(Locale.ROOT);
    }

    // ---- the people ------------------------------------------------------------------------------------------------------

    private static final int[] SKINS = {0xE8B98F, 0xC98F62, 0xA76F47, 0x7A4B2D, 0xF0C9A4, 0x8D5A38};
    private static final int[] HAIR = {0x2A1C12, 0x4A3018, 0x7A4E22, 0xB98A3C, 0x1B1B1F, 0x8C8C90, 0x8A3A1E};
    private static final int[] SHIRTS = {0xE9E6DF, 0x4B5563, 0x2F3A4A, 0xC7B08A, 0x6B8E4E, 0x8D6BA8, 0xD9A441, 0x5E8FBF, 0x777D86, 0xB8BEC6};
    private static final int SEAT = 0x2E5C9A;
    private static final int SEAT_DARK = 0x234878;

    /** One strip of seats with whoever sits on them, in three pictures that never cover each other. */
    private static final class Strip {
        final int w = SEATS * DOTS;
        final int h = 2 * DOTS;
        final int[] own = new int[w * h];
        final int[] hosts = new int[w * h];
        final int[] visitors = new int[w * h];

        /** From the left, up from the floor. */
        void dot(int[] on, int x, int y, int rgb) {
            if (x < 0 || x >= w || y < 0 || y >= h) {
                return;
            }
            int at = (h - 1 - y) * w + x;
            own[at] = 0;
            hosts[at] = 0;
            visitors[at] = 0;
            on[at] = 0xFF000000 | rgb;
        }

        void rect(int[] on, int x0, int y0, int x1, int y1, int rgb) {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    dot(on, x, y, rgb);
                }
            }
        }
    }

    private static int dark(int rgb, double by) {
        return (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8 | (int) ((rgb & 255) * by);
    }

    private static Strip strip(int which, Mood mood) {
        return strip(which, mood, false);
    }

    /** @param behind seen from behind: hair for a face; all else is the same, dot for dot */
    private static Strip strip(int which, Mood mood, boolean behind) {
        Strip s = new Strip();
        Random r = new Random(4711 + which * 97L); // the same people, whatever they do
        for (int n = 0; n < SEATS - 1; n++) {
            int x = n * DOTS;
            s.rect(s.own, x + 1, 3, x + 15, 13, SEAT);
            s.rect(s.own, x + 1, 12, x + 15, 13, 0x4B7CC0);
            s.rect(s.own, x + 1, 3, x + 2, 12, SEAT_DARK);
            s.rect(s.own, x + 14, 3, x + 15, 12, SEAT_DARK);
            s.rect(s.own, x + 3, 0, x + 4, 3, 0x3C4148);
            s.rect(s.own, x + 12, 0, x + 13, 3, 0x3C4148);
            int skin = SKINS[r.nextInt(SKINS.length)];
            int hair = HAIR[r.nextInt(HAIR.length)];
            int style = r.nextInt(5);
            int mine = SHIRTS[r.nextInt(SHIRTS.length)];
            int side = r.nextInt(100);
            int thing = r.nextInt(10);
            int lean = r.nextInt(3) - 1;
            boolean small = r.nextInt(6) == 0;
            boolean free = r.nextInt(13) == 0;
            if (free || mood == Mood.AWAY) {
                continue;
            }
            int[] on = side < 58 ? s.hosts : side < 74 ? s.visitors : s.own;
            int shirt = on == s.own ? mine : 0xF4F4F4;
            boolean up = mood == Mood.UP && on != s.visitors; // they came with the visitors, and have nothing to jump for
            int at = x + 3 + (up ? 0 : lean);
            person(s, at, skin, hair, style, on, shirt, thing, small, up);
            if (behind) {
                int neck = (up ? small ? 7 : 9 : small ? 3 : 5) + (small ? 7 : 9);
                s.rect(s.own, at + 1, neck + 1, at + 9, neck + 5, hair);
            }
        }
        return s;
    }

    private static void person(Strip s, int x, int skin, int hair, int style, int[] on, int shirt, int thing, boolean small, boolean up) {
        int trousers = dark(0x3B4A66, 0.7 + (hair & 7) / 16.0);
        int hip = up ? small ? 7 : 9 : small ? 3 : 5;
        int body = small ? 7 : 9;
        int neck = hip + body;
        s.rect(s.own, x + 1, 0, x + 9, hip, trousers);
        s.rect(s.own, x + 5, 0, x + 6, hip, dark(trousers, 0.7));
        s.rect(on, x + 1, hip, x + 9, neck, shirt);
        s.rect(on, x + 1, hip, x + 9, hip + 1, dark(shirt, 0.75));
        if (on != s.own) { // a light number, as on a fan's shirt
            s.rect(s.own, x + 4, hip + 3, x + 6, hip + 7, 0xF6F2E6);
        }
        // the head
        s.rect(s.own, x + 1, neck, x + 9, neck + 8, skin);
        s.rect(s.own, x + 1, neck, x + 9, neck + 1, dark(skin, 0.82));
        s.rect(s.own, x + 2, neck + 4, x + 4, neck + 5, 0xF7F7F7);
        s.rect(s.own, x + 6, neck + 4, x + 8, neck + 5, 0xF7F7F7);
        s.dot(s.own, x + 3, neck + 4, 0x2A2A3A);
        s.dot(s.own, x + 6, neck + 4, 0x2A2A3A);
        if (up) { // he shouts
            s.rect(s.own, x + 3, neck + 1, x + 7, neck + 3, 0x7A2A2A);
        } else { // he smiles
            s.rect(s.own, x + 4, neck + 1, x + 6, neck + 2, dark(skin, 0.58));
            s.dot(s.own, x + 3, neck + 2, dark(skin, 0.58));
            s.dot(s.own, x + 6, neck + 2, dark(skin, 0.58));
        }
        int[] cap = style == 0 ? on : s.own;
        int top = style == 0 && on != s.own ? 0xDADADA : style == 1 ? 0xE9E6DF : hair;
        s.rect(cap, x + 1, neck + 6, x + 9, neck + 8, top);
        if (style >= 3) { // longer hair
            s.rect(s.own, x + 1, neck + 2, x + 2, neck + 7, hair);
            s.rect(s.own, x + 8, neck + 2, x + 9, neck + 7, hair);
        } else if (style < 2) { // the cap's brim
            s.rect(cap, x + 2, neck + 5, x + 8, neck + 6, dark(top, 0.7));
        }
        if (!up) {
            s.rect(on, x - 1, hip + 2, x + 1, neck, dark(shirt, 0.86));
            s.rect(on, x + 9, hip + 2, x + 11, neck, dark(shirt, 0.86));
            s.rect(s.own, x - 1, hip, x + 1, hip + 2, skin);
            s.rect(s.own, x + 9, hip, x + 11, hip + 2, skin);
            return;
        }
        // arms up
        s.rect(on, x - 2, neck - 2, x, neck + 4, dark(shirt, 0.9));
        s.rect(on, x + 10, neck - 2, x + 12, neck + 4, dark(shirt, 0.9));
        s.rect(on, x - 1, neck - 2, x + 1, neck, dark(shirt, 0.86));
        s.rect(on, x + 9, neck - 2, x + 11, neck, dark(shirt, 0.86));
        s.rect(s.own, x - 2, neck + 4, x, neck + 8, skin);
        s.rect(s.own, x + 10, neck + 4, x + 12, neck + 8, skin);
        if (thing == 0) { // a big foam hand in the hosts' colour
            s.rect(s.hosts, x + 9, neck + 6, x + 13, neck + 11, 0xFFFFFF);
            s.rect(s.hosts, x + 10, neck + 11, x + 12, neck + 15, 0xFFFFFF);
        } else if (thing == 1) { // a scarf held up
            s.rect(s.hosts, x - 2, neck + 9, x + 12, neck + 12, 0xFFFFFF);
            s.rect(s.own, x + 1, neck + 9, x + 3, neck + 12, 0xF4F0E4);
            s.rect(s.own, x + 7, neck + 9, x + 9, neck + 12, 0xF4F0E4);
        }
    }

    // ---- files -----------------------------------------------------------------------------------------------------------

    private static String texture(String name) {
        return NS + ":block/" + DIR + "/" + name;
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String num(double d) {
        return String.format(Locale.ROOT, "%.4f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String three(double a, double b, double c) {
        return "[" + num(a) + "," + num(b) + "," + num(c) + "]";
    }

    private static void picture(List<PackFile> out, String name, int[] px, int w, int h) {
        out.add(new PackFile(ROOT + "textures/block/" + DIR + "/" + name + ".png", DressArt.png(px, w, h), null, What.PATH));
    }

    private static void model(List<PackFile> out, String name, Map<String, String> textures, String elements, String display) {
        StringBuilder t = new StringBuilder("\"particle\":\"" + textures.values().iterator().next() + "\"");
        textures.forEach((key, tex) -> t.append(",\"").append(key).append("\":\"").append(tex).append('"'));
        out.add(new PackFile(ROOT + "models/item/" + DIR + "/" + name + ".json",
                utf8("{\"textures\":{" + t + "},\"elements\":[" + elements + "]" + (display.isEmpty() ? "" : ",\"display\":{" + display + "}") + "}\n"), null, What.PATH));
    }

    private static String one(String model, int colours) {
        StringBuilder t = new StringBuilder();
        for (int c = 0; c < colours; c++) {
            t.append(c == 0 ? "" : ",").append("{\"type\":\"minecraft:custom_model_data\",\"index\":").append(c).append(",\"default\":16777215}");
        }
        return "{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/" + DIR + "/" + model + "\"" + (colours == 0 ? "" : ",\"tints\":[" + t + "]") + "}";
    }

    private static void item(List<PackFile> out, String name, String model) {
        out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":" + model + "}\n"), name, What.NAME));
    }

    /** An upright card seen from the north: from, to along x, its foot and height, how far back; part of its picture. */
    private static String card(double x0, double x1, double y, double high, double z, double u0, double u1, String texture, String behind, int tint) {
        String tinted = tint < 0 ? "" : ",\"tintindex\":" + tint;
        return "{\"from\":" + three(x0, y, z) + ",\"to\":" + three(x1, y + high, z) + ",\"shade\":false,\"faces\":{\"north\":{\"uv\":[" + num(u0) + ",0," + num(u1) + ",16],\"texture\":\"#"
                + texture + "\"" + tinted + "},\"south\":{\"uv\":[" + num(u1) + ",0," + num(u0) + ",16],\"texture\":\"#" + behind + "\"" + tinted + "}}}";
    }

    /** A box all round in one dot of the swatches, or tinted. */
    private static String box(double x0, double y0, double z0, double x1, double y1, double z1, String texture, int swatch, int tint) {
        StringBuilder faces = new StringBuilder();
        for (String f : List.of("north", "south", "east", "west", "up", "down")) {
            faces.append(faces.isEmpty() ? "" : ",").append('"').append(f).append("\":{\"uv\":")
                    .append(swatch < 0 ? "[0,0,16,16]" : "[" + num(swatch % 4 * 4 + 0.5) + "," + num(swatch / 4 * 4 + 0.5) + "," + num(swatch % 4 * 4 + 3.5) + "," + num(swatch / 4 * 4 + 3.5) + "]")
                    .append(",\"texture\":\"#").append(texture).append('"').append(tint < 0 ? "" : ",\"tintindex\":" + tint).append('}');
        }
        return "{\"from\":" + three(x0, y0, z0) + ",\"to\":" + three(x1, y1, z1) + ",\"faces\":{" + faces + "}}";
    }

    private static void people(List<PackFile> out) {
        for (int n = 0; n < STRIPS; n++) {
            for (Mood m : new Mood[]{Mood.SIT, Mood.UP}) {
                Strip s = strip(n, m);
                String name = "people_" + n + "_" + m.name().toLowerCase(Locale.ROOT);
                picture(out, name, s.own, s.w, s.h);
                picture(out, name + "_hosts", s.hosts, s.w, s.h);
                picture(out, name + "_visitors", s.visitors, s.w, s.h);
                picture(out, name + "_behind", strip(n, m, true).own, s.w, s.h);
            }
        }
        Strip none = strip(0, Mood.AWAY);
        picture(out, "seats", none.own, none.w, none.h);
        StringBuilder cases = new StringBuilder();
        for (int wide : WIDTHS) {
            for (int kind = 0; kind < KINDS; kind++) {
                for (Mood mood : Mood.values()) {
                    if (mood == Mood.AWAY && kind > 0) {
                        cases.append(pick(crowd(wide, kind, mood), one("crowd_" + crowd(wide, 0, mood), 0)));
                        continue;
                    }
                    Map<String, String> textures = new LinkedHashMap<>();
                    StringBuilder e = new StringBuilder();
                    for (int row = 0; row < ROWS; row++) {
                        int strip = Math.floorMod(kind * 5 + row * 7 + row * row, STRIPS);
                        boolean turned = (kind + row) % 2 == 1;
                        int from = (kind * 3 + row) % (SEATS - wide); // another part of the strip
                        double half = wide * YARD / 2;
                        double u0 = from * 16.0 / SEATS;
                        double u1 = (from + wide) * 16.0 / SEATS;
                        String name = mood == Mood.AWAY ? "seats" : "people_" + strip + "_" + mood.name().toLowerCase(Locale.ROOT);
                        for (int layer = 0; layer < (mood == Mood.AWAY ? 1 : 3); layer++) {
                            String tex = name + (layer == 0 ? "" : layer == 1 ? "_hosts" : "_visitors");
                            String key = "r" + row + "_" + layer;
                            textures.put(key, texture(tex));
                            String behind = layer == 0 && mood != Mood.AWAY ? "b" + row : key;
                            textures.put(behind, texture(behind.equals(key) ? tex : tex + "_behind"));
                            e.append(e.isEmpty() ? "" : ",").append(card(8 - half, 8 + half, row * YARD, 2 * YARD, 2 + row * YARD, turned ? u1 : u0, turned ? u0 : u1, key, behind,
                                    layer == 0 ? -1 : layer == 1 ? 0 : 1));
                        }
                    }
                    model(out, "crowd_" + crowd(wide, kind, mood), textures, e.toString(), "");
                    cases.append(pick(crowd(wide, kind, mood), one("crowd_" + crowd(wide, kind, mood), mood == Mood.AWAY ? 0 : 2)));
                }
            }
        }
        item(out, CROWD, "{\"type\":\"minecraft:select\",\"property\":\"minecraft:custom_model_data\",\"index\":0,\"fallback\":{\"type\":\"minecraft:empty\"},\"cases\":["
                + cases.substring(0, cases.length() - 1) + "]}");
    }

    private static String pick(String word, String model) {
        return "{\"when\":\"" + word + "\",\"model\":" + model + "},";
    }

    // the small things' colours, four dots square each
    private static final int[] SWATCHES = {0x8A4A22, 0x3568B2, 0xA65F30, 0xF4F0E6, 0xE8832A, 0xB9611A, 0xB21E2B, 0x234878, 0xD83A46, 0xC9A24A, 0x3A2A20, 0x5A3E28, 0x8E959E, 0x5D636B, 0xFFFFFF, 0x4F84D0};

    private static void things(List<PackFile> out) {
        int[] px = new int[256];
        for (int i = 0; i < 256; i++) {
            px[i] = 0xFF000000 | SWATCHES[i / 16 / 4 * 4 + i % 16 / 4];
        }
        picture(out, "swatches", px, 16, 16);
        int[] plain = new int[256];
        Random r = new Random(3);
        for (int i = 0; i < 256; i++) {
            int v = 0xF4 + r.nextInt(12);
            plain[i] = 0xFF000000 | v << 16 | v << 8 | v;
        }
        picture(out, "plain", plain, 16, 16);
        Map<String, String> sw = Map.of("s", texture("swatches"));
        model(out, "plain", Map.of("p", texture("plain")), box(0, 0, 0, 16, 16, 16, "p", -1, 0), "");
        item(out, PLAIN, one("plain", 1));
        Map<String, String> both = new LinkedHashMap<>();
        both.put("s", texture("swatches"));
        both.put("p", texture("plain"));
        model(out, "flag", both, String.join(",", box(7.5, 0, 7.5, 8.5, 31.1, 8.5, "s", 12, -1), box(7.1, 31.1, 7.1, 8.9, 32, 8.9, "s", 9, -1),
                box(8.5, 20, 7.8, 24, 31, 8.2, "p", -1, 0), box(8.5, 23.8, 7.7, 24, 27.2, 8.3, "p", -1, 1)), "");
        item(out, FLAG, one("flag", 2));
        // the ball lies across, a little nose up, on an orange tee
        List<String> b = new ArrayList<>();
        double[] along = {0, 0.9, 2.1, 3.5, 5.2, 7.2, 8.8, 10.8, 12.5, 13.9, 15.1, 16};
        double[] thick = {0.7, 1.7, 2.6, 3.3, 3.8, 4.0, 3.8, 3.3, 2.6, 1.7, 0.7};
        for (int i = 0; i < thick.length; i++) { // eight-sided rings, pointed at both ends
            boolean stripe = i == 2 || i == thick.length - 3;
            int leather = i % 4 == 1 ? 2 : 0;
            b.add(box(along[i], 9 - thick[i], 8 - thick[i] * 0.55, along[i + 1], 9 + thick[i], 8 + thick[i] * 0.55, "s", stripe ? 3 : leather, -1));
            b.add(box(along[i] + 0.01, 9 - thick[i] * 0.55, 8 - thick[i], along[i + 1] - 0.01, 9 + thick[i] * 0.55, 8 + thick[i], "s", stripe ? 3 : leather, -1));
            b.add(box(along[i] + 0.02, 9 - thick[i] * 0.82, 8 - thick[i] * 0.82, along[i + 1] - 0.02, 9 + thick[i] * 0.82, 8 + thick[i] * 0.82, "s", stripe ? 3 : leather, -1));
        }
        b.add(box(5.4, 12.9, 7.8, 10.6, 13.15, 8.2, "s", 3, -1)); // the laces
        for (int i = 0; i < 5; i++) {
            b.add(box(5.8 + i, 12.9, 7, 6.2 + i, 13.2, 9, "s", 3, -1));
        }
        b.add(box(6.2, 4.2, 6.2, 9.8, 5.7, 9.8, "s", 4, -1));
        b.add(box(6.9, 1, 6.9, 9.1, 4.2, 9.1, "s", 5, -1));
        b.add(box(5, 0, 5, 11, 1, 11, "s", 4, -1));
        model(out, "ball", sw, String.join(",", b), "");
        item(out, BALL, one("ball", 0));
        List<String> s = new ArrayList<>();
        s.add(box(3.5, 11, 3.5, 12.5, 12.2, 12.5, "s", 9, -1));
        s.add(box(3, 12.2, 3, 13, 14.4, 13, "s", 6, -1));
        s.add(box(3.8, 14.4, 3.8, 12.2, 15, 12.2, "s", 8, -1));
        for (double[] leg : new double[][]{{4, 4}, {10.8, 4}, {4, 10.8}, {10.8, 10.8}}) {
            s.add(box(leg[0], 0, leg[1], leg[0] + 1.2, 11, leg[1] + 1.2, "s", 11, -1));
        }
        s.add(box(4.6, 4, 4.4, 11.4, 4.8, 4.9, "s", 9, -1));
        s.add(box(4.6, 4, 11.1, 11.4, 4.8, 11.6, "s", 9, -1));
        s.add(box(4.4, 4, 4.6, 4.9, 4.8, 11.4, "s", 9, -1));
        s.add(box(11.1, 4, 4.6, 11.6, 4.8, 11.4, "s", 9, -1));
        String held = "\"gui\":{\"rotation\":[25,35,0],\"scale\":[0.82,0.82,0.82]},\"firstperson_righthand\":{\"rotation\":[0,30,0],\"translation\":[2,2.5,0],\"scale\":[0.5,0.5,0.5]},"
                + "\"thirdperson_righthand\":{\"rotation\":[60,20,0],\"translation\":[0,2.5,1],\"scale\":[0.4,0.4,0.4]},\"ground\":{\"translation\":[0,3,0],\"scale\":[0.4,0.4,0.4]}";
        model(out, "stool", sw, String.join(",", s), held);
        item(out, STOOL, one("stool", 0));
        // the cushion: blue as the seats out there, plump in the middle, a white seam round it, a button, a golden loop to carry it by
        List<String> c = new ArrayList<>();
        c.add(box(1.5, 4.4, 1.5, 14.5, 8.6, 14.5, "s", 1, -1));
        c.add(box(2.6, 3.4, 2.6, 13.4, 9.7, 13.4, "s", 1, -1));
        c.add(box(4, 2.9, 4, 12, 10.3, 12, "s", 15, -1));
        c.add(box(1.2, 6.1, 1.2, 14.8, 6.9, 14.8, "s", 3, -1));
        c.add(box(7.1, 10.2, 7.1, 8.9, 10.6, 8.9, "s", 3, -1));
        for (int i = 0; i < 2; i++) { // the folds from the button outward
            c.add(box(i == 0 ? 4.6 : 7.7, 10.25, i == 0 ? 7.7 : 4.6, i == 0 ? 11.4 : 8.3, 10.4, i == 0 ? 8.3 : 11.4, "s", 7, -1));
        }
        c.add(box(5.6, 6.1, 0, 6.4, 6.9, 1.4, "s", 9, -1));
        c.add(box(9.6, 6.1, 0, 10.4, 6.9, 1.4, "s", 9, -1));
        c.add(box(5.6, 6.1, -0.8, 10.4, 6.9, 0, "s", 9, -1));
        model(out, "cushion", sw, String.join(",", c), held.replace("[25,35,0]", "[38,35,0]"));
        item(out, CUSHION, one("cushion", 0));
    }

    /**
     * Two rows of people of blocks, for whoever sits behind them: they look north, away from him, on the steps of a piece of the
     * crowd. A yard is four of a model's pixels, so a dot of the painted ones is a quarter of a pixel.
     */
    private static void near(List<PackFile> out) {
        int[] px = new int[256];
        int[] dots = {SEAT, SEAT_DARK, 0x3C4148, 0x3B4A66, SKINS[0], SKINS[2], SKINS[3], SKINS[4], HAIR[0], HAIR[2], HAIR[3], HAIR[5], SHIRTS[0], SHIRTS[2], SHIRTS[4], SHIRTS[6]};
        for (int i = 0; i < 256; i++) {
            px[i] = 0xFF000000 | dots[i / 16 / 4 * 4 + i % 16 / 4];
        }
        picture(out, "near", px, 16, 16);
        StringBuilder cases = new StringBuilder();
        for (Mood mood : Mood.values()) {
            List<String> b = new ArrayList<>();
            Random r = new Random(20261);
            for (int n = 0; n < 2 * WIDTHS[0]; n++) {
                double x = 8 + (n % WIDTHS[0] - WIDTHS[0] / 2) * YARD;
                double y = n / WIDTHS[0] * YARD;
                double z = 2 + y;
                int skin = 4 + r.nextInt(4);
                int hair = 8 + r.nextInt(4);
                int shirt = 12 + r.nextInt(4);
                int side = r.nextInt(100);
                int style = r.nextInt(4);
                boolean small = r.nextInt(5) == 0;
                boolean free = r.nextInt(13) == 0;
                double lean = (r.nextInt(3) - 1) * 0.25;
                b.add(box(x - 1.7, y + 0.75, z + 1.2, x + 1.7, y + 3.2, z + 1.5, "s", 0, -1)); // his seat
                b.add(box(x - 1.7, y + 3.2, z + 1.15, x + 1.7, y + 3.35, z + 1.55, "s", 1, -1));
                if (free || mood == Mood.AWAY) {
                    continue;
                }
                int tint = side < 58 ? 0 : side < 74 ? 1 : -1;
                boolean up = mood == Mood.UP && tint != 1;
                double foot = y + (up ? small ? 1.75 : 2.25 : small ? 0.75 : 1.25);
                double neck = foot + (small ? 1.75 : 2.25);
                x += up ? 0 : lean;
                if (up) {
                    b.add(box(x - 0.95, y, z - 0.4, x + 0.95, foot, z + 0.4, "s", 3, -1));
                }
                b.add(shirt(x - 1, foot, z - 0.5, x + 1, neck, z + 0.5, shirt, tint));
                b.add(box(x - 0.95, neck, z - 0.95, x + 0.95, neck + 1.9, z + 0.95, "s", skin, -1));
                if (style == 0 && tint >= 0) { // a cap in his team's colour
                    b.add(shirt(x - 1.05, neck + 1.25, z - 1.05, x + 1.05, neck + 2.1, z + 1.05, shirt, tint));
                } else {
                    b.add(box(x - 1.05, neck + 1.35, z - 0.9, x + 1.05, neck + 2.05, z + 1.05, "s", hair, -1));
                }
                b.add(box(x - 1, neck + (style == 1 ? -0.5 : 0.5), z + 0.3, x + 1, neck + 1.4, z + 1.04, "s", hair, -1));
                for (int arm = -1; arm <= 1; arm += 2) {
                    double a = x + arm * 1.3;
                    if (up) {
                        b.add(shirt(a - 0.28, neck - 0.5, z - 0.3, a + 0.28, neck + 1, z + 0.3, shirt, tint));
                        b.add(box(a - 0.25, neck + 1, z - 0.27, a + 0.25, neck + 2, z + 0.27, "s", skin, -1));
                    } else {
                        b.add(shirt(a - 0.28, neck - 1.75, z - 0.45, a + 0.28, neck, z + 0.35, shirt, tint));
                    }
                }
            }
            Map<String, String> textures = new LinkedHashMap<>();
            textures.put("s", texture("near"));
            textures.put("p", texture("plain"));
            model(out, "near_" + near(mood), textures, String.join(",", b), "");
            cases.append(pick(near(mood), one("near_" + near(mood), 2)));
        }
        item(out, NEAR, "{\"type\":\"minecraft:select\",\"property\":\"minecraft:custom_model_data\",\"index\":0,\"fallback\":{\"type\":\"minecraft:empty\"},\"cases\":["
                + cases.substring(0, cases.length() - 1) + "]}");
    }

    private static String shirt(double x0, double y0, double z0, double x1, double y1, double z1, int swatch, int tint) {
        return tint < 0 ? box(x0, y0, z0, x1, y1, z1, "s", swatch, -1) : box(x0, y0, z0, x1, y1, z1, "p", -1, tint);
    }

    private static volatile List<PackFile> files;

    private static List<PackFile> all() {
        List<PackFile> a = files;
        if (a == null) {
            a = new ArrayList<>();
            people(a);
            things(a);
            near(a);
            a = Collections.unmodifiableList(a);
            files = a;
        }
        return a;
    }

    /** Every model name here. */
    public static List<String> names() {
        return all().stream().filter(f -> f.what() == What.NAME).map(PackFile::name).toList();
    }

    /** The files a drop-in source replaces by having one at the same path (a zip may have one extra folder in front). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = new TreeSet<>();
        for (PackFile f : all()) {
            if (f.what() == What.PATH) {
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

    /** The files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : all()) {
            if (!(f.name() != null && owners != null && owners.contains(f.name()))
                    && !(f.what() == What.PATH && repainted != null && repainted.contains(f.path()))) {
                out.put(f.path(), f.bytes());
            }
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        List<String> out = new ArrayList<>();
        for (PackFile f : all()) {
            if (!kept.contains(f.path())) {
                out.add(f.path());
            }
        }
        return out;
    }
}
