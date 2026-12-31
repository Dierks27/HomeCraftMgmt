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
        SIGN_ON, NEW_GAME, TEAM, TD_ANY, TD_BIG, LONG, GAIN, NICE, PICK, FUMBLE, DOWNS, BLOCKED, SAFETY, LEAD, TIE, LONG_KICK, MISSED, SACK,
        STUFF, BIG_DOWN, QUARTER_1, HALF, QUARTER_3, OVERTIME, TWO_MINUTES, FINAL_CLOSE, FINAL, FINAL_ROUT, DRY_RUN, DRY_MISS,
        DRY_PUNT, DRY_ANY, TIMEOUT
    }
}
