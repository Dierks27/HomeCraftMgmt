package com.dierks.homecraft.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Wardrobe Mirror for a house as the pack draws it: a model the game can draw, the size of the blocks it stands in. */
class MirrorArtTest {

    private static final Map<String, byte[]> FILES = DressArt.files(Set.of(), Set.of());

    @Test
    void itsFilesAreInThePackAndCanBeDrawn() {
        Map<String, String> json = new HashMap<>();
        FILES.forEach((path, bytes) -> {
            if (path.endsWith(".json")) {
                json.put(path, new String(bytes, StandardCharsets.UTF_8));
            }
        });
        assertTrue(PackModels.modelNames().contains(MirrorArt.NAME));
        assertNull(PackModels.problem(MirrorArt.NAME, json, FILES.keySet()));
        assertArrayEquals(MirrorArt.sheet(), MirrorArt.sheet(), "the same bytes every time");
        assertArrayEquals(MirrorArt.panels(), MirrorArt.panels());
        assertArrayEquals(MirrorArt.glass(), MirrorArt.glass());
        // the owner's own frame, or only his own colours, stand in for it
        assertFalse(DressArt.files(Set.of(MirrorArt.NAME), Set.of()).keySet().stream().anyMatch(p -> p.contains("house_mirror")));
        String sheet = DressArt.sheetPath(MirrorArt.NAME);
        assertEquals(Set.of(sheet), DressArt.repaintedBy(Set.of("my pack/" + sheet)));
    }

    @Test
    void everyBoxIsOneTheGameDraws() {
        JsonObject model = JsonParser.parseString(new String(FILES.get(DressArt.wornModelPath(MirrorArt.NAME)),
                StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray boxes = model.getAsJsonArray("elements");
        assertEquals(MirrorArt.boxes().size(), boxes.size());
        for (JsonElement e : boxes) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = e.getAsJsonObject().getAsJsonArray("to");
            for (int i = 0; i < 3; i++) {
                double a = from.get(i).getAsDouble();
                double b = to.get(i).getAsDouble();
                assertTrue(a >= -16 && b <= 32 && a < b, e.toString());
            }
            JsonObject faces = e.getAsJsonObject().getAsJsonObject("faces");
            assertFalse(faces.keySet().isEmpty());
            for (String f : faces.keySet()) {
                JsonArray uv = faces.getAsJsonObject(f).getAsJsonArray("uv");
                for (int i = 0; i < 4; i++) {
                    assertTrue(uv.get(i).getAsDouble() >= 0 && uv.get(i).getAsDouble() <= 16);
                }
                String t = faces.getAsJsonObject(f).get("texture").getAsString().substring(1);
                assertTrue(model.getAsJsonObject("textures").has(t));
            }
        }
    }

    @Test
    void itIsThreeBlocksTallAndLeavesRoomForTheFigure() {
        double top = 0;
        for (MirrorArt.Box b : MirrorArt.boxes()) {
            top = Math.max(top, b.u1());
            assertTrue(b.u0() >= 0 && b.u1() <= 48, "on the floor, under the ceiling of a room three high");
            assertTrue(b.o0() >= 0 && b.o1() <= 17, "out of the wall behind it: " + b);
            assertTrue(Math.abs(b.a0()) <= 16 && Math.abs(b.a1()) <= 16, "less than half a block over the one beside it");
            boolean cuts = b.a0() < 9 && b.a1() > -9 && b.u0() < 33 && b.u1() > 3 && b.o0() < 13.4 && b.o1() > 1;
            assertFalse(cuts, "nothing goes through the figure: " + b);
        }
        assertEquals(48, top, 0.01);
    }

    @Test
    void onlyTheGlassIsSeeThrough() {
        for (int[] sheet : new int[][]{MirrorArt.sheet(), MirrorArt.panels()}) {
            for (int p : sheet) {
                assertTrue(p >>> 24 == 255 || p == 0);
            }
        }
        long clear = 0;
        int seen = 0;
        for (int p : MirrorArt.glass()) {
            int a = p >>> 24;
            if (a > 0) {
                seen++;
                clear += a;
            }
        }
        assertTrue(clear / seen < 60, "whoever stands behind it is seen through it: " + clear / seen);
        for (MirrorArt.Box b : MirrorArt.boxes()) {
            for (MirrorArt.Face f : b.faces()) {
                if (f != null && f.sheet().equals(MirrorArt.NAME)) { // each swatch it names is painted
                    int at = (int) (f.y() + 2) * MirrorArt.SHEET + (int) (f.x() + 2);
                    assertEquals(255, MirrorArt.sheet()[at] >>> 24, f.toString());
                }
            }
        }
    }
}
