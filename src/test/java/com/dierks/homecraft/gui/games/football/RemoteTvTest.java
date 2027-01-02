package com.dierks.homecraft.gui.games.football;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** No button of the remote lies under another: the way to the stadium once lay under "Close", and nobody could see it. */
class RemoteTvTest {

    private static final Pattern WIDE = Pattern.compile("\\b(wide|helmet|attempt|button|hank|spoilers|pause|volume)\\((\\w+)(?:, (\\w+))?(?:, (\\d+))?");

    @Test
    void everyButtonHasItsOwnPlace() throws IOException {
        Map<Integer, String> taken = new TreeMap<>(Map.of(com.dierks.homecraft.gui.MenuStyle.EXIT, "close", RemoteScreen.POWER, "power"));
        String s = Files.readString(Path.of("src/main/java/com/dierks/homecraft/gui/games/football/RemoteTv.java"));
        s = s.substring(s.indexOf("helmet(9"), s.indexOf("private void hank("));
        s = s.replace("button(TRIP", "button(" + RemoteTv.TRIP).replace("button(FIELD", "button(" + RemoteTv.FIELD);
        Matcher m = WIDE.matcher(s);
        int found = 0;
        while (m.find()) {
            if (!m.group(2).matches("\\d+")) {
                continue;
            }
            found++;
            int at = Integer.parseInt(m.group(2));
            int cols = switch (m.group(1)) {
                case "attempt", "wide" -> Integer.parseInt(m.group(3));
                case "spoilers", "helmet" -> 3;
                default -> 1;
            };
            int rows = m.group(1).equals("wide") ? Integer.parseInt(m.group(4)) : m.group(1).equals("helmet") ? 2 : 1;
            for (int i = 0; i < cols * rows; i++) {
                int slot = at + i / cols * 9 + i % cols;
                assertNull(taken.put(slot, m.group()), m.group() + " lies on another one in " + slot);
            }
        }
        assertTrue(found >= 15, "only " + found + " buttons found");
        assertEquals(1, Math.abs(RemoteTv.TRIP - com.dierks.homecraft.gui.MenuStyle.EXIT));
    }
}
