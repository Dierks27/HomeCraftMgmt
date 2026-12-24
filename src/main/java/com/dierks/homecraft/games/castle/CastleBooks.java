package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleBook.Chapter;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;

import java.util.List;

/**
 * An open book on a stand beside each game and one inside the gate: a tap opens the {@link CastleBook} on the screen, by a game
 * on that game's chapter. It is only shown: nobody is given a book, and whoever taps it by accident closes it again and stands
 * where they stood.
 *
 * <p>The stands take no room on the floor (nobody bumps into one). The planner has their places ({@code book_*}), out of
 * everybody's way and clear of anything else to tap.
 */
final class CastleBooks implements CastleRoom {

    /** The key of a tap on one: its number in {@link #STANDS}. */
    static final String BOOK = "book:";
    /** The book lies so high on its stand, and so far aslant (degrees). */
    private static final double LEDGE = 0.72;
    private static final float SLANT = 32;
    /** What a tap lands on: as wide as the book, and a little higher. */
    static final double WIDE = 0.95;
    static final double HIGH = 1.2;
    private static final double WORDS = 1.28;

    /** A book: its place in the plan, and the chapter it is open at ({@code null}: the list of them all). */
    record Stand(String spot, Chapter opens) {
    }

    static final List<Stand> STANDS = List.of(new Stand("book_hall", null), new Stand("book_ball", Chapter.DANCE),
            new Stand("book_tea", Chapter.TEA), new Stand("book_tiara", Chapter.CROWN));

    private final CastleKit kit;
    private final CastleSet set;

    CastleBooks(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        kit.taps().answer(BOOK, tap -> {
            if (tap.number() >= 0 && tap.number() < STANDS.size()) {
                kit.stage().sound(tap.player(), "item.book.page_turn", 1, 1.1);
                kit.screens().read(tap.player(), STANDS.get(tap.number()).opens());
            }
        });
    }

    /** A book is there while somebody is in its room or this near, and can be tapped by whoever is quite near: a quiet room costs nothing. */
    static final double FAR = 10;
    static final double NEAR = 7;

    @Override
    public void second() {
        for (int n = 0; n < STANDS.size(); n++) {
            String name = STANDS.get(n).spot();
            Spot at = kit.site().spot(name);
            if (kit.nearest(at, FAR) == null && kit.visitors(kit.site().area(at.x(), at.y(), at.z())).isEmpty()) {
                set.props().takeAll(name);
                continue;
            }
            set.props().put(name + ".stand", Prop.art("castle_reading_stand", at).light(14));
            set.props().put(name, Prop.art("castle_rules", new Spot(at.x(), at.y() + LEDGE, at.z(), at.yaw(), SLANT)).scale(0.9).light(15));
            if (kit.nearest(at, NEAR) != null) {
                set.props().tap(name + ".tap", at, WIDE, HIGH, BOOK + n);
                set.props().say(name + ".word", at.plus(0, WORDS, 0), CastleText.BOOK, 0.55);
            } else {
                set.props().take(name + ".tap");
                set.props().take(name + ".word");
            }
        }
    }
}
