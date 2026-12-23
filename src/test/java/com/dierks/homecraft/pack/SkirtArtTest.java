package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.dressup.WardrobePage;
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
 * the painted legs to the shoes; a second one that lies over a lap; a waistband over the painted sash; and nothing of
 * it in the painted dress.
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
                if (face == null) {
                    continue;
                }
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

    /** The cloth's panels seen from outside: every outer face but the bow's tails and what is plain under the folds. */
    private static List<Face> cloth(String name) {
        return faces(name).stream().filter(f -> f.side.equals("north") && f.uv[3] <= SkirtArt.SASH / 4.0).toList();
    }

    private static List<String> skirts() {
        return SkirtArt.names().stream().filter(n -> !n.endsWith("_waist")).toList();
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
    void everyDressHasASkirtASeatedOneAndAWaistband() {
        assertEquals(18, SkirtArt.names().size());
        assertTrue(DressArt.names().containsAll(SkirtArt.names()));
        assertTrue(PackModels.modelNames().containsAll(SkirtArt.names()));
        assertEquals("skirt_pink", SkirtArt.name("dress_pink"), "the name CraftBridge Client looks for");
        for (Piece dress : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
            for (String part : List.of("", "_seated", "_waist")) {
                String name = SkirtArt.name(dress.id()) + part;
                JsonObject model = json(ClubModels.itemPath(name)).getAsJsonObject("model");
                assertEquals("minecraft:model", model.get("type").getAsString());
                assertEquals("hcm:item/dressup/" + name, model.get("model").getAsString());
                JsonObject tex = json(DressArt.wornModelPath(name)).getAsJsonObject("textures");
                assertEquals("hcm:block/dressup/" + SkirtArt.name(dress.id()), tex.get("s").getAsString(),
                        "one sheet for all, under block/ where a box model's textures are read");
            }
        }
    }

    @Test
    void itIsABellFromTheWaistToTheAnkle() {
        List<Face> cloth = cloth("skirt_pink");
        assertEquals(5 * SkirtArt.SIDES, cloth.size());
        float widest = 0;
        float highest = -99;
        for (Face f : cloth) {
            assertTrue(f.out.x * f.middle.x + f.out.z * f.middle.z > 0, "its outside is out: " + f.middle);
            assertTrue(Math.abs(f.out.y) < Math.max(Math.abs(f.out.x), Math.abs(f.out.z)), "steeper than halfway, so"
                    + " the client lights it as a side and not as a floor: " + f.middle + " looks " + f.out);
            for (Vector3f c : f.corners) {
                widest = Math.max(widest, Math.abs(c.x));
                highest = Math.max(highest, c.y);
            }
        }
        // The body part is 12 high and the legs 12 more; the waist is 10 down it, the knee 18, the ankle about 22.
        float hem = SkirtArt.WAIST - lowest(cloth);
        assertTrue(hem > 20.5 && hem < 22, "the hem is " + hem + " down");
        assertTrue(widest > 9 && widest < 12, "wider than the body's 5, no tent: " + widest);
        assertTrue(highest < -0.8, "and its top is hidden under the waistband: " + highest);
    }

    /** The waistband covers the painted sash and the top of every panel, all round. */
    @Test
    void theWaistbandCoversTheSashAndTheSkirtsTop() {
        float[] low = {99, 99, 99};
        float[] high = {-99, -99, -99};
        JsonObject band = json(DressArt.wornModelPath("skirt_pink_waist")).getAsJsonArray("elements").get(0)
                .getAsJsonObject();
        for (String end : List.of("from", "to")) {
            float[] at = three(band.getAsJsonArray(end));
            for (int i = 0; i < 3; i++) {
                low[i] = Math.min(low[i], at[i] - 8);
                high[i] = Math.max(high[i], at[i] - 8);
            }
        }
        // The painted chest stands a sixteenth off the body, 5 to either side and 3 deep; its sash is texture rows 8
        // and 9 of 12 over 14 sixteenths, from 1.67 over the waist to 0.67 under it.
        assertTrue(low[0] < -5 && high[0] > 5 && low[2] < -3 && high[2] > 3, "round the bodice");
        assertTrue(high[1] > 1.67 && low[1] < -0.67, "over the sash");
        for (Face f : cloth("skirt_pink")) {
            for (Vector3f c : f.corners) {
                if (c.y > low[1]) {
                    // a hair is nothing: it is the last fifth of a sixteenth, and most of it cut out of the picture
                    assertTrue(c.x > low[0] - 0.25 && c.x < high[0] + 0.25 && c.z > low[2] - 0.25
                            && c.z < high[2] + 0.25, "no corner beside it: " + c);
                }
            }
        }
        assertNull(band.getAsJsonObject("faces").get("down"), "nobody sees its underside");
    }

    /** All panels are as wide as each other, so that a heart is the same heart in front and at the side. */
    @Test
    void theMotifsAreAllTheSameShape() {
        float[] wide = {99, 0};
        for (Face f : cloth("skirt_pink")) {
            if (f.uv[3] == SkirtArt.OVER_ROWS / 4.0) {
                float w = f.corners[0].distance(f.corners[1]);
                wide[0] = Math.min(wide[0], w);
                wide[1] = Math.max(wide[1], w);
            }
        }
        assertTrue(wide[1] / wide[0] < 1.15, wide[0] + " to " + wide[1]);
    }

    /**
     * Where one part of a panel ends the next begins, no slit and no step: they may only be shifted a little along
     * their edge, less than a panel reaches over its neighbours.
     */
    @Test
    void aPanelsPartsMeet() {
        for (String name : List.of("skirt_pink", "skirt_pink_seated")) {
            List<Face> cloth = cloth(name).subList(0, 3 * SkirtArt.SIDES);
            for (int i = 0; i < cloth.size(); i++) {
                if (i % 3 != 2) {
                    Vector3f low = middle(cloth.get(i), 0);
                    Vector3f top = middle(cloth.get(i + 1), 2);
                    float most = name.endsWith("_seated") ? 1.3f : 0.45f;
                    assertTrue(low.distance(top) < most, name + ", face " + i + ": " + low + " and " + top);
                    if (!name.endsWith("_seated")) {
                        assertEquals(low.y, top.y, 0.03f, name + ", face " + i);
                    }
                }
            }
        }
    }

    /** The middle of a face's lower edge ({@code i} 0) or of its upper one (2). */
    private static Vector3f middle(Face f, int i) {
        return new Vector3f(f.corners[i]).add(f.corners[i + 1]).div(2);
    }

    /** The middle of the back is the bow's: no motif there to be cut up by its tails. */
    @Test
    void noMotifUnderTheBow() {
        int motifs = 0;
        for (Face f : cloth("skirt_pink")) {
            if (f.uv[3] == SkirtArt.OVER_ROWS / 4.0 && f.uv[0] < SkirtArt.COL / 4.0) {
                motifs++;
                assertTrue(f.out.z < 0.9, "not in the middle of the back");
            }
        }
        assertEquals(SkirtArt.SIDES / 2 - 1, motifs);
    }

    /** Round the whole hem, front, sides and back, there is cloth no further apart than a panel is wide. */
    @Test
    void itIsPrettyFromEverySide() {
        for (String name : skirts()) {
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
            assertTrue(f.out.y > -0.3, "it lies: " + f.middle + " looks " + f.out);
            for (Vector3f c : f.corners) {
                front = Math.min(front, c.z);
            }
        }
        // Sitting, the legs lie forward from 12 down, 2.5 thick: their top is 9.5 down, half over the waist's 10; the
        // seat is 14 to 14.5 down. In front the hem ends at the shoes, at the sides it hangs down over the saddle.
        assertTrue(front < -10 && front > -13, "over the shins: " + front);
        assertTrue(lowest(cloth) < -6 && lowest(cloth) > -9, "it drapes over the sides: " + lowest(cloth));
        for (Face f : cloth) {
            if (f.middle.z < -8 && Math.abs(f.middle.x) < 7) {
                assertTrue(f.middle.y > -0.7, "over the legs and not through them: " + f.middle);
            }
        }
    }

    @Test
    void eachIsPaintedInItsOwnDresssColours() throws IOException {
        Set<String> seen = new HashSet<>();
        for (Piece dress : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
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
            // the motif is on the first panel and not on the third, the same cloth without it; and it is in the middle
            int differ = 0;
            for (int y = 11; y < 25; y++) {
                for (int x = 0; x < SkirtArt.COL; x++) {
                    int at = px[y * SkirtArt.SHEET + x];
                    differ += at != px[y * SkirtArt.SHEET + 2 * SkirtArt.COL + x] ? 1 : 0;
                    assertEquals(at, px[y * SkirtArt.SHEET + SkirtArt.COL - 1 - x], dress.id() + "'s motif, lopsided");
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
        for (Piece dress : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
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

    @Test
    void aSuitHasNoSkirt() {
        List<String> hers = DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS).stream().map(p -> SkirtArt.name(p.id()))
                .toList();
        for (String name : DressArt.names()) { // cut from a suit's id, a skirt would have a name nobody ever gave
            assertTrue(!name.startsWith("skirt_") || hers.stream().anyMatch(name::startsWith), name);
        }
        assertEquals(DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS).size() * SkirtArt.PARTS.size(),
                DressArt.names().stream().filter(n -> n.startsWith("skirt_")).count(), "a skirt for a dress only");
    }
}
