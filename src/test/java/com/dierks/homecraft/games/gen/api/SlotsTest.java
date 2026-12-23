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
    void theSlotsAreTheSpecsTenInOrder() {
        assertEquals(List.of("fresh_parkour_easy", "fresh_parkour", "fresh_parkour_hard", "fresh_rings",
                "fresh_golf", "fresh_tiny_golf", "fresh_boat", "fresh_dropper", "fresh_dropper_deep",
                "fresh_dropper_endless"), Slots.ids(), "the slots in display and config order (the droppers last, easiest first)");
        assertEquals(List.of("easy", "medium", "hard", "easy", "EEEMMMMHH", "EEE", "medium", "MPHTSGPX",
                "SGTZXLGZNL", "MPHTSPGXSLPZTXGSZGZLTNZNL"),
                Slots.ALL.stream().map(Slots.Def::tierOrMix).toList(),
                "their shipped tiers and mixes");
        assertEquals(List.of(TokenBalance.FRESH_PARKOUR_EASY_DAILY, TokenBalance.FRESH_PARKOUR_DAILY,
                TokenBalance.FRESH_PARKOUR_HARD_DAILY, TokenBalance.FRESH_RINGS_DAILY, TokenBalance.FRESH_GOLF_DAILY,
                TokenBalance.FRESH_TINY_GOLF_DAILY, TokenBalance.FRESH_BOAT_DAILY, TokenBalance.FRESH_DROPPER_DAILY,
                TokenBalance.FRESH_DROPPER_DEEP_DAILY, TokenBalance.FRESH_DROPPER_ENDLESS_DAILY), Slots.ALL.stream().map(Slots.Def::dailyClear).toList(),
                "their shipped first-finish tokens at a daily cadence: the token balance's, in slot order");
        assertEquals(List.of(TokenBalance.FRESH_PARKOUR_EASY_WEEKLY, TokenBalance.FRESH_PARKOUR_WEEKLY,
                TokenBalance.FRESH_PARKOUR_HARD_WEEKLY, TokenBalance.FRESH_RINGS_WEEKLY, TokenBalance.FRESH_GOLF_WEEKLY,
                TokenBalance.FRESH_TINY_GOLF_WEEKLY, TokenBalance.FRESH_BOAT_WEEKLY, TokenBalance.FRESH_DROPPER_WEEKLY,
                TokenBalance.FRESH_DROPPER_DEEP_WEEKLY, TokenBalance.FRESH_DROPPER_ENDLESS_WEEKLY), Slots.ALL.stream().map(Slots.Def::weeklyClear).toList(),
                "and at a weekly one");
        assertEquals(List.of(true, true, true, true, true, true, false, true, true, true),
                Slots.ALL.stream().map(Slots.Def::enabled).toList(),
                "every slot ships on but the ice boat (the droppers too: they run only while Fresh Courses is on)");
        assertEquals(List.of("Easy Parkour", "Parkour", "Hard Parkour", "Sky Rings", "Golf of the Week", "Tiny Golf",
                "Ice Boat", "Dropper", "Deep Dropper", "Endless Dropper"), Slots.ALL.stream().map(Slots.Def::name).toList(),
                "the names players see (weekly)");
        assertEquals("fresh_courses", Slots.DAILY, "the game's id and screen");
        assertEquals("fresh_parkour_tiers", Slots.DAILY_PARKOUR, "the level picker, not the middle course");
        assertEquals(List.of("trials", "trials", "trials", "trials", "golf", "golf", "trials", "trials", "trials",
                "trials"),
                Slots.ALL.stream().map(Slots.Def::game).toList(), "the game each row belongs to");
        assertEquals(List.of("parkour", "parkour", "parkour", "elytra", "golf", "golf", "boat", "dropper", "dropper",
                "dropper"),
                Slots.ALL.stream().map(Slots.Def::kind).toList(), "each row's kind");
        assertEquals(List.of(0, 0, 0, 0, 9, 3, 0, 10, 10, 25), Slots.ALL.stream().map(Slots.Def::plots).toList(),
                "golf holds nine or three holes, a dropper ten levels, the endless one 25");
    }

    @Test
    void theDefaultHalvesAreTheSpecsTable() {
        // v4's merged table: Golf of the Week 128 x 16 x 224 at x 8768, the Mountain Run v2 480 x 176 x 640 north;
        // Sky Rings v3's 512 x 176 x 512 in place; the droppers' wide shafts under golf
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
                new Row("fresh_dropper", 8768, 9440, 5696, 5743, 128, 303),
                new Row("fresh_dropper_deep", 8768, 9440, 6320, 6367, 128, 303),
                new Row("fresh_classic_dropper", 8768, 9440, 6944, 6991, 128, 303),
                new Row("fresh_dropper_endless", 8768, 9440, 7568, 7663, 128, 303),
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
                "fresh_dropper_deep", "fresh_dropper_endless", "fresh_classic_parkour", "fresh_classic_rings", "fresh_classic_golf", "fresh_classic_dropper",
                "fresh_courses", "fresh_parkour_tiers"), Slots.RESERVED,
                "every slot, the retired one, every Classics slot, the Fresh Courses screen and the level picker are reserved");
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
        for (Slots.Def d : List.of(Slots.EASY_DROPPER, Slots.FRESH_DROPPER, Slots.DEEP_DROPPER,
                Slots.ENDLESS_DROPPER, Slots.CLASSIC_DROPPER, Slots.DAILY_GOLF,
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
    void aRetiredSlotIsNeverListedButItsNameAndCodeAreReadForEver() {
        assertEquals(List.of(Slots.EASY_DROPPER), Slots.RETIRED, "the Easy Dropper");
        for (Slots.Def d : Slots.RETIRED) {
            assertNull(Slots.of(d.id()), "no course to build, list or set");
            assertFalse(Slots.ids().contains(d.id()) || Slots.isSlot(d.id()) || Slots.ALL.contains(d));
            assertNull(Slots.any(d.id()));
            assertTrue(Slots.reserved(d.id()), "no hand-built course can take its id");
            assertSame(d, Slots.past(" " + d.id().toUpperCase() + " "), "what is stored under it is read with it");
        }
        assertEquals(List.of(64, 64, 16, 5), List.of(Slots.EASY_DROPPER.sizeX(), Slots.EASY_DROPPER.sizeY(),
                Slots.EASY_DROPPER.sizeZ(), Slots.EASY_DROPPER.plots()), "its definition as it always was");
        assertEquals("EEE", Slots.EASY_DROPPER.tierOrMix());
        assertEquals(List.of(5, 10), List.of(Slots.EASY_DROPPER.dailyClear(), Slots.EASY_DROPPER.weeklyClear()));
        assertSame(Slots.FRESH_DROPPER, Slots.past("fresh_dropper"), "a slot that is up is itself");
        assertNull(Slots.past("river_run"));
        assertEquals("fresh_dropper", Slots.now("Fresh_Dropper_Easy"), "a sign or a board for it opens the Dropper");
        for (String id : List.of("fresh_dropper", "fresh_golf", "river_run", "")) {
            assertEquals(id, Slots.now(id), "any other id is left as it is");
        }
        assertNull(Slots.now(null));
    }

    @Test
    void aDropperTakesAMixOfItsKindsLetters() {
        assertTrue(Slots.FRESH_DROPPER.dropper() && Slots.FRESH_DROPPER.mixed(), "a dropper is set by a mix");
        assertTrue(Slots.DAILY_GOLF.mixed() && !Slots.DAILY_GOLF.dropper(), "golf is mixed but no dropper");
        for (Slots.Def d : List.of(Slots.FRESH_DROPPER, Slots.DEEP_DROPPER, Slots.CLASSIC_DROPPER)) {
            assertNull(d.tierProblem("eemhx"), d.id() + ": an old mix, any case");
            assertNull(d.tierProblem("L"), d.id() + ": one level, the Well (its shaft needs 176 rows)");
            assertNull(d.tierProblem("XLNZTGSPHM"), d.id() + ": ten of any kind");
            assertNotNull(d.tierProblem("XLNZTGSPHME"), d.id() + ": eleven don't fit");
            assertNotNull(d.tierProblem("medium"), d.id() + ": nor a tier");
            assertTrue(d.tierProblem("EQE").contains("like " + d.tierOrMix()), d.id() + ": and it says what does");
        }
        assertEquals("EEMHH", Slots.FRESH_DROPPER.normalise(" eemhh "), "upper-cased like golf's");
        assertNull(Slots.ENDLESS_DROPPER.tierProblem("EEEEEEEEEEEEEEE"), "15 levels");
        assertNotNull(Slots.ENDLESS_DROPPER.tierProblem("EEEEEEEEEEEEEE"), "14 are fewer than its lap");
        assertNotNull(Slots.ENDLESS_DROPPER.tierProblem("EEEEEEEEEEEEEEEEEEEEEEEEEE"), "26 don't fit");
        assertEquals("an X level needs a half at least 141 tall (this one is 64): X is for the Dropper",
                Slots.EASY_DROPPER.tierProblem("EEX"), "the retired one's half is as small as it was");
        assertNotNull(Slots.EASY_DROPPER.tierProblem("P"), "with no wide shafts");
    }

    @Test
    void onlyTheEndlessOneIsEndless() {
        List<Slots.Def> every = new java.util.ArrayList<>(Slots.ALL);
        every.addAll(Slots.CLASSICS);
        every.addAll(Slots.RETIRED);
        for (Slots.Def d : every) {
            assertEquals(d == Slots.ENDLESS_DROPPER, d.endless(), d.id());
        }
        assertNull(Slots.classicFor(Slots.ENDLESS_DROPPER), "it is never brought back");
        for (Slots.Def d : List.of(Slots.EASY_DROPPER, Slots.FRESH_DROPPER, Slots.DEEP_DROPPER)) {
            assertSame(Slots.CLASSIC_DROPPER, Slots.classicFor(d), d.name() + " is recalled into Classic Dropper");
            assertTrue(d.sizeX() <= Slots.CLASSIC_DROPPER.sizeX() && d.sizeY() <= Slots.CLASSIC_DROPPER.sizeY()
                    && d.sizeZ() <= Slots.CLASSIC_DROPPER.sizeZ(), "and fits it");
        }
        assertSame(Slots.CLASSIC_DROPPER, Slots.classicByWord("dropper"), "the word dropper names it");
    }

    @Test
    void theDroppersStandARowApartUnderGolf() {
        List<Slots.Def> col = List.of(Slots.CLASSIC_GOLF, Slots.FRESH_DROPPER, Slots.DEEP_DROPPER, Slots.CLASSIC_DROPPER,
                Slots.ENDLESS_DROPPER);
        for (int i = 1; i < col.size(); i++) {
            assertEquals(col.get(0).originX(), col.get(i).originX(), "one column");
            assertEquals(576, col.get(i).half('A').minZ() - col.get(i - 1).half('A').maxZ() - 1,
                    col.get(i).name() + " is 576 blocks from " + col.get(i - 1).name());
        }
    }
}
