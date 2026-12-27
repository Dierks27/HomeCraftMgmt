package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.ArrayList;
import java.util.List;

/** What a {@link Slot} of the picture looks like, however big it is and wherever it goes. Equal looks are the same picture. */
public sealed interface Look {

    /** A plain rectangle; the slot says its size. */
    record Plain(int rgb) implements Look {
    }

    /** One footballer in a moment of his way of moving; {@code number} is what stands on his shirt, or empty. */
    record Man(Kit kit, Pose pose, int dir, String number) implements Look {

        /** What is written over each other, bottom to top, each in its own colour; it ends where the first one ends. */
        List<Part> parts() {
            int[] tint = {0xFFFFFF, kit.shirt(), kit.trousers(), kit.helmet(), kit.second()};
            List<Part> out = new ArrayList<>();
            for (int l = 0; l < FootballArt.LAYERS; l++) {
                String letter = String.valueOf(FootballArt.man(l, pose, dir));
                out.add(new Part(l == 0 ? letter : FootballArt.BACK + letter, tint[l], false));
            }
            String on = FootballArt.number(number, pose, dir, false);
            if (!on.isEmpty()) {
                out.add(new Part(FootballArt.number(number, pose, dir, true), kit.shirt(), true));
                out.add(new Part(on, kit.number(), true));
            }
            return out;
        }
    }

    /** @param before nearer to us than the others, whatever is written first */
    record Part(String letters, int rgb, boolean before) {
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
