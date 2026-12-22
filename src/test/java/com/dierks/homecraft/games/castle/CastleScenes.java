package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleDrawings.View;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import org.bukkit.entity.Player;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Pictures of the castle in use: a room of its own runs on a {@link FakeStage} to the moment that is wanted, and everything
 * standing then is drawn in the plan where it stands, as a player with the pack ({@code plain}: without) would see it.
 *
 * <p>For a new activity: play it to a moment worth looking at and hand the stage to {@link #draw}.
 */
final class CastleScenes {

    private CastleScenes() {
    }

    /** Everything on {@code stage} as {@code who} sees it, from {@code v}. */
    static void draw(FakeStage stage, Player who, View v, File to, int w, int h) throws IOException {
        CastleView view = new CastleView(FakeStage.SITE.plan(), CastleView.assetsFolder());
        var box = FakeStage.SITE.box();
        for (FakeStage.Standing s : stage.standing.values()) {
            double[] p = {s.at.x() - box.minX(), s.at.y() - box.minY(), s.at.z() - box.minZ()};
            if (s.thing instanceof CastleStage.Shown d && (s.everyone || s.seenBy.contains(who))) {
                // one that turns to whoever looks turns to this eye's plane, as the game does it
                boolean still = d.turn() == CastleStage.Turn.FIXED;
                view.display(d, p, still ? s.at.yaw() : v.yaw() - 180, still ? s.at.pitch() : 0);
            } else if (s.body != null) {
                String name = switch (s.body.type()) {
                    case MANNEQUIN -> "PLAYER";
                    case CHICKEN -> "CHICK";
                    case HORSE, PANDA, FROG, PARROT -> s.body.type().name();
                    default -> s.body.type().name() + (s.body.baby() ? "_BABY" : "");
                };
                String skin = s.body.face() == null ? null : "player/slim/" + s.body.face();
                view.body(name, skin, p, s.at.yaw(), s.body.scale());
                if (s.body.type() == org.bukkit.entity.EntityType.MANNEQUIN) {
                    view.gown(s.body.outfit(), p, s.at.yaw());
                }
            }
        }
        to.getParentFile().mkdirs();
        ImageIO.write(view.look(new double[]{v.x(), v.y(), v.z()}, v.yaw(), v.pitch(), v.fov(), w, h, v.roof()), "png", to);
        System.out.println(to);
    }

    /** A tea party laid and served to a moment: {@code level}'s guests, their wishes open. */
    static FakeStage tea(long seed, SkillLevel level, boolean pack, boolean two) {
        FakeStage stage = new FakeStage(seed);
        TeaParty party = stage.add(new TeaParty(stage.kit, () -> stage.now));
        stage.add(new CastleScenery(stage.kit));
        stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.TEA), () -> stage.now));
        Player lilah = stage.join("Lilah", pack);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, level);
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.walk(lilah, 29, 16, 44.5);
        }
        if (two) {
            Player dad = stage.join("Dad", pack);
            stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.TEA, level); // it goes by the gentlest
            stage.walk(dad, 28.6, 16, 47.6);
        }
        for (int i = 0; i < TeaRules.LAYING; i++) {
            stage.tap(stage.players.get(two ? i % 2 : 0), CastleSite.TABLE, FakeStage.SITE.spot("table"));
        }
        stage.run(70);
        if (two) {
            stage.wishTapped = Food.WAFFLES;
            stage.tap(stage.players.get(1), CastleSite.SEAT + party.rules().place(stage.players.get(1).getUniqueId()));
        }
        return stage;
    }

    /** {@code <folder> [width height]}, with {@code HCM_CLIENT_ASSETS} and {@code HCM_MOBS} set. */
    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        int w = args.length > 2 ? Integer.parseInt(args[1]) : 1600;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 1000;
        int all = CastlePlanner.SIZE_Y;
        View tea = new View(29.4, 18.75, 48.4, 127, 15, 72, all);
        FakeStage rabbit = tea(3, SkillLevel.NORMAL, true, false);
        draw(rabbit, rabbit.players.get(0), tea, new File(dir, "tea-rabbit.png"), w, h);
        draw(rabbit, rabbit.players.get(0), new View(23.6, 18.1, 46.6, 178, 14, 66, all), new File(dir, "tea-guest.png"), w,
                h);
        draw(rabbit, rabbit.players.get(0), new View(18.6, 17.62, 44, 90, 8, 80, all), new File(dir, "tea-sideboard.png"), w,
                h);
        FakeStage plain = tea(3, SkillLevel.NORMAL, false, false);
        draw(plain, plain.players.get(0), tea, new File(dir, "tea-without-pack.png"), w, h);
        FakeStage fox = tea(11, SkillLevel.HARD, true, true);
        draw(fox, fox.players.get(0), new View(30.4, 18.9, 41, 72, 14, 78, all), new File(dir, "tea-fox-for-two.png"), w, h);
        draw(fox, fox.players.get(0), new View(26.4, 17.9, 44.6, -142, 12, 66, all), new File(dir, "tea-level.png"), w, h);
        FakeStage cake = tea(5, SkillLevel.EASY, true, true);
        TeaRules rules = ((TeaParty) cake.rooms.get(1)).rules();
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            for (Food f : rules.wants(seat)) {
                cake.tap(cake.players.get(0), CastleSite.FOOD + f.ordinal());
                cake.tap(cake.players.get(0), CastleSite.SEAT + seat);
            }
        }
        cake.tap(cake.players.get(0), CastleSite.TABLE);
        cake.run(80);
        draw(cake, cake.players.get(0), new View(29.9, 18.9, 44, 90, 20, 66, all), new File(dir, "tea-cake.png"), w, h);
        FakeStage hall = new FakeStage(1);
        hall.add(new CastleScenery(hall.kit));
        hall.add(new LadyThimble(hall.kit, () -> List.of(CastleActivity.TEA), () -> hall.now));
        Player p = hall.join("Lilah", true);
        hall.run(75);
        draw(hall, p, new View(39, 17.62, 91, 176, -8, 70, all), new File(dir, "arrival.png"), w, h);
        draw(hall, p, new View(62.4, 17.8, 79, 158, 2, 55, all), new File(dir, "unicorn.png"), w, h);
        hall.kit.evening().finished(List.of(p), CastleActivity.TEA);
        hall.walk(p, 40.5, 16, 50);
        hall.run(60);
        draw(hall, p, new View(40.5, 17.62, 53, 180, -8, 78, all), new File(dir, "hall.png"), w, h);
        draw(hall, p, new View(40.5, 17.62, 66, 180, -14, 75, all), new File(dir, "gate-open.png"), w, h);
        hall.walk(p, 40, CastlePlanner.GALLERY, 46);
        hall.run(20);
        draw(hall, p, new View(38.6, 28.62, 48.4, 112, 4, 70, all), new File(dir, "mirror.png"), w, h);
    }
}
