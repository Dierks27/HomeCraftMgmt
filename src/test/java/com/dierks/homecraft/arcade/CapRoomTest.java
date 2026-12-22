package com.dierks.homecraft.arcade;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A hat and a girl who is dressed up: the Wardrobe's crown on her head is a sheet of paper, so with a full bag a cap
 * still goes on, exactly as on a bare head ({@code DressRules.free}, pinned in {@code DressRulesTest}). The hand-over
 * knew that, but the room checks before it asked only "is anything there?" and refused her "Make room in your bag
 * first", and left the Pilgrim Hat owed. An item can't be made without a server, so this reads the source: whoever
 * asks whether a head is bare asks {@code DressItems.free}.
 */
class CapRoomTest {

    private static final Path MAIN = Path.of("src/main/java/com/dierks/homecraft");

    /** "Is anything on the head?" asked of the item itself, which takes a paper crown for a helmet. */
    private static final Pattern RAW = Pattern.compile(
            "\\b(helmet|head|old|hat)\\.getType\\(\\)\\.isAir\\(\\)|getHelmet\\(\\)\\s*(==|!=)\\s*null"
                    + "|getHelmet\\(\\)\\.getType\\(\\)\\.isAir\\(\\)");

    @Test
    void nothingInTheArcadeTakesACrownForAHelmet() throws IOException {
        List<String> raw = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN.resolve("arcade"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                String name = f.getFileName().toString();
                if (RAW.matcher(Files.readString(f)).find()) {
                    raw.add(name);
                }
            }
        }
        assertEquals(List.of(), raw, "ask DressItems.free(helmet) instead");
    }

    @Test
    void everyRoomCheckForACapAsksTheSameQuestionAsTheHandOver() throws IOException {
        String prizes = Files.readString(MAIN.resolve("arcade/PrizeService.java"));
        assertTrue(body(prizes, "boolean capRoom(Player player)").contains("DressItems.free(inv.getHelmet())"),
                "buying one, and an admin giving one");
        assertTrue(body(prizes, "GiftFacts giftFacts(").contains("DressItems.free(helmet)"), "a present, and its picker");
        assertTrue(body(prizes, "CapPlacement wearOrGive(").contains("DressItems.free(old)"), "the hand-over");
        assertTrue(body(Files.readString(MAIN.resolve("arcade/candy/PilgrimHat.java")), "boolean hasRoom(Player p)")
                .contains("PrizeService.capRoom(p)"), "the Pilgrim Hat");
        assertTrue(body(Files.readString(MAIN.resolve("arcade/PrizeItemListener.java")), "static void wear(")
                .contains("DressItems.free(old)"), "a hat put on by hand: the crown never goes into the bag");
    }

    /** The method whose declaration holds {@code signature}, to its closing brace. */
    private static String body(String source, String signature) {
        int at = source.indexOf(signature);
        assertTrue(at >= 0, signature);
        int end = source.indexOf("\n    }", at);
        assertTrue(end > at, signature);
        return source.substring(at, end);
    }
}
