package com.dierks.homecraft.food;

import com.dierks.homecraft.config.KitchenConfig;

import java.util.Set;

/**
 * The Kitchen's rules (0.63), pure: which effects a food may give, how long, and when.
 */
public final class KitchenRules {

    /**
     * The only effects a food may give: short, harmless and fun. Never nausea, blindness, poison, levitation, slowness,
     * weakness, darkness, hunger, wither, bad luck or anything else a small child would find scary or unfair.
     */
    public static final Set<String> SAFE_EFFECTS = Set.of("speed", "jump_boost", "fire_resistance", "night_vision",
            "water_breathing", "regeneration", "glowing", "haste", "absorption", "dolphins_grace", "luck");

    /** A treat lasts at least this long, and at most this long. */
    public static final int MIN_SECONDS = 10;
    public static final int MAX_SECONDS = 60;

    private KitchenRules() {
    }

    /** Whether a treat is allowed at all: a safe effect, 10-60 s. */
    public static boolean safe(Dish.Treat t) {
        return t != null && SAFE_EFFECTS.contains(t.effect()) && t.seconds() >= MIN_SECONDS
                && t.seconds() <= MAX_SECONDS;
    }

    /**
     * How many seconds the treat of {@code dish} lasts under {@code k}, or 0 for none: the Kitchen or its effects switched
     * off, the dish left out, no treat, or a player in an HCM game (a race, a round, the Clubhouse: outside food is
     * refused there, and anything eaten anyway gives nothing).
     */
    public static int treatSeconds(KitchenConfig.Kitchen k, Dish dish, boolean inGame) {
        if (k == null || dish == null || !k.enabled() || !k.effects() || inGame || !safe(dish.treat())
                || k.disabled().contains(dish.id())) {
            return 0;
        }
        return k.effectSeconds() > 0 ? k.effectSeconds() : dish.treat().seconds();
    }
}
