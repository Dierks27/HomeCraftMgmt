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
                "castle_note", "castle_level_stand", "castle_lily")), rest.toString());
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
        assertEquals(before, stage.standing.size(), "the room as it was: " + stage.sees(lilah));

        stage.tap(lilah, "frog:1");
        on(lilah, BallRules.START);
        stage.run(3);
        assertEquals(3, ball.rules().todo().size(), "from the second on it is the rabbit's");
    }

    @Test
    void theRabbitIsShownWithTheEyeAndThenNothingGlows() {
        Player lilah = atBall("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.NORMAL);
        stage.tap(lilah, "frog:2");
        on(lilah, BallRules.START);
        stage.run(2);
        assertTrue(stage.sees(lilah).contains("castle_eye"));
        List<Integer> shown = new ArrayList<>();
        for (int i = 0; i < 400 && ball.rules().phase() == Phase.SHOW; i++) {
            stage.run(1);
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
        for (int i = 0; i < 12; i++) {
            step(lilah);
        }
        assertEquals(Phase.GOLD, ball.rules().phase());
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
        stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
        begin(1, lilah, dad);
        assertEquals(SkillLevel.EASY, ball.rules().level(), "her first ball, whoever comes with her");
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
    void anEmptyBallroomPutsItAwayAfterAMinute() {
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
    }
}
