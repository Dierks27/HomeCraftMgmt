package com.dierks.homecraft.food;

import com.dierks.homecraft.config.KitchenConfig;

import java.util.List;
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

    /**
     * 0.64.0, whether the Kitchen's recipes carry the foods' pack pictures (pure): {@code kitchen.book_pictures} on, the
     * Kitchen on and HCM's models in the pack. Without the pack no client could draw them, so the recipes stay plain.
     */
    public static boolean bookPictures(KitchenConfig.Kitchen k, boolean packActive) {
        return k != null && k.enabled() && k.bookPictures() && packActive;
    }

    /**
     * 0.64.0, the model a recipe's result carries (pure): {@code hcm:<id>} with the book's pictures on, else none. It is
     * exactly what a pack player's own copy of the food carries ({@link KitchenItems#modelFor}), so the two are the same
     * item.
     */
    public static String resultModel(KitchenRecipe recipe, boolean pictured) {
        return recipe == null ? null : KitchenItems.modelFor(recipe.result(), pictured);
    }

    /**
     * 0.64.0, the looks a part is registered with as an exact choice (pure), in the order the recipe book shows them:
     * drawn ({@code true}) first, then plain, for a Kitchen item or produce while the recipes carry pictures. Empty for
     * a plain vanilla part, and for every part without the pictures: registered by its materials, as before.
     */
    public static List<Boolean> looks(KitchenRecipe.Part part, boolean pictured) {
        return pictured && part != null && part.tagged() ? List.of(true, false) : List.of();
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
