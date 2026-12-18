package com.dierks.homecraft.food;

import com.dierks.homecraft.config.KitchenConfig.Kitchen;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Kitchen's treats (0.63): small, fun, harmless effects on about a third of the foods, 10-60 seconds, level I; never
 * nausea, blindness, poison, levitation or anything scary; never in an HCM game; switched off, shortened or left out by
 * config.
 */
class KitchenRulesTest {

    /** Effects no food may ever give. */
    private static final Set<String> SCARY = Set.of("nausea", "blindness", "poison", "levitation", "slowness",
            "weakness", "wither", "hunger", "darkness", "mining_fatigue", "instant_damage", "bad_omen", "unluck",
            "slow_falling", "invisibility", "infested", "oozing", "weaving", "wind_charged", "raid_omen", "trial_omen");

    @Test
    void theWhitelistIsHarmless() {
        for (String s : SCARY) {
            assertFalse(KitchenRules.SAFE_EFFECTS.contains(s), "never " + s);
        }
        assertEquals(10, KitchenRules.MIN_SECONDS);
        assertEquals(60, KitchenRules.MAX_SECONDS);
    }

    @Test
    void everyTreatIsSafeShortAndFitting() {
        int treats = 0;
        for (Dish d : FoodCatalog.ALL) {
            if (d.treat() == null) {
                continue;
            }
            treats++;
            assertTrue(d.edible(), d.id());
            assertTrue(KitchenRules.safe(d.treat()), "a safe treat: " + d.id() + " " + d.treat());
            assertTrue(KitchenRules.SAFE_EFFECTS.contains(d.treat().effect()), d.id());
            assertFalse(SCARY.contains(d.treat().effect()), d.id());
            assertTrue(d.treat().seconds() >= 10 && d.treat().seconds() <= 60, d.id());
        }
        int foods = FoodCatalog.foods().size();
        assertTrue(treats * 4 >= foods && treats * 2 <= foods, "about a third of the foods: " + treats + "/" + foods);
        // the fitting ones
        assertEquals("fire_resistance", FoodCatalog.get("taco").treat().effect(), "spicy");
        assertEquals("night_vision", FoodCatalog.get("carrot_cake").treat().effect(), "carrots");
        assertEquals("regeneration", FoodCatalog.get("hot_chocolate").treat().effect());
        assertTrue(FoodCatalog.get("hot_chocolate").treat().seconds() <= 15, "a brief Regeneration");
        assertEquals("speed", FoodCatalog.get("strawberry_smoothie").treat().effect());
        assertEquals("jump_boost", FoodCatalog.get("popcorn").treat().effect());
        assertEquals("water_breathing", FoodCatalog.get("sushi_roll").treat().effect());
        assertEquals("glowing", FoodCatalog.get("glow_cupcake").treat().effect(), "something glowy");
        assertFalse(KitchenRules.safe(new Dish.Treat("levitation", 20)));
        assertFalse(KitchenRules.safe(new Dish.Treat("speed", 5)), "too short to notice");
        assertFalse(KitchenRules.safe(new Dish.Treat("speed", 120)), "too long");
        assertFalse(KitchenRules.safe(null));
    }

    @Test
    void whenATreatIsGiven() {
        Dish taco = FoodCatalog.get("taco");
        Dish pizza = FoodCatalog.get("pizza");
        Kitchen on = Kitchen.DEFAULTS;
        assertEquals(30, KitchenRules.treatSeconds(on, taco, false));
        assertEquals(0, KitchenRules.treatSeconds(on, taco, true), "never in a game");
        assertEquals(0, KitchenRules.treatSeconds(on, pizza, false), "a pizza has none");
        assertEquals(0, KitchenRules.treatSeconds(new Kitchen(true, false, 0, Set.of()), taco, false), "treats off");
        assertEquals(0, KitchenRules.treatSeconds(new Kitchen(false, true, 0, Set.of()), taco, false), "Kitchen off");
        assertEquals(0, KitchenRules.treatSeconds(new Kitchen(true, true, 0, Set.of("taco")), taco, false),
                "the taco left out");
        assertEquals(12, KitchenRules.treatSeconds(new Kitchen(true, true, 12, Set.of()), taco, false),
                "every treat this long");
        assertEquals(0, KitchenRules.treatSeconds(on, null, false));
        assertEquals(0, KitchenRules.treatSeconds(null, taco, false));
        assertEquals(List.of(), List.copyOf(Kitchen.DEFAULTS.disabled()));
    }
}
