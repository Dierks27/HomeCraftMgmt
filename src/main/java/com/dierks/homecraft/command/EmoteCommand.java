package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.EmoteRules;
import com.dierks.homecraft.emote.Emotes;
import com.dierks.homecraft.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /hcm emote}: the emotes' pictures; {@code /hcm emote <name>}: that one ({@link Emotes#USE}). For admins (hcm.admin)
 * {@code status}.
 */
public final class EmoteCommand {

    private EmoteCommand() {
    }

    static List<String> words() {
        return Emote.all().stream().map(Emote::id).toList();
    }

    static String usage() {
        return "Usage: /hcm emote [" + String.join("|", words()) + "]";
    }

    /** What is wrong with the words of {@code /hcm emote ...} ({@code args[0]} is "emote"), or {@code null}. */
    static String argsError(String[] args) {
        return args.length < 2 || args.length == 2 && (Emote.byId(args[1]) != null || args[1].equalsIgnoreCase("status"))
                ? null : usage();
    }

    /** {@code /hcm emote ...}: {@code args[0]} is "emote". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        Emotes emotes = plugin.emotes();
        if (emotes == null) {
            sender.sendMessage(Text.of("&cEmotes aren't running."));
            return;
        }
        if (args.length == 2 && args[1].equalsIgnoreCase("status")) {
            if (sender.hasPermission("hcm.admin")) {
                emotes.statusLines().forEach(l -> sender.sendMessage(Text.of(l)));
            } else {
                sender.sendMessage(Text.of("&cYou don't have permission."));
            }
            return;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.of("&cOnly a player can do that. " + usage()));
            return;
        }
        EmoteRules.No no = args.length < 2 ? emotes.open(p) : emotes.ask(p, Emote.byId(args[1]));
        if (no != null && !no.words().isEmpty()) {
            p.sendActionBar(Text.of("&b" + no.words()));
        }
    }

    /** The tab list for {@code /hcm emote ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 2) {
            List<String> all = new ArrayList<>(words());
            if (sender.hasPermission("hcm.admin")) {
                all.add("status");
            }
            for (String s : all) {
                if (s.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
