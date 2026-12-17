package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.arcade.christmas.ChristmasRules.Cane;
import com.dierks.homecraft.arcade.christmas.ChristmasRules.Seen;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Christmas's rules (0.62.0): the windows by local date (over New Year, at midnight, in the server's zone), what a
 * Christmas is called, the marks that keep a present and the keepsake to once a Christmas, Santa's candy canes (the
 * keepsake first, then a few to eat a day, each Speed I and nothing else), who gets a stocking and a present, the lines
 * in chat, and an admin's preview.
 */
class ChristmasRulesTest {

    private static final Christmas C = Christmas.DEFAULTS;
    private static final ZoneId CHICAGO = ZoneId.of("America/Chicago");

    private static LocalDate d(int y, int m, int day) {
        return LocalDate.of(y, m, day);
    }

    private static LocalDateTime t(int y, int m, int day, int h, int min) {
        return LocalDateTime.of(y, m, day, h, min);
    }

    // ---- when ------------------------------------------------------------------------------------------------------

    @Test
    void theDecorationsRunFromDecemberOverNewYearToTwelfthNight() {
        assertFalse(ChristmasRules.decorations(C, d(2026, 11, 30)), "not in November");
        assertTrue(ChristmasRules.decorations(C, d(2026, 12, 1)), "up on 1 December");
        assertTrue(ChristmasRules.decorations(C, d(2026, 12, 17)), "today");
        assertTrue(ChristmasRules.decorations(C, d(2026, 12, 31)));
        assertTrue(ChristmasRules.decorations(C, d(2027, 1, 1)), "over New Year");
        assertTrue(ChristmasRules.decorations(C, d(2027, 1, 6)), "to 6 January, both ends in");
        assertFalse(ChristmasRules.decorations(C, d(2027, 1, 7)), "down on the 7th");
        assertFalse(ChristmasRules.decorations(C, d(2027, 7, 4)));
        assertFalse(ChristmasRules.decorations(C.withEnabled(false), d(2026, 12, 25)), "off is off");
    }

    @Test
    void thePresentsAreOutFromChristmasMorningToNewYearsDay() {
        assertFalse(ChristmasRules.presents(C, d(2026, 12, 24)), "not on Christmas Eve");
        assertTrue(ChristmasRules.presents(C, d(2026, 12, 25)), "Christmas morning");
        assertTrue(ChristmasRules.presents(C, d(2026, 12, 31)));
        assertTrue(ChristmasRules.presents(C, d(2027, 1, 1)), "late visitors still get theirs");
        assertFalse(ChristmasRules.presents(C, d(2027, 1, 2)));
        assertFalse(ChristmasRules.presents(C.withEnabled(false), d(2026, 12, 25)));
    }

    @Test
    void localMidnightIsWhenChristmasMorningStarts() {
        // the server's clock is UTC; Christmas is Chicago's: 05:59 UTC on the 25th is still Christmas Eve there
        LocalDate eve = Instant.parse("2026-12-25T05:59:00Z").atZone(CHICAGO).toLocalDate();
        LocalDate morning = Instant.parse("2026-12-25T06:00:00Z").atZone(CHICAGO).toLocalDate();
        assertFalse(ChristmasRules.presents(C, eve), "23:59 on the 24th in Chicago");
        assertTrue(ChristmasRules.presents(C, morning), "00:00 on the 25th in Chicago");
        // and Twelfth Night ends at Chicago's midnight, not London's
        assertTrue(ChristmasRules.decorations(C, Instant.parse("2027-01-07T05:00:00Z").atZone(CHICAGO).toLocalDate()));
        assertFalse(ChristmasRules.decorations(C, Instant.parse("2027-01-07T06:00:00Z").atZone(CHICAGO).toLocalDate()));
    }

    @Test
    void santaVisitsOnChristmasEveFromNineToNine() {
        assertFalse(ChristmasRules.santa(C, t(2026, 12, 24, 8, 59)));
        assertTrue(ChristmasRules.santa(C, t(2026, 12, 24, 9, 0)), "he comes at 9:00");
        assertTrue(ChristmasRules.santa(C, t(2026, 12, 24, 20, 59)));
        assertFalse(ChristmasRules.santa(C, t(2026, 12, 24, 21, 0)), "he has gone at 21:00");
        assertFalse(ChristmasRules.santa(C, t(2026, 12, 23, 12, 0)), "only on his day");
        assertFalse(ChristmasRules.santa(C, t(2026, 12, 25, 12, 0)));
        assertTrue(ChristmasRules.santa(C, t(2027, 12, 24, 12, 0)), "every year");
        assertFalse(ChristmasRules.santa(C.withEnabled(false), t(2026, 12, 24, 12, 0)));
    }

    @Test
    void aWindowInsideOneYearAndOneOverNewYear() {
        assertTrue(ChristmasRules.in(MonthDay.of(3, 5), MonthDay.of(3, 1), MonthDay.of(3, 10)));
        assertFalse(ChristmasRules.in(MonthDay.of(3, 11), MonthDay.of(3, 1), MonthDay.of(3, 10)));
        assertTrue(ChristmasRules.in(MonthDay.of(12, 31), MonthDay.of(12, 30), MonthDay.of(1, 2)));
        assertTrue(ChristmasRules.in(MonthDay.of(1, 2), MonthDay.of(12, 30), MonthDay.of(1, 2)));
        assertFalse(ChristmasRules.in(MonthDay.of(1, 3), MonthDay.of(12, 30), MonthDay.of(1, 2)));
        assertFalse(ChristmasRules.in(null, MonthDay.of(1, 1), MonthDay.of(1, 2)));
    }

    // ---- once a Christmas ---------------------------------------------------------------------------------------------

    @Test
    void newYearsDayIsStillLastYearsChristmas() {
        assertEquals(2026, ChristmasRules.season(d(2026, 12, 1)));
        assertEquals(2026, ChristmasRules.season(d(2026, 12, 25)));
        assertEquals(2026, ChristmasRules.season(d(2027, 1, 1)), "a present opened on New Year's Day is 2026's");
        assertEquals(2026, ChristmasRules.season(d(2027, 1, 6)));
        assertEquals(2027, ChristmasRules.season(d(2027, 12, 25)), "next Christmas is a new one");
        assertEquals("2026", ChristmasRules.edition(false, d(2027, 1, 1)));
        assertEquals("test", ChristmasRules.edition(true, d(2026, 12, 25)), "a try-out never spends a real present");
    }

    @Test
    void eachChristmasHasItsOwnMarks() {
        assertEquals("xmas_present_2026", ChristmasRules.presentKey("2026"));
        assertEquals("xmas_keepsake_2026", ChristmasRules.keepsakeKey("2026"));
        assertEquals("xmas_canes_2026_20811", ChristmasRules.canesKey("2026", 20811));
        assertNotEquals(ChristmasRules.presentKey("2026"), ChristmasRules.presentKey("2027"), "a present every year");
        assertNotEquals(ChristmasRules.presentKey("2026"), ChristmasRules.presentKey(ChristmasRules.TEST));
        assertNotEquals(ChristmasRules.canesKey("2026", 1), ChristmasRules.canesKey("2026", 2), "candy canes by the day");
        assertEquals("christmas:present:2026", ChristmasRules.presentRef("2026"));
        assertEquals("christmas:keepsake:2026", ChristmasRules.keepsakeRef("2026"));
        for (String k : List.of(ChristmasRules.presentKey("2026"), ChristmasRules.keepsakeKey("test"),
                ChristmasRules.canesKey("2026", 20811))) {
            assertTrue(k.length() <= 64 && k.matches("[a-z0-9_]+"), "a plain counter name: " + k);
        }
    }

    @Test
    void thePresentIsUnderTheTreeUntilItsOpened() {
        assertTrue(ChristmasRules.presentShown(true, true, false));
        assertFalse(ChristmasRules.presentShown(true, true, true), "opened: gone, never a second one");
        assertFalse(ChristmasRules.presentShown(false, true, false), "not before Christmas morning");
        assertFalse(ChristmasRules.presentShown(true, false, false), "only for players on the list");
    }

    // ---- Santa's candy canes ------------------------------------------------------------------------------------------

    @Test
    void theFirstCandyCaneIsTheKeepsakeThenAFewToEatADay() {
        assertEquals(Cane.KEEPSAKE, ChristmasRules.cane(false, 0, 3), "the first one ever this Christmas");
        assertEquals(Cane.KEEPSAKE, ChristmasRules.cane(false, 3, 3), "the keepsake, whatever the day's count");
        assertEquals(Cane.CANDY, ChristmasRules.cane(true, 0, 3), "then candy to eat");
        assertEquals(Cane.CANDY, ChristmasRules.cane(true, 2, 3));
        assertEquals(Cane.ENOUGH, ChristmasRules.cane(true, 3, 3), "three a day");
        assertEquals(Cane.ENOUGH, ChristmasRules.cane(true, 0, 0), "none to eat when the owner says 0");
        // a whole visit: keepsake, then three, then no more today
        List<Cane> visit = new ArrayList<>();
        boolean had = false;
        long today = 0;
        for (int tap = 0; tap < 6; tap++) {
            Cane c = ChristmasRules.cane(had, today, C.canesPerDay());
            visit.add(c);
            if (c == Cane.KEEPSAKE) {
                had = true;
            } else if (c == Cane.CANDY) {
                today++;
            }
        }
        assertEquals(List.of(Cane.KEEPSAKE, Cane.CANDY, Cane.CANDY, Cane.CANDY, Cane.ENOUGH, Cane.ENOUGH), visit);
    }

    @Test
    void aCandyCaneIsSpeedOneForAboutThirtySecondsAndNothingElse() {
        ChristmasRules.Treat t = ChristmasRules.treat(C);
        assertEquals("speed", t.effect());
        assertEquals(0, t.amplifier(), "Speed I: a little boost");
        assertEquals(30 * 20, t.ticks());
        assertEquals(45 * 20, ChristmasRules.treat(new Christmas(true, C.decorFrom(), C.decorTo(), C.presentsFrom(),
                C.presentsTo(), 100, C.santaDay(), C.santaFrom(), C.santaTo(), 10, 3, 45, 30, 16, 7)).ticks(),
                "the owner's own length");
    }

    // ---- who has a stocking and a present -----------------------------------------------------------------------

    private static final long NOW = 1_800_000_000_000L;
    private static final long DAY = 86_400_000L;

    private static Seen seen(String name, long daysAgo, boolean online) {
        return new Seen(UUID.nameUUIDFromBytes(name.getBytes()), name, NOW - daysAgo * DAY, online);
    }

    @Test
    void everyoneSeenInTheLastThirtyDaysInNameOrder() {
        List<Seen> all = List.of(seen("Zed", 2, false), seen("lilah", 0, true), seen("Dad", 29, false),
                seen("Old", 31, false), seen("Mom", 1, false));
        List<String> names = ChristmasRules.recent(all, NOW, 30, 16).stream().map(Seen::name).toList();
        assertEquals(List.of("Dad", "lilah", "Mom", "Zed"), names, "A to Z (any case), not Old (31 days)");
    }

    @Test
    void theCapKeepsWhoIsOnNowThenTheMostRecent() {
        List<Seen> all = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            all.add(seen("P" + (char) ('a' + i), i, false));
        }
        all.add(seen("Visitor", 300, true)); // on now, not seen for ages before
        List<Seen> out = ChristmasRules.recent(all, NOW, 30, 16);
        assertEquals(16, out.size());
        assertTrue(out.stream().anyMatch(s -> s.name().equals("Visitor")), "whoever is on now always has one");
        assertTrue(out.stream().anyMatch(s -> s.name().equals("Pa")), "the most recent");
        assertFalse(out.stream().anyMatch(s -> s.name().equals("Pt")), "the longest ago drop off");
    }

    @Test
    void noNameNoPresentAndNoOneTwice() {
        Seen a = seen("Lilah", 0, true);
        List<Seen> all = List.of(a, new Seen(a.id(), "Lilah", NOW - DAY, false), new Seen(UUID.randomUUID(), "", NOW,
                true), new Seen(UUID.randomUUID(), null, NOW, true), new Seen(UUID.randomUUID(), "Never", 0, false));
        List<Seen> out = ChristmasRules.recent(all, NOW, 30, 16);
        assertEquals(1, out.size());
        assertTrue(out.getFirst().online(), "the one on now");
        assertEquals(List.of(), ChristmasRules.recent(all, NOW, 30, 0));
    }

    // ---- the lines in chat --------------------------------------------------------------------------------------------

    @Test
    void theLinesWaitForTheMorning() {
        assertFalse(ChristmasRules.morningLine(C, t(2026, 12, 25, 0, 5)), "presents at midnight, the line at 7");
        assertFalse(ChristmasRules.morningLine(C, t(2026, 12, 25, 6, 59)));
        assertTrue(ChristmasRules.morningLine(C, t(2026, 12, 25, 7, 0)));
        assertTrue(ChristmasRules.morningLine(C, t(2026, 12, 25, 18, 0)), "a server started later says it then");
        assertFalse(ChristmasRules.morningLine(C, t(2026, 12, 26, 9, 0)), "Christmas morning only");
        assertTrue(ChristmasRules.presentNudge(C, t(2026, 12, 26, 9, 0)), "but a late visitor hears theirs waits");
        assertFalse(ChristmasRules.presentNudge(C, t(2026, 12, 26, 6, 0)));
        assertTrue(ChristmasRules.santaLine(C, t(2026, 12, 24, 9, 0)));
        assertFalse(ChristmasRules.santaLine(C, t(2026, 12, 24, 8, 0)));
    }

    // ---- an admin's preview ---------------------------------------------------------------------------------------

    @Test
    void aPreviewGoesToTheComingDay() {
        LocalDateTime now = t(2026, 12, 17, 15, 30);
        assertEquals(t(2026, 12, 25, 10, 0), ChristmasRules.previewTarget("12-25", null, now), "10:00 unless told");
        assertEquals(t(2026, 12, 24, 9, 15), ChristmasRules.previewTarget("12-24", "09:15", now));
        assertEquals(t(2027, 1, 1, 10, 0), ChristmasRules.previewTarget("01-01", null, now), "the coming New Year");
        assertEquals(t(2026, 12, 1, 10, 0), ChristmasRules.previewTarget("12-01", null, now), "earlier this month");
        assertEquals(t(2025, 12, 25, 8, 0), ChristmasRules.previewTarget("2025-12-25", "8:00", now));
        assertNull(ChristmasRules.previewTarget("christmas", null, now));
        assertNull(ChristmasRules.previewTarget("12-25", "noon", now));
        assertNull(ChristmasRules.previewTarget("02-29", null, now));
        // in January, "12-25" is the Christmas just gone, not next year's
        assertEquals(t(2026, 12, 25, 10, 0), ChristmasRules.previewTarget("12-25", null, t(2027, 1, 3, 9, 0)));
    }
}
