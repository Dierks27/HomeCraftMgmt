package com.dierks.homecraft.pack;

import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.tv.Kit;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteArtTest {

    private static final Map<String, byte[]> FILES = PackModels.files(Set.of(), Set.of());
    private static final Pattern MODEL = Pattern.compile("\"model\":\"hcm:([a-z0-9_/]+)\"");

    private static String text(String path) {
        assertNotNull(FILES.get(path), path + " is in the pack");
        return new String(FILES.get(path), StandardCharsets.UTF_8);
    }

    /** Every model an item names is there, every picture a model names, and every tint the model asks for. */
    @Test
    void everythingNamedIsThere() {
        assertEquals(RemoteArt.names().size(), new HashSet<>(RemoteArt.names()).size(), "each name once");
        for (String name : RemoteArt.names()) {
            assertTrue(PackModels.modelNames().contains(name), name);
            JsonParser.parseString(text(ClubModels.itemPath(name)));
            Matcher m = MODEL.matcher(text(ClubModels.itemPath(name)));
            int n = 0;
            while (m.find()) {
                n++;
                JsonObject model = JsonParser.parseString(text("assets/hcm/models/" + m.group(1) + ".json")).getAsJsonObject();
                for (Map.Entry<String, JsonElement> t : model.getAsJsonObject("textures").entrySet()) {
                    assertNotNull(FILES.get("assets/hcm/textures/" + t.getValue().getAsString().substring(4) + ".png"), t.toString());
                }
            }
            assertTrue(n > 0, name);
        }
    }

    /** The game takes no box beyond these, no scale above four, and spoils every other picture's small copies by an odd size. */
    @Test
    void theGameCanDrawThem() throws IOException {
        for (Map.Entry<String, byte[]> f : RemoteArt.files(Set.of(), Set.of()).entrySet()) {
            if (f.getKey().endsWith(".png")) {
                BufferedImage i = ImageIO.read(new ByteArrayInputStream(f.getValue()));
                assertEquals(0, i.getWidth() % 16 + i.getHeight() % 16, f.getKey());
            } else if (f.getKey().contains("/models/")) {
                JsonObject o = JsonParser.parseString(text(f.getKey())).getAsJsonObject();
                if (o.has("elements")) {
                    for (JsonElement e : o.getAsJsonArray("elements")) {
                        for (String end : List.of("from", "to")) {
                            e.getAsJsonObject().getAsJsonArray(end).forEach(v -> assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32, f.getKey()));
                        }
                    }
                    if (o.has("display")) {
                        o.getAsJsonObject("display").getAsJsonObject("gui").getAsJsonArray("scale").forEach(v -> assertTrue(v.getAsDouble() <= 4, f.getKey()));
                    }
                }
            }
        }
    }

    /** All thirty-two have their name, and it fits before the day at the end of the button. */
    @Test
    void everyTeamHasItsName() {
        for (String code : ("ARI ATL BAL BUF CAR CHI CIN CLE DAL DEN DET GB HOU IND JAX KC LAC LAR LV MIA MIN NE NO NYG NYJ PHI PIT SEA SF TB TEN WSH").split(" ")) {
            assertNotNull(RemoteArt.TEAMS.get(code), code);
            assertTrue(2.5 + RemoteArt.wide(RemoteArt.TEAMS.get(code)) * 0.75 <= 42.5, code);
            Kit k = Kit.home(new Team("1", code, code, code, 0, 0));
            assertEquals(6, RemoteArt.game(k.shirt(), k.second(), 0, 0).length);
        }
    }

    /** A playoff game may have a button before its teams are known. */
    @Test
    void aTeamNobodyKnowsYetHasAWordToo() {
        assertEquals("KC", RemoteArt.team("kc"));
        assertEquals("TBD", RemoteArt.team("TBD"));
        assertEquals("TBD", RemoteArt.team("WC1"));
    }

    @Test
    void theClockStandsInItsPlaces() {
        assertEquals(List.of("-", "7", "5", "6"), RemoteArt.clock("7:56"));
        assertEquals(List.of("1", "2", "0", "5"), RemoteArt.clock("12:05"));
        assertEquals(List.of("-", "-", "-", "-"), RemoteArt.clock("0.5"));
        assertEquals(List.of("-", "-", "-", "-"), RemoteArt.clock(null));
    }
}
