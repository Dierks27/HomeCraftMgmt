package com.dierks.homecraft.people;

import java.util.List;
import java.util.stream.Stream;

/**
 * The castle's guests and the Clubhouse's Elf ({@link Person}; their art is {@code pack.DancersArt} and {@code pack.ElfArt}).
 *
 * <p><b>Eight who dance.</b> Two couples at a ball, other two at the next ({@code RoyalBall}): each has a face, hair and an
 * age of their own, and wears the Wardrobe's own clothes, with its crown or hat built into their hair. The same people show
 * the Wardrobe's clothes in the gallery's mirror ({@code CastleScenery}) while nobody stands before it: the ones whose id
 * begins with {@code window_}, the same faces in other clothes.
 */
public final class CastlePeople {

    /** Young, dark hair in a high round knot, a silver tiara. */
    public static final Person BLUE = lady("ball_blue", "dress_blue", "dress_blue", "shoes_glass");
    /** Her partner: sandy side whiskers, a moustache with curled ends, a top hat. */
    public static final Person MIDNIGHT = gentleman("ball_midnight", "suit_midnight", "suit_midnight", "shoes_spats");
    /** A great round cloud of dark curls with a gold crown in it. */
    public static final Person PINK = lady("ball_pink", "dress_pink", "dress_pink", "shoes_ruby");
    /** Hers: short twists that stand up, a neat beard. */
    public static final Person ROSE = gentleman("ball_rose", "suit_rose", "suit_rose", "shoes_patent");
    /** A grandmother: silver hair piled up like two buns of bread, round spectacles, flowers. */
    public static final Person YELLOW = lady("ball_yellow", "dress_yellow", "dress_yellow", "shoes_gold");
    /** The grandfather: a bald head, white tufts over his ears and a great white moustache. */
    public static final Person DINNER = gentleman("ball_dinner", "suit_dinner", "suit_dinner", "shoes_patent");
    /** Ginger braids tied up in two loops, freckles, a star on her brow. */
    public static final Person RAINBOW = lady("ball_rainbow", "dress_rainbow", "dress_rainbow", "shoes_ruby");
    /** Hers: straight black hair under a straw hat. */
    public static final Person STRAW = gentleman("ball_straw", "suit_rainbow", "suit_rainbow", "shoes_brogue");

    /** In the mirror: she of the looped braids, in the starry dress and the tall hat. */
    public static final Person WINDOW_PURPLE = lady("window_purple", "dress_purple__wings_fairy", "dress_purple", "shoes_glass");
    /** She of the dark curls, in the meadow dress, flowers in them. */
    public static final Person WINDOW_GREEN = lady("window_green", "dress_green__wings_butterfly", "dress_green", "shoes_glass");
    /** She of the high knot, in the sunshine dress. */
    public static final Person WINDOW_YELLOW = lady("window_yellow", "dress_yellow", "dress_yellow", "shoes_gold");
    /** The braids again, in the rainbow dress with a gold crown. */
    public static final Person WINDOW_RAINBOW = lady("window_rainbow", "dress_rainbow__wings_fairy", "dress_rainbow", "shoes_ruby");
    /** The grandfather in a tuxedo, a cape and a top hat. */
    public static final Person WINDOW_TUXEDO = gentleman("window_tuxedo", "suit_tuxedo__cape_opera", "suit_tuxedo", "shoes_patent");
    /** He of the neat beard, a prince. */
    public static final Person WINDOW_PRINCE = gentleman("window_prince", "suit_prince__cape_royal", "suit_prince", "shoes_riding");

    /** The Elf ({@code ClubElf}): pointed ears, big eyes, a green coat with bells, curled shoes. */
    public static final Person ELF = new Person("elf", true, true, true, false, "person_elf", null, "person_elf");

    /** Who waits at the door for a parcel ({@code courier.BuildingService}), by the kind of country; their clothes are on their skins and round them. */
    public static final List<Person> CUSTOMERS = List.of(customer("door_desert", false), customer("door_savanna", true),
            customer("door_taiga", false), customer("door_snowy", true), customer("door_plains", true));

    public static final List<Person> DANCERS = List.of(BLUE, MIDNIGHT, PINK, ROSE, YELLOW, DINNER, RAINBOW, STRAW);
    public static final List<Person> ALL = Stream.of(DANCERS, List.of(WINDOW_PURPLE, WINDOW_GREEN, WINDOW_YELLOW, WINDOW_RAINBOW,
            WINDOW_TUXEDO, WINDOW_PRINCE, ELF), CUSTOMERS).flatMap(List::stream).toList();

    private CastlePeople() {
    }

    /** They stand still, so a robe, a skirt or a quiver may ride on the body; their trade's own thing is in their hand. */
    private static Person customer(String id, boolean slim) {
        return new Person(id, slim, true, true, true, null, null, null);
    }

    private static Person lady(String id, String gown, String skirt, String shoes) {
        return new Person(id, true, true, false, false, gown, skirt, shoes);
    }

    private static Person gentleman(String id, String coat, String trousers, String shoes) {
        return new Person(id, false, true, false, false, coat, trousers, shoes);
    }
}
