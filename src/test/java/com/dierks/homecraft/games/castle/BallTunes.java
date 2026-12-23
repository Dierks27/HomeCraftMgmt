package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.BallBand.Sound;
import com.dierks.homecraft.games.castle.Tune.Voice;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * The ball's tunes to listen to and to read: everything {@link BallBand} plays, tick by tick, made into a WAV file with
 * simple tones (nearly the note blocks' own), and the notes as text.
 *
 * <p>{@code <folder>}: for each tune the whole of it as one who never stops dancing hears it, and one of a dance on the
 * rabbit with its waiting and showing.
 */
final class BallTunes {

    private static final int RATE = 44100;
    private static final String[] NAMES = {"C", "C#", "D", "Eb", "E", "F", "F#", "G", "G#", "A", "Bb", "B"};

    private BallTunes() {
    }

    static String name(int note) {
        return NAMES[note % 12] + (note / 12 - 1);
    }

    /** A whole tune from its first hum to its last chord: what sounds in each tick. */
    static List<List<Sound>> whole(Tune t) {
        BallBand band = new BallBand();
        List<List<Sound>> out = new ArrayList<>();
        band.begin(t);
        for (int i = 0; i < t.bar(); i++) {
            out.add(band.tick());
        }
        for (int i = 0; i < Tune.PHRASES; i++) {
            band.play(i);
        }
        while (band.left() > 0) {
            out.add(band.tick());
        }
        for (int i = 0; i < 2 * t.bar(); i++) {
            out.add(band.tick());
        }
        band.finale();
        while (band.left() > 0) {
            out.add(band.tick());
        }
        return out;
    }

    /** As it is danced on the rabbit, with the eye, the patterns and all: a bit too quickly and a bit too slowly. */
    static List<List<Sound>> danced(Tune t) {
        BallBand band = new BallBand();
        List<List<Sound>> out = new ArrayList<>();
        band.begin(t);
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 10; i++) {
                out.add(band.tick());
            }
            for (int bars = -1; bars < 4; ) { // to the next bar, one for the eye, and one for each tile
                boolean chime = false;
                if (band.bar() && ++bars > 0 && bars < 4) {
                    chime = !band.show(g * 3 + bars - 1);
                }
                if (bars == 4) {
                    break;
                }
                List<Sound> now = band.tick();
                if (chime) {
                    now.add(new Sound(Voice.CHIME, band.ping().note(), 0.35));
                }
                out.add(now);
            }
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < new int[]{17, 33, 75}[(g + k) % 3]; i++) {
                    out.add(band.tick());
                }
                band.play(g * 3 + k);
                out.get(out.size() - 1).add(band.ping());
            }
        }
        for (int i = 0; i < 40; i++) {
            out.add(band.tick());
        }
        band.finale();
        while (band.left() > 0) {
            out.add(band.tick());
        }
        return out;
    }

    /** One sound as a wave: its overtones, how soft its start and how long it rings. */
    private static void add(double[] mix, int from, Sound s) {
        double f = 440 * Math.pow(2, (s.note() - 69) / 12.0);
        double[][] partials = switch (s.voice()) { // times the note, how loud, seconds to fade to a third
            case BASS -> new double[][]{{1, 1, 0.28}, {2, 0.35, 0.15}, {3, 0.12, 0.08}};
            case GUITAR -> new double[][]{{1, 0.8, 0.3}, {2, 0.5, 0.2}, {3, 0.3, 0.13}, {4, 0.12, 0.08}};
            case HARP -> new double[][]{{1, 1, 0.4}, {2, 0.3, 0.2}, {3, 0.1, 0.1}};
            case VIBES -> new double[][]{{1, 1, 0.6}, {4, 0.22, 0.15}};
            case FLUTE -> new double[][]{{1, 0.9, 0.35}, {2, 0.12, 0.25}, {3, 0.05, 0.2}};
            case BELL, CHIME -> new double[][]{{1, 0.8, 0.6}, {2.76, 0.18, 0.2}, {5.4, 0.06, 0.08}};
        };
        double soft = s.voice() == Voice.FLUTE ? 0.03 : 0.004;
        for (int i = 0; i < RATE * 2 && from + i < mix.length; i++) {
            double t = (double) i / RATE;
            double v = 0;
            for (double[] p : partials) {
                v += p[1] * Math.exp(-t / p[2]) * Math.sin(2 * Math.PI * f * p[0] * t);
            }
            mix[from + i] += 0.2 * s.volume() * Math.min(1, t / soft) * v;
        }
    }

    static void wav(List<List<Sound>> ticks, File to) throws IOException {
        double[] mix = new double[(ticks.size() / 20 + 3) * RATE];
        for (int i = 0; i < ticks.size(); i++) {
            for (Sound s : ticks.get(i)) {
                s.voice().pitch(s.note()); // it is one the game can play
                add(mix, i * (RATE / 20), s);
            }
        }
        byte[] pcm = new byte[mix.length * 2];
        double most = 0;
        for (double v : mix) {
            most = Math.max(most, Math.abs(v));
        }
        for (int i = 0; i < mix.length; i++) {
            int v = (int) (mix[i] / Math.max(1, most / 0.9) * 32000);
            pcm[2 * i] = (byte) v;
            pcm[2 * i + 1] = (byte) (v >> 8);
        }
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm), new AudioFormat(RATE, 16, 1, true, false),
                mix.length), AudioFileFormat.Type.WAVE, to);
        System.out.println(to + " " + ticks.size() / 20.0 + " s, loudest " + String.format("%.2f", most));
    }

    /** The notes, a phrase a line, as they sound. */
    static String sheet(Tune t) {
        StringBuilder out = new StringBuilder(t.name() + ": " + t.beat() + " ticks a beat (" + 1200 / t.beat()
                + " beats a minute), " + t.lead() + " over " + t.pah() + " and BASS; ^ is the bells\n");
        for (int i = 0; i < t.phrases().size(); i++) {
            Tune.Phrase p = t.phrases().get(i);
            StringBuilder m = new StringBuilder();
            for (Tune.Note n : p.melody()) {
                m.append(n.bells() ? "^" : "").append(name(n.note())).append(n.beats() == 1 ? "" : "(" + n.beats() + ")")
                        .append(' ');
            }
            StringBuilder c = new StringBuilder();
            for (Tune.Chord x : p.chords()) {
                String root = NAMES[x.root()];
                c.append(root).append(x.name().replaceFirst("^[A-G]#?", "")).append(' ');
            }
            out.append(String.format("%3d  %-62s %s%n", i + 1, m, c));
        }
        return out.toString();
    }

    public static void main(String[] args) throws IOException {
        File dir = new File(args[0]);
        dir.mkdirs();
        StringBuilder sheets = new StringBuilder();
        for (Tune t : Tune.ALL) {
            String file = t.name().toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
            wav(whole(t), new File(dir, file + ".wav"));
            wav(danced(t), new File(dir, file + "-as-danced.wav"));
            sheets.append(sheet(t)).append('\n');
        }
        Files.writeString(new File(dir, "notes.txt").toPath(), sheets.toString(), StandardCharsets.UTF_8);
        System.out.print(sheets);
    }
}
