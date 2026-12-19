package com.dierks.homecraft.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.64.0, {@code /hcm cookbook}'s words, checked before the plugin is touched. */
class CookbookCommandTest {

    private static String[] a(String... words) {
        return words;
    }

    @Test
    void theScreenAndTheGive() {
        assertNull(CookbookCommand.argsError(a("cookbook")), "the screen");
        assertNull(CookbookCommand.argsError(a("cookbook", "give", "Lilah")));
        assertNull(CookbookCommand.argsError(a("cookbook", "GIVE", "Lilah", "3")));
        assertEquals(CookbookCommand.USAGE, CookbookCommand.argsError(a("cookbook", "give")), "no player");
        assertEquals(CookbookCommand.USAGE, CookbookCommand.argsError(a("cookbook", "take", "Lilah")));
        assertEquals(CookbookCommand.USAGE, CookbookCommand.argsError(a("cookbook", "give", "Lilah", "1", "x")));
        assertNotNull(CookbookCommand.argsError(a("cookbook", "give", "Lilah", "0")));
        assertNotNull(CookbookCommand.argsError(a("cookbook", "give", "Lilah", "65")));
        assertTrue(CookbookCommand.argsError(a("cookbook", "give", "Lilah", "lots")).contains("lots"));
        assertEquals("hcm.cookbook.use", CookbookCommand.USE);
    }
}
