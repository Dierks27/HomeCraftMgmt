package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.Spot;

import java.util.UUID;

/**
 * A snow angel somebody made.
 *
 * @param id     its row (0: none yet)
 * @param world  the world's name
 * @param spot   where it lies, which way and how big
 * @param owner  who made it
 * @param dress  made in a dress: a wider skirt
 * @param made   when (ms)
 * @param snowed how long snow has fallen on it (seconds)
 * @param snow   what it lies in: null for real snow, {@link #SQUARE} for the Hub's, else a wand's patch ({@link SnowPatch})
 */
public record Angel(long id, String world, Spot spot, UUID owner, boolean dress, long made, int snowed, String snow) {

    /** The Snowball Fight's square in the Hub. */
    static final String SQUARE = "square";

    int chunkX() {
        return (int) Math.floor(spot.x()) >> 4;
    }

    int chunkZ() {
        return (int) Math.floor(spot.z()) >> 4;
    }

    boolean onPatch() {
        return snow != null && !snow.equals(SQUARE);
    }

    boolean onSquare() {
        return SQUARE.equals(snow);
    }

    Angel withId(long n) {
        return new Angel(n, world, spot, owner, dress, made, snowed, snow);
    }

    Angel snowed(int seconds) {
        return new Angel(id, world, spot, owner, dress, made, seconds, snow);
    }
}
