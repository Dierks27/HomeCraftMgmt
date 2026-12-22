package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.chance.mobraces.RaceTrack;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.LegacyBoxes;
import com.dierks.homecraft.games.gen.api.Plan;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 17 (0.61.0; the owner: "the parlor is great - but we need to make the ceilings much taller ... the TV is in a
 * weird spot ... Maybe we remake the parlor again to give it more space?"): the high Parlor, the whole upstairs, 12
 * blocks of air to its beams, laid out again with the video wall high over the sports bar; the secret room up in the
 * attic over it, with the trophy hall (the weekly podium and the record pedestals) in its front half.
 */
class HighParlorTest {

    private static final Box MAIN = LegacyBoxes.clubhouse();
    /** The box at the old height (plan 16's, the rows over it not claimed), and the high one. */
    private static final Box LOW = Box.sized(MAIN.minX(), MAIN.minY(), MAIN.minZ(), 32, 16, ClubhouseSettings.SIZE_Z);
    private static final Box HIGH = Box.sized(MAIN.minX(), MAIN.minY(), MAIN.minZ(), 32, ClubhousePlanner.HIGH_Y,
            ClubhouseSettings.SIZE_Z);
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(HIGH);
    private static final ClubhouseSite LOW_SITE = ClubhousePlanner.plan(LOW);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    /**
     * Plan 17's high room, pinned: the merged plan 17, its ground floor from Hide and Seek's bigger Mini World (the cave,
     * the castle, the Mouse House, the toadstool, the shrink-bottle stand), its upstairs from the High Parlor (the high
     * Parlor, the attic and its trophy hall). The High Parlor's branch alone was 70833e01c7c3.
     */
    static final String HIGH_HASH = "41e1817d6aa0"; // plan 19: plan 18's (acdcc4603096) with the trophy hall made over (TrophyHallTest)

    private static final int F = ClubhousePlanner.UP_FLOOR;
    private static final int FEET = F + 1;

    private static String rel(Map<Long, String> b, Box box, int i, int j, int k) {
        return b.get(RegularSpots.key(box.minX() + i, box.minY() + j, box.minZ() + k));
    }

    private static String at(int i, int j, int k) {
        return rel(B, HIGH, i, j, k);
    }

    private static String id(String s) {
        return s == null ? "minecraft:air" : ClubhousePlanner.id(s);
    }

    /** Whether a body stands at box offset (i, FEET, k) on the Parlor's floor. */
    private static boolean stands(int i, int k) {
        return RegularSpots.standOn(B, HIGH.minX() + i, HIGH.minY() + FEET, HIGH.minZ() + k) >= 0;
    }

    @Test
    void theHighRoomIsPinnedAndTheOtherSizesAreKept() {
        assertEquals(HIGH_HASH, SITE.plan().hash(), "plan 17's high room is pinned: a change is a decision");
        assertEquals(19, ClubhousePlanner.ALGO);
        assertEquals(SITE.plan().hash(), ClubhousePlanner.plan(HIGH).plan().hash(), "the same box, the same room");
        assertEquals(ClubhousePlannerTest.OLD_HASH, ClubhousePlanner.plan(Box.sized(MAIN.minX(), MAIN.minY(),
                MAIN.minZ(), 32, 16, ClubhouseSettings.OLD_SIZE_Z)).plan().hash(), "a wing kept at its old size is plan"
                + " 12's room, block for block");
        assertEquals(ClubhousePlannerTest.HASH, LOW_SITE.plan().hash(), "a box kept at the old height: plan 16's Parlor");
        assertEquals(HIGH, SITE.box());
        for (String state : SITE.plan().palette()) {
            String name = id(state).substring("minecraft:".length()).toUpperCase(Locale.ROOT);
            assertNotNull(Material.getMaterial(name), "a block of the 26.2 API: " + state);
        }
        assertTrue(String.join(" ", SITE.plan().summary()).contains("the high Game Parlor"), SITE.plan().summary().toString());
    }

    /**
     * The rooms below the upstairs are the same blocks at either height (the main room, the Arcade Room, the Party
     * Room); everything new is from the upstairs' floor up, over the wing; over the main room the rows stay air.
     */
    @Test
    void nothingPokesOutAndTheRoomsBelowAreTheSame() {
        Map<Long, String> low = RegularSpots.blocks(LOW_SITE.plan());
        Set<Long> seen = new HashSet<>();
        for (BlockOp op : SITE.plan().ops()) {
            assertTrue(HIGH.contains(op.x(), op.y(), op.z()), "inside the claimed box: " + op);
            assertTrue(seen.add(RegularSpots.key(op.x(), op.y(), op.z())), "one op per block: " + op);
            int j = op.y() - HIGH.minY();
            int k = op.z() - HIGH.minZ();
            if (j > ClubhousePlanner.ROOF) {
                assertTrue(k >= ClubhousePlanner.MAIN_Z, "over the main room's roof the rows stay air: " + op);
            }
        }
        for (int x = HIGH.minX(); x <= HIGH.maxX(); x++) {
            for (int z = HIGH.minZ(); z <= HIGH.maxZ(); z++) {
                boolean wing = z - HIGH.minZ() >= ClubhousePlanner.MAIN_Z;
                int top = wing ? F - 1 : ClubhousePlanner.ROOF;
                for (int y = HIGH.minY(); y <= HIGH.minY() + top; y++) {
                    long key = RegularSpots.key(x, y, z);
                    assertEquals(low.get(key), B.get(key), "the same block below the upstairs at " + (x - HIGH.minX())
                            + "," + (y - HIGH.minY()) + "," + (z - HIGH.minZ()));
                }
            }
        }
        // the roofs: the Parlor's glass (or the attic's floor), the attic's glass; the walls closed all round
        for (int i = 0; i <= 31; i++) {
            for (int k = ClubhousePlanner.MAIN_Z; k < HIGH.sizeZ(); k++) {
                String roof = at(i, ClubhousePlanner.HIGH_ROOF, k);
                assertNotNull(roof, "the Parlor is closed over " + i + "," + k);
                boolean attic = i >= ClubhousePlanner.ATTIC_X0 && i <= ClubhousePlanner.ATTIC_X0 + 15;
                assertEquals(attic, !ClubhousePlanner.ROOF_GLASS.equals(roof), "glass, or the attic's floor: " + i + ","
                        + k);
                if (attic) { // plan 19: the trophy hall's low ceiling, coloured glass in a white edge
                    String over = id(at(i, ClubhousePlanner.ATTIC_ROOF, k));
                    assertTrue(over.endsWith("_stained_glass") || over.equals(ClubhousePlanner.MARBLE_WHITE), "the"
                            + " attic's roof: " + over);
                }
                assertNotNull(at(i, F, k), "the Parlor's floor is whole");
            }
        }
        for (int j = F; j <= ClubhousePlanner.HIGH_TOP; j++) {
            for (int a = 0; a <= 31; a++) {
                assertNotNull(at(a, j, ClubhousePlanner.MAIN_Z), "north wall");
                assertNotNull(at(a, j, HIGH.sizeZ() - 1), "south wall");
                assertNotNull(at(0, j, ClubhousePlanner.MAIN_Z + a), "west wall");
                assertNotNull(at(31, j, ClubhousePlanner.MAIN_Z + a), "east wall");
            }
        }
    }

    /**
     * The ceiling: from the carpet up, every place a body stands has six blocks of air at the least (only a hung
     * lantern, a chandelier or the hanging TV comes lower than the beams, and none lower than {@link
     * ClubhousePlanner#HIGH_HANG}); nearly all of the floor has the whole twelve.
     */
    @Test
    void theParlorsClearHeightEverywhere() {
        Box in = ClubhousePlanner.parlorInside(HIGH);
        assertEquals(HIGH.minY() + ClubhousePlanner.HIGH_TOP, in.maxY(), "its air goes up to its beams");
        assertEquals(12, ClubhousePlanner.HIGH_TOP - FEET, "twelve blocks of air from the carpet to the beams");
        int places = 0;
        int whole = 0;
        Set<String> hung = Set.of("minecraft:iron_chain", "minecraft:lantern", "minecraft:white_candle",
                "minecraft:dark_oak_fence", ClubhousePlanner.PLANKS, ClubhousePlanner.TV_FRAME, ClubhousePlanner.TV_SCREEN);
        for (int i = 1; i <= 30; i++) {
            for (int k = ClubhousePlanner.MAIN_Z + 1; k <= HIGH.sizeZ() - 2; k++) {
                if (!stands(i, k)) {
                    continue;
                }
                places++;
                boolean clear = true;
                for (int j = FEET + 1; j < ClubhousePlanner.HIGH_TOP; j++) {
                    String s = at(i, j, k);
                    if (j < ClubhousePlanner.HIGH_HANG) {
                        assertNull(s, "air to " + ClubhousePlanner.HIGH_HANG + " over " + i + "," + k + ": " + j + " " + s);
                    } else if (s != null) {
                        clear = false;
                        assertTrue(hung.contains(id(s)), "only hung things up high: " + i + "," + j + "," + k + " " + s);
                    }
                }
                if (clear) {
                    whole++;
                }
            }
        }
        assertTrue(places > 600, "the whole floor: " + places);
        assertTrue(whole * 100 >= places * 90, "nine in ten places have the whole height: " + whole + " of " + places);
    }

    /**
     * Every machine, card table, back-row slot machine, the Scratch Ticket's booth and the Sports Board can be walked up
     * to from the arrival, with room in front: the block before each, and the one before that, is floor to stand on.
     * Every seat is reachable. The arrival lands in a clear patch facing the race table.
     */
    @Test
    void everyMachineAndTableIsReachableWithRoomInFront() {
        WalkGrid g = WalkGrid.of(SITE.plan());
        ClubhouseSite.Spot a = ClubhousePlanner.parlorArrival(HIGH);
        WalkGrid.Cell start = g.at(a.x(), a.y(), a.z());
        assertNotNull(start, "the arrival is a place to stand");
        int floor = g.floor(start);
        int ai = (int) Math.floor(a.x()) - HIGH.minX();
        int ak = (int) Math.floor(a.z()) - HIGH.minZ();
        for (int di = -1; di <= 1; di++) {
            for (int dk = -1; dk <= 1; dk++) {
                assertTrue(stands(ai + di, ak + dk), "a clear patch round the arrival: " + di + "," + dk);
            }
        }
        assertEquals(0f, a.yaw(), "facing in (south), to the race table");
        assertEquals(PARLOR_GAMES_SIZE, ClubhousePlanner.parlorMachines(HIGH).size());
        List<ClubhousePlanner.Place3> fronted = new ArrayList<>(ClubhousePlanner.parlorRow(HIGH));
        fronted.add(ClubhousePlanner.parlorTicket(HIGH));
        List<ClubhousePlanner.Place3> machines = ClubhousePlanner.parlorMachines(HIGH);
        for (int n = 0; n < machines.size(); n++) {
            ClubhousePlanner.Place3 m = machines.get(n);
            String game = ClubhousePlanner.PARLOR_GAMES.get(n);
            boolean table = game.equals("twenty_one") || game.equals("higher_lower") || game.equals("holdem");
            if (table) {
                int ti = (int) Math.floor(m.x()) - HIGH.minX();
                int tk = (int) Math.floor(m.z()) - HIGH.minZ();
                assertEquals(ClubhousePlanner.FELT_BLOCK, at(ti, FEET, tk), "cards on the felt: " + game);
                continue; // its chairs are checked as seats below
            }
            int i = (int) Math.floor(m.x()) - HIGH.minX();
            int k = (int) Math.floor(m.z()) - HIGH.minZ();
            assertEquals(ClubhousePlanner.MAT, at(i, F, k), "a mat under " + game);
            assertNull(at(i, FEET, k), "air where " + game + " stands");
            assertNull(at(i, FEET + 1, k));
            fronted.add(m);
        }
        fronted.add(ClubhousePlanner.parlorBoards(HIGH).get(0).at());
        for (ClubhousePlanner.Place3 m : fronted) {
            double rad = Math.toRadians(m.yaw());
            int dx = (int) Math.round(-Math.sin(rad));
            int dz = (int) Math.round(Math.cos(rad));
            int i = (int) Math.floor(m.x()) - HIGH.minX();
            int k = (int) Math.floor(m.z()) - HIGH.minZ();
            boolean board = m.equals(ClubhousePlanner.parlorBoards(HIGH).get(0).at());
            if (board) { // the board is on the media wall: its place is the aisle behind the counter, the stools face it
                assertTrue(stands(i, k), "the aisle in front of the board");
                assertEquals(floor, g.floor(g.at(m.x(), m.y(), m.z())), "reachable: the board's aisle");
                continue;
            }
            assertTrue(stands(i + dx, k + dz) && stands(i + 2 * dx, k + 2 * dz), "room in front of " + m);
            WalkGrid.Cell c = g.at(m.x() + dx, m.y(), m.z() + dz);
            assertNotNull(c, "a place in front of " + m);
            assertEquals(floor, g.floor(c), "reachable from the arrival: " + m);
        }
        List<ClubhousePlanner.Seat> seats = ClubhousePlanner.parlorSeats(HIGH);
        assertEquals(32, seats.size(), "four tables' sixteen chairs, five armchairs, seven stools, four by the high"
                + " tables");
        for (ClubhousePlanner.Seat s : seats) {
            WalkGrid.Cell c = g.cell((int) Math.floor(s.x()), (int) Math.floor(s.y()), (int) Math.floor(s.z()));
            assertNotNull(c, "a seat cell: " + s);
            assertEquals(floor, g.floor(c), "every seat can be walked to: " + s);
        }
    }

    private static final int PARLOR_GAMES_SIZE = ClubhousePlanner.PARLOR_GAMES.size();

    /**
     * The video wall: a flat rectangle of black concrete at least 7 x 4 and about 16:9, one block thick, in a frame of
     * polished blackstone, high over the counter, its face to the room; nothing of HCM's in front of it (air for six
     * blocks, and no TV, board or ticker over its face); every lounge armchair and bar stool faces it and sees it.
     */
    @Test
    void theVideoWallIsFlatFramedClearAndFacesTheLounge() {
        int[] v = ClubhousePlanner.videoWall(HIGH);
        assertNotNull(v);
        assertEquals(v[0], v[3], "flat: one x");
        int x = v[0] - HIGH.minX();
        int w = v[5] - v[2] + 1;
        int h = v[4] - v[1] + 1;
        assertTrue(w >= 7 && h >= 4, w + " x " + h);
        assertEquals(ClubhousePlanner.HIGH_VIDEO_W, w);
        assertEquals(ClubhousePlanner.HIGH_VIDEO_H, h);
        assertTrue(w / (double) h > 1.6 && w / (double) h < 2.0, "about 16:9: " + w + " x " + h);
        int y0 = v[1] - HIGH.minY();
        int z0 = v[2] - HIGH.minZ();
        for (int k = z0 - 1; k <= z0 + w; k++) {
            for (int j = y0 - 1; j <= y0 + h; j++) {
                boolean screen = k >= z0 && k < z0 + w && j >= y0 && j < y0 + h;
                assertEquals(screen ? ClubhousePlanner.TV_SCREEN : ClubhousePlanner.TV_FRAME, at(x, j, k),
                        "the screen in its frame at " + x + "," + j + "," + k);
                if (screen) {
                    assertNotNull(at(x + 1, j, k), "the wall behind it");
                    for (int d = 1; d <= 6; d++) {
                        assertNull(at(x - d, j, k), "nothing in front of the screen: " + (x - d) + "," + j + "," + k);
                    }
                }
            }
        }
        assertTrue(y0 >= FEET + 4, "high over the counter: its foot " + (y0 - FEET) + " over the floor");
        for (ClubhousePlanner.Tv tv : ClubhousePlanner.parlorTvs(HIGH)) {
            boolean over = tv.at().x() <= v[0] && tv.at().x() > v[0] - 6 && tv.at().y() + tv.height() / 2 > v[1]
                    && tv.at().z() > v[2] && tv.at().z() < v[5] + 1;
            assertTrue(!over, "no TV over the screen: " + tv);
        }
        ClubhousePlanner.Ticker tk = ClubhousePlanner.parlorTicker(HIGH);
        assertTrue(tk.at().y() + tk.height() <= v[1] + 1e-9, "the ticker runs along the frame's foot, under the screen");
        assertTrue(tk.length() >= w, "the screen's whole width");
        ClubhousePlanner.Board board = ClubhousePlanner.parlorBoards(HIGH).get(0);
        assertTrue(board.at().y() + board.height() <= v[1], "the Sports Board under it, not over it");
        // as drawn (SideRooms): the board's face, then its name over it, all under the ticker, which is under the screen
        double drawnTop = board.at().y() + SideRooms.BOARD_UP + Math.min(board.height(), SideRooms.BOARD_TOP) + 0.15 + 0.5;
        assertTrue(drawnTop <= tk.at().y(), "the board and its name are drawn under the ticker: " + drawnTop + " "
                + tk.at().y());
        assertTrue(Math.abs(board.at().z() - (v[2] + v[5] + 1) / 2.0) < 1e-9, "under its middle");
        // the lounge's armchairs and the bar's stools face it (east) and see it: the line from their eyes to the
        // screen's middle crosses nothing but air
        double cy = (v[1] + v[4] + 1) / 2.0;
        double cz = (v[2] + v[5] + 1) / 2.0;
        int watchers = 0;
        for (ClubhousePlanner.Seat s : ClubhousePlanner.parlorSeats(HIGH)) {
            boolean lounge = s.z() > HIGH.minZ() + ClubhousePlanner.HIGH_BAR_Z0
                    && s.z() < HIGH.minZ() + ClubhousePlanner.HIGH_BAR_Z1 + 1
                    && s.x() > HIGH.minX() + ClubhousePlanner.HIGH_LOUNGE_X0
                    && "RED".equals(s.color());
            if (!lounge) {
                continue;
            }
            watchers++;
            assertEquals(-90f, s.yaw(), "facing the video wall (east): " + s);
            double ex = s.x();
            double ey = s.y() + 1.1;
            double ez = s.z();
            for (double t = 0.08; t < 1; t += 0.01) {
                double px = ex + (v[0] - ex) * t;
                double py = ey + (cy - ey) * t;
                double pz = ez + (cz - ez) * t;
                String blk = B.get(RegularSpots.key((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)));
                assertNull(blk, "a clear view of the screen from " + s + " at " + px + "," + py + "," + pz);
            }
        }
        assertEquals(5 + 7, watchers, "five armchairs and seven stools");
    }

    /** The video wall's corners for the default site: world "games", the origin [6080, 160, 8544]. */
    @Test
    void theVideoWallsCornersForTheShippedSite() {
        Box shipped = ClubhouseSettings.defaults().highBox();
        assertArrayEquals(new int[]{6110, 176, 8589, 6110, 181, 8599}, ClubhousePlanner.videoWall(shipped));
        List<String> lines = SportsBar.videoWallLines("games", ClubhousePlanner.videoWall(shipped), true);
        assertTrue(lines.get(0).contains("6110 176 8589") && lines.get(0).contains("6110 181 8599"), lines.toString());
        assertTrue(lines.get(1).contains("/collins remove <name>") && lines.get(1).contains("create"), lines.toString());
        assertEquals(1, SportsBar.videoWallLines("games", ClubhousePlanner.videoWall(ClubhouseSettings.defaults()
                .box()), false).size(), "at the old height: where it is, nothing moved");
        assertTrue(SportsBar.videoWallLines("games", null, false).isEmpty());
        assertEquals(55, SportsBar.letters(ClubhousePlanner.parlorTicker(shipped).length()), "a longer ticker shows more");
        assertEquals(SportsBar.TICKER_WIDTH, SportsBar.letters(8), "0.60.0's as it was");
    }

    /** Mob Races' table is plan 16's, block for block (moved as one piece onto the middle line), with its way round. */
    @Test
    void mobRacesTableIsUnchangedBlockForBlock() {
        Map<Long, String> low = RegularSpots.blocks(LOW_SITE.plan());
        int lx = ClubhousePlanner.TRACK_X0;
        int hx = ClubhousePlanner.HIGH_TRACK_X0;
        for (int di = -1; di <= RaceTrack.LENGTH; di++) {
            for (int dk = -1; dk <= RaceTrack.DEPTH; dk++) {
                boolean table = di >= 0 && di < RaceTrack.LENGTH && dk >= 0 && dk < RaceTrack.DEPTH;
                for (int j = FEET; j <= FEET + 2; j++) {
                    int k = ClubhousePlanner.TRACK_Z0 + dk;
                    if (table) {
                        assertEquals(rel(low, LOW, lx + di, j, k), at(hx + di, j, k), "the table's blocks, as plan 16's");
                    }
                }
                if (!table) {
                    assertTrue(stands(hx + di, ClubhousePlanner.TRACK_Z0 + dk), "the way round it: " + di + "," + dk);
                }
            }
        }
        RaceTable.Frame lf = ClubhousePlanner.raceTable(LOW);
        RaceTable.Frame hf = ClubhousePlanner.raceTable(HIGH);
        assertEquals(new RaceTable.Frame(lf.ox() + hx - lx, lf.top(), lf.oz(), lf.ux(), lf.uz(), lf.wx(), lf.wz()), hf,
                "the same frame, moved");
        assertEquals(HIGH.minX() + 16.0, hf.ox() + RaceTrack.LENGTH / 2.0, 1e-9, "on the room's middle line");
        ClubhouseSite.Spot a = ClubhousePlanner.parlorArrival(HIGH);
        assertTrue(a.x() > hf.ox() && a.x() < hf.ox() + RaceTrack.LENGTH && a.z() < hf.oz(), "the arrival looks at it");
    }

    /**
     * The secret room in the attic: every trophy place (as many as plan 16's) on a ledge with air over it, the big cup's
     * pedestal, its arrival and its way out; its entrance (merged plan 17: the tiny dark door at the back of the Mini
     * World's cave) and the way back (into the cave) are the same at either height; it is shut off from the Parlor under
     * it.
     */
    @Test
    void theSecretRoomKeepsItsTrophyPlacesAndItsEntrance() {
        List<ClubhousePlanner.Place3> shelf = ClubhousePlanner.secretShelf(HIGH);
        assertEquals(ClubhousePlanner.secretShelf(LOW).size(), shelf.size(), "every trophy place");
        assertEquals(38, shelf.size());
        Box in = ClubhousePlanner.secretInside(HIGH);
        for (ClubhousePlanner.Place3 p : shelf) {
            int x = (int) Math.floor(p.x());
            int y = (int) Math.round(p.y());
            int z = (int) Math.floor(p.z());
            assertEquals(ClubhousePlanner.LEDGE_SLAB, B.get(RegularSpots.key(x, y - 1, z)), "on a ledge: " + p);
            assertNull(B.get(RegularSpots.key(x, y, z)), "air over it: " + p);
            assertTrue(in.contains(p.x(), p.y(), p.z()), "in the attic: " + p);
        }
        ClubhousePlanner.Place3 cup = ClubhousePlanner.secretCentre(HIGH);
        assertEquals(ClubhousePlanner.PEDESTAL, B.get(RegularSpots.key((int) Math.floor(cup.x()), (int) cup.y() - 1,
                (int) Math.floor(cup.z()))), "the big gold cup's pedestal");
        ClubhouseSite.Spot arrive = ClubhousePlanner.secretArrival(HIGH);
        assertTrue(in.contains(arrive.x(), arrive.y(), arrive.z()));
        assertTrue(RegularSpots.standOn(B, (int) Math.floor(arrive.x()), (int) arrive.y(), (int) Math.floor(arrive.z()))
                >= 0, "room to arrive");
        assertTrue(in.contains(ClubhousePlanner.secretExit(HIGH).x(), ClubhousePlanner.secretExit(HIGH).y(),
                ClubhousePlanner.secretExit(HIGH).z()), "its way out is in it");
        // merged plan 17: the High Parlor kept the Party Room's dark door where it was, but Hide and Seek's bigger Mini
        // World took that end, and its door is now the tiny one at the back of the cave; the tall box's is that one too,
        // and the way back lands in the cave (only the arrival upstairs is the attic's)
        ClubhousePlanner.Place3 door = ClubhousePlanner.secretDoor(HIGH);
        assertEquals(HIGH.minX() + ClubhousePlanner.CAVE_X0, (int) Math.floor(door.x()), "the cave's tiny door, not the"
                + " Party Room's old dark door: the Mini World took the trophy end");
        assertEquals(HIGH.minY() + 1, (int) door.y(), "on the Party Room's floor");
        assertEquals(HIGH.minZ() + ClubhousePlanner.CAVE_Z, (int) Math.floor(door.z()), "at the cave's back");
        assertTrue(ClubhousePlanner.tinySecretDoor(HIGH), "the half-size door, at either height");
        assertEquals(ClubhousePlanner.secretDoor(LOW), door, "the same cave door at either height");
        ClubhouseSite.Spot back = ClubhousePlanner.secretReturn(HIGH);
        assertEquals(ClubhousePlanner.secretReturn(LOW), back, "and the same way back, at either height");
        assertTrue(ClubhousePlanner.miniWorld(HIGH).contains(back.x(), back.y(), back.z()), "back into the cave, in the"
                + " Mini World: " + back);
        assertTrue(arrive.y() > HIGH.minY() + ClubhousePlanner.HIGH_TOP, "the arrival is the attic's, over the high"
                + " Parlor: " + arrive);
        for (int i = ClubhousePlanner.ATTIC_X0; i <= ClubhousePlanner.ATTIC_X0 + 15; i++) {
            for (int k = ClubhousePlanner.ATTIC_Z0; k < HIGH.sizeZ(); k++) {
                String fl = at(i, ClubhousePlanner.ATTIC_FLOOR, k);
                assertTrue(fl != null && !ClubhousePlanner.noFooting(fl), "the attic's floor is whole: " + i + "," + k);
            }
        }
        assertTrue(ClubhousePlanner.parlorInside(HIGH).maxY() < in.minY(), "the Parlor's air and the attic's never meet");
        Map<String, Box> regions = ClubhousePlanner.regions(HIGH, ClubhousePlanner.Rooms.BOTH);
        assertTrue(regions.containsKey("parlor.high") && regions.containsKey("secret.attic"), regions.keySet().toString());
        assertTrue(!regions.containsKey("parlor") && !regions.containsKey("secret"), "new names: a save before takes"
                + " these from the plan");
    }

    /**
     * The trophy hall (the Mini World took the Party Room's trophy end): the weekly podium and the eight record
     * pedestals are in the secret room's front half, at either height; "Photo time!" stands on the podium, three heights,
     * 1st in the middle and highest, each place in the middle of its plinth with air for a player; each record pedestal
     * pair has a cup's top and a head's top with air over them. The Party Room's trophy end has none now.
     */
    @Test
    void theTrophyHallHoldsThePodiumAndTheRecordPedestals() {
        for (ClubhouseSite site : List.of(SITE, LOW_SITE)) {
            Box box = site.box();
            Map<Long, String> b = RegularSpots.blocks(site.plan());
            Box room = ClubhousePlanner.secretInside(box);
            List<ClubhouseSite.Spot> p = site.podium();
            assertEquals(3, p.size());
            assertTrue(p.get(0).y() > p.get(1).y() && p.get(1).y() > p.get(2).y(), "1st highest: " + p);
            assertEquals((room.minX() + room.maxX() + 1) / 2.0, p.get(0).x(), 1e-9, "1st on the room's middle line");
            // plan 18: two blocks, one, and a half (a copper slab: its own block is the step)
            String[] tops = {ClubhousePlanner.GOLD, ClubhousePlanner.IRON, ClubhousePlanner.COPPER_STEP};
            for (int n = 0; n < 3; n++) {
                ClubhouseSite.Spot s = p.get(n);
                assertTrue(room.contains(s.x(), s.y(), s.z()), "in the trophy hall: " + s);
                int over = (int) Math.ceil(s.y());
                for (double dx : new double[]{-0.5, 0.5}) {
                    int x = (int) Math.floor(s.x() + dx);
                    int z = (int) Math.floor(s.z());
                    assertEquals(tops[n], b.get(RegularSpots.key(x, over - 1, z)), "on its plinth: " + s);
                    assertNull(b.get(RegularSpots.key(x, over, z)), "air at the feet");
                    assertNull(b.get(RegularSpots.key(x, over + 1, z)), "and at the head");
                    assertNull(b.get(RegularSpots.key(x, over + 2, z)), "and a block to spare (plan 18)");
                }
                assertEquals(180f, s.yaw(), "facing the door");
            }
            List<ClubhousePlanner.Pedestal> peds = ClubhousePlanner.pedestals(box);
            assertEquals(3 + ClubhousePlanner.RECORD_PEDESTALS, peds.size(), "the podium's three and eight records");
            for (ClubhousePlanner.Pedestal ped : peds) {
                for (ClubhousePlanner.Place3 q : List.of(ped.trophy(), ped.head())) {
                    assertTrue(room.contains(q.x(), q.y(), q.z()), "upstairs, in the trophy hall: " + q);
                    String under = b.get(RegularSpots.key((int) Math.floor(q.x()), (int) Math.round(q.y()) - 1,
                            (int) Math.floor(q.z())));
                    assertNotNull(under, "something to stand on: " + q);
                    assertNull(b.get(RegularSpots.key((int) Math.floor(q.x()), (int) Math.round(q.y()),
                            (int) Math.floor(q.z()))), "air over it: " + q);
                }
            }
            for (int n = 3; n < peds.size(); n++) {
                ClubhousePlanner.Place3 q = peds.get(n).trophy();
                assertEquals(ClubhousePlanner.PEDESTAL, b.get(RegularSpots.key((int) Math.floor(q.x()),
                        (int) Math.round(q.y()) - 1, (int) Math.floor(q.z()))), "a record pedestal");
            }
            // merged plan 17: no podium block and no pedestal left where the trophy end was (the Mini World's meadow now,
            // south of its lane; the doll's house's iron fridge is north of it)
            for (int i = ClubhousePlanner.TROPHY_X0 + 1; i <= ClubhousePlanner.TROPHY_X0 + 14; i++) {
                for (int k = ClubhousePlanner.LANE_Z1 + 1; k < box.sizeZ() - 1; k++) {
                    for (int j = 1; j <= 3; j++) {
                        String s = rel(b, box, i, j, k);
                        assertTrue(s == null || !(id(s).equals("minecraft:gold_block") || id(s).equals("minecraft:iron_block")
                                || id(s).equals("minecraft:waxed_copper_block") || id(s).equals("minecraft:quartz_pillar")),
                                "no podium or pedestal left in the Party Room: " + i + "," + j + "," + k + " " + s);
                    }
                }
            }
        }
        assertNotEquals(ClubhousePlanner.pedestals(LOW).get(0), ClubhousePlanner.pedestals(HIGH).get(0),
                "the attic's, up high, in a high box");
        assertTrue(SITE.in(SITE.podium().get(0).x(), SITE.podium().get(0).y(), SITE.podium().get(0).z()),
                "\"Photo time!\" is in the Clubhouse");
    }

    /** Every place a mob could stand in the high box, the attic and the Parlor's high corners too, is lit. */
    @Test
    void everyPlaceAMobCouldStandIsLit() {
        Plan plan = SITE.plan();
        Map<Long, Integer> light = new HashMap<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (BlockOp op : plan.ops()) {
            int l = ClubhousePlanner.lightOf(plan.blockOf(op));
            if (l > 0) {
                light.put(RegularSpots.key(op.x(), op.y(), op.z()), l);
                q.add(new int[]{op.x(), op.y(), op.z(), l});
            }
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (light.getOrDefault(RegularSpots.key(c[0], c[1], c[2]), 0) > c[3]) {
                continue;
            }
            for (int[] d : dirs) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                int z = c[2] + d[2];
                if (!HIGH.contains(x, y, z) || c[3] <= 1) {
                    continue;
                }
                String n = B.get(RegularSpots.key(x, y, z));
                if (n != null && !ClubhousePlanner.letsLight(n)) {
                    continue;
                }
                if (light.getOrDefault(RegularSpots.key(x, y, z), 0) < c[3] - 1) {
                    light.put(RegularSpots.key(x, y, z), c[3] - 1);
                    q.add(new int[]{x, y, z, c[3] - 1});
                }
            }
        }
        int places = 0;
        for (int x = HIGH.minX() + 1; x < HIGH.maxX(); x++) {
            for (int z = HIGH.minZ() + ClubhousePlanner.MAIN_Z + 1; z < HIGH.maxZ(); z++) {
                for (int y = HIGH.minY() + F + 1; y < HIGH.maxY(); y++) {
                    String here = B.get(RegularSpots.key(x, y, z));
                    String below = B.get(RegularSpots.key(x, y - 1, z));
                    if (below == null || ClubhousePlanner.noFooting(below)) {
                        continue;
                    }
                    if (here != null && !id(here).endsWith("_carpet") && !id(here).equals("minecraft:light")) {
                        continue;
                    }
                    places++;
                    int l = light.getOrDefault(RegularSpots.key(x, y, z), 0);
                    assertTrue(l >= 4, "lit at " + (x - HIGH.minX()) + "," + (y - HIGH.minY()) + "," + (z - HIGH.minZ())
                            + " over " + below + ": " + l);
                }
            }
        }
        assertTrue(places > 900, "the Parlor's floor, the attic's and every top: " + places);
    }

    /** The NPC regulars' Parlor places are all there in the high room (the slots, the race table, Twenty-One's chairs). */
    @Test
    void theRegularsPlacesInTheHighParlor() {
        List<RegularSpots.Spot> spots = RegularSpots.of(SITE, ClubhousePlanner.Rooms.BOTH);
        long slots = spots.stream().filter(s -> s.kind() == RegularSpots.Kind.SLOTS).count();
        long track = spots.stream().filter(s -> s.kind() == RegularSpots.Kind.TRACK).count();
        long table = spots.stream().filter(s -> s.kind() == RegularSpots.Kind.TABLE).count();
        assertEquals(ClubhousePlanner.PARLOR_ROW_GAMES.size() + 4, slots, "the back row's and the four machines'");
        assertEquals(RaceTrack.LENGTH, track, "both sides of the race table");
        assertEquals(4, table, "Twenty-One's chairs");
        assertTrue(spots.stream().noneMatch(s -> s.kind() == RegularSpots.Kind.TROPHY), "the trophy hall is upstairs,"
                + " behind the tiny door in the Mini World's cave: no regular stands there");
        Box parlor = ClubhousePlanner.parlorInside(HIGH);
        for (RegularSpots.Spot s : spots) {
            if (s.parlor()) {
                assertTrue(parlor.contains(s.x(), s.y(), s.z()), "in the Parlor: " + s);
            }
        }
    }

    /**
     * A save taken of the room before (plan 16, the old height) read into the high box: the rooms below are the
     * owner's, the high Parlor and the attic come from HCM's plan (their regions have new names).
     */
    @Test
    void aSaveFromBeforeGainsTheHighParlor() {
        Map<String, Box> lowRegions = ClubhousePlanner.regions(LOW, ClubhousePlanner.Rooms.BOTH);
        String text = ClubSave.text(LOW_SITE.plan(), LOW_SITE.plan().hash(), lowRegions.keySet());
        ClubSave.Saved saved = ClubSave.read(text, HIGH);
        Plan merged = ClubSave.merged(saved, SITE.plan(), ClubhousePlanner.regions(HIGH, ClubhousePlanner.Rooms.BOTH));
        Map<Long, String> m = RegularSpots.blocks(merged);
        Box up = new Box(HIGH.minX(), HIGH.minY() + F, HIGH.minZ() + ClubhousePlanner.MAIN_Z, HIGH.maxX(), HIGH.maxY(),
                HIGH.maxZ());
        for (BlockOp op : SITE.plan().ops()) {
            if (up.contains(op.x(), op.y(), op.z())) {
                assertEquals(SITE.plan().blockOf(op), m.get(RegularSpots.key(op.x(), op.y(), op.z())), "upstairs is"
                        + " the high Parlor's: " + op);
            }
        }
        for (BlockOp op : merged.ops()) {
            if (up.contains(op.x(), op.y(), op.z())) {
                assertEquals(B.get(RegularSpots.key(op.x(), op.y(), op.z())), merged.blockOf(op), "nothing of the old"
                        + " upstairs is left: " + op);
            }
        }
        // a save of the high room read back at the old height: its upstairs left out, the old one from the plan
        String high = ClubSave.text(SITE.plan(), SITE.plan().hash(), ClubhousePlanner.regions(HIGH,
                ClubhousePlanner.Rooms.BOTH).keySet());
        ClubSave.Saved back = ClubSave.read(high, LOW);
        for (BlockOp op : back.plan().ops()) {
            assertTrue(LOW.contains(op.x(), op.y(), op.z()));
        }
    }
}
