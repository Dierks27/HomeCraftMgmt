package com.dierks.homecraft.gui.games.hideout;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.clubhouse.HideRound;
import com.dierks.homecraft.games.clubhouse.HideRules;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.hideout.HideOutside;
import com.dierks.homecraft.games.hideout.OutSettings;
import com.dierks.homecraft.games.hideout.OutText;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.ClickHold;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.ScoresMenu;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The screen of Hide and Seek outside ({@link HideOutLayout}): pictures only, everything chosen already, one green Go.
 * While a round is on: who is found, the clock, the way back out of a hole, the way out of the round, and the one big horn for
 * whoever may end the looking.
 */
public final class HideOutMenu extends GameMenu {

    /** The second tap on the way out must come this soon (ms). */
    private static final long SURE_MS = 4_000;

    private final HideOutside hide;
    /** Until when a tap on the way out is the second one (ms). */
    private long sure;

    public HideOutMenu(HomeCraftManagement plugin, HideOutside game, Player viewer, Runnable back) {
        super(plugin, game, viewer, back);
        this.hide = game;
        init(HideOutLayout.SIZE, Text.of(HideOutLayout.title()));
    }

    @Override
    public void open(Player player) {
        super.open(player);
        if (!hide.mayCallOut(viewer)) {
            hold(KID_SETTLE_MS); // it also opens by itself after a round: a tapping finger starts nothing
        }
        ticker(20, this::refresh); // who walks up, and the helpers' places when they are found
    }

    @Override
    protected void build() {
        fill();
        set(HideOutLayout.HEADER, Menus.glint(hide.tile(viewer), true), null);
        HideRound r = hide.round();
        if (hide.playing() && r.in(viewer.getUniqueId())) {
            round(r);
        } else {
            setup();
        }
        helpTile(hide.rules());
        kidExit();
    }

    private void setup() {
        boolean leads = hide.leads(viewer);
        set(HideOutLayout.LOOK_LABEL, Menus.icon(Material.SPYGLASS, "&eWho looks?"), null);
        List<Player> all = hide.everybody(viewer);
        UUID looker = hide.looker(viewer);
        for (int n = 0; n < HideOutLayout.HEADS.length && n < all.size(); n++) {
            Player p = all.get(n);
            boolean near = hide.near(viewer, p);
            boolean looks = p.getUniqueId().equals(looker);
            boolean without = hide.without(viewer, p);
            ItemStack icon = near ? Menus.glint(ScoresMenu.playerHead(p, "&f" + p.getName()
                    + (looks ? " &elooks" : " &7- tap: this one looks")), looks)
                    : without ? Menus.icon(Material.SKELETON_SKULL, "&7" + p.getName() + " - not this time", "&7Tap: wait for them.")
                    : ScoresMenu.playerHead(p, "&e" + p.getName() + " is far away", "&7Tap: play without them this time.");
            set(HideOutLayout.HEADS[n], icon, tap(leads, near ? () -> hide.looker(viewer, p.getUniqueId())
                    : () -> hide.waitFor(viewer, p)));
        }
        set(HideOutLayout.SIZE_LABEL, Menus.icon(Material.MAP, "&fHow big?"), null);
        OutSettings.Size size = hide.size(viewer);
        for (OutSettings.Size s : OutSettings.Size.values()) {
            Material m = Material.matchMaterial(HideOutLayout.sizePicture(s));
            set(HideOutLayout.sizeSlot(s), Menus.glint(Menus.icon(m == null ? Material.POPPY : m,
                    HideOutLayout.sizeName(s, hide.settings().reach(s))), s == size), tap(leads, () -> hide.size(viewer, s)));
        }
        int fit = hide.fit(viewer);
        if (fit > 0) {
            set(HideOutLayout.HELPERS_LABEL, Menus.icon(Material.ARMOR_STAND, "&fHelpers to hide too?"), null);
            int chosen = hide.helpers(viewer);
            List<String> places = HideOutLayout.helperPlaces(chosen, fit);
            for (int n = 0; n < places.size(); n++) {
                switch (places.get(n)) {
                    case "npc" -> set(HideOutLayout.HELPERS[n], Menus.count(Menus.icon(Material.ARMOR_STAND, "&eHelper "
                            + (n + 1) + " &7" + CpuRoster.MARKER + " &7- tap to take away"), n + 1),
                            tap(leads, () -> hide.helpers(viewer, chosen - 1)));
                    case "add" -> set(HideOutLayout.HELPERS[n], Menus.glint(Menus.icon(Material.LIME_STAINED_GLASS_PANE,
                            "&a+ &7a helper to hide too"), true), tap(leads, () -> hide.helpers(viewer, chosen + 1)));
                    default -> {
                    }
                }
            }
        }
        String no = leads ? hide.notYet(viewer) : "&7The leader taps Go.";
        List<Player> far = leads && !hide.playing() ? hide.awaited(viewer) : List.of();
        if (!far.isEmpty()) {
            Player who = far.get(0);
            Consumer<org.bukkit.event.inventory.InventoryClickEvent> call = e -> {
                hold(ClickHold.SETTLE_MS);
                hide.call(viewer);
            };
            String name = OutText.waiting(who.getName());
            String[] lore = {"&7They are too far away to play. Tap to call them,", "&7or tap their head above to play without them."};
            big(Menus.icon(Material.YELLOW_CONCRETE, name, lore), call);
            set(HideOutLayout.BIG_MIDDLE, ScoresMenu.playerHead(who, name, lore), call);
            return;
        }
        big(no != null ? Menus.icon(Material.YELLOW_CONCRETE, "&eNot yet", no)
                : Menus.glint(Menus.icon(Material.LIME_CONCRETE, "&a&l▶ Go!", "&7Start hiding!"), true), no != null ? null : e -> {
                    hold(ClickHold.SETTLE_MS);
                    hide.go(viewer);
                });
    }

    private void round(HideRound r) {
        set(HideOutLayout.LOOK_LABEL, Menus.icon(Material.SPYGLASS, "&eThe seeker, and who hides"), null);
        int n = 0;
        for (HideRound.Member m : r.members()) {
            if (m.role() == HideRound.Role.OUT || n >= HideOutLayout.HEADS.length) {
                continue;
            }
            boolean found = m.role() == HideRound.Role.FOUND;
            String name = "&f" + m.name() + (found ? " &a- found!" : m.role() == HideRound.Role.SEEKER ? " &elooks"
                    : " &7- hiding");
            set(HideOutLayout.HEADS[n++], Menus.glint(m.npc() ? Menus.icon(Material.ARMOR_STAND, name)
                    : ScoresMenu.playerHead(Bukkit.getOfflinePlayer(m.id()), name), found), null);
        }
        set(HideOutLayout.CLOCK, Menus.icon(Material.CLOCK, "&e" + HideRules.clock(r.left(hide.games().clock().nowMillis()))
                + " &7left"), null);
        if (hide.mayGoBack(viewer)) {
            set(HideOutLayout.BACK, Menus.icon(Material.COMPASS, "&bBack to where you began", "&7Stuck in a hole? Tap."), e -> {
                hold(ClickHold.SETTLE_MS);
                hide.goBack(viewer);
            });
        }
        wayOut();
        if (!hide.mayCallOut(viewer)) {
            if (hide.looks(viewer)) { // the horn is coming, and counts down
                Consumer<org.bukkit.event.inventory.InventoryClickEvent> soon = e -> {
                    hold(ClickHold.SETTLE_MS);
                    hide.tooSoon(viewer);
                };
                String lore = "&7It calls everybody out.";
                big(Menus.icon(Material.GRAY_CONCRETE, "&7The horn comes soon", lore), soon);
                set(HideOutLayout.BIG_MIDDLE, Menus.count(Menus.icon(Material.GOAT_HORN, "&7The horn comes soon", lore),
                        hide.hornIn()), soon);
            }
        } else {
            big(Menus.glint(Menus.icon(Material.GOAT_HORN, HideOutLayout.CALL_OUT, "&7Everybody still hiding comes out."), true),
                    e -> {
                        hold(ClickHold.SETTLE_MS);
                        hide.callOut(viewer);
                    });
        }
    }

    /** The leader stops the round for everybody; anybody else goes out of it alone. Never by one tap of a small finger. */
    private void wayOut() {
        boolean stops = hide.mayStop(viewer);
        boolean now = System.currentTimeMillis() < sure;
        set(HideOutLayout.WAY_OUT, now ? Menus.glint(Menus.icon(Material.RED_CONCRETE, "&c&lTap again",
                stops ? "&7The round ends for everybody." : "&7You are out of this round."), true)
                : Menus.icon(stops ? Material.BARRIER : Material.OAK_DOOR, stops ? "&cStop the round" : "&cOut of this round"), e -> {
                    hold(ClickHold.SETTLE_MS);
                    if (!now) {
                        sure = System.currentTimeMillis() + SURE_MS;
                        refresh();
                    } else if (stops) {
                        hide.stopRound(viewer);
                    } else {
                        hide.leave(viewer.getUniqueId());
                    }
                });
    }

    private void big(ItemStack icon, Consumer<org.bukkit.event.inventory.InventoryClickEvent> then) {
        for (int slot = HideOutLayout.BIG_FROM; slot <= HideOutLayout.BIG_TO; slot++) {
            set(slot, icon, then);
        }
    }

    /** A choice of the leader's: made, and shown at once. */
    private Consumer<org.bukkit.event.inventory.InventoryClickEvent> tap(boolean leads, Runnable choose) {
        return !leads ? null : e -> {
            hold(ClickHold.ACTION_MS);
            choose.run();
            refresh();
        };
    }
}
