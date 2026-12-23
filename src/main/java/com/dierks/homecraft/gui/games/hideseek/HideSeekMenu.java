package com.dierks.homecraft.gui.games.hideseek;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HideAndSeek;
import com.dierks.homecraft.games.clubhouse.HideArea;
import com.dierks.homecraft.games.clubhouse.HideLobby;
import com.dierks.homecraft.games.clubhouse.HideRound;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.ClickHold;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.SkillTiles;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

/**
 * Hide and Seek's screen (0.61.0), made for a four-year-old with a controller who can't read yet: every choice a
 * picture, the chosen one glinting, one big button at the bottom ({@link HideSeekLayout}). Opened by the post on the
 * Party Room's party floor or the Little ones tile; after a round it opens again by itself for everyone still in, so
 * Play again is the one big green button.
 *
 * <p>While a round is on, someone who isn't in it sees who is looking, who is still hiding, the clock, and a Join for the
 * next round.
 */
public final class HideSeekMenu extends GameMenu {

    private final HideAndSeek hide;
    private boolean watching;
    private boolean ended;

    public HideSeekMenu(HomeCraftManagement plugin, HideAndSeek game, Player viewer, Runnable back) {
        super(plugin, game, viewer, back);
        this.hide = game;
        init(HideSeekLayout.SIZE, Text.of(HideSeekLayout.title()));
    }

    /** This screen as the one that opens after a round: a short pause so a tapping finger doesn't start the next. */
    public HideSeekMenu ended() {
        this.ended = true;
        return this;
    }

    @Override
    public void open(Player player) {
        super.open(player);
        if (ended) {
            hold(KID_SETTLE_MS);
        }
        if (showing()) {
            watching = true;
            hide.watch(viewer.getUniqueId(), this::changed);
        }
    }

    @Override
    protected void onClose(Player player) {
        super.onClose(player);
        if (watching) {
            watching = false;
            hide.unwatch(viewer.getUniqueId());
        }
    }

    private void changed() {
        if (showing()) {
            refresh();
        }
    }

    // ---- painting -----------------------------------------------------------------------------------------

    @Override
    protected void build() {
        fill();
        set(HideSeekLayout.HEADER, Menus.glint(hide.tile(viewer), true), null);
        HideRound r = hide.round();
        if (r != null && r.phase() != HideRound.Phase.DONE) {
            paintRound(r);
        } else {
            paintSetup();
        }
        helpTile(hide.rules());
        kidExit();
    }

    private void paintSetup() {
        HideLobby lobby = hide.lobby();
        UUID me = viewer.getUniqueId();
        boolean in = lobby != null && lobby.in(me);
        boolean welcome = hide.npcsWelcome();
        // 0.68.0, the top row: how clever the helpers are (always shown), and what someone found does
        SkillLevel skill = hide.skill();
        for (SkillLevel level : SkillLevel.values()) {
            set(HideSeekLayout.skillSlot(level), SkillTiles.tile(level, level == skill,
                    HideSeekLayout.skillLore(level).toArray(new String[0])), in ? e -> skill(level) : null);
        }
        boolean helps = hide.foundHelps();
        for (boolean choice : new boolean[]{true, false}) {
            Material picture = Material.matchMaterial(HideSeekLayout.foundPicture(choice));
            set(HideSeekLayout.foundSlot(choice), Menus.glint(Menus.icon(picture == null ? Material.SPYGLASS : picture,
                    HideSeekLayout.foundName(choice), choice ? "&7Whoever is found looks too."
                            : "&7Whoever is found sits and watches."), choice == helps),
                    in ? e -> found(choice) : null);
        }
        // who looks
        set(HideSeekLayout.SEEK_LABEL, Menus.icon(Material.SPYGLASS, "&eWho looks?"), null);
        HideLobby.Seeker chosen = lobby == null ? null : lobby.seeker();
        UUID chooser = lobby == null ? null : lobby.chooser();
        UUID other = null;
        if (lobby != null) {
            for (UUID p : lobby.players()) {
                if (!p.equals(me)) {
                    other = p;
                    break;
                }
            }
        }
        boolean meChosen = chosen == HideLobby.Seeker.ME && me.equals(chooser);
        set(HideSeekLayout.ME, Menus.glint(head(viewer, HideSeekLayout.seekerName(HideLobby.Seeker.ME)), meChosen),
                in ? e -> pick(HideLobby.Seeker.ME) : null);
        ItemStack someone = other != null ? head(Bukkit.getOfflinePlayer(other),
                HideSeekLayout.seekerName(HideLobby.Seeker.SOMEONE))
                : Menus.icon(Material.PLAYER_HEAD, HideSeekLayout.seekerName(HideLobby.Seeker.SOMEONE));
        boolean someoneChosen = chosen == HideLobby.Seeker.SOMEONE
                || (chosen == HideLobby.Seeker.ME && !me.equals(chooser));
        set(HideSeekLayout.SOMEONE, Menus.glint(someone, someoneChosen), in ? e -> pick(HideLobby.Seeker.SOMEONE)
                : null);
        if (welcome || !in) {
            set(HideSeekLayout.HELPER, Menus.glint(Menus.icon(Material.ARMOR_STAND,
                    HideSeekLayout.seekerName(HideLobby.Seeker.HELPER) + " &7" + CpuRoster.MARKER),
                    chosen == HideLobby.Seeker.HELPER && welcome), in ? e -> pick(HideLobby.Seeker.HELPER) : null);
        } else {
            set(HideSeekLayout.HELPER, Menus.icon(Material.GRAY_DYE, "&7Helpers are off"), null);
        }
        // who plays
        set(HideSeekLayout.PLAYERS_LABEL, Menus.icon(Material.CAKE, "&fWho plays?"), null);
        List<UUID> players = lobby == null ? List.of() : lobby.players();
        for (int n = 0; n < HideSeekLayout.PLAYERS.length && n < players.size(); n++) {
            UUID p = players.get(n);
            boolean mine = p.equals(me);
            set(HideSeekLayout.PLAYERS[n], Menus.glint(head(Bukkit.getOfflinePlayer(p), "&f" + lobby.name(p)
                    + (mine ? " &7- tap to leave" : "")), mine), mine ? e -> {
                        hold(ClickHold.ACTION_MS);
                        hide.unjoin(viewer);
                    } : null);
        }
        int helpers = lobby == null ? 0 : lobby.helpers();
        List<String> places = HideSeekLayout.helperPlaces(helpers, hide.maxHelpers(), welcome);
        for (int n = 0; n < places.size(); n++) {
            int slot = HideSeekLayout.HELPERS[n];
            switch (places.get(n)) {
                case "npc" -> set(slot, Menus.count(Menus.icon(Material.ARMOR_STAND, "&eHelper " + (n + 1) + " &7"
                        + CpuRoster.MARKER + " &7- tap to take away"), n + 1), in ? e -> helpers(helpers - 1) : null);
                case "add" -> set(slot, Menus.glint(Menus.icon(Material.LIME_STAINED_GLASS_PANE,
                        "&a+ &7a helper to hide too"), true), in ? e -> helpers(helpers + 1) : null);
                default -> {
                }
            }
        }
        // where
        set(HideSeekLayout.AREA_LABEL, Menus.icon(Material.MAP, "&fWhere?"), null);
        HideArea area = lobby == null ? HideArea.PARTY : lobby.area();
        for (HideArea a : HideArea.values()) {
            if (!hide.offered(a)) {
                continue; // no Mouse Town here
            }
            Material m = switch (a) {
                case PARTY -> Material.CAKE;
                case KIDS -> Material.JUKEBOX;
                case CLUBHOUSE -> Material.BIRCH_DOOR;
                case TOWN -> Material.POTION;
            };
            set(HideSeekLayout.areaSlot(a), Menus.count(Menus.glint(pink(Menus.icon(m, HideSeekLayout.areaName(a))),
                    a == area), a.size()), in ? e -> where(a) : null);
        }
        // the big button
        if (!in) {
            bigJoin("&a&lJoin!");
            return;
        }
        HideLobby.Plan plan = lobby.cast(me, welcome, hide.maxHelpers(), null);
        if (plan.why() != null) {
            ItemStack wait = Menus.icon(Material.YELLOW_CONCRETE, "&eNot yet", HideAndSeek.whyText(plan.why()));
            for (int slot = HideSeekLayout.BIG_FROM; slot <= HideSeekLayout.BIG_TO; slot++) {
                set(slot, wait, null);
            }
            return;
        }
        ItemStack go = Menus.glint(Menus.icon(Material.LIME_CONCRETE, "&a&l▶ Go!", "&7Start hiding!"), true);
        for (int slot = HideSeekLayout.BIG_FROM; slot <= HideSeekLayout.BIG_TO; slot++) {
            set(slot, go, e -> {
                hold(ClickHold.SETTLE_MS);
                hide.go(viewer);
            });
        }
    }

    /** While a round is on: who looks, who is hiding (the found glint), the clock, and Join for next time. */
    private void paintRound(HideRound r) {
        UUID me = viewer.getUniqueId();
        long left = r.left(hide.games().clock().nowMillis());
        set(HideSeekLayout.SEEK_LABEL, Menus.icon(Material.SPYGLASS, "&eLooking now"), null);
        HideRound.Member looker = r.member(r.seeker());
        set(HideSeekLayout.LOOKER, member(looker), null);
        set(HideSeekLayout.PLAYERS_LABEL, Menus.icon(Material.CAKE, "&fHiding"), null);
        int n = 0;
        for (HideRound.Member m : r.members()) {
            if (m.id().equals(r.seeker()) || m.role() == HideRound.Role.OUT || n >= 8) {
                continue;
            }
            set(HideSeekLayout.PLAYERS[0] + n++, member(m), null);
        }
        int secs = (int) Math.max(1, Math.min(64, (left + 999) / 1000 / 10 + 1));
        set(HideSeekLayout.CLOCK, Menus.count(Menus.icon(Material.CLOCK, "&e" + clock(left) + " &7left"), secs), null);
        HideLobby lobby = hide.lobby();
        if (hide.mayCallOut(viewer)) { // plan 20: nobody has to look for ever
            ItemStack call = Menus.glint(r.hidesFromNpc(me) ? Menus.icon(Material.BELL, HideSeekLayout.HERE_I_AM,
                    "&7You hid so well: the hiders win!") : Menus.icon(Material.GOAT_HORN, HideSeekLayout.CALL_OUT,
                    "&7Everybody still hiding comes out."), true);
            for (int slot = HideSeekLayout.BIG_FROM; slot <= HideSeekLayout.BIG_TO; slot++) {
                set(slot, call, e -> {
                    hold(ClickHold.SETTLE_MS);
                    hide.callOut(viewer);
                });
            }
            return;
        }
        if (r.in(me)) {
            return;
        }
        if (lobby != null && lobby.in(me)) {
            ItemStack next = Menus.icon(Material.LIME_STAINED_GLASS_PANE, "&aYou're in next time!");
            for (int slot = HideSeekLayout.BIG_FROM; slot <= HideSeekLayout.BIG_TO; slot++) {
                set(slot, next, null);
            }
        } else {
            bigJoin("&a&lJoin next time!");
        }
    }

    /** Mouse Town's picture is the pink bottle that makes one small, as it stands on the toadstool tables. */
    private static ItemStack pink(ItemStack icon) {
        if (icon.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta) {
            meta.setBasePotionType(org.bukkit.potion.PotionType.REGENERATION);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            icon.setItemMeta(meta);
        }
        return icon;
    }

    private void bigJoin(String name) {
        ItemStack join = Menus.glint(Menus.icon(Material.LIME_CONCRETE, name), true);
        for (int slot = HideSeekLayout.BIG_FROM; slot <= HideSeekLayout.BIG_TO; slot++) {
            set(slot, slot == HideSeekLayout.BIG_MIDDLE ? Menus.glint(head(viewer, name), true) : join, e -> {
                hold(ClickHold.ACTION_MS);
                hide.join(viewer);
            });
        }
    }

    /** A member's picture: a player's head, or a helper's stand; a found one glints. */
    private ItemStack member(HideRound.Member m) {
        if (m == null) {
            return Menus.FILLER;
        }
        boolean found = m.role() == HideRound.Role.FOUND;
        String name = "&f" + m.name() + (found ? " &a- found!" : m.role() == HideRound.Role.SEEKER ? "" : " &7- hiding");
        ItemStack icon = m.npc() ? Menus.icon(Material.ARMOR_STAND, name) : head(Bukkit.getOfflinePlayer(m.id()), name);
        return Menus.glint(icon, found);
    }

    private void pick(HideLobby.Seeker s) {
        hold(ClickHold.ACTION_MS);
        hide.seeker(viewer, s);
    }

    private void skill(SkillLevel level) {
        hold(ClickHold.ACTION_MS);
        hide.skill(viewer, level);
    }

    private void found(boolean helps) {
        hold(ClickHold.ACTION_MS);
        hide.foundHelps(viewer, helps);
    }

    private void helpers(int n) {
        hold(ClickHold.ACTION_MS);
        hide.helpers(viewer, n);
    }

    private void where(HideArea a) {
        hold(ClickHold.ACTION_MS);
        hide.area(viewer, a);
    }

    private static String clock(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    /** A player's head, named: the profile goes on first, then the name on a fresh meta. */
    private static ItemStack head(OfflinePlayer who, String name) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(who);
            head.setItemMeta(skull);
        }
        ItemMeta meta = head.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.of(name));
            head.setItemMeta(meta);
        }
        return head;
    }
}
