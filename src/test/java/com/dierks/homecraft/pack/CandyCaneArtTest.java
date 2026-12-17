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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, Santa's candy canes (the owner: "Can you make a simple model for this?"): a red and white striped candy cane
 * with a hook at its top, on a clear background, the same bytes every time; the keepsake with a gold bow and sparkle;
 * both in HCM's pack as flat item icons the owner can replace or repaint.
 */
class CandyCaneArtTest {

    private static final int N = CandyCaneArt.SIZE;

    private static boolean solid(int[] px, int x, int y) {
        return px[y * N + x] >>> 24 == 255;
    }

    private static boolean reddish(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return r > 110 && r > g * 2 && r > b * 2;
    }

    private static boolean whitish(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return r > 150 && g > 150 && b > 150 && Math.abs(r - b) < 40;
    }

    private static boolean goldish(int p) {
        int r = p >>> 16 & 0xFF;
        int g = p >>> 8 & 0xFF;
        int b = p & 0xFF;
        return r > 150 && g > 100 && b < 90 && r > b * 2;
    }

    @Test
    void twoCanesInThePack() {
        assertEquals(List.of("candy_cane", "candy_cane_keepsake"), CandyCaneArt.NAMES);
        assertEquals("hcm:candy_cane", CandyCaneArt.modelId(CandyCaneArt.CANE));
        assertEquals("hcm:candy_cane_keepsake", CandyCaneArt.modelId(CandyCaneArt.KEEPSAKE));
        assertTrue(PackModels.modelNames().containsAll(CandyCaneArt.NAMES), "in the pack's names, so a drop-in counts");
    }

    @Test
    void aStripedCaneWithAHookOnAClearSquare() {
        int[] px = CandyCaneArt.paintCane();
        assertEquals(N * N, px.length);
        int red = 0;
        int white = 0;
        int solidCount = 0;
        for (int i = 0; i < px.length; i++) {
            int a = px[i] >>> 24;
            assertTrue(a == 0 || a == 255, "clear or solid, no halo, at " + i % N + "," + i / N);
            if (a == 255) {
                solidCount++;
                red += reddish(px[i]) ? 1 : 0;
                white += whitish(px[i]) ? 1 : 0;
            }
        }
        assertTrue(red > 40 && white > 40, "red and white stripes: " + red + " red, " + white + " white");
        assertTrue(solidCount > 120 && solidCount < N * N / 2, "a cane, not a blob: " + solidCount);
        for (int[] corner : new int[][]{{0, 0}, {N - 1, 0}, {0, N - 1}, {N - 1, N - 1}, {N - 2, N - 2}}) {
            assertFalse(solid(px, corner[0], corner[1]), "a clear corner");
        }
        // the stick: down the left, the full height of its lower half
        int stick = (int) CandyCaneArt.STICK_X;
        for (int y = 14; y <= 27; y++) {
            assertTrue(solid(px, stick, y), "the stick at " + stick + "," + y);
        }
        assertFalse(solid(px, stick + 6, 24), "nothing right of the stick low down: it's a cane, not a bar");
        // the hook: over the top, and its tip hanging down on the right with a gap under the arch
        int top = (int) (CandyCaneArt.HOOK_Y - CandyCaneArt.HOOK_R);
        int mid = (int) (CandyCaneArt.STICK_X + CandyCaneArt.HOOK_R);
        assertTrue(solid(px, mid, top), "the hook's top");
        int tip = (int) (CandyCaneArt.STICK_X + 2 * CandyCaneArt.HOOK_R);
        assertTrue(solid(px, tip, (int) CandyCaneArt.HOOK_Y + 2), "the hook's tip hangs down");
        assertFalse(solid(px, mid, (int) CandyCaneArt.HOOK_Y + 1), "the open arch inside the hook");
        assertFalse(solid(px, tip, 26), "the tip is short: nothing low on the right");
    }

    @Test
    void theStripesRunAlongIt() {
        int[] px = CandyCaneArt.paintCane();
        int stick = (int) CandyCaneArt.STICK_X;
        int changes = 0;
        Boolean was = null;
        for (int y = 27; y >= 14; y--) {
            boolean r = reddish(px[y * N + stick]);
            if (was != null && r != was) {
                changes++;
            }
            was = r;
        }
        assertTrue(changes >= 4, "stripe after stripe up the stick: " + changes);
    }

    @Test
    void theKeepsakeHasAGoldBowAndSparkle() {
        int[] plain = CandyCaneArt.paintCane();
        int[] keep = CandyCaneArt.paintKeepsake();
        int gold = 0;
        int goldPlain = 0;
        for (int i = 0; i < keep.length; i++) {
            gold += keep[i] >>> 24 == 255 && goldish(keep[i]) ? 1 : 0;
            goldPlain += plain[i] >>> 24 == 255 && goldish(plain[i]) ? 1 : 0;
        }
        assertEquals(0, goldPlain, "the candy cane to eat is only red and white");
        assertTrue(gold > 25, "a gold bow and sparkle: " + gold);
        assertTrue(goldish(keep[CandyCaneArt.BOW_Y * N + CandyCaneArt.BOW_X - 4]), "the bow's loop beside the stick");
        assertTrue(solid(keep, 26, 5), "the sparkle by the hook");
        assertArrayEquals(keep, CandyCaneArt.paint(CandyCaneArt.KEEPSAKE));
        assertArrayEquals(plain, CandyCaneArt.paint(CandyCaneArt.CANE));
    }

    @Test
    void paintedTheSameEveryTimeAsPngsAnyReaderOpens() throws IOException {
        for (String name : CandyCaneArt.NAMES) {
            int[] px = CandyCaneArt.paint(name);
            assertArrayEquals(px, CandyCaneArt.paint(name), "the same pixels every time");
            byte[] png = CardArt.png(px);
            assertArrayEquals(png, CandyCaneArt.pictures().get(name), "the same bytes: the pack rebuilds only when the"
                    + " art changes");
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            assertNotNull(img);
            assertEquals(N, img.getWidth());
            assertEquals(N, img.getHeight());
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    if (px[y * N + x] >>> 24 == 0) {
                        assertEquals(0, img.getRGB(x, y) >>> 24, "clear round trip");
                    } else {
                        assertEquals(px[y * N + x], img.getRGB(x, y), "pixel round trip");
                    }
                }
            }
        }
    }

    @Test
    void eachCaneIsAnItemIconHeldLikeACane() {
        Map<String, byte[]> files = CandyCaneArt.files(Set.of(), Set.of());
        assertEquals(6, files.size());
        Map<String, String> json = new HashMap<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                json.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        for (String name : CandyCaneArt.NAMES) {
            JsonObject item = JsonParser.parseString(json.get("assets/hcm/items/" + name + ".json")).getAsJsonObject();
            assertEquals("minecraft:model", item.getAsJsonObject("model").get("type").getAsString());
            assertEquals("hcm:item/placeholder/" + name, item.getAsJsonObject("model").get("model").getAsString());
            JsonObject model = JsonParser.parseString(json.get("assets/hcm/models/item/placeholder/" + name + ".json"))
                    .getAsJsonObject();
            assertEquals("minecraft:item/handheld", model.get("parent").getAsString(), "held like a cane");
            assertEquals("hcm:item/candy/" + name, model.getAsJsonObject("textures").get("layer0").getAsString());
            assertTrue(files.containsKey("assets/hcm/textures/item/candy/" + name + ".png"));
            assertEquals("assets/hcm/textures/item/candy/" + name + ".png", CandyCaneArt.texturePath(name));
            assertNull(PackModels.problem(name, json, files.keySet()), "the pack's own self-test passes " + name);
        }
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(files.keySet()), "in what HCM writes");
    }

    @Test
    void theOwnersDropInReplacesOrRepaintsACane(@TempDir Path dir) throws IOException {
        List<String> dropIn = List.of("x/assets/hcm/items/candy_cane.json",
                "assets/hcm/textures/item/candy/candy_cane_keepsake.png", "assets/hcm/textures/item/candy/other.png");
        assertTrue(PackModels.providedBy(dropIn).contains("candy_cane"));
        assertEquals(Set.of("candy_cane_keepsake"), CandyCaneArt.repaintedBy(dropIn), "only HCM's canes");
        Map<String, byte[]> files = CandyCaneArt.files(Set.of("candy_cane"), Set.of("candy_cane_keepsake"));
        assertFalse(files.containsKey("assets/hcm/items/candy_cane.json"), "the owner's cane, all three files");
        assertFalse(files.containsKey("assets/hcm/textures/item/candy/candy_cane.png"));
        assertTrue(files.containsKey("assets/hcm/items/candy_cane_keepsake.json"), "a repainted one keeps its model");
        assertFalse(files.containsKey("assets/hcm/textures/item/candy/candy_cane_keepsake.png"));
        PackModels.write(dir, PackModels.files(Set.of(), Set.of()), Set.of(), Set.of());
        Path keep = dir.resolve("assets/hcm/textures/item/candy/candy_cane_keepsake.png");
        assertTrue(Files.exists(keep));
        PackModels.write(dir, PackModels.files(Set.of(), Set.of("candy_cane_keepsake")), Set.of(),
                Set.of("candy_cane_keepsake"));
        assertFalse(Files.exists(keep), "repainted: HCM's picture out");
    }
}
