package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Three little stands beside an activity, a turtle, a rabbit and a fox on them: how hard it is, for everybody
 * ({@link CastleLevels}). Each says what it is: a green stand with one star, a yellow one with two, a red one with three, and
 * the word over it for whoever reads. The one it is now is big and bright and has a crown on; the other two are small.
 *
 * <p><b>Loving an animal is not choosing it.</b> A tap on the turtle chooses it at once. A tap on the rabbit or the fox makes
 * it hop and say something, with hearts; over it small pictures show what is different there, and once the taps have
 * stopped for a moment a green "play this one" comes to them. Only a tap on that chooses, for whoever taps it; left alone,
 * it goes away. Whoever has finished that level already (or has chosen it now) needs one tap.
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
    /** The key of "play this one" is the animal's, and so many more. */
    static final int PLAY = SkillLevel.values().length;
    /** No tap on the animal for so long, and "play this one" comes; and after so long it goes again (ticks). */
    static final int REST = 20;
    static final int STAYS = 160;
    private static final double SEAT = 13 / 16.0;
    private static final double BIG = 0.75;
    private static final double SMALL = 0.5;
    /** The heads' tops, where a crown sits, and how far ahead of the middle (blocks, of a model drawn its own size). */
    private static final double[][] HEADS = {{0.475, 0.4}, {0.735, 0.06}, {0.72, 0.06}};
    /** Over the floor: where each ends when it is small, and when it is big with a crown on; the word is there. */
    private static final double[][] TOP = {{1.14, 1.54}, {1.4, 1.72}, {1.4, 1.72}};
    /** Over that the pictures begin, and over them the button. */
    private static final double PICTURES = 0.3;
    private static final double BUTTON = 0.42;

    /** One of the pictures of what is different there. */
    private record Why(String art, double scale) {
    }

    private final CastleKit kit;
    private final CastleSet set;
    private final CastleActivity activity;
    private final Runnable chosen;
    /** Which tap on each animal was the last, so nothing meant for an earlier one touches it. */
    private final int[] loved = new int[PLAY];
    /** How often any of them was tapped. */
    private int taps;
    private Spot at;
    private int seconds;

    LevelStand(CastleKit kit, CastleSet set, CastleActivity activity) {
        this(kit, set, activity, () -> {
        });
    }

    /** @param chosen told whenever somebody has chosen one */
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

    /** What is different there: one looks first and dances then; the wishes shut; the hunt goes all over the castle. */
    private List<Why> why(SkillLevel l) {
        boolean fox = l == SkillLevel.HARD;
        return switch (activity) {
            case BALL -> List.of(new Why("castle_eye", 0.3), fox ? new Why("castle_bell", 0.36) : new Why("castle_shoes_pink", 0.42));
            case TEA -> List.of(new Why("castle_eye", 0.3), fox ? new Why("castle_bell", 0.36) : new Why("castle_wish_lids_1", 0.26));
            case TIARA -> fox ? List.of(new Why("castle_toy", 0.22), new Why("castle_eye", 0.3)) : List.of(new Why("castle_toy", 0.26));
        };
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

    /** Where one stands: from the left, as one sees them, and no tap box in another. */
    private Spot place(SkillLevel l) {
        double a = Math.toRadians(at.yaw());
        double apart = Math.max(APART, (BOX + 0.03) / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a))));
        return at.ahead(0, (l.ordinal() - 1) * apart);
    }

    private double top(SkillLevel l) {
        return TOP[l.ordinal()][l == kit.levels().next(activity) ? 1 : 0];
    }

    private void show() {
        SkillLevel now = kit.levels().next(activity);
        for (SkillLevel l : SkillLevel.values()) {
            boolean is = l == now;
            Spot here = place(l);
            set.props().put(name(l) + ".stand", Prop.art("castle_level_stand_" + l.id(), here).light(is ? 15 : 13));
            Spot seat = here.plus(0, SEAT, 0);
            Prop animal = Prop.art(art(l), seat).scale(is ? BIG : SMALL).light(is ? 15 : 10);
            if (is && set.props().has(name(l)) && set.props().get(name(l)).light() != 15) {
                set.props().take(name(l)); // it grows into its new size
            }
            set.props().grow(name(l), animal);
            if (is) {
                double[] head = HEADS[l.ordinal()];
                set.props().put("level.crown", Prop.art("castle_crown", seat.ahead(head[1] * BIG, 0).plus(0, head[0] * BIG, 0))
                        .scale(0.55).light(15));
            }
            set.props().tap(name(l) + ".tap", here, is ? BOX : BOX - 0.12, top(l) - 0.02, key() + l.ordinal()); // as high as it is seen
            set.props().say(name(l) + ".word", here.plus(0, top(l) + 0.02, 0), CastleText.level(l), is ? 0.75 : 0.6);
            if (offered(l)) {
                pictures(l); // as high as it is now
            }
            if (set.props().has(name(l) + ".play")) {
                button(l);
            }
        }
    }

    private void hop(SkillLevel l) {
        set.props().bounce(name(l));
        kit.stage().sound(at, "block.note_block.chime", 0.6, 1 + l.ordinal() * 0.25);
    }

    // ---- a tap ---------------------------------------------------------------------------------------------------------------

    private void tapped(Player p, int n) {
        if (n < 0 || n >= 2 * PLAY || at == null) {
            return;
        }
        SkillLevel l = SkillLevel.values()[n % PLAY];
        if (n >= PLAY || l == SkillLevel.EASY || theirs(p.getUniqueId(), l)) {
            choose(p, l);
        } else {
            love(l);
        }
    }

    /** Whether they know what they tap: they have finished it, or chosen it just now. */
    private boolean theirs(UUID id, SkillLevel l) {
        SkillLevel usual = kit.levels().usual(id, activity);
        return usual != null && usual.ordinal() >= l.ordinal() || kit.levels().chose(id, activity, l);
    }

    private void choose(Player p, SkillLevel l) {
        kit.levels().choose(p.getUniqueId(), activity, l);
        for (SkillLevel each : SkillLevel.values()) {
            forget(each);
        }
        show();
        set.after(2, () -> hop(l));
        kit.stage().sound(p, "ui.button.click", 0.4, 1.4);
        kit.stage().sparkle(place(l).plus(0, top(l), 0), Particle.HAPPY_VILLAGER, 8, 0.3, 0);
        chosen.run();
    }

    /** It hops and is happy, and offers what it plays: nothing is chosen. */
    private void love(SkillLevel l) {
        Spot here = place(l);
        set.props().hop(name(l));
        set.after(9, () -> set.props().hop(name(l)));
        kit.stage().sound(here, l == SkillLevel.HARD ? "entity.fox.ambient" : "entity.rabbit.ambient", 1, 1.3);
        kit.stage().sound(here, "block.note_block.chime", 0.6, 1 + l.ordinal() * 0.25);
        kit.stage().sparkle(here.plus(0, top(l), 0), Particle.HEART, 3, 0.2, 0);
        pictures(l);
        int n = ++loved[l.ordinal()];
        int tap = ++taps;
        set.after(REST, () -> {
            if (taps != tap) {
                return; // somebody clicks away at them still
            }
            for (SkillLevel each : SkillLevel.values()) {
                if (offered(each)) {
                    button(each);
                }
            }
            if (offered(l)) {
                kit.stage().sound(here, "block.note_block.pling", 0.6, 1.5);
            }
        });
        set.after(STAYS, () -> {
            if (loved[l.ordinal()] == n) {
                forget(l);
            }
        });
    }

    private boolean offered(SkillLevel l) {
        return set.props().has(name(l) + ".why.0");
    }

    private void pictures(SkillLevel l) {
        List<Why> why = why(l);
        for (int i = 0; i < why.size(); i++) {
            set.props().grow(name(l) + ".why." + i, Prop.art(why.get(i).art(), place(l).plus(0, top(l) + PICTURES, 0))
                    .shift((i - (why.size() - 1) / 2.0) * 0.36, 0, 0).scale(why.get(i).scale()).upright().light(15));
        }
    }

    /** "Play this one", over the pictures; a tap on them is a tap on it. */
    private void button(SkillLevel l) {
        Spot here = place(l).plus(0, top(l) + PICTURES, 0);
        set.props().grow(name(l) + ".play", Prop.art("castle_play", here.plus(0, BUTTON, 0)).scale(0.5).upright().light(15));
        set.props().tap(name(l) + ".play.tap", here, BOX - 0.05, BUTTON + 0.55, key() + (PLAY + l.ordinal()));
    }

    private void forget(SkillLevel l) {
        loved[l.ordinal()]++;
        set.props().takeAll(name(l) + ".why.");
        set.props().take(name(l) + ".play");
        set.props().take(name(l) + ".play.tap");
    }
}
