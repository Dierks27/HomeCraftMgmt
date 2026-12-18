package com.dierks.homecraft.food;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One Kitchen recipe (0.63), pure: crafted (shapeless, any crafting grid it fits) or cooked (furnace, smoker, campfire).
 *
 * @param result   the dish it makes (a {@link FoodCatalog} id)
 * @param amount   how many
 * @param kind     crafted or cooked
 * @param stations where a cooked one cooks (empty for a crafted one)
 * @param parts    what goes in: for a cooked one, exactly one
 */
public record KitchenRecipe(String result, int amount, Kind kind, Set<Station> stations, List<Part> parts) {

    /** Crafted or cooked. Append at the end. */
    public enum Kind {
        CRAFT, COOK
    }

    /** Where a cooked recipe cooks, with vanilla food's cooking times. Append at the end. */
    public enum Station {
        FURNACE(200), SMOKER(100), CAMPFIRE(600);

        /** Ticks to cook one, as vanilla food takes. */
        public final int ticks;

        Station(int ticks) {
            this.ticks = ticks;
        }

        public String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * One thing that goes in: a Kitchen item or produce by its {@link FoodTag} id, or a plain vanilla item (one of
     * {@code plain}, with no food id on it).
     */
    public record Part(String food, List<Material> plain) {

        public static Part food(String id) {
            return new Part(id, List.of());
        }

        public static Part plain(Material... m) {
            return new Part(null, List.of(m));
        }

        /** Whether it is a tagged Kitchen item (or produce) rather than a plain vanilla one. */
        public boolean tagged() {
            return food != null;
        }

        /** Whether an item of {@code type} with food id {@code id} (null: none) is this part (pure). */
        public boolean takes(Material type, String id) {
            if (food != null) {
                return food.equals(id);
            }
            return id == null && plain.contains(type);
        }

        /** "tomato" or "APPLE|COD", for logs and tests. */
        @Override
        public String toString() {
            if (food != null) {
                return food;
            }
            List<String> names = new ArrayList<>();
            for (Material m : plain) {
                names.add(m.name());
            }
            return String.join("|", names);
        }
    }

    public KitchenRecipe {
        stations = stations.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(stations));
        parts = List.copyOf(parts);
    }

    /** The recipe's key at one station ({@code food_pizza_smoker}), or the crafted one's ({@code food_pizza}). */
    public String key(Station at) {
        return at == null ? "food_" + result : "food_" + result + "_" + at.word();
    }

    /** Every key this recipe registers under (a cooked one once per station). */
    public List<String> keys() {
        if (kind == Kind.CRAFT) {
            return List.of(key(null));
        }
        List<String> out = new ArrayList<>();
        for (Station s : Station.values()) {
            if (stations.contains(s)) {
                out.add(key(s));
            }
        }
        return out;
    }

    /** A cooked recipe's one input. */
    public Part input() {
        return parts.getFirst();
    }
}
