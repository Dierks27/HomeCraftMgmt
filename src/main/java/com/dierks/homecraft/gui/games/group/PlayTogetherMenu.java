package com.dierks.homecraft.gui.games.group;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.group.GroupCatalog;
import com.dierks.homecraft.games.group.GroupText;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.trial.DropperLook;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.ScoresMenu;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Play together screen (0.68.0, 54 slots): the one place a group picks what to play, made of pictures.
 *
 * <pre>
 *  row 0    0-7 who is in the group, the leader first (alone: just you)   8 Ask a friend
 *  rows 1-4 the games: Play again first (big, glinting) after a game, then every game a group can play
 *           ({@link GroupCatalog}); while a game is on, what it is and who it waits for instead
 *  row 5    45 ◀ · 47 Leave the group (red) · 49 Back/Close · 51 End the game (the leader, while one is on) · 53 ▶
 * </pre>
 *
 * A tap on a game by the leader (or by a player with no group) picks it: its own setup opens, or everyone goes at
 * once. A tap by anyone else asks the leader, who answers with one tap; nobody's tap ever moves the leader. A game
 * that can't be played now is grey (the Snowball Fight a dimmed snowball) with the reason in its NAME. An admin's two taps on a member's picture set (or
 * end) "always follows me" ({@link PlayTogether#PERMISSION_FAMILY}). It repaints every second, so a friend who joins and
 * the game going on are always what it shows.
 */
public final class PlayTogetherMenu extends GameMenu {

    public static final int SIZE = 54;
    public static final int ASK = 8;
    public static final int FIRST_GAME = 9;
    public static final int PER_PAGE = 36;
    /** "Play again" is this many slots wide: one big green button, the first thing on the screen. */
    public static final int AGAIN_WIDE = 3;
    public static final int LEAVE = 47;
    public static final int END = 51;
    /** How long a member's picture waits for the second tap that links them (or ends it). */
    static final long CONFIRM_MS = 5_000;
    /** Where "what is on" is drawn while a game is on. */
    public static final int NOW = 22;

    /**
     * One slot of the grid, as the tests read it.
     *
     * @param action what a tap does: {@code again}, {@code pick}, or {@code ""} for nothing
     */
    public record Tile(int slot, Material material, String name, String action, GroupCatalog.Entry entry) {
    }

    private final PlayTogether together;
    private final int page;
    /** The member whose family tile was tapped once, and when. */
    private UUID linking;
    private long linkingAt;

    public PlayTogetherMenu(HomeCraftManagement plugin, PlayTogether together, Player viewer, int page, Runnable back) {
        super(plugin, together, viewer, back);
        this.together = together;
        this.page = Math.max(0, page);
        init(SIZE, Text.of(MenuStyle.title(GroupText.NAME)));
    }

    @Override
    public void open(Player player) {
        super.open(player);
        ticker(20, this::refresh);
    }

    // ---- the grid (pure) --------------------------------------------------------------------------------

    /**
     * The games grid for one page: Play again first ({@link #AGAIN_WIDE} slots wide) when there is a last game that
     * can still be played, then the catalog in its order. {@code leads}: the viewer picks (a leader, or alone); otherwise each tile asks the leader.
     */
    public static List<Tile> grid(List<GroupCatalog.Entry> catalog, Groups.Pick last, boolean leads, String leader,
                                  int page) {
        List<Tile> all = new ArrayList<>();
        GroupCatalog.Entry again = GroupCatalog.find(catalog, last);
        if (again != null && again.ready()) {
            for (int i = 0; i < AGAIN_WIDE; i++) {
                all.add(new Tile(0, Material.LIME_CONCRETE, "&a&l▶ Play again &7- " + last.name()
                        + (leads ? "" : " &7(ask " + leader + ")"), "again", again));
            }
        }
        for (GroupCatalog.Entry e : catalog) {
            all.add(new Tile(0, GroupCatalog.plain(e),
                    e.ready() && !leads ? "&a" + e.name() + " &7- ask " + leader : GroupText.entryName(e),
                    e.ready() ? "pick" : "", e));
        }
        int from = Math.max(0, page) * PER_PAGE;
        List<Tile> out = new ArrayList<>();
        for (int i = from; i < all.size() && i < from + PER_PAGE; i++) {
            Tile t = all.get(i);
            out.add(new Tile(FIRST_GAME + (i - from), t.material(), t.name(), t.action(), t.entry()));
        }
        return out;
    }

    /** How many pages the grid has. */
    public static int pages(List<GroupCatalog.Entry> catalog, Groups.Pick last) {
        GroupCatalog.Entry again = GroupCatalog.find(catalog, last);
        int n = catalog.size() + (again != null && again.ready() ? AGAIN_WIDE : 0);
        return Math.max(1, (n + PER_PAGE - 1) / PER_PAGE);
    }

    // ---- the screen -------------------------------------------------------------------------------------

    @Override
    protected void build() {
        fill();
        exitTile();
        UUID me = viewer.getUniqueId();
        Groups.Group g = together.group(me);
        boolean leads = together.leads(me);
        members(g);
        set(ASK, Menus.icon(Material.WRITABLE_BOOK, "&a&l+ Ask a friend", "&7Pick anyone online. They get one",
                "&7picture to tap: join, or no thanks.", "&eClick to pick"),
                e -> new GroupAskMenu(plugin, together, viewer, 0, this::reopen).open(viewer));
        if (together.busy(me)) {
            now(g, leads);
        } else {
            games(g, leads);
        }
        if (g != null) {
            set(LEAVE, Menus.icon(Material.RED_CONCRETE, "&c&lLeave the group", "&7You can be asked back any time.",
                    "&7Also: /hcm group leave"), e -> {
                together.leave(viewer);
                viewer.closeInventory();
            });
        }
    }

    private void members(Groups.Group g) {
        List<UUID> members = together.members(viewer.getUniqueId());
        boolean admin = viewer.hasPermission(PlayTogether.PERMISSION_FAMILY);
        boolean bedrock = Bedrock.is(viewer);
        for (int i = 0; i < members.size() && i < ASK; i++) {
            UUID id = members.get(i);
            boolean me = id.equals(viewer.getUniqueId());
            UUID followed = together.family().followed(id);
            boolean follows = followed != null && g != null && g.has(followed);
            String name = (g != null && g.isLeader(id) ? "&6★ " : "&f") + PlayTogether.name(id) + (me ? " &7(you)" : "")
                    + (g != null && g.isLeader(id) ? " &7- leader" : follows ? " &7- follows " + PlayTogether.name(followed)
                    : g != null && g.sitting(id) ? " &7- sits this one out" : "");
            List<String> lore = new ArrayList<>();
            if (g == null) {
                lore.add("&7Just you so far. Ask a friend,");
                lore.add("&7or pick a game to play alone.");
            } else if (follows) {
                lore.add("&7Goes along with " + PlayTogether.name(followed) + ": nothing to tap.");
            }
            boolean canLink = admin && !me && g != null;
            boolean mine = viewer.getUniqueId().equals(followed);
            if (canLink) {
                lore.add(mine ? "&eClick twice: stop following you" : "&eClick twice: always follows you (family)");
            }
            ItemStack icon = bedrock ? Menus.icon(Material.PLAYER_HEAD, name, lore.toArray(new String[0]))
                    : ScoresMenu.playerHead(Bukkit.getOfflinePlayer(id), name, lore.toArray(new String[0]));
            if (canLink && asking(id)) { // the second tap does it: a slip on the way to a game changes nothing
                icon = Menus.icon(mine ? Material.RED_CONCRETE : Material.LIME_CONCRETE, mine
                        ? "&c&lTap again: " + PlayTogether.name(id) + " stops following you"
                        : "&a&lTap again: " + PlayTogether.name(id) + " always follows you",
                        "&7Or wait a moment: nothing changes.");
            }
            set(i, Menus.glint(icon, follows), canLink ? e -> {
                if (!asking(id)) {
                    linking = id;
                    linkingAt = System.currentTimeMillis();
                    refresh();
                    return;
                }
                linking = null;
                if (mine) {
                    together.unfollow(id);
                    viewer.sendMessage(Text.of("&7" + PlayTogether.name(id) + " doesn't follow you any more."));
                } else {
                    String no = together.follow(id, viewer.getUniqueId());
                    if (no != null) {
                        together.refuse(viewer, no);
                    } else {
                        viewer.sendMessage(Text.of("&d" + PlayTogether.name(id) + " follows you from now on: &7whenever"
                                + " you're both online you're a group, and they go where you go."));
                    }
                }
                refresh();
            } : null);
        }
    }

    /** Whether the family tile of {@code id} was tapped once just now, and waits for the second tap. */
    private boolean asking(UUID id) {
        return confirming(id, linking, linkingAt, System.currentTimeMillis());
    }

    /** The rule: the same picture again, within {@link #CONFIRM_MS}. */
    static boolean confirming(UUID id, UUID linking, long at, long now) {
        return id.equals(linking) && now - at < CONFIRM_MS;
    }

    /** A game is on its way or on: what, who it waits for, and the leader's way to end it. */
    private void now(Groups.Group g, boolean leads) {
        Groups.Pick pick = together.pick(viewer.getUniqueId());
        String what = pick == null ? "a game" : pick.name();
        boolean countdown = g != null && g.stage() == Groups.Stage.COUNTDOWN;
        List<String> still = together.still(viewer.getUniqueId());
        List<String> lore = new ArrayList<>();
        if (!still.isEmpty()) {
            lore.add("&7Still playing: &f" + String.join("&7, &f", still));
        }
        lore.add("&7This screen comes back when it ends.");
        set(NOW, Menus.glint(Menus.icon(Material.CLOCK, countdown ? "&eGoing to " + what + "..."
                : "&ePlaying now: &f" + what + (still.isEmpty() ? "" : " &7- waiting for " + still.size()),
                lore.toArray(new String[0])), true), null);
        if (leads && !countdown) {
            set(END, Menus.icon(Material.RED_STAINED_GLASS, "&c&lEnd the game &7- " + what,
                    "&7Everyone still playing stops,", "&7and you can pick another."), e -> {
                together.end(viewer);
                refresh();
            });
        }
    }

    private void games(Groups.Group g, boolean leads) {
        List<GroupCatalog.Entry> catalog = together.catalog();
        Groups.Pick last = together.last(viewer.getUniqueId());
        String leader = g == null ? "" : PlayTogether.name(g.leader());
        int pages = pages(catalog, last);
        int p = Math.min(page, pages - 1);
        List<Tile> tiles = grid(catalog, last, leads, leader, p);
        if (tiles.isEmpty()) {
            set(NOW, Menus.icon(Material.PAPER, "&7Nothing to play together right now"), null);
        }
        for (Tile t : tiles) {
            List<String> lore = new ArrayList<>();
            lore.add(GroupText.kindLine(t.entry().kind()));
            if ("again".equals(t.action())) {
                lore.add(leads ? "&eClick: everyone goes again" : "&eClick to ask " + leader);
            } else if ("pick".equals(t.action())) {
                lore.add(leads ? "&eClick to pick it" : "&eClick to ask " + leader + " (they tap Go)");
            }
            ItemStack icon = Menus.icon(t.material(), t.name(), lore.toArray(new String[0]));
            GroupCatalog.Entry entry = t.entry();
            if (!"again".equals(t.action())) {
                icon = Menus.painted(plugin, viewer, icon, GroupCatalog.picture(entry));
            }
            if (entry.ready()) {
                icon = DropperLook.dress(plugin.games(), viewer.getUniqueId(), entry.ref(), icon);
            }
            if ("pick".equals(t.action()) && entry.kind() == GroupCatalog.Kind.RACE && entry.stars() > 1) {
                icon.editMeta(m -> m.setMaxStackSize(64)); // a bucket holds no number of its own
                icon = Menus.count(icon, entry.stars()); // 1, 2, 3: how hard this one is
            }
            switch (t.action()) {
                case "again" -> set(t.slot(), Menus.glint(icon, true), e -> together.again(viewer, this::reopen));
                case "pick" -> set(t.slot(), icon, e -> together.tap(viewer, entry, this::reopen));
                default -> set(t.slot(), icon, e -> together.refuse(viewer, entry.name() + ": " + entry.why() + "."));
            }
        }
        if (p > 0) {
            set(MenuStyle.PREV, Menus.prevPage(p, pages),
                    e -> new PlayTogetherMenu(plugin, together, viewer, p - 1, back).open(viewer));
        }
        if (p < pages - 1) {
            set(MenuStyle.NEXT, Menus.nextPage(p + 2, pages),
                    e -> new PlayTogetherMenu(plugin, together, viewer, p + 1, back).open(viewer));
        }
    }

    private void reopen() {
        new PlayTogetherMenu(plugin, together, viewer, page, back).open(viewer);
    }
}
