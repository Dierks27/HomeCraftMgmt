package com.dierks.homecraft.unicorn;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Rainbow Dye: mixed from six dyes that make nothing else, and of nothing any vanilla recipe or animal takes. */
class RainbowDyeTest {

    private static List<String[]> uses() throws Exception {
        try (InputStream in = RainbowDyeTest.class.getResourceAsStream("/food/vanilla-uses-26.2.tsv")) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.startsWith("#"))
                    .map(l -> l.split("\t")).filter(w -> w.length >= 3).toList();
        }
    }

    @Test
    void oneOfEachColourOfTheRainbow() {
        assertEquals(List.of(Material.RED_DYE, Material.ORANGE_DYE, Material.YELLOW_DYE, Material.LIME_DYE,
                Material.LIGHT_BLUE_DYE, Material.PURPLE_DYE), RainbowDye.RECIPE);
        assertEquals(6, Set.copyOf(RainbowDye.RECIPE).size());
    }

    /**
     * No vanilla recipe is made of these six: the game's recipes that take only dyes mix two, three or four of them (checked
     * against every recipe of the 26.2 and 26.3 servers with the client's own files), and no HCM recipe takes a dye without
     * something that is none.
     */
    @Test
    void noVanillaRecipeMixesFiveDyesOrMore() throws Exception {
        for (String[] w : uses()) {
            if (w[0].equals("recipe") && w[1].equals("LIME_DYE")) {
                for (String made : w[2].split("[ |]")) {
                    if (made.startsWith("crafting_shapeless:")) {
                        assertTrue(!made.endsWith("_dye") && !made.contains("_dye_from"), "lime mixes into " + made);
                    }
                }
            }
        }
    }

    /** The trap of the foods: on a real dye's back every sheep, sign, collar, banner and firework would take it. */
    @Test
    void vanillaHasNoUseForIt() throws Exception {
        Set<String> used = new TreeSet<>();
        for (String[] w : uses()) {
            if (w[1].equals(RainbowDye.BASE.name()) && !(w[0].equals("component") && w[2].equals("jukebox_playable"))) {
                used.add(String.join(" ", w)); // (its music is taken off it)
            }
        }
        assertEquals(Set.of(), used);
    }

    /** Nothing else of ours is built on it, or a jam could dye a unicorn. */
    @Test
    void itsBaseIsItsOwn() throws Exception {
        Set<String> on = new TreeSet<>();
        try (Stream<Path> all = Files.walk(Path.of("src/main/java"))) {
            for (Path p : all.filter(f -> f.toString().endsWith(".java")).toList()) {
                if (Files.readString(p).contains(RainbowDye.BASE.name())) {
                    on.add(p.getFileName().toString());
                }
            }
        }
        on.remove("ClubhousePlanner.java"); // (a real disc hangs in a frame there)
        assertEquals(Set.of("RainbowDye.java"), on);
    }

    /** Wiring only a server can run: the recipe goes on after the pack, once, and the start-up check builds it again. */
    @Test
    void itsRecipeIsRegisteredAfterThePackAndLookedAtTwice() throws Exception {
        String plugin = Files.readString(Path.of("src/main/java/com/dierks/homecraft/HomeCraftManagement.java"));
        assertEquals(1, plugin.split("unicorns\\.registerRecipe\\(\\);", -1).length - 1);
        assertTrue(plugin.indexOf("packModels.enable();") < plugin.indexOf("unicorns.registerRecipe();"));
        assertTrue(plugin.indexOf("unicorns.registerRecipe();") < plugin.indexOf("RecipeSelfTest.run(this)"));
        assertTrue(Files.readString(Path.of("src/main/java/com/dierks/homecraft/crafting/RecipeSelfTest.java"))
                .contains("plugin.unicorns().registerRecipe();"));
    }
}
