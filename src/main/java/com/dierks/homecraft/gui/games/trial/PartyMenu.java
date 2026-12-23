package com.dierks.homecraft.gui.games.trial;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseText;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.trial.TrialKind;
import org.bukkit.inventory.ItemStack;
import com.dierks.homecraft.games.cup.live.CupLink;
import com.dierks.homecraft.games.trial.Course;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.games.trial.PartyRace;
import com.dierks.homecraft.games.trial.PartyRaces;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.trial.Warmup;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * A line-up's screen (54; owner decision D4's lobby, and from 0.68.0 a group's SETUP STEP for a race or a drop
 * together): who's coming and the leader's one big Go.
 *
 * <p>4 what it is ("Race together: River Run - 3 coming", free and just for fun); 11 the last race's results; 12-14
 * the big green Go (the leader's: it is the group's Go, so friends get their countdown and family just comes; grey
 * with the reason in its NAME otherwise); 15 End the race (the leader's, while one is on: a race waits for everyone);
 * 19-25 and 28-34 everyone coming, in order, the leader marked; 37 Watch, while the Clubhouse is open (WP-CH); 38 Ask
 * a friend (they join the GROUP, with one tap); 39 Take a rider, on a boat course while ride along is on (WP-CH); 42
 * straight to the 3-2-1, or a warm-up first (the leader's choice; never on a Dropper); 44 this week's Cup on the
 * course, when it runs one; 49 the way out. There is no "Leave the party" and no "Ready": nobody is kept in a
 * line-up (it follows the group), and the Go doesn't wait on anyone tapping a word. It repaints every second. Every
 * key fact is in an item NAME for Bedrock.
 */
public final class PartyMenu extends GameMenu {

    /** Where the members go: the middle two rows, seven each. */
    static final int[] MEMBER_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    /** This week's Cup on the party's course (the course screen's own Cup item). */
    public static final int CUP_SLOT = 44;
    /** WP-CH: "Watch", while the Clubhouse is open (0.68.0: "Go to the Clubhouse" is gone - Go takes the group). */
    public static final int WATCH_SLOT = 37;
    /** WP-CH: "Take a rider (back seat)" on a boat course's party. */
    public static final int RIDER_SLOT = 39;
    /** The Cup item is read again at most this often (it reads the Cup's rows), not on every repaint. */
    static final long CUP_EVERY_MS = 5_000;

    private final TimeTrials trials;
    private final PartyRaces party;
    private CupLink.Button cup;
    private long cupAt = Long.MIN_VALUE / 2;

    public PartyMenu(HomeCraftManagement plugin, TimeTrials trials, Player viewer, Runnable back) {
        super(plugin, trials, viewer, back);
        this.trials = trials;
        this.party = trials.party();
        init(54, Text.of(MenuStyle.title("Play together")));
    }

    @Override
    public void open(Player player) {
        super.open(player);
        ticker(20, this::refresh);
    }

    @Override
    protected void build() {
        fill();
        PartyLobby lobby = party.lobby(viewer.getUniqueId());
        if (lobby == null) {
            set(22, Menus.icon(Material.PAPER, "&7That game has moved on &8- pick one on Play together"), null);
            exitTile();
            return;
        }
        UUID me = viewer.getUniqueId();
        boolean host = lobby.isHost(me);
        boolean racing = party.busy(me);
        Course raced = trials.course(lobby.course());
        boolean dropper = raced != null && raced.kind() == TrialKind.DROPPER;
        boolean endless = com.dierks.homecraft.games.trial.EndlessScores.is(raced);
        String course = party.courseName(lobby);
        PlayTogether together = PlayTogether.of(plugin.games());
        set(4, Menus.icon(Material.CAKE, (dropper ? "&dDrop together: " : "&dRace together: ") + course + " &7- "
                + lobby.size() + " coming", "&7Free, just for fun: no entry, no prizes.",
                endless ? "&73 hearts for all of you: a level costs one"
                : "&7Your time also counts on the course,", endless ? "&7only when nobody lands it without a bonk."
                : "&7like any run.", "&7Leader: &f" + party.name(lobby.host())),
                null);

        List<PartyRace.Line> last = party.lastResults(lobby);
        if (!last.isEmpty()) {
            PartyRace.Line first = last.get(0);
            String won = first.result() == PartyRace.Result.FINISHED ? "won by " + first.name() : "no finishers";
            set(11, Menus.icon(Material.OAK_SIGN, "&eLast race &7- " + won, "&7Click for the results."),
                    e -> new PartyResultsMenu(plugin, trials, viewer, course, last).open(viewer));
        }

        if (racing) {
            List<String> still = party.stillRacing(lobby);
            set(13, Menus.icon(Material.CLOCK, (dropper ? "&eDropping now &7- " : "&eRacing now &7- ") + course
                    + (still.isEmpty() ? "" : " &7(still going: " + String.join(", ", still) + ")")), null);
            if (host) { // 0.68.0: the race waits for everyone; this is the leader's clear way to end it
                set(15, Menus.icon(Material.RED_CONCRETE, dropper ? "&c&lEnd the drop" : "&c&lEnd the race",
                        "&7Everyone still going stops.", "&7What they hadn't finished doesn't count."), e -> {
                    party.endNow(viewer);
                    refresh();
                });
            }
        } else if (host) {
            String problem = party.startProblem(viewer);
            if (problem == null) {
                ItemStack go = Menus.glint(Menus.icon(Material.LIME_CONCRETE, startName(!last.isEmpty(), dropper),
                        dropper ? "&7Everyone to the first ledge." : "&7Everyone goes to the grid.",
                        "&7One 3-2-1 for all."), true);
                for (int slot : GO_SLOTS) { // one big green Go, three slots wide
                    set(slot, go, e -> {
                        viewer.closeInventory();
                        if (together != null) {
                            plugin.games().guard(together, () -> together.goLineUp(viewer,
                                    com.dierks.homecraft.games.group.GroupCatalog.TRIALS, lobby.course()));
                        } else {
                            party.start(viewer);
                        }
                    });
                }
            } else {
                set(13, Menus.icon(Material.GRAY_DYE, "&7Go &8- " + problem, "&7Alone? An NPC racer joins you",
                        "&7in a moment (if they are on)."), e -> plugin.games().tell(viewer, Refusal.of(problem)));
            }
        } else {
            set(13, Menus.icon(Material.GRAY_DYE, "&7Waiting for " + party.name(lobby.host()) + "'s Go"), null);
        }

        List<UUID> members = lobby.members();
        for (int i = 0; i < members.size() && i < MEMBER_SLOTS.length; i++) {
            UUID id = members.get(i);
            String name = party.name(id) + (lobby.isHost(id) ? " &6(leader)" : "");
            if (!racing && Clubhouse.watchesNext(plugin.games(), id, lobby.course())) {
                set(MEMBER_SLOTS[i], Menus.icon(Material.SPYGLASS, "&b" + name + " &7- watching this one"), null);
                continue;
            }
            set(MEMBER_SLOTS[i], racing ? Menus.icon(dropper ? Material.WATER_BUCKET : Material.OAK_BOAT, "&e" + name
                    + (dropper ? " &7- dropping" : " &7- racing")) : Menus.icon(Material.LIME_DYE, "&a" + name + " &7- coming"),
                    null);
        }
        npcTiles(lobby, members.size(), racing); // stage 2

        if (!racing) {
            int left = lobby.max() - lobby.size();
            if (together != null) {
                set(38, left > 0 ? Menus.icon(Material.WRITABLE_BOOK, "&a&l+ Ask a friend &7- " + left + " place"
                        + (left == 1 ? "" : "s") + " left", "&7They join your group with one tap,", "&7and are in this "
                        + (dropper ? "drop." : "race.")) : Menus.icon(Material.BOOK, "&7The " + (dropper ? "drop" : "race")
                        + " is full"), left > 0 ? e -> new com.dierks.homecraft.gui.games.group.GroupAskMenu(plugin,
                        together, viewer, 0, this::reopen).open(viewer) : null);
            }
            if (!dropper) {
                boolean warm = party.warmup(lobby);
                int seconds = trials.settings().warmupSeconds();
                String warmName = !trials.settings().warmupsOn() ? "&7Straight to the 3-2-1 &8(warm-ups are off here)"
                        : warm ? "&bWarm up first: on &7(" + Warmup.clock(seconds) + ")"
                        : "&aStraight to the 3-2-1 &7- no warm-up";
                set(42, Menus.icon(Material.CLOCK, warmName, host ? "&7Click to change." : "&7The leader chooses.",
                        "&7A warm-up is free " + Warmup.lapsWord(raced) + " before the grid,", // "runs" downhill
                        "&7never timed or counted."), host ? e -> {
                    party.toggleWarmup(viewer);
                    refresh();
                } : null);
                CupLink.Button b = cupButton(lobby);
                if (b != null) {
                    set(CUP_SLOT, b.icon(), e -> b.click().run());
                }
            }
        }
        clubButtons(clubSlots(Clubhouse.offered(plugin.games()), raced != null
                && com.dierks.homecraft.games.trial.RideAlong.offered(plugin.games(), raced.kind()), racing,
                trials.onRun(me)), raced, racing); // WP-CH
        exitTile();
    }

    /** The big green Go: the middle of the second row, three slots wide. */
    static final int[] GO_SLOTS = {12, 13, 14};

    /**
     * Stage 2: the party's NPC players after its members, each "Pip ⚙ NPC ★ - ready" (the gear, the word and its
     * stars in the NAME, for Bedrock).
     */
    private void npcTiles(PartyLobby lobby, int from, boolean racing) {
        com.dierks.homecraft.games.cpu.CpuPlayers npcs = com.dierks.homecraft.games.cpu.CpuPlayers.any(plugin.games());
        List<UUID> ids = lobby.npcs();
        for (int k = 0; k < ids.size() && from + k < MEMBER_SLOTS.length; k++) {
            com.dierks.homecraft.games.cpu.CpuPlayer c = com.dierks.homecraft.games.cpu.CpuRoster.byId(ids.get(k));
            if (c == null) {
                continue;
            }
            String name = com.dierks.homecraft.games.cpu.CpuRoster.tagged(npcs == null ? c.name() : npcs.name(c))
                    + " &e" + c.level().starText();
            set(MEMBER_SLOTS[from + k], Menus.icon(Material.ARMOR_STAND, "&b" + name + (racing ? " &7- racing"
                    : " &7- ready"), "&7An NPC player: races for fun,", "&7never on a board.",
                    "&7A friend who joins takes its place."), null);
        }
    }

    /**
     * The Go tile's NAME (0.68.0): "Go!" in big letters, "Go again!" after a race of this line-up; a Dropper's says
     * what it is.
     */
    static String startName(boolean raced, boolean dropper) {
        return "&a&l▶ " + (raced ? "Go again!" : "Go!") + (dropper ? " &7- drop together" : " &7- race together");
    }

    /**
     * Which of the Clubhouse's items show (WP-CH), like the other pre-race items: before the race, Watch (37)
     * and, on a boat course, Take a rider (39). While the race is on, Take a rider is hidden as Ask a friend,
     * Warm up and the Cup are (nobody joins a race under way, and a driver can't take a rider mid-race); Watch
     * stays for a member who isn't in the race, since watching live is for a race going on, and is hidden from
     * a racer.
     */
    static java.util.Set<Integer> clubSlots(boolean clubhouseOpen, boolean ridersOffered, boolean racing,
                                            boolean viewerRacing) {
        java.util.Set<Integer> out = new java.util.TreeSet<>();
        if (clubhouseOpen && !viewerRacing) {
            out.add(WATCH_SLOT);
        }
        if (ridersOffered && !racing) {
            out.add(RIDER_SLOT);
        }
        return out;
    }

    /** WP-CH: the Clubhouse's items in {@code slots}. */
    private void clubButtons(java.util.Set<Integer> slots, Course c, boolean racing) {
        if (slots.contains(WATCH_SLOT)) {
            boolean next = !racing && c != null; // before it starts: this one only, and a second tap takes it back
            boolean on = next && Clubhouse.watchesNext(plugin.games(), viewer.getUniqueId(), c.id());
            set(WATCH_SLOT, Menus.glint(Menus.icon(Material.SPYGLASS, on ? ClubhouseText.WATCH_UNDO
                    : ClubhouseText.WATCH_BUTTON, "&7Watch this one and the results", "&7without playing this time."), on),
                    e -> {
                        viewer.closeInventory();
                        if (next) {
                            Clubhouse.watchNext(plugin.games(), viewer, c.id(), c.name());
                        } else {
                            Clubhouse.watch(plugin.games(), viewer);
                        }
                    });
        }
        if (slots.contains(RIDER_SLOT) && c != null) {
            set(RIDER_SLOT, Menus.icon(Material.OAK_BOAT, com.dierks.homecraft.games.trial.RideAlong.BUTTON,
                    "&7A friend rides in the back of your", "&7boat: not a racer, not counted."),
                    e -> com.dierks.homecraft.games.trial.RideAlong.take(plugin.games(), viewer, c.id(),
                            com.dierks.homecraft.games.trial.RideAlong.Purpose.PARTY, this::reopen));
        }
    }

    /** The Cup's item for the party's course, read again every few seconds; {@code null} when none runs. */
    private CupLink.Button cupButton(PartyLobby lobby) {
        long now = System.currentTimeMillis();
        if (now - cupAt >= CUP_EVERY_MS) {
            Course c = trials.course(lobby.course());
            cup = c == null ? null : CupLink.button(plugin.games(), viewer, c, this::reopen);
            cupAt = now;
        }
        return cup;
    }

    /**
     * "Play together" on a course's screen (0.68.0; it was "Race with friends" and "Challenge someone"): the key
     * fact in the NAME, and who would come.
     */
    public static org.bukkit.inventory.ItemStack tile(HomeCraftManagement plugin, TimeTrials trials, Player viewer,
                                                     Course course) {
        boolean dropper = course != null && course.kind() == TrialKind.DROPPER;
        PlayTogether together = PlayTogether.of(plugin.games());
        int group = together == null ? 1 : together.members(viewer.getUniqueId()).size();
        return Menus.icon(Material.CAKE, "&dPlay together &7- " + (group > 1 ? "your group of " + group
                : "free, up to " + trials.settings().partyMax()), dropper ? "&7Drop together: everyone in the shaft,"
                : "&7Race together: one 3-2-1 for everyone,", dropper ? "&7and whoever lands waits for the others."
                : "&7and nobody is cut off at the end.", com.dierks.homecraft.games.trial.EndlessScores.is(course)
                ? "&7You have 3 hearts together." : "&7Your time counts as a normal run.",
                "&7No entry and no prizes - just fun.");
    }

    private void reopen() {
        new PartyMenu(plugin, trials, viewer, back).open(viewer);
    }
}
