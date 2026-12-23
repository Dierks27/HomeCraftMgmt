package com.dierks.homecraft.gui.games.trial;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.trial.DropperText;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.trial.TrialText;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.daily.DailyLookup;
import com.dierks.homecraft.gui.games.daily.DailyText;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * How a run went (27, spec §11), opened once the player is back home, or (0.38.3) back in the Clubhouse,
 * where Play again hands them straight out to the start and 22 reads "Back to the courses".
 *
 * <p>4 the time; 11 how it was taken (a new best, your best, "That run didn't count" and why, or
 * a test run); 12 a dropper's bonks ("No bonks - perfect drop!" or "Bonks: 2"); 13 "Play again" — offered only once the return teleport has landed (a time trial is
 * a skill game, so a second go is about getting better); 15 the record; 16 tokens earned; 22 Back
 * to all the courses.
 *
 * <p>A Fresh course's run (GEN-SPEC §5.4) shows its course code in the header's NAME ("Course code
 * HARD-40", for Bedrock), 14 its stars ("★★☆ 2 stars!"), what the next one needs and the week's
 * Star Chart total, and 15 is the set's best on its board, in the set's words ("this week").
 */
public final class ResultMenu extends GameMenu {

    private final TimeTrials trials;
    private final TimeTrials.Result result;

    public ResultMenu(HomeCraftManagement plugin, TimeTrials trials, TimeTrials.Result result, Player viewer) {
        super(plugin, trials, viewer, () -> trials.open(viewer, null));
        this.trials = trials;
        this.result = result;
        init(27, Text.of(MenuStyle.title(result.courseName())));
    }

    @Override
    protected void build() {
        fill();
        set(4, Menus.icon(Material.CLOCK, headerName(result)), null);
        set(11, verdict(), null);
        if (result.dropper()) {
            set(12, Menus.icon(Material.WATER_BUCKET, DropperText.bonks(result.bonks()),
                    "&7Bonks send you back to the top of a level.", "&7Fewer bonks, faster time!"), null);
        }
        if (trials.playAgainReady(viewer)) { // home, or (0.38.3) in the Clubhouse: handed straight out
            set(13, Menus.icon(Material.LIME_CONCRETE, "&aPlay again", "&7Back to the start line."),
                    e -> trials.again(viewer, result));
        } else {
            set(13, Menus.icon(Material.GRAY_DYE, "&7Play again &8- once you're back"), null);
        }
        TimeTrials.Daily daily = result.daily();
        if (daily != null) {
            GamesDao.ScoreRow record = trials.recordOn(daily.board());
            set(15, Menus.icon(Material.GOLD_INGOT, trials.setBestLine(record, viewer, daily.cadence())
                    .replaceFirst("^&7", "&6")), null);
            if ((result.counted() || result.helped()) && daily.stars() > 0) {
                set(14, Menus.glint(Menus.icon(Material.NETHER_STAR, starsName(daily), starsLore(daily)),
                        daily.stars() >= 3), null);
            }
        } else {
            GamesDao.ScoreRow record = trials.record(result.courseId());
            set(15, Menus.icon(Material.GOLD_INGOT, record == null ? "&7No record yet"
                    : "&6Record: &f" + TrialText.time(record.score()) + " &7by &f" + trials.holder(record.player())),
                    null);
        }
        if (result.counted()) {
            set(16, Menus.icon(Material.GOLD_NUGGET, result.earned() > 0 ? "&eEarned &6" + TrialText.tokens(result.earned())
                    : "&7No tokens from this run", daily != null ? "&7Your time is on " + boardWords(daily.cadence())
                    + " board." : "&7Your time is on the high scores."), null);
        } else if (result.helped() && result.earned() > 0) {
            set(16, Menus.icon(Material.GOLD_NUGGET, "&eEarned &6" + TrialText.tokens(result.earned())), null);
        }
        exitTile();
        if (trials.inClubhouse(viewer)) { // 0.38.3: the way on from the Clubhouse, its key fact in the NAME
            set(getInventory().getSize() - 5, Menus.exit(plugin, viewer,
                    Menus.icon(Material.BARRIER, "&cBack to the courses",
                    "&7Pick another course,", "&7or tap Leave game to go home."), true), e -> back.run());
        }
    }

    /** The header's NAME: "&amp;bHard Parkour: &amp;f0:42.1 &amp;8· &amp;7Course code HARD-40" (no code: none). */
    static String headerName(TimeTrials.Result result) {
        TimeTrials.Daily d = result.daily();
        return "&b" + result.courseName() + ": &f" + TrialText.time(result.ms())
                + DailyLookup.codeSuffix(d == null ? null : d.code());
    }

    /** "today's", "this week's", "this course's". */
    static String boardWords(int cadence) {
        return cadence == 1 ? "today's" : cadence == 7 ? "this week's" : "this course's";
    }

    /** "&amp;e★★☆ 2 stars!" */
    static String starsName(TimeTrials.Daily daily) {
        return "&e" + DailyText.starsWon(daily.stars());
    }

    /**
     * What the next star needs (or top marks), a run with no bonks too after a bonked run on a Hard
     * dropper ({@link TimeTrials.Daily#cleanNeeded}), and the week's total.
     */
    static String[] starsLore(TimeTrials.Daily daily) {
        List<String> out = new ArrayList<>();
        String next = DailyText.trialNext(daily.stars(), daily.goldMs(), daily.silverMs(), daily.cleanNeeded());
        if (!next.isEmpty()) {
            out.add("&7" + next);
        }
        if (daily.weekStars() >= 0) {
            out.add(DailyText.weekLine(daily.weekStars()));
        }
        return out.toArray(new String[0]);
    }

    private ItemStack verdict() {
        if (result.test()) {
            return Menus.icon(Material.PAPER, "&dTest run &7- nothing recorded", result.reason() == null
                    ? "&7It would have counted." : "&7It wouldn't have counted: " + result.reason() + ".");
        }
        if (result.helped()) {
            return Menus.icon(Material.LIME_DYE, "&aYou made it!", "&7With a little help from your group.",
                    "&7Land every level yourself for a time.");
        }
        if (!result.counted()) {
            return Menus.icon(Material.REDSTONE, "&cThat run didn't count", "&7" + capital(result.reason()) + ".");
        }
        boolean daily = result.daily() != null;
        int cadence = daily ? result.daily().cadence() : 7;
        if (result.record()) {
            return Menus.icon(Material.NETHER_STAR, daily ? "&6★ " + GenCopy.bestOf(cadence) + " time!"
                    : "&6★ New course record!");
        }
        if (result.personalBest()) {
            return Menus.icon(Material.EMERALD, daily ? "&e★ " + GenCopy.yourBest(cadence) + "!" : "&e★ New best!");
        }
        return Menus.icon(Material.CLOCK, result.best() == null ? "&7Finished"
                : (daily ? "&7" + GenCopy.yourBest(cadence) + ": &f" : "&7Your best: &f") + TrialText.time(result.best()));
    }

    private static String capital(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
