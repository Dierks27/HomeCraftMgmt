package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /hcm games snowball ...} and {@code /hcm snowball ...} (0.62.0): {@code status}; {@code on}, {@code off} and
 * {@code auto} (out whatever the date, away whatever the date, or the season decides); {@code start} (an admin in the
 * Hub joins and starts a round now, with the setup as it is); {@code stop} (the round ends now); {@code here} (the
 * square is drawn around where you stand) and {@code here clear}; and {@code rebuild} (taken down and drawn again).
 */
final class SnowballAdmin implements GameAdmin {

    static final List<String> SUBS = List.of("status", "on", "off", "auto", "start", "stop", "here", "rebuild");

    private final SnowballFight game;

    SnowballAdmin(SnowballFight game) {
        this.game = game;
    }

    @Override
    public String name() {
        return "snowball";
    }

    @Override
    public void handle(CommandSender sender, String[] args) {
        String sub = args == null || args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        switch (sub) {
            case "status" -> {
                for (String line : game.statusLines()) {
                    out.add("&7" + line);
                }
            }
            case "on" -> out.add(game.setForce(SnowSeason.Force.ON));
            case "off" -> out.add(game.setForce(SnowSeason.Force.OFF));
            case "auto" -> out.add(game.setForce(SnowSeason.Force.AUTO));
            case "here" -> {
                boolean clear = args.length > 1 && args[1].equalsIgnoreCase("clear");
                if (clear) {
                    out.add(game.clearPlace());
                } else if (sender instanceof Player p) {
                    out.add(game.setPlace(p));
                } else {
                    out.add("&cOnly a player can do that - stand where the snowy square should be.");
                }
            }
            case "rebuild" -> {
                game.rebuild();
                out.add("&aThe snowy square is taken down and drawn again in a moment"
                        + (game.round() != null ? " (after this round)." : "."));
            }
            case "stop" -> {
                if (game.round() == null) {
                    out.add("&7No round is on.");
                } else {
                    game.endNow(true);
                    out.add("&aThe round stopped.");
                }
            }
            case "start" -> {
                if (!(sender instanceof Player p)) {
                    out.add("&cOnly a player in the Hub can start a round.");
                } else {
                    Hub hub = Hub.running(game.games());
                    if (!game.season()) {
                        out.add("&cIt isn't out: /hcm games snowball on first.");
                    } else if (hub == null || !hub.inside(p)) {
                        out.add("&cGo to the Hub first (/hcm hub).");
                    } else if (game.arena() == null) {
                        out.add("&cThe snowy square isn't drawn yet: /hcm games snowball status says why.");
                    } else {
                        game.join(p);
                        out.add(game.go(p) ? "&aA round started." : "&cIt can't start - see the line over your bar.");
                    }
                }
            }
            default -> out.addAll(help());
        }
        for (String line : out) {
            sender.sendMessage(Text.of(line));
        }
    }

    @Override
    public List<String> tab(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (args == null || args.length <= 1) {
            String typed = args == null || args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            for (String s : SUBS) {
                if (s.startsWith(typed)) {
                    out.add(s);
                }
            }
        } else if (args.length == 2 && "here".equalsIgnoreCase(args[0]) && "clear".startsWith(
                args[1].toLowerCase(Locale.ROOT))) {
            out.add("clear");
        }
        return out;
    }

    @Override
    public List<String> help() {
        return List.of("&e/hcm games snowball status &7- out or not, where the square is, the round",
                "&e/hcm games snowball on|off|auto &7- out now, away now, or by its season",
                "&e/hcm games snowball start &7- start a round now (you, in the Hub)",
                "&e/hcm games snowball stop &7- end the round now",
                "&e/hcm games snowball here [clear] &7- the square around where you stand (clear: found by itself)",
                "&e/hcm games snowball rebuild &7- take the square down and draw it again");
    }
}
