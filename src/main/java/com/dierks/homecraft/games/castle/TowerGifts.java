package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.EveningRules.Inside;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Her tower room: the big present after the fireworks, and the five gifts that came out of one, each of which stays and
 * answers a tap with all it can do.
 *
 * <p><b>The box</b> is as tall as she is and opens with three taps: it wobbles, it wobbles and its lid jumps, and with the
 * third the lid flies off and what was in it turns before her, goes to its place and shows what it does. What was in it is
 * written down with the tap, before any of that ({@link EveningRules#open}).
 *
 * <p>In the order they come: a music box whose dancer turns to a tune, a kitten in a basket that purrs, a lamp that fills the
 * ceiling with stars, a rocking horse to ride on, and a snow globe that lets it snow indoors. A thing that is tapped while it
 * plays hops and plays on.
 *
 * <p>All of it stands only while somebody is in the tower.
 */
final class TowerGifts {

    /** So many taps open the box. */
    static final int TAPS = 3;
    /** How long each gift plays (ticks). */
    static final int[] PLAYS = {Melody.TWINKLE.length() + 20, 80, 320, 130, Melody.SLEIGH.length() + 20};
    /** Turning before her, out of the box, before it goes to its place. */
    static final int SHOWN = 76;
    /** From the last firework to its place: down before the balcony, a moment there, and in over their heads. */
    static final int COMES = 94;
    /** Whoever taps the horse sits on it so long, and as long again with each tap; crouching is getting down. */
    static final int RIDE = 260;
    private static final int HORSE = 3;
    /** The saddle, over the floor. */
    private static final double SADDLE = 0.92;
    private static final String BOX = "giftbox";
    private static final String GIFT = "gift:";
    private static final double BIG = 1.35;
    /** As it floats in, and how high on the box its lid lies. */
    private static final double SMALL = 0.62;
    private static final double LID = 11 / 16.0;
    /** Which of the planner's five places each gift has. */
    private static final int[] PLACE = {2, 0, 4, 1, 3};
    private static final List<String> ART = List.of("castle_music_box", "castle_basket", "castle_star_lamp", "castle_rocking_horse",
            "castle_snow_globe");
    private static final double[] SIZE = {1.2, 1.1, 1.1, 1.15, 1.2};
    private static final String KITTEN = "kitten";
    /** The kitten lies so high in its basket. */
    private static final double BLANKET = 0.15;
    private static final int STARS = 16;

    private final CastleKit kit;
    private final CastleSet set;
    private final Supplier<EveningRules> rules;
    private final Runnable save;
    private final Consumer<UUID> flowers;
    private final Runnable bush;
    private int taps;
    /** The fireworks are still on: the box comes after them. */
    private boolean later;
    /** The gift on its way from the box to its place, or -1. */
    private int onItsWay = -1;
    /** Something came out and turns before her: no other box yet. */
    private boolean opening;
    /** The box is on its way in. */
    private boolean arriving;
    /** Who sits on the horse, or {@code null}, and until when. */
    private UUID rider;
    private int until;
    private final Set<Integer> playing = new HashSet<>();
    private boolean open;
    private int unseen;
    private int ticks;

    /**
     * @param save    writes the rules down
     * @param flowers somebody has a flower to plant out of a box
     * @param bush    a golden bush came out of a box
     */
    TowerGifts(CastleKit kit, Supplier<EveningRules> rules, Runnable save, Consumer<UUID> flowers, Runnable bush) {
        this.kit = kit;
        this.set = kit.set();
        this.rules = rules;
        this.save = save;
        this.flowers = flowers;
        this.bush = bush;
        kit.taps().answer(BOX, tap -> box());
        kit.taps().answer(GIFT, tap -> {
            play(tap.number());
            if (tap.number() == HORSE) {
                ride(tap.player());
            }
        });
    }

    // ---- places --------------------------------------------------------------------------------------------------------------

    private static Spot on(Cell c) {
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, 0, 0);
    }

    /** Where the box stands, its front to whoever comes in from the balcony. */
    private Spot boxAt() {
        return on(kit.site().cell("gift_box")).facing(kit.site().spot("balcony"));
    }

    /** Where gift {@code n} stands, turned to the middle of the room. */
    private Spot place(int n) {
        Spot at = on(kit.site().gifts().get(PLACE[n])).facing(kit.site().spot("tower_room").plus(2, 0, 2));
        return n == HORSE ? at.turned(at.yaw() + 55) : at; // a horse is seen from its side
    }

    // ---- the box -----------------------------------------------------------------------------------------------------------------

    /** Whether a box stands there to be opened. */
    boolean waits() {
        return rules.get().boxes() > 0 && !later && !arriving;
    }

    /** Whether one is on its way in or going pop just now. */
    boolean busy() {
        return later || arriving || opening;
    }

    /** The bell was rung: whatever comes waits until {@link #arrive}. */
    void later() {
        later = rules.get().boxes() > 0;
    }

    /**
     * The fireworks are over: out of the last of them it comes down before the balcony, where everybody up there is looking,
     * stays a moment, and floats in over their heads. Whoever is elsewhere hears that something has come.
     */
    void arrive() {
        if (!later) {
            return;
        }
        later = false;
        for (Player p : kit.visitors()) {
            kit.stage().sound(p, "block.note_block.bell", 0.9, 1.2);
            set.after(5, () -> kit.stage().sound(p, "block.note_block.bell", 0.9, 1.6));
        }
        if (!open || opening) {
            return;
        }
        arriving = true;
        Spot at = boxAt();
        Spot b = kit.site().spot("balcony").turned(at.yaw());
        Spot there = b.plus(0, 1.7, 3.9);
        box(b.plus(0, 7, 7));
        glide(2, there, 28);
        for (int i = 0; i < 6; i++) {
            Spot by = b.plus(0, 7 - i, 7 - i * 0.6);
            set.after(3 + i * 5, () -> kit.stage().sparkle(by, Particle.END_ROD, 6, 0.6, 0.02));
        }
        set.after(32, () -> {
            set.props().bounce("box.lid");
            kit.stage().sound(b, "block.note_block.bell", 1, 1.5);
            kit.stage().sparkle(there.plus(0, 0.8, 0), Particle.CHERRY_LEAVES, 30, 0.9, 0);
        });
        set.after(46, () -> size(SMALL, 8)); // so that it fits through the door over their heads, and is in nobody's face
        glide(54, b.plus(0, 2.35, -0.1), 10);
        glide(64, b.plus(0, 2.3, -2), 8);
        glide(72, b.plus(0, 2.1, -4), 7);
        glide(79, at, COMES - 80);
        set.after(80, () -> size(BIG, COMES - 82));
        set.after(COMES, () -> {
            arriving = false;
            down(at);
            kit.stage().sound(at, "block.wool.place", 1, 0.7);
            kit.stage().sound(at, "block.note_block.bell", 1, 1.5);
            set.props().bounce("box.lid");
            kit.stage().sparkle(at.plus(0, 1, 0), Particle.CHERRY_LEAVES, 30, 0.9, 0);
        });
    }

    private void glide(int after, Spot to, int ticks) {
        set.after(after, () -> {
            for (String part : List.of("box.body", "box.lid")) {
                set.props().glide(part, to, ticks);
            }
        });
    }

    private void size(double big, int ticks) {
        set.props().size("box.body", big, ticks);
        set.props().size("box.lid", big, LID * big, ticks);
    }

    private void box(Spot at) {
        set.props().put("box.body", Prop.art("castle_giftbox", at).scale(BIG).light(15));
        set.props().put("box.lid", Prop.art("castle_giftlid", at).scale(BIG).shift(0, LID * BIG, 0).light(15));
    }

    /** It is in its place, to be tapped. */
    private void down(Spot at) {
        box(at);
        set.props().tap("box.tap", at, 1.35, 1.75, BOX);
    }

    private void box() {
        if (!waits() || opening) {
            return;
        }
        Spot at = boxAt();
        taps++;
        if (taps < TAPS) {
            for (int i = 0; i < 6; i++) { // from side to side, and still
                float lean = i == 5 ? 0 : (i % 2 == 0 ? 6 : -6) * taps;
                set.after(1 + i * 3, () -> {
                    for (String part : List.of("box.body", "box.lid")) {
                        set.props().glide(part, new Spot(at.x(), at.y(), at.z(), at.yaw(), lean), 3);
                    }
                });
            }
            kit.stage().sound(at, "block.wool.hit", 1, 0.8 + taps * 0.2);
            for (int i = 0; i <= taps; i++) {
                double pitch = 0.8 + 0.2 * taps + i * 0.2;
                set.after(1 + i * 4, () -> kit.stage().sound(at, "block.note_block.bit", 0.7, pitch));
            }
            if (taps == TAPS - 1) { // something in there wants to come out
                kit.stage().sparkle(at.plus(0, 1.2, 0), Particle.END_ROD, 14, 0.5, 0.05);
                kit.stage().sound(at, "block.note_block.chime", 0.8, 1.6);
            }
            return;
        }
        open(at);
    }

    private void open(Spot at) {
        List<Player> here = kit.visitors(Area.TOWER_ROOM);
        List<UUID> ids = new ArrayList<>();
        here.forEach(p -> ids.add(p.getUniqueId()));
        Inside in = rules.get().open(ids, kit.random());
        if (in == null) {
            return;
        }
        ids.forEach(id -> {
            if (in == Inside.FLOWERS) {
                flowers.accept(id);
            }
        });
        save.run(); // theirs before anything is shown
        taps = 0;
        opening = true;
        int gift = rules.get().gifts() - 1;
        set.props().take("box.tap");
        set.props().glide("box.lid", at.plus(1.2, 3.4, 0.6).turned(at.yaw() + 140), 16);
        set.after(17, () -> set.props().take("box.lid"));
        set.after(6, () -> set.props().size("box.body", 0.05, 10));
        set.after(17, () -> set.props().take("box.body"));
        kit.stage().sound(at, "entity.firework_rocket.blast", 0.8, 1.2);
        kit.stage().sound(at, "entity.firework_rocket.twinkle", 0.8, 1.3);
        kit.stage().sound(at, "ui.toast.challenge_complete", 0.7, 1.3);
        for (Material m : List.of(Material.PINK_WOOL, Material.YELLOW_WOOL, Material.LIGHT_BLUE_WOOL, Material.LIME_WOOL,
                Material.PURPLE_WOOL)) { // confetti
            for (int i = 0; i < 3; i++) {
                set.after(1 + i * 5, () -> kit.stage().crumbs(at.plus(0, 1.7, 0), m, 10));
            }
        }
        for (int i = 0; i < 4; i++) {
            set.after(1 + i * 14, () -> kit.stage().sparkle(at.plus(0, 2.4, 0), Particle.CHERRY_LEAVES, 30, 1.6, 0));
        }
        kit.stage().sparkle(at.plus(0, 1, 0), Particle.END_ROD, 30, 0.5, 0.12);
        double[] tune = {1, 1.26, 1.5, 2, 1.5, 2};
        for (int i = 0; i < tune.length; i++) {
            double pitch = tune[i];
            set.after(4 + i * 5, () -> kit.stage().sound(at, "block.note_block.bell", 1, pitch));
        }
        String art = in == Inside.GIFT ? ART.get(gift) : in == Inside.BUSH ? "castle_golden_rose" : "castle_flower_daisy";
        double size = in == Inside.GIFT ? SIZE[gift] : 0.9;
        onItsWay = in == Inside.GIFT ? gift : -1;
        Spot up = at.plus(0, 0.75, 0);
        set.after(6, () -> set.props().grow("new", Prop.art(art, up).scale(size * 1.25).light(15)));
        for (int i = 1; i <= 12; i++) { // round it goes, for all to see
            float yaw = at.yaw() + i * 45;
            set.after(14 + i * 5, () -> set.props().glide("new", up.turned(yaw), 5));
        }
        set.after(SHOWN, () -> {
            switch (in) {
                case GIFT -> {
                    Spot to = place(gift);
                    set.props().size("new", size, 18);
                    set.props().glide("new", new Spot(to.x(), to.y() + 1.2, to.z(), to.yaw(), 0), 18);
                    set.after(19, () -> set.props().glide("new", to, 6));
                    set.after(26, () -> landed(gift));
                }
                case BUSH, FLOWERS -> {
                    if (in == Inside.BUSH) { // out over the balcony and down to the others
                        set.props().glide("new", kit.site().spot("balcony").plus(0, 1.6, 0), 24);
                        kit.stage().sound(at, "entity.firework_rocket.launch", 0.6, 1.5);
                    }
                    set.props().size("new", 0.05, 24);
                    set.after(25, () -> {
                        set.props().take("new");
                        opening = false;
                        if (in == Inside.BUSH) {
                            bush.run();
                        }
                    });
                }
            }
        });
    }

    /** It stands where it stays from now on, and shows what it does. */
    private void landed(int gift) {
        set.props().take("new");
        onItsWay = -1;
        opening = false;
        kit.stage().sound(place(gift), "block.wool.place", 0.9, 1);
        stands();
        play(gift);
    }

    // ---- the gifts --------------------------------------------------------------------------------------------------------------------

    /** Every gift that is there, in its place. */
    private void stands() {
        for (int n = 0; n < EveningRules.GIFTS; n++) {
            boolean there = n < rules.get().gifts() && n != onItsWay;
            String name = "gift." + n;
            if (!there) {
                set.props().takeAll(name);
                if (n == 1) {
                    set.figures().remove(KITTEN);
                }
                continue;
            }
            Spot at = place(n);
            if (!playing.contains(n)) { // what plays moves by itself
                set.props().put(name, Prop.art(ART.get(n), at).scale(SIZE[n]).light(14));
            }
            set.props().tap(name + ".tap", at, 1.2, n == HORSE ? 1.7 : 1.35, GIFT + n);
            if (n == 0 && !playing.contains(0)) {
                set.props().put(name + ".dancer", Prop.art("castle_dancer", dancer()).scale(0.7).light(15));
            }
            if (n == 1 && set.figures().get(KITTEN) == null) {
                set.figures().add(KITTEN, Body.animal(EntityType.CAT, 1.15).young().with(e -> {
                    if (e instanceof Cat c) {
                        c.setCatType(Cat.Type.RED);
                        c.setSitting(true);
                    }
                }), at.plus(0, BLANKET, 0));
            }
        }
    }

    private Spot dancer() {
        return place(0).plus(0, 7.9 / 16 * SIZE[0], 0);
    }

    private void play(int n) {
        play(n, true);
    }

    /** @param tapped somebody tapped it: when it plays already, it hops */
    private void play(int n, boolean tapped) {
        if (n < 0 || n >= EveningRules.GIFTS || n >= rules.get().gifts() || n == onItsWay) {
            return;
        }
        Spot at = place(n);
        if (!playing.add(n)) { // it plays on
            if (tapped) {
                set.props().bounce("gift." + n);
                kit.stage().sound(at, "block.note_block.chime", 0.5, 1.6);
            }
            return;
        }
        set.after(PLAYS[n], () -> {
            playing.remove(n);
            stands();
        });
        kit.stage().sparkle(at.plus(0, 1.1, 0), Particle.HAPPY_VILLAGER, 6, 0.4, 0);
        switch (n) {
            case 0 -> music(at);
            case 1 -> kitten(at);
            case 2 -> stars(at);
            case HORSE -> horse(at);
            default -> snow(at);
        }
    }

    /** The dancer turns while her tune plays, and bows down to her plate when it is over. */
    private void music(Spot at) {
        sing(Melody.TWINKLE, at.plus(0, 1, 0));
        Spot d = dancer();
        for (int i = 0; i * 4 < Melody.TWINKLE.length(); i++) {
            int k = i;
            set.after(1 + i * 4, () -> {
                set.props().glide("gift.0.dancer", d.plus(0, k % 6 < 3 ? 0.06 : 0, 0).turned(d.yaw() + k * 30), 4);
                if (k % 8 == 0) {
                    kit.stage().sparkle(d.plus(0, 1, 0), Particle.NOTE, 1, 0.3, 1);
                }
            });
        }
        set.after(Melody.TWINKLE.length() + 6, () -> set.props().glide("gift.0.dancer", d, 6));
    }

    private void sing(Melody m, Spot at) {
        for (Melody.Hit h : m.hits()) {
            set.after(1 + h.at(), () -> kit.stage().sound(at, h.voice().sound(), h.volume(), h.voice().pitch(h.note())));
        }
    }

    /** It purrs, mews and rolls its head: hearts. */
    private void kitten(Spot at) {
        Figure f = set.figures().get(KITTEN);
        set.props().bounce("gift.1");
        kit.stage().sound(at, "entity.cat.purreow", 0.9, 1.5);
        for (int i = 0; i < 3; i++) {
            int k = i;
            set.after(10 + i * 22, () -> {
                kit.stage().sound(at, "entity.cat.purr", 1, 1.2);
                kit.stage().sparkle(at.plus(0, 1, 0), Particle.HEART, 2, 0.3, 0);
                if (f != null && k < 2) {
                    f.nod();
                }
            });
        }
        if (f != null) {
            Player near = kit.nearest(at, 6);
            if (near != null) {
                f.face(kit.stage().where(near));
            }
            f.hop(2);
            set.after(66, () -> kit.stage().sound(at, "entity.cat.ambient", 0.8, 1.7));
        }
    }

    /** The ceiling is full of stars that wander round. */
    private void stars(Spot at) {
        Spot middle = kit.site().spot("tower_room").plus(2, 5.35, 2);
        set.props().put("gift.2", Prop.art(ART.get(2), at).scale(SIZE[2]).light(14));
        kit.stage().sound(at, "block.beacon.activate", 0.5, 1.8);
        for (int i = 0; i < STARS; i++) {
            double far = i % 3 == 0 ? 2.6 : i % 3 == 1 ? 4.6 : 6;
            double from = Math.PI * 2 * i / STARS + i % 3;
            String name = "star." + i;
            double size = 0.5 + i % 4 * 0.13;
            double down = i % 2 * 0.5;
            double pitch = Math.pow(2, (new int[]{0, 7, 4, 12, 9, 2}[i % 6] - 3) / 12.0);
            set.after(2 + i * 3, () -> {
                set.props().grow(name, Prop.art("castle_star", round(middle, far, from).plus(0, -down, 0)).scale(size).upright().light(15));
                kit.stage().sound(middle.plus(0, -3, 0), "block.note_block.chime", 0.5, pitch);
            });
            for (int k = 1; k <= 6; k++) {
                double angle = from + k * 0.28;
                set.after(10 + i * 3 + (k - 1) * 40, () -> set.props().glide(name, round(middle, far, angle).plus(0, -down, 0), 40));
            }
            set.after(PLAYS[2] - 24 + i % 5 * 4, () -> set.props().size(name, 0.03, 5));
        }
        for (int i = 0; i < 9; i++) {
            set.after(20 + i * 30, () -> kit.stage().sparkle(middle.plus(0, -1.4, 0), Particle.END_ROD, 6, 3, 0.005));
        }
        set.after(PLAYS[2] - 1, () -> set.props().takeAll("star."));
    }

    private static Spot round(Spot middle, double far, double angle) {
        return middle.plus(Math.sin(angle) * far, 0, Math.cos(angle) * far);
    }

    /** It rocks and gallops on the spot, slower and slower. */
    private void horse(Spot at) {
        kit.stage().sound(at, "entity.horse.ambient", 0.8, 1.6);
        for (int i = 0; i < 24; i++) {
            float lean = (float) ((i % 2 == 0 ? 13 : -13) * (i < 14 ? 1 : (24 - i) / 11.0));
            double loud = i < 14 ? 0.7 : 0.4;
            int k = i;
            set.after(2 + i * 5, () -> {
                set.props().glide("gift.3", new Spot(at.x(), at.y(), at.z(), at.yaw(), k == 23 ? 0 : lean), 5);
                if (rider != null) { // up and down with it, gently
                    kit.stage().sway(rider, saddle().ahead(k == 23 ? 0 : lean * 0.009, 0).plus(0, k % 2 * 0.05, 0), 5);
                }
                kit.stage().sound(at, "entity.horse.gallop", loud, 1.5);
                if (k % 6 == 0) {
                    kit.stage().sparkle(at.plus(0, 1.7, 0), Particle.HEART, 1, 0.3, 0);
                }
            });
        }
        set.after(124, () -> kit.stage().sound(at, "entity.horse.breathe", 0.8, 1.5));
    }

    private Spot saddle() {
        return place(HORSE).plus(0, SADDLE, 0);
    }

    /** Whoever tapped it is up in the saddle, when nobody else is. */
    private void ride(Player p) {
        if (rules.get().gifts() <= HORSE || onItsWay == HORSE) {
            return;
        }
        if (rider == null) {
            kit.seats().up(p.getUniqueId()); // from the window seat straight into the saddle
        }
        if (rider == null && kit.stage().sit(p, saddle())) {
            rider = p.getUniqueId();
            kit.stage().sound(saddle(), "entity.horse.saddle", 0.8, 1.2);
        }
        if (p.getUniqueId().equals(rider)) {
            until = ticks + RIDE;
        }
    }

    /** On and on until the ride is over, or she has got down by herself: then she stands beside it. */
    private void riding() {
        if (rider == null) {
            return;
        }
        boolean sits = kit.stage().sits(rider);
        if (sits && (playing.contains(HORSE) || ticks < until)) {
            play(HORSE, false);
            return;
        }
        Spot at = place(HORSE);
        Spot middle = kit.site().spot("tower_room").plus(2, 0, 2);
        kit.stage().rise(rider, at.facing(middle).ahead(1.35, 0).facing(at));
        rider = null;
    }

    /** It is shaken, and it snows in the whole room. */
    private void snow(Spot at) {
        for (int i = 0; i < 7; i++) {
            float lean = i == 6 ? 0 : i % 2 == 0 ? 11 : -11;
            set.after(1 + i * 3, () -> set.props().glide("gift.4", new Spot(at.x(), at.y(), at.z(), at.yaw(), lean), 3));
        }
        kit.stage().sound(at, "block.powder_snow.step", 1, 1.2);
        sing(Melody.SLEIGH, at.plus(0, 1, 0));
        Spot middle = kit.site().spot("tower_room").plus(2, 0, 2);
        for (int t = 14; t < Melody.SLEIGH.length() - 30; t += 2) {
            set.after(t, () -> {
                for (int i = 0; i < 3; i++) {
                    double far = Math.sqrt(kit.random().nextDouble()) * 7;
                    kit.stage().sparkle(round(middle, far, kit.random().nextDouble() * Math.PI * 2).plus(0, 5, 0), Particle.SNOWFLAKE, 4, 0.5,
                            0.01);
                }
            });
        }
    }

    // ---- every tick, every second ------------------------------------------------------------------------------------------------------------

    void tick() {
        ticks++;
        riding();
    }

    void left(UUID player) {
        if (player.equals(rider)) {
            kit.stage().rise(rider, null);
            rider = null;
        }
    }

    void second() {
        boolean here = !kit.visitors(Area.TOWER_ROOM).isEmpty() || !kit.visitors(Area.STAIR).isEmpty();
        unseen = here ? 0 : unseen + 1;
        if (!here && (unseen > 8 || !open)) {
            if (open) {
                forget();
                set.clear();
            }
            return;
        }
        open = true;
        stands();
        if (opening || arriving) {
            return;
        }
        if (waits()) {
            if (!set.props().has("box.body")) {
                taps = 0;
                down(boxAt());
            }
            if (ticks % 60 < 20) { // it wants to be opened
                set.props().bounce("box.lid");
                kit.stage().sparkle(boxAt().plus(0, 1.6, 0), Particle.HAPPY_VILLAGER, 3, 0.5, 0);
            }
        } else if (!later) {
            set.props().takeAll("box.");
        }
    }

    void stop() {
        forget();
        later = false;
    }

    /** Nothing is in the middle of anything any more. */
    private void forget() {
        taps = 0;
        onItsWay = -1;
        opening = false;
        arriving = false;
        playing.clear();
        if (rider != null) {
            kit.stage().rise(rider, null);
            rider = null;
        }
        open = false;
        unseen = 0;
    }
}
