package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.pack.CastleShowArt;
import com.dierks.homecraft.wand.DanceFigure;
import org.bukkit.DyeColor;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;

import java.util.List;

/**
 * The dancing animals of {@link AnimalShow}: who they are, how big, what they wear, and what they say. Eight of them come in
 * pairs, a small one and a big one of each in turn: one in a tutu, the other with a bow tie. A little chick runs after them
 * ({@link #CHICK}), and the last is somebody big nobody expects ({@link #guest}).
 *
 * <p>Where a thing sits is counted on an animal of its own size, a block being a block, from between its feet: {@code up} and
 * {@code ahead} are the thing's middle.
 */
final class Troupe {

    /** What a dancer wears: a model of {@code CastleArt}, its middle there, leaning so far (90: lying down). */
    record Wears(String what, String art, double size, double up, double ahead, double lean) {
    }

    /**
     * One dancer.
     *
     * @param size  how many times its own size it is
     * @param wide  how wide it is then, for its steps and its place
     * @param voice its own word, and how high it says it
     * @param up    what it wears when it stands on its hind legs, for one that can; else empty
     */
    record Dancer(String id, EntityType type, double size, boolean baby, double wide, double high, String voice, double pitch,
                  List<Wears> wears, List<Wears> up) {

        String kind() {
            return type.name();
        }

        /** Whether it dances on its hind legs. */
        boolean rears() {
            return !up.isEmpty();
        }
    }

    static final int PAIRS = 4;
    static final int DANCERS = 2 * PAIRS;
    /** The little one behind them all, and the guest: their places in a list of the whole troupe. */
    static final int CHICK = DANCERS;
    static final int GUEST = CHICK + 1;
    static final int ALL = GUEST + 1;

    private static final String[][] TUTUS = {{"pink", "yellow", "lilac", "blue"}, {"mint", "pink", "blue", "yellow"}, {"lilac", "blue", "pink", "mint"}};
    private static final String[][] TIES = {{"gold", "blue", "red", "green"}, {"red", "green", "gold", "blue"}, {"blue", "red", "green", "gold"}};
    private static final DyeColor[] WOOL = {DyeColor.WHITE, DyeColor.PINK, DyeColor.LIGHT_BLUE};

    private Troupe() {
    }

    private static Wears tutu(String colour, double size, double up, double ahead, double lean) {
        return new Wears("tutu", "castle_tutu_" + colour, size, up, ahead, lean);
    }

    private static Wears tie(String colour, double size, double up, double ahead, double lean) {
        return new Wears("tie", "castle_tie_" + colour, size, up, ahead, lean);
    }

    private static Dancer dancer(String id, EntityType type, double size, double wide, double high, String voice, double pitch,
                                 Wears... wears) {
        return new Dancer(id, type, size, false, wide * size, high * size, voice, pitch, List.of(wears), List.of());
    }

    /** Everybody at show {@code n} (0 is the first), in the order of their places: other colours and another guest each time. */
    static List<Dancer> at(int n) {
        String[] t = TUTUS[Math.floorMod(n, TUTUS.length)];
        String[] b = TIES[Math.floorMod(n, TIES.length)];
        return List.of(
                dancer("rabbit", EntityType.RABBIT, 1.7, 0.5, 1.05, "entity.rabbit.ambient", 1.4, tutu(t[0], 1.3, 0.3, -0.12, 42),
                        tie(t[0].equals("pink") ? "pink" : "gold", 0.45, 0.42, 0.2, 0)),
                dancer("frog", EntityType.FROG, 1.85, 0.5, 0.75, "entity.frog.ambient", 1.1, tie(b[0], 0.56, 0.13, 0.3, 0),
                        new Wears("hat", "castle_top_hat", 0.5, 0.49, 0, 0)),
                dancer("chicken", EntityType.CHICKEN, 1.6, 0.4, 0.95, "entity.chicken.ambient", 1.2, tutu(t[1], 1.05, 0.44, -0.02, 90)),
                dancer("fox", EntityType.FOX, 1.5, 0.6, 0.7, "entity.fox.ambient", 1.3, tie(b[1], 0.6, 0.12, 0.38, 0)),
                dancer("pig", EntityType.PIG, 1.25, 0.9, 0.9, "entity.pig.ambient", 1.3, tutu(t[2], 1.32, 0.64, -0.16, 12)),
                dancer("sheep", EntityType.SHEEP, 1.1, 0.9, 1.35, "entity.sheep.ambient", 1.1, tie(b[2], 0.95, 0.84, 0.66, 0)),
                dancer("cow", EntityType.COW, 1.1, 0.9, 1.4, "entity.cow.ambient", 1.2, tutu(t[3], 1.6, 1.05, -0.2, 12)),
                dancer("panda", EntityType.PANDA, 1.05, 1.2, 1.25, "entity.panda.ambient", 1.2, tie(b[3], 1.05, 0.34, 1.12, 0)),
                new Dancer("chick", EntityType.CHICKEN, 1.7, true, 0.4, 0.65, "entity.chicken.ambient", 1.9,
                        List.of(tie(t[1].equals("pink") ? "pink" : "red", 0.36, 0.4, 0, 0)), List.of()),
                guest(n));
    }

    /** Somebody big: a polar bear who gets up on its hind legs, and at every second show a camel. */
    static Dancer guest(int n) {
        if (Math.floorMod(n, 2) == 1) {
            return dancer("camel", EntityType.CAMEL, 1, 1.5, 2.7, "entity.camel.ambient", 1.2, tutu("yellow", 2.1, 1.62, -0.3, 8),
                    tie("pink", 1.3, 1.62, 1.02, 0));
        }
        return new Dancer("bear", EntityType.POLAR_BEAR, 1.35, false, 1.9, 1.9, "entity.polar_bear.ambient_baby", 0.9,
                List.of(tutu("white", 2.05, 1.0, -0.35, 8), tie("pink", 1.1, 0.72, 0.84, 0)),
                List.of(tutu("white", 2.3, 1.1, -0.55, 78), tie("pink", 1.2, 1.9, 0.42, -12)));
    }

    /** What its coat is like, once it stands. */
    static Body body(Dancer d, int n) {
        Body b = Body.animal(d.type(), d.size()).with(e -> {
            switch (e) {
                case Rabbit r -> r.setRabbitType(n % 2 == 0 ? Rabbit.Type.GOLD : Rabbit.Type.BLACK_AND_WHITE);
                case Fox f -> f.setFoxType(Fox.Type.RED);
                case Frog f -> f.setVariant(Frog.Variant.TEMPERATE);
                case Sheep s -> s.setColor(WOOL[Math.floorMod(n, WOOL.length)]);
                case Panda p -> {
                    p.setMainGene(Panda.Gene.NORMAL);
                    p.setHiddenGene(Panda.Gene.NORMAL);
                }
                default -> {
                    // as it is
                }
            }
        });
        return d.baby() ? b.young() : b;
    }

    /** {@code f} puts on what {@code d} wears. */
    static void dress(Figure f, Dancer d) {
        for (Wears w : d.wears()) {
            f.wear(w.what(), prop(w, d.size(), f.at()), w.up() * d.size(), w.ahead() * d.size());
        }
    }

    /** What it wears, where that sits now that it is on its hind legs, or on all fours again. */
    static void shift(Figure f, Dancer d, boolean up) {
        for (Wears w : up ? d.up() : d.wears()) {
            f.shift(w.what(), w.up() * d.size(), w.ahead() * d.size(), w.lean(), up ? DanceFigure.Act.REAR : null);
        }
    }

    /** Drawn about its own middle. */
    private static Prop prop(Wears w, double size, Spot at) {
        double times = w.size() * size;
        double middle = switch (w.what()) {
            case "tutu" -> CastleShowArt.MIDDLE;
            case "tie" -> CastleShowArt.KNOT;
            default -> 0; // a hat stands on a head
        };
        return Prop.art(w.art(), new Spot(at.x(), at.y(), at.z(), at.yaw(), (float) w.lean())).scale(times)
                .shift(0, -middle * times, 0);
    }
}
