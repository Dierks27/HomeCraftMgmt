package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.EmoteMoves.Move;
import com.dierks.homecraft.emote.Pose.Joint;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmoteMovesTest {

    /** What moves somebody from place to place, not a joint. */
    private static final Set<Joint> PLACES = EnumSet.of(Joint.X, Joint.Z, Joint.HOP, Joint.R_BIG, Joint.L_BIG);

    @Test
    void everyOneHasItsMovesAndTakesTwoToFourSeconds() {
        for (Emote e : Emote.values()) {
            Move m = EmoteMoves.body(e);
            assertNotNull(m, e.id());
            if (e.picked()) {
                assertNotNull(EmoteMoves.hands(e), e + " before one's own eyes");
                assertTrue(e == Emote.FIVE || m.length() >= 40 && m.length() <= 80, e + " " + m.length());
            }
        }
        assertNull(EmoteMoves.hands(Emote.CATCH), "only ours catch a kiss");
        assertNotNull(EmoteMoves.hands(Emote.CURTSY));
    }

    @Test
    void theyBeginAndEndStanding() {
        for (Emote e : Emote.values()) {
            Move m = EmoteMoves.body(e);
            for (int t : new int[]{0, m.length(), m.length() + 9}) {
                Pose p = m.at(t);
                for (Joint j : Joint.values()) {
                    double off = p.get(j) - Pose.REST.get(j);
                    assertEquals(0, j == Joint.YAW ? off % 360 : off, 1e-6, e + " at " + t + ": " + j);
                }
            }
        }
    }

    /** One's own arms come from under the picture and go back there. */
    @Test
    void ownArmsComeAndGoOutOfSight() {
        for (Emote e : Emote.values()) {
            Move m = EmoteMoves.hands(e);
            if (m == null) {
                continue;
            }
            assertEquals(EmoteMoves.body(e).length(), m.length(), 3, e + " in step with the body");
            assertEquals(-16, m.at(0).get(Joint.HOP), e.id());
            assertEquals(-16, m.at(m.length()).get(Joint.HOP), e.id());
        }
    }

    /** Lively, but nothing snaps: a client that draws a tick late still draws a movement. */
    @Test
    void noJointIsFasterThanAnArmCanBe() {
        for (Emote e : Emote.values()) {
            Move m = EmoteMoves.body(e);
            for (int t = 1; t <= m.length(); t++) {
                for (Joint j : Joint.values()) {
                    double d = Math.abs(m.at(t).get(j) - m.at(t - 1).get(j));
                    assertTrue(d <= (PLACES.contains(j) ? 4 : 45), e + " " + j + " at " + t + ": " + d);
                }
            }
        }
    }

    @Test
    void handsThatMeetDoMeet() {
        Pose clap = EmoteMoves.body(Emote.CLAP).at(14);
        assertTrue(clap.hand(true, false).distance(clap.hand(false, false)) < 5.5, "palm to palm: a hand is four wide");
        Pose open = EmoteMoves.body(Emote.CLAP).at(11);
        assertTrue(open.hand(true, false).distance(open.hand(false, false)) > 9, "and apart before");
        // a high five: the two figures stand so far apart, one turned to the other
        Vector3f one = EmoteMoves.body(Emote.FIVE).at(9).hand(true, false);
        Vector3f other = new Vector3f(-one.x, one.y, -(float) Pairs.apart(Emote.FIVE) - one.z);
        assertTrue(one.distance(other) < 4.5, "the hands touch: " + one + " and " + other);
        assertTrue(one.y > 20, "over the shoulder");
    }

    @Test
    void aHandHeldOutWaitsWhereItIsHeldOut() {
        assertTrue(EmoteMoves.body(Emote.FIVE).at(EmoteMoves.offer(Emote.FIVE)).hand(true, false).y > 28, "up");
        Pose open = EmoteMoves.body(Emote.HUG).at(EmoteMoves.offer(Emote.HUG));
        assertTrue(open.hand(true, false).x - open.hand(false, false).x > 18, "wide open");
    }

    @Test
    void aTwirlEndsLookingWhereItBegan() {
        double yaw = EmoteMoves.body(Emote.TWIRL).at(99).get(Joint.YAW);
        assertTrue(yaw >= 720 && yaw % 360 == 0, "" + yaw);
    }
}
