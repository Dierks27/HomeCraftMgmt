package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.Lineup;
import com.dierks.homecraft.football.feed.Man;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.show.Stance;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes the plays of a game ready one after the other, for each begins where the last one ended: where everybody stands, where
 * the ball lies, who they are and where the camera looks. Remembers how each one ended, so the next is there at once; what the
 * feed has changed since, and all after it, is made anew. For the background.
 */
final class Reel {

    /** How a play ended; {@code end} is null long before the one that is shown. */
    private record Kept(Play play, Stance stance, Man[] men, Picture.End end) {
    }

    private record Made(Show show, Cast cast) {
        Man[] last() {
            return cast.point();
        }
    }

    /** So many plays before the one that is shown it is worked out where the referees and the camera are; then they are right. */
    private static final int SETTLES = 3;

    /** The plays from {@link #first} on. */
    private final List<Kept> kept = new ArrayList<>();
    private int first;
    private String game = "";
    private Roster home;
    private Roster away;

    /**
     * The play at that place of the tape. The half before it is gone through from its kickoff; the first time for a game that
     * takes a moment.
     */
    synchronized Picture.Ready at(Tape t, int index, Roster home, Roster away) {
        List<Play> plays = t.plays();
        int from = index;
        while (from > 0 && half(plays.get(from - 1)) == half(plays.get(index))) {
            from--;
        }
        if (!game.equals(t.gameId()) || this.home != home || this.away != away || first != from) {
            kept.clear();
        }
        game = t.gameId();
        first = from;
        this.home = home;
        this.away = away;
        for (int i = from; i < Math.min(from + kept.size(), index); i++) {
            if (!kept.get(i - from).play.equals(plays.get(i))) {
                kept.subList(i - from, kept.size()).clear();
            }
        }
        if (index > from && index - from <= kept.size() && kept.get(index - from - 1).end == null) {
            kept.subList(Math.max(0, index - from - SETTLES), kept.size()).clear();
        }
        while (from + kept.size() < index) {
            int i = from + kept.size();
            Kept before = kept.isEmpty() ? null : kept.getLast();
            Play p = Roster.sure(plays.get(i), home, away);
            Made m = make(t, i, p, before);
            kept.add(new Kept(plays.get(i), m.show.end(), m.last(), i < index - SETTLES ? null
                    : Picture.End.of(p, m.show, before == null ? null : before.end)));
        }
        Kept before = index == from ? null : kept.get(index - from - 1);
        Play p = Roster.sure(plays.get(index), home, away);
        Made m = make(t, index, p, before);
        return Picture.ready(p, m.show, index == 0 ? 0 : plays.get(index - 1).homeScore(), index == 0 ? 0 : plays.get(index - 1).awayScore(),
                FootballTv.firstDown(t, index), m.cast, before == null ? null : before.end);
    }

    /** 0 and 1, and every overtime for itself: between them everybody goes in, and it begins anew. */
    private static int half(Play p) {
        return p.quarter() <= 4 ? (p.quarter() - 1) / 2 : p.quarter();
    }

    private Made make(Tape t, int i, Play p, Kept before) {
        Show show = Choreographer.show(p, before == null ? null : before.stance);
        Man[] was = before == null ? null : before.men;
        if (!p.kind().acted()) { // nobody moves, nobody changes
            return new Made(show, was == null ? Cast.NOBODY : Cast.of(was));
        }
        Frame f = new Frame();
        show.at(0, f);
        Man[] now = Lineup.of(t, i, false, home, away, f.role, f.named, was);
        Man[] point = now;
        if (show.extraAt() >= 0) {
            show.at(show.extraAt(), f);
            point = Lineup.of(t, i, true, home, away, f.role, f.named, now);
        }
        return new Made(show, new Cast(was == null ? now : was, now, point));
    }
}
