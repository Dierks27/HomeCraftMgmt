package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.BallRules.Phase;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.FakeStage.Standing;
import com.dierks.homecraft.games.castle.ShowDance.Part;
import com.dierks.homecraft.games.castle.Troupe.Dancer;
import com.dierks.homecraft.pack.CastleSound;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Whole shows of the dancing animals: how they begin, what a tap and a jump do in them, and that the ball is left alone. */
class AnimalShowTest {

    private final FakeStage stage = new FakeStage(4);
    private final RoyalBall ball = stage.add(new RoyalBall(stage.kit));
    private final AnimalShow show = stage.add(new AnimalShow(stage.kit, ball));

    private Player watches(String name, boolean pack) {
        Player p = stage.join(name, pack);
        stage.walk(p, 57.5, 16, 48.4);
        stage.run(40);
        return p;
    }

    /** The dancer of this name, as it stands there now. */
    private Standing dancer(int i, int shows) {
        Dancer d = Troupe.at(shows).get(i);
        String key = AnimalShow.DANCER + i;
        List<Standing> all = new ArrayList<>();
        stage.taps.marks().forEach((id, k) -> {
            Standing s = stage.standing.get(id);
            if (k.equals(key) && s != null && s.body != null) {
                all.add(s);
            }
        });
        assertTrue(all.size() <= 1, d.id() + " is there twice");
        return all.isEmpty() ? null : all.get(0);
    }

    private void to(Part part) {
        for (int i = 0; i < 4000 && show.part() != part; i++) {
            stage.run(1);
        }
        assertEquals(part, show.part());
    }

    private void toTheEnd() {
        for (int i = 0; i < 6000 && show.on(); i++) {
            stage.run(1);
        }
        assertFalse(show.on(), "it has an end");
    }

    @Test
    void aWholeShowComesAndGoesAndCanBeSeenAgain() {
        Player nell = watches("Nell", true);
        assertTrue(stage.sees(nell).containsAll(List.of("castle_theatre", "castle_tutu_pink")), stage.sees(nell).toString());
        int before = stage.standing.size();
        stage.tap(nell, AnimalShow.THEATRE);
        assertTrue(show.on());
        Set<Part> parts = EnumSet.noneOf(Part.class);
        int most = 0;
        int ticks = 0;
        while (show.on()) {
            stage.run(1);
            ticks++;
            if (show.part() != null) {
                parts.add(show.part());
            }
            int there = 0;
            for (int i = 0; i < Troupe.ALL; i++) {
                there += dancer(i, 0) == null ? 0 : 1;
            }
            most = Math.max(most, there);
        }
        assertEquals(EnumSet.allOf(Part.class), parts, "a solo too, when nobody asks for one");
        assertEquals(Troupe.ALL, most);
        assertTrue(ticks > 90 * 20 && ticks < 150 * 20, "about two minutes: " + ticks / 20);
        assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals(CastleSound.APPLAUSE)));
        assertTrue(stage.rockets.size() >= 3);
        assertTrue(stage.sees(nell).contains("castle_theatre_curtain"), "a moment's rest");
        stage.run(AnimalShow.REST + 20);
        assertEquals(before, stage.standing.size(), "the room as it was");
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        stage.tap(nell, AnimalShow.THEATRE);
        toTheEnd();
        stage.tap(nell, AnimalShow.THEATRE);
        assertFalse(show.on(), "the curtain is still shut");
        stage.run(AnimalShow.REST);
        assertTrue(show.on(), "but the tap is not forgotten");
        to(Part.ROUND);
        assertEquals(Troupe.at(2).get(Troupe.GUEST).type(), dancer(Troupe.GUEST, 2).body.type());
        assertNotEquals(Troupe.at(0).get(Troupe.GUEST).type(), Troupe.at(1).get(Troupe.GUEST).type(), "somebody else comes in between");
    }

    /** It is not one of the castle's games: no rose, no count, no tokens, and the ball is as it was. */
    @Test
    void itPaysNothingAndTheBallIsLeftAlone() {
        Player nell = watches("Nell", true);
        long notes = stage.sees(nell).stream().filter("castle_note"::equals).count();
        stage.tap(nell, AnimalShow.THEATRE);
        stage.run(100);
        stage.tap(nell, RoyalBall.FROG + 1);
        assertEquals(Phase.REST, ball.rules().phase(), "the frog plays for the animals");
        assertTrue(show.on());
        assertEquals(notes - 3, stage.sees(nell).stream().filter("castle_note"::equals).count(), "nothing says 'tap me' over the frogs");
        toTheEnd();
        assertTrue(stage.rewards.isEmpty());
        assertFalse(stage.kit.evening().lit(CastleActivity.BALL));
        assertEquals(0, stage.kit.levels().times(nell.getUniqueId(), CastleActivity.BALL));
        assertTrue(stage.kit.story().waiting().isEmpty());

        stage.tap(nell, RoyalBall.FROG + 1);
        assertEquals(Phase.CALL, ball.rules().phase(), "and then it is its own again");
        stage.run(AnimalShow.REST + 20);
        firstStep(nell);
        stage.run(20);
        assertTrue(stage.sees(nell).contains("castle_theatre_curtain"), "shut while there is a ball");
        stage.tap(nell, AnimalShow.THEATRE);
        assertFalse(show.on());
        assertEquals(1, ball.rules().step(), "nothing is lost of it");
    }

    private void firstStep(Player p) {
        for (int i = 0; i < 400 && ball.rules().step() == 0; i++) {
            if (i % 12 == 0) {
                int t = ball.rules().phase() == Phase.CALL ? ball.rules().start(BallRules.Colour.PINK) : ball.rules().target(BallRules.Colour.PINK);
                stage.where.put(p, ball.tile(t));
            }
            stage.run(1);
        }
        assertEquals(1, ball.rules().step());
    }

    /** Small hands tap a frog in passing, and then the pig: that ball is no game she left. */
    @Test
    void aBallNobodyHasDancedAStepOfGivesWay() {
        Player nell = watches("Nell", true);
        int before = stage.standing.size();
        stage.tap(nell, RoyalBall.FROG + 1);
        assertEquals(Phase.CALL, ball.rules().phase());
        stage.run(40);
        assertFalse(stage.sees(nell).contains("castle_theatre_curtain"));
        stage.tap(nell, AnimalShow.THEATRE);
        assertTrue(show.on());
        assertEquals(Phase.REST, ball.rules().phase());
        assertTrue(stage.kit.story().waiting().isEmpty());
        toTheEnd();
        stage.run(AnimalShow.REST + 20);
        assertEquals(before, stage.standing.size(), "no couple and no shoe is left");
    }

    /** Whoever can't wait taps the theatre while they still go out: it all begins again by itself. */
    @Test
    void onceMore() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.AWAY);
        stage.tap(nell, AnimalShow.THEATRE);
        toTheEnd();
        stage.run(AnimalShow.REST + 2);
        assertEquals(Part.ENTRY, show.part());
        toTheEnd();
        stage.run(AnimalShow.REST + 20);
        assertFalse(show.on(), "once, not for ever");
    }

    /** A client shows an animal three ticks later than it is told: so does the music wait for it. */
    @Test
    void whatIsHeardIsHeardWhenItIsSeen() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        long began = stage.now;
        stage.sounded.clear();
        while (stage.sounded.stream().noneMatch(h -> h.sound().equals(Tune.Voice.BASS.sound()))) {
            stage.run(1);
        }
        assertEquals(AnimalShow.SEEN * 50, stage.now - began);
    }

    /** She leads somebody to the ball and waits inside the door, just where they come in. */
    @Test
    void nobodyWalksThroughLadyThimble() {
        LadyThimble lady = stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.BALL), () -> stage.now));
        Player nell = stage.join("Nell", true);
        for (double z = 84; z > 44.5; z -= 0.5) { // behind her all the way
            stage.walk(nell, 40.5, 16, z);
            stage.run(6);
        }
        stage.walk(nell, 50, 16, 44.5);
        stage.run(200);
        stage.walk(nell, 57.5, 16, 48.4);
        stage.run(40);
        assertTrue(lady.stands().from(ShowDance.door(FakeStage.SITE.spot("waltz"))) < 5, "she is there: " + lady.stands());
        stage.tap(nell, AnimalShow.THEATRE);
        Map<Integer, Integer> near = new HashMap<>();
        while (show.on()) {
            stage.run(1);
            for (int i = 0; i < Troupe.ALL && show.on(); i++) {
                Standing s = dancer(i, 0);
                if (s != null && s.at.from(lady.stands()) < 0.3 + Troupe.at(0).get(i).wide() / 2) {
                    near.merge(i, 1, Integer::sum);
                }
            }
        }
        near.values().removeIf(n -> n < 12); // one may brush past her
        assertEquals(Map.of(), near, "ticks in which somebody walks through her");
    }

    /** With two about as near the front is the first one's: it doesn't turn to and fro. */
    @Test
    void twoWhoWatchFromTwoSidesDontMakeItTurnToAndFro() {
        Player nell = watches("Nell", true);
        Player dad = watches("Dad", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        Spot middle = FakeStage.SITE.spot("waltz");
        int turns = 0;
        float was = Float.NaN;
        for (int t = 0; show.part() == Part.STEP; t++) {
            stage.where.put(nell, middle.plus(0, 0, 6 + Math.sin(t / 30.0) * 0.5));
            stage.where.put(dad, middle.plus(0, 0, -6 - Math.cos(t / 40.0) * 0.5));
            stage.run(1);
            Standing chick = dancer(Troupe.CHICK, 0);
            float side = Math.signum((float) (chick.at.z() - middle.z()));
            turns += !Float.isNaN(was) && side != was ? 1 : 0;
            was = side;
        }
        assertTrue(turns <= 1, turns + " times");
    }

    @Test
    void whoeverIsTappedHasTheNextSolo() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        stage.tap(nell, AnimalShow.DANCER + 4);
        stage.tap(nell, AnimalShow.DANCER + Troupe.CHICK);
        assertEquals(2, stage.sees(nell).stream().filter("castle_star"::equals).count(), "a star over each");
        int waited = 0;
        while (show.part() != Part.SOLO) {
            stage.run(1);
            assertTrue(++waited < 100, "within five seconds");
        }
        assertEquals(4, show.alone());
        stage.run(60);
        Spot middle = FakeStage.SITE.spot("waltz");
        for (int i = 0; i < Troupe.ALL; i++) {
            Standing s = dancer(i, 0);
            if (s != null) {
                assertEquals(i == 4, s.at.from(middle) < 2, i + " at " + s.at);
            }
        }
        while (show.alone() == 4) {
            stage.run(1);
        }
        assertEquals(Troupe.CHICK, show.alone(), "one after the other");
        to(Part.STEP); // and it goes on where it was
        assertFalse(stage.sees(nell).contains("castle_star"));
    }

    @Test
    void aJumpMakesThemAllJump() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        stage.run(14); // between two of their own hops
        Spot at = stage.where.get(nell);
        stage.where.put(nell, at.plus(0, 0.42, 0));
        stage.run(1);
        stage.where.put(nell, at.plus(0, 0.75, 0));
        boolean[] up = new boolean[Troupe.CHICK];
        for (int t = 0; t < 30; t++) {
            stage.run(1);
            for (int i = 0; i < up.length; i++) {
                up[i] |= dancer(i, 0).at.y() > at.y() + 0.45;
            }
        }
        for (int i = 0; i < up.length; i++) {
            assertTrue(up[i], Troupe.at(0).get(i).id());
        }
    }

    @Test
    void theyMakeWay() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        Spot middle = FakeStage.SITE.spot("waltz");
        Map<Integer, Integer> near = new HashMap<>();
        for (int t = 0; show.on(); t++) { // she walks about among them
            stage.where.put(nell, middle.plus(Math.cos(t / 90.0) * 2.4, 0, Math.sin(t / 61.0) * 2.4));
            stage.run(1);
            for (int i = 0; i < Troupe.ALL && show.on(); i++) {
                Standing s = dancer(i, 0);
                if (s != null && s.at.from(stage.where.get(nell)) < 0.45) {
                    near.merge(i, 1, Integer::sum);
                }
            }
        }
        near.values().removeIf(n -> n < 25);
        assertEquals(Map.of(), near, "ticks in which somebody danced right in her");
    }

    /** Whoever walks round them has their faces again soon. */
    @Test
    void theyTurnToWhoeverWatches() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        Spot middle = FakeStage.SITE.spot("waltz");
        for (double[] side : new double[][]{{6.5, 0}, {0, -6.5}, {-6.5, 0}}) {
            stage.where.put(nell, middle.plus(side[0], 0, side[1]));
            stage.run(2 * ShowMusic.STEP.bar() + 50);
            Spot first = dancer(0, 0).at;
            Spot second = dancer(6, 0).at;
            assertTrue(first.from(stage.where.get(nell)) < second.from(stage.where.get(nell)), "the small ones in front, seen from " + side[0] + ", " + side[1]);
        }
    }

    @Test
    void theTheatreGoesStraightOnToTheEnd() {
        Player nell = watches("Nell", true);
        stage.tap(nell, AnimalShow.THEATRE);
        stage.tap(nell, AnimalShow.THEATRE);
        assertEquals(Part.ENTRY, show.part(), "a second tap by mistake changes nothing");
        to(Part.STEP);
        stage.tap(nell, AnimalShow.THEATRE);
        assertEquals(Part.GALOP, show.part());
        stage.run(30);
        assertTrue(dancer(Troupe.GUEST, 0) != null, "with the guest");
        toTheEnd();
    }

    @Test
    void withNobodyThereItIsOverAndNothingIsLeft() {
        Player nell = watches("Nell", false);
        stage.tap(nell, AnimalShow.THEATRE);
        to(Part.STEP);
        stage.walk(nell, 40.5, 16, 60);
        stage.run(AnimalShow.ALONE + 10);
        assertFalse(show.on());
        for (int i = 0; i < Troupe.ALL; i++) {
            assertNull(dancer(i, 0));
        }
        stage.walk(nell, 57.5, 16, 48.4);
        stage.tap(nell, AnimalShow.THEATRE);
        stage.run(200);
        stage.leave(nell);
        assertTrue(stage.standing.isEmpty(), stage.standing.size() + " left");
    }

    /** After a ball there is more to see: the theatre says so. */
    @Test
    void theTheatreCallsWhenABallIsOver() {
        Player nell = watches("Nell", true);
        stage.tap(nell, RoyalBall.FROG + 0);
        for (int i = 0; i < 20000 && ball.rules().phase() != Phase.REST; i++) {
            if (i % 12 == 0 && ball.rules().phase() != Phase.SHOW && ball.rules().phase() != Phase.FINALE) {
                int t = ball.rules().phase() == Phase.CALL ? ball.rules().start(BallRules.Colour.PINK) : ball.rules().target(BallRules.Colour.PINK);
                stage.where.put(nell, ball.tile(t));
            }
            stage.run(1);
        }
        assertEquals(Phase.REST, ball.rules().phase());
        assertEquals(1, stage.rewards.get(nell.getUniqueId()).size());
        assertFalse(stage.sees(nell).contains("castle_theatre_curtain"), "open at once");
        stage.tap(nell, AnimalShow.THEATRE);
        assertTrue(show.on());
    }

    // ---- its music and its steps ------------------------------------------------------------------------------------------------

    @Test
    void everyPieceIsWholeBarsAndEveryNoteCanBePlayed() {
        List<ShowMusic.Piece> all = new ArrayList<>(List.of(ShowMusic.ENTRY, ShowMusic.STEP, ShowMusic.ROUND, ShowMusic.DRUMS, ShowMusic.GALOP, ShowMusic.BOW));
        for (int i = 0; i < 7; i++) {
            all.add(ShowMusic.solo(i));
        }
        for (ShowMusic.Piece p : all) {
            assertEquals(0, p.length() % p.bar(), p.name());
            assertEquals(4 * p.bars(), p.chords().size(), p.name());
            p.ticks().forEach(t -> t.forEach(h -> assertTrue(h.pitch() >= 0.5 && h.pitch() <= 2 && h.volume() > 0 && h.volume() <= 1, p.name() + " " + h)));
        }
    }

    /** The can-can's tune never jumps an octave because an instrument can't go on: each step is as it is written. */
    @Test
    void theCanCanIsWhatItIs() {
        List<Integer> steps = new ArrayList<>();
        double was = 0;
        for (int t = 0; t < ShowMusic.GALOP.length() / 2; t++) {
            for (ShowMusic.Heard h : ShowMusic.GALOP.at(t)) {
                if (h.sound().equals(Tune.Voice.VIBES.sound())) {
                    if (was > 0) {
                        steps.add((int) Math.round(12 * Math.log(h.pitch() / was) / Math.log(2)));
                    }
                    was = h.pitch();
                }
            }
        }
        assertEquals(List.of(2, 3, -1, -2, 5, 0, 0, 2, -5, 1, -3, 0, 0, 3, -1, -2, -2, 12, -1, -2, -2, -2, -1, -2, -2), steps.subList(0, 25));
    }

    @Test
    void everybodyHasAPlaceOfTheirOwn() {
        Spot floor = FakeStage.SITE.spot("waltz").turned(0);
        List<Dancer> all = Troupe.at(0);
        for (Part part : List.of(Part.STEP, Part.SOLO, Part.BOW, Part.DRUMS)) {
            for (int i = 0; i < Troupe.ALL; i++) {
                for (int j = 0; j < i; j++) {
                    if (part == Part.DRUMS && i == Troupe.GUEST) {
                        continue;
                    }
                    double far = ShowDance.goal(i, part, 0, floor, floor, 4).from(ShowDance.goal(j, part, 0, floor, floor, 4));
                    assertTrue(far > (all.get(i).wide() + all.get(j).wide()) / 2 * 0.95, part + ": " + all.get(i).id() + " and " + all.get(j).id() + " " + far);
                }
            }
        }
    }

    /** Wherever whoever watches stands, nobody dances through a wall. */
    @Test
    void theyStayInTheRoomWhicheverWayTheyHaveTheirFront() {
        Spot floor = FakeStage.SITE.spot("waltz").turned(0);
        Set<String> out = new TreeSet<>();
        for (int yaw = 0; yaw < 360; yaw += 15) {
            Spot middle = floor.turned(yaw);
            for (Part part : List.of(Part.STEP, Part.DRUMS, Part.ROUND, Part.SOLO, Part.GALOP, Part.BOW)) {
                int length = part.music == null ? 160 : part.music.length();
                for (int t = 0; t < length; t += 4) {
                    for (int i = 0; i < Troupe.ALL; i++) {
                        Spot s = ShowDance.goal(i, part, t, middle, floor, 2);
                        if (Math.abs(s.x() - floor.x()) > 7.4 || s.z() - floor.z() < -7.6 || s.z() - floor.z() > 10) {
                            out.add(part + " " + yaw + " " + Troupe.at(0).get(i).id());
                        }
                    }
                }
            }
        }
        assertEquals(Set.of(), out);
    }
}
