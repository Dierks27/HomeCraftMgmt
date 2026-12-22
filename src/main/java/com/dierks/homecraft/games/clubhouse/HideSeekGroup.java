package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * A group's one way into Hide and Seek (0.68.0): everything playing together asks of it, beside it and through its
 * own calls ({@code join}, {@code open}, {@code go}, {@code endNow}), so the game itself is unchanged. A group already
 * standing in the Clubhouse joins its setup together, and the leader gets its picture screen with the big green Go.
 */
public final class HideSeekGroup {

    private HideSeekGroup() {
    }

    /** Hide and Seek while its switch is on, else {@code null}. */
    private static HideAndSeek game(GamesService games) {
        Game g = games == null ? null : games.game(HideAndSeek.SPEC.id());
        return g instanceof HideAndSeek h && games.enabled(h) ? h : null;
    }

    /** Whether its switch is on (a tile for it at all). */
    public static boolean on(GamesService games) {
        return game(games) != null;
    }

    /** Why a group can't play it this minute, in a few words, or {@code null}. */
    public static String why(GamesService games) {
        HideAndSeek h = game(games);
        if (h == null) {
            return "closed right now";
        }
        if (!Clubhouse.offered(games)) {
            return "the Clubhouse is closed";
        }
        return games.guard(h, () -> h.box() == null ? "its Party Room isn't built yet" : null, "closed right now");
    }

    /**
     * Everyone in {@code here} (all in the Clubhouse now) joins the setup, and {@code leader} gets its screen.
     *
     * @return whether the screen is up
     */
    public static boolean arrive(GamesService games, Player leader, List<Player> here, Runnable back) {
        HideAndSeek h = game(games);
        if (h == null) {
            return false;
        }
        return games.guard(h, () -> {
            if (h.round() != null && h.round().phase() != HideRound.Phase.DONE) {
                return false; // a round is on: they join the next one
            }
            for (Player p : here) {
                h.join(p);
            }
            h.open(leader, back);
            return true;
        }, false);
    }

    /** "Play again": a new round with the setup as it is. */
    public static boolean again(GamesService games, Player leader, List<Player> here) {
        HideAndSeek h = game(games);
        if (h == null) {
            return false;
        }
        return games.guard(h, () -> {
            for (Player p : here) {
                h.join(p);
            }
            return h.go(leader);
        }, false);
    }

    /** Whether a round is on now with any of {@code ids} still in it. */
    public static boolean roundOn(GamesService games, List<UUID> ids) {
        HideAndSeek h = game(games);
        return h != null && games.guard(h, () -> h.round() != null && h.round().phase() != HideRound.Phase.DONE
                && in(h.round(), ids), false);
    }

    /** The leader's "End the game": the round {@code ids} are in ends now. False when they are in none. */
    public static boolean end(GamesService games, List<UUID> ids) {
        if (!roundOn(games, ids)) {
            return false;
        }
        HideAndSeek h = game(games);
        games.guard(h, () -> h.endNow(true));
        return true;
    }

    private static boolean in(HideRound r, List<UUID> ids) {
        for (HideRound.Member m : r.members()) {
            if (m.role() != HideRound.Role.OUT && ids.contains(m.id())) {
                return true;
            }
        }
        return false;
    }
}
