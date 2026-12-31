package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.pack.AngelArt.Limb;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmoteArtTest {

    private static final Map<String, byte[]> FILES = PackModels.files(Set.of(), Set.of());

    private static String text(String path) {
        assertNotNull(FILES.get(path), path + " is in the pack");
        return new String(FILES.get(path), StandardCharsets.UTF_8);
    }

    private static JsonObject json(String path) {
        return JsonParser.parseString(text(path)).getAsJsonObject();
    }

    private static final Pattern MODEL = Pattern.compile("\"model\":\"hcm:([a-z0-9_/]+)\"");

    /** Every model an item names is there, and every picture a model names. */
    @Test
    void everythingNamedIsThere() {
        assertEquals(EmoteArt.names().size(), new HashSet<>(EmoteArt.names()).size(), "each name once");
        for (String name : EmoteArt.names()) {
            assertTrue(PackModels.modelNames().contains(name), name);
            Matcher m = MODEL.matcher(text(ClubModels.itemPath(name)));
            int n = 0;
            while (m.find()) {
                n++;
                JsonObject model = json("assets/hcm/models/" + m.group(1) + ".json");
                for (Map.Entry<String, JsonElement> t : model.getAsJsonObject("textures").entrySet()) {
                    String tex = t.getValue().getAsString();
                    if (!tex.startsWith("#")) {
                        assertNotNull(FILES.get("assets/hcm/textures/" + tex.substring(4) + ".png"), tex);
                    }
                }
            }
            assertTrue(n > 0, name);
        }
    }

    /** A player's part has a tint for each of its pixels, and a case for everything the Wardrobe has. */
    @Test
    void aPlayersBodyWearsTheWholeWardrobe() {
        List<String> gowns = DressCatalog.ALL.stream().filter(p -> p.kind() == Kind.DRESS).map(Piece::id).toList();
        List<String> shoes = DressCatalog.ALL.stream().filter(p -> p.kind() == Kind.SHOES).map(Piece::id).toList();
        for (boolean slim : new boolean[]{true, false}) {
            for (Part p : Part.values()) {
                if (p == Part.HEAD) {
                    continue;
                }
                JsonArray models = json(ClubModels.itemPath(EmoteArt.part(p, slim))).getAsJsonObject("model").getAsJsonArray("models");
                Limb l = EmoteArt.limb(p, slim);
                assertEquals(AngelArt.cells(l).size(), models.get(0).getAsJsonObject().getAsJsonArray("tints").size(), p.name());
                Set<Integer> words = new HashSet<>();
                for (int i = 1; i < models.size(); i++) {
                    JsonObject o = models.get(i).getAsJsonObject();
                    int word = o.get("index").getAsInt();
                    words.add(word);
                    List<String> cases = o.getAsJsonArray("cases").asList().stream()
                            .map(c -> c.getAsJsonObject().get("when").getAsString()).toList();
                    assertEquals(word == EmoteArt.FEET ? shoes : gowns, cases, p + " " + word);
                }
                boolean arm = p.name().startsWith("ARM") || p.name().startsWith("FORE");
                Set<Integer> want = arm ? Set.of(EmoteArt.CHEST) : p == Part.BODY ? Set.of(EmoteArt.CHEST, EmoteArt.LEGS)
                        : p.name().startsWith("LEG") ? Set.of(EmoteArt.LEGS) : Set.of(EmoteArt.LEGS, EmoteArt.FEET);
                assertEquals(want, words, p.name());
            }
        }
    }

    /** Whoever answers has a body cut like a player's, all of it. */
    @Test
    void thePeopleWhoAnswerAreWhole() {
        assertEquals(7, EmoteArt.PEOPLE.size());
        for (Person who : EmoteArt.PEOPLE) {
            for (Part p : Part.values()) {
                JsonArray boxes = json(EmoteArt.modelPath(EmoteArt.part(p, who))).getAsJsonArray("elements");
                JsonObject skin = boxes.get(0).getAsJsonObject();
                assertEquals(6, skin.getAsJsonObject("faces").size(), "the skin is closed, also where it is cut");
                Limb l = EmoteArt.limb(p, who.slim());
                assertEquals(l.high, skin.getAsJsonArray("to").get(1).getAsDouble() - skin.getAsJsonArray("from").get(1).getAsDouble());
                for (JsonElement b : boxes) {
                    b.getAsJsonObject().getAsJsonObject("faces").entrySet().forEach(f -> {
                        for (JsonElement uv : f.getValue().getAsJsonObject().getAsJsonArray("uv")) {
                            assertTrue(uv.getAsDouble() >= 0 && uv.getAsDouble() <= 16, who.id() + " " + p + " " + f);
                        }
                    });
                }
            }
        }
    }

    private static BufferedImage picture(String name) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(FILES.get(EmoteArt.texturePath(name))));
    }

    @Test
    void everyMoveHasAPictureOfItsOwn() throws IOException {
        Set<Integer> grounds = new HashSet<>();
        List<Emote> shown = new ArrayList<>(Emote.all());
        shown.add(Emote.CURTSY); // whoever wears a skirt sees her
        for (Emote e : shown) {
            BufferedImage i = picture(EmoteArt.tile(e));
            assertEquals(64, i.getWidth());
            assertEquals(64, i.getHeight());
            assertEquals(0, i.getRGB(0, 0) >>> 24, "round corners");
            grounds.add(i.getRGB(3, 32));
            Set<Integer> colours = new HashSet<>();
            for (int k = 0; k < 64 * 64; k++) {
                colours.add(i.getRGB(k % 64, k / 64));
            }
            assertTrue(colours.size() > 100, e + " is painted");
            assertTrue(json(ClubModels.itemPath(EmoteArt.tile(e))).get("oversized_in_gui").getAsBoolean(), "or it is cut at its slot");
            assertTrue(!json(ClubModels.itemPath(EmoteArt.small(e))).has("oversized_in_gui"));
        }
        assertTrue(grounds.size() >= 9, "told apart by colour alone");
        assertTrue(Arrays.equals(EmotePainter.picture(Emote.FLEX), EmotePainter.picture(Emote.FLEX)), "the same every time");
    }

    /** One picture of another size, and the game draws every far-off block of every world less finely. */
    @Test
    void noPictureSpoilsTheOthers() throws IOException {
        for (String path : FILES.keySet()) {
            if (path.contains("/textures/block/emote/")) {
                BufferedImage i = ImageIO.read(new ByteArrayInputStream(FILES.get(path)));
                assertEquals(0, i.getWidth() % 16, path);
                assertEquals(0, i.getHeight() % 16, path);
            }
        }
    }

    @Test
    void theOwnersOwnFilesWin() {
        String mine = "x/" + EmoteArt.texturePath(EmoteArt.tile(Emote.WAVE));
        assertEquals(Set.of(EmoteArt.texturePath(EmoteArt.tile(Emote.WAVE))), EmoteArt.repaintedBy(List.of(mine, "x/other.png")));
        assertTrue(!EmoteArt.files(Set.of(), EmoteArt.repaintedBy(List.of(mine))).containsKey(EmoteArt.texturePath(EmoteArt.tile(Emote.WAVE))));
        assertEquals(1, EmoteArt.leftOut(Set.of(EmoteArt.HEART), Set.of()).size(), "its definition");
    }
}
