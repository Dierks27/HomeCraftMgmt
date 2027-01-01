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

    /**
     * One footballer in a moment of his way of moving.
     *
     * @param dir    the way his body looks, {@code head} how his head is turned against it ({@link FootballArt#footballer})
     * @param number what stands on his shirt, or empty
     * @param shade  the colour of his shadow on the grass
     */
    record Man(Kit kit, Pose pose, int dir, int head, String number, int shade) implements Look {

        /** What is written over each other, bottom to top, each in its own colour. */
        List<Part> parts() {
            List<Part> out = new ArrayList<>();
            for (FootballArt.Stroke s : FootballArt.footballer(pose, dir, head, number)) {
                out.add(new Part(s.letters(), colour(s.ink(), kit, shade), s.before()));
            }
            return out;
        }
    }

    /** Ten yards of the bench with its men; {@code strokes} are written one after the other, each ends where it began. */
    record Bench(Kit kit, List<FootballArt.Stroke> strokes) implements Look {

        List<Part> parts() {
            return strokes.stream().map(s -> new Part(s.letters(), colour(s.ink(), kit, 0), false)).toList();
        }
    }

    /** A team's helmet on the score strip, each coat in its colour ({@link FootballArt#emblem}); {@code left}: looking left. */
    record Emblem(int rim, int shell, int stripe, int bars, boolean left) implements Look {

        List<Part> parts() {
            List<Part> out = new ArrayList<>();
            for (FootballArt.Coat coat : FootballArt.Coat.values()) {
                int rgb = switch (coat) {
                    case RIM -> rim;
                    case SHELL -> shell;
                    case STRIPE -> stripe;
                    case BARS -> bars;
                };
                out.add(new Part((out.isEmpty() ? "" : String.valueOf(FootballArt.EMBLEM_BACK)) + FootballArt.emblem(coat, left), rgb, false));
            }
            return out;
        }
    }

    private static int colour(FootballArt.Ink ink, Kit kit, int shade) {
        return switch (ink) {
            case SHADOW -> shade;
            case FIXED -> 0xFFFFFF;
            case SHIRT -> kit.shirt();
            case NUMBER -> kit.number();
            case TROUSERS -> kit.trousers();
            case TRIM -> kit.second();
            case HELMET -> kit.helmet();
        };
    }

    /** @param before nearer to us than the others, whatever is written first */
    record Part(String letters, int rgb, boolean before) {
    }

    /** Dark glass over the picture for words to be read on; the slot says its size, as for a plain one. */
    enum Glass implements Look {
        DARK
    }

    /** Written words; {@code ground} is the colour behind them, 0xAARRGGBB, or 0 for none; {@code shadow}: to be read on anything. */
    record Words(String text, int rgb, int ground, boolean shadow) implements Look {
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
