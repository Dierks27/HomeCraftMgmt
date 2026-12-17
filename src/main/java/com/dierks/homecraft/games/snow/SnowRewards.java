package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.RewardKind;
import com.dierks.homecraft.games.SkillRewards;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What a Snowball Fight round gives (0.62.0), when the throwing ends: every player still in gets {@code play_tokens}
 * for playing (win or not, so a little one always gets something), and the winners {@code win_tokens} more. Both go
 * through the skill games' rewards ({@link SkillRewards}): once per round each (by ref), under the game's
 * {@code daily_cap} and the server's skill cap. NPC helpers are never paid and never paid for.
 */
public final class SnowRewards {

    private SnowRewards() {
    }

    /**
     * Pay the round's prizes.
     *
     * @param who each player still in, online, or {@code null} (they left, or can't be paid now)
     * @return the tokens each player was paid
     */
    public static Map<UUID, Integer> pay(GamesService games, Game game, SnowballSettings s, SnowRound r,
                                         Function<UUID, Player> who) {
        Map<UUID, Integer> out = new LinkedHashMap<>();
        if (games == null || r == null || r.outcome() != SnowRound.Outcome.FINISHED) {
            return out;
        }
        Set<UUID> won = r.winners();
        for (SnowRound.Member m : r.members()) {
            if (m.npc()) {
                continue; // NPCs never touch tokens
            }
            Player p = who.apply(m.id());
            if (p == null) {
                continue;
            }
            int paid = 0;
            if (s.playTokens() > 0) {
                paid += games.rewards().pay(p, game, game.source(), RewardKind.ROUND_PRIZE,
                        SkillRewards.snowRef(r.startedAt(), "play"), s.playTokens(), s.dailyCap(),
                        SnowText.NAME + ": you played");
            }
            if (won.contains(m.id()) && s.winTokens() > 0) {
                paid += games.rewards().pay(p, game, game.source(), RewardKind.ROUND_PRIZE,
                        SkillRewards.snowRef(r.startedAt(), "win"), s.winTokens(), s.dailyCap(),
                        SnowText.NAME + ": you won");
            }
            out.put(m.id(), paid);
        }
        return out;
    }
}
