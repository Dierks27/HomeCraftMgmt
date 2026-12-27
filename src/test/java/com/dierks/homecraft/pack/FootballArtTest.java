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
                assertEquals(-FootballArt.CELL / 2 - 1, p.getAsJsonObject("advances").get(String.valueOf(FootballArt.BACK)).getAsInt());
                continue;
            }
            byte[] png = FILES.get("assets/hcm/textures/" + p.get("file").getAsString().substring(4));
            BufferedImage im = ImageIO.read(new ByteArrayInputStream(png));
            JsonArray rows = p.getAsJsonArray("chars");
            assertEquals(0, im.getHeight() % rows.size());
            int high = im.getHeight() / rows.size();
            assertEquals(high / 2, p.get("height").getAsInt());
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
                    assertTrue(empty || row[c] >= 0xE900 && row[c] < 0xEB60 || last, "letter " + Integer.toHexString(row[c]) + " ends too soon, so it would be narrower");
                }
            }
        }
        for (int l = 0; l < FootballArt.LAYERS; l++) {
            for (FootballArt.Pose p : FootballArt.PLAYER) {
                for (int d = 0; d < FootballArt.DIRS; d++) {
                    assertTrue(letters.contains((int) FootballArt.man(l, p, d)));
                }
            }
        }
        for (int yard = -20; yard < 120; yard++) {
            assertTrue(letters.contains((int) FootballArt.grass(yard)) && letters.contains((int) FootballArt.bare(yard)) && letters.contains((int) FootballArt.crowd(yard, yard % 2 == 0)));
        }
        for (char c : new char[]{FootballArt.SHADOW, FootballArt.RING, FootballArt.GOAL_LEFT, FootballArt.GOAL_RIGHT, FootballArt.ball(0), FootballArt.ball(2), FootballArt.MARKER,
                FootballArt.flag(3, true), FootballArt.falling(true, 15), FootballArt.fallingLow(true, 15), FootballArt.falling(false, 3), FootballArt.fallingLow(false, 3),
                FootballArt.fans(3, true), FootballArt.bench(5, true, 2), FootballArt.referee(FootballArt.Pose.CROSS, 15)}) {
            assertTrue(letters.contains((int) c));
        }
    }

    @Test
    void everyManIsWholeInHisPicture() {
        int[][] men = FootballArt.men();
        int wide = FootballArt.CELL * FootballArt.DIRS;
        for (FootballArt.Pose p : FootballArt.PLAYER) {
            for (int d = 0; d < FootballArt.DIRS; d++) {
                int[] seen = new int[FootballArt.LAYERS];
                for (int y = 0; y < FootballArt.CELL; y++) {
                    for (int x = 0; x < FootballArt.CELL; x++) {
                        int here = 0;
                        for (int l = 0; l < FootballArt.LAYERS; l++) {
                            if (men[l][(p.ordinal() * FootballArt.CELL + y) * wide + d * FootballArt.CELL + x] >>> 24 > 25) {
                                here++;
                                seen[l]++;
                            }
                        }
                        assertTrue(here <= 1, "two colours on one spot");
                        boolean edge = x == 0 || y == 0 || x == FootballArt.CELL - 1 || y == FootballArt.CELL - 1;
                        assertFalse(edge && here > 0, p + " " + d + " is cut off");
                    }
                }
                int needs = p == FootballArt.Pose.DOWN ? 1 : 12; // lying toward the camera his trousers are behind him
                assertTrue(seen[FootballArt.SHIRT] > needs && seen[FootballArt.HELMET] > needs && (needs == 1 || seen[FootballArt.TROUSERS] > 4), p + " " + d);
            }
        }
    }

    /** Whatever stands on the shirt, the picture is as wide as without it and stays where it is; and it stands on him. */
    @Test
    void aNumberEndsWhereItBegan() throws Exception {
        JsonObject font = JsonParser.parseString(new String(FILES.get("assets/hcm/font/football.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Map<Integer, Double> goes = new java.util.HashMap<>();
        for (JsonElement e : font.getAsJsonArray("providers")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("space")) {
                p.getAsJsonObject("advances").entrySet().forEach(a -> goes.put(a.getKey().codePointAt(0), a.getValue().getAsDouble()));
            } else if (p.get("file").getAsString().endsWith("numbers.png")) {
                BufferedImage im = ImageIO.read(new ByteArrayInputStream(FILES.get(FootballArt.texturePath("numbers"))));
                JsonArray rows = p.getAsJsonArray("chars");
                int high = im.getHeight() / rows.size();
                for (int r = 0; r < rows.size(); r++) {
                    int[] row = rows.get(r).getAsString().codePoints().toArray();
                    int wide = im.getWidth() / row.length;
                    for (int c = 0; c < row.length; c++) {
                        int last = 0;
                        for (int i = 0; i < wide * high; i++) {
                            last = im.getRGB(c * wide + i % wide, r * high + i / wide) >>> 24 != 0 ? Math.max(last, i % wide + 1) : last;
                        }
                        goes.put(row[c], (int) (0.5 + last / 2.0) + 1.0); // as the game does it
                    }
                }
            }
        }
        for (FootballArt.Pose p : FootballArt.PLAYER) {
            for (int d = 0; d < FootballArt.DIRS; d++) {
                for (String n : List.of("7", "11", "88")) {
                    for (boolean patch : new boolean[]{false, true}) {
                        double x = 21;
                        for (int c : FootballArt.number(n, p, d, patch).codePoints().toArray()) {
                            x += goes.get(c);
                            assertTrue(x > 0 && x < 30, "off him");
                        }
                        assertEquals(21, x, 1e-9, p + " " + d + " " + n);
                    }
                }
            }
        }
        assertEquals("", FootballArt.number("", FootballArt.Pose.STAND, 0, false));
    }

    @Test
    void itIsInThePackAndADropInRepaintsASheet() {
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        assertTrue(all.keySet().containsAll(FILES.keySet()));
        String shirt = FootballArt.texturePath("shirt");
        assertEquals(Set.of(shirt), FootballArt.repaintedBy(List.of("my-pack/" + shirt, "assets/hcm/textures/item/x.png")));
        assertFalse(PackModels.files(Set.of(), Set.of(shirt)).containsKey(shirt));
        assertEquals(Set.of(shirt), FootballArt.leftOut(Set.of(shirt, "card_ace_spades")));
        assertArrayEquals(all.get(shirt), FootballArt.files(Set.of()).get(shirt));
        assertEquals("%1$s", JsonParser.parseString(new String(all.get(PackModels.LANG_PATH), StandardCharsets.UTF_8)).getAsJsonObject().get(FootballArt.EITHER).getAsString());
        long bytes = FILES.values().stream().mapToLong(b -> b.length).sum();
        assertTrue(bytes < 260_000, bytes + " bytes in the pack");
    }
}
