package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Hide and Seek's NPC seekers run over the plan's own blocks (0.66.0; test-side): one simulated seeking at a skill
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
    static final UUID HIDER = UUID.nameUUIDFromBytes("hider".getBytes());

    private HideSim() {
    }

    static WalkGrid.Point count() {
        ClubhouseSite.Spot c = HideSpots.count(BOX);
        return new WalkGrid.Point(c.x(), c.y(), c.z());
    }

    /** Whether a seeker with feet at {@code at} facing {@code yaw} finds a hider at {@code hider} at this level. */
    static boolean finds(HideSeekSettings.Level level, WalkGrid.Point at, float yaw, WalkGrid.Point hider) {
        if (Math.abs(hider.y() - at.y()) > HideRules.NPC_UP) {
            return false;
        }
        double dist = Math.hypot(hider.x() - at.x(), hider.z() - at.z());
        boolean front = HideSight.inFront(at, yaw, hider, HideRules.VIEW_HALF);
        return HideRules.inView(dist, front, level.reach(), level.view()) && SIGHT.sees(at, hider);
    }

    /**
     * One seeking in {@code area}: the tick the seeker found a hider who stays at {@code hider}, or -1 when the time
     * ran out.
     */
    static int round(SkillLevel skill, HideArea area, WalkGrid.Point hider, long seed, int seekTicks) {
        HideSeekSettings.Level level = HideSeekSettings.defaults().level(skill);
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(GRID, BOX, area.boxes(BOX));
        Random rng = new Random(seed);
        if (!level.sweep()) {
            return easy(new NpcSeeker(cells, rng), level, hider, seekTicks);
        }
        SweepSeeker brain = new SweepSeeker(cells, HideNooks.of(SITE, area), SIGHT, level.view(),
                level.hearing() > 0 ? 0 : HideNpcs.NORMAL_WANDER, rng);
        SweepRun run = new SweepRun(brain, WAYS, count(), HideSpots.COUNT_YAW, level.speed(), level.hearing());
        for (int t = 1; t <= seekTicks; t++) {
            if (t % 20 == 0) {
                run.listen(Map.of(HIDER, new SweepRun.Hider(hider, true)));
            }
            WalkGrid.Point was = run.at();
            run.tick(t);
            double step = Math.hypot(run.at().x() - was.x(), run.at().z() - was.z());
            if (step > run.perTick() + 1e-9) {
                throw new AssertionError("faster than its pace: " + step);
            }
            if (GRID.at(run.at()) == null) {
                throw new AssertionError("off the walk grid at " + run.at());
            }
            if (t % HideNpcs.SEE_EVERY == 0 && finds(level, run.at(), run.yaw(), hider)) {
                return t;
            }
        }
        return -1;
    }

    private static int easy(NpcSeeker brain, HideSeekSettings.Level level, WalkGrid.Point hider, int seekTicks) {
        WalkGrid.Point at = count();
        RegularWalk walk = null;
        int look = 0;
        float yaw = HideSpots.COUNT_YAW;
        double perTick = HideRules.npcPerTick(level.speed());
        for (int t = 0; t < seekTicks; t++) {
            if (walk != null) {
                walk.step();
                at = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
                yaw = walk.yaw();
                if (walk.done()) {
                    walk = null;
                    look = brain.lookTicks();
                }
            } else if (look > 0) {
                look--;
            } else {
                WalkGrid.Cell to = brain.next(at, t / (double) seekTicks, List.of(hider));
                List<RegularWalk.Leg> legs = WAYS.route(at, RegularWays.centre(to), null);
                if (legs == null) {
                    look = 10;
                } else {
                    walk = new RegularWalk(legs, 0f, perTick);
                }
            }
            if (t % HideNpcs.SEE_EVERY == 0 && finds(level, at, yaw, hider)) {
                return t;
            }
        }
        return -1;
    }
}
