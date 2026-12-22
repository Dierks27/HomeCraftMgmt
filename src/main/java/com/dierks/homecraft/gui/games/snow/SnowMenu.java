package com.dierks.homecraft.gui.games.snow;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.snow.SnowLobby;
import com.dierks.homecraft.games.snow.SnowRound;
import com.dierks.homecraft.games.snow.SnowText;
import com.dierks.homecraft.games.snow.SnowballFight;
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
 * The Snowball Fight's screen (0.62.0), made for a four-year-old with a controller who can't read yet: every choice a
 * picture, the chosen one glinting, one big button at the bottom ({@link SnowLayout}). Opened by the snowman at the
 * snowy square or a tile; after a round it opens again by itself for everyone still there, so Play again is the one big
 * green button. Nothing on it can be taken: it is a game screen.
 *
 * <p>While a round is on, someone who isn't in it sees the scores, the clock, and a Join for the next round.
 */
public final class SnowMenu extends GameMenu {

    private final SnowballFight snow;
    private boolean watching;
    private boolean ended;

    public SnowMenu(HomeCraftManagement plugin, SnowballFight game, Player viewer, Runnable back) {
        super(plugin, game, viewer, back);
        this.snow = game;
        init(SnowLayout.SIZE, Text.of(SnowLayout.title()));
    }

    /** This screen as the one that opens after a round: a short pause so a tapping finger doesn't start the next. */
    public SnowMenu ended() {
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
            snow.watch(viewer.getUniqueId(), this::changed);
        }
    }

    @Override
    protected void onClose(Player player) {
        super.onClose(player);
        if (watching) {
            watching = false;
            snow.unwatch(viewer.getUniqueId());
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
        set(SnowLayout.HEADER, Menus.glint(snow.tile(viewer), true), null);
        SnowRound r = snow.round();
        if (r != null && r.phase() != SnowRound.Phase.DONE) {
            paintRound(r);
        } else {
            paintSetup();
        }
        helpTile(snow.rules());
        kidExit();
    }

    private void paintSetup() {
        SnowLobby lobby = snow.lobby();
        UUID me = viewer.getUniqueId();
        boolean in = lobby != null && lobby.in(me);
        boolean welcome = snow.npcsWelcome();
        SnowLobby.Mode mode = lobby == null ? SnowLobby.Mode.EVERYONE : lobby.mode();
        // 0.66.0, the top row: how clever the helpers are (only where helpers may play)
        if (welcome || !in) {
            SkillLevel skill = lobby == null ? snow.settings().skill() : lobby.skill();
            for (SkillLevel level : SkillLevel.values()) {
                set(SnowLayout.skillSlot(level), SkillTiles.tile(level, level == skill,
                        SnowLayout.skillLore(level).toArray(new String[0])), in ? e -> {
                            hold(ClickHold.ACTION_MS);
                            snow.skill(viewer, level);
                        } : null);
            }
        }
        // how
        set(SnowLayout.HOW_LABEL, Menus.icon(Material.SNOW_BLOCK, "&fHow do we play?"), null);
        set(SnowLayout.EVERYONE, Menus.count(Menus.glint(Menus.icon(Material.SNOWBALL,
                SnowLayout.modeName(SnowLobby.Mode.EVERYONE), "&7Every hit on anyone is a point."),
                mode == SnowLobby.Mode.EVERYONE), 3), in ? e -> mode(SnowLobby.Mode.EVERYONE) : null);
        set(SnowLayout.TEAMS, Menus.glint(Menus.icon(Material.RED_BANNER, SnowLayout.modeName(SnowLobby.Mode.TEAMS),
                "&7Hit the other side for points."), mode == SnowLobby.Mode.TEAMS), in
                ? e -> mode(SnowLobby.Mode.TEAMS) : null);
        if (mode == SnowLobby.Mode.TEAMS && in) {
            SnowLobby.Team mine = lobby.team(me);
            set(SnowLayout.MY_RED, Menus.glint(Menus.icon(Material.RED_WOOL, "&cI'm on Red"),
                    mine == SnowLobby.Team.RED), e -> side(SnowLobby.Team.RED));
            set(SnowLayout.MY_GREEN, Menus.glint(Menus.icon(Material.LIME_WOOL, "&aI'm on Green"),
                    mine == SnowLobby.Team.GREEN), e -> side(SnowLobby.Team.GREEN));
        }
        // how long
        set(SnowLayout.TIME_LABEL, Menus.icon(Material.CLOCK, "&eHow long?"), null);
        int minutes = lobby == null ? SnowLobby.DEFAULT_MINUTES : lobby.minutes();
        for (int m : SnowLobby.MINUTES) {
            set(SnowLayout.timeSlot(m), Menus.count(Menus.glint(Menus.icon(Material.CLOCK, SnowLayout.timeName(m)),
                    m == minutes), m), in ? e -> minutes(m) : null);
        }
        // who
        set(SnowLayout.WHO_LABEL, Menus.icon(Material.PLAYER_HEAD, "&fWho plays?"), null);
        List<SnowLobby.Entry> players = lobby == null ? List.of() : lobby.entries();
        for (int n = 0; n < SnowLayout.PLAYERS.length && n < players.size(); n++) {
            SnowLobby.Entry p = players.get(n);
            boolean mine = p.id().equals(me);
            String side = mode == SnowLobby.Mode.TEAMS ? " " + SnowText.team(p.team()) : "";
            set(SnowLayout.PLAYERS[n], Menus.glint(head(Bukkit.getOfflinePlayer(p.id()), "&f" + p.name() + side
                    + (mine ? " &7- tap to leave" : "")), mine), mine ? e -> {
                        hold(ClickHold.ACTION_MS);
                        snow.unjoin(viewer);
                    } : null);
        }
        int helpers = lobby == null ? 0 : lobby.helpers();
        List<String> places = SnowLayout.helperPlaces(helpers, snow.maxHelpers(), welcome);
        for (int n = 0; n < places.size(); n++) {
            int slot = SnowLayout.HELPERS[n];
            switch (places.get(n)) {
                case "npc" -> set(slot, Menus.count(Menus.icon(Material.ARMOR_STAND, "&eHelper " + (n + 1) + " &7"
                        + CpuRoster.MARKER + " &7- tap to take away"), n + 1), in ? e -> helpers(helpers - 1) : null);
                case "add" -> set(slot, Menus.glint(Menus.icon(Material.LIME_STAINED_GLASS_PANE,
                        "&a+ &7a helper to throw with"), true), in ? e -> helpers(helpers + 1) : null);
                default -> {
                }
            }
        }
        if (!welcome && in) {
            set(SnowLayout.HELPERS[0], Menus.icon(Material.GRAY_DYE, "&7Helpers are off"), null);
        }
        // the big button
        if (!in) {
            bigJoin("&a&lJoin!");
            return;
        }
        SnowLobby.Plan plan = lobby.plan(welcome, snow.maxHelpers());
        if (plan.why() != null) {
            ItemStack wait = Menus.icon(Material.YELLOW_CONCRETE, "&eNot yet", SnowballFight.whyText(plan.why()));
            for (int slot = SnowLayout.BIG_FROM; slot <= SnowLayout.BIG_TO; slot++) {
                set(slot, wait, null);
            }
            return;
        }
        ItemStack go = Menus.glint(Menus.icon(Material.LIME_CONCRETE, "&a&l▶ Go!", "&7Snowball fight!"), true);
        for (int slot = SnowLayout.BIG_FROM; slot <= SnowLayout.BIG_TO; slot++) {
            set(slot, go, e -> {
                hold(ClickHold.SETTLE_MS);
                if (snow.go(viewer)) {
                    viewer.closeInventory();
                }
            });
        }
    }

    /** While a round is on: the scores, the clock, and Join for next time. */
    private void paintRound(SnowRound r) {
        UUID me = viewer.getUniqueId();
        long left = r.left(snow.games().clock().nowMillis());
        if (r.mode() == SnowLobby.Mode.TEAMS) {
            set(SnowLayout.SCORES - 1, Menus.count(Menus.icon(Material.RED_WOOL, "&cRed &f"
                    + r.teamScore(SnowLobby.Team.RED)), Math.max(1, Math.min(64, r.teamScore(SnowLobby.Team.RED)))),
                    null);
            set(SnowLayout.SCORES + 1, Menus.count(Menus.icon(Material.LIME_WOOL, "&aGreen &f"
                    + r.teamScore(SnowLobby.Team.GREEN)), Math.max(1, Math.min(64,
                    r.teamScore(SnowLobby.Team.GREEN)))), null);
        } else {
            set(SnowLayout.SCORES, Menus.icon(Material.SNOWBALL, "&bPlaying now"), null);
        }
        int secs = (int) Math.max(1, Math.min(64, (left + 999) / 1000 / 10 + 1));
        set(SnowLayout.CLOCK, Menus.count(Menus.icon(Material.CLOCK, "&e" + SnowText.clock(left) + " &7left"), secs),
                null);
        int n = 0;
        for (SnowRound.Member m : r.members()) {
            if (n >= SnowLayout.PLAYERS.length + SnowLayout.HELPERS.length) {
                break;
            }
            String name = SnowText.colour(m.team()) + m.name() + " &b❄ " + r.score(m.id());
            ItemStack icon = m.npc() ? Menus.icon(Material.ARMOR_STAND, name)
                    : head(Bukkit.getOfflinePlayer(m.id()), name);
            set(SnowLayout.PLAYERS[0] + n++, Menus.count(icon, Math.max(1, Math.min(64, r.score(m.id())))), null);
        }
        SnowLobby lobby = snow.lobby();
        if (r.in(me)) {
            return;
        }
        if (lobby != null && lobby.in(me)) {
            ItemStack next = Menus.icon(Material.LIME_STAINED_GLASS_PANE, "&aYou're in next time!");
            for (int slot = SnowLayout.BIG_FROM; slot <= SnowLayout.BIG_TO; slot++) {
                set(slot, next, null);
            }
        } else {
            bigJoin("&a&lJoin next time!");
        }
    }

    private void bigJoin(String name) {
        ItemStack join = Menus.glint(Menus.icon(Material.LIME_CONCRETE, name), true);
        for (int slot = SnowLayout.BIG_FROM; slot <= SnowLayout.BIG_TO; slot++) {
            set(slot, slot == SnowLayout.BIG_MIDDLE ? Menus.glint(head(viewer, name), true) : join, e -> {
                hold(ClickHold.ACTION_MS);
                snow.join(viewer);
            });
        }
    }

    private void mode(SnowLobby.Mode m) {
        hold(ClickHold.ACTION_MS);
        snow.mode(viewer, m);
    }

    private void side(SnowLobby.Team t) {
        hold(ClickHold.ACTION_MS);
        snow.team(viewer, t);
    }

    private void minutes(int m) {
        hold(ClickHold.ACTION_MS);
        snow.minutes(viewer, m);
    }

    private void helpers(int n) {
        hold(ClickHold.ACTION_MS);
        snow.helpers(viewer, n);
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
