package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.FootballArt.Pose;

/** What a {@link Slot} of the picture looks like, however big it is and wherever it goes. Equal looks are the same picture. */
public sealed interface Look {

    /** A plain rectangle; the slot says its size. */
    record Plain(int rgb) implements Look {
    }

    /** One footballer in a moment of his way of moving. */
    record Man(Kit kit, Pose pose, int dir) implements Look {
    }

    /** Written words; {@code ground} is the colour behind them, 0xAARRGGBB, or 0 for none. */
    record Words(String text, int rgb, int ground, boolean bold) implements Look {
    }

    /**
     * Letters of our own font, tinted; {@code instead} is what is written for whoever has not got the font.
     *
     * @param over more letters written over the first ones in a colour of their own, or empty
     * @param wide how wide the letters are in letter points, for putting their middle in the middle
     */
    record Drawn(String letters, int rgb, String over, int overRgb, double wide, String instead, int insteadRgb) implements Look {
        Drawn(String letters, int rgb, double wide, String instead, int insteadRgb) {
            this(letters, rgb, "", 0, wide, instead, insteadRgb);
        }
    }
}
