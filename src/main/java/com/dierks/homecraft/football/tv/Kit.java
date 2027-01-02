package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.Team;

import java.util.HashMap;
import java.util.Map;

/**
 * What a team wears on the screen, and its colours on the score strip. The one table for all thirty-two: their real colours,
 * a shade lighter where the real one would be black or grass on a small screen. Never a logo.
 *
 * @param shirt    its first colour, 0xRRGGBB: the home shirt, the strip, the end zones
 * @param second   its second colour: stripes and numbers
 * @param helmet   its helmet
 * @param trousers what goes with the home shirt
 * @param number   the numbers on the shirt, always a colour one can read on it
 * @param bars     the bars before the face, on the big helmet of the score strip
 */
public record Kit(int shirt, int second, int helmet, int trousers, int number, int bars) {

    static final int WHITE = 0xF4F4F4;
    private static final int SILVER = 0xB4BBC0;
    private static final int BLACK = 0x1A1B1F;
    /** What a number needs, as light beside dark: under it the digits swim (1 is the same, 21 white on black). */
    static final double READ = 4.5;
    private static final double READ_WHITE = 2.8;
    /** Two colours nearer than this look the same across the room (see {@link #apart}). */
    static final double ALIKE = 125;

    private static final Map<String, Kit> TEAMS = new HashMap<>();

    static {
        team("ARI", 0xB0203F, 0xFFFFFF, WHITE, WHITE, SILVER);
        team("ATL", 0xB81B32, 0x1C1C1E, 0x26262A, WHITE, BLACK);
        team("BAL", 0x43309A, 0xE0B53A, 0x2A2050, WHITE, BLACK);
        team("BUF", 0x1D4FB0, 0xE0344A, WHITE, WHITE, WHITE);
        team("CAR", 0x1093D6, 0x16181C, SILVER, SILVER, BLACK);
        team("CHI", 0x23375F, 0xF0672A, 0x1B2B4C, WHITE, 0x1B2B4C);
        team("CIN", 0xFB5A1C, 0x17171A, 0xFB5A1C, WHITE, BLACK);
        team("CLE", 0x5B3518, 0xFF6A22, 0xFF6A22, WHITE, WHITE);
        team("DAL", 0x1B4391, 0xC3CBD1, SILVER, SILVER, SILVER);
        team("DEN", 0xFB5A1C, 0x17305F, 0x17305F, WHITE, 0x17305F);
        team("DET", 0x0E84CE, 0xD2D8DC, SILVER, SILVER, 0x0E84CE);
        team("GB", 0x1E5B47, 0xFFC02E, 0xFFC02E, 0xFFC02E, 0x1E5B47);
        team("HOU", 0x16305A, 0xD02C42, 0x10223F, WHITE, 0x10223F);
        team("IND", 0x1552AE, 0xFFFFFF, WHITE, WHITE, SILVER);
        team("JAX", 0x0B8393, 0xE0AC3A, 0x1D1F22, WHITE, BLACK);
        team("KC", 0xDE1F38, 0xFFC02E, 0xDE1F38, WHITE, WHITE);
        team("LAC", 0x259FE6, 0xFFCB1F, WHITE, 0xFFCB1F, 0xFFCB1F);
        team("LAR", 0x1A4CC6, 0xFFD04A, 0x1A4CC6, 0xFFD04A, 0x1A4CC6);
        team("LV", 0x2B2D31, 0xC3CACE, SILVER, SILVER, SILVER);
        team("MIA", 0x0AA3AD, 0xFF7A2A, WHITE, WHITE, WHITE);
        team("MIN", 0x5B2F96, 0xFFC62F, 0x5B2F96, WHITE, BLACK);
        team("NE", 0x18335F, 0xD9334A, SILVER, SILVER, 0xD9334A);
        team("NO", 0x2C2A26, 0xDCC593, 0xDCC593, 0xDCC593, BLACK);
        team("NYG", 0x1B459F, 0xE03A4C, 0x1B459F, WHITE, WHITE);
        team("NYJ", 0x17795A, 0xFFFFFF, 0x17795A, WHITE, WHITE);
        team("PHI", 0x0C5C66, 0xC3CACE, 0x0C4A54, WHITE, BLACK);
        team("PIT", 0x2A2A2E, 0xFFC02E, 0x1C1C1F, 0xFFC02E, BLACK);
        team("SEA", 0x1A3A66, 0x86DD2B, 0x1A3A66, 0x1A3A66, 0x1A3A66);
        team("SF", 0xBE1B2B, 0xD8B873, 0xD8B873, 0xD8B873, SILVER);
        team("TB", 0xD01A22, 0xD9CFC4, 0x7A6C60, 0x7A6C60, BLACK);
        team("TEN", 0x4C97DE, 0x14284C, 0x14284C, WHITE, 0x14284C);
        team("WSH", 0x7C2226, 0xFFC02E, 0x7C2226, 0xFFC02E, 0xFFC02E);
    }

    private static void team(String code, int shirt, int second, int helmet, int trousers, int bars) {
        TEAMS.put(code, new Kit(shirt, second, helmet, trousers, contrast(shirt, WHITE) >= READ_WHITE ? WHITE : BLACK, bars));
    }

    static Map<String, Kit> all() {
        return Map.copyOf(TEAMS);
    }

    /** At home: the coloured shirt. A team the table doesn't know wears the feed's own colours. */
    public static Kit home(Team team) {
        Kit k = TEAMS.get(team.code());
        return k != null ? k : new Kit(team.colour(), apart(team.colour(), team.second()) < ALIKE ? 0xFFFFFF : team.second(), team.colour(), WHITE,
                contrast(team.colour(), WHITE) >= READ_WHITE ? WHITE : BLACK, SILVER);
    }

    /**
     * What the visitors wear: a white shirt with their colour on it and coloured trousers, whoever they play. When their colour
     * is too pale to read on white, the numbers are in their darker one, or in their own made darker.
     */
    public Kit visiting() {
        int number = shirt;
        if (contrast(shirt, WHITE) < READ) {
            number = contrast(second, WHITE) >= READ ? second : darker(shirt);
        }
        return new Kit(WHITE, shirt, helmet, shirt, number, bars);
    }

    /** The stripe over its helmet: its second colour, or another of its own when that would not be seen there. */
    public int stripe() {
        return apart(second, helmet) >= ALIKE ? second : apart(shirt, helmet) >= ALIKE ? shirt : WHITE;
    }

    private static int darker(int rgb) {
        for (int i = 0; i < 20 && contrast(rgb, WHITE) < READ; i++) {
            rgb = (rgb >> 16 & 255) * 9 / 10 << 16 | (rgb >> 8 & 255) * 9 / 10 << 8 | (rgb & 255) * 9 / 10;
        }
        return rgb;
    }

    /** How well one colour is read on the other, 1 to 21: light against dark, as web pages count it. */
    static double contrast(int a, int b) {
        double x = light(a);
        double y = light(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double light(int rgb) {
        double sum = 0;
        double[] weigh = {0.0722, 0.7152, 0.2126};
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> 8 * i & 255) / 255.0;
            sum += weigh[i] * (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    /** The visitors' colour on the score strip: their first, or their second (or white) when it looks like the hosts'. */
    public static int strip(Kit visitors, Kit hosts) {
        if (apart(visitors.shirt, hosts.shirt) >= ALIKE) {
            return visitors.shirt;
        }
        return apart(visitors.second, hosts.shirt) >= ALIKE && apart(visitors.second, WHITE) >= 60 ? visitors.second : WHITE;
    }

    /** White or nearly black, whichever is read better on a colour. */
    public static int ink(int on) {
        double light = 0.3 * (on >> 16 & 255) + 0.59 * (on >> 8 & 255) + 0.11 * (on & 255);
        return light > 150 ? 0x15171B : 0xFFFFFF;
    }

    /** How different two colours look, 0 to about 765 (red and blue weigh as the eye weighs them). */
    public static double apart(int a, int b) {
        double mean = ((a >> 16 & 255) + (b >> 16 & 255)) / 2.0;
        double r = (a >> 16 & 255) - (b >> 16 & 255);
        double g = (a >> 8 & 255) - (b >> 8 & 255);
        double u = (a & 255) - (b & 255);
        return Math.sqrt((2 + mean / 256) * r * r + 4 * g * g + (2 + (255 - mean) / 256) * u * u);
    }
}
