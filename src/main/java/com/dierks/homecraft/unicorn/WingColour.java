package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.WingArt;

import java.util.HashMap;
import java.util.Map;

/**
 * What colour a unicorn's wings are, pure: the soft pearl they are before any dye, one for each of the game's sixteen
 * dyes, and the Rainbow Dye's. The {@link #number} is what is written in the database, so it never changes.
 *
 * <p>Each dye has three shades of its own (at the shoulder, the feathers, their light tips), chosen by eye so that no two
 * wings are mistaken for each other; the rows between are mixed from them ({@link #shades}).
 */
public enum WingColour {

    /** White with a soft shimmer: how every unicorn's wings are at first, and again after a wash. */
    PEARL(0, 0xDDE6F5, 0xFFFFFF, 0xFFE3F1),
    WHITE(1, 0xB9C4D4, 0xF4F7FB, 0xFFFFFF),
    ORANGE(2, 0xB54708, 0xF67F1E, 0xFFC583),
    MAGENTA(3, 0x861C80, 0xD545C8, 0xFFA8F4),
    LIGHT_BLUE(4, 0x2C86CC, 0x62C2F7, 0xCDEFFF),
    YELLOW(5, 0xD98E10, 0xFFD633, 0xFFF5A8),
    LIME(6, 0x3E9A12, 0x86DC2E, 0xD9FA98),
    PINK(7, 0xE2558F, 0xFF97C3, 0xFFDDEC),
    GRAY(8, 0x33383D, 0x666D74, 0xA6AEB5),
    LIGHT_GRAY(9, 0x757C83, 0xAEB4B9, 0xDDE1E4),
    CYAN(10, 0x0A5F6B, 0x18A3AC, 0x7DE6E2),
    PURPLE(11, 0x4A1575, 0x8A35C6, 0xCF97F7),
    BLUE(12, 0x18227E, 0x344CD8, 0x8DA3FF),
    BROWN(13, 0x4A2A16, 0x8A5530, 0xC99B6B),
    GREEN(14, 0x1B4D1D, 0x3A8A2C, 0x8ACB6B),
    RED(15, 0x860F1B, 0xD92F31, 0xFF8D80),
    BLACK(16, 0x0C0C12, 0x292932, 0x6C6C82),
    /** Every row of feathers in a colour of the rainbow, slowly moving. */
    RAINBOW(17, 0xFF4B5C, 0x6BDB63, 0xA97BF2);

    /** Behind it as it walks, at every step: so many grains of dust this large, and glints that last so many ticks. */
    static final int GRAINS = 3;
    static final float GRAIN = 1.4f;
    static final int GLINTS = 2;
    static final int GLINT_TICKS = 52;
    /** At every so many-th step a white one too. */
    static final int WHITE_EVERY = 3;

    private static final int[] BOW = {0xFF4B5C, 0xFF9A3D, 0xFFDF4A, 0x6BDB63, 0x4FB2F7, 0xA97BF2};
    private static final int[] SHIMMER = {0xFFFFFF, 0xFFE3F1, 0xE0EEFF, 0xFFFFFF, 0xFFF6DC};
    private static final Map<Integer, WingColour> BY_NUMBER = new HashMap<>();

    static {
        for (WingColour c : values()) {
            BY_NUMBER.put(c.number, c);
        }
    }

    private final int number;
    private final int root;
    private final int main;
    private final int tip;

    WingColour(int number, int root, int main, int tip) {
        this.number = number;
        this.root = root;
        this.main = main;
        this.tip = tip;
    }

    /** What stands in the database for it. */
    public int number() {
        return number;
    }

    /** The colour {@code number} stands for; the first wings for one nobody knows. */
    public static WingColour of(long number) {
        return BY_NUMBER.getOrDefault((int) number, PEARL);
    }

    /** The colour a dye gives, by its material's name ({@code RED_DYE}), or null for anything that is no dye. */
    public static WingColour ofDye(String material) {
        if (material == null || !material.endsWith("_DYE")) {
            return null;
        }
        try {
            WingColour c = valueOf(material.substring(0, material.length() - 4));
            return c.dyed() ? c : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Whether it is one of the sixteen dyes' (they share one model and are told apart by {@link #shades}). */
    public boolean dyed() {
        return this != PEARL && this != RAINBOW;
    }

    /** The colours its model takes, from the shoulder to the tips ({@link WingArt#SHADES} of them). */
    public int[] shades() {
        return new int[]{root, mix(root, main, 0.45), mix(root, main, 0.8), main, tip};
    }

    /** The {@code at}-th of its sparkles, round and round: in the wings' own colours. */
    public int sparkle(int at) {
        return switch (this) {
            case PEARL -> SHIMMER[Math.floorMod(at, SHIMMER.length)];
            case RAINBOW -> BOW[Math.floorMod(at, BOW.length)];
            default -> Math.floorMod(at, 3) == 0 ? tip : main;
        };
    }

    /**
     * The dust of the {@code step}-th step behind it: mostly the feathers' colour, at times the tips', and at times the
     * shoulder's. The game draws dust darker than it is told, so dark wings have a lighter shade in the shoulder's place:
     * that one would look black on grass.
     */
    int grain(int step) {
        return !dyed() ? sparkle(step) : switch (Math.floorMod(step, 5)) {
            case 1 -> light(main) < 140 ? mix(main, tip, 0.5) : root;
            case 3 -> tip;
            default -> main;
        };
    }

    /** Its {@code at}-th glint, round and round. They shine by themselves, and nobody sees black shine: then it is the tips'. */
    int glint(int at) {
        return !dyed() ? sparkle(at) : Math.floorMod(at, 3) == 0 || light(main) < 64 ? tip : main;
    }

    private static double light(int rgb) {
        return 0.3 * (rgb >> 16 & 255) + 0.59 * (rgb >> 8 & 255) + 0.11 * (rgb & 255);
    }

    /** Its model's name in the pack, for the left or the right wing. */
    public String model(boolean left) {
        return (this == PEARL ? WingArt.PEARL : this == RAINBOW ? WingArt.RAINBOW : WingArt.DYED)
                + (left ? "_left" : "_right");
    }

    private static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out |= (int) Math.round((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return out;
    }
}
