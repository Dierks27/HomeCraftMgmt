package com.dierks.homecraft.command;

import com.dierks.homecraft.games.castle.Castle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /hcm castle rules}: its words, its Tab, and that players are told of it. */
class CastleCommandTest {

    @Test
    void theWordsAreRulesAndAChapter() {
        assertNull(CastleCommand.argsError(new String[]{"castle"}), "the same book");
        assertNull(CastleCommand.argsError(new String[]{"castle", "rules"}));
        for (String c : Castle.chapters()) {
            assertNull(CastleCommand.argsError(new String[]{"castle", "RULES", c.toUpperCase(java.util.Locale.ROOT)}), c);
        }
        assertTrue(Castle.chapters().containsAll(List.of("dance", "tea", "crown")));
        for (String[] bad : new String[][]{{"castle", "status"}, {"castle", "rules", "jewels"}, {"castle", "rules", "tea", "now"}}) {
            assertNotNull(CastleCommand.argsError(bad), String.join(" ", bad));
        }
    }

    @Test
    void tabOffersThem() {
        assertEquals(List.of("rules"), CastleCommand.complete(new String[]{"castle", ""}));
        assertEquals(List.of("tea"), CastleCommand.complete(new String[]{"castle", "rules", "T"}));
        assertEquals(Castle.chapters(), CastleCommand.complete(new String[]{"castle", "rules", ""}));
        assertEquals(List.of(), CastleCommand.complete(new String[]{"castle", "x", ""}));
    }

    @Test
    void itIsInTheHelpAndInTheGuide() throws Exception {
        String usage = YamlConfiguration.loadConfiguration(Path.of("src/main/resources/plugin.yml").toFile())
                .getString("commands.hcm.usage");
        assertTrue(usage != null && usage.contains("/hcm castle rules"));
        assertTrue(CastleCommand.HELP.contains("/hcm castle rules"));
        assertTrue(Files.readString(Path.of("docs/games-guide.md"), StandardCharsets.UTF_8).contains("`/hcm castle rules`"));
    }
}
