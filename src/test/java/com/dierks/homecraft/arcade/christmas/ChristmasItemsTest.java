package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.arcade.Collectors;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Christmas's items (0.62.0), the parts a test can read without a server: the keepsake candy cane is a stick underneath
 * (nothing to eat), the candy cane to eat has the candy apple's own base, the present's star is no food either; each
 * is drawn by HCM's pack as {@code hcm:candy_cane} or {@code hcm:candy_cane_keepsake}; their words; their ids are kept
 * off config rows.
 */
class ChristmasItemsTest {

    @Test
    void theBasesAPlayerWithoutThePackSees() {
        assertEquals(Material.STICK, ChristmasItems.KEEPSAKE_BASE, "the keepsake: a stick, never food");
        assertEquals(Material.APPLE, ChristmasItems.CANE_BASE, "the candy cane: the candy apple's own base");
        assertEquals(Material.NETHER_STAR, ChristmasItems.STAR_BASE, "the present's keepsake: a star, never food");
    }

    @Test
    void theCandyCanesAreThePacksModels() {
        assertEquals("hcm:candy_cane", ChristmasItems.modelOf(ChristmasItems.CANE));
        assertEquals("hcm:candy_cane_keepsake", ChristmasItems.modelOf(ChristmasItems.KEEPSAKE));
        assertNull(ChristmasItems.modelOf(ChristmasItems.STAR), "the star is vanilla's");
        assertNull(ChristmasItems.modelOf(null));
    }

    @Test
    void theirWords() {
        assertEquals("&fCandy Cane Keepsake 2026", ChristmasItems.keepsakeName(2026));
        assertEquals("&cCandy Cane", ChristmasItems.caneName());
        assertEquals("&6Christmas Star 2026", ChristmasItems.starName(2026));
        assertTrue(ChristmasItems.keepsakeLore(2026).contains("&aYours for good!"));
        assertTrue(ChristmasItems.caneLore(2026).contains("&7Eat it to zoom!"));
        assertTrue(ChristmasItems.starLore(2026).contains("&aYours for good!"));
        for (List<String> lore : List.of(ChristmasItems.keepsakeLore(2026), ChristmasItems.caneLore(2026),
                ChristmasItems.starLore(2026))) {
            assertEquals("&7Christmas 2026", lore.getFirst(), "the year first");
            assertEquals("&8Arcade prize", lore.getLast(), "like every prize: never sold");
        }
        assertFalse(String.join(" ", ChristmasItems.keepsakeLore(2026)).toLowerCase().contains("eat"),
                "the keepsake never says to eat it");
    }

    @Test
    void rudolphsRedNoseIsAKeepsakeNeverFood() {
        assertEquals(Material.FIREWORK_STAR, ChristmasItems.NOSE_BASE, "round and red, nothing to eat or place");
        assertEquals("&cRudolph's Red Nose 2026", ChristmasItems.noseName(2026));
        assertEquals("&7Christmas 2026", ChristmasItems.noseLore(2026).getFirst());
        assertEquals("&8Arcade prize", ChristmasItems.noseLore(2026).getLast());
        assertTrue(Collectors.reserved(ChristmasItems.noseId(2026)), "a config row can't take it");
        assertEquals("hcm:rudolph_nose", ChristmasItems.modelOf(ChristmasItems.NOSE), "a shiny red ball in the pack");
        assertEquals("minecraft:red_dye", ChristmasItems.NOSE_PLAIN.asString(), "and really red without it");
    }

    @Test
    void whatEachIsDrawnAsWithThePackAndWithout() {
        assertEquals("hcm:rudolph_nose", ChristmasItems.look(ChristmasItems.NOSE, true).asString());
        assertEquals("minecraft:red_dye", ChristmasItems.look(ChristmasItems.NOSE, false).asString(),
                "never its own item's picture: that is a grey ball");
        assertEquals("hcm:candy_cane", ChristmasItems.look(ChristmasItems.CANE, true).asString());
        assertNull(ChristmasItems.look(ChristmasItems.CANE, false), "an apple");
        assertNull(ChristmasItems.look(ChristmasItems.STAR, true), "vanilla's own either way");
        assertNull(ChristmasItems.look(null, true));
    }

    @Test
    void theirIdsAreKeptOffConfigRows() {
        for (String id : List.of(ChristmasItems.caneId(2026), ChristmasItems.keepsakeId(2026),
                ChristmasItems.starId(2026))) {
            assertTrue(id.startsWith("xmas_"), id);
            assertTrue(Collectors.reserved(id), "a config row can't take " + id);
        }
        assertFalse(ChristmasItems.caneId(2026).equals(ChristmasItems.keepsakeId(2026)));
    }
}
