package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.storage.Database;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AngelDaoTest {

    @Test
    void anAngelComesBackAsItWas() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Database db = Database.open(c, Logger.getAnonymousLogger());
            AngelDao dao = new AngelDao(db);
            UUID lilah = UUID.randomUUID();
            Angel plain = dao.add(new Angel(0, "world", new Spot(1.25, 64.125, -7.5, -33.5f, 1), lilah, false, 200, 0, null));
            Angel dress = dao.add(new Angel(0, "world", new Spot(4, 70.127, 9, 90, 0.35), lilah, true, 100, 30,
                    "1,70.0000,2;2,70.0000,2"));
            assertTrue(plain.id() > 0 && dress.id() > plain.id());
            assertEquals(List.of(dress, plain), new AngelDao(db).all(), "the oldest first, after a restart too");
            dao.snowed(plain.id(), 600);
            dao.delete(dress.id());
            assertEquals(List.of(plain.snowed(600)), dao.all());
            try (var st = c.createStatement()) {
                st.execute("INSERT INTO snow_angels(world,x,y,z,yaw,owner,made) VALUES('world',0,0,0,0,'nobody',1)");
            }
            assertEquals(List.of(plain.snowed(600)), dao.all(), "a row that can't be read is left out");
        }
    }
}
