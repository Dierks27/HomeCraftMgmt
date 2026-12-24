package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.BallRules.Colour;
import com.dierks.homecraft.games.castle.BallRules.Phase;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.FakeStage.Standing;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole balls in the castle's own ballroom, step by step, on a stage that writes everything down: alone and for two, on every
 * level, with wrong steps, left in the middle; and nothing is ever left standing.
 */
class RoyalBallTest {

    private final FakeStage stage = new FakeStage();
    private final RoyalBall ball = stage.add(new RoyalBall(stage.kit));

    private Player atBall(String name, boolean pack) {
        Player p = stage.join(name, pack);
        stage.where.put(p, FakeStage.SITE.spot("ballroom").plus(-6.5, 0, 3));
        stage.run(20);
        return p;
    }

    private void on(Player p, int tile) {
        stage.where.put(p, ball.tile(tile));
    }

    /** From the frog to the first pattern: they stand where they should begin. */
    private void begin(int frog, Player... who) {
        stage.tap(who[0], RoyalBall.FROG + frog);
        assertEquals(Phase.CALL, ball.rules().phase());
        stage.run(2);
        for (int i = 0; i < who.length; i++) {
            on(who[i], ball.rules().start(Colour.values()[i]));
        }
        stage.run(2);
        assertEquals(Phase.SHOW, ball.rules().phase());
        look();
    }

    /** Until it has been shown. */
    private void look() {
        for (int i = 0; i < 1000 && ball.rules().phase() == Phase.SHOW; i++) {
            stage.run(1);
        }
        assertNotEquals(Phase.SHOW, ball.rules().phase());
    }

    private void step(Player... who) {
        int before = ball.rules().step();
        Phase was = ball.rules().phase();
        List<Integer> to = new ArrayList<>();
        for (Player p : who) {
            to.add(ball.rules().target(ball.rules().colour(p.getUniqueId())));
        }
        for (int i = 0; i < who.length; i++) {
            on(who[i], to.get(i));
        }
        stage.run(1);
        assertTrue(ball.rules().step() == before + 1 || was == Phase.GOLD);
        look();
    }

    @Test
    void aWholeBallAloneOnTheTurtle() {
        Player lilah = atBall("Lilah", true);
        List<String> rest = stage.sees(lilah);
        assertTrue(rest.containsAll(List.of("castle_chandelier", "castle_pipes", "castle_harp", "castle_xylophone",
                "castle_note", "castle_level_stand_easy", "castle_lily")), rest.toString());
        assertFalse(rest.toString().contains("castle_lamp"));
        assertEquals(3, stage.count(Body.class), "three frogs, and no couples yet");
        int before = stage.standing.size();

        stage.tap(lilah, "frog:0");
        assertEquals(7, stage.count(Body.class), "two couples come");
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.contains("castle_tile_pink") && sees.contains("castle_shoes_pink"), sees.toString());
        assertFalse(sees.contains("castle_tile_blue"), "nobody else is there");
        assertFalse(sees.contains("castle_eye"));
        on(lilah, ball.rules().start(Colour.PINK));
        stage.run(3);
        look();
        for (int i = 0; i < BallRules.STEPS; i++) {
            assertTrue(stage.sees(lilah).contains("castle_tile_pink"), "the next one glows");
            step(lilah);
            assertEquals(i + 1, stage.sees(lilah).stream().filter("castle_lamp"::equals).count(), "a lamp for each step");
        }
        assertTrue(stage.sees(lilah).contains("castle_tile_gold"));
        assertFalse(stage.kit.evening().lit(CastleActivity.BALL));
        step(lilah);
        assertEquals(Phase.FINALE, ball.rules().phase());
        assertTrue(stage.kit.evening().lit(CastleActivity.BALL));
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.BALL), "counted before the show is over");
        int waited = 0;
        while (stage.standing.values().stream().noneMatch(s -> s.pose == CastleStage.Pose.BOW)) {
            stage.run(1);
            assertTrue(++waited < 1000, "they bow");
        }
        Spot middle = ball.tile(BallRules.MIDDLE);
        stage.run(6);
        for (Standing s : stage.standing.values()) {
            if (s.body != null && s.body.type() == EntityType.MANNEQUIN) {
                assertEquals(CastleStage.Pose.BOW, s.pose);
                assertEquals(s.at.facing(middle).yaw(), s.at.yaw(), 0.01, "to her");
            }
        }
        stage.run(RoyalBall.BOWING + 80);
        assertEquals(Phase.REST, ball.rules().phase());
        on(lilah, 0);
        stage.where.put(lilah, FakeStage.SITE.spot("ballroom").plus(-6.5, 0, 3));
        stage.run(30);
        stage.run(CastleEvening.ROSES);
        assertEquals(before + FakeStage.FLOWER, stage.standing.size(), "the room as it was: " + stage.sees(lilah));

        stage.tap(lilah, "frog:1");
        on(lilah, BallRules.START);
        stage.run(3);
        assertEquals(SkillLevel.EASY, ball.rules().level(), "nobody is moved up behind their back");
        assertEquals(1, stage.sees(lilah).stream().filter("castle_level_normal"::equals).count(), "only on its stand");
        assertEquals(3, stage.sees(lilah).stream().filter("castle_level_easy"::equals).count(),
                "and beside the frog, and under its rose in the hall");
    }

    @Test
    void theRabbitIsShownWithTheEyeAndThenNothingGlows() {
        Player lilah = atBall("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        stage.tap(lilah, "frog:2");
        on(lilah, BallRules.START);
        stage.run(2);
        for (int i = 0; i < 60 && !stage.sees(lilah).contains("castle_eye"); i++) {
            stage.run(1);
        }
        assertTrue(stage.sees(lilah).contains("castle_eye"));
        assertFalse(stage.sees(lilah).contains("castle_shoes_pink"), "nothing says 'step' while something says 'look'");
        List<Integer> shown = new ArrayList<>();
        for (int i = 0; i < 400 && ball.rules().phase() == Phase.SHOW; i++) {
            stage.run(1);
            assertFalse(ball.rules().phase() == Phase.SHOW && stage.sees(lilah).contains("castle_shoes_pink"));
            for (Standing s : stage.standing.values()) {
                if (s.thing instanceof CastleStage.Shown d && "hcm:castle_tile_pink".equals(d.model())
                        && s.seenBy.contains(lilah)) {
                    int t = ball.tileAt(s.at);
                    if (shown.isEmpty() || shown.get(shown.size() - 1) != t) {
                        shown.add(t);
                    }
                }
            }
        }
        List<Integer> want = new ArrayList<>();
        for (int s : ball.rules().todo()) {
            want.add(ball.rules().tile(s, Colour.PINK));
        }
        if (shown.get(0) == BallRules.START && shown.size() == 4) {
            shown.remove(0); // where she began still shone
        }
        assertEquals(want, shown, "what is shown is what is to be danced");
        List<String> sees = stage.sees(lilah);
        assertFalse(sees.contains("castle_eye") || sees.contains("castle_tile_pink"), "now it is hers to know: " + sees);
        assertTrue(sees.contains("castle_shoes_pink"), "the shoes over the frog say so");
        assertTrue(sees.contains("castle_again"), "and beside them that the frog would show it again");
        for (int i = 0; i < 12; i++) {
            step(lilah);
        }
        assertEquals(Phase.GOLD, ball.rules().phase());
    }

    /** What he saw: it was shown, it was gone, and she stood there. Now it comes back by itself, and then the next tile waits for her. */
    @Test
    void whoeverStandsThereAfterTheRabbitsLightsIsShownThemAgainAndThenTheWay() {
        for (int frog = 0; frog < 3; frog++) {
            RoyalBallTest t = new RoyalBallTest();
            Player lilah = t.atBall("Lilah", true);
            t.stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
            t.begin(frog, lilah);
            t.stage.walk(lilah, 53, 16, 46.6); // she stepped off, and stands beside the floor
            int shows = 0;
            int ticks = 0;
            boolean was = false;
            while (!t.ball.rules().glows()) {
                t.stage.run(1);
                boolean now = t.ball.rules().phase() == Phase.SHOW;
                shows += now && !was ? 1 : 0;
                was = now;
                assertTrue(++ticks < 20 * 40, "something to follow after " + ticks / 20 + " s");
            }
            t.stage.run(20);
            assertEquals(2, shows);
            assertEquals(t.ball.rules().target(Colour.PINK), t.lit(lilah), "and it waits");
            assertFalse(t.stage.sees(lilah).contains("castle_again"), "there is nothing to ask for any more");
            assertEquals(SkillLevel.NORMAL, t.ball.rules().level());
        }
    }

    @Test
    void aWrongTileBoopsAndItIsShownAgain() {
        Player lilah = atBall("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        begin(1, lilah);
        step(lilah);
        int right = ball.rules().target(Colour.PINK);
        int wrong = java.util.stream.IntStream.range(0, 9).filter(t -> t != right && t != ball.tileAt(stage.where(lilah)))
                .findFirst().orElseThrow();
        stage.heard.clear();
        on(lilah, wrong);
        stage.run(BallRules.SETTLE + 3);
        assertTrue(stage.sees(lilah).contains("castle_tile_grey"));
        assertTrue(stage.sounds().contains("block.note_block.bass"));
        assertEquals(1, stage.sees(lilah).stream().filter("castle_lamp"::equals).count(), "nothing is lost");
        look();
        assertEquals(right, ball.rules().target(Colour.PINK));
        step(lilah);
        assertEquals(2, ball.rules().step());
        stage.tap(lilah, "frog:1"); // show me again
        assertEquals(Phase.SHOW, ball.rules().phase());
        stage.tap(lilah, "frog:0"); // another tune: after this one
        assertEquals(2, ball.rules().step());
    }

    /** The tile that glows pink for her, by her own eyes, or -1. */
    private int lit(Player p) {
        for (Standing s : stage.standing.values()) {
            if (s.thing instanceof CastleStage.Shown d && "hcm:castle_tile_pink".equals(d.model()) && s.seenBy.contains(p)) {
                return ball.tileAt(s.at);
            }
        }
        return -1;
    }

    private Spot thing(String art) {
        for (Standing s : stage.standing.values()) {
            if (s.thing instanceof CastleStage.Shown d && ("hcm:" + art).equals(d.model())) {
                return s.at;
            }
        }
        return null;
    }

    /** She has only learned one thing on the turtle: where it is pink, there she goes. It must bring her to the end. */
    @Test
    void whoeverOnlyEverFollowsTheLightsComesToTheEnd() {
        for (int frog = 0; frog < 3; frog++) {
            for (SkillLevel level : SkillLevel.values()) {
                for (int seed = 0; seed < 4; seed++) {
                    RoyalBallTest t = new RoyalBallTest();
                    Player lilah = t.atBall("Lilah", true);
                    t.stage.kit.random().setSeed(seed);
                    t.stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, level);
                    t.stage.tap(lilah, "frog:" + frog);
                    int ticks = 0;
                    int since = 0;
                    int first = -1;
                    int last = -1;
                    while (t.ball.rules().phase() != Phase.GOLD) {
                        int tile = t.lit(lilah);
                        since = tile == last ? since + 1 : 0;
                        last = tile;
                        if (tile >= 0 && since == 14) { // she sees it, and goes
                            t.on(lilah, tile);
                        }
                        t.stage.run(1);
                        first = first < 0 && t.ball.rules().step() > 0 ? ticks : first;
                        assertTrue(++ticks < 20 * (level == SkillLevel.HARD ? 420 : 240), "frog " + frog + " " + level + ": " + t.ball.rules().step());
                    }
                    assertTrue(level == SkillLevel.HARD || first < 20 * 40, "the first lamp comes after " + first / 20 + " s");
                }
            }
        }
    }

    /** From the last step of a group to the next pattern: a breath, and never an eye with nothing to look at. */
    @Test
    void theNextPatternComesSoonHoweverQuicklySheDances() {
        for (int frog = 0; frog < 3; frog++) {
            for (SkillLevel level : List.of(SkillLevel.NORMAL, SkillLevel.HARD)) {
                RoyalBallTest t = new RoyalBallTest();
                Player lilah = t.atBall("Lilah", true);
                t.stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, level);
                t.begin(frog, lilah);
                int bar = Tune.ALL.get(frog).bar();
                while (t.ball.rules().phase() == Phase.DANCE) {
                    t.stage.run(12);
                    t.on(lilah, t.ball.rules().target(Colour.PINK));
                    t.stage.run(1);
                    int eye = 0;
                    int waits = 0;
                    while (t.ball.rules().phase() == Phase.SHOW && t.lit(lilah) != t.ball.rules().target(Colour.PINK)) {
                        t.stage.run(1);
                        waits++;
                        eye += t.stage.sees(lilah).contains("castle_eye") ? 1 : 0;
                    }
                    assertTrue(eye <= bar + 1, "the eye waits " + eye);
                    assertTrue(waits <= 2 * bar + 12, "she waits " + waits);
                    t.look();
                }
                assertEquals(Phase.GOLD, t.ball.rules().phase());
                t.on(lilah, BallRules.MIDDLE);
                int bow = 0;
                while (!t.ball.band().done()) {
                    t.stage.run(1);
                    bow++;
                }
                assertTrue(bow <= (BallBand.ENCORE + 1) * 2 * bar + 1, "the bow comes after " + bow / 20.0 + " s");
            }
        }
    }

    /** She looks about, or hasn't seen where to go: the room never looks broken, and the shoes come for her again. */
    @Test
    void whileNobodyStepsTheRoomGoesOnAskingHer() {
        for (int frog = 0; frog < 3; frog++) {
            for (int moment = 0; moment < 3; moment++) { // before she begins, in the dance, at the gold
                RoyalBallTest t = new RoyalBallTest();
                Player lilah = t.atBall("Lilah", true);
                if (moment == 0) {
                    t.stage.tap(lilah, "frog:" + frog);
                } else {
                    t.begin(frog, lilah);
                    for (int i = 0; i < (moment == 1 ? 1 : 12); i++) {
                        t.step(lilah);
                    }
                }
                t.stage.run(1200);
                for (int minute = 0; minute < 3; minute++) {
                    int still = 0;
                    int hops = 0;
                    Spot shoes = null;
                    Spot dancer = null;
                    boolean way = false;
                    t.stage.heard.clear();
                    for (int i = 0; i < 1200; i++) {
                        t.stage.run(1);
                        Spot now = t.stage.standing.values().stream().filter(s -> s.body != null
                                && s.body.type() == EntityType.MANNEQUIN).findFirst().orElseThrow().at;
                        still += now.equals(dancer) ? 1 : 0;
                        dancer = now;
                        Spot at = t.shoes();
                        boolean moved = shoes != null && shoes.from(at) > 0.01;
                        hops += moved && !way ? 1 : 0;
                        way = moved;
                        shoes = at;
                    }
                    assertTrue(still < 5, "nobody stands like a statue: " + still);
                    assertTrue(hops >= 5, "the shoes come again: " + hops);
                    assertTrue(t.stage.heard.stream().filter(h -> h.what().startsWith("block.note_block")).count() > 30);
                }
            }
        }
    }

    @Test
    void theShoesHopFromTheFrogToWhereItBegins() {
        Player lilah = atBall("Lilah", true);
        stage.where.put(lilah, FakeStage.SITE.spot("waltz").plus(0, 0, -6.5));
        stage.tap(lilah, "frog:1");
        for (int round = 0; round < 3; round++) {
            Spot to = ball.tile(BallRules.START);
            double far = Double.MAX_VALUE;
            double most = 0;
            boolean beside = false;
            for (int i = 0; i < 100; i++) {
                Spot at = shoes();
                beside |= at.from(stage.where(lilah)) < 3.5; // she looks at the frog: there they begin
                assertTrue(at.from(to) <= far + 1e-6, "always nearer");
                most = Math.max(most, far == Double.MAX_VALUE ? 0 : far - at.from(to));
                far = at.from(to);
                stage.run(1);
            }
            assertTrue(beside && far < 0.01 && most < 0.4, beside + " " + far + " " + most);
            double bars = ball.band().bars();
            stage.tap(lilah, "frog:1"); // again, please
            assertEquals(Phase.CALL, ball.rules().phase());
            assertTrue(ball.band().bars() > bars, "and nothing else begins anew");
            assertTrue(shoes().from(to) > 5);
        }
    }

    /** The pink shoes on the floor (the ones over the frog turn to whoever looks). */
    private Spot shoes() {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && "hcm:castle_shoes_pink".equals(d.model()) && d.turn() == CastleStage.Turn.FIXED).findFirst().orElseThrow().at;
    }

    @Test
    void onTheTurtleTheShoesGoAheadOfHer() {
        Player lilah = atBall("Lilah", true);
        begin(0, lilah);
        for (int i = 0; i < 12; i++) {
            stage.run(80);
            int next = ball.rules().target(Colour.PINK);
            assertTrue(shoes().from(ball.tile(next)) < 0.01, "there they stand");
            on(lilah, next);
            stage.run(1);
            Spot from = stage.where(lilah);
            for (int k = 0; k < 200 && ball.rules().phase() == Phase.SHOW; k++) {
                stage.run(1);
            }
            assertTrue(shoes().from(from) < 0.6 , "they start at her feet");
        }
        assertEquals(Phase.GOLD, ball.rules().phase());
        stage.run(80);
        assertTrue(shoes().from(ball.tile(BallRules.MIDDLE)) < 0.01, "and stand on the gold as well");
        assertTrue(stage.sees(lilah).stream().filter("castle_shoes_pink"::equals).count() == 2, "and over the frog");
        on(lilah, BallRules.MIDDLE);
        stage.run(2);
        assertFalse(stage.sees(lilah).contains("castle_shoes_pink"));
        assertTrue(stage.sees(lilah).contains("castle_note"));
    }

    @Test
    void forTwoBothPairsStandOnTheGold() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", false);
        begin(2, lilah, dad);
        for (int i = 0; i < 12; i++) {
            step(lilah, dad);
        }
        stage.run(80);
        assertTrue(stage.sees(lilah).contains("castle_shoes_blue"));
        Spot blue = thing("castle_shoes_blue");
        assertTrue(blue.from(shoes()) > 1.2 && blue.from(ball.tile(4)) < 1);
        on(dad, 4);
        stage.run(3);
        assertFalse(stage.sees(lilah).contains("castle_shoes_blue"), "he is there");
        assertEquals(Phase.GOLD, ball.rules().phase());
        assertTrue(shoes().from(ball.tile(4)) < 1, "hers still stand there");
    }

    /** While it is shown her steps don't count, but the floor feels them. */
    @Test
    void theFloorAnswersHerWhileThePatternIsShown() {
        Player lilah = atBall("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        stage.tap(lilah, "frog:0");
        on(lilah, BallRules.START);
        stage.run(20);
        assertEquals(Phase.SHOW, ball.rules().phase());
        for (int tile : new int[]{4, 1, 0, 3}) {
            stage.heard.clear();
            on(lilah, tile);
            stage.run(1);
            assertTrue(stage.sounds().contains("block.note_block.iron_xylophone"));
            assertEquals(ball.tile(tile).from(thing("castle_tile_white")), 0, 1e-6);
        }
        assertEquals(0, ball.rules().step());
    }

    /** On the fox she has seen only her half; when he goes she has to see it all, and dances what she has seen. */
    @Test
    void whenDadGoesSheIsShownWhatOnlyHeSaw() {
        for (int seed = 0; seed < 12; seed++) {
            RoyalBallTest t = new RoyalBallTest();
            Player lilah = t.atBall("Lilah", true);
            Player dad = t.atBall("Dad", true);
            t.stage.kit.random().setSeed(seed);
            for (Player p : List.of(lilah, dad)) {
                t.stage.kit.levels().choose(p.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
            }
            t.stage.tap(lilah, "frog:" + seed % 3);
            t.stage.run(2);
            t.on(lilah, 7);
            t.on(dad, 1);
            List<Integer> seen = new ArrayList<>(); // the pink tiles, one after the other, by her own eyes
            for (int i = 0; i < 30 + 25 * (seed / 2) || seed % 2 == 1 && t.ball.rules().phase() == Phase.SHOW; i++) {
                t.watch(lilah, seen);
            }
            t.stage.leave(dad); // while it is shown, or when it is her turn
            for (int turn = 0; turn < 5; ) { // until it is her turn, and stays so
                t.watch(lilah, seen);
                turn = t.ball.rules().phase() == Phase.SHOW ? 0 : turn + 1;
            }
            for (int tile : seen.subList(seen.size() - 5, seen.size())) {
                t.on(lilah, tile);
                t.stage.run(1);
            }
            assertEquals(5, t.ball.rules().step(), "seed " + seed + ": by what she saw, " + seen);
        }
    }

    private void watch(Player p, List<Integer> seen) {
        int lit = lit(p);
        if (lit >= 0 && (seen.isEmpty() || seen.get(seen.size() - 1) != lit)) {
            seen.add(lit);
        }
        stage.run(1);
    }

    @Test
    void dadIsNotWaitedForAndStillComesIn() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", true);
        for (Player p : List.of(lilah, dad)) {
            stage.kit.levels().choose(p.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        }
        stage.tap(lilah, "frog:0");
        stage.run(2);
        on(lilah, BallRules.START);
        stage.run(BallRules.CALLING + 2);
        assertEquals(Phase.SHOW, ball.rules().phase(), "two seconds and a half");
        assertTrue(stage.sees(dad).contains("castle_shoes_blue"), "his place is still open to him");
        assertFalse(stage.sees(lilah).contains("castle_tile_blue"), "and she only sees what is hers");
        look();
        on(dad, ball.rules().start(Colour.BLUE));
        stage.run(BallRules.JOIN);
        assertTrue(ball.rules().two());
        look();
        for (int i = 0; i < 13; i++) {
            step(lilah, dad);
        }
        assertEquals(Phase.FINALE, ball.rules().phase());
    }

    /** She walks across the floor in little pushes; only where she stops is it a step. */
    @Test
    void walkingInLittlePushesIsNoWrongStep() {
        Player lilah = atBall("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        begin(0, lilah);
        int right = ball.rules().target(Colour.PINK);
        int wrong = right == 0 || right == 1 ? 3 : 0;
        stage.where.put(lilah, ball.tile(wrong).plus(-1.2, 0, 0));
        for (int i = 0; i < 6; i++) {
            stage.run(8); // a stop
            for (int k = 0; k < 2; k++) {
                stage.where.put(lilah, stage.where(lilah).plus(0.2, 0, 0));
                stage.run(1);
            }
        }
        assertEquals(Phase.DANCE, ball.rules().phase());
        assertFalse(stage.sees(lilah).contains("castle_tile_grey"));
        stage.run(BallRules.SETTLE + 2);
        assertTrue(stage.sees(lilah).contains("castle_tile_grey"), "now she stands there");
    }

    /** Whatever she taps in the ballroom says something, whatever goes on. */
    @Test
    void everyTapIsAnswered() {
        java.util.Set<Phase> seen = java.util.EnumSet.noneOf(Phase.class);
        for (int seed = 0; seed < 6; seed++) {
            RoyalBallTest t = new RoyalBallTest();
            Random r = new Random(seed);
            Player lilah = t.atBall("Lilah", seed % 2 == 0);
            t.stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.values()[seed % 3]);
            for (int i = 0; i < 900; i++) {
                Phase phase = t.ball.rules().phase();
                List<String> keys = new ArrayList<>(List.of("frog:0", "frog:1", "frog:2", "level.ball:1"));
                if (phase != Phase.REST) {
                    assertEquals(4, t.stage.standing.values().stream().filter(s -> s.body != null
                            && s.body.type() == EntityType.MANNEQUIN).count());
                    for (int d = 0; d < 4; d++) {
                        keys.add("dancer:" + d);
                    }
                    keys.add("floor");
                    keys.add("floor");
                }
                if (r.nextInt(4) == 0 && phase != Phase.REST) { // and now and then she dances on
                    int tile = phase == Phase.CALL ? BallRules.START : t.ball.rules().target(Colour.PINK);
                    if (tile >= 0) {
                        t.on(lilah, tile);
                    }
                }
                t.stage.run(10);
                phase = t.ball.rules().phase();
                String key = keys.get(r.nextInt(keys.size()));
                if (phase == Phase.REST && (key.startsWith("dancer") || key.equals("floor"))) {
                    continue; // they have just gone
                }
                t.stage.now += 600;
                t.stage.heard.clear();
                t.stage.taps.press(lilah, key, t.stage.where(lilah), null, t.stage.now);
                assertFalse(t.stage.heard.isEmpty(), "silence at " + key + " while " + phase);
                seen.add(phase);
            }
        }
        assertEquals(6, seen.size(), "every phase was tried: " + seen);
    }

    /** Boxes to tap: the harp is the harp's frog, a lady is herself, the floor lies under everything. */
    @Test
    void thereIsSomethingToTapOverAllThatLooksLikeIt() {
        Player lilah = atBall("Lilah", true);
        assertEquals(9, stage.count(CastleStage.TapBox.class), "three frogs, three instruments, three levels");
        for (String art : List.of("castle_pipes", "castle_harp", "castle_xylophone")) {
            Spot at = thing(art);
            assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.TapBox b
                    && s.at.from(at) < b.width() / 2 && b.width() < 1.2), art);
        }
        stage.tap(lilah, "frog:0");
        assertEquals(14, stage.count(CastleStage.TapBox.class), "and four dancers and the floor");
        for (Standing s : stage.standing.values()) {
            if (s.thing instanceof CastleStage.TapBox b && b.width() == 9) {
                assertEquals(0, s.at.from(ball.tile(4)), 1e-6);
                assertTrue(b.height() < 0.5);
            }
        }
    }

    @Test
    void aTapOnTheFloorBringsTheShoes() {
        Player lilah = atBall("Lilah", true);
        begin(0, lilah);
        stage.run(100);
        Spot to = ball.tile(ball.rules().target(Colour.PINK));
        assertTrue(shoes().from(to) < 0.01);
        stage.tap(lilah, "floor");
        assertTrue(shoes().from(stage.where(lilah)) < 0.7, "from her feet");
        stage.run(60);
        assertTrue(shoes().from(to) < 0.01);
    }

    @Test
    void theFrogsDoNotCroakAllEvening() {
        Player dad = atBall("Dad", true);
        stage.run(200);
        stage.heard.clear();
        stage.run(20 * 120);
        long croaks = stage.heard.stream().filter(h -> h.what().equals("entity.frog.ambient")).count();
        assertTrue(croaks >= 3 && croaks <= 12, "" + croaks);
        assertTrue(stage.sees(dad).contains("castle_note"));
        stage.heard.clear();
        atBall("Lilah", true);
        stage.run(20 * 7);
        assertTrue(stage.heard.stream().filter(h -> h.what().equals("entity.frog.ambient")).count() >= 3,
                "each says hello to somebody new");
    }

    @Test
    void inTheFinaleTheFloorChangesWithTheMusic() {
        for (int late = 0; late < 9; late++) {
            RoyalBallTest t = new RoyalBallTest();
            Player lilah = t.atBall("Lilah", true);
            t.begin(late % 3, lilah);
            for (int i = 0; i < 12; i++) {
                t.step(lilah);
            }
            t.stage.run(17 + late);
            t.on(lilah, BallRules.MIDDLE);
            t.stage.run(1);
            String was = "";
            int changes = 0;
            while (!t.ball.band().done()) {
                t.stage.run(1);
                if (t.ball.band().done()) {
                    break;
                }
                List<String> now = new ArrayList<>();
                for (Standing s : t.stage.standing.values()) {
                    if (s.thing instanceof CastleStage.Shown d && d.model() != null && d.model().startsWith("hcm:castle_tile_")
                            && t.ball.tileAt(s.at) != 4) {
                        now.add(t.ball.tileAt(s.at) + d.model());
                    }
                }
                now.removeIf(x -> x.contains("white")); // her own foot's might come and go
                now.sort(null);
                if (!now.toString().equals(was)) {
                    changes++;
                    assertTrue(t.ball.band().onBeat() || changes < 4, "beside the beat");
                }
                was = now.toString();
            }
            assertTrue(changes >= 20, "" + changes);
        }
    }

    @Test
    void everyTapOnAFrogIsAnswered() {
        Player lilah = atBall("Lilah", false);
        for (int round = 0; round < 3; round++) {
            for (int f = 0; f < 3; f++) {
                stage.run(200);
                stage.heard.clear();
                stage.tap(lilah, "frog:" + f);
                assertTrue(stage.sounds().contains("entity.frog.ambient"));
            }
            on(lilah, BallRules.START);
        }
    }

    @Test
    void forTwoSheIsPinkAndHeIsBlueAndTheyBow() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", false);
        stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
        begin(1, lilah, dad);
        assertEquals(SkillLevel.EASY, ball.rules().level(), "her first ball, whoever comes with her");
        assertTrue(stage.sees(lilah).contains("castle_level_easy"));
        assertEquals(Colour.BLUE, ball.rules().colour(dad.getUniqueId()));
        List<String> hers = stage.sees(lilah);
        assertTrue(hers.containsAll(List.of("castle_tile_pink", "castle_tile_blue", "castle_shoes_pink", "castle_shoes_blue")),
                hers.toString());
        List<String> his = stage.sees(dad);
        assertTrue(his.containsAll(List.of("PINK_STAINED_GLASS", "LIGHT_BLUE_STAINED_GLASS", "GOLDEN_BOOTS", "DIAMOND_BOOTS")),
                his.toString());
        on(dad, ball.rules().target(Colour.BLUE));
        stage.run(30);
        assertEquals(0, ball.rules().step(), "he waits for her");
        assertTrue(stage.sees(lilah).contains("castle_tile_blue"), "and his tile stays lit");
        assertFalse(stage.sees(lilah).contains("castle_shoes_blue"));
        for (int i = 0; i < 13; i++) {
            step(lilah, dad);
        }
        assertEquals(Phase.FINALE, ball.rules().phase());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.BALL));
        assertEquals(1, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.BALL));
    }

    /** What somebody taps is what is danced, whoever else is there; and gentler at once when it was theirs. */
    @Test
    void theChosenLevelIsDanced() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", true);
        stage.choose(dad, "level.ball:2");
        stage.tap(lilah, "frog:0");
        assertEquals(SkillLevel.HARD, ball.rules().level(), "though she has never danced");
        stage.run(20);
        assertEquals(2, stage.sees(lilah).stream().filter("castle_level_hard"::equals).count(), "she sees it as well");
        stage.choose(dad, "level.ball:1");
        stage.tap(dad, "frog:0"); // nobody has begun: once more, as it is chosen now
        assertEquals(SkillLevel.NORMAL, ball.rules().level());
        on(lilah, BallRules.START);
        stage.run(3);
        stage.choose(lilah, "level.ball:0");
        stage.run(20);
        assertEquals(SkillLevel.NORMAL, ball.rules().level(), "it is his ball: hers is the next");
        stage.choose(dad, "level.ball:0");
        stage.run(20);
        assertEquals(SkillLevel.EASY, ball.rules().level());
    }

    /** The fox's three bells hang over the frog that plays; a tap on it costs one, a small hand's none. */
    @Test
    void theBellsOverTheFrog() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", true);
        stage.choose(dad, "level.ball:2");
        stage.tap(dad, "frog:0");
        stage.run(20);
        assertEquals(3, bright("castle_bell"));
        on(lilah, 7);
        on(dad, 1);
        stage.run(3);
        look();
        assertEquals(Phase.DANCE, ball.rules().phase());
        stage.tap(lilah, "frog:0");
        assertEquals(3, ball.rules().bells(), "she only likes the frog");
        assertEquals(Phase.DANCE, ball.rules().phase());
        for (int i = 2; i >= 0; i--) {
            stage.tap(dad, "frog:0");
            assertEquals(i, bright("castle_bell"));
            look();
            stage.run(12);
        }
        stage.heard.clear();
        stage.tap(dad, "frog:0");
        assertEquals(Phase.DANCE, ball.rules().phase());
        assertTrue(stage.sounds().contains("block.note_block.basedrum"), "a dull tock");
        // the next mistake makes it the rabbit's, for everybody to see; and that is what is finished
        int wrong = 0;
        while (wrong == ball.rules().target(Colour.BLUE) || wrong == 1) {
            wrong++;
        }
        on(dad, wrong);
        stage.run(BallRules.SETTLE + 3);
        assertEquals(SkillLevel.NORMAL, ball.rules().level());
        assertTrue(stage.sees(lilah).contains("castle_level_normal"));
        assertEquals(0, stage.sees(lilah).stream().filter("castle_bell"::equals).count());
        for (int i = 0; i < 13 && ball.rules().phase() != Phase.FINALE; i++) {
            step(lilah, dad);
        }
        assertEquals(java.util.Set.of(SkillLevel.NORMAL), stage.kit.evening().beaten(CastleActivity.BALL));
        assertEquals(null, stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.BALL), "the fox isn't his yet, nor is the rabbit");
    }

    /** What somebody taps when all twelve lamps are lit is for the next ball. */
    @Test
    void danced() {
        Player lilah = atBall("Lilah", true);
        stage.choose(lilah, "level.ball:1");
        begin(0, lilah);
        for (int i = 0; i < 12; i++) {
            step(lilah);
        }
        assertEquals(Phase.GOLD, ball.rules().phase());
        stage.choose(lilah, "level.ball:0");
        stage.run(30);
        step(lilah);
        assertEquals(Phase.FINALE, ball.rules().phase());
        assertEquals(java.util.Set.of(SkillLevel.NORMAL), stage.kit.evening().beaten(CastleActivity.BALL));
        assertEquals(SkillLevel.NORMAL, stage.kit.levels().usual(lilah.getUniqueId(), CastleActivity.BALL));
    }

    private long bright(String art) {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && ("hcm:" + art).equals(d.model()) && d.light() == 15).count();
    }

    @Test
    void onTheFoxEachSeesHalfOfIt() {
        Player lilah = atBall("Lilah", true);
        Player dad = atBall("Dad", true);
        for (Player p : List.of(lilah, dad)) {
            stage.kit.levels().choose(p.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
        }
        stage.tap(lilah, "frog:0");
        stage.run(2);
        on(lilah, 7);
        on(dad, 1);
        stage.run(30);
        int both = 0;
        int one = 0;
        for (int i = 0; i < 400 && ball.rules().phase() == Phase.SHOW; i++) {
            stage.run(1);
            boolean she = stage.sees(lilah).contains("castle_tile_pink");
            boolean he = stage.sees(dad).contains("castle_tile_pink");
            both += she && he ? 1 : 0;
            one += she != he ? 1 : 0;
        }
        assertEquals(0, both);
        assertTrue(one > 40, "" + one);
        for (int i = 0; i < 13; i++) {
            step(lilah, dad);
        }
        assertEquals(Phase.FINALE, ball.rules().phase());
    }

    @Test
    void theCouplesTurnFaceToFaceRoundTheFloorAndClearOfEverything() {
        Spot middle = FakeStage.SITE.spot("waltz");
        Spot lady = FakeStage.SITE.ways().get(2).get(1);
        for (int couple = 0; couple < 4; couple += 2) {
            double round = 0;
            double turned = 0;
            Spot last = null;
            Spot lastMiddle = null;
            for (int tick = 0; tick <= 22 * 24; tick++) {
                double bars = tick / 24.0;
                Spot a = ball.waltz(couple, bars);
                Spot b = ball.waltz(couple + 1, bars);
                assertEquals(0.86, a.from(b), 1e-6, "always so far apart");
                assertEquals(a.facing(b).yaw(), a.yaw(), 0.01, "each looks at the other");
                assertEquals(b.facing(a).yaw(), b.yaw(), 0.01);
                for (Spot s : List.of(a, b)) {
                    assertTrue(s.from(lady) > 0.6, "clear of the hostess: " + s.from(lady));
                    assertTrue(FakeStage.SITE.mayStand(s.x(), s.y(), s.z()));
                    double z = s.z() - FakeStage.SITE.box().minZ();
                    double x = s.x() - FakeStage.SITE.box().minX();
                    assertTrue(z > 32.3 && z < 51 && x > 50 && x < 65, "clear of the stage and the walls: " + x + ", " + z);
                }
                Spot m = a.plus((b.x() - a.x()) / 2, 0, (b.z() - a.z()) / 2);
                if (last != null) {
                    turned += Math.IEEEremainder(a.yaw() - last.yaw(), 360);
                    round += Math.IEEEremainder(middle.facing(m).yaw() - middle.facing(lastMiddle).yaw(), 360);
                    assertTrue(a.from(last) < 0.35, "no jump");
                }
                last = a;
                lastMiddle = m;
            }
            assertEquals(-360, round, 1, "once round, against the sun");
            assertEquals(11 * 360, turned, 1, "and eleven times about themselves with it");
        }
    }

    @Test
    void theFloorSoundsUnderWhoeverPlaysOnItWithNoBallOn() {
        Player lilah = atBall("Lilah", true);
        stage.heard.clear();
        on(lilah, 0);
        stage.run(1);
        assertTrue(stage.sounds().contains("block.note_block.iron_xylophone"));
        assertTrue(stage.sees(lilah).contains("castle_tile_white"));
        stage.where.put(lilah, FakeStage.SITE.spot("hall"));
        stage.run(1);
        assertFalse(stage.sees(lilah).contains("castle_tile_white"));
    }

    @Test
    void theMusicIsLoudInTheRoomAndSoftOutside() {
        Player lilah = atBall("Lilah", true);
        begin(0, lilah);
        stage.where.put(lilah, FakeStage.SITE.arrival(0));
        stage.heard.clear();
        stage.run(200);
        assertTrue(stage.heard.stream().noneMatch(h -> h.what().startsWith("block.note_block")), "nothing out on the plaza");
        stage.where.put(lilah, FakeStage.SITE.spot("hall"));
        stage.run(60);
        assertTrue(stage.heard.stream().anyMatch(h -> h.what().startsWith("block.note_block")), "something in the hall");
    }

    @Test
    void leavingAtAnyMomentLeavesNothing() {
        for (int at = 0; at < 14; at++) {
            for (int how = 0; how < 3; how++) {
                RoyalBallTest t = new RoyalBallTest(); // each on a stage of its own
                FakeStage s = t.stage;
                s.kit.random().setSeed(at);
                RoyalBall b = t.ball;
                Player lilah = t.atBall("Lilah", true);
                Player dad = t.atBall("Dad", false);
                s.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.values()[how]);
                s.kit.levels().choose(dad.getUniqueId(), CastleActivity.BALL, SkillLevel.values()[how]);
                t.begin(at % 3, lilah, dad);
                for (int i = 0; i < at; i++) {
                    t.step(lilah, dad);
                }
                s.run(new Random(at * 3L + how).nextInt(260));
                if (how == 2) {
                    s.castleStops();
                    assertTrue(s.standing.isEmpty());
                    continue;
                }
                s.leave(at % 2 == 0 ? dad : lilah);
                Player stays = at % 2 == 0 ? lilah : dad;
                for (int i = 0; i < 20 && b.rules().phase() != Phase.FINALE && b.rules().phase() != Phase.REST; i++) {
                    t.look();
                    if (b.rules().phase() == Phase.DANCE || b.rules().phase() == Phase.GOLD) {
                        t.step(stays);
                    }
                }
                assertTrue(b.rules().phase() == Phase.FINALE || b.rules().phase() == Phase.REST);
                s.leave(stays);
                assertTrue(s.standing.isEmpty());
                assertEquals(Phase.REST, b.rules().phase());
                assertNull(b.rules().dancer(Colour.PINK));
            }
        }
    }

    @Test
    void anEmptyBallroomPutsItAwayAfterAWhile() {
        Player lilah = atBall("Lilah", true);
        int before = stage.standing.size();
        begin(2, lilah);
        step(lilah);
        stage.where.put(lilah, FakeStage.SITE.spot("tea_room"));
        stage.run(BallRules.EMPTY - 20);
        assertEquals(7, stage.count(Body.class));
        stage.run(120);
        assertEquals(3, stage.count(Body.class));
        assertEquals(before, stage.standing.size());
        assertEquals(1, ball.rules().step(), "but it isn't forgotten");
    }

    @Test
    void otherCouplesComeAtEveryBallAlsoWithOneBallAVisit() {
        List<String> ladies = new java.util.ArrayList<>();
        for (int visit = 0; visit < 4; visit++) {
            Player p = atBall("Guest" + visit, true);
            stage.tap(p, "frog:0");
            ladies.add(stage.standing.values().stream().filter(s -> s.body != null)
                    .anyMatch(s -> s.body.outfit().contains("dress_pink")) ? "pink" : "rainbow");
            stage.leave(p);
        }
        assertEquals(List.of("pink", "rainbow", "pink", "rainbow"), ladies, "her own pink dress first");
    }
}
