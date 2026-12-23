package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every room of the castle together, as {@link Castle} makes them ({@link Castle#rooms(CastleKit,
 * java.util.function.LongSupplier)}), on one stage: no two answer the same tap, and whatever a few visitors do for some
 * minutes, in whatever order, no room throws (which would switch the castle off) and nothing is left standing, however it
 * ends. A new activity is in this test the day it is in the castle.
 */
class CastleRoomsTest {

    private static FakeStage castle(long seed) {
        FakeStage stage = new FakeStage(seed);
        stage.rooms.clear();
        stage.rooms.addAll(Castle.rooms(stage.kit, () -> stage.now));
        return stage;
    }

    @Test
    void noTwoRoomsAnswerTheSameTap() {
        assertDoesNotThrow(() -> castle(1));
    }

    @Test
    void theCastleMayStopBeforeAnybodyCameAndTwice() {
        FakeStage stage = castle(1);
        stage.castleStops();
        stage.castleStops();
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void whateverVisitorsDoNothingBreaksAndNothingIsLeft() {
        List<String> keys = new ArrayList<>(new java.util.TreeSet<>(FakeStage.SITE.taps().values()));
        for (int i = 0; i < 3; i++) {
            keys.add("frog:" + i);
        }
        for (int i = 0; i < 4; i++) {
            keys.add(RoyalBall.DANCER + i);
        }
        keys.add(RoyalBall.FLOOR);
        for (CastleActivity a : CastleActivity.values()) {
            for (int i = 0; i < 3; i++) {
                keys.add("level." + a.id() + ":" + i);
            }
        }
        for (int i = 0; i < TeaRules.BELLS; i++) {
            keys.add(TeaParty.TEABELL + i);
        }
        for (int i = 0; i < TeaRules.SEATS; i++) {
            keys.add(TeaParty.PLACE + i);
        }
        keys.add(TeaParty.TEACAKE);
        keys.addAll(List.of("mirror", "unicorn", "hostess", "jewelbox", "parrot", "giftbox", "giftbox", "goldbush:0", "goldbush:7"));
        for (int i = 0; i < EveningRules.GIFTS; i++) {
            keys.add("gift:" + i);
        }
        // the places worth standing in: every room's middle, and the tea room and the dance floor more often
        List<String> spots = List.of("hall", "tea_room", "tea_room", "ballroom", "ballroom", "gallery", "tower_room",
                "balcony");
        int[] most = new int[2];
        for (long seed = 0; seed < 60; seed++) {
            FakeStage stage = castle(seed);
            Random r = new Random(seed);
            if (seed % 3 == 0) { // a castle they have come to for months: everything there can be
                stage.evening = "roses=tea,ball;rung=0;day=;boxes=2;gifts=5;gold=8;beds=" + "abcdefg".repeat(4) + "a.;owed=";
            }
            List<String> names = new ArrayList<>(List.of("Lilah", "Dad", "Gran"));
            for (int i = 0; i < 250; i++) {
                stage.wishTapped = r.nextInt(8);
                if (stage.players.isEmpty() || !names.isEmpty() && r.nextInt(25) == 0) {
                    stage.join(names.remove(0), r.nextBoolean());
                }
                Player p = stage.players.get(r.nextInt(stage.players.size()));
                if (r.nextInt(40) == 0) { // as if it had been played
                    stage.kit.evening().finished(List.of(p), CastleActivity.values()[r.nextInt(3)]);
                    stage.day += r.nextInt(2);
                }
                switch (r.nextInt(12)) {
                    case 0, 1 -> {
                        Spot at = FakeStage.SITE.spot(spots.get(r.nextInt(spots.size())));
                        stage.where.put(p, at.plus(r.nextInt(7) - 3, 0, r.nextInt(7) - 3));
                    }
                    case 2 -> stage.run(r.nextInt(400));
                    case 3 -> {
                        Player on = stage.players.get(r.nextInt(stage.players.size()));
                        stage.run(11);
                        stage.taps.press(p, CastleTaps.VISITOR, stage.where(on), on, stage.now);
                    }
                    case 4 -> {
                        if (r.nextInt(6) == 0) {
                            stage.leave(p);
                            names.add(p.getName());
                        } else if (r.nextInt(6) == 0 && !stage.pack.remove(p)) {
                            stage.pack.add(p);
                        }
                    }
                    case 5, 6, 7 -> stage.tap(p, r.nextBoolean() ? CastleSite.TABLE : CastleSite.SEAT + r.nextInt(6),
                            FakeStage.SITE.spot("table").plus(r.nextInt(5) - 2, 0, r.nextInt(5) - 2));
                    default -> stage.tap(p, keys.get(r.nextInt(keys.size())));
                }
                if (stage.players.isEmpty()) {
                    assertEquals(0, stage.standing.size(), "seed " + seed + ": the last one left");
                    assertTrue(stage.lids.isEmpty());
                }
            }
            // three activities in use at once, the whole garden, all the gifts, and one with the pack and one without it
            assertTrue(stage.most <= (seed % 3 == 0 ? 520 : 440), "never too much at once: " + stage.most);
            most[seed % 3 == 0 ? 1 : 0] = Math.max(most[seed % 3 == 0 ? 1 : 0], stage.most);
            if (seed % 2 == 0) {
                stage.castleStops();
            } else {
                List.copyOf(stage.players).forEach(stage::leave);
            }
            assertEquals(0, stage.standing.size(), "seed " + seed);
            assertTrue(stage.lids.isEmpty() && stage.hands.isEmpty() && stage.hats.isEmpty() && stage.crowns.isEmpty()
                    && stage.skies.isEmpty());
        }
        System.out.println("most at once: " + most[0] + ", in a castle full of everything " + most[1]);
    }
}
