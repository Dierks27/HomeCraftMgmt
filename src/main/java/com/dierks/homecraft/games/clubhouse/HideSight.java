package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What can be seen from where in the generated Clubhouse (0.68.0; pure): straight lines through the plan's own blocks,
 * for Hide and Seek's hiding spots (how well hidden a place is) and its Normal and Hard helpers (which places a looker
 * has looked into, and whether a hider can sneak away unseen).
 *
 * <p>A block is in the way when a body would bump into it ({@link WalkGrid#free} says not: air, a light, a banner, an
 * open trapdoor) and it is no carpet; every such block counts as a whole one, glass too, as the live game's own ray does
 * (nobody is found through a window). So this never sees more than the live ray does: a place it calls seen is one a
 * looker standing there really sees, and a line it calls hidden may still be seen past a slab's edge by the live ray,
 * which is the one that finds anybody.
 *
 * <p>A table top over a hollow ({@link MouseHoles#TABLE_TOP}) is a lid: one looks in under it from the side, never down
 * through it.
 *
 * <p>In the Mini World a body is small ({@link PartyRoom#MINI}): its eyes are low and so is its middle, so a hedge one
 * block high hides it.
 */
public final class HideSight {

    /** A body's eyes over its feet, and a crouched hider's middle and top (blocks, full size). */
    static final double EYE = 1.62;
    static final double MIDDLE = 0.75;
    static final double TOP = 1.35;
    /** Shoes under a curtain that doesn't reach the floor (looked for where there are curtains). */
    static final double SHOES = 0.15;
    /** How far apart two points may be and still be "seen" (blocks): further is never looked at. */
    static final double FAR = 48.0;

    private static final Map<String, HideSight> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(4, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, HideSight> eldest) {
                    return size() > 8;
                }
            });

    private final Set<Long> solid;
    /** The table tops, each in the top of its block. */
    private final Set<Long> lids;
    /** How high in its block a lid begins. */
    static final double LID = 13 / 16.0;
    private final Box mini;
    /** Plan 20: what the hiding places' curtains and doors hide. */
    private final HideCovers covers;

    HideSight(Set<Long> solid, Box mini) {
        this(solid, Set.of(), mini, HideCovers.NONE);
    }

    private HideSight(Set<Long> solid, Set<Long> lids, Box mini, HideCovers covers) {
        this.solid = solid;
        this.lids = lids;
        this.mini = mini;
        this.covers = covers;
    }

    /** The sight of any place: {@code solid} are the blocks nobody looks through (by {@link #at}). Nobody is small there. */
    public static HideSight open(Set<Long> solid) {
        return new HideSight(Set.copyOf(solid), null);
    }

    /** A block's place in {@link #open}'s set. */
    public static long at(int x, int y, int z) {
        return RegularSpots.key(x, y, z);
    }

    /** {@link #sees} for feet at (x0, y0, z0) and a crouched body with its feet at (x1, y1, z1). */
    public boolean sees(double x0, double y0, double z0, double x1, double y1, double z1) {
        return sees(new WalkGrid.Point(x0, y0, z0), new WalkGrid.Point(x1, y1, z1));
    }

    /** The same blocks with these covers over them. */
    HideSight with(HideCovers over) {
        return over == null || over == covers ? this : new HideSight(solid, lids, mini, over);
    }

    HideCovers covers() {
        return covers;
    }

    /** The sight of {@code plan} (built once per plan), bodies small inside {@code mini} ({@code null}: nowhere). */
    static HideSight of(Plan plan, Box mini) {
        String key = plan.hash() + "@" + plan.half() + "-" + mini;
        HideSight s = CACHE.get(key);
        if (s == null) {
            s = of(RegularSpots.blocks(plan), mini);
            CACHE.put(key, s);
        }
        return s;
    }

    /** The sight of {@code blocks} (by {@link RegularSpots#key}; missing: air). */
    static HideSight of(Map<Long, String> blocks, Box mini) {
        Set<Long> solid = new HashSet<>();
        Set<Long> lids = new HashSet<>();
        for (Map.Entry<Long, String> e : blocks.entrySet()) {
            if (MouseHoles.TABLE_TOP.equals(e.getValue())) {
                lids.add(e.getKey());
            } else if (inTheWay(e.getValue())) {
                solid.add(e.getKey());
            }
        }
        return new HideSight(solid, lids, mini, HideCovers.NONE);
    }

    /** Whether {@code block} stops a line of sight: anything a body bumps into, but a carpet. (A table top does from above.) */
    static boolean inTheWay(String block) {
        return block != null && !MouseHoles.TABLE_TOP.equals(block) && !WalkGrid.free(block) && !WalkGrid.carpet(block);
    }

    /** Whether a table top is the upper part of the block at (x, y, z). */
    boolean lid(int x, int y, int z) {
        return !lids.isEmpty() && lids.contains(RegularSpots.key(x, y, z));
    }

    /** Whether the block at (x, y, z) stops a line of sight. */
    boolean solid(int x, int y, int z) {
        return solid.contains(RegularSpots.key(x, y, z));
    }

    /**
     * How big a body with feet at {@code p} is: {@link PartyRoom#MINI} in the Mini World (or Mouse Town), and wherever
     * something is right over its feet's block or a table top is in it, for nobody else gets in there; else 1.
     */
    double scale(WalkGrid.Point p) {
        int x = (int) Math.floor(p.x());
        int y = (int) Math.floor(p.y() + 0.1);
        int z = (int) Math.floor(p.z());
        return mini != null && mini.contains(p.x(), p.y() + 0.1, p.z()) || solid(x, y + 1, z) || lid(x, y, z) ? PartyRoom.MINI : 1.0;
    }

    /** Whether the straight line between two points passes no block that is in the way. */
    boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > FAR) {
            return false;
        }
        int x = (int) Math.floor(x0);
        int y = (int) Math.floor(y0);
        int z = (int) Math.floor(z0);
        int ex = (int) Math.floor(x1);
        int ey = (int) Math.floor(y1);
        int ez = (int) Math.floor(z1);
        int sx = dx > 0 ? 1 : -1;
        int sy = dy > 0 ? 1 : -1;
        int sz = dz > 0 ? 1 : -1;
        double tx = dx == 0 ? Double.MAX_VALUE : ((dx > 0 ? x + 1 - x0 : x0 - x) / Math.abs(dx));
        double ty = dy == 0 ? Double.MAX_VALUE : ((dy > 0 ? y + 1 - y0 : y0 - y) / Math.abs(dy));
        double tz = dz == 0 ? Double.MAX_VALUE : ((dz > 0 ? z + 1 - z0 : z0 - z) / Math.abs(dz));
        double stepX = dx == 0 ? Double.MAX_VALUE : 1 / Math.abs(dx);
        double stepY = dy == 0 ? Double.MAX_VALUE : 1 / Math.abs(dy);
        double stepZ = dz == 0 ? Double.MAX_VALUE : 1 / Math.abs(dz);
        double in = 0;
        for (int n = 0; n < 200; n++) {
            if (solid(x, y, z)) {
                return false;
            }
            double leaves = Math.min(1, Math.min(tx, Math.min(ty, tz)));
            if (lid(x, y, z) && Math.max(y0 + in * dy, y0 + leaves * dy) - y > LID) {
                return false; // through the table's top, or against its edge
            }
            in = leaves;
            if (x == ex && y == ey && z == ez) {
                return true;
            }
            if (tx <= ty && tx <= tz) {
                if (tx > 1) {
                    return true;
                }
                x += sx;
                tx += stepX;
            } else if (ty <= tz) {
                if (ty > 1) {
                    return true;
                }
                y += sy;
                ty += stepY;
            } else {
                if (tz > 1) {
                    return true;
                }
                z += sz;
                tz += stepZ;
            }
        }
        return true;
    }

    /**
     * Whether eyes over feet at {@code from} see a crouched body with feet at {@code to}: a clear line to its middle or
     * to its top (either: a head over a counter is seen).
     */
    boolean sees(WalkGrid.Point from, WalkGrid.Point to) {
        double ey = from.y() + EYE * scale(from);
        double s = scale(to);
        return line(from, ey, to, MIDDLE * s) || line(from, ey, to, TOP * s) || covers.any() && line(from, ey, to, SHOES * s);
    }

    private boolean line(WalkGrid.Point from, double ey, WalkGrid.Point to, double up) {
        return clear(from.x(), ey, from.z(), to.x(), to.y() + up, to.z())
                && !covers.stops(from.x(), ey, from.z(), to.x(), to.y() + up, to.z());
    }

    /** Whether {@code to} is within {@code half} degrees of the way a body at {@code from} facing {@code yaw} looks. */
    static boolean inFront(WalkGrid.Point from, float yaw, WalkGrid.Point to, double half) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        if (dx * dx + dz * dz < 0.25) {
            return true; // on top of it
        }
        double rad = Math.toRadians(yaw);
        double lx = -Math.sin(rad); // Minecraft: yaw 0 looks south (+z), 90 west (-x)
        double lz = Math.cos(rad);
        double dot = (dx * lx + dz * lz) / Math.hypot(dx, dz);
        return dot >= Math.cos(Math.toRadians(half));
    }
}
