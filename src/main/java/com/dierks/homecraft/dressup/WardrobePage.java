package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;

/**
 * The Wardrobe's two pages: the princess's (crowns, dresses, shoes, wings), which is the one everybody finds first, and
 * the gentleman's (hats, suits, shoes, capes). Everybody may wear everything from either. Its number is what
 * {@link DressDao} keeps of the page somebody used last, so the order never changes.
 */
public enum WardrobePage {
    PRINCESS,
    GENTLEMAN;

    /** The page with this number; anything unknown is the princess's. */
    public static WardrobePage of(long number) {
        return number == GENTLEMAN.ordinal() ? GENTLEMAN : PRINCESS;
    }

    /** The other page. */
    public WardrobePage other() {
        return this == PRINCESS ? GENTLEMAN : PRINCESS;
    }

    /** A row's one word on this page. */
    public String title(Kind kind) {
        if (this == PRINCESS) {
            return kind.title();
        }
        return switch (kind) {
            case HEAD -> "Hats";
            case DRESS -> "Suits";
            case SHOES -> "Shoes";
            case WINGS -> "Capes";
        };
    }
}
