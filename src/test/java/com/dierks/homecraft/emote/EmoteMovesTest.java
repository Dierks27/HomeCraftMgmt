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
        assertNotNull(EmoteMoves.hands(Emote.SNUG));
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
        // as a client shows it, which glides there and is always a little late
        for (boolean slim : new boolean[]{false, true}) {
            double least = 99;
            double most = 0;
            for (int t = 10; t <= 40; t++) {
                Pose p = shown(Emote.CLAP, t);
                double apart = p.hand(true, slim).distance(p.hand(false, slim));
                least = Math.min(least, apart);
                most = Math.max(most, apart);
            }
            assertTrue(least < (slim ? 3 : 4), "palm to palm: a hand is that wide, " + least);
            assertTrue(most > 12, "and far apart between, " + most);
        }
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

    /** What a client shows at a tick: a new pose every two ticks, and it is there after three. */
    private static Pose shown(Emote e, int t) {
        Pose from = Pose.REST;
        Pose to = Pose.REST;
        int since = 0;
        for (int i = 0; i <= t; i++) {
            Pose now = from.towards(to, Math.min(1, (i - since) / 3.0));
            if (i == t) {
                return now;
            }
            if (i % 2 == 0) {
                from = now;
                to = EmoteMoves.body(e).at(i);
                since = i;
            }
        }
        return to;
    }

    /** Nobody came: each hand is on the other side, before the chest and not in it. */
    @Test
    void aHugAloneClosesRoundOneself() {
        for (boolean slim : new boolean[]{false, true}) {
            Pose p = EmoteMoves.body(Emote.SNUG).at(33);
            Vector3f right = p.hand(true, slim);
            Vector3f left = p.hand(false, slim);
            assertTrue(right.x < -2 && left.x > 2, "crossed: " + right + " and " + left);
            assertTrue(right.z < -3 && left.z < -3, "in front");
            assertTrue(right.y - left.y > 2, "one over the other");
        }
        Pose open = EmoteMoves.body(Emote.HUG).at(EmoteMoves.offer(Emote.HUG));
        Pose begins = EmoteMoves.body(Emote.SNUG).at(EmoteMoves.offer(Emote.HUG));
        assertTrue(open.hand(true, false).distance(begins.hand(true, false)) < 0.1, "out of the open arms");
    }

    /** A curtsy: the hands are at the skirt, she sinks down, and one sees her face. */
    @Test
    void aCurtsyHoldsTheSkirt() {
        Pose p = EmoteMoves.body(Emote.CURTSY).at(28);
        Vector3f hand = p.hand(true, true);
        assertTrue(hand.x > 6 && hand.x < 11 && hand.z < 0, "beside the hips: " + hand);
        assertTrue(p.get(Joint.HEAD_DOWN) + p.get(Joint.LEAN) < 25, "the face, not the hair");
        assertTrue(p.parts(true).get(Pose.Part.HEAD).at().y < 21, "she sinks down");
        assertTrue(p.get(Joint.FLARE) > 0.5);
    }

    @Test
    void whoeverAsksDoesntStandLikeAStatue() {
        for (Emote e : new Emote[]{Emote.FIVE, Emote.HUG}) {
            Pose held = EmoteMoves.body(e).at(EmoteMoves.offer(e));
            double most = 0;
            for (int w = 0; w < 40; w++) {
                most = Math.max(most, EmoteMoves.asking(e, held, w).hand(true, false).distance(held.hand(true, false)));
            }
            assertTrue(most > 2, e + ": " + most);
        }
    }

    @Test
    void theFaceIsTheirOwnAtBothEnds() {
        for (Emote e : Emote.values()) {
            assertEquals(Face.OWN, EmoteMoves.face(e, 0));
            assertEquals(Face.OWN, EmoteMoves.face(e, EmoteMoves.body(e).length()));
        }
        assertEquals(Face.LAUGH, EmoteMoves.face(Emote.LAUGH, 20));
    }

    @Test
    void aTwirlEndsLookingWhereItBegan() {
        double yaw = EmoteMoves.body(Emote.TWIRL).at(99).get(Joint.YAW);
        assertTrue(yaw >= 720 && yaw % 360 == 0, "" + yaw);
    }
}
