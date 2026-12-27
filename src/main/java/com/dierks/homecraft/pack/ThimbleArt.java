package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble, the princess of Rosebell Castle: a young face with big blue-green eyes and a wide smile, golden hair that falls
 * in long soft waves to her lower back, a slim gold tiara in it, and a violet ball gown with a lilac underskirt and a little
 * lace. She sews: a row of small golden stitches runs round her hem.
 *
 * <p><b>The hair is in two.</b> Down to the neck it is on her head and turns with it. From the shoulders on it lies on her
 * body, in the waistband's model of her skirt ({@link SkirtArt#BAND}), so it stays on her back when she curtseys and on her
 * shoulders when she looks round. For who has the pack without CraftBridge Client, who are drawn no skirt and no waistband, the
 * same hair is painted on her clothes ({@link #waves}).
 */
final class ThimbleArt {

    static final int SKIN = 0xFBD3B4;
    /** Her hair's four tones: the deep one touches her face, or pale hair would run into fair skin. */
    static final int HAIR = 0xE3AE45;
    private static final int LIGHT = 0xF6D27A;
    private static final int DEEP = 0xB9822C;
    private static final int GAP = 0x9A6A24;
    /** What lies in the shade of her face or stands in the game's half light is painted a step lighter than it is to be seen. */
    private static final int BODY_SKIN = 0xFFE6D2;
    private static final int VIOLET = 0xB184EC;
    private static final int LILAC = 0xD9B8FA;
    /** The same two on her sleeves, which the game draws at two thirds of their colour. */
    private static final int SLEEVE = 0xE2C2FF;
    private static final int PUFF = 0xD0A2FF;
    private static final int CREAM = 0xFFF8EE;
    private static final int GOLD = DressArt.GOLD;

    /** Her skirts, for a client that draws them: her gown's name after {@code dress_}. */
    static final String SKIRT = "skirt_thimble";

    private ThimbleArt() {
    }

    static PeopleArt.Made made() {
        Map<String, String> models = new LinkedHashMap<>();
        Map<String, byte[]> sheets = new LinkedHashMap<>();
        add(models, sheets, SKIRT, skirt()); // none spread over a lap: she never sits
        add(models, sheets, SKIRT + SkirtArt.BAND, waist());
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

    /**
     * Her long hair as it is painted: waves side by side, light where they bend out, deep where they bend in, each a little out
     * of step with the next.
     *
     * @param x across it, in pixels
     * @param y down it from the shoulder
     */
    private static int waves(double x, double y, int salt) {
        double at = x + 0.4 * Math.sin(y * 1.45 + salt);
        int lock = (int) Math.floor(at / 2);
        double in = at / 2 - lock;
        double bend = Math.sin(y * 1.45 + lock * 0.8 + salt + in);
        int c = in < 0.25 ? 0xD39B40 : bend > 0.55 ? 0xFFDC82 : bend < -0.8 ? 0xE5AE4A : 0xFFC658; // a step lighter: it is in the shade
        return shade(c, 1 + (speck((int) (x * 2), (int) (y * 2), salt) % 5 - 2) * 0.012);
    }

    /** How far down her back this lock of the painted hair reaches: none as long as the next. */
    private static double length(double x) {
        return 10.4 + new double[]{-1.4, 0.2, -0.5, 0.6, 0.3, -0.7, 0.4, -1.2}[Math.max(0, Math.min(7, (int) x))];
    }

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        c.cover(Part.HEAD, false, SkinCanvas.skin(SKIN));
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> waves(x + s.ordinal() * 3, y, 4));
        }
        Panel front = c.panel(Part.HEAD, Side.FRONT);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                front.dot(x, y, ink(FACE[y].charAt(x)));
            }
        }
        // the gown, closed up to her neck
        RoundInk silk = SkinCanvas.cloth(mix(VIOLET, PUFF, 0.5), 1.2, 4);
        c.cover(Part.BODY, false, (p, x, y) -> shade(silk.at(p, x, y), p.side == Side.FRONT ? 1.04 - 0.05 * Math.abs(x - 4) / 4 : 1));
        c.band(Part.BODY, false, 10, 10.5, GOLD);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2, BODY_SKIN);
        // a small round collar, cream, in two halves
        Panel collar = c.over(Part.BODY, Side.FRONT);
        collar.ink((x, y) -> {
            double m = Math.abs(x - 4);
            double r = Math.hypot((m - 1.35) / 1.55, (y - 0.1) / 1.75);
            return r > 1 || m < 0.25 && y > 0.5 ? SkinCanvas.KEEP : r > 0.78 ? shade(CREAM, 0.9) : CREAM;
        });
        // the hair on her back and over her shoulders
        Panel back = c.over(Part.BODY, Side.BACK);
        back.ink((x, y) -> y < length(x) ? waves(x, y, 7) : SkinCanvas.KEEP);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            RoundInk skin = SkinCanvas.skin(BODY_SKIN);
            RoundInk sleeve = SkinCanvas.cloth(SLEEVE, 1.2, 5);
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9.5 ? skin.at(p, x, y)
                    : sleeve.at(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.9); // fingers
            c.round(arm, true, 8.5, 9.5, (p, x, y) -> y > 9 && (int) (x * 2) % 2 == 1 ? shade(CREAM, 0.88) : CREAM); // a cuff of lace
        }
        // a small puff at each shoulder. Its upper end is on the arm itself: the round one round it (waist()) has to hide it
        RoundInk puff = SkinCanvas.cloth(PUFF, 2, 6);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.round(arm, false, 0, 4, puff);
            c.panel(arm, Side.TOP).ink((x, y) -> puff.at(c.panel(arm, Side.TOP), x, y));
            c.round(arm, true, 1.5, 4, (p, x, y) -> y > 3.5 ? (int) (x * 2) % 2 == 0 ? CREAM : shade(CREAM, 0.88)
                    : shade(puff.at(p, x, y), y < 2 ? 1 : y < 3 ? 0.92 : 0.82));
        }
        RoundInk stocking = SkinCanvas.cloth(0xFFF4F6, 1, 11);
        RoundInk slipper = SkinCanvas.cloth(PUFF, 1, 12);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? shade(VIOLET, 0.6) : p.side != Side.TOP && y > 10.5
                    ? slipper.at(p, x, y) : stocking.at(p, x, y));
            c.round(leg, true, 10.5, 12, (p, x, y) -> y > 11.5 ? shade(VIOLET, 0.85) // open over the instep
                    : p.side == Side.FRONT && Math.abs(x - 2) < 1.2 - (y - 10.5) && y < 11.5 ? SkinCanvas.CLEAR : slipper.at(p, x, y));
        }
        return c;
    }

    // ---- the gown --------------------------------------------------------------------------------------------------------

    /**
     * What the game itself can draw over the skin: her long hair, and the skirt round her legs. Bodice and sleeves stay on the
     * skin, slim: the armour's arms are two boxes.
     */
    private static Tex clothes(boolean skirt) {
        RoundInk silk = SkinCanvas.cloth(mix(VIOLET, PUFF, 0.5), 2, 8);
        RoundInk pale = SkinCanvas.cloth(SLEEVE, 2, 9);
        if (skirt) {
            return Clothes.humanoid((p, x, y) -> switch (p.part) {
                case BODY -> p.side == Side.TOP || p.side == Side.BOTTOM || y < 10 ? SkinCanvas.CLEAR : y < 10.5 ? GOLD : silk.at(p, x, y);
                case RIGHT_LEG -> p.side == Side.TOP ? silk.at(p, x, y) : p.side == Side.BOTTOM || y > 11 || Clothes.past(p, x) ? SkinCanvas.CLEAR
                        : y > 10.5 ? (int) (x * 2) % 2 == 0 ? CREAM : shade(CREAM, 0.88) : y > 9 ? pale.at(p, x, y)
                        : y > 8.5 ? CREAM : y > 7.5 && y < 8 && (int) (x * 2) % 4 < 2 ? GOLD : silk.at(p, x, y);
                default -> SkinCanvas.CLEAR;
            });
        }
        return Clothes.humanoid((p, x, y) -> p.part != Part.BODY ? SkinCanvas.CLEAR : switch (p.side) {
            case BACK -> y < length(x) - 0.5 ? waves(x, y, 7) : SkinCanvas.CLEAR;
            case FRONT -> Math.abs(x - 4) > 2 + 0.25 * Math.sin(y * 1.6) && Math.abs(x - 4) < 3.8 - y * 0.05 && y < 8 + (x < 4 ? 0.7 : 0)
                    ? waves(x, y, 9) : SkinCanvas.CLEAR;
            case TOP -> Math.abs(x - 4) > 2.3 || y < 1 ? waves(x, y, 7) : SkinCanvas.CLEAR;
            default -> SkinCanvas.CLEAR;
        });
    }

    // ---- the skirt -------------------------------------------------------------------------------------------------------

    /** A round bell from the waist to the ankles: how high, half as wide, half as deep. */
    private static final double[][] BELL = {{-1.4, 4.6, 2.9}, {-2.7, 6.1, 4.5}, {-4.8, 7.8, 6.6}, {-7.6, 9.2, 8.5}, {-10.4, 10.1, 9.7}};
    private static final double[][] UNDER = {{-8.6, 9.0, 8.4}, {-10.4, 9.8, 9.3}, {-12.8, 10.3, 9.9}};

    /** Silk: quiet, with hardly a fold in it. The folds are the panels themselves. */
    private static int silk(Sculpt s, int rgb, int salt) {
        return s.stuff((x, y) -> shade(rgb, 1 + 0.02 * Math.sin(x * Math.PI / 8 + salt) + (speck(x, y, salt) % 5 - 2) * 0.005));
    }

    /** One panel of a skirt, {@code half} of its ring's angle to both sides, {@code proud} of the bell, in full light. */
    private static void panel(Sculpt s, double[][] bell, double to, double half, double proud, double d, int stuff) {
        double[][] way = new double[bell.length][];
        double a = Math.toRadians(to);
        double b = Math.toRadians(half);
        for (int i = 0; i < way.length; i++) {
            double x = bell[i][1] + proud;
            double z = bell[i][2] + proud;
            double wide = Math.hypot(x * (Math.sin(a + b) - Math.sin(a - b)), z * (Math.cos(a + b) - Math.cos(a - b)));
            way[i] = new double[]{Math.sin(a) * x, bell[i][0], -Math.cos(a) * z, wide};
        }
        s.strand(to, d, new int[]{stuff}, way);
    }

    /** Something small on the bell, {@code y} high, looking out: a stitch, a scallop of lace. */
    private static void trim(Sculpt s, double to, double x, double z, double y, double w, double h, double d, double roll, int stuff) {
        double a = Math.toRadians(to);
        double looks = s.lit(to);
        s.turned(0, -looks, roll, Math.sin(a) * x, y, -Math.cos(a) * z);
        s.block(Math.sin(a) * x, y, -Math.cos(a) * z, w, h, d, stuff).straight().lit(false);
    }

    /** Her ball gown's skirt: violet silk in round folds with a cream edge, lilac under it, and her own row of stitches. */
    private static Sculpt skirt() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int silk = silk(s, VIOLET, 71);
        int sheen = silk(s, shade(VIOLET, 1.05), 72);
        int fold = silk(s, shade(VIOLET, 0.87), 73);
        int lilac = silk(s, LILAC, 74);
        int pale = silk(s, shade(LILAC, 0.92), 75);
        int cream = s.plain(CREAM);
        int edge = s.plain(shade(CREAM, 0.94));
        int gold = s.plain(0xF2BE3C);
        s.drum(-2.2, -1.2, 4.4, -2.7, 2.7, fold); // the cloth close round her waist, where the bell begins
        s.seamless(true);
        for (int i = 0; i < 12; i++) {
            double to = i * 30;
            panel(s, BELL, to + 15, 9, 0.12, 0.5, fold);
            panel(s, BELL, to, 12, 0.24, 0.5, i % 2 == 0 ? sheen : silk);
        }
        for (int i = 0; i < 12; i++) {
            panel(s.seamless(false), UNDER, i * 30 + 15, 10, 0, 0.5, pale);
            panel(s.seamless(true), UNDER, i * 30, 12, 0.04, 0.5, lilac);
        }
        s.seamless(false);
        for (int i = 0; i < 36; i++) { // lace: small round scallops along both edges
            double to = i * 10 + 5;
            double proud = i % 3 == 1 ? 0.45 : 0.6;
            for (int k = 0; k < 2; k++) {
                double[] ring = k == 0 ? BELL[4] : UNDER[2];
                double x = ring[1] + proud - k * 0.2;
                double z = ring[2] + proud - k * 0.2;
                trim(s, to, x, z, ring[0] - 0.1, 1.95, 0.6, 0.4, 0, i % 2 == 0 ? cream : edge);
                trim(s, to, x, z, ring[0] - 0.5, 1.5, 0.4, 0.36, 0, i % 2 == 0 ? cream : edge);
                trim(s, to, x, z, ring[0] - 0.75, 0.8, 0.3, 0.32, 0, i % 2 == 0 ? cream : edge);
            }
            trim(s, to, BELL[4][1] + proud + 0.02, BELL[4][2] + proud + 0.02, BELL[4][0] + 0.95, 1.0, 0.3, 0.4, 0, gold);
        }
        return s;
    }

    // ---- what lies on her body: her long hair, the collar, the bodice --------------------------------------------------------

    private static Sculpt waist() {
        Sculpt s = new Sculpt(Sculpt.On.WAIST);
        int gap = s.hair(GAP, 0.6, 61);
        int deep = s.hair(DEEP, 0.6, 62);
        int hair = s.hair(HAIR, 0.5, 63);
        int light = s.hair(LIGHT, 0.5, 64);
        int silk = silk(s, VIOLET, 65);
        int gold = s.plain(0xF2BE3C);
        int cream = s.plain(CREAM);
        // the bodice, plain and smooth, in the skirt's light; a thin gold line round the waist
        s.drum(-2.4, 0.2, 4.7, -3.0, 2.9, silk);
        s.drum(-1.1, -0.6, 4.95, -3.35, 3.1, gold);
        s.lit(true).block(0, 5.0, -2.7, 8.5, 10.4, 0.8, silk).block(0, 5.0, -2.75, 6.6, 10.4, 0.9, silk);
        s.block(0, -0.8, -2.85, 8.4, 1.2, 0.8, silk).block(0, -0.85, -3.0, 9.2, 0.5, 0.8, gold);
        // the collar under her chin, in two round halves
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 1.3, 10.1, -3.25, 1.4, 0.4, 0, cream);
        }
        s.lit(false);

        // her sleeves' round puffs. Their middle is the arm's own joint: however it swings, the arm comes out of them
        int sheen = silk(s, shade(VIOLET, 1.06), 66);
        int under = silk(s, shade(VIOLET, 0.87), 67);
        s.disc(-5.7, 0, 8.9, 10.2, 1.9, sheen).disc(5.7, 0, 8.9, 10.2, 1.9, sheen).seamless(true); // closed at the top
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 12; i++) {
                puff(s, side * 5.7, i * 30, new int[]{i % 2 == 0 ? sheen : silk, i % 2 == 0 ? sheen : silk, silk, under}, cream);
            }
        }

        s.seamless(false);
        int[] tones = {hair, light, deep};
        // behind: what one sees between the locks, then the locks, in waves, none as long as the next
        s.box(-3.9, 0.8, 2.3, 3.9, 10.2, 3.4, gap).box(-4.4, 3.5, 2.2, 4.4, 9.8, 3.1, deep);
        double[] ends = {1.6, -0.1, 0.8, -1.1, -0.5, -1.4, 0.5, -0.4, 1.2};
        for (int i = 0; i < 9; i++) {
            double x = (i - 4) * 1.12;
            double z = 4.0 - Math.abs(i - 4) * 0.16 + i % 2 * 0.3;
            tress(s, 180 - (i - 4) * 5, x, z, 10.1, ends[i], 1.8, 1.3, 0.3, i * 0.45, 0, -x * 0.16, tones);
        }
        // before: over each shoulder, and one long lock down each side of her chest
        for (int side = -1; side <= 1; side += 2) {
            tress(s, 0, side * 3.2, -3.75, 9.4, side > 0 ? 1.4 : 0.6, 1.5, 1.1, 0.3, 0.6, side * 0.9, side * -0.15, tones,
                    new double[]{side * 4.2, 10.1, -2.2, 1.4});
            tress(s, side * 12, side * 4.25, -3.4, 9.3, side > 0 ? 2.6 : 1.8, 1.5, 1.1, 0.3, 0.2, side * 0.3, side * -0.3, tones,
                    new double[]{side * 4.4, 10.1, -1.8, 1.4});
            // and from the side, behind her arm
            tress(s, side * 100, side * 4.5, 3.2, 9.8, side > 0 ? 1.4 : 2.0, 1.6, 1.0, 0.25, 0.9, 0, side * -0.5, tones);
            tress(s, side * 147, side * 4.35, 3.85, 9.9, side > 0 ? 1.0 : 0.5, 1.6, 1.2, 0.25, 0.4, 0, side * -0.5, tones);
        }
        return s;
    }

    /** A strip of a round puff sleeve about {@code x}, looking {@code to}, with a cream edge below. */
    private static void puff(Sculpt s, double x, double to, int[] silk, int edge) {
        double a = Math.toRadians(to);
        double[][] rings = {{10.3, 1.2}, {9.9, 2.3}, {8.7, 2.85}, {7.1, 2.9}, {6.0, 2.35}};
        double[][] way = new double[rings.length][];
        for (int i = 0; i < rings.length; i++) {
            way[i] = new double[]{x + Math.sin(a) * rings[i][1], rings[i][0], -Math.cos(a) * rings[i][1], rings[i][1] * 0.7};
        }
        s.strand(to, 0.7, silk, way);
        s.strand(to, 0.4, new int[]{edge}, new double[]{x + Math.sin(a) * 2.4, 6.1, -Math.cos(a) * 2.4, 1.4},
                new double[]{x + Math.sin(a) * 2.55, 5.6, -Math.cos(a) * 2.55, 1.2});
    }

    /**
     * One wavy lock: from {@code top} to {@code bottom}, swinging {@code amp} to both sides, it comes {@code from} so
     * far aside and its end curls {@code in}. {@code before}: where it comes from. {@code tones}: its own, the one where a wave bends out to the light, the one where it bends in.
     */
    private static void tress(Sculpt s, double to, double x, double z, double top, double bottom, double w, double d, double amp,
                              double phase, double from, double in, int[] tones, double[]... before) {
        int n = (int) Math.round((top - bottom) / 1.35);
        double step = Math.PI * 2 / 4.6;
        double[][] way = new double[n + 1][];
        int[] stuff = new int[n];
        double a = Math.toRadians(to);
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n;
            double off = amp * Math.sin(phase + i * step);
            double bend = Math.cos(phase + (i + 0.5) * step);
            double out = 0.2 * Math.cos(phase + i * step) - (k > 0.8 ? 0.5 * (k - 0.8) / 0.2 : 0);
            double wide = w * (k < 0.75 ? 1 + 0.1 * Math.sin(i * 1.9 + phase) : 1 - 0.5 * (k - 0.75) / 0.25);
            double aside = in * Math.max(0, k - 0.6) / 0.4 + from * Math.max(0, 0.35 - k) / 0.35;
            way[i] = new double[]{x + Math.cos(a) * off + Math.sin(a) * out + aside,
                    top - (top - bottom) * k, z + Math.sin(a) * off - Math.cos(a) * out, wide};
            if (i < n) {
                stuff[i] = tones[bend > 0.6 ? 1 : bend < -0.75 ? 2 : 0];
            }
        }
        if (before.length > 0) {
            List<double[]> all = new ArrayList<>(List.of(before));
            all.addAll(Arrays.asList(way));
            way = all.toArray(new double[0][]);
            int[] whole = new int[stuff.length + before.length];
            Arrays.fill(whole, tones[0]);
            System.arraycopy(stuff, 0, whole, before.length, stuff.length);
            stuff = whole;
        }
        s.strand(to, d, stuff, way);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int gap = s.hair(GAP, 0.6, 51);
        int deep = s.hair(DEEP, 0.6, 52);
        int hair = s.hair(HAIR, 0.5, 53);
        int light = s.hair(LIGHT, 0.5, 54);
        int[] tones = {hair, light, deep};
        s.face(FaceArt.front(skin())).lids(lids(), 74, 58, 96);
        s.nose(2.0, 1.0, 0.5, 0.35, s.plain(0xFFDCC4));

        // the crown: hair laid from a parting in the middle down to both sides, lock beside lock
        s.box(-4.4, 1.0, -3.4, 4.4, 7.2, 4.3, deep).box(-0.4, 8, -3.8, 0.4, 8.85, 3.6, gap);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {
                double z = -3.4 + i * 1.42;
                double up = 9.2 - Math.abs(i - 2) * 0.09;
                int tone = i % 3 == 1 ? light : hair;
                s.turned(0, side * (i - 2) * 5, side * -9, side * 0.2, up, z);
                s.block(side * 1.6, up - 0.45, z, 3.0, 0.9, 1.6, tone);
                s.turned(0, side * (i - 2) * 5, side * -36, side * 3.0, up - 0.5, z);
                s.block(side * 3.9, up - 0.95, z, 2.5, 0.95, 1.65, i % 3 == 0 ? light : hair).straight();
            }
        }
        // before: two curtains that curve away from her brow and fall beside her cheeks; the deep one touches her face
        for (int side = -1; side <= 1; side += 2) {
            curtain(s, side, 0.6, new int[]{deep}, new double[][]{{0.1, 8.2, -4.5, 1.3}, {1.5, 7.6, -4.5, 1.3},
                    {2.9, 6.8, -4.5, 1.2}, {4.0, 5.6, -4.5, 1.2}, {4.55, 4.1, -4.45, 1.1}, {4.3, 2.5, -4.4, 1.1},
                    {4.75, 0.9, -4.35, 1.1}, {4.4, -0.6, -4.3, 0.7}});
            curtain(s, side, 0.7, new int[]{hair, hair, light, light, hair, hair, light, hair}, new double[][]{{0.2, 8.75, -4.0, 1.2},
                    {1.7, 8.4, -4.2, 1.5}, {3.3, 7.6, -4.5, 1.6}, {4.7, 6.2, -4.6, 1.6}, {5.35, 4.5, -4.45, 1.6},
                    {4.95, 2.9, -4.35, 1.5}, {5.5, 1.3, -4.3, 1.5}, {5.4, 0, -4.2, 1.3}, {4.8, -1.2, -4.2, 0.8}});
            // the same wave from the side
            s.strand(side * 82, 0.9, new int[]{hair, light, hair, hair, light, hair}, new double[]{side * 4.9, 7.6, -3.9, 1.5},
                    new double[]{side * 5.4, 6.0, -4.0, 1.6}, new double[]{side * 5.55, 4.4, -3.8, 1.6}, new double[]{side * 5.45, 2.9, -3.7, 1.6},
                    new double[]{side * 5.75, 1.3, -3.9, 1.6}, new double[]{side * 5.65, 0.2, -4.0, 1.2}, new double[]{side * 5.2, -0.9, -4.0, 0.8});
        }
        // round her head from temple to temple: full waves, no two of a length
        double[] beside = {-2.5, -1.0, 0.5, 2.0, 3.3};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < beside.length; i++) { // on her shoulder they end
                double z = beside[i];
                tress(s, side * (84 + i * 4), side * 4.8, z, 7.5, 0.3 - i % 2 * 0.5, 2.1, 1.2, 0.3, 2.2 - i * 0.4, 0, side * -0.2, tones,
                        new double[]{side * 1.6, 9.2, z * 0.6, 1.4}, new double[]{side * 3.6, 8.75, z * 0.8, 1.8});
            }
            tress(s, side * 135, side * 4.05, 4.15, 7.5, -1.5, 1.9, 1.2, 0.3, 0.3, 0, side * -0.2, tones,
                    new double[]{side * 1.3, 9.15, 1.4, 1.2}, new double[]{side * 3.1, 8.65, 3.2, 1.7});
        }
        for (int i = 0; i < 5; i++) {
            double x = (i - 2) * 1.55;
            tress(s, 180 - (i - 2) * 6, x, 4.75 + i % 2 * 0.2, 7.5, -1.9 - i * 3 % 4 * 0.3, 2.1, 1.2, 0.32, i * 0.45, 0, x * -0.08, tones,
                    new double[]{x * 0.4, 9.2, 1.5, 1.2}, new double[]{x * 0.85, 8.75, 3.5, 1.7});
        }
        tiara(s);
        return s;
    }

    private static void curtain(Sculpt s, int side, double d, int[] tones, double[][] way) {
        for (double[] p : way) {
            p[0] *= side;
        }
        s.strand(0, d, tones, way);
    }

    /** A slim gold tiara in her hair: three low round points, a small stone the colour of her eyes. */
    private static void tiara(Sculpt s) {
        int gold = s.metal(GOLD);
        int pale = s.plain(DressArt.GOLD_LIGHT);
        int stone = s.plain(0x3FB9B0);
        s.lit(true);
        s.belt(8.9, 9.5, 0.5, 0, gold, new double[]{-2.6, -4.2}, new double[]{-1.0, -4.65}, new double[]{1.0, -4.65}, new double[]{2.6, -4.2});
        s.puff(0, 10.2, -4.7, 0.9, 0.5, 0, gold).puff(-1.8, 9.8, -4.45, 0.62, 0.5, -15, gold).puff(1.8, 9.8, -4.45, 0.62, 0.5, 15, gold);
        s.puff(0, 10.15, -4.95, 0.45, 0.4, 0, stone);
        s.block(0, 11.1, -4.7, 0.4, 0.4, 0.45, pale);
        s.lit(180); // its back, seen over her hair
        s.puff(0, 10.2, -4.45, 0.88, 0.3, 180, gold).puff(-1.8, 9.8, -4.2, 0.6, 0.3, 180, gold).puff(1.8, 9.8, -4.2, 0.6, 0.3, 180, gold);
        s.lit(false);
    }
}
