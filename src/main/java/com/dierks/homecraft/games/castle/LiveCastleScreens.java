package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.DressRules;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.dressup.Outfit;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.WardrobePage;
import com.dierks.homecraft.gui.dressup.WardrobeMenu;
import com.dierks.homecraft.gui.games.castle.CastleWishMenu;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** {@link CastleScreens} on the running server. An answer from somebody who has left meanwhile is dropped. */
final class LiveCastleScreens implements CastleScreens {

    private final Castle game;
    private final CastleStage stage;

    LiveCastleScreens(Castle game, CastleStage stage) {
        this.game = game;
        this.stage = stage;
    }

    @Override
    public void askWish(Player player, List<TeaRules.Food> choices, Consumer<TeaRules.Food> then) {
        List<CastleWishMenu.Choice> foods = new ArrayList<>();
        for (TeaRules.Food f : choices) {
            foods.add(new CastleWishMenu.Choice(f.art(), f.label()));
        }
        new CastleWishMenu(game.plugin(), game, player, foods, stage.draws(player), n -> {
            if (game.visiting(player.getUniqueId())) {
                then.accept(choices.get(n));
            }
        }).open(player);
    }

    @Override
    public void wardrobe(Player player, WardrobePage page) {
        DressService wardrobe = game.plugin().wardrobe();
        if (wardrobe != null && wardrobe.on(player)) {
            if (page != null) {
                wardrobe.turnPage(player, page);
            }
            if (wardrobe.tally(player, Goal.MIRROR, 1)) { // as the Clubhouse's mirror does
                Piece prize = DressCatalog.earnedBy(Goal.MIRROR);
                Outfit on = wardrobe.outfit(player.getUniqueId());
                wardrobe.earned(player, prize, DressRules.goesOnAtMirror(prize, on, page));
            }
        }
        WardrobeMenu.open(game.plugin(), player, null);
    }

    @Override
    public void read(Player player, CastleBook.Chapter chapter) {
        Castle.read(game.plugin(), player, chapter);
    }
}
