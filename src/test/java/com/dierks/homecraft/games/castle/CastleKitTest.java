package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleLevels.Easing;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import com.dierks.homecraft.pack.CastleArt;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What every activity of the castle is built with: things shown, figures, taps, how hard it is, and the one cheer. */
class CastleKitTest {

    private final FakeStage stage = new FakeStage();
    private final CastleSet set = stage.kit.set();
    private final Spot at = FakeStage.SITE.spot("hall");

    private FakeStage.Standing only(Class<? extends CastleStage.Thing> kind) {
        List<FakeStage.Standing> all = stage.standing.values().stream().filter(s -> kind.isInstance(s.thing)).toList();
        assertEquals(1, all.size());
        return all.get(0);
    }

    // ---- props ---------------------------------------------------------------------------------------------------------------

    @Test
    void whoeverHasThePackSeesTheModelAndEverybodyElseThePlainLook() {
        String plain = CastleArt.get("castle_giftbox").plain().get(0).material().name();
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", false);
        stage.run(1);
        List<String> before = stage.sees(dad);
        set.props().put("pot", Prop.art("castle_giftbox", at));
        assertTrue(stage.sees(lilah).contains("castle_giftbox") && !stage.sees(lilah).contains(plain));
        assertTrue(stage.sees(dad).contains(plain) && !stage.sees(dad).contains("castle_giftbox"));
        Player gran = stage.join("Gran", true);
        stage.run(20);
        assertTrue(stage.sees(gran).contains("castle_giftbox"), "somebody new sees it within a second");
        stage.pack.remove(lilah);
        stage.run(20);
        assertTrue(stage.sees(lilah).contains(plain) && !stage.sees(lilah).contains("castle_giftbox"), "her pack is off");
        set.props().take("pot");
        assertFalse(stage.sees(dad).contains(plain));
        assertTrue(stage.sees(dad).containsAll(before));
    }

    @Test
    void aThingIsForWhomItIsMeant() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", false);
        boolean[] his = {false};
        set.props().put("clue", Prop.item(Material.BOOKSHELF, at).only(p -> p == lilah || his[0]));
        assertTrue(stage.sees(lilah).contains("BOOKSHELF"));
        assertFalse(stage.sees(dad).contains("BOOKSHELF"));
        his[0] = true;
        set.props().second();
        assertTrue(stage.sees(dad).contains("BOOKSHELF"), "asked again every second");
        set.props().put("both", Prop.item(Material.CHEST, at));
        assertTrue(stage.sees(dad).contains("CHEST") && stage.sees(lilah).contains("CHEST"));
        // everybody's, then only hers, then everybody's again
        set.props().put("both", Prop.item(Material.CHEST, at).only(p -> p == lilah));
        assertTrue(stage.sees(lilah).contains("CHEST"));
        assertFalse(stage.sees(dad).contains("CHEST"), "the server showed it to everybody: it has to be made anew");
        set.props().put("both", Prop.item(Material.CHEST, at));
        assertTrue(stage.sees(dad).contains("CHEST") && stage.sees(lilah).contains("CHEST"));
    }

    /** What the hunt's clues and the ball's tiles do: put again and again with a predicate made on the spot. */
    @Test
    void whomItIsForIsAskedAtEveryPutAndNothingElseIsTouched() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        set.props().put("tile", Prop.item(Material.PINK_WOOL, at).only(p -> p == lilah));
        UUID id = stage.standing.keySet().iterator().next();
        set.props().bounce("tile");
        double big = ((Shown) stage.standing.get(id).thing).sx();
        set.props().put("tile", Prop.item(Material.PINK_WOOL, at).only(p -> p == dad));
        assertTrue(stage.sees(dad).contains("PINK_WOOL"), "at once, not in a second");
        assertFalse(stage.sees(lilah).contains("PINK_WOOL"));
        assertTrue(stage.standing.containsKey(id), "the same thing");
        assertEquals(big, ((Shown) stage.standing.get(id).thing).sx(), "still in the middle of its bounce");
    }

    /** She came in before her pack had loaded, went to the Clubhouse, and is back with it: only one of the two looks. */
    @Test
    void aPackThatLoadsWhileSheIsFarAwayNeverShowsHerBoth() {
        for (boolean first : new boolean[]{true, false}) {
            FakeStage s = new FakeStage();
            CastleSet things = s.kit.set();
            Player lilah = s.join("Lilah", first);
            s.join("Dad", first); // he still needs the look she had
            s.join("Gran", !first); // and somebody the other one
            things.props().put("pot", Prop.art("castle_teapot", at));
            s.where.put(lilah, at.plus(1000, 0, 0));
            things.props().second();
            if (first) {
                s.pack.remove(lilah);
            } else {
                s.pack.add(lilah);
            }
            things.props().second();
            s.where.put(lilah, at);
            things.props().second();
            assertEquals(!first, s.sees(lilah).contains("castle_teapot"));
            assertEquals(first, s.sees(lilah).contains("FLOWER_POT"));
        }
    }

    @Test
    void puttingWhatIsThereChangesNothingAndWhatVanishedComesBack() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", false);
        Prop pot = Prop.art("castle_teapot", at);
        set.props().put("pot", pot);
        List<UUID> ids = new ArrayList<>(stage.standing.keySet());
        assertEquals(2, ids.size(), "the model and the flower pot");
        set.props().put("pot", Prop.art("castle_teapot", at));
        set.props().put("pot", pot.scale(2));
        set.props().put("pot", pot.at(at.plus(1, 0, 0)));
        assertEquals(ids, new ArrayList<>(stage.standing.keySet()), "bigger or elsewhere, it is the same thing");
        assertEquals(at.x() + 1, stage.standing.get(ids.get(0)).at.x());
        stage.standing.remove(ids.get(0));
        set.props().second();
        assertEquals(2, stage.standing.size(), "made again, both of it");
        set.props().put("pot", Prop.art("castle_note", at));
        assertEquals(2, stage.standing.size(), "another thing takes its place");
        assertTrue(set.props().has("pot"));
        stage.loaded = false;
        set.props().put("far", pot);
        assertEquals(2, stage.standing.size());
        stage.loaded = true;
        set.props().second();
        assertEquals(4, stage.standing.size(), "it stands as soon as it can");
        stage.leave(dad);
        set.props().second();
        assertEquals(2, stage.standing.size(), "nobody needs the plain look any more");
        stage.where.put(lilah, at.plus(1000, 0, 0));
        set.props().second();
        assertEquals(0, stage.standing.size(), "nobody is near enough to need any");
        stage.where.put(lilah, at);
        set.props().second();
        assertEquals(2, stage.standing.size());
        assertTrue(stage.sees(lilah).contains("castle_teapot"));
        set.clear();
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void aBounceEndsAsItBegan() {
        stage.join("Lilah", true);
        set.props().put("pot", Prop.item(Material.CAKE, at).scale(0.5));
        FakeStage.Standing s = only(CastleStage.Shown.class);
        set.props().bounce("pot");
        set.tick();
        set.props().bounce("pot"); // again, in the middle of it
        assertTrue(((Shown) s.thing).sx() > 0.6);
        for (int i = 0; i < 10; i++) {
            set.tick();
        }
        assertEquals(0.5, ((Shown) s.thing).sx(), 1e-9);
        set.props().take("pot");
        set.props().grow("small", Prop.item(Material.CAKE, at));
        assertTrue(((Shown) only(CastleStage.Shown.class).thing).sx() < 0.1);
        set.tick();
        set.tick();
        assertEquals(1, ((Shown) only(CastleStage.Shown.class).thing).sx(), 1e-9);
    }

    @Test
    void aTapBoxIsAKey() {
        Player lilah = stage.join("Lilah", true);
        List<String> heard = new ArrayList<>();
        stage.taps.answer("pot", tap -> heard.add(tap.player().getName()));
        stage.taps.answer("frog:", tap -> heard.add(tap.key() + "=" + tap.number()));
        set.props().tap("box", at, 1, 1, "pot");
        assertEquals(new TapBox(1, 1), only(TapBox.class).thing);
        set.props().tap("box", at, 1, 1, "pot");
        only(TapBox.class);
        assertThrows(IllegalStateException.class, () -> stage.taps.answer("pot", tap -> { }), "two for one thing");
        stage.tap(lilah, "pot");
        stage.tap(lilah, "frog:2");
        stage.taps.press(lilah, "frog:2", at, null, stage.now + 499);
        stage.taps.press(lilah, "frog:1", at, null, stage.now + 499);
        assertEquals(List.of("Lilah", "frog:2=2", "frog:1=1"), heard, "one tap is one answer, however many clicks it is");
        assertEquals(-1, new CastleTaps.Tap(lilah, "table", at, null).number());
        stage.taps.answer(CastleTaps.VISITOR, tap -> heard.add("tea"));
        stage.taps.answer(CastleTaps.VISITOR, tap -> heard.add("ball"));
        stage.tap(lilah, CastleTaps.VISITOR);
        assertEquals(List.of("tea", "ball"), heard.subList(3, 5), "another visitor is everybody's: each is told");
        set.props().take("box");
        assertTrue(stage.standing.values().stream().noneMatch(s -> s.thing instanceof TapBox));
    }

    // ---- figures ---------------------------------------------------------------------------------------------------------------------

    @Test
    void aFigureWalksItsLineAndSaysWhenItIsThere() {
        stage.join("Lilah", true);
        boolean[] there = {false};
        Figure f = set.figures().add("lady", Body.person("alex"), at).tap("lady", 1, 2);
        f.wear("castle_teapot", 2, 0, 1);
        f.walk(List.of(at.plus(2, 0, 0), at.plus(2, 0, 3)), 4, () -> there[0] = true);
        FakeStage.Standing body = only(Body.class);
        for (int i = 0; i < 10; i++) {
            set.tick();
        }
        assertEquals(at.x() + 2, f.at().x(), 1e-6);
        assertEquals(-90, f.at().yaw(), 1e-3, "facing the way it goes");
        f.pause(true);
        for (int i = 0; i < 20; i++) {
            set.tick();
        }
        assertEquals(at.z(), f.at().z(), 1e-6, "it waits");
        assertTrue(f.going());
        f.pause(false);
        for (int i = 0; i < 16; i++) {
            set.tick();
        }
        assertTrue(there[0]);
        assertFalse(f.going());
        assertEquals(at.z() + 3, body.at.z(), 1e-6);
        assertEquals(at.z() + 3, only(TapBox.class).at.z(), 1e-6, "and its box with it");
        for (FakeStage.Standing s : stage.standing.values()) {
            if (s.thing instanceof Shown) {
                assertEquals(at.z() + 3, s.at.z(), 1e-6, "and what it carries");
                assertEquals(at.y() + 2, s.at.y(), 1e-6);
            }
        }
    }

    @Test
    void aLineInTheAirIsFlownEvenly() {
        Figure f = set.figures().add("parrot", Body.animal(EntityType.PARROT, 1), at).tap("parrot", 1, 1);
        f.walk(List.of(at.plus(4, 3, 0), at.plus(8, 0, 0), at.plus(8, 2, 0)), 5, null);
        double last = at.y();
        for (int i = 0; i < 20; i++) {
            set.tick();
            assertEquals(0.75 * (f.at().x() - at.x()), f.at().y() - at.y(), 1e-6, "no step at a corner");
            assertTrue(Math.abs(f.at().y() - last) < 0.2);
            last = f.at().y();
        }
        for (int i = 0; i < 29; i++) {
            set.tick();
        }
        assertEquals(at.y() + 2, f.at().y(), 1e-6, "straight up too");
        assertEquals(at.y() + 2, only(TapBox.class).at.y(), 1e-6, "with its tap box");
        assertFalse(f.going());
    }

    /** Two who waltz: round each other, face to face, which no walk can do. */
    @Test
    void whoeverIsPlacedLooksWhereTheyAreTold() {
        stage.join("Lilah", true);
        boolean[] there = {false};
        Figure f = set.figures().add("lady", Body.person("alex"), at).wear("castle_crown", 1.8, 0, 1);
        FakeStage.Standing body = only(Body.class);
        f.walk(List.of(at.plus(5, 0, 0)), 4, () -> there[0] = true);
        set.tick();
        for (int i = 1; i <= 40; i++) {
            f.place(at.plus(i * 0.1, 0, 0).turned(180));
            set.tick();
            assertEquals(at.x() + i * 0.1, body.at.x(), 1e-6);
            assertEquals(180, body.at.yaw(), 1e-6, "backwards, if that is how it is");
        }
        assertFalse(there[0], "the walk is over, and nobody arrived");
        assertFalse(f.going());
        f.hop(1);
        f.place(at.turned(0));
        set.tick();
        assertTrue(body.at.y() > at.y(), "gestures go on top");
        FakeStage.Standing crown = only(Shown.class);
        assertEquals(at.x(), crown.at.x(), 1e-6, "and what they wear comes along");
    }

    /** What the hunt's chests, hat boxes and vases and the tower's bell do; none of it changes a block. */
    @Test
    void lidsVasesTheBellAndSillyHats() {
        Player lilah = stage.join("Lilah", true);
        CastleSite.Cell chest = null;
        CastleSite.Cell vase = null;
        for (CastleSite.PeekPlace p : FakeStage.SITE.peeks()) {
            chest = p.kind() == CastleSite.Peek.CHEST ? p.at() : chest;
            vase = p.kind() == CastleSite.Peek.VASE ? p.at() : vase;
        }
        stage.heard.clear();
        stage.lid(chest, true);
        stage.wobble(vase);
        stage.ring(FakeStage.SITE.cell("bell"));
        assertEquals(List.of("lid.open", "wobble", "bell"), stage.heard.stream().map(FakeStage.Heard::what).toList());
        assertEquals(chest.x() + 0.5, stage.heard.get(0).at().x(), "with its place, for the hunt's own test");
        assertEquals(java.util.Set.of(chest), stage.lids);
        CastleSite.Cell none = vase;
        assertThrows(AssertionError.class, () -> stage.lid(none, true));
        stage.hat(lilah, Material.LILY_PAD, "Lily pad");
        assertEquals(Material.LILY_PAD, stage.hats.get(lilah.getUniqueId()));
        stage.leave(lilah);
        assertTrue(stage.lids.isEmpty() && stage.hats.isEmpty(), "every lid is down when nobody is in");
    }

    @Test
    void aLeapLandsAndGesturesPass() {
        Figure f = set.figures().add("fox", Body.animal(EntityType.FOX, 1), at);
        FakeStage.Standing body = only(Body.class);
        double high = 0;
        f.leap(at.plus(0, 0.5, 2).turned(90), 1, 10, () -> f.hop(2));
        for (int i = 0; i < 60; i++) {
            set.tick();
            high = Math.max(high, body.at.y() - at.y());
        }
        assertTrue(high > 1);
        assertEquals(at.y() + 0.5, body.at.y(), 1e-6);
        assertEquals(90, body.at.yaw(), 1e-6);
        f.shake();
        f.nod();
        set.tick();
        set.tick();
        assertTrue(body.at.yaw() != 90 && body.at.pitch() != 0);
        f.bow();
        set.tick();
        assertEquals(CastleStage.Pose.BOW, body.pose);
        for (int i = 0; i < 40; i++) {
            set.tick();
        }
        assertEquals(CastleStage.Pose.STAND, body.pose);
        assertEquals(90, body.at.yaw(), 1e-6);
        assertEquals(0, body.at.pitch(), 1e-6);
    }

    @Test
    void whoVanishedIsThereAgainAndWhoGoesTakesTheirThings() {
        stage.join("Lilah", true);
        stage.join("Dad", false);
        Figure f = set.figures().add("fox", Body.animal(EntityType.FOX, 1), at).tap("seat:1", 1, 1)
                .wear("castle_crown", 1, 0, 1);
        assertEquals(4, stage.standing.size(), "a fox, its box, its crown twice");
        stage.standing.clear();
        set.second();
        assertEquals(4, stage.standing.size());
        assertSame(f, set.figures().get("fox"));
        set.figures().add("fox", Body.animal(EntityType.CAT, 1), at);
        assertEquals(1, stage.standing.size(), "somebody new of that name, without the old one's things");
        set.figures().remove("fox");
        assertTrue(stage.standing.isEmpty());
        assertNull(set.figures().get("fox"));
    }

    @Test
    void whatWasMeantForLaterIsForgottenWithTheRest() {
        boolean[] done = {false, false};
        set.after(3, () -> done[0] = true);
        set.after(6, () -> done[1] = true);
        set.tick();
        set.tick();
        set.tick();
        assertTrue(done[0]);
        set.clear();
        for (int i = 0; i < 10; i++) {
            set.tick();
        }
        assertFalse(done[1]);
    }

    // ---- how hard ------------------------------------------------------------------------------------------------------------------------

    @Test
    void anAdminSeesAndSetsHowHardItIs() {
        CastleLevels levels = stage.kit.levels();
        UUID lilah = new UUID(0, 1);
        assertTrue(CastleAdmin.level(levels, lilah, "Lilah", new String[]{"level", "Lilah", "tea"}).contains("easy"));
        assertTrue(CastleAdmin.level(levels, lilah, "Lilah", new String[]{"level", "Lilah", "tea", "hard"}).contains("hard"));
        assertEquals(SkillLevel.HARD, levels.next(CastleActivity.TEA));
        assertEquals(SkillLevel.HARD, levels.usual(lilah, CastleActivity.TEA));
        assertTrue(CastleAdmin.level(levels, null, null, new String[]{"level", "Nobody", "tea"}).contains("isn't online"));
        for (String[] wrong : new String[][]{{"level"}, {"level", "Lilah"}, {"level", "Lilah", "tee"},
                {"level", "Lilah", "tea", "harder"}}) {
            assertEquals(CastleAdmin.HELP.get(1), CastleAdmin.level(levels, lilah, "Lilah", wrong));
        }
    }

    @Test
    void helpComesAfterThreeWrongInARow() {
        Easing e = new Easing();
        assertFalse(e.wrong());
        assertFalse(e.wrong());
        e.right();
        assertFalse(e.wrong());
        assertFalse(e.wrong());
        assertTrue(e.wrong(), "now");
        assertFalse(e.wrong(), "said once");
        e.right();
        assertTrue(e.on());
        e.reset();
        assertFalse(e.on());
    }

    /** All three stand there for everybody; the one it is is big, bright and crowned; a tap, and one more for the harder two, changes that. */
    @Test
    void theStandShowsEverybodyWhichOneItIs() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", false);
        int[] told = {0};
        LevelStand stand = new LevelStand(stage.kit, set, CastleActivity.BALL, () -> told[0]++);
        stand.second(at);
        assertTrue(stage.sees(lilah).containsAll(List.of("castle_level_easy", "castle_level_normal", "castle_level_hard",
                "castle_crown")));
        assertTrue(stage.sees(dad).containsAll(List.of("TURTLE_SPAWN_EGG", "RABBIT_SPAWN_EGG", "FOX_SPAWN_EGG", "GOLD_NUGGET")));
        assertEquals("castle_level_easy", biggest());
        assertTrue(stage.sees(lilah).containsAll(List.of("castle_level_stand_easy", "castle_level_stand_normal", "castle_level_stand_hard")),
                "one, two and three stars");
        assertEquals(List.of("&a&lEasy", "&e&lMedium", "&c&lHard"), stage.standing.values().stream()
                .filter(s -> s.thing instanceof CastleStage.Words).map(s -> ((CastleStage.Words) s.thing).text()).toList());
        stage.choose(lilah, "level.ball:2");
        assertTrue(stage.screens.isEmpty(), "no menu");
        assertEquals(1, told[0]);
        assertEquals(SkillLevel.HARD, stage.kit.levels().next(CastleActivity.BALL));
        assertEquals("castle_level_hard", biggest());
        stage.choose(dad, "level.ball:1");
        assertEquals("castle_level_normal", biggest(), "the last one chosen counts");
        stand.second(at);
        // from the left: the turtle, the rabbit, the fox, and no tap box in another
        for (double yaw : new double[]{0, 90, -90, -45, 180}) {
            stand.second(at.turned(yaw));
            List<Spot> boxes = stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.TapBox)
                    .map(s -> s.at).toList();
            assertEquals(3, boxes.size());
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < i; j++) {
                    assertTrue(Math.max(Math.abs(boxes.get(i).x() - boxes.get(j).x()), Math.abs(boxes.get(i).z()
                            - boxes.get(j).z())) > LevelStand.BOX, "at " + yaw);
                }
            }
        }
    }

    private String biggest() {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d && d.model() != null
                        && d.model().startsWith("hcm:castle_level_") && !d.model().contains("stand") && d.light() == 15)
                .map(s -> ((CastleStage.Shown) s.thing).model().substring(4)).reduce((x, y) -> x + "+" + y).orElse("none");
    }

    private boolean offered(String level) {
        return stage.taps.marks().containsValue("level.ball:" + level);
    }

    /** She clicks away at the animals because she likes them: they are lovely to her, and nothing is chosen for anybody. */
    @Test
    void lovingAnAnimalIsNotChoosingIt() {
        Player lilah = stage.join("Lilah", true);
        int[] told = {0};
        LevelStand stand = new LevelStand(stage.kit, set, CastleActivity.BALL, () -> told[0]++);
        stage.run(40); // the roses in the hall
        stand.second(at);
        int before = stage.standing.size();
        for (int i = 0; i < 40; i++) { // as fast as a small hand goes, on one and on the other
            stage.heard.clear();
            stage.tap(lilah, "level.ball:" + (1 + i / 4 % 2));
            assertTrue(stage.sounds().contains("HEART"));
            stand.second(at);
        }
        assertEquals(SkillLevel.EASY, stage.kit.levels().next(CastleActivity.BALL));
        assertEquals(0, told[0]);
        assertTrue(stage.sees(lilah).containsAll(List.of("castle_eye", "castle_bell")), "what is different there");
        assertFalse(offered("5"), "while she clicks there is nothing to click by mistake");
        stage.run(LevelStand.REST);
        assertTrue(offered("5") && stage.sees(lilah).contains("castle_play"));
        // it is over the animal, clear of it: never where she was just clicking
        Map<UUID, String> marks = stage.taps.marks();
        FakeStage.Standing fox = standing(marks, "level.ball:2");
        FakeStage.Standing play = standing(marks, "level.ball:5");
        assertTrue(play.at.y() > fox.at.y() + ((CastleStage.TapBox) fox.thing).height() + 0.25);
        // and left alone it goes away by itself
        stage.run(LevelStand.STAYS);
        stand.second(at);
        assertEquals(before, stage.standing.size(), "as it was: " + stage.sees(lilah));
        // only a tap on that chooses it; the turtle is chosen at once, as ever
        stage.choose(lilah, "level.ball:1");
        assertEquals(SkillLevel.NORMAL, stage.kit.levels().next(CastleActivity.BALL));
        assertEquals(1, told[0]);
        assertFalse(offered("4"));
        stage.tap(lilah, "level.ball:0");
        assertEquals(SkillLevel.EASY, stage.kit.levels().next(CastleActivity.BALL));
        // whoever has finished it knows it: one tap
        Player dad = stage.join("Dad", true);
        stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
        stage.tap(dad, "level.ball:2");
        assertEquals(SkillLevel.HARD, stage.kit.levels().next(CastleActivity.BALL));
        stage.tap(lilah, "level.ball:2");
        assertFalse(stage.kit.levels().chose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD), "she only loves his fox");
    }

    private FakeStage.Standing standing(Map<UUID, String> marks, String key) {
        return stage.standing.get(marks.entrySet().stream().filter(e -> e.getValue().equals(key)).findFirst().orElseThrow().getKey());
    }

    /** Three times the turtle, and nobody ever moved on: the rabbit hops for whoever is near. That is all. */
    @Test
    void theRabbitHopsForSomebodyWhoKnowsTheTurtleWell() {
        Player lilah = stage.join("Lilah", true);
        LevelStand stand = new LevelStand(stage.kit, set, CastleActivity.BALL);
        for (int finished = 0; finished < 4; finished++) {
            stage.heard.clear();
            for (int i = 0; i < 30; i++) {
                stand.second(stage.where(lilah).plus(2, 0, 0));
            }
            assertEquals(finished < 3 ? 0 : 3, stage.heard.stream().filter(h -> h.what().contains("chime")).count());
            assertEquals(SkillLevel.EASY, stage.kit.levels().next(CastleActivity.BALL), "nobody is moved up");
            stage.kit.levels().done(lilah.getUniqueId(), CastleActivity.BALL);
        }
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.BALL, SkillLevel.HARD);
        stage.heard.clear();
        for (int i = 0; i < 30; i++) {
            stand.second(stage.where(lilah).plus(2, 0, 0));
        }
        assertTrue(stage.heard.isEmpty());
    }

    // ---- the evening --------------------------------------------------------------------------------------------------------------------------

    @Test
    void finishingSomethingIsOneCall() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        CastleEvening evening = stage.kit.evening();
        stage.run(20);
        assertEquals(3, stage.sees(lilah).stream().filter("castle_rose"::equals).count(), "three roses asleep");
        List<CastleActivity> all = List.of(CastleActivity.TEA, CastleActivity.BALL, CastleActivity.TIARA);
        assertEquals(CastleActivity.TEA, evening.next(all));
        stage.run(100);
        evening.finished(List.of(lilah), CastleActivity.TEA);
        assertTrue(evening.lit(CastleActivity.TEA), "counted at once");
        stage.run(20);
        assertEquals(2, stage.sees(dad).stream().filter("castle_rose_lit"::equals).count(), "in the window and over the table");
        stage.run(CastleEvening.ROSES + 20);
        assertEquals(1, stage.sees(dad).stream().filter("castle_rose_lit"::equals).count(), "everybody sees it lit");
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA));
        assertEquals(0, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TEA));
        assertEquals(CastleActivity.BALL, evening.next(all));
        assertNull(evening.next(List.of(CastleActivity.TEA)));
        evening.finished(List.of(), CastleActivity.BALL);
        assertFalse(evening.lit(CastleActivity.BALL), "nobody finished it");
        stage.leave(lilah);
        stage.leave(dad);
        assertTrue(evening.lit(CastleActivity.TEA), "a rose stays lit until all three are");
        Player again = stage.join("Lilah", true);
        all.forEach(a -> evening.finished(List.of(again), a));
        assertNull(evening.next(all));
        stage.leave(again);
        assertNull(evening.next(all), "nobody has rung the bell: it waits for them");
        Player last = stage.join("Lilah", true);
        stage.tap(last, CastleSite.BELL);
        stage.leave(last);
        assertEquals(CastleActivity.TEA, evening.next(all), "a new evening");
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void theKitKnowsWhoIsWhere() {
        Player lilah = stage.join("Lilah", true);
        Player dad = stage.join("Dad", true);
        stage.walk(dad, 29.5, 16, 44.5);
        assertEquals(List.of(dad), stage.kit.visitors(Area.TEA_ROOM));
        assertEquals(List.of(lilah), stage.kit.visitors(Area.GARDEN));
        assertSame(dad, stage.kit.nearest(FakeStage.SITE.spot("table"), 10));
        assertNull(stage.kit.nearest(FakeStage.SITE.spot("tower_room"), 6), "not through a ceiling");
    }

    @Test
    void placesTurnAndStepAsTheGameCountsThem() {
        Spot s = new Spot(0, 0, 0, 0, 0);
        assertEquals(0, s.facing(new Spot(0, 0, 5, 0, 0)).yaw(), 1e-6, "south");
        assertEquals(90, s.facing(new Spot(-5, 0, 0, 0, 0)).yaw(), 1e-6, "west");
        assertEquals(-90, s.facing(new Spot(5, 0, 0, 0, 0)).yaw(), 1e-6, "east");
        Spot west = s.turned(90).ahead(2, 1);
        assertEquals(-2, west.x(), 1e-6);
        assertEquals(1, west.z(), 1e-6, "left of west is south");
        assertSame(s, s.facing(s));
    }

    @Test
    void oneHandHoldsOneThingAndItIsKnownWhose() {
        FakeStage stage = new FakeStage();
        Player p = stage.join("Lilah", true);
        UUID id = p.getUniqueId();
        CastleHands hands = stage.kit.hands();
        Object tea = new Object();
        Object hunt = new Object();
        List<String> gone = new ArrayList<>();
        assertTrue(hands.give(p, tea, "castle_food_donut", "Donut", false, () -> gone.add("donut")));
        assertTrue(hands.give(p, tea, "castle_food_toast", "Toast", false, () -> gone.add("toast")));
        assertEquals(List.of(), gone, "its own room knows what it does");
        hands.empty(p, hunt);
        assertEquals("castle_food_toast", stage.hands.get(id), "not the hunt's to take away");
        assertTrue(hands.give(p, hunt, "castle_jewel_red", "Hide it!", true, () -> gone.add("jewel")));
        assertEquals(List.of("toast"), gone);
        assertFalse(hands.give(p, tea, "castle_food_donut", "Donut", false, () -> gone.add("donut")), "that one stays");
        hands.empty(p, tea);
        assertEquals("castle_jewel_red", stage.hands.get(id));
        hands.empty(p, hunt);
        assertTrue(stage.hands.isEmpty());
        assertTrue(hands.give(p, hunt, "castle_jewel_red", "Hide it!", true, () -> gone.add("jewel")));
        hands.left(id);
        assertTrue(hands.give(p, tea, "castle_food_donut", "Donut", false, () -> gone.add("donut")), "a new visit, an empty hand");
        assertEquals(List.of("toast"), gone);
    }

    @Test
    void aNoteIsStillThereAnotherDay() {
        FakeStage stage = new FakeStage();
        UUID id = FakeStage.player("Lilah").getUniqueId();
        assertEquals(0, stage.kit.levels().noted(id, "thing"));
        stage.kit.levels().note(id, "thing", 3);
        stage.kit.levels().forget(id);
        assertEquals(3, stage.kit.levels().noted(id, "thing"));
        assertEquals(Map.of("castle.note.thing", 3L), stage.counters.get(id));
    }
}
