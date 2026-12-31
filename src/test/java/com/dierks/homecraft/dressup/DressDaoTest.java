package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.storage.Database;
import com.dierks.homecraft.storage.TokenDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Wardrobe's rows against a real SQLite: who has which piece, what is on, how far each goal is and who has the
 * unicorn, kept as marks in {@code player_counters} (no table of their own); and a buy that takes the tokens and writes
 * the piece in one transaction, once.
 */
class DressDaoTest {

    private Connection conn;
    private Database db;
    private DressDao dao;
    private TokenDao tokens;
    private final UUID lilah = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @BeforeEach
    void open() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        db = Database.open(conn, Logger.getAnonymousLogger());
        dao = new DressDao(db);
        tokens = new TokenDao(db);
    }

    @AfterEach
    void close() throws Exception {
        conn.close();
    }

    private int balance(UUID player) throws Exception {
        return tokens.get(player).tokens();
    }

    private int ledgerRows(UUID player) throws Exception {
        return tokens.history(player, 100).size();
    }

    @Test
    void aNewPlayerHasNoRows() throws Exception {
        DressDao.Rows rows = dao.load(lilah);
        assertTrue(rows.owned().isEmpty(), "the starters need no row");
        assertTrue(rows.worn().isEmpty());
        assertTrue(rows.goals().isEmpty());
        assertFalse(rows.unicorn());
    }

    @Test
    void aPieceIsGivenAndTakenBack() throws Exception {
        assertTrue(dao.own(lilah, "dress_blue", true));
        assertFalse(dao.own(lilah, "dress_blue", true), "given twice changes nothing");
        assertEquals(Set.of("dress_blue"), dao.load(lilah).owned());
        assertTrue(dao.load(other).owned().isEmpty(), "and it is hers alone");
        dao.wear(lilah, Outfit.of(List.of("dress_blue", "crown_gold")));
        assertEquals(Set.of("dress_blue", "crown_gold"), dao.load(lilah).worn());
        assertTrue(dao.own(lilah, "dress_blue", false));
        assertFalse(dao.own(lilah, "dress_blue", false));
        assertTrue(dao.load(lilah).owned().isEmpty());
        assertEquals(Set.of("crown_gold"), dao.load(lilah).worn(), "what isn't hers any more isn't on either");
    }

    @Test
    void whatIsOnIsExactlyTheOutfit() throws Exception {
        dao.wear(lilah, Outfit.of(List.of("crown_gold", "dress_pink", "shoes_ruby")));
        assertEquals(Set.of("crown_gold", "dress_pink", "shoes_ruby"), dao.load(lilah).worn());
        dao.wear(lilah, Outfit.of(List.of("tiara_star")));
        assertEquals(Set.of("tiara_star"), dao.load(lilah).worn(), "the rows of what came off are gone");
        dao.wear(lilah, Outfit.NONE);
        assertTrue(dao.load(lilah).worn().isEmpty());
        dao.wear(other, Outfit.of(List.of("dress_pink")));
        assertTrue(dao.load(lilah).worn().isEmpty());
        assertEquals(Set.of("dress_pink"), dao.load(other).worn());
    }

    @Test
    void aBuyTakesTheTokensAndWritesThePieceOnce() throws Exception {
        tokens.change(lilah, 100, "ADMIN", "seed", 1L);
        assertEquals(Buy.BOUGHT, dao.buy(lilah, "dress_blue", 40, "Wardrobe: Snow Dress", 2L));
        assertEquals(60, balance(lilah));
        assertEquals(Set.of("dress_blue"), dao.load(lilah).owned());
        // a second tap, a second menu, a click that arrived twice: nothing more is charged
        assertEquals(Buy.OWNED, dao.buy(lilah, "dress_blue", 40, "Wardrobe: Snow Dress", 3L));
        assertEquals(60, balance(lilah), "charged once");
        assertEquals(2, ledgerRows(lilah), "the seed and one spend in the ledger");
        TokenDao.LedgerRow spend = tokens.history(lilah, 1).get(0);
        assertEquals(-40, spend.delta());
        assertEquals("PRIZE", spend.source(), "a spend of tokens on a prize, as the Prize Counter's are");
        assertEquals("Wardrobe: Snow Dress", spend.detail());
    }

    @Test
    void aBuySheCantAffordChangesNothing() throws Exception {
        tokens.change(lilah, 30, "ADMIN", "seed", 1L);
        assertEquals(Buy.SHORT, dao.buy(lilah, "dress_rainbow", 80, "Wardrobe: Rainbow Dress", 2L));
        assertEquals(30, balance(lilah));
        assertTrue(dao.load(lilah).owned().isEmpty(), "no piece without its price");
        assertEquals(1, ledgerRows(lilah));
        assertEquals(Buy.SHORT, dao.buy(other, "dress_blue", 40, "x", 2L), "nobody with no tokens at all");
        assertTrue(dao.load(other).owned().isEmpty());
    }

    @Test
    void theUnicornIsBoughtOnceToo() throws Exception {
        tokens.change(lilah, 200, "ADMIN", "seed", 1L);
        assertEquals(Buy.SHORT, dao.buyUnicorn(other, 150, 2L));
        assertEquals(Buy.BOUGHT, dao.buyUnicorn(lilah, 150, 2L));
        assertEquals(Buy.OWNED, dao.buyUnicorn(lilah, 150, 3L));
        assertEquals(50, balance(lilah));
        assertTrue(dao.load(lilah).unicorn());
        assertFalse(dao.load(other).unicorn());
        assertTrue(dao.unicorn(lilah, false), "an admin takes it back");
        assertFalse(dao.unicorn(lilah, false));
        assertFalse(dao.load(lilah).unicorn());
        assertTrue(dao.unicorn(other, true), "and gives one");
        assertFalse(dao.unicorn(other, true));
        assertTrue(dao.load(other).unicorn());
        assertEquals(50, balance(lilah), "a give or a take moves no tokens");
    }

    /** Until it has come to her once it comes by itself, whenever and however often she joins in between. */
    @Test
    void theUnicornComesByItselfUntilItHasComeOnce() throws Exception {
        dao.unicorn(lilah, true);
        dao.unicorn(other, true);
        assertFalse(dao.load(lilah).met());
        dao.met(lilah);
        dao.met(lilah);
        assertTrue(dao.load(lilah).met());
        assertTrue(dao.load(lilah).unicorn());
        assertFalse(dao.load(other).met(), "his is still a surprise");
        dao.unicorn(lilah, false);
        assertFalse(dao.load(lilah).met(), "a new one would be a surprise again");
    }

    /** The colour of its wings is one row more, each owner's own; the first white ones need none. */
    @Test
    void theColourOfItsWingsIsKept() throws Exception {
        dao.unicorn(lilah, true);
        dao.unicorn(other, true);
        assertEquals(0, dao.load(lilah).wings(), "white, as they come");
        dao.wings(lilah, 7);
        dao.wings(lilah, 17);
        assertEquals(17, dao.load(lilah).wings());
        assertEquals(0, dao.load(other).wings(), "his are his own");
        dao.met(lilah);
        dao.wear(lilah, Outfit.NONE);
        assertEquals(17, dao.load(lilah).wings(), "nothing else touches them");
        dao.wings(lilah, 0);
        assertEquals(0, dao.load(lilah).wings(), "washed");
        dao.wings(lilah, 3);
        dao.unicorn(lilah, false);
        dao.unicorn(lilah, true);
        assertEquals(0, dao.load(lilah).wings(), "a new unicorn comes in white");
    }

    @Test
    void theirPageIsRemembered() throws Exception {
        assertEquals(WardrobePage.PRINCESS, dao.load(lilah).page(), "no row: the princess's page");
        dao.page(other, WardrobePage.GENTLEMAN);
        assertEquals(WardrobePage.GENTLEMAN, dao.load(other).page());
        assertEquals(WardrobePage.PRINCESS, dao.load(lilah).page(), "his page is not hers");
        dao.wear(other, Outfit.of(List.of("suit_tuxedo")));
        assertEquals(WardrobePage.GENTLEMAN, dao.load(other).page(), "a change of clothes keeps it");
        dao.page(other, WardrobePage.PRINCESS);
        assertEquals(WardrobePage.PRINCESS, dao.load(other).page());
    }

    @Test
    void aGoalCountsUp() throws Exception {
        assertEquals(3, dao.addGoal(lilah, Goal.FLOWERS, 3));
        assertEquals(10, dao.addGoal(lilah, Goal.FLOWERS, 7));
        assertEquals(1, dao.addGoal(lilah, Goal.MIRROR, 1));
        assertEquals(Map.of(Goal.FLOWERS, 10L, Goal.MIRROR, 1L), dao.load(lilah).goals());
        assertTrue(dao.load(other).goals().isEmpty());
    }

    @Test
    void theRowsAreMarksInPlayerCountersUnderTheirOwnPrefixes() throws Exception {
        tokens.change(lilah, 500, "ADMIN", "seed", 1L);
        dao.own(lilah, "wings_fairy", true);
        dao.wear(lilah, Outfit.of(List.of("wings_fairy")));
        dao.addGoal(lilah, Goal.JUMPS, 5);
        dao.buyUnicorn(lilah, 150, 2L);
        // somebody else's counters (an achievement's) are never read as dress-up's or touched by it
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO player_counters(player, counter, value) VALUES(?,?,?)")) {
            ps.setString(1, lilah.toString());
            ps.setString(2, "fish_caught");
            ps.setLong(3, 12);
            ps.executeUpdate();
        }
        Set<String> keys = new java.util.TreeSet<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT counter FROM player_counters WHERE player = ?")) {
            ps.setString(1, lilah.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(rs.getString(1));
                }
            }
        }
        assertEquals(Set.of("dressup:own:wings_fairy", "dressup:wear:wings_fairy", "dressup:goal:jumps",
                "unicorn:own", "fish_caught"), keys);
        dao.wear(lilah, Outfit.NONE);
        DressDao.Rows rows = dao.load(lilah);
        assertEquals(Set.of("wings_fairy"), rows.owned());
        assertEquals(Map.of(Goal.JUMPS, 5L), rows.goals());
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT value FROM player_counters WHERE player = ? AND counter = 'fish_caught'")) {
            ps.setString(1, lilah.toString());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(12, rs.getLong(1));
            }
        }
    }
}
