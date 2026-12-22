package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Regions;

import java.util.List;

/**
 * Rosebell Castle's settings: {@code games.castle}.
 *
 * <p><b>Ships OFF</b> until everything to do in the castle is there: the tea party is, the ball and the lost tiara are
 * still to come, and nothing half-made reaches a player. Switched on, it builds itself in an empty box of the Games
 * world, like the Floor Is Lava's playroom.
 *
 * <p>{@link #defaults()} is the single source of the shipped values: the bundled config.yml block parses to exactly it
 * without a WARN ({@code GamesConfigTest}). {@link #parse} never throws: an out-of-range number is clamped with one WARN
 * naming its key. The activities add their own keys after these when they come.
 *
 * @param enabled     the castle's own switch (it also needs {@code games.enabled})
 * @param origin      the box's min corner {x, y, z}; x and z on the 16-block grid
 * @param maxPlayers  the most visitors at once
 * @param idleMinutes a visitor who neither moves nor taps for this long goes home
 * @param cluePictures whether the lost tiara's hunt shows what kind of thing each jewel is in
 */
public record CastleSettings(boolean enabled, List<Integer> origin, int maxPlayers, int idleMinutes,
                             boolean cluePictures) {

    /** The leaves under {@code games.castle}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "origin", "max_players", "idle_minutes",
            "clue_pictures");

    /**
     * The shipped corner: east of the Floor Is Lava on the Clubhouse's row, 576 blocks from it and more from everything
     * else, so from the castle nothing else can be seen ({@code CastleApartTest} pins it).
     */
    public static final List<Integer> ORIGIN = List.of(7936, 144, 8544);

    /** The ranges config takes. */
    public static final int MAX_PLAYERS = 12;
    public static final int MIN_IDLE = 5;
    public static final int MAX_IDLE = 240;

    public CastleSettings {
        origin = List.copyOf(origin == null ? ORIGIN : origin);
    }

    /** The shipped settings: off, at {@link #ORIGIN}, 6 visitors, home after an hour of standing still. */
    public static CastleSettings defaults() {
        return new CastleSettings(false, ORIGIN, 6, 60, true);
    }

    /** Read {@code games.castle} over {@code d}; never throws. */
    public static CastleSettings parse(GamesConfig.Node n, CastleSettings d) {
        boolean enabled = n.enabled(d.enabled());
        List<Integer> origin = n.intList("origin", d.origin(), -Regions.MAX_XZ, Regions.MAX_XZ, 3);
        if (origin != d.origin()) {
            int x = Math.floorDiv(origin.get(0), 16) * 16;
            int z = Math.floorDiv(origin.get(2), 16) * 16;
            int y = (int) n.clamp("origin", origin.get(1), Regions.MIN_Y, Regions.MAX_Y - CastlePlanner.SIZE_Y + 1, false);
            if (x != origin.get(0) || z != origin.get(2)) {
                n.warn(n.key("origin") + " " + origin + " is not on the 16-block grid - using [" + x + ", " + y + ", " + z
                        + "]");
            }
            origin = List.of(x, y, z);
        }
        return new CastleSettings(enabled, origin, n.whole("max_players", d.maxPlayers(), 1, MAX_PLAYERS),
                n.whole("idle_minutes", d.idleMinutes(), MIN_IDLE, MAX_IDLE), n.bool("clue_pictures", d.cluePictures()));
    }

    /** The castle's box, {@value CastlePlanner#SIZE_X} x {@value CastlePlanner#SIZE_Y} x {@value CastlePlanner#SIZE_Z}. */
    public Box box() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), CastlePlanner.SIZE_X, CastlePlanner.SIZE_Y,
                CastlePlanner.SIZE_Z);
    }
}
