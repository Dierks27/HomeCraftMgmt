package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowAim.Target;
import com.dierks.homecraft.games.snow.SnowAim.Vec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, how the Snowball Fight's snowballs fly and how the NPC helpers throw: a worked-out throw lands where it was
 * meant to, the aim help takes only a throw that was nearly there, and the helpers' throws come at an easy pace, miss
 * more often than not, and go at a little one least of all.
 */
class SnowAimTest {

    /** Where a throw is when it has gone {@code flat} along the ground (between two ticks, in a straight line). */
    private static double heightAt(Vec v, double flat) {
        double h = Math.hypot(v.x(), v.z());
        double prevFlat = 0;
        double prevY = 0;
        for (int t = 1; t < 400; t++) {
            Vec p = SnowAim.after(v, t);
            double f = Math.hypot(p.x(), p.z());
            if (f >= flat) {
                double k = (flat - prevFlat) / (f - prevFlat);
                return prevY + k * (p.y() - prevY);
            }
            prevFlat = f;
            prevY = p.y();
        }
        throw new AssertionError("never got there at " + h);
    }

    @Test
    void aWorkedOutThrowLandsWhereItWasMeant() {
        for (double d : new double[] {2, 5, 8, 12, 16, 22}) {
            for (double dy : new double[] {-1.5, 0, 0.8, 2}) {
                Vec v = SnowAim.velocity(d * 0.6, dy, d * 0.8, SnowAim.NPC_SPEED);
                assertEquals(dy, heightAt(v, d), 0.25, "a throw " + d + " blocks away, " + dy + " up");
                assertEquals(0.6 / 0.8, v.x() / v.z(), 1e-9, "straight at it along the ground");
            }
        }
        Vec far = SnowAim.velocity(60, 0, 0, 0.4);
        assertEquals(0, heightAt(far, 60), 0.3, "a slow throw at something far is thrown harder");
        Vec up = SnowAim.velocity(0, 3, 0, 1.0);
        assertEquals(1.0, up.y(), 1e-9, "straight up, at its own speed");
    }

    @Test
    void theAimHelpTakesOnlyAThrowThatWasNearlyThere() {
        Vec look = new Vec(1, 0, 0);
        List<double[]> spots = List.of(new double[] {10, 0.5, 0.5}, new double[] {10, 0, 3}, new double[] {5, 0, 0.6});
        assertEquals(0, SnowAim.helped(look, spots, 8), "the nearest in angle (3 degrees off)");
        assertEquals(-1, SnowAim.helped(look, List.of(new double[] {10, 0, 3}), 8), "17 degrees off: her own throw");
        assertEquals(-1, SnowAim.helped(look, spots, 0), "no help when it is off");
        assertEquals(-1, SnowAim.helped(look, List.of(new double[] {-10, 0, 0}), 20), "never behind her");
        assertEquals(-1, SnowAim.helped(look, List.of(new double[] {40, 0, 0}), 20), "never across the Hub");
        assertEquals(1, SnowAim.helped(look, List.of(new double[] {10, 0, 0}, new double[] {5, 0, 0}), 8),
                "dead ahead twice: the nearer");
    }

    @Test
    void aHelperThrowsAtAnEasyPaceNeverOnABeat() {
        assertEquals(1_500, SnowAim.nextGap(2.5, 0.0));
        assertEquals(3_500, SnowAim.nextGap(2.5, 1.0));
        assertEquals(2_500, SnowAim.nextGap(2.5, 0.5));
        SplittableRandom rng = new SplittableRandom(7);
        long total = 0;
        for (int i = 0; i < 1000; i++) {
            long g = SnowAim.nextGap(2.5, rng.nextDouble());
            assertTrue(g >= 1_500 && g <= 3_500, "between 1.5 and 3.5 seconds: " + g);
            total += g;
        }
        assertEquals(2_500, total / 1000.0, 100, "about one every 2.5 seconds");
    }

    @Test
    void aHelperAimsAtALittleOneLeastAndAtTheLeaderMost() {
        UUID dad = UUID.randomUUID();
        UUID lilah = UUID.randomUUID();
        UUID pip = UUID.randomUUID();
        Target dadT = new Target(dad, false, false, 6, 8);
        Target lilahT = new Target(lilah, false, true, 1, 8);
        Target pipT = new Target(pip, true, false, 3, 8);
        double wDad = SnowAim.weight(dadT, 6, true);
        double wLilah = SnowAim.weight(lilahT, 6, true);
        double wPip = SnowAim.weight(pipT, 6, true);
        assertTrue(wLilah < wDad, "Lilah less than Dad: " + wLilah + " < " + wDad);
        assertTrue(wDad < wPip, "a player less than another helper when gentle");
        Target dadBehind = new Target(dad, false, false, 0, 8);
        assertTrue(SnowAim.weight(dadBehind, 6, true) < wDad, "a player behind is let off a little");
        Target lilahNotMarked = new Target(lilah, false, false, 1, 8);
        assertTrue(SnowAim.weight(lilahNotMarked, 6, true) < wDad,
                "even unnamed, a child who is behind is thrown at less than the leader");
        assertEquals(1.0, SnowAim.weight(dadT, 6, false), 1e-9, "not gentle: everyone the same");
        assertTrue(SnowAim.weight(new Target(pip, true, false, 0, 20), 0, true) < 1.0, "far away: less");

        // over many throws, how often each is picked
        List<Target> ts = List.of(dadT, lilahT, pipT);
        int[] picked = new int[3];
        SplittableRandom rng = new SplittableRandom(11);
        for (int i = 0; i < 30_000; i++) {
            picked[SnowAim.pick(ts, 6, true, rng.nextDouble())]++;
        }
        assertTrue(picked[1] < picked[0] / 2, "Lilah under half as often as Dad: " + picked[1] + " vs " + picked[0]);
        assertTrue(picked[1] < 30_000 / 8, "Lilah gets few: " + picked[1]);
        assertEquals(-1, SnowAim.pick(List.of(), 0, true, 0.5), "nobody to throw at");
    }

    @Test
    void aHelperMissesMoreOftenThanNotAndALittleOneNearlyAlways() {
        Target dad = new Target(UUID.randomUUID(), false, false, 3, 8);
        Target lilah = new Target(UUID.randomUUID(), false, true, 0, 8);
        Target pip = new Target(UUID.randomUUID(), true, false, 3, 8);
        assertEquals(35, SnowAim.aimedChance(35, pip, true), 1e-9, "at a helper: its own accuracy");
        assertEquals(26.25, SnowAim.aimedChance(35, dad, true), 1e-9, "at a player, gentle: less");
        assertEquals(10.5, SnowAim.aimedChance(35, lilah, true), 1e-9, "at a little one: much less");
        SplittableRandom rng = new SplittableRandom(3);
        int clear = 0;
        int n = 20_000;
        List<Double> offs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double off = SnowAim.miss(35, lilah, true, rng.nextDouble(), rng.nextDouble(), rng.nextDouble());
            offs.add(off);
            if (Math.abs(off) >= 1.3) {
                clear++;
            }
            assertTrue(Math.abs(off) <= 2.8 + 1e-9, "a miss lands near, never somewhere silly");
        }
        assertTrue(clear > n * 0.85, "Lilah is missed on purpose nearly always: " + clear);
        assertTrue(offs.stream().anyMatch(o -> o < 0) && offs.stream().anyMatch(o -> o > 0), "both sides");
        assertEquals(0.0, Math.abs(SnowAim.miss(100, pip, true, 0.0, 0.0, 0.9)), 1e-9, "a perfect throw");
        assertTrue(Math.abs(SnowAim.miss(0, pip, true, 0.0, 0.0, 0.9)) >= 1.3, "accuracy 0 always misses");
    }
}
