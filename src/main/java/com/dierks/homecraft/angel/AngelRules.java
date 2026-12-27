package com.dierks.homecraft.angel;

import com.dierks.homecraft.pack.AngelArt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The rules of the snow angels: when a tap means "lie down", where an angel fits, when two make a heart, and how long one
 * stays. Pure: numbers in, answers out.
 */
public final class AngelRules {

    private AngelRules() {
    }

    // ---- the taps ----------------------------------------------------------------------------------------------------

    /** What a tap on snow comes to. */
    public enum Tap {
        /** Nothing at all (the same press going on). */
        NOTHING,
        /** A little puff and a crunch: it asks for the second tap. */
        PUFF,
        /** Down into the snow. */
        FLOP
    }

    /** A held button taps every 200 ms: this soon after the last one it is still the same press. */
    static final long HELD_MS = 300;
    /** Once a press has had its answer the button counts as let go only after this long: a held one may stutter. */
    static final long LET_GO_MS = 450;
    /** The second tap counts from this long after the first (a quick single click never makes two) ... */
    static final long SECOND_MS = 260;
    /** ... and up to this long after the last. */
    static final long AGAIN_MS = 1_500;

    /**
     * One player's taps. Two of them, or holding the button for a moment, lie down; a single click does nothing but puff, so
     * nobody who builds in the snow lies down by mistake. Where one tap is enough, a press that began as something else (a
     * spell that made the very snow under it) isn't one.
     */
    static final class Taps {
        private long first;
        private long last;
        /** This press has had its answer: nothing more until the button was let go. */
        private boolean spent;

        Tap tap(long now, boolean oneIsEnough) {
            boolean held = now - last <= (spent ? LET_GO_MS : HELD_MS);
            boolean over = now - last > AGAIN_MS;
            last = now;
            if (spent) {
                if (held) {
                    return Tap.NOTHING;
                }
                spent = false;
                over = true;
            }
            if (oneIsEnough) {
                spent = true;
                return Tap.FLOP;
            }
            if (over) {
                first = now;
                return Tap.PUFF;
            }
            if (now - first < SECOND_MS) {
                return Tap.NOTHING;
            }
            spent = true;
            return Tap.FLOP;
        }

        /** A click that was something else's: the rest of this press isn't ours. */
        void other(long now) {
            last = now;
            spent = true;
        }
    }

    /** So long after building or digging a tap with empty hands is only a click (ms). */
    static final long BUILDING_MS = 5_000;

    /** Why somebody can't lie down now. */
    public enum No {
        OFF("Snow angels are switched off here."),
        MAY_NOT("You can't make snow angels here."),
        BUSY(""),
        GAME("Not in a game."),
        DEAD(""),
        SNEAKING("Stand up first."),
        AIR("Stand on the ground first."),
        WET("Get out of the water first."),
        RIDING("Get down first."),
        MONSTER("Not with a monster near!"),
        HANDS(""),
        BUILDING(""),
        NO_SNOW("There is no smooth snow here."),
        NO_ROOM("There is no room over the snow here.");

        private final String words;

        No(String words) {
            this.words = words;
        }

        /** What the command says; empty: nothing. */
        public String words() {
            return words;
        }
    }

    /** Somebody as they are when they tap. */
    public record Now(boolean alive, boolean game, boolean sneaking, boolean onGround, boolean wet, boolean riding,
                      boolean flying, boolean asleep, boolean window, boolean monster, boolean handsEmpty, boolean building) {
        /** Just standing there. */
        static final Now STANDING = new Now(true, false, false, true, false, false, false, false, false, false, true, false);
    }

    /**
     * Why they can't, or null when they can.
     *
     * @param asked   by the command: it needs no empty hands and minds no building
     */
    public static No refusal(Now n, boolean asked) {
        if (!n.alive()) {
            return No.DEAD;
        }
        if (n.game()) {
            return No.GAME;
        }
        if (n.window() || n.asleep()) {
            return No.BUSY;
        }
        if (n.riding()) {
            return No.RIDING;
        }
        if (n.wet()) {
            return No.WET;
        }
        if (n.flying() || !n.onGround()) {
            return No.AIR;
        }
        if (n.sneaking()) {
            return No.SNEAKING;
        }
        if (n.monster()) {
            return No.MONSTER;
        }
        if (!asked && !n.handsEmpty()) {
            return No.HANDS;
        }
        return !asked && n.building() ? No.BUILDING : null;
    }

    // ---- the place ---------------------------------------------------------------------------------------------------

    /**
     * Where an angel lies.
     *
     * @param x    its middle
     * @param y    the snow's top there
     * @param yaw  the way its head points
     * @param size how big whoever made it was (1: the usual)
     */
    public record Spot(double x, double y, double z, float yaw, double size) {

        /** The way the head points, along x and z. */
        double aheadX() {
            return -Math.sin(Math.toRadians(yaw));
        }

        double aheadZ() {
            return Math.cos(Math.toRadians(yaw));
        }

        /** A place on it: {@code right} and {@code up} (to the head) from its middle, in blocks at the usual size. */
        double[] at(double right, double up) {
            double fx = aheadX();
            double fz = aheadZ();
            return new double[]{x + (fx * up - fz * right) * size, z + (fz * up + fx * right) * size};
        }

        Spot moved(double right, double up) {
            double[] p = at(right, up);
            return new Spot(p[0], y, p[1], yaw, size);
        }

        Spot on(double top) {
            return new Spot(x, top, z, yaw, size);
        }

        double far(Spot o) {
            return Math.hypot(x - o.x, z - o.z);
        }

        /** How far outside the angel a place is (blocks; below 0: on it). */
        double outside(double px, double pz) {
            double dx = px - x;
            double dz = pz - z;
            return size * AngelArt.outside((dz * aheadX() - dx * aheadZ()) / size,
                    (dx * aheadX() + dz * aheadZ()) / size + HEELS, AngelArt.STAGES, true);
        }
    }

    /** From its middle down to the heels of whoever made it, at the usual size (blocks). */
    public static final double HEELS = 1.005;
    /** So far before them their heels go: they lie down beside where they stand. */
    public static final double BEFORE = 0.45;
    /** Whoever stands this near to an angel has a foot on it (blocks, at the usual size). */
    static final double FEET = 0.22;

    /** The snow, as the rules ask about it. */
    public interface Snow {
        /** The top of the snow at a place, near the height that is looked at; NaN where there is none. */
        double top(double x, double z);

        /** Whether nothing stands on it there. */
        boolean clear(double x, double z, double top);
    }

    /** Where there must be snow under an angel: {right, up}; the first two always, of the others a few may miss. */
    static final double[][] UNDER = {{0, 0}, {0, 0.62}, {0, -0.5}, {0, -0.95}, {0.9, 0.26}, {-0.9, 0.26}, {0.75, 0.65},
            {-0.75, 0.65}, {0.6, -0.3}, {-0.6, -0.3}, {0.45, -0.85}, {-0.45, -0.85}};
    static final int MUST = 2;
    static final int MAY_MISS = 2;
    /** It lies well over snow that is one layer lower in a place (blocks). */
    static final double UNEVEN = 0.13;

    /** The height an angel would lie at here, or NaN: too little snow, too uneven, or something stands in it. */
    public static double lies(Spot s, Snow snow) {
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        int missed = 0;
        double[][] on = new double[UNDER.length][];
        for (int i = 0; i < UNDER.length; i++) {
            on[i] = s.at(UNDER[i][0], UNDER[i][1]);
            double top = snow.top(on[i][0], on[i][1]);
            if (Double.isNaN(top)) {
                if (i < MUST || ++missed > MAY_MISS) {
                    return Double.NaN;
                }
                continue;
            }
            low = Math.min(low, top);
            high = Math.max(high, top);
        }
        if (high - low > UNEVEN) {
            return Double.NaN;
        }
        for (double[] p : on) {
            if (!snow.clear(p[0], p[1], high)) {
                return Double.NaN;
            }
        }
        return high;
    }

    /** Whether an angel's snow is gone from under it: at its heart or its head, or a third of it all; or it lies buried. */
    public static boolean gone(Spot s, Snow snow) {
        int missed = 0;
        for (int i = 0; i < UNDER.length; i++) {
            double[] p = s.at(UNDER[i][0], UNDER[i][1]);
            double top = snow.top(p[0], p[1]);
            boolean lost = Double.isNaN(top) || Math.abs(top - s.y()) > UNEVEN + 0.01;
            if (!lost && top > s.y() + 0.02) {
                return true; // more snow on top
            }
            if (lost && (i < MUST || ++missed * 3 > UNDER.length + MAY_MISS)) {
                return true;
            }
        }
        return false;
    }

    /** How the ways to lie are tried: turned by this much ... */
    private static final float[] TURNS = {0, 30, -30, 60, -60, 90, -90, 135, -135, 180};
    /** ... and moved by this much, to the right and ahead. */
    private static final double[][] SHIFTS = {{0, 0}, {0, 0.6}, {0.6, 0}, {-0.6, 0}, {0, -0.6}};

    /**
     * Every place to try, the best first: right before them the way they look; where they tapped; then turned and moved
     * a little.
     *
     * @param tapped where on the snow they tapped (x, z), or null
     */
    static List<Spot> ways(double x, double y, double z, float yaw, double size, double[] tapped) {
        List<Spot> out = new ArrayList<>();
        for (double[] m : SHIFTS) {
            for (float t : TURNS) {
                Spot here = new Spot(x, y, z, yaw + t, size);
                out.add(here.moved(m[0], BEFORE + HEELS + m[1]));
                if (tapped != null) {
                    out.add(new Spot(tapped[0], y, tapped[1], yaw + t, size).moved(m[0], m[1]));
                }
            }
        }
        return out;
    }

    /** Two angels' wings touch when their middles are this far apart, at the usual size. */
    static final double WINGS = 2.0;
    /** Side by side, as two friends lie: this far apart. */
    static final double BESIDE = 2.35;
    /** Somebody's angel this near (blocks, and more for giants) is lain down beside. */
    static final double NEAR = 3.5;

    /** Whether two would lie on each other. */
    static boolean overlap(Spot a, Spot b) {
        return Math.abs(a.y() - b.y()) < 1 && a.far(b) < WINGS * 0.85 * (a.size() + b.size()) / 2;
    }

    /** Moved up or down along a friend's angel by this much there is still a heart. */
    private static final double[] ALONG = {0, 0.4, -0.4, 0.75, -0.75};

    /**
     * Side by side with {@code b}, the best first: on the side nearer to {@code a}, on the other, and a little further up or
     * down; none when it is too far away.
     */
    static List<Spot> beside(Spot a, Spot b) {
        double mean = (a.size() + b.size()) / 2;
        if (a.far(b) > NEAR * Math.max(1, mean) || Math.abs(a.y() - b.y()) > 0.6) {
            return List.of();
        }
        Spot one = new Spot(b.x(), b.y(), b.z(), b.yaw(), 1);
        double[] left = one.at(-BESIDE * mean, 0);
        double[] right = one.at(BESIDE * mean, 0);
        int near = Math.hypot(left[0] - a.x(), left[1] - a.z()) <= Math.hypot(right[0] - a.x(), right[1] - a.z()) ? -1 : 1;
        List<Spot> out = new ArrayList<>();
        for (int side : new int[]{near, -near}) {
            for (double up : ALONG) {
                double[] p = one.at(side * BESIDE * mean, up * mean);
                out.add(new Spot(p[0], b.y(), p[1], b.yaw(), a.size()));
            }
        }
        return out;
    }

    /**
     * Where they lie down: beside a friend's angel if one is near, so that a heart comes; else the first way that fits
     * and lies on nobody else's. A place that leaves them standing beside their angel comes before one that has them on it.
     * Null: nowhere.
     *
     * @param ways    {@link #ways}
     * @param friends the angels of others near here
     * @param room    whether there is room over a place
     * @param x       where they stand, and {@code z}
     */
    static Spot find(List<Spot> ways, List<Spot> friends, Snow snow, Predicate<Spot> room, double x, double z) {
        if (ways.isEmpty()) {
            return null;
        }
        List<Spot> near = new ArrayList<>(friends);
        near.sort(Comparator.comparingDouble(ways.getFirst()::far));
        for (Spot f : near) {
            Spot fit = best(beside(ways.getFirst(), f), friends, snow, room, x, z);
            if (fit != null) {
                return fit;
            }
        }
        return best(ways, friends, snow, room, x, z);
    }

    /** Whether whoever stands there would have a foot on it. */
    static boolean under(Spot s, double x, double z) {
        return s.outside(x, z) < FEET * s.size();
    }

    /** The first that fits and isn't under their feet; if all are, the one that is least. */
    private static Spot best(List<Spot> ways, List<Spot> friends, Snow snow, Predicate<Spot> room, double x, double z) {
        List<Spot> under = new ArrayList<>();
        for (Spot s : ways) {
            if (under(s, x, z)) {
                under.add(s);
                continue;
            }
            Spot fit = fits(s, friends, snow, room);
            if (fit != null) {
                return fit;
            }
        }
        under.sort(Comparator.comparingDouble(s -> -s.outside(x, z)));
        for (Spot s : under) {
            Spot fit = fits(s, friends, snow, room);
            if (fit != null) {
                return fit;
            }
        }
        return null;
    }

    private static Spot fits(Spot s, List<Spot> friends, Snow snow, Predicate<Spot> room) {
        for (Spot f : friends) {
            if (overlap(s, f)) {
                return null;
            }
        }
        double top = lies(s, snow);
        if (Double.isNaN(top)) {
            return null;
        }
        Spot on = s.on(top);
        return room.test(on) ? on : null;
    }

    // ---- the heart ---------------------------------------------------------------------------------------------------

    /** How far up from the middle the heart is, towards the heads: between the wings' tips. */
    static final double HEART_UP = 0.98;

    /** So far from its middle a heart reaches, at the usual size. */
    private static final double HEART = 0.4;

    /** The heart between two angels of two makers side by side, or null: where the wings meet, and on neither. */
    public static Spot heart(Angel a, Angel b) {
        if (a.owner().equals(b.owner()) || !a.world().equals(b.world())) {
            return null;
        }
        Spot p = a.spot();
        Spot q = b.spot();
        double mean = (p.size() + q.size()) / 2;
        double turned = Math.abs(((q.yaw() - p.yaw()) % 360 + 540) % 360 - 180);
        double dx = q.x() - p.x();
        double dz = q.z() - p.z();
        double along = Math.abs(dx * p.aheadX() + dz * p.aheadZ());
        double aside = Math.abs(dz * p.aheadX() - dx * p.aheadZ());
        if (turned > 50 || along > 0.8 * mean || aside < 1.5 * mean || aside > 3.2 * mean || Math.abs(p.y() - q.y()) > 0.6) {
            return null;
        }
        double way = p.yaw() + (((q.yaw() - p.yaw()) % 360 + 540) % 360 - 180) / 2;
        double k = p.size() / (p.size() + q.size()); // the bigger one's wing reaches further
        Spot mid = new Spot(p.x() + dx * k, Math.max(p.y(), q.y()), p.z() + dz * k, (float) way, mean);
        for (double up = HEART_UP; up < 2; up += 0.05) {
            Spot at = mid.moved(0, up);
            if (off(at, p) && off(at, q)) {
                return at;
            }
        }
        return mid.moved(0, HEART_UP);
    }

    /** Whether a heart here is off that angel. */
    private static boolean off(Spot heart, Spot angel) {
        for (int a = 0; a < 360; a += 20) {
            double[] p = heart.at(HEART * Math.cos(Math.toRadians(a)), HEART * Math.sin(Math.toRadians(a)));
            if (angel.outside(p[0], p[1]) < 0.02) {
                return false;
            }
        }
        return true;
    }

    // ---- how long and how many ---------------------------------------------------------------------------------------

    static final long DAY_MS = 86_400_000L;
    /** Snow falls on it for this long, and it is faint; for this long, and it is gone (seconds). */
    static final int FAINT_S = 15 * 60;
    static final int SNOWED_OVER_S = 45 * 60;

    /** Whether an angel's time is over. */
    static boolean over(Angel a, long now, int days) {
        return a.snowed() >= SNOWED_OVER_S || now - a.made() > days * DAY_MS;
    }

    static boolean faint(Angel a) {
        return a.snowed() >= FAINT_S;
    }

    /**
     * Which angels go when {@code fresh} is made: the ones it lies on that are its maker's own, then the oldest of its maker
     * over {@code perPlayer} and of its chunk over {@code perChunk}.
     */
    static List<Angel> making(List<Angel> all, Angel fresh, int perPlayer, int perChunk) {
        List<Angel> out = new ArrayList<>();
        List<Angel> left = new ArrayList<>();
        for (Angel a : all) {
            if (a.world().equals(fresh.world()) && a.owner().equals(fresh.owner()) && overlap(a.spot(), fresh.spot())) {
                out.add(a);
            } else {
                left.add(a);
            }
        }
        left.sort(Comparator.comparingLong(Angel::made));
        UUID owner = fresh.owner();
        trim(left, out, a -> a.owner().equals(owner), perPlayer);
        trim(left, out, a -> a.world().equals(fresh.world()) && a.chunkX() == fresh.chunkX() && a.chunkZ() == fresh.chunkZ(),
                perChunk);
        return out;
    }

    private static void trim(List<Angel> left, List<Angel> out, Predicate<Angel> which, int most) {
        long n = left.stream().filter(which).count() + 1;
        for (var it = left.iterator(); it.hasNext() && n > most; ) {
            Angel a = it.next();
            if (which.test(a)) {
                out.add(a);
                it.remove();
                n--;
            }
        }
    }
}
