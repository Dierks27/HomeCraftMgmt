package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;
import com.dierks.homecraft.storage.Database;
import com.dierks.homecraft.storage.GenMetaDao;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Clubhouse room (CLUBHOUSE-SPEC §1, §6): an empty unclaimed box is scanned, claimed, built and
 * verified; anyone's blocks in it close the Clubhouse without touching them until
 * {@code rebuild confirm}; a verify that fails closes it; a box too close to anything closes it; the
 * owner-built room is open with its arrival spot set and nothing built; {@code off} closes it for good
 * until {@code generated}; the admin's {@code tp} is refused until it is built and checked.
 */
class ClubhouseRoomTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.box();
    /** 0.41.0: the main room's box (the claim's) and the side rooms'. */
    private static final Box MAIN = SETTINGS.mainBox();
    private static final Box ANNEX = SETTINGS.annexBox();
    /** Plan 13: the wing's 16 new rows (claimed on their own) and the box at its old size. */
    private static final Box WING = SETTINGS.wingBox();
    private static final Box OLD = SETTINGS.oldBox();
    /** Plan 17: the 14 rows over the box (claimed on their own) and the whole box with them (the high Parlor's). */
    private static final Box LOFT = SETTINGS.loftBox();
    private static final Box HIGH = SETTINGS.highBox();
    /** Plan 19: the rows over those (claimed on their own) and the whole box with them (the trophy hall's dome). */
    private static final Box DOME_ROWS = SETTINGS.domeRows();
    private static final Box DOME = SETTINGS.domeBox();

    /** The server as the room sees it: a fake world, a meta map, and who was moved out of the way. */
    static class Host implements RoomHost {
        final FakeWorldPort world = new FakeWorldPort("games");
        final Map<String, String> meta = new HashMap<>();
        final List<String> problems = new ArrayList<>();
        /** 0.41.0: what is in the side rooms' box's way alone (the main box has {@link #problems}). */
        final List<String> annexProblems = new ArrayList<>();
        final List<Person> people = new ArrayList<>();
        final List<UUID> moved = new ArrayList<>();
        /** 0.42.0: the owner's saves, by id. */
        final java.util.TreeMap<String, String> saves = new java.util.TreeMap<>();
        boolean loaded = true;
        long now;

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
            return log;
        }

        /** What the room told the console (plan 13: why its side rooms keep their old size). */
        final List<String> logged = new ArrayList<>();
        final Logger log = logger(logged);

        private static Logger logger(List<String> into) {
            Logger l = Logger.getAnonymousLogger();
            l.addHandler(new java.util.logging.Handler() {
                @Override
                public void publish(java.util.logging.LogRecord r) {
                    into.add(r.getLevel() + " " + r.getMessage());
                }

                @Override
                public void flush() {
                }

                @Override
                public void close() {
                }
            });
            return l;
        }

        @Override
        public String worldName() {
            return "games";
        }

        @Override
        public WorldPort world(String name) {
            return loaded && "games".equals(name) ? world : null;
        }

        /**
         * fx2-C #8: the live host keeps these in {@code hcm_meta} through {@link GenMetaDao}, which
         * refuses any key outside {@code gen.}; the fake refuses the same keys, so no test can pass on a
         * key the live server can't store.
         */
        @Override
        public String meta(String key) throws Exception {
            requireStorable(key);
            return meta.get(key);
        }

        @Override
        public void meta(String key, String value) throws Exception {
            requireStorable(key);
            if (value == null) {
                meta.remove(key);
            } else {
                meta.put(key, value);
            }
        }

        @Override
        public List<String> saves() {
            return List.copyOf(saves.keySet());
        }

        @Override
        public String readSave(String id) {
            return saves.get(id);
        }

        @Override
        public void writeSave(String id, String text) {
            saves.put(id, text);
        }

        @Override
        public void deleteSave(String id) {
            saves.remove(id);
        }

        @Override
        public List<String> regionProblems(Box box, String world) {
            asked.add(box);
            if (WING.equals(box) && !wingProblems.isEmpty()) {
                return wingProblems;
            }
            if (LOFT.equals(box) && !loftProblems.isEmpty()) {
                return loftProblems;
            }
            if (DOME_ROWS.equals(box) && !domeProblems.isEmpty()) {
                return domeProblems;
            }
            return ANNEX.equals(box) && !annexProblems.isEmpty() ? annexProblems : problems;
        }

        /** Plan 13: what is in the way of the wing's 16 new rows alone, and every box the room asked about. */
        final List<String> wingProblems = new ArrayList<>();
        final List<Box> asked = new ArrayList<>();
        /** Plan 17: what is in the way of the 14 rows over the box alone. */
        final List<String> loftProblems = new ArrayList<>();
        /** Plan 19: what is in the way of the dome's rows alone. */
        final List<String> domeProblems = new ArrayList<>();

        @Override
        public List<Person> people() {
            return people;
        }

        @Override
        public boolean anyoneOnline() {
            return true;
        }

        @Override
        public double mspt() {
            return 20;
        }

        @Override
        public void toSafety(UUID player, String world) {
            moved.add(player);
        }

        private static void requireStorable(String key) {
            if (!GenMetaDao.allowed(key)) {
                throw new IllegalArgumentException("the live store refuses " + key);
            }
        }

        /** The worlds in games.worlds. */
        final java.util.Set<String> gamesWorlds = new java.util.HashSet<>(java.util.Set.of("games"));

        @Override
        public boolean gamesWorld(String name) {
            return name != null && gamesWorlds.contains(name);
        }
    }

    private final Host host = new Host();

    private ClubhouseRoom room() {
        ClubhouseRoom r = new ClubhouseRoom(host, SETTINGS);
        r.start();
        return r;
    }

    /** Tick until the room is {@code phase}, a second's check every 20 ticks. */
    private static void until(ClubhouseRoom r, ClubhouseRoom.Phase phase, int max) {
        for (int i = 0; i < max && r.phase() != phase; i++) {
            r.tick();
            if (i % 20 == 0) {
                r.second();
            }
        }
        assertEquals(phase, r.phase(), "reached: " + r.statusLines());
    }

    @Test
    void anEmptyUnclaimedBoxIsScannedClaimedBuiltAndVerified() {
        UUID stray = UUID.randomUUID();
        host.people.add(new Person(stray, "Stray", "games", BOX.minX() + 16, BOX.minY() + 2, BOX.minZ() + 13, null,
                null)); // in the hall, over its star: nothing is built where they are
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "an unclaimed box is only counted first");
        assertEquals(List.of(stray), host.moved, "anyone in the box who isn't a visitor is moved out of its way");
        assertFalse(r.open(), "nobody comes in before a verify");
        assertNull(r.spawn(0), "no arrival spot yet");
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertTrue(r.open() && r.verified(), "built and checked: open");
        assertEquals(r.claimText(), host.meta.get(ClubhouseRoom.CLAIM_KEY), "the empty box was claimed");
        assertEquals(ClubhouseRoom.claimText("games", MAIN), r.claimText(), "the main room's claim is 0.40.0's");
        assertEquals(ClubhouseRoom.claimText("games", ANNEX), host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY),
                "and the side rooms' box is claimed on its own");
        assertEquals(ClubhouseRoom.claimText("games", WING), host.meta.get(ClubhouseRoom.WING_CLAIM_KEY),
                "and (plan 13) the wing's 16 new rows on their own");
        assertEquals(ClubhouseRoom.claimText("games", LOFT), host.meta.get(ClubhouseRoom.LOFT_CLAIM_KEY),
                "and (plan 17) the 14 rows over the box on their own");
        assertEquals(ClubhouseRoom.claimText("games", DOME_ROWS), host.meta.get(ClubhouseRoom.DOME_CLAIM_KEY),
                "and (plan 19) the trophy hall's dome's on their own");
        assertTrue(r.annexIn() && r.loftIn() && r.domeIn() && r.site().box().equals(DOME), "built with its side rooms, the Parlor"
                + " high (plan 17)");
        assertEquals(r.site().plan().ops().size(), host.world.count(DOME), "every block of the plan is there");
        assertNotNull(r.spawn(0), "arrival spots are handed out");
        assertTrue(r.guarded(), "the generated room's box is guarded");
        long writes = host.world.writes;
        ClubhouseRoom again = room();
        until(again, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(writes, host.world.writes, "a room already right is checked again without writing a block");
    }

    @Test
    void anyonesBlocksInAnUnclaimedBoxCloseItTouchingNothingUntilRebuildConfirm() {
        host.world.put(BOX.minX() + 16, BOX.minY() + 1, BOX.minZ() + 13, "minecraft:oak_planks"); // air in the plan
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.CLOSED, 3_000);
        assertTrue(r.closedWhy().contains("1 block") && r.closedWhy().contains("rebuild confirm"), r.closedWhy());
        assertEquals(0, host.world.writes, "nothing of anyone's was touched");
        assertNull(host.meta.get(ClubhouseRoom.CLAIM_KEY), "and nothing claimed");
        assertTrue(r.rebuild(false).get(0).contains("rebuild confirm"), "without confirm it only says what it does");
        assertEquals(ClubhouseRoom.Phase.CLOSED, r.phase(), "and does nothing");
        assertTrue(r.rebuild(true).get(0).contains("being built"), r.statusLines().toString());
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals("minecraft:air", host.world.at(BOX.minX() + 16, BOX.minY() + 1, BOX.minZ() + 13),
                "confirmed: the block is cleared by the build");
    }

    @Test
    void aVerifyThatFailsClosesTheClubhouse() {
        host.meta.put(ClubhouseRoom.CLAIM_KEY, ClubhouseRoom.claimText("games", MAIN));
        host.meta.put(ClubhouseRoom.ANNEX_CLAIM_KEY, ClubhouseRoom.claimText("games", ANNEX));
        host.meta.put(ClubhouseRoom.WING_CLAIM_KEY, ClubhouseRoom.claimText("games", WING)); // plan 13: all claimed
        host.meta.put(ClubhouseRoom.LOFT_CLAIM_KEY, ClubhouseRoom.claimText("games", LOFT)); // and plan 17's rows
        host.meta.put(ClubhouseRoom.DOME_CLAIM_KEY, ClubhouseRoom.claimText("games", DOME_ROWS)); // and plan 19's
        host.world.sticky.add(FakeWorldPort.pos(BOX.minX(), BOX.minY(), BOX.minZ())); // it never changes
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.BUILDING, r.phase(), "claimed: straight to the build");
        until(r, ClubhouseRoom.Phase.CLOSED, 5_000);
        assertTrue(r.closedWhy().contains("check failed"), r.closedWhy());
        assertFalse(r.open(), "closed: every flow goes back to today's");
        assertFalse(r.verified(), "and it isn't verified");
    }

    @Test
    void aBoxTooCloseToAnythingClosesIt() {
        host.problems.add("clubhouse is only 4 blocks from fresh_parkour's half A (they must be 32 apart)");
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.CLOSED, r.phase(), "before a block is written");
        assertTrue(r.closedWhy().contains("games.clubhouse.origin"), r.closedWhy());
        assertEquals(0, host.world.writes, "nothing written");
    }

    @Test
    void itWaitsForItsWorld() {
        host.loaded = false;
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.WAITING, r.phase(), "no world yet");
        host.loaded = true;
        r.second();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "it starts once the world is there");
    }

    @Test
    void theOwnerBuiltRoomIsOpenWithItsArrivalSpotAndNothingBuilt() {
        ClubhouseRoom r = room();
        ClubhouseRoom.Place spawn = new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f);
        assertTrue(r.here(spawn).contains("Clubhouse now"), "here");
        assertEquals(ClubhouseRoom.Phase.READY, r.phase(), "open at once");
        assertTrue(r.hand() && !r.guarded(), "owner-built: nothing built or guarded");
        assertEquals(new ClubhouseSite.Spot(100.5, 70, -20.5, 90f), r.spawn(3), "everyone arrives where the owner stood");
        assertNull(r.podium(1), "no podium until it is set");
        assertTrue(r.podium(2, new ClubhouseRoom.Place("games", 101, 71, -21, 0f)).contains("Podium place 2"), "podium 2");
        assertTrue(r.podium(4, spawn).contains("1, 2 and 3"), "only three places");
        assertTrue(r.board(new ClubhouseRoom.Place("games", 102, 73, -25, 0f)).contains("board"), "board");
        assertEquals(new ClubhouseSite.Spot(101, 71, -21, 0f), r.podium(2), "set");
        assertFalse(r.handComplete(), "podium 1 and 3 still to set");
        assertTrue(r.contains("games", 110, 70, -10), "within 24 of the arrival spot is in the room");
        assertFalse(r.contains("games", 130, 70, -20), "further isn't");
        long writes = host.world.writes;
        ClubhouseRoom reread = room();
        assertTrue(reread.hand() && reread.open(), "the owner-built room is kept across a restart");
        assertEquals(new ClubhouseSite.Spot(101, 71, -21, 0f), reread.podium(2), "with its spots");
        assertEquals(writes, host.world.writes, "nothing built");
        assertTrue(reread.generated().contains("generated"), "back to the generated room");
        assertFalse(reread.hand(), "generated");
        assertEquals(ClubhouseRoom.Phase.SCANNING, reread.phase(), "built and checked first");
    }

    @Test
    void theOwnerBuiltRoomMustBeInAGamesWorld() {
        ClubhouseRoom r = room();
        String no = r.here(new ClubhouseRoom.Place("hub", 0.5, 70, 0.5, 0f));
        assertTrue(no.contains("Games world") && no.contains("hub"), "refused, with the world named: " + no);
        assertFalse(r.hand(), "still the generated room");
        assertTrue(r.here(new ClubhouseRoom.Place("games", 0.5, 70, 0.5, 0f)).contains("Clubhouse now"),
                "a room in a Games world is fine");
    }

    /**
     * 0.57.1 (the owner: "when you stand up, it auto warps you to the location you come into the clubhouse. Even if you
     * are in the parlor"): standing up from any chair, stool or cushion (26.3: a small DISMOUNT teleport the session
     * hands the Clubhouse as a nudge) leaves the visitor where they are; only feet out of the room go back to an arrival
     * spot.
     */
    @Test
    void standingUpFromAnySeatKeepsYouWhereYouAre() {
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        String w = r.world();
        List<ClubhousePlanner.Seat> all = new ArrayList<>(ClubhousePlanner.seats(DOME));
        all.addAll(ClubhousePlanner.parlorSeats(DOME)); // plan 17: the high Parlor's
        all.addAll(ClubhousePlanner.arcadeSeats(DOME));
        all.addAll(ClubhousePlanner.trophySeats(DOME));
        assertTrue(all.size() > 40, "the bar's stools, the tables' chairs, the Parlor's, the side rooms'");
        for (ClubhousePlanner.Seat seat : all) {
            for (double up : new double[]{0.5, 0.6, 1.0}) { // where a rider lands when they get up
                assertFalse(Clubhouse.sendBackAfterNudge(r, w, seat.x(), seat.y() + up, seat.z()),
                        "stands up where they sat: " + seat + " +" + up);
            }
        }
        ClubhouseSite.Spot in = r.spawn(0);
        assertTrue(Clubhouse.sendBackAfterNudge(r, w, in.x(), BOX.minY() - 10, in.z()), "fell under the floor: back");
        assertTrue(Clubhouse.sendBackAfterNudge(r, "world", in.x(), in.y(), in.z()), "another world: back");
        assertTrue(Clubhouse.sendBackAfterNudge(null, w, in.x(), in.y(), in.z()), "no room: an arrival spot");
    }

    @Test
    void offClosesItUntilGeneratedAndStaysOffAcrossARestart() {
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertTrue(r.switchOff().contains("off"), "off");
        assertEquals(ClubhouseRoom.Phase.CLOSED, r.phase(), "closed");
        assertTrue(r.off(), "switched off");
        ClubhouseRoom later = room();
        assertEquals(ClubhouseRoom.Phase.CLOSED, later.phase(), "still off after a restart");
        later.generated();
        until(later, ClubhouseRoom.Phase.READY, 3_000);
        assertTrue(later.open(), "open again");
    }

    @Test
    void tpIsRefusedUntilTheRoomIsBuiltAndChecked() {
        ClubhouseRoom r = room();
        assertEquals(ClubhouseAdmin.TP_NOT_BUILT, ClubhouseAdmin.tpRefusal(r, true, "off"),
                "being built: nothing to stand on yet");
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertNull(ClubhouseAdmin.tpRefusal(r, true, "off"), "built and checked: an admin may go and look");
        assertTrue(ClubhouseAdmin.tpRefusal(null, true, "games.clubhouse.enabled is false").contains("isn't running"),
                "not running");
        r.switchOff();
        assertEquals(ClubhouseAdmin.TP_NOT_BUILT, ClubhouseAdmin.tpRefusal(r, true, "off"), "off: refused");
    }

    @Test
    void theAdminsTabCompletionAndStatus() {
        ClubhouseAdmin admin = new ClubhouseAdmin(null);
        assertEquals(List.of("status", "tp", "here", "podium", "board", "trophies", "jukebox", "feast", "cabinet",
                "trophyroom", "door", "secret", "parlor", "arcade", "edit", "save", "discard", "saves", "restore", "spot", "models", "tv", "generated",
                "rebuild", "off"), admin.tab(null, new String[]{""}), "every subcommand");
        assertEquals(List.of("arcade", "trophy"), admin.tab(null, new String[]{"door", ""}), "the two doors");
        assertEquals(List.of("clear"), admin.tab(null, new String[]{"door", "arcade", "c"}), "and clear");
        assertEquals(List.of("clear"), admin.tab(null, new String[]{"trophyroom", ""}));
        assertEquals(List.of("confirm"), admin.tab(null, new String[]{"rebuild", "c"}), "rebuild confirm");
        assertEquals(List.of("1", "2", "3"), admin.tab(null, new String[]{"podium", ""}), "the three places");
        assertEquals(List.of("fame", "playing", "stats"), admin.tab(null, new String[]{"board", ""}),
                "0.38.3: the walls' boards");
        assertEquals(List.of("playing"), admin.tab(null, new String[]{"board", "p"}), "a start");
        assertEquals(List.of("generated"), admin.tab(null, new String[]{"g"}), "a start");
        assertEquals(List.of("add", "remove", "list"), admin.tab(null, new String[]{"tv", ""}), "0.60.0: score TVs");
        assertEquals(List.of("1", "2", "3", "4", "5", "6"), admin.tab(null, new String[]{"tv", "add", ""}), "sizes");
        List<String> status = ClubhouseAdmin.status(room(), 2, "off");
        assertTrue(status.get(1).contains("generated room") && status.get(status.size() - 1).contains("2 in it"),
                status.toString());
        assertTrue(ClubhouseAdmin.status(null, 0, "games.clubhouse.enabled is false").get(1).contains("Not running"),
                "not running");
    }

    /**
     * 0.38.3: an owner-built room's wall boards (this week's best, now playing, my stats) are saved under
     * {@code gen.} and read back after a restart, each facing the way the admin faced (squared); they are optional
     * (the check still asks only for the arrival spot, the podium and the results board); an unknown word is
     * refused; the generated room has all four on its walls.
     */
    @Test
    void theWallBoardsOfAnOwnerBuiltRoomAreSavedAndReadBack() {
        ClubhouseRoom generated = room();
        until(generated, ClubhouseRoom.Phase.READY, 6_000);
        for (String which : List.of(WallBoards.RESULTS, WallBoards.FAME, WallBoards.PLAYING, WallBoards.STATS)) {
            assertEquals(WallBoards.generated(which, DOME), generated.wall(which), "the generated room's " + which);
        }
        assertNull(generated.wall("podium"), "only the boards");

        ClubhouseRoom r = room();
        r.here(new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f));
        assertNull(r.wall(WallBoards.FAME), "not set: no board on that wall");
        assertNull(r.wall(WallBoards.RESULTS), "nor the results board");
        for (int n = 1; n <= 3; n++) {
            r.podium(n, new ClubhouseRoom.Place("games", 100 + n, 71, -21, 0f));
        }
        assertTrue(r.board("results", new ClubhouseRoom.Place("games", 102, 73, -25, 170f))
                .startsWith("&aThe results board hangs"), "board results is the results board");
        assertTrue(r.handComplete(), "complete without the walls' boards: they are optional");
        String fame = r.board("fame", new ClubhouseRoom.Place("games", 110, 72, -20, -95f));
        assertTrue(fame.startsWith("&aThe this week's best board hangs") && fame.contains("facing the way you face"),
                fame);
        assertTrue(r.board("playing", new ClubhouseRoom.Place("games", 100, 72, -10, 3f)).contains("now playing"),
                "now playing");
        assertTrue(r.board("STATS", new ClubhouseRoom.Place("games", 90, 72, -20, 88f)).contains("my stats"),
                "my stats (any case)");
        String no = r.board("podium", new ClubhouseRoom.Place("games", 90, 72, -20, 88f));
        assertTrue(no.startsWith("&c") && no.contains("fame, playing and stats"), "an unknown word: " + no);
        assertEquals("games;110.00;72.00;-20.00;-95.00", host.meta.get(ClubhouseRoom.BOARD_KEY + ".fame"),
                "saved as it was set");
        assertTrue(GenMetaDao.allowed(ClubhouseRoom.WALL_KEY + WallBoards.STATS), "under gen.: the live store keeps it");
        assertTrue(r.statusLines().stream().anyMatch(l -> l.startsWith("fame board games;110")), r.statusLines().toString());

        ClubhouseRoom later = room();
        assertEquals(new WallBoards.Wall(110, 72, -20, -90f, WallBoards.HAND_SCALE, WallBoards.WALL_WIDTH,
                        WallBoards.Back.SCREEN),
                later.wall(WallBoards.FAME), "read back after a restart, squared to east");
        assertEquals(0f, later.wall(WallBoards.PLAYING).yaw(), 0.001f, "south");
        assertEquals(90f, later.wall(WallBoards.STATS).yaw(), 0.001f, "west");
        assertEquals(180f, later.wall(WallBoards.RESULTS).yaw(), 0.001f, "the results board: north");
        assertEquals(WallBoards.LINE_WIDTH, later.wall(WallBoards.RESULTS).lineWidth(), "as the generated room's");
        assertTrue(later.handSpots().stream().noneMatch(l -> l.startsWith("fame")), "the check's spots are as before");

        host.meta.put(ClubhouseRoom.BOARD_KEY + ".stats", "hub;1;2;3;0");
        assertNull(room().wall(WallBoards.STATS), "a board in another world than the room's isn't drawn");
    }

    /**
     * 0.38.4: an owner-built room's trophy case and jukebox are saved under {@code gen.} and read back after a
     * restart: the frames run from the recorded block to the admin's right for each way they faced (squared), the
     * jukebox is the block under their feet; unset, or in another world, there is none; the generated room has
     * both from its plan; and the family week's marker goes through the same store.
     */
    @Test
    void theTrophyCaseAndTheJukeboxOfAnOwnerBuiltRoomAreSavedAndReadBack() throws Exception {
        ClubhouseRoom generated = room();
        until(generated, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(ClubBoard.MAX_ROWS, generated.trophyFrames().size(), "the generated room's east wall");
        assertEquals(90f, generated.trophyYaw(), 0.001f, "facing west, into the room (0.40.0: under All-time records)");
        assertArrayEquals(ClubhousePlanner.jukebox(DOME), generated.jukeboxBlock(), "the great house's Rose Corner");
        List<ClubhousePlanner.Seat> chairs = new java.util.ArrayList<>(ClubhousePlanner.seats(DOME));
        if (generated.parlorMachines().isEmpty()) {
            assertEquals(chairs, generated.seats(), "a cushion's place on every chair (26.3)");
        } else {
            chairs.addAll(ClubhousePlanner.parlorSeats(DOME)); // 0.50.0: the Parlor's chairs too (plan 17: the high one)
            chairs.addAll(ClubhousePlanner.arcadeSeats(DOME)); // plan 13: the viewing stools and the bean bags
            chairs.addAll(ClubhousePlanner.trophySeats(DOME)); // and the Party Room's (plan 15; the Trophy Room's before)
            chairs.addAll(ClubhousePlanner.secretSeats(DOME)); // plan 19: the trophy hall's two benches
            assertEquals(chairs, generated.seats(), "a cushion's place on every chair (26.3), the side rooms' too");
            assertEquals(32 + 7 + 4 + 6, chairs.size() - ClubhousePlanner.seats(DOME).size(), "the Parlor's thirty-two (plan"
                    + " 17, the high Parlor: the four card tables' sixteen chairs, the lounge's five armchairs, the bar's"
                    + " seven stools, the high tables' four; plan 16 had twenty-one), the Arcade Room's seven (three"
                    + " stools, four bean bags) and the Party Room's four (stools by the trampoline and the dance floor;"
                    + " merged plan 17: its two armchairs went with the trophy end, which the bigger Mini World took), and plan 19's trophy hall's six");
        }

        ClubhouseRoom r = room();
        r.here(new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f));
        assertNull(r.trophyFrames(), "not set: no trophy case");
        assertNull(r.jukeboxBlock(), "nor a jukebox");
        assertTrue(r.trophies(new ClubhouseRoom.Place("games", 110.3, 71.0, -30.7, 3f)).contains("to your right"),
                "trophies");
        assertTrue(r.jukebox(new ClubhouseRoom.Place("games", 95.5, 71.0, -25.5, 0f)).contains("under your feet"),
                "jukebox");
        List<int[]> frames = r.trophyFrames();
        assertEquals(8, frames.size(), "eight frames");
        assertArrayEquals(new int[]{110, 71, -31}, frames.get(0), "the first where the admin stood");
        assertArrayEquals(new int[]{108, 71, -31}, frames.get(1),
                "facing south, the row runs west (their right), a frame every other block");
        assertArrayEquals(new int[]{110 - 2 * 7, 71, -31}, frames.get(7), "eight frames over 15 blocks");
        assertEquals(0f, r.trophyYaw(), 0.001f, "the frames face the way they faced");
        assertArrayEquals(new int[]{95, 70, -26}, r.jukeboxBlock(), "the block under their feet");
        assertTrue(GenMetaDao.allowed(ClubhouseRoom.TROPHIES_KEY) && GenMetaDao.allowed(ClubhouseRoom.JUKEBOX_KEY)
                && GenMetaDao.allowed(ClubhouseRoom.WEEK_DONE_KEY), "under gen.: the live store keeps them");
        assertTrue(r.statusLines().stream().anyMatch(l -> l.startsWith("trophies games;110")), r.statusLines().toString());

        ClubhouseRoom later = room();
        assertArrayEquals(new int[]{110, 71, -31}, later.trophyFrames().get(0), "read back after a restart");
        for (float[] way : new float[][]{{180f, 1, 0}, {90f, 0, -1}, {-90f, 0, 1}, {-2f, -1, 0}}) {
            later.trophies(new ClubhouseRoom.Place("games", 10, 71, 10, way[0]));
            int[] second = later.trophyFrames().get(1);
            assertEquals(10 + 2 * (int) way[1], second[0], "yaw " + way[0] + ": x");
            assertEquals(10 + 2 * (int) way[2], second[2], "yaw " + way[0] + ": z");
        }
        host.meta.put(ClubhouseRoom.TROPHIES_KEY, "hub;1;2;3;0");
        host.meta.put(ClubhouseRoom.JUKEBOX_KEY, "hub;1;2;3;0");
        assertNull(room().trophyFrames(), "a trophy case in another world than the room's isn't drawn");
        assertNull(room().jukeboxBlock(), "nor a jukebox");

        later.meta(ClubhouseRoom.WEEK_DONE_KEY, "20700");
        assertEquals("20700", later.meta(ClubhouseRoom.WEEK_DONE_KEY), "the week marker round-trips");
        assertEquals("20700", host.meta.get(ClubhouseRoom.WEEK_DONE_KEY), "through the store");
    }

    /**
     * 0.38.6: the generated room's feast plates and line come from its plan; an owner-built room's feast table is
     * saved under {@code gen.} and read back: ten plates to the admin's right and ten one block ahead, for each way
     * they faced, and the line over the middle facing back to where they stood; unset, or in another world, none.
     */
    @Test
    void theFeastTableOfAnOwnerBuiltRoomIsSavedAndReadBack() {
        ClubhouseRoom generated = room();
        assertEquals(ClubhousePlanner.feastCells(BOX).size(), generated.feastCells().size(), "the generated tables");
        assertEquals(ClubhousePlanner.feastLine(BOX), generated.feastLine());

        ClubhouseRoom r = room();
        r.here(new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f));
        assertNull(r.feastCells(), "not set: no table");
        assertNull(r.feastLine());
        assertTrue(r.feast(new ClubhouseRoom.Place("games", 110.3, 71.0, -30.7, 3f)).contains("ten plates"), "feast");
        assertTrue(GenMetaDao.allowed(ClubhouseRoom.FEAST_KEY), "under gen.: the live store keeps it");
        List<int[]> cells = r.feastCells();
        assertEquals(20, cells.size());
        assertArrayEquals(new int[]{110, 71, -31}, cells.get(0), "the first where the admin stood");
        assertArrayEquals(new int[]{101, 71, -31}, cells.get(9), "facing south: ten to the west (their right)");
        assertArrayEquals(new int[]{110, 71, -30}, cells.get(10), "the second row one block ahead (south)");
        WallBoards.Wall line = r.feastLine();
        assertEquals(106.0, line.x(), 0.001, "over the middle of the row");
        assertEquals(73.0, line.y(), 0.001, "two blocks over the plates");
        assertEquals(-30.0, line.z(), 0.001, "between the two rows");
        assertEquals(WallBoards.turn(180f), line.yaw(), 0.001f, "facing back to where they stood");
        assertTrue(r.statusLines().stream().anyMatch(l -> l.startsWith("feast games;110")), r.statusLines().toString());

        ClubhouseRoom later = room();
        assertArrayEquals(new int[]{110, 71, -31}, later.feastCells().get(0), "read back after a restart");
        for (float[] way : new float[][]{{180f, 1, 0, 0, -1}, {90f, 0, -1, -1, 0}, {-90f, 0, 1, 1, 0}}) {
            later.feast(new ClubhouseRoom.Place("games", 10, 71, 10, way[0]));
            int[] second = later.feastCells().get(1);
            int[] ahead = later.feastCells().get(10);
            assertEquals(10 + (int) way[1], second[0], "yaw " + way[0] + ": right x");
            assertEquals(10 + (int) way[2], second[2], "yaw " + way[0] + ": right z");
            assertEquals(10 + (int) way[3], ahead[0], "yaw " + way[0] + ": ahead x");
            assertEquals(10 + (int) way[4], ahead[2], "yaw " + way[0] + ": ahead z");
        }
        host.meta.put(ClubhouseRoom.FEAST_KEY, "hub;1;2;3;0");
        assertNull(room().feastCells(), "a feast table in another world than the room's isn't drawn");
    }

    /**
     * fx2-C #8: every setting the room keeps goes through the live store ({@link GenMetaDao} on a real
     * SQLite, as {@code LiveRoomHost} does), which takes only keys under {@code gen.}: the start reads
     * them, and off, here, the podium, the board, generated and rebuild confirm are all saved and read
     * back after a restart.
     */
    @Test
    void everySettingIsSavedAndReadBackThroughTheLiveStore() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            GenMetaDao store = new GenMetaDao(Database.open(conn, Logger.getAnonymousLogger()));
            Host live = new Host() {
                @Override
                public String meta(String key) throws Exception {
                    return store.get(key);
                }

                @Override
                public void meta(String key, String value) throws Exception {
                    store.set(key, value);
                }
            };
            for (String key : List.of(ClubhouseRoom.CLAIM_KEY, ClubhouseRoom.MODE_KEY, ClubhouseRoom.OFF_KEY,
                    ClubhouseRoom.SPAWN_KEY, ClubhouseRoom.BOARD_KEY, ClubhouseRoom.PODIUM_KEY + "1")) {
                assertTrue(GenMetaDao.allowed(key), key + " must be a key the live store keeps (gen.)");
            }
            ClubhouseRoom r = new ClubhouseRoom(live, SETTINGS);
            r.start();
            assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "its settings were read at the start: "
                    + r.statusLines());
            assertTrue(r.switchOff().startsWith("&aThe Clubhouse is off"), "off is saved");
            ClubhouseRoom later = new ClubhouseRoom(live, SETTINGS);
            later.start();
            assertTrue(later.off() && later.phase() == ClubhouseRoom.Phase.CLOSED, "and still off after a restart");

            ClubhouseRoom.Place spawn = new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f);
            assertTrue(later.here(spawn).contains("Clubhouse now"), "here is saved");
            for (int n = 1; n <= 3; n++) {
                assertTrue(later.podium(n, new ClubhouseRoom.Place("games", 100 + n, 71, -21, 0f))
                        .contains("Podium place " + n), "podium " + n + " is saved");
            }
            assertTrue(later.board(new ClubhouseRoom.Place("games", 102, 73, -25, 0f)).startsWith("&aThe results"),
                    "the board is saved");
            ClubhouseRoom owners = new ClubhouseRoom(live, SETTINGS);
            owners.start();
            assertTrue(owners.hand() && owners.open() && owners.handComplete(),
                    "the owner-built room and all its spots come back after a restart: " + owners.handSpots());

            assertTrue(owners.generated().startsWith("&aBack to the generated"), "generated is saved");
            assertTrue(owners.switchOff().startsWith("&aThe Clubhouse is off"), "off again");
            assertTrue(owners.rebuild(true).get(0).contains("being built"), "rebuild confirm clears off and claims");
            ClubhouseRoom rebuilt = new ClubhouseRoom(live, SETTINGS);
            rebuilt.start();
            assertFalse(rebuilt.off() || rebuilt.hand(), "rebuild confirm's switches are kept after a restart");
            assertNull(store.get(ClubhouseRoom.OFF_KEY), "the off switch is gone from the store");
        }
    }

    // ---- 0.41.0: the side rooms ----------------------------------------------------------------------

    /**
     * A server that already has its 0.40.0 room keeps its claim: the main room is not scanned again, only the side
     * rooms' new box is (empty: claimed), and the room is built once with both.
     */
    @Test
    void aBuiltServerKeepsItsClaimAndOnlyTheSideRoomsBoxIsScanned() {
        host.meta.put(ClubhouseRoom.CLAIM_KEY, ClubhouseRoom.claimText("games", MAIN));
        ClubhouseSite old = ClubhousePlanner.plan(MAIN);
        for (com.dierks.homecraft.games.gen.api.BlockOp op : old.plan().ops()) {
            host.world.put(op.x(), op.y(), op.z(), old.plan().blockOf(op)); // 0.40.0's room stands
        }
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "the new box is counted first");
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals(ClubhouseRoom.claimText("games", MAIN), host.meta.get(ClubhouseRoom.CLAIM_KEY), "unchanged");
        assertEquals(ClubhouseRoom.claimText("games", ANNEX), host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY));
        assertTrue(r.annexIn(), "with its side rooms");
        assertEquals(r.site().plan().ops().size(), host.world.count(DOME), "every block of the new plan is there"
                + " (plan 17: the high Parlor's box)");
        assertTrue(r.contains("games", BOX.minX() + 5.5, BOX.minY() + 1, BOX.minZ() + 40.5), "the Arcade Room is in");
        assertTrue(r.statusLines().stream().anyMatch(l -> l.startsWith("side rooms: the Arcade Room and the Trophy"
                + " Room")), r.statusLines().toString());
    }

    /**
     * Anything in the side rooms' box leaves the side rooms out, touching nothing: the main room opens as before (its
     * archways stay wall), and the status says why; {@code rebuild confirm} claims the box and builds them.
     */
    @Test
    void blocksInTheSideRoomsBoxLeaveThemOutUntilRebuildConfirm() {
        host.world.put(ANNEX.minX() + 5, ANNEX.minY() + 3, ANNEX.minZ() + 5, "minecraft:oak_planks");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertFalse(r.annexIn(), "left out");
        assertTrue(r.annexOut().contains("1 block") && r.annexOut().contains("rebuild confirm"), r.annexOut());
        assertEquals("minecraft:oak_planks", host.world.at(ANNEX.minX() + 5, ANNEX.minY() + 3, ANNEX.minZ() + 5),
                "nothing of anyone's was touched");
        assertNull(host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY), "nor claimed");
        assertEquals(MAIN, r.site().box(), "the main room alone");
        assertTrue(r.cabinetPlaces(ClubhouseSettings.KID_GAMES).isEmpty(), "no cabinets");
        assertTrue(r.pedestals().isEmpty() && r.doorSign("arcade") == null, "no trophies, no signs");
        assertTrue(r.statusLines().stream().anyMatch(l -> l.startsWith("side rooms: left out")), r.statusLines().toString());
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertTrue(r.annexIn(), "confirmed: claimed and built");
        assertEquals("minecraft:air", host.world.at(ANNEX.minX() + 5, ANNEX.minY() + 3, ANNEX.minZ() + 5));
        assertEquals(ClubhouseSettings.KID_GAMES.size(), r.cabinetPlaces(ClubhouseSettings.KID_GAMES).size(),
                "plan 11: one place a game, never a game twice (the room fills the rest: KidSet.fill)");
        assertEquals(ClubhousePlanner.CABINETS, r.generatedCabinetPlaces().size());
        assertEquals(11, r.pedestals().size(), "the podium's three and eight records (merged plan 17: in the trophy hall"
                + " upstairs, the secret room's front half, since the bigger Mini World took the Party Room's trophy end)");
        assertNotNull(r.doorSign("arcade"));
        assertNotNull(r.doorSign("trophy"));
    }

    /** The side rooms' box too close to another games area: they are left out, the main room opens. */
    @Test
    void aSideRoomsBoxTooCloseToAnythingLeavesThemOut() {
        host.annexProblems.add("clubhouse is only 4 blocks from fresh_parkour's half A (they must be 32 apart)");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertFalse(r.annexIn());
        assertTrue(r.annexOut().contains("fresh_parkour"), r.annexOut());
        assertEquals(0, host.world.count(ANNEX), "nothing written there");
    }

    /** Both rooms switched off: no side-rooms box is claimed, and the room is 0.40.0's main room. */
    @Test
    void bothRoomsOffClaimNothingNew() {
        ClubhouseRoom r = new ClubhouseRoom(host, SETTINGS.withRooms(false, false));
        r.start();
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertNull(host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY), "nothing claimed");
        assertNull(host.meta.get(ClubhouseRoom.WING_CLAIM_KEY), "nor the wing's new rows");
        assertEquals(MAIN, r.site().box());
        assertFalse(r.builtWith(SETTINGS, "games"), "switching a room on starts the room again");
        assertTrue(r.builtWith(SETTINGS.withRooms(false, false), "games"));
    }

    // ---- plan 13: the wing's 16 new rows --------------------------------------------------------------------

    /** A server whose side rooms stand (plan 12, claimed): only the 16 new rows are asked about and counted. */
    private void plan12Stands() {
        host.meta.put(ClubhouseRoom.CLAIM_KEY, ClubhouseRoom.claimText("games", MAIN));
        host.meta.put(ClubhouseRoom.ANNEX_CLAIM_KEY, ClubhouseRoom.claimText("games", ANNEX));
        ClubhouseSite was = ClubhousePlanner.plan(OLD, SETTINGS.rooms());
        for (com.dierks.homecraft.games.gen.api.BlockOp op : was.plan().ops()) {
            host.world.put(op.x(), op.y(), op.z(), was.plan().blockOf(op));
        }
    }

    /**
     * An existing server grows its side rooms once: its claims stay as they were, the 16 new rows are checked against
     * every other games area, counted (empty: they are sky), claimed on their own and built with the room; the next
     * start writes nothing.
     */
    @Test
    void aServerWithItsSideRoomsGrowsThemOnceClaimingOnlyTheNewRows() {
        plan12Stands();
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "the new rows are counted first");
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(ClubhouseRoom.claimText("games", MAIN), host.meta.get(ClubhouseRoom.CLAIM_KEY), "unchanged");
        assertEquals(ClubhouseRoom.claimText("games", ANNEX), host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY), "unchanged");
        assertEquals(ClubhouseRoom.claimText("games", WING), host.meta.get(ClubhouseRoom.WING_CLAIM_KEY),
                "the new rows claimed on their own");
        assertTrue(host.asked.contains(WING), "asked whether the new rows are clear of every other area first");
        assertTrue(r.annexIn() && r.wingIn() && r.wingOut() == null);
        assertEquals(DOME, r.site().box(), "grown: 32 x 16 x 64, and (plan 17) the 14 rows over it");
        assertEquals(r.site().plan().ops().size(), host.world.count(DOME), "every block of plan 17 is there");
        assertEquals(ClubhousePlanner.CABINETS, r.generatedCabinetPlaces().size(), "the four spare places too");
        assertEquals(1, r.parlorBoards().size(), "the sportsbook's board has its place");
        assertTrue(r.inArcadeRoom("games", BOX.minX() + 7.5, BOX.minY() + 1, BOX.minZ() + 55.5), "the new floor is in");
        assertTrue(host.logged.stream().anyMatch(l -> l.contains("claimed the side rooms' 16 new rows")), host.logged
                .toString());
        long writes = host.world.writes;
        ClubhouseRoom again = room();
        assertEquals(ClubhouseRoom.Phase.BUILDING, again.phase(), "all claimed: straight to the check");
        until(again, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(writes, host.world.writes, "built once: the next start writes nothing");
    }

    /**
     * Anything in the 16 new rows keeps the side rooms at their old size: plan 12's rooms, nothing of anyone's touched,
     * nothing claimed, a console line and the status saying why; {@code rebuild confirm} claims the rows and grows them.
     */
    @Test
    void blocksInTheNewRowsKeepTheOldSizeTouchingNothingUntilRebuildConfirm() {
        plan12Stands();
        host.world.put(WING.minX() + 5, WING.minY() + 3, WING.minZ() + 5, "minecraft:oak_planks");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertTrue(r.annexIn() && !r.wingIn(), "the side rooms stand, at their old size");
        assertTrue(r.wingOut().contains("1 block") && r.wingOut().contains("rebuild confirm"), r.wingOut());
        assertEquals(OLD, r.site().box(), "32 x 16 x 48, as before");
        assertEquals(ClubhousePlanner.plan(OLD, SETTINGS.rooms()).plan().hash(), r.site().plan().hash(),
                "the rooms at their old size (plan 12's, block for block: ClubhousePlannerTest)");
        assertEquals("minecraft:oak_planks", host.world.at(WING.minX() + 5, WING.minY() + 3, WING.minZ() + 5),
                "nothing of anyone's was touched");
        assertEquals(1, host.world.count(WING), "nothing else written there");
        assertNull(host.meta.get(ClubhouseRoom.WING_CLAIM_KEY), "nor claimed");
        assertTrue(host.logged.stream().anyMatch(l -> l.startsWith("WARNING Clubhouse: the side rooms keep their old"
                + " size - their 16 new rows have 1 block")), host.logged.toString());
        assertTrue(r.statusLines().stream().anyMatch(l -> l.contains("at their old size")), r.statusLines().toString());
        assertEquals(ClubhousePlanner.OLD_CABINETS, r.generatedCabinetPlaces().size(), "the nine places");
        assertTrue(r.parlorBoards().isEmpty(), "no room for the sportsbook's board at the old size");
        assertTrue(r.open(), "open all the same");
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertTrue(r.wingIn(), "confirmed: claimed and grown");
        assertEquals("minecraft:air", host.world.at(WING.minX() + 5, WING.minY() + 3, WING.minZ() + 5), "cleared");
        assertEquals(DOME, r.site().box(), "and (plan 17) the rows over it, empty, claimed with them");
        assertEquals(ClubhousePlanner.CABINETS, r.generatedCabinetPlaces().size());
    }

    /**
     * The 16 new rows too near another games area (a lava playroom set a little south, say): the side rooms keep their
     * old size, the rows are never written nor claimed, even by {@code rebuild confirm}, and nothing breaks.
     */
    @Test
    void newRowsTooNearAnotherAreaKeepTheOldSizeAndAreNeverWritten() {
        host.wingProblems.add("clubhouse is only 12 blocks from floor_is_lava (they must be 32 apart)");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertTrue(r.annexIn() && !r.wingIn() && r.open(), "a fresh server: built at the old size, open");
        assertTrue(r.wingOut().contains("floor_is_lava"), r.wingOut());
        assertEquals(OLD, r.site().box());
        assertEquals(0, host.world.count(WING), "not a block written there");
        assertNull(host.meta.get(ClubhouseRoom.WING_CLAIM_KEY));
        assertEquals(ClubhouseRoom.claimText("games", ANNEX), host.meta.get(ClubhouseRoom.ANNEX_CLAIM_KEY),
                "the first 16 rows are claimed as before");
        assertTrue(host.logged.stream().anyMatch(l -> l.contains("keep their old size") && l.contains("floor_is_lava")),
                host.logged.toString());
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 6_000);
        assertFalse(r.wingIn(), "rebuild confirm never claims past another area");
        assertEquals(0, host.world.count(WING));
        assertNull(host.meta.get(ClubhouseRoom.WING_CLAIM_KEY));
    }

    // ---- plan 17: the 14 rows over the box, for the high Parlor ------------------------------------------------

    /** A server whose grown wing stands (plan 16, every claim but the rows over it): plan 16's room is there. */
    private void plan16Stands() {
        host.meta.put(ClubhouseRoom.CLAIM_KEY, ClubhouseRoom.claimText("games", MAIN));
        host.meta.put(ClubhouseRoom.ANNEX_CLAIM_KEY, ClubhouseRoom.claimText("games", ANNEX));
        host.meta.put(ClubhouseRoom.WING_CLAIM_KEY, ClubhouseRoom.claimText("games", WING));
        ClubhouseSite was = ClubhousePlanner.plan(BOX, SETTINGS.rooms());
        for (com.dierks.homecraft.games.gen.api.BlockOp op : was.plan().ops()) {
            host.world.put(op.x(), op.y(), op.z(), was.plan().blockOf(op));
        }
    }

    /**
     * An existing server grows its Parlor high once: its claims stay as they were, the 14 rows over the box are checked
     * against every other games area and the world's height, counted (empty: they are sky), claimed on their own, and
     * the room built once more: the old Parlor and secret room give way to the high Parlor and the attic, and not a
     * block of the old upstairs is left over (every block in the box is the new plan's); the next start writes nothing.
     */
    @Test
    void aPlan16ServerGrowsItsParlorHighOnceClaimingOnlyTheRowsOverIt() {
        plan16Stands();
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "the rows over it are counted first");
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertEquals(ClubhouseRoom.claimText("games", WING), host.meta.get(ClubhouseRoom.WING_CLAIM_KEY), "unchanged");
        assertEquals(ClubhouseRoom.claimText("games", LOFT), host.meta.get(ClubhouseRoom.LOFT_CLAIM_KEY),
                "the rows over it claimed on their own");
        assertTrue(host.asked.contains(LOFT), "asked whether they are clear of every other area (and the world's"
                + " height) first");
        assertTrue(r.loftIn() && r.loftOut() == null);
        assertEquals(DOME, r.site().box(), "32 x 39 x 64");
        assertEquals(r.site().plan().ops().size(), host.world.count(DOME), "every block in the box is plan 17's:"
                + " nothing of the old upstairs is left over");
        for (com.dierks.homecraft.games.gen.api.BlockOp op : r.site().plan().ops()) {
            assertEquals(FakeWorldPort.canonicalOf(r.site().plan().blockOf(op)), host.world.at(op.x(), op.y(), op.z()));
        }
        assertEquals(ClubhousePlanner.secretShelf(DOME), r.secretShelf(), "the secret room's places are the attic's");
        assertTrue(r.inParlor("games", DOME.minX() + 24.5, DOME.minY() + SecretParlor.FLOOR + 1, DOME.minZ() + 40.5), "the Parlor is the"
                + " whole upstairs now");
        assertTrue(r.inSecretRoom("games", r.secretArrival().x(), r.secretArrival().y(), r.secretArrival().z()));
        assertTrue(r.statusLines().stream().anyMatch(l -> l.contains("the great house")), r.statusLines().toString());
        assertTrue(host.logged.stream().anyMatch(l -> l.contains("claimed the 14 empty rows over it")),
                host.logged.toString());
        long writes = host.world.writes;
        ClubhouseRoom again = room();
        assertEquals(ClubhouseRoom.Phase.BUILDING, again.phase(), "all claimed: straight to the check");
        until(again, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(writes, host.world.writes, "built once: the next start writes nothing");
    }

    /**
     * Anything in the 14 rows over the box keeps the room at its old height: plan 16's Parlor and secret room, block for
     * block, nothing of anyone's touched, nothing claimed, a console line and the status saying why; {@code rebuild
     * confirm} claims the rows and builds the Parlor high.
     */
    @Test
    void blocksInTheRowsOverItKeepTheOldHeightTouchingNothingUntilRebuildConfirm() {
        plan16Stands();
        host.world.put(LOFT.minX() + 3, LOFT.minY() + 2, LOFT.minZ() + 40, "minecraft:oak_planks");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.wingIn() && !r.loftIn(), "the grown wing stands, at its old height");
        assertTrue(r.loftOut().contains("1 block") && r.loftOut().contains("rebuild confirm"), r.loftOut());
        assertEquals(BOX, r.site().box(), "32 x 16 x 64, as before");
        assertEquals(ClubhousePlanner.plan(BOX, SETTINGS.rooms()).plan().hash(), r.site().plan().hash(),
                "plan 16's rooms, block for block");
        assertEquals("minecraft:oak_planks", host.world.at(LOFT.minX() + 3, LOFT.minY() + 2, LOFT.minZ() + 40),
                "nothing of anyone's was touched");
        assertEquals(1, host.world.count(LOFT), "nothing else written there");
        assertNull(host.meta.get(ClubhouseRoom.LOFT_CLAIM_KEY), "nor claimed");
        assertTrue(host.logged.stream().anyMatch(l -> l.startsWith("WARNING Clubhouse: the rooms keep their old"
                + " height (the great house needs the rows over them) - the 14 rows over it have 1 block")), host.logged.toString());
        assertTrue(r.statusLines().stream().anyMatch(l -> l.contains("at their old height")), r.statusLines().toString());
        assertTrue(r.open(), "open all the same");
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.loftIn(), "confirmed: claimed and built high");
        assertEquals("minecraft:air", host.world.at(LOFT.minX() + 3, LOFT.minY() + 2, LOFT.minZ() + 40), "cleared");
        assertEquals(DOME, r.site().box());
    }

    /**
     * The rows over the box past the world's height (an origin set high), or too near another games area: the room
     * keeps its old height, the rows are never written nor claimed, even by {@code rebuild confirm}, and nothing breaks.
     */
    @Test
    void rowsOverItPastTheWorldsHeightKeepTheOldHeightAndAreNeverWritten() {
        host.loftProblems.add("clubhouse needs y 176..189, but games has room for -56..183");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.wingIn() && !r.loftIn() && r.open(), "a fresh server: built at the old height, open");
        assertTrue(r.loftOut().contains("needs y"), r.loftOut());
        assertEquals(BOX, r.site().box());
        assertEquals(0, host.world.count(LOFT), "not a block written there");
        assertNull(host.meta.get(ClubhouseRoom.LOFT_CLAIM_KEY));
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertFalse(r.loftIn(), "rebuild confirm never claims past the world's height or another area");
        assertEquals(0, host.world.count(LOFT));
        assertNull(host.meta.get(ClubhouseRoom.LOFT_CLAIM_KEY));
    }

    /** A plan 18 server (0.68.0): the tall box claimed and built, its trophy hall plan 18's. */
    private ClubhouseSite plan18Stands() {
        plan16Stands();
        host.meta.put(ClubhouseRoom.LOFT_CLAIM_KEY, ClubhouseRoom.claimText("games", LOFT));
        ClubhouseSite now = ClubhousePlanner.plan(HIGH, SETTINGS.rooms());
        com.dierks.homecraft.games.gen.api.Plan was = OldTrophyHall.plan(now);
        for (com.dierks.homecraft.games.gen.api.BlockOp op : ClubhousePlanner.plan(BOX, SETTINGS.rooms()).plan().ops()) {
            host.world.put(op.x(), op.y(), op.z(), "minecraft:air");
        }
        for (com.dierks.homecraft.games.gen.api.BlockOp op : was.ops()) {
            host.world.put(op.x(), op.y(), op.z(), was.blockOf(op));
        }
        return new ClubhouseSite(was, now.spawns(), now.podium(), now.board(), now.inside(), now.more());
    }

    /**
     * Plan 19: a server with plan 18's room builds itself into the new trophy hall once: the dome's rows are counted and
     * claimed, everything outside the hall is right already (only the attic is written), not a block of the old hall is
     * left, and the next start writes nothing.
     */
    @Test
    void aPlan18ServerGetsTheDomeOnce() {
        plan18Stands();
        ClubhouseRoom r = room();
        assertEquals(ClubhouseRoom.Phase.SCANNING, r.phase(), "the dome's rows are counted first");
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.domeIn() && r.domeOut() == null);
        assertEquals(ClubhouseRoom.claimText("games", DOME_ROWS), host.meta.get(ClubhouseRoom.DOME_CLAIM_KEY));
        assertTrue(host.asked.contains(DOME_ROWS), "asked about every other area and the world's height first");
        assertEquals(DOME, r.site().box());
        assertEquals(r.site().plan().ops().size(), host.world.count(DOME), "every block is plan 19's");
        assertTrue(host.logged.stream().anyMatch(l -> l.contains("for the trophy hall's glass dome")),
                host.logged.toString());
        assertTrue(r.statusLines().stream().anyMatch(l -> l.contains("the trophy hall's dome (")),
                r.statusLines().toString());
        standOnTheirSteps(r, "the new hall");
        assertEquals(List.of(), ClubSave.spotProblems(r.site().plan(), r.spots()), "every place is right in HCM's own"
                + " room (3rd place's half step too)");
        long writes = host.world.writes;
        ClubhouseRoom again = room();
        until(again, ClubhouseRoom.Phase.READY, 6_000);
        assertEquals(writes, host.world.writes, "built once");
    }

    /** Anyone's block in the dome's rows, or rows past the world's height: the hall under its low ceiling, and why. */
    @Test
    void withoutItsRowsTheHallHasALowCeiling() {
        plan18Stands();
        host.world.put(DOME_ROWS.minX() + 3, DOME_ROWS.minY() + 2, DOME_ROWS.minZ() + 40, "minecraft:oak_planks");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.loftIn() && !r.domeIn() && r.open());
        assertTrue(r.domeOut().contains("1 block") && r.domeOut().contains("rebuild confirm"), r.domeOut());
        assertEquals(HIGH, r.site().box());
        assertEquals(1, host.world.count(DOME_ROWS), "nothing of anyone's was touched, nothing written");
        assertNull(host.meta.get(ClubhouseRoom.DOME_CLAIM_KEY));
        assertEquals(1, host.logged.stream().filter(l -> l.startsWith("WARNING Clubhouse: the trophy hall has no dome"
                + " - the 9 rows for it have 1 block")).count(), host.logged.toString());
        assertTrue(r.statusLines().stream().anyMatch(l -> l.contains("without its dome")), r.statusLines().toString());
        standOnTheirSteps(r, "the low hall");
        r.rebuild(true);
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.domeIn(), "confirmed: claimed and built");
        assertEquals("minecraft:air", host.world.at(DOME_ROWS.minX() + 3, DOME_ROWS.minY() + 2, DOME_ROWS.minZ() + 40));
        host.meta.remove(ClubhouseRoom.DOME_CLAIM_KEY);
        host.domeProblems.add("clubhouse needs y 190..198, but games has room for -56..183");
        ClubhouseRoom low = room();
        until(low, ClubhouseRoom.Phase.READY, 8_000);
        assertFalse(low.domeIn());
        assertTrue(low.domeOut().contains("needs y"), low.domeOut());
        low.rebuild(true);
        until(low, ClubhouseRoom.Phase.READY, 8_000);
        assertFalse(low.domeIn(), "never past the world's height or another area");
        assertNull(host.meta.get(ClubhouseRoom.DOME_CLAIM_KEY));
    }

    /**
     * A room the owner saved under plan 18 stays his, block for block, and so do its places: the door, the records, the
     * big cup and the ledges' cups where his hall has them, none of the new hall's gold edges or cushions; HCM's room
     * again is the new hall.
     */
    @Test
    void aRoomSavedUnderPlan18StaysAsItIsWithItsPlaces() {
        ClubhouseSite was = plan18Stands();
        host.saves.put("20261221-120000", ClubSave.text(was.plan(), OldTrophyHall.HIGH_HASH, ClubhousePlanner.regions(HIGH,
                ClubhousePlanner.Rooms.BOTH).keySet()));
        host.meta.put(ClubhouseRoom.SAVED_KEY, "20261221-120000");
        long writes = host.world.writes;
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertEquals("20261221-120000", r.savedId());
        assertEquals(writes, host.world.writes, "not a block of it is written");
        assertTrue(r.planChanged() && host.logged.stream().anyMatch(l -> l.contains("generated to see the new one")));
        ClubhousePlanner.Hall old = ClubhousePlanner.Hall.PLAN_18;
        assertEquals(ClubhousePlanner.secretCentre(DOME, old), r.secretCentre());
        assertEquals(ClubhousePlanner.secretArrival(DOME, old), r.secretArrival());
        assertEquals(ClubhousePlanner.secretExit(DOME, old), r.secretExit());
        assertEquals(ClubhousePlanner.secretShelf(DOME, old), r.secretShelf());
        assertEquals(ClubhousePlanner.pedestals(DOME, old), r.pedestals());
        standOnTheirSteps(r, "his hall");
        assertTrue(r.decor().stream().noneMatch(p -> p.key().startsWith(TrophyHall.DECOR)));
        int seats = r.seats().size();
        assertEquals(List.of(), ClubSave.spotProblems(r.site().plan(), r.spots()));
        // edit mode through a restart: read from the world
        assertTrue(r.generated(true).startsWith("&a"));
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertEquals(ClubhousePlanner.secretCentre(DOME), r.secretCentre(), "HCM's room again: the new hall");
        assertEquals(seats + 6, r.seats().size(), "and its two benches");
        assertTrue(r.decor().stream().anyMatch(p -> p.key().startsWith(TrophyHall.DECOR)));
        r.edit();
        Box attic = ClubhousePlanner.regions(DOME, ClubhousePlanner.Rooms.BOTH).get("secret.attic");
        for (int x = attic.minX(); x <= attic.maxX(); x++) { // his hall stands there, not a mix with the new podium
            for (int y = attic.minY() + 1; y <= attic.maxY(); y++) {
                for (int z = attic.minZ(); z <= attic.maxZ(); z++) {
                    host.world.put(x, y, z, "minecraft:air");
                }
            }
        }
        for (Map.Entry<Long, String> e : OldTrophyHall.blocks(ClubhousePlanner.plan(DOME).plan(), DOME).entrySet()) {
            long k = e.getKey();
            host.world.put((int) (k >> 38), (int) (k << 52 >>> 52), (int) (k << 26 >> 38), e.getValue());
        }
        ClubhouseRoom editing = room();
        editing.second();
        assertTrue(editing.editing());
        assertEquals(ClubhousePlanner.secretCentre(DOME, old), editing.secretCentre(), "editing: read from the world");
        assertTrue(host.world.tickets.isEmpty(), "the chunks let go again");
    }

    /**
     * A room the owner saved under plan 19 (its podium across the middle, its door in the north wall) stays his: the
     * winners, the door, the records, the ledges, the cushions and the gold edges where his hall has them; read from the
     * world too when he is editing.
     */
    @Test
    void aRoomSavedUnderPlan19KeepsItsOwnHall() {
        ClubhouseRoom first = room();
        until(first, ClubhouseRoom.Phase.READY, 8_000);
        ClubhouseSite now = ClubhousePlanner.plan(DOME, SETTINGS.rooms());
        Map<Long, String> hall = Plan19Hall.blocks(now.plan(), DOME);
        com.dierks.homecraft.games.gen.api.Plan was = OldTrophyHall.plan(now, hall);
        host.saves.put("20261222-120000", ClubSave.text(was, now.plan().hash(), ClubhousePlanner.regions(DOME,
                ClubhousePlanner.Rooms.BOTH).keySet()));
        host.meta.put(ClubhouseRoom.SAVED_KEY, "20261222-120000");
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertEquals("20261222-120000", r.savedId());
        ClubhousePlanner.Hall old = ClubhousePlanner.Hall.PLAN_19;
        r.edit();
        ClubhouseRoom editing = room();
        editing.second();
        assertTrue(editing.editing());
        for (ClubhouseRoom one : List.of(r, editing)) {
            assertEquals(ClubhousePlanner.secretArrival(DOME, old), one.secretArrival());
            assertEquals(ClubhousePlanner.secretExit(DOME, old), one.secretExit());
            assertEquals(ClubhousePlanner.secretShelf(DOME, old), one.secretShelf());
            assertEquals(ClubhousePlanner.pedestals(DOME, old), one.pedestals());
            assertEquals(ClubhousePlanner.roomPodium(DOME, old).get(1), one.podium(2));
            assertTrue(one.seats().containsAll(ClubhousePlanner.secretSeats(DOME, old)));
            assertEquals(TrophyHall.decor(DOME, old), one.decor().stream().filter(p -> p.key().startsWith(
                    TrophyHall.DECOR)).toList());
            standOnTheirSteps(one, "his hall");
        }
    }

    /**
     * The Parlor switched off (a father may well do that): the great house all the same (plan 20: it is not the Parlor's
     * alone any more), its attic over an empty, shut storey. With no side room at all the rows over the box are never
     * asked about.
     */
    @Test
    void theParlorOffIsTheGreatHouseWithoutIt() {
        ClubhouseSettings noParlor = new ClubhouseSettings(true, ClubhouseSettings.ORIGIN, 30, true, true, true, true,
                true, ClubhouseSettings.FIRST_SECONDS, true, true, ClubhouseSettings.KID_GAMES, true, true, false);
        ClubhouseRoom r = new ClubhouseRoom(host, noParlor);
        r.start();
        until(r, ClubhouseRoom.Phase.READY, 8_000);
        assertTrue(r.wingIn() && r.loftIn() && r.domeIn());
        assertEquals(DOME, r.site().box());
        assertNull(r.parlorStar(), "no way into a Parlor that isn't there");
        assertFalse(r.inParlor("games", DOME.minX() + 15.5, DOME.minY() + SecretParlor.FLOOR + 1, DOME.minZ() + 40.5));
        assertEquals(ClubhousePlanner.secretShelf(DOME), r.secretShelf());
        host.meta.clear();
        host.asked.clear();
        ClubhouseSettings none = new ClubhouseSettings(true, ClubhouseSettings.ORIGIN, 30, true, false, false, true,
                true, ClubhouseSettings.FIRST_SECONDS, true, true, ClubhouseSettings.KID_GAMES, true, false, false);
        new ClubhouseRoom(host, none).start();
        assertFalse(host.asked.contains(LOFT), "no side room: never asked about");
    }

    /**
     * The owner-built room's side-room spots: a cabinet per game where the admin stands (cleared one by one or all),
     * the trophy shelf running to their right, the two door signs over them; each read back after a restart.
     */
    @Test
    void anOwnerBuiltRoomsCabinetsShelfAndDoorSigns() {
        ClubhouseRoom r = room();
        r.here(new ClubhouseRoom.Place("games", 100.5, 70, 100.5, 0f));
        assertTrue(r.cabinet("whack_a_zombie", new ClubhouseRoom.Place("games", 103.7, 70, 98.2, 178f)).startsWith("&a"));
        r.cabinet("simon_says", new ClubhouseRoom.Place("games", 106.2, 70, 98.2, 180f));
        List<ClubhouseRoom.Cabinet> cabs = r.cabinetPlaces(List.of("simon_says", "whack_a_zombie", "snake"));
        assertEquals(List.of("simon_says", "whack_a_zombie"), cabs.stream().map(ClubhouseRoom.Cabinet::game).toList(),
                "only games with a cabinet");
        assertEquals(new ClubhousePlanner.Place3(103.5, 70, 98.5, 180f), cabs.get(1).at(),
                "on the block the admin stood on, squared");
        r.trophyRoom(new ClubhouseRoom.Place("games", 110.5, 71, 90.5, 0f)); // facing south: their right is west
        List<ClubhousePlanner.Pedestal> shelf = r.pedestals();
        assertEquals(11, shelf.size());
        assertEquals(110.5, shelf.get(0).trophy().x(), 1e-9);
        assertEquals(109.5, shelf.get(0).head().x(), 1e-9, "the head to the right of its trophy");
        assertEquals(108.5, shelf.get(1).trophy().x(), 1e-9, "the next pair beyond");
        assertTrue(r.inTrophyRoom("games", 104, 71, 91), "near the shelf");
        r.door("arcade", new ClubhouseRoom.Place("games", 100.5, 70, 95.5, 180f));
        assertEquals(new ClubhousePlanner.Place3(100.5, 70 + ClubhouseRoom.HAND_DOOR_UP, 95.5, 180f), r.doorSign("arcade"));
        assertNull(r.doorSign("trophy"));
        assertTrue(r.door("fish", null).startsWith("&c"), "only the two");

        ClubhouseRoom later = room(); // after a restart
        assertEquals(2, later.cabinetPlaces(List.of("simon_says", "whack_a_zombie")).size(), "read back");
        assertEquals(11, later.pedestals().size());
        assertNotNull(later.doorSign("arcade"));
        assertTrue(later.statusLines().stream().anyMatch(l -> l.equals("arcade cabinets whack_a_zombie, simon_says")),
                later.statusLines().toString());

        assertTrue(later.clearCabinet("whack_a_zombie").startsWith("&a"));
        assertEquals(List.of("simon_says"), later.handCabinetGames());
        assertTrue(later.clearCabinet("snake").startsWith("&7"), "nothing to clear");
        later.clearCabinet("all");
        assertTrue(later.handCabinetGames().isEmpty());
        assertNull(host.meta.get(ClubhouseRoom.CABINETS_KEY), "forgotten");
        later.trophyRoom(null);
        later.door("arcade", null);
        assertTrue(later.pedestals().isEmpty() && later.doorSign("arcade") == null, "cleared");
    }

    /** Cabinets stored with a bad part are read back without it. */
    @Test
    void storedCabinetsReadBackAndSkipJunk() {
        Map<String, ClubhouseRoom.Place> m = ClubhouseRoom.cabinetsOf("snake=games;1.00;2.00;3.00;90.00|junk|x=nope");
        assertEquals(List.of("snake"), List.copyOf(m.keySet()));
        assertEquals("snake=games;1.00;2.00;3.00;90.00", ClubhouseRoom.cabinetsText(m));
        assertTrue(ClubhouseRoom.cabinetsOf(null).isEmpty());
    }

    /**
     * 0.41.0: the admin's {@code cabinet} takes only an arcade cabinet game (a game of chance never), {@code clear}
     * takes one down, and {@code trophyroom} and {@code door} set and clear theirs.
     */
    @Test
    void theAdminsSideRoomCommands() {
        ClubhouseRoom r = room();
        r.here(new ClubhouseRoom.Place("games", 100.5, 70, 100.5, 0f));
        java.util.function.Function<String, com.dierks.homecraft.games.GameKind> kinds = id -> switch (id) {
            case "snake", "simon_says" -> com.dierks.homecraft.games.GameKind.CABINET;
            case "ore_slots" -> com.dierks.homecraft.games.GameKind.CHANCE;
            case "trials" -> com.dierks.homecraft.games.GameKind.TRIAL;
            default -> null;
        };
        ClubhouseRoom.Place at = new ClubhouseRoom.Place("games", 103.5, 70, 98.5, 180f);
        assertTrue(ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet", "Snake"}, at, kinds).startsWith("&a"));
        String chance = ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet", "ore_slots"}, at, kinds);
        assertTrue(chance.startsWith("&c") && chance.contains("game of chance"), chance);
        assertTrue(ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet", "trials"}, at, kinds).startsWith("&c"));
        assertTrue(ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet", "nope"}, at, kinds).startsWith("&c"));
        assertTrue(ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet"}, at, kinds).startsWith("&c"));
        assertEquals(List.of("snake"), r.handCabinetGames(), "only the cabinet game is set");
        assertTrue(ClubhouseAdmin.sideRoom(r, "cabinet", new String[]{"cabinet", "snake", "clear"}, at, kinds)
                .startsWith("&a"));
        assertTrue(r.handCabinetGames().isEmpty(), "cleared");
        ClubhouseAdmin.sideRoom(r, "trophyroom", new String[]{"trophyroom"}, at, kinds);
        assertEquals(11, r.pedestals().size());
        ClubhouseAdmin.sideRoom(r, "trophyroom", new String[]{"trophyroom", "clear"}, at, kinds);
        assertTrue(r.pedestals().isEmpty());
        assertTrue(ClubhouseAdmin.sideRoom(r, "door", new String[]{"door"}, at, kinds).startsWith("&c"));
        ClubhouseAdmin.sideRoom(r, "door", new String[]{"door", "trophy"}, at, kinds);
        assertNotNull(r.doorSign("trophy"));
        ClubhouseAdmin.sideRoom(r, "door", new String[]{"door", "trophy", "clear"}, at, kinds);
        assertNull(r.doorSign("trophy"));
    }

    // ---- 0.42.0: edit mode and saves ---------------------------------------------------------------------

    /** A built room, ready (the generated one with its side rooms). */
    private ClubhouseRoom built() {
        ClubhouseRoom r = room();
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertTrue(r.open() && r.verified(), r.statusLines().toString());
        return r;
    }

    private static List<String> reply(ClubhouseRoom r, boolean confirm) {
        List<String> out = new ArrayList<>();
        r.save(confirm, out::addAll);
        return out;
    }

    /**
     * Edit mode: the area guard is off and only an admin's edit goes through; nothing is built or checked meanwhile;
     * it survives a restart; visitors still come in.
     */
    @Test
    void editModeLetsAdminsChangeBlocksAndSurvivesARestart() {
        ClubhouseRoom r = built();
        assertTrue(r.guarded() && r.refuses(true), "guarded: even an admin is refused");
        assertTrue(r.edit().startsWith("&a"), "edit mode on");
        assertTrue(r.editing() && !r.guarded(), "the area guard is off");
        assertFalse(r.refuses(true), "an admin's edit goes through");
        assertTrue(r.refuses(false), "anyone else's is still refused");
        assertTrue(r.open() && r.spawn(0) != null, "visitors still come in");
        assertNull(r.job(), "nothing built or checked meanwhile");
        long writes = host.world.writes;
        ClubhouseRoom later = room(); // a restart
        assertTrue(later.editing() && later.open(), "edit mode survives a restart");
        assertNull(later.job(), "and nothing is put back at boot");
        assertEquals(writes, host.world.writes);
        assertTrue(later.statusLines().stream().anyMatch(l -> l.contains("EDIT MODE ON")), later.statusLines().toString());
    }

    /**
     * Save: without confirm it only says what it found (a spot a block covers, by name and place); with it, the blocks
     * as they stand are the room: kept as a save, edit mode off, guarded again, and a block changed later is put back
     * to the owner's, not HCM's.
     */
    @Test
    void aSaveKeepsTheOwnersBlocksAndPutsThemBack() {
        ClubhouseRoom r = built();
        r.edit();
        int[] mine = {BOX.minX() + 5, BOX.minY() + 1, BOX.minZ() + 21}; // air in the plan, in the 19th Hole
        host.world.put(mine[0], mine[1], mine[2], "minecraft:gold_block");
        ClubhouseSite.Spot arrival = r.spawn(0);
        host.world.put((int) Math.floor(arrival.x()), (int) arrival.y(), (int) Math.floor(arrival.z()),
                "minecraft:oak_planks"); // the owner covered an arrival spot
        List<String> preview = reply(r, false);
        assertTrue(preview.stream().anyMatch(l -> l.contains("arrival 1 at")), "the covered spot, by name: " + preview);
        assertTrue(preview.get(preview.size() - 1).contains("save confirm"), preview.toString());
        assertTrue(host.saves.isEmpty() && r.editing(), "nothing kept yet");
        host.now = 1_800_000_000_000L;
        List<String> saved = reply(r, true);
        assertEquals(1, host.saves.size(), saved.toString());
        String id = host.saves.firstKey();
        assertEquals(id, host.meta.get(ClubhouseRoom.SAVED_KEY));
        assertFalse(r.editing(), "edit mode off");
        assertNull(host.meta.get(ClubhouseRoom.EDIT_KEY));
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertTrue(r.verified() && r.guarded(), "built and checked from the save, guarded again");
        assertEquals(id, r.savedId());
        host.world.put(mine[0], mine[1], mine[2], "minecraft:dirt"); // something changed it
        ClubhouseRoom after = room(); // a crash and a restart
        until(after, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals("minecraft:gold_block", host.world.at(mine[0], mine[1], mine[2]), "put back as the owner saved it");
        assertTrue(after.statusLines().stream().anyMatch(l -> l.startsWith("room: your save " + id)),
                after.statusLines().toString());
    }

    /** Discard puts the room back; saves are listed newest first and only the newest five are kept; restore picks one. */
    @Test
    void discardSavesAndRestore() {
        ClubhouseRoom r = built();
        assertTrue(r.discard().startsWith("&7"), "not editing: nothing to discard");
        r.edit();
        int[] p = {BOX.minX() + 16, BOX.minY() + 1, BOX.minZ() + 13};
        host.world.put(p[0], p[1], p[2], "minecraft:gold_block");
        assertTrue(r.discard().startsWith("&a"));
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals("minecraft:air", host.world.at(p[0], p[1], p[2]), "discarded: HCM's room is put back");
        for (int n = 0; n < ClubhouseRoom.SAVES_KEPT + 2; n++) {
            r.edit();
            host.now = 1_800_000_000_000L + n * 60_000L;
            host.world.put(p[0], p[1], p[2], n % 2 == 0 ? "minecraft:gold_block" : "minecraft:iron_block");
            reply(r, true);
            until(r, ClubhouseRoom.Phase.READY, 5_000);
        }
        assertEquals(ClubhouseRoom.SAVES_KEPT, host.saves.size(), "only the newest five are kept");
        List<String> list = r.savesList();
        assertTrue(list.get(1).startsWith("&e1. ") && list.get(1).contains("(in use)"), "newest first, in use: " + list);
        assertTrue(r.restore(2).startsWith("&a"), "the one before");
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals("minecraft:iron_block", host.world.at(p[0], p[1], p[2]), "save 2 (the one before the newest) had iron");
        assertTrue(r.restore(9).startsWith("&c"), "no such save");
        String warn = r.generated(false);
        assertTrue(warn.contains("generated confirm"), "HCM's room again asks first: " + warn);
        assertTrue(r.generated(true).startsWith("&a"));
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals("minecraft:air", host.world.at(p[0], p[1], p[2]), "HCM's room again");
        assertNull(r.savedId());
        assertEquals(ClubhouseRoom.SAVES_KEPT, host.saves.size(), "the saves are kept for restore");
    }

    /** A save taken under another plan: kept, and the admins are told HCM's room changed. */
    @Test
    void anUpdatedPlanKeepsTheSaveAndSaysSo() {
        ClubhouseRoom r = built();
        r.edit();
        reply(r, true);
        until(r, ClubhouseRoom.Phase.READY, 5_000);
        String id = host.saves.firstKey();
        host.saves.put(id, host.saves.get(id).replaceFirst("generated [0-9a-f]+", "generated 000000000000"));
        ClubhouseRoom later = room();
        until(later, ClubhouseRoom.Phase.READY, 5_000);
        assertTrue(later.planChanged(), "HCM's plan changed since the save");
        assertTrue(later.statusLines().stream().anyMatch(l -> l.contains("plan changed")), later.statusLines().toString());
        assertEquals(id, later.savedId(), "the save is kept");
    }

    /**
     * The trophy hall's podium as plan 17 built it (three, two and one high, three rows nearer the door), in the world;
     * the one of now by the north wall is gone with it (a hall has one podium, and that one says which hall it is).
     */
    private void plan17Podium(Box b) {
        int[] h = ClubhousePlanner.hallAt(b);
        for (int u = 7; u <= 8; u++) {
            host.world.put(b.minX() + h[0] + u, b.minY() + h[1] + 2, b.minZ() + ClubhousePlanner.HALL_PODIUM_Z,
                    "minecraft:air");
        }
        String[] top = {"minecraft:gold_block", "minecraft:iron_block", "minecraft:waxed_copper_block"};
        for (int n = 0; n < 3; n++) {
            for (int dx = 0; dx < 2; dx++) {
                int x = b.minX() + h[0] + ClubhousePlanner.OLD_HALL_PODIUM_X[n] + dx;
                for (int j = 1; j <= 3; j++) {
                    host.world.put(x, b.minY() + h[1] + j, b.minZ() + ClubhousePlanner.MID_HALL_PODIUM_Z, "minecraft:air");
                    int high = ClubhousePlanner.ROOM_PODIUM_HEIGHT[n];
                    host.world.put(x, b.minY() + h[1] + j, b.minZ() + ClubhousePlanner.OLD_HALL_PODIUM_Z, j > high
                            ? "minecraft:air" : j == high ? top[n] : "minecraft:oak_planks");
                }
            }
        }
    }

    /** Each winner and each of the podium's cups and heads stands right on a block of the world. */
    private void standOnTheirSteps(ClubhouseRoom r, String when) {
        List<double[]> feet = new ArrayList<>();
        for (int n = 1; n <= 3; n++) {
            feet.add(new double[]{r.podium(n).x(), r.podium(n).y(), r.podium(n).z()});
            ClubhousePlanner.Pedestal p = r.pedestals().get(n - 1);
            feet.add(new double[]{p.trophy().x(), p.trophy().y(), p.trophy().z()});
            feet.add(new double[]{p.head().x(), p.head().y(), p.head().z()});
        }
        for (double[] at : feet) {
            int x = (int) Math.floor(at[0]);
            int z = (int) Math.floor(at[2]);
            int under = (int) Math.ceil(at[1]) - 1; // a slab's own block when the feet are half a block up
            assertNotEquals("minecraft:air", host.world.at(x, under, z), when + ": something under " + at[1]);
            assertFalse(host.world.at(x, under, z).endsWith("_carpet"), when + ": a step, not the floor");
            assertEquals("minecraft:air", host.world.at(x, under + 1, z), when + ": and nothing in the way");
        }
        assertEquals(3 + ClubhousePlanner.RECORD_PEDESTALS, r.pedestals().size());
    }

    /**
     * 0.68.0, plan 18 moved the trophy hall's podium. A room the owner saved, or was editing, keeps its own blocks
     * through the update, plan 17's podium among them: the winners, cups and heads go where it stands (not floating over
     * bare carpet three rows behind it), and to the new one once the room is HCM's again.
     */
    @Test
    void aSavedOrEditedRoomWithTheOldPodiumKeepsItsWinnersOnIt() {
        ClubhouseRoom r = built();
        Box b = r.site().box();
        assertEquals(DOME, b);
        standOnTheirSteps(r, "HCM's room");
        ClubhouseSite.Spot fresh = r.podium(1);
        r.edit();
        plan17Podium(b);
        // a restart while editing: read from the world, once its chunks load
        host.world.failLoads(b, true);
        ClubhouseRoom later = room();
        assertTrue(later.editing() && later.open(), "open meanwhile");
        host.world.failLoads(b, false);
        later.second();
        standOnTheirSteps(later, "editing through the update");
        assertNotEquals(fresh, later.podium(1));
        assertTrue(host.world.tickets.isEmpty(), "the chunks let go again: " + host.world.tickets);
        // saved: read from the save, at once and after a restart
        reply(later, true);
        until(later, ClubhouseRoom.Phase.READY, 5_000);
        standOnTheirSteps(later, "saved");
        ClubhouseRoom again = room();
        until(again, ClubhouseRoom.Phase.READY, 5_000);
        assertNotNull(again.savedId());
        standOnTheirSteps(again, "a save from before the update");
        assertNotEquals(fresh, again.podium(1));
        // HCM's room again: the new podium
        assertTrue(again.generated(true).startsWith("&a"));
        until(again, ClubhouseRoom.Phase.READY, 5_000);
        assertEquals(fresh, again.podium(1));
        standOnTheirSteps(again, "HCM's room again");
        // the room at its old height has a trophy hall too
        for (Box box : List.of(BOX, HIGH, DOME)) {
            Map<Long, String> plan = RegularSpots.blocks(ClubhousePlanner.plan(box).plan());
            assertFalse(ClubhousePlanner.oldPodium(box, at -> plan.get(RegularSpots.key(at[0], at[1], at[2]))),
                    "HCM's own plan has the new one");
        }
    }

    /** In an edited room a spot moves with its command and comes back with clear; arrival with spot arrival. */
    @Test
    void spotsMoveInAnEditedRoom() {
        ClubhouseRoom r = built();
        ClubhouseSite.Spot generated = r.podium(1);
        r.podium(1, new ClubhouseRoom.Place("games", BOX.minX() + 5.5, BOX.minY() + 1, BOX.minZ() + 20.5, 0f));
        assertEquals(generated, r.podium(1), "not editing: the generated room's own spot");
        r.edit();
        assertEquals(BOX.minX() + 5.5, r.podium(1).x(), 1e-9, "editing: the moved spot");
        assertTrue(r.clearSpot("podium", "1").startsWith("&a"));
        assertEquals(generated, r.podium(1), "cleared: the generated spot again");
        assertTrue(r.spotArrival(new ClubhouseRoom.Place("games", BOX.minX() + 5.5, BOX.minY() + 1, BOX.minZ() + 20.5,
                0f)).startsWith("&a"));
        assertEquals(BOX.minX() + 5.5, r.spawn(3).x(), 1e-9, "every arrival there");
        r.spotArrival(null);
        assertNotEquals(BOX.minX() + 5.5, r.spawn(3).x(), "the Foyer's spots again");
        assertFalse(r.hand(), "never the owner-built room");
    }

    /** 0.42.0, {@code models}: every model id with its size, and a word when CraftBridge isn't taking them. */
    @Test
    void theModelList() {
        List<String> lines = ClubhouseAdmin.models(null);
        for (com.dierks.homecraft.pack.ClubModels.Model m : com.dierks.homecraft.pack.ClubModels.all()) {
            assertTrue(lines.stream().anyMatch(l -> l.contains(m.id()) && l.contains("placeholder")), m.id());
        }
        assertTrue(lines.get(lines.size() - 1).contains("stand-ins"), "no CraftBridge: said");
    }
}
