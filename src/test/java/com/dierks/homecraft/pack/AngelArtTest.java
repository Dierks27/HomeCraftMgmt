package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.AngelArt.Limb;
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
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AngelArtTest {

    private static final Map<String, byte[]> FILES = PackModels.files(Set.of(), Set.of());

    private static JsonObject json(String path) {
        assertNotNull(FILES.get(path), path + " is in the pack");
        return JsonParser.parseString(new String(FILES.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyNameCanBeDrawn() {
        Map<String, String> json = new HashMap<>();
        FILES.forEach((p, b) -> {
            if (p.endsWith(".json")) {
                json.put(p, new String(b, StandardCharsets.UTF_8));
            }
        });
        for (String name : AngelArt.names()) {
            assertTrue(PackModels.modelNames().contains(name), name);
            assertNull(PackModels.problem(name, json, FILES.keySet()), name);
        }
        for (int s = 1; s <= AngelArt.STAGES; s++) {
            assertTrue(AngelArt.names().containsAll(List.of(AngelArt.print(s, false), AngelArt.print(s, true))));
        }
        assertTrue(AngelArt.names().containsAll(List.of(AngelArt.faint(true), AngelArt.faint(false))));
    }

    /** As many tints as pixels, each used once, and a box as big as the game's own, joint in the middle. */
    @Test
    void aLimbHasATintForEveryPixelOfASkin() {
        for (Limb l : Limb.wholes()) {
            int n = 2 * (l.wide * l.high + l.deep * l.high + l.wide * l.deep);
            assertEquals(n, AngelArt.cells(l).size());
            assertEquals(n, json(ClubModels.itemPath(l.model())).getAsJsonObject("model").getAsJsonArray("tints").size());
            JsonArray els = json(AngelArt.modelPath(l.model())).getAsJsonArray("elements");
            assertEquals(n, els.size());
            double[] lo = {99, 99, 99};
            double[] hi = {-99, -99, -99};
            for (int i = 0; i < n; i++) {
                JsonObject e = els.get(i).getAsJsonObject();
                JsonObject faces = e.getAsJsonObject("faces");
                assertEquals(1, faces.size());
                assertEquals(i, faces.entrySet().iterator().next().getValue().getAsJsonObject().get("tintindex").getAsInt());
                double area = 1;
                int flat = 0;
                for (int a = 0; a < 3; a++) {
                    double from = e.getAsJsonArray("from").get(a).getAsDouble();
                    double to = e.getAsJsonArray("to").get(a).getAsDouble();
                    lo[a] = Math.min(lo[a], from);
                    hi[a] = Math.max(hi[a], to);
                    flat += from == to ? 1 : 0;
                    area *= from == to ? 1 : to - from;
                }
                assertEquals(1, flat);
                assertEquals(1, area, "one pixel");
            }
            assertEquals(List.of((double) l.wide, (double) l.high, (double) l.deep), List.of(hi[0] - lo[0], hi[1] - lo[1],
                    hi[2] - lo[2]));
        }
    }

    private static BufferedImage picture(String name) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(FILES.get(AngelArt.texturePath(name))));
    }

    private static int painted(BufferedImage i) {
        int n = 0;
        for (int y = 0; y < i.getHeight(); y++) {
            for (int x = 0; x < i.getWidth(); x++) {
                n += i.getRGB(x, y) >>> 24 > 60 ? 1 : 0;
            }
        }
        return n;
    }

    @Test
    void thePrintGrowsAndIsHalfClear() throws IOException {
        int one = painted(picture(AngelArt.print(1, false)));
        int two = painted(picture(AngelArt.print(2, false)));
        int three = painted(picture(AngelArt.print(3, false)));
        int dress = painted(picture(AngelArt.print(3, true)));
        assertTrue(one < two && two < three && three < dress, one + " " + two + " " + three + " " + dress);
        BufferedImage whole = picture(AngelArt.print(3, true));
        BufferedImage old = picture(AngelArt.faint(true));
        assertEquals(80, whole.getWidth());
        for (int[] in : new int[][]{{40, 44}, {40, 20}, {18, 32}, {62, 32}}) {
            int a = whole.getRGB(in[0], in[1]) >>> 24;
            assertTrue(a > 90 && a < 230, "the snow's own light comes through: " + a);
            assertTrue(old.getRGB(in[0], in[1]) >>> 24 < a, "and an old one is fainter");
        }
        for (int[] out : new int[][]{{0, 0}, {79, 0}, {0, 79}, {79, 79}, {28, 12}}) {
            assertEquals(0, whole.getRGB(out[0], out[1]) >>> 24, "nothing beside it");
        }
    }

    /** One picture of another size, and the game draws every far-off block of every world less finely. */
    @Test
    void noPictureSpoilsTheOthers() throws IOException {
        for (String path : FILES.keySet()) {
            if (path.contains("/textures/block/angel/")) {
                BufferedImage i = ImageIO.read(new ByteArrayInputStream(FILES.get(path)));
                assertEquals(0, i.getWidth() % 16, path);
                assertEquals(0, i.getHeight() % 16, path);
            }
        }
    }

    @Test
    void aDressIsSpreadInItsOwnColours() throws IOException {
        for (String dress : List.of("pink", "blue", "rainbow")) {
            BufferedImage i = picture(AngelArt.spread("skirt_" + dress));
            for (int y = 1; y < 30; y++) {
                for (int x = 26; x < 54; x++) {
                    assertEquals(255, i.getRGB(x, y) >>> 24, "no hole in it: " + dress + " " + x + " " + y);
                }
            }
            assertEquals(0, i.getRGB(0, 0) >>> 24, "narrow at the waist");
        }
    }

    @Test
    void theRimIsLowAndNotTooMany() {
        for (boolean dress : new boolean[]{true, false}) {
            JsonArray els = json(AngelArt.modelPath(AngelArt.print(3, dress))).getAsJsonArray("elements");
            assertTrue(els.size() > 60 && els.size() < 220, "" + els.size());
            for (JsonElement e : els) {
                for (String c : new String[]{"from", "to"}) {
                    JsonArray p = e.getAsJsonObject().getAsJsonArray(c);
                    assertTrue(p.get(1).getAsDouble() >= 8 && p.get(1).getAsDouble() < 8.3);
                    assertTrue(p.get(0).getAsDouble() >= 0 && p.get(0).getAsDouble() <= 16);
                }
            }
        }
    }

    @Test
    void theOwnersOwnFilesWin() {
        String mine = "x/" + AngelArt.texturePath(AngelArt.HEART);
        assertEquals(Set.of(AngelArt.texturePath(AngelArt.HEART)), AngelArt.repaintedBy(List.of(mine, "x/other.png")));
        assertTrue(!AngelArt.files(Set.of(), AngelArt.repaintedBy(List.of(mine))).containsKey(AngelArt.texturePath(AngelArt.HEART)));
        assertEquals(3, AngelArt.leftOut(Set.of(AngelArt.HEART), Set.of()).size(), "its definition, its model, its picture");
    }
}
