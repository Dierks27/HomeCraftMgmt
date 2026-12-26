package com.dierks.homecraft.people;

import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcSkin;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegularsTest {

    @Test
    void fiveOfTheSixArePeopleOfOursAndPipIsNot() {
        for (CpuPlayer npc : CpuRoster.ALL) {
            Person who = Regulars.of(npc, npc.skin());
            if (npc.key().equals("pip")) {
                assertNull(who, "Pip stays Pip");
                continue;
            }
            assertNotNull(who, npc.key());
            assertEquals(npc.key(), who.id());
            assertTrue(People.ALL.contains(who));
            assertEquals(((NpcSkin.BuiltIn) npc.skin()).slim(), who.slim(), npc.key() + ": the arms they always had");
            assertTrue(who.head(), "hair");
            assertFalse(who.body(), "they sit, fly and sneak: nothing rides on them");
            assertFalse(who.hand(), "what they hold in a game stays in their hand");
            assertFalse(who.chest().startsWith("dress_"), "nobody running a race takes a skirt's small steps");
        }
        assertEquals(CpuRoster.ALL.size() - 1, Regulars.ALL.size());
    }

    /** "An owner who chose a skin for one keeps it": a person of ours would hide it. */
    @Test
    void theOwnersChoiceOfASkinIsKept() {
        for (CpuPlayer npc : CpuRoster.ALL) {
            assertNull(Regulars.of(npc, new NpcSkin.Account("Somebody")), npc.key());
            NpcSkin.BuiltIn own = (NpcSkin.BuiltIn) npc.skin();
            assertNull(Regulars.of(npc, new NpcSkin.BuiltIn(own.name(), !own.slim())), npc.key());
            assertNull(Regulars.of(npc, null));
        }
        assertNull(Regulars.of(null, new NpcSkin.BuiltIn("kai", false)));
    }
}
