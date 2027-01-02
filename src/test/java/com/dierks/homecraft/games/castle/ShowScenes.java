package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleDrawings.View;
import com.dierks.homecraft.games.castle.ShowDance.Part;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

/** Pictures of the dancing animals ({@link CastleScenes} draws them): a show, seen to a moment worth looking at. */
final class ShowScenes {

    private static final int ALL = CastlePlanner.SIZE_Y;

    final FakeStage stage = new FakeStage(4);
    final AnimalShow show;
    final Player nell;

    ShowScenes(int before) {
        RoyalBall ball = stage.add(new RoyalBall(stage.kit));
        show = stage.add(new AnimalShow(stage.kit, ball));
        stage.add(new CastleScenery(stage.kit));
        nell = stage.join("Nell", true);
        stage.walk(nell, 57.5, 16, 48.4);
        stage.run(80);
        for (int i = 0; i < before; i++) {
            begin();
            stage.tap(nell, AnimalShow.THEATRE);
            while (show.on()) {
                stage.run(1);
            }
            stage.run(100);
        }
    }

    ShowScenes begin() {
        stage.tap(nell, AnimalShow.THEATRE);
        return this;
    }

    /** On to so many ticks after this part began. */
    ShowScenes to(Part part, int ticks) {
        for (int i = 0; i < 5000 && show.part() != part; i++) {
            stage.run(1);
        }
        stage.run(ticks);
        return this;
    }

    void draw(View v, File to, int w, int h) throws IOException {
        CastleScenes.draw(stage, nell, v, to, w, h);
    }

    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        int w = args.length > 2 ? Integer.parseInt(args[1]) : 1600;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 1000;
        View hers = new View(57.5, 17.62, 49.4, 180, 4, 78, ALL);
        View above = new View(57.5, 27, 47.5, 180, 60, 74, ALL);
        new ShowScenes(0).draw(new View(49.6, 17.62, 44.5, -95, 2, 70, ALL), new File(dir, "show-coming-in.png"), w, h);
        ShowScenes s = new ShowScenes(0).begin();
        Object[][] moments = {{Part.ENTRY, 170}, {Part.ENTRY, 300}, {Part.STEP, 20}, {Part.STEP, 168}, {Part.STEP, 210}, {Part.DRUMS, 66},
                {Part.ROUND, 30}, {Part.ROUND, 150}, {Part.SOLO, 90}, {Part.GALOP, 20}, {Part.GALOP, 96}, {Part.GALOP, 350}, {Part.BOW, 20}, {Part.AWAY, 70}};
        Part was = null;
        int at = 0;
        for (Object[] m : moments) {
            Part part = (Part) m[0];
            int t = (int) m[1];
            s.to(part, part == was ? t - at : t);
            was = part;
            at = t;
            String name = "show-" + part.name().toLowerCase(java.util.Locale.ROOT) + "-" + t;
            s.draw(hers, new File(dir, name + ".png"), w, h);
            s.draw(above, new File(dir, name + "-above.png"), w, h);
        }
    }
}
