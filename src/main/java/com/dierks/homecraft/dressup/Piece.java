package com.dierks.homecraft.dressup;

import org.bukkit.Material;

/**
 * One thing to wear from the Wardrobe: a crown, a dress, a pair of shoes or a pair of wings. A cosmetic: it gives
 * no armour and no advantage, is never an item to keep or trade, and is never lost. Pure data: the item worn is built by
 * {@link DressItems}, its pictures and textures by {@code pack.DressArt}.
 *
 * @param id      the catalog id: lowercase snake case, the name of its pack model ({@code hcm:<id>}) and of its files
 * @param kind    where it is worn
 * @param name    its short English name
 * @param price   its price in tokens as shipped (0: not sold)
 * @param goal    the picture goal that earns it, or {@code null}
 * @param starter whether everyone has it from the start
 * @param plain   the vanilla item a player without HCM's pack sees worn (dyed {@link #colour} when it is leather)
 * @param colour  its main colour (0xRRGGBB)
 * @param accent  its second colour (a sash, a gem, a wing's edge)
 */
public record Piece(String id, Kind kind, String name, int price, Goal goal, boolean starter, Material plain, int colour,
                    int accent) {

    /** Where a piece is worn. One piece of each kind at a time. Append new kinds at the end. */
    public enum Kind {
        /** On the head: a crown, a tiara, a hat. */
        HEAD("Crowns"),
        /** A dress: the chest and the legs together. */
        DRESS("Dresses"),
        /** On the feet. */
        SHOES("Shoes"),
        /** On the back (drawn with whatever is on the chest). */
        WINGS("Wings");

        private final String title;

        Kind(String title) {
            this.title = title;
        }

        /** The row's one word in the Wardrobe. */
        public String title() {
            return title;
        }
    }

    /** {@code hcm:<id>}: its picture's model (and, for a crown, the model worn on the head). */
    public String modelId() {
        return "hcm:" + id;
    }

    /** {@code hcm:<id>_shadow}: its picture as a dark silhouette (not owned yet). */
    public String shadowModelId() {
        return "hcm:" + id + "_shadow";
    }

    /** Whether it is sold for tokens as shipped. */
    public boolean sold() {
        return price > 0;
    }
}
