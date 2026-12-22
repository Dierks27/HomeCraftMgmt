package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.arcade.christmas.ChristmasFun.Hint;
import com.dierks.homecraft.arcade.christmas.ChristmasFun.Plate;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.food.Dish;
import com.dierks.homecraft.food.FoodCatalog;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * turn; the plate is out from the 23rd, takes treats until Christmas morning and thanks from then; what Santa likes, and
 * that a plain tap leaves a cookie (nobody can bring one into the Clubhouse); the marks are apart for each Christmas and
 * for a try-out, which is a preview only, never Santa called in early; an admin's reset keeps the real treat; the
 * picture counter and the hint at the door.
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

    @Test
    void aPlainTapLeavesACookieAndTakesNothing() {
        // a visitor's things are put away at the door: an empty hand, or the kit (a cake, a book, a spyglass) in it
        for (int hand : new int[]{0, ChristmasFun.treatCode("CAKE", null, false, false),
                ChristmasFun.treatCode("WRITTEN_BOOK", null, false, false),
                ChristmasFun.treatCode("COOKIE", null, false, true)}) {
            assertEquals(0, hand, "nothing for the plate in the hand");
            ChristmasFun.Left left = ChristmasFun.left(hand);
            assertEquals(ChristmasFun.COOKIE, left.code(), "a tap is enough: a cookie is left");
            assertFalse(left.taken(), "and nothing is taken from them");
            assertEquals("COOKIE", ChristmasFun.treatLook(left.code()), "a cookie lies on the plate");
        }
        // a real treat in the hand (the candy cane the Elf or Santa gave this visit) is the one left, and is taken
        int cane = ChristmasFun.treatCode("APPLE", null, true, true);
        assertEquals(new ChristmasFun.Left(ChristmasFun.CANE, true), ChristmasFun.left(cane));
        assertEquals("APPLE", ChristmasFun.treatLook(ChristmasFun.left(cane).code()), "the cane is what the plate shows");
        int milk = ChristmasFun.treatCode("MILK_BUCKET", null, false, false);
        assertEquals(new ChristmasFun.Left(ChristmasFun.MILK, true), ChristmasFun.left(milk));
        int brownie = ChristmasFun.treatCode("COOKIE", "brownie", false, false);
        assertEquals(new ChristmasFun.Left(brownie, true), ChristmasFun.left(brownie));
        assertTrue(ChristmasFun.left(0).code() > 0, "whatever the hand: something is always left, so thanked");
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

    @Test
    void onlyAPreviewIsATryOutNeverSantaCalledInEarly() throws IOException {
        LocalDate eve = day(2026, 12, 24);
        assertEquals("2026", ChristmasFun.edition(false, eve), "the real Christmas");
        assertEquals("2026", ChristmasFun.edition(false, day(2027, 1, 1)), "New Year's Day is still Christmas 2026");
        assertEquals(ChristmasRules.TEST, ChristmasFun.edition(true, eve), "an admin's preview of another day");
        // `santa now` outside his visit makes ChristmasService.testing() true and its edition() "test": the Elf, the
        // reindeer and the plate must never be filed by those two (a treat left then was taken and never thanked)
        Path base = Path.of("src/main/java/com/dierks/homecraft");
        String service = Files.readString(base.resolve("arcade/christmas/ChristmasFunService.java"));
        assertFalse(service.contains("xmas.testing()"), "never Santa's try-out");
        assertFalse(service.contains("xmas.edition()"), "never Santa's edition");
        assertTrue(service.contains("xmas.previewing()"), "a try-out only in a preview");
        assertTrue(service.contains("ChristmasFun.edition(tryOut(), "), "marked under the little events' own edition");
        for (String file : List.of("games/clubhouse/ClubFun.java", "games/clubhouse/ClubElf.java",
                "games/clubhouse/ChristmasFunDecor.java")) {
            String code = Files.readString(base.resolve(file));
            assertFalse(code.contains(".testing()") || code.contains("xmas.edition()"), file);
        }
    }

    @Test
    void aPresentIsNeverATryOutBecauseSantaWasCalled() throws IOException {
        // `santa now` left on overnight made Christmas morning's present a test: a star, no tokens, wrapped again after
        String s = Files.readString(Path.of("src/main/java/com/dierks/homecraft/arcade/christmas/ChristmasService.java"));
        assertTrue(body(s, "String presentEdition()").contains("ChristmasRules.edition(previewing, "));
        assertTrue(body(s, "Open openPresent(").contains("give(p, v.edition(), v.year(), previewing)"));
        assertTrue(body(s, "View compute()").contains("String ed = presentEdition();"), "still wrapped or not");
        assertTrue(body(s, "long[] marks(").contains("presentKey(presentEdition())"), "what a player is told");
        assertTrue(body(s, "void second()").contains("shout(MORNING_LINE, \"present:\" + day, previewing)"),
                "everyone hears of the presents");
        for (String m : List.of("Open openPresent(", "View compute()")) {
            assertFalse(body(s, m).contains("testing()") || body(s, m).contains(" edition()"), m);
        }
    }

    /** The source of the method whose signature has {@code signature}, up to its closing brace. */
    private static String body(String source, String signature) {
        int at = source.indexOf(signature);
        assertTrue(at >= 0, signature);
        return source.substring(at, source.indexOf("\n    }\n", at));
    }

    @Test
    void anAdminsResetKeepsTheRealTreatAndForgetsATryOuts() {
        assertFalse(ChristmasFun.resetForgetsTreat("2026"), "from Christmas morning it could never be put back");
        assertFalse(ChristmasFun.resetForgetsTreat("2027"));
        assertFalse(ChristmasFun.resetForgetsTreat(null));
        assertTrue(ChristmasFun.resetForgetsTreat(ChristmasRules.TEST), "a preview's is only a try-out");
    }

    // ---- the hint at the door ----------------------------------------------------------------------------------------

    @Test
    void theHintShowsWhatThereIsToDoMostWantedFirst() {
        assertEquals(List.of(), ChristmasFun.hints(false, false, false, false, 0, false), "nothing to do: no hint");
        assertEquals(List.of(Hint.ELF, Hint.REINDEER), ChristmasFun.hints(false, false, false, true, 5, false),
                "today, the 22nd");
        assertEquals(List.of(Hint.COOKIES, Hint.ELF, Hint.REINDEER), ChristmasFun.hints(false, false, false, true, 8,
                true), "the 23rd: the plate first (it is out for two days, the hunts for a month)");
        assertEquals(List.of(Hint.SANTA, Hint.COOKIES, Hint.ELF), ChristmasFun.hints(false, true, false, true, 2, true),
                "Christmas Eve: at most three pictures, and the plate is one (the last day to leave a treat)");
        assertEquals(List.of(Hint.SANTA, Hint.ELF, Hint.REINDEER), ChristmasFun.hints(false, true, false, true, 2,
                false), "Christmas Eve, her treat already left");
        assertEquals(List.of(Hint.PRESENT, Hint.THANKS, Hint.ELF), ChristmasFun.hints(true, false, true, true, 1,
                false), "Christmas morning");
        assertEquals(List.of(Hint.REINDEER), ChristmasFun.hints(false, false, false, false, 1, false));
        assertEquals(3, ChristmasFun.MAX_HINTS);
        for (int n = 0; n < 64; n++) { // whatever there is to do, the plate is never the picture cut for a hunt's
            boolean plate = (n & 32) != 0;
            List<Hint> hints = ChristmasFun.hints((n & 1) != 0, (n & 2) != 0, false, (n & 4) != 0, (n & 8) != 0 ? 3 : 0,
                    plate);
            assertEquals(plate, hints.contains(Hint.COOKIES), "the plate, out and waiting: " + n);
        }
    }

    @Test
    void allEightFoundButTheNoseStillOwedIsSomethingToDo() {
        assertEquals(8, ChristmasFun.reindeerToDo(0, false));
        assertEquals(3, ChristmasFun.reindeerToDo(0b00011111, false));
        assertEquals(1, ChristmasFun.reindeerToDo(0b01111111, false));
        assertEquals(1, ChristmasFun.reindeerToDo(ChristmasFun.ALL_FOUND, false),
                "no room for the nose: the hint keeps showing the hunt until a tap hands it over");
        assertEquals(0, ChristmasFun.reindeerToDo(ChristmasFun.ALL_FOUND, true), "all found, the nose is hers: done");
        assertEquals(List.of(Hint.REINDEER), ChristmasFun.hints(false, false, false, false,
                ChristmasFun.reindeerToDo(ChristmasFun.ALL_FOUND, false), false));
        assertEquals(List.of(), ChristmasFun.hints(false, false, false, false,
                ChristmasFun.reindeerToDo(ChristmasFun.ALL_FOUND, true), false));
    }
}
