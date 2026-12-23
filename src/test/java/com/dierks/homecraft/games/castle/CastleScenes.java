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
        view.time(stage.skies.getOrDefault(who.getUniqueId(), 1000L));
        for (FakeStage.Rocket r : stage.rockets) { // those that opened in the last moment
            if (stage.now - r.at() < 900) {
                view.sparks(new double[]{r.where().x() - FakeStage.SITE.box().minX(), r.where().y() - FakeStage.SITE.box().minY(),
                        r.where().z() - FakeStage.SITE.box().minZ()}, r.how(), r.colours());
            }
        }
        var box = FakeStage.SITE.box();
        for (FakeStage.Standing s : stage.standing.values()) {
            double[] p = {s.at.x() - box.minX(), s.at.y() - box.minY(), s.at.z() - box.minZ()};
            if (s.thing instanceof CastleStage.Shown d && (s.everyone || s.seenBy.contains(who))) {
                // one that turns to whoever looks turns to this eye's plane, as the game does it
                boolean still = d.turn() == CastleStage.Turn.FIXED;
                view.display(d, p, still ? s.at.yaw() : v.yaw() - 180, s.at.pitch());
            } else if (s.body != null) {
                String name = switch (s.body.type()) {
                    case MANNEQUIN -> "PLAYER";
                    case CHICKEN -> "CHICK";
                    case HORSE, PANDA, FROG, PARROT -> s.body.type().name();
                    default -> s.body.type().name() + (s.body.baby() ? "_BABY" : "");
                };
                String face = s.body.face();
                String skin = face == null ? null : "player/" + (face.startsWith(CastleStage.Body.WIDE) ? "" : "slim/") + face;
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

    /** A hunt for the lost tiara, just begun by one or two who play at {@code level}, seen from before the pedestal. */
    static FakeStage hunt(long seed, SkillLevel level, boolean pack, boolean two) {
        FakeStage stage = new FakeStage(seed);
        stage.add(new CastleScenery(stage.kit));
        TiaraHunt hunt = stage.add(new TiaraHunt(stage.kit));
        stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.TIARA), () -> stage.now));
        for (String name : two ? List.of("Lilah", "Dad") : List.of("Lilah")) {
            stage.counters.computeIfAbsent(FakeStage.player(name).getUniqueId(), k -> new java.util.HashMap<>())
                    .put("castle.done.tiara", 1L);
            Player p = stage.join(name, pack);
            stage.kit.levels().choose(p.getUniqueId(), CastleActivity.TIARA, level);
        }
        stage.run(60);
        for (int i = 0; i < 30; i++) {
            stage.walk(stage.players.get(0), 40.5, 16, 41.6);
            stage.run(20);
        }
        if (two) {
            stage.walk(stage.players.get(1), 38.6, 16, 42);
            stage.run(20);
        }
        return stage;
    }

    /** So many of the jewels found, each where it is. */
    static void find(FakeStage stage, int n) {
        TiaraHunt hunt = (TiaraHunt) stage.rooms.stream().filter(r -> r instanceof TiaraHunt).findFirst().orElseThrow();
        for (int j = 0; j < n; j++) {
            stage.tap(stage.players.get(0), CastleSite.PEEK + hunt.rules().places()[j]);
        }
    }

    private static void hunts(File dir, int w, int h) throws IOException {
        int all = CastlePlanner.SIZE_Y;
        View before = new View(40.5, 17.62, 42.2, 180, 4, 68, all);
        View near = new View(41.4, 17.7, 40.3, 162, 4, 62, all);
        // where a small hand reaches it: two and a half blocks away, with the game's own view, looking straight ahead
        View reach = new View(40.5, 17.62, 40, 180, 0, 70, all);
        FakeStage idle = hunt(3, SkillLevel.NORMAL, true, true);
        Player p = idle.players.get(0);
        draw(idle, p, before, new File(dir, "tiara-waits.png"), w, h);
        draw(idle, p, near, new File(dir, "tiara-near.png"), w, h);
        idle.tap(p, CastleSite.PEDESTAL);
        idle.run(6);
        draw(idle, p, before, new File(dir, "tiara-parrot.png"), w, h);
        idle.run(20);
        draw(idle, p, before, new File(dir, "tiara-stolen.png"), w, h);
        idle.run(100);
        draw(idle, p, before, new File(dir, "tiara-clues.png"), w, h);
        draw(idle, p, reach, new File(dir, "tiara-clues-near.png"), w, h);
        draw(idle, p, new View(40.5, 17.62, 40, 180, 10, 70, all), new File(dir, "tiara-clues-near-down.png"), w, h);
        draw(idle, p, new View(43.2, 17.62, 38.6, 112, 0, 70, all), new File(dir, "tiara-clues-side.png"), w, h);
        ((TiaraHunt) idle.rooms.get(2)).rules().put(28, 19, 11); // the toy chest by the stable, for the picture
        idle.walk(p, 58.6, 16, 77.6);
        find(idle, 1);
        idle.run(26);
        draw(idle, p, new View(58.4, 17.62, 76.9, -33, 10, 70, all), new File(dir, "tiara-found.png"), w, h);
        idle.run(80);
        draw(idle, p, near, new File(dir, "tiara-one-back.png"), w, h);
        FakeStage end = hunt(4, SkillLevel.NORMAL, true, true);
        end.tap(end.players.get(0), CastleSite.PEDESTAL);
        end.run(150);
        find(end, 3);
        end.run(108);
        draw(end, end.players.get(0), before, new File(dir, "tiara-back.png"), w, h);
        end.run(60);
        draw(end, end.players.get(0), near, new File(dir, "tiara-shines.png"), w, h);
        end.tap(end.players.get(0), CastleSite.PEDESTAL);
        end.run(26);
        draw(end, end.players.get(0), new View(43.4, 18.4, 44, 140, 8, 72, all), new File(dir, "tiara-crowning.png"), w, h);
        end.run(40);
        draw(end, end.players.get(0), before, new File(dir, "tiara-three.png"), w, h);
        draw(end, end.players.get(0), reach, new File(dir, "tiara-three-near.png"), w, h);
        FakeStage hide = hunt(5, SkillLevel.NORMAL, true, true);
        hide.tap(hide.players.get(0), "jewelbox");
        hide.run(30);
        draw(hide, hide.players.get(1), before, new File(dir, "tiara-hiding.png"), w, h);
        draw(hide, hide.players.get(0), before, new File(dir, "tiara-hider-sees.png"), w, h);
        draw(hide, hide.players.get(0), reach, new File(dir, "tiara-hider-sees-near.png"), w, h);
        FakeStage plain = hunt(3, SkillLevel.NORMAL, false, true);
        draw(plain, plain.players.get(0), near, new File(dir, "tiara-plain.png"), w, h);
        plain.tap(plain.players.get(0), CastleSite.PEDESTAL);
        plain.run(130);
        draw(plain, plain.players.get(0), before, new File(dir, "tiara-plain-clues.png"), w, h);
        FakeStage plainHide = hunt(5, SkillLevel.NORMAL, false, true);
        plainHide.tap(plainHide.players.get(0), "jewelbox");
        plainHide.run(30);
        draw(plainHide, plainHide.players.get(0), before, new File(dir, "tiara-plain-hider-sees.png"), w, h);
        // what each kind of thing answers: the hall's own five and the tea room's
        FakeStage funny = hunt(6, SkillLevel.NORMAL, true, false);
        Player q = funny.players.get(0);
        double[][] eyes = {{0, 35.4, 38, 124, 14}, {1, 44.6, 38, -122, 12}, {2, 35.4, 47, 50, 16}, {3, 44.6, 47, -50, 14},
                {4, 35.2, 50.6, 40, 8}, {11, 62.6, 31.6, -136, 6}, {6, 28.8, 39.4, -140, 12}, {7, 23.5, 40.2, 180, 12},
                {8, 28.6, 48.6, -40, 16}}; // (a hat box: the hat on its way up)
        int[] when = {30, 40, 44, 14, 40, 34, 34, 30, 44};
        for (int i = 0; i < eyes.length; i++) {
            double[] e = eyes[i];
            funny.walk(q, e[1], 16, e[2]);
            for (int k = 0; k < (i == 5 ? 2 : 1); k++) { // the second tap: the butterflies
                funny.tap(q, CastleSite.PEEK + (int) e[0]);
            }
            funny.run(when[i]);
            draw(funny, q, new View(e[1], 17.62, e[2], e[3], e[4], 62, all), new File(dir, "peek-" + i + ".png"), w * 3 / 5, h * 3 / 5);
        }
    }

    /** {@code <folder> [width height [hunt]]}, with {@code HCM_CLIENT_ASSETS} and {@code HCM_MOBS} set. */
    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        int w = args.length > 2 ? Integer.parseInt(args[1]) : 1600;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 1000;
        if (args.length == 4) { // only the hunt's
            hunts(dir, w, h);
            return;
        }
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
        hunts(dir, w, h);
    }
}
