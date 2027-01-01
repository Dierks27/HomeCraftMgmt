package com.dierks.homecraft.football.sound;

/**
 * How the television is set. Kept as one line, {@code on;70;on;NORMAL}.
 *
 * @param on     is anything to be heard at all?
 * @param volume 0 to 100
 * @param hank   does Hank say anything?
 * @param talk   and how much
 */
public record Knobs(boolean on, int volume, boolean hank, Hank.Talk talk) {

    public static final Knobs AS_NEW = new Knobs(true, 70, true, Hank.Talk.NORMAL);

    public Knobs {
        volume = Math.max(0, Math.min(100, volume));
    }

    /** Anything that can't be read, or nothing: as it was when it was new. */
    public static Knobs parse(String text) {
        String[] f = text == null ? new String[0] : text.split(";", -1);
        try {
            return f.length != 4 ? AS_NEW : new Knobs(on(f[0]), Integer.parseInt(f[1]), on(f[2]), Hank.Talk.valueOf(f[3]));
        } catch (IllegalArgumentException e) {
            return AS_NEW;
        }
    }

    private static boolean on(String s) {
        if (!s.equals("on") && !s.equals("off")) {
            throw new IllegalArgumentException(s);
        }
        return s.equals("on");
    }

    public String text() {
        return (on ? "on" : "off") + ";" + volume + ";" + (hank ? "on" : "off") + ";" + talk;
    }

    public Knobs sound(boolean now) {
        return new Knobs(now, volume, hank, talk);
    }

    public Knobs volume(int now) {
        return new Knobs(true, now, hank, talk);
    }

    /** So much less; a sound that is off stays off. */
    public Knobs softer(int by) {
        return new Knobs(on, volume - by, hank, talk);
    }

    public Knobs hank(boolean now) {
        return new Knobs(on, volume, now, talk);
    }

    public Knobs talk(Hank.Talk now) {
        return new Knobs(on, volume, true, now);
    }

    /** The sound in words. */
    public String sound() {
        return on ? "The sound is on, volume " + volume + " of 100." : "The sound is off.";
    }

    /** Hank in words. */
    public String talks() {
        return !hank ? "Hank is quiet." : "Hank speaks in about 1 play of " + switch (talk) {
            case LESS -> 9;
            case NORMAL -> 6;
            case MORE -> 5;
        } + ": big plays, turnovers, touchdowns, close to the goal line, and now and then a thought of his own.";
    }
}
