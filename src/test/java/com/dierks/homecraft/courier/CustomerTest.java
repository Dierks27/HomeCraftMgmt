package com.dierks.homecraft.courier;

import com.dierks.homecraft.courier.BuildingTemplate.BiomeGroup;
import com.dierks.homecraft.people.CastlePeople;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerTest {

    /** Every country has somebody at the door, and nobody waits in two. */
    @Test
    void everyCountryHasItsOwn() {
        Set<String> seen = new HashSet<>();
        for (BiomeGroup group : BiomeGroup.values()) {
            Person who = People.get(Customer.id(group));
            assertNotNull(who, group.name());
            assertTrue(CastlePeople.CUSTOMERS.contains(who) && seen.add(who.id()), who.id());
        }
        assertEquals(CastlePeople.CUSTOMERS.size(), seen.size());
    }

    /** What is in their hand says who they are, with the pack and without: one thing for each. */
    @Test
    void everybodyHoldsTheirOwnTrade() {
        Set<Object> seen = new HashSet<>();
        for (BiomeGroup group : BiomeGroup.values()) {
            assertTrue(seen.add(Customer.plain(group).hand()), group.name());
            assertTrue(People.get(Customer.id(group)).body(), group.name() + ": a robe or a skirt, not two bare legs");
        }
    }
}
