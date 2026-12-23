package com.dierks.homecraft.games.castle;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/** The castle's screens of pictures, as its rooms ask for them: the answer comes with one tap, or never. */
interface CastleScreens {

    /** These dishes, for a player who sits down at tea. */
    void askWish(Player player, List<TeaRules.Food> choices, Consumer<TeaRules.Food> then);

    /** The Wardrobe. */
    void wardrobe(Player player);
}
