package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The toy castle's place in the Clubhouse is clear in every size of room, at Christmas too: no wall, table, seat, arrival
 * spot or decoration in it, and its tap box over nobody else's (the mirror, December's Elf and reindeer).
 */
class CastleToySpotTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();

    @Test
    void theSpotIsClearInEveryRoomAndTheSameInAllOfThem() {
        List<Object[]> rooms = new ArrayList<>();
        rooms.add(new Object[]{SETTINGS.mainBox(), ClubhousePlanner.Rooms.NONE});
        for (Box box : new Box[]{SETTINGS.oldBox(), SETTINGS.box(), SETTINGS.highBox()}) {
            for (boolean arcade : new boolean[]{true, false}) {
                for (boolean trophy : new boolean[]{true, false}) {
                    rooms.add(new Object[]{box, new ClubhousePlanner.Rooms(arcade, trophy)});
                }
            }
        }
        Set<List<Double>> places = new java.util.HashSet<>();
        for (Object[] room : rooms) {
            Box box = (Box) room[0];
            ClubhousePlanner.Rooms built = (ClubhousePlanner.Rooms) room[1];
            ClubhouseSite site = ClubhousePlanner.plan(box, built);
            ClubMirrorSpot.Spot s = CastleToySpot.pick(site, built);
            assertNotNull(s, "a place in " + box);
            places.add(List.of(s.x() - box.minX(), s.y() - box.minY(), s.z() - box.minZ()));
            assertEquals(box.minY() + 1.0, s.y());
            List<ClubhousePlanner.Prop> christmas = ChristmasDecor.props(box, true, List.of(), List.of(), Set.of());
            assertNull(ClubMirrorSpot.blocked(s, ClubMirrorSpot.blocks(site.plan()), site.spawns(),
                    ClubhousePlanner.seats(box), christmas));
            ClubMirrorSpot.Spot mirror = ClubMirrorSpot.pick(site, built, null);
            double x = s.x() + CastleToySpot.OUT * s.outX();
            double z = s.z() + CastleToySpot.OUT * s.outZ();
            assertTrue(Math.max(Math.abs(x - ClubMirrorSpot.tapX(mirror)), Math.abs(z - ClubMirrorSpot.tapZ(mirror)))
                    >= (CastleToySpot.TAP_W + ClubMirrorSpot.TAP_W) / 2 + CastleToySpot.TAP_CLEAR, "clear of the mirror");
            for (ChristmasFunDecor.Place p : ChristmasFunDecor.ELF_SPOTS) {
                assertTrue(p.z() >= ClubhousePlanner.MAIN_Z || Math.max(Math.abs(x - box.minX() - p.x()),
                        Math.abs(z - box.minZ() - p.z())) >= (CastleToySpot.TAP_W + 0.8) / 2, "clear of the Elf " + p.name());
            }
        }
        System.out.println("the toy castle stands at " + places);
        assertEquals(1, places.size(), "the main room never moves, so neither does it: " + places);
    }
}
