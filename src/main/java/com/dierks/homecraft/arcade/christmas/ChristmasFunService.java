package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.christmas.ChristmasFun.Plate;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.storage.AchievementDao;
import com.dierks.homecraft.util.TokenPrizes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The little Christmas events (0.66.0): what the Elf, the reindeer and Santa's plate give, and who has had what. The
 * Clubhouse draws them and hands its taps here; the rules are {@link ChristmasFun}'s, the clock (and an admin's preview)
 * {@link ChristmasService}'s.
 *
 * <p>Every find and gift is marked in {@code player_counters} before anything is handed over, so a restart or a second
 * tap never gives one twice; tokens are one-time reward rows ({@code christmas:elf:<edition>:<day>} and so on), never
 * paid in a preview. What each player has is read once and kept ({@link #mine}) until the day or the edition changes.
 *
 * <p>Only an admin's preview is a try-out here ({@link #tryOut}): Santa called in early ({@code santa now}) is a
 * try-out of his own candy canes, and never moves a treat, a reindeer or the Elf's mark to the try-out's edition.
 * Main thread only.
 */
public final class ChristmasFunService {

    /** What a tap on the Elf did. */
    public enum Find { FOUND, ALREADY, NO_ROOM, NOT_NOW, TROUBLE }

    /** What a tap on a reindeer did. */
    public enum Deer {
        /** A new one. */
        NEW,
        /** One they had found before. */
        ALREADY,
        /** The eighth: Rudolph's Red Nose is theirs. */
        ALL,
        /** All eight, but no room for the nose yet (the next tap tries again). */
        NO_ROOM,
        NOT_NOW,
        TROUBLE
    }

    /** A tap on a reindeer: what it did, and the reindeer the player has now. */
    public record DeerTap(Deer what, long mask) {
    }

    /** What a tap on Santa's plate did. */
    public enum Cookie {
        /** Their treat is on the plate. */
        LEFT,
        /** They left one before. */
        ALREADY,
        /** Christmas morning: Santa's thank-you. */
        THANKED,
        /** They have had the thank-you. */
        THANKED_ALREADY,
        /** Christmas morning, and they left nothing. */
        NOTHING_LEFT,
        NO_ROOM,
        NOT_NOW,
        TROUBLE
    }

    /**
     * The little events as the Clubhouse draws them now.
     *
     * @param elf      the Elf is hiding
     * @param reindeer the reindeer are hidden
     * @param plate    Santa's plate
     * @param day      the local epoch day (the Elf's place is worked out from it)
     * @param treats   who left what on the plate (a treat's code), in a fixed order
     */
    public record State(boolean elf, boolean reindeer, Plate plate, long day, Map<UUID, Long> treats) {
        public static final State NONE = new State(false, false, Plate.NONE, 0, Map.of());
    }

    /** What one player has had, under an edition on a day. */
    public record Mine(String edition, long day, boolean elf, long deer, boolean nose, long treat, boolean thanked) {
    }

    /** The plate's treats are read again this often. */
    static final long TREATS_MS = 60_000;

    private final HomeCraftManagement plugin;
    private final ChristmasService xmas;
    private final AchievementDao counters;
    private final Map<UUID, Mine> mine = new HashMap<>();
    private Map<UUID, Long> treats = Map.of();
    private String treatsEdition;
    private long treatsAt;
    /** How many places on the Elf has been moved today by an admin ({@code elf move}), and the day it was. */
    private int elfNudge;
    private long elfNudgeDay = Long.MIN_VALUE;

    public ChristmasFunService(HomeCraftManagement plugin, ChristmasService xmas, AchievementDao counters) {
        this.plugin = plugin;
        this.xmas = xmas;
        this.counters = counters;
    }

    /** 0.68.1: whether {@code p} is drawn HCM's pack models now (the hint's picture of Rudolph's nose). */
    public boolean draws(Player p) {
        return xmas.draws(p);
    }

    public Fun settings() {
        return plugin.config().christmasFun();
    }

    private Christmas christmas() {
        return plugin.config().christmas();
    }

    /** New settings, a new preview: everything is read again. */
    public void forget() {
        mine.clear();
        treatsEdition = null;
    }

    /**
     * Whether what the little events give now is a try-out (marked apart, no tokens): only while an admin previews
     * another day. Never because Santa was called ({@link ChristmasService#testing} is his candy canes' alone).
     */
    public boolean tryOut() {
        return xmas.previewing();
    }

    /** The edition the little events are marked under now ({@link ChristmasFun#edition}). */
    public String edition() {
        return ChristmasFun.edition(tryOut(), xmas.now().toLocalDate());
    }

    // ---- what the Clubhouse draws -------------------------------------------------------------------------------

    /** The little events now. */
    public State state() {
        Christmas c = christmas();
        Fun f = settings();
        if (!c.enabled()) {
            return State.NONE;
        }
        LocalDate d = xmas.now().toLocalDate();
        Plate plate = ChristmasFun.plate(c, f, d);
        return new State(ChristmasFun.elf(c, f, d), ChristmasFun.reindeer(c, f, d), plate, d.toEpochDay(),
                plate == Plate.NONE ? Map.of() : treats(edition()));
    }

    /** Who left what on the plate: everyone with a stocking, read again each minute and when someone leaves one. */
    private Map<UUID, Long> treats(String edition) {
        long ms = plugin.clock().nowMillis();
        if (edition.equals(treatsEdition) && ms - treatsAt < TREATS_MS && ms >= treatsAt) {
            return treats;
        }
        Map<UUID, Long> out = new LinkedHashMap<>();
        Set<UUID> who = new LinkedHashSet<>();
        for (ChristmasRules.Seen s : xmas.view().listed()) {
            who.add(s.id());
        }
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            who.add(p.getUniqueId());
        }
        List<UUID> sorted = new java.util.ArrayList<>(who);
        java.util.Collections.sort(sorted);
        for (UUID id : sorted) {
            try {
                long code = counters.counter(id, ChristmasFun.cookieKey(edition));
                if (code > 0) {
                    out.put(id, code);
                }
            } catch (SQLException e) {
                // not shown: nothing is lost
            }
        }
        treats = java.util.Collections.unmodifiableMap(out);
        treatsEdition = edition;
        treatsAt = ms;
        return treats;
    }

    /** How many places on from the date's own the Elf is today (an admin's {@code elf move}). */
    public int elfNudge() {
        long day = xmas.now().toLocalDate().toEpochDay();
        return elfNudgeDay == day ? elfNudge : 0;
    }

    /** {@code /hcm christmas elf move}: the Elf goes to its next place for the rest of today (until a restart). */
    public void elfMove() {
        long day = xmas.now().toLocalDate().toEpochDay();
        elfNudge = elfNudgeDay == day ? elfNudge + 1 : 1;
        elfNudgeDay = day;
    }

    // ---- what a player has had ------------------------------------------------------------------------------------

    /** What {@code id} has had under the edition now, today; read once and kept. Null when it can't be read. */
    public Mine mine(UUID id) {
        String edition = edition();
        long day = xmas.now().toLocalDate().toEpochDay();
        Mine m = mine.get(id);
        if (m != null && m.edition().equals(edition) && m.day() == day) {
            return m;
        }
        try {
            m = new Mine(edition, day, counters.counter(id, ChristmasFun.elfKey(edition, day)) > 0,
                    counters.counter(id, ChristmasFun.reindeerKey(edition)),
                    counters.counter(id, ChristmasFun.reindeerDoneKey(edition)) > 0,
                    counters.counter(id, ChristmasFun.cookieKey(edition)),
                    counters.counter(id, ChristmasFun.thanksKey(edition)) > 0);
        } catch (SQLException e) {
            return null;
        }
        mine.put(id, m);
        return m;
    }

    /** {@code id} went: read again when they are back. */
    public void gone(UUID id) {
        mine.remove(id);
    }

    // ---- the Elf --------------------------------------------------------------------------------------------------

    /** {@code p} tapped the Elf: the day's treat, once a local day. */
    public Find elfFound(Player p) {
        Christmas c = christmas();
        Fun f = settings();
        LocalDate d = xmas.now().toLocalDate();
        if (!ChristmasFun.elf(c, f, d)) {
            return Find.NOT_NOW;
        }
        String edition = edition();
        long day = d.toEpochDay();
        UUID id = p.getUniqueId();
        String key = ChristmasFun.elfKey(edition, day);
        try {
            if (counters.counter(id, key) > 0) {
                return Find.ALREADY;
            }
            ItemStack cane = ChristmasItems.cane(ChristmasRules.season(d), xmas.draws(p));
            if (!ChristmasService.fits(p.getInventory(), cane)) {
                return Find.NO_ROOM;
            }
            if (counters.addCounter(id, key, 1) != 1) { // marked first: never given twice
                return Find.ALREADY;
            }
            mine.remove(id);
            p.getInventory().addItem(cane);
            if (!tryOut() && f.elfTokens() > 0) {
                xmas.pay(p, f.elfTokens(), ChristmasFun.elfRef(edition, day), "Found the Christmas elf");
            }
            plugin.getLogger().info(p.getName() + " found the Christmas elf (" + edition + ")"
                    + (tryOut() ? " - a try-out, no tokens" : ""));
            return Find.FOUND;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: the elf could not give " + p.getName() + " a treat: "
                    + e.getMessage());
            return Find.TROUBLE;
        }
    }

    // ---- the reindeer ---------------------------------------------------------------------------------------------

    /** {@code p} tapped reindeer {@code n}: found once a Christmas; all eight give Rudolph's Red Nose, once. */
    public DeerTap deerFound(Player p, int n) {
        Christmas c = christmas();
        Fun f = settings();
        LocalDate d = xmas.now().toLocalDate();
        if (!ChristmasFun.reindeer(c, f, d) || n < 0 || n >= ChristmasFun.REINDEER) {
            return new DeerTap(Deer.NOT_NOW, 0);
        }
        String edition = edition();
        UUID id = p.getUniqueId();
        try {
            long mask = counters.counter(id, ChristmasFun.reindeerKey(edition));
            boolean isNew = !ChristmasFun.found(mask, n);
            if (isNew) {
                mask = counters.addCounter(id, ChristmasFun.reindeerKey(edition), 1L << n);
                mine.remove(id);
            }
            if (!ChristmasFun.all(mask)) {
                return new DeerTap(isNew ? Deer.NEW : Deer.ALREADY, mask);
            }
            String done = ChristmasFun.reindeerDoneKey(edition);
            if (counters.counter(id, done) > 0) {
                return new DeerTap(Deer.ALREADY, mask);
            }
            ItemStack nose = ChristmasItems.nose(ChristmasRules.season(d), xmas.draws(p));
            if (!ChristmasService.fits(p.getInventory(), nose)) {
                return new DeerTap(Deer.NO_ROOM, mask);
            }
            if (counters.addCounter(id, done, 1) != 1) {
                return new DeerTap(Deer.ALREADY, mask);
            }
            mine.remove(id);
            p.getInventory().addItem(nose);
            if (!tryOut() && f.reindeerTokens() > 0) {
                xmas.pay(p, f.reindeerTokens(), ChristmasFun.reindeerRef(edition), "Found all eight reindeer");
            }
            plugin.getLogger().info(p.getName() + " found all eight reindeer (" + edition + ")"
                    + (tryOut() ? " - a try-out, no tokens" : ""));
            return new DeerTap(Deer.ALL, mask);
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: could not mark " + p.getName() + "'s reindeer: " + e.getMessage());
            return new DeerTap(Deer.TROUBLE, 0);
        }
    }

    // ---- cookies for Santa --------------------------------------------------------------------------------------

    /** The code of the treat in {@code item} for Santa's plate, or 0. */
    public static int treatCode(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return 0;
        }
        boolean cane = ChristmasItems.isCane(item);
        String food = FoodTag.id(item);
        boolean prize;
        try {
            prize = !cane && food == null && item.hasItemMeta() && TokenPrizes.is(item);
        } catch (RuntimeException e) {
            prize = true; // can't tell: not taken
        }
        return ChristmasFun.treatCode(item.getType().name(), food, cane, prize);
    }

    /**
     * {@code p} tapped Santa's plate. Before Christmas: a treat is left, once; a plain tap leaves a cookie and takes
     * nothing (a visitor's own things wait at home, so nobody can bring one), and a real treat in the hand (the candy
     * cane the Elf or Santa gave this visit) is the one left, and is taken ({@link ChristmasFun#left}). From Christmas
     * morning: the thank-you for whoever left one.
     */
    public Cookie plateTap(Player p) {
        Christmas c = christmas();
        Fun f = settings();
        LocalDate d = xmas.now().toLocalDate();
        Plate plate = ChristmasFun.plate(c, f, d);
        if (plate == Plate.NONE) {
            return Cookie.NOT_NOW;
        }
        String edition = edition();
        UUID id = p.getUniqueId();
        try {
            long left = counters.counter(id, ChristmasFun.cookieKey(edition));
            if (plate == Plate.OUT) {
                if (left > 0) {
                    return Cookie.ALREADY;
                }
                ItemStack hand = p.getInventory().getItemInMainHand();
                ChristmasFun.Left leave = ChristmasFun.left(treatCode(hand));
                if (counters.addCounter(id, ChristmasFun.cookieKey(edition), leave.code()) != leave.code()) {
                    return Cookie.ALREADY;
                }
                if (leave.taken()) {
                    hand.setAmount(hand.getAmount() - 1); // one, off the stack in their hand
                    p.getInventory().setItemInMainHand(hand.getAmount() <= 0 ? null : hand);
                }
                mine.remove(id);
                treatsEdition = null; // drawn at once
                plugin.getLogger().info(p.getName() + " left a treat for Santa (" + edition + ")");
                return Cookie.LEFT;
            }
            if (left <= 0) {
                return Cookie.NOTHING_LEFT;
            }
            String thanks = ChristmasFun.thanksKey(edition);
            if (counters.counter(id, thanks) > 0) {
                return Cookie.THANKED_ALREADY;
            }
            int canes = f.cookieCanes();
            ItemStack cane = canes > 0 ? ChristmasItems.cane(ChristmasRules.season(d), xmas.draws(p)) : null;
            if (cane != null) {
                cane.setAmount(canes);
                if (!ChristmasService.fits(p.getInventory(), cane)) {
                    return Cookie.NO_ROOM;
                }
            }
            if (counters.addCounter(id, thanks, 1) != 1) {
                return Cookie.THANKED_ALREADY;
            }
            mine.remove(id);
            if (cane != null) {
                p.getInventory().addItem(cane);
            }
            if (!tryOut() && f.cookieTokens() > 0) {
                xmas.pay(p, f.cookieTokens(), ChristmasFun.thanksRef(edition), "Santa's thank-you");
            }
            plugin.getLogger().info(p.getName() + " had Santa's thank-you (" + edition + ")"
                    + (tryOut() ? " - a try-out, no tokens" : ""));
            return Cookie.THANKED;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: Santa's plate went wrong for " + p.getName() + ": " + e.getMessage());
            return Cookie.TROUBLE;
        }
    }

    // ---- admin --------------------------------------------------------------------------------------------------

    private Set<String> editions() {
        return new LinkedHashSet<>(List.of(String.valueOf(ChristmasRules.season(xmas.now().toLocalDate())),
                String.valueOf(ChristmasRules.season(xmas.realNow().toLocalDate())), ChristmasRules.TEST));
    }

    /** {@code /hcm christmas reindeer reset <player>}: their reindeer and the nose's mark, this Christmas's and the try-out's. */
    public int resetReindeer(UUID player) throws SQLException {
        int n = 0;
        for (String ed : editions()) {
            n += counters.clearCounter(player, ChristmasFun.reindeerKey(ed)) ? 1 : 0;
            n += counters.clearCounter(player, ChristmasFun.reindeerDoneKey(ed)) ? 1 : 0;
        }
        mine.remove(player);
        return n;
    }

    /**
     * With {@code /hcm christmas reset <player>}: the Elf's days, the reindeer and the thank-you's mark too. The real
     * treat they left for Santa stays ({@link ChristmasFun#resetForgetsTreat}: from Christmas morning it could never be
     * put back); only a try-out's is forgotten.
     */
    public int reset(UUID player) throws SQLException {
        int n = resetReindeer(player);
        for (String ed : editions()) {
            n += counters.clearCounters(player, ChristmasFun.elfPrefix(ed));
            if (ChristmasFun.resetForgetsTreat(ed)) {
                n += counters.clearCounter(player, ChristmasFun.cookieKey(ed)) ? 1 : 0;
            }
            n += counters.clearCounter(player, ChristmasFun.thanksKey(ed)) ? 1 : 0;
        }
        mine.remove(player);
        treatsEdition = null;
        return n;
    }
}
