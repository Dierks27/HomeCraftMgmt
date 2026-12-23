package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Hide and Seek's NPC seekers run over the plan's own blocks (0.68.0; test-side): one simulated seeking at a skill
 * level, the seeker walking the real walk grid with the game's own brains ({@link NpcSeeker} on Easy, {@link SweepRun}
 * on Normal and Hard) and finding a hider by the game's own rule ({@link HideRules#inView}) with a line through the
 * plan's blocks ({@link HideSight}) where the live game asks the world.
 */
final class HideSim {

    static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    static final Box BOX = SETTINGS.box();
    static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX);
    static final WalkGrid GRID = WalkGrid.of(SITE.plan(), List.of());
    static final HideSight SIGHT = HideSight.of(SITE.plan(), ClubhousePlanner.miniWorld(BOX));
    static final RegularWays WAYS = new RegularWays(GRID, null, null, null);

    /** A house to look for somebody in. */
    record House(Box box, ClubhouseSite site, RegularWays ways, HideSight sight) {

        static House of(Box box) {
            ClubhouseSite site = ClubhousePlanner.plan(box);
            return new House(box, site, RegularWays.seek(site), HideSight.of(site.plan(), ClubhousePlanner.miniWorld(box)));
        }

        WalkGrid.Point count() {
            ClubhouseSite.Spot c = HideSpots.count(box);
            return new WalkGrid.Point(c.x(), c.y(), c.z());
        }
    }

    static final House LOW = House.of(BOX);
    /** The great house (plan 20). */
    static final House GREAT = House.of(SETTINGS.domeBox());
    static final UUID HIDER = UUID.nameUUIDFromBytes("hider".getBytes());

    private HideSim() {
    }

    static WalkGrid.Point count() {
        ClubhouseSite.Spot c = HideSpots.count(BOX);
        return new WalkGrid.Point(c.x(), c.y(), c.z());
    }

    /** Whether a seeker with feet at {@code at} facing {@code yaw} finds a hider at {@code hider} at this level. */
    static boolean finds(HideSeekSettings.Level level, WalkGrid.Point at, float yaw, WalkGrid.Point hider) {
        return finds(level, SIGHT, at, yaw, hider);
    }

    static boolean finds(HideSeekSettings.Level level, HideSight sight, WalkGrid.Point at, float yaw, WalkGrid.Point hider) {
        if (Math.abs(hider.y() - at.y()) > HideRules.NPC_UP) {
            return false;
        }
        double dist = Math.hypot(hider.x() - at.x(), hider.z() - at.z());
        boolean front = HideSight.inFront(at, yaw, hider, HideRules.VIEW_HALF);
        return HideRules.inView(dist, front, level.reach(), level.view()) && sight.sees(at, hider);
    }

    /**
     * One seeking in {@code area}: the tick the seeker found a hider who stays at {@code hider}, or -1 when the time
     * ran out.
     */
    static int round(SkillLevel skill, HideArea area, WalkGrid.Point hider, long seed, int seekTicks) {
        return round(LOW, skill, area, hider, seed, seekTicks);
    }

    /** The same in {@code house}: a curtain is lifted when its looker comes to it, and falls shut again. */
    static int round(House house, SkillLevel skill, HideArea area, WalkGrid.Point hider, long seed, int seekTicks) {
        HideSeekSettings.Level level = HideSeekSettings.defaults().level(skill);
        level = MouseTown.is(house.box()) ? level.great().mice() : ClubhousePlanner.high(house.box()) ? level.great() : level;
        HideCovers covers = HideCovers.of(house.site());
        HideSight sight = house.sight().with(covers);
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(house.ways(), house.box(), area.boxes(house.box()));
        List<HideNooks.Nook> nooks = HideNooks.of(house.site(), area);
        Random rng = new Random(seed);
        LookerBrain brain = level.sweep() ? new SweepSeeker(cells, nooks, sight, level.view(), rng, skill == SkillLevel.HARD)
                : new NpcSeeker(cells, nooks, rng);
        SweepRun run = new SweepRun(brain, covers, house.ways(), house.count(), HideSpots.COUNT_YAW, level.speed(),
                level.hearing());
        String open = null;
        int shut = 0;
        for (int t = 1; t <= seekTicks; t++) {
            if (t % 20 == 0) {
                run.listen(Map.of(HIDER, new SweepRun.Hider(hider, true)));
            }
            if (open != null && t >= shut) {
                covers.open(open, false);
                open = null;
            }
            WalkGrid.Point was = run.at();
            if (run.tick(t) == SweepRun.Did.LIFTED) {
                if (open != null) {
                    covers.open(open, false);
                }
                open = run.lifted().key();
                covers.open(open, true);
                shut = t + HideNpcs.LIFT_TICKS;
            }
            double step = Math.hypot(run.at().x() - was.x(), run.at().z() - was.z());
            if (step > run.perTick() + 1e-9) {
                throw new AssertionError("faster than its pace: " + step);
            }
            HidePlace in = covers.behind(run.at());
            if (in != null && covers.closed(in) && !in.equals(covers.behind(was)) && !in.equals(run.lifted())) {
                throw new AssertionError("it walked through the curtain of " + in.name() + " without lifting it");
            }
            if (t % HideNpcs.SEE_EVERY == 0 && finds(level, sight, run.at(), run.yaw(), hider)) {
                return t;
            }
        }
        return -1;
    }
}
