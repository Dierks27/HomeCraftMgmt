package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * {@code /hcm games castle status|rebuild|claim [confirm]|tp|level|gifts|story}: what the castle is doing, check it against its
 * plan now, claim its box, go and look (the playroom's {@code /hcm games lava}, for the castle), how hard its games are,
 * how many gifts stand in the tower room, and what was begun and finished there.
 *
 * <ul>
 *   <li>{@code status}: the plan, who is in, the builds and why it is closed; the roses, the garden and the gifts; the last visit.</li>
 *   <li>{@code rebuild}: check it against its plan and put back anything that differs, once it is empty; a closed castle
 *       opens again this way.</li>
 *   <li>{@code claim}: whether the box is claimed. {@code claim confirm} claims it even with blocks in it (the next build
 *       clears them) and opens it again.</li>
 *   <li>{@code tp}: onto the plaza to look round, as an admin (not a visit, nothing taken); only once it is built.</li>
 *   <li>{@code level}: how hard one activity is now, for everybody, and what somebody online usually plays; with a level both
 *       are that (as if they had tapped the turtle, the rabbit or the fox beside it and finished it).</li>
 *   <li>{@code gifts}: how many of the five gifts stand there, or make it so many; the next finale then brings a box, today
 *       too, so what somebody's trying out used is put back.</li>
 *   <li>{@code story}: the last visits, everybody's or one player's: what they began, what they finished and where they
 *       stopped; and how often that was so for each game.</li>
 * </ul>
 * The framework checks {@code hcm.games.admin} and runs this inside the game's guard.
 */
final class CastleAdmin implements GameAdmin {

    /** The word after {@code /hcm games}. */
    static final String NAME = "castle";
    /** Its subcommands, in help order. */
    static final List<String> SUBS = List.of("status", "rebuild", "claim", "tp", "level", "gifts", "story");
    static final List<String> HELP = List.of("&e/hcm games castle status|rebuild|claim [confirm]|tp &7- Rosebell Castle:"
            + " what it is doing, check it against its plan, claim its box, go and look",
            "&e/hcm games castle level <player> <tea|ball|tiara> [easy|normal|hard] &7- how hard it is now and what"
                    + " they usually play (the turtle, the rabbit or the fox by that activity), or make it so",
            "&e/hcm games castle gifts [0-5] &7- how many gifts stand in the tower room, or make it so many (the next"
                    + " fireworks bring a box again, today too)",
            "&e/hcm games castle story [player] &7- the last visits: which games were begun, which were finished, and where"
                    + " the others stopped");
    /** Refused while it isn't built and checked: there may be nothing to stand on. */
    static final String TP_NOT_BUILT = "&cThe castle isn't built and checked yet. See /hcm games castle status (and"
            + " /hcm games castle rebuild).";

    private final Castle game;

    CastleAdmin(Castle game) {
        this.game = game;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void handle(CommandSender sender, String[] args) {
        String sub = args == null || args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("tp")) {
            tp(sender);
            return;
        }
        if (sub.equals("level")) {
            Player p = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
            sender.sendMessage(Text.of(level(game.levels(), p == null ? null : p.getUniqueId(),
                    p == null ? null : p.getName(), args)));
            return;
        }
        if (sub.equals("gifts")) {
            sender.sendMessage(Text.of(gifts(game.service() == null ? null : game.evening(), args, closedWhy())));
            return;
        }
        if (sub.equals("story")) {
            for (String line : game.story().lines(args.length > 1 ? args[1] : null, game.games().clock().zone())) {
                sender.sendMessage(Text.of("&7" + line));
            }
            return;
        }
        for (String line : lines(game.service(), sub, args, closedWhy())) {
            sender.sendMessage(Text.of(line));
        }
        if (sub.equals("status") && game.service() != null) {
            sender.sendMessage(Text.of("&7" + game.evening().words()));
            String last = game.story().last(game.games().clock().zone());
            if (last != null) {
                sender.sendMessage(Text.of("&7" + last));
            }
        }
    }

    /** What {@code gifts [n]} does and answers; {@code evening} is {@code null} while the castle isn't running. */
    static String gifts(CastleEvening evening, String[] args, String closedWhy) {
        if (evening == null) {
            return notRunning(closedWhy);
        }
        if (args.length > 1) {
            if (!args[1].matches("[0-5]")) {
                return HELP.get(2);
            }
            evening.gifts(Integer.parseInt(args[1]));
        }
        int n = evening.rules().gifts();
        return "&7The tower room has &f" + n + "&7 of its " + EveningRules.GIFTS + " gifts" + (args.length > 1
                ? "; the next fireworks bring a box." : ".");
    }

    /** Why the game isn't running, for status: the framework's reason. */
    private String closedWhy() {
        try {
            String why = game.games().closedReason(game);
            return why == null || why.isBlank() ? "it is switched off (games.castle.enabled)" : why;
        } catch (RuntimeException e) {
            return "it is switched off";
        }
    }

    /**
     * What a subcommand answers ({@code &}-coded lines), with no server needed.
     *
     * @param s         the running castle, or {@code null} while the game is off
     * @param closedWhy why it isn't running
     */
    static List<String> lines(CastleService s, String sub, String[] args, String closedWhy) {
        List<String> out = new ArrayList<>();
        switch (sub) {
            case "status" -> {
                out.add("&d" + CastleText.NAME);
                if (s == null) {
                    out.add("&7Not running: " + closedWhy);
                } else {
                    for (String line : s.statusLines()) {
                        out.add("&7" + line);
                    }
                }
            }
            case "rebuild" -> out.add(s == null ? notRunning(closedWhy) : s.requestRebuild());
            case "claim" -> {
                if (s == null) {
                    out.add(notRunning(closedWhy));
                } else {
                    out.addAll(s.claim(args != null && args.length > 1 && args[1].equalsIgnoreCase("confirm")));
                }
            }
            default -> out.addAll(HELP);
        }
        return out;
    }

    /** What {@code level <player> <activity> [level]} does and answers; {@code id} is the player's, when they are online. */
    static String level(CastleLevels levels, UUID id, String name, String[] args) {
        CastleActivity a = args.length > 2 ? CastleActivity.of(args[2]) : null;
        SkillLevel to = args.length > 3 ? SkillLevel.of(args[3]) : null;
        if (args.length > 1 && id == null) {
            return "&c" + args[1] + " isn't online.";
        }
        if (a == null || args.length > 3 && to == null) {
            return HELP.get(1);
        }
        if (to != null) {
            levels.choose(id, a, to);
            levels.usual(id, a, to);
        }
        SkillLevel usual = levels.usual(id, a);
        return "&7" + a.id() + " is &f" + levels.next(a).id() + "&7 for everybody now; " + name + ": usually &f"
                + (usual == null ? "none yet" : usual.id()) + "&7, finished " + levels.times(id, a) + " times";
    }

    private static String notRunning(String why) {
        return "&cRosebell Castle isn't running: " + why + ".";
    }

    /** Why an admin can't be put in the castle now, or {@code null} when they can. */
    static String tpRefusal(CastleService s, boolean worldLoaded, String closedWhy) {
        if (s == null) {
            return notRunning(closedWhy);
        }
        return s.site() == null || !worldLoaded || !s.verified() ? TP_NOT_BUILT : null;
    }

    /** Onto the plaza, as an admin: a plain teleport, refused while in a game or while the castle isn't checked. */
    private void tp(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.of("&cOnly a player can go there."));
            return;
        }
        if (game.games().sessions().session(p) != null) {
            p.sendMessage(Text.of("&cLeave your game first (/hcm leave)."));
            return;
        }
        CastleService s = game.service();
        World w = s == null || s.world().isEmpty() ? null : Bukkit.getWorld(s.world());
        String why = tpRefusal(s, w != null, closedWhy());
        if (why != null) {
            p.sendMessage(Text.of(why));
            return;
        }
        CastleSite.Spot at = s.site().arrival(0);
        p.teleport(new Location(w, at.x(), at.y(), at.z(), at.yaw(), at.pitch()));
        p.sendMessage(Text.of("&aYou're at Rosebell Castle &7(looking round as an admin, not visiting)."));
    }

    @Override
    public List<String> tab(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        String last = args == null || args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args == null || args.length <= 1) {
            for (String s : SUBS) {
                if (s.startsWith(last)) {
                    out.add(s);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("claim") && "confirm".startsWith(last)) {
            out.add("confirm");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("gifts")) {
            for (int n = 0; n <= EveningRules.GIFTS; n++) {
                if (String.valueOf(n).startsWith(last)) {
                    out.add(String.valueOf(n));
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("story")) {
            Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase(Locale.ROOT).startsWith(last))
                    .forEach(out::add);
        } else if (args[0].equalsIgnoreCase("level")) {
            List<String> words = new ArrayList<>();
            if (args.length == 2) {
                Bukkit.getOnlinePlayers().forEach(p -> words.add(p.getName()));
            } else if (args.length == 3) {
                for (CastleActivity a : CastleActivity.values()) {
                    words.add(a.id());
                }
            } else if (args.length == 4) {
                for (SkillLevel l : SkillLevel.values()) {
                    words.add(l.id());
                }
            }
            words.removeIf(w -> !w.toLowerCase(Locale.ROOT).startsWith(last));
            out.addAll(words);
        }
        return out;
    }

    @Override
    public List<String> help() {
        return HELP;
    }
}
