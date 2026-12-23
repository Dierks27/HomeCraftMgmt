package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.trial.Tier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The Dropper's tier table (EVENTS-DROPPER-SPEC §B.1.3) and the arithmetic every other part shares:
 * how deep a level drops, where its layers go, how big its openings and pools are, how much room the
 * witness keeps, how many input changes it may make, how late and how sloppy the pilots are, which
 * templates and lights it gets; the mix a slot is set to; the reference time and the shortest time.
 *
 * <p>Why a table and not tuned constants spread through the planner: the planner, the validator
 * and the tests must agree on every number, and a test pins the relations the proof leans on (an
 * opening always fits the hitbox and its clearance; the clearance is more than one tick of sideways
 * travel; Easy is walk-only).
 *
 * <p>Heights are in blocks below the ledge top ("depth"). A layer's depth is where its plate's top
 * is, so its block row is {@code depth + 1} below the ledge top. The Long Drop (X) and the line kinds
 * write their layer spacing in walk-off ticks instead and {@link DropSim#depthAfter} turns them into depths.
 *
 * <p><b>Two families of level.</b> E, M, H and X are <i>aimed</i>: whoever falls looks at the next
 * opening and steers for its middle, and the proof's pilots do the same. P, S, G, T, Z, L and N are
 * <i>line</i> kinds ({@link Level#line}): their holes follow a drawn line that keeps moving from plate to
 * plate, too far to be made by aiming at one hole after the other, so their pilots follow the line
 * ({@link LinePilot}). They stand in the wide shafts only ({@link DropperGeometry#wide}).
 */
public final class DropRules {

    /**
     * A level's kind: one letter of a mix. E, M and H space their layers in blocks; X, the Long
     * Drop, in ticks ({@link #tickGaps}: its first/gap columns are walk-off ticks, so its eight plates
     * arrive at one beat, 0.3 s apart, all the way down a 128-block fall). The line kinds keep one fixed
     * beat too, and each has something of its own to look at or to do: Picture (plates cut into a
     * snowflake, a flower, a star or a heart), Swirl (round and round, always the same way), Giant Steps
     * (few holes, far apart), Tube (a narrow shaft), Zigzag, the Well (the longest one) and Needle (the
     * smallest holes).
     */
    public enum Level {
        //    letter drop layers firstMin firstMax gapMin gapMax minOpen tube  changes before delays        aim  pool lights tickGaps decoys decoyChance minOffset
        EASY('E', 32, 2, 12, 14, 9, 11, 5, 0.6, 1, 1, new int[]{0, 3, 5}, 10, 11, 2, false, 1, 0, 0,
                List.of(LayerKit.Template.PLATE, LayerKit.Template.RING)),
        MEDIUM('M', 40, 3, 11, 13, 8, 10, 3, 0.4, 2, 2, new int[]{0, 2, 4}, 10, 7, 1, false, 1, 0, 0,
                List.of(LayerKit.Template.PLATE, LayerKit.Template.RING, LayerKit.Template.BARS,
                        LayerKit.Template.CROSS, LayerKit.Template.TWIN)),
        HARD('H', 48, 4, 10, 12, 7, 9, 2, 0.25, 4, 0, new int[]{0, 1, 2}, 5, 5, 0, false, 1, 0, 0.4,
                List.of(LayerKit.Template.PLATE, LayerKit.Template.RING, LayerKit.Template.BARS,
                        LayerKit.Template.CROSS, LayerKit.Template.TWIN, LayerKit.Template.CHECKER,
                        LayerKit.Template.DECOY)),
        EXTREME('X', 128, 8, 18, 19, 6, 7, 2, 0.25, 5, 0, new int[]{0, 1, 2}, 5, 6, 0, true, 2, 0.5, 0.5,
                List.of(LayerKit.Template.PLATE, LayerKit.Template.RING, LayerKit.Template.BARS,
                        LayerKit.Template.CROSS, LayerKit.Template.CHECKER, LayerKit.Template.DECOY)),
        //      letter drop plates first beat opening tube pool meanMove minOffset turnMin turnMax side
        PICTURE('P', 54, 4, 16, 7, 3, 0.3, 10, 0.80, 0.40, 6, 14, 15, LayerKit.Template.PICTURE),
        SWIRL('S', 94, 6, 18, 7, 3, 0.3, 9, 0.90, 0.50, 7, 10, 15, LayerKit.Template.PLATE),
        GIANT('G', 88, 4, 18, 10, 4, 0.3, 8, 1.40, 1.00, 10, 24, 15, LayerKit.Template.PLATE),
        TUBE('T', 152, 12, 18, 5, 4, 0.3, 7, 0.60, 0.25, 8, 18, 9, LayerKit.Template.PLATE),
        ZIGZAG('Z', 140, 8, 18, 7, 3, 0.3, 7, 1.05, 0.50, 8, 18, 15, LayerKit.Template.PLATE),
        WELL('L', 160, 12, 18, 5, 3, 0.3, 6, 0.65, 0.25, 8, 18, 15, LayerKit.Template.PLATE),
        NEEDLE('N', 140, 8, 18, 7, 2, 0.25, 5, 0.65, 0.30, 10, 22, 15, LayerKit.Template.PLATE);

        private final char letter;
        private final int drop;
        private final int layers;
        private final int firstMin;
        private final int firstMax;
        private final int gapMin;
        private final int gapMax;
        private final int minOpening;
        private final double tube;
        private final int maxChanges;
        private final int changesBefore;
        private final int[] delays;
        private final double aimError;
        private final int pool;
        private final int litLayers;
        private final boolean tickGaps;
        private final int decoys;
        private final double decoyChance;
        private final double minOffset;
        private final List<LayerKit.Template> templates;
        private final boolean line;
        private final double meanMove;
        private final int turnMin;
        private final int turnMax;
        private final int side;

        /** An aimed kind (E, M, H, X): no line, and the whole of a wide shaft when it stands in one. */
        Level(char letter, int drop, int layers, int firstMin, int firstMax, int gapMin, int gapMax, int minOpening,
              double tube, int maxChanges, int changesBefore, int[] delays, double aimError, int pool,
              int litLayers, boolean tickGaps, int decoys, double decoyChance, double minOffset,
              List<LayerKit.Template> templates) {
            this(letter, drop, layers, firstMin, firstMax, gapMin, gapMax, minOpening, tube, maxChanges,
                    changesBefore, delays, aimError, pool, litLayers, tickGaps, decoys, decoyChance, minOffset,
                    templates, false, 0, 0, 0, DropperGeometry.WIDE);
        }

        /**
         * A line kind: its plates come every {@code beat} walk-off ticks from the {@code first} (or the
         * tick before it), nothing is lit, no hole is false, and its keys change as often as the line
         * needs, up to {@link #LINE_CHANGES} times, anywhere on the way down.
         */
        Level(char letter, int drop, int layers, int first, int beat, int minOpening, double tube, int pool,
              double meanMove, double minOffset, int turnMin, int turnMax, int side, LayerKit.Template template) {
            this(letter, drop, layers, first - 1, first, beat, beat, minOpening, tube, LINE_CHANGES, 0,
                    new int[]{0, 1}, 5, pool, 0, true, 0, 0, minOffset, List.of(template), true, meanMove, turnMin,
                    turnMax, side);
        }

        Level(char letter, int drop, int layers, int firstMin, int firstMax, int gapMin, int gapMax, int minOpening,
              double tube, int maxChanges, int changesBefore, int[] delays, double aimError, int pool,
              int litLayers, boolean tickGaps, int decoys, double decoyChance, double minOffset,
              List<LayerKit.Template> templates, boolean line, double meanMove, int turnMin, int turnMax, int side) {
            this.letter = letter;
            this.drop = drop;
            this.layers = layers;
            this.firstMin = firstMin;
            this.firstMax = firstMax;
            this.gapMin = gapMin;
            this.gapMax = gapMax;
            this.minOpening = minOpening;
            this.tube = tube;
            this.maxChanges = maxChanges;
            this.changesBefore = changesBefore;
            this.delays = delays;
            this.aimError = aimError;
            this.pool = pool;
            this.litLayers = litLayers;
            this.tickGaps = tickGaps;
            this.decoys = decoys;
            this.decoyChance = decoyChance;
            this.minOffset = minOffset;
            this.templates = templates;
            this.line = line;
            this.meanMove = meanMove;
            this.turnMin = turnMin;
            this.turnMax = turnMax;
            this.side = side;
        }

        /** Its letter in a mix. */
        public char letter() {
            return letter;
        }

        /** Blocks from the ledge top down to the water: 32, 40, 48, 128; the Well's 160 is the deepest. */
        public int drop() {
            return drop;
        }

        /** How many obstacle layers: 2, 3, 4, 8; 4 to 12 for the line kinds. */
        public int layers() {
            return layers;
        }

        /**
         * The first layer's depth below the ledge top, lowest and highest: blocks, or walk-off ticks
         * when {@link #tickGaps} is set.
         */
        public int firstMin() {
            return firstMin;
        }

        public int firstMax() {
            return firstMax;
        }

        /** The spacing between layers, lowest and highest: blocks, or ticks when {@link #tickGaps} is set. */
        public int gapMin() {
            return gapMin;
        }

        public int gapMax() {
            return gapMax;
        }

        /** The smallest path opening, in blocks a side: 5, 3, 2, 2; Needle's 2, Giant Steps' and Tube's 4, else 3. */
        public int minOpening() {
            return minOpening;
        }

        /** The clearance r the witness keeps from every obstacle: 0.6, 0.4, 0.25, 0.25; 0.3 for a line (Needle 0.25). */
        public double tube() {
            return tube;
        }

        /** The most input changes the witness may make: 1, 2, 4, 5; {@link #LINE_CHANGES} for a line. */
        public int maxChanges() {
            return maxChanges;
        }

        /**
         * Every change must come before the feet reach this layer (1-based): 1 for Easy, 2 for
         * Medium; 0 for every other kind, whose changes may come anywhere.
         */
        public int changesBefore() {
            return changesBefore;
        }

        /** The pilots' reaction delays, in ticks. */
        public int[] delays() {
            return delays.clone();
        }

        /** The sloppy pilots' constant aim error, in degrees. */
        public double aimError() {
            return aimError;
        }

        /**
         * The pool's size a side: 11, 7, 5, 6; 5 to 10 for the line kinds. With {@link #drop} it is how a
         * course's letter is read back ({@link DropMarks#mix}): no two kinds share the pair.
         */
        public int pool() {
            return pool;
        }

        /** How many layers, from the top, get guide lights round the path opening: 2 (all), 1, 0, 0. */
        public int litLayers() {
            return litLayers;
        }

        /**
         * Whether {@link #firstMin}/{@link #firstMax} and {@link #gapMin}/{@link #gapMax} are walk-off
         * ticks rather than blocks ({@link DropSim#depthAfter} maps them): the Long Drop and the line
         * kinds, so their plates come at one beat however fast the fall has got.
         */
        public boolean tickGaps() {
            return tickGaps;
        }

        /** How many false holes a DECOY layer tries for: 1, 1, 1, 2; a line kind has none. */
        public int decoys() {
            return decoys;
        }

        /**
         * The chance a layer that isn't the last is DECOY before the plain template draw: 0 for E, M
         * and H (DECOY is one of H's templates, drawn like the others), 0.5 for the Long Drop.
         */
        public double decoyChance() {
            return decoyChance;
        }

        /**
         * How far apart, in blocks, consecutive witness crossings must be for the planner to keep a
         * drawn program (0: no rule): 0.5 for the Long Drop, so its hole line keeps sliding sideways
         * all the way down, 0.4 for Hard, 0.25 to 1 for the line kinds. The planner's rule only, never
         * the validator's: the straight fallback stays provable.
         */
        public double minOffset() {
            return minOffset;
        }

        /** The layer templates it may draw. */
        public List<LayerKit.Template> templates() {
            return templates;
        }

        /**
         * Whether its holes follow a drawn line ({@link DropperPlanner} draws the line first, and
         * {@link LinePilot} proves it) rather than being aimed at one by one.
         */
        public boolean line() {
            return line;
        }

        /** A line kind's crossings are at least this far apart on average, in blocks; 0 for the others. */
        public double meanMove() {
            return meanMove;
        }

        /** How long a line kind's drawn line holds one key, in ticks: the shortest... */
        public int turnMin() {
            return turnMin;
        }

        /** ...and the longest. */
        public int turnMax() {
            return turnMax;
        }

        /** Its shaft's inside, a side, in a wide half: 15, Tube's 9. A narrow half's shafts are all 11. */
        public int side() {
            return side;
        }

        /** Whether the pool is the whole floor of a shaft {@code inside} blocks a side: no rim (Easy, narrow). */
        public boolean wholeFloor(int inside) {
            return pool >= inside;
        }

        /** The opening the path gets: the tier's minimum, and never less than the hitbox plus 2r. */
        public int opening() {
            return Math.max(minOpening, (int) Math.ceil(DropSim.WIDTH + 2 * tube - 1e-9));
        }

        /** The walk-off fall time to the water, in ticks: 32, 37, 40, 71; 43 to 82 for the line kinds. */
        public int fallTicks() {
            return DropSim.fallTicks(drop);
        }

        /** The deepest a layer may be: the water, less the clear air above it, less the plate. */
        public int deepestLayer() {
            return drop - DropperGeometry.CLEAR_AIR - 1;
        }

        /**
         * The deepest layer the planner can draw, in blocks: the latest first layer plus the widest
         * gaps, turned from ticks into blocks for a {@link #tickGaps} tier. Never deeper than
         * {@link #deepestLayer} (a test pins it).
         */
        public int deepestDraw() {
            int deepest = firstMax + (layers - 1) * gapMax;
            return tickGaps ? DropSim.depthAfter(deepest) : deepest;
        }

        /** The level whose letter is {@code c} (any case), or {@code null}. */
        public static Level of(char c) {
            char u = Character.toUpperCase(c);
            for (Level l : values()) {
                if (l.letter == u) {
                    return l;
                }
            }
            return null;
        }
    }

    /** The most input changes a line kind's witness may make. */
    public static final int LINE_CHANGES = 14;
    /** The most levels a Dropper has: five rows of five wide shafts. */
    public static final int MAX_LEVELS = 25;
    /** The fewest blocks between a ledge and its pool (DropperLayout's rule). */
    public static final int MIN_DROP = 24;
    /** Per level on top of the fall: landing, the hop and a look round (ms). */
    public static final long LEVEL_EXTRA_MS = 1_500;
    /** Per hop between levels (ms). */
    public static final long HOP_MS = 250;

    /** Every kind's letter, in the table's order. */
    private static final String LETTERS = Arrays.stream(Level.values()).map(l -> String.valueOf(l.letter()))
            .collect(Collectors.joining());
    private static final Pattern MIX = Pattern.compile("[" + LETTERS + "]{1," + MAX_LEVELS + "}");
    /** The mix named as the example where a slot doesn't give its own: the narrow Dropper's. */
    private static final String EXAMPLE = "EEMHX";

    private DropRules() {
    }

    /** The mix in upper case, trimmed; "" for none. */
    public static String normalise(String mix) {
        return mix == null ? "" : mix.trim().toUpperCase(Locale.ROOT);
    }

    /** Why {@code mix} can't be a Dropper's mix, or {@code null} when it can: 1 to 25 of the kinds' letters. */
    public static String mixProblem(String mix) {
        return MIX.matcher(normalise(mix)).matches() ? null
                : mixWords(MAX_LEVELS, words(List.of(Level.values())), EXAMPLE);
    }

    /**
     * Why {@code mix} can't be the mix of a slot with {@code plots} levels whose halves are {@code halfSizeX}
     * wide and {@code halfSizeY} tall, or {@code null} when it can: the letters, at most {@code plots} of
     * them, and every letter's shaft fitting the half. So a letter that can't stand there is refused at the
     * command, not at build time: a line kind in a narrow half ("a P level needs the wide shafts"), and any
     * kind in a half too short for it ({@link DropperGeometry#minSizeY}: "an X level needs a half at least
     * 141 tall (this one is 64): X is for the Dropper"). A mix that isn't one is told the letters this
     * half takes ({@link #letters}) and the slot's own {@code example}.
     */
    public static String mixProblem(String mix, int plots, int halfSizeX, int halfSizeY, String example) {
        String m = normalise(mix);
        if (mixProblem(m) != null || m.length() > plots) {
            return mixWords(plots, letters(halfSizeX, halfSizeY), example);
        }
        for (Level l : levels(m)) {
            if (l.line() && !DropperGeometry.wide(halfSizeX)) {
                return article(l) + " level needs the wide shafts";
            }
            int need = DropperGeometry.minSizeY(l);
            if (need > halfSizeY) {
                return article(l) + " level needs a half at least " + need + " tall (this one is " + halfSizeY
                        + ")" + (l == Level.EXTREME ? ": X is for the Dropper" : "");
            }
        }
        return null;
    }

    /**
     * The letters a half {@code halfSizeX} wide and {@code halfSizeY} tall takes, as an admin reads them: "E,
     * M and H" in the 64-tall Easy Dropper's, "E, M, H and X" in the Dropper's 144-tall one, every letter in a
     * wide half tall enough. So the mix command never offers a letter it would then refuse.
     */
    public static String letters(int halfSizeX, int halfSizeY) {
        List<Level> can = new ArrayList<>();
        for (Level l : Level.values()) {
            if ((!l.line() || DropperGeometry.wide(halfSizeX)) && DropperGeometry.minSizeY(l) <= halfSizeY) {
                can.add(l);
            }
        }
        return words(can);
    }

    /** "E, M, H and X". */
    private static String words(List<Level> levels) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < levels.size(); i++) {
            sb.append(i == 0 ? "" : i == levels.size() - 1 ? " and " : ", ").append(levels.get(i).letter());
        }
        return sb.toString();
    }

    /** "an X", "a P": a letter with the article its name takes. */
    private static String article(Level l) {
        return ("EFHILMNORSX".indexOf(l.letter()) >= 0 ? "an " : "a ") + l.letter();
    }

    private static String mixWords(int most, String letters, String example) {
        return "a dropper mix is 1-" + most + " of " + letters + " (like " + example + ")";
    }

    /** The levels of a mix, in order; empty when it isn't one. */
    public static List<Level> levels(String mix) {
        List<Level> out = new ArrayList<>();
        if (mixProblem(mix) != null) {
            return out;
        }
        for (char c : normalise(mix).toCharArray()) {
            out.add(Level.of(c));
        }
        return out;
    }

    /**
     * The row's tier: the rounded mean of the letters (E = 1, M = 2, H = 3; a half rounds up), so
     * EEE is easy and EEMMH medium; a mix with any other kind in it (the Long Drop, or one that follows a
     * line) is hard, whatever the rest. It drives the star factors and the first-clear reward (hard, never
     * {@link Tier#EXTREME}: that tier has no star factors of its own).
     */
    public static Tier tier(String mix) {
        List<Level> levels = levels(mix);
        if (levels.isEmpty()) {
            return Tier.EASY;
        }
        int sum = 0;
        for (Level l : levels) {
            switch (l) {
                case EASY -> sum += 1;
                case MEDIUM -> sum += 2;
                case HARD -> sum += 3;
                default -> {
                    return Tier.HARD;
                }
            }
        }
        long mean = Math.round((double) sum / levels.size());
        return mean <= 1 ? Tier.EASY : mean == 2 ? Tier.MEDIUM : Tier.HARD;
    }

    /**
     * Whether three stars on a course of {@code mix} ask for a run without a bonk, whatever its time: the
     * small hard mixes it was made for, at most five levels, all of them E, M, H or X. On a longer
     * course, or one with a line kind in it, a bonk only costs its time.
     */
    public static boolean cleanForGold(String mix) {
        List<Level> levels = levels(mix);
        return !levels.isEmpty() && levels.size() <= DropperGeometry.PER_ROW
                && levels.stream().noneMatch(Level::line) && tier(mix) == Tier.HARD;
    }

    /**
     * The reference time: per level its walk-off fall and {@link #LEVEL_EXTRA_MS}, and a hop between
     * levels. EEE is 9.8 s, EEMMH 17.4 s and EEMHX 19.1 s (§B.1.8).
     */
    public static long refMs(String mix) {
        List<Level> levels = levels(mix);
        long ms = 0;
        for (Level l : levels) {
            ms += l.fallTicks() * 50L + LEVEL_EXTRA_MS;
        }
        return ms + Math.max(0, levels.size() - 1) * HOP_MS;
    }

    /**
     * The shortest time a run can honestly take: 90% of the walk-off falls, since nobody falls faster
     * than gravity (§B.1.7's {@code minSeconds}), whole seconds, rounded down.
     */
    public static int minSeconds(String mix) {
        long ticks = 0;
        for (Level l : levels(mix)) {
            ticks += l.fallTicks();
        }
        return (int) Math.floor(0.9 * ticks * 0.05);
    }
}
