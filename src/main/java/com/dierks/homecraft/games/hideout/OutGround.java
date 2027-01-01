package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.clubhouse.HideSight;

import java.util.HashSet;
import java.util.Set;

/**
 * A piece of the real world as the regulars' hiding needs it (pure): what stops a body, what stops a look, where one can
 * stand. Copied from snapshots of chunks that are loaded anyway; whatever isn't is nowhere to go.
 */
final class OutGround {

    /** Nobody can be in this block. */
    static final int BODY = 1;
    /** Nobody can look through it. (Glass is no hiding place.) */
    static final int LOOK = 2;
    /** One stands well on it: a whole block. */
    static final int WHOLE = 4;
    /** One walks on it: not a fence, which is too high. */
    static final int STEP = 8;
    /** Nobody should go there: water, lava, fire, thorns, or nothing known. */
    static final int BAD = 16;

    private final int minX;
    private final int minY;
    private final int minZ;
    private final int wide;
    private final int high;
    private final byte[] blocks;

    /** Blocks from (minX, minY, minZ), {@code wide} each way and {@code high}; all {@link #BAD} until {@link #set}. */
    OutGround(int minX, int minY, int minZ, int wide, int high) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.wide = wide;
        this.high = high;
        this.blocks = new byte[wide * wide * high];
        java.util.Arrays.fill(blocks, (byte) BAD);
    }

    /**
     * What a block is to somebody who hides.
     *
     * @param name     its material's name
     * @param collides whether one bumps into it
     * @param occludes whether it is whole and nothing is seen through it
     */
    static int kind(String name, boolean collides, boolean occludes) {
        if (name.contains("WATER") || name.contains("LAVA") || name.contains("FIRE") || name.equals("KELP")
                || name.equals("KELP_PLANT") || name.endsWith("SEAGRASS") || name.equals("BUBBLE_COLUMN")
                || name.equals("SWEET_BERRY_BUSH") || name.equals("POWDER_SNOW") || name.equals("COBWEB")
                || name.equals("WITHER_ROSE") || name.endsWith("_PORTAL") || name.endsWith("PRESSURE_PLATE")
                || name.equals("TRIPWIRE")) {
            return BAD;
        }
        if (name.equals("CACTUS") || name.equals("MAGMA_BLOCK") || name.equals("POINTED_DRIPSTONE")) {
            return BODY | BAD | (occludes ? LOOK : 0);
        }
        if (name.endsWith("_DOOR")) {
            return LOOK; // one goes through, and it shuts
        }
        if (name.endsWith("_FENCE_GATE") || name.endsWith("_CARPET") || name.equals("SNOW") || !collides) {
            return 0;
        }
        if (name.endsWith("_FENCE") || name.endsWith("_WALL") || name.endsWith("_TRAPDOOR")) {
            return BODY;
        }
        return BODY | STEP | (occludes ? LOOK | WHOLE : name.endsWith("_LEAVES") ? LOOK : 0);
    }

    private int index(int x, int y, int z) {
        int dx = x - minX;
        int dy = y - minY;
        int dz = z - minZ;
        return dx < 0 || dy < 0 || dz < 0 || dx >= wide || dz >= wide || dy >= high ? -1 : (dy * wide + dz) * wide + dx;
    }

    void set(int x, int y, int z, int kind) {
        int i = index(x, y, z);
        if (i >= 0) {
            blocks[i] = (byte) kind;
        }
    }

    boolean is(int x, int y, int z, int what) {
        int i = index(x, y, z);
        return ((i < 0 ? BAD : blocks[i]) & what) != 0;
    }

    /** Whether a body fits with its feet in this block. */
    boolean fits(int x, int y, int z) {
        return !is(x, y, z, BODY | BAD) && !is(x, y + 1, z, BODY | BAD);
    }

    /** Whether somebody can stand there. */
    boolean stands(int x, int y, int z) {
        return fits(x, y, z) && is(x, y - 1, z, STEP) && !is(x, y - 1, z, BAD);
    }

    /** The sight through it, in this piece's own numbers ({@link #sees}). */
    HideSight sight() {
        Set<Long> solid = new HashSet<>();
        for (int i = 0; i < blocks.length; i++) {
            if ((blocks[i] & LOOK) != 0) {
                solid.add(HideSight.at(i % wide, i / (wide * wide), i / wide % wide));
            }
        }
        return HideSight.open(solid);
    }

    /** Whether somebody standing at {@code from} sees somebody crouching at {@code to}. */
    boolean sees(HideSight sight, OutNooks.Cell from, OutNooks.Cell to) {
        return sight.sees(from.x() - minX + 0.5, from.y() - minY, from.z() - minZ + 0.5,
                to.x() - minX + 0.5, to.y() - minY, to.z() - minZ + 0.5);
    }
}
