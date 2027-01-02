package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FootballArt.Pose;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The footballers as figures: every pose has one, and the game can read them all. */
class FootballFiguresTest {

    private static final Map<String, byte[]> FILES = FootballFigures.files(Set.of(), Set.of());

    private static JsonObject json(String path) {
        byte[] b = FILES.get(path);
        assertTrue(b != null, "there is a " + path);
        return JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void models(JsonElement e, Set<String> out) {
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("type") && o.get("type").getAsString().equals("minecraft:model")) {
                out.add(o.get("model").getAsString());
            }
            o.entrySet().forEach(x -> models(x.getValue(), out));
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> models(x, out));
        }
    }

    @Test
    void everyPoseHasAFigure() {
        for (boolean judge : new boolean[]{false, true}) {
            JsonArray cases = json("assets/hcm/items/" + (judge ? FootballFigures.JUDGE : FootballFigures.MAN) + ".json").getAsJsonObject("model").getAsJsonArray("cases");
            Set<String> words = new TreeSet<>();
            cases.forEach(c -> words.add(c.getAsJsonObject().get("when").getAsString()));
            for (Pose p : judge ? FootballArt.REFEREE : FootballArt.PLAYER) {
                assertTrue(words.contains(FootballFigures.word(p)), p + " " + judge);
            }
        }
    }

    @Test
    void theGameCanReadEveryModel() {
        Set<String> used = new TreeSet<>();
        FILES.keySet().stream().filter(p -> p.contains("/items/")).forEach(p -> models(json(p), used));
        long bytes = 0;
        for (String id : used) {
            JsonObject m = json("assets/hcm/models/" + id.substring(4) + ".json");
            bytes += FILES.get("assets/hcm/models/" + id.substring(4) + ".json").length;
            JsonObject pictures = m.getAsJsonObject("textures");
            pictures.entrySet().forEach(t -> assertTrue(FILES.containsKey("assets/hcm/textures/" + t.getValue().getAsString().substring(4) + ".png"), t.getValue() + " of " + id));
            for (JsonElement e : m.getAsJsonArray("elements")) {
                for (String end : new String[]{"from", "to"}) {
                    for (JsonElement n : e.getAsJsonObject().getAsJsonArray(end)) {
                        assertTrue(n.getAsDouble() >= -16 && n.getAsDouble() <= 32, id + " stays in the room a model has: " + n);
                    }
                }
                e.getAsJsonObject().getAsJsonObject("faces").entrySet().forEach(f -> f.getValue().getAsJsonObject().getAsJsonArray("uv")
                        .forEach(n -> assertTrue(n.getAsDouble() >= 0 && n.getAsDouble() <= 16, id)));
            }
        }
        assertTrue(bytes < 4_000_000, bytes + " bytes of models");
        long all = FILES.keySet().stream().filter(p -> p.contains("/models/")).count();
        assertEquals(all, used.size(), "no model nobody uses");
    }

    /** Else the game makes every picture beside them blurrier, and says so in the log. */
    @Test
    void thePicturesSidesAreWholeSixteens() throws IOException {
        for (Map.Entry<String, byte[]> f : FILES.entrySet()) {
            if (f.getKey().endsWith(".png")) {
                BufferedImage i = ImageIO.read(new ByteArrayInputStream(f.getValue()));
                assertTrue(i.getWidth() % 16 == 0 && i.getHeight() % 16 == 0, f.getKey());
                assertTrue(f.getKey().startsWith("assets/hcm/textures/block/football/"), "where the game makes smaller ones for far away: " + f.getKey());
            }
        }
    }

    @Test
    void aTurnComesBackAsItWas() {
        for (Pose p : FootballArt.PLAYER) {
            for (FootballMan.Box b : FootballMan.body(p, false).boxes()) {
                double[] r = FootballMesh.model(b.turn().m());
                double[] a = FootballMesh.angles(r);
                double[] back = Sculpt.turns(a[0], a[1], a[2]);
                double[] q = FootballMesh.quaternion(r);
                Matrix3f m = new Matrix3f().rotation(new Quaternionf(q[0], q[1], q[2], q[3]));
                for (int i = 0; i < 9; i++) {
                    assertEquals(r[i], back[i], 1e-9, p + "");
                    assertEquals(r[i], m.getRowColumn(i / 3, i % 3), 1e-5, p + " as four numbers");
                }
            }
        }
    }

    /** In parts he stands as the figure does: every block where it was, in all poses, and wherever his legs are by now. */
    @Test
    void hisPartsAreTheSameMan() {
        JsonArray cases = json("assets/hcm/items/" + FootballFigures.PART + ".json").getAsJsonObject("model").getAsJsonArray("cases");
        Set<String> words = new TreeSet<>();
        cases.forEach(c -> words.add(c.getAsJsonObject().get("when").getAsString()));
        for (boolean judge : new boolean[]{false, true}) {
            for (Pose p : judge ? FootballArt.REFEREE : FootballArt.PLAYER) {
                for (double stride = -3; stride < 9; stride += 0.37) {
                    FootballFigures.Jointed man = FootballFigures.parts(p, stride, judge);
                    assertEquals(FootballFigures.PARTS, man.limbs().size(), p + "");
                    for (FootballFigures.Limb l : man.limbs()) {
                        assertTrue(words.contains(l.word()), p + " " + l.word());
                    }
                    assertTrue(man.limbs().getFirst().word().contains("body"));
                }
            }
        }
        double quarter = 4.4 / 4;
        double[] before = FootballFigures.parts(Pose.RUN0, 0, false).limbs().get(2).turn();
        double[] under = FootballFigures.parts(Pose.RUN0, quarter, false).limbs().get(2).turn();
        assertEquals(Math.sin(Math.toRadians(52)), before[5], 1e-6, "the left leg is out before him");
        assertEquals(0, under[5], 1e-6, "and a quarter of the swing later under him");
        assertTrue(words.size() < 60, words.size() + " kinds of parts");
    }

    @Test
    void whatAManIsMadeOf() {
        List<Integer> rgb = List.of(1, 2, 3, 4, 5, 6);
        assertEquals(List.of("run1", "r", "t1", "7"), FootballFigures.man(Pose.RUN7, FootballFigures.Head.RIGHT, "17", rgb).words(), "a leg comes back by the same picture");
        assertEquals(List.of("stand", "", "m7", ""), FootballFigures.man(Pose.STAND, FootballFigures.Head.AHEAD, "7", rgb).words());
        assertEquals(List.of("lie", "", "", ""), FootballFigures.man(Pose.LIE, FootballFigures.Head.LEFT, "", rgb).words(), "who lies there doesn't turn his head");
        assertFalse(FILES.toString().toLowerCase().contains("nfl"));
        for (String p : FILES.keySet()) {
            assertFalse(p.contains("nfl") || p.contains("logo"), p);
        }
    }
}
