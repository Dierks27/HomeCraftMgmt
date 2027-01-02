package com.dierks.homecraft.pack;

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
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stadium's pictures and models: all there, inside what the game allows, and every word of the crowd has its model. */
class StadiumArtTest {

    private static final Map<String, byte[]> FILES = StadiumArt.files(null, null);

    private static JsonObject json(String path) {
        return JsonParser.parseString(new String(FILES.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everythingIsThereAndInsideTheLimits() throws IOException {
        long bytes = 0;
        for (Map.Entry<String, byte[]> f : FILES.entrySet()) {
            bytes += f.getValue().length;
            if (f.getKey().endsWith(".png")) { // or the game can make no smaller ones, of anything
                BufferedImage i = ImageIO.read(new ByteArrayInputStream(f.getValue()));
                assertEquals(0, i.getWidth() % 16, f.getKey());
                assertEquals(0, i.getHeight() % 16, f.getKey());
                continue;
            }
            Matcher m = Pattern.compile("\"hcm:([a-z0-9_/]+)\"").matcher(new String(f.getValue(), StandardCharsets.UTF_8));
            while (m.find()) {
                String id = m.group(1);
                String path = "assets/hcm/" + (id.startsWith("block/") ? "textures/" + id + ".png" : "models/" + id + ".json");
                assertTrue(FILES.containsKey(path), f.getKey() + " wants " + path);
            }
            if (f.getKey().contains("/models/")) {
                for (JsonElement e : json(f.getKey()).getAsJsonArray("elements")) {
                    for (String end : new String[]{"from", "to"}) {
                        JsonArray at = e.getAsJsonObject().getAsJsonArray(end);
                        for (JsonElement v : at) {
                            assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32, f.getKey() + " " + at);
                        }
                    }
                }
            }
        }
        assertTrue(bytes < 300_000, bytes + " bytes");
    }

    @Test
    void everyWordOfTheCrowdHasItsModel() {
        String item = new String(FILES.get("assets/hcm/items/" + StadiumArt.CROWD + ".json"), StandardCharsets.UTF_8);
        for (int wide : StadiumArt.WIDTHS) {
            for (int kind = 0; kind < 11; kind++) {
                for (StadiumArt.Mood mood : StadiumArt.Mood.values()) {
                    assertTrue(item.contains("\"when\":\"" + StadiumArt.crowd(wide, kind, mood) + "\""));
                }
            }
        }
        String near = new String(FILES.get("assets/hcm/items/" + StadiumArt.NEAR + ".json"), StandardCharsets.UTF_8);
        for (StadiumArt.Mood mood : StadiumArt.Mood.values()) {
            assertTrue(near.contains("\"when\":\"" + StadiumArt.near(mood) + "\""));
        }
        assertEquals(7, StadiumArt.names().size());
    }
}
