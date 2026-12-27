package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Makes a {@link Show} of a play. Nobody gives away where the players of a real game run: only where the ball was snapped,
 * caught and stopped is real, how the twenty-two move is acted out.
 *
 * <p>The same play is always the same show from the line-up on, for everybody (its chances come from its id); only the way to
 * the line-up depends on where everybody stood before. A strange play never breaks anything: at worst everybody just stands
 * there while its line of text is read.
 */
public final class Choreographer {

    /** Words for wherever it is told how this is made. */
    public static final String HONEST = "Where the ball goes is real. How the players move is acted out.";

    /** Farther than this nobody jogs: cut. Yards, the farthest man, all of them on average, and the ball. */
    private static final double FARTHEST = 30;
    private static final double AVERAGE = 13;
    private static final double BALL = 24;
    private static final double IDLE = 2.0;

    private Choreographer() {
    }

    /** The show of a play. {@code before}: how the last one ended, or null when there was none: then they are lined up at once. */
    public static Show show(Play play, Stance before) {
        if (play.kind() != null && play.kind().acted()) {
            try {
                return acted(play, before);
            } catch (RuntimeException strange) {
                // One strange play is only a line of text.
                return idle(play, before);
            }
        }
        return idle(play, before);
    }

    /** Everybody lines up for the next play and waits, before it is known: at x, with this team having the ball. */
    public static Show waiting(Side offense, double x, Stance before) {
        Play next = bare("waiting" + Math.round(x), offense, Kind.RUN, x, x, Side.NONE, 0, false, "");
        Director director = new Director(next, seed(next.id()), false);
        director.lineUp();
        director.d.play();
        return scenes(next, director, before, false);
    }

    private static Show acted(Play play, Stance before) {
        Director director = new Director(play, seed(play.id()), false);
        director.direct();
        director.d.play();
        return scenes(play, director, before, true);
    }

    private static Show scenes(Play play, Director director, Stance before, boolean snaps) {
        Side ours = play.offense() == Side.NONE ? Side.HOME : play.offense();
        int[] man = Gather.places(director, ours, before);
        List<Show.Act> acts = new ArrayList<>();
        List<Cue> cues = new ArrayList<>();
        double from = 0;
        Show.Act jog = before == null ? null : jog(before, director, man, ours);
        if (jog != null) {
            acts.add(jog);
            from = jog.length();
        } else {
            cues.add(new Cue(0, Cue.What.CUT, -1, play.x0(), 0));
        }
        Show.Act main = act(director, man, ours, from);
        acts.add(main);
        cues(director, man, ours, from, cues);
        double snapAt = snaps ? from + director.snap : from + main.length();
        double extraAt = -1;
        if (snaps && play.xp() != null && play.xp() != Extra.NONE && play.td() != Side.NONE) {
            Side scorer = play.td();
            Director point = extra(play, scorer);
            extraAt = from + main.length();
            Stance left = new Show(acts, cues, snapAt, -1, ours).end();
            int[] who = Gather.places(point, scorer, left);
            cues.add(new Cue(extraAt, Cue.What.CUT, -1, scorer == Side.HOME ? 85 : 15, 0));
            acts.add(act(point, who, scorer, extraAt));
            cues(point, who, scorer, extraAt, cues);
            ours = scorer;
        }
        return new Show(acts, cues, snapAt, extraAt, ours);
    }

    /** The jog from where they stood to the line-up, or null when that is too far (or the other team has the ball now). */
    private static Show.Act jog(Stance before, Director to, int[] man, Side ours) {
        if (before.offense != Side.NONE && before.offense != ours) {
            return null;
        }
        double most = 0;
        double sum = 0;
        for (int i = 0; i < Show.MEN; i++) {
            double far = Math.hypot(before.x[man[i]] - Gather.x(ours, to.d.us[i]), before.z[man[i]] - Gather.z(ours, to.d.rs[i]));
            most = Math.max(most, far);
            sum += far;
        }
        Drill.Balls ball = to.ballTrack();
        double carried = Math.abs(before.ballX - Gather.x(ours, ball.u()[0]));
        if (most > FARTHEST || sum / Show.MEN > AVERAGE || carried > BALL) {
            return null;
        }
        return Gather.jog(before, to, man, ours, Math.max(most, carried * 0.7));
    }

    private static Show.Act act(Director director, int[] man, Side ours, double from) {
        Drill d = director.d;
        int n = d.steps;
        float[] x = new float[n * Show.MEN];
        float[] z = new float[n * Show.MEN];
        float[] heading = new float[n * Show.MEN];
        byte[] body = new byte[n * Show.MEN];
        Role[] role = new Role[Show.MEN];
        float turned = ours == Side.AWAY ? (float) Math.PI : 0;
        for (int i = 0; i < Show.MEN; i++) {
            int m = man[i];
            role[m] = director.role[i];
            for (int k = 0; k < n; k++) {
                int at = k * Show.MEN;
                x[at + m] = (float) Gather.x(ours, d.us[at + i]);
                z[at + m] = (float) Gather.z(ours, d.rs[at + i]);
                heading[at + m] = d.faces[at + i] + turned;
                body[at + m] = d.bodies[at + i];
            }
        }
        Drill.Balls seen = director.ballTrack();
        float[] bx = new float[n];
        float[] bz = new float[n];
        byte[] holder = new byte[n];
        for (int k = 0; k < n; k++) {
            bx[k] = (float) Gather.x(ours, seen.u()[k]);
            bz[k] = (float) Gather.z(ours, seen.r()[k]);
            holder[k] = seen.holder()[k] < 0 ? -1 : (byte) man[seen.holder()[k]];
        }
        return new Show.Act(from, n, x, z, heading, body, role, new Drill.Balls(bx, bz, seen.h(), holder, seen.name()));
    }

    private static void cues(Director director, int[] man, Side ours, double from, List<Cue> into) {
        for (Drill.Mark m : director.d.marks) {
            into.add(new Cue(from + m.t(), m.what(), m.man() < 0 ? -1 : man[m.man()], Gather.x(ours, m.u()), Gather.z(ours, m.r())));
        }
    }

    /** The extra point as a play of its own: a short kick, or a run or pass from the two. */
    private static Director extra(Play play, Side scorer) {
        String id = play.id() + "+1";
        double way = scorer.way();
        double goal = scorer == Side.HOME ? 100 : 0;
        Play p = switch (play.xp()) {
            case GOOD -> bare(id, scorer, Kind.FIELD_GOAL, goal - 15 * way, goal, Side.NONE, 0, true, "");
            case MISS -> bare(id, scorer, Kind.FIELD_GOAL, goal - 15 * way, goal, Side.NONE, 0, false,
                    said(play, "extra point", "blocked") ? "blocked" : "");
            default -> {
                boolean good = play.xp() == Extra.TWO;
                boolean pass = new Words(play).twoByPass;
                double from = goal - 2 * way;
                yield pass
                        ? bare(id, scorer, good ? Kind.PASS : Kind.INCOMPLETE, from, good ? goal : from, good ? scorer : Side.NONE, 0, false, "")
                        : bare(id, scorer, Kind.RUN, from, good ? goal : from + way, good ? scorer : Side.NONE, 0, false, "");
            }
        };
        Director d = new Director(p, seed(id), true);
        d.direct();
        d.d.play();
        return d;
    }

    private static boolean said(Play play, String after, String word) {
        String s = play.text() == null ? "" : play.text().toLowerCase(Locale.ROOT);
        int at = s.indexOf(after);
        return at >= 0 && s.indexOf(word, at) > 0;
    }

    private static Play bare(String id, Side offense, Kind kind, double x0, double x1, Side td, int side, boolean good, String text) {
        return new Play(id, 1, "", offense, kind, x0, Double.NaN, x1, side, 0, 0, good, td, false, false, Side.NONE, Extra.NONE,
                List.of(), text, 0, 0);
    }

    /** Nothing to act: everybody stays where he is for a moment. */
    private static Show idle(Play play, Stance before) {
        if (before == null) {
            double x = Double.isNaN(play.x0()) ? 50 : Math.max(5, Math.min(95, play.x0()));
            return waiting(play.offense() == Side.NONE ? Side.HOME : play.offense(), x, null);
        }
        Side ours = before.offense;
        int n = (int) Math.round(IDLE / Drill.DT) + 1;
        float[] x = new float[n * Show.MEN];
        float[] z = new float[n * Show.MEN];
        float[] heading = new float[n * Show.MEN];
        byte[] body = new byte[n * Show.MEN];
        float[] bx = new float[n];
        float[] bz = new float[n];
        float[] by = new float[n];
        byte[] holder = new byte[n];
        String[] name = new String[n];
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < Show.MEN; i++) {
                x[k * Show.MEN + i] = (float) before.x[i];
                z[k * Show.MEN + i] = (float) before.z[i];
                heading[k * Show.MEN + i] = (float) before.heading[i];
                body[k * Show.MEN + i] = (byte) Body.STANDING.ordinal();
            }
            bx[k] = (float) before.ballX;
            bz[k] = (float) before.ballZ;
            by[k] = (float) Math.max(0.15, before.ballY - k * 0.1);
            holder[k] = -1;
            name[k] = "";
        }
        Show.Act act = new Show.Act(0, n, x, z, heading, body, before.role.clone(), new Drill.Balls(bx, bz, by, holder, name));
        return new Show(List.of(act), List.of(), (n - 1) * Drill.DT, -1, ours);
    }

    /** Chances out of the play's id, the same everywhere and always. */
    static long seed(String id) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < id.length(); i++) {
            h = (h ^ id.charAt(i)) * 0x100000001b3L;
        }
        h ^= h >>> 32;
        h *= 0x9E3779B97F4A7C15L;
        return h ^ h >>> 29;
    }
}
