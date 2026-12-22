package com.dierks.homecraft.command;

import com.dierks.homecraft.arcade.christmas.ChristmasService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void aResetSaysTheTreatLeftForSantaStays() {
        String line = ChristmasCommand.resetLine("Lilah", 5);
        assertTrue(line.contains("Lilah's present, candy canes, elf, reindeer and Santa's thank-you are reset"), line);
        assertTrue(line.contains("(5 marks)"), line);
        assertTrue(line.contains("The treat they left for Santa stays"), "0.66.0: never the real treat: " + line);
        assertTrue(ChristmasCommand.resetLine("Lilah", 1).contains("(1 mark)"));
    }

    @Test
    void callingSantaSaysWhatIsATryOutAndTheWayBack() {
        String early = ChristmasCommand.santaNowLine(true);
        assertTrue(early.contains("his candy canes are marked as a test"), early);
        assertTrue(early.contains("the presents, the Elf, the reindeer and the plate carry on for real"), early);
        String visit = ChristmasCommand.santaNowLine(false);
        assertFalse(visit.contains("try-out"), "during his own visit nothing is a try-out: " + visit);
        for (String line : List.of(early, visit)) { // left on, it becomes a try-out when his visit ends
            assertTrue(line.contains("/hcm christmas santa auto"), line);
        }
    }

    @Test
    void statusSaysWhatIsMarkedWhere() {
        assertEquals("&7Marked under &f2026", ChristmasCommand.markedLine("2026", false, "2026"));
        assertEquals("&7Marked under &ftest &e(a try-out: no tokens)", ChristmasCommand.markedLine("test", true, "test"),
                "a preview: everything");
        String called = ChristmasCommand.markedLine("test", true, "2026");
        assertTrue(called.endsWith("the presents, the Elf, the reindeer and the plate under &f2026"), called);
    }

    @Test
    void whatAnAdminIsToldWhenGivingAPresent() {
        assertEquals("&aLilah opened their present.", ChristmasCommand.presentLine("Lilah",
                ChristmasService.Open.OPENED));
        assertTrue(ChristmasCommand.presentLine("Lilah", ChristmasService.Open.ALREADY).contains("reset Lilah"));
        assertTrue(ChristmasCommand.presentLine("Lilah", ChristmasService.Open.NO_ROOM).contains("no room"));
    }
}
