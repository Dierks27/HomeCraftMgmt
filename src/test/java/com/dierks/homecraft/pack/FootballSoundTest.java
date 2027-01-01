package com.dierks.homecraft.pack;

import com.dierks.homecraft.football.sound.Clip;
import com.dierks.homecraft.football.sound.Clips;
import com.dierks.homecraft.football.sound.Noise;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The big screen's sounds in the pack: each has its recording, each recording its sound, and all of them the game can play. */
class FootballSoundTest {

    private static final Map<String, byte[]> FILES = FootballSound.files(Set.of());
    private static final String DIR = "assets/hcm/sounds/football/";

    @Test
    void theListNamesEveryRecordingOnceAndNothingElse() {
        JsonObject list = JsonParser.parseString(new String(FILES.get(FootballSound.LIST), StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> named = new HashSet<>();
        for (Map.Entry<String, JsonElement> e : list.entrySet()) {
            assertTrue(e.getKey().startsWith("football."), e.getKey());
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                JsonObject o = s.getAsJsonObject();
                assertEquals(64, o.get("attenuation_distance").getAsInt());
                assertFalse(o.get("stream").getAsBoolean(), "a streamed one can't sound twice at once");
                assertTrue(named.add("assets/hcm/sounds/" + o.get("name").getAsString().substring(4) + ".ogg"));
            }
        }
        named.add(FootballSound.LIST);
        assertEquals(FILES.keySet(), named);
        for (Noise.What w : Noise.What.values()) {
            assertEquals(w.takes, list.getAsJsonObject("football." + w.name).getAsJsonArray("sounds").size(), w.name);
        }
        assertEquals(FootballSound.WHISTLES, list.getAsJsonObject("football.hank_whistle").getAsJsonArray("sounds").size());
        for (Clip c : Clips.all()) {
            assertTrue(list.has("football.hank." + c.id()), c.id() + " was never recorded");
        }
    }

    /** In the jar there is no recording nobody ever plays. */
    @Test
    void noRecordingIsLeftOver() throws IOException, URISyntaxException {
        Path dir = Path.of(FootballSoundTest.class.getResource("/sound/football/hank.json").toURI()).getParent();
        try (Stream<Path> all = Files.walk(dir)) {
            Set<String> there = all.filter(p -> p.toString().endsWith(".ogg")).map(p -> DIR + dir.relativize(p).toString().replace('\\', '/')).collect(Collectors.toSet());
            Set<String> ours = new HashSet<>(FILES.keySet());
            ours.remove(FootballSound.LIST);
            assertEquals(ours, there);
        }
    }

    @Test
    void theyAreOggVorbisWithOneChannelAndNotTooBig() {
        long bytes = 0;
        for (Map.Entry<String, byte[]> f : FILES.entrySet()) {
            assertTrue(f.getKey().matches("[a-z0-9_./]+"), f.getKey());
            bytes += f.getValue().length;
            if (!f.getKey().endsWith(".ogg")) {
                continue;
            }
            byte[] b = f.getValue();
            assertEquals("OggS", new String(b, 0, 4, StandardCharsets.US_ASCII), f.getKey());
            int at = 27 + (b[26] & 255); // the first packet: 1 "vorbis", version, channels, rate
            assertEquals("\u0001vorbis", new String(b, at, 7, StandardCharsets.US_ASCII), f.getKey());
            assertEquals(1, b[at + 11], f.getKey() + ": two channels sound from everywhere at once");
        }
        assertTrue(bytes < 4 << 20, bytes + " bytes in the pack");
    }

    /** What the file says is how long it is: the caption and the crowd go by it. */
    @Test
    void theLinesAreAsLongAsTheyAreSaidToBe() {
        assertTrue(Clips.written().size() > 100, "lines " + Clips.written().size());
        assertEquals(Clips.written(), Clips.all(), "a line without its recording is never said");
        assertEquals(Clips.written().size(), Clips.written().stream().map(Clip::id).distinct().count());
        for (Clip c : Clips.all()) {
            assertEquals(c.seconds(), seconds(FILES.get(DIR + "hank/" + c.id() + ".ogg")), 0.12, c.id());
            assertTrue(c.seconds() < 6.7 && c.words().length() < 100, c.id());
            assertTrue(c.kind() == Clip.Kind.TEAM ? c.words().startsWith("Touchdown, ") : c.id().startsWith(c.kind().name().toLowerCase()), c.id());
        }
        for (Noise.What w : Noise.What.values()) {
            for (int i = 1; i <= w.takes; i++) {
                assertTrue(seconds(FILES.get(DIR + w.name + "_" + i + ".ogg")) <= w.seconds + 0.1, w.name);
            }
        }
        for (String team : List.of("cin", "ind", "wsh", "lar", "jax", "sf")) {
            assertTrue(Clips.written().stream().anyMatch(c -> c.id().equals("td_" + team)));
        }
    }

    /** The last page tells how many samples there were. */
    private static double seconds(byte[] ogg) {
        int last = 0;
        for (int i = 0; i < ogg.length - 14; i++) {
            if (ogg[i] == 'O' && ogg[i + 1] == 'g' && ogg[i + 2] == 'g' && ogg[i + 3] == 'S') {
                last = i;
            }
        }
        return number(ogg, last + 6) / (double) number(ogg, 27 + (ogg[26] & 255) + 12);
    }

    private static long number(byte[] b, int at) {
        return b[at] & 255 | (b[at + 1] & 255) << 8 | (b[at + 2] & 255) << 16 | (long) (b[at + 3] & 255) << 24;
    }

    @Test
    void itIsInThePackAndTheOwnersOwnStandsInForOurs() {
        Map<String, byte[]> all = PackModels.files(Set.of(), Set.of());
        assertTrue(all.keySet().containsAll(FILES.keySet()));
        String roar = FootballSound.path("roar_1");
        assertEquals(Set.of(roar), FootballSound.repaintedBy(List.of("my-pack/" + roar, "assets/hcm/sounds/other/x.ogg")));
        assertFalse(PackModels.files(Set.of(), Set.of(roar)).containsKey(roar));
        assertEquals(Set.of(roar), FootballSound.leftOut(Set.of(roar, "card_ace_spades")));
        assertArrayEquals(all.get(FootballSound.LIST), PackModels.files(Set.of(), Set.of(roar)).get(FootballSound.LIST), "its name stays on the list");
    }
}
