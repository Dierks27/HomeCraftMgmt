package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.pack.CandyCaneArt;
import com.dierks.homecraft.pack.PlayArt;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.TokenPrizes;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Christmas's items (0.62.0): Santa's candy canes and the present's keepsake, each with the Christmas's year.
 *
 * <ul>
 *   <li><b>The Candy Cane Keepsake</b>: the first candy cane Santa gives a player each Christmas. Kept, never eaten: a
 *   stick underneath (a stick can't be eaten or placed), glinting.</li>
 *   <li><b>The Candy Cane</b>: every one after it. Real candy, like the Halloween candy apple: an apple underneath
 *   (the candy apple's own base), edible when full, and eating one gives a little speed boost
 *   ({@link ChristmasRules#treat}).</li>
 *   <li><b>The Christmas Star</b>: what is in each player's present. A nether star (nothing to eat, nothing to place).</li>
 * </ul>
 *
 * <p><b>The pictures.</b> A candy cane is drawn by HCM's pack ({@link CandyCaneArt}: {@code item_model hcm:candy_cane},
 * {@code hcm:candy_cane_keepsake}) for a player whose pack loaded; anyone else sees its plain base item, never a missing
 * model. So the model goes on a cane only for a holder who draws it ({@link #withModel}), and comes off (or back on) as
 * their pack's status changes ({@code ChristmasService}). Rudolph's nose is drawn the same way (0.68.1,
 * {@link PlayArt}), and one earned before then takes its picture where it is: carried, in a chest as that is opened, or
 * hung in an item frame.
 *
 * <p>All three carry {@code hcm:token_prize}, so every money, craft, brew and trade surface refuses them (a stick is never
 * crafted into a tool, an apple never into a golden apple), and {@code hcm:xmas_item}, what each is. None carries
 * {@code prize_kind}, so the prize listener's right-click leaves them alone.
 */
public final class ChristmasItems {

    /** The id prefixes ({@code Collectors.reserved} keeps config rows off {@code xmas_}). */
    static final String CANE_PREFIX = "xmas_cane_";
    static final String KEEPSAKE_PREFIX = "xmas_cane_keepsake_";
    static final String STAR_PREFIX = "xmas_star_";

    /** What {@code hcm:xmas_item} holds. */
    public static final String CANE = "cane";
    public static final String KEEPSAKE = "keepsake";
    public static final String STAR = "star";
    /** 0.66.0: Rudolph's Red Nose, for finding all eight reindeer. */
    public static final String NOSE = "nose";

    /** The bases: what a player without the pack sees. */
    public static final Material CANE_BASE = Material.APPLE;
    public static final Material KEEPSAKE_BASE = Material.STICK;
    public static final Material STAR_BASE = Material.NETHER_STAR;
    /** 0.66.0: the nose is a red firework star (round, nothing to eat, nothing to place or use). */
    public static final Material NOSE_BASE = Material.FIREWORK_STAR;
    static final String NOSE_PREFIX = "xmas_nose_";
    static final int NOSE_RED = 0xE02020;
    /**
     * 0.68.1: what a nose looks like to someone without the pack: vanilla's own picture of red dye, a red blob. Only the
     * picture: a tinted firework star is a grey ball with pink specks, and it stays one underneath, for real red dye
     * would be used up on a sheep.
     */
    static final Key NOSE_PLAIN = Key.key("minecraft", "red_dye");

    /** The candy cane's food: a little, edible when full (the treat is the speed). */
    static final int NUTRITION = 2;
    static final float SATURATION = 1.0f;

    private ChristmasItems() {
    }

    // ---- the words (pure) -----------------------------------------------------------------------------------------

    /** The keepsake's name, with the year (it is kept, so the year tells one Christmas's from the next). */
    public static String keepsakeName(int year) {
        return "&fCandy Cane Keepsake " + year;
    }

    /** The candy cane's name. */
    public static String caneName() {
        return "&cCandy Cane";
    }

    /** The star's name, with the year. */
    public static String starName(int year) {
        return "&6Christmas Star " + year;
    }

    /** The keepsake's lore. */
    static List<String> keepsakeLore(int year) {
        return List.of("&7Christmas " + year, "&7From Santa, to keep!", "&aYours for good!", "&8Arcade prize");
    }

    /** The candy cane's lore. */
    static List<String> caneLore(int year) {
        return List.of("&7Christmas " + year, "&7From Santa!", "&7Eat it to zoom!", "&8Arcade prize");
    }

    /** The star's lore. */
    static List<String> starLore(int year) {
        return List.of("&7Christmas " + year, "&7From your present under the tree!", "&aYours for good!",
                "&8Arcade prize");
    }

    /** 0.66.0: the nose's name, with the year. */
    public static String noseName(int year) {
        return "&cRudolph's Red Nose " + year;
    }

    /** The nose's lore. */
    static List<String> noseLore(int year) {
        return List.of("&7Christmas " + year, "&7For finding all eight reindeer!", "&aYours for good!", "&8Arcade prize");
    }

    static String noseId(int year) {
        return NOSE_PREFIX + year;
    }

    /** The prize ids. */
    static String caneId(int year) {
        return CANE_PREFIX + year;
    }

    static String keepsakeId(int year) {
        return KEEPSAKE_PREFIX + year;
    }

    static String starId(int year) {
        return STAR_PREFIX + year;
    }

    // ---- the items ----------------------------------------------------------------------------------------------

    /** The Candy Cane Keepsake of Christmas {@code year}, drawn by the pack when {@code model}. */
    public static ItemStack keepsake(int year, boolean model) {
        ItemStack item = item(KEEPSAKE_BASE, keepsakeName(year), keepsakeLore(year), keepsakeId(year), KEEPSAKE, true);
        return withModel(item, model);
    }

    /** One Candy Cane of Christmas {@code year} to eat, drawn by the pack when {@code model}. */
    public static ItemStack cane(int year, boolean model) {
        ItemStack item = item(CANE_BASE, caneName(), caneLore(year), caneId(year), CANE, false);
        // on last, after the meta, as the candy apple's is
        item.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition(NUTRITION).saturation(SATURATION)
                .canAlwaysEat(true).build());
        return withModel(item, model);
    }

    /** The Christmas Star of Christmas {@code year}: the present's keepsake. */
    public static ItemStack star(int year) {
        return item(STAR_BASE, starName(year), starLore(year), starId(year), STAR, true);
    }

    /**
     * 0.66.0, Rudolph's Red Nose of Christmas {@code year}: the keepsake for finding all eight reindeer, glinting. 0.68.1:
     * drawn by the pack when {@code model} ({@link PlayArt#NOSE}, a shiny red ball), else as {@link #NOSE_PLAIN}.
     */
    public static ItemStack nose(int year, boolean model) {
        ItemStack item = item(NOSE_BASE, noseName(year), noseLore(year), noseId(year), NOSE, true);
        if (item.getItemMeta() instanceof org.bukkit.inventory.meta.FireworkEffectMeta meta) {
            meta.setEffect(org.bukkit.FireworkEffect.builder().withColor(org.bukkit.Color.fromRGB(NOSE_RED)).build());
            item.setItemMeta(meta);
        }
        return withModel(item, model);
    }

    private static ItemStack item(Material base, String name, List<String> lore, String id, String kind,
                                  boolean glint) {
        ItemStack item = new ItemStack(base);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(Text.of(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Text.of(line));
        }
        meta.lore(lines);
        TokenPrizes.tag(meta, id);
        meta.getPersistentDataContainer().set(Keys.XMAS_ITEM, PersistentDataType.STRING, kind);
        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }
        item.setItemMeta(meta);
        return item;
    }

    /** The pack model a Christmas item of this kind is drawn as, or {@code null} for one the pack doesn't draw. */
    public static String modelOf(String kind) {
        if (NOSE.equals(kind)) {
            return PlayArt.modelId(PlayArt.NOSE);
        }
        if (CANE.equals(kind)) {
            return CandyCaneArt.modelId(CandyCaneArt.CANE);
        }
        return KEEPSAKE.equals(kind) ? CandyCaneArt.modelId(CandyCaneArt.KEEPSAKE) : null;
    }

    /**
     * {@code item} (a candy cane, or Rudolph's nose) drawn by HCM's pack ({@code on}) or as its plain self; anything
     * else, or one already so, is returned as it is. A nose earned before 0.68.1 has neither look yet, and gets the one
     * it should have. Changes {@code item} in place.
     */
    public static ItemStack withModel(ItemStack item, boolean on) {
        String kind = kind(item);
        String model = modelOf(kind);
        if (model == null) {
            return item;
        }
        Key want = look(kind, on);
        Key have = item.getData(DataComponentTypes.ITEM_MODEL);
        if (want != null && !want.equals(have)) {
            item.setData(DataComponentTypes.ITEM_MODEL, want);
        } else if (want == null && have != null && have.asString().equals(model)) {
            item.resetData(DataComponentTypes.ITEM_MODEL);
        }
        return item;
    }

    /** The picture one of this kind is given, for the pack ({@code on}) or without; {@code null}: its own item's. */
    static Key look(String kind, boolean on) {
        if (!on) {
            return NOSE.equals(kind) ? NOSE_PLAIN : null;
        }
        String model = modelOf(kind);
        return model == null ? null : Key.key(model);
    }

    /** What a Christmas item is ({@link #CANE}, {@link #KEEPSAKE}, {@link #STAR}), or {@code null} for anything else. */
    public static String kind(ItemStack item) {
        if (item == null || Keys.XMAS_ITEM == null || item.getType().isAir()) {
            return null;
        }
        try {
            return item.getPersistentDataContainer().get(Keys.XMAS_ITEM, PersistentDataType.STRING);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 0.68.1: Rudolph's Red Nose. */
    public static boolean isNose(ItemStack item) {
        return NOSE.equals(kind(item));
    }

    /** A candy cane to eat. */
    public static boolean isCane(ItemStack item) {
        return CANE.equals(kind(item));
    }

    /** Whether the pack draws {@code item}: either candy cane, or (0.68.1) Rudolph's nose. */
    public static boolean isDrawn(ItemStack item) {
        return modelOf(kind(item)) != null;
    }
}
