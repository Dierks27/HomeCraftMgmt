package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.68.0, plan 18 (the owner, with a picture of the winner's head at a ceiling beam: "it needs to be moved so we're not
 * right underneath that pillar, or the roof needs to be taller, or the podium needs to be shorter"): nothing solid is
 * ever in the standing space over a podium step, at any size the plan supports, read from the plan's own blocks.
 *
 * <p>For every place a winner stands ("Photo time!": the Trophy Room's podium in a wing kept at its old size, the
 * trophy hall's upstairs in a grown wing, the attic's in the tall box, and the main room's green when there is no
 * podium room): a standing player's {@value ClubhousePlanner#HEAD_ROOM} blocks and {@value ClubhousePlanner#HEAD_SPARE} more are
 * free over the step, everything above that for six blocks over the feet is air or the roof's glass (no beam, no
 * lantern), and nothing
 * hangs in the row in front of the winner's face.
 */
class PodiumHeadroomTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    /** A player's width and height (blocks), and the room wanted over a head. */
    private static final double HALF_WIDTH = 0.3;
    private static final double TALL = 1.8;
    private static final double NEED = TALL + ClubhousePlanner.HEAD_SPARE;
    /**
     * How far over the feet (blocks) nothing but air and the roof's glass may be: a beam or a lantern lower than that is
     * at a winner's head (the main room's beams are thirteen over its floor, which is nobody's head).
     */
    private static final int LOOK_UP = 6;

    /** Every box the plan supports, by name. */
    private static Map<String, Box> sizes() {
        Map<String, Box> out = new LinkedHashMap<>();
        out.put("a wing kept at its old size", SETTINGS.oldBox());
        out.put("the grown wing at the old height", SETTINGS.box());
        out.put("the tall box (the high Parlor and the attic)", SETTINGS.highBox());
        out.put("the tallest box (the trophy hall's dome)", SETTINGS.domeBox());
        return out;
    }

    private static boolean glass(String block) {
        return block != null && ClubhousePlanner.id(block).endsWith("glass");
    }

    private static boolean nothing(String block) {
        return block == null || ClubhousePlanner.id(block).equals(ClubhousePlanner.AIR)
                || ClubhousePlanner.id(block).equals("minecraft:light");
    }

    /** What is wrong over the step a winner with feet at {@code s} stands on, or an empty list. */
    static List<String> wrong(ClubhouseSite site, ClubhouseSite.Spot s) {
        Box box = site.box();
        Map<Long, String> b = RegularSpots.blocks(site.plan());
        List<String> out = new ArrayList<>();
        int x0 = (int) Math.floor(s.x() - HALF_WIDTH);
        int x1 = (int) Math.floor(s.x() + HALF_WIDTH);
        int z0 = (int) Math.floor(s.z() - HALF_WIDTH);
        int z1 = (int) Math.floor(s.z() + HALF_WIDTH);
        int from = (int) Math.ceil(s.y() - 1e-9); // the first whole block over the step's top (a slab's own is its step)
        int clearTo = (int) Math.floor(s.y() + NEED - 1e-9);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                String under = b.get(RegularSpots.key(x, from - 1, z));
                if (under == null || WalkGrid.free(under)) {
                    out.add("nothing to stand on at " + rel(box, x, from - 1, z));
                }
                for (int y = from; y <= Math.min(box.maxY(), from + LOOK_UP - 1); y++) {
                    String block = b.get(RegularSpots.key(x, y, z));
                    if (nothing(block) || (y == from && WalkGrid.carpet(block))) {
                        continue; // air, or the carpet the winner stands on (the main room's green)
                    }
                    if (y <= clearTo) {
                        out.add(block + " in the standing space at " + rel(box, x, y, z));
                    } else if (glass(block)) {
                        break; // the room's glass roof: what is over it is another room's
                    } else {
                        out.add(block + " between the head and the roof at " + rel(box, x, y, z));
                    }
                }
            }
        }
        // the row in front of the winner's face (yaw 180: north, z - 1; yaw 0: south, z + 1), feet to over the head
        int dz = Math.abs(s.yaw()) > 90 ? -1 : 1;
        int front = (dz < 0 ? z0 : z1) + dz;
        for (int x = x0; x <= x1; x++) {
            for (int y = from; y <= clearTo; y++) {
                String block = b.get(RegularSpots.key(x, y, front));
                if (!nothing(block) && !WalkGrid.free(block) && !(y == from && WalkGrid.carpet(block))) {
                    out.add(block + " in front of the winner's face at " + rel(box, x, y, front));
                }
            }
        }
        return out;
    }

    private static String rel(Box box, int x, int y, int z) {
        return "(" + (x - box.minX()) + ", " + (y - box.minY()) + ", " + (z - box.minZ()) + ")";
    }

    @Test
    void nothingSolidIsInTheStandingSpaceOverAnyPodiumStepAtAnySize() {
        for (Map.Entry<String, Box> e : sizes().entrySet()) {
            ClubhouseSite site = ClubhousePlanner.plan(e.getValue());
            List<ClubhouseSite.Spot> podium = site.podium();
            assertEquals(3, podium.size(), e.getKey() + ": three steps");
            assertEquals(ClubhousePlanner.roomPodium(e.getValue()), podium, e.getKey() + ": the podium room's own");
            for (int n = 0; n < 3; n++) {
                assertEquals(List.of(), wrong(site, podium.get(n)), e.getKey() + ", step " + (n + 1)
                        + ": a standing player and a block to spare, clear to the glass");
            }
        }
    }

    /** With no podium room (or none built) "Photo time!" is on the main room's green: the same rule there. */
    @Test
    void theMainRoomsPlacesAreClearToo() {
        for (Map.Entry<String, Box> e : sizes().entrySet()) {
            ClubhouseSite site = ClubhousePlanner.plan(e.getValue(), new ClubhousePlanner.Rooms(false, false, false,
                    false));
            List<ClubhouseSite.Spot> green = site.podium();
            assertEquals(3, green.size());
            for (int n = 0; n < 3; n++) {
                ClubhouseSite.Spot s = green.get(n);
                if (ClubhousePlanner.high(e.getValue())) { // plan 20: on the star in the middle of the great hall
                    assertEquals(GrandHall.podium(e.getValue()).get(n), s);
                } else {
                    assertEquals(e.getValue().minX() + ClubhousePlanner.PODIUM_X[n] + 1.0, s.x(), 1e-9,
                            "the main room's place " + (n + 1));
                    assertEquals(e.getValue().minZ() + ClubhousePlanner.PODIUM_Z + 1.0, s.z(), 1e-9);
                }
                assertEquals(List.of(), wrong(site, s), e.getKey() + ", the green's place " + (n + 1));
            }
        }
        ClubhouseSite alone = ClubhousePlanner.plan(SETTINGS.mainBox());
        assertEquals(3, alone.podium().size());
        for (ClubhouseSite.Spot s : alone.podium()) {
            assertEquals(List.of(), wrong(alone, s), "the main room alone");
        }
    }

    /**
     * What plan 18 changed, and why: the trophy hall is {@value ClubhousePlanner#HALL_AIR} blocks of air under a glass
     * roof that is the top of the box at either height, so no move alone could leave a block to spare over a step three
     * high. Its podium is two blocks, one, and a half; it stands midway between two beams; and the Trophy Room downstairs
     * (seven high) keeps its three, two and one.
     */
    @Test
    void theTrophyHallsPodiumIsLowAndMidwayBetweenTwoBeams() {
        assertEquals(5, ClubhousePlanner.HALL_AIR, "the hall: five blocks of air, floor to glass");
        double top = ClubhousePlanner.HALL_PODIUM_TOP[0];
        assertTrue(top + ClubhousePlanner.HEAD_ROOM + ClubhousePlanner.HEAD_SPARE <= ClubhousePlanner.HALL_AIR,
                "the gold step, a standing player and a block to spare fit under the glass");
        assertTrue(top > ClubhousePlanner.HALL_PODIUM_TOP[1] && ClubhousePlanner.HALL_PODIUM_TOP[1]
                > ClubhousePlanner.HALL_PODIUM_TOP[2] && ClubhousePlanner.HALL_PODIUM_TOP[2] > 0,
                "still a podium: 1st highest, then 2nd, then 3rd, each a step up from the floor");
        int row = ClubhousePlanner.MID_HALL_PODIUM_Z; // plan 18's (and plan 19's), which an old room still has
        int before = Integer.MIN_VALUE;
        int after = Integer.MAX_VALUE;
        for (int beam : ClubhousePlanner.GROWN_UP_BEAM_Z) {
            assertTrue(Math.abs(beam - row) >= 3, "three clear rows or more to the beam of row " + beam);
            if (beam < row) {
                before = Math.max(before, beam);
            } else {
                after = Math.min(after, beam);
            }
        }
        assertEquals(row - before, after - row, "midway between the two beams either side of it");
        row = ClubhousePlanner.HALL_PODIUM_Z; // now against the north wall, in a hall without those beams
        for (int beam : TrophyHall.BEAM_Z) { // plan 19: the low ceiling's short beams, out from the walls
            assertTrue(Math.abs(beam - row) >= 3, "nor one of the low ceiling's: " + beam);
        }
        for (Box box : List.of(SETTINGS.box(), SETTINGS.highBox(), SETTINGS.domeBox())) {
            ClubhouseSite site = ClubhousePlanner.plan(box);
            Map<Long, String> b = RegularSpots.blocks(site.plan());
            int[] h = ClubhousePlanner.hallAt(box);
            String[] tops = {ClubhousePlanner.GOLD, ClubhousePlanner.IRON, ClubhousePlanner.COPPER_STEP};
            for (int n = 0; n < 3; n++) {
                ClubhouseSite.Spot s = site.podium().get(n);
                assertEquals(box.minY() + h[1] + 1 + ClubhousePlanner.HALL_PODIUM_TOP[n], s.y(), 1e-9,
                        "the winner's feet are on the step's top");
                assertEquals(box.minZ() + row + 0.5, s.z(), 1e-9);
                assertEquals(0f, s.yaw(), "facing the hall");
                for (int dx = 0; dx < 2; dx++) {
                    int x = box.minX() + h[0] + ClubhousePlanner.HALL_PODIUM_X[n] + dx;
                    int topY = box.minY() + h[1] + (int) Math.ceil(ClubhousePlanner.HALL_PODIUM_TOP[n]);
                    assertEquals(tops[n], b.get(RegularSpots.key(x, topY, box.minZ() + row)),
                            "gold, iron, copper: step " + (n + 1));
                    assertTrue(nothing(b.get(RegularSpots.key(x, topY + 1, box.minZ() + row))), "nothing on the step");
                }
            }
            // the room's look is kept: centred on the room's middle line, on the red runner's line
            double mid = box.minX() + h[0] + 8.0;
            assertEquals(mid, site.podium().get(0).x(), 1e-9, "1st on the room's middle line");
            assertEquals(mid - site.podium().get(2).x(), site.podium().get(1).x() - mid, 1e-9, "2nd and 3rd mirror");
            int cx = box.minX() + h[0] + (ClubhousePlanner.SECRET_CX - ClubhousePlanner.TROPHY_X0);
            assertEquals(ClubhousePlanner.TROPHY_RUG, b.get(RegularSpots.key(cx, box.minY() + h[1] + 1,
                    box.minZ() + row + 2)), "the red runs up to the stage");
            // every lantern hangs from something (never loose in the air), and none within five of a winner's head
            int lanterns = 0;
            ClubhouseSite.Spot first = site.podium().get(0);
            for (Map.Entry<Long, String> e : b.entrySet()) {
                if (!e.getValue().equals(ClubhousePlanner.HANGING)) {
                    continue;
                }
                int y = (int) ((e.getKey() << 52) >>> 52);
                int x = (int) (e.getKey() >> 38);
                int z = (int) ((e.getKey() << 26) >> 38);
                int across = x - box.minX() - h[0];
                if (y <= box.minY() + h[1] || across < 0 || across > 15 || z < box.minZ() + 32) {
                    continue; // another room's
                }
                lanterns++;
                String over = b.get(RegularSpots.key(x, y + 1, z));
                assertNotNull(over, "hung from something at " + x + "," + y + "," + z);
                assertTrue(ClubhousePlanner.id(over).matches(".*(chain|fence|gold_block)"), "hung from " + over);
                assertTrue(Math.hypot(x + 0.5 - first.x(), z + 0.5 - first.z()) > 3 || y > first.y() + 5, "clear of 1st");
            }
            assertTrue(lanterns >= 8, "lamps: " + lanterns);
        }
        // downstairs, a wing kept at its old size: the Trophy Room is seven high and keeps its podium
        Box old = SETTINGS.oldBox();
        ClubhouseSite site = ClubhousePlanner.plan(old);
        assertFalse(ClubhousePlanner.grown(old));
        for (int n = 0; n < 3; n++) {
            assertEquals(old.minY() + ClubhousePlanner.ROOM_PODIUM_HEIGHT[n] + 1, site.podium().get(n).y(), 1e-9,
                    "three, two and one, as it was");
        }
        for (int beam : ClubhousePlanner.TROPHY_BEAM_Z) {
            assertTrue(ClubhousePlanner.podiumZ(old) - beam >= 2, "no beam over or beside it: row " + beam);
        }
    }

    /** The check itself fails for what the owner saw: plan 17's gold step, three high in row 45, by the beam of row 44. */
    @Test
    void theCheckFailsForTheOldPodium() {
        Box box = SETTINGS.highBox();
        ClubhouseSite now = ClubhousePlanner.plan(box); // in the hall as it was before plan 19
        ClubhouseSite site = new ClubhouseSite(OldTrophyHall.plan(now), now.spawns(), now.podium(), now.board(),
                now.inside(), now.more());
        int[] h = ClubhousePlanner.hallAt(box);
        ClubhouseSite.Spot old = new ClubhouseSite.Spot(box.minX() + h[0] + ClubhousePlanner.HALL_PODIUM_X[0] + 1.0,
                box.minY() + h[1] + 4, box.minZ() + ClubhousePlanner.MAIN_Z + 13 + 0.5, 180f);
        List<String> wrong = wrong(site, old);
        assertTrue(wrong.stream().anyMatch(w -> w.contains("glass") && w.contains("standing space")),
                "three high: the glass roof is in the standing space: " + wrong);
        assertTrue(wrong.stream().anyMatch(w -> w.contains("_log") && w.contains("in front of the winner's face")),
                "and the beam of row 44 is at the winner's face: " + wrong);
    }
}
