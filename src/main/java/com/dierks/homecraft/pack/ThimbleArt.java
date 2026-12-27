package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble, the castle's young princess: golden hair down to the small of her back, half of it swept up behind and tied
 * with a big soft rose bow; blue-green eyes and a laugh; a violet gown with long sleeves and a small puff at the shoulder, its
 * skirt open before her over a rose one, cream lace at the collar, the cuffs and the hem. Still the hostess who sews: the
 * bow's knot is held by a cream button with four holes, for whoever walks behind her.
 *
 * <p><b>Her hair is in two parts.</b> What is on her head ends at her neck; the long fall hangs on her body, on the waistband
 * CraftBridge Client draws ({@link #waist}), so that it lies on her back when she turns, nods or curtseys. Without the mod the
 * same hair is painted on her back ({@link #fallen}).
 *
 * <p>Her face is her own, dot by dot ({@link #FACE}): {@link FaceArt}'s eyes have white at their outer side.
 */
final class ThimbleArt {

    static final int SKIN = 0xFBD3B4;
    /** Her hands and her neck, in the shade of the game's own light: a step lighter, or they are grey beside her face. */
    private static final int HAND = 0xFFDABB;
    /** Her hair: where the light falls, all of it, and further in. */
    private static final int LIGHT = 0xF6D27A;
    static final int HAIR = 0xE3AE45;
    private static final int DEEP = 0xB9822C;
    private static final int VIOLET = 0xCDA6FA;
    private static final int ROSE = 0xF59AC0;
    /** The rose of her underskirt, which stands in the shade: a step lighter. */
    private static final int FULL_ROSE = 0xFFA9CC;
    private static final int CREAM = 0xFFF6EA;
    private static final int GOLD = 0xF5C95A;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        Map<String, String> more = new LinkedHashMap<>();
        String sheet = ClubModels.NS + ":block/" + PeopleArt.DIR + "/" + SKIRT;
        Sculpt waist = waist();
        more.put(SKIRT, ThimbleSkirt.json(sheet, false));
        more.put(SKIRT + SkirtArt.SEATED, ThimbleSkirt.json(sheet, true));
        more.put(SKIRT + SkirtArt.BAND, waist.json(sheet + SkirtArt.BAND));
        Map<String, Tex> gown = new LinkedHashMap<>(); // in the same order every time, or the pack is another one after each start
        gown.put("humanoid/dress_thimble", clothes(false));
        gown.put("humanoid_leggings/dress_thimble", clothes(true));
        Map<String, byte[]> sheets = new LinkedHashMap<>();
        sheets.put(SKIRT, ThimbleSkirt.png(VIOLET, FULL_ROSE, CREAM));
        sheets.put(SKIRT + SkirtArt.BAND, waist.png());
        return new PeopleArt.Made(skin(), head(), null, null, gown, more, sheets);
    }

    // ---- the face --------------------------------------------------------------------------------------------------------

    /** Her face, sixteen dots a row; what each letter is says {@link #ink}. */
    private static final String[] FACE = {
            "2121221221221212",
            "2222222222222222",
            "3333322222333333",
            "2ssssssssssssss2",
            "2ssbbbssssbbbss2",
            "ssBssssssssssBss",
            "sssllLssssLllsss",
            "slddddssssddddls",
            "ssdWddssssdWddss",
            "ssidigssssidigss",
            "ssiggissssiggiss",
            "sCCuussssssuuCCs",
            "CcCqsssNnsssqCcC",
            "sCssmttttttmssCs",
            "ssssssrrrrssssss",
            "ssssssssssssssss"};

    private static int ink(char c) {
        int lash = 0x6B4030;
        int brow = 0xB07C3A;
        int blush = 0xF2756C;
        return switch (c) {
            case '1' -> LIGHT;
            case '2' -> HAIR;
            case '3' -> DEEP;
            case 'l' -> lash;
            case 'L' -> FaceArt.mix(lash, SKIN, 0.5);
            case 'd' -> 0x143C46;
            case 'i' -> 0x2E9A98;
            case 'g' -> 0x63CDBD;
            case 'W' -> 0xFFFFFF;
            case 'b' -> brow;
            case 'B' -> FaceArt.mix(brow, SKIN, 0.45);
            case 'c' -> FaceArt.mix(SKIN, blush, 0.5);
            case 'C' -> FaceArt.mix(SKIN, blush, 0.28);
            case 'N' -> 0xFFE2CC;
            case 'n' -> 0xF1BE9E;
            case 'u' -> 0xF0C2A2;
            case 'm' -> 0xB9524F;
            case 'q' -> FaceArt.mix(0xB9524F, SKIN, 0.5);
            case 't' -> 0xFFFDF8;
            case 'r' -> 0xDB6A6A;
            default -> SKIN;
        };
    }

    /** Her closed eyes, clear everywhere else: two bows of lashes. */
    private static int[] lids() {
        Tex t = new Tex(16, 16);
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 5; i++) { // from beside the eye's outer corner to its inner one
                int x = side == 0 ? 1 + i : 14 - i;
                for (int y = 6; y <= 10; y++) {
                    t.set(x, y, y == 7 && i > 0 ? shade(SKIN, 0.94) : SKIN);
                }
                t.set(x, i < 2 || i == 4 ? 9 : 10, i == 4 ? ink('L') : ink('l'));
            }
        }
        return t.px;
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        RoundInk bare = SkinCanvas.skin(SKIN);
        RoundInk hair = SkinCanvas.hair(DEEP, 5);
        c.cover(Part.HEAD, false, (p, x, y) -> p.side == Side.BOTTOM ? bare.at(p, x, y) : hair.at(p, x, y));
        Panel front = c.panel(Part.HEAD, Side.FRONT);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                front.dot(x, y, ink(FACE[y].charAt(x)));
            }
        }
        RoundInk silk = SkinCanvas.cloth(VIOLET, 1.5, 3);
        c.cover(Part.BODY, false, silk);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2.6, HAND);
        c.cover(Part.BODY, true, ThimbleArt::bodice);
        RoundInk hand = SkinCanvas.skin(HAND);
        RoundInk sleeve = SkinCanvas.cloth(VIOLET, 1.2, 5);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9.5 ? hand.at(p, x, y)
                    : sleeve.at(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.9); // fingers
            // the top of the puff, close to the shoulder; and a cuff of lace that opens over the hand
            c.round(arm, true, 0, 2, ThimbleArt::puff);
            Panel top = c.over(arm, Side.TOP);
            top.ink((x, y) -> puff(top, x, 1));
            c.round(arm, true, 8.5, 10, (p, x, y) -> y < 9 ? shade(CREAM, 0.9) : y < 9.5 || (int) (x * 2) % 2 == 0 ? CREAM
                    : SkinCanvas.CLEAR);
        }
        RoundInk stocking = SkinCanvas.cloth(0xFBEFF6, 1, 11);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // stockings, and rose slippers cut out over the foot
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? shade(ROSE, 0.6) : p.side != Side.TOP && y > 10.5
                    ? shade(ROSE, y > 11.5 ? 0.8 : 1.06) : stocking.at(p, x, y));
            c.cover(leg, true, (p, x, y) -> p.side == Side.BOTTOM ? shade(ROSE, 0.6) : p.side == Side.TOP || y < 10
                    || y < 11 && p.side == Side.FRONT && Math.abs(x - 2) < 1 ? SkinCanvas.CLEAR : shade(ROSE, y > 11.5 ? 0.8 : 1.06));
        }
        return c;
    }

    // ---- the gown --------------------------------------------------------------------------------------------------------

    /** The puff at her shoulder, in small gathers. */
    private static int puff(Panel p, double x, double y) {
        double gather = (int) (x * 2) % 3 == 0 ? 0.93 : 1.03;
        return shade(FaceArt.mix(VIOLET, 0xFFFFFF, 0.16), gather * (y > 3 ? 0.92 : 1));
    }

    /** The bodice, close to her on the skin's outer layer: a round lace collar, soft seams, her hair down her back. */
    private static int bodice(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side == Side.BOTTOM) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.BACK && fallen(x, y) != SkinCanvas.CLEAR) {
            return fallen(x, y);
        }
        if (p.side == Side.FRONT && before(x - 4, y) != SkinCanvas.CLEAR) {
            return before(x - 4, y);
        }
        double m = Math.abs(x - p.w / 2.0);
        if (y < 1.5 && !(p.side == Side.FRONT && m < 0.3 && y > 0.5)) { // the collar, two round halves
            double edge = p.side == Side.FRONT ? 1.5 - Math.max(0, 1 - m) * 0.5 : 1;
            if (y < edge) {
                return shade(CREAM, y > edge - 0.5 && (int) (x * 2) % 2 == 0 ? 0.88 : 1);
            }
        }
        if (y > 7.5 && y < 8) {
            return GOLD;
        }
        double seam = p.side == Side.FRONT || p.side == Side.BACK ? Math.abs(m - (2.6 - y * 0.1)) : 9;
        return shade(SkinCanvas.cloth(VIOLET, 1, 4).at(p, x, y), seam < 0.26 ? 0.9 : m < 2 ? 1.05 : 1);
    }

    /** Her long hair as it is painted on her back, for who sees no more than that: strands in three tones, curled ends. */
    private static int fallen(double x, double y) {
        double m = Math.abs(x - 4);
        int lock = (int) ((x + 0.2 * Math.sin(y * 0.9)) / 1.15);
        double end = 10.4 + (lock % 2 == 0 ? 0.6 : 0) - m * 0.12;
        if (m > 3.5 - (y > end - 1 ? 0.5 : 0) || y > end) {
            return SkinCanvas.CLEAR;
        }
        double in = (x + 0.2 * Math.sin(y * 0.9)) / 1.15 - lock;
        return painted(in, lock, (y > end - 1.2 ? 0.92 : 1) + 0.04 * Math.sin(y * 2 + lock));
    }

    /** A dot of a painted lock, {@code in} of the way across it: lighter than on her head, as the game shades her body. */
    private static int painted(double in, int lock, double f) {
        return shade(in < 0.3 ? 0xE0A03C : lock % 2 == 0 ? 0xFFC757 : 0xFFD978, f);
    }

    /** The two locks before her shoulders, painted; {@code x} from the middle of her chest. */
    private static int before(double x, double y) {
        double m = Math.abs(x) + 0.2 * Math.sin(y * 0.9);
        double end = x < 0 ? 6.6 : 7.4;
        double thin = Math.max(0, y - end + 2) * 0.35;
        return y > end || m < 2.4 + thin || m > 3.8 ? SkinCanvas.CLEAR : painted((m - 2.4) / 1.4, x < 0 ? 1 : 0, y > end - 1 ? 0.92 : 1);
    }

    /** What the armour's plan is for: the puffs at the shoulders; and the skirt as the game itself can draw it. */
    private static Tex clothes(boolean skirt) {
        RoundInk folds = SkinCanvas.cloth(VIOLET, 2, 8);
        if (!skirt) {
            return Clothes.humanoid((p, x, y) -> !p.part.arm() || p.side == Side.BOTTOM || p.side == Side.TOP || y < 1.5
                    || y > 4 || (y < 2 || y > 3.5) && Math.min(x, p.w - x) < 0.5 ? SkinCanvas.CLEAR : puff(p, x, y));
        }
        return Clothes.humanoid((p, x, y) -> {
            if (p.side == Side.TOP || p.side == Side.BOTTOM || p.part.arm()) {
                return SkinCanvas.CLEAR;
            }
            if (p.part == Part.BODY) {
                return y < 7.5 ? SkinCanvas.CLEAR : p.side == Side.BACK && fallen(x, y) != SkinCanvas.CLEAR ? fallen(x, y)
                        : y < 8 ? GOLD : folds.at(p, x, y);
            }
            if (y > 9.5) {
                return y < 10 || y < 10.5 && (int) (x * 2) % 2 == 0 ? CREAM : SkinCanvas.CLEAR; // over her slippers
            }
            if (p.side == Side.FRONT) { // open before her over the rose one: the plan's leg is her right one, its inner side at 4
                double open = 0.4 + y * 0.2 + Math.max(0, y - 8) * 0.25;
                double past = 4 - x - open;
                if (past < 0) {
                    return shade(SkinCanvas.cloth(ROSE, 1, 6).at(p, x, y), 1.06);
                }
                if (past < 0.5) {
                    return CREAM;
                }
            }
            return folds.at(p, x, y);
        });
    }

    // ---- on her body -----------------------------------------------------------------------------------------------------

    /**
     * What goes with her skirt and sits firmly on her body: the thin golden line at her waist, the lace collar, and her long
     * hair, from her neck to the small of her back. The game draws a back at three quarters of its colour, but in full what
     * leans back by more than half a right angle: so each lock is a row of small scales, close enough to be one smooth fall.
     */
    private static Sculpt waist() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int violet = s.cloth(FaceArt.mix(VIOLET, 0xFFFFFF, 0.05), 31);
        int hip = s.cloth(shade(VIOLET, 0.8), 32); // it is seen in full light, the rest of the gown is not
        int fold = s.cloth(shade(VIOLET, 0.74), 33);
        int gold = s.plain(GOLD);
        int cream = s.plain(CREAM);
        int light = s.hair(LIGHT, 0.6, 51);
        int hair = s.hair(HAIR, 0.7, 52);
        int warm = s.hair(FaceArt.mix(HAIR, LIGHT, 0.45), 0.7, 53);
        int deep = s.hair(FaceArt.mix(HAIR, DEEP, 0.6), 0.7, 54);
        int rim = s.hair(0xF5BC4E, 0.7, 55); // in the shade: lighter paint
        // the waist
        double[][] round = {{-4.75, 0}, {-4.75, -1.9}, {-3.9, -2.8}, {3.9, -2.8}, {4.75, -1.9}, {4.75, 1.9}, {3.9, 2.8}, {-3.9, 2.8},
                {-4.75, 1.9}, {-4.75, 0}};
        s.belt(-1.9, 2.0, 0.5, 0, violet, round);
        s.belt(1.75, 2.3, 0.62, 0, gold, round);
        s.ruffle(-1.7, 6.0, -4.5, 4.0, 16, 2.6, 0.12, 49, 49, 0, hip, fold); // gathered over her hips
        // the collar: two round halves of lace that lie on her shoulders, in full light under her chin
        double[] low = {8.75, 8.45, 8.4, 8.65};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                s.plate(0, side * (0.7 + i * 0.95), low[i], -3.3, 1.02, 1.7, 0.1, 48, 0, cream);
                s.plate(0, side * (0.7 + i * 0.95), low[i] - 0.16, -3.4, 0.5, 0.5, 0.1, 48, 0, cream);
            }
        }

        // her hair: what is furthest in, then locks side by side, no two alike
        s.box(-3.4, 0.8, 2.3, 3.4, 10.6, 3.4, deep);
        s.box(-3.0, 9.8, 2.6, 3.0, 11.6, 4.0, deep);
        double[][] locks = { // where, how wide, its end, how proud, how it sways
                {-2.35, 1.5, -0.2, 0.05, 1.0}, {2.35, 1.5, 0.2, 0.0, 3.0}, {-1.15, 1.5, -0.8, 0.2, 2.2}, {1.2, 1.55, -0.5, 0.25, 4.1},
                {0, 1.5, -1.1, 0.4, 5.0}};
        int[] tones = {hair, deep, warm, hair, light};
        for (int i = 0; i < locks.length; i++) {
            double[] l = locks[i];
            fall(s, 180, l[0], l[1], 11.2 - Math.abs(l[0]) * 0.25, l[2], 3.5 + l[3], l[4], tones[i], rim);
        }
        // to both sides a smooth one in the shade, and what is seen of it from the side
        for (int side = -1; side <= 1; side += 2) {
            double end = side < 0 ? 0.9 : 0.5;
            for (int i = 0; i < 3; i++) {
                double y = end + 1 + i * 3.2;
                s.turned(0, 0, side * (i % 2 == 0 ? 3 : -3), side * 3.3, y, 3.4).block(side * 3.3, y + 1.6, 2.95, 1.4, 3.6, 1.1, rim)
                        .block(side * 3.68, y + 1.6, 4.0, 1.35, 3.6, 0.25, rim).straight();
            }
            s.curl(side * 3.45, end + 0.7, 3.5, 0.95, side * 10, rim);
            for (int i = 0; i < 22; i++) {
                s.plate(side * 90, side * 4.3, end + 1 + i * 0.41, 3.0, 1.8, 0.64, 0, 47, 0, hair);
            }
            s.block(side * 3.5, 7.7, -2.85, 1.0, 3.8, 0.6, rim);
            // and one lock lies before her shoulder, from the curl at her cheek down to her heart
            fall(s, 0, side * 3.05, 1.2, 10.1, side < 0 ? 4.4 : 3.7, 3.15, side * 1.5, deep, -1);
            fall(s, 0, side * 3.95, 1.4, 10.1, side < 0 ? 2.9 : 3.5, 3.3, side * 1.5 + 0.6, side < 0 ? hair : warm, -1);
        }
        return s;
    }

    /**
     * One long lock down her back: thin scales, each leaning back just far enough to be lit as a top is, one so close under the
     * other that they are one smooth fall; at its end a round curl.
     *
     * @param to   180: down her back; 0: before her shoulder
     * @param curl the stuff of the curl; below 0 none, a soft point
     */
    private static void fall(Sculpt s, double to, double x, double w, double top, double end, double z, double sway, int stuff,
                             int curl) {
        double back = to == 0 ? -1 : 1;
        double rise = 0.3;
        int n = (int) Math.round((top - end - 1.5) / rise);
        for (int i = 0; i < n; i++) {
            double y = end + 1.5 + i * rise;
            double out = z + 0.3 * Math.sin(Math.PI * Math.min(1, (y - end) / (top - end))) - Math.max(0, y - 9) * 0.1;
            s.plate(to, x + 0.25 * Math.sin(y * 0.62 + sway), y, back * (out + 0.4), w, 0.5, 0, 47, 0, stuff);
        }
        double tip = end + 1.5;
        double cx = x + 0.25 * Math.sin(tip * 0.62 + sway);
        if (curl < 0) { // it ends in a point that turns out
            double[] narrow = {0.95, 0.85, 0.7, 0.5, 0.3};
            for (int i = 0; i < narrow.length; i++) {
                s.plate(to, cx + Math.signum(x) * 0.05 * i * i, tip - (i + 1) * rise, back * (z + 0.4 + 0.06 * i), w * narrow[i], 0.5, 0,
                        47, 0, stuff);
            }
            return;
        }
        cx += Math.signum(x) * 0.12;
        s.block(cx, end + 0.9, back * z, w, 1.2, 1.4, curl).block(cx, end + 0.75, back * z, w * 0.75, 1.5, 1.0, curl);
        s.plate(to, cx, end + 0.6, back * (z + 0.75), w * 1.02, 1.2, 0, 47, 0, stuff);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        s.face(FaceArt.front(skin())).lids(lids(), 74, 58, 96);
        int light = s.hair(LIGHT, 0.7, 51);
        int hair = s.hair(HAIR, 0.8, 52);
        int warm = s.hair(FaceArt.mix(HAIR, LIGHT, 0.45), 0.8, 53);
        int deep = s.hair(DEEP, 0.9, 54);

        // what is furthest in: her head's shape
        s.box(-4.2, 5.4, -4.05, 4.2, 8.25, 4.3, hair);
        s.box(-3.7, 8.0, -3.7, 3.7, 8.7, 3.9, hair);
        s.box(-4.3, 0.6, 0.6, 4.3, 5.6, 4.5, deep);
        s.lit(true).block(0, 7.6, -4.1, 8.4, 1.3, 0.3, hair).lit(false);

        for (int side = -1; side <= 1; side += 2) {
            boolean left = side < 0;
            // half of it swept back from her parting and her temples to the bow: around the head, and how high (degrees)
            sweep(s, side, 0.9, 0.6, 0.0, deep, 1, 37, 20, 34, 36, 27, 50, 14, 62, 4);
            sweep(s, side, 1.3, 0.7, 0.0, left ? hair : deep, 50, 10, 88, 6, 130, 12, 168, 24);
            sweep(s, side, 1.35, 0.8, 0.1, left ? warm : hair, 50, 21, 88, 17, 130, 23, 170, 34);
            sweep(s, side, 1.35, 0.9, 0.25, left ? hair : warm, 2, 44, 20, 42, 44, 33, 88, 27, 135, 33, 172, 45);
            sweep(s, side, 1.3, 0.8, 0.15, left ? light : hair, 3, 55, 26, 52, 52, 44, 92, 38, 138, 43, 173, 54);
            sweep(s, side, 1.4, 0.8, 0.1, left ? hair : warm, 6, 68, 45, 62, 90, 51, 138, 53, 174, 62);
            for (int i = 0; i < 3; i++) { // and over the crown from the parting straight back
                double x = side * (0.55 + 1.15 * i);
                double y = 8.95 - 0.16 * i * i;
                int stuff = i == 0 ? hair : i == 1 ? left ? light : warm : left ? warm : hair;
                strip(s, 1.3, 0.6, stuff, Double.NaN, new double[]{x, y - 0.35, -3.9 + i * 0.15}, new double[]{x * 1.05, y + 0.05, -1.4},
                        new double[]{x, y + 0.05, 1.4}, new double[]{x * 0.75, y - 0.2, 4.0});
            }
            // a small round fringe to each side, one fuller than the other: it bends with her brow, no bar across it
            sweep(s, side, 0.95, 0.7, 0.4, left ? warm : hair, 1, 45, 9, 42, 18, 38, 27, 33, 35, 26, 40, 19);
            if (left) {
                sweep(s, side, 0.8, 0.6, 0.5, light, 5, 48, 13, 45, 22, 41, 31, 35, 38, 28);
            } else {
                sweep(s, side, 0.7, 0.6, 0.5, warm, 3, 49, 12, 46, 21, 42, 29, 37);
            }
            // one slim curl before each ear, to her chin
            double x = side * 4.75;
            strip(s, 0.85, 0.7, left ? warm : hair, side * 26, new double[]{x - side * 0.1, 6.0, -3.6}, new double[]{x + side * 0.15, 4.7, -3.65},
                    new double[]{x + side * 0.05, 3.4, -3.7}, new double[]{x - side * 0.12, 2.1, -3.75}, new double[]{x + side * 0.05, 1.0, -3.8});
            s.lit(true).puff(x - side * 0.1, 0.6, -3.7, 0.6, 0.9, side * -20, left ? hair : warm).lit(false);
        }
        // below it the rest hangs loose, no two locks alike, down to her neck
        double[][] locks = { // around her head, where it ends, how wide, how proud
                {60, 0.9, 1.3, 0.0}, {75, 0.5, 1.4, 0.15}, {90, 0.1, 1.45, 0.25}, {106, 0.5, 1.4, 0.1}, {122, -0.1, 1.5, 0.35}, {138, 0.2, 1.45, 0.15},
                {152, -0.8, 1.5, 0.4}, {166, -1.3, 1.5, 0.3}, {180, -1.7, 1.6, 0.6}};
        int[] right = {deep, warm, hair, deep, warm, hair, deep, hair, light};
        int[] left = {deep, hair, warm, hair, deep, warm, hair, deep, light};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < (side < 0 ? locks.length : locks.length - 1); i++) {
                double to = side * locks[i][0];
                double end = locks[i][1] + (side < 0 ? 0.3 * (i % 2) : 0);
                double[][] way = new double[5][];
                for (int k = 0; k < way.length; k++) {
                    double turn = Math.toRadians(to + 2.5 * Math.sin(k * 1.5 + i * 2));
                    double r = Math.pow(Math.pow(Math.abs(Math.sin(turn)) / 4.6, 4) + Math.pow(Math.abs(Math.cos(turn)) / 4.55, 4), -0.25)
                            + locks[i][3] + 0.13 * k;
                    way[k] = new double[]{r * Math.sin(turn), 6.0 + (end - 6.0) * k / 4, 0.25 - r * Math.cos(turn)};
                }
                strip(s, locks[i][2], 0.9, (side < 0 ? left : right)[i], to, way);
            }
        }
        bow(s);
        return s;
    }

    /** Where something lies on her head: {@code to} degrees round it from her face, {@code up} degrees up, {@code out} proud of it. */
    private static double[] on(double to, double up, double out) {
        double c = Math.cos(Math.toRadians(up));
        double[] v = {c * Math.sin(Math.toRadians(to)), Math.sin(Math.toRadians(up)), -c * Math.cos(Math.toRadians(to))};
        double round = Math.pow(Math.abs(v[0]) / 4.6, 6) + Math.pow(Math.abs(v[2]) / 4.5, 6);
        double r = Math.pow(Math.sqrt(round) + Math.pow(Math.abs(v[1]) / 4.85, 3), -1 / 3.0) + out;
        return new double[]{v[0] * r, 4 + v[1] * r, 0.1 + v[2] * r};
    }

    /** A strand that lies on her head through these places (round it and up, in degrees), in short pieces: one soft bend. */
    private static void sweep(Sculpt s, int side, double w, double d, double out, int stuff, double... way) {
        int n = way.length / 2 - 1;
        double far = 0;
        for (int i = 0; i < n; i++) {
            far += Math.hypot(way[2 * i + 2] - way[2 * i], way[2 * i + 3] - way[2 * i + 1]);
        }
        int steps = (int) Math.max(2, Math.round(far / (w < 1 ? 9 : 19))); // some two pixels each, a fine one shorter: rounder
        double[][] at = new double[steps + 1][];
        for (int k = 0; k <= steps; k++) {
            double part = (double) k / steps * n;
            int i = Math.min(n - 1, (int) part);
            double o = part - i;
            at[k] = on(side * (way[2 * i] + (way[2 * i + 2] - way[2 * i]) * o), way[2 * i + 1] + (way[2 * i + 3] - way[2 * i + 1]) * o, out);
        }
        strip(s, w, d, stuff, Double.NaN, at);
    }

    /**
     * Hair along a way: for each part of it a rounded box as wide as {@code w} that looks away from her head, or, when
     * {@code to} is a number, {@code to} there (degrees round her); each in the light of the side it looks to most.
     */
    private static void strip(Sculpt s, double w, double d, int stuff, double to, double[]... way) {
        for (int k = 0; k + 1 < way.length; k++) {
            double[] a = way[k];
            double[] b = way[k + 1];
            double[] m = {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
            SkirtArt.P up = new SkirtArt.P(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            double len = up.length() + 0.35;
            up = up.unit();
            double around = to;
            double high = 2;
            if (Double.isNaN(to)) { // away from her head
                double x = Math.pow(m[0] / 4.6, 3);
                double y = Math.pow(Math.max(0, m[1] - 4) / 4.8, 3);
                double z = Math.pow((m[2] - 0.1) / 4.5, 3);
                around = Math.toDegrees(Math.atan2(x, -z));
                high = Math.max(2, Math.toDegrees(Math.atan2(y, Math.hypot(x, z))));
            }
            double looks = s.lit(around); // what looks between two sides, or down, would be in the dark: it is turned to the nearer one
            if (high > 48) {
                s.lit(false); // on top it is in full light by itself
                looks = around;
            }
            double c = Math.cos(Math.toRadians(high));
            SkirtArt.P out = new SkirtArt.P(c * Math.sin(Math.toRadians(looks)), Math.sin(Math.toRadians(high)), -c * Math.cos(Math.toRadians(looks)));
            up = up.plus(out, -up.dot(out)).unit();
            SkirtArt.P x = up.cross(new SkirtArt.P(-out.x(), -out.y(), -out.z())); // the box's own x, y, z: across, up, in
            double[] turn = Sculpt.angles(new double[]{x.x(), up.x(), -out.x(), x.y(), up.y(), -out.y(), x.z(), up.z(), -out.z()});
            s.turned(turn[0], turn[1], turn[2], m[0], m[1], m[2]);
            // its face a hair wider than the rest: a strand's own sides are dark, and dark lines between strands look like wood
            s.block(m[0], m[1], m[2], w - 0.3, len - 0.1, d * 0.8, stuff).block(m[0], m[1], m[2] - d * 0.5, w, len, 0, stuff);
        }
        s.straight().lit(false);
    }

    /**
     * The bow, high behind on her head: a knot, two fat round loops that hang a little, wider than high, and two short tails on
     * her hair. For who walks behind her its knot is held by a round button with four holes.
     */
    private static void bow(Sculpt s) {
        int rose = s.cloth(ROSE, 61);
        int pale = s.cloth(0xFFB6D3, 62);
        int fold = s.cloth(0xDD7BA5, 63);
        int knot = s.cloth(0xE27FAA, 64);
        int cream = s.plain(CREAM);
        int hole = s.plain(0x9C6F5C);
        double y = 9.35;
        double z = 5.0;
        double[][] loop = { // each slice: from where, how wide, half as high, how far it hangs (degrees)
                {0.5, 0.7, 0.75, 0}, {1.1, 0.8, 1.2, 1}, {1.8, 0.9, 1.6, 2}, {2.6, 1.0, 1.95, 4}, {3.5, 1.1, 2.1, 6}, {4.5, 1.0, 2.1, 9},
                {5.4, 0.9, 1.85, 12}, {6.2, 0.6, 1.4, 14}};
        int[] tones = {fold, rose, rose, pale, pale, rose, rose, rose};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < loop.length; i++) {
                double[] l = loop[i];
                double x = side * (l[0] + l[1] / 2);
                double deep = i < 2 ? 0.8 + i * 0.15 : 1.1;
                s.turned(0, 0, -side * l[3], 0, y, z).lit(false).block(x, y, z, l[1] + 0.2, 2 * l[2], 1.7 * deep, tones[i]);
                for (int face = 0; face < 2; face++) {
                    double out = face == 0 ? -1 : 1;
                    s.lit(face * 180);
                    s.block(x, y, z + out * (deep - 0.3), l[1] + 0.2, 1.85 * l[2], 0.6, tones[i]);
                    if (i > 0 && i < 5) { // one looks into the loop: a shade that opens from the knot
                        s.block(x, y, z + out * (deep + 0.02), l[1] + 0.02, i == 4 ? 0.8 : 0.3 + i * 0.4, 0.1, fold);
                    }
                }
                if (i > 2) { // its round end: upright, or the light would not reach it
                    double a = Math.toRadians(l[3]);
                    s.lit(side * 90);
                    s.straight().block(x * Math.cos(a) + side * 0.12, y - Math.abs(x) * Math.sin(a), z, l[1], 1.75 * l[2],
                            1.7 * deep, tones[i]);
                }
            }
        }
        s.straight().lit(false).block(0, y, z, 1.4, 2.1, 2.6, knot).block(0, y, z, 1.7, 1.5, 2.4, knot);
        s.lit(true).block(0, y, z - 1.25, 1.4, 1.95, 0.5, knot);
        s.lit(180);
        s.block(0, y, z + 1.25, 1.4, 1.95, 0.5, knot);
        for (int side = -1; side <= 1; side += 2) { // the tails
            s.turned(0, 0, side * 15, 0, y - 0.6, 5.7);
            int stuff = side > 0 ? rose : pale;
            s.block(side * 0.7, y - 2.6, 5.9, 1.6, 3.4, 0.4, stuff).block(side * 0.7, y - 5.1, 5.95, 1.9, 2.0, 0.4, stuff);
            s.straight();
        }
        s.puff(0, y - 0.1, z + 1.6, 1.1, 0.5, 0, cream);
        for (int i = 0; i < 4; i++) {
            s.block(i % 2 * 0.7 - 0.35, y - 0.1 + i / 2 * 0.7 - 0.35, z + 1.75, 0.36, 0.36, 0.4, hole);
        }
        s.lit(false);
    }
}
