package com.dierks.homecraft.football.tv;

/**
 * One thing of the picture, the same thing all the time: a stripe of grass, a footballer, a word. Filled again and again by
 * {@link Picture#at}. Measures are blocks of a screen {@link Lens#WIDE} by {@link Lens#HIGH}, from its lower left corner.
 */
public final class Slot {

    final String name;
    /** Is it there at all just now? */
    boolean on;
    /** Which one of its kind it is just now: when that changes it is somewhere else at once and doesn't glide there. */
    int which;
    /** Turned round on the screen by this many degrees before it is stretched. */
    double turn;
    /** A plain one's (or a glass's) lower left corner; the middle of the foot of all others. */
    double x;
    double y;
    /** How far before the wall. */
    double deep;
    /** A plain one's (or a glass's) size in blocks; for all others how big their letters are, 1 being 40 points to a block. */
    double w = 1;
    double h = 1;
    Look look;

    /** Does it come and go softly: what one reads? And is it only ever glass, never letters? */
    boolean fades;
    boolean glass;

    Slot(String name) {
        this.name = name;
    }

    /** Something new starts where the picture is just now: everything else is still gliding to where it will be. */
    double lateX;
    double lateY;

    void off() {
        lateX = 0;
        lateY = 0;
        on = false;
    }

    public String name() {
        return name;
    }

    public boolean on() {
        return on;
    }

    public int which() {
        return which;
    }

    public double turn() {
        return turn;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double deep() {
        return deep;
    }

    public double w() {
        return w;
    }

    public double h() {
        return h;
    }

    public Look look() {
        return look;
    }
}
