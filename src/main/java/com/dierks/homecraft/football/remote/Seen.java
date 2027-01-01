package com.dierks.homecraft.football.remote;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * How far each game was watched on the big screen, for the whole house. Kept as one line, {@code id:play:quarter:done} for each
 * game, the one watched last at the end. Pure.
 */
public final class Seen {

    /** So many games are remembered: three weeks of them. */
    static final int KEPT = 60;

    /**
     * @param play    the last play that was on, empty when it was never on, or was watched to its end
     * @param quarter of that play
     * @param done    it was watched to its end once
     */
    public record Stop(String play, int quarter, boolean done) {
        public static final Stop NEVER = new Stop("", 0, false);
    }

    private final Map<String, Stop> games = new LinkedHashMap<>();

    /** Whatever can't be read is left out. */
    public static Seen parse(String text) {
        Seen out = new Seen();
        for (String one : (text == null ? "" : text).split(";")) {
            if (one.matches("\\d{1,15}:\\w{0,24}:\\d{1,2}:[01]")) {
                String[] f = one.split(":");
                out.put(f[0], new Stop(f[1], Integer.parseInt(f[2]), f[3].equals("1")));
            }
        }
        return out;
    }

    public String text() {
        StringJoiner out = new StringJoiner(";");
        games.forEach((id, s) -> out.add(id + ":" + s.play + ":" + s.quarter + ":" + (s.done ? 1 : 0)));
        return out.toString();
    }

    public Stop of(String game) {
        return games.getOrDefault(game, Stop.NEVER);
    }

    /** That play is on now. @return false when it was known already */
    public boolean at(String game, String play, int quarter) {
        return put(game, new Stop(play, quarter, of(game).done));
    }

    /** It is over, and he has seen the end. */
    public boolean end(String game) {
        return put(game, new Stop("", 0, true));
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
