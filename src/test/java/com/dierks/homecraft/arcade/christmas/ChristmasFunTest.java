package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.arcade.christmas.ChristmasFun.Hint;
import com.dierks.homecraft.arcade.christmas.ChristmasFun.Plate;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.food.Dish;
import com.dierks.homecraft.food.FoodCatalog;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The little Christmas events' rules (0.66.0): the Elf and the reindeer are out from 1 December to New Year's Day and
 * each has its own switch; the Elf's place comes from the date alone, never the same two days running, every place in
 * turn; the plate is out from the 23rd, takes treats until Christmas morning and thanks from then; what Santa likes; the
 * marks are apart for each Christmas and for a try-out; the picture counter and the hint at the door.
 */
class ChristmasFunTest {

    private static final Christmas ON = Christmas.DEFAULTS;
    private static final Fun FUN = Fun.DEFAULTS;

    private static LocalDate day(int y, int m, int d) {
        return LocalDate.of(y, m, d);
    }

    // ---- when ------------------------------------------------------------------------------------------------------

    @Test
    void theElfAndTheReindeerAreOutFromDecemberToNewYearsDay() {
        for (LocalDate d : List.of(day(2026, 12, 1), day(2026, 12, 22), day(2026, 12, 25), day(2026, 12, 31),
                day(2027, 1, 1))) {
            assertTrue(ChristmasFun.elf(ON, FUN, d), "the Elf on " + d);
            assertTrue(ChristmasFun.reindeer(ON, FUN, d), "the reindeer on " + d);
        }
        for (LocalDate d : List.of(day(2026, 11, 30), day(2027, 1, 2), day(2026, 7, 4))) {
            assertFalse(ChristmasFun.elf(ON, FUN, d), "no Elf on " + d);
            assertFalse(ChristmasFun.reindeer(ON, FUN, d), "no reindeer on " + d);
        }
        assertFalse(ChristmasFun.elf(ON, FUN, null));
    }

    @Test
    void eachHasItsOwnSwitchAndChristmassOwn() {
        LocalDate d = day(2026, 12, 23);
        assertFalse(ChristmasFun.elf(Christmas.OFF, FUN, d), "Christmas off: nothing");
        assertFalse(ChristmasFun.reindeer(Christmas.OFF, FUN, d));
        assertEquals(Plate.NONE, ChristmasFun.plate(Christmas.OFF, FUN, d));
        assertFalse(ChristmasFun.elf(ON, Fun.OFF, d), "its own switch");
        assertFalse(ChristmasFun.reindeer(ON, Fun.OFF, d));
        assertEquals(Plate.NONE, ChristmasFun.plate(ON, Fun.OFF, d));
        Fun noElf = new Fun(false, FUN.elfFrom(), FUN.elfTo(), FUN.elfTokens(), true, FUN.reindeerFrom(),
                FUN.reindeerTo(), FUN.reindeerTokens(), true, FUN.plateFrom(), FUN.thanksFrom(), FUN.thanksTo(),
                FUN.cookieTokens(), FUN.cookieCanes(), true);
        assertFalse(ChristmasFun.elf(ON, noElf, d));
        assertTrue(ChristmasFun.reindeer(ON, noElf, d), "the others carry on");
        assertEquals(Plate.OUT, ChristmasFun.plate(ON, noElf, d));
    }

    @Test
    void thePlateIsOutFromThe23rdAndThanksFromChristmasMorning() {
        assertEquals(Plate.NONE, ChristmasFun.plate(ON, FUN, day(2026, 12, 22)), "not yet");
        assertEquals(Plate.OUT, ChristmasFun.plate(ON, FUN, day(2026, 12, 23)));
        assertEquals(Plate.OUT, ChristmasFun.plate(ON, FUN, day(2026, 12, 24)), "Christmas Eve: leave a treat");
        assertEquals(Plate.MORNING, ChristmasFun.plate(ON, FUN, day(2026, 12, 25)), "from midnight: crumbs");
        assertEquals(Plate.MORNING, ChristmasFun.plate(ON, FUN, day(2026, 12, 31)), "late visitors are thanked too");
        assertEquals(Plate.MORNING, ChristmasFun.plate(ON, FUN, day(2027, 1, 1)));
        assertEquals(Plate.NONE, ChristmasFun.plate(ON, FUN, day(2027, 1, 2)));
        assertEquals(Plate.NONE, ChristmasFun.plate(ON, FUN, null));
    }

    // ---- where the Elf hides ---------------------------------------------------------------------------------------

    @Test
    void theElfsPlaceComesFromTheDateAndIsNeverTheSameTwoDaysRunning() {
        long start = day(2026, 12, 1).toEpochDay();
        for (int n = 2; n <= 40; n++) {
            Set<Integer> seen = new HashSet<>();
            for (long d = start; d < start + 400; d++) {
                int today = ChristmasFun.elfIndex(d, n);
                assertTrue(today >= 0 && today < n, "a place of the " + n);
                assertEquals(today, ChristmasFun.elfIndex(d, n), "the same every time it is asked (a restart keeps it)");
                assertNotEquals(today, ChristmasFun.elfIndex(d + 1, n), n + " places: somewhere new on day " + (d + 1));
                if (d < start + n) {
                    assertTrue(seen.add(today), n + " places: each has its turn before any comes again");
                }
            }
            assertEquals(n, seen.size());
        }
        assertEquals(-1, ChristmasFun.elfIndex(start, 0), "nowhere to hide");
        assertEquals(0, ChristmasFun.elfIndex(start, 1), "one place: there");
        assertTrue(ChristmasFun.elfIndex(-5, 7) >= 0, "any day");
    }

    @Test
    void theNextThreeDaysAreThreeDifferentPlaces() {
        long d = day(2026, 12, 22).toEpochDay();
        Set<Integer> places = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            places.add(ChristmasFun.elfIndex(d + i, 18));
        }
        assertEquals(4, places.size(), "the 22nd to the 25th");
    }

    // ---- the reindeer ------------------------------------------------------------------------------------------------

    @Test
    void eightReindeerEachFoundOnce() {
        assertEquals(8, ChristmasFun.REINDEER);
        assertEquals(8, ChristmasFun.NAMES.size());
        assertEquals("Rudolph", ChristmasFun.NAMES.get(ChristmasFun.RUDOLPH));
        long mask = 0;
        for (int n = 0; n < 8; n++) {
            assertFalse(ChristmasFun.found(mask, n));
            assertFalse(ChristmasFun.all(mask));
            mask += 1L << n;
            assertTrue(ChristmasFun.found(mask, n));
            assertEquals(n + 1, ChristmasFun.count(mask));
        }
        assertTrue(ChristmasFun.all(mask));
        assertEquals(ChristmasFun.ALL_FOUND, mask);
        assertFalse(ChristmasFun.found(mask, 8), "no ninth");
        assertFalse(ChristmasFun.found(mask, -1));
    }

    @Test
    void thePictureCounterFillsInWithNothingToRead() {
        String none = ChristmasFun.dots(0);
        String three = ChristmasFun.dots(0b10000101);
        String all = ChristmasFun.dots(ChristmasFun.ALL_FOUND);
        assertEquals(8, none.chars().filter(c -> c == '\u25CB').count(), "eight rings to fill");
        assertEquals(3, three.chars().filter(c -> c == '\u25CF').count());
        assertEquals(5, three.chars().filter(c -> c == '\u25CB').count());
        assertEquals(8, all.chars().filter(c -> c == '\u25CF').count());
        assertTrue(three.startsWith("&c\u25CF"), "Rudolph's is the first");
        assertFalse(none.replaceAll("&.", "").matches(".*[A-Za-z0-9].*"), "no letters, no numbers: " + none);
    }

    // ---- what Santa likes ------------------------------------------------------------------------------------------

    @Test
    void santaLikesCookiesMilkCandyCanesAndTheKitchensTreatsAndDrinks() {
        assertEquals(ChristmasFun.COOKIE, ChristmasFun.treatCode("COOKIE", null, false, false));
        assertEquals(ChristmasFun.MILK, ChristmasFun.treatCode("MILK_BUCKET", null, false, false));
        assertEquals(ChristmasFun.CANE, ChristmasFun.treatCode("APPLE", null, true, true), "one of his own candy canes");
        assertEquals(0, ChristmasFun.treatCode("APPLE", null, false, false), "not an apple");
        assertEquals(0, ChristmasFun.treatCode("DIAMOND", null, false, false));
        assertEquals(0, ChristmasFun.treatCode("COOKIE", null, false, true), "never another prize that is a cookie underneath");
        assertEquals(0, ChristmasFun.treatCode(null, null, false, false));
        for (String id : List.of("brownie", "glow_cupcake", "smores", "chocolate_milk", "hot_chocolate", "milkshake",
                "donut", "ice_cream_cone")) {
            assertTrue(ChristmasFun.treatCode("COOKIE", id, false, false) >= ChristmasFun.KITCHEN, id);
        }
        for (String id : List.of("pizza", "cheeseburger", "dough", "cheese", "tomato", "no_such_food")) {
            assertEquals(0, ChristmasFun.treatCode("COOKIE", id, false, false), "not for the plate: " + id);
        }
    }

    @Test
    void everyKitchenTreatHasACodeOfItsOwnAndALook() {
        Set<Integer> codes = new HashSet<>();
        int n = 0;
        for (Dish d : FoodCatalog.ALL) {
            if (!ChristmasFun.santaLikes(d)) {
                continue;
            }
            n++;
            int code = ChristmasFun.treatCode(d.base().name(), d.id(), false, false);
            assertTrue(code >= ChristmasFun.KITCHEN, d.id());
            assertTrue(codes.add(code), "its own code: " + d.id());
            assertEquals(d, ChristmasFun.dishOf(code));
            assertEquals(d.style() == Dish.Style.DRINK ? "HONEY_BOTTLE" : d.base().name(), ChristmasFun.treatLook(code));
        }
        assertTrue(n >= 14, "the treats, the drinks and the donut: " + n);
        assertEquals("COOKIE", ChristmasFun.treatLook(ChristmasFun.COOKIE));
        assertEquals("MILK_BUCKET", ChristmasFun.treatLook(ChristmasFun.MILK));
        assertEquals("APPLE", ChristmasFun.treatLook(ChristmasFun.CANE), "a candy cane's plain item");
        assertEquals("COOKIE", ChristmasFun.treatLook(ChristmasFun.KITCHEN + 7), "a code nobody knows: still a treat");
    }

    // ---- the marks -------------------------------------------------------------------------------------------------

    @Test
    void theMarksAreApartForEachChristmasEachDayAndATryOut() {
        Set<String> keys = new HashSet<>();
        for (String ed : List.of("2026", "2027", ChristmasRules.TEST)) {
            assertTrue(keys.add(ChristmasFun.elfKey(ed, 20810)));
            assertTrue(keys.add(ChristmasFun.elfKey(ed, 20811)), "tomorrow is a new find");
            assertTrue(ChristmasFun.elfKey(ed, 20810).startsWith(ChristmasFun.elfPrefix(ed)));
            assertTrue(keys.add(ChristmasFun.reindeerKey(ed)));
            assertTrue(keys.add(ChristmasFun.reindeerDoneKey(ed)));
            assertTrue(keys.add(ChristmasFun.cookieKey(ed)));
            assertTrue(keys.add(ChristmasFun.thanksKey(ed)));
        }
        for (String k : keys) {
            assertTrue(k.startsWith("xmas_"), k);
        }
        assertFalse(ChristmasFun.reindeerKey("2026").startsWith(ChristmasFun.elfPrefix("2026")));
        assertFalse(ChristmasFun.thanksKey("2026").equals(ChristmasFun.cookieKey("2026")));
        Set<String> refs = Set.of(ChristmasFun.elfRef("2026", 20810), ChristmasFun.elfRef("2026", 20811),
                ChristmasFun.reindeerRef("2026"), ChristmasFun.thanksRef("2026"), ChristmasRules.presentRef("2026"),
                ChristmasRules.keepsakeRef("2026"));
        assertEquals(6, refs.size(), "a reward row each");
    }

    // ---- the hint at the door ----------------------------------------------------------------------------------------

    @Test
    void theHintShowsWhatThereIsToDoMostWantedFirst() {
        assertEquals(List.of(), ChristmasFun.hints(false, false, false, false, 0, false), "nothing to do: no hint");
        assertEquals(List.of(Hint.ELF, Hint.REINDEER), ChristmasFun.hints(false, false, false, true, 5, false),
                "today, the 22nd");
        assertEquals(List.of(Hint.ELF, Hint.REINDEER, Hint.COOKIES), ChristmasFun.hints(false, false, false, true, 8,
                true), "the 23rd");
        assertEquals(List.of(Hint.SANTA, Hint.ELF, Hint.REINDEER), ChristmasFun.hints(false, true, false, true, 2, true),
                "Christmas Eve: at most three pictures");
        assertEquals(List.of(Hint.PRESENT, Hint.THANKS, Hint.ELF), ChristmasFun.hints(true, false, true, true, 1,
                false), "Christmas morning");
        assertEquals(List.of(Hint.REINDEER), ChristmasFun.hints(false, false, false, false, 1, false));
        assertEquals(3, ChristmasFun.MAX_HINTS);
    }
}
