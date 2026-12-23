package com.dierks.homecraft.games.gen.engine;

import com.dierks.homecraft.games.gen.RetiredSlots;
import com.dierks.homecraft.games.gen.admin.GenArgs;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.GenBoards;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.Plan;
import com.dierks.homecraft.games.gen.api.PlanCodec;
import com.dierks.homecraft.games.gen.api.Planner;
import com.dierks.homecraft.games.gen.api.PlanShift;
import com.dierks.homecraft.games.gen.api.SignText;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.dropper.DropperPlanner;
import com.dierks.homecraft.games.gen.engine.GenKit.Host;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.storage.GenArchiveDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The update from 0.70.0 to three Droppers and no easy one, on the real engine and the real planner over a real
 * database: a server with 0.70.0's own Easy Dropper and Dropper up (frozen plans, their rows, archive, claims, boards and
 * rewards), once at the spots 0.36 brought and once at 0.35's, as the layout check left it.
 *
 * <p>Pinned: {@link RetiredSlots} hands the Easy Dropper's area to the Dropper and takes its row away in one go; both old
 * areas are then emptied by the engine, every pool before any wall; the three new Droppers go up at their own spots; no
 * other block is written; what was earned is row for row what it was; a second start changes nothing. And the walk of
 * everything that still names the Easy Dropper: its past course is recalled into Classic Dropper and kept, its pools are
 * guarded there, its first finish pays what it always did, the history and the website still list it, with its set ended.
 */
class DroppersUpgradeTest {

    private static final String EASY = "fresh_dropper_easy";
    private static final String DROP = "fresh_dropper";
    private static final UUID LILAH = new UUID(0, 2);

    private Host host;
    private OwnerServer.LoggingWorld world;
    private GenService gen;
    private final List<String> said = new ArrayList<>();
    private final Map<String, GenTag> tags = new LinkedHashMap<>();
    private List<Box> oldHalves;

    @AfterEach
    void tearDown() throws Exception {
        if (gen != null) {
            gen.stop();
        }
        if (host != null) {
            host.connection.close();
        }
    }

    // ---- 0.70.0 as it stood ----------------------------------------------------------------------------------

    /** The first frozen 0.70.0 plan of {@code mix} in half A. */
    private static Plan frozen(String mix) throws Exception {
        try (var in = DroppersUpgradeTest.class.getResourceAsStream("/gen/dropper/0.70.0.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                String[] w = line.split(" ");
                if (w[0].equals(mix) && w[1].equals("A")) {
                    return PlanCodec.decode(Base64.getDecoder().decode(w[5])).plan();
                }
            }
        }
        throw new AssertionError("no frozen " + mix);
    }

    /** @param legacy at 0.35's spots with its 32-block gap, as a server that built in 0.35 kept them */
    private void at0700(boolean legacy) throws Exception {
        host = new Host(GenKit.at(2026, 12, 21, 19, 0), DROP, "fresh_dropper_deep", "fresh_dropper_endless");
        host.settings = GenKit.fast(GenKit.weekly(DROP, "fresh_dropper_deep", "fresh_dropper_endless"));
        world = new OwnerServer.LoggingWorld(GenKit.WORLD);
        host.worlds.put(GenKit.WORLD, world);
        oldHalves = new ArrayList<>();
        stood(Slots.EASY_DROPPER, "EEE", 64, legacy ? new int[]{5376, 160, 4096} : new int[]{7488, 160, 6768}, legacy);
        stood(Slots.FRESH_DROPPER, "EEMHX", 144, legacy ? new int[]{5376, 160, 4160} : new int[]{7488, 160, 7360}, legacy);
        host.store.meta(GenAdminKeys.reroll(EASY, "7:100"), "2");
        host.store.meta(GenAdminKeys.pin(EASY), "5e5:1:0");
        host.store.meta(GenAdminKeys.tier(EASY), "EEM");
        host.store.meta(GenAdminKeys.enabled(EASY), "true");
        host.store.meta(GenAdminKeys.tier(DROP), "eemhx"); // typed, as 0.38.5's README said to
        // what Lilah earned on it: a time and stars this set, its first finish, and her once-ever first clear
        GenTag t = tags.get(EASY);
        host.dao.submit(LILAH, "trials", GenBoards.day(t), 14_200, true, host.now);
        host.dao.addStars(LILAH, GenBoards.stars(t), GenBoards.week(t.day()), 3, host.now);
        try (Statement s = host.db.connection().createStatement()) {
            for (String kind : List.of("DAILY_CLEAR|" + GenBoards.clearRef(t), "FIRST_CLEAR|first_clear:" + EASY)) {
                String[] k = kind.split("\\|");
                s.executeUpdate("INSERT INTO game_rewards(player, game, kind, ref, tokens, day, at) VALUES('" + LILAH
                        + "', 'trials', '" + k[0] + "', '" + k[1] + "', 10, 1, 1)");
            }
        }
    }

    private void stood(Slots.Def slot, String mix, int tall, int[] o, boolean legacy) throws Exception {
        int gap = legacy ? 32 : 576;
        Box a = Box.sized(o[0], o[1], o[2], 64, tall, 16);
        oldHalves.add(a);
        oldHalves.add(Box.sized(o[0] + 64 + gap, o[1], o[2], 64, tall, 16));
        Plan plan = PlanShift.to(frozen(mix), a);
        for (BlockOp op : plan.ops()) {
            world.put(op.x(), op.y(), op.z(), plan.palette().get(op.state()));
        }
        for (SignText s : plan.signs()) {
            world.put(s.x(), s.y(), s.z(), s.blockData());
            world.sign(s.x(), s.y(), s.z(), s.lines());
        }
        GenScheduler.Target t = GenScheduler.target(null, host.now, host.settings.edition(GenKit.ZONE,
                java.time.DayOfWeek.MONDAY), 0);
        GenTag tag = GenService.tagFor(slot, Slots.DROPPER, plan, t.start(), 0, plan.seed(), 'A', mix,
                host.settings.stars(), host.now, t.cadence());
        tags.put(slot.id(), tag);
        GenArchiveDao.Row archived = new GenArchiveDao.Row(slot.id(), tag.editionKey(), null, 0, tag.day(), tag.seed(),
                "dropper/1", "dropper", mix, slot.name(), host.now - 3_600_000, null, PlanCodec.encode(plan),
                tag.goldMs(), tag.silverMs(), host.now, null);
        host.store.flip(GenService.row(slot, GenKit.WORLD, plan.course(), tag, null, host.now),
                Map.of(GenAdminKeys.mix(slot.id()), plan.hash() + ":" + mix), archived, host.now);
        host.store.meta(GenAdminKeys.claim(slot.id()), "games," + o[0] + "," + o[1] + "," + o[2] + ",64," + tall + ",16"
                + (legacy ? "" : ",576"));
    }

    // ---- the update ------------------------------------------------------------------------------------------

    private void boot() {
        Map<String, Planner> planners = new LinkedHashMap<>();
        for (String id : List.of(Slots.PARKOUR, Slots.RINGS, Slots.GOLF, Slots.BOAT)) {
            planners.put(id, new GenKit.FakePlanner(id));
        }
        planners.put(Slots.DROPPER, new DropperPlanner());
        gen = new GenService(host, planners);
        gen.start();
        gen.worldsReady();
    }

    private void drive(int seconds) {
        for (int s = 0; s < seconds; s++) {
            for (int t = 0; t < 20; t++) {
                gen.tick();
                host.now += 50;
            }
            gen.check();
        }
    }

    private boolean up(String id) {
        GenTag t = gen.liveTag(id);
        return t != null && gen.live(id, t);
    }

    private boolean done() {
        return up(DROP) && up("fresh_dropper_deep") && up("fresh_dropper_endless")
                && gen.oldAreas().stream().allMatch(a -> a.state() == OldAreas.State.EMPTIED);
    }

    private List<String> rows(String sql) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Statement s = host.db.connection().createStatement(); ResultSet rs = s.executeQuery(sql)) {
            int n = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                StringBuilder b = new StringBuilder();
                for (int i = 1; i <= n; i++) {
                    b.append(rs.getObject(i) instanceof byte[] x ? java.util.Arrays.hashCode(x) : rs.getObject(i))
                            .append('|');
                }
                out.add(b.toString());
            }
        }
        return out;
    }

    /** Everything anybody earned on the Easy Dropper, and its archive. */
    private List<String> earned() throws SQLException {
        List<String> out = new ArrayList<>(rows("SELECT * FROM game_scores WHERE board LIKE '%fresh_dropper_easy%'"
                + " OR board LIKE 'gstar%' OR board LIKE 'gweek%' ORDER BY player, game, board"));
        out.addAll(rows("SELECT * FROM game_rewards WHERE ref LIKE '%fresh_dropper_easy%' ORDER BY ref"));
        out.addAll(rows("SELECT * FROM gen_editions WHERE slot = 'fresh_dropper_easy'"));
        return out;
    }

    private String infos() {
        return String.join("\n", host.logs.stream().map(r -> r.getLevel() + " " + r.getMessage()).toList());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void theUpdateEmptiesBothOldAreasPoolsFirstAndBuildsAllThree(boolean legacy) throws Exception {
        at0700(legacy);
        List<String> before = earned();
        assertTrue(before.size() >= 5, "fixture: a time, stars, the week, two rewards and the archive: " + before);
        long water = oldHalves.stream().mapToLong(b -> world.count(b, true)).sum();
        assertTrue(water > 0, "fixture: pools with water");

        List<String> log = RetiredSlots.run(host.db, host.now);
        assertEquals(2, log.size(), "the hand-over, and the command mix let go: " + log);
        assertNull(host.dao.course(EASY), "nobody can play it");
        assertNotNull(host.dao.course(DROP), "(the Dropper's row is the engine's to replace)");
        for (String key : List.of(GenAdminKeys.claim(EASY), GenAdminKeys.pin(EASY), GenAdminKeys.tier(EASY),
                GenAdminKeys.enabled(EASY), GenAdminKeys.reroll(EASY, "7:100"), GenAdminKeys.tier(DROP))) {
            assertNull(host.store.meta(key), key);
        }
        assertEquals(1, Regions.oldClaims(host.store.meta(GenAdminKeys.old(DROP))).size(), "its area is the Dropper's to"
                + " empty");
        assertEquals(before, earned(), "nothing earned was touched");

        int from = world.log.size();
        boot();
        for (Box h : oldHalves) {
            assertTrue(gen.inArea(GenKit.WORLD, h.minX(), h.minY(), h.minZ()), "guarded until it is empty: " + h);
        }
        for (int s = 0; s < 60 * 60 && !done(); s++) {
            drive(1);
        }
        assertTrue(done(), "all three are up and both old areas empty: " + gen.summary() + infos());
        for (Box h : oldHalves) {
            assertEquals(0, world.count(h), "emptied: " + h.describe());
            boolean solidGone = false;
            for (OwnerServer.LoggingWorld.Write w : world.log.subList(from, world.log.size())) {
                if (h.contains(w.x(), w.y(), w.z()) && w.was() != null) {
                    boolean wet = w.was().startsWith("minecraft:water");
                    assertFalse(wet && solidGone, "a pool was drained after a wall went: " + w);
                    solidGone |= !wet;
                }
            }
        }
        List<Box> allowed = new ArrayList<>(oldHalves);
        for (Slots.Def d : List.of(Slots.FRESH_DROPPER, Slots.DEEP_DROPPER, Slots.ENDLESS_DROPPER)) {
            allowed.add(d.half('A'));
            allowed.add(d.half('B'));
            GenTag t = gen.liveTag(d.id());
            assertEquals(2, t.algo(), d.id() + ": the wide planner's");
            assertTrue(world.count(gen.half(t)) > 10_000, d.id() + " stands at its new spot");
        }
        for (OwnerServer.LoggingWorld.Write w : world.log.subList(from, world.log.size())) {
            assertTrue(allowed.stream().anyMatch(b -> b.contains(w.x(), w.y(), w.z())), "written elsewhere: " + w);
        }
        GenTag now = gen.liveTag(DROP);
        assertNotEquals(GenBoards.day(tags.get(DROP)), GenBoards.day(now), "the Dropper on a fresh board");
        assertEquals(tags.get(DROP).edition(), now.edition(), "in the same set: its first finish pays nothing twice");
        assertEquals(before, earned(), "and what was earned on the Easy one is still row for row the same");
        assertEquals(0, host.logged(Level.SEVERE, ""), infos());
        assertEquals(0, host.logged(Level.WARNING, "you set with the mix command"), "no stale mix is in the way");

        // the second start
        gen.worldSaved(GenKit.WORLD);
        gen.worldSaved(GenKit.WORLD);
        gen.stop();
        List<String> meta = rows("SELECT key, value FROM hcm_meta WHERE key LIKE 'gen.%' AND key NOT LIKE '%ondisk'"
                + " ORDER BY key");
        assertEquals(List.of(), RetiredSlots.run(host.db, host.now), "nothing is left to hand over");
        int writes = world.log.size();
        boot();
        drive(120);
        assertTrue(done(), "open again");
        assertEquals(writes, world.log.size(), "not one block changed");
        assertEquals(meta, rows("SELECT key, value FROM hcm_meta WHERE key LIKE 'gen.%' AND key NOT LIKE '%ondisk'"
                + " ORDER BY key"), "nor one record");
        assertEquals(before, earned());
    }

    @Test
    void anOwnersOwnCommandMixStaysAndIsNeverLetGoLater() throws Exception {
        at0700(false);
        host.store.meta(GenAdminKeys.tier(DROP), "HHHHH");
        assertEquals(1, RetiredSlots.run(host.db, host.now).size(), "only the hand-over");
        assertEquals("HHHHH", host.store.meta(GenAdminKeys.tier(DROP)));
        host.store.meta(GenAdminKeys.tier(DROP), "EEMHX"); // typed after the update: meant
        assertEquals(List.of(), RetiredSlots.run(host.db, host.now));
        assertEquals("EEMHX", host.store.meta(GenAdminKeys.tier(DROP)), "looked at once, at the update");
    }

    @Test
    void aStopInTheMiddleOfTheHandOverLeavesEverythingAsItWas() throws Exception {
        at0700(false);
        List<String> meta = rows("SELECT key, value FROM hcm_meta ORDER BY key");
        try (Statement s = host.db.connection().createStatement()) {
            s.executeUpdate("CREATE TRIGGER stop BEFORE DELETE ON game_courses BEGIN SELECT RAISE(ABORT, 'full'); END");
            org.junit.jupiter.api.Assertions.assertThrows(SQLException.class, () -> RetiredSlots.run(host.db, host.now));
            assertEquals(meta, rows("SELECT key, value FROM hcm_meta ORDER BY key"), "all or nothing");
            assertNotNull(host.dao.course(EASY));
            s.executeUpdate("DROP TRIGGER stop");
        }
        assertEquals(2, RetiredSlots.run(host.db, host.now).size(), "and the next start does it");
    }

    // ---- everything that still names it ------------------------------------------------------------------------

    @Test
    void itsPastCourseIsRecalledKeptPaidAndListedAsEver() throws Exception {
        at0700(false);
        RetiredSlots.run(host.db, host.now);
        boot();
        for (int s = 0; s < 60 * 60 && !done(); s++) {
            drive(1);
        }
        GenTag old = tags.get(EASY);

        // the history and the website: listed, and its set over
        assertTrue(gen.history(EASY, 1).stream().anyMatch(l -> l.contains("EDROP-1") && !l.contains("up now")
                && !l.contains("- now")), gen.history(EASY, 1).toString());
        assertTrue(gen.history(null, 1).stream().anyMatch(l -> l.contains("EDROP-1")), "among every course's too");
        FreshFeed.Entry entry = gen.freshHistory(false).stream().filter(e -> e.slot().equals(EASY)).findFirst()
                .orElseThrow();
        assertEquals("EDROP-1", entry.code());
        assertNotNull(entry.to(), "it isn't shown as the one up now");
        assertEquals(14_200L, entry.record().ms(), "with its record");

        // recalled by its code, and by its word
        assertNull(GenArgs.recall(List.of("dropper", EASY, "last")).error(), "the word is still understood");
        assertNull(GenArgs.history(List.of(EASY)).error());
        gen.recall(null, null, GenArgs.which("EDROP-1"), GenArgs.DAYS_DEFAULT, true, said::add);
        for (int s = 0; s < 600 && !up("fresh_classic_dropper"); s++) {
            drive(1);
        }
        assertTrue(up("fresh_classic_dropper"), "it stands in Classic Dropper: " + said + infos());
        GenTag c = gen.liveTag("fresh_classic_dropper");
        assertEquals(EASY, c.slot(), "under its own name");
        assertEquals(GenBoards.day(old), GenBoards.day(c), "on its own board");
        assertTrue(TimeTrials.classicName(c, "x").contains("Easy Dropper"), TimeTrials.classicName(c, "x"));
        assertEquals(10, gen.dailyClear(c.slot(), c.cadence()), "its first finish pays what it always did");
        assertEquals(5, gen.dailyClear(c.slot(), 1));
        assertEquals(10, com.dierks.homecraft.games.GeneratedCourses.NONE.dailyClear(EASY, 7));
        assertTrue(gen.summary().stream().anyMatch(l -> l.contains("EDROP-1 (Easy Dropper")), gen.summary().toString());

        // kept for good, and its pools guarded where it is kept
        said.clear();
        gen.keep(null, GenArgs.which("EDROP-1"), "lilahs_drop", "Lilah's Drop", false, true, said::add);
        for (int s = 0; s < 600 && host.dao.course("lilahs_drop") == null; s++) {
            drive(1);
        }
        assertNotNull(host.dao.course("lilahs_drop"), "kept: " + said + infos());
        assertTrue(KeepService.mayHoldWater(EASY), "a plot that names it may hold water");
        assertEquals(1, GenService.wetPlots(new com.dierks.homecraft.storage.GenMetaDao(host.db).like("gen.keep.")).size(), "so its flow is held");
        assertEquals(1, rows("SELECT * FROM game_scores WHERE board = 'course:lilahs_drop'").size(), "her time came too");
    }

    @Test
    void theEndlessOneIsNeverKeptOrBroughtBackAndSaysSoKindly() throws Exception {
        at0700(false);
        RetiredSlots.run(host.db, host.now);
        boot();
        for (int s = 0; s < 60 * 60 && !done(); s++) {
            drive(1);
        }
        assertNull(Slots.classicFor(Slots.ENDLESS_DROPPER));
        gen.keep(null, GenArgs.which("TOWER-1"), "my_tower", null, false, true, said::add);
        drive(1);
        assertTrue(said.toString().contains("can't be kept") && said.toString().contains("has no finish"), said.toString());
        said.clear();
        host.now += 8L * 86_400_000; // the next set: TOWER-1 is a past one
        for (int s = 0; s < 60 * 60 && !(done() && gen.history("fresh_dropper_endless", 1).toString().contains("TOWER-2")); s++) {
            drive(1);
        }
        gen.recall(null, null, GenArgs.which("TOWER-1"), GenArgs.DAYS_DEFAULT, true, said::add);
        assertTrue(said.toString().contains("can't be brought back"), said.toString());
        assertEquals(6, gen.weekMax(gen.edition().weekKey(gen.edition().day(host.now))), "and it gives no stars: two"
                + " Droppers, three each");
    }
}
