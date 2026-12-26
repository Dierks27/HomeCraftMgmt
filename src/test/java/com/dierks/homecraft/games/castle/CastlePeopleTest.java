package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressRules;
import com.dierks.homecraft.dressup.Outfit;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.people.CastlePeople;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The castle's guests wear with the pack what they wear without it, and nobody else has Pip's face. */
class CastlePeopleTest {

    private static List<Body> everybody() {
        List<Body> out = new ArrayList<>();
        RoyalBall.DANCERS.forEach(out::addAll);
        out.addAll(CastleScenery.WINDOW);
        return out;
    }

    @Test
    void theirClothesAreTheOnesTheyHaveOn() {
        for (Body b : everybody()) {
            Person who = People.get(b.who());
            assertNotNull(who, b.who());
            Map<EquipmentSlot, DressRules.Look> looks = DressRules.looks(Outfit.of(b.outfit()));
            assertEquals(looks.get(EquipmentSlot.CHEST).asset(), who.chest(), who.id());
            assertEquals(looks.get(EquipmentSlot.LEGS).asset(), who.legs(), who.id());
            assertEquals(looks.get(EquipmentSlot.FEET).asset(), who.feet(), who.id());
            assertTrue(who.head() && !who.body() && !who.hand(), who.id() + ": hair and a hat, nothing between two who dance");
            assertEquals(b.face().startsWith(Body.WIDE), !who.slim(), who.id() + ": as broad as without the pack");
        }
    }

    @Test
    void eightWhoDanceAreEightPeople() {
        Set<String> ids = new HashSet<>();
        List<Person> dancers = new ArrayList<>();
        for (List<Body> ball : RoyalBall.DANCERS) {
            assertEquals(4, ball.size());
            for (int i = 0; i < 4; i++) {
                Body b = ball.get(i);
                assertTrue(ids.add(b.who()), b.who());
                dancers.add(People.get(b.who()));
                assertEquals(i % 2 == 0, People.get(b.who()).slim(), b.who() + ": the ladies are the even ones");
            }
        }
        assertEquals(CastlePeople.DANCERS, dancers);
    }

    /** She greets him wherever she sees him: nobody else may have his face. */
    @Test
    void nobodyHereHasPipsFace() {
        for (Body b : everybody()) {
            assertFalse(b.face().contains("sunny"), b.who());
        }
    }
}
