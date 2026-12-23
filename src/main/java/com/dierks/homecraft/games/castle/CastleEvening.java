package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Burst;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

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
 * Ode to Joy, and animals below that hop to it; and the first time on a day a big present comes down into the tower room
 * ({@link TowerGifts}). Tapped before its time the bell rings too, and shows which roses are lit and which are missing.
 *
 * <p>When everybody has gone home after that, the next evening begins.
 *
 * <p>Everything is written down the moment it happens and before anything is shown ({@link Store}); what can't be written is
 * tried again every second, and a line that can't be read is never written over.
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
    /** The three roses stand over the place so long. */
    static final int ROSES = 100;
    /** The fireworks, to the last note. */
    static final int SHOW = Melody.JOY.length() + 16;
    /** The animals stay on the lawn for so long after them. */
    static final int LINGER = 300;
    /** Colours of the fireworks and of the garden's. */
    static final int[] COLOURS = {0xFF6FA8, 0xFFD94F, 0xB48CFF, 0x5AA9FF, 0xFFB3D1, 0x7DE08A, 0xFF8A3C};
    private static final String FRIEND = "friend:";

    private final CastleKit kit;
    private final CastleSet set;
    private final CastleGarden garden;
    private final TowerGifts gifts;
    private Store store;
    private LongSupplier day = () -> 0;
    private BooleanSupplier busy = () -> false;

    private EveningRules rules;
    /** The kept line couldn't be read: nothing is written until it was, and what happened meanwhile comes on top. */
    private boolean unread;
    private boolean dirty;

    /** Something finished whose rose and flowers are still to be seen. */
    private record Due(CastleActivity activity, List<UUID> players, boolean first, int since) {
    }

    private final Deque<Due> due = new ArrayDeque<>();
    /** The roses as they are seen, which is a moment later than they are lit. */
    private final Set<CastleActivity> shown = EnumSet.noneOf(CastleActivity.class);
    private boolean known;
    /** The next thing waits for the last one until this tick. */
    private int next;
    private boolean tolled;
    /** Somebody has just come: the bell lets Lady Thimble greet them first. */
    private int greeted;
    /** The tick the fireworks began, or -1. */
    private int show = -1;
    private double sky = -1;
    private int ticks;

    CastleEvening(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        this.garden = new CastleGarden(kit, this::rules, this::save);
        this.gifts = new TowerGifts(kit, this::rules, this::save, garden::give, garden::bushComes);
        kit.taps().answer(CastleSite.BELL, tap -> bell());
        kit.taps().answer(FRIEND, tap -> {
            Figure f = set.figures().get(FRIEND + tap.number());
            if (f != null) {
                f.hop(2);
                kit.stage().sparkle(f.at().plus(0, 1.6, 0), Particle.HEART, 3, 0.4, 0);
            }
        });
    }

    // ---- what is kept ------------------------------------------------------------------------------------------------------

    /**
     * Where it is kept, and what day it is.
     *
     * @param day the players' own day, as a number
     */
    void keep(Store store, LongSupplier day) {
        this.store = store;
        this.day = day;
        wake();
    }

    /** Whether some activity's show is on just now that the rose and the bell wait for. */
    void after(BooleanSupplier busy) {
        this.busy = busy;
    }

    /** The castle starts: what is kept is read again when it is needed. */
    void wake() {
        rules = null;
        unread = false;
        dirty = false;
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
        } catch (Exception e) {
            // later: nothing is written over it until then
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
        } catch (Exception e) {
            // in a second again
        }
    }

    /** An admin's {@code gifts <n>}. */
    void gifts(int n) {
        rules().gifts(n);
        save();
    }

    String words() {
        return rules().words();
    }

    // ---- something is finished -----------------------------------------------------------------------------------------------

    /**
     * {@code players} finished {@code activity} together: once each, whoever is still visiting. Call it at the moment it
     * is done, before any show, so a restart in the middle of the show loses nothing.
     */
    void finished(Collection<Player> players, CastleActivity activity) {
        if (players.isEmpty()) {
            return;
        }
        see();
        List<UUID> ids = new ArrayList<>();
        players.forEach(p -> ids.add(p.getUniqueId()));
        boolean first = rules().finished(ids, activity, kit.random());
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

    /** The three roses before the hall's round window. */
    private void roses() {
        List<Spot> places = kit.site().roses();
        for (CastleActivity a : CastleActivity.values()) {
            set.props().put(rose(a), rose(shown.contains(a), places.get(a.ordinal()).plus(0, 0.6, 0)).scale(2.2));
        }
    }

    /** Over the place where it was done. */
    private Spot over(CastleActivity a) {
        CastleSite site = kit.site();
        return switch (a) {
            case TEA -> site.spot("table").plus(0, 1.9, 0);
            case BALL -> site.spot("waltz").plus(0, 2.6, 0);
            case TIARA -> {
                Cell c = site.cell("pedestal");
                yield new Spot(c.x() + 0.5, c.y() + 2.3, c.z() + 0.5, 0, 0);
            }
        };
    }

    /** All three in a row at {@code at}, turned to whoever looks: which are lit, and which are still to come. */
    private void row(Spot at, double size, int ticks) {
        set.props().takeAll("row.");
        for (CastleActivity a : CastleActivity.values()) {
            set.props().grow("row." + a.id(), inRow(a, at, size, shown.contains(a)));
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

    /** Now it is seen: the rose lights up where they are, the evening moves on, and here is a flower. */
    private void celebrate(Due d) {
        Spot at = over(d.activity());
        next = ticks + ROSES;
        if (d.first()) {
            row(at, 1.1, ROSES);
            set.after(18, () -> {
                shown.add(d.activity());
                if (set.props().has("row.tea")) {
                    set.props().put("row." + d.activity().id(), inRow(d.activity(), at, 1.1, true));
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
        set.after(d.first() ? 44 : 4, () -> d.players().forEach(garden::give));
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
        } else if (rules().rung()) { // it was a fine evening: one more, for a good night
            firework(kit.random().nextInt(COLOURS.length), Burst.STAR);
        } else {
            row(at.plus(0, 1.35, 0), 0.62, 60); // these it takes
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
        set.props().takeAll("row.");
        set.props().take("bell.sign");
        gifts.later();
        show = ticks;
        for (Melody.Hit h : Melody.JOY.hits()) {
            set.after(4 + h.at(), () -> hear(h));
        }
        int beat = 6;
        for (int bar = 0; bar < 15; bar++) { // on every other beat, and more and more of them
            int n = bar;
            set.after(4 + bar * 4 * beat, () -> firework(n, n % 4 == 3 ? Burst.BIG : n % 2 == 0 ? Burst.BALL : Burst.STAR));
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
        double side = (n * 5 % 11 - 5) * 1.35;
        Spot at = new Spot(b.x() + side, b.y() + 4 + n * 3 % 7, b.z() + 15 + n * 7 % 9, 0, 0);
        kit.stage().firework(at, how, COLOURS[n % COLOURS.length], COLOURS[(n + 2) % COLOURS.length]);
    }

    /** Animals come hopping onto the lawn below, and hop to the music. */
    private void friends() {
        List<Spot> places = kit.site().friends();
        List<Body> who = List.of(
                Body.animal(EntityType.FOX, 2.3).young().with(e -> {
                    if (e instanceof Fox f) {
                        f.setFoxType(Fox.Type.RED);
                    }
                }), Body.animal(EntityType.PANDA, 2.1).young(), Body.animal(EntityType.CAT, 2.6).young().with(e -> {
                    if (e instanceof Cat c) {
                        c.setCatType(Cat.Type.CALICO);
                    }
                }), Body.animal(EntityType.SHEEP, 2).young(), Body.animal(EntityType.RABBIT, 2.6).with(e -> {
                    if (e instanceof Rabbit r) {
                        r.setRabbitType(Rabbit.Type.WHITE);
                    }
                }), Body.animal(EntityType.CHICKEN, 2.4).young());
        for (int i = 0; i < places.size(); i++) {
            int n = i;
            String name = FRIEND + i;
            Spot to = places.get(i);
            Spot from = to.plus(0, 0, 8);
            set.after(6 + i * 9, () -> {
                Figure f = set.figures().add(name, who.get(n), from).tap(FRIEND + n, 1.6, 1.6);
                kit.stage().sparkle(from.plus(0, 0.8, 0), Particle.POOF, 8, 0.4, 0.02);
                leap(f, to, 3);
            });
            for (int t = 60 + n * 6; t < SHOW; t += 24) { // on the beat, one after the other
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
                    kit.stage().sparkle(f.at().plus(0, 0.8, 0), Particle.POOF, 10, 0.4, 0.02);
                    set.figures().remove(name);
                }
            });
        }
    }

    /** So many leaps to {@code to}, and there it looks up at the balcony. */
    private void leap(Figure f, Spot to, int more) {
        Spot at = f.at();
        Spot step = new Spot(at.x() + (to.x() - at.x()) / more, to.y(), at.z() + (to.z() - at.z()) / more, to.yaw(), 0);
        f.leap(step, 1, 9, () -> {
            if (more > 1) {
                leap(f, to, more - 1);
            } else {
                f.place(to);
            }
        });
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
        double to = SKY[shown.size()];
        boolean moves = sky >= 0 && sky < to;
        sky = moves ? Math.min(to, sky + PACE) : to;
        if (moves && ticks % 2 == 0 || ticks % 20 == 0 || sky == to && moves) {
            for (Player p : kit.visitors()) {
                kit.stage().sky(p, (long) sky);
            }
        }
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
        Due d = due.peek();
        if (d != null) {
            if (!busy.getAsBoolean() || ticks - d.since() > PATIENCE) {
                celebrate(due.poll());
            }
        } else if (!tolled && ticks >= greeted && rules().ready() && shown.size() == SKY.length - 1) {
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
        roses();
        if (calls()) { // a bell over the bell itself
            set.props().put("bell.sign", Prop.art("castle_bell", bellAt().plus(0, 1.5, 0)).scale(0.7).upright().light(15));
            if (ticks % 40 < 20) {
                set.props().bounce("bell.sign");
                kit.stage().sparkle(bellAt().plus(0, 1, 0), Particle.WAX_ON, 3, 0.4, 0);
            }
        }
        if (gifts.waits() && !rules().ready() && !kit.visitors(Area.TOWER_ROOM).isEmpty()) { // it is in there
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
        if (kit.settings().eveningSky()) { // it is what it is, at once
            sky = kit.visitors().size() <= 1 || sky < 0 ? SKY[shown.size()] : sky;
            kit.stage().sky(player, (long) sky);
        }
        tolled = false;
        greeted = ticks + 100;
        garden.came(player);
    }

    @Override
    public void left(UUID player) {
        kit.stage().daylight(player);
        garden.left(player);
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
        known = false;
        next = 0;
        greeted = 0;
        tolled = false;
        show = -1;
        sky = -1;
    }
}
