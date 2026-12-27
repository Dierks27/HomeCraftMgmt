package com.dierks.homecraft.football.feed;

/**
 * One man of a team's roster.
 *
 * @param id       the feed's number of him, empty for somebody no roster knows
 * @param first    "Joe", or what little of it was written
 * @param last     "Burrow", without Jr. and the like
 * @param jersey   his number, or {@link #NO_NUMBER}: a few have none
 * @param position the short word for it, "QB"; empty when nobody says
 * @param inches   how tall, 0 when nobody says
 * @param pounds   how heavy, 0 when nobody says
 */
public record Man(String id, String first, String last, int jersey, String position, int inches, int pounds) {

    public static final int NO_NUMBER = -1;
    /** A player we have no name for: he plays without a number. */
    public static final Man SOMEBODY = new Man("", "", "", NO_NUMBER, "", 0, 0);

    /** Somebody no roster knows, by what the scorers wrote: "J.Burrow". */
    static Man unknown(String written) {
        int dot = written.indexOf('.');
        String last = Sentence.shortName(written);
        return new Man("", dot > 0 && !last.equals(written) ? written.substring(0, dot) : "", last, NO_NUMBER, "", 0, 0);
    }

    /** Is there a real man behind it? */
    public boolean known() {
        return !id.isEmpty();
    }

    /** What is on his back; empty when he has no number. */
    public String number() {
        return jersey < 0 ? "" : String.valueOf(jersey);
    }

    boolean same(Man other) {
        return other != null && known() && id.equals(other.id);
    }

    Man wearing(int number, String where) {
        return new Man(id, first, last, number < 0 ? jersey : number, position.isEmpty() ? where : position, inches, pounds);
    }
}
