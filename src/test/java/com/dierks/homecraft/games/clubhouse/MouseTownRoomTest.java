package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mouse Town's box, claimed and built on its own ({@link MouseTownRoom}): never over anything of anybody's. */
class MouseTownRoomTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.miceBox();

    private final ClubhouseRoomTest.Host host = new ClubhouseRoomTest.Host();

    private ClubhouseRoom house() {
        ClubhouseRoom r = new ClubhouseRoom(host, SETTINGS);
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

    private void run(MouseTownRoom town, ClubhouseRoom house) {
        for (int n = 0; n < 6_000 && !town.open(); n++) {
            town.tick();
            if (n % 20 == 0) {
                town.second(house);
            }
        }
    }

    @Test
    void anEmptyBoxIsClaimedBuiltAndCheckedOnceTheHouseStands() {
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        ClubhouseRoom closed = new ClubhouseRoom(host, SETTINGS);
        town.second(closed);
        assertFalse(town.open(), "not before the house");
        assertNull(town.site());
        ClubhouseRoom house = house();
        long houseBlocks = host.world.count(house.site().box());
        run(town, house);
        assertTrue(town.open(), town.statusLine());
        assertEquals(ClubhouseRoom.claimText("games", BOX), host.meta.get(MouseTownRoom.CLAIM_KEY));
        assertEquals(town.site().plan().ops().size(), host.world.count(BOX), "every block of it");
        assertEquals(houseBlocks, host.world.count(house.site().box()), "and the house as it was");
        assertTrue(town.guards("GAMES", BOX.minX() + 3, BOX.minY() + 3, BOX.minZ() + 3));
        assertFalse(town.guards("games", BOX.minX() - 1, BOX.minY() + 3, BOX.minZ() + 3));
        assertTrue(!house.contains("games", BOX.minX() + 16, BOX.minY() + 1, BOX.minZ() + 9), "not in the Clubhouse until it is said");
        house.under(MouseTown.inside(BOX));
        assertTrue(house.contains("games", BOX.minX() + 16, BOX.minY() + 1, BOX.minZ() + 9), "a visitor down there is a visitor");
        long writes = host.world.writes;
        MouseTownRoom again = new MouseTownRoom(host, SETTINGS);
        run(again, house);
        assertEquals(writes, host.world.writes, "after a restart it is only looked at");
    }

    @Test
    void anythingInItsWayAndThereIsNoTownAndNothingIsTouched() {
        host.world.put(BOX.minX() + 5, BOX.minY() + 5, BOX.minZ() + 5, "minecraft:diamond_block");
        ClubhouseRoom house = house();
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        run(town, house);
        assertFalse(town.open());
        assertEquals(1, host.world.count(BOX), "the diamond block is still there, and nothing else");
        assertNull(host.meta.get(MouseTownRoom.CLAIM_KEY));
        assertTrue(town.statusLine().contains("1 block"), town.statusLine());
        assertFalse(town.guards("games", BOX.minX() + 5, BOX.minY() + 5, BOX.minZ() + 5), "it is not ours");
        assertEquals(1, host.logged.stream().filter(l -> l.contains("no Mouse Town")).count(), "said once: " + host.logged);
        town.again(); // rebuild confirm
        run(town, house);
        assertTrue(town.open(), "an admin said so");
        assertNotNull(town.site());
    }

    @Test
    void anotherAreaTooNearAndThereIsNoTown() {
        ClubhouseRoom house = house();
        host.problems.add("too near the arena");
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        run(town, house);
        assertFalse(town.open());
        assertTrue(town.statusLine().contains("too near the arena"), town.statusLine());
        assertEquals(0, host.world.count(BOX));
    }

    @Test
    void aLowerHouseHasNone() {
        host.loftProblems.add("too high");
        ClubhouseRoom low = house();
        assertFalse(MouseTownRoom.wanted(low), "only the great house has mouse holes");
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        for (int n = 0; n < 50; n++) {
            town.second(low);
            town.tick();
        }
        assertEquals(0, host.world.count(BOX));
        assertTrue(List.of("Mouse Town: waiting for the house").contains(town.statusLine()));
        assertFalse(MouseTownRoom.wanted(null));
    }
}
