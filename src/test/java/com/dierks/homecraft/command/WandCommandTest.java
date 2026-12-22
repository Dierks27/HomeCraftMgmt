package com.dierks.homecraft.command;

import com.dierks.homecraft.wand.Spell;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /hcm wand}'s words, checked before the plugin is touched. */
class WandCommandTest {

    private static String[] a(String... words) {
        return words;
    }

    @Test
    void theWheelAndTheAdminsFour() {
        assertNull(WandCommand.argsError(a("wand")), "the spell wheel");
        assertNull(WandCommand.argsError(a("wand", "give", "Lilah")));
        assertNull(WandCommand.argsError(a("wand", "GIVE", "Lilah")));
        assertNull(WandCommand.argsError(a("wand", "reset", "Lilah")));
        assertNull(WandCommand.argsError(a("wand", "status")));
        assertNull(WandCommand.argsError(a("wand", "status", "Lilah")));
        assertNull(WandCommand.argsError(a("wand", "unlock", "Lilah", "all")));
        assertNull(WandCommand.argsError(a("wand", "unlock", "Lilah", "ALL")));
        for (Spell s : Spell.values()) {
            assertNull(WandCommand.argsError(a("wand", "unlock", "Lilah", s.id())), s.id());
            assertNull(WandCommand.argsError(a("wand", "unlock", "Lilah", s.id().toUpperCase())), s.id());
        }
        assertEquals(List.of("give", "unlock", "reset", "status"), WandCommand.VERBS);
    }

    @Test
    void theWrongWordsSayHow() {
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "give")), "no player");
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "give", "Lilah", "3")));
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "reset")));
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "status", "Lilah", "x")));
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "unlock", "Lilah")), "no spell");
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "unlock", "Lilah", "bloom", "x")));
        assertEquals(WandCommand.USAGE, WandCommand.argsError(a("wand", "take", "Lilah")));
        String unknown = WandCommand.argsError(a("wand", "unlock", "Lilah", "Abracadabra"));
        assertTrue(unknown.contains("abracadabra"), unknown);
        for (Spell s : Spell.values()) {
            assertTrue(unknown.contains(s.id()), "it lists the real spells: " + unknown);
        }
        for (String verb : WandCommand.VERBS) {
            assertTrue(WandCommand.USAGE.contains(verb), "the usage names " + verb);
        }
    }
}
