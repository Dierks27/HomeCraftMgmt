package com.dierks.homecraft.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rudolph's nose, the two golf tiles and the dimmed snowball: in the jar, in the pack, and what they look like. */
class PlayArtTest {

    private static BufferedImage picture(String name) throws IOException {
        byte[] png = PlayArt.pictures().get(name);
        assertNotNull(png, name + " is in the jar");
        BufferedImage i = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(PlayArt.SIZE, i.getWidth(), name);
        assertEquals(PlayArt.SIZE, i.getHeight(), name);
        return i;
    }

    private static boolean solid(BufferedImage i, int x, int y) {
        return x >= 0 && y >= 0 && x < i.getWidth() && y < i.getHeight() && i.getRGB(x, y) >>> 24 == 255;
    }

    private static int lum(int p) {
        return ((p >> 16 & 255) * 3 + (p >> 8 & 255) * 6 + (p & 255)) / 10;
    }

    @Test
    void everyPictureHasAClearGroundAndADarkOutline() throws IOException {
        for (String name : PlayArt.PAINTED) {
            BufferedImage i = picture(name);
            int full = 0;
            int edge = 0;
            int dark = 0;
            for (int y = 0; y < PlayArt.SIZE; y++) {
                for (int x = 0; x < PlayArt.SIZE; x++) {
                    int a = i.getRGB(x, y) >>> 24;
                    assertTrue(a == 0 || a == 255, name + ": no halo");
                    if (a == 0) {
                        continue;
                    }
                    full++;
                    if (!solid(i, x - 1, y) || !solid(i, x + 1, y) || !solid(i, x, y - 1) || !solid(i, x, y + 1)) {
                        edge++;
                        dark += lum(i.getRGB(x, y)) < 90 ? 1 : 0;
                    }
                }
            }
            assertTrue(full > 1100 && full < 3000, name + " fills its slot and leaves some clear: " + full);
            assertTrue(dark >= edge * 0.9, name + " has a dark outline: " + dark + " of " + edge);
        }
    }

    @Test
    void theNoseIsRoundRedAndShiny() throws IOException {
        BufferedImage i = picture(PlayArt.NOSE);
        int red = 0;
        int full = 0;
        int shine = 0;
        for (int y = 0; y < PlayArt.SIZE; y++) {
            for (int x = 0; x < PlayArt.SIZE; x++) {
                if (!solid(i, x, y)) {
                    continue;
                }
                full++;
                assertTrue(Math.hypot(x + 0.5 - 32, y + 0.5 - 33) < 28.5, "round");
                int p = i.getRGB(x, y);
                int r = p >> 16 & 255;
                int g = p >> 8 & 255;
                int b = p & 255;
                red += r > 2 * g && r > 2 * b ? 1 : 0;
                shine += r > 240 && g > 240 && b > 240 ? 1 : 0;
            }
        }
        assertTrue(red > full * 0.9, "really red: " + red + " of " + full);
        assertTrue(shine >= 40, "with a white shine");
    }

    @Test
    void eachHasItsFilesInThePack() {
        Map<String, byte[]> files = PlayArt.files(Set.of(), Set.of());
        for (String name : PlayArt.PAINTED) {
            JsonObject item = JsonParser.parseString(new String(files.get(ClubModels.itemPath(name)),
                    StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("model");
            assertEquals("hcm:item/placeholder/" + name, item.get("model").getAsString());
            JsonObject model = JsonParser.parseString(new String(files.get(ClubModels.placeholderModelPath(name)),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("hcm:item/play/" + name, model.getAsJsonObject("textures").get("layer0").getAsString());
            assertNotNull(files.get("assets/hcm/textures/item/play/" + name + ".png"));
        }
        JsonObject closed = JsonParser.parseString(new String(files.get(ClubModels.itemPath(PlayArt.SNOWBALL_CLOSED)),
                StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("model");
        assertEquals("minecraft:item/snowball", closed.get("model").getAsString(), "the snowball everybody knows");
        int tint = closed.getAsJsonArray("tints").get(0).getAsJsonObject().get("value").getAsInt();
        assertTrue(lum(tint) > 90 && lum(tint) < 150, "dimmed, and still to be seen");
        assertEquals(3 * PlayArt.PAINTED.size() + 1, files.size());
        assertTrue(PackModels.modelNames().containsAll(PlayArt.NAMES));
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(files.keySet()));
    }

    @Test
    void theOwnersOwnTakesItsPlace() {
        assertEquals(Set.of(PlayArt.GOLF_WEEK), PlayArt.repaintedBy(List.of("pack/assets/hcm/textures/item/play/"
                + PlayArt.GOLF_WEEK + ".png", "assets/hcm/textures/item/play/other.png")));
        Map<String, byte[]> files = PlayArt.files(Set.of(PlayArt.NOSE, PlayArt.SNOWBALL_CLOSED),
                Set.of(PlayArt.GOLF_WEEK));
        assertFalse(files.containsKey(ClubModels.itemPath(PlayArt.NOSE)));
        assertFalse(files.containsKey(ClubModels.itemPath(PlayArt.SNOWBALL_CLOSED)));
        assertFalse(files.containsKey(PlayArt.texturePath(PlayArt.GOLF_WEEK)), "only repainted");
        assertTrue(files.containsKey(ClubModels.itemPath(PlayArt.GOLF_WEEK)));
    }
}
