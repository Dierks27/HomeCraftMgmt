package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Tape.State;
import com.dierks.homecraft.football.remote.Tile.When;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Which games have a button on the remote, and in what order. Pure. */
public final class Guide {

    private static final long HOUR = 3_600_000L;
    /** A game past its kickoff that the feed still calls "not started" is waited for so long. */
    private static final long LATE = 6 * HOUR;
    /** Buttons to a page: four rows of three. */
    public static final int PAGE = 12;

    private Guide() {
    }

    /**
     * What is on, and what starts within the hour; then the finished ones, the newest first; then all that is still to come.
     *
     * @param lists the weeks' games, the newest list last: it knows best
     * @param days  a finished game older than that has no button
     */
    public static List<Tile> tiles(List<? extends Collection<Game>> lists, Seen seen, long now, int days) {
        Map<String, Game> games = new LinkedHashMap<>();
        lists.forEach(l -> l.forEach(g -> games.put(g.id(), g)));
        List<Tile> first = new ArrayList<>();
        List<Tile> over = new ArrayList<>();
        List<Tile> later = new ArrayList<>();
        for (Game g : games.values()) {
            Tile t = new Tile(g.id(), g.away(), g.home(), g.kickoff(), when(g.state()), Math.clamp(g.quarter(), 1, 4), seen.of(g.id()));
            switch (t.when()) {
                case LIVE -> first.add(t);
                case SOON -> {
                    if (g.kickoff() <= 0 || g.kickoff() > now + HOUR) {
                        later.add(t);
                    } else if (g.kickoff() > now - LATE) {
                        first.add(t);
                    }
                }
                case REPLAY -> {
                    if (g.kickoff() > now - days * 24 * HOUR) {
                        over.add(t);
                    }
                }
                case OFF -> {
                    if (g.kickoff() > now - 24 * HOUR) {
                        later.add(t);
                    }
                }
            }
        }
        first.sort(Comparator.comparing((Tile t) -> t.when() != When.LIVE).thenComparingLong(Tile::kickoff));
        over.sort(Comparator.comparingLong((Tile t) -> -t.kickoff()));
        later.sort(Comparator.comparingLong(t -> t.kickoff() <= 0 ? Long.MAX_VALUE : t.kickoff()));
        first.addAll(over);
        first.addAll(later);
        return first;
    }

    private static When when(State s) {
        return switch (s) {
            case ON -> When.LIVE;
            case BEFORE -> When.SOON;
            case OVER -> When.REPLAY;
            case OFF -> When.OFF;
        };
    }

    public static int pages(int buttons) {
        return Math.max(1, (buttons + PAGE - 1) / PAGE);
    }

    /** What lies on that page. */
    public static <T> List<T> page(List<T> all, int page) {
        int from = Math.min(all.size(), page * PAGE);
        return all.subList(from, Math.min(all.size(), from + PAGE));
    }

    /** The first slot of a page's button: rows 1 to 4, three slots wide. */
    public static int slot(int button) {
        return 9 + button / 3 * 9 + button % 3 * 3;
    }
}
