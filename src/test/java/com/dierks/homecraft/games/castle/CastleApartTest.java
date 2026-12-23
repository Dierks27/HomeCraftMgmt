package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.arena.ArenaRegions;
import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.arena.FallingFloorsSettings;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseRegions;
import com.dierks.homecraft.games.clubhouse.ClubhouseSettings;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.games.lava.FloorIsLava;
import com.dierks.homecraft.games.lava.LavaRegions;
import com.dierks.homecraft.games.lava.LavaSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle's claim keeps {@value Regions#APART} blocks from everything else that claims land in the Games world, as
 * shipped and whichever moves, and they keep the same from it; and a castle that doesn't fit where it is configured is
 * never handed to its neighbours, so it can't close a place an owner moved there long before there was a castle.
 */
class CastleApartTest {

    private static GamesConfig.Parsed shipped() throws Exception {
        try (InputStream in = CastleApartTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in, "the bundled config.yml is on the test classpath");
            YamlConfiguration c = new YamlConfiguration();
            c.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            List<String> warns = new ArrayList<>();
            GamesConfig.Parsed parsed = GamesConfig.parse(c.getConfigurationSection("games"), warns::add, null);
            assertEquals(List.of(), warns, "the shipped games block reads without a WARN");
            return parsed;
        }
    }

    @Test
    void theShippedCastleIsApartFromEverythingElseAndEverythingElseFromIt() throws Exception {
        GamesConfig.Parsed cfg = shipped();
        CastleSettings castle = cfg.settings(Castle.SPEC);
        DailySettings fresh = cfg.settings(DailyCourses.SPEC);
        FallingFloorsSettings ff = cfg.settings(FallingFloors.SPEC);
        ClubhouseSettings club = cfg.settings(Clubhouse.SPEC);
        LavaSettings lava = cfg.settings(FloorIsLava.SPEC);
        Box box = castle.box();
        assertEquals(List.of(80, 64, 96), List.of(box.sizeX(), box.sizeY(), box.sizeZ()));

        List<Regions.Extra> others = CastleRegions.others(fresh, ff, club, lava);
        assertEquals(List.of(ArenaRegions.NAME, ClubhouseRegions.NAME, LavaRegions.NAME),
                others.stream().map(Regions.Extra::name).toList(), "what the castle keeps clear of");
        assertEquals(List.of(), CastleRegions.problems(box, fresh, others, List.of(), null), "it fits where it ships");
        List<DailySettings.SlotConfig> slots = new ArrayList<>();
        fresh.slots().forEach(c -> slots.add(c.withEnabled(true)));
        fresh.archive().classics().forEach(c -> slots.add(c.withEnabled(true)));
        int nearest = fresh.archive().keep().area().gap(box);
        for (DailySettings.SlotConfig c : slots) {
            for (Box half : Regions.halves(c)) {
                nearest = Math.min(nearest, half.gap(box));
            }
        }
        for (Regions.Extra e : others) {
            nearest = Math.min(nearest, e.box().gap(box));
        }
        assertEquals(576, nearest, "the shipped spot is 576 blocks from everything else, as config.yml says");

        List<Regions.Extra> all = DailyCourses.extraBoxes(fresh, ff, club, lava, castle);
        assertEquals(List.of(ArenaRegions.NAME, ClubhouseRegions.NAME, LavaRegions.NAME, CastleRegions.NAME),
                all.stream().map(Regions.Extra::name).toList(), "Fresh Courses keeps clear of all four");
        assertEquals(Map.of(), Regions.extraProblems(all, slots, fresh.archive().keep()), "and all four fit, together");
        List<Regions.Extra> it = CastleRegions.extras(castle, fresh, ff, club, lava);
        assertEquals(1, it.size());
        assertEquals(List.of(), ArenaRegions.problems(ff.box(), fresh, it, List.of(), null), "the arena's own check");
        assertEquals(List.of(), ClubhouseRegions.problems(club.box(), fresh, it, List.of(), null), "the Clubhouse's");
        assertEquals(List.of(), LavaRegions.problems(lava.box(), fresh, it, List.of(), null), "and the playroom's");
    }

    @Test
    void aCastleThatDoesntFitIsNeverHandedToItsNeighbours() {
        DailySettings fresh = DailySettings.defaults();
        FallingFloorsSettings ff = FallingFloorsSettings.defaults();
        ClubhouseSettings club = ClubhouseSettings.defaults();
        CastleSettings castle = CastleSettings.defaults();
        Box box = castle.box();
        // an owner's playroom, moved years ago to where the castle now ships
        LavaSettings moved = new LavaSettings(true, List.of(box.minX() + 16, 160, box.minZ() + 16), 6, 10, 25, 12, 5);
        assertEquals(List.of(), CastleRegions.extras(castle, fresh, ff, club, moved), "the castle gives way");
        assertEquals(List.of(), LavaRegions.problems(moved.box(), fresh, CastleRegions.extras(castle, fresh, ff, club,
                moved), List.of(), null), "so the playroom stays open");
        List<String> why = CastleRegions.problems(box, fresh, CastleRegions.others(fresh, ff, club, moved), List.of(),
                null);
        assertFalse(why.isEmpty(), "and it is the castle that stays closed");
        assertTrue(why.get(0).contains(LavaRegions.NAME), why.toString());
        assertFalse(DailyCourses.extraBoxes(fresh, ff, club, moved, castle).stream()
                .anyMatch(e -> e.name().equals(CastleRegions.NAME)));
        // ten blocks from the arena, or on a course: the same
        for (List<Integer> at : List.of(List.of(ff.box().maxX() + 1 + 16, 176, ff.box().minZ()),
                List.of(club.box().minX(), 160, club.box().minZ()),
                List.of(fresh.slots().get(0).origin()[0], 160, fresh.slots().get(0).origin()[2]))) {
            CastleSettings there = new CastleSettings(true, at, 6, 60, true, true, 2, 6);
            assertEquals(List.of(), CastleRegions.extras(there, fresh, ff, club, LavaSettings.defaults()), at.toString());
        }
        assertEquals(List.of(), CastleRegions.extras(null, fresh, ff, club, moved), "no settings, no box");
    }

    @Test
    void theWorldsOwnLimitsAreAsked() {
        Box box = CastleSettings.defaults().box();
        assertEquals(List.of(), CastleRegions.problems(box, null, List.of(), List.of(), new Regions.WorldFacts("games",
                true, -64, 320, new Box(-10_500, -64, -10_500, 10_499, 319, 10_499), new int[]{0, 100, 0}, null)));
        assertTrue(CastleRegions.problems(box, null, List.of(), List.of(), new Regions.WorldFacts("games", true, 0, 200,
                null, new int[]{0, 100, 0}, null)).get(0).contains("needs y 144..207"));
        assertTrue(CastleRegions.problems(box, null, List.of(), List.of(), new Regions.WorldFacts("games", false, -64,
                320, null, new int[]{0, 100, 0}, null)).get(0).contains("isn't in games.worlds"));
        assertTrue(CastleRegions.problems(box, null, List.of(), List.of(), new Regions.WorldFacts("games", true, -64,
                320, null, new int[]{7970, 160, 8600}, null)).get(0).contains("spawn is inside"));
    }

    /**
     * Every place that must know of the castle's box asks for it: Fresh Courses' engine, the Clubhouse, the arena, the
     * playroom, the games check (its slots, the arena's, the playroom's and the Clubhouse's rows, its own row) and what
     * players can see. Read from the source, so a list that forgets it fails here and not on a server.
     */
    @Test
    void noNeighbourForgetsTheCastle() throws Exception {
        Path src = Path.of("src", "main", "java", "com", "dierks", "homecraft");
        assertEquals(1, count(src.resolve("games/gen/DailyCourses.java"), "games.castle.Castle.SPEC)"),
                "the engine's own extras");
        for (String host : List.of("games/clubhouse/LiveRoomHost.java", "games/arena/LiveArenaHost.java",
                "games/lava/LiveLavaHost.java")) {
            assertEquals(1, count(src.resolve(host), "CastleRegions.live("), host);
        }
        Path check = src.resolve("command/GamesCheckLive.java");
        assertEquals(4, count(check, "castleBox(cfg)") + count(check, "castleBox(GamesConfig.Parsed cfg)"),
                "the arena's, the playroom's and the Clubhouse's rows, and what they ask");
        assertEquals(1, count(check, "SightCheck.Kind.CASTLE"), "what players can see");
        assertEquals(1, count(check, "public CastleCheck.Facts castle()"), "and its own row");
        assertEquals(1, count(src.resolve("command/GamesCheck.java"), "CastleCheck.rows(f.castle(), out)"));
    }

    private static int count(Path file, String what) throws Exception {
        String s = Files.readString(file, StandardCharsets.UTF_8);
        int n = 0;
        for (int at = s.indexOf(what); at >= 0; at = s.indexOf(what, at + 1)) {
            n++;
        }
        return n;
    }
}
