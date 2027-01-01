package com.dierks.homecraft.football.sound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * What Hank remembers: which plays were on tonight, how long he has been quiet, and when he said what, this evening and the ones
 * before. Pure; written down as one line ({@link #text()}), so that a restart does not make him start over.
 */
public final class Evening {

    /** With nobody in there for so long it is another evening. */
    static final long APART = 3 * 60 * 60_000L;
    private static final int PLAYS_KEPT = 800;
    private static final int LAST = 200;

    private long last;
    private long seed;
    /** Plays shown for the first time since the beginning of time, and when this evening began. */
    private int count;
    private int began;
    /** Plays shown for the first time since he last spoke. */
    private int quiet;
    private int whistled = -1000;
    private int greeted = -1000;
    private String game = "";
    private final Set<String> seen = new LinkedHashSet<>();
    /** Clip and the play count when he said it, the longest ago first. */
    private final LinkedHashMap<String, Integer> said = new LinkedHashMap<>();
    /** Touchdowns called by team in the game that is on. */
    private final Map<String, Integer> scored = new HashMap<>();
    /** How it was before he last opened his mouth; {@code count} is when that was. */
    private record Before(String clip, Integer when, int count, int quiet, int whistled, int greeted) {
    }

    private Before before;

    /** Somebody is watching now; true when a new evening begins with it. */
    public boolean watched(long now) {
        boolean anew = last == 0 || now - last > APART;
        last = now;
        if (anew) {
            seed = now;
            began = count;
            quiet = 0;
            game = "";
            seen.clear();
            scored.clear();
        }
        return anew;
    }

    /** A play goes on the screen. @return false when it was on tonight already: then he has nothing to add */
    boolean shows(String gameId, String play) {
        if (!gameId.equals(game)) {
            scored.clear();
            game = gameId;
        }
        boolean first = seen.add(gameId + "/" + play);
        if (first) {
            count++;
            quiet++;
            if (seen.size() > PLAYS_KEPT) {
                seen.remove(seen.iterator().next());
            }
        }
        return first;
    }

    /** Plays seen tonight, this one too. */
    int plays() {
        return count - began;
    }

    /** Whole plays without a word before this one. */
    int quiet() {
        return quiet - 1;
    }

    /** Plays without a word until now, the one that is over too. */
    int silent() {
        return quiet;
    }

    boolean fresh() {
        return greeted < began;
    }

    int sinceWhistle() {
        return count - whistled;
    }

    /** He begins to say it, only now is it remembered. */
    public void spoke(Clip clip, boolean whistle) {
        before = new Before(clip.id(), said.get(clip.id()), count, quiet, whistled, greeted);
        quiet = 0;
        said.remove(clip.id());
        said.put(clip.id(), count);
        if (clip.kind() == Clip.Kind.SIGN_ON) {
            greeted = count;
        }
        if (whistle) {
            whistled = count;
        }
    }

    /** He was cut off and nobody heard it out: he has not said it, and may say it another time. */
    void unspoke() {
        if (before != null) {
            said.remove(before.clip);
            if (before.when != null) {
                said.put(before.clip, before.when);
            }
            quiet = before.quiet + count - before.count;
            whistled = before.whistled;
            greeted = before.greeted;
            before = null;
        }
    }

    int touchdown(String team) {
        return scored.merge(team, 1, Integer::sum);
    }

    /**
     * One that he never said, or the one said longest ago; null when there is nothing left: then he had better be quiet.
     *
     * @param apart one of tonight only when so many plays have gone by since
     */
    Clip pick(List<Clip> from, String play, int apart) {
        List<Clip> never = new ArrayList<>();
        Clip oldest = null;
        for (Clip c : from) {
            Integer when = said.get(c.id());
            if (when == null) {
                never.add(c);
            } else if ((when < began || count - when >= apart) && (oldest == null || when < said.get(oldest.id()))) {
                oldest = c;
            }
        }
        return never.isEmpty() ? oldest : never.get(dice(play, "line", never.size()));
    }

    /** The one of these he said last, or null. */
    Clip latest(List<Clip> of) {
        return of.stream().filter(c -> said.containsKey(c.id())).max(Comparator.comparingInt(c -> said.get(c.id()))).orElse(null);
    }

    /** The same play has the same luck all evening. */
    int dice(String play, String what, int sides) {
        return new Random(seed * 31 + (play + what).hashCode() * 7919L).nextInt(sides);
    }

    /** One line for the games' own little table; of the seen plays the last ones, for one may go back a long way: the game's id, and their own without it. */
    public String text() {
        StringBuilder b = new StringBuilder("1;" + last + ";" + seed + ";" + count + ";" + began + ";" + quiet + ";" + whistled + ";" + greeted + ";");
        said.forEach((id, when) -> b.append(id).append(':').append(when).append(','));
        b.append(';');
        String last = "";
        for (String s : seen.stream().skip(Math.max(0, seen.size() - LAST)).toList()) {
            String g = s.substring(0, s.indexOf('/'));
            String p = s.substring(g.length() + 1);
            b.append(last.isEmpty() ? "" : ",").append(g.equals(last) ? "" : g).append('/').append(p.startsWith(g) ? SAME + p.substring(g.length()) : p);
            last = g;
        }
        return b.toString();
    }

    /** Most plays' ids begin with their game's. */
    private static final String SAME = "~";

    /** From {@link #text()}; anything else is a man without a past. */
    public static Evening parse(String text) {
        Evening e = new Evening();
        try {
            String[] f = text.split(";", -1);
            if (f.length < 9 || !f[0].equals("1")) {
                return e;
            }
            e.last = Long.parseLong(f[1]);
            e.seed = Long.parseLong(f[2]);
            int[] n = Arrays.stream(f, 3, 8).mapToInt(Integer::parseInt).toArray();
            e.count = n[0];
            e.began = n[1];
            e.quiet = n[2];
            e.whistled = n[3];
            e.greeted = n[4];
            for (String s : f[8].split(",")) {
                if (!s.isEmpty()) {
                    e.said.put(s.substring(0, s.indexOf(':')), Integer.parseInt(s.substring(s.indexOf(':') + 1)));
                }
            }
            if (f.length > 9 && !f[9].isEmpty()) {
                String g = "";
                for (String s : f[9].split(",")) {
                    int at = s.indexOf('/');
                    g = at <= 0 ? g : s.substring(0, at);
                    String p = s.substring(at + 1);
                    e.seen.add(g + "/" + (p.startsWith(SAME) ? g + p.substring(1) : p));
                }
            }
            return e;
        } catch (RuntimeException broken) {
            return new Evening();
        }
    }
}
