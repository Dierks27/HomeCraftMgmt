package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.pack.CropArt;
import org.bukkit.util.Transformation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where a plant's picture stands. The pack's plant model is vanilla's {@code block/cross}, which starts at the bottom
 * of its block; farmland is a sixteenth short of a block, so the picture is let down by that much and stands on the
 * soil, as it did with vanilla's crop model (which had the sixteenth built in).
 */
class PlantViewsTest {

    @Test
    void thePictureStandsOnTheFarmland() {
        assertEquals("minecraft:block/cross", CropArt.PARENT, "the model this is worked out for");
        for (Crop crop : Crop.values()) {
            for (int stage = 0; stage <= Crop.RIPE; stage++) {
                Transformation t = PlantViews.modelTransform(crop, stage);
                float h = t.getScale().y;
                assertTrue(h >= 1, crop + " " + stage + " is never squashed");
                assertEquals(1f, t.getScale().x, crop + " keeps its width");
                assertEquals(1f, t.getScale().z);
                // the display is at the middle of the block over the farmland; the model's foot is half a block
                // (times its height) under its own middle
                float foot = t.getTranslation().y - h / 2f;
                assertEquals(-0.5f - 1 / 16f, foot, 1e-5, crop + " " + stage + ": on the farmland's top, a sixteenth"
                        + " under the block's own floor");
                assertEquals(0f, t.getTranslation().x);
                assertEquals(0f, t.getTranslation().z);
            }
        }
    }
}
