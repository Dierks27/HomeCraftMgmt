package com.dierks.homecraft.football.stage3d;

import org.joml.Quaternionf;

/** What the players' computers were last told of one {@link Prop}, and so what they must be told now. Pure. */
final class Seen {

    static final int LOOK = 1;
    static final int MOVED = 2;
    /** It is there at once, without gliding. */
    static final int JUMPS = 4;
    static final int COMES = 8;
    static final int GONE = 16;

    /** Of a turn, 1 minus the cosine of half of it: less nobody sees. */
    private static final double SAME_WAY = 1.2e-4;

    private boolean on;
    private int which;
    private Object look;
    private final Quaternionf turn = new Quaternionf();
    private double sx;
    private double sy;
    private double sz;
    /** Where it was told to be. */
    double x;
    double y;
    double z;

    /**
     * @param glide ticks it may take to get there, or 0
     * @param still a way that short is not worth a word, blocks
     * @return of the five above what there is to tell, 0 for nothing
     */
    int next(Prop p, int glide, double still) {
        if (!p.on) {
            boolean was = on;
            on = false;
            return was ? GONE : 0;
        }
        int out = 0;
        Object now = p.written ? p.words : p.figure;
        if (now != look) {
            look = now;
            out |= LOOK;
        }
        boolean jump = glide <= 0 || !on || which != p.which;
        if (jump || Math.abs(p.x - x) > still || Math.abs(p.y - y) > still || Math.abs(p.z - z) > still || 1 - Math.abs(dot(p.turn, turn)) > SAME_WAY
                || Math.abs(p.sx - sx) > 0.01 * sx || Math.abs(p.sy - sy) > 0.01 * sy || Math.abs(p.sz - sz) > 0.01 * sz) {
            boolean late = jump && glide > 0;
            double tx = p.x + (late ? p.lateX : 0);
            double ty = p.y + (late ? p.lateY : 0);
            double tz = p.z + (late ? p.lateZ : 0);
            boolean same = jump && on && which == p.which && tx == x && ty == y && tz == z && p.turn.equals(turn) && p.sx == sx && p.sy == sy && p.sz == sz;
            out |= same ? 0 : MOVED | (jump ? JUMPS : 0); // after a cut what stands where it stood is not told again
            x = tx;
            y = ty;
            z = tz;
            turn.set(p.turn);
            sx = p.sx;
            sy = p.sy;
            sz = p.sz;
        }
        which = p.which;
        if (!on) {
            on = true;
            out |= COMES;
        }
        return out;
    }

    /** By hand: the library's own one has another signature on the server than the one we compile against. */
    private static double dot(Quaternionf a, Quaternionf b) {
        return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w;
    }
}
