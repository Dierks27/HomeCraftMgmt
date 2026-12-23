package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.entity.Player;

/**
 * Three little stands beside an activity, a turtle, a rabbit and a fox on them: how hard it is, for everybody
 * ({@link CastleLevels}). The one it is now is big, bright and has a crown on; the other two are small and dim. One tap on
 * an animal makes it that one, and there is nothing else to it.
 *
 * <p>An activity makes one with its set and calls {@link #second} in its own {@code second()}. It takes no room on the
 * floor (nobody bumps into it), but its spot must be clear of other taps for a block and a half to each
 * side.
 */
final class LevelStand {

    /** From the middle of one stand to the next, when the row runs along the blocks; and how wide a tap box is. */
    static final double APART = 0.85;
    static final double BOX = 0.75;
    /** Finished so often, and always the turtle: the rabbit hops now and then for whoever is near. */
    static final int KNOWN = 3;
    private static final double SEAT = 13 / 16.0;
    private static final double BIG = 0.75;
    private static final double SMALL = 0.45;
    /** The heads' tops, where a crown sits, and how far ahead of the middle (blocks, of a model drawn its own size). */
    private static final double[][] HEADS = {{0.475, 0.4}, {0.735, 0.06}, {0.72, 0.06}};

    private final CastleKit kit;
    private final CastleSet set;
    private final CastleActivity activity;
    private final Runnable chosen;
    private Spot at;
    private int seconds;

    LevelStand(CastleKit kit, CastleSet set, CastleActivity activity) {
        this(kit, set, activity, () -> {
        });
    }

    /** @param chosen told whenever somebody has tapped one */
    LevelStand(CastleKit kit, CastleSet set, CastleActivity activity, Runnable chosen) {
        this.kit = kit;
        this.set = set;
        this.activity = activity;
        this.chosen = chosen;
        kit.taps().answer(key(), tap -> tapped(tap.player(), tap.number()));
    }

    private String key() {
        return "level." + activity.id() + ":";
    }

    static String art(SkillLevel level) {
        return "castle_level_" + level.id();
    }

    private static String name(SkillLevel level) {
        return "level." + level.id();
    }

    /** The three stand round {@code at}, facing that way; once a second. */
    void second(Spot at) {
        this.at = at;
        show();
        Player near = kit.nearest(at, 6);
        if (++seconds % 10 == 0 && near != null && kit.levels().next(activity) == SkillLevel.EASY
                && kit.levels().times(near.getUniqueId(), activity) >= KNOWN) {
            hop(SkillLevel.NORMAL); // there is another one: that is all it says
        }
    }

    private void show() {
        SkillLevel now = kit.levels().next(activity);
        double a = Math.toRadians(at.yaw());
        double apart = Math.max(APART, (BOX + 0.03) / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a)))); // no box in another
        for (SkillLevel l : SkillLevel.values()) {
            boolean is = l == now;
            double foot = is ? 1 : 0.75;
            Spot here = at.ahead(0, (l.ordinal() - 1) * apart); // from the left, as one sees them
            set.props().put(name(l) + ".stand", Prop.art("castle_level_stand", here).scale(foot));
            Spot seat = here.plus(0, SEAT * foot, 0);
            Prop animal = Prop.art(art(l), seat).scale(is ? BIG : SMALL).light(is ? 15 : 7);
            if (is && set.props().has(name(l)) && set.props().get(name(l)).light() != 15) {
                set.props().take(name(l)); // it grows into its new size
            }
            set.props().grow(name(l), animal);
            if (is) {
                double[] head = HEADS[l.ordinal()];
                set.props().put("level.crown", Prop.art("castle_crown", seat.ahead(head[1] * BIG, 0).plus(0, head[0] * BIG, 0))
                        .scale(0.55).light(15));
            }
            set.props().tap(name(l) + ".tap", here, is ? BOX : BOX - 0.12, is ? 1.7 : 1.1, key() + l.ordinal()); // as high as it is seen
        }
    }

    private void hop(SkillLevel l) {
        set.props().bounce(name(l));
        kit.stage().sound(at, "block.note_block.chime", 0.6, 1 + l.ordinal() * 0.25);
    }

    private void tapped(Player p, int n) {
        if (n < 0 || n >= SkillLevel.values().length || at == null) {
            return;
        }
        SkillLevel l = SkillLevel.values()[n];
        kit.levels().choose(p.getUniqueId(), activity, l);
        show();
        set.after(2, () -> hop(l));
        kit.stage().sound(p, "ui.button.click", 0.4, 1.4);
        chosen.run();
    }
}
