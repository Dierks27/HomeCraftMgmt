package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.christmas.ChristmasRules;
import com.dierks.homecraft.arcade.christmas.ChristmasService;
import com.dierks.homecraft.config.ChristmasConfig;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * {@code /hcm christmas} (0.62.0), in {@code /hcm turkey}'s style. With no word: your present and Santa's candy canes
 * (hcm.arcade.use). The admin words (hcm.admin): {@code status}; {@code preview <MM-DD> [HH:mm]} moves Christmas's clock
 * (only Christmas's) to try it early, {@code preview off} puts it back; {@code present give <player>} gives a player
 * their present now; {@code reset <player>} forgets their present, keepsake and today's candy canes (tokens already paid
 * are never paid again); {@code santa now} calls Santa to the Clubhouse, {@code santa stop} sends him away,
 * {@code santa auto} leaves him to the clock.
 *
 * <p>A preview is a try-out: what is given is marked under {@value ChristmasRules#TEST} and pays no tokens. So are the
 * candy canes of a Santa called outside his real visit, and only those (0.66.0: the presents, the Elf, the reindeer and
 * the plate are a try-out only in a preview, never because Santa was called; and {@code reset} keeps the real treat a
 * player left for Santa.) The permission and the word are checked before the plugin is touched.
 */
public final class ChristmasCommand {

    /** The admin words (hcm.admin). With no word it is the player's own line (hcm.arcade.use). */
    static final List<String> VERBS = List.of("status", "preview", "present", "reset", "santa", "elf", "reindeer");
    static final String USAGE = "Usage: /hcm christmas [status|preview <MM-DD> [HH:mm]|preview off|"
            + "present give <player>|reset <player>|santa now|stop|auto|elf where|move|"
            + "reindeer where|reset <player>]";
    static final String DENIED = "&cYou don't have permission.";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM yyyy h:mm a", Locale.US);

    private ChristmasCommand() {
    }

    /** {@code /hcm christmas [word ...]}: {@code args[0]} is "christmas". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        String verb = verb(args);
        if (verb == null) {
            if (!deny(sender, "hcm.arcade.use")) {
                sender.sendMessage(Text.of("&c" + (sender.hasPermission("hcm.admin") ? USAGE : "Usage: /hcm christmas")));
            }
            return;
        }
        if (deny(sender, permission(verb))) {
            return;
        }
        if (verb.isEmpty() && !(sender instanceof Player)) {
            sender.sendMessage(Text.of("&cOnly players have presents. &7" + USAGE));
            return;
        }
        ChristmasService xmas = plugin.christmas();
        if (xmas == null) {
            sender.sendMessage(Text.of("&cChristmas is not running."));
            return;
        }
        switch (verb) {
            case "status" -> status(plugin, sender, xmas);
            case "preview" -> preview(plugin, sender, args, xmas);
            case "present" -> present(plugin, sender, args, xmas);
            case "reset" -> reset(plugin, sender, args, xmas);
            case "santa" -> santa(plugin, sender, args, xmas);
            case "elf" -> elf(plugin, sender, args);
            case "reindeer" -> reindeer(plugin, sender, args);
            default -> mine((Player) sender, xmas);
        }
    }

    /** {@code /hcm christmas}: your present and your candy canes. */
    private static void mine(Player p, ChristmasService xmas) {
        ChristmasService.View v = xmas.view();
        try {
            long[] m = xmas.marks(p.getUniqueId());
            for (String line : mineLines(v.presents(), v.unopened().contains(p.getUniqueId()), m[0] > 0, xmas.santaOn(),
                    m[1] > 0, m[2], xmas.settings().canesPerDay())) {
                p.sendMessage(Text.of(line));
            }
        } catch (SQLException e) {
            p.sendMessage(Text.of("&cCouldn't look that up just now."));
        }
    }

    /** {@code /hcm christmas status}. */
    private static void status(HomeCraftManagement plugin, CommandSender sender, ChristmasService xmas) {
        Christmas c = xmas.settings();
        ChristmasService.View v = xmas.view();
        LocalDateTime now = xmas.now();
        sender.sendMessage(Text.of("&6Christmas &7- " + (c.enabled() ? "&aon" : "&coff &7(arcade.events.christmas)")
                + (xmas.previewing() ? " &e(preview)" : "")));
        sender.sendMessage(Text.of("&7Christmas's clock: &f" + WHEN.format(now) + (xmas.previewing() ? " &e(preview;"
                + " /hcm christmas preview off)" : "")));
        sender.sendMessage(Text.of("&7Decorations &f" + ChristmasConfig.dayText(c.decorFrom()) + " to "
                + ChristmasConfig.dayText(c.decorTo()) + " &7- " + (v.decorations() ? "&aup" : "&7not up")));
        sender.sendMessage(Text.of("&7Presents &f" + ChristmasConfig.dayText(c.presentsFrom()) + " to "
                + ChristmasConfig.dayText(c.presentsTo()) + " &7- " + (v.presents() ? "&aunder the tree: &f"
                + v.unopened().size() + " &7of &f" + v.listed().size() + " &7still wrapped" : "&7not yet")));
        sender.sendMessage(Text.of("&7Santa &f" + ChristmasConfig.dayText(c.santaDay()) + " " + c.santaFrom() + "-"
                + c.santaTo() + " &7- " + (v.santa() ? "&avisiting" : "&7not visiting")
                + (xmas.santaOverride() == null ? "" : xmas.santaOverride() ? " &e(called: santa now)"
                : " &e(sent away: santa stop)")));
        sender.sendMessage(Text.of(markedLine(xmas.edition(), xmas.testing(), xmas.presentEdition())
                + "&7. Stockings and presents for: &f" + names(v)));
        String club = com.dierks.homecraft.games.clubhouse.Clubhouse.christmasLine(plugin.games());
        sender.sendMessage(Text.of("&7" + (club == null ? "The Clubhouse isn't open." : club)));
        // 0.66.0: the Elf, the reindeer hunt, cookies for Santa
        ChristmasConfig.Fun f = plugin.config().christmasFun();
        sender.sendMessage(Text.of(funLine("The Elf", f.elf(), f.elfFrom(), f.elfTo(), f.elfTokens()
                + " tokens and a candy cane a day")));
        sender.sendMessage(Text.of(funLine("Reindeer hunt", f.reindeer(), f.reindeerFrom(), f.reindeerTo(),
                f.reindeerTokens() + " tokens and Rudolph's Red Nose for all eight")));
        sender.sendMessage(Text.of("&7Cookies for Santa " + (f.cookies() ? "&f" + ChristmasConfig.dayText(f.plateFrom())
                + "&7, thank-you &f" + ChristmasConfig.dayText(f.thanksFrom()) + " to "
                + ChristmasConfig.dayText(f.thanksTo()) + " &7- " + f.cookieCanes() + " candy canes and "
                + f.cookieTokens() + " tokens" : "&coff") + "&7. Hint at the door: " + (f.hint() ? "&aon" : "&coff")));
        for (String line : com.dierks.homecraft.games.clubhouse.Clubhouse.christmasFunLines(plugin.games())) {
            sender.sendMessage(Text.of("&7" + line));
        }
    }

    /**
     * What things are marked under. 0.66.0: Santa called in early is a try-out of his candy canes only ({@code canes});
     * the presents, the Elf, the reindeer and the plate stay under the year ({@code rest}).
     */
    static String markedLine(String canes, boolean tryOut, String rest) {
        return "&7Marked under &f" + canes + (tryOut ? " &e(a try-out: no tokens)" : "")
                + (rest.equals(canes) ? "" : "&7; the presents, the Elf, the reindeer and the plate under &f" + rest);
    }

    /** One of the little events' status lines: its switch, its days, what it gives. */
    static String funLine(String name, boolean on, java.time.MonthDay from, java.time.MonthDay to, String gives) {
        return "&7" + name + " " + (on ? "&f" + ChristmasConfig.dayText(from) + " to " + ChristmasConfig.dayText(to)
                + " &7- " + gives : "&coff");
    }

    /** {@code /hcm christmas elf where|move} (0.66.0). */
    private static void elf(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        String w = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "";
        com.dierks.homecraft.arcade.christmas.ChristmasFunService fun = plugin.christmasFun();
        if (fun == null || !(w.equals("where") || w.equals("move"))) {
            sender.sendMessage(Text.of("&cUsage: /hcm christmas elf where|move"));
            return;
        }
        if (w.equals("move")) {
            fun.elfMove();
            plugin.getLogger().info("Admin " + sender.getName() + " moved the Christmas elf on a place");
            sender.sendMessage(Text.of("&aThe elf moves to its next hiding place &7(for the rest of today; it is there"
                    + " within a second)."));
            return;
        }
        List<String> lines = com.dierks.homecraft.games.clubhouse.Clubhouse.christmasFunLines(plugin.games());
        sender.sendMessage(Text.of("&7" + (lines.isEmpty() ? "The Clubhouse isn't open." : lines.getFirst())));
    }

    /** {@code /hcm christmas reindeer where|reset <player>} (0.66.0). */
    private static void reindeer(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        String w = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "";
        com.dierks.homecraft.arcade.christmas.ChristmasFunService fun = plugin.christmasFun();
        if (fun != null && w.equals("where")) {
            List<String> lines = com.dierks.homecraft.games.clubhouse.Clubhouse.christmasDeerLines(plugin.games());
            if (lines.isEmpty()) {
                sender.sendMessage(Text.of("&7The Clubhouse isn't open."));
            }
            for (String line : lines) {
                sender.sendMessage(Text.of("&7" + line));
            }
            return;
        }
        if (fun == null || !w.equals("reset") || args.length < 4) {
            sender.sendMessage(Text.of("&cUsage: /hcm christmas reindeer where|reset <player>"));
            return;
        }
        UUID id = idOf(args[3]);
        if (id == null) {
            sender.sendMessage(Text.of("&cNo player called '" + args[3] + "' has been here."));
            return;
        }
        try {
            int n = fun.resetReindeer(id);
            plugin.getLogger().info("Admin " + sender.getName() + " reset " + args[3] + "'s reindeer (" + n + " marks)");
            sender.sendMessage(Text.of("&a" + args[3] + "'s reindeer are all hidden again &7(" + n + " mark"
                    + (n == 1 ? "" : "s") + "). Tokens already paid are never paid again."));
        } catch (SQLException e) {
            sender.sendMessage(Text.of("&cCouldn't reset: " + e.getMessage()));
        }
    }

    private static String names(ChristmasService.View v) {
        if (v.listed().isEmpty()) {
            return "nobody yet";
        }
        StringBuilder sb = new StringBuilder();
        for (ChristmasRules.Seen s : v.listed()) {
            if (!sb.isEmpty()) {
                sb.append(", ");
            }
            sb.append(s.name());
        }
        return sb.toString();
    }

    /** {@code /hcm christmas preview <MM-DD> [HH:mm]|off}. */
    private static void preview(HomeCraftManagement plugin, CommandSender sender, String[] args, ChristmasService xmas) {
        if (args.length < 3) {
            sender.sendMessage(Text.of("&cUsage: /hcm christmas preview <MM-DD> [HH:mm] &7or &c/hcm christmas preview off"));
            return;
        }
        if (args[2].equalsIgnoreCase("off")) {
            xmas.previewOff();
            plugin.getLogger().info("Admin " + sender.getName() + " ended the Christmas preview");
            sender.sendMessage(Text.of("&aChristmas's clock is the real one again."));
            return;
        }
        LocalDateTime to = ChristmasRules.previewTarget(args[2], args.length >= 4 ? args[3] : null, xmas.now());
        if (to == null) {
            sender.sendMessage(Text.of("&c'" + args[2] + (args.length >= 4 ? " " + args[3] : "")
                    + "' is not a day (MM-DD) and a time (HH:mm)."));
            return;
        }
        xmas.preview(to);
        plugin.getLogger().info("Admin " + sender.getName() + " started a Christmas preview at " + to);
        sender.sendMessage(Text.of("&aChristmas's clock is now &f" + WHEN.format(to) + "&a. &7A try-out: presents and"
                + " candy canes are marked as a test, no tokens. &f/hcm christmas preview off &7ends it."));
    }

    /** {@code /hcm christmas present give <player>}. */
    private static void present(HomeCraftManagement plugin, CommandSender sender, String[] args, ChristmasService xmas) {
        if (args.length < 4 || !args[2].equalsIgnoreCase("give")) {
            sender.sendMessage(Text.of("&cUsage: /hcm christmas present give <player>"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[3]);
        if (target == null) {
            sender.sendMessage(Text.of("&cPlayer '" + args[3] + "' is not online."));
            return;
        }
        ChristmasService.Open o = xmas.givePresent(target);
        plugin.getLogger().info("Admin " + sender.getName() + " gave " + target.getName() + " their Christmas present: "
                + o);
        sender.sendMessage(Text.of(presentLine(target.getName(), o)));
    }

    /** What {@code present give} tells the admin. */
    static String presentLine(String name, ChristmasService.Open o) {
        return switch (o) {
            case OPENED -> "&a" + name + " opened their present.";
            case ALREADY -> "&e" + name + " has opened their present already. &7/hcm christmas reset " + name;
            case NO_ROOM -> "&e" + name + " has no room for it.";
            default -> "&cCouldn't give " + name + " their present (" + o.name().toLowerCase(Locale.ROOT) + ").";
        };
    }

    /** {@code /hcm christmas reset <player>}. */
    private static void reset(HomeCraftManagement plugin, CommandSender sender, String[] args, ChristmasService xmas) {
        if (args.length < 3) {
            sender.sendMessage(Text.of("&cUsage: /hcm christmas reset <player>"));
            return;
        }
        UUID id = idOf(args[2]);
        if (id == null) {
            sender.sendMessage(Text.of("&cNo player called '" + args[2] + "' has been here."));
            return;
        }
        try {
            int n = xmas.reset(id);
            if (plugin.christmasFun() != null) {
                n += plugin.christmasFun().reset(id); // 0.66.0: the elf, the reindeer, the plate
            }
            plugin.getLogger().info("Admin " + sender.getName() + " reset " + args[2] + "'s Christmas (" + n + " marks)");
            sender.sendMessage(Text.of(resetLine(args[2], n)));
        } catch (SQLException e) {
            sender.sendMessage(Text.of("&cCouldn't reset: " + e.getMessage()));
        }
    }

    /**
     * What {@code reset} tells the admin: what was forgotten, and that the treat left for Santa was not (0.66.0: from
     * Christmas morning it could never be put back; the thank-you can be had again).
     */
    static String resetLine(String name, int marks) {
        return "&a" + name + "'s present, candy canes, elf, reindeer and Santa's thank-you are reset &7(" + marks + " mark"
                + (marks == 1 ? "" : "s") + "). &fThe treat they left for Santa stays on the plate&7 (only a preview's is"
                + " cleared). Tokens already paid are never paid again.";
    }

    /**
     * What {@code santa now} tells the admin. Called in outside his own visit ({@code tryOut}), Santa's candy canes
     * are a try-out; the presents, the Elf, the reindeer and the plate never are for this (0.66.0), and the way back is
     * always said.
     */
    static String santaNowLine(boolean tryOut) {
        return "&aSanta is on his way to the Clubhouse" + (tryOut ? " &7(a try-out: his candy canes are marked as a test,"
                + " no tokens; the presents, the Elf, the reindeer and the plate carry on for real)" : "")
                + ". &7/hcm christmas santa auto puts him back on the clock.";
    }

    private static UUID idOf(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(name);
        return op == null ? null : op.getUniqueId();
    }

    /** {@code /hcm christmas santa now|stop|auto}. */
    private static void santa(HomeCraftManagement plugin, CommandSender sender, String[] args, ChristmasService xmas) {
        String w = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "";
        switch (w) {
            case "now" -> {
                xmas.santa(Boolean.TRUE);
                sender.sendMessage(Text.of(santaNowLine(xmas.testing())));
            }
            case "stop" -> {
                xmas.santa(Boolean.FALSE);
                sender.sendMessage(Text.of("&aSanta is leaving the Clubhouse. &7/hcm christmas santa auto puts him back"
                        + " on the clock."));
            }
            case "auto" -> {
                xmas.santa(null);
                sender.sendMessage(Text.of("&aSanta comes and goes by the clock again."));
            }
            default -> {
                sender.sendMessage(Text.of("&cUsage: /hcm christmas santa now|stop|auto"));
                return;
            }
        }
        plugin.getLogger().info("Admin " + sender.getName() + " ran /hcm christmas santa " + w);
    }

    // ---- the words (pure) -------------------------------------------------------------------

    /** The word, lower case: "" for none, null for one it doesn't know. */
    static String verb(String[] args) {
        if (args == null || args.length < 2 || args[1] == null || args[1].isBlank()) {
            return "";
        }
        String w = args[1].trim().toLowerCase(Locale.ROOT);
        return VERBS.contains(w) ? w : null;
    }

    /** Who may use the word: anyone with the Arcade for their own line, admins for the rest (no new nodes). */
    static String permission(String verb) {
        return verb == null || verb.isEmpty() ? "hcm.arcade.use" : "hcm.admin";
    }

    private static boolean deny(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return false;
        }
        sender.sendMessage(Text.of(DENIED));
        return true;
    }

    /** What {@code /hcm christmas} tells a player. */
    static List<String> mineLines(boolean presentsOut, boolean waiting, boolean opened, boolean santa,
                                  boolean keepsake, long canesToday, int perDay) {
        List<String> out = new java.util.ArrayList<>();
        if (waiting) {
            out.add("&c&lMerry Christmas! &fYour present is under the Clubhouse tree. Tap it to open it!");
        } else if (opened) {
            out.add("&fYou opened your Christmas present. &7Merry Christmas!");
        } else if (!presentsOut) {
            out.add("&7Presents come on Christmas morning, under the Clubhouse tree.");
        }
        if (santa) {
            out.add(!keepsake ? "&fSanta is at the Clubhouse! &7Tap him for a candy cane."
                    : canesToday < perDay ? "&fSanta is at the Clubhouse! &7Candy canes for you today: &f"
                    + (perDay - canesToday) + "&7."
                    : "&fSanta is at the Clubhouse. &7That's all your candy canes for today.");
        }
        return out;
    }
}
