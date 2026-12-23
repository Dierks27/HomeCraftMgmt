package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.NoPush;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Where Time Trials meets the Dropper on the server (EVENTS-DROPPER-SPEC §B.1.7, the practice drop
 * of EVENTS-OWNER-DECISIONS D3): the one call per hook {@link TimeTrials} makes for a dropper run,
 * the player-side {@link DropperRun.Port}, the Dropper's kits and the fall-damage bonk. Every rule
 * is {@link DropperRun}'s (pure, tested); this class only reads the player and does what it says.
 *
 * <p>Everything here runs inside Time Trials' own handlers, ticks and kit clicks, so it is inside
 * the game's guard like the rest of the game: a bug closes Time Trials, never the server.
 */
final class DropperHooks {

    private final TimeTrials trials;
    /** The games' no-push team ({@code GamesService.noPush()}), or {@code null}: none (a test). */
    private final Supplier<NoPush> noPush;
    /** A run's player as a {@link DropperRun.Port}: the live one, or a test's. */
    private final BiFunction<Player, TrialRun, DropperRun.Port> ports;
    /** The pools the flow guard holds in ({@link #pools}), the course list they came from, and when. */
    private static final long POOLS_EVERY_NANOS = 1_000_000_000L;
    private DropperPools pools = DropperPools.NONE;
    private List<Course> poolsFrom;
    private long poolsRead;

    DropperHooks(TimeTrials trials) {
        this(trials, null, null);
    }

    /**
     * With the no-push team and the player-side port a test gives ({@code null}: the live ones), so
     * the hooks' routing runs with no server.
     */
    DropperHooks(TimeTrials trials, Supplier<NoPush> noPush, BiFunction<Player, TrialRun, DropperRun.Port> ports) {
        this.trials = trials;
        this.noPush = noPush != null ? noPush : () -> trials == null ? null : trials.games().noPush();
        this.ports = ports != null ? ports : this::livePort;
    }

    // ---- the hooks ------------------------------------------------------------------------------

    /** A dropper run begins on level 1's ledge: not collidable, and the practice drop's offer (or not). */
    DropperRun start(Player p, TrialRun run) {
        if (EndlessScores.is(run.course)) {
            EndlessDrop endless = new EndlessDrop(DropperLayout.levels(run.course), run.course.gen().editionKey(),
                    run.test ? null : book(run.player));
            return DropperRun.start(run, port(p, run), false, run.together, endless);
        }
        return DropperRun.start(run, port(p, run), DropperRun.offers(trials.settings()), run.together);
    }

    /** {@code player}'s Endless Dropper records ({@link EndlessScores}): a row is written as its number rises. */
    private EndlessDrop.Book book(UUID player) {
        return new EndlessDrop.Book() {
            @Override
            public long read(String board) {
                Long best = trials.games().scores().best(player, EndlessScores.GAME, board);
                return best == null ? 0 : best;
            }

            @Override
            public void write(String board, int level) {
                trials.games().scores().submit(player, EndlessScores.GAME, board, level, false);
            }
        };
    }

    /** The countdown's tick: true while the offer or the practice drop holds it (nothing counts down). */
    boolean countdown(Player p, TrialRun run) {
        DropperRun d = run.drop;
        if (d != null && d.waitsForGroup(port(p, run))) {
            run.countdown = TimeTrials.COUNTDOWN_TICKS + 1; // 0.68.0: one 3-2-1 for the group, once all are here
            return true;
        }
        if (d == null || !d.holdsCountdown()) {
            return false;
        }
        d.waiting(port(p, run), feet(p), inWater(p));
        return true;
    }

    /** The running tick: the hop, and the landing watch. */
    void running(Player p, TrialRun run) {
        if (run.drop != null) {
            run.drop.running(port(p, run), feet(p), inWater(p));
        }
    }

    /** A move: the practice drop's splash, or the timed run's splash, hop landing and floor. */
    void moved(Player p, TrialRun run, Location to) {
        DropperRun d = run.drop;
        if (d == null || to == null || to.getWorld() == null || !to.getWorld().getName().equals(run.course.world())) {
            return;
        }
        Point at = new Point(to.getX(), to.getY(), to.getZ());
        if (d.stage() == DropperRun.Stage.PRACTICE) {
            d.practiceMove(port(p, run), at);
        } else if (run.running()) {
            d.moved(port(p, run), at, System.nanoTime());
        }
    }

    /**
     * A Dropper kit item: the offer's two, the practice drop's "Start timed run", and "Back to the
     * top" (a bonk). False when it isn't the Dropper's to answer (Time Trials says "Wait for the
     * countdown." as for any course).
     */
    boolean kit(Player p, TrialRun run, String action) {
        DropperRun d = run.drop;
        if (d == null || action == null) {
            return false;
        }
        switch (action) {
            case DropperRun.PRACTICE_ACTION -> d.choose(port(p, run), true);
            case DropperRun.STRAIGHT_ACTION -> d.choose(port(p, run), false);
            case DropperRun.TIMED_ACTION -> d.skipPractice(port(p, run));
            case DropperRun.BACK_ACTION -> {
                if (!run.running() && d.stage() != DropperRun.Stage.PRACTICE) {
                    return false;
                }
                d.bonk(port(p, run), DropperRules.Why.KIT);
            }
            case DropperRun.NEW_GO_ACTION -> d.again(port(p, run), 1);
            default -> {
                int from = flagLevel(action);
                if (from <= 1) {
                    return false;
                }
                d.again(port(p, run), from);
            }
        }
        return true;
    }

    /**
     * What a finished run comes to once its time is judged: one that would count, but was carried past a level with its
     * group, has no time ({@link DropperRun#CARRIED}); anything else stays as it was judged.
     */
    static FairPlay.Verdict judged(TrialRun run, FairPlay.Verdict v) {
        return run.drop != null && run.drop.carried() && v.counts()
                ? new FairPlay.Verdict(FairPlay.Kind.VOID, DropperRun.CARRIED) : v;
    }

    /** The level a flag's action starts on ("dropper_flag_16"), or 0 for any other action. */
    static int flagLevel(String action) {
        if (!action.startsWith(DropperRun.FLAG_ACTION)) {
            return 0;
        }
        try {
            return Integer.parseInt(action.substring(DropperRun.FLAG_ACTION.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Something else went wrong for the run (the void, a fall past the floor): a bonk.
     *
     * @return whether it was one (false: not now, like while the run's own teleport is on its way)
     */
    boolean bonk(Player p, TrialRun run, DropperRules.Why why) {
        return run.drop != null && run.drop.bonk(port(p, run), why);
    }

    /**
     * A fall-damage event (the kit guard cancelled it, so this sees it at MONITOR with the cancelled
     * ones): a landing on anything but water, a bonk.
     */
    void hurt(EntityDamageEvent e) {
        hurt(e.getCause(), e.getEntity());
    }

    /** {@link #hurt(EntityDamageEvent)} by its cause and who was hurt: only a runner's fall is a bonk. */
    void hurt(EntityDamageEvent.DamageCause cause, Entity entity) {
        if (cause != EntityDamageEvent.DamageCause.FALL || !(entity instanceof Player p)) {
            return;
        }
        TrialRun run = trials.run(p.getUniqueId());
        if (run != null && run.drop != null) {
            run.drop.bonk(port(p, run), DropperRules.Why.FALL_DAMAGE);
        }
    }

    /**
     * A fluid flowing, in any world (Time Trials' own handler, so it works with Fresh Courses on or
     * off): one whose source is a Dropper course's water never moves, so breaking a pool's wall can't
     * spill it ({@link DropperPools}). Anywhere else is a quick no.
     */
    void flow(BlockFromToEvent e) {
        if (held(e, pools())) {
            e.setCancelled(true);
        }
    }

    /** Whether {@code e}'s fluid is a Dropper's water in {@code pools} (its source, {@code getBlock}). */
    static boolean held(BlockFromToEvent e, DropperPools pools) {
        Block from = e.getBlock();
        World w = from == null ? null : from.getWorld();
        return w != null && pools.covers(w.getName()) && pools.holds(w.getName(), from.getX(), from.getY(), from.getZ());
    }

    /** Every Dropper course's pools, read again at most once a second (the course list is cached). */
    private DropperPools pools() {
        long now = System.nanoTime();
        if (poolsRead == 0 || now - poolsRead >= POOLS_EVERY_NANOS) {
            poolsRead = now;
            try {
                List<Course> courses = trials == null ? List.of() : trials.courses();
                if (courses != poolsFrom) {
                    poolsFrom = courses;
                    pools = DropperPools.of(courses);
                }
            } catch (RuntimeException e) {
                // the courses can't be read now: the pools last read stay held (a flow never closes Time Trials)
            }
        }
        return pools;
    }

    /** Time Trials' "send back" for a dropper: the top of the level it is on, never a bonk. */
    boolean back(Player p, TrialRun run) {
        return run.drop != null && run.drop.back(port(p, run));
    }

    /**
     * The last splash was judged: the bonk line (and, when a gold time earned 2 stars because the run
     * bonked on a Hard dropper, the line that says why); for a run that counted, the splash title (with
     * its stars on a Fresh course), and a clean drop tells the achievements ({@code game_dropper_clean}).
     */
    void finished(Player p, TrialRun run, long ms, boolean counted, int stars, boolean bonkCapped) {
        DropperRun d = run.drop;
        if (d == null) {
            return;
        }
        if (d.together() != null) {
            d.together().finished(run.player, ms, counted); // 0.68.0: the group's own summary
        }
        if (d.carried()) {
            return; // carried along with the group: its kind lines were said at the finish, never a bonk count
            // (nor a clean drop, whatever it earned)
        }
        p.sendMessage(Text.of(DropperText.bonks(d.bonks())));
        if (!counted) {
            return; // a test, void or stale run keeps Time Trials' own title, and never a clean drop
        }
        if (bonkCapped) {
            p.sendMessage(Text.of(DropperText.GOLD_BUT_BONK));
        }
        TimeTrials.title(p, DropperText.SPLASH_TITLE, DropperText.splashSubtitle(ms, stars), 50);
        if (d.clean()) {
            String course = run.course.id();
            trials.games().tellProgress(g -> g.dropperClean(p, course));
        }
    }

    /**
     * The run is over however it ended: off the no-push team and collidable as before (once). A player
     * who has gone is still taken off the team (it is saved with the world's scoreboard); there is no
     * collidability to give back (it isn't saved with them).
     */
    void end(TrialRun run, Player p) {
        if (run == null || run.drop == null || run.drop.ended()) {
            return;
        }
        if (p == null || !p.isOnline()) {
            run.drop.end(new Offline(team(), run.player));
            return;
        }
        run.drop.end(port(p, run));
    }

    private NoPush team() {
        try {
            return noPush == null ? null : noPush.get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- the kits -------------------------------------------------------------------------------

    /**
     * Hand the player one of the Dropper's kits: slot 0 in hand, and "Leave game" in 8 ({@code fromClub}: its
     * second click goes back to the Clubhouse, as the lore says; 0.38.3).
     */
    void giveKit(Player p, DropperRun.Kit kit, boolean fromClub) {
        giveKit(p, kit, List.of(), fromClub);
    }

    /** {@link #giveKit(Player, DropperRun.Kit, boolean)} with the levels its flags start on, the deepest first. */
    void giveKit(Player p, DropperRun.Kit kit, List<Integer> flags, boolean fromClub) {
        PlayerInventory inv = p.getInventory();
        kit(KitItems.slots(inv), kit, flags, action -> kitItem(action, fromClub));
        inv.setHeldItemSlot(0);
    }

    /**
     * One of the Dropper's kits into {@code inv}: slot 0 (and 1 for the offer), the flags and the top on the
     * Endless Dropper, and "Leave game" in 8. The slots between are otherwise the first empty ones of the whole
     * run, where an auction win or a Mini lands mid-session: a kit change takes only kit items out of them, and a
     * kit item goes in only once their thing has moved aside (final gate #16).
     *
     * <p>Before a go the deepest flag comes first and the top last, so a stray click never starts a child further up
     * than they have been. Once a go is over, "Back to the ledge" stays where it was the whole time, in hand, and the
     * new goes start {@value #AGAIN_SLOT} slots on: they have to be reached for.
     *
     * @param flags the levels the flags start on, the deepest first ({@link EndlessDrop#FLAGS} at most)
     */
    static <I> void kit(KitItems.Slots<I> inv, DropperRun.Kit kit, List<Integer> flags, Function<String, I> item) {
        for (int slot = 1; slot < 8; slot++) {
            KitItems.clear(inv, slot);
        }
        switch (kit) {
            case OFFER -> {
                KitItems.put(inv, 0, item.apply(DropperRun.PRACTICE_ACTION));
                KitItems.put(inv, 1, item.apply(DropperRun.STRAIGHT_ACTION));
            }
            case PRACTICE -> KitItems.put(inv, 0, item.apply(DropperRun.TIMED_ACTION));
            case DROP -> KitItems.put(inv, 0, item.apply(DropperRun.BACK_ACTION));
            case ENDLESS -> KitItems.put(inv, 0, item.apply(LEDGE_ITEM));
            case WHERE -> goes(inv, 0, flags, item);
            case AGAIN -> {
                KitItems.put(inv, 0, item.apply(LEDGE_FREE_ITEM));
                goes(inv, AGAIN_SLOT, flags, item);
            }
            case FUN -> KitItems.put(inv, 0, item.apply(LEDGE_FREE_ITEM));
        }
        KitItems.put(inv, 8, item.apply(LEAVE_ACTION));
    }

    /** Where a new go starts from, from slot {@code at} on: each flag, the deepest first, then the top. */
    private static <I> void goes(KitItems.Slots<I> inv, int at, List<Integer> flags, Function<String, I> item) {
        for (int from : flags) {
            KitItems.put(inv, at++, item.apply(DropperRun.FLAG_ACTION + from));
        }
        KitItems.put(inv, at, item.apply(DropperRun.NEW_GO_ACTION));
    }

    /** The first slot of the new goes once a go is over. */
    static final int AGAIN_SLOT = 3;

    /** Endless' "Back to the ledge": the same action as "Back to the top", in the words of a go with hearts. */
    static final String LEDGE_ITEM = "ledge";
    /** ...and of one whose hearts are gone. */
    static final String LEDGE_FREE_ITEM = "ledge_free";

    /** The kit's "Leave game" (the kit guard answers it for every game). */
    static final String LEAVE_ACTION = "leave";

    /** The Dropper's kit item for {@code action}. */
    private ItemStack kitItem(String action, boolean fromClub) {
        return switch (action) {
            case DropperRun.PRACTICE_ACTION -> item(action, Material.LIGHT_BLUE_DYE, DropperText.PRACTICE_ITEM,
                    DropperText.PRACTICE_LORE);
            case DropperRun.STRAIGHT_ACTION -> item(action, Material.LIME_DYE, DropperText.STRAIGHT_ITEM,
                    DropperText.STRAIGHT_LORE);
            case DropperRun.TIMED_ACTION -> item(action, Material.CLOCK, DropperText.TIMED_ITEM,
                    DropperText.TIMED_LORE);
            case DropperRun.BACK_ACTION -> item(action, Material.RECOVERY_COMPASS, DropperText.BACK_ITEM,
                    DropperText.BACK_LORE);
            case LEDGE_ITEM -> item(DropperRun.BACK_ACTION, Material.RECOVERY_COMPASS, DropperText.LEDGE_ITEM,
                    DropperText.LEDGE_LORE);
            case LEDGE_FREE_ITEM -> item(DropperRun.BACK_ACTION, Material.RECOVERY_COMPASS, DropperText.LEDGE_ITEM,
                    DropperText.LEDGE_FREE_LORE);
            case DropperRun.NEW_GO_ACTION -> com.dierks.homecraft.gui.Menus.glint(item(action, Material.HEART_OF_THE_SEA,
                    DropperText.NEW_GO_ITEM, DropperText.NEW_GO_LORE), true);
            default -> flagLevel(action) > 1 ? flag(action, flagLevel(action)) : KitItems.item(trials, LEAVE_ACTION, Material.OAK_DOOR, "&cLeave game",
                    com.dierks.homecraft.games.clubhouse.ClubhouseText.leaveLore(fromClub));
        };
    }

    /** A flag to start from: a banner with its level as the number on it, as a tile shows one. */
    private ItemStack flag(String action, int level) {
        ItemStack out = item(action, Material.LIGHT_BLUE_BANNER, DropperText.flagItem(level), DropperText.FLAG_LORE);
        int n = Math.min(MAX_NUMBER, level);
        out.editMeta(m -> m.setMaxStackSize(MAX_NUMBER)); // a banner holds no more than 16 of its own
        out.setAmount(n);
        return out;
    }

    /** The most an item can show as its number. */
    private static final int MAX_NUMBER = 99;

    private ItemStack item(String action, Material m, String name, List<String> lore) {
        return KitItems.item(trials, action, m, name, lore.toArray(new String[0]));
    }

    // ---- the player's side ------------------------------------------------------------------------

    private static Point feet(Player p) {
        Location l = p.getLocation();
        return new Point(l.getX(), l.getY(), l.getZ());
    }

    private static boolean inWater(Player p) {
        try {
            return p.isInWater();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private DropperRun.Port port(Player p, TrialRun run) {
        return ports.apply(p, run);
    }

    /** The run's player as a {@link DropperRun.Port}. */
    private DropperRun.Port livePort(Player p, TrialRun run) {
        return new DropperRun.Port() {
            @Override
            public long tick() {
                return Bukkit.getCurrentTick();
            }

            @Override
            public boolean teleport(double[] stand) {
                World w = Bukkit.getWorld(run.course.world());
                if (w == null || stand == null) {
                    return false;
                }
                run.lastReset = Bukkit.getCurrentTick();
                return trials.move(p, run, new Location(w, stand[0], stand[1], stand[2], (float) stand[3],
                        (float) stand[4]));
            }

            @Override
            public void kit(DropperRun.Kit kit) {
                giveKit(p, kit, run.fromClub);
            }

            @Override
            public void kit(DropperRun.Kit kit, List<Integer> flags) {
                giveKit(p, kit, flags, run.fromClub);
            }

            @Override
            public void title(String big, String small, int stayTicks) {
                TimeTrials.title(p, big, small, stayTicks);
            }

            @Override
            public void actionBar(String line) {
                p.sendActionBar(Text.of(line));
            }

            @Override
            public void chat(String line) {
                p.sendMessage(Text.of(line));
            }

            @Override
            public void sound(DropperRun.Cue cue) {
                switch (cue) { // the plugin's sound vocabulary (Sounds never throws)
                    case SPLASH, CHOICE -> Sounds.received(p);
                    case BONK -> Sounds.refused(p);
                }
            }

            @Override
            @SuppressWarnings("deprecation") // what the player's game says, which is the question here
            public boolean grounded() {
                return p.isOnGround();
            }

            @Override
            public boolean collidable() {
                return p.isCollidable();
            }

            @Override
            public void collidable(boolean on) {
                p.setCollidable(on);
            }

            @Override
            public void noPush(boolean on) {
                NoPush team = team();
                if (team == null) {
                    return;
                }
                if (on) {
                    team.on(p);
                } else {
                    team.off(p);
                }
            }

            @Override
            public void finish(long nanos) {
                trials.finish(p, run, nanos);
            }

            @Override
            public void flag() {
                Fireworks.burstInView(p); // harmless, and bursts over the shaft, where they look
            }

            @Override
            public void share(int level) {
                trials.endlessShare(p, run, level);
            }
        };
    }

    /**
     * A player who has gone: collidability isn't saved with them, so there is nothing to give back,
     * but the no-push team is (the world's scoreboard), so they come off it by id.
     */
    private record Offline(NoPush team, UUID player) implements DropperRun.Port {

        @Override
        public void noPush(boolean on) {
            if (!on && team != null) {
                team.off(player, null);
            }
        }

        @Override
        public long tick() {
            return 0;
        }

        @Override
        public boolean teleport(double[] stand) {
            return false;
        }

        @Override
        public void kit(DropperRun.Kit kit) {
        }

        @Override
        public void title(String big, String small, int stayTicks) {
        }

        @Override
        public void actionBar(String line) {
        }

        @Override
        public void chat(String line) {
        }

        @Override
        public void sound(DropperRun.Cue cue) {
        }

        @Override
        public boolean collidable() {
            return true;
        }

        @Override
        public void collidable(boolean on) {
        }

        @Override
        public void finish(long nanos) {
        }
    }
}
