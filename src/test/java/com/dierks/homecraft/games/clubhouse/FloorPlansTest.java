package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wing's floor plans ({@link FloorPlans}) draw for the grown wing; with {@code HCM_FLOORPLAN_DIR} set (and
 * {@code HCM_FLOORPLAN_PREFIX}, "rooms" if not) they are written there as PNGs for the owner to look at, with the side
 * views (0.61.0). Nothing is written in a normal test run. Plan 17: the high box (the high Parlor and the attic: three
 * floors) is the one written; the box at its old height still draws its two.
 */
class FloorPlansTest {

    @Test
    void theWingsFloorsDrawAndAreWrittenWhenAsked() throws Exception {
        Box low = ClubhouseSettings.defaults().box();
        assertEquals(2, FloorPlans.floors(low).size(), "a box at its old height: downstairs and upstairs");
        Box box = ClubhouseSettings.defaults().highBox();
        ClubhouseSite site = ClubhousePlanner.plan(box);
        List<FloorPlans.Floor> floors = FloorPlans.floors(box);
        assertEquals(3, floors.size(), "plan 17: downstairs, the high Parlor and the attic");
        for (FloorPlans.Floor f : floors) {
            BufferedImage img = FloorPlans.draw(site, f);
            assertTrue(img.getWidth() > 32 * FloorPlans.CELL && img.getHeight() > 30 * FloorPlans.CELL);
            assertFalse(f.markers().isEmpty(), "places to mark: " + f.name());
        }
        for (FloorPlans.Cut c : FloorPlans.cuts(box)) {
            BufferedImage img = FloorPlans.drawCut(site, c);
            assertTrue(img.getHeight() > box.sizeY() * 16, "the whole height: " + c.name());
        }
        String dir = System.getenv("HCM_FLOORPLAN_DIR");
        if (dir != null && !dir.isBlank()) {
            String prefix = System.getenv().getOrDefault("HCM_FLOORPLAN_PREFIX", "rooms");
            for (File out : FloorPlans.write(site, new File(dir), prefix)) {
                assertTrue(out.isFile() && out.length() > 1000, "written: " + out);
            }
        }
    }
}
