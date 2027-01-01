package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.sound.Knobs;
import com.dierks.homecraft.football.tv.Deck;
import org.bukkit.entity.Player;

import java.time.ZoneId;
import java.util.List;

/** What the remote's screens ask of the room with the television. All on the main thread. */
public interface Remote {

    /** Whether the player may still press a button: allowed to, and in the room. */
    boolean may(Player p);

    /** The games with a button, in their order; empty while none is known. */
    List<Tile> games();

    /** One of them, or the one that is on; null when it is neither. */
    Tile game(String id);

    /** Why there are none, or "". */
    String noGames();

    ZoneId zone();

    long now();

    Deck deck();

    /** Put a game on. @param play only with {@link Deck.Start#PLAY} */
    void start(Player by, String game, Deck.Start where, String play);

    /** From the first play of that quarter on. */
    void quarter(Player by, String game, int quarter);

    /** Is anything on? */
    boolean on();

    /** Off, or on again with what was on last, else with what is on now. @return false when there is nothing to put on */
    boolean power(Player by);

    Knobs knobs();

    void turn(Knobs to);
}
