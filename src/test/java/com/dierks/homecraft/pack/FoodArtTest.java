package com.dierks.homecraft.pack;

import com.dierks.homecraft.food.FoodCatalog;
import com.dierks.homecraft.food.FoodTag;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63, the Kitchen's pictures: every food, ingredient, produce and seed packet is a 32 x 32 flat icon on a clear square,
 * the same bytes every time, each its own picture; all in HCM's pack as {@code hcm:<id>}, where the owner's drop-in can
 * replace or repaint any of them.
 */
class FoodArtTest {

    private static final int N = FoodArt.SIZE;

    @Test
    void everyKitchenItemHasAPicture() {
        Set<String> want = new TreeSet<>(FoodCatalog.ids());
        for (String p : FoodTag.PRODUCE) {
            want.add(p);
            want.add(FoodTag.seedsOf(p));
        }
        want.add(FoodArt.COOKBOOK); // 0.64.0: the Cookbook item, and the arrow on its pages
        want.add(FoodArt.ARROW);
        assertEquals("cookbook", FoodArt.COOKBOOK);
        assertEquals("hcm:cookbook", FoodArt.modelId(com.dierks.homecraft.food.CookbookItem.ID));
        assertEquals(want, new TreeSet<>(FoodArt.names()), "the dishes, the produce, the seeds and the Cookbook's two");
        assertEquals(List.of(), FoodArt.missing());
        assertTrue(PackModels.modelNames().containsAll(FoodArt.names()), "in the pack's names, so a drop-in counts");
        assertEquals("hcm:pizza", FoodArt.modelId("pizza"));
        assertEquals("assets/hcm/textures/item/food/pizza.png", FoodArt.texturePath("pizza"));
        assertFalse(FoodArt.draws("nope"));
        assertFalse(FoodArt.draws(null));
    }

    @Test
    void theNamesAreTheirOwn() {
        Set<String> others = new HashSet<>();
        for (ClubModels.Model m : ClubModels.all()) {
            others.add(m.name());
        }
        others.addAll(CardArt.names());
        others.addAll(BallArt.names());
        others.addAll(CandyCaneArt.NAMES);
        for (String n : FoodArt.names()) {
            assertFalse(others.contains(n), "no other model is called " + n);
        }
    }

    @Test
    void eachPictureIsAnIconOnAClearSquare() {
        Map<String, String> seen = new HashMap<>();
        for (String name : FoodArt.names()) {
            int[] px = FoodArt.paint(name);
            assertEquals(N * N, px.length, name);
            int solid = 0;
            for (int i = 0; i < px.length; i++) {
                int a = px[i] >>> 24;
                assertTrue(a == 0 || a == 255, name + ": clear or solid, no halo, at " + i % N + "," + i / N);
                solid += a == 255 ? 1 : 0;
            }
            assertTrue(solid > N * N / 6, name + " fills its square: " + solid);
            assertTrue(solid < N * N * 15 / 16, name + " is a shape, not a block: " + solid);
            assertFalse(px[0] >>> 24 == 255 && px[N - 1] >>> 24 == 255 && px[N * N - 1] >>> 24 == 255
                    && px[N * (N - 1)] >>> 24 == 255, name + " has a clear corner");
            assertArrayEquals(px, FoodArt.paint(name), name + " is the same every time");
            String key = Arrays.toString(px);
            String other = seen.put(key, name);
            assertNull(other, name + " and " + other + " are the same picture");
            int colours = new HashSet<>(Arrays.stream(px).filter(p -> p >>> 24 == 255).boxed().toList()).size();
            assertTrue(colours >= 4, name + " has some colour to it: " + colours);
        }
    }

    @Test
    void theOutlineIsDarker() {
        // a solid pixel at the picture's rim is darker than the same food's middle (it reads on any background)
        int[] px = FoodArt.paint("tomato");
        int x = 0;
        while (px[18 * N + x] >>> 24 != 255) {
            x++;
        }
        int edge = px[18 * N + x];
        int middle = px[18 * N + 16];
        assertEquals(255, edge >>> 24);
        assertTrue(lum(edge) < lum(middle), "rim " + Integer.toHexString(edge) + " middle " + Integer.toHexString(middle));
    }

    private static int lum(int p) {
        return (p >>> 16 & 0xFF) + (p >>> 8 & 0xFF) + (p & 0xFF);
    }

    @Test
    void inThePackAsFlatIcons() throws Exception {
        Map<String, byte[]> files = FoodArt.files(Set.of(), Set.of());
        assertEquals(FoodArt.names().size() * 3, files.size(), "a definition, a model and a picture each");
        JsonObject def = JsonParser.parseString(new String(files.get("assets/hcm/items/pizza.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("hcm:item/placeholder/pizza", def.getAsJsonObject("model").get("model").getAsString());
        JsonObject model = JsonParser.parseString(new String(files.get("assets/hcm/models/item/placeholder/pizza.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("minecraft:item/generated", model.get("parent").getAsString());
        assertEquals("hcm:item/food/pizza", model.getAsJsonObject("textures").get("layer0").getAsString());
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(files.get(FoodArt.texturePath("pizza"))));
        // 0.65.0: the pack's picture is the owner's own where the jar has one (FoodArtBundledTest), at its own size
        assertEquals(img.getWidth(), img.getHeight(), "a square picture");
        assertTrue(img.getWidth() >= N, "at least as fine as the painted one");
        // every one passes the pack's own self-test
        Map<String, String> json = new HashMap<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                json.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        for (String name : FoodArt.names()) {
            assertNull(PackModels.problem(name, json, files.keySet()), name + " can be drawn");
        }
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(files.keySet()), "in HCM's pack");
    }

    @Test
    void theOwnerCanReplaceOrRepaintOne() throws Exception {
        Map<String, byte[]> files = FoodArt.files(Set.of("taco"), Set.of("pizza"));
        assertFalse(files.containsKey("assets/hcm/items/taco.json"), "the owner's taco");
        assertFalse(files.containsKey(FoodArt.texturePath("taco")));
        assertTrue(files.containsKey("assets/hcm/items/pizza.json"), "HCM's pizza model ...");
        assertFalse(files.containsKey(FoodArt.texturePath("pizza")), "... with the owner's picture");
        assertEquals(Set.of("pizza"), FoodArt.repaintedBy(List.of("assets/hcm/textures/item/food/pizza.png",
                "mypack/assets/hcm/textures/item/food/nope.png", "assets/hcm/textures/item/pizza.png")));
        assertEquals(Set.of("taco"), PackModels.providedBy(List.of("assets/hcm/items/taco.json")));
    }

    @Test
    void aRepaintedPictureIsLeftOutOnDisk(@TempDir Path dir) throws Exception {
        PackModels.write(dir, PackModels.files(Set.of(), Set.of()), Set.of(), Set.of());
        assertTrue(Files.exists(dir.resolve(FoodArt.texturePath("donut"))));
        PackModels.write(dir, PackModels.files(Set.of(), Set.of("donut")), Set.of(), Set.of("donut"));
        assertFalse(Files.exists(dir.resolve(FoodArt.texturePath("donut"))), "the owner's donut picture wins");
        assertTrue(Files.exists(dir.resolve("assets/hcm/items/donut.json")));
    }
}
