package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Pip, whom Lilah greets every time she sees him: the game's own Sunny, <b>the same boy drawn finer</b> and nothing else. His
 * colours are the ones he always had, everything is where it always was: the straight black fringe low over wide-set eyes, the
 * green checked shirt, the blue dungarees on one strap, the grey arm on his left with its cup, wrist and hand, the hems rolled
 * up, the dark shoes with white soles. New are only blinking, the ends of his mouth, single hairs,
 * seams and folds. Nothing stands off his head: his hair is painted, light and dark where they always were, and so its
 * outline is the very same.
 *
 * <p>Unlike everybody else's, his face is <b>not</b> laid in full light ({@link Sculpt#lit}): he is as bright, in every room
 * and at every hour, as he always was. He has no sign of his own to be known by; he needs none.
 */
final class PipArt {

    // his colours, as they always were: skin, hair, shirt, denim and arm, each from dark to light
    private static final int[] SKIN = {0xB06537, 0xC1723F, 0xD8844B, 0xF29F5F};
    private static final int[] HAIR = {0x222222, 0x2F2F2F, 0x383838, 0x494949};
    private static final int[] SHIRT = {0x4F6D0F, 0x5B7B14, 0x6C8E23, 0x7A9B32};
    private static final int[] DENIM = {0x2758A0, 0x2F63AF, 0x4172BB, 0x4E7CC1, 0x5987CA};
    private static final int[] GREY = {0x575757, 0x6A6A6A, 0x858585, 0xA3A3A3};
    private static final int[] HEM = {0x5B7CA8, 0x6484B0, 0x7190BC};
    private static final int BUTTON = 0xBABABA;
    private static final int MOUTH = 0x774320;

    /** The lights and darks of his hair, a figure a pixel ({@link #HAIR}), as they always lay: the light lock left in his fringe. */
    private static final String[] HAIR_FRONT = {"12123121", "12323121", "11312211", "01201110"};
    private static final String[] HAIR_TOP =
            {"01223210", "23321332", "11210211", "23321332", "11210211", "23321332", "12232221", "01231210"};
    private static final String[] HAIR_RIGHT = {"12322120", "11312110", "01212011", "00000001", "00000000"};
    private static final String[] HAIR_LEFT = {"02122321", "01121321", "11021210", "10000000", "00000000"};
    private static final String[] HAIR_BACK = {"12131210", "12132101", "01012101"};

    private PipArt() {
    }

    static PeopleArt.Made made() {
        SkinCanvas skin = skin();
        return new PeopleArt.Made(skin, head(skin.panel(Part.HEAD, Side.FRONT)), null, null, java.util.Map.of());
    }

    /** The colour at {@code v} (0 to 1) of a row of them. */
    private static int ramp(int[] of, double v) {
        double at = Math.max(0, Math.min(1, v)) * (of.length - 1);
        int i = Math.min(of.length - 2, (int) at);
        return mix(of[i], of[i + 1], at - i);
    }

    private static double grain(Panel p, double x, double y, double much) {
        return (speck((int) (x * 2), (int) (y * 2), p.part.ordinal() * 7 + p.side.ordinal()) % 5 - 2) * much;
    }

    /** A soft light round a place, 1 in its middle. */
    private static double glow(double x, double y, double cx, double cy, double wide, double high) {
        double a = (x - cx) / wide;
        double b = (y - cy) / high;
        return Math.exp(-a * a - b * b);
    }

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(false);
        c.cover(Part.HEAD, false, PipArt::headSkin);
        face(c.panel(Part.HEAD, Side.FRONT));
        c.cover(Part.BODY, false, PipArt::body);
        looseStrap(c.over(Part.BODY, Side.BACK));
        c.cover(Part.RIGHT_ARM, false, (p, x, y) -> sleeve(p, y) ? shirt(p, x, y) : hand(p, x, y));
        c.cover(Part.LEFT_ARM, false, (p, x, y) -> sleeve(p, y) ? shirt(p, x, y) : greyArm(p, x, y));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) { // the sleeves are rolled up
            c.round(arm, true, 3, 5, PipArt::cuff);
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, PipArt::leg);
            c.round(leg, true, 6, 8, PipArt::hem);
        }
        return c;
    }

    // ---- his head --------------------------------------------------------------------------------------------------------

    /** Skin all round, and the hair as it is cut: long on top, shaved to the neck, a lock before each ear. */
    private static int headSkin(Panel p, double x, double y) {
        double near = p.side == Side.RIGHT ? x : 8 - x; // on a side: 0 at the back, 8 at the face
        return switch (p.side) {
            case TOP -> hair(p, x, y);
            case BOTTOM -> ramp(SKIN, 0.05 + 0.5 * (y > 5 ? (y - 5) / 3 : 0));
            case FRONT -> y < 4 ? hair(p, x, y)
                    : ramp(SKIN, 1.0 - (y < 5 ? 0.33 : 0) - jaw(x, y) + grain(p, x, y, 0.008));
            case BACK -> y < 3 ? hair(p, x, y) : shaved(p, x, y, 0.88);
            default -> {
                if (y < 3 || y < 4 && near > 6 || y < 5 && near > 7) {
                    yield hair(p, x, y);
                }
                if (near < 3 || y < 4) {
                    yield shaved(p, x, y, 1);
                }
                if (near > 6) { // what is left of the lock before his ear
                    yield y < 5 ? 0x7E593D : y < 6 ? near < 7 ? 0x8C5B3A : SKIN[0] : ramp(SKIN, 0.62 - 0.2 * (y - 6));
                }
                boolean ear = y < 5.5 && near < 5;
                boolean in = ear && y > 4.5 && near > 3.5 && near < 4.5;
                yield ear ? in ? SKIN[2] : SKIN[3] : ramp(SKIN, (y < 5 ? 0.67 : 0.42) - 0.16 * (y - 5) + 0.05 * (near - 4) + grain(p, x, y, 0.012));
            }
        };
    }

    /** The lower corners of his face, darker, as they were, each step in two. */
    private static double jaw(double x, double y) {
        int from = (int) (Math.min(x, 8 - x) * 2);
        double[] row = y > 7 ? new double[]{0.7, 0.6, 0.38, 0.24, 0.07} : y > 6 ? new double[]{0.38, 0.27, 0.07} : new double[0];
        return from < row.length ? row[from] : 0;
    }

    /** From hardly any hair to none, down to his neck. */
    private static int shaved(Panel p, double x, double y, double f) {
        int c = y < 4 ? mix(0x574232, 0x6A4E38, y - 3) : y < 5 ? mix(0x6F5038, 0x7E593D, (y - 4) * 1.4) : y < 6 ? 0x8C5B3A
                : y < 7 ? mix(0x9F663F, SKIN[0], (y - 6) * 0.6) : SKIN[0];
        return shade(c, f + (y < 6 ? grain(p, x, y, 0.018) : 0));
    }

    /** Short and straight, combed to his brow: the tones he always had, each lock two hairs that differ a little. */
    private static int hair(Panel p, double x, double y) {
        String[] tones = switch (p.side) {
            case TOP -> HAIR_TOP;
            case RIGHT -> HAIR_RIGHT;
            case LEFT -> HAIR_LEFT;
            case BACK -> HAIR_BACK;
            default -> HAIR_FRONT;
        };
        int tone = tones[(int) y].charAt((int) x) - '0';
        int n = speck((int) (x * 2), 0, p.side.ordinal() * 5 + 11) % 5 - 2;
        return ramp(HAIR, (tone + n * 0.14 - (y % 1 < 0.5 ? 0 : 0.1)) / 3);
    }

    /** Dots, sixteen across. His eyes are his own, dot by dot; new are only the ends of his mouth. */
    private static void face(Panel p) {
        for (int side = 0; side < 2; side++) {
            int out = side == 0 ? 2 : 13; // the outer corner of each eye, and the way to the inner one
            int d = side == 0 ? 1 : -1;
            for (int i = 0; i < 4; i++) { // white outside, black inside, wide apart and calm: no glint, it took his look away
                p.dot(out + i * d, 8, i < 2 ? 0xFFFFFF : 0).dot(out + i * d, 9, i < 2 ? 0xFFFFFF : 0);
            }
        }
        for (int x = 6; x < 10; x++) { // the mouth he always had, its lower corners a little round
            p.dot(x, 12, MOUTH).dot(x, 13, x == 6 || x == 9 ? mix(MOUTH, SKIN[3], 0.3) : MOUTH);
        }
        for (int x : new int[]{5, 10}) { // and its ends; nothing above them, that would be a moustache
            p.dot(x, 12, mix(MOUTH, SKIN[3], 0.62));
        }
    }

    /**
     * The same eyes shut. Round them a dot of what is there anyway: the lids lie a hair before his eyes, and seen aslant some
     * white would show beside them.
     */
    private static int[] lids(Panel face) {
        DressArt.Tex t = new DressArt.Tex(16, 16);
        for (int x0 : new int[]{2, 10}) {
            for (int x = x0 - 1; x < x0 + 5; x++) {
                for (int y = 7; y < 11; y++) {
                    t.set(x, y, face.seen(x, y));
                }
            }
            for (int i = 0; i < 4; i++) {
                t.set(x0 + i, 8, SKIN[2]);
                t.set(x0 + i, 9, i == (x0 == 2 ? 0 : 3) ? mix(0x5A3018, SKIN[2], 0.35) : 0x5A3018);
            }
        }
        return t.px;
    }

    // ---- his clothes -----------------------------------------------------------------------------------------------------

    /** Green checks, a pixel each, woven: where two light threads cross it is lightest. */
    private static int shirt(Panel p, double x, double y) {
        boolean a = (int) x % 2 == 0;
        boolean b = (int) y % 2 == 1;
        int i = (int) (x * 2) + (int) (y * 2);
        double v = (a && b ? 0.97 : a || b ? 0.62 + (i % 2 == 0 ? 0.03 : -0.03) : 0.3);
        boolean side = p.part.arm() && (p.side == Side.RIGHT || p.side == Side.LEFT);
        double fold = p.side == Side.TOP ? 0.04 : -0.03 * y;
        return shade(ramp(SHIRT, v + fold), side ? 0.93 : 1);
    }

    private static boolean sleeve(Panel p, double y) {
        return p.side == Side.TOP || p.side != Side.BOTTOM && y < 5;
    }

    /** The sleeve's rolled end: a light roll, its lower edge in shade. */
    private static int cuff(Panel p, double x, double y) {
        double f = p.side == Side.RIGHT || p.side == Side.LEFT ? 0.84 : 1;
        int c = y < 3.5 ? 0x85A937 : y < 4 ? 0x7DA02E : y < 4.5 ? 0x769B26 : 0x63841D;
        return shade(c, f + grain(p, x, y, 0.012) - ((int) (x * 2) % 4 == 3 && y > 3.5 ? 0.05 : 0));
    }

    /** Denim, {@code v} from dark to light, with its slanting threads. */
    private static int denim(Panel p, double x, double y, double v) {
        int i = (int) (x * 2) + (int) (y * 2);
        return shade(ramp(DENIM, v), 1 + (i % 3 == 0 ? 0.018 : -0.006) + grain(p, x, y, 0.006));
    }

    private static int body(Panel p, double x, double y) {
        boolean front = p.side == Side.FRONT;
        boolean back = p.side == Side.BACK;
        if (p.side == Side.BOTTOM) {
            return denim(p, x, y, 0.02);
        }
        double strap = back ? 8 - x : x; // it goes over his right shoulder and is a pixel wide
        if (p.side == Side.TOP || (front || back) && y < 4) {
            if (strap > 1 && strap < 2) {
                return front && y > 3 ? shade(BUTTON, y < 3.5 ? strap < 1.5 ? 1.12 : 1.04 : strap < 1.5 ? 0.98 : 0.86)
                        : denim(p, x, y, strap < 1.5 ? 0.5 : 0.24);
            }
            if (p.side == Side.TOP) {
                return x > 2 && x < 6 ? ramp(SKIN, y > 3 ? 0.62 : x < 2.5 || x > 5.5 ? 0.3 : 0.05) : shirt(p, x, y);
            }
        }
        if (front && y < 1) { // his collar, open at the neck
            double m = Math.abs(x - 4);
            if (m < 1) {
                return ramp(SKIN, y < 0.5 ? 0.62 : 0.67);
            }
            if (m < 2) {
                return shade(SHIRT[3], y < 0.5 ? 1.06 : 0.98);
            }
        }
        double top = bib(p, x);
        if (y < top) {
            double under = top - y; // the shirt lies in the bib's shade, and gathers above it
            int c = shirt(p, x, y);
            return under < 1 ? shade(c, 0.86) : c;
        }
        if (front && x > 6 && x < 7 && y < 6) { // the button nobody has buttoned
            return BUTTON;
        }
        boolean side = !front && !back;
        double v;
        if (side) { // the seam under his arm
            boolean right = p.side == Side.RIGHT;
            double s = right ? x : 4 - x;
            v = y < top + 1 ? 0.05 : s > 1 && s < 1.5 ? 0 : s > 2 && s < 2.5 ? 0.42 : 0.24 + 0.05 * (s - 2);
        } else {
            double f = front ? x : 8 - x;
            v = front ? 0.28 + 0.72 * glow(f, y, 2.7, 6.8, 2.7, 3.4) : 0.34 + 0.42 * glow(f, y, 3.6, 7, 2.6, 3);
            v += 0.12 * Math.sin((f + y * 0.7) * 1.25) * glow(f, y, 4, 9, 4, 2.6); // folds that run to his waist
            v -= Math.abs(x - 4) > 3.5 ? 0.16 : 0;
        }
        double down = y - top;
        if (down < 0.5) { // the bib's upper edge, turned over and stitched
            v += side ? 0 : 0.2;
        } else if (down < 1 && !side) {
            return shade(denim(p, x, y, v), (int) (x * 2) % 2 == 0 ? 0.88 : 0.96);
        }
        if (y >= 10 && y < 10.5) { // the seam round his waist
            v -= 0.16;
        } else if (y >= 10.5 && y < 11) {
            v += side ? 0.03 : 0.08;
        } else if (y >= 11 && front && x > 3.5 && x < 4) {
            v -= 0.25;
        }
        return denim(p, x, y, v);
    }

    /** Where the bib begins: high on his right, where it is buttoned, hanging down on his left. */
    private static double bib(Panel p, double x) {
        return switch (p.side) {
            case FRONT -> x < 4 ? 4 : x < 5 ? 4.5 : x < 7 ? 5 : x < 7.5 ? 5.5 : 6;
            case RIGHT -> 4;
            case LEFT -> x < 1 ? 5.5 : 5;
            default -> x < 1 ? 5 : x < 3 ? 5 : x < 4 ? 4.5 : 4;
        };
    }

    /** The other strap, unbuttoned, hanging down behind him from its button. */
    private static void looseStrap(Panel p) {
        p.ink((x, y) -> {
            if (x < 1 || x > 2 || y < 5 || y > 10) {
                return SkinCanvas.KEEP;
            }
            double k = y < 5.5 ? 1.12 : y > 9.5 ? 0.8 : y > 9 ? 0.92 : 1;
            return shade(x < 1.5 ? 0x8293AB : 0x77879D, k);
        });
    }

    private static int leg(Panel p, double x, double y) {
        boolean lid = p.side == Side.TOP || p.side == Side.BOTTOM;
        if (p.side == Side.BOTTOM) {
            return shade(0x545454, (int) (y * 2) % 2 == 0 ? 0.86 : 1.06);
        }
        boolean outer = p.side == (p.part == Part.RIGHT_LEG ? Side.RIGHT : Side.LEFT);
        boolean ahead = p.side == Side.FRONT;
        double mid = Math.exp(-(x - 2) * (x - 2) / 1.6);
        if (lid || y < 8) {
            double v;
            if (lid) {
                v = 0.5;
            } else if (ahead || p.side == Side.BACK) { // a light on the knee, folds under it
                v = 0.22 + 0.62 * mid * glow(x, y, 2, ahead ? 3.2 : 2.4, 9, 2.7) + 0.1 * Math.sin((x * 0.5 + y) * 2.2) * (y > 4 ? 1 : 0.3);
            } else { // the long seam down the outside, a hand's crease inside
                double s = p.side == Side.RIGHT ? x : 4 - x;
                v = 0.22 + (outer ? s > 1 && s < 1.5 ? -0.22 : s > 1.5 && s < 2 ? 0.02 : s > 2 && s < 2.5 ? 0.2 : 0
                        : 0.12 * mid * glow(x, y, 2, 2.5, 9, 3));
            }
            return denim(p, x, y, y > 6 && !lid ? 0.02 : v);
        }
        if (y < 10) { // his shins, in the hem's shade above
            double v = (ahead || p.side == Side.BACK ? 0.72 : 0.62) + 0.3 * mid * (ahead ? 1 : 0.5) - (y < 8.5 ? 0.22 : y > 9.5 ? 0.08 : 0);
            return ramp(SKIN, v + grain(p, x, y, 0.012));
        }
        if (y < 11) { // dark shoes, tied in the middle
            int c = ahead && x > 1 && x < 3 ? y < 10.5 ? 0x6E6E6E : 0x5F5F5F : y < 10.5 ? 0x515151 : 0x464646;
            return shade(c, 1 + grain(p, x, y, 0.012));
        }
        boolean light = (ahead || p.side == Side.BACK) && x > 1 && x < 3;
        return shade(light ? 0xD8D8D8 : BUTTON, y < 11.5 ? 1.05 : 0.93);
    }

    /** The trousers' ends, rolled up twice: their paler inside, a fold, a stitched edge. */
    private static int hem(Panel p, double x, double y) {
        boolean mid = (p.side == Side.FRONT || p.side == Side.BACK) && x > 1 && x < 3;
        double v = (mid ? 0.9 : 0.55) - (y > 7 ? 0.4 : 0) - (y > 7.5 ? 0.12 : 0) + (y < 6.5 ? 0.14 : 0);
        double stitch = y > 6.5 && y < 7 && (int) (x * 2) % 2 == 0 ? 0.93 : 1;
        return shade(ramp(HEM, v), stitch + grain(p, x, y, 0.008));
    }

    // ---- his arms --------------------------------------------------------------------------------------------------------

    /** His right one. */
    private static int hand(Panel p, double x, double y) {
        if (p.side == Side.BOTTOM) {
            return ramp(SKIN, x < 2 ? 0.9 : 0.4);
        }
        boolean inner = p.side == Side.LEFT;
        double v = inner ? 0.42 + 0.03 * (y - 6) : 1 - (Math.min(x, 4 - x) < 0.5 ? 0.14 : 0);
        v -= y < 5.5 ? 0.42 : y < 6 ? 0.26 : y < 6.5 ? 0.1 : 0; // the sleeve's shade
        if (y > 10 && (inner || p.side == Side.FRONT && x > 2.5)) { // fingers
            v = inner ? (int) (x * 2) % 2 == 0 ? 0.62 : 0.2 : x < 3 ? 0.8 : y > 11 ? 0.6 : 0.2;
        } else if (y > 11 && p.side == Side.FRONT && x > 1.5 && x < 2) {
            v -= 0.25;
        }
        return ramp(SKIN, v + grain(p, x, y, 0.012));
    }

    /**
     * His left one, as it always was: a grey cup that takes the end of his own arm, open on the inside where one sees his skin,
     * a forearm with a light on it, a dark joint, a hand.
     */
    private static int greyArm(Panel p, double x, double y) {
        if (p.side == Side.BOTTOM) {
            return ramp(GREY, y > 1 && y < 1.5 || y > 3 && y < 3.5 ? 0 : x > 2 ? 0.7 : 0.35);
        }
        boolean inner = p.side == Side.RIGHT;
        boolean outer = p.side == Side.LEFT;
        double front = inner ? x : outer ? 4 - x : 4; // on the sides: how near to his front
        double m = Math.abs(x - 2);
        double in = p.side == Side.FRONT ? x : p.side == Side.BACK ? 4 - x : 4; // before and behind: how far from his body
        double round = 0.68 - 0.34 * Math.max(0, 1.5 - in); // plates are round: darkest beside him
        double v;
        if (y < 6) { // his own arm goes in
            boolean own = inner || p.side == Side.FRONT && x < 1 || p.side == Side.BACK && x > 3;
            if (own) {
                return ramp(SKIN, y < 5.5 ? 0 : 0.12);
            }
            v = y < 5.5 ? 0.12 + (outer && m < 1 ? 0.2 : 0) : outer && m < 1 ? 0.14 : 0; // the cup's rim
        } else if (y < 8) {
            if (inner && m < 1 - (y > 7 ? (y - 7) * 1.4 : 0) && y < 7.5) {
                return ramp(SKIN, y < 6.5 ? 0.55 : 0.67);
            }
            v = inner ? 0.24 : round + (y < 6.5 ? 0.14 : 0) - (y > 7.5 ? 0.12 : 0);
            if (y > 7 && (p.side == Side.FRONT && x > 2 && x < 3 || p.side == Side.BACK && x > 1 && x < 2)) { // a light on the plate
                v = y < 7.5 ? 1 : 0.88;
            }
        } else if (y < 9) { // the joint: two dark rings, a lighter one between
            v = y < 8.5 ? 0 : 0.1 + (m < 1 && !inner ? 0.18 : 0);
        } else {
            v = inner ? 0.42 : round + (y < 9.5 ? 0.12 : 0);
            if (inner) { // the fingers, folded in
                v = y < 10 ? front < 2 ? 0.1 : 0.62 : (int) (x * 2) % 2 == 0 ? 0.5 : 0.06;
            } else if (y > 10.5 && outer && ((int) (x * 2) % 2 == 1) && x < 3.5) { // and from outside
                v -= 0.34;
            } else if (y > 11 && p.side == Side.FRONT && x > 3) { // and the light on its edge
                v = y < 11.5 ? 0.92 : 1;
            } else if (y > 11 && !outer) {
                v += 0.1;
            }
        }
        return shade(ramp(GREY, v), 1 + grain(p, x, y, 0.006));
    }

    /** Only his eyelids, in the head's own light. */
    private static Sculpt head(Panel face) {
        return new Sculpt(Sculpt.On.HEAD).lids(lids(face), 92, 67, 121, 4, 83).plain();
    }
}
