package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.WardrobePage;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.pack.CastleSignArt;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The castle notices how somebody has come. The lady of the castle has a rule that nobody comes in without dressing up; the
 * castle keeps it the kind way:
 * <ul>
 *   <li>whoever arrives dressed up, in a gown or in a suit, gets a little sparkle of their own;</li>
 *   <li>for whoever is in plain clothes a dressing mirror stands on the plaza beside Lady Thimble, a dress and a suit
 *   hopping in it in turn, which only they see: one tap opens the Wardrobe at the page of the one they tapped (whoever taps the
 *   tuxedo is shown suits, whatever page was open last). It is a picture, never a closed door: no gate, path or game waits
 *   for it;</li>
 *   <li>and whoever dresses up while they are here is noticed at once: the same sparkle, and a bow from Lady Thimble when she
 *   is near.</li>
 * </ul>
 * Somebody who can't dress up at all ({@link CastleStage#dresses}) is never asked to.
 */
final class CastleWelcome implements CastleRoom {

    /** A tap on the dress in the mirror, and one on the suit. */
    static final String GOWN = "dressup.gown";
    static final String SUIT = "dressup.suit";
    /**
     * From Lady Thimble's place on the plaza to the mirror: beside the straight way to the gate, on the left, where nobody's
     * own hand is before it, and in sight of whoever arrives.
     */
    static final double SIDE = -3.2;
    static final double BACK = -2.8;
    /** As big as the gallery's: the frame is 1.8 wide and its opening 1.28. */
    private static final double SCALE = CastleSignArt.MIRROR_SCALE;
    /** From the mirror's middle to the middle of either picture, and to the middle of either's tap box. */
    private static final double PICTURE = 0.32;
    private static final double BOX = 0.46;
    static final double BOX_WIDE = 0.75;
    /** Ticks from arriving until the sparkle. */
    static final int SPARKLE = 12;
    private static final String PROP = "dressup.";

    private final CastleKit kit;
    private final CastleSet set;
    private final Map<UUID, Dressed> looks = new HashMap<>();
    private boolean up;
    private int seconds;

    CastleWelcome(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        kit.taps().answer(GOWN, tap -> tapped(tap.player(), WardrobePage.PRINCESS));
        kit.taps().answer(SUIT, tap -> tapped(tap.player(), WardrobePage.GENTLEMAN));
    }

    private void tapped(Player player, WardrobePage page) {
        if (wants(kit, player)) { // nobody else sees the mirror
            open(kit, player, page);
        }
    }

    /** How {@code player} is dressed; somebody who can't dress up counts as if they were. */
    static Dressed look(CastleKit kit, Player player) {
        return kit.stage().dresses(player) ? Dressed.of(kit.stage().outfit(player)) : Dressed.GOWN;
    }

    /** Whether the mirror is there for {@code player}: in plain clothes, and still in the garden or the hall. */
    static boolean wants(CastleKit kit, Player player) {
        Spot at = kit.stage().where(player);
        if (at == null || look(kit, player) != Dressed.PLAIN) {
            return false;
        }
        Area area = kit.site().area(at.x(), at.y(), at.z());
        return area == Area.GARDEN || area == Area.HALL;
    }

    /** The Wardrobe, with a chime: at {@code page}, or ({@code null}) at the one they used last. */
    static void open(CastleKit kit, Player player, WardrobePage page) {
        kit.stage().sound(player, "block.amethyst_block.chime", 0.8, 1.5);
        kit.screens().wardrobe(player, page);
    }

    /** Where the mirror stands: beside the way, turned to where people arrive. */
    static Spot mirror(CastleSite site) {
        return site.ways().get(0).get(0).plus(SIDE, 0, BACK).facing(site.arrival(0));
    }

    @Override
    public void came(Player player) {
        Dressed look = look(kit, player);
        looks.put(player.getUniqueId(), look);
        if (!kit.stage().dresses(player)) {
            return;
        }
        if (look == Dressed.PLAIN) {
            stand();
            set.after(30, () -> {
                if (wants(kit, player)) {
                    kit.stage().tell(player, CastleText.DRESS_UP);
                }
            });
        } else {
            set.after(SPARKLE, () -> sparkle(player));
        }
    }

    /** Sparkles round them, and some right before their eyes, so that they see them too; a chime only they hear. */
    private void sparkle(Player player) {
        Spot at = kit.stage().where(player);
        if (at == null || !looks.containsKey(player.getUniqueId())) {
            return; // gone again
        }
        kit.stage().sparkle(at.plus(0, 1.1, 0), Particle.END_ROD, 14, 0.4, 0.02);
        kit.stage().sparkle(at.ahead(1.9, 0).plus(0, 1.5, 0), Particle.WAX_OFF, 12, 0.5, 0);
        kit.stage().sound(player, "block.amethyst_block.chime", 1, 1.2);
        set.after(6, () -> {
            if (looks.containsKey(player.getUniqueId())) {
                kit.stage().sound(player, "block.amethyst_block.chime", 1, 1.5);
            }
        });
    }

    @Override
    public void second() {
        seconds++;
        boolean wanted = false;
        for (Player p : kit.visitors()) {
            Dressed now = look(kit, p);
            Dressed was = looks.put(p.getUniqueId(), now);
            if (was == Dressed.PLAIN && now != Dressed.PLAIN) {
                sparkle(p);
                if (kit.hostess() != null) {
                    kit.hostess().admire(p, now);
                }
            }
            wanted |= wants(kit, p);
        }
        if (wanted) {
            stand();
            if (seconds % 2 == 0) {
                set.props().bounce(PROP + (seconds % 4 == 0 ? "gown" : "suit"));
            }
        } else if (up) {
            gone();
        }
    }

    private void stand() {
        Spot at = mirror(kit.site());
        put("frame", Prop.art("castle_mirror", at.ahead(0.59, 0)).scale(SCALE).light(15));
        put("glass", Prop.item(Material.PACKED_ICE, at.ahead(0.5, 0)).stretch(1.6, 2.6, 0.05).light(15));
        put("gown", Prop.model("hcm:dress_pink", Material.PINK_DYE, at.ahead(0.58, 0)).scale(0.62).shift(PICTURE, 0.95, 0)
                .light(15));
        put("suit", Prop.model("hcm:suit_tuxedo", Material.BLACK_DYE, at.ahead(0.58, 0)).scale(0.62).shift(-PICTURE, 0.95, 0)
                .light(15));
        set.props().tap(PROP + "tap.gown", at.ahead(0.5, BOX), BOX_WIDE, 2.75, GOWN);
        set.props().tap(PROP + "tap.suit", at.ahead(0.5, -BOX), BOX_WIDE, 2.75, SUIT);
        if (!up) {
            up = true;
            petals(at);
        }
    }

    private void put(String name, Prop prop) {
        set.props().put(PROP + name, prop.only(p -> wants(kit, p)));
    }

    /** The last one in plain clothes has dressed up, or gone in: the mirror goes in a puff of petals. */
    private void gone() {
        up = false;
        set.props().takeAll(PROP);
        petals(mirror(kit.site()));
    }

    private void petals(Spot at) {
        kit.stage().sparkle(at.plus(0, 1.2, 0), Particle.CHERRY_LEAVES, 20, 0.6, 0);
    }

    @Override
    public void left(UUID player) {
        looks.remove(player);
    }

    @Override
    public void stop() {
        looks.clear();
        up = false;
    }
}
