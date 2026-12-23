package com.dierks.homecraft.games.trial;

import java.util.List;

/**
 * One Dropper run's own rules (EVENTS-DROPPER-SPEC §B.1.7, the practice drop of
 * EVENTS-OWNER-DECISIONS D3): the offer, the practice drop, the splash, the hop to the next ledge,
 * the bonk and the clock line. Pure: everything it does to the player goes through a {@link Port}
 * ({@link DropperHooks} on the server, a fake in the tests), so every rule here runs without one.
 *
 * <p><b>The practice drop.</b> Before the timed drop, when warm-ups are on
 * ({@code games.trials.warmup_seconds > 0}), the player stands on level 1's ledge, held, with two
 * items: "Practice drop (not timed)" and "Go straight to the timed run". A practice drop is the run's
 * one warm-up ({@link TrialRun#beginWarmup} with no time limit, so a run has at most one): the hold
 * lets go, there is no clock and no {@link Progress}, and it ends on its first splash into level 1's
 * pool, its first bonk, or "Start timed run". Then the player is back on the ledge and the normal
 * 3-2-1 starts the timed run; the clock starts at Go. Nothing in a practice drop is ever timed,
 * submitted, paid, counted for the Cup or for a clean drop, and its bonks aren't the run's.
 *
 * <p><b>The timed run.</b> Its targets alternate pool, ledge, pool... ({@link DropperLayout}). A
 * splash ({@link DropperRules#splash}) reaches the pool at the moment the feet crossed into the water;
 * the title plays, and {@value DropperRules#HOP_TICKS} ticks later the run's own teleport takes the
 * player to the next ledge (velocity and fall distance zeroed, and {@link Progress#jump} when it
 * lands, so the next move starts inside the ledge mark and reaches it at once). Bonks are ignored
 * during the hop. A bonk sends the run back to the top of the level it is on and counts one; the
 * clock keeps running. The last splash is the finish.
 *
 * <p><b>The Endless Dropper</b> ({@link EndlessDrop}, the levels, hearts, flags and records). It has no finish: at the
 * last pool the run gets a fresh {@link Progress} on the same clock with everything up to its next shaft's ledge
 * reached ({@link #aim}), and hops there like anywhere else, so {@link Port#finish} is never called. There is no practice
 * drop; someone with a flag is asked where to start instead, with the flags and the top a finished go offers too. In a
 * group the go is {@link DropTogether}'s, and the leader is the one who is asked.
 *
 * <p><b>Collisions.</b> The runner can't be pushed by another faller in the same shaft: it goes on the
 * games' no-push team ({@code games/NoPush}: only a team's collision rule stops player pushing) and is
 * set not collidable (which stops mobs) at the start, and {@link #end} takes it off the team and gives
 * back what it was, once, on every way a run ends.
 */
final class DropperRun {

    /** What the run does to its player (the server's, or a test's). */
    interface Port {

        /** The server tick now. */
        long tick();

        /**
         * The run's own teleport to {x, y, z, yaw, pitch}: velocity and fall distance zeroed, and the
         * run's {@link Progress} jumps there when it lands. False when it couldn't be made.
         */
        boolean teleport(double[] stand);

        /** Hand the player one of the Dropper's kits. */
        void kit(Kit kit);

        /** {@link #kit(Kit)} with the levels its flags start on, the deepest first ({@link Kit#WHERE}, {@link Kit#AGAIN}). */
        default void kit(Kit kit, List<Integer> flags) {
            kit(kit);
        }

        void title(String big, String small, int stayTicks);

        void actionBar(String line);

        void chat(String line);

        void sound(Cue cue);

        /** Whether the player collides with others now. */
        boolean collidable();

        void collidable(boolean on);

        /**
         * On the games' no-push team ({@code on}: nobody pushes the player or is pushed by them), or
         * off it and back on the team the player came from.
         */
        void noPush(boolean on);

        /** Whether the player's own game says it stands on something (a hiccup in the air is no landing). */
        default boolean grounded() {
            return true;
        }

        /** The last splash: finish the run at {@code nanos} (Time Trials' own finish). */
        void finish(long nanos);

        /** Endless: a flag was reached, and the player is on the next ledge: a small harmless firework. */
        default void flag() {
        }

        /** Endless: a counted landing of {@code level} by the player: its share of the first finish, if it has one. */
        default void share(int level) {
        }
    }

    /** The Dropper's kits. */
    enum Kit {
        /** The offer: "Practice drop (not timed)" and "Go straight to the timed run". */
        OFFER,
        /** During the practice drop: "Start timed run". */
        PRACTICE,
        /** The timed run: "Back to the top - of this level". */
        DROP,
        /** Endless, a go is on: "Back to the ledge". */
        ENDLESS,
        /** Endless, before the first go, with a flag: "From a flag", each of them, and the top. */
        WHERE,
        /**
         * Endless, the go is over: "Back to the ledge" stays in hand, free now, and well away from it lie the flags and
         * "New go!". A click out of habit, or a punch at the air, never throws anybody off the level they are on.
         */
        AGAIN,
        /** Endless in a group, the go is over and somebody else leads: "Back to the ledge", free now. */
        FUN
    }

    /** What a sound means. */
    enum Cue {
        CHOICE, SPLASH, BONK
    }

    /** Where the run is. */
    enum Stage {
        /** On level 1's ledge, held, picking: practice drop or go straight. */
        OFFER,
        /** The practice drop: untimed, uncounted. */
        PRACTICE,
        /** The countdown, then the timed run. */
        TIMED
    }

    /** How a practice drop ended. */
    enum PracticeEnd {
        SPLASHED, BONKED, SKIPPED
    }

    /** The kit actions ({@code KitItems} "gameId:action"). */
    static final String PRACTICE_ACTION = "dropper_practice";
    static final String STRAIGHT_ACTION = "dropper_straight";
    static final String TIMED_ACTION = "dropper_timed";
    static final String BACK_ACTION = "checkpoint";
    static final String NEW_GO_ACTION = "dropper_new_go";
    /** The flags' action; the level it starts on follows it: "dropper_flag_16". */
    static final String FLAG_ACTION = "dropper_flag_";
    /** Every kit action the Dropper answers (the flags' without their levels). */
    static final List<String> ACTIONS = List.of(PRACTICE_ACTION, STRAIGHT_ACTION, TIMED_ACTION, BACK_ACTION, NEW_GO_ACTION,
            FLAG_ACTION);
    /** Endless: a new go answers only this long after the last heart (ticks): a click still on its way is no choice. */
    static final long AGAIN_AFTER = 30;
    /** Endless: this far under the ledge top (blocks) the player has left it, and going back is a bonk. */
    static final double LEFT_LEDGE = 0.5;
    /** The offer's reminder on the action bar this often (ticks). */
    static final int BAR_EVERY = 20;

    private final TrialRun run;
    private final Course course;
    private Stage stage;
    private int bonks;
    /** The tick the hop to the next ledge is due, or -1 once it has been sent (or there is none). */
    private long hopAt = -1;
    /** From a splash until the hop's teleport has landed: nothing counts, no bonk. */
    private boolean hopping;
    private long lastBonk = Long.MIN_VALUE / 2;
    private boolean tipShown;
    /** Where the practice drop's last move ended. */
    private Point practiceLast;
    private final DropperRules.Landing landing = new DropperRules.Landing();
    private final boolean collidableBefore;
    private boolean released;
    private int ticks;
    /** 0.68.0: the group this run drops with ({@link DropTogether}), or {@code null} for a drop alone. */
    private DropTogether together;
    /** Dropping together: splashed, and waiting in the pool for the others (the level it splashed). */
    private boolean waiting;
    private int waitLevel = -1;
    /** Dropping together: carried past a level with the others (the run isn't counted). */
    private boolean carried;
    /** ...and how many. */
    private int carriedLevels;
    /** The Endless Dropper's levels, hearts and records, or {@code null} on a Dropper with a finish. */
    private EndlessDrop endless;
    /** Endless: the progress that has been set to the go's level ({@link #aim}); the clock's own is made at Go. */
    private Progress aimed;
    /** Endless: a flag was landed, and its firework waits for the next ledge. */
    private boolean flagDue;
    /** Endless: the player has been told this go is over; and the tick it was. */
    private boolean overTold;
    private long overAt;
    /** The tick of the last use of the practice drop's items, and how long a held button has to be let go. */
    private long pickedAt = Long.MIN_VALUE / 2;
    static final int LET_GO = 10;
    /** Endless in a group: which of the group's goes this run is on, and the kit it holds. */
    private int goSeen;
    private Kit kit;
    private List<Integer> kitFlags = List.of();
    /** Endless in a group: the level the first go starts on, as this run last saw it ({@link DropTogether#pick}). */
    private int startSeen = 1;

    /** Why a run that was carried past a level has no time (nothing else of its is wrong). */
    static final String CARRIED = "carried along with the group";

    private DropperRun(TrialRun run, boolean collidableBefore) {
        this.run = run;
        this.course = run.course;
        this.collidableBefore = collidableBefore;
    }

    /** Whether a run is offered its practice drop: warm-ups are on ({@code games.trials.warmup_seconds > 0}). */
    static boolean offers(TimeTrialsSettings s) {
        return s != null && s.warmupsOn();
    }

    /**
     * A dropper run begins (the player is on level 1's ledge, held by the countdown): on the no-push
     * team and not collidable, and either the offer ({@code offer}) or straight to the 3-2-1 with the
     * drop kit.
     */
    static DropperRun start(TrialRun run, Port port, boolean offer) {
        return start(run, port, offer, null);
    }

    /**
     * {@link #start(TrialRun, Port, boolean)} dropping with {@code together} (0.68.0): no practice drop is offered
     * (the group has one 3-2-1), and from the first splash on the run moves down the levels with the others.
     */
    static DropperRun start(TrialRun run, Port port, boolean offer, DropTogether together) {
        return start(run, port, offer, together, null);
    }

    /**
     * {@link #start(TrialRun, Port, boolean, DropTogether)} on the Endless Dropper when {@code endless} is given: a
     * group starts on its go's level; alone, someone with a flag is asked where from, and anyone else goes straight to
     * the 3-2-1 at the top.
     */
    static DropperRun start(TrialRun run, Port port, boolean offer, DropTogether together, EndlessDrop endless) {
        DropperRun d = new DropperRun(run, port.collidable());
        d.together = together;
        d.endless = endless;
        port.noPush(true);
        port.collidable(false);
        if (endless != null) {
            d.startEndless(port);
            return d;
        }
        if (together != null) {
            d.stage = Stage.TIMED;
            port.kit(Kit.DROP);
            port.title(DropperText.TOGETHER_TITLE, DropperText.TOGETHER_SUBTITLE, 50);
            return d;
        }
        if (offer && !run.warmupUsed) {
            d.stage = Stage.OFFER;
            port.kit(Kit.OFFER);
            port.title(DropperText.OFFER_TITLE, DropperText.OFFER_SUBTITLE, 60);
            port.chat(DropperText.OFFER);
            port.sound(Cue.CHOICE);
        } else {
            d.stage = Stage.TIMED;
            port.kit(Kit.DROP);
        }
        return d;
    }

    private void startEndless(Port port) {
        stage = Stage.TIMED;
        if (together != null) {
            goSeen = together.goNumber();
            endless.go(1);
            port.title(DropperText.TOGETHER_TITLE, DropperText.TOGETHER_SUBTITLE, 50);
            startTogether(port);
            return;
        }
        endless.go(1);
        if (endless.flag() > 1) {
            stage = Stage.OFFER;
            give(port, Kit.WHERE);
            port.title(DropperText.WHERE_TITLE, DropperText.OFFER_SUBTITLE, 60);
            port.sound(Cue.CHOICE);
            return;
        }
        give(port, Kit.ENDLESS);
    }

    /** Endless: before Go, onto the ledge the go starts on (the player stands on the first one already). */
    private void toStartLedge(Port port) {
        if (endless.shaft() > 0) {
            port.teleport(DropperLayout.stand(course, endless.shaft()));
        }
    }

    /**
     * Endless in a group, before Go: the leader holds the question while it is open (whoever leads then), and once the
     * first go's level is said everybody goes to its ledge.
     *
     * @return whether the run is on its way there now
     */
    private boolean startTogether(Port port) {
        boolean asked = together.asking() && together.leads(run.player);
        if (asked && kit != Kit.WHERE) {
            give(port, Kit.WHERE);
            port.title(DropperText.WHERE_TITLE, DropperText.OFFER_SUBTITLE, 60);
            port.sound(Cue.CHOICE);
        } else if (!asked && kit != Kit.ENDLESS) {
            give(port, Kit.ENDLESS);
        }
        if (startSeen == together.startLevel()) {
            return false;
        }
        startSeen = together.startLevel();
        endless.go(startSeen);
        toStartLedge(port);
        return true;
    }

    private void give(Port port, Kit k) {
        kit = k;
        kitFlags = k == Kit.WHERE || k == Kit.AGAIN ? flags() : List.of();
        port.kit(k, kitFlags);
    }

    /** Endless: the flags a go may start from: the player's own, or the group's. */
    private List<Integer> flags() {
        return EndlessDrop.flags(together == null ? endless.flag() : together.flag());
    }

    // ---- what it is -----------------------------------------------------------------------------

    /** The Endless Dropper's side of the run, or {@code null}. */
    EndlessDrop endless() {
        return endless;
    }

    /** Where the 3-2-1 stands: the ledge the run starts on. */
    Point startPoint() {
        double[] at = endless == null ? null : DropperLayout.stand(course, endless.shaft());
        return at == null ? course.start().point() : new Point(at[0], at[1], at[2]);
    }

    /** Whether what happens now goes on record: not in a test, nor once the run broke a rule. */
    private boolean counted() {
        return !run.test && run.voided == null;
    }

    Stage stage() {
        return stage;
    }

    /** Bonks in the timed run (never the practice drop's). */
    int bonks() {
        return bonks;
    }

    /** No bonk in the timed run: a clean drop ({@code game_dropper_clean}). */
    boolean clean() {
        return bonks == 0;
    }

    /** Whether the countdown waits: the offer is up, or the practice drop is on. */
    boolean holdsCountdown() {
        return stage != Stage.TIMED;
    }

    /** Whether the hold on the ledge lets go: only in the practice drop (the offer and the 3-2-1 hold). */
    boolean letsGo() {
        return stage == Stage.PRACTICE;
    }

    /** From a splash until its hop has landed. */
    boolean hopping() {
        return hopping;
    }

    /** The level (0-based) the run is on now; on the Endless Dropper the shaft it is in. */
    int level() {
        if (endless != null) {
            return endless.shaft();
        }
        return DropperLayout.levelNow(course, run.progress == null ? 0 : run.progress.reachedTargets());
    }

    // ---- the offer and the practice drop -------------------------------------------------------

    /**
     * The player picked: the practice drop ({@code practice}), or straight to the timed run. Only while
     * the offer is up; a run that already had its warm-up goes straight.
     */
    void choose(Port port, boolean practice) {
        if (stage != Stage.OFFER || endless != null) {
            return;
        }
        if (practice && run.beginWarmup(0)) {
            stage = Stage.PRACTICE;
            pickedAt = port.tick();
            practiceLast = null;
            landing.reset();
            port.kit(Kit.PRACTICE);
            port.title(DropperText.PRACTICE_TITLE, DropperText.PRACTICE_SUBTITLE, 40);
            port.actionBar(DropperText.PRACTICE_BAR);
            port.sound(Cue.CHOICE);
            return;
        }
        stage = Stage.TIMED;
        run.countdown = TimeTrials.COUNTDOWN_TICKS + 1;
        port.kit(Kit.DROP);
    }

    /**
     * Endless: "New go!" ({@code from} 1: the top) or a flag's (the level it starts on; one that isn't among the flags
     * offered is nothing). Before the first go it picks where that starts, and the 3-2-1 begins; once a go is over it
     * starts the next one at once, with no 3-2-1. While a go is on it is nothing. In a group only the leader's counts,
     * and it is everybody's: each run sees the group's go has changed on its next tick, all on the same one.
     */
    void again(Port port, int from) {
        if (endless == null || (from != 1 && !kitFlags.contains(from))) {
            return;
        }
        if (stage == Stage.OFFER) {
            stage = Stage.TIMED;
            endless.go(from);
            run.countdown = TimeTrials.COUNTDOWN_TICKS + 1;
            give(port, Kit.ENDLESS);
            toStartLedge(port);
            return;
        }
        if (together != null && together.pick(run.player, from)) {
            return;
        }
        if (!overTold || !run.running() || port.tick() - overAt < AGAIN_AFTER) {
            return;
        }
        if (together != null) {
            together.newGo(run.player, from);
            return;
        }
        newGo(port, from);
    }

    /** Endless: onto the ledge of level {@code from} on this tick, with every heart. */
    private void newGo(Port port, int from) {
        endless.go(from);
        overTold = false;
        flagDue = false;
        waiting = false;
        hopping = true;
        hopAt = port.tick();
        landing.reset();
        aim();
        give(port, Kit.ENDLESS);
        port.title(DropperText.levelTitle(endless.level()), DropperText.hearts(endless.hearts()), 30);
        port.sound(Cue.CHOICE);
    }

    /**
     * Endless in a group: the leader has started a new go and this run is still in the old one: it goes to the new one's
     * ledge now. Whatever it was doing in the old one is over, so nothing of it is ever written into the new.
     */
    private boolean followNewGo(Port port) {
        if (endless == null || together == null || together.goNumber() == goSeen) {
            return false;
        }
        goSeen = together.goNumber();
        newGo(port, together.startLevel());
        return true;
    }

    /**
     * Endless: the run's progress stands on the ledge of the shaft its level is in: every target up to that ledge is
     * reached, on the clock the run began with. Past the last shaft, and for a new go, that is a fresh one.
     */
    private void aim() {
        Progress pr = run.progress;
        if (pr == null) {
            return; // before Go: it is made there, and set by the first tick after it
        }
        int reached = 2 * endless.shaft();
        if (pr.reachedTargets() > reached) {
            Progress next = new Progress(course, pr.last(), pr.startNanos());
            next.jump(pr.last(), pr.lastNanos());
            pr = next;
            run.progress = next;
        }
        while (pr.reachedTargets() < reached && pr.reachNext(pr.lastNanos()) != null) {
            // one more target behind it
        }
        aimed = pr;
    }

    /**
     * "Start timed run" in the practice drop. It lies in the slot "Practice drop" was in, and a button held down uses
     * what is in the hand every few ticks: until it has been let go for {@link #LET_GO} ticks it is still the same tap.
     */
    void skipPractice(Port port) {
        long now = port.tick();
        boolean held = now - pickedAt < LET_GO;
        pickedAt = now;
        if (!held) {
            endPractice(port, PracticeEnd.SKIPPED);
        }
    }

    /**
     * The practice drop is over: the warm-up ends (the run can't have another), the player goes back
     * to level 1's ledge with the drop kit, and the 3-2-1 starts again from the top.
     */
    void endPractice(Port port, PracticeEnd why) {
        if (stage != Stage.PRACTICE) {
            return;
        }
        run.endWarmup();
        stage = Stage.TIMED;
        practiceLast = null;
        landing.reset();
        run.countdown = TimeTrials.COUNTDOWN_TICKS + 1;
        port.kit(Kit.DROP);
        port.teleport(DropperLayout.stand(course, 0));
        port.chat(switch (why) {
            case SPLASHED -> DropperText.PRACTICE_SPLASH;
            case BONKED -> DropperText.PRACTICE_BONK;
            case SKIPPED -> DropperText.PRACTICE_SKIPPED;
        });
        port.sound(why == PracticeEnd.SPLASHED ? Cue.SPLASH : why == PracticeEnd.BONKED ? Cue.BONK : Cue.CHOICE);
    }

    /**
     * One tick while the countdown waits ({@link #holdsCountdown}): the offer's reminder, or the
     * practice drop's action bar and landing watch.
     *
     * @param here    the feet now
     * @param inWater in water now
     */
    void waiting(Port port, Point here, boolean inWater) {
        ticks++;
        if (stage == Stage.OFFER) {
            if (ticks % BAR_EVERY == 1) {
                port.actionBar(endless != null ? DropperText.WHERE_BAR : DropperText.OFFER_BAR);
            }
            return;
        }
        if (stage != Stage.PRACTICE || run.suspended || here == null) {
            return;
        }
        if (ticks % TimeTrials.CLOCK_EVERY == 0) {
            port.actionBar(DropperText.PRACTICE_BAR);
        }
        Course.Mark ledge = DropperLayout.ledgeOf(course, 0);
        boolean water = inWater || DropperLayout.inPool(DropperLayout.poolOf(course, 0), here);
        if (ledge != null && landing.tick(here.y(), ledge.y(), DropperRules.inShaft(ledge, here), water, port.grounded())) {
            endPractice(port, PracticeEnd.BONKED);
        }
    }

    /** A move in the practice drop: its first splash into level 1's pool (or a fall past the floor) ends it. */
    void practiceMove(Port port, Point to) {
        if (stage != Stage.PRACTICE || run.suspended || to == null) {
            return;
        }
        Point from = practiceLast;
        practiceLast = to;
        if (from != null && !Double.isNaN(DropperRules.splash(from, to, DropperLayout.poolOf(course, 0)))) {
            endPractice(port, PracticeEnd.SPLASHED);
            return;
        }
        if (course.fallY() != null && to.y() < course.fallY()) {
            endPractice(port, PracticeEnd.BONKED);
        }
    }

    // ---- the timed run ------------------------------------------------------------------------------

    /**
     * A move while the clock runs (and the run isn't on its way somewhere by its own teleport): a
     * splash into the next pool (its box, at the moment the feet crossed in), a ledge reached after
     * the hop, or a fall past the course's floor (a bonk).
     */
    void moved(Port port, Point to, long nanos) {
        Progress pr = run.progress;
        if (pr == null || stage != Stage.TIMED || hopping || run.suspended || to == null) {
            return;
        }
        if (endless != null && aimed != pr) {
            aim();
        }
        int next = pr.reachedTargets();
        List<Course.Mark> targets = course.targets();
        if (next < targets.size() && DropperLayout.isPool(next)) {
            double t = DropperRules.splash(pr.last(), to, targets.get(next));
            if (!Double.isNaN(t)) {
                Progress.Reached r = pr.reachNext(DropperRules.splashNanos(pr.lastNanos(), nanos, t));
                pr.jump(to, nanos);
                splashed(port, r);
                return;
            }
        }
        for (Progress.Reached r : pr.move(to, nanos)) {
            if (DropperLayout.isPool(r.index())) {
                splashed(port, r);
                return;
            }
        }
        if (course.fallY() != null && to.y() < course.fallY()) {
            bonk(port, DropperRules.Why.FALL_Y);
        }
    }

    private void splashed(Port port, Progress.Reached r) {
        port.sound(Cue.SPLASH);
        if (endless != null) {
            endlessSplash(port);
            return;
        }
        if (together != null) {
            together.splashed(run.player, DropperLayout.levelOf(r.index()), port.tick());
        }
        if (r.finish()) {
            port.finish(r.nanos());
            return;
        }
        int levels = DropperLayout.levels(course);
        int nowOn = DropperLayout.levelOf(r.index()) + 1; // 0-based: the level after the one splashed
        hopping = true;
        landing.reset();
        if (together != null) {
            // dropping together: wait in the pool until the level is done for everyone (DropTogether.released)
            waiting = true;
            waitLevel = DropperLayout.levelOf(r.index());
            hopAt = -1;
            port.title(DropperText.SPLASH_TITLE, DropperText.WAIT_SUBTITLE, 30);
            return;
        }
        hopAt = port.tick() + DropperRules.HOP_TICKS;
        port.title(DropperText.levelTitle(nowOn + 1), DropperText.levelSubtitle(levels), 25);
    }

    /** Endless: a pool, landed by the player: alone the next level is on; in a group they wait for the others. */
    private void endlessSplash(Port port) {
        hopping = true;
        landing.reset();
        if (counted()) {
            port.share(endless.level());
        }
        if (followNewGo(port)) {
            return;
        }
        if (together != null) {
            waiting = true;
            waitLevel = endless.level() - 1;
            hopAt = -1;
            together.splashed(run.player, waitLevel, port.tick());
            port.title(DropperText.SPLASH_TITLE, DropperText.WAIT_SUBTITLE, 30);
            return;
        }
        flagDue = endless.landed(counted()).flag();
        aim();
        hopAt = port.tick() + DropperRules.HOP_TICKS;
        port.title(DropperText.levelTitle(endless.level()), DropperText.hearts(endless.hearts()), 25);
    }

    /**
     * Endless, in a group: the level is done for everyone, and the run goes on to the next one with them.
     *
     * @param own whether the player landed it (false: carried along)
     * @param big the title over the group's hearts
     */
    private void groupNext(Port port, boolean own, String big) {
        flagDue = endless.passed(own, counted()).flag();
        endless.team(together.depth(), counted());
        together.deepest(run.player, endless.deepest(), together.depth());
        aim();
        hopping = true;
        waiting = false;
        hopAt = port.tick();
        landing.reset();
        if (together.goOver() && !overTold) {
            tellOver(port);
            return;
        }
        port.title(big, DropperText.hearts(together.hearts()), 25);
    }

    /** Endless: the hearts are gone: how deep it was, and the way to a new go. Falling on changes nothing. */
    private void tellOver(Port port) {
        overTold = true;
        overAt = port.tick();
        int reached = together == null ? endless.reached() : together.reached();
        port.title(DropperText.overTitle(reached), endless.newBest() ? DropperText.NEW_BEST : DropperText.OVER_SUBTITLE, 70);
        port.chat(DropperText.over(reached, endless.newBest(), overKit() != Kit.FUN));
        port.sound(Cue.CHOICE);
        give(port, overKit());
    }

    private Kit overKit() {
        return together != null && !together.leads(run.player) ? Kit.FUN : Kit.AGAIN;
    }

    /** Whether the kit in hand is still the one a go that is over asks for: the leader may have left, or a flag been reached. */
    private boolean overKitStands() {
        return kit == overKit() && (kit != Kit.AGAIN || kitFlags.equals(flags()));
    }

    /** Whether the run was carried past a level with its group (it has no time, and reads kindly at the end). */
    boolean carried() {
        return carried;
    }

    /**
     * Whether a carried run is a finish all the same: the player landed at least half of the levels by themselves. It
     * has no time and no board, but its star and the set's first-finish tokens ({@link TrialFinish#helped}): bonking a
     * few times on one hard level in the company of somebody quicker must not cost a small child the whole run.
     */
    boolean helpedFinish() {
        return carried && carriedLevels * 2 <= DropperLayout.levels(course);
    }

    /** The group it drops with, or {@code null}. */
    DropTogether together() {
        return together;
    }

    /**
     * Dropping together, the shared 3-2-1: true while the run still waits on the first ledge for the others
     * ({@link DropTogether#go}); the countdown starts over from the top each tick it waits.
     */
    boolean waitsForGroup(Port port) {
        if (together == null || stage != Stage.TIMED) {
            return false;
        }
        if (endless != null && startTogether(port)) {
            return true; // to the ledge the leader picked: the 3-2-1 waits for everybody there
        }
        if (together.go(run.player, port.tick())) {
            return false;
        }
        if (++ticks % BAR_EVERY == 1) {
            port.actionBar(!together.asking() ? DropperText.WAIT_START_BAR : kit == Kit.WHERE ? DropperText.WHERE_BAR
                    : DropperText.whereBar(together.leaderName()));
        }
        return true;
    }

    /**
     * Dropping together: the level is done for the group and this run hasn't landed in its pool. It is carried
     * along: its pool counts as reached (so the run goes on from the next ledge), it will have no time
     * ({@link TimeTrials} judges a carried run at its finish), and it hops with the others; past the last pool, it
     * finishes with them.
     */
    private void carry(Port port, int level) {
        Progress pr = run.progress;
        long nanos = pr.lastNanos();
        Progress.Reached r;
        do {
            r = pr.reachNext(nanos);
        } while (r != null && !DropperLayout.isPool(r.index()));
        carried = true;
        carriedLevels++;
        together.carried(run.player, level);
        landing.reset();
        if (r == null || r.finish()) {
            port.finish(nanos);
            return;
        }
        hopping = true;
        waiting = false;
        hopAt = port.tick();
        port.sound(Cue.SPLASH);
        port.title(DropperText.CARRY_TITLE, DropperText.CARRY_SUBTITLE, 30);
    }

    /**
     * One tick while the clock runs: the hop when it is due (and done once its teleport has landed),
     * else the landing watch.
     */
    void running(Port port, Point here, boolean inWater) {
        if (stage != Stage.TIMED || !run.running()) {
            return; // not started, or finished: nothing to watch
        }
        if (endless != null) {
            // the leader's new go is everyone's, on the same tick; else the first tick after Go
            if (!followNewGo(port) && aimed != run.progress) {
                aim();
            }
            if (overTold && !overKitStands()) {
                give(port, overKit()); // the leader left, or a flag was reached for fun
            }
        }
        if (hopping && waiting) {
            if (together == null || together.released(waitLevel, port.tick())) {
                if (endless != null) {
                    groupNext(port, true, DropperText.levelTitle(endless.level() + 1));
                    return;
                }
                waiting = false;
                hopAt = port.tick(); // everyone goes to the next ledge on this tick
                port.title(DropperText.levelTitle(waitLevel + 2), DropperText.levelSubtitle(DropperLayout.levels(course)),
                        25);
            }
            return;
        }
        if (hopping) {
            if (hopAt >= 0 && port.tick() >= hopAt) {
                hopAt = port.teleport(DropperLayout.stand(course, level())) ? -1 : port.tick() + 1;
            } else if (hopAt < 0 && !run.suspended) {
                hopping = false; // the hop's teleport landed: the next move starts on the ledge
                landing.reset();
                if (flagDue) {
                    flagDue = false;
                    port.flag();
                }
            }
            return;
        }
        if (run.suspended || here == null) {
            landing.reset();
            return;
        }
        int level = level();
        int count = endless != null ? endless.level() - 1 : level; // an endless group counts levels, never shafts
        if (together != null && run.progress != null && !together.landed(run.player, count)
                && together.released(count, port.tick())) {
            if (endless != null) {
                together.carried(run.player, count);
                port.sound(Cue.SPLASH);
                groupNext(port, false, DropperText.CARRY_TITLE);
                return;
            }
            carry(port, level); // the others have landed and waited: on we go together
            return;
        }
        if (endless != null && together != null && !overTold && together.goOver()) {
            tellOver(port); // the last heart went on a level nobody could land
        }
        Course.Mark ledge = DropperLayout.ledgeOf(course, level);
        boolean water = inWater || DropperLayout.inPool(DropperLayout.poolOf(course, level), here);
        if (ledge != null && landing.tick(here.y(), ledge.y(), DropperRules.inShaft(ledge, here), water, port.grounded())) {
            bonk(port, DropperRules.Why.LANDING);
        }
    }

    /**
     * Something went wrong ({@code why}): in the practice drop it ends the practice; in the timed run
     * it is a bonk, when {@link DropperRules#counts} says so: back to the top of this level, one more
     * bonk, the clock running. The first bonk of a run adds the steering tip. A bonk whose teleport
     * couldn't be made isn't one: nothing is counted or shown, and the next try waits
     * {@link DropperRules#BONK_GAP} ticks (a landing, the void, or Time Trials' own send-back).
     *
     * @return whether it did anything
     */
    boolean bonk(Port port, DropperRules.Why why) {
        if (stage == Stage.PRACTICE) {
            endPractice(port, PracticeEnd.BONKED);
            return true;
        }
        if (run.running() && followNewGo(port)) {
            return true; // it was a bonk in a go that is over: the new one doesn't know of it
        }
        long now = port.tick();
        if (stage != Stage.TIMED || !DropperRules.counts(run.running(), hopping, run.suspended, now, lastBonk)) {
            return false;
        }
        lastBonk = now; // a failed teleport is tried again only after the gap, not every tick
        landing.reset();
        int level = level();
        boolean free = endless != null && why == DropperRules.Why.KIT && onLedge(level);
        if (!port.teleport(DropperLayout.stand(course, level))) {
            return false; // not sent back: no bonk to count
        }
        if (free) {
            return true; // still on the ledge: nothing was fallen, nothing is lost
        }
        bonks++;
        if (endless != null) {
            port.sound(Cue.BONK);
            if (together != null) {
                together.bonked(run.player, endless.level() - 1);
                port.title(DropperText.BONK_TITLE, DropperText.hearts(together.hearts()), 20);
            } else if (endless.bonked()) {
                tellOver(port);
            } else {
                port.title(DropperText.BONK_TITLE, DropperText.hearts(endless.hearts()), 20);
            }
            tip(port);
            return true;
        }
        port.title(DropperText.BONK_TITLE, DropperText.bonkSubtitle(level + 1), 30);
        port.sound(Cue.BONK);
        tip(port);
        return true;
    }

    /** The first bonk of a run adds the steering tip. */
    private void tip(Port port) {
        if (!tipShown) {
            tipShown = true;
            port.chat(DropperText.TIP);
        }
    }

    /** Whether the player still stands on (or jumps over) the ledge of {@code level}. */
    private boolean onLedge(int level) {
        Point at = run.progress == null ? null : run.progress.last();
        Course.Mark ledge = DropperLayout.ledgeOf(course, level);
        return at != null && ledge != null && DropperRules.inShaft(ledge, at) && at.y() >= ledge.y() - LEFT_LEDGE;
    }

    /**
     * Back to the top of this level without a bonk (the run was moved by someone else, or its own
     * teleport never came): where Time Trials' "send back" goes for a dropper.
     */
    boolean back(Port port) {
        landing.reset();
        return port.teleport(DropperLayout.stand(course, stage == Stage.TIMED ? level() : 0));
    }

    /** The clock line: "&amp;e0:12.4 &amp;7· level 2 of 5 · 1 bonk". */
    String clockLine(long nanos) {
        if (waiting && together != null) {
            return DropperText.waitingFor(together.waitingFor(waitLevel), -1); // in the pool, until the others land
        }
        if (endless != null) {
            return DropperText.endlessBar(together != null ? together.hearts() : endless.hearts(), endless.level(), run.test,
                    run.voided != null);
        }
        return DropperText.clock(run.elapsedMs(nanos), level() + 1, DropperLayout.levels(course), bonks, run.test,
                run.voided != null);
    }

    /** The run is over, however it ended: off the no-push team, and collidable again as before. Once. */
    void end(Port port) {
        if (released) {
            return;
        }
        released = true;
        if (together != null) {
            together.left(run.player); // nothing once it finished: the group never waits for someone gone
        }
        port.noPush(false);
        port.collidable(collidableBefore);
    }

    /** Whether {@link #end} has run. */
    boolean ended() {
        return released;
    }
}
