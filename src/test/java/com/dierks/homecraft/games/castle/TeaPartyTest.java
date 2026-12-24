package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Guest;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole dinners in the castle's own tea room, tick by tick and tap by tap, on a stage that writes everything down: for
 * one and for two, on every level, with a wrong guess, left in the middle; and nothing is ever left standing.
 */
class TeaPartyTest {

    private final FakeStage stage = new FakeStage();
    private final TeaParty party = stage.add(new TeaParty(stage.kit, () -> stage.now));

    private Player atTea(String name, boolean pack) {
        Player p = stage.join(name, pack);
        stage.walk(p, 28, 16, 44.5);
        stage.run(20);
        return p;
    }

    /** The middle of the plate before a stool, where a tap on the table lands. */
    private Spot plate(int seat) {
        Spot m = FakeStage.SITE.spot("table");
        CastleSite.Cell c = FakeStage.SITE.stools().get(seat).at();
        double dx = c.x() + 0.5 - m.x();
        double dz = c.z() + 0.5 - m.z();
        double far = Math.hypot(dx, dz);
        return new Spot(m.x() + dx / far * 1.7, m.y(), m.z() + dz / far * 1.7, 0, 0);
    }

    private void choose(Player p, SkillLevel level) {
        stage.choose(p, "level.tea:" + level.ordinal());
    }

    /** Five taps, and they come and sit down: the first lid is on the table. */
    private void lay(Player... who) {
        for (int i = 0; i < TeaRules.LAYING; i++) {
            stage.tap(who[i % who.length], CastleSite.TABLE, FakeStage.SITE.spot("table"));
        }
        assertEquals(Phase.LID, party.rules().phase());
        stage.run(80);
    }

    /** The lid comes off, and everything is told. */
    private void lift(Player p) {
        waitFor(Phase.LID);
        stage.run(70); // whoever is still coming
        if (party.rules().phase() == Phase.LID) {
            stage.walk(p, 27, 16, 44.5);
            stage.tap(p, CastleSite.TABLE, FakeStage.SITE.spot("table"));
        }
        waitFor(Phase.SERVING);
        stage.run(10);
    }

    private void waitFor(Phase phase) {
        for (int i = 0; i < 1200 && party.rules().phase() != phase; i++) {
            stage.run(1);
        }
        assertEquals(phase, party.rules().phase());
    }

    private List<Integer> guests() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < TeaRules.SEATS; i++) {
            if (party.rules().animal(i) != null) {
                out.add(i);
            }
        }
        return out;
    }

    private void fetch(Player p, Food f) {
        stage.walk(p, 17, 16, 44);
        stage.tap(p, CastleSite.FOOD + party.rules().board().indexOf(f));
        assertEquals(f.art(), stage.hands.get(p.getUniqueId()));
        stage.walk(p, 21, 16, 40.5);
    }

    private void serve(Player p, int seat) {
        for (Food f : List.copyOf(party.rules().wants(seat))) {
            fetch(p, f);
            stage.tap(p, CastleSite.SEAT + seat);
            assertNull(stage.hands.get(p.getUniqueId()), "it is eaten");
        }
    }

    /** One course, from its lid to the next. */
    private void course(Player p) {
        lift(p);
        for (int g : guests()) {
            serve(p, g);
        }
        assertEquals(Phase.CLEARING, party.rules().phase());
        stage.run(70);
    }

    private void courses(Player p) {
        while (party.rules().phase() != Phase.CAKE) {
            course(p);
        }
    }

    private void cakeAndCheers(Player... who) {
        for (int i = 0; i < 3; i++) {
            for (Player p : who) {
                stage.tap(p, CastleSite.TABLE);
            }
        }
        assertEquals(Phase.CHEERS, party.rules().phase());
        stage.run(30); // the cups come
        for (Player p : who) {
            stage.tap(p, CastleSite.TABLE);
        }
        assertEquals(Phase.OVER, party.rules().phase());
    }

    private Food notWanted(int seat) {
        return party.rules().board().stream().filter(f -> f != null && !party.rules().wants(seat).contains(f)).findFirst().orElseThrow();
    }

    private long clouds(Player p, String what) {
        return stage.sees(p).stream().filter(what::equals).count();
    }

    private CastleStage.Shown shown(String art) {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && ("hcm:" + art).equals(d.model())).map(s -> (CastleStage.Shown) s.thing).findFirst().orElse(null);
    }

    private Spot where(String art) {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && ("hcm:" + art).equals(d.model())).map(s -> s.at).findFirst().orElse(null);
    }

    // ---- whole meals ------------------------------------------------------------------------------------------------------------------

    @Test
    void aWholeDinnerForOne() {
        Player lilah = atTea("Lilah", true);
        List<String> room = stage.sees(lilah);
        for (Food f : Food.of(TeaRules.Kind.SWEET)) {
            assertTrue(room.contains(f.art()), "on the sideboard: " + f);
        }
        assertTrue(room.contains("castle_teapot") && !room.toString().contains("castle_cloth"));
        assertTrue(room.containsAll(List.of("castle_food_pizza", "castle_food_donut")), "the turtle's menu");
        int before = stage.standing.size();

        lay(lilah);
        assertEquals(2, guests().size(), "her first dinner is the turtle's");
        assertEquals(2, stage.count(Body.class));
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.containsAll(List.of("castle_cloth_mint", "castle_lid", "castle_candles_lit", "castle_plate_white",
                "castle_plate_pink", "castle_cup_white", "castle_cup_pink", "castle_crown", "castle_wish_lids_1")), sees.toString());
        assertEquals(5, clouds(lilah, "castle_lid"), "the big one, and one over each of the four dishes");
        assertFalse(sees.contains("castle_wish"), "nobody has told anything");
        lift(lilah);
        assertEquals(2, clouds(lilah, "castle_wish"));
        assertEquals(0, clouds(lilah, "castle_lid"));
        assertFalse(stage.sees(lilah).contains("castle_cake_stand"), "nothing tall in the middle while there is something to see");
        CastleProps.Prop medal = party.props().get("medal");
        assertTrue(medal.at().y() - FakeStage.SITE.spot("table").y() + 0.735 * medal.scale() < 1.62 - 0.85, "whoever sits opposite a guest looks over it");
        for (int g : guests()) {
            String want = party.rules().wants(g).get(0).art();
            assertTrue(clouds(lilah, want) >= 2, "in the cloud and on the sideboard: " + want);
        }

        // a wrong guess, on the plate before the first guest
        int first = guests().get(0);
        Food right = party.rules().wants(first).get(0);
        Food wrong = notWanted(first);
        fetch(lilah, wrong);
        stage.tap(lilah, CastleSite.TABLE, plate(first));
        assertEquals(wrong.art(), stage.hands.get(lilah.getUniqueId()), "it stays in her hand");
        assertEquals(List.of(right), party.rules().wants(first));

        fetch(lilah, right);
        stage.tap(lilah, TeaParty.PLACE + first);
        assertNull(stage.hands.get(lilah.getUniqueId()));
        stage.run(20);
        assertTrue(stage.sounds().contains("entity.generic.eat") || stage.sounds().contains("entity.generic.drink"));
        serve(lilah, guests().get(1));
        assertEquals(Phase.CLEARING, party.rules().phase());
        stage.run(70);
        assertEquals(Phase.LID, party.rules().phase(), "and now the sweets");
        course(lilah);
        assertEquals(Phase.CAKE, party.rules().phase());
        assertTrue(stage.sees(lilah).contains("castle_cake_3"));
        cakeAndCheers(lilah);
        assertTrue(stage.kit.evening().lit(CastleActivity.TEA));
        assertEquals(Set.of(SkillLevel.EASY), stage.kit.evening().beaten(CastleActivity.TEA));
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA), "counted before the show is over");
        stage.run(TeaParty.GOODBYE + 40);
        assertEquals(Phase.BARE, party.rules().phase());
        stage.walk(lilah, 28, 16, 44.5);
        stage.run(CastleEvening.ROSES);
        assertEquals(before + FakeStage.FLOWER, stage.standing.size(), "the room as it was");
        assertEquals(0, stage.count(Body.class));

        lay(lilah);
        assertEquals(SkillLevel.EASY, party.rules().level(), "nobody is moved up behind their back");
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty(), "nothing is left standing");
        assertTrue(stage.most < 150, "never too much at once: " + stage.most);
    }

    /** All seven courses of the fox by heart: each kept as the best, the fox's level counted with the fourth. */
    @Test
    void theWholeFoxByHeart() {
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad);
        assertEquals(SkillLevel.HARD, party.rules().level());
        assertTrue(stage.sees(dad).contains("castle_cloth_peach"));
        assertEquals(3, clouds(dad, "castle_bell"));
        assertFalse(stage.sees(dad).contains("castle_candles_lit"));
        for (int n = 1; n <= 7; n++) {
            assertEquals(n >= 5, stage.sees(dad).contains("castle_cake_3"), "with the fox done there is a cake to be had");
            assertEquals(n >= 5, menuFox() == 15, "and the fox over the menu has come to life");
            Map<Guest, List<List<String>>> said = new HashMap<>();
            stage.run(70);
            stage.walk(dad, 27, 16, 44.5);
            stage.tap(dad, CastleSite.TABLE);
            for (int i = 0; i < 1000 && party.rules().phase() != Phase.SERVING; i++) {
                stage.run(1);
                for (int g : guests()) {
                    Spot over = new Spot(FakeStage.SITE.stools().get(g).at().x() + 0.5, 0, FakeStage.SITE.stools().get(g).at().z() + 0.5, 0, 0);
                    List<String> there = stage.standing.values().stream().filter(s -> s.seenBy.contains(dad) && s.at.from(over) < 1
                            && s.thing instanceof CastleStage.Shown).map(s -> ((CastleStage.Shown) s.thing).model()).toList();
                    if (there.contains("hcm:castle_wish")) { // the cloud over the guest, as he sees it
                        said.computeIfAbsent(party.rules().animal(g), k -> new ArrayList<>()).add(there.stream().filter(m ->
                                m.contains("_food_")).sorted().toList());
                    }
                }
                assertTrue(clouds(dad, "castle_wish") <= 1, "one after another");
            }
            stage.run(30);
            assertEquals(0, clouds(dad, "castle_wish"));
            assertEquals(guests().size(), said.size());
            for (int g : guests()) {
                List<List<String>> told = said.get(party.rules().animal(g));
                List<String> wants = party.rules().wants(g).stream().map(f -> "hcm:" + f.art()).sorted().toList();
                assertTrue(told.size() >= 20 * wants.size() && told.stream().allMatch(wants::equals), wants + " but " + told);
                Spot stool = new Spot(FakeStage.SITE.stools().get(g).at().x() + 0.5, 0, FakeStage.SITE.stools().get(g).at().z() + 0.5, 0, 0);
                assertTrue(stage.standing.values().stream().anyMatch(s -> s.body != null && s.at.from(stool) < 0.5), "it sits there");
                serve(dad, g);
            }
            assertEquals(n, stage.kit.levels().noted(dad.getUniqueId(), TeaParty.BEST));
            assertEquals(n >= 4, stage.kit.evening().beaten(CastleActivity.TEA).contains(SkillLevel.HARD));
            stage.run(65);
        }
        assertEquals(Phase.CAKE, party.rules().phase());
        assertFalse(stage.rockets.isEmpty(), "a golden finale");
        cakeAndCheers(dad);
        assertEquals(SkillLevel.HARD, stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.TEA));
        stage.run(TeaParty.GOODBYE + 40);
        assertTrue(shown("castle_crown") != null);
        stage.leave(dad);
        assertTrue(stage.standing.isEmpty());
        assertTrue(stage.most < 150, "never too much at once: " + stage.most);
    }

    /** The last bell is spent in the third course: fireworks, cake, the rose; the best is two, and no fox on the wall. */
    @Test
    void theLastBellEndsItInFireworks() {
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad);
        course(dad);
        course(dad);
        lift(dad);
        int g = guests().get(0);
        fetch(dad, notWanted(g));
        for (int i = 0; i < 4; i++) {
            assertEquals(Phase.SERVING, party.rules().phase());
            assertEquals(3 - i, party.rules().bells());
            assertEquals(3 - i, stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                    && "hcm:castle_bell".equals(d.model()) && d.light() == 15).count(), "how many are left can be seen");
            stage.run(70);
            stage.tap(dad, CastleSite.SEAT + g);
        }
        assertEquals(Phase.CLEARING, party.rules().phase());
        assertNull(stage.hands.get(dad.getUniqueId()));
        stage.run(50);
        assertEquals(2, stage.rockets.size(), "one for each course he had");
        waitFor(Phase.CAKE);
        cakeAndCheers(dad);
        assertEquals(2, stage.kit.levels().noted(dad.getUniqueId(), TeaParty.BEST));
        assertTrue(stage.kit.evening().lit(CastleActivity.TEA), "the rose is his all the same");
        assertTrue(stage.kit.evening().beaten(CastleActivity.TEA).isEmpty());
        assertNull(stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.TEA));
        assertEquals(1, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TEA));
    }

    @Test
    void aBellHasThemAllTellItAgain() {
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad);
        lift(dad);
        stage.heard.clear();
        stage.tap(dad, TeaParty.TEABELL + 1);
        assertEquals(Phase.TELLING, party.rules().phase());
        assertEquals(2, party.rules().bells());
        assertEquals(6, clouds(dad, "castle_lid"), "nothing can be taken meanwhile");
        stage.tap(dad, CastleSite.FOOD + 3);
        assertNull(stage.hands.get(dad.getUniqueId()));
        stage.tap(dad, TeaParty.TEABELL + 1);
        assertEquals(2, party.rules().bells(), "nor rung");
        waitFor(Phase.SERVING);
        // the cake may be had once two courses are done, and not before
        stage.tap(dad, TeaParty.TEACAKE);
        assertEquals(Phase.SERVING, party.rules().phase());
        for (int g : guests()) {
            serve(dad, g);
        }
        stage.run(70);
        for (int i = 0; i < 3; i++) {
            course(dad);
        }
        waitFor(Phase.LID);
        stage.run(40);
        stage.heard.clear();
        stage.tap(dad, TeaParty.TEACAKE);
        stage.run(20);
        assertEquals(Phase.LID, party.rules().phase(), "one naturally taps a cake");
        assertTrue(stage.sounds().contains("item.armor.equip_chain"), "or this? says the lid");
        stage.tap(dad, TeaParty.TEACAKE);
        assertEquals(Phase.CAKE, party.rules().phase());
        stage.choose(dad, "level.tea:0"); // for the next one
        cakeAndCheers(dad);
        assertEquals(Set.of(SkillLevel.HARD), stage.kit.evening().beaten(CastleActivity.TEA));
        assertEquals(SkillLevel.HARD, stage.kit.levels().usual(dad.getUniqueId(), CastleActivity.TEA));
    }

    /** How bright the fox is that stands behind the menu's fourth picture, or -1. */
    private int menuFox() {
        CastleProps.Prop fox = party.props().get("menu.fox");
        return fox == null ? -1 : fox.light();
    }

    private String at(Player p) { // the small animal at their place
        CastleProps.Prop a = party.props().get("plays." + party.rules().place(p.getUniqueId()));
        return a == null ? null : a.model();
    }

    /** What he taps over the cake is for next time: the rabbit he has just finished is his. */
    @Test
    void aTurtleTappedOverTheCakeTakesNothingBack() {
        Player lilah = atTea("Lilah", true);
        choose(lilah, SkillLevel.NORMAL);
        lay(lilah);
        courses(lilah);
        choose(lilah, SkillLevel.EASY);
        stage.run(30);
        assertTrue(stage.sees(lilah).contains("castle_cloth_pink"), "the cloth stays");
        cakeAndCheers(lilah);
        assertEquals(Set.of(SkillLevel.NORMAL), stage.kit.evening().beaten(CastleActivity.TEA));
        assertEquals(SkillLevel.NORMAL, stage.kit.levels().usual(lilah.getUniqueId(), CastleActivity.TEA));
    }

    /** A gentler choice under the lid is another course: the places are laid for that. */
    @Test
    void theTableIsLaidForWhatIsServed() {
        Player lilah = atTea("Lilah", true);
        choose(lilah, SkillLevel.HARD);
        lay(lilah);
        assertTrue(clouds(lilah, "castle_bowl_white") > 0);
        choose(lilah, SkillLevel.EASY);
        assertEquals(Phase.LID, party.rules().phase());
        assertEquals(0, clouds(lilah, "castle_bowl_white"));
        assertTrue(clouds(lilah, "castle_plate_white") > 0, "a main course is served on plates");
    }

    /** She came last and has no stool, on the fox: with the cake a guest hops off for her, and she has cake, cup and flower. */
    @Test
    void theThirdOneHasCakeAsWell() {
        Player dad = atTea("Dad", true);
        Player gran = atTea("Gran", true);
        choose(dad, SkillLevel.HARD);
        choose(gran, SkillLevel.HARD);
        lay(dad, gran);
        Player lilah = atTea("Lilah", true);
        lift(dad);
        stage.tap(lilah, CastleSite.SEAT + guests().get(0));
        fetch(lilah, notWanted(guests().get(0)));
        stage.tap(lilah, CastleSite.SEAT + guests().get(0));
        assertEquals(-1, party.rules().place(lilah.getUniqueId()));
        for (int g : guests()) {
            serve(dad, g);
        }
        stage.run(70);
        courses(dad);
        stage.run(60);
        assertEquals(3, clouds(lilah, "castle_cake_3"), "a cake for each");
        assertEquals(3, guests().size());
        assertEquals(3, stage.count(Body.class), "and one guest has said goodbye");
        cakeAndCheers(dad, gran, lilah);
        for (Player p : List.of(dad, gran, lilah)) {
            assertEquals(1, stage.kit.levels().times(p.getUniqueId(), CastleActivity.TEA), p.getName());
        }
        stage.run(TeaParty.GOODBYE + 40);
        assertEquals(0, stage.count(Body.class));
    }

    /** Whoever plays has a fox at their place, whoever helps a turtle; so nobody wonders what costs a bell. */
    @Test
    void everybodySeesWhoPlaysAndWhoHelps() {
        Player dad = atTea("Dad", true);
        Player lilah = atTea("Lilah", true);
        choose(dad, SkillLevel.HARD);
        lay(dad, lilah);
        assertEquals("hcm:castle_level_hard", at(dad));
        assertEquals("hcm:castle_level_easy", at(lilah));
        choose(lilah, SkillLevel.HARD);
        stage.run(20);
        assertEquals("hcm:castle_level_hard", at(lilah), "she asked for it");
        choose(lilah, SkillLevel.EASY);
        stage.run(20);
        assertEquals("hcm:castle_level_easy", at(lilah));
        assertEquals(SkillLevel.HARD, party.rules().level());
        // he steps out for a moment: she is still the helper, and his fox a fox; for long, and it is hers
        stage.walk(dad, 40.5, 16, 80);
        stage.run(400);
        assertEquals("hcm:castle_level_easy", at(lilah));
        choose(lilah, SkillLevel.EASY);
        assertEquals(SkillLevel.HARD, party.rules().level());
        stage.run((int) (TeaParty.AWAY_MS / 50));
        assertEquals(SkillLevel.EASY, party.rules().level());
        assertNull(at(lilah), "on the turtle there is nothing to tell apart");
    }

    /** The outer bells stand close to two of the places: the nearer one is meant, whatever is in the hand. */
    @Test
    void aTapBetweenABellAndAPlateMeansTheNearer() {
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad);
        lift(dad);
        Spot bell = party.props().get("bell.0").at();
        int g = guests().stream().min(java.util.Comparator.comparingDouble(s -> plate(s).from(bell))).orElseThrow();
        fetch(dad, notWanted(g));
        stage.tap(dad, CastleSite.TABLE, new Spot(bell.x() + 0.1, bell.y(), bell.z(), 0, 0));
        assertEquals(Phase.TELLING, party.rules().phase(), "he rang");
        assertEquals(2, party.rules().bells());
    }

    /** From the stools on the east side the bells stand before the lid: under the lid a tap on them is meant for it. */
    @Test
    void aBellBeforeTheLidLiftsIt() {
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad);
        stage.tap(dad, TeaParty.TEABELL + 2);
        assertEquals(Phase.TELLING, party.rules().phase());
        assertEquals(3, party.rules().bells());
    }

    /** The donut looks lovely, but her cake is over there: that is what a tap on the sideboard says. */
    @Test
    void theSideboardPointsToTheCake() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        courses(lilah);
        for (String what : List.of("the cake", "the cup")) {
            stage.run(30);
            stage.heard.clear();
            stage.tap(lilah, CastleSite.FOOD + 2);
            stage.run(12);
            assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals("block.note_block.chime") && h.at() != null
                    && h.at().from(plate(party.rules().place(lilah.getUniqueId()))) < 0.1), what);
            for (int i = 0; i < 3 && party.rules().phase() == Phase.CAKE; i++) {
                stage.tap(lilah, CastleSite.TABLE);
            }
        }
    }

    // ---- wishes ---------------------------------------------------------------------------------------------------------------------------

    @Test
    void onTheRabbitTheWishClosesOnTheWayToTheSideboard() {
        Player lilah = atTea("Lilah", true);
        choose(lilah, SkillLevel.NORMAL);
        lay(lilah);
        course(lilah);
        lift(lilah);
        assertEquals(3, guests().size());
        assertTrue(stage.sees(lilah).contains("castle_wish"));
        stage.walk(lilah, 17, 16, 44);
        stage.run(8);
        assertFalse(stage.sees(lilah).contains("castle_wish"), "to be remembered");
        assertEquals(3, clouds(lilah, "castle_wish_lids_1"));
        stage.walk(lilah, 21, 16, 40.5);
        stage.tap(lilah, CastleSite.SEAT + guests().get(1));
        assertEquals(1, clouds(lilah, "castle_wish"), "a tap shows that one again");
        stage.run(110);
        assertFalse(stage.sees(lilah).contains("castle_wish"), "for five seconds");
    }

    @Test
    void theLidLiftsByItselfForWhoeverWaits() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        stage.run(100);
        assertEquals(Phase.SERVING, party.rules().phase());
    }

    /** The fox's guests tell it only to somebody who is there to see it. */
    @Test
    void theFoxsLidWaitsForSomebodyWhoLooks() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        choose(dad, SkillLevel.HARD);
        lay(dad, lilah);
        stage.walk(dad, 17, 16, 44);
        for (int i = 0; i < 5; i++) {
            stage.heard.clear();
            stage.tap(lilah, CastleSite.TABLE);
            assertFalse(stage.heard.isEmpty(), "it rattles");
            assertEquals(Phase.LID, party.rules().phase(), "he stands at the sideboard");
        }
        stage.walk(dad, 23.5, 16, 38.5);
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.LID, party.rules().phase(), "nor does she lift it while he is just turning round");
        stage.tap(dad, CastleSite.TABLE);
        assertEquals(Phase.TELLING, party.rules().phase());
        // but it never stays shut for good
        FakeStage s = new FakeStage();
        TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
        Player a = s.join("Lilah", true);
        Player b = s.join("Dad", true);
        s.walk(a, 28, 16, 44.5);
        s.walk(b, 17, 16, 44);
        s.run(20);
        s.choose(b, "level.tea:2");
        for (int i = 0; i < 5; i++) {
            s.tap(a, CastleSite.TABLE);
        }
        s.run((int) (TeaParty.LID_PATIENCE_MS / 50) + 20);
        s.tap(a, CastleSite.TABLE);
        assertEquals(Phase.TELLING, t.rules().phase());
    }

    private long at(CastleSite.Cell there) {
        return stage.heard.stream().filter(h -> h.what().equals("block.note_block.chime") && h.at() != null
                && Math.hypot(h.at().x() - there.x() - 0.5, h.at().z() - there.z() - 0.5) < 0.1).count();
    }

    /** On the turtle, which teaches it: an empty hand on a guest makes the dish it wants hop over there. */
    @Test
    void anEmptyHandIsShownWhereTheDishIs() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        lift(lilah);
        int g = guests().get(0);
        CastleSite.Cell there = FakeStage.SITE.foods().get(party.rules().board().indexOf(party.rules().wants(g).get(0)));
        stage.heard.clear();
        stage.tap(lilah, CastleSite.SEAT + g);
        stage.run(40);
        assertEquals(3, at(there));
        for (SkillLevel l : List.of(SkillLevel.NORMAL, SkillLevel.HARD)) { // the others leave that to them
            TeaPartyTest t = new TeaPartyTest();
            Player p = t.atTea("Lilah", true);
            t.choose(p, l);
            t.lay(p);
            t.lift(p);
            t.stage.run(40);
            t.stage.heard.clear();
            t.stage.tap(p, CastleSite.SEAT + t.guests().get(0));
            t.stage.run(40);
            assertFalse(t.stage.heard.isEmpty());
            assertTrue(t.stage.heard.stream().noneMatch(h -> h.at() != null && h.at().x() < there.x() + 1.5),
                    "nothing at the sideboard");
        }
    }

    @Test
    void dadsErrandShutsNoCloudInHerFace() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        choose(lilah, SkillLevel.NORMAL);
        lay(lilah, dad);
        course(lilah);
        lift(lilah);
        stage.run(120);
        assertEquals(0, clouds(lilah, "castle_wish"));
        stage.tap(lilah, CastleSite.SEAT + guests().get(0));
        assertEquals(1, clouds(lilah, "castle_wish"));
        assertEquals(2, clouds(lilah, "castle_wish_lids_1"));
        assertEquals(0, clouds(dad, "castle_wish"));
        assertEquals(3, clouds(dad, "castle_wish_lids_1"), "each their own");
        stage.walk(dad, 17, 16, 44);
        stage.run(20);
        stage.tap(dad, CastleSite.FOOD + 1);
        assertEquals(1, clouds(lilah, "castle_wish"), "she is still looking");
        stage.walk(lilah, 17, 16, 42);
        stage.run(8);
        assertEquals(0, clouds(lilah, "castle_wish"), "her own errand is another thing");
    }

    /** No cloud over an empty cushion: each comes once its animal has landed, and stays; and only then the lid. */
    @Test
    void theCloudsComeWithTheGuests() {
        Player lilah = atTea("Lilah", true);
        choose(lilah, SkillLevel.HARD);
        for (int i = 0; i < 5; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        long last = 0;
        for (int i = 0; i < 90; i++) {
            long now = clouds(lilah, "castle_wish_lids_1");
            assertTrue(now >= last, "none goes again");
            assertTrue(i > 15 || now == 0, "nobody has sat down yet");
            assertEquals(now == 3, shownLid(), "the lid comes when they all sit");
            last = now;
            stage.run(1);
        }
        assertEquals(3, last);
    }

    private boolean shownLid() {
        Spot m = FakeStage.SITE.spot("table");
        return stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.Shown d
                && "hcm:castle_lid".equals(d.model()) && s.at.from(m) < 0.1);
    }

    // ---- how hard it is ------------------------------------------------------------------------------------------------------------------------

    /** What he had to ask about: he takes the fox with her there, and it is the fox; and everybody can see it. */
    @Test
    void dadsFoxIsAFoxAndSheHelps() {
        Player dad = atTea("Dad", true);
        Player lilah = atTea("Lilah", true);
        choose(dad, SkillLevel.HARD);
        lay(dad, lilah);
        assertEquals(SkillLevel.HARD, party.rules().level());
        assertTrue(stage.sees(lilah).contains("castle_cloth_peach"));
        assertEquals(3, stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && "hcm:castle_level_hard".equals(d.model()) && d.light() == 15).count(), "on the stand, on the table, at his place");
        lift(dad);
        // she brings a wrong dish and rings the bells: a giggle and a hop
        int g = guests().get(0);
        fetch(lilah, notWanted(g));
        stage.tap(lilah, CastleSite.SEAT + g);
        stage.tap(lilah, TeaParty.TEABELL + 0);
        assertEquals(3, party.rules().bells());
        assertEquals(Phase.SERVING, party.rules().phase());
        assertEquals(0, clouds(lilah, "castle_wish"));
        // and a right one: it counts
        serve(lilah, g);
        assertTrue(party.rules().earned().contains(lilah.getUniqueId()));
        // her turtle is for the next dinner
        choose(lilah, SkillLevel.EASY);
        assertEquals(SkillLevel.HARD, party.rules().level());
        assertTrue(stage.sees(lilah).contains("castle_cloth_peach"));
        // he taps the rabbit: his own dinner, so at once
        choose(dad, SkillLevel.NORMAL);
        assertEquals(SkillLevel.NORMAL, party.rules().level());
        assertTrue(stage.sees(lilah).contains("castle_cloth_pink") && stage.sees(lilah).contains("castle_candles_lit"));
        assertFalse(stage.sees(lilah).contains("castle_bell"));
        assertTrue(stage.standing.values().stream().noneMatch(s -> s.thing instanceof CastleStage.TapBox b && b.width() == 0.42));
        // he goes: it is hers now
        stage.leave(dad);
        choose(lilah, SkillLevel.EASY);
        assertEquals(SkillLevel.EASY, party.rules().level());
        for (int s : guests()) {
            serve(lilah, s);
        }
        stage.run(70);
        courses(lilah);
        cakeAndCheers(lilah);
        assertEquals(Set.of(SkillLevel.EASY), stage.kit.evening().beaten(CastleActivity.TEA), "the gentlest that was played");
    }

    @Test
    void theClothFollowsTheStandUntilTheLastTap() {
        Player lilah = atTea("Lilah", true);
        for (int i = 0; i < 4; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        assertTrue(stage.sees(lilah).contains("castle_cloth_mint"));
        choose(lilah, SkillLevel.HARD);
        assertTrue(stage.sees(lilah).contains("castle_cloth_peach"));
        assertEquals(4, clouds(lilah, "castle_bowl_white"), "places for four, with bowls for the starter");
        choose(lilah, SkillLevel.NORMAL);
        assertTrue(stage.sees(lilah).contains("castle_cloth_pink"));
        assertEquals(3, clouds(lilah, "castle_bowl_white"));
        choose(lilah, SkillLevel.EASY);
        assertEquals(2, clouds(lilah, "castle_plate_white"), "the turtle begins with the main course");
        choose(lilah, SkillLevel.NORMAL);
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(SkillLevel.NORMAL, party.rules().level());
    }

    /** The menu over the sideboard: how many courses, which is next, and each player's own crown over their best. */
    @Test
    void theMenuShowsHowFarOneCame() {
        Player dad = atTea("Dad", true);
        Player lilah = atTea("Lilah", true);
        stage.kit.levels().note(dad.getUniqueId(), TeaParty.BEST, 5);
        stage.run(20);
        assertEquals(0, clouds(dad, "castle_menu_star"));
        choose(dad, SkillLevel.HARD);
        assertEquals(3, clouds(dad, "castle_menu_star"), "before anybody has begun");
        long hers = clouds(lilah, "castle_crown");
        assertEquals(hers + 1, clouds(dad, "castle_crown"), "only he sees his");
        lay(dad);
        assertEquals(1, stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d && d.light() == 15
                && "hcm:castle_food_tomato_soup".equals(d.model())).count(), "the first course is bright");
        course(dad);
        assertEquals(5, stage.kit.levels().noted(dad.getUniqueId(), TeaParty.BEST), "not lost by a worse evening");
    }

    // ---- for two ---------------------------------------------------------------------------------------------------------------------------------

    private void walkOff(Player p) {
        stage.walking.add(p.getUniqueId());
        stage.run(3);
        stage.walking.clear();
        assertFalse(stage.sits(p.getUniqueId()));
    }

    @Test
    void forTwoWithDadAsAGuest() {
        stage.cushions = true;
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        lift(lilah);
        stage.wishTapped = 1;
        stage.tap(lilah, CastleSite.SEAT + 5);
        stage.run(20);
        assertTrue(stage.sits(lilah.getUniqueId()) && stage.screens.isEmpty(), "nobody is there to bring her anything");
        walkOff(lilah);
        Player dad = atTea("Dad", false);
        int seat = 4;
        assertTrue(party.rules().free(seat));
        stage.tap(dad, CastleSite.SEAT + seat);
        assertTrue(stage.sits(dad.getUniqueId()));
        assertEquals(List.of(), stage.screens, "he only sits down");
        stage.run(12);
        assertEquals(List.of("wish"), stage.screens, "and is asked in a moment");
        assertEquals(dad.getUniqueId(), party.rules().guest(seat));
        Food his = party.rules().wants(seat).get(0);
        Spot him = stage.where(dad);
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.Shown c
                && "hcm:castle_wish".equals(c.model()) && s.at.from(him) < 0.1 && s.at.y() > him.y() + 2.6), "clear of any hat");
        // he thinks again, and closes it: he sits and wishes as before
        stage.wishTapped = -1;
        stage.tap(dad, CastleSite.SEAT + seat);
        assertEquals(List.of("wish", "wish"), stage.screens);
        assertTrue(stage.sits(dad.getUniqueId()));
        assertEquals(List.of(his), party.rules().wants(seat));
        for (int g : guests()) {
            serve(lilah, g);
        }
        assertEquals(Phase.SERVING, party.rules().phase());
        fetch(lilah, his);
        stage.run(11);
        stage.taps.press(lilah, CastleTaps.VISITOR, him, dad, stage.now); // she taps him
        assertEquals(Phase.CLEARING, party.rules().phase());
        assertTrue(stage.sees(lilah).contains("castle_plate_blue") && stage.sees(lilah).contains("castle_plate_pink"));
        assertTrue(stage.sits(dad.getUniqueId()), "he sits there as long as he likes");
        // the sweets: his place hops, and a tap on it asks him again
        waitFor(Phase.LID);
        assertTrue(stage.sees(lilah).contains("castle_dessert_blue"), "with a dish for the sweets");
        assertEquals(2, stage.screens.size(), "nobody is asked without a tap");
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.TapBox && s.at.from(plate(seat)) < 0.1));
        stage.wishTapped = 0;
        stage.tap(dad, TeaParty.PLACE + seat);
        assertEquals(3, stage.screens.size());
        assertEquals(1, party.rules().wants(seat).size());
        lift(lilah);
        serve(lilah, seat);
        for (int g : guests()) {
            serve(lilah, g);
        }
        stage.run(70);
        assertEquals(Phase.CAKE, party.rules().phase());
        Spot cake = where("castle_cake_3");
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        // from his stool he bites; another stool with the cake half eaten: it comes along, and that tap bites nothing
        stage.tap(dad, TeaParty.PLACE + seat);
        assertEquals(2, party.rules().cake(dad.getUniqueId()));
        int other = 0;
        while (!party.rules().free(other)) {
            other++;
        }
        stage.tap(dad, CastleSite.SEAT + other);
        assertEquals(2, party.rules().cake(dad.getUniqueId()));
        assertEquals(other, party.rules().place(dad.getUniqueId()));
        assertEquals(cake.y(), where("castle_cake_3") == null ? cake.y() : 0, 1e-9);
        for (int i = 0; i < 2; i++) {
            stage.tap(dad, TeaParty.PLACE + other);
        }
        assertEquals(Phase.CHEERS, party.rules().phase());
        stage.run(30);
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.CHEERS, party.rules().phase(), "his cup too");
        stage.tap(dad, CastleSite.TABLE);
        assertEquals(Phase.OVER, party.rules().phase());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA));
        assertEquals(1, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TEA), "he was a guest: it is his too");
        stage.run(TeaParty.GOODBYE + 40);
        assertTrue(stage.sits(dad.getUniqueId()));
        assertEquals(other, party.rules().place(dad.getUniqueId()), "and there his place is at the next one");
        stage.leave(dad);
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    /** Whoever sits down before the guests are drawn keeps the stool: the animals sit elsewhere, on every level. */
    @Test
    void theAnimalsLeaveThemTheirStools() {
        for (int a = 0; a < 6; a++) {
            for (int b = 0; b < 6; b++) {
                if (a == b) {
                    continue;
                }
                TeaPartyTest t = new TeaPartyTest();
                Player lilah = t.atTea("Lilah", true);
                Player dad = t.atTea("Dad", true);
                Player gran = t.atTea("Gran", true);
                t.choose(dad, SkillLevel.values()[(a + b) % 3]);
                t.stage.tap(lilah, CastleSite.SEAT + a);
                t.stage.tap(dad, CastleSite.SEAT + b);
                int third = 0;
                while (third == a || third == b) {
                    third++;
                }
                t.stage.tap(gran, CastleSite.SEAT + third);
                assertFalse(t.stage.sits(gran.getUniqueId()), "there are guests to come");
                for (int i = 0; t.party.rules().phase() != Phase.LID; i++) {
                    t.stage.tap(i % 2 == 0 ? lilah : dad, CastleSite.TABLE); // from where they sit
                }
                t.stage.run(80);
                int n = t.guests().size();
                assertEquals(new int[]{2, 2, 3}[(a + b) % 3], n);
                assertFalse(t.guests().contains(a) || t.guests().contains(b));
                assertEquals(a, t.party.rules().place(lilah.getUniqueId()));
                assertEquals(b, t.party.rules().place(dad.getUniqueId()));
                assertTrue(t.stage.sits(lilah.getUniqueId()) && t.stage.sits(dad.getUniqueId()));
                if ((a + b) % 3 == 2) {
                    t.stage.tap(dad, CastleSite.TABLE);
                    assertEquals(Phase.TELLING, t.party.rules().phase(), "the fox tells it to whoever sits there");
                }
            }
        }
    }

    /** She sat down before there was anything to choose from: she is asked when the first lid is on the table. */
    @Test
    void whoeverSitsWhileTheTableIsLaidIsAskedAtTheFirstLid() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        stage.tap(lilah, CastleSite.SEAT + 4);
        stage.run(30);
        stage.wishTapped = 0;
        for (int i = 0; i < TeaRules.LAYING; i++) {
            assertEquals(List.of(), stage.screens);
            stage.tap(dad, CastleSite.TABLE);
        }
        stage.run(15);
        assertEquals(List.of("wish"), stage.screens);
        assertEquals(lilah.getUniqueId(), party.rules().guest(4));
        TeaPartyTest t = new TeaPartyTest(); // but nobody on the fox
        Player a = t.atTea("Lilah", true);
        Player b = t.atTea("Dad", true);
        t.choose(b, SkillLevel.HARD);
        t.stage.tap(a, CastleSite.SEAT + 4);
        t.lay(b);
        assertEquals(List.of(), t.stage.screens);
    }

    /** The most there can ever be: the fox's four guests with three wishes each, two players, and the rest. */
    @Test
    void theFullestTableIsNotTooMuch() {
        for (boolean own : new boolean[]{true, false}) { // with cushions of the server's own, and with ours
            TeaPartyTest t = new TeaPartyTest();
            FakeStage s = t.stage;
            s.cushioned = true;
            s.cushions = own;
            s.add(new CastleScenery(s.kit));
            s.add(new LadyThimble(s.kit, () -> List.of(CastleActivity.TEA), () -> s.now));
            Player lilah = t.atTea("Lilah", true);
            Player dad = t.atTea("Dad", true);
            t.choose(dad, SkillLevel.HARD);
            t.lay(lilah, dad);
            s.run(20);
            for (int n = 0; n < 6; n++) {
                t.course(dad);
            }
            t.lift(dad);
            assertEquals(4, t.guests().size());
            int with = s.most;
            s.pack.remove(lilah);
            s.run(40);
            System.out.println("the fullest table" + (own ? ", on 26.3" : "") + ": " + with + ", one of them without the pack " + s.most);
            assertTrue(with <= (own ? 155 : 170), "all with the pack: " + with);
            assertTrue(s.most <= (own ? 285 : 315), "one of them without: " + s.most);
        }
    }

    @Test
    void leavingAtAnyMomentLeavesNothing() {
        Set<Phase> left = EnumSet.noneOf(Phase.class);
        for (int stop = 0; stop < 140; stop++) {
            FakeStage s = new FakeStage(stop);
            TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
            Player p = s.join("Lilah", stop % 2 == 0);
            s.walk(p, 28, 16, 44.5);
            s.run(20);
            s.choose(p, "level.tea:" + stop % 3);
            Random r = new Random(stop);
            for (int i = 0; i < stop && t.rules().phase() != Phase.OVER; i++) {
                s.tap(p, CastleSite.TABLE);
                s.run(r.nextInt(30));
                for (int seat = 0; seat < 6 && t.rules().phase() == Phase.SERVING; seat++) {
                    List<Food> wants = t.rules().wants(seat);
                    if (!wants.isEmpty() && r.nextInt(3) == 0) {
                        s.tap(p, CastleSite.FOOD + t.rules().board().indexOf(wants.get(0)));
                        s.tap(p, CastleSite.SEAT + seat);
                    }
                }
            }
            left.add(t.rules().phase());
            s.leave(p);
            assertTrue(s.standing.isEmpty(), "after " + stop + " taps");
            assertEquals(Phase.BARE, t.rules().phase());
            Player again = s.join("Lilah", true);
            s.run(300);
            assertEquals(0, s.count(Body.class), "nothing of the old party comes late");
            s.leave(again);
        }
        assertTrue(left.size() >= 8, left.toString());
    }

    @Test
    void oneLeavesAndTheOtherGoesOn() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(lilah, dad);
        lift(lilah);
        stage.wishTapped = 0;
        stage.tap(dad, CastleSite.SEAT + party.rules().place(dad.getUniqueId()));
        fetch(dad, party.rules().board().get(4));
        stage.leave(dad);
        assertNull(party.hand(dad.getUniqueId()));
        for (int g : guests()) {
            serve(lilah, g);
        }
        stage.run(70);
        courses(lilah);
        cakeAndCheers(lilah);
    }

    /** What was served is still served when she comes back ({@code CastleUnfinishedTest}); until then nothing stands about. */
    @Test
    void aTableNobodyIsAtClearsItself() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        lift(lilah);
        fetch(lilah, party.rules().board().get(3));
        stage.walk(lilah, 40.5, 16, 80);
        stage.run((TeaParty.EMPTY_SECONDS - 5) * 20);
        assertEquals(Phase.SERVING, party.rules().phase(), "a while to look round");
        stage.run(200);
        assertEquals(0, stage.count(Body.class));
        assertTrue(stage.sees(lilah).stream().noneMatch(m -> m.startsWith("castle_cloth") || m.startsWith("castle_wish")));
        assertNull(stage.hands.get(lilah.getUniqueId()), "what she carried is back on the sideboard");
        assertTrue(stage.sees(lilah).contains("castle_teapot"));
    }

    // ---- taps ------------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void nobodyIsHungryBeforeTheirTime() {
        Player lilah = atTea("Lilah", true);
        stage.tap(lilah, CastleSite.FOOD + 1);
        assertNull(stage.hands.get(lilah.getUniqueId()));
        assertEquals(Phase.BARE, party.rules().phase());
        Spot table = FakeStage.SITE.spot("table");
        for (String what : List.of("the teapot", "the lid")) {
            stage.heard.clear();
            stage.run(12);
            assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals("block.note_block.chime") && h.at() != null
                    && h.at().from(table) < 0.1), what + " says: here first");
            if (party.rules().phase() == Phase.BARE) {
                lay(lilah);
                stage.tap(lilah, CastleSite.FOOD + 3);
                assertNull(stage.hands.get(lilah.getUniqueId()));
            }
        }
    }

    /** She sits down and lays the whole table from there, whichever stool it is; the tap that sits down does nothing else. */
    @Test
    void theWholeTableIsLaidFromOneStool() {
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            FakeStage s = new FakeStage(seat);
            TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
            Player p = s.join("Lilah", true);
            s.walk(p, 28, 16, 44.5);
            s.tap(p, CastleSite.SEAT + seat);
            assertTrue(s.sits(p.getUniqueId()));
            assertEquals(0, t.rules().laid());
            assertEquals(seat, t.rules().place(p.getUniqueId()));
            for (int i = 1; i <= TeaRules.LAYING; i++) {
                s.heard.clear();
                s.tap(p, CastleSite.TABLE);
                assertEquals(i, t.rules().laid());
                assertFalse(s.heard.isEmpty());
            }
            assertEquals(Phase.LID, t.rules().phase());
            s.run(170);
            assertEquals(Phase.SERVING, t.rules().phase());
            Food f = t.rules().board().get(3);
            s.tap(p, CastleSite.FOOD + 3);
            assertEquals(f.art(), s.hands.get(p.getUniqueId()));
            assertFalse(s.sits(p.getUniqueId()), "off with it");
            s.tap(p, CastleSite.SEAT + seat);
            assertTrue(s.sits(p.getUniqueId()));
            assertEquals(f.art(), s.hands.get(p.getUniqueId()), "she sits down with it, and has it still");
        }
    }

    /** The food itself: a tap on any place bites her own cake and lifts her own cup, for whoever taps it. */
    @Test
    void anyPlaceAtTheTableDoesWhatIsMeant() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        courses(lilah);
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, TeaParty.PLACE + i * 2 % 6);
        }
        assertEquals(Phase.CHEERS, party.rules().phase());
        int seat = party.rules().place(lilah.getUniqueId());
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.TapBox
                && s.at.from(plate(seat)) < 0.1), "what stands on the plate can be tapped itself");
        stage.run(30);
        stage.tap(lilah, TeaParty.PLACE + 3);
        assertEquals(Phase.OVER, party.rules().phase());
    }

    /** The last cup stands on the plate, where the cake stood; it hops and lands, is lifted, and comes down again. */
    @Test
    void theLastCupStandsOnThePlate() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(lilah, dad);
        courses(lilah);
        Spot cake = where("castle_cake_3");
        int small = (int) clouds(lilah, "castle_cup_pink");
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, CastleSite.TABLE);
            stage.tap(dad, CastleSite.TABLE);
        }
        assertEquals(1, small);
        assertEquals(1, clouds(lilah, "castle_cup_pink"), "one cup, not two");
        Spot at = where("castle_cup_pink");
        assertTrue(at.from(cake) < 1e-6 || at.from(plate(party.rules().place(lilah.getUniqueId()))) < 0.1, "where the cake stood");
        assertEquals(FakeStage.SITE.spot("table").y() + 0.125, at.y(), 0.01, "on the plate");
        double high = 0;
        int down = 0;
        for (int i = 0; i < 80; i++) {
            stage.run(1);
            double up = where("castle_cup_pink").y() - at.y();
            high = Math.max(high, up);
            down += up < 1e-6 ? 1 : 0;
        }
        assertTrue(high > 0.1 && high < 0.3 && down > 60, "a little hop now and then, and it always lands: " + high + " " + down);
        stage.tap(lilah, CastleSite.TABLE);
        stage.run(8);
        Spot up = where("castle_cup_pink");
        Spot middle = FakeStage.SITE.spot("table");
        assertTrue(up.y() > at.y() + 0.4 && up.from(middle) < at.from(middle) - 0.3, "up and towards the middle");
        stage.run(40);
        assertEquals(at, where("castle_cup_pink"), "and back on its plate");
        stage.tap(dad, CastleSite.TABLE);
        stage.run(60);
        assertEquals(Phase.OVER, party.rules().phase());
        assertEquals(at, where("castle_cup_pink"));
    }

    /** Whatever she taps at whatever moment, on whatever level, something is heard. */
    @Test
    void everyTapIsAnswered() {
        Set<Phase> seen = EnumSet.noneOf(Phase.class);
        for (int level = 0; level < 3; level++) {
            TeaPartyTest t = new TeaPartyTest();
            Player lilah = t.atTea("Lilah", true);
            t.choose(lilah, SkillLevel.values()[level]);
            List<String> keys = new ArrayList<>(List.of(TeaParty.TEACAKE, TeaParty.TEABELL + 0, TeaParty.TEABELL + 2));
            for (int i = 0; i < 8; i++) {
                keys.add(CastleSite.FOOD + i);
            }
            for (int i = 0; i < 6; i++) {
                keys.add(CastleSite.SEAT + i);
                keys.add(TeaParty.PLACE + i);
            }
            List<Spot> table = new ArrayList<>(List.of(FakeStage.SITE.spot("table")));
            for (int i = 0; i < 6; i++) {
                table.add(plate(i));
            }
            Random r = new Random(4 + level);
            for (int i = 0; i < 2500; i++) {
                Phase phase = t.party.rules().phase();
                if (phase == Phase.OVER) {
                    t.stage.run(200);
                    continue;
                }
                t.stage.run(11);
                phase = t.party.rules().phase();
                seen.add(phase);
                t.stage.heard.clear();
                String key;
                if (r.nextInt(3) == 0) {
                    int n = r.nextInt(7);
                    key = CastleSite.TABLE + "@" + n;
                    t.stage.taps.press(lilah, CastleSite.TABLE, table.get(n), null, t.stage.now);
                } else {
                    key = keys.get(r.nextInt(keys.size()));
                    t.stage.taps.press(lilah, key, t.stage.where(lilah), null, t.stage.now);
                }
                assertFalse(t.stage.heard.isEmpty(), "silence at " + key + " while " + phase);
            }
        }
        assertEquals(EnumSet.complementOf(EnumSet.of(Phase.SWAP, Phase.OVER)), seen, "every step was tried");
    }

    @Test
    void whatIsInTheHandGoesBackToTheSideboard() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(lilah, dad);
        lift(lilah);
        Food one = party.rules().board().get(3);
        fetch(dad, one);
        stage.tap(dad, CastleSite.FOOD + 3); // tapped twice is still only taken
        assertEquals(one.art(), stage.hands.get(dad.getUniqueId()));
        stage.run(60);
        stage.tap(dad, CastleSite.FOOD + 3);
        assertNull(stage.hands.get(dad.getUniqueId()), "later on it is put back");
        fetch(dad, one);
        for (int g : guests()) { // whatever is in a hand when the course is done goes back
            serve(lilah, g);
        }
        assertEquals(Phase.CLEARING, party.rules().phase());
        assertNull(stage.hands.get(dad.getUniqueId()));
    }

    @Test
    void twoDishesAtOnceAreBothEaten() {
        Player lilah = atTea("Lilah", true);
        choose(lilah, SkillLevel.NORMAL);
        lay(lilah);
        course(lilah);
        course(lilah);
        lift(lilah);
        int g = guests().stream().filter(s -> party.rules().wants(s).size() == 2).findFirst().orElseThrow();
        List<Food> wants = List.copyOf(party.rules().wants(g));
        fetch(lilah, wants.get(0));
        stage.tap(lilah, CastleSite.SEAT + g);
        fetch(lilah, wants.get(1));
        stage.tap(lilah, CastleSite.SEAT + g);
        stage.run(40);
        assertTrue(smallest(wants.get(1)) > 0.1 && smallest(wants.get(1)) < 0.5, "being eaten, by its own bites");
        assertTrue(smallest(wants.get(0)) > 0.5, "the plate has the other now");
        stage.run(20);
        assertTrue(smallest(wants.get(1)) > 0.5, "and eaten up");
    }

    /** How big the smallest of this food is, wherever it stands: one on a plate shrinks. */
    private double smallest(Food f) {
        return stage.standing.values().stream().filter(s -> s.thing instanceof CastleStage.Shown d
                && ("hcm:" + f.art()).equals(d.model())).mapToDouble(s -> ((CastleStage.Shown) s.thing).sx()).min().orElse(1);
    }

    /** She taps her cake fast: the cups still come up before they can clink. */
    @Test
    void theCupsAreNotTappedPast() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        courses(lilah);
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        assertEquals(Phase.CHEERS, party.rules().phase());
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.CHEERS, party.rules().phase(), "the cup is still growing");
        stage.run(20);
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.OVER, party.rules().phase());
    }

    /** Dad laid one thing and then only stands there; she gets her cups, petals and count all the same. */
    @Test
    void dadWithHisTelephoneHoldsNothingUp() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(dad, lilah, lilah, lilah, lilah);
        courses(lilah);
        stage.tap(dad, CastleSite.SEAT + party.rules().place(dad.getUniqueId())); // a bite, and a message comes in
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        assertEquals(Phase.CAKE, party.rules().phase());
        stage.run(20 * 21);
        assertEquals(Phase.CHEERS, party.rules().phase());
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.OVER, party.rules().phase());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA));
        assertEquals(0, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TEA));
    }
}
