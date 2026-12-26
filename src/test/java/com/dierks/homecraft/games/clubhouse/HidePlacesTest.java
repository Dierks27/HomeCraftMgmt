package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The great house's hiding places (plan 20; the owner: "some great places and A LOT of them to hide in for hide and
 * seek"). Rules that hold for every one of them: it is walked into and out of, it hides as well as its level says, nobody
 * is ever stuck in it, whatever their size, helpers really get there in time, nothing of the house is in its way or it in
 * anything's, and nothing about any of them leads to the secret room or the Parlor.
 */
class HidePlacesTest {

    private static final HideSim.House HOUSE = HideSim.GREAT;
    private static final Box BOX = HOUSE.box();
    private static final WalkGrid GRID = HOUSE.ways().grid();
    private static final List<HidePlace> PLACES = HidePlaces.of(HOUSE.site());
    private static final HideCovers COVERS = HideCovers.of(HOUSE.site());
    private static final HideSight SIGHT = HOUSE.sight().with(COVERS);
    /** Everywhere anybody stands in a round, on both floors. */
    private static final List<WalkGrid.Cell> FLOOR = new ArrayList<>();

    static {
        for (int f : HOUSE.ways().floorsFrom(GRID.at(HOUSE.count()))) {
            GRID.cellsOf(f).stream().filter(c -> !c.seat()).forEach(FLOOR::add);
        }
    }

    private static WalkGrid.Point post() {
        ClubhousePlanner.Place3 p = HideSpots.post(BOX);
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    private static WalkGrid.Point feet(HidePlace p, int n) {
        return RegularWays.centre(GRID.at(p.at(BOX, n)));
    }

    @Test
    void thereAreALotOfThemAllOverTheHouse() {
        assertEquals(HidePlaces.ALL.size(), PLACES.size(), "every written one stands in the whole house");
        List<HidePlace> big = PLACES.stream().filter(p -> p.room() != HideRoom.MINI && !p.low()).toList();
        assertTrue(big.size() >= 70, "a lot of them for somebody of normal size: " + big.size());
        Map<HideRoom, Integer> rooms = new EnumMap<>(HideRoom.class);
        Map<SkillLevel, Integer> levels = new EnumMap<>(SkillLevel.class);
        Set<String> names = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (HidePlace p : PLACES) {
            rooms.merge(p.room(), 1, Integer::sum);
            levels.merge(p.level(), 1, Integer::sum);
            assertTrue(names.add(p.name()) && keys.add(p.key()), "each has a name of its own: " + p.name());
        }
        for (HideRoom r : HideRoom.values()) {
            if (r.area == HideArea.TOWN) {
                assertEquals(0, rooms.getOrDefault(r, 0), "Mouse Town's are its own");
                continue;
            }
            assertTrue(rooms.getOrDefault(r, 0) >= 2, "two or more " + r.where + ": " + rooms);
        }
        assertTrue(levels.get(SkillLevel.EASY) >= 25 && levels.get(SkillLevel.NORMAL) >= 30 && levels.get(SkillLevel.HARD) >= 10,
                "for a small child, for anybody, for a grown-up: " + levels);
        assertTrue(big.stream().filter(HidePlace::closed).count() >= 50, "most of them in something, not only behind it");
    }

    @Test
    void everyOneIsWalkedIntoAndOutOfWithoutAJump() {
        Set<Long> joined = new HashSet<>();
        FLOOR.forEach(c -> joined.add(c.key()));
        for (HidePlace p : PLACES) {
            for (int n = 0; n < p.cells().size(); n++) {
                WalkGrid.Cell c = GRID.at(p.at(BOX, n));
                assertNotNull(c, p.key());
                assertFalse(c.seat(), p.key() + " is no seat");
                assertTrue(joined.contains(c.key()), p.key() + ": on the floor everybody walks");
                assertNotNull(HOUSE.ways().route(post(), RegularWays.centre(c), null), p.key() + ": a way in");
                assertNotNull(HOUSE.ways().route(RegularWays.centre(c), post(), null), p.key() + ": and out");
            }
            WalkGrid.Cell out = GRID.at(p.outside(BOX));
            assertNotNull(out, p.key() + ": a step before it");
            double far = p.cells().stream().mapToDouble(c -> Math.hypot(c[0] - p.out()[0], c[2] - p.out()[2])).min().orElse(9);
            assertTrue(far <= 1.5 || !p.closed() && far <= 5, p.key() + ": right before it");
        }
    }

    /**
     * Big, small, or growing again in it: every block of every place has room for a whole body, and air over it. A mouse
     * hole has room for a mouse, who grows when she comes out ({@link ClubSizes}).
     */
    @Test
    void nobodyIsStuckInOneWhateverTheirSize() {
        Map<Long, String> blocks = RegularSpots.blocks(HOUSE.site().plan());
        for (HidePlace p : PLACES) {
            for (int[] c : p.cells()) {
                for (int up = 0; up < (p.low() ? 1 : 2); up++) {
                    String b = blocks.get(RegularSpots.key(BOX.minX() + c[0], BOX.minY() + c[1] + up, BOX.minZ() + c[2]));
                    assertTrue(WalkGrid.free(b) || up == 0 && WalkGrid.carpet(b) || p.low() && MouseHoles.TABLE_TOP.equals(b), p.key() + ": " + b);
                }
                double x = BOX.minX() + c[0] + 0.5;
                double y = BOX.minY() + c[1] + 0.05;
                double z = BOX.minZ() + c[2] + 0.5;
                assertTrue(HOUSE.site().in(x, y, z), p.key() + " is in the room: somebody standing up in it is not sent away");
                for (HideArea a : HideArea.HOUSE) {
                    if (a.ordinal() >= p.room().area.ordinal()) {
                        assertTrue(HideArea.contains(a.boxes(BOX), x, y, z), p.key() + " is in a round of " + a);
                    }
                }
            }
        }
    }

    @Test
    void eachHidesAsItsLevelSays() {
        WalkGrid.Point count = HOUSE.count();
        for (HidePlace p : PLACES) {
            WalkGrid.Point best = feet(p, 0);
            assertFalse(SIGHT.sees(count, best) || SIGHT.sees(post(), best), p.key() + " is not seen from where they start");
            int around = 0;
            int seen = 0;
            for (WalkGrid.Cell c : FLOOR) {
                WalkGrid.Point from = RegularWays.centre(c);
                if (p.holds(BOX, from.x(), from.y(), from.z()) || Math.hypot(from.x() - best.x(), from.z() - best.z()) > 12) {
                    continue;
                }
                around++;
                boolean sees = SIGHT.sees(from, best);
                seen += sees ? 1 : 0;
                if (p.level() == SkillLevel.HARD && p.room() != HideRoom.MINI && COVERS.behind(from) == null) {
                    for (int n = 0; n < p.cells().size(); n++) {
                        assertFalse(SIGHT.sees(from, feet(p, n)), p.key() + ": nobody sees into it from " + c);
                    }
                }
            }
            if (p.level() == SkillLevel.HARD) {
                assertTrue(p.room() == HideRoom.MINI || p.closed(), p.key());
            } else if (p.level() == SkillLevel.NORMAL) {
                assertTrue(seen * 8 <= around, p.key() + " hides from nearly everywhere: " + seen + "/" + around);
            } else {
                boolean shows = seen > 0;
                for (int n = 1; n < p.cells().size() && !shows; n++) {
                    WalkGrid.Point at = feet(p, n);
                    shows = FLOOR.stream().anyMatch(c -> SIGHT.sees(RegularWays.centre(c), at));
                }
                assertTrue(shows, p.key() + ": something shows, for whoever looks well");
                assertTrue(p.room() == HideRoom.TOYS || p.room() == HideRoom.ARCADE || seen * 2 <= around,
                        p.key() + " still hides from half the places round it: " + seen + "/" + around);
            }
        }
    }

    /** Whoever stands in one looks out through its picture, and the picture is as big as what it hides. */
    @Test
    void fromInsideOneSeesOutAndFromOutsideNobodySeesIn() {
        for (HidePlace p : PLACES) {
            for (HidePlace.Cover c : p.covers()) {
                assertFalse(c.boxes().isEmpty());
                double[] b = c.boxes().getFirst();
                assertFalse(c.stops((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2, b[0] - 5, b[1] + 1, b[2] - 5),
                        p.key() + ": out, always");
                assertTrue(c.stops(b[0] - 5, b[1] + 0.5, b[2] - 5, (b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2),
                        p.key() + ": in, never");
            }
            if (!p.closed()) {
                continue;
            }
            int[] best = p.cells().getFirst();
            WalkGrid.Point in = feet(p, 0);
            WalkGrid.Point out = RegularWays.centre(GRID.at(p.outside(BOX)));
            HideCovers mine = HideCovers.of(HOUSE.site());
            HideSight sight = HOUSE.sight().with(mine);
            if (p.level() != SkillLevel.EASY) {
                assertFalse(sight.sees(out, in), p.key() + ": closed, it hides from right before it");
            }
            mine.open(p.key(), true);
            boolean any = p.low(); // (nobody big sees into a mouse hole: whoever lifts its cloth has looked, below)
            for (int n = 0; n < p.cells().size(); n++) {
                any |= sight.sees(out, feet(p, n));
            }
            assertTrue(any, p.key() + ": opened, whoever is in it is seen from before it (" + best[0] + "," + best[2] + ")");
            mine.open(p.key(), false);
            mine.missing(p.key(), true);
            assertFalse(mine.closed(p), p.key() + ": a picture that isn't there hides nobody");
        }
    }

    /**
     * Whoever looks finds whoever is in it, for every place: a big person sees into it from as near as finding takes, once
     * it is open; and in a mouse hole, where no big eye gets, there is a cloth or a board within an arm's reach, and whoever
     * lifts that has looked. (In the Mini World whoever looks is small.)
     */
    @Test
    void aFinderFindsWhoeverIsInAnyOfThem() {
        double reach = HideSeekSettings.defaults().findReach();
        for (HidePlace p : PLACES) {
            HideCovers mine = HideCovers.of(HOUSE.site());
            mine.open(p.key(), true);
            HideSight sight = HOUSE.sight().with(mine);
            WalkGrid.Point in = feet(p, 0);
            boolean seen = FLOOR.stream().map(RegularWays::centre).anyMatch(c -> Math.hypot(c.x() - in.x(), c.z() - in.z()) > 0.5
                    && (p.room() == HideRoom.MINI || sight.scale(c) == 1) && HideRules.near(c.x(), c.y(), c.z(), in.x(), in.y(), in.z(),
                    reach, HideRules.UP) && sight.sees(c, in));
            if (!p.low() || p.room() == HideRoom.MINI) {
                assertTrue(seen, p.key() + ": seen from within " + reach);
                continue;
            }
            assertTrue(p.closed(), p.key() + " has something to lift");
            List<ClubhousePlanner.Prop> taps = ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH).stream()
                    .filter(r -> r.key().startsWith(p.prefix() + "tap")).toList();
            for (int n = 0; n < p.covers().size(); n++) { // every side of it, for somebody standing before it
                String key = p.prefix() + "tap" + n + ".";
                assertTrue(taps.stream().filter(t -> t.key().startsWith(key)).anyMatch(t -> FLOOR.stream().map(RegularWays::centre)
                        .anyMatch(c -> sight.scale(c) == 1 && !p.holds(BOX, c.x(), c.y(), c.z()) && Math.abs(c.y() - t.y()) < 0.2
                                && Math.hypot(c.x() - t.x(), c.z() - t.z()) < 1.6)), key + " is before somebody's feet");
            }
            UUID her = UUID.nameUUIDFromBytes("her".getBytes());
            UUID helper = UUID.nameUUIDFromBytes("helper".getBytes());
            HideRound r = new HideRound(HideArea.CLUBHOUSE, new HideRound.Cast(her, "she", false),
                    List.of(new HideRound.Cast(helper, "a helper", true)), 0, 1, 1000, 1, true);
            r.tick(2);
            for (int n = 0; n < p.cells().size(); n++) {
                WalkGrid.Point at = feet(p, n);
                assertEquals(helper, HideAndSeek.inside(r, p, BOX, h -> at).id(), p.key() + ": lifted, and there it is");
            }
            assertNull(HideAndSeek.inside(r, p, BOX, h -> post()), "nobody in it, nobody found");
        }
        HidePlace clock = PLACES.stream().filter(p -> p.key().equals("clock")).findFirst().orElseThrow();
        HideRound r = new HideRound(HideArea.CLUBHOUSE, new HideRound.Cast(UUID.randomUUID(), "she", false),
                List.of(new HideRound.Cast(UUID.randomUUID(), "a helper", true)), 0, 1, 1000, 1, true);
        assertNull(HideAndSeek.inside(r, clock, BOX, h -> feet(clock, 0)), "into a clock one looks oneself");
    }

    /** A table top is no window: nobody looks down through it at whoever sits under the table; from the side they do. */
    @Test
    void nobodySeesThroughATableTop() {
        HideSight bare = HOUSE.sight();
        for (HidePlace p : PLACES) {
            if (!p.key().startsWith("tent")) {
                continue;
            }
            for (int[] c : p.cells()) {
                assertTrue(bare.lid(BOX.minX() + c[0], BOX.minY() + 1, BOX.minZ() + c[2]));
                double x = BOX.minX() + c[0] + 0.5;
                double y = BOX.minY() + 1;
                double z = BOX.minZ() + c[2] + 0.5;
                assertFalse(bare.clear(x, y + 2, z, x, y + 0.3, z), "straight down");
                assertFalse(bare.clear(x, y + 0.3, z, x, y + 2, z), "nor up");
                assertEquals(PartyRoom.MINI, bare.scale(new WalkGrid.Point(x, y, z)), "and whoever is there is small, whatever stands on it");
            }
            WalkGrid.Point in = feet(p, 0);
            assertTrue(bare.clear(in.x(), in.y() + 0.4, in.z() + 3, in.x(), in.y() + 0.2, in.z()), "in under it, low down");
            assertFalse(bare.clear(in.x(), in.y() + 0.9, in.z() + 3, in.x(), in.y() + 0.9, in.z()), "not along the board itself");
        }
    }

    @Test
    void nothingStandsInTheWayOfTheHouse() {
        Set<Long> taken = new HashSet<>();
        for (HidePlace p : PLACES) {
            for (int[] c : p.cells()) {
                assertTrue(taken.add(RegularSpots.key(c[0], c[1], c[2])), p.key() + " shares a block with another");
            }
        }
        List<ClubhousePlanner.Seat> seats = new ArrayList<>(ClubhousePlanner.seats(BOX));
        seats.addAll(ClubhousePlanner.arcadeSeats(BOX));
        seats.addAll(ClubhousePlanner.trophySeats(BOX));
        for (ClubhousePlanner.Seat s : seats) {
            assertFree(s.x(), s.y() - 0.5, s.z(), "a seat");
        }
        for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(BOX)) {
            assertFree(c.x(), c.y(), c.z(), "a machine");
            double yaw = Math.toRadians(c.yaw());
            assertFree(c.x() - Math.sin(yaw), c.y(), c.z() + Math.cos(yaw), "the place before a machine");
        }
        for (ClubhouseSite.Spot s : HOUSE.site().spawns()) {
            assertFree(s.x(), s.y(), s.z(), "an arrival spot");
        }
        for (Box b : List.of(GrandHall.toyNiche(BOX), HideSpots.watch(BOX), ClubhousePlanner.trampoline(BOX))) {
            for (HidePlace p : PLACES) {
                for (int[] c : p.cells()) {
                    assertFalse(p.closed() && b.contains(BOX.minX() + c[0] + 0.5, BOX.minY() + c[1] + 0.1, BOX.minZ() + c[2] + 0.5),
                            p.key() + " stands where something else is");
                }
            }
        }
        int[] juke = ClubhousePlanner.jukebox(BOX);
        int[] stand = ClubhousePlanner.stand(BOX);
        assertFree(juke[0] - 0.5, BOX.minY() + 1, juke[2] + 0.5, "the place before the jukebox");
        assertFree(stand[0] + 0.5, BOX.minY() + 1, stand[2] - 0.5, "the place before the shrink bottles");
        ClubMirrorSpot.Spot mirror = GrandHall.mirrorWall(BOX);
        for (double ahead : new double[]{0.5, 1.5, 2.5}) {
            assertFree(mirror.x(), mirror.y(), mirror.z() - ahead, "the place before the mirror");
        }
        // the walkers' ways: every place a regular goes to is still walked to, round the closed ones
        RegularWays ways = RegularWays.of(HOUSE.site(), ClubhousePlanner.Rooms.BOTH, HidePlaces.closedBoxes(BOX, PLACES));
        for (RegularSpots.Spot s : RegularSpots.of(HOUSE.site(), ClubhousePlanner.Rooms.BOTH)) {
            if (!s.parlor()) {
                assertNotNull(ways.walkIn(RegularWays.point(s)), "a regular still gets to " + s);
            }
        }
    }

    private static void assertFree(double x, double y, double z, String what) {
        HidePlace p = HidePlaces.at(BOX, PLACES.stream().filter(HidePlace::closed).toList(), x, y + 0.1, z);
        assertNull(p, what + " is in " + (p == null ? "" : p.name()));
    }

    /** December: the Elf, the reindeer, the tree and Santa stand beside the new furniture, never in it. */
    @Test
    void christmasStandsBesideThem() {
        Map<Long, String> blocks = RegularSpots.blocks(HOUSE.site().plan());
        List<ChristmasFunDecor.Place> all = new ArrayList<>(ChristmasFunDecor.elfSpots(blocks, BOX));
        assertEquals(ChristmasFunDecor.elves(BOX).size(), all.size(), "the Elf has all its places");
        for (ChristmasFunDecor.Place d : ChristmasFunDecor.deerPlaces(blocks, BOX)) {
            assertNotNull(d, "every reindeer has a place");
            all.add(d);
        }
        assertTrue(ChristmasFunDecor.deerPlaces(blocks, BOX).containsAll(ChristmasFunDecor.deerOwn(BOX)), "its own");
        for (ChristmasFunDecor.Place c : all) {
            for (HidePlace p : PLACES) {
                for (HidePlace.Cover cover : p.covers()) {
                    assertFalse(cover.holds(c.x(), c.y() + 0.4, c.z()), c.name() + " is in " + p.name());
                }
            }
        }
        for (Box keep : List.of(ChristmasDecor.keepOut(BOX))) {
            for (HidePlace p : PLACES) {
                for (Box b : HidePlaces.boxes(BOX, p)) {
                    assertFalse(p.closed() && keep.contains(b.minX() + 0.5, b.minY() + 0.1, b.minZ() + 0.5),
                            p.name() + " is where the tree stands");
                }
            }
        }
    }

    /** The fixed rule: nothing of all this is near the secret book, uses a bookcase, or touches the Parlor's storey. */
    @Test
    void noneOfThemLeadsToTheSecret() {
        ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(BOX);
        for (HidePiece piece : HideFurniture.ALL) {
            HidePlace p = piece.place();
            for (int[] c : p.cells()) {
                double d = Math.hypot(BOX.minX() + c[0] + 0.5 - book.x(), BOX.minZ() + c[2] + 0.5 - book.z())
                        + Math.abs(BOX.minY() + c[1] - book.y());
                assertTrue(d >= (c[1] >= GrandHall.DECK ? 9 : 4.5), p.key() + " is " + d + " blocks from it");
            }
            for (HidePiece.Edit e : piece.edits) {
                assertTrue(e.j() < GrandHall.DECK || p.room() == HideRoom.MINI || p.room() == HideRoom.SKYWALK || e.i() >= 24,
                        p.key() + " changes nothing upstairs but on the side that has neither the books nor the way up");
                assertFalse(e.block().contains("bookshelf"), p.key());
            }
            for (ClubhousePlanner.Prop r : piece.props) {
                assertTrue(r.y() + r.sy() < ClubhousePlanner.upFloor(BOX), p.key() + " stays under the Parlor's floor");
                assertFalse(r.what().toLowerCase().contains("book"), p.key() + " is no book");
                assertTrue(r.x() > 0 && r.x() < 32 && r.z() > 0 && r.z() < 64, p.key() + " is in the house");
            }
            assertFalse(p.name().toLowerCase().contains("parlor") || p.name().toLowerCase().contains("secret book"), p.name());
        }
        // without the places the same shelves stand: no bookcase was opened for one
        Map<Long, String> with = RegularSpots.blocks(HOUSE.site().plan());
        for (int k = 1; k <= 23; k++) {
            for (int j = 6; j <= 8; j++) {
                String b = with.get(RegularSpots.key(BOX.minX() + 1, BOX.minY() + j, BOX.minZ() + k));
                assertTrue(k == 1 || k == 7 || k == 8 || k == 13 || k == 18 || k == 24 || b != null, "a whole wall of shelves at " + k);
            }
        }
    }

    @Test
    void aRoomThatIsOffHasNone() {
        for (ClubhousePlanner.Rooms r : HouseCheck.combinations()) {
            ClubhouseSite site = ClubhousePlanner.plan(BOX, r);
            List<HidePlace> have = HidePlaces.of(site);
            Set<String> want = new HashSet<>();
            HidePlaces.ALL.stream().filter(p -> HidePlaces.stands(p, r)).forEach(p -> want.add(p.key()));
            Set<String> got = new HashSet<>();
            have.forEach(p -> got.add(p.key()));
            assertEquals(want, got, r.toString());
            Set<String> drawn = new HashSet<>();
            ClubhousePlanner.decor(BOX, r).forEach(p -> drawn.add(HidePlaces.keyOf(p.key())));
            for (HidePlace p : HidePlaces.ALL) {
                assertTrue(got.contains(p.key()) || !drawn.contains(p.key()), p.key() + " is drawn only where it stands");
                assertTrue(!p.closed() || !got.contains(p.key()) || drawn.contains(p.key()), p.key() + " is drawn");
            }
        }
        assertTrue(HidePlaces.of(HideSim.LOW.site()).isEmpty(), "an older house keeps its own corners");
        assertTrue(ClubhousePlanner.decor(HideSim.BOX, ClubhousePlanner.Rooms.BOTH).stream()
                .noneMatch(p -> p.key().startsWith(HidePlace.PREFIX)));
    }

    /** A room its owner saved with something else there: that place is gone, its picture too, and the rest stay. */
    @Test
    void aSavedRoomKeepsWhatFits() {
        var ops = new ArrayList<>(HOUSE.site().plan().ops());
        var palette = new ArrayList<>(HOUSE.site().plan().palette());
        palette.add("minecraft:diamond_block");
        ops.add(new com.dierks.homecraft.games.gen.api.BlockOp(BOX.minX() + 8, BOX.minY() + 1, BOX.minZ() + 1,
                (short) (palette.size() - 1)));
        var plan = com.dierks.homecraft.games.gen.api.Plan.of(HOUSE.site().plan().slot(), HOUSE.site().plan().algo(), 0L, BOX,
                palette, ops, List.of(), List.of(), null, List.of(), 0);
        ClubhouseSite s = HOUSE.site();
        ClubhouseSite saved = new ClubhouseSite(plan, s.spawns(), s.podium(), s.board(), s.inside(), s.more());
        assertEquals(PLACES.size() - 1, HidePlaces.of(saved).size());
        List<ClubhousePlanner.Prop> props = new ArrayList<>(ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH));
        HidePlaces.keepStanding(props, saved);
        assertTrue(props.stream().noneMatch(p -> p.key().startsWith("hide.clock.")), "no clock on a diamond block");
        assertTrue(props.stream().anyMatch(p -> p.key().startsWith("hide.coats.")));
        HidePlaces.keepStanding(props, null);
        assertTrue(props.stream().noneMatch(p -> p.key().startsWith(HidePlace.PREFIX)), "none in an owner-built room");
        assertTrue(props.stream().anyMatch(p -> p.key().startsWith("feast.")), "and nothing else is taken");
    }

    // ---- the pictures -------------------------------------------------------------------------------------------------

    @Test
    void everyPictureHasItsKeyAndOpensWithItsPlace() {
        Set<String> keys = new HashSet<>();
        for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH)) {
            assertTrue(keys.add(p.key()), "one of each key: " + p.key());
        }
        for (HidePiece piece : HideFurniture.ALL) {
            HidePlace p = piece.place();
            for (int n = 0; n < p.covers().size(); n++) {
                int c = n;
                assertTrue(piece.props.stream().anyMatch(r -> r.key().startsWith(p.prefix(c)) && (r.block() || p.low())), p.key());
                assertTrue(piece.props.stream().anyMatch(r -> r.key().startsWith(p.prefix() + "tap" + c + ".")),
                        p.key() + " answers a tap");
            }
            for (ClubhousePlanner.Prop r : piece.props) {
                assertEquals(p.key(), HidePlaces.keyOf(r.key()));
                if (r.look().equals("panel")) {
                    assertTrue(r.what().matches("#[0-9A-F]{8}") && r.sx() > 0 && r.sy() > 0, r.toString());
                    assertTrue(Long.parseLong(r.what().substring(1, 3), 16) >= 0x1A, "the game draws nothing fainter: " + r);
                }
            }
        }
        long drawn = HideFurniture.ALL.stream().mapToLong(h -> h.props.size()).sum();
        assertTrue(drawn <= 1780, "not more than a home computer draws easily: " + drawn);
    }

    /** Two patches in one plane, one over the other, would flicker: each layer of colour has its own. */
    @Test
    void noPatchFightsWithAnother() {
        List<String> bad = new ArrayList<>();
        for (HidePiece piece : HideFurniture.ALL) {
            List<ClubhousePlanner.Prop> flat = piece.props.stream().filter(p -> p.look().equals("panel")).toList();
            for (int n = 0; n < flat.size(); n++) {
                for (int m = n + 1; m < flat.size(); m++) {
                    ClubhousePlanner.Prop p = flat.get(n);
                    ClubhousePlanner.Prop q = flat.get(m);
                    boolean alongX = Math.abs(p.yaw()) != 90;
                    if (p.yaw() != q.yaw() || p.what().equals(q.what())
                            || Math.abs(alongX ? p.z() - q.z() : p.x() - q.x()) > 1e-4) {
                        continue;
                    }
                    double side = (p.sx() + q.sx()) / 2 - Math.abs(alongX ? p.x() - q.x() : p.z() - q.z());
                    double up = Math.min(p.y() + p.sy(), q.y() + q.sy()) - Math.max(p.y(), q.y());
                    if (side >= 1e-3 && up >= 1e-3) {
                        bad.add(p.key() + p.what() + " and " + q.key() + q.what());
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Opened, a cover's pictures gather at its side, inside where they were: none flies about the room. */
    @Test
    void anOpenCoverGathersAtItsSide() {
        for (HidePiece piece : HideFurniture.ALL) {
            HidePlace p = piece.place();
            for (int n = 0; n < p.covers().size(); n++) {
                HidePlace.Cover c = p.covers().get(n);
                for (ClubhousePlanner.Prop r : piece.props) {
                    if (!r.key().startsWith(p.prefix(n)) || !r.block()) {
                        continue;
                    }
                    var shut = new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(),
                            new org.joml.Vector3f(r.sx(), r.sy(), r.sz()), new org.joml.Quaternionf());
                    var open = ClubHides.gathered(shut, r.x(), r.y(), r.z(), r, c);
                    double x0 = r.x() + open.getTranslation().x;
                    double y0 = r.y() + open.getTranslation().y;
                    double z0 = r.z() + open.getTranslation().z;
                    assertTrue(x0 >= r.x() - 1.2 && x0 + open.getScale().x <= r.x() + r.sx() + 1.2, p.key());
                    assertTrue(z0 >= r.z() - 3.1 && z0 + open.getScale().z <= r.z() + r.sz() + 3.1, p.key());
                    assertTrue(y0 >= r.y() - 1e-3 && y0 + open.getScale().y <= r.y() + r.sy() + 4.1, p.key());
                    float left = open.getScale().x / r.sx() * (open.getScale().y / r.sy()) * (open.getScale().z / r.sz());
                    assertEquals(ClubHides.GATHERED, left, 1e-4, p.key() + ": one way, to a sliver");
                }
            }
        }
        // a patch on a wall that faces east goes the way its curtain goes
        HidePlace.Cover north = new HidePlace.Cover(List.of(new double[]{0, 1, 0, 1, 3, 4}), HidePlace.Side.NORTH);
        ClubhousePlanner.Prop patch = new ClubhousePlanner.Prop("k", "#FFFFFFFF", false, 1, 1, 3, -90f, 1, 1, 1, "panel");
        var shut = ClubDecor.patch(1, 1);
        var open = ClubHides.gathered(shut, 1, 1, 3, patch, north);
        double yaw = Math.toRadians(-90);
        double wz = 3 + open.getTranslation().x * Math.sin(yaw) + open.getTranslation().z * Math.cos(yaw)
                + 0.0125 * open.getScale().x * Math.sin(yaw);
        assertTrue(wz > 0 && wz < 0.3, "it is at the north end now: " + wz);
        assertEquals(shut.getScale().x * ClubHides.GATHERED, open.getScale().x, 1e-4);
    }

    // ---- the helpers --------------------------------------------------------------------------------------------------

    @Test
    void helpersReallyGetThereWhileTheLookerCounts() {
        HideSeekSettings d = HideSeekSettings.defaults();
        for (HideArea a : HideArea.HOUSE) {
            for (HideNooks.Nook n : HideNooks.of(HOUSE.site(), a)) {
                List<RegularWalk.Leg> way = HOUSE.ways().route(post(), n.point(), null);
                assertNotNull(way, n.name());
                int ticks = new RegularWalk(way, 0f).ticks();
                assertTrue(ticks * 50L < d.countMs(a, true), n.name() + " takes " + ticks / 20 + " s in " + a);
                RegularWalk walk = new RegularWalk(way, 0f);
                HidePlace through = null;
                while (!walk.done()) {
                    WalkGrid.Point was = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
                    walk.step();
                    assertTrue(Math.hypot(walk.x() - was.x(), walk.z() - was.z()) <= RegularWalk.PER_TICK + 1e-9
                            && Math.abs(walk.y() - was.y()) < 0.6, n.name() + ": on foot all the way, up the stairs too: " + was);
                    HidePlace p = COVERS.behind(new WalkGrid.Point(walk.x(), walk.y(), walk.z()));
                    if (p != null && !p.equals(n.place())) {
                        through = p;
                    }
                }
                assertTrue(through == null || n.place().key().equals("garden_shed"), n.name() + ": no way through "
                        + (through == null ? "" : through.name()));
                assertEquals(0, Math.hypot(walk.x() - n.point().x(), walk.z() - n.point().z()), 1e-6);
            }
        }
    }

    @Test
    void theDeckBringsNewPlacesEveryRoundByLevel() {
        List<HideNooks.Nook> pool = HideNooks.of(HOUSE.site(), HideArea.CLUBHOUSE);
        assertEquals(PLACES.size(), pool.size(), "the whole house plays with them all");
        for (SkillLevel level : SkillLevel.values()) {
            HideDeck deck = new HideDeck();
            Random rng = new Random(11);
            Map<String, Integer> lastRound = new HashMap<>();
            Map<SkillLevel, Integer> took = new TreeMap<>();
            int soon = 0;
            int even = 0;
            for (int round = 0; round < 40; round++) {
                List<HideNooks.Nook> taken = new ArrayList<>();
                Set<HideRoom> rooms = new HashSet<>();
                for (int n = 0; n < HideSeekSettings.HELPERS_MAX; n++) {
                    HideNooks.Nook nook = deck.next(pool, taken, level, rng);
                    assertNotNull(nook);
                    assertTrue(taken.stream().noneMatch(t -> t.key() == nook.key()), "never two in one place");
                    taken.add(nook);
                    rooms.add(nook.place().room());
                    took.merge(nook.place().level(), 1, Integer::sum);
                    Integer was = lastRound.put(nook.place().key(), round);
                    soon += was != null && round - was < 2 ? 1 : 0;
                }
                assertTrue(rooms.size() >= HideSeekSettings.HELPERS_MAX - 1, "all over the house: " + rooms);
                even += taken.stream().filter(HideDeck::hallSide).count() == 2 ? 1 : 0;
            }
            assertEquals(0, soon, level + ": nobody hides where somebody hid the round before");
            assertEquals(40, even, level + ": two in the hall and upstairs, two on the children's side, every round");
            int hard = took.getOrDefault(SkillLevel.HARD, 0);
            switch (level) {
                case EASY -> assertEquals(160, took.get(SkillLevel.EASY), "easy places only: " + took);
                case NORMAL -> assertEquals(160, took.get(SkillLevel.NORMAL), "normal places: " + took);
                case HARD -> assertTrue(hard > 90 && hard < 140, "mostly the hard ones: " + took);
            }
            assertTrue(lastRound.size() >= HideDeck.deck(pool, level).size() * 0.9, level + " uses its whole deck: "
                    + lastRound.size());
        }
    }

    /**
     * The Party Room alone is what a new screen starts on: there too the helpers are somewhere else each round. Easy has few
     * places of its own there, so normal ones are dealt in; but most of them stay easy.
     */
    @Test
    void thePartyRoomAloneIsNotKnownByHeartAfterTwoRounds() {
        List<HideNooks.Nook> party = HideNooks.of(HOUSE.site(), HideArea.PARTY);
        long floor = PLACES.stream().filter(p -> p.room() == HideRoom.PARTY).count();
        assertTrue(floor >= 10, "furniture on the party floor itself to hide in: " + floor);
        assertTrue(HideDeck.deck(party, SkillLevel.EASY).size() >= 8, "easy ones: " + HideDeck.deck(party, SkillLevel.EASY).size());
        for (SkillLevel level : SkillLevel.values()) {
            HideDeck deck = new HideDeck();
            Random rng = new Random(5);
            Set<String> before = Set.of();
            Set<String> ever = new HashSet<>();
            int again = 0;
            int own = 0;
            for (int round = 0; round < 30; round++) {
                List<HideNooks.Nook> taken = new ArrayList<>();
                Set<String> now = new HashSet<>();
                for (int n = 0; n < HideSeekSettings.HELPERS_MAX; n++) {
                    List<HideNooks.Nook> may = HideNooks.dealt(party, taken, level);
                    HideNooks.Nook nook = deck.next(may, taken, level, rng);
                    assertNotNull(nook, "the Party Room alone has enough for " + level);
                    taken.add(nook);
                    now.add(nook.place().key());
                    again += before.contains(nook.place().key()) ? 1 : 0;
                    own += nook.place().level() == level ? 1 : 0;
                }
                assertTrue(taken.stream().filter(HideNooks.Nook::potion).count() <= (level == SkillLevel.EASY ? 0 : 1), "one mouse at most");
                if (round < 10) {
                    ever.addAll(now);
                }
                before = now;
            }
            assertTrue(again <= 6, level + ": of 120, where one was the round before: " + again);
            assertTrue(ever.size() >= 14, level + ": different places in ten rounds: " + ever.size());
            assertTrue(own >= 50, level + ": most of them of that level: " + own);
        }
    }

    /** A helper pushed out of its place by a child gets another by the same rules as its first. */
    @Test
    void aSecondPlaceIsDealtLikeTheFirst() {
        List<HideNooks.Nook> pool = HideNooks.of(HOUSE.site(), HideArea.CLUBHOUSE);
        HideNooks.Nook hole = pool.stream().filter(HideNooks.Nook::potion).findFirst().orElseThrow();
        HideNooks.Nook clock = pool.stream().filter(n -> n.place().key().equals("clock")).findFirst().orElseThrow();
        assertTrue(HideNooks.dealt(pool, List.of(clock), SkillLevel.EASY).stream().noneMatch(HideNooks.Nook::potion), "Easy: never a mouse hole");
        assertTrue(HideNooks.dealt(pool, List.of(clock, hole), SkillLevel.HARD).stream().noneMatch(HideNooks.Nook::potion), "one mouse a round");
        assertEquals(pool, HideNooks.dealt(pool, List.of(clock), SkillLevel.NORMAL));
    }

    /** The hard places are where a grown-up has to climb the stairs for them too, and never by the books. */
    @Test
    void thereAreHardOnesOnBothSidesOfTheHouse() {
        List<HidePlace> hall = PLACES.stream().filter(p -> p.level() == SkillLevel.HARD && p.room().area == HideArea.CLUBHOUSE).toList();
        assertTrue(hall.size() >= 6, "in the hall and upstairs: " + hall.size());
        assertTrue(hall.stream().filter(p -> p.cells().getFirst()[1] >= GrandHall.DECK).count() >= 2, "some of them upstairs");
        for (HidePlace p : hall) {
            assertTrue(p.room() != HideRoom.LIBRARY && (p.cells().getFirst()[1] < GrandHall.DECK || p.room() == HideRoom.SKYWALK || p.cells().getFirst()[0] >= 24), p.key());
        }
    }

    /** A looker lifts curtains to find anybody behind them; the levels stay apart; nobody is found through a closed one. */
    @Test
    void lookersFindWhoeverHidesInThemFairly() {
        HideSeekSettings d = HideSeekSettings.defaults();
        for (HideArea area : HideArea.HOUSE) {
            double[] rate = new double[3];
            StringBuilder report = new StringBuilder("Lookers in the great house, " + area + ":");
            for (SkillLevel skill : SkillLevel.values()) {
                int seek = (int) (d.npcSeekMs(area, true, skill) / 50);
                int rounds = 0;
                List<Integer> times = new ArrayList<>();
                for (HideNooks.Nook n : HideNooks.of(HOUSE.site(), area)) {
                    for (long seed = 0; seed < 2; seed++) {
                        int t = HideSim.round(HOUSE, skill, area, n.point(), seed * 7919 + n.key(), seek);
                        rounds++;
                        if (t >= 0) {
                            times.add(t);
                        }
                    }
                }
                times.sort(null);
                rate[skill.ordinal()] = times.size() / (double) rounds;
                report.append(' ').append(skill).append(' ').append(times.size()).append('/').append(rounds).append(", median ")
                        .append(times.isEmpty() ? -1 : times.get(times.size() / 2) / 20).append(" s;");
            }
            System.out.println(report);
            assertTrue(rate[0] < rate[1] && rate[1] < rate[2] + 1e-9, "each level finds more: " + report);
            assertTrue(rate[0] > 0.06, "Easy finds somebody now and then, wherever they hide: " + report);
            assertTrue(rate[2] > 0.55, "Hard finds most: " + report);
        }
    }

    /** Broad shoulders in a sleeve are wider than a place: a helper is small in it while it is closed, and itself once it opens. */
    @Test
    void aHelperMakesItselfSmallBehindWhatIsClosed() {
        HideCovers covers = HideCovers.of(HOUSE.site());
        double sleeve = 9 * 0.9375 / 16; // half as wide as somebody broad in a coat, and half a hair-do
        for (HidePlace p : PLACES) {
            WalkGrid.Point in = feet(p, 0);
            assertEquals(p.closed() ? HideNpcs.SNUG : 1, HideNpcs.sizeOf(false, true, covers, in), p.name());
            assertEquals(1, HideNpcs.sizeOf(false, false, covers, in), p.name() + ": walking");
            assertEquals(PartyRoom.MINI, HideNpcs.sizeOf(true, true, covers, in), p.name() + ": small already");
            covers.open(p.key(), true);
            assertEquals(1, HideNpcs.sizeOf(false, true, covers, in), p.name() + ": it opened");
            covers.open(p.key(), false);
        }
        assertTrue(sleeve > 0.5 && sleeve * HideNpcs.SNUG < 0.38, "no wider than a curtain hangs from the middle of a place");
        WalkGrid.Point post = post();
        assertEquals(1, HideNpcs.sizeOf(false, true, covers, post), "in the open");
        assertEquals(1, HideNpcs.sizeOf(false, true, HideCovers.NONE, post), "a house without places");
    }
}
