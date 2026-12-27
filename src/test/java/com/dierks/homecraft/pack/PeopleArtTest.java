package com.dierks.homecraft.pack;

import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HCM's people as they are in the pack: whole skins, models the game accepts, and everything that is named is there. */
class PeopleArtTest {

    private static final Map<String, byte[]> FILES = PackModels.files(Set.of(), Set.of());

    private static BufferedImage image(String path) throws IOException {
        assertNotNull(FILES.get(path), path + " is in the pack");
        return ImageIO.read(new ByteArrayInputStream(FILES.get(path)));
    }

    private static JsonObject json(String path) {
        assertNotNull(FILES.get(path), path + " is in the pack");
        return JsonParser.parseString(new String(FILES.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everySkinIsWholeAndHasNoHalo() throws IOException {
        for (Person p : People.ALL) {
            BufferedImage img = image(PeopleArt.skinPath(p));
            assertEquals(SkinCanvas.SIZE, img.getWidth(), p.id());
            assertEquals(SkinCanvas.SIZE, img.getHeight(), p.id());
            int[] px = img.getRGB(0, 0, SkinCanvas.SIZE, SkinCanvas.SIZE, null, 0, SkinCanvas.SIZE);
            for (int dot : px) {
                assertTrue(dot >>> 24 == 0 || dot >>> 24 == 255, p.id() + ": a dot is there or it isn't");
            }
            assertEquals(0, SkinCanvas.holes(px, p.slim()), p.id() + ": nobody has a hole in them");
        }
    }

    @Test
    void whatAPersonWearsIsInThePack() throws IOException {
        for (Person p : People.ALL) {
            for (String asset : new String[]{p.chest(), p.legs(), p.feet()}) {
                if (asset == null) {
                    continue;
                }
                for (Map.Entry<String, JsonElement> layer : json(DressArt.equipmentPath(asset)).getAsJsonObject("layers")
                        .entrySet()) {
                    String texture = layer.getValue().getAsJsonArray().get(0).getAsJsonObject().get("texture").getAsString();
                    BufferedImage img = image(DressArt.layerPath(layer.getKey(), texture.substring(4)));
                    assertEquals(img.getWidth(), img.getHeight() * 2, asset + ": the armour's plan is twice as wide as high");
                }
            }
            if (p.legs() != null) {
                assertTrue(json(DressArt.equipmentPath(p.legs())).getAsJsonObject("layers").has("humanoid_leggings"), p.id());
            }
            PeopleArt.Made made = PeopleArt.made(p);
            assertEquals(p.head(), made.head() != null, p.id());
            assertEquals(p.body(), made.body() != null, p.id());
            assertEquals(p.hand(), made.hand() != null, p.id());
        }
    }

    @Test
    void everyModelIsOneTheGameTakes() throws IOException {
        Set<String> names = new HashSet<>(PackModels.modelNames());
        Map<String, String> json = new HashMap<>();
        FILES.forEach((path, bytes) -> {
            if (path.contains("/people/") || path.contains("/items/")) {
                json.put(path, path.endsWith(".json") ? new String(bytes, StandardCharsets.UTF_8) : "");
            }
        });
        for (String name : PeopleArt.names()) {
            assertNull(PackModels.problem(name, json, FILES.keySet()), name + " passes the pack's own check");
            assertTrue(names.contains(name), name + ": the owner's own model can stand in for it");
            JsonObject item = json(ClubModels.itemPath(name)).getAsJsonObject("model");
            if (item.has("models")) { // a head with parts in full light: a model for each side, all checked
                JsonArray all = item.getAsJsonArray("models");
                assertEquals("minecraft:composite", item.get("type").getAsString());
                assertTrue(all.size() >= 2 && all.size() <= Sculpt.Light.values().length, name);
                Set<String> parts = new HashSet<>();
                for (JsonElement one : all) {
                    String model = one.getAsJsonObject().get("model").getAsString();
                    assertTrue(model.startsWith("hcm:item/people/" + name) && parts.add(model), model);
                    check(model.substring("hcm:item/people/".length()));
                }
                assertTrue(parts.contains("hcm:item/people/" + name + Sculpt.Light.FRONT.tail), name + ": a front in full light");
            } else {
                assertEquals("hcm:item/people/" + name, item.get("model").getAsString());
            }
            check(name);
        }
    }

    /** Behind and at the sides as before: what the game lights as a top looks there once the display has stood it up again. */
    @Test
    void aLitSideLooksWhereItShould() {
        for (Sculpt.Light l : Sculpt.Light.values()) {
            if (l == Sculpt.Light.SHADE) {
                continue;
            }
            double[] to = switch (l) {
                case FRONT -> new double[]{0, 0, -1};
                case BACK -> new double[]{0, 0, 1};
                case RIGHT -> new double[]{1, 0, 0};
                default -> new double[]{-1, 0, 0};
            };
            double[] over = l.over();
            double[] m = Sculpt.turns(over[0], 0, over[1]);
            double up = m[3] * to[0] + m[4] * to[1] + m[5] * to[2];
            assertTrue(up > Math.sqrt(0.5), l + ": more up than anywhere else");
        }
    }

    /** One model: its textures are there, its boxes are few and where the game takes them. */
    private static void check(String name) throws IOException {
        JsonObject model = json(PeopleArt.modelPath(name));
        JsonObject textures = model.getAsJsonObject("textures");
        for (Map.Entry<String, JsonElement> t : textures.entrySet()) {
            image("assets/hcm/textures/" + t.getValue().getAsString().substring(4) + ".png");
        }
        JsonArray boxes = model.getAsJsonArray("elements");
        assertTrue(boxes.size() > 0 && boxes.size() <= 420, name + " stays modest: " + boxes.size() + " boxes");
        for (JsonElement e : boxes) {
            double[] a = MachineView.vec(e.getAsJsonObject().getAsJsonArray("from"));
            double[] b = MachineView.vec(e.getAsJsonObject().getAsJsonArray("to"));
            for (int i = 0; i < 3; i++) {
                assertTrue(a[i] >= -16 && b[i] <= 32 && a[i] <= b[i], name + ": the game takes -16 to 32: " + e);
            }
            for (Map.Entry<String, JsonElement> f : e.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                JsonObject face = f.getValue().getAsJsonObject();
                assertTrue(textures.has(face.get("texture").getAsString().substring(1)), name);
                for (double uv : MachineView.vec(face.getAsJsonArray("uv"))) {
                    assertTrue(uv >= 0 && uv <= 16, name + ": on its sheet");
                }
            }
        }
    }

    /** The lit part's fronts lie more on their back than not, so the game draws them as bright as tops, and stand up again. */
    @Test
    void aLitFrontIsATopToTheGame() {
        for (double[] turn : new double[][]{{0, 0, 0}, {10, 20, -5}, {0, -15, 12}, {48, 30, 3}}) {
            double[] before = Sculpt.turns(turn[0], turn[1], turn[2]);
            double[] t = Sculpt.lean(turn);
            double[] m = Sculpt.turns(t[0], t[1], t[2]);
            double c = Math.cos(Math.toRadians(-Sculpt.LEAN));
            double s = Math.sin(Math.toRadians(-Sculpt.LEAN));
            for (int i = 0; i < 3; i++) { // stood up again it is where it was
                assertEquals(before[i], m[i], 1e-9);
                assertEquals(before[3 + i], c * m[3 + i] - s * m[6 + i], 1e-9);
                assertEquals(before[6 + i], s * m[3 + i] + c * m[6 + i], 1e-9);
            }
            assertTrue(-m[5] > Math.abs(m[2]) && -m[5] > Math.abs(m[8]), "its front looks up more than anywhere else");
        }
    }

    @Test
    void theyBlinkByThemselves() throws IOException {
        for (Person p : People.ALL) {
            String lids = PeopleArt.sheetPath(p.headModel() + "_lids");
            BufferedImage img = image(lids);
            assertEquals(16, img.getWidth());
            assertEquals(32, img.getHeight(), "eyes open, eyes shut");
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    assertEquals(0, img.getRGB(x, y) >>> 24, "nothing lies over open eyes");
                }
            }
            int shut = 0;
            for (JsonElement f : json(lids + ".mcmeta").getAsJsonObject("animation").getAsJsonArray("frames")) {
                JsonObject o = f.getAsJsonObject();
                if (o.get("index").getAsInt() == 1) {
                    shut++;
                    assertTrue(o.get("time").getAsInt() <= 3, "a blink, not a nap");
                }
            }
            assertTrue(shut > 0, p.id());
        }
    }

    @Test
    void theSamePictureEveryTimeAndTheOwnersOwnWins() {
        for (Person p : People.ALL) {
            assertArrayEquals(PeopleArt.made(p).skin().png(), FILES.get(PeopleArt.skinPath(p)),
                    p.id() + ": the pack is rebuilt only when the art changes");
        }
        String skin = PeopleArt.skinPath(People.SANTA);
        Set<String> mine = PeopleArt.repaintedBy(Set.of("My Pack/" + skin, "assets/hcm/textures/entity/people/nobody.png"));
        assertEquals(Set.of(skin), mine);
        assertFalse(PeopleArt.files(Set.of(), mine).containsKey(skin));
        assertTrue(PeopleArt.leftOut(Set.of(), mine).contains(skin));
        assertFalse(PeopleArt.files(Set.of("person_santa_head"), Set.of()).containsKey(PeopleArt.modelPath("person_santa_head")));
    }

    /** The owner asked for a new princess: what made the old face hard to read was light dots on a face without a dark eye. */
    @Test
    void ladyThimblesEyesAreAPairAndTheDarkestThingInHerFace() {
        int[] face = FaceArt.front(PeopleArt.made(People.THIMBLE).skin());
        double skin = bright(ThimbleArt.SKIN);
        for (int x : new int[]{2, 10}) {
            int dark = 0;
            for (int y = 7; y <= 10; y++) {
                for (int i = 0; i < 4; i++) {
                    dark += (skin + 0.05) / (bright(face[y * 16 + x + i]) + 0.05) >= 7 ? 1 : 0;
                    assertEquals(face[y * 16 + 2 + i], face[y * 16 + 10 + i], "both look the same way: " + i + " " + y);
                }
            }
            assertTrue(dark >= 6, "a dark eye on a light face: " + dark);
        }
    }

    /** Her long hair is on her body, not on her head, or it would stand out behind her in each curtsey; painted for who has no mod. */
    @Test
    void ladyThimblesHairHangsDownHerBack() {
        PeopleArt.Made made = PeopleArt.made(People.THIMBLE);
        for (Sculpt.Box b : made.head().boxes()) {
            double[] m = Sculpt.turns(b.rx(), b.ry(), b.rz());
            for (int i = 0; i < 8; i++) {
                double y = m[3] * (((i & 1) == 0 ? b.x0() : b.x1()) - b.px()) + m[4] * (((i & 2) == 0 ? b.y0() : b.y1()) - b.py())
                        + m[5] * (((i & 4) == 0 ? b.z0() : b.z1()) - b.pz()) + b.py();
                assertTrue(y > -2.6 && y < 12, "from her neck to the top of her bow: " + b); // LadyThimble.BOW_TOP
            }
        }
        double low = 9;
        for (JsonElement e : json(PeopleArt.modelPath(ThimbleArt.SKIRT + SkirtArt.BAND)).getAsJsonArray("elements")) {
            double[] a = MachineView.vec(e.getAsJsonObject().getAsJsonArray("from"));
            low = a[2] > 8 + 3 ? Math.min(low, a[1] - 8) : low; // behind her
        }
        assertTrue(low < 0 && low > -2, "to the small of her back: " + low);
        SkinCanvas.Panel back = made.skin().over(SkinCanvas.Part.BODY, SkinCanvas.Side.BACK);
        int gold = 0;
        for (int y = 0; y < 20; y++) {
            int dot = back.seen(8, y);
            gold += (dot >> 16 & 255) > (dot & 255) + 60 ? 1 : 0;
        }
        assertTrue(gold >= 19, "and painted there for who sees no more: " + gold);
    }

    /** How light a colour is to the eye, 0 to 1. */
    private static double bright(int rgb) {
        double sum = 0;
        double[] of = {0.2126, 0.7152, 0.0722};
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> 16 - 8 * i & 255) / 255.0;
            sum += of[i] * (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
        }
        return sum;
    }
}
