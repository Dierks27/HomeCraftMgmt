package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.Tune.Chord;
import com.dierks.homecraft.games.castle.Tune.Voice;
import com.dierks.homecraft.wand.DanceTroupe;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the dancing animals dance to, tick by tick, and nothing of the server: the ball's own three tunes, played by its own
 * {@link BallBand}; for somebody alone one of the wand's tunes, to which its steps were made; and for all of them at the end the
 * can-can (Jacques Offenbach, 1858, old enough to belong to everybody).
 *
 * <p>Everything is cut into bars of the dance ({@link Piece#bar}): in each of them everybody does one figure. A phrase of a
 * waltz, two bars of three beats, is one: a hop on its first beat and one in its middle are on the music's ones.
 */
final class ShowMusic {

    /** One sound: its id, how loud, its pitch. */
    record Heard(String sound, double volume, double pitch) {
    }

    /**
     * One piece of music, from its first beat to its last.
     *
     * @param bar    ticks in which everybody does one figure
     * @param ticks  what sounds in each tick
     * @param chords the notes (0 is a C) that go with each bar's quarter
     */
    record Piece(String name, int bar, List<List<Heard>> ticks, List<Set<Integer>> chords) {

        int length() {
            return ticks.size();
        }

        int bars() {
            return length() / bar;
        }

        List<Heard> at(int t) {
            return t < 0 || t >= ticks.size() ? List.of() : ticks.get(t);
        }

        Set<Integer> chord(int t) {
            return chords.get(Math.max(0, Math.min(chords.size() - 1, t * 4 / bar)));
        }
    }

    /** They come in, two by two, to the Minuet: its first strain and its last. */
    static final Piece ENTRY = waltz("minuet", Tune.MINUET, 0, 1, 8, 9, 10, 11);
    /** All in step: O du lieber Augustin. */
    static final Piece STEP = waltz("augustin", Tune.AUGUSTIN, 0, 1, 2, 3, 4, 5, 6, 7);
    /** Round and round: the whole of the Blue Danube's first waltz. */
    static final Piece ROUND = waltz("danube", Tune.DANUBE, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
    /** Somebody is coming! */
    static final Piece DRUMS = drums();
    static final Piece GALOP = galop();
    static final Piece BOW = bow();

    private static final String NOTE = "block.note_block.";

    private ShowMusic() {
    }

    // ---- the ball's tunes ------------------------------------------------------------------------------------------------------

    /** These phrases of a tune, as the frogs play it at the ball. */
    private static Piece waltz(String name, Tune tune, int... phrases) {
        BallBand band = new BallBand();
        band.begin(tune);
        List<Set<Integer>> chords = new ArrayList<>();
        for (int p : phrases) {
            band.play(p);
            for (int quarter = 0; quarter < 4; quarter++) {
                chords.add(new TreeSet<>(tune.phrases().get(p).chords().get(quarter * Tune.BEATS / 4).tones()));
            }
        }
        List<List<Heard>> ticks = new ArrayList<>();
        for (int t = 0; t < phrases.length * tune.length(); t++) {
            ticks.add(band.tick().stream().map(s -> new Heard(s.voice().sound(), s.volume(), s.voice().pitch(s.note()))).toList());
        }
        return new Piece(name, tune.length(), List.copyOf(ticks), List.copyOf(chords));
    }

    // ---- somebody alone --------------------------------------------------------------------------------------------------------

    /** Bars of a solo: on in the first, and its three moves. */
    static final int SOLO_BARS = 4;
    /** So many ticks a bar of the wand's tunes has. */
    static final int WAND_BAR = 40;

    /** The second half of one of the wand's tunes: it ends at home. */
    static Piece solo(int tune) {
        int n = Math.floorMod(tune, DanceTroupe.tunes());
        int from = (DanceTroupe.BARS - SOLO_BARS) * WAND_BAR;
        List<List<Heard>> ticks = new ArrayList<>();
        List<Set<Integer>> chords = new ArrayList<>();
        for (int t = 0; t < SOLO_BARS * WAND_BAR; t++) {
            ticks.add(DanceTroupe.tune(n, from + t).stream().map(s -> new Heard(s.sound(), s.volume(), s.pitch())).toList());
            if (t % (WAND_BAR / 4) == 0) {
                Set<Integer> c = new TreeSet<>(); // theirs are counted from a note block's lowest, an F sharp
                DanceTroupe.chord(n, from + t).forEach(k -> c.add((k + 6) % 12));
                chords.add(c);
            }
        }
        return new Piece("wand " + n, WAND_BAR, List.copyOf(ticks), List.copyOf(chords));
    }

    // ---- made here ---------------------------------------------------------------------------------------------------------------

    /** Makes a piece: sounds put in their places. */
    private static final class Sheet {
        final List<List<Heard>> ticks = new ArrayList<>();
        final List<Set<Integer>> chords = new ArrayList<>();

        Sheet(int length) {
            for (int i = 0; i < length; i++) {
                ticks.add(new ArrayList<>());
            }
        }

        void put(int t, String sound, double volume, double pitch) {
            if (t < ticks.size()) {
                ticks.get(t).add(new Heard(sound, volume, pitch));
            }
        }

        void put(int t, Voice v, int note, double volume) {
            put(t, v.sound(), volume, v.pitch(v.near(note)));
        }

        Piece done(String name, int bar) {
            return new Piece(name, bar, ticks.stream().map(List::copyOf).toList(), List.copyOf(chords));
        }
    }

    /** A roll on the drum that grows, a big bang, and ta-daa. */
    private static Piece drums() {
        Sheet s = new Sheet(80);
        for (int t = 0; t < 52; t += 2) {
            s.put(t, NOTE + "snare", 0.12 + 0.5 * t / 52, t % 4 == 0 ? 1 : 0.94);
        }
        for (int t : new int[]{0, 16, 32, 40, 48}) {
            s.put(t, NOTE + "basedrum", 0.7, 0.8);
        }
        s.put(54, NOTE + "basedrum", 1, 0.6);
        int[] first = {64, 69}; // in A: the Danube waits for it
        int[] then = {64, 69, 73, 76};
        for (int n : first) {
            s.put(54, NOTE + "trumpet", 0.4, pitch(n));
        }
        for (int n : then) {
            s.put(60, NOTE + "trumpet", 0.4, pitch(n));
            s.put(60, Voice.BELL, n + 12, 0.5);
        }
        s.put(60, Voice.BASS, 45, 0.9);
        for (int i = 0; i < 8; i++) {
            s.chords.add(Set.of(9, 1, 4));
        }
        return s.done("drums", 40);
    }

    /** A trumpet's: its middle is the F sharp over the middle C. */
    private static double pitch(int note) {
        return Math.pow(2, (note - 66) / 12.0);
    }

    /** Half a beat of the can-can (ticks); a bar of the dance is four beats. */
    private static final int HALF = 4;
    static final int GALOP_BAR = 8 * HALF;

    /** The can-can everybody knows, half a beat to a word, two beats to a bar of its own. */
    private static final String CANCAN = "c4 . . . | d4 f4 e4 d4 | g4 . g4 . | g4 a4 e4 f4 | d4 . d4 . | d4 f4 e4 d4 | c4 c5 b4 a4 | g4 f4 e4 d4 | "
            + "c4 . . . | d4 f4 e4 d4 | g4 . g4 . | g4 a4 e4 f4 | d4 . d4 . | d4 f4 e4 d4 | c4 g4 d4 e4 | c4 . c4 .";
    private static final String UNDER = "C G7 C C G7 G7 C G7 C G7 C C G7 G7 G7 C";

    /** Twice: first light, on bars of iron with a soft drum; then everybody, a fourth higher, with flutes and bells. */
    private static Piece galop() {
        String[] words = CANCAN.replace("|", " ").trim().split(" +");
        String[] under = UNDER.split(" ");
        Sheet s = new Sheet(2 * words.length * HALF);
        for (int turn = 0; turn < 2; turn++) {
            int up = turn == 0 ? 0 : 5;
            int from = turn * words.length * HALF;
            for (int i = 0; i < words.length; i++) {
                int t = from + i * HALF;
                Chord c = Chord.of(under[i / 4], up);
                if (!words[i].equals(".")) {
                    int n = "c d ef g a b".indexOf(words[i].charAt(0)) + 12 * (words[i].charAt(1) - '0' + 1) + up;
                    s.put(t, Voice.VIBES, n, 0.75);
                    s.put(t, turn == 0 ? Voice.HARP : Voice.FLUTE, turn == 0 ? n : n + 12, turn == 0 ? 0.3 : 0.4);
                    if (turn == 1 && i % 2 == 0) {
                        s.put(t, Voice.BELL, n + 24, 0.3);
                    }
                }
                if (i % 4 == 0) {
                    s.put(t, Voice.BASS, c.bass(i % 8 == 4 && under[i / 4].equals(under[i / 4 - 1])), 0.65);
                    s.put(t, NOTE + "basedrum", turn == 0 ? 0.35 : 0.6, 0.9);
                } else if (i % 2 == 0) {
                    for (int n : c.pah()) {
                        s.put(t, Voice.GUITAR, n, 0.32);
                    }
                    s.put(t, NOTE + "snare", turn == 0 ? 0.12 : 0.25, 1.2);
                } else {
                    s.put(t, NOTE + "hat", 0.12, 1.3);
                }
                if (i % 2 == 0) {
                    s.chords.add(new TreeSet<>(c.tones()));
                }
            }
        }
        return s.done("can-can", GALOP_BAR);
    }

    /** The last chord, in the can-can's key, rolled from the bottom up; and then it is theirs who clap. */
    private static Piece bow() {
        Sheet s = new Sheet(4 * 40);
        int home = 5;
        s.put(0, Voice.BASS, 36 + home, 0.9);
        s.put(0, NOTE + "basedrum", 0.8, 0.7);
        int[] roll = {52, 55, 60, 64, 67, 72};
        for (int i = 0; i < roll.length; i++) {
            s.put(i * 2, Voice.HARP, roll[i] + home, 0.7);
            s.put(i * 2, Voice.BELL, roll[i] + home + 24, 0.45);
        }
        for (int i = 0; i < 16; i++) {
            s.chords.add(Set.of(5, 9, 0));
        }
        return s.done("bow", 40);
    }
}
