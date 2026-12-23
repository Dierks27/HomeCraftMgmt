package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.Tune.Voice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The evening's own music, written out as notes: a tune over a left hand, played from beginning to end. All of it is old
 * enough to belong to everybody:
 *
 * <ul>
 *   <li>{@link #TWINKLE}: "Ah! vous dirai-je, maman", a French song of the 1700s that children sing about a star, for the
 *       music box;</li>
 *   <li>{@link #JOY}: Ludwig van Beethoven's Ode to Joy, 1824, for the fireworks;</li>
 *   <li>{@link #SLEIGH}: James Lord Pierpont's Jingle Bells, 1857, for the snow globe.</li>
 * </ul>
 */
record Melody(String name, int length, List<Hit> hits) {

    /** One note: when (ticks from the start), on what, how high (60 is the C in the middle of a piano) and how loud. */
    record Hit(int at, Voice voice, int note, double volume) {
    }

    static final Melody TWINKLE = new Melody("Twinkle", 6,
            Voice.CHIME, 0.9, "c6 c6 g6 g6 | a6 a6 g6:2 | f6 f6 e6 e6 | d6 d6 c6:2 |"
            + "g6 g6 f6 f6 | e6 e6 d6:2 | g6 g6 f6 f6 | e6 e6 d6:2 | c6 c6 g6 g6 | a6 a6 g6:2 | f6 f6 e6 e6 | d6 d6 c6:2",
            Voice.HARP, 0.4, "c4 g4 e4 g4 | f4 a4 e4 g4 | d4 a4 c4 g4 | b3 g4 c4 e4+g4 |"
            + "c4 g4 b3 g4 | c4 g4 b3 g4 | c4 g4 b3 g4 | c4 g4 b3 g4 | c4 g4 e4 g4 | f4 a4 e4 g4 | d4 a4 c4 g4 | b3 g4 c4:2");

    static final Melody JOY = new Melody("Ode to Joy", 6,
            Voice.BELL, 1, "e6 e6 f6 g6 | g6 f6 e6 d6 | c6 c6 d6 e6 | e6:1.5 d6/ d6:2 |"
            + "e6 e6 f6 g6 | g6 f6 e6 d6 | c6 c6 d6 e6 | d6:1.5 c6/ c6:2 |"
            + "d6 d6 e6 c6 | d6 e6/ f6/ e6 c6 | d6 e6/ f6/ e6 d6 | c6 d6 g5:2 |"
            + "e6 e6 f6 g6 | g6 f6 e6 d6 | c6 c6 d6 e6 | d6:1.5 c6/ c6+e6+g6:2",
            Voice.HARP, 0.5, "c4 e4+g4 g3 c4+e4 | b3 d4+g4 c4 d4+g4 | c4 e4+g4 g3 c4+g4 | c4 g4 b3 d4+g4 |"
            + "c4 e4+g4 g3 c4+e4 | b3 d4+g4 c4 d4+g4 | c4 e4+g4 g3 c4+g4 | b3 d4+g4 c4 e4+g4 |"
            + "b3 d4+g4 c4 e4+g4 | b3 d4+g4 c4 e4+g4 | b3 d4+g4 c4 e4+g4 | a3 f#4+a4 b3 d4+g4 |"
            + "c4 e4+g4 g3 c4+e4 | b3 d4+g4 c4 d4+g4 | c4 e4+g4 g3 c4+g4 | b3 d4+g4 c4+e4+g4+c5:2");

    static final Melody SLEIGH = new Melody("Jingle Bells", 5,
            Voice.CHIME, 0.8, "e6 e6 e6:2 | e6 e6 e6:2 | e6 g6 c6:1.5 d6/ | e6:4 |"
            + "f6 f6 f6:1.5 f6/ | f6 e6 e6 e6/ e6/ | e6 d6 d6 e6 | d6:2 g6:2 |"
            + "e6 e6 e6:2 | e6 e6 e6:2 | e6 g6 c6:1.5 d6/ | e6:4 | f6 f6 f6:1.5 f6/ | f6 e6 e6 e6/ e6/ | g6 g6 f6 d6 | c6:4",
            Voice.HARP, 0.4, "c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 |"
            + "d4 f4+a4 d4 f4+a4 | c4 e4+g4 c4 e4+g4 | a3 d4+f#4 a3 d4+f#4 | b3 d4+g4 b3 d4+g4 |"
            + "c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 | c4 e4+g4 c4 e4+g4 |"
            + "d4 f4+a4 d4 f4+a4 | c4 e4+g4 c4 e4+g4 | b3 d4+g4 b3 d4+g4 | c4 e4+g4 c4:2");

    static final List<Melody> ALL = List.of(TWINKLE, JOY, SLEIGH);

    /** @param beat ticks a beat; both hands must be equally long */
    private Melody(String name, int beat, Voice right, double loud, String tune, Voice left, double soft, String under) {
        this(name, length(name, beat, tune, under), both(beat, right, loud, tune, left, soft, under));
    }

    private static int length(String name, int beat, String tune, String under) {
        double a = read(new ArrayList<>(), beat, Voice.HARP, 0, tune);
        double b = read(new ArrayList<>(), beat, Voice.HARP, 0, under);
        if (a != b) {
            throw new IllegalArgumentException(name + ": " + a + " beats over " + b);
        }
        return (int) Math.round(a * beat);
    }

    private static List<Hit> both(int beat, Voice right, double loud, String tune, Voice left, double soft, String under) {
        List<Hit> out = new ArrayList<>();
        read(out, beat, right, loud, tune);
        read(out, beat, left, soft, under);
        out.sort(Comparator.comparingInt(Hit::at));
        return List.copyOf(out);
    }

    /** {@code c5} is a beat, {@code c5/} half of one, {@code c5:3} three; {@code +} joins notes that sound together. */
    private static double read(List<Hit> out, int beat, Voice voice, double volume, String line) {
        double at = 0;
        for (String word : line.trim().split("[ |]+")) {
            int colon = word.indexOf(':');
            boolean half = word.endsWith("/");
            double beats = colon >= 0 ? Double.parseDouble(word.substring(colon + 1)) : half ? 0.5 : 1;
            String notes = colon >= 0 ? word.substring(0, colon) : half ? word.substring(0, word.length() - 1) : word;
            for (String n : notes.split("\\+")) {
                out.add(new Hit((int) Math.round(at * beat), voice, note(n), volume));
            }
            at += beats;
        }
        return at;
    }

    private static int note(String word) {
        int step = "c d ef g a b".indexOf(word.toLowerCase(Locale.ROOT).charAt(0));
        return step + (word.charAt(1) == '#' ? 1 : 0) + 12 * (Character.digit(word.charAt(word.length() - 1), 10) + 1);
    }
}
