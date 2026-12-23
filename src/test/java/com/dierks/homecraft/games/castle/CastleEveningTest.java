package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole evenings in the castle, tick by tick and tap by tap: roses, the sky, flowers and the garden, the bell, the
 * fireworks, the box and what is in it; for one and for two, over several days, and with the server gone in the middle.
 */
class CastleEveningTest {

    private static final List<Cell> BEDS = FakeStage.SITE.flowers();

    private FakeStage stage = new FakeStage();

    private CastleEvening evening() {
        return stage.kit.evening();
    }

    private EveningRules rules() {
        return evening().rules();
    }

    /** The server stops at this very tick, with nobody told, and starts again: only what was written is left. */
    private void crash() {
        String kept = stage.evening;
        long day = stage.day;
        stage = new FakeStage(stage.now);
        stage.evening = kept;
        stage.day = day;
    }

    private Player join(String name) {
        Player p = stage.join(name, true);
        stage.run(110);
        return p;
    }

    private void to(Player p, String spot) {
        stage.where.put(p, FakeStage.SITE.spot(spot));
        stage.run(20);
    }

    private void toBed(Player p, int n) {
        Cell c = BEDS.get(n);
        stage.where.put(p, new Spot(c.x() + 0.5, c.y() + 1, c.z() + 1.9, 180, 30));
        stage.run(20);
    }

    /** {@code who} finished it, and its whole celebration is over. */
    private void done(CastleActivity a, Player... who) {
        evening().finished(List.of(who), a);
        stage.run(130);
    }

    private long see(Player p, String art) {
        return stage.sees(p).stream().filter(art::equals).count();
    }

    private String hand(Player p) {
        return stage.hands.get(p.getUniqueId());
    }

    /** Three roses, and up on the balcony. */
    private void ready(Player p) {
        for (CastleActivity a : CastleActivity.values()) {
            done(a, p);
        }
        stage.run(90);
        to(p, "balcony");
    }

    private long fireworks() {
        return stage.heard.stream().filter(h -> h.what().equals("firework")).count();
    }

    // ---- the roses' pictures and medals ----------------------------------------------------------------------------------------

    private Shown medal(CastleActivity a, SkillLevel l) {
        Spot at = FakeStage.SITE.roses().get(a.ordinal()).plus((l.ordinal() - 1) * 0.75, -0.35, 0.15);
        return stage.standing.values().stream().filter(s -> s.at.from(at) < 0.01 && Math.abs(s.at.y() - at.y()) < 0.01
                && s.thing instanceof Shown d && d.model() != null).map(s -> (Shown) s.thing).findFirst().orElseThrow();
    }

    private boolean bright(CastleActivity a, SkillLevel l) {
        Shown m = medal(a, l);
        assertEquals("hcm:" + LevelStand.art(l) + (m.light() == 15 ? "" : "_grey"), m.model());
        return m.light() == 15;
    }

    /**
     * What the father asked: are the three roses the three levels? They are the three things to do, each with its picture over
     * it, lit or not; and under each hang the three levels, which light up as they are finished, for ever and for everybody.
     */
    @Test
    void eachRoseShowsWhatItIsAndWhichLevelsAreDone() {
        Player lilah = join("Lilah");
        to(lilah, "hall");
        assertEquals(List.of(1L, 1L, 1L), List.of(see(lilah, "castle_teapot"), see(lilah, "castle_note"), see(lilah, "castle_tiara")));
        for (CastleActivity a : CastleActivity.values()) {
            for (SkillLevel l : SkillLevel.values()) {
                assertFalse(bright(a, l));
            }
        }
        evening().finished(List.of(lilah), CastleActivity.TEA, SkillLevel.NORMAL);
        stage.run(24); // the rose is lit, the rabbit not yet
        assertEquals(2, see(lilah, "castle_rose_lit"));
        assertFalse(bright(CastleActivity.TEA, SkillLevel.NORMAL), "it waits for its moment, though it is written down");
        assertTrue(stage.evening.contains("beaten"));
        assertEquals(12, see(lilah, "castle_level_easy_grey") + see(lilah, "castle_level_normal_grey") + see(lilah, "castle_level_hard_grey"),
                "nine on the wall, and three where it was done");
        stage.run(20);
        assertTrue(bright(CastleActivity.TEA, SkillLevel.NORMAL));
        assertFalse(bright(CastleActivity.TEA, SkillLevel.EASY) || bright(CastleActivity.BALL, SkillLevel.NORMAL), "only that one");
        stage.run(100);
        assertEquals(1, see(lilah, "castle_teapot"), "its picture stays, now that it is lit");
        // the fox another time the same evening: the rose is lit already, and its medal has its moment all the same
        stage.heard.clear();
        evening().finished(List.of(lilah), CastleActivity.TEA, SkillLevel.HARD);
        stage.run(12);
        assertEquals(2, see(lilah, "castle_rose_lit"), "the row stands there again");
        assertFalse(bright(CastleActivity.TEA, SkillLevel.HARD));
        stage.run(20);
        assertTrue(bright(CastleActivity.TEA, SkillLevel.HARD));
        stage.run(100);
        evening().finished(List.of(lilah), CastleActivity.TEA, SkillLevel.HARD);
        stage.run(12);
        assertEquals(1, see(lilah, "castle_rose_lit"), "nothing new: only a flower");
        // tomorrow, after a restart, for whoever comes
        crash();
        Player dad = join("Dad");
        assertTrue(bright(CastleActivity.TEA, SkillLevel.NORMAL) && bright(CastleActivity.TEA, SkillLevel.HARD));
        stage.heard.clear();
        for (int i = 0; i < 3; i++) {
            stage.heard.clear();
            stage.tap(dad, CastleEvening.ROSE + i);
            stage.run(30);
            assertEquals(5, stage.heard.stream().filter(h -> h.what().equals("block.note_block.chime")).count(),
                    "the rose, its picture and its three animals hop, one after the other");
        }
        stage.leave(dad);
        assertTrue(stage.standing.isEmpty());
    }

    // ---- a rose, the sky, a flower --------------------------------------------------------------------------------------------

    @Test
    void eachActivityLightsARoseMovesTheSunAndGivesAFlower() {
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", false);
        assertEquals(1000L, stage.skies.get(dad.getUniqueId()), "morning, for everybody, at once");
        evening().finished(List.of(lilah), CastleActivity.TEA);
        assertTrue(evening().lit(CastleActivity.TEA) && stage.evening.contains("roses=tea"), "written down before anything is shown");
        assertEquals(1, rules().flowers(lilah.getUniqueId()));
        assertNull(hand(lilah));
        stage.run(4 + CastleEvening.ROSES / 5);
        assertEquals(3, see(lilah, "castle_rose") + see(lilah, "castle_rose_lit") - 3, "a row of three where it was done");
        assertEquals(2, see(lilah, "castle_rose_lit"), "one lights up in it, and in the window");
        stage.run(40);
        assertTrue(hand(lilah).startsWith("castle_flower_"), "and here is a flower");
        assertNull(hand(dad), "he wasn't at tea");
        long now = stage.skies.get(lilah.getUniqueId());
        assertTrue(now > 1000 && now < 9500, "the sun is on its way: " + now);
        stage.run(200);
        assertEquals(1, see(lilah, "castle_rose_lit"));
        assertEquals(9500L, stage.skies.get(lilah.getUniqueId()));
        assertEquals(9500L, stage.skies.get(dad.getUniqueId()));
        done(CastleActivity.TEA, dad);
        assertEquals(1, see(dad, "POPPY") - (hand(dad).equals("castle_flower_rose") ? 3 : 0), "no second rose for a second tea party");
        assertTrue(hand(dad).startsWith("castle_flower_"), "but a flower");
        done(CastleActivity.BALL, lilah, dad);
        stage.run(100);
        assertEquals(12600L, stage.skies.get(lilah.getUniqueId()), "sunset");
        assertEquals(2, rules().flowers(lilah.getUniqueId()), "one in her hand, and one to come");
        assertEquals(List.of(CastleActivity.TEA, CastleActivity.BALL), stage.rewards.get(lilah.getUniqueId()));
        stage.leave(dad);
        assertFalse(stage.skies.containsKey(dad.getUniqueId()), "his own sky again");
        stage.leave(lilah);
        assertTrue(stage.skies.isEmpty() && stage.standing.isEmpty() && stage.hands.isEmpty());
    }

    /** A ball ends right on the middle of the floor, a tea party at the table, a hunt before the pedestal: there they are. */
    @Test
    void theThreeRosesStandBeforeHerWhereTheActivityEnds() {
        Player lilah = join("Lilah");
        Map<CastleActivity, Spot> ends = Map.of(CastleActivity.TEA, FakeStage.SITE.spot("tea_room"),
                CastleActivity.BALL, FakeStage.SITE.spot("waltz"),
                CastleActivity.TIARA, FakeStage.SITE.spot("hall").plus(0, 0, -3.5));
        for (CastleActivity a : CastleActivity.values()) {
            Spot at = ends.get(a);
            stage.where.put(lilah, at);
            evening().finished(List.of(lilah), a);
            stage.run(30);
            int seen = 0;
            for (FakeStage.Standing s : stage.standing.values()) {
                if (s.thing instanceof Shown p && String.valueOf(p.model()).startsWith("hcm:castle_rose")
                        && FakeStage.SITE.roses().stream().noneMatch(r -> r.from(s.at) < 1)) {
                    double far = Math.hypot(s.at.x() - at.x(), s.at.z() - at.z());
                    double up = Math.toDegrees(Math.atan2(s.at.y() + 0.5 - at.y() - 1.62, far));
                    assertTrue(far > 2.5 && far < 7 && up > 0 && up < 30, a + ": " + far + " away and " + up + " degrees up");
                    seen++;
                }
            }
            assertEquals(3, seen, "all three, after " + a);
            stage.run(130);
        }
    }

    @Test
    void theRoseWaitsForTheActivitysOwnShow() {
        boolean[] on = {true};
        CastleActivity[] show = {CastleActivity.TIARA};
        stage.add(new CastleRoom() {
            @Override
            public boolean busy() {
                return on[0];
            }

            @Override
            public CastleActivity activity() {
                return show[0];
            }
        });
        Player lilah = join("Lilah");
        evening().finished(List.of(lilah), CastleActivity.TIARA);
        stage.run(300);
        assertEquals(0, see(lilah, "castle_rose_lit"), "she is being crowned");
        assertNull(hand(lilah));
        on[0] = false;
        stage.run(80);
        assertTrue(see(lilah, "castle_rose_lit") > 0 && hand(lilah) != null);
        on[0] = true;
        show[0] = CastleActivity.TEA;
        evening().finished(List.of(lilah), CastleActivity.TEA);
        stage.run(CastleEvening.PATIENCE + 60);
        stage.run(CastleEvening.ROSES);
        assertEquals(2, see(lilah, "castle_rose_lit"), "but not for ever");
    }

    @Test
    void theSkyCanBeSwitchedOffAndComesBackOnEveryWayOut() {
        Player lilah = join("Lilah");
        CastleSettings d = CastleSettings.defaults();
        stage.kit.settings(() -> new CastleSettings(true, d.origin(), 6, 60, false, true, 2, 6));
        stage.run(2);
        assertTrue(stage.skies.isEmpty(), "at once");
        done(CastleActivity.TEA, lilah);
        assertTrue(stage.skies.isEmpty());
        stage.kit.settings(CastleSettings::defaults);
        stage.run(30);
        assertEquals(9500L, stage.skies.get(lilah.getUniqueId()));
        stage.castleStops();
        assertTrue(stage.skies.isEmpty(), "the castle stops with her in it");
        lilah = stage.join("Lilah", true);
        assertEquals(9500L, stage.skies.get(lilah.getUniqueId()), "she comes back to the same evening, with no wait");
        stage.leave(lilah);
        assertTrue(stage.skies.isEmpty());
    }

    // ---- the garden --------------------------------------------------------------------------------------------------------------

    @Test
    void sheIsShownWhereAFlowerGoesAndPlantsItForGood() {
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", true);
        to(lilah, "hall");
        done(CastleActivity.TEA, lilah);
        String flower = hand(lilah);
        assertEquals(FakeStage.FLOWER, see(lilah, flower), "over the gate and over the garden");
        assertEquals(0, see(dad, flower), "for her alone");
        assertEquals(0, see(lilah, "castle_flower_dark"));
        toBed(lilah, 14);
        assertEquals(CastleGarden.SHAPES, see(lilah, "castle_flower_dark"), "where one is missing");
        assertEquals(0, see(dad, "castle_flower_dark"));
        stage.tap(lilah, CastleSite.FLOWER + 14);
        assertNull(hand(lilah));
        assertTrue(stage.evening.contains("beds=" + ".".repeat(14) + stage.kit.evening().rules().bed(14)), stage.evening);
        assertEquals(1, see(dad, "castle_sprout"), "it grows, and everybody sees it");
        stage.run(40);
        assertEquals(List.of(0L, 1L, 1L), List.of(see(dad, "castle_sprout"), see(dad, flower), see(lilah, flower)));
        assertEquals(0, see(lilah, "castle_flower_dark"));
        stage.tap(lilah, CastleSite.FLOWER + 14);
        assertTrue(stage.sounds().contains(Tune.Voice.FLUTE.sound()), "the third row's voice");
        stage.leave(lilah);
        stage.leave(dad);
        crash();
        lilah = join("Lilah");
        assertEquals(1, see(lilah, flower), "and it is there tomorrow");
    }

    /** Taps land beside a bed, on a flower that stands there already, and with nothing in the hand. */
    @Test
    void aTapIsMeantWell() {
        Player lilah = join("Lilah");
        toBed(lilah, 0);
        stage.tap(lilah, CastleSite.FLOWER + 0);
        assertTrue(see(lilah, "castle_flower_dark") == 1 && see(lilah, "castle_teapot") == 2, "a tea party brings a flower");
        stage.run(80);
        assertTrue(see(lilah, "castle_flower_dark") == 0 && see(lilah, "castle_teapot") == 1, "but for the one in the hall's window");
        done(CastleActivity.TEA, lilah);
        Cell c = BEDS.get(7);
        stage.tap(lilah, CastleSite.GARDEN, new Spot(c.x() + 1.4, c.y() + 1, c.z() + 0.5, 0, 0));
        assertNotEquals(EveningRules.BARE, rules().bed(7), "beside it is at it");
        done(CastleActivity.TEA, lilah);
        stage.tap(lilah, CastleSite.FLOWER + 7);
        assertEquals(2, rules().planted(), "that one is taken: the next");
        assertTrue(Arrays.stream(new int[]{1, 6, 8, 13}).anyMatch(n -> rules().bed(n) != EveningRules.BARE));
        stage.tap(lilah, CastleSite.GARDEN, new Spot(c.x() + 40, c.y(), c.z(), 0, 0));
        assertEquals(2, rules().planted());
        Cell corner = BEDS.get(26);
        Cell bush = new Cell(corner.x() + 1, corner.y() + 1, corner.z() + 1); // the bush at the corner hides the bed behind it from whoever comes by the path
        assertEquals(CastleSite.GARDEN, FakeStage.SITE.tap(bush.x(), bush.y(), bush.z()));
        done(CastleActivity.TEA, lilah);
        stage.tap(lilah, CastleSite.GARDEN, new Spot(bush.x() + 0.3, bush.y() + 1, bush.z() + 0.2, 0, 0));
        assertNotEquals(EveningRules.BARE, rules().bed(26), "its top is as good as the bed");
    }

    @Test
    void whatIsCarriedMeanwhileComesFirstAndTheFlowerComesBack() {
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        String flower = hand(lilah);
        Object tea = new Object();
        assertTrue(stage.kit.hands().give(lilah, tea, "castle_food_donut", "Donut", false, () -> { }));
        stage.run(200);
        assertEquals("castle_food_donut", hand(lilah), "nobody takes that out of her hand");
        assertEquals(0, see(lilah, flower), "and nothing points to the garden");
        stage.kit.hands().empty(lilah, tea);
        stage.run(60);
        assertNull(hand(lilah), "not between two cakes");
        stage.run(CastleGarden.BACK);
        assertEquals(flower, hand(lilah));
        assertEquals(1, rules().flowers(lilah.getUniqueId()));
    }

    @Test
    void aFlowerStillInHerHandIsPlantedForHer() {
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", true);
        done(CastleActivity.TEA, lilah);
        done(CastleActivity.BALL, lilah);
        toBed(lilah, 3);
        int all = stage.standing.size();
        stage.leave(lilah);
        assertEquals(2, rules().planted());
        assertEquals(2, see(dad, "castle_sprout"), "he sees them grow");
        assertTrue(stage.standing.size() < all - CastleGarden.SHAPES, "what was shown her is gone with her");
        stage.run(40);
        done(CastleActivity.TEA, dad);
        stage.castleStops();
        assertEquals(3, rules().planted(), "his too, when the castle stops");
        crash();
        assertEquals(3, rules().planted());
    }

    @Test
    void afterACrashTheFlowerIsInHerHandAgain() {
        Player lilah = join("Lilah");
        evening().finished(List.of(lilah), CastleActivity.BALL);
        crash();
        lilah = stage.join("Lilah", true);
        assertNull(hand(lilah), "first the castle");
        stage.run(120);
        assertTrue(hand(lilah).startsWith("castle_flower_"));
        assertTrue(evening().lit(CastleActivity.BALL) && see(lilah, "castle_rose_lit") == 1);
        assertEquals(1, rules().flowers(lilah.getUniqueId()));
    }

    @Test
    void aFullGardenBloomsBecomesFireworksAndLeavesAGoldenBush() {
        Player lilah = join("Lilah");
        for (int i = 0; i < 30; i++) {
            rules().finished(List.of(lilah.getUniqueId()), CastleActivity.TEA, stage.kit.random());
        }
        while (rules().flowers(lilah.getUniqueId()) > 1) {
            rules().plant(lilah.getUniqueId(), rules().planted());
        }
        stage.run(200);
        toBed(lilah, 29);
        assertEquals(29, EveningRules.BEDS - see(lilah, "castle_flower_dark"));
        stage.tap(lilah, CastleSite.FLOWER + 29);
        stage.run(60);
        assertTrue(stage.evening.contains("gold=1") && stage.evening.contains("beds=" + ".".repeat(30)), "written first: " + stage.evening);
        assertEquals(30, see(lilah, "castle_flower_rose") + see(lilah, "castle_flower_daisy") + see(lilah, "castle_flower_tulip")
                + see(lilah, "castle_flower_violet") + see(lilah, "castle_flower_poppy") + see(lilah, "castle_flower_cornflower")
                + see(lilah, "castle_flower_sunflower"), "they all sing");
        assertEquals(0, see(lilah, "castle_golden_rose"));
        stage.run(CastleGarden.BLOOM);
        assertTrue(fireworks() >= 6);
        assertEquals(1, see(lilah, "castle_golden_rose"));
        assertEquals(0, stage.sees(lilah).stream().filter(s -> s.startsWith("castle_flower")).count(), "and the beds begin again");
        stage.where.put(lilah, FakeStage.SITE.bushes().get(0).plus(1.5, 0, 0));
        stage.run(20);
        stage.tap(lilah, "goldbush:0");
        assertTrue(stage.sounds().contains("block.note_block.harp"));
        stage.leave(lilah);
        lilah = stage.join("Lilah", true);
        stage.run(20);
        assertEquals(1, see(lilah, "castle_golden_rose"), "for ever");
    }

    /** Three flowers and three quick taps, as she comes out of tea, a ball and a hunt: three grow. */
    @Test
    void sheTapsThreeBedsInTwoSecondsAndThreeFlowersGrow() {
        Player lilah = join("Lilah");
        for (CastleActivity a : List.of(CastleActivity.TEA, CastleActivity.BALL, CastleActivity.BALL)) {
            done(a, lilah);
        }
        toBed(lilah, 13);
        stage.run(200);
        for (int n : new int[]{13, 14, 7}) {
            assertTrue(see(lilah, "castle_flower_dark") >= CastleGarden.SHAPES - 2, "she is shown where they go all the while");
            stage.tap(lilah, CastleSite.FLOWER + n);
            stage.run(2);
        }
        assertEquals(3, rules().planted());
        assertEquals(1, see(lilah, "castle_tiara"), "nobody tells her now what would bring a flower: only the hall's window does");
        stage.run(60);
        for (int n : new int[]{13, 14, 7}) {
            assertNotEquals(EveningRules.BARE, rules().bed(n), "each where she tapped: " + n);
        }
        assertNull(hand(lilah));
        assertEquals(0, see(lilah, "castle_flower_dark"));
        stage.tap(lilah, CastleSite.FLOWER + 0);
        assertEquals(1, see(lilah, "castle_flower_dark"), "now she has none, and is told");
    }

    /** The same bed tapped again and again takes one flower; and a cake in the hand isn't a flower. */
    @Test
    void theNextFlowerGoesNowhereSheDidntMean() {
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        done(CastleActivity.BALL, lilah);
        toBed(lilah, 13);
        stage.run(200);
        stage.tap(lilah, CastleSite.FLOWER + 13);
        stage.tap(lilah, CastleSite.FLOWER + 13);
        assertEquals(1, rules().planted());
        assertTrue(stage.kit.hands().give(lilah, this, "castle_food_donut", "Donut", true, () -> { }));
        stage.run(30);
        stage.tap(lilah, CastleSite.FLOWER + 14);
        assertEquals(1, rules().planted());
        assertEquals(1, see(lilah, "castle_tiara"), "she has a flower: nothing but the cake is in the way");
        assertEquals(0, see(lilah, "castle_flower_dark"));
        stage.kit.hands().empty(lilah, this);
        stage.run(CastleGarden.BACK + 20);
        stage.tap(lilah, CastleSite.FLOWER + 14);
        assertEquals(2, rules().planted());
    }

    /** She goes to bed with the thirtieth flower in her hand: the garden she planted waits until she has seen it. */
    @Test
    void theGardenDoesNotBloomBehindTheWelcome() {
        stage.evening = "roses=;rung=0;day=;boxes=0;gifts=0;gold=0;beds=" + "abcdefg".repeat(4) + "a.;owed=";
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        stage.leave(lilah);
        assertTrue(rules().full() && rules().gold() == 0);
        lilah = stage.join("Lilah", true);
        stage.run(CastleGarden.GREETING - 25);
        assertTrue(rules().full(), "she has only just come");
        assertEquals(30, stage.sees(lilah).stream().filter(s -> s.startsWith("castle_flower_")).count(), "and sees all thirty");
        stage.run(50);
        assertEquals(1, rules().gold());
        stage.run(CastleGarden.BLOOM + 40);
        assertEquals(1, see(lilah, "castle_golden_rose"));
        stage.evening = null;
    }

    @Test
    void theGardenStandsOnlyWhileItCanBeSeenAndHasBoxesOnlyNearSomebody() {
        Player lilah = join("Lilah");
        for (int i = 0; i < 20; i++) {
            rules().finished(List.of(lilah.getUniqueId()), CastleActivity.TEA, stage.kit.random());
        }
        rules().plantAll(lilah.getUniqueId());
        stage.run(20);
        long boxes = stage.count(TapBox.class);
        assertEquals(20, stage.sees(lilah).stream().filter(s -> s.startsWith("castle_flower")).count());
        toBed(lilah, 0);
        long near = stage.count(TapBox.class) - boxes;
        assertTrue(near >= 4 && near < 20, "those she can reach: " + near);
        to(lilah, "tea_room");
        stage.run(200);
        assertEquals(0, stage.sees(lilah).stream().filter(s -> s.startsWith("castle_flower")).count(), "nobody sees it from in here");
        to(lilah, "balcony");
        assertEquals(20, stage.sees(lilah).stream().filter(s -> s.startsWith("castle_flower")).count(), "from up here she does");
    }

    // ---- the bell ------------------------------------------------------------------------------------------------------------------

    @Test
    void theBellBeforeItsTimeShowsWhatItTakes() {
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        to(lilah, "balcony");
        stage.tap(lilah, CastleSite.BELL);
        assertTrue(stage.sounds().contains("bell"), "it rings all the same");
        assertEquals(2, see(lilah, "castle_rose_lit"), "one of three");
        assertEquals(4, see(lilah, "castle_rose"));
        assertEquals(0, fireworks());
        assertEquals(List.of(1L, 2L, 2L), List.of(see(lilah, "castle_teapot"), see(lilah, "castle_note"), see(lilah, "castle_tiara")),
                "a ball and a tiara it still takes: in the row, and in the hall's window");
        stage.run(80);
        assertEquals(2, see(lilah, "castle_note"), "long enough to be looked at");
        stage.run(40);
        assertEquals(List.of(1L, 1L), List.of(see(lilah, "castle_rose_lit"), see(lilah, "castle_note")));
    }

    /** Where a ray from her eyes meets a box that means {@code BELL}, or {@code null}. */
    private boolean hitsTheBell(Spot eye, Spot target) {
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof TapBox b && s.at.from(bell()) < 0.01) {
                for (double t = 0; t <= 1.3; t += 0.005) {
                    double x = eye.x() + (target.x() - eye.x()) * t - s.at.x();
                    double y = eye.y() + (target.y() - eye.y()) * t - s.at.y();
                    double z = eye.z() + (target.z() - eye.z()) * t - s.at.z();
                    if (Math.abs(x) <= b.width() / 2 && Math.abs(z) <= b.width() / 2 && y >= 0 && y <= b.height()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static Spot bell() {
        Cell c = FakeStage.SITE.cell("bell");
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, 0, 0);
    }

    /** What hops over the bell is as good as the bell: she taps what she sees. */
    @Test
    void theBigPictureOverTheBellIsTheBell() {
        Player lilah = join("Lilah");
        for (CastleActivity a : CastleActivity.values()) {
            done(a, lilah);
        }
        stage.run(90);
        assertFalse(hitsTheBell(bell().plus(-2, 1.62, -1), bell()), "nothing to tap stands up there while nobody is there");
        to(lilah, "balcony");
        Spot sign = null;
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown d && "hcm:castle_bell".equals(d.model())) {
                sign = s.at.plus(0, d.sy() / 2, 0);
            }
        }
        Spot floor = FakeStage.SITE.spot("balcony");
        for (double[] from : new double[][]{{0, 0}, {-2, 0}, {-1.5, -1.5}, {0.8, -1}, {1.3, 0.7}}) {
            Spot eye = floor.plus(from[0], 1.62, from[1]);
            assertTrue(hitsTheBell(eye, sign), "the picture's middle, from " + eye);
            assertTrue(hitsTheBell(eye, bell().plus(0, 0.5, 0)), "and the bell itself");
        }
        assertTrue(floor.plus(1.2, 0, 0.45).from(bell()) > 0.6, "her eyes are never in it where she can stand");
        to(lilah, "hall");
        assertFalse(hitsTheBell(bell().plus(-2, 1.62, -1), bell()));
    }

    /** Dad was first at the bell and Lilah still on the stair; and once more, and once more. */
    @Test
    void theShowCanBeHadAgainButOnlyOnePresent() {
        Player dad = join("Dad");
        Player lilah = stage.join("Lilah", true);
        ready(dad);
        stage.tap(dad, CastleSite.BELL);
        stage.run(CastleEvening.SHOW + 40);
        long shots = fireworks();
        to(lilah, "balcony");
        stage.tap(lilah, CastleSite.BELL);
        assertEquals(shots + 1, fireworks(), "the animals are still there: a little star");
        stage.run(CastleEvening.ALL);
        assertEquals(1, see(lilah, "castle_bell"), "it can be rung again");
        for (int i = 0; i < 2; i++) {
            stage.heard.clear();
            stage.tap(lilah, CastleSite.BELL);
            stage.run(100);
            assertEquals(6, stage.standing.values().stream().filter(s -> s.body != null).count(), "the animals too");
            assertEquals(0, see(lilah, "castle_bell"));
            stage.run(CastleEvening.SHOW - 100);
            assertTrue(fireworks() > 25 && stage.sounds().contains(Tune.Voice.BELL.sound()), "all of it");
            assertEquals(1, rules().boxes(), "and no other present");
            assertEquals(1, see(lilah, "castle_giftbox"));
            stage.run(CastleEvening.ALL);
        }
        assertTrue(rules().rung());
    }

    /** Down before the balcony, over their heads and in through the door; and whoever is elsewhere hears it. */
    @Test
    void thePresentComesWhereSheIsLooking() {
        Player lilah = join("Lilah");
        ready(lilah);
        stage.tap(lilah, CastleSite.BELL);
        stage.run(CastleEvening.SHOW - 2);
        assertEquals(0, see(lilah, "castle_giftbox"));
        Spot b = FakeStage.SITE.spot("balcony");
        boolean before = false;
        boolean over = false;
        for (int t = 0; t < TowerGifts.COMES + 30; t++) {
            stage.run(1);
            for (FakeStage.Standing s : stage.standing.values()) {
                if (s.thing instanceof Shown d && "hcm:castle_giftbox".equals(d.model())) {
                    before |= s.at.z() > b.z() + 2 && Math.abs(s.at.x() - b.x()) < 1 && s.at.y() - b.y() < 3;
                    over |= Math.abs(s.at.z() - b.z()) < 0.5 && s.at.y() - b.y() >= 2;
                    if (Math.abs(s.at.z() - b.z()) < 3 && s.at.z() < b.z() + 1) { // on the balcony and in the door
                        assertTrue(s.at.y() - b.y() > 1.95 && d.sx() < 0.7, "in nobody's face: " + s.at + " " + d.sx());
                    }
                }
            }
            if (t == 20) {
                stage.tap(lilah, "giftbox");
                t += 11;
            }
        }
        assertTrue(before && over);
        Cell c = FakeStage.SITE.cell("gift_box");
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof Shown d && "hcm:castle_giftbox".equals(d.model())
                && s.at.x() == c.x() + 0.5 && s.at.y() == c.y() && s.at.z() == c.z() + 0.5), "it stands where it is opened");
        stage.run(20 - (int) (stage.now / 50) % 20 + 12); // between two hops of its lid
        List<Shown> parts = stage.standing.values().stream().filter(s -> s.thing instanceof Shown d && d.model() != null
                && d.model().startsWith("hcm:castle_gift") && s.at.z() == c.z() + 0.5).map(s -> (Shown) s.thing).toList();
        assertEquals(2, parts.size());
        assertEquals(parts.get(0).sx(), parts.get(1).sx(), 1e-9);
        assertTrue(parts.get(0).sx() > 1.3 && Math.max(parts.get(0).up(), parts.get(1).up()) > 0.9, "as big as she is, with its lid on");
        stage.tap(lilah, "giftbox");
        stage.tap(lilah, "giftbox");
        assertEquals(0, rules().gifts(), "a tap while it was in the air was none");
        stage.tap(lilah, "giftbox");
        assertEquals(1, rules().gifts());
    }

    /** After the present there is only going home, and that has a picture and an end. */
    @Test
    void afterThePresentTheLittleHouseShowsTheWayAndSheMayComeStraightBack() {
        Player dad = join("Dad");
        Player lilah = stage.join("Lilah", true);
        ready(lilah);
        assertEquals("castle_bell", evening().last());
        stage.tap(lilah, CastleSite.BELL);
        assertNull(evening().last(), "first the fireworks");
        stage.run(CastleEvening.ALL + 40);
        assertEquals("castle_gift", evening().last());
        assertEquals(0, see(lilah, "castle_house"));
        for (int k = 0; k < 3; k++) {
            stage.tap(lilah, "giftbox");
        }
        assertNull(evening().last());
        stage.run(200);
        assertEquals("castle_house", evening().last());
        assertEquals(1, see(lilah, "castle_house"), "over the bed");
        to(lilah, "hall");
        assertEquals(0, see(lilah, "castle_house"));

        stage.leave(lilah);
        assertTrue(rules().rung(), "Dad is still at it");
        lilah = stage.join("Lilah", true);
        assertTrue(!rules().rung() && rules().roses().isEmpty() && stage.evening.contains("roses=;rung=0"), "a new evening for her");
        assertEquals(18000L, stage.skies.get(lilah.getUniqueId()), "it is still night");
        long last = 18000;
        for (int i = 0; i < 70; i++) { // and the sun comes up
            stage.run(2);
            long now = (stage.skies.get(dad.getUniqueId()) + 6000) % 24000;
            assertTrue(now >= (last + 6000) % 24000 || last >= 18000, last + " " + now);
            last = stage.skies.get(dad.getUniqueId());
        }
        assertEquals(List.of(1000L, 1000L), List.of(stage.skies.get(lilah.getUniqueId()), stage.skies.get(dad.getUniqueId())));
        assertEquals(0, see(lilah, "castle_rose_lit"));
        done(CastleActivity.TEA, lilah);
        assertEquals(1, see(lilah, "castle_rose_lit"), "tea lights a rose again");
    }

    /** Whoever comes back while the present is still shut opens it first, and then the next evening begins. */
    @Test
    void theNextEveningWaitsForThePresentAndForTheShow() {
        Player dad = join("Dad");
        Player lilah = stage.join("Lilah", true);
        ready(lilah);
        stage.leave(lilah);
        to(dad, "balcony");
        stage.tap(dad, CastleSite.BELL);
        lilah = stage.join("Lilah", true);
        stage.run(CastleEvening.ALL + 100);
        assertTrue(rules().rung() && rules().boxes() == 1);
        to(lilah, "tower_room");
        for (int k = 0; k < 3; k++) {
            stage.tap(lilah, "giftbox");
        }
        stage.run(60);
        assertTrue(rules().rung(), "it is turning before her");
        stage.run(100);
        assertFalse(rules().rung());
        assertEquals(1, rules().gifts());
    }

    /** It is Dad who is looking for a jewel, or doesn't know that he is to tap the pedestal: her tea has its rose all the same. */
    @Test
    void nobodysRoseWaitsForSomebodyElse() {
        stage.add(new CastleRoom() {
            @Override
            public boolean busy() {
                return true;
            }

            @Override
            public CastleActivity activity() {
                return CastleActivity.TIARA;
            }
        });
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", true);
        evening().finished(List.of(dad), CastleActivity.TIARA);
        evening().finished(List.of(lilah), CastleActivity.TEA);
        stage.run(80);
        assertTrue(hand(lilah) != null && see(lilah, "castle_rose_lit") > 0);
        assertNull(hand(dad), "his comes with his crown");
        evening().finished(List.of(lilah), CastleActivity.BALL);
        stage.run(CastleEvening.PATIENCE + CastleEvening.ROSES);
        assertFalse(evening().calls(), "the bell lets everybody finish");
        stage.run(CastleEvening.HUSH);
        assertTrue(evening().calls(), "but not for ever");
    }

    @Test
    void aWholeEveningEndsWithFireworksAndAPresent() {
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", false);
        stage.run(100);
        done(CastleActivity.BALL, lilah, dad);
        done(CastleActivity.TIARA, lilah);
        assertFalse(evening().calls());
        assertEquals(0, stage.heard.stream().filter(h -> h.what().equals("block.bell.use")).count());
        evening().finished(List.of(lilah), CastleActivity.TEA);
        stage.run(20);
        assertFalse(evening().calls(), "first the rose");
        stage.run(200);
        assertTrue(evening().calls() && evening().brings(), "the bell tolls by itself");
        assertTrue(stage.heard.stream().filter(h -> h.what().equals("block.bell.use")).count() >= 6, "both hear it");
        stage.run(200);
        assertEquals(18000L, stage.skies.get(lilah.getUniqueId()), "a night full of stars");
        assertEquals("castle_bell", evening().upstairs());

        to(lilah, "balcony");
        stage.walk(dad, 20.5, 16, 72);
        stage.tap(lilah, CastleSite.BELL);
        assertTrue(stage.evening.contains("rung=1") && stage.evening.contains("boxes=1"), "written before the first rocket");
        stage.run(100);
        assertEquals(6, stage.standing.values().stream().filter(s -> s.body != null).count(), "the animals ride up");
        for (FakeStage.Heard h : stage.heard) {
            if (h.what().equals("firework")) {
                double high = h.at().y() - FakeStage.SITE.spot("balcony").y();
                assertTrue(high >= 3 && high < 12 && h.at().from(FakeStage.SITE.spot("balcony")) > 14, "at her eyes, not in them: " + h);
            }
        }
        assertEquals(0, see(lilah, "castle_giftbox"), "the present comes after them");
        stage.tap(lilah, CastleSite.BELL);
        assertTrue(stage.evening.contains("boxes=1"), "ringing again brings no other");
        stage.run(CastleEvening.SHOW + TowerGifts.COMES);
        assertTrue(fireworks() > 25, fireworks() + " fireworks");
        assertEquals(1, see(lilah, "castle_giftbox"));
        assertEquals("castle_gift", evening().upstairs());
        assertEquals(1, see(lilah, "castle_gift"), "over the balcony's door");
        stage.run(CastleEvening.LINGER + 100);
        assertEquals(0, stage.standing.values().stream().filter(s -> s.body != null).count(), "the animals went to bed");

        to(lilah, "tower_room");
        stage.tap(lilah, "giftbox");
        stage.tap(lilah, "giftbox");
        assertEquals(0, rules().gifts(), "it wobbles, and wobbles");
        stage.tap(lilah, "giftbox");
        assertTrue(stage.evening.contains("gifts=1") && stage.evening.contains("boxes=0"), "pop: written down at once");
        stage.run(20);
        assertEquals(List.of(0L, 0L, 1L), List.of(see(lilah, "castle_giftbox"), see(lilah, "castle_giftlid"), see(lilah, "castle_music_box")));
        assertNull(evening().upstairs());
        stage.run(TowerGifts.SHOWN + 40);
        assertEquals(1, see(lilah, "castle_music_box"));
        assertEquals(1, see(lilah, "castle_dancer"));
        assertTrue(stage.sounds().contains(Tune.Voice.CHIME.sound()), "and it plays, all by itself");

        stage.leave(lilah);
        assertTrue(evening().rules().rung(), "he is still there: it is the same evening");
        stage.leave(dad);
        assertEquals(0, rules().roses().size(), "the next evening begins");
        assertTrue(stage.standing.isEmpty() && stage.skies.isEmpty());
        crash();
        lilah = join("Lilah");
        assertEquals(1000L, stage.skies.get(lilah.getUniqueId()));
        assertEquals(1, rules().gifts());
    }

    @Test
    void aBellNobodyRangWaitsForThemAndCalls() {
        Player lilah = join("Lilah");
        for (CastleActivity a : CastleActivity.values()) {
            done(a, lilah);
        }
        stage.leave(lilah);
        stage.day++;
        crash();
        lilah = stage.join("Lilah", true);
        assertEquals(18000L, stage.skies.get(lilah.getUniqueId()));
        stage.run(20);
        assertEquals(3, see(lilah, "castle_rose_lit"));
        stage.run(120);
        assertTrue(evening().calls(), "it calls again");
        to(lilah, "balcony");
        stage.run(400);
        stage.tap(lilah, CastleSite.BELL);
        assertTrue(rules().rung() && rules().boxes() == 1);
    }

    @Test
    void aSecondEveningOnTheSameDayHasNoBox() {
        for (int i = 0; i < 2; i++) {
            Player lilah = join("Lilah");
            ready(lilah);
            assertEquals(i == 0, evening().brings());
            stage.tap(lilah, CastleSite.BELL);
            stage.run(CastleEvening.SHOW + 140);
            assertTrue(fireworks() > 25 * (i + 1), "but fireworks");
            to(lilah, "tower_room");
            assertEquals(i == 0 ? 1 : 0, see(lilah, "castle_giftbox"));
            for (int k = 0; k < 3; k++) {
                stage.tap(lilah, "giftbox");
            }
            stage.run(200);
            assertEquals(1, rules().gifts());
            stage.leave(lilah);
        }
        evening().gifts(0);
        Player lilah = join("Lilah");
        ready(lilah);
        assertTrue(evening().brings(), "what Dad's trying out used is put back");
    }

    // ---- the tower room ----------------------------------------------------------------------------------------------------------------

    @Test
    void everyGiftDoesWhatItCanAndCanBeTappedAgainAndAgain() {
        evening().gifts(5);
        Player lilah = join("Lilah");
        to(lilah, "tower_room");
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.containsAll(List.of("castle_music_box", "castle_dancer", "castle_basket", "castle_star_lamp", "castle_rocking_horse",
                "castle_snow_globe")), sees.toString());
        int before = stage.standing.size();
        List<String> heard = List.of("block.note_block.chime", "entity.cat.purr", "block.beacon.activate", "entity.horse.gallop", "SNOWFLAKE");
        for (int n = 0; n < 5; n++) {
            stage.heard.clear();
            stage.tap(lilah, "gift:" + n);
            for (int k = 0; k < 6; k++) {
                stage.tap(lilah, "gift:" + n);
            }
            if (n == 2) {
                assertTrue(see(lilah, "castle_star") > 10, "the ceiling is full of stars");
            }
            stage.run(TowerGifts.PLAYS[n] + 30);
            assertTrue(stage.sounds().contains(heard.get(n)), n + ": " + stage.sounds());
            assertEquals(before, stage.standing.size(), "and then it is as it was: " + n);
        }
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown d && d.model() != null && d.model().contains("rocking")) {
                assertEquals(0, s.at.pitch(), 1e-6, "it stands still again");
            }
        }
        to(lilah, "hall");
        stage.run(400);
        assertEquals(0, see(lilah, "castle_snow_globe"), "nobody is up there");
    }

    /** One tap and she is up; it gallops until she has had enough, and she stands beside it again. */
    @Test
    void sheRidesTheRockingHorse() {
        evening().gifts(5);
        Player lilah = join("Lilah");
        Player dad = stage.join("Dad", true);
        to(lilah, "tower_room");
        to(dad, "tower_room");
        UUID id = lilah.getUniqueId();
        Cell c = FakeStage.SITE.gifts().get(1);
        Spot floor = new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, 0, 0);
        stage.tap(lilah, "gift:3");
        assertTrue(stage.sits(id) && stage.seats.get(id).from(floor) < 0.3 && stage.seats.get(id).y() - floor.y() > 0.7);
        stage.tap(dad, "gift:3");
        assertEquals(1, stage.seats.size(), "one at a time");
        stage.run(60);
        Spot one = stage.seats.get(id);
        stage.run(5);
        assertNotEquals(one, stage.seats.get(id), "it carries her along");
        stage.run(TowerGifts.RIDE - 90);
        assertTrue(stage.sits(id), "a good long ride");
        stage.run(250);
        assertFalse(stage.sits(id), "and then down");
        assertTrue(stage.where(lilah).from(floor) > 1 && stage.where(lilah).from(floor) < 2 && stage.where(lilah).y() == floor.y());
        stage.tap(lilah, "gift:3");
        stage.run(30);
        stage.seats.remove(id); // she crouches
        stage.run(2);
        assertEquals(floor.y(), stage.where(lilah).y(), 1e-6);
        assertTrue(stage.where(lilah).from(floor) > 1, "beside it, not in it");
        stage.tap(lilah, "gift:3");
        assertTrue(stage.sits(id));
        stage.leave(lilah); // FakeStage says so when she still sits
        stage.tap(dad, "gift:3");
        assertTrue(stage.sits(dad.getUniqueId()));
        stage.castleStops();
        assertTrue(stage.seats.isEmpty() && stage.standing.isEmpty());
        evening().gifts(3);
        lilah = join("Lilah");
        to(lilah, "tower_room");
        stage.tap(lilah, "gift:3");
        assertTrue(stage.seats.isEmpty(), "there is none yet");
    }

    /** Every box there can be: five gifts, eight golden bushes, and then flowers. */
    @Test
    void thereIsAlwaysSomethingInTheBox() {
        evening().gifts(4);
        for (int i = 0; i < 11; i++) {
            stage.day++;
            Player lilah = join("Lilah");
            ready(lilah);
            stage.tap(lilah, CastleSite.BELL);
            stage.run(CastleEvening.SHOW + 140);
            to(lilah, "tower_room");
            int flowers = rules().flowers(lilah.getUniqueId());
            for (int k = 0; k < 3; k++) {
                stage.tap(lilah, "giftbox");
            }
            stage.run(160);
            assertEquals(0, see(lilah, "castle_giftbox"));
            assertEquals(5, rules().gifts());
            if (i >= 1) {
                assertEquals(Math.min(8, i), see(lilah, "castle_golden_rose"), "she can see it from up here");
            }
            assertEquals(flowers + (i > 8 ? 1 : 0), rules().flowers(lilah.getUniqueId()));
            stage.leave(lilah);
        }
        assertEquals(8, rules().gold());
    }

    @Test
    void aPresentLeftInTheMiddleIsStillThere() {
        Player lilah = join("Lilah");
        ready(lilah);
        stage.tap(lilah, CastleSite.BELL);
        stage.run(60);
        crash(); // in the middle of the fireworks
        lilah = join("Lilah");
        assertEquals(1000L, stage.skies.get(lilah.getUniqueId()), "that evening is over");
        to(lilah, "tower_room");
        assertEquals(1, see(lilah, "castle_giftbox"), "and its present is there");
        stage.tap(lilah, "giftbox");
        stage.tap(lilah, "giftbox");
        to(lilah, "hall");
        stage.run(300);
        to(lilah, "tower_room");
        stage.tap(lilah, "giftbox");
        assertEquals(0, rules().gifts(), "shut again: three taps");
        stage.tap(lilah, "giftbox");
        stage.tap(lilah, "giftbox");
        crash(); // it has just gone pop
        lilah = join("Lilah");
        to(lilah, "tower_room");
        assertEquals(List.of(1L, 0L), List.of(see(lilah, "castle_music_box"), see(lilah, "castle_giftbox")));
    }

    // ---- what is kept --------------------------------------------------------------------------------------------------------------------

    @Test
    void aDatabaseThatFailsLosesNothingAndIsNeverWrittenOver() {
        stage.evening = "roses=ball;rung=0;day=;boxes=0;gifts=3;gold=1;beds=ab;owed=";
        String was = stage.evening;
        stage.storeBroken = true;
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        assertEquals(was, stage.evening);
        stage.storeBroken = false;
        stage.run(40);
        assertTrue(stage.evening.contains("roses=tea,ball") && stage.evening.contains("gifts=3") && stage.evening.contains("beds=ab"),
                "both together: " + stage.evening);
        assertEquals(1, rules().flowers(lilah.getUniqueId()));
        stage.storeBroken = true;
        done(CastleActivity.TIARA, lilah);
        assertFalse(stage.evening.contains("tiara"));
        stage.storeBroken = false;
        stage.run(20);
        assertTrue(stage.evening.contains("tiara"), "tried again every second");
        int written = stage.written;
        stage.run(200);
        assertEquals(written, stage.written, "and only when there is something to write");
    }

    /** The database is full just as the last of them goes home: it is written when it can be, with nobody there; and it is said. */
    @Test
    void anEveningThatCouldNotBeSavedIsSavedWhenNobodyIsThereAndTheLogSaysSo() {
        Player lilah = join("Lilah");
        done(CastleActivity.TEA, lilah);
        assertTrue(stage.logged.isEmpty());
        stage.storeBroken = true;
        done(CastleActivity.BALL, lilah);
        assertTrue(evening().words().contains("NOT SAVED"), evening().words());
        stage.leave(lilah);
        assertEquals(1, stage.logged.size(), "once, not every second: " + stage.logged);
        assertTrue(stage.logged.get(0).startsWith("WARNING Rosebell Castle"));
        String was = stage.evening;
        stage.run(100);
        assertEquals(was, stage.evening);
        evening().wake(); // a reload in between
        stage.storeBroken = false;
        stage.run(20);
        assertTrue(stage.evening.contains("roses=tea,ball"), stage.evening);
        assertEquals(2, stage.logged.size());
        assertTrue(stage.logged.get(1).startsWith("INFO"));
        assertFalse(evening().words().contains("NOT SAVED"));
        int written = stage.written;
        stage.run(200);
        assertEquals(written, stage.written, "and then nothing runs");
        crash();
        assertEquals(2, rules().planted());
        stage.storeBroken = true;
        stage.logged.clear();
        evening().wake();
        assertTrue(evening().words().contains("can't be read"), evening().words());
        assertEquals(1, stage.logged.size());
    }

    /** The server may stop at any tick of a whole evening: nothing is there twice, and nothing is gone. */
    @Test
    void aRestartAtAnyMomentNeitherRepeatsNorLosesAnything() {
        for (int at = 0; at < 900; at += 13) {
            stage = new FakeStage(at);
            Player lilah = join("Lilah");
            UUID id = lilah.getUniqueId();
            evening().finished(List.of(lilah), CastleActivity.BALL);
            evening().finished(List.of(lilah), CastleActivity.TIARA);
            evening().finished(List.of(lilah), CastleActivity.TEA);
            stage.where.put(lilah, FakeStage.SITE.spot("balcony"));
            boolean rang = false;
            int opened = 0;
            for (int t = 0; t < at; t += 13) {
                stage.run(13);
                if (t > 150 && !rang) {
                    stage.taps.press(lilah, CastleSite.BELL, stage.where(lilah), null, stage.now);
                    rang = true;
                }
                if (t > 650 && opened < 3) {
                    stage.taps.press(lilah, "giftbox", stage.where(lilah), null, stage.now + opened * 1000L);
                    opened++;
                }
            }
            crash();
            EveningRules r = rules();
            assertEquals(3, r.flowers(id) + r.planted(), "at " + at);
            assertEquals(rang ? 0 : 3, r.roses().size(), "the bell was rung: the next evening");
            assertFalse(r.rung());
            assertEquals(rang ? 1 : 0, r.boxes() + r.gifts());
            assertEquals(opened == 3 ? 1 : 0, r.gifts());
            join("Lilah");
        }
    }

    @Test
    void nothingStandsWhereSheWalksInTheTowerRoom() {
        evening().gifts(5);
        Player lilah = join("Lilah");
        to(lilah, "tower_room");
        for (int i = 0; i < 2; i++) { // no two boxes to tap in the way of each other
            List<FakeStage.Standing> boxes = stage.standing.values().stream().filter(s -> s.thing instanceof TapBox
                    && FakeStage.SITE.area(s.at.x(), s.at.y(), s.at.z()) == Area.TOWER_ROOM).toList();
            assertEquals(6 + i, boxes.size(), "the gifts, the bell, and the present");
            for (FakeStage.Standing a : boxes) {
                for (FakeStage.Standing b : boxes) {
                    double wide = (((TapBox) a.thing).width() + ((TapBox) b.thing).width()) / 2;
                    assertTrue(a == b || Math.abs(a.at.x() - b.at.x()) >= wide || Math.abs(a.at.z() - b.at.z()) >= wide, a.at + " " + b.at);
                }
            }
            ready(lilah);
            stage.tap(lilah, CastleSite.BELL);
            stage.run(CastleEvening.SHOW + 160);
        }
        for (int k = 0; k < 3; k++) {
            stage.tap(lilah, "giftbox");
        }
        stage.run(CastleEvening.ALL);
        Spot bed = FakeStage.SITE.spot("bed");
        int beside = 0;
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof TapBox && s.at.from(bed) < 3) {
                beside++;
            }
        }
        assertEquals(1, beside, "the little house over it, and nothing else to tap within reach of the bed's own tap");
    }

    @Test
    void theAdminsWordsSayWhatIsSo() {
        assertTrue(CastleAdmin.gifts(null, new String[]{"gifts"}, "it is off").contains("it is off"));
        assertTrue(CastleAdmin.gifts(evening(), new String[]{"gifts"}, "").contains("&f0&7 of its 5"));
        assertEquals(CastleAdmin.HELP.get(2), CastleAdmin.gifts(evening(), new String[]{"gifts", "6"}, ""));
        assertTrue(CastleAdmin.gifts(evening(), new String[]{"gifts", "3"}, "").contains("&f3&7"));
        assertTrue(stage.evening.contains("gifts=3"));
        assertEquals("evening: roses lit none; garden 0/30 flowers, 0/8 golden bushes; tower room 3/5 gifts", evening().words());
        Player lilah = join("Lilah");
        ready(lilah);
        assertTrue(evening().words().contains("tea, ball, tiara (the bell waits)") && evening().words().contains("3 to plant"),
                evening().words());
    }
}
