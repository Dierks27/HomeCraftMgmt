package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Seat;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Cushion;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sitting down in the castle: every seat is a slab with a cushion on it, one tap sits down, any key gets up again onto clear
 * floor, and nobody is ever left in a seat, whatever way they leave. On a server with cushions of its own and on one without.
 */
class CastleSeatsTest {

    private static final int STOOLS = FakeStage.SITE.stools().size();
    private static final int BENCHES = FakeStage.SITE.benches().size();

    private final FakeStage stage = new FakeStage();

    {
        stage.cushioned = true;
    }

    private final CastleSeats seats = stage.kit.seats();

    private static Seat seat(int n) {
        return n < STOOLS ? FakeStage.SITE.stools().get(n) : FakeStage.SITE.benches().get(n - STOOLS);
    }

    private Player at(Seat s) {
        Player p = stage.join("Lilah", true);
        stage.where.put(p, new Spot(s.at().x() + 0.5, s.at().y(), s.at().z() + 0.5, 0, 0));
        stage.run(20);
        return p;
    }

    @Test
    void everySeatIsASlabSomewhereOneCanGetUpFrom() {
        Set<Area> where = EnumSet.noneOf(Area.class);
        var blocks = FakeStage.SITE.blocks();
        for (int n = 0; n < STOOLS + BENCHES; n++) {
            Seat s = seat(n);
            assertEquals("minecraft:cherry_slab[type=bottom,waterlogged=false]", blocks.get(s.at()), "seat " + n);
            assertNull(blocks.get(new CastleSite.Cell(s.at().x(), s.at().y() + 1, s.at().z())), "room for whoever sits: " + s);
            where.add(FakeStage.SITE.area(s.at().x() + 0.5, s.at().y(), s.at().z() + 0.5));
            Spot up = seats.beside(n);
            assertEquals(s.at().y(), up.y(), 0.1, "on the floor, not on a table or the seat: " + s + " " + up);
            assertEquals(1, Math.hypot(up.x() - s.at().x() - 0.5, up.z() - s.at().z() - 0.5), 1e-6);
            assertFalse(FakeStage.SITE.floors(new CastleSite.Cell((int) Math.floor(up.x()), 0, (int) Math.floor(up.z()))).isEmpty());
            if (n < STOOLS) {
                Spot table = FakeStage.SITE.spot("table");
                assertTrue(up.from(table) > 4.9, "behind the stool: " + up);
            }
        }
        assertEquals(EnumSet.of(Area.GARDEN, Area.HALL, Area.TEA_ROOM, Area.BALLROOM, Area.GALLERY, Area.TOWER_ROOM), where);
    }

    /** The game's own cushions where there are any, ours elsewhere; and only where somebody is near. */
    @Test
    void aCushionLiesOnEverySeatNearSomebody() {
        for (boolean own : new boolean[]{true, false}) {
            FakeStage s = new FakeStage();
            s.cushions = own;
            s.cushioned = true;
            s.rooms.remove(0); // the roses have boxes of their own
            Player p = s.join("Lilah", true);
            s.where.put(p, FakeStage.SITE.spot("tea_room"));
            s.run(40);
            long cushions = own ? s.count(Cushion.class) : s.sees(p).stream().filter("castle_cushion_white"::equals).count();
            assertTrue(cushions >= STOOLS && cushions < 20, "the tea room's, and a few of the hall's: " + cushions);
            assertEquals(own ? 0 : cushions, s.count(TapBox.class));
            assertEquals(cushions, own ? s.standing.size() - s.count(Shown.class) : cushions);
            for (FakeStage.Standing c : s.standing.values()) {
                if (c.thing instanceof Cushion || c.thing instanceof Shown d && "hcm:castle_cushion_white".equals(d.model())) {
                    assertEquals(0.5, c.at.y() % 1, 1e-9, "on its slab");
                }
            }
            s.where.put(p, new Spot(0, -500, 0, 0, 0));
            s.run(40);
            assertEquals(0, s.count(Cushion.class) + s.count(TapBox.class), "nobody is near any");
            s.leave(p);
            assertTrue(s.standing.isEmpty());
        }
    }

    @Test
    void oneTapSitsDownAndAnyKeyGetsUp() {
        Player lilah = at(seat(STOOLS + 3));
        stage.tap(lilah, CastleSite.BENCH + 3);
        Spot sits = stage.seats.get(lilah.getUniqueId());
        assertNotNull(sits);
        assertEquals(seat(STOOLS + 3).at().y() + 0.75, sits.y(), 1e-9, "on the cushion");
        assertEquals(seat(STOOLS + 3).yaw(), sits.yaw());
        stage.run(200);
        assertTrue(stage.sits(lilah.getUniqueId()), "as long as she likes");
        stage.tap(lilah, CastleSite.BENCH + 3);
        assertTrue(stage.sits(lilah.getUniqueId()), "a tap on her own cushion only makes it hop");
        stage.walking.add(lilah.getUniqueId());
        stage.run(3);
        assertFalse(stage.sits(lilah.getUniqueId()));
        assertEquals(seats.beside(STOOLS + 3), stage.where(lilah));
        stage.walking.clear();
        stage.tap(lilah, CastleSite.BENCH + 3);
        stage.seats.remove(lilah.getUniqueId()); // she crouches: the game takes her off by itself
        stage.run(2);
        assertEquals(seats.beside(STOOLS + 3), stage.where(lilah), "and she stands on the floor all the same");
        assertFalse(seats.sits(lilah.getUniqueId()));
    }

    /** She walks up to it with the key down: that doesn't get her up at once; held on, it does. */
    @Test
    void theKeyThatBroughtHerDoesNotCountAtOnce() {
        Player lilah = at(seat(STOOLS));
        stage.walking.add(lilah.getUniqueId());
        stage.tap(lilah, CastleSite.BENCH + 0);
        stage.run(CastleSeats.ARMED - 2);
        assertTrue(stage.sits(lilah.getUniqueId()));
        stage.run(6);
        assertFalse(stage.sits(lilah.getUniqueId()), "never stuck, whatever a key does");
        stage.walking.clear();
        stage.tap(lilah, CastleSite.BENCH + 0);
        stage.run(2);
        stage.walking.add(lilah.getUniqueId());
        stage.run(1);
        assertTrue(stage.sits(lilah.getUniqueId()), "a flicker of a key is nothing");
        stage.walking.clear();
        stage.run(5);
        assertTrue(stage.sits(lilah.getUniqueId()));
    }

    @Test
    void nobodySitsOnSomebodysLapAndOneMovesOver() {
        Player lilah = at(seat(STOOLS));
        Player dad = stage.join("Dad", false);
        stage.where.put(dad, stage.where(lilah));
        stage.tap(lilah, CastleSite.BENCH + 0);
        stage.tap(dad, CastleSite.BENCH + 0);
        assertFalse(stage.sits(dad.getUniqueId()));
        stage.tap(dad, CastleSite.BENCH + 1);
        assertTrue(stage.sits(dad.getUniqueId()));
        stage.tap(lilah, CastleSite.BENCH + 2);
        assertEquals(seat(STOOLS + 2).at().z() + 0.5, stage.seats.get(lilah.getUniqueId()).z(), 1e-9, "straight over to another");
        stage.tap(dad, CastleSite.BENCH + 0);
        assertTrue(stage.sits(dad.getUniqueId()) && stage.sits(lilah.getUniqueId()));
        stage.leave(dad); // FakeStage: whoever leaves must not be sitting
        stage.castleStops();
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void whoeverIsTakenSomewhereGetsUpFirst() {
        Player lilah = at(seat(STOOLS));
        assertNull(seats.up(lilah.getUniqueId()), "she doesn't sit");
        stage.tap(lilah, CastleSite.BENCH + 0);
        assertEquals(seats.beside(STOOLS), seats.up(lilah.getUniqueId()));
        assertFalse(stage.sits(lilah.getUniqueId()));
    }

    @Test
    void fromTheWindowSeatIntoTheSaddle() {
        stage.kit.evening().gifts(5);
        Player lilah = stage.join("Lilah", true);
        int window = 0;
        while (FakeStage.SITE.area(seat(window).at().x(), seat(window).at().y(), seat(window).at().z()) != Area.TOWER_ROOM) {
            window++;
        }
        stage.where.put(lilah, FakeStage.SITE.spot("tower_room"));
        stage.run(40);
        stage.tap(lilah, CastleSite.BENCH + (window - STOOLS));
        assertTrue(seats.sits(lilah.getUniqueId()));
        stage.tap(lilah, "gift:" + 3);
        assertFalse(seats.sits(lilah.getUniqueId()));
        assertTrue(stage.sits(lilah.getUniqueId()), "she rides");
        stage.leave(lilah);
    }

    /** The colours are the tea table's: a guest's or nobody's white, the first player's pink, the second's blue. */
    @Test
    void whoseStoolItIsCanBeSeen() {
        stage.cushions = true;
        TeaParty party = stage.add(new TeaParty(stage.kit, () -> stage.now));
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        for (Player p : stage.players) {
            stage.walk(p, 28, 16, 44.5);
        }
        stage.run(20);
        stage.tap(lilah, CastleSite.SEAT + 0);
        stage.tap(dad, CastleSite.SEAT + 3);
        stage.run(20);
        assertEquals(DyeColor.PINK, colour(0));
        assertEquals(DyeColor.LIGHT_BLUE, colour(3));
        assertEquals(DyeColor.WHITE, colour(1));
        stage.walking.add(lilah.getUniqueId());
        stage.run(40);
        assertEquals(DyeColor.WHITE, colour(0), "nothing is laid: it is anybody's again");
        assertEquals(TeaRules.Phase.BARE, party.rules().phase());
    }

    private DyeColor colour(int stool) {
        Seat s = seat(stool);
        return stage.standing.values().stream().filter(c -> c.thing instanceof Cushion && Math.hypot(c.at.x() - s.at().x() - 0.5,
                c.at.z() - s.at().z() - 0.5) < 0.1).map(c -> ((Cushion) c.thing).colour()).findFirst().orElseThrow();
    }
}
