package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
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

    @Test
    void theRoseWaitsForTheActivitysOwnShow() {
        boolean[] on = {true};
        stage.add(new CastleRoom() {
            @Override
            public boolean busy() {
                return on[0];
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
        assertTrue(see(lilah, "castle_flower_dark") == 1 && see(lilah, "castle_teapot") == 1, "a tea party brings a flower");
        stage.run(80);
        assertTrue(see(lilah, "castle_flower_dark") == 0 && see(lilah, "castle_teapot") == 0);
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
        stage.run(80);
        assertEquals(1, see(lilah, "castle_rose_lit"));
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
        stage.run(CastleEvening.SHOW);
        assertTrue(fireworks() > 25, fireworks() + " fireworks");
        assertEquals(1, see(lilah, "castle_giftbox"));
        assertEquals("castle_gift", evening().upstairs());
        assertEquals(1, see(lilah, "castle_gift"), "over the balcony's door");
        stage.run(CastleEvening.LINGER + 100);
        assertEquals(0, stage.standing.values().stream().filter(s -> s.body != null).count(), "the animals went to bed");

        to(lilah, "tower_room");
        long shots = fireworks();
        stage.tap(lilah, CastleSite.BELL);
        assertEquals(shots + 1, fireworks(), "one more, for a good night");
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
            stage.run(CastleEvening.SHOW + 40);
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

    /** Every box there can be: five gifts, eight golden bushes, and then flowers. */
    @Test
    void thereIsAlwaysSomethingInTheBox() {
        evening().gifts(4);
        for (int i = 0; i < 11; i++) {
            stage.day++;
            Player lilah = join("Lilah");
            ready(lilah);
            stage.tap(lilah, CastleSite.BELL);
            stage.run(CastleEvening.SHOW + 40);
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
            assertEquals(5 + i, boxes.size());
            for (FakeStage.Standing a : boxes) {
                for (FakeStage.Standing b : boxes) {
                    double wide = (((TapBox) a.thing).width() + ((TapBox) b.thing).width()) / 2;
                    assertTrue(a == b || Math.abs(a.at.x() - b.at.x()) >= wide || Math.abs(a.at.z() - b.at.z()) >= wide, a.at + " " + b.at);
                }
            }
            ready(lilah);
            stage.tap(lilah, CastleSite.BELL);
            stage.run(CastleEvening.SHOW + 60);
        }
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
