package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The packet JourneyMap reads, byte by byte as its own 6.0.12 writes it, and the words that must never be in one. */
class JourneyMapsTest {

    @Test
    void thePacketIsJourneyMapsOwn() {
        assertArrayEquals(new byte[]{42, 0, 2, '{', '}', 0, 0}, JourneyMaps.bytes("{}", false));
        assertArrayEquals(new byte[]{42, 0, 2, '{', '}', 1, 1}, JourneyMaps.bytes("{}", true), "with its own plugin here");
        byte[] text = JourneyMaps.OFF.getBytes(StandardCharsets.UTF_8);
        assertTrue(text.length > 255 && text.length < 16384, "a length of two bytes: " + text.length);
        byte[] b = JourneyMaps.bytes(JourneyMaps.OFF, false);
        assertEquals(text.length, (b[2] & 0x7F) | (b[3] & 0x7F) << 7);
        assertTrue(b[2] < 0 && b[3] > 0, "the first says there is another");
        assertArrayEquals(text, Arrays.copyOfRange(b, 4, 4 + text.length));
        assertArrayEquals(new byte[]{0, 0}, Arrays.copyOfRange(b, 4 + text.length, b.length));
    }

    @Test
    void everyValueIsAWordInQuotesAndNothingOfThePlayersIsLost() {
        for (Veil.Maps how : new Veil.Maps[]{null, Veil.Maps.NO_PLAYERS, Veil.Maps.OFF}) {
            String json = JourneyMaps.json(how);
            assertTrue(json.matches("\\{(\"\\w+\":\"\\w+\",)*\"\\w+\":\"\\w+\"}"), json);
            assertFalse(json.contains("allowDeathPoints"), "false would delete them");
            assertFalse(json.contains("\"journeymapEnabled\":\"false\""), "the whole mod would stop, and say so");
        }
        assertTrue(JourneyMaps.OFF.contains("\"minimapEnabled\":\"false\"")
                && JourneyMaps.OFF.contains("\"playerRadarEnabled\":\"false\""));
        assertFalse(JourneyMaps.NO_PLAYERS.contains("minimap"), "their own map stays");
        assertFalse(JourneyMaps.ON.contains("Radar\":\"false") || JourneyMaps.ON.contains("minimap"), JourneyMaps.ON);
    }
}
