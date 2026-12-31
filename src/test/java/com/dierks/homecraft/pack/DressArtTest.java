package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.dressup.WardrobePage;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dress-up's and the unicorn's files in the pack, in the shapes the 26.2 client reads (checked against its
 * {@code EquipmentClientInfo}, item definitions and models): every equipment asset names layers the client knows and
 * textures that are in the pack at {@code textures/entity/equipment/<layer>/<name>.png} at the size its model reads;
 * every picture is a flat 32 x 32 icon; a crown is a box model on a head and a flat picture everywhere else; every file
 * is the same bytes every time; and each of them can be replaced by the owner's drop-in art.
 */
class DressArtTest {

    private static final Map<String, byte[]> FILES = DressArt.files(Set.of(), Set.of());
    /** The layer types these assets use, with the size of the sheet each one's model reads. */
    private static final Map<String, int[]> LAYERS = Map.of("humanoid", new int[]{64, 32},
            "humanoid_leggings", new int[]{64, 32}, "wings", new int[]{64, 32}, "horse_body", new int[]{64, 64});

    /** What is worn on the face itself, and so over it. */
    private static final Set<String> FACE = Set.of("monocle_gold", "moustache_curly");

    private static JsonObject json(String path) {
        byte[] bytes = FILES.get(path);
        assertNotNull(bytes, path + " is in the pack");
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static BufferedImage image(String path) throws IOException {
        byte[] bytes = FILES.get(path);
        assertNotNull(bytes, path + " is in the pack");
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(img, path + " is a PNG any reader opens");
        return img;
    }

    private static int solid(BufferedImage img, int x0, int y0, int x1, int y1) {
        int n = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                n += img.getRGB(x, y) >>> 24 == 255 ? 1 : 0;
            }
        }
        return n;
    }

    // ---- registration ------------------------------------------------------------------------------------------------

    @Test
    void everyNameIsInThePackAndPassesItsSelfTest() {
        List<String> names = DressArt.names();
        assertEquals(new HashSet<>(names).size(), names.size(), "no name twice");
        assertTrue(PackModels.modelNames().containsAll(names), "in the pack's names, so a drop-in counts");
        Map<String, byte[]> whole = PackModels.files(Set.of(), Set.of());
        Map<String, String> jsons = new HashMap<>();
        for (Map.Entry<String, byte[]> f : whole.entrySet()) {
            if (f.getKey().endsWith(".json")) {
                jsons.put(f.getKey(), new String(f.getValue(), StandardCharsets.UTF_8));
            }
        }
        for (String name : names) {
            assertTrue(name.matches("[a-z0-9_]+"), name);
            assertTrue(whole.containsKey(ClubModels.itemPath(name)), name + "'s item definition");
            assertNull(PackModels.problem(name, jsons, whole.keySet()), name + " draws");
            assertEquals("hcm:" + name, DressArt.modelId(name));
        }
        for (String path : FILES.keySet()) {
            assertTrue(whole.containsKey(path), path);
            assertTrue(path.startsWith("assets/hcm/"), path + " is in HCM's own namespace: nothing of vanilla's"
                    + " is replaced");
            assertEquals(path.toLowerCase(), path);
        }
        // no name here is anyone else's
        Set<String> others = new TreeSet<>(FoodArt.names());
        others.addAll(CropArt.names());
        others.addAll(CardArt.names());
        others.addAll(BallArt.names());
        others.addAll(CandyCaneArt.NAMES);
        for (ClubModels.Model m : ClubModels.all()) {
            others.add(m.name());
        }
        others.retainAll(names);
        assertEquals(Set.of(), others);
    }

    @Test
    void theFilesAreTheSameBytesEveryTime() {
        Map<String, byte[]> again = DressArt.files(Set.of(), Set.of());
        assertEquals(FILES.keySet(), again.keySet());
        for (Piece p : DressCatalog.ALL) {
            assertArrayEquals(DressArt.png(DressArt.icon(p.id()), DressArt.ICON, DressArt.ICON),
                    FILES.get(DressArt.iconPath(p.id())), p.id() + ": the pack rebuilds only when the art changes");
        }
        assertArrayEquals(DressArt.png(DressArt.unicorn(), 64, 64), FILES.get(DressArt.layerPath("horse_body",
                DressArt.UNICORN)));
        assertArrayEquals(DressArt.unicorn(), DressArt.unicorn());
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    @Test
    void everyPictureIsAFlatIconOnAClearSquare() throws IOException {
        Set<String> seen = new HashSet<>();
        for (String name : DressArt.names()) {
            if (name.endsWith("_shadow") || name.equals(DressArt.HORN) || name.equals(MirrorArt.NAME)
                    || name.startsWith("skirt_") || WingArt.names().contains(name)) {
                continue;
            }
            BufferedImage img = image(DressArt.iconPath(name));
            assertEquals(DressArt.ICON, img.getWidth(), name);
            assertEquals(DressArt.ICON, img.getHeight(), name);
            int filled = 0;
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    int a = img.getRGB(x, y) >>> 24;
                    assertTrue(a == 0 || a == 255, name + ": clear or solid, no halo, at " + x + "," + y);
                    if (a == 255) {
                        filled++;
                        colours.add(img.getRGB(x, y));
                    }
                }
            }
            assertTrue(filled > 90 && filled < 32 * 32 * 0.8, name + " is a picture, not a blob or a dot: " + filled);
            assertTrue(colours.size() >= 3, name + " is shaded: " + colours.size() + " colours");
            assertEquals(0, img.getRGB(0, 0) >>> 24, name + ": a clear corner");
            assertTrue(seen.add(java.util.Arrays.toString(DressArt.icon(name))), name + " looks like no other piece");
            // the flat model that shows it
            JsonObject model = json(ClubModels.placeholderModelPath(name));
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            assertEquals("hcm:item/dressup/" + name, model.getAsJsonObject("textures").get("layer0").getAsString());
        }
        assertEquals(DressCatalog.ALL.size() + 7, seen.size(), "every piece, the unicorn's head, its flute, its dye, the mirror,"
                + " the hanger and the two pages");
    }

    @Test
    void aSilhouetteIsTheSamePictureTintedDark() {
        int n = 0;
        for (String name : DressArt.names()) {
            if (!name.endsWith("_shadow")) {
                continue;
            }
            n++;
            String of = name.substring(0, name.length() - "_shadow".length());
            JsonObject model = json(ClubModels.itemPath(name)).getAsJsonObject("model");
            assertEquals("minecraft:model", model.get("type").getAsString());
            assertEquals("hcm:item/placeholder/" + name, model.get("model").getAsString());
            JsonObject pictures = json(ClubModels.placeholderModelPath(name)).getAsJsonObject("textures");
            if (DressCatalog.GENTLEMAN.stream().anyMatch(p -> p.id().equals(of))) { // black in the dark is only black
                assertFalse(model.has("tints"), name);
                assertEquals("hcm:item/dressup/" + DressArt.LOCKED, pictures.get("layer1").getAsString(), name);
            } else {
                JsonObject tint = model.getAsJsonArray("tints").get(0).getAsJsonObject();
                assertEquals("minecraft:constant", tint.get("type").getAsString());
                int value = tint.get("value").getAsInt();
                assertEquals(DressArt.SHADOW_TINT, value, name);
                assertTrue((value >> 16 & 0xFF) < 0x60 && (value >> 8 & 0xFF) < 0x60 && (value & 0xFF) < 0x60, "dark");
                assertFalse(pictures.has("layer1"), "the princess's page is as it was: " + name);
            }
            assertEquals("hcm:item/dressup/" + of, pictures.get("layer0").getAsString(),
                    "the piece's own picture: no second PNG to repaint");
            assertFalse(FILES.containsKey(DressArt.iconPath(name)));
        }
        assertEquals(DressCatalog.ALL.size() + 1, n, "every piece, and the unicorn");
    }

    @Test
    void aGentlemansPieceNotOwnedYetIsBehindFrostedGlassWithAPadlock() throws IOException {
        BufferedImage pane = image(DressArt.iconPath(DressArt.LOCKED));
        int through = 0;
        int lock = 0;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int a = pane.getRGB(x, y) >>> 24;
                assertTrue(a >= 0x80, "nowhere clear");
                lock += a == 255 ? 1 : 0;
                through += a < 255 ? 1 : 0;
                assertTrue(a < 255 || x >= 20 && y >= 12, "the padlock keeps to its corner: " + x + "," + y);
            }
        }
        assertTrue(lock > 80 && through > 800, lock + " " + through);
    }

    // ---- what is worn on the head ------------------------------------------------------------------------------------

    @Test
    void aCrownIsABoxModelOnAHeadAndAFlatPictureEverywhereElse() throws IOException {
        for (Piece p : DressCatalog.of(Kind.HEAD)) {
            String id = p.id();
            JsonObject model = json(ClubModels.itemPath(id)).getAsJsonObject("model");
            assertEquals("minecraft:select", model.get("type").getAsString(), id);
            assertEquals("minecraft:display_context", model.get("property").getAsString());
            JsonArray cases = model.getAsJsonArray("cases");
            assertEquals(1, cases.size());
            JsonObject onHead = cases.get(0).getAsJsonObject();
            assertEquals("head", onHead.getAsJsonArray("when").get(0).getAsString());
            if (id.equals(BowArt.ID)) { // soft and in full light, not of plain boxes: theBowIsSoftAndABowFromBothSides
                continue;
            }
            assertEquals("hcm:item/dressup/" + id + "_worn", onHead.getAsJsonObject("model").get("model").getAsString());
            assertEquals("hcm:item/placeholder/" + id, model.getAsJsonObject("fallback").get("model").getAsString(),
                    "in a hand, a menu, on the ground: the picture");
            boxModel(DressArt.wornModelPath(id + "_worn"), id, !FACE.contains(id));
        }
    }

    @Test
    void theBowIsSoftAndABowFromBothSides() throws IOException {
        JsonObject model = json(ClubModels.itemPath(BowArt.ID)).getAsJsonObject("model");
        assertEquals("hcm:item/placeholder/" + BowArt.ID, model.getAsJsonObject("fallback").get("model").getAsString());
        JsonObject onHead = model.getAsJsonArray("cases").get(0).getAsJsonObject();
        assertEquals("head", onHead.getAsJsonArray("when").get(0).getAsString());
        JsonArray parts = onHead.getAsJsonObject("model").getAsJsonArray("models");
        assertEquals(Sculpt.Light.values().length, parts.size(), "in full light from every side");
        for (JsonElement part : parts) {
            String name = part.getAsJsonObject().get("model").getAsString().substring("hcm:item/dressup/".length());
            JsonObject m = json(DressArt.wornModelPath(name));
            for (Map.Entry<String, JsonElement> t : m.getAsJsonObject("textures").entrySet()) {
                BufferedImage img = image("assets/hcm/textures/" + t.getValue().getAsString().substring(4) + ".png");
                assertEquals(0, img.getWidth() % 16 + img.getHeight() % 16, "the block atlas keeps its smaller pictures");
            }
            for (JsonElement e : m.getAsJsonArray("elements")) {
                for (String end : List.of("from", "to")) {
                    for (JsonElement c : e.getAsJsonObject().getAsJsonArray(end)) {
                        assertTrue(c.getAsDouble() >= -16 && c.getAsDouble() <= 32, name + ": " + e);
                    }
                }
            }
        }
        double wide = 0;
        for (double[] b : DressArt.boxes(BowArt.ID)) {
            assertTrue(b[2] > 8, "on top and behind, never before a face");
            wide = Math.max(wide, b[3] - 8);
        }
        assertTrue(wide > 6.4 && wide < 10, "over both sides of a head, and no wider than half of it more: " + wide);
        List<Sculpt.Box> buttons = BowArt.worn().boxes().stream().filter(b -> b.at() == null && b.stuff() == 3).toList();
        assertEquals(2, buttons.size(), "a button before and one behind");
        for (Sculpt.Box b : buttons) {
            assertTrue(b.y0() > 8.5, "on the knot, over the hair, where it is seen from before: " + b);
        }
    }

    /** A box model as the client reads it: boxes inside the allowed space, every face on a texture that is in the pack. */
    private static void boxModel(String path, String sheet, boolean onHead) throws IOException {
        JsonObject m = json(path);
        assertFalse(m.has("parent"), "its own boxes");
        JsonObject tex = m.getAsJsonObject("textures");
        for (String key : List.of("s", "particle")) {
            assertEquals("hcm:block/dressup/" + sheet, tex.get(key).getAsString(),
                    "under block/: a model's boxes read the block atlas on 26.x");
        }
        BufferedImage img = image(DressArt.sheetPath(sheet));
        assertEquals(16, img.getWidth());
        assertEquals(16, img.getHeight());
        assertEquals(256, solid(img, 0, 0, 16, 16), "a swatch sheet has no clear pixel (a box face is never see-through)");
        JsonArray elements = m.getAsJsonArray("elements");
        assertTrue(elements.size() >= 3 && elements.size() <= 80, path + ": " + elements.size() + " boxes");
        double lowest = 99;
        double highest = -99;
        for (JsonElement e : elements) {
            JsonObject box = e.getAsJsonObject();
            JsonArray from = box.getAsJsonArray("from");
            JsonArray to = box.getAsJsonArray("to");
            for (int i = 0; i < 3; i++) {
                double a = from.get(i).getAsDouble();
                double b = to.get(i).getAsDouble();
                assertTrue(a < b, path + ": a box with no size");
                assertTrue(a >= -16 && b <= 32, path + ": a box outside the -16..32 a model may use");
            }
            lowest = Math.min(lowest, from.get(1).getAsDouble());
            highest = Math.max(highest, to.get(1).getAsDouble());
            JsonObject faces = box.getAsJsonObject("faces");
            assertEquals(Set.of("north", "east", "south", "west", "up", "down"), faces.keySet());
            for (String f : faces.keySet()) {
                JsonObject face = faces.getAsJsonObject(f);
                assertEquals("#s", face.get("texture").getAsString());
                JsonArray uv = face.getAsJsonArray("uv");
                for (JsonElement c : uv) {
                    assertTrue(c.getAsDouble() >= 0 && c.getAsDouble() <= 16);
                }
            }
        }
        if (onHead) {
            // on a head the item is scaled by 0.625 about its middle, which is the head's middle: model y 14.4 is the
            // top of the head and y 8 the height of the eyes. A crown stands on the hair; a wreath lies round the brow.
            assertTrue(lowest >= 10.5, path + " sits on the hair or round the brow, never over the eyes: " + lowest);
            assertTrue(highest <= 32, path);
        }
    }

    @Test
    void thePrincessHatIsTallAndHasAVeil() {
        JsonArray hat = json(DressArt.wornModelPath("hat_princess_worn")).getAsJsonArray("elements");
        JsonArray crown = json(DressArt.wornModelPath("crown_gold_worn")).getAsJsonArray("elements");
        double hatTop = 0;
        double crownTop = 0;
        double hatBack = 0;
        for (JsonElement e : hat) {
            hatTop = Math.max(hatTop, e.getAsJsonObject().getAsJsonArray("to").get(1).getAsDouble());
            hatBack = Math.max(hatBack, e.getAsJsonObject().getAsJsonArray("to").get(2).getAsDouble());
        }
        for (JsonElement e : crown) {
            crownTop = Math.max(crownTop, e.getAsJsonObject().getAsJsonArray("to").get(1).getAsDouble());
        }
        assertTrue(hatTop >= crownTop + 5, "the tall hat towers over a crown: " + hatTop + " and " + crownTop);
        assertTrue(hatBack > 13, "and its veil hangs behind the head: " + hatBack);
    }

    // ---- what is worn on the body ------------------------------------------------------------------------------------

    @Test
    void everyEquipmentAssetNamesLayersTheClientKnowsAndTexturesThatAreThere() throws IOException {
        int assets = 0;
        for (String path : FILES.keySet()) {
            if (!path.startsWith("assets/hcm/equipment/")) {
                continue;
            }
            assets++;
            String name = path.substring("assets/hcm/equipment/".length(), path.length() - ".json".length());
            assertEquals(DressArt.equipmentPath(name), path);
            JsonObject root = json(path);
            assertEquals(Set.of("layers"), root.keySet(), path);
            JsonObject layers = root.getAsJsonObject("layers");
            assertFalse(layers.keySet().isEmpty(), path);
            for (String type : layers.keySet()) {
                int[] size = LAYERS.get(type);
                assertNotNull(size, path + ": a layer type the client knows: " + type);
                JsonArray list = layers.getAsJsonArray(type);
                assertEquals(1, list.size());
                JsonObject layer = list.get(0).getAsJsonObject();
                assertEquals(Set.of("texture"), layer.keySet(), "no dye, no player texture: " + path);
                String texture = layer.get("texture").getAsString();
                assertTrue(texture.startsWith("hcm:"), texture);
                String file = "assets/hcm/textures/entity/equipment/" + type + "/" + texture.substring(4) + ".png";
                assertEquals(DressArt.layerPath(type, texture.substring(4)), file);
                BufferedImage img = image(file);
                // the client reads a sheet by its proportions: a suit's is twice as fine, and a gown's bodice with its mark
                Piece piece = DressCatalog.get(texture.substring(4));
                int fine = piece != null && (DressCatalog.page(piece) == WardrobePage.GENTLEMAN
                        || piece.kind() == Kind.DRESS && type.equals("humanoid")) ? 2 : 1;
                assertEquals(size[0] * fine, img.getWidth(), file);
                assertEquals(size[1] * fine, img.getHeight(), file);
            }
        }
        int dresses = DressCatalog.of(Kind.DRESS).size();
        int wings = DressCatalog.of(Kind.WINGS).size();
        int shoes = DressCatalog.of(Kind.SHOES).size();
        assertEquals(dresses * (1 + wings) + shoes + wings + 1, assets,
                "a dress alone and with each pair of wings, the shoes, the wings alone, the unicorn's coat");
    }

    /** Dots on the chest that are not the plain bodice's, between its neck and its sash. */
    private static int marks(BufferedImage fine) {
        int plain = fine.getRGB(41, 46);
        int n = 0;
        for (int y = 46; y < 55; y++) {
            for (int x = 42; x < 54; x++) {
                n += fine.getRGB(x, y) != plain ? 1 : 0;
            }
        }
        return n;
    }

    @Test
    void aDressIsABodiceWithSleevesAndASkirtAndShoesAreOnlyOnTheFeet() throws IOException {
        for (Piece p : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
            JsonObject layers = json(DressArt.equipmentPath(p.id())).getAsJsonObject("layers");
            assertEquals(Set.of("humanoid", "humanoid_leggings"), layers.keySet(),
                    "the chest piece draws the humanoid layer, the legs piece the leggings layer");
            BufferedImage fine = image(DressArt.layerPath("humanoid", p.id()));
            assertEquals(128, fine.getWidth(), p.id() + ": twice the plan's dots, for the mark on its chest");
            assertEquals(64, fine.getHeight(), p.id());
            assertTrue(marks(fine) >= 20, p.id() + ": a heart, a snowflake, a sun... on it: " + marks(fine));
            BufferedImage top = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < 64 * 32; i++) {
                top.setRGB(i % 64, i / 64, fine.getRGB(i % 64 * 2, i / 64 * 2));
            }
            // the armour model's sheet: the body's sides at (16..40, 20..32), an arm's at (40..56, 20..32)
            assertTrue(solid(top, 20, 20, 28, 32) > 80, p.id() + ": the bodice's front");
            assertTrue(solid(top, 32, 20, 40, 32) > 80, p.id() + ": and its back");
            int sleeve = solid(top, 40, 20, 56, 32);
            assertTrue(sleeve > 20 && sleeve < 16 * 12, p.id() + ": short sleeves, not armoured arms: " + sleeve);
            assertEquals(0, solid(top, 0, 0, 32, 16), p.id() + ": no helmet (the head's part of the sheet is clear)");
            assertEquals(0, solid(top, 0, 16, 16, 32), p.id() + ": no boots on the chest's layer");
            BufferedImage skirt = image(DressArt.layerPath("humanoid_leggings", p.id()));
            assertTrue(solid(skirt, 0, 20, 16, 32) > 60, p.id() + ": the skirt round the legs");
            assertEquals(0, solid(skirt, 0, 0, 64, 16), p.id() + ": nothing on the head's part");
            assertEquals(0, solid(skirt, 40, 16, 56, 32), p.id() + ": a skirt has no sleeves");
            // every dress with every pair of wings: the same dress, and the wings on the wings layer
            for (Piece w : DressCatalog.of(Kind.WINGS)) {
                JsonObject both = json(DressArt.equipmentPath(DressArt.chestAsset(p.id(), w.id())))
                        .getAsJsonObject("layers");
                assertEquals(Set.of("humanoid", "humanoid_leggings", "wings"), both.keySet());
                assertEquals("hcm:" + w.id(), both.getAsJsonArray("wings").get(0).getAsJsonObject().get("texture")
                        .getAsString());
                assertEquals("hcm:" + p.id(), both.getAsJsonArray("humanoid").get(0).getAsJsonObject().get("texture")
                        .getAsString());
            }
        }
        for (Piece p : DressCatalog.of(Kind.SHOES, WardrobePage.PRINCESS)) {
            assertEquals(Set.of("humanoid"), json(DressArt.equipmentPath(p.id())).getAsJsonObject("layers").keySet());
            BufferedImage img = image(DressArt.layerPath("humanoid", p.id()));
            int feet = solid(img, 0, 16, 16, 32);
            assertTrue(feet > 20, p.id() + ": on the legs' part of the sheet");
            assertEquals(feet, solid(img, 0, 0, 64, 32), p.id() + ": and nowhere else");
            assertEquals(0, solid(img, 0, 20, 16, 26), p.id() + ": shoes, not boots to the knee");
        }
        assertEquals("dress_pink", DressArt.chestAsset("dress_pink", null));
        assertEquals("wings_fairy", DressArt.chestAsset(null, "wings_fairy"));
        assertEquals("dress_pink__wings_fairy", DressArt.chestAsset("dress_pink", "wings_fairy"));
    }

    @Test
    void wingsArePaintedWhereTheElytrasModelReadsThem() throws IOException {
        for (Piece p : DressCatalog.of(Kind.WINGS, WardrobePage.PRINCESS)) {
            assertEquals(Set.of("wings"), json(DressArt.equipmentPath(p.id())).getAsJsonObject("layers").keySet());
            BufferedImage img = image(DressArt.layerPath("wings", p.id()));
            // the wing's outer face: 10 x 20 at (36, 2) on the elytra's 64 x 32 sheet
            int face = solid(img, DressArt.WING_U, DressArt.WING_V, DressArt.WING_U + 10, DressArt.WING_V + 20);
            assertTrue(face > 110 && face < 200, p.id() + " is a wing with a shaped edge, not a plank: " + face);
            assertEquals(face, solid(img, 0, 0, 64, 32), p.id() + ": nothing painted off the wing");
        }
        assertFalse(java.util.Arrays.equals(DressArt.wings(DressCatalog.get("wings_fairy")),
                DressArt.wings(DressCatalog.get("wings_butterfly"))));
    }

    // ---- the gentleman's page ----------------------------------------------------------------------------------------

    /** Whether a dot of a fine sheet is painted, in skin pixels from the top left of the 64 x 32 layout. */
    private static boolean painted(BufferedImage img, double u, double v) {
        return img.getRGB((int) (u * 2), (int) (v * 2)) >>> 24 == 255;
    }

    private static int bright(BufferedImage img, double u, double v) {
        int p = img.getRGB((int) (u * 2), (int) (v * 2));
        return (p >> 16 & 255) + (p >> 8 & 255) + (p & 255);
    }

    @Test
    void aSuitIsAJacketAndTrousersAndNeverASkirt() throws IOException {
        for (Piece p : DressCatalog.of(Kind.DRESS, WardrobePage.GENTLEMAN)) {
            String id = p.id();
            assertEquals(Set.of("humanoid", "humanoid_leggings"),
                    json(DressArt.equipmentPath(id)).getAsJsonObject("layers").keySet());
            BufferedImage top = image(DressArt.layerPath("humanoid", id));
            BufferedImage legs = image(DressArt.layerPath("humanoid_leggings", id));
            assertEquals(0, solid(top, 0, 0, 64, 32), id + ": nothing on the head's part");
            assertEquals(0, solid(top, 0, 32, 32, 64), id + ": no boots on the chest's layer");
            for (double x = 1.25; x < 7; x += 0.5) { // the back and the chest are whole down to the waist
                for (double y = 0.25; y < 7; y += 0.5) {
                    assertTrue(painted(top, 20 + x, 20 + y) && painted(top, 32 + x, 20 + y), id + " at " + x + "," + y);
                }
            }
            // his own hands show below the cuffs, and his own shoes below the trousers
            double cuff = id.equals("suit_rainbow") ? 6.5 : SuitArt.WRIST;
            for (double u = 40.25; u < 56; u += 0.5) {
                assertTrue(painted(top, u, 20 + cuff - 0.25), id + ": a sleeve down to " + cuff);
                assertFalse(painted(top, u, 20 + cuff + 0.25), id + ": and no further");
                assertFalse(painted(top, u, 31.75), id);
            }
            for (double u = 0.25; u < 16; u += 0.5) {
                assertTrue(painted(legs, u, 20.25) && painted(legs, u, 30.25), id + ": trouser legs all round");
                assertFalse(painted(legs, u, 30.75), id + ": a shoe shows under them");
            }
            assertEquals(0, solid(legs, 80, 32, 112, 64), id + ": trousers have no sleeves");
            assertTrue(solid(legs, 40, 54, 56, 64) > 0, id + ": and hips, under the coat");
            // a white shirt under a bow tie, on every one but the closed tunic
            if (!id.equals("suit_prince")) {
                int most = 0;
                for (double y = 3.25; y < 7; y += 0.5) {
                    most = Math.max(most, bright(top, 23.75, 20 + y));
                    most = Math.max(most, bright(top, 24.25, 20 + y));
                }
                assertTrue(most > 700, id + ": a white shirt front");
            }
            // with every cape and every pair of wings
            for (Piece w : DressCatalog.of(Kind.WINGS)) {
                assertEquals(Set.of("humanoid", "humanoid_leggings", "wings"), json(DressArt.equipmentPath(
                        DressArt.chestAsset(id, w.id()))).getAsJsonObject("layers").keySet());
            }
        }
        // no two that anybody could mix up from across the ballroom: the large colours differ
        List<Piece> suits = DressCatalog.of(Kind.DRESS, WardrobePage.GENTLEMAN);
        for (Piece a : suits) {
            for (Piece b : suits) {
                if (a != b) {
                    double d = Math.sqrt(Math.pow((a.colour() >> 16 & 255) - (b.colour() >> 16 & 255), 2)
                            + Math.pow((a.colour() >> 8 & 255) - (b.colour() >> 8 & 255), 2)
                            + Math.pow((a.colour() & 255) - (b.colour() & 255), 2));
                    assertTrue(d > 45, a.id() + " and " + b.id() + ": " + d);
                }
            }
        }
    }

    @Test
    void aBlackSuitIsNotABlob() throws IOException {
        BufferedImage top = image(DressArt.layerPath("humanoid", "suit_tuxedo"));
        BufferedImage legs = image(DressArt.layerPath("humanoid_leggings", "suit_tuxedo"));
        int cloth = bright(top, 21, 27);
        int edge = 0;
        for (double x = 0.75; x < 3; x += 0.5) { // the lapel's light edge in the row of its peak
            edge = Math.max(edge, bright(top, 20 + x, 22.75));
        }
        assertTrue(edge > cloth + 150, "a light edge on the lapels: " + edge + " over " + cloth);
        assertTrue(bright(top, 46, 28.75) > 650, "white cuffs");
        assertTrue(bright(legs, 1.75, 25) > bright(legs, 0.25, 25) + 80, "a braid down the trousers");
    }

    @Test
    void aGentlemansShoesAreOnHisFeet() throws IOException {
        for (Piece p : DressCatalog.of(Kind.SHOES, WardrobePage.GENTLEMAN)) {
            BufferedImage img = image(DressArt.layerPath("humanoid", p.id()));
            int feet = solid(img, 0, 32, 32, 64);
            assertTrue(feet > 200, p.id());
            assertEquals(feet, solid(img, 0, 0, 128, 64), p.id() + ": and nowhere else");
            int above = solid(img, 0, 40, 32, 40 + 16);
            assertEquals(p.id().equals("shoes_riding"), above > 0, p.id() + ": only riding boots go up to the knee");
            assertTrue(painted(img, 1, 31.75) && painted(img, 6, 31.75), p.id() + ": a sole");
        }
    }

    @Test
    void aCapesTwoHalvesMeetDownTheMiddleOfTheBack() throws IOException {
        for (Piece p : DressCatalog.of(Kind.WINGS, WardrobePage.GENTLEMAN)) {
            assertEquals(Set.of("wings"), json(DressArt.equipmentPath(p.id())).getAsJsonObject("layers").keySet());
            BufferedImage img = image(DressArt.layerPath("wings", p.id()));
            int last = 0;
            for (double r = 0.25; r < 20; r += 0.5) {
                int wide = 0;
                while (wide < 20 && img.getRGB(72 + wide, (int) ((r + 2) * 2)) >>> 24 == 255) {
                    wide++;
                }
                // the model: a half hangs from x = 5, grown by one, turned fifteen degrees out about its shoulder
                double x = 5 + (1 - wide / 2.0 * 1.2) * Math.cos(Math.toRadians(15))
                        + (-1 + r * 1.1) * Math.cos(Math.toRadians(15)) * Math.sin(Math.toRadians(15));
                assertTrue(x < 0.45 && x > -0.85, p.id() + ", row " + r + ": the half ends " + x + " from the middle");
                assertTrue(wide >= last, p.id() + ": it only widens");
                last = wide;
                // and the edge is closed: the same cloth goes round to the lining
                assertTrue(painted(img, 34.25, 2 + r) && painted(img, 35.75, 2 + r) && painted(img, 33.75, 2 + r), p.id());
            }
            assertEquals(0, solid(img, 44, 0, 48, 64), p.id() + ": nothing on the spine's own side");
            assertNotEquals(img.getRGB(84, 24), img.getRGB(56, 24), p.id() + ": a lining of another colour");
        }
    }

    @Test
    void aMonocleLeavesTheEyeOpenAndAHatIsWorn() {
        for (double[] b : DressArt.boxes("monocle_gold")) { // the eyes are about y 6 to 8.5, his right one near x 5
            boolean glint = b[6] == 0xFFFFFF;
            assertTrue(glint || !(b[0] < 4.8 && b[3] > 4.8 && b[1] < 7.2 && b[4] > 7.2), "the ring is open");
            assertTrue(b[2] < 1.6 || b[3] < 0.8, "before the face, or its chain beside it");
        }
        for (double[] b : DressArt.boxes("moustache_curly")) {
            assertTrue(b[4] < 7.5, "under the eyes: " + b[4]);
        }
        double tall = DressArt.boxes("hat_top").stream().mapToDouble(b -> b[4]).max().orElse(0);
        double low = DressArt.boxes("hat_bowler").stream().mapToDouble(b -> b[4]).max().orElse(0);
        assertTrue(tall > low + 2, "a top hat is a tall one: " + tall + " and " + low);
        assertTrue(tall < DressArt.boxes("hat_princess").stream().mapToDouble(b -> b[4]).max().orElse(0));
    }

    // ---- the unicorn -------------------------------------------------------------------------------------------------

    @Test
    void theUnicornsCoatLeavesTheWhiteHorseShowing() throws IOException {
        JsonObject layers = json(DressArt.equipmentPath(DressArt.UNICORN)).getAsJsonObject("layers");
        assertEquals(Set.of("horse_body"), layers.keySet(), "horse armour's layer");
        BufferedImage img = image(DressArt.layerPath("horse_body", DressArt.UNICORN));
        int all = solid(img, 0, 0, 64, 64);
        assertTrue(all > 300 && all < 64 * 64 / 3, "a mane, a tail, hooves and sparkles; the rest clear: " + all);
        // the mane (56..64, 38..54) and the tail (42..56, 40..54) are painted whole, in more than one colour
        assertEquals(8 * 16, solid(img, 56, 38, 64, 54), "the mane");
        assertEquals(14 * 14, solid(img, 42, 40, 56, 54), "the tail");
        Set<Integer> mane = new HashSet<>();
        for (int v = 38; v < 54; v++) {
            mane.add(img.getRGB(56, v));
        }
        assertEquals(DressArt.MANE.length, mane.size(), "a rainbow down the mane");
        // the head's faces (0..25, 13..25) and the body's top are left to the horse but for the star
        assertTrue(solid(img, 0, 13, 19, 35) < 12, "the horse's own face shows (only the star is painted)");
        assertTrue(solid(img, 0, 54, 22, 64) < 22 * 10 / 4, "a scatter of sparkles on a flank, not a blanket");
        // the horn: an item of its own, a box model
        JsonObject horn = json(ClubModels.itemPath(DressArt.HORN)).getAsJsonObject("model");
        assertEquals("minecraft:model", horn.get("type").getAsString());
        assertEquals("hcm:item/dressup/" + DressArt.HORN, horn.get("model").getAsString());
        boxModel(DressArt.wornModelPath(DressArt.HORN), DressArt.HORN, false);
        JsonArray boxes = json(DressArt.wornModelPath(DressArt.HORN)).getAsJsonArray("elements");
        double bottomWidth = 0;
        double topWidth = 99;
        double low = 99;
        double high = 0;
        for (JsonElement e : boxes) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = e.getAsJsonObject().getAsJsonArray("to");
            low = Math.min(low, from.get(1).getAsDouble());
            high = Math.max(high, to.get(1).getAsDouble());
        }
        for (JsonElement e : boxes) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = e.getAsJsonObject().getAsJsonArray("to");
            double w = to.get(0).getAsDouble() - from.get(0).getAsDouble();
            if (from.get(1).getAsDouble() == low) {
                bottomWidth = Math.max(bottomWidth, w);
            }
            if (to.get(1).getAsDouble() == high) {
                topWidth = Math.min(topWidth, w);
            }
        }
        assertTrue(high - low >= 10, "a long horn: " + (high - low));
        assertTrue(topWidth < bottomWidth, "that comes to a point: " + bottomWidth + " down to " + topWidth);
    }

    // ---- the owner's own art -----------------------------------------------------------------------------------------

    @Test
    void aDropInPngReplacesOneFileAndNothingElse() {
        String icon = DressArt.iconPath("dress_pink");
        String skirt = DressArt.layerPath("humanoid_leggings", "dress_pink");
        // as the drop-in scanner lists them: a folder's files, or a zip's with one folder in front
        Set<String> repainted = DressArt.repaintedBy(List.of(icon, "MyPack/" + skirt, "assets/hcm/textures/item/"
                + "dressup/not_a_piece.png", "x" + icon, "assets/minecraft/textures/item/dressup/dress_pink.png"));
        assertEquals(Set.of(icon, skirt), repainted);
        Map<String, byte[]> files = DressArt.files(Set.of(), repainted);
        assertFalse(files.containsKey(icon), "HCM leaves its own picture out: the owner's is the only one");
        assertFalse(files.containsKey(skirt));
        assertEquals(FILES.size() - 2, files.size(), "and everything else stays");
        assertTrue(files.containsKey(ClubModels.itemPath("dress_pink")), "the item still points at that path");
        assertTrue(files.containsKey(DressArt.equipmentPath("dress_pink")));
        assertTrue(files.containsKey(DressArt.layerPath("humanoid", "dress_pink")));
        assertEquals(List.of(icon, skirt).stream().sorted().toList(),
                DressArt.leftOut(Set.of(), repainted).stream().sorted().toList());
        // every texture, equipment asset and box model can be replaced this way
        Set<String> replaceable = DressArt.replaceable();
        for (String path : FILES.keySet()) {
            boolean art = path.endsWith(".png") || path.endsWith(".mcmeta") || path.startsWith("assets/hcm/equipment/")
                    || path.startsWith("assets/hcm/models/item/dressup/");
            assertEquals(art, replaceable.contains(path), path);
        }
    }

    @Test
    void aDropInItemDefinitionReplacesAWholeName() {
        Map<String, byte[]> files = DressArt.files(Set.of("crown_gold"), Set.of());
        assertFalse(files.containsKey(ClubModels.itemPath("crown_gold")), "the owner's definition is the only one");
        assertFalse(files.containsKey(ClubModels.placeholderModelPath("crown_gold")));
        assertFalse(files.containsKey(DressArt.wornModelPath("crown_gold_worn")));
        assertFalse(files.containsKey(DressArt.sheetPath("crown_gold")));
        assertTrue(files.containsKey(DressArt.iconPath("crown_gold")), "its picture stays: the silhouette shows it");
        assertTrue(files.containsKey(ClubModels.itemPath("crown_gold_shadow")));
        assertTrue(files.containsKey(ClubModels.placeholderModelPath("crown_gold_shadow")));
        assertTrue(files.containsKey(ClubModels.itemPath("tiara_silver")), "and nobody else's is touched");
        assertEquals(FILES.size() - 4, files.size());
    }

    @Test
    void writtenIntoThePacksFolderAndTakenOutAgainForADropIn(@TempDir Path folder) throws IOException {
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        PackModels.write(folder, all, Set.of(), Set.of());
        String icon = DressArt.iconPath("wings_fairy");
        String coat = DressArt.layerPath("horse_body", DressArt.UNICORN);
        assertArrayEquals(FILES.get(icon), Files.readAllBytes(folder.resolve(icon)));
        assertTrue(Files.exists(folder.resolve(coat)));
        // the owner repaints the unicorn's coat and the fairy wings' picture: HCM's own copies go
        Set<String> repainted = Set.of(icon, coat);
        PackModels.write(folder, PackModels.files(Set.of(), repainted), Set.of(), repainted);
        assertFalse(Files.exists(folder.resolve(icon)));
        assertFalse(Files.exists(folder.resolve(coat)));
        assertTrue(Files.exists(folder.resolve(DressArt.equipmentPath(DressArt.UNICORN))));
        assertTrue(Files.exists(folder.resolve(DressArt.layerPath("wings", "wings_fairy"))));
        // and come back when the drop-in is taken out again
        PackModels.write(folder, all, Set.of(), Set.of());
        assertArrayEquals(FILES.get(coat), Files.readAllBytes(folder.resolve(coat)));
    }

    @Test
    void anAssetSaysWhichDressAndWhichWingsItIs() {
        for (Piece dress : DressCatalog.of(Piece.Kind.DRESS)) {
            String alone = "hcm:" + DressArt.chestAsset(dress.id(), null);
            String wide = dress.id().startsWith("dress_") ? dress.id() : null; // a suit has no skirt
            assertEquals(wide, DressArt.dressOf(alone));
            assertEquals(dress.id(), DressArt.gownOrSuitOf(alone));
            assertNull(DressArt.wingsOf(alone));
            for (Piece wings : DressCatalog.of(Piece.Kind.WINGS)) {
                String both = "hcm:" + DressArt.chestAsset(dress.id(), wings.id());
                assertEquals(wide, DressArt.dressOf(both));
                assertEquals(dress.id(), DressArt.gownOrSuitOf(both));
                assertEquals(wings.id(), DressArt.wingsOf(both));
                assertEquals(wings.id(), DressArt.wingsOf("hcm:" + DressArt.chestAsset(null, wings.id())));
                assertNull(DressArt.dressOf("hcm:" + DressArt.chestAsset(null, wings.id())));
            }
        }
        for (String other : new String[]{null, "minecraft:gold", "hcm:shoes_ruby", "minecraft:dress_pink", "hcm:"}) {
            assertNull(DressArt.dressOf(other), other);
            assertNull(DressArt.gownOrSuitOf(other), other);
            assertNull(DressArt.wingsOf(other), other);
        }
    }
}
