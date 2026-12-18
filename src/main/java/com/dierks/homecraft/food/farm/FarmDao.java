package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.storage.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 0.63.0: the {@code farm_plants} table (schema v44): every growing plant, one row each at the block over its farmland.
 * Written only when a plant is planted, fed bone meal, picked or gone; never while it grows (its stage is worked out
 * from the clock, {@link Growth}). A row that can't be read (a crop this build doesn't know) is skipped and left alone.
 */
public final class FarmDao {

    private final Database database;

    public FarmDao(Database database) {
        this.database = database;
    }

    private Connection conn() {
        return database.connection();
    }

    /** Insert or replace a plant. */
    public void save(Plant p) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO farm_plants(world, x, y, z, crop, stage, since, planter, planted_at) "
                            + "VALUES(?,?,?,?,?,?,?,?,?) "
                            + "ON CONFLICT(world, x, y, z) DO UPDATE SET crop = excluded.crop, "
                            + "stage = excluded.stage, since = excluded.since, planter = excluded.planter, "
                            + "planted_at = excluded.planted_at")) {
                ps.setString(1, p.world());
                ps.setInt(2, p.x());
                ps.setInt(3, p.y());
                ps.setInt(4, p.z());
                ps.setString(5, p.crop().id());
                ps.setInt(6, p.stage());
                ps.setLong(7, p.since());
                ps.setString(8, p.planter() == null ? "" : p.planter().toString());
                ps.setLong(9, p.plantedAt());
                ps.executeUpdate();
            }
        }
    }

    /** Forget the plant at a place; true when there was one. */
    public boolean delete(Plant.Pos pos) throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM farm_plants WHERE world = ? AND x = ? AND y = ? AND z = ?")) {
                ps.setString(1, pos.world());
                ps.setInt(2, pos.x());
                ps.setInt(3, pos.y());
                ps.setInt(4, pos.z());
                return ps.executeUpdate() > 0;
            }
        }
    }

    /** Every plant on the server (a few hundred rows at most), skipping any that can't be read. */
    public List<Plant> all() throws SQLException {
        Connection c = conn();
        synchronized (c) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT world, x, y, z, crop, stage, since, planter, planted_at FROM farm_plants");
                 ResultSet rs = ps.executeQuery()) {
                List<Plant> out = new ArrayList<>();
                while (rs.next()) {
                    Crop crop = Crop.byProduce(rs.getString("crop"));
                    if (crop == null) {
                        continue;
                    }
                    UUID planter = null;
                    String who = rs.getString("planter");
                    if (who != null && !who.isEmpty()) {
                        try {
                            planter = UUID.fromString(who);
                        } catch (IllegalArgumentException ignored) {
                            // unknown planter: the plant still grows
                        }
                    }
                    out.add(new Plant(rs.getString("world"), rs.getInt("x"), rs.getInt("y"), rs.getInt("z"), crop,
                            rs.getInt("stage"), rs.getLong("since"), planter, rs.getLong("planted_at")));
                }
                return out;
            }
        }
    }
}
