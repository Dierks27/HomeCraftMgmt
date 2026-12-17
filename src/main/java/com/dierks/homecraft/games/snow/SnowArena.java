package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;

import java.util.ArrayList;
import java.util.List;

/**
 * The snowy square the Snowball Fight is played on (0.62.0), as numbers: its middle ({@code x, y, z}: the floor the
 * players stand on) and how far it reaches each way ({@code r}). Pure: the game draws it with display entities only,
 * never a block, so nothing of anyone's build is ever touched, and it is all taken away again.
 *
 * <pre>
 *            north (-z)
 *     pile .  [=wall=]  . pile
 *    [fort]             [fort]      red's side is west (-x), green's east (+x)
 *      .      pile  pile     .
 *    [fort]             [fort]
 *     pile .  [=wall=]  . pile
 *            south (+z)
 * </pre>
 *
 * Forts are low walls to crouch behind: a snowball that reaches one stops there in a puff of snow
 * ({@link Box#crossedAt}). Players walk through them (they are pictures, not blocks): a child is never stuck.
 */
public record SnowArena(String world, double x, double y, double z, int r) {

    /** A box in the world, and where a line between two points first crosses it. */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        public double sizeX() {
            return maxX - minX;
        }

        public double sizeY() {
            return maxY - minY;
        }

        public double sizeZ() {
            return maxZ - minZ;
        }

        /** This box grown by {@code d} every way. */
        public Box grow(double d) {
            return new Box(minX - d, minY - d, minZ - d, maxX + d, maxY + d, maxZ + d);
        }

        public boolean contains(double px, double py, double pz) {
            return px >= minX && px <= maxX && py >= minY && py <= maxY && pz >= minZ && pz <= maxZ;
        }

        /**
         * How far along the line from {@code (ax, ay, az)} to {@code (bx, by, bz)} it first meets this box, 0 to 1; or
         * -1 when it never does (the slab test).
         */
        public double crossedAt(double ax, double ay, double az, double bx, double by, double bz) {
            double t0 = 0;
            double t1 = 1;
            double[] a = {ax, ay, az};
            double[] d = {bx - ax, by - ay, bz - az};
            double[] lo = {minX, minY, minZ};
            double[] hi = {maxX, maxY, maxZ};
            for (int i = 0; i < 3; i++) {
                if (Math.abs(d[i]) < 1e-12) {
                    if (a[i] < lo[i] || a[i] > hi[i]) {
                        return -1;
                    }
                    continue;
                }
                double u = (lo[i] - a[i]) / d[i];
                double v = (hi[i] - a[i]) / d[i];
                if (u > v) {
                    double s = u;
                    u = v;
                    v = s;
                }
                t0 = Math.max(t0, u);
                t1 = Math.min(t1, v);
                if (t0 > t1) {
                    return -1;
                }
            }
            return t0;
        }
    }

    /** What a piece is: a fort to hide behind, or a snow pile. */
    public enum Kind { FORT, PILE }

    /** One piece of the arena. */
    public record Piece(Kind kind, Box box) {
    }

    /** A spot to stand on, facing {@code yaw}. */
    public record Spot(double x, double y, double z, float yaw) {
    }

    /** How high a fort is (a child crouching behind one is hidden), and how thick. */
    public static final double FORT_HIGH = 1.3;
    public static final double FORT_THICK = 0.8;
    public static final double FORT_LONG = 3.2;
    /** A player this far out of the square is put back in. */
    public static final double KEEP_OUT = 1.5;
    /** A snowball this far out of the square is gone. */
    public static final double SHOT_OUT = 6.0;

    /** Every fort and pile, in the order they are drawn. */
    public List<Piece> pieces() {
        List<Piece> out = new ArrayList<>();
        double fx = Math.round(r * 0.55);
        double fz = Math.max(2.5, Math.round(r * 0.4));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                out.add(new Piece(Kind.FORT, wall(x + sx * fx, z + sz * fz, false)));
            }
        }
        double mz = Math.round(r * 0.72);
        out.add(new Piece(Kind.FORT, wall(x, z - mz, true)));
        out.add(new Piece(Kind.FORT, wall(x, z + mz, true)));
        double px = Math.max(2, Math.round(r * 0.25));
        double cx = Math.round(r * 0.8);
        double cz = Math.round(r * 0.8);
        out.add(new Piece(Kind.PILE, pile(x - px, z)));
        out.add(new Piece(Kind.PILE, pile(x + px, z)));
        out.add(new Piece(Kind.PILE, pile(x - cx, z - cz)));
        out.add(new Piece(Kind.PILE, pile(x + cx, z + cz)));
        out.add(new Piece(Kind.PILE, pile(x + cx, z - cz)));
        out.add(new Piece(Kind.PILE, pile(x - cx, z + cz)));
        return out;
    }

    /** The forts alone (what stops a snowball). */
    public List<Box> forts() {
        List<Box> out = new ArrayList<>();
        for (Piece p : pieces()) {
            out.add(p.box());
        }
        return out;
    }

    /** A wall centred on {@code (cx, cz)}: along z, or ({@code alongX}) along x. */
    private Box wall(double cx, double cz, boolean alongX) {
        double hx = (alongX ? FORT_LONG : FORT_THICK) / 2;
        double hz = (alongX ? FORT_THICK : FORT_LONG) / 2;
        return new Box(cx - hx, y, cz - hz, cx + hx, y + FORT_HIGH, cz + hz);
    }

    /** A snow pile centred on {@code (cx, cz)}: low and round-ish. */
    private Box pile(double cx, double cz) {
        return new Box(cx - 0.7, y, cz - 0.7, cx + 0.7, y + 0.7, cz + 0.7);
    }

    /** Whether {@code (px, pz)} is on the square, or within {@code margin} of it. */
    public boolean inside(double px, double pz, double margin) {
        return Math.abs(px - x) <= r + 0.5 + margin && Math.abs(pz - z) <= r + 0.5 + margin;
    }

    /** Whether someone at {@code (px, py, pz)} has wandered off and should be put back. */
    public boolean strayed(double px, double py, double pz) {
        return !inside(px, pz, KEEP_OUT) || py < y - 3 || py > y + 6;
    }

    /** Whether a snowball at {@code (px, py, pz)} has flown off the arena. */
    public boolean shotGone(double px, double py, double pz) {
        return !inside(px, pz, SHOT_OUT) || py < y - 4 || py > y + 30;
    }

    /**
     * Where a round's {@code n}-th of {@code count} players on {@code team} starts (or, everyone for themselves,
     * {@code team == null}, the {@code n}-th of {@code count} round the edge), facing the middle.
     */
    public Spot start(Mode mode, Team team, int n, int count) {
        double edge = r - 1.5;
        if (mode == Mode.TEAMS && team != null) {
            double side = team == Team.RED ? -1 : 1;
            double spread = count <= 1 ? 0 : (n / (double) (count - 1) - 0.5) * Math.min(r, 2.0 * count);
            return new Spot(x + side * edge, y, z + spread, team == Team.RED ? -90f : 90f);
        }
        double a = 2 * Math.PI * n / Math.max(1, count) + Math.PI; // the first on the west edge
        double sx = x + Math.cos(a) * edge;
        double sz = z + Math.sin(a) * edge;
        return new Spot(sx, y, sz, yawTo(sx, sz, x, z));
    }

    /**
     * The places a helper hides: just behind each fort, on the side away from where the throwing comes from (its own
     * side's in red against green; both sides of every fort for everyone for themselves). Never inside a fort.
     */
    public List<Spot> covers(Team team) {
        List<Spot> out = new ArrayList<>();
        for (Piece p : pieces()) {
            if (p.kind() != Kind.FORT) {
                continue;
            }
            Box b = p.box();
            double cx = (b.minX() + b.maxX()) / 2;
            double cz = (b.minZ() + b.maxZ()) / 2;
            boolean alongZ = b.sizeZ() > b.sizeX();
            if (alongZ) {
                // a side fort: cover on the west for red, the east for green
                if (team == null || team == Team.RED) {
                    if (team == null || cx <= x) {
                        out.add(new Spot(b.minX() - 0.9, y, cz, -90f));
                    }
                }
                if (team == null || team == Team.GREEN) {
                    if (team == null || cx >= x) {
                        out.add(new Spot(b.maxX() + 0.9, y, cz, 90f));
                    }
                }
            } else {
                // a middle wall: either side's, crouched at its west or east end, facing the other side
                if (team == null || team == Team.RED) {
                    out.add(new Spot(b.minX() - 0.6, y, cz + (cz < z ? -1.0 : 1.0), -90f));
                }
                if (team == null || team == Team.GREEN) {
                    out.add(new Spot(b.maxX() + 0.6, y, cz + (cz < z ? -1.0 : 1.0), 90f));
                }
            }
        }
        return out;
    }

    /** Where the start snowman stands: just off the square's edge, on the side nearest {@code (ax, az)}. */
    public Spot snowman(double ax, double az) {
        double dx = ax - x;
        double dz = az - z;
        double off = r + 2.0;
        double sx;
        double sz;
        if (Math.abs(dx) >= Math.abs(dz)) {
            sx = x + Math.signum(dx == 0 ? 1 : dx) * off;
            sz = z;
        } else {
            sx = x;
            sz = z + Math.signum(dz) * off;
        }
        return new Spot(sx, y, sz, yawTo(sx, sz, ax, az));
    }

    /** The yaw that faces from {@code (fx, fz)} to {@code (tx, tz)} (Minecraft's: 0 south, 90 west). */
    public static float yawTo(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - fx), tz - fz));
    }

    /** Text kept in the store: {@code world,x,y,z,r}. */
    public String text() {
        return world + "," + x + "," + y + "," + z + "," + r;
    }

    /** A spot as kept ({@code world,x,y,z} and maybe more), or {@code null}. */
    public static double[] spot(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] p = text.split(",");
        if (p.length < 4) {
            return null;
        }
        try {
            return new double[] {Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim()),
                    Double.parseDouble(p[3].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** The world of a kept spot, or {@code null}. */
    public static String spotWorld(String text) {
        if (text == null || text.isBlank() || text.indexOf(',') <= 0) {
            return null;
        }
        return text.substring(0, text.indexOf(',')).trim();
    }
}
