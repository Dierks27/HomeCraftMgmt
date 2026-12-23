package com.dierks.homecraft.games.castle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The ball's three tunes, written out as notes. All three are old enough to belong to everybody:
 *
 * <ul>
 *   <li>{@link #MINUET}: the Minuet in G that Christian Petzold wrote about 1725 (the one from Anna Magdalena Bach's
 *       notebook), played in C on a flute: its first eight bars and its second half;</li>
 *   <li>{@link #DANUBE}: the first waltz of The Blue Danube, Johann Strauss, 1867, in its own D on a harp, the answers high
 *       up on bells: its opening (home, away and home again) and its second half;</li>
 *   <li>{@link #AUGUSTIN}: O du lieber Augustin, a Viennese street song of the 1700s that children sing to other words
 *       today, in F on a vibraphone, and then once more with running notes.</li>
 * </ul>
 *
 * <p>Each is {@value #PHRASES} phrases of two bars in three-four time: one phrase for each step of the dance. The twelve of
 * them in a row are the whole piece, so a dance is a performance of it. A phrase says its melody and, for each of its six
 * beats, the chord under it; {@link BallBand} plays the bass on the first beat of every bar and the chord on the other two.
 *
 * <p>A note sound can play two octaves about its own middle ({@link Voice}); the tests see that nothing asks for more, that
 * every phrase is exactly six beats long, and that melody and chords agree.
 */
record Tune(String name, int beat, int pickup, int up, Voice lead, Voice pah, List<Phrase> phrases) {

    /** Steps in a dance, and phrases in a tune. */
    static final int PHRASES = 12;
    /** Beats in a phrase: two bars of three. */
    static final int BEATS = 6;

    /** A note block's instrument, and the note it plays at pitch 1 (its middle; an octave either way is all it has). */
    enum Voice {
        BASS("bass", 42), GUITAR("guitar", 54), HARP("harp", 66), VIBES("iron_xylophone", 66), FLUTE("flute", 78),
        BELL("bell", 90), CHIME("chime", 90);

        private final String id;
        private final int middle;

        Voice(String id, int middle) {
            this.id = id;
            this.middle = middle;
        }

        String sound() {
            return "block.note_block." + id;
        }

        boolean can(int note) {
            return Math.abs(note - middle) <= 12;
        }

        /** The pitch to play {@code note} at (60 is the C in the middle of a piano, a half tone each). */
        double pitch(int note) {
            if (!can(note)) {
                throw new IllegalArgumentException(this + " can't play " + note);
            }
            return Math.pow(2, (note - middle) / 12.0);
        }

        /** {@code note} moved by octaves to where this can play it, as near as may be. */
        int near(int note) {
            int n = note;
            while (n > middle + 12) {
                n -= 12;
            }
            while (n < middle - 12) {
                n += 12;
            }
            return n;
        }
    }

    /** One note of a melody: when (in beats from the phrase's start), how high, how long, and whether the bells answer it. */
    record Note(double at, int note, double beats, boolean bells) {
    }

    /** Notes that sound together: the lowest is the root, a half tone each (0 is C). */
    record Chord(String name, int root, List<Integer> tones) {

        /** {@code G}, {@code Am}, {@code D7}, {@code A9}. */
        static Chord of(String name, int up) {
            int root = "C D EF G A B".indexOf(name.charAt(0));
            String kind = name.substring(1);
            if (kind.startsWith("#")) {
                root++;
                kind = kind.substring(1);
            }
            List<Integer> steps = switch (kind) {
                case "" -> List.of(0, 4, 7);
                case "m" -> List.of(0, 3, 7);
                case "7" -> List.of(0, 4, 7, 10);
                case "9" -> List.of(0, 4, 7, 10, 2);
                default -> throw new IllegalArgumentException(name);
            };
            int r = Math.floorMod(root + up, 12);
            return new Chord(name, r, steps.stream().map(s -> (r + s) % 12).toList());
        }

        boolean has(int note) {
            return tones.contains(Math.floorMod(note, 12));
        }

        /** The bass note: the root, or its fifth, low down. */
        int bass(boolean fifth) {
            int root = 36 + Math.floorMod(this.root, 12); // C to the B over it
            if (!fifth) {
                return root;
            }
            return root > 42 ? root - 5 : root + 7;
        }

        /** The two notes of an oom-pah-pah's pah that say most: the third, and the seventh or the root. */
        List<Integer> pah() {
            int third = tones.get(1);
            int other = tones.size() > 3 ? tones.get(3) : tones.get(0);
            return List.of(within(third), within(other));
        }

        /** That tone between the F sharp and the F in the middle of a piano. */
        private static int within(int tone) {
            return 54 + Math.floorMod(tone - 54, 12);
        }
    }

    /** Two bars: a melody, and a chord for each beat. */
    record Phrase(List<Note> melody, List<Chord> chords) {
    }

    static final Tune MINUET = new Tune("Minuet", 10, 0, 5, Voice.FLUTE, Voice.HARP,
            "d5 g4/ a4/ b4/ c5/ | d5 g4 g4", "G G G G G G",
            "e5 c5/ d5/ e5/ f#5/ | g5 g4 g4", "C C C G G G",
            "c5 d5/ c5/ b4/ a4/ | b4 c5/ b4/ a4/ g4/", "Am Am Am G G G",
            "f#4 g4/ a4/ b4/ g4/ | a4:3", "D D G D D D",
            "b5 g5/ a5/ b5/ g5/ | a5 d5/ e5/ f#5/ d5/", "G G G D D D",
            "g5 e5/ f#5/ g5/ d5/ | c#5 b4/ c#5/ a4", "Em Em Em A A A",
            "a4/ b4/ c#5/ d5/ e5/ f#5/ | g5 f#5 e5", "A A A Em D A7",
            "f#5 a4 c#5 | d5:3", "D A A D D D",
            "d5 g4/ f#4/ g4 | e5 g4/ f#4/ g4", "G G G C C C",
            "d5 c5 b4 | a4/ g4/ f#4/ g4/ a4", "G Am G D D D",
            "d4/ e4/ f#4/ g4/ a4/ b4/ | c5 b4 a4", "D D D Am G D7",
            "b4/ d5/ g4 f#4 | g4:3", "G G D7 G G G");

    static final Tune DANUBE = new Tune("Blue Danube", 7, 1, 0, Voice.HARP, Voice.GUITAR,
            "d4 | d4 f#4 a4 | a4:2", "D D D D D D",
            "^a5 | ^a5:2 ^f#5 | ^f#5:2", "D D D D D D",
            "c#4 | c#4 e4 b4 | b4:2", "A9 A9 A9 A9 A9 A9",
            "^b5 | ^b5:2 ^f#5 | ^f#5:2", "A9 A9 A9 D D D",
            "d4 | d4 f#4 a4 | d5:2", "D D D D D D",
            "^d6 | ^d6:2 ^a5 | ^a5:2", "D D D D D D",
            "d4 | d4 f#4 a4 | d5:2", "D D D D D D",
            "^d6 | ^d6:2 ^b5 | ^b5:2", "D D D G G G",
            "e4 | e4 g4 b4 | b4:2", "Em Em Em Em Em Em",
            "- | b4 g#4 a4 | f#5:2", "Em E E A7 D D",
            "- | f#5 d5 f#4 | f#4:2", "D D D D A A",
            "e4 | b4:2 a4 | d4:2", "A7 A9 A9 A7 D D");

    static final Tune AUGUSTIN = new Tune("Augustin", 8, 0, 5, Voice.VIBES, Voice.GUITAR,
            "g4:1.5 a4/ g4/ f4/ | e4 c4 c4", "C C C C C C",
            "d4 g3 g3 | e4 c4 c4", "G7 G7 G7 C C C",
            "g4:1.5 a4/ g4/ f4/ | e4 c4 c4", "C C C C C C",
            "d4 g3 g3 | c4:3", "G7 G7 G7 C C C",
            "d4 g3 g3 | e4 c4 c4", "G7 G7 G7 C C C",
            "d4/ e4/ d4 g3 | e4/ f4/ e4 c4", "G7 G7 G7 C C C",
            "g4:1.5 a4/ g4/ f4/ | e4 c4 c4", "C C C C C C",
            "d4 g3 g3 | c4:3", "G7 G7 G7 C C C",
            "g4/ e4/ g4/ a4/ g4/ f4/ | e4/ g4/ e4/ c4/ e4/ c4/", "C C C C C C",
            "d4/ b3/ g3/ b3/ d4/ b3/ | e4/ c4/ e4/ g4/ c5", "G7 G7 G7 C C C",
            "g4/ c5/ b4/ a4/ g4/ f4/ | e4/ g4/ e4/ c4/ e4/ g4/", "C C C C C C",
            "f4/ d4/ b3/ g3/ a3/ b3/ | c4:3", "G7 G7 G7 C C C");

    /** One for each frog, from her left to her right. */
    static final List<Tune> ALL = List.of(MINUET, DANUBE, AUGUSTIN);

    /**
     * @param beat   ticks a beat (a bar is three)
     * @param pickup beats of each phrase that come before its first bar line
     * @param up     half tones it is played higher than it is written here
     * @param lines  for each phrase its melody and its six chords
     */
    Tune(String name, int beat, int pickup, int up, Voice lead, Voice pah, String... lines) {
        this(name, beat, pickup, up, lead, pah, read(lines, up));
    }

    /** Melody: {@code d5} is a beat, {@code d5/} half of one, {@code d5:3} three; {@code -} is a rest, {@code ^} bells. */
    private static List<Phrase> read(String[] lines, int up) {
        List<Phrase> out = new ArrayList<>();
        for (int i = 0; i < lines.length; i += 2) {
            List<Note> melody = new ArrayList<>();
            double at = 0;
            for (String word : lines[i].trim().split("[ |]+")) {
                int colon = word.indexOf(':');
                boolean half = word.endsWith("/");
                double beats = colon >= 0 ? Double.parseDouble(word.substring(colon + 1)) : half ? 0.5 : 1;
                String n = colon >= 0 ? word.substring(0, colon) : half ? word.substring(0, word.length() - 1) : word;
                if (!n.equals("-")) {
                    boolean bells = n.startsWith("^");
                    melody.add(new Note(at, note(bells ? n.substring(1) : n) + up, beats, bells));
                }
                at += beats;
            }
            if (at != BEATS) {
                throw new IllegalArgumentException(lines[i] + " is " + at + " beats long");
            }
            List<Chord> chords = new ArrayList<>();
            for (String c : lines[i + 1].trim().split(" +")) {
                chords.add(Chord.of(c, up));
            }
            if (chords.size() != BEATS) {
                throw new IllegalArgumentException(lines[i + 1] + " are " + chords.size() + " chords");
            }
            out.add(new Phrase(List.copyOf(melody), List.copyOf(chords)));
        }
        return List.copyOf(out);
    }

    /** {@code f#4}: 60 is c4, a half tone each. */
    private static int note(String word) {
        int step = "c d ef g a b".indexOf(word.toLowerCase(Locale.ROOT).charAt(0));
        return step + (word.charAt(1) == '#' ? 1 : 0) + 12 * (Character.digit(word.charAt(word.length() - 1), 10) + 1);
    }

    /** Ticks a bar takes. */
    int bar() {
        return 3 * beat;
    }

    /** Ticks a phrase takes. */
    int length() {
        return BEATS * beat;
    }

    /** Which beat of its bar a phrase's {@code n}th beat is: 0 is the oom. */
    int inBar(int n) {
        return Math.floorMod(n - pickup, 3);
    }

    /** The first note of a phrase that is on the first beat of a bar: how it is remembered. */
    Note head(int phrase) {
        for (Note n : phrases.get(phrase).melody()) {
            if (n.at() % 1 == 0 && inBar((int) n.at()) == 0) {
                return n;
            }
        }
        return phrases.get(phrase).melody().get(0);
    }

    /** What plays {@code n}. */
    Voice voice(Note n) {
        return n.bells() ? Voice.BELL : lead;
    }
}
