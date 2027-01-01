package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.sound.Hank;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * How far each game was watched on the big screen, for the whole house. Kept as one line, {@code id:play:quarter:done:behind:upto}
 * for each game, the one watched last at the end. Pure.
 */
public final class Seen {

    /** So many games are remembered: three weeks of them. */
    static final int KEPT = 60;
    /** Who has missed no more than so much of the game's clock, seconds, has seen that part. */
    private static final int LEAP = 5 * 60;

    /**
     * @param play    the play that was on when he stopped, empty when it was never on, or was watched to its end
     * @param quarter of that play
     * @param done    it was watched to its end once, and not only the end
     * @param behind  he was behind by choice in a game that was on
     * @param upto    everything up to this play was seen, whatever he looked at after it
     */
    public record Stop(String play, int quarter, boolean done, boolean behind, String upto) {
        public static final Stop NEVER = new Stop("", 0, false, false, "");
    }

    private final Map<String, Stop> games = new LinkedHashMap<>();

    /** Whatever can't be read is left out. */
    public static Seen parse(String text) {
        Seen out = new Seen();
        for (String one : (text == null ? "" : text).split(";")) {
            if (one.matches("\\d{1,15}:\\w{0,24}:\\d{1,2}:[01]:[01]:\\w{0,24}")) {
                String[] f = one.split(":", -1);
                out.put(f[0], new Stop(f[1], Integer.parseInt(f[2]), f[3].equals("1"), f[4].equals("1"), f[5]));
            }
        }
        return out;
    }

    public String text() {
        StringJoiner out = new StringJoiner(";");
        games.forEach((id, s) -> out.add(id + ":" + s.play + ":" + s.quarter + ":" + (s.done ? 1 : 0) + ":" + (s.behind ? 1 : 0) + ":" + s.upto));
        return out.toString();
    }

    public Stop of(String game) {
        return games.getOrDefault(game, Stop.NEVER);
    }

    /** The play at that place is on now. @return false when it was known already */
    public boolean at(String game, Tape t, int index, boolean behind) {
        Stop was = of(game);
        int upto = place(t, was.upto);
        upto = index > upto && near(t, upto, index) ? index : upto;
        Play p = t.plays().get(index);
        return put(game, new Stop(p.id(), p.quarter(), was.done, behind, id(t, upto)));
    }

    /** It is over, and he has seen the end. Was there a hole before it, he stopped where that begins. */
    public boolean end(String game, Tape t) {
        Stop was = of(game);
        int upto = place(t, was.upto);
        if (was.done && was.play.isEmpty() || near(t, upto, t.plays().size() - 1)) {
            return put(game, new Stop("", 0, true, false, ""));
        }
        return put(game, new Stop(id(t, upto), upto < 0 ? 0 : t.plays().get(upto).quarter(), was.done, false, id(t, upto)));
    }

    /** The place on the tape of the furthest play he had seen, or stopped at; -1 for none. */
    public static int furthest(Stop was, Tape t) {
        return Math.max(place(t, was.play), place(t, was.upto));
    }

    private static boolean near(Tape t, int from, int to) {
        return elapsed(t, to) - elapsed(t, from) <= LEAP;
    }

    /** Seconds of the game's clock since the kickoff; before the first play none. */
    private static int elapsed(Tape t, int i) {
        if (i < 0) {
            return 0;
        }
        Play p = t.plays().get(i);
        return p.quarter() <= 4 ? Math.max(0, p.quarter() * 900 - Hank.seconds(p)) : 3600 + Math.max(0, (p.quarter() - 4) * 600 - Hank.seconds(p));
    }

    private static int place(Tape t, String id) {
        for (int i = id.isEmpty() ? -1 : t.plays().size() - 1; i >= 0; i--) {
            if (t.plays().get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private static String id(Tape t, int i) {
        return i < 0 ? "" : t.plays().get(i).id();
    }

    /** The game watched last, or "". */
    public String last() {
        String last = "";
        for (String id : games.keySet()) {
            last = id;
        }
        return last;
    }

    private boolean put(String game, Stop s) {
        if (game.isEmpty() || s.equals(games.get(game)) && game.equals(last())) {
            return false;
        }
        games.remove(game);
        games.put(game, s);
        Iterator<String> oldest = games.keySet().iterator();
        while (games.size() > KEPT) {
            oldest.next();
            oldest.remove();
        }
        return true;
    }
}
