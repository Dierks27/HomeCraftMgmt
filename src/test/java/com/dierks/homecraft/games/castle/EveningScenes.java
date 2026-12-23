package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleDrawings.View;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Pictures of the evening ({@link CastleScenes} draws them): the garden, the night, the fireworks and her tower room. */
final class EveningScenes {

    private static final int ALL = CastlePlanner.SIZE_Y;

    private final FakeStage stage;
    private final Player lilah;
    private final Player dad;
    private final File dir;
    private final int w;
    private final int h;

    private EveningScenes(String kept, boolean pack, File dir, int w, int h) {
        this.dir = dir;
        this.w = w;
        this.h = h;
        stage = new FakeStage(4);
        stage.rooms.clear();
        stage.rooms.addAll(Castle.rooms(stage.kit, () -> stage.now));
        stage.evening = kept;
        lilah = stage.join("Lilah", pack);
        dad = stage.join("Dad", pack);
        stage.run(160);
    }

    private void at(double x, double y, double z) {
        stage.walk(lilah, x, y, z);
        stage.run(30);
    }

    private void draw(View v, String name) throws IOException {
        CastleScenes.draw(stage, lilah, v, new File(dir, "evening-" + name + ".png"), w, h);
    }

    /** What she sees who stands there. */
    private static View eye(double x, double feet, double z, double yaw, double pitch) {
        return new View(x, feet + 1.62, z, yaw, pitch, 70, ALL);
    }

    private void finished(CastleActivity... all) {
        for (CastleActivity a : all) {
            stage.kit.evening().finished(List.of(lilah), a);
            stage.run(130);
        }
    }

    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        int w = args.length > 2 ? Integer.parseInt(args[1]) : 1200;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 750;
        String only = args.length > 3 ? args[3] : "";
        String half = "roses=tea;rung=0;day=;boxes=0;gifts=0;gold=3;beds=abc.efg.ab.d.f..a....e.g......;owed=";
        if (only.isEmpty() || only.equals("garden")) {
            EveningScenes g = new EveningScenes(half, true, dir, w, h);
            g.draw(new View(40.5, 17.62, 87.5, 180, -4, 70, ALL), "arrival-with-a-garden");
            g.at(35.9, 16, 78.4);
            g.draw(eye(36.2, 16, 79.4, 153, 16), "garden");
            g.finished(CastleActivity.BALL);
            g.at(33.4, 16, 74.9);
            g.draw(eye(33.4, 16, 75.4, 155, 28), "where-it-goes");
            g.draw(eye(40.5, 16, 84, 170, -4), "flower-to-plant");
            g.at(40.5, 16, 46);
            g.draw(eye(40.5, 16, 44.6, 0, -6), "over-the-gate");
            g.at(33.4, 16, 74.9);
            g.stage.tap(g.lilah, CastleSite.FLOWER + 19);
            g.stage.run(12);
            g.draw(eye(33.4, 16, 75.4, 165, 30), "sprout");
            EveningScenes p = new EveningScenes(half, false, dir, w, h);
            p.finished(CastleActivity.BALL);
            p.at(33.4, 16, 74.9);
            p.draw(eye(35.9, 16, 78.4, 150, 20), "garden-without-pack");
        }
        if (only.isEmpty() || only.equals("bell")) {
            EveningScenes b = new EveningScenes(half.replace("roses=tea", "roses="), true, dir, w, h);
            b.at(40.5, 16, 40.6);
            b.finished(CastleActivity.TEA);
            b.stage.kit.evening().finished(List.of(b.lilah), CastleActivity.TIARA);
            b.stage.run(32);
            b.draw(eye(40.5, 16, 42, 180, -4), "a-rose");
            b.draw(eye(40.5, 16, 48, 180, -6), "the-window");
            b.stage.run(130);
            b.finished(CastleActivity.BALL);
            b.stage.run(160);
            b.draw(eye(41.5, 16, 38, 138, -6), "the-bell-calls");
            b.at(40.5, 16, 87.5);
            b.draw(new View(40.5, 17.62, 87.5, 180, -13, 70, ALL), "night");
            b.at(20.5, 38, 38.4);
            b.draw(eye(19.6, 38, 37.4, -42, 24), "the-golden-bell");
            b.stage.tap(b.lilah, CastleSite.BELL);
            b.stage.run(250);
            b.draw(eye(20.5, 38, 39.3, -4, 4), "fireworks");
            b.draw(eye(20.5, 38, 39.4, 0, 34), "the-animals");
            b.draw(new View(36, 18, 82, 150, -22, 80, ALL), "fireworks-from-the-garden");
            b.stage.run(CastleEvening.SHOW - 250 + 40);
            b.draw(eye(20.5, 38, 38.4, 0, -2), "the-present-comes");
            b.stage.run(18);
            b.draw(eye(20.5, 38, 38.4, 0, -50), "over-her-head");
            b.stage.run(14);
            b.draw(eye(20.5, 38, 39.2, 180, 4), "through-the-door");
            b.stage.run(40);
            b.at(19.5, 38, 32.6);
            b.draw(eye(19.6, 38, 33.2, 142, 14), "the-present");
            for (int i = 0; i < 3; i++) {
                b.stage.tap(b.lilah, "giftbox");
            }
            b.stage.run(12);
            b.draw(eye(19.6, 38, 33.2, 142, 10), "pop");
            b.stage.run(50);
            b.draw(eye(19.6, 38, 33.2, 142, 10), "what-was-in-it");
            b.stage.run(CastleEvening.ALL);
            b.at(20.5, 38, 30.5);
            b.draw(eye(20.5, 38, 29.5, 114, 12), "nothing-left-but-bed");
            EveningScenes e = new EveningScenes(half, true, dir, w, h);
            e.at(20.5, 38, 38.4);
            e.stage.tap(e.lilah, CastleSite.BELL);
            e.stage.run(30);
            e.draw(eye(20.2, 38, 37.6, -48, 10), "the-bell-too-early");
            EveningScenes f = new EveningScenes(half, false, dir, w, h);
            f.at(20.5, 38, 38.4);
            f.stage.tap(f.lilah, CastleSite.BELL);
            f.stage.run(30);
            f.draw(eye(20.2, 38, 37.6, -48, 10), "the-bell-too-early-without-pack");
            f.at(40.5, 16, 44);
            f.draw(eye(40.5, 16, 46, 180, -6), "the-window-without-pack");
        }
        if (only.isEmpty() || only.equals("tower")) {
            String five = half.replace("gifts=0", "gifts=5");
            EveningScenes t = new EveningScenes(five, true, dir, w, h);
            t.at(20.5, 38, 28.5);
            t.draw(new View(24.6, 40.1, 26.4, 70, 12, 84, ALL), "tower-west");
            t.draw(new View(16, 40.1, 27, -40, 14, 84, ALL), "tower-east");
            t.draw(eye(25, 38, 27.2, 40, 16), "up-the-stair");
            t.stage.tap(t.lilah, "gift:2");
            t.stage.run(120);
            t.draw(new View(22.6, 39.62, 33.4, 140, -26, 84, ALL), "stars");
            for (int n = 0; n < 5; n++) {
                Spot at = FakeStage.SITE.gifts().get(new int[]{2, 0, 4, 1, 3}[n]).x() == 0 ? null
                        : new Spot(FakeStage.SITE.gifts().get(new int[]{2, 0, 4, 1, 3}[n]).x() + 0.5 - FakeStage.SITE.box().minX(), 38,
                        FakeStage.SITE.gifts().get(new int[]{2, 0, 4, 1, 3}[n]).z() + 0.5 - FakeStage.SITE.box().minZ(), 0, 0);
                double dx = 20.5 - at.x();
                double dz = 28.5 - at.z();
                double l = Math.hypot(dx, dz);
                double x = at.x() + dx / l * 2.2;
                double z = at.z() + dz / l * 2.2;
                t.draw(new View(x, 39.62, z, Math.toDegrees(Math.atan2(dx, -dz)), 28, 60, ALL), "gift-" + (n + 1));
            }
            EveningScenes p = new EveningScenes(five.replace("boxes=0", "boxes=1"), false, dir, w, h);
            p.at(20.5, 38, 28.5);
            p.draw(new View(24.6, 40.1, 26.4, 70, 12, 84, ALL), "tower-west-without-pack");
            p.draw(new View(16, 40.1, 27, -40, 14, 84, ALL), "tower-east-without-pack");
        }
    }
}
