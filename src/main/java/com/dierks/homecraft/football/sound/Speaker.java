package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.tv.Sounds;
import com.dierks.homecraft.football.tv.TvStage;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * The television's loudspeaker: the only one of the sounds who knows players. Everything is sent to each listener by himself, so
 * nobody else ever hears of it, and what he was sent is remembered, so that it can be stopped at once when he leaves.
 *
 * <p>A sound that has begun can only be stopped: no server makes it softer. So all fades are in the files, and the murmur is a
 * row of pieces that overlap ({@link #BED_EVERY}).
 */
public final class Speaker implements Sounds {

    /** Our sounds' names in the pack: {@code hcm:football.roar}, {@code hcm:football.hank.td_cin}. */
    public static final String NAME = "hcm:football.";
    public static final String WHISTLE = "hank_whistle";
    public static final String HANK = "hank.";
    static final double WHISTLE_SECONDS = 1.1;

    /** Milliseconds from one piece of the murmur to the next; the last two seconds of one are the first two of the next. */
    static final long BED_EVERY = 10_000;
    /** With more than so much of a line to go it was not heard, whoever cut it off. */
    private static final long HEARD = 1000;
    /** The caption stays a little longer than the voice. */
    static final long READ = 800;
    /** How long a sound may still be on its way when it should be over. */
    private static final long LATE = 1500;
    /** So often it is asked whether somebody has the pack. */
    private static final long ASK = 1000;
    /** The test: the murmur alone, then the roar. */
    private static final double TEST_ROAR = 3;
    private static final long TEST = 12_000;

    /** Somebody who listens. */
    private static final class Ear {
        final Player player;
        /** Has he got the pack? */
        boolean has;
        long asked = Long.MIN_VALUE;
        /** When the next piece of the murmur is due. */
        long bed;
        /** What he was sent, and until when it sounds. */
        final Map<String, Long> sounding = new HashMap<>();

        Ear(Player player, long now) {
            this.player = player;
            this.bed = now;
        }
    }

    private final LongSupplier clock;
    private final Predicate<Player> hasPack;
    private final Consumer<String> keep;
    private final List<Clip> clips;
    private final Hank hank;
    private final Random seeds = new Random();
    private final Map<UUID, Ear> ears = new HashMap<>();

    private Knobs knobs = Knobs.AS_NEW;
    private Evening evening = new Evening();
    private Location place;
    private Predicate<Player> out = p -> false;
    private Timeline timeline;
    private Clip saying;
    private long doneAt;
    /** Was it a line of the evening, and not the test? */
    private boolean counted;
    private double murmur = 1;
    private double pace = 1;
    /** The game of the last play that was on, and the one whose end was heard. */
    private String watching = "";
    private String ended = "";
    private Timeline test;
    private long testedAt;

    /**
     * @param clock   milliseconds
     * @param hasPack who has our sounds; nothing is sent to anybody else
     * @param keep    writes down Hank's memory ({@link Evening#text})
     */
    public Speaker(LongSupplier clock, Predicate<Player> hasPack, List<Clip> clips, Consumer<String> keep) {
        this.clock = clock;
        this.hasPack = hasPack;
        this.clips = clips;
        this.hank = new Hank(clips);
        this.keep = keep;
    }

    /** What was written down before the last restart. */
    public void remember(String knobsWere, String eveningWas) {
        knobs = Knobs.parse(knobsWere);
        evening = Evening.parse(eveningWas == null ? "" : eveningWas);
    }

    // ---- the knobs ---------------------------------------------------------------------------------------------------

    public Knobs knobs() {
        return knobs;
    }

    /** Heard at once. */
    public void turn(Knobs to) {
        Knobs was = knobs;
        knobs = to;
        if (!to.on()) {
            silence();
        } else if (!to.hank()) {
            hush(name -> name.startsWith(NAME + HANK) || name.equals(NAME + WHISTLE));
            shut();
        }
        if (to.on() && to.volume() != was.volume()) { // what sounds can't be turned: the murmur begins again
            hush(name -> name.equals(NAME + Noise.What.BED.name));
            ears.values().forEach(e -> e.bed = clock.getAsLong());
        }
    }

    /** The murmur, and three seconds later a roar with a touchdown in it; the play goes on after it. @return what Hank will say */
    public String test() {
        quiet();
        Clip call = clips.stream().filter(c -> c.id().equals("td_cin")).findFirst().orElse(null);
        test = new Timeline(List.of(new Noise(TEST_ROAR, Noise.What.ROAR_CALL, 1, 1)),
                call == null || !knobs.hank() ? List.of() : List.of(new Hank.Say(call, TEST_ROAR + Hank.CALL, false)));
        testedAt = clock.getAsLong();
        return call == null || !knobs.hank() ? "" : call.words();
    }

    /** While this is so {@link #hear} is wanted, whatever is on the screen. */
    public boolean testing() {
        return test != null && clock.getAsLong() - testedAt < TEST;
    }

    // ---- what the television tells -----------------------------------------------------------------------------------

    /**
     * Who hears the game elsewhere than before the big screen ({@link #hear}'s wall, which may be null when nobody is there): he has it
     * with him, so he may go from seat to seat, and nothing breaks off or begins twice.
     */
    public void out(Predicate<Player> who) {
        out = who;
    }

    @Override
    public void hear(Collection<? extends Player> now, TvStage.Wall wall) {
        if (now.isEmpty() || !knobs.on()) {
            silence();
            return;
        }
        long t = clock.getAsLong();
        double way = wall == null ? 0 : Math.toRadians(wall.yaw());
        place = wall == null ? null : new Location(wall.world(), wall.x() - Math.sin(way), wall.y(), wall.z() + Math.cos(way)); // a step before the screen
        Map<UUID, Player> here = new HashMap<>();
        now.forEach(p -> here.put(p.getUniqueId(), p));
        ears.values().removeIf(e -> {
            boolean gone = here.get(e.player.getUniqueId()) != e.player; // or he is back as somebody new, and hears nothing yet
            if (gone) {
                hush(e, name -> true);
            }
            return gone;
        });
        evening.watched(t);
        for (Player p : now) {
            Ear e = ears.computeIfAbsent(p.getUniqueId(), id -> new Ear(p, t));
            if (t - ASK >= e.asked) {
                e.asked = t;
                e.has = hasPack.test(p);
            }
            if (e.has && t >= e.bed && murmur > 0.05 && pace > 0) {
                send(e, Noise.What.BED.name, Noise.What.BED.seconds, murmur, 1, seeds.nextLong());
                e.bed = t - e.bed > 1000 ? t + BED_EVERY : e.bed + BED_EVERY; // by the clock, not by the ticks: no gap when they are slow
            }
        }
        if (testing()) {
            play(test, (t - testedAt) / 1000.0, false);
        }
    }

    @Override
    public double begins(Tape tape, int index, Show show, double from, int round) {
        List<Hank.Say> says = knobs.on() && knobs.hank() && round == 1 ? hank.says(evening, knobs.talk(), tape, index, show, from) : List.of();
        double at = Hank.begins(from, says, show, busy());
        on(tape, index);
        timeline = new Timeline(Crowd.of(tape, index, show, says, round, at), says);
        return at;
    }

    private void on(Tape tape, int index) {
        watching = tape.gameId();
        if (Hank.last(tape, index)) {
            ended = watching;
        }
    }

    /** So many seconds he goes on talking. */
    private double busy() {
        return saying == null ? 0 : Math.max(0, (doneAt - clock.getAsLong()) / 1000.0);
    }

    @Override
    public void joins(Tape tape, int index, Show show, double from) {
        on(tape, index);
        timeline = !tape.plays().get(index).kind().acted() ? null : new Timeline(Crowd.of(tape, index, show, List.of(), 1, from), List.of());
    }

    @Override
    public void waits(Tape tape, int index, double from) {
        timeline = index < 0 || !knobs.on() || !knobs.hank() ? null : new Timeline(List.of(), hank.muses(evening, knobs.talk(), tape, index, from));
    }

    @Override
    public void ends(Tape tape) {
        timeline = null;
        if (watching.equals(tape.gameId()) && !ended.equals(watching)) {
            ended = watching;
            timeline = new Timeline(Crowd.ends(tape), knobs.hank() ? hank.farewell(evening, tape, busy()) : List.of());
        }
    }

    @Override
    public void whoosh(double loud) {
        if (!testing()) {
            all(Noise.What.WHOOSH.name, Noise.What.WHOOSH.seconds, loud, 1);
        }
    }

    @Override
    public void murmur(double loud) {
        murmur = loud;
    }

    @Override
    public void pace(double now) {
        if (now == pace) {
            return;
        }
        pace = now;
        if (now != 1) {
            hush(name -> now == 0 || name.startsWith(NAME + "hank"));
            shut();
        }
        if (now == 0) {
            ears.values().forEach(e -> e.bed = clock.getAsLong()); // it begins again with the picture
        }
    }

    @Override
    public void at(double t) {
        if (timeline == null) {
            return;
        }
        if (testing()) {
            timeline.until(t); // it has gone by
            return;
        }
        play(timeline, t, true);
    }

    @Override
    public void cut() {
        quiet();
        timeline = null;
        test = null;
    }

    /** All but the murmur stops. */
    private void quiet() {
        hush(name -> !name.equals(NAME + Noise.What.BED.name));
        shut();
    }

    /** He says no more of it; what was cut off in the middle he has not said. */
    private void shut() {
        if (saying != null && counted && doneAt - clock.getAsLong() > HEARD) {
            evening.unspoke();
            keep.accept(evening.text());
        }
        saying = null;
    }

    @Override
    public String words() {
        return saying != null && clock.getAsLong() < doneAt + READ ? saying.words() : "";
    }

    // ---- the players -------------------------------------------------------------------------------------------------

    private void play(Timeline from, double t, boolean counts) {
        for (Timeline.Due due : from.until(t)) {
            if (ears.isEmpty()) {
                return;
            }
            switch (due) {
                case Timeline.Crowds c -> {
                    if (pace == 1 || c.noise().what() != Noise.What.STIR) { // made for the clock, not for a picture that runs
                        all(c.noise().what().name, c.noise().what().seconds, c.noise().loud(), c.noise().pitch());
                    }
                }
                case Timeline.Whistle w -> {
                    if (talks(counts)) {
                        all(WHISTLE, WHISTLE_SECONDS, 1, 1);
                    }
                }
                case Timeline.Word w -> {
                    if (talks(counts)) {
                        all(HANK + w.clip().id(), w.clip().seconds(), 1, 1);
                        saying = w.clip();
                        doneAt = clock.getAsLong() + Math.round(w.clip().seconds() * 1000);
                        counted = counts;
                        if (counts) {
                            evening.spoke(w.clip(), w.whistled());
                            keep.accept(evening.text());
                        }
                    }
                }
            }
        }
    }

    /** Never over himself, nor in a picture that runs. */
    private boolean talks(boolean counts) {
        return knobs.hank() && (!counts || pace == 1 && busy() < 0.5);
    }

    /** To everybody who listens, and the same recording to all. */
    private void all(String name, double seconds, double loud, double pitch) {
        long seed = seeds.nextLong();
        ears.values().forEach(e -> send(e, name, seconds, loud, pitch, seed));
    }

    private void send(Ear e, String name, double seconds, double loud, double pitch, long seed) {
        float volume = (float) (knobs.volume() / 100.0 * loud);
        boolean own = out.test(e.player);
        if (!e.has || volume <= 0 || !own && place == null) {
            return;
        }
        long now = clock.getAsLong();
        e.sounding.values().removeIf(until -> until < now);
        if (own) {
            e.player.playSound((Entity) e.player, NAME + name, category(NAME + name), volume, (float) pitch, seed);
        } else {
            e.player.playSound(place, NAME + name, category(NAME + name), volume, (float) pitch, seed);
        }
        e.sounding.merge(NAME + name, now + Math.round(seconds / pitch * 1000) + LATE, Math::max);
    }

    /** Hank is on the voice slider and the stadium on the jukebox's: so everybody can turn him down for himself. */
    static SoundCategory category(String name) {
        return name.startsWith(NAME + "hank") ? SoundCategory.VOICE : SoundCategory.RECORDS;
    }

    private void hush(Predicate<String> what) {
        ears.values().forEach(e -> hush(e, what));
    }

    private static void hush(Ear e, Predicate<String> what) {
        e.sounding.keySet().removeIf(name -> {
            if (!what.test(name)) {
                return false;
            }
            e.player.stopSound(name, category(name));
            return true;
        });
    }

    /** As when one switches it off. */
    private void silence() {
        shut();
        if (!ears.isEmpty()) {
            hush(name -> true);
            ears.clear();
            keep.accept(evening.text());
        }
        timeline = null;
    }
}
