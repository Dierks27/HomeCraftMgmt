package com.dierks.homecraft.command;

import com.dierks.homecraft.arcade.christmas.ChristmasService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /hcm christmas} (0.62.0): its words, who may use them, and what it says (in {@code /hcm turkey}'s style). */
class ChristmasCommandTest {

    @Test
    void theWordsAndWhoMayUseThem() {
        assertEquals("", ChristmasCommand.verb(new String[]{"christmas"}));
        assertEquals("status", ChristmasCommand.verb(new String[]{"christmas", "STATUS"}));
        assertEquals("preview", ChristmasCommand.verb(new String[]{"christmas", "preview", "12-25"}));
        assertEquals("santa", ChristmasCommand.verb(new String[]{"christmas", "santa", "now"}));
        assertNull(ChristmasCommand.verb(new String[]{"christmas", "presents"}));
        assertEquals(List.of("status", "preview", "present", "reset", "santa", "elf", "reindeer"),
                ChristmasCommand.VERBS);
        assertEquals("elf", ChristmasCommand.verb(new String[]{"christmas", "elf", "where"}), "0.66.0");
        assertEquals("reindeer", ChristmasCommand.verb(new String[]{"christmas", "Reindeer", "reset", "Lilah"}));
        assertEquals("hcm.arcade.use", ChristmasCommand.permission(""), "your own line");
        for (String v : ChristmasCommand.VERBS) {
            assertEquals("hcm.admin", ChristmasCommand.permission(v), "no new permission nodes: " + v);
        }
    }

    @Test
    void whatAPlayerIsTold() {
        assertEquals(List.of("&c&lMerry Christmas! &fYour present is under the Clubhouse tree. Tap it to open it!"),
                ChristmasCommand.mineLines(true, true, false, false, false, 0, 3));
        assertEquals(List.of("&fYou opened your Christmas present. &7Merry Christmas!"),
                ChristmasCommand.mineLines(true, false, true, false, false, 0, 3));
        assertEquals(List.of("&7Presents come on Christmas morning, under the Clubhouse tree.",
                "&fSanta is at the Clubhouse! &7Tap him for a candy cane."),
                ChristmasCommand.mineLines(false, false, false, true, false, 0, 3));
        assertTrue(ChristmasCommand.mineLines(false, false, false, true, true, 1, 3).get(1).contains("&f2"),
                "two more today");
        assertTrue(ChristmasCommand.mineLines(false, false, false, true, true, 3, 3).get(1).contains("all"));
    }

    @Test
    void whatAnAdminIsToldWhenGivingAPresent() {
        assertEquals("&aLilah opened their present.", ChristmasCommand.presentLine("Lilah",
                ChristmasService.Open.OPENED));
        assertTrue(ChristmasCommand.presentLine("Lilah", ChristmasService.Open.ALREADY).contains("reset Lilah"));
        assertTrue(ChristmasCommand.presentLine("Lilah", ChristmasService.Open.NO_ROOM).contains("no room"));
    }
}
