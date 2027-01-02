package com.dierks.homecraft.football.stage3d;

import com.dierks.homecraft.football.tv.Kit;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.pack.FootballArt.Pose;
import com.dierks.homecraft.pack.FootballFigures;
import com.dierks.homecraft.pack.FootballFigures.Figure;
import com.dierks.homecraft.pack.FootballFigures.Head;
import com.dierks.homecraft.pack.FootballPaint;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * What stands where on a field at the moment a {@link Tableau} tells: always the same list of {@link Prop}s, so a stage needs one
 * thing for each and moves it. On the table it is everything, from the wooden frame to the little people; in the stadium only
 * who is on the grass and what belongs to the play, for the ground and the stands are built there. Pure: no server, no entity.
 */
final class FieldScene {

    private static final int BLUE = 0x2F6BFF;
    private static final int YELLOW = 0xFFE030;
    private static final int SOFT = 0xFFF08A;
    private static final int CREAM = 0xF6EEDC;
    /** The goals' pads while nobody plays. */
    private static final int NOBODY = 0x5D6873;
    /** How many clouds the tail of a ball has. */
    private static final int TAIL = 5;
    private static final int FANS = 6;
    /** From one wave in the stands to the next, yards, as on the screen. */
    private static final double WAVES = 85;
    /** Radians a head is turned before it is drawn so, and before it is drawn straight again. */
    private static final double TURNED = 0.5;
    private static final double STRAIGHT = 0.32;
    /** Over the grass, yards: the lines, the ring, letters. */
    private static final double LINES = 0.06;
    private static final double RING = 0.08;
    /** Nobody on the table runs over its edge, nor into the bench: so far from the middle toward the camera's side, and from it, yards. */
    private static final double NEAR_EDGE = 28.6;
    private static final double FAR_EDGE = 27.9;
    private static final double BENCH = 28.9;
    private static final double CROWD = 30.4;

    private final Place place;
    /** The small one, with a frame, benches and people. */
    private final boolean table;
    private final boolean whole;
    private final List<Prop> all = new ArrayList<>();
    private final Prop frame;
    private final Prop field;
    private final Prop[] zones = new Prop[2];
    private final Prop[] goals = new Prop[2];
    private final Prop scrimmage;
    private final Prop first;
    private final Prop stakes;
    private final Prop ring;
    private final Prop[] men = new Prop[Tableau.ALL];
    /** Each man's parts and his shadow, when he is made of parts; else null. */
    private final Prop[][] limbs;
    private final Prop flag;
    private final Prop ball;
    private final Prop[] tail = new Prop[TAIL];
    private final Prop tag;
    private final Prop[] benches = new Prop[2];
    private final Prop[] fans = new Prop[FANS];

    private final Pose[] pose = new Pose[Tableau.ALL];
    private final Head[] head = new Head[Tableau.ALL];
    private final String[] number = new String[Tableau.ALL];
    private Kit homeKit;
    private Kit awayKit;
    private List<Integer> homeRgb;
    private List<Integer> awayRgb;
    private final double[] wasX = new double[Tableau.ALL];
    private final double[] wasZ = new double[Tableau.ALL];
    /** Where the ball is, and where it was a moment ago. */
    private final double[][] balls = new double[2][3];
    /** For how many moments it has been flying. */
    private int flown;
    private long beat;

    FieldScene(Place place) {
        this(place, false, false);
    }

    /**
     * @param whole there is no table under it: then the wood goes down to the floor
     * @param parts the men are made of parts that swing, and not of one figure each
     */
    FieldScene(Place place, boolean whole, boolean parts) {
        this.place = place;
        this.limbs = parts ? new Prop[Tableau.ALL][FootballFigures.PARTS + 1] : null;
        this.whole = whole;
        this.table = place.yard() < 0.5;
        frame = prop("frame");
        field = prop("field");
        for (int i = 0; i < 2; i++) {
            zones[i] = words("end zone " + i);
            goals[i] = prop("goal " + i);
        }
        scrimmage = prop("scrimmage");
        first = prop("first down");
        stakes = prop("stakes");
        ring = prop("ring");
        for (int i = 0; i < men.length; i++) {
            String name = i < Tableau.PLAYERS ? "man " + i : i < Tableau.BEARER ? "judge " + (i - Tableau.PLAYERS) : "bearer";
            if (!parts) {
                men[i] = prop(name);
                continue;
            }
            for (int k = 0; k <= FootballFigures.PARTS; k++) {
                limbs[i][k] = prop(name + " part " + k);
                limbs[i][k].middle = true;
            }
        }
        flag = prop("flag");
        ball = prop("ball");
        ball.middle = true;
        for (int i = 0; i < TAIL; i++) {
            tail[i] = prop("tail " + i);
        }
        tag = words("name");
        for (int i = 0; i < 2; i++) {
            benches[i] = prop("bench " + i);
        }
        for (int i = 0; i < FANS; i++) {
            fans[i] = prop("fans " + i);
        }
        if (!table) {
            all.removeAll(List.of(frame, field, zones[0], zones[1], benches[0], benches[1]));
            all.removeAll(List.of(fans));
        }
        Arrays.fill(head, Head.AHEAD);
    }

    private Prop prop(String name) {
        Prop p = new Prop(name, false);
        all.add(p);
        return p;
    }

    private Prop words(String name) {
        Prop p = new Prop(name, true);
        all.add(p);
        return p;
    }

    List<Prop> props() {
        return Collections.unmodifiableList(all);
    }

    /** @param cut nothing glides to there from where it was: another play, another camera */
    void fill(Tableau t, boolean cut) {
        beat++;
        colours(t);
        if (table) {
            ground(t);
        }
        for (int e = 0; e < 2; e++) {
            goal(e);
        }
        line(scrimmage, t.scrimmage, BLUE);
        line(first, t.first, YELLOW);
        line(stakes, t.first, -1);
        for (int i = 0; i < men.length; i++) {
            if (limbs == null) {
                man(t, i);
            } else {
                parts(t, i, cut);
            }
        }
        ring(t, cut);
        flag(t, cut);
        ball(t, cut);
        for (int i = 0; i < men.length; i++) {
            wasX[i] = t.x[i];
            wasZ[i] = side(t.z[i]);
        }
    }

    /** Nothing is on: the painted grass, its lines and the goals, in nobody's colours, and not a soul. */
    void bare(Sky sky) {
        for (Prop p : all) {
            p.on = false;
        }
        int[] g = sky.ground();
        field.figure = FootballPaint.field(g[0], g[1], g[2], g[3], g[0]);
        floor();
        for (int e = 0; e < 2; e++) {
            goal(e);
            goals[e].figure = FootballFigures.figure(FootballFigures.GOAL, List.of(), NOBODY);
        }
    }

    private void goal(int e) {
        Prop g = goals[e];
        g.on = true;
        put(g, e == 0 ? -10 : 110, 0, 0, e == 0 ? Math.PI : 0);
        g.size(FootballFigures.YARDS * place.yard());
    }

    /** The wood and the grass on it. */
    private void floor() {
        frame.on = true;
        field.on = true;
        if (frame.figure == null) {
            frame.figure = FootballFigures.figure(FootballFigures.TABLE, whole ? List.of("whole") : List.of());
        }
        put(field, 50, 0, 0, 0);
        field.size(FootballFigures.YARDS * place.yard());
        put(frame, 50, 0, 0, 0);
        frame.size(FootballFigures.TABLE_SIZE);
    }

    private double side(double z) {
        return table ? Math.max(-FAR_EDGE, Math.min(NEAR_EDGE, z)) : z;
    }

    private void put(Prop p, double x, double z, double up, double heading) {
        p.at(place.dx(x, z), up * place.yard(), place.dz(x, z));
        p.turn.identity().rotateY((float) -Math.toRadians(place.yaw(heading)));
    }

    private void colours(Tableau t) {
        if (t.homeKit != homeKit || t.awayKit != awayKit) {
            homeKit = t.homeKit;
            awayKit = t.awayKit;
            homeRgb = rgb(homeKit);
            awayRgb = rgb(awayKit);
            Arrays.fill(pose, null);
            Arrays.fill(number, null);
            for (int e = 0; e < 2; e++) {
                goals[e].figure = FootballFigures.figure(FootballFigures.GOAL, List.of(), homeKit.shirt());
            }
            for (Prop p : fans) {
                p.figure = null;
            }
            for (Prop p : benches) {
                p.figure = null;
            }
            flag.figure = null;
        }
    }

    private static List<Integer> rgb(Kit k) {
        return List.of(k.shirt(), k.trousers(), k.second(), k.helmet(), k.stripe(), k.number());
    }

    // ---- what doesn't move --------------------------------------------------------------------------------------------

    private int[] light = new int[0];
    private int zone;

    private void ground(Tableau t) {
        int[] g = t.sky.ground();
        if (!Arrays.equals(g, light) || zone != homeKit.shirt() || field.figure == null) {
            light = g;
            zone = homeKit.shirt();
            field.figure = FootballPaint.field(g[0], g[1], g[2], g[3], zone);
        }
        floor();
        String name = t.home.name().toUpperCase(Locale.ROOT);
        for (int e = 0; e < 2; e++) {
            Prop p = zones[e];
            p.on = true;
            p.at(place.dx(e == 0 ? -5 : 105, 0), LINES * place.yard(), place.dz(e == 0 ? -5 : 105, 0));
            // it lies there, read from the middle of the field: the top of its letters toward the end line
            p.turn.identity().rotateY((float) Math.toRadians(180 - place.yaw(e == 0 ? Math.PI : 0))).rotateX((float) -Math.PI / 2);
            double size = Math.min(6.4 / 7, 44.0 / letters(name)) * 40 * place.yard();
            p.size(size);
            int on = homeKit.shirt();
            if (p.words == null || !p.words.text().equals(name) || p.which != on) {
                p.words = new Prop.Words(name, apart(homeKit.second(), on) > 200 ? homeKit.second() : Kit.ink(on), false);
                p.which = on;
            }
        }
        for (int i = 0; i < 2; i++) { // the hosts' bench and the visitors', on the far side
            Prop p = benches[i];
            boolean up = i == 0 ? t.homeCheers : t.awayCheers;
            int jump = up && !t.empty ? 1 + (int) ((beat / 4 + i) % 2) : 0;
            p.on = true;
            put(p, i == 0 ? 35 : 65, -BENCH, 0, Math.PI / 2);
            p.size(place.man());
            change(p, FootballFigures.BENCH, List.of(String.valueOf(jump)), (i == 0 ? homeRgb : awayRgb).subList(0, 5));
        }
        for (int i = 0; i < FANS; i++) {
            Prop p = fans[i];
            double x = i * FootballFigures.FANS_LONG;
            boolean wave = !Double.isNaN(t.wave) && Math.abs(Math.IEEEremainder(x - t.wave, WAVES)) < FootballFigures.FANS_LONG / 2.0;
            int up = t.homeCheers ? 1 + (int) (((beat + i) / 4 + i) % 2) : wave ? 1 : 0;
            p.on = true;
            put(p, x, -CROWD, 0, Math.PI / 2);
            p.size(FootballFigures.YARDS * place.yard());
            change(p, FootballFigures.FANS, List.of(String.valueOf(up), String.valueOf(i % 3)), List.of(homeKit.shirt(), awayKit.second()));
        }
    }

    private static void change(Prop p, String item, List<String> words, List<Integer> rgb) {
        if (p.figure == null || !p.figure.words().equals(words) || !p.figure.rgb().equals(rgb)) {
            p.figure = new Figure(item, words, rgb);
        }
    }

    /** How long a word is in the game's letters, about, points. */
    static double letters(String s) {
        double sum = 0;
        for (char c : s.toCharArray()) {
            sum += c == 'I' ? 4 : c == ' ' ? 4 : "il.,'!".indexOf(c) >= 0 ? 2.5 : "tfk".indexOf(c) >= 0 ? 5 : 6;
        }
        return Math.max(1, sum);
    }

    private static double apart(int a, int b) {
        double r = (a >> 16 & 255) - (b >> 16 & 255);
        double g = (a >> 8 & 255) - (b >> 8 & 255);
        double u = (a & 255) - (b & 255);
        return Math.sqrt(2.5 * r * r + 4 * g * g + 2.5 * u * u);
    }

    private void line(Prop p, double x, int rgb) {
        p.on = !Double.isNaN(x);
        if (!p.on) {
            return;
        }
        p.which = (int) Math.round(x * 10); // never glides
        put(p, x, 0, rgb < 0 ? 0 : LINES, 0);
        p.size(FootballFigures.YARDS * place.yard());
        if (p.figure == null) {
            p.figure = rgb < 0 ? FootballFigures.figure(FootballFigures.STAKES, List.of()) : FootballFigures.figure(FootballFigures.LINE, List.of(), rgb);
        }
    }

    // ---- who moves ----------------------------------------------------------------------------------------------------

    private void man(Tableau t, int i) {
        Prop p = men[i];
        p.on = t.on[i];
        if (!p.on) {
            return;
        }
        boolean judge = Tableau.judge(i);
        double size = place.man();
        put(p, t.x[i], side(t.z[i]), t.up[i], t.heading[i]);
        p.sx = p.sz = size * (judge ? 1 : t.wide[i]);
        p.sy = size * (judge ? 1 : t.tall[i]);
        Head h = judge ? Head.AHEAD : looks(head[i], t.head[i]);
        if (pose[i] != t.pose[i] || head[i] != h || !t.number[i].equals(number[i])) {
            pose[i] = t.pose[i];
            head[i] = h;
            number[i] = t.number[i];
            Figure f = judge ? FootballFigures.judge(pose[i]) : FootballFigures.man(pose[i], h, number[i], Tableau.host(i) ? homeRgb : awayRgb);
            p.figure = f.equals(p.figure) ? p.figure : f; // there and back a leg comes by the same picture
        }
    }

    /** The same man in parts, each where its joint is and turned there, and his shadow on the grass. */
    private void parts(Tableau t, int i, boolean cut) {
        Prop[] of = limbs[i];
        if (!t.on[i]) {
            for (Prop p : of) {
                p.on = false;
            }
            return;
        }
        boolean judge = Tableau.judge(i);
        FootballFigures.Jointed man = FootballFigures.parts(t.pose[i], t.stride[i], judge);
        double wide = place.man() * (judge ? 1 : t.wide[i]);
        double tall = place.man() * (judge ? 1 : t.tall[i]);
        double x = place.dx(t.x[i], t.z[i]);
        double z = place.dz(t.x[i], t.z[i]);
        int looks = judge ? 0 : turned(i, Math.toDegrees(t.head[i]) / FootballFigures.STEP);
        faces.identity().rotateY((float) -Math.toRadians(place.yaw(t.heading[i])));
        for (int k = 0; k < FootballFigures.PARTS; k++) {
            FootballFigures.Limb l = man.limbs().get(k);
            Prop p = of[k];
            p.on = true;
            // what is right of somebody who looks south is west
            spot.set(-l.x() * wide / FootballFigures.TALL, l.y() * tall / FootballFigures.TALL, l.z() * wide / FootballFigures.TALL);
            faces.transform(spot);
            p.at(x + spot.x, t.up[i] * place.yard() + spot.y, z + spot.z);
            double[] m = l.turn();
            joint.set((float) m[0], (float) -m[3], (float) -m[6], (float) -m[1], (float) m[4], (float) m[7], (float) -m[2], (float) m[5], (float) m[8]);
            p.turn.set(faces).mul(new Quaternionf().setFromNormalized(joint));
            p.sx = p.sz = wide;
            p.sy = tall;
            List<Integer> rgb = Tableau.host(i) ? homeRgb : awayRgb;
            if (p.figure == null || !p.figure.words().getFirst().equals(l.word()) || !judge && p.figure.rgb() != rgb || k == 0 && !judge && (looks != steps[i] || !t.number[i].equals(number[i]))) {
                p.figure = FootballFigures.limb(l.word(), t.number[i], looks, rgb);
            }
        }
        number[i] = t.number[i];
        steps[i] = looks;
        Prop shade = of[FootballFigures.PARTS];
        if (shade.figure == null) {
            shade.figure = FootballFigures.figure(FootballFigures.SHADE, List.of());
        }
        double[] under = man.shade();
        // it follows every second moment: it is soft, and nobody counts its edges
        if (cut || !shade.on || (beat + i) % 2 == 0) {
            spot.set(-under[0] * wide / FootballFigures.TALL, FootballFigures.SHADE_UP * tall / FootballFigures.TALL, under[1] * wide / FootballFigures.TALL);
            faces.transform(spot);
            shade.at(x + spot.x, spot.y, z + spot.z);
            shade.turn.set(faces);
            shade.sx = under[2] * 2 * wide / FootballFigures.TALL;
            shade.sz = under[3] * 2 * wide / FootballFigures.TALL;
        }
        shade.on = true;
    }

    private final Quaternionf faces = new Quaternionf();
    private final Vector3d spot = new Vector3d();
    private final Matrix3f joint = new Matrix3f();
    /** So many steps each head is turned to its man's right. */
    private final int[] steps = new int[Tableau.ALL];

    /** A head keeps the step it is in until it has clearly left it. */
    private int turned(int man, double to) {
        int now = Math.abs(to - steps[man]) < 0.7 ? steps[man] : (int) Math.round(to);
        return Math.max(-FootballFigures.STEPS, Math.min(FootballFigures.STEPS, now));
    }

    private static Head looks(Head was, double off) {
        boolean still = was == Head.RIGHT && off > STRAIGHT || was == Head.LEFT && off < -STRAIGHT;
        return still ? was : off > TURNED ? Head.RIGHT : off < -TURNED ? Head.LEFT : Head.AHEAD;
    }

    /** Under who has the ball, and his name over him. */
    private void ring(Tableau t, boolean cut) {
        int i = t.holder;
        ring.on = i >= 0 && t.on[i];
        tag.on = ring.on && !t.name.isEmpty();
        if (!ring.on) {
            return;
        }
        double z = side(t.z[i]);
        ring.which = tag.which = i;
        put(ring, t.x[i], z, RING, 0);
        ring.size(3 * place.yard());
        if (ring.figure == null) {
            ring.figure = FootballFigures.figure(FootballFigures.RING, List.of(), SOFT);
        }
        double x = place.dx(wasX[i] - t.x[i], wasZ[i] - z) - place.dx(0, 0);
        double y = place.dz(wasX[i] - t.x[i], wasZ[i] - z) - place.dz(0, 0);
        boolean near = !cut && Math.hypot(wasX[i] - t.x[i], wasZ[i] - z) < 2;
        ring.late(near ? x : 0, 0, near ? y : 0);
        tag.late(ring.lateX, 0, ring.lateZ);
        if (tag.on) {
            boolean lies = switch (t.pose[i]) {
                case DOWN, DOWN_BALL, LIE, DIVE -> true;
                default -> false;
            };
            put(tag, t.x[i], z, (lies ? 1.6 : Place.MAN * t.tall[i] + (t.pose[i].name().startsWith("JOY") ? 1 : 0.35)) + t.up[i], 0);
            tag.turn.identity();
            double wide = table ? NAME : 3.4;
            double high = table ? NAME_HIGH : 0.9;
            tag.size(Math.min(high * 4, wide * 40 / letters(t.name)));
            if (tag.words == null || !tag.words.text().equals(t.name)) {
                tag.words = new Prop.Words(t.name, YELLOW, true);
            }
        }
    }

    /** The name over him on the table: at most so wide, and its rows no higher, blocks. */
    private static final double NAME = 0.5;
    private static final double NAME_HIGH = 0.075;

    private void flag(Tableau t, boolean cut) {
        int i = Tableau.BEARER;
        flag.on = t.on[i];
        if (!flag.on) {
            return;
        }
        // he carries the pole before him, and it flies out over the table's end: so it is seen from everywhere, and hides nobody
        double back = Math.sin(t.heading[i]) > 0 ? -1 : 1;
        put(flag, t.x[i], side(t.z[i] - back * 0.85), 0, t.heading[i] - back * Math.toRadians(52));
        flag.size(FootballFigures.YARDS * place.yard());
        flag.sy *= Math.max(0.05, t.flag);
        change(flag, FootballFigures.FLAG, List.of(String.valueOf(beat % FootballFigures.WAVES)), List.of(homeKit.shirt(), homeKit.second()));
    }

    private void ball(Tableau t, boolean cut) {
        System.arraycopy(balls[0], 0, balls[1], 0, 3);
        double size = place.man() * (table ? 1.55 : 1.25);
        double radius = 1.8 / 32 * size / place.yard();
        double[] now = balls[0];
        now[0] = t.ballX;
        now[1] = Math.max(radius, t.ballY);
        now[2] = t.ballZ;
        boolean far = Math.hypot(now[0] - balls[1][0], now[2] - balls[1][2]) > 8;
        flown = t.flies && !cut && !far ? flown + 1 : 0;
        ball.on = t.ball;
        if (ball.on) {
            put(ball, now[0], now[2], now[1], t.ballHeading);
            ball.turn.rotateX((float) -t.ballPitch);
            ball.size(size * (1 + 0.02 * Math.min(14, t.ballY)));
            boolean near = !cut && !far;
            ball.late(near ? place.dx(balls[1][0], balls[1][2]) - ball.x : 0, near ? (balls[1][1] - now[1]) * place.yard() : 0, near ? place.dz(balls[1][0], balls[1][2]) - ball.z : 0);
            if (ball.figure == null) {
                ball.figure = FootballFigures.figure(FootballFigures.BALL, List.of());
            }
        }
        // it leaves little clouds behind it, one at every moment, each where the ball was; the oldest is taken for the next one
        if (flown <= 1 || !ball.on) {
            for (Prop p : tail) {
                p.on = false;
            }
            return;
        }
        Prop p = tail[(int) (beat % TAIL)];
        double small = 0.5 * place.yard() * (table ? 1 : 0.8);
        put(p, balls[1][0], balls[1][2], balls[1][1], t.ballHeading);
        p.y -= small / 2;
        p.size(small);
        p.which++;
        p.on = true;
        if (p.figure == null) {
            p.figure = FootballFigures.figure(FootballFigures.TAIL, List.of(), CREAM);
        }
    }
}
