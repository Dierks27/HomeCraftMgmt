package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Facts;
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

    /** Farther than this nobody walks: cut. Yards, the farthest man, all of them on average, and the ball. */
    private static final double FARTHEST = 48;
    private static final double AVERAGE = 24;
    private static final double BALL = 62;
    private static final double IDLE = 2.0;
    /** So long they stroll about while nobody knows the next play, seconds; then it takes another {@link #strolling}. */
    private static final double LINGERS = 100;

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

    /**
     * The next play is not known yet: the ball is brought to x, the team that has it comes together in its huddle and stays there.
     * The real play then begins with the huddle, and they break it.
     */
    public static Show waiting(Side offense, double x, Stance before) {
        return waiting(offense, x, false, before);
    }

    /** @param kick the next play is a kickoff: they line up for it, and nobody kicks */
    public static Show waiting(Side offense, double x, boolean kick, Stance before) {
        Play next = bare("waiting" + Math.round(x), offense, kick ? Kind.KICKOFF : Kind.RUN, x, kick ? x + 60 * offense.way() : x, Side.NONE, 0, false, "");
        Director director;
        if (kick) {
            director = rehearsed(next, next.id(), false);
        } else {
            director = new Director(next, seed(next.id()), false);
            director.lineUp();
            director.d.play(false);
        }
        return scenes(next, director, before, false);
    }

    /** They have come together already and the break goes on: the huddle stays, the others stroll about from where they are. */
    public static Show strolling(Stance before, String id) {
        Show.Act walk = Between.linger(standing(before, 1), LINGERS, seed(id));
        return new Show(List.of(walk), List.of(), Drill.DT, walk.length(), -1, before.offense, false);
    }

    private static Show acted(Play play, Stance before) {
        return scenes(play, rehearsed(play, play.id(), false), before, true);
    }

    /**
     * The scene as it is played. When something went wrong in it (nobody near enough for the tackle, somebody too close or too
     * quick) it is played again a little differently, and the best one is shown: always the same one, for the chances of the
     * later takes come from the play's id too.
     */
    private static Director rehearsed(Play play, String id, boolean extra) {
        Director best = null;
        double least = 0;
        for (int take = 0; take < TAKES; take++) {
            Director director = new Director(play, seed(take == 0 ? id : id + "#" + take), extra);
            director.direct();
            director.d.play(false);
            double wrong = director.d.wrong();
            if (best == null || wrong < least) {
                best = director;
                least = wrong;
            }
            if (least <= 0) {
                break;
            }
        }
        return best;
    }

    private static final int TAKES = 10;

    /** From the last man set to the snap, seconds: so long at least, and up to so much more. In a hurry it is less. */
    private static final double PAUSE = 1.25;
    private static final double LONGER = 1.2;
    private static final double SHORT_PAUSE = 0.85;

    /** So long nobody moves before the ball is snapped: long enough to see who stands where, and to read the down. */
    private static double pause(Play play, Gather.Way way, boolean point) {
        double chance = (seed(play.id() + "pause") >>> 40) / (double) (1 << 24);
        return way == Gather.Way.HURRY ? SHORT_PAUSE + 0.25 * chance : PAUSE + LONGER * (point ? 0.3 : 1) * chance * chance;
    }

    private static Gather.Way way(Play play, Director to, Stance before) {
        if (to.role[9].crew() == 2 || to.role[10].crew() == 2) {
            return Gather.Way.ON;
        }
        String text = play.text() == null ? "" : play.text().toLowerCase(Locale.ROOT);
        return play.kind() == Kind.SPIKE || text.contains("no huddle") || before != null && before.clockRuns && late(play) ? Gather.Way.HURRY
                : Gather.Way.HUDDLE;
    }

    /** The last two minutes of a half, and whoever has the ball has no time to lose. */
    private static boolean late(Play play) {
        if (play.kind() == Kind.KNEEL || play.quarter() != 2 && play.quarter() != 4 || play.clock() == null
                || !play.clock().matches("(0?[01]:|:)\\d\\d|0?2:00")) {
            return false;
        }
        int ahead = (play.homeScore() - play.awayScore()) * play.offense().way();
        return play.quarter() == 2 || ahead <= (play.td() == play.offense() ? 8 : 0);
    }

    /** Does the clock go on after it? */
    private static boolean clockRuns(Play play) {
        return (play.kind() == Kind.RUN || play.kind() == Kind.PASS || play.kind() == Kind.SACK) && play.td() == Side.NONE && !play.turnover()
                && !play.safety() && !new Words(play).out;
    }

    private static Show scenes(Play play, Director director, Stance before, boolean snaps) {
        Side ours = play.offense() == Side.NONE ? Side.HOME : play.offense();
        int[] man = Gather.places(director, ours, before);
        String[] named = Gather.named(director, man, before);
        List<Show.Act> acts = new ArrayList<>();
        List<Cue> cues = new ArrayList<>();
        Gather.Way way = snaps ? way(play, director, before) : play.kind() == Kind.KICKOFF ? Gather.Way.ON : Gather.Way.WAIT;
        // (When one of them goes in motion the others are still for longer than that anyway.)
        double still = !snaps ? 0 : director.snap > Director.LINED_UP ? 0.3 : pause(play, way, false) - Director.LINED_UP;
        Gather.Walk walk = before == null || tooFar(before, director, man, ours) ? null
                : Gather.walk(before, director, man, ours, way, still, named, cues);
        if (walk == null) {
            cues.add(new Cue(0, Cue.What.CUT, -1, play.x0(), 0));
            walk = Gather.walk(null, director, man, ours, way, still, named, cues);
        }
        double from = 0;
        if (walk != null) {
            acts.add(way == Gather.Way.WAIT ? Between.linger(walk.act(), LINGERS, seed(play.id() + "stroll")) : walk.act());
            from = acts.getLast().length();
        }
        if (walk == null || snaps) {
            Show.Act main = act(director, man, named, ours, from);
            if (walk != null) {
                goOn(walk.act(), main);
            }
            acts.add(main);
            cues(director, man, ours, from, cues);
        }
        double breaks = walk == null ? 0 : walk.breaks();
        double over = acts.getLast().from() + acts.getLast().length();
        double snapAt = snaps ? from + director.snap : over;
        double extraAt = -1;
        if (snaps && play.xp() != null && play.xp() != Extra.NONE && play.td() != Side.NONE) {
            Side scorer = play.td();
            Director point = extra(play, scorer);
            extraAt = over;
            Stance left = new Show(acts, cues, snapAt, -1, ours).end();
            int[] who = Gather.places(point, scorer, left);
            named = Gather.named(point, who, left);
            cues.add(new Cue(extraAt, Cue.What.CUT, -1, scorer == Side.HOME ? 85 : 15, 0));
            // They come on from a few steps off, and it has its moment of quiet too.
            Gather.Walk on = Gather.walk(null, point, who, scorer, Gather.Way.ON, pause(play, Gather.Way.ON, true) - Director.LINED_UP, named, cues);
            double starts = extraAt;
            Show.Act kick = act(point, who, named, scorer, starts + (on == null ? 0 : on.act().length()));
            if (on != null) {
                goOn(on.act(), kick);
                acts.add(on.act().at(starts));
                starts = kick.from();
            }
            acts.add(kick);
            cues(point, who, scorer, starts, cues);
            ours = scorer;
        }
        return new Show(acts, cues, breaks, snapAt, extraAt, ours, snaps && clockRuns(play));
    }

    /** Is it too far to walk from where they stood to the line-up, or for the officials to bring the ball? */
    private static boolean tooFar(Stance before, Director to, int[] man, Side ours) {
        double most = 0;
        double sum = 0;
        for (int i = 0; i < Show.MEN; i++) {
            double far = Math.hypot(before.x[man[i]] - Gather.x(ours, to.d.us[i]), before.z[man[i]] - Gather.z(ours, to.d.rs[i]));
            most = Math.max(most, far);
            sum += far;
        }
        Drill.Balls ball = to.ballTrack();
        double carried = Math.hypot(before.ballX - Gather.x(ours, ball.u()[0]), before.ballZ - Gather.z(ours, ball.r()[0]));
        return most > FARTHEST || sum / Show.MEN > AVERAGE || carried > BALL;
    }

    /** The officials may still be on their way when the play begins: they go on from where they are. */
    private static void goOn(Show.Act walk, Show.Act play) {
        int last = (walk.steps() - 1) * Drill.ALL;
        for (int i = 0; i < Show.MEN; i++) {
            // Who hadn't quite turned to his place yet goes on turning.
            double off = Math.IEEEremainder(walk.heading()[last + i] - play.heading()[i], 2 * Math.PI);
            double head = Math.IEEEremainder(walk.head()[last + i] - play.head()[i], 2 * Math.PI);
            for (int k = 0; k < play.steps() && k * Drill.DT < 0.5; k++) {
                double left = 1 - k * Drill.DT / 0.5;
                play.heading()[k * Drill.ALL + i] += (float) (off * left);
                play.head()[k * Drill.ALL + i] += (float) (head * left);
            }
        }
        for (int i = Show.MEN; i < Drill.ALL; i++) {
            float offX = walk.x()[last + i] - play.x()[i];
            float offZ = walk.z()[last + i] - play.z()[i];
            double time = Math.max(0.3, Math.hypot(offX, offZ) / 4);
            for (int k = 0; k < play.steps(); k++) {
                double left = Math.max(0, 1 - k * Drill.DT / time);
                int at = k * Drill.ALL + i;
                play.x()[at] += (float) (offX * left);
                play.z()[at] += (float) (offZ * left);
                if (left > 0 && time > 0.6) {
                    play.body()[at] = (byte) Body.RUNNING.ordinal();
                }
            }
            // He faces where that takes him, and turns to what he does there when he is there.
            double face = walk.heading()[last + i];
            for (int k = 0; k < play.steps(); k++) {
                int at = k * Drill.ALL + i;
                double to = play.heading()[at];
                int n = Math.min(play.steps() - 1, k + 1) * Drill.ALL + i;
                double dx = play.x()[n] - play.x()[at];
                double dz = play.z()[n] - play.z()[at];
                if (k * Drill.DT < time && Math.hypot(dx, dz) > 1.5 * Drill.DT) {
                    to = Math.atan2(dz, dx);
                }
                double turn = Math.IEEEremainder(to - face, 2 * Math.PI);
                double most = k * Drill.DT < time + 0.6 ? 0.4 : Math.PI;
                face += Math.max(-most, Math.min(most, turn));
                play.heading()[at] = (float) face;
                play.head()[at] = (float) face;
            }
        }
    }

    private static Show.Act act(Director director, int[] man, String[] named, Side ours, double from) {
        Drill d = director.d;
        int n = d.steps;
        float[] x = new float[n * Drill.ALL];
        float[] z = new float[n * Drill.ALL];
        float[] heading = new float[n * Drill.ALL];
        float[] head = new float[n * Drill.ALL];
        byte[] body = new byte[n * Drill.ALL];
        Role[] role = new Role[Show.MEN];
        int[] place = new int[Show.MEN];
        float turned = ours == Side.AWAY ? (float) Math.PI : 0;
        for (int i = 0; i < Drill.ALL; i++) {
            int m = man[i];
            if (i < Show.MEN) {
                role[m] = director.role[i];
                place[m] = i % 11;
            }
            for (int k = 0; k < n; k++) {
                int at = k * Drill.ALL;
                x[at + m] = (float) Gather.x(ours, d.us[at + i]);
                z[at + m] = (float) Gather.z(ours, d.rs[at + i]);
                heading[at + m] = d.faces[at + i] + turned;
                head[at + m] = d.heads[at + i] + turned;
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
        return new Show.Act(from, n, x, z, heading, head, body, role, place, named, new Drill.Balls(bx, bz, seen.h(), holder, seen.name()));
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
        Facts.Try by = play.facts().trying();
        if (by != null) {
            p = p.with(new Facts("", Facts.Out.NO, by.blocked(), by.keeps(), false, by.men(), List.of(), by.snapper(), by.holder(), null, false));
        }
        return rehearsed(p, id, true);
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
        // All as it was: also who holds the ball, and who still lies there.
        int n = (int) Math.round(IDLE / Drill.DT) + 1;
        return new Show(List.of(standing(before, n)), List.of(), (n - 1) * Drill.DT, -1, before.offense);
    }

    private static Show.Act standing(Stance before, int n) {
        float[] x = new float[n * Drill.ALL];
        float[] z = new float[n * Drill.ALL];
        float[] heading = new float[n * Drill.ALL];
        byte[] body = new byte[n * Drill.ALL];
        Drill.Balls ball = new Drill.Balls(new float[n], new float[n], new float[n], new byte[n], new String[n]);
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < Drill.ALL; i++) {
                x[k * Drill.ALL + i] = (float) before.x[i];
                z[k * Drill.ALL + i] = (float) before.z[i];
                heading[k * Drill.ALL + i] = (float) before.heading[i];
                body[k * Drill.ALL + i] = (byte) before.body[i].ordinal();
            }
            ball.u()[k] = (float) before.ballX;
            ball.r()[k] = (float) before.ballZ;
            ball.h()[k] = (float) before.ballY;
            ball.holder()[k] = (byte) before.holder;
            ball.name()[k] = before.name;
        }
        return new Show.Act(0, n, x, z, heading, heading, body, before.role.clone(), before.place.clone(), before.named.clone(), ball);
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
