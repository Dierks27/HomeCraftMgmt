package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.FootballFeed;

import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;

/**
 * The buttons of the football TV, for a command or a remote control; {@link FootballTv} is behind them. All on the main
 * thread, at any time: with nothing on, or where there is nothing to go to, they do nothing and say false.
 *
 * <p>After going back everything plays on from there by itself, in full, and catches up in the breaks. Nothing here but
 * {@link #rundown} ever knows more than the picture has shown.
 */
public interface Deck {

    /** Where a game begins. A game that is over has no LIVE: it begins at its kickoff; one that has not begun waits for it. */
    enum Start { LIVE, KICKOFF, PLAY }

    /** How far: MINUTES of the game's clock. BIG: the big plays ({@link #big}), SCORE: only those with points. START: the kickoff, or all the way on. */
    enum By { PLAY, MINUTES, QUARTER, SCORE, BIG, START }

    /**
     * What the TV does just now.
     *
     * @param game    the feed's id, or ""
     * @param live    as it happens: neither a finished game nor behind by choice
     * @param replay  a finished game
     * @param rewound he went back and has not caught up yet
     * @param behind  whole minutes of the game's clock behind what was played; 0 in a finished game
     * @param quarter of the play that is on, 0 before the first
     */
    record Status(String game, boolean live, boolean replay, boolean rewound, int behind, boolean paused, int quarter, String clock) {
    }

    /**
     * Put a whole game on.
     *
     * @param play with {@link Start#PLAY}: the play's id, from {@link #rundown} or {@link #big}; else ""
     * @param tell what to say to whoever asked, now and when it is there; legacy colour codes
     */
    void start(String game, Start where, String play, ZoneId zone, Consumer<String> tell);

    /** @param minutes only for {@link By#MINUTES}. @return false when there is nothing before it */
    boolean back(By by, int minutes);

    /** @return false when nothing is ahead of it that was played already */
    boolean forward(By by, int minutes);

    /** Go to that play and on from there. */
    boolean from(String play);

    /** As it is now, two plays back; a finished game: to where he was before he went back. */
    boolean goLive();

    /** How many scores were played while nobody was in the room, or before he came in; who scored is not told. */
    int missed();

    /** Those scores one after the other, and then live. */
    boolean seeMissed();

    /** Stop or go on. A live game that was stopped is behind by choice afterwards. */
    boolean pause(boolean stop);

    Status status();

    /** The big plays shown so far of the game that is on, newest first. */
    List<Mark> big();

    /** All plays shown so far of a quarter (5 and more: overtime), in order. */
    List<Mark> plays(int quarter);

    /**
     * The big plays of any game, whatever was seen of it, in order: for a page one opens knowing that it spoils. {@code value} null: still on
     * its way, ask again.
     */
    FootballFeed.Answer<List<Mark>> rundown(String game);
}
