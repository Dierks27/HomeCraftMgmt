package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.List;

/**
 * Where a Dropper's shafts stand in a half (EVENTS-DROPPER-SPEC §B.1.2, §B.1.3): the fixed layout
 * every level shares, so the planner, the validator and the tests count the same blocks.
 *
 * <p>There are two layouts, and the half's width says which ({@link #wide}). In both, every ledge top
 * hangs {@link #LEDGE_BELOW_TOP} (8) under the half's top, the walls reach 4 above it, a level's water
 * is its drop below the ledge top, and a pool is 3 deep over a floor.
 *
 * <p><b>Narrow</b> (the first one: a half 64 wide and 16 deep, 64 tall for the Easy Dropper, 144 for the
 * Dropper and the Classic). Shafts stand side by side along x and share walls: 11 x 11 inside, 13 x 13
 * outside, so 5 levels take 61 of the 64 blocks (x 1-61), and along z they fill 1-13 of 0-15, a block
 * from the half's side at least. Ledge tops are at local 56 in a 64-tall half, 136 in a 144-tall one;
 * the water is at 24, 16 or 8 in the first, 104, 96, 88 and the Long Drop's 8 in the second.
 *
 * <p><b>Wide</b> (a half {@value #WIDE_FROM} wide or more). The half is a grid of cells {@link #CELL} (16)
 * apart, {@link #PER_ROW} (5) to a row along x, then the next row along z, as many rows as the levels
 * need. A shaft is 15 x 15 inside and shares its walls with the cells round it; Tube's is 9 x 9 and stands
 * in the middle of its cell, with walls of its own.
 *
 * <p><b>Which walls are white.</b> A wall toward another cell of the grid, used or empty, is white, so the
 * colours of the next shaft never show through and every shaft is seen against the same plain walls; a
 * wall on the outside of the grid is clear glass and lets the sky in ({@link #inner}).
 */
public final class DropperGeometry {

    /** A narrow half's shaft, inside, a side. */
    public static final int INSIDE = 11;
    /** From one narrow shaft's wall to the next (walls are shared). */
    public static final int PITCH = 12;
    /** The widest a shaft is inside, a side: a wide half's. */
    public static final int WIDE = 15;
    /** From one wide shaft's wall to the next (walls are shared). */
    public static final int CELL = 16;
    /** Shafts in a row along x: all of a narrow half's, one row of a wide one's. */
    public static final int PER_ROW = 5;
    /** A half this wide or more has the wide layout: five cells and their last wall fit. */
    public static final int WIDE_FROM = 82;
    /** The first shaft's outer wall, local x. */
    public static final int FIRST_X = 1;
    /** The first row's outer wall toward -z, local z. */
    public static final int WALL_Z = 1;
    /** Walls reach this far above the ledge top: a jump peaks at 1.25, so nobody climbs out. */
    public static final int WALL_ABOVE = 4;
    /**
     * Every ledge's top (where the feet stand) is this far under the half's top: the 4 wall rows and
     * 4 spare rows of air the no-roof check looks through. So a 64-tall half's ledges are at local
     * 56, as they always were, and a taller half's rise with it, every shaft of a half sharing one
     * height.
     */
    public static final int LEDGE_BELOW_TOP = WALL_ABOVE + 4;
    /** Clear air above the water: no plate this close to the splash. */
    public static final int CLEAR_AIR = 6;
    /** Water is this deep. */
    public static final int POOL_DEPTH = 3;
    /** A ledge is this many blocks a side. */
    public static final int LEDGE = 3;
    /** A ledge mark's radius (a hair more says which way its shaft is: {@link DropMarks#forward}). */
    public static final double LEDGE_RADIUS = 2.5;
    /** The fall height is this far under the lowest pool's floor. */
    public static final int FALL_BELOW_FLOOR = 4;
    /** The row above the ledge top the level's sign hangs in (eye height). */
    public static final int SIGN_ABOVE = 1;

    private DropperGeometry() {
    }

    /**
     * Shaft {@code index} of a half, in world blocks: the inside's min corner (x1, z1), the ledge top y,
     * and how many blocks a side it is inside.
     */
    public record Shaft(int index, int x1, int z1, int ledgeTop, int side) {

        public int x2() {
            return x1 + side - 1;
        }

        public int z2() {
            return z1 + side - 1;
        }

        /** The highest wall block. */
        public int wallTop() {
            return ledgeTop + WALL_ABOVE - 1;
        }

        /** The ledge's row of blocks. */
        public int ledgeRow() {
            return ledgeTop - 1;
        }

        /** Whether block (x, z) is inside. */
        public boolean inside(int x, int z) {
            return x >= x1 && x <= x2() && z >= z1 && z <= z2();
        }

        /** Its inside from row {@code y1} to row {@code y2}. */
        public Box insideRows(int y1, int y2) {
            return new Box(x1, y1, z1, x2(), y2, z2());
        }
    }

    /** The ledge top (world y) of every shaft of {@code half}: {@link #LEDGE_BELOW_TOP} under its top. */
    public static int ledgeTop(Box half) {
        return half.maxY() + 1 - LEDGE_BELOW_TOP;
    }

    /** Whether a half {@code sizeX} blocks wide has the wide layout. */
    public static boolean wide(int sizeX) {
        return sizeX >= WIDE_FROM;
    }

    /** Whether {@code half} has the wide layout. */
    public static boolean wide(Box half) {
        return wide(half.sizeX());
    }

    /** The shaft of level {@code index} (0-based) of {@code half}, as wide as a level of {@code tier} is there. */
    public static Shaft shaft(Box half, int index, DropRules.Level tier) {
        return shaft(half, index, wide(half) ? tier.side() : INSIDE);
    }

    /** The shaft of level {@code index} (0-based) of {@code half}, as wide as its layout's shafts are. */
    public static Shaft shaft(Box half, int index) {
        return shaft(half, index, wide(half) ? WIDE : INSIDE);
    }

    private static Shaft shaft(Box half, int index, int side) {
        int x = half.minX() + FIRST_X + 1;
        int z = half.minZ() + WALL_Z + 1;
        if (!wide(half)) {
            return new Shaft(index, x + PITCH * index, z, ledgeTop(half), side);
        }
        int in = (WIDE - side) / 2;
        return new Shaft(index, x + CELL * column(index) + in, z + CELL * row(index) + in, ledgeTop(half), side);
    }

    /** The column (along x) of level {@code index}'s cell. */
    public static int column(int index) {
        return index % PER_ROW;
    }

    /** The row (along z) of level {@code index}'s cell. */
    public static int row(int index) {
        return index / PER_ROW;
    }

    /** How many rows of cells {@code levels} levels take. */
    public static int rows(int levels) {
        return (levels + PER_ROW - 1) / PER_ROW;
    }

    /**
     * Whether wall column (x, z) of {@code s} faces another cell of a course of {@code levels} levels, used
     * or empty (a corner does when either of its sides does): such a wall is white, and one facing out of
     * the grid is clear glass. Neighbours that share a wall always agree on it.
     */
    public static boolean inner(Shaft s, int x, int z, int levels) {
        int column = column(s.index()) + (x < s.x1() ? -1 : x > s.x2() ? 1 : 0);
        int row = row(s.index()) + (z < s.z1() ? -1 : z > s.z2() ? 1 : 0);
        boolean otherColumn = column != column(s.index()) && column >= 0 && column < Math.min(levels, PER_ROW);
        boolean otherRow = row != row(s.index()) && row >= 0 && row < rows(levels);
        return otherColumn || otherRow;
    }

    /** A level's water surface: the ledge top less the drop. */
    public static int surface(Shaft s, DropRules.Level tier) {
        return s.ledgeTop() - tier.drop();
    }

    /** A level's pool floor row. */
    public static int floorRow(Shaft s, DropRules.Level tier) {
        return surface(s, tier) - POOL_DEPTH - 1;
    }

    /**
     * How tall a half must be for a level of {@code tier}: the ledge's rows under the top, the drop,
     * the pool and its floor, and a row under the floor (the floor stands strictly above the half's
     * bottom): 61 for Hard, 141 for the Long Drop, 173 for the Well.
     */
    public static int minSizeY(DropRules.Level tier) {
        return LEDGE_BELOW_TOP + tier.drop() + POOL_DEPTH + 2;
    }

    /**
     * Whether a half has room for a shaft per level of {@code tiers}, the deepest of them included: all in
     * one row in a narrow half, which takes no line kind; in rows of {@link #PER_ROW} in a wide one. A
     * block stays free on every side of the walls.
     */
    public static boolean fits(Box half, List<DropRules.Level> tiers) {
        int need = 0;
        boolean lines = false;
        for (DropRules.Level t : tiers) {
            need = Math.max(need, minSizeY(t));
            lines |= t.line();
        }
        if (half.sizeY() < need) {
            return false;
        }
        int n = tiers.size();
        if (!wide(half)) {
            return !lines && half.sizeX() >= FIRST_X + PITCH * n + 2 && half.sizeZ() >= WALL_Z + PITCH + 2;
        }
        return half.sizeX() >= FIRST_X + CELL * Math.min(n, PER_ROW) + 2
                && half.sizeZ() >= WALL_Z + CELL * rows(n) + 2;
    }
}
