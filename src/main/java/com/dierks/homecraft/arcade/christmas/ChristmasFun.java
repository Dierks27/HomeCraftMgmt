package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.config.ChristmasConfig.Fun;
import com.dierks.homecraft.food.Dish;
import com.dierks.homecraft.food.FoodCatalog;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

/**
 * The little Christmas events' rules (0.66.0; the owner: "the only thing you really notice is the decorated clubhouse
 * ... for events and such, there's not a lot going on"), pure: when the Elf hides and where, when the reindeer are out,
 * when Santa's plate takes a treat and when it shows crumbs, what counts as a treat, the marks each is kept under, and
 * what the picture hint at the Clubhouse's door shows. Every day here is a local date ({@code clock.time_zone}).
 *
 * <ul>
 *   <li><b>The Elf</b> hides in one place a day, the same for everyone, worked out from the date alone
 *   ({@link #elfIndex}): a restart keeps it, and it is never where it was the day before. Each player finds it once a
 *   day. Nothing leads to it (the owner: a sound that gets nearer "is just too easy"): you look.</li>
 *   <li><b>Rudolph's reindeer hunt</b>: eight reindeer, each found once a Christmas, kept as one number whose bits are
 *   the reindeer ({@link #found}); all eight give Rudolph's Red Nose and the tokens, once.</li>
 *   <li><b>Cookies for Santa</b>: the plate is out from {@code plate_from}, takes one treat a player (a tap leaves a
 *   cookie; a real treat in the hand is the one left: {@link #left}), and from {@code thanks_from} shows crumbs:
 *   whoever left something is thanked, once.</li>
 * </ul>
 * Everything is marked under the Christmas's edition ({@link #edition}), so an admin's preview (the edition
 * {@value ChristmasRules#TEST}) never spends anyone's real find, keepsake or thank-you. Only a preview is a try-out
 * here: Santa called in early ({@code /hcm christmas santa now}) is a try-out of his own candy canes alone, and the
 * Elf, the reindeer and the plate carry on under the year.
 */
public final class ChristmasFun {

    /** How many reindeer are hidden, and the one with the red nose. */
    public static final int REINDEER = 8;
    public static final int RUDOLPH = 0;
    /** Every reindeer found: all {@value #REINDEER} bits. */
    public static final long ALL_FOUND = (1L << REINDEER) - 1;
    /** The reindeer's names (Rudolph first). */
    public static final List<String> NAMES = List.of("Rudolph", "Dasher", "Dancer", "Prancer", "Vixen", "Comet", "Cupid",
            "Blitzen");

    /** A treat's code on the plate: a vanilla cookie, a bucket of milk, one of Santa's own candy canes. */
    public static final int COOKIE = 1;
    public static final int MILK = 2;
    public static final int CANE = 3;
    /** A Kitchen treat's or drink's code starts here (and is worked out from its id: {@link #kitchenCode}). */
    static final int KITCHEN = 1000;

    private ChristmasFun() {
    }

    // ---- when ---------------------------------------------------------------------------------------------------

    /** Whether the Elf hides in the Clubhouse on local day {@code d}. */
    public static boolean elf(Christmas c, Fun f, LocalDate d) {
        return c.enabled() && f.elf() && d != null && ChristmasRules.in(MonthDay.from(d), f.elfFrom(), f.elfTo());
    }

    /** Whether the reindeer are hidden in the Clubhouse on local day {@code d}. */
    public static boolean reindeer(Christmas c, Fun f, LocalDate d) {
        return c.enabled() && f.reindeer() && d != null
                && ChristmasRules.in(MonthDay.from(d), f.reindeerFrom(), f.reindeerTo());
    }

    /** Santa's plate. */
    public enum Plate {
        /** Not there. */
        NONE,
        /** Out, and it takes a treat. */
        OUT,
        /** Christmas morning (and the days after): crumbs, and a thank-you for whoever left something. */
        MORNING
    }

    /**
     * The plate on local day {@code d}: {@link Plate#MORNING} from {@code thanks_from} to {@code thanks_to},
     * {@link Plate#OUT} from {@code plate_from} up to (not on) {@code thanks_from}, else none.
     */
    public static Plate plate(Christmas c, Fun f, LocalDate d) {
        if (!c.enabled() || !f.cookies() || d == null) {
            return Plate.NONE;
        }
        MonthDay md = MonthDay.from(d);
        if (ChristmasRules.in(md, f.thanksFrom(), f.thanksTo())) {
            return Plate.MORNING;
        }
        return ChristmasRules.in(md, f.plateFrom(), f.thanksFrom()) ? Plate.OUT : Plate.NONE;
    }

    /**
     * The edition the little events are marked under on local day {@code d}: {@value ChristmasRules#TEST} only while an
     * admin previews another day ({@code previewing}), else the Christmas's year. Never Santa's own try-out (called in
     * outside his visit): a treat left or a reindeer found then is a real one, and is still there when he has gone.
     */
    public static String edition(boolean previewing, LocalDate d) {
        return ChristmasRules.edition(previewing, d);
    }

    // ---- where the Elf hides ------------------------------------------------------------------------------------

    /**
     * Which of {@code n} places the Elf hides in on local epoch day {@code day}: a walk through them all by a step that
     * shares no factor with {@code n}, so with two places or more it is never where it was the day before, every place
     * has its turn in {@code n} days, and the date alone says where (nothing is stored). {@code -1} with no place.
     */
    public static int elfIndex(long day, int n) {
        if (n <= 0) {
            return -1;
        }
        return (int) Math.floorMod(day * stride(n), (long) n);
    }

    /** The walk's step for {@code n} places: about three eighths of them, and sharing no factor with {@code n}. */
    static int stride(int n) {
        if (n <= 2) {
            return 1;
        }
        int s = Math.max(2, (int) Math.round(n * 0.38));
        while (gcd(s, n) != 1) {
            s++;
        }
        return s % n == 0 ? 1 : s;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    // ---- the reindeer ---------------------------------------------------------------------------------------------

    /** Whether reindeer {@code n} is in the found ones {@code mask}. */
    public static boolean found(long mask, int n) {
        return n >= 0 && n < REINDEER && (mask & (1L << n)) != 0;
    }

    /** How many reindeer {@code mask} has. */
    public static int count(long mask) {
        return Long.bitCount(mask & ALL_FOUND);
    }

    /** Whether {@code mask} has all eight. */
    public static boolean all(long mask) {
        return (mask & ALL_FOUND) == ALL_FOUND;
    }

    /**
     * The picture counter: a red dot for each reindeer found and a grey ring for each still hidden, in the reindeer's
     * order (Rudolph's first), nothing to read.
     */
    public static String dots(long mask) {
        StringBuilder sb = new StringBuilder();
        for (int n = 0; n < REINDEER; n++) {
            sb.append(found(mask, n) ? "&c\u25CF" : "&8\u25CB").append(n + 1 < REINDEER ? " " : "");
        }
        return sb.toString();
    }

    /**
     * What a player who has found {@code mask} has still to do in the hunt: the reindeer left to find, and, with all
     * eight found, one more thing while Rudolph's Red Nose is still owed ({@code nose} false: there was no room for it),
     * so the hint at the door keeps showing the hunt until a tap on any reindeer hands it over.
     */
    public static int reindeerToDo(long mask, boolean nose) {
        return all(mask) ? (nose ? 0 : 1) : REINDEER - count(mask);
    }

    // ---- what Santa likes -------------------------------------------------------------------------------------------

    /**
     * The code of a treat for Santa's plate, or 0 for anything else: one of Santa's own candy canes ({@code cane}), a
     * Kitchen treat or drink or a donut (by its food id {@code foodId}), a vanilla cookie or a bucket of milk (by its
     * material {@code type}, for an item that is no Kitchen food and no prize).
     */
    public static int treatCode(String type, String foodId, boolean cane, boolean prize) {
        if (cane) {
            return CANE;
        }
        if (foodId != null) {
            Dish d = FoodCatalog.get(foodId);
            return d != null && santaLikes(d) ? kitchenCode(foodId) : 0;
        }
        if (prize || type == null) {
            return 0;
        }
        return switch (type) {
            case "COOKIE" -> COOKIE;
            case "MILK_BUCKET" -> MILK;
            default -> 0;
        };
    }

    /**
     * What a tap on the plate leaves.
     *
     * @param code  the treat's code on the plate
     * @param taken whether it came out of the player's hand (one off the stack they hold)
     */
    public record Left(int code, boolean taken) {
    }

    /**
     * What a tap on the plate leaves for a player holding {@code handCode} ({@link #treatCode}; 0 for an empty hand or
     * anything that is no treat): a real treat is the one left, and is taken; with anything else a cookie is left and
     * nothing is taken. A visitor's own things wait at home while they are in the Clubhouse, so a plain tap has to be
     * enough: nobody is asked to bring anything.
     */
    public static Left left(int handCode) {
        return handCode > 0 ? new Left(handCode, true) : new Left(COOKIE, false);
    }

    /**
     * Whether an admin's reset of a player forgets the treat they left under {@code edition}: only a try-out's. The real
     * one stays (from Christmas morning the plate takes no more, so a forgotten treat could never be put back); the
     * thank-you's mark is forgotten either way, so they can be thanked again.
     */
    public static boolean resetForgetsTreat(String edition) {
        return ChristmasRules.TEST.equals(edition);
    }

    /** Whether a Kitchen dish is one for the plate: a treat, a drink, or a donut. */
    static boolean santaLikes(Dish d) {
        return d.edible() && (d.group() == Dish.Group.TREAT || d.style() == Dish.Style.DRINK || d.id().equals("donut"));
    }

    /** A Kitchen food's code: from its id alone, so it stays the same however the catalog grows. */
    static int kitchenCode(String foodId) {
        return KITCHEN + (foodId.hashCode() & 0xFFFFF);
    }

    /** The Kitchen dish a code stands for, or {@code null}. */
    static Dish dishOf(long code) {
        if (code < KITCHEN) {
            return null;
        }
        for (Dish d : FoodCatalog.ALL) {
            if (santaLikes(d) && kitchenCode(d.id()) == code) {
                return d;
            }
        }
        return null;
    }

    /**
     * What a treat looks like on the plate (a material's name): the cookie, the bucket of milk, a candy cane's apple, a
     * Kitchen food's plain item (a bottle for a drink); a cookie for a code nobody knows any more.
     */
    public static String treatLook(long code) {
        if (code == MILK) {
            return "MILK_BUCKET";
        }
        if (code == CANE) {
            return ChristmasItems.CANE_BASE.name();
        }
        Dish d = dishOf(code);
        if (d == null) {
            return "COOKIE";
        }
        return d.style() == Dish.Style.DRINK ? "HONEY_BOTTLE" : d.base().name();
    }

    // ---- the marks (player_counters) ----------------------------------------------------------------------------

    /** A player found the Elf on local epoch day {@code day}. */
    public static String elfKey(String edition, long day) {
        return elfPrefix(edition) + day;
    }

    /** What every day's Elf mark of a Christmas starts with (an admin's reset forgets them all). */
    public static String elfPrefix(String edition) {
        return "xmas_elf_" + edition + "_";
    }

    /** The reindeer a player has found this Christmas: a number whose bits are the reindeer. */
    public static String reindeerKey(String edition) {
        return "xmas_deer_" + edition;
    }

    /** A player has had Rudolph's Red Nose (for all eight) this Christmas. */
    public static String reindeerDoneKey(String edition) {
        return "xmas_deer_done_" + edition;
    }

    /** What a player left on Santa's plate this Christmas (a treat's code). */
    public static String cookieKey(String edition) {
        return "xmas_cookie_" + edition;
    }

    /** A player has had Santa's thank-you this Christmas. */
    public static String thanksKey(String edition) {
        return "xmas_cookie_thanks_" + edition;
    }

    /** The one-time token reward's refs (the database refuses a second row). */
    public static String elfRef(String edition, long day) {
        return "christmas:elf:" + edition + ":" + day;
    }

    public static String reindeerRef(String edition) {
        return "christmas:reindeer:" + edition;
    }

    public static String thanksRef(String edition) {
        return "christmas:cookies:" + edition;
    }

    // ---- the picture hint at the door ---------------------------------------------------------------------------

    /** What the hint shows, most wanted first. */
    public enum Hint {
        /** Your present is waiting under the tree. */
        PRESENT,
        /** Santa is here. */
        SANTA,
        /** Santa's thank-you is waiting at the plate. */
        THANKS,
        /** The plate is out, and you haven't left Santa anything (it is out for two days; the hunts last a month). */
        COOKIES,
        /** The Elf is hiding, and you haven't found it today. */
        ELF,
        /** Reindeer are still hidden (or all are found and the nose is still owed). */
        REINDEER
    }

    /** The most pictures the hint shows at once. */
    public static final int MAX_HINTS = 3;

    /**
     * The pictures for a player coming into the Clubhouse, most wanted first, at most {@value #MAX_HINTS}: none when
     * there is nothing for them to do today.
     *
     * <p>The plate comes before the Elf and the reindeer: with Santa visiting on Christmas Eve it would otherwise be the
     * picture cut, on the last day a treat can be left.
     *
     * @param reindeerLeft how much of the hunt they have still to do ({@link #reindeerToDo}; 0: none, or it is not on)
     */
    public static List<Hint> hints(boolean presentWaiting, boolean santa, boolean thanksWaiting, boolean elfToFind,
                                   int reindeerLeft, boolean plateWaiting) {
        List<Hint> out = new ArrayList<>();
        if (presentWaiting) {
            out.add(Hint.PRESENT);
        }
        if (santa) {
            out.add(Hint.SANTA);
        }
        if (thanksWaiting) {
            out.add(Hint.THANKS);
        }
        if (plateWaiting) {
            out.add(Hint.COOKIES);
        }
        if (elfToFind) {
            out.add(Hint.ELF);
        }
        if (reindeerLeft > 0) {
            out.add(Hint.REINDEER);
        }
        return out.size() > MAX_HINTS ? List.copyOf(out.subList(0, MAX_HINTS)) : out;
    }
}
