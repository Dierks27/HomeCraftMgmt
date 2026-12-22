package com.dierks.homecraft.pack;

import com.dierks.homecraft.wand.Spell;
import com.dierks.homecraft.wand.WandItem;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Magic Wand's pictures: the wand, the wand with each spell on it, each spell's picture and silhouette, the Spell
 * School's stars and book and the butterflies. Each a 32 x 32 flat icon on a clear square, the same bytes every time,
 * each its own picture; all in HCM's pack as {@code hcm:<name>}, where the owner's drop-in can replace or repaint any
 * of them, the same way as the Kitchen's foods.
 */
class WandArtTest {

    private static final int N = WandArt.SIZE;

    @Test
    void everythingTheWandShowsHasAPicture() {
        Set<String> want = new TreeSet<>();
        want.add(WandArt.WAND);
        for (Spell s : Spell.values()) {
            want.add(s.picture());
            want.add(s.shadow());
            want.add(s.wandPicture());
        }
        want.add(WandArt.STAR_ON);
        want.add(WandArt.STAR_OFF);
        want.add(WandArt.SCHOOL);
        want.addAll(WandArt.BUTTERFLIES);
        assertEquals(want, new TreeSet<>(WandArt.names()), "the wand, three for each spell, and the School's few");
        assertEquals(1 + 3 * Spell.values().length + 3 + WandArt.BUTTERFLIES.size(), WandArt.names().size());
        assertEquals("magic_wand", WandArt.WAND);
        assertEquals(WandArt.WAND, WandItem.ID, "the item's id is its picture's name");
        assertEquals("hcm:magic_wand", WandArt.modelId(WandArt.WAND));
        assertEquals("hcm:magic_wand", WandItem.modelFor(null, true));
        assertEquals("hcm:magic_wand_bloom", WandItem.modelFor(Spell.BLOOM, true), "the wand shows its spell");
        assertNull(WandItem.modelFor(Spell.BLOOM, false), "and is a plain stick without the pack");
        assertEquals("assets/hcm/textures/item/wand/wand_bloom.png", WandArt.texturePath("wand_bloom"));
        assertTrue(WandArt.draws("wand_sparkle"));
        assertFalse(WandArt.draws("wand_abracadabra"));
        assertFalse(WandArt.draws(null));
        assertThrows(IllegalArgumentException.class, () -> WandArt.paint("nope"));
    }

    @Test
    void inThePacksNamesAndNobodyElses() {
        assertTrue(PackModels.modelNames().containsAll(WandArt.names()), "in the pack's names, so a drop-in counts");
        Set<String> others = new HashSet<>();
        for (ClubModels.Model m : ClubModels.all()) {
            others.add(m.name());
        }
        others.addAll(CardArt.names());
        others.addAll(BallArt.names());
        others.addAll(CandyCaneArt.NAMES);
        others.addAll(FoodArt.names());
        others.addAll(CropArt.names());
        for (String n : WandArt.names()) {
            assertFalse(others.contains(n), "no other model is called " + n);
            assertTrue(n.matches("[a-z0-9_]+"), n);
            assertTrue(n.startsWith("wand_") || n.startsWith("magic_wand"), "every name says it is the wand's: " + n);
        }
    }

    @Test
    void eachPictureIsAnIconOnAClearSquare() {
        Map<String, String> seen = new HashMap<>();
        for (String name : WandArt.names()) {
            int[] px = WandArt.paint(name);
            assertEquals(N * N, px.length, name);
            int solid = 0;
            for (int i = 0; i < px.length; i++) {
                int a = px[i] >>> 24;
                assertTrue(a == 0 || a == 255, name + ": clear or solid, no halo, at " + i % N + "," + i / N);
                solid += a == 255 ? 1 : 0;
            }
            assertTrue(solid > N * N / 10, name + " fills its square: " + solid);
            assertTrue(solid < N * N * 15 / 16, name + " is a shape, not a block: " + solid);
            assertFalse(px[0] >>> 24 == 255 && px[N - 1] >>> 24 == 255 && px[N * N - 1] >>> 24 == 255
                    && px[N * (N - 1)] >>> 24 == 255, name + " has a clear corner");
            assertArrayEquals(px, WandArt.paint(name), name + " is the same every time");
            String other = seen.put(Arrays.toString(px), name);
            assertNull(other, name + " and " + other + " are the same picture");
            int colours = new HashSet<>(Arrays.stream(px).filter(p -> p >>> 24 == 255).boxed().toList()).size();
            assertTrue(colours >= 3, name + " has some colour to it: " + colours);
        }
    }

    @Test
    void aSilhouetteIsItsSpellsShapeAndNoneOfItsColours() {
        for (Spell s : Spell.values()) {
            int[] picture = WandArt.paint(s.picture());
            int[] shadow = WandArt.paint(s.shadow());
            Set<Integer> colours = new HashSet<>();
            for (int i = 0; i < picture.length; i++) {
                if (picture[i] >>> 24 == 255) {
                    assertEquals(255, shadow[i] >>> 24, s.id() + ": the same shape at " + i % N + "," + i / N);
                }
                if (shadow[i] >>> 24 == 255) {
                    colours.add(shadow[i] & 0xFFFFFF);
                }
            }
            assertTrue(colours.size() <= 4, s.id() + "'s silhouette gives nothing away: " + colours.size()
                    + " colours");
            assertTrue(colours.contains(WandArt.SHADOW_MARK), s.id() + " has its question mark");
        }
    }

    @Test
    void theWandWearsItsSpellsColour() {
        for (Spell s : Spell.values()) {
            int[] px = WandArt.paint(s.wandPicture());
            boolean star = false;
            boolean stick = false;
            for (int p : px) {
                star |= (p & 0xFFFFFF) == s.rgb() && p >>> 24 == 255;
                stick |= (p & 0xFFFFFF) == WandArt.STICK && p >>> 24 == 255;
            }
            assertTrue(star, s.id() + "'s wand has its star in the spell's colour");
            assertTrue(stick, s.id() + "'s wand is still the pink wand");
            assertNotEquals(Arrays.toString(WandArt.paint(WandArt.WAND)), Arrays.toString(px));
        }
    }

    @Test
    void inThePackAsFlatIconsAndTheWandsHeldLikeATool() throws Exception {
        Map<String, byte[]> files = WandArt.files(Set.of(), Set.of());
        assertEquals(WandArt.names().size() * 3, files.size(), "a definition, a model and a picture each");
        JsonObject def = JsonParser.parseString(new String(files.get("assets/hcm/items/wand_bloom.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("hcm:item/placeholder/wand_bloom", def.getAsJsonObject("model").get("model").getAsString());
        JsonObject model = JsonParser.parseString(new String(files.get(
                "assets/hcm/models/item/placeholder/wand_bloom.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("minecraft:item/generated", model.get("parent").getAsString());
        assertEquals("hcm:item/wand/wand_bloom", model.getAsJsonObject("textures").get("layer0").getAsString());
        for (String name : WandArt.names()) {
            JsonObject m = JsonParser.parseString(new String(files.get(ClubModels.placeholderModelPath(name)),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            boolean wand = name.startsWith("magic_wand");
            assertEquals(wand ? "minecraft:item/handheld" : "minecraft:item/generated", m.get("parent").getAsString(),
                    name);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(files.get(WandArt.texturePath(name))));
            assertEquals(img.getWidth(), img.getHeight(), name + " is a square picture");
            assertTrue(img.getWidth() >= N, name);
        }
        // every one passes the pack's own self-test
        Map<String, String> json = new HashMap<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                json.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        for (String name : WandArt.names()) {
            assertNull(PackModels.problem(name, json, files.keySet()), name + " can be drawn");
        }
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(files.keySet()), "in HCM's pack");
    }

    @Test
    void thePaintedPictureIsWhatThePackGetsUnlessTheJarHasTheOwners() {
        for (String name : WandArt.names()) {
            byte[] own = WandArt.bundled(name);
            byte[] packed = WandArt.pictures().get(name);
            if (own != null) {
                assertArrayEquals(own, packed, name + ": the owner's picture goes in as it is");
            } else {
                assertArrayEquals(CardArt.png(WandArt.paint(name)), packed, name + ": the painted one");
            }
        }
        assertNull(WandArt.bundled("no_such_wand"));
        assertEquals("/art/wand/", WandArt.BUNDLED);
    }

    @Test
    void theOwnerCanReplaceOrRepaintOne() {
        Map<String, byte[]> files = WandArt.files(Set.of("magic_wand"), Set.of("wand_sparkle"));
        assertFalse(files.containsKey("assets/hcm/items/magic_wand.json"), "the owner's wand");
        assertFalse(files.containsKey(ClubModels.placeholderModelPath("magic_wand")));
        assertFalse(files.containsKey(WandArt.texturePath("magic_wand")));
        assertTrue(files.containsKey("assets/hcm/items/wand_sparkle.json"), "HCM's Sparkle model ...");
        assertFalse(files.containsKey(WandArt.texturePath("wand_sparkle")), "... with the owner's picture");
        assertTrue(files.containsKey(WandArt.texturePath("wand_bubbles")), "and the rest as painted");
        assertEquals(Set.of("wand_sparkle", "magic_wand_grow"), WandArt.repaintedBy(List.of(
                "assets/hcm/textures/item/wand/wand_sparkle.png",
                "mypack/assets/hcm/textures/item/wand/magic_wand_grow.png",
                "assets/hcm/textures/item/wand/nope.png",
                "assets/hcm/textures/item/food/wand_bubbles.png",
                "assets/hcm/textures/item/wand_bubbles.png")));
        assertEquals(Set.of("magic_wand"), PackModels.providedBy(List.of("assets/hcm/items/magic_wand.json")));
    }

    @Test
    void aRepaintedPictureIsLeftOutOnDisk(@TempDir Path dir) throws Exception {
        PackModels.write(dir, PackModels.files(Set.of(), Set.of()), Set.of(), Set.of());
        assertTrue(Files.exists(dir.resolve(WandArt.texturePath("wand_giant"))));
        PackModels.write(dir, PackModels.files(Set.of(), Set.of("wand_giant")), Set.of(), Set.of("wand_giant"));
        assertFalse(Files.exists(dir.resolve(WandArt.texturePath("wand_giant"))), "the owner's picture wins");
        assertTrue(Files.exists(dir.resolve("assets/hcm/items/wand_giant.json")));
    }
}
