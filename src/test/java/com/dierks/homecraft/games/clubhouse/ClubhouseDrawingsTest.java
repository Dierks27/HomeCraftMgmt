package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.PlanView;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every view the Clubhouse is drawn from ({@link ClubhouseDrawings#VIEWS}) is a place a visitor can stand in the real
 * plan. With {@code HCM_CLUBHOUSE_DIR} set, and {@code HCM_CLIENT_ASSETS} naming a folder the game's client was unpacked
 * to (down to {@code assets/minecraft}), the views are written there, 1600 x 1000. Nothing is written in a normal run.
 */
class ClubhouseDrawingsTest {

    @Test
    void everyViewIsAPlaceToStandAndIsWrittenWhenAsked() throws Exception {
        ClubhouseSite site = ClubhousePlanner.plan(ClubhouseSettings.defaults().domeBox());
        Box box = site.box();
        Map<Long, String> b = RegularSpots.blocks(site.plan());
        for (Map.Entry<String, ClubhouseDrawings.View> e : ClubhouseDrawings.VIEWS.entrySet()) {
            ClubhouseDrawings.View v = e.getValue();
            if (e.getKey().startsWith("outside")) {
                continue; // seen in flight
            }
            int x = box.minX() + (int) Math.floor(v.x());
            int z = box.minZ() + (int) Math.floor(v.z());
            assertTrue(RegularSpots.standOn(b, x, box.minY() + v.floor(), z) >= 0, "a place to stand: " + e.getKey());
            assertTrue(site.in(box.minX() + v.x(), box.minY() + v.floor(), box.minZ() + v.z()), "in a room: "
                    + e.getKey());
        }
        String dir = System.getenv("HCM_CLUBHOUSE_DIR");
        Path assets = PlanView.assetsFolder();
        if (dir != null && !dir.isBlank() && assets != null) {
            var out = ClubhouseDrawings.write(site, assets, new File(dir), null, 1600, 1000);
            assertEquals(ClubhouseDrawings.VIEWS.size(), out.size());
            for (File f : out) {
                assertTrue(f.isFile() && f.length() > 10_000, "written: " + f);
            }
        }
    }
}
