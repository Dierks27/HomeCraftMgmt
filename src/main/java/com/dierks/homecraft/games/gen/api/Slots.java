package com.dierks.homecraft.games.gen.api;

import com.dierks.homecraft.games.TokenBalance;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The generated courses, fixed in code (GEN-SPEC §1.1, §2.2; the weekly addendum §2 for the ids).
 *
 * <p>A slot is one generated course with a fixed id, which is also its {@code /hcm play} id, its
 * {@code game_courses} row id and its board name. Config can tune a slot or switch it off
 * ({@code games.fresh.slots.<id>}), but never add one: every id here is reserved from the day it
 * ships ({@link #RESERVED}), so no hand-built course can ever take one, and the half sizes are the
 * generators' own, so a config typo can't make a course that doesn't fit its area.
 *
 * <p>The constants keep their first names ({@code DAILY_GOLF}, {@code DAILY}...) so every package
 * written against them still compiles; their ids are the Fresh Courses ones ({@code fresh_golf},
 * {@code fresh_courses}...), and so are the names players read. Golf's name follows the cadence
 * ("Golf of the Week" / "Golf of the Day"): {@link GenCopy#slotName}.
 */
public final class Slots {

    /** The game's id and the play id of its screen (Fresh Courses). */
    public static final String DAILY = "fresh_courses";
    /**
     * The play id of the parkour level picker. Not {@code fresh_parkour}: that is the middle
     * parkour course itself.
     */
    public static final String DAILY_PARKOUR = "fresh_parkour_tiers";

    /** Generator ids ({@link Planner#id()}). */
    public static final String PARKOUR = "parkour";
    public static final String RINGS = "rings";
    public static final String GOLF = "golf";
    public static final String BOAT = "boat";
    /** The Dropper (EVENTS-DROPPER-SPEC §B.1.2): a {@code trials} row of kind {@code dropper}, set by a mix. */
    public static final String DROPPER = "dropper";

    /** The course games a slot's row belongs to. */
    public static final String GAME_TRIALS = "trials";
    public static final String GAME_GOLF = "golf";

    /**
     * The blocks between a slot's half A and half B, along +X, in 0.35.0: 2 chunks, so the spare half
     * (where the next course is built) is in plain sight of the live one. A claim written without a
     * gap was made with it ({@code Regions.claimGap}).
     */
    public static final int LEGACY_HALF_GAP = 32;
    /**
     * The gap that keeps a slot's spare half out of its live half's sight at every view distance
     * (LAYOUT-SPEC §1.2): {@link Sight#GAP}, 576 blocks (36 chunk columns).
     */
    public static final int SIGHT_HALF_GAP = Sight.GAP;
    /**
     * The gap a slot or Classics slot has when its config names none
     * ({@code games.fresh.slots.<id>.half_gap}): {@link #SIGHT_HALF_GAP}, so from the course being
     * played the spare half, where the next course is built, is out of sight. Every main-code caller
     * passes the slot's own configured gap; this is only its default. An install that built at 0.35's
     * spots has {@code half_gap: 32} written for each course, so nothing it built changes shape.
     */
    public static final int HALF_GAP = SIGHT_HALF_GAP;
    /** The smallest and largest {@code half_gap} config takes; it is a multiple of {@link #GAP_GRID}. */
    public static final int MIN_HALF_GAP = LEGACY_HALF_GAP;
    public static final int MAX_HALF_GAP = 4096;
    /** Origins and gaps stand on the 16-block (chunk) grid, so every box is chunk-aligned. */
    public static final int GAP_GRID = 16;
    /** The trial tiers a parkour, rings or boat slot may be set to. */
    public static final List<String> TIERS = List.of("easy", "medium", "hard");

    /**
     * One slot.
     *
     * @param id          its id: play id, row id, board name
     * @param generator   which planner makes it ({@link #PARKOUR}, {@link #RINGS}, {@link #GOLF}, {@link #BOAT},
     *                    {@link #DROPPER})
     * @param game        the game its row belongs to ({@link #GAME_TRIALS} or {@link #GAME_GOLF})
     * @param kind        the row's kind: {@code parkour}, {@code elytra}, {@code boat}, {@code dropper} or
     *                    {@code golf}
     * @param name        the player-facing name, no colour codes
     * @param colour      the colour its name is shown in ({@code &a} easy ... {@code &d} golf)
     * @param sizeX       one half's size, fixed per generator
     * @param sizeY       ...
     * @param sizeZ       ...
     * @param plots       golf: how many holes fit (the longest mix); a dropper: how many levels; 0 for the others
     * @param enabled     shipped on
     * @param tierOrMix   the shipped tier ({@code easy}), or golf or dropper mix ({@code EEEMMMMHH}, {@code EEMHX})
     * @param originX     the shipped origin: half A's min corner (multiples of 16)
     * @param originY     ...
     * @param originZ     ...
     * @param dailyClear  the shipped first-finish tokens of an edition when the cadence is daily
     *                    ({@code games.fresh.rewards.clear_daily.<id>})
     * @param weeklyClear the same when the cadence is weekly or longer
     *                    ({@code games.fresh.rewards.clear_weekly.<id>})
     */
    public record Def(String id, String generator, String game, String kind, String name, String colour, int sizeX,
                      int sizeY, int sizeZ, int plots, boolean enabled, String tierOrMix, int originX, int originY,
                      int originZ, int dailyClear, int weeklyClear) {

        /** Whether it is a golf course (a {@code golf} row) rather than a time trial. */
        public boolean golf() {
            return GOLF.equals(generator);
        }

        /** Whether it is a Dropper (a {@code trials} row of kind {@code dropper}, EVENTS-DROPPER-SPEC §B.1.2). */
        public boolean dropper() {
            return DROPPER.equals(generator);
        }

        /**
         * Whether it is the Endless Dropper: a course with no finish, so it has no star times, no place on the
         * Star Chart, no Weekly Cup, no share in "finish the whole set", no race, no today's pick, no board of
         * times and no practice drop, and it is never kept or recalled ({@link Slots#classicFor}). Its records are
         * levels ({@code games/trial/EndlessScores}). It is archived like every other course.
         */
        public boolean endless() {
            return ENDLESS_ID.equals(id);
        }

        /**
         * Whether its plans may place water, and so its halves (or a plot a course of it is kept in)
         * may hold some (Course Variety §1.2): a Dropper's sealed pools, and golf's ponds (the Classic
         * Golf slot too, whose generator is golf). THE one predicate every water gate asks: the
         * palette lint, a moved plan's proof, the drain-first warnings, the old wet regions, the
         * staged builds and the keep plots' flow guard. The ice boat stays dry: no boat plan ever
         * places water.
         */
        public boolean mayHoldWater() {
            return dropper() || golf();
        }

        /**
         * Whether its difficulty is a mix of letters (golf's holes, E, M and H; a Dropper's levels, its
         * kinds' letters) rather than one tier: the config key is {@code mix}, admins use {@code /hcm games gen mix}.
         */
        public boolean mixed() {
            return golf() || dropper();
        }

        /** The shipped origin, {x, y, z}. */
        public int[] origin() {
            return new int[]{originX, originY, originZ};
        }

        /**
         * Half {@code which} ('A' or 'B') for a region whose origin (half A's min corner) is
         * (x, y, z) and whose halves stand {@code gap} blocks apart: A starts at the origin, B
         * {@code sizeX + gap} blocks further along +X, same y and z.
         */
        public Box half(int x, int y, int z, char which, int gap) {
            if (gap < 0) {
                throw new IllegalArgumentException("a gap is 0 or more blocks: " + gap);
            }
            int dx = switch (Character.toUpperCase(which)) {
                case 'A' -> 0;
                case 'B' -> sizeX + gap;
                default -> throw new IllegalArgumentException("a half is A or B: " + which);
            };
            return Box.sized(x + dx, y, z, sizeX, sizeY, sizeZ);
        }

        /** {@link #half(int, int, int, char, int)} at the default gap, {@link #HALF_GAP}. */
        public Box half(int x, int y, int z, char which) {
            return half(x, y, z, which, HALF_GAP);
        }

        /** Half {@code which} at the shipped origin and the default gap. */
        public Box half(char which) {
            return half(originX, originY, originZ, which);
        }

        /** Both halves and the {@code gap} between them, for a region whose origin is (x, y, z). */
        public Box region(int x, int y, int z, int gap) {
            if (gap < 0) {
                throw new IllegalArgumentException("a gap is 0 or more blocks: " + gap);
            }
            return Box.sized(x, y, z, 2 * sizeX + gap, sizeY, sizeZ);
        }

        /** {@link #region(int, int, int, int)} at the default gap, {@link #HALF_GAP}. */
        public Box region(int x, int y, int z) {
            return region(x, y, z, HALF_GAP);
        }

        /**
         * Why {@code tierOrMix} can't be this slot's difficulty, or {@code null} when it can: a
         * tier is one of {@link #TIERS}; a golf mix is 1 to {@link #plots} of E, M and H; a Dropper's
         * is 1 to {@link #plots} of its kinds' letters, one a level, and every letter's shaft must fit
         * the half's size (the Dropper's own {@code DropRules.mixProblem}: an X needs a 144-tall half,
         * so it is refused on the 64-tall Easy Dropper at the command, not at build time, and a bad mix
         * there is told "E, M and H (like EEE)", never offered the X). Golf keeps refusing an X.
         */
        public String tierProblem(String tierOrMix) {
            String t = normalise(tierOrMix);
            if (endless() && t.length() < ENDLESS_MIN) {
                return "the Endless Dropper's mix is " + ENDLESS_MIN + "-" + plots + " letters: it goes round its last "
                        + ENDLESS_MIN + " levels again and again (like " + this.tierOrMix + ")";
            }
            if (dropper()) {
                return com.dierks.homecraft.games.gen.dropper.DropRules.mixProblem(t, plots, sizeX, sizeY,
                        this.tierOrMix);
            }
            if (mixed()) {
                return t.isEmpty() || t.length() > plots || !MIX.matcher(t).matches()
                        ? "a golf mix is 1-" + plots + " of E, M and H (like " + this.tierOrMix + ")" : null;
            }
            return TIERS.contains(t) ? null : "a tier is easy, medium or hard";
        }

        /** A tier in lower case, a mix in upper case, trimmed; "" for none. */
        public String normalise(String tierOrMix) {
            if (tierOrMix == null) {
                return "";
            }
            String t = tierOrMix.trim();
            return mixed() ? t.toUpperCase(Locale.ROOT) : t.toLowerCase(Locale.ROOT);
        }
    }

    /** The fewest levels of the Endless Dropper: the lap it goes round ({@code EndlessDrop.LAP}). */
    public static final int ENDLESS_MIN = 15;

    /** A golf mix's letters; a Dropper's ({@code [EMHX]}) are {@code DropRules}' own. */
    private static final Pattern MIX = Pattern.compile("[EMH]+");

    /*
     * Where the courses stand (LAYOUT-SPEC §1.5, the v4 layout table): far out in the sky, every box 576
     * blocks (36 chunk columns) from every other, a course's own spare half included (HALF_GAP), so from
     * any course a player sees only that course at every view distance a server can set (Sight). The
     * kept courses' plots (KeepArea), the Clubhouse and the arena stand further out on the same rule. An
     * install that built at 0.35's spots keeps them (LayoutGuard), except the five areas whose size a later
     * version changed (golf's two, the boat and Sky Rings' two), which take their new spot everywhere.
     *
     *   Col W, x 6080 (half B at x + size + 576): Sky Rings z 4096 (v5, 512 x 176 x 512 halves, x 6080..7679),
     *   Easy Parkour z 6592, Parkour z 7232, Hard Parkour z 7872.
     *   Col E, x 7488: Tiny Golf z 5504, Classic Parkour z 6128. (Free since the wide droppers: Easy Dropper's
     *   z 6768, Dropper's z 7360 and Classic Dropper's z 7952, emptied by RETIRE.)
     *   Col G, x 8768 (v4, Golf v4's bigger halves): Golf of the Week z 4096, Classic Golf z 4896, then the
     *   droppers with the wide shafts, y 128-303: Dropper z 5696, Deep Dropper z 6320, Classic Dropper z 6944
     *   (each 96 x 176 x 48 halves, half B at x 9440) and Endless Dropper z 7568 (96 x 176 x 96).
     *   North, z 2880 (v4, the Mountain Run v2): Ice Boat, x 6080..7615, y 96..271.
     *   West, z 3328: Classic Sky Rings x 1760..3359 (512 x 176 x 512; outside 4096..8191: a recalled plan is
     *   flown again where it stands, PlanCheck.movedProblems, RingsBinadeProbeTest).
     *
     * The number range. Every half of Col W and Col E stays inside x, z 4096..8191, the range 0.35's halves
     * stood in, so the golf ball and the elytra sim give bit-identical answers when a
     * plan is moved there. The areas outside it have a proof each: golf's Col G is in one binade with
     * its own Classic (x 8192..16383, z 4096..8191; a moved golf plan is proven again where it stands before
     * it opens, and the probe of 857k putts moved across x 8192 found no behaviour change); the wide
     * droppers stand in that same binade together with their Classic, and a moved one is proven again where it
     * stands too; the boat,
     * whose planner and validator work in half-local integers and whose plan is translation-exact, so no
     * double ever depends on where it stands; and Classic Sky Rings in the west, which only ever holds a
     * recalled plan, flown again by the validator where it stands before it opens (PlanCheck.movedProblems), as
     * RingsBinadeProbeTest does for plans moved there. The 0.36 spots of the moved areas
     * (Golf of the Week 7488,160,4096 and Classic Golf 7488,160,4800 at 64 x 16 x 128, Ice Boat 6080,160,
     * 5888 at 128 x 16 x 128) and Sky Rings and Classic Sky Rings at 6080,128,4096 / 6080,128,4992
     * (128 x 176 x 320, 0.36-0.38) are emptied by RETIRE after the update (GenService, gen.<slot>.old).
     */

    public static final Def DAILY_PARKOUR_EASY = new Def("fresh_parkour_easy", PARKOUR, GAME_TRIALS, "parkour",
            "Easy Parkour", "&a", 64, 48, 64, 0, true, "easy", 6080, 160, 6592,
            TokenBalance.FRESH_PARKOUR_EASY_DAILY, TokenBalance.FRESH_PARKOUR_EASY_WEEKLY);
    public static final Def DAILY_PARKOUR_MEDIUM = new Def("fresh_parkour", PARKOUR, GAME_TRIALS, "parkour",
            "Parkour", "&e", 64, 48, 64, 0, true, "medium", 6080, 160, 7232,
            TokenBalance.FRESH_PARKOUR_DAILY, TokenBalance.FRESH_PARKOUR_WEEKLY);
    public static final Def DAILY_PARKOUR_HARD = new Def("fresh_parkour_hard", PARKOUR, GAME_TRIALS, "parkour",
            "Hard Parkour", "&c", 64, 48, 64, 0, true, "hard", 6080, 160, 7872,
            TokenBalance.FRESH_PARKOUR_HARD_DAILY, TokenBalance.FRESH_PARKOUR_HARD_WEEKLY);
    /**
     * Sky Rings v3: a loop of rings round a 512 x 512 square of sky, its tower at the south edge. It grew
     * in place from 128 x 176 x 320, so its spot is the one every version since 0.36 shipped.
     */
    public static final Def SKY_RINGS = new Def("fresh_rings", RINGS, GAME_TRIALS, "elytra", "Sky Rings", "&b",
            512, 176, 512, 0, true, "easy", 6080, 128, 4096,
            TokenBalance.FRESH_RINGS_DAILY, TokenBalance.FRESH_RINGS_WEEKLY);
    /** Golf v4 (GOLF-V4-SPEC §4.1): nine 40 x 64 plots, 3 to a row, in a 128 x 16 x 224 half. */
    public static final Def DAILY_GOLF = new Def("fresh_golf", GOLF, GAME_GOLF, "golf", "Golf of the Week", "&d",
            128, 16, 224, 9, true, "EEEMMMMHH", 8768, 160, 4096,
            TokenBalance.FRESH_GOLF_DAILY, TokenBalance.FRESH_GOLF_WEEKLY);
    public static final Def TINY_GOLF = new Def("fresh_tiny_golf", GOLF, GAME_GOLF, "golf", "Tiny Golf", "&d", 64,
            16, 48, 3, true, "EEE", 7488, 160, 5504,
            TokenBalance.FRESH_TINY_GOLF_DAILY, TokenBalance.FRESH_TINY_GOLF_WEEKLY);
    /**
     * The Mountain Run v2 (MOUNTAIN-V2-SPEC §10.1): a mountain 480 wide, 640 deep and up to 176 tall, its
     * halves 30 x 40 chunks, north of every other area.
     */
    public static final Def ICE_BOAT = new Def("fresh_boat", BOAT, GAME_TRIALS, "boat", "Ice Boat", "&b", 480, 176,
            640, 0, false, "medium", 6080, 96, 2880,
            TokenBalance.FRESH_BOAT_DAILY, TokenBalance.FRESH_BOAT_WEEKLY);

    /*
     * The droppers (EVENTS-DROPPER-SPEC §B.1.2): glass shafts, one per level of the mix, up to 15 x 15
     * inside, in rows of five, 16 blocks from wall to wall, so a half is 96 wide, 48 deep for ten levels
     * (two rows and room at the edge) and 96 deep for the Endless Dropper's 25 (five rows). 176 tall holds the
     * Well, the deepest kind (160 blocks down). They stand under golf in col G, 576 apart in z like every row.
     * All ship ON (they run only while games.fresh.enabled is on, which the owner switches on). The ladder:
     * Dropper, Deep Dropper, Endless Dropper.
     */

    /** The Endless Dropper's id ({@link Def#endless}). */
    private static final String ENDLESS_ID = "fresh_dropper_endless";

    /**
     * Easy Dropper: 3 easy levels, every hole ringed with light. RETIRED ({@link #RETIRED}): never built again, but
     * its definition stays exactly as it was, since what was earned on it, its archived sets and its old area
     * are all read with it.
     */
    public static final Def EASY_DROPPER = new Def("fresh_dropper_easy", DROPPER, GAME_TRIALS, "dropper",
            "Easy Dropper", "&a", 64, 64, 16, 5, true, "EEE", 7488, 160, 6768,
            TokenBalance.FRESH_DROPPER_EASY_DAILY, TokenBalance.FRESH_DROPPER_EASY_WEEKLY);
    /** Dropper: 8 levels in wide shafts, from a level 2 kind to the Long Drop. The first of the ladder. */
    public static final Def FRESH_DROPPER = new Def("fresh_dropper", DROPPER, GAME_TRIALS, "dropper", "Dropper",
            "&9", 96, 176, 48, 10, true, "MPHTSGPX", 8768, 128, 5696,
            TokenBalance.FRESH_DROPPER_DAILY, TokenBalance.FRESH_DROPPER_WEEKLY);
    /** Deep Dropper: 10 harder levels, the Well (160 blocks down) among them. */
    public static final Def DEEP_DROPPER = new Def("fresh_dropper_deep", DROPPER, GAME_TRIALS, "dropper",
            "Deep Dropper", "&c", 96, 176, 48, 10, true, "SGTZXLGZNL", 8768, 128, 6320,
            TokenBalance.FRESH_DROPPER_DEEP_DAILY, TokenBalance.FRESH_DROPPER_DEEP_WEEKLY);
    /**
     * Endless Dropper: 25 levels, then round and round the last 15, until the hearts are gone ({@link
     * Def#endless}). Its first-finish tokens are paid a third each at levels 5, 10 and 15.
     */
    public static final Def ENDLESS_DROPPER = new Def(ENDLESS_ID, DROPPER, GAME_TRIALS, "dropper",
            "Endless Dropper", "&5", 96, 176, 96, 25, true, "MPHTSPGXSLPZTXGSZGZLTNZNL", 8768, 128, 7568,
            TokenBalance.FRESH_DROPPER_ENDLESS_DAILY, TokenBalance.FRESH_DROPPER_ENDLESS_WEEKLY);

    /** Every slot, in display and config order. */
    public static final List<Def> ALL = List.of(DAILY_PARKOUR_EASY, DAILY_PARKOUR_MEDIUM, DAILY_PARKOUR_HARD,
            SKY_RINGS, DAILY_GOLF, TINY_GOLF, ICE_BOAT, FRESH_DROPPER, DEEP_DROPPER, ENDLESS_DROPPER);

    /**
     * Slots a version stopped making. A retired one is not in {@link #ALL} or {@link #ids}: it is never built,
     * listed or offered. Its id stays {@link #RESERVED} and its course code readable, and whatever was earned on
     * it, and its archived sets, are read with its definition ({@link #past}).
     */
    public static final List<Def> RETIRED = List.of(EASY_DROPPER);

    // ---- the Classics slots (GEN-SPEC-KEEP §3) -------------------------------------------------------

    /*
     * A Classics slot is empty and closed until an admin recalls an archived course into it. It is
     * NOT in ALL: the scheduler never builds one on its own, the Star Chart doesn't count it, and a
     * screen listing "this week's courses" doesn't show it. Its regions stand in the same columns,
     * each in a row of its own next to its kind (Classic Golf under Golf of the Week, Classic Dropper
     * after the droppers), except Classic Sky Rings, in the west at z 3328, each half the size of the
     * largest course its kind can hold (a Classic Golf half is the big golf course's, so Tiny Golf
     * fits too). Its tier or mix is the recalled course's own; the shipped one here only satisfies
     * the region checks.
     */

    /** Classic Parkour: holds any parkour tier. */
    public static final Def CLASSIC_PARKOUR = new Def("fresh_classic_parkour", PARKOUR, GAME_TRIALS, "parkour",
            "Classic Parkour", "&6", 64, 48, 64, 0, true, "easy", 7488, 160, 6128, 0, 0);
    /**
     * Classic Sky Rings: as big as Sky Rings' half, in the west at x 1760, z 3328, because grown in its old
     * row it would reach Tiny Golf. Only a v3 edition can be recalled into it, and only once the validator
     * has flown it again where it stands (an older one stays in the archive, and the validator says why).
     */
    public static final Def CLASSIC_RINGS = new Def("fresh_classic_rings", RINGS, GAME_TRIALS, "elytra",
            "Classic Sky Rings", "&6", 512, 176, 512, 0, true, "easy", 1760, 128, 3328, 0, 0);
    /**
     * Classic Golf: holds the big golf course or Tiny Golf, its half as big as Golf of the Week's. A course
     * of an older golf version (64 x 16 x 128, or Tiny Golf's 64 x 16 x 48) is recalled at its own size, in
     * the half's corner.
     */
    public static final Def CLASSIC_GOLF = new Def("fresh_classic_golf", GOLF, GAME_GOLF, "golf", "Classic Golf",
            "&6", 128, 16, 224, 9, true, "EEEMMMMHH", 8768, 160, 4896, 0, 0);

    /**
     * Classic Dropper: holds a recalled Dropper, Deep Dropper or old Easy Dropper, its half as big as the
     * Dropper's. An older, narrower edition is recalled at its own size, in the half's corner.
     */
    public static final Def CLASSIC_DROPPER = new Def("fresh_classic_dropper", DROPPER, GAME_TRIALS, "dropper",
            "Classic Dropper", "&6", 96, 176, 48, 10, true, "MPHTSGPX", 8768, 128, 6944, 0, 0);

    /** The Classics slots, in display and config order. */
    public static final List<Def> CLASSICS = List.of(CLASSIC_PARKOUR, CLASSIC_RINGS, CLASSIC_GOLF, CLASSIC_DROPPER);

    /** Every play id Fresh Courses keeps: the slots, the Classics slots, the retired slots, {@link #DAILY} and {@link #DAILY_PARKOUR}. */
    public static final Set<String> RESERVED;

    static {
        Set<String> ids = new LinkedHashSet<>();
        for (Def d : ALL) {
            ids.add(d.id());
        }
        for (Def d : CLASSICS) {
            ids.add(d.id());
        }
        for (Def d : RETIRED) {
            ids.add(d.id());
        }
        ids.add(DAILY);
        ids.add(DAILY_PARKOUR);
        RESERVED = java.util.Collections.unmodifiableSet(ids);
    }

    private Slots() {
    }

    /** The slot with this id (any case, trimmed), or {@code null}. */
    public static Def of(String id) {
        if (id == null) {
            return null;
        }
        String k = id.trim().toLowerCase(Locale.ROOT);
        for (Def d : ALL) {
            if (d.id().equals(k)) {
                return d;
            }
        }
        return null;
    }

    /** The {@link #RETIRED} slot with this id (any case, trimmed), or {@code null}. */
    public static Def retired(String id) {
        if (id == null) {
            return null;
        }
        String k = id.trim().toLowerCase(Locale.ROOT);
        for (Def d : RETIRED) {
            if (d.id().equals(k)) {
                return d;
            }
        }
        return null;
    }

    /**
     * The slot a STORED id names, retired ones included, or {@code null}: for an id read from an archive row, a
     * course's tag, a reward or a course code, whose slot may have been retired since. A list of courses, or a word
     * an admin types for a course that is up, asks {@link #of}.
     */
    public static Def past(String id) {
        Def d = of(id);
        return d != null ? d : retired(id);
    }

    /**
     * The id to open for {@code id} now: a retired course's successor ({@code fresh_dropper} for the Easy
     * Dropper), any other id as it is. For what a player, a sign, a board or a group's memory still names.
     */
    public static String now(String id) {
        return retired(id) != null ? FRESH_DROPPER.id() : id; // the Easy Dropper is the only one so far
    }

    /** Whether {@code id} is a slot's id. */
    public static boolean isSlot(String id) {
        return of(id) != null;
    }

    /** Whether Fresh Courses keeps {@code id} (a slot, {@code fresh_courses} or {@code fresh_parkour_tiers}). */
    public static boolean reserved(String id) {
        return id != null && RESERVED.contains(id.trim().toLowerCase(Locale.ROOT));
    }

    /** Every slot id, in order. */
    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Def d : ALL) {
            out.add(d.id());
        }
        return out;
    }

    /** The Classics slot with this id (any case, trimmed), or {@code null}. */
    public static Def classic(String id) {
        if (id == null) {
            return null;
        }
        String k = id.trim().toLowerCase(Locale.ROOT);
        for (Def d : CLASSICS) {
            if (d.id().equals(k)) {
                return d;
            }
        }
        return null;
    }

    /** Whether {@code id} is a Classics slot's id. */
    public static boolean isClassic(String id) {
        return classic(id) != null;
    }

    /** A slot or a Classics slot with this id, or {@code null}. */
    public static Def any(String id) {
        Def d = of(id);
        return d != null ? d : classic(id);
    }

    /** Every Classics slot id, in order. */
    public static List<String> classicIds() {
        List<String> out = new ArrayList<>();
        for (Def d : CLASSICS) {
            out.add(d.id());
        }
        return out;
    }

    /**
     * The Classics slot a course of {@code def}'s generator is recalled into: parkour (any tier)
     * into Classic Parkour, Sky Rings into Classic Sky Rings, both golf courses into Classic Golf,
     * the droppers into Classic Dropper (the retired Easy Dropper too). {@code null} for the ice boat and the
     * Endless Dropper, which have no Classics slot.
     */
    public static Def classicFor(Def def) {
        if (def == null || def.endless()) {
            return null;
        }
        for (Def c : CLASSICS) {
            if (c.generator().equals(def.generator())) {
                return c;
            }
        }
        return null;
    }

    /**
     * The Classics slot a word names: its id, or its kind ({@code parkour}; {@code rings},
     * {@code elytra} or {@code sky_rings}; {@code golf}; {@code dropper}). {@code null} for anything else.
     */
    public static Def classicByWord(String word) {
        Def d = classic(word);
        if (d != null || word == null) {
            return d;
        }
        return switch (word.trim().toLowerCase(Locale.ROOT)) {
            case "parkour" -> CLASSIC_PARKOUR;
            case "rings", "elytra", "sky_rings", "skyrings" -> CLASSIC_RINGS;
            case "golf" -> CLASSIC_GOLF;
            case "dropper", "droppers" -> CLASSIC_DROPPER;
            default -> null;
        };
    }
}
