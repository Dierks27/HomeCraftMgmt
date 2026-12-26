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
 * purple gown with its gold sash and star, gold sleeves, the tall pink hat with its veil. Her own now are a warm face, hair
 * swept over her brow, a thick braid over her shoulder, gold earrings, a silver thimble on her finger, and a seamstress's
 * things at her belt: a measuring tape and a little pincushion.
 */
final class ThimbleArt {

    static final int SKIN = 0x6A4A37;
    static final int HAIR = 0x3A1E24;
    private static final int SLEEVE = 0xDB9C22;
    private static final int GOLD = DressArt.GOLD;
    private static final int TAPE = 0xFFDF3E;
    private static final Piece GOWN = DressCatalog.get("dress_purple");
    private static final Piece HAT = DressCatalog.get("hat_princess");

    private static final Face FACE = new Face(SKIN, 0x8A5A2C, 0x20100F, 0xC25A58, 0.8, true, false, 2, 1, Mouth.SMILE);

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
        FaceArt.paint(c, FACE);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 3.5 && (s == Side.RIGHT ? x > 5 : x < 3) ? SkinCanvas.KEEP // the cheek before the ear
                    : SkinCanvas.hair(HAIR, 5).at(p, x, y));
        }
        // her own hairline: swept from her left over the brow
        Panel front = c.panel(Part.HEAD, Side.FRONT);
        front.ink((x, y) -> y < 0.45 + 0.16 * (8 - x) || (x < 0.5 && y < 5) || (x > 7.5 && y < 4)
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
            case RIGHT_ARM -> p.side == Side.BOTTOM ? SkinCanvas.CLEAR : p.side == Side.TOP ? puff.at(p, x, y)
                    : y < 3 ? shade(puff.at(p, x, y), y < 1 ? 1.08 : 1) : y < 3.5 ? 0xFFF6EA : y < 4 ? GOLD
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
        if (y > 10 || y < 4.5 && (p.side == Side.FRONT || p.side == Side.BACK ? Math.abs(x - 4) > 2.6 : true)) {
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

    /** At her belt: the measuring tape in two loops with its end hanging, and a pincushion like a little strawberry. */
    private static Sculpt belt() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int tape = s.stuff((x, y) -> y % 4 == 0 && (y % 8 == 0 || x % 2 == 0) ? 0x6B4A22 : TAPE);
        int cushion = s.stuff((x, y) -> speck(x, y, 2) % 9 == 0 ? 0xFFF0C0 : 0xE23B4E);
        int leaf = s.plain(0x4FA24A);
        int silver = s.metal(0xD9E1EA);
        // the tape on her right hip: over the sash and down
        for (double[] l : new double[][]{{5.0, 5.6, 9}, {3.4, 7.4, 0}}) {
            s.turned(28, 0, l[2], l[0], -0.6, -4.3);
            s.block(l[0], -0.6 - l[1] / 2, -4.3, 1.5, l[1], 0.3, tape).block(l[0], -0.6 - l[1], -4.35, 1.6, 0.6, 0.45, silver);
        }
        s.straight();
        int reel = s.plain(TAPE);
        s.block(4.2, 0.1, -4.05, 3.2, 2.1, 0.9, reel).block(4.2, 0.1, -4.2, 2.1, 3.0, 0.9, reel);
        s.block(4.2, 0.1, -4.75, 1.0, 1.0, 0.3, silver); // the tape's reel
        // the pincushion on her left
        s.block(-3.6, -0.7, -4.5, 2.3, 2.0, 1.6, cushion).block(-3.6, -1.6, -4.5, 1.4, 1.4, 1.2, cushion);
        s.block(-3.6, 0.5, -4.5, 2.0, 0.5, 1.5, leaf);
        s.turned(-20, 0, 24, -3.6, 0.2, -5.2).block(-3.6, 1.2, -5.2, 0.3, 2.0, 0.3, silver).straight();
        return s;
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.7, 51);
        int light = s.hair(shade(HAIR, 1.09), 1.7, 52);
        int gold = s.metal(GOLD);
        s.lids(FaceArt.lids(FACE), 74, 58, 96);

        // hair with volume: the crown, the sides behind the ears, the back in long locks
        s.box(-4.5, 5.2, -3.4, 4.5, 8.5, 4.7, hair);
        s.box(-3.9, 7.6, -4.2, 3.9, 8.9, 4.0, light);
        // swept over the brow from her left to her right
        s.turned(0, 0, -9, -2.6, 8, -4.3);
        s.block(-0.2, 7.35, -4.35, 7.4, 1.5, 1.1, light);
        s.turned(0, 0, -24, 2.4, 7, -4.3);
        s.block(3.0, 6.5, -4.3, 3.4, 1.4, 1.1, hair).straight();
        s.lock(-4.1, 7.6, -3.7, 1.3, 4.0, 1.2, 0, 0, -4, hair);
        s.lock(4.35, 7.0, -3.0, 1.2, 5.6, 1.9, 0, 0, 3, light); // a curl before each ear
        s.lock(-4.45, 7.0, -2.7, 1.1, 5.2, 1.8, 0, 0, -3, light);
        for (int side = -1; side <= 1; side += 2) {
            s.lock(side * 4.4, 7.4, 0.9, 1.4, 8.4, 2.6, 2, 0, side * 3, hair);
            s.lock(side * 4.2, 7.4, 3.2, 1.7, 9.4, 2.4, 5, 0, side * 3, light);
        }
        double[][] back = {{-3.1, 9.8}, {-1.1, 11.2}, {1.1, 11.4}, {3.1, 10.2}};
        for (int i = 0; i < back.length; i++) {
            s.lock(back[i][0], 7.8, 4.5, 2.3, back[i][1], 1.7, 3 + i % 2 * 2, 0, back[i][0] * 1.2, i % 2 == 0 ? hair : light);
        }
        // the braid over her left shoulder: a plait of knots, getting smaller, tied with gold
        double[][] knots = {{-4.4, 1.6, 0.6, 2.5}, {-4.6, 0.0, -1.2, 2.6}, {-4.3, -1.5, -2.7, 2.5}, {-3.9, -3.2, -3.5, 2.4},
                {-3.6, -4.9, -3.8, 2.2}, {-3.4, -6.5, -3.9, 2.0}, {-3.3, -7.9, -3.9, 1.7}};
        for (int i = 0; i < knots.length; i++) {
            double[] k = knots[i];
            s.turned(0, 0, i % 2 == 0 ? 24 : -24, k[0], k[1], k[2]);
            s.block(k[0], k[1], k[2], k[3], 1.9, k[3] * 0.8, i % 2 == 0 ? hair : light);
        }
        s.straight();
        s.block(-3.3, -9.0, -3.9, 1.6, 0.8, 1.6, gold);
        s.lock(-3.3, -9.2, -3.9, 1.8, 2.3, 1.4, 0, 0, 0, light);

        // a hoop in each ear
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 4.75;
            s.block(x, 2.9, -1.4, 0.45, 0.5, 0.5, gold).block(x, 2.3, -2.0, 0.4, 1.0, 0.4, gold)
                    .block(x, 2.3, -0.8, 0.4, 1.0, 0.4, gold).block(x, 1.7, -1.4, 0.4, 0.4, 1.3, gold);
        }

        hat(s, gold);
        return s;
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
            double half = 3.25 * (1 - o) + 0.45 * o;
            double y = 9.0 + 8.6 * o;
            double z = 1.15 * o;
            s.drum(y, y + 8.6 / n + 0.05, half, z - half, z + half, felt);
        }
        s.drum(8.5, 10.0, 3.65, -3.65, 3.65, gold);
        s.drum(9.95, 10.2, 3.45, -3.45, 3.45, s.plain(0xB8861B));
        s.block(0, 9.35, -3.8, 1.2, 1.1, 0.6, gem);
        s.block(1.9, 9.35, -3.7, 0.5, 0.5, 0.4, veil).block(-1.9, 9.35, -3.7, 0.5, 0.5, 0.4, veil);
        s.ball(0, 17.7, 1.15, 0.65, gold);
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
