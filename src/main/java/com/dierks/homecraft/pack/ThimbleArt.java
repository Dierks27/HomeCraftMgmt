package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble, the castle's hostess: a young storybook princess who has just picked flowers in the garden and is glad that you
 * came. The owner asked for a new princess, and this one is made anew from the shoes up. One idea leads: <b>two long loose
 * golden braids</b>, the same on both sides, and a thin wreath of little flowers over them. Everything else is quiet: fair
 * skin, blue-green eyes, a simple lilac gown with a cream collar, cuffs and hem, a plain violet sash, cream slippers. That she
 * sews shows in one thing only, a violet heart mended onto her skirt.
 *
 * <p><b>Her hair</b> is in two parts. What lies on her head turns with it and ends just below the neck; the braids, and the long
 * loose hair behind down to the lower back, hang on her waist model ({@link #hanging}), so nothing stands out behind her when
 * she curtseys and nothing sweeps through her shoulders when she looks round. Who has no such models (a client without
 * CraftBridge Client) sees the same hair painted on the gown.
 */
final class ThimbleArt {

    static final int SKIN = 0xFBD3B4;
    /** Hands stand in the shade of the room, the face does not: painted lighter, they are one skin. */
    private static final int HANDS = 0xFFDDC5;

    /** Honey gold: where the light falls, most of it, what lies deeper and touches her face, and the gaps. */
    static final int LIGHT = 0xF8D783;
    static final int HAIR = 0xEAB74E;
    static final int DEEP = 0xC08A32;
    private static final int GAP = 0x9A6A24;
    /** The same for what hangs in the shade of the room: its fronts are drawn at three quarters of their colour. */
    private static final int HAIR_SHADE = 0xFFC64F;
    private static final int DEEP_SHADE = 0xEAA83C;
    private static final int LIGHT_SHADE = 0xFFCF5C;

    private static final int LILAC = 0xD8B4FF;
    private static final int VIOLET = 0x9A62E0;
    private static final int CREAM = 0xFFF3E0;

    private static final int RIBBON = 0xE2C4FF;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";
    /** The panel of the skirt with the patch on it: low, before her at her left. */
    private static final int PATCHED = 11;

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        String sheet = ClubModels.NS + ":block/" + PeopleArt.DIR + "/" + SKIRT;
        Sculpt hanging = hanging();
        Map<String, String> skirts = new LinkedHashMap<>();
        skirts.put(SKIRT, SkirtArt.plain(sheet, false, PATCHED));
        skirts.put(SKIRT + SkirtArt.SEATED, SkirtArt.plain(sheet, true, PATCHED));
        skirts.put(SKIRT + SkirtArt.BAND, hanging.json(sheet + SkirtArt.BAND));
        Map<String, Tex> gown = new LinkedHashMap<>(); // in this order every time: the pack is the same file then
        gown.put("humanoid/dress_thimble", bodice());
        gown.put("humanoid_leggings/dress_thimble", skirt());
        return new PeopleArt.Made(skin(), head(), null, null, gown, skirts,
                Map.of(SKIRT, DressArt.png(cloth(), SkirtArt.SHEET, SkirtArt.SHEET), SKIRT + SkirtArt.BAND, hanging.png()));
    }

    // ---- her face --------------------------------------------------------------------------------------------------------

    /**
     * Her face, dot by dot, as somebody before her sees it: dark eyes on a light face, no white beside the iris (it stares),
     * one light in the same place of both; the family's face ({@link FaceArt}) is another. {@link #dot} has the colours.
     */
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
            "CcCsMssNnssMsCcC",
            "sCssmttttttmssCs",
            "ssssssrrrrssssss",
            "ssssssssssssssss"};

    private static int dot(char c) {
        int lash = 0x6B4030;
        int brow = 0xB07C3A;
        int cheek = 0xF2756C;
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
            case 'b' -> brow;
            case 'B' -> mix(brow, SKIN, 0.45);
            case 'c' -> mix(SKIN, cheek, 0.5);
            case 'C' -> mix(SKIN, cheek, 0.28);
            case 'N' -> 0xFFE2CC;
            case 'n' -> 0xF1BE9E;
            case 'u' -> 0xF0C2A2;
            case 'm' -> 0xB9524F;
            case 'M' -> mix(0xB9524F, SKIN, 0.55);
            case 't' -> 0xFFFDF8;
            case 'r' -> 0xDB6A6A;
            default -> SKIN;
        };
    }

    /** Her eyes shut: two soft bows of lashes where her lower lids are, nothing anywhere else. */
    private static int[] lids() {
        Tex t = new Tex(16, 16);
        int lash = dot('l');
        for (int eye = 0; eye < 2; eye++) {
            for (int i = -1; i < 4; i++) { // from the outer corner
                int x = eye == 0 ? 2 + i : 13 - i;
                for (int y = i < 0 ? 7 : 6; y <= (i < 0 ? 9 : 10); y++) {
                    t.set(x, y, SKIN);
                }
                t.set(x, i == 1 || i == 2 ? 10 : 9, i < 0 ? mix(lash, SKIN, 0.4) : lash);
            }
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
                front.dot(x, y, dot(FACE[y].charAt(x)));
            }
        }
        c.panel(Part.HEAD, Side.BOTTOM).fill(shade(SKIN, 0.86));
        c.cover(Part.BODY, false, SkinCanvas.cloth(LILAC, 1.5, 3));
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2.4, SKIN);
        RoundInk hand = SkinCanvas.skin(HANDS);
        RoundInk silk = SkinCanvas.cloth(LILAC, 1.4, 5);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9.5 ? hand.at(p, x, y)
                    : silk.at(p, x, y));
            // the sleeve down to the wrist, a hair wider than the arm, and a cream cuff that is turned back
            c.round(arm, true, 0, 10, (p, x, y) -> y < 8.5 ? silk.at(p, x, y) : y < 9 ? 0xFFFFFF : CREAM);
            c.over(arm, Side.TOP).ink((x, y) -> silk.at(c.over(arm, Side.TOP), x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.88); // fingers
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // the skirt's own colour under it, cream slippers
            c.cover(leg, false, SkinCanvas.cloth(LILAC, 1, 11));
            c.round(leg, true, 10, 12, (p, x, y) -> y > 11.5 ? 0xD9B98A : y > 10.5 || p.side != Side.FRONT ? CREAM : SkinCanvas.CLEAR);
            c.over(leg, Side.BOTTOM).fill(0xC9A877);
        }
        return c;
    }

    // ---- the gown --------------------------------------------------------------------------------------------------------

    /** A braid painted flat, {@code in} pixels from its middle: links one over the other, or -1 beside them. */
    private static int braid(double in, double y) {
        int half = (int) (Math.abs(in) * 2);
        int down = (int) (y * 2) + half; // each strand comes down to the middle
        int row = down % 3; // three dots to a link: its bright upper side, its middle, and where it goes under the next
        boolean second = down / 3 % 2 == 1;
        return half > 1 ? -1
                : row == 0 ? second ? HAIR_SHADE : LIGHT_SHADE : row == 2 ? shade(DEEP_SHADE, 0.8) : second ? DEEP_SHADE : HAIR_SHADE;
    }

    /** Long hair painted flat: locks side by side in three tones, in soft bends. */
    private static final RoundInk STRANDS = (p, x, y) -> {
        double at = x * 2 + 40 + 1.1 * Math.sin(y * 0.55);
        int tone = switch (speck((int) (at / 2), 5, 23) % 5) {
            case 0 -> LIGHT_SHADE;
            case 1, 2 -> DEEP_SHADE;
            default -> HAIR_SHADE;
        };
        return shade(tone, 1 - 0.08 * y / 12);
    };

    /**
     * The gown's upper part on the armour's plan: the bodice with its small round collar, slightly puffed sleeves; and her hair
     * as it lies on it, both braids before and the long hair behind, for who is not drawn the real ones.
     */
    private static Tex bodice() {
        RoundInk silk = SkinCanvas.cloth(LILAC, 1.6, 4);
        RoundInk puff = SkinCanvas.cloth(shade(LILAC, 1.12), 2.4, 6);
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case BODY -> {
                double m = Math.abs(x - 4);
                boolean front = p.side == Side.FRONT;
                if (p.side == Side.TOP) {
                    yield m < 2.5 ? SkinCanvas.CLEAR : silk.at(p, x, y);
                }
                if (p.side == Side.BOTTOM || y > 10.5) {
                    yield SkinCanvas.CLEAR;
                }
                if (p.side == Side.BACK && y < 10.5 - 0.5 * (speck((int) (x * 2), 3, 8) % 3)) {
                    yield STRANDS.at(p, x, y);
                }
                int plait = front && y < 9.5 && m > 1.5 && m < 3.5 ? y > 7.5 && y < 8 ? RIBBON : braid(m - 2.5, y) : -1;
                if (plait >= 0) {
                    yield plait;
                }
                if (y < 5.5 && (!front && p.side != Side.BACK || m > 3.5)) {
                    yield SkinCanvas.CLEAR; // where the sleeve lies over it
                }
                if (y > 8) { // the sash
                    yield shade(VIOLET, y < 8.5 ? 1.2 : y > 10 ? 0.84 : 1.02 - 0.05 * Math.sin(x * 3));
                }
                double collar = m > 2.5 ? 0 : COLLAR[(int) (m * 2)];
                if (front && y < collar) {
                    yield y > collar - 0.5 ? 0xF6E6DC : 0xFFFCF4;
                }
                yield silk.at(p, x, y);
            }
            // the puff begins under the shoulder, where the skin's own sleeve is seen: no shoulder is square
            // and nothing where it would lie in one plane with the bodice, or in the braids' way
            case RIGHT_ARM -> p.side == Side.BOTTOM || p.side == Side.TOP || y < 1.5 || y > 5 || p.side == Side.LEFT
                    || p.side == Side.FRONT && x > 3 || p.side == Side.BACK && x < 1 ? SkinCanvas.CLEAR
                    : shade(puff.at(p, x, y), y < 2 ? 1.1 : y > 4.5 ? 0.84 : 1);
            default -> SkinCanvas.CLEAR;
        });
    }

    /** How far down her collar reaches, from the middle outwards: two round halves. */
    private static final double[] COLLAR = {1, 2, 2.5, 2.5, 2};

    /** The skirt as the game itself can draw it, on the legs: the violet band, the cream hem. */
    private static Tex skirt() {
        RoundInk folds = SkinCanvas.cloth(LILAC, 2, 8);
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case BODY -> p.side.ordinal() > 3 || y < 7 ? SkinCanvas.CLEAR : y < 10 ? VIOLET : folds.at(p, x, y);
            case RIGHT_LEG -> p.side == Side.TOP ? folds.at(p, x, y) : p.side == Side.BOTTOM || y > 10.5
                    || Clothes.past(p, x) ? SkinCanvas.CLEAR : y > 9.5 ? CREAM : y > 8 && y < 9 ? VIOLET : folds.at(p, x, y);
            default -> SkinCanvas.CLEAR;
        });
    }

    /** Half of the patch, a heart: {@code v} the violet, {@code s} a cream stitch, the right half is its mirror image. */
    private static final String[] PATCH = {
            "...ss.", "..svvs", ".svvvv", ".svvvv", ".svvvv", "..svvv", "...svv", "....sv", ".....s"};

    /** Her skirt's own sheet, for {@link SkirtArt#plain}: soft folds, one violet band, a cream hem, the patch on one panel. */
    private static int[] cloth() {
        Tex t = new Tex(SkirtArt.SHEET, SkirtArt.SHEET);
        for (int column = 0; column < 4; column++) {
            boolean back = column == 1 || column == 2; // the patched panel is one that stands back
            boolean lining = column == 3;
            for (int x = 0; x < SkirtArt.COL; x++) {
                int in = Math.min(x, SkirtArt.COL - 1 - x);
                double fold = lining ? 0.72 : back ? 0.88 + 0.017 * in : 0.95 + 0.016 * in;
                for (int y = 0; y < SkirtArt.CLOTH_ROWS; y++) {
                    double gather = in % 3 == 1 && y < 13 - in ? 0.88 + 0.12 * y / 13 : 1;
                    boolean band = y >= 27 && y < 31;
                    t.set(column * SkirtArt.COL + x, y, shade(band ? VIOLET : LILAC, fold * gather * (band && y == 27 ? 1.12 : 1)));
                }
                for (int y = 0; y < SkirtArt.HEM_ROWS; y++) {
                    t.set(column * SkirtArt.COL + x, SkirtArt.HEM + y, shade(CREAM, Math.min(1, fold + 0.04)));
                }
            }
        }
        for (int y = 0; y < PATCH.length; y++) {
            for (int i = 0; i < 12; i++) {
                char c = PATCH[y].charAt(Math.min(i, 11 - i));
                if (c != '.') {
                    t.set(2 * SkirtArt.COL + 2 + i, 15 + y, c == 's' ? CREAM : VIOLET);
                }
            }
        }
        return t.px;
    }

    // ---- what hangs on her body ------------------------------------------------------------------------------------------

    /**
     * What hangs on her body and not on her head: the sash, both braids, the long loose hair behind. A front is in the shade of
     * the room here, but what leans back by more than half a right angle counts as a top and is not: so every link and every
     * wave is a rounded thing with a bright upper side and a darker one below it.
     */
    private static Sculpt hanging() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int main = s.hair(HAIR, 0.9, 61);
        int light = s.hair(LIGHT, 0.7, 62);
        int deep = s.hair(DEEP, 1.0, 63);
        int gap = s.hair(GAP, 0.8, 64);
        int fair = s.hair(HAIR_SHADE, 0.7, 65);
        int pale = s.hair(LIGHT_SHADE, 0.6, 66);
        int low = s.hair(DEEP_SHADE, 0.8, 67);
        int violet = s.stuff((x, y) -> shade(VIOLET, 1.04 + 0.07 * Math.sin(y * 1.6)));
        int ribbon = s.plain(RIBBON);
        // the sash, tied flat
        s.box(-5.25, -1.4, -3.2, 5.25, 1.7, 3.2, violet).box(-4.8, -1.3, -3.45, 4.8, 1.6, 3.45, violet);
        for (int side = -1; side <= 1; side += 2) {
            braid(s, side, new int[]{main, fair, deep, low, light, gap}, ribbon);
        }
        // the long hair behind: loose locks in soft bends, none like its neighbour, the middle ones longest
        s.box(-3.9, 0.4, 2.9, 3.9, 9.6, 3.7, low);
        for (int i = -3; i <= 3; i++) {
            double x = i * 1.24;
            double b = Math.sin(i * 2.1) * 0.35;
            double z = 4.25 - Math.abs(i) * 0.14 + (i & 1) * 0.22;
            double end = -1.7 + Math.abs(i) * 0.5 + (i & 1) * 0.35;
            int stuff = i == 1 ? pale : (i & 1) == 0 ? fair : low;
            path(s, 1.7, 1.3, stuff, 1, x * 1.06 + b * 0.6, 10.0, z, x * 1.05 - b, 7.0, z, x * 1.02 + b, 4.2, z + 0.1,
                    x - b * 0.8, 1.8, z + 0.15);
            path(s, 1.45, 1.1, stuff, 1, x - b * 0.8, 1.9, z + 0.15, x * 0.96 + b * 0.8, end + 1.1, z + 0.2);
            path(s, 0.95, 0.9, stuff, 1, x * 0.96 + b * 0.8, end + 1.2, z + 0.2, x * 0.94, end, z + 0.1);
        }
        return s;
    }

    /** One braid: from under her jaw, over the shoulder's front and down before her to the waist, thinner and thinner. */
    private static void braid(Sculpt s, int side, int[] hair, int ribbon) {
        double y = 9.4;
        for (int i = 0; i < 7; i++) {
            double o = i / 6.0;
            double x = side * (3.55 - 0.75 * o);
            double z = -3.95 - 0.1 * o;
            double w = 2.4 - 0.75 * o;
            double h = 1.62 - 0.3 * o;
            int stuff = hair[i % 2 * 2];
            s.block(x, y - h * 0.3, z + 0.25, w * 0.6, h, 1.2, hair[5]).ends(hair[i % 2 * 2 + 1]);
            for (int half = -1; half <= 1; half += 2) { // two strands that come down to the middle
                double at = x + half * w * 0.24;
                double c = h * 0.86;
                s.turned(54, 0, half * 24, at, y, z);
                s.block(at, y, z, w * 0.52, c, c, stuff).block(at, y, z, w * 0.66, c * 0.72, c * 0.72, stuff);
            }
            s.straight().ends(-1);
            y -= h * 0.82;
        }
        double x = side * 2.75;
        s.block(x, y + 0.35, -4.05, 1.35, 0.7, 1.35, ribbon);
        s.lobe(x, y + 0.1, y - 1.9, -4.05, 1.5, 1.25, side * -0.1, hair[1]);
        s.lobe(x + side * 0.35, y + 0.1, y - 1.5, -4.2, 0.7, 1.1, side * 0.2, hair[3]);
    }

    // ---- her head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int main = s.hair(HAIR, 0.9, 51);
        int light = s.hair(LIGHT, 0.7, 52);
        int deep = s.hair(DEEP, 1.0, 53);
        int gap = s.hair(GAP, 0.8, 54);
        s.face(FaceArt.front(skin())).lids(lids(), 71, 97, 55);

        // the mass of it, round from above; its darkest where it meets the face
        s.drum(3.0, 7.6, 4.8, -3.4, 4.9, deep);
        s.drum(7.4, 8.7, 4.6, -4.4, 4.7, main);
        s.drum(8.6, 9.3, 3.8, -3.6, 3.9, main);

        // before: two soft curtains from a parting in the middle to over the ears
        s.lit(true);
        s.block(0, 7.9, -4.15, 8.4, 1.3, 0.4, deep);
        for (int side = -1; side <= 1; side += 2) {
            path(s, 1.1, 0.7, deep, side, 0.1, 7.7, -4.4, 2.3, 7.2, -4.45, 4.05, 6.1, -4.35, 4.5, 4.2, -4.1, 4.55, 2.2, -3.9);
            path(s, 1.25, 0.9, main, side, 0.25, 8.3, -4.55, 2.5, 7.8, -4.65, 4.4, 6.5, -4.4, 5.0, 4.6, -3.9);
            path(s, 0.8, 0.8, light, side, 0.35, 8.9, -4.4, 2.6, 8.5, -4.6, 4.6, 7.3, -4.2);
            // a short wisp at the temple, its end curling in
            path(s, 0.6, 0.5, main, side, 4.1, 5.6, -4.5, 4.3, 4.1, -4.55, 3.95, 3.1, -4.5);
        }
        s.lit(false);

        // the sides, combed over the ears to where the braids begin, and the braids' first links: from behind the ear
        // forward over the shoulder; the rest hangs on her body
        for (int side = -1; side <= 1; side += 2) {
            s.lit(side * 90);
            double[] from = {-3.2, -1.6, 0.0, 1.6, 3.2};
            int[] tone = {main, deep, main, light, deep};
            for (int i = 0; i < from.length; i++) {
                double z = from[i];
                double x = 4.95 + i % 2 * 0.15;
                double bend = 6.3 + (i * 2 % 5) * 0.28; // not one line round her head
                path(s, 1.2, 1.95, tone[i], side, 4.5, 8.2, z, x + 0.03, bend, z);
                path(s, 1.2, 1.95, tone[i], side, x, bend + 0.35, z, x, 3.9, z + 0.15, x, 1.4, -0.3 + z * 0.72);
            }
            double looks = s.lit(side * 125); // the corner, where the sides go over into the long hair behind
            s.lock(side * 4.35, 7.9, 4.3, 2.3, 9.0, 1.5, -2, -looks, side * -1, main);
            s.lock(side * 4.75, 7.5, 3.7, 1.5, 8.2, 1.4, -2, -looks, side * -2, light);
            s.box(side * 3.6, -0.6, 1.2, side * 4.8, 3, 4.6, deep);
            double[][] rope = {{5.0, 2.6, 0.3}, {5.05, 1.1, -0.9}, {4.95, 0.1, -2.2}, {4.3, -1.1, -3.3}};
            for (int i = 0; i + 1 < rope.length; i++) {
                double[] a = rope[i];
                double[] b = rope[i + 1];
                int stuff = i % 2 == 0 ? main : deep;
                s.lit(side * 90);
                path(s, 1.5, 2.0 - i * 0.1, stuff, side, a[0] + 0.12, a[1], a[2], b[0] + 0.12, b[1], b[2]);
                s.lit(true);
                path(s, 1.9 - i * 0.1, 1.7, stuff, side, a[0] - 0.1, a[1], a[2] - 0.1, b[0] - 0.1, b[1], b[2] - 0.1);
            }
            s.lit(false);
        }

        // behind: long loose locks in soft bends, down over the neck
        s.box(-4.0, -1.2, 3.4, 4.0, 7.5, 4.4, deep);
        s.lit(180);
        for (int i = -3; i <= 3; i++) {
            double x = i * 1.32;
            double z = 5.0 - Math.abs(i) * 0.16 + (i & 1) * 0.2;
            double b = Math.sin(i * 2.1) * 0.35;
            int stuff = i == 1 ? light : (i & 1) == 0 ? main : deep;
            s.lit(false);
            path(s, 1.5, 1.2, stuff, 1, x * 0.3, 9.1, 2.2, x * 0.72, 8.5, z - 1.0);
            s.lit(180);
            path(s, 1.8, 1.2, stuff, 1, x * 0.75, 8.7, z - 0.8, x * 0.98 + b * 0.4, 6.8, z, x + b, 4.2, z, x - b, 1.9, z);
            // deeper towards their ends: from the neck down it is in the shade of the room
            path(s, 1.8, 1.2, stuff == light ? main : deep, 1, x - b, 2.0, z - 0.02, x * 0.98 + b * 0.6, -0.4 - (i * 5 + 15) % 4 * 0.45, z - 0.02);
        }
        s.lit(false);
        // over the crown, from the parting to both sides
        for (int i = 0; i < 6; i++) {
            double z = -3.3 + i * 1.4;
            double low = 0.07 * (z + 0.1) * (z + 0.1);
            for (int side = -1; side <= 1; side += 2) {
                double bend = (i * 2 % 5 - 2) * 0.24; // none bends where the next does: one sees it when she curtseys
                path(s, 0.8, 1.75, i == 2 ? light : main, side, 0.0, 9.75 - low, z, 2.5 + bend, 9.4 - low - bend * 0.3, z,
                        4.5, 7.4, z);
            }
        }
        s.box(-0.14, 9.0, -2.4, 0.14, 10.0, 2.4, gap);
        wreath(s);
        return s;
    }

    /**
     * A soft lock along these places from its top (x to the {@code side}, y, z...), {@code w} wide in x and {@code d} deep, round
     * where it bends. What is lit never leans over: such a front would count as an underside, the darkest of all.
     */
    private static void path(Sculpt s, double w, double d, int stuff, int side, double... at) {
        for (int i = 0; i + 5 < at.length; i += 3) {
            double x = side * (at[i] - at[i + 3]);
            double y = at[i + 1] - at[i + 4];
            double z = at[i + 2] - at[i + 5];
            double cx = side * (at[i] + at[i + 3]) / 2;
            double cy = (at[i + 1] + at[i + 4]) / 2;
            double cz = (at[i + 2] + at[i + 5]) / 2;
            z = switch (s.shines()) {
                case FRONT -> Math.max(0, z);
                case BACK -> Math.min(0, z);
                default -> z;
            };
            x = switch (s.shines()) {
                case RIGHT -> Math.min(0, x);
                case LEFT -> Math.max(0, x);
                default -> x;
            };
            double len = Math.sqrt(x * x + y * y + z * z);
            s.turned(Math.toDegrees(Math.asin(z / len)), 0, Math.toDegrees(Math.atan2(-x, y)), cx, cy, cz);
            double over = Math.min(w, d) * 0.16;
            s.block(cx, cy, cz, w, len, d, stuff).block(cx, cy, cz, w * 0.72, len + 2 * over, d * 0.8, stuff);
        }
        s.straight();
    }

    /** A thin wreath: seven small flowers over her brow, cream and lilac with yellow middles, and leaves the rest of the way. */
    private static void wreath(Sculpt s) {
        int leaf = s.plain(0x6FB04A);
        int deep = s.plain(0x4C8A36);
        int cream = s.plain(0xFFF8EA);
        int lilac = s.plain(0xDDB8FF);
        int yellow = s.plain(0xFFCF3F);
        for (int i = 0; i < 24; i++) {
            double to = Math.IEEEremainder(15.0 * i, 360);
            double a = Math.toRadians(to);
            double y = 8.15 + 0.75 * Math.cos(a);
            double hx = 5.6;
            double hz = 5.2;
            double x = Math.sin(a) * hx;
            double z = 0.15 - Math.cos(a) * hz;
            double looks = s.lit(to);
            int green = i % 2 == 0 ? leaf : deep;
            s.turned(0, -looks, i % 2 == 0 ? 24 : -20, x, y, z);
            s.block(x, y, z, 1.6, 0.6, 0.45, green).block(x, y, z, 1.0, 0.95, 0.4, green);
        }
        for (int i = -3; i <= 3; i++) {
            double to = i * 21;
            double a = Math.toRadians(to);
            double r = i == 0 ? 1.15 : Math.abs(i) == 3 ? 0.8 : 0.95;
            double y = 8.35 + 0.75 * Math.cos(a) + (i & 1) * -0.2;
            double x = Math.sin(a) * 5.65;
            double z = 0.15 - Math.cos(a) * 5.45;
            int petal = i % 2 == 0 ? cream : lilac;
            double looks = s.lit(to);
            s.turned(0, -looks, 0, x, y, z);
            s.block(x, y, z, 2 * r, 0.9 * r, 0.4, petal).block(x, y, z, 0.9 * r, 2 * r, 0.42, petal);
            s.block(x, y, z, 1.45 * r, 1.45 * r, 0.36, petal).block(x, y, z - 0.2, 0.75 * r, 0.75 * r, 0.5, yellow);
            // its back, in the plain light, or it is a black flower from behind
            s.lit(false).block(x, y, z + 0.1, 2 * r + 0.02, 0.9 * r + 0.02, 0.44, petal);
            s.block(x, y, z + 0.1, 0.9 * r + 0.02, 2 * r + 0.02, 0.46, petal).block(x, y, z + 0.1, 1.45 * r + 0.02, 1.45 * r + 0.02, 0.4, petal);
        }
        s.straight().lit(false);
    }
}
