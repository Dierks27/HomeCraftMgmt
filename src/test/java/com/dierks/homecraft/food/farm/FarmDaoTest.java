package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.storage.Database;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, the {@code farm_plants} table (schema v44) against a real in-memory SQLite: a plant comes back exactly as saved
 * (a restart), saving again replaces it, a plant is forgotten by its place only, and a row of a crop this build doesn't
 * know (or an unreadable planter) never stops the rest from loading.
 */
class FarmDaoTest {

    private Connection conn;
    private FarmDao dao;

    @BeforeEach
    void open() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        dao = new FarmDao(Database.open(conn, Logger.getAnonymousLogger()));
    }

    @AfterEach
    void close() throws Exception {
        conn.close();
    }

    private static List<Plant> sorted(List<Plant> in) {
        return in.stream().sorted(Comparator.comparing(p -> p.pos().toString())).toList();
    }

    @Test
    void plantsComeBackExactlyAsSaved() throws Exception {
        UUID who = UUID.randomUUID();
        Plant a = Plant.planted("world", 1, 64, 2, Crop.TOMATO, who, 1_000L);
        Plant b = new Plant("world_nether", -5, 70, 9, Crop.CHILI_PEPPER, 2, 5_000L, null, 4_000L);
        Plant c = new Plant("world", 1, 65, 2, Crop.RICE, Crop.RIPE, 9_000L, who, 100L);
        dao.save(a);
        dao.save(b);
        dao.save(c);
        assertEquals(sorted(List.of(a, b, c)), sorted(dao.all()));
    }

    @Test
    void savingAgainReplacesThePlant() throws Exception {
        Plant a = Plant.planted("world", 1, 64, 2, Crop.CORN, UUID.randomUUID(), 1_000L);
        dao.save(a);
        Plant fed = a.at(2, 7_000L);
        dao.save(fed);
        assertEquals(List.of(fed), dao.all());
    }

    @Test
    void deleteForgetsOnlyThatPlace() throws Exception {
        Plant a = Plant.planted("world", 1, 64, 2, Crop.LETTUCE, null, 1L);
        Plant b = Plant.planted("world", 2, 64, 2, Crop.LETTUCE, null, 1L);
        dao.save(a);
        dao.save(b);
        assertTrue(dao.delete(a.pos()));
        assertFalse(dao.delete(a.pos()), "gone already");
        assertEquals(List.of(b), dao.all());
    }

    @Test
    void aRowThisBuildCantReadIsSkipped() throws Exception {
        dao.save(Plant.planted("world", 0, 64, 0, Crop.STRAWBERRY, null, 1L));
        try (Statement st = conn.createStatement()) {
            st.execute("INSERT INTO farm_plants(world, x, y, z, crop, stage, since, planter, planted_at) "
                    + "VALUES('world', 9, 64, 9, 'dragonfruit', 1, 5, '', 5)");
            st.execute("INSERT INTO farm_plants(world, x, y, z, crop, stage, since, planter, planted_at) "
                    + "VALUES('world', 8, 64, 8, 'corn', 1, 5, 'not-a-uuid', 5)");
        }
        List<Plant> all = dao.all();
        assertEquals(2, all.size(), "the strawberry and the corn; the unknown crop stays in the table");
        assertTrue(all.stream().anyMatch(p -> p.crop() == Crop.CORN && p.planter() == null));
    }
}
