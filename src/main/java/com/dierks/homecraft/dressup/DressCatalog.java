package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * The Wardrobe's catalog (the owner: "She is going into her princess phase ... She takes her little magic wand
 * everywhere!!"): seven things for the head, six dresses, three pairs of shoes and two pairs of wings; and, since her castle
 * has a rule that nobody comes in without dressing up, a second page for a gentleman ("Dad isn't going to wear a dress"):
 * six hats and funny faces, eight suits, four pairs of shoes and three capes. Anybody may wear anything of either.
 *
 * <p><b>How each is got.</b> Everyone starts with the Gold Crown and the Pink Dress. Most of the rest are bought with
 * tokens in the Wardrobe (modest prices: a day or two of the kids' games each; {@code dressup.prices} changes them),
 * and five are earned by a small picture goal ({@link Goal}): the Flower Crown for picking flowers, the Meadow Dress for
 * feeding animals, the Glass Slippers for jumping, the Star Tiara for finding the mirror in the Clubhouse and the Rose
 * Tiara for finding the lost tiara in Rosebell Castle three times. The gentleman's page works the same way: the Black Tuxedo
 * and the Patent Shoes are everyone's, the Top Hat is for a tea party, the Starlight Suit for three balls and the Straw Hat
 * for ten fish. An admin gives any of them with {@code /hcm wardrobe give}.
 *
 * <p><b>Names.</b> A gentleman's ids never begin with {@code dress_}: CraftBridge Client looks for a real skirt on whatever
 * does.
 *
 * <p>Pure: no server. <b>Append only</b>: an owned piece is a row named by its id, so an id is never renamed or reused.
 */
public final class DressCatalog {

    /** The first crown and the first dress: everyone's from the start. */
    public static final String STARTER_HEAD = "crown_gold";
    public static final String STARTER_DRESS = "dress_pink";

    /** The first suit and its shoes: everyone's from the start too. */
    public static final String STARTER_SUIT = "suit_tuxedo";
    public static final String STARTER_SHOES = "shoes_patent";

    /** The one that is lost and found in Rosebell Castle. */
    public static final String ROSE_TIARA = "tiara_rose";

    /** The princess's page, in the order it shows them (by kind, then as listed). */
    public static final List<Piece> PRINCESS = List.of(
            // ---- the head ----
            new Piece(STARTER_HEAD, Kind.HEAD, "Gold Crown", 0, null, true, Material.GOLDEN_HELMET, 0xF5C431, 0xE5233A),
            new Piece("tiara_silver", Kind.HEAD, "Silver Tiara", 30, null, false, Material.CHAINMAIL_HELMET, 0xD9E1EA,
                    0xFF7FC0),
            new Piece("crown_flower", Kind.HEAD, "Flower Crown", 0, Goal.FLOWERS, false, Material.LEATHER_HELMET,
                    0x58A42E, 0xFF8FB8),
            new Piece("tiara_star", Kind.HEAD, "Star Tiara", 0, Goal.MIRROR, false, Material.LEATHER_HELMET, 0x7FB4F5,
                    0xF5C431),
            new Piece("hat_princess", Kind.HEAD, "Princess Hat", 50, null, false, Material.LEATHER_HELMET, 0xFF8FC8,
                    0xF5C431),
            new Piece(ROSE_TIARA, Kind.HEAD, "Rose Tiara", 0, Goal.TIARA, false, Material.GOLDEN_HELMET, 0xF7B0A0,
                    0xF2447F),
            new Piece("bow_pink", Kind.HEAD, "Big Pink Bow", 30, null, false, Material.LEATHER_HELMET, 0xFF8FC4, 0xFFF6E6),
            // ---- dresses ----
            new Piece(STARTER_DRESS, Kind.DRESS, "Pink Dress", 0, null, true, Material.LEATHER_CHESTPLATE, 0xFF8FC8,
                    0xFFFFFF),
            new Piece("dress_purple", Kind.DRESS, "Starry Dress", 40, null, false, Material.LEATHER_CHESTPLATE,
                    0x9B6BD6, 0xF5C431),
            new Piece("dress_blue", Kind.DRESS, "Snow Dress", 40, null, false, Material.LEATHER_CHESTPLATE, 0x7CC4F2,
                    0xFFFFFF),
            new Piece("dress_yellow", Kind.DRESS, "Sunshine Dress", 40, null, false, Material.LEATHER_CHESTPLATE,
                    0xFFD84A, 0xFF9A3C),
            new Piece("dress_green", Kind.DRESS, "Meadow Dress", 0, Goal.ANIMALS, false, Material.LEATHER_CHESTPLATE,
                    0x6CCB6A, 0xFF8FB8),
            new Piece("dress_rainbow", Kind.DRESS, "Rainbow Dress", 80, null, false, Material.LEATHER_CHESTPLATE,
                    0xFFFFFF, 0xFF5FA8),
            // ---- shoes ----
            new Piece("shoes_ruby", Kind.SHOES, "Ruby Shoes", 20, null, false, Material.LEATHER_BOOTS, 0xE5233A,
                    0xFFFFFF),
            new Piece("shoes_glass", Kind.SHOES, "Glass Slippers", 0, Goal.JUMPS, false, Material.LEATHER_BOOTS,
                    0xBFE9FF, 0xFFFFFF),
            new Piece("shoes_gold", Kind.SHOES, "Golden Shoes", 20, null, false, Material.LEATHER_BOOTS, 0xF5C431,
                    0xFFF2B0),
            // ---- wings ----
            new Piece("wings_fairy", Kind.WINGS, "Fairy Wings", 60, null, false, Material.LEATHER_CHESTPLATE,
                    0xFFC4E6, 0xFFFFFF),
            new Piece("wings_butterfly", Kind.WINGS, "Butterfly Wings", 60, null, false, Material.LEATHER_CHESTPLATE,
                    0xFF9A3C, 0x3A2A5C));

    /** The gentleman's page. A suit's second colour is its trousers'. */
    public static final List<Piece> GENTLEMAN = List.of(
            // ---- the head ----
            new Piece("hat_top", Kind.HEAD, "Top Hat", 0, Goal.TEAS, false, Material.LEATHER_HELMET, 0x1D1E28, 0x9E1B32),
            new Piece("crown_king", Kind.HEAD, "King's Crown", 50, null, false, Material.GOLDEN_HELMET, 0xF5C431,
                    0xA3162E),
            new Piece("hat_bowler", Kind.HEAD, "Bowler Hat", 30, null, false, Material.LEATHER_HELMET, 0x4A342A,
                    0xD0213A),
            new Piece("hat_straw", Kind.HEAD, "Straw Hat", 0, Goal.FISH, false, Material.LEATHER_HELMET, 0xEBCB7C,
                    0x5FB8F5),
            new Piece("monocle_gold", Kind.HEAD, "Gold Monocle", 20, null, false, Material.GOLDEN_HELMET, 0xF5C431,
                    0xBFE9FF),
            new Piece("moustache_curly", Kind.HEAD, "Curly Moustache", 10, null, false, Material.LEATHER_HELMET, 0x4A2C17,
                    0x6E4526),
            // ---- suits ----
            new Piece(STARTER_SUIT, Kind.DRESS, "Black Tuxedo", 0, null, true, Material.LEATHER_CHESTPLATE, 0x1C1D26,
                    0x17181F),
            new Piece("suit_dinner", Kind.DRESS, "White Dinner Jacket", 40, null, false, Material.LEATHER_CHESTPLATE,
                    0xE9E1CE, 0x17181F),
            new Piece("suit_midnight", Kind.DRESS, "Midnight Tails", 40, null, false, Material.LEATHER_CHESTPLATE,
                    0x1E2C5E, 0x182247),
            new Piece("suit_prince", Kind.DRESS, "Prince's Coat", 80, null, false, Material.LEATHER_CHESTPLATE, 0x2A56C6,
                    0xF3F1EA),
            new Piece("suit_velvet", Kind.DRESS, "Red Velvet Jacket", 40, null, false, Material.LEATHER_CHESTPLATE,
                    0x9E1B32, 0x17181F),
            new Piece("suit_rose", Kind.DRESS, "Rose Suit", 40, null, false, Material.LEATHER_CHESTPLATE, 0xB4BACA,
                    0x4B5060),
            new Piece("suit_rainbow", Kind.DRESS, "Rainbow Waistcoat", 60, null, false, Material.LEATHER_CHESTPLATE,
                    0x5FB8F5, 0x24305E),
            new Piece("suit_starlight", Kind.DRESS, "Starlight Suit", 0, Goal.DANCES, false, Material.LEATHER_CHESTPLATE,
                    0x4B2A7A, 0x2A1650),
            // ---- shoes ----
            new Piece(STARTER_SHOES, Kind.SHOES, "Patent Shoes", 0, null, true, Material.LEATHER_BOOTS, 0x15151C,
                    0xFFFFFF),
            new Piece("shoes_spats", Kind.SHOES, "Spats", 20, null, false, Material.LEATHER_BOOTS, 0xF4F1EA, 0x15151C),
            new Piece("shoes_riding", Kind.SHOES, "Riding Boots", 20, null, false, Material.LEATHER_BOOTS, 0x1C1A20,
                    0xF5C431),
            new Piece("shoes_brogue", Kind.SHOES, "Brown Brogues", 20, null, false, Material.LEATHER_BOOTS, 0x8A4B22,
                    0xC98A52),
            // ---- capes (on the back, in the place of wings) ----
            new Piece("cape_opera", Kind.WINGS, "Opera Cape", 60, null, false, Material.LEATHER_CHESTPLATE, 0x15161E,
                    0xC4182F),
            new Piece("cape_royal", Kind.WINGS, "King's Cloak", 60, null, false, Material.LEATHER_CHESTPLATE, 0xB01E38,
                    0xFBF7EE),
            new Piece("cape_starlight", Kind.WINGS, "Starry Cape", 60, null, false, Material.LEATHER_CHESTPLATE, 0x2B2466,
                    0xF5C431));

    /** Every piece: the princess's, then the gentleman's. */
    public static final List<Piece> ALL = Stream.concat(PRINCESS.stream(), GENTLEMAN.stream()).toList();

    private DressCatalog() {
    }

    /** The Wardrobe's page a piece is on. */
    public static WardrobePage page(Piece piece) {
        return GENTLEMAN.contains(piece) ? WardrobePage.GENTLEMAN : WardrobePage.PRINCESS;
    }

    /** Whether a piece is a gentleman's suit: worn like a dress, with trousers in place of a skirt. */
    public static boolean suit(Piece piece) {
        return piece != null && piece.kind() == Kind.DRESS && page(piece) == WardrobePage.GENTLEMAN;
    }

    /** Whether a piece is a cape: worn like a pair of wings. */
    public static boolean cape(Piece piece) {
        return piece != null && piece.kind() == Kind.WINGS && page(piece) == WardrobePage.GENTLEMAN;
    }

    /** The piece with this id (any case), or {@code null}. */
    public static Piece get(String id) {
        if (id == null) {
            return null;
        }
        String n = id.trim().toLowerCase(Locale.ROOT);
        for (Piece p : ALL) {
            if (p.id().equals(n)) {
                return p;
            }
        }
        return null;
    }

    /** Every id, in catalog order. */
    public static List<String> ids() {
        List<String> out = new ArrayList<>(ALL.size());
        for (Piece p : ALL) {
            out.add(p.id());
        }
        return out;
    }

    /** The pieces of one kind on one page, in catalog order. */
    public static List<Piece> of(Kind kind, WardrobePage page) {
        List<Piece> out = new ArrayList<>();
        for (Piece p : page == WardrobePage.GENTLEMAN ? GENTLEMAN : PRINCESS) {
            if (p.kind() == kind) {
                out.add(p);
            }
        }
        return out;
    }

    /** The pieces of one kind, in catalog order. */
    public static List<Piece> of(Kind kind) {
        List<Piece> out = new ArrayList<>();
        for (Piece p : ALL) {
            if (p.kind() == kind) {
                out.add(p);
            }
        }
        return out;
    }

    /** The piece a goal earns, or {@code null}. */
    public static Piece earnedBy(Goal goal) {
        for (Piece p : ALL) {
            if (p.goal() == goal) {
                return p;
            }
        }
        return null;
    }
}
