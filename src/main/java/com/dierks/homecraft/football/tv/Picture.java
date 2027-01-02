package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Man;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Body;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The television picture of one play: what is where on the screen at any moment of its {@link Show}, as a broadcast shows it
 * from the side line. Grass, lines and crowd slide by under the camera ({@link Lens}) and end at the screen's edges, the
 * twenty-two stand before each other by who is nearer, the score runs along the foot, and the play's own sentence comes when
 * the play is over, as closed captions do: on dark glass over the picture, which never moves or changes its size for words.
 * Nothing of how a play ends is on the screen before that: not the score, not a name.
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
    /** The goal; then a ball between its posts, and then the near post once more. */
    private static final double GOAL = MEN + MEN_DEEP / 2;
    // a head is held a hair nearer than its man: whatever must never be covered is before that
    private static final double BALL = 0.187;
    private static final double TAG = 0.19;
    private static final double BAND = 0.193;

    private static final int BLUE = 0x2F6BFF;
    private static final int YELLOW = 0xFFE030;
    /** The mark under the one with the ball. */
    private static final int SOFT = 0xF4E27A;
    private static final int DARK = 0x14171C;
    private static final int PANEL = 0x23282F;
    private static final int GREY = 0xC9D2DC;

    private static final int STRIPES = 8;
    private static final int LINES = 15;
    private static final int TENS = 8;
    /** A footballer's letters to a yard of the picture: a good quarter bigger than life, or nobody would see him. */
    private static final double MAN = 7.2;
    /**
     * The one with the ball, and who has hold of him, are drawn as if they stood so many yards nearer: a man hides whoever is
     * less than nine yards behind him. Of these few he himself is the first.
     */
    private static final double STAR = 9;
    private static final double FIRST = 2.4;
    /** His height on the screen in yards. */
    private static final double TALL = 2.95;
    /** And when he lies there. */
    private static final double LIES = 1.3;
    /** The wave in the stands: yards a second, yards from one to the next, and how many of them are up. */
    private static final double WAVE = 27;
    private static final int WAVE_LONG = 85;
    private static final int WAVE_WIDE = 11;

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
    private final Slot[] markers = slots("marker", 2);
    private final Slot[] goals = slots("goal", 2);
    private final Slot nearPost = slot("near post");
    private final Slot ring = slot("ring");
    private final Slot shadow = slot("shadow");
    private final Slot[] men = slots("man", Show.MEN);
    private final Slot[] referees = slots("referee", Referees.MEN);
    private final Slot flag = slot("flag");
    private final Slot flagMan = slot("flag runner");
    private final Slot[] trail = slots("trail", 4);
    private final Slot ball = slot("ball");
    private final Slot tag = slot("name");
    private final Slot arrow = slot("arrow");
    private final Slot weather = slot("weather");

    private final Slot strip = slot("strip");
    private final Slot[] sides = slots("side", 2);
    private final Slot[] helmets = slots("helmet", 2);
    private final Slot[] names = slots("side name", 2);
    private final Slot[] scores = slots("score", 2);
    private final Slot[] lights = slots("timeouts left", 2);
    private final Slot has = slot("has the ball");
    private final Slot clock = slot("clock");
    private final Slot downPlate = slot("down plate");
    private final Slot down = slot("down");
    private final Slot spot = slot("spot");
    private final Slot band = glass("band");
    private final Slot words = fading("words");
    private final Slot cardPlate = slot("card");
    private final Slot cardEdge = slot("card edge");
    private final Slot cardTitle = slot("card title");
    private final Slot cardRows = slot("card rows");
    private final Slot badgePlate = slot("badge plate");
    private final Slot badge = slot("badge");
    private final Slot plate = glass("caption plate");
    private final Slot caption = fading("caption");
    private final Wipe.Pieces banner = new Wipe.Pieces(this::slot);

    private final Team home;
    private final Team away;
    private final Kit homeKit;
    private final Kit awayKit;
    private final Kit visitors;

    private Play play;
    private Show show;
    private Lens lens;
    private Referees judges;
    private Sky sky = Sky.DAY;
    private Cast cast = Cast.NOBODY;
    /** When each man sets out for his place and is who he is in this play; before it he is who he was. */
    private double[] sets = new double[Show.MEN];
    private Party party;
    private int homeBefore;
    private int awayBefore;
    /** How far each man has run by every {@link #STEP}, yards: his legs go by it. */
    private float[][] run;
    /** How far his legs have gone by every {@link #STEP}, as {@link Pose#run} counts it, and whether he goes at all or stands. */
    private float[][] legs;
    private boolean[][] goes;
    /** Which way his body and his head look by every {@link #STEP}. */
    private Ways ways;
    /** Who has the ball, or had it last, by every {@link #STEP}. */
    private Side[] having;
    /** Did they make it, and may start again from the first down? */
    private boolean firstDown;
    private static final double STEP = 0.05;
    /** So long after the whistle the sentence comes, seconds. */
    private static final double LOOKS = 0.6;
    /** And so long after it the strip tells of a first down. */
    private static final double TELLS = 0.4;
    private final Frame frame = new Frame();
    private final Frame early = new Frame();
    private Card card;
    private Badge corner;
    private Wipe wipe;
    private boolean empty;
    private boolean lively;
    private int[] timeouts;
    private String saying = "";
    private List<String> rows = List.of();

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

    private Slot fading(String name) {
        Slot s = slot(name);
        s.fades = true;
        return s;
    }

    private Slot glass(String name) {
        Slot s = fading(name);
        s.glass = true;
        s.look = Look.Glass.DARK;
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

    /** Big words in the middle of the picture, when nobody plays: what is on, how it stands, when it goes on. */
    public record Card(String title, List<String> rows) {
        public Card {
            rows = List.copyOf(rows);
        }
    }

    /** A little plate in the upper corner. */
    public record Badge(String text, int rgb) {
    }

    /** From the next moment on; null for none. */
    public void card(Card now) {
        card = now;
    }

    public void badge(Badge now) {
        corner = now;
    }

    /** What sweeps over the picture into a replay and out of it; null for none. */
    void wipe(Wipe now) {
        wipe = now;
    }

    /** Nobody is on the field: before the game, in the long break, and when it is over. */
    public void empty(boolean now) {
        empty = now;
    }

    /** Whoever waits after a scene moves a little, for as long as it takes: a game that is followed has long breaks. */
    public void lively(boolean now) {
        lively = now;
    }

    /** How many timeouts the home team and the visitors have left, a round light for each; null: not told, and no lights. */
    public void timeouts(int[] left) {
        timeouts = left;
    }

    /** What the announcer says just now, or "": it is written over the sentence. */
    public void caption(String words) {
        if (!words.equals(saying)) {
            saying = words;
            String line = "Hank: \"" + words + "\"";
            rows = words.isEmpty() ? List.of() : Fonts.even(line, Fonts.rows(line, (WIDE - 0.6) * 40), (WIDE - 1) * 40);
            foot = Double.NaN;
        }
    }

    /** The light and the weather of the show. */
    public void sky(Sky now) {
        sky = now;
    }

    /** What {@link #play(Ready)} needs, worked out beforehand (a thing for the background). */
    public record Ready(Play play, Show show, int homeBefore, int awayBefore, Lens lens, float[][] run, float[][] legs, boolean[][] goes, Ways ways, Referees referees, Side[] having,
            boolean firstDown, Cast cast, double[] sets, Party party) {

        /** Do they come from where the play before left them? */
        boolean walks() {
            return !cutAtOnce(show);
        }

        /** The same with other words, another clock and score. */
        Ready telling(Play words) {
            return new Ready(words, show, words.homeScore(), words.awayScore(), lens, run, legs, goes, ways, referees, having, firstDown, cast, sets, party);
        }
    }

    /** What stays from one play to the next: where the camera looks and where the referees stand. */
    record End(double[] lens, double[][] referees) {

        static End of(Play play, Show show, End last) {
            boolean cut = last == null || cutAtOnce(show);
            return new End(new Lens(play, show, cut ? null : last.lens).end(), new Referees(play, show, cut ? null : last.referees).end());
        }
    }

    /** Is everybody somewhere else as soon as it begins, instead of walking there? */
    private static boolean cutAtOnce(Show show) {
        return !show.cues().isEmpty() && show.cues().getFirst().what() == Cue.What.CUT && show.cues().getFirst().t() <= 0;
    }

    public static Ready ready(Play play, Show show, int homeBefore, int awayBefore) {
        return ready(play, show, homeBefore, awayBefore, false);
    }

    public static Ready ready(Play play, Show show, int homeBefore, int awayBefore, boolean firstDown) {
        return ready(play, show, homeBefore, awayBefore, firstDown, Cast.NOBODY, null);
    }

    /**
     * Makes a play ready for the screen. The score before it is what the strip says until it is over, and only then it tells
     * of the first down.
     *
     * @param last how the play before left the screen, or null
     */
    static Ready ready(Play play, Show show, int homeBefore, int awayBefore, boolean firstDown, Cast cast, End last) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        float[][] run = new float[Show.MEN][n];
        float[][] legs = new float[Show.MEN][n];
        Frame f = new Frame();
        double[] x = new double[Show.MEN];
        double[] z = new double[Show.MEN];
        double[] fromX = new double[Show.MEN];
        double[] fromZ = new double[Show.MEN];
        double[] sets = new double[Show.MEN];
        double[] most = new double[Show.MEN];
        double[] goesMost = new double[Show.MEN];
        Ways ways = new Ways(Show.MEN, n);
        Side[] having = new Side[n];
        for (int k = 0; k < n; k++) {
            show.at(k * STEP, f);
            boolean held = k * STEP >= show.snapAt() && f.holder >= 0;
            having[k] = held ? f.holder < Show.MEN / 2 ? Side.HOME : Side.AWAY : k == 0 ? play.offense() : having[k - 1];
            for (int i = 0; i < Show.MEN; i++) {
                double step = k == 0 ? 0 : Math.hypot(f.x[i] - x[i], f.z[i] - z[i]);
                step = step > 1.5 ? 0 : step;
                run[i][k] = (k == 0 ? 0 : run[i][k - 1]) + (float) step;
                legs[i][k] = (k == 0 ? i * 0.7f : legs[i][k - 1]) + (float) (step * pace(step / STEP));
                ways.put(i, k, f.heading[i], f.head[i]);
                x[i] = f.x[i];
                z[i] = f.z[i];
                if (k == 0) {
                    fromX[i] = x[i];
                    fromZ[i] = z[i];
                }
                if (step > most[i] && k * STEP < show.snapAt() && f.body[i] != Body.DOWN) {
                    most[i] = step;
                    goesMost[i] = k * STEP;
                }
                if (sets[i] == (k - 1) * STEP && k * STEP < show.snapAt() && !cutAtOnce(show)
                        && (f.body[i] == Body.DOWN || Math.hypot(x[i] - fromX[i], z[i] - fromZ[i]) < 0.8)) {
                    sets[i] = k * STEP;
                }
            }
        }
        for (int i = 0; i < Show.MEN; i++) {
            if (sets[i] > show.snapAt() - 2 * STEP) { // he hardly has to move: then while he moves, not in his stance
                sets[i] = goesMost[i];
            }
        }
        boolean[][] goes = new boolean[Show.MEN][n];
        for (int i = 0; i < Show.MEN; i++) {
            for (int k = 0; k < n; k++) {
                int from = Math.max(0, k - 2);
                int to = Math.min(n - 1, k + 2);
                double speed = to == from ? 0 : (run[i][to] - run[i][from]) / ((to - from) * STEP);
                goes[i][k] = speed > (k > 0 && goes[i][k - 1] ? Referees.STANDS * 0.7 : Referees.STANDS);
            }
        }
        boolean cut = last == null || cutAtOnce(show);
        return new Ready(play, show, homeBefore, awayBefore, new Lens(play, show, cut ? null : last.lens), run, legs, goes, ways,
                new Referees(play, show, cut ? null : last.referees), having, firstDown, cast, sets, new Party(play, show));
    }

    /** The slower a man goes the shorter his steps: so many times quicker do his legs move for a yard than in a run. */
    static double pace(double speed) {
        return 1 + 1.5 * Math.max(0, Math.min(1, (4.5 - speed) / 3.7));
    }

    public void play(Ready r) {
        play = r.play;
        show = r.show;
        lens = r.lens;
        run = r.run;
        legs = r.legs;
        goes = r.goes;
        ways = r.ways;
        judges = r.referees;
        having = r.having;
        firstDown = r.firstDown;
        homeBefore = r.homeBefore;
        awayBefore = r.awayBefore;
        cast = r.cast;
        sets = r.sets;
        party = r.party;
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
        now = t;
        look(t, frame);
        mid = lens.middle(t);
        s = lens.yard(t);
        shownMid = lens.middle(t, LAG);
        across = lens.across(t);
        field(t);
        marks(t);
        men(t);
        flag(t);
        referees(t);
        ball(t);
        weather(t);
        if (empty) {
            for (Slot[] some : new Slot[][]{men, referees, trail, {ring, shadow, ball, tag, arrow, flag, flagMan}}) {
                for (Slot o : some) {
                    o.off();
                }
            }
        }
        if (card != null) { // no name looks out from behind it
            tag.off();
            arrow.off();
        }
        strip(t);
        sentence(t);
        card();
        badge();
        announcer(t);
        banner.at(wipe);
    }

    /** A moment of the show, and what the one who scored does with the ball after it. */
    private void look(double t, Frame into) {
        show.at(t, into);
        party.spike(t, into);
        if (lively) {
            idle(t - waitsFrom(), !play.kind().acted(), into);
        }
    }

    /** From when on nothing happens any more but waiting. */
    private double waitsFrom() {
        return play.kind().acted() ? show.length() + 0.5 : show.breaksAt() > 0 ? show.breaksAt() : show.length();
    }

    /** Whoever waits shifts his weight, takes half a step, and looks round now and then: nobody ever stands like a stone. */
    private static void idle(double waits, boolean rests, Frame into) {
        if (waits <= 0) {
            return;
        }
        for (int i = 0; rests && i < Show.MEN; i++) { // nobody lies there or crouches through a break
            double up = waits - 0.5 - i * 7 % 11 * 0.25;
            into.body[i] = up < 0 ? into.body[i] : into.body[i] == Body.DOWN && up < 0.7 ? Body.RISING : Body.STANDING;
        }
        double much = Math.min(1, waits / 1.5);
        for (int i = 0; i < Show.MEN; i++) {
            if (into.body[i] != Body.STANDING && into.body[i] != Body.RUNNING) {
                continue;
            }
            into.x[i] += much * 0.16 * Math.sin(waits * (0.55 + 0.05 * (i * 7 % 5)) + i * 1.7);
            into.z[i] += much * 0.12 * Math.sin(waits * (0.43 + 0.04 * (i * 5 % 7)) + i * 2.3);
        }
    }

    /** How far he has turned his head by then: he looks at somebody else for a while, then back. */
    private int looks(int man, double t) {
        double waits = t - waitsFrom() - 1;
        if (!lively || waits <= 0 || frame.body[man] != Body.STANDING && frame.body[man] != Body.RUNNING) {
            return Ways.AHEAD;
        }
        int turn = (int) Math.floor(waits / (2.6 + 0.3 * (man * 7 % 5)) + man * 0.37);
        return new int[]{Ways.AHEAD, Ways.RIGHT, Ways.AHEAD, Ways.AHEAD, Ways.LEFT, Ways.AHEAD, Ways.RIGHT, Ways.AHEAD, Ways.AHEAD, Ways.LEFT, Ways.LEFT, Ways.AHEAD}[Math.floorMod(turn * 5 + man * 3, 12)];
    }

    private void field(double t) {
        double near = sy(Lens.HALF);
        across(grass, STRIP, Lens.FAR + 0.03, 0, sky.green); // a little under the line, or the black wall shows between them
        across(nearEdge, Math.min(STRIP, near - 0.3), near, 4, sky.edge);
        across(nearLine, near - 0.06, near, 5, sky.line);
        across(farLine, Lens.FAR, Lens.FAR + 0.05, 5, sky.line);
        across(farEdge, Lens.FAR + 0.05, WALL, 0, sky.edge);
        across(wall, WALL, CROWD, 1, sky.wall);
        across(stand, CROWD, HIGH + 0.02, 0, 0x23272F);
        double left = mid - WIDE / 2 / s;
        double right = mid + WIDE / 2 / s;
        for (Slot o : stripes) {
            o.off();
        }
        for (int i = (int) Math.floor(left / 10) - 1; i * 10 < right; i++) { // every second five yards is lighter
            if (i >= 0 && i < 10) {
                Slot o = stripes[Math.floorMod(i, STRIPES)];
                rect(o, sx(i * 10), sx(i * 10 + 5), near, Lens.FAR, 1, sky.lightGreen, i);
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
            rect(lines[Math.floorMod(i, LINES)], sx(i * 5) - half, sx(i * 5) + half, near, Lens.FAR, 4, sky.line, i);
        }
        for (int e = 0; e < 2; e++) {
            double x = e == 0 ? -10 : 100;
            rect(zones[e], sx(x), sx(x + 10), near, Lens.FAR, 2, homeKit.shirt(), 0);
            String name = home.name().toUpperCase(java.util.Locale.ROOT);
            Slot o = zoneNames[e];
            double middle = sx(x + 5);
            // it can't be cut at the screen's edge: a little of it hides behind the frame, and it comes up out of the paint
            double there = Math.min(1, (WIDE / 2 + 0.22 - 2.2 * s - Math.abs(middle - WIDE / 2)) / 0.7);
            if (there > 0) {
                // read from the field's middle: the left one turned to the right, the right one to the left
                double points = Fonts.wide(name);
                double foot = Math.max(STRIP, near); // the near line may lie under the strip
                double long_ = Math.min((Lens.FAR - foot) * 0.9, points * 1.05 * across);
                o.on = true;
                o.which = 0;
                o.turn = e == 0 ? 90 : -90;
                o.x = middle + (e == 0 ? 1 : -1) * 4.4 / 7 * 5.5 * s; // the foot of the row: its letters stand two points over it, seven high
                o.y = (Lens.FAR + foot) / 2;
                o.w = 4.4 * s / 7 * 40;
                o.h = long_ / points * 40;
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
            letters(tens[Math.floorMod(ten, TENS)], ten, GRASSES, t);
            letters(crowds[Math.floorMod(ten, TENS)], ten, PEOPLE, t);
        }
        for (int i = 0; i < benches.length; i++) { // the hosts' bench, and the visitors'
            bench(benches[i], i < 2 ? 3 + i : 4 + i, i < 2 ? Side.HOME : Side.AWAY, t);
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

    /** Ten yards of a team's bench, men as big as those on the field. */
    private void bench(Slot o, int ten, Side side, double t) {
        int from = ten * 10 - 5;
        int jump = party.cheers(side, t) ? 1 + ((int) (t * 3.4) + ten & 1) : 0;
        double half = (WIDE / 2 + 0.125) / s;
        List<FootballArt.Stroke> strokes = new ArrayList<>();
        o.on = false;
        for (FootballArt.Ink ink : FootballArt.BENCH_INKS) {
            StringBuilder b = new StringBuilder(strokes.isEmpty() ? "" : FootballArt.BENCH_BACK);
            for (int yard = from; yard < from + 10; yard++) {
                boolean there = Math.abs(yard + 0.5 - shownMid) < half;
                b.append(there ? "" + FootballArt.bench(yard, ink, jump) + FootballArt.BENCH_CLOSE : FootballArt.BENCH_EMPTY);
                o.on |= there;
            }
            strokes.add(new FootballArt.Stroke(b.toString(), ink, false));
        }
        o.which = ten;
        o.turn = 0;
        o.x = sx(ten * 10);
        o.w = o.h = s * 40 / FootballArt.BENCH_YARD;
        o.y = Math.min(Lens.FAR + 0.05, HIGH + 0.08 - FootballArt.BENCH_UP / 160.0 * o.h); // no head over the screen's upper edge
        o.deep = deep(6) + LAYER / 3; // before the lines: their feet may be on them
        o.look = new Look.Bench(side == Side.HOME ? homeKit : awayKit, strokes);
    }

    /** Ten yards of small marks (or of the crowd) round a yard line, each yard a letter, none past the screen's edge. */
    private void letters(Slot o, int ten, int kind, double t) {
        boolean crowd = kind != GRASSES;
        int from = ten * 10 - 5;
        if (!crowd && (from >= 110 || from + 10 <= -10)) {
            return;
        }
        StringBuilder b = new StringBuilder();
        StringBuilder over = new StringBuilder(crowd ? String.valueOf(FootballArt.BACK_TEN) : "");
        int seen = 0;
        double half = (WIDE / 2 + 0.125) / s;
        for (int yard = from; yard < from + 10; yard++) {
            boolean there = Math.abs(yard + 0.5 - shownMid) < half
                    && (crowd || yard >= -10 && yard < 110);
            if (there) {
                b.append(kind == PEOPLE ? FootballArt.crowd(yard, up(yard, t)) : yard < 0 || yard >= 100 ? FootballArt.bare(yard) : FootballArt.grass(yard)).append(FootballArt.CLOSE);
                if (crowd) {
                    over.append(FootballArt.fans(yard, up(yard, t))).append(FootballArt.CLOSE);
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
        if (crowd) {
            o.y = CROWD;
            o.h = (HIGH + 0.02 - o.y) * 40 / (FootballArt.CROWD_HIGH / 2.0);
            o.deep = deep(2);
        } else {
            o.y = sy(Lens.HALF);
            o.h = 2 * Lens.HALF * across * 40 / (FootballArt.GRASS_HIGH / 2.0);
            o.deep = deep(5);
        }
        o.look = new Look.Drawn(b.toString(), crowd ? sky.stands : sky.grass, over.toString(), dim(homeKit.shirt(), sky.stands), 40,
                written ? number + " 0" : "", sky.line);
    }

    /** Is the crowd over that yard on its feet: for a score of the home team, or because the wave comes by in a break? */
    private boolean up(int yard, double t) {
        if (party.cheers(Side.HOME, t)) {
            return ((int) (t * 3.2) + (yard * 7 >> 1) & 1) == 0 || (yard * 13 & 7) == 0;
        }
        boolean rests = play.kind() == Kind.TIMEOUT || play.kind() == Kind.PERIOD;
        return rests && t > 0 && Math.floorMod((int) Math.floor(yard + 40 - t * WAVE), WAVE_LONG) < WAVE_WIDE;
    }

    private static int dim(int rgb, int by) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) {
            out |= (rgb >> s & 255) * (by >> s & 255) / 255 << s;
        }
        return out;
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
            rect(scrimmage, sx(play.x0()) - 0.022, sx(play.x0()) + 0.022, near, Lens.FAR, 6, BLUE, 0);
        } else {
            scrimmage.off();
        }
        boolean kick = play.kind() == Kind.PUNT || play.kind() == Kind.FIELD_GOAL; // nobody wants to come that far then
        if (downs && !kick && play.togo() > 0 && to > 0.5 && to < 99.5) {
            rect(first, sx(to) - 0.026, sx(to) + 0.026, near, Lens.FAR, 6, YELLOW, 0);
        } else {
            first.off();
        }
        for (int i = 0; i < 2; i++) { // the orange stakes beside it, at the far side line and at ours
            Slot o = markers[i];
            o.on = first.on && inside(sx(to)) && !under(near);
            o.x = sx(to);
            o.y = i == 0 ? Lens.FAR + 0.03 : near - 0.02;
            o.w = o.h = 5 * s;
            o.deep = i == 0 ? MEN - LAYER / 2 : MEN + MEN_DEEP + LAYER;
            o.look = drawn(FootballArt.MARKER, FootballArt.MARKER_W / 2.0, "\u25CF", 0xFF8A1E);
        }
        nearPost.off();
        for (int e = 0; e < 2; e++) {
            Slot o = goals[e];
            double x = sx(e == 0 ? -10 : 110);
            if (Math.abs(x - WIDE / 2) > WIDE / 2 + UNDER - Lens.POSTS * s) { // nothing of it past the frame
                o.off();
                continue;
            }
            o.on = true;
            o.x = x;
            o.w = s * 40 / (FootballArt.YARD / 2.0);
            o.h = o.w * 0.86;
            o.y = sy(0);
            o.deep = GOAL;
            o.look = new Look.Drawn(String.valueOf(e == 0 ? FootballArt.GOAL_LEFT : FootballArt.GOAL_RIGHT), 0xFFFFFF, FootballArt.GOAL_W / 2.0, "Y", 0xFFD23C);
            nearPost.on = true; // never both goals in one picture
            nearPost.which = e;
            nearPost.x = x;
            nearPost.w = o.w;
            nearPost.h = o.h;
            nearPost.y = o.y;
            nearPost.deep = GOAL + 2 * LAYER;
            nearPost.look = new Look.Drawn(String.valueOf(e == 0 ? FootballArt.NEAR_POST_LEFT : FootballArt.NEAR_POST_RIGHT), 0xFFFFFF, FootballArt.GOAL_W / 2.0, "", 0);
        }
    }

    // ---- the players and the ball ------------------------------------------------------------------------------------

    private static double deepOf(double z) {
        return MEN + MEN_DEEP * Math.max(0, Math.min(1, (z + 28) / 68));
    }

    /** Nobody's head or hands over the screen's upper edge. */
    private static double below(Slot o, double y, Pose pose) {
        double high = switch (pose) {
            case CROSS -> 20.5;
            case UP0, UP1, UP2, UP3, UP4, UP5, UP6, UP7, JOY0, JOY1, JOY_BALL0, JOY_BALL1, CATCH, DANCE0, DANCE1 -> 19.5;
            default -> 16;
        };
        return Math.min(y, HIGH + 0.08 - high / 40 * o.h);
    }

    /** Does a man standing there have even his helmet under the score strip? */
    private static boolean under(double y) {
        return y < -0.04;
    }

    /** The colour of a shadow there: darker grass, or darker paint. */
    private int shade(double x) {
        boolean zone = x > -10 && x < 0 || x > 100 && x < 110;
        return zone ? blend(0, homeKit.shirt(), 0.7) : sky.shade;
    }

    private boolean inside(double x) {
        return Math.abs(x - WIDE / 2) < WIDE / 2 + 0.12;
    }

    private void men(double t) {
        ring.off();
        tag.off();
        arrow.off();
        for (int i = 0; i < Show.MEN; i++) {
            Slot o = men[i];
            double x = sx(frame.x[i]);
            if (!inside(x) || under(sy(frame.z[i]))) {
                o.off();
                continue;
            }
            int dir = ways.dir(i, step(i, t));
            int head = ways.head(i, step(i, t));
            head = head == Ways.AHEAD ? looks(i, t) : head;
            Pose pose = pose(i, t);
            // the ball is in the picture of who has it, and in nobody else's
            pose = i == frame.holder ? pose.withBall() : pose == Pose.AIM ? Pose.THROW : pose == Pose.GIVE ? Pose.STAND : pose;
            o.on = true;
            o.x = x;
            o.y = sy(frame.z[i]);
            if (pose == Pose.JOY0) {
                o.y += 0.3 * s; // up in the air
            }
            Man who = t < sets[i] ? cast.was()[i] : extra(t) ? cast.point()[i] : cast.now()[i];
            double[] build = Cast.build(who, frame.role[i]);
            o.w = MAN * s * build[0];
            o.h = MAN * s * build[1];
            if (pose == Pose.SNAP && frame.holder < 0) { // big or small, his hand is on the ball
                double way = Math.cos(2 * Math.PI * dir / FootballArt.DIRS);
                double off = sx(frame.ballX) - (x + Math.signum(way) * FootballArt.SNAP_REACH / 40 * o.w);
                o.x += Math.abs(way) > 0.9 && Math.abs(off) < 0.7 * s ? off : 0;
            }
            // who has the ball is before whoever comes near him: it is him one wants to see
            o.y = below(o, o.y, pose);
            o.deep = deepOf(frame.z[i] + (i == frame.holder || i == party.dancer(t) ? STAR + FIRST : holds(i) ? STAR : 0)) + i * 1e-5;
            Kit kit = i < Show.MEN / 2 ? homeKit : awayKit;
            int shade = shade(frame.x[i]);
            String number = who.number();
            if (!(o.look instanceof Look.Man m) || m.pose() != pose || m.dir() != dir || m.head() != head || !m.number().equals(number) || m.shade() != shade) {
                o.look = new Look.Man(kit, pose, dir, head, number, shade);
            }
            if ((i == frame.holder || i == party.dancer(t)) && (t >= show.snapAt() || !play.kind().acted())) {
                ring.on = true;
                ring.which = i;
                ring.x = o.x;
                ring.w = ring.h = MAN * s;
                put(ring, sy(frame.z[i]));
                ring.deep = o.deep - 4e-4; // with him before the others: in a heap one sees at once who has it
                ring.look = new Look.Drawn(String.valueOf(FootballArt.RING), SOFT, FootballArt.RING_W / 4.0, "", 0);
                late(t, i, ring);
                if (!frame.name.isEmpty()) {
                    double size = 1.15;
                    String name = number.isEmpty() ? frame.name : number + " " + frame.name;
                    double half = Fonts.wide(name) / 40 * size / 2 + 0.05;
                    tag.on = true;
                    tag.which = i;
                    tag.x = Math.max(half, Math.min(WIDE - half, o.x));
                    double crown = sy(frame.z[i]) + (pose == Pose.DOWN ? 2 : TALL * build[1]) * s;
                    tag.y = Math.min(HIGH - 0.3, crown + 0.17);
                    tag.w = tag.h = size;
                    tag.deep = TAG;
                    tag.look = new Look.Words(name, YELLOW, 0xFF101318, false);
                    late(t, i, tag);
                    // whose name it is, when somebody stands right behind him: its point is on his helmet
                    arrow.on = tag.y > crown + 0.1;
                    arrow.which = i;
                    arrow.x = o.x;
                    arrow.w = arrow.h = 2;
                    put(arrow, tag.y - 0.08);
                    arrow.deep = TAG - LAYER / 2;
                    arrow.look = new Look.Drawn(String.valueOf(FootballArt.POINTER), YELLOW, FootballArt.BALL / 4.0, "", 0);
                    late(t, i, arrow);
                }
            }
        }
    }

    /**
     * Where that man is seen just now, for something that comes up with him: he himself is still on his way to where he will be
     * in a moment ({@link TvStage} glides), and what is new must not wait there for him.
     */
    private void late(double t, int man, Slot o) {
        double was = Math.max(0, t - SEEN);
        if (extra(t) != extra(was)) {
            return;
        }
        look(was, early);
        o.lateX = WIDE / 2 + (early.x[man] - lens.middle(was)) * lens.yard(was) - sx(frame.x[man]);
        o.lateY = -(early.z[man] - frame.z[man]) * across;
    }

    private static final double SEEN = 0.1;

    /** Has he hold of the one with the ball, or lies there with him? */
    private boolean holds(int man) {
        Body b = frame.body[man];
        return frame.holder >= 0 && (b == Body.WRAPPING || b == Body.FALLING || b == Body.DOWN || b == Body.RISING)
                && Math.hypot(frame.x[man] - frame.x[frame.holder], frame.z[man] - frame.z[frame.holder]) < FIRST - 0.3; // farther off he would come before him again
    }

    private void referees(double t) {
        for (int i = 0; i < referees.length; i++) {
            Slot o = referees[i];
            double x = sx(judges.x(i, t));
            if (!inside(x) || under(sy(judges.z(i, t)))) {
                o.off();
                continue;
            }
            double z = judges.z(i, t);
            Pose pose = judges.pose(i, t);
            o.on = true;
            o.x = x;
            o.w = o.h = MAN * s;
            // painted in the air, but he stands; at the far line he comes in a little rather than stick out over the screen
            o.y = below(o, sy(z) - (pose == Pose.JOY0 ? 1.5 / 40 * o.h : 0), pose);
            o.deep = MEN - 1e-3 + z * 1e-5; // never before a player: it is them one wants to see
            o.which = 0;
            o.look = new Look.Drawn(String.valueOf(FootballArt.referee(pose, judges.dir(i, t))), 0xDADADA, FootballArt.refereeWide(), "\u265F", 0x1C1C20);
        }
    }

    /** Somebody runs along the end line with the home team's big flag when they have scored a touchdown. */
    private void flag(double t) {
        double along = party.flag(t);
        flag.off();
        flagMan.off();
        double x = sx(Party.FLAG_AT);
        if (Double.isNaN(along) || !inside(x + 0.1) || sy(along) < 0.02) {
            return;
        }
        flagMan.on = true;
        flagMan.x = x;
        flagMan.y = sy(along);
        flagMan.w = flagMan.h = MAN * s;
        flagMan.deep = deepOf(along) + 7e-4;
        flagMan.look = new Look.Man(homeKit, Pose.run(along),
                party.flagUp(t) ? FootballArt.DIRS * 3 / 4 : FootballArt.DIRS / 4, 0, "", sky.shade);
        flag.on = true;
        flag.x = x;
        flag.y = sy(along) + 0.75 * s;
        flag.w = 9.5 * s;
        flag.h = 9.5 * s * party.unrolled(t);
        flag.deep = deepOf(along) + 6e-4;
        int wind = (int) (t * 9);
        flag.look = new Look.Drawn(String.valueOf(FootballArt.flag(wind, false)), homeKit.shirt(),
                FootballArt.BACK_FLAG + String.valueOf(FootballArt.flag(wind, true)), homeKit.second(), FootballArt.FLAG_W / 2.0, "\u2691", homeKit.shirt());
    }

    /** Rain and snow fall over all of the picture but the strip. They stand still and only their letters change: nothing sticks out. */
    private void weather(double t) {
        weather.on = sky.falls();
        if (!weather.on) {
            return;
        }
        boolean snow = sky == Sky.SNOW;
        int step = (int) Math.floor((t + 100) * 10 + 0.01);
        StringBuilder b = new StringBuilder();
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 4; i++) {
                b.append(row == 0 ? FootballArt.falling(snow, step + i * 5) : FootballArt.fallingLow(snow, step + i * 5 + 2)).append(FootballArt.CLOSE);
            }
            b.append(row == 0 ? FootballArt.BACK_SKY : "");
        }
        weather.x = WIDE / 2;
        weather.w = WIDE * 40 / (4 * FootballArt.SKY / 2.0);
        weather.h = (HIGH - STRIP) * 40 / FootballArt.SKY;
        weather.y = (HIGH + STRIP) / 2;
        weather.deep = TAG - LAYER / 2;
        weather.look = new Look.Drawn(b.toString(), 0xFFFFFF, 4 * FootballArt.SKY / 2.0, "", 0);
    }

    private int step(int man, double t) {
        return (int) Math.max(0, Math.min(run[man].length - 2, Math.floor(t / STEP + 1e-6)));
    }

    private Pose pose(int man, double t) {
        Body b = frame.body[man];
        Pose dance = party.pose(man, t);
        if (dance != null) {
            return dance;
        }
        int k = step(man, t);
        double yards = legs[man][k];
        if (goes[man][k] && t < show.length() + STEP) { // and when it is all over nobody is left in the middle of a step
            // Whoever moves over the grass moves his legs, whatever his arms do: only who falls or lies there doesn't.
            switch (b) {
                case BLOCKING -> {
                    return run[man][k + 1] - run[man][k] > 3.2 * STEP ? Pose.reach(yards) : Pose.block(run[man][k]);
                }
                case WRAPPING -> {
                    return Pose.reach(yards);
                }
                case CATCHING -> {
                    return Pose.up(yards);
                }
                case BACKING -> {
                    return Pose.back(yards);
                }
                case FALLING, DIVING, DOWN -> {
                }
                default -> {
                    return Pose.run(yards);
                }
            }
        }
        return switch (b) {
            case STANDING, RUNNING -> Pose.STAND;
            case SET -> waiting(man, t);
            case BACKING -> Pose.READY;
            case BLOCKING -> Pose.block(run[man][k]);
            case WRAPPING -> Pose.WRAP;
            case THROWING -> thrown(t) ? Pose.THROW : Pose.AIM;
            case GIVING -> Pose.GIVE;
            case CLAPPING -> Math.floorMod((int) (t * 6.5), 2) == 0 ? Pose.BLOCK0 : Pose.READY; // all of them at once
            case KICKING -> happened(Cue.What.KICK, t) ? Pose.KICK : Pose.SWING;
            case CATCHING -> Pose.CATCH;
            case FALLING -> Pose.FALL;
            case DIVING -> Pose.DIVE;
            case DOWN -> Pose.DOWN;
            case RISING -> Pose.KNEE;
            case JOY -> Math.floorMod((int) (t * 3.2 + man * 0.37), 2) == 0 ? Pose.JOY0 : Pose.JOY1;
        };
    }

    /** How he waits for the snap: only the big men in the line have a hand on the ground. */
    private Pose waiting(int man, double t) {
        if (play.kind() == Kind.KICKOFF && !extra(t)) {
            return Pose.READY; // nobody pushes anybody there: they all wait on their feet
        }
        return switch (frame.role[man]) {
            case CENTER -> Pose.SNAP;
            case GUARD, TACKLE, TIGHT_END, DEFENSIVE_TACKLE, DEFENSIVE_END, RUSHER -> Pose.SET;
            case HOLDER -> Pose.KNEE;
            default -> Pose.READY;
        };
    }

    private boolean thrown(double t) {
        return happened(Cue.What.THROW, t);
    }

    /** Was that a moment ago? */
    private boolean happened(Cue.What what, double t) {
        for (Cue c : show.cues()) {
            if (c.what() == what && t >= c.t() - 0.05 && t < c.t() + 3) {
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

    /**
     * The ball by itself: in the air, bouncing or on the grass, with its shadow and a short trail. Who has it has it in his arm, in
     * his own picture; an official holds a small one before him.
     */
    private void ball(double t) {
        boolean official = frame.officialBall >= 0;
        double x = sx(frame.ballX);
        ball.on = frame.holder < 0 && inside(x);
        shadow.on = ball.on && !official;
        for (Slot o : trail) {
            o.off();
        }
        if (!ball.on) {
            return;
        }
        double was = Math.max(0, t - SEEN);
        if (extra(t) == extra(was)) {
            look(was, early);
            ball.lateX = WIDE / 2 + (early.ballX - lens.middle(was)) * lens.yard(was) - x;
            ball.lateY = official ? 0 : sy(early.ballZ, early.ballY) - sy(frame.ballZ, frame.ballY);
            shadow.lateX = ball.lateX;
        }
        double size = MAN * s;
        boolean flies = !official && frame.ballY > 0.4;
        ball.which = 0;
        ball.x = x;
        ball.w = ball.h = size * (flies ? 1 + 0.02 * Math.min(14, frame.ballY) : 1); // nearer to us when it is high
        put(ball, official ? sy(frame.ballZ, frame.ballY * 1.2) : Math.max(sy(frame.ballZ) + 0.13 * s, sy(frame.ballZ, frame.ballY)));
        ball.deep = official ? deepOf(frame.ballZ + 1.2) + 2e-4 : flies ? BALL : deepOf(frame.ballZ + STAR + FIRST);
        boolean goal = flies && (play.kind() == Kind.FIELD_GOAL || extra(t)) && tumbles(t);
        if (goal) { // the one all eyes are on: bigger still
            ball.w = ball.h = size * (1.15 + 0.02 * Math.min(14, frame.ballY));
            put(ball, sy(frame.ballZ, frame.ballY));
        }
        if (goal && betweenThePosts(frame)) {
            ball.deep = GOAL + LAYER;
        }
        for (Slot o : men) { // before the snap it lies under his center's hand
            if (!flies && o.on && o.look instanceof Look.Man m && m.pose() == Pose.SNAP) {
                ball.deep = o.deep - 2e-4;
            }
        }
        int turn = 0;
        if (flies) {
            look(t - 0.08, early);
            // a good kick lies level just when it is seen behind the near post: it sticks out on both sides of it
            double good = show.cues().stream().filter(c -> c.what() == Cue.What.GOOD).mapToDouble(c -> c.t() + 0.1 + SEEN).findFirst().orElse(0);
            double dx = sx(frame.ballX) - sx(early.ballX);
            double dy = sy(frame.ballZ, frame.ballY) - sy(early.ballZ, early.ballY);
            // a thrown one flies point first, a kicked or bouncing one turns over and over
            turn = tumbles(t) ? (int) Math.floor((t - good) * 11 + 0.5) : (int) Math.round(Math.atan2(dy, dx) / Math.PI * FootballArt.BALLS);
        }
        ball.look = drawn(official ? FootballArt.HELD : FootballArt.ball(turn), FootballArt.BALL / 4.0, "\u25CF", 0xB5652F);
        shadow.x = x;
        shadow.w = shadow.h = size;
        put(shadow, sy(frame.ballZ));
        shadow.deep = deep(8);
        shadow.look = new Look.Drawn(String.valueOf(FootballArt.SHADOW), shade(frame.ballX), FootballArt.BALL / 4.0, "", 0);
        for (int i = 0; flies && i < trail.length; i++) {
            Slot o = trail[i];
            double then = t - (goal ? 0.1 : 0.06) * (i + 1); // so that it is seen which way it came through
            if (then < 0) {
                continue;
            }
            look(then, early);
            double bx = sx(early.ballX);
            if (early.holder >= 0 || early.officialBall >= 0 || Math.abs(early.ballX - frame.ballX) > 6 * (i + 1) || !inside(bx)) {
                continue;
            }
            o.on = true;
            o.x = bx;
            o.w = o.h = size;
            put(o, sy(early.ballZ, early.ballY));
            o.deep = goal && betweenThePosts(early) ? GOAL + LAYER - 0.001 : BALL - 0.002;
            o.look = new Look.Drawn(String.valueOf(FootballArt.trail(i)), i < 2 ? 0xF1E6D2 : 0xCFC9B0, FootballArt.BALL / 4.0, "", 0);
        }
    }

    /** Near a goal, and not on this side of it: the far post is behind the ball then and the near one before it. */
    private static boolean betweenThePosts(Frame f) {
        return f.ballZ < 2 && Math.abs(f.ballX - 50) > 54;
    }

    /** The middle of a ball's letter at that height of the screen: it is two points over its foot. */
    private static void put(Slot o, double y) {
        o.y = y - 2 / 40.0 * o.h;
    }

    /** Does the ball turn over in the air: after a kick and when it was dropped, not when it is thrown? */
    private boolean tumbles(double t) {
        boolean over = false;
        for (Cue c : show.cues()) {
            if (c.t() > t) {
                break;
            }
            over = switch (c.what()) {
                case KICK, BLOCKED, FUMBLE, INCOMPLETE, TOUCHDOWN -> true;
                case SNAP, THROW, TOSS -> false;
                default -> over;
            };
        }
        return over;
    }

    private static Look drawn(char letter, double wide, String instead, int rgb) {
        return new Look.Drawn(String.valueOf(letter), 0xFFFFFF, wide, instead, rgb);
    }

    // ---- the same moment in yards, for stages one can walk round ---------------------------------------------------------

    /** The moment {@link #at} was last asked for. */
    private double now;
    /** No head is turned farther than that from where its man goes, radians. */
    private static final double NECK = Math.toRadians(50);
    /** So far he turns it when he only looks round while he waits. */
    private static final double LOOKS_ROUND = Math.toRadians(36);
    /** So much before the spot he stands on, in heights of a man, is a center's hand that is at the ball. */
    private static final double HAND = FootballArt.SNAP_REACH / 16;
    /** Over the grass a ball is counted from its middle. */
    private static final double LIES_UP = 0.13;

    /**
     * Writes down everything there is to see on the field at the moment {@link #at} last filled, as the screen shows it: the
     * same men in the same poses, whatever part of the field the camera looks at.
     */
    public void tableau(Tableau into) {
        double t = now;
        into.home = home;
        into.away = away;
        into.homeKit = homeKit;
        into.awayKit = awayKit;
        into.sky = sky;
        into.empty = empty;
        into.holder = -1;
        into.name = "";
        boolean shown = t >= show.snapAt() || !play.kind().acted();
        for (int i = 0; i < Show.MEN; i++) {
            Pose pose = pose(i, t);
            pose = i == frame.holder ? pose.withBall() : pose == Pose.AIM ? Pose.THROW : pose == Pose.GIVE ? Pose.STAND : pose;
            Man who = t < sets[i] ? cast.was()[i] : extra(t) ? cast.point()[i] : cast.now()[i];
            double[] build = Cast.build(who, frame.role[i]);
            into.on[i] = !empty;
            into.x[i] = frame.x[i];
            into.z[i] = frame.z[i];
            into.up[i] = pose == Pose.JOY0 ? 0.3 : 0;
            into.heading[i] = frame.heading[i];
            double off = Math.IEEEremainder(frame.head[i] - frame.heading[i], 2 * Math.PI);
            int round = looks(i, t);
            into.head[i] = Math.abs(off) < 0.3 && round != Ways.AHEAD ? round == Ways.RIGHT ? LOOKS_ROUND : -LOOKS_ROUND : Math.max(-NECK, Math.min(NECK, off));
            into.pose[i] = pose;
            into.stride[i] = strides(i, t);
            into.wide[i] = build[0];
            into.tall[i] = build[1];
            into.number[i] = who.number();
            if (pose == Pose.SNAP && frame.holder < 0) { // big or small, his hand is on the ball
                double ahead = Math.cos(frame.heading[i]);
                double more = (frame.ballX - frame.x[i]) * Math.signum(ahead) - HAND * Place.MAN * build[0];
                into.x[i] += Math.abs(ahead) > 0.9 && Math.abs(more) < 0.9 ? more * Math.signum(ahead) : 0;
            }
            if (shown && (i == frame.holder || i == party.dancer(t))) {
                into.holder = i;
                into.name = card != null || frame.name.isEmpty() ? "" : who.number().isEmpty() ? frame.name : who.number() + " " + frame.name;
            }
        }
        for (int j = 0; j < Tableau.JUDGES; j++) {
            int i = Tableau.PLAYERS + j;
            into.on[i] = !empty;
            into.x[i] = judges.x(j, t);
            into.z[i] = judges.z(j, t);
            into.heading[i] = judges.dir(j, t) * 2 * Math.PI / FootballArt.DIRS;
            into.pose[i] = judges.pose(j, t);
            into.stride[i] = stepOf(into.pose[i]);
        }
        int b = Tableau.BEARER;
        double along = party.flag(t);
        into.on[b] = !empty && !Double.isNaN(along);
        into.flag = into.on[b] ? party.unrolled(t) : 0;
        if (into.on[b]) {
            into.x[b] = Party.FLAG_AT;
            into.z[b] = along;
            into.heading[b] = party.flagUp(t) ? -Math.PI / 2 : Math.PI / 2;
            into.pose[b] = Pose.run(along);
            into.stride[b] = along;
        }
        theBall(t, into);
        boolean downs = play.down() > 0 && play.kind().acted() && !extra(t);
        double to = play.x0() + play.offense().way() * play.togo();
        boolean kick = play.kind() == Kind.PUNT || play.kind() == Kind.FIELD_GOAL;
        into.scrimmage = downs ? play.x0() : Double.NaN;
        into.first = downs && !kick && play.togo() > 0 && to > 0.5 && to < 99.5 ? to : Double.NaN;
        into.homeCheers = party.cheers(Side.HOME, t);
        into.awayCheers = party.cheers(Side.AWAY, t);
        into.wave = (play.kind() == Kind.TIMEOUT || play.kind() == Kind.PERIOD) && t > 0 && !into.homeCheers ? t * WAVE - 40 + WAVE_WIDE / 2.0 : Double.NaN;
    }

    private void theBall(double t, Tableau into) {
        boolean official = frame.officialBall >= 0;
        into.ball = !empty && frame.holder < 0;
        into.ballX = frame.ballX;
        into.ballZ = frame.ballZ;
        into.ballY = official ? frame.ballY : Math.max(LIES_UP, frame.ballY);
        into.flies = into.ball && !official && frame.ballY > 0.4;
        into.ballHeading = 0;
        into.ballPitch = 0;
        if (!into.flies) {
            return;
        }
        look(t - 0.08, early);
        double dx = frame.ballX - early.ballX;
        double dz = frame.ballZ - early.ballZ;
        into.ballHeading = Math.hypot(dx, dz) < 1e-3 ? 0 : Math.atan2(dz, dx);
        double good = show.cues().stream().filter(c -> c.what() == Cue.What.GOOD).mapToDouble(c -> c.t() + 0.1 + SEEN).findFirst().orElse(0);
        into.ballPitch = tumbles(t) ? Math.IEEEremainder((t - good) * 11 / FootballArt.BALLS * 2 * Math.PI, 2 * Math.PI) : Math.atan2(frame.ballY - early.ballY, Math.hypot(dx, dz));
    }

    /** What {@link Pose#run} and {@link Pose#back} make that picture of: of a man in stripes only the picture is known. */
    private static double stepOf(Pose p) {
        boolean back = p.ordinal() >= Pose.BACK0.ordinal() && p.ordinal() <= Pose.BACK3.ordinal();
        return back ? 1.1 * (p.ordinal() - Pose.BACK0.ordinal()) : p.legs() ? 0.55 * (p.ordinal() - Pose.RUN0.ordinal()) : 0;
    }

    /** How far his legs have gone, between two steps too. */
    private double strides(int man, double t) {
        int k = step(man, t);
        double rest = Math.max(0, Math.min(1, t / STEP - k));
        return legs[man][k] + (legs[man][k + 1] - legs[man][k]) * rest;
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

    /** Where a team's ground begins, counted from its edge of the screen, and where it ends; between the two the clock. */
    private static final double SIDE = 0.1;
    private static final double INNER = 4;
    /** Where its name and what stands under it begins, and how wide the name may be. */
    private static final double NAME = 1.03;
    private static final double NAME_WIDE = 1.95;
    /** The ball's spot is written so much smaller than the down. */
    private static final double SMALLER = 0.88;

    /** As on TV: the visitors left, the hosts right, their helmets face to face, the clock and the down between them. */
    private void strip(double t) {
        plain(strip, -0.02, WIDE + 0.02, -0.02, STRIP, BAND, DARK, 0);
        double y0 = 0.07;
        double y1 = STRIP - 0.05;
        double middle = (y0 + y1) / 2;
        double low = y0 + 0.155; // the row under the names
        // while they wait for the next play it is whoever they come together for
        Side holds = play.kind().acted() || play.quarter() > 0 && (play.kind() == Kind.NOTE || play.kind() == Kind.TIMEOUT)
                ? having[(int) Math.max(0, Math.min(having.length - 1, t / STEP))] : Side.NONE;
        has.off();
        for (int i = 0; i < 2; i++) {
            Team team = i == 0 ? away : home;
            Side side = i == 0 ? Side.AWAY : Side.HOME;
            Kit kit = i == 0 ? visitors : homeKit;
            int rgb = i == 0 ? Kit.strip(visitors, homeKit) : homeKit.shirt();
            int ink = Kit.ink(rgb);
            plain(sides[i], i == 0 ? SIDE : WIDE - INNER, i == 0 ? INNER : WIDE - SIDE, y0, y1, BAND + LAYER, rgb, 0);
            paint(helmets[i], from(i, 0.55), middle, 4.6, FootballArt.EMBLEM_H / 4.0, emblem(kit, ink, i == 1));
            int left = timeouts == null ? -1 : timeouts[1 - i];
            String name = team.name().toUpperCase(java.util.Locale.ROOT);
            double size = Math.min(1.5, NAME_WIDE * 40 / Fonts.wide(name));
            write(names[i], from(i, NAME + Fonts.wide(name) * size / 80), left < 0 && holds == Side.NONE ? middle : y0 + 0.43, size, new Look.Words(name, ink, 0, false));
            write(scores[i], from(i, 3.48), middle, 2.7, new Look.Words(String.valueOf(score(side, t)), ink, 0, false));
            int of = play.quarter() > 4 ? 2 : 3;
            paint(lights[i], from(i, NAME + FootballArt.LIGHTS_W / 160.0 * 1.15), low, 1.15, FootballArt.LIGHTS_H / 2.0, new Look.Drawn(String.valueOf(FootballArt.timeouts(left, of)),
                    0xFFFFFF, FootballArt.LIGHTS_W / 2.0, "\u25CF".repeat(Math.max(0, left)), ink));
            lights[i].on = left >= 0;
            if (holds == side) {
                paint(has, from(i, 2.05), low, 1.25, FootballArt.LIGHTS_H / 2.0,
                        new Look.Drawn(String.valueOf(FootballArt.HAS_BALL), 0xFFFFFF, FootballArt.LIGHTS_W / 2.0, i == 0 ? "\u25C0" : "\u25B6", ink));
                has.which = i;
            }
        }
        if (play.quarter() < 1) { // "Soon", "Final"
            write(clock, WIDE / 2, middle, 2, new Look.Words(play.clock(), 0xFFFFFF, 0, false));
            downPlate.off();
            down.off();
            spot.off();
            return;
        }
        write(clock, WIDE / 2, y0 + 0.475, 1.4, new Look.Words((play.quarter() < 5 ? "Q" + play.quarter() : quarter(play.quarter())) + "  " + play.clock(), 0xFFFFFF, 0, false));
        plain(downPlate, INNER + 0.06, WIDE - INNER - 0.06, y0, y0 + 0.31, BAND + LAYER, PANEL, 0);
        String said = downs(t);
        int rgb = said.isEmpty() ? GREY : YELLOW;
        String where = said.isEmpty() || extra(t) || made(t) ? "" : spot();
        said = said.isEmpty() ? rests() : said;
        // both together stand in the middle; points at the size of the first
        double one = Fonts.wide(said);
        double two = where.isEmpty() ? 0 : 5 + Fonts.wide(where) * SMALLER;
        double size = Math.min(1.25, 2.72 * 40 / (one + two));
        write(down, WIDE / 2 - two / 80 * size, y0 + 0.155, size, new Look.Words(said, rgb, 0, false));
        write(spot, WIDE / 2 + (one + 5) / 80 * size, y0 + 0.155, size * SMALLER, new Look.Words(where, GREY, 0, false));
        spot.on = !where.isEmpty();
    }

    /** So far from the visitors' edge of the screen, the left one, or from the hosts'. */
    private static double from(int team, double x) {
        return team == 0 ? x : WIDE - x;
    }

    /** A team's helmet in its own colours, with a rim that is seen on that ground. */
    static Look.Emblem emblem(Kit kit, int rim, boolean left) {
        int bars = rim != 0xFFFFFF && Kit.apart(kit.bars(), rim) < Kit.ALIKE ? 0xA0A7AE : kit.bars();
        return new Look.Emblem(rim, blend(kit.helmet(), 0xFFFFFF, 0.1), kit.stripe(), bars, left);
    }

    /** A letter of ours on the strip, {@code high} letter points high, round that middle. */
    private static void paint(Slot o, double x, double middle, double size, double high, Look look) {
        o.on = true;
        o.which = 0;
        o.x = x;
        o.w = o.h = size;
        o.y = middle - high / 80 * size;
        o.deep = BAND + 2 * LAYER;
        if (!look.equals(o.look)) {
            o.look = look;
        }
    }

    private static final Pattern RESTS = Pattern.compile("^(Timeout|Two-minute warning|Halftime|End of (?:quarter \\d|the half))");

    /** What is said instead of a down when nobody plays. */
    private String rests() {
        if (play.kind() == Kind.PERIOD && play.quarter() < 5) { // its own words have made room for what there is to read
            return play.quarter() == 2 ? "Halftime" : "End of quarter " + play.quarter();
        }
        Matcher m = RESTS.matcher(play.text() == null ? "" : play.text());
        return m.find() ? m.group(1) : play.quarter() < 5 ? quarter(play.quarter()) + " quarter" : "Overtime";
    }

    static String quarter(int q) {
        return q <= 0 ? "" : q <= 4 ? new String[]{"1st", "2nd", "3rd", "4th"}[q - 1] : q == 5 ? "OT" : "OT" + (q - 4);
    }

    /** Is it over and a first down? */
    private boolean made(double t) {
        return firstDown && t >= show.overAt() + TELLS && !extra(t);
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

    /** The sentence as it stands over the picture, and where: at its foot, or up at the far side line. */
    private record Said(Show show, String text, String rows, double size, double half, double high, double foot) {
    }

    private Said said;
    /** Round the words, blocks. */
    private static final double EDGE = 0.07;
    /** So much of him is seen over the sentence, or it makes way for him. */
    private static final double SEEN_OF_HIM = 0.6;
    /** Before the letters get smaller than this, the sentence gets shorter. */
    private static final double READABLE = 1.1;
    /** At the foot of the picture the strip hides what the glass does not. */
    private static final double BELOW = Double.NEGATIVE_INFINITY;

    /** When it is told: when the play is over, and once more with the extra point at the very end. */
    private double since(double t) {
        // a moment after the whistle: first one sees how he goes down or out
        return !play.kind().acted() ? Double.NEGATIVE_INFINITY : extra(t) ? show.length() - TELLS : Math.min(show.overAt() + LOOKS, Math.max(show.overAt(), shown() - 1.2));
    }

    private double shown() {
        return show.extraAt() >= 0 ? show.extraAt() : show.length();
    }

    private Said said(double t) {
        // "(Shotgun)" and the like say nothing to somebody who saw it
        String text = play.text() == null ? "" : play.text().trim().replaceFirst("^\\([^)]*\\)\\s*(?=\\S)", "");
        if (show.extraAt() >= 0 && t < pointOver()) {
            text = beforeThePoint(text);
        }
        if (said == null || !said.text.equals(text) || said.show != show && play.kind().acted()) { // the same words stay where they are
            double size = 1.45;
            String told = Brief.of(text, (WIDE - 0.6) * 40 / READABLE);
            List<String> rows = Fonts.rows(told, (WIDE - 0.6) * 40 / size);
            for (double smaller : new double[]{1.25, READABLE, 1, 0.9, 0.8, 0.7, 0.6, 0.5}) { // never more than two rows
                if (rows.size() < 2 || rows.size() == 2 && size < 1.45) {
                    break;
                }
                size = smaller;
                rows = Fonts.rows(told, (WIDE - 0.6) * 40 / size);
            }
            rows = Fonts.even(told, rows, (WIDE - 1) * 40 / size);
            double half = rows.stream().mapToDouble(Fonts::wide).max().orElse(0) / 80 * size + 2 * EDGE;
            double high = rows.size() * Fonts.ROW / 40 * size + 2 * EDGE;
            double from = Math.max(0, since(t));
            boolean up = !text.isEmpty() && hides(from, Math.max(from, t < shown() ? shown() - STEP : show.length()), half, BELOW, STRIP + 0.06 + high);
            said = new Said(show, text, String.join("\n", rows), size, half, high, up ? Lens.FAR - 0.06 - high : STRIP + 0.06);
        }
        return said;
    }

    /** Is the one with the ball, or the ball, ever hidden by what lies between these heights? */
    private boolean hides(double from, double to, double half, double low, double high) {
        for (double at = from; ; at = Math.min(to, at + 0.5)) {
            look(at, early);
            double yard = lens.yard(at);
            double x = WIDE / 2 + (early.ballX - lens.middle(at)) * yard;
            double y = Lens.FAR - (early.ballZ + Lens.HALF) * lens.across(at);
            if (early.officialBall < 0 && Math.abs(x - WIDE / 2) < half + 0.2) {
                double tall = (early.holder >= 0 && early.body[early.holder] == Body.DOWN ? LIES : TALL) * yard;
                double ball = y + early.ballY * yard;
                if (early.holder < 0 ? ball > low && ball < high : Math.min(y + tall, high) - Math.max(y, low) > (1 - SEEN_OF_HIM) * tall) {
                    return true;
                }
            }
            if (at >= to) {
                return false;
            }
        }
    }

    private void sentence(double t) {
        Said now = said(t);
        if (t < since(t) || now.text.isEmpty()) {
            band.off();
            words.off();
            return;
        }
        glass(band, now.half, now.foot, now.high);
        say(words, now.foot, now.size, now.rows, 0xFFFFFF);
    }

    /** Dark glass in the middle of the screen, for words to be read on. */
    private static void glass(Slot o, double half, double foot, double high) {
        o.on = true;
        o.which = (int) Math.round(foot * 100); // never glides up or down
        o.x = WIDE / 2 - half;
        o.w = 2 * half;
        o.y = foot;
        o.h = high;
        o.deep = BAND;
    }

    private static void say(Slot o, double foot, double size, String rows, int rgb) {
        o.on = true;
        o.which = (int) Math.round(foot * 100);
        o.x = WIDE / 2;
        o.y = foot + EDGE;
        o.w = o.h = size;
        o.deep = BAND + 2 * LAYER;
        o.look = new Look.Words(rows, rgb, 0, true);
    }

    private void card() {
        if (card == null) {
            for (Slot o : new Slot[]{cardPlate, cardEdge, cardTitle, cardRows}) {
                o.off();
            }
            return;
        }
        double size = Math.min(2.6, 8.4 * 40 / Math.max(1, Fonts.wide(card.title)));
        double most = card.rows.stream().mapToDouble(Fonts::wide).max().orElse(0);
        double small = Math.min(1.5, 8.4 * 40 / Math.max(1, most));
        double half = Math.max(2.2, Math.max(Fonts.wide(card.title) * size, most * small) / 80 + 0.4);
        double title = Fonts.ROW / 40 * size;
        double rows = card.rows.size() * Fonts.ROW / 40 * small;
        double high = title + rows + (rows > 0 ? 0.5 : 0.35);
        double foot = 3.15 - high / 2;
        plain(cardPlate, WIDE / 2 - half, WIDE / 2 + half, foot, foot + high, BAND + 3 * LAYER, DARK, 0);
        plain(cardEdge, WIDE / 2 - half, WIDE / 2 + half, foot + high, foot + high + 0.06, BAND + 3 * LAYER, YELLOW, 0);
        words(cardTitle, WIDE / 2, foot + high - 0.12 - title, size, card.title, 0xFFFFFF);
        if (card.rows.isEmpty()) {
            cardRows.off();
        } else {
            words(cardRows, WIDE / 2, foot + 0.18, small, String.join("\n", card.rows), YELLOW);
        }
    }

    private void badge() {
        if (corner == null) {
            badgePlate.off();
            badge.off();
            return;
        }
        double wide = Fonts.wide(corner.text) * 1.1 / 40 + 0.24;
        plain(badgePlate, WIDE - 0.18 - wide, WIDE - 0.18, HIGH - 0.52, HIGH - 0.16, BAND + 3 * LAYER, corner.rgb, 0);
        words(badge, WIDE - 0.18 - wide / 2, HIGH - 0.34 - Fonts.MIDDLE / 40 * 1.1, 1.1, corner.text, 0xFFFFFF);
    }

    /** Words over a card, their foot at y. */
    private static void words(Slot o, double x, double y, double size, String text, int rgb) {
        o.on = true;
        o.which = 0;
        o.x = x;
        o.y = y;
        o.w = o.h = size;
        o.deep = BAND + 5 * LAYER;
        Look.Words look = new Look.Words(text, rgb, 0, false);
        if (!look.equals(o.look)) {
            o.look = look;
        }
    }

    /** The foot of what the announcer says, for as long as he says it; NaN: not decided yet. */
    private double foot = Double.NaN;
    /** Comes the sentence this soon, its place is left free for it, seconds. */
    private static final double SOON = 4;
    /** So long he talks, about, seconds. */
    private static final double TALKS = 4;

    /** Next to the sentence, or next to where it will soon be, or across the picture from it; never on it. */
    private void announcer(double t) {
        if (rows.isEmpty()) {
            plate.off();
            caption.off();
            return;
        }
        Said now = said(t);
        double high = rows.size() * Fonts.ROW / 40 + 2 * EDGE;
        double half = rows.stream().mapToDouble(Fonts::wide).max().orElse(0) / 80 + 2 * EDGE;
        boolean soon = !now.text.isEmpty() && t > since(t) - SOON;
        if (Double.isNaN(foot) || soon && foot < now.foot + now.high && foot + high > now.foot) {
            boolean above = soon && now.foot > HIGH / 2;
            double low = soon && !above ? now.foot + now.high + 0.05 : STRIP + 0.06;
            double up = (above ? now.foot - 0.05 : Lens.FAR - 0.06) - high;
            double to = Math.max(t, Math.min(t + TALKS, t < shown() ? shown() - STEP : show.length()));
            boolean badLow = hides(t, to, half, BELOW, low + high);
            boolean badUp = hides(t, to, half, up, up + high);
            foot = badLow == badUp ? above ? up : low : badLow ? up : low; // next to the sentence, if he is not there
        }
        glass(plate, half, foot, high);
        say(caption, foot, 1, String.join("\n", rows), SOFT);
    }
}
