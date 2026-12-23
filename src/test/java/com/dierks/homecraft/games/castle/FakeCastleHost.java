package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/** The server as the castle sees it, for the tests: a movable clock, one fake world, and a record of what was done. */
final class FakeCastleHost implements CastleHost {

    static final String WORLD = "games";

    long now = 1_790_000_000_000L;
    String claim;
    boolean claimFails;
    List<String> regionProblems = new ArrayList<>();
    CastleSettings settings = new CastleSettings(true, CastleSettings.ORIGIN, 2, 60, true, true, 2, 6);
    String worldName = WORLD;
    final Map<String, WorldPort> worlds = new HashMap<>();
    final Map<UUID, Person> people = new LinkedHashMap<>();
    final List<UUID> sentBack = new ArrayList<>();
    final List<UUID> toSafety = new ArrayList<>();
    final List<String> told = new ArrayList<>();
    final List<String> logs = new ArrayList<>();
    final Logger logger = Logger.getAnonymousLogger();
    /** What sending someone back does in the real game: the castle hears that they left. */
    Consumer<UUID> onBack = id -> {
    };

    FakeCastleHost(FakeWorldPort world) {
        worlds.put(WORLD, world);
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                logs.add(record.getLevel() + " " + record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
    }

    static UUID id(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes());
    }

    @Override
    public long now() {
        return now;
    }

    @Override
    public long nanoTime() {
        return 0L; // the build's time budget is never used up in a test
    }

    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    public CastleSettings settings() {
        return settings;
    }

    @Override
    public String worldName() {
        return worldName;
    }

    @Override
    public WorldPort world(String name) {
        return worlds.get(name);
    }

    @Override
    public String claim() throws Exception {
        if (claimFails) {
            throw new java.sql.SQLException("the database is busy");
        }
        return claim;
    }

    @Override
    public void claim(String value) throws Exception {
        if (claimFails) {
            throw new java.sql.SQLException("the database is busy");
        }
        claim = value;
    }

    @Override
    public List<String> regionProblems(Box box, String world) {
        return regionProblems;
    }

    @Override
    public List<Person> people() {
        return List.copyOf(people.values());
    }

    @Override
    public boolean anyoneOnline() {
        return !people.isEmpty();
    }

    @Override
    public double mspt() {
        return 20;
    }

    @Override
    public void toSafety(UUID player, String world) {
        toSafety.add(player);
        people.remove(player);
    }

    @Override
    public void sendBack(UUID player) {
        sentBack.add(player);
        onBack.accept(player);
    }

    @Override
    public void tell(UUID player, String line) {
        told.add(line);
    }
}
