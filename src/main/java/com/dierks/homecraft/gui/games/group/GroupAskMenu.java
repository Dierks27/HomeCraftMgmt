package com.dierks.homecraft.gui.games.group;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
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
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * "Ask a friend" (0.68.0, 54 slots): EVERYONE online, as pictures. Nobody is ever left out without a word: someone
 * who can be asked is green and one tap asks them; someone who can't is still there, grey, with the reason in their
 * NAME and a picture for it ({@link #reasonIcon}). Being in a game, in the Clubhouse, in the Hub or in another group
 * is never a reason. There is no cooldown: an ask that ended can be sent again at once, and a tap on someone who was
 * asked takes the ask back.
 */
public final class GroupAskMenu extends GameMenu {

    static final int GRID = 9;
    static final int PER_PAGE = 36;

    private final PlayTogether together;
    private final int page;

    public GroupAskMenu(HomeCraftManagement plugin, PlayTogether together, Player viewer, int page, Runnable back) {
        super(plugin, together, viewer, back);
        this.together = together;
        this.page = Math.max(0, page);
        init(54, Text.of(MenuStyle.title("Ask a friend")));
    }

    @Override
    public void open(Player player) {
        super.open(player);
        ticker(20, this::refresh);
    }

    /** A person's name on the screen: green to ask, yellow while asked, grey with the reason. */
    public static String nameFor(String player, Groups.Why why) {
        if (why == null) {
            return "&a" + player + " &7- tap to ask";
        }
        if (why == Groups.Why.ASKED) {
            return "&e" + player + " &7- asked, waiting (tap to take it back)";
        }
        return "&7" + player + " &8- " + why.words();
    }

    /** The picture that goes with a reason (a player's head when they can be asked: {@code null}). */
    public static Material reasonIcon(Groups.Why why) {
        if (why == null) {
            return null;
        }
        return switch (why) {
            case ASKED, BEING_ASKED -> Material.CLOCK;
            case IN_YOUR_GROUP -> Material.LIME_DYE;
            case FULL, THEIR_FULL -> Material.CHEST;
            case ASKS_OFF -> Material.BELL;
            case NO_GAMES, OFFLINE, SELF, GONE -> Material.GRAY_DYE;
        };
    }

    @Override
    protected void build() {
        fill();
        exitTile();
        set(4, Menus.icon(Material.WRITABLE_BOOK, "&eAsk a friend to play together",
                "&7They tap one picture: join, or no thanks.", "&7Grey names say why they can't be asked."), null);
        List<Player> all = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.getUniqueId().equals(viewer.getUniqueId())) {
                all.add(p);
            }
        }
        all.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        int p = Math.min(page, pages - 1);
        if (all.isEmpty()) {
            set(22, Menus.icon(Material.PAPER, "&7Nobody else is online right now"), null);
        }
        boolean bedrock = Bedrock.is(viewer);
        for (int i = p * PER_PAGE; i < all.size() && i < (p + 1) * PER_PAGE; i++) {
            Player target = all.get(i);
            UUID id = target.getUniqueId();
            Groups.Why why = together.whyNot(viewer, target);
            String name = nameFor(target.getName(), why);
            Material picture = reasonIcon(why);
            ItemStack icon = picture != null ? Menus.icon(picture, name)
                    : bedrock ? Menus.icon(Material.PLAYER_HEAD, name) : ScoresMenu.playerHead(target, name);
            set(GRID + i - p * PER_PAGE, icon, e -> {
                Player now = Bukkit.getPlayer(id);
                if (why == Groups.Why.ASKED) {
                    together.cancelAsk(viewer, id);
                } else if (now == null) {
                    together.refuse(viewer, "They just went offline.");
                } else {
                    together.ask(viewer, now); // refused with its reason, never silently
                }
                refresh();
            });
        }
        if (p > 0) {
            set(MenuStyle.PREV, Menus.prevPage(p, pages),
                    e -> new GroupAskMenu(plugin, together, viewer, p - 1, back).open(viewer));
        }
        if (p < pages - 1) {
            set(MenuStyle.NEXT, Menus.nextPage(p + 2, pages),
                    e -> new GroupAskMenu(plugin, together, viewer, p + 1, back).open(viewer));
        }
    }
}
