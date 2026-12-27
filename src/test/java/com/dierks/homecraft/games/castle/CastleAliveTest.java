package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.clubhouse.CastleToySpot;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lady Thimble, the pictures over the doors, the gate, the unicorn, the mirror and the toy castle. */
class CastleAliveTest {

    private final FakeStage stage = new FakeStage();
    private final List<CastleActivity> offered = new ArrayList<>(List.of(CastleActivity.TEA));

    private Spot lady() {
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.body != null && s.body.type() == EntityType.MANNEQUIN && "thimble".equals(s.body.who())) {
                return s.at;
            }
        }
        return null;
    }

    private void lady(boolean yes) {
        stage.add(new LadyThimble(stage.kit, () -> offered, () -> stage.now));
    }

    private static double off(Spot s, double x, double z) {
        return Math.hypot(s.x() - FakeStage.SITE.box().minX() - x, s.z() - FakeStage.SITE.box().minZ() - z);
    }

    @Test
    void sheMeetsYouAndWalksWithYouToWhatIsNotDoneYet() {
        lady(true);
        Player lilah = stage.join("Lilah", true);
        assertTrue(off(lady(), 40.5, 85.5) < 0.1, "on the path before her");
        assertFalse(stage.sees(lilah).contains("castle_teapot"));
        stage.run(60);
        assertTrue(stage.sees(lilah).contains("castle_teapot"), "with a picture of the tea party");
        stage.run(120);
        Spot waits = lady();
        assertTrue(off(waits, 40.5, 85.5) < 16, "she hasn't run off: " + waits);
        stage.run(60);
        assertEquals(waits.z(), lady().z(), 0.2, "she waits for her");
        for (int i = 0; i < 40; i++) { // now she comes along
            Spot l = lady();
            stage.where.put(lilah, l.plus(0, 0, 2));
            stage.run(20);
        }
        assertTrue(off(lady(), 29.5, 49.5) < 0.1, "in the tea room: " + lady());
        stage.kit.evening().finished(List.of(lilah), CastleActivity.TEA);
        offered.add(CastleActivity.BALL);
        stage.where.put(lilah, FakeStage.SITE.spot("tea_room"));
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(1, 0, 1));
        }
        assertTrue(off(lady(), 51.5, 44.5) < 0.1, "and on to the ball: " + lady());
        assertTrue(stage.sees(lilah).contains("castle_note"));
        stage.kit.evening().finished(List.of(lilah), CastleActivity.BALL);
        stage.kit.evening().finished(List.of(lilah), CastleActivity.TIARA);
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(1, 0, 1));
        }
        assertTrue(off(lady(), 33.5, 32.5) < 0.1 && stage.sees(lilah).contains("castle_bell"), "everything done: the tower");
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    /** What Lady Thimble holds up: the picture that goes where she goes. */
    private String picture() {
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown d && d.model() != null && !d.model().equals("hcm:castle_wish") // the cloud it is in
                    && s.at.from(lady()) < 0.01 && s.at.y() > lady().y() + 2) {
                return d.model().substring("hcm:".length());
            }
        }
        return null;
    }

    /** She was called to dinner before she had opened it: the next day that comes first, and then the evening. */
    @Test
    void aPresentStillShutComesFirstOfAll() {
        stage.evening = "roses=;rung=0;day=1;boxes=1;gifts=0;gold=0;beds=;owed=";
        lady(true);
        Player lilah = stage.join("Lilah", true);
        stage.run(80);
        assertEquals("castle_gift", picture());
        for (int i = 0; i < 30; i++) {
            stage.where.put(lilah, lady().plus(1, 0, 1));
            stage.run(20);
        }
        assertTrue(off(lady(), 33.5, 32.5) < 0.1, "to the tower's arch: " + lady());
        stage.where.put(lilah, FakeStage.SITE.spot("tower_room"));
        stage.run(20 * 90);
        assertEquals("castle_gift", picture(), "she is up there: Lady Thimble waits");
        for (int k = 0; k < 3; k++) {
            stage.tap(lilah, "giftbox");
        }
        assertEquals(1, stage.kit.evening().rules().gifts());
        stage.run(80);
        assertEquals("castle_teapot", picture(), "and now to tea");
        stage.leave(lilah);

        stage.evening = "roses=;rung=0;day=1;boxes=1;gifts=1;gold=0;beds=;owed=";
        stage.kit.evening().wake();
        lilah = stage.join("Lilah", true);
        stage.where.put(lilah, FakeStage.SITE.spot("hall"));
        for (int i = 0; i < 120 && off(lady(), 33.5, 32.5) > 0.1; i++) {
            stage.run(20);
        }
        assertTrue(off(lady(), 33.5, 32.5) < 0.1, lady() + "");
        stage.run(20 * (LadyThimble.PRESENT + 5));
        assertEquals("castle_teapot", picture(), "nobody wants it now: she doesn't stand there for ever");
        stage.leave(lilah);
        lilah = stage.join("Lilah", true);
        stage.run(80);
        assertEquals("castle_gift", picture(), "but the next time she says so again");
        stage.leave(lilah);
    }

    @Test
    void whenNothingIsLeftSheHoldsUpTheLittleHouse() {
        stage.evening = "roses=tea,ball,tiara;rung=0;day=20000;boxes=0;gifts=0;gold=0;beds=;owed=";
        lady(true);
        Player lilah = stage.join("Lilah", true);
        stage.run(20 * 60);
        assertEquals("castle_bell", picture());
        stage.where.put(lilah, FakeStage.SITE.spot("balcony"));
        stage.tap(lilah, CastleSite.BELL);
        stage.run(40);
        assertEquals(null, picture(), "first the fireworks");
        stage.run(CastleEvening.ALL + 40);
        assertEquals("castle_house", picture());
    }

    @Test
    void sheGoesAheadWhenNobodyComesAndGreetsAgainLater() {
        lady(true);
        Player lilah = stage.join("Lilah", true);
        stage.run(20 * 120);
        assertTrue(off(lady(), 29.5, 49.5) < 0.1, "she waits where the tea is");
        Player dad = stage.join("Dad", true);
        assertTrue(off(lady(), 40.5, 85.5) < 0.1, "somebody new is met at the path");
        stage.run(100);
        Spot was = lady();
        stage.join("Gran", true);
        assertTrue(lady().from(was) < 0.1, "two who come together are met together");
        stage.leave(dad);
        stage.run(200);
        stage.leave(lilah);
        assertFalse(stage.standing.isEmpty());
        stage.leave(stage.players.get(0));
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void sheComesToThePedestalWhenSheIsWantedAndLeadsOnAfterwards() {
        lady(true);
        Player lilah = stage.join("Lilah", true);
        assertTrue(stage.kit.hostess() != null && stage.kit.hostess().attend(null, 1) != null);
        stage.run(20 * 90); // as if nothing had been: she waits at the tea party
        assertTrue(off(lady(), 29.5, 49.5) < 0.1, "" + lady());
        stage.walk(lilah, 40.5, 16, 40);
        stage.kit.evening().finished(List.of(lilah), CastleActivity.TEA);
        offered.add(CastleActivity.BALL);
        stage.kit.hostess().attend(stage.where(lilah), 5);
        for (int i = 0; i < 4; i++) {
            stage.run(20);
            assertTrue(off(lady(), 37.5, 36.5) < 0.1, "beside the pedestal at once, and she stays: " + lady());
        }
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(1, 0, 1));
        }
        assertTrue(off(lady(), 51.5, 44.5) < 0.1, "then on to the ball: " + lady());
        stage.leave(lilah);
        assertTrue(stage.kit.hostess().attend(null, 5) == null, "nobody visits: she isn't here");
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void sheStaysWhereSomethingIsStillToComeForAsLongAsSheIsAsked() {
        lady(true);
        offered.clear();
        offered.add(CastleActivity.TIARA);
        Player lilah = stage.join("Lilah", true);
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(1, 0, 1));
        }
        assertTrue(off(lady(), 37.5, 36.5) < 0.1, "beside the pedestal: " + lady());
        stage.kit.evening().finished(List.of(lilah), CastleActivity.TIARA);
        offered.add(CastleActivity.BALL);
        for (int i = 0; i < 30; i++) {
            stage.kit.hostess().stay(CastleActivity.TIARA);
            stage.run(20);
            assertTrue(off(lady(), 37.5, 36.5) < 0.1, "the crowning is still to come: " + lady());
        }
        for (int i = 0; i < 40; i++) {
            stage.run(20);
            stage.where.put(lilah, lady().plus(1, 0, 1));
        }
        assertTrue(off(lady(), 51.5, 44.5) < 0.1, "then on to the ball: " + lady());
        stage.leave(lilah);
    }

    private Shown shown(String model) {
        return (Shown) stage.standing.values().stream().filter(s -> s.thing instanceof Shown d && ("hcm:" + model).equals(
                d.model())).findFirst().orElseThrow().thing;
    }

    private Spot at(String model) {
        return stage.standing.values().stream().filter(s -> s.thing instanceof Shown d && ("hcm:" + model).equals(d.model()))
                .findFirst().orElseThrow().at;
    }

    @Test
    void theGateGoesUpForWhoeverComes() {
        stage.add(new CastleScenery(stage.kit));
        Player lilah = stage.join("Lilah", true);
        stage.run(20);
        double down = at("castle_portcullis").y();
        assertEquals(FakeStage.SITE.box().minY() + CastlePlanner.FEET, down, 1e-6);
        stage.walk(lilah, 40.5, 16, 65);
        stage.run(20);
        assertEquals(down + CastleScenery.RAISED, at("castle_portcullis").y(), 1e-6);
        stage.walk(lilah, 40.5, 16, 69);
        stage.run(20);
        assertEquals(down + CastleScenery.RAISED, at("castle_portcullis").y(), 1e-6, "it doesn't flutter");
        stage.walk(lilah, 40.5, 16, 75);
        stage.run(20);
        assertEquals(down, at("castle_portcullis").y(), 1e-6);
        assertTrue(shown("castle_portcullis").sy() * 2 >= 8, "as high as the arch");
    }

    @Test
    void noPicturePointsToARoomWithNothingToDoYet() {
        List<CastleActivity> offered = new java.util.ArrayList<>(List.of(CastleActivity.TEA));
        stage.add(new CastleScenery(stage.kit, () -> offered));
        Player lilah = stage.join("Lilah", true);
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.contains("castle_teapot"), sees.toString());
        assertFalse(sees.contains("castle_note") || sees.contains("castle_bell"), sees.toString());
        offered.add(CastleActivity.BALL);
        offered.add(CastleActivity.TIARA);
        stage.run(20);
        assertTrue(stage.sees(lilah).containsAll(List.of("castle_note", "castle_bell")), "each once it is there");
    }

    @Test
    void signsFlagsUnicornAndMirror() {
        stage.add(new CastleScenery(stage.kit));
        Player lilah = stage.join("Lilah", true);
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.containsAll(List.of("castle_teapot", "castle_note", "castle_house", "castle_bell", "unicorn_horn",
                "castle_mirror")), sees.toString());
        assertEquals(6, sees.stream().filter("castle_pennant"::equals).count(), "a flag on every tower");
        stage.tap(lilah, "unicorn");
        assertTrue(stage.sounds().contains("entity.horse.ambient"));
        stage.tap(lilah, "mirror");
        assertEquals(List.of("wardrobe"), stage.screens);
        stage.walk(lilah, 36, CastlePlanner.GALLERY, 50);
        stage.run(20);
        Body mirror = stage.standing.values().stream().filter(s -> s.body != null && s.body.as() != null).findFirst()
                .orElseThrow().body;
        assertEquals(lilah.getUniqueId(), mirror.as());
        assertEquals(List.of("dress_pink"), mirror.outfit(), "herself, in what she has on");
        stage.walk(lilah, 40, CastlePlanner.GALLERY, 33);
        stage.run(20);
        assertTrue(stage.standing.values().stream().noneMatch(s -> s.body != null && s.body.as() != null));
        assertTrue(stage.standing.size() < 60, "a quiet castle costs little: " + stage.standing.size());
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void theToyCastleIsThereForWhoeverIsNear() {
        List<String> gone = new ArrayList<>();
        CastleToySpot.Place[] place = {null};
        CastleToy toy = new CastleToy(stage, stage.taps, () -> place[0], p -> gone.add(p.getName()));
        Player lilah = stage.join("Lilah", true);
        toy.second();
        assertTrue(stage.standing.isEmpty(), "no place, no toy");
        Spot at = stage.where(lilah).plus(5, 0, 0);
        place[0] = new CastleToySpot.Place("games", at.x(), at.y(), at.z(), 0);
        toy.second();
        assertTrue(stage.sees(lilah).contains("castle_toy"));
        stage.tap(lilah, CastleToy.KEY);
        assertEquals(List.of("Lilah"), gone);
        stage.where.put(lilah, at.plus(500, 0, 0));
        toy.second();
        assertTrue(stage.standing.isEmpty(), "nobody near it");
    }

    /** The owner, of 0.70.0: "it looks like the teacup is part of her hat because it's not actually floating above" it. */
    @Test
    void herThoughtFloatsClearOfHerHead() {
        byte[] model = com.dierks.homecraft.pack.PeopleArt.files(java.util.Set.of(), java.util.Set.of())
                .get("assets/hcm/models/item/people/person_thimble_head.json");
        double top = 0;
        for (com.google.gson.JsonElement e : com.google.gson.JsonParser.parseString(new String(model,
                java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("elements")) {
            top = Math.max(top, top(e.getAsJsonObject()));
        }
        top = (24 + 4 + top - 8) / 16 * 0.9375; // the model's middle is the head's, a figure is 15/16 of its pixels
        assertTrue(top <= LadyThimble.TOP + 0.01 && top > LadyThimble.TOP - 0.1, "her hair and the wreath end at " + top);
        assertTrue(LadyThimble.OVER_HEAD > top + 0.1, "her thought begins at " + LadyThimble.OVER_HEAD);
        assertTrue(LadyThimble.body().outfit().stream().noneMatch(p -> com.dierks.homecraft.dressup.DressCatalog.get(p).kind()
                == com.dierks.homecraft.dressup.Piece.Kind.HEAD), "and without the pack there is no hat to float over either");
    }

    /** How high a turned box of a model reaches. */
    private static double top(com.google.gson.JsonObject box) {
        double best = -99;
        for (int i = 0; i < 8; i++) {
            double[] v = new double[3];
            double[] o = {8, 8, 8};
            double[] turn = new double[3];
            com.google.gson.JsonObject r = box.getAsJsonObject("rotation");
            for (int k = 0; k < 3; k++) {
                v[k] = box.getAsJsonArray((i >> k & 1) == 0 ? "from" : "to").get(k).getAsDouble();
                if (r != null) {
                    o[k] = r.getAsJsonArray("origin").get(k).getAsDouble();
                    turn[k] = Math.toRadians(r.get("xyz".substring(k, k + 1)).getAsDouble());
                }
            }
            double x = v[0] - o[0];
            double y = v[1] - o[1];
            double z = v[2] - o[2];
            double y1 = y * Math.cos(turn[0]) - z * Math.sin(turn[0]);
            double z1 = y * Math.sin(turn[0]) + z * Math.cos(turn[0]);
            double x1 = x * Math.cos(turn[1]) + z1 * Math.sin(turn[1]);
            best = Math.max(best, o[1] + x1 * Math.sin(turn[2]) + y1 * Math.cos(turn[2]));
        }
        return best;
    }
}
