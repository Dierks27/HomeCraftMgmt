package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Burst;
import org.bukkit.DyeColor;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * What finishing something means. An activity makes one call, {@link #finished}, and knows nothing more about it; from
 * there it is the evening's ({@link EveningRules} has its rules and is all that is kept of it).
 *
 * <p><b>A rose, a flower, a bit of evening.</b> When the activity's own show is over the three roses appear where it was
 * done and one more of them lights up, as it does before the hall's round window; whoever finished it has a flower in their
 * hand for the {@link CastleGarden}; and over the castle the sun moves on: morning, golden afternoon, sunset, a night full
 * of stars. A rose stays lit until all three are, over days if need be.
 *
 * <p><b>The bell.</b> With the third the tower's bell tolls and hops over the tower's arch in the hall (with a present, when
 * there is one to be had). Whoever climbs up and taps the golden bell on the balcony has fireworks before their eyes, to the
 * Ode to Joy, and animals on little clouds that hop to it; and the first time on a day a big present comes down into the tower room
 * ({@link TowerGifts}). Tapped before its time the bell rings too, and shows which roses are lit, and over each that is
 * missing what would light it. Tapped again afterwards it plays the whole show again, as often as anybody likes.
 *
 * <p>After that there is only going home: Lady Thimble and the bed in the tower show the little house. When everybody has
 * gone, or somebody comes in again while others are still there, the next evening begins.
 *
 * <p>Everything is written down the moment it happens and before anything is shown ({@link Store}); what can't be written is
 * tried again every second (and said so once in the log), and a line that can't be read is never written over.
 */
final class CastleEvening implements CastleRoom {

    /** Where the evening is kept: one line. */
    interface Store {
        /** What {@link #save} was last given, or {@code null}. */
        String load() throws Exception;

        void save(String line) throws Exception;
    }

    /** The time of day with no rose lit, one, two and all three. */
    static final long[] SKY = {1000, 9500, 12600, 18000};
    /** How fast it moves on (of the day's 24000 a tick). */
    static final int PACE = 60;
    /** What is due waits this long for an activity's show at most (ticks). */
    static final int PATIENCE = 1800;
    /** And the bell's call so long for the show of somebody who has done it before. */
    static final int HUSH = 600;
    /** The three roses stand over the place so long. */
    static final int ROSES = 100;
    /** The fireworks, to the last note. */
    static final int SHOW = Melody.JOY.length() + 16;
    /** The bell and whatever is shown over it: what a tap there is meant for, so high. */
    static final double BELL_HIGH = 2.6;
    private static final int DAY = 24_000;
    /** The animals stay for so long after them. */
    static final int LINGER = 160;
    /** From the first note until the last animal has sunk away: then the bell can play it all again. */
    static final int ALL = SHOW + LINGER + 130;
    /** The roses over a bell rung too early stay so long. */
    static final int MISSING = 100;
    /** Colours of the fireworks and of the garden's. */
    static final int[] COLOURS = {0xFF6FA8, 0xFFD94F, 0xB48CFF, 0x5AA9FF, 0xFFB3D1, 0x7DE08A, 0xFF8A3C};

    /** A rose in the hall, with all that belongs to it. */
    static final String ROSE = "rose:";

    private final CastleKit kit;
    private final CastleSet set;
    private final CastleGarden garden;
    private final TowerGifts gifts;
    private Store store;
    private LongSupplier day = () -> 0;
    private Predicate<CastleActivity> busy = a -> false;
    private Supplier<Logger> log = () -> Logger.getLogger("HomeCraftMgmt");

    private EveningRules rules;
    /** The kept line couldn't be read: nothing is written until it was, and what happened meanwhile comes on top. */
    private boolean unread;
    private boolean dirty;
    /** The log knows that the database fails. */
    private boolean told;

    /** Something finished whose rose and flowers are still to be seen. */
    private record Due(CastleActivity activity, List<UUID> players, boolean first, int since) {
    }

    private final Deque<Due> due = new ArrayDeque<>();
    /** The roses as they are seen, which is a moment later than they are lit. */
    private final Set<CastleActivity> shown = EnumSet.noneOf(CastleActivity.class);
    private boolean known;
    /** Levels finished for the first time, until that was shown. */
    private final Map<CastleActivity, SkillLevel> fresh = new EnumMap<>(CastleActivity.class);
    /** The next thing waits for the last one until this tick. */
    private int next;
    private boolean tolled;
    /** So long the bell has waited for somebody else's show (ticks). */
    private int held;
    /** Somebody has just come: the bell lets Lady Thimble greet them first. */
    private int greeted;
    /** The tick the fireworks began, or -1. */
    private int show = -1;
    /** From this tick on the bell can play the whole show again. */
    private int again;
    /** Somebody came in after the bell was rung: the next evening begins for them as soon as this one is quite over. */
    private boolean newcomer;
    private double sky = -1;
    /** The sun is coming up on the next evening: the sky goes on through the night's end, not back. */
    private boolean dawn;
    private int ticks;

    CastleEvening(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        this.garden = new CastleGarden(kit, this::rules, this::save);
        this.gifts = new TowerGifts(kit, this::rules, this::save, garden::give, garden::bushComes);
        kit.taps().answer(CastleSite.BELL, tap -> bell());
        kit.taps().answer(ROSE, tap -> tapped(tap.number()));
    }

    // ---- what is kept ------------------------------------------------------------------------------------------------------

    /**
     * Where it is kept, and what day it is.
     *
     * @param day the players' own day, as a number
     * @param log who is told when it can't be read or written
     */
    void keep(Store store, LongSupplier day, Supplier<Logger> log) {
        this.store = store;
        this.day = day;
        this.log = log;
        wake();
    }

    /**
     * Whether an activity's own show is on just now, or any activity's ({@code null}): a rose waits for its own, so nobody's
     * waits for somebody else's, and the bell for them all.
     */
    void after(Predicate<CastleActivity> busy) {
        this.busy = busy;
    }

    /** The day it is for the players: a new present, new tokens, another tiara on the cushion. */
    long today() {
        return day.getAsLong();
    }

    /** The castle starts: what is kept is read again when it is needed, unless there is something that couldn't be written yet. */
    void wake() {
        if (!dirty) {
            rules = null;
            unread = false;
        }
    }

    /** Once a second while nobody is visiting: what the last of them did is still to be written, if it couldn't be. */
    void retry() {
        if (!dirty) {
            return;
        }
        read();
        save();
    }

    EveningRules rules() {
        if (rules == null) {
            rules = new EveningRules();
            unread = store != null;
            read();
        }
        return rules;
    }

    private void read() {
        if (!unread) {
            return;
        }
        try {
            EveningRules kept = EveningRules.read(store.load());
            unread = false;
            dirty |= kept.nextEvening(); // the bell was rung, and then the server was gone: so is everybody who rang it
            kept.add(rules);
            rules = kept;
            works();
        } catch (Exception e) {
            fails("read", e); // later: nothing is written over it until then
        }
    }

    private void fails(String what, Exception e) {
        if (!told) {
            told = true;
            log.get().log(Level.WARNING, "Rosebell Castle: the roses, the garden and the gifts couldn't be " + what
                    + ". It is tried again every second; what happens until then is kept only while the server runs.", e);
        }
    }

    private void works() {
        if (told && !unread && !dirty) {
            told = false;
            log.get().info("Rosebell Castle: the roses, the garden and the gifts are read and saved again; nothing was lost.");
        }
    }

    private void save() {
        if (store == null) {
            return;
        }
        dirty = true;
        if (unread) {
            return;
        }
        try {
            store.save(rules().write());
            dirty = false;
            works();
        } catch (Exception e) {
            fails("saved", e); // in a second again
        }
    }

    /** An admin's {@code gifts <n>}. */
    void gifts(int n) {
        rules().gifts(n);
        save();
    }

    String words() {
        String all = rules().words();
        return all + (unread ? "; the database can't be read just now, so this is only what has happened since"
                : dirty ? "; NOT SAVED YET, trying again every second" : "");
    }

    // ---- something is finished -----------------------------------------------------------------------------------------------

    /**
     * {@code players} finished {@code activity} together: once each, whoever is still visiting. Call it at the moment it
     * is done, before any show, so a restart in the middle of the show loses nothing.
     *
     * @param beaten the level it was finished at; {@code null}: none that counts
     */
    void finished(Collection<Player> players, CastleActivity activity, SkillLevel beaten) {
        if (players.isEmpty()) {
            return;
        }
        see();
        if (beaten != null && rules().beat(activity, beaten)) { // written with the rose
            fresh.put(activity, beaten);
        }
        List<UUID> ids = new ArrayList<>();
        players.forEach(p -> ids.add(p.getUniqueId()));
        boolean first = rules().finished(ids, activity, kit.random());
        kit.story().finished(activity, beaten, ids);
        save();
        for (Player p : players) {
            kit.levels().done(p.getUniqueId(), activity);
            garden.promise(p.getUniqueId());
            Spot at = kit.stage().where(p);
            if (at != null) {
                kit.stage().sparkle(at.plus(0, 2.2, 0), Particle.CHERRY_LEAVES, 30, 1.2, 0);
                kit.stage().sparkle(at.plus(0, 1.6, 0), Particle.HEART, 3, 0.5, 0);
            }
            kit.stage().sound(p, "entity.player.levelup", 0.5, 1.6);
            kit.stage().reward(p, activity);
        }
        due.add(new Due(activity, ids, first, ticks));
    }

    /** {@link #finished(Collection, CastleActivity, SkillLevel)}, with no level to it. */
    void finished(Collection<Player> players, CastleActivity activity) {
        finished(players, activity, null);
    }

    /** {@code activity} is as good as finished at {@code level}, whatever comes now: written down at once. */
    void beat(CastleActivity activity, SkillLevel level) {
        if (rules().beat(activity, level)) {
            fresh.put(activity, level);
            save();
        }
    }

    /** The levels {@code activity} was ever finished at, by anybody. */
    Set<SkillLevel> beaten(CastleActivity activity) {
        return rules().beaten(activity);
    }

    /** Whether the medal for this level hangs under the activity's rose: one that is new does once that was shown. */
    boolean medal(CastleActivity activity, SkillLevel level) {
        return beaten(activity).contains(level) && fresh.get(activity) != level;
    }

    /** Whether nothing that was finished is still to be shown: no rose, no flower on its way. */
    boolean quiet() {
        return due.isEmpty() && ticks >= next;
    }

    /** Whether this activity's rose is lit. */
    boolean lit(CastleActivity activity) {
        return rules().lit(activity);
    }

    /** The first of these whose rose isn't lit, or {@code null} when they all are. */
    CastleActivity next(List<CastleActivity> offered) {
        for (CastleActivity a : offered) {
            if (!lit(a)) {
                return a;
            }
        }
        return null;
    }

    /** What there is up in the tower: the bell to ring, a present to open; {@code null} when neither. */
    String upstairs() {
        return rules().ready() ? "castle_bell" : gifts.waits() ? "castle_gift" : null;
    }

    /** What Lady Thimble holds up under the tower's arch: what there is up there; the little house when the evening is over. */
    String last() {
        String up = upstairs();
        return up != null ? up : over() ? "castle_house" : null;
    }

    /** A present of another evening is still shut, and this evening has only begun: first of all that. */
    boolean leftover() {
        return gifts.waits() && rules().roses().isEmpty();
    }

    /** The bell was rung, its show is over and no present waits: there is nothing left but to go home, or to ring once more. */
    private boolean over() {
        return rules().rung() && ticks >= again && !gifts.waits() && !gifts.busy();
    }

    /** The bell's time: it hops over the arch, and there is something in it for them. */
    boolean calls() {
        return tolled && rules().ready();
    }

    /** Whether ringing it brings a present. */
    boolean brings() {
        return rules().brings(day.getAsLong());
    }

    // ---- the three roses -------------------------------------------------------------------------------------------------------

    private static String rose(CastleActivity a) {
        return "rose." + a.id();
    }

    private static Prop rose(boolean lit, Spot at) {
        Prop p = Prop.art(lit ? "castle_rose_lit" : "castle_rose", at);
        return lit ? p.light(15) : p;
    }

    /** The first time anybody looks: what is lit already is seen so at once. */
    private void see() {
        if (!known) {
            known = true;
            shown.addAll(rules().roses());
        }
    }

    /**
     * The three roses before the hall's round window. Over each is what it stands for, and under it a small turtle, rabbit and
     * fox: of stone until somebody has finished that level there, and then for ever as they are. What somebody began and left in
     * the middle is a bud, while it waits for them.
     */
    private void roses() {
        boolean near = !kit.visitors(Area.HALL).isEmpty();
        for (CastleActivity a : CastleActivity.values()) {
            Spot place = kit.site().roses().get(a.ordinal());
            Spot at = place.plus(0, 0.6, 0);
            boolean lit = shown.contains(a);
            boolean waits = !lit && kit.story().waiting().contains(a); // begun, and left in the middle
            set.props().put(rose(a), (waits ? Prop.art("castle_rose_bud", at).light(13) : rose(lit, at)).scale(2.2));
            set.props().put("what." + a.id(), Prop.art(a.art(), at.plus(0, 2.05, 0.1)).scale(1.35).light(lit ? 15 : 9));
            for (SkillLevel l : SkillLevel.values()) {
                set.props().put(medal(a) + l.id(), medal(l, medal(a, l), place.plus((l.ordinal() - 1) * 0.75, -0.35, 0.15)).scale(0.72));
            }
            if (near) {
                set.props().tap("rose.tap." + a.id(), place.plus(0, -0.45, -0.7), 2.25, 4.3, ROSE + a.ordinal());
            } else {
                set.props().take("rose.tap." + a.id());
            }
        }
    }

    private static String medal(CastleActivity a) {
        return "medal." + a.id() + ".";
    }

    private static Prop medal(SkillLevel level, boolean done, Spot at) {
        return Prop.art(LevelStand.art(level) + (done ? "" : "_grey"), at).light(done ? 15 : 12);
    }

    /** A tap on a rose: it hops, and what it stands for, and its three animals, one after the other. */
    private void tapped(int n) {
        if (n < 0 || n >= CastleActivity.values().length) {
            return;
        }
        CastleActivity a = CastleActivity.values()[n];
        Spot at = kit.site().roses().get(n);
        List<String> all = new ArrayList<>(List.of(rose(a), "what." + a.id()));
        for (SkillLevel l : SkillLevel.values()) {
            all.add(medal(a) + l.id());
        }
        for (int i = 0; i < all.size(); i++) {
            int k = i;
            set.after(1 + i * 4, () -> {
                set.props().bounce(all.get(k));
                kit.stage().sound(at, "block.note_block.chime", 0.7, 0.9 + k * 0.2);
            });
        }
        kit.stage().sound(at, "block.amethyst_block.chime", 0.8, 1.2);
    }

    /** Over the place where it was done. */
    private Spot over(CastleActivity a) {
        CastleSite site = kit.site();
        return switch (a) {
            case TEA -> site.spot("table").plus(0, 1.9, 0);
            case BALL -> site.spot("waltz").plus(0, 2.6, -5); // before the frogs: a ball ends right on the middle of the floor
            case TIARA -> {
                Cell c = site.cell("pedestal");
                yield new Spot(c.x() + 0.5, c.y() + 2.3, c.z() + 0.5, 0, 0);
            }
        };
    }

    /** All three in a row at {@code at}, turned to whoever looks: which are lit, and over the others what would light them. */
    private void row(Spot at, double size, int ticks) {
        set.props().takeAll("row.");
        for (CastleActivity a : CastleActivity.values()) {
            set.props().grow("row." + a.id(), inRow(a, at, size, shown.contains(a)));
            if (!shown.contains(a)) {
                set.props().grow("row.what." + a.id(), Prop.art(a.art(), at).scale(size * 0.85)
                        .shift((1 - a.ordinal()) * -size, size * 1.02, 0).upright().light(15));
            }
        }
        Prop mine = set.props().get("row.tea");
        set.after(ticks, () -> {
            Prop there = set.props().get("row.tea");
            if (there != null && there.at() == mine.at()) { // not another one's
                set.props().takeAll("row.");
            }
        });
    }

    private static Prop inRow(CastleActivity a, Spot at, double size, boolean lit) {
        return rose(lit, at).scale(size).shift((1 - a.ordinal()) * -size, 0, 0).upright().light(lit ? 15 : 11);
    }

    /**
     * Now it is seen: the rose lights up where they are, the evening moves on, and here is a flower. And when the level is one
     * nobody ever finished there, its animal hops into place under the rose, whether that was lit already or not.
     */
    private void celebrate(Due d) {
        Spot at = over(d.activity());
        SkillLevel medal = fresh.get(d.activity());
        boolean shows = d.first() || medal != null;
        next = ticks + ROSES;
        if (shows) {
            row(at, 1.1, ROSES);
        }
        if (medal != null) {
            for (SkillLevel l : SkillLevel.values()) {
                set.props().grow("row.medal." + l.id(), inRow(d.activity(), l, at, medal(d.activity(), l)));
            }
        }
        if (d.first()) {
            set.after(18, () -> {
                shown.add(d.activity());
                if (set.props().has("row.tea")) {
                    set.props().put("row." + d.activity().id(), inRow(d.activity(), at, 1.1, true));
                    set.props().take("row.what." + d.activity().id());
                    set.props().bounce("row." + d.activity().id());
                }
                roses();
                set.props().bounce(rose(d.activity()));
                for (Player p : kit.visitors()) {
                    kit.stage().sound(p, "block.note_block.bell", 0.9, 1.2);
                    kit.stage().sound(p, "block.amethyst_block.chime", 1, 1.5);
                }
                kit.stage().sparkle(at.plus(0, 0.6, 0), Particle.END_ROD, 16, 0.6, 0.04);
            });
        }
        if (medal != null) {
            set.after(d.first() ? 38 : 20, () -> {
                fresh.remove(d.activity(), medal);
                String here = "row.medal." + medal.id();
                if (set.props().has(here)) {
                    set.props().take(here);
                    set.props().grow(here, inRow(d.activity(), medal, at, true));
                    set.after(9, () -> set.props().bounce(here));
                }
                roses();
                set.after(9, () -> set.props().bounce(medal(d.activity()) + medal.id()));
                for (Player p : kit.visitors()) {
                    kit.stage().sound(p, "block.note_block.chime", 0.9, 1.3);
                    kit.stage().sound(p, "block.note_block.bell", 0.9, 1.7);
                }
                kit.stage().sparkle(at, Particle.WAX_ON, 10, 0.5, 0);
            });
        }
        set.after(shows ? 44 : 4, () -> d.players().forEach(garden::give));
    }

    /** One of the three animals under its activity's rose in a row. */
    private static Prop inRow(CastleActivity a, SkillLevel l, Spot at, boolean done) {
        return medal(l, done, at).scale(0.42).shift((1 - a.ordinal()) * -1.1 + (l.ordinal() - 1) * 0.42, -0.46, 0.1).upright();
    }

    // ---- the bell ------------------------------------------------------------------------------------------------------------------

    private Spot bellAt() {
        Cell c = kit.site().cell("bell");
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, 0, 0);
    }

    /** All three: the bell tolls by itself, for everybody wherever they are, and the roses hop with it. */
    private void toll() {
        tolled = true;
        next = ticks + 80;
        for (int i = 0; i < 3; i++) {
            double pitch = new double[]{1, 0.9, 1.1}[i];
            set.after(1 + i * 24, () -> {
                kit.stage().ring(kit.site().cell("bell"));
                for (Player p : kit.visitors()) {
                    kit.stage().sound(p, "block.bell.use", 0.8, pitch);
                }
                for (CastleActivity a : CastleActivity.values()) {
                    set.props().bounce(rose(a));
                }
            });
        }
    }

    private void bell() {
        see();
        Spot at = bellAt();
        kit.stage().ring(kit.site().cell("bell"));
        kit.stage().sound(at, "block.bell.use", 1, 1.1);
        kit.stage().sparkle(at.plus(0, 1, 0), Particle.WAX_ON, 8, 0.4, 0);
        if (rules().ready()) {
            finale();
        } else if (show >= 0) {
            kit.stage().sound(at, "block.note_block.bell", 1, 1.5);
        } else if (rules().rung() && ticks < again) {
            firework(kit.random().nextInt(COLOURS.length), Burst.STAR);
        } else if (rules().rung()) { // whoever came too late, and whoever wants it once more
            play();
        } else {
            row(at.plus(0, 1.35, 0), 0.62, MISSING); // these it takes
            for (CastleActivity a : CastleActivity.values()) {
                set.after(14, () -> set.props().bounce("row.what." + a.id()));
            }
            kit.stage().sound(at, "block.note_block.chime", 0.8, 1.2);
        }
    }

    /** The end of the evening, written down before the first rocket. */
    private void finale() {
        if (!rules().ring(day.getAsLong())) {
            return;
        }
        save();
        while (!due.isEmpty()) { // whoever climbed faster than the last show
            due.poll().players().forEach(garden::give);
        }
        shown.addAll(EnumSet.allOf(CastleActivity.class));
        gifts.later();
        play();
    }

    /** The show: music, fireworks and animals; nothing is kept of it, so it can be had again. */
    private void play() {
        set.props().takeAll("row.");
        set.props().take("bell.sign");
        show = ticks;
        again = ticks + ALL;
        for (Melody.Hit h : Melody.JOY.hits()) {
            set.after(4 + h.at(), () -> hear(h));
        }
        int beat = 6;
        for (int bar = 0; bar < 15; bar++) { // on every other beat, and more and more of them
            int n = bar;
            set.after(4 + bar * 4 * beat, () -> firework(n, n % 2 == 0 ? Burst.BIG : n % 4 == 1 ? Burst.STAR : Burst.SPARKS));
            if (bar >= 4) {
                set.after(4 + (bar * 4 + 2) * beat, () -> firework(n + 3, Burst.BALL));
            }
        }
        for (int i = 0; i < 6; i++) {
            int n = i;
            set.after(4 + 60 * beat + i * 3, () -> firework(n, n % 2 == 0 ? Burst.BIG : Burst.SPARKS));
        }
        friends();
        set.after(SHOW, () -> {
            show = -1;
            gifts.arrive();
            for (Player p : kit.visitors()) {
                Spot by = kit.stage().where(p);
                if (by != null) {
                    kit.stage().sparkle(by.plus(0, 2.4, 0), Particle.CHERRY_LEAVES, 30, 1.4, 0);
                }
            }
        });
    }

    /** One note for everybody who isn't at tea or at a ball of their own. */
    private void hear(Melody.Hit h) {
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            Area a = at == null ? null : kit.site().area(at.x(), at.y(), at.z());
            if (a != null && a != Area.TEA_ROOM && a != Area.BALLROOM) {
                kit.stage().sound(p, h.voice().sound(), h.volume() * 0.8, h.voice().pitch(h.note()));
            }
        }
    }

    /** One of them, over the garden, as high as her eyes on the balcony. */
    private void firework(int n, Burst how) {
        Spot b = kit.site().spot("balcony");
        double side = n * 5 % 11 - 2; // between the front tower and the hall's roof
        Spot at = new Spot(b.x() + side, b.y() + 3.5 + n * 3 % 7, b.z() + 15 + n * 7 % 8, 0, 0);
        kit.stage().firework(at, how, COLOURS[n % COLOURS.length], COLOURS[(n + 2) % COLOURS.length]);
    }

    /** Animals ride up on little clouds, round the balcony, and hop to the music; afterwards they sink away again. */
    private void friends() {
        List<Spot> places = kit.site().friends();
        List<Body> who = List.of( // light ones, to be seen at night
                Body.animal(EntityType.FOX, 1.5).young().with(e -> {
                    if (e instanceof Fox f) {
                        f.setFoxType(Fox.Type.SNOW);
                        f.setSitting(true);
                    }
                }), Body.animal(EntityType.PANDA, 1.5).young(), Body.animal(EntityType.CAT, 1.7).young().with(e -> {
                    if (e instanceof Cat c) {
                        c.setCatType(Cat.Type.WHITE);
                        c.setSitting(true);
                    }
                }), Body.animal(EntityType.SHEEP, 1.4).young().with(e -> {
                    if (e instanceof Sheep s) {
                        s.setColor(DyeColor.PINK);
                    }
                }), Body.animal(EntityType.RABBIT, 1.6).with(e -> {
                    if (e instanceof Rabbit r) {
                        r.setRabbitType(Rabbit.Type.GOLD);
                    }
                }), Body.animal(EntityType.CHICKEN, 2).young());
        for (int i = 0; i < places.size(); i++) {
            int n = i;
            String name = "friend." + i;
            Spot to = places.get(i);
            Spot below = to.plus(0, -7, 1.5);
            set.after(6 + i * 9, () -> {
                Figure f = set.figures().add(name, who.get(n), below).wear("cloud", Prop.art("castle_cloud", below).light(13), -0.48, 0);
                f.leap(to, 0, 50, () -> f.hop(2));
                kit.stage().sound(to, "block.wool.place", 0.8, 1.4);
            });
            for (int t = 72 + n * 6; t < SHOW; t += 24) { // on the beat, one after the other
                set.after(t, () -> {
                    Figure f = set.figures().get(name);
                    if (f != null && !f.going()) {
                        f.hop(1);
                    }
                });
            }
            set.after(SHOW + LINGER + n * 12, () -> {
                Figure f = set.figures().get(name);
                if (f != null) {
                    f.nod();
                    f.leap(below.turned(to.yaw()), 0, 50, () -> {
                        kit.stage().sparkle(f.at().plus(0, 0.6, 0), Particle.POOF, 8, 0.4, 0.02);
                        set.figures().remove(name);
                    });
                }
            });
        }
    }

    // ---- the sky ------------------------------------------------------------------------------------------------------------------------

    private void sky() {
        if (!kit.settings().eveningSky()) {
            if (sky >= 0) {
                sky = -1;
                kit.visitors().forEach(p -> kit.stage().daylight(p.getUniqueId()));
            }
            return;
        }
        double to = SKY[shown.size()] + (dawn ? DAY : 0);
        boolean moves = sky >= 0 && sky < to;
        sky = moves ? Math.min(to, sky + PACE) : to;
        if (moves && ticks % 2 == 0 || ticks % 20 == 0 || sky == to && moves) {
            for (Player p : kit.visitors()) {
                kit.stage().sky(p, (long) sky % DAY);
            }
        }
        if (dawn && sky >= to) {
            dawn = false;
            sky -= DAY;
        }
    }

    /** Whoever came in after the bell has an evening of their own, once this one's show is over and its present is open. */
    private void begin() {
        if (!newcomer || !rules().rung()) {
            newcomer = false;
            return;
        }
        if (!over() || !rules().nextEvening()) {
            return;
        }
        save();
        newcomer = false;
        shown.clear();
        tolled = false;
        held = 0;
        dawn = sky >= 0;
        for (Player p : kit.visitors()) {
            kit.stage().sound(p, "block.amethyst_block.chime", 0.8, 0.9);
        }
        second();
    }

    // ---- every tick, every second ---------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        ticks++;
        see();
        sky();
        garden.tick();
        gifts.tick();
        if (ticks < next) {
            return;
        }
        for (Due d : due) {
            if (!busy.test(d.activity()) || ticks - d.since() > PATIENCE) {
                due.remove(d);
                celebrate(d);
                return;
            }
        }
        if (due.isEmpty() && !tolled && ticks >= greeted && rules().ready() && shown.size() == SKY.length - 1
                && (++held > HUSH || !busy.test(null))) {
            toll();
        }
    }

    @Override
    public void second() {
        if (unread) {
            read();
            shown.addAll(rules().roses());
        }
        if (dirty) {
            save();
        }
        begin();
        roses();
        boolean up = !kit.visitors(Area.TOWER_ROOM).isEmpty();
        boolean calls = calls();
        if (calls || rules().rung() && ticks >= again) { // a bell over the bell itself: there is something in it
            set.props().put("bell.sign", Prop.art("castle_bell", bellAt().plus(0, 1.5, 0)).scale(0.7).upright().light(15));
            if (calls && ticks % 40 < 20) {
                set.props().bounce("bell.sign");
                kit.stage().sparkle(bellAt().plus(0, 1, 0), Particle.WAX_ON, 3, 0.4, 0);
            }
        } else {
            set.props().take("bell.sign");
        }
        if (up) { // a tap on that picture, or on the roses that are shown there, is a tap on the bell
            set.props().tap("bell.tap", bellAt(), 1.2, BELL_HIGH, CastleSite.BELL);
        } else {
            set.props().take("bell.tap");
        }
        if (up && over()) { // the way home, as over every other
            Spot bed = kit.site().spot("bed");
            set.props().put("home.sign", Prop.art("castle_house", bed).scale(0.95).upright().light(15));
            set.props().tap("home.tap", bed, 0.95, 1, CastleSite.BED);
            if (ticks % 60 < 20) {
                set.props().bounce("home.sign");
            }
        } else {
            set.props().takeAll("home.");
        }
        if (gifts.waits() && !rules().ready() && up) { // it is in there
            set.props().put("door.sign", Prop.art("castle_gift", kit.site().spot("balcony_door")).scale(0.6).upright().light(15));
            if (ticks % 40 < 20) {
                set.props().bounce("door.sign");
            }
        } else {
            set.props().take("door.sign");
        }
        garden.second();
        gifts.second();
    }

    // ---- coming and going -------------------------------------------------------------------------------------------------------------------

    @Override
    public void came(Player player) {
        see();
        newcomer |= rules().rung();
        before(player);
        if (kit.settings().eveningSky()) { // it is what it is, at once
            sky = kit.visitors().size() <= 1 || sky < 0 ? SKY[shown.size()] : sky;
            kit.stage().sky(player, (long) sky % DAY);
        }
        begin();
        tolled = false;
        held = 0;
        greeted = ticks + 100;
        garden.came(player);
    }

    /** What they finished before anybody wrote down at which level: the turtle's, at least. */
    private void before(Player player) {
        boolean any = false;
        for (CastleActivity a : CastleActivity.values()) {
            if (rules().beaten(a).isEmpty() && kit.levels().times(player.getUniqueId(), a) > 0) {
                any |= rules().beat(a, SkillLevel.EASY);
            }
        }
        if (any) {
            save();
        }
    }

    @Override
    public void left(UUID player) {
        kit.stage().daylight(player);
        garden.left(player);
        gifts.left(player);
    }

    @Override
    public void stop() {
        for (Player p : kit.visitors()) {
            kit.stage().daylight(p.getUniqueId());
        }
        garden.stop();
        gifts.stop();
        if (rules != null) {
            boolean begins = rules.nextEvening();
            if (begins || !kit.visitors().isEmpty()) {
                save();
            }
        }
        due.clear();
        shown.clear();
        fresh.clear();
        known = false;
        next = 0;
        greeted = 0;
        tolled = false;
        held = 0;
        show = -1;
        again = 0;
        newcomer = false;
        sky = -1;
        dawn = false;
    }
}
