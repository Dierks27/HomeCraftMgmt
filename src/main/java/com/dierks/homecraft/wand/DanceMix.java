package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Step;
import com.dierks.homecraft.wand.DancePhrase.Look;
import com.dierks.homecraft.wand.DancePhrase.Part;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

/**
 * Draws a dance out of a kind's box of moves ({@link DanceMoves}), a new one every time ("the same dance will wear thin
 * after two or three", the owner said). Pure: the same seed draws the same dance.
 *
 * <p><b>What a dance is.</b> It opens with a move the kind is known by. Then come moves without one coming twice, and
 * no two after one another that look alike. A funny big one is the last before the turn and the bow. About one dance in
 * {@link #SURPRISE} has a surprise in it. It is never one of the dances just seen ({@link DanceMemory}), it opens and
 * ends otherwise than the last one (and nearly always otherwise than the last two), and takes the moves that weren't in
 * those before any other. One that is wanded again in the middle dances on with new moves ({@link #more}).
 *
 * <p><b>All together.</b> Every {@link #ROUND} bars of the music there is one that several animals dance as one line
 * ({@link #together}). So no move of several bars ever goes over it. Whoever is at its first move, its big one or its
 * surprise then goes on with that.
 */
final class DanceMix {

    /** One dance in this many has a surprise. */
    static final int SURPRISE = 10;
    /** Every so many bars all do the same thing, */
    private static final int ROUND = 8;
    /** in this one of them. */
    private static final int LINE = 5;

    private DanceMix() {
    }

    /** A move with what one needs to know of it for a draw. */
    private record Card(DancePhrase phrase, Set<Look> looks, Set<Act> acts, double lively) {
        boolean differs(Card other) {
            for (Look look : looks) {
                if (look != Look.ACT && other.looks.contains(look)) {
                    return false;
                }
            }
            for (Act act : acts) {
                if (other.acts.contains(act)) {
                    return false;
                }
            }
            return true;
        }

        int length() {
            return phrase.length();
        }
    }

    /** All an animal can draw from. */
    private record Box(List<Card> cards, double middle) {
    }

    private static final Map<String, Box> BOXES = new ConcurrentHashMap<>();

    /** The moves that suit this animal: a cub never stands up, a chick is given no nod nobody would see. */
    static List<DancePhrase> box(String kind, boolean baby) {
        return DanceMoves.of(kind, baby).stream().filter(p -> p.suits(kind, baby)).toList();
    }

    private static Card card(DancePhrase p) {
        return new Card(p, p.looks(), p.acts(), p.lively());
    }

    private static Box cards(String kind, boolean baby) {
        return BOXES.computeIfAbsent(baby ? kind + "*" : kind, k -> {
            List<Card> cards = box(kind, baby).stream().map(DanceMix::card).toList();
            double[] lively = cards.stream().mapToDouble(Card::lively).sorted().toArray();
            return new Box(cards, lively[lively.length / 2]);
        });
    }

    /** A drawn dance, without its last bar. */
    record Drawn(List<DancePhrase> phrases) {
        Drawn {
            phrases = List.copyOf(phrases);
        }

        /** Every step of it, one to a tick. */
        List<Step> steps() {
            List<Step> out = new ArrayList<>();
            for (DancePhrase p : phrases) {
                for (int t = 0; t < p.length() * DanceFigure.BAR; t++) {
                    out.add(p.at(t));
                }
            }
            return out;
        }

        /** How many bars it has. */
        int bars() {
            return phrases.stream().mapToInt(DancePhrase::length).sum();
        }

        /** The move in bar {@code bar} (0: the first), or null. */
        DancePhrase in(long bar) {
            int at = begun(bar) - 1;
            return at < 0 || bar >= bars() ? null : phrases.get(at);
        }

        /** How many of its moves have begun when bar {@code bar} is on. */
        int begun(long bar) {
            int begins = 0;
            int many = 0;
            for (DancePhrase p : phrases) {
                if (begins > bar) {
                    break;
                }
                many++;
                begins += p.length();
            }
            return many;
        }

        boolean surprise() {
            return phrases.stream().anyMatch(p -> p.part() == Part.RARE);
        }

        @Override
        public String toString() {
            return String.join(", ", phrases.stream().map(DancePhrase::name).toList());
        }
    }

    // ---- all together ------------------------------------------------------------------------------------------------

    /** Whether this bar of the music is one for all together. */
    static boolean line(long bar) {
        return Math.floorMod(bar, (long) ROUND) == LINE;
    }

    private static DancePhrase line(String name, DanceFigure bar) {
        return new DancePhrase(name, Part.MOVE, List.of(bar));
    }

    /** What several animals do as one line: big and plain, so that one sees it is the same. Every kind can do these. */
    static final List<DancePhrase> LINES = List.of(
            line("all hop", DanceFigure.hops(0.24, 10)),
            line("all spin", DanceFigure.spin(1)),
            line("all to the side", DanceFigure.stepTouch(0.3)),
            line("all sway and hop", DanceFigure.hops(0.22, 20).and(DanceFigure.sway(0.2, 30))),
            line("all waddle", DanceFigure.waddle(30, 0.16, 1)),
            line("all tails", DanceFigure.behind(24, 0.09)));

    /**
     * Whether one leaves the move it would do now for a line: not its first, its last (the big one before the bow) or a
     * surprise, and nothing of several bars.
     *
     * @param dance what it dances
     * @param begun that is a new dance (and not one that goes on)
     * @param bar   the bar it is at
     */
    static boolean joins(Drawn dance, boolean begun, long bar) {
        DancePhrase now = dance.in(bar);
        return now != null && now.length() == 1 && now.part() != Part.RARE && !(begun && bar == 0) && bar < dance.bars() - 1;
    }

    /**
     * The move of the line: the one that looks least like what its dancers do just before and after it.
     *
     * @param turn   how many lines there were: another one each time
     * @param last   the one before, or null
     * @param beside their moves before and after; null for the last bar, that begins with a turn
     */
    static DancePhrase together(long turn, DancePhrase last, List<DancePhrase> beside) {
        DancePhrase best = null;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < LINES.size(); i++) {
            DancePhrase one = LINES.get((int) Math.floorMod(turn + i, (long) LINES.size()));
            int alike = 0;
            for (DancePhrase p : beside) {
                alike += p == null ? one.looks().contains(Look.ROUND) ? 1 : 0 : one.differs(p) ? 0 : 1;
            }
            if (!one.equals(last) && alike < least) {
                best = one;
                least = alike;
            }
        }
        return best;
    }

    /** What one that joins in the middle of a bar does until the next begins: it listens, and gets into it. */
    static final DanceFigure LISTENS = DanceFigure.nod(14, 1).and(DanceFigure.waddle(8, 0.04, 1));

    // ---- the draw ----------------------------------------------------------------------------------------------------

    /**
     * Draws a dance.
     *
     * @param kind  whose ({@code EntityType} name)
     * @param baby  a little one
     * @param seed  what decides everything here
     * @param first the bar of the music it begins with
     * @param bars  how many bars before the last one, the bow
     * @param mood  how the tune feels
     * @param seen  the dances this animal and this player saw last, the newest first
     */
    static Drawn draw(String kind, boolean baby, long seed, long first, int bars, DanceTune.Mood mood, List<Drawn> seen) {
        return more(kind, baby, seed, List.of(), first, bars, mood, seen);
    }

    /**
     * The rest of a dance that goes on longer: no move to open with, and none of what it has just done.
     *
     * @param done what it has danced and still will before {@code first}; empty for a new dance
     * @return only the new moves
     */
    static Drawn more(String kind, boolean baby, long seed, List<DancePhrase> done, long first, int bars,
                      DanceTune.Mood mood, List<Drawn> seen) {
        if (bars <= 0) {
            return new Drawn(List.of());
        }
        List<Card> had = done.stream().map(DanceMix::card).toList();
        RandomGenerator rng = new SplittableRandom(seed);
        boolean surprise = rng.nextInt(SURPRISE) == 0 && done.stream().noneMatch(p -> p.part() == Part.RARE)
                && (done.isEmpty() || bars > 3);
        // The rules leave plenty of dances for every length. Where a box is too small for all of them at once, the
        // surprise goes first, then what was seen, and the order of things last.
        for (int ease = 0; ease < 4; ease++) {
            for (int i = 0; i < 40; i++) {
                List<Card> cards = new Try(cards(kind, baby), rng, had, first, bars, mood, ease < 2 ? seen : List.of(),
                        surprise && ease < 1, ease < 3, ease < 1 && i < 30).draw();
                if (cards != null) {
                    Drawn drawn = new Drawn(cards.stream().map(Card::phrase).toList());
                    if (ease >= 2 || !seen.contains(drawn)) {
                        return drawn;
                    }
                }
            }
        }
        List<DancePhrase> plain = new ArrayList<>();
        while (plain.size() < bars) {
            plain.add(LINES.get(plain.size() % 3));
        }
        return new Drawn(plain);
    }

    /** One try at a dance: it can run into a corner, then there is another. */
    private record Try(Box box, RandomGenerator rng, List<Card> had, long first, int bars, DanceTune.Mood mood,
                       List<Drawn> seen, boolean surprise, boolean ordered, boolean fresh) {

        List<Card> draw() {
            Set<DancePhrase> last = seen.isEmpty() ? Set.of() : new HashSet<>(seen.getFirst().phrases());
            // what it has just done doesn't come again; for one that dances on and on that is the last few moves
            int recent = Math.min(had.size(), fresh ? box.cards.size() / 2 : 5);
            List<Card> out = new ArrayList<>(had.subList(had.size() - recent, had.size()));
            int before = out.size();
            int start = 0;
            if (had.isEmpty()) {
                Card open = opening(last);
                if (open == null) {
                    return null;
                }
                out.add(open);
                start = open.length();
            }
            Set<Card> used = new HashSet<>(out);
            // the big one before the bow, if there is a bar for it. The bow comes out of a turn, so it is no spin.
            int free = bars - start;
            Card big = free == 0 ? null : pick(box.cards.stream().filter(c -> c.phrase.part() == Part.BIG
                    && !c.looks.contains(Look.ROUND) && !last(c, true) && !used.contains(c) && c.length() <= free
                    && fits(c, bars - c.length()) && (!ordered || c.length() < free || c.differs(out.getLast())))
                    .toList(), last);
            if (big == null && free > 0) {
                return null;
            }
            int end = big == null ? bars : bars - big.length();
            Card rare = null;
            int rareAt = -1;
            if (surprise) {
                rare = pick(box.cards.stream().filter(c -> c.phrase.part() == Part.RARE && seen.stream().noneMatch(d ->
                        d.phrases().contains(c.phrase))).toList(), Set.of());
                for (int at = start; rare != null && at <= end - rare.length(); at++) {
                    rareAt = fits(rare, at) ? at : rareAt; // as late as may be
                }
                if (rareAt < 0) {
                    return null; // no room for it after this opening
                }
            }
            if (big != null) {
                used.add(big);
            }
            for (int at = start; at < end; at += out.getLast().length()) {
                int to = rareAt >= at ? rareAt : end;
                Card next = at == rareAt ? rare : middle(out, used, at, to, to == end ? big : rare, last);
                if (next == null || at == rareAt && ordered && !next.differs(out.getLast())) {
                    return null;
                }
                out.add(next);
                used.add(next);
            }
            if (big != null) {
                if (ordered && !big.differs(out.getLast())) {
                    return null;
                }
                out.add(big);
            }
            return out.subList(before, out.size());
        }

        /** The move it begins with. */
        private Card opening(Set<DancePhrase> last) {
            return pick(box.cards.stream().filter(c -> c.phrase.part() == Part.OPEN && !last(c, false)
                    && c.length() <= Math.max(1, bars - 1) && fits(c, 0)).toList(), last);
        }

        /** The next move, before bar {@code to}, where {@code then} comes. */
        private Card middle(List<Card> out, Set<Card> used, int at, int to, Card then, Set<DancePhrase> last) {
            Card before = out.getLast();
            for (boolean again : new boolean[]{false, true}) {
                Card next = pick(box.cards.stream().filter(c -> c.phrase.part() != Part.RARE && !used.contains(c)
                        && c.length() <= to - at && fits(c, at) && (!ordered || c.differs(before)
                        && (at + c.length() < to || then == null || c.differs(then)))).toList(), last);
                if (next != null || again || used.size() < box.cards.size() * 2 / 3) {
                    return next;
                }
                // a very long dance has had them all: from the top, but not with what was there just now
                used.clear();
                used.addAll(out.subList(Math.max(0, out.size() - 5), out.size()));
                if (then != null) {
                    used.add(then);
                }
            }
            return null;
        }

        /** Whether one of the last two dances opened (or ended) with it: this one does otherwise. */
        private boolean last(Card c, boolean end) {
            for (Drawn d : seen.subList(0, Math.min(fresh ? 2 : 1, seen.size()))) {
                if (!d.phrases().isEmpty() && c.phrase.equals(end ? d.phrases().getLast() : d.phrases().getFirst())) {
                    return true;
                }
            }
            return false;
        }

        /** Whether it leaves the bars alone in which all dance one move. */
        private boolean fits(Card c, int at) {
            for (int bar = 0; c.length() > 1 && bar < c.length(); bar++) {
                if (line(first + at + bar)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * One of them: none that was in the last dance if that can be, rather one that wasn't in the one before either,
         * and rather one that goes with the tune.
         */
        private Card pick(List<Card> from, Set<DancePhrase> last) {
            int all = 0;
            for (Card c : from) {
                all += weight(c, last);
            }
            if (all == 0) {
                return null;
            }
            int at = rng.nextInt(all);
            for (Card c : from) {
                at -= weight(c, last);
                if (at < 0) {
                    return c;
                }
            }
            return null;
        }

        private int weight(Card c, Set<DancePhrase> last) {
            int often = last.contains(c.phrase) ? fresh ? 0 : 1
                    : seen.size() > 1 && seen.get(1).phrases().contains(c.phrase) ? 1 : 12;
            return often * (c.lively > box.middle == mood.soft() ? 2 : 3);
        }
    }
}
