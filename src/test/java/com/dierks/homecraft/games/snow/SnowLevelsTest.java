package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.66.0: whole Snowball Fight rounds played out in numbers ({@link SnowSim}), so the three skill levels stay
 * measurably apart where they were tuned. The owner's round on what is now Easy ended with the helpers "like 25 hits
 * behind us"; Normal's helpers are to land near a typical player's score, and Hard's to be ahead of a grown-up who
 * never takes cover. The numbers are printed ({@code SNOW ...}) for whoever tunes them next.
 */
class SnowLevelsTest {

    private static final SnowballSettings S = SnowballSettings.defaults();
    private static final int ROUNDS = 20;
    private static final int MINUTES = 3;

    /** What {@link #ROUNDS} rounds at one level came to, a round. */
    private record Mean(double grownUp, double child, double helper, double hitsOnGrownUp, double hitsOnChild,
                        double red, double green, double dodges, double npcThrows, double helpersHitGrownUp,
                        double helpersHitChild) {
    }

    private static Mean family(SkillLevel level, Mode mode, List<String> little) {
        return family(level, mode, little, SnowSim.CHILD);
    }

    /** A little one who stands and throws where she is, as a small child mostly does. */
    private static final SnowSim.Bot STANDING_CHILD = new SnowSim.Bot("child", 1_800, 0.45, false);

    private static Mean family(SkillLevel level, Mode mode, List<String> little, SnowSim.Bot child) {
        double grown = 0;
        double child = 0;
        double helper = 0;
        double hitG = 0;
        double hitC = 0;
        double red = 0;
        double green = 0;
        double dodges = 0;
        double thrown = 0;
        double helpersG = 0;
        double helpersC = 0;
        for (long seed = 0; seed < ROUNDS; seed++) {
            SnowSim.Result r = SnowSim.round(level, mode, List.of(SnowSim.GROWN_UP, child), 3, MINUTES, seed, S, little);
            grown += r.bots().get("grown-up");
            child += r.bots().get("child");
            helper += r.helperMean();
            hitG += r.hitsOnBots().getOrDefault("grown-up", 0);
            hitC += r.hitsOnBots().getOrDefault("child", 0);
            red += r.red();
            green += r.green();
            dodges += r.dodges();
            thrown += r.npcThrows();
            helpersG += r.helperHitsOnBots().getOrDefault("grown-up", 0);
            helpersC += r.helperHitsOnBots().getOrDefault("child", 0);
        }
        return new Mean(grown / ROUNDS, child / ROUNDS, helper / ROUNDS, hitG / ROUNDS, hitC / ROUNDS, red / ROUNDS,
                green / ROUNDS, dodges / ROUNDS, thrown / ROUNDS, helpersG / ROUNDS, helpersC / ROUNDS);
    }

    @Test
    void aGrownUpAChildAndThreeHelpersEveryoneForThemselves() {
        Map<SkillLevel, Mean> at = new EnumMap<>(SkillLevel.class);
        for (SkillLevel level : SkillLevel.values()) {
            Mean m = family(level, Mode.EVERYONE, List.of());
            at.put(level, m);
            System.out.printf("SNOW everyone, %s: grown-up %.0f, child %.0f, each helper %.0f; hits on the grown-up %.0f, "
                    + "on the child %.0f; the helpers threw %.0f and dodged %.0f%n", level.id(), m.grownUp(), m.child(),
                    m.helper(), m.hitsOnGrownUp(), m.hitsOnChild(), m.npcThrows(), m.dodges());
        }
        Mean easy = at.get(SkillLevel.EASY);
        Mean normal = at.get(SkillLevel.NORMAL);
        Mean hard = at.get(SkillLevel.HARD);
        assertTrue(easy.helper() < easy.child() - 25, "Easy: the helpers far behind even the child, as the owner saw: "
                + easy);
        assertTrue(normal.helper() > easy.helper() * 2.5, "Normal is a clear step up: " + normal.helper() + " to "
                + easy.helper());
        assertTrue(normal.helper() > normal.child() - 15 && normal.helper() < normal.grownUp(),
                "Normal: a helper lands near the players, not past the grown-up: " + normal);
        assertTrue(hard.helper() > normal.helper() + 5, "Hard is a clear step up again: " + hard.helper());
        assertTrue(hard.helper() > hard.grownUp() - 10, "Hard: a helper scores about what a grown-up who never takes"
                + " cover does: " + hard);
        assertTrue(easy.hitsOnChild() < normal.hitsOnChild() && normal.hitsOnChild() < hard.hitsOnChild(),
                "each level lands more on a player");
        assertTrue(easy.dodges() == 0 && normal.dodges() == 0 && hard.dodges() > 20, "only Hard dodges");
        assertTrue(easy.npcThrows() < normal.npcThrows() && normal.npcThrows() < hard.npcThrows(),
                "each level throws oftener");
        assertTrue(hard.hitsOnChild() < MINUTES * 60 * 0.6, "and even Hard is no hailstorm: " + hard.hitsOnChild()
                + " hits in " + MINUTES + " minutes");
    }

    @Test
    void redAgainstGreenTheFamilyAgainstThreeHelpers() {
        Mean easy = family(SkillLevel.EASY, Mode.TEAMS, List.of());
        Mean normal = family(SkillLevel.NORMAL, Mode.TEAMS, List.of());
        Mean hard = family(SkillLevel.HARD, Mode.TEAMS, List.of());
        for (Mean m : List.of(easy, normal, hard)) {
            System.out.printf("SNOW red against green, %s: the family (red) %.0f, three helpers (green) %.0f%n",
                    m == easy ? "easy" : m == normal ? "normal" : "hard", m.red(), m.green());
        }
        assertTrue(easy.red() > easy.green() * 1.5, "Easy: the family wins easily: " + easy);
        assertTrue(normal.green() > normal.red() * 0.75 && normal.green() < normal.red() * 1.6,
                "Normal: a close game: " + normal);
        assertTrue(hard.green() > hard.red() * 2, "Hard: the helpers win unless the family plays well: " + hard);
    }

    @Test
    void oneHelperAgainstSomeoneWhoStandsAndThrowsSteadily() {
        Map<SkillLevel, double[]> at = new EnumMap<>(SkillLevel.class);
        for (SkillLevel level : SkillLevel.values()) {
            double bot = 0;
            double helper = 0;
            for (long seed = 0; seed < ROUNDS; seed++) {
                SnowSim.Result r = SnowSim.round(level, Mode.EVERYONE, List.of(SnowSim.STEADY), 1, MINUTES, seed, S);
                bot += r.bots().get("steady");
                helper += r.helperMean();
            }
            at.put(level, new double[] {bot / ROUNDS, helper / ROUNDS});
            System.out.printf("SNOW one against one, %s: the steady thrower %.0f, the helper %.0f%n", level.id(),
                    bot / ROUNDS, helper / ROUNDS);
        }
        double[] easy = at.get(SkillLevel.EASY);
        double[] normal = at.get(SkillLevel.NORMAL);
        double[] hard = at.get(SkillLevel.HARD);
        assertTrue(easy[1] < easy[0] - 15, "Easy: the helper some 20 behind");
        assertTrue(normal[1] > normal[0] - 10, "Normal: no longer behind someone who just stands there");
        assertTrue(hard[1] > normal[1] + 10 && hard[0] < normal[0], "Hard: more hits landed, fewer taken");
    }

    /**
     * The round the live check plays (a bot that stands and throws about every 1.5 seconds, three helpers, two
     * minutes, everyone for themselves): on the old helpers the bot ended on 35 and the helpers on 13, 10 and 10.
     */
    @Test
    void theLiveChecksRoundAStandingThrowerAndThreeHelpers() {
        Map<SkillLevel, double[]> at = new EnumMap<>(SkillLevel.class);
        for (SkillLevel level : SkillLevel.values()) {
            double bot = 0;
            double helper = 0;
            double hits = 0;
            for (long seed = 0; seed < ROUNDS; seed++) {
                SnowSim.Result r = SnowSim.round(level, Mode.EVERYONE, List.of(SnowSim.STEADY), 3, 2, seed, S);
                bot += r.bots().get("steady");
                helper += r.helperMean();
                hits += r.hitsOnBots().getOrDefault("steady", 0);
            }
            at.put(level, new double[] {bot / ROUNDS, helper / ROUNDS, hits / ROUNDS});
            System.out.printf("SNOW a standing thrower and three helpers, two minutes, %s: the thrower %.0f (hit %.0f), "
                    + "each helper %.0f%n", level.id(), bot / ROUNDS, hits / ROUNDS, helper / ROUNDS);
        }
        double[] easy = at.get(SkillLevel.EASY);
        double[] normal = at.get(SkillLevel.NORMAL);
        double[] hard = at.get(SkillLevel.HARD);
        assertTrue(easy[1] < easy[0] - 10, "Easy: each helper well behind, as the owner saw");
        assertTrue(easy[1] < normal[1] && normal[1] < hard[1], "each level's helpers score more");
        assertTrue(easy[2] < normal[2] && normal[2] < hard[2], "and land more on the thrower");
        assertTrue(normal[1] > easy[1] * 1.8, "Normal is a clear step up from Easy");
    }

    /**
     * {@code gentle_players}: a little one named there is treated one level easier. Measured on a child who stands
     * where she is; one who runs the whole round is hit mostly by chance on Easy (10 times a round, named or not), and
     * then the rule shows only on Normal and Hard.
     */
    @Test
    void theHelpersHitALittleOneLessOnEveryLevel() {
        Map<SkillLevel, Mean> plainAt = new EnumMap<>(SkillLevel.class);
        Map<SkillLevel, Mean> named = new EnumMap<>(SkillLevel.class);
        for (SkillLevel level : SkillLevel.values()) {
            Mean plain = family(level, Mode.EVERYONE, List.of(), STANDING_CHILD);
            Mean gentle = family(level, Mode.EVERYONE, List.of("child"), STANDING_CHILD);
            plainAt.put(level, plain);
            named.put(level, gentle);
            System.out.printf("SNOW a little one who stands, %s: the helpers hit her %.0f times a round, %.0f when she is "
                    + "named in gentle_players (the grown-up beside her %.0f, then %.0f)%n", level.id(),
                    plain.helpersHitChild(), gentle.helpersHitChild(), plain.helpersHitGrownUp(),
                    gentle.helpersHitGrownUp());
            assertTrue(gentle.helpersHitChild() < plain.helpersHitChild() * 0.8, level + ": " + gentle.helpersHitChild()
                    + " to " + plain.helpersHitChild());
            assertTrue(gentle.helpersHitGrownUp() > plain.helpersHitGrownUp() - 5,
                    level + ": the grown-up beside her gets no such help");
        }
        // one level easier: on Normal she is treated as Easy treats a little one, on Hard as Normal treats anyone
        assertTrue(named.get(SkillLevel.NORMAL).helpersHitChild() < plainAt.get(SkillLevel.NORMAL).helpersHitChild() * 0.5,
                "Normal: as gently as Easy");
        assertTrue(named.get(SkillLevel.HARD).helpersHitChild() < plainAt.get(SkillLevel.NORMAL).helpersHitChild() * 1.3,
                "Hard: about what Normal lands on anyone: " + named.get(SkillLevel.HARD).helpersHitChild() + " to "
                        + plainAt.get(SkillLevel.NORMAL).helpersHitChild());
        Mean running = family(SkillLevel.HARD, Mode.EVERYONE, List.of("child"));
        assertTrue(running.helpersHitChild() < family(SkillLevel.HARD, Mode.EVERYONE, List.of()).helpersHitChild() * 0.8,
                "and it helps one who runs about too, where the helpers aim well enough to mean their hits");
    }
}
