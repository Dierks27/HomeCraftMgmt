package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornNeeds.Need;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The unicorn's doctor is needed now and then, never often, and never for anything bad. */
class UnicornNeedsTest {

    private static final int MINUTE = 20 * 60;

    @Test
    void hungryAfterAGoodRideAndAnOuchOnlyWhenSomethingHappened() {
        assertEquals(Need.HUNGRY, UnicornNeeds.need(UnicornNeeds.HUNGRY_AFTER, UnicornNeeds.BETWEEN, false));
        assertEquals(Need.OUCH, UnicornNeeds.need(6 * MINUTE, UnicornNeeds.BETWEEN, true));
        assertNull(UnicornNeeds.need(6 * MINUTE, UnicornNeeds.BETWEEN, false));
        assertNull(UnicornNeeds.need(MINUTE, UnicornNeeds.BETWEEN, true), "she has only just got on");
    }

    /** She rides the whole evening, six till ten, over fires and down from mountains. */
    @Test
    void aFewTimesAnEveningAtMost() {
        int ridden = 0;
        int last = 0;
        int times = 0;
        for (int now = 0; now < 240 * MINUTE; now += 20) {
            ridden += 20;
            if (UnicornNeeds.need(ridden, now - last, now % 600 == 0) != null) {
                times++;
                ridden = 0;
                last = now;
            }
        }
        assertTrue(times >= 2 && times <= 4, "times: " + times);
    }

    @Test
    void itIsNeverBadAndItPasses() {
        assertEquals(UnicornRules.HEALTH, UnicornNeeds.health(null));
        for (Need n : Need.values()) {
            assertEquals(14, UnicornNeeds.health(n), "seven hearts of ten, seen from the saddle as they are");
        }
        assertFalse(UnicornNeeds.passes(MINUTE));
        assertTrue(UnicornNeeds.passes(UnicornNeeds.BY_ITSELF) && UnicornNeeds.BY_ITSELF < UnicornNeeds.BETWEEN);
    }
}
