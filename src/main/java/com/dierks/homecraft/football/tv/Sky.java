package com.dierks.homecraft.football.tv;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * The light over the stadium and what falls from it: only the grass, the lines and the stands take its colours. The players keep
 * theirs, so that a play reads as well in the snow as in the sun.
 */
public enum Sky {
    DAY(0x427F37, 0x49883D, 0x35682C, 0xE9EFE6, 0xFFFFFF, 0xFFFFFF, 0x1F3558),
    SUNSET(0x567D32, 0x5F8739, 0x466728, 0xFBEBCB, 0xFFE2A8, 0xFFC08A, 0x5A3350),
    NIGHT(0x3C7332, 0x437C39, 0x1F4A2E, 0xE6EEF2, 0xC4DCD8, 0x8F9AC8, 0x141F40),
    RAIN(0x457639, 0x4B7D43, 0x31583A, 0xDDE6E4, 0xC2D2CA, 0x9AA6B4, 0x24323F),
    SNOW(0x62936B, 0x699A72, 0xC9D8D6, 0xFFFFFF, 0xFFFFFF, 0xC4CEDC, 0x2C4260);

    private static final ZoneId EAST = ZoneId.of("America/New_York");

    final int green;
    final int lightGreen;
    /** Beside the lines, where nobody plays. */
    final int edge;
    final int line;
    /** Over the small marks in the grass, and over the stands. */
    final int grass;
    final int stands;
    final int wall;
    /** The shadows of the men and the ball. */
    final int shade;

    Sky(int green, int lightGreen, int edge, int line, int grass, int stands, int wall) {
        this.green = green;
        this.lightGreen = lightGreen;
        this.edge = edge;
        this.line = line;
        this.grass = grass;
        this.stands = stands;
        this.wall = wall;
        this.shade = (green >> 16 & 255) * 7 / 10 << 16 | (green >> 8 & 255) * 7 / 10 << 8 | (green & 255) * 7 / 10;
    }

    /** For a field one walks round: grass, lighter grass, the grass beside it, the lines. */
    public int[] ground() {
        return new int[]{green, lightGreen, edge, line};
    }

    boolean falls() {
        return this == RAIN || this == SNOW;
    }

    /** The light when a game began, milliseconds: early games in the sun, late afternoon ones at sunset, the others at night. */
    public static Sky at(long kickoff) {
        if (kickoff <= 0) {
            return DAY;
        }
        ZonedDateTime t = Instant.ofEpochMilli(kickoff).atZone(EAST);
        int minute = t.getHour() * 60 + t.getMinute();
        return minute < 15 * 60 + 30 ? DAY : minute < 18 * 60 + 30 ? SUNSET : NIGHT;
    }
}
