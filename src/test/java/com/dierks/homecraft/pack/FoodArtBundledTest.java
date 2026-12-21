package com.dierks.homecraft.pack;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.65.0, the owner's own food pictures: the jar holds one PNG per Kitchen picture ({@code /art/food/<id>.png}), and
 * the pack gets those bytes as they are instead of the pictures painted in code.
 */
class FoodArtBundledTest {

    @Test
    void everyPictureHasTheOwnersArt() {
        for (String name : FoodArt.names()) {
            byte[] b = FoodArt.bundled(name);
            assertNotNull(b, "the jar has the owner's picture of " + name);
            assertTrue(FoodArt.isPng(b), name + " is a PNG");
            ByteBuffer header = ByteBuffer.wrap(b, 16, 10);
            int w = header.getInt();
            int h = header.getInt();
            assertEquals(w, h, name + " is square");
            assertTrue(w == 16 || w == 32 || w == 64 || w == 128, name + " is 16, 32, 64 or 128 across: " + w);
            assertEquals(8, header.get(), name + " has 8 bits a channel");
            assertEquals(6, header.get(), name + " is RGBA, so its background can be clear");
        }
    }

    @Test
    void thePackGetsTheOwnersBytesUnchanged() {
        Map<String, byte[]> pictures = FoodArt.pictures();
        assertEquals(FoodArt.names().size(), pictures.size());
        for (String name : FoodArt.names()) {
            assertArrayEquals(FoodArt.bundled(name), pictures.get(name), name + " goes into the pack as it is");
        }
        Map<String, byte[]> files = FoodArt.files(java.util.Set.of(), java.util.Set.of());
        assertArrayEquals(FoodArt.bundled("pizza"), files.get(FoodArt.texturePath("pizza")));
    }

    @Test
    void theSameBytesEveryTime() {
        assertArrayEquals(FoodArt.bundled("brownie"), FoodArt.bundled("brownie"),
                "so the pack's SHA-1 does not change from one start to the next");
    }

    @Test
    void aNameWithoutArtKeepsThePaintedPicture() throws Exception {
        assertNull(FoodArt.bundled("no_such_food"));
        try (InputStream in = FoodArt.class.getResourceAsStream(FoodArt.BUNDLED + "no_such_food.png")) {
            assertNull(in);
        }
        assertFalse(FoodArt.isPng(new byte[0]));
        assertFalse(FoodArt.isPng("not a picture, just some words that are long".getBytes()));
    }
}
