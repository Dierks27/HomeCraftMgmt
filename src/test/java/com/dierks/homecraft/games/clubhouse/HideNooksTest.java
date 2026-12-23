package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.68.0, Hide and Seek's hiding spots worked out from the room (the owner: "we need much better finders and much
 * better hiders"): read against the plan's own blocks at both heights. Every spot is a place a helper stands, walks to
 * from the post, in its area; a worked-out one is a corner out of sight of the start, never by the dance floor where
 * someone found sits out; there are many more than the hand-written list; and the choosing never puts two helpers in
 * one, nor one helper in the same spot round after round.
 */
class HideNooksTest {

    private static final Box BOX = HideSim.BOX;

    private static WalkGrid.Point post(Box box) {
        ClubhousePlanner.Place3 p = HideSpots.post(box);
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    @Test
    void everySpotIsAPlaceToHideAtBothHeights() {
        for (Box box : List.of(BOX)) { // (the great house's are written: HidePlacesTest)
            ClubhouseSite site = ClubhousePlanner.plan(box);
            WalkGrid grid = WalkGrid.of(site.plan(), List.of());
            HideSight sight = HideSight.of(site.plan(), ClubhousePlanner.miniWorld(box));
            RegularWays ways = new RegularWays(grid, null, null, null);
            ClubhouseSite.Spot c = HideSpots.count(box);
            WalkGrid.Point count = new WalkGrid.Point(c.x(), c.y(), c.z());
            int floor = grid.floor(grid.at(count));
            for (HideArea area : HideArea.values()) {
                List<HideNooks.Nook> pool = HideNooks.of(site, area);
                assertEquals(pool, HideNooks.find(grid, sight, box, area), area + ": the same every time");
                Set<Long> keys = new HashSet<>();
                Set<String> names = new HashSet<>();
                double last = Double.MAX_VALUE;
                for (HideNooks.Nook n : pool) {
                    String what = area + " " + n.name();
                    assertTrue(keys.add(n.key()), what + ": a place of its own");
                    assertTrue(names.add(n.name()), what + ": a name of its own");
                    assertTrue(n.score() <= last + 1e-9, what + ": best first");
                    last = n.score();
                    WalkGrid.Cell cell = n.cell();
                    assertEquals(cell, grid.at(n.point()), what + " is a place a body stands");
                    assertFalse(cell.seat(), what + " is not a seat");
                    assertEquals(floor, grid.floor(cell), what + " is reached on foot from the party floor");
                    assertTrue(HideArea.contains(area.boxes(box), cell.cx(), cell.h(), cell.cz()), what + " is in the area");
                    assertTrue(n.room().ordinal() <= area.ordinal(), what + ": its room is in the area");
                    assertNotNull(ways.route(post(box), n.point(), null), what + ": a helper walks there from the post");
                    if (n.named()) {
                        continue; // a hand-written spot: kept as it is
                    }
                    int[] cover = HideNooks.cover(sight, grid, cell);
                    assertEquals(n.cover(), cover[0]);
                    assertTrue(cover[0] >= 2 && cover[1] >= 1, what + ": cover on two sides side by side");
                    assertFalse(sight.sees(count, n.point()), what + ": out of sight of the count");
                    assertFalse(sight.sees(post(box), n.point()), what + ": out of sight of the post");
                    assertFalse(HideNooks.near(HideSpots.watch(box), n.point(), HideNooks.HOME_CLEAR),
                            what + ": clear of the dance floor where the found sit out");
                    assertTrue(n.seenFrom() <= HideNooks.SEEN_MAX || n.furniture(),
                            what + ": not in the open, or behind furniture");
                    for (HideNooks.Nook o : pool) {
                        if (o != n) {
                            assertTrue(Math.hypot(o.cell().cx() - cell.cx(), o.cell().cz() - cell.cz())
                                    + Math.abs(o.cell().h() - cell.h()) >= HideNooks.SPACING - 1e-9,
                                    what + " and " + o.name() + ": two spots, not one");
                        }
                    }
                }
            }
        }
    }

    @Test
    void thereAreManyMoreSpotsThanTheHandWrittenList() {
        Map<HideArea, Integer> sizes = new HashMap<>();
        for (HideArea area : HideArea.values()) {
            List<HideNooks.Nook> pool = HideNooks.of(HideSim.SITE, area);
            sizes.put(area, pool.size());
            List<String> names = pool.stream().map(HideNooks.Nook::name).toList();
            for (HideSpots.Spot s : HideSpots.of(HideSim.BOX, area)) {
                assertTrue(names.contains(s.name()), area + ": the hand-written " + s.name() + " is still a spot");
            }
            long worked = pool.stream().filter(n -> !n.named()).count();
            assertTrue(worked >= HideSpots.of(HideSim.BOX, area).size(), area + ": at least as many worked out as written by hand: "
                    + worked);
            assertTrue(pool.size() >= 2 * HideSpots.of(HideSim.BOX, area).size(), area + ": twice the old list or more, "
                    + pool.size());
        }
        System.out.println("Hide and Seek's hiding spots: " + sizes + " (the hand-written list had "
                + HideSpots.of(HideSim.BOX, HideArea.PARTY).size() + ", " + HideSpots.of(HideSim.BOX, HideArea.KIDS).size() + " and "
                + HideSpots.of(HideSim.BOX, HideArea.CLUBHOUSE).size() + ")");
        assertTrue(sizes.get(HideArea.PARTY) >= 20, "twenty or more in the Party Room alone");
        assertTrue(sizes.get(HideArea.CLUBHOUSE) > sizes.get(HideArea.KIDS)
                && sizes.get(HideArea.KIDS) > sizes.get(HideArea.PARTY), "more in a bigger area");
        // a spot in the Mini World is a hedge corner or a house's corner, found by the blocks, not written down
        Box mini = ClubhousePlanner.miniWorld(BOX);
        assertTrue(HideNooks.of(HideSim.SITE, HideArea.PARTY).stream().filter(n -> !n.named()
                && mini.contains(n.point().x(), n.point().y() + 0.1, n.point().z())).count() >= 8);
    }

    @Test
    void theScoreLikesCoverFurnitureFewEyesAndDistance() {
        double plain = HideNooks.score(2, false, 10, 8);
        assertTrue(HideNooks.score(3, false, 10, 8) > plain, "a third side covered is better");
        assertTrue(HideNooks.score(2, true, 10, 8) > plain, "behind furniture is better");
        assertTrue(HideNooks.score(2, false, 4, 8) > plain, "seen from fewer places is better");
        assertTrue(HideNooks.score(2, false, 10, 14) > plain, "further from the count is better");
        assertEquals(HideNooks.score(2, false, 10, 16), HideNooks.score(2, false, 10, 60), 1e-9,
                "but only up to sixteen blocks: a far room is no better than a far corner");
        assertEquals(3 * 2 + 2 - 0.25 * 10 + 0.25 * 8, HideNooks.score(2, true, 10, 8), 1e-9);
    }

    @Test
    void aCornerHasCoverOnTwoSidesSideBySideAndADoorwayHasNone() {
        WalkGrid grid = HideSim.GRID;
        HideSight sight = HideSim.SIGHT;
        // the maze's dead end: hedge on three sides
        WalkGrid.Cell dead = grid.at(HideSpots.point(BOX, HideSpots.ALL.get(0)));
        int[] cover = HideNooks.cover(sight, grid, dead);
        assertEquals(3, cover[0], "the maze's dead end: three sides");
        assertTrue(cover[1] >= 2, "two corners");
        assertTrue(cover[2] > 0, "a hedge is furniture (low, with a path behind it), not the room's wall");
        // the Party Room's archway: wall to its left and right only, no corner; the dance floor's middle: nothing
        WalkGrid.Cell arch = grid.at(BOX.minX() + ClubhousePlanner.ARCH_TROPHY_X0 + 0.5, BOX.minY() + 1,
                BOX.minZ() + ClubhousePlanner.MAIN_Z - 0.5);
        assertNotNull(arch);
        int[] door = HideNooks.cover(sight, grid, arch);
        assertEquals(0, door[1], "a doorway is no corner: " + door[0] + " sides");
        ClubhouseSite.Spot start = HideSpots.start(BOX);
        assertEquals(0, HideNooks.cover(sight, grid, grid.at(start.x(), start.y(), start.z()))[0], "open floor");
        for (HideArea a : HideArea.values()) {
            for (HideNooks.Nook n : HideNooks.of(HideSim.SITE, a)) {
                assertFalse(n.key() == arch.key(), "nobody hides in a doorway");
            }
        }
    }

    @Test
    void twoHelpersNeverShareASpotNorHideSideBySide() {
        for (HideArea area : HideArea.values()) {
            List<HideNooks.Nook> pool = HideNooks.of(HideSim.SITE, area);
            for (SkillLevel level : SkillLevel.values()) {
                for (long seed = 0; seed < 60; seed++) {
                    Random rng = new Random(seed);
                    List<HideNooks.Nook> taken = new ArrayList<>();
                    for (int n = 0; n < HideSeekSettings.HELPERS_MAX; n++) {
                        HideNooks.Nook pick = HideNooks.pick(pool, taken, List.of(), List.of(), level, rng);
                        assertNotNull(pick, area + ": a spot for every helper");
                        for (HideNooks.Nook t : taken) {
                            assertFalse(t.key() == pick.key(), "never the same spot");
                            assertTrue(Math.hypot(t.cell().cx() - pick.cell().cx(), t.cell().cz() - pick.cell().cz())
                                    + Math.abs(t.cell().h() - pick.cell().h()) >= HideNooks.APART - 1e-9,
                                    "never side by side: " + t.name() + " and " + pick.name());
                        }
                        taken.add(pick);
                    }
                }
            }
        }
        assertNull(HideNooks.pick(List.of(), List.of(), null, null, SkillLevel.EASY, new Random(1)), "no spots: none");
    }

    @Test
    void aHelperDoesNotHideInTheSameSpotRoundAfterRound() {
        List<HideNooks.Nook> pool = HideNooks.of(HideSim.SITE, HideArea.PARTY);
        for (SkillLevel level : SkillLevel.values()) {
            Random rng = new Random(7 + level.ordinal());
            java.util.ArrayDeque<Long> mine = new java.util.ArrayDeque<>();
            Set<Long> lately = new HashSet<>();
            Set<Long> used = new HashSet<>();
            for (int round = 0; round < 40; round++) {
                HideNooks.Nook pick = HideNooks.pick(pool, List.of(), mine, lately, level, rng);
                assertFalse(mine.contains(pick.key()), level + ", round " + round + ": not one of its last "
                        + HideAndSeek.SPOT_MEMORY + " (" + pick.name() + ")");
                assertFalse(lately.contains(pick.key()), level + ": not last round's");
                mine.addLast(pick.key());
                while (mine.size() > HideAndSeek.SPOT_MEMORY) {
                    mine.removeFirst();
                }
                lately = new HashSet<>(Set.of(pick.key()));
                used.add(pick.key());
            }
            assertTrue(used.size() >= HideNooks.CHOICE_MIN, level + ": varied spots over forty rounds: " + used.size());
        }
        // with everything used last round it still never takes its own again while there is another
        Set<Long> all = new HashSet<>();
        pool.forEach(n -> all.add(n.key()));
        HideNooks.Nook mineLast = pool.get(0);
        for (long seed = 0; seed < 30; seed++) {
            assertFalse(HideNooks.pick(pool, List.of(), List.of(mineLast.key()), all, SkillLevel.HARD, new Random(seed))
                    .key() == mineLast.key());
        }
    }

    @Test
    void easyPicksFromThemAllNormalFromTheBetterAndHardFromTheBest() {
        assertEquals(30, HideNooks.choice(SkillLevel.EASY, 30));
        assertEquals(20, HideNooks.choice(SkillLevel.NORMAL, 30));
        assertEquals(10, HideNooks.choice(SkillLevel.HARD, 30));
        assertEquals(HideNooks.CHOICE_MIN, HideNooks.choice(SkillLevel.HARD, 9), "never fewer than six to choose from");
        assertEquals(4, HideNooks.choice(SkillLevel.HARD, 4), "or all there are");
        List<HideNooks.Nook> pool = HideNooks.of(HideSim.SITE, HideArea.CLUBHOUSE);
        Map<SkillLevel, Double> mean = new HashMap<>();
        for (SkillLevel level : SkillLevel.values()) {
            double worst = pool.get(HideNooks.choice(level, pool.size()) - 1).score();
            double sum = 0;
            for (long seed = 0; seed < 300; seed++) {
                HideNooks.Nook n = HideNooks.pick(pool, List.of(), List.of(), List.of(), level, new Random(seed));
                assertTrue(n.score() >= worst - 1e-9, level + " picks within its share: " + n.name());
                sum += n.score();
            }
            mean.put(level, sum / 300);
        }
        assertTrue(mean.get(SkillLevel.HARD) > mean.get(SkillLevel.NORMAL)
                && mean.get(SkillLevel.NORMAL) > mean.get(SkillLevel.EASY), "better spots at a higher level: " + mean);
    }

    /** Sitting out: the dance floor is open floor in the Party Room, in every area, with places to stand and no spot near. */
    @Test
    void homeIsTheDanceFloorInEveryArea() {
        for (Box box : List.of(BOX, HideSim.SETTINGS.highBox())) {
            Box home = HideSpots.watch(box);
            ClubhouseSite.Spot at = HideSpots.watchSpot(box);
            assertTrue(home.contains(at.x(), at.y(), at.z()), "the watching spot is on it");
            WalkGrid grid = WalkGrid.of(ClubhousePlanner.plan(box).plan(), List.of());
            assertNotNull(grid.at(at.x(), at.y(), at.z()), "a place to stand");
            List<WalkGrid.Cell> cells = HideNpcs.homeCells(grid, box);
            assertTrue(cells.size() >= 30, "room for everyone found: " + cells.size());
            for (HideArea a : HideArea.values()) {
                assertTrue(HideArea.contains(a.boxes(box), at.x(), at.y(), at.z()), a + ": home is inside the area");
                for (int x = home.minX(); x <= home.maxX(); x++) {
                    for (int z = home.minZ(); z <= home.maxZ(); z++) {
                        assertTrue(HideArea.contains(a.boxes(box), x + 0.5, home.minY(), z + 0.5), "all of it");
                    }
                }
            }
            assertEquals(ClubhousePlanner.DANCE_X0, home.minX() - box.minX(), "the dance floor");
            assertEquals(ClubhousePlanner.DANCE_Z1, home.maxZ() - box.minZ());
        }
    }
}
