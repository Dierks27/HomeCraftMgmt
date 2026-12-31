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
 * <p><b>In two.</b> What is on her head turns with it and ends at her neck. The long hair, the braids, the bodice and the sleeves'
 * puffs hang on her body, in the waistband's model of her skirt ({@link SkirtArt#BAND}), which CraftBridge Client draws. For who
 * has the pack without it, hair and gown are painted on her skin and her clothes as well.
 */
final class ThimbleArt {

    static final int SKIN = 0xFBD3B4;
    /** Her hair's tones on her face's own picture. */
    static final int HAIR = 0xE7B24A;
    private static final int LIGHT = 0xF1C35F;
    private static final int DEEP = 0xBD842F;
    /** What the game draws at two thirds of its colour is painted a step lighter than it is to be seen: hands, sleeves, legs. */
    private static final int HANDS = 0xFFD6B4;
    private static final int SLEEVE = 0xCF99FF;
    private static final int ROSE = 0xFFB0D0;
    private static final int CUFF = 0xFFDCF0;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        Map<String, String> models = new LinkedHashMap<>(); // in this order every time: the pack is the same file then
        Map<String, byte[]> sheets = new LinkedHashMap<>();
        add(models, sheets, SKIRT, ThimbleGown.skirt()); // none spread over a lap: she never sits
        add(models, sheets, SKIRT + SkirtArt.BAND, body());
        Map<String, Tex> layers = new LinkedHashMap<>();
        layers.put("humanoid/dress_thimble", clothes(false));
        layers.put("humanoid_leggings/dress_thimble", clothes(true));
        return new PeopleArt.Made(skin(), head(), null, null, layers, models, sheets);
    }

    private static void add(Map<String, String> models, Map<String, byte[]> sheets, String name, Sculpt s) {
        String sheet = ClubModels.NS + ":block/" + PeopleArt.DIR + "/" + name;
        models.put(name, s.json(sheet));
        s.lights().forEach(l -> models.put(name + l.tail, s.json(sheet, l)));
        sheets.put(name, s.png());
        sheets.put(name + "_paint", s.paintPng());
    }

    private static Sculpt body() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        ThimbleGown.body(s);
        ThimbleHair.body(s);
        return s;
    }

    // ---- the face --------------------------------------------------------------------------------------------------------

    /**
     * Her face, dot by dot. {@code s} skin; {@code 1 2 3} her hair from light to deep; {@code l L} her lashes; {@code d i g} the
     * pupil, the iris, the light low down in it, {@code W} the one bright light, the same dot in both eyes; {@code b B} brows;
     * {@code c C} cheeks; {@code N n} the nose; {@code u} under the eye; {@code m M} the corners of her mouth, {@code t} teeth,
     * {@code r} her lip. No white beside the iris: on fair skin it is lost, and what is dark is what looks at one.
     */
    private static final String[] FACE = {
            "3222123332122223",
            "2222233ss3322222",
            "33333ssssss33333",
            "3ssssssssssssss3",
            "3ssbbbssssbbbss3",
            "ssBssssssssssBss",
            "sssllLssssLllsss",
            "slddddssssddddls",
            "ssdWddssssdWddss",
            "ssidigssssidigss",
            "ssiggissssiggiss",
            "sCCuussssssuuCCs",
            "CcCsMssNnssMsCcC",
            "sCssmttttttmssCs",
            "sssssmrrrrmsssss",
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
            case 'W' -> 0xFFFFFF;
            case 'b' -> 0xB07C3A;
            case 'B' -> mix(0xB07C3A, SKIN, 0.45);
            case 'c' -> cheek;
            case 'C' -> mix(SKIN, 0xF2756C, 0.28);
            case 'N' -> 0xFFE2CC;
            case 'n' -> 0xF1BE9E;
            case 'u' -> 0xF0C2A2;
            case 'm' -> 0xB9524F;
            case 'M' -> mix(0xB9524F, SKIN, 0.5);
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
        RoundInk silk = SkinCanvas.cloth(SLEEVE, 1.4, 4);
        c.cover(Part.BODY, false, silk);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2.4, HANDS);
        c.cover(Part.BODY, true, ThimbleArt::bodice);
        RoundInk hand = SkinCanvas.skin(HANDS);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            // long sleeves, round: light down their middle; and a rose cuff. Nothing white in this light: it would be grey
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9.5 ? hand.at(p, x, y)
                    : shade(SLEEVE, 1.02 - 0.09 * Math.pow(2 * x / p.w - 1, 2) - 0.03 * (y / 10)));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.92); // fingers
            c.round(arm, true, 0, 4, (p, x, y) -> y > 3.5 ? CUFF : shade(SLEEVE, (y < 1.5 ? 1.08 : 1) - ((int) (x * 2) % 3 == 0 ? 0.08 : 0)));
            c.over(arm, Side.TOP).fill(shade(SLEEVE, 1.05));
            c.round(arm, true, 8, 10, (p, x, y) -> y > 9.5 && (int) (x * 2) % 2 == 0 ? SkinCanvas.CLEAR
                    : y < 8.5 ? shade(ROSE, 0.86) : ROSE);
        }
        RoundInk stocking = SkinCanvas.cloth(0xFFF0F8, 1, 11);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // stockings, and rose slippers cut out over the foot
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? shade(ROSE, 0.6) : p.side != Side.TOP && y > 10.5
                    ? shade(ROSE, y > 11.5 ? 0.8 : 1) : stocking.at(p, x, y));
            c.cover(leg, true, (p, x, y) -> p.side == Side.BOTTOM ? shade(ROSE, 0.6) : p.side == Side.TOP || y < 10
                    || y < 11 && p.side == Side.FRONT && Math.abs(x - 2) < 1 ? SkinCanvas.CLEAR : shade(ROSE, y > 11.5 ? 0.8 : 1));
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
            return y > 7.5 && y < 8 ? ROSE : ThimbleHair.shaded(ThimbleHair.plait((m - 2.75) / 0.85, y));
        }
        double edge = p.side == Side.FRONT ? 1.5 + Math.min(0.5, m * 0.5) : 1.5;
        if (y < edge && !(p.side == Side.FRONT && m < 0.3 && y > 0.5)) {
            return y > edge - 0.5 && (int) (x * 2) % 2 == 0 ? 0xF0E0EE : 0xFFFFFF;
        }
        return y > 8 && y < 9 ? 0xFFD968 : SkinCanvas.KEEP;
    }

    /** Over the skin: the puffs at her shoulders; and the skirt round her legs, open over the rose one. */
    private static Tex clothes(boolean skirt) {
        RoundInk folds = SkinCanvas.cloth(SLEEVE, 2, 8);
        if (!skirt) { // the armour's arms are two boxes: her puffs are on her skin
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
        s.seamless(true).nose(2.0, 1.0, 0.5, 0.35, s.plain(0xFFDCC4)).seamless(false);
        ThimbleHair.head(s);
        wreath(s);
        return s;
    }

    /** Her wreath: white daisies and small purple flowers on a twine of leaves, lower behind than before. */
    private static void wreath(Sculpt s) {
        int leaf = s.plain(0x6DAF4B);
        int deep = s.plain(0x4A8A3A);
        for (int i = 0; i < 24; i++) { // the leaves
            double to = Math.IEEEremainder(15.0 * i + 7.5, 360);
            double[] at = ring(to, 5.55);
            double looks = s.lit(to);
            int green = i % 2 == 0 ? leaf : deep;
            s.turned(0, -looks, i % 2 == 0 ? 24 : -20, at[0], at[1], at[2]);
            s.block(at[0], at[1], at[2], 1.7, 0.55, 0.4, green).block(at[0], at[1], at[2], 1.1, 0.95, 0.36, green);
        }
        s.straight().lit(false);
        for (int i = 0; i < 12; i++) {
            boolean daisy = i % 2 == 0;
            int i0 = i;
            double to = Math.IEEEremainder(30.0 * i, 360);
            double r = daisy ? i == 0 ? 1.55 : 1.35 : 1.1;
            double[] at = ring(to, 5.95);
            at[1] += daisy ? 0.1 : -0.1;
            for (int over = 0; over < 2; over++) { // two rounds of petals, one before the other
                double in = over * 0.28;
                double turn = over * 0.35 + i;
                double[] here = ring(to, 5.95 + in);
                double size = r * (1 - over * 0.32);
                s.card((x, y) -> petals(x, y, size, turn, daisy), to, 12, here[0], at[1], here[2], 2 * r + 0.5, 2 * r + 0.5);
            }
            s.card((x, y) -> petals(x, y, r, i0, daisy), to + 180, 0, ring(to, 5.7)[0], at[1], ring(to, 5.7)[2], 2 * r + 0.5, 2 * r + 0.5);
            double[] mid = ring(to, 6.4);
            s.card((x, y) -> Math.hypot(x, y) > r * 0.34 ? -1 : x - y > r * 0.18 ? daisy ? 0xF0A81E : 0xF6C94E : daisy ? 0xFFCE42 : 0xFFE99A, to, 12,
                    mid[0], at[1], mid[2], r, r);
        }
    }

    /** A place on the wreath: {@code to} degrees round her head, {@code r} from its middle. */
    private static double[] ring(double to, double r) {
        double a = Math.toRadians(to);
        double wide = Math.pow(Math.pow(Math.abs(Math.sin(a)), 3) + Math.pow(Math.abs(Math.cos(a)), 3), -1 / 3.0); // her head is not quite round
        return new double[]{Math.sin(a) * r * wide, 7.85 + 0.7 * Math.cos(a), 0.1 - Math.cos(a) * r * wide};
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
