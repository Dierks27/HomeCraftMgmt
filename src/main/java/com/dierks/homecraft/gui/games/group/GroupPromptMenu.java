package com.dierks.homecraft.gui.games.group;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.group.GroupCatalog;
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

import java.util.List;
import java.util.UUID;

/**
 * The one picture prompt playing together shows (0.68.0, 27 slots), in its three forms:
 * <ul>
 *   <li>{@link Kind#ASK}: "play together?" - the asker's head in the middle, a big green Join on the right, a red
 *       No thanks on the left;</li>
 *   <li>{@link Kind#GO}: the leader picked a game - the game's picture in the middle, a clock counting the seconds,
 *       and one red "Not this one". Doing nothing is a yes: they go along when it reaches 0;</li>
 *   <li>{@link Kind#SUGGEST}: a member wants a game - the game, their head, a big green Go, a red Not now. Only this
 *       tap moves the leader.</li>
 * </ul>
 * It opens only when the player's hands are free (never over a chest or in the middle of a game); the same choice is
 * always in chat too. It closes itself when the thing it asks about is over. The big buttons are three slots wide,
 * so a thumb on a controller can't miss them.
 */
public final class GroupPromptMenu extends GameMenu {

    /** What it asks. */
    public enum Kind {
        ASK, GO, SUGGEST
    }

    static final int[] NO = {9, 10, 11};
    static final int MIDDLE = 13;
    static final int[] YES = {15, 16, 17};
    /** The countdown's seconds, beside the game's picture. */
    static final int CLOCK = 15;

    private final PlayTogether together;
    private final Kind kind;
    private final UUID about;
    private final Groups.Pick pick;
    private final long until;
    /** The game's own picture, as on the Play together screen. */
    private final Material picture;
    /** The pack's own picture of it, or null ({@link GroupCatalog#picture}). */
    private final String painted;

    public GroupPromptMenu(HomeCraftManagement plugin, PlayTogether together, Player viewer, Kind kind, UUID about,
                           Groups.Pick pick, long until) {
        super(plugin, together, viewer, null);
        this.together = together;
        this.kind = kind;
        this.about = about;
        this.pick = pick;
        this.until = until;
        List<GroupCatalog.Entry> catalog = together.catalog();
        this.picture = picture(catalog, pick);
        this.painted = GroupCatalog.picture(GroupCatalog.find(catalog, pick));
        init(27, Text.of(MenuStyle.title(title(kind))));
    }

    /** What {@code pick} looks like on the Play together screen; a clock when it isn't there (it closed meanwhile). */
    static Material picture(List<GroupCatalog.Entry> catalog, Groups.Pick pick) {
        GroupCatalog.Entry e = GroupCatalog.find(catalog, pick);
        Material m = e == null ? null : Material.matchMaterial(e.icon());
        return m == null ? Material.CLOCK : m;
    }

    static String title(Kind kind) {
        return switch (kind) {
            case ASK -> "Play together?";
            case GO -> "Here we go!";
            case SUGGEST -> "Play this?";
        };
    }

    @Override
    public void open(Player player) {
        super.open(player);
        ticker(10, this::refresh);
    }

    private int seconds() {
        return (int) Math.max(0, (until - plugin.clock().nowMillis() + 999) / 1000);
    }

    @Override
    protected void build() {
        fill();
        String who = PlayTogether.name(about);
        switch (kind) {
            case ASK -> {
                set(MIDDLE, head("&d" + who + " &7asks: &fplay together?", "&7Join their group, and play",
                        "&7whatever you pick together."), null);
                big(YES, Menus.glint(Menus.icon(Material.LIME_CONCRETE, "&a&l✓ Join " + who), true),
                        () -> together.answer(viewer, true));
                big(NO, Menus.icon(Material.RED_CONCRETE, "&c&l✗ No thanks"), () -> together.answer(viewer, false));
            }
            case GO -> {
                int s = seconds();
                ItemStack game = Menus.painted(plugin, viewer, Menus.icon(picture, "&d" + (pick == null ? "A game"
                        : pick.name()) + " &7with " + who, "&7You go along by yourself.",
                        "&7Tap the red one to sit it out."), painted);
                set(MIDDLE, game, null);
                set(CLOCK, Menus.count(Menus.icon(Material.CLOCK, "&eIn " + s), Math.max(1, s)), null);
                big(NO, Menus.icon(Material.RED_CONCRETE, "&c&l✗ Not this one", "&7You stay in the group,",
                        "&7and play the next game."), () -> together.notThisOne(viewer));
            }
            case SUGGEST -> {
                set(MIDDLE - 1, Menus.painted(plugin, viewer, Menus.icon(picture, "&f" + (pick == null ? "A game"
                        : pick.name())), painted), null);
                set(MIDDLE, head("&d" + who + " &7wants to play &f" + (pick == null ? "a game" : pick.name())), null);
                big(YES, Menus.glint(Menus.icon(Material.LIME_CONCRETE, "&a&l▶ Go!"), true),
                        () -> together.acceptSuggestion(viewer));
                big(NO, Menus.icon(Material.RED_CONCRETE, "&c&l✗ Not now"), () -> together.declineSuggestion(viewer));
            }
        }
    }

    private ItemStack head(String name, String... lore) {
        return Bedrock.is(viewer) ? Menus.icon(Material.PLAYER_HEAD, name, lore)
                : ScoresMenu.playerHead(Bukkit.getOfflinePlayer(about), name, lore);
    }

    private void big(int[] slots, ItemStack icon, Runnable tap) {
        for (int slot : slots) {
            set(slot, icon, e -> {
                closeNow(viewer);
                tap.run();
            });
        }
    }
}
