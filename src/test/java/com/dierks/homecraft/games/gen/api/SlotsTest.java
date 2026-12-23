package com.dierks.homecraft.games.gen.api;

import com.dierks.homecraft.games.TokenBalance;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The slots, fixed in code (GEN-SPEC §1.1, §2.2, §2.3; the droppers of EVENTS-DROPPER-SPEC §B.1.2): the nine ids in order with the shipped
 * tiers, mixes and tokens; the half sizes and default halves exactly as the spec's table has
 * them, on chunk lines and every pair at least 32 blocks apart; the reserved play ids; and which
 * difficulty words a slot accepts.
 */
class SlotsTest {

    @Test
    void theSlotsAreTheSpecsNineInOrder() {
        assertEquals(List.of("fresh_parkour_easy", "fresh_parkour", "fresh_parkour_hard", "fresh_rings",
                "fresh_golf", "fresh_tiny_golf", "fresh_boat", "fresh_dropper_easy", "fresh_dropper"), Slots.ids(),
                "the slots in display and config order (the two droppers of EVENTS-DROPPER-SPEC §B.1.2 last)");
        assertEquals(List.of("easy", "medium", "hard", "easy", "EEEMMMMHH", "EEE", "medium", "EEE", "EEMHX"),
                Slots.ALL.stream().map(Slots.Def::tierOrMix).toList(),
                "their shipped tiers and mixes (the Dropper's level 5 is the Long Drop, X)");
        assertEquals(List.of(TokenBalance.FRESH_PARKOUR_EASY_DAILY, TokenBalance.FRESH_PARKOUR_DAILY,
                TokenBalance.FRESH_PARKOUR_HARD_DAILY, TokenBalance.FRESH_RINGS_DAILY, TokenBalance.FRESH_GOLF_DAILY,
                TokenBalance.FRESH_TINY_GOLF_DAILY, TokenBalance.FRESH_BOAT_DAILY, TokenBalance.FRESH_DROPPER_EASY_DAILY,
                TokenBalance.FRESH_DROPPER_DAILY), Slots.ALL.stream().map(Slots.Def::dailyClear).toList(),
                "their shipped first-finish tokens at a daily cadence: the token balance's, in slot order");
        assertEquals(List.of(TokenBalance.FRESH_PARKOUR_EASY_WEEKLY, TokenBalance.FRESH_PARKOUR_WEEKLY,
                TokenBalance.FRESH_PARKOUR_HARD_WEEKLY, TokenBalance.FRESH_RINGS_WEEKLY, TokenBalance.FRESH_GOLF_WEEKLY,
                TokenBalance.FRESH_TINY_GOLF_WEEKLY, TokenBalance.FRESH_BOAT_WEEKLY, TokenBalance.FRESH_DROPPER_EASY_WEEKLY,
                TokenBalance.FRESH_DROPPER_WEEKLY), Slots.ALL.stream().map(Slots.Def::weeklyClear).toList(),
                "and at a weekly one");
        assertEquals(List.of(true, true, true, true, true, true, false, true, true),
                Slots.ALL.stream().map(Slots.Def::enabled).toList(),
                "every slot ships on but the ice boat (the droppers too: they run only while Fresh Courses is on)");
        assertEquals(List.of("Easy Parkour", "Parkour", "Hard Parkour", "Sky Rings", "Golf of the Week", "Tiny Golf",
                "Ice Boat", "Easy Dropper", "Dropper"), Slots.ALL.stream().map(Slots.Def::name).toList(),
                "the names players see (weekly)");
        assertEquals("fresh_courses", Slots.DAILY, "the game's id and screen");
        assertEquals("fresh_parkour_tiers", Slots.DAILY_PARKOUR, "the level picker, not the middle course");
        assertEquals(List.of("trials", "trials", "trials", "trials", "golf", "golf", "trials", "trials", "trials"),
                Slots.ALL.stream().map(Slots.Def::game).toList(), "the game each row belongs to");
        assertEquals(List.of("parkour", "parkour", "parkour", "elytra", "golf", "golf", "boat", "dropper", "dropper"),
                Slots.ALL.stream().map(Slots.Def::kind).toList(), "each row's kind");
        assertEquals(List.of(0, 0, 0, 0, 9, 3, 0, 5, 5), Slots.ALL.stream().map(Slots.Def::plots).toList(),
                "golf holds nine or three holes, a dropper five levels");
    }

    @Test
    void theDefaultHalvesAreTheSpecsTable() {
        // v4's merged table: Golf of the Week 128 x 16 x 224 at x 8768, the Mountain Run v2 480 x 176 x 640 north;
        // Sky Rings v3's 512 x 176 x 512 in place; the Long Drop's 144-tall Dropper in place
        record Row(String id, int ax, int bx, int z1, int z2, int y1, int y2) {
        }
        List<Row> table = List.of(
                new Row("fresh_parkour_easy", 6080, 6720, 6592, 6655, 160, 207),
                new Row("fresh_parkour", 6080, 6720, 7232, 7295, 160, 207),
                new Row("fresh_parkour_hard", 6080, 6720, 7872, 7935, 160, 207),
                new Row("fresh_golf", 8768, 9472, 4096, 4319, 160, 175),
                new Row("fresh_tiny_golf", 7488, 8128, 5504, 5551, 160, 175),
                new Row("fresh_rings", 6080, 7168, 4096, 4607, 128, 303),
                new Row("fresh_boat", 6080, 7136, 2880, 3519, 96, 271),
                new Row("fresh_dropper_easy", 7488, 8128, 6768, 6783, 160, 223),
                new Row("fresh_dropper", 7488, 8128, 7360, 7375, 160, 303),
                // Sky Rings v3: a 512 x 512 square, and its Classic the same size in the west
                new Row("fresh_classic_rings", 1760, 2848, 3328, 3839, 128, 303));
        for (Row row : table) {
            Slots.Def s = Slots.any(row.id());
            Box a = s.half('A');
            Box b = s.half('b');
            assertEquals(row.ax(), a.minX(), row.id() + ": half A starts at its origin");
            assertEquals(row.bx(), b.minX(), row.id() + ": half B is 576 blocks further along +X");
            assertEquals(a.sizeX(), b.sizeX(), row.id() + ": the halves are the same size");
            assertEquals(row.z1(), a.minZ(), row.id() + ": z from");
            assertEquals(row.z2(), a.maxZ(), row.id() + ": z to");
            assertEquals(row.y1(), a.minY(), row.id() + ": y from");
            assertEquals(row.y2(), a.maxY(), row.id() + ": y to");
            assertEquals(576, a.gap(b), row.id() + ": 576 blocks (36 chunks) between the halves");
            assertEquals(Box.of(a.minX(), a.minY(), a.minZ(), b.maxX(), b.maxY(), b.maxZ()),
                    s.region(s.originX(), s.originY(), s.originZ()), row.id() + ": the region is both halves");
            assertEquals(0, s.originX() % 16, row.id() + ": x on a chunk line");
            assertEquals(0, s.originZ() % 16, row.id() + ": z on a chunk line");
            assertTrue(a.maxY() <= 312 && a.minY() >= -56, row.id() + ": inside the world's y limits");
        }
        assertThrows(IllegalArgumentException.class, () -> Slots.TINY_GOLF.half('C'), "a half is A or B");
    }

    @Test
    void everyDefaultHalfIsAtLeast32BlocksFromEveryOther() {
        List<Box> halves = new java.util.ArrayList<>();
        List<String> names = new java.util.ArrayList<>();
        for (Slots.Def s : Slots.ALL) {
            for (char h : new char[]{'A', 'B'}) {
                halves.add(s.half(h));
                names.add(s.id() + " " + h);
            }
        }
        for (int i = 0; i < halves.size(); i++) {
            for (int j = i + 1; j < halves.size(); j++) {
                assertTrue(halves.get(i).gap(halves.get(j)) >= 32,
                        names.get(i) + " and " + names.get(j) + " are at least 32 blocks apart");
            }
        }
    }

    @Test
    void slotsAreFoundInAnyCaseAndTheirPlayIdsAreReserved() {
        assertSame(Slots.DAILY_GOLF, Slots.of(" Fresh_Golf "), "any case, trimmed");
        assertNull(Slots.of("river_run"), "a hand-built id is no slot");
        assertNull(Slots.of(null), "nor is nothing");
        assertTrue(Slots.isSlot("fresh_rings"), "fresh_rings is a slot");
        assertFalse(Slots.isSlot("fresh_courses"), "fresh_courses is a screen, not a slot");
        assertFalse(Slots.reserved("daily"), "the old daily id is free again: it never shipped");
        assertEquals(Set.of("fresh_parkour_easy", "fresh_parkour", "fresh_parkour_hard", "fresh_rings",
                "fresh_golf", "fresh_tiny_golf", "fresh_boat", "fresh_dropper_easy", "fresh_dropper",
                "fresh_classic_parkour", "fresh_classic_rings", "fresh_classic_golf", "fresh_classic_dropper",
                "fresh_courses", "fresh_parkour_tiers"), Slots.RESERVED,
                "every slot, every Classics slot, the Fresh Courses screen and the level picker are reserved");
        assertNull(Slots.of("fresh_classic_golf"), "a Classics slot is not one the schedule builds");
        assertSame(Slots.CLASSIC_GOLF, Slots.any("Fresh_Classic_Golf"), "but it is found among every slot");
        assertTrue(Slots.reserved("FRESH_PARKOUR_TIERS"), "in any case");
        assertFalse(Slots.reserved(null), "nothing is not reserved");
    }

    @Test
    void aSlotAcceptsOnlyItsKindOfDifficulty() {
        assertNull(Slots.DAILY_PARKOUR_EASY.tierProblem("Hard"), "a parkour slot takes a tier, any case");
        assertNotNull(Slots.DAILY_PARKOUR_EASY.tierProblem("extreme"), "but not extreme");
        assertNotNull(Slots.DAILY_PARKOUR_EASY.tierProblem("EEE"), "nor a mix");
        assertNull(Slots.DAILY_GOLF.tierProblem("eeemmmmhh"), "a golf slot takes a mix, any case");
        assertNull(Slots.DAILY_GOLF.tierProblem("H"), "one hole is a mix");
        assertNotNull(Slots.DAILY_GOLF.tierProblem("EEEEEEEEEE"), "ten holes don't fit nine plots");
        assertNotNull(Slots.TINY_GOLF.tierProblem("EEEE"), "four don't fit Tiny Golf's three");
        assertNotNull(Slots.TINY_GOLF.tierProblem("EXE"), "only E, M and H: golf has no Long Drop");
        assertNotNull(Slots.DAILY_GOLF.tierProblem("EEX"), "nor the big course");
        assertNotNull(Slots.TINY_GOLF.tierProblem(""), "nothing is no mix");
        assertNotNull(Slots.TINY_GOLF.tierProblem("easy"), "a golf slot doesn't take a tier");
        assertEquals("EEM", Slots.TINY_GOLF.normalise(" eem "), "a mix is upper-cased");
        assertEquals("hard", Slots.SKY_RINGS.normalise(" HARD "), "a tier lower-cased");
        assertTrue(Slots.DAILY_GOLF.golf(), "golf is golf");
        assertFalse(Slots.SKY_RINGS.golf(), "rings are a trial");
    }

    @Test
    void onlyDroppersAndGolfMayHoldWaterTheBoatStaysDry() {
        // Course Variety §1.2: THE one predicate every water gate asks
        for (Slots.Def d : List.of(Slots.EASY_DROPPER, Slots.FRESH_DROPPER, Slots.CLASSIC_DROPPER, Slots.DAILY_GOLF,
                Slots.TINY_GOLF, Slots.CLASSIC_GOLF)) {
            assertTrue(d.mayHoldWater(), d.id() + " may hold water (pools, ponds)");
        }
        for (Slots.Def d : List.of(Slots.DAILY_PARKOUR_EASY, Slots.DAILY_PARKOUR_MEDIUM, Slots.DAILY_PARKOUR_HARD,
                Slots.SKY_RINGS, Slots.ICE_BOAT, Slots.CLASSIC_PARKOUR, Slots.CLASSIC_RINGS)) {
            assertFalse(d.mayHoldWater(), d.id() + " stays dry");
        }
        for (Slots.Def d : Slots.ALL) {
            assertEquals(d.dropper() || d.golf(), d.mayHoldWater(), d.id() + ": exactly a dropper or golf");
        }
    }

    @Test
    void aDropperTakesAMixOfUpToFiveLevels() {
        assertTrue(Slots.FRESH_DROPPER.dropper() && Slots.FRESH_DROPPER.mixed(), "a dropper is set by a mix");
        assertTrue(Slots.DAILY_GOLF.mixed() && !Slots.DAILY_GOLF.dropper(), "golf is mixed but no dropper");
        assertFalse(Slots.SKY_RINGS.mixed(), "rings take a tier");
        assertNull(Slots.FRESH_DROPPER.tierProblem("eemhh"), "a mix of levels, any case");
        assertNull(Slots.EASY_DROPPER.tierProblem("H"), "one level is a mix");
        assertNull(Slots.FRESH_DROPPER.tierProblem("HHHHH"), "five hard levels fit");
        assertNotNull(Slots.FRESH_DROPPER.tierProblem("EEEEEE"), "six levels don't fit the half's five shafts");
        assertNull(Slots.FRESH_DROPPER.tierProblem("EXE"), "an X (the Long Drop) fits the Dropper's 144-tall half");
        assertNull(Slots.FRESH_DROPPER.tierProblem("XXXXX"), "five of them too");
        assertNull(Slots.CLASSIC_DROPPER.tierProblem("EEMHX"), "and Classic Dropper, as tall, holds one");
        String easyX = Slots.EASY_DROPPER.tierProblem("EEX");
        assertEquals("an X level needs a half at least 141 tall (this one is 64): X is for the Dropper", easyX,
                "but not the 64-tall Easy Dropper: refused at the command, with the height");
        assertNull(Slots.EASY_DROPPER.tierProblem("EEMMH"), "which takes every other letter");
        assertNotNull(Slots.FRESH_DROPPER.tierProblem("EQE"), "only E, M, H and X");
        assertTrue(Slots.FRESH_DROPPER.tierProblem("EQE").contains("E, M, H and X"), "and says so");
        assertEquals("a dropper mix is 1-5 of E, M and H (like EEE)", Slots.EASY_DROPPER.tierProblem("EEEEEE"),
                "the Easy Dropper names only the letters its half takes, and its own mix as the example");
        assertEquals("a dropper mix is 1-5 of E, M and H (like EEE)", Slots.EASY_DROPPER.tierProblem("medium"),
                "a tier there too");
        assertEquals("a dropper mix is 1-5 of E, M, H and X (like EEMHX)", Slots.FRESH_DROPPER.tierProblem("EEEEEE"),
                "while the Dropper's names the X");
        assertNotNull(Slots.FRESH_DROPPER.tierProblem("medium"), "a dropper doesn't take a tier");
        assertTrue(Slots.FRESH_DROPPER.tierProblem("medium").contains("dropper mix"), "and says it is a dropper mix");
        assertEquals("EEMHH", Slots.FRESH_DROPPER.normalise(" eemhh "), "a dropper's mix is upper-cased like golf's");
        for (String mix : List.of("E", "EEE", "EEMMH", "MMMMM", "HHHHH", "EEMHX", "XXXXX", "EQE", "EEEEEE")) {
            assertEquals(com.dierks.homecraft.games.gen.dropper.DropRules.mixProblem(mix, 5, 64, 144, "EEMHX"),
                    Slots.FRESH_DROPPER.tierProblem(mix), mix + ": the slot's rule is the Dropper's own mix rule");
            assertEquals(com.dierks.homecraft.games.gen.dropper.DropRules.mixProblem(mix, 5, 64, 64, "EEE"),
                    Slots.EASY_DROPPER.tierProblem(mix), mix + ": the Easy Dropper's too, at its own height");
        }
    }

    @Test
    void theDropperRegionsAreTheSpecsAndClearOfEverythingElse() {
        assertEquals(Slots.DROPPER, Slots.CLASSIC_DROPPER.generator(), "Classic Dropper holds droppers");
        Box classic = Slots.CLASSIC_DROPPER.half('A');
        assertEquals(List.of(7488, 160, 7952, 7551, 303, 7967), List.of(classic.minX(), classic.minY(), classic.minZ(),
                classic.maxX(), classic.maxY(), classic.maxZ()), "Classic Dropper's half A (the spec's table, 144 tall)");
        assertSame(Slots.CLASSIC_DROPPER, Slots.classicFor(Slots.EASY_DROPPER), "Easy Dropper is recalled into it");
        assertSame(Slots.CLASSIC_DROPPER, Slots.classicFor(Slots.FRESH_DROPPER), "and so is the Dropper");
        assertSame(Slots.CLASSIC_DROPPER, Slots.classicByWord("dropper"), "the word dropper names it");
        List<Slots.Def> every = new java.util.ArrayList<>(Slots.ALL);
        every.addAll(Slots.CLASSICS);
        assertEquals(List.of(64, 64, 16), List.of(Slots.EASY_DROPPER.sizeX(), Slots.EASY_DROPPER.sizeY(),
                Slots.EASY_DROPPER.sizeZ()), "Easy Dropper's half is 64 x 64 x 16, unchanged by the Long Drop");
        for (Slots.Def d : List.of(Slots.FRESH_DROPPER, Slots.CLASSIC_DROPPER)) {
            assertEquals(List.of(64, 144, 16), List.of(d.sizeX(), d.sizeY(), d.sizeZ()),
                    d.id() + ": a 64 x 144 x 16 half, tall enough for the Long Drop (141 rows)");
            assertEquals(303, d.half('A').maxY(), d.id() + ": y 160..303, inside the world's 312");
        }
        for (Slots.Def d : List.of(Slots.EASY_DROPPER, Slots.FRESH_DROPPER, Slots.CLASSIC_DROPPER)) {
            assertEquals(4, d.half('A').sizeX() / 16, d.id() + ": 4 chunks along x");
            assertEquals(0, d.half('A').minZ() % 16, d.id() + ": 1 chunk along z, on its line");
            for (Slots.Def other : every) {
                if (other == d) {
                    continue;
                }
                for (char h : new char[]{'A', 'B'}) {
                    for (char k : new char[]{'A', 'B'}) {
                        assertTrue(d.half(h).gap(other.half(k)) >= 32, d.id() + " " + h + " and " + other.id() + " "
                                + k + " are at least 32 blocks apart");
                    }
                }
            }
        }
        assertEquals(576, Slots.FRESH_DROPPER.half('A').minZ() - Slots.EASY_DROPPER.half('A').maxZ() - 1,
                "the dropper regions stand a row (576 blocks) apart in z, in the east column");
        assertEquals(576, Slots.CLASSIC_DROPPER.half('A').minZ() - Slots.FRESH_DROPPER.half('A').maxZ() - 1,
                "and Classic Dropper a row after the Dropper");
        assertEquals(Slots.TINY_GOLF.originX(), Slots.EASY_DROPPER.originX(), "the same column as Tiny Golf");
    }
}
