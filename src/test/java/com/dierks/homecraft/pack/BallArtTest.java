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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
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
 * 0.61.0, the ball pit's balls (the owner: "Is there any way we can recolor the balls so we don't have to use apples in
 * the ball pit? I ask because Lilah keeps asking if we can eat them."): seven bright plastic balls, each painted round
 * and shiny on a clear background, the same bytes every time, in HCM's pack as flat item icons the owner can replace or
 * repaint.
 */
class BallArtTest {

    private static final int N = BallArt.SIZE;

    @Test
    void sevenBallPitColours() {
        List<String> colours = BallArt.BALLS.stream().map(BallArt.Ball::colour).toList();
        assertEquals(List.of("red", "yellow", "blue", "green", "orange", "pink", "purple"), colours);
        assertEquals(List.of("ball_red", "ball_yellow", "ball_blue", "ball_green", "ball_orange", "ball_pink",
                "ball_purple"), BallArt.names());
        for (BallArt.Ball b : BallArt.BALLS) {
            assertEquals("hcm:ball_" + b.colour(), b.modelId());
            assertEquals(b, BallArt.named(b.modelId()));
            assertEquals(b, BallArt.named(b.modelName()));
        }
        assertNull(BallArt.named("APPLE"));
        assertNull(BallArt.named("hcm:ball_white"));
        assertNull(BallArt.named(null));
        assertTrue(PackModels.modelNames().containsAll(BallArt.names()), "in the pack's names, so a drop-in counts");
    }

    // ---- the pictures --------------------------------------------------------------------------------------------

    @Test
    void eachBallIsRoundOnAClearSquare() {
        double c = BallArt.CENTRE;
        double r = BallArt.RADIUS;
        for (BallArt.Ball b : BallArt.BALLS) {
            int[] px = BallArt.paint(b.rgb());
            assertEquals(N * N, px.length);
            int solid = 0;
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    int a = px[y * N + x] >>> 24;
                    assertTrue(a == 0 || a == 255, "clear or solid, no halo: " + b.colour() + " " + x + "," + y);
                    double d = Math.hypot(x + 0.5 - c, y + 0.5 - c);
                    if (d < r - 1) {
                        assertEquals(255, a, b.colour() + ": inside the ball at " + x + "," + y);
                    } else if (d > r + 1) {
                        assertEquals(0, a, b.colour() + ": clear outside it at " + x + "," + y);
                    }
                    if (a == 255) {
                        solid++;
                        // round: the same from each side, and turned a quarter
                        assertEquals(255, px[y * N + (N - 1 - x)] >>> 24, "mirrored left to right");
                        assertEquals(255, px[(N - 1 - y) * N + x] >>> 24, "mirrored top to bottom");
                        assertEquals(255, px[x * N + y] >>> 24, "turned a quarter");
                    }
                }
            }
            for (int[] corner : new int[][]{{0, 0}, {N - 1, 0}, {0, N - 1}, {N - 1, N - 1}, {2, 2}, {N - 3, 2}}) {
                assertEquals(0, px[corner[1] * N + corner[0]] >>> 24, "a clear corner");
            }
            assertEquals(Math.PI * r * r, solid, 30, b.colour() + ": a circle's worth of pixels");
            assertTrue(solid > N * N / 2, "fills most of the picture, so it reads at a ball's size");
        }
    }

    @Test
    void shinyPlasticLitFromTheTopLeft() {
        for (BallArt.Ball b : BallArt.BALLS) {
            int[] px = BallArt.paint(b.rgb());
            int best = -1;
            for (int i = 0; i < px.length; i++) {
                if (px[i] >>> 24 == 255 && (best < 0 || luma(px[i]) > luma(px[best]))) {
                    best = i;
                }
            }
            int bx = best % N;
            int by = best / N;
            assertTrue(bx < N / 2 && by < N / 2, b.colour() + ": the shine is top-left, at " + bx + "," + by);
            int shine = px[best];
            assertTrue((shine >>> 16 & 0xFF) >= 220 && (shine >>> 8 & 0xFF) >= 220 && (shine & 0xFF) >= 220,
                    b.colour() + ": a white highlight, " + Integer.toHexString(shine));
            // the far side is darker than the lit side, but still its colour (never black)
            double lit = luma(px[11 * N + 7]);
            double far = luma(px[24 * N + 22]);
            assertTrue(far < lit, b.colour() + ": shaded away from the light");
            assertTrue(far > 25, b.colour() + ": the shaded side is still bright plastic");
        }
    }

    @Test
    void everyColourIsItsOwn() {
        List<double[]> means = new ArrayList<>();
        for (BallArt.Ball b : BallArt.BALLS) {
            int[] px = BallArt.paint(b.rgb());
            double[] m = new double[3];
            int n = 0;
            for (int p : px) {
                if (p >>> 24 == 255) {
                    m[0] += p >>> 16 & 0xFF;
                    m[1] += p >>> 8 & 0xFF;
                    m[2] += p & 0xFF;
                    n++;
                }
            }
            for (int k = 0; k < 3; k++) {
                m[k] /= n;
            }
            means.add(m);
            // the picture is the colour it says: its strongest channel is its colour's strongest
            int[] base = {b.rgb() >>> 16 & 0xFF, b.rgb() >>> 8 & 0xFF, b.rgb() & 0xFF};
            assertEquals(argmax(base), argmax(new int[]{(int) m[0], (int) m[1], (int) m[2]}), b.colour());
        }
        for (int i = 0; i < means.size(); i++) {
            for (int j = i + 1; j < means.size(); j++) {
                double[] a = means.get(i);
                double[] c = means.get(j);
                double d = Math.sqrt(Math.pow(a[0] - c[0], 2) + Math.pow(a[1] - c[1], 2) + Math.pow(a[2] - c[2], 2));
                assertTrue(d > 45, BallArt.BALLS.get(i).colour() + " and " + BallArt.BALLS.get(j).colour()
                        + " look different: " + d);
            }
        }
    }

    @Test
    void paintedTheSameEveryTimeAsPngsAnyReaderOpens() throws IOException {
        Set<String> distinct = new HashSet<>();
        for (BallArt.Ball b : BallArt.BALLS) {
            int[] px = BallArt.paint(b.rgb());
            assertArrayEquals(px, BallArt.paint(b.rgb()), "the same pixels every time");
            byte[] png = CardArt.png(px);
            assertArrayEquals(png, BallArt.pictures().get(b.modelName()), "the same bytes, so the pack rebuilds only"
                    + " when the art changes");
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
            assertTrue(distinct.add(java.util.Arrays.toString(png)));
        }
    }

    // ---- the pack's files ----------------------------------------------------------------------------------------

    @Test
    void eachBallIsAFlatItemIconInThePack() {
        Map<String, byte[]> files = BallArt.files(Set.of(), Set.of());
        assertEquals(3 * BallArt.BALLS.size(), files.size());
        Map<String, String> json = new HashMap<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                json.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        for (BallArt.Ball b : BallArt.BALLS) {
            String name = b.modelName();
            JsonObject item = JsonParser.parseString(json.get("assets/hcm/items/" + name + ".json")).getAsJsonObject();
            assertEquals("minecraft:model", item.getAsJsonObject("model").get("type").getAsString());
            assertEquals("hcm:item/placeholder/" + name, item.getAsJsonObject("model").get("model").getAsString());
            JsonObject model = JsonParser.parseString(json.get("assets/hcm/models/item/placeholder/" + name + ".json"))
                    .getAsJsonObject();
            assertEquals("minecraft:item/generated", model.get("parent").getAsString(), "a flat icon, like a card");
            assertEquals("hcm:item/balls/" + b.colour(),
                    model.getAsJsonObject("textures").get("layer0").getAsString());
            assertTrue(files.containsKey("assets/hcm/textures/item/balls/" + b.colour() + ".png"));
            assertEquals("assets/hcm/textures/item/balls/" + b.colour() + ".png", BallArt.texturePath(name));
            // the pack's own self-test passes it: every file its model names is there
            assertNull(PackModels.problem(name, json, files.keySet()), name);
        }
        // and they're in everything HCM writes
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        assertTrue(all.keySet().containsAll(files.keySet()));
    }

    @Test
    void theOwnersDropInReplacesOrRepaintsABall() throws IOException {
        List<String> dropIn = List.of("my/assets/hcm/items/ball_red.json", "assets/hcm/textures/item/balls/blue.png",
                "assets/hcm/textures/item/balls/white.png", "assets/hcm/textures/item/cards/ace_spades.png");
        assertEquals(Set.of("ball_red"), PackModels.providedBy(dropIn));
        assertEquals(Set.of("ball_blue"), BallArt.repaintedBy(dropIn), "only HCM's balls");
        Map<String, byte[]> files = BallArt.files(Set.of("ball_red"), Set.of("ball_blue"));
        assertFalse(files.containsKey("assets/hcm/items/ball_red.json"), "the owner's ball, all three files");
        assertFalse(files.containsKey("assets/hcm/models/item/placeholder/ball_red.json"));
        assertFalse(files.containsKey("assets/hcm/textures/item/balls/red.png"));
        assertTrue(files.containsKey("assets/hcm/items/ball_blue.json"), "a repainted ball keeps its model");
        assertFalse(files.containsKey("assets/hcm/textures/item/balls/blue.png"), "and draws the owner's picture");
        assertTrue(files.containsKey("assets/hcm/textures/item/balls/green.png"));
    }

    @Test
    void writingLeavesOutWhatTheOwnerStandsIn(@TempDir Path dir) throws IOException {
        PackModels.write(dir, PackModels.files(Set.of(), Set.of()), Set.of(), Set.of());
        Path red = dir.resolve("assets/hcm/textures/item/balls/red.png");
        Path blue = dir.resolve("assets/hcm/textures/item/balls/blue.png");
        assertTrue(Files.exists(red) && Files.exists(blue));
        assertArrayEquals(CardArt.png(BallArt.paint(BallArt.BALLS.get(0).rgb())), Files.readAllBytes(red));
        PackModels.write(dir, PackModels.files(Set.of("ball_red"), Set.of("ball_blue")), Set.of("ball_red"),
                Set.of("ball_blue"));
        assertFalse(Files.exists(red), "the owner's ball: HCM's picture out");
        assertFalse(Files.exists(dir.resolve("assets/hcm/items/ball_red.json")));
        assertFalse(Files.exists(blue), "repainted: HCM's picture out");
        assertTrue(Files.exists(dir.resolve("assets/hcm/items/ball_blue.json")), "its model kept");
    }

    private static double luma(int argb) {
        return 0.299 * (argb >>> 16 & 0xFF) + 0.587 * (argb >>> 8 & 0xFF) + 0.114 * (argb & 0xFF);
    }

    private static int argmax(int[] v) {
        int best = 0;
        for (int i = 1; i < v.length; i++) {
            if (v[i] > v[best]) {
                best = i;
            }
        }
        return best;
    }
}
