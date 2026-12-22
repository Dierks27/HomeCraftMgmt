package com.dierks.homecraft.games.castle;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle's floors draw from the real plan. With {@code HCM_CASTLE_DIR} set they are written there for the owner to
 * look at; and with {@code HCM_CLIENT_ASSETS} too (a folder the game's client was unpacked to, down to
 * {@code assets/minecraft}), so are the views from the arrival spot, the air, the back and every room
 * ({@link CastleDrawings#VIEWS}), 1600 x 1000. Nothing is written in a normal test run.
 */
class CastleDrawingsTest {

    @Test
    void theFloorsDrawAndTheViewsAreWrittenWhenAsked() throws Exception {
        CastleSite site = CastlePlanner.plan(CastleSettings.defaults().box());
        String dir = System.getenv("HCM_CASTLE_DIR");
        for (Map.Entry<String, Integer> f : Map.of("ground", CastlePlanner.FEET, "gallery", CastlePlanner.GALLERY,
                "tower-room", CastlePlanner.ROOM).entrySet()) {
            BufferedImage img = CastleDrawings.floor(site, f.getValue());
            assertEquals(CastlePlanner.SIZE_X * 10, img.getWidth(), f.getKey());
            assertEquals(CastlePlanner.SIZE_Z * 10, img.getHeight());
            if (dir != null && !dir.isBlank()) {
                File out = new File(dir, "castle-floor-" + f.getKey() + ".png");
                out.getParentFile().mkdirs();
                assertTrue(ImageIO.write(img, "png", out));
            }
        }
        Path assets = CastleView.assetsFolder();
        if (dir != null && !dir.isBlank() && assets != null) {
            for (File out : CastleDrawings.write(site, assets, new File(dir), null, 1600, 1000)) {
                assertTrue(out.isFile() && out.length() > 10_000, "written: " + out);
            }
        }
        assertTrue(CastleDrawings.VIEWS.keySet().containsAll(java.util.List.of("arrival", "air", "back", "hall",
                "tea-room", "ballroom", "gallery", "tower-room")), "every view the owner asked for");
    }
}
