package com.dierks.homecraft.pack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The castle's sounds are in the pack, each under the name it is played by. */
class CastleSoundTest {

    @Test
    void eachHasItsRecording() {
        Map<String, byte[]> files = CastleSound.files(Set.of());
        JsonObject list = JsonParser.parseString(new String(files.get(CastleSound.LIST), StandardCharsets.UTF_8)).getAsJsonObject();
        for (String sound : Set.of(CastleSound.APPLAUSE, CastleSound.CLAPS)) {
            String name = sound.substring(sound.indexOf(':') + 1);
            assertEquals(sound, list.getAsJsonObject(name).getAsJsonArray("sounds").get(0).getAsString());
            byte[] ogg = files.get(CastleSound.path(name));
            assertEquals("OggS", new String(ogg, 0, 4, StandardCharsets.US_ASCII));
            assertEquals(1, ogg[27 + (ogg[26] & 255) + 11], name + " has one channel");
            assertTrue(ogg.length < 100_000, name);
        }
        assertEquals(3, files.size());
        assertFalse(CastleSound.files(Set.of(CastleSound.path("claps"))).containsKey(CastleSound.path("claps")), "the owner's own wins");
    }
}
