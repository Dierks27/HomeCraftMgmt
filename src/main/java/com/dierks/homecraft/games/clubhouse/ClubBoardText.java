package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.trial.TrialText;

/**
 * Everything the Clubhouse's walls say (0.38.3; the owner: "display the top runs of the week and such ... Maybe
 * some stats or something? Have to make it a reason to be there after all"): this week's best, now playing and my
 * stats, and the My stats item and screen; 0.38.4: the family week, the trophy case and the jukebox corner's
 * Songs. Kid-safe like the rest of the Clubhouse's copy (the scan,
 * {@code ClubhouseCopyTest}, reads this file), no emoji, and short plain lines: Bedrock shows a board as a floating
 * name tag, one line each, so a name is cut to {@value #NAME_MAX} characters and a course to {@value #COURSE_MAX}.
 */
public final class ClubBoardText {

    /** Names and courses longer than these are cut, with "..." (plain ASCII). */
    static final int NAME_MAX = 16;
    static final int COURSE_MAX = 18;

    private ClubBoardText() {
    }

    // ---- the kit and the screen -----------------------------------------------------------------------

    /** Kit slot 7: the key fact in the NAME (Bedrock). */
    public static final String KIT_STATS = "&dMy stats &7- your times and tokens";
    /** What My stats says before its numbers have been read (they are read off the main thread). */
    public static final String COUNTING = "&7Counting your stats - one moment.";
    public static final String ONLY_YOU = "&8Only you can see this";

    // ---- this week's best ----------------------------------------------------------------------------

    public static final String FAME_TITLE = "&6&lThis week's best";
    public static final String WEEK_TITLE = "&6&lThis week";
    public static final String RECORDS_TITLE = "&6&lAll-time records";
    public static final String NO_RUNS = "&7No runs yet this week - be the first!";
    public static final String NO_RECORDS = "&7No records yet - be the first!";
    public static final String NO_GOLF = "&7No golf rounds yet this week";
    public static final String NO_PICK = "&7No pick today";
    /** Before the first read (a moment after the Clubhouse opens). */
    public static final String READING = "&7Reading the boards - one moment.";

    /** "&amp;fSky Rings &amp;7- &amp;eSam 1:02.4": a course's fastest run (this week's, or its record). */
    public static String courseTime(String course, String name, long ms) {
        return "&f" + course(course) + " &7- &e" + name(name) + " " + TrialText.time(ms);
    }

    /** "&amp;fTiny Golf &amp;7- &amp;eSam 24 (-2)": a golf course's record. */
    public static String golfRecord(String course, String name, int strokes, int vsPar) {
        return "&f" + course(course) + " &7- &e" + name(name) + " " + strokes + " (" + vs(vsPar) + ")";
    }

    /** "&amp;dGolf: &amp;fSam &amp;7- Tiny Golf 24 (-2)": the week's best round. */
    public static String golfWeek(String course, String name, int strokes, int vsPar) {
        return "&dGolf: &f" + name(name) + " &7- " + course(course) + " " + strokes + " ("
                + vs(vsPar) + ")";
    }

    /** "&amp;eToday's pick: &amp;fSky Rings &amp;7(+5 tokens)". */
    public static String pick(String pick, int bonus) {
        if (pick == null || pick.isBlank()) {
            return NO_PICK;
        }
        return "&eToday's pick: &f" + course(pick) + (bonus > 0 ? " &7(+" + bonus + (bonus == 1 ? " token)"
                : " tokens)") : "");
    }

    /** "&amp;bWeekly Cup: &amp;fSky Rings &amp;7- Sam 1:02.4": a course's Cup leader this week. */
    public static String cup(String course, String name, long ms) {
        return "&bWeekly Cup: &f" + course(course) + " &7- " + name(name) + " " + TrialText.time(ms);
    }

    /** A page's title, with "(2/3)" when the list runs over more than one page. */
    public static String paged(String title, int page, int pages) {
        return pages > 1 ? title + " &7(" + page + "/" + pages + ")" : title;
    }

    // ---- now playing ---------------------------------------------------------------------------------

    public static final String NOW_TITLE = "&b&lNow playing";
    public static final String NOBODY = "&7Nobody's playing right now.";
    public static final String CHEER = "&7Cheer them on: /hcm play cheer";
    public static final String IN_CLUBHOUSE = "in the Clubhouse";
    public static final String WATCHING = "watching live";
    public static final String STARTING = "starting";
    public static final String WARMING_UP = "warming up";
    public static final String RACING = "racing";
    public static final String FINISHED = "finished";

    /** "checkpoint 3". */
    public static String checkpoint(int n) {
        return "checkpoint " + n;
    }

    /** "ring 7": how far a run on an elytra course (Sky Rings) is. */
    public static String ring(int n) {
        return "ring " + n;
    }

    /** "hole 4". */
    public static String hole(int n) {
        return "hole " + n;
    }

    /** "&amp;7and 3 more". */
    public static String more(int n) {
        return "&7and " + n + " more";
    }

    /** "&amp;fSam &amp;7- &amp;eSky Rings &amp;7- ring 7 &amp;7- &amp;f0:41": who, the game, how far, how long. */
    public static String playing(String name, String what, String where, long ms) {
        return "&f" + name(name) + " &7- &e" + course(what) + (where == null || where.isBlank() ? "" : " &7- " + where)
                + (ms > 0 ? " &7- &f" + clock(ms) : "");
    }

    /** "0:41", "12:05": minutes and seconds (a board's clock; the times on the boards keep their tenths). */
    public static String clock(long ms) {
        long s = Math.max(0, ms) / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    // ---- my stats ------------------------------------------------------------------------------------

    public static final String STATS_TITLE = "&d&lMy stats";

    /** "&amp;d&amp;lMy stats &amp;7- Sam". */
    public static String statsTitle(String name) {
        return STATS_TITLE + " &7- " + name(name);
    }

    /** "&amp;7Runs this week: &amp;f12". */
    public static String runs(int n) {
        return "&7Runs this week: &f" + n;
    }

    /** "&amp;7Tokens from games this week: &amp;f45". */
    public static String tokens(int n) {
        return "&7Tokens from games this week: &f" + n;
    }

    /** "&amp;7Best golf: &amp;fTiny Golf 24 (-2)", or none yet. */
    public static String bestGolf(String course, int strokes, int vsPar) {
        return course == null ? "&7Best golf: &fnone yet" : "&7Best golf: &f" + course(course) + " " + strokes + " ("
                + vs(vsPar) + ")";
    }

    /** "&amp;fSky Rings &amp;71:02.4 &amp;e#2": a personal best and its place on the course's board. */
    public static String best(String course, long ms, int rank) {
        return best(course, TrialText.time(ms), rank);
    }

    /** Now playing on the Endless Dropper: the course and how deep, "Endless Dropper, level 12". */
    public static String deep(String course, int level) {
        return course + ", " + TrialText.level(level);
    }

    /** {@link #best(String, long, int)} with the best as it reads: a time, or "level 14". */
    public static String best(String course, String best, int rank) {
        return "&f" + course(course) + " &7" + best + (rank > 0 ? " &e#" + rank : "");
    }

    /** "&amp;7No course times yet - go set one!". */
    public static final String NO_BESTS = "&7No course times yet - go set one!";

    // ---- the family week (0.38.4) ------------------------------------------------------------------

    public static final String FAMILY_TITLE = "&6&lFamily week";
    public static final String NO_FAMILY = "&7No points yet this week - go play!";
    /** The Photo's small line when the podium is last week's top three (Race Night's says its own). */
    public static final String PHOTO_FAMILY = "&7Last week's top three";
    /** The My stats screen's week tile, and its lore. */
    public static final String[] WEEK_LORE = {"&7Runs, bests, records, race wins,", "&7golf, holes-in-one and cheers.",
            "&7At most 10 points a day."};

    /** "&amp;f1. Sam &amp;e14 pts &amp;7- 3 wins": a row of the Family week page ("- N wins" only with wins). */
    public static String familyRow(int n, String name, long points, long wins) {
        return "&f" + n + ". " + name(name) + " &e" + pts(points) + (wins > 0 ? " &7- " + wins + (wins == 1 ? " win"
                : " wins") : "");
    }

    /** "&amp;7This week: &amp;f9 pts, 2nd", or "This week: no points yet": the My stats line. */
    public static String statsWeek(long points, int rank) {
        return "&7This week: &f" + (points <= 0 && rank <= 0 ? "no points yet" : pts(points)
                + (rank > 0 ? ", " + ordinal(rank) : ""));
    }

    /** "9 pts" ("1 pt"). */
    public static String pts(long points) {
        return points + (points == 1 ? " pt" : " pts");
    }

    /** "1st", "2nd", "3rd", "4th", ..., "11th", "12th", "13th", "21st". */
    public static String ordinal(int n) {
        int tens = Math.abs(n) % 100;
        int ones = Math.abs(n) % 10;
        String end = tens >= 11 && tens <= 13 ? "th" : ones == 1 ? "st" : ones == 2 ? "nd" : ones == 3 ? "rd" : "th";
        return n + end;
    }

    // ---- the trophy case and the jukebox (0.38.4) --------------------------------------------------

    /** "&amp;6Sky Rings &amp;f1:02.4 &amp;7- Sam": the line over a course trophy. */
    public static String trophyLine(String course, String score, String name) {
        return "&6" + course(course) + " &f" + score + " &7- " + name(name);
    }

    /** The Songs tile on the Games screen's Together tab, and the screen's title and header. */
    public static final String SONGS_TILE = "&6Songs &7- pick a record for the room";
    public static final String SONGS_TITLE = "&dSongs";
    public static final String SONGS_HEADER = "&dPick a record &7- it plays for the room";
    public static final String QUIET = "&cQuiet &7- stop the music";
    public static final String NOTHING_PLAYING = "&7Nothing playing";
    public static final String SONGS_ELSEWHERE = "&7Songs play in the Clubhouse - come in.";
    public static final String NO_JUKEBOX = "&7There's no jukebox in the room now.";

    /** "&amp;dSam picked Pigstep": the room's line when a record starts. */
    public static String picked(String name, String title) {
        return "&d" + name(name) + " picked " + title;
    }

    /** "&amp;7Next: Pigstep": a record queued behind the one playing. */
    public static String next(String title) {
        return "&7Next: " + title;
    }

    /** "&amp;7Sam turned the music off." */
    public static String quiet(String name) {
        return "&7" + name(name) + " turned the music off.";
    }

    /** "&amp;7Now playing: Pigstep" (the Songs screen's header lore). */
    public static String nowPlaying(String title) {
        return "&7Now playing: " + title;
    }

    /** Strokes against par as the results board says it: "par", "+3", "-2". */
    public static String vs(int vsPar) {
        return vsPar == 0 ? "par" : (vsPar > 0 ? "+" : "") + vsPar;
    }

    // ---- cutting -------------------------------------------------------------------------------------

    /** A player's name as a board shows it: never blank, at most {@value #NAME_MAX} characters. */
    public static String name(String name) {
        return cut(name == null || name.isBlank() ? "someone" : name, NAME_MAX);
    }

    /** A course's (or a game's) name as a board shows it: at most {@value #COURSE_MAX} characters. */
    public static String course(String course) {
        return cut(course == null || course.isBlank() ? "a course" : course, COURSE_MAX);
    }

    /** {@code s} cut to {@code max} characters, the last three "..." when cut. */
    static String cut(String s, int max) {
        String t = s.strip();
        return t.length() <= max ? t : t.substring(0, Math.max(0, max - 3)).stripTrailing() + "...";
    }
}
