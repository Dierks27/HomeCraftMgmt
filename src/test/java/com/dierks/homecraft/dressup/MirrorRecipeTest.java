package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Wardrobe Mirror's recipe as shipped: things that can be gathered, and like no other recipe, ours or vanilla's. */
class MirrorRecipeTest {

    private static final YamlConfiguration BUNDLED = LayoutFixtures.bundled();

    @Test
    void itIsGlassBetweenTwoGoldPostsWithAFlowerOnTop() {
        assertEquals(List.of("GFG", "GPG", "GPG"), BUNDLED.getStringList("recipes." + MirrorItem.RECIPE + ".shape"));
        ConfigurationSection in = BUNDLED.getConfigurationSection("recipes." + MirrorItem.RECIPE + ".ingredients");
        assertNotNull(in);
        assertEquals(Set.of("G", "F", "P"), in.getKeys(false));
        assertEquals(Material.GOLD_INGOT, Material.valueOf(in.getString("G")));
        assertEquals("#small_flowers", in.getString("F"));
        assertEquals(Material.GLASS, Material.valueOf(in.getString("P")));
    }

    @Test
    void noOtherBlocksRecipeHasItsShapeAndParts() {
        ConfigurationSection all = BUNDLED.getConfigurationSection("recipes");
        String mine = grid(all.getConfigurationSection(MirrorItem.RECIPE));
        int seen = 0;
        for (String key : all.getKeys(true)) {
            ConfigurationSection r = all.getConfigurationSection(key);
            if (r != null && r.contains("shape") && !key.equals(MirrorItem.RECIPE)) {
                seen++;
                assertFalse(grid(r).equals(mine), key);
            }
        }
        assertTrue(seen > 10, "the other blocks were looked at: " + seen);
    }

    private static String grid(ConfigurationSection r) {
        StringBuilder out = new StringBuilder();
        for (String row : r.getStringList("shape")) {
            for (char c : row.toCharArray()) {
                out.append(c == ' ' ? "-" : r.getString("ingredients." + c)).append(' ');
            }
        }
        return out.toString();
    }

    /** Vanilla takes the mirror's own base for nothing at all, so no recipe ever eats a mirror. */
    @Test
    void vanillaHasNoUseForTheMirror() throws Exception {
        int lines = 0;
        Set<String> used = new TreeSet<>();
        try (InputStream in = getClass().getResourceAsStream("/food/vanilla-uses-26.2.tsv")) {
            assertNotNull(in);
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] w = line.split("\t");
                if (line.startsWith("#") || w.length < 3) {
                    continue;
                }
                lines++;
                if (w[1].equals(MirrorItem.BASE.name()) && !w[0].equals("block") && !w[0].equals("tag")) {
                    used.add(line);
                }
            }
        }
        assertTrue(lines > 1000, "the list was read: " + lines);
        assertEquals(Set.of(), used, "nothing is made of, burnt with or bought for a mirror");
    }

    /**
     * Wiring only a server can run: the recipe goes through {@code RecipeManager}, whose ledger leaves alone what a reload
     * didn't change, and it is registered once at start-up, after the pack (whether it carries its picture is known then).
     */
    @Test
    void itIsRegisteredWithTheOtherBlocksOnceAfterThePack() throws Exception {
        String plugin = Files.readString(Path.of("src/main/java/com/dierks/homecraft/HomeCraftManagement.java"));
        String startUp = plugin.substring(plugin.indexOf("public void onEnable()"),
                plugin.indexOf("recipesDone = recipes.batch(() -> {"));
        assertEquals(1, startUp.split("recipeManager\\.registerRecipes\\(\\);", -1).length - 1);
        assertTrue(startUp.indexOf("packModels.enable();") < startUp.indexOf("recipeManager.registerRecipes();"));
        String blocks = Files.readString(Path.of("src/main/java/com/dierks/homecraft/crafting/RecipeManager.java"));
        assertTrue(blocks.contains("MirrorItem.RECIPE.equals(def.key())"));
    }
}
