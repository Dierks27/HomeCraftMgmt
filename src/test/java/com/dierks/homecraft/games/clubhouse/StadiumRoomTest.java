package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stadium's box, claimed and built on its own ({@link StadiumRoom}), after the house and after Mouse Town. */
class StadiumRoomTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.stadiumBox();

    private final ClubhouseRoomTest.Host host = new ClubhouseRoomTest.Host();
    private boolean turn = true;

    private ClubhouseRoom house(ClubhouseSettings s) {
        ClubhouseRoom r = new ClubhouseRoom(host, s);
        r.start();
        for (int n = 0; n < 6_000 && !r.open(); n++) {
            r.tick();
            if (n % 20 == 0) {
                r.second();
            }
        }
        assertTrue(r.open());
        return r;
    }

    private void run(StadiumRoom stadium, ClubhouseRoom house, int ticks) {
        for (int n = 0; n < ticks && !stadium.open(); n++) {
            stadium.tick();
            if (n % 20 == 0) {
                stadium.second(house);
            }
        }
    }

    @Test
    void itIsClaimedBuiltAndCheckedWhenItIsItsTurn() {
        ClubhouseRoom house = house(SETTINGS);
        StadiumRoom stadium = new StadiumRoom(host, SETTINGS, () -> turn);
        turn = false;
        run(stadium, house, 200);
        assertNull(stadium.held(), "Mouse Town is not done yet");
        turn = true;
        run(stadium, house, 6_000);
        assertTrue(stadium.open(), stadium.statusLine());
        assertEquals(stadium.site().plan().ops().size(), host.world.count(BOX));
        assertEquals(ClubhouseRoom.claimText("games", BOX), host.meta.get(StadiumRoom.CLAIM_KEY));
        assertEquals(BOX, stadium.held(), "the others keep clear of it");
        assertTrue(stadium.guards("games", BOX.minX() + 3, BOX.minY() + 3, BOX.minZ() + 3));
        ClubhouseSite.Spot seat = StadiumPlan.stand(BOX);
        assertFalse(house.contains("games", seat.x(), seat.y(), seat.z()), "not in the Clubhouse until it is said");
        house.beyond(BOX);
        assertTrue(house.contains("games", seat.x(), seat.y(), seat.z()), "whoever sits there is its visitor");
        assertFalse(house.inParlor("games", seat.x(), seat.y(), seat.z()), "but nobody plays for money there");
        long writes = host.world.writes;
        StadiumRoom again = new StadiumRoom(host, SETTINGS, () -> true);
        run(again, house, 6_000);
        assertTrue(again.open());
        assertEquals(writes, host.world.writes, "after a restart it is only looked at");
    }

    @Test
    void anythingInItsWayAndThereIsNone() {
        host.world.put(BOX.minX() + 50, BOX.minY() + 5, BOX.minZ() + 50, "minecraft:diamond_block");
        ClubhouseRoom house = house(SETTINGS);
        StadiumRoom stadium = new StadiumRoom(host, SETTINGS, () -> true);
        run(stadium, house, 3_000);
        assertFalse(stadium.open());
        assertEquals(1, host.world.count(BOX), "nothing is touched");
        assertNull(stadium.held());
        assertTrue(stadium.statusLine().contains("1 block"), stadium.statusLine());
    }

    @Test
    void noParlorNoStadium() {
        ClubhouseSettings none = SETTINGS.withRooms(false, true);
        ClubhouseRoom house = house(none);
        StadiumRoom stadium = new StadiumRoom(host, none, () -> true);
        run(stadium, house, 300);
        assertFalse(stadium.open());
        assertEquals(0, host.world.count(BOX));
    }
}
