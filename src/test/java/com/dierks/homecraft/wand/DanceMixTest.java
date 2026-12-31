package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Step;
import com.dierks.homecraft.wand.DanceMix.Drawn;
import com.dierks.homecraft.wand.DancePhrase.Look;
import com.dierks.homecraft.wand.DancePhrase.Part;
import com.dierks.homecraft.wand.DanceTune.Mood;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** No two dances alike: every kind's box of moves, and a thousand draws out of each. */
class DanceMixTest {

    private static final int BAR = DanceFigure.BAR;
    /** Sixteen seconds: seven bars and the bow. */
    private static final int BARS = 7;

    private static List<Dance> kinds() {
        List<Dance> out = new ArrayList<>(Dance.all());
        out.add(Dance.GENERAL);
        return out;
    }

    private static Drawn draw(String kind, boolean baby, long seed, List<Drawn> seen) {
        return DanceMix.draw(kind, baby, seed, 0, BARS, Mood.values()[(int) Math.floorMod(seed, 4L)], seen);
    }

    @Test
    void everyKindHasABigBoxOfItsOwn() {
        for (Dance d : kinds()) {
            Set<String> names = new HashSet<>();
            Set<List<Step>> moves = new HashSet<>();
            for (DancePhrase p : DanceMoves.of(d.kind())) {
                assertTrue(names.add(p.name()), d.kind() + " has two called " + p.name());
                assertTrue(moves.add(new Drawn(List.of(p)).steps()), d.kind() + " has the same move twice: " + p.name());
            }
            for (boolean baby : new boolean[]{false, true}) {
                List<DancePhrase> box = DanceMix.box(d.kind(), baby);
                String who = d.kind() + (baby ? " (little)" : "");
                assertTrue(box.stream().filter(p -> p.part() != Part.RARE).count() >= (baby ? 16 : 17), who + " has only "
                        + box.stream().filter(p -> p.part() != Part.RARE).count());
                assertTrue(box.stream().filter(p -> p.part() == Part.OPEN).count() >= 4, who + " opens the same way too often");
                assertTrue(box.stream().anyMatch(p -> p.part() == Part.OPEN && p.length() == 1), who);
                assertTrue(box.stream().filter(p -> p.part() == Part.BIG && !p.looks().contains(Look.ROUND)
                        && p.length() == 1).count() >= 4, who + " ends the same way too often");
                for (DancePhrase open : box) {
                    assertTrue(open.part() != Part.OPEN || box.stream().anyMatch(p -> p.part() == Part.BIG
                            && p.length() == 1 && p.differs(open)), who + " can't end after " + open.name());
                }
                assertTrue(box.stream().anyMatch(p -> p.part() == Part.RARE), who + " has no surprise");
            }
        }
    }

    @Test
    void itsFirstBarsAreAllInTheBox() {
        for (Dance d : kinds()) {
            Set<List<Step>> bars = new HashSet<>();
            for (DancePhrase p : DanceMoves.of(d.kind())) {
                for (DanceFigure f : p.bars()) {
                    bars.add(new Drawn(List.of(new DancePhrase("", Part.MOVE, List.of(f)))).steps());
                }
            }
            for (int bar = 1; bar <= Dance.BARS; bar++) {
                assertTrue(bars.contains(new Drawn(List.of(new DancePhrase("", Part.MOVE, List.of(d.bar(bar))))).steps()),
                        d.kind() + " has lost bar " + bar);
            }
        }
    }

    @Test
    void everyMoveBeginsAndEndsAtHomeAndIsSmooth() {
        for (Dance d : kinds()) {
            for (DancePhrase p : DanceMoves.of(d.kind())) {
                Step before = Step.STILL;
                int hop = -100;
                double speed = 0;
                for (int t = 0; t < p.length() * BAR; t++) {
                    Step s = p.at(t);
                    try {
                        DanceTest.check(d, t, before, s);
                        if (t == 0) {
                            DanceTest.home(d, t, s);
                        }
                    } catch (AssertionError e) {
                        throw new AssertionError(p.name() + ": " + e.getMessage(), e);
                    }
                    if (s.hop() > 0) {
                        assertTrue(t - hop >= DanceTest.airtime(speed * 1.15), d.kind() + " " + p.name() + " " + t);
                        hop = t;
                        speed = s.hop();
                    }
                    before = s;
                }
                assertTrue(Math.hypot(before.x(), before.z()) < 0.1 && Math.abs(before.y()) < 0.1
                        && Math.abs(before.pitch()) < 25 && Math.abs(DanceRules.turned(0, before.yaw())) < 30, d.kind() + " "
                        + p.name() + " ends at home: " + before);
                assertTrue(p.length() * BAR - hop >= DanceTest.airtime(speed * 1.15), d.kind() + " " + p.name()
                        + " is down before the next one hops");
            }
        }
    }

    @Test
    void nothingIsLostOnTheWayToAClient() {
        for (Dance d : kinds()) {
            for (DancePhrase p : DanceMix.box(d.kind(), false)) {
                List<Step> steps = new Drawn(List.of(p)).steps();
                for (boolean head : new boolean[]{true, false}) {
                    int last = -100;
                    double way = 0;
                    int lost = 0;
                    for (int t = 1; t < steps.size(); t++) {
                        double by = head ? steps.get(t).pitch() - steps.get(t - 1).pitch()
                                : ((steps.get(t).yaw() - steps.get(t - 1).yaw()) % 360 + 540) % 360 - 180;
                        if (Math.abs(by) > 0.5 && Math.signum(by) != Math.signum(way)) {
                            lost += t - last < 4 && t % (BAR / 2) >= 6 ? 1 : 0;
                            last = t;
                            way = by;
                        }
                    }
                    assertTrue(lost <= 1, d.kind() + (head ? " nods" : " turns") + " too quickly to be seen: " + p.name());
                }
                boolean[] seen = DanceTest.seen(steps, d.kind(), false);
                int still = 0;
                for (boolean one : seen) {
                    still = one ? 0 : still + 1;
                    // (asleep, in love or stuck in the ground it may lie still: that is the joke)
                    assertTrue(still <= 25 || p.part() == Part.RARE, d.kind() + " only stands there: " + p.name());
                }
            }
        }
    }

    @Test
    void aThousandDancesOfEveryKind() {
        for (Dance d : kinds()) {
            for (boolean baby : new boolean[]{false, true}) {
                String who = d.kind() + (baby ? " (little)" : "");
                List<Drawn> seen = new ArrayList<>();
                Set<DancePhrase> used = new HashSet<>();
                Set<Drawn> all = new HashSet<>();
                int surprises = 0;
                double again = 0;
                for (int i = 0; i < 1000; i++) {
                    Drawn drawn = draw(d.kind(), baby, i * 7919L + d.kind().hashCode(), seen);
                    rules(who, drawn, BARS);
                    assertFalse(seen.contains(drawn), who + " danced that a moment ago: " + drawn);
                    if (!seen.isEmpty()) {
                        List<DancePhrase> last = seen.getFirst().phrases();
                        assertNotEquals(last.getFirst(), drawn.phrases().getFirst(), who + " opens as the last time");
                        assertNotEquals(last.getLast(), drawn.phrases().getLast(), who + " ends as the last time");
                        again += (double) drawn.phrases().stream().filter(last::contains).count() / drawn.phrases().size();
                    }
                    for (DancePhrase p : drawn.phrases()) {
                        assertTrue(p.suits(d.kind(), baby), who + ": " + p.name());
                        for (Act act : p.acts()) {
                            assertTrue(DanceRules.looksRight(d.kind(), act, baby), who + ": " + act);
                        }
                    }
                    used.addAll(drawn.phrases());
                    surprises += drawn.surprise() ? 1 : 0;
                    all.add(drawn);
                    seen.addFirst(drawn);
                    if (seen.size() > DanceMemory.LAST) {
                        seen.removeLast();
                    }
                }
                Set<DancePhrase> never = new HashSet<>(DanceMix.box(d.kind(), baby));
                never.removeAll(used);
                assertEquals(List.of(), never.stream().map(DancePhrase::name).toList(), who + " never does these");
                assertTrue(surprises > 60 && surprises < 140, who + " surprises: " + surprises);
                assertTrue(all.size() > 700, who + " danced " + all.size() + " different dances");
                assertTrue(again / 999 < 0.25, who + " does too much of the last dance again: " + again / 999);
            }
        }
    }

    /** What is true of every dance. */
    private static void rules(String who, Drawn drawn, int bars) {
        List<DancePhrase> moves = drawn.phrases();
        String what = who + ": " + drawn;
        assertEquals(bars * BAR, drawn.steps().size(), what);
        assertSame(Part.OPEN, moves.getFirst().part(), what);
        if (bars > moves.getFirst().length()) {
            assertSame(Part.BIG, moves.getLast().part(), what);
            assertFalse(moves.getLast().looks().contains(Look.ROUND), "the bow comes out of a turn: " + what);
        }
        if (bars <= 10) {
            assertEquals(moves.size(), new HashSet<>(moves).size(), "none twice: " + what);
        }
        assertTrue(moves.stream().filter(p -> p.part() == Part.RARE).count() <= 1, what);
        for (int i = 1; i < moves.size(); i++) {
            assertTrue(moves.get(i).differs(moves.get(i - 1)), moves.get(i - 1).name() + " and " + moves.get(i).name()
                    + " look alike: " + what);
        }
    }

    @Test
    void anyLengthAndAnyMomentOfTheMusic() {
        for (Dance d : kinds()) {
            for (int bars = 0; bars <= 30; bars++) {
                for (int first = 0; first < 8; first++) {
                    Drawn drawn = DanceMix.draw(d.kind(), false, 31L * bars + first, first, bars, Mood.BOLD, List.of());
                    if (bars == 0) {
                        assertEquals(List.of(), drawn.steps());
                        continue;
                    }
                    rules(d.kind() + " " + bars + " bars from " + first, drawn, bars);
                    int bar = first;
                    for (DancePhrase p : drawn.phrases()) {
                        for (int i = 0; i < p.length(); i++) {
                            assertTrue(p.length() == 1 || !DanceMix.line(bar + i), "the bar for all is free: " + drawn);
                        }
                        assertSame(p, drawn.in(bar - first), "which move it is at");
                        assertSame(p, drawn.in(bar + p.length() - 1 - first), "to its end");
                        bar += p.length();
                    }
                }
            }
        }
    }

    @Test
    void theSameSeedIsTheSameDance() {
        assertEquals(draw("CHICKEN", true, 5, List.of()), draw("CHICKEN", true, 5, List.of()));
        assertNotEquals(draw("CHICKEN", true, 5, List.of()), draw("CHICKEN", true, 6, List.of()));
    }

    @Test
    void aBatHasTheTimeToFlyToItsBedAndHangsStillThere() {
        DancePhrase nap = DanceMoves.of("BAT").stream().filter(p -> p.acts().contains(Act.NAP)).findFirst().orElseThrow();
        int asleep = 0;
        for (int t = 0; t < nap.length() * BAR; t++) {
            Step s = nap.at(t);
            if (s.act() == Act.NAP) {
                assertTrue(asleep++ > 0 || t >= DanceFloor.NOD_OFF, "it falls asleep at once");
                assertEquals(0, s.y(), "the game would put it a block lower");
                assertTrue(Math.hypot(s.x(), s.z()) < 0.06, "it hangs still");
            }
        }
        assertTrue(asleep > BAR, "a real nap");
    }

    @Test
    void slowTurnsStayWhole() {
        for (String kind : List.of("TURTLE", "HAPPY_GHAST")) {
            DancePhrase turn = DanceMoves.of(kind).stream().filter(p -> p.length() == 4).findFirst().orElseThrow();
            double last = 0;
            for (int t = 0; t < 4 * BAR; t++) {
                double yaw = turn.at(t).yaw();
                assertTrue(yaw >= last && yaw - last < 5, kind + " turns once, slowly, all the way: " + yaw);
                last = yaw;
            }
            assertTrue(last > 350);
        }
    }

    @Test
    void oneBarInEightIsForAll() {
        int lines = 0;
        for (int bar = 0; bar < 80; bar++) {
            lines += DanceMix.line(bar) ? 1 : 0;
        }
        assertEquals(10, lines);
        assertTrue(DanceMix.line(5), "in the first dance too, before its last two bars");
        Set<DancePhrase> moves = new HashSet<>();
        DancePhrase last = null;
        for (int turn = 0; turn < 6; turn++) {
            DancePhrase p = DanceMix.together(turn, last, List.of());
            assertNotEquals(last, p);
            last = p;
            Step before = Step.STILL;
            for (int t = 0; t < BAR; t++) {
                DanceTest.check(Dance.of("TURTLE"), t, before, p.at(t));
                before = p.at(t);
            }
            for (Dance d : kinds()) {
                assertTrue(p.suits(d.kind(), true) && p.suits(d.kind(), false) && p.acts().isEmpty(), d.kind());
            }
            moves.add(p);
        }
        assertEquals(6, moves.size(), "another one every time");
    }

    @Test
    void theLineTakesNobodysBestMoveAndDiffersFromWhatIsBesideIt() {
        for (Dance d : kinds()) {
            for (int seed = 0; seed < 40; seed++) {
                Drawn drawn = draw(d.kind(), false, seed, List.of());
                int in = 0;
                for (int bar = 0; bar < BARS; bar++) {
                    DancePhrase p = drawn.in(bar);
                    boolean joins = DanceMix.joins(drawn, true, bar);
                    in += joins ? 1 : 0;
                    assertFalse(joins && (bar == 0 || bar == BARS - 1 || p.part() == Part.RARE || p.length() > 1), p.name());
                }
                assertFalse(DanceMix.joins(drawn, true, BARS), "nor its bow");
                assertTrue(in > 0 || drawn.phrases().size() < 4, "all the others do: " + drawn);
                assertTrue(drawn.in(0).length() > 1 || DanceMix.joins(drawn, false, 0), "it has danced a while already");
            }
        }
        java.util.Random rng = new java.util.Random(4);
        int alike = 0;
        int all = 0;
        for (int i = 0; i < 2000; i++) {
            List<DancePhrase> beside = new ArrayList<>();
            for (int two = 0; two < 2; two++) { // two animals
                Drawn drawn = draw(kinds().get(rng.nextInt(46)).kind(), false, i * 31L + two, List.of());
                int bar = 1 + rng.nextInt(6);
                beside.add(drawn.in(bar - 1));
                beside.add(drawn.in(bar + 1)); // null: its bow
            }
            DancePhrase line = DanceMix.together(i, null, beside);
            for (DancePhrase p : beside) {
                all++;
                alike += p == null ? line.looks().contains(Look.ROUND) ? 1 : 0 : line.differs(p) ? 0 : 1;
            }
        }
        assertTrue(alike < all / 50, "beside a move that looks like it: " + alike + " of " + all);
    }

    @Test
    void wandedAgainAndAgainItGoesOnWithNewMoves() {
        for (Dance d : kinds()) {
            for (int every : new int[]{1, 2, 3}) { // a bar more, two bars more...
                List<DancePhrase> done = new ArrayList<>(draw(d.kind(), false, every, List.of()).phrases());
                int bars = BARS;
                int now = 0;
                for (int cast = 0; cast < 30; cast++) {
                    // as DanceFloor does it: all stays but the big one for the end, if that has not begun
                    now += every;
                    int begun = new Drawn(done).begun(now);
                    if (begun < done.size()) {
                        done.removeLast();
                    }
                    int from = new Drawn(done).bars();
                    bars += every;
                    Drawn more = DanceMix.more(d.kind(), false, cast * 17L + every, done, from, bars - from, Mood.MERRY,
                            List.of());
                    assertEquals(bars - from, more.bars(), d.kind());
                    done.addAll(more.phrases());
                }
                String what = d.kind() + " every " + every + " bars: " + new Drawn(done);
                assertSame(Part.BIG, done.getLast().part(), what);
                for (int i = 1; i < done.size(); i++) {
                    assertTrue(done.get(i).differs(done.get(i - 1)), done.get(i - 1).name() + " and " + done.get(i).name()
                            + " look alike: " + what);
                    for (int j = Math.max(0, i - 5); j < i; j++) {
                        assertNotEquals(done.get(j), done.get(i), "again so soon: " + what);
                    }
                }
                long opens = done.stream().filter(p -> p.part() == Part.OPEN).count();
                assertTrue(opens < done.size() * 0.45, opens + " openings of " + done.size() + ": " + what);
                assertTrue(new HashSet<>(done).size() >= Math.min(12, DanceMix.box(d.kind(), false).size() / 2),
                        new HashSet<>(done).size() + " different ones: " + what);
                int bar = 0;
                for (DancePhrase p : done) {
                    for (int i = 0; i < p.length(); i++, bar++) {
                        assertTrue(p.length() == 1 || !DanceMix.line(bar), "the bar for all is free: " + what);
                    }
                }
            }
        }
    }

    @Test
    void twoInTurnAtOneAnimalNeverSeeTheLastDanceAgain() {
        for (String kind : List.of("CHICKEN", "HORSE", "COW", "TURTLE")) {
            DanceMemory memory = new DanceMemory();
            Drawn last = null;
            double again = 0;
            for (int i = 0; i < 1000; i++) {
                String[] keys = {"the animal", i % 2 == 0 ? "her" : "him"};
                Drawn drawn = draw(kind, false, i * 13L, memory.last(keys));
                memory.begins(drawn, keys);
                if (last != null) {
                    assertNotEquals(last.phrases().getFirst(), drawn.phrases().getFirst(), kind + " opens as just now");
                    assertNotEquals(last.phrases().getLast(), drawn.phrases().getLast(), kind + " ends as just now");
                    again += drawn.phrases().stream().filter(last.phrases()::contains).count();
                }
                last = drawn;
            }
            assertTrue(again / 999 < 1, kind + ": " + again / 999 + " moves of the last dance again");
        }
    }

    @Test
    void onlyWhatWasReallyDancedIsRemembered() {
        DanceMemory memory = new DanceMemory();
        Drawn one = draw("COW", false, 1, List.of());
        Drawn two = draw("COW", false, 2, List.of());
        DanceMemory.Seen first = memory.begins(one, "cow", "her");
        DanceMemory.Seen second = memory.begins(two, "calf", "her");
        assertEquals(List.of(two, one), memory.last("her", "cow"), "each once, the newest first");
        assertEquals(List.of(one), memory.last("cow"));
        Drawn begun = new Drawn(two.phrases().subList(0, 2));
        memory.was(second, begun);
        assertEquals(List.of(begun, one), memory.last("her"), "hit after two moves");
        memory.was(first, new Drawn(List.of()));
        assertEquals(List.of(begun), memory.last("her", "cow"), "hit before the first");
        for (int i = 0; i < 9; i++) {
            memory.begins(draw("COW", false, i, List.of()), "her");
        }
        assertEquals(DanceMemory.LAST, memory.last("her", "calf").size());
        assertEquals(List.of(), memory.last("nobody"));
    }

    @Test
    void whatOneSees() {
        DancePhrase spin = new DancePhrase("", Part.MOVE, List.of(DanceFigure.spin(1)));
        DancePhrase ring = new DancePhrase("", Part.MOVE, List.of(DanceFigure.ring(-1, 0.2)));
        DancePhrase hops = new DancePhrase("", Part.MOVE, List.of(DanceFigure.hops(0.2, 10)));
        DancePhrase both = new DancePhrase("", Part.MOVE, List.of(DanceFigure.hops(0.2, 10).and(DanceFigure.spin(1))));
        DancePhrase nod = new DancePhrase("", Part.MOVE, List.of(DanceFigure.nod(30, 1)));
        DancePhrase tail = new DancePhrase("", Part.MOVE, List.of(DanceFigure.behind(20, 0.08)));
        assertFalse(spin.differs(ring), "not two spins in a row");
        assertFalse(both.differs(hops) || both.differs(spin), "nor two hops");
        assertTrue(spin.differs(hops) && spin.differs(tail) && hops.differs(nod));
        assertEquals(Look.BEHIND, tail.look());
        assertFalse(nod.suits("CHICKEN", true), "a chick's head is part of it: a nod nobody would see");
        assertTrue(nod.suits("CHICKEN", false) && nod.suits("COW", true));
        assertFalse(nod.suits("COD", false));
        DancePhrase rear = new DancePhrase("", Part.MOVE, List.of(DanceFigure.still().with(Act.REAR)));
        assertTrue(rear.suits("POLAR_BEAR", false) && !rear.suits("POLAR_BEAR", true));
        assertTrue(spin.lively() > nod.lively());
    }
}
