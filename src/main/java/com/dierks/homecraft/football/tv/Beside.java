package com.dierks.homecraft.football.tv;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

/**
 * Another stage that follows the same moment as the big screen: the little field in the Parlor, the stadium. {@link FootballTv}
 * asks each of them every tick who looks, and the game goes on while anybody does anywhere. All on the main thread; whatever one
 * of them throws takes only that one down.
 */
public interface Beside {

    /** Who sees it just now, and hears the game there; nobody: it is taken down and costs nothing. Every tick, so cheap. */
    Collection<? extends Player> watching();

    /** Do they look from somewhere else than the room with the big screen: then they hear the game where they are. */
    default boolean elsewhere() {
        return false;
    }

    /**
     * A new moment, every second tick while somebody is there.
     *
     * @param picture what the big screen shows, filled for this moment: ask it for its {@code tableau} and its slots
     * @param glide   ticks to glide from where things are, or 0: everything is there at once
     */
    void draw(Picture picture, int glide);

    /** Nobody looks, nothing is on, or the room closes: nothing of it stays. May be called again and again. */
    void down();

    /** Of no stage at all. */
    List<Beside> NONE = List.of();
}
