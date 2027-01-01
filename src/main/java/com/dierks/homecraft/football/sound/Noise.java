package com.dierks.homecraft.football.sound;

/**
 * One sound of the stadium, at a moment of the show.
 *
 * @param t     seconds of the show
 * @param loud  0 to 1, of what the recording was made for
 * @param pitch 1 as recorded
 */
public record Noise(double t, What what, double loud, double pitch) {

    /** The stadium's sounds: the name in the pack, how long one lasts at most, and how many recordings the game picks from. */
    public enum What {
        /** The murmur under everything. It fades in and out by itself, two of them overlap: see {@link Speaker}. */
        BED("bed", 12, 3),
        /** Restless: over the murmur before a snap that matters. The same way. */
        STIR("stir", 5, 2),
        SWELL("swell", 3.4, 2),
        /** Comes up for two and a half seconds and falls off again: somebody is getting away. */
        BUILD("build", 5.5, 1),
        ROAR("roar", 8, 2),
        /** The same with a gap at its beginning, for "Touchdown, Bengals!". */
        ROAR_CALL("roar_call", 9, 2),
        /** The few who came along with the guests. */
        FEW("few", 4, 2),
        GROAN("groan", 2.6, 2),
        OHH("ohh", 2.8, 2),
        CLAP("clap", 4.5, 2),
        REF("ref", 0.6, 2),
        TACKLE("tackle", 0.45, 3),
        KICK("kick", 0.35, 1),
        CATCH("catch", 0.1, 1),
        /** Not of the stadium: the banner that sweeps over the screen round a replay. */
        WHOOSH("whoosh", 1, 2);

        public final String name;
        public final double seconds;
        public final int takes;

        What(String name, double seconds, int takes) {
            this.name = name;
            this.seconds = seconds;
            this.takes = takes;
        }
    }

    public double end() {
        return t + what.seconds;
    }
}
