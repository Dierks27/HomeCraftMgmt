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
            assertEquals(0, SkinCanvas.holes(px, p.slim(), !p.both()), p.id() + ": nobody has a hole in them, but for arms that are a model of their own");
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

    /** At the waist no display does it: the item's own transformation stands each lit part up, about the model's middle. */
    @Test
    void aLitPartAtTheWaistIsStoodUpByItsItem() {
        String name = People.THIMBLE.legs().replace("dress_", "skirt_");
        for (String model : new String[]{name, name + SkirtArt.BAND}) {
            for (JsonElement one : json(ClubModels.itemPath(model)).getAsJsonObject("model").getAsJsonArray("models")) {
                JsonObject part = one.getAsJsonObject();
                String tail = part.get("model").getAsString().substring(("hcm:item/people/" + model).length());
                if (tail.isEmpty()) {
                    assertFalse(part.has("transformation"));
                    continue;
                }
                Sculpt.Light light = java.util.Arrays.stream(Sculpt.Light.values()).filter(l -> l.tail.equals(tail)).findFirst()
                        .orElseThrow();
                JsonObject t = part.getAsJsonObject("transformation");
                double[] q = MachineView.vec(t.getAsJsonArray("left_rotation"));
                double[] at = MachineView.vec(t.getAsJsonArray("translation"));
                double[] laid = Sculpt.turns(light.over()[0], 0, light.over()[1]);
                for (double[] p : new double[][]{{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}) {
                    double[] over = new double[3];
                    for (int i = 0; i < 3; i++) {
                        over[i] = laid[i * 3] * p[0] + laid[i * 3 + 1] * p[1] + laid[i * 3 + 2] * p[2];
                    }
                    assertArrayEquals(p, turned(q, over), 1e-5, model + tail + ": upright again");
                }
                double[] middle = turned(q, new double[]{0.5, 0.5, 0.5});
                for (int i = 0; i < 3; i++) {
                    assertEquals(0.5, middle[i] + at[i], 1e-5, model + tail + ": and where it was");
                }
            }
        }
    }

    private static double[] turned(double[] q, double[] p) {
        double[] c = {q[1] * p[2] - q[2] * p[1] + q[3] * p[0], q[2] * p[0] - q[0] * p[2] + q[3] * p[1],
                q[0] * p[1] - q[1] * p[0] + q[3] * p[2]};
        return new double[]{p[0] + 2 * (q[1] * c[2] - q[2] * c[1]), p[1] + 2 * (q[2] * c[0] - q[0] * c[2]),
                p[2] + 2 * (q[0] * c[1] - q[1] * c[0])};
    }

    /**
     * What is round an arm hangs from the shoulder and straight down, a little aside, though the game holds the arm before her;
     * the left one as the right one in a mirror, and each lit part stood up by its display.
     */
    @Test
    void sleevesHangFromHerShoulders() {
        assertTrue(People.THIMBLE.hand() && People.THIMBLE.both());
        String name = People.THIMBLE.handModel();
        double[] held = Sculpt.turns(-90, 0, 0); // the game's own way from an item to the arm that holds it: undone by HELD
        double[] arm = Sculpt.turns(-Sculpt.HANGS, 0, 0); // that arm, before her
        for (Sculpt.Light l : Sculpt.Light.values()) {
            JsonObject display = json(PeopleArt.modelPath(name + l.tail)).getAsJsonObject("display");
            double[] laid = Sculpt.turns(l.over()[0], 0, l.over()[1]);
            for (int side = 1; side >= -1; side -= 2) {
                JsonObject d = display.getAsJsonObject(side > 0 ? "thirdperson_righthand" : "thirdperson_lefthand");
                double[] r = MachineView.vec(d.getAsJsonArray("rotation"));
                double[] at = MachineView.vec(d.getAsJsonArray("translation"));
                double[] shoulder = seen(held, arm, r, at, laid, side, new double[]{0, 10, 0});
                double[] hand = seen(held, arm, r, at, laid, side, new double[]{0, 0, 0});
                double[] before = seen(held, arm, r, at, laid, side, new double[]{0, 10, -1});
                double[] joint = by(arm, new double[]{0, 10, 0});
                assertArrayEquals(joint, shoulder, 0.02, name + l.tail + ": it goes round its joint");
                assertEquals(joint[2], hand[2], 0.02, name + l.tail + ": and hangs straight down");
                assertEquals(side, Math.signum(hand[0]), name + l.tail + ": a little away from her side");
                assertTrue(Math.abs(hand[0]) < 1.2 && joint[1] - hand[1] > 9.9, name + l.tail);
                assertEquals(joint[2] - 1, before[2], 0.02, name + l.tail + ": its front to the front");
            }
        }
    }

    private static double[] by(double[] m, double[] p) {
        return new double[]{m[0] * p[0] + m[1] * p[1] + m[2] * p[2], m[3] * p[0] + m[4] * p[1] + m[5] * p[2], m[6] * p[0] + m[7] * p[1] + m[8] * p[2]};
    }

    /** Where the game draws a point of an item in a hand: from the end of that hand, as she stands. */
    private static double[] seen(double[] held, double[] arm, double[] r, double[] at, double[] laid, int side, double[] p) {
        double[] q = by(Sculpt.turns(0, 0, side * r[2]), by(laid, p)); // the display turns about z first
        q = by(Sculpt.turns(r[0], 0, 0), by(Sculpt.turns(0, side * r[1], 0), q));
        return by(arm, by(held, new double[]{q[0] + side * at[0], q[1] + at[1] + 2, q[2] + at[2]}));
    }

    /** A shell is painted in one piece on a sheet the game shrinks without a seam, and each side of it is in full light. */
    @Test
    void aPaintedShellLooksOutAllRoundInFullLight() throws IOException {
        Sculpt s = new Sculpt(Sculpt.On.HEAD).shell((x, y, z) -> y > 1 ? 0x112233 : -1, -5, 6, new double[]{8, 0, 0, 3, 3, 1},
                new double[]{4, 0, 0, 5, 4, 2}, new double[]{0, 0, 0, 5, 4, 2});
        assertEquals(24, s.boxes().size(), "twelve sides, ring to ring");
        for (Sculpt.Box b : s.boxes()) {
            double[] m = Sculpt.turns(b.rx(), b.ry(), b.rz());
            assertTrue(-m[2] * b.px() - m[8] * b.pz() > 0, "it looks out: " + b);
            assertTrue(m[4] * (b.y0() - b.py()) + b.py() > 0.8, "nothing where nothing is painted");
            double[] over = b.light().over();
            double[] laid = Sculpt.turns(over[0], 0, over[1]);
            double up = -(laid[3] * m[2] + laid[4] * m[5] + laid[5] * m[8]);
            double front = -(laid[6] * m[2] + laid[7] * m[5] + laid[8] * m[8]);
            double side = -(laid[0] * m[2] + laid[1] * m[5] + laid[2] * m[8]);
            assertTrue(up > Math.abs(front) && up > Math.abs(side), "a top to the game: " + b);
        }
        for (Map.Entry<String, byte[]> f : FILES.entrySet()) {
            if (f.getKey().endsWith("_paint.png")) {
                BufferedImage img = image(f.getKey());
                assertEquals(0, img.getWidth() % 16 + img.getHeight() % 16, f.getKey() + ": the block atlas keeps its smaller pictures");
            }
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
}
