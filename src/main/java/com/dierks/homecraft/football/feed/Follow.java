package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One's place on a tape that keeps changing. Every answer brings the whole list anew; plays are reworded, put in between,
 * taken away. The place is the id of the play shown last, never a number in the list, and what was shown is not shown again.
 */
public final class Follow {

    /**
     * What a new answer brought.
     *
     * @param changed plays that were there and read differently now, the new ones
     * @param gone    ids of plays taken away
     * @param tries   touchdowns already shown whose extra point came only now: a little scene that is still owed
     * @param whistle this answer says for the first time that the game is over
     */
    public record Change(List<Play> added, List<Play> changed, List<String> gone, List<Play> tries, boolean whistle) {
        static final Change NOTHING = new Change(List.of(), List.of(), List.of(), List.of(), false);

        public boolean nothing() {
            return added.isEmpty() && changed.isEmpty() && gone.isEmpty() && !whistle;
        }
    }

    private Tape tape;
    /** The play shown last, null before the first. */
    private String place;
    private final Set<String> shown = new HashSet<>();

    /** The newest answer (the same one again changes nothing). */
    public Change take(Tape fresh) {
        Tape old = tape;
        if (fresh == old || fresh.equals(old)) {
            return Change.NOTHING;
        }
        tape = fresh;
        boolean whistle = fresh.state() == Tape.State.OVER && (old == null || old.state() != Tape.State.OVER);
        if (old == null) {
            return new Change(fresh.plays(), List.of(), List.of(), List.of(), whistle);
        }
        Map<String, Play> before = new HashMap<>();
        old.plays().forEach(p -> before.put(p.id(), p));
        List<Play> added = new ArrayList<>();
        List<Play> changed = new ArrayList<>();
        List<Play> tries = new ArrayList<>();
        for (Play p : fresh.plays()) {
            Play was = before.remove(p.id());
            if (was == null) {
                added.add(p);
            } else if (!was.equals(p)) {
                changed.add(p);
                if (shown.contains(p.id()) && was.td() != Side.NONE && was.xp() == Extra.NONE && p.xp() != Extra.NONE) {
                    tries.add(p);
                }
            }
        }
        if (place != null && before.containsKey(place)) { // the very play we stand at was taken away: back to the last one left
            List<Play> were = old.plays();
            int i = were.size() - 1;
            while (i >= 0 && !were.get(i).id().equals(place)) {
                i--;
            }
            while (i >= 0 && before.containsKey(were.get(i).id())) {
                i--;
            }
            place = i < 0 ? null : were.get(i).id();
        }
        return new Change(added, changed, List.copyOf(before.keySet()), tries, whistle);
    }

    /** Joins a game that is on: the last {@code back} acted plays come first, everything before counts as seen. */
    public void join(int back) {
        List<Play> plays = plays();
        int i = plays.size();
        for (int left = back; i > 0 && left > 0; ) {
            i--;
            left -= plays.get(i).kind().acted() ? 1 : 0;
        }
        shown.clear();
        plays.subList(0, i).forEach(p -> shown.add(p.id()));
        place = i == 0 ? null : plays.get(i - 1).id();
    }

    /** Starts over from the kickoff. */
    public void rewind() {
        shown.clear();
        place = null;
    }

    /** The play to show next, or null: nothing new yet. Asking does not move the place. */
    public Play next() {
        List<Play> plays = plays();
        for (int i = from(); i < plays.size(); i++) {
            if (!shown.contains(plays.get(i).id())) {
                return plays.get(i);
            }
        }
        return null;
    }

    /** This play is being shown now. */
    public void at(Play p) {
        shown.add(p.id());
        place = p.id();
    }

    /** The play shown last as the newest answer tells it, or null. */
    public Play current() {
        int i = index();
        return i < 0 ? null : plays().get(i);
    }

    /** How many plays are waiting. */
    public int left() {
        List<Play> plays = plays();
        int n = 0;
        for (int i = from(); i < plays.size(); i++) {
            n += shown.contains(plays.get(i).id()) ? 0 : 1;
        }
        return n;
    }

    /** The whistle has gone and everything was shown. */
    public boolean done() {
        return tape != null && tape.state() == Tape.State.OVER && next() == null;
    }

    public Tape tape() {
        return tape;
    }

    private List<Play> plays() {
        return tape == null ? List.of() : tape.plays();
    }

    /** Where to look for the next one: after the last play that was acted, as one may come in late before a timeout. */
    private int from() {
        List<Play> plays = plays();
        int i = index();
        while (i >= 0 && !(plays.get(i).kind().acted() && shown.contains(plays.get(i).id()))) {
            i--;
        }
        return i + 1;
    }

    private int index() {
        List<Play> plays = plays();
        for (int i = plays.size() - 1; place != null && i >= 0; i--) {
            if (plays.get(i).id().equals(place)) {
                return i;
            }
        }
        return -1;
    }
}
