package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.food.FoodTag;
import org.bukkit.Material;

import java.util.List;
import java.util.Locale;

/**
 * 0.63.0, the Kitchen's six crops ({@link FoodTag#PRODUCE}, in its order): what each is called, the vanilla items its
 * produce and seeds are made from, how it grows and what it gives.
 *
 * <p><b>The bases</b> (the vanilla item underneath: what a player without HCM's pack sees; with the pack the Kitchen
 * paints the icons). The owner, of JEI: "since we use a honey jar for the jam, all the recipes that show the honey jar
 * also show you can use the jam"; a tomato that was a beetroot showed under beetroot soup and red dye the same way,
 * the corn, the rice and the chili (dyes) under every dye recipe, and all six seeds in the composter. So each base is
 * an item vanilla does nothing with ({@code com.dierks.homecraft.food.Bases}; {@code VanillaUsesTest} holds every one
 * to that against the real 26.2 server's list): the produce six music discs, the seed packets six banner patterns (a
 * sheet of paper each), all with what they do by themselves taken off (they play nothing and print nothing), one
 * each, so no two look the same even without the pack. None is an item the market trades by type or a Kitchen recipe
 * takes plain. {@link FarmListener} still keeps the vanilla side of an item made on an older base away (a beetroot
 * tomato, a dye corn, a wheat seeds lettuce) until the Kitchen's look-over has made it the item of the day.
 *
 * <p><b>Eating raw.</b> Tomatoes, lettuce, corn and strawberries can be eaten raw, lightly, like vanilla's raw veg; rice
 * and chili peppers can't (the Kitchen cooks them).
 *
 * <p><b>Picking.</b> Right-clicking a ripe plant picks it: tomatoes, strawberries and chili peppers go back to flowering
 * and ripen again (a bush you keep picking); lettuce, corn and rice are cut and planted again from the start for you, so
 * a small farmer never has to replant.
 */
public enum Crop {

    TOMATO("tomato", "Tomato", "&c", Material.MUSIC_DISC_CHIRP, Material.MOJANG_BANNER_PATTERN, 2, 1.2f, false, 1.0,
            Look.TOMATO, 2, 2, 3, 1, 2),
    LETTUCE("lettuce", "Lettuce", "&a", Material.MUSIC_DISC_FAR, Material.CREEPER_BANNER_PATTERN, 1, 0.6f, false,
            0.8, Look.LETTUCE, 0, 1, 1, 1, 1),
    CORN("corn", "Corn", "&e", Material.MUSIC_DISC_CREATOR, Material.GLOBE_BANNER_PATTERN, 2, 1.2f, false, 1.2,
            Look.CORN, 0, 1, 2, 1, 2),
    RICE("rice", "Rice", "&f", Material.MUSIC_DISC_STRAD, Material.SKULL_BANNER_PATTERN, 0, 0f, true, 1.1,
            Look.RICE, 0, 2, 3, 1, 2),
    STRAWBERRY("strawberry", "Strawberry", "&c", Material.MUSIC_DISC_MELLOHI, Material.PIGLIN_BANNER_PATTERN, 2, 0.4f,
            false, 0.9, Look.STRAWBERRY, 2, 2, 3, 2, 3),
    CHILI_PEPPER("chili_pepper", "Chili Pepper", "&4", Material.MUSIC_DISC_LAVA_CHICKEN, Material.FLOW_BANNER_PATTERN,
            0, 0f, false, 1.0, Look.CHILI, 2, 1, 3, 1, 2);

    /** The stages: a sprout, leafy, flowering, ripe. */
    public static final int STAGES = 4;
    /** The ripe stage. */
    public static final int RIPE = STAGES - 1;
    /** The stage a picked plant that keeps growing goes back to (flowering). */
    public static final int FLOWERING = 2;

    private final String id;
    private final String name;
    private final String colour;
    private final Material produceBase;
    private final Material seedsBase;
    private final int nutrition;
    private final float saturation;
    private final boolean wantsWater;
    private final double growFactor;
    private final Look look;
    private final int pickBackTo;
    private final int produceMin;
    private final int produceMax;
    private final int pickMin;
    private final int pickMax;

    Crop(String id, String name, String colour, Material produceBase, Material seedsBase, int nutrition,
         float saturation, boolean wantsWater, double growFactor, Look look, int pickBackTo, int produceMin,
         int produceMax, int pickMin, int pickMax) {
        this.id = id;
        this.name = name;
        this.colour = colour;
        this.produceBase = produceBase;
        this.seedsBase = seedsBase;
        this.nutrition = nutrition;
        this.saturation = saturation;
        this.wantsWater = wantsWater;
        this.growFactor = growFactor;
        this.look = look;
        this.pickBackTo = pickBackTo;
        this.produceMin = produceMin;
        this.produceMax = produceMax;
        this.pickMin = pickMin;
        this.pickMax = pickMax;
    }

    /** The produce's food id ({@code tomato}), as in {@link FoodTag#PRODUCE}. */
    public String id() {
        return id;
    }

    /** The seeds' food id ({@code tomato_seeds}). */
    public String seedsId() {
        return FoodTag.seedsOf(id);
    }

    /** The produce's name ({@code Tomato}). */
    public String displayName() {
        return name;
    }

    /** The seeds' name ({@code Tomato Seeds}). */
    public String seedsName() {
        return name + " Seeds";
    }

    /** The colour code the produce's name is written in. */
    public String colour() {
        return colour;
    }

    /** The vanilla item the produce is made from. */
    public Material produceBase() {
        return produceBase;
    }

    /** The vanilla item the seeds are made from. */
    public Material seedsBase() {
        return seedsBase;
    }

    /** Whether the raw produce can be eaten. */
    public boolean edibleRaw() {
        return nutrition > 0;
    }

    /** Hunger points eating one raw gives (0: not eaten raw). */
    public int nutrition() {
        return nutrition;
    }

    /** Saturation eating one raw gives. */
    public float saturation() {
        return saturation;
    }

    /** Whether it is only planted with water near (rice). */
    public boolean wantsWater() {
        return wantsWater;
    }

    /** How much longer (over 1) or shorter (under 1) than {@code grow_minutes} it takes to ripen. */
    public double growFactor() {
        return growFactor;
    }

    /** How it looks to a player without the pack. */
    public Look look() {
        return look;
    }

    /** Whether picking leaves the plant to ripen again (tomato, strawberry, chili) rather than starting over. */
    public boolean regrows() {
        return pickBackTo > 0;
    }

    /** The stage a plant goes back to when it is picked. */
    public int pickBackTo() {
        return pickBackTo;
    }

    /** The produce a ripe plant broken gives, at least and at most. */
    public int produceMin() {
        return produceMin;
    }

    public int produceMax() {
        return produceMax;
    }

    /** The produce picking a ripe plant gives, at least and at most. */
    public int pickMin() {
        return pickMin;
    }

    public int pickMax() {
        return pickMax;
    }

    /** The crop of a produce id ({@code tomato}) or a seeds id ({@code tomato_seeds}), or null. */
    public static Crop of(String id) {
        if (id == null) {
            return null;
        }
        String s = id.toLowerCase(Locale.ROOT);
        for (Crop c : values()) {
            if (c.id.equals(s) || c.seedsId().equals(s)) {
                return c;
            }
        }
        return null;
    }

    /** The crop whose produce id is exactly {@code id}, or null. */
    public static Crop byProduce(String id) {
        for (Crop c : values()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return null;
    }

    /** The crop whose seeds id is exactly {@code id}, or null. */
    public static Crop bySeeds(String id) {
        for (Crop c : values()) {
            if (c.seedsId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    /** Every produce id, in order. */
    public static List<String> ids() {
        return java.util.Arrays.stream(values()).map(Crop::id).toList();
    }

    /**
     * How a plant looks to a player without the pack: a vanilla crop block per stage (a block display), stretched
     * upright by {@code height} (corn grows tall) and narrowed by {@code width}, and on the ripe plant its produce's base
     * item floating in it ({@code fruit}, or none where the block shows its own fruit). With the pack the plant is
     * {@code hcm:crop_<id>_<stage>} ({@code com.dierks.homecraft.pack.CropArt}), stretched the same.
     *
     * @param blocks one block per stage, as {@code Bukkit.createBlockData} reads it
     * @param height the upright stretch per stage (1 = a block)
     * @param width  how wide per stage (1 = a block)
     * @param fruit  the item floating in the ripe plant, or null
     */
    public record Look(List<String> blocks, List<Double> height, List<Double> width, Material fruit) {

        static final Look TOMATO = new Look(List.of("minecraft:beetroots[age=0]", "minecraft:beetroots[age=1]",
                "minecraft:beetroots[age=2]", "minecraft:beetroots[age=2]"), List.of(1.0, 1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0, 1.0),
                Material.APPLE);
        static final Look LETTUCE = new Look(List.of("minecraft:carrots[age=0]", "minecraft:carrots[age=2]",
                "minecraft:carrots[age=4]", "minecraft:azalea_leaves[persistent=true]"), List.of(1.0, 1.0, 1.0, 0.55),
                List.of(1.0, 1.0, 1.0, 0.55), null);
        static final Look CORN = new Look(List.of("minecraft:wheat[age=1]", "minecraft:wheat[age=3]",
                "minecraft:wheat[age=5]", "minecraft:wheat[age=6]"), List.of(1.0, 1.0, 1.35, 1.5), List.of(1.0, 1.0, 1.0, 1.0),
                Material.GOLDEN_CARROT);
        static final Look RICE = new Look(List.of("minecraft:wheat[age=0]", "minecraft:wheat[age=2]",
                "minecraft:wheat[age=4]", "minecraft:wheat[age=7]"), List.of(1.0, 1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0, 1.0), null);
        static final Look STRAWBERRY = new Look(List.of("minecraft:sweet_berry_bush[age=0]",
                "minecraft:sweet_berry_bush[age=1]", "minecraft:sweet_berry_bush[age=2]",
                "minecraft:sweet_berry_bush[age=3]"), List.of(0.8, 0.8, 0.8, 0.8), List.of(0.8, 0.8, 0.8, 0.8), null);
        static final Look CHILI = new Look(List.of("minecraft:potatoes[age=1]", "minecraft:potatoes[age=3]",
                "minecraft:potatoes[age=5]", "minecraft:potatoes[age=5]"), List.of(1.0, 1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0, 1.0),
                Material.BEETROOT);

        /** The block standing for {@code stage}. */
        public String block(int stage) {
            return blocks.get(clamp(stage));
        }

        /** The upright stretch of {@code stage}. */
        public double height(int stage) {
            return height.get(clamp(stage));
        }

        /** How wide {@code stage} is. */
        public double width(int stage) {
            return width.get(clamp(stage));
        }

        /** The fruit item shown at {@code stage}, or null (only the ripe plant shows one). */
        public Material fruitAt(int stage) {
            return stage >= RIPE ? fruit : null;
        }

        private static int clamp(int stage) {
            return Math.max(0, Math.min(RIPE, stage));
        }
    }
}
