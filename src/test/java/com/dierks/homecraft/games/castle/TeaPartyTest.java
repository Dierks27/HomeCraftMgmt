package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole tea parties in the castle's own tea room, tick by tick and tap by tap, on a stage that writes everything down: for
 * one and for two, with a wrong guess, left in the middle; and nothing is ever left standing.
 */
class TeaPartyTest {

    private final FakeStage stage = new FakeStage();
    private final TeaParty party = stage.add(new TeaParty(stage.kit, () -> stage.now));

    private Player atTea(String name, boolean pack) {
        Player p = stage.join(name, pack);
        stage.walk(p, 29, 16, 44.5);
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

    private void lay(Player... who) {
        for (int i = 0; i < TeaRules.LAYING; i++) {
            stage.tap(who[i % who.length], CastleSite.TABLE, FakeStage.SITE.spot("table"));
        }
        assertEquals(Phase.SERVING, party.rules().phase());
        stage.run(80); // they come and sit down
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
        stage.tap(p, CastleSite.FOOD + f.ordinal());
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

    @Test
    void aWholePartyForOne() {
        Player lilah = atTea("Lilah", true);
        List<String> room = stage.sees(lilah);
        for (Food f : Food.values()) {
            assertTrue(room.contains(f.art()), "on the sideboard: " + f);
        }
        assertTrue(room.contains("castle_teapot") && !room.toString().contains("castle_cloth"));
        int before = stage.standing.size();

        lay(lilah);
        assertEquals(2, guests().size(), "her first party is the turtle's");
        assertEquals(2, stage.count(Body.class));
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.toString().contains("castle_cloth_"), sees.toString());
        assertTrue(sees.containsAll(List.of("castle_cake_stand", "castle_candles_lit", "castle_plate_white",
                "castle_plate_pink", "castle_cup_white", "castle_cup_pink", "castle_crown", "castle_wish")), sees.toString());
        for (int g : guests()) {
            String want = party.rules().wants(g).get(0).art();
            assertEquals(2, sees.stream().filter(want::equals).count(), "in the cloud and on the sideboard: " + want);
        }

        // a wrong guess, on the plate before the first guest
        int first = guests().get(0);
        Food right = party.rules().wants(first).get(0);
        Food wrong = Food.values()[(right.ordinal() + 3) % 8];
        fetch(lilah, wrong);
        stage.tap(lilah, CastleSite.TABLE, plate(first));
        assertEquals(wrong.art(), stage.hands.get(lilah.getUniqueId()), "it stays in her hand");
        assertEquals(List.of(right), party.rules().wants(first));

        fetch(lilah, right);
        stage.tap(lilah, CastleSite.TABLE, plate(first));
        assertNull(stage.hands.get(lilah.getUniqueId()));
        stage.run(20);
        assertTrue(stage.sounds().contains("entity.generic.eat") || stage.sounds().contains("entity.generic.drink"));
        serve(lilah, guests().get(1));
        assertEquals(Phase.CAKE, party.rules().phase());
        assertTrue(stage.sees(lilah).contains("castle_cake_3"));
        cakeAndCheers(lilah);
        assertTrue(stage.kit.evening().lit(CastleActivity.TEA));
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA), "counted before the show is over");
        stage.run(TeaParty.GOODBYE + 40);
        assertEquals(Phase.BARE, party.rules().phase());
        stage.run(CastleEvening.ROSES);
        assertEquals(before + FakeStage.FLOWER - 1, stage.standing.size(), "the room as it was, but for its picture over a grey rose");
        assertEquals(0, stage.count(Body.class));

        lay(lilah);
        assertEquals(3, guests().size(), "from the second on it is the rabbit's");
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty(), "nothing is left standing");
        assertTrue(stage.most < 150, "never too much at once: " + stage.most);
    }

    @Test
    void onTheRabbitTheWishClosesOnTheWayToTheSideboard() {
        Player lilah = atTea("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        lay(lilah);
        assertTrue(stage.sees(lilah).contains("castle_wish"));
        stage.walk(lilah, 17, 16, 44);
        stage.run(8);
        assertFalse(stage.sees(lilah).contains("castle_wish"), "to be remembered");
        assertEquals(3, stage.sees(lilah).stream().filter("castle_wish_shut"::equals).count());
        stage.walk(lilah, 21, 16, 40.5);
        stage.tap(lilah, CastleSite.SEAT + guests().get(1));
        assertEquals(1, stage.sees(lilah).stream().filter("castle_wish"::equals).count(), "a tap shows that one again");
        stage.run(110);
        assertFalse(stage.sees(lilah).contains("castle_wish"), "for five seconds");
        assertEquals(1, stage.sees(lilah).stream().filter(party.rules().wants(guests().get(1)).get(0).art()::equals).count());
    }

    @Test
    void forTwoWithDadAsAGuest() {
        Player lilah = atTea("Lilah", true);
        assertFalse(stage.sees(lilah).contains("castle_chair"));
        lay(lilah);
        assertFalse(stage.sees(lilah).contains("castle_chair"), "no chair for one");
        Player dad = atTea("Dad", false);
        assertTrue(stage.sees(lilah).contains("castle_chair") && stage.sees(dad).contains("CHERRY_STAIRS"));
        int seat = party.rules().free(5) ? 5 : 1;
        stage.wishTapped = Food.TOAST;
        stage.tap(dad, CastleSite.SEAT + seat);
        assertEquals(List.of("wish"), stage.screens);
        assertEquals(dad.getUniqueId(), party.rules().guest(seat));
        stage.walk(dad, 28.4, 16, 47.5);
        stage.run(20);
        Spot his = stage.where(dad);
        assertTrue(stage.standing.values().stream().anyMatch(s -> s.thing instanceof CastleStage.Shown c
                && "hcm:castle_wish".equals(c.model()) && s.at.from(his) < 0.1 && s.at.y() > his.y() + 2), "over his head");
        for (int g : guests()) {
            serve(lilah, g);
        }
        assertEquals(Phase.SERVING, party.rules().phase());
        fetch(lilah, Food.TOAST);
        stage.run(11);
        stage.taps.press(lilah, CastleTaps.VISITOR, his, dad, stage.now); // she taps him
        assertEquals(Phase.CAKE, party.rules().phase());
        assertTrue(stage.sees(lilah).contains("castle_plate_blue") && stage.sees(lilah).contains("castle_plate_pink"));
        for (int i = 0; i < 3; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        assertEquals(Phase.CAKE, party.rules().phase());
        for (int i = 0; i < 3; i++) {
            stage.tap(dad, CastleSite.SEAT + seat); // from his own stool is as good
        }
        assertEquals(Phase.CHEERS, party.rules().phase());
        stage.run(30);
        stage.tap(lilah, CastleSite.TABLE);
        assertEquals(Phase.CHEERS, party.rules().phase(), "his cup too");
        stage.tap(dad, CastleSite.TABLE);
        assertEquals(Phase.OVER, party.rules().phase());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TEA));
        assertEquals(1, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TEA), "he sat down: it is his too");
        assertTrue(stage.most < 150, "never too much at once: " + stage.most);
        stage.leave(dad);
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    /** The most there can ever be: the fox's four guests, two players, one with the pack and one without, and the rest. */
    @Test
    void theFullestTableIsNotTooMuch() {
        stage.add(new CastleScenery(stage.kit));
        stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.TEA), () -> stage.now));
        Player lilah = atTea("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.HARD);
        Player dad = atTea("Dad", true);
        stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.TEA, SkillLevel.HARD);
        lay(lilah, dad);
        stage.run(20);
        assertEquals(4, guests().size());
        assertTrue(stage.most <= 100, "all with the pack: " + stage.most);
        stage.pack.remove(dad);
        stage.run(40);
        assertTrue(stage.most <= 190, "one of them without: " + stage.most);
    }

    @Test
    void leavingAtAnyMomentLeavesNothing() {
        for (int stop = 0; stop < 9; stop++) {
            FakeStage s = new FakeStage();
            TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
            Player p = s.join("Lilah", stop % 2 == 0);
            s.walk(p, 29, 16, 44.5);
            for (int i = 0; i < stop; i++) {
                s.tap(p, CastleSite.TABLE);
            }
            if (stop == 7) {
                s.run(60);
                s.tap(p, CastleSite.FOOD + 2);
                s.tap(p, CastleSite.SEAT + 2);
            }
            s.run(stop * 7);
            s.leave(p);
            assertTrue(s.standing.isEmpty(), "after " + stop + " taps");
            assertEquals(Phase.BARE, t.rules().phase());
            Player again = s.join("Lilah", true);
            s.run(300);
            assertEquals(0, s.count(Body.class), "nothing of the old party comes late");
            s.leave(again);
        }
    }

    @Test
    void oneLeavesAndTheOtherGoesOn() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(lilah, dad);
        stage.wishTapped = Food.DONUT;
        stage.tap(dad, CastleSite.SEAT + party.rules().place(dad.getUniqueId()));
        fetch(dad, Food.WAFFLES);
        stage.leave(dad);
        assertNull(party.hand(dad.getUniqueId()));
        for (int g : guests()) {
            serve(lilah, g);
        }
        cakeAndCheers(lilah);
    }

    @Test
    void aTableNobodyIsAtClearsItself() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        fetch(lilah, Food.TOAST);
        stage.walk(lilah, 40.5, 16, 80);
        stage.run((TeaParty.EMPTY_SECONDS - 5) * 20);
        assertEquals(Phase.SERVING, party.rules().phase(), "a while to look round");
        stage.run(200);
        assertEquals(Phase.BARE, party.rules().phase());
        assertEquals(0, stage.count(Body.class));
        assertNull(stage.hands.get(lilah.getUniqueId()), "what she carried is back on the sideboard");
        assertTrue(stage.sees(lilah).contains("castle_teapot"));
    }

    @Test
    void nobodyIsHungryBeforeTheTableIsLaid() {
        Player lilah = atTea("Lilah", true);
        stage.tap(lilah, CastleSite.FOOD + 1);
        assertNull(stage.hands.get(lilah.getUniqueId()));
        assertEquals(Phase.BARE, party.rules().phase());
        stage.heard.clear();
        stage.run(12);
        Spot table = FakeStage.SITE.spot("table");
        assertTrue(stage.heard.stream().anyMatch(h -> h.what().equals("block.note_block.chime") && h.at() != null
                && h.at().from(table) < 0.1), "the teapot says: here first");
    }

    /** She taps the pink stool, the cloth is there, so she taps it again, and again. */
    @Test
    void theWholeTableIsLaidFromOneStool() {
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            FakeStage s = new FakeStage(seat);
            TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
            Player p = s.join("Lilah", true);
            s.walk(p, 29, 16, 44.5);
            for (int i = 1; i <= TeaRules.LAYING; i++) {
                s.heard.clear();
                s.tap(p, CastleSite.SEAT + seat);
                assertEquals(i, t.rules().laid());
                assertFalse(s.heard.isEmpty());
            }
            assertEquals(Phase.SERVING, t.rules().phase());
        }
    }

    /** Whatever she taps at whatever moment, something is heard. */
    @Test
    void everyTapIsAnswered() {
        Player lilah = atTea("Lilah", true);
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            keys.add(CastleSite.FOOD + i);
        }
        for (int i = 0; i < 6; i++) {
            keys.add(CastleSite.SEAT + i);
        }
        List<Spot> table = new ArrayList<>(List.of(FakeStage.SITE.spot("table")));
        for (int i = 0; i < 6; i++) {
            table.add(plate(i));
        }
        java.util.Set<Phase> seen = java.util.EnumSet.noneOf(Phase.class);
        java.util.Random r = new java.util.Random(4);
        for (int i = 0; i < 1500; i++) {
            Phase phase = party.rules().phase();
            if (phase == Phase.OVER) {
                stage.run(200);
                continue;
            }
            seen.add(phase);
            stage.run(11);
            stage.heard.clear();
            String key;
            if (r.nextInt(3) == 0) {
                key = CastleSite.TABLE + "@" + r.nextInt(7);
                stage.taps.press(lilah, CastleSite.TABLE, table.get(key.charAt(key.length() - 1) - '0'), null, stage.now);
            } else {
                key = keys.get(r.nextInt(keys.size()));
                stage.taps.press(lilah, key, stage.where(lilah), null, stage.now);
            }
            assertFalse(stage.heard.isEmpty(), "silence at " + key + " while " + phase);
        }
        assertEquals(5, seen.size(), "every step was tried: " + seen);
    }

    @Test
    void dadBeginsButItIsHerFirstParty() {
        Player dad = atTea("Dad", true);
        stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.TEA, SkillLevel.HARD);
        Player lilah = atTea("Lilah", true);
        lay(dad);
        assertEquals(SkillLevel.EASY, party.rules().level());
        assertEquals(2, guests().size());
        stage.walk(dad, 40.5, 16, 60);
        assertEquals(SkillLevel.EASY, stage.kit.levels().level(lilah.getUniqueId(), CastleActivity.TEA));
    }

    /** On the turtle, which teaches it: an empty hand on a guest makes the food it wants hop over there. */
    @Test
    void anEmptyHandIsShownWhereTheFoodIs() {
        Player lilah = atTea("Lilah", true);
        lay(lilah);
        int g = guests().get(0);
        CastleSite.Cell there = FakeStage.SITE.foods().get(party.rules().wants(g).get(0).ordinal());
        stage.heard.clear();
        stage.tap(lilah, CastleSite.SEAT + g);
        stage.run(40);
        assertEquals(3, stage.heard.stream().filter(h -> h.what().equals("block.note_block.chime") && h.at() != null
                && Math.hypot(h.at().x() - there.x() - 0.5, h.at().z() - there.z() - 0.5) < 0.1).count());
        // the rabbit leaves that to her
        FakeStage s = new FakeStage();
        TeaParty t = s.add(new TeaParty(s.kit, () -> s.now));
        Player p = s.join("Lilah", true);
        s.kit.levels().choose(p.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        s.walk(p, 29, 16, 44.5);
        for (int i = 0; i < 5; i++) {
            s.tap(p, CastleSite.TABLE);
        }
        s.run(200);
        s.heard.clear();
        s.tap(p, CastleSite.SEAT + 2);
        s.run(40);
        assertTrue(s.heard.stream().noneMatch(h -> h.at() != null && h.at().x() < there.x() + 1.5), "nothing at the sideboard");
        assertEquals(3, t.rules().wants(2).size() + t.rules().wants(3).size() + t.rules().wants(0).size());
    }

    private long clouds(Player p, String what) {
        return stage.sees(p).stream().filter(what::equals).count();
    }

    @Test
    void dadsErrandShutsNoCloudInHerFace() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        lay(lilah, dad);
        stage.run(120);
        assertEquals(0, clouds(lilah, "castle_wish"));
        stage.tap(lilah, CastleSite.SEAT + guests().get(0));
        assertEquals(1, clouds(lilah, "castle_wish"));
        assertEquals(2, clouds(lilah, "castle_wish_shut"));
        assertEquals(0, clouds(dad, "castle_wish"));
        assertEquals(3, clouds(dad, "castle_wish_shut"), "each their own");
        stage.walk(dad, 17, 16, 44);
        stage.run(20);
        stage.tap(dad, CastleSite.FOOD + 1);
        assertEquals(1, clouds(lilah, "castle_wish"), "she is still looking");
        stage.walk(lilah, 17, 16, 42);
        stage.run(8);
        assertEquals(0, clouds(lilah, "castle_wish"), "her own errand is another thing");
    }

    @Test
    void whatIsInTheHandGoesBackToTheSideboard() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        lay(lilah, dad);
        fetch(dad, Food.DONUT);
        stage.tap(dad, CastleSite.FOOD + 0); // tapped twice is still only taken
        assertEquals(Food.DONUT.art(), stage.hands.get(dad.getUniqueId()));
        stage.run(60);
        stage.tap(dad, CastleSite.FOOD + 0);
        assertNull(stage.hands.get(dad.getUniqueId()), "later on it is put back");
        fetch(dad, Food.DONUT);
        int free = 0;
        while (!party.rules().free(free)) {
            free++;
        }
        assertTrue(stage.sees(dad).contains("castle_chair"));
        stage.wishTapped = Food.WAFFLES;
        stage.tap(dad, CastleSite.SEAT + free);
        assertEquals(List.of("wish"), stage.screens, "a chair is a chair, whatever he carries");
        assertNull(stage.hands.get(dad.getUniqueId()));
        assertEquals(dad.getUniqueId(), party.rules().guest(free));
        // she brings it, and then his old stool and every other free one can be sat on
        fetch(lilah, Food.WAFFLES);
        stage.tap(lilah, CastleSite.SEAT + free);
        int next = 0;
        while (!party.rules().free(next)) {
            next++;
        }
        stage.tap(dad, CastleSite.SEAT + next);
        assertEquals(2, stage.screens.size());
        assertTrue(party.rules().free(free));
        assertTrue(party.rules().maySit(dad.getUniqueId(), free), "no chair that can't be sat on");
    }

    /** No cloud over an empty cushion: each comes once its animal has landed, and stays. */
    @Test
    void theWishesComeWithTheGuests() {
        Player lilah = atTea("Lilah", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.NORMAL);
        for (int i = 0; i < 5; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        long last = 0;
        for (int i = 0; i < 90; i++) {
            long now = clouds(lilah, "castle_wish");
            assertTrue(now >= last, "none goes again");
            assertTrue(i > 15 || now == 0, "nobody has sat down yet");
            last = now;
            stage.run(1);
        }
        assertEquals(3, last);
    }

    @Test
    void twoFoodsAtOnceAreBothEaten() {
        Player lilah = atTea("Lilah", true);
        Player dad = atTea("Dad", true);
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TEA, SkillLevel.HARD);
        stage.kit.levels().choose(dad.getUniqueId(), CastleActivity.TEA, SkillLevel.HARD);
        lay(lilah, dad);
        int g = guests().get(0);
        List<Food> wants = List.copyOf(party.rules().wants(g));
        fetch(lilah, wants.get(0));
        fetch(dad, wants.get(1));
        stage.tap(lilah, CastleSite.SEAT + g);
        long treat = clouds(lilah, wants.get(0).art());
        long drink = clouds(lilah, wants.get(1).art());
        stage.tap(dad, CastleSite.SEAT + g);
        assertEquals(treat - 1, clouds(lilah, wants.get(0).art()), "the plate has the drink now");
        assertTrue(clouds(lilah, wants.get(1).art()) >= drink, "in the cloud a moment ago, on the plate now");
        stage.run(40);
        assertEquals(treat - 1, clouds(lilah, wants.get(0).art()));
        assertTrue(smallest(wants.get(1)) > 0.1 && smallest(wants.get(1)) < 0.5, "being eaten, by its own bites");
        stage.run(20);
        assertTrue(smallest(wants.get(1)) > 0.6, "and eaten up");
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
        for (int g : guests()) {
            serve(lilah, g);
        }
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
        for (int g : guests()) {
            serve(lilah, g);
        }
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
