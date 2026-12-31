package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.Dance.Body;
import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Step;
import org.bukkit.entity.Ambient;
import org.bukkit.entity.Animals;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.WaterMob;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The dances themselves: every kind of animal the server knows has one of its own, made of several figures; each is
 * smooth, stays on its spot, comes back to it at every bar and never asks an animal for a gesture it doesn't have.
 */
class DanceTest {

    private static final int ALL_TICKS = Dance.BARS * DanceFigure.BAR;

    /** Every kind of animal this server's game has, by the server's own word for it. */
    private static Set<String> animals() {
        Set<String> out = new TreeSet<>();
        for (EntityType type : EntityType.values()) {
            Class<?> c = type.getEntityClass();
            if (c != null && DanceRules.animal(type.name(), Animals.class.isAssignableFrom(c)
                    || WaterMob.class.isAssignableFrom(c) || Ambient.class.isAssignableFrom(c))) {
                out.add(type.name());
            }
        }
        return out;
    }

    @Test
    void everyAnimalTheServerKnowsHasADanceOfItsOwn() {
        Set<String> animals = animals();
        assertTrue(animals.size() >= 45, "the test sees the animals: " + animals);
        assertTrue(animals.containsAll(Set.of("CHICKEN", "HORSE", "BEE", "COD", "BAT", "ALLAY", "HAPPY_GHAST",
                "SULFUR_CUBE", "NAUTILUS", "CAMEL_HUSK")));
        Set<String> without = new TreeSet<>();
        for (String kind : animals) {
            if (Dance.of(kind) == Dance.GENERAL || !Dance.of(kind).kind().equals(kind)) {
                without.add(kind);
            }
        }
        assertEquals(Set.of(), without, "these have no dance of their own yet");
        Set<String> made = new TreeSet<>();
        for (Dance d : Dance.all()) {
            made.add(d.kind());
        }
        assertEquals(animals, made, "and no dance is for something that isn't there");
    }

    @Test
    void anAnimalNobodyThoughtOfYetDancesToo() {
        for (String odd : new String[]{"MOOBLOOM", "", null}) {
            assertSame(Dance.GENERAL, Dance.of(odd));
        }
        assertTrue(figures(Dance.GENERAL) >= 6, "a real dance, not one spin");
    }

    @Test
    void neverAMonsterAPlayerOrAGolem() {
        for (String no : List.of("ZOMBIE", "CREEPER", "PLAYER", "VILLAGER", "IRON_GOLEM", "COPPER_GOLEM", "SLIME",
                "ARMOR_STAND")) {
            assertFalse(animals().contains(no), no);
        }
    }

    /** How many different bars a dance has. */
    private static int figures(Dance d) {
        Set<List<Step>> bars = new HashSet<>();
        for (int bar = 0; bar < Dance.BARS; bar++) {
            List<Step> one = new ArrayList<>();
            for (int t = 0; t < DanceFigure.BAR; t++) {
                one.add(d.step((long) bar * DanceFigure.BAR + t));
            }
            bars.add(one);
        }
        return bars.size();
    }

    @Test
    void noTwoAreTheSameAndNoneIsOnlyASpin() {
        Map<List<Step>, String> seen = new HashMap<>();
        Set<String> titles = new HashSet<>();
        for (Dance d : Dance.all()) {
            List<Step> all = new ArrayList<>();
            for (int t = 0; t < ALL_TICKS; t++) {
                all.add(d.step(t));
            }
            String other = seen.put(all, d.kind());
            assertEquals(null, other, d.kind() + " and " + other + " dance the same");
            assertTrue(d.title().matches("the [A-Z][^:]+: .+"), d.kind() + " says what it is: " + d.title());
            assertTrue(titles.add(d.title().split(":")[0]), d.title());
            assertTrue(figures(d) >= 5, d.kind() + " does " + figures(d) + " different things");
            int spins = 0;
            for (int bar = 0; bar < Dance.BARS; bar++) {
                boolean only = true;
                for (int t = 0; t < DanceFigure.BAR; t++) {
                    Step a = d.step((long) bar * DanceFigure.BAR + t);
                    only &= a.act() == null && a.hop() == 0 && a.pitch() == 0 && a.y() == 0;
                }
                double turned = d.step((bar + 1L) * DanceFigure.BAR - 1).yaw() - d.step((long) bar * DanceFigure.BAR)
                        .yaw();
                spins += only && Math.abs(turned) > 80 ? 1 : 0;
            }
            assertTrue(spins <= 3, d.kind() + " does more than turn round: " + spins + " bars of it");
            assertTrue(d.voice() > 0.5 && d.voice() < 2, d.kind());
        }
    }

    @Test
    void smoothAndOnItsOwnSpot() {
        for (Dance d : with(Dance.GENERAL)) {
            Step before = Step.STILL;
            for (int t = 0; t <= ALL_TICKS; t++) {
                Step s = d.step(t);
                check(d, t, before, s);
                if (t % DanceFigure.BAR == 0) {
                    home(d, t, s);
                }
                before = s;
            }
            // from the end of any bar into the last one, and out of it
            before = Step.STILL;
            for (int t = 0; t < DanceFigure.BAR; t++) {
                check(d, 1000 + t, before, d.finale(t));
                before = d.finale(t);
            }
            assertTrue(Math.hypot(before.x(), before.z()) < 0.05 && Math.abs(before.y()) < 0.05, d.kind()
                    + " ends on its spot: " + before);
            assertTrue(Math.abs(DanceRules.turned(0, before.yaw())) < 20, d.kind() + " ends the way it stood: " + before);
            assertTrue(Math.abs(before.pitch()) < 10, d.kind() + ": " + before);
        }
    }

    /** All of them, the little ones' own too. */
    private static List<Dance> with(Dance more) {
        List<Dance> out = new ArrayList<>(Dance.all());
        for (Dance d : Dance.all()) {
            if (Dance.of(d.kind(), true) != d) {
                out.add(Dance.of(d.kind(), true));
            }
        }
        out.add(more);
        return out;
    }

    static void check(Dance d, int t, Step a, Step b) {
        String at = d.kind() + " at " + t + ": " + a + " -> " + b;
        assertTrue(Math.hypot(b.x(), b.z()) <= 0.36, "never off its spot, " + at);
        assertTrue(Math.abs(b.y()) <= (b.show() == DanceFigure.Show.FLOAT ? 0.9 : 0.7) && (b.y() == 0 || d.body() != Body.FEET || d.kind().equals("AXOLOTL")
                || d.kind().isEmpty() || b.show() == DanceFigure.Show.FLOAT), "nobody without wings or fins floats, " + at);
        assertTrue(Math.hypot(b.x() - a.x(), b.z() - a.z()) <= 0.16, "small steps, " + at);
        assertTrue(Math.abs(b.y() - a.y()) <= 0.12, "no jerk, " + at);
        double turn = ((b.yaw() - a.yaw()) % 360 + 540) % 360 - 180;
        assertTrue(Math.abs(turn) <= DanceRules.MOST_TURN, "no whipping round, " + at);
        assertTrue(Math.abs(b.pitch()) <= 60 && Math.abs(b.pitch() - a.pitch()) <= 35, "a head, not a hammer, " + at);
        assertTrue(b.squash() >= 0 && b.squash() <= 0.36 && Math.abs(b.squash() - a.squash()) < 0.09,
                "never bigger than itself, " + at);
        assertTrue(b.hop() >= 0 && b.hop() <= 0.3, "low hops, " + at);
    }

    /** Gestures one looks at all the while they last; the others only as they begin and end. */
    private static final Set<Act> A_SHOW = EnumSet.of(Act.LIE, Act.HEAD_UP, Act.SHAKE_DRY, Act.POUNCE, Act.ROLL, Act.SNEEZE,
            Act.ON_BACK, Act.GRAZE, Act.TONGUE, Act.LEAP, Act.SCENT, Act.SNIFF, Act.HAPPY, Act.BARREL, Act.PLAY_DEAD,
            Act.FAIRY, Act.TOSS, Act.POUT);

    /**
     * Whether one sees something of it in every tick: only what this kind's own figure shows. A nod is nothing on a chick
     * or a fish, a breath is nothing on anybody.
     */
    static boolean[] seen(List<Step> steps, String kind, boolean baby) {
        boolean[] out = new boolean[steps.size()];
        Act before = null;
        for (int t = 1; t < out.length; t++) {
            Step a = steps.get(t - 1);
            Step b = steps.get(t);
            double turn = Math.abs(((b.yaw() - a.yaw()) % 360 + 540) % 360 - 180);
            double way = Math.hypot(b.x() - a.x(), b.z() - a.z());
            Act act = b.act() == null || DanceRules.looksRight(kind, b.act(), baby) ? b.act() : null;
            out[t] |= way > 0.008 || Math.abs(b.squash() - a.squash()) > 0.01 || Math.abs(b.y() - a.y()) > 0.008 || A_SHOW.contains(act)
                    || turn > 1.2 && (way > 0.0005 || DanceRules.turnsHead(kind, baby))
                    || Math.abs(b.pitch() - a.pitch()) > 1.2 && DanceRules.nods(kind, baby);
            if (b.hop() > 0) {
                java.util.Arrays.fill(out, t, Math.min(out.length, t + 7), true);
            }
            if (act != before) {
                // it sits down, it gets up: a camel takes its time, and a ball is long in coming undone
                int takes = kind.startsWith("CAMEL") ? 40 : before == Act.BALL ? 25 : 9;
                java.util.Arrays.fill(out, t, Math.min(out.length, t + takes), true);
            }
            before = act;
        }
        return out;
    }

    @Test
    void nobodyStandsThereDoingNothing() {
        List<String> dull = new ArrayList<>();
        for (String kind : kindsAndTheGeneral()) {
            for (boolean baby : new boolean[]{false, true}) {
                Dance d = Dance.of(kind, baby);
                List<Step> all = new ArrayList<>();
                for (int t = 0; t < ALL_TICKS + DanceFigure.BAR; t++) {
                    all.add(t < ALL_TICKS ? d.step(t) : d.finale(t - ALL_TICKS));
                }
                boolean[] seen = seen(all, kind, baby);
                int still = 0;
                for (int t = 1; t < seen.length; t++) {
                    still = seen[t] ? 0 : still + 1;
                    if (still == 17) {
                        dull.add(kind + (baby ? " (little)" : "") + " in bar " + (t / DanceFigure.BAR + 1));
                    }
                }
                for (int bar = 0; bar <= Dance.BARS; bar++) {
                    int moving = 0;
                    for (int t = 0; t < DanceFigure.BAR; t++) {
                        moving += seen[bar * DanceFigure.BAR + t] ? 1 : 0;
                    }
                    if (moving < DanceFigure.BAR / 2) {
                        dull.add(kind + (baby ? " (little)" : "") + " bar " + (bar + 1) + " moves in " + moving + " ticks");
                    }
                }
            }
        }
        assertEquals(List.of(), dull, "never still for as long as a second, and every bar has something to see");
    }

    /** With one nobody knows, whose head may well be stiff: its dance may not need a nod either. */
    private static List<String> kindsAndTheGeneral() {
        List<String> out = new ArrayList<>(animals());
        out.add("MOOBLOOM");
        return out;
    }

    @Test
    void aStrangerDancesWithItsWholeBody() {
        List<Step> all = new ArrayList<>();
        for (int t = 0; t < ALL_TICKS + DanceFigure.BAR; t++) {
            all.add(t < ALL_TICKS ? Dance.GENERAL.step(t) : Dance.GENERAL.finale(t - ALL_TICKS));
        }
        int still = 0;
        for (boolean moves : seen(all, "COD", false)) {
            still = moves ? 0 : still + 1;
            assertTrue(still <= 16, "also when its head never moves");
        }
    }

    @Test
    void noQuickerThanAClientIsTold() {
        for (Dance d : with(Dance.GENERAL)) {
            for (boolean head : new boolean[]{true, false}) {
                int last = -100;
                double way = 0;
                for (int t = 1; t < ALL_TICKS; t++) {
                    double by = head ? d.step(t).pitch() - d.step(t - 1).pitch()
                            : ((d.step(t).yaw() - d.step(t - 1).yaw()) % 360 + 540) % 360 - 180;
                    if (Math.abs(by) > 0.5 && Math.signum(by) != Math.signum(way)) {
                        // (the first swing of a figure is a half one)
                        assertTrue(t - last >= 4 || t % (DanceFigure.BAR / 2) < 6, d.kind() + (head ? " nods" : " turns")
                                + " to and fro too quickly to be seen, at " + t);
                        last = t;
                        way = by;
                    }
                }
            }
        }
    }

    @Test
    void theLittleOnesHaveTheSameDanceButForWhatTheyCant() {
        assertNotSame(Dance.of("CHICKEN"), Dance.of("CHICKEN", true), "a chick can't peck with a neck it hasn't got");
        assertSame(Dance.of("CHICKEN"), Dance.of("CHICKEN", false));
        assertSame(Dance.of("COW"), Dance.of("COW", true));
        assertSame(Dance.GENERAL, Dance.of("MOOBLOOM", true));
        assertSame(Dance.GENERAL, Dance.of(null, true));
        for (int t = 0; t < 3 * DanceFigure.BAR; t++) {
            assertEquals(Dance.of("CHICKEN").step(t), Dance.of("CHICKEN", true).step(t));
        }
        assertEquals("CHICKEN", Dance.of("CHICKEN", true).kind());
    }

    static void home(Dance d, int t, Step s) {
        assertTrue(Math.hypot(s.x(), s.z()) < 0.02 && Math.abs(s.y()) < 0.02 && s.squash() < 0.01, d.kind()
                + " is on its spot at the bar " + t + ": " + s);
    }

    @Test
    void hopsLandBeforeTheNext() {
        for (Dance d : with(Dance.GENERAL)) {
            int last = -100;
            double speed = 0;
            for (int t = 0; t < 2 * ALL_TICKS; t++) {
                double hop = d.step(t).hop();
                if (hop > 0) {
                    assertTrue(t - last >= airtime(speed * 1.15), d.kind() + " hops again in the air at " + t);
                    last = t;
                    speed = hop;
                }
            }
        }
    }

    /** How many ticks a hop takes, by the game's own fall. */
    static int airtime(double v) {
        double y = 0;
        int t = 0;
        while (v > 0 || y > 0) {
            y += v;
            v = (v - 0.08) * 0.98;
            t++;
        }
        return speedless(t);
    }

    private static int speedless(int t) {
        return t <= 1 ? 0 : t - 1;
    }

    @Test
    void onlyItsOwnGestures() {
        Set<String> horses = Set.of("HORSE", "DONKEY", "MULE", "SKELETON_HORSE", "ZOMBIE_HORSE", "CAMEL", "CAMEL_HUSK",
                "LLAMA", "TRADER_LLAMA");
        Map<Act, Set<String>> who = new EnumMap<>(Act.class);
        who.put(Act.SIT, Set.of("WOLF", "CAT", "PARROT", "FOX", "PANDA", "CAMEL", "CAMEL_HUSK"));
        for (Act cats : List.of(Act.LIE, Act.HEAD_UP)) {
            who.put(cats, Set.of("CAT"));
        }
        who.put(Act.SNEAK, Set.of("CAT", "OCELOT", "FOX"));
        who.put(Act.TILT, Set.of("WOLF", "FOX"));
        who.put(Act.SHAKE_DRY, Set.of("WOLF"));
        who.put(Act.POUNCE, Set.of("FOX"));
        for (Act panda : List.of(Act.ROLL, Act.SNEEZE, Act.ON_BACK)) {
            who.put(panda, Set.of("PANDA"));
        }
        Set<String> rear = new HashSet<>(horses);
        rear.add("POLAR_BEAR");
        who.put(Act.REAR, rear);
        Set<String> graze = new HashSet<>(horses);
        graze.add("SHEEP");
        who.put(Act.GRAZE, graze);
        who.put(Act.BRAY, horses);
        who.put(Act.HEAD_DOWN, Set.of("GOAT"));
        for (Act frog : List.of(Act.CROAK, Act.TONGUE, Act.LEAP)) {
            who.put(frog, Set.of("FROG"));
        }
        who.put(Act.BALL, Set.of("ARMADILLO"));
        for (Act sniffer : List.of(Act.SCENT, Act.SNIFF, Act.HAPPY)) {
            who.put(sniffer, Set.of("SNIFFER"));
        }
        who.put(Act.BARREL, Set.of("BEE"));
        who.put(Act.PUFF, Set.of("PUFFERFISH"));
        who.put(Act.PLAY_DEAD, Set.of("AXOLOTL"));
        who.put(Act.FAIRY, Set.of("ALLAY"));
        who.put(Act.FACEPLANT, Set.of("FOX"));
        who.put(Act.NAP, Set.of("FOX", "BAT"));
        who.put(Act.DIG, Set.of("SNIFFER"));
        who.put(Act.DASH, Set.of("CAMEL", "CAMEL_HUSK"));
        who.put(Act.TOSS, Set.of("HOGLIN"));
        who.put(Act.POUT, Set.of("PANDA"));
        Set<Act> used = EnumSet.noneOf(Act.class);
        for (Dance d : with(Dance.GENERAL)) {
            for (DancePhrase p : DanceMoves.of(d.kind())) {
                for (Act act : p.acts()) {
                    assertTrue(who.get(act).contains(d.kind()), d.kind() + " can't do " + act + ": " + p.name());
                    used.add(act);
                }
            }
            assertEquals(null, d.finale(DanceFigure.BAR - 1).act(), "the last bow has no gesture to come out of");
        }
        assertEquals(EnumSet.allOf(Act.class), used, "every gesture is in a dance");
    }
}
