package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        for (Box box : new Box[]{SETTINGS.oldBox(), SETTINGS.box(), SETTINGS.highBox(), SETTINGS.domeBox()}) {
            for (boolean arcade : new boolean[]{true, false}) {
                for (boolean trophy : new boolean[]{true, false}) {
                    rooms.add(new Object[]{box, new ClubhousePlanner.Rooms(arcade, trophy)});
                }
            }
        }
        Set<List<Double>> places = new java.util.HashSet<>();
        Set<List<Double>> tall = new java.util.HashSet<>();
        for (Object[] room : rooms) {
            Box box = (Box) room[0];
            ClubhousePlanner.Rooms built = (ClubhousePlanner.Rooms) room[1];
            ClubhouseSite site = ClubhousePlanner.plan(box, built);
            ClubMirrorSpot.Spot s = CastleToySpot.pick(site, built);
            assertNotNull(s, "a place in " + box);
            (ClubhousePlanner.high(box) ? tall : places).add(List.of(s.x() - box.minX(), s.y() - box.minY(), s.z() - box.minZ()));
            assertEquals(box.minY() + 1.0, s.y());
            List<ClubhousePlanner.Prop> christmas = ChristmasDecor.props(box, true, List.of(), List.of(), Set.of());
            assertNull(ClubMirrorSpot.blocked(s, ClubMirrorSpot.blocks(site.plan()), site.spawns(),
                    ClubhousePlanner.seats(box), christmas));
            ClubMirrorSpot.Spot mirror = ClubMirrorSpot.pick(site, built, null);
            double x = s.x() + CastleToySpot.OUT * s.outX();
            double z = s.z() + CastleToySpot.OUT * s.outZ();
            assertTrue(Math.max(Math.abs(x - ClubMirrorSpot.tapX(mirror)), Math.abs(z - ClubMirrorSpot.tapZ(mirror)))
                    >= (CastleToySpot.TAP_W + ClubMirrorSpot.TAP_W) / 2 + CastleToySpot.TAP_CLEAR, "clear of the mirror");
            List<CastleToySpot.Figure> others = CastleToySpot.others(site, mirror);
            assertTrue(others.size() > 12, "the Elf, the reindeer, the mirror and the helpers' nooks: " + others.size());
            HideSight sight = CastleToySpot.sight(site);
            List<WalkGrid.Point> stands = CastleToySpot.stands(site);
            assertTrue(stands.size() > 300, "the whole floor is looked from: " + stands.size());
            assertNull(CastleToySpot.inFront(s, box, others, stands, sight), "in nobody's way");
            WalkGrid.Point toy = new WalkGrid.Point(x, s.y(), z);
            assertTrue(stands.stream().anyMatch(p -> Math.hypot(p.x() - x, p.z() - z) < 2.5 && sight.sees(p, toy)),
                    "and it can be walked up to");
            ClubhouseSite.Spot first = site.spawns().get(0); // whoever comes alone, looking north (plan 20: south)
            double ahead = first.yaw() == 0f ? z - first.z() : first.z() - z;
            assertTrue(sight.sees(new WalkGrid.Point(first.x(), first.y(), first.z()), toy)
                    && Math.abs(Math.toDegrees(Math.atan2(x - first.x(), ahead))) < 30, "before her eyes as she comes");
            for (ChristmasFunDecor.Place p : ChristmasFunDecor.elves(box)) {
                assertTrue(p.z() >= ClubhousePlanner.MAIN_Z || Math.max(Math.abs(x - box.minX() - p.x()),
                        Math.abs(z - box.minZ() - p.z())) >= (CastleToySpot.TAP_W + 0.8) / 2, "clear of the Elf " + p.name());
            }
        }
        System.out.println("the toy castle stands at " + places);
        assertEquals(1, places.size(), "the main room never moves, so neither does it: " + places);
        assertEquals(Set.of(List.of(16.0, 1.0, 25.0)), tall, "the tall house: in the niche made for it");
    }

    /** Where the toy first stood: whoever came from the Foyer to the Elf beside the fireplace tapped the toy instead. */
    @Test
    void neverBetweenTheElfAndWhoeverFindsHim() {
        Box box = SETTINGS.box();
        ClubhouseSite site = ClubhousePlanner.plan(box, new ClubhousePlanner.Rooms(true, true));
        ClubMirrorSpot.Spot corner = new ClubMirrorSpot.Spot(box.minX() + 4, box.minY() + 1.0,
                box.minZ() + ClubhousePlanner.MAIN_Z - 1, 0, -1);
        List<CastleToySpot.Figure> others = CastleToySpot.others(site, null);
        assertNull(CastleToySpot.crowded(corner, box, others.subList(0, 3)), "the boxes themselves are clear of each other");
        String why = CastleToySpot.inFront(corner, box, others, CastleToySpot.stands(site), CastleToySpot.sight(site));
        assertNotNull(why);
        assertTrue(why.contains("the Elf beside the fireplace"), why);
    }

    @Test
    void aLineMeetsABoxOrNot() {
        double[] low = {0, 0, 0};
        double[] high = {1, 1, 1};
        assertTrue(CastleToySpot.meets(new double[]{-1, 0.5, 0.5}, new double[]{2, 0.5, 0.5}, low, high));
        assertTrue(CastleToySpot.meets(new double[]{0.5, 0.5, 0.5}, new double[]{5, 5, 5}, low, high), "from inside");
        assertFalse(CastleToySpot.meets(new double[]{-1, 0.5, 0.5}, new double[]{-0.1, 0.5, 0.5}, low, high), "not so far");
        assertFalse(CastleToySpot.meets(new double[]{-1, 2, 0.5}, new double[]{2, 2, 0.5}, low, high), "over it");
    }
}
