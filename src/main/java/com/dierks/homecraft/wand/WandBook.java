package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.Spell.Quest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * One player's spell book: the spells they have learned, how far they are with the quest for the next one, and the
 * spell their wand casts. Pure: {@link WandDao} keeps it ({@code player_counters}, under {@value #PREFIX}), and
 * {@link WandService} holds one for each player who has a wand in their hands.
 *
 * <p><b>A spell known from the start that came later</b> ({@link #ADDED}) is everybody's at once, so nothing would ever
 * tell a player that it is there: it is shown to each of them one time ({@link #surprise}), and its learned mark is
 * what says that it was.
 *
 * <p><b>The Spell School</b> is one quest at a time, in the catalog's order ({@link Spell}): the {@link #next} spell is
 * the first one not learned yet (leaving out any switched off), and only its quest counts. A spell learned out of turn
 * (an admin's {@code /hcm wand unlock}) just stops being next. A quest that asks for a spell that is switched off can't
 * be done, so the spell behind it is learned at once ({@link #settle}).
 */
public final class WandBook {

    /** Everything of the wand in {@code player_counters} starts with this. */
    public static final String PREFIX = "wand:";
    /** The chosen spell's {@link Spell#number()}. */
    public static final String SELECTED = PREFIX + "spell";

    /** The spells known from the start that weren't there from the start of the wand. */
    static final List<Spell> ADDED = List.of(Spell.DANCE);

    /** A learned spell's mark (1). */
    public static String learnedKey(Spell spell) {
        return PREFIX + "learned:" + spell.id();
    }

    /** How far the quest for {@code spell} has got. */
    public static String questKey(Spell spell) {
        return PREFIX + "quest:" + spell.id();
    }

    /**
     * What counting something toward the next spell's quest came to.
     *
     * @param spell    the spell the quest is for
     * @param progress how far it is now (never over the goal)
     * @param learned  whether that finished it: the spell is learned
     */
    public record Credit(Spell spell, int progress, boolean learned) {
    }

    private final EnumSet<Spell> learned = EnumSet.noneOf(Spell.class);
    /** The {@link #ADDED} spells this player has met. */
    private final EnumSet<Spell> met = EnumSet.noneOf(Spell.class);
    private final EnumMap<Spell, Integer> progress = new EnumMap<>(Spell.class);
    private Spell selected;

    /** A new player's book: the starting spells, the first of them chosen. */
    public WandBook() {
        learned.addAll(Spell.starters());
    }

    /** A book read back from its counters (anything it doesn't know is left alone). */
    public static WandBook of(Map<String, Long> counters) {
        WandBook book = new WandBook();
        if (counters == null) {
            return book;
        }
        for (Spell s : Spell.values()) {
            Long mark = counters.get(learnedKey(s));
            if (mark != null && mark > 0) {
                book.learned.add(s);
                book.met.add(s);
            }
            Long done = counters.get(questKey(s));
            if (done != null && done > 0 && s.quest() != null) {
                book.progress.put(s, (int) Math.min(s.quest().goal(), done));
            }
        }
        Long chosen = counters.get(SELECTED);
        book.selected = chosen == null ? null : Spell.byNumber(chosen);
        return book;
    }

    /** A spell that is this player's and that they have never been shown, or null. */
    public Spell surprise(Predicate<Spell> on) {
        for (Spell s : ADDED) {
            if (!met.contains(s) && on.test(s)) {
                return s;
            }
        }
        return null;
    }

    /** {@code spell} was shown to them, or they found it themselves; true the first time. */
    public boolean meet(Spell spell) {
        return ADDED.contains(spell) && met.add(spell);
    }

    /** Whether {@code spell} is learned (a starting spell always is). */
    public boolean knows(Spell spell) {
        return spell != null && learned.contains(spell);
    }

    /** The spells to choose from: learned and switched on, in the catalog's order. */
    public List<Spell> known(Predicate<Spell> on) {
        List<Spell> out = new ArrayList<>();
        for (Spell s : Spell.values()) {
            if (learned.contains(s) && on.test(s)) {
                out.add(s);
            }
        }
        return out;
    }

    /** The spell the wand casts: the chosen one while it is learned and on, else the first that is; null for none. */
    public Spell selected(Predicate<Spell> on) {
        if (selected != null && learned.contains(selected) && on.test(selected)) {
            return selected;
        }
        List<Spell> known = known(on);
        return known.isEmpty() ? null : known.getFirst();
    }

    /** Choose {@code spell}; false (nothing changed) when it isn't learned. */
    public boolean select(Spell spell) {
        if (!knows(spell)) {
            return false;
        }
        selected = spell;
        return true;
    }

    /** The spell after (or before, {@code dir} below 0) the chosen one among those to choose from, round and round. */
    public Spell cycle(int dir, Predicate<Spell> on) {
        List<Spell> known = known(on);
        if (known.isEmpty()) {
            return null;
        }
        int at = known.indexOf(selected(on));
        return known.get(Math.floorMod(at + (dir < 0 ? -1 : 1), known.size()));
    }

    /** The spell being learned now: the first not learned yet that is switched on, or null when all are. */
    public Spell next(Predicate<Spell> on) {
        for (Spell s : Spell.values()) {
            if (!learned.contains(s) && on.test(s)) {
                return s;
            }
        }
        return null;
    }

    /** How far the quest for {@code spell} has got (0 to its goal). */
    public int progress(Spell spell) {
        if (spell == null || spell.quest() == null) {
            return 0;
        }
        if (learned.contains(spell)) {
            return spell.quest().goal();
        }
        return progress.getOrDefault(spell, 0);
    }

    /** Mark {@code spell} learned; false when it already was. */
    public boolean learn(Spell spell) {
        if (spell == null || !learned.add(spell)) {
            return false;
        }
        progress.remove(spell);
        return true;
    }

    /**
     * Something a quest could count happened: {@code by} of {@code kind} (for {@link Quest.Kind#CAST}, of the spell
     * {@code cast}). Only the next spell's quest counts, and only when it asks for exactly this.
     *
     * @return what it came to, or null when it counted toward nothing
     */
    public Credit credit(Quest.Kind kind, Spell cast, int by, Predicate<Spell> on) {
        Spell next = next(on);
        if (next == null || by <= 0) {
            return null;
        }
        Quest q = next.quest();
        if (q == null || q.kind() != kind) {
            return null;
        }
        if (kind == Quest.Kind.CAST && (cast == null || !cast.id().equals(q.spell()))) {
            return null;
        }
        int now = Math.min(q.goal(), progress.getOrDefault(next, 0) + by);
        if (now >= q.goal()) {
            learn(next);
            return new Credit(next, q.goal(), true);
        }
        progress.put(next, now);
        return new Credit(next, now, false);
    }

    /**
     * Learn every next spell whose quest can't be done because the spell it asks for is switched off, one after
     * another, until the next one can be worked for (or all are learned).
     *
     * @return the spells this learned, in order (usually none)
     */
    public List<Spell> settle(Predicate<Spell> on) {
        List<Spell> out = new ArrayList<>();
        for (Spell next = next(on); next != null; next = next(on)) {
            Quest q = next.quest();
            Spell asked = q != null && q.kind() == Quest.Kind.CAST ? Spell.byId(q.spell()) : null;
            if (q != null && (q.kind() != Quest.Kind.CAST || (asked != null && on.test(asked)))) {
                break;
            }
            learn(next);
            out.add(next);
        }
        return out;
    }

    /** Every spell learned, in order (the starting ones too). */
    public List<Spell> learned() {
        return new ArrayList<>(learned);
    }
}
