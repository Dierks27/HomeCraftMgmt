package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.storage.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What the castle keeps of each player, in {@code player_counters} under {@value CastleLevels#PREFIX}. */
final class CastleDao implements CastleLevels.Store {

    private final Database database;

    CastleDao(Database database) {
        this.database = database;
    }

    @Override
    public Map<String, Long> load(UUID player) throws SQLException {
        Connection c = database.connection();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT counter, value FROM player_counters WHERE player = ? AND counter LIKE ?")) {
                ps.setString(1, player.toString());
                ps.setString(2, CastleLevels.PREFIX + "%");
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

    @Override
    public void set(UUID player, String key, long value) throws SQLException {
        Connection c = database.connection();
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
}
