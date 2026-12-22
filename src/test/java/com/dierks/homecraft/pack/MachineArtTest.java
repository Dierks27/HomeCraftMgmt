package com.dierks.homecraft.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every painted machine ({@link MachineArt}), whoever made it: a model both 26.2 and 26.3 read, inside its own space,
 * its pictures all there and never run off, and no two faces in one place that would flicker through each other. A new
 * machine is held to all of this without a line here.
 */
class MachineArtTest {

    /** No machine is free to draw. */
    private static final int MOST_BOXES = 260;
    /** A full trophy hall draws some fifty cups at once, so theirs are counted by the side. */
    private static final int MOST_CUP_SIDES = 160;

    private static JsonObject model(String name) {
        return JsonParser.parseString(MachineArt.json(name)).getAsJsonObject();
    }

    @Test
    void everyMachineIsOneTheClientsCanRead() throws IOException {
        Map<String, byte[]> pictures = MachineArt.pictures(Set.of(), Set.of());
        for (String name : MachineArt.names()) {
            JsonObject json = model(name);
            for (Map.Entry<String, JsonElement> t : json.getAsJsonObject("textures").entrySet()) {
                String id = t.getValue().getAsString();
                if (id.startsWith("hcm:")) {
                    assertTrue(id.startsWith("hcm:block/machine/" + name + "_"), name + ": its own picture, in the block"
                            + " atlas: " + id);
                    byte[] png = pictures.get("assets/hcm/textures/" + id.substring(4) + ".png");
                    assertTrue(png != null, name + ": its picture is in the pack: " + id);
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
                    assertEquals(64, img.getWidth(), id);
                    assertEquals(64, img.getHeight(), id);
                } else {
                    assertTrue(id.startsWith("minecraft:block/"), name + ": block textures only: " + id);
                }
            }
            int boxes = json.getAsJsonArray("elements").size();
            assertTrue(boxes >= 5 && boxes <= MOST_BOXES, name + ": " + boxes + " boxes");
            for (JsonElement e : json.getAsJsonArray("elements")) {
                JsonObject o = e.getAsJsonObject();
                for (String k : new String[]{"from", "to"}) {
                    for (double v : MachineView.vec(o.getAsJsonArray(k))) {
                        assertTrue(v >= -16 && v <= 32, name + ": " + k + " " + v);
                    }
                }
                if (o.has("rotation")) {
                    double angle = o.getAsJsonObject("rotation").get("angle").getAsDouble();
                    assertTrue(Math.abs(angle) == 22.5 || Math.abs(angle) == 45, name + ": turned " + angle);
                }
                int glow = o.has("light_emission") ? o.get("light_emission").getAsInt() : 0;
                assertTrue(glow >= 0 && glow <= 15, name + ": light " + glow);
                assertFalse(o.getAsJsonObject("faces").isEmpty(), name + ": a box with no sides");
                for (Map.Entry<String, JsonElement> f : o.getAsJsonObject("faces").entrySet()) {
                    JsonObject face = f.getValue().getAsJsonObject();
                    assertTrue(face.has("uv"), name + ": every side has its corners (left out, they run off the picture)");
                    for (double v : MachineView.vec(face.getAsJsonArray("uv"))) {
                        assertTrue(v >= 0 && v <= 16, name + ": a corner off its picture: " + v);
                    }
                }
            }
        }
    }

    @Test
    void cupsAreCheapToDraw() throws IOException {
        MachineView view = new MachineView(PackModels.files(Set.of(), Set.of()), null);
        for (String name : List.of("trophy_gold", "trophy_silver", "trophy_bronze")) {
            int sides = view.quads(name).size();
            assertTrue(sides <= MOST_CUP_SIDES, name + ": " + sides + " sides");
        }
    }

    /** What stands where: a cabinet in its two blocks, a cup, a table's things and a door sign in their one. */
    @Test
    void everyMachineStaysInItsPlace() throws IOException {
        MachineView view = new MachineView(PackModels.files(Set.of(), Set.of()), null);
        for (String name : MachineArt.names()) {
            boolean tall = ClubModels.named(name).kind() == ClubModels.Kind.CABINET;
            double[] low = {99, 99, 99};
            double[] high = {-99, -99, -99};
            for (MachineView.Quad q : view.quads(name)) {
                for (double[] p : q.p()) {
                    for (int i = 0; i < 3; i++) {
                        low[i] = Math.min(low[i], p[i]);
                        high[i] = Math.max(high[i], p[i]);
                    }
                }
            }
            String at = name + ": from " + List.of(low[0], low[1], low[2]) + " to " + List.of(high[0], high[1], high[2])
                    + " (x is the viewer's right to left here)";
            double slack = 0.25;
            assertTrue(low[0] >= -slack && high[0] <= 16 + slack && low[2] >= -slack && high[2] <= 16 + slack, at);
            assertTrue(low[1] >= (tall ? -8 : 0) - 0.01 && high[1] <= (tall ? 24 : 16) + slack, at);
            if (ClubModels.named(name).kind() != ClubModels.Kind.DOOR) {
                assertEquals(tall ? -8 : 0, low[1], 0.01, name + " stands on the ground");
            }
        }
    }

    /**
     * 0.57.1 (the owner, of Video Poker: "the black and white boxes are clipping bad"): two faces in the same place that
     * look the same way and don't match flicker through each other. None may, unless something covers them.
     */
    @Test
    void nothingFlickers() throws IOException {
        MachineView view = new MachineView(PackModels.files(Set.of(), Set.of()), MachineView.assets());
        List<String> bad = new ArrayList<>();
        for (String name : MachineArt.names()) {
            List<MachineView.Quad> all = view.quads(name);
            List<JsonObject> boxes = new ArrayList<>();
            model(name).getAsJsonArray("elements").forEach(e -> boxes.add(e.getAsJsonObject()));
            Set<String> said = new LinkedHashSet<>();
            for (int i = 0; i < all.size(); i++) {
                for (int j = i + 1; j < all.size(); j++) {
                    double[] at = clash(all.get(i), all.get(j), boxes);
                    if (at != null) {
                        said.add(String.format(java.util.Locale.ROOT, "(%.1f, %.1f, %.1f)", 16 - at[0], at[1], at[2]));
                    }
                }
            }
            if (!said.isEmpty()) {
                bad.add(name + " at " + String.join(" ", said));
            }
        }
        assertTrue(bad.isEmpty(), "two faces in one place (x from the viewer's left, y, z): " + bad);
    }

    /** A point where two faces lie on each other, look the same way, differ and can be seen; or null. */
    private static double[] clash(MachineView.Quad a, MachineView.Quad b, List<JsonObject> boxes) {
        double[] na = normal(a);
        double[] nb = normal(b);
        if (dot(na, nb) < 0.9999 || Math.abs(dot(na, minus(b.p()[0], a.p()[0]))) > 0.02) {
            return null;
        }
        double[] right = minus(a.p()[3], a.p()[0]);
        double[] down = minus(a.p()[1], a.p()[0]);
        double[] rb = minus(b.p()[3], b.p()[0]);
        double[] db = minus(b.p()[1], b.p()[0]);
        // the part of a that b can lie on, however thin, and points all over that
        double[] box = {1, 1, 0, 0};
        for (double[] p : b.p()) {
            double[] d = minus(p, a.p()[0]);
            double u = dot(d, right) / dot(right, right);
            double v = dot(d, down) / dot(down, down);
            box = new double[]{Math.min(box[0], u), Math.min(box[1], v), Math.max(box[2], u), Math.max(box[3], v)};
        }
        double u0 = Math.max(0, box[0]);
        double v0 = Math.max(0, box[1]);
        double wide = Math.min(1, box[2]) - u0;
        double high = Math.min(1, box[3]) - v0;
        if (wide * Math.sqrt(dot(right, right)) < 0.04 || high * Math.sqrt(dot(down, down)) < 0.04) {
            return null; // thinner than anyone can see
        }
        int nx = (int) Math.max(6, wide * Math.sqrt(dot(right, right)) * 4);
        int ny = (int) Math.max(6, high * Math.sqrt(dot(down, down)) * 4);
        int seen = 0;
        double[] first = null;
        for (int y = 0; y < ny; y++) {
            for (int x = 0; x < nx; x++) {
                double u = u0 + wide * (x + 0.5) / nx;
                double v = v0 + high * (y + 0.5) / ny;
                double[] p = {a.p()[0][0] + right[0] * u + down[0] * v, a.p()[0][1] + right[1] * u + down[1] * v,
                        a.p()[0][2] + right[2] * u + down[2] * v};
                double[] d = minus(p, b.p()[0]);
                double ub = dot(d, rb) / dot(rb, rb);
                double vb = dot(d, db) / dot(db, db);
                if (ub <= 0 || ub >= 1 || vb <= 0 || vb >= 1) {
                    continue;
                }
                int ca = colour(a, u, v);
                int cb = colour(b, ub, vb);
                if (ca == 0 || cb == 0 || ca == cb && a.emission() == b.emission()) {
                    continue;
                }
                double[] out = {p[0] + na[0] * 0.04, p[1] + na[1] * 0.04, p[2] + na[2] * 0.04};
                if (boxes.stream().anyMatch(o -> inside(o, out))) {
                    continue; // covered
                }
                first = first == null ? p : first;
                if (++seen >= 3) {
                    return first;
                }
            }
        }
        return null;
    }

    private static int colour(MachineView.Quad q, double u, double v) {
        double tu = q.uv()[0][0] + (q.uv()[3][0] - q.uv()[0][0]) * u + (q.uv()[1][0] - q.uv()[0][0]) * v;
        double tv = q.uv()[0][1] + (q.uv()[3][1] - q.uv()[0][1]) * u + (q.uv()[1][1] - q.uv()[0][1]) * v;
        int w = q.tex().getWidth();
        int h = q.tex().getHeight();
        int c = q.tex().getRGB(Math.min(w - 1, (int) (tu * w)), Math.min(h - 1, (int) (tv * h)));
        return c >>> 24 < 26 ? 0 : c;
    }

    private static boolean inside(JsonObject box, double[] p) {
        double[] q = p.clone();
        if (box.has("rotation")) {
            JsonObject r = box.getAsJsonObject("rotation");
            MachineView.turn(new double[][]{q}, r.get("axis").getAsString(), -Math.toRadians(r.get("angle")
                    .getAsDouble()), MachineView.vec(r.getAsJsonArray("origin")));
        }
        double[] a = MachineView.vec(box.getAsJsonArray("from"));
        double[] b = MachineView.vec(box.getAsJsonArray("to"));
        if (box.getAsJsonObject("faces").size() < 2) {
            return false; // a lone picture covers nothing
        }
        for (int i = 0; i < 3; i++) {
            if (q[i] <= a[i] || q[i] >= b[i]) {
                return false;
            }
        }
        return true;
    }

    private static double[] normal(MachineView.Quad q) {
        double[] a = minus(q.p()[1], q.p()[0]);
        double[] b = minus(q.p()[2], q.p()[0]);
        double[] n = {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
        double l = Math.sqrt(dot(n, n));
        return new double[]{n[0] / l, n[1] / l, n[2] / l};
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /** The owner's rules: a drop-in item definition takes the machine and all its pictures, a drop-in PNG just itself. */
    @Test
    void theOwnersDropInsWin() {
        String one = "assets/hcm/textures/block/machine/trophy_gold_0.png";
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        assertTrue(all.containsKey(one));
        Map<String, byte[]> theirs = PackModels.files(Set.of("trophy_gold"), Set.of());
        assertTrue(theirs.keySet().stream().noneMatch(p -> p.contains("trophy_gold")), "nothing of ours for that name");
        assertTrue(theirs.containsKey("assets/hcm/textures/block/machine/trophy_silver_0.png"), "the rest stay");
        Set<String> repainted = MachineArt.repaintedBy(List.of("my-pack/" + one, "assets/hcm/textures/block/machine/x.png",
                "assets/minecraft/textures/block/stone.png"));
        assertEquals(Set.of(one), repainted);
        Map<String, byte[]> painted = PackModels.files(Set.of(), repainted);
        assertFalse(painted.containsKey(one));
        assertTrue(painted.containsKey("assets/hcm/items/trophy_gold.json"), "the model is still ours");
        assertEquals(Set.of(one), MachineArt.leftOut(Set.of(), repainted), "and it leaves HCM's folder");
    }

    /** The same machine every time: a changed byte would make every player load the pack again. */
    @Test
    void aMachineIsTheSameEveryTime() {
        MachineModel a = MachineShow.cup("trophy_gold", MachineColors.GOLD, 1);
        assertEquals(MachineArt.json("trophy_gold"), a.json());
        for (Map.Entry<String, byte[]> p : a.pictures().entrySet()) {
            assertTrue(java.util.Arrays.equals(p.getValue(), MachineArt.pictures(Set.of(), Set.of()).get(p.getKey())));
        }
    }
}
