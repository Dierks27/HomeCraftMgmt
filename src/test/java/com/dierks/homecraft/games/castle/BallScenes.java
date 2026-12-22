package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.BallRules.Colour;
import com.dierks.homecraft.games.castle.BallRules.Phase;
import com.dierks.homecraft.games.castle.CastleDrawings.View;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Pictures of the ballroom in use ({@link CastleScenes} draws them): a ball danced to a moment worth looking at. */
final class BallScenes {

    private static final int ALL = CastlePlanner.SIZE_Y;

    private final FakeStage stage;
    private final RoyalBall ball;
    private final Player lilah;
    private Player dad;

    private BallScenes(long seed, SkillLevel level, boolean pack, boolean two) {
        stage = new FakeStage(seed);
        ball = stage.add(new RoyalBall(stage.kit));
        stage.add(new CastleScenery(stage.kit));
        stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.BALL), () -> stage.now));
        lilah = stage.join("Lilah", pack);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, level);
        for (int i = 0; i < 16; i++) { // the hostess leads her there
            stage.run(20);
            stage.walk(lilah, 40.5, 16, 87 - i * 2.6);
        }
        stage.walk(lilah, 50.5, 16, 47.5);
        stage.run(80);
        if (two) {
            dad = stage.join("Dad", pack);
            stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.BALL, level);
            stage.walk(dad, 50.5, 16, 48.6);
            stage.run(20);
        }
    }

    private BallScenes begin(int frog) {
        stage.tap(lilah, RoyalBall.FROG + frog);
        stage.run(24);
        return this;
    }

    private void stand(Player p, Colour c, int tile) {
        if (p != null && tile >= 0) {
            var at = ball.tile(tile);
            stage.where.put(p, at.turned(180));
        }
    }

    private BallScenes start() {
        stand(lilah, Colour.PINK, BallRules.START);
        stand(dad, Colour.BLUE, 1);
        stage.run(2);
        return this;
    }

    /** Dance on until so many lamps are lit, and the next is shown or glows. */
    private BallScenes steps(int n) {
        while (ball.rules().step() < n || ball.rules().phase() == Phase.SHOW) {
            if (ball.rules().phase() == Phase.DANCE) {
                int hers = ball.rules().target(Colour.PINK);
                int his = ball.rules().target(Colour.BLUE);
                stand(lilah, Colour.PINK, hers);
                stand(dad, Colour.BLUE, his);
                stage.run(9);
            }
            stage.run(1);
        }
        return this;
    }

    /** On until the eye is over the tile of a step that is shown. */
    private BallScenes shown(int nth) {
        while (ball.rules().phase() == Phase.DANCE) { // stand still: it is shown again
            stage.run(1);
        }
        for (int bars = -3; bars < nth; ) {
            bars += ball.band().bar() ? 1 : 0;
            stage.run(1);
        }
        stage.run(12);
        return this;
    }

    private void draw(View v, File to, int w, int h) throws IOException {
        CastleScenes.draw(stage, lilah, v, to, w, h);
    }

    /** From behind and over a tile, looking at the stage as somebody standing there does. */
    private static View from(double x, double z, double yaw, double pitch, double fov) {
        return new View(x, 17.62, z, yaw, pitch, fov, ALL);
    }

    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        int w = args.length > 2 ? Integer.parseInt(args[1]) : 1600;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 1000;
        View door = new View(49.3, 18.6, 47.6, -137, 8, 82, ALL);
        BallScenes rest = new BallScenes(3, SkillLevel.EASY, true, false);
        rest.draw(from(50.2, 44.6, -120, -2, 80), new File(dir, "ball-coming-in.png"), w, h);
        rest.draw(from(57.5, 34.6, 180, 4, 74), new File(dir, "ball-frogs.png"), w, h);
        rest.draw(new View(51.9, 17.9, 43.2, 139, 14, 62, ALL), new File(dir, "ball-level.png"), w, h);
        BallScenes turtle = new BallScenes(3, SkillLevel.EASY, true, false);
        turtle.stage.where.put(turtle.lilah, FakeStage.SITE.spot("waltz").plus(-2, 0, -6.6).turned(180));
        turtle.begin(0);
        turtle.draw(new View(54.6, 18.7, 31.4, -24, 20, 80, ALL), new File(dir, "ball-shoes-on-their-way.png"), w, h);
        turtle.stage.run(50);
        turtle.draw(from(57.5, 33, 0, 12, 80), new File(dir, "ball-begin-here.png"), w, h);
        turtle.start().steps(5);
        turtle.stage.run(50);
        turtle.draw(door, new File(dir, "ball-turtle.png"), w, h);
        turtle.draw(from(57.5, 43.6, 180, 0, 74), new File(dir, "ball-as-she-sees-it.png"), w, h);
        BallScenes rabbit = new BallScenes(5, SkillLevel.NORMAL, true, false).begin(1);
        rabbit.start().steps(6);
        rabbit.shown(-1);
        rabbit.draw(from(57.5, 46.4, 180, 6, 78), new File(dir, "ball-look-the-eye-opens.png"), w, h);
        rabbit.stage.run(Tune.DANUBE.bar());
        rabbit.draw(from(57.5, 46.4, 180, 6, 78), new File(dir, "ball-look.png"), w, h);
        BallScenes two = new BallScenes(7, SkillLevel.EASY, true, true).begin(1).start().steps(8);
        two.stage.run(50);
        two.draw(door, new File(dir, "ball-for-two.png"), w, h);
        two.draw(new View(57.5, 27.5, 47.5, 180, 58, 70, ALL), new File(dir, "ball-from-above.png"), w, h);
        BallScenes gold = new BallScenes(3, SkillLevel.EASY, true, false).begin(2).start().steps(12);
        gold.stage.run(50);
        gold.draw(door, new File(dir, "ball-gold.png"), w, h);
        gold.stand(gold.lilah, Colour.PINK, BallRules.MIDDLE);
        gold.stage.run(90);
        gold.draw(door, new File(dir, "ball-finale.png"), w, h);
        while (!gold.ball.band().done()) {
            gold.stage.run(1);
        }
        gold.stage.run(14);
        gold.draw(from(57.5, 40.5, 180, 0, 80), new File(dir, "ball-bow.png"), w, h);
        BallScenes plain = new BallScenes(3, SkillLevel.EASY, false, true).begin(1).start().steps(5);
        plain.stage.run(50);
        plain.draw(door, new File(dir, "ball-without-pack.png"), w, h);
    }
}
