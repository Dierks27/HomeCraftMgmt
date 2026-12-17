package com.dierks.homecraft.storage;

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
 * Christmas's marks against a real SQLite (0.62.0): a present is opened once a Christmas (the mark is written first,
 * {@code addCounter(..) == 1}, so a second tap, two taps at once or a restart never give a second), the keepsake candy
 * cane likewise, the candy canes to eat are counted by the day; an admin's reset forgets one player's marks (every day's
 * candy canes too) and nobody else's, and nothing outside its prefix (an underscore is no wildcard).
 */
class ChristmasCounterTest {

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
    void aPresentOpensOnceAChristmas() throws Exception {
        String key = ChristmasRules.presentKey("2026");
        assertEquals(0, dao.counter(lilah, key), "still wrapped");
        assertTrue(dao.addCounter(lilah, key, 1) == 1, "opened: the first mark");
        assertFalse(dao.addCounter(lilah, key, 1) == 1, "a second tap is refused");
        assertTrue(dao.counter(lilah, key) > 0, "and read back after a restart");
        assertEquals(0, dao.counter(dad, key), "Dad's is still his to open");
        assertEquals(0, dao.counter(lilah, ChristmasRules.presentKey("2027")), "next Christmas, a new present");
        assertEquals(0, dao.counter(lilah, ChristmasRules.presentKey(ChristmasRules.TEST)), "a try-out is apart");
    }

    @Test
    void theKeepsakeOnceThenAFewCandyCanesADay() throws Exception {
        String keep = ChristmasRules.keepsakeKey("2026");
        long eve = 20811;
        String today = ChristmasRules.canesKey("2026", eve);
        assertEquals(ChristmasRules.Cane.KEEPSAKE, ChristmasRules.cane(dao.counter(lilah, keep) > 0,
                dao.counter(lilah, today), 3));
        assertEquals(1, dao.addCounter(lilah, keep, 1));
        for (int i = 0; i < 3; i++) {
            assertEquals(ChristmasRules.Cane.CANDY, ChristmasRules.cane(true, dao.counter(lilah, today), 3));
            dao.addCounter(lilah, today, 1);
        }
        assertEquals(ChristmasRules.Cane.ENOUGH, ChristmasRules.cane(true, dao.counter(lilah, today), 3));
        assertEquals(ChristmasRules.Cane.CANDY, ChristmasRules.cane(true,
                dao.counter(lilah, ChristmasRules.canesKey("2026", eve + 1)), 3), "tomorrow, more");
    }

    @Test
    void aResetForgetsOnePlayersChristmasOnly() throws Exception {
        dao.addCounter(lilah, ChristmasRules.presentKey("test"), 1);
        dao.addCounter(lilah, ChristmasRules.canesKey("test", 20811), 3);
        dao.addCounter(lilah, ChristmasRules.canesKey("test", 20812), 2);
        dao.addCounter(lilah, "xmas_canes_testing_1", 5); // another prefix's: an underscore matches only itself
        dao.addCounter(dad, ChristmasRules.canesKey("test", 20811), 3);
        assertTrue(dao.clearCounter(lilah, ChristmasRules.presentKey("test")));
        assertFalse(dao.clearCounter(lilah, ChristmasRules.presentKey("test")), "nothing left to forget");
        assertEquals(2, dao.clearCounters(lilah, ChristmasRules.canesPrefix("test")), "every day's candy canes");
        assertEquals(0, dao.counter(lilah, ChristmasRules.canesKey("test", 20812)));
        assertEquals(5, dao.counter(lilah, "xmas_canes_testing_1"), "not one of these");
        assertEquals(3, dao.counter(dad, ChristmasRules.canesKey("test", 20811)), "Dad's are his");
    }
}
