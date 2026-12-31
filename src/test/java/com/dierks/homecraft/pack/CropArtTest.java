package com.dierks.homecraft.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, the farm's growing plants in HCM's pack ({@link CropArt}): four stages of each of the six crops, each vanilla's
 * crop model with a 16 x 16 picture under {@code textures/block/} (the block atlas the model's planes read), clear or
 * solid pixels, the same bytes every time; growing (each stage has more plant than the one before); the ripe one with its
 * fruit's colour; registered in the pack's names, so the owner's drop-in can replace or repaint a stage.
 */
class CropArtTest {

    private static final int N = CropArt.SIZE;

    private static int solid(int[] px) {
        int n = 0;
        for (int p : px) {
            n += p >>> 24 == 255 ? 1 : 0;
        }
        return n;
    }

    private static int count(int[] px, java.util.function.IntPredicate colour) {
        int n = 0;
        for (int p : px) {
            if (p >>> 24 == 255 && colour.test(p & 0xFFFFFF)) {
                n++;
            }
        }
        return n;
    }

    private static boolean red(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return r > 120 && r > g * 2 && r > b * 2;
    }

    private static boolean yellow(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return r > 150 && g > 110 && b < 100;
    }

    private static boolean paleGreen(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return g > 200 && r > 150 && b < 170;
    }

    @Test
    void twentyFourStagesInThePack() {
        List<String> names = CropArt.names();
        assertEquals(24, names.size());
        assertEquals(24, new HashSet<>(names).size());
        assertEquals("crop_tomato_0", names.get(0));
        assertEquals("crop_chili_pepper_3", names.get(23));
        assertEquals("hcm:crop_rice_2", CropArt.modelId("rice", 2));
        assertEquals(com.dierks.homecraft.food.FoodTag.PRODUCE, CropArt.CROPS, "the Kitchen's crops, in order");
        assertTrue(PackModels.modelNames().containsAll(names), "in the pack's names, so a drop-in counts");
        for (String n : names) {
            assertFalse(ClubModels.all().stream().anyMatch(m -> m.name().equals(n)), n + " is no Clubhouse model");
            assertFalse(BallArt.names().contains(n) || CandyCaneArt.NAMES.contains(n) || CardArt.names().contains(n));
        }
    }

    @Test
    void clearOrSolidAndTheSameEveryTime() {
        for (String crop : CropArt.CROPS) {
            for (int s = 0; s < CropArt.STAGES; s++) {
                int[] px = CropArt.paint(crop, s);
                assertEquals(N * N, px.length);
                for (int i = 0; i < px.length; i++) {
                    int a = px[i] >>> 24;
                    assertTrue(a == 0 || a == 255, crop + " " + s + " at " + i);
                }
                assertArrayEquals(px, CropArt.paint(crop, s));
                assertArrayEquals(CropArt.png(px), CropArt.png(CropArt.paint(crop, s)), "the same bytes");
                int[] bottom = new int[N];
                System.arraycopy(px, (N - 1) * N, bottom, 0, N);
                assertTrue(solid(bottom) > 0, crop + " " + s + " stands on the ground (its bottom row has a stem)");
            }
        }
    }

    @Test
    void eachStageHasMorePlantThanTheLast() {
        for (String crop : CropArt.CROPS) {
            int last = 0;
            for (int s = 0; s < CropArt.STAGES; s++) {
                int n = solid(CropArt.paint(crop, s));
                assertTrue(n > last, crop + " stage " + s + " (" + n + ") grew from " + last);
                last = n;
            }
        }
    }

    @Test
    void theRipePlantShowsItsFruit() {
        assertTrue(count(CropArt.paint("tomato", 3), CropArtTest::red) >= 20, "red tomatoes");
        assertTrue(count(CropArt.paint("strawberry", 3), CropArtTest::red) >= 20, "red strawberries");
        assertTrue(count(CropArt.paint("chili_pepper", 3), CropArtTest::red) >= 12, "red chilis");
        assertTrue(count(CropArt.paint("corn", 3), CropArtTest::yellow) >= 15, "yellow ears of corn");
        assertTrue(count(CropArt.paint("rice", 3), CropArtTest::yellow) >= 12, "golden rice");
        assertTrue(count(CropArt.paint("lettuce", 3), CropArtTest::paleGreen) >= 40, "a round lettuce heart");
        for (String crop : CropArt.CROPS) {
            for (int s = 0; s < 2; s++) {
                int[] px = CropArt.paint(crop, s);
                assertEquals(0, count(px, CropArtTest::red), crop + " " + s + ": no fruit yet");
            }
        }
    }

    @Test
    void thePngsAreTheirPictures() throws IOException {
        for (String name : CropArt.names()) {
            byte[] png = CropArt.pictures().get(name);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            assertNotNull(img, name);
            assertEquals(N, img.getWidth());
            assertEquals(N, img.getHeight());
            int[] px = CropArt.paint(name);
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    int want = px[y * N + x];
                    int got = img.getRGB(x, y);
                    if (want >>> 24 == 0) {
                        assertEquals(0, got >>> 24, name + " clear at " + x + "," + y);
                    } else {
                        assertEquals(want, got, name + " at " + x + "," + y);
                    }
                }
            }
        }
    }

    @Test
    void theFilesAreVanillasPlantModelWithTheStagesPicture() {
        Map<String, byte[]> files = CropArt.files(Set.of(), Set.of());
        assertEquals(24 * 3, files.size());
        String name = CropArt.name("corn", 3);
        JsonObject def = JsonParser.parseString(new String(files.get(ClubModels.itemPath(name)), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("hcm:item/placeholder/" + name, def.getAsJsonObject("model").get("model").getAsString());
        JsonObject model = JsonParser.parseString(new String(files.get(ClubModels.placeholderModelPath(name)),
                StandardCharsets.UTF_8)).getAsJsonObject();
        // two planes corner to corner, like a flower: no plane is seen edge-on from the front (vanilla's crop model,
        // used until 0.65.1, showed two as thin green strips beside the plant on a real client)
        assertEquals("minecraft:block/cross", model.get("parent").getAsString());
        assertEquals("hcm:block/crops/" + name, model.getAsJsonObject("textures").get("cross").getAsString(),
                "under the name vanilla's cross model reads");
        assertEquals("hcm:block/crops/" + name, model.getAsJsonObject("textures").get("particle").getAsString());
        assertFalse(model.getAsJsonObject("textures").has("crop"));
        assertFalse(model.has("elements"), "vanilla's own planes: how they are written differs between 26.2 and 26.3");
        // in a menu slot the planes are seen from the front, 14.4 of 16 wide: widened back to the slot
        com.google.gson.JsonArray gui = model.getAsJsonObject("display").getAsJsonObject("gui").getAsJsonArray("scale");
        assertEquals(1.0, gui.get(0).getAsDouble() * 14.4 / 16, 0.001);
        assertEquals(1.0, gui.get(1).getAsDouble(), 0.0);
        for (String stage : CropArt.names()) {
            assertTrue(new String(files.get(ClubModels.placeholderModelPath(stage)), StandardCharsets.UTF_8)
                    .startsWith("{\"parent\":\"minecraft:block/cross\""), stage);
        }
        assertEquals("assets/hcm/textures/block/crops/crop_corn_3.png", CropArt.texturePath(name),
                "under block/: the block atlas, which the model's planes read on 26.x");
        assertTrue(files.containsKey(CropArt.texturePath(name)));
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(files.keySet()), "in the pack's files");
        // the drop-in model check finds nothing wrong with it (the texture is in the source, the parent is vanilla)
        Map<String, String> json = new java.util.HashMap<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                json.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        assertEquals(null, PackModels.problem(name, json, files.keySet()));
    }

    @Test
    void theOwnersDropInReplacesOrRepaintsAStage() {
        String name = CropArt.name("tomato", 3);
        Map<String, byte[]> replaced = CropArt.files(Set.of(name), Set.of());
        assertFalse(replaced.containsKey(ClubModels.itemPath(name)));
        assertFalse(replaced.containsKey(CropArt.texturePath(name)));
        Map<String, byte[]> repainted = CropArt.files(Set.of(), Set.of(name));
        assertTrue(repainted.containsKey(ClubModels.itemPath(name)), "the model stays ...");
        assertFalse(repainted.containsKey(CropArt.texturePath(name)), "... the owner's picture is drawn");
        assertEquals(Set.of(name), CropArt.repaintedBy(List.of("mine/assets/hcm/textures/block/crops/" + name + ".png",
                "assets/hcm/textures/block/crops/not_a_crop.png", "assets/hcm/textures/item/crops/" + name + ".png")));
        assertEquals(Set.of(name), PackModels.providedBy(List.of("assets/hcm/items/" + name + ".json")));
    }

    @Test
    void writingLeavesOutWhatTheOwnerHas(@TempDir Path dir) throws IOException {
        String name = CropArt.name("lettuce", 2);
        PackModels.write(dir, PackModels.files(Set.of(), Set.of()), Set.of(), Set.of());
        assertTrue(Files.exists(dir.resolve(CropArt.texturePath(name))));
        PackModels.write(dir, PackModels.files(Set.of(), Set.of(name)), Set.of(), Set.of(name));
        assertFalse(Files.exists(dir.resolve(CropArt.texturePath(name))), "repainted: HCM's picture comes out");
        assertTrue(Files.exists(dir.resolve(ClubModels.itemPath(name))));
        PackModels.write(dir, PackModels.files(Set.of(name), Set.of()), Set.of(name), Set.of());
        assertFalse(Files.exists(dir.resolve(ClubModels.itemPath(name))), "replaced: all of it comes out");
    }

    @Test
    void thePlantsNamespaceHasANameForJade() {
        // Jade's box under a plant ended with "homecraft" (the namespace the plant's label carries): the pack names it
        Map<String, byte[]> files = PackModels.files(Set.of(), Set.of());
        assertEquals("assets/hcm/lang/en_us.json", PackModels.LANG_PATH);
        JsonObject lang = JsonParser.parseString(new String(files.get(PackModels.LANG_PATH), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("HomeCraft Management", lang.get("jade.modName.homecraft").getAsString());
        assertEquals(java.util.Set.of("jade.modName.homecraft", FootballArt.EITHER), lang.keySet(), "and nothing else: no vanilla word is changed");
        assertEquals("homecraft", PackModels.MOD_NAMESPACE);
        assertArrayEquals(files.get(PackModels.LANG_PATH), PackModels.files(Set.of("pizza"), Set.of("donut"))
                .get(PackModels.LANG_PATH), "whatever the owner's drop-ins replace");
    }
}
