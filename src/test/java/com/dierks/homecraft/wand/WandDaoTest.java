package com.dierks.homecraft.wand;

import com.dierks.homecraft.storage.Database;
import com.dierks.homecraft.wand.Spell.Quest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A player's spell book against a real in-memory SQLite ({@code player_counters}, no table of its own): what is
 * learned, how far the next quest has got and the chosen spell all come back after a restart; a reset forgets the wand
 * and nothing else; one player's book is never another's.
 */
class WandDaoTest {

    private static final Predicate<Spell> ALL = s -> true;

    private Connection conn;
    private Database database;
    private WandDao dao;

    @BeforeEach
    void open() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        database = Database.open(conn, Logger.getAnonymousLogger());
        dao = new WandDao(database);
    }

    @AfterEach
    void close() throws Exception {
        conn.close();
    }

    private void counter(UUID player, String key, long value) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO player_counters(player, counter, value) VALUES(?,?,?)")) {
            ps.setString(1, player.toString());
            ps.setString(2, key);
            ps.setLong(3, value);
            ps.executeUpdate();
        }
    }

    private long count(UUID player) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM player_counters WHERE player = ?")) {
            ps.setString(1, player.toString());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    @Test
    void aPlayerWithNothingStoredHasANewBook() throws Exception {
        WandBook book = dao.book(UUID.randomUUID());
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.DANCE), book.known(ALL));
        assertSame(Spell.BLOOM, book.next(ALL));
        assertEquals(Map.of(), dao.load(UUID.randomUUID()));
    }

    @Test
    void progressAndUnlocksSurviveARestart() throws Exception {
        UUID lilah = UUID.randomUUID();
        // the service's own steps: count a cast, keep the count; the last one learns the spell
        WandBook book = dao.book(lilah);
        for (int i = 0; i < 4; i++) {
            WandBook.Credit c = book.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL);
            dao.set(lilah, WandBook.questKey(c.spell()), c.progress());
        }
        WandBook back = new WandDao(database).book(lilah);
        assertEquals(4, back.progress(Spell.BLOOM), "the quest carries on where it was");
        assertFalse(back.knows(Spell.BLOOM));
        for (int i = 4; i < Spell.BLOOM.quest().goal(); i++) {
            WandBook.Credit c = back.credit(Quest.Kind.CAST, Spell.SPARKLE, 1, ALL);
            if (c.learned()) {
                dao.learned(lilah, c.spell());
            } else {
                dao.set(lilah, WandBook.questKey(c.spell()), c.progress());
            }
        }
        dao.set(lilah, WandBook.SELECTED, Spell.BLOOM.number());
        WandBook again = new WandDao(database).book(lilah);
        assertTrue(again.knows(Spell.BLOOM), "learned for good");
        assertSame(Spell.BLOOM, again.selected(ALL), "and still on the wand");
        assertSame(Spell.BUTTERFLIES, again.next(ALL));
        assertEquals(Map.of(WandBook.learnedKey(Spell.BLOOM), 1L, WandBook.SELECTED, (long) Spell.BLOOM.number()),
                dao.load(lilah), "the finished quest's count is gone, the mark stays");
    }

    @Test
    void settingAgainReplaces() throws Exception {
        UUID who = UUID.randomUUID();
        dao.set(who, WandBook.questKey(Spell.FLOAT), 3);
        dao.set(who, WandBook.questKey(Spell.FLOAT), 7);
        assertEquals(Map.of(WandBook.questKey(Spell.FLOAT), 7L), dao.load(who));
    }

    @Test
    void aResetForgetsTheWandAndNothingElse() throws Exception {
        UUID lilah = UUID.randomUUID();
        UUID dad = UUID.randomUUID();
        dao.learned(lilah, Spell.BLOOM);
        dao.learned(lilah, Spell.GIANT);
        dao.set(lilah, WandBook.questKey(Spell.BUTTERFLIES), 2);
        dao.set(lilah, WandBook.SELECTED, Spell.GIANT.number());
        dao.learned(dad, Spell.FLOAT);
        // other counters of hers: an achievement's, and ones that only look like the wand's
        counter(lilah, "fish_caught", 12);
        counter(lilah, "wander:steps", 5);
        counter(lilah, "wandXspell", 3);
        Map<String, Long> hers = dao.load(lilah);
        assertEquals(4, hers.size(), "only the wand's own: " + hers);
        assertEquals(4, dao.reset(lilah));
        assertEquals(Map.of(), dao.load(lilah));
        assertEquals(3, count(lilah), "the rest of her counters are untouched");
        WandBook book = dao.book(lilah);
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.DANCE), book.known(ALL),
                "back to the starting spells");
        assertTrue(dao.book(dad).knows(Spell.FLOAT), "and nobody else's book changed");
        assertEquals(0, dao.reset(lilah), "nothing left to forget");
    }
}
