package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/** The castle's screens of pictures, as its rooms ask for them: the answer comes with one tap, or never. */
interface CastleScreens {

    /** A turtle, a rabbit, a fox; the one they have glints. */
    void askLevel(Player player, SkillLevel now, Consumer<SkillLevel> then);

    /** The eight foods, for a player who sits down at tea. */
    void askWish(Player player, Consumer<TeaRules.Food> then);

    /** The Wardrobe. */
    void wardrobe(Player player);
}
