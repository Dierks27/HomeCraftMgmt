package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.WingArt;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the wings are held: folded at the flanks, open and slowly beating, and never a jerk between. */
class WingBeatTest {

    /** Where the tip of the left wing is, from the seat: outward, up, forward. */
    private static Vector3f tip(WingBeat.Pose p) {
        return new Vector3f(2.6f, 0.4f, 0f).mul(p.size()).rotate(p.turn()).add(p.place());
    }

    @Test
    void theyOpenAndFoldAndThenLieStill() {
        WingBeat b = new WingBeat();
        assertTrue(b.still());
        assertFalse(b.wide());
        b.open();
        for (int t = 0; t < WingBeat.OPENS; t += WingBeat.EVERY) {
            assertFalse(b.still());
            b.step(true);
        }
        assertEquals(1f, b.now(false, true).size(), 1e-6);
        b.fold();
        for (int t = 0; t < WingBeat.FOLDS; t += WingBeat.EVERY) {
            assertFalse(b.still());
            b.step(true);
        }
        assertTrue(b.still(), "folded: nobody is told anything any more");
        assertEquals(WingBeat.SMALL, b.now(false, true).size(), 1e-6);
    }

    /** Open they reach out to the side; folded they lie along the body, behind the shoulder and no higher than her. */
    @Test
    void whereTheyAre() {
        Vector3f open = tip(WingBeat.pose(1, WingBeat.HELD, false));
        assertTrue(open.x > 2.3, "out: " + open);
        assertTrue(open.y > 0.4 && open.y < 1.4, "a little up: " + open);
        Vector3f folded = tip(WingBeat.pose(0, WingBeat.HELD, false));
        assertTrue(folded.x < 0.8 && folded.x > 0.3, "at the flank: " + folded);
        assertTrue(folded.z < -0.7, "back along the body: " + folded);
        assertTrue(folded.y < 0.6, "she sees over them: " + folded);
    }

    /** Vanilla's saddle and horse, half as wide as they are, and from where to where they go up and forward, from the seat. */
    private static final float[] SADDLE = {0.378f, -0.652f, 0.035f, -0.378f, 0.309f};
    private static final float[] HORSE = {0.347f, -0.690f, 0.004f, -0.691f, 0.828f};

    /** How far the nearest point of a wing is from the side of {@code what} (less than 0: inside), beside it. */
    private static double clear(List<Vector3f> wing, WingBeat.Pose p, float[] what) {
        double least = 9;
        for (Vector3f v : wing) {
            Vector3f at = new Vector3f(v).mul(p.size() * WingArt.SCALE).rotate(p.turn()).add(p.place());
            if (at.y > what[1] && at.y < what[2] && at.z > what[3] && at.z < what[4]) {
                least = Math.min(least, Math.abs(at.x) - what[0]);
            }
        }
        return least;
    }

    /** Points all over the feathers and the arm of a wing as the pack has it, as a display shows them. */
    private static List<Vector3f> feathers(String name) {
        JsonArray boxes = JsonParser.parseString(new String(DressArt.files(Set.of(), Set.of()).get(DressArt.wornModelPath(name)),
                StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("elements");
        List<Vector3f> out = new ArrayList<>();
        for (JsonElement e : boxes) {
            JsonObject box = e.getAsJsonObject();
            JsonObject r = box.getAsJsonObject("rotation");
            Vector3f from = vector(box.getAsJsonArray("from"));
            Vector3f size = vector(box.getAsJsonArray("to")).sub(from);
            Vector3f about = vector(r.getAsJsonArray("origin"));
            Quaternionf turn = new Quaternionf().rotateZ((float) Math.toRadians(r.get("z").getAsDouble()))
                    .rotateY((float) Math.toRadians(r.get("y").getAsDouble()))
                    .rotateX((float) Math.toRadians(r.get("x").getAsDouble()));
            for (int i = 0; i <= 8; i++) {
                for (int j = 0; j <= 16; j++) {
                    for (int k = 0; k <= 1; k++) {
                        Vector3f v = new Vector3f(i / 8f, k, j / 16f).mul(size).add(from).sub(about).rotate(turn).add(about);
                        out.add(v.div(16).sub(0.5f, 0.5f, 0.5f).mul(-1, 1, -1)); // a display turns an item about
                    }
                }
            }
        }
        return out;
    }

    private static Vector3f vector(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    /** Folded, and while they begin to open, no feather is in the saddle: it would show through the wing. Nor far from it. */
    @Test
    void foldedTheyLieOnTheSaddleAndNotInIt() {
        for (boolean left : new boolean[]{true, false}) {
            List<Vector3f> wing = feathers(WingArt.DYED + (left ? "_left" : "_right"));
            for (boolean riders : new boolean[]{true, false}) {
                for (double open : new double[]{0, 1.0 * WingBeat.EVERY / WingBeat.FOLDS, 1.0 * WingBeat.EVERY / WingBeat.OPENS}) {
                    WingBeat.Pose p = WingBeat.pose(open, WingBeat.HELD, riders);
                    double off = clear(wing, left ? p : p.mirrored(), SADDLE);
                    assertTrue(off > 0.005, "open " + open + ", in the saddle: " + off);
                }
            }
            WingBeat.Pose folded = WingBeat.pose(0, WingBeat.HELD, false);
            double off = clear(wing, left ? folded : folded.mirrored(), HORSE);
            assertTrue(off > 0 && off < 0.05, "on the flank, not beside it: " + off);
        }
    }

    @Test
    void aBeatGoesUpAndDownAndThenTheyAreHeldALongWhile() {
        double most = -90;
        double least = 90;
        for (int t = 0; t < WingBeat.BEAT; t++) {
            most = Math.max(most, WingBeat.lift(t));
            least = Math.min(least, WingBeat.lift(t));
        }
        assertTrue(most > 30 && most < 50, "up: " + most);
        assertTrue(least < 0 && least > -25, "down, never into the way of its legs: " + least);
        for (int t = WingBeat.BEAT; t < WingBeat.BEAT + WingBeat.REST; t++) {
            assertEquals(WingBeat.HELD, WingBeat.lift(t), 3);
        }
        assertEquals(0, (WingBeat.BEAT + WingBeat.REST) % WingBeat.EVERY, "a beat begins on a step");
    }

    /** From one step to the next the tip never leaps, whatever begins when. */
    @Test
    void noJerks() {
        WingBeat b = new WingBeat();
        Vector3f before = tip(b.now(true, true));
        for (int step = 0; step < 200; step++) {
            if (step == 3 || step == 90) {
                b.open();
            } else if (step == 60 || step == 93) {
                b.fold();
            }
            b.step(true);
            Vector3f at = tip(b.now(true, true));
            assertTrue(at.distance(before) < 1.75, "step " + step + ": " + at.distance(before));
            before = at;
        }
    }

    /** Shown off on the ground they stand up, and turn their upper side, the one with the light on it, to who looks. */
    @Test
    void shownOffTheyStandUp() {
        for (boolean front : new boolean[]{true, false}) {
            Vector3f broad = new Vector3f(0, 1, 0).rotate(WingBeat.pose(1, WingBeat.HELD, false, 1,
                    front ? WingBeat.From.FRONT : WingBeat.From.BEHIND, true).turn());
            assertTrue((front ? broad.z : -broad.z) > 0.6, "their face to who looks: " + broad);
            assertTrue(broad.y > 0.45, "and to the light: " + broad);
        }
        for (WingBeat.From from : new WingBeat.From[]{WingBeat.From.LEFT, WingBeat.From.RIGHT}) { // it leans both wings to them
            for (boolean left : new boolean[]{true, false}) {
                WingBeat.Pose p = WingBeat.pose(1, WingBeat.HELD, false, 1, from, left);
                Vector3f broad = new Vector3f(0, 1, 0).rotate((left ? p : p.mirrored()).turn());
                assertTrue((from == WingBeat.From.LEFT ? broad.x : -broad.x) > 0.4, from + ": " + broad);
                assertTrue(broad.y > 0.45, "and to the light: " + broad);
            }
        }
        assertEquals(WingBeat.From.LEFT, WingBeat.From.at(0.5, 2));
        assertEquals(WingBeat.From.RIGHT, WingBeat.From.at(0.5, -2));
        assertEquals(WingBeat.From.FRONT, WingBeat.From.at(2, 1));
        assertEquals(WingBeat.From.BEHIND, WingBeat.From.at(0, 0), "on its back");
        Vector3f flat = new Vector3f(0, 1, 0).rotate(WingBeat.pose(1, WingBeat.HELD, false, 0, WingBeat.From.FRONT, true).turn());
        assertTrue(flat.y > 0.9, "in the air they lie on it: " + flat);
        WingBeat b = new WingBeat();
        b.showOff(WingBeat.From.FRONT);
        b.open();
        for (int t = 0; t < 30; t += WingBeat.EVERY) {
            b.step(false);
        }
        assertTrue(tip(b.now(false, true)).y > 1.0);
    }

    /** Whoever sits between them sees them: the tips stand ahead, near enough to the middle of the picture, never in it. */
    @Test
    void herRiderSeesThem() {
        for (double lift = -10; lift <= 40; lift += 10) {
            Vector3f tip = tip(WingBeat.pose(1, lift, true));
            double aside = Math.toDegrees(Math.atan2(tip.x, tip.z));
            assertTrue(aside > 30 && aside < 65, "degrees from straight ahead: " + aside);
        }
        double straight = Math.toDegrees(Math.atan2(tip(WingBeat.pose(1, WingBeat.HELD, false)).x,
                tip(WingBeat.pose(1, WingBeat.HELD, false)).z));
        assertTrue(straight > 70, "for everybody else they are held out: " + straight);
    }

    @Test
    void theRightOneIsTheReflection() {
        WingBeat.Pose left = WingBeat.pose(0.4, 25, false);
        WingBeat.Pose right = left.mirrored();
        Vector3f l = new Vector3f(1.3f, 0.2f, -0.6f).rotate(left.turn()).add(left.place());
        Vector3f r = new Vector3f(-1.3f, 0.2f, -0.6f).rotate(new Quaternionf(right.turn())).add(right.place());
        assertEquals(-l.x, r.x, 1e-5);
        assertEquals(l.y, r.y, 1e-5);
        assertEquals(l.z, r.z, 1e-5);
    }
}
