package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble, the princess of Rosebell Castle: a young face with big blue-green eyes and a wide smile; honey gold hair to the
 * small of her back with two long braids before ({@link ThimbleHair}), a wreath of white and purple flowers in it; a violet gown
 * open over a rose one, with a lace collar and a golden belt ({@link ThimbleGown}). She still sews: the belt is closed with a
 * button.
 *
 * <p><b>In three.</b> What is on her head turns with it and ends at her neck. The long hair, the braids, the bodice and the sleeves'
 * puffs hang on her body, in the waistband's model of her skirt ({@link SkirtArt#BAND}), which CraftBridge Client draws. Her arms
 * are what she has in her hands ({@link ThimbleGown#arm}), and there are none on her skin. For who
 * has the pack without it, hair and gown are painted on her skin and her clothes as well.
 */
final class ThimbleArt {

    static final int SKIN = 0xFBD3B4;
    /** Her hair's tones on her face's own picture. */
    static final int HAIR = 0xE7B24A;
    private static final int LIGHT = 0xF1C35F;
    private static final int DEEP = 0xBD842F;
    /** What the game draws at two thirds of its colour is painted a step lighter than it is to be seen: her neck, the gown on her, her legs. */
    private static final int NECK = 0xFFD6B4;
    private static final int CLOTH = 0xB377FF;
    private static final int ROSE = 0xFF9FBE;
    private static final int SHOE = 0xFF86B4;
    private static final int CUFF = 0xFFDCF0;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        Map<String, String> models = new LinkedHashMap<>(); // in this order every time: the pack is the same file then
        Map<String, byte[]> sheets = new LinkedHashMap<>();
        add(models, sheets, SKIRT, ThimbleGown.skirt()); // none spread over a lap: she never sits
        add(models, sheets, SKIRT + SkirtArt.BAND, body(true));
        Map<String, Tex> layers = new LinkedHashMap<>();
        layers.put("humanoid/dress_thimble", clothes(false));
        layers.put("humanoid_leggings/dress_thimble", clothes(true));
        return new PeopleArt.Made(skin(), head(), null, ThimbleGown.arm(), layers, models, sheets);
    }

    private static void add(Map<String, String> models, Map<String, byte[]> sheets, String name, Sculpt s) {
        String sheet = ClubModels.NS + ":block/" + PeopleArt.DIR + "/" + name;
        models.put(name, s.json(sheet));
        s.lights().forEach(l -> models.put(name + l.tail, s.json(sheet, l)));
        sheets.put(name, s.png());
        sheets.put(name + "_paint", s.paintPng());
    }

    /** What hangs on her body; {@code puffs}: her sleeves' puffs too, which go with the arms on an emote's figure ({@link ThimbleGown#puff}). */
    static Sculpt body(boolean puffs) {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        ThimbleGown.body(s);
        if (puffs) {
            ThimbleGown.puffs(s);
        }
        ThimbleHair.body(s);
        return s;
    }

    // ---- the face --------------------------------------------------------------------------------------------------------

    /**
     * Her face, dot by dot. {@code s} skin; {@code 1 2 3} her hair from light to deep; {@code l L} her lashes; {@code d i g j R}
     * the pupil, the iris, the light low down in it, and where it fades to her nose, its dark rim; {@code W} the one bright light, from the same side in both; {@code e E}
     * white, at the outer side alone: both look at who stands before her; {@code b B} brows;
     * {@code c C} cheeks; {@code N n} the nose; {@code u} under the eye; {@code m M} the corners of her mouth and where they go into
     * her cheeks: rosy and light, for dark ones are a painted grin; {@code t} teeth in a bow, {@code q r} her lower lip.
     */
    private static final String[] FACE = {
            "3222123332122223",
            "2222233ss3322222",
            "33333ssssss33333",
            "3sssssssssssssss",
            "3ssbbssssssbbsss",
            "ssBssBssssBssBss",
            "sssllLssssLllsss",
            "sldWdRssssRWddls",
            "sseddissssiddess",
            "sseiiissssiiiess",
            "ssEggjsNnsjggEss",
            "sCCuussssssuuCCs",
            "CcCsMssssssMsCcC",
            "sCsssmttttmsssCs",
            "ssssssqrrqssssss",
            "ssssssssssssssss"};

    private static int ink(char c) {
        int lash = 0x6B4030;
        int cheek = mix(SKIN, 0xF2756C, 0.5);
        return switch (c) {
            case '1' -> LIGHT;
            case '2' -> HAIR;
            case '3' -> DEEP;
            case 'l' -> lash;
            case 'L' -> mix(lash, SKIN, 0.5);
            case 'd' -> 0x143C46;
            case 'i' -> 0x2E9A98;
            case 'g' -> 0x63CDBD;
            case 'R' -> 0x1D666C;
            case 'W' -> 0xFFFFFF;
            case 'e' -> 0xF6F4F4;
            case 'E' -> mix(0xF6F4F4, SKIN, 0.5);
            case 'b' -> 0xB8873F;
            case 'B' -> mix(0xB07C3A, SKIN, 0.45);
            case 'c' -> cheek;
            case 'C' -> mix(SKIN, 0xF2756C, 0.28);
            case 'N' -> 0xFFE2CC;
            case 'n' -> 0xF1BE9E;
            case 'u' -> mix(SKIN, 0xF2756C, 0.12); // a breath of rose: anything brown there is a bag under her eye
            case 'm' -> mix(0xD86F6C, SKIN, 0.12);
            case 'M' -> mix(0xD86F6C, SKIN, 0.5);
            case 'j' -> 0x8ED6CB;
            case 'q' -> mix(0xDB6A6A, SKIN, 0.35);
            case 't' -> 0xFFFDF8;
            case 'r' -> 0xDB6A6A;
            default -> SKIN;
        };
    }

    /** Her eyes shut, over the open ones' rows: two happy bows. Clear everywhere else. */
    private static int[] lids() {
        Tex t = new Tex(16, 16);
        int lash = 0x6B4030;
        for (int side = 0; side < 2; side++) {
            for (int i = -1; i < 4; i++) { // from the lash in the outer corner to the inner corner
                int x = side == 0 ? 2 + i : 13 - i;
                for (int y = i < 0 ? 7 : 6; y <= (i < 0 ? 9 : 10); y++) {
                    t.set(x, y, y == 6 ? mix(SKIN, 0xF1BE9E, 0.7) : y < 9 ? mix(SKIN, 0xF1BE9E, 0.35) : SKIN);
                }
                t.set(x, i < 0 || i == 3 ? 9 : 10, i == 3 ? mix(lash, SKIN, 0.3) : lash);
            }
            t.set(side == 0 ? 2 : 13, 9, mix(lash, SKIN, 0.25));
        }
        return t.px;
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        c.cover(Part.HEAD, false, SkinCanvas.hair(DEEP, 5));
        Panel front = c.panel(Part.HEAD, Side.FRONT);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                front.dot(x, y, ink(FACE[y].charAt(x)));
            }
        }
        c.panel(Part.HEAD, Side.BOTTOM).fill(shade(SKIN, 0.9));
        RoundInk silk = SkinCanvas.cloth(CLOTH, 1.4, 4);
        c.cover(Part.BODY, false, silk);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2.4, NECK);
        c.cover(Part.BODY, true, ThimbleArt::bodice);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) { // her arms are ThimbleGown.arm's, in full light: here is nothing
            c.cover(arm, false, (p, x, y) -> SkinCanvas.CLEAR);
        }
        RoundInk stocking = SkinCanvas.cloth(0xFFF0F8, 1, 11);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // stockings, and two rose slippers, dark where one stands by the other
            boolean right = leg == Part.RIGHT_LEG;
            RoundInk shoe = (p, x, y) -> {
                double in = p.side == Side.FRONT ? right ? 4 - x : x : p.side == Side.BACK ? right ? x : 4 - x : p.side == Side.BOTTOM ? 2 : 9;
                double out = p.side == Side.FRONT || p.side == Side.BACK ? 4 - in : 9;
                return p.side == Side.BOTTOM ? shade(SHOE, 0.6) : in < 0.5 || Math.min(in, out) < 1 && y < 11 ? 0x7A3F63
                        : y > 11.5 ? shade(SHOE, 0.78) : p.side == Side.FRONT && y > 10.5 && Math.abs(in - 2.25) < 0.5 ? CUFF : SHOE;
            };
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 10.5 ? shoe.at(p, x, y) : stocking.at(p, x, y));
        }
        return c;
    }

    // ---- the gown as the game itself can draw it -------------------------------------------------------------------------

    /** The bodice on the skin's outer layer: collar, belt, both braids before and the long hair behind. */
    private static int bodice(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side == Side.BOTTOM) {
            return SkinCanvas.CLEAR;
        }
        double m = Math.abs(x - p.w / 2.0);
        if (p.side == Side.BACK) {
            int hair = ThimbleHair.painted(x - 4, y);
            if (hair >= 0) {
                return hair;
            }
        }
        if (p.side == Side.FRONT && m > 1.9 && m < 3.6 && y < 9) {
            return y > 7.5 && y < 8 ? ThimbleHair.RIBBON : ThimbleHair.shaded(ThimbleHair.plait((m - 2.75) / 0.85, y));
        }
        double edge = p.side == Side.FRONT ? 1.5 + Math.min(0.5, m * 0.5) : 1.5;
        if (y < edge && !(p.side == Side.FRONT && m < 0.3 && y > 0.5)) {
            return y > edge - 0.5 && (int) (x * 2) % 2 == 0 ? 0xF0E0EE : 0xFFFFFF;
        }
        return y > 8 && y < 9 ? 0xFFD968 : SkinCanvas.KEEP;
    }

    /** Over the skin: the skirt round her legs, open over the rose one. */
    private static Tex clothes(boolean skirt) {
        RoundInk folds = SkinCanvas.cloth(CLOTH, 2, 8);
        if (!skirt) { // the armour's arms are two boxes: her sleeves are ThimbleGown.arm's
            return Clothes.humanoid((p, x, y) -> SkinCanvas.CLEAR);
        }
        return Clothes.humanoid((p, x, y) -> {
            if (p.side == Side.TOP || p.side == Side.BOTTOM || p.part.arm()) {
                return SkinCanvas.CLEAR;
            }
            if (p.part == Part.BODY) {
                int hair = p.side == Side.BACK ? ThimbleHair.painted(x - 4, y) : -1;
                return y < 8 ? SkinCanvas.CLEAR : hair >= 0 ? hair : y < 9 ? 0xFFD968 : folds.at(p, x, y);
            }
            if (Clothes.past(p, x) || y > 10.5) {
                return SkinCanvas.CLEAR;
            }
            if (y > 9.5) {
                return y < 10 || (int) (x * 2) % 2 == 0 ? CUFF : SkinCanvas.CLEAR;
            }
            if (p.side == Side.FRONT) { // the plan's leg is her right one, its inner side at 4
                double past = 4 - x - (0.4 + y * 0.2 + Math.max(0, y - 7) * 0.25);
                if (past < 0.5) {
                    return past < 0 ? ROSE : CUFF;
                }
            }
            return folds.at(p, x, y);
        });
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        s.face(FaceArt.front(skin())).lids(lids(), 74, 58, 96);
        s.seamless(true).nose(2.75, 1.0, 0.45, 0.3, s.plain(0xFFDCC4)).seamless(false);
        ThimbleHair.head(s);
        wreath(s);
        return s;
    }

    /** Her wreath: white daisies and small purple flowers on a twine of leaves, lower behind than before, close to her hair all round. */
    private static void wreath(Sculpt s) {
        int white = s.plain(0xF3ECF6);
        int violet = s.plain(0xA878E0);
        for (int i = 0; i < 24; i++) {
            double to = Math.IEEEremainder(15.0 * i + 7.5, 360);
            int salt = i;
            double[] at = off(to, 0.12, 0);
            s.card((x, y) -> leaf(x, y, salt % 2 == 0 ? 1 : -1), looks(to), 0, at[0], at[1], at[2], 2.6, 1.8);
        }
        for (double[] f : FLOWERS) {
            for (int side = f[0] == 0 || f[0] == 180 ? 1 : -1; side <= 1; side += 2) {
                flower(s, side * f[0], f[1], f[2] == 0, f[2] == 0 ? white : violet);
            }
        }
    }

    /** Where they are to both sides (degrees from the front), how big, white (0) or purple. */
    private static final double[][] FLOWERS = {{0, 1.5, 0}, {27, 1.1, 1}, {51, 1.1, 0}, {78, 0.85, 1}, {103, 1.05, 0}, {129, 0.95, 1}, {153, 1.1, 0},
            {180, 1.2, 1}};

    /** One flower, as thick as one, flat on her hair: a round body of petals whose rim is painted too, and before it two pictures of them and its golden middle. */
    private static void flower(Sculpt s, double to, double r, boolean daisy, int stuff) {
        double looks = looks(to);
        double up = daisy ? 0.1 : -0.1;
        double[][] body = {{1.7, 0.9}, {1.38, 1.38}, {0.9, 1.7}};
        double[] at = off(to, 0.2, 0);
        s.seamless(true).turned(0, -s.lit(looks), 0, at[0], at[1] + up, at[2]);
        for (double[] b : body) {
            s.block(at[0], at[1] + up, at[2], b[0] * r, b[1] * r, 0.34, stuff);
        }
        s.seamless(false).straight().lit(false);
        int rim = daisy ? 0xF3ECF6 : 0xA878E0; // looked at from its edge the game would draw it grey
        for (int side = -1; side <= 1; side += 2) {
            for (double[] b : body) {
                double[] e = off(to, 0.2, side * b[0] * r / 2);
                s.card((x, y) -> rim, looks + side * 90, 0, e[0], e[1] + up, e[2], 0.5, b[1] * r);
            }
        }
        card(s, (x, y) -> petals(x, y, r, to, daisy), to, 0.42, up, 2 * r + 0.5);
        if (Math.abs(to) < 60 || Math.abs(to) == 180) { // over her head one sees these from behind
            double[] back = off(to, 0, 0);
            s.card((x, y) -> petals(x, y, r, to, daisy), looks + 180, 0, back[0], back[1] + up, back[2], 2 * r + 0.5, 2 * r + 0.5);
        }
        card(s, (x, y) -> petals(x, y, r * 0.68, to + 0.35, daisy), to, 0.57, up, 2 * r);
        card(s, (x, y) -> Math.hypot(x, y) > r * 0.34 ? -1 : x - y > r * 0.18 ? daisy ? 0xF0A81E : 0xF6C94E : daisy ? 0xFFCE42 : 0xFFE99A, to, 0.72, up, r);
    }

    private static void card(Sculpt s, Sculpt.Flat ink, double to, double out, double up, double wide) {
        double[] at = off(to, out, 0);
        s.card(ink, looks(to), 0, at[0], at[1] + up, at[2], wide, wide);
    }

    /** Where the wreath looks {@code to} degrees round her head: straight off her hair there, which is squarer than round. */
    private static double looks(double to) {
        double a = Math.toRadians(to);
        return Math.toDegrees(Math.atan2(Math.sin(a) * Math.abs(Math.sin(a)), Math.cos(a) * Math.abs(Math.cos(a))));
    }

    /** A place on the wreath: {@code to} degrees round her head, {@code out} off her hair, {@code along} to that place's own right. */
    private static double[] off(double to, double out, double along) {
        double a = Math.toRadians(to);
        double wide = 5.0 * Math.pow(Math.pow(Math.abs(Math.sin(a)), 3) + Math.pow(Math.abs(Math.cos(a)), 3), -1 / 3.0);
        double n = Math.toRadians(looks(to));
        return new double[]{Math.sin(a) * wide + Math.sin(n) * out + Math.cos(n) * along, 7.85 + 0.7 * Math.cos(a),
                0.1 - Math.cos(a) * wide - Math.cos(n) * out + Math.sin(n) * along};
    }

    /** Two leaves of the twine, one up and one down, each with a light vein. */
    private static int leaf(double x, double y, int side) {
        double t = side * y - 0.32 * x;
        double u = side * y + 0.42 * x;
        boolean one = Math.abs(t) < 0.42 * (1 - Math.pow((x + 0.35) / 0.95, 2));
        boolean two = Math.abs(u) < 0.36 * (1 - Math.pow((x - 0.45) / 0.8, 2));
        return one ? Math.abs(t) < 0.1 ? 0x9CD26E : 0x67AE48 : two ? 0x4C9040 : Math.abs(y) < 0.13 ? 0x4C9040 : -1;
    }

    private static int petals(double x, double y, double r, double turn, boolean daisy) {
        int n = daisy ? 8 : 5;
        double a = Math.atan2(x, y) + turn;
        double in = Math.hypot(x, y) / r;
        double round = Math.abs(Math.cos(a * n / 2)); // 1 along a petal's middle, 0 between two
        if (in > 0.72 + 0.28 * Math.sqrt(round)) {
            return -1;
        }
        boolean gap = round < 0.3 && in > 0.35;
        return daisy ? gap ? 0xE4DCEB : in < 0.5 ? 0xF6F0F6 : 0xFFFFFF : gap ? 0x8A58C4 : in < 0.5 ? 0x9C68D6 : 0xBC8CF0;
    }
}
