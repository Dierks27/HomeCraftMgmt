package com.dierks.homecraft.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Central registry of {@link NamespacedKey}s used for PersistentDataContainer
 * tagging (on items and on placed tile-entity blocks) and for recipe keys.
 * Initialized once from {@code onEnable}.
 */
public final class Keys {

    /** Marks an item/block as one of our custom blocks; value is a {@code CustomBlockType} name. */
    public static NamespacedKey CUSTOM_BLOCK_TYPE;

    /** NamespacedKey for the bootstrap (vanilla) Mini Workbench recipe. */
    public static NamespacedKey WORKBENCH_RECIPE;

    /** On a minted Mini item: its catalog id (String). */
    public static NamespacedKey MINI_ID;
    /** On a minted Mini item: its unique per-copy id (String UUID) — the anti-dupe tag. */
    public static NamespacedKey MINI_UID;
    /** On a minted Mini item: its mint number within the type (Long). */
    public static NamespacedKey MINI_MINT;

    /** On a mob: spawned artificially (spawner/breeding/egg) — excluded from Wild Drops. */
    public static NamespacedKey MOB_ARTIFICIAL;

    /** On a placed armor-stand Mini entity: the owner UUID (String). */
    public static NamespacedKey MINI_OWNER;
    /** On a placed armor-stand Mini entity: the exact minted item to return on reclaim (Base64 String). */
    public static NamespacedKey MINI_ITEM;

    /** On a hologram (text-display) entity: the owning display's row id (Long). */
    public static NamespacedKey DISPLAY_ID;

    /** On a Mini Card item: the catalog id of the Mini it prints (String). */
    public static NamespacedKey CARD_ID;
    /** On a filament item: the colour it represents (a DyeColor name, String). */
    public static NamespacedKey FILAMENT_COLOR;
    /** On a printed Mini item: its grade (a Grade name, String). */
    public static NamespacedKey MINI_GRADE;
    /** On a printed Mini item: its finish (e.g. SHINY), or absent for none (String). */
    public static NamespacedKey MINI_FINISH;
    /** On a Museum showcase copy: marks it display-only — excluded from cap/circulation (Byte). */
    public static NamespacedKey MINI_DISPLAY_ONLY;

    /** On a Card Pack item: the pack id it opens (String). */
    public static NamespacedKey PACK_ID;
    /** What a sealed pack was bought with: "money:100.0" or "tokens:50" (absent = given free). */
    public static NamespacedKey PACK_PAID;
    /** How many Cards a sealed pack holds — fixed when it is made, whatever the pack type says later. */
    public static NamespacedKey PACK_COUNT;
    /** On a Card Binder item: marks it as a binder (Byte). */
    public static NamespacedKey BINDER_ITEM;

    /** On a Mailbox item / placed Mailbox tile: its colour variant (a MailboxVariant name, String). */
    public static NamespacedKey MAILBOX_VARIANT;
    /** On the auto-placed upper head of a two-tall Vending Machine: marks it a companion (Byte). */
    public static NamespacedKey VENDING_UPPER;
    /** On a picked-up Sound Muffler item: the settings it had, so it is placed again as it was (String). */
    public static NamespacedKey MUFFLER_MEMORY;
    /** On a minecart or bee a Sound Muffler silenced: so only those are ever un-silenced (Byte). */
    public static NamespacedKey MUFFLER_HUSHED;

    /** On a minted Mini item: the render revision it was last drawn with (Integer). */
    public static NamespacedKey MINI_RENDER;
    /** On an effect entity (hologram / item display) we spawned: marks it ours + disposable (Byte). */
    public static NamespacedKey EFFECT_ENTITY;
    /** On a naturally spawned wild-Mini head block: marks it claimable (Byte). */
    public static NamespacedKey WILD_SPAWN;
    /**
     * On a wild head: the grade and finish the Mini WILL have. A wild spawn is a blueprint —
     * nothing is minted until somebody catches it — so the head carries no uid or mint number.
     */
    public static NamespacedKey WILD_GRADE;
    public static NamespacedKey WILD_FINISH;
    /**
     * {@code hcm:token_prize} — on everything bought or won with tokens (bar Cards, packs,
     * filament and HomeCraft blocks). Holds the prize id. Every money surface refuses an item
     * carrying it: tokens never become dollars (§11 #9).
     */
    public static NamespacedKey TOKEN_PRIZE;
    /**
     * {@code hcm:candy_item} — on a Halloween candy item (and only there): holds the year (an
     * integer). Candy is known by this key, never by an id prefix, so a prize whose id merely
     * starts with "candy" keeps its protection and gets no treat.
     */
    public static NamespacedKey CANDY_ITEM;
    /**
     * {@code hcm:harvest_item} - on a Harvest Basket treat (0.38.6, and only there): holds the year (an
     * integer). Its own key, so a treat never gets the candy apple's treat or goes in the candy bag, and the
     * Feast Pot can welcome it by this key while it refuses every other prize.
     */
    public static NamespacedKey HARVEST_ITEM;
    /**
     * {@code hcm:xmas_item} - on a Christmas item (0.62.0, and only there): what it is ({@code "cane"}, a candy cane to
     * eat; {@code "keepsake"}, the first candy cane of a Christmas; {@code "star"}, the present's keepsake). Christmas
     * things are known by this key, never by an id prefix.
     */
    public static NamespacedKey XMAS_ITEM;
    /** On a token-prize item: what it does when used (BOOST, RADAR, LURE, FIREWORK, HAT, TROPHY). */
    public static NamespacedKey PRIZE_KIND;
    /** On a boost item: the potion effect key, its amplifier and minutes. */
    public static NamespacedKey BOOST_EFFECT;
    public static NamespacedKey BOOST_AMPLIFIER;
    public static NamespacedKey BOOST_MINUTES;
    /** On a placed hat or trophy head: the exact item, so breaking it gives back the same prize. */
    public static NamespacedKey PRIZE_ITEM;
    /**
     * On a placed hat or trophy head (0.37.3): the UUID of the player who placed it (String). Only they, or an
     * admin, may break it; a head placed before 0.37.3 has none and stays breakable by anyone.
     */
    public static NamespacedKey TROPHY_PLACER;
    /** On a placed hat or trophy head (0.37.3): the plain prize id, so nothing on a hot path decodes the item. */
    public static NamespacedKey PLACED_PRIZE_ID;
    /** On a Firework Show rocket: marks it harmless. */
    public static NamespacedKey FIREWORK_SHOW;
    /**
     * On a Firework Remote's hologram over a linked launcher (0.38.2, a text display only its viewer sees): that
     * viewer's UUID (String). Never saved with the chunk; one found that isn't live is removed.
     */
    public static NamespacedKey REMOTE_MARKER;
    /** On a Show Map item (0.38.2): its owner's UUID (String), so a player has one, and a new one replaces it. */
    public static NamespacedKey SHOW_MAP;
    /**
     * {@code hcm:bound_to} — on a key that works only for one player (0.38: a rented hat or cap, a Keeper): their
     * UUID (String). The right is in the database; the item is only a key to it, and it stays with its owner
     * ({@code PrizeService.bound}). In the shared {@code hcm} namespace, like {@link #TOKEN_PRIZE}.
     */
    public static NamespacedKey BOUND_TO;
    /** On a rented look's key (0.38): the {@code expires_at} its name was written for (Long, display only). */
    public static NamespacedKey LOOK_END;
    /** On the copy a preview stand wears (0.38, {@code /hcm looks preview}): marks it a stray key (Byte). */
    public static NamespacedKey LOOK_PREVIEW;
    /**
     * On a Keeper's key (0.38): the form of its look it was built in, {@code default} or {@code fallback} (String). A
     * sweep finding one of another form than {@code arcade.keepers.looks} picks rebuilds its look in place.
     */
    public static NamespacedKey LOOK_VARIANT;
    /**
     * {@code hcm:trade_ghost} — on the picture of an offered stack the trade window shows (0.38, SHOP-V2-SPEC §4.3):
     * a copy with every plugin key taken off, so it is no Mini, prize, kit item or bound key (Byte). The real stack
     * stays in its owner's bag until the swap. Nothing with it can be traded.
     */
    public static NamespacedKey TRADE_GHOST;
    /**
     * {@code hcm:trade_seen} — on a player (0.38, red-team findings TCS-2, TCS-3): the newest trade id whose result
     * their bag holds (Long), set as the swap hands the stacks over, so it reaches the disk with the bag. A trade the
     * server stopped in reads it at the next start to tell which bags were saved with it.
     */
    public static NamespacedKey TRADE_SEEN;
    /**
     * {@code hcm:trade_seen_at} — on a player, set with {@link #TRADE_SEEN}: when that trade swapped (its
     * {@code closed_at}, Long). A restored database starts its trade ids again, so the id alone can name another
     * trade (red-team finding TCR-FA-4); the two together name one.
     */
    public static NamespacedKey TRADE_SEEN_AT;

    /** On a Display Case item / placed tile: its pedestal style (a DisplayCaseVariant name, String). */
    public static NamespacedKey DISPLAY_VARIANT;
    /** On a shop display entity (vending upper head, glow shell, hologram): the anchoring block "world:x:y:z" (String). */
    public static NamespacedKey SHOP_ANCHOR;
    /** On a per-player peek hologram entity: the viewer's UUID (String). */
    public static NamespacedKey PEEK_VIEWER;

    /** On a Courier delivery villager: the id of the job it is the recipient for (Long). */
    public static NamespacedKey COURIER_JOB;

    /** On a grave's head block and its name-tag stands: the grave's row id in {@code graves} (Long). */
    public static NamespacedKey GRAVE;
    /** On a grave compass: the id of the grave it points at (Long). It crumbles once that grave is closed. */
    public static NamespacedKey GRAVE_COMPASS;

    /**
     * On a Courier package item: the id of the job it belongs to (Long).
     *
     * <p>Deliberately its own key rather than anything in the Mini family. A package is a
     * player head and so is a Mini, and confusing the two would be very hard to trace — so
     * nothing that looks for a Mini can ever match a package, and nothing that looks for a
     * package can ever match a Mini.
     */
    public static NamespacedKey COURIER_PACKAGE;

    /**
     * On a game's kit item: {@code "<gameId>:<action>"} (String). A kit item exists only inside a
     * world game; anything carrying this key outside a session is swept, and every money surface
     * refuses it. Its own key, never shared with a prize or a Mini, so no other listener can match it.
     */
    public static NamespacedKey GAME_KIT;
    /** On a join sign: the game or course id it opens with {@code /hcm play} (String). */
    public static NamespacedKey GAME_SIGN;
    /**
     * On an entity a game spawned (a golf ball, a race boat): {@code "<gameId>:<owner uuid>"}
     * (String). Such entities are never persistent and are swept on start and on chunk load.
     * Deliberately NOT {@link #EFFECT_ENTITY}, which the effects service deletes on sight.
     */
    public static NamespacedKey GAME_ENTITY;
    /**
     * On a Candy Apple shower candy (an item entity): {@code "<owner uuid>:<slot id>"} (String). Only such an
     * entity, picked up by its owner, counts toward the Trick-or-Treat Bag; one dropped with Q is a new entity
     * without it. Never persistent, and removed on chunk load. Deliberately NOT {@link #GAME_ENTITY} (swept
     * only while the Games are on) or {@link #EFFECT_ENTITY} (deleted by the effects service on sight).
     */
    public static NamespacedKey CANDY_DROP;
    /**
     * On a Harvest Basket treat lying on the ground (0.38.6): {@code "<owner uuid>:<slot id>"} (String), the
     * same rules as {@link #CANDY_DROP} under a key of its own, so the two showers never count each other's.
     */
    public static NamespacedKey HARVEST_DROP;
    /**
     * On a Catch the Turkey turkey (0.38.6): {@code "<run id>|<owner uuid>"} (String). Never persistent, and
     * removed on chunk load. Deliberately NOT {@link #GAME_ENTITY} or {@link #EFFECT_ENTITY}.
     */
    public static NamespacedKey TURKEY;
    /** On the Family Feast's floating "Feast Pot" name over the pot (0.38.6). Never persistent; swept at start. */
    public static NamespacedKey FEAST;
    /**
     * On a Clubhouse cushion (0.40.0, 26.3): the seat's number (INTEGER). Anyone may sit on it, even in a game
     * session; nobody can break it or get it as an item. Never persistent; swept when the Clubhouse starts.
     * Deliberately NOT {@link #GAME_ENTITY}: the games' guard keeps a rider on a game entity and lets nobody else
     * touch one.
     */
    public static NamespacedKey CLUB_SEAT;
    /**
     * On a cabinet in the Clubhouse's Arcade Room (0.41.0): the game it plays (String), on its Interaction entity. The
     * entity is also a game entity (swept at start, never saved).
     */
    public static NamespacedKey KID_CABINET;
    /**
     * 0.43.0: on the Clubhouse's other things to tap (the secret room's star and door, the Game Parlor's doors and
     * machines): what the tap does ("secret:in", "machine:ore_slots", ...) (String).
     */
    public static NamespacedKey CLUB_TAP;
    /** On a player: which of the stadium's seats he likes best, a word (String). */
    public static NamespacedKey STADIUM_SEAT;
    /** On the Copper Golem Brush (0.38.4): the tool that picks a Copper Golem's chests (BYTE 1). */
    public static NamespacedKey GOLEM_BRUSH;
    /** On a Copper Golem: the chests it may put things in, packed x/y/z (LONG_ARRAY), and their world (String). */
    public static NamespacedKey GOLEM_CHESTS;
    public static NamespacedKey GOLEM_WORLD;
    /** On a Copper Golem we named: its own name before our tag ("Rusty" when it had none) (String). */
    public static NamespacedKey GOLEM_NAME;
    /** On a "#N" hologram over a linked chest: its viewer's uuid (String). Never persistent; swept on load. */
    public static NamespacedKey GOLEM_MARKER;
    /** On a food, ingredient, produce or seed item of the Kitchen (0.63): its catalog id (String). See {@code food.FoodTag}. */
    public static NamespacedKey FOOD;

    private Keys() {
    }

    public static void init(Plugin plugin) {
        CUSTOM_BLOCK_TYPE = new NamespacedKey(plugin, "custom_block_type");
        WORKBENCH_RECIPE = new NamespacedKey(plugin, "workbench");
        MINI_ID = new NamespacedKey(plugin, "mini_id");
        MINI_UID = new NamespacedKey(plugin, "mini_uid");
        MINI_MINT = new NamespacedKey(plugin, "mini_mint");
        MOB_ARTIFICIAL = new NamespacedKey(plugin, "mob_artificial");
        MINI_OWNER = new NamespacedKey(plugin, "mini_owner");
        MINI_ITEM = new NamespacedKey(plugin, "mini_item");
        DISPLAY_ID = new NamespacedKey(plugin, "display_id");
        CARD_ID = new NamespacedKey(plugin, "card_id");
        FILAMENT_COLOR = new NamespacedKey(plugin, "filament_color");
        MINI_GRADE = new NamespacedKey(plugin, "mini_grade");
        MINI_FINISH = new NamespacedKey(plugin, "mini_finish");
        MINI_DISPLAY_ONLY = new NamespacedKey(plugin, "mini_display_only");
        PACK_ID = new NamespacedKey(plugin, "pack_id");
        PACK_PAID = new NamespacedKey(plugin, "pack_paid");
        PACK_COUNT = new NamespacedKey(plugin, "pack_count");
        BINDER_ITEM = new NamespacedKey(plugin, "binder_item");
        MAILBOX_VARIANT = new NamespacedKey(plugin, "mailbox_variant");
        VENDING_UPPER = new NamespacedKey(plugin, "vending_upper");
        MUFFLER_MEMORY = new NamespacedKey(plugin, "muffler_memory");
        MUFFLER_HUSHED = new NamespacedKey(plugin, "muffler_hushed");
        MINI_RENDER = new NamespacedKey(plugin, "mini_render");
        EFFECT_ENTITY = new NamespacedKey(plugin, "effect_entity");
        COURIER_JOB = new NamespacedKey(plugin, "courier_job");
        GRAVE = new NamespacedKey(plugin, "grave");
        GRAVE_COMPASS = new NamespacedKey(plugin, "grave_compass");
        COURIER_PACKAGE = new NamespacedKey(plugin, "courier_package");
        WILD_SPAWN = new NamespacedKey(plugin, "wild_spawn");
        WILD_GRADE = new NamespacedKey(plugin, "wild_grade");
        TOKEN_PRIZE = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:token_prize"));
        CANDY_ITEM = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:candy_item"));
        HARVEST_ITEM = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:harvest_item"));
        XMAS_ITEM = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:xmas_item"));
        PRIZE_KIND = new NamespacedKey(plugin, "prize_kind");
        BOOST_EFFECT = new NamespacedKey(plugin, "boost_effect");
        BOOST_AMPLIFIER = new NamespacedKey(plugin, "boost_amplifier");
        BOOST_MINUTES = new NamespacedKey(plugin, "boost_minutes");
        PRIZE_ITEM = new NamespacedKey(plugin, "prize_item");
        TROPHY_PLACER = new NamespacedKey(plugin, "trophy_placer");
        PLACED_PRIZE_ID = new NamespacedKey(plugin, "placed_prize_id");
        FIREWORK_SHOW = new NamespacedKey(plugin, "firework_show");
        REMOTE_MARKER = new NamespacedKey(plugin, "remote_marker");
        SHOW_MAP = new NamespacedKey(plugin, "show_map");
        BOUND_TO = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:bound_to"));
        LOOK_END = new NamespacedKey(plugin, "look_end");
        LOOK_PREVIEW = new NamespacedKey(plugin, "look_preview");
        LOOK_VARIANT = new NamespacedKey(plugin, "look_variant");
        TRADE_GHOST = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:trade_ghost"));
        TRADE_SEEN = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:trade_seen"));
        TRADE_SEEN_AT = java.util.Objects.requireNonNull(NamespacedKey.fromString("hcm:trade_seen_at"));
        WILD_FINISH = new NamespacedKey(plugin, "wild_finish");
        DISPLAY_VARIANT = new NamespacedKey(plugin, "display_variant");
        SHOP_ANCHOR = new NamespacedKey(plugin, "shop_anchor");
        PEEK_VIEWER = new NamespacedKey(plugin, "peek_viewer");
        GAME_KIT = new NamespacedKey(plugin, "game_kit");
        GAME_SIGN = new NamespacedKey(plugin, "game_sign");
        GAME_ENTITY = new NamespacedKey(plugin, "game_entity");
        CANDY_DROP = new NamespacedKey(plugin, "candy_drop");
        HARVEST_DROP = new NamespacedKey(plugin, "harvest_drop");
        TURKEY = new NamespacedKey(plugin, "turkey");
        FEAST = new NamespacedKey(plugin, "feast");
        CLUB_SEAT = new NamespacedKey(plugin, "club_seat");
        KID_CABINET = new NamespacedKey(plugin, "kid_cabinet");
        CLUB_TAP = new NamespacedKey(plugin, "club_tap");
        STADIUM_SEAT = new NamespacedKey(plugin, "stadium_seat");
        GOLEM_BRUSH = new NamespacedKey(plugin, "golem_brush");
        GOLEM_CHESTS = new NamespacedKey(plugin, "golem_chests");
        GOLEM_WORLD = new NamespacedKey(plugin, "golem_world");
        GOLEM_NAME = new NamespacedKey(plugin, "golem_name");
        GOLEM_MARKER = new NamespacedKey(plugin, "golem_marker");
        FOOD = new NamespacedKey(plugin, "food");
    }
}
