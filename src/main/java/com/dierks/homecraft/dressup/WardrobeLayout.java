package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where everything stands on the Wardrobe's screen (six rows of nine), as plain numbers so a test can pin them: a row
 * for each kind of piece with what is on now at its left end, the unicorn under them, and the way out in the house's
 * place. Written for a four-year-old who can't read: every tile is a picture, and the same place always does the same
 * thing. There are two pages ({@link WardrobePage}) with the same rows; one picture at the bottom right turns from either
 * to the other.
 */
public final class WardrobeLayout {

    /** The screen's size. */
    public static final int SIZE = 54;
    /** The first slot of each kind's row: what is on now (tap it to take it off). */
    public static final int HEAD_ROW = 0;
    public static final int DRESS_ROW = 9;
    public static final int SHOES_ROW = 18;
    public static final int WINGS_ROW = 27;
    /** Take everything off (the hanger), at the top right. */
    public static final int OFF = 8;
    /** The unicorn, in the middle of the fifth row. */
    public static final int UNICORN = 40;
    /** The tokens you have (bottom left) and the way out (the house's place). */
    public static final int TOKENS = 45;
    public static final int EXIT = 49;
    /** The picture of the other page (bottom right, on both pages): one tap turns to it. */
    public static final int PAGE = 53;
    /** The most pieces a row holds, after what is on now (the first row one fewer: the hanger is at its end). */
    public static final int ROW = 8;
    /** How to make a mirror for your house (the bottom row, before the page's picture). */
    public static final int MAKE_MIRROR = 51;

    /** On the page that asks "buy it?": the piece, its price, yes and no. */
    public static final int ASK_PIECE = 13;
    public static final int ASK_PRICE = 31;
    public static final int ASK_YES = 29;
    public static final int ASK_NO = 33;
    /** On a goal's page: what to do (with how many are left), an arrow, and the piece it earns. */
    public static final int GOAL_DO = 20;
    public static final int GOAL_ARROW = 22;
    public static final int GOAL_PIECE = 24;
    /** On the mirror's recipe page: the crafting grid's first square, the arrow, the mirror, and what to do with it. */
    public static final int RECIPE_GRID = 1;
    public static final int RECIPE_ARROW = 14;
    public static final int RECIPE_MADE = 16;
    public static final int RECIPE_HOW = 39;

    private WardrobeLayout() {
    }

    /** The row's first slot for a kind. */
    public static int row(Kind kind) {
        return switch (kind) {
            case HEAD -> HEAD_ROW;
            case DRESS -> DRESS_ROW;
            case SHOES -> SHOES_ROW;
            case WINGS -> WINGS_ROW;
        };
    }

    /** Every piece's slot on a page: its kind's row, from the second column on, in catalog order. */
    public static Map<Piece, Integer> slots(WardrobePage page) {
        Map<Piece, Integer> out = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            List<Piece> pieces = DressCatalog.of(kind, page);
            int room = kind == Kind.HEAD ? ROW - 1 : ROW;
            if (pieces.size() > room) { // a piece never slides into the next row: it needs a page of its own
                throw new IllegalStateException(page + "'s row for " + kind + " holds " + room + " pieces, not "
                        + pieces.size());
            }
            for (int i = 0; i < pieces.size(); i++) {
                out.put(pieces.get(i), row(kind) + 1 + i);
            }
        }
        return out;
    }
}
