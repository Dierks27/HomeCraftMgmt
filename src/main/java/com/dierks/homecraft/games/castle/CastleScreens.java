package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.WardrobePage;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/** The castle's screens, as its rooms ask for them: the answer to one with pictures comes with one tap, or never. */
interface CastleScreens {

    /** These dishes, for a player who sits down at tea. */
    void askWish(Player player, List<TeaRules.Food> choices, Consumer<TeaRules.Food> then);

    /** The Wardrobe, as a tap on a mirror opens it: at {@code page}, whose picture was tapped, or ({@code null}) the last one. */
    void wardrobe(Player player, WardrobePage page);

    /** The castle's book, open on this chapter; {@code null}: on the list of them all. Nobody is given anything. */
    void read(Player player, CastleBook.Chapter chapter);
}
