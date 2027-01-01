package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.FluteArt.Said;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the flute says over the hot bar: a picture from the pack between the words, or plain signs without the pack. */
class UnicornFlutesTest {

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    @Test
    void thePictureStandsBetweenTheWordsInItsOwnFont() {
        Component c = UnicornFlutes.line(Said.AT_HOME, "Your unicorn is at home!", "Play your flute there.", true);
        assertEquals("Your unicorn is at home! " + Said.AT_HOME.text() + "Play your flute there.", plain(c));
        assertTrue(c.children().stream().anyMatch(p -> plain(p).equals(Said.AT_HOME.text())
                && Key.key("hcm:pictures").equals(p.font())));
    }

    @Test
    void withoutThePackThereAreSignsAndNoEmptyBoxes() {
        for (Said s : Said.values()) {
            String line = plain(UnicornFlutes.line(s, "One,", "two.", false));
            assertTrue(line.endsWith("One, two.") && line.length() > "One, two.".length(), line);
            assertTrue(line.chars().noneMatch(ch -> ch >= 0xE000 && ch <= 0xF8FF), "a letter only the pack has: " + line);
        }
    }

    /** In a round of Hide and Seek the count stays to be read: the picture stands over it, a few words behind it. */
    @Test
    void inARoundItStandsOnTheRoundsOwnLine() {
        assertEquals("Hide! 12 " + Said.WAITS.text() + " First we play!",
                plain(UnicornFlutes.over("&aHide! &f12", "First we play!", true)));
        assertEquals("First " + Said.WAITS.text() + "we play!", plain(UnicornFlutes.over("", "First we play!", true)),
                "whoever counts has no line: over the middle of the words");
        assertTrue(plain(UnicornFlutes.over("&aHide! &f12", "First we play!", false)).endsWith(" Hide! 12 First we play!"));
    }

    /** What is told only once waits for the end of a round; an answer or a hint from before it is an old story then. */
    @Test
    void onlyNewsOfTheFluteOutlastsARound() {
        assertEquals(List.of(Said.FLUTE, Said.BAG_FULL),
                Arrays.stream(Said.values()).filter(UnicornFlutes::ofTheFlute).toList());
    }
}
