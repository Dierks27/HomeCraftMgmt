package com.dierks.homecraft;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Christmas's copy (0.62.0) is kid-safe, as the Games' and the Clubhouse's are: no betting, pressure or near-miss words
 * in its service, items, rules and command ({@code games/clubhouse} has its own two scans), and no emoji anywhere in its
 * files.
 */
class ChristmasCopyTest {

    private static final Pattern[] BANNED = {
            word("bet"), Pattern.compile("(?i)wager"), Pattern.compile("(?i)gambl"), Pattern.compile("(?i)casino"),
            word("house"), Pattern.compile("(?i)\\bso\\s+close\\b"), word("almost"), word("lucky"), word("hot"),
            word("due"), Pattern.compile("(?i)\\bbig\\s+win"), Pattern.compile("(?i)jackpot"), word("sink"),
    };

    private static Pattern word(String w) {
        return Pattern.compile("(?i)\\b" + w + "\\b");
    }

    private static List<Path> files() {
        Path base = PlayerCopyTest.BASE;
        return List.of(base.resolve("arcade/christmas"), base.resolve("command/ChristmasCommand.java"),
                base.resolve("games/clubhouse/ChristmasDecor.java"), base.resolve("games/clubhouse/ClubChristmas.java"),
                base.resolve("games/clubhouse/ClubSanta.java"), base.resolve("pack/CandyCaneArt.java"),
                base.resolve("games/clubhouse/ClubFun.java"), base.resolve("games/clubhouse/ClubElf.java"),
                base.resolve("games/clubhouse/ChristmasFunDecor.java")); // 0.66.0
    }

    @Test
    void everyLineIsKidSafe() throws IOException {
        List<String> offences = new ArrayList<>();
        for (Path p : files()) {
            assertTrue(Files.exists(p), "expected to scan " + p.toAbsolutePath());
            offences.addAll(PlayerCopyTest.offences(p, BANNED));
        }
        assertTrue(offences.isEmpty(), "kid-safe Christmas copy:\n" + String.join("\n", offences));
    }

    @Test
    void noEmoji() throws IOException {
        List<String> offences = new ArrayList<>();
        for (Path root : files()) {
            List<Path> all = new ArrayList<>();
            if (Files.isDirectory(root)) {
                try (var s = Files.walk(root)) {
                    s.filter(f -> f.toString().endsWith(".java")).forEach(all::add);
                }
            } else {
                all.add(root);
            }
            for (Path f : all) {
                Files.readString(f).codePoints().filter(cp -> cp > 0xFFFF || (cp >= 0x2600 && cp <= 0x27BF)
                        || cp == 0xFE0F).forEach(cp -> offences.add(f.getFileName() + ": U+" + Integer.toHexString(cp)));
            }
        }
        assertTrue(offences.isEmpty(), String.join("\n", offences));
    }
}
