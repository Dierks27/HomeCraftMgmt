package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.GamesService;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/** A group's one way into Hide and Seek outside: all that playing together asks of it. */
public final class OutGroup {

    private OutGroup() {
    }

    /** Whether its switch is on (a tile for it at all). */
    public static boolean on(GamesService games) {
        return HideOutside.running(games) != null;
    }

    /** Why a group can't play it this minute, in a few words, or {@code null}. */
    public static String why(GamesService games) {
        HideOutside h = HideOutside.running(games);
        return h == null ? "closed right now" : h.playing() ? OutText.ONE_AT_A_TIME : null;
    }

    /** Everybody is home: {@code leader} gets the screen. {@code null} when it is up, else why not. */
    public static String arrive(GamesService games, Player leader, Runnable back) {
        HideOutside h = HideOutside.running(games);
        return h == null ? "That one is closed right now." : games.guard(h, () -> {
            String no = h.playing() ? "Hide and Seek Outside: " + OutText.ONE_AT_A_TIME + "." : h.why(leader);
            if (no == null) {
                h.screen(leader, back);
            }
            return no;
        }, "That one is taking a break.");
    }

    /** "Play again": a new round, with everything as it was. */
    public static boolean again(GamesService games, Player leader) {
        HideOutside h = HideOutside.running(games);
        return h != null && games.guard(h, () -> h.notYet(leader) == null && h.go(leader), false);
    }

    /** Whether a round is on now with any of {@code ids} still in it. */
    public static boolean roundOn(GamesService games, List<UUID> ids) {
        for (UUID id : ids) {
            if (HideOutside.plays(games, id)) {
                return true;
            }
        }
        return false;
    }

    /** The leader's "End the game". False when none of {@code ids} is in a round. */
    public static boolean end(GamesService games, List<UUID> ids) {
        HideOutside h = HideOutside.running(games);
        if (h == null || !roundOn(games, ids)) {
            return false;
        }
        games.guard(h, () -> h.endNow(true));
        return true;
    }
}
