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

    /** {@code /hcm reload} with another origin: the town goes where the house goes, and never writes at its old place again. */
    @Test
    void theTownGoesWithTheHouse() {
        ClubhouseRoom house = house();
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        assertNull(town.held(), "never built: nobody has to keep clear of it");
        run(town, house);
        assertEquals(BOX, town.held());
        assertEquals(BOX, new MouseTownRoom(host, SETTINGS).held(), "nor forgotten at the next start, before it is open again");
        for (int down : new int[]{30, 0}) { // 30 lower: the new house stands where the old town was
            ClubhouseSettings there = moved(down == 0 ? 192 : 0, -down);
            ClubhouseRoom next = new ClubhouseRoom(host, there);
            clear(there.domeBox()); // (an owner who moves it onto something says rebuild confirm)
            next.start();
            for (int n = 0; n < 6_000 && !next.open(); n++) {
                next.tick();
                if (n % 20 == 0) {
                    next.second();
                }
            }
            assertTrue(next.open());
            long blocks = host.world.count(there.domeBox());
            for (int n = 0; n < 6_000 && !(town.open() && town.box().equals(there.miceBox())); n++) { // the very same town, never told
                town.tick();
                if (n % 20 == 0) {
                    town.second(next);
                }
            }
            assertEquals(there.miceBox(), town.box(), "under the new house");
            assertTrue(town.open(), town.statusLine());
            assertEquals(there.miceBox(), town.site().box());
            assertEquals(blocks, host.world.count(there.domeBox()), "and not one block written into it");
            assertFalse(town.guards("games", BOX.minX() + 3, BOX.minY() + 3, BOX.minZ() + 3), "the old place is nobody's now");
        }
    }

    private void clear(Box b) {
        for (int x = b.minX(); x <= b.maxX(); x++) {
            for (int y = b.minY(); y <= b.maxY(); y++) {
                for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    host.world.put(x, y, z, "minecraft:air");
                }
            }
        }
    }

    private static ClubhouseSettings moved(int dx, int dy) {
        Box b = SETTINGS.box();
        return new ClubhouseSettings(true, List.of(b.minX() + dx, b.minY() + dy, b.minZ()), 30, true, true, true);
    }

    /** {@code rebuild confirm} is a word for now: refused, or with no town to build, it claims nothing weeks later. */
    @Test
    void aConfirmIsForThisRebuildAlone() {
        ClubhouseRoom house = house();
        host.world.put(BOX.minX() + 5, BOX.minY() + 5, BOX.minZ() + 5, "minecraft:diamond_block");
        MouseTownRoom town = new MouseTownRoom(host, SETTINGS);
        assertTrue(town.rebuildLine().contains(BOX.describe()), "the warning names the town's own box: " + town.rebuildLine());
        run(town, house);
        assertFalse(town.open());
        assertTrue(town.rebuildLine().contains("1 block"), "and says why there is none: " + town.rebuildLine());
        host.problems.add("too near the arena");
        assertFalse(house.rebuild(true).isEmpty());
        assertFalse(house.rebuildStarted(), "refused: nothing begins, and the town isn't told");
        town.again(); // told while its box can't be used
        town.second(house);
        host.problems.clear();
        town.stop();
        run(town, house);
        assertFalse(town.open(), "the box is free to use again, but nobody said it may be cleared");
        assertEquals("minecraft:diamond_block", host.world.at(BOX.minX() + 5, BOX.minY() + 5, BOX.minZ() + 5));
        assertTrue(house.rebuild(true).getFirst().contains("being built"));
        assertTrue(house.rebuildStarted());
        assertFalse(house.rebuild(false).isEmpty());
        assertFalse(house.rebuildStarted(), "asking what it would do starts nothing");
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
