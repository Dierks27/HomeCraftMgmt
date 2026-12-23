package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.PeekPlace;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.pack.CastleHuntArt;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The castle's thirty places to look in, each of which answers every tap with something funny, whether there is a hunt on
 * or not: a bush lets butterflies fly, a rabbit peep out or a bee grumble; a book flutters off its shelf, or sneezes, or a
 * kitten was asleep behind it; a vase wobbles and a daisy, a chick or bubbles come out; a hat box puts something silly on
 * your head for ten seconds; and a toy hops out of a toy chest and in again.
 *
 * <p>Whoever taps again before a place is done sees the end of it all the same: what is out hops and squeaks, and the next
 * thing it can do comes with the first tap after that.
 *
 * <p>What a place does next depends on nothing but how often it was tapped. <b>This class doesn't know where a jewel is</b>
 * and is never told, so it can't give one away; and nothing here happens at a place nobody taps.
 */
final class PeekPlaces {

    /** How long a silly hat stays on (ticks). */
    static final int HAT = 200;

    private record Hat(Material what, String name) {
    }

    private static final List<Hat> HATS = List.of(new Hat(Material.LILY_PAD, "Lily pad"), new Hat(Material.MELON, "Melon"),
            new Hat(Material.CAKE, "Cake"), new Hat(Material.SLIME_BLOCK, "Jelly"), new Hat(Material.FLOWER_POT, "Flower pot"),
            new Hat(Material.HAY_BLOCK, "Hay"));

    private enum Toy {
        DUCK("castle_duck", "block.note_block.didgeridoo", 1.9), TEDDY("castle_teddy", "block.note_block.bit", 1.2),
        BALL("castle_bounce_ball", "entity.slime.squish_small", 1.4);

        final String art;
        final String voice;
        final double pitch;

        Toy(String art, String voice, double pitch) {
            this.art = art;
            this.voice = voice;
            this.pitch = pitch;
        }
    }

    private final CastleKit kit;
    private final CastleSet set;
    /** How often each place was tapped: what it does next, and which of its shows is the one that still counts. */
    private final Map<Integer, Integer> taps = new HashMap<>();
    /** The places in the middle of something. */
    private final Set<Integer> busy = new HashSet<>();
    /** Which hat each player got last, so an older one's time running out doesn't take a newer one off. */
    private final Map<UUID, Integer> hats = new HashMap<>();
    private int hatNo;

    PeekPlaces(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
    }

    List<PeekPlace> places() {
        return kit.site().peeks();
    }

    /** The middle of the top of place {@code n}, turned to {@code to}. */
    Spot top(int n, Spot to) {
        PeekPlace p = places().get(n);
        double high = switch (p.kind()) {
            case CHEST -> 0.875;
            case VASE -> 1.25;
            default -> 1;
        };
        return new Spot(p.at().x() + 0.5, p.at().y() + high, p.at().z() + 0.5, 0, 0).facing(to);
    }

    /** Place {@code n} was tapped by {@code p} ({@code null}: it shows by itself what it does, turned to {@code from}). */
    void answer(int n, Player p, Spot from) {
        if (n < 0 || n >= places().size()) {
            return;
        }
        Spot them = from == null ? kit.stage().where(p) : from;
        PeekPlace place = places().get(n);
        if (busy.contains(n)) {
            again(n, place, top(n, them));
            return;
        }
        int nth = taps.merge(n, 1, Integer::sum) - 1;
        clear(n);
        Spot top = top(n, them);
        busy.add(n);
        int ticks = switch (place.kind()) {
            case BUSH -> bush(n, top, (n + nth) % 3);
            case CASE -> shelf(n, top, (n + nth) % 3);
            case VASE -> vase(n, place, top, (n + nth) % 3);
            case HAT_BOX -> hatBox(n, place, top, p);
            case CHEST -> chest(n, place, top, Toy.values()[(n + nth) % Toy.values().length]);
        };
        boxes(n, place, top);
        set.after(ticks, () -> {
            busy.remove(n);
            set.props().take(name(n) + "tap");
            set.props().take(name(n) + "tap.floor");
        });
    }

    /**
     * What is out of a place is that place, to a tap, for as long as it is out: a box over it, and one where a toy hops about
     * on the floor. The same at every place of a kind, and none anywhere before somebody taps.
     */
    private void boxes(int n, PeekPlace place, Spot top) {
        String key = CastleSite.PEEK + n;
        double wide = place.kind() == Peek.BUSH ? 1.3 : 0.95;
        set.props().tap(name(n) + "tap", top, wide, place.kind() == Peek.BUSH || place.kind() == Peek.HAT_BOX ? 1.8 : 1.35, key);
        if (place.kind() == Peek.CHEST) {
            set.props().tap(name(n) + "tap.floor", floor(place, top), 0.8, 1, key);
        }
    }

    /** Where a toy hops before its chest. */
    private static Spot floor(PeekPlace place, Spot top) {
        return top.ahead(1.05, 0).plus(0, place.at().y() - top.y(), 0);
    }

    /** Tapped in the middle of it: that goes on, and what is out of it hops. */
    private void again(int n, PeekPlace place, Spot top) {
        for (String what : OUT) {
            set.props().bounce(name(n) + what);
            Figure f = set.figures().get(name(n) + what);
            if (f != null) {
                f.hop(1);
            }
        }
        switch (place.kind()) {
            case BUSH -> {
                sound(top, "block.azalea_leaves.hit", 1.3);
                kit.stage().sparkle(top.plus(0, 0.2, 0), Particle.CHERRY_LEAVES, 6, 0.4, 0);
            }
            case CASE -> sound(top, "item.book.page_turn", 1.6);
            case VASE -> {
                kit.stage().wobble(place.at());
                sound(top, "block.decorated_pot.insert_fail", 1.3);
            }
            case HAT_BOX -> sound(top, "entity.slime.squish_small", 1.9);
            case CHEST -> sound(top, "block.note_block.bit", 1.8);
        }
    }

    /** What all can come out of a place, by name. */
    private static final List<String> OUT = List.of("fly0", "fly1", "fly2", "bee", "who", "book", "daisy", "hat", "toy");

    private String name(int n) {
        return "peek." + n + ".";
    }

    /** Whatever it was still doing is over. */
    private void clear(int n) {
        set.props().takeAll(name(n));
        for (String f : set.figures().names()) {
            if (f.startsWith(name(n))) {
                set.figures().remove(f);
            }
        }
        PeekPlace p = places().get(n);
        if (p.kind() == Peek.HAT_BOX || p.kind() == Peek.CHEST) {
            kit.stage().lid(p.at(), false);
        }
    }

    /** In so many ticks, unless it does the next thing already. */
    private void after(int n, int ticks, Runnable what) {
        int now = taps.get(n);
        set.after(ticks, () -> {
            if (taps.getOrDefault(n, 0) == now) {
                what.run();
            }
        });
    }

    private void sound(Spot at, String sound, double pitch) {
        kit.stage().sound(at, sound, 0.9, pitch);
    }

    // ---- bushes ------------------------------------------------------------------------------------------------------------------

    // each of these says how long it takes (ticks)

    private int bush(int n, Spot top, int which) {
        sound(top, "block.azalea_leaves.break", 1);
        kit.stage().sparkle(top.plus(0, 0.3, 0), Particle.CHERRY_LEAVES, 24, 0.5, 0);
        switch (which) {
            case 0 -> {
                sound(top, "block.note_block.chime", 1.6);
                for (int i = 0; i < CastleHuntArt.BUTTERFLIES.size(); i++) {
                    butterfly(n, top, i);
                }
                return 76;
            }
            case 1 -> {
                return animal(n, top, Body.animal(EntityType.RABBIT, 1.3).young(), "entity.rabbit.ambient", 1.3);
            }
            default -> {
                Spot in = top.plus(0, -0.5, 0);
                Figure bee = set.figures().add(name(n) + "bee", Body.animal(EntityType.BEE, 0.8), in);
                sound(top, "entity.bee.pollinate", 1.2);
                bee.walk(ring(top.plus(0, 0.7, 0), 0.9, 3, in), 5, () -> {
                    sound(top, "block.azalea_leaves.hit", 1.2);
                    set.figures().remove(name(n) + "bee");
                });
                return 86;
            }
        }
    }

    /** So many times round {@code at}, and then to {@code end}. */
    private static List<Spot> ring(Spot at, double r, int times, Spot end) {
        List<Spot> out = new java.util.ArrayList<>();
        for (int i = 0; i <= times * 8; i++) {
            double a = Math.PI / 4 * i;
            out.add(at.plus(Math.sin(a) * r, Math.sin(a * 0.7) * 0.25, Math.cos(a) * r));
        }
        out.add(end);
        return out;
    }

    /** It flutters up out of the bush, round, and away. */
    private void butterfly(int n, Spot top, int i) {
        String name = name(n) + "fly" + i;
        Spot[] way = new Spot[9];
        way[0] = top.plus(0, -0.2, 0);
        for (int k = 1; k < way.length; k++) {
            double a = Math.PI * 2 / 3 * i + k * 0.95;
            double r = 0.35 + 0.1 * k;
            way[k] = top.plus(Math.sin(a) * r, 0.25 + k * 0.17 + (k % 2 == 0 ? 0.16 : 0), Math.cos(a) * r);
        }
        after(n, 1 + i * 4, () -> {
            set.props().grow(name, Prop.art("castle_butterfly_" + CastleHuntArt.BUTTERFLIES.get(i), way[0].facing(way[1])).scale(0.9));
            for (int k = 1; k < way.length; k++) {
                Spot to = way[k];
                Spot next = way[Math.min(way.length - 1, k + 1)];
                after(n, 2 + (k - 1) * 8, () -> set.props().glide(name, to.facing(next), 8));
            }
            after(n, 2 + (way.length - 2) * 8, () -> set.props().size(name, 0.05, 8));
            after(n, 2 + (way.length - 1) * 8, () -> set.props().take(name));
        });
    }

    /** Somebody small pops up out of it, looks about, and is gone again. */
    private int animal(int n, Spot top, Body body, String voice, double pitch) {
        String name = name(n) + "who";
        Spot in = top.plus(0, -0.7, 0);
        Figure f = set.figures().add(name, body, in);
        f.leap(top, 0.6, 9, () -> {
            sound(top, voice, pitch);
            f.hop(2);
        });
        after(n, 34, f::nod);
        after(n, 44, () -> sound(top, voice, Math.min(2, pitch * 1.2)));
        after(n, 58, () -> f.leap(in, 0.5, 9, () -> {
            kit.stage().sparkle(top, Particle.POOF, 4, 0.15, 0.01);
            set.figures().remove(name);
        }));
        return 68;
    }

    // ---- bookcases -----------------------------------------------------------------------------------------------------------------

    private int shelf(int n, Spot top, int which) {
        String book = name(n) + "book";
        Spot in = top.ahead(0.35, 0).plus(0, -0.55, 0);
        sound(top, "block.chiseled_bookshelf.pickup", 1.1);
        switch (which) {
            case 0 -> { // it flaps once round and back into its place
                List<Spot> way = ring(top.ahead(0.9, 0).plus(0, 0.55, 0), 0.6, 1, in);
                set.props().grow(book, Prop.art("castle_book", in).scale(0.8));
                for (int k = 0; k < way.size(); k++) {
                    Spot to = way.get(k);
                    Spot next = way.get(Math.min(way.size() - 1, k + 1));
                    boolean up = k % 2 == 0;
                    after(n, 4 + k * 5, () -> {
                        set.props().glide(book, to.facing(next).plus(0, up ? 0.14 : 0, 0), 5);
                        sound(to, "item.book.page_turn", up ? 1.6 : 1.3);
                    });
                }
                after(n, 6 + way.size() * 5, () -> {
                    set.props().take(book);
                    sound(top, "block.chiseled_bookshelf.insert", 1.1);
                });
                return 7 + way.size() * 5;
            }
            case 1 -> { // dust: it sneezes three times
                Spot on = top.plus(0, 0.02, 0);
                set.props().grow(book, Prop.art("castle_book", on).scale(0.95));
                for (int k = 0; k < 3; k++) {
                    double pitch = 1.1 + k * 0.2;
                    after(n, 14 + k * 14, () -> {
                        set.props().bounce(book);
                        sound(on, "entity.panda.sneeze", pitch);
                        kit.stage().sparkle(on.ahead(0.5, 0).plus(0, 0.4, 0), Particle.WHITE_ASH, 20, 0.25, 0);
                        kit.stage().sparkle(on.ahead(0.4, 0).plus(0, 0.4, 0), Particle.POOF, 5, 0.12, 0.03);
                    });
                }
                after(n, 62, () -> set.props().size(book, 0.05, 6));
                after(n, 68, () -> {
                    set.props().take(book);
                    sound(top, "block.chiseled_bookshelf.insert", 1.1);
                });
                return 69;
            }
            default -> {
                return animal(n, top, Body.animal(EntityType.CAT, 1.1).young(), "entity.cat.ambient", 1.5);
            }
        }
    }

    // ---- vases --------------------------------------------------------------------------------------------------------------------------

    private int vase(int n, PeekPlace place, Spot top, int which) {
        kit.stage().wobble(place.at());
        sound(top, "block.decorated_pot.insert_fail", 1);
        switch (which) {
            case 0 -> {
                String name = name(n) + "daisy";
                Spot down = top.plus(0, -0.85, 0);
                set.props().put(name, Prop.art("castle_daisy", down).scale(0.85));
                after(n, 8, () -> {
                    set.props().glide(name, top.plus(0, -0.12, 0), 5);
                    sound(top, "block.note_block.xylophone", 1.8);
                    kit.stage().sparkle(top.plus(0, 0.6, 0), Particle.HAPPY_VILLAGER, 5, 0.25, 0);
                });
                for (int k = 0; k < 4; k++) { // it looks from side to side
                    double turn = top.yaw() + (k == 3 ? 0 : k % 2 == 0 ? 28 : -28);
                    after(n, 20 + k * 10, () -> set.props().glide(name, top.plus(0, -0.12, 0).turned(turn), 6));
                }
                after(n, 64, () -> {
                    set.props().glide(name, down, 5);
                    sound(top, "block.note_block.xylophone", 1.1);
                });
                after(n, 70, () -> set.props().take(name));
                return 71;
            }
            case 1 -> {
                return animal(n, top, Body.animal(EntityType.CHICKEN, 1.3).young(), "entity.chicken.ambient", 1.7);
            }
            default -> {
                for (int k = 0; k < 8; k++) {
                    double up = 0.2 + k * 0.17;
                    after(n, 4 + k * 5, () -> {
                        kit.stage().sparkle(top.plus(0, up, 0), Particle.BUBBLE_POP, 7, 0.1 + up * 0.18, 0.02);
                        sound(top, "block.bubble_column.bubble_pop", 0.8 + up * 0.6);
                    });
                }
                after(n, 48, () -> sound(top, "entity.player.burp", 1.7));
                return 54;
            }
        }
    }

    // ---- hat boxes ----------------------------------------------------------------------------------------------------------------------

    private int hatBox(int n, PeekPlace place, Spot top, Player p) {
        kit.stage().lid(place.at(), true);
        int no = hatNo++;
        Hat hat = HATS.get(no % HATS.size());
        String name = name(n) + "hat";
        after(n, 6, () -> {
            set.props().grow(name, Prop.item(hat.what(), top.plus(0, 0.1, 0)).scale(0.6));
            sound(top, "entity.slime.jump_small", 1.5);
        });
        after(n, 9, () -> set.props().glide(name, top.plus(0, 1.15, 0).turned(top.yaw() + 170), 8));
        after(n, 19, () -> {
            Spot head = p == null ? null : kit.stage().where(p);
            if (head != null && kit.visitors().contains(p)) {
                set.props().glide(name, new Spot(head.x(), head.y() + 1.7, head.z(), head.yaw(), 0), 7);
            }
        });
        after(n, 27, () -> {
            set.props().take(name);
            if (p == null || !kit.visitors().contains(p)) {
                return;
            }
            kit.stage().hat(p, hat.what(), hat.name());
            hats.put(p.getUniqueId(), no);
            Spot at = kit.stage().where(p);
            kit.stage().sparkle(at.plus(0, 2, 0), Particle.HAPPY_VILLAGER, 6, 0.3, 0);
            sound(at, "entity.slime.squish_small", 1.6);
            sound(at, "block.note_block.bit", 1.5);
            set.after(5, () -> sound(at, "block.note_block.bit", 1.9));
            set.after(HAT, () -> {
                if (hats.remove(p.getUniqueId(), no) && kit.visitors().contains(p)) {
                    kit.stage().hat(p, null, null);
                    kit.stage().sound(p, "entity.item.pickup", 0.6, 0.8);
                }
            });
        });
        after(n, 40, () -> kit.stage().lid(place.at(), false));
        return 41;
    }

    // ---- toy chests ---------------------------------------------------------------------------------------------------------------------

    private int chest(int n, PeekPlace place, Spot top, Toy toy) {
        kit.stage().lid(place.at(), true);
        String name = name(n) + "toy";
        Spot in = top.plus(0, -0.55, 0);
        Spot over = top.ahead(0.35, 0).plus(0, 0.45, 0);
        Spot floor = floor(place, top);
        after(n, 5, () -> {
            set.props().grow(name, Prop.art(toy.art, in).scale(0.8));
            sound(top, toy.voice, toy.pitch);
        });
        double[][] hops = {{8, 7, 1, 0}, {15, 6, 2, 0}, {23, 4, 2, 0.45}, {27, 4, 2, 0}, {33, 4, 2, 0.45}, {37, 4, 2, 0},
                {54, 6, 1, 0}, {60, 5, 0, 0}}; // {when, how long, where (in, over the edge, on the floor), how high}
        for (double[] h : hops) {
            Spot to = (h[2] == 0 ? in : h[2] == 1 ? over : floor).plus(0, h[3], 0);
            after(n, (int) h[0], () -> set.props().glide(name, to, (int) h[1]));
            if (h[2] == 2 && h[3] == 0) {
                after(n, (int) (h[0] + h[1]), () -> sound(floor, toy.voice, toy.pitch));
            }
        }
        after(n, 66, () -> {
            set.props().take(name);
            kit.stage().lid(place.at(), false);
        });
        return 67;
    }

    // ---- coming and going ---------------------------------------------------------------------------------------------------------------

    /** Whatever silly hat {@code p} has on comes off now: there is a crown for that head. */
    void hatOff(Player p) {
        if (hats.remove(p.getUniqueId()) != null) {
            kit.stage().hat(p, null, null);
        }
    }

    /** They went home, hat and all. */
    void left(UUID player) {
        hats.remove(player);
    }

    /** Nobody is there any more. */
    void stop() {
        taps.clear();
        busy.clear();
        hats.clear();
    }
}
