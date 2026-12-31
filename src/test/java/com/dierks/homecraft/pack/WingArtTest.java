package com.dierks.homecraft.pack;

import com.dierks.homecraft.unicorn.WingColour;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The unicorn's wings as the pack has them: one shape, sixteen colours from the item, and two that move. */
class WingArtTest {

    private static final Map<String, byte[]> FILES = DressArt.files(Set.of(), Set.of());

    private static JsonObject json(String path) {
        assertNotNull(FILES.get(path), path);
        return JsonParser.parseString(new String(FILES.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyColourHasAModelForEachSide() {
        for (WingColour c : WingColour.values()) {
            for (boolean left : new boolean[]{true, false}) {
                assertTrue(WingArt.names().contains(c.model(left)), c.model(left));
                assertTrue(PackModels.modelNames().contains(c.model(left)));
                json(ClubModels.itemPath(c.model(left)));
            }
        }
        assertEquals(6, WingArt.names().size(), "sixteen dyes are one model, not sixteen");
    }

    /** The dyed wing takes as many colours as a dye has shades, and every one of them is on it; the others take none. */
    @Test
    void theItemsColoursReachTheFeathers() {
        for (String name : WingArt.names()) {
            JsonObject model = json(ClubModels.itemPath(name)).getAsJsonObject("model");
            boolean dyed = !name.contains("pearl") && !name.contains("rainbow");
            assertEquals(dyed, model.has("tints"), name);
            Set<Integer> on = new HashSet<>();
            for (JsonElement e : json(DressArt.wornModelPath(name)).getAsJsonArray("elements")) {
                for (Map.Entry<String, JsonElement> f : e.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    on.add(f.getValue().getAsJsonObject().get("tintindex").getAsInt());
                }
            }
            assertEquals(WingArt.SHADES, on.size(), name + ": " + on);
            if (dyed) {
                JsonArray tints = model.getAsJsonArray("tints");
                assertEquals(WingArt.SHADES, tints.size());
                assertEquals(WingColour.RED.shades().length, tints.size());
                for (int i = 0; i < tints.size(); i++) {
                    assertEquals("minecraft:custom_model_data", tints.get(i).getAsJsonObject().get("type").getAsString());
                    assertEquals(i, tints.get(i).getAsJsonObject().get("index").getAsInt());
                }
            }
        }
    }

    /** A client throws a whole model away for one box that reaches out of its three blocks. */
    @Test
    void everyBoxIsInsideWhatAModelMayBe() {
        for (String name : WingArt.names()) {
            JsonArray boxes = json(DressArt.wornModelPath(name)).getAsJsonArray("elements");
            assertTrue(boxes.size() > 60 && boxes.size() < 200, name + ": " + boxes.size());
            for (JsonElement e : boxes) {
                for (String end : new String[]{"from", "to"}) {
                    for (JsonElement v : e.getAsJsonObject().getAsJsonArray(end)) {
                        assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32, name + " " + e);
                    }
                }
            }
        }
    }

    /** The two that move: their pictures one under the other, as the game's animations are, and the next melts in. */
    @Test
    void thePearlAndTheRainbowMoveByThemselves() {
        for (String kind : new String[]{WingArt.PEARL, WingArt.RAINBOW}) {
            JsonObject a = json(DressArt.sheetPath(kind) + ".mcmeta").getAsJsonObject("animation");
            assertTrue(a.get("interpolate").getAsBoolean());
            assertTrue(a.get("frametime").getAsInt() >= 5, "slowly");
            int[] px = WingArt.moving(kind.equals(WingArt.RAINBOW));
            assertEquals(WingArt.SHEET * WingArt.SHEET * WingArt.FRAMES, px.length);
            for (int f = 1; f < WingArt.FRAMES; f++) { // the feathers stay, their colours move
                boolean moved = false;
                for (int i = 0; i < WingArt.SHEET * WingArt.SHEET; i++) {
                    int now = px[f * WingArt.SHEET * WingArt.SHEET + i];
                    assertEquals(px[i] >>> 24, now >>> 24);
                    moved |= px[i] != now;
                }
                assertTrue(moved);
            }
        }
        assertFalse(FILES.containsKey(DressArt.sheetPath(WingArt.DYED) + ".mcmeta"));
    }

    /** From the shoulder out: red, orange, yellow, green, blue, violet. */
    @Test
    void theRainbowHasItsColoursInOrder() {
        int[] px = WingArt.moving(true);
        int[][] rows = {{27, 8}, {20, 18}, {20, 4}, {12, 6}, {4, 6}, {4, 25}};
        for (int i = 0; i < rows.length; i++) {
            int rgb = px[rows[i][1] * WingArt.SHEET + rows[i][0]];
            int nearest = 0;
            for (int j = 0; j < WingArt.BOW.length; j++) {
                nearest = apart(rgb, WingArt.BOW[j]) < apart(rgb, WingArt.BOW[nearest]) ? j : nearest;
            }
            assertEquals(i, nearest, "row " + i + " is " + Integer.toHexString(rgb));
        }
    }

    private static double apart(int a, int b) {
        return Math.pow((a >> 16 & 255) - (b >> 16 & 255), 2) + Math.pow((a >> 8 & 255) - (b >> 8 & 255), 2)
                + Math.pow((a & 255) - (b & 255), 2);
    }
}
