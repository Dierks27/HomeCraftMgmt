package com.dierks.homecraft.football.feed;

import java.util.Locale;
import java.util.Map;

/**
 * One side of a real game: its short code, its name and its colours. Never a logo.
 *
 * @param id     the feed's number of the team
 * @param code   the short code used on the board, "IND"
 * @param name   "Colts"
 * @param full   "Indianapolis Colts"
 * @param colour its first colour, 0xRRGGBB
 * @param second its second colour, 0xRRGGBB
 */
public record Team(String id, String code, String name, String full, int colour, int second) {

    /** The play-by-play sentences spell some teams differently from the scoreboard; this is the one place that knows. */
    private static final Map<String, String> OTHER_NAMES = Map.ofEntries(
            Map.entry("HST", "HOU"), Map.entry("BLT", "BAL"), Map.entry("CLV", "CLE"), Map.entry("ARZ", "ARI"),
            Map.entry("LA", "LAR"), Map.entry("SL", "LAR"), Map.entry("STL", "LAR"), Map.entry("WAS", "WSH"),
            Map.entry("JAC", "JAX"), Map.entry("SD", "LAC"), Map.entry("OAK", "LV"), Map.entry("LVR", "LV"),
            Map.entry("GNB", "GB"), Map.entry("KAN", "KC"), Map.entry("NOR", "NO"), Map.entry("NWE", "NE"),
            Map.entry("SFO", "SF"), Map.entry("TAM", "TB"));

    /** The code the scoreboard uses for it. */
    static String code(String written) {
        String c = written == null ? "" : written.trim().toUpperCase(Locale.ROOT);
        return OTHER_NAMES.getOrDefault(c, c);
    }

    /** Is it the team that somebody, somewhere, calls that? */
    public boolean is(String written) {
        return !code.isEmpty() && code(written).equals(code(code));
    }
}
