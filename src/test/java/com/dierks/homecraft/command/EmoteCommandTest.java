package com.dierks.homecraft.command;

import com.dierks.homecraft.emote.Emote;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmoteCommandTest {

    @Test
    void theWordsAreChecked() {
        assertNull(EmoteCommand.argsError(new String[]{"emote"}));
        assertNull(EmoteCommand.argsError(new String[]{"emote", "STATUS"}));
        for (Emote e : Emote.all()) {
            assertNull(EmoteCommand.argsError(new String[]{"emote", e.id()}), e.id());
            assertTrue(EmoteCommand.usage().contains(e.id()));
        }
        for (String no : new String[]{"emote peekaboo", "emote flex me", "emote catch"}) {
            assertNotNull(EmoteCommand.argsError(no.split(" ")), no);
        }
    }
}
