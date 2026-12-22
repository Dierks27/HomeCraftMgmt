package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.HomeCraftManagementBackfill;
import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.games.snow.SnowAim.Target;
import com.dierks.homecraft.games.snow.SnowAim.Vec;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import com.dierks.homecraft.gui.games.SkillTiles;
import com.dierks.homecraft.gui.games.hideseek.HideSeekLayout;
import com.dierks.homecraft.gui.games.snow.SnowLayout;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.66.0, the Snowball Fight's skill levels (the owner, of a round where the helpers finished about 25 hits behind two
 * players: "it's so easy ... You have to up the level"): each level's numbers, the rules for whom a helper throws at
 * and how well, a throw that leads a moving target, a snowball seen coming, the picture choice and the settings. Easy
 * is exactly the game as it was.
 */
class SnowSkillTest {

    private static final SnowballSettings S = SnowballSettings.defaults();
    private static final SnowSkill EASY = SnowSkill.of(S, SkillLevel.EASY);
    private static final SnowSkill NORMAL = SnowSkill.of(S, SkillLevel.NORMAL);
    private static final SnowSkill HARD = SnowSkill.of(S, SkillLevel.HARD);

    private static Target player(int score, double dist) {
        return new Target(UUID.randomUUID(), false, false, score, dist);
    }

    private static Target little(int score, double dist) {
        return new Target(UUID.randomUUID(), false, true, score, dist);
    }

    private static Target helper(int score, double dist) {
        return new Target(UUID.randomUUID(), true, false, score, dist);
    }

    // ---- the levels' numbers -------------------------------------------------------------------------------------

    @Test
    void easyIsExactlyTheHelpersAsTheyWere() {
        assertEquals(SkillLevel.EASY, SnowSkill.of(S, null).level(), "no level said: Easy");
        assertEquals(S.npcThrowSeconds(), EASY.throwSeconds());
        assertEquals(S.npcAccuracy(), EASY.accuracy());
        assertFalse(EASY.lead() || EASY.onTheRun() || EASY.dodge() > 0, "no leading, no throwing on the run, no dodging");
        assertEquals(SnowAim.NPC_SPEED, EASY.ballSpeed());
        assertEquals(SnowSkill.EASY_STEP, EASY.step());
        for (boolean gentle : new boolean[] {true, false}) {
            SnowballSettings s = new SnowballSettings(true, "12-01", "01-06", 9, 8, 16, 2, 3, gentle, List.of(), 2.5, 35,
                    8.0, 0.6, 8, 2, 2, 12, true, SkillLevel.NORMAL, 1.4, 60, 1.3, 80);
            SnowSkill easy = SnowSkill.of(s, SkillLevel.EASY);
            for (Target t : List.of(player(0, 5), player(4, 5), player(9, 20), little(2, 6), helper(3, 4),
                    helper(0, 18))) {
                for (int top : new int[] {0, 4, 12}) {
                    assertEquals(SnowAim.weight(t, top, gentle), SnowAim.weight(t, top, easy, true, false), 1e-12,
                            "whom a helper throws at, as before");
                    assertEquals(SnowAim.weight(t, top, gentle), SnowAim.weight(t, top, easy, false, true), 1e-12,
                            "in the open or not, the same one again or not: it made no difference");
                }
                assertEquals(SnowAim.aimedChance(35, t, gentle), SnowAim.aimedChance(easy, t), 1e-12, "how well");
                for (double r = 0.05; r < 1; r += 0.3) {
                    assertEquals(SnowAim.miss(35, t, gentle, r, 0.4, 0.7), SnowAim.miss(easy, t, r, 0.4, 0.7), 1e-12);
                }
            }
            for (double r = 0; r <= 1; r += 0.25) {
                assertEquals(SnowAim.nextGap(2.5, r), easy.nextGap(r), "how often");
            }
        }
        assertEquals(1, EASY.throwsLow());
        assertEquals(3, EASY.throwsHigh(), "one to three throws from a fort, as before");
    }

    @Test
    void eachLevelThrowsOftenerStraighterAndHarder() {
        assertEquals(SkillLevel.NORMAL, S.skill(), "a new screen starts on Normal");
        assertTrue(NORMAL.throwSeconds() < EASY.throwSeconds() * 0.75, "Normal throws clearly oftener than Easy");
        assertTrue(HARD.throwSeconds() < NORMAL.throwSeconds(), "and Hard a little oftener again, steadily");
        assertTrue(NORMAL.accuracy() >= EASY.accuracy() + 20 && HARD.accuracy() >= NORMAL.accuracy() + 20,
                "better aim each level: " + EASY.accuracy() + ", " + NORMAL.accuracy() + ", " + HARD.accuracy());
        assertTrue(NORMAL.gapHigh() - NORMAL.gapLow() > EASY.gapHigh() - EASY.gapLow(), "Normal's rhythm is less regular");
        assertTrue(HARD.gapHigh() - HARD.gapLow() < EASY.gapHigh() - EASY.gapLow(), "Hard keeps throwing steadily");
        assertTrue(NORMAL.nextGap(0) < NORMAL.nextGap(0.999) && HARD.nextGap(0) >= 600, "never a stream of them");
        assertTrue(NORMAL.onTheRun() && HARD.onTheRun(), "they throw on the run, not only from behind a fort");
        assertTrue(NORMAL.crouchArrive() < EASY.crouchArrive() && NORMAL.crouchBetween() < EASY.crouchBetween(),
                "and stay down less long");
        assertTrue(NORMAL.step() > EASY.step() && HARD.step() > NORMAL.step(), "a little quicker on their feet");
        assertTrue(HARD.step() * 20 < 5.6, "never a sprint");
        assertTrue(NORMAL.ballSpeed() > EASY.ballSpeed() && HARD.ballSpeed() > NORMAL.ballSpeed());
        assertTrue(HARD.ballSpeed() <= SnowAim.PLAYER_SPEED, "never harder than a player throws");
        assertFalse(NORMAL.lead(), "only Hard leads a moving target");
        assertTrue(HARD.lead());
        assertEquals(0.0, NORMAL.dodge(), "only Hard dodges");
        assertTrue(HARD.dodge() >= 0.3 && HARD.dodge() <= 0.7, "about every other one, not every time");
    }

    // ---- whom a helper throws at ---------------------------------------------------------------------------------

    @Test
    void normalSpreadsItsThrowsAndIsOnlyALittleGentle() {
        // Easy (gentle) throws at another helper before a player; Normal at a player first
        assertTrue(SnowAim.weight(helper(0, 5), 5, EASY, true, false) > SnowAim.weight(player(5, 5), 5, EASY, true, false));
        assertTrue(SnowAim.weight(player(5, 5), 5, NORMAL, true, false) > SnowAim.weight(helper(5, 5), 5, NORMAL, true,
                false), "Normal throws at players as readily as at helpers, and more");
        // the "easier on whoever is behind" rule: Easy 0.4 of the leader's, Normal 0.7, Hard none
        double easyBehind = SnowAim.weight(player(0, 5), 99, EASY, true, false) / SnowAim.weight(player(99, 5), 99, EASY,
                true, false);
        double normalBehind = SnowAim.weight(player(0, 5), 99, NORMAL, true, false) / SnowAim.weight(player(99, 5), 99,
                NORMAL, true, false);
        assertEquals(0.4, easyBehind, 0.02);
        assertEquals(0.7, normalBehind, 0.02, "the rule stays on Normal, milder");
        assertTrue(normalBehind > easyBehind);
        // not the same one twice running
        assertEquals(0.5, SnowAim.weight(player(3, 5), 3, NORMAL, true, true) / SnowAim.weight(player(3, 5), 3, NORMAL,
                true, false), 1e-9, "half as readily at the one it threw at last");
        // someone in the open rather than someone behind a fort
        assertTrue(SnowAim.weight(player(3, 5), 3, NORMAL, true, false) > 2 * SnowAim.weight(player(3, 5), 3, NORMAL,
                false, false));
        assertEquals(NORMAL.accuracy() * 0.9, SnowAim.aimedChance(NORMAL, player(0, 5)), 1e-9, "a little off at players");
        assertEquals(NORMAL.accuracy(), SnowAim.aimedChance(NORMAL, helper(0, 5)), 1e-9);
        // with gentle off, Normal is not gentle at all
        SnowballSettings rough = new SnowballSettings(true, "12-01", "01-06", 9, 8, 16, 2, 3, false, List.of(), 2.5, 35,
                8.0, 0.6, 8, 2, 2, 12, true, SkillLevel.NORMAL, 1.4, 60, 1.3, 80);
        SnowSkill n = SnowSkill.of(rough, SkillLevel.NORMAL);
        assertEquals(SnowAim.weight(player(0, 5), 99, n, true, false), SnowAim.weight(player(99, 5), 99, n, true, false),
                1e-9);
        assertEquals(60.0, SnowAim.aimedChance(n, player(0, 5)), 1e-9);
    }

    @Test
    void hardPicksWhoeverIsAheadAndInTheOpenAndIsNotGentle() {
        assertEquals(0.0, HARD.behindEase(), "gentle is off on Hard");
        assertEquals(1.0, HARD.playerAim());
        assertEquals(HARD.accuracy(), SnowAim.aimedChance(HARD, player(0, 5)), 1e-9, "no easing off at players");
        double leader = SnowAim.weight(player(10, 5), 10, HARD, true, false);
        double behind = SnowAim.weight(player(0, 5), 10, HARD, true, false);
        assertTrue(leader > 1.7 * behind, "whoever is ahead: " + leader + " to " + behind);
        double open = SnowAim.weight(player(5, 5), 10, HARD, true, false);
        double hidden = SnowAim.weight(player(5, 5), 10, HARD, false, false);
        assertEquals(HARD.openBias() * HARD.openBias(), open / hidden, 1e-9, "whoever is in the open, much rather");
        assertTrue(SnowAim.weight(player(5, 20), 10, HARD, true, false) < open, "someone far off less");
        // picked by those weights
        double[] w = {open, hidden};
        int first = 0;
        Random rng = new Random(1);
        for (int n = 0; n < 1000; n++) {
            first += SnowAim.pick(w, rng.nextDouble()) == 0 ? 1 : 0;
        }
        assertTrue(first > 740, "the one in the open four times in five: " + first);
        assertEquals(-1, SnowAim.pick(new double[0], 0.5));
        assertEquals(-1, SnowAim.pick(new double[] {0, 0}, 0.5));
        assertEquals(1, SnowAim.pick(new double[] {0, 3}, 0.0));
    }

    @Test
    void aLittleOneIsAlwaysTreatedOneLevelEasier() {
        assertEquals(SkillLevel.NORMAL, HARD.forLittle(S).level(), "Hard treats a little one as Normal treats anyone");
        assertEquals(SkillLevel.EASY, NORMAL.forLittle(S).level(), "Normal as Easy");
        assertEquals(EASY, EASY.forLittle(S), "Easy stays Easy");
        // on Easy the little one is still thrown at least and missed most, as before
        assertEquals(SnowAim.weight(little(2, 5), 4, true), SnowAim.weight(little(2, 5), 4, EASY, true, false), 1e-12);
        assertTrue(SnowAim.aimedChance(EASY, little(0, 5)) < SnowAim.aimedChance(EASY, player(0, 5)) / 2);
        // on Hard, a throw at a little one is Normal's: gentler, slower, not led
        SnowSkill forHer = HARD.forLittle(S);
        assertFalse(forHer.lead());
        assertTrue(SnowAim.aimedChance(forHer, little(0, 5)) < SnowAim.aimedChance(HARD, player(0, 5)));
        assertTrue(forHer.ballSpeed() < HARD.ballSpeed());
    }

    // ---- aim ------------------------------------------------------------------------------------------------------

    /** How far from {@code (tx, tz)} a throw passes when it has gone as far along the ground as that is. */
    private static double passesBy(Vec v, double tx, double tz) {
        double want = Math.hypot(tx, tz);
        Vec prev = new Vec(0, 0, 0);
        for (int t = 1; t < 200; t++) {
            Vec p = SnowAim.after(v, t);
            if (Math.hypot(p.x(), p.z()) >= want) {
                double f = (want - Math.hypot(prev.x(), prev.z())) / Math.max(1e-9, Math.hypot(p.x(), p.z())
                        - Math.hypot(prev.x(), prev.z()));
                return Math.hypot(prev.x() + (p.x() - prev.x()) * f - tx, prev.z() + (p.z() - prev.z()) * f - tz);
            }
            prev = p;
        }
        return Double.MAX_VALUE;
    }

    @Test
    void aLedThrowMeetsARunnerAndAPlainOneFallsBehind() {
        double speed = HARD.ballSpeed();
        double run = 4.3 / 20; // a person's walk, a tick
        for (double dist : new double[] {5, 9, 14}) {
            Vec at = SnowAim.lead(dist, 0, 0, 0, run, speed);
            double ticks = SnowAim.flight(Math.hypot(at.x(), at.z()), speed);
            assertEquals(run * ticks, at.z(), 0.01, "aimed where they will be when it gets there (" + dist + " blocks)");
            assertEquals(dist, at.x(), 1e-9);
            // where the runner is when the led throw arrives, and how near it passes them
            Vec led = SnowAim.velocity(at.x(), 0, at.z(), speed);
            assertTrue(passesBy(led, dist, run * ticks) < 0.2, "the led throw meets the runner");
            Vec plain = SnowAim.velocity(dist, 0, 0, speed);
            double plainTicks = SnowAim.flight(dist, speed);
            assertTrue(passesBy(plain, dist, run * plainTicks) > 0.6 || dist < 6,
                    "a throw at where they were falls behind them at " + dist + " blocks");
        }
        Vec still = SnowAim.lead(7, 1, -3, 0, 0, speed);
        assertEquals(7, still.x(), 1e-9);
        assertEquals(-3, still.z(), 1e-9, "someone standing still: where they are");
        assertEquals(1, still.y(), 1e-9);
        assertTrue(SnowAim.flight(8, 1.4) < SnowAim.flight(8, 1.1), "a harder throw gets there sooner");
    }

    @Test
    void aSnowballComingIsOneThatWillPassClose() {
        Vec v = SnowAim.velocity(10, 0, 0, SnowAim.PLAYER_SPEED);
        // thrown from (0, 65.6, 0) straight at a body standing at (10, 0) with feet at 64
        assertTrue(SnowAim.coming(0, 65.6, 0, v.x(), v.y(), v.z(), 10, 64, 0, SnowBrain.DODGE_NEAR, SnowBrain.DODGE_TICKS));
        assertFalse(SnowAim.coming(0, 65.6, 0, v.x(), v.y(), v.z(), 10, 64, 3, SnowBrain.DODGE_NEAR, SnowBrain.DODGE_TICKS),
                "three blocks to the side: not coming at it");
        assertFalse(SnowAim.coming(0, 65.6, 0, -v.x(), v.y(), v.z(), 10, 64, 0, SnowBrain.DODGE_NEAR,
                SnowBrain.DODGE_TICKS), "thrown the other way");
        assertFalse(SnowAim.coming(0, 65.6, 0, v.x(), v.y(), v.z(), 40, 64, 0, SnowBrain.DODGE_NEAR, 6),
                "too far off to matter yet");
        assertFalse(SnowAim.coming(0, 80, 0, v.x(), 0, v.z(), 10, 64, 0, SnowBrain.DODGE_NEAR, SnowBrain.DODGE_TICKS),
                "high over its head");
    }

    // ---- a helper's mind ------------------------------------------------------------------------------------------

    private static final SnowArena ARENA = new SnowArena("test", 0, 64, 0, 9);

    @Test
    void aHardHelperStepsOutOfASnowballsWayAndAnEasyOneNever() {
        int dodged = 0;
        int rounds = 200;
        Random rng = new Random(11);
        for (int n = 0; n < rounds; n++) {
            SnowBrain mind = new SnowBrain(UUID.randomUUID(), null, new SnowArena.Spot(3, 64, 0, 90f));
            Vec v = SnowAim.velocity(11, -0.7, 0, SnowAim.PLAYER_SPEED);
            SnowBrain.Ball ball = new SnowBrain.Ball(1, -8, 65.6, 0, v.x(), v.y(), v.z());
            double z0 = mind.z();
            mind.tick(10_000, HARD, S, ARENA, List.of(), List.of(ball), 0, List.of(mind), rng);
            if (mind.dodges() > 0) {
                dodged++;
                for (int t = 1; t <= 4; t++) {
                    mind.tick(10_000 + 50L * t, HARD, S, ARENA, List.of(), List.of(), 0, List.of(mind), rng);
                }
                assertTrue(Math.abs(mind.z() - z0) > SnowBrain.DODGE_NEAR, "a step to the side, clear of the snowball: "
                        + mind.z());
                assertEquals(3.0, mind.x(), 1e-9, "straight across the snowball's line");
                assertTrue(ARENA.inside(mind.x(), mind.z(), 0), "never off the square");
                assertEquals(1, mind.dodges(), "one snowball, one dodge");
            } else {
                assertEquals(z0, mind.z(), 1e-9, "it didn't see this one: it stays where it is");
            }
            SnowBrain easy = new SnowBrain(UUID.randomUUID(), null, new SnowArena.Spot(3, 64, 0, 90f));
            easy.tick(10_000, EASY, S, ARENA, List.of(), List.of(ball), 0, List.of(easy), rng);
            assertEquals(0, easy.dodges(), "Easy never dodges");
            SnowBrain normal = new SnowBrain(UUID.randomUUID(), null, new SnowArena.Spot(3, 64, 0, 90f));
            normal.tick(10_000, NORMAL, S, ARENA, List.of(), List.of(ball), 0, List.of(normal), rng);
            assertEquals(0, normal.dodges(), "nor Normal");
        }
        assertTrue(dodged > rounds * (HARD.dodge() - 0.15) && dodged < rounds * (HARD.dodge() + 0.15),
                "about every other one: " + dodged + "/" + rounds);
    }

    @Test
    void someoneStillFrostyIsLeftAloneByAHelperThatThinks() {
        assertEquals(1.0, EASY.frosty(), "Easy never thought about it");
        assertTrue(NORMAL.frosty() < 1.0 && HARD.frosty() < NORMAL.frosty() && HARD.frosty() > 0,
                "Normal less often, Hard seldom, neither never");
        UUID warm = UUID.randomUUID();
        UUID cold = UUID.randomUUID();
        Random rng = new Random(5);
        for (SnowSkill k : List.of(EASY, NORMAL, HARD)) {
            // two players in one place just off the square (so a fort hides both or neither), alike but that one
            // was hit a moment ago
            SnowBrain.Foe a = new SnowBrain.Foe(warm, false, false, 3, 0, 64, 12, 1.8, 0, 0, false);
            SnowBrain.Foe b = new SnowBrain.Foe(cold, false, false, 3, 0, 64, 12, 1.8, 0, 0, true);
            SnowBrain mind = new SnowBrain(UUID.randomUUID(), null, new SnowArena.Spot(0, 64, 0, 0f));
            mind.start(0, ARENA, List.of(mind), rng);
            int atWarm = 0;
            int atCold = 0;
            for (long now = 0; now < 600_000; now += 50) {
                SnowBrain.Throw t = mind.tick(now, k, S, ARENA, List.of(a, b), List.of(), 3, List.of(mind), rng);
                if (t != null && t.at().equals(warm)) {
                    atWarm++;
                } else if (t != null) {
                    atCold++;
                }
            }
            if (k == EASY) {
                assertTrue(atCold > atWarm * 0.7 && atWarm > atCold * 0.7, "Easy: either, as before: " + atWarm + ", "
                        + atCold);
            } else {
                assertTrue(atCold > 0 && atCold < atWarm * (k.frosty() + 0.45), k.level() + ": the frosty one seldom: "
                        + atWarm + ", " + atCold);
            }
        }
    }

    @Test
    void aFortBetweenIsNotTheOpen() {
        SnowArena.Box fort = ARENA.forts().get(0);
        double cx = (fort.minX() + fort.maxX()) / 2;
        double cz = (fort.minZ() + fort.maxZ()) / 2;
        assertTrue(SnowBrain.blocked(ARENA, cx - 3, 65.0, cz, cx + 3, 65.0, cz), "a throw straight through a fort");
        assertFalse(SnowBrain.blocked(ARENA, cx - 3, 65.0, cz, cx - 1, 65.0, cz), "a throw that stops short of it");
        assertFalse(SnowBrain.blocked(ARENA, cx - 3, 67.5, cz, cx + 3, 67.5, cz), "over its top");
    }

    @Test
    void aHelpersThrowLeavesItsHandTowardsWhoItPickedAndNobodyIsThrownAtOnTheirOwnSide() {
        Random rng = new Random(3);
        List<Integer> thrown = new ArrayList<>();
        for (SnowSkill k : List.of(EASY, NORMAL, HARD)) {
            SnowBrain mind = new SnowBrain(UUID.randomUUID(), Team.GREEN, new SnowArena.Spot(6, 64, 0, 90f));
            UUID foe = UUID.randomUUID();
            // (someone standing just off the square, where no helper ever is)
            SnowBrain.Foe f = new SnowBrain.Foe(foe, false, false, 3, 0, 64, 12, 1.8, 0, 0);
            mind.start(0, ARENA, List.of(mind), rng);
            int throwsN = 0;
            for (long now = 0; now < 60_000; now += 50) {
                SnowBrain.Throw t = mind.tick(now, k, S, ARENA, List.of(f), List.of(), 3, List.of(mind), rng);
                if (t == null) {
                    continue;
                }
                throwsN++;
                assertEquals(foe, t.at());
                assertEquals(SnowBrain.HAND_OUT, Math.hypot(t.fx() - mind.x(), t.fz() - mind.z()), 1e-6, "from its hand");
                assertEquals(mind.y() + SnowBrain.HAND_UP, t.fy(), 1e-9);
                assertTrue(t.v().x() * (f.x() - mind.x()) + t.v().z() * (f.z() - mind.z()) > 0, "toward the one it picked");
                assertTrue(now >= SnowBrain.FIRST_THROW_MS, "not in the first moment after Go");
                assertTrue(ARENA.inside(mind.x(), mind.z(), 0.5), "it stays on the square");
            }
            int most = (int) (60_000 / k.nextGap(0)) + 1;
            assertTrue(throwsN > 5 && throwsN <= most, k.level() + " throws, never oftener than its rhythm: " + throwsN);
            thrown.add(throwsN);
            // nobody to throw at: no throw
            SnowBrain alone = new SnowBrain(UUID.randomUUID(), null, new SnowArena.Spot(6, 64, 0, 90f));
            alone.start(0, ARENA, List.of(alone), rng);
            for (long now = 0; now < 20_000; now += 50) {
                assertNull(alone.tick(now, k, S, ARENA, List.of(), List.of(), 0, List.of(alone), rng));
            }
        }
        assertTrue(thrown.get(0) < thrown.get(1) && thrown.get(1) < thrown.get(2), "each level throws oftener: " + thrown);
    }

    // ---- the picture choice ---------------------------------------------------------------------------------------

    @Test
    void theSkillChoiceIsThreePicturesOnTheTopRowAsOnHideAndSeeksScreen() {
        Set<Integer> used = new HashSet<>(List.of(SnowLayout.HEADER, SnowLayout.HOW_LABEL, SnowLayout.EVERYONE,
                SnowLayout.TEAMS, SnowLayout.MY_RED, SnowLayout.MY_GREEN, SnowLayout.TIME_LABEL, SnowLayout.WHO_LABEL));
        for (int[] row : new int[][] {SnowLayout.TIMES, SnowLayout.PLAYERS, SnowLayout.HELPERS}) {
            for (int s : row) {
                used.add(s);
            }
        }
        Set<String> pictures = new HashSet<>();
        for (SkillLevel level : SkillLevel.values()) {
            int slot = SnowLayout.skillSlot(level);
            assertTrue(slot >= 0 && slot < 9 && used.add(slot), level + " has a place of its own on the top row");
            assertEquals(HideSeekLayout.skillSlot(level), slot, "the same place as on Hide and Seek's screen");
            assertTrue(pictures.add(SkillTiles.picture(level)));
            assertNotNull(org.bukkit.Material.matchMaterial(SkillTiles.picture(level)), "a real item: "
                    + SkillTiles.picture(level));
            for (String line : SnowLayout.skillLore(level)) {
                assertTrue(line.replaceAll("&.", "").length() <= 32, "short: " + line);
            }
        }
        SnowLobby lobby = new SnowLobby(true);
        assertEquals(SkillLevel.NORMAL, lobby.skill(), "a new setup: Normal");
        assertEquals(SkillLevel.EASY, new SnowLobby(true, SkillLevel.EASY).skill(), "or what config says");
        lobby.skill(SkillLevel.HARD);
        lobby.skill(null);
        lobby.join(UUID.randomUUID(), "Dad");
        lobby.minutes(5);
        assertEquals(SkillLevel.HARD, lobby.skill(), "kept for the next round's screen");
    }

    // ---- the settings ---------------------------------------------------------------------------------------------

    @Test
    void theSettingsShipTheirDefaultsAndAnOldConfigGetsTheNewKeys() throws Exception {
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(SnowballSettings.KEYS, new ArrayList<>(bundled.getConfigurationSection("games.snowball")
                .getKeys(false)), "every key shipped, in order");
        assertEquals(SnowballSettings.defaults(), GamesConfig.parse(bundled, w -> { }).settings(SnowballFight.SPEC));
        List<String> warns = new ArrayList<>();
        SnowballSettings read = SnowballSettings.parse(new GamesConfig.Node("games.snowball", Map.of("skill", "hard",
                "normal_throw_seconds", 0.1, "normal_accuracy", 140, "hard_throw_seconds", 99, "hard_accuracy", -3),
                warns::add), S);
        assertEquals(SkillLevel.HARD, read.skill());
        assertEquals(SnowballSettings.SKILL_THROW_MIN, read.normalThrowSeconds());
        assertEquals(100, read.normalAccuracy());
        assertEquals(SnowballSettings.THROW_MAX, read.hardThrowSeconds());
        assertEquals(0, read.hardAccuracy());
        assertEquals(4, warns.size(), "one WARN each: " + warns);
        warns.clear();
        assertEquals(SkillLevel.NORMAL, SnowballSettings.parse(new GamesConfig.Node("games.snowball", Map.of("skill",
                "silly"), warns::add), S).skill());
        assertEquals(1, warns.size());
        // an old config's values still mean what they meant: they are Easy's
        SnowballSettings old = SnowballSettings.parse(new GamesConfig.Node("games.snowball", Map.of("npc_accuracy", 20,
                "npc_throw_seconds", 4.0, "gentle", false, "gentle_players", List.of("Lilah")), w -> { }), S);
        SnowSkill easy = SnowSkill.of(old, SkillLevel.EASY);
        assertEquals(20, easy.accuracy());
        assertEquals(4.0, easy.throwSeconds());
        assertEquals(1.0, easy.playerAim(), "gentle off, as the owner set it");
        assertEquals(60, SnowSkill.of(old, SkillLevel.NORMAL).accuracy(), "Normal's and Hard's are their own keys");
        assertTrue(old.gentleWith("lilah"));
        // an owner's file from 0.65: the new keys come through the backfill, each with its comment
        List<String> fresh = List.of("skill", "normal_throw_seconds", "normal_accuracy", "hard_throw_seconds",
                "hard_accuracy");
        YamlConfiguration file = LayoutFixtures.bundled();
        for (String key : fresh) {
            file.set("games.snowball." + key, null);
        }
        file.set("games.snowball.npc_accuracy", 20);
        file = LayoutFixtures.reread(file);
        List<String> added = HomeCraftManagementBackfill.backfill(file, LayoutFixtures.bundled());
        List<String> want = new ArrayList<>();
        fresh.forEach(k -> want.add("games.snowball." + k));
        assertEquals(want, added, "the new keys, nothing else");
        YamlConfiguration after = LayoutFixtures.reread(file);
        for (String key : fresh) {
            assertFalse(after.getComments("games.snowball." + key).isEmpty(), key + " is explained");
        }
        assertEquals(20, after.getInt("games.snowball.npc_accuracy"), "the owner's own value is kept");
        SnowballSettings s = GamesConfig.parse(after, w -> { }).settings(SnowballFight.SPEC);
        assertEquals(SkillLevel.NORMAL, s.skill(), "a new screen starts on Normal after the update");
        assertEquals(20, SnowSkill.of(s, SkillLevel.EASY).accuracy());
    }
}
