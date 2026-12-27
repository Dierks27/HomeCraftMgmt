package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Role;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Puts real names and numbers on the men of a play. Only those the scorers name are known to have been there; the other places
 * are taken by men of the team who play such a place, so that a lineman has a lineman's number. Pure.
 */
public final class Lineup {

    private static final int ELEVEN = 11;
    /** He does not play anything of the kind. */
    static final int NEVER = 9;

    private Lineup() {
    }

    /**
     * Everybody on the field in a play.
     *
     * @param t      the game
     * @param index  the play's place on its tape
     * @param extra  the try after the touchdown instead of the play
     * @param roles  what each of the 22 does, 0 to 10 the home team
     * @param called their names as far as the show gave them one, the last or as they were written; empty or null for the others.
     *               The array itself may be null
     * @param before who they were in the play before, so that nobody turns into somebody else without need; null at the start,
     *               after a cut to another game or when nobody was there
     * @return never with a null in it; {@link Man#SOMEBODY} where no roster is there
     */
    public static Man[] of(Tape t, int index, boolean extra, Roster home, Roster away, Role[] roles, String[] called, Man[] before) {
        Man[] out = new Man[2 * ELEVEN];
        for (int team = 0; team < 2; team++) {
            Side side = team == 0 ? Side.HOME : Side.AWAY;
            Roster men = (team == 0 ? home : away).playing(team == 0 ? t.homeMen() : t.awayMen());
            int a = team * ELEVEN;
            Role[] eleven = Arrays.copyOfRange(roles, a, a + ELEVEN);
            String[] named = names(t, index, extra, side, eleven, called == null ? new String[ELEVEN] : Arrays.copyOfRange(called, a, a + ELEVEN));
            Man[] was = before == null ? null : Arrays.copyOfRange(before, a, a + ELEVEN);
            System.arraycopy(fill(men, eleven, named, was), 0, out, a, ELEVEN);
        }
        return out;
    }

    /**
     * Eleven men of one team. Nobody is there twice; there is always an answer.
     *
     * @param named the names that are known, as they were written, null or empty for the rest
     */
    public static Man[] fill(Roster team, Role[] eleven, String[] named, Man[] before) {
        Man[] out = new Man[eleven.length];
        List<Man> used = new ArrayList<>();
        for (int i = 0; i < eleven.length; i++) {
            if (named != null && named[i] != null && !named[i].isBlank()) {
                Man m = team.find(named[i], eleven[i]);
                if (m.known() && taken(used, m)) {
                    m = Man.unknown(named[i]);
                }
                out[i] = m;
                used.add(m);
            }
        }
        boolean kick = Arrays.stream(eleven).anyMatch(r -> r == Role.KICKER || r == Role.PUNTER || r == Role.HOLDER);
        if (before != null) {
            for (int i = 0; i < eleven.length; i++) { // whoever still fits stays who he is
                if (out[i] == null && before[i] != null && before[i].known() && fit(eleven[i], before[i].position(), kick) <= 1) {
                    take(out, i, here(team, before[i]), used);
                }
            }
            for (int i = 0; i < eleven.length; i++) { // or was on the field in another place
                for (int j = 0; out[i] == null && j < before.length; j++) {
                    if (before[j] != null && before[j].known() && fit(eleven[i], before[j].position(), kick) == 0) {
                        take(out, i, here(team, before[j]), used);
                    }
                }
            }
        }
        for (int good = 0; good < 4; good++) {
            for (int i = 0; i < eleven.length; i++) {
                for (Man m : out[i] == null ? team.men() : List.<Man>of()) {
                    if (fit(eleven[i], m.position(), kick) == good && take(out, i, m, used)) {
                        break;
                    }
                }
            }
        }
        for (int i = 0; i < eleven.length; i++) {
            out[i] = out[i] == null ? Man.SOMEBODY : out[i];
        }
        return out;
    }

    private static boolean take(Man[] out, int i, Man m, List<Man> used) {
        if (taken(used, m)) {
            return false;
        }
        out[i] = m;
        used.add(m);
        return true;
    }

    private static boolean taken(List<Man> used, Man m) {
        return used.stream().anyMatch(m::same);
    }

    /** As the roster has him now: it may have come only since. */
    private static Man here(Roster team, Man m) {
        return team.men().stream().filter(m::same).findFirst().orElse(m);
    }

    // ---- what the sentences know ----

    /** The names as they were written, and the ones nobody had to say: who throws for this team, who snaps and holds the kick. */
    private static String[] names(Tape t, int index, boolean extra, Side side, Role[] eleven, String[] called) {
        Play p = t.plays().get(index);
        Facts f = p.facts();
        List<Named> said = new ArrayList<>(f.men());
        said.addAll(f.stoppers());
        Named snaps = f.snapper();
        Named holds = f.holder();
        Named kicks = p.kind() == Play.Kind.PUNT || p.kind() == Play.Kind.KICKOFF || p.kind() == Play.Kind.FIELD_GOAL ? first(f.men()) : null;
        if (extra) {
            Facts.Try y = f.trying();
            said = y == null ? List.of() : y.men();
            snaps = y == null ? null : y.snapper();
            holds = y == null ? null : y.holder();
            kicks = y == null || p.xp() == Play.Extra.TWO || p.xp() == Play.Extra.TWO_MISS ? null : first(y.men());
        }
        String[] out = new String[eleven.length];
        for (int i = 0; i < out.length; i++) {
            String c = called[i] == null ? "" : called[i];
            out[i] = said.stream().filter(n -> n.side() == side && (n.name().equals(c) || Sentence.shortName(n.name()).equals(c)))
                    .map(Named::name).findFirst().orElse(c);
        }
        String throwing = passer(t, index, side);
        for (int i = 0; i < out.length; i++) {
            String who = switch (eleven[i]) {
                case QUARTERBACK -> throwing;
                case KICKER, PUNTER -> name(kicks, side);
                case HOLDER -> name(holds, side);
                case CENTER -> name(snaps, side);
                default -> "";
            };
            if (out[i].isEmpty() && !who.isEmpty() && !Arrays.asList(out).contains(who)) {
                out[i] = who;
            }
        }
        return out;
    }

    private static Named first(List<Named> men) {
        return men.isEmpty() ? null : men.getFirst();
    }

    private static String name(Named n, Side side) {
        return n == null || n.side() != side ? "" : n.name();
    }

    /** Who throws for that team at this point of the game, as he is written; empty when nobody has yet. */
    static String passer(Tape t, int index, Side side) {
        Map<String, Integer> throwsBy = new HashMap<>();
        for (Play p : t.plays()) {
            String n = threw(p, side);
            if (n != null) {
                throwsBy.merge(n, 1, Integer::sum);
            }
        }
        int often = throwsBy.values().stream().anyMatch(n -> n >= 3) ? 3 : 1; // a receiver who throws once is no quarterback
        int size = t.plays().size();
        for (int away = 0; away < size; away++) {
            for (int i : new int[]{index - away, index + away}) {
                String n = i < 0 || i >= size ? null : threw(t.plays().get(i), side);
                if (n != null && throwsBy.get(n) >= often) {
                    return n;
                }
            }
        }
        return "";
    }

    private static String threw(Play p, Side side) {
        if (p.offense() != side || p.facts().men().isEmpty()) {
            return null;
        }
        return switch (p.kind()) {
            case PASS, INCOMPLETE, SACK, SPIKE, KNEEL -> p.facts().men().getFirst().name();
            case INTERCEPTION -> p.facts().men().size() > 1 ? p.facts().men().getFirst().name() : null;
            default -> null;
        };
    }

    // ---- who plays what ----

    /**
     * How well a man of that position fits: 0 it is his, 1 he does it now and then, 2 and 3 when nobody else is left, or
     * {@link #NEVER}.
     *
     * @param kick a kick is snapped: a man of his own does that
     */
    static int fit(Role role, String position, boolean kick) {
        String[] order = role == Role.CENTER && kick ? SNAPS : POSITIONS.get(role);
        for (int i = 0; i < order.length; i++) {
            for (String p : order[i].split(" ")) {
                if (p.equals(position)) {
                    return i;
                }
            }
        }
        return NEVER;
    }

    private static final String[] SNAPS = {"LS", "C", "TE LB", "G OG"};
    private static final Map<Role, String[]> POSITIONS = Map.ofEntries(
            Map.entry(Role.CENTER, new String[]{"C", "G OG OL", "OT T"}),
            Map.entry(Role.GUARD, new String[]{"G OG", "OL C", "OT T"}),
            Map.entry(Role.TACKLE, new String[]{"OT T", "OL", "G OG", "C"}),
            Map.entry(Role.TIGHT_END, new String[]{"TE", "FB", "WR"}),
            Map.entry(Role.QUARTERBACK, new String[]{"QB"}),
            Map.entry(Role.RUNNING_BACK, new String[]{"RB HB", "FB", "WR", "TE"}),
            Map.entry(Role.RECEIVER, new String[]{"WR", "TE", "RB HB", "FB"}),
            Map.entry(Role.DEFENSIVE_TACKLE, new String[]{"DT NT", "DE DL", "LB"}),
            Map.entry(Role.DEFENSIVE_END, new String[]{"DE", "LB OLB DL EDGE", "DT"}),
            Map.entry(Role.LINEBACKER, new String[]{"LB ILB OLB MLB", "DB S", "DE", "CB"}),
            Map.entry(Role.CORNERBACK, new String[]{"CB", "DB", "S FS SS", "LB"}),
            Map.entry(Role.SAFETY, new String[]{"S FS SS", "DB", "CB", "LB"}),
            Map.entry(Role.KICKER, new String[]{"PK K", "P"}),
            Map.entry(Role.PUNTER, new String[]{"P", "PK K"}),
            Map.entry(Role.HOLDER, new String[]{"P", "QB", "PK K"}),
            Map.entry(Role.GUNNER, new String[]{"CB S DB", "WR", "LB", "RB"}),
            Map.entry(Role.RETURNER, new String[]{"WR RB", "CB", "S DB"}),
            Map.entry(Role.COVER, new String[]{"LB", "S DB TE FB", "CB RB WR", "DE"}),
            Map.entry(Role.RUSHER, new String[]{"LB DE", "DT", "S TE", "CB OT G"}));

    /** Is anybody of them someone else than before? For whoever must change them while they walk and not while they lie there. */
    public static boolean changed(Man[] before, Man[] now) {
        for (int i = 0; before != null && i < now.length; i++) {
            if (!Objects.equals(before[i], now[i])) {
                return true;
            }
        }
        return before == null;
    }
}
