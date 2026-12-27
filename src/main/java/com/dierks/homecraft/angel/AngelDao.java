package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.storage.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The {@code snow_angels} table (schema v45): one row for each angel in the snow. Written when one is made, once for every
 * minute that it snows on it, and gone with it. A row that can't be read is left alone.
 */
public final class AngelDao {

    private final Database database;

    public AngelDao(Database database) {
        this.database = database;
    }

    private Connection conn() {
        return database.connection();
    }

    /** Keep a new angel. @return it with its number */
    public Angel add(Angel a) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO snow_angels(world, x, y, z, yaw, size, owner, dress,"
                    + " made, snowed, snow) VALUES(?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                Spot s = a.spot();
                ps.setString(1, a.world());
                ps.setDouble(2, s.x());
                ps.setDouble(3, s.y());
                ps.setDouble(4, s.z());
                ps.setDouble(5, s.yaw());
                ps.setDouble(6, s.size());
                ps.setString(7, a.owner().toString());
                ps.setInt(8, a.dress() ? 1 : 0);
                ps.setLong(9, a.made());
                ps.setInt(10, a.snowed());
                ps.setString(11, a.snow());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    return rs.next() ? a.withId(rs.getLong(1)) : a;
                }
            }
        }
    }

    /** How long it has snowed on one. */
    public void snowed(long id, int seconds) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement("UPDATE snow_angels SET snowed = ? WHERE id = ?")) {
                ps.setInt(1, seconds);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
        }
    }

    public void delete(long id) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM snow_angels WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        }
    }

    /** Every angel, the oldest first. */
    public List<Angel> all() throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement("SELECT id, world, x, y, z, yaw, size, owner, dress, made, snowed,"
                    + " snow FROM snow_angels ORDER BY made, id"); ResultSet rs = ps.executeQuery()) {
                List<Angel> out = new ArrayList<>();
                while (rs.next()) {
                    UUID owner;
                    try {
                        owner = UUID.fromString(rs.getString("owner"));
                    } catch (IllegalArgumentException e) {
                        continue;
                    }
                    out.add(new Angel(rs.getLong("id"), rs.getString("world"), new Spot(rs.getDouble("x"), rs.getDouble("y"),
                            rs.getDouble("z"), (float) rs.getDouble("yaw"), rs.getDouble("size")), owner,
                            rs.getInt("dress") != 0, rs.getLong("made"), rs.getInt("snowed"), rs.getString("snow")));
                }
                return out;
            }
        }
    }
}
