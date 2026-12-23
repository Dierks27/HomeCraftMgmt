package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Cushion;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import com.dierks.homecraft.pack.CastleArt;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whoever aims at a thing hits that thing. From everywhere one can stand (upright or crouched) and sit, a line from the eye to
 * the middle of what is seen and to near its top must end on that thing's key, as far as an arm reaches: a dish, a cake, a cup,
 * a guest and the wish over it, a bell, the lid; a frog's picture, Lady Thimble's thought, a rose and its animals, a toy that
 * hopped out of its chest. Something else that can be seen may stand in front, as anywhere; an unseen box may not (but for
 * one line in thirty, a hair beside something else).
 */
class CastleAimTest {

    private static final double REACH = 4.5;
    private static final Map<Cell, String> BLOCKS = FakeStage.SITE.blocks();

    private record Box(double x0, double y0, double z0, double x1, double y1, double z1) {

        /** How far along the way from {@code a} to {@code b} (0 to 1) the line comes into it, or 2. */
        double hit(double[] a, double[] b) {
            double in = 0;
            double out = 1;
            double[] lo = {x0, y0, z0};
            double[] hi = {x1, y1, z1};
            for (int i = 0; i < 3; i++) {
                double d = b[i] - a[i];
                if (Math.abs(d) < 1e-12) {
                    if (a[i] < lo[i] || a[i] > hi[i]) {
                        return 2;
                    }
                    continue;
                }
                double t0 = (lo[i] - a[i]) / d;
                double t1 = (hi[i] - a[i]) / d;
                in = Math.max(in, Math.min(t0, t1));
                out = Math.min(out, Math.max(t0, t1));
            }
            return in <= out ? in : 2;
        }

        boolean overlaps(Box o) {
            double e = 1e-6;
            return x0 < o.x1 - e && o.x0 < x1 - e && y0 < o.y1 - e && o.y0 < y1 - e && z0 < o.z1 - e && o.z0 < z1 - e;
        }
    }

    /** Something seen, and the key a tap on it must be. */
    private record Seen(String what, Box box, String key) {
    }

    private static Box round(Spot at, double wide, double high) {
        return new Box(at.x() - wide / 2, at.y(), at.z() - wide / 2, at.x() + wide / 2, at.y() + high, at.z() + wide / 2);
    }

    /** What is drawn, as wide as it is on its narrower side whichever way it is turned, so its middle is never beside it. */
    private static Box drawn(Spot at, Shown s) {
        double[] lo = {99, 99, 99};
        double[] hi = {-99, -99, -99};
        for (CastleArt.Cube c : CastleArt.get(s.model().substring(4)).cubes()) {
            double[] a = {c.x0() - 8, c.y0(), c.z0() - 8};
            double[] b = {c.x1() - 8, c.y1(), c.z1() - 8};
            for (int i = 0; i < 3; i++) {
                lo[i] = Math.min(lo[i], a[i]);
                hi[i] = Math.max(hi[i], b[i]);
            }
        }
        double k = s.sx() / 16;
        double wide = Math.max(hi[0] - lo[0], hi[2] - lo[2]) * k;
        double up = at.y() + s.up();
        return new Box(at.x() - wide / 2, up + lo[1] * k, at.z() - wide / 2, at.x() + wide / 2, up + hi[1] * k, at.z() + wide / 2);
    }

    /** What a line from {@code eye} to {@code to} ends on: a key, {@code null} for nothing that can be tapped; and whether it is unseen. */
    private record End(String key, double at, boolean unseen) {
    }

    private static End end(FakeStage stage, Map<java.util.UUID, String> marks, List<Seen> seen, double[] eye, double[] to) {
        End best = new End(null, 1.0001, false);
        for (Map.Entry<java.util.UUID, FakeStage.Standing> e : stage.standing.entrySet()) {
            FakeStage.Standing s = e.getValue();
            Box b = s.thing instanceof TapBox t ? round(s.at, t.width(), t.height()) : s.thing instanceof Cushion ? round(s.at, 1, 0.25) : null;
            String key = marks.get(e.getKey());
            if (b != null && key != null) {
                double t = b.hit(eye, to);
                if (t < best.at()) {
                    boolean plain = s.thing instanceof Cushion || seen.stream().anyMatch(x -> x.key().equals(key) && x.box().hit(eye, to) <= 1);
                    best = new End(key, t, !plain);
                }
            }
        }
        int n = (int) (Math.sqrt(sq(to[0] - eye[0]) + sq(to[1] - eye[1]) + sq(to[2] - eye[2])) * 20) + 1;
        Cell last = null;
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n;
            Cell c = new Cell((int) Math.floor(eye[0] + (to[0] - eye[0]) * k), (int) Math.floor(eye[1] + (to[1] - eye[1]) * k),
                    (int) Math.floor(eye[2] + (to[2] - eye[2]) * k));
            String state = BLOCKS.get(c);
            if (c.equals(last) || state == null) {
                last = c;
                continue;
            }
            last = c;
            for (double[] part : CastleBlocks.solid(state.substring("minecraft:".length()))) {
                double t = new Box(c.x(), c.y() + part[0], c.z(), c.x() + 1, c.y() + Math.min(1, part[1]), c.z() + 1).hit(eye, to);
                if (t < best.at()) {
                    String key = FakeStage.SITE.tap(c.x(), c.y(), c.z());
                    if (key != null && key.startsWith(CastleSite.FOOD)) { // which of them is asked again
                        key = CastleSite.FOOD + TeaParty.aimed(FakeStage.SITE.foods(), new Spot(eye[0], 0, eye[2], 0, 0), new Spot(eye[0]
                                + (to[0] - eye[0]) * t, 0, eye[2] + (to[2] - eye[2]) * t, 0, 0), Integer.parseInt(key.substring(5)));
                    }
                    best = new End(key, t, state.contains("barrier"));
                }
            }
        }
        return best;
    }

    private static double sq(double d) {
        return d * d;
    }

    /** Every eye from which something within {@code far} of {@code at} may be aimed at, and those of whoever sits. */
    private static List<double[]> eyes(FakeStage stage, Spot at, double far, boolean stools) {
        List<double[]> out = new ArrayList<>();
        for (CastleWalk.Stand s : FakeStage.SITE.reach()) {
            double x = FakeStage.SITE.box().minX() + s.x() + 0.5;
            double y = FakeStage.SITE.box().minY() + s.y();
            double z = FakeStage.SITE.box().minZ() + s.z() + 0.5;
            if (Math.hypot(x - at.x(), z - at.z()) <= far && Math.abs(y - at.y()) < 4 && y % 1 < 0.1) {
                out.add(new double[]{x, y + 1.62, z});
                out.add(new double[]{x, y + 1.27, z});
            }
        }
        for (int n = 0; stools && n < TeaRules.SEATS; n++) {
            Cell c = FakeStage.SITE.stools().get(n).at();
            boolean guest = stage.standing.values().stream().anyMatch(s -> s.body != null && Math.hypot(s.at.x() - c.x() - 0.5, s.at.z() - c.z() - 0.5) < 0.6);
            if (!guest) {
                out.add(new double[]{c.x() + 0.5, c.y() + CastleSeats.TOP - 0.6 + 1.62, c.z() + 0.5});
            }
        }
        return out;
    }

    /** Whether somebody stands where they can see the three animals beside the table one by one. */
    private static boolean before(double[] eye) {
        Spot at = FakeStage.SITE.spot("tea_level");
        Spot front = at.ahead(1, 0);
        double dx = eye[0] - at.x();
        double dz = eye[2] - at.z();
        return Math.hypot(dx, dz) > 1.5 && (dx * (front.x() - at.x()) + dz * (front.z() - at.z())) > 0.7 * Math.hypot(dx, dz);
    }

    /** @return how many lines there were for each thing */
    private static Map<String, Integer> aim(String when, FakeStage stage, List<Seen> all, List<double[]> eyes) {
        Map<java.util.UUID, String> marks = stage.taps.marks();
        Map<String, Integer> lines = new TreeMap<>();
        Map<String, Integer> wrong = new TreeMap<>();
        for (Seen s : all) {
            Box b = s.box();
            for (double up : new double[]{0.5, 0.86}) {
                double[] to = {(b.x0() + b.x1()) / 2, b.y0() + (b.y1() - b.y0()) * up, (b.z0() + b.z1()) / 2};
                for (double[] eye : eyes) {
                    double far = Math.sqrt(sq(to[0] - eye[0]) + sq(to[1] - eye[1]) + sq(to[2] - eye[2]));
                    if (far > REACH || far < 0.7 || s.key().startsWith("level.") && !before(eye)) {
                        continue;
                    }
                    End end = end(stage, marks, all, eye, to);
                    lines.merge(s.what(), 1, Integer::sum);
                    boolean is = s.key().endsWith("*") ? end.key() != null && end.key().startsWith(TeaParty.PLACE) 
                            : s.key().equals(end.key()) || s.key().replace(TeaParty.PLACE, CastleSite.SEAT).equals(end.key()); // it is that guest's
                    if (!is && (end.key() == null && end.at() > 1 || end.unseen())) {
                        wrong.merge(s.what() + " (" + s.key() + ") is " + end.key(), 1, Integer::sum);
                    }
                }
            }
        }
        wrong.entrySet().removeIf(e -> e.getValue() <= 1 + lines.get(e.getKey().substring(0, e.getKey().indexOf(' '))) / 30);
        assertEquals(Map.of(), wrong, when + ", of " + lines);
        return lines;
    }

    // ---- the tea table ------------------------------------------------------------------------------------------------------------------

    private static String name(Shown s) {
        return s.model() == null ? "" : s.model().substring("hcm:castle_".length());
    }

    /** Everything at the tea party that can be tapped now, as this player sees it. */
    private static List<Seen> tea(FakeStage stage, Player p, TeaRules rules) {
        List<Seen> out = new ArrayList<>();
        Spot m = FakeStage.SITE.spot("table");
        for (FakeStage.Standing s : stage.standing.values()) {
            if (!(s.thing instanceof Shown d) || !(s.everyone || s.seenBy.contains(p)) || d.model() == null) {
                continue;
            }
            String what = name(d);
            int seat = -1;
            for (int i = 0; i < TeaRules.SEATS; i++) {
                Cell c = FakeStage.SITE.stools().get(i).at();
                seat = Math.hypot(s.at.x() - c.x() - 0.5, s.at.z() - c.z() - 0.5) < 0.7 ? i : seat;
            }
            int place = -1;
            for (int i = 0; i < TeaRules.SEATS; i++) {
                Cell c = FakeStage.SITE.stools().get(i).at();
                double far = m.from(new Spot(c.x() + 0.5, 0, c.z() + 0.5, 0, 0));
                Spot plate = new Spot(m.x() + (c.x() + 0.5 - m.x()) / far * TeaParty.PLATE, 0, m.z() + (c.z() + 0.5 - m.z()) / far * TeaParty.PLATE, 0, 0);
                place = plate.from(s.at) < 0.05 ? i : place;
            }
            String key = null;
            if (s.at.x() < FakeStage.SITE.box().minX() + 16) {
                int n = (int) Math.floor(s.at.z()) - FakeStage.SITE.foods().get(0).z();
                key = Math.abs(s.at.y() - FakeStage.SITE.foods().get(0).y()) < 0.1 ? CastleSite.FOOD + n : null;
            } else if ((what.startsWith("level_") || what.equals("crown")) && s.at.from(FakeStage.SITE.spot("tea_level")) < 2) {
                key = stage.standing.values().stream().filter(l -> l.thing instanceof Shown a && a.model() != null
                        && name(a).matches("level_(easy|normal|hard)") && l.at.from(s.at) < 0.5).map(l -> "level.tea:"
                        + List.of("level_easy", "level_normal", "level_hard").indexOf(name((Shown) l.thing))).findFirst().orElse(null);
            } else if (seat >= 0 && !what.equals("crown")) {
                key = CastleSite.SEAT + seat;
            } else if (place >= 0 && (rules.phase() == Phase.SERVING && !rules.wants(place).isEmpty()
                    || (rules.phase() == Phase.CAKE || rules.phase() == Phase.CHEERS) && (what.startsWith("cake") || what.startsWith("cup")))) {
                key = TeaParty.PLACE + (rules.phase() == Phase.SERVING ? "" + place : "*"); // any cake is one's own, and any cup
            } else if (what.equals("bell") && d.light() == 15 && (rules.phase() == Phase.LID || rules.phase() == Phase.SERVING)) {
                key = TeaParty.TEABELL + (int) Math.round((s.at.z() - m.z()) / 0.42 + 1);
            } else if (s.at.from(m) < 0.8 && rules.phase() == Phase.LID && (what.equals("lid") || what.equals("cake_3") || what.startsWith("level"))) {
                key = what.equals("cake_3") ? TeaParty.TEACAKE : CastleSite.TABLE;
            } else if (what.equals("teapot") && rules.phase() == Phase.BARE) {
                key = CastleSite.TABLE;
            }
            if (key != null) {
                out.add(new Seen(what.replaceAll("food_.*", "food"), drawn(s.at, d), key));
            }
        }
        for (FakeStage.Standing s : stage.standing.values()) { // the guests themselves, and the hostess
            if (s.body != null && s.body.type() == org.bukkit.entity.EntityType.MANNEQUIN) {
                out.add(new Seen("hostess", round(s.at, 1, 1.9), "hostess"));
            } else if (s.body != null) {
                for (int i = 0; i < TeaRules.SEATS; i++) {
                    Cell c = FakeStage.SITE.stools().get(i).at();
                    if (Math.hypot(s.at.x() - c.x() - 0.5, s.at.z() - c.z() - 0.5) < 0.6) {
                        out.add(new Seen("guest", round(s.at, 0.7, 1), CastleSite.SEAT + i));
                    }
                }
            }
        }
        return out;
    }

    private static TeaRules rules(FakeStage stage) {
        return CastleScenes.rules(stage);
    }

    private static List<double[]> teaEyes(FakeStage stage) {
        return eyes(stage, FakeStage.SITE.spot("table"), 9, true);
    }

    /** No box to tap reaches into another of a different key: which of the two a tap is would be luck. */
    private static void apart(String when, FakeStage stage) {
        Map<java.util.UUID, String> marks = stage.taps.marks();
        List<Seen> boxes = new ArrayList<>();
        stage.standing.forEach((id, s) -> {
            if (marks.containsKey(id) && s.thing instanceof TapBox t) {
                boxes.add(new Seen(marks.get(id) + " " + s.at, round(s.at, t.width(), t.height()), marks.get(id)));
            }
        });
        for (Seen a : boxes) {
            for (Seen b : boxes) {
                assertTrue(a.key().equals(b.key()) || !a.box().overlaps(b.box()), when + ": " + a + " and " + b);
            }
        }
    }

    @Test
    void whateverOneAimsAtAtTeaIsWhatOneTaps() {
        for (boolean own : new boolean[]{true, false}) {
            for (int level = own ? 0 : 1; level < (own ? 3 : 2); level++) {
                FakeStage stage = CastleScenes.tea(5 + level, SkillLevel.values()[level], true, true, 0);
                stage.cushions = own;
                stage.run(20);
                Player p = stage.players.get(0);
                for (int course = 0; course < TeaRules.courses(SkillLevel.values()[level]).size(); course++) {
                    String when = SkillLevel.values()[level] + ", course " + (course + 1);
                    Map<String, Integer> lid = aim(when + ", the lid", stage, tea(stage, p, rules(stage)), teaEyes(stage));
                    assertTrue(lid.get("lid") > 100 && lid.get("guest") > 100 && lid.get("level_easy") > 10, lid.toString());
                    assertEquals(level == 2 && course >= TeaRules.FOX_DONE, lid.containsKey("cake_3"));
                    apart(when, stage);
                    CastleScenes.lift(stage, Phase.SERVING);
                    stage.run(30);
                    Map<String, Integer> n = aim(when, stage, tea(stage, p, rules(stage)), teaEyes(stage));
                    assertTrue(n.get("food") > 100 && n.get("guest") > 100, n.toString());
                    assertTrue(n.keySet().stream().anyMatch(w -> w.startsWith("wish")), n.toString());
                    assertEquals(level == 2, n.containsKey("bell"));
                    apart(when, stage);
                    CastleScenes.serve(stage);
                    stage.run(130);
                }
                assertEquals(Phase.CAKE, rules(stage).phase());
                apart("cake", stage);
                Map<String, Integer> cake = aim("cake", stage, tea(stage, p, rules(stage)), teaEyes(stage));
                assertTrue(cake.get("cake_3") > 100, cake.toString());
                for (int i = 0; i < 6; i++) {
                    stage.tap(stage.players.get(i % 2), CastleSite.TABLE, FakeStage.SITE.spot("table"));
                }
                stage.run(40);
                assertEquals(Phase.CHEERS, rules(stage).phase());
                Map<String, Integer> cups = aim("cups", stage, tea(stage, p, rules(stage)), teaEyes(stage));
                assertTrue(cups.get("cup_pink") > 50 && cups.get("cup_blue") > 50, cups.toString());
                apart("cups", stage);
            }
        }
    }

    // ---- the rest of the castle ----------------------------------------------------------------------------------------------------------

    private static List<Seen> all(FakeStage stage, Player p, java.util.function.BiFunction<String, Spot, String> key) {
        List<Seen> out = new ArrayList<>();
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown d && d.model() != null && (s.everyone || s.seenBy.contains(p))) {
                String k = key.apply(name(d), s.at);
                if (k != null) {
                    out.add(new Seen(name(d), drawn(s.at, d), k));
                }
            }
        }
        return out;
    }

    @Test
    void aFrogsPictureIsItsFrog() {
        FakeStage stage = new FakeStage(2);
        stage.add(new RoyalBall(stage.kit));
        Player p = stage.join("Lilah", true);
        stage.where.put(p, FakeStage.SITE.spot("ballroom"));
        stage.run(40);
        List<Spot> frogs = stage.standing.values().stream().filter(s -> s.body != null).map(s -> s.at).toList();
        assertEquals(3, frogs.size());
        List<Seen> notes = all(stage, p, (what, at) -> {
            for (int n = 0; n < 3; n++) {
                if (what.equals("note") && at.from(new Spot(FakeStage.SITE.frogs().get(n).x() + 0.5, 0, FakeStage.SITE.frogs().get(n).z() + 0.4, 0, 0)) < 0.2) {
                    return "frog:" + n;
                }
            }
            return null;
        });
        assertEquals(3, notes.size());
        assertTrue(aim("the ball", stage, notes, eyes(stage, frogs.get(1), 8, false)).get("note") > 60);
    }

    @Test
    void theHostessIsHerThoughtToo() {
        FakeStage stage = new FakeStage(2);
        stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.TEA), () -> stage.now));
        Player p = stage.join("Lilah", true);
        stage.run(70);
        stage.run(1);
        Spot lady = stage.standing.values().stream().filter(s -> s.body != null).findFirst().orElseThrow().at;
        List<Seen> hers = all(stage, p, (what, at) -> at.from(lady) < 0.1 && (what.equals("wish") || what.equals("teapot")) ? "hostess" : null);
        assertEquals(2, hers.size());
        assertTrue(aim("the hostess", stage, hers, eyes(stage, lady, 5, false)).get("wish") > 40);
    }

    @Test
    void aRoseWithItsPictureAndItsAnimalsIsOneThing() {
        FakeStage stage = new FakeStage(2);
        Player p = stage.join("Lilah", true);
        stage.where.put(p, FakeStage.SITE.spot("hall"));
        stage.run(40);
        List<Spot> roses = FakeStage.SITE.roses();
        List<Seen> all = all(stage, p, (what, at) -> {
            for (int n = 0; n < 3; n++) {
                if (Math.abs(at.x() - roses.get(n).x()) < 0.8 && Math.abs(at.z() - roses.get(n).z()) < 0.4) {
                    return CastleEvening.ROSE + n;
                }
            }
            return null;
        });
        assertEquals(15, all.size());
        Map<String, Integer> n = aim("the roses", stage, all, eyes(stage, roses.get(1), 8, false));
        assertTrue(n.containsKey("rose") && n.get("rose") > 60 && n.get("level_easy_grey") > 60, n.toString());
        apart("the hall", stage);
    }

    /** A dish or a cup never hangs in the air: whatever stands at the table has something under it. */
    @Test
    void nothingAtTheTableFloats() {
        for (int level = 0; level < 3; level++) {
            FakeStage stage = CastleScenes.tea(9 + level, SkillLevel.values()[level], true, true, 0);
            Player p = stage.players.get(0);
            for (int course = 0; course < TeaRules.courses(SkillLevel.values()[level]).size(); course++) {
                String when = SkillLevel.values()[level] + ", course " + (course + 1);
                stands(when + ", the lid", stage, p);
                CastleScenes.lift(stage, Phase.SERVING);
                stage.run(20);
                stands(when, stage, p);
                int seat = 0;
                while (rules(stage).wants(seat).isEmpty()) {
                    seat++;
                }
                Food f = rules(stage).wants(seat).get(0);
                stage.tap(p, CastleSite.FOOD + rules(stage).board().indexOf(f));
                stage.tap(p, CastleSite.SEAT + seat);
                stage.run(6);
                stands(when + ", eating", stage, p);
                stage.run(50);
                CastleScenes.serve(stage);
                for (int i = 0; i < 13; i++) { // the places are laid anew
                    stage.run(10);
                    stands(when + ", clearing " + i, stage, p);
                }
            }
            stands("cake", stage, p);
            for (int i = 0; i < 6; i++) {
                stage.tap(stage.players.get(i % 2), CastleSite.TABLE, FakeStage.SITE.spot("table"));
                stands("cake " + i, stage, p);
            }
            stage.run(45); // between two hops
            assertEquals(Phase.CHEERS, rules(stage).phase());
            stands("cups", stage, p);
            stage.tap(p, CastleSite.TABLE, FakeStage.SITE.spot("table"));
            stage.run(30);
            stands("after the clink", stage, p);
        }
    }

    private static void stands(String when, FakeStage stage, Player p) {
        Spot m = FakeStage.SITE.spot("table");
        List<Seen> on = new ArrayList<>();
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown d && d.model() != null && s.seenBy.contains(p) && s.at.from(m) < 2.7 && s.at.y() < m.y() + 2
                    && d.turn() == CastleStage.Turn.FIXED && d.sx() > 0.2 && !name(d).startsWith("cloth") && !name(d).startsWith("menu")) {
                on.add(new Seen(name(d), drawn(s.at, d), ""));
            }
        }
        assertTrue(on.size() > 6, when + ": " + on.size());
        for (Seen s : on) {
            double foot = s.box().y0();
            double x = (s.box().x0() + s.box().x1()) / 2;
            double z = (s.box().z0() + s.box().z1()) / 2;
            boolean held = Math.abs(foot - m.y()) < 0.07; // the cloth
            for (Seen under : on) { // it reaches into what is below it, or stands on it
                Box b = under.box();
                held |= under != s && b.y0() < foot + 0.01 && b.y1() > foot - 0.02 && x > b.x0() && x < b.x1() && z > b.z0() && z < b.z1();
            }
            assertTrue(held, when + ": " + s + " floats among " + on);
        }
    }
}
