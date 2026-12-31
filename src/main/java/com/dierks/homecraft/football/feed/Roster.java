package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Role;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Everybody of one team, those likeliest to be on the field first: who has done something in the game that is shown, then the
 * healthy ones, the practice squad, the injured. Men come and go during a season, so for an old game somebody may be missing;
 * he is then shown by name and without a number. Never changed once made.
 */
public final class Roster {

    /** Of a team whose roster is not there (yet). */
    public static final Roster NOBODY = new Roster(List.of());

    private final List<Man> men;
    private final Map<String, List<Man>> byLast = new HashMap<>();

    Roster(List<Man> men) {
        this.men = List.copyOf(men);
        for (Man m : this.men) {
            byLast.computeIfAbsent(plain(m.last()), l -> new ArrayList<>()).add(m);
        }
    }

    public List<Man> men() {
        return men;
    }

    /** The same roster for one game: first those the game's own page has in its lists, with the numbers they wore that day. */
    public Roster playing(List<Man> sheet) {
        if (sheet.isEmpty()) {
            return this;
        }
        List<Man> out = new ArrayList<>();
        for (Man s : sheet) {
            Man here = men.stream().filter(s::same).findFirst().orElse(null);
            out.add(here == null ? s : here.wearing(s.jersey(), s.position()));
        }
        men.stream().filter(m -> sheet.stream().noneMatch(m::same)).forEach(out::add);
        return new Roster(out);
    }

    /**
     * Who is meant by "J.Burrow" (or only "Burrow")? Of two who could be, the one who plays what he does there; somebody
     * without a number when the roster has nobody of that name.
     *
     * @param role what he does in the play, or null
     */
    public Man find(String written, Role role) {
        Man best = null;
        for (Man m : called(written)) {
            if (best == null || role != null && Lineup.fit(role, m.position(), false) < Lineup.fit(role, best.position(), false)) {
                best = m;
            }
        }
        return best == null ? Man.unknown(written) : best;
    }

    /** Everybody it could be, the likeliest first. */
    private List<Man> called(String written) {
        Man asked = Man.unknown(written);
        List<Man> all = byLast.getOrDefault(plain(asked.last()), List.of());
        String first = plain(asked.first());
        List<Man> right = all.stream().filter(m -> plain(m.first()).startsWith(first)).toList();
        // "A.Gardner" is Sauce Gardner: when there is only one of that name it is him
        return right.isEmpty() && all.size() == 1 ? all : right;
    }

    /** A quarterback by the roster's word. */
    public boolean quarterback(String written) {
        List<Man> all = called(written);
        return !all.isEmpty() && all.stream().allMatch(m -> m.position().equals("QB"));
    }

    private boolean somethingElse(String written) {
        List<Man> all = called(written);
        return !all.isEmpty() && all.stream().noneMatch(m -> m.position().isEmpty() || m.position().equals("QB"));
    }

    /** The same play, now that we know who is a quarterback: he keeps the ball, anybody else is handed it. */
    public static Play sure(Play p, Roster home, Roster away) {
        Facts f = p.facts();
        Roster team = p.offense() == Side.HOME ? home : away;
        if (!f.men().isEmpty() && !f.scrambles() && (p.kind() == Kind.RUN
                || p.kind() == Kind.FUMBLE && !f.action().contains(" pass ") && !f.action().contains("sacked"))) {
            f = f.keeping(team.keeps(f.men().getFirst(), f.keeps()));
        }
        Facts.Try t = f.trying();
        if (t != null && !t.pass() && !t.men().isEmpty() && p.xp() != Play.Extra.GOOD && p.xp() != Play.Extra.MISS) {
            boolean keeps = (p.td() == Side.HOME ? home : away).keeps(t.men().getFirst(), t.keeps());
            f = keeps == t.keeps() ? f : f.trying(new Facts.Try(t.men(), false, keeps, t.blocked(), t.snapper(), t.holder()));
        }
        return f.equals(p.facts()) ? p : p.with(f);
    }

    private boolean keeps(Named runner, boolean sofar) {
        return quarterback(runner.name()) || sofar && !somethingElse(runner.name());
    }

    /** A name as it is compared: small letters only, no accents, no Jr. */
    static String plain(String name) {
        return Normalizer.normalize(withoutJunior(name), Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    static String withoutJunior(String last) {
        return last.trim().replaceFirst(",? (?:Jr\\.?|Sr\\.?|I{2,3}|IV|V)$", "");
    }
}
