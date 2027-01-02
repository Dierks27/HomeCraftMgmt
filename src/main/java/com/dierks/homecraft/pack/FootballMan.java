package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Paints the men of the big screen for {@link FootballArt}: Minecraft players in football gear. A body of the player model's own
 * boxes, swung stiffly from hips and shoulders as a {@link Pose} says, and over it the gear like armour: a square helmet with a
 * stripe and bars before the face, shoulder pads, jersey, belt, socks. Turned round, looked at from the high seats
 * ({@link #LOOK_DOWN}) and painted pixel for pixel. Front and back are never alike: a man looking at us shows his face behind the
 * bars, one going away the bare helmet.
 *
 * <p>Measures are the player model's pixels, called units here, {@link #PX} of ours each: right of him, up, before him. Pure.
 */
final class FootballMan {

    /** Pixels to a unit, and units to the side of a man's picture; how far down in it his feet are. */
    static final int PX = 2;
    static final int UNITS = 52;
    static final int CELL = UNITS * PX;
    static final int FEET = 42 * PX;
    static final int DIRS = 16;
    /** How far down the camera looks, degrees. */
    static final double LOOK_DOWN = 20;

    /** What always has the same colour, and what is tinted: in shades of grey. */
    static final int FIXED = 0;
    static final int SHIRT = 1;
    static final int TROUSERS = 2;
    static final int TRIM = 3;
    static final int HELMET = 4;
    static final int LAYERS = 5;

    /** The side of a head's own picture, pixels; the head's middle is the picture's. */
    static final int HEAD = 36;

    // the player model: a cube of a head on a flat body, four legs and arms alike; everything that stands for a man is made of these
    private static final double HEAD_SIDE = 8;
    private static final double BODY_WIDE = 8;
    private static final double BODY_HIGH = 12;
    private static final double BODY_DEEP = 4;
    private static final double LIMB_LONG = 12;
    private static final double LIMB_WIDE = 4;
    /** An arm turns this far under its upper end. */
    private static final double SHOULDER = 2;
    /** Where the few arms and legs bend that must, from the turning point. */
    private static final double ELBOW = 4.5;
    private static final double KNEE = 6;
    /** How far a center's arm is swung forward from his breast, degrees: down to the ball. */
    private static final double SNAP_ARM = 129;
    /** How far the gear stands off the body. */
    private static final double GEAR = 0.5;
    private static final double PAD = 0.8;

    static final int RIM = 0xFF101317;
    private static final int SKIN = 0xAE7C54;
    private static final int GLOVE = 0xE8E8E8;
    private static final int HAIR = 0x3B2A1E;
    private static final int LEATHER = 0x96451A;

    private FootballMan() {
    }

    // ---- turning and shifting ----------------------------------------------------------------------------------------

    /** A turn and a shift in space. */
    record Turn(double[] m) {

        static final Turn NONE = new Turn(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

        Turn then(double... o) {
            double[] r = new double[12];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 4; j++) {
                    r[i * 4 + j] = m[i * 4] * o[j] + m[i * 4 + 1] * o[4 + j] + m[i * 4 + 2] * o[8 + j] + (j == 3 ? m[i * 4 + 3] : 0);
                }
            }
            return new Turn(r);
        }

        Turn at(double r, double u, double f) {
            return then(1, 0, 0, r, 0, 1, 0, u, 0, 0, 1, f);
        }

        /** Swings what hangs down forward (and what stands up backward). */
        Turn swing(double degrees) {
            double c = Math.cos(Math.toRadians(degrees));
            double s = Math.sin(Math.toRadians(degrees));
            return then(1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0);
        }

        /** Swings what hangs down out to his right. */
        Turn aside(double degrees) {
            double c = Math.cos(Math.toRadians(degrees));
            double s = Math.sin(Math.toRadians(degrees));
            return then(c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0);
        }

        /** Turns him to his right, his feet staying where they are. */
        Turn spin(double degrees) {
            double c = Math.cos(Math.toRadians(degrees));
            double s = Math.sin(Math.toRadians(degrees));
            return then(c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0);
        }

        double[] point(double r, double u, double f) {
            return new double[]{m[0] * r + m[1] * u + m[2] * f + m[3], m[4] * r + m[5] * u + m[6] * f + m[7], m[8] * r + m[9] * u + m[10] * f + m[11]};
        }
    }

    enum Part {
        BODY, PADS, ARM, LEG, SHELL, FACE, MASK, BALL
    }

    record Box(Part part, Turn turn, double r0, double u0, double f0, double r1, double u1, double f1) {
    }

    // ---- how a pose bends him ----------------------------------------------------------------------------------------

    /** Where the ball is in the picture. */
    private enum Ball {
        NONE,
        /** Under the arm on the side we see. */
        TUCKED,
        /** In both hands before the breast. */
        BREAST,
        /** In his right hand. */
        HAND
    }

    /** One way to hold oneself, by the numbers. */
    static final class Bend {
        /** Forward from the hips, and the shoulders turned against the hips. */
        double lean = 0;
        double twist;
        /** All of him tipped over forward: falling and lying. */
        double tip;
        /** Off the ground, and how far his middle is before the spot he stands on. */
        double air;
        double ahead;
        /** Left hip and knee, right hip and knee, and the feet apart. */
        double[] leg = {4, 0, -4, 0};
        double apart = 2;
        /** Left shoulder and elbow, right shoulder and elbow, and how far the arms are off the body. */
        double[] arm = {4, 0, 4, 0};
        double left = 5;
        double right = 5;
        /** Raised arms are so much longer, or that big head would hide them. */
        double longer = 2.5;
        Ball ball = Ball.NONE;
        /** The arm we see is stretched out so many units to the ball on the grass before him, or 0; that shoulder goes along. */
        double snaps;

        Bend legs(double... a) {
            leg = a;
            return this;
        }

        Bend arms(double... a) {
            arm = a;
            return this;
        }

        Bend off(double both) {
            left = both;
            right = both;
            return this;
        }
    }

    /**
     * The game's own run: legs and arms swing to and fro as whole blocks, left leg and right arm together. Eight pictures there and
     * back, so 5, 6 and 7 are 3, 2 and 1 again.
     */
    private static Bend stride(int n, double far, double lean) {
        Bend b = new Bend();
        double swing = Math.cos(2 * Math.PI * n / 8);
        b.legs(far * swing, 0, -far * swing, 0);
        b.arms(-far * swing, 0, far * swing, 0);
        b.lean = lean;
        b.apart = 0;
        b.off(4);
        return b;
    }

    /** The first picture that looks the same: who swings back comes by where he was. */
    static Pose same(Pose p) {
        for (Pose first : new Pose[]{Pose.RUN0, Pose.CARRY0, Pose.REACH0, Pose.UP0}) {
            int run = p.ordinal() - first.ordinal();
            if (run > 4 && run < 8) {
                return Pose.values()[first.ordinal() + 8 - run];
            }
        }
        return p == Pose.BACK3 ? Pose.BACK1 : p == Pose.DROP3 ? Pose.DROP1 : p;
    }

    /** How a pose bends him. The limbs stay stiff but where it couldn't be told what he does: the ball under an arm, a knee down. */
    static Bend bend(Pose p) {
        Bend b = new Bend();
        switch (p) {
            case STAND -> {
            }
            case READY -> {
                b.lean = 26;
                b.legs(24, 0, -12, 0).arms(46, 0, 46, 0).off(2);
                b.apart = 7;
            }
            case HOLD -> {
                b.lean = 4;
                b.legs(10, 0, -10, 0);
                b.ball = Ball.BREAST;
            }
            case SET -> { // three points on the ground, the back flat
                b.lean = 74;
                b.ahead = -10; // his feet behind the spot, or the two lines would stand head in head
                b.legs(46, 0, -44, 0).arms(40, 0, 78, 0).off(0);
                b.apart = 4;
            }
            case SNAP -> {
                b.lean = 74;
                b.ahead = -6;
                b.legs(20, 0, 20, 0).arms(74, 0, 74, 0).off(-8);
                b.apart = 32;
                b.twist = 24;
                b.snaps = 18.5;
            }
            case RUN0, RUN1, RUN2, RUN3, RUN4, RUN5, RUN6, RUN7 -> b = stride(p.ordinal() - Pose.RUN0.ordinal(), 52, 9);
            case CARRY0, CARRY1, CARRY2, CARRY3, CARRY4, CARRY5, CARRY6, CARRY7 -> {
                b = stride(p.ordinal() - Pose.CARRY0.ordinal(), 52, 13);
                b.ball = Ball.TUCKED;
            }
            case REACH0, REACH1, REACH2, REACH3, REACH4, REACH5, REACH6, REACH7 -> { // the legs run, the arms are out for somebody
                b = stride(p.ordinal() - Pose.REACH0.ordinal(), 52, 18);
                b.arms(108, 0, 108, 0).off(3);
            }
            case UP0, UP1, UP2, UP3, UP4, UP5, UP6, UP7 -> { // the legs run, the hands are up for the ball
                b = stride(p.ordinal() - Pose.UP0.ordinal(), 52, 5);
                b.arms(152, 0, 152, 0).off(-4);
            }
            case BACK0, BACK1, BACK2, BACK3 -> { // short steps, sitting back, the arms ready before him
                b = stride(2 * (p.ordinal() - Pose.BACK0.ordinal()), 26, 16);
                b.arms(44, 0, 44, 0).off(10);
                b.apart = 5;
            }
            case DROP0, DROP1, DROP2, DROP3 -> {
                b = stride(2 * (p.ordinal() - Pose.DROP0.ordinal()), 30, 2);
                b.ball = Ball.BREAST;
            }
            case GIVE -> {
                b.lean = 14;
                b.twist = 10;
                b.legs(26, 0, -22, 0).arms(20, 0, 66, 0);
                b.right = 22;
                b.ball = Ball.HAND;
            }
            case BLOCK0, BLOCK1 -> {
                double step = p == Pose.BLOCK0 ? 30 : -30;
                b.lean = 20;
                b.legs(step, 0, -step, 0).arms(104, 0, 104, 0).off(0);
            }
            case AIM -> { // the arm with the ball back over his shoulder
                b.lean = -6;
                b.twist = 26;
                b.legs(26, 0, -22, 0).arms(84, 0, 208, 0);
                b.right = -8;
                b.ball = Ball.HAND;
            }
            case THROW -> {
                b.lean = 14;
                b.twist = -20;
                b.legs(30, 0, -30, 0).arms(-24, 0, 106, 0);
                b.left = 10;
                b.right = 0;
            }
            case SWING -> {
                b.lean = 10;
                b.legs(14, 0, -58, 0).arms(52, 0, -36, 0).off(18);
            }
            case KICK -> {
                b.lean = -12;
                b.legs(-12, 0, 84, 0).arms(74, 0, -40, 0).off(18);
            }
            case CATCH -> {
                b.legs(22, 0, -20, 0).arms(152, 0, 152, 0).off(-4);
            }
            case WRAP -> { // both arms round him
                b.lean = 34;
                b.ahead = -3;
                b.legs(38, 0, -36, 0).arms(116, 0, 116, 0).off(10);
            }
            case KNEE -> {
                b.lean = 24;
                b.legs(90, -90, 0, -90).arms(60, 0, 24, 0);
            }
            case KNEE_BALL -> {
                b.lean = 8;
                b.legs(90, -90, 0, -90);
                b.ball = Ball.BREAST;
            }
            case JOY0 -> {
                b.air = 3;
                b.legs(24, 0, -24, 0).arms(178, 0, 178, 0).off(-14);
            }
            case JOY1 -> b.arms(178, 0, 178, 0).off(-34);
            case JOY_BALL0, JOY_BALL1 -> {
                boolean up = p == Pose.JOY_BALL0;
                b.air = up ? 3 : 0;
                b.legs(up ? 24 : 4, 0, up ? -24 : -4, 0).arms(70, 0, 176, 0).off(8);
                b.right = -18;
                b.ball = Ball.HAND;
            }
            case DANCE0 -> { // one leg and one fist to the sky
                b.legs(62, 0, -4, 0).arms(178, 0, 34, 0).off(-20);
                b.right = 20;
            }
            case DANCE1 -> {
                b.legs(-4, 0, 62, 0).arms(34, 0, 178, 0).off(-20);
                b.left = 20;
            }
            case FALL, FALL_BALL -> {
                b.tip = 48;
                b.ahead = -11;
                b.legs(18, 0, -24, 0).arms(96, 0, 74, 0).off(14);
                b.ball = p == Pose.FALL_BALL ? Ball.TUCKED : Ball.NONE;
            }
            case DIVE -> { // stretched out over the grass, both arms ahead
                b.tip = 76;
                b.air = 3;
                b.ahead = -16;
                b.legs(-12, 0, 16, 0).arms(164, 0, 164, 0).off(0);
            }
            case DOWN, DOWN_BALL -> {
                b.tip = 90;
                b.ahead = -16;
                b.legs(0, 0, 0, 0).arms(170, 0, 0, 0).off(18);
                b.apart = 8;
                b.ball = p == Pose.DOWN_BALL ? Ball.TUCKED : Ball.NONE;
            }
            case LIE -> {
                b.tip = -90;
                b.ahead = 16;
                b.legs(0, 0, 0, 0).off(40);
                b.apart = 10;
            }
            case SIT -> {
                b.ahead = -5; // his feet on the spot
                b.legs(84, -84, 84, -84).arms(32, 0, 32, 0).off(4);
                b.apart = 9;
            }
            case WIDE -> b.arms(0, 0, 0, 0).off(88);
            case CROSS -> { // his hands meet and cross over the cap
                b.arms(176, 0, 184, 0).off(32);
                b.longer = 8.5;
            }
            case POINT -> b.arms(4, 0, 92, 0).right = 0;
        }
        return b;
    }

    /** Poses whose head is painted with the body, for it isn't upright. */
    static boolean low(Pose p) {
        return switch (p) {
            case FALL, FALL_BALL, DIVE, DOWN, DOWN_BALL, LIE -> true;
            default -> false;
        };
    }

    /** Arms over the head: their pictures are higher than the others'. */
    static boolean tall(Pose p) {
        return switch (p) {
            case UP0, UP1, UP2, UP3, UP4, UP5, UP6, UP7, AIM, THROW, CATCH, KICK, SWING, JOY0, JOY1, JOY_BALL0, JOY_BALL1, DANCE0, DANCE1 -> true;
            default -> false;
        };
    }

    // ---- the blocks of him -------------------------------------------------------------------------------------------

    /** His blocks, where his head's middle is, and the turn of his shirt. */
    record Body(List<Box> boxes, double[] head, Turn chest) {
    }

    /** @param flip the ball under his left arm: the arm we see */
    static Body body(Pose p, boolean flip) {
        return standing(bend(p), flip);
    }

    /** Once to see how low his lowest corner is, then standing on the grass. */
    static Body standing(Bend b, boolean flip) {
        double low = Double.MAX_VALUE;
        for (Box x : body(b, 0, flip).boxes) {
            for (int c = 0; c < 8; c++) {
                low = Math.min(low, x.turn.point((c & 1) == 0 ? x.r0 : x.r1, (c & 2) == 0 ? x.u0 : x.u1, (c & 4) == 0 ? x.f0 : x.f1)[1]);
            }
        }
        return body(b, b.air - low, flip);
    }

    static Body body(Bend b, double up, boolean flip) {
        List<Box> out = new ArrayList<>();
        double half = BODY_WIDE / 2;
        double deep = BODY_DEEP / 2;
        double thick = LIMB_WIDE / 2;
        Turn all = Turn.NONE.at(0, up, b.ahead).swing(-b.tip).at(0, LIMB_LONG, 0);
        Turn chest = all.swing(-b.lean).spin(b.snaps > 0 && !flip ? -b.twist : b.twist);
        out.add(new Box(Part.BODY, chest, -half - 0.2, -0.3, -deep - 0.2, half + 0.2, BODY_HIGH, deep + 0.2));
        out.add(new Box(Part.PADS, chest, -half - GEAR, 6.6, -deep - 2 * GEAR, half + GEAR, BODY_HIGH + GEAR, deep + 2 * GEAR));
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 2;
            double shoulder = b.arm[i];
            double elbow = b.arm[i + 1];
            double off = side < 0 ? b.left : b.right;
            boolean holds = b.ball == Ball.TUCKED && side < 0 == flip;
            if (holds) {
                shoulder = 0;
                elbow = 80;
                off = 12;
            } else if (b.ball == Ball.BREAST) {
                shoulder = 58;
                elbow = 0;
                off = -14;
            }
            boolean snaps = b.snaps > 0 && side < 0 == flip;
            if (snaps) {
                shoulder = SNAP_ARM;
                off = 0;
            }
            Turn a = chest.at(side * (half + thick), BODY_HIGH - SHOULDER, 0).aside(side * off).swing(shoulder);
            double hand = snaps ? SHOULDER - b.snaps : SHOULDER - LIMB_LONG - (shoulder > 125 && b.ball != Ball.HAND ? b.longer : 0);
            out.add(new Box(Part.PADS, a, -thick - PAD, -3, -thick - PAD, thick + PAD, SHOULDER + PAD, thick + PAD));
            if (elbow == 0) {
                out.add(new Box(Part.ARM, a, -thick, hand, -thick, thick, SHOULDER, thick));
            } else {
                out.add(new Box(Part.ARM, a, -thick, -ELBOW - thick, -thick, thick, SHOULDER, thick));
                Turn e = a.at(0, -ELBOW, 0).swing(elbow).at(0, ELBOW, 0);
                out.add(new Box(Part.ARM, e, -thick, hand, -thick, thick, -ELBOW, thick));
            }
            if (b.ball == Ball.HAND && side > 0) {
                ball(out, a.at(0, hand - 1.6, 0).aside(90));
            } else if (holds) {
                ball(out, chest.at(side * (half + 2.2), 8.2, 4.4));
            }
            Turn t = all.at(side * thick, 0, 0).aside(side * b.apart).swing(b.leg[i]);
            double knee = b.leg[i + 1];
            if (knee == 0) {
                out.add(new Box(Part.LEG, t, -thick, -LIMB_LONG, -thick, thick, 0, thick));
            } else {
                out.add(new Box(Part.LEG, t, -thick, -KNEE - thick, -thick, thick, 0, thick));
                Turn k = t.at(0, -KNEE, 0).swing(knee).at(0, KNEE, 0);
                out.add(new Box(Part.LEG, k, -thick, -LIMB_LONG, -thick, thick, -KNEE, thick));
            }
        }
        if (b.ball == Ball.BREAST) {
            ball(out, chest.at(0, 5.6, 8.2).spin(64));
        }
        // the head stays upright whatever the body does, but for one who falls or lies
        double[] neck = chest.point(0, BODY_HIGH, 0);
        double bow = b.snaps > 0 ? 0 : Math.min(1, b.lean / 74) * HEAD_SIDE / 2; // a center keeps it back: only his hand is at the ball
        double[] head = {neck[0], neck[1] + HEAD_SIDE / 2 - bow * 0.6, neck[2] + bow};
        if (b.tip != 0) {
            head(out, chest.at(0, BODY_HIGH + HEAD_SIDE / 2, 0).swing(b.tip == 48 ? 24 : b.tip == 76 ? 36 : 0));
        }
        return new Body(out, head, chest);
    }

    /** The ball, blocks too, its length before and behind. */
    static void ball(List<Box> out, Turn t) {
        out.add(new Box(Part.BALL, t, -1.8, -1.8, -2.2, 1.8, 1.8, 2.2));
        out.add(new Box(Part.BALL, t, -1, -1, -4, 1, 1, 4));
    }

    /** The ball by itself, level or its right end up by so many degrees, in the middle of a square picture. */
    static int[] ball(int size, double up, double zoom) {
        List<Box> boxes = new ArrayList<>();
        ball(boxes, Turn.NONE.swing(up));
        Canvas c = new Canvas(size, size / 2.0, size / 2.0, zoom);
        c.paint(boxes, ahead(0), false);
        c.rim();
        return c.layers[FIXED];
    }

    /** The head, a cube with a face, and over it the helmet, open before it, with its bars; round the head's middle. */
    static void head(List<Box> out, Turn t) {
        double h = HEAD_SIDE / 2;
        double g = h + 2 * GEAR;
        out.add(new Box(Part.FACE, t, -h, -h, -h, h, h, h));
        out.add(new Box(Part.SHELL, t, -g, -h + 1, -g, g, g, 0.6)); // back and sides
        out.add(new Box(Part.SHELL, t, -g, h - 2, 0, g, g, g)); // the brow
        for (int side = -1; side <= 1; side += 2) { // over the cheeks, and the bars' sides
            out.add(new Box(Part.SHELL, t, side < 0 ? -g : h, -h + 0.4, 0, side < 0 ? -h : g, -1, 2.2));
            out.add(new Box(Part.MASK, t, side < 0 ? -g : h, -2.2, 2, side < 0 ? -h : g, -1.2, g + 1.2));
        }
        out.add(new Box(Part.MASK, t, -g, -2.2, g + 0.4, g, -1.2, g + 1.2));
        out.add(new Box(Part.MASK, t, -h, -h, g + 0.2, h, -h + 0.9, g + 1));
        out.add(new Box(Part.MASK, t, -0.5, -h, g + 0.4, 0.5, -1.2, g + 1.2));
    }

    // ---- painting ----------------------------------------------------------------------------------------------------

    private static final double DOWN_COS = Math.cos(Math.toRadians(LOOK_DOWN));
    private static final double DOWN_SIN = Math.sin(Math.toRadians(LOOK_DOWN));

    /** Which way he looks: on the field, along it and toward the camera. */
    private static double[] ahead(double dir) {
        double way = 2 * Math.PI * dir / DIRS;
        return new double[]{Math.cos(way), Math.sin(way)};
    }

    /** Where a point of him is in the picture, pixels from the spot he stands on: to the right, up. */
    private static double[] seen(double[] p, double[] ahead, double zoom) {
        double along = -ahead[1] * p[0] + ahead[0] * p[2];
        double near = ahead[0] * p[0] + ahead[1] * p[2];
        return new double[]{along * zoom, (p[1] * DOWN_COS - near * DOWN_SIN) * zoom};
    }

    /** A picture while it is painted: its layers, how near each pixel is, and which block it is of. */
    private static final class Canvas {
        final int size;
        /** Pixels to a unit. */
        final double zoom;
        final double midX;
        final double midY;
        final int[][] layers;
        final double[] near;
        final Part[] of;
        final Box[] from;

        Canvas(int size, double midX, double midY, double zoom) {
            this.zoom = zoom;
            this.size = size;
            this.midX = midX;
            this.midY = midY;
            layers = new int[LAYERS][size * size];
            near = new double[size * size];
            Arrays.fill(near, Double.NEGATIVE_INFINITY);
            of = new Part[size * size];
            from = new Box[size * size];
        }

        void paint(List<Box> boxes, double[] ahead, boolean referee) {
            double[] right = {-ahead[1], ahead[0]};
            for (Box b : boxes) {
                double x0 = size;
                double x1 = 0;
                double y0 = size;
                double y1 = 0;
                for (int c = 0; c < 8; c++) {
                    double[] s = seen(b.turn.point((c & 1) == 0 ? b.r0 : b.r1, (c & 2) == 0 ? b.u0 : b.u1, (c & 4) == 0 ? b.f0 : b.f1), ahead, zoom);
                    x0 = Math.min(x0, midX + s[0]);
                    x1 = Math.max(x1, midX + s[0]);
                    y0 = Math.min(y0, midY - s[1]);
                    y1 = Math.max(y1, midY - s[1]);
                }
                double[] eye = {right[1] * DOWN_COS, DOWN_SIN, ahead[1] * DOWN_COS}; // toward us, in his own measures
                Ray ray = new Ray(b, new double[]{-eye[0], -eye[1], -eye[2]});
                for (int py = Math.max(0, (int) y0); py < Math.min(size, y1 + 1); py++) {
                    for (int px = Math.max(0, (int) x0); px < Math.min(size, x1 + 1); px++) {
                        double sx = (px + 0.5 - midX) / zoom;
                        double sy = (midY - py - 0.5) / zoom;
                        int i = py * size + px;
                        if (!ray.meets(sx * right[0] - sy * DOWN_SIN * right[1], sy * DOWN_COS, sx * ahead[0] - sy * DOWN_SIN * ahead[1])
                                || -ray.in <= near[i]) {
                            continue;
                        }
                        double[] hit = ray.hit();
                        near[i] = -hit[0];
                        of[i] = b.part;
                        from[i] = b;
                        double[] m = b.turn.m;
                        double up = m[4] * hit[4] + m[5] * hit[5] + m[6] * hit[6];
                        double r = m[0] * hit[4] + m[1] * hit[5] + m[2] * hit[6];
                        double f = m[8] * hit[4] + m[9] * hit[5] + m[10] * hit[6];
                        double along = r * right[0] + f * ahead[0];
                        double toward = r * right[1] + f * ahead[1];
                        double light = light(0.6 + 0.42 * Math.max(0, up) + 0.3 * Math.max(0, toward) - 0.12 * along);
                        for (int[] l : layers) {
                            l[i] = 0;
                        }
                        if (referee) {
                            layers[FIXED][i] = shade(stripes(b, hit), light);
                        } else {
                            colour(b, hit, light, i);
                        }
                    }
                }
            }
        }

        /** Four lights and no more: it is pixel art. */
        private static double light(double v) {
            return v > 0.95 ? 1 : v > 0.82 ? 0.88 : v > 0.68 ? 0.74 : 0.6;
        }

        private void colour(Box b, double[] h, double light, int i) {
            int[] coat = coat(b, h);
            layers[coat[0]][i] = shade(coat[1], light);
        }

        /** A player's face: two eyes, white outside and dark inside, each two of the model's pixels wide. */
        private static int face(double[] h, double r, double u) {
            if (h[3] < 0) {
                return HAIR;
            }
            if (h[6] < 0.5 || u > 0.9 || u < -0.4 || r < 1 || r > 3) {
                return SKIN;
            }
            return r > 2 ? 0xF4F4F4 : 0x33261E;
        }

        /** Round all of him a dark rim, and where one part of him stands well before another a darker seam. */
        void rim() {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int i = y * size + x;
                    boolean solid = of[i] != null;
                    boolean beside = false;
                    boolean behind = false;
                    boolean ball = false;
                    boolean legs = x + 1 < size && of[i] == Part.LEG && of[i + 1] == Part.LEG && from[i] != from[i + 1]; // one leg from the other
                    for (int n = 0; n < 4; n++) {
                        int nx = x + (n == 0 ? 1 : n == 1 ? -1 : 0);
                        int ny = y + (n == 2 ? 1 : n == 3 ? -1 : 0);
                        if (nx < 0 || ny < 0 || nx >= size || ny >= size || of[ny * size + nx] == null) {
                            continue;
                        }
                        beside = true;
                        behind |= solid && near[ny * size + nx] > near[i] + 2;
                        ball |= solid && of[i] != Part.BALL && of[ny * size + nx] == Part.BALL;
                    }
                    if (!solid && beside || ball) {
                        for (int[] l : layers) {
                            l[i] = 0;
                        }
                        layers[FIXED][i] = RIM;
                    } else if ((behind || legs) && of[i] != Part.FACE) {
                        for (int[] l : layers) {
                            l[i] = shade(l[i], 0.55);
                        }
                    }
                }
            }
        }
    }

    /** What covers a player there: one of the layers, and its colour (white for what is tinted); {@code h} as {@link Ray#hit}. */
    static int[] coat(Box b, double[] h) {
        double r = Math.abs(h[1]);
        double u = h[2];
        double f = h[3];
        boolean side = Math.abs(h[4]) > 0.5;
        int layer = FIXED;
        int rgb = 0xFFFFFF;
        switch (b.part) {
            case BODY -> layer = u < 0.8 ? TROUSERS : u < 2 ? TRIM : SHIRT; // the belt
            case PADS -> layer = b.r1 > 3 ? u > BODY_HIGH - 0.6 && r < 2.6 ? TRIM : SHIRT : u < -1.4 ? TRIM : SHIRT; // collar, hem of the sleeves
            case ARM -> {
                rgb = u < (b.u0 < -14 ? b.u0 + 3 : -7.4) ? GLOVE : SKIN;
            }
            case LEG -> {
                if (u > -7) {
                    layer = side && Math.abs(f) < 0.8 ? TRIM : TROUSERS;
                } else if (u > -8.5) {
                    layer = TRIM; // the socks
                } else {
                    rgb = u > -10 ? 0xF2F2F2 : 0x24262B;
                }
            }
            case SHELL -> {
                if (side && u > -1.6 && u < -0.2 && f > -1.2 && f < 0.4) {
                    rgb = 0x23252A; // the hole over the ear
                } else {
                    layer = r < 1 ? TRIM : HELMET;
                }
            }
            case FACE -> rgb = Canvas.face(h, r, u);
            case MASK -> rgb = 0xD9DDE2;
            case BALL -> rgb = Math.abs(f) > 2.2 && Math.abs(f) < 3 || u > 1.3 && r < 0.6 && Math.abs(f) < 1.3 ? 0xFFFFFF : LEATHER; // stripes and laces
        }
        return new int[]{layer, rgb};
    }

    /** A referee's colours: a shirt in black and white stripes, white trousers, a black cap. */
    static int stripes(Box b, double[] h) {
        boolean side = Math.abs(h[4]) > 0.5;
        int skin = 0xC08A62;
        return switch (b.part) {
            case BODY, PADS -> h[2] < 1 && b.part == Part.BODY ? 0x1C1C20 : band(side ? h[3] : h[1]);
            case ARM -> h[2] > -3 ? band(h[2]) : skin;
            case SHELL -> 0x1C1C20;
            case MASK -> 0x1C1C20;
            case FACE -> {
                int c = Canvas.face(h, Math.abs(h[1]), h[2]);
                yield c == SKIN ? skin : c;
            }
            case LEG -> h[2] > -10 ? 0xF0F0F0 : 0x1C1C20;
            case BALL -> LEATHER;
        };
    }

    private static int band(double at) {
        return Math.floorMod((int) Math.floor(at / 2 + 0.5), 2) == 0 ? 0x1C1C20 : 0xF4F4F4;
    }

    /** A referee has a cap with a peak and no bars before his face. */
    static void cap(List<Box> out, Turn t) {
        double h = HEAD_SIDE / 2;
        out.add(new Box(Part.FACE, t, -h, -h, -h, h, h, h));
        out.add(new Box(Part.SHELL, t, -h - GEAR, 1.6, -h - GEAR, h + GEAR, h + GEAR, h + GEAR));
        out.add(new Box(Part.SHELL, t, -h + 0.5, 1.6, h, h - 0.5, 2.4, h + 2.6));
    }

    static int shade(int rgb, double by) {
        if (rgb == 0) {
            return 0;
        }
        int r = (int) Math.min(255, (rgb >> 16 & 255) * by);
        int g = (int) Math.min(255, (rgb >> 8 & 255) * by);
        int b = (int) Math.min(255, (rgb & 255) * by);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Rays all going one way, and where they meet one box. */
    private static final class Ray {
        private final double[] m;
        private final double[] lo;
        private final double[] hi;
        /** The way and the spot in the box's own measures. */
        private final double[] v = new double[3];
        private final double[] a = new double[3];
        private double in;
        private int axis;

        Ray(Box b, double[] way) {
            m = b.turn.m;
            lo = new double[]{b.r0, b.u0, b.f0};
            hi = new double[]{b.r1, b.u1, b.f1};
            for (int j = 0; j < 3; j++) {
                v[j] = m[j] * way[0] + m[4 + j] * way[1] + m[8 + j] * way[2];
            }
        }

        boolean meets(double x, double y, double z) {
            in = Double.NEGATIVE_INFINITY;
            double out = Double.POSITIVE_INFINITY;
            for (int j = 0; j < 3; j++) {
                a[j] = m[j] * (x - m[3]) + m[4 + j] * (y - m[7]) + m[8 + j] * (z - m[11]);
                if (Math.abs(v[j]) < 1e-9) {
                    if (a[j] < lo[j] || a[j] > hi[j]) {
                        return false;
                    }
                    continue;
                }
                double p = (lo[j] - a[j]) / v[j];
                double q = (hi[j] - a[j]) / v[j];
                if (Math.min(p, q) > in) {
                    in = Math.min(p, q);
                    axis = j;
                }
                out = Math.min(out, Math.max(p, q));
                if (in > out) {
                    return false;
                }
            }
            return true;
        }

        /** How far, the spot in the box's own measures, and the side's outward direction. */
        double[] hit() {
            double[] out = {in, a[0] + v[0] * in, a[1] + v[1] * in, a[2] + v[2] * in, 0, 0, 0};
            out[4 + axis] = v[axis] > 0 ? -1 : 1;
            return out;
        }
    }

    // ---- what the letters are made of --------------------------------------------------------------------------------

    /**
     * One picture of a man without his head (a low one with it).
     *
     * @param headX  where his head's middle is, pixels from the picture's left and top edge
     * @param number where the middle of the number on his shirt is, or null when it isn't seen; {@code narrow}: seen aslant
     */
    record Man(int[][] layers, int headX, int headY, int[] number, boolean narrow) {
    }

    static Man man(Pose p, int dir) {
        double[] ahead = ahead(dir);
        Body body = body(p, ahead[0] < -0.01);
        Canvas c = new Canvas(CELL, CELL / 2.0, FEET, PX);
        c.paint(body.boxes, ahead, false);
        c.rim();
        double[] at = seen(body.head, ahead, PX);
        int hx = (int) Math.round(CELL / 2.0 + at[0]);
        int hy = (int) Math.round((FEET - at[1]) / 2) * 2;
        // his number: on the breast when he looks at us, on the back when he goes away, none from the side
        double toward = ahead[1] * (p == Pose.LIE ? -1 : 1);
        int[] number = null;
        boolean narrow = Math.abs(ahead[1]) < 0.85;
        if (Math.abs(ahead[1]) > 0.6) {
            double[] spot = seen(body.chest.point(0, 6.2, ahead[1] > 0 && !lying(p) ? 3 : -3), ahead, PX);
            int x = (int) Math.round(CELL / 2.0 + spot[0]);
            int y = (int) Math.round(FEET - spot[1]);
            number = place(c, x, y, narrow, low(p) ? null : new int[]{hx, hy});
        }
        return new Man(c.layers, hx, hy, number, narrow);
    }

    private static boolean lying(Pose p) {
        return p == Pose.DOWN || p == Pose.DOWN_BALL || p == Pose.DIVE || p == Pose.FALL || p == Pose.FALL_BALL;
    }

    /** The best place for two digits near there: all on the shirt, no arm and no helmet before it; null when there is none. */
    private static int[] place(Canvas c, int x, int y, boolean narrow, int[] head) {
        int w = narrow ? DIGIT_NARROW * 2 + 1 : DIGIT_W * 2 + 1;
        double best = 0.86;
        int[] out = null;
        for (int dy = -3; dy <= 4; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                int on = 0;
                for (int py = 0; py < DIGIT_H; py++) {
                    for (int px = 0; px < w; px++) {
                        int gx = x + dx - w / 2 + px;
                        int gy = y + dy - DIGIT_H / 2 + py;
                        if (gx < 0 || gy < 0 || gx >= c.size || gy >= c.size) {
                            continue;
                        }
                        Part of = c.of[gy * c.size + gx];
                        boolean hidden = head != null && (gx - head[0]) * (gx - head[0]) + (gy - head[1]) * (gy - head[1]) < 60;
                        on += (of == Part.BODY || of == Part.PADS) && !hidden ? 1 : 0;
                    }
                }
                double good = on / (double) (w * DIGIT_H) - 0.012 * (Math.abs(dx) + Math.abs(dy));
                if (good > best) {
                    best = good;
                    out = new int[]{x + dx, y + dy};
                }
            }
        }
        return out;
    }

    /** A helmet looking that way, upright, its middle in the middle of a picture {@link #HEAD} pixels square. */
    static int[][] helmet(int dir) {
        List<Box> boxes = new ArrayList<>();
        head(boxes, Turn.NONE);
        Canvas c = new Canvas(HEAD, HEAD / 2.0, HEAD / 2.0, PX);
        c.paint(boxes, ahead(dir), false);
        c.rim();
        return c.layers;
    }

    /** A referee, all of him in one picture with all his colours. */
    static int[] referee(Pose p, int dir) {
        Body body = body(p, false);
        List<Box> boxes = new ArrayList<>(body.boxes);
        cap(boxes, Turn.NONE.at(body.head[0], body.head[1], body.head[2]));
        Canvas c = new Canvas(CELL, CELL / 2.0, FEET, PX);
        c.paint(boxes, ahead(dir), true);
        c.rim();
        return c.layers[FIXED];
    }

    /** So many different men sit on the bench. */
    static final int SITTERS = 3;

    /** One of the men on the bench, as big as those on the field, looking at us: {@code jump} 0 sitting, 1 on his feet, 2 off the ground. */
    static int[][] bench(int who, int jump) {
        List<Box> boxes = sitter(who, jump);
        Canvas c = new Canvas(CELL, CELL / 2.0, FEET, PX);
        c.paint(boxes, ahead(DIRS / 4.0), false);
        c.rim();
        return c.layers;
    }

    /** The blocks of him, his head too. */
    static List<Box> sitter(int who, int jump) {
        Bend b = bend(Pose.SIT);
        b.lean = who == 1 ? 26 : 14;
        if (who == 1) { // his arms on his knees
            b.arms(58, 0, 58, 0);
        }
        if (jump > 0) { // no hand much over his helmet: there is no room over it on the screen
            b = new Bend();
            b.legs(jump > 1 ? 18 : 4, 0, jump > 1 ? -18 : -4, 0).arms(jump > 1 ? 152 : 112, 0, jump > 1 ? 152 : 112, 0).off(jump > 1 ? -10 : 6);
            b.longer = 0;
            b.air = jump > 1 ? 1.5 : 0;
        }
        Body body = standing(b, false);
        List<Box> boxes = new ArrayList<>(body.boxes);
        head(boxes, Turn.NONE.at(body.head[0], body.head[1], body.head[2]).spin(who == 0 ? 0 : who == 1 ? 24 : -30));
        return boxes;
    }

    /** A digit on a shirt, pixels: seen straight, and aslant. */
    static final int DIGIT_W = 6;
    static final int DIGIT_NARROW = 5;
    static final int DIGIT_H = 9;
}
