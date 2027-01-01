package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.show.Stance;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** The tests' real games with all their shows, and somebody who watches them play by play. */
final class Evenings {

    record Game(Tape tape, List<Show> shows) {
        Play play(int i) {
            return tape.plays().get(i);
        }
    }

    /** What was to be heard in a play that was watched. */
    record Heard(Game game, int i, List<Hank.Say> says, List<Noise> noises, double from) {
        Play play() {
            return game.play(i);
        }

        Show show() {
            return game.shows.get(i);
        }
    }

    static final long NOON = 1_700_000_000_000L;
    static final Hank HANK = new Hank(Clips.written());
    /** Three that are over and one that is still on. */
    static final List<Game> GAMES = games();

    private Evenings() {
    }

    private static List<Game> games() {
        List<Game> out = new ArrayList<>();
        for (String name : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers", "bengals_colts_live")) {
            String json;
            try (InputStream in = new GZIPInputStream(Evenings.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
                json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            if (name.endsWith("live")) {
                JsonArray answers = JsonParser.parseString(json).getAsJsonArray();
                json = answers.get(answers.size() / 2).toString();
            }
            Tape t = GameReader.game(json);
            List<Show> shows = new ArrayList<>();
            Stance last = null;
            for (Play p : t.plays()) {
                shows.add(Choreographer.show(p, last));
                last = shows.getLast().end();
            }
            out.add(new Game(t, shows));
        }
        return out;
    }

    static boolean seen(Play p) {
        return p.kind().acted() || p.kind() == Play.Kind.TIMEOUT || p.kind() == Play.Kind.PERIOD;
    }

    /** As the television does it when a play is on for the first time. */
    static Heard watch(Evening e, Hank.Talk talk, Game g, int i) {
        Show show = g.shows.get(i);
        double from = !g.play(i).kind().acted() ? -1.2 : show.breaksAt() <= 0 ? -0.4 : show.breaksAt();
        List<Hank.Say> says = HANK.says(e, talk, g.tape, i, show, from);
        from = Hank.begins(from, says, show, 0);
        says.forEach(s -> e.spoke(s.clip(), s.whistle()));
        return new Heard(g, i, says, Crowd.of(g.tape, i, show, says, 1, from), from);
    }

    static List<Heard> whole(Evening e, Hank.Talk talk, List<Game> games) {
        List<Heard> out = new ArrayList<>();
        for (Game g : games) {
            for (int i = 0; i < g.shows.size(); i++) {
                if (seen(g.play(i))) {
                    out.add(watch(e, talk, g, i));
                }
            }
        }
        return out;
    }

    static Evening evening(long at) {
        Evening e = new Evening();
        e.watched(at);
        return e;
    }

    static double cue(Show show, Cue.What what) {
        return Hank.cue(show, what);
    }
}
