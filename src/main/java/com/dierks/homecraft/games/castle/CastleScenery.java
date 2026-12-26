package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.pack.CastleSignArt;
import com.dierks.homecraft.unicorn.UnicornItems;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;
import java.util.UUID;

/**
 * What makes the castle itself alive while somebody visits: a picture over every doorway of what is behind it, the gate's
 * golden grille that slides up for whoever comes (it is only drawn, so it never keeps anybody out), flags on the towers,
 * the unicorn in its stable, and the dressing mirror in the gallery, which shows whoever stands before it and opens the
 * Wardrobe with one tap.
 */
final class CastleScenery implements CastleRoom {

    /** The grille goes up for somebody this near the gate, and comes down when nobody is within {@link #CLOSE}. */
    static final double OPEN = 10;
    static final double CLOSE = 14;
    /** How far up it slides: its points still show under the arch. */
    static final double RAISED = 6.2;
    private static final String UNICORN = "unicorn";
    private static final String MIRROR = "mirror";
    /** What the mirror shows while nobody stands before it, one after the other. */
    static final List<Body> WINDOW = List.of(
            Body.person("alex", "crown_gold", "dress_pink", "shoes_ruby").known("ball_pink"),
            Body.person("alex", "tiara_silver", "dress_blue", "shoes_glass").known("ball_blue"),
            Body.person("alex", "hat_princess", "dress_purple", "shoes_glass", "wings_fairy").known("window_purple"),
            Body.person("alex", "crown_flower", "dress_green", "shoes_glass", "wings_butterfly").known("window_green"),
            Body.person("alex", "tiara_star", "dress_yellow", "shoes_gold").known("window_yellow"),
            Body.person("alex", "crown_gold", "dress_rainbow", "shoes_ruby", "wings_fairy").known("window_rainbow"),
            Body.gentleman("steve", "hat_top", "suit_tuxedo", "shoes_patent", "cape_opera").known("window_tuxedo"),
            Body.gentleman("kai", "crown_king", "suit_prince", "shoes_riding", "cape_royal").known("window_prince"));

    private final CastleKit kit;
    private final CastleSet set;
    private final Supplier<List<CastleActivity>> offered;
    private boolean raised;
    private int seconds;

    /** With every activity there to do. */
    CastleScenery(CastleKit kit) {
        this(kit, () -> List.of(CastleActivity.values()));
    }

    /** {@code offered}: what there is to do now; no picture points to a room whose activity isn't there yet. */
    CastleScenery(CastleKit kit, Supplier<List<CastleActivity>> offered) {
        this.offered = offered;
        this.kit = kit;
        this.set = kit.set();
        kit.taps().answer(UNICORN, tap -> hello());
        kit.taps().answer(MIRROR, tap -> {
            kit.stage().sound(tap.player(), "block.amethyst_block.chime", 0.8, 1.5);
            kit.screens().wardrobe(tap.player(), null);
        });
    }

    @Override
    public void came(Player player) {
        second();
        Figure u = set.figures().get(UNICORN);
        if (u != null) {
            set.after(30, u::nod);
        }
    }

    @Override
    public void second() {
        seconds++;
        CastleSite site = kit.site();
        signs(site);
        flags(site);
        gate(site);
        unicorn(site);
        mirror(site);
    }

    // ---- pictures over the doors ---------------------------------------------------------------------------------------------

    private void signs(CastleSite site) {
        sign("tea", "castle_teapot", site.spot("tea_sign"), 1.15);
        List<CastleActivity> now = offered.get();
        if (now.contains(CastleActivity.BALL)) {
            sign("ball", "castle_note", site.spot("ball_sign"), 1.15);
        }
        sign("home.hall", "castle_house", site.spot("home_hall"), 1.0);
        sign("home.garden", "castle_house", site.spot("home_garden"), 1.6);
        if (now.containsAll(List.of(CastleActivity.values()))) { // the bell is rung once all three are done
            boolean calls = kit.evening().calls();
            String gift = kit.evening().upstairs();
            sign("tower", "castle_bell", site.spot("tower_arch"), calls ? 1.25 : 1.0);
            if (calls && kit.evening().brings() || "castle_gift".equals(gift)) { // and what there is up there
                sign("tower.gift", "castle_gift", site.spot("tower_arch").plus(0, -1.15, 0), 0.85);
            } else {
                set.props().take("sign.tower.gift");
            }
            if ((calls || "castle_gift".equals(gift)) && seconds % 2 == 0) {
                set.props().bounce("sign.tower");
                set.props().bounce("sign.tower.gift");
                kit.stage().sparkle(site.spot("tower_arch").plus(0, 0.4, 0), Particle.WAX_ON, 4, 0.5, 0);
            }
        }
    }

    private void sign(String name, String art, Spot at, double scale) {
        set.props().put("sign." + name, Prop.art(art, at).scale(scale).upright().light(15));
    }

    private void flags(CastleSite site) {
        List<Spot> tips = site.tips();
        for (int i = 0; i < tips.size(); i++) {
            set.props().put("flag." + i, Prop.art("castle_pennant", tips.get(i)).scale(2.6).light(15));
        }
    }

    // ---- the gate ----------------------------------------------------------------------------------------------------------------

    private void gate(CastleSite site) {
        Spot foot = site.spot("gate");
        Player near = kit.nearest(foot, raised ? CLOSE : OPEN);
        if (raised != (near != null)) {
            raised = near != null;
            set.props().glide("gate", raised ? foot.plus(0, RAISED, 0) : foot, 40);
            kit.stage().sound(foot, "block.chain.place", 0.8, raised ? 0.8 : 0.6);
            for (int i = 1; i <= 4; i++) {
                double pitch = raised ? 0.7 + i * 0.1 : 1.1 - i * 0.1;
                set.after(i * 8, () -> kit.stage().sound(foot, "block.chain.step", 0.9, pitch));
            }
        }
        set.props().put("gate", Prop.art("castle_portcullis", raised ? foot.plus(0, RAISED, 0) : foot)
                .scale(CastleSignArt.PORTCULLIS_SCALE).light(13));
    }

    // ---- the unicorn ----------------------------------------------------------------------------------------------------------------

    /** Its horn's foot, over its feet and ahead of its middle, and how far it leans forward (degrees). */
    static final double HORN_UP = 1.9;
    static final double HORN_AHEAD = 0.98;
    static final float HORN_LEAN = 30;

    private void unicorn(CastleSite site) {
        if (set.figures().get(UNICORN) == null) {
            set.figures().add(UNICORN, Body.animal(EntityType.HORSE, 1).with(e -> {
                if (e instanceof Horse h) {
                    h.setColor(Horse.Color.WHITE);
                    h.setStyle(Horse.Style.NONE);
                    h.getInventory().setArmor(UnicornItems.coat());
                }
            }), site.spot("unicorn")).tap(UNICORN, 1.7, 2.2)
                    .wear("horn", Prop.model("hcm:unicorn_horn", Material.END_ROD, new Spot(0, 0, 0, 0, HORN_LEAN)).scale(0.55),
                            HORN_UP, HORN_AHEAD);
        }
    }

    /** It is patted: a whinny, a nod, hearts. */
    private void hello() {
        Figure u = set.figures().get(UNICORN);
        if (u != null) {
            u.nod();
            kit.stage().sound(u.at(), "entity.horse.ambient", 0.9, 1.4);
            kit.stage().sparkle(u.at().ahead(0.9, 0).plus(0, 2.2, 0), Particle.HEART, 4, 0.3, 0);
        }
    }

    // ---- the mirror --------------------------------------------------------------------------------------------------------------------

    /** Somebody this near the glass sees themselves in it. */
    static final double NEAR = 4.5;

    private void mirror(CastleSite site) {
        Spot wall = site.spot(MIRROR);
        Spot frame = wall.ahead(0.86, 0);
        set.props().put("mirror.frame", Prop.art("castle_mirror", frame).scale(CastleSignArt.MIRROR_SCALE).light(14));
        set.props().put("mirror.glass", Prop.item(Material.PACKED_ICE, wall.ahead(0.04, 0)).stretch(2.2, 2.8, 0.05)
                .light(15)); // behind whoever is in it, so their colours are their own; the frame hides its edge
        Player before = null;
        for (Player p : kit.visitors(Area.GALLERY)) {
            if (before == null && kit.stage().where(p).from(wall) <= NEAR) {
                before = p;
            }
        }
        Figure who = set.figures().get(MIRROR);
        if (who == null) {
            who = set.figures().add(MIRROR, Body.person("alex"), wall.ahead(0.42, 0)).tap(MIRROR, 1.7, 2.7);
        }
        if (before != null) {
            List<String> on = kit.stage().outfit(before);
            who.dress(Body.person("alex").like(before.getUniqueId()).wearing(on.isEmpty() ? List.of("crown_gold") : on));
        } else if (seconds % 12 == 1 || who.body().as() != null) {
            who.dress(WINDOW.get(seconds / 12 % WINDOW.size()));
        }
    }

    @Override
    public void left(UUID player) {
        // the next second looks who is near
    }

    @Override
    public void stop() {
        raised = false;
    }
}
