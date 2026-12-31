package com.dierks.homecraft.wand;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

/**
 * The tunes the animals dance to: eight bars each, short and silly, made for this spell, each in a mood of its own. Pure:
 * which notes sound in a tick. There is one clock and one tune for all that dance at a time ({@link DanceFloor}), so
 * every animal that dances hears the same bar; the next dance has another tune ({@link #next}).
 *
 * <p>A tune is written as steps of its scale, eight half beats to a bar (1 is the key note, {@code '} an octave up,
 * {@code ,} one down, {@code .} a rest), with the two chords of every bar under it. The accompaniment is played off the
 * chords, so it can't be wrong.
 */
final class DanceTune {

    /** Who plays a note, and how loud as the melody and under one: measured, so that no tune is louder than another. */
    enum Voice {
        XYLOPHONE(1f, 0.35f), FLUTE(0.33f, 0.11f), BELL(0.75f, 0.27f), BIT(1f, 0.35f), HARP(0.8f, 0.35f),
        TRUMPET(0.33f, 0.1f), STEEL(0.5f, 0.15f), DIDGERIDOO(1f, 0.35f), BASS(1f, 0.5f), BANJO(0.35f, 0.15f),
        GUITAR(1f, 0.4f),
        /** Thump. */
        DRUM(1f, 0.4f),
        /** Tsh. */
        SNARE(1f, 0.1f),
        /** A little click. */
        HAT(1f, 0.15f);

        final float lead;
        final float under;

        Voice(float lead, float under) {
            this.lead = lead;
            this.under = under;
        }
    }

    /** How a tune feels: a dance has more moves in it that go with it. */
    enum Mood {
        MERRY, BOLD, SWEET, SNEAKY;

        /** Whether it asks for soft moves and not for wild ones. */
        boolean soft() {
            return this == SWEET || this == SNEAKY;
        }
    }

    /**
     * One note: {@code key} is a note block's (0 to 24).
     *
     * @param lead it is the melody
     */
    record Note(Voice voice, int key, boolean lead) {
        /** The pitch a client plays it at. */
        float pitch() {
            return (float) Math.pow(2, (key - 12) / 12.0);
        }

        /** How loud: the melody is always on top. */
        float loud() {
            return lead ? voice.lead : voice.under;
        }
    }

    /**
     * Who accompanies, and when: a character to every half beat. {@code low}: 1 the chord's ground note, 5 its fifth, 8
     * the ground note an octave up. {@code mid}: 3 its third, 5 its fifth, c both. {@code drums}: k, s and h.
     */
    record Band(Voice lead, Voice low, String lows, Voice mid, String mids, String drums) {
    }

    /** How many bars before it starts over. */
    static final int BARS = 8;
    /** A half beat. */
    private static final int STEP = DanceFigure.BEAT / 2;
    private static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11};
    private static final int[] MINOR = {0, 2, 3, 5, 7, 8, 10};

    /** All of them. The first is the one the spell began with. */
    static final List<DanceTune> ALL = List.of(
            new DanceTune("the Barnyard Hop", Mood.MERRY, 8, MAJOR, 0,
                    new Band(Voice.XYLOPHONE, Voice.DIDGERIDOO, "1...5...", Voice.BANJO, "..5...5.", ".h.h.h.h"),
                    "I I | I I | ii ii | V I | I I | IV I | V V | I I",
                    "1 . 3 3 5 . 3 . | 6 5 6 . 5 . . . | 2 . 4 4 6 . 4 . | 5 4 3 2 1 . . .",
                    "3 3 . 5 1' . 5 . | 6 . 4 6 5 . . 3 | 5 6 5 4 3 4 3 2 | 1 . 5, . 1 . . ."),
            new DanceTune("the Button Polka", Mood.MERRY, 1, MAJOR, 0,
                    new Band(Voice.FLUTE, Voice.BASS, "1...5...", Voice.BANJO, "..c...c.", "k.s.k.sh"),
                    "I I | IV V | V V | V I | I I | ii ii | I V | I I",
                    "5 3 5 3 1' . 5 . | 6 5 4 3 2 . . . | 4 2 4 2 7 . 6 . | 5 4 3 2 3 . . .",
                    "5 3 5 3 1' . 3' . | 2' 1' 7 6 4' . . . | 3' . 1' . 2' . 7 . | 1' . 1' . 1' . . ."),
            new DanceTune("the Cloud Cradle", Mood.SWEET, 6, MAJOR, 0,
                    new Band(Voice.BELL, Voice.HARP, "1.......", Voice.HARP, "..5.3.5.", "........"),
                    "I I | vi IV | ii ii | V I | I I | IV I | V V | I I",
                    "3 . . . 5 . . . | 1' . . 7 6 . . . | 4 . . . 6 . . 5 | 5 . . 4 3 . 2 .",
                    "3 . . . 5 . . . | 1' . . 2' 3' . . . | 2' . 1' . 7 . 2' . | 1' . . 5 3 . . ."),
            new DanceTune("the Glitter Ball", Mood.BOLD, 3, MINOR, 0,
                    new Band(Voice.BIT, Voice.BASS, "1.8.1.8.", Voice.GUITAR, "...c...c", "k.hsk.hs"),
                    "i i | VI VI | III III | VII VII | i i | VI VI | iv V | i i",
                    "5 . 5 3 . 5 1' . | 1' . 7 6 . 6 3 . | 5 . 5 3 . 5 7 . | 7 . 6 5 4 . 2 .",
                    "5 . 5 3 . 5 1' . | 3' . 2' 1' . 6 1' . | 4 . 6 1' 7# . 5 . | 1' . . 1' 1' . . ."),
            new DanceTune("the Tiptoe", Mood.SNEAKY, 10, MINOR, 2,
                    new Band(Voice.HARP, Voice.BASS, "1.......", Voice.BASS, "....5...", "..h...h."),
                    "i i | V V | i i | i i | iv iv | iv V | V V | i i",
                    "1 . . 2 3 . . . | 2 . . 1 5, . . . | 1 . . 2 3 . 4 . | 5 . . . . . . 5",
                    "6 . 5 . 4 . 3 . | 4 . 3 . 2 . 1 . | 2 . . 3 2 . 7#, . | 1 . . . . . 1 1"),
            new DanceTune("the Ants on Parade", Mood.BOLD, 4, MAJOR, 0,
                    new Band(Voice.TRUMPET, Voice.DIDGERIDOO, "1...5...", Voice.BANJO, "..c...c.", "k.sskhss"),
                    "I I | I I | IV IV | V V | I I | I I | V V | I I",
                    "1 . 1 1 3 . 5 . | 1' . 1' 1' 5 . . . | 6 . 6 5 4 . 6 . | 2 . 2 3 2 . 5 .",
                    "1 . 1 1 3 . 5 . | 1' . 2' . 3' . . . | 4' . 3' 2' 7 . 2' . | 1' . 5 5 1' . . ."),
            new DanceTune("the Coconut Wobble", Mood.MERRY, 3, MAJOR, 0,
                    new Band(Voice.STEEL, Voice.BASS, "1..51.5.", Voice.GUITAR, "..c...c.", "k.hhk.sh"),
                    "I I | IV IV | V V | I I | I I | IV IV | V V | I I",
                    "5 . . 3 . 5 1' . | 1' . . 6 . 4 6 . | 7 . . 5 . 7 2' . | 1' . 7 . 5 . . .",
                    "3' . . 1' . 3' 3' . | 4' . . 3' 1' . 6 . | 7 . 2' . 4' . 2' . | 1' . . 1' . . 1' ."));

    private final String title;
    private final Mood mood;
    private final List<List<Note>> ticks;
    private final List<Set<Integer>> chords = new ArrayList<>(BARS * 2);

    private DanceTune(String title, Mood mood, int tonic, int[] scale, int swing, Band band, String chords,
                      String... melody) {
        this.title = title;
        this.mood = mood;
        List<String> tune = words(String.join(" | ", melody));
        List<String> under = words(chords);
        if (tune.size() != BARS * 8 || under.size() != BARS * 2) {
            throw new IllegalStateException(title + ": " + tune.size() + " half beats, " + under.size() + " chords");
        }
        for (String roman : under) {
            Set<Integer> keys = new TreeSet<>();
            for (int key : chord(roman, tonic, scale)) {
                keys.add(key % 12);
            }
            if (roman.equals("V")) {
                keys.add((tonic + scale[3]) % 12); // it may have its seventh, that leads home
            }
            this.chords.add(keys);
        }
        List<List<Note>> all = new ArrayList<>(BARS * DanceFigure.BAR);
        for (int t = 0; t < BARS * DanceFigure.BAR; t++) {
            all.add(List.of());
        }
        for (int half = 0; half < tune.size(); half++) {
            int[] chord = chord(under.get(half / 4), tonic, scale);
            // a tune that swings has its half beats a little late
            all.set(half * STEP + half % 2 * swing, notes(band, half % 8, key(tune.get(half), tonic, scale), chord));
        }
        this.ticks = List.copyOf(all);
    }

    private static List<String> words(String bars) {
        return List.of(bars.replace("|", " ").trim().split("\\s+"));
    }

    /** The key of a step of the scale ({@code 5'}, {@code 7#,}); -1 is a rest. */
    static int key(String word, int tonic, int[] scale) {
        if (word.equals(".")) {
            return -1;
        }
        int key = tonic + scale[word.charAt(0) - '1'];
        for (char c : word.substring(1).toCharArray()) {
            key += c == '\'' ? 12 : c == ',' ? -12 : 1;
        }
        return key;
    }

    /** Ground note, third and fifth, somewhere: IV is a major chord, iv a minor one. */
    static int[] chord(String roman, int tonic, int[] scale) {
        int step = List.of("I", "II", "III", "IV", "V", "VI", "VII").indexOf(roman.toUpperCase(java.util.Locale.ROOT));
        int root = tonic + scale[step];
        return new int[]{root, root + (Character.isUpperCase(roman.charAt(0)) ? 4 : 3), root + 7};
    }

    /** {@code key} in the octave that begins at {@code from}. */
    private static int in(int from, int key) {
        return from + Math.floorMod(key - from, 12);
    }

    private static List<Note> notes(Band band, int at, int melody, int[] chord) {
        List<Note> out = new ArrayList<>(5);
        if (melody >= 0) {
            out.add(new Note(band.lead(), melody, true));
        }
        int root = in(2, chord[0]);
        switch (band.lows().charAt(at)) {
            case '1' -> out.add(new Note(band.low(), root, false));
            case '5' -> out.add(new Note(band.low(), in(2, chord[2]), false));
            case '8' -> out.add(new Note(band.low(), root > 12 ? root : root + 12, false));
            default -> {
                // it rests
            }
        }
        char mid = band.mids().charAt(at);
        if (mid == '3' || mid == 'c') {
            out.add(new Note(band.mid(), in(10, chord[1]), false));
        }
        if (mid == '5' || mid == 'c') {
            out.add(new Note(band.mid(), in(10, chord[2]), false));
        }
        switch (band.drums().charAt(at)) {
            case 'k' -> out.add(new Note(Voice.DRUM, 8, false));
            case 's' -> out.add(new Note(Voice.SNARE, 14, false));
            case 'h' -> out.add(new Note(Voice.HAT, 18, false));
            default -> {
                // it rests
            }
        }
        return List.copyOf(out);
    }

    /** What it is called, for a grown-up. */
    String title() {
        return title;
    }

    Mood mood() {
        return mood;
    }

    /** What sounds in tick {@code t} of the tune (it goes round and round). */
    List<Note> at(long t) {
        return ticks.get((int) Math.floorMod(t, (long) ticks.size()));
    }

    /** The notes (0 to 11) of the chord that is on in tick {@code t}. */
    Set<Integer> chordAt(int t) {
        return chords.get(t / (2 * DanceFigure.BEAT));
    }

    /**
     * Whether the next tune begins now, somebody dancing on for {@code left} ticks yet: when this one is over, so nobody
     * hears one tune for minutes. Not for the last bar or two of a dance.
     */
    static boolean over(long t, long left) {
        return t > 0 && t % (BARS * DanceFigure.BAR) == 0 && left > 2 * DanceFigure.BAR;
    }

    /** Another one than those just heard (the last ones first): all have their turn before one comes back soon. */
    static DanceTune next(RandomGenerator rng, List<DanceTune> heard) {
        List<DanceTune> left = new ArrayList<>(ALL);
        left.removeAll(heard.subList(0, Math.min(ALL.size() / 2, heard.size())));
        return left.get(rng.nextInt(left.size()));
    }
}
