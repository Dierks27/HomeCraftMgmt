package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Seat;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Cushion;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Every seat of the castle: a slab with a cushion on it (the game's own where there is one, a model of ours of the same size
 * elsewhere), at the tea table, on the benches, along the ballroom's walls, in the windows. One tap sits down; <b>any key to
 * walk, a jump or a crouch gets up again</b>, and whoever got up stands on clear floor beside the seat, never on a table. So
 * nobody can be stuck in a seat, however small they are.
 *
 * <p>Nobody sits on the cushion itself: it is there to be seen and tapped, and whoever sits does so on {@link CastleStage#sit}
 * at its top, the same on every version. What a tap on a stool at the tea table does is the {@link TeaParty}'s to say; it
 * calls {@link #sit}. The other seats are answered here.
 *
 * <p>Cushions lie only where somebody is near, so a quiet castle costs nothing.
 */
final class CastleSeats implements CastleRoom {

    /** The slab, and the cushion on it: somebody sits so high over the seat's own floor. */
    static final double SLAB = 0.5;
    static final double THICK = 0.25;
    static final double TOP = SLAB + THICK;
    /** The colours a cushion has: a guest's or nobody's, the first player's, the second's. */
    private static final Map<String, DyeColor> DYES = Map.of("white", DyeColor.WHITE, "pink", DyeColor.PINK, "blue",
            DyeColor.LIGHT_BLUE);
    private static final double FAR = 24;
    private static final double STOREY = 5;
    /** Whoever came walking has the key down still: it counts once it was up, or after so long (ticks). */
    static final int ARMED = 20;
    /** So long a key has to be down (ticks). */
    static final int HELD = 2;

    private static final class Sitter {
        final int seat;
        int ticks;
        boolean armed;
        int held;

        Sitter(int seat) {
            this.seat = seat;
        }
    }

    private final CastleKit kit;
    private final CastleSet set;
    private final Map<UUID, Sitter> sitting = new HashMap<>();
    private IntFunction<String> colours = n -> "white";
    private Consumer<UUID> stood = id -> {
    };

    CastleSeats(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        kit.taps().answer(CastleSite.BENCH, tap -> {
            if (tap.number() >= 0 && tap.number() < kit.site().benches().size()) {
                bench(tap.player(), stools() + tap.number());
            }
        });
    }

    /**
     * The tea table's say in it.
     *
     * @param colours whose stool that is: {@code white}, {@code pink} or {@code blue}
     * @param stood   told of whoever got up from one
     */
    void tea(IntFunction<String> colours, Consumer<UUID> stood) {
        this.colours = colours;
        this.stood = stood;
    }

    // seats are counted through: the tea table's stools first, then the others

    private int stools() {
        return kit.site().stools().size();
    }

    private Seat seat(int n) {
        List<Seat> stools = kit.site().stools();
        return n < stools.size() ? stools.get(n) : kit.site().benches().get(n - stools.size());
    }

    private static String name(int n) {
        return "seat." + n;
    }

    /** The middle of a cushion's floor, looking as whoever sits there looks: at the table, or away from the wall. */
    private Spot slab(int n) {
        Seat s = seat(n);
        Spot at = new Spot(s.at().x() + 0.5, s.at().y() + SLAB, s.at().z() + 0.5, s.yaw(), 0);
        return n < stools() ? at.facing(kit.site().spot("table")) : at;
    }

    // ---- sitting -------------------------------------------------------------------------------------------------------------

    /** Whether they sit on one of the castle's seats. */
    boolean sits(UUID player) {
        return sitting.containsKey(player);
    }

    /** The stool at the tea table they sit on, or -1. */
    int stool(UUID player) {
        Sitter s = sitting.get(player);
        return s == null || s.seat >= stools() ? -1 : s.seat;
    }

    /** Who sits there, or {@code null}. */
    UUID on(int seat) {
        for (Map.Entry<UUID, Sitter> e : sitting.entrySet()) {
            if (e.getValue().seat == seat) {
                return e.getKey();
            }
        }
        return null;
    }

    /** They sit down there, wherever they sat before. @return whether they do: not on somebody's lap */
    boolean sit(Player p, int seat) {
        UUID id = p.getUniqueId();
        UUID there = on(seat);
        if (there != null) {
            hop(seat);
            return there.equals(id);
        }
        if (sitting.remove(id) != null) {
            kit.stage().rise(id, null);
        }
        Spot at = slab(seat).plus(0, THICK, 0);
        if (!kit.stage().sit(p, at)) {
            hop(seat);
            return false;
        }
        sitting.put(id, new Sitter(seat));
        kit.stage().sound(at, "block.wool.place", 0.8, 0.9);
        return true;
    }

    private void bench(Player p, int seat) {
        if (sit(p, seat)) {
            cushion(seat);
        } else {
            kit.stage().sound(slab(seat), "block.note_block.chime", 0.5, 1.4);
        }
    }

    /** The cushion hops: it is taken, or it is one to sit on. */
    void hop(int seat) {
        set.props().hop(name(seat));
        kit.stage().sound(slab(seat), "block.wool.hit", 0.7, 1.4);
    }

    /** They get up, if they sit. @return where they stand now, or {@code null} when they didn't sit */
    Spot up(UUID player) {
        Sitter s = sitting.remove(player);
        if (s == null) {
            return null;
        }
        Spot to = beside(s.seat);
        kit.stage().rise(player, to);
        if (s.seat < stools()) {
            stood.accept(player);
        }
        return to;
    }

    /**
     * Clear floor beside a seat, looking as they sat: behind a stool, before a bench, else on one of its sides. Only where
     * one can walk to, so never a table, a wall or a flower stand.
     */
    Spot beside(int seat) {
        CastleSite site = kit.site();
        Seat s = seat(seat);
        Spot at = new Spot(s.at().x() + 0.5, s.at().y(), s.at().z() + 0.5, s.yaw(), 0);
        int first = seat < stools() ? -1 : 1;
        for (double[] d : new double[][]{{first, 0}, {0, 1}, {0, -1}, {-first, 0}}) {
            Spot to = at.ahead(d[0], d[1]);
            Cell c = new Cell((int) Math.floor(to.x()), s.at().y(), (int) Math.floor(to.z()));
            for (double y : site.floors(c)) {
                if (Math.abs(y - s.at().y()) < 0.1) {
                    return new Spot(c.x() + 0.5, y, c.z() + 0.5, slab(seat).yaw(), 0);
                }
            }
        }
        return at.plus(0, SLAB, 0); // on the slab itself: a hop from anywhere
    }

    // ---- every tick, every second ------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        for (Player p : kit.visitors()) {
            Sitter s = sitting.get(p.getUniqueId());
            if (s == null) {
                continue;
            }
            if (!kit.stage().sits(p.getUniqueId())) { // a crouch: they are off it already
                up(p.getUniqueId());
                continue;
            }
            boolean key = kit.stage().moves(p);
            s.armed |= !key || ++s.ticks >= ARMED;
            s.held = s.armed && key ? s.held + 1 : 0;
            if (s.held >= HELD) {
                up(p.getUniqueId());
            }
        }
    }

    @Override
    public void second() {
        for (int n = 0; n < stools() + kit.site().benches().size(); n++) {
            cushion(n);
        }
    }

    /** The cushion there, as it is now; none, when nobody is near. */
    void cushion(int n) {
        Spot at = slab(n).turned(0);
        if (!near(at)) {
            set.props().take(name(n));
            return;
        }
        String colour = n < stools() ? colours.apply(n) : "white";
        String key = n < stools() ? CastleSite.SEAT + n : CastleSite.BENCH + (n - stools());
        if (kit.stage().cushions()) {
            set.props().touch(name(n), at, new Cushion(DYES.get(colour)), key);
        } else {
            set.props().put(name(n), Prop.art("castle_cushion_" + colour, at));
            set.props().tap(name(n), at, 1, THICK, key);
        }
    }

    private boolean near(Spot at) {
        for (Player p : kit.visitors()) {
            Spot them = kit.stage().where(p);
            if (them != null && them.from(at) <= FAR && Math.abs(them.y() - at.y()) <= STOREY) {
                return true;
            }
        }
        return false;
    }

    // ---- coming and going -----------------------------------------------------------------------------------------------------------

    @Override
    public void left(UUID player) {
        if (sitting.remove(player) != null) {
            kit.stage().rise(player, null);
        }
    }

    @Override
    public void stop() {
        for (UUID id : List.copyOf(sitting.keySet())) {
            Spot to = beside(sitting.remove(id).seat);
            kit.stage().rise(id, to);
        }
    }
}
