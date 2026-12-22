package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;

/**
 * The little stand beside an activity with a turtle, a rabbit or a fox on it: how hard it is for whoever looks, each player
 * their own. One tap shows all three to choose from; the one they tap sits there from then on, and counts from their next
 * round.
 *
 * <p>An activity makes one with its set and calls {@link #second} in its own {@code second()}. It takes no room on the
 * floor (nobody bumps into it), but its spot must be clear of other taps: its tap box is a block wide.
 */
final class LevelStand {

    private final CastleKit kit;
    private final CastleSet set;
    private final CastleActivity activity;

    LevelStand(CastleKit kit, CastleSet set, CastleActivity activity) {
        this.kit = kit;
        this.set = set;
        this.activity = activity;
        kit.taps().answer(key(), this::tapped);
    }

    private String key() {
        return "level." + activity.id();
    }

    static String art(SkillLevel level) {
        return "castle_level_" + level.id();
    }

    /** It stands at {@code at}, facing that way. */
    void second(Spot at) {
        set.props().put("level.stand", Prop.art("castle_level_stand", at));
        for (SkillLevel l : SkillLevel.values()) {
            set.props().put("level." + l.id(), Prop.art(art(l), at.plus(0, 0.82, 0)).scale(0.6).upright().light(15)
                    .only(p -> kit.levels().level(p.getUniqueId(), activity) == l));
        }
        set.props().tap("level.tap", at, 0.95, 1.6, key());
    }

    private void tapped(CastleTaps.Tap tap) {
        var id = tap.player().getUniqueId();
        kit.stage().sound(tap.player(), "ui.button.click", 0.4, 1.4);
        kit.screens().askLevel(tap.player(), kit.levels().level(id, activity), chosen -> {
            kit.levels().choose(id, activity, chosen);
            set.props().second(); // the one on the stand changes at once
            kit.stage().sound(tap.player(), "block.note_block.chime", 0.8, 1 + chosen.ordinal() * 0.25);
        });
    }
}
