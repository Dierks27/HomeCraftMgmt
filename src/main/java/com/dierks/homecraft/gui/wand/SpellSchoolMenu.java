package com.dierks.homecraft.gui.wand;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.wand.Spell;
import com.dierks.homecraft.wand.Spell.Quest;
import com.dierks.homecraft.wand.WandBook;
import com.dierks.homecraft.wand.WandRules;
import com.dierks.homecraft.wand.WandScreens;
import com.dierks.homecraft.wand.WandScreens.Pic;
import com.dierks.homecraft.wand.WandService;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * The Spell School: which spells are learned (bright), which one is next (shimmering, with its quest in pictures and a
 * row of stars for how far it has got), and which are still a mystery (silhouettes). Reached from the spell wheel
 * ({@link SpellWheelMenu}); its way out goes back there. What stands where is {@link WandScreens} (pure).
 *
 * <p>The quest reads left to right without a word: what you do it with, what you do (the number on the tile is how
 * many times), an arrow, and the spell it earns. Under it a star for each step, gold when done.
 */
public final class SpellSchoolMenu extends Menu {

    private final Player player;
    private final WandService wand;
    private final boolean draws;

    private SpellSchoolMenu(HomeCraftManagement plugin, Player player, WandService wand) {
        super(plugin);
        this.player = player;
        this.wand = wand;
        this.draws = wand.draws(player);
        init(WandScreens.SIZE, Text.of(MenuStyle.title("Magic Wand", "Spell School")));
    }

    /** Open the School for {@code player}; false where the wand isn't theirs to use. */
    public static boolean open(HomeCraftManagement plugin, Player player) {
        WandService wand = plugin.wand();
        if (wand == null || wand.refusal(player) != null) {
            return false;
        }
        new SpellSchoolMenu(plugin, player, wand).open(player);
        return true;
    }

    private ItemStack pic(Pic pic, String name, String... lore) {
        ItemStack item = SpellWheelMenu.picture(pic.model(), pic.plain(), draws, name, false, lore);
        return Menus.count(item, pic.amount());
    }

    @Override
    protected void build() {
        for (int i = 0; i < WandScreens.SIZE; i++) {
            set(i, Menus.FILLER, null);
        }
        WandBook book = wand.book(player);
        Spell next = book.next(wand.settings()::on);
        set(WandScreens.HEAD, SpellWheelMenu.picture(WandArt.SCHOOL, Material.ENCHANTED_BOOK, draws,
                "&dSpell School", false), null);
        for (Spell spell : Spell.values()) {
            if (!wand.settings().on(spell)) {
                continue;
            }
            int slot = WandScreens.shelfSlot(spell);
            if (book.knows(spell)) {
                set(slot, SpellWheelMenu.picture(spell.picture(), spell.plain(), draws,
                        spell.colour() + spell.display(), false, "&aLearned"), null);
            } else if (spell == next) {
                set(slot, SpellWheelMenu.picture(spell.picture(), spell.plain(), draws,
                        spell.colour() + spell.display(), true, "&7" + spell.quest().words()), null);
            } else {
                set(slot, SpellWheelMenu.picture(spell.shadow(), Material.GRAY_DYE, draws, "&8?", false), null);
            }
        }
        if (next == null) {
            // every spell learned: a row of gold stars
            for (int slot : WandScreens.bar(WandRules.BAR_MAX)) {
                set(slot, SpellWheelMenu.picture(WandArt.STAR_ON, Material.NETHER_STAR, draws,
                        "&6Every spell is learned", false), null);
            }
        } else {
            Quest quest = next.quest();
            int done = book.progress(next);
            String words = "&f" + quest.words();
            String count = "&7" + done + " of " + quest.goal();
            List<Pic> pics = WandScreens.questPics(quest);
            set(WandScreens.QUEST_WITH, pic(pics.get(0), words, count), null);
            set(WandScreens.QUEST_WHAT, pic(pics.get(1), words, count), null);
            ItemStack arrow = Menus.icon(Material.ARROW, "&f\u2192");
            if (draws) {
                arrow.setData(DataComponentTypes.ITEM_MODEL, Key.key(FoodArt.modelId(FoodArt.ARROW)));
            }
            set(WandScreens.QUEST_ARROW, arrow, null);
            set(WandScreens.QUEST_PRIZE, SpellWheelMenu.picture(next.picture(), next.plain(), draws,
                    next.colour() + next.display(), true, words, count), null);
            int[] bar = WandScreens.bar(quest.goal());
            int lit = WandRules.barLit(done, quest.goal());
            for (int i = 0; i < bar.length; i++) {
                boolean gold = i < lit;
                set(bar[i], SpellWheelMenu.picture(gold ? WandArt.STAR_ON : WandArt.STAR_OFF,
                        gold ? Material.NETHER_STAR : Material.GRAY_DYE, draws, (gold ? "&6" : "&8") + "\u2605",
                        false, count), null);
            }
        }
        set(WandScreens.EXIT, Menus.exit(plugin, player, true), e -> SpellWheelMenu.open(plugin, player));
    }
}
