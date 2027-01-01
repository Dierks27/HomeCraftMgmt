package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FluteArt.Said;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Unicorn Flute in the pack: a picture in a slot, a box model in a hand, and the pictures it speaks in. */
class FluteArtTest {

    private static final Map<String, byte[]> FILES = DressArt.files(Set.of(), Set.of());

    private static JsonObject json(String path) {
        byte[] bytes = FILES.get(path);
        assertNotNull(bytes, path + " is in the pack");
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void aPictureInASlotAndABoxModelInAHand() {
        assertTrue(DressArt.names().contains(FluteArt.FLUTE));
        JsonObject model = json(ClubModels.itemPath(FluteArt.FLUTE)).getAsJsonObject("model");
        assertEquals("minecraft:display_context", model.get("property").getAsString());
        JsonObject held = model.getAsJsonArray("cases").get(0).getAsJsonObject();
        Set<String> when = new HashSet<>();
        held.getAsJsonArray("when").forEach(e -> when.add(e.getAsString()));
        assertEquals(Set.of("thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand",
                "firstperson_lefthand"), when);
        assertEquals("hcm:item/dressup/unicorn_flute", held.getAsJsonObject("model").get("model").getAsString());
        assertEquals("hcm:item/placeholder/unicorn_flute", model.getAsJsonObject("fallback").get("model").getAsString());
        assertTrue(FILES.containsKey(DressArt.iconPath(FluteArt.FLUTE)));

        JsonObject boxes = json(DressArt.wornModelPath(FluteArt.FLUTE));
        for (String w : when) {
            assertNotNull(boxes.getAsJsonObject("display").getAsJsonObject(w), w);
        }
        assertTrue(FILES.containsKey(DressArt.sheetPath(FluteArt.FLUTE)));
        double low = 99;
        double high = -99;
        for (JsonElement e : boxes.getAsJsonArray("elements")) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = e.getAsJsonObject().getAsJsonArray("to");
            for (int i = 0; i < 3; i++) {
                assertTrue(from.get(i).getAsDouble() < to.get(i).getAsDouble() && from.get(i).getAsDouble() >= -16
                        && to.get(i).getAsDouble() <= 32);
            }
            low = Math.min(low, from.get(1).getAsDouble());
            high = Math.max(high, to.get(1).getAsDouble());
        }
        assertTrue(high - low > 16 && high - low < 20, "about a block long: " + (high - low));
    }

    /** Each picture is one letter with spaces round it that add up to nothing, so the words stay where they are. */
    @Test
    void thePicturesOverTheHotBarTakeNoRoomInTheWords() throws IOException {
        JsonArray providers = json(FluteArt.FONT_PATH).getAsJsonArray("providers");
        Map<Character, Integer> pen = new HashMap<>();
        Map<Character, BufferedImage> letters = new HashMap<>();
        for (JsonElement e : providers) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("space")) {
                p.getAsJsonObject("advances").entrySet().forEach(a -> pen.put(a.getKey().charAt(0),
                        a.getValue().getAsInt()));
                continue;
            }
            assertEquals("bitmap", p.get("type").getAsString());
            assertTrue(p.get("ascent").getAsInt() <= p.get("height").getAsInt(), "or the client refuses the font");
            String file = p.get("file").getAsString();
            assertTrue(file.startsWith("hcm:font/"), file);
            byte[] png = FILES.get("assets/hcm/textures/" + file.substring("hcm:".length()));
            assertNotNull(png, file);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            assertEquals(p.get("height").getAsInt(), img.getHeight(), "a pixel is a pixel");
            letters.put(p.getAsJsonArray("chars").get(0).getAsString().charAt(0), img);
        }
        assertEquals(Said.values().length, letters.size());
        for (Said s : Said.values()) {
            String text = s.text();
            BufferedImage img = letters.get(text.charAt(1));
            assertNotNull(img, s + " has its letter");
            int right = 0; // as the client measures it: the last column with anything in it, and one more
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    if (img.getRGB(x, y) >>> 24 != 0) {
                        right = Math.max(right, x + 1);
                        assertTrue(y < FluteArt.TALL - FluteArt.FOOT, s + ": clear at the foot, where the words are");
                    }
                }
            }
            assertTrue(right > 48, s + ": two pictures side by side");
            assertEquals(0, pen.get(text.charAt(0)) + right + 1 + pen.get(text.charAt(2)), s + " takes no room");
        }
        assertEquals(Said.values().length, List.of(Said.values()).stream().map(Said::text).distinct().count());
    }
}
