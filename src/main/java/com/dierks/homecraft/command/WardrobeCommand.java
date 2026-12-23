package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.ClubMirror;
import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.DressDao;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.gui.dressup.MirrorRecipeMenu;
import com.dierks.homecraft.gui.dressup.WardrobeMenu;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;

/**
 * {@code /hcm wardrobe}: the dress-up Wardrobe's picture screen, for everyone ({@link DressService#USE}), and
 * {@code mirror}, how to make a mirror for a house; and for admins
 * (hcm.admin) {@code give <player> <piece|all>}, {@code take <player> <piece|all>}, {@code list} and
 * {@code status [player]}. The words are checked before the plugin is touched ({@link #argsError}).
 */
public final class WardrobeCommand {

    static final String USAGE = "Usage: /hcm wardrobe | /hcm wardrobe mirror | /hcm wardrobe give|take <player> <piece|all> | /hcm wardrobe"
            + " list | /hcm wardrobe status [player]";

    private WardrobeCommand() {
    }

    /** What is wrong with the words of {@code /hcm wardrobe ...} ({@code args[0]} is "wardrobe"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null; // the screen
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "give", "take" -> {
                if (args.length != 4) {
                    return USAGE;
                }
                String piece = args[3].toLowerCase(Locale.ROOT);
                if (!piece.equals("all") && DressCatalog.get(piece) == null) {
                    return "There is no piece '" + args[3] + "'. /hcm wardrobe list shows them.";
                }
                return null;
            }
            case "list", "mirror" -> {
                return args.length == 2 ? null : USAGE;
            }
            case "status" -> {
                return args.length <= 3 ? null : USAGE;
            }
            default -> {
                return USAGE;
            }
        }
    }

    /** {@code /hcm wardrobe ...}: {@code args[0]} is "wardrobe". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        boolean recipe = args.length == 2 && args[1].equalsIgnoreCase("mirror");
        boolean admin = args.length >= 2 && !recipe;
        if (admin && !sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        DressService service = plugin.wardrobe();
        if (service == null) {
            sender.sendMessage(Text.of("&cThe Wardrobe isn't running."));
            return;
        }
        if (!admin) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Text.of("&cThe Wardrobe is a screen - open it in game. " + USAGE));
                return;
            }
            if (!sender.hasPermission(DressService.USE)) {
                sender.sendMessage(Text.of("&cYou don't have permission."));
                return;
            }
            if (recipe) {
                MirrorRecipeMenu.open(plugin, player, null);
            } else {
                WardrobeMenu.open(plugin, player, null);
            }
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "list" -> list(service, sender);
            case "status" -> status(plugin, service, sender, args.length == 3 ? args[2] : null);
            default -> give(plugin, service, sender, args[2], args[3].toLowerCase(Locale.ROOT),
                    args[1].equalsIgnoreCase("give"));
        }
    }

    /** A player by name: online, or one the server has seen. */
    static OfflinePlayer who(String name) {
        Player online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
    }

    private static void give(HomeCraftManagement plugin, DressService service, CommandSender sender, String name,
                             String what, boolean give) {
        OfflinePlayer target = who(name);
        if (target == null) {
            sender.sendMessage(Text.of("&cNobody called " + name + " has been here."));
            return;
        }
        UUID id = target.getUniqueId();
        List<Piece> pieces = what.equals("all") ? DressCatalog.ALL : List.of(DressCatalog.get(what));
        int changed = 0;
        try {
            for (Piece p : pieces) {
                changed += service.give(id, p, give) ? 1 : 0;
            }
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: the give/take for " + name + " couldn't be written", e);
            sender.sendMessage(Text.of("&cThat couldn't be saved (see the console). " + changed + " piece(s) changed."));
            return;
        }
        String label = what.equals("all") ? "every piece" : "the " + pieces.get(0).name();
        if (changed == 0) {
            sender.sendMessage(Text.of("&7Nothing changed: " + target.getName() + (give ? " has " : " doesn't have ")
                    + label + (pieces.size() == 1 && pieces.get(0).starter() ? " (everyone starts with it)" : "")
                    + "."));
            return;
        }
        sender.sendMessage(Text.of((give ? "&aGave &f" : "&aTook &f") + label + (give ? " &ato &f" : " &afrom &f")
                + target.getName() + "&a." + (pieces.size() > 1 ? " &7(" + changed + " changed)" : "")));
        Player online = target.getPlayer();
        if (online != null && give) {
            online.sendMessage(Text.of("&dSomething new is in your Wardrobe! &7/hcm wardrobe"));
            DressService.chime(online, true);
        }
    }

    private static void list(DressService service, CommandSender sender) {
        sender.sendMessage(Text.of("&dThe Wardrobe's pieces &7(id - name - how it is got)"));
        for (Piece p : DressCatalog.ALL) {
            int price = service.settings().price(p);
            Goal g = p.goal();
            String how = p.starter() ? "everyone starts with it" : g != null ? "goal: " + g.words() + " x"
                    + service.settings().target(g) : price > 0 ? price + " tokens" : "an admin gives it";
            sender.sendMessage(Text.of("&7  &f" + p.id() + " &7- " + p.name() + " (" + p.kind().title() + ") - " + how));
        }
    }

    private static void status(HomeCraftManagement plugin, DressService service, CommandSender sender, String name) {
        if (name == null) {
            sender.sendMessage(Text.of("&dWardrobe &7- " + (service.settings().enabled() ? "&aon"
                    : "&coff &7(dressup.enabled)") + "&7, " + DressCatalog.ALL.size() + " pieces, shown in: "
                    + String.join(", ", service.settings().showIn())));
            ClubMirror mirror = service.mirror();
            sender.sendMessage(Text.of("&7  Mirror: " + (mirror == null ? "off" : mirror.statusLine())));
            if (service.houseMirrors() != null) {
                sender.sendMessage(Text.of("&7  " + service.houseMirrors().statusLine()));
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                sender.sendMessage(Text.of("&7  " + service.statusLine(p)));
            }
            return;
        }
        OfflinePlayer target = who(name);
        if (target == null) {
            sender.sendMessage(Text.of("&cNobody called " + name + " has been here."));
            return;
        }
        try {
            DressDao.Rows rows = service.rows(target.getUniqueId());
            List<String> owned = new ArrayList<>();
            for (Piece p : DressCatalog.ALL) {
                if (p.starter() || rows.owned().contains(p.id())) {
                    owned.add(p.id());
                }
            }
            sender.sendMessage(Text.of("&d" + target.getName() + "&7 has " + owned.size() + "/" + DressCatalog.ALL.size()
                    + ": &f" + String.join(", ", owned)));
            sender.sendMessage(Text.of("&7  Wearing: &f" + (rows.worn().isEmpty() ? "nothing"
                    : String.join(", ", rows.worn())) + "&7; unicorn: &f" + (rows.unicorn() ? "yes" : "no")));
            StringBuilder goals = new StringBuilder();
            for (Goal g : Goal.values()) {
                goals.append(goals.length() == 0 ? "" : ", ").append(g.id()).append(' ')
                        .append(rows.goals().getOrDefault(g, 0L)).append('/').append(service.settings().target(g));
            }
            sender.sendMessage(Text.of("&7  Goals: &f" + goals));
            Player online = target.getPlayer();
            if (online != null) {
                sender.sendMessage(Text.of("&7  " + service.statusLine(online)));
            }
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: " + name + "'s rows couldn't be read", e);
            sender.sendMessage(Text.of("&cThat couldn't be read (see the console)."));
        }
    }

    /** The tab list for {@code /hcm wardrobe ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args.length == 2 && "mirror".startsWith(typed)) {
            out.add("mirror");
        }
        if (!sender.hasPermission("hcm.admin")) {
            return out;
        }
        if (args.length == 2) {
            for (String s : List.of("give", "take", "list", "status")) {
                if (s.startsWith(typed)) {
                    out.add(s);
                }
            }
        } else if (args.length == 3 && !args[1].equalsIgnoreCase("list")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(typed)) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 4 && (args[1].equalsIgnoreCase("give") || args[1].equalsIgnoreCase("take"))) {
            if ("all".startsWith(typed)) {
                out.add("all");
            }
            for (String id : DressCatalog.ids()) {
                if (id.startsWith(typed)) {
                    out.add(id);
                }
            }
        }
        return out;
    }
}
