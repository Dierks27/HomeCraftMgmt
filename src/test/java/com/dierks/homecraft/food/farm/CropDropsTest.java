package com.dierks.homecraft.food.farm;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, what a plant gives ({@link CropDrops}): its seed back before it is ripe; ripe and broken, produce and one or two
 * seeds (so a field grows); picked, produce only.
 */
class CropDropsTest {

    @Test
    void anUnripePlantGivesItsSeedBack() {
        Random r = new Random(1);
        for (Crop c : Crop.values()) {
            for (int s = 0; s < Crop.RIPE; s++) {
                assertEquals(new CropDrops.Drops(0, 1), CropDrops.broken(c, s, r), c + " at " + s);
                assertTrue(CropDrops.picked(c, s, r).empty(), "nothing to pick yet");
            }
        }
    }

    @Test
    void aRipePlantBrokenGivesProduceAndSeeds() {
        Random r = new Random(7);
        for (Crop c : Crop.values()) {
            Set<Integer> produce = new HashSet<>();
            Set<Integer> seeds = new HashSet<>();
            for (int i = 0; i < 400; i++) {
                CropDrops.Drops d = CropDrops.broken(c, Crop.RIPE, r);
                assertTrue(d.produce() >= c.produceMin() && d.produce() <= c.produceMax(), c + ": " + d);
                assertTrue(d.seeds() >= 1 && d.seeds() <= 2, c + ": " + d);
                produce.add(d.produce());
                seeds.add(d.seeds());
            }
            assertEquals(c.produceMax() - c.produceMin() + 1, produce.size(), c + ": every amount turns up");
            assertEquals(Set.of(1, 2), seeds, c + ": one or two seeds");
            assertTrue(c.produceMin() >= 1, c + " always gives something");
        }
    }

    @Test
    void pickingGivesProduceOnly() {
        Random r = new Random(3);
        for (Crop c : Crop.values()) {
            for (int i = 0; i < 200; i++) {
                CropDrops.Drops d = CropDrops.picked(c, Crop.RIPE, r);
                assertEquals(0, d.seeds(), c + ": no seeds from picking");
                assertTrue(d.produce() >= c.pickMin() && d.produce() <= c.pickMax() && d.produce() >= 1, c + ": " + d);
            }
        }
        assertEquals(2, Crop.STRAWBERRY.pickMin(), "a handful of strawberries, like sweet berries");
        assertEquals(3, Crop.STRAWBERRY.pickMax());
    }
}
