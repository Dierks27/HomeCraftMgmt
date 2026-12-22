package com.dierks.homecraft.storage;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import com.dierks.homecraft.arcade.christmas.ChristmasRules;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The little Christmas events' marks against the real database (0.66.0): the Elf is found once a local day and again
 * the next; the reindeer are one number that fills in a bit at a time and is read back after a restart; Rudolph's Red
 * Nose and Santa's thank-you are marked once a Christmas; what was left on the plate is kept as its code; a try-out's
 * marks are apart from the real ones, so a preview spends nothing real; an admin's reset forgets one player's alone,
 * and never the real treat they left for Santa.
 */
class ChristmasFunCounterTest {

    private Connection conn;
    private AchievementDao dao;
    private final UUID lilah = UUID.randomUUID();
    private final UUID dad = UUID.randomUUID();

    @BeforeEach
    void open() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        dao = new AchievementDao(Database.open(conn, Logger.getAnonymousLogger()));
    }

    @AfterEach
    void close() throws Exception {
        conn.close();
    }

    @Test
    void theElfIsFoundOnceADay() throws Exception {
        long today = 20810;
        String key = ChristmasFun.elfKey("2026", today);
        assertEquals(0, dao.counter(lilah, key), "not found yet");
        assertEquals(1, dao.addCounter(lilah, key, 1), "found: the first mark gives the treat");
        assertTrue(dao.addCounter(lilah, key, 1) != 1, "a second tap is only a wave");
        assertEquals(0, dao.counter(dad, key), "Dad still has his to find");
        assertEquals(0, dao.counter(lilah, ChristmasFun.elfKey("2026", today + 1)), "tomorrow it is hidden again");
        assertEquals(0, dao.counter(lilah, ChristmasFun.elfKey(ChristmasRules.TEST, today)), "a try-out is apart");
    }

    @Test
    void theReindeerFillInOneAtATimeAndAreKept() throws Exception {
        String key = ChristmasFun.reindeerKey("2026");
        long mask = dao.counter(lilah, key);
        assertEquals(0, ChristmasFun.count(mask));
        for (int n : new int[]{3, 0, 7}) {
            assertFalse(ChristmasFun.found(dao.counter(lilah, key), n));
            mask = dao.addCounter(lilah, key, 1L << n);
            assertTrue(ChristmasFun.found(mask, n));
        }
        assertEquals(3, ChristmasFun.count(dao.counter(lilah, key)), "read back, as after a restart");
        assertTrue(ChristmasFun.found(dao.counter(lilah, key), 3), "found ones are never added again");
        for (int n = 0; n < ChristmasFun.REINDEER; n++) {
            if (!ChristmasFun.found(dao.counter(lilah, key), n)) {
                dao.addCounter(lilah, key, 1L << n);
            }
        }
        assertTrue(ChristmasFun.all(dao.counter(lilah, key)), "all eight");
        assertEquals(ChristmasFun.ALL_FOUND, dao.counter(lilah, key));
        String done = ChristmasFun.reindeerDoneKey("2026");
        assertEquals(1, dao.addCounter(lilah, done, 1), "the nose, once");
        assertTrue(dao.addCounter(lilah, done, 1) != 1, "never twice");
        assertEquals(0, dao.counter(dad, key), "Dad's hunt is his own");
        assertEquals(0, dao.counter(lilah, ChristmasFun.reindeerKey("2027")), "next Christmas, all hidden again");
    }

    @Test
    void aTreatIsLeftOnceAndThankedOnce() throws Exception {
        String left = ChristmasFun.cookieKey("2026");
        String thanks = ChristmasFun.thanksKey("2026");
        long code = ChristmasFun.treatCode("COOKIE", "chocolate_milk", false, false);
        assertEquals(code, dao.addCounter(lilah, left, code), "left: its code is kept, so the plate shows it");
        assertEquals(code, dao.counter(lilah, left), "and read back after a restart");
        assertEquals("HONEY_BOTTLE", ChristmasFun.treatLook(dao.counter(lilah, left)));
        assertEquals(0, dao.counter(dad, left), "Dad left nothing: no thank-you for him");
        assertEquals(1, dao.addCounter(lilah, thanks, 1), "thanked on Christmas morning");
        assertTrue(dao.addCounter(lilah, thanks, 1) != 1, "once");
    }

    @Test
    void aPreviewSpendsNothingReal() throws Exception {
        String test = ChristmasRules.edition(true, java.time.LocalDate.of(2026, 12, 25));
        assertEquals(ChristmasRules.TEST, test);
        dao.addCounter(lilah, ChristmasFun.elfKey(test, 20813), 1);
        dao.addCounter(lilah, ChristmasFun.reindeerKey(test), ChristmasFun.ALL_FOUND);
        dao.addCounter(lilah, ChristmasFun.reindeerDoneKey(test), 1);
        dao.addCounter(lilah, ChristmasFun.cookieKey(test), ChristmasFun.COOKIE);
        dao.addCounter(lilah, ChristmasFun.thanksKey(test), 1);
        String real = ChristmasRules.edition(false, java.time.LocalDate.of(2026, 12, 25));
        assertEquals("2026", real);
        assertEquals(0, dao.counter(lilah, ChristmasFun.elfKey(real, 20813)), "the real Elf is still hers to find");
        assertEquals(0, dao.counter(lilah, ChristmasFun.reindeerKey(real)));
        assertEquals(0, dao.counter(lilah, ChristmasFun.reindeerDoneKey(real)), "the real nose is not spent");
        assertEquals(0, dao.counter(lilah, ChristmasFun.cookieKey(real)));
        assertEquals(0, dao.counter(lilah, ChristmasFun.thanksKey(real)), "nor the real thank-you");
        assertFalse(ChristmasFun.elfRef(test, 20813).equals(ChristmasFun.elfRef(real, 20813)));
    }

    @Test
    void aResetForgetsOnePlayersOnly() throws Exception {
        for (UUID who : new UUID[]{lilah, dad}) {
            dao.addCounter(who, ChristmasFun.elfKey("2026", 20810), 1);
            dao.addCounter(who, ChristmasFun.elfKey("2026", 20811), 1);
            dao.addCounter(who, ChristmasFun.reindeerKey("2026"), 5);
            dao.addCounter(who, ChristmasFun.cookieKey("2026"), ChristmasFun.MILK);
        }
        assertEquals(2, dao.clearCounters(lilah, ChristmasFun.elfPrefix("2026")), "every day's find");
        assertTrue(dao.clearCounter(lilah, ChristmasFun.reindeerKey("2026")));
        assertEquals(0, dao.counter(lilah, ChristmasFun.reindeerKey("2026")));
        assertEquals(5, dao.counter(dad, ChristmasFun.reindeerKey("2026")), "Dad's are his");
        assertEquals(1, dao.counter(dad, ChristmasFun.elfKey("2026", 20811)));
        assertEquals(ChristmasFun.MILK, dao.counter(dad, ChristmasFun.cookieKey("2026")));
    }

    @Test
    void aResetKeepsTheRealTreatAndLetsThemBeThankedAgain() throws Exception {
        // she left a real treat and was thanked; in a preview she left one and was thanked as a try-out
        for (String ed : new String[]{"2026", ChristmasRules.TEST}) {
            dao.addCounter(lilah, ChristmasFun.cookieKey(ed), ChristmasFun.COOKIE);
            dao.addCounter(lilah, ChristmasFun.thanksKey(ed), 1);
        }
        // /hcm christmas reset, as ChristmasFunService.reset does it for each edition
        for (String ed : new String[]{"2026", ChristmasRules.TEST}) {
            if (ChristmasFun.resetForgetsTreat(ed)) {
                dao.clearCounter(lilah, ChristmasFun.cookieKey(ed));
            }
            dao.clearCounter(lilah, ChristmasFun.thanksKey(ed));
        }
        assertEquals(ChristmasFun.COOKIE, dao.counter(lilah, ChristmasFun.cookieKey("2026")),
                "the real treat stays: from Christmas morning the plate takes no more, so it could never be put back");
        assertEquals(0, dao.counter(lilah, ChristmasFun.thanksKey("2026")), "the thank-you can be had again");
        assertEquals(1, dao.addCounter(lilah, ChristmasFun.thanksKey("2026"), 1), "and it is, once");
        assertEquals(0, dao.counter(lilah, ChristmasFun.cookieKey(ChristmasRules.TEST)), "a try-out's treat is cleared");
        assertEquals(0, dao.counter(lilah, ChristmasFun.thanksKey(ChristmasRules.TEST)));
    }
}
