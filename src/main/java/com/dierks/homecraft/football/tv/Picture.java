package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Body;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The television picture of one play: what is where on the screen at any moment of its {@link Show}, as a broadcast shows it
 * from the side line. Grass, lines and crowd slide by under the camera ({@link Lens}) and end at the screen's edges, the
 * twenty-two stand before each other by who is nearer, the score runs along the foot, and the play's own sentence comes when
 * the play is over. Nothing of how a play ends is on the screen before that: not the score, not a name.
 *
 * <p>Pure: no server, no entities. A fixed list of {@link Slot}s, so whoever draws it needs one thing for each and moves it.
 */
public final class Picture {

    static final double WIDE = Lens.WIDE;
    static final double HIGH = Lens.HIGH;
    /** The top of the score strip. */
    static final double STRIP = 0.76;
    /** What slides goes this far under the screen's frame on either side. */
    static final double UNDER = 0.1;
    /** Behind the far side line: the foot of the wall before the crowd, and the crowd's. */
    private static final double WALL = Lens.FAR + 0.17;
    private static final double CROWD = Lens.FAR + 0.3;

    // how far before the wall the layers are; a footballer nearer to the camera is before one farther off
    private static final double GRASS = 0.112;
    private static final double LAYER = 0.0025;
    private static final double MEN = 0.13;
    private static final double MEN_DEEP = 0.04;
    private static final double BALL = 0.174;
    private static final double TAG = 0.177;
    private static final double BAND = 0.18;

    private static final int GREEN = 0x3F7A34;
    private static final int LIGHT_GREEN = 0x4A8A3D;
    private static final int LINE = 0xE9EFE6;
    private static final int BLUE = 0x2F6BFF;
    private static final int YELLOW = 0xFFE030;
    private static final int DARK = 0x14171C;
    private static final int PANEL = 0x23282F;

    private static final int STRIPES = 8;
    private static final int LINES = 15;
    private static final int TENS = 8;
    /** A footballer's letters to a yard of the picture: a good quarter bigger than life, or nobody would see him. */
    private static final double MAN = 8;
    /** His height on the screen in yards. */
    private static final double TALL = 2.75;

    private final List<Slot> all = new ArrayList<>();
    private final Slot grass = slot("grass");
    private final Slot nearEdge = slot("near edge");
    private final Slot nearLine = slot("near line");
    private final Slot farLine = slot("far line");
    private final Slot farEdge = slot("far edge");
    private final Slot wall = slot("wall");
    private final Slot stand = slot("stand");
    private final Slot[] stripes = slots("stripe", STRIPES);
    private final Slot[] benches = slots("bench", 4);
    private final Slot[] zones = slots("end zone", 2);
    private final Slot[] zoneNames = slots("end zone name", 2);
    private final Slot[] lines = slots("line", LINES);
    private final Slot[] tens = slots("ten yards", TENS);
    private final Slot[] crowds = slots("crowd", TENS);
    private final Slot scrimmage = slot("scrimmage");
    private final Slot first = slot("first down");
    private final Slot[] goals = slots("goal", 2);
    private final Slot ring = slot("ring");
    private final Slot shadow = slot("shadow");
    private final Slot[] men = slots("man", Show.MEN);
    private final Slot[] referees = slots("referee", Referees.MEN);
    private final Slot[] trail = slots("trail", 4);
    private final Slot ball = slot("ball");
    private final Slot tag = slot("name");

    private final Slot strip = slot("strip");
    private final Slot[] sides = slots("side", 2);
    private final Slot[] names = slots("side name", 2);
    private final Slot[] scores = slots("score", 2);
    private final Slot[] has = slots("has the ball", 2);
    private final Slot clock = slot("clock");
    private final Slot downPlate = slot("down plate");
    private final Slot down = slot("down");
    private final Slot spot = slot("spot");
    private final Slot band = slot("band");
    private final Slot words = slot("words");

    private final Team home;
    private final Team away;
    private final Kit homeKit;
    private final Kit awayKit;
    private final Kit visitors;

    private Play play;
    private Show show;
    private Lens lens;
    private Referees judges;
    private int homeBefore;
    private int awayBefore;
    /** How far each man has run by every {@link #STEP}, yards: his legs go by it. */
    private float[][] run;
    /** Who has the ball, or had it last, by every {@link #STEP}. */
    private Side[] having;
    /** Did they make it, and may start again from the first down? */
    private boolean firstDown;
    private static final double STEP = 0.05;
    /** So long the camera takes to make room for the sentence, seconds. */
    private static final double ROOM = 0.4;
    private final Frame frame = new Frame();
    private final Frame early = new Frame();

    public Picture(Team home, Team away) {
        this.home = home;
        this.away = away;
        this.homeKit = Kit.home(home);
        this.visitors = Kit.home(away);
        this.awayKit = visitors.visiting();
    }

    private Slot slot(String name) {
        Slot s = new Slot(name);
        all.add(s);
        return s;
    }

    private Slot[] slots(String name, int n) {
        Slot[] out = new Slot[n];
        for (int i = 0; i < n; i++) {
            out[i] = slot(name + " " + i);
        }
        return out;
    }

    /** Everything there ever is on the screen, always the same list. */
    public List<Slot> slots() {
        return Collections.unmodifiableList(all);
    }

    /** What {@link #play(Ready)} needs, worked out beforehand (a thing for the background). */
    public record Ready(Play play, Show show, int homeBefore, int awayBefore, Lens lens, float[][] run, Referees referees, Side[] having,
            boolean firstDown) {
    }

    public static Ready ready(Play play, Show show, int homeBefore, int awayBefore) {
        return ready(play, show, homeBefore, awayBefore, false);
    }

    /**
     * Makes a play ready for the screen. The score before it is what the strip says until it is over, and only then it tells
     * of the first down.
     */
    public static Ready ready(Play play, Show show, int homeBefore, int awayBefore, boolean firstDown) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        float[][] run = new float[Show.MEN][n];
        Frame f = new Frame();
        double[] x = new double[Show.MEN];
        double[] z = new double[Show.MEN];
        Side[] having = new Side[n];
        for (int k = 0; k < n; k++) {
            show.at(k * STEP, f);
            boolean held = k * STEP >= show.snapAt() && f.holder >= 0;
            having[k] = held ? f.holder < Show.MEN / 2 ? Side.HOME : Side.AWAY : k == 0 ? play.offense() : having[k - 1];
            for (int i = 0; i < Show.MEN; i++) {
                double step = k == 0 ? 0 : Math.hypot(f.x[i] - x[i], f.z[i] - z[i]);
                run[i][k] = (k == 0 ? i * 0.7f : run[i][k - 1]) + (float) (step > 1.5 ? 0 : step);
                x[i] = f.x[i];
                z[i] = f.z[i];
            }
        }
        return new Ready(play, show, homeBefore, awayBefore, new Lens(play, show), run, new Referees(play, show), having, firstDown);
    }

    public void play(Ready r) {
        play = r.play;
        show = r.show;
        lens = r.lens;
        run = r.run;
        judges = r.referees;
        having = r.having;
        firstDown = r.firstDown;
        homeBefore = r.homeBefore;
        awayBefore = r.awayBefore;
    }

    // ---- a moment ----------------------------------------------------------------------------------------------------

    private double mid;
    private double s;
    /**
     * Everything glides after the camera by about this, seconds. Letters change at once, though: which yards there are is
     * asked of the picture as it is seen, or a new one would flash up outside the frame.
     */
    private static final double LAG = 0.08;
    private double shownMid;
    /** Up the screen to a yard across the field, just now. */
    private double across = Lens.ACROSS;

    /** Along the screen, for a yard line. */
    private double sx(double x) {
        return WIDE / 2 + (x - mid) * s;
    }

    /** Up the screen, for a spot on the grass (yards from the middle of the field, the camera's side positive). */
    private double sy(double z) {
        return Lens.FAR - (z + Lens.HALF) * across;
    }

    /** Fills every slot with the moment {@code t} seconds into the show; after its end everything stays, the sentence too. */
    public void at(double t) {
        show.at(t, frame);
        mid = lens.middle(t);
        s = lens.yard(t);
        shownMid = lens.middle(t, LAG);
        across = Lens.ACROSS * (1 - room(t) / (Lens.FAR - STRIP));
        field();
        marks(t);
        men(t);
        referees(t);
        ball(t);
        strip(t);
        sentence(t);
    }

    private void field() {
        double near = sy(Lens.HALF);
        across(grass, STRIP, Lens.FAR, 0, GREEN);
        across(nearEdge, Math.min(STRIP, near - 0.3), near, 5, 0x35682C);
        across(nearLine, near - 0.06, near, 6, LINE);
        across(farLine, Lens.FAR, Lens.FAR + 0.05, 6, LINE);
        across(farEdge, Lens.FAR + 0.05, WALL, 0, 0x35682C);
        across(wall, WALL, CROWD, 1, 0x1F3558);
        across(stand, CROWD, HIGH + 0.02, 0, 0x23272F);
        double left = mid - WIDE / 2 / s;
        double right = mid + WIDE / 2 / s;
        for (Slot o : stripes) {
            o.off();
        }
        for (int i = (int) Math.floor(left / 10) - 1; i * 10 < right; i++) { // every second five yards is lighter
            if (i >= 0 && i < 10) {
                Slot o = stripes[Math.floorMod(i, STRIPES)];
                rect(o, sx(i * 10), sx(i * 10 + 5), near, Lens.FAR, 1, LIGHT_GREEN, i);
            }
        }
        for (Slot o : lines) {
            o.off();
        }
        for (int i = Math.max(-2, (int) Math.floor(left / 5)); i <= 22 && i * 5 <= right + 1; i++) {
            if (i == -1 || i == 21) {
                continue;
            }
            boolean edge = i <= 0 || i >= 20; // the goal lines and the end lines
            double half = edge ? 0.028 : 0.014;
            rect(lines[Math.floorMod(i, LINES)], sx(i * 5) - half, sx(i * 5) + half, near, Lens.FAR, 4, LINE, i);
        }
        for (int e = 0; e < 2; e++) {
            double x = e == 0 ? -10 : 100;
            rect(zones[e], sx(x), sx(x + 10), near, Lens.FAR, 2, homeKit.shirt(), 0);
            String name = home.name().toUpperCase(java.util.Locale.ROOT);
            Slot o = zoneNames[e];
            double middle = sx(x + 5);
            // it can't be cut at the screen's edge: a little of it hides behind the frame, and it comes up out of the paint
            double there = Math.min(1, (WIDE / 2 + 0.28 - 2.2 * s - Math.abs(middle - WIDE / 2)) / 0.7);
            if (there > 0) {
                // read from the field's middle: the left one turned to the right, the right one to the left
                double points = Fonts.wide(name);
                double long_ = Math.min(47, points * 1.05);
                o.on = true;
                o.which = 0;
                o.turn = e == 0 ? 90 : -90;
                o.x = middle + (e == 0 ? 1 : -1) * 2.2 * s; // the foot of its letters
                o.y = sy(0);
                o.w = 4.4 * s / 7 * 40;
                o.h = long_ * across / points * 40;
                o.deep = deep(3);
                int in = Kit.apart(homeKit.second(), homeKit.shirt()) > 200 ? homeKit.second() : Kit.ink(homeKit.shirt());
                int rgb = blend(homeKit.shirt(), in, Math.ceil(there * 8) / 8);
                if (!(o.look instanceof Look.Words w) || w.rgb() != rgb) {
                    o.look = new Look.Words(name, rgb, 0, false);
                }
            } else {
                o.off();
            }
        }
        for (int i = 0; i < TENS; i++) {
            tens[i].off();
            crowds[i].off();
        }
        for (int ten = (int) Math.floor((left - 7) / 10); ten * 10 - 7 < right; ten++) {
            letters(tens[Math.floorMod(ten, TENS)], ten, GRASSES);
            letters(crowds[Math.floorMod(ten, TENS)], ten, PEOPLE);
        }
        for (int i = 0; i < benches.length; i++) { // the hosts' bench, and the visitors'
            benches[i].off();
            letters(benches[i], i < 2 ? 3 + i : 4 + i, i < 2 ? HOSTS : GUESTS);
        }
    }

    private static int blend(int from, int to, double much) {
        int out = 0;
        for (int by = 0; by <= 16; by += 8) {
            int a = from >> by & 255;
            out |= (int) Math.round(a + ((to >> by & 255) - a) * much) << by;
        }
        return out;
    }

    // what a row of letters is
    private static final int GRASSES = 0;
    private static final int PEOPLE = 1;
    private static final int HOSTS = 2;
    private static final int GUESTS = 3;

    /** Ten yards of small marks (or of the crowd, or a bench) round a yard line, each yard a letter, none past the screen's edge. */
    private void letters(Slot o, int ten, int kind) {
        boolean crowd = kind != GRASSES;
        int from = ten * 10 - 5;
        if (!crowd && (from >= 110 || from + 10 <= -10)) {
            return;
        }
        StringBuilder b = new StringBuilder();
        StringBuilder over = new StringBuilder(crowd ? String.valueOf(FootballArt.BACK_TEN) : "");
        int seen = 0;
        double half = WIDE / 2 / s + 0.8;
        for (int yard = from; yard < from + 10; yard++) {
            boolean there = Math.abs(yard + 0.5 - shownMid) < half
                    && (crowd || yard >= -10 && yard < 110);
            if (there) {
                b.append(kind == PEOPLE ? FootballArt.crowd(yard) : crowd ? FootballArt.bench(yard, false) : yard < 0 || yard >= 100 ? FootballArt.bare(yard) : FootballArt.grass(yard)).append(FootballArt.CLOSE);
                if (crowd) {
                    over.append(kind == PEOPLE ? FootballArt.fans(yard) : FootballArt.bench(yard, true)).append(FootballArt.CLOSE);
                }
                seen++;
            } else {
                b.append(FootballArt.EMPTY_YARD);
                over.append(crowd ? String.valueOf(FootballArt.EMPTY_YARD) : "");
            }
        }
        if (seen == 0) {
            return;
        }
        int number = Math.min(ten, 10 - ten);
        boolean written = !crowd && number >= 1 && Math.abs(sx(ten * 10) - WIDE / 2) < WIDE / 2 - 0.3;
        o.on = true;
        o.which = ten;
        o.turn = 0;
        o.x = sx(ten * 10);
        o.w = s * 40 / (FootballArt.YARD / 2.0);
        if (kind == HOSTS || kind == GUESTS) {
            o.y = Lens.FAR + 0.09;
            o.h = 1.75;
            o.deep = deep(3);
        } else if (crowd) {
            o.y = CROWD;
            o.h = (HIGH + 0.02 - o.y) * 40 / (FootballArt.CROWD_HIGH / 2.0);
            o.deep = deep(2);
        } else {
            o.y = sy(Lens.HALF);
            o.h = 2 * Lens.HALF * across * 40 / (FootballArt.GRASS_HIGH / 2.0);
            o.deep = deep(5);
        }
        o.look = new Look.Drawn(b.toString(), 0xFFFFFF, over.toString(), kind == GUESTS ? awayKit.shirt() : homeKit.shirt(), 40,
                written ? number + " 0" : "", LINE);
    }

    private double deep(int layer) {
        return GRASS + layer * LAYER;
    }

    private void across(Slot o, double y0, double y1, int layer, int rgb) {
        rect(o, -UNDER, WIDE + UNDER, y0, y1, layer, rgb, 0);
    }

    /** A plain rectangle on the grass, ending at the screen's edges; none when nothing of it is seen. */
    private void rect(Slot o, double x0, double x1, double y0, double y1, int layer, int rgb, int which) {
        double a = Math.max(-UNDER, x0);
        double b = Math.min(WIDE + UNDER, x1);
        if (b - a < 0.004) {
            o.off();
            return;
        }
        plain(o, a, b, Math.max(y0, STRIP - 0.05), y1, deep(layer), rgb, which);
    }

    private static void plain(Slot o, double x0, double x1, double y0, double y1, double deep, int rgb, int which) {
        o.on = y1 > y0;
        o.which = which;
        o.x = x0;
        o.w = x1 - x0;
        o.y = y0;
        o.h = y1 - y0;
        o.deep = deep;
        if (!(o.look instanceof Look.Plain p) || p.rgb() != rgb) {
            o.look = new Look.Plain(rgb);
        }
    }

    /** Is a moment part of the extra point's own little scene? */
    private boolean extra(double t) {
        return show.extraAt() >= 0 && t >= show.extraAt();
    }

    /** The blue and the yellow line, and the goals. */
    private void marks(double t) {
        double near = sy(Lens.HALF);
        int way = play.offense().way();
        boolean downs = play.down() > 0 && play.kind().acted() && !extra(t);
        double to = play.x0() + way * play.togo();
        if (downs) {
            rect(scrimmage, sx(play.x0()) - 0.022, sx(play.x0()) + 0.022, near, Lens.FAR, 7, BLUE, 0);
        } else {
            scrimmage.off();
        }
        boolean kick = play.kind() == Kind.PUNT || play.kind() == Kind.FIELD_GOAL; // nobody wants to come that far then
        if (downs && !kick && play.togo() > 0 && to > 0.5 && to < 99.5) {
            rect(first, sx(to) - 0.026, sx(to) + 0.026, near, Lens.FAR, 7, YELLOW, 0);
        } else {
            first.off();
        }
        for (int e = 0; e < 2; e++) {
            Slot o = goals[e];
            double x = sx(e == 0 ? -10 : 110);
            if (Math.abs(x - WIDE / 2) > WIDE / 2 - 0.12) {
                o.off();
                continue;
            }
            o.on = true;
            o.x = x;
            o.w = s * 40 / (FootballArt.YARD / 2.0);
            o.h = o.w * 0.86;
            o.y = sy(0);
            o.deep = MEN + MEN_DEEP / 2;
            o.look = new Look.Drawn(String.valueOf(e == 0 ? FootballArt.GOAL_LEFT : FootballArt.GOAL_RIGHT), 0xFFFFFF, FootballArt.GOAL_W / 2.0, "Y", 0xFFD23C);
        }
    }

    // ---- the players and the ball ------------------------------------------------------------------------------------

    private static double deepOf(double z) {
        return MEN + MEN_DEEP * Math.max(0, Math.min(1, (z + 30) / 60));
    }

    private boolean inside(double x) {
        return Math.abs(x - WIDE / 2) < WIDE / 2 + 0.12;
    }

    private void men(double t) {
        ring.off();
        tag.off();
        for (int i = 0; i < Show.MEN; i++) {
            Slot o = men[i];
            double x = sx(frame.x[i]);
            if (!inside(x)) {
                o.off();
                continue;
            }
            int dir = (int) Math.round(frame.heading[i] / (2 * Math.PI) * FootballArt.DIRS);
            Pose pose = pose(i, t);
            o.on = true;
            o.x = x;
            o.y = sy(frame.z[i]);
            if (pose == Pose.JOY0) {
                o.y += 0.3 * s; // up in the air
            }
            o.w = o.h = MAN * s;
            o.deep = deepOf(frame.z[i]) + i * 1e-5;
            Kit kit = i < Show.MEN / 2 ? homeKit : awayKit;
            dir = Math.floorMod(dir, FootballArt.DIRS);
            if (!(o.look instanceof Look.Man m) || m.pose() != pose || m.dir() != dir) {
                o.look = new Look.Man(kit, pose, dir);
            }
            if (i == frame.holder && t >= show.snapAt()) {
                ring.on = true;
                ring.which = i;
                ring.x = o.x;
                ring.y = sy(frame.z[i]) - 0.32 * s;
                ring.w = ring.h = 4.6 * s;
                ring.deep = deep(8);
                ring.look = new Look.Drawn(String.valueOf(FootballArt.RING), YELLOW, FootballArt.RING_W / 2.0, "", 0);
                if (!frame.name.isEmpty()) {
                    double size = 1.15;
                    double half = Fonts.wide(frame.name) / 40 * size / 2 + 0.05;
                    tag.on = true;
                    tag.which = i;
                    tag.x = Math.max(half, Math.min(WIDE - half, o.x));
                    tag.y = Math.min(HIGH - 0.3, sy(frame.z[i]) + (pose == Pose.DOWN ? 2.5 : TALL + 0.35) * s);
                    tag.w = tag.h = size;
                    tag.deep = TAG;
                    tag.look = new Look.Words(frame.name, YELLOW, 0xFF101318, false);
                }
            }
        }
    }

    private void referees(double t) {
        for (int i = 0; i < referees.length; i++) {
            Slot o = referees[i];
            double x = sx(judges.x(i, t));
            if (!inside(x)) {
                o.off();
                continue;
            }
            double z = judges.z(i, t);
            Pose pose = judges.pose(i, t);
            o.on = true;
            o.x = x;
            o.w = o.h = MAN * s;
            o.y = sy(z) - (pose == Pose.JOY0 ? 0.75 / 40 * o.h : 0); // painted in the air, but he stands
            o.deep = deepOf(z) + 5e-4;
            o.look = new Look.Drawn(String.valueOf(FootballArt.referee(pose, judges.dir(i, t))), 0xFFFFFF, FootballArt.CELL / 2.0, "\u265F", 0x1C1C20);
        }
    }

    private Pose pose(int man, double t) {
        Body b = frame.body[man];
        int k = (int) Math.max(0, Math.min(run[man].length - 2, t / STEP));
        int back = Math.max(0, k - 2);
        double speed = (run[man][k + 1] - run[man][back]) / ((k + 1 - back) * STEP);
        return switch (b) {
            case STANDING -> speed > 1 ? running(man, k) : Pose.STAND;
            case SET -> speed > 1 ? running(man, k) : Pose.SET;
            case RUNNING -> speed > 0.8 ? running(man, k) : Pose.STAND;
            case BLOCKING -> Pose.BLOCK;
            case THROWING -> thrown(t) ? Pose.THROW : Pose.AIM;
            case KICKING -> Pose.KICK;
            case CATCHING -> Pose.CATCH;
            case DOWN -> Pose.DOWN;
            case JOY -> Math.floorMod((int) (t * 3.2 + man * 0.37), 2) == 0 ? Pose.JOY0 : Pose.JOY1;
        };
    }

    private Pose running(int man, int k) {
        return Pose.values()[Pose.RUN0.ordinal() + Math.floorMod((int) (run[man][k] / 0.9), 4)];
    }

    private boolean thrown(double t) {
        for (Cue c : show.cues()) {
            if (c.what() == Cue.What.THROW && t >= c.t() - 0.05 && t < c.t() + 3) {
                return true;
            }
        }
        return false;
    }

    /**
     * Up the screen, for something that high over the grass. The higher, the less a yard counts, so that no kick ever leaves
     * the screen over the top: everybody wants to see where it is.
     */
    private double sy(double z, double high) {
        double room = HIGH - 0.4 - sy(z);
        double up = high * s * 0.93;
        return sy(z) + up / Math.hypot(1, up / room);
    }

    private void ball(double t) {
        boolean held = frame.holder >= 0;
        double x = sx(frame.ballX);
        double y = sy(frame.ballZ, frame.ballY * (held ? 1.2 : 1));
        ball.on = inside(x);
        ball.which = 0;
        ball.x = x;
        ball.w = ball.h = (held ? 4.2 : 5.6 * (1 + 0.03 * Math.min(14, frame.ballY))) * s; // nearer to us when it is high
        ball.y = y - 0.1 * ball.h;
        ball.deep = held ? deepOf(frame.ballZ + 1.2) + 2e-4 : BALL;
        int tilt = 0;
        boolean flies = !held && frame.ballY > 0.4;
        if (flies) {
            show.at(t - 0.08, early);
            double dx = frame.ballX - early.ballX;
            double dy = frame.ballY - early.ballY;
            tilt = Math.abs(dy) < Math.abs(dx) * 0.25 ? 0 : dx * dy > 0 ? 1 : 2;
        }
        ball.look = drawn(FootballArt.ball(tilt), FootballArt.BALL_W, "\u25CF", 0xB5652F);
        shadow.on = !held && inside(x);
        shadow.x = x;
        shadow.y = sy(frame.ballZ) - 0.1 * 5 * s;
        shadow.w = shadow.h = 5 * s;
        shadow.deep = deep(8);
        shadow.look = drawn(FootballArt.SHADOW, FootballArt.BALL_W, "", 0);
        for (int i = 0; i < trail.length; i++) {
            Slot o = trail[i];
            o.off();
            double was = t - 0.07 * (i + 1);
            if (!flies || was < 0) {
                continue;
            }
            show.at(was, early);
            double bx = sx(early.ballX);
            double by = sy(early.ballZ, early.ballY);
            if (early.holder >= 0 || Math.abs(early.ballX - frame.ballX) > 6 * (i + 1) || !inside(bx)) {
                continue;
            }
            o.on = true;
            o.x = bx;
            o.w = o.h = (3.4 - 0.6 * i) * s;
            o.y = by - 0.15 * o.h;
            o.deep = BALL - 0.002;
            o.look = new Look.Words("\u25CF", i < 2 ? 0xF1E6D2 : 0xCFC9B0, 0, false);
        }
    }

    private static Look drawn(char letter, int wide, String instead, int rgb) {
        return new Look.Drawn(String.valueOf(letter), 0xFFFFFF, wide / 2.0, instead, rgb);
    }

    // ---- the score strip and the sentence ----------------------------------------------------------------------------

    /** The score at a moment: a touchdown's six when it is over, its extra point only when that was shown. */
    int score(Side side, double t) {
        int before = side == Side.HOME ? homeBefore : awayBefore;
        int after = side == Side.HOME ? play.homeScore() : play.awayScore();
        if (t < show.overAt()) {
            return before;
        }
        int more = play.xp() == Extra.GOOD ? 1 : play.xp() == Extra.TWO ? 2 : 0;
        if (play.td() == side && more > 0 && show.extraAt() >= 0 && t < pointOver()) {
            return Math.max(before, after - more);
        }
        return after;
    }

    private double pointOver() {
        double at = show.length();
        for (Cue c : show.cues()) {
            if (c.t() > show.extraAt() && (c.what() == Cue.What.GOOD || c.what() == Cue.What.NO_GOOD || c.what() == Cue.What.WHISTLE)) {
                return c.t();
            }
        }
        return at;
    }

    private void strip(double t) {
        plain(strip, -0.02, WIDE + 0.02, -0.02, STRIP, BAND, DARK, 0);
        double y0 = 0.09;
        double y1 = STRIP - 0.06;
        for (int i = 0; i < 2; i++) {
            Team team = i == 0 ? away : home;
            Side side = i == 0 ? Side.AWAY : Side.HOME;
            int rgb = i == 0 ? Kit.strip(visitors, homeKit) : homeKit.shirt();
            int ink = Kit.ink(rgb);
            double x0 = 0.1 + i * 3.05;
            plain(sides[i], x0, x0 + 2.97, y0, y1, BAND + LAYER, rgb, 0);
            String name = team.name().toUpperCase(java.util.Locale.ROOT);
            double size = Math.min(1.5, 1.7 * 40 / Fonts.wide(name));
            write(names[i], x0 + 0.3 + 0.88, (y0 + y1) / 2, size, new Look.Words(name, ink, 0, false));
            write(scores[i], x0 + 2.55, (y0 + y1) / 2, 2.3, new Look.Words(String.valueOf(score(side, t)), ink, 0, false));
            write(has[i], x0 + 0.17, (y0 + y1) / 2, 1.1, new Look.Words("\u25B6", ink, 0, false));
            has[i].on = having[(int) Math.max(0, Math.min(having.length - 1, t / STEP))] == side && play.kind().acted();
        }
        write(clock, 7.2, (y0 + y1) / 2, 1.5, new Look.Words((play.quarter() < 5 ? "Q" + play.quarter() : quarter(play.quarter())) + "  " + play.clock(), 0xFFFFFF, 0, false));
        String said = downs(t);
        plain(downPlate, 8.22, WIDE - 0.1, y0, y1, BAND + LAYER, said.isEmpty() ? DARK : PANEL, 0);
        write(down, spot().isEmpty() || extra(t) || made(t) ? 9.56 : 9.1, (y0 + y1) / 2, Math.min(1.5, 1.6 * 40 / Math.max(1, Fonts.wide(said))),
                new Look.Words(said, YELLOW, 0, false));
        write(spot, 10.4, (y0 + y1) / 2, 1.0, new Look.Words(spot(), 0xC9D2DC, 0, false));
        spot.on = !spot().isEmpty() && !said.isEmpty() && !extra(t) && !made(t);
    }

    static String quarter(int q) {
        return q <= 0 ? "" : q <= 4 ? new String[]{"1st", "2nd", "3rd", "4th"}[q - 1] : q == 5 ? "OT" : "OT" + (q - 4);
    }

    /** Is it over and a first down? */
    private boolean made(double t) {
        return firstDown && t >= show.overAt() + ROOM && !extra(t);
    }

    private String downs(double t) {
        if (made(t)) {
            return "First down!";
        }
        if (extra(t)) {
            return play.xp() == Extra.GOOD || play.xp() == Extra.MISS ? "Extra point" : "Going for 2";
        }
        if (play.kind() == Kind.KICKOFF) {
            return "Kickoff";
        }
        if (play.down() <= 0 || !play.kind().acted()) {
            return "";
        }
        double left = play.offense() == Side.AWAY ? play.x0() : 100 - play.x0();
        return quarter(play.down()) + " & " + (play.togo() >= left - 0.5 ? "Goal" : String.valueOf(play.togo()));
    }

    /** "IND 35", where it starts. */
    private String spot() {
        if (!play.kind().acted() || Double.isNaN(play.x0())) {
            return "";
        }
        int x = (int) Math.round(play.x0());
        return x == 50 ? "50" : x < 50 ? home.code() + " " + x : away.code() + " " + (100 - x);
    }

    private void write(Slot o, double x, double middle, double size, Look.Words look) {
        o.on = true;
        o.which = 0;
        o.x = x;
        o.w = o.h = size;
        o.y = middle - Fonts.MIDDLE / 40 * size;
        o.deep = BAND + 2 * LAYER;
        if (!look.equals(o.look)) {
            o.look = look;
        }
    }

    /** The sentence without what became of the extra point: that is still to be seen. */
    static String beforeThePoint(String text) {
        for (String says : new String[]{" The extra point", " Two-point try"}) {
            int at = text.indexOf(says);
            if (at > 0) {
                int end = text.indexOf(says.startsWith(" Two") ? "!" : ".", at);
                int stop = text.indexOf('.', at);
                end = end < 0 || stop >= 0 && stop < end ? stop : end;
                return (text.substring(0, at) + (end < 0 ? "" : text.substring(end + 1))).trim();
            }
        }
        return text;
    }

    /** The sentence as it stands at the foot of the picture. */
    private record Said(String text, String rows, double size, double high) {
    }

    private Said said;

    /** When it is told: when the play is over, and once more with the extra point at the very end. */
    private double since(double t) {
        return !play.kind().acted() ? Double.NEGATIVE_INFINITY : extra(t) ? show.length() - ROOM : show.overAt();
    }

    private Said said(double t) {
        // "(Shotgun)" and the like say nothing to somebody who saw it
        String text = play.text() == null ? "" : play.text().trim().replaceFirst("^\\([^)]*\\)\\s*(?=\\S)", "");
        if (show.extraAt() >= 0 && t < pointOver()) {
            text = beforeThePoint(text);
        }
        if (said == null || !said.text.equals(text)) {
            double size = 1.45;
            List<String> rows = Fonts.rows(text, (WIDE - 0.5) * 40 / size);
            for (double smaller : new double[]{1.2, 1.0, 0.85}) {
                if (rows.size() * size <= (size == 1.45 ? 1.45 : 2.4)) {
                    break;
                }
                size = smaller;
                rows = Fonts.rows(text, (WIDE - 0.5) * 40 / size);
            }
            for (double narrow = (WIDE - 1) * 40 / size; narrow > 100; narrow -= 20) { // rows of about the same length
                List<String> even = Fonts.rows(text, narrow);
                if (even.size() > rows.size()) {
                    break;
                }
                rows = even;
            }
            said = new Said(text, String.join("\n", rows), size, rows.size() * Fonts.ROW / 40 * size + 0.14);
        }
        return said;
    }

    /**
     * How much of the screen's foot the sentence takes (and a little for who went out over the line), blocks: the camera looks down on the field a little less then, and all
     * of it, from side line to side line, is seen over the sentence.
     */
    private double room(double t) {
        double part = Math.max(0, Math.min(1, (t - since(t)) / ROOM));
        return part == 0 || said(t).text.isEmpty() ? 0 : (said(t).high + 0.16) * part * part * (3 - 2 * part);
    }

    private void sentence(double t) {
        Said now = said(t);
        if (t < since(t) + ROOM * 0.75 || now.text.isEmpty()) {
            band.off();
            words.off();
            return;
        }
        plain(band, -0.02, WIDE + 0.02, STRIP, STRIP + now.high, BAND, DARK, 0);
        words.on = true;
        words.which = 0;
        words.x = WIDE / 2;
        words.y = STRIP + 0.07;
        words.w = words.h = now.size;
        words.deep = BAND + 2 * LAYER;
        words.look = new Look.Words(now.rows, 0xFFFFFF, 0, false);
    }
}
