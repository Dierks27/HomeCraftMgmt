package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The dresses' real skirts as the 26.2 and 26.3 clients read them: a bell round the waist, open to no side, that hides
 * the painted legs to the knee; a second one that lies over a lap; and nothing of it in the painted dress.
 */
class SkirtArtTest {

    private static final Map<String, byte[]> FILES = DressArt.files(Set.of(), Set.of());

    /** One flat face as the client draws it: its middle and the way it looks, in units from the middle of the waist. */
    private record Face(String side, Vector3f[] corners, Vector3f middle, Vector3f out, double[] uv) {
    }

    private static JsonObject json(String path) {
        byte[] bytes = FILES.get(path);
        assertNotNull(bytes, path + " is in the pack");
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static float[] three(JsonArray a) {
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** The outer (north) and inner (south) faces, turned as the client's CuboidRotation turns them: about x, y, then z. */
    private static List<Face> faces(String name) {
        List<Face> out = new ArrayList<>();
        for (JsonElement e : json(DressArt.wornModelPath(name)).getAsJsonArray("elements")) {
            JsonObject box = e.getAsJsonObject();
            float[] from = three(box.getAsJsonArray("from"));
            float[] to = three(box.getAsJsonArray("to"));
            for (int i = 0; i < 3; i++) {
                assertTrue(from[i] < to[i] && from[i] >= -16 && to[i] <= 32, name + ": a box a model may have");
            }
            JsonObject turn = box.getAsJsonObject("rotation");
            float[] o = three(turn.getAsJsonArray("origin"));
            float rad = (float) (Math.PI / 180);
            Matrix4f m = new Matrix4f().translate(o[0] - 8, o[1] - 8, o[2] - 8)
                    .rotateZYX(turn.get("z").getAsFloat() * rad, turn.get("y").getAsFloat() * rad,
                            turn.get("x").getAsFloat() * rad)
                    .translate(-o[0], -o[1], -o[2]);
            for (String side : List.of("north", "south")) {
                JsonObject face = box.getAsJsonObject("faces").getAsJsonObject(side);
                float z = side.equals("north") ? from[2] : to[2];
                Vector3f[] c = {new Vector3f(from[0], from[1], z), new Vector3f(to[0], from[1], z),
                        new Vector3f(to[0], to[1], z), new Vector3f(from[0], to[1], z)};
                Vector3f middle = new Vector3f();
                for (Vector3f p : c) {
                    middle.add(m.transformPosition(p));
                }
                Vector3f look = m.transformDirection(new Vector3f(0, 0, side.equals("north") ? -1 : 1));
                JsonArray uv = face.getAsJsonArray("uv");
                double[] at = new double[4];
                for (int i = 0; i < 4; i++) {
                    at[i] = uv.get(i).getAsDouble();
                    assertTrue(at[i] >= 0 && at[i] <= 16, name + ": on its sheet");
                }
                out.add(new Face(side, c, middle.div(4), look, at));
            }
        }
        return out;
    }

    /** The cloth's panels seen from outside: every outer face but the bow's. */
    private static List<Face> cloth(String name) {
        return faces(name).stream().filter(f -> f.side.equals("north") && f.uv[2] <= SkirtArt.BOW_U / 4.0).toList();
    }

    private static float lowest(List<Face> faces) {
        float y = 99;
        for (Face f : faces) {
            for (Vector3f c : f.corners) {
                y = Math.min(y, c.y);
            }
        }
        return y;
    }

    @Test
    void everyDressHasASkirtAndASeatedOne() {
        assertEquals(12, SkirtArt.names().size());
        assertTrue(DressArt.names().containsAll(SkirtArt.names()));
        assertTrue(PackModels.modelNames().containsAll(SkirtArt.names()));
        assertEquals("skirt_pink", SkirtArt.name("dress_pink"), "the name CraftBridge Client looks for");
        for (Piece dress : DressCatalog.of(Kind.DRESS)) {
            for (String name : List.of(SkirtArt.name(dress.id()), SkirtArt.name(dress.id()) + "_seated")) {
                JsonObject model = json(ClubModels.itemPath(name)).getAsJsonObject("model");
                assertEquals("minecraft:model", model.get("type").getAsString());
                assertEquals("hcm:item/dressup/" + name, model.get("model").getAsString());
                JsonObject tex = json(DressArt.wornModelPath(name)).getAsJsonObject("textures");
                assertEquals("hcm:block/dressup/" + SkirtArt.name(dress.id()), tex.get("s").getAsString(),
                        "one sheet for both, under block/ where a box model's textures are read");
            }
        }
    }

    @Test
    void itIsABellFromTheWaistToJustOverTheKnee() {
        for (Piece dress : DressCatalog.of(Kind.DRESS)) {
            List<Face> cloth = cloth(SkirtArt.name(dress.id()));
            assertEquals(5 * SkirtArt.SIDES, cloth.size());
            float widest = 0;
            float highest = -99;
            for (Face f : cloth) {
                assertTrue(f.out.x * f.middle.x + f.out.z * f.middle.z > 0, "its outside is out: " + f.middle);
                assertTrue(Math.abs(f.out.y) < Math.max(Math.abs(f.out.x), Math.abs(f.out.z)),
                        "steeper than halfway, so the client lights it as a side and not as a floor");
                for (Vector3f c : f.corners) {
                    widest = Math.max(widest, Math.abs(c.x));
                    highest = Math.max(highest, c.y);
                }
            }
            // The body part is 12 high and the legs 12 more; the waist is 10 down it, the knee 18, the ankle about 22.
            float hem = SkirtArt.WAIST - lowest(cloth);
            assertTrue(hem > 19.5 && hem < 22, dress.id() + "'s hem is " + hem + " down");
            assertTrue(widest > 9 && widest < 12, "wider than the body's 5, no tent: " + widest);
            assertTrue(highest < 1.5, "and nothing of it over the sash: " + highest);
        }
    }

    /** Round the whole hem, front, sides and back, there is cloth no further apart than a panel is wide. */
    @Test
    void itIsPrettyFromEverySide() {
        for (String name : SkirtArt.names()) {
            boolean[] seen = new boolean[SkirtArt.SIDES];
            for (Face f : cloth(name)) {
                double a = Math.atan2(f.out.x, -f.out.z);
                seen[(int) Math.floorMod(Math.round(a / (2 * Math.PI) * SkirtArt.SIDES), (long) SkirtArt.SIDES)] = true;
            }
            int sides = 0;
            for (boolean s : seen) {
                sides += s ? 1 : 0;
            }
            assertTrue(sides >= (name.endsWith("_seated") ? 8 : 10), name + ": " + Arrays.toString(seen));
        }
    }

    @Test
    void seatedItLiesOverTheLapAndNotThroughTheSaddle() {
        List<Face> cloth = cloth("skirt_pink_seated");
        float front = 0;
        for (Face f : cloth) {
            assertTrue(f.out.y > -0.2, "it lies: " + f.middle + " looks " + f.out);
            for (Vector3f c : f.corners) {
                front = Math.min(front, c.z);
            }
        }
        // Sitting, the legs lie forward from 12 down, 2.5 thick: their top is 9.5 down, half over the waist's 10; the
        // seat is 14 to 14.5 down.
        assertTrue(front < -9, "over the knees: " + front);
        assertTrue(lowest(cloth) > -6, "and down to the seat, not through it: " + lowest(cloth));
        assertTrue(lowest(cloth) < -3.5, "" + lowest(cloth));
    }

    @Test
    void eachIsPaintedInItsOwnDresssColours() throws IOException {
        Set<String> seen = new HashSet<>();
        for (Piece dress : DressCatalog.of(Kind.DRESS)) {
            byte[] png = FILES.get(DressArt.sheetPath(SkirtArt.name(dress.id())));
            assertNotNull(png);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            assertEquals(SkirtArt.SHEET, img.getWidth());
            assertEquals(SkirtArt.SHEET, img.getHeight());
            int[] px = SkirtArt.sheet(dress);
            assertTrue(seen.add(Arrays.toString(px)), dress.id() + " looks like no other");
            assertArrayEquals(px, SkirtArt.sheet(dress), "the same every time");
            for (int p : px) {
                assertTrue(p >>> 24 == 0 || p >>> 24 == 255, "clear or solid: half clear pixels would be drawn"
                        + " in another pass");
            }
            // the last row of the underskirt, the hem, is white on every dress; the lace under it too
            int hem = px[(SkirtArt.UNDER + SkirtArt.UNDER_ROWS - 1) * SkirtArt.SHEET + 6];
            assertEquals(0xFF000000 | DressArt.WHITE, hem, dress.id() + "'s pale hem");
            // the motif is on the first panel and not on the second
            int differ = 0;
            for (int y = 8; y < 17; y++) {
                for (int x = 2; x < 10; x++) {
                    differ += px[y * SkirtArt.SHEET + x] != px[y * SkirtArt.SHEET + SkirtArt.COL + x] ? 1 : 0;
                }
            }
            assertTrue(differ > 25, dress.id() + "'s motif: " + differ);
        }
    }

    /** The skirts are for one client mod. What the game itself reads, everyone's painted dress, knows nothing of them. */
    @Test
    void nothingChangesForAnyoneWithoutTheMod() {
        for (Map.Entry<String, byte[]> f : FILES.entrySet()) {
            if (f.getKey().contains("/equipment/") && f.getKey().endsWith(".json")) {
                assertTrue(!new String(f.getValue(), StandardCharsets.UTF_8).contains("skirt_"), f.getKey());
            }
        }
        for (Piece dress : DressCatalog.of(Kind.DRESS)) {
            assertArrayEquals(DressArt.png(DressArt.skirt(dress), 64, 32),
                    FILES.get(DressArt.layerPath("humanoid_leggings", dress.id())));
        }
    }

    @Test
    void theOwnersOwnArtWins() {
        Map<String, byte[]> without = DressArt.files(Set.of("skirt_pink"), Set.of(DressArt.sheetPath("skirt_blue")));
        assertNull(without.get(ClubModels.itemPath("skirt_pink")));
        assertNull(without.get(DressArt.wornModelPath("skirt_pink")));
        assertNotNull(without.get(ClubModels.itemPath("skirt_pink_seated")), "one name at a time");
        assertNotNull(without.get(DressArt.sheetPath("skirt_pink")), "which still needs the sheet");
        assertNull(without.get(DressArt.sheetPath("skirt_blue")));
        assertNotNull(without.get(ClubModels.itemPath("skirt_blue")));
    }
}
