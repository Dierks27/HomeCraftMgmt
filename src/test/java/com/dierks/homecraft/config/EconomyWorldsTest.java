package com.dierks.homecraft.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The economy's worlds on a fresh server. A real one whose world is called "sandbox" got the shipped
 * {@code worlds.economy_enabled: [world]}: the economy ran nowhere and the farm refused every seed. A config.yml
 * written for the first time now names the server's real main world; an existing one is never changed, only warned
 * about.
 */
class EconomyWorldsTest {

    private static String shipped() throws Exception {
        try (InputStream in = EconomyWorldsTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> worlds(String text) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y.getStringList("worlds.economy_enabled");
    }

    @Test
    void theShippedFileNamesWorld() throws Exception {
        assertEquals(List.of("world"), worlds(shipped()), "what a fresh install got, whatever its world was called");
        assertEquals("world", EconomyWorlds.SHIPPED);
    }

    @Test
    void aFreshInstallGetsTheServersMainWorld() throws Exception {
        String before = shipped();
        String after = EconomyWorlds.firstRun(before, "sandbox");
        assertNotNull(after, "the shipped file has the line to change");
        assertEquals(List.of("sandbox"), worlds(after), "the economy (and the farm) run in the server's own world");
        // one line differs, and nothing else: every comment and setting of the shipped file is as it was
        List<String> a = Arrays.asList(before.split("\n", -1));
        List<String> b = Arrays.asList(after.split("\n", -1));
        assertEquals(a.size(), b.size());
        List<Integer> changed = new ArrayList<>();
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).equals(b.get(i))) {
                changed.add(i);
            }
        }
        assertEquals(1, changed.size(), "one line");
        assertEquals("  economy_enabled: [world]", a.get(changed.getFirst()).stripTrailing());
        assertEquals("  economy_enabled: [sandbox]", b.get(changed.getFirst()).stripTrailing());
        // every other setting reads the same
        YamlConfiguration y1 = new YamlConfiguration();
        y1.loadFromString(before);
        YamlConfiguration y2 = new YamlConfiguration();
        y2.loadFromString(after);
        for (String key : y1.getKeys(true)) {
            if (!key.equals("worlds.economy_enabled") && !y1.isConfigurationSection(key)) {
                assertEquals(String.valueOf(y1.get(key)), String.valueOf(y2.get(key)), key);
            }
        }
        assertEquals(y1.getKeys(true), y2.getKeys(true));
    }

    @Test
    void aServerWhoseWorldIsWorldChangesNothing() throws Exception {
        assertNull(EconomyWorlds.firstRun(shipped(), "world"), "already right: the file is not rewritten");
        assertNull(EconomyWorlds.firstRun(shipped(), null), "the main world isn't known: left alone");
        assertNull(EconomyWorlds.firstRun(shipped(), "  "));
        assertNull(EconomyWorlds.firstRun(null, "sandbox"));
    }

    @Test
    void aFileThatIsNotTheShippedOneIsLeftAlone() {
        // (the plugin only asks at all when it has just written config.yml itself; this is the second guard)
        assertNull(EconomyWorlds.firstRun("worlds:\n  economy_enabled: [survival, creative]\n", "sandbox"),
                "the owner's own list");
        assertNull(EconomyWorlds.firstRun("worlds:\n  economy_enabled:\n    - world\n", "sandbox"), "written another way");
        assertNull(EconomyWorlds.firstRun("worlds:\n  log_blocked_attempts: true\n", "sandbox"), "no such line");
        assertNull(EconomyWorlds.firstRun("a:\n  economy_enabled: [world]\nb:\n  economy_enabled: [world]\n", "sandbox"),
                "two such lines: not the shipped file");
        assertNull(EconomyWorlds.firstRun("worlds:\n  # economy_enabled: [world]\n", "sandbox"), "a comment");
        assertNull(EconomyWorlds.firstRun("worlds:\n  economy_enabled: [world] # mine\n", "sandbox"),
                "a line the owner has written on");
    }

    @Test
    void windowsLineEndsStay() throws Exception {
        String text = "worlds:\r\n  economy_enabled: [world]\r\n  log_blocked_attempts: true\r\n";
        String after = EconomyWorlds.firstRun(text, "sandbox");
        assertEquals("worlds:\r\n  economy_enabled: [sandbox]\r\n  log_blocked_attempts: true\r\n", after);
    }

    @Test
    void aWorldNameYamlWouldMisreadIsQuoted() throws Exception {
        for (String name : List.of("sandbox", "my world", "world_2", "survival-1", "true", "123", "héllo", "a,b", "a]b",
                "it's", "say \"hi\"", "back\\slash", "#1", "null", "No")) {
            String after = EconomyWorlds.firstRun("worlds:\n  economy_enabled: [world]\n", name);
            assertNotNull(after, name);
            assertEquals(List.of(name), worlds(after), "read back as the same name: " + after);
        }
        assertEquals("sandbox", EconomyWorlds.yaml("sandbox"));
        assertEquals("\"my world\"", EconomyWorlds.yaml("my world"));
        assertEquals("\"true\"", EconomyWorlds.yaml("true"));
    }

    @Test
    void anExistingConfigThatNamesNoWorldHereIsWarnedAbout() {
        // an install from before this fix: [world] is on disk and stays there; the log says what to write
        String warn = EconomyWorlds.unknownWarning(List.of("world"), List.of("sandbox", "sandbox_nether"));
        assertNotNull(warn);
        assertTrue(warn.contains("[world]"), warn);
        assertTrue(warn.contains("sandbox, sandbox_nether"), "the worlds the server does have: " + warn);
        assertTrue(warn.contains("worlds.economy_enabled: [sandbox]"), "the line to write: " + warn);
        assertTrue(warn.contains("/hcm reload"), warn);
        assertTrue(warn.contains("farm"), "what is not running because of it");
    }

    @Test
    void noWarningWhenTheEconomyRunsSomewhere() {
        assertNull(EconomyWorlds.unknownWarning(List.of("world"), List.of("world", "world_nether")));
        assertNull(EconomyWorlds.unknownWarning(List.of("World"), List.of("world")), "names as the economy compares them");
        assertNull(EconomyWorlds.unknownWarning(List.of("gone", "sandbox"), List.of("sandbox")), "one of them is here");
        assertNull(EconomyWorlds.unknownWarning(List.of(), List.of("sandbox")), "an empty list: the economy is everywhere");
        assertNull(EconomyWorlds.unknownWarning(null, List.of("sandbox")));
        assertNull(EconomyWorlds.unknownWarning(List.of("world"), List.of()), "the server's worlds are not known yet");
        assertFalse(EconomyWorlds.unknownWarning(List.of("world"), List.of("my world")).isEmpty());
        assertTrue(EconomyWorlds.unknownWarning(List.of("world"), List.of("my world"))
                .contains("worlds.economy_enabled: [\"my world\"]"), "quoted where YAML needs it");
    }

    @Test
    void thePluginOnlyRewritesAFileItHasJustWritten() throws Exception {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/dierks/homecraft/HomeCraftManagement.java"));
        int exists = src.indexOf("boolean firstRun = !configFile().exists();");
        int save = src.indexOf("saveDefaultConfig();", exists);
        int fix = src.indexOf("if (firstRun) {", save);
        int migrate = src.indexOf("if (migrateConfig()) {", fix);
        assertTrue(exists >= 0 && save > exists && fix > save && migrate > fix,
                "asked before the file is written, mended only when it was not there, before anything reads it");
        assertTrue(fix - save < 60, "right after the file is written");
    }
}
