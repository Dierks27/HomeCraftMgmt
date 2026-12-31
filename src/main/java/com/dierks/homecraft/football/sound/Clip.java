package com.dierks.homecraft.football.sound;

/**
 * One thing Hank says, recorded beforehand: a line of {@code sound/football/hank.json}.
 *
 * @param id      also its file and its sound's name, "td_cin"
 * @param kind    what it is said about
 * @param words   exactly what is heard, for the caption
 * @param seconds how long it is
 */
public record Clip(String id, Kind kind, String words, double seconds) {

    public enum Kind {
        SIGN_ON, TEAM, TD_ANY, TD_BIG,
        /** Forty yards and more; from fifteen on. */
        LONG, GAIN,
        RED_ZONE, PICK, FUMBLE, DOWNS, BLOCKED, SAFETY,
        /** A thought of his own, true whatever has just happened. */
        DRY_ANY,
        FINAL_CLOSE, FINAL, FINAL_ROUT
    }
}
