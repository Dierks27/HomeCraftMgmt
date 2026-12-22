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
        assertEquals(before, stage.standing.size(), "the room as it was");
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
        stage.tap(lilah, CastleSite.SEAT + 1);
        assertEquals(Phase.LAYING, party.rules().phase(), "a tap on a stool lays the table as well");
    }
}
