package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Moment;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;

/**
 * What is on the big screen: a whole game, followed by itself ({@link LiveShow}), or one play of a real game, shown again and
 * again until somebody asks for another. Sits between the
 * feed, the choreographer and the stage; the only one who knows all three. Reading and working out are done in the background,
 * and picked up here on the main thread.
 *
 * <p>Nobody watching: the clock stands still, the screen is taken down and it is silent.
 */
public final class FootballTv implements Deck {

    /** The picture is drawn every so many ticks, and glides a tick longer, so that a late one is not seen. */
    static final int EVERY = 2;
    static final int GLIDE = 3;
    /** Seconds the last picture stays before the play begins again. */
    static final double REST = 4;
    /** And in a timeout: the wave goes round. */
    private static final double BREAK = 10;
    /** Seconds everybody stands still before it begins: in a break, and before they walk. */
    static final double LEAD = 1.2;
    private static final double LEAD_WALK = 0.4;
    /** How long a play may be looked for before we say so, ticks. */
    static final int PATIENCE = 20 * 25;
    /** How long a newer play of a game that is on may be looked for: one read of the feed. */
    private static final int A_MOMENT = 20 * 4;

    /**
     * What was asked for.
     *
     * @param when when not null: the play nearest to that moment of the game
     * @param from when not empty: the play (its id) to go on from, {@code by} plays on or back
     */
    private record Wish(String game, int play, String word, Moment when, String from, int by) {
    }

    /**
     * What the background made of it.
     *
     * @param trouble what to say when there is nothing to show; empty: the game is still on its way
     * @param maybe   there may be more in a moment: say it only when there is not
     * @param whole   both teams' rosters were there; else the men have no numbers yet
     */
    private record Made(Wish wish, Tape tape, int index, Picture picture, Picture.Ready ready, boolean whole, String trouble, boolean maybe) {
        static Made nothing(Wish wish, Tape tape, String trouble, boolean maybe) {
            return new Made(wish, tape, 0, null, null, false, trouble, maybe);
        }
    }

    /** Who plays for a team; the answer's value is null while it is on its way. */
    interface Rosters {
        FootballFeed.Answer<Roster> of(FootballFeed feed, Team team);
    }

    private final Executor background;
    private final Logger log;
    private final Path saved;
    private final Rosters rosters;
    private final Sounds sounds;
    private final Reel reel = new Reel();
    /** What time it is; a test has its own. */
    LongSupplier clock = System::currentTimeMillis;
    private FootballFeed feed;
    /** The light and weather asked for, or null: as it was when the game began. */
    private Sky sky;

    private Wish wish;
    private Consumer<String> tell = s -> {
    };
    private int waited;
    /** So long there is nothing yet of the game that is followed. */
    private int missing;
    /** Somebody in the background is at it; what comes of it always comes back through {@link #made}, wanted or not. */
    private boolean working;
    private volatile Made made;

    /** The game that is on as it was asked for: a file may be called anything. */
    private String game;
    private Tape tape;
    private int index;
    private Picture picture;
    private Picture.Ready ready;
    private boolean whole;
    private double at;
    private double next;
    private int ticks;
    private boolean fresh;
    /** It goes on from the play before in a game that is on: then one sees all of it, how the ball is brought and they gather. */
    private boolean goesOn;
    private Screen stage;
    /** The other stages that show the same moment. */
    private final List<Side> sides = new ArrayList<>();
    /** Was it on one of them a tick ago? */
    private boolean elsewhere;
    /** Follows a whole game by itself; null while single plays are shown. */
    private LiveShow live;
    private FeedNews news;
    /** How many times this play was begun, and whether it is only made anew with its numbers. */
    private int round;
    private boolean again;
    /** Somebody has heard something of it: he must be told when it is over. */
    private boolean heard;
    /** Of a game that goes on by itself: the scene the loudspeaker knows of, and whether it knows that nobody plays now. */
    private Show told;
    private boolean rests;
    /** The banner it has heard coming, and whether it has heard it go. */
    private Wipe swept;
    private boolean gone;

    /**
     * @param background anything but the main thread
     * @param saved      a folder with games kept as files, {@code <id>.json} or {@code .json.gz}; need not be there
     */
    public FootballTv(Executor background, Logger log, Path saved, Sounds sounds) {
        this(background, log, saved, sounds, null);
    }

    /** @param rosters null: the feed's */
    FootballTv(Executor background, Logger log, Path saved, Sounds sounds, Rosters rosters) {
        this.background = background;
        this.log = log;
        this.saved = saved;
        this.sounds = sounds;
        this.rosters = rosters != null ? rosters : FootballFeed::roster;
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

    /** The games of the week before this one; the same. */
    public FootballFeed.Answer<List<Game>> lastWeek() {
        return feed().lastWeek();
    }

    /** The id of the first play of a quarter of any game, for {@link Deck.Start#PLAY}; "" when it has none yet, null while the game is on its way. */
    public String opening(String id, int quarter) {
        Tape t = live != null && id.equals(game) ? live.tape() : null;
        t = t != null ? t : feed().game(id).value();
        return t == null ? null : t.plays().stream().filter(p -> p.quarter() == quarter && p.kind().acted()).map(Play::id).findFirst().orElse("");
    }

    /**
     * Show a play of a game, again and again.
     *
     * @param play its place on the tape, from 1; 0 for the first one with players in it
     * @param word when not empty: the first play from there on whose sentence has it
     * @param tell what to say to whoever asked, now and when it is there
     */
    public void show(String game, int play, String word, Consumer<String> tell) {
        want(new Wish(game, play, word.toLowerCase(Locale.ROOT), null, "", 0), tell);
    }

    /** Show the play that was on at that moment of the game, again and again. */
    public void show(String game, Moment when, Consumer<String> tell) {
        want(new Wish(game, 0, "", when, "", 0), tell);
    }

    /** Is that list as new as it can be, and not still yesterday's? */
    public boolean fresh(String day) {
        return feed().fresh(day);
    }

    /** The light and the weather from now on; null for the hour the game was played at. */
    public void sky(Sky wanted) {
        sky = wanted;
        light();
    }

    private void light() {
        if (picture != null && tape != null) {
            picture.sky(sky());
        }
    }

    /**
     * From now on that game, by itself: from before its kickoff to the final whistle, or a finished one from its kickoff.
     *
     * @param again it was on before the server went down
     * @param place in a finished game: go on after the play with that id; empty: from the kickoff
     */
    public void watch(String game, ZoneId zone, boolean again, String place, Consumer<String> tell) {
        try {
            FeedNews from = FeedNews.of(game, saved, feed(), background, team -> {
                try {
                    return roster(feed(), team);
                } catch (IOException e) {
                    return Roster.NOBODY;
                }
            }, clock);
            stop();
            this.tell = tell;
            this.game = game;
            missing = 0;
            news = from;
            live = new LiveShow(from, background, zone, again, line -> log.log(line.startsWith("TROUBLE") ? Level.WARNING : Level.FINE, "Football: " + line));
            live.place(place);
        } catch (IOException | RuntimeException e) {
            log.log(Level.WARNING, "Football: could not follow game " + game, e);
            tell.accept("&cThat game can't be shown (the server's log says why).");
        }
    }

    /** What follows a game by itself, or null. */
    public LiveShow live() {
        return live;
    }

    // ---- the buttons -------------------------------------------------------------------------------------------------

    @Override
    public void start(String game, Start where, String play, ZoneId zone, Consumer<String> tell) {
        watch(game, zone, false, "", tell);
        if (live != null) {
            live.start(where, play);
        }
    }

    @Override
    public boolean back(By by, int minutes) {
        return live == null ? by == By.PLAY && step(-1, tell) : went(live.back(by, minutes));
    }

    @Override
    public boolean forward(By by, int minutes) {
        return live == null ? by == By.PLAY && step(1, tell) : went(live.forward(by, minutes));
    }

    @Override
    public boolean from(String play) {
        return live != null && went(live.from(play));
    }

    @Override
    public boolean goLive() {
        return live != null && went(live.live());
    }

    @Override
    public int missed() {
        return live == null ? 0 : live.missed();
    }

    @Override
    public boolean seeMissed() {
        return live != null && went(live.seeMissed());
    }

    /** What sounds of the play he left is over. */
    private boolean went(boolean yes) {
        if (yes) {
            sounds.cut();
        }
        return yes;
    }

    @Override
    public boolean pause(boolean stop) {
        if (live == null || live.paused() == stop) {
            return false;
        }
        live.pause(stop);
        return live.paused() == stop;
    }

    @Override
    public Status status() {
        Play p = tape == null || live != null && live.index() < 0 ? null : tape.plays().get(index);
        boolean now = live != null && live.tape() != null;
        return new Status(on() ? game : "", now && !live.replay() && !live.rewound(), now && live.replay(), now && live.rewound(), now ? live.behind() : 0,
                live != null && live.paused(), p == null ? 0 : p.quarter(), p == null ? "" : p.clock());
    }

    @Override
    public List<Mark> big() {
        List<Mark> out = new ArrayList<>();
        for (int i = live == null ? -1 : live.furthest(); i >= 0; i--) {
            if (Marks.big(live.tape(), i)) {
                out.add(Marks.mark(live.tape(), i, true));
            }
        }
        return out;
    }

    @Override
    public List<Mark> plays(int quarter) {
        List<Mark> out = new ArrayList<>();
        for (int i = 0; live != null && i <= live.furthest(); i++) {
            Play p = live.tape().plays().get(i);
            if (p.quarter() == quarter && p.kind().acted()) {
                out.add(Marks.mark(live.tape(), i, true));
            }
        }
        return out;
    }

    @Override
    public FootballFeed.Answer<List<Mark>> rundown(String id) {
        boolean on = live != null && id.equals(game) && live.tape() != null;
        FootballFeed.Answer<Tape> a = on ? news.game() : feed().game(id);
        Tape t = on ? live.tape() : a.value();
        List<Mark> out = new ArrayList<>();
        for (int i = 0; t != null && i < t.plays().size(); i++) {
            if (Marks.big(t, i)) {
                out.add(Marks.mark(t, i, on && i <= live.furthest()));
            }
        }
        return new FootballFeed.Answer<>(t == null ? null : out, a.mood(), a.words(), a.readAt());
    }

    private void leave() {
        if (live == null) {
            return;
        }
        live = null;
        told = null;
        sounds.murmur(1);
        sounds.pace(1);
        news.close();
        news = null;
        if (picture != null) {
            picture.card(null);
            picture.badge(null);
            picture.empty(false);
            picture.lively(false);
            picture.timeouts(null);
            picture.wipe(null);
        }
    }

    /**
     * What is still being made for an older wish is thrown away by {@link #look}, which must see it come back. A game that goes
     * on by itself does so until what was asked for is there: a slip of the pen does not end the evening.
     */
    private void want(Wish what, Consumer<String> tell) {
        this.tell = tell;
        this.wish = what;
        this.waited = 0;
    }

    /** The play after (1) or before (-1) the one that is on; only those with players in it, and timeouts and quarter breaks. */
    public boolean step(int by, Consumer<String> tell) {
        if (live != null) {
            boolean went = by > 0 && live.skip() || (by > 0 ? live.rewound() && forward(By.PLAY, 0) : back(By.PLAY, 0));
            tell.accept(went ? by > 0 ? "&aOn to the next play." : "&aA play back." : "&7It goes on by itself, there is nothing to press.");
            return true;
        }
        if (tape == null) {
            return false;
        }
        want(new Wish(game, index + 1, "", null, tape.plays().get(index).id(), by), tell);
        return true;
    }

    public boolean on() {
        return live != null || ready != null;
    }

    public Tape tape() {
        return tape;
    }

    /** Is it that game (the short codes of its teams, however somebody spells them)? */
    public boolean shows(String away, String home) {
        return tape != null && tape.away().is(away) && tape.home().is(home);
    }

    /** Which play is on, from 1. */
    public int number() {
        return index + 1;
    }

    /** Switched off: the wall is as it was. */
    public void stop() {
        leave();
        wish = null;
        tape = null;
        picture = null;
        ready = null;
        allDown();
        silence();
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

    private void allDown() {
        down();
        elsewhere = false;
        sides.forEach(this::down);
    }

    // ---- other stages beside the big screen -----------------------------------------------------------------------------

    /** One of them, and for how many ticks it is left alone after something went wrong with it. */
    private static final class Side {
        final Beside stage;
        Collection<? extends Player> now = List.of();
        int rests;
        /** What went wrong the last time: the same is told once. */
        String trouble = "";

        Side(Beside stage) {
            this.stage = stage;
        }
    }

    /** So long a stage that failed is left alone, ticks. */
    static final int RESTS = 20 * 60;

    /** From now on that stage shows the same moment as the big screen, for whoever looks at it. Told once, when it is made. */
    public void beside(Beside other) {
        sides.add(new Side(other));
    }

    /** The light over the field just now. */
    public Sky sky() {
        return sky != null ? sky : tape == null ? Sky.DAY : Sky.at(tape.kickoff());
    }

    /** Is there a moment of a game to be shown, on whatever stage? */
    public boolean running() {
        return ready != null;
    }

    private void down(Side s) {
        s.now = List.of();
        try {
            s.stage.down();
        } catch (RuntimeException | LinkageError e) {
            fails(s, e);
        }
    }

    /** Only that stage goes dark, and it is tried again in a while: the game and the big screen go on. */
    private void fails(Side s, Throwable e) {
        boolean first = s.rests == 0;
        s.rests = RESTS;
        s.now = List.of();
        if (!s.trouble.equals(String.valueOf(e))) {
            s.trouble = String.valueOf(e);
            log.log(Level.WARNING, "Football: " + s.stage.getClass().getSimpleName() + " could not show the game and is left out; it is tried again every minute", e);
        }
        if (first) {
            try {
                s.stage.down();
            } catch (RuntimeException | LinkageError worse) {
                log.log(Level.FINE, "Football: and it could not be taken down", worse);
            }
        }
    }

    /** Who looks at the other stages: they hear it too. */
    private Collection<? extends Player> lookOn(Collection<? extends Player> screen) {
        if (sides.isEmpty()) {
            return screen;
        }
        Collection<Player> all = Collections.newSetFromMap(new IdentityHashMap<>()); // each of them once
        all.addAll(screen);
        for (Side s : sides) {
            if (s.rests > 0) {
                s.rests--;
                continue;
            }
            try {
                s.now = s.stage.watching();
                all.addAll(s.now);
            } catch (RuntimeException | LinkageError e) {
                fails(s, e);
            }
        }
        return all;
    }

    private void drawBeside(int glide) {
        for (Side s : sides) {
            if (s.now.isEmpty()) {
                continue;
            }
            try {
                s.stage.draw(picture, glide);
            } catch (RuntimeException | LinkageError e) {
                fails(s, e);
            }
        }
    }

    private void silence() {
        if (heard) {
            sounds.hear(List.of(), null);
            heard = false;
        }
        told = null;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    /** A stage on a wall. */
    public interface Stages {
        /** @return null while it can't be put up (its chunk is not loaded) */
        Screen make();

        /** Where it would hang, for whoever hears the game while nobody is before the screen; null: nowhere. */
        default TvStage.Wall wall() {
            return null;
        }
    }

    /**
     * Every tick on the main thread.
     *
     * @param watching who may see the big screen and is there now; who looks at the stages {@link #beside} it they tell themselves
     */
    public void tick(Collection<? extends Player> watching, Stages stages) {
        Collection<? extends Player> all = lookOn(watching);
        if (live != null) {
            follow(!all.isEmpty());
        }
        if (live == null || wish != null) {
            look();
        }
        if (ready == null || all.isEmpty()) {
            allDown();
            silence();
            return;
        }
        boolean lost = stage != null && !stage.alive(); // somebody took the screen away: the play goes on where it was
        if (lost || watching.isEmpty()) {
            down();
        }
        boolean raised = false;
        if (stage == null && !watching.isEmpty()) {
            stage = stages.make();
            if (stage != null) {
                stage.raise(picture);
                raised = true;
                fresh |= !lost && !elsewhere;
            }
        }
        boolean others = false;
        for (Side s : sides) {
            if (!s.now.isEmpty()) {
                others = true;
            } else if (s.rests == 0) {
                down(s);
            }
        }
        if (stage == null && !others) {
            silence();
            return;
        }
        fresh |= stage == null && !elsewhere && !heard; // nobody was there, and whoever comes looks at another stage
        elsewhere = others;
        if (stage != null) {
            stage.viewers(watching);
        }
        TvStage.Wall wall = stage != null ? stage.wall() : stages.wall();
        if (wall != null) {
            heard = true;
            sounds.hear(all, wall);
        } else {
            silence();
        }
        if (!fresh && ++ticks < EVERY && !lost && !raised) {
            return;
        }
        double gone = ticks / 20.0;
        ticks = 0;
        boolean cut = fresh || lost;
        if (live != null) {
            tell();
            at = live.at();
            cut |= live.cut();
            picture.card(live.card());
            picture.badge(live.badge());
            picture.empty(live.empty());
            picture.lively(true);
            picture.timeouts(live.timeouts());
            picture.wipe(live.wipe());
            whoosh(live.wipe());
        } else if (!fresh) {
            at += gone;
            if (at > ready.show().length() + (rests() ? BREAK : REST)) {
                fresh = true;
                goesOn = false;
                numbers();
            }
        }
        if (fresh && live == null) {
            // A play alone, or once more, begins where they break the huddle.
            double breaks = ready.show().breaksAt();
            at = !ready.play().kind().acted() ? -LEAD : goesOn || breaks <= 0 ? -LEAD_WALK : breaks;
            round += again ? 0 : 1;
            again = false;
            at = sounds.begins(tape, index, ready.show(), at, round); // a little earlier when he needs the time before the snap
        }
        cut |= fresh;
        for (Cue c : ready.show().cues()) {
            cut |= c.what() == Cue.What.CUT && c.t() > at - EVERY / 20.0 && c.t() <= at;
        }
        sounds.at(at);
        picture.caption(sounds.words());
        picture.at(at);
        if (stage != null) {
            stage.draw(picture, cut || raised ? 0 : GLIDE);
        }
        drawBeside(cut ? 0 : GLIDE);
        fresh = false;
    }

    /** What the loudspeaker must know of a game that goes on by itself: only what is on the screen now, each scene once. */
    private void tell() {
        sounds.murmur(live.murmur());
        sounds.pace(live.paused() ? 0 : live.pace());
        Show now = ready.show();
        if (now == told && rests == live.waits()) {
            return;
        }
        boolean late = now != told && live.at() > live.began() + 1; // nobody was there when it came on
        told = now;
        rests = live.waits();
        double from = live.at();
        if (live.ended() && !late) {
            sounds.ends(tape);
        } else if (rests) {
            sounds.waits(tape, live.ended() || live.again() ? -1 : live.index(), from);
        } else if (late) {
            sounds.joins(tape, index, now, from);
        } else {
            double at = sounds.begins(tape, index, now, from, 1);
            live.hold(now.snapAt() > from ? from - at : 0); // an extra point alone, or a break, needs no quiet
        }
    }

    /** It is heard as it comes, and softer as it goes. */
    private void whoosh(Wipe now) {
        if (now != null && now != swept) {
            gone = false;
            sounds.whoosh(0.7);
        } else if (now != null && now.going() && !gone) {
            gone = true;
            sounds.whoosh(0.45);
        }
        swept = now;
    }

    /** The game goes on, whether its picture is up or not. */
    private void follow(boolean watched) {
        live.tick(1 / 20.0, watched);
        Picture.Ready now = live.ready();
        if (now == null) {
            if (watched && ++missing == PATIENCE) { // with nobody there it waits, and nothing is wrong
                log.warning("Football: game " + game + " can't be reached so far: " + news.trouble());
                tell.accept("&cThat game can't be reached just now. &7It is tried again by itself.");
            }
            return;
        }
        if (tape == null) {
            tell.accept("&a" + live.tape().away().name() + " at " + live.tape().home().name() + ": "
                    + begins(live.tape(), live.index(), live.heading(), live.replay()));
        }
        tape = live.tape();
        index = Math.max(0, live.index());
        if (picture == null) {
            picture = new Picture(tape.home(), tape.away());
            light();
        }
        if (now != ready) {
            ready = now;
            picture.play(now);
        }
    }

    /** Where a game begins, for whoever asked for it. */
    static String begins(Tape t, int index, String heading, boolean replay) {
        boolean first = t.plays().stream().limit(Math.max(0, index)).noneMatch(p -> p.kind().acted());
        return heading.isEmpty() ? replay ? "the whole game from its kickoff." : "from now on it runs by itself."
                : first ? replay ? "the whole game from its kickoff." : "from its kickoff; it catches up in the breaks." : "on from " + heading + ".";
    }

    private boolean rests() {
        return isBreak(ready.play());
    }

    static boolean isBreak(Play p) {
        return p.kind() == Play.Kind.TIMEOUT || p.kind() == Play.Kind.PERIOD;
    }

    /** The play is on without numbers, and by now both teams' rosters are there: the same play again, whole. */
    private void numbers() {
        if (!whole && wish == null && !working && rosters.of(feed(), tape.home()).value() != null && rosters.of(feed(), tape.away()).value() != null) {
            want(new Wish(game, index + 1, "", null, tape.plays().get(index).id(), 0), s -> {
            });
        }
    }

    /** Picks up what the background made, and keeps it looking while a game is still on its way. */
    private void look() {
        Made m = made;
        if (m != null) {
            made = null;
            working = false;
            if (m.wish == wish) {
                if (m.ready != null) {
                    boolean followed = live != null;
                    leave();
                    boolean numbers = m.wish.by == 0 && !m.wish.from.isEmpty();
                    boolean same = !followed && tape != null && tape.gameId().equals(m.tape.gameId()) && tape.plays().get(index).id().equals(m.tape.plays().get(m.index).id());
                    if (!same) {
                        round = 0;
                    }
                    again = numbers && same && round > 0;
                    if (m.wish.by <= 0) {
                        sounds.cut();
                    }
                    boolean other = picture == null || tape == null || !tape.home().equals(m.tape.home()) || !tape.away().equals(m.tape.away());
                    game = m.wish.game;
                    tape = m.tape;
                    index = m.index;
                    goesOn = m.wish.by > 0 && m.tape.state() == Tape.State.ON;
                    if (other) {
                        picture = m.picture;
                        down();
                    }
                    light();
                    picture.play(m.ready);
                    whole = m.whole;
                    ready = m.ready;
                    fresh = true;
                    boolean byClock = wish.when != null;
                    wish = null;
                    tell.accept(line());
                    if (byClock && sameClock(tape, index)) {
                        tell.accept("&7The play after it has the same clock: &e/hcm games clubhouse football next");
                    }
                } else if (!m.trouble.isEmpty() && (!m.maybe || waited > A_MOMENT)) {
                    wish = null;
                    tell.accept(m.trouble);
                }
            }
        }
        if (wish == null) {
            return;
        }
        if (++waited > PATIENCE) {
            String why = feed == null ? "" : feed.trouble();
            log.warning("Football: game " + wish.game + " can't be reached" + (why.isEmpty() ? "." : ": " + why));
            tell.accept("&cThat game can't be reached just now. &7Try again in a little while.");
            wish = null;
            return;
        }
        if (working || waited % 10 != 1) {
            return;
        }
        Wish w = wish;
        FootballFeed from = feed();
        boolean late = waited > A_MOMENT;
        working = true;
        try {
            background.execute(() -> made = make(w, from, late));
        } catch (RuntimeException e) { // the server is going down
            working = false;
        }
    }

    /** Is there another play with players in it at the same moment of the game right after this one, as a kickoff after a touchdown? */
    static boolean sameClock(Tape t, int i) {
        Play p = t.plays().get(i);
        int next = beside(t, p.id(), i, 1);
        return next >= 0 && t.plays().get(next).kind().acted() && t.plays().get(next).quarter() == p.quarter() && t.plays().get(next).clock().equals(p.clock());
    }

    private String line() {
        Play p = tape.plays().get(index);
        return "&a" + tape.away().name() + " at " + tape.home().name() + ", play " + (index + 1) + " of " + tape.plays().size() + " &7("
                + Picture.quarter(p.quarter()) + " " + p.clock() + ")";
    }

    /**
     * In the background: the game from its file or from the feed, the play in it, its show and its picture.
     *
     * @param late don't wait for the rosters any more
     */
    private Made make(Wish w, FootballFeed from, boolean late) {
        try {
            Tape t = kept(w.game);
            if (t == null) {
                FootballFeed.Answer<Tape> a = from.game(w.game);
                if (a.value() == null) {
                    return Made.nothing(w, null, "", false);
                }
                t = a.value();
            }
            int i = w.when != null ? w.when.nearest(t) : w.by != 0 ? beside(t, w.from, w.play - 1, w.by)
                    : w.from.isEmpty() ? find(t, w.play - 1, w.word) : place(t, w.from, w.play - 1);
            if (i < 0 && w.by != 0) {
                boolean on = w.by > 0 && t.state() == Tape.State.ON;
                return Made.nothing(w, t, on ? "&7No newer play yet. Try again in a little while."
                        : w.by > 0 ? "&7That was the last play of this game." : "&7That is the first play of this game.", on);
            }
            if (i < 0) {
                return Made.nothing(w, t, t.plays().isEmpty() ? "&7That game has no plays yet." : w.when != null
                        ? "&7That game has no plays in that quarter." : "&7No such play in that game (it has " + t.plays().size() + ").", false);
            }
            Roster home = roster(from, t.home());
            Roster away = roster(from, t.away());
            if ((home == null || away == null) && !late) {
                return Made.nothing(w, t, "", false);
            }
            FootballArt.prepare();
            Picture.Ready r = reel.at(t, i, home == null ? Roster.NOBODY : home, away == null ? Roster.NOBODY : away);
            return new Made(w, t, i, new Picture(t.home(), t.away()), r, home != null && away != null, "", false);
        } catch (Throwable e) { // whatever it was: something must come back, or nobody ever looks again
            log.log(Level.WARNING, "Football: could not show a play of game " + w.game, e);
            return Made.nothing(w, null, "&cThat play can't be shown (the server's log says why).", false);
        }
    }

    /** From its file, {@code roster_<team>.json}, or from the feed; null while it is on its way or can't be read. */
    private Roster roster(FootballFeed from, Team team) throws IOException {
        String file = team.id().matches("\\d{1,6}") ? file("roster_" + team.id()) : null;
        if (file == null) {
            return rosters.of(from, team).value();
        }
        if (!read.containsKey(team.id())) {
            read.put(team.id(), GameReader.roster(file));
        }
        return read.get(team.id());
    }

    private final Map<String, Roster> read = new ConcurrentHashMap<>();

    /** From {@code from} on the first play with players in it, or with the word in its sentence; -1 when there is none. */
    static int find(Tape t, int from, String word) {
        if (from >= 0 && word.isEmpty()) {
            return from < t.plays().size() ? from : -1;
        }
        for (int i = Math.max(0, from); i < t.plays().size(); i++) {
            Play p = t.plays().get(i);
            if ((p.kind().acted() || !word.isEmpty() && isBreak(p)) && (word.isEmpty() || p.text().toLowerCase(Locale.ROOT).contains(word)
                    || p.kind().name().toLowerCase(Locale.ROOT).replace('_', ' ').equals(word))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The next play with players in it after (1) or before (-1) the one with that id, or -1. Found by its id, for the list may
     * have changed; when that play was taken back, from its old place on.
     */
    static int beside(Tape t, String id, int place, int by) {
        int at = place(t, id, Math.min(by > 0 ? place - 1 : place, t.plays().size())); // what stands there now is new
        for (int i = at + by; i >= 0 && i < t.plays().size(); i += by) {
            if (t.plays().get(i).kind().acted() || isBreak(t.plays().get(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Where the play with that id is, or {@code otherwise}. */
    private static int place(Tape t, String id, int otherwise) {
        for (int i = 0; i < t.plays().size(); i++) {
            if (t.plays().get(i).id().equals(id)) {
                return i;
            }
        }
        return otherwise;
    }

    /** Did that play win a new first down? The next play knows best; when there is none yet, the yards do. */
    static boolean firstDown(Tape t, int i) {
        Play p = t.plays().get(i);
        if (p.down() < 1 || !p.kind().acted() || p.td() != Play.Side.NONE || p.turnover() || p.safety()
                || p.kind() == Play.Kind.PUNT || p.kind() == Play.Kind.FIELD_GOAL) {
            return false;
        }
        for (int j = i + 1; j < t.plays().size(); j++) {
            Play n = t.plays().get(j);
            if (n.kind().acted() || n.kind() == Play.Kind.PENALTY) {
                return n.down() == 1 && n.offense() == p.offense() && (n.quarter() - 1) / 2 == (p.quarter() - 1) / 2;
            }
        }
        return (p.x1() - p.x0()) * p.offense().way() >= p.togo() && !p.text().contains("Penalty");
    }

    private Tape kept(String id) throws IOException {
        String file = file(id);
        return file == null ? null : GameReader.game(file);
    }

    private String file(String id) throws IOException {
        for (String end : new String[]{".json.gz", ".json"}) {
            Path p = saved.resolve(id + end);
            if (Files.isRegularFile(p)) {
                try (InputStream raw = Files.newInputStream(p); InputStream in = end.endsWith("gz") ? new GZIPInputStream(raw) : raw) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return null;
    }
}
