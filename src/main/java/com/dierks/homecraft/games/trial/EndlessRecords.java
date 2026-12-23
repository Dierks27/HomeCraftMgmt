package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.storage.GamesDao;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * The Endless Dropper's records as one viewer's screen shows them, read once for one build of it: levels with their
 * holders' names, never a time ({@link EndlessScores}).
 *
 * @param set     how deep the deepest go from the top in this set, or {@code null}
 * @param ever    the same, ever
 * @param team    the deepest a group got in this set, or {@code null}
 * @param teamEver the same, ever
 * @param mine    the viewer's own best in this set, 0 for none
 * @param deepest the deepest level the viewer ever got to by themselves, 0 for none
 */
public record EndlessRecords(GamesDao.ScoreRow set, GamesDao.ScoreRow ever, GamesDao.ScoreRow team,
                             GamesDao.ScoreRow teamEver, long mine, long deepest) {

    /** Read for {@code viewer} on the layout {@code tag} names. */
    public static EndlessRecords read(GamesService games, UUID viewer, GenTag tag) {
        Long mine = games.scores().best(viewer, EndlessScores.GAME, EndlessScores.best(tag));
        return new EndlessRecords(top(games, EndlessScores.best(tag)), top(games, EndlessScores.BEST_ALL),
                top(games, EndlessScores.team(tag)), top(games, EndlessScores.TEAM_ALL), mine == null ? 0 : mine,
                DropperLook.deepest(games, viewer));
    }

    private static GamesDao.ScoreRow top(GamesService games, String board) {
        return games.scores().record(EndlessScores.GAME, board, false);
    }

    /** "&amp;6This week's best: &amp;flevel 14 &amp;7by &amp;fLilah", or that nobody has one yet. */
    public String setLine(int cadence, UUID viewer, Function<UUID, String> names) {
        return line(GenCopy.bestOf(cadence), set, viewer, names);
    }

    /** "&amp;6Best ever: &amp;flevel 22 &amp;7by &amp;fDad". */
    public String everLine(UUID viewer, Function<UUID, String> names) {
        return line("Best ever", ever, viewer, names);
    }

    /** "&amp;dBest together: &amp;flevel 12 &amp;7by &amp;fLilah's group", this set's when it has one, else ever's. */
    public String teamLine(int cadence, Function<UUID, String> names) {
        GamesDao.ScoreRow r = team != null ? team : teamEver;
        return r == null ? "&7Nobody has gone down together yet" : "&d" + (team != null ? "Together "
                + GenCopy.when(cadence) : "Together, ever") + ": &f" + EndlessScores.level(r.score()) + " &7by &f"
                + names.apply(r.player()) + "'s group";
    }

    /** "&amp;bYour deepest: &amp;flevel 16", by themselves. */
    public String deepestLine() {
        return deepest <= 0 ? "&7You haven't been down yet" : "&bYour deepest: &f" + EndlessScores.level(deepest);
    }

    private static String line(String what, GamesDao.ScoreRow r, UUID viewer, Function<UUID, String> names) {
        if (r == null) {
            return "&7" + what + ": nobody yet - go for it!";
        }
        return "&6" + what + ": &f" + EndlessScores.level(r.score()) + (r.player().equals(viewer) ? " &7(yours)"
                : " &7by &f" + names.apply(r.player()));
    }

    /** What a tile's lore says of them. */
    public List<String> lines(int cadence, UUID viewer, Function<UUID, String> names) {
        List<String> out = new ArrayList<>(List.of(setLine(cadence, viewer, names), everLine(viewer, names)));
        if (team != null || teamEver != null) {
            out.add(teamLine(cadence, names));
        }
        out.add(deepestLine());
        return out;
    }
}
