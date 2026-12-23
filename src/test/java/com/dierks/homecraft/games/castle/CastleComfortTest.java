package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What keeps a visit gentle: home with one tap and three seconds of petals, stopped by walking away ({@link HomeDoor}); a
 * long drop floated down, and a roof, a ledge, the clouds or outside the box put right ({@link SafeFall}); home after an
 * hour of standing still, warned first ({@link CastleIdle}); and a tap that arrives as two clicks counted once
 * ({@link CastleTaps}).
 */
class CastleComfortTest {

    private static final UUID LILAH = FakeCastleHost.id("Lilah");
    private static final UUID DAD = FakeCastleHost.id("Dad");
    private static final Box BOX = CastleSettings.defaults().box();
    private static final CastleSite SITE = CastlePlanner.plan(BOX);

    // ---- home ---------------------------------------------------------------------------------------------------

    @Test
    void oneTapAndThreeSecondsOfPetalsGoesHome() {
        HomeDoor d = new HomeDoor();
        assertEquals(HomeDoor.Do.NOTHING, d.tick(LILAH, 0, 0, 0), "no tap, nothing");
        assertEquals(-1, d.progress(LILAH));
        assertTrue(d.tap(LILAH, HomeDoor.From.DOOR, 10, 64, 10));
        assertFalse(d.tap(LILAH, HomeDoor.From.BED, 10, 64, 10), "a second tap changes nothing");
        assertEquals(HomeDoor.From.DOOR, d.from(LILAH));
        for (int t = 1; t < HomeDoor.TICKS; t++) {
            assertEquals(HomeDoor.Do.PETALS, d.tick(LILAH, 10 + 1.2 * Math.sin(t), 64, 10), "wriggling on the spot is"
                    + " no walking away, at " + t);
        }
        assertEquals(HomeDoor.Do.GO, d.tick(LILAH, 10, 64, 10));
        assertEquals(HomeDoor.Do.NOTHING, d.tick(LILAH, 10, 64, 10), "once");
        assertEquals(60, HomeDoor.TICKS, "three seconds");
    }

    @Test
    void walkingAwayStopsItAndItCanBeTappedAgain() {
        HomeDoor d = new HomeDoor();
        d.tap(LILAH, HomeDoor.From.ITEM, 10, 64, 10);
        d.tap(DAD, HomeDoor.From.ITEM, 10, 64, 10);
        assertEquals(HomeDoor.Do.PETALS, d.tick(LILAH, 11.9, 64, 10));
        assertEquals(HomeDoor.Do.STAYED, d.tick(LILAH, 12.1, 64, 10), "over two blocks: she stays");
        assertEquals(HomeDoor.Do.NOTHING, d.tick(LILAH, 10, 64, 10));
        assertEquals(HomeDoor.Do.PETALS, d.tick(DAD, 10, 64, 10), "his is his own");
        assertTrue(d.tap(LILAH, HomeDoor.From.BED, 12, 64, 10), "and another tap begins again");
        d.forget(LILAH);
        assertNull(d.from(LILAH), "gone some other way: nothing is waiting");
    }

    /** The kitten sits near the bed: whoever taps on at something else is playing, not going to bed. */
    @Test
    void aTapOnAnythingElseMeansSheStays() {
        HomeDoor d = new HomeDoor();
        assertFalse(d.stay(LILAH));
        for (HomeDoor.From from : new HomeDoor.From[]{HomeDoor.From.BED, HomeDoor.From.DOOR}) {
            d.tap(LILAH, from, 10, 64, 10);
            assertTrue(d.stay(LILAH));
            assertFalse(d.stay(LILAH), "said once");
            assertEquals(HomeDoor.Do.NOTHING, d.tick(LILAH, 10, 64, 10));
        }
        d.tap(LILAH, HomeDoor.From.ITEM, 10, 64, 10);
        assertFalse(d.stay(LILAH), "the Home item is meant");
        assertEquals(HomeDoor.Do.PETALS, d.tick(LILAH, 10, 64, 10));

        FakeStage stage = new FakeStage();
        List<String> told = new ArrayList<>();
        stage.taps.other(p -> told.add(p.getName()));
        stage.taps.answer(CastleSite.BED, tap -> { });
        stage.taps.answer(CastleSite.HOME, tap -> { });
        Player lilah = stage.join("Lilah", true);
        stage.tap(lilah, CastleSite.BED);
        stage.tap(lilah, CastleSite.HOME);
        stage.tap(lilah, "nothing");
        assertTrue(told.isEmpty(), "a way home, and what nobody answers");
        stage.tap(lilah, "gift:1");
        assertEquals(List.of("Lilah"), told);
    }

    @Test
    void theGoingHomeTunesAreNotesAClientCanPlay() {
        for (HomeDoor.From from : HomeDoor.From.values()) {
            for (int n = 0; n < 6; n++) {
                float p = Castle.note(from, n);
                assertTrue(p >= 0.5f && p <= 2f, from + " " + n + ": " + p);
            }
        }
        float[] lullaby = {4, 4, 7, 4, 4, 7}; // how Brahms's begins: mi mi so, mi mi so
        for (int n = 0; n < lullaby.length; n++) {
            assertEquals(Math.pow(2, (lullaby[n] - 6) / 12), Castle.note(HomeDoor.From.BED, n), 1e-6);
        }
        assertTrue(Castle.note(HomeDoor.From.DOOR, 5) > Castle.note(HomeDoor.From.DOOR, 0), "the door's goes up");
    }

    // ---- falling ---------------------------------------------------------------------------------------------------

    private static double x(double o) {
        return BOX.minX() + o;
    }

    private static double y(double o) {
        return BOX.minY() + o;
    }

    private static double z(double o) {
        return BOX.minZ() + o;
    }

    @Test
    void aHopIsAHopAndALongDropIsFloatedDownUntilTheyLand() {
        SafeFall f = new SafeFall();
        assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(40.5), y(16), z(80.5), true));
        assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(40.5), y(17.2), z(80.5), false), "a hop");
        assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(40.5), y(16), z(80.5), true));
        for (double h = 30; h > 27.1; h -= 0.5) {
            assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(40.5), y(h), z(80.5), false), "three blocks: a fall");
        }
        for (double h = 26.9; h > 16; h -= 0.5) {
            assertEquals(SafeFall.Do.FLOAT, f.tick(SITE, LILAH, x(40.5), y(h), z(80.5), false), "then a float, at " + h);
        }
        assertEquals(SafeFall.Do.LANDED, f.tick(SITE, LILAH, x(40.5), y(16), z(80.5), true));
        assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(40.5), y(16), z(80.5), true), "and it is over");
    }

    @Test
    void whoeverIsWhereNobodyCanGetToIsFetched() {
        SafeFall f = new SafeFall();
        assertEquals(SafeFall.Do.FETCH, f.tick(SITE, LILAH, x(40.5), y(13.9), z(94.9), false), "under the island");
        assertEquals(SafeFall.Do.FETCH, f.tick(SITE, LILAH, x(-1), y(20), z(40), false), "outside the box");
        for (int t = 1; t < SafeFall.STRAY_TICKS; t++) {
            assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(31.5), y(37), z(40.5), true), "on the battlements: "
                    + t);
        }
        assertEquals(SafeFall.Do.FETCH, f.tick(SITE, LILAH, x(31.5), y(37), z(40.5), true), "for five seconds");
        for (int t = 0; t < 3 * SafeFall.STRAY_TICKS; t++) {
            assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, LILAH, x(23.5), y(17), z(44.5), true),
                    "standing on the tea table is only cheeky");
        }
        CastleSite.Spot up = SITE.spot("balcony");
        for (int t = 0; t < 2 * SafeFall.STRAY_TICKS; t++) {
            assertEquals(SafeFall.Do.NOTHING, f.tick(SITE, DAD, up.x(), up.y(), up.z(), true), "the balcony is a floor");
        }
    }

    // ---- resting -----------------------------------------------------------------------------------------------------

    @Test
    void anHourOfStandingStillGoesHomeWithAWarningAMinuteBefore() {
        CastleIdle i = new CastleIdle();
        long t0 = 1_000_000;
        i.stirred(LILAH, t0);
        assertEquals(CastleIdle.Do.NOTHING, i.second(LILAH, 1, 64, 1, t0, 60));
        assertEquals(CastleIdle.Do.NOTHING, i.second(LILAH, 1, 64, 1, t0 + 58 * CastleIdle.MINUTE, 60));
        assertEquals(CastleIdle.Do.WARN, i.second(LILAH, 1, 64, 1, t0 + 59 * CastleIdle.MINUTE, 60));
        assertEquals(CastleIdle.Do.NOTHING, i.second(LILAH, 1, 64, 1, t0 + 59 * CastleIdle.MINUTE + 1000, 60), "once");
        i.stirred(LILAH, t0 + 59 * CastleIdle.MINUTE + 2000);
        assertEquals(CastleIdle.Do.NOTHING, i.second(LILAH, 1, 64, 1, t0 + 61 * CastleIdle.MINUTE, 60), "a tap starts"
                + " it again");
        assertEquals(CastleIdle.Do.NOTHING, i.second(LILAH, 2, 64, 1, t0 + 118 * CastleIdle.MINUTE, 60), "so does a step");
        assertEquals(CastleIdle.Do.HOME, i.second(LILAH, 2, 64, 1, t0 + 178 * CastleIdle.MINUTE, 60));
    }

    @Test
    void nothingWildLivesOnTheIsland() {
        assertTrue(Castle.stray(org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.NATURAL), "sheep, bats, slimes");
        assertTrue(Castle.stray(org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.JOCKEY));
        assertFalse(Castle.stray(org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM), "the castle's own may");
        assertFalse(Castle.stray(org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.COMMAND), "and an admin's");
    }

    // ---- taps ----------------------------------------------------------------------------------------------------------

    @Test
    void aTapIsAnsweredOnceByWhoeverAnswersItsKey() {
        Map<String, Long> last = new HashMap<>();
        assertTrue(CastleTaps.fresh(last, LILAH, "home", 1000));
        assertFalse(CastleTaps.fresh(last, LILAH, "home", 1200), "one tap can arrive as two clicks");
        assertTrue(CastleTaps.fresh(last, LILAH, "bed", 1200), "another thing is another tap");
        assertTrue(CastleTaps.fresh(last, DAD, "home", 1200), "and so is another player's");
        assertTrue(CastleTaps.fresh(last, LILAH, "home", 1500));
        Map<String, String> answers = Map.of("home", "H", "peek:", "P");
        assertEquals("H", CastleTaps.answerOf(answers, "home"));
        assertEquals("P", CastleTaps.answerOf(answers, "peek:12"), "a kind gets all its numbers");
        assertNull(CastleTaps.answerOf(answers, "flower:3"), "nobody looks after the flowers yet: no tap at all");
        assertEquals("home", SITE.tap(BOX.minX() + 47, BOX.minY() + 16, BOX.minZ() + 82), "the garden's pink door");
        assertEquals("home", SITE.tap(BOX.minX() + 45, BOX.minY() + 17, BOX.minZ() + 54), "the hall's");
        assertEquals("bed", SITE.tap(BOX.minX() + 14, BOX.minY() + 38, BOX.minZ() + 25));
    }
}
