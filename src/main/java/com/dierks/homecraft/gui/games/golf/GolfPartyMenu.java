package com.dierks.homecraft.gui.games.golf;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.golf.GolfCourse;
import com.dierks.homecraft.games.golf.GolfGroup;
import com.dierks.homecraft.games.golf.GolfTogether;
import com.dierks.homecraft.games.golf.GolfLook;
import com.dierks.homecraft.games.golf.MiniGolf;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A golf line-up's screen (27; EVENTS-OWNER-DECISIONS D4's party, and from 0.68.0 a group's SETUP STEP for a round):
 * who's coming and the leader's one big Go. What "Play together" on a golf course, or a golf tile on the Play together
 * screen, opens.
 *
 * <pre>
 *  4  the course and how many are coming
 *  10-13 the players: the leader first
 *  15 Ask a friend (into the GROUP)
 *  19-21 Go (the leader; the group's Go)    22 Back/Close     24 Pick another game / End the round
 * </pre>
 *
 * There is no "Ready" and no "Leave the party" any more: a line-up follows the group and holds nobody. Every build
 * paints every slot; the facts are in the item NAMES. The layout is {@link #tiles} (pure, tested); the screen paints
 * it and wires the clicks.
 */
public final class GolfPartyMenu extends GameMenu {

    public static final int SIZE = 27;
    public static final int HEADER = 4;
    public static final int FIRST_MEMBER = 10;
    public static final int INVITE = 15;
    /** The big green Go: 20 and the slot each side of it (a thumb can't miss it). */
    public static final int START = 20;
    public static final int EXIT = 22;
    /** "Pick another game" (back to Play together), or the leader's "End the round" while one is on. */
    public static final int LEAVE = 24;

    /** One player in the party. */
    public record Member(String name, boolean host, boolean ready, boolean you) {
    }

    /**
     * The party as the screen shows it.
     *
     * @param course     the course's name
     * @param open       the party is gathering (not playing a round now)
     * @param startBlock why the viewer can't start now ({@code null}: they can)
     */
    public record View(String course, int holes, int par, List<Member> members, int max, boolean youHost,
                       boolean open, String startBlock) {

        public View {
            members = List.copyOf(members);
        }
    }

    /** One painted slot. */
    public record Tile(int slot, Material material, String name, List<String> lore) {

        public Tile {
            lore = List.copyOf(lore);
        }
    }

    private final MiniGolf golf;
    private final long partyId;

    public GolfPartyMenu(HomeCraftManagement plugin, MiniGolf golf, Player viewer, long partyId, Runnable back) {
        super(plugin, golf, viewer, back);
        this.golf = golf;
        this.partyId = partyId;
        init(SIZE, Text.of(MenuStyle.title("Golf together")));
    }

    @Override
    protected void build() {
        fill();
        exitTile();
        PartyLobby l = golf.together().lobby(partyId);
        if (l == null || !l.has(viewer.getUniqueId())) {
            set(13, Menus.icon(Material.GRAY_DYE, "&7That game has moved on", "&7Pick one on Play together."), null);
            return;
        }
        for (Tile t : tiles(view(l), back != null)) {
            if (t.slot() == EXIT || t.material() == Material.GRAY_STAINED_GLASS_PANE) {
                continue;
            }
            if (t.slot() == HEADER) { // the course's own picture, as on Play together
                set(HEADER, GolfLook.tile(plugin, viewer, l.course(), t.name(), t.lore().toArray(new String[0])), null);
                continue;
            }
            set(t.slot(), Menus.glint(Menus.icon(t.material(), t.name(), t.lore().toArray(new String[0])),
                    t.material() == Material.LIME_CONCRETE), e -> click(t.slot(), l));
        }
    }

    private View view(PartyLobby l) {
        GolfCourse c = golf.course(l.course());
        UUID me = viewer.getUniqueId();
        List<Member> members = new ArrayList<>();
        for (UUID id : l.members()) {
            members.add(new Member(GolfTogether.name(id), l.isHost(id), true, id.equals(me)));
        }
        com.dierks.homecraft.games.cpu.CpuPlayers npcs = com.dierks.homecraft.games.cpu.CpuPlayers.any(plugin.games());
        for (UUID id : l.npcs()) { // stage 2: the party's NPC players, after its members
            com.dierks.homecraft.games.cpu.CpuPlayer npc = com.dierks.homecraft.games.cpu.CpuRoster.byId(id);
            if (npc != null) {
                members.add(new Member(com.dierks.homecraft.games.cpu.CpuRoster.tagged(npcs == null ? npc.name()
                        : npcs.name(npc)) + " &e" + npc.level().starText(), false, true, false));
            }
        }
        PartyLobby.Why why = l.canStart(me);
        return new View(c == null ? l.course() : c.name(), c == null ? 0 : c.holes().size(), c == null ? 0 : c.par(),
                members, l.max(), l.isHost(me), l.state() == PartyLobby.State.OPEN,
                why == null ? null : why.message());
    }

    private void click(int slot, PartyLobby l) {
        PlayTogether together = PlayTogether.of(plugin.games());
        switch (slot) {
            case INVITE -> {
                if (together != null && l.state() == PartyLobby.State.OPEN) {
                    new com.dierks.homecraft.gui.games.group.GroupAskMenu(plugin, together, viewer, 0, this::reopen)
                            .open(viewer);
                }
            }
            case START - 1, START, START + 1 -> {
                PartyLobby.Why why = l.canStart(viewer.getUniqueId());
                if (why != null) {
                    plugin.games().tell(viewer, com.dierks.homecraft.games.Refusal.of(why.message())); // never silent
                    return;
                }
                viewer.closeInventory();
                if (together != null) {
                    plugin.games().guard(together, () -> together.goLineUp(viewer,
                            com.dierks.homecraft.games.group.GroupCatalog.GOLF, l.course())); // the group's Go
                } else {
                    golf.together().start(viewer);
                }
            }
            case LEAVE -> {
                if (l.state() == PartyLobby.State.PLAYING && l.isHost(viewer.getUniqueId())) {
                    golf.together().endNow(viewer);
                    viewer.closeInventory();
                } else if (together != null) {
                    plugin.games().guard(together, () -> together.open(viewer, null));
                }
            }
            default -> {
                // looking only
            }
        }
    }

    private void reopen() {
        new GolfPartyMenu(plugin, golf, viewer, partyId, back).open(viewer);
    }

    // ---- the layout (pure) ------------------------------------------------------------------------

    /** Every slot of the screen, in slot order. */
    public static List<Tile> tiles(View v, boolean hasBack) {
        Tile[] out = new Tile[SIZE];
        out[HEADER] = new Tile(HEADER, Material.SNOWBALL, "&dGolf together &7- " + v.course() + ", " + v.members().size()
                + " coming", List.of("&7" + MiniGolf.holes(v.holes()) + ", par " + v.par() + ".",
                "&7Everyone plays the same hole at once,", "&7each with their own ball.",
                "&7Each round counts on its own, as always."));
        for (int i = 0; i < GolfGroup.MAX; i++) {
            int slot = FIRST_MEMBER + i;
            if (i < v.members().size()) {
                Member m = v.members().get(i);
                out[slot] = new Tile(slot, Material.PLAYER_HEAD, (m.you() ? "&a" : "&f") + m.name()
                        + (m.you() ? " &7(you)" : "") + (m.host() ? " &7- leader" : ""),
                        List.of(v.open() ? "&aComing along." : "&ePlaying now."));
            } else {
                out[slot] = new Tile(slot, Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7A free spot",
                        List.of("&7Ask a friend to fill it."));
            }
        }
        int reals = 0; // stage 2: an NPC gives its place to a friend, so only real players fill the round
        for (Member m : v.members()) {
            reals += m.name().contains(com.dierks.homecraft.games.cpu.CpuRoster.MARKER) ? 0 : 1;
        }
        boolean full = reals >= v.max();
        out[INVITE] = !v.open() ? new Tile(INVITE, Material.GRAY_DYE, "&7Playing now", List.of("&7Ask after the round."))
                : full ? new Tile(INVITE, Material.GRAY_DYE, "&7The round is full &8(" + v.max() + ")", List.of())
                : new Tile(INVITE, Material.WRITABLE_BOOK, "&a&l+ Ask a friend", List.of("&7Pick someone to ask.",
                "&7They join your group with one tap,", "&7and are in this round.", "&eClick to pick"));
        String host = null;
        for (Member m : v.members()) {
            if (m.host()) {
                host = m.name();
            }
        }
        Tile go = !v.open() ? new Tile(START, Material.CLOCK, "&ePlaying now &7- " + v.course(), List.of())
                : v.startBlock() == null
                ? new Tile(START, Material.LIME_CONCRETE, "&a&l▶ Go! &7- everyone to hole 1", List.of(
                "&7Everyone goes to the course with", "&7just their clubs. Things are kept", "&7safe until you're back.",
                "&eClick to go"))
                : new Tile(START, Material.GRAY_DYE, v.youHost() ? "&7Go &8- " + v.startBlock()
                : "&7Waiting for " + (host == null ? "the leader" : host) + "'s Go", List.of("&7Only the leader taps Go."));
        out[START] = go;
        if (go.material() == Material.LIME_CONCRETE) { // one big green Go, three slots wide
            out[START - 1] = new Tile(START - 1, go.material(), go.name(), go.lore());
            out[START + 1] = new Tile(START + 1, go.material(), go.name(), go.lore());
        }
        out[EXIT] = new Tile(EXIT, Material.BARRIER, hasBack ? "&cBack" : "&cClose", List.of());
        out[LEAVE] = !v.open() && v.youHost() ? new Tile(LEAVE, Material.RED_CONCRETE, "&c&lEnd the round",
                List.of("&7Everyone still playing stops."))
                : new Tile(LEAVE, Material.CAKE, "&dPick another game", List.of("&7Back to Play together."));
        List<Tile> all = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            all.add(out[i] != null ? out[i] : new Tile(i, Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }
        return all;
    }
}
