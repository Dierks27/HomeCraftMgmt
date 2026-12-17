package com.dierks.homecraft.games.cpu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, found by the Snowball Fight's live check: the server refuses a drop chance for anything that isn't a mob, and
 * an NPC's body is a mannequin (not a mob). A helper given a snowball to hold threw there, and the throw switched every
 * NPC player off. Every drop chance {@link NpcBodies} sets is asked only of a mob.
 */
class NpcBodiesDropChanceTest {

    @Test
    void aDropChanceIsOnlyEverSetOnAMob() throws IOException {
        List<String> lines = Files.readAllLines(Path.of("src/main/java/com/dierks/homecraft/games/cpu/NpcBodies.java"));
        int found = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains("DropChance(")) {
                found++;
                String before = String.join("\n", lines.subList(Math.max(0, i - 3), i));
                assertTrue(before.contains("instanceof org.bukkit.entity.Mob"),
                        "line " + (i + 1) + " sets a drop chance without asking for a mob first: " + lines.get(i).trim());
            }
        }
        assertTrue(found >= 2, "the hand and the wings");
    }
}
