package com.dierks.homecraft.gui.wand;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.Emotes;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.PlayGate;
import com.dierks.homecraft.games.group.GroupCatalog;
import com.dierks.homecraft.games.hideout.OutGroup;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.emote.EmoteMenu;
import com.dierks.homecraft.pack.EmoteArt;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.wand.Spell;
import com.dierks.homecraft.wand.WandBook;
import com.dierks.homecraft.wand.WandScreens;
import com.dierks.homecraft.wand.WandService;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The spell wheel: every spell as one picture in a ring, the chosen one shimmering in the middle. Opened by swapping
 * hands (F) with the Magic Wand in the main hand, and by {@code /hcm wand}. A tap on a learned spell chooses it and
 * closes the wheel; a spell not learned yet is a silhouette, and a tap on it (or on the book) opens the Spell School
 * ({@link SpellSchoolMenu}). What stands where is {@link WandScreens} (pure); this draws it.
 *
 * <p>Written for a four-year-old who can't read: every tile is a picture, drawn by the pack for a viewer whose pack
 * loaded and as its vanilla stand-in otherwise, and the only words are a spell's name when the mouse is on it.
 * Nothing leaves it: like every {@link Menu}, each click and drag is cancelled.
 */
public final class SpellWheelMenu extends Menu {

    private final Player player;
    private final WandService wand;
    private final boolean draws;

    private SpellWheelMenu(HomeCraftManagement plugin, Player player, WandService wand) {
        super(plugin);
        this.player = player;
        this.wand = wand;
        this.draws = wand.draws(player);
        init(WandScreens.SIZE, Text.of(MenuStyle.title("Magic Wand", "Spells")));
    }

    /** Open the wheel for {@code player}; false (nothing opened) where the wand isn't theirs to use (a game, say). */
    public static boolean open(HomeCraftManagement plugin, Player player) {
        WandService wand = plugin.wand();
        if (wand == null || wand.refusal(player) != null) {
            return false;
        }
        new SpellWheelMenu(plugin, player, wand).open(player);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.5f, 1.4f);
        return true;
    }

    /** A picture with a name, drawn by the pack for this viewer or as its vanilla stand-in. */
    static ItemStack picture(String model, Material plain, boolean draws, String name, boolean glint,
                             String... lore) {
        ItemStack item = WandService.icon(model, plain, draws);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.of(name));
            meta.lore(lore.length == 0 ? null : Menus.lore(lore));
            meta.setEnchantmentGlintOverride(glint);
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    protected void build() {
        for (int i = 0; i < WandScreens.SIZE; i++) {
            set(i, Menus.FILLER, null);
        }
        WandBook book = wand.book(player);
        Spell chosen = wand.selected(player);
        for (Spell spell : Spell.values()) {
            if (!wand.settings().on(spell)) {
                continue; // switched off: its tile stays empty
            }
            int slot = WandScreens.ringSlot(spell);
            if (book.knows(spell)) {
                set(slot, picture(spell.picture(), spell.plain(), draws, spell.colour() + spell.display(),
                        spell == chosen), e -> {
                    wand.choose(player, spell);
                    player.closeInventory();
                });
            } else {
                set(slot, picture(spell.shadow(), Material.GRAY_DYE, draws, "&8?", false),
                        e -> SpellSchoolMenu.open(plugin, player));
            }
        }
        if (chosen != null) {
            set(WandScreens.CHOSEN, picture(chosen.picture(), chosen.plain(), draws,
                    chosen.colour() + "&l" + chosen.display(), true), null);
        }
        // the wand's picture, not a wand: nothing in a screen is ever the real thing
        set(WandScreens.WAND, picture(chosen == null ? WandArt.WAND : chosen.wandPicture(), Material.STICK, draws,
                "&dMagic Wand", !draws), null);
        set(WandScreens.schoolSlot(), picture(WandArt.SCHOOL, Material.ENCHANTED_BOOK, draws, "&dSpell School",
                false), e -> SpellSchoolMenu.open(plugin, player));
        if (plugin.emotes() != null && plugin.emotes().settings().enabled() && player.hasPermission(Emotes.USE)) {
            set(WandScreens.EMOTES, EmoteMenu.picture(Emote.WAVE, EmoteArt.small(Emote.WAVE), draws),
                    e -> EmoteMenu.open(plugin, player));
        }
        GamesService games = plugin.games();
        if (OutGroup.on(games) && player.hasPermission(PlayGate.PERMISSION_PLAY)) {
            set(WandScreens.HIDE, Menus.icon(Material.ENDER_EYE, "&dHide and Seek"), e -> {
                player.closeInventory();
                games.open(player, GroupCatalog.HIDE_OUT, null);
            });
        }
        set(WandScreens.EXIT, Menus.exit(plugin, player, false), e -> e.getWhoClicked().closeInventory());
    }
}
