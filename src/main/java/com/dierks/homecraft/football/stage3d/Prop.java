package com.dierks.homecraft.football.stage3d;

import com.dierks.homecraft.pack.FootballFigures.Figure;
import org.joml.Quaternionf;

/** One thing on a field: what it is, where it stands (blocks from the field's middle) and how it is turned. A {@link FieldScene} moves it, a stage draws it. */
final class Prop {

    /** Letters that always turn to whoever looks, or lie on the grass. */
    record Words(String text, int rgb, boolean turns) {
    }

    final String name;
    /** Written, not a model: then {@code x, y, z} is the foot of its letters, or the middle of those that lie. */
    final boolean written;
    /** Its middle is at {@code x, y, z}, not its foot. */
    boolean middle;
    boolean on;
    /** When this changes it is another thing: it is there at once instead of gliding. */
    int which;
    /** A figure, or words when it is {@link #written}. */
    Figure figure;
    Words words;
    double x;
    double y;
    double z;
    final Quaternionf turn = new Quaternionf();
    double sx = 1;
    double sy = 1;
    double sz = 1;
    /** Somebody else's way it goes along with: where that one is seen just now, when it comes up with him. */
    double lateX;
    double lateY;
    double lateZ;

    Prop(String name, boolean written) {
        this.name = name;
        this.written = written;
    }

    void at(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    void size(double all) {
        sx = sy = sz = all;
    }

    void late(double x, double y, double z) {
        lateX = x;
        lateY = y;
        lateZ = z;
    }

    @Override
    public String toString() {
        return name + (on ? " " + figure + words : " off");
    }
}
