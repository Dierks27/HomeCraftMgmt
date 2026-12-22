package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.Tune.Chord;
import com.dierks.homecraft.games.castle.Tune.Note;
import com.dierks.homecraft.games.castle.Tune.Phrase;
import com.dierks.homecraft.games.castle.Tune.Voice;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The frogs' band, tick by tick, and nothing of the server: it says what sounds now, and {@link RoyalBall} lets it be
 * heard. It is always in time, and it always waits:
 *
 * <ul>
 *   <li>phrases of the {@link Tune} that were {@link #play asked for} follow one another without a gap;</li>
 *   <li>when there is none, a quiet oom-pah-pah hums on over the chord the last one ended with, until the next phrase
 *       begins on the very next beat; after {@value #HUM} bars of that it rests;</li>
 *   <li>while a pattern is shown, {@link #show} plays one bar a tile, with the note its phrase begins with;</li>
 *   <li>{@link #finale} plays the tune's last {@value #ENCORE} phrases once more with bells over them, and a last chord.</li>
 * </ul>
 */
final class BallBand {

    /** One sound: an instrument, a note of its (60 is the C in the middle of a piano), and how loud. */
    record Sound(Voice voice, int note, double volume) {
    }

    /** Bars the hum goes on for with nobody dancing. */
    static final int HUM = 16;
    /** Phrases played again at the end. */
    static final int ENCORE = 4;
    static final double LEAD = 1;
    static final double OOM = 0.7;
    static final double PAH = 0.32;
    /** How much of that the hum is. */
    static final double SOFT = 0.6;
    /** The last chord rings for so long (ticks). */
    static final int LAST = 40;

    private Tune tune;
    private final Deque<Integer> queue = new ArrayDeque<>();
    /** The phrase that plays, or -1; and the tick of it, of the hum or of the last chord. */
    private int phrase = -1;
    private int at;
    private boolean grand;
    private boolean last;
    private Chord chord;
    /** The beat of the bar the hum is at when {@link #at} is 0. */
    private int first;
    private Sound head;
    /** Bars since a phrase was heard, so the bass walks and the hum ends. */
    private int bars;
    private long danced;

    /** A new tune: it hums, waiting. */
    void begin(Tune t) {
        tune = t;
        queue.clear();
        phrase = -1;
        grand = false;
        last = false;
        danced = 0;
        hum(t.phrases().get(0).chords().get(t.pickup()), 0);
    }

    /** Nothing more to hear. */
    void end() {
        tune = null;
        queue.clear();
        phrase = -1;
        last = false;
    }

    /** This phrase, as soon as those before it are done. */
    void play(int n) {
        if (tune != null && !last) {
            queue.add(n);
        }
    }

    /** The tune's end once more, grander, and a last chord. */
    void finale() {
        for (int i = Tune.PHRASES - ENCORE; i < Tune.PHRASES; i++) {
            play(i);
        }
        play(-1);
    }

    /** One quiet bar, now, over the chord this phrase begins with, and the note it begins with (a tile is shown to it). */
    void show(int n) {
        Phrase p = tune.phrases().get(n);
        hum(p.chords().get(tune.pickup()), 0);
        Note begins = tune.head(n);
        head = new Sound(tune.voice(begins), begins.note(), 0.8);
    }

    private void hum(Chord over, int beat) {
        chord = over;
        first = beat;
        at = 0;
        bars = 0;
        head = null;
    }

    /** Ticks until everything asked for has been played (0: it only hums). */
    int left() {
        if (tune == null) {
            return 0;
        }
        int waiting = 0;
        for (int n : queue) {
            waiting += n < 0 ? LAST : tune.length();
        }
        return waiting + (phrase >= 0 ? tune.length() - at : last ? Math.max(0, LAST - at) : 0);
    }

    /** Whether there is anything to hear, a hum too: whoever waltzes, waltzes on. */
    boolean sounds() {
        return tune != null && (phrase >= 0 || !queue.isEmpty() || last && at < LAST || !last && bars < HUM);
    }

    /** Whether the last chord is sounding, or has. */
    boolean done() {
        return last;
    }

    /** How many bars were danced to so far, with the part of this one. */
    double bars() {
        return tune == null ? 0 : (double) danced / tune.bar();
    }

    /** Whether this very tick begins a bar. */
    boolean downbeat() {
        return tune != null && sounds() && beat() == 0 && now() % tune.beat() == 0;
    }

    private int now() {
        return Math.max(0, at - 1); // the tick that was just played
    }

    private int beat() {
        int n = now() / tune.beat();
        return phrase >= 0 ? tune.inBar(n) : Math.floorMod(n + first, 3);
    }

    /** The answer to a right step, at once and in tune with whatever sounds: a chime from the chord of now. */
    Sound ping() {
        if (tune == null) {
            return new Sound(Voice.CHIME, 90, 0.7);
        }
        Chord c = phrase >= 0 ? tune.phrases().get(phrase).chords().get(Math.min(Tune.BEATS - 1, now() / tune.beat())) : chord;
        return new Sound(Voice.CHIME, Voice.CHIME.near(96 + c.root()), 0.7);
    }

    // ---- every tick ----------------------------------------------------------------------------------------------------------

    /** What sounds in this tick. */
    List<Sound> tick() {
        List<Sound> out = new ArrayList<>();
        if (tune == null) {
            return out;
        }
        if (phrase >= 0 && at >= tune.length()) {
            Chord over = tune.phrases().get(phrase).chords().get(Tune.BEATS - 1);
            int beat = tune.inBar(Tune.BEATS);
            phrase = -1;
            if (queue.isEmpty()) {
                hum(over, beat);
            } else {
                next();
            }
        } else if (phrase < 0 && !last && !queue.isEmpty() && at % tune.beat() == 0) {
            next(); // on the next beat of the hum
        }
        if (sounds()) {
            danced++;
        }
        if (last) {
            goodbye(out);
        } else if (phrase >= 0) {
            phrase(out);
        } else {
            hum(out);
        }
        at++;
        return out;
    }

    private void next() {
        int n = queue.poll();
        at = 0;
        grand = queue.contains(-1);
        phrase = n;
        last = n < 0;
        bars = 0;
    }

    private void phrase(List<Sound> out) {
        Phrase p = tune.phrases().get(phrase);
        for (Note n : p.melody()) {
            if (Math.round(n.at() * tune.beat()) == at) {
                Voice v = tune.voice(n);
                out.add(new Sound(v, n.note(), LEAD));
                if (grand) { // bells double it, up where they are
                    out.add(new Sound(n.bells() ? Voice.CHIME : Voice.BELL, Voice.BELL.near(n.note() + 12), 0.35));
                }
            }
        }
        if (at % tune.beat() == 0) {
            int n = at / tune.beat();
            oomPah(out, p.chords().get(n), tune.inBar(n), n >= 3 && p.chords().get(n).equals(p.chords().get(0)), 1);
        }
    }

    private void hum(List<Sound> out) {
        if (at % tune.beat() != 0) {
            return;
        }
        int n = at / tune.beat() + first;
        bars = n / 3;
        if (bars < HUM) {
            oomPah(out, chord, n % 3, bars % 2 == 1, SOFT);
        }
        if (at == 0 && head != null) {
            out.add(head);
        }
    }

    private void oomPah(List<Sound> out, Chord c, int beat, boolean fifth, double loud) {
        if (beat == 0) {
            out.add(new Sound(Voice.BASS, c.bass(fifth), OOM * loud));
        } else {
            for (int n : c.pah()) {
                out.add(new Sound(tune.pah(), n, PAH * loud));
            }
        }
    }

    /** The last chord, rolled from the bottom up, for the bow. */
    private void goodbye(List<Sound> out) {
        Chord home = tune.phrases().get(Tune.PHRASES - 1).chords().get(Tune.BEATS - 1);
        if (at == 0) {
            out.add(new Sound(Voice.BASS, home.bass(false), OOM));
        }
        if (at % 3 == 0 && at < 12) { // the root, the third, the fifth, and the root over them
            int tone = home.root() + new int[]{0, home.tones().get(1) - home.root() + 12, home.tones().get(2) - home.root()
                    + 12, 12}[at / 3] % 12 + (at == 9 ? 12 : 0);
            out.add(new Sound(tune.lead(), tone + (tune.lead() == Voice.FLUTE ? 72 : 60), 0.8));
            out.add(new Sound(Voice.BELL, tone + 84, 0.5));
        }
    }
}
