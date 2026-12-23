package com.dierks.homecraft.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every castle model can be drawn (its definition, its boxes and its colours are in the pack, on block textures), has a
 * plain look, and gives way to the owner's own.
 */
class CastleArtTest {

    private static final Map<String, byte[]> FILES = CastleArt.files(Set.of(), Set.of());

    private static String text(byte[] b) {
        return new String(b, StandardCharsets.UTF_8);
    }

    @Test
    void everyModelIsWholeAndDrawnFromBlockTextures() {
        assertEquals(CastleArt.names().size() * 3, FILES.size());
        Map<String, String> json = new HashMap<>();
        FILES.forEach((p, b) -> {
            if (p.endsWith(".json")) {
                json.put(p, text(b));
            }
        });
        for (CastleArt.Art art : CastleArt.all().values()) {
            String name = art.name();
            assertTrue(name.matches("castle_[a-z0-9_]+"), name);
            assertNull(PackModels.problem(name, json, FILES.keySet()), name);
            JsonObject model = JsonParser.parseString(json.get(CastleArt.modelPath(name))).getAsJsonObject();
            assertEquals("hcm:block/castle/" + name, model.getAsJsonObject("textures").get("s").getAsString());
            assertEquals(art.cubes().size(), model.getAsJsonArray("elements").size());
            assertTrue(art.cubes().size() <= 200, name + " is too much to draw: " + art.cubes().size());
            for (CastleArt.Cube c : art.cubes()) {
                assertTrue(c.x0() < c.x1() && c.y0() < c.y1() && c.z0() < c.z1(), name + ": a flat box " + c);
            }
            assertTrue(model.getAsJsonObject("display").has("gui"));
            assertArrayEquals(new byte[]{(byte) 0x89, 'P', 'N', 'G'}, java.util.Arrays.copyOf(
                    FILES.get(CastleArt.sheetPath(name)), 4));
            assertFalse(art.plain().isEmpty(), name + " has no plain look");
            for (CastleArt.Part p : art.plain()) {
                assertTrue(p.material() != Material.POISONOUS_POTATO && p.material() != Material.OMINOUS_BOTTLE);
                assertFalse(p.material().name().matches(".*(CANDLE_CAKE|_WALL_|POTTED_|^FIRE|_STEM|_CROP).*"),
                        name + ": a block that is no item can't be shown: " + p.material());
            }
        }
        assertTrue(PackModels.modelNames().containsAll(CastleArt.names()));
        assertTrue(PackModels.files(Set.of(), Set.of()).keySet().containsAll(FILES.keySet()));
        assertThrows(IllegalArgumentException.class, () -> CastleArt.get("castle_nothing"));
    }

    @Test
    void noTwoFoodsLookAlikeWithoutThePackEither() {
        List<String> foods = CastleArt.names().stream().filter(n -> n.startsWith("castle_food_")).toList();
        assertEquals(24, foods.size());
        Set<Material> plain = new HashSet<>();
        foods.forEach(f -> assertTrue(plain.add(CastleArt.get(f).material()), f));
        for (CastleArt.Art a : CastleArt.all().values()) {
            double low = a.cubes().stream().mapToDouble(CastleArt.Cube::y0).min().orElseThrow();
            assertTrue(low > -2 && low < 1.5, a.name() + " stands on its floor: " + low);
        }
    }

    @Test
    void theOwnersOwnWins() {
        Map<String, byte[]> without = CastleArt.files(Set.of("castle_teapot"), Set.of());
        assertEquals(FILES.size() - 3, without.size());
        assertEquals(3, CastleArt.leftOut(Set.of("castle_teapot"), Set.of()).size());
        String sheet = CastleArt.sheetPath("castle_toy");
        assertEquals(Set.of(sheet), CastleArt.repaintedBy(List.of("my-pack/" + sheet, "assets/hcm/textures/other.png")));
        assertFalse(CastleArt.files(Set.of(), Set.of(sheet)).containsKey(sheet));
        assertTrue(CastleArt.files(Set.of(), Set.of(sheet)).containsKey(CastleArt.modelPath("castle_toy")));
    }
}
