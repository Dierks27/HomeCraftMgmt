package com.dierks.homecraft.wand;

import com.dierks.homecraft.storage.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The spell books in the database: {@code player_counters} (the table the achievements, the candy and Christmas keep
 * their marks in), every key under {@link WandBook#PREFIX}. No table of its own, so no schema step: a learned spell is
 * {@code wand:learned:<id>} = 1, a quest's progress {@code wand:quest:<id>}, the chosen spell {@code wand:spell}. An
 * account move ({@code /hcm account move}) carries them with the other counters.
 */
public final class WandDao {

    private final Database database;

    public WandDao(Database database) {
        this.database = database;
    }

    private Connection conn() {
        return database.connection();
    }

    private static String like() {
        return WandBook.PREFIX.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /** Every wand counter of {@code player}, by key. */
    public Map<String, Long> load(UUID player) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT counter, value FROM player_counters WHERE player = ? AND counter LIKE ? ESCAPE '\\'")) {
                ps.setString(1, player.toString());
                ps.setString(2, like());
                try (ResultSet rs = ps.executeQuery()) {
                    Map<String, Long> out = new HashMap<>();
                    while (rs.next()) {
                        out.put(rs.getString(1), rs.getLong(2));
                    }
                    return out;
                }
            }
        }
    }

    /** {@code player}'s book as stored (a player with nothing stored has a new one). */
    public WandBook book(UUID player) throws SQLException {
        return WandBook.of(load(player));
    }

    /** Set one counter to {@code value}. */
    public void set(UUID player, String key, long value) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO player_counters(player, counter, value) VALUES(?,?,?) "
                            + "ON CONFLICT(player, counter) DO UPDATE SET value = excluded.value")) {
                ps.setString(1, player.toString());
                ps.setString(2, key);
                ps.setLong(3, value);
                ps.executeUpdate();
            }
        }
    }

    /** {@code spell} is learned: its mark set, its quest's count forgotten. */
    public void learned(UUID player, Spell spell) throws SQLException {
        set(player, WandBook.learnedKey(spell), 1);
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM player_counters WHERE player = ? AND counter = ?")) {
                ps.setString(1, player.toString());
                ps.setString(2, WandBook.questKey(spell));
                ps.executeUpdate();
            }
        }
    }

    /** Forget everything of the wand for {@code player} (back to the starting spells); how many rows there were. */
    public int reset(UUID player) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM player_counters WHERE player = ? AND counter LIKE ? ESCAPE '\\'")) {
                ps.setString(1, player.toString());
                ps.setString(2, like());
                return ps.executeUpdate();
            }
        }
    }
}
