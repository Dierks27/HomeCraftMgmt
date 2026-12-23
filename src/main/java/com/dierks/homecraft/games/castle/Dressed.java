package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;

import java.util.Collection;

/**
 * How somebody has come to the castle, by the pieces of the Wardrobe they have on (the lady of the castle, who is four:
 * "You HAVE to put on a dress, or you can not come to the castle!"). A crown or shoes alone are not dressed up yet.
 */
enum Dressed {
    /** In their everyday clothes, or nothing but a crown, shoes or wings. */
    PLAIN,
    /** In a dress. */
    GOWN,
    /** In a gentleman's suit. */
    SUIT;

    /** What these pieces make of somebody. */
    static Dressed of(Collection<String> outfit) {
        for (String id : outfit) {
            Piece piece = DressCatalog.get(id);
            if (piece != null && piece.kind() == Kind.DRESS) {
                return DressCatalog.suit(piece) ? SUIT : GOWN;
            }
        }
        return PLAIN;
    }
}
