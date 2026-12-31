package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.storage.Database;
import com.dierks.homecraft.storage.TokenDao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The Wardrobe's rows, in {@code player_counters} like the holidays' marks (no schema change):
 * <ul>
 *   <li>{@code dressup:own:<piece>} = 1: the piece is theirs (a starter needs no row);</li>
 *   <li>{@code dressup:wear:<piece>} = 1: they have it on (at most one of a kind, kept so by {@link #wear});</li>
 *   <li>{@code dressup:goal:<goal>}: how far a picture goal is;</li>
 *   <li>{@code dressup:page}: the Wardrobe's page they used last ({@link WardrobePage}; no row: the princess's);</li>
 *   <li>{@code unicorn:own} = 1: the unicorn is theirs;</li>
 *   <li>{@code unicorn:met} = 1: it has come to them once (until then it comes by itself, as a surprise);</li>
 *   <li>{@code unicorn:wings}: the colour of its wings ({@code unicorn.WingColour#number}; no row: the first white ones).</li>
 * </ul>
 * A buy writes the piece's row and takes the tokens in one transaction ({@link #buy}), so a second click finds the row
 * and is refused before any charge. Runs on the main thread against the plugin's one connection, like every DAO.
 */
public final class DressDao {

    static final String OWN = "dressup:own:";
    static final String WEAR = "dressup:wear:";
    static final String GOAL = "dressup:goal:";
    static final String PAGE = "dressup:page";
    /** The unicorn's row. */
    public static final String UNICORN = "unicorn:own";
    /** The row of a player whose unicorn has come to them. */
    public static final String MET = "unicorn:met";
    /** The row of its wings' colour. */
    public static final String WINGS = "unicorn:wings";

    private final Database database;
    private final TokenDao tokens;

    public DressDao(Database database) {
        this.database = database;
        this.tokens = new TokenDao(database);
    }

    /** One player's rows. */
    public record Rows(Set<String> owned, Set<String> worn, Map<Goal, Long> goals, boolean unicorn,
                       boolean met, WardrobePage page, long wings) {
    }

    /** Everything of {@code player}'s. */
    public Rows load(UUID player) throws SQLException {
        Connection c = database.connection();
        synchronized (c) {
            Set<String> owned = new TreeSet<>();
            Set<String> worn = new TreeSet<>();
            Map<Goal, Long> goals = new LinkedHashMap<>();
            boolean unicorn = false;
            boolean met = false;
            long wings = 0;
            WardrobePage page = WardrobePage.PRINCESS;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT counter, value FROM player_counters WHERE player = ? AND (counter LIKE 'dressup:%'"
                            + " OR counter IN (?, ?, ?))")) {
                ps.setString(1, player.toString());
                ps.setString(2, UNICORN);
                ps.setString(3, MET);
                ps.setString(4, WINGS);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String key = rs.getString(1);
                        long value = rs.getLong(2);
                        if (key.equals(UNICORN)) {
                            unicorn = value > 0;
                        } else if (key.equals(MET)) {
                            met = value > 0;
                        } else if (key.equals(WINGS)) {
                            wings = value;
                        } else if (key.equals(PAGE)) {
                            page = WardrobePage.of(value);
                        } else if (key.startsWith(OWN) && value > 0) {
                            owned.add(key.substring(OWN.length()));
                        } else if (key.startsWith(WEAR) && value > 0) {
                            worn.add(key.substring(WEAR.length()));
                        } else if (key.startsWith(GOAL)) {
                            Goal g = Goal.of(key.substring(GOAL.length()));
                            if (g != null) {
                                goals.put(g, value);
                            }
                        }
                    }
                }
            }
            return new Rows(owned, worn, goals, unicorn, met, page, wings);
        }
    }

    /** Give (or take back) a piece: its row written or deleted. @return whether anything changed */
    public boolean own(UUID player, String piece, boolean owned) throws SQLException {
        return database.transaction(c -> {
            boolean had = get(c, player, OWN + piece) > 0;
            if (had == owned) {
                return false;
            }
            if (owned) {
                set(c, player, OWN + piece, 1);
            } else {
                delete(c, player, OWN + piece);
                delete(c, player, WEAR + piece); // what isn't theirs isn't on either
            }
            return true;
        });
    }

    /**
     * Buy {@code piece} for {@code price} tokens: the row and the tokens in one transaction. {@link Buy#OWNED} when the
     * row is there already and {@link Buy#SHORT} when the tokens aren't (nothing written either way).
     */
    public Buy buy(UUID player, String piece, int price, String detail, long now) throws SQLException {
        return database.transaction(c -> {
            if (get(c, player, OWN + piece) > 0) {
                return Buy.OWNED;
            }
            if (tokens.change(player, -price, "PRIZE", detail, now) == TokenDao.REFUSED) {
                return Buy.SHORT;
            }
            set(c, player, OWN + piece, 1);
            return Buy.BOUGHT;
        });
    }

    /** The unicorn, bought the same way: {@link #UNICORN}'s row and the tokens in one transaction. */
    public Buy buyUnicorn(UUID player, int price, long now) throws SQLException {
        return database.transaction(c -> {
            if (get(c, player, UNICORN) > 0) {
                return Buy.OWNED;
            }
            if (tokens.change(player, -price, "PRIZE", "Wardrobe: Unicorn", now) == TokenDao.REFUSED) {
                return Buy.SHORT;
            }
            set(c, player, UNICORN, 1);
            return Buy.BOUGHT;
        });
    }

    /** Give (or take back) the unicorn. @return whether anything changed */
    public boolean unicorn(UUID player, boolean owned) throws SQLException {
        return database.transaction(c -> {
            boolean had = get(c, player, UNICORN) > 0;
            if (had == owned) {
                return false;
            }
            if (owned) {
                set(c, player, UNICORN, 1);
            } else {
                delete(c, player, UNICORN);
                delete(c, player, MET); // a new one is a surprise again
                delete(c, player, WINGS); // and white
            }
            return true;
        });
    }

    /** Remember that {@code player}'s unicorn has come to them. */
    public void met(UUID player) throws SQLException {
        database.transaction(c -> {
            set(c, player, MET, 1);
            return null;
        });
    }

    /** The colour of {@code player}'s unicorn's wings from now on (0: the first white ones, which need no row). */
    public void wings(UUID player, long colour) throws SQLException {
        database.transaction(c -> {
            if (colour == 0) {
                delete(c, player, WINGS);
            } else {
                set(c, player, WINGS, colour);
            }
            return null;
        });
    }

    /** Write what is on: exactly {@code outfit}'s pieces, every other {@code wear} row of the player gone. */
    public void wear(UUID player, Outfit outfit) throws SQLException {
        database.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM player_counters WHERE player = ? AND counter LIKE 'dressup:wear:%'")) {
                ps.setString(1, player.toString());
                ps.executeUpdate();
            }
            for (String id : outfit.ids()) {
                set(c, player, WEAR + id, 1);
            }
            return null;
        });
    }

    /** Remember the Wardrobe's page {@code player} turned to. */
    public void page(UUID player, WardrobePage page) throws SQLException {
        database.transaction(c -> {
            set(c, player, PAGE, page.ordinal());
            return null;
        });
    }

    /** Add to a goal's count. @return the new count */
    public long addGoal(UUID player, Goal goal, long by) throws SQLException {
        return database.transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO player_counters(player, counter, value) VALUES(?,?,?) "
                            + "ON CONFLICT(player, counter) DO UPDATE SET value = value + excluded.value")) {
                ps.setString(1, player.toString());
                ps.setString(2, GOAL + goal.id());
                ps.setLong(3, by);
                ps.executeUpdate();
            }
            return get(c, player, GOAL + goal.id());
        });
    }

    private static long get(Connection c, UUID player, String counter) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT value FROM player_counters WHERE player = ? AND counter = ?")) {
            ps.setString(1, player.toString());
            ps.setString(2, counter);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    private static void set(Connection c, UUID player, String counter, long value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO player_counters(player, counter, value) VALUES(?,?,?) "
                        + "ON CONFLICT(player, counter) DO UPDATE SET value = excluded.value")) {
            ps.setString(1, player.toString());
            ps.setString(2, counter);
            ps.setLong(3, value);
            ps.executeUpdate();
        }
    }

    private static void delete(Connection c, UUID player, String counter) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM player_counters WHERE player = ? AND counter = ?")) {
            ps.setString(1, player.toString());
            ps.setString(2, counter);
            ps.executeUpdate();
        }
    }
}
