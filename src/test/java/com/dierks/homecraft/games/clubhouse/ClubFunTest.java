package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The little Christmas events in the Clubhouse (0.66.0), what can be checked without a server: the admins' status says
 * plainly when fewer than eight reindeer stand (the hunt can then never be finished); the plate asks nobody to bring
 * anything; the Elf's picture at the door is the cap it wears.
 */
class ClubFunTest {

    private static final Path SOURCE = Path.of("src/main/java/com/dierks/homecraft/games/clubhouse/ClubFun.java");

    @Test
    void theStatusSaysWhenFewerThanEightReindeerStand() {
        assertEquals("8 hidden in the Clubhouse", ClubFun.deerStatus(ChristmasFun.REINDEER));
        for (int n = 0; n < ChristmasFun.REINDEER; n++) {
            String line = ClubFun.deerStatus(n);
            assertTrue(line.startsWith("&c"), "in red: " + line);
            assertTrue(line.contains("only " + n + " of 8"), line);
            assertTrue(line.contains("nobody can find all eight"), line);
            assertTrue(line.contains("/hcm christmas reindeer where"), "and how to see which has no place: " + line);
        }
    }

    @Test
    void thePlateAsksNobodyToBringAnything() throws IOException {
        String code = Files.readString(SOURCE);
        // a visitor's things are put away at the door: no prompt, picture or word may ask for one of them
        assertFalse(code.contains("NOT_A_TREAT"), "a plain tap leaves a cookie: there is no refusal");
        assertFalse(code.contains("MILK_BUCKET"), "no picture of something to bring");
        assertFalse(code.contains("Hold a"), "no words asking for something in the hand");
    }

    @Test
    void theElfsPictureIsTheCapItWears() throws IOException {
        String fun = Files.readString(SOURCE);
        String elf = Files.readString(SOURCE.resolveSibling("ClubElf.java"));
        assertTrue(fun.contains("case ELF -> ClubElf.cap();"), "the hint's picture");
        assertTrue(elf.contains("setHelmet(cap())"), "what the Elf wears");
        assertTrue(elf.contains("ClubSanta.leather(Material.LEATHER_HELMET, RED, null)"), "a red cap");
    }
}
