package com.dierks.homecraft.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.63.0, {@code /hcm farm}'s words, checked before the farm is touched. */
class FarmCommandTest {

    private static String[] a(String... words) {
        return words;
    }

    @Test
    void give() {
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato")));
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seeds", "chili_pepper", "12")));
        assertNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "produce", "CORN", "64")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed")), "no crop");
        assertTrue(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "banana"))
                .contains("tomato, lettuce, corn, rice, strawberry, chili_pepper"), "names the crops");
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "cake", "tomato")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "0")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "lots")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "9999")));
        assertNotNull(FarmCommand.argsError("give", a("farm", "give", "Lilah", "seed", "tomato", "1", "x")));
        assertEquals("seed", FarmCommand.kind("SEEDS"));
        assertEquals("produce", FarmCommand.kind("crop"));
    }

    @Test
    void growAndStatus() {
        assertNull(FarmCommand.argsError("grow", a("farm", "grow")));
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "16")));
        assertNotNull(FarmCommand.argsError("grow", a("farm", "grow", "0")));
        assertNotNull(FarmCommand.argsError("grow", a("farm", "grow", "500")));
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "near")), "a word is a player's name now");
        assertNull(FarmCommand.argsError("status", a("farm", "status")));
        assertNotNull(FarmCommand.argsError("status", a("farm", "status", "x")));
        assertNotNull(FarmCommand.argsError("plant", a("farm", "plant")));
    }

    @Test
    void growWhereThePlayerStandsAsBefore() {
        FarmCommand.GrowTarget here = FarmCommand.growTarget(a("farm", "grow"));
        assertTrue(here.here());
        assertEquals(FarmCommand.DEFAULT_RADIUS, here.radius());
        FarmCommand.GrowTarget wide = FarmCommand.growTarget(a("farm", "grow", "16"));
        assertTrue(wide.here(), "one number is still the radius around whoever runs it");
        assertEquals(16.0, wide.radius());
        assertEquals(2.5, FarmCommand.growTarget(a("farm", "grow", "2.5")).radius());
    }

    @Test
    void growNearAPlayerForTheConsole() {
        // the console (and "execute as") was told "Only a player can grow the plants near them": it can name one now
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "Lilah")));
        FarmCommand.GrowTarget t = FarmCommand.growTarget(a("farm", "grow", "Lilah"));
        assertFalse(t.here());
        assertEquals("Lilah", t.player());
        assertNull(t.world());
        assertEquals(FarmCommand.DEFAULT_RADIUS, t.radius());
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "Lilah", "4")));
        t = FarmCommand.growTarget(a("farm", "grow", "Lilah", "4"));
        assertEquals("Lilah", t.player());
        assertEquals(4.0, t.radius());
        // a player whose name is a number: the two-word form says it is a name
        t = FarmCommand.growTarget(a("farm", "grow", "12345", "8"));
        assertEquals("12345", t.player());
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "Lilah", "far")).contains("radius"));
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "Lilah", "0")).contains("1 to"));
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "Lilah", "500")).contains("1 to"));
    }

    @Test
    void growAroundAPlaceForTheConsole() {
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10", "64", "-20")));
        FarmCommand.GrowTarget t = FarmCommand.growTarget(a("farm", "grow", "sandbox", "10", "64", "-20"));
        assertFalse(t.here());
        assertNull(t.player());
        assertEquals("sandbox", t.world());
        assertEquals(10.0, t.x());
        assertEquals(64.0, t.y());
        assertEquals(-20.0, t.z());
        assertEquals(FarmCommand.DEFAULT_RADIUS, t.radius());
        assertNull(FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10.5", "64", "-20.5", "3")));
        t = FarmCommand.growTarget(a("farm", "grow", "sandbox", "10.5", "64", "-20.5", "3"));
        assertEquals(10.5, t.x());
        assertEquals(-20.5, t.z());
        assertEquals(3.0, t.radius());
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10", "up", "-20")).contains("x y z"));
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10", "64", "-20", "0")).contains("1 to"));
        assertTrue(FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10", "64", "-20", "wide"))
                .contains("radius"));
        // neither a player and a radius nor a place: the usage, with all three forms
        String usage = FarmCommand.argsError("grow", a("farm", "grow", "sandbox", "10", "64"));
        assertEquals(FarmCommand.GROW_USAGE, usage);
        assertTrue(usage.contains("grow [radius]") && usage.contains("grow <player> [radius]")
                && usage.contains("grow <world> <x> <y> <z> [radius]"));
        assertEquals(FarmCommand.GROW_USAGE, FarmCommand.argsError("grow",
                a("farm", "grow", "sandbox", "10", "64", "-20", "3", "more")));
        assertTrue(FarmCommand.USAGE.contains("grow <player> [radius]") && FarmCommand.USAGE.contains("grow <world>"));
        assertTrue(FarmCommand.GROW_WHERE.contains("<player>") && FarmCommand.GROW_WHERE.contains("<world> <x> <y> <z>"),
                "what the console is told when it names nothing");
    }

    @Test
    void theConsoleIsNotTurnedAwayAnyMore() throws Exception {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/dierks/homecraft/command/FarmCommand.java"));
        assertFalse(src.contains("Only a player can grow"), "the answer the console got, whatever it typed");
        // (Paper hands a plugin's command the console itself under "execute as <player> run ...", so that form is
        // answered with GROW_WHERE too: the console names the player, "hcm farm grow <player>")
        assertTrue(src.contains("sender.sendMessage(Text.of(\"&c\" + GROW_WHERE));"));
    }
}
