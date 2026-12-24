package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a father saw when he watched his four-year-old play alone, with every room of the castle: games begun and left in the
 * middle, and gone on with; somebody's first of each, which is a little one; and a crown game that shows what it is.
 */
class CastleUnfinishedTest {

    private FakeStage stage;

    CastleUnfinishedTest() {
        castle(5);
    }

    private void castle(long seed) {
        stage = new FakeStage(seed);
        stage.rooms.clear();
        stage.rooms.addAll(Castle.rooms(stage.kit, () -> stage.now));
        stage.kit.levels().littles(true);
    }

    private <R> R room(Class<R> kind) {
        return kind.cast(stage.rooms.stream().filter(kind::isInstance).findFirst().orElseThrow());
    }

    private RoyalBall ball() {
        return room(RoyalBall.class);
    }

    private TeaRules tea() {
        return room(TeaParty.class).rules();
    }

    private HuntRules hunt() {
        return room(TiaraHunt.class).rules();
    }

    private void to(Player p, String spot) {
        stage.where.put(p, FakeStage.SITE.spot(spot));
        stage.run(25);
    }

    private long see(Player p, String art) {
        return stage.sees(p).stream().filter(art::equals).count();
    }

    /** She steps where the shoes are until {@code steps} are danced. */
    private void dance(Player p, int steps) {
        for (int i = 0; i < 4000 && ball().rules().phase() != BallRules.Phase.FINALE && ball().rules().step() < steps; i++) {
            step(p);
        }
        assertEquals(steps, ball().rules().step());
    }

    private void step(Player p) {
        BallRules r = ball().rules();
        int at = r.phase() == BallRules.Phase.CALL ? r.start(BallRules.Colour.PINK) : r.glows() || r.phase() == BallRules.Phase.GOLD
                ? r.target(r.colour(p.getUniqueId())) : -1;
        if (at >= 0) {
            stage.where.put(p, ball().tile(at));
        }
        stage.run(1);
    }

    /** The table laid and everybody served, up to the cheers. */
    private void dine(Player p) {
        Spot table = FakeStage.SITE.spot("table");
        for (int i = 0; i < TeaRules.LAYING && tea().phase() != TeaRules.Phase.LID; i++) {
            stage.tap(p, CastleSite.TABLE, table);
        }
        for (int i = 0; i < 400 && tea().phase() != TeaRules.Phase.OVER; i++) {
            if (tea().phase() == TeaRules.Phase.SERVING) {
                serve(p);
            } else {
                stage.tap(p, CastleSite.TABLE, table);
            }
            stage.run(10);
        }
        assertEquals(TeaRules.Phase.OVER, tea().phase());
    }

    private void serve(Player p) {
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            for (TeaRules.Food f : tea().wants(seat)) {
                stage.tap(p, CastleSite.FOOD + tea().board().indexOf(f));
                stage.tap(p, CastleSite.SEAT + seat);
            }
        }
    }

    // ---- somebody's first -------------------------------------------------------------------------------------------------

    @Test
    void herFirstOfEachIsALittleOneAndCounts() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "ballroom");
        long began = stage.now;
        stage.tap(lilah, "frog:0");
        dance(lilah, BallRules.LITTLE);
        assertEquals(BallRules.Phase.GOLD, ball().rules().phase(), "the gold after half the steps");
        stage.run(25);
        assertEquals(12, see(lilah, "castle_lamp"), "and every lamp is lit");
        for (int i = 0; i < 200 && ball().rules().phase() != BallRules.Phase.FINALE; i++) {
            step(lilah);
        }
        assertTrue(stage.now - began < 100_000, "in " + (stage.now - began) / 1000 + " seconds, and she never stopped to look");
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.BALL));

        to(lilah, "tea_room");
        assertEquals(1, stage.sees(lilah).stream().filter(m -> m.equals(TeaRules.Food.DONUT.art())).count() - 1, "one course on the menu");
        dine(lilah);
        assertEquals(1, tea().finishedCourses());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA));
        stage.run(TeaParty.GOODBYE + 40);

        to(lilah, "hall");
        stage.tap(lilah, CastleSite.PEDESTAL);
        assertEquals(1, hunt().left());
        stage.run(300);
        stage.tap(lilah, CastleSite.PEEK + hunt().places()[0]);
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        assertEquals(1, stage.tiaras.get(lilah.getUniqueId()), "one towards the Rose Tiara as well");
        stage.run(200);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(200);

        // and from now on the whole ones
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:0");
        assertEquals(BallRules.STEPS, ball().rules().steps());
        to(lilah, "hall");
        stage.tap(lilah, CastleSite.PEDESTAL);
        assertEquals(3, hunt().left());
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void withSomebodyWhoKnowsItOrOnTheRabbitItIsAWholeOne() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        stage.kit.levels().done(dad.getUniqueId(), CastleActivity.BALL);
        to(lilah, "ballroom");
        to(dad, "ballroom");
        stage.tap(lilah, "frog:0");
        assertEquals(BallRules.STEPS, ball().rules().steps());
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        to(lilah, "tea_room");
        for (int i = 0; i < TeaRules.LAYING; i++) {
            stage.tap(lilah, CastleSite.TABLE, FakeStage.SITE.spot("table"));
        }
        assertEquals(TeaRules.courses(SkillLevel.NORMAL), tea().courses());
    }

    // ---- she runs off, and comes back -----------------------------------------------------------------------------------------

    @Test
    void aBallSheRunsOffFromSleepsAndIsThereWhenSheComesBack() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:1");
        dance(lilah, 3);
        to(lilah, "hall");
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.body != null && s.body.outfit().contains("suit_midnight")));
        stage.run(BallRules.EMPTY + 20);
        assertTrue(ball().rules().asleep());
        assertEquals(0, see(lilah, "castle_shoes_pink") + see(lilah, "castle_tile_pink") + see(lilah, "castle_lamp"), "nothing half on");
        assertFalse(stage.standing.values().stream().anyMatch(s -> s.body != null && s.body.outfit().contains("suit_midnight")), "nobody waltzes");
        assertFalse(ball().band().sounds(), "no music for nobody");
        assertEquals(1, see(lilah, "castle_rose_bud"), "a bud among the roses");
        stage.run(20 * 300);
        assertEquals(3, ball().rules().step(), "for as long as she likes");
        to(lilah, "ballroom");
        stage.run(80);
        assertFalse(ball().rules().asleep());
        assertEquals(6, see(lilah, "castle_lamp"), "the lamps she had lit");
        assertTrue(see(lilah, "castle_shoes_pink") >= 2 && see(lilah, "castle_tile_pink") == 1, "and where to step next: " + stage.sees(lilah));
        assertTrue(ball().band().sounds());
        dance(lilah, BallRules.LITTLE);
        for (int i = 0; i < 200 && ball().rules().phase() != BallRules.Phase.FINALE; i++) {
            step(lilah);
        }
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.BALL));
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void whatWasToBeRememberedIsShownAgainWhenSheComesBack() {
        for (SkillLevel level : List.of(SkillLevel.NORMAL, SkillLevel.HARD)) {
            FakeStage s = new FakeStage(3);
            RoyalBall ball = s.add(new RoyalBall(s.kit));
            Player lilah = s.join("Lilah", true);
            s.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, level);
            s.where.put(lilah, FakeStage.SITE.spot("ballroom"));
            s.tap(lilah, "frog:0");
            s.where.put(lilah, ball.tile(BallRules.START));
            for (int i = 0; i < 2000 && ball.rules().phase() != BallRules.Phase.DANCE; i++) {
                s.run(1);
            }
            int bells = ball.rules().bells();
            s.where.put(lilah, FakeStage.SITE.spot("hall"));
            s.run(BallRules.EMPTY + 40);
            assertTrue(ball.rules().asleep());
            s.where.put(lilah, FakeStage.SITE.spot("ballroom"));
            s.run(2);
            assertEquals(BallRules.Phase.SHOW, ball.rules().phase(), "look once more");
            assertEquals(bells, ball.rules().bells(), "for nothing");
            for (int i = 0; i < 2000 && ball.rules().phase() != BallRules.Phase.DANCE; i++) {
                s.run(1);
            }
            assertTrue(ball.rules().asks());
        }
    }

    @Test
    void aDinnerSheRunsOffFromIsThereWhenSheComesBack() {
        for (SkillLevel level : SkillLevel.values()) {
            FakeStage s = new FakeStage(4);
            TeaParty party = s.add(new TeaParty(s.kit, () -> s.now));
            Player lilah = s.join("Lilah", true);
            s.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, level);
            s.where.put(lilah, FakeStage.SITE.spot("tea_room"));
            Spot table = FakeStage.SITE.spot("table");
            for (int i = 0; i < TeaRules.LAYING; i++) {
                s.tap(lilah, CastleSite.TABLE, table);
            }
            s.run(80);
            s.where.put(lilah, table.plus(2.6, 0, 0));
            s.tap(lilah, CastleSite.TABLE, table);
            for (int i = 0; i < 2000 && party.rules().phase() != TeaRules.Phase.SERVING; i++) {
                s.run(1);
            }
            s.run(140);
            List<List<TeaRules.Food>> wants = java.util.stream.IntStream.range(0, TeaRules.SEATS).mapToObj(party.rules()::wants).toList();
            long animals = guests(s);
            assertTrue(animals >= 2);
            s.where.put(lilah, FakeStage.SITE.spot("hall"));
            s.run((TeaParty.EMPTY_SECONDS + 2) * 20);
            assertEquals(0, guests(s), "no guests who wait for nobody");
            assertTrue(s.sees(lilah).stream().noneMatch(m -> m.startsWith("castle_wish") || m.startsWith("castle_cloth")
                    || m.startsWith("castle_plate")), "a bare table: " + s.sees(lilah));
            assertTrue(s.sees(lilah).contains("castle_teapot"));
            s.run(20 * 200);
            s.heard.clear();
            s.where.put(lilah, table.plus(2.6, 0, 0));
            s.run(90);
            assertEquals(animals, guests(s));
            assertEquals(wants, java.util.stream.IntStream.range(0, TeaRules.SEATS).mapToObj(party.rules()::wants).toList(), "the same wishes");
            boolean told = false;
            for (int i = 0; i < 400 && !told; i++) {
                s.run(1);
                told = s.sees(lilah).contains("castle_wish");
            }
            assertTrue(told, level + ": what they would like is shown once more");
            assertEquals(level == SkillLevel.HARD ? TeaRules.BELLS : 0, party.rules().bells(), "for nothing");
            s.leave(lilah);
            assertTrue(s.standing.isEmpty());
        }
    }

    private static long guests(FakeStage s) {
        return s.standing.values().stream().filter(x -> x.body != null && x.body.type() != EntityType.MANNEQUIN).count();
    }

    @Test
    void oneNobodyComesBackForGoesWithWhoeverBeganIt() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        to(dad, "hall");
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:1");
        dance(lilah, 2);
        to(lilah, "tea_room");
        stage.tap(lilah, CastleSite.TABLE, FakeStage.SITE.spot("table"));
        to(lilah, "hall");
        stage.run(20 * 20);
        assertEquals(List.of(CastleActivity.TEA, CastleActivity.BALL), stage.kit.story().waiting());
        stage.leave(lilah);
        assertEquals(BallRules.Phase.REST, ball().rules().phase());
        assertEquals(TeaRules.Phase.BARE, tea().phase());
        assertEquals(List.of(), stage.kit.story().waiting());
    }

    /** She goes straight home from the middle of it, while her father looks at the garden: it doesn't wait for him. */
    @Test
    void oneSheGoesHomeFromIsNobodysAfterwards() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        to(dad, "hall");
        to(lilah, "tea_room");
        stage.tap(lilah, CastleSite.TABLE, FakeStage.SITE.spot("table"));
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:1");
        dance(lilah, 2);
        stage.leave(lilah);
        stage.run(20 * (TeaParty.EMPTY_SECONDS + 2));
        assertEquals(BallRules.Phase.REST, ball().rules().phase());
        assertFalse(ball().band().sounds());
        assertEquals(0, see(dad, "castle_lamp") + see(dad, "castle_rose_bud"));
        assertEquals(TeaRules.Phase.BARE, tea().phase());
        assertEquals(List.of(), stage.kit.story().waiting());
        to(dad, "ballroom");
        stage.tap(dad, "frog:0");
        assertEquals(0, ball().rules().step(), "and he begins one of his own");
        assertEquals(BallRules.Phase.CALL, ball().rules().phase());
    }

    /**
     * Two run about and tap whatever they like, begin things, run off and go home; whoever is left then can still finish
     * every game there is, whatever state the others left it in.
     */
    @Test
    void whateverWasLeftCanStillBeFinished() {
        List<String> keys = new ArrayList<>(List.of("frog:0", "frog:1", "frog:2", CastleSite.PEDESTAL, "hostess", "parrot", "jewelbox",
                RoyalBall.FLOOR));
        for (CastleActivity a : CastleActivity.values()) {
            for (int i = 0; i < 2 * LevelStand.PLAY; i++) {
                keys.add("level." + a.id() + ":" + i);
            }
        }
        for (long seed = 0; seed < 40; seed++) {
            castle(seed);
            Random r = new Random(seed);
            Player dad = stage.join("Dad", seed % 2 == 0);
            Player lilah = stage.join("Lilah", true);
            for (int i = 0; i < 150; i++) {
                Player p = r.nextInt(3) == 0 ? dad : lilah;
                switch (r.nextInt(8)) {
                    case 0 -> stage.where.put(p, FakeStage.SITE.spot(List.of("hall", "tea_room", "ballroom", "tower_room").get(r.nextInt(4))));
                    case 1 -> stage.where.put(p, ball().tile(r.nextInt(9)));
                    case 2 -> stage.run(r.nextInt(500));
                    case 3, 4 -> {
                        stage.where.put(p, FakeStage.SITE.spot("table").plus(2.6, 0, 0));
                        stage.tap(p, r.nextBoolean() ? CastleSite.TABLE : CastleSite.FOOD + r.nextInt(8), FakeStage.SITE.spot("table"));
                    }
                    case 5 -> stage.tap(p, CastleSite.PEEK + r.nextInt(30));
                    default -> stage.tap(p, keys.get(r.nextInt(keys.size())));
                }
            }
            stage.leave(dad);
            stage.run(r.nextInt(500));
            finishesAll(lilah, "seed " + seed);
            stage.leave(lilah);
            assertTrue(stage.standing.isEmpty());
        }
    }

    private void finishesAll(Player p, String why) {
        for (CastleActivity a : CastleActivity.values()) {
            stage.tap(p, "level." + a.id() + ":0"); // the turtle's, and no other's from now on
        }
        int balls = stage.kit.levels().times(p.getUniqueId(), CastleActivity.BALL);
        to(p, "ballroom");
        for (int i = 0; i < 12_000 && stage.kit.levels().times(p.getUniqueId(), CastleActivity.BALL) == balls; i++) {
            BallRules r = ball().rules();
            BallRules.Colour c = r.colour(p.getUniqueId()) != null ? r.colour(p.getUniqueId())
                    : r.dancer(BallRules.Colour.BLUE) != null ? BallRules.Colour.BLUE : BallRules.Colour.PINK;
            int at = r.phase() == BallRules.Phase.CALL ? BallRules.START : r.phase() == BallRules.Phase.DANCE
                    || r.phase() == BallRules.Phase.GOLD ? r.target(c) : -1;
            if (r.phase() == BallRules.Phase.REST) {
                stage.tap(p, "frog:0");
            } else if (at >= 0) {
                stage.where.put(p, ball().tile(at));
            }
            stage.run(1);
        }
        assertEquals(balls + 1, stage.kit.levels().times(p.getUniqueId(), CastleActivity.BALL), why + ": " + ball().rules().phase());

        int teas = stage.kit.levels().times(p.getUniqueId(), CastleActivity.TEA);
        Spot table = FakeStage.SITE.spot("table");
        to(p, "tea_room");
        stage.where.put(p, table.plus(2.6, 0, 0));
        for (int i = 0; i < 1500 && stage.kit.levels().times(p.getUniqueId(), CastleActivity.TEA) == teas; i++) {
            if (tea().phase() == TeaRules.Phase.SERVING) {
                serve(p);
            } else {
                stage.tap(p, CastleSite.TABLE, table);
            }
            stage.run(10);
        }
        assertEquals(teas + 1, stage.kit.levels().times(p.getUniqueId(), CastleActivity.TEA), why + ": " + tea().phase());

        int hunts = stage.kit.levels().times(p.getUniqueId(), CastleActivity.TIARA);
        to(p, "hall");
        for (int i = 0; i < 400 && stage.kit.levels().times(p.getUniqueId(), CastleActivity.TIARA) == hunts; i++) {
            if (hunt().phase() == HuntRules.Phase.HUNTING) {
                stage.tap(p, CastleSite.PEEK + i % 30);
            } else {
                stage.tap(p, CastleSite.PEDESTAL);
            }
            stage.run(20);
        }
        assertEquals(hunts + 1, stage.kit.levels().times(p.getUniqueId(), CastleActivity.TIARA), why + ": " + hunt().phase());
    }

    // ---- Lady Thimble offers it, once ----------------------------------------------------------------------------------------

    private Spot lady() {
        return stage.standing.values().stream().filter(s -> s.body != null && LadyThimble.body().outfit().equals(s.body.outfit()))
                .findFirst().orElseThrow().at;
    }

    /** She begins a ball, runs off to tea and finishes that. */
    private Player ranFromTheBall() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:1");
        dance(lilah, 2);
        to(lilah, "tea_room");
        dine(lilah);
        for (int i = 0; i < 60 && see(lilah, "castle_tap") < 2; i++) { // one over the pedestal's tiara, and one over her
            stage.run(20);
        }
        return lilah;
    }

    @Test
    void whatWasLeftIsOfferedAndATapLeadsThere() {
        Player lilah = ranFromTheBall();
        assertEquals(2, see(lilah, "castle_tap"), "Lady Thimble holds up what waits, with a hand on it");
        assertTrue(lady().from(stage.where(lilah)) < LadyThimble.NEAR, "she has come to her");
        stage.tap(lilah, "hostess");
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(0.5, 0, 0.5));
        }
        assertTrue(lady().from(FakeStage.SITE.ways().get(2).get(1)) < 0.1, "to the ballroom: " + lady());
        assertEquals(1, see(lilah, "castle_tap"));
        stage.where.put(lilah, FakeStage.SITE.spot("ballroom"));
        stage.run(60);
        assertFalse(ball().rules().asleep());
        assertEquals(2, ball().rules().step());
    }

    /** She is wanted for something while she offers it: one thing at a time, and nothing of the other is left over her. */
    @Test
    void aCrowningEndsTheOfferAndTheLessonWaitsForIt() {
        Player lilah = ranFromTheBall();
        assertEquals(2, see(lilah, "castle_tap"));
        assertFalse(stage.kit.hostess().looks(FakeStage.SITE.spot("hall"), () -> {
        }), "she holds up something else just now");
        stage.kit.hostess().attend(stage.where(lilah), 7);
        stage.run(20 * 7);
        assertEquals(1, see(lilah, "castle_tap"));
        stage.tap(lilah, "hostess");
        stage.run(20 * 20);
        assertTrue(lady().from(FakeStage.SITE.ways().get(2).get(1)) > 1, "a tap on her is only a tap on her: " + lady());
    }

    @Test
    void nobodyIsAskedTwice() {
        Player lilah = ranFromTheBall();
        assertEquals(2, see(lilah, "castle_tap"));
        to(lilah, "hall");
        stage.run(20 * (LadyThimble.OFFERS + 70));
        assertEquals(1, see(lilah, "castle_tap"), "she has gone on");
        assertTrue(lady().from(FakeStage.SITE.ways().get(3).get(1)) < 0.1, "to what was not begun yet: " + lady());
        stage.kit.story().begins(CastleActivity.TEA, SkillLevel.EASY, List.of(lilah.getUniqueId()));
        stage.kit.evening().finished(List.of(lilah), CastleActivity.TEA);
        for (int i = 0; i < 60; i++) {
            stage.run(20);
            assertEquals(1, see(lilah, "castle_tap"), "never again");
        }
        assertTrue(ball().rules().asleep(), "but it is there");
    }

    // ---- the crown game says what it is ---------------------------------------------------------------------------------------------

    @Test
    void whoeverNeverPlayedItSeesFromTheGateWhereItBegins() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        stage.kit.levels().done(dad.getUniqueId(), CastleActivity.TIARA);
        stage.run(20);
        assertTrue(see(lilah, "castle_tap") == 1 && see(lilah, "castle_perch") == 1);
        assertEquals(0, see(dad, "castle_tap"), "he knows it");
        long parrots = stage.standing.values().stream().filter(s -> s.body != null && s.body.type() == EntityType.PARROT).count();
        assertEquals(1, parrots, "it sits there and eyes it");
        to(lilah, "hall");
        stage.tap(lilah, "parrot"); // of course she taps the parrot
        assertEquals(HuntRules.Phase.HUNTING, hunt().phase());
        assertEquals(0, see(lilah, "castle_perch") + see(lilah, "castle_tap"));
        stage.run(60);
        assertTrue(stage.sees(lilah).contains("castle_lost_tiara_rose_dark"));
    }

    @Test
    void ladyThimbleShowsHowAndThenItIsHerTurn() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "hall");
        stage.tap(lilah, CastleSite.PEDESTAL);
        Spot vase = room(TiaraHunt.class).rules() == null ? null : middle(HuntRules.lesson(FakeStage.SITE.peeks()));
        assertNotNull(vase);
        boolean near = false;
        boolean bowed = false;
        for (int i = 0; i < 400; i++) {
            stage.run(1);
            near |= lady().from(vase) < 1.6;
            bowed |= lady().from(vase) < 1.6 && stage.standing.values().stream().anyMatch(s -> s.body != null
                    && s.pose == CastleStage.Pose.BOW);
            assertTrue(onTheFloor(lady()), "she walks on the floor: " + lady());
        }
        assertTrue(near && bowed, "she looks into the vase herself");
        assertEquals(2, see(lilah, "castle_tap"), "one over her, one at the thing in the cloud");
        assertTrue(hunt().left() == 1 && !hunt().looked(), "nobody has looked for her");
        assertTrue(lady().from(FakeStage.SITE.ways().get(3).get(1)) < 0.1, "she waits beside the pedestal: " + lady());
        // she stands about: it is shown again, and it stops when she has looked into something
        stage.heard.clear();
        stage.run(20 * (TiaraHunt.PUZZLED + 6));
        assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals("wobble")), "once more");
        stage.tap(lilah, CastleSite.PEEK + HuntRules.lesson(FakeStage.SITE.peeks()));
        stage.run(20);
        assertEquals(0, see(lilah, "castle_tap") - 1 + (lady().from(vase) < 5 ? 0 : 1), "no hand at the cloud any more");
        // she runs off to the tea and comes back
        to(lilah, "tea_room");
        stage.run(20 * TiaraHunt.ELSEWHERE);
        assertEquals(List.of(CastleActivity.TIARA), stage.kit.story().waiting());
        stage.heard.clear();
        to(lilah, "hall");
        stage.run(200);
        assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals("wobble")), "what to do, once more");
    }

    /** She only stands there and looks at the clouds: nobody leads her on to the tea meanwhile. */
    @Test
    void whoeverStandsBeforeTheCloudsHasntRunOff() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "hall");
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(20 * 30);
        for (int i = 0; i < 3 * TiaraHunt.ELSEWHERE; i++) {
            stage.run(20);
            assertEquals(List.of(), stage.kit.story().waiting());
            assertTrue(lady().from(FakeStage.SITE.ways().get(3).get(1)) < 6, "she stays to show it: " + lady());
        }
    }

    private static Spot middle(int place) {
        CastleSite.Cell c = FakeStage.SITE.peeks().get(place).at();
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, 0, 0);
    }

    private static boolean onTheFloor(Spot at) {
        return FakeStage.SITE.floors(new CastleSite.Cell((int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z())))
                .stream().anyMatch(y -> Math.abs(y - at.y()) < 0.8);
    }

    /** Three frogs tapped one after the other are one ball that was begun, not three. */
    @Test
    void allThreeFrogsAreOneBall() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "ballroom");
        for (int i = 0; i < 9; i++) {
            stage.tap(lilah, "frog:" + i % 3);
            stage.run(15);
        }
        dance(lilah, 2);
        List<String> lines = stage.kit.story().lines(null, ZoneOffset.UTC);
        assertTrue(lines.contains("ball: begun 1x, finished 0x, most often stopped at step 3 of 6 (1x)")
                || lines.contains("ball: begun 1x, finished 0x, most often stopped at step 2 of 6 (1x)"), lines + "");
    }

    // ---- what the father reads -----------------------------------------------------------------------------------------------------------

    @Test
    void thirtyFiveMinutesInPlainLines() {
        Player lilah = stage.join("Lilah", true);
        to(lilah, "ballroom");
        stage.tap(lilah, "frog:1");
        dance(lilah, 3);
        to(lilah, "hall");
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(200);
        to(lilah, "tea_room");
        dine(lilah);
        stage.run(40);
        assertTrue(stage.told.stream().noneMatch(t -> t.contains("stopped")), "nothing of it is ever said to her");
        stage.leave(lilah);
        String line = stage.kit.story().lines("Lilah", ZoneOffset.UTC).get(0);
        assertTrue(line.matches("Lilah, .* min: ball stopped at step 4 of 6 after \\d+:\\d\\d \\(turtle\\); crown game stopped before looking"
                + " anywhere after \\d+:\\d\\d \\(turtle\\); tea party finished after \\d+:\\d\\d \\(turtle\\)"), line);
        assertTrue(stage.visits.contains("at step 4 of 6"), "kept");
        assertTrue(FakeStage.SITE.peeks().stream().filter(p -> p.area() == Area.HALL).count() > 1);
    }
}
