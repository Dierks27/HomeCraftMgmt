package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.RewardKind;
import com.dierks.homecraft.games.SkillRewards;
import org.bukkit.entity.Player;

/**
 * The few tokens of Rosebell Castle: {@code tokens} for a player's first tea party, first ball and first lost tiara of a day,
 * each once (by ref), under the castle's {@code daily_cap} and the server's skill cap ({@link SkillRewards}). The real reward
 * is the flower, the rose and what comes of them ({@link CastleEvening}).
 */
public final class CastleRewards {

    private CastleRewards() {
    }

    /**
     * {@code player} finished {@code activity} ({@code tea}, {@code ball}, {@code tiara}).
     *
     * @return the tokens they were paid: 0 the second time on a day
     */
    public static int pay(GamesService games, Game castle, CastleSettings s, Player player, String activity) {
        CastleActivity a = CastleActivity.of(activity);
        if (games == null || a == null || s.tokens() <= 0) {
            return 0;
        }
        return games.rewards().pay(player, castle, castle.source(), RewardKind.ROUND_PRIZE,
                SkillRewards.castleRef(a.id(), games.clock().dayKey()), s.tokens(), s.dailyCap(), CastleText.reward(a));
    }
}
