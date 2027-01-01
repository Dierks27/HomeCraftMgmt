package com.dierks.homecraft.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The letters of the big screen's font: whole, all different, and as wide as the stage thinks they are. */
class FootballArtTest {

    private static final Map<String, byte[]> FILES = FootballArt.files(Set.of());

    @Test
    void theFontNamesItsPicturesAndEveryLetterOnce() throws Exception {
        JsonObject font = JsonParser.parseString(new String(FILES.get("assets/hcm/font/football.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Set<Integer> letters = new HashSet<>();
        for (JsonElement e : font.getAsJsonArray("providers")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("space")) {
                p.getAsJsonObject("advances").keySet().forEach(k -> assertTrue(letters.add(k.codePointAt(0)), "a letter twice"));
                continue;
            }
            byte[] png = FILES.get("assets/hcm/textures/" + p.get("file").getAsString().substring(4));
            BufferedImage im = ImageIO.read(new ByteArrayInputStream(png));
            JsonArray rows = p.getAsJsonArray("chars");
            assertEquals(0, im.getHeight() % rows.size());
            int high = im.getHeight() / rows.size();
            boolean fine = p.get("file").getAsString().matches(".*_(man_.*|tall_.*|low_.*|bench|head_.*|numbers|referee|ball|ring|emblem)\\.png");
            assertEquals(high / (fine ? FootballArt.FINE : 2), p.get("height").getAsInt());
            assertTrue(p.get("ascent").getAsInt() <= p.get("height").getAsInt(), "the game takes no letter that hangs so high");
            assertTrue(p.get("ascent").getAsInt() <= p.get("height").getAsInt(), "the game refuses such a font");
            for (int r = 0; r < rows.size(); r++) {
                int[] row = rows.get(r).getAsString().codePoints().toArray();
                assertEquals(0, im.getWidth() % row.length);
                int wide = im.getWidth() / row.length;
                assertTrue(wide <= 256 && high <= 256);
                for (int c = 0; c < row.length; c++) {
                    assertTrue(letters.add(row[c]), "a letter twice");
                    boolean empty = true;
                    boolean last = false;
                    for (int y = 0; y < high; y++) {
                        for (int x = 0; x < wide; x++) {
                            boolean dot = im.getRGB(c * wide + x, r * high + y) >>> 24 != 0;
                            empty &= !dot;
                            int clear = im.getRGB(c * wide + x, r * high + y) >>> 24;
                            assertTrue(clear <= 1 || clear == 255, "half see-through: the game shows the black wall there");
                            last |= dot && x == wide - 1;
                        }
                    }
                    assertTrue(empty || last, "letter " + Integer.toHexString(row[c]) + " ends too soon, so it would be narrower");
                }
            }
        }
        for (int yard = -20; yard < 120; yard++) {
            assertTrue(letters.contains((int) FootballArt.grass(yard)) && letters.contains((int) FootballArt.bare(yard)) && letters.contains((int) FootballArt.crowd(yard, yard % 2 == 0)));
        }
        for (FootballArt.Coat coat : FootballArt.Coat.values()) {
            assertTrue(letters.contains((int) FootballArt.emblem(coat, false)) && letters.contains((int) FootballArt.emblem(coat, true)));
        }
        for (char c : new char[]{FootballArt.WIPE_FRONT, FootballArt.WIPE_END, FootballArt.WIPE_BALL, FootballArt.EMBLEM_BACK, FootballArt.timeouts(0, 3), FootballArt.timeouts(3, 3), FootballArt.timeouts(2, 2), FootballArt.HAS_BALL, FootballArt.SHADOW, FootballArt.RING, FootballArt.GOAL_LEFT, FootballArt.GOAL_RIGHT, FootballArt.NEAR_POST_LEFT, FootballArt.NEAR_POST_RIGHT, FootballArt.ball(0), FootballArt.ball(-3), FootballArt.HELD, FootballArt.trail(9), FootballArt.MARKER,
                FootballArt.flag(3, true), FootballArt.falling(true, 15), FootballArt.fallingLow(true, 15), FootballArt.falling(false, 3), FootballArt.fallingLow(false, 3),
                FootballArt.fans(3, true), FootballArt.BENCH_CLOSE, FootballArt.BENCH_EMPTY, FootballArt.bench(5, FootballArt.Ink.HELMET, 2), FootballArt.bench(74, FootballArt.Ink.FIXED, 0), FootballArt.referee(FootballArt.Pose.CROSS, 15)}) {
            assertTrue(letters.contains((int) c));
        }
    }

    private static int count(int[] px, java.util.function.IntPredicate what) {
        return (int) java.util.Arrays.stream(px).filter(c -> c != 0 && what.test(c & 0xFFFFFF)).count();
    }

    private static boolean brown(int c) {
        int r = c >> 16;
        return r > 80 && (c >> 8 & 255) < r * 0.52 && (c & 255) < r * 0.25;
    }

    @Test
    void everyManIsWholeInHisPicture() {
        int side = FootballMan.CELL;
        for (FootballArt.Pose p : FootballArt.PLAYER) {
            int ball = 0;
            for (int d = 0; d < FootballArt.DIRS; d++) {
                int[][] m = FootballMan.man(p, d).layers();
                for (int i = 0; i < side * side; i++) {
                    int here = 0;
                    for (int[] l : m) {
                        here += l[i] != 0 ? 1 : 0;
                    }
                    assertTrue(here <= 1, "two colours on one spot");
                    boolean edge = i % side == 0 || i / side == 0 || i % side == side - 1 || i / side == side - 1;
                    assertFalse(edge && here > 0, p + " " + d + " is cut off");
                }
                assertTrue(count(m[FootballMan.SHIRT], c -> true) > 40, p + " " + d);
                int seen = count(m[FootballMan.FIXED], FootballArtTest::brown);
                assertTrue(p.hasBall() || seen == 0, p + " " + d + " has a ball");
                ball = Math.max(ball, seen);
            }
            assertTrue(!p.hasBall() || ball > 12, p + " has no ball to be seen");
        }
    }

    /** One knows at once whether a man comes or goes: his face behind the bars, or the bare helmet; and where his number is. */
    @Test
    void frontAndBackAreNeverAlike() {
        java.util.function.IntPredicate skin = c -> (c >> 16) > 90 && (c >> 16) - (c & 255) > 40;
        java.util.function.IntPredicate bars = c -> (c >> 16) > 100 && (c >> 16) - (c & 255) < 30;
        for (int d = 0; d < FootballArt.DIRS; d++) {
            int[] face = FootballMan.helmet(d)[FootballMan.FIXED];
            boolean comes = d >= 1 && d <= 7;
            boolean goes = d >= 11 && d <= 13;
            assertTrue(!comes || count(face, skin) > 8 && count(face, bars) > 25, "no face " + d);
            assertTrue(!goes || count(face, skin) < 3 && count(face, bars) < 22, "a face at the back " + d);
        }
        for (FootballArt.Pose p : List.of(FootballArt.Pose.STAND, FootballArt.Pose.RUN0, FootballArt.Pose.RUN3, FootballArt.Pose.RUN6, FootballArt.Pose.BACK1)) {
            for (int d = 0; d < FootballArt.DIRS; d++) {
                boolean number = FootballMan.man(p, d).number() != null;
                assertTrue(d % 8 > 1 && d % 8 < 7 || !number, p + " " + d + " a number seen from the side");
                assertTrue(d % 8 != 4 || number, p + " " + d + " no number");
            }
        }
    }

    /** Whatever is written for him, it is all in the font, stays on him and ends at the same place. */
    @Test
    void aManIsWrittenOnOneSpot() throws Exception {
        JsonObject font = JsonParser.parseString(new String(FILES.get("assets/hcm/font/football.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Map<Integer, Double> goes = new java.util.HashMap<>();
        for (JsonElement e : font.getAsJsonArray("providers")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("space")) {
                p.getAsJsonObject("advances").entrySet().forEach(a -> goes.put(a.getKey().codePointAt(0), a.getValue().getAsDouble()));
                continue;
            }
            BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get("assets/hcm/textures/" + p.get("file").getAsString().substring(4))));
            JsonArray rows = p.getAsJsonArray("chars");
            double scale = p.get("height").getAsDouble() * rows.size() / im.getHeight();
            for (JsonElement row : rows) {
                int[] all = row.getAsString().codePoints().toArray();
                for (int c : all) {
                    goes.put(c, (int) (0.5 + im.getWidth() / all.length * scale) + 1.0); // as the game does it
                }
            }
        }
        for (FootballArt.Pose p : FootballArt.PLAYER) {
            for (int d = 0; d < FootballArt.DIRS; d++) {
                for (int head = 0; head < FootballArt.HEADS; head++) {
                    for (String n : List.of("", "7", "88", "123", "x")) {
                        StringBuilder all = new StringBuilder();
                        FootballArt.footballer(p, d, head, n).forEach(s -> all.append(s.letters()));
                        double x = 0;
                        String[] rows = all.toString().split("\n");
                        assertEquals(3, rows.length);
                        for (int c : rows[0].codePoints().toArray()) {
                            x += goes.get(c);
                            assertTrue(x > -4 && x < FootballArt.MAN_WIDE + 6, "off him");
                        }
                        assertEquals(FootballArt.MAN_WIDE + 1, x, 1e-9, p + " " + d + " " + n);
                        assertEquals(0, goes.get(rows[1].codePointAt(0)) + goes.get(rows[2].codePointAt(0)));
                    }
                }
            }
        }
    }

    /** The game draws letters in any order it likes: whatever lies on something else says so, and the rest lies side by side. */
    @Test
    void whatLiesOnTheShirtIsHeldBefore() {
        for (FootballArt.Pose p : FootballArt.PLAYER) {
            for (int d = 0; d < FootballArt.DIRS; d++) {
                List<FootballArt.Stroke> all = FootballArt.footballer(p, d, 1, "88");
                boolean before = false;
                for (FootballArt.Stroke s : all) {
                    assertTrue(!before || s.before(), p + " " + d + ": what is held before is written last");
                    before = s.before();
                    assertTrue(before || s.ink() != FootballArt.Ink.NUMBER, p + " " + d);
                    assertTrue(!before || s.ink() != FootballArt.Ink.SHIRT && s.ink() != FootballArt.Ink.SHADOW, p + " " + d);
                }
                assertTrue(FootballMan.low(p) || before, p + " " + d + " has no head");
            }
        }
    }

    @Test
    void theLegsGoRoundAndTheBallGoesAlong() {
        java.util.Set<FootballArt.Pose> seen = java.util.EnumSet.noneOf(FootballArt.Pose.class);
        for (double yards = -10; yards < 10; yards += 0.1) {
            FootballArt.Pose p = FootballArt.Pose.run(yards);
            seen.add(p);
            assertEquals("CARRY" + p.name().substring(3), p.withBall().name());
            assertEquals("DROP" + FootballArt.Pose.back(yards).name().substring(4), FootballArt.Pose.back(yards).withBall().name());
        }
        assertEquals(8, seen.size());
        for (FootballArt.Pose p : List.of(FootballArt.Pose.STAND, FootballArt.Pose.FALL, FootballArt.Pose.DOWN, FootballArt.Pose.KNEE, FootballArt.Pose.JOY0, FootballArt.Pose.CATCH)) {
            assertTrue(p.withBall().hasBall() && !p.hasBall(), p.name());
        }
    }

    /** Every pixel of a man on the bench in one ink only, and ten yards of the letters end where they shall. */
    @Test
    void theBenchIsPaintedInLayers() throws Exception {
        BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get(FootballArt.texturePath("bench"))));
        int inks = FootballArt.BENCH_INKS.size();
        for (int jump = 0; jump < 3; jump++) {
            for (int y = 0; y < FootballArt.BENCH_HIGH - 1; y++) {
                for (int x = 0; x < im.getWidth(); x++) {
                    int on = 0;
                    for (int ink = 0; ink < inks; ink++) {
                        on += im.getRGB(x, (jump * inks + ink) * FootballArt.BENCH_HIGH + y) >>> 24 == 255 ? 1 : 0;
                    }
                    assertTrue(on <= 1, "two colours on one spot of the bench");
                }
            }
        }
        double letter = (int) (0.5 + FootballArt.BENCH_YARD) + 1; // as the game does it
        JsonObject font = JsonParser.parseString(new String(FILES.get("assets/hcm/font/football.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, Double> steps = new java.util.HashMap<>();
        font.getAsJsonArray("providers").forEach(e -> {
            if (e.getAsJsonObject().has("advances")) {
                e.getAsJsonObject().getAsJsonObject("advances").entrySet().forEach(a -> steps.put(a.getKey(), a.getValue().getAsDouble()));
            }
        });
        assertEquals(FootballArt.BENCH_YARD, letter + steps.get(String.valueOf(FootballArt.BENCH_CLOSE)), 1e-9);
        assertEquals(FootballArt.BENCH_YARD, steps.get(String.valueOf(FootballArt.BENCH_EMPTY)), 1e-9);
        assertEquals(-10 * FootballArt.BENCH_YARD, FootballArt.BENCH_BACK.chars().mapToDouble(c -> steps.get(String.valueOf((char) c))).sum(), 1e-9);
    }

    /** No two coats of a helmet on one spot, both ways round alike, and each letter's way back ends where it began. */
    @Test
    void theHelmetsOfTheScoreStripArePaintedInCoats() throws Exception {
        BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get(FootballArt.texturePath("emblem"))));
        int coats = FootballArt.Coat.values().length;
        int w = FootballArt.EMBLEM_W;
        int[] many = new int[coats];
        for (int y = 0; y < FootballArt.EMBLEM_H; y++) {
            for (int x = 0; x < w; x++) {
                int on = 0;
                for (int c = 0; c < coats; c++) {
                    int right = im.getRGB(c * w + x, y);
                    int left = im.getRGB((coats + c + 1) * w - 1 - x, y);
                    assertTrue(right == left || right >>> 24 < 2 && left >>> 24 < 2, "it looks the other way, and that is all");
                    on += right >>> 24 == 255 ? 1 : 0;
                    many[c] += right >>> 24 == 255 ? 1 : 0;
                }
                assertTrue(on <= 1, "two colours on one spot of the helmet");
            }
        }
        for (int dots : many) {
            assertTrue(dots > 15, "a coat is missing");
        }
        JsonObject font = JsonParser.parseString(new String(FILES.get("assets/hcm/font/football.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        double back = 0;
        for (JsonElement e : font.getAsJsonArray("providers")) {
            if (e.getAsJsonObject().has("advances")) {
                back = e.getAsJsonObject().getAsJsonObject("advances").get(String.valueOf(FootballArt.EMBLEM_BACK)).getAsDouble();
            }
        }
        assertEquals(0, (int) (0.5 + w / (double) FootballArt.FINE) + 1 + back, 1e-9);
    }

    /** The near post by itself is the goal's own, dot for dot, and nothing else of it; the two stand near together, as from the side line. */
    @Test
    void theNearPostLiesExactlyOnTheGoal() throws Exception {
        BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get(FootballArt.texturePath("goal"))));
        int w = FootballArt.GOAL_W;
        assertEquals(4 * w, im.getWidth());
        assertEquals(17.5, FootballArt.GOAL_NEAR - FootballArt.GOAL_FAR, 1e-9, "not turned towards us");
        for (int left = 0; left < 2; left++) {
            int dots = 0;
            for (int y = 0; y < FootballArt.GOAL_H; y++) {
                for (int x = 0; x < w; x++) {
                    int alone = im.getRGB((2 + left) * w + x, y);
                    if (alone >>> 24 == 255) {
                        dots++;
                        assertEquals(alone, im.getRGB(left * w + x, y));
                        double from = (left == 0 ? x + 0.5 : w - x - 0.5) - FootballArt.GOAL_NEAR;
                        assertTrue(Math.abs(from) <= 4, "only what belongs to the near post");
                    }
                }
            }
            assertTrue(dots > 3 * 70, "a whole post, thick enough to be seen over the ball");
        }
    }

    /** As many lights are lit as there are timeouts left. */
    @Test
    void theLightsForTheTimeoutsCanBeCounted() throws Exception {
        BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get(FootballArt.texturePath("lights"))));
        int one = 0;
        for (int of = 3; of >= 2; of--) {
            for (int left = 0; left <= of; left++) {
                int at = (FootballArt.timeouts(left, of) - FootballArt.timeouts(0, 3)) * FootballArt.LIGHTS_W;
                int lit = 0;
                for (int i = 0; i < FootballArt.LIGHTS_W * FootballArt.LIGHTS_H; i++) {
                    lit += (im.getRGB(at + i % FootballArt.LIGHTS_W, i / FootballArt.LIGHTS_W) >> 16 & 255) > 200 ? 1 : 0;
                }
                one = left == 1 && of == 3 ? lit : one;
                assertEquals(left * one, lit);
            }
        }
        assertTrue(one > 60, "a round light, not a dash");
    }

    /** The glass under the words is seen through, each step darker, and all its files are there. */
    @Test
    void theGlassIsThere() throws Exception {
        int was = 0;
        for (int step = 1; step <= FootballArt.GLASS; step++) {
            String name = FootballArt.glassId(step).substring(4);
            assertTrue(new String(FILES.get(ClubModels.itemPath(name)), StandardCharsets.UTF_8).contains("hcm:item/placeholder/" + name));
            JsonObject model = JsonParser.parseString(new String(FILES.get(ClubModels.placeholderModelPath(name)), StandardCharsets.UTF_8)).getAsJsonObject();
            String picture = model.getAsJsonObject("textures").get("glass").getAsString();
            BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get("assets/hcm/textures/" + picture.substring(4) + ".png")));
            int dark = im.getRGB(3, 3) >>> 24;
            assertTrue(dark > was && dark < 200, "glass, not a board");
            was = dark;
        }
    }

    @Test
    void itIsInThePackAndADropInRepaintsASheet() {
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        assertTrue(all.keySet().containsAll(FILES.keySet()));
        String shirt = FootballArt.texturePath("man_shirt");
        assertEquals(Set.of(shirt), FootballArt.repaintedBy(List.of("my-pack/" + shirt, "assets/hcm/textures/item/x.png")));
        assertFalse(PackModels.files(Set.of(), Set.of(shirt)).containsKey(shirt));
        assertEquals(Set.of(shirt), FootballArt.leftOut(Set.of(shirt, "card_ace_spades")));
        assertArrayEquals(all.get(shirt), FootballArt.files(Set.of()).get(shirt));
        assertEquals("%1$s", JsonParser.parseString(new String(all.get(PackModels.LANG_PATH), StandardCharsets.UTF_8)).getAsJsonObject().get(FootballArt.EITHER).getAsString());
        long bytes = FILES.values().stream().mapToLong(b -> b.length).sum();
        assertTrue(bytes < 850_000, bytes + " bytes in the pack");
    }
}
