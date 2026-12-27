package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Cue;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;

/**
 * What is on the big screen: one play of a real game, shown again and again until somebody asks for another. Sits between the
 * feed, the choreographer and the stage; the only one who knows all three. Reading and working out are done in the background,
 * and picked up here on the main thread.
 *
 * <p>Nobody watching: the clock stands still and the screen is taken down.
 */
public final class FootballTv {

    /** The picture is drawn every so many ticks, and glides a tick longer, so that a late one is not seen. */
    static final int EVERY = 2;
    static final int GLIDE = 3;
    /** Seconds the last picture stays before the play begins again. */
    static final double REST = 4;
    /** How long a play may be looked for before we say so, ticks. */
    private static final int PATIENCE = 20 * 25;

    /** What was asked for. */
    private record Wish(String game, int play, String word) {
    }

    /** What the background made of it. */
    private record Made(Wish wish, Tape tape, int index, Picture picture, Picture.Ready ready, String trouble) {
    }

    private final Executor background;
    private final Logger log;
    private final Path saved;
    private FootballFeed feed;

    private Wish wish;
    private Consumer<String> tell = s -> {
    };
    private int waited;
    private boolean working;
    private volatile Made made;

    private Tape tape;
    private int index;
    private Picture picture;
    private Picture.Ready ready;
    private double at;
    private double next;
    private int ticks;
    private boolean fresh;
    private TvStage stage;

    /**
     * @param background anything but the main thread
     * @param saved      a folder with games kept as files, {@code <id>.json} or {@code .json.gz}; need not be there
     */
    public FootballTv(Executor background, Logger log, Path saved) {
        this.background = background;
        this.log = log;
        this.saved = saved;
    }

    private FootballFeed feed() {
        if (feed == null) {
            feed = new FootballFeed(background);
        }
        return feed;
    }

    // ---- asking for something ----------------------------------------------------------------------------------------

    /** This week's games, or those of a day ("20261227"). Asked for twice: the first time they may still be on their way. */
    public FootballFeed.Answer<List<Game>> games(String day) {
        return feed().games(day);
    }

    /**
     * Show a play of a game, again and again.
     *
     * @param play its place on the tape, from 1; 0 for the first one with players in it
     * @param word when not empty: the first play from there on whose sentence has it
     * @param tell what to say to whoever asked, now and when it is there
     */
    public void show(String game, int play, String word, Consumer<String> tell) {
        this.tell = tell;
        this.wish = new Wish(game, play, word.toLowerCase(Locale.ROOT));
        this.waited = 0;
        this.made = null;
    }

    /** The play after (1) or before (-1) the one that is on; only those with players in it. */
    public boolean step(int by, Consumer<String> tell) {
        if (tape == null) {
            return false;
        }
        for (int i = index + by; i >= 0 && i < tape.plays().size(); i += by) {
            if (tape.plays().get(i).kind().acted()) {
                show(tape.gameId(), i + 1, "", tell);
                return true;
            }
        }
        tell.accept(by > 0 ? "&7That was the last play of this game." : "&7That is the first play of this game.");
        return true;
    }

    public boolean on() {
        return ready != null;
    }

    public Tape tape() {
        return tape;
    }

    /** Which play is on, from 1. */
    public int number() {
        return index + 1;
    }

    /** Switched off: the wall is as it was. */
    public void stop() {
        wish = null;
        made = null;
        tape = null;
        picture = null;
        ready = null;
        down();
    }

    /** The plugin or the room stops. */
    public void close() {
        stop();
        if (feed != null) {
            feed.close();
            feed = null;
        }
    }

    private void down() {
        if (stage != null) {
            stage.remove();
            stage = null;
        }
    }

    /** How many entities it takes just now. */
    public int entities() {
        return stage == null ? 0 : stage.count();
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    /** A stage on a wall. */
    public interface Stages {
        /** @return null while it can't be put up (its chunk is not loaded) */
        TvStage make();
    }

    /**
     * Every tick on the main thread.
     *
     * @param watching who may see it and is there now
     */
    public void tick(Collection<? extends Player> watching, Stages stages) {
        look();
        if (ready == null || watching.isEmpty()) {
            down();
            return;
        }
        if (stage != null && !stage.alive()) {
            down();
        }
        if (stage == null) {
            stage = stages.make();
            if (stage == null) {
                return;
            }
            stage.raise(picture);
            fresh = true;
        }
        stage.viewers(watching);
        if (!fresh && ++ticks < EVERY) {
            return;
        }
        ticks = 0;
        if (fresh) {
            at = 0;
        } else {
            at += EVERY / 20.0;
            if (at > ready.show().length() + REST) {
                at = 0;
                fresh = true;
            }
        }
        boolean cut = fresh;
        for (Cue c : ready.show().cues()) {
            cut |= c.what() == Cue.What.CUT && c.t() > at - EVERY / 20.0 && c.t() <= at;
        }
        picture.at(at);
        stage.draw(picture, cut ? 0 : GLIDE);
        fresh = false;
    }

    /** Picks up what the background made, and keeps it looking while a game is still on its way. */
    private void look() {
        Made m = made;
        if (m != null) {
            made = null;
            working = false;
            if (m.wish == wish) {
                if (m.ready != null) {
                    boolean other = picture == null || tape == null || !tape.home().equals(m.tape.home()) || !tape.away().equals(m.tape.away());
                    tape = m.tape;
                    index = m.index;
                    if (other) {
                        picture = m.picture;
                        down();
                    }
                    picture.play(m.ready);
                    ready = m.ready;
                    fresh = true;
                    wish = null;
                    tell.accept(line());
                } else if (!m.trouble.isEmpty()) {
                    wish = null;
                    tell.accept(m.trouble);
                }
            }
        }
        if (wish == null || working) {
            return;
        }
        if (waited > 0 && waited++ % 10 != 0) {
            return;
        }
        waited++;
        if (waited > PATIENCE) {
            String why = feed == null ? "" : feed.trouble();
            tell.accept("&cThat game can't be reached just now." + (why.isEmpty() ? "" : " &7(" + why + ")"));
            wish = null;
            return;
        }
        Wish w = wish;
        FootballFeed from = feed();
        working = true;
        background.execute(() -> made = make(w, from));
    }

    private String line() {
        Play p = tape.plays().get(index);
        return "&a" + tape.away().name() + " at " + tape.home().name() + ", play " + (index + 1) + " of " + tape.plays().size() + " &7("
                + Picture.quarter(p.quarter()) + " " + p.clock() + ")";
    }

    /** In the background: the game from its file or from the feed, the play in it, its show and its picture. */
    private Made make(Wish w, FootballFeed from) {
        try {
            Tape t = kept(w.game);
            if (t == null) {
                FootballFeed.Answer<Tape> a = from.game(w.game);
                if (a.value() == null) {
                    return new Made(w, null, 0, null, null, "");
                }
                t = a.value();
            }
            int i = find(t, w.play - 1, w.word);
            if (i < 0) {
                return new Made(w, t, 0, null, null, t.plays().isEmpty() ? "&7That game has no plays yet." : "&7No such play in that game (it has "
                        + t.plays().size() + ").");
            }
            Play p = t.plays().get(i);
            Play before = i == 0 ? null : t.plays().get(i - 1);
            Picture.Ready r = Picture.ready(p, Choreographer.show(p, null), before == null ? 0 : before.homeScore(), before == null ? 0 : before.awayScore());
            return new Made(w, t, i, new Picture(t.home(), t.away()), r, "");
        } catch (Exception e) {
            log.log(Level.WARNING, "Football: could not show a play of game " + w.game, e);
            return new Made(w, null, 0, null, null, "&cThat play can't be shown (the server's log says why).");
        }
    }

    /** From {@code from} on the first play with players in it, or with the word in its sentence; -1 when there is none. */
    static int find(Tape t, int from, String word) {
        if (from >= 0 && word.isEmpty()) {
            return from < t.plays().size() ? from : -1;
        }
        for (int i = Math.max(0, from); i < t.plays().size(); i++) {
            Play p = t.plays().get(i);
            if (p.kind().acted() && (word.isEmpty() || p.text().toLowerCase(Locale.ROOT).contains(word)
                    || p.kind().name().toLowerCase(Locale.ROOT).replace('_', ' ').equals(word))) {
                return i;
            }
        }
        return -1;
    }

    private Tape kept(String id) throws IOException {
        for (String end : new String[]{".json.gz", ".json"}) {
            Path p = saved.resolve(id + end);
            if (Files.isRegularFile(p)) {
                try (InputStream raw = Files.newInputStream(p); InputStream in = end.endsWith("gz") ? new GZIPInputStream(raw) : raw) {
                    return GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        }
        return null;
    }
}
