package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble as she has always been, better made: the dark brown skin and the plum-dark hair of the game's own Makena, the
 * purple gown with its gold sash and star, gold sleeves, the tall pink hat with its veil. Her own now are a warm face with a
 * wide smile, shining hair swept over her brow, a thick braid over her shoulder with a pink bow, gold earrings, a silver
 * thimble on her finger, and what a dressmaker has about her: the measuring tape round her neck, big scissors and a little
 * strawberry of a pincushion at her belt.
 */
final class ThimbleArt {

    static final int SKIN = 0x64442F;
    static final int HAIR = 0x3E2028;
    /** Where the light falls on it. */
    private static final int SHINE = 0x8A4C58;
    private static final int SLEEVE = 0xFFD050;
    private static final int GOLD = DressArt.GOLD;
    private static final int TAPE = 0xFFE05A;
    private static final Piece GOWN = DressCatalog.get("dress_purple");
    private static final Piece HAT = DressCatalog.get("hat_princess");

    private static final Face FACE = new Face(SKIN, 0xC07A34, 0x2A1614, 0xE0707A, 0.75, true, false, 2, 1, Mouth.GRIN);

    /** The face she wears; {@link ThimbleFace} has three kinder ones to choose from. */
    static final ThimbleFace LOOK = ThimbleFace.A;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        Map<String, String> skirts = new LinkedHashMap<>();
        String sheet = ClubModels.NS + ":block/" + PeopleArt.DIR + "/" + SKIRT;
        String old = ClubModels.NS + ":block/" + DressArt.DIR + "/" + SkirtArt.name(GOWN.id());
        for (String part : SkirtArt.PARTS) {
            String json = SkirtArt.json(GOWN.id(), part).replace(old, sheet);
            skirts.put(SKIRT + part, part.equals(SkirtArt.BAND) ? with(json, belt(), sheet + "_belt") : json);
        }
        Tex dress = clothes(false);
        return new PeopleArt.Made(skin(), head(), null, null, Map.of("humanoid/dress_thimble", dress,
                "humanoid_leggings/dress_thimble", clothes(true)), skirts, Map.of(SKIRT, DressArt.png(SkirtArt.sheet(GOWN),
                SkirtArt.SHEET, SkirtArt.SHEET), SKIRT + "_belt", belt().png()));
    }

    /** A model with another's boxes added, those with a sheet of their own. */
    private static String with(String json, Sculpt more, String sheet) {
        JsonObject m = JsonParser.parseString(json).getAsJsonObject();
        m.getAsJsonObject("textures").addProperty("t", sheet);
        for (JsonElement e : JsonParser.parseString(more.json(sheet).replace("\"#s\"", "\"#t\"")).getAsJsonObject()
                .getAsJsonArray("elements")) {
            m.getAsJsonArray("elements").add(e);
        }
        return m + "\n";
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        if (LOOK == ThimbleFace.TODAY) {
            FaceArt.paint(c, FACE);
        } else {
            LOOK.paint(c);
        }
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 3.5 && (s == Side.RIGHT ? x > 6 : x < 2) ? SkinCanvas.KEEP // the cheek before the ear
                    : SkinCanvas.hair(HAIR, 5).at(p, x, y));
        }
        // her own hairline: swept from her left over the brow
        Panel front = c.panel(Part.HEAD, Side.FRONT);
        front.ink((x, y) -> y < 1
                ? SkinCanvas.hair(HAIR, 5).at(front, x, y) : SkinCanvas.KEEP);
        c.cover(Part.BODY, false, SkinCanvas.cloth(GOWN.colour(), 1.5, 3));
        Panel neck = c.panel(Part.BODY, Side.FRONT);
        neck.fill((x, y) -> Math.abs(x - 4) < 2.2 - y * 0.8, SKIN); // the scoop neck
        neck.fill((x, y) -> Math.abs(x - 4) >= 2.2 - y * 0.8 && Math.abs(x - 4) < 2.8 - y * 0.8 && y < 2.5, GOLD);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2, SKIN);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
            SkinCanvas.RoundInk silk = SkinCanvas.cloth(SLEEVE, 1.4, 5);
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9 ? skin.at(p, x, y)
                    : silk.at(p, x, y));
            c.round(arm, true, 0, 3, SkinCanvas.cloth(shade(GOWN.colour(), 1.34), 2, 6)); // the top of the puff
            c.over(arm, Side.TOP).ink((x, y) -> SkinCanvas.cloth(shade(GOWN.colour(), 1.34), 2, 6).at(c.over(arm, Side.TOP), x, y));
            // a cuff that opens over the hand, laced in white and gold
            c.round(arm, true, 7.5, 9.5, (p, x, y) -> y < 8 ? shade(GOLD, 0.95) : y < 9 ? 0xFFF6EA
                    : (int) (x * 2) % 2 == 0 ? 0xF3E2D2 : SkinCanvas.CLEAR);
            // fingers: a shade between them
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.82);
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // stockings under the gown
            c.cover(leg, false, SkinCanvas.cloth(0xF1E3F6, 1, 11));
        }
        // the thimble: a bright silver cap on the end of her right hand's first finger
        SkinCanvas.RoundInk silver = (p, x, y) -> p.side == Side.BOTTOM ? 0xC9D4E0 : y < 10.5 ? 0x8896A8
                : p.side == Side.FRONT && x < 0.5 ? 0xFFFFFF : (int) (x * 2) % 2 == 0 ? 0xE9F0F7 : 0xC3CEDB;
        c.over(Part.RIGHT_ARM, Side.FRONT).ink((x, y) -> x < 1.5 && y > 10
                ? silver.at(c.over(Part.RIGHT_ARM, Side.FRONT), x, y) : SkinCanvas.KEEP);
        c.over(Part.RIGHT_ARM, Side.RIGHT).ink((x, y) -> x > 2.5 && y > 10
                ? silver.at(c.over(Part.RIGHT_ARM, Side.RIGHT), x, y) : SkinCanvas.KEEP);
        c.over(Part.RIGHT_ARM, Side.BOTTOM).ink((x, y) -> x < 1.5 && y < 1.5 ? 0xC9D4E0 : SkinCanvas.KEEP);
        return c;
    }

    // ---- the gown --------------------------------------------------------------------------------------------------------

    /** The gown over the skin: the bodice with its puff sleeves, or the skirt as the game itself can draw it. */
    private static Tex clothes(boolean skirt) {
        int purple = GOWN.colour();
        SkinCanvas.RoundInk silk = SkinCanvas.cloth(purple, 1.6, 4);
        SkinCanvas.RoundInk folds = SkinCanvas.cloth(shade(purple, 0.94), 2, 8);
        SkinCanvas.RoundInk puff = SkinCanvas.cloth(shade(purple, 1.28), 2, 6);
        if (skirt) {
            return Clothes.humanoid((p, x, y) -> switch (p.part) {
                case BODY -> p.side.ordinal() > 3 || y < 7 ? SkinCanvas.CLEAR : y < 9.5 ? GOLD : folds.at(p, x, y);
                case RIGHT_LEG -> {
                    if (p.side == Side.TOP || p.side == Side.BOTTOM) {
                        yield p.side == Side.TOP ? folds.at(p, x, y) : shade(purple, 0.6);
                    }
                    if (y > 11.5) {
                        yield (int) (x * 2) % 2 == 0 ? 0xFFFFFF : 0xE9DDF0;
                    }
                    if (y > 10) {
                        yield y > 10.5 && y < 11 ? shade(GOLD, 0.8) : GOLD;
                    }
                    int cx = (int) (x * 2) % 8;
                    int cy = (int) (y * 2) % 8;
                    boolean star = cx == 4 && cy > 2 && cy < 6 || cy == 4 && cx > 2 && cx < 6;
                    yield star && speck((int) (x / 4), (int) (y / 4), 3 + p.side.ordinal()) % 3 > 0 ? DressArt.GOLD_LIGHT
                            : folds.at(p, x, y);
                }
                default -> SkinCanvas.CLEAR;
            });
        }
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case BODY -> bodice(p, x, y, silk);
            // the puff begins under the shoulder, the skin's own sleeve is seen over it: a step, so that no shoulder is square
            case RIGHT_ARM -> p.side == Side.BOTTOM || p.side == Side.TOP || y < 1.5 ? SkinCanvas.CLEAR
                    : y < 4 ? shade(puff.at(p, x, y), y < 2 ? 1.14 : 1) : y < 4.5 ? 0xFFF6EA : y < 5 ? GOLD
                    : SkinCanvas.CLEAR;
            default -> SkinCanvas.CLEAR;
        });
    }

    private static int bodice(Panel p, double x, double y, SkinCanvas.RoundInk silk) {
        if (p.side == Side.TOP) {
            return Math.abs(x - 4) < 2.5 ? SkinCanvas.CLEAR : silk.at(p, x, y);
        }
        if (p.side == Side.BOTTOM) {
            return SkinCanvas.CLEAR;
        }
        if (y > 10 || y < 5.5 && (p.side == Side.FRONT || p.side == Side.BACK ? Math.abs(x - 4) > 2.6 : true)) {
            return SkinCanvas.CLEAR; // the skirt's, and where a puff sleeve lies over it
        }
        if (y > 7.5) { // the sash
            return shade(GOLD, y > 9.5 ? 0.78 : y < 8 ? 1.2 : 1 - 0.05 * Math.sin(x * 4));
        }
        double m = Math.abs(x - 4);
        if (p.side == Side.FRONT) {
            double neck = 2.4 - y * 0.85;
            if (y < 2.4 && m < neck) {
                return SkinCanvas.CLEAR;
            }
            if (y < 2.9 && m < neck + 0.6) {
                return GOLD;
            }
            // a panel of a paler silk, laced with gold, and the star she has always worn
            if (m < 1.6 - (y - 3) * 0.12 + 0.5) {
                boolean rim = m >= 1.6 - (y - 3) * 0.12;
                double star = Math.max(Math.abs(x - 4), Math.abs(y - 5)) ;
                if (Math.abs(x - 4) + Math.abs(y - 5) < 1.6 && (Math.abs(x - 4) < 0.5 || Math.abs(y - 5) < 0.5)) {
                    return star < 0.5 ? DressArt.GOLD_LIGHT : GOLD;
                }
                return rim ? shade(GOLD, 0.92) : shade(GOWN.colour(), 1.22);
            }
        } else if (y < 1) {
            return y < 0.5 ? GOLD : shade(GOWN.colour(), 1.3);
        }
        if (p.side == Side.BACK && m < 0.8) { // buttons down her back
            return m < 0.5 && (int) (y * 2) % 3 == 1 ? GOLD : shade(GOWN.colour(), 1.16);
        }
        return silk.at(p, x, y);
    }

    /**
     * A dressmaker's things, on her body: the measuring tape round her neck, its ends down her front; at her belt the big
     * scissors with golden handles, and a pincushion like a strawberry with two bright pins; and her braid, which
     * lies on her shoulder and stays there when she turns her head.
     */
    private static Sculpt belt() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int tape = s.stuff((x, y) -> y % 6 == 0 || y % 6 == 3 && x % 2 == 0 ? 0xA06A28 : TAPE); // marks right across: a measure, no scarf
        int cushion = s.stuff((x, y) -> y % 4 == 1 && (x + y / 4 * 2) % 4 == 0 ? 0xFFF0C0 : 0xF0384E);
        int leaf = s.plain(0x4FA24A);
        int silver = s.plain(0xF2F6FB);
        int handle = s.plain(0x35C2CC);
        // the tape: from behind her neck over both shoulders and down, one end longer
        for (int side = -1; side <= 1; side += 2) {
            double end = side > 0 ? 1.4 : 3.2;
            s.block(side * 2.5, 10.25, 0, 1.6, 0.4, 6.8, tape);
            s.block(side * 2.5, (10.4 + end) / 2, -3.35, 1.6, 10.4 - end, 0.4, tape);
            s.block(side * 2.5, end - 0.2, -3.4, 1.75, 0.6, 0.55, silver);
        }
        s.block(0, 10.25, 3.2, 6.6, 0.4, 1.6, tape);
        // the scissors at her right hip, big ones: two rings to put her fingers in, a screw, two bright blades a little open
        double x = 3.3; // before her skirt, clear of her hand
        double sz = -5.1;
        for (int side = -1; side <= 1; side += 2) {
            double r = x + side * 1.25;
            for (int k = 0; k < 8; k++) { // round rings, a hole in each
                double a = Math.toRadians(45 * k);
                double rx = r + Math.sin(a) * 1.05;
                double ry = 0.35 + Math.cos(a) * 1.05;
                s.turned(0, 0, -45 * k, rx, ry, sz).block(rx, ry, sz + 0.5 - k * 0.004, 1.0, 0.5, 0.6, handle);
            }
            s.turned(28, 0, side * 15, x, -1.7, sz);
            s.block(x, -1.2, sz + side * 0.1, 0.7, 1.4, 0.4, handle);
            s.block(x, -4.6, sz + side * 0.14, 0.95, 5.6, 0.3, silver).block(x, -7.7, sz + side * 0.14, 0.5, 0.9, 0.3, silver);
        }
        s.turned(28, 0, 0, x, -1.7, sz).block(x, -1.8, sz - 0.1, 0.7, 0.7, 0.9, s.plain(0x6E7C8C)).straight();
        s.block(x, 1.5, -3.75, 0.5, 1.4, 0.4, handle); // the ribbon they hang by from her belt
        // the braid, over her left shoulder and down before it: each link two strands that cross. It is in the shade of her
        // face, so its colours are lighter than her hair's
        int hair = s.hair(0x5A303A, 1.3, 55);
        int light = s.hair(0x7A4450, 1.3, 56);
        int shine = s.hair(0xB06A78, 0.8, 57);
        int pink = s.cloth(0xFF8EC2, 54);
        double y = 9.6;
        for (int i = 0; i < 6; i++) {
            double w = 1.75 - 0.13 * i;
            double at = -4.9 + 0.1 * i;
            for (int side = -1; side <= 1; side += 2) {
                double z = -3.9 - 0.12 * (side + 1);
                s.turned(0, 0, side * -38, at + side * w * 0.42, y, z);
                s.block(at + side * w * 0.42, y, z, w, w * 1.15, 1.7, (i & 1) == 0 ? hair : light);
                s.block(at + side * w * 0.42, y + w * 0.3, z - 0.12, w * 0.6, w * 0.25, 1.7, shine);
            }
            s.straight();
            y -= w * 0.86;
        }
        // tied with a big pink bow, and its end like a brush
        double b = -4.4;
        s.lobe(b, y + 0.6, y - 2.2, -3.9, 1.6, 1.4, 0.2, light);
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * 20, b, y + 0.4, -4.8);
            s.block(b + side * 1.35, y + 0.4, -4.8, 1.8, 1.7, 0.8, pink).block(b + side * 0.6, y + 0.4, -4.8, 0.9, 1.0, 0.9, pink);
            s.turned(0, 0, side * 24, b, y + 0.2, -4.7).block(b + side * 0.5, y - 1.0, -4.65, 0.8, 1.9, 0.4, pink).straight();
        }
        s.block(b, y + 0.4, -5.0, 0.8, 1.0, 0.9, s.plain(0xFFD0E6));
        // the pincushion on her left
        s.block(-5.0, 0.6, -3.7, 0.4, 2.4, 0.4, leaf); // its string, from the belt
        s.block(-5.4, -1.5, -4.2, 2.9, 1.5, 2.0, cushion).block(-5.4, -2.5, -4.2, 2.2, 1.2, 1.7, cushion).block(-5.4, -3.3, -4.2, 1.2, 1.0, 1.2, cushion);
        s.block(-5.4, -0.6, -4.2, 2.6, 0.5, 1.9, leaf);
        int[] heads = {0xFFE14A, 0xFFFFFF};
        for (int i = 0; i < 2; i++) { // two pins, their heads clear of each other
            s.turned(-10, 0, 38 - 76 * i, -5.4, -0.9, -4.6);
            s.block(-5.4, 0.0, -4.6, 0.22, 1.4, 0.22, silver).block(-5.4, 0.9, -4.6, 0.7, 0.7, 0.7, s.plain(heads[i]));
        }
        s.straight();
        return s;
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.5, 51);
        int light = s.hair(0x54303A, 1.5, 52);
        int shine = s.hair(SHINE, 1.0, 53);
        int gold = s.metal(GOLD);
        s.face(FaceArt.front(skin())).lids(LOOK == ThimbleFace.TODAY ? FaceArt.lids(FACE) : LOOK.lids(), 74, 58, 96);

        // what is seen from before is in full light: her nose, her cheeks, the fringe, the locks that frame her face
        s.lit(true);
        if (LOOK == ThimbleFace.TODAY) {
            int nose = s.plain(shade(SKIN, 1.1));
            s.nose(2.75, 1.4, 0.7, 0.4, nose);
            // the fringe: parted at her left, swept over in three fat waves, the last tucked behind her right temple
            s.block(0, 7.9, -4.4, 8.6, 1.2, 0.9, hair);
            s.turned(0, 0, -11, 0.6, 7.7, -4.5);
            s.block(0.8, 7.6, -4.6, 6.0, 1.3, 1.0, hair).block(0.7, 7.8, -4.75, 5.0, 0.45, 1.0, shine);
            s.turned(0, 0, -34, 3.4, 6.9, -4.5);
            s.block(3.6, 6.7, -4.55, 2.4, 1.3, 1.0, light).block(3.6, 6.95, -4.7, 1.8, 0.4, 1.0, shine);
            s.turned(0, 0, 32, -3.1, 7.4, -4.4);
            s.block(-3.3, 7.2, -4.5, 2.8, 1.3, 0.9, light).block(-3.3, 7.4, -4.65, 2.0, 0.4, 0.9, shine).straight();
        } else {
            s.nose(2.75, 1.1, 0.5, 0.3, s.plain(shade(SKIN, 1.06)));
            fringe(s, hair);
        }
        for (int side = -1; side <= 1; side += 2) { // down beside her cheeks, curling in under them
            s.lobe(side * 4.35, 7.2, 1.2, -3.8, 1.35, 1.3, side * -0.25, side > 0 ? hair : light);
        }
        s.lit(false);

        // hair with volume: the crown, the sides over her ears, the back in long locks
        s.box(-4.6, 5.2, -3.6, 4.6, 8.6, 4.8, hair);
        s.box(-4.0, 7.6, -4.2, 4.0, 9.0, 4.2, light);
        for (int side = -1; side <= 1; side += 2) {
            s.lock(side * 4.5, 7.6, -1.6, 1.3, 7.0, 2.6, 2, 0, side * 2, light);
            s.lock(side * 4.6, 7.6, 1.0, 1.5, 8.8, 2.9, 2, 0, side * 3, hair);
            s.lock(side * 4.4, 7.6, 3.4, 1.7, 9.8, 2.4, 5, 0, side * 3, light);
        }
        double[][] back = {{-3.1, 9.8}, {-1.1, 11.2}, {1.1, 11.4}, {3.1, 10.2}};
        for (int i = 0; i < back.length; i++) {
            s.lock(back[i][0], 7.8, 4.7, 2.3, back[i][1], 1.7, 3 + i % 2 * 2, 0, back[i][0] * 1.2, i % 2 == 0 ? hair : light);
        }
        // her braid begins here: gathered from behind her left ear; the rest hangs on her body, not on her head (belt())
        s.ball(-5.0, 2.6, -0.4, 1.7, hair).ball(-5.1, 0.7, -1.8, 1.6, light);

        // a hoop in each ear
        for (int side = -1; side <= 1; side += 2) {
            double e = side * 5.35;
            s.block(e, 2.9, -1.4, 0.45, 0.5, 0.5, gold).block(e, 2.2, -2.1, 0.4, 1.2, 0.45, gold)
                    .block(e, 2.2, -0.7, 0.4, 1.2, 0.45, gold).block(e, 1.5, -1.4, 0.4, 0.45, 1.5, gold);
        }

        hat(s, gold);
        return s;
    }

    /** The kinder faces' fringe: the same parting at her left, but two round locks that fall to her temples in a bow, no hard planks. */
    private static void fringe(Sculpt s, int hair) {
        s.block(0, 7.9, -4.4, 8.6, 1.2, 0.9, hair);
        int soft = s.hair(0x4A2832, 0.7, 54);
        int glow = s.hair(0x6B3B47, 0.6, 55);
        double[][] right = {{1.7, 8.3, 0.75}, {0.2, 7.95, 0.8}, {-1.4, 7.6, 0.8}, {-2.8, 6.95, 0.75}, {-3.8, 6.0, 0.65}, {-4.35, 5.0, 0.5}};
        double[][] left = {{1.2, 8.35, 0.75}, {2.7, 7.6, 0.75}, {3.7, 6.6, 0.65}, {4.3, 5.4, 0.5}};
        swept(s, -4.95, soft, right);
        swept(s, -4.9, soft, left);
        // one soft light along each
        swept(s, -5.12, glow, new double[]{-0.2, 8.1, 0.2}, new double[]{-1.5, 7.8, 0.22}, new double[]{-2.8, 7.2, 0.18});
        swept(s, -5.07, glow, new double[]{2.3, 7.95, 0.2}, new double[]{3.2, 7.25, 0.18});
    }

    /** One smooth lock along a line, x, y and half its width at each place: one box a piece, each a hair behind the one before. */
    private static void swept(Sculpt s, double front, int stuff, double[]... way) {
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            double x = (a[0] + b[0]) / 2;
            double y = (a[1] + b[1]) / 2;
            double r = (a[2] + b[2]) / 2;
            double z = front + i * 0.04;
            double half = Math.hypot(b[0] - a[0], b[1] - a[1]) / 2 + r * 0.3;
            s.turned(0, 0, Math.toDegrees(Math.atan2(a[0] - b[0], b[1] - a[1])), x, y, z);
            s.box(x - r, y - half, z, x + r, y + half, z + 0.9, stuff);
        }
        s.straight();
    }

    /** The hat she has always worn: the tall pink cone leaning back, its gold band with the red stone, the veil from the tip. */
    private static void hat(Sculpt s, int gold) {
        int pink = HAT.colour();
        int felt = s.stuff((x, y) -> { // satin, with a pale ribbon that winds up it
            int d = Math.floorMod(x + y * 2, 32);
            return d < 3 ? shade(pink, 1.55) : d == 3 ? shade(pink, 0.86) : shade(pink, 1 + (speck(x, y, 7) % 5 - 2) * 0.012
                    + 0.03 * Math.sin(x * 0.8));
        });
        int veil = s.stuff((x, y) -> speck(x, y, 9) % 23 == 0 ? 0xFFE9A8 : shade(0xFBDCEE, 1 + 0.05 * Math.sin(x * 0.9)
                + (speck(x, y, 3) % 3 - 1) * 0.02));
        int gem = s.plain(0xE5233A);
        // the Wardrobe's own measures: its cone of 1.6 units to a pixel, rounder and in more steps
        int n = 11;
        for (int i = 0; i < n; i++) {
            double o = i / (double) n;
            double half = 4.3 * (1 - o) + 0.45 * o;
            double y = 8.6 + 9.0 * o;
            double z = 1.15 * o;
            s.drum(y, y + 9.0 / n + 0.05, half, z - half, z + half, felt);
        }
        s.drum(8.1, 9.9, 4.85, -4.95, 4.85, gold); // worn, not perched: the band goes round her whole head
        s.drum(9.85, 10.1, 4.6, -4.7, 4.6, s.plain(0xB8861B));
        s.lit(true).block(0, 9.0, -5.05, 1.5, 1.4, 0.7, gem).block(0.3, 9.3, -5.12, 0.4, 0.4, 0.7, s.plain(0xFFC2C8));
        s.block(2.2, 9.0, -4.95, 0.8, 0.8, 0.5, veil).block(-2.2, 9.0, -4.95, 0.8, 0.8, 0.5, veil).lit(false);
        s.ball(0, 17.8, 1.15, 0.8, gold);
        // and to both sides, so that it is seen from before as well: out past her shoulders
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -21, 0, 17.4, 1.6);
            s.block(side * 0.6, 12.6, 3.4, 1.8, 9.6, 0.3, veil).straight();
            s.turned(0, side * -14, side * -13, side * 4.0, 8.4, 4.4);
            s.block(side * 4.6, 3.4, 5.0, 2.6, 11.0, 0.3, veil).block(side * 6.4, 2.8, 4.6, 1.8, 9.4, 0.3, veil).straight();
        }
        // the veil: from the tip out behind her in one fall, wider and wider, in folds
        s.ribbon(0, 1.6, 0.3, veil, 17.4, 1.3, 13.2, 3.9, 9.6, 5.5);
        for (int i = -1; i <= 1; i++) {
            s.ribbon(i * 1.3, 1.5, 0.3, veil, 13.6, 3.7 + i * i * 0.2, 9.4, 5.6 + i * i * 0.2, 4.6, 6.8 + i * i * 0.25, -0.4, 7.1);
        }
        for (int i = -2; i <= 2; i++) {
            double in = i % 2 == 0 ? 0.3 : 0;
            s.ribbon(i * 1.6, 1.75, 0.3, veil, 6.4, 6.3 + in, 1.6, 7.0 + in, -3.4 + Math.abs(i) * 0.4, 7.3 + in);
        }
    }
}
