package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Wardrobe's catalog (the owner: "She is going into her princess phase ... She takes her little magic wand
 * everywhere!!"): six things for the head, six dresses, three pairs of shoes and two pairs of wings.
 *
 * <p><b>How each is got.</b> Everyone starts with the Gold Crown and the Pink Dress. Most of the rest are bought with
 * tokens in the Wardrobe (modest prices: a day or two of the kids' games each; {@code dressup.prices} changes them),
 * and five are earned by a small picture goal ({@link Goal}): the Flower Crown for picking flowers, the Meadow Dress for
 * feeding animals, the Glass Slippers for jumping, the Star Tiara for finding the mirror in the Clubhouse and the Rose
 * Tiara for finding the lost tiara in Rosebell Castle three times. An admin gives any of them with {@code /hcm wardrobe give}.
 *
 * <p>Pure: no server. <b>Append only</b>: an owned piece is a row named by its id, so an id is never renamed or reused.
 */
public final class DressCatalog {

    /** The first crown and the first dress: everyone's from the start. */
    public static final String STARTER_HEAD = "crown_gold";
    public static final String STARTER_DRESS = "dress_pink";

    /** The one that is lost and found in Rosebell Castle. */
    public static final String ROSE_TIARA = "tiara_rose";

    /** Every piece, in the order the Wardrobe shows them (by kind, then as listed). */
    public static final List<Piece> ALL = List.of(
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

    private DressCatalog() {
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
