package com.dierks.homecraft.emote;

import com.dierks.homecraft.pack.EmoteArt.Toward;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

/**
 * How somebody stands, as numbers, and where each part of their body is for it. Pure.
 *
 * <p>Everything is in a player's pixels (16 to a head's width twice over; 32 from sole to crown) and degrees, seen as the
 * person has it: x to their own right, y up, z to their back. Arms and legs have an elbow and a knee, or a flex is no flex.
 * <b>The lowest foot always stands on the ground</b> (worked out here, plus {@link Joint#HOP}), so no move has to say how
 * deep a bent knee goes.
 */
public final class Pose {

    /** What can be turned or moved, and its short word in {@link EmoteMoves}. */
    enum Joint {
        /** The whole body: aside, back, up, round (left), tipped to its right. */
        X("x"), Z("z"), HOP("hop"), YAW("yaw"), ROLL("roll"),
        /** The trunk: forward, round, tipped to its right. */
        LEAN("lean"), TURN("turn"), SIDE("side"),
        /** The head: down, to its right, tipped. */
        HEAD_DOWN("hp"), HEAD_TURN("hy"), HEAD_TILT("hr"),
        /** An arm: out from hanging (0) over sideways (90) to up (180), round to the front (90), twisted, its elbow bent. */
        R_OUT("Ro"), R_FRONT("Rf"), R_TWIST("Rt"), R_ELBOW("Re"),
        L_OUT("Lo"), L_FRONT("Lf"), L_TWIST("Lt"), L_ELBOW("Le"),
        /** A leg: forward, sideways, its knee bent. */
        R_LEG("Ra"), R_LEG_OUT("Rs"), R_KNEE("Rk"),
        L_LEG("La"), L_LEG_OUT("Ls"), L_KNEE("Lk"),
        /** How much bigger an upper arm is: a muscle. */
        R_BIG("Rb"), L_BIG("Lb"),
        /** How far a wide skirt swings out: 0 to 1. */
        FLARE("fl");

        final String word;

        Joint(String word) {
            this.word = word;
        }

        static Joint of(String word) {
            for (Joint j : values()) {
                if (j.word.equals(word)) {
                    return j;
                }
            }
            throw new IllegalArgumentException("no joint " + word);
        }
    }

    /** A piece of the body, each a model of its own. */
    public enum Part {
        HEAD, BODY, ARM_R, FORE_R, ARM_L, FORE_L, LEG_R, SHIN_R, LEG_L, SHIN_L;

        boolean right() {
            return name().endsWith("_R");
        }

        boolean arm() {
            return this == ARM_R || this == ARM_L || this == FORE_R || this == FORE_L;
        }
    }

    /** Where a part's joint is, how the part is turned, and how much bigger it is. */
    public record Place(Vector3f at, Quaternionf turn, Vector3f big) {
    }

    /** How high the hips are over the soles, and the neck over the hips. */
    static final float HIP = 12;
    /** On a chair: the legs of the game's own rider, this far forward and out. */
    private static final float SIT_FORWARD = 81;
    private static final float SIT_OUT = 18;

    private final double[] v;
    /** On a chair: the hips stay where they are, and the legs are a sitter's. */
    private final boolean sits;

    private Pose(double[] v, boolean sits) {
        this.v = v;
        this.sits = sits;
    }

    /** Standing, arms at the sides. */
    static final Pose REST = new Pose(new double[Joint.values().length], false).with(Joint.R_OUT, 3).with(Joint.L_OUT, 3);

    static Pose of(double[] v) {
        return new Pose(v.clone(), false);
    }

    double[] values() {
        return v.clone();
    }

    double get(Joint j) {
        return v[j.ordinal()];
    }

    Pose with(Joint j, double value) {
        double[] n = v.clone();
        n[j.ordinal()] = value;
        return new Pose(n, sits);
    }

    Pose plus(Joint j, double value) {
        return with(j, get(j) + value);
    }

    Pose sitting(boolean chair) {
        return new Pose(v, chair);
    }

    boolean sits() {
        return sits;
    }

    /** From this one (0) to {@code to} (1). */
    Pose towards(Pose to, double k) {
        double[] n = new double[v.length];
        for (int i = 0; i < n.length; i++) {
            n[i] = v[i] + (to.v[i] - v[i]) * k;
        }
        return new Pose(n, sits || to.sits);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }

    /** The lower arm's joint from the upper one's: the elbow is in the middle of the arm, four pixels down. */
    static float elbowX(boolean slim) {
        return slim ? 0.5f : 1;
    }

    /** How the hips are turned: what a skirt hangs from. */
    Quaternionf root() {
        return new Quaternionf().rotateY(rad(get(Joint.YAW))).rotateZ(rad(-get(Joint.ROLL)));
    }

    /** Every part of the body for this pose. */
    public Map<Part, Place> parts(boolean slim) {
        Map<Part, Place> out = new EnumMap<>(Part.class);
        Quaternionf root = root();
        Quaternionf trunk = new Quaternionf(root).rotateY(rad(get(Joint.TURN))).rotateX(rad(-get(Joint.LEAN)))
                .rotateZ(rad(-get(Joint.SIDE)));
        // the legs first: how low the lowest foot is
        double low = Double.MAX_VALUE;
        for (int side = 1; side >= -1; side -= 2) {
            boolean r = side > 0;
            Quaternionf thigh = sits
                    ? new Quaternionf(root).rotateY(rad(-side * SIT_OUT)).rotateX(rad(SIT_FORWARD))
                    : new Quaternionf(root).rotateZ(rad(side * get(r ? Joint.R_LEG_OUT : Joint.L_LEG_OUT)))
                            .rotateX(rad(get(r ? Joint.R_LEG : Joint.L_LEG)));
            // the two legs a hair apart in depth, or their insides flicker
            Vector3f hip = root.transform(new Vector3f(side * 2f, 0, r ? 0.03f : 0.06f));
            Vector3f knee = thigh.transform(new Vector3f(0, -6, 0)).add(hip);
            Quaternionf shin = new Quaternionf(thigh).rotateX(rad(sits ? 0 : -get(r ? Joint.R_KNEE : Joint.L_KNEE)));
            for (int c = 0; c < 4; c++) {
                low = Math.min(low, shin.transform(new Vector3f((c & 1) * 4 - 2, -6, (c & 2) * 2 - 2)).add(knee).y);
            }
            out.put(r ? Part.LEG_R : Part.LEG_L, new Place(hip, thigh, new Vector3f(1)));
            out.put(r ? Part.SHIN_R : Part.SHIN_L, new Place(knee, shin, new Vector3f(1)));
        }
        Vector3f base = new Vector3f((float) get(Joint.X),
                (float) (sits ? HIP + get(Joint.HOP) * 0.3 : get(Joint.HOP) - low), (float) get(Joint.Z));
        out.values().forEach(p -> p.at().add(base));
        // a trunk that leans sinks a little into the hips, or there is a gap on its other side
        base.y -= (float) (4 * Math.abs(Math.sin(Math.toRadians(get(Joint.SIDE))))
                + 2 * Math.abs(Math.sin(Math.toRadians(get(Joint.LEAN)))));
        Vector3f neck = trunk.transform(new Vector3f(0, 12, 0)).add(base);
        out.put(Part.BODY, new Place(neck, trunk, new Vector3f(1)));
        out.put(Part.HEAD, new Place(new Vector3f(neck), new Quaternionf(trunk).rotateY(rad(-get(Joint.HEAD_TURN)))
                .rotateX(rad(-get(Joint.HEAD_DOWN))).rotateZ(rad(-get(Joint.HEAD_TILT))), new Vector3f(1)));
        for (int side = 1; side >= -1; side -= 2) {
            Vector3f shoulder = trunk.transform(new Vector3f(side * 5f, 10, 0.06f)).add(base);
            arm(out, side, shoulder, new Quaternionf(trunk).mul(arm(side)), slim);
        }
        return out;
    }

    /** Where the middle of a wide skirt's waist is: it hangs from the hips and gives way to the legs. */
    public Place skirt(Place body) {
        float wide = 1 + (float) (Math.max(get(Joint.R_LEG_OUT), get(Joint.L_LEG_OUT)) * 0.012
                + Math.abs(get(Joint.R_LEG) - get(Joint.L_LEG)) * 0.004 + get(Joint.FLARE) * 0.3);
        float high = 1 - (float) (get(Joint.FLARE) * 0.16); // and its hem rises as it swings out
        Quaternionf root = root();
        return new Place(root.transform(new Vector3f(0, 2, 0)).add(down(body, 12, 0)), root, new Vector3f(wide, high, wide));
    }

    /** What sits firmly on the trunk, its middle at the waist. */
    public static Place waist(Place body) {
        return new Place(down(body, 10, 0), body.turn(), new Vector3f(1));
    }

    /** A place on the trunk: so far down from the neck, and to the back. */
    static Vector3f down(Place body, float down, float back) {
        return body.turn().transform(new Vector3f(0, -down, back)).add(body.at());
    }

    /** The game's two lights: where they come from, in the world. */
    private static final Vector3f[] LIGHTS = {new Vector3f(0.2f, 1, -0.7f).normalize(), new Vector3f(-0.2f, 1, 0.7f).normalize()};

    /**
     * How light an arm that is a model of its own is from before them, 0 to 1, in one of its four models.
     *
     * @param turn the arm's
     * @param yaw  which way in the world 0 degrees of the pose look
     */
    float light(Quaternionf turn, Toward to, float yaw) {
        Vector3f ahead = root().transform(new Vector3f(0, 0, -1));
        Quaternionf world = new Quaternionf().rotateY(rad(180 - yaw)); // x to the right and z to the back, there
        float sum = 0;
        float all = 0;
        for (int a = 0; a < 360; a += 90) {
            float seen = turn.transform(new Vector3f((float) Math.sin(Math.toRadians(a)), 0, (float) -Math.cos(Math.toRadians(a)))).dot(ahead);
            float much = 0.1f + Math.max(0, seen) * Math.max(0, seen); // a little for whoever stands aside
            Vector3f as = world.transform(turn.transform(to.looks(a)));
            sum += much * Math.min(1, 0.4f + 0.6f * (Math.max(0, as.dot(LIGHTS[0])) + Math.max(0, as.dot(LIGHTS[1]))));
            all += much;
        }
        return sum / all;
    }

    /**
     * One's own two arms before one's own eyes: the same numbers, but the shoulders are measured from the eyes. {@link Joint#X}
     * is how much further apart they are, {@link Joint#HOP} how much higher, {@link Joint#Z} (below 0) how much further in front.
     * An arm that hangs straight down does nothing, and is under the picture.
     */
    Map<Part, Place> hands(boolean slim) {
        Map<Part, Place> out = new EnumMap<>(Part.class);
        Quaternionf trunk = new Quaternionf().rotateX(rad(-get(Joint.LEAN)));
        for (int side = 1; side >= -1; side -= 2) {
            double idle = 16 * Math.max(0, 1 - get(side > 0 ? Joint.R_OUT : Joint.L_OUT) / 20);
            Vector3f shoulder = new Vector3f((float) (side * (5 + get(Joint.X))), (float) (get(Joint.HOP) - 6 - idle),
                    (float) get(Joint.Z));
            arm(out, side, shoulder, new Quaternionf(trunk).mul(arm(side)), slim);
        }
        return out;
    }

    /** How an arm hangs from the trunk. The left one is the right one mirrored. */
    private Quaternionf arm(int side) {
        boolean r = side > 0;
        return new Quaternionf().rotateY(rad(side * get(r ? Joint.R_FRONT : Joint.L_FRONT)))
                .rotateZ(rad(side * get(r ? Joint.R_OUT : Joint.L_OUT)))
                .rotateY(rad(side * get(r ? Joint.R_TWIST : Joint.L_TWIST)));
    }

    private void arm(Map<Part, Place> out, int side, Vector3f shoulder, Quaternionf upper, boolean slim) {
        boolean r = side > 0;
        Vector3f elbow = upper.transform(new Vector3f(side * elbowX(slim), -4, 0)).add(shoulder);
        float big = 1 + (float) get(r ? Joint.R_BIG : Joint.L_BIG);
        out.put(r ? Part.ARM_R : Part.ARM_L, new Place(shoulder, upper, new Vector3f(big, 1, big)));
        out.put(r ? Part.FORE_R : Part.FORE_L, new Place(elbow,
                new Quaternionf(upper).rotateX(rad(get(r ? Joint.R_ELBOW : Joint.L_ELBOW))), new Vector3f(1)));
    }

    /** Where the middle of a hand is for this pose. */
    Vector3f hand(boolean right, boolean slim) {
        Place fore = parts(slim).get(right ? Part.FORE_R : Part.FORE_L);
        return fore.turn().transform(new Vector3f(0, -6, 0)).add(fore.at());
    }
}
