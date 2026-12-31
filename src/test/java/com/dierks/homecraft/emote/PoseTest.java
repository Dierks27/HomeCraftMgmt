package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.Pose.Joint;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.emote.Pose.Place;
import com.dierks.homecraft.pack.EmoteArt.Toward;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoseTest {

    private static final double HAIR = 0.08;

    private static void near(double x, double y, double z, Vector3f v, String what) {
        assertTrue(Math.abs(x - v.x) < HAIR && Math.abs(y - v.y) < HAIR && Math.abs(z - v.z) < HAIR, what + " is at " + v);
    }

    /** Standing, every joint is where the game's own player has it. */
    @Test
    void standingItIsTheGamesOwnFigure() {
        Pose straight = Pose.REST.with(Joint.R_OUT, 0).with(Joint.L_OUT, 0);
        Map<Part, Place> p = straight.parts(false);
        near(0, 24, 0, p.get(Part.BODY).at(), "the neck");
        near(0, 24, 0, p.get(Part.HEAD).at(), "the head");
        near(5, 22, 0, p.get(Part.ARM_R).at(), "the right shoulder");
        near(-5, 22, 0, p.get(Part.ARM_L).at(), "the left shoulder");
        near(6, 18, 0, p.get(Part.FORE_R).at(), "the right elbow");
        near(5.5, 18, 0, straight.parts(true).get(Part.FORE_R).at(), "a slim one's");
        near(2, 12, 0, p.get(Part.LEG_R).at(), "the right hip");
        near(2, 6, 0, p.get(Part.SHIN_R).at(), "the right knee");
        near(6, 12, 0, straight.hand(true, false), "the right hand");
    }

    @Test
    void anElbowBendsToTheFrontAndUpWhenTheArmIsTurned() {
        Vector3f front = Pose.REST.with(Joint.R_OUT, 0).with(Joint.R_ELBOW, 90).hand(true, false);
        near(6, 18, -6, front, "a hand held out");
        Vector3f up = Pose.REST.with(Joint.R_OUT, 90).with(Joint.R_TWIST, -90).with(Joint.R_ELBOW, 90).hand(true, false);
        assertTrue(up.y > 27 && up.x > 8, "a muscle: the fist is over the elbow, " + up);
    }

    @Test
    void theLeftIsTheRightInAMirror() {
        Pose p = Pose.REST.with(Joint.R_OUT, 62).with(Joint.R_FRONT, 40).with(Joint.R_TWIST, -30).with(Joint.R_ELBOW, 70)
                .with(Joint.L_OUT, 62).with(Joint.L_FRONT, 40).with(Joint.L_TWIST, -30).with(Joint.L_ELBOW, 70);
        Vector3f r = p.hand(true, false);
        Vector3f l = p.hand(false, false);
        near(-r.x, r.y, r.z, l, "the left hand");
    }

    /** However the knees are bent, somebody stands on the ground, and not in it or over it. */
    @Test
    void theLowestFootIsAlwaysOnTheGround() {
        for (Emote e : Emote.values()) {
            for (int t = 0; t <= EmoteMoves.body(e).length(); t++) {
                Pose p = EmoteMoves.body(e).at(t);
                double low = 99;
                Map<Part, Place> parts = p.parts(false);
                for (Part foot : new Part[]{Part.SHIN_R, Part.SHIN_L}) {
                    for (int c = 0; c < 4; c++) {
                        Place s = parts.get(foot);
                        low = Math.min(low, s.turn().transform(new Vector3f((c & 1) * 4 - 2, -6, (c & 2) * 2 - 2)).add(s.at()).y);
                    }
                }
                // a trunk that leans pulls the hips down a hair
                assertEquals(p.get(Joint.HOP), low, 2.3, e + " at " + t);
            }
        }
    }

    @Test
    void somebodyOnAChairStaysOnIt() {
        Map<Part, Place> p = Pose.REST.sitting(true).with(Joint.R_KNEE, 80).parts(false);
        near(2, 12, 0, p.get(Part.LEG_R).at(), "the hip");
        assertTrue(p.get(Part.SHIN_R).at().z < -5, "the legs are to the front");
        assertTrue(Pose.REST.sitting(true).towards(Pose.REST, 0.5).sits());
    }

    /** An arm that is a model is light however it is held: hanging, up in the air, and held out before one. */
    @Test
    void anArmIsLightHoweverItIsHeld() {
        for (int yaw = 0; yaw < 360; yaw += 45) {
            assertEquals(Toward.TOP, lightest(Pose.REST, yaw));
            assertEquals(Toward.END, lightest(Pose.REST.with(Joint.R_OUT, 175), yaw));
            for (double[] out : new double[][]{{3, 0}, {90, 0}, {90, 60}, {130, 0}, {175, 0}}) {
                Pose p = Pose.REST.with(Joint.R_OUT, out[0]).with(Joint.R_FRONT, out[1]);
                assertTrue(p.light(p.parts(true).get(Part.FORE_R).turn(), lightest(p, yaw), yaw) > 0.65, out[0] + " " + out[1] + " " + yaw);
            }
        }
    }

    private static Toward lightest(Pose p, float yaw) {
        Quaternionf arm = p.parts(true).get(Part.FORE_R).turn();
        return Arrays.stream(Toward.values()).max(Comparator.comparingDouble(t -> p.light(arm, t, yaw))).orElseThrow();
    }
}
