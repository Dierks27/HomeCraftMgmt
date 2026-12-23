package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.clubhouse.ClubMirrorSpot;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a mirror in somebody's house stands: the lowest of its three blocks, and the way it looks (into the room, one of
 * four). It has one block of floor to itself, three high, and its frame reaches a third of a block over the blocks to its
 * left and right. This is also the arithmetic of its reflection. Pure numbers, so a test can pin them.
 *
 * @param x    its block's x
 * @param y    the lowest block's y (its floor is that block's underside)
 * @param z    its block's z
 * @param outX the way it looks: (0, 1) south, (0, -1) north, (1, 0) east, (-1, 0) west
 * @param outZ see {@code outX}
 */
public record MirrorPlace(int x, int y, int z, int outX, int outZ) {

    /** How many blocks high it is. */
    public static final int HIGH = 3;
    /** How far to either side of its middle somebody can stand and still see themselves, and how far away (blocks). */
    static final double SIDE = 2.2;
    static final double FAR = 4.5;
    /** Once seen, a reflection stays until its player is this much further away. */
    static final double SLACK = 0.6;
    /** How far a reflection moves sideways and up with its player, so that it stays inside the frame. */
    static final double SLIDE = 0.16;
    /** Wings reach half a block behind and beside their wearer: with them on, the reflection is this much smaller (as if
     *  further back in the glass) and moves this little, or they would stick out of the frame when it turns. */
    static final double WINGED = 0.84;
    static final double WINGED_SLIDE = 0.04;
    static final double HOP = 0.35;

    public MirrorPlace {
        if (Math.abs(outX) + Math.abs(outZ) != 1) {
            throw new IllegalArgumentException("a mirror looks one of four ways, not " + outX + ", " + outZ);
        }
    }

    /** The mirror at this block for somebody who puts it down looking along {@code yaw}: it looks back at them. */
    public static MirrorPlace facing(int x, int y, int z, float yaw) {
        return switch (Math.floorMod(Math.round(yaw / 90f), 4)) {
            case 0 -> new MirrorPlace(x, y, z, 0, -1); // they look south
            case 1 -> new MirrorPlace(x, y, z, 1, 0); // west
            case 2 -> new MirrorPlace(x, y, z, 0, 1); // north
            default -> new MirrorPlace(x, y, z, -1, 0); // east
        };
    }

    /** The same numbers the Clubhouse's mirror is built from: the middle of the wall's face behind it, and the way out. */
    ClubMirrorSpot.Spot spot() {
        return new ClubMirrorSpot.Spot(x + 0.5 - outX * 0.5, y, z + 0.5 - outZ * 0.5, outX, outZ);
    }

    /** Whether this block is one of its three. */
    public boolean has(int bx, int by, int bz) {
        return bx == x && bz == z && by >= y && by < y + HIGH;
    }

    /** The six blocks its frame reaches over, to its left and right: {x, y, z} each. */
    public List<int[]> beside() {
        List<int[]> out = new ArrayList<>();
        for (int side : new int[]{-1, 1}) {
            for (int up = 0; up < HIGH; up++) {
                out.add(new int[]{x + (outZ != 0 ? side : 0), y + up, z + (outX != 0 ? side : 0)});
            }
        }
        return out;
    }

    /** Whether two mirrors would stand in each other: any two whose blocks touch (a corner too) at the same height. */
    public boolean crowds(MirrorPlace o) {
        return Math.abs(o.x - x) <= 1 && Math.abs(o.z - z) <= 1 && Math.abs(o.y - y) < HIGH;
    }

    // ---- the reflection --------------------------------------------------------------------------------------------

    /** How far along the wall a point is from the mirror's middle. */
    double along(double px, double pz) {
        return outX == 0 ? px - (x + 0.5) : pz - (z + 0.5);
    }

    /** How far in front of the wall's face a point is. */
    double out(double px, double pz) {
        return outX == 0 ? (pz - (z + 0.5)) * outZ + 0.5 : (px - (x + 0.5)) * outX + 0.5;
    }

    /**
     * Whether somebody standing here is in front of the mirror and near enough to see themselves in it.
     *
     * @param already whether they do already (then they may be a little further off)
     */
    public boolean before(double px, double py, double pz, boolean already) {
        double more = already ? SLACK : 0;
        double o = out(px, pz);
        return Math.abs(along(px, pz)) <= SIDE + more && o >= 0.9 && o <= FAR + more && py >= y - 1.2 - more
                && py <= y + 1.6 + more;
    }

    /** Somebody's place in the mirror, and the way they look in it. */
    record Image(double x, double y, double z, float yaw, float pitch) {
    }

    /**
     * The reflection of somebody standing at a point looking along {@code yaw} and {@code pitch}: behind the glass, a
     * little to the side when they are, a little up when they jump, and turned as a mirror turns them. When they look at
     * the mirror it looks back; when they turn round it shows their back.
     *
     * @param winged whether they have wings on
     */
    Image image(double px, double py, double pz, float yaw, float pitch, boolean winged) {
        double most = winged ? WINGED_SLIDE : SLIDE;
        double slide = Math.max(-most, Math.min(most, along(px, pz) * 0.4));
        double hop = Math.max(0, Math.min(HOP, py - y));
        ClubMirrorSpot.Spot s = spot();
        double ix = s.x() + (outX == 0 ? slide : MirrorFrame.FIGURE_OUT * outX);
        double iz = s.z() + (outX == 0 ? MirrorFrame.FIGURE_OUT * outZ : slide);
        return new Image(ix, s.y() + hop, iz, wrap(outX == 0 ? 180 - yaw : -yaw), pitch);
    }

    /** An angle between -180 and 180. */
    static float wrap(float angle) {
        float a = angle % 360;
        return a >= 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    // ---- how a chunk remembers its mirrors ----------------------------------------------------------------------------

    /**
     * The mirrors of one chunk as the words written into it ({@code x,y,z,way;...}). They are saved with the very blocks
     * they stand in, so after a crash the two always agree: no mirror without its blocks, no blocks without their mirror.
     */
    static String write(List<MirrorPlace> all) {
        StringBuilder out = new StringBuilder();
        for (MirrorPlace m : all) {
            out.append(out.isEmpty() ? "" : ";").append(m.x).append(',').append(m.y).append(',').append(m.z).append(',')
                    .append(m.outZ > 0 ? 's' : m.outZ < 0 ? 'n' : m.outX > 0 ? 'e' : 'w');
        }
        return out.toString();
    }

    /** {@link #write}'s words read back; a word that can't be read is left out. */
    static List<MirrorPlace> read(String words) {
        List<MirrorPlace> out = new ArrayList<>();
        if (words == null || words.isBlank()) {
            return out;
        }
        for (String word : words.split(";")) {
            String[] w = word.trim().split(",");
            if (w.length != 4) {
                continue;
            }
            try {
                int way = "senw".indexOf(w[3].trim());
                if (way >= 0 && w[3].trim().length() == 1) {
                    out.add(new MirrorPlace(Integer.parseInt(w[0].trim()), Integer.parseInt(w[1].trim()),
                            Integer.parseInt(w[2].trim()), way == 1 ? 1 : way == 3 ? -1 : 0,
                            way == 0 ? 1 : way == 2 ? -1 : 0));
                }
            } catch (NumberFormatException e) {
                // not a mirror of ours
            }
        }
        return out;
    }
}
