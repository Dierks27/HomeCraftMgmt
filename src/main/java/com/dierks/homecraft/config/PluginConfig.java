package com.dierks.homecraft.config;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.courier.BuildingTemplate;
import com.dierks.homecraft.market.MarketItem;
import com.dierks.homecraft.mini.Loot;
import com.dierks.homecraft.mini.MiniDef;
import com.dierks.homecraft.mini.MiniType;
import com.dierks.homecraft.mini.Rarity;
import com.dierks.homecraft.mini.RarityStyle;
import com.dierks.homecraft.mini.StandData;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Typed view over {@code config.yml}. Phase 1 fully wires the {@code crafting}
 * section (Workbench + PC definitions and their reloadable, empty-by-default
 * recipes). The {@code market}/{@code shipping}/{@code minis} sections are left
 * as raw config for later phases.
 *
 * <p>{@link #load()} is safe to call repeatedly — it re-reads the current
 * {@link FileConfiguration}, so {@code /hcm reload} just re-invokes it.
 */
public final class PluginConfig {

    /** SHAPED = 3x3 grid via shape+symbols; SHAPELESS = unordered ingredient list. */
    public enum RecipeType {SHAPED, SHAPELESS}

    /** One shapeless ingredient: a material and how many are required. */
    public record Ingredient(Material material, int amount) {
    }

    /** A vanilla-style shaped recipe (used for the bootstrap Workbench recipe). */
    public record Shaped(List<String> shape, Map<Character, RecipeChoice> ingredients) {
        public boolean isEmpty() {
            return shape == null || shape.isEmpty();
        }
    }

    /**
     * One data-driven block recipe from the {@code recipes:} section: SHAPED, up to
     * 3x3, symbols mapped to a {@link RecipeChoice} (a Material, or any item of a
     * {@code #tag}). {@code key} is the config key ({@code pc}, {@code printer},
     * {@code mailbox.blue}, …) and doubles as the recipe's namespaced-key stem.
     */
    public record BlockRecipe(String key, List<String> shape, Map<Character, RecipeChoice> ingredients) {
        public boolean isEmpty() {
            return shape == null || shape.isEmpty();
        }
    }

    /**
     * The filament recipe template ({@code recipes.filament}): one SHAPED recipe per
     * DyeColor, where the {@code <dye>} ingredient becomes that colour's dye and the
     * result is {@code output} filament of that colour.
     */
    public record FilamentRecipe(boolean enabled, List<String> shape, Map<Character, String> ingredients, int output) {
        public boolean isEmpty() {
            return !enabled || shape == null || shape.isEmpty();
        }
    }

    /** The PC's craft-grid recipe: shaped or shapeless, empty until an admin fills it. */
    public record PcRecipe(RecipeType type,
                           List<String> shape,
                           Map<Character, RecipeChoice> ingredients,
                           List<Ingredient> shapeless) {
        public boolean isEmpty() {
            return type == RecipeType.SHAPED
                    ? (shape == null || shape.isEmpty())
                    : (shapeless == null || shapeless.isEmpty());
        }
    }

    public record Workbench(Material baseBlock, String displayName, List<String> lore, Shaped recipe) {
    }

    public record Pc(Material baseBlock, String displayName, List<String> lore, String headTexture, PcRecipe recipe) {
    }

    /**
     * The Mini Printer (Phase 9): its placed-block appearance, the per-print money
     * {@code fee}, and the Shiny finish material ({@code shinyAmount} of
     * {@code shinyDye} filament) + optional {@code shinyFee}.
     */
    public record Printer(Material baseBlock, String displayName, List<String> lore,
                          double fee, org.bukkit.DyeColor shinyDye, int shinyAmount, double shinyFee,
                          double publicFee) {
    }

    /** A daily trade allowance (0 = unlimited on that axis). */
    public record RankLimit(String permission, double maxMoneyPerDay, long maxUnitsPerDay) {
    }

    /** Anti-whale daily sell limits, with an optional per-permission override table. */
    public record SellLimits(boolean enabled, double maxMoneyPerDay, long maxUnitsPerDay,
                             String bypassPermission, List<RankLimit> ranks) {
    }

    /** Anti-drain daily buy limits — the sell-side mirror, same shape and semantics. */
    public record BuyLimits(boolean enabled, double maxMoneyPerDay, long maxUnitsPerDay,
                            String bypassPermission, List<RankLimit> ranks) {
    }

    /**
     * The finite-stock market tuning + catalog (Phase 2.5). {@code priceHistoryKeepDays} is
     * {@code market.price_history.keep_days}: snapshots older than that many days are pruned
     * (0 = keep everything); the website's 30-day chart needs 30.
     */
    public record Market(double elasticity, double inertia, double spread,
                         List<MarketItem> catalog, SellLimits sellLimits, BuyLimits buyLimits,
                         int priceHistoryIntervalMinutes, int priceHistoryKeepDays) {
    }

    /** How shipping is priced. */
    public enum ShippingMode {PERCENTAGE, FLAT}

    /**
     * One shipping tier. The real-time delivery delay is {@code realHours} +
     * {@code realMinutes} combined (either may be zero — {@code real_minutes}
     * alone lets a tier deliver in under an hour). {@code primeFlat} forces a
     * flat fee regardless of order size (Prime-style).
     */
    public record ShippingTier(String id, String label, double realHours, double realMinutes,
                               double percent, double flat, boolean primeFlat) {

        /** Combined real-time delivery delay in milliseconds (hours + minutes). */
        public long deliveryMillis() {
            return (long) (realHours * 3_600_000L + realMinutes * 60_000L);
        }
    }

    /** Crate shipping config (Phase 3/6). Tiers ordered fastest → slowest. */
    public record Shipping(ShippingMode mode, List<ShippingTier> tiers) {
    }

    /**
     * The Market Web Dashboard's embedded-server settings (Phase 6, §3.7), plus the gate on the
     * website feeds (0.32): {@code feedToken} is the shared secret {@code /api/*} asks for as
     * {@code Authorization: Bearer <token>} (blank = open), and {@code lanSkipsToken} (off unless an
     * admin turns it on) lets requests straight from this PC or the LAN through without it.
     *
     * <p>{@link #toString()} is written out by hand to mask the token: a record's generated one
     * would print it into any log line the record ever reached.
     */
    public record WebDashboard(boolean enabled, String bind, int port, int refreshSeconds, String title,
                               String feedToken, boolean lanSkipsToken) {

        @Override
        public String toString() {
            return "WebDashboard[enabled=" + enabled + ", bind=" + bind + ", port=" + port
                    + ", refreshSeconds=" + refreshSeconds + ", title=" + title
                    + ", feedToken=" + (feedToken == null || feedToken.isBlank() ? "<blank>" : "<set>")
                    + ", lanSkipsToken=" + lanSkipsToken + "]";
        }
    }

    /** In-game economy displays refresh cadence (Phase 7, §3.8). */
    public record Displays(int refreshSeconds, HologramOpts hologram, TvOpts tv) {
    }

    /** TV price-panel options (§3.8): the wall-mounted {@code TextDisplay} panel size. */
    public record TvOpts(float scale) {
    }

    /**
     * Hologram appearance (Phase 8 Part A): pair the text ticker with a floating
     * {@code ItemDisplay}. {@code itemOverride} null = use the commodity's own item.
     */
    public record HologramOpts(boolean itemDisplay, boolean above, boolean spin, Material itemOverride,
                               float itemScale, float textScale) {
    }

    // ---- Arcade (Phase 8, §3.9) — all in-game currency, never real money -------

    /**
     * What a crate may pay out. Tokens never become money: {@code money} and sellable
     * {@code item} rewards are rejected at config load (§11, two-currency rule).
     */
    public enum RewardType {CARD, MINI, PACK, FILAMENT, TOKENS, PRIZE, TRAIL}

    /**
     * One weighted reward in a crate's loot table. CARD and MINI name a fixed
     * {@code miniId} <em>or</em> a {@code tag} pool (every Mini carrying that tag,
     * weighted by rarity; {@code "*"} = every Mini) — both issue that Mini's <b>Card</b>.
     * PACK gives a sealed pack ({@code packId}); FILAMENT gives {@code amount} filament of
     * {@code color} (null = random); TOKENS grants {@code amount} tokens. PRIZE grants one of
     * {@code prizeIds} (picked at random among those that can be given) as if bought — free,
     * and ignoring its limit. TRAIL grants a random trail (or one of {@code prizeIds}) for
     * {@code days}.
     */
    public record CrateReward(RewardType type, String miniId, String tag, String packId, int amount,
                              org.bukkit.DyeColor color, double weight, List<String> prizeIds, int days) {
        public CrateReward(RewardType type, String miniId, String tag, String packId, int amount,
                           org.bukkit.DyeColor color, double weight) {
            this(type, miniId, tag, packId, amount, color, weight, List.of(), 0);
        }

        public boolean usesTag() {
            return tag != null && !tag.isBlank();
        }
    }

    // ---- Mini presentation: world effects + announcements ------------------------

    /**
     * World effects for placed Minis of one rarity (Display Case trophies, armor-stand
     * Minis, wild spawns). Any field may be off; {@code particle}/{@code placeSound}/
     * {@code placeParticle} are registry names (null = none).
     */
    public record MiniEffect(String particle, int particleCount, int particleInterval, double particleOffset,
                             boolean hologram, String hologramColor,
                             boolean light, int lightLevel,
                             boolean rotate, double degreesPerSecond,
                             boolean fullBright, String placeSound, String placeParticle) {

        public static final MiniEffect NONE = new MiniEffect(null, 0, 0, 0, false, "white", false, 0,
                false, 0, false, null, null);
    }

    /**
     * All rarity effects + the shared knobs (radius, cadence, Mint chime, Shiny ring, wild
     * hologram text and how close you must be to read it).
     *
     * <p>{@code wildHologramRange} is deliberately much tighter than {@code radius}: a wild
     * Mini's label is a confirmation of what you have found, not a pointer to where it is.
     */
    public record MiniEffects(Map<Rarity, MiniEffect> byRarity, double radius, int tickInterval,
                              String mintSound, String shinyParticle, String wildHologramText,
                              double wildHologramRange,
                              double caseItemScale, double caseItemHeight) {
        public MiniEffect of(Rarity rarity) {
            return byRarity.getOrDefault(rarity, MiniEffect.NONE);
        }
    }

    /** Server-wide Mini announcements (found broadcasts, natural-spawn hints) and their gates. */
    public record Announce(boolean enabled, boolean found, boolean spawnHint, boolean slippedAway,
                           Rarity minRarity, String hintRadiusText, String sound,
                           Map<Rarity, Boolean> perRarity) {
        /** Whether a broadcast about this rarity is allowed at all. */
        public boolean allows(Rarity rarity) {
            return enabled && rarity.ordinal() >= minRarity.ordinal() && perRarity.getOrDefault(rarity, true);
        }
    }

    /**
     * A token-priced loot crate with a weighted reward table (cap-aware Card prizes). The old
     * paid-odds tier — a dollar fee for a guaranteed rarity — is gone: it duplicated the pity
     * exchange, and no Arcade path takes or pays dollars any more.
     */
    public record Crate(String id, String display, int costTokens, List<CrateReward> rewards) {
    }

    /**
     * One weighted result on the Scratch Ticket: {@code tokens} back, or the {@code jackpot}.
     */
    public record LottoPayout(int tokens, boolean jackpot, double weight) {
    }

    /**
     * The Scratch Ticket's progressive pot: starts at {@code seed}, grows {@code perTicket} with
     * every ticket sold, never past {@code cap}, and goes back to {@code seed} when won.
     */
    public record Jackpot(int seed, int perTicket, int cap) {
    }

    /** The token Scratch Ticket (it cost and paid dollars until this rework). */
    public record Lotto(int ticketTokens, List<LottoPayout> payouts, Jackpot jackpot) {
    }

    /** What an achievement measures. */
    public enum AchievementType {
        /** A first-time moment, fired by the code where it happens (first PC, first print…). */
        EVENT,
        /** A lifetime vanilla statistic, or one of the pulled quest measures. */
        STAT,
        /** A plugin counter: wild finds, quests finished, deliveries, crates, jackpots, biomes. */
        COUNTER,
        /** Distinct Minis currently owned. */
        COLLECTION,
        /** Print a Mini of a grade. */
        GRADE,
        /** Own a Mini with a finish (Shiny). */
        FINISH,
        /** A login streak of N days. */
        STREAK,
        /** A money balance of at least N. */
        BALANCE
    }

    /**
     * A one-time achievement: a token payout the first time a player reaches it.
     *
     * @param key    what it measures, by type: a counter name (COUNTER), a statistic or pulled
     *               quest type (STAT), a grade (GRADE) or a finish (FINISH); unused otherwise
     * @param target how much of it (a count, days, or money); 1 for a first-time event
     */
    public record AchievementDef(String id, String group, AchievementType type, String key, double target,
                                 boolean enabled, int reward, String display) {
        /** The old map-shaped achievement (id, enabled, reward, display, threshold). */
        public double threshold() {
            return target;
        }
    }

    // ---- Daily/weekly quests (Phase 11, §3.9) — repeatable token objectives ----

    /** How often a quest resets (its progress window). */
    public enum QuestPeriod {DAILY, WEEKLY}

    /** The trackable objective a quest counts toward. Each maps to one earn hook. */
    /**
     * The trackable objective a quest counts toward.
     *
     * <p>Two kinds, and the difference is where the number comes from. The first five are
     * <b>pushed</b>: a gameplay hook already in the code calls {@code QuestService.record}
     * when the thing happens. The rest are <b>pulled</b> from vanilla statistics, snapshotted
     * at the start of a period and diffed since — see {@code QuestStats}. Pulling is what
     * lets a verb like "walk somewhere" be a quest without a listener on every move.
     */
    public enum QuestType {
        // Pushed by gameplay hooks.
        SELL_MARKET, OPEN_CRATE, PRINT_MINI, OPEN_PACK, SCRATCH, FIND_WILD_MINI,
        PLANT_CROPS, HARVEST_CROPS, COOK_FOOD, SMELT_ORE, MINE_BLOCKS, VISIT_BIOMES, COMPLETE_DELIVERY,
        // Pulled from vanilla statistics.
        CATCH_FISH, KILL_HOSTILES, BREED_ANIMALS, TRADE_VILLAGER, TRAVEL_ON_FOOT,
        // Pushed by the skill games (EXTRAS E4), through GameProgress. Games of chance never push one.
        /** A finished run of any arcade cabinet, practice included (not a run closed early or a quit friend game). */
        FINISH_CABINET,
        /** A counted time-trial run or a finished round of golf, hand-built or Fresh. */
        FINISH_COURSE,
        /** Fresh Courses stars added to the week's Star Chart. */
        EARN_STARS;

        /**
         * Whether a skill game pushes it. These count where the games pay tokens (an economy world,
         * a Games world or a play world, never in creative), because courses are played in the Games
         * world, which is not an economy world; the reward itself waits until the player is somewhere
         * tokens can be paid. Every other type counts only where the economy runs.
         */
        public boolean game() {
            return this == FINISH_CABINET || this == FINISH_COURSE || this == EARN_STARS;
        }
    }

    /**
     * A single quest: reach {@code target} of {@code type} within the {@code period}
     * to earn {@code reward} tokens (once per period). All in-game currency.
     */
    public record Quest(String id, QuestPeriod period, QuestType type, long target, int reward, String display) {
    }

    /**
     * The whole quest config: on/off, the day a week rolls over on, and the daily + weekly
     * objective lists.
     *
     * <p>{@code weekStartsOn} exists because the obvious implementation is wrong in a way
     * nobody notices until they look: keying a week as {@code epochDay / 7} rolls over on a
     * <b>Thursday</b>, since epoch day 0 was 1 January 1970 and that was a Thursday.
     */
    public record Quests(boolean enabled, java.time.DayOfWeek weekStartsOn, List<Quest> all,
                         int dailyDraw, int weeklyDraw) {
        /** The whole pool for a period (what a draw is taken from). */
        public List<Quest> byPeriod(QuestPeriod p) {
            List<Quest> out = new ArrayList<>();
            for (Quest q : all) {
                if (q.period() == p) {
                    out.add(q);
                }
            }
            return out;
        }

        /** How many quests each player draws from a period's pool. */
        public int draw(QuestPeriod p) {
            return p == QuestPeriod.WEEKLY ? weeklyDraw : dailyDraw;
        }

        /** One quest by id in a period's pool, or null. */
        public Quest byId(QuestPeriod p, String id) {
            for (Quest q : all) {
                if (q.period() == p && q.id().equalsIgnoreCase(id)) {
                    return q;
                }
            }
            return null;
        }
    }

    /**
     * The Prize Counter's tabs, in the order they appear. LOOKS holds the worn looks (hats, caps, golf balls);
     * KEEPERS holds only the plugin's own Keepers ({@code arcade.Keepers}): a config row may not use it. COSMETICS is
     * labelled "Fireworks &amp; Trails" from 0.38.3 (the label only: its name, the {@code tab:} key and the website
     * feed's category stay COSMETICS).
     */
    public enum PrizeTab {
        BOOSTS("Boosts"), HUNT("Hunt Gear"), COSMETICS("Fireworks & Trails"), LOOKS("Looks"), PERKS("Perks"),
        TROPHIES("Trophies"), MINIS("Minis"), KEEPERS("Keepers");

        private final String label;

        PrizeTab(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** What a Prize Counter row hands over. Never money, never a market good (§11 #9). */
    public enum PrizeType {
        BOOST, RADAR, LURE, FIREWORK, TRAIL, HAT, COMMAND, TROPHY,
        FILAMENT, BLOCK, PACK, PITY, TRADE_IN, QUEST_REROLL,
        /** One more Essentials home on top of the player's own, as many times as its limit allows. */
        HOME_SLOT,
        /** A golf ball colour, kept for good: an unlock, not an item ({@link PrizeExtra#ballLook}). */
        BALL,
        /** Party Time: harmless fireworks around everyone playing, for {@link PrizeExtra#seconds}. */
        PARTY,
        /** The Firework Remote (0.38.2): links Firework Launchers for the player's shows; kept, never used up. */
        REMOTE
    }

    /** How often a limit resets: per local day, per local week, per local calendar month, or never. */
    public enum LimitPer {DAY, WEEK, MONTH, LIFETIME}

    /** "At most {@code count} per {@code per}". */
    public record PrizeLimit(LimitPer per, int count) {
    }

    /**
     * A collector's season (local dates, inclusive), look and season name. {@code look} is null for a trail.
     * {@code season} names the holiday on its lines ("Christmas 2026 collector"); a blank one is worked out
     * from the start month ({@link #seasonOf}). {@code earned} (0.38.6) marks one that is never sold or given as a
     * present: an event hands it over (the Harvest Basket's Pilgrim Hat), and an admin can still give it back.
     */
    public record Collector(int year, java.time.LocalDate from, java.time.LocalDate to, boolean giftable,
                            CapLook look, String season, boolean earned) {
        public Collector {
            if (season == null || season.isBlank()) {
                season = seasonOf(from);
            }
        }

        /** A collector that is sold in its season (not {@link #earned}). */
        public Collector(int year, java.time.LocalDate from, java.time.LocalDate to, boolean giftable,
                         CapLook look, String season) {
            this(year, from, to, giftable, look, season, false);
        }

        /** A collector sold in its season, whose season name comes from its start month ({@link #seasonOf}). */
        public Collector(int year, java.time.LocalDate from, java.time.LocalDate to, boolean giftable,
                         CapLook look) {
            this(year, from, to, giftable, look, seasonOf(from), false);
        }

        public boolean inSeason(java.time.LocalDate today) {
            return today != null && !today.isBefore(from) && !today.isAfter(to);
        }

        /**
         * The season of a collector that goes on sale on {@code from}: October is Halloween, December
         * Christmas, April and May Spring, July and August Summer. Any other month (or none) is a plain
         * "Holiday".
         */
        public static String seasonOf(java.time.LocalDate from) {
            if (from == null) {
                return "Holiday";
            }
            return switch (from.getMonth()) {
                case OCTOBER -> "Halloween";
                case DECEMBER -> "Christmas";
                case APRIL, MAY -> "Spring";
                case JULY, AUGUST -> "Summer";
                default -> "Holiday";
            };
        }
    }

    /** A collector cap: a dyed leather helmet with an optional vanilla trim (keys such as "wild", "emerald"; null = none). */
    public record CapLook(int rgb, String trimPattern, String trimMaterial) {
    }

    /** When a COMMAND row may be bought ({@code only_if}): any time, only at night, only while it rains. */
    public enum OnlyIf {ANY, NIGHT, RAIN}

    /**
     * A worn Keeper's look (SHOP-V2-SPEC §5.2), built from data components: {@code base} (LEATHER_HELMET or
     * IRON_HELMET), the dye ({@code rgb}, -1 = none), the trim keys (null = none), the Java-only equipment asset
     * and item model (null = none, e.g. "minecraft:gold" and "minecraft:golden_helmet"), and the glint.
     */
    public record KeeperLook(Material base, int rgb, String trimPattern, String trimMaterial, String javaAsset,
                             String javaModel, boolean glint) {
    }

    /**
     * What makes a row a Keeper ({@code arcade.Keepers}, SHOP-V2-SPEC §5.1): its worn look (null for a trail),
     * whether it is a companion that is never a tile (the Legend Crown's Royal Trail), the trail that comes with
     * it ({@code withTrail}, a Keeper id, or null) and its mark (a particle puffed above a worn Keeper hat, or
     * null).
     */
    public record Keeper(KeeperLook look, boolean companion, String withTrail, org.bukkit.Particle mark) {
    }

    /**
     * The owner's three Keeper switches (SHOP-V2-SPEC §5.1, §5.2, §7.7), read at enable: {@code arcade.keepers.on_sale}
     * (false = the Keepers nobody owns yet are not sold; owned ones keep working), {@code arcade.keepers.looks.<id>}
     * (each Keeper's shipped form, {@code default} or {@code fallback}, keyed by its lower-case id) and
     * {@code arcade.keepers.marks} (the worn Keepers' small sparkle, on or off).
     */
    public record KeeperSwitches(boolean onSale, Map<String, String> looks, boolean marks) {
        /** Every Keeper on sale in its default form, with its mark: what the bundled file ships. */
        public static final KeeperSwitches DEFAULTS = new KeeperSwitches(true, Map.of(), true);

        public KeeperSwitches {
            looks = looks == null ? Map.of() : Map.copyOf(looks);
        }
    }

    /**
     * The 0.38 fields of a row (SHOP-V2-SPEC §8 C0), zero or null where they do not apply:
     * <ul>
     *   <li>HAT: {@code hatMaterial} (CREEPER_HEAD, DRAGON_HEAD or LEATHER_HELMET: a cap dyed with the row's
     *       {@code color}; null = a textured head), {@code renewTokens} (a lower buy-again price; 0 = the same
     *       price)</li>
     *   <li>BALL: {@code ballLook} (the block the ball is drawn as)</li>
     *   <li>COMMAND: {@code onlyIf}</li>
     *   <li>PARTY: {@code seconds} (5-30); FIREWORK: {@code seconds}, its show's length (3-30, 3 when the row doesn't
     *       say; 0.38.1)</li>
     *   <li>FIREWORK: {@code launchers} (0.38.1, 1-10 from 0.38.2; 0 = a show around the player): a Mega Firework
     *       Show from Firework Launchers instead (the ones its user linked with a Firework Remote, else the nearest),
     *       whose {@code seconds} are 45-90 (60 when the row doesn't say)</li>
     *   <li>a Keeper ({@code arcade.Keepers} only, never a config row): {@code keeper}</li>
     * </ul>
     */
    public record PrizeExtra(Material hatMaterial, int renewTokens, Material ballLook, OnlyIf onlyIf, int seconds,
                             Keeper keeper, int launchers) {
        /** A row with none of them: every row before 0.38, and every type that has none. */
        public static final PrizeExtra NONE = new PrizeExtra(null, 0, null, OnlyIf.ANY, 0, null);

        public PrizeExtra {
            if (onlyIf == null) {
                onlyIf = OnlyIf.ANY;
            }
        }

        /** A row as 0.38.0 read it: no {@code launchers} (every row but a Mega Firework Show's). */
        public PrizeExtra(Material hatMaterial, int renewTokens, Material ballLook, OnlyIf onlyIf, int seconds,
                          Keeper keeper) {
            this(hatMaterial, renewTokens, ballLook, onlyIf, seconds, keeper, 0);
        }
    }

    /**
     * A GUI icon: a head texture, and the plain material every Bedrock player sees instead (and
     * every Java player too, while the texture is blank).
     */
    /**
     * The crate spin: {@code spinTicks} long in all, {@code frames} strip steps on Java and
     * {@code bedrockFrames} on Bedrock, where rapid inventory updates stutter.
     */
    public record Reveal(int spinTicks, int frames, int bedrockFrames) {
    }

    public record Icon(String texture, Material material) {
        public boolean hasTexture() {
            return texture != null && !texture.isBlank();
        }
    }

    /**
     * One Prize Counter row: a <b>known-outcome</b> token purchase. A crate is a pull and a
     * prize is a price — you see exactly what you get before you spend, which is what gives
     * tokens a floor value instead of only an expected one.
     *
     * <p>Type-specific fields are zero/null where they do not apply:
     * <ul>
     *   <li>BOOST: {@code effect} (a potion effect key), {@code amplifier}, {@code minutes}</li>
     *   <li>TRAIL: {@code particle}, {@code days}</li>
     *   <li>HAT / TROPHY: {@code texture} (a HAT with none is hidden)</li>
     *   <li>COMMAND: {@code commands} (console, {@code %player%} / {@code %uuid%}),
     *       {@code requiresPlugins}, {@code ownedIfPermission}, {@code requiresPrize}</li>
     *   <li>FILAMENT: {@code amount}, {@code color} (null = the buyer picks)</li>
     *   <li>BLOCK: {@code blockKey} (0.38.1: {@code FIREWORK_LAUNCHER} too); PACK: {@code packId}</li>
     * </ul>
     *
     * <p>{@code collector} is set only on the plugin's own collectors ({@code arcade.Collectors}),
     * and null for every config row. {@code extra} holds the 0.38 fields ({@link PrizeExtra}); it is never
     * null, and the 25-argument constructor, every row's before 0.38, gives {@link PrizeExtra#NONE}.
     */
    public record Prize(String id, PrizeTab tab, String display, List<String> description, int costTokens,
                        Icon icon, PrizeType type, boolean enabled, PrizeLimit limit,
                        int amount, org.bukkit.DyeColor color, String blockKey, String packId,
                        String effect, int amplifier, int minutes, String particle, int days, String texture,
                        List<String> commands, List<String> requiresPlugins, String ownedIfPermission,
                        String requiresPrize, List<Integer> costs, Collector collector, PrizeExtra extra) {
        public Prize {
            if (extra == null) {
                extra = PrizeExtra.NONE;
            }
        }

        /** A row as every row was before 0.38: no {@link PrizeExtra}. */
        public Prize(String id, PrizeTab tab, String display, List<String> description, int costTokens,
                     Icon icon, PrizeType type, boolean enabled, PrizeLimit limit,
                     int amount, org.bukkit.DyeColor color, String blockKey, String packId,
                     String effect, int amplifier, int minutes, String particle, int days, String texture,
                     List<String> commands, List<String> requiresPlugins, String ownedIfPermission,
                     String requiresPrize, List<Integer> costs, Collector collector) {
            this(id, tab, display, description, costTokens, icon, type, enabled, limit, amount, color, blockKey,
                    packId, effect, amplifier, minutes, particle, days, texture, commands, requiresPlugins,
                    ownedIfPermission, requiresPrize, costs, collector, PrizeExtra.NONE);
        }

        /** True for one of the plugin's own Keepers ({@code arcade.Keepers}). */
        public boolean keeper() {
            return extra.keeper() != null;
        }

        /**
         * True for a rental (SHOP-V2-SPEC §3.1): a TRAIL or HAT row that is neither a collector nor a Keeper. It
         * lasts {@code days} and can be bought again from 7 days before it ends.
         */
        public boolean rental() {
            return (type == PrizeType.TRAIL || type == PrizeType.HAT) && collector == null && !keeper();
        }

        /**
         * What buying it again costs while its window is open (SHOP-V2-SPEC §3.4): a HAT row's {@code renew_tokens}
         * when it sets one, else the full price. A trail never reads it (a crate's free day opens a window too).
         */
        public int renewPrice() {
            return type == PrizeType.HAT && extra.renewTokens() > 0 ? extra.renewTokens() : costTokens;
        }

        /** True if the buyer picks the filament colour at purchase time. */
        public boolean choosesColor() {
            return type == PrizeType.FILAMENT && color == null;
        }

        /**
         * The price of the buyer's next one: {@code costs[bought]} when the row lists a price per
         * purchase (the last price repeats), else {@code cost_tokens}.
         */
        public int priceAfter(int bought) {
            if (costs == null || costs.isEmpty()) {
                return costTokens;
            }
            return costs.get(Math.min(Math.max(0, bought), costs.size() - 1));
        }
    }

    /** The whole Arcade config: token sources, crates, prizes, pity exchange, lotto, blocks. */
    public record Arcade(boolean enabled, boolean streakEnabled, List<Integer> streakRewards,
                         boolean playtimeEnabled, int playtimeMinutesPerToken,
                         Map<String, Crate> crates, List<Prize> prizes,
                         int pityTokens, Rarity pityRarity, int pityPerWeek, Lotto lotto,
                         Map<Rarity, Integer> tradeIn,
                         BlockDef block, Map<String, BlockDef> machines,
                         boolean collectorsOnSale, boolean collectorsGifting, KeeperSwitches keepers) {

        public Arcade {
            if (keepers == null) {
                keepers = KeeperSwitches.DEFAULTS;
            }
        }

        /** An Arcade as before the Keepers' switches (0.38's S4): every Keeper on sale, its default form, marks on. */
        public Arcade(boolean enabled, boolean streakEnabled, List<Integer> streakRewards,
                      boolean playtimeEnabled, int playtimeMinutesPerToken,
                      Map<String, Crate> crates, List<Prize> prizes,
                      int pityTokens, Rarity pityRarity, int pityPerWeek, Lotto lotto,
                      Map<Rarity, Integer> tradeIn,
                      BlockDef block, Map<String, BlockDef> machines,
                      boolean collectorsOnSale, boolean collectorsGifting) {
            this(enabled, streakEnabled, streakRewards, playtimeEnabled, playtimeMinutesPerToken, crates, prizes,
                    pityTokens, pityRarity, pityPerWeek, lotto, tradeIn, block, machines, collectorsOnSale,
                    collectorsGifting, KeeperSwitches.DEFAULTS);
        }

        /** Every prize on one tab, in config order. */
        public List<Prize> prizes(PrizeTab tab) {
            List<Prize> out = new ArrayList<>();
            for (Prize p : prizes) {
                if (p.tab() == tab) {
                    out.add(p);
                }
            }
            return out;
        }

        /** Tokens a Card of this rarity trades in for (0 = not accepted). */
        public int tradeInValue(Rarity rarity) {
            return tradeIn.getOrDefault(rarity, 0);
        }

        /** One prize by id, or null. */
        public Prize prize(String id) {
            if (id == null) {
                return null;
            }
            for (Prize p : prizes) {
                if (p.id().equalsIgnoreCase(id)) {
                    return p;
                }
            }
            return null;
        }

        /** Tokens awarded on a given consecutive-day streak (last entry repeats). */
        public int streakReward(int streakDay) {
            if (streakRewards.isEmpty()) {
                return 0;
            }
            int idx = Math.min(Math.max(1, streakDay), streakRewards.size()) - 1;
            return streakRewards.get(idx);
        }
    }

    /** One distance bracket: the range a job is drawn from and how many a player gets per day. */
    public record CourierBand(int min, int max, int perDay) {
    }

    /**
     * The Courier's destination (Phase 2): the building at the far end of a delivery.
     *
     * @param placeAtBlocks how close the player must get before the site goes up. Kept well
     *                      beyond a normal view distance so the building streams in with the
     *                      terrain instead of appearing in front of the player
     * @param maxSlope      the y-spread the footprint may have before the waypoint is rerolled
     * @param regionPadding blocks of margin around the building in the snapshotted region
     * @param lingerSeconds how long the building stays after a successful hand-over
     */
    public record CourierBuilding(boolean enabled, boolean debug, int placeAtBlocks, int maxSlope,
                                  int regionPadding, int foundationDepth, int lingerSeconds,
                                  String recipientName, java.util.Set<Material> avoidBlocks,
                                  int waypointScanRadius, int terrainCheckRadius,
                                  int groundScanDepth, int maxLiquidPercent,
                                  int restoreDistance, int maxLingerSeconds,
                                  boolean clearTrees, int maxClearBlocks, int maxRegionSide,
                                  boolean rejectBuiltBlocks,
                                  List<BuildingTemplate> buildings) {
    }

    /**
     * The Courier module (Phase 1): paid delivery runs.
     *
     * <p>The payout shape is {@code (base + perBlock * distance) * travelMultiplier}, with the
     * distance clamped and locked at acceptance. The numbers are set against the house market's
     * stock faucet rather than against a percentage: per §3.1 material enters the market only
     * when players mine and sell it in, so if deliveries paid as well as mining, mining stops
     * and the market starves. A full day of runs is deliberately the worse deal per minute.
     *
     * @param travel          per-{@link com.dierks.homecraft.courier.TravelLedger.TravelGroup} weights
     * @param teleportFloor   fraction of the locked distance that must actually be travelled
     * @param teleportPayout  what the travel fee pays when it is not
     */
    public record Courier(boolean enabled, double base, double perBlock,
                          int minDistance, int maxDistance,
                          Map<com.dierks.homecraft.courier.TravelLedger.TravelGroup, Double> travel,
                          double teleportFloor, double teleportPayout,
                          Map<com.dierks.homecraft.courier.CourierJob.Band, CourierBand> bands,
                          int expireMinutes, int turnInRadius, int maxRerolls,
                          boolean packageEnabled, String packageName, boolean packageKeepOnDeath,
                          double packageLossMultiplier,
                          CourierBuilding building) {

        public CourierBand band(com.dierks.homecraft.courier.CourierJob.Band b) {
            return bands.get(b);
        }
    }

    /** Online store branding shown in-game (name + display URL). */
    public record Store(String name, String displayUrl) {
    }

    /** The per-world economy sandbox (§11 #1): where money/tokens may move, and whether to log refusals. */
    public record Worlds(List<String> economyEnabled, boolean logBlockedAttempts) {
    }

    /**
     * The trade window ({@code trade:}, 0.38, SHOP-V2-SPEC §4.14), written by the backfill (no revision). Every
     * number is squeezed into its range with one WARN naming the key; a missing key reads as the shipped value, so
     * the bundled section parses to {@link #DEFAULTS} without a word.
     *
     * @param enabled          the window's switch
     * @param requestSeconds   how long a request waits for an answer (10-600)
     * @param countdownSeconds the 3, 2, 1 once both are ready (1-10)
     * @param changeLockMs     after any change, Ready waits this long (0-10,000)
     * @param maxDistance      blocks apart, 0 = anywhere in the same world
     * @param money            dollars (Vault) may go in; false = items only
     * @param logKeepDays      the log's age limit, 0 = keep it for ever
     * @param refuse           {@code refuse_items}: more things that can't be traded
     */
    public record Trade(boolean enabled, int requestSeconds, int countdownSeconds, long changeLockMs, int maxDistance,
                        boolean money, int logKeepDays, com.dierks.homecraft.trade.TradeRules.Refuse refuse) {

        /** The shipped settings. */
        public static final Trade DEFAULTS = new Trade(true, 30, 3, 1_500, 0, true, 90,
                com.dierks.homecraft.trade.TradeRules.Refuse.NONE);
    }

    /** Read {@code trade:} (absent keys are the shipped values; numbers clamped with a WARN each). */
    public static Trade readTrade(ConfigurationSection c, java.util.function.Consumer<String> warn) {
        Trade d = Trade.DEFAULTS;
        if (c == null) {
            return d;
        }
        return new Trade(c.getBoolean("enabled", d.enabled()),
                clampKey(c, "request_seconds", d.requestSeconds(), 10, 600, warn),
                clampKey(c, "countdown_seconds", d.countdownSeconds(), 1, 10, warn),
                clampKey(c, "change_lock_ms", (int) d.changeLockMs(), 0, 10_000, warn),
                clampKey(c, "max_distance", d.maxDistance(), 0, 100_000, warn),
                c.getBoolean("money", d.money()),
                clampKey(c, "log_keep_days", d.logKeepDays(), 0, 36_500, warn),
                com.dierks.homecraft.trade.TradeRules.Refuse.parse(c.getStringList("refuse_items"), warn));
    }

    /** {@code trade.<key>} as an int inside {@code [min, max]}; one WARN when it had to change. */
    private static int clampKey(ConfigurationSection c, String key, int fallback, int min, int max,
                                java.util.function.Consumer<String> warn) {
        int v = c.getInt(key, fallback);
        int clamped = Math.max(min, Math.min(max, v));
        if (clamped != v && warn != null) {
            warn.accept("trade." + key + ": " + v + " is outside " + min + "-" + max + " - using " + clamped + ".");
        }
        return clamped;
    }

    /** SQLite backup schedule (§11 #6). */
    public record Backups(boolean enabled, double intervalHours, int keep) {
    }

    /** Shop presentation: glow outline on shop displays (per block type), the listing hologram, and peek. */
    public record Shops(boolean glowEnabled, double glowRadius, Map<String, String> glowColors,
                        boolean hologramEnabled, int hologramLines, double peekRange) {
        public String glowColor(String blockKey) {
            return glowColors.getOrDefault(blockKey, "white");
        }
    }

    /**
     * Config-driven GUI titles so no section label is hard-coded (§2.2). The store
     * title supports {@code {store}} / {@code {url}} tokens, filled from
     * {@link Store}. Edit these live via the Admin Studio or {@code /hcm reload}.
     */
    public record MenuTitles(String admin, String museum, String market, String storeFormat,
                             String pcFormat) {
    }

    /**
     * Where the browsing menus start before a player touches anything. Stored as raw
     * strings so config stays independent of the GUI enums; each menu parses its own with
     * a safe fallback, so a typo in config.yml degrades to the default rather than failing
     * to open a menu.
     *
     * @param storeDepartment the department tab selected first ("All", or a department name)
     * @param storeSort       NAME | PRICE_UP | PRICE_DOWN | STOCK | HOT (HOT only while the
     *                        live market runs, else NAME); the Store and the Sell screen both
     *                        start on it
     * @param museumView      SERIES | RARITY | TYPE
     */
    public record MenuDefaults(String storeDepartment, String storeSort, String museumView) {
    }

    /** The Minis catalog + rarity styling (Phase 4) + per-type card specs (Phase 9). */
    public record Minis(String pricingMode, Map<Rarity, RarityStyle> rarityStyles,
                        List<String> categories, List<MiniDef> catalog,
                        Map<String, com.dierks.homecraft.mini.CardSpec> cardSpecs) {
        public RarityStyle style(Rarity rarity) {
            return rarityStyles.getOrDefault(rarity, DEFAULT_RARITY_STYLES.get(rarity));
        }

        /** The card spec for a Mini — its configured one, or a rarity-derived default. */
        public com.dierks.homecraft.mini.CardSpec cardSpec(MiniDef def) {
            com.dierks.homecraft.mini.CardSpec s = cardSpecs.get(def.id());
            return s != null ? s : com.dierks.homecraft.mini.CardSpec.defaultsFor(def.rarity());
        }
    }

    /** Appearance (base material + display name) of a placeable custom block. */
    public record BlockDef(Material material, String name) {
    }

    /**
     * The Sound Muffler ({@code sound_muffler}): whether mufflers hush anything, the block's
     * look, the range a new one starts at and the most it may be set to, and the volume
     * "Quieter" starts at. Ranges are blocks in each direction.
     */
    public record SoundMuffler(boolean enabled, BlockDef block, int defaultRadius, int maxRadius,
                               int defaultQuietPercent) {
    }

    /**
     * The Firework Launcher ({@code arcade.launcher}, 0.38.1): the block's look (a dropper pointing up, or a
     * dispenser, unless {@code skins.firework_launcher} names a head), how many one player may have placed at once
     * (1-30; 15 from 0.38.2, enough for the Ultimate show's 10), and how far from whoever uses a Mega Firework Show
     * with no launchers linked its launchers may stand (8-64 blocks).
     */
    public record Launcher(BlockDef block, int perPlayer, int range) {
        /** What the bundled file ships. */
        public static final Launcher DEFAULTS = new Launcher(new BlockDef(Material.DROPPER, "&6Firework Launcher"), 15,
                32);
    }

    /**
     * The Mini Radar ({@code arcade.radar}): a reading every {@code intervalSeconds} (2-30), for {@code lastsSeconds}
     * after it locks on (0-600; 0 = until the Mini is caught or gets away), in {@code bands}; with
     * {@code onePerHunt}, one radar a player per wild Mini. Read by {@link #readRadar}.
     */
    public record Radar(int intervalSeconds, int lastsSeconds, com.dierks.homecraft.hunt.HuntMath.Bands bands,
                        boolean onePerHunt) {
        /** What the bundled file ships: a reading every 6 seconds for a minute, Cold/Warm/Hot, once per Mini. */
        public static final Radar DEFAULTS = new Radar(6, 60, com.dierks.homecraft.hunt.HuntMath.Bands.SHIPPED, true);
    }

    /** The Mini trading blocks' appearance (Phase 4c). */
    public record MiniBlocks(BlockDef vending, BlockDef display, BlockDef auction) {
    }

    /** The Crate Marketplace config (Phase 5): blocks, fees, departments, ban list. */
    public record Marketplace(BlockDef mailbox, BlockDef pallet, double commissionPercent,
                              double dailyStorageFee, List<String> departments,
                              Map<String, String> categoryOverrides, Set<Material> banList,
                              boolean requireProtectedLand) {

        /** The department an admin override assigns to a material, or null. */
        public String override(Material material) {
            return categoryOverrides.get(material.name());
        }

        public boolean isBanned(Material material) {
            return banList.contains(material);
        }

        public String defaultDepartment() {
            return departments.isEmpty() ? "Misc" : departments.get(departments.size() - 1);
        }
    }

    /** Built-in rarity palette + smart defaults; overridable under {@code minis.rarity_styles}. */
    private static final Map<Rarity, RarityStyle> DEFAULT_RARITY_STYLES = new EnumMap<>(Rarity.class);

    static {
        DEFAULT_RARITY_STYLES.put(Rarity.LEGENDARY,
                new RarityStyle(Material.YELLOW_STAINED_GLASS_PANE, NamedTextColor.GOLD, true, 5, 50000));
        DEFAULT_RARITY_STYLES.put(Rarity.EPIC,
                new RarityStyle(Material.PURPLE_STAINED_GLASS_PANE, NamedTextColor.LIGHT_PURPLE, true, 20, 15000));
        DEFAULT_RARITY_STYLES.put(Rarity.RARE,
                new RarityStyle(Material.BLUE_STAINED_GLASS_PANE, NamedTextColor.AQUA, false, 100, 4000));
        DEFAULT_RARITY_STYLES.put(Rarity.UNCOMMON,
                new RarityStyle(Material.GREEN_STAINED_GLASS_PANE, NamedTextColor.GREEN, false, 500, 800));
        // WHITE, not LIGHT_GRAY: a light-grey pane is the colour of the inventory slot behind it,
        // so a Common tile — every Common Museum header, and the Rarity button on a fresh Mini —
        // rendered as an empty slot.
        DEFAULT_RARITY_STYLES.put(Rarity.COMMON,
                new RarityStyle(Material.WHITE_STAINED_GLASS_PANE, NamedTextColor.GRAY, false, -1, 150));
    }

    private final HomeCraftManagement plugin;
    private final Logger log;

    private boolean respectTownPerms = true;
    private Workbench workbench;
    private Pc pc;
    private Printer printer;
    private com.dierks.homecraft.mini.Pack.Packs packs;
    private Market market;
    /** Off until {@link #load()} has read it: every multiplier is exactly 1.0. */
    private MarketSimConfig.Parsed marketSim = MarketSimConfig.Parsed.OFF;
    /** Off until {@link #load()} has read it (the games ship off anyway). */
    private GamesConfig.Parsed games = GamesConfig.Parsed.OFF;
    private Shipping shipping;
    private Store store;
    private MenuTitles menuTitles;
    private MenuDefaults menuDefaults;
    private Minis minis;
    private MiniBlocks miniBlocks;
    private Loot.MiniLoot miniLoot;
    private MiniEffects miniEffects;
    private Announce announce;
    private Worlds worlds = new Worlds(List.of(), true);
    private Backups backups = new Backups(true, 24, 14);
    private Trade trade = Trade.DEFAULTS;
    private Shops shops = new Shops(true, 16, Map.of(), true, 3, 6);
    private Map<String, StandData> miniStands;
    private Marketplace marketplace;
    private SoundMuffler soundMuffler = new SoundMuffler(true, new BlockDef(Material.WHITE_WOOL, "&fSound Muffler"), 8, 16, 25);
    /** Graves ({@code graves:}, 0.39.0). */
    private com.dierks.homecraft.graves.GraveSettings graves = com.dierks.homecraft.graves.GraveSettings.DEFAULTS;
    private Launcher launcher = Launcher.DEFAULTS;
    private Radar radar = Radar.DEFAULTS;
    private com.dierks.homecraft.arcade.HolidayShows holidayShows = com.dierks.homecraft.arcade.HolidayShows.SHIPPED;
    private Map<com.dierks.homecraft.block.CustomBlockType, String> skins;
    /** Extra skin slots that aren't 1:1 with a block type (pallet_used, vending_upper, mailbox.<variant>). */
    private Map<String, String> namedSkins = new LinkedHashMap<>();
    /** Every data-driven block recipe, keyed by config key (pc, printer, …, mailbox.<variant>). */
    private Map<String, BlockRecipe> recipes = new LinkedHashMap<>();
    private FilamentRecipe filamentRecipe = new FilamentRecipe(false, List.of(), Map.of(), 3);
    private WebDashboard webDashboard;
    private Displays displays;
    private Arcade arcade;
    /** Off until {@link #load()} has read it. */
    private CandyConfig.Candy candy = CandyConfig.Candy.OFF;
    /** The Harvest Basket, Catch the Turkey and the Family Feast (0.38.6): off until {@link #load()} has read them. */
    private CandyConfig.Candy harvest = CandyConfig.HARVEST_DEFAULTS.withEnabled(false);
    private TurkeyConfig.Turkey turkey = TurkeyConfig.Turkey.OFF;
    private FeastConfig.Feast feast = FeastConfig.Feast.OFF;
    /** Christmas (0.62.0): off until {@link #load()} has read it. */
    private ChristmasConfig.Christmas christmas = ChristmasConfig.Christmas.OFF;
    /** Christmas's little events (0.66.0: the Elf, the reindeer hunt, cookies for Santa): off until loaded. */
    private ChristmasConfig.Fun christmasFun = ChristmasConfig.Fun.OFF;
    /** The Kitchen (0.63): off until {@link #load()} has read it. */
    private KitchenConfig.Kitchen kitchen = KitchenConfig.Kitchen.OFF;
    /** The Magic Wand: off until {@link #load()} has read it. */
    private WandConfig.Wand wand = WandConfig.Wand.OFF;
    private Map<String, Icon> arcadeIcons = Map.of();
    private Reveal reveal = new Reveal(60, 24, 6);
    private Map<String, AchievementDef> achievements;
    private Quests quests;
    private Courier courier;
    private com.dierks.homecraft.util.GameClock clock =
            new com.dierks.homecraft.util.GameClock(com.dierks.homecraft.util.GameClock.FALLBACK);

    public PluginConfig(HomeCraftManagement plugin) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
    }

    public boolean respectTownPerms() {
        return respectTownPerms;
    }

    public Workbench workbench() {
        return workbench;
    }

    public Pc pc() {
        return pc;
    }

    public Printer printer() {
        return printer;
    }

    public com.dierks.homecraft.mini.Pack.Packs packs() {
        return packs;
    }

    public Shipping shipping() {
        return shipping;
    }

    public Store store() {
        return store;
    }

    public MenuTitles menuTitles() {
        return menuTitles;
    }

    public MenuDefaults menuDefaults() {
        return menuDefaults;
    }

    public Minis minis() {
        return minis;
    }

    public MiniBlocks miniBlocks() {
        return miniBlocks;
    }

    public Marketplace marketplace() {
        return marketplace;
    }

    /** The Sound Muffler block and its limits. */
    public SoundMuffler soundMuffler() {
        return soundMuffler;
    }

    /** Graves ({@code graves:}, 0.39.0): HCM's own death storage. */
    public com.dierks.homecraft.graves.GraveSettings graves() {
        return graves;
    }

    /** The Firework Launcher block, how many a player may have placed, and a Mega show's range (0.38.1). */
    public Launcher launcher() {
        return launcher;
    }

    /** The Mini Radar's cadence, charge, bands and once-per-Mini rule ({@code arcade.radar}). */
    public Radar radar() {
        return radar;
    }

    /** The holiday firework shows' windows ({@code arcade.holiday_shows}, 0.38.2). */
    public com.dierks.homecraft.arcade.HolidayShows holidayShows() {
        return holidayShows;
    }

    /** The Base64 head-texture value configured for a custom block, or "" if none. */
    public String skin(com.dierks.homecraft.block.CustomBlockType type) {
        return skins.getOrDefault(type, "");
    }

    /**
     * A named skin slot that isn't a block type of its own: {@code pallet_used},
     * {@code vending_upper}, {@code mailbox.<variant>}, or
     * {@code courier_package.<band>}. "" if unset.
     */
    public String skinNamed(String key) {
        return namedSkins.getOrDefault(key, "");
    }

    /**
     * The delivery crate texture for a job's distance band.
     *
     * <p>Falls back to whatever band <em>is</em> textured rather than to a blank value, because
     * blank means a default player head — which is a Steve face staring out of the hotbar for
     * the whole walk, and reads as a bug rather than as a parcel. A crate of the wrong size is a
     * far better answer than a stranger's head. "" only when no band is configured at all.
     */
    public String courierPackageSkin(com.dierks.homecraft.courier.CourierJob.Band band) {
        String own = skinNamed("courier_package." + band.configKey());
        if (!own.isBlank()) {
            return own;
        }
        for (com.dierks.homecraft.courier.CourierJob.Band other
                : com.dierks.homecraft.courier.CourierJob.Band.values()) {
            String texture = skinNamed("courier_package." + other.configKey());
            if (!texture.isBlank()) {
                return texture;
            }
        }
        return "";
    }

    /** The head texture for a Display Case pedestal style ("" = none → plain base block). */
    public String displayCaseSkin(com.dierks.homecraft.block.DisplayCaseVariant variant) {
        return skinNamed("display_case." + variant.key());
    }

    /** "&b{variant} Display Case" → "&bRoyal Display Case" (a name without the token keeps its text). */
    public String displayCaseName(com.dierks.homecraft.block.DisplayCaseVariant variant) {
        String name = miniBlocks.display().name();
        if (name == null || name.isBlank()) {
            name = "&b{variant} Display Case";
        }
        return name.contains("{variant}") ? name.replace("{variant}", variant.label()) : name;
    }

    /** The head texture for a Mailbox colour variant ("" = none → plain base block). */
    public String mailboxSkin(com.dierks.homecraft.block.MailboxVariant variant) {
        return skinNamed("mailbox." + variant.key());
    }

    /**
     * The Mailbox display name for a variant: the configured name with {@code {variant}}
     * replaced by the colour label ("&e{variant} Mailbox" → "&eBlue Mailbox"). A name
     * without the token (pre-variant configs) gets the label inserted after any leading
     * colour codes, so "&eMailbox" still reads "&eBlue Mailbox".
     */
    public String mailboxName(com.dierks.homecraft.block.MailboxVariant variant) {
        String name = marketplace.mailbox().name();
        if (name == null || name.isBlank()) {
            name = "&e{variant} Mailbox";
        }
        if (name.contains("{variant}")) {
            return name.replace("{variant}", variant.label());
        }
        int i = 0;
        while (i + 1 < name.length() && name.charAt(i) == '&') {
            i += 2;
        }
        return name.substring(0, i) + variant.label() + " " + name.substring(i);
    }

    /** All data-driven block recipes (see {@code recipes:} in config.yml), keyed by config key. */
    public Map<String, BlockRecipe> recipes() {
        return recipes;
    }

    /** The per-colour filament recipe template ({@code recipes.filament}). */
    public FilamentRecipe filamentRecipe() {
        return filamentRecipe;
    }

    public WebDashboard webDashboard() {
        return webDashboard;
    }

    public Displays displays() {
        return displays;
    }

    /** {@code arcade.icons.<key>}: a hub or counter button's head texture and plain fallback. */
    public Icon arcadeIcon(String key) {
        return arcadeIcons.get(key);
    }

    /** {@code arcade.reveal}: how the crate spin runs. */
    public Reveal reveal() {
        return reveal;
    }

    public Arcade arcade() {
        return arcade;
    }

    /**
     * The Candy Apple shower (0.37.1): {@code arcade.events.candy}. Never null; {@link CandyConfig.Candy#OFF}
     * until loaded.
     */
    public CandyConfig.Candy candy() {
        return candy;
    }

    /**
     * The Harvest Basket (0.38.6): {@code arcade.events.harvest}, read by the candy's parser with its own path,
     * shipped settings and name. Never null; switched off until loaded.
     */
    public CandyConfig.Candy harvest() {
        return harvest;
    }

    /** Catch the Turkey (0.38.6): {@code arcade.events.turkey}. Never null; switched off until loaded. */
    public TurkeyConfig.Turkey turkey() {
        return turkey;
    }

    /** The Family Feast (0.38.6): {@code arcade.events.feast}. Never null; switched off until loaded. */
    public FeastConfig.Feast feast() {
        return feast;
    }

    /** Christmas (0.62.0): {@code arcade.events.christmas}. Never null; switched off until loaded. */
    public ChristmasConfig.Christmas christmas() {
        return christmas;
    }

    /** 0.66.0: the Elf, the reindeer hunt and cookies for Santa ({@code arcade.events.christmas}). Never null. */
    public ChristmasConfig.Fun christmasFun() {
        return christmasFun;
    }

    /** The Kitchen (0.63): {@code kitchen:}. Never null; switched off until loaded. */
    public KitchenConfig.Kitchen kitchen() {
        return kitchen;
    }

    /** The Magic Wand: {@code wand:}. Never null; switched off until loaded. */
    public WandConfig.Wand wand() {
        return wand;
    }

    /** One-time achievement definitions keyed by id (Phase 9). */
    public Map<String, AchievementDef> achievements() {
        return achievements;
    }

    /** Daily/weekly quest definitions (Phase 11). */
    /** Which day and week it is where the players live ({@code clock.time_zone}). */
    public com.dierks.homecraft.util.GameClock clock() {
        return clock;
    }

    public Quests quests() {
        return quests;
    }

    /** The Courier module: paid delivery runs. */
    public Courier courier() {
        return courier;
    }

    public Loot.MiniLoot miniLoot() {
        return miniLoot;
    }

    /** World effects for placed Minis, by rarity (Phase 12). */
    public MiniEffects miniEffects() {
        return miniEffects;
    }

    /** Server-wide Mini announcements (Phase 12). */
    public Announce announce() {
        return announce;
    }

    /** The economy world sandbox (§11 #1). */
    public Worlds worlds() {
        return worlds;
    }

    /** Backup schedule (§11 #6). */
    public Backups backups() {
        return backups;
    }

    /** The trade window ({@code trade:}, 0.38). Never null. */
    public Trade trade() {
        return trade;
    }

    /** Shop glow / hologram / peek presentation. */
    public Shops shops() {
        return shops;
    }

    /** Posed armor-stand configurations keyed by Mini id (Phase 4d). */
    public Map<String, StandData> miniStands() {
        return miniStands;
    }

    public Market market() {
        return market;
    }

    /**
     * The live market (0.33): the {@code market.sim} settings and each catalog row's optional
     * {@code sim}/{@code volatility}/{@code sim_weight}/{@code news_name} keys.
     */
    public MarketSimConfig.Parsed marketSim() {
        return marketSim;
    }

    /**
     * The Games (0.35): the {@code games:} section — the common keys and every game's own
     * settings. Never null; {@link GamesConfig.Parsed#OFF} until loaded.
     */
    public GamesConfig.Parsed games() {
        return games;
    }

    /**
     * Put back the Games settings read before a {@code /hcm reload}: the Games layout check couldn't
     * give the new file its decision ({@code LayoutGuard}), so the running Games keep what they had
     * rather than read spots nobody has decided.
     */
    public void keepGames(GamesConfig.Parsed before) {
        this.games = before == null ? GamesConfig.Parsed.OFF : before;
    }

    /**
     * The Games settings of {@code c}, their WARNs and INFOs to {@code warn} and {@code info}; read quietly
     * while config.yml carries the Games layout check's mark, or is still below the revision that brings it
     * because the update couldn't save it ({@code LayoutGuard.pending}, {@code unmigrated}): the update's
     * first start reads the file before the database can say which spots this server keeps, and its 0.35
     * origins at this version's gaps would give WARNs that aren't true (a Classic "on top of" another).
     * The Games don't use that reading: the check runs next, and the file is read again, aloud, once it
     * has the decision (or the Games stay off, saying why).
     */
    static GamesConfig.Parsed games(org.bukkit.configuration.file.FileConfiguration c,
                                    java.util.function.Consumer<String> warn, java.util.function.Consumer<String> info) {
        boolean undecided = c != null && (com.dierks.homecraft.games.gen.LayoutGuard.pending(c)
                || com.dierks.homecraft.games.gen.LayoutGuard.unmigrated(c));
        if (undecided) {
            return GamesConfig.parse(c, null, null);
        }
        GamesConfig.Parsed p = GamesConfig.parse(c, warn, info);
        // F10: revision 21 or 25 couldn't be saved: the areas it moves wait where they were built, rather than be
        // built at an older spot at their new size and moved again once the file is saved
        return com.dierks.homecraft.games.gen.GamesAreaMigration.unsaved(c)
                ? com.dierks.homecraft.games.gen.GamesAreaMigration.hold(p, c) : p;
    }

    /** (Re)parse config.yml into the typed views above. */
    public void load() {
        FileConfiguration c = plugin.getConfig();

        this.respectTownPerms = c.getBoolean("crafting.respect_town_perms", true);

        // ---- Workbench ----
        Material wbBase = material(c.getString("crafting.workbench.base_block"), Material.CRAFTER, "crafting.workbench.base_block");
        String wbName = c.getString("crafting.workbench.display_name", "&6Mini Workbench");
        List<String> wbLore = c.getStringList("crafting.workbench.lore");
        Shaped wbRecipe = readShaped(c, "crafting.workbench.recipe");
        this.workbench = new Workbench(wbBase, wbName, wbLore, wbRecipe);

        // ---- PC ----
        Material pcBase = material(c.getString("crafting.pc.base_block"), Material.PLAYER_HEAD, "crafting.pc.base_block");
        String pcName = c.getString("crafting.pc.display_name", "&bPersonal Computer");
        List<String> pcLore = c.getStringList("crafting.pc.lore");
        String texture = c.getString("crafting.pc.head_texture", "");
        // ---- Block recipes (recipes: section) — the PC's craft-grid recipe is the same
        // entry that is registered as its vanilla recipe; the legacy crafting.pc.recipe
        // is only honoured when recipes.pc is absent (pre-migration configs).
        this.recipes = readRecipes(c);
        BlockRecipe pcBlock = recipes.get("pc");
        PcRecipe pcRecipe = pcBlock != null
                ? new PcRecipe(RecipeType.SHAPED, pcBlock.shape(), pcBlock.ingredients(), List.of())
                : readPcRecipe(c, "crafting.pc.recipe");
        this.pc = new Pc(pcBase, pcName, pcLore, texture, pcRecipe);

        // ---- Mini Printer (Phase 9) ----
        Material prBase = material(c.getString("printer.base_block"), Material.SMITHING_TABLE, "printer.base_block");
        String prName = c.getString("printer.display_name", "&bMini Printer");
        List<String> prLore = c.getStringList("printer.lore");
        if (prLore.isEmpty()) {
            prLore = List.of("&7Right-click with a Card to print a graded Mini.");
        }
        double prFee = Math.max(0, c.getDouble("printer.fee", 0));
        double prPublicFee = Math.max(0, c.getDouble("printer.public_fee", 150));
        org.bukkit.DyeColor shinyDye = parseDye(c.getString("printer.shiny.filament", "MAGENTA"));
        if (shinyDye == null) {
            shinyDye = org.bukkit.DyeColor.MAGENTA;
        }
        int shinyAmt = Math.max(0, c.getInt("printer.shiny.amount", 2));
        double shinyFee = Math.max(0, c.getDouble("printer.shiny.fee", 0));
        this.printer = new Printer(prBase, prName, prLore, prFee, shinyDye, shinyAmt, shinyFee, prPublicFee);

        // ---- Card Packs (Phase 10) ----
        this.packs = readPacks(c);

        // ---- Market (Phase 2.5 — finite stock) ----
        this.market = readMarket(c);
        // ---- The live market (0.33): market.sim + the per-row sim keys; Market is untouched ----
        this.marketSim = MarketSimConfig.parse(c, log::warning);

        // ---- Shipping (Phase 3) ----
        this.shipping = readShipping(c);

        // ---- Store branding (Phase 3) ----
        this.store = new Store(
                c.getString("store.name", "Crate"),
                c.getString("store.display_url", "www.Crate.com"));

        // ---- Menu titles (Phase 4b — config-driven section labels, §2.2) ----
        this.menuTitles = new MenuTitles(
                c.getString("menus.admin_title", "&4Admin Studio"),
                c.getString("menus.museum_title", "&5Mini Museum &8&l·&r &7Collectibles"),
                c.getString("menus.market_title", "&1Sell to Crate"),
                c.getString("menus.store_title", "&6Welcome to {store} &8· &7{url}"),
                c.getString("menus.pc_title", "&9PC &8· &7{url}"));

        this.menuDefaults = new MenuDefaults(
                c.getString("menus.store.default_department", "All"),
                c.getString("menus.store.default_sort", "NAME"),
                c.getString("menus.museum.default_view", "SERIES"));

        // ---- Minis (Phase 4) ----
        this.minis = readMinis(c);

        // ---- Mini trading blocks (Phase 4c) ----
        this.miniBlocks = new MiniBlocks(
                blockDef(c, "minis.blocks.vending_machine", Material.BARREL, "&dMini Vending Machine"),
                blockDef(c, "minis.blocks.display_case", Material.PLAYER_HEAD, "&bMini Display Case"),
                blockDef(c, "minis.blocks.auction_house", Material.LECTERN, "&6Mini Auction House"));

        // ---- Wild Drops loot (Phase 4c Part C) ----
        this.miniLoot = readMiniLoot(c);

        // ---- Mini presentation (Phase 12): grade names/stars, world effects, announcements ----
        readGrades(c);
        this.miniEffects = readMiniEffects(c);
        this.announce = readAnnounce(c);

        // ---- Safety (Phase 13): economy world sandbox, backups, shop presentation ----
        List<String> enabledWorlds = new ArrayList<>();
        for (String w : c.getStringList("worlds.economy_enabled")) {
            if (w != null && !w.isBlank()) {
                enabledWorlds.add(w.trim());
            }
        }
        this.worlds = new Worlds(enabledWorlds, c.getBoolean("worlds.log_blocked_attempts", true));
        this.backups = new Backups(c.getBoolean("backups.enabled", true),
                Math.max(0, c.getDouble("backups.interval_hours", 24)),
                Math.max(0, c.getInt("backups.keep", 14)));
        Map<String, String> glowColors = new LinkedHashMap<>();
        ConfigurationSection gc = c.getConfigurationSection("shops.glow.color");
        if (gc != null) {
            for (String key : gc.getKeys(false)) {
                glowColors.put(key.toLowerCase(Locale.ROOT), gc.getString(key, "white"));
            }
        }
        this.shops = new Shops(c.getBoolean("shops.glow.enabled", true),
                Math.max(2, c.getDouble("shops.glow.radius", 16)), glowColors,
                c.getBoolean("shops.hologram.enabled", true),
                Math.max(0, c.getInt("shops.hologram.lines", 3)),
                Math.max(1, c.getDouble("shops.peek.range", 6)));

        // ---- Posed armor-stand Minis (Phase 4d) ----
        this.miniStands = new LinkedHashMap<>();
        for (Map<?, ?> row : c.getMapList("minis.stands")) {
            String id = str(row.get("id"), null);
            if (id != null && !id.isBlank()) {
                this.miniStands.put(id, StandData.fromConfig(row));
            }
        }

        // ---- Crate Marketplace (Phase 5) ----
        this.marketplace = readMarketplace(c);
        // ---- The trade window (0.38) ----
        this.trade = readTrade(c.getConfigurationSection("trade"), log::warning);

        // ---- Sound Muffler ----
        this.soundMuffler = readSoundMuffler(c);
        // ---- Graves (0.39.0): absent (a start whose backfill didn't run) = the shipped graves ----
        this.graves = com.dierks.homecraft.graves.GraveSettings.read(c.getConfigurationSection("graves"), log::warning);
        // ---- The Firework Launcher (0.38.1) ----
        this.launcher = readLauncher(c);
        // ---- The Mini Radar: absent (a start whose backfill didn't run) = the shipped radar ----
        this.radar = readRadar(c.getConfigurationSection("arcade.radar"), log::warning);
        // ---- Holiday firework shows (0.38.2): absent (a start whose backfill didn't run) = the shipped windows ----
        this.holidayShows = com.dierks.homecraft.arcade.HolidayShows.read(c.contains("arcade.holiday_shows"),
                c.get("arcade.holiday_shows.enabled"), c.get("arcade.holiday_shows.windows"), log::warning);

        // ---- Block skins + Web Dashboard (Phase 6) ----
        this.skins = readSkins(c);
        this.webDashboard = readWebDashboard(c);

        // ---- In-game economy displays (Phase 7 + Phase 8 hologram opts) ----
        boolean itemDisp = c.getBoolean("displays.hologram.item_display", true);
        boolean above = !"below".equalsIgnoreCase(c.getString("displays.hologram.position", "above"));
        boolean spin = c.getBoolean("displays.hologram.spin", true);
        String holoItem = c.getString("displays.hologram.item", "");
        Material holoMat = (holoItem == null || holoItem.isBlank())
                ? null : Material.matchMaterial(holoItem.trim().toUpperCase());
        float itemScale = (float) Math.max(0.05, c.getDouble("displays.hologram.item_scale", 0.3));
        float textScale = (float) Math.max(0.1, c.getDouble("displays.hologram.text_scale", 1.0));
        float tvScale = (float) Math.max(0.5, Math.min(12.0, c.getDouble("displays.tv.scale", 3.0)));
        this.displays = new Displays(Math.max(2, c.getInt("displays.refresh_seconds", 20)),
                new HologramOpts(itemDisp, above, spin, holoMat, itemScale, textScale),
                new TvOpts(tvScale));

        // ---- Arcade (Phase 8) ----
        this.arcade = readArcade(c);
        this.candy = CandyConfig.parse(c, log::warning);
        this.harvest = CandyConfig.parse(c, CandyConfig.HARVEST_PATH, CandyConfig.HARVEST_DEFAULTS,
                "the Harvest Basket", log::warning);
        this.turkey = TurkeyConfig.parse(c, log::warning);
        this.feast = FeastConfig.parse(c, log::warning);
        this.christmas = ChristmasConfig.parse(c, log::warning);
        this.christmasFun = ChristmasConfig.parseFun(c, log::warning);
        this.kitchen = KitchenConfig.parse(c, id -> com.dierks.homecraft.food.FoodCatalog.get(id) != null,
                log::warning);
        this.wand = WandConfig.parse(c, log::warning);
        this.arcadeIcons = readArcadeIcons(c);
        this.reveal = new Reveal(
                Math.max(10, c.getInt("arcade.reveal.spin_ticks", 60)),
                Math.max(3, c.getInt("arcade.reveal.frames", 24)),
                Math.max(1, c.getInt("arcade.reveal.bedrock_frames", 6)));

        // ---- Achievements (Phase 9) ----
        this.achievements = readAchievements(c);

        // ---- Daily/weekly quests (Phase 11) ----
        this.quests = readQuests(c);
        this.courier = readCourier(c);
        this.games = games(c, log::warning, log::info);

        // ---- The players' calendar: streaks, quests and Arcade limits roll at local midnight ----
        this.clock = new com.dierks.homecraft.util.GameClock(com.dierks.homecraft.util.GameClock.parseZone(
                c.getString("clock.time_zone", "America/Chicago"), log::warning));
    }

    private Courier readCourier(FileConfiguration c) {
        boolean enabled = c.getBoolean("courier.enabled", true);
        // Floored at zero: a negative rate would be a job that charges you to run it.
        double base = Math.max(0.0, c.getDouble("courier.payout.base", 4.0));
        double perBlock = Math.max(0.0, c.getDouble("courier.payout.per_block", 0.012));
        int minD = Math.max(1, c.getInt("courier.payout.min_distance", 200));
        int maxD = Math.max(minD + 1, c.getInt("courier.payout.max_distance", 4000));

        Map<com.dierks.homecraft.courier.TravelLedger.TravelGroup, Double> travel =
                new java.util.EnumMap<>(com.dierks.homecraft.courier.TravelLedger.TravelGroup.class);
        for (var g : com.dierks.homecraft.courier.TravelLedger.TravelGroup.values()) {
            // Clamped to [0, 1]: a multiplier above 1 would pay more than walking, which is the
            // one thing the whole travel table exists to prevent.
            double v = c.getDouble("courier.travel." + g.configKey(), defaultTravel(g));
            travel.put(g, Math.max(0.0, Math.min(1.0, v)));
        }

        double floor = Math.max(0.0, Math.min(1.0, c.getDouble("courier.anti_teleport.floor", 0.70)));
        double reduced = Math.max(0.0, Math.min(1.0, c.getDouble("courier.anti_teleport.payout", 0.20)));

        Map<com.dierks.homecraft.courier.CourierJob.Band, CourierBand> bands =
                new java.util.EnumMap<>(com.dierks.homecraft.courier.CourierJob.Band.class);
        for (var b : com.dierks.homecraft.courier.CourierJob.Band.values()) {
            String path = "courier.bands." + b.configKey();
            int bmin = Math.max(minD, c.getInt(path + ".min", minD));
            int bmax = Math.max(bmin + 1, c.getInt(path + ".max", maxD));
            int perDay = Math.max(0, c.getInt(path + ".per_day", 1));
            bands.put(b, new CourierBand(Math.min(bmin, maxD), Math.min(bmax, maxD), perDay));
        }

        return new Courier(enabled, base, perBlock, minD, maxD, travel, floor, reduced, bands,
                Math.max(1, c.getInt("courier.expire_minutes", 60)),
                Math.max(1, c.getInt("courier.turn_in_radius", 10)),
                Math.max(1, c.getInt("courier.waypoint.max_rerolls", 20)),
                c.getBoolean("courier.package.enabled", true),
                c.getString("courier.package.name", "&6Delivery Crate"),
                c.getBoolean("courier.package.keep_on_death", false),
                Math.max(0, c.getDouble("courier.package.loss_multiplier", 1.0)),
                readCourierBuilding(c));
    }

    /**
     * The delivery-site settings, and the table of buildings that may be placed.
     *
     * <p>An empty or absent {@code courier.buildings} list means the shipped vanilla village
     * houses. A non-empty list <b>replaces</b> them rather than adding to them, so a server
     * with commissioned builds gets only those — which is the whole point of commissioning
     * them, and stops a bespoke house turning up one delivery in twenty.
     */
    private CourierBuilding readCourierBuilding(FileConfiguration c) {
        List<BuildingTemplate> buildings = new java.util.ArrayList<>();
        List<Map<?, ?>> rows = c.getMapList("courier.buildings");
        for (Map<?, ?> row : rows) {
            String file = str(row.get("file"));
            String key = str(row.get("key"));
            if (file == null && key == null) {
                continue;
            }
            int weight = row.get("weight") instanceof Number n ? Math.max(1, n.intValue()) : 1;
            List<BuildingTemplate.BiomeGroup> groups = new java.util.ArrayList<>();
            if (row.get("biomes") instanceof List<?> list) {
                for (Object entry : list) {
                    try {
                        groups.add(BuildingTemplate.BiomeGroup.valueOf(
                                String.valueOf(entry).trim().toUpperCase(java.util.Locale.ROOT)));
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("courier.buildings: unknown biome group '"
                                + entry + "' — ignoring it.");
                    }
                }
            }
            buildings.add(new BuildingTemplate(
                    file != null ? BuildingTemplate.Source.CUSTOM : BuildingTemplate.Source.VANILLA,
                    file != null ? file : key,
                    weight, List.copyOf(groups)));
        }
        if (buildings.isEmpty()) {
            buildings = BuildingTemplate.shipped();
        }

        return new CourierBuilding(
                c.getBoolean("courier.building.enabled", true),
                c.getBoolean("courier.building.debug", true),
                Math.max(32, c.getInt("courier.building.place_at_blocks", 220)),
                Math.max(0, c.getInt("courier.building.max_slope", 3)),
                Math.max(1, c.getInt("courier.building.region_padding", 4)),
                Math.max(0, c.getInt("courier.building.foundation_depth", 3)),
                Math.max(0, c.getInt("courier.building.linger_seconds", 45)),
                c.getString("courier.building.recipient_name", "Courier Recipient"),
                readAvoidBlocks(c),
                Math.max(1, c.getInt("courier.building.waypoint_scan_radius", 14)),
                Math.max(1, c.getInt("courier.building.terrain_check_radius", 6)),
                Math.max(4, c.getInt("courier.building.ground_scan_depth", 32)),
                Math.max(0, Math.min(100, c.getInt("courier.building.max_liquid_percent", 10))),
                Math.max(16, c.getInt("courier.building.restore_distance", 120)),
                Math.max(1, c.getInt("courier.building.max_linger_seconds", 600)),
                c.getBoolean("courier.building.clear_trees", true),
                Math.max(0, c.getInt("courier.building.max_clear_blocks", 3000)),
                Math.max(16, c.getInt("courier.building.max_region_side", 64)),
                c.getBoolean("courier.building.reject_built_blocks", true),
                List.copyOf(buildings));
    }

    /**
     * Block types a delivery site refuses to be built over.
     *
     * <p>Not a safety net for anything the plugin tracks itself — those are checked against the
     * database. This is for things only the world knows about: a player head out in a field is
     * either somebody's decoration or a death-storage grave (HCM's own graves, 0.39.0, are player
     * heads), and neither should spend an hour behind a wall.
     */
    private java.util.Set<Material> readAvoidBlocks(FileConfiguration c) {
        java.util.Set<Material> out = java.util.EnumSet.noneOf(Material.class);
        List<String> names = c.getStringList("courier.building.avoid_blocks");
        if (names.isEmpty()) {
            names = List.of("PLAYER_HEAD", "PLAYER_WALL_HEAD");
        }
        for (String name : names) {
            Material material = Material.matchMaterial(String.valueOf(name).trim());
            if (material == null) {
                plugin.getLogger().warning("courier.building.avoid_blocks: unknown material '"
                        + name + "' — ignoring it.");
            } else {
                out.add(material);
            }
        }
        return java.util.Set.copyOf(out);
    }

    private static String str(Object o) {
        if (o == null) {
            return null;
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    private static double defaultTravel(com.dierks.homecraft.courier.TravelLedger.TravelGroup g) {
        return switch (g) {
            case FOOT -> 1.00;
            case MOUNT -> 0.85;
            case BOAT -> 0.80;
            case GHAST -> 0.70;
            case RAIL -> 0.65;
            case ELYTRA -> 0.45;
            case CREATIVE -> 0.00;
        };
    }

    /**
     * Quests v2: a pool per period ({@code daily_pool} / {@code weekly_pool}) that each player
     * draws {@code daily_draw} / {@code weekly_draw} from. The pre-pool {@code daily} /
     * {@code weekly} lists are read as pools when the new keys are absent, so an unmigrated file
     * still works.
     */
    private Quests readQuests(FileConfiguration c) {
        boolean enabled = c.getBoolean("arcade.quests.enabled", true);
        java.time.DayOfWeek weekStart = parseDayOfWeek(c.getString("arcade.quests.week_starts", "MONDAY"));
        List<Quest> all = new ArrayList<>();
        readQuestList(c, c.isList("arcade.quests.daily_pool") ? "arcade.quests.daily_pool" : "arcade.quests.daily",
                QuestPeriod.DAILY, all);
        readQuestList(c, c.isList("arcade.quests.weekly_pool") ? "arcade.quests.weekly_pool" : "arcade.quests.weekly",
                QuestPeriod.WEEKLY, all);
        int dailyDraw = Math.max(0, c.getInt("arcade.quests.daily_draw", 3));
        int weeklyDraw = Math.max(0, c.getInt("arcade.quests.weekly_draw", 2));
        return new Quests(enabled, weekStart, all, dailyDraw, weeklyDraw);
    }

    /** {@code arcade.quests.week_starts}; anything unrecognised falls back to Monday. */
    private java.time.DayOfWeek parseDayOfWeek(String s) {
        if (s == null || s.isBlank()) {
            return java.time.DayOfWeek.MONDAY;
        }
        try {
            return java.time.DayOfWeek.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            log.warning("arcade.quests.week_starts is '" + s + "', which is not a day name — "
                    + "using MONDAY. Valid: MONDAY … SUNDAY.");
            return java.time.DayOfWeek.MONDAY;
        }
    }

    private void readQuestList(FileConfiguration c, String path, QuestPeriod period, List<Quest> out) {
        for (Map<?, ?> row : c.getMapList(path)) {
            String id = str(row.get("id"), "").toLowerCase(Locale.ROOT);
            QuestType type = parseQuestType(str(row.get("type"), ""));
            long target = (long) Math.max(1, number(row.get("target"), 1));
            int reward = (int) Math.max(0, number(row.get("reward"), 1));
            String display = str(row.get("display"), id);
            if (id.isBlank() || type == null) {
                continue; // a mistyped id/type is skipped rather than crashing the load
            }
            out.add(new Quest(id, period, type, target, reward, display));
        }
    }

    private QuestType parseQuestType(String s) {
        try {
            return QuestType.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Achievements v2: {@code arcade.achievements} is a LIST of rows (id, group, type, what it
     * measures, target, reward, display, enabled), in the order the Achievements screen shows
     * them. The old map shape (six hard-coded ids) is still read, so an unmigrated file keeps
     * working; the config migration turns it into the list.
     */
    private Map<String, AchievementDef> readAchievements(FileConfiguration c) {
        Map<String, AchievementDef> map = new LinkedHashMap<>();
        if (c.isList("arcade.achievements")) {
            for (Map<?, ?> row : c.getMapList("arcade.achievements")) {
                AchievementDef def = readAchievement(row);
                if (def != null) {
                    map.put(def.id(), def);
                }
            }
            return map;
        }
        // Legacy map shape.
        putLegacyAchievement(map, c, "first_mini", 3, "First Mini Collected", 0);
        putLegacyAchievement(map, c, "first_sale", 2, "First Market Sale", 0);
        putLegacyAchievement(map, c, "first_pc", 2, "Built Your First PC", 0);
        putLegacyAchievement(map, c, "first_crate", 1, "Opened Your First Crate", 0);
        putLegacyAchievement(map, c, "first_pack", 2, "Opened Your First Pack", 0);
        putLegacyAchievement(map, c, "rich_10k", 5, "Reached $10,000", 10000);
        return map;
    }

    private void putLegacyAchievement(Map<String, AchievementDef> map, FileConfiguration c, String id,
                                      int defReward, String defDisplay, double defThreshold) {
        String base = "arcade.achievements." + id;
        boolean enabled = c.getBoolean(base + ".enabled", true);
        int reward = Math.max(0, c.getInt(base + ".reward", defReward));
        String display = c.getString(base + ".display", defDisplay);
        double threshold = c.getDouble(base + ".threshold", defThreshold);
        AchievementType type = threshold > 0 ? AchievementType.BALANCE : AchievementType.EVENT;
        map.put(id, new AchievementDef(id, "Getting Started", type, null, threshold > 0 ? threshold : 1,
                enabled, reward, display));
    }

    private AchievementDef readAchievement(Map<?, ?> row) {
        String id = str(row.get("id"), "").trim().toLowerCase(Locale.ROOT);
        if (id.isBlank()) {
            log.warning("An arcade.achievements row has no id — skipped.");
            return null;
        }
        AchievementType type;
        try {
            type = AchievementType.valueOf(str(row.get("type"), "EVENT").trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            log.warning("Achievement '" + id + "' has unknown type '" + row.get("type") + "' — skipped. Use EVENT, "
                    + "STAT, COUNTER, COLLECTION, GRADE, FINISH, STREAK or BALANCE.");
            return null;
        }
        String key = switch (type) {
            case COUNTER -> str(row.get("counter"), null);
            case STAT -> str(row.get("stat"), null);
            case GRADE -> str(row.get("grade"), "MINT");
            case FINISH -> str(row.get("finish"), "SHINY");
            default -> null;
        };
        if ((type == AchievementType.COUNTER || type == AchievementType.STAT) && (key == null || key.isBlank())) {
            log.warning("Achievement '" + id + "' is a " + type + " but names no "
                    + (type == AchievementType.COUNTER ? "counter" : "stat") + " — skipped.");
            return null;
        }
        double target = Math.max(1, number(row.get("target"), row.get("threshold") != null
                ? number(row.get("threshold"), 1) : 1));
        boolean enabled = !(row.get("enabled") instanceof Boolean b) || b;
        int reward = (int) Math.max(0, number(row.get("reward"), 0));
        String display = str(row.get("display"), id);
        String group = str(row.get("group"), "Other");
        return new AchievementDef(id, group, type, key == null ? null : key.trim(), target, enabled, reward, display);
    }

    private Arcade readArcade(FileConfiguration c) {
        boolean enabled = c.getBoolean("arcade.enabled", true);
        boolean streakEnabled = c.getBoolean("arcade.tokens.login_streak.enabled", true);
        // Escalating per-consecutive-day reward table (last entry repeats for day N+).
        List<Integer> streakRewards = new ArrayList<>();
        for (int v : c.getIntegerList("arcade.tokens.login_streak.rewards")) {
            streakRewards.add(Math.max(0, v));
        }
        if (streakRewards.isEmpty()) {
            streakRewards.add(Math.max(0, c.getInt("arcade.tokens.login_streak.reward_per_day", 1)));
        }
        boolean ptEnabled = c.getBoolean("arcade.tokens.playtime.enabled", true);
        int minsPerToken = Math.max(0, c.getInt("arcade.tokens.playtime.minutes_per_token", 60));

        Map<String, Crate> crates = new LinkedHashMap<>();
        ConfigurationSection cs = c.getConfigurationSection("arcade.crates");
        if (cs != null) {
            for (String key : cs.getKeys(false)) {
                String base = "arcade.crates." + key;
                String display = c.getString(base + ".display", key);
                int cost = Math.max(0, c.getInt(base + ".cost_tokens", 1));
                List<CrateReward> rewards = new ArrayList<>();
                for (Map<?, ?> row : c.getMapList(base + ".rewards")) {
                    CrateReward r = readReward(row);
                    if (r == null) {
                        continue;
                    }
                    // A crate is a token SINK. A `tokens` reward paying back at least what the
                    // crate costs makes opening it free or profitable, so the balance can only
                    // grow and every other sink is undercut — and nothing in the roll loop
                    // would ever report it. Cheaper than the cost is a deliberate partial
                    // refund and stays allowed; at-or-above it is refused here, not silently
                    // honoured, because there is no configuration in which it is intended.
                    if (r.type() == RewardType.TOKENS && r.amount() >= cost) {
                        log.warning("Arcade crate '" + key + "' has a tokens reward of " + r.amount()
                                + " but only costs " + cost + " token" + (cost == 1 ? "" : "s")
                                + " — that pays for itself, so the crate would be a token faucet "
                                + "rather than a sink. Skipped; lower the reward below the cost "
                                + "(or raise cost_tokens) to keep it.");
                        continue;
                    }
                    rewards.add(r);
                }
                if (c.contains(base + ".paid_odds")) {
                    log.warning("Arcade crate '" + key + "' still has paid_odds — ignored. The Arcade no "
                            + "longer takes dollars; the config migration removes the key.");
                }
                crates.put(key.toLowerCase(Locale.ROOT),
                        new Crate(key.toLowerCase(Locale.ROOT), display, cost, rewards));
            }
        }

        int pityTokens = Math.max(0, c.getInt("arcade.pity.tokens", 150));
        Rarity pityRarity = parseRarity(c.getString("arcade.pity.guarantees_rarity", "RARE"));
        int pityPerWeek = Math.max(0, c.getInt("arcade.pity.per_week", 1));

        List<Prize> prizes = new ArrayList<>();
        java.util.Set<String> seenPrizes = new java.util.HashSet<>();
        for (Map<?, ?> row : c.getMapList("arcade.prizes")) {
            Prize prize = readPrize(row, pityTokens, pityPerWeek);
            if (prize == null) {
                continue;
            }
            if (!seenPrizes.add(prize.id().toLowerCase(Locale.ROOT))) {
                log.warning("Arcade prize id '" + prize.id() + "' is used twice — the second row is skipped.");
                continue;
            }
            prizes.add(prize);
        }
        prizes = mergeCollectors(prizes, log::warning);
        boolean collectorsOnSale = c.getBoolean("arcade.collectors.on_sale", true);
        boolean collectorsGifting = c.getBoolean("arcade.collectors.gifting", true);
        KeeperSwitches keepers = keeperSwitches(c, log::warning);

        Lotto lotto = lotto(c, log::warning);
        // The ticket isn't clamped like the games of chance (RtpLimits): say so when its return is outside
        // the house's band; at 100% or more it is closed (ArcadeService.ticketClosed).
        String ticket = com.dierks.homecraft.arcade.ArcadeService.ticketWarning(lotto);
        if (ticket != null) {
            log.warning(ticket);
        }

        Map<Rarity, Integer> tradeIn = new java.util.EnumMap<>(Rarity.class);
        int[] tradeDefaults = {3, 5, 12, 25, 50};
        for (Rarity r : Rarity.values()) {
            tradeIn.put(r, Math.max(0, c.getInt("arcade.trade_in." + r.name(), tradeDefaults[r.ordinal()])));
        }

        BlockDef block = blockDef(c, "arcade.block", Material.JUKEBOX, "&5Arcade Machine");

        Map<String, BlockDef> machines = new LinkedHashMap<>();
        machines.put("crate", blockDef(c, "arcade.machines.crate", Material.CHEST, "&6Crate Machine"));
        machines.put("scratch", blockDef(c, "arcade.machines.scratch", Material.CARTOGRAPHY_TABLE, "&aScratch-Ticket Booth"));
        machines.put("pity", blockDef(c, "arcade.machines.pity", Material.ENCHANTING_TABLE, "&bPity Exchange"));
        machines.put("counter", blockDef(c, "arcade.machines.counter", Material.LECTERN, "&eToken Counter"));

        return new Arcade(enabled, streakEnabled, streakRewards, ptEnabled, minsPerToken,
                crates, prizes, pityTokens, pityRarity, pityPerWeek,
                lotto, tradeIn, block, machines, collectorsOnSale, collectorsGifting, keepers);
    }

    /**
     * {@code arcade.keepers}: {@code on_sale} (default true), one {@code looks.<id>} per shipped Keeper ({@code default}
     * or {@code fallback}; anything else reads {@code default}, with one WARN) and {@code marks} ({@code on} or
     * {@code off}; YAML reads a bare on/off as true/false, and both are taken; anything else reads on, with one WARN).
     * Static, with the warnings handed to {@code warn}, so a test reads it exactly as the load does.
     */
    public static KeeperSwitches keeperSwitches(org.bukkit.configuration.ConfigurationSection c,
                                                java.util.function.Consumer<String> warn) {
        java.util.function.Consumer<String> warning = warn != null ? warn : line -> { };
        boolean onSale = c.getBoolean("arcade.keepers.on_sale", true);
        Map<String, String> looks = new LinkedHashMap<>();
        for (String id : com.dierks.homecraft.arcade.Keepers.SHIPPED_IDS) {
            String path = "arcade.keepers.looks." + id;
            Object raw = c.get(path);
            com.dierks.homecraft.arcade.Keepers.Variant v = raw == null
                    ? com.dierks.homecraft.arcade.Keepers.Variant.DEFAULT
                    : com.dierks.homecraft.arcade.Keepers.Variant.parse(String.valueOf(raw));
            if (v == null) {
                warning.accept(path + " is '" + raw + "' - use default or fallback. Using default.");
                v = com.dierks.homecraft.arcade.Keepers.Variant.DEFAULT;
            }
            looks.put(id.toLowerCase(Locale.ROOT), v.key());
        }
        Object rawMarks = c.get("arcade.keepers.marks");
        boolean marks = true;
        if (rawMarks instanceof Boolean b) {
            marks = b;
        } else if (rawMarks != null) {
            String m = String.valueOf(rawMarks).trim().toLowerCase(Locale.ROOT);
            if (m.equals("off") || m.equals("false") || m.equals("no")) {
                marks = false;
            } else if (!m.equals("on") && !m.equals("true") && !m.equals("yes")) {
                warning.accept("arcade.keepers.marks is '" + rawMarks + "' - use on or off. Using on.");
            }
        }
        return new KeeperSwitches(onSale, looks, marks);
    }

    /**
     * {@code arcade.lotto} as the plugin plays it: the ticket's price, its weighted prizes and the jackpot,
     * read and clamped here only. Static so config revision 20 can work out the return of a ticket it is
     * deciding about exactly as it will be read ({@code EconomyMigration}).
     *
     * @param warn gets one line per prize row skipped; may be {@code null}
     */
    public static Lotto lotto(ConfigurationSection c, java.util.function.Consumer<String> warn) {
        int ticketTokens = Math.max(1, c.getInt("arcade.lotto.ticket_tokens", 10));
        Jackpot jackpot = new Jackpot(
                Math.max(0, c.getInt("arcade.lotto.jackpot.seed", 50)),
                Math.max(0, c.getInt("arcade.lotto.jackpot.per_ticket", 1)),
                Math.max(0, c.getInt("arcade.lotto.jackpot.cap", 1000)));
        return new Lotto(ticketTokens, lottoPayouts(c.getMapList("arcade.lotto.payouts"), warn), jackpot);
    }

    /** {@code arcade.lotto.payouts}' rows as prizes ({@link #lotto}); {@code warn} may be {@code null}. */
    public static List<LottoPayout> lottoPayouts(List<? extends Map<?, ?>> rows,
                                                 java.util.function.Consumer<String> warn) {
        List<LottoPayout> payouts = new ArrayList<>();
        for (Map<?, ?> row : rows) {
            double weight = Math.max(0.0001, number(row.get("weight"), 1));
            if (Boolean.TRUE.equals(row.get("jackpot"))) {
                payouts.add(new LottoPayout(0, true, weight));
            } else if (row.get("tokens") != null) {
                payouts.add(new LottoPayout((int) Math.max(0, number(row.get("tokens"), 0)), false, weight));
            } else if (warn != null) {
                warn.accept("A Scratch Ticket payout has neither tokens: nor jackpot: true — skipped. (Money "
                        + "payouts were removed: the ticket costs and pays tokens now.)");
            }
        }
        return payouts;
    }

    /** {@code arcade.icons}: key → {texture, material}. A bad material falls back per button. */
    private Map<String, Icon> readArcadeIcons(FileConfiguration c) {
        Map<String, Icon> out = new LinkedHashMap<>();
        ConfigurationSection sec = c.getConfigurationSection("arcade.icons");
        if (sec == null) {
            return out;
        }
        for (String key : sec.getKeys(false)) {
            String texture = sec.getString(key + ".texture", "");
            String mat = sec.getString(key + ".material", null);
            Material m = mat == null ? null : Material.matchMaterial(mat.trim().toUpperCase(Locale.ROOT));
            if (mat != null && (m == null || !m.isItem())) {
                log.warning("arcade.icons." + key + ".material '" + mat + "' is not an item — using the default.");
                m = null;
            }
            out.put(key.toLowerCase(Locale.ROOT), new Icon(texture == null ? "" : texture.trim(), m));
        }
        return out;
    }

    /**
     * The Prize Counter's rows: the plugin's own Keepers ({@code arcade.Keepers}) first, then its collectors
     * ({@code arcade.Collectors}), so they are the first tiles on their tabs, then the config rows, minus any
     * that takes a Keeper's id ({@code keeper_...}), a collector's (or a candy one) — one warning each. The
     * Keepers and the collectors are always merged, whatever {@code arcade.collectors.on_sale} says, so an owned
     * one always resolves.
     */
    public static List<Prize> mergeCollectors(List<Prize> configRows, java.util.function.Consumer<String> warn) {
        List<Prize> merged = new ArrayList<>(com.dierks.homecraft.arcade.Keepers.ROWS);
        merged.addAll(com.dierks.homecraft.arcade.Collectors.ROWS);
        for (Prize p : configRows) {
            String skipped = com.dierks.homecraft.arcade.Keepers.reserved(p.id())
                    ? com.dierks.homecraft.arcade.Keepers.skipWarning(p.id())
                    : com.dierks.homecraft.arcade.Collectors.reserved(p.id())
                    ? com.dierks.homecraft.arcade.Collectors.skipWarning(p.id()) : null;
            if (skipped != null) {
                if (warn != null) {
                    warn.accept(skipped);
                }
                continue;
            }
            if (warn != null && p.type() == PrizeType.TRAIL
                    && com.dierks.homecraft.arcade.Keepers.reservedParticle(p.particle())) {
                warn.accept(com.dierks.homecraft.arcade.Keepers.reservedWarning(p.id(), p.particle()));
            }
            merged.add(p);
        }
        return List.copyOf(merged);
    }

    private Prize readPrize(Map<?, ?> row, int pityTokens, int pityPerWeek) {
        return readPrize(row, pityTokens, pityPerWeek, log::warning);
    }

    /**
     * Read one Prize Counter row. A row that names something that does not exist is skipped
     * with a warning rather than failing the load — the same convention the crate table uses,
     * so one bad row never costs an admin the whole Arcade. Static, with the warnings handed to
     * {@code warn}, so a test can read a row exactly as the load does.
     */
    public static Prize readPrize(Map<?, ?> row, int pityTokens, int pityPerWeek,
                                  java.util.function.Consumer<String> warn) {
        return readPrize(row, pityTokens, pityPerWeek, warn, Material::isItem, m -> m.isBlock() && !m.isAir());
    }

    /**
     * {@link #readPrize(Map, int, int, java.util.function.Consumer)} with the two material facts that need a running
     * server handed in: {@code item} (it can be held) and {@code block} (it can be placed). A test gives name rules.
     */
    static Prize readPrize(Map<?, ?> row, int pityTokens, int pityPerWeek, java.util.function.Consumer<String> warn,
                           java.util.function.Predicate<Material> item, java.util.function.Predicate<Material> block) {
        java.util.function.Consumer<String> warning = warn != null ? warn : line -> { };
        String id = str(row.get("id"), null);
        if (id == null || id.isBlank()) {
            warning.accept("Arcade prize row has no id: — skipped.");
            return null;
        }
        id = id.trim();
        String typeName = str(row.get("type"), "").trim().toUpperCase(Locale.ROOT);
        if (typeName.equals("NATIVE") && id.equalsIgnoreCase("quest_reroll")) {
            typeName = "QUEST_REROLL";
        }
        PrizeType type;
        try {
            type = PrizeType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            warning.accept("Arcade prize '" + id + "' has unknown type '" + row.get("type") + "' — skipped. Use boost, "
                    + "radar, lure, firework, trail, hat, ball, party, command, trophy, filament, block, pack, pity, "
                    + "trade_in, quest_reroll, home_slot or remote.");
            return null;
        }
        String display = str(row.get("display"), id);
        List<String> description = stringList(row.get("description"));
        boolean enabled = !(row.get("enabled") instanceof Boolean b) || b;

        List<Integer> costs = new ArrayList<>();
        if (row.get("costs") instanceof List<?> cl) {
            for (Object o : cl) {
                if (o instanceof Number n && n.intValue() > 0) {
                    costs.add(n.intValue());
                }
            }
        }
        int cost = (int) number(row.get("cost_tokens"), type == PrizeType.PITY ? pityTokens
                : costs.isEmpty() ? 0 : costs.get(0));
        if (cost <= 0 && type != PrizeType.TRADE_IN) {
            warning.accept("Arcade prize '" + id + "' costs " + cost + " tokens — a prize must cost "
                    + "something. Skipped.");
            return null;
        }

        PrizeLimit limit = null;
        if (row.get("limit") instanceof Map<?, ?> lm) {
            try {
                LimitPer per = LimitPer.valueOf(str(lm.get("per"), "DAY").trim().toUpperCase(Locale.ROOT));
                int count = (int) number(lm.get("count"), 1);
                if (count > 0) {
                    limit = new PrizeLimit(per, count);
                }
            } catch (IllegalArgumentException e) {
                warning.accept("Arcade prize '" + id + "' has a limit per '" + lm.get("per")
                        + "' — use DAY, WEEK, MONTH or LIFETIME. The limit is ignored.");
            }
        }
        if (type == PrizeType.PITY && limit == null && pityPerWeek > 0) {
            limit = new PrizeLimit(LimitPer.WEEK, pityPerWeek);
        }
        if (type == PrizeType.BALL) {
            limit = new PrizeLimit(LimitPer.LIFETIME, 1); // a ball is yours for good: one each, whatever the row says
        }

        PrizeTab tab = defaultTab(type);
        if (row.get("tab") != null) {
            PrizeTab named = null;
            try {
                named = PrizeTab.valueOf(str(row.get("tab"), "").trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                warning.accept("Arcade prize '" + id + "' names unknown tab '" + row.get("tab") + "' — shown under "
                        + tab + ". Tabs: BOOSTS, HUNT, COSMETICS, LOOKS, PERKS, TROPHIES, MINIS (KEEPERS holds "
                        + "only the plugin's own Keepers).");
            }
            if (named == PrizeTab.KEEPERS) {
                warning.accept("Arcade prize '" + id + "' names tab KEEPERS — that tab holds only the plugin's own "
                        + "Keepers, so it is shown under " + tab + ".");
            } else if (named != null) {
                tab = named;
            }
        }

        String texture = "";
        Material material = null;
        if (row.get("icon") instanceof Map<?, ?> im) {
            texture = str(im.get("texture"), "");
            String mat = str(im.get("material"), null);
            material = mat == null ? null : Material.matchMaterial(mat.trim().toUpperCase(Locale.ROOT));
            if (mat != null && material == null) {
                warning.accept("Arcade prize '" + id + "' icon material '" + mat + "' is not a material — using the default.");
            }
        }
        if (material == null || !item.test(material)) {
            material = defaultIcon(type);
        }
        Icon icon = new Icon(texture == null ? "" : texture.trim(), material);

        int amount = Math.max(1, (int) number(row.get("amount"), 8));
        org.bukkit.DyeColor color = parseDye(str(row.get("color"), null));
        String blockKey = null;
        String packId = null;
        String effect = null;
        int amplifier = 0;
        int minutes = 0;
        String particle = null;
        int days = 0;
        String headTexture = str(row.get("texture"), "");
        List<String> commands = List.of();
        List<String> requiresPlugins = stringList(row.get("requires_plugins"));
        String ownedIf = blankToNull(str(row.get("owned_if_permission"), null));
        String requiresPrize = blankToNull(str(row.get("requires_prize"), null));
        Material hatMaterial = null;
        int renewTokens = 0;
        Material ballLook = null;
        OnlyIf onlyIf = OnlyIf.ANY;
        int seconds = 0;
        int launchers = 0;

        if (row.get("renew_tokens") != null) {
            if (type == PrizeType.HAT) {
                renewTokens = Math.max(0, (int) number(row.get("renew_tokens"), 0));
            } else {
                // A trail's window opens after a crate's free day too, so a lower price there would be a discount
                // anyone could pull from a 15-token crate (SHOP-V2-SPEC §3.4).
                warning.accept("Arcade prize '" + id + "' has renew_tokens, but only a hat row can be bought again "
                        + "for less — ignored.");
            }
        }

        switch (type) {
            case BOOST -> {
                effect = str(row.get("effect"), null);
                if (effect == null || effect.isBlank()) {
                    warning.accept("Arcade prize '" + id + "' is a boost with no effect: — skipped.");
                    return null;
                }
                effect = effect.trim().toLowerCase(Locale.ROOT);
                amplifier = Math.max(0, (int) number(row.get("amplifier"), 0));
                minutes = Math.max(1, (int) number(row.get("minutes"), 10));
            }
            case TRAIL -> {
                particle = str(row.get("particle"), null);
                if (particle == null || particle.isBlank()) {
                    warning.accept("Arcade prize '" + id + "' is a trail with no particle: — skipped.");
                    return null;
                }
                particle = particle.trim().toUpperCase(Locale.ROOT);
                days = Math.max(1, (int) number(row.get("days"), 7));
            }
            case HAT -> {
                // Worn for `days` (90 unless the row says, at most a year), then bought again (SHOP-V2-SPEC §3).
                days = Math.min(365, Math.max(1, (int) number(row.get("days"), 90)));
                String mat = str(row.get("material"), null);
                if (mat != null) {
                    Material m = Material.matchMaterial(mat.trim().toUpperCase(Locale.ROOT));
                    if (m == Material.CREEPER_HEAD || m == Material.DRAGON_HEAD || m == Material.LEATHER_HELMET) {
                        hatMaterial = m;
                    } else {
                        warning.accept("Arcade prize '" + id + "' is a hat with material '" + mat + "' — use "
                                + "CREEPER_HEAD, DRAGON_HEAD or LEATHER_HELMET (a cap, with color:). Ignored.");
                    }
                }
            }
            case BALL -> {
                String look = str(row.get("look"), null);
                Material m = look == null ? null : Material.matchMaterial(look.trim().toUpperCase(Locale.ROOT));
                if (m == null || !block.test(m) || !item.test(m)) {
                    warning.accept("Arcade prize '" + id + "' is a golf ball whose look '" + look + "' is not a block "
                            + "— skipped. Use a block such as PINK_CONCRETE.");
                    return null;
                }
                ballLook = m;
            }
            case PARTY -> seconds = Math.min(30, Math.max(5, (int) number(row.get("seconds"), 10)));
            case FIREWORK -> {
                // 0.38.1: launchers (1-10 from 0.38.2) make it a Mega Firework Show, with its own length (45-90 s)
                launchers = fireworkLaunchers(id, row.get("launchers"), warning);
                seconds = launchers > 0 ? megaSeconds(id, row.get("seconds"), warning)
                        : fireworkSeconds(id, row.get("seconds"), warning);
            }
            case COMMAND -> {
                commands = stringList(row.get("commands"));
                if (commands.isEmpty()) {
                    commands = stringList(row.get("command"));
                }
                if (commands.isEmpty()) {
                    warning.accept("Arcade prize '" + id + "' is a command row with no commands: — skipped.");
                    return null;
                }
                String when = str(row.get("only_if"), null);
                if (when != null) {
                    try {
                        onlyIf = OnlyIf.valueOf(when.trim().toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        warning.accept("Arcade prize '" + id + "' has only_if '" + when + "' — use night or rain. "
                                + "Ignored.");
                    }
                }
            }
            case BLOCK -> {
                String key = str(row.get("block"), null);
                com.dierks.homecraft.block.CustomBlockType bt = parseBlockType(key);
                if (bt == null) {
                    warning.accept("Arcade prize '" + id + "' names unknown block '" + key
                            + "' — skipped. Valid: display_case, pallet, vending, mailbox, printer, pc, arcade, "
                            + "firework_launcher.");
                    return null;
                }
                blockKey = bt.name();
                amount = 1;
            }
            case PACK -> {
                String pack = str(row.get("pack"), null);
                if (pack == null || pack.isBlank()) {
                    warning.accept("Arcade prize '" + id + "' needs a pack: id — skipped.");
                    return null;
                }
                packId = pack.trim();
                amount = 1;
            }
            default -> {
                // radar, lure, trophy, filament, pity, trade_in, quest_reroll, home_slot, remote: nothing more
            }
        }
        if (row.get("launchers") != null && type != PrizeType.FIREWORK) {
            warning.accept("Arcade prize '" + id + "' has launchers, but only a firework row fires from Firework "
                    + "Launchers - ignored.");
        }
        // a config row is never a Keeper (arcade.Keepers): the merge skips any that takes a keeper_ id
        PrizeExtra extra = new PrizeExtra(hatMaterial, renewTokens, ballLook, onlyIf, seconds, null, launchers);
        return new Prize(id, tab, display, description, Math.max(0, cost), icon, type, enabled, limit,
                amount, color, blockKey, packId, effect, amplifier, minutes, particle, days,
                headTexture == null ? "" : headTexture.trim(), commands, requiresPlugins, ownedIf, requiresPrize,
                List.copyOf(costs), null, extra);
    }

    /**
     * A firework row's {@code seconds} (0.38.1): how long its show lasts, 3 (the Firework Show's) when the row doesn't
     * say, at most 30 ({@code FireworkShow.SHORT_SECONDS}, {@code MAX_SECONDS}). Anything that isn't a whole number of
     * seconds in that range is brought into it, with one WARN.
     */
    static int fireworkSeconds(String id, Object raw, java.util.function.Consumer<String> warning) {
        int min = com.dierks.homecraft.arcade.FireworkShow.SHORT_SECONDS;
        int max = com.dierks.homecraft.arcade.FireworkShow.MAX_SECONDS;
        return wholeIn(id, "seconds", raw, min, max, min, "a firework show lasts " + min + " to " + max + " seconds",
                warning);
    }

    /**
     * A Mega Firework Show row's {@code seconds} (0.38.1, a firework row with {@code launchers}): 60 when the row
     * doesn't say, 45 to 90 ({@code MegaShow.MIN_SECONDS}, {@code MAX_SECONDS}): a minute is the show the owner asked
     * for, and every other firework row keeps its own 3-30. Brought into range with one WARN, as
     * {@link #fireworkSeconds}.
     */
    static int megaSeconds(String id, Object raw, java.util.function.Consumer<String> warning) {
        int min = com.dierks.homecraft.arcade.MegaShow.MIN_SECONDS;
        int max = com.dierks.homecraft.arcade.MegaShow.MAX_SECONDS;
        return wholeIn(id, "seconds", raw, min, max, com.dierks.homecraft.arcade.MegaShow.DEFAULT_SECONDS,
                "a Mega Firework Show lasts " + min + " to " + max + " seconds", warning);
    }

    /**
     * A firework row's {@code launchers} (0.38.1): how many Firework Launchers its Mega show fires from, 0 (a show
     * around the player, every row before 0.38.1) to {@code MegaShow.MAX_LAUNCHERS} (10 from 0.38.2: the Ultimate
     * Firework Show's). Brought into range with one WARN.
     */
    static int fireworkLaunchers(String id, Object raw, java.util.function.Consumer<String> warning) {
        if (raw == null) {
            return 0;
        }
        int max = com.dierks.homecraft.arcade.MegaShow.MAX_LAUNCHERS;
        return wholeIn(id, "launchers", raw, 0, max, 0, "a Mega Firework Show fires from 1 to " + max
                + " Firework Launchers (0 = a show around the player)", warning);
    }

    /**
     * A whole number in {@code min}-{@code max} from a row's {@code key}: {@code dflt} when the row doesn't say, and
     * anything else (not a number, out of range, not whole) brought into range with one WARN saying {@code rule}.
     */
    private static int wholeIn(String id, String key, Object raw, int min, int max, int dflt, String rule,
                               java.util.function.Consumer<String> warning) {
        if (raw == null) {
            return dflt;
        }
        double n = number(raw, Double.NaN);
        int v = Double.isNaN(n) ? dflt : (int) Math.max(min, Math.min(max, n));
        if (Double.isNaN(n) || v != n) {
            warning.accept("Arcade prize '" + id + "' has " + key + " '" + raw + "' - " + rule + ". Using " + v + ".");
        }
        return v;
    }

    private static PrizeTab defaultTab(PrizeType type) {
        return switch (type) {
            case BOOST, QUEST_REROLL -> PrizeTab.BOOSTS;
            case RADAR, LURE -> PrizeTab.HUNT;
            case FIREWORK, TRAIL, PARTY, REMOTE -> PrizeTab.COSMETICS;
            case HAT, BALL -> PrizeTab.LOOKS;
            case COMMAND, HOME_SLOT -> PrizeTab.PERKS;
            case TROPHY -> PrizeTab.TROPHIES;
            case FILAMENT, BLOCK, PACK, PITY, TRADE_IN -> PrizeTab.MINIS;
        };
    }

    /** A distinct, colourful plain item per type, so the counter reads with no textures at all. */
    private static Material defaultIcon(PrizeType type) {
        return switch (type) {
            case BOOST -> Material.SUGAR;
            case QUEST_REROLL -> Material.WRITABLE_BOOK;
            case RADAR -> Material.COMPASS;
            case LURE -> Material.HEART_OF_THE_SEA;
            case FIREWORK -> Material.FIREWORK_ROCKET;
            case TRAIL -> Material.BLAZE_POWDER;
            case HAT -> Material.LEATHER_HELMET;
            case BALL -> Material.WHITE_CONCRETE;
            case PARTY -> Material.CAKE;
            case COMMAND -> Material.NAME_TAG;
            case HOME_SLOT -> Material.RED_BED;
            case TROPHY -> Material.GOLD_BLOCK;
            case FILAMENT -> Material.WHITE_DYE;
            case BLOCK -> Material.CHEST;
            case PACK -> Material.PAPER;
            case PITY -> Material.NETHER_STAR;
            case TRADE_IN -> Material.HOPPER;
            case REMOTE -> Material.RECOVERY_COMPASS;
        };
    }

    /** A config value that may be one string or a list of them. */
    private static List<String> stringList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    out.add(String.valueOf(o));
                }
            }
        } else if (raw != null && !String.valueOf(raw).isBlank()) {
            out.add(String.valueOf(raw));
        }
        return out;
    }

    /** A {@code block:} name from a prize row, tolerant of the short names the GUI uses. */
    private static com.dierks.homecraft.block.CustomBlockType parseBlockType(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String k = key.trim().toUpperCase(Locale.ROOT);
        switch (k) {
            case "VENDING" -> k = "MINI_VENDING_MACHINE";
            case "WORKBENCH" -> k = "MINI_WORKBENCH";
            default -> {
                // already an enum name
            }
        }
        try {
            return com.dierks.homecraft.block.CustomBlockType.valueOf(k);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private CrateReward readReward(Map<?, ?> row) {
        String type = str(row.get("type"), "").toLowerCase(Locale.ROOT);
        double weight = Math.max(0.0001, number(row.get("weight"), 1));
        switch (type) {
            case "money", "item" -> {
                log.warning("Arcade crate reward of type '" + type + "' is not allowed — tokens must never "
                        + "become money or sellable items (§11). Use card, mini, pack, filament, tokens, prize or "
                        + "trail. Skipped.");
                return null;
            }
            case "card", "mini" -> {
                String mini = str(row.get("mini"), str(row.get("card"), null));
                String tag = str(row.get("tag"), null);
                boolean hasMini = mini != null && !mini.isBlank();
                boolean hasTag = tag != null && !tag.isBlank();
                if (!hasMini && !hasTag) {
                    log.warning("Arcade crate '" + type + "' reward needs a mini: id or a tag: — skipped.");
                    return null;
                }
                return new CrateReward(type.equals("mini") ? RewardType.MINI : RewardType.CARD,
                        hasMini ? com.dierks.homecraft.mini.MiniIds.slug(mini) : null,
                        hasTag ? tag.trim().toLowerCase(Locale.ROOT) : null, null, 1, null, weight);
            }
            case "pack" -> {
                String pack = str(row.get("pack"), null);
                if (pack == null || pack.isBlank()) {
                    log.warning("Arcade crate 'pack' reward needs a pack: id — skipped.");
                    return null;
                }
                return new CrateReward(RewardType.PACK, null, null, pack.trim(), 1, null, weight);
            }
            case "filament" -> {
                int amt = Math.max(1, (int) number(row.get("amount"), 1));
                org.bukkit.DyeColor color = parseDye(str(row.get("color"), null));
                return new CrateReward(RewardType.FILAMENT, null, null, null, amt, color, weight);
            }
            case "tokens" -> {
                int amt = Math.max(1, (int) number(row.get("amount"), 1));
                return new CrateReward(RewardType.TOKENS, null, null, null, amt, null, weight);
            }
            case "prize" -> {
                List<String> ids = stringList(row.get("prize"));
                if (ids.isEmpty()) {
                    log.warning("Arcade crate 'prize' reward needs prize: <id> or prize: [id, id] — skipped.");
                    return null;
                }
                return new CrateReward(RewardType.PRIZE, null, null, null, 1, null, weight, ids, 0);
            }
            case "trail" -> {
                // trail: <id> or [ids]; none = any trail on the counter. days overrides the row's.
                List<String> ids = stringList(row.get("trail"));
                int days = Math.max(1, (int) number(row.get("days"), 1));
                return new CrateReward(RewardType.TRAIL, null, null, null, 1, null, weight, ids, days);
            }
            default -> {
                log.warning("Arcade crate reward has unknown type '" + type + "' — skipped.");
                return null;
            }
        }
    }

    private Rarity parseRarity(String s) {
        try {
            return Rarity.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return Rarity.RARE;
        }
    }

    private Map<com.dierks.homecraft.block.CustomBlockType, String> readSkins(FileConfiguration c) {
        Map<com.dierks.homecraft.block.CustomBlockType, String> map =
                new EnumMap<>(com.dierks.homecraft.block.CustomBlockType.class);
        Map<String, String> namedSkinsEarly = new LinkedHashMap<>();
        ConfigurationSection sec = c.getConfigurationSection("skins");
        if (sec == null) {
            this.namedSkins = namedSkinsEarly;
            return map;
        }
        putSkin(map, sec, "pc", com.dierks.homecraft.block.CustomBlockType.PC);
        putSkin(map, sec, "workbench", com.dierks.homecraft.block.CustomBlockType.MINI_WORKBENCH);
        putSkin(map, sec, "printer", com.dierks.homecraft.block.CustomBlockType.PRINTER);
        // Two-tall Vending Machine: the lower head IS the block (legacy key: vending).
        putSkin(map, sec, sec.contains("vending_lower") ? "vending_lower" : "vending",
                com.dierks.homecraft.block.CustomBlockType.MINI_VENDING_MACHINE);
        // Display Case pedestal styles: a per-variant map (legacy single string = plain).
        ConfigurationSection dc = sec.getConfigurationSection("display_case");
        if (dc != null) {
            for (com.dierks.homecraft.block.DisplayCaseVariant v : com.dierks.homecraft.block.DisplayCaseVariant.values()) {
                String val = dc.getString(v.key(), "");
                if (val != null && !val.isBlank()) {
                    namedSkinsEarly.put("display_case." + v.key(), val.trim());
                }
            }
        } else {
            String legacy = sec.getString("display_case", "");
            if (legacy != null && !legacy.isBlank()) {
                namedSkinsEarly.put("display_case.plain", legacy.trim());
            }
        }
        String plainCase = namedSkinsEarly.get("display_case.plain");
        if (plainCase != null) {
            map.put(com.dierks.homecraft.block.CustomBlockType.DISPLAY_CASE, plainCase);
        }
        putSkin(map, sec, "auction", com.dierks.homecraft.block.CustomBlockType.AUCTION_HOUSE);
        // Two-state Pallet: the item + an empty placed Pallet wear pallet_empty (legacy key: pallet).
        putSkin(map, sec, sec.contains("pallet_empty") ? "pallet_empty" : "pallet",
                com.dierks.homecraft.block.CustomBlockType.PALLET);
        putSkin(map, sec, "arcade", com.dierks.homecraft.block.CustomBlockType.ARCADE);
        putSkin(map, sec, "crate_machine", com.dierks.homecraft.block.CustomBlockType.CRATE_MACHINE);
        putSkin(map, sec, "scratch_booth", com.dierks.homecraft.block.CustomBlockType.SCRATCH_BOOTH);
        putSkin(map, sec, "pity_kiosk", com.dierks.homecraft.block.CustomBlockType.PITY_KIOSK);
        putSkin(map, sec, "token_counter", com.dierks.homecraft.block.CustomBlockType.TOKEN_COUNTER);
        putSkin(map, sec, "sound_muffler", com.dierks.homecraft.block.CustomBlockType.SOUND_MUFFLER);
        putSkin(map, sec, "firework_launcher", com.dierks.homecraft.block.CustomBlockType.FIREWORK_LAUNCHER);

        // Named slots: the Pallet's loaded state, the Vending Machine's top half, and
        // one skin per Mailbox colour. A legacy single-string `mailbox:` counts as wood.
        Map<String, String> named = new LinkedHashMap<>(namedSkinsEarly);
        putNamed(named, sec, "pallet_used");
        putNamed(named, sec, "vending_upper");
        ConfigurationSection mb = sec.getConfigurationSection("mailbox");
        if (mb != null) {
            for (com.dierks.homecraft.block.MailboxVariant v : com.dierks.homecraft.block.MailboxVariant.values()) {
                String val = mb.getString(v.key(), "");
                if (val != null && !val.isBlank()) {
                    named.put("mailbox." + v.key(), val.trim());
                }
            }
        } else {
            String legacy = sec.getString("mailbox", "");
            if (legacy != null && !legacy.isBlank()) {
                named.put("mailbox.wood", legacy.trim());
            }
        }
        named.putAll(readCourierPackageSkins(sec));
        // The base MAILBOX skin slot is the wood variant (used by items.of(MAILBOX)).
        String wood = named.get("mailbox.wood");
        if (wood != null) {
            map.put(com.dierks.homecraft.block.CustomBlockType.MAILBOX, wood);
        }
        this.namedSkins = named;
        return map;
    }

    /**
     * The courier crate textures, one per distance band, as {@code courier_package.<band>}.
     *
     * <p>Its own method, and package-visible, because it is the slot that was silently missed:
     * config.yml shipped three crate textures under {@code skins.courier_package}, nothing here
     * ever read them, and so every package handed to a courier was a blank head — Steve's face,
     * carried the whole delivery. A test pins the section to the loader now.
     *
     * <p>A single string in place of the section ({@code courier_package: "<value>"}) textures
     * every band with it, matching how a legacy {@code mailbox:} counts as wood.
     */
    static Map<String, String> readCourierPackageSkins(ConfigurationSection skins) {
        Map<String, String> named = new LinkedHashMap<>();
        if (skins == null) {
            return named;
        }
        ConfigurationSection sec = skins.getConfigurationSection("courier_package");
        if (sec != null) {
            for (com.dierks.homecraft.courier.CourierJob.Band band
                    : com.dierks.homecraft.courier.CourierJob.Band.values()) {
                String val = sec.getString(band.configKey(), "");
                if (val != null && !val.isBlank()) {
                    named.put("courier_package." + band.configKey(), val.trim());
                }
            }
            return named;
        }
        String legacy = skins.getString("courier_package", "");
        if (legacy != null && !legacy.isBlank()) {
            for (com.dierks.homecraft.courier.CourierJob.Band band
                    : com.dierks.homecraft.courier.CourierJob.Band.values()) {
                named.put("courier_package." + band.configKey(), legacy.trim());
            }
        }
        return named;
    }

    private void putNamed(Map<String, String> map, ConfigurationSection sec, String key) {
        String v = sec.getString(key, "");
        if (v != null && !v.isBlank()) {
            map.put(key, v.trim());
        }
    }

    /**
     * Read the {@code recipes:} section: a flat entry ({@code pc:}) has {@code shape}
     * directly; a grouped entry ({@code mailbox:}) holds one sub-entry per variant,
     * keyed {@code mailbox.<variant>}. Entries with an empty shape are kept (so the
     * loader can report them) but never registered.
     */
    private Map<String, BlockRecipe> readRecipes(FileConfiguration c) {
        Map<String, BlockRecipe> out = new LinkedHashMap<>();
        ConfigurationSection sec = c.getConfigurationSection("recipes");
        if (sec == null) {
            return out;
        }
        for (String key : sec.getKeys(false)) {
            ConfigurationSection entry = sec.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            if (key.equalsIgnoreCase("filament")) {
                this.filamentRecipe = readFilamentRecipe(entry);
                continue;
            }
            if (entry.contains("shape")) {
                out.put(key, readBlockRecipe(c, key, "recipes." + key));
            } else {
                for (String sub : entry.getKeys(false)) {
                    if (entry.getConfigurationSection(sub) != null) {
                        String full = key + "." + sub;
                        out.put(full, readBlockRecipe(c, full, "recipes." + full));
                    }
                }
            }
        }
        return out;
    }

    /** {@code recipes.filament}: shape + symbol map kept as raw names (one is the {@code <dye>} placeholder). */
    private FilamentRecipe readFilamentRecipe(ConfigurationSection sec) {
        boolean enabled = sec.getBoolean("enabled", true);
        List<String> shape = new ArrayList<>(sec.getStringList("shape"));
        Map<Character, String> ing = new LinkedHashMap<>();
        ConfigurationSection is = sec.getConfigurationSection("ingredients");
        if (is != null) {
            for (String k : is.getKeys(false)) {
                if (!k.isEmpty()) {
                    ing.put(k.charAt(0), is.getString(k, ""));
                }
            }
        }
        int output = Math.max(1, sec.getInt("output", 3));
        return new FilamentRecipe(enabled, shape, ing, output);
    }

    private BlockRecipe readBlockRecipe(FileConfiguration c, String key, String path) {
        List<String> shape = new ArrayList<>(c.getStringList(path + ".shape"));
        if (shape.size() > 3) {
            log.warning("Recipe " + path + " has more than 3 rows; extra rows ignored.");
            shape = new ArrayList<>(shape.subList(0, 3));
        }
        for (int i = 0; i < shape.size(); i++) {
            String row = shape.get(i);
            if (row.length() > 3) {
                log.warning("Recipe " + path + " row " + (i + 1) + " is wider than 3; truncated.");
                shape.set(i, row.substring(0, 3));
            }
        }
        Map<Character, RecipeChoice> ing = readSymbolMap(c, path + ".ingredients");
        // Every non-space symbol in the shape must resolve, or the recipe is disabled.
        for (String row : shape) {
            for (char sym : row.toCharArray()) {
                if (sym != ' ' && !ing.containsKey(sym)) {
                    log.warning("Recipe " + path + " uses symbol '" + sym
                            + "' with no ingredient; recipe disabled.");
                    return new BlockRecipe(key, List.of(), Map.of());
                }
            }
        }
        return new BlockRecipe(key, List.copyOf(shape), ing);
    }

    private void putSkin(Map<com.dierks.homecraft.block.CustomBlockType, String> map,
                         ConfigurationSection sec, String key,
                         com.dierks.homecraft.block.CustomBlockType type) {
        String v = sec.getString(key, "");
        if (v != null && !v.isBlank()) {
            map.put(type, v.trim());
        }
    }

    private WebDashboard readWebDashboard(FileConfiguration c) {
        String feedToken = c.getString("web.dashboard.feed_token", "");
        return new WebDashboard(
                c.getBoolean("web.dashboard.enabled", true),
                c.getString("web.dashboard.bind", "0.0.0.0"),
                c.getInt("web.dashboard.port", 8080),
                Math.max(2, c.getInt("web.dashboard.refresh_seconds", 30)),
                c.getString("web.dashboard.title", "Crate Market"),
                feedToken == null ? "" : feedToken.trim(),
                c.getBoolean("web.dashboard.lan_skips_token", false));
    }

    private Marketplace readMarketplace(FileConfiguration c) {
        BlockDef mailbox = blockDef(c, "marketplace.mailbox_block", Material.BARREL, "&eMailbox");
        BlockDef pallet = blockDef(c, "marketplace.pallet_block", Material.CHEST, "&6Pallet");
        double commission = c.getDouble("marketplace.fee.commission_percent", 5.0);
        double storageFee = c.getDouble("marketplace.fee.daily_storage_fee", 0.0);

        List<String> departments = c.getStringList("marketplace.departments");
        if (departments.isEmpty()) {
            departments = List.of("Blocks", "Materials", "Food", "Tools", "Combat", "Redstone", "Collectibles", "Misc");
        }

        Map<String, String> overrides = new LinkedHashMap<>();
        ConfigurationSection ov = c.getConfigurationSection("marketplace.category_overrides");
        if (ov != null) {
            for (String key : ov.getKeys(false)) {
                overrides.put(key.trim().toUpperCase(), ov.getString(key));
            }
        }

        Set<Material> banned = new HashSet<>();
        List<String> banStrings = c.getStringList("marketplace.ban_list");
        if (banStrings.isEmpty()) {
            banStrings = List.of("BEDROCK", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
                    "COMMAND_BLOCK_MINECART", "BARRIER", "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW",
                    "LIGHT", "DEBUG_STICK", "KNOWLEDGE_BOOK", "BEDROCK");
        }
        for (String s : banStrings) {
            Material m = Material.matchMaterial(s.trim().toUpperCase());
            if (m != null) {
                banned.add(m);
            }
        }
        // Spawn eggs are always banned (can't be listed).
        for (Material m : Material.values()) {
            if (m.name().endsWith("_SPAWN_EGG")) {
                banned.add(m);
            }
        }

        boolean requireLand = c.getBoolean("marketplace.require_protected_land", true);
        return new Marketplace(mailbox, pallet, Math.max(0, commission), Math.max(0, storageFee),
                departments, overrides, banned, requireLand);
    }

    private Loot.MiniLoot readMiniLoot(FileConfiguration c) {
        List<Loot.LootList> lists = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList("minis.loot.lists")) {
            String id = str(row.get("id"), null);
            if (id == null || id.isBlank()) {
                continue;
            }
            List<Loot.LootEntry> entries = new ArrayList<>();
            if (row.get("entries") instanceof List<?> es) {
                for (Object o : es) {
                    if (o instanceof Map<?, ?> em) {
                        String mini = str(em.get("mini"), null);
                        if (mini == null || mini.isBlank()) {
                            continue;
                        }
                        entries.add(new Loot.LootEntry(mini, Math.max(0.0001, number(em.get("weight"), 1))));
                    }
                }
            }
            lists.add(new Loot.LootList(id, entries));
        }
        List<Loot.LootSource> sources = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList("minis.loot.sources")) {
            String listId = str(row.get("list"), null);
            String tag = str(row.get("tag"), null);
            boolean hasList = listId != null && !listId.isBlank();
            boolean hasTag = tag != null && !tag.isBlank();
            if (!hasList && !hasTag) {
                continue;
            }
            Loot.Trigger t = Loot.Trigger.parse(str(row.get("trigger"), "BLOCK_BREAK"));
            String match = str(row.get("match"), "*");
            double chance = row.get("chance_percent") != null
                    ? number(row.get("chance_percent"), 0)
                    : number(row.get("chance"), 0);
            Map<com.dierks.homecraft.mini.Grade, Double> grades = null;
            if (row.get("grades") instanceof Map<?, ?> gm && !gm.isEmpty()) {
                grades = new EnumMap<>(com.dierks.homecraft.mini.Grade.class);
                for (Map.Entry<?, ?> en : gm.entrySet()) {
                    com.dierks.homecraft.mini.Grade g = com.dierks.homecraft.mini.Grade.parse(String.valueOf(en.getKey()));
                    grades.merge(g, Math.max(0, number(en.getValue(), 0)), Double::sum);
                }
            }
            Double shiny = row.get("shiny_percent") != null ? Math.max(0, number(row.get("shiny_percent"), 0)) : null;
            sources.add(new Loot.LootSource(t, match, hasList ? listId : null,
                    hasTag ? tag.trim().toLowerCase(Locale.ROOT) : null, Math.max(0, chance), grades, shiny));
        }

        Map<Rarity, Double> rarityWeights = Loot.MiniLoot.defaultRarityWeights();
        ConfigurationSection rw = c.getConfigurationSection("minis.loot.rarity_weights");
        if (rw != null) {
            for (String key : rw.getKeys(false)) {
                try {
                    rarityWeights.put(Rarity.valueOf(key.trim().toUpperCase(Locale.ROOT)), Math.max(0, rw.getDouble(key)));
                } catch (IllegalArgumentException ex) {
                    log.warning("Unknown rarity '" + key + "' in minis.loot.rarity_weights — ignored.");
                }
            }
        }
        double shinyPercent = Math.max(0, c.getDouble("minis.loot.shiny_percent", 5.0));
        int minDistance = Math.max(4, c.getInt("minis.loot.natural.min_distance", 48));
        Loot.WildEffects wfx = new Loot.WildEffects(
                Math.max(0, c.getDouble("minis.loot.natural.effects.radius", Loot.WildEffects.DEFAULT.radius())),
                blankToNull(c.getString("minis.loot.natural.effects.particle", Loot.WildEffects.DEFAULT.particle())),
                Math.max(0, c.getInt("minis.loot.natural.effects.count", Loot.WildEffects.DEFAULT.count())),
                Math.max(1, c.getInt("minis.loot.natural.effects.interval_ticks", Loot.WildEffects.DEFAULT.intervalTicks())),
                Math.max(0, Math.min(15, c.getInt("minis.loot.natural.effects.light", Loot.WildEffects.DEFAULT.light()))));
        Loot.Beam beam = new Loot.Beam(
                Math.max(0, Math.min(128, c.getInt("minis.loot.natural.beam.height", Loot.Beam.DEFAULT.height()))),
                Math.max(1, c.getInt("minis.loot.natural.beam.interval_ticks", Loot.Beam.DEFAULT.intervalTicks())));
        Loot.Natural natural = new Loot.Natural(
                Math.max(200, c.getInt("minis.loot.natural.interval_ticks", 24000)),
                Math.max(1, c.getInt("minis.loot.natural.despawn_minutes", 5)),
                minDistance,
                // A max below the min would make every band empty and no Mini would ever land.
                Math.max(minDistance + 8, c.getInt("minis.loot.natural.max_distance", 96)),
                Math.max(0, c.getInt("minis.loot.natural.player_cooldown_minutes", 90)),
                Math.max(0, c.getInt("minis.loot.natural.max_live", 1)),
                wfx, beam, readHints(c));
        return new Loot.MiniLoot(lists, sources, rarityWeights, shinyPercent, natural);
    }

    /**
     * {@code minis.loot.natural.hints}: the escalating hint stages, sorted by {@code at_percent}.
     * A malformed row is skipped; no list at all falls back to the shipped four.
     */
    private List<Loot.Hint> readHints(FileConfiguration c) {
        List<Map<?, ?>> rows = c.getMapList("minis.loot.natural.hints");
        if (rows.isEmpty()) {
            return Loot.Hint.defaults();
        }
        List<Loot.Hint> out = new ArrayList<>();
        for (Map<?, ?> row : rows) {
            Object at = row.get("at_percent");
            if (!(at instanceof Number n)) {
                log.warning("A minis.loot.natural.hints row has no at_percent — skipped.");
                continue;
            }
            boolean enabled = !(row.get("enabled") instanceof Boolean b) || b;
            out.add(new Loot.Hint(Math.max(0, Math.min(100, n.intValue())), enabled, str(row.get("text"), "")));
        }
        out.sort(java.util.Comparator.comparingInt(Loot.Hint::atPercent));
        return out;
    }

    /** {@code tags: [a, b]} or {@code tags: "a, b"} → lower-case, de-duplicated list. */
    private List<String> readTags(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                addTag(out, o == null ? "" : String.valueOf(o));
            }
        } else if (raw != null) {
            for (String part : String.valueOf(raw).split("[,\\s]+")) {
                addTag(out, part);
            }
        }
        return out;
    }

    private void addTag(List<String> out, String raw) {
        String v = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (!v.isEmpty() && !out.contains(v)) {
            out.add(v);
        }
    }

    /** {@code minis.grades.<GRADE>: { name, symbol, multiplier }} → applied to the Grade enum. */
    private void readGrades(FileConfiguration c) {
        Map<com.dierks.homecraft.mini.Grade, com.dierks.homecraft.mini.Grade.Style> styles =
                new EnumMap<>(com.dierks.homecraft.mini.Grade.class);
        ConfigurationSection sec = c.getConfigurationSection("minis.grades");
        if (sec != null) {
            for (com.dierks.homecraft.mini.Grade g : com.dierks.homecraft.mini.Grade.values()) {
                ConfigurationSection gs = sec.getConfigurationSection(g.name());
                if (gs == null) {
                    gs = sec.getConfigurationSection(g.name().toLowerCase(Locale.ROOT));
                }
                if (gs == null) {
                    continue;
                }
                String symbol = gs.getString("symbol", g.symbol());
                if (com.dierks.homecraft.mini.Grade.isMangledSymbol(symbol)) {
                    // '?' is what ☆ becomes when config.yml is saved back as ANSI instead of
                    // UTF-8, so every Mini renders as "Creeper ?". Grade falls back to the
                    // built-in star; say why, because nothing in-game can show the cause.
                    log.warning("minis.grades." + g.name() + ".symbol is \"" + symbol
                            + "\" — that is a UTF-8 character your editor could not save. Re-save "
                            + "config.yml as UTF-8 (or let the config migration restore the stars). "
                            + "Using the built-in " + g.symbol() + " until then.");
                    symbol = null;
                }
                styles.put(g, new com.dierks.homecraft.mini.Grade.Style(
                        gs.getString("name", g.display()),
                        symbol,
                        gs.getDouble("multiplier", g.valueMultiplier())));
            }
        }
        com.dierks.homecraft.mini.Grade.configure(styles);
    }

    /** Built-in per-rarity effect defaults, overridable leaf-by-leaf under {@code minis.effects.<RARITY>}. */
    private MiniEffects readMiniEffects(FileConfiguration c) {
        Map<Rarity, MiniEffect> defaults = new EnumMap<>(Rarity.class);
        defaults.put(Rarity.COMMON, MiniEffect.NONE);
        defaults.put(Rarity.UNCOMMON, MiniEffect.NONE);
        defaults.put(Rarity.RARE, new MiniEffect("END_ROD", 2, 40, 0.3, true, "aqua", true, 7,
                true, 20, false, null, null));
        defaults.put(Rarity.EPIC, new MiniEffect("ENCHANT", 6, 20, 0.4, true, "light_purple", true, 7,
                true, 20, false, null, null));
        defaults.put(Rarity.LEGENDARY, new MiniEffect("SOUL_FIRE_FLAME", 3, 30, 0.4, true, "gold", true, 12,
                true, 20, true, "ITEM_TOTEM_USE", "TOTEM_OF_UNDYING"));

        Map<Rarity, MiniEffect> out = new EnumMap<>(Rarity.class);
        for (Rarity r : Rarity.values()) {
            MiniEffect d = defaults.get(r);
            ConfigurationSection sec = c.getConfigurationSection("minis.effects." + r.name());
            if (sec == null) {
                out.put(r, d);
                continue;
            }
            ConfigurationSection particle = sec.getConfigurationSection("particle");
            ConfigurationSection holo = sec.getConfigurationSection("hologram");
            ConfigurationSection light = sec.getConfigurationSection("light");
            ConfigurationSection rotate = sec.getConfigurationSection("rotate");
            String particleType = particle != null ? particle.getString("type", d.particle()) : d.particle();
            if (particleType != null && (particleType.isBlank() || particleType.equalsIgnoreCase("none"))) {
                particleType = null;
            }
            String placeSound = blankToNull(sec.getString("place_sound", d.placeSound()));
            String placeParticle = blankToNull(sec.getString("place_particle", d.placeParticle()));
            out.put(r, new MiniEffect(
                    particleType == null ? null : particleType.trim().toUpperCase(Locale.ROOT),
                    particle != null ? Math.max(0, particle.getInt("count", d.particleCount())) : d.particleCount(),
                    particle != null ? Math.max(1, particle.getInt("interval_ticks", Math.max(1, d.particleInterval())))
                            : d.particleInterval(),
                    particle != null ? Math.max(0, particle.getDouble("offset", d.particleOffset())) : d.particleOffset(),
                    holo != null ? holo.getBoolean("enabled", d.hologram()) : d.hologram(),
                    holo != null ? holo.getString("color", d.hologramColor()) : d.hologramColor(),
                    light != null ? light.getBoolean("enabled", d.light()) : d.light(),
                    light != null ? Math.max(0, Math.min(15, light.getInt("level", d.lightLevel()))) : d.lightLevel(),
                    rotate != null ? rotate.getBoolean("enabled", d.rotate()) : d.rotate(),
                    rotate != null ? Math.max(0, rotate.getDouble("degrees_per_second", d.degreesPerSecond()))
                            : d.degreesPerSecond(),
                    sec.getBoolean("full_bright", d.fullBright()),
                    placeSound == null ? null : placeSound.trim().toUpperCase(Locale.ROOT),
                    placeParticle == null ? null : placeParticle.trim().toUpperCase(Locale.ROOT)));
        }
        return new MiniEffects(out,
                Math.max(2, c.getDouble("minis.effects.radius", 16)),
                Math.max(1, c.getInt("minis.effects.tick_interval", 10)),
                c.getString("minis.effects.mint_sound", "BLOCK_AMETHYST_BLOCK_CHIME"),
                c.getString("minis.effects.shiny_particle", "GLOW"),
                c.getString("minis.effects.wild_hologram_text", "&dA wild Mini!"),
                Math.max(0.0, c.getDouble("minis.effects.wild_hologram_range", 8.0)),
                Math.max(0.1, c.getDouble("minis.effects.case_item_scale", 0.6)),
                Math.max(0.0, c.getDouble("minis.effects.case_item_height", 0.9)));
    }

    private Announce readAnnounce(FileConfiguration c) {
        Map<Rarity, Boolean> per = new EnumMap<>(Rarity.class);
        for (Rarity r : Rarity.values()) {
            per.put(r, c.getBoolean("minis.announce.per_rarity." + r.name(), true));
        }
        Rarity min;
        try {
            min = Rarity.valueOf(c.getString("minis.announce.min_rarity", "COMMON").trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            min = Rarity.COMMON;
        }
        return new Announce(
                c.getBoolean("minis.announce.enabled", true),
                c.getBoolean("minis.announce.found", true),
                c.getBoolean("minis.announce.spawn_hint", true),
                c.getBoolean("minis.announce.slipped_away", true),
                min,
                c.getString("minis.announce.hint_radius_text", "within %blocks% blocks of a player"),
                c.getString("minis.announce.sound", "ENTITY_EXPERIENCE_ORB_PICKUP"),
                per);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() || s.equalsIgnoreCase("none") ? null : s;
    }

    /**
     * {@code sound_muffler}. The ranges are clamped to what a muffler can hold
     * ({@link com.dierks.homecraft.muffler.Muffler#HARD_MAX_RADIUS}), the default range to the
     * maximum, and the Quieter volume to 1–90% — at 100% "Quieter" would do nothing at all.
     */
    private SoundMuffler readSoundMuffler(FileConfiguration c) {
        boolean enabled = c.getBoolean("sound_muffler.enabled", true);
        BlockDef block = blockDef(c, "sound_muffler.block", Material.WHITE_WOOL, "&fSound Muffler");
        int hardMax = com.dierks.homecraft.muffler.Muffler.HARD_MAX_RADIUS;
        int min = com.dierks.homecraft.muffler.Muffler.MIN_RADIUS;
        int maxRadius = c.getInt("sound_muffler.max_radius", 16);
        if (maxRadius < min || maxRadius > hardMax) {
            log.warning("sound_muffler.max_radius " + maxRadius + " is outside " + min + "-" + hardMax
                    + "; using " + Math.max(min, Math.min(hardMax, maxRadius)) + ".");
            maxRadius = Math.max(min, Math.min(hardMax, maxRadius));
        }
        int radius = Math.max(min, Math.min(maxRadius, c.getInt("sound_muffler.default_radius", 8)));
        int quiet = Math.max(1, Math.min(90, c.getInt("sound_muffler.default_quiet_percent", 25)));
        return new SoundMuffler(enabled, block, radius, maxRadius, quiet);
    }

    /**
     * {@code arcade.launcher} (0.38.1). {@code per_player} is brought into 1-30 (1-10 before 0.38.2) and {@code range}
     * into 8-64 blocks, with one WARN each when it was outside: a Mega show's rockets are only seen from within the
     * server's entity range, so a launcher further off than that would fire for nobody. {@code material} is a dropper
     * or a dispenser ({@link #launcherMaterial}).
     */
    private Launcher readLauncher(FileConfiguration c) {
        Launcher d = Launcher.DEFAULTS;
        BlockDef read = blockDef(c, "arcade.launcher", d.block().material(), d.block().name());
        BlockDef block = new BlockDef(launcherMaterial("arcade.launcher.material", read.material(), log::warning),
                read.name());
        int perPlayer = clamped(c, "arcade.launcher.per_player", d.perPlayer(), 1, 30);
        int range = clamped(c, "arcade.launcher.range", d.range(), 8, 64);
        return new Launcher(block, perPlayer, range);
    }

    /**
     * {@code arcade.radar}: {@code interval_seconds} (2-30) and {@code lasts_seconds} (0-600) brought into their range
     * with one WARN; a band outside its range ({@code burning_under} 0-64, {@code hot_under} 1-128, {@code warm_under}
     * 2-256) read as that band's shipped value with one WARN, so one bad band doesn't push the others out of order or
     * drop them; and a value that isn't a whole number, or a {@code one_per_hunt} that isn't true or false, read as the
     * shipped one with one WARN. Bands then out of order (a Hot band no wider than the Burning one, or a Warm band no
     * wider than the Hot one) are read as the shipped bands, with one WARN. An absent key, or an absent section, is the
     * shipped value.
     */
    static Radar readRadar(ConfigurationSection sec, java.util.function.Consumer<String> warning) {
        Radar d = Radar.DEFAULTS;
        String at = "arcade.radar.";
        int interval = radarWhole(at + "interval_seconds", raw(sec, "interval_seconds"), d.intervalSeconds(), 2, 30,
                warning);
        int lasts = radarWhole(at + "lasts_seconds", raw(sec, "lasts_seconds"), d.lastsSeconds(), 0, 600, warning);
        com.dierks.homecraft.hunt.HuntMath.Bands shipped = d.bands();
        int burning = radarBand(at + "burning_under", raw(sec, "burning_under"), shipped.burningUnder(), 0, 64,
                warning);
        int hot = radarBand(at + "hot_under", raw(sec, "hot_under"), shipped.hotUnder(), 1, 128, warning);
        int warm = radarBand(at + "warm_under", raw(sec, "warm_under"), shipped.warmUnder(), 2, 256, warning);
        com.dierks.homecraft.hunt.HuntMath.Bands bands = new com.dierks.homecraft.hunt.HuntMath.Bands(burning, hot,
                warm);
        if ((burning > 0 && hot <= burning) || warm <= hot) {
            warning.accept("arcade.radar bands burning_under " + burning + ", hot_under " + hot + ", warm_under "
                    + warm + " are out of order (each must be bigger than the one before; burning_under 0 = no "
                    + "Burning band); using " + shipped.burningUnder() + ", " + shipped.hotUnder() + ", "
                    + shipped.warmUnder() + ".");
            bands = shipped;
        }
        Object rawOne = raw(sec, "one_per_hunt");
        boolean onePerHunt = d.onePerHunt();
        if (rawOne instanceof Boolean b) {
            onePerHunt = b;
        } else if (rawOne != null) {
            warning.accept(at + "one_per_hunt '" + rawOne + "' isn't true or false; using " + d.onePerHunt() + ".");
        }
        return new Radar(interval, lasts, bands, onePerHunt);
    }

    private static Object raw(ConfigurationSection sec, String key) {
        return sec == null ? null : sec.get(key);
    }

    /** A whole number at {@code path} for the radar: absent = {@code dflt}; unreadable = {@code dflt}, one WARN. */
    private static int radarWhole(String path, Object raw, int dflt, int min, int max,
                                  java.util.function.Consumer<String> warning) {
        if (raw == null) {
            return dflt;
        }
        double n = raw instanceof Boolean ? Double.NaN : number(raw, Double.NaN);
        if (Double.isNaN(n) || n != Math.rint(n)) {
            warning.accept(path + " '" + raw + "' isn't a whole number; using " + dflt + ".");
            return dflt;
        }
        return clamped(path, (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, n)), min, max, warning);
    }

    /**
     * A radar band at {@code path}: absent = {@code dflt}; not a whole number, or outside {@code min}-{@code max},
     * = {@code dflt} with one WARN. Not clamped: a band clamped to the edge of its range lands out of order with the
     * owner's other bands, which then fell back as well with a second WARN.
     */
    private static int radarBand(String path, Object raw, int dflt, int min, int max,
                                 java.util.function.Consumer<String> warning) {
        int v = radarWhole(path, raw, dflt, Integer.MIN_VALUE, Integer.MAX_VALUE, warning);
        if (v < min || v > max) {
            warning.accept(path + " " + v + " is outside " + min + "-" + max + "; using " + dflt + ".");
            return dflt;
        }
        return v;
    }

    /** What a Firework Launcher may be made of (0.38.1): the two blocks its guards keep empty and quiet. */
    static final Set<Material> LAUNCHER_MATERIALS = Set.of(Material.DROPPER, Material.DISPENSER);

    /**
     * {@code m}, the launcher's material at {@code path}, when it is a dropper or a dispenser; anything else is read as
     * a DROPPER, with one WARN (review CFG-LAUNCHER-MATERIAL-1). A launcher's tile carries its tag, which a block with
     * no tile can't, and the guards that keep it empty and silent are a dropper's and a dispenser's: made of an
     * OBSERVER or a TARGET, a launcher took a Mega show's tap and did nothing at all, and an item such as
     * FIREWORK_ROCKET can't be placed. A texture in {@code skins.firework_launcher} still makes it a head.
     */
    static Material launcherMaterial(String path, Material m, java.util.function.Consumer<String> warning) {
        if (LAUNCHER_MATERIALS.contains(m)) {
            return m;
        }
        warning.accept(path + " " + m + " isn't a DROPPER or a DISPENSER; using DROPPER.");
        return Material.DROPPER;
    }

    /** An int setting brought into {@code min}-{@code max}, with one WARN when it was outside. */
    private int clamped(FileConfiguration c, String path, int fallback, int min, int max) {
        return clamped(path, c.getInt(path, fallback), min, max, log::warning);
    }

    /** {@code v}, the value at {@code path}, brought into {@code min}-{@code max}: one WARN when it was outside. */
    static int clamped(String path, int v, int min, int max, java.util.function.Consumer<String> warning) {
        if (v < min || v > max) {
            int in = Math.max(min, Math.min(max, v));
            warning.accept(path + " " + v + " is outside " + min + "-" + max + "; using " + in + ".");
            return in;
        }
        return v;
    }

    private BlockDef blockDef(FileConfiguration c, String path, Material fallback, String defaultName) {
        Material m = material(c.getString(path + ".material"), fallback, path + ".material");
        String name = c.getString(path + ".name", defaultName);
        return new BlockDef(m, name);
    }

    private Minis readMinis(FileConfiguration c) {
        String pricingMode = c.getString("minis.pricing_mode", "ESCALATING");

        Map<Rarity, RarityStyle> styles = new EnumMap<>(DEFAULT_RARITY_STYLES);
        ConfigurationSection stylesSec = c.getConfigurationSection("minis.rarity_styles");
        if (stylesSec != null) {
            for (String key : stylesSec.getKeys(false)) {
                Rarity rarity;
                try {
                    rarity = Rarity.valueOf(key.toUpperCase());
                } catch (IllegalArgumentException e) {
                    log.warning("Unknown rarity '" + key + "' in minis.rarity_styles; skipping.");
                    continue;
                }
                ConfigurationSection s = stylesSec.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                RarityStyle d = styles.get(rarity);
                styles.put(rarity, new RarityStyle(
                        paneMaterial(s.getString("pane"), d.pane()),
                        colorOf(s.getString("name_color"), d.nameColor()),
                        s.getBoolean("glint", d.glint()),
                        s.getLong("default_cap", d.defaultCap()),
                        s.getDouble("default_price", d.defaultPrice())));
            }
        }

        List<String> categories = c.getStringList("minis.categories");
        if (categories.isEmpty()) {
            categories = List.of("ANIMAL", "FOOD", "LETTER", "SYMBOL", "CHARACTER", "VEHICLE", "HOLIDAY", "MISC");
        }

        List<MiniDef> catalog = new ArrayList<>();
        Map<String, com.dierks.homecraft.mini.CardSpec> cardSpecs = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (Map<?, ?> seriesRow : c.getMapList("minis.series")) {
            String seriesName = str(seriesRow.get("name"), "Series");
            Rarity seriesRarity = parseRarity(seriesRow.get("rarity"), Rarity.COMMON);
            if (!(seriesRow.get("entries") instanceof List<?> entries)) {
                continue;
            }
            for (Object entryObj : entries) {
                if (!(entryObj instanceof Map<?, ?> e)) {
                    continue;
                }
                String name = str(e.get("name"), null);
                if (name == null || name.isBlank()) {
                    continue;
                }
                Rarity rarity = parseRarity(e.get("rarity"), seriesRarity);
                RarityStyle style = styles.get(rarity);
                MiniType type = parseMiniType(e.get("type"));
                String category = str(e.get("category"), "MISC");
                String texture = str(e.get("texture"), "");
                long cap = e.get("cap") != null ? (long) number(e.get("cap"), style.defaultCap()) : style.defaultCap();
                double price = e.get("price") != null ? number(e.get("price"), style.defaultPrice()) : style.defaultPrice();
                boolean craftable = e.get("craftable") instanceof Boolean b
                        ? b : Boolean.parseBoolean(String.valueOf(e.get("craftable")));
                // Canonicalize the id one way (slug) whether it's provided or derived
                // from the name, so a messy config id like "1-up" becomes "1_up" and
                // matches the item PDC stamp + getHeldMini lookup everywhere.
                String id = slug(str(e.get("id"), name));
                if (id.isBlank() || !seen.add(id)) {
                    log.warning("Skipping Mini with empty/duplicate id '" + id + "'.");
                    continue;
                }
                List<String> tags = readTags(e.get("tags"));
                // A holiday Mini (0.38.6): only its event gives it, between earn_from and earn_to.
                com.dierks.homecraft.mini.EventMinis.Window w =
                        com.dierks.homecraft.mini.EventMinis.readWindow(e, id, log::warning);
                catalog.add(new MiniDef(id, name, seriesName, category, rarity, type, texture, cap, price, craftable, tags,
                        w.eventOnly(), w.from(), w.to()));
                cardSpecs.put(id, readCardSpec(e.get("card"), rarity));
            }
        }
        return new Minis(pricingMode, styles, categories, catalog, cardSpecs);
    }

    /** Parse a Mini's optional {@code card:} block, or rarity-derive it if absent. */
    private com.dierks.homecraft.mini.CardSpec readCardSpec(Object raw, Rarity rarity) {
        com.dierks.homecraft.mini.CardSpec def = com.dierks.homecraft.mini.CardSpec.defaultsFor(rarity);
        if (!(raw instanceof Map<?, ?> card)) {
            return def;
        }
        long cardCap = card.get("cap") != null ? (long) number(card.get("cap"), -1) : def.cardCap();

        Map<com.dierks.homecraft.mini.Grade, Double> grades =
                new EnumMap<>(com.dierks.homecraft.mini.Grade.class);
        if (card.get("grades") instanceof Map<?, ?> gm && !gm.isEmpty()) {
            // Keys are the grade names (standard/graded/mint); the retired five-grade
            // keys (gray…gold) fold onto their successors so old configs still load.
            for (com.dierks.homecraft.mini.Grade g : com.dierks.homecraft.mini.Grade.values()) {
                grades.put(g, 0.0);
            }
            for (Map.Entry<?, ?> en : gm.entrySet()) {
                com.dierks.homecraft.mini.Grade g = com.dierks.homecraft.mini.Grade.parse(String.valueOf(en.getKey()));
                grades.merge(g, Math.max(0, number(en.getValue(), 0)), Double::sum);
            }
        } else {
            grades.putAll(def.gradeWeights());
        }

        Map<org.bukkit.DyeColor, Integer> filament = new EnumMap<>(org.bukkit.DyeColor.class);
        if (card.get("filament") instanceof Map<?, ?> fm && !fm.isEmpty()) {
            for (Map.Entry<?, ?> en : fm.entrySet()) {
                org.bukkit.DyeColor c = parseDye(String.valueOf(en.getKey()));
                if (c != null) {
                    filament.put(c, Math.max(0, (int) number(en.getValue(), 0)));
                }
            }
        } else {
            filament.putAll(def.filament());
        }
        return new com.dierks.homecraft.mini.CardSpec(cardCap, grades, filament);
    }

    private static org.bukkit.DyeColor parseDye(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return org.bukkit.DyeColor.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Parse the {@code packs:} list (schema v2): {@code price} (dollars) and {@code price_tokens},
     * {@code count}, an optional {@code tag}, and either {@code rarity_odds} or a legacy explicit
     * {@code pool:} list — a pool, when present, wins.
     */
    private com.dierks.homecraft.mini.Pack.Packs readPacks(FileConfiguration c) {
        List<com.dierks.homecraft.mini.Pack.PackDef> list = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList("packs")) {
            String id = str(row.get("id"), null);
            if (id == null || id.isBlank()) {
                continue;
            }
            String display = str(row.get("display"), id);
            double price = Math.max(0, number(row.get("price"), 0));
            int priceTokens = (int) Math.max(0, number(row.get("price_tokens"), 0));
            int count = Math.max(1, (int) number(row.get("count"), 1));
            String tag = str(row.get("tag"), "");
            Map<Rarity, Double> odds = new java.util.EnumMap<>(Rarity.class);
            if (row.get("rarity_odds") instanceof Map<?, ?> om) {
                for (Map.Entry<?, ?> e : om.entrySet()) {
                    Rarity r = parseRarity(e.getKey(), null);
                    if (r == null) {
                        log.warning("Pack '" + id + "' rarity_odds names '" + e.getKey() + "', which is not a "
                                + "rarity — ignored. Use COMMON, UNCOMMON, RARE, EPIC or LEGENDARY.");
                        continue;
                    }
                    odds.put(r, Math.max(0, number(e.getValue(), 0)));
                }
            }
            List<com.dierks.homecraft.mini.Pack.PackEntry> pool = new ArrayList<>();
            if (row.get("pool") instanceof List<?> pl) {
                for (Object o : pl) {
                    if (o instanceof Map<?, ?> em) {
                        String card = str(em.get("card"), null);
                        if (card == null || card.isBlank()) {
                            continue;
                        }
                        double weight = Math.max(0, number(em.get("weight"), 1));
                        pool.add(new com.dierks.homecraft.mini.Pack.PackEntry(card, weight));
                    }
                }
            }
            var def = new com.dierks.homecraft.mini.Pack.PackDef(id, display, price, priceTokens, count, tag,
                    odds, pool);
            if (!def.isValid()) {
                log.warning("Pack '" + id + "' has neither rarity_odds nor a pool: — it shows as not ready "
                        + "and can't be bought until it has one.");
            }
            if (price <= 0 && priceTokens <= 0) {
                log.warning("Pack '" + id + "' has no price in dollars or tokens — it can only be given "
                        + "(crates, /hcm give pack), not bought.");
            }
            list.add(def);
        }
        return new com.dierks.homecraft.mini.Pack.Packs(list);
    }

    private Material paneMaterial(String color, Material fallback) {
        if (color == null || color.isBlank()) {
            return fallback;
        }
        Material m = Material.matchMaterial(color.trim().toUpperCase() + "_STAINED_GLASS_PANE");
        return m != null ? m : fallback;
    }

    private NamedTextColor colorOf(String name, NamedTextColor fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        NamedTextColor c = NamedTextColor.NAMES.value(name.trim().toLowerCase());
        return c != null ? c : fallback;
    }

    private Rarity parseRarity(Object value, Rarity fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Rarity.valueOf(String.valueOf(value).trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private MiniType parseMiniType(Object value) {
        if (value == null) {
            return MiniType.HEAD;
        }
        try {
            return MiniType.valueOf(String.valueOf(value).trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MiniType.HEAD;
        }
    }

    private static String str(Object value, String fallback) {
        return value != null ? String.valueOf(value) : fallback;
    }

    private String slug(String name) {
        // One canonical slug across the whole plugin (see MiniIds.slug).
        return com.dierks.homecraft.mini.MiniIds.slug(name);
    }

    private Shipping readShipping(FileConfiguration c) {
        ShippingMode mode;
        try {
            mode = ShippingMode.valueOf(c.getString("shipping.mode", "PERCENTAGE").toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warning("Invalid shipping.mode; defaulting to PERCENTAGE.");
            mode = ShippingMode.PERCENTAGE;
        }
        // Fully config-driven: read every tier defined under shipping.tiers, in any
        // number, then order them fastest → slowest by their real delivery time.
        List<ShippingTier> tiers = new ArrayList<>();
        ConfigurationSection sec = c.getConfigurationSection("shipping.tiers");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                tiers.add(readTier(c, key));
            }
        }
        if (tiers.isEmpty()) {
            // Safety net if the whole tiers map is missing: the four-tier default scheme.
            tiers.add(new ShippingTier("express", "Express", 0, 5, 20, 0, false));
            tiers.add(new ShippingTier("one_day", "One Day", 1, 0, 10, 0, false));
            tiers.add(new ShippingTier("two_day", "Two Day", 3, 0, 5, 0, false));
            tiers.add(new ShippingTier("three_day", "Three Day", 8, 0, 0, 0, false));
        }
        tiers.sort(java.util.Comparator.comparingLong(ShippingTier::deliveryMillis));
        return new Shipping(mode, tiers);
    }

    private ShippingTier readTier(FileConfiguration c, String key) {
        String base = "shipping.tiers." + key;
        double hours = c.getDouble(base + ".real_hours", 0);
        double minutes = c.getDouble(base + ".real_minutes", 0);
        double percent = c.getDouble(base + ".percent", 0);
        double flat = c.getDouble(base + ".flat", 0);
        boolean prime = c.getBoolean(base + ".prime_flat", false);
        String label = c.getString(base + ".label", prettifyKey(key));
        return new ShippingTier(key, label, Math.max(0, hours), Math.max(0, minutes),
                Math.max(0, percent), Math.max(0, flat), prime);
    }

    /** "one_day" / "two-day" → "One Day"; used as a tier's display label when none is set. */
    private String prettifyKey(String key) {
        StringBuilder sb = new StringBuilder();
        for (String part : key.replace('-', '_').split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.length() == 0 ? key : sb.toString();
    }

    private Market readMarket(FileConfiguration c) {
        double elasticity = c.getDouble("market.elasticity", 1.0);
        double inertia = c.getDouble("market.inertia", 0.2);
        double spread = c.getDouble("market.spread", 0.10);
        long defaultFullStock = c.getLong("market.default_full_stock", 1024);
        int historyMinutes = c.getInt("market.price_history.interval_minutes", 30);
        int historyKeepDays = Math.max(0, c.getInt("market.price_history.keep_days", 30));

        List<MarketItem> catalog = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map<?, ?> row : c.getMapList("market.catalog")) {
            Object idObj = row.get("id");
            Object matObj = row.get("material");
            if (idObj == null || matObj == null) {
                log.warning("Skipping market.catalog entry missing 'id' or 'material'.");
                continue;
            }
            String id = String.valueOf(idObj).trim().toLowerCase();
            if (id.startsWith("@")) {
                // Reserved: display boards bind pseudo-commodities such as @news (the Market
                // News board). A real item under that id would be unreachable from a display.
                log.warning("Skipping market.catalog entry '" + id
                        + "': ids starting with @ are reserved (@news is the Market News board).");
                continue;
            }
            if (id.isEmpty() || !seen.add(id)) {
                log.warning("Skipping market.catalog entry with empty/duplicate id '" + id + "'.");
                continue;
            }
            Material material = material(String.valueOf(matObj), null, "market.catalog[" + id + "].material");
            if (material == null) {
                continue;
            }
            String displayName = row.get("display_name") != null ? String.valueOf(row.get("display_name")) : null;

            double floor = number(row.get("floor"), 0.0);
            double ceiling = number(row.get("ceiling"), Math.max(floor, 1.0) * 100.0);
            if (floor < 0) {
                floor = 0;
            }
            if (ceiling < floor) {
                log.warning("market.catalog[" + id + "] ceiling < floor; raising ceiling to floor.");
                ceiling = floor;
            }
            long initialStock = Math.max(0L, (long) number(row.get("initial_stock"), 0));
            long fullStock = (long) number(row.get("full_stock"), defaultFullStock);
            if (fullStock < 1) {
                fullStock = 1; // avoid divide-by-zero in the pricing curve
            }
            // Hard rule: stock must NEVER start at (or above) full_stock. full_stock is the
            // denominator of the price curve, not a target — the market has to keep room for
            // players to sell into, or the item lands on the floor with nowhere left to go.
            if (initialStock >= fullStock) {
                long clamped = Math.min((long) (fullStock * 0.85), fullStock - 1);
                log.warning("market.catalog[" + id + "] initial_stock (" + initialStock
                        + ") >= full_stock (" + fullStock + "); clamping to " + clamped
                        + " — the market must always have room to sell into.");
                initialStock = Math.max(0L, clamped);
            }
            // Optional per-player, per-item, per-day unit caps (0 = none). Enforced on top
            // of the global sell_limits/buy_limits — the tighter cap wins.
            long maxDailySell = Math.max(0L, (long) number(row.get("max_daily_sell"), 0));
            long maxDailyBuy = Math.max(0L, (long) number(row.get("max_daily_buy"), 0));

            catalog.add(new MarketItem(id, material, displayName, floor, ceiling, initialStock, fullStock,
                    maxDailySell, maxDailyBuy));
        }
        return new Market(elasticity, inertia, spread, catalog,
                readSellLimits(c), readBuyLimits(c), Math.max(1, historyMinutes), historyKeepDays);
    }

    private SellLimits readSellLimits(FileConfiguration c) {
        boolean enabled = c.getBoolean("market.sell_limits.enabled", true);
        double maxMoney = c.getDouble("market.sell_limits.max_money_per_day", 0);
        long maxUnits = c.getLong("market.sell_limits.max_units_per_day", 0);
        String bypass = c.getString("market.sell_limits.bypass_permission", "hcm.market.limit.bypass");

        List<RankLimit> ranks = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList("market.sell_limits.ranks")) {
            Object perm = row.get("permission");
            if (perm == null || String.valueOf(perm).isBlank()) {
                continue;
            }
            ranks.add(new RankLimit(
                    String.valueOf(perm),
                    number(row.get("max_money_per_day"), 0),
                    (long) number(row.get("max_units_per_day"), 0)));
        }
        return new SellLimits(enabled, maxMoney, maxUnits, bypass, ranks);
    }

    private BuyLimits readBuyLimits(FileConfiguration c) {
        boolean enabled = c.getBoolean("market.buy_limits.enabled", true);
        double maxMoney = c.getDouble("market.buy_limits.max_money_per_day", 0);
        long maxUnits = c.getLong("market.buy_limits.max_units_per_day", 0);
        String bypass = c.getString("market.buy_limits.bypass_permission", "hcm.market.limit.bypass");

        List<RankLimit> ranks = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList("market.buy_limits.ranks")) {
            Object perm = row.get("permission");
            if (perm == null || String.valueOf(perm).isBlank()) {
                continue;
            }
            ranks.add(new RankLimit(
                    String.valueOf(perm),
                    number(row.get("max_money_per_day"), 0),
                    (long) number(row.get("max_units_per_day"), 0)));
        }
        return new BuyLimits(enabled, maxMoney, maxUnits, bypass, ranks);
    }

    private static double number(Object value, double fallback) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value).trim());
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return fallback;
    }

    private Shaped readShaped(FileConfiguration c, String path) {
        List<String> shape = c.getStringList(path + ".shape");
        Map<Character, RecipeChoice> ing = readSymbolMap(c, path + ".ingredients");
        return new Shaped(shape, ing);
    }

    private PcRecipe readPcRecipe(FileConfiguration c, String path) {
        RecipeType type;
        try {
            type = RecipeType.valueOf(c.getString(path + ".type", "SHAPED").toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warning("Invalid recipe type at " + path + ".type; defaulting to SHAPED.");
            type = RecipeType.SHAPED;
        }
        List<String> shape = c.getStringList(path + ".shape");
        Map<Character, RecipeChoice> ing = readSymbolMap(c, path + ".ingredients");

        List<Ingredient> shapeless = new ArrayList<>();
        for (Map<?, ?> row : c.getMapList(path + ".ingredients")) {
            // Only relevant when ingredients is a LIST (shapeless); symbol maps are handled above.
            Object mat = row.get("material");
            if (mat == null) {
                continue;
            }
            Material m = material(String.valueOf(mat), null, path + ".ingredients");
            if (m == null) {
                continue;
            }
            int amount = row.get("amount") instanceof Number n ? n.intValue() : 1;
            shapeless.add(new Ingredient(m, Math.max(1, amount)));
        }
        return new PcRecipe(type, shape, ing, shapeless);
    }

    /**
     * Reads an {@code ingredients} section shaped like {@code A: IRON_INGOT} (or
     * {@code A: "#planks"} for any item of a tag) into a char -> {@link RecipeChoice} map.
     */
    private Map<Character, RecipeChoice> readSymbolMap(FileConfiguration c, String path) {
        Map<Character, RecipeChoice> out = new LinkedHashMap<>();
        ConfigurationSection sec = c.getConfigurationSection(path);
        if (sec == null) {
            return out;
        }
        for (String key : sec.getKeys(false)) {
            if (key.isEmpty()) {
                continue;
            }
            RecipeChoice choice = ingredientChoice(sec.getString(key), path + "." + key);
            if (choice != null) {
                out.put(key.charAt(0), choice);
            }
        }
        return out;
    }

    /** A Material name → exact-material choice; {@code #tag} → any item in that tag; null if unknown. */
    private RecipeChoice ingredientChoice(String raw, String where) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.trim();
        if (v.startsWith("#")) {
            String tagName = v.substring(1).trim().toLowerCase(Locale.ROOT);
            NamespacedKey key = tagName.contains(":") ? NamespacedKey.fromString(tagName)
                    : NamespacedKey.minecraft(tagName);
            Tag<Material> tag = key == null ? null : Bukkit.getTag(Tag.REGISTRY_ITEMS, key, Material.class);
            if (tag == null && key != null) {
                tag = Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
            }
            if (tag == null) {
                log.warning("Unknown item tag '" + v + "' at " + where + "; ingredient skipped.");
                return null;
            }
            List<Material> items = new ArrayList<>();
            for (Material m : tag.getValues()) {
                if (m.isItem()) {
                    items.add(m);
                }
            }
            if (items.isEmpty()) {
                log.warning("Item tag '" + v + "' at " + where + " holds no items; ingredient skipped.");
                return null;
            }
            return new RecipeChoice.MaterialChoice(items);
        }
        Material m = material(v, null, where);
        return m == null ? null : new RecipeChoice.MaterialChoice(m);
    }

    private Material material(String name, Material fallback, String where) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material m = Material.matchMaterial(name.trim().toUpperCase());
        if (m == null) {
            log.warning("Unknown material '" + name + "' at " + where + (fallback != null ? "; using " + fallback : ""));
            return fallback;
        }
        return m;
    }
}
