package com.dierks.homecraft.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.63.0, {@code /hcm farm}'s words, checked before the farm is touched. */
class FarmCommandTest {

    private static String[] a(String... words) {
        return words;
    }

    @Test
    void give() {
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato")));
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seeds", "chili_pepper", "12")));
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "produce", "CORN", "64")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed")), "no crop");
        assertTrue(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "banana"))
                .contains("tomato, lettuce, corn, rice, strawberry, chili_pepper"), "names the crops");
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "cake", "tomato")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "0")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "lots")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "9999")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "1", "x")));
        assertEquals("seed", FarmCommand.kind("SEEDS"));
        assertEquals("produce", FarmCommand.kind("crop"));
    }

    @Test
    void growAndStatus() {
        assertNull(FarmCommand.argsError("grow", a("farm", "grow")));
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "16")));
        assertNotNull(FarmCommand.argsError("grow", a("farm", "grow", "0")));
        assertNotNull(FarmCommand.argsError("grow", a("farm", "grow", "500")));
        assertNotNull(FarmCommand.argsError("grow", a("farm", "grow", "near")));
        assertNull(FarmCommand.argsError("status", a("farm", "status")));
        assertNotNull(FarmCommand.argsError("status", a("farm", "status", "x")));
        assertNotNull(FarmCommand.argsError("plant", a("farm", "plant")));
    }
}
